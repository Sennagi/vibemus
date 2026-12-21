package com.sennagiapp.mgaide.data.bili

import android.util.Log
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.sennagiapp.mgaide.data.CommentSendResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import com.sennagiapp.mgaide.data.network.AppHttp

/**
 * 哔哩哔哩视频评论获取（纯数据层，不含界面）。
 *
 * 口径：
 *  - 入参可以是 BV 号 / av 号 / B 站链接（含 b23.tv 短链），先经
 *    [BiliClient.resolveVideo] 统一解析出 aid —— 评论接口认的是 aid（oid=aid）。
 *  - 评论走 Web 端公开接口：`https://api.bilibili.com/x/v2/reply`（老版分页接口）
 *    - type=1（普通视频）、oid=aid、pn=页码（从 1 起）、ps=条数、sort=2（按时间）；
 *    - 必须带 `Referer: https://www.bilibili.com/`，否则风控会拒。
 *    - 【2026-11-18】原 `/x/v2/reply/main`（mode/next 游标版）已对匿名请求返回
 *      `code=-352` 风控空结果，故改用上面这个仍可用的老版分页接口。
 *  - 解析 `data.replies[]`：昵称/头像取 `member.uname` / `member.avatar`，
 *    正文取 `content.message`，点赞取 `like`，
 *    时间取 `ctime`（Unix 秒转相对时间），楼层取 `floor`。
 *    B 站在无评论/被风控时会返回 `replies = null`，需容错。
 *  - 分页口径：[BiliCommentPage.next] 这里复用为「已取页数」：第一页传 0 → 请求 pn=1，
 *    返回 next=1；上拉加载把上一页的 next 传回即可（内部 pn = next + 1）。
 *    isEnd 由本页是否为空、以及 `data.page.count` 总数共同判定。
 *
 * 所有失败（ resolve 失败、网络异常、JSON 结构异常、无评论/风控）统一返回
 * 空结果（空列表 / 空页且 isEnd=true），绝不向调用方抛异常。
 */

/** 一条评论的展示模型（字段已规整成可直接绑定的文本/数值）。 */
data class BiliComment(
    /** 平台评论 id（rpid），用于列表 key / 跨页去重，必须唯一。 */
    val id: String,
    val author: String,
    val avatar: String,
    val content: String,
    val likes: Int,
    val timeText: String,
    val floor: Int,
    /** 当前登录用户是否已赞该评论（reply 的 action==1；匿名态恒 false）。 */
    val liked: Boolean = false,
    /** 楼中楼回复总数（rcount；0 = 无子回复）。 */
    val replyCount: Int = 0,
    /** 列表接口自带的子回复预览（通常前几条；展开弹窗时再拉全量）。 */
    val subReplies: List<BiliComment> = emptyList(),
    /**
     * 正文里的表情映射：`"[笑]" -> "https://i0.hdslb.com/...png"`。
     *
     * 2026-12-04 用户「哔哩哔哩的那些标签能不能也显示进去，而不是一堆中括号包着中文」。
     *
     * B 站评论正文里的表情就是**纯文本** `[表情名]`，同时接口在 `content.emote`
     * 里给出「同样带中括号的 key → 图片 URL」的映射。原先我们只取 `message`、
     * 完全不读 emote，于是界面上就剩下一堆中括号。
     * 这里把映射带出来，由 UI 层用 AnnotatedString 的 inlineContent 换成真实图标。
     */
    val emotes: Map<String, String> = emptyMap(),
    /** 评论附图（`content.picture[]`；无图恒空）。 */
    val images: List<BiliImage> = emptyList(),
    /** 是否楼主（憨社楼层的 `author.isPostMaster`；B 站评论默认 false，由 UI 层比对 mid）。 */
    val isPostMaster: Boolean = false,
    /** 原始创建时间戳（秒/毫秒，接口 `ctime` 原值；B 站回复无 floor，排序靠它）。 */
    val createdAt: Long = 0L,
)

/** 一张评论附图（B 站 `content.picture[]` 项；宽高来自接口，UI 按比例排版）。 */
data class BiliImage(
    val url: String,
    val width: Int,
    val height: Int,
)

/** 一页楼中楼子回复（游标是页码：0=首页，next=已取页数）。 */
data class BiliSubReplyPage(
    val comments: List<BiliComment>,
    val nextCursor: Long,
    val isEnd: Boolean,
)

/** 一页评论：本页列表 + 下一页游标 + 是否到底（供上拉加载更多使用）。 */
data class BiliCommentPage(
    val comments: List<BiliComment>,
    val next: Long,
    val isEnd: Boolean,
    /**
     * 本页是否为「请求失败」的产物（风控 / 网络 / 非 0 code），区别于「真的没有评论」。
     *
     * 2026-12-14 用户「评论区全部显示加载失败了」：之前失败与真空都返回空列表 + isEnd，
     * 界面只能靠列表为空猜，猜不准就把「没评论」也当成失败。这里把真相带出来。
     */
    val failed: Boolean = false,
)

object BiliComments {

