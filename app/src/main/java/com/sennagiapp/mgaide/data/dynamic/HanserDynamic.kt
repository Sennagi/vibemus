package com.sennagiapp.mgaide.data.dynamic

import android.net.Uri
import android.util.Log
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import com.sennagiapp.mgaide.data.network.AppHttp
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * 动态页数据源（2026-11-25 用户要求「把旧搜索页的搜索设置搬到新搜索页下面去，旧搜索页改成
 * "动态"，竖向排列Hanser的动态（https://space.bilibili.com/11073/dynamic 和
 * https://2550505.com/space/1）」）。
 *
 * 两个来源：
 *  - **B 站**：`api.bilibili.com/x/polymer/web-dynamic/v1/feed/space?host_mid=11073`
 *    （Hanser 的 UID 就是 11073）。这个接口对不带 UA/Referer 的请求返回 412，所以必须按
 *    [BiliClient] 那一套请求头来（UA + Referer + Origin）。
 *  - **2550505**：`2550505.com/post/user/list?uid=1&page=1`（憨社/Hanser 的主页，uid=1）。
 *    返回明文 JSON，结构见下面的解析。
 *
 * 两边都失败时返回空列表，界面出「暂无动态」。合并后按时间倒序（B 站的 pub_ts 是秒级时间戳、
 * 2550505 的 post_time 是 "yyyy-MM-dd HH:mm:ss"，统一转毫秒时间戳，能解析不出来就排后面）。
 */
object HanserDynamic {

    private const val TAG = "HanserDynamic"

    /** Hanser 的 B 站 UID。 */
    const val BILI_UID = 11073L

    /** Hanser 在 2550505 的 UID（https://2550505.com/space/1）。 */
    const val HANSER_UID_2550505 = 1

    /** B 站动态的请求轮数（签名正确后仍偶发空列表，见 [fetchBili]）。 */
    private const val BILI_MAX_ATTEMPTS = 3

    /** 憨社接口每页固定 10 条（实测）。返回少于这个数即视为最后一页。 */
    private const val HANSER_PAGE_SIZE = 10

    /**
     * wbi 签名用的混淆表（B 站 web 端固定 64 位置换表）。
     *
     * 拿 `x/web-interface/nav` 返回的 `wbi_img.img_url` / `sub_url` 文件名（去掉扩展名）
     * 拼成 64 位原串，按此表重排后取前 32 位，就是签名密钥。
     */
    private val WBI_MIXIN_TAB = intArrayOf(
        46, 47, 18, 2, 53, 8, 23, 32, 15, 50, 10, 31, 58, 3, 45, 35,
        27, 43, 5, 49, 33, 9, 42, 19, 29, 28, 14, 39, 12, 38, 41, 13,
        37, 48, 7, 16, 24, 55, 40, 61, 26, 17, 0, 1, 60, 51, 30, 4,
        22, 25, 54, 21, 56, 59, 6, 63, 57, 62, 11, 36, 20, 34, 44, 52,
    )

    /** wbi 密钥缓存（密钥每天轮换，进程内缓存即可）。 */
    @Volatile
    private var wbiKey: String? = null

    private fun wbiMixinKey(): String {
        wbiKey?.let { return it }
        val nav = runCatching {
            val request = Request.Builder()
                .url("https://api.bilibili.com/x/web-interface/nav")
                .get()
                .header("User-Agent", BILI_UA)
                .build()
            client.newCall(request).execute().use { it.body?.string() }
        }.getOrNull().orEmpty()
        val img = runCatching {
            JsonParser().parse(nav).asJsonObject
                .getAsJsonObject("data").getAsJsonObject("wbi_img")
                .get("img_url").asString
                .substringAfterLast('/').substringBefore('.')
        }.getOrNull().orEmpty()
        val sub = runCatching {
            JsonParser().parse(nav).asJsonObject
                .getAsJsonObject("data").getAsJsonObject("wbi_img")
                .get("sub_url").asString
                .substringAfterLast('/').substringBefore('.')
        }.getOrNull().orEmpty()
        if (img.isBlank() || sub.isBlank()) {
            Log.w(TAG, "wbi 密钥获取失败，B站动态可能返回 -352")
            return ""
        }
        val raw = img + sub
        val key = buildString { WBI_MIXIN_TAB.forEach { append(raw[it]) } }.take(32)
        wbiKey = key
        return key
    }

    /**
     * 带 wbi 签名的 GET。
     *
     * 签名 = md5(按 key 升序的 query + mixinKey)，另附 `wts` 时间戳。
     * 不签名时 B 站稳定返回 `-352`，重试也绕不过去。
     *
     * [buvid] 由调用方按请求新领（见 [newBiliBuvid]），这里只负责塞进 Cookie。
     */
    private fun biliSignedGet(
        baseUrl: String,
        params: Map<String, String>,
        buvid: Pair<String, String>? = null,
    ): JsonObject? {
        val key = wbiMixinKey()
        val signed = LinkedHashMap(params).apply {
            put("wts", (System.currentTimeMillis() / 1000).toString())
        }
        val query = signed.entries.sortedBy { it.key }
            .joinToString("&") { "${it.key}=${Uri.encode(it.value)}" }
        if (key.isNotBlank()) {
            signed["w_rid"] = md5Hex(query + key)
        }
        val fullUrl = baseUrl + "?" + signed.entries.sortedBy { it.key }
            .joinToString("&") { "${it.key}=${Uri.encode(it.value)}" }
        return getJson(
            fullUrl,
            referer = "https://space.bilibili.com/$BILI_UID/dynamic",
            cookie = biliCookie(buvid),
        )
    }

    private fun md5Hex(text: String): String =
        runCatching {
            java.security.MessageDigest.getInstance("MD5")
                .digest(text.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
        }.getOrDefault("")

    private const val UA =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    /**
     * B 站接口专用的桌面 UA。
     *
     * 2026-12-03 实测：`web-dynamic/v1/feed/space` 对**移动端 UA 一律 412**，
     * 哪怕带了 buvid cookie 也一样；换成桌面 UA 才放行。所以两路不能共用 UA ——
     * 憨社（2550505）对两种 UA 都返回 200，保持移动端即可。
     */
    private const val BILI_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val client = AppHttp.newBuilder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    /**
     * 已登录用户的 SESSDATA（2026-12-09 修「B 站动态看不到了」）。
     *
     * 动态接口对**未登录**请求越来越严：只带 buvid 指纹 + wbi 签名也常年 412 / -352。
     * 用户既然在应用里登录过 B 站（账号页扫码），SESSDATA 就在手里 —— 带上它之后
     * 接口按「已登录用户查自己的关注」处理，放行率明显高于匿名。
     *
     * 由界面层在 [load] 前注入（数据层不持有 Context，避免把 Activity 泄漏进单例）。
     * 为空时退回匿名请求，行为与旧版一致。
     */
    @Volatile
    var sessData: String? = null

    /**
     * 抖音登录 Cookie（2026-12-14 接入；由扫码登录写入 [com.sennagiapp.mgaide.data.douyin.DouyinAuth]）。
     *
     * 与 [sessData] 同一口径：数据层不持有 Context，由界面层在 [load] 前注入。
     */
    @Volatile
    var douyinCookie: String? = null

    /**
     * 毛怪俱乐部（2550505）登录 token（2026-12-15 已点赞对齐）。
     *
     * 匿名请求 `/post/user/list` 时每条 `liked` 恒为 false（实测）；带 `token` Cookie
     * 才返回当前账号真实已赞态。与 [sessData] 同口径：数据层不持有 Context，
     * 由界面层在 [load] 前注入（[mgTokenFromPrefs] 取值）。
     */
    @Volatile
    var mgToken: String? = null

    /** 读 `mg_auth` 里的毛怪 token（[mgToken] 命名与 setter 冲突，界面注入用这个）。 */
    fun mgTokenFromPrefs(cookiesPrefs: android.content.SharedPreferences): String? =
        tokenFromCookiesJson(cookiesPrefs.getString("mg_cookies", null))

    /**
     * 从 Cookie 列表 JSON 里取 2550505 的 token；本地已过期的 Cookie 视为不可用
     * （2026-12-16 用户「账号页那个毛怪俱乐部账号是不是没加 cookie 可用检测」：
     * 过期 Cookie 不能再当已绑定，界面应走「重登」）。
     */
    private fun tokenFromCookiesJson(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            val now = System.currentTimeMillis()
            val arr = JsonParser().parse(raw).asJsonArray
            arr.firstNotNullOfOrNull { el ->
                val o = runCatching { el.asJsonObject }.getOrNull() ?: return@firstNotNullOfOrNull null
                if (objString(o, "name") != "token") return@firstNotNullOfOrNull null
                val expiresAt = runCatching {
                    o.get("expiresAt")?.takeIf { it.isJsonPrimitive }?.asLong
                }.getOrNull() ?: Long.MAX_VALUE
                if (expiresAt in 1 until now) return@firstNotNullOfOrNull null
                objString(o, "value").takeIf { it.isNotBlank() }
            }
        }.getOrNull()
    }

    /**
     * 本地点赞回执（2026-12-15 已点赞对齐）：页面刚点完赞/取消赞、列表还没刷新时，
     * 详情页应显示刚操作后的状态。`id -> liked`，界面层写入、[likedOverlayOf] 读取。
     * 用 SnapshotStateMap：写入后列表与详情都能即时感知（详情页退出后列表拇指立刻亮）。
     */
    private val likeOverlay = androidx.compose.runtime.mutableStateMapOf<String, Boolean>()

    fun rememberLiked(id: String, liked: Boolean) {
        if (id.isNotBlank()) likeOverlay[id] = liked
    }

    fun likedOverlayOf(id: String): Boolean? = likeOverlay[id]

    /**
     * 点赞数覆盖（2026-12-15 用户「里面外面要联动，不要里面点赞量，外面列表显示没有」）：
     * 详情页点/取消赞后把偏移后的真实点赞数写进来，列表卡片读它覆盖接口旧值，
     * 这样列表和详情一致（点完 +1 / 取消则 -1）。`null` 表示无覆盖、用接口原值。
     * Snapshot 状态：写入后列表对应卡片自动重组，不依赖额外的 tick。
     */
    private val likeCountOverlay = androidx.compose.runtime.mutableStateMapOf<String, Int>()

    /** 点赞回执每次变更自增，列表据此重组（Snapshot 状态，供 compose 订阅）。 */
    val likeFeedVersion = androidx.compose.runtime.mutableIntStateOf(0)

    fun rememberLikeCount(id: String, count: Int) {
        if (id.isNotBlank()) likeCountOverlay[id] = count.coerceAtLeast(0)
        likeFeedVersion.intValue++
    }

    fun likeCountOverlayOf(id: String): Int? = likeCountOverlay[id]

    /** 点赞状态 + 数量一起记（详情页每次翻转/回滚都调它，避免两处口径漂移）。 */
    fun rememberLikeState(id: String, liked: Boolean, likeCount: Int) {
        rememberLiked(id, liked)
        rememberLikeCount(id, likeCount)
    }

    /** 动态来源平台标识（2026-12-15 失效平台卡片）：与 [DynamicItem.source] 同口径。 */
    const val PLATFORM_BILI = "bili"
    const val PLATFORM_DOUYIN = "douyin"

    /**
     * 当前请求要用的 buvid 指纹；**每次请求都重新领**，不做跨请求缓存。
     *
     * 2026-12-10 定位「安卓版动态显示不全」时实测出来的：
     * B 站匿名访问存在**按指纹的消费限制** —— 同一张 buvid 连续打这个接口，
     * 大约第 2～3 次就开始返回 `code=0` 但 `items=[]`（不是 412、不是 -352，
     * 就是个「空数组」，客户端根本分辨不出来）。实测同一参数连打 3 次：
     *
     *   新指纹 A -> 13, 0, 0
     *   新指纹 B -> 0, 13, 13
     *   新指纹 C -> 13, 13, 0
     *
     * 也就是说「能不能拿到」和指纹的新鲜度强相关，跟 Accept / Origin / wbi 签名
     * 通通无关（这三项做过完整对照，结论一致）。而之前的实现是
     * `biliBuvid` 进程内缓存一次**永不更换**（只有重试时才清），于是整个 App
     * 生命周期都在用同一张早已被消费掉的指纹 —— 首屏偶尔撞上 13 条，
     * 之后翻页、下拉刷新全部返回空。这就是「Mac 版能全显示、安卓版不行」的原因：
     * Mac 版用的是登录态 + 不复用指纹。
     *
     * 所以这里改成**按请求取指纹**：每次 [fetchBili] 领一张新的，请求结束即丢。
     * 多一次 `/x/frontend/finger/spi` 请求（十几毫秒、无登录要求）换来稳定出数据，
     * 这个交换是划算的。
     */
    private fun newBiliBuvid(): Pair<String, String>? {
        val text = runCatching {
            val request = Request.Builder()
                .url("https://api.bilibili.com/x/frontend/finger/spi")
                .get()
                .header("User-Agent", BILI_UA)
                .build()
            client.newCall(request).execute().use { it.body?.string() }
        }.getOrNull().orEmpty()
        val data = runCatching {
            JsonParser().parse(text).asJsonObject.getAsJsonObject("data")
        }.getOrNull()
        val b3 = data?.let { objString(it, "b_3") }.orEmpty()
        val b4 = data?.let { objString(it, "b_4") }.orEmpty()
        if (b3.isBlank() || b4.isBlank()) {
            Log.w(TAG, "B站 buvid 获取失败，动态接口可能返回 412")
            return null
        }
        return b3 to b4
    }

    /** 拼 Cookie。指纹由调用方传入，见 [newBiliBuvid] 里关于「不能复用」的说明。 */
    private fun biliCookie(buvid: Pair<String, String>?): String {
        val parts = mutableListOf<String>()
        // 已登录态优先：SESSDATA 是放行率最高的一项
        sessData?.takeIf { it.isNotBlank() }?.let { parts += "SESSDATA=$it" }
        if (buvid != null) {
            parts += "buvid3=${buvid.first}"
            parts += "buvid4=${buvid.second}"
        }
        return parts.joinToString("; ")
    }