    private const val TAG = "BiliComments"

    private const val UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

    /** 桌面 UA：B 站评论接口对桌面 UA + 登录 Cookie 的风控最松。 */
    private const val UA_DESKTOP =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"

    private val client: OkHttpClient by lazy {
        AppHttp.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    /**
     * 分页拉取评论。任何异常都被吞掉并返回空页（isEnd=true 终止翻页）。
     *
     * 【两条路径，2026-11-18 实测】
     * - 有 [sessData]（用户已登录 B 站）：走 `/x/v2/reply/main` + SESSDATA Cookie，
     *   用 `cursor.next` 游标翻页，能拿到**完整评论流**。
     * - 无登录态：匿名被 B 站登录墙限制，实测 main / WBI / 老接口一律只返回
     *   **3 条热评且 is_end=true**，无法翻页。此时走老接口 `/x/v2/reply` 兜底，
     *   至少展示热评（UI 侧会提示登录可看更多）。
     *
     * @param bvidOrUrl BV 号 / av 号 / B 站链接 / 分享短链
     * @param next 分页游标：main 路径是 `cursor.next`（首屏 0）；老接口路径是「已取页数」
     * @param limit 期望条数（接口 ps），会夹到 1..50；B 站单次上限约 50
     * @param sessData B 站登录态 SESSDATA，null/空表示匿名
     */
    suspend fun fetchBiliCommentsPage(
        bvidOrUrl: String,
        next: Long = 0,
        limit: Int = 20,
        sessData: String? = null,
    ): BiliCommentPage = withContext(Dispatchers.IO) {
        runCatching {
            val aid = BiliClient.resolveVideo(bvidOrUrl)?.aid ?: return@runCatching failurePage(next)
            if (aid <= 0L) return@runCatching failurePage(next)
            val ps = limit.coerceIn(1, 50)

            // 登录态优先走 main 接口（唯一能翻页拿完整评论的路径）
            if (!sessData.isNullOrBlank()) {
                val page = fetchMainPage(aid, next, ps, sessData)
                if (page != null) {
                    Log.i(TAG, "main aid=$aid next=$next count=${page.comments.size} nextCursor=${page.next} isEnd=${page.isEnd}")
                    return@runCatching page
                }
                Log.w(TAG, "main 失败，回落带登录态 legacy aid=$aid next=$next sessLen=${sessData.length}")
                // main 接口失败（412 风控 / token 失效）时回落老接口——
                // 老接口带 SESSDATA 有机会拿到比匿名更多的评论，别轻易退回纯热评
            }
            fetchLegacyPage(aid, next, ps, sessData)
        }.getOrElse { failurePage(next) }
    }

    /**
     * 动态评论分页（2026-12-14 动态帖子详情页）。
     *
     * 与视频评论同一套接口，只差 `type=17`（动态）+ `oid=动态 id`；分页口径、
     * 登录态 main / 匿名 legacy 两条路径、解析逻辑全部复用 [fetchBiliCommentsPage]。
     *
     * 2026-12-14 用户「评论区全部显示加载失败」：动态评论接口对**没带设备指纹**的
     * 请求直接回空（`replies=null`），与「真的没评论」无法区分。这里补两点：
     *  ① 每次请求都先领一张新 buvid 指纹带上（口径同动态列表接口，那个接口也是不带指纹就空）；
     *  ② 空结果**换指纹重试**一次，仍空才算到底 —— 与动态列表的「指纹被消费」同一类问题。
     *
     * @param dynamicId B 站动态 id（`DynamicItem.id` 去掉 `bili_` 前缀）
     * @param next 同 [fetchBiliCommentsPage]：main 路径是 `cursor.next`，legacy 路径是「已取页数」
     */
    /**
     * 动态评论分页（2026-12-14 动态帖子详情页）。
     *
     * **评论区真实口径（2026-12-15 实测）**：
     * `oid = basic.comment_id_str`、`type = basic.comment_type`，不是动态 id_str / 17。
     * 真实动态 id_str=1276518147884580867 对应 comment_id_str=117705944337335、comment_type=1，
     * 该组合返回 389 条评论；旧组合稳定 -404「啥都木有」。
     *
     * @param replyOid 评论区 oid
     * @param replyType 评论区 type
     * @param next main 路径是 cursor.next，legacy 路径是已取页数
     */
    suspend fun fetchDynamicRepliesPage(
        replyOid: String,
        replyType: Int = 17,
        next: Long = 0,
        limit: Int = 20,
        sessData: String? = null,
    ): BiliCommentPage = withContext(Dispatchers.IO) {
        val oid = replyOid.trim().toLongOrNull()
        if (oid == null || oid <= 0L) return@withContext failurePage(next)
        val type = if (replyType > 0) replyType else 17
        val ps = limit.coerceIn(1, 50)
        var lastPage: BiliCommentPage = failurePage(next)
        for (attempt in 0 until 2) {
            val buvid = fetchBuvid()
            val page = runCatching {
                val main = if (!sessData.isNullOrBlank()) {
                    fetchMainPage(oid, next, ps, sessData, type = type, buvid = buvid)
                } else {
                    null
                }
                main ?: fetchLegacyPage(oid, next, ps, sessData, type = type, buvid = buvid)
            }.getOrElse { t ->
                Log.w(TAG, "动态评论异常 oid=$oid type=$type attempt=$attempt", t)
                null
            } ?: failurePage(next)
            lastPage = page
            if (page.comments.isNotEmpty()) break
        }
        lastPage
    }

    /**
     * 领一张新的 B 站设备指纹（buvid3 / buvid4）。失败返回 null：请求照发，只是可能被风控。
     * 口径同动态列表接口（不带指纹常被回空）。
     */
    private fun fetchBuvid(): Pair<String, String>? {
        val text = runCatching {
            val request = Request.Builder()
                .url("https://api.bilibili.com/x/frontend/finger/spi")
                .get()
                .header("User-Agent", UA_DESKTOP)
                .build()
            client.newCall(request).execute().use { it.body?.string() }
        }.getOrNull().orEmpty()
        val data = runCatching { JsonParser().parse(text).asJsonObject.getAsJsonObject("data") }.getOrNull()
        val b3 = data?.str("b_3").orEmpty()
        val b4 = data?.str("b_4").orEmpty()
        return if (b3.isBlank() || b4.isBlank()) null else b3 to b4
    }

    /**
     * 动态楼中楼子回复：`/x/v2/reply/reply` + `type=动态评论区 type`。
     * oid 同样取 basic.comment_id_str，不再使用动态 id_str。
     */
    suspend fun fetchDynamicSubReplies(
        replyOid: String,
        replyType: Int = 17,
        rootRpid: String,
        cursor: Long,
        sessData: String? = null,
    ): BiliSubReplyPage = withContext(Dispatchers.IO) {
        runCatching {
            if (rootRpid.isBlank()) return@runCatching BiliSubReplyPage(emptyList(), cursor, true)
            val oid = replyOid.trim().toLongOrNull()
                ?: return@runCatching BiliSubReplyPage(emptyList(), cursor, true)
            val type = if (replyType > 0) replyType else 17
            fetchSubRepliesRaw(oid, type, rootRpid, cursor, sessData)
        }.getOrElse { t ->
            Log.w(TAG, "动态子回复异常 root=$rootRpid", t)
            BiliSubReplyPage(emptyList(), cursor, true)
        }
    }

    /**
     * 登录态游标分页：`/x/v2/reply/main`，返回 null 表示失败（交给老接口兜底）。
     * cursor.next 是下一页游标，cursor.is_end 表示到底。
     * @param type 评论区类型：1 = 视频，17 = 动态
     */
    private fun fetchMainPage(
        aid: Long,
        next: Long,
        ps: Int,
        sessData: String,
        type: Int = 1,
        buvid: Pair<String, String>? = null,
    ): BiliCommentPage? {
        val url = "https://api.bilibili.com/x/v2/reply/main" +
            "?type=$type&oid=$aid&mode=3&next=$next&ps=$ps"
        val request = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", UA_DESKTOP)
            .header("Referer", refererFor(aid, type))
            .header("Origin", "https://www.bilibili.com")
            .header("Accept", "application/json, text/plain, */*")
            .header("Cookie", cookieHeader(sessData, buvid))
            .build()
        val text = client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = resp.body?.string().orEmpty().take(200)
                Log.w(TAG, "main HTTP ${resp.code} aid=$aid body=$errBody")
                return null
            }
            resp.body?.string()
        } ?: return null
        val body = runCatching { JsonParser().parse(text).asJsonObject }.getOrNull() ?: return null
        if (body.num("code") != 0L) {
            Log.w(TAG, "main code=${body.num("code")} msg=${body.str("message")} aid=$aid")
            return null
        }
        val data = body.obj("data") ?: return null