    /**
     * 一条动态。
     *
     * @param id 全局唯一键（`"bili_<dynamic_id>"` / `"hanser_<post_id>"`），用作列表 key 与去重。
     * @param source 来源标识：`"bili"` / `"hanser"`。
     * @param title 标题；B 站纯图/转发动态可能没有，这时用正文首行兜底。
     * @param body 正文（纯文本，已把表情/超链接占位符清理过）。
     * @param author 作者名。
     * @param avatar 作者头像 URL。
     * @param images 配图（竖版卡片里取第一张当封面）。
     * @param timestampMs 发布时间（毫秒），解析失败为 0。
     * @param timeText 展示用时间文案（"刚刚" / "3 小时前" / "11-12"）。
     * @param likeCount 点赞数，未知为 -1。
     * @param replyCount 评论数，未知为 -1。
     * @param url 原文链接（点击卡片时打开）。
     * @param videoUrl 视频播放地址；非空表示这条带视频（含转发），点卡片进视频详情页。
     * @param cover 视频/文章封面；图片类不填（那类直接用 [images]）。卡片在 [images]
     *   为空时退回用它，避免视频/文章卡退化成纯文字块。
     */
    data class DynamicItem(
        val id: String,
        val source: String,
        val title: String,
        val body: String,
        val author: String,
        val avatar: String,
        val images: List<String>,
        val timestampMs: Long,
        val timeText: String,
        val likeCount: Int,
        val replyCount: Int,
        val url: String,
        /** 作者 uid（B 站动态 `module_author.mid` / 憨社帖子 `author.uid`；点赞接口要用）。 */
        val authorUid: Long = 0L,
        /**
         * 当前登录用户是否已赞这条动态（B 站 `module_stat.like.status` / 憨社 `liked`；2026-12-15 接入）。
         *
         * B 站列表接口匿名请求该字段恒 false（已点赞对齐），所以列表里的 [liked] 只认
         * 登录态返回的 `status:true` 与本地回执 [likedOverlayOf]；详情页进入时再用
         * [biliDynamicLiked] 走登录态 detail 接口核对。
         */
        val liked: Boolean = false,
        val videoUrl: String = "",
        val cover: String = "",
        /**
         * 正文里的表情映射：`"[笑]" -> "https://i0.hdslb.com/...png"`。
         *
         * 2026-12-11 用户「动态页没适配哔哩哔哩的表情，参考播放界面评论区来优化」。
         * B 站动态正文里的表情就是纯文本 `[表情名]`，图片地址在同一条的
         * `rich_text_nodes[].emoji.icon_url` 里 —— 接口不会自动替换，客户端得自己拼。
         * 憨社（2550505）没有表情体系，那边恒为空。
         */
        val emotes: kotlin.collections.Map<String, String> = emptyMap(),
        /**
         * 转发动态的**原帖**（`DYNAMIC_TYPE_FORWARD` 才有）。
         *
         * 2026-12-11 用户「有些动态是 hanser 转发别人的，这时候会显示不出原帖的内容，
         * 只显示了 hanser 转发时附带的表情。原内容要显示在卡片里面，加一层嵌套去显示原帖」。
         *
         * B 站转发动态的 `orig`（在 item 顶层，**不在** module_dynamic 里）是一条**完整**的动态
         * 结构，字段与顶层 item 完全同构 —— 所以这里直接嵌一个 [DynamicItem] 递归承载，
         * UI 层再画一层嵌套卡。为 null 表示不是转发，或原帖已被删除/屏蔽（`orig` 缺失）。
         *
         * 注意：嵌套层只要头像/名字/正文/图片，**不显示**平台标识与点赞评论行，
         * 也不该继续递归（B 站不允许多层转发）—— 解析时 orig 自身不再取 orig。
         */
        val orig: DynamicItem? = null,
        /** 评论区 oid（B 站取 basic.comment_id_str / rid_str；为空时退回 id_str）。 */
        val replyOid: String = "",
        /** 评论区 type（B 站取 basic.comment_type；缺失时按 17 兜底）。 */
        val replyType: Int = 17,
        /**
         * 共创作品的参与者（名字 + 头像），**首位是 Hanser**。
         *
         * 2026-12-14 用户「抖音有些视频能共创，要把 Hanser 的头像放在最前面，其他人的放在右侧底部，
         * 被 Hanser 的头像覆盖着堆叠；名字 Hanser 在前，其他人用顿号跟在后面」。
         *
         * 抖音共创作品的 `author` 是**对方**，Hanser 挂在 `cooperation_info.co_creators[]` 里
         * （`role_title` 如「出镜」）。解析时把两边合并并按 `HANSER_SEC_UID` 排序，
         * UI 再据此刻画头像堆叠与名字。为空表示非共创，界面只画 [author] + [avatar]。
         */
        val coAuthors: List<CoAuthor> = emptyList(),
        /**
         * B 站动态接口里的「直播中」卡（`DYNAMIC_TYPE_LIVE_RCMD`，主体在
         * `modules.module_dynamic.major.live_rcmd.live_play_info`）：房间号。
         *
         * 2026-12-18 用户「下面那个没文字的是动态监听的直播卡片，看看能不能识别状态后
         * 文字里显示直播中」：这类条目在列表里和普通动态一样只有封面 + 文案，没有
         * 「直播中」标识，分不清是直播卡还是普通动态。数据层解析出房间号，UI 据此
         * 在作者行右侧补一枚「直播中」胶囊。
         *
         * 0 = 不是直播卡（普通动态）。
         */
        val liveRoomId: Long = 0L,
    ) {
        /** 共创参与者。 */
        data class CoAuthor(val name: String, val avatar: String)
    }

    /**
     * 一次拉取的结果。
     *
     * @param items 合并排序后的动态（可能为空）。
     * @param error 失败原因；**只在两边都没能返回任何内容**时非空。
     *   一边成功一边失败时列表照常展示，不打扰用户。
     */
    data class LoadResult(val items: List<DynamicItem>, val error: String?)

    /**
     * 翻页游标。
     *
     * 三个来源的分页语义不同，所以在外面套一层统一游标：
     *  - B 站是**不透明 offset**（`data.offset`，一个十九位的字符串数字），首次传空串；
     *  - 2550505 是**页码**（`page=1,2,3...`），每页固定 10 条；
     *  - 抖音是 **max_cursor**（上一页末尾的时间戳游标），首页传 0（2026-12-14 接入）。
     *
     * @param biliOffset 下一批 B 站动态的 offset；null = B 站已到底或尚未开始。
     * @param hanserPage 下一批憨社动态的页码；null = 憨社已到底。
     * @param douyinCursor 下一批抖音作品的 max_cursor；null = 抖音未配置 / 已到底 / 尚未开始。
     */
    data class Cursor(
        val biliOffset: String? = "",
        val hanserPage: Int? = 1,
        val douyinCursor: Long? = 0L,
    ) {
        /** 三边都到底了。 */
        val exhausted: Boolean get() = biliOffset == null && hanserPage == null && douyinCursor == null
    }

    /**
     * 一批动态。
     *
     * @param items 本批合并排序后的动态。
     * @param next 下一批的游标；[Cursor.exhausted] 为 true 表示没有更多了。
     * @param error 失败原因；只在**两边都没能返回任何内容**时非空。
     * @param biliError B 站那一路的失败原因（2026-12-09 新增）。另一边有数据时界面
     *   照样出内容，但要能提示「B 站那一路挂了」，否则用户只看到憨社那几条、
     *   根本不知道 B 站动态被吞了（用户「我的哔哩哔哩动态怎么看不到了」）。
     * @param douyinError 抖音那一路的失败原因（2026-12-14 接入）。未配置 Cookie 时不请求、
     *   此项为 null —— 「没配置」不算失败，不打扰用户。
     * @param douyinAuthExpired 抖音那一路是否因「登录已失效」失败（2026-12-15 接入失效提醒）：
     *   动态页据此清掉抖音登录态并发 [com.sennagiapp.mgaide.data.douyin.DouyinLoginExpiredNotifier]。
     */
    data class Page(
        val items: List<DynamicItem>,
        val next: Cursor,
        val error: String?,
        val biliError: String? = null,
        val douyinError: String? = null,
        val douyinAuthExpired: Boolean = false,
    )

    /**
     * 拉一批动态并合并排序，带失败原因。
     *
     * 两个来源用 [coroutineScope] + async 并发拉，任何一个失败不影响另一边。
     *
     * 2026-12-03 用户报「动态页显示不出来」：原来这里用 `runCatching{}.getOrElse{ emptyList() }`
     * 把异常全吞了，两边都失败时调用方只拿到空列表，界面一律显示「暂无动态」——
     * 分不清「真没动态」和「网络挂了」，也没法重试判断。所以改成把失败原因带出去。
     * （B 站动态接口对无 cookie 的请求常年返回 412，属已知反爬；这时只要 2550505 有数据就不报错。）
     *
     * 2026-12-03 用户「动态那一块为什么不显示所有内容」：原来两个接口都只取第一页
     * （B 站 `offset=""`、憨社 `page=1`），界面也没有加载更多，所以永远只看到
     * 「B 站 13 条 + 憨社 10 条」。实测两边**都支持翻页**（B 站 `has_more`/`offset`、
     * 憨社 `page` 递增，翻页后 id 无重叠），于是这层改成游标式增量加载。
     */
    suspend fun load(cursor: Cursor = Cursor()): Page = withContext(Dispatchers.IO) {
        coroutineScope {
            // 各路统一成 Result<*> 的形状再合并，避免 BiliBatch / List 类型打架。
            // null 表示「这一侧已到底，本轮不请求」。
            //
            // 必须先起 Deferred 再统一 await：原来写成 `async { }.await()` 连着两行，
            // 等于串行（起一个、等它跑完、再起下一个），白白浪费一半等待时间。
            val biliDeferred = async {
                cursor.biliOffset?.let { off -> runCatching { fetchBili(off) } }
            }
            val hanserDeferred = async {
                cursor.hanserPage?.let { page -> runCatching { fetch2550505(page) } }
            }
            // 未配置抖音 Cookie 时 cursor 为 null，不请求
            val douyinDeferred = async {
                cursor.douyinCursor?.let { mc -> runCatching { fetchDouyin(mc) } }
            }
            val biliResult = biliDeferred.await()
            val hanserResult = hanserDeferred.await()
            val douyinResult = douyinDeferred.await()
            biliResult?.exceptionOrNull()?.let { Log.w(TAG, "B站动态拉取失败", it) }
            hanserResult?.exceptionOrNull()?.let { Log.w(TAG, "2550505 动态拉取失败", it) }
            douyinResult?.exceptionOrNull()?.let { Log.w(TAG, "抖音动态拉取失败", it) }

            val biliBatch = biliResult?.getOrNull()
            val hanserItems = hanserResult?.getOrNull().orEmpty()
            val douyinBatch = douyinResult?.getOrNull()
            val items = (biliBatch?.items.orEmpty() + hanserItems + douyinBatch?.items.orEmpty())
                .sortedByDescending { it.timestampMs }

            Page(
                items = items,
                next = Cursor(
                    // 拉取失败（null 分支走到 ?: cursor.xxx）时保留原游标，
                    // 允许用户重试同一页 —— 否则一次网络抖动就永久丢一段。
                    biliOffset = when {
                        biliBatch == null -> cursor.biliOffset
                        biliBatch.hasMore && biliBatch.nextOffset != null -> biliBatch.nextOffset
                        else -> null
                    },
                    // 憨社没有 has_more，靠「本页空了」判断到底；未满 10 条也当到底。
                    hanserPage = when {
                        hanserResult?.isFailure == true -> cursor.hanserPage
                        hanserItems.isEmpty() -> null
                        hanserItems.size < HANSER_PAGE_SIZE -> null
                        else -> cursor.hanserPage?.plus(1)
                    },
                    // 抖音：失败保留原游标供重试；has_more 且有 next 才推进
                    douyinCursor = when {
                        douyinBatch == null -> cursor.douyinCursor
                        douyinBatch.hasMore && douyinBatch.nextMaxCursor != null -> douyinBatch.nextMaxCursor
                        else -> null
                    },
                ),
                error = if (items.isNotEmpty()) null else {
                    biliResult?.exceptionOrNull()?.message
                        ?: hanserResult?.exceptionOrNull()?.message
                        ?: douyinResult?.exceptionOrNull()?.message
                },
                // B 站那一路失败时单独带出来：即使憨社有数据（items 非空、
                // error 为 null），界面也还能知道「B 站挂了」。
                biliError = biliResult?.exceptionOrNull()?.message,
                douyinError = douyinResult?.exceptionOrNull()?.message,
                douyinAuthExpired = douyinResult?.exceptionOrNull()
                    is com.sennagiapp.mgaide.data.douyin.DouyinDynamicSource.DouyinAuthExpiredException,
            )
        }
    }

    /** 只取列表的旧入口（首页）。 */
    suspend fun loadAll(): List<DynamicItem> = load().items

    // ─── B 站 ────────────────────────────────────────────────────────────────

    /**
     * B 站空间动态。
     *
     * 接口返回 `data.items[]`，每项：
     *  - `id_str` 动态 id
     *  - `type` DYNAMIC_TYPE_AV / DRAW / WORD / FORWARD / ARTICLE ...
     *  - `modules.module_author`：pub_ts(秒)、name、face
     *  - `modules.module_dynamic.desc.text` 正文
     *  - `modules.module_dynamic.major`：opus / draw / archive / article，取标题与配图
     *  - `modules.module_stat`：comment.count、like.count
     *
     * 2026-12-03 用户报「动态页显示不出来」，这路**其实从来没成功过**，排查结论：
     *  ① 必须**桌面 UA**，移动端 UA 无条件 412（见 [BILI_UA]）；
     *  ② 必须带 `buvid3`/`buvid4` 设备指纹，且**每次请求都要换新的**（见 [newBiliBuvid]）；
     *  ③ 必须做 **wbi 签名**（`w_rid` + `wts`），否则稳定返回 `-352` 风控，重试无用；
     *  ④ 必须带 `offset` 参数（首次传空串），否则 `code=0` 但 `items` 为空。
     * 四条同时满足才拿得到数据。原来一条都没有，所以界面一直只靠憨社那一路撑着，
     * 它一抖动整页就空白。
     *
     * 2026-12-10 修「安卓版显示不全」（Mac 版正常）：上面 ④ 说的「空 items」有两种成因，
     * 一种是参数缺失（永久性），另一种是**指纹被消费**（一次性，换指纹即好）。之前把两种
     * 混为一谈，指纹又全程复用，于是首屏撞上一次之后就再也拿不到数据。现在每次重试都
     * 领一张新指纹，见 [newBiliBuvid] 里的实测记录。
     */
    private fun fetchBili(offset: String): BiliBatch {
        var resp: JsonObject? = null
        var lastCode = 0
        var lastMessage = ""
        for (attempt in 0 until BILI_MAX_ATTEMPTS) {
            if (attempt > 0) {
                // 换签名；指纹本来每次就新领，这里不用动
                wbiKey = null
                runCatching { Thread.sleep(200L * attempt) }
            }
            val r = biliSignedGet(
                "https://api.bilibili.com/x/polymer/web-dynamic/v1/feed/space",
                linkedMapOf(
                    "host_mid" to BILI_UID.toString(),
                    // offset 必须出现（首页传空串），否则服务端返回空 items
                    "offset" to offset,
                ).apply {
                    // ⚠️ `features` 只在首页（offset 为空）传，翻页时**必须去掉**。
                    //
                    // 2026-12-10 实测（第 1 页给出 offset=1257874377772367908 后逐项对照）：
                    //   offset + features  -> items=0   ← 带 features 翻页恒为空
                    //   offset 单独        -> items=11  ← 正确
                    //   offset + type=all  -> items=0
                    // 服务端对带 features 的翻页请求不报错，只安静地给空数组，客户端完全
                    // 分辨不出来 —— 这就是「动态只显示到 8 月 24 日、再往下就没了」的根因：
                    // 首页 13 条之后每一次翻页都是空，游标被判到底。
                    if (offset.isBlank()) {
                        put("features", "itemOpusStyle,listOnlyfans,opusBigCover,onlyfansVote")
                    }
                },
                buvid = newBiliBuvid(),
            ) ?: continue
            lastCode = objInt(r, "code")
            lastMessage = objString(r, "message")
            if (lastCode != 0) {
                Log.w(TAG, "B站动态第 ${attempt + 1} 次失败 code=$lastCode msg=$lastMessage")
                continue
            }
            val arr = r.getAsJsonObject("data")?.getAsJsonArray("items")
            if (arr != null && arr.size() > 0) {
                resp = r
                break
            }
            Log.w(TAG, "B站动态第 ${attempt + 1} 次返回空列表（指纹被消费），换指纹重试")
        }
        val r = resp ?: run {
            if (lastCode != 0) throw java.io.IOException("B站动态 code=$lastCode $lastMessage")
            // 三轮全是「code=0 但 items=[]」。这不是「到底了」，只有两种解释：
            //   ① 匿名指纹被连续消费（见 [newBiliBuvid] 的实测）；
            //   ② 签名/指纹组合失效。
            // 两种都该**抛出去**，让界面出现「B 站那一路失败」而不是假装没内容 ——
            // 否则用户只看到憨社那 10 条，永远不知道 B 站挂了。
            //
            // 2026-12-10 改：原来翻页（offset 非空）时的空会被当成「真到底」安静返回，
            // 于是只要翻页那一下撞上指纹被消费，就**永久**停在那一页 —— B 站那边
            // 明明还有十几页，界面却再也不往下拉了。这正是「显示不全」的第二个成因。
            // 现在一律抛出，由上层保留原游标供下次重试（见 load 里的 next 计算）。
            throw java.io.IOException("B站动态返回空列表（疑似风控）")
        }
        val data = r.getAsJsonObject("data")
            ?: throw java.io.IOException("B站动态返回格式异常")
        val items = data.getAsJsonArray("items")
            ?: throw java.io.IOException("B站动态返回格式异常")
        Log.w(TAG, "B站动态 offset=${offset.ifBlank { "首页" }} 原始 ${items.size()} 条")
        // has_more 是布尔字段；offset 是下一页游标（不透明十九位数字串）。
        // 两者缺一就不认为还有下一页 —— 宁可少翻也不要空转请求。
        val hasMore = runCatching {
            data.get("has_more")?.takeIf { it.isJsonPrimitive }?.asBoolean ?: false
        }.getOrDefault(false)
        val nextOffset = objString(data, "offset").takeIf { it.isNotBlank() }

        val parsed = items.mapNotNull { el ->
            runCatching { parseBiliItem(el.asJsonObject) }
                .onFailure {
                    Log.w(TAG, "B站动态单条解析失败: ${it.javaClass.simpleName}: ${it.message}")
                }
                .getOrNull()
        }
        Log.w(TAG, "B站动态解析出 ${parsed.size}/${items.size()} 条 hasMore=$hasMore")
        return BiliBatch(parsed, hasMore = hasMore && nextOffset != null, nextOffset = nextOffset)
    }