        val cursor = data.obj("cursor")
        val nextCursor = cursor?.num("next") ?: 0L
        val isEnd = cursor?.boolOrNum("is_end") ?: (nextCursor <= 0L)
        val replies = data.get("replies")?.takeIf { it.isJsonArray }?.asJsonArray
        val result = mutableListOf<BiliComment>()
        if (replies != null) {
            for (i in 0 until replies.size()) {
                val item = replies.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                parseComment(item)?.let { result += it }
            }
        }
        // nextCursor<=0 时保持原 next，避免上层把 0 当成「回到第一页」反复拉同一页
        return BiliCommentPage(result, if (nextCursor > 0L) nextCursor else next, isEnd)
    }

    /**
     * 匿名兜底：老接口 `/x/v2/reply` 的 pn 分页。实测匿名只给 3 条热评、pn=2 即空，
     * 但至少比全空好。next 在这里复用为「已取页数」。
     * @param type 评论区类型：1 = 视频，17 = 动态
     */
    private fun fetchLegacyPage(
        aid: Long,
        next: Long,
        ps: Int,
        sessData: String? = null,
        type: Int = 1,
        buvid: Pair<String, String>? = null,
    ): BiliCommentPage {
        val pn = (next + 1L).coerceAtLeast(1L)
        val url = "https://api.bilibili.com/x/v2/reply" +
            "?type=$type&oid=$aid&pn=$pn&ps=$ps&sort=2"
        val request = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", UA)
            .header("Referer", refererFor(aid, type))
            .header("Origin", "https://www.bilibili.com")
            .header("Accept", "application/json, text/plain, */*")
            .header("Cookie", cookieHeader(sessData, buvid))
            .build()
        val text = client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) return failurePage(next)
            resp.body?.string()
        } ?: return failurePage(next)
        val body = runCatching { JsonParser().parse(text).asJsonObject }.getOrNull()
            ?: return failurePage(next)
        if (body.num("code") != 0L) {
            Log.w(TAG, "legacy code=${body.num("code")} msg=${body.str("message")} oid=$aid type=$type")
            return failurePage(next)
        }
        val data = body.obj("data") ?: return failurePage(next)

        val total = data.obj("page")?.num("count") ?: 0L
        val replies = data.get("replies")?.takeIf { it.isJsonArray }?.asJsonArray
        val result = mutableListOf<BiliComment>()
        if (replies != null) {
            for (i in 0 until replies.size()) {
                val item = replies.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                parseComment(item)?.let { result += it }
            }
        }
        val isEnd = result.isEmpty() || (total > 0L && pn * ps >= total)
        Log.i(TAG, "legacy aid=$aid pn=$pn count=${result.size} total=$total hasSess=${!sessData.isNullOrBlank()} isEnd=$isEnd")
        return BiliCommentPage(result, pn, isEnd)
    }

    /** 把一条 reply JSON 转成展示模型；无正文且无昵称的（纯表情/已删）返回 null 跳过。 */
    private fun parseComment(item: JsonObject): BiliComment? {
        val member = item.obj("member")
        val content = item.obj("content")
        val author = member?.str("uname").orEmpty()
        val message = content?.str("message").orEmpty()
        if (author.isEmpty() && message.isEmpty()) return null
        // rpid 是平台唯一 id；缺失时用 oid+floor+正文 hash 兜底，保证条目 key 唯一。
        val rid = item.num("rpid").takeIf { it > 0L }?.toString()
            ?: "bc_${item.num("oid")}_${item.num("floor")}_${message.hashCode()}"
        return BiliComment(
            id = rid,
            author = author,
            avatar = normalizeUrl(member?.str("avatar").orEmpty()),
            content = message,
            likes = item.num("like").toInt().coerceAtLeast(0),
            timeText = relativeTime(item.num("ctime")),
            floor = item.num("floor").toInt(),
            createdAt = item.num("ctime"),
            // action：0=无操作 1=已赞 2=已踩（需登录态，匿名恒 0）
            liked = item.num("action") == 1L,
            replyCount = item.num("rcount").toInt().coerceAtLeast(0),
            subReplies = parseSubReplies(item),
            emotes = parseEmotes(content),
            images = parseImages(content),
        )
    }

    /**
     * 解析评论正文的表情映射：`"[笑]" -> "https://i0.hdslb.com/...png"`。
     *
     * 两个来源都要收（2026-12-12 用户「评论里的表情有一些是装扮的表情，没有实现加载显示，
     * 但是动态页的那个是能显示的，照搬一下逻辑」）：
     *  ① `content.emote`：普通表情，key 自带中括号；
     *  ② `content.rich_text_nodes[]` 里 `type == RICH_TEXT_NODE_TYPE_EMOJI` 的节点 ——
     *     **装扮表情 / 大表情只出现在这里**，`emote` 里根本没有。动态页（HanserDynamic）
     *     一直只读这个来源，所以动态页能显示、评论页不能，这就是差异所在。
     *
     * URL 必须过 [normalizeUrl]：B 站表情图返回的是 `http://i0.hdslb.com/...`，
     * 而应用 `usesCleartextTraffic=false` + 域名白名单会把明文图**直接拦掉**，
     * 界面上就是一块空白（不是破图，是根本没发请求）。`parseImages` 一直有这一步，
     * `parseEmotes` 漏了 —— 这是「部分表情加载不出来」的另一半原因。
     */
    private fun parseEmotes(content: JsonObject?): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        // ① content.emote：普通表情
        content?.get("emote")?.takeIf { it.isJsonObject }?.asJsonObject?.let { emote ->
            for ((key, value) in emote.entrySet()) {
                if (!key.startsWith("[") || !key.endsWith("]")) continue
                val url = normalizeUrl(value.takeIf { it.isJsonObject }?.asJsonObject?.str("url").orEmpty())
                if (url.isNotEmpty()) out[key] = url
            }
        }
        // ② rich_text_nodes：装扮 / 大表情只在这里
        content?.get("rich_text_nodes")?.takeIf { it.isJsonArray }?.asJsonArray?.let { nodes ->
            for (i in 0 until nodes.size()) {
                val n = nodes.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                if (n.str("type") != "RICH_TEXT_NODE_TYPE_EMOJI") continue
                val key = n.str("text")
                if (!key.startsWith("[") || !key.endsWith("]")) continue
                val url = normalizeUrl(
                    n.get("emoji")?.takeIf { it.isJsonObject }?.asJsonObject?.str("icon_url").orEmpty(),
                )
                if (url.isNotEmpty()) out[key] = url
            }
        }
        return out
    }

    /**
     * 解析评论附图。
     *
     * 2026-12-04 三次修复（8.6.618）：**登录态走的 main 接口字段是 `pictures`（复数）**——
     * 前两版读的都是 `picture`（单数，匿名 legacy 路径的口径），main 路径下恒为 null，
     * 所以字段、https 归一化都修对了图还是不显示。实测 main 返回：
     * ```
     * "pictures": [{ "img_src": "http://i0.hdslb.com/...", "img_width": 576, "img_height": 554 }]
     * ```
     * 兼容两种键（`pictures` 优先、`picture` 兜底）。只保留宽高合法（>0）的项；
     * 宽高缺失时给 1:1 兜底，UI 按比例排版。
     */
    private fun parseImages(content: JsonObject?): List<BiliImage> {
        val arr = content?.get("pictures")?.takeIf { it.isJsonArray }?.asJsonArray
            ?: content?.get("picture")?.takeIf { it.isJsonArray }?.asJsonArray
            ?: return emptyList()
        val out = ArrayList<BiliImage>(arr.size())
        for (i in 0 until arr.size()) {
            val pic = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
            val url = pic.str("img_src").takeUnless { it.isNullOrEmpty() } ?: pic.str("url").orEmpty()
            val normalized = normalizeUrl(url)
            if (normalized.isEmpty()) continue
            val w = pic.num("img_width").takeIf { it > 0.0 }?.toInt() ?: pic.num("width").takeIf { it > 0.0 }?.toInt() ?: 1
            val h = pic.num("img_height").takeIf { it > 0.0 }?.toInt() ?: pic.num("height").takeIf { it > 0.0 }?.toInt() ?: 1
            out += BiliImage(url = normalized, width = w, height = h)
        }
        return out
    }

    /** 解析 reply 自带的子回复预览（`replies` 数组，通常 ≤3 条，null 容错）。 */
    private fun parseSubReplies(item: JsonObject): List<BiliComment> {
        val arr = item.get("replies")?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()
        val out = ArrayList<BiliComment>(arr.size())
        for (i in 0 until arr.size()) {
            val sub = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
            parseComment(sub)?.let { out += it }
        }
        return out
    }

    /**
     * 分页拉取楼中楼子回复：`GET /x/v2/reply/reply`。
     * oid=aid、root=顶层评论 rpid、pn 页码（1 起）；匿名可拉（同主评论口径）。
     * 任何失败返回空页且 isEnd=true 终止翻页，绝不抛异常。
     *
     * @param cursor 页码游标：0 = 首页，之后传上一页 [BiliSubReplyPage.nextCursor]
     */
    suspend fun fetchBiliSubReplies(
        bvidOrUrl: String,
        rootRpid: String,
        cursor: Long,
        sessData: String? = null,
    ): BiliSubReplyPage = withContext(Dispatchers.IO) {
        runCatching {
            if (rootRpid.isBlank()) return@runCatching BiliSubReplyPage(emptyList(), cursor, true)
            val aid = BiliClient.resolveVideo(bvidOrUrl)?.aid
                ?: return@runCatching BiliSubReplyPage(emptyList(), cursor, true)
            fetchSubRepliesRaw(aid, 1, rootRpid, cursor, sessData)
        }.getOrElse { t ->
            Log.w(TAG, "子回复异常 root=$rootRpid", t)
            BiliSubReplyPage(emptyList(), cursor, true)
        }
    }

    /**
     * 楼中楼请求本体（视频 / 动态共用）：`GET /x/v2/reply/reply`。
     * @param type 评论区类型：1 = 视频（oid=aid），17 = 动态（oid=动态 id）
     */
    private fun fetchSubRepliesRaw(
        oid: Long,
        type: Int,
        rootRpid: String,
        cursor: Long,
        sessData: String?,
    ): BiliSubReplyPage {
        val pn = (cursor + 1L).coerceAtLeast(1L)
        val ps = 10
        val url = "https://api.bilibili.com/x/v2/reply/reply" +
            "?type=$type&oid=$oid&root=$rootRpid&ps=$ps&pn=$pn"
        val builder = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", UA_DESKTOP)
            .header("Referer", refererFor(oid, type))
            .header("Origin", "https://www.bilibili.com")
            .header("Accept", "application/json, text/plain, */*")
        if (!sessData.isNullOrBlank()) builder.header("Cookie", "SESSDATA=$sessData")
        val text = client.newCall(builder.build()).execute().use { resp ->
            if (!resp.isSuccessful) return BiliSubReplyPage(emptyList(), cursor, true)
            resp.body?.string().orEmpty()
        }
        if (text.isBlank()) return BiliSubReplyPage(emptyList(), cursor, true)
        val body = JsonParser().parse(text).asJsonObject
        if (body.num("code") != 0L) {
            Log.w(TAG, "子回复失败 code=${body.num("code")} root=$rootRpid")
            return BiliSubReplyPage(emptyList(), cursor, true)
        }
        val data = body.obj("data") ?: return BiliSubReplyPage(emptyList(), cursor, true)
        val arr = data.get("replies")?.takeIf { it.isJsonArray }?.asJsonArray
        val result = ArrayList<BiliComment>()
        if (arr != null) {
            for (i in 0 until arr.size()) {
                val item = arr.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                parseComment(item)?.let { result += it }
            }
        }
        val total = data.obj("page")?.num("count") ?: 0L
        val isEnd = result.isEmpty() || (total > 0L && pn * ps >= total)
        return BiliSubReplyPage(result, pn, isEnd)
    }

    /** 便利封装：取第一页并只返回评论列表，签名保持不变。 */
    suspend fun fetchBiliComments(bvidOrUrl: String, limit: Int = 20): List<BiliComment> =
        fetchBiliCommentsPage(bvidOrUrl, next = 0, limit = limit).comments

    /**
     * 发表视频评论：`POST https://api.bilibili.com/x/v2/reply/add`。
     *
     * 必须登录（SESSDATA + bili_jct），oid 认 aid（视频数字 id，先经 resolveVideo 解析），
     * type=1 表示普通视频；csrf 既进表单也进 Cookie，Referer 指向该视频，缺一会返回 -111。
     * 全程 IO 线程，任何失败都返回友好的 [CommentSendResult]，绝不抛异常给 UI。
     *
     * @param bvidOrUrl BV 号 / av 号 / B 站链接 / 分享短链
     * @param sessData  登录态 SESSDATA
     * @param csrf      登录态 bili_jct（写操作 CSRF）
     * @param message   评论正文
     * @param root      回复模式（2026-12-05）：主评论 rpid；null = 直接发主评论
     * @param parent    被回复楼层 rpid（回复主评论时与 [root] 相同；楼中楼内回复某条
     *                  子回复时 = 该子回复 rpid）；[root] 为 null 时忽略
     */
    suspend fun sendComment(
        bvidOrUrl: String,
        sessData: String,
        csrf: String,
        message: String,
        root: Long? = null,
        parent: Long? = null,
    ): CommentSendResult = withContext(Dispatchers.IO) {
        if (sessData.isBlank() || csrf.isBlank()) {
            return@withContext CommentSendResult(false, "请先登录 B 站后再发表评论")
        }
        val text = message.trim()
        if (text.isEmpty()) return@withContext CommentSendResult(false, "评论内容不能为空")
        runCatching {
            val aid = BiliClient.resolveVideo(bvidOrUrl)?.aid
                ?: return@runCatching CommentSendResult(false, "无法解析视频信息，请稍后重试")
            sendReplyRaw(aid, 1, sessData, csrf, text, root, parent)
        }.getOrElse { t ->
            Log.w(TAG, "发评论异常", t)
            CommentSendResult(false, "发送失败，请检查网络后重试")
        }
    }

    /**
     * 在动态下发表评论（2026-12-14 动态帖子详情页）：`/x/v2/reply/add` + 动态评论区 type。
     *
     * 2026-12-15 补回复能力（用户「层级评论点开的功能，这个你也直接抄播放界面评论区那个」）：
     * [root] / [parent] 口径与 [sendComment] 完全一致 —— 回复主评论时两者相同，
     * 回复楼中楼里某条子回复时 parent = 该子回复 rpid。
     *
     * @param replyOid 评论区 oid（动态条目的 `comment_id_str` / `rid_str`）
     * @param replyType 评论区 type（动态条目 `comment_type`，常见 1）
     */
    suspend fun sendDynamicReply(
        replyOid: String,
        replyType: Int = 17,
        sessData: String,
        csrf: String,
        message: String,
        root: Long? = null,
        parent: Long? = null,
    ): CommentSendResult = withContext(Dispatchers.IO) {
        if (sessData.isBlank() || csrf.isBlank()) {
            return@withContext CommentSendResult(false, "请先登录 B 站后再发表评论")
        }
        val text = message.trim()
        if (text.isEmpty()) return@withContext CommentSendResult(false, "评论内容不能为空")
        val oid = replyOid.trim().toLongOrNull()
            ?: return@withContext CommentSendResult(false, "无法解析动态信息，请稍后重试")
        val type = if (replyType > 0) replyType else 17
        runCatching {
            sendReplyRaw(oid, type, sessData, csrf, text, root, parent)
        }.getOrElse { t ->
            Log.w(TAG, "动态评论异常", t)
            CommentSendResult(false, "发送失败，请检查网络后重试")
        }
    }

    /**
     * 动态评论点赞 / 取消赞（2026-12-15）：与 [likeComment] 同一接口，
     * 只是 oid 取评论区 oid、type 取评论区 type（不再从 BV 号解析 aid）。
     */
    suspend fun likeDynamicComment(
        replyOid: String,
        replyType: Int = 17,
        sessData: String,
        csrf: String,
        rpid: String,
        like: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        if (sessData.isBlank() || csrf.isBlank() || rpid.isBlank()) return@withContext false
        val oid = replyOid.trim().toLongOrNull() ?: return@withContext false
        val type = if (replyType > 0) replyType else 17
        runCatching {
            val form = FormBody.Builder()
                .add("oid", oid.toString())
                .add("type", type.toString())
                .add("rpid", rpid)
                .add("action", if (like) "1" else "0")
                .add("csrf", csrf)
                .build()
            val request = Request.Builder()
                .url("https://api.bilibili.com/x/v2/reply/action")
                .post(form)
                .header("User-Agent", UA_DESKTOP)
                .header("Referer", refererFor(oid, type))
                .header("Origin", "https://www.bilibili.com")
                .header("Accept", "application/json, text/plain, */*")
                .header("Cookie", "SESSDATA=$sessData; bili_jct=$csrf")
                .build()
            val bodyText = client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "动态点赞 HTTP ${resp.code}")
                    return@runCatching false
                }
                resp.body?.string().orEmpty()
            }
            if (bodyText.isBlank()) return@runCatching false
            val code = JsonParser().parse(bodyText).asJsonObject.num("code")
            if (code != 0L) Log.w(TAG, "动态点赞失败 code=$code rpid=$rpid like=$like")
            code == 0L
        }.getOrElse { t ->
            Log.w(TAG, "动态点赞异常", t)
            false
        }
    }

    /** 发评论请求本体（视频 / 动态共用）。@param type 1 = 视频，17 = 动态 */
    private fun sendReplyRaw(
        oid: Long,
        type: Int,
        sessData: String,
        csrf: String,
        text: String,
        root: Long?,
        parent: Long?,
    ): CommentSendResult {
        val form = FormBody.Builder()
            .add("oid", oid.toString())
            .add("type", type.toString())
            .add("message", text)
            .add("plat", "1")
            .apply {
                // 回复模式：root/parent 缺一个服务端都会把回复当主楼发
                root?.let { add("root", it.toString()) }
                parent?.let { add("parent", it.toString()) }
            }
            .add("csrf", csrf)
            .build()
        val request = Request.Builder()
            .url("https://api.bilibili.com/x/v2/reply/add")
            .post(form)
            .header("User-Agent", UA_DESKTOP)
            .header("Referer", refererFor(oid, type))
            .header("Origin", "https://www.bilibili.com")
            .header("Accept", "application/json, text/plain, */*")
            .header("Cookie", "SESSDATA=$sessData; bili_jct=$csrf")
            .build()
        val bodyText = client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "发评论 HTTP ${resp.code}")
                return CommentSendResult(false, "网络异常（${resp.code}），请稍后重试")
            }
            resp.body?.string().orEmpty()
        }
        if (bodyText.isBlank()) return CommentSendResult(false, "发送失败，请稍后重试")
        val rootJson = JsonParser().parse(bodyText).asJsonObject
        val code = rootJson.num("code")
        if (code == 0L) {
            // 成功响应 data.reply.rpid 是评论 id；取不到就让 UI 用本地 id 兜底
            val rid = rootJson.obj("data")?.obj("reply")?.num("rpid")
                ?.takeIf { it > 0L }?.toString()
            Log.i(TAG, "发评论成功 oid=$oid type=$type rpid=$rid")
            return CommentSendResult(true, "评论发布成功", rid)
        }
        Log.w(TAG, "发评论失败 code=$code msg=${rootJson.str("message")}")
        return CommentSendResult(false, sendErrorMessage(code, rootJson.str("message")))
    }

    /**
     * 点赞/取消点赞评论：`POST https://api.bilibili.com/x/v2/reply/action`。
     *
     * 必须登录（SESSDATA + bili_jct），oid 认 aid、type=1、rpid 认目标评论，
     * action：1=点赞 0=取消赞。csrf 既进表单也进 Cookie（与 [sendComment] 同口径），
     * 缺一会返回 -111。全程 IO 线程，任何失败都返回 false，绝不抛给 UI。
     *
     * @param bvidOrUrl BV 号 / av 号 / B 站链接 / 分享短链
     * @param sessData  登录态 SESSDATA
     * @param csrf      登录态 bili_jct（写操作 CSRF）
     * @param rpid      目标评论 id
     * @param like      true=点赞，false=取消赞
     */
    suspend fun likeComment(
        bvidOrUrl: String,
        sessData: String,
        csrf: String,
        rpid: String,
        like: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        if (sessData.isBlank() || csrf.isBlank() || rpid.isBlank()) return@withContext false
        runCatching {
            val aid = BiliClient.resolveVideo(bvidOrUrl)?.aid
                ?: return@runCatching false
            val form = FormBody.Builder()
                .add("oid", aid.toString())
                .add("type", "1")
                .add("rpid", rpid)
                .add("action", if (like) "1" else "0")
                .add("csrf", csrf)
                .build()
            val request = Request.Builder()
                .url("https://api.bilibili.com/x/v2/reply/action")
                .post(form)
                .header("User-Agent", UA_DESKTOP)
                .header("Referer", "https://www.bilibili.com/video/av$aid")
                .header("Origin", "https://www.bilibili.com")
                .header("Accept", "application/json, text/plain, */*")
                .header("Cookie", "SESSDATA=$sessData; bili_jct=$csrf")
                .build()
            val bodyText = client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "点赞 HTTP ${resp.code}")
                    return@runCatching false
                }
                resp.body?.string().orEmpty()
            }
            if (bodyText.isBlank()) return@runCatching false
            val code = JsonParser().parse(bodyText).asJsonObject.num("code")
            if (code != 0L) Log.w(TAG, "点赞失败 code=$code rpid=$rpid like=$like")
            code == 0L
        }.getOrElse { t ->
            Log.w(TAG, "点赞异常", t)
            false
        }
    }

    /** 把 B 站发评论的业务错误码翻成用户看得懂的中文提示。 */
    private fun sendErrorMessage(code: Long, raw: String): String = when (code) {
        -101L -> "登录已失效，请重新登录 B 站"
        -111L -> "登录校验失败，请重新登录 B 站"
        -509L -> "操作太频繁，请稍后再试"
        12002L -> "该视频评论区已关闭"
        12003L -> "你暂时无法在该视频下评论"
        12015L -> "需要验证码，请到 B 站客户端发送"
        12016L -> "评论内容包含敏感信息"
        12025L -> "评论字数超出限制"
        12035L, 12051L -> "评论发送失败，请检查内容后重试"
        12053L -> "已达到今日评论发送上限"
        else -> raw.takeIf { it.isNotBlank() } ?: "发送失败（$code）"
    }

    /** 失败/风控时的统一空页：标记 failed=true，与「真的没评论」区分开。 */
    private fun failurePage(next: Long) = BiliCommentPage(emptyList(), next, true, failed = true)

    /** 评论接口 Cookie：登录态 SESSDATA + 设备指纹 buvid3/buvid4，缺哪项就不带哪项。 */
    private fun cookieHeader(sessData: String?, buvid: Pair<String, String>?): String = buildList {
        if (!sessData.isNullOrBlank()) add("SESSDATA=$sessData")
        buvid?.let {
            add("buvid3=${it.first}")
            add("buvid4=${it.second}")
        }
    }.joinToString("; ")

    /** 评论接口的 Referer：视频指视频页，动态指动态详情页（`t.bilibili.com/<id>`）。 */
    private fun refererFor(oid: Long, type: Int): String =
        if (type == 17) "https://t.bilibili.com/$oid" else "https://www.bilibili.com/video/av$oid"

    /**
     * B 站媒体 URL 归一化：头像 / 评论附图常返回 `//i0.hdslb.com/…` 或明文 http，
     * 统一成 https 绝对地址便于加载（Android 默认禁明文流量，明文图会静默加载失败）。
     */
    private fun normalizeUrl(raw: String): String = when {
        raw.isEmpty() -> ""
        raw.startsWith("//") -> "https:$raw"
        else -> raw.replace("http://", "https://")
    }

    /** ctime（Unix 秒）→ 相对时间文本；异常/未来时间兜底为「刚刚」。 */
    private fun relativeTime(ctimeSec: Long): String {
        if (ctimeSec <= 0L) return "刚刚"
        val deltaSec = System.currentTimeMillis() / 1000L - ctimeSec
        if (deltaSec < 60L) return "刚刚"
        val minutes = deltaSec / 60L
        if (minutes < 60L) return "${minutes}分钟前"
        val hours = minutes / 60L
        if (hours < 24L) return "${hours}小时前"
        val days = hours / 24L
        if (days < 30L) return "${days}天前"
        val months = days / 30L
        if (months < 12L) return "${months}个月前"
        return "${months / 12L}年前"
    }

    // Gson 2.8.5 没有 JsonObject.optXxx，沿用 BiliClient 的本地扩展兜住缺字段/类型不符
    private fun JsonObject.str(name: String): String =
        runCatching { get(name)?.takeIf { !it.isJsonNull }?.asString }.getOrNull().orEmpty()

    private fun JsonObject.num(name: String): Long =
        runCatching { get(name)?.takeIf { !it.isJsonNull }?.asLong }.getOrNull() ?: 0L

    private fun JsonObject.obj(name: String): JsonObject? =
        get(name)?.takeIf { it.isJsonObject }?.asJsonObject

    /** is_end 兼容 boolean 与 int(0/1) 两种返回；取不到返回 null 由调用方兜底。 */
    private fun JsonObject.boolOrNum(name: String): Boolean? {
        val el = get(name)?.takeIf { !it.isJsonNull } ?: return null
        return runCatching {
            if (el.isJsonPrimitive) {
                val p = el.asJsonPrimitive
                if (p.isBoolean) p.asBoolean else p.asInt != 0
            } else null
        }.getOrNull()
    }
}