    /**
     * 把一条 B 站动态 JSON 解析成 [DynamicItem]；解析不出来（id 非法）返回 null。
     *
     * 2026-12-11 从 [fetchBili] 的 mapNotNull 里整段抽出，原因是**转发动态的原帖**
     * （`orig`）与顶层 item 完全同构，需要同一套解析逻辑递归复用。抽出前这段代码
     * 只会处理顶层，转发动态的 `orig` 从来没人读，于是「只显示了 hanser 转发时附带的表情，
     * 原帖内容看不到」。
     *
     * @param allowOrig 是否读取本条的 `orig`（转发原帖）。顶层传 true；解析原帖自身时
     *   传 false —— B 站不允许多层转发，`orig.orig` 恒为 null，不递归也省一次解析。
     */
    private fun parseBiliItem(item: JsonObject, allowOrig: Boolean = true): DynamicItem? {
        val idStr = objString(item, "id_str").ifBlank {
            objLong(item, "id").toString()
        }
        if (idStr.isBlank() || idStr == "0") return null

        // 2026-12-09 四个 tab：B 站这条 `type` 就是内容形态，
        // DYNAMIC_TYPE_AV / DRAW / WORD / ARTICLE / AUDIO / FORWARD ...
        val modules = item.childObj("modules")
        val author = modules.childObj("module_author")
        val dynamic = modules.childObj("module_dynamic")
        val stat = modules.childObj("module_stat")
        // B 站已点赞对齐（2026-12-15）：`feed/space` 匿名请求 `like.status` 恒 false，
        // 只有登录态请求才可信 —— 列表里只认登录态下的 true，其余由详情页 detail 接口核对。
        val likeEl = stat?.get("like")?.takeIf { it.isJsonObject }?.asJsonObject
        val likeStatus = likeEl?.get("status")?.takeIf { it.isJsonPrimitive }?.asBoolean == true
        val likedList = likeStatus && sessData?.isNotBlank() == true

        // 动态评论区真实口径（2026-12-15 实测确认）：
        // basic.comment_id_str 是评论 oid，basic.comment_type 是评论 type。
        // 旧版误用 id_str + type=17，接口恒回 -404「啥都木有」。
        val basic = item.childObj("basic")
        val replyOid = basic?.let { objString(it, "comment_id_str").ifBlank { objString(it, "rid_str") } }.orEmpty()
        val replyType = basic?.let { objInt(it, "comment_type") }.let { if (it == null || it <= 0) 17 else it }

        val pubTs = author?.let { objLong(it, "pub_ts") } ?: 0L
        val timestampMs = if (pubTs > 0) pubTs * 1000L else 0L

        val descText = dynamic.childObj("desc")?.let { objString(it, "text") }.orEmpty()

        // major 里可能是 opus / draw / archive / article，标题与配图各自取
        val major = dynamic.childObj("major")
        val opus = major.childObj("opus")
        val draw = major.childObj("draw")
        val archive = major.childObj("archive")
        val article = major.childObj("article")

        val title = sequenceOf(
            opus.childObj("title")?.let { objString(it, "text") },
            archive?.let { objString(it, "title") },
            article?.let { objString(it, "title") },
        ).firstOrNull { !it.isNullOrBlank() }.orEmpty()

        // 配图：opus.pics[].url / draw.items[].src / archive.cover / article.covers[]
        val images = buildList {
            opus?.childArr("pics")?.forEach { pic ->
                runCatching { pic.asJsonObject }.getOrNull()?.let { add(objString(it, "url")) }
            }
            draw?.childArr("items")?.forEach { pic ->
                runCatching { pic.asJsonObject }.getOrNull()?.let { add(objString(it, "src")) }
            }
            archive?.let { add(objString(it, "cover")) }
            article?.childArr("covers")?.forEach { add(it.asString) }
        }.filter { it.isNotBlank() }
            // B 站封面一律返回 http:// 明文，而应用开了
            // usesCleartextTraffic=false + 域名白名单，明文图会被直接拦掉（卡片只剩灰块）。
            // 实测 i0/i1/i2.hdslb.com 全部支持 https，统一升级协议即可。
            .map { it.toHttps() }

        // opus 的正文在 major.opus.summary.text，desc.text 常常是空的
        val opusSummary = opus.childObj("summary")?.let { objString(it, "text") }
        val text = descText.ifBlank { opusSummary.orEmpty() }

        // ── 正文表情映射（2026-12-11）─────────────────────────────
        //
        // B 站动态正文里的表情是纯文本 `[表情名]`，图片地址在
        // `rich_text_nodes[]` 里 type == RICH_TEXT_NODE_TYPE_EMOJI 的节点上：
        //   { "text": "[笑]", "emoji": { "icon_url": "https://i0.hdslb.com/…png" } }
        // 不处理的话卡片上就是一串 `[笑]` 中括号，与评论区观感割裂。
        //
        // desc 与 opus.summary 两处都要收（纯图动态正文在 opus 里），
        // 合并成一个映射表交给 UI 层切段渲染。
        val emotes = buildMap {
            listOfNotNull(dynamic.childObj("desc"), opus.childObj("summary")).forEach { src ->
                src.childArr("rich_text_nodes")?.forEach { node ->
                    val n = runCatching { node.asJsonObject }.getOrNull() ?: return@forEach
                    if (objString(n, "type") != "RICH_TEXT_NODE_TYPE_EMOJI") return@forEach
                    val key = objString(n, "text")
                    val url = n.childObj("emoji")?.let { objString(it, "icon_url") }.orEmpty()
                    if (key.isNotBlank() && url.isNotBlank()) {
                        put(key, url.toHttps())
                    }
                }
            }
        }

        // ── 视频 / 音频 / 文章的主体信息（四个 tab 的分类依据）──
        //
        // 视频：`major.archive` 给 `bvid` + `title` + `cover`。
        // 播放页要的是完整视频地址，统一拼 `https://www.bilibili.com/video/<bvid>`，
        // 与「毛怪小镇」跳视频那条路由（Route.VideoPlayer）同一形态。
        val bvid = archive?.let { objString(it, "bvid") }.orEmpty()
        val videoUrl = if (bvid.isNotBlank()) {
            "https://www.bilibili.com/video/$bvid"
        } else {
            ""
        }
        // 音频：`DYNAMIC_TYPE_AUDIO` 的主体在 major.opus 里（只有一张封面），
        // 没有稳定的直链可取，所以只归到音频 tab、不提供跳转。
        val articleCover = article?.let { objString(it, "cover") }.orEmpty()
            .ifBlank {
                article?.childArr("covers")?.firstOrNull()?.let { runCatching { it.asString }.getOrDefault("") }
                    .orEmpty()
            }
        val cover = sequenceOf(
            archive?.let { objString(it, "cover") },
            articleCover,
            images.firstOrNull(),
        ).firstOrNull { !it.isNullOrBlank() }.orEmpty().toHttps()

        // ── 直播中卡片（2026-12-18）───────────────────────────────
        //
        // B 站动态接口把「正在直播」的 UP 主也塞成一条动态（`type` 为
        // `DYNAMIC_TYPE_LIVE_RCMD`，`module_author.pub_action` 是「直播了」）。
        // 主体在 `major.live_rcmd` 里，注意 **`live_rcmd.content` 是一段 JSON 字符串**，
        // 不是对象 —— 真实结构：
        //   live_rcmd: { reserve_type: 0, content: "{\"type\":1,\"live_play_info\":{
        //     \"room_id\":48743, \"live_status\":1, \"title\":\"...\", \"cover\":\"...\" }}" }
        // 直接 childObj("live_play_info") 恒为 null（这正是第一版解析拿不到房间号、
        // 界面上没出现「直播中」胶囊的原因），必须先把 content 字符串再解析成 JsonObject。
        // 它和普通动态长得一样（封面 + 文案，desc 为 null），界面上没有任何标识。
        // 解析出房间号交给 UI 画「直播中」胶囊，一眼能认出。
        val liveRcmdContent = major.childObj("live_rcmd")?.let { objString(it, "content") }.orEmpty()
        val livePlayInfo = if (liveRcmdContent.isNotBlank()) {
            runCatching {
                JsonParser().parse(liveRcmdContent).asJsonObject.childObj("live_play_info")
            }.getOrNull()
        } else {
            null
        }
        val liveRoomId = livePlayInfo?.let { objLong(it, "room_id") }?.takeIf { it > 0L } ?: 0L

        // ── 转发动态的原帖（2026-12-11）───────────────────────────
        //
        // B 站把被转发的那条原帖放在 **item 顶层的 `orig`**（不在 module_dynamic 里），
        // 结构与顶层 item 完全同构，直接递归 [parseBiliItem] 得到嵌套的 DynamicItem。
        // 原帖删除/被屏蔽时 `orig` 为 null；解析原帖时也传 allowOrig = false 断掉递归。
        val orig = if (allowOrig) {
            item.childObj("orig")?.let { o ->
                runCatching { parseBiliItem(o, allowOrig = false) }
                    .onFailure {
                        Log.w(TAG, "B站动态原帖解析失败: ${it.javaClass.simpleName}: ${it.message}")
                    }
                    .getOrNull()
            }
        } else {
            null
        }

        return DynamicItem(
            id = "bili_$idStr",
            source = "bili",
            title = title.ifBlank { text.lineSequence().firstOrNull().orEmpty() },
            body = text,
            author = author?.let { objString(it, "name") }.orEmpty().ifBlank { "Hanser" },
            avatar = author?.let { objString(it, "face") }.orEmpty().toHttps(),
            images = images,
            timestampMs = timestampMs,
            timeText = relativeTime(timestampMs),
            likeCount = stat.childObj("like")?.let { objInt(it, "count") } ?: -1,
            replyCount = stat.childObj("comment")?.let { objInt(it, "count") } ?: -1,
            url = "https://t.bilibili.com/$idStr",
            authorUid = author?.let { objLong(it, "mid") } ?: 0L,
            liked = likedList,
            videoUrl = videoUrl,
            cover = cover,
            emotes = emotes,
            orig = orig,
            replyOid = replyOid,
            replyType = replyType,
            liveRoomId = liveRoomId,
        )
    }

    /** B 站单页结果。`hasMore`/`nextOffset` 直接来自 `data.has_more` / `data.offset`。 */
    private data class BiliBatch(
        val items: List<DynamicItem>,
        val hasMore: Boolean,
        val nextOffset: String?,
    )

    /**
     * 查询一条 B 站动态当前登录用户是否已赞（2026-12-15 已点赞对齐）。
     *
     * `GET x/polymer/web-dynamic/v1/detail?id=<动态id>`，带 SESSDATA Cookie + 新 buvid，
     * 读 `data.item.modules.module_stat.like.status`。匿名请求该字段恒 false，必须登录态；
     * 未登录 / 失败返回 null（界面保持原判断）。
     */
    suspend fun biliDynamicLiked(
        dynId: String,
        sessData: String,
    ): Boolean? = withContext(Dispatchers.IO) {
        if (dynId.isBlank() || sessData.isBlank()) return@withContext null
        runCatching {
            val request = Request.Builder()
                .url("https://api.bilibili.com/x/polymer/web-dynamic/v1/detail?id=" + Uri.encode(dynId))
                .get()
                .header("User-Agent", BILI_UA)
                .header("Referer", "https://t.bilibili.com/$dynId")
                .header("Cookie", biliCookie(newBiliBuvid()))
                .build()
            val text = client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "B站动态详情 HTTP ${resp.code} dynId=$dynId")
                    return@runCatching null
                }
                resp.body?.string().orEmpty()
            }
            val root = runCatching { JsonParser().parse(text).asJsonObject }.getOrNull() ?: return@runCatching null
            val code = objInt(root, "code")
            if (code != 0) {
                Log.w(TAG, "B站动态详情失败 code=$code dynId=$dynId")
                return@runCatching null
            }
            val item = root.childObj("data")?.childObj("item") ?: return@runCatching null
            val like = item.childObj("modules")?.childObj("module_stat")?.childObj("like") ?: return@runCatching null
            val st = like.get("status")?.takeIf { it.isJsonPrimitive } ?: return@runCatching null
            st.asBoolean
        }.getOrElse { t ->
            Log.w(TAG, "B站动态详情异常 dynId=$dynId", t)
            null
        }
    }

    /**
     * 哔哩哔哩动态点赞 / 取消赞（2026-12-15 接入；此前详情页点赞只是本地翻转，根本没发请求）。
     *
     * `POST api.bilibili.com/x/dynamic/feed/dyn/thumb?csrf=<bili_jct>`，JSON 体
     * `{"dyn_id_str":"<动态id>","up":1|2}`（1 点赞 / 2 取消赞），Cookie 带 SESSDATA + bili_jct。
     */
    suspend fun biliLikeDynamic(
        dynId: String,
        like: Boolean,
        sessData: String,
        csrf: String,
    ): Boolean = withContext(Dispatchers.IO) {
        if (dynId.isBlank() || sessData.isBlank() || csrf.isBlank()) return@withContext false
        runCatching {
            val body = """{"dyn_id_str":"$dynId","up":${if (like) 1 else 2}}"""
                .toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url("https://api.bilibili.com/x/dynamic/feed/dyn/thumb?csrf=" + Uri.encode(csrf))
                .post(body)
                .header("User-Agent", BILI_UA)
                .header("Referer", "https://t.bilibili.com/")
                .header("Origin", "https://t.bilibili.com")
                .header("Cookie", "SESSDATA=$sessData; bili_jct=$csrf")
                .build()
            val text = client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "B站动态点赞 HTTP ${resp.code}")
                    return@runCatching false
                }
                resp.body?.string().orEmpty()
            }
            val root = runCatching { JsonParser().parse(text).asJsonObject }.getOrNull()
            val code = root?.let { objInt(it, "code") } ?: -1
            if (code != 0) Log.w(TAG, "B站动态点赞失败 code=$code dynId=$dynId like=$like")
            code == 0
        }.getOrElse { t ->
            Log.w(TAG, "B站动态点赞异常 dynId=$dynId", t)
            false
        }
    }

    /**
     * 毛怪俱乐部（2550505.com）帖子点赞 / 取消赞（2026-12-15 接入）。
     *
     * 与 MG Club 同一套接口：`POST /post/like/{postId}`，JSON 体
     * `{"author":<作者uid>,"liked":<当前是否已赞>}`（服务端按「当前状态」翻转）；
     * 登录态是 `mg_auth` 里的 Cookie（`token=…`）加官方 hash 签名头：
     * `hash = SHA256(path + body + token)`（body 为空时用字面量 "undefined"）。
     */
    suspend fun hanserLikePost(
        postId: Long,
        authorUid: Long,
        currentlyLiked: Boolean,
        token: String,
    ): Boolean = hanserLikePostCode(postId, authorUid, currentlyLiked, token) == 0

    /**
     * 毛怪俱乐部（2550505.com）帖子点赞状态码：
     * `0` 成功；`401` 登录态失效（服务端返 `{"code":401,"msg":"用户未登陆或登陆已过期…"}`）；
     * `-1` 其他失败（网络异常 / 其他业务码）。
     */
    suspend fun hanserLikePostCode(
        postId: Long,
        authorUid: Long,
        currentlyLiked: Boolean,
        token: String,
    ): Int = withContext(Dispatchers.IO) {
        if (postId <= 0L || token.isBlank()) return@withContext -1
        runCatching {
            val path = "/post/like/$postId"
            val body = """{"author":$authorUid,"liked":$currentlyLiked}"""
            val hash = java.security.MessageDigest.getInstance("SHA-256")
                .digest((path + body + token).toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
            val request = Request.Builder()
                .url("https://2550505.com$path")
                .post(body.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("User-Agent", UA)
                .header("Accept", "application/json")
                .header("Cookie", "token=$token")
                .header("hash", hash)
                .header("authorization", java.util.UUID.randomUUID().toString())
                .header("X-Client-Version", "980167e")
                .header("Referer", "https://2550505.com/post/$postId")
                .header("Origin", "https://2550505.com")
                .build()
            val text = client.newCall(request).execute().use { resp ->
                if (resp.code == 401) return@runCatching 401
                if (!resp.isSuccessful) {
                    Log.w(TAG, "憨社点赞 HTTP ${resp.code} postId=$postId")
                    return@runCatching -1
                }
                resp.body?.string().orEmpty()
            }
            val root = runCatching { JsonParser().parse(text).asJsonObject }.getOrNull()
            val code = root?.let { objInt(it, "code") } ?: -1
            if (code != 0) Log.w(TAG, "憨社点赞失败 code=$code postId=$postId liked=$currentlyLiked")
            when (code) {
                0 -> 0
                401 -> 401
                else -> -1
            }
        }.getOrElse { t ->
            Log.w(TAG, "憨社点赞异常 postId=$postId", t)
            -1
        }
    }

    /**
     * 动态点赞统一入口（2026-12-15 用户「动态页的列表直接能够触发点赞，抖音的点下去后
     * 提示抖音需要自行在 app 内点赞」）：列表卡与帖子详情页共用，按来源分发。
     *
     * - bili：`biliLikeDynamic`（需 B 站登录态，取 SESSDATA + csrf）
     * - hanser：`hanserLikePost`（需毛怪 token；dynId 形如 `hanser_<postId>`）
     * - douyin：不支持 —— 返回 [LikeResult.UNSUPPORTED_DOUYIN]，界面提示用户去抖音 App 内点赞
     *
     * 返回结果由界面层决定是否回滚乐观更新 + 弹什么提示。
     */
    enum class LikeResult { SUCCESS, NEED_BILI_LOGIN, NEED_MG_LOGIN, MG_EXPIRED, UNSUPPORTED_DOUYIN, FAILED }

    suspend fun likeDynamic(
        context: android.content.Context,
        source: String,
        dynId: String,
        authorUid: Long,
        nextLiked: Boolean,
    ): LikeResult {
        return when (source) {
            PLATFORM_BILI -> {
                val session = runCatching { com.sennagiapp.mgaide.data.bili.BiliAuth.session(context) }.getOrNull()
                    ?: return LikeResult.NEED_BILI_LOGIN
                val id = dynId.removePrefix("bili_")
                if (biliLikeDynamic(dynId = id, like = nextLiked, sessData = session.sessData, csrf = session.csrf)) {
                    LikeResult.SUCCESS
                } else LikeResult.FAILED
            }
            "hanser" -> {
                val prefs = context.applicationContext.getSharedPreferences(
                    com.sennagiapp.mgaide.data.local.PrefsFiles.Auth, android.content.Context.MODE_PRIVATE
                )
                val token = mgToken(prefs) ?: return LikeResult.NEED_MG_LOGIN
                val postId = dynId.removePrefix("hanser_").toLongOrNull() ?: return LikeResult.FAILED
                // 接口按「当前状态」翻转，传点击前的状态
                when (hanserLikePostCode(postId = postId, authorUid = authorUid, currentlyLiked = !nextLiked, token = token)) {
                    0 -> LikeResult.SUCCESS
                    401 -> {
                        // 登录态过期：登记进失效平台（动态页顶部「绑定平台已失效」卡片）
                        com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.markExpired("hanser")
                        LikeResult.MG_EXPIRED
                    }
                    else -> LikeResult.FAILED
                }
            }
            PLATFORM_DOUYIN -> LikeResult.UNSUPPORTED_DOUYIN
            else -> LikeResult.FAILED
        }
    }

    /** 从 `mg_auth` 的 `mg_profile` JSON 里取毛怪账号 uid（未登录返回 0）。 */
    fun mgUid(cookiesPrefs: android.content.SharedPreferences): Long {
        val raw = cookiesPrefs.getString("mg_profile", null) ?: return 0L
        return runCatching {
            val o = JsonParser().parse(raw).asJsonObject
            objString(o, "uid").toLongOrNull() ?: 0L
        }.getOrDefault(0L)
    }

    /**
     * 从 `mg_auth` 的 Cookie 列表里取 2550505 的 token（毛怪账号登录态）。
     * 与 MgCookieJar 同一份存储；未登录或 Cookie 本地已过期返回 null。
     */
    fun mgToken(cookiesPrefs: android.content.SharedPreferences): String? =
        tokenFromCookiesJson(cookiesPrefs.getString("mg_cookies", null))

    /**
     * 毛怪俱乐部 Cookie 可用性检测（2026-12-16 用户「账号页那个毛怪俱乐部账号你是不是没加
     * cookie 可用检测啊，我现在在动态页无法给毛怪俱乐部的帖子点赞评论呀，怎么没显示让我重登的按钮」）：
     * 带 token 请求 `/user/info`，`code=0` 有效，`401` 明确失效（HTTP 401 或业务 code 401）。
     *
     * @return true = 有效；false = 明确失效；null = 网络/其它异常，无法判定（不改状态）。
     */
    suspend fun checkMgTokenValid(token: String): Boolean? = withContext(Dispatchers.IO) {
        if (token.isBlank()) return@withContext false
        runCatching {
            val request = Request.Builder()
                .url("https://2550505.com/user/info")
                .get()
                .header("User-Agent", UA)
                .header("Accept", "application/json")
                .header("Cookie", "token=$token")
                .header("Referer", "https://2550505.com/")
                .header("Origin", "https://2550505.com")
                .build()
            client.newCall(request).execute().use { resp ->
                if (resp.code == 401) return@use 401
                if (!resp.isSuccessful) return@use -1
                val text = resp.body?.string().orEmpty()
                val root = runCatching { JsonParser().parse(text).asJsonObject }.getOrNull()
                root?.let { objInt(it, "code") } ?: -1
            }
        }.fold(
            onSuccess = { code ->
                when (code) {
                    0 -> true
                    401 -> false
                    else -> null
                }
            },
            onFailure = { null }
        )
    }

    // ─── 2550505 ─────────────────────────────────────────────────────────────

    /**
     * 2550505 主页动态。
     *
     * 返回 `{code:0, list:[{id,title,content,post_time,likes,replies,primaryPictures[],author{}}]}`。
     * `primaryPictures` 是原图（`pictures` 是缩略图），配图取 primaryPictures。
     *
     * **分页**：`page` 从 1 起，每页固定 10 条；实测 page=1/2/3 的 id 互不重叠。
     * 没有 `has_more` 之类的字段，只能靠「本页返回条数 < 10」或「本页为空」判断到底。
     */
    private fun fetch2550505(page: Int): List<DynamicItem> {
        val url = "https://2550505.com/post/user/list?uid=$HANSER_UID_2550505&page=$page"
        // 2026-12-15 已点赞对齐：带毛怪 token 才返回真实 liked（匿名恒 false）
        val body = getJson(
            url,
            referer = "https://2550505.com/space/$HANSER_UID_2550505",
            cookie = mgToken?.takeIf { it.isNotBlank() }?.let { "token=$it" },
        ) ?: throw java.io.IOException("憨社动态 HTTP 请求失败")
        if (objInt(body, "code") != 0) {
            val code = objInt(body, "code")
            Log.w(TAG, "2550505 code=$code")
            throw java.io.IOException("憨社动态 code=$code")
        }
        val list = body.getAsJsonArray("list")
            ?: throw java.io.IOException("憨社动态返回格式异常")
        Log.w(TAG, "憨社 page=$page 原始 ${list.size()} 条")

        return list.mapNotNull { el ->
            runCatching {
                val post = el.asJsonObject
                val id = objLong(post, "id")
                if (id <= 0L) return@runCatching null

                val rawTime = objString(post, "post_time")
                val timestampMs = parseDateTime(rawTime)

                val author = post.getAsJsonObject("author")
                val images = buildList {
                    post.getAsJsonArray("primaryPictures")?.forEach { add(it.asString) }
                    // 没有原图就退回缩略图
                    if (isEmpty()) {
                        post.getAsJsonArray("pictures")?.forEach { add(it.asString) }
                    }
                }.filter { it.isNotBlank() }

                // 憨社（2550505）没有 `type` 字段，只能按内容线索判：
                //  · `video` / `videoUrl` / `bvid` 之类字段出现 ⇒ 视频
                //  · `audio` / `music` 之类出现 ⇒ 音频
                //  · 有配图 ⇒ 图片；都没有 ⇒ 文字
                // 文章在憨社是「带标题的长文」，用 `title` 非空 + 正文较长判。
                val videoUrlRaw = sequenceOf("video", "videoUrl", "video_url", "bvid")
                    .map { objString(post, it) }
                    .firstOrNull { it.isNotBlank() }
                    .orEmpty()
                val videoUrl = when {
                    videoUrlRaw.isBlank() -> ""
                    videoUrlRaw.startsWith("http", ignoreCase = true) -> videoUrlRaw
                    // 只给了 bvid：拼成 B 站视频页
                    videoUrlRaw.startsWith("BV", ignoreCase = true) ->
                        "https://www.bilibili.com/video/$videoUrlRaw"
                    else -> ""
                }
                val titleText = objString(post, "title")
                // 2026-12-15 用户「毛怪俱乐部的帖子没有做表情适配」：正文是 HTML，
                // 表情是 `<img class="emoticon-img" data-emotion-name="[笑]" src=...>`。
                // 走 [HanserHtml] 解析成「纯文本 + 现场 URL 映射」，新表情无需本地登记。
                val bodyParsed = HanserHtml.parseBody(objString(post, "content"))
                val bodyText = bodyParsed.text
                // 视频封面：憨社给的是 `videoCover` / `cover`，取不到就退回首图
                val cover = sequenceOf("videoCover", "cover")
                    .map { objString(post, it) }
                    .firstOrNull { it.isNotBlank() }
                    .orEmpty()
                    .ifBlank { images.firstOrNull().orEmpty() }

                DynamicItem(
                    id = "hanser_$id",
                    source = "hanser",
                    title = titleText,
                    body = bodyText,
                    author = author?.let { objString(it, "nickname") }.orEmpty()
                        .ifBlank { "Hanser" },
                    avatar = author?.let { objString(it, "avatar") }.orEmpty(),
                    images = images,
                    timestampMs = timestampMs,
                    timeText = relativeTime(timestampMs),
                    likeCount = post.get("likes")?.takeIf { it.isJsonPrimitive }?.asInt ?: -1,
                    replyCount = post.get("replies")?.takeIf { it.isJsonPrimitive }?.asInt ?: -1,
                    url = "https://2550505.com/post/$id",
                    authorUid = author?.let { objLong(it, "uid") } ?: 0L,
                    liked = post.get("liked")?.takeIf { it.isJsonPrimitive }?.asBoolean == true,
                    videoUrl = videoUrl,
                    cover = cover,
                    emotes = bodyParsed.emotes,
                )
            }.getOrNull()
        }
    }

    // ─── 抖音 ────────────────────────────────────────────────────────────────

    /**
     * 抖音作品（2026-12-14 用户「抖音接入用方案1」）。
     *
     * 走 [com.sennagiapp.mgaide.data.douyin.DouyinDynamicSource]（用户 Cookie +
     * 本地 a_bogus 签名 + OkHttp 直连）。这里只负责按游标拉一页。
     */
    private suspend fun fetchDouyin(maxCursor: Long): com.sennagiapp.mgaide.data.douyin.DouyinDynamicSource.DouyinBatch {
        val cookie = douyinCookie?.takeIf { it.isNotBlank() }
            ?: throw java.io.IOException("抖音未登录")
        return com.sennagiapp.mgaide.data.douyin.DouyinDynamicSource.fetch(maxCursor, cookie)
    }

    // ─── 工具 ────────────────────────────────────────────────────────────────

    private fun getJson(url: String, referer: String, cookie: String? = null): JsonObject? {
        val isBili = !referer.contains("2550505")
        val builder = Request.Builder()
            .url(url)
            .get()
            // B 站必须桌面 UA，移动端 UA 一律 412；憨社两种 UA 都收
            .header("User-Agent", if (isBili) BILI_UA else UA)
            .header("Referer", referer)
            .header("Origin", if (isBili) "https://www.bilibili.com" else "https://2550505.com")
            .header("Accept", "application/json")
        // 2026-12-15：憨社也带 Cookie —— 匿名不带 token 时 liked 恒 false
        if (!cookie.isNullOrBlank()) builder.header("Cookie", cookie)
        val request = builder.build()
        val text = try {
            client.newCall(request).execute().use { resp ->
                val bodyText = resp.body?.string()
                if (!resp.isSuccessful) {
                    Log.w(TAG, "HTTP ${resp.code} $url")
                    null
                } else {
                    bodyText
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "请求异常 $url", t)
            null
        } ?: return null
        return runCatching { JsonParser().parse(text).asJsonObject }.getOrElse {
            Log.w(TAG, "JSON 解析失败 $url -> ${text.take(200)}")
            null
        }
    }

    private fun objString(obj: JsonObject, key: String): String =
        runCatching {
            obj.get(key)?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
        }.getOrDefault("")

    private fun objInt(obj: JsonObject, key: String): Int =
        runCatching {
            obj.get(key)?.takeIf { it.isJsonPrimitive }?.asInt ?: 0
        }.getOrDefault(0)

    private fun objLong(obj: JsonObject, key: String): Long =
        runCatching {
            obj.get(key)?.takeIf { it.isJsonPrimitive }?.asLong ?: 0L
        }.getOrDefault(0L)

    /**
     * 安全取子对象。
     *
     * `JsonObject.getAsJsonObject(key)` 在**字段存在但值为 `JsonNull`** 时会抛
     * `IllegalStateException`。B 站动态里大量字段是这种「键在、值为 null」的形态
     * （AV 类型动态的 `module_dynamic.desc` 就是 null），用原方法会让整条记录被
     * 上层的 `runCatching` 静默吞掉 —— 2026-12-03 动态页只显示憨社、B 站 13 条
     * 全部解析成 0 条就是这个原因。
     */
    private fun JsonObject?.childObj(key: String): JsonObject? =
        this?.get(key)?.takeIf { it.isJsonObject }?.asJsonObject

    /** 安全取子数组，理由同 [childObj]：值为 JsonNull 时原方法会抛异常。 */
    private fun JsonObject?.childArr(key: String): com.google.gson.JsonArray? =
        this?.get(key)?.takeIf { it.isJsonArray }?.asJsonArray

    /** 把 http:// 升级为 https://，其它原样返回。 */
    private fun String.toHttps(): String =
        if (startsWith("http://", ignoreCase = true)) "https://" + substring(7) else this

    /** 解析 "yyyy-MM-dd HH:mm:ss" 为毫秒时间戳；失败返回 0。 */
    private fun parseDateTime(text: String): Long {
        if (text.isBlank()) return 0L
        return runCatching {
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.CHINA)
            fmt.parse(text)?.time ?: 0L
        }.getOrDefault(0L)
    }

    /** 相对时间文案：1 分钟内「刚刚」、1 小时内「N 分钟前」、24 小时内「N 小时前」，
     *  再久就按「当年 M-d / 跨年 yyyy-M-d」显示。 */
    internal fun relativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
        if (timestampMs <= 0L) return ""
        val diff = nowMs - timestampMs
        if (diff < 0) return "刚刚"
        val minutes = diff / 60_000L
        if (minutes < 1) return "刚刚"
        if (minutes < 60) return "${minutes} 分钟前"
        val hours = minutes / 60
        if (hours < 24) return "$hours 小时前"
        val days = hours / 24
        if (days < 30) return "$days 天前"
        return runCatching {
            val cal = java.util.Calendar.getInstance().apply { timeInMillis = timestampMs }
            val now = java.util.Calendar.getInstance().apply { timeInMillis = nowMs }
            val md = "${cal.get(java.util.Calendar.MONTH) + 1}-${cal.get(java.util.Calendar.DAY_OF_MONTH)}"
            if (cal.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR)) {
                md
            } else {
                "${cal.get(java.util.Calendar.YEAR)}-$md"
            }
        }.getOrDefault("")
    }
}
