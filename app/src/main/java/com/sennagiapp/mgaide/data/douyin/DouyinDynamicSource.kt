package com.sennagiapp.mgaide.data.douyin

import android.util.Log
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.sennagiapp.mgaide.data.dynamic.HanserDynamic
import com.sennagiapp.mgaide.data.network.AppHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.IOException

/**
 * 抖音作品数据源（方案 1 升级：用户 Cookie + 本地双层签名 + OkHttp 直连）。
 *
 * 2026-12-14 演进（真机逐步坐实，每一步都是服务端拒绝后换的路）：
 *  1. 隐藏 WebView 里裸 fetch `/aweme/v1/web/aweme/post/` → 服务端**挂起到超时**。
 *  2. 抽主页 DOM → 能渲染但抽取时机不稳定（SPA 延迟渲染），且拿不到发布时间/互动数。
 *  3. 本地算 `a_bogus` + OkHttp 直连 → 403 `Uifid Not Found`：请求必须带 `uifid`
 *     （header + query 两处都有）。
 *  4. 补上 `uifid` → 403 `Signature Not Found`：该接口在 `a_bogus` 之外还要求第二层
 *     `x-secsdk-web-signature`（见 [WebSign]，MD5）。
 *  5. 补上两层签名 → 接口放行。
 *
 * 参考开源实现：JoeanAmier/TikTokDownloader、Evil0ctal/Douyin_TikTok_Download_API。
 * 网络客户端走项目唯一出处 [AppHttp]（规范：OkHttp 唯一出处）。
 */
object DouyinDynamicSource {

    private const val TAG = "DouyinDynamic"

    /** 判定为「抖音登录已失效」的异常：动态页捕获后清登录态 + 发失效提醒。 */
    class DouyinAuthExpiredException(message: String) : IOException(message)

    /**
     * Hanser 的抖音 sec_uid（权威来源：用户 2026-12-14 提供的分享链接
     * `iesdouyin.com/share/user/<sec_uid>?...&sec_uid=...`）。
     */
    private const val HANSER_SEC_UID = "MS4wLjABAAAA0AMTEXyNL_yX0bBVVl6biDAwO8PSgraDmfC7-auLFc0"

    /** 作品列表接口。 */
    private const val POST_API = "https://www.douyin.com/aweme/v1/web/aweme/post/"

    /** 单次请求超时。 */
    private const val TIMEOUT_MS = 15_000L

    /** 桌面 Chrome UA，与 [ABogus] 的 UA 特征码配套。 */
    private const val UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

    /**
     * 拉一页作品。
     *
     * @param maxCursor 上一页最后的 `max_cursor`；首页传 0。
     * @param cookie 用户的抖音 Cookie 整串（由界面层从 [DouyinAuth] 读出传入）。
     * @param secUid 目标账号的 sec_uid（登录时从主页重定向取得；为空则请求不到数据）。
     */
    suspend fun fetch(maxCursor: Long = 0L, cookie: String): DouyinBatch = withContext(Dispatchers.IO) {
        if (cookie.isBlank()) throw IOException("抖音未登录")
        val secUid = HANSER_SEC_UID

        // msToken 既是 Cookie 也要作为 query 参数出现；a_bogus 对**包含 msToken 的整个 query** 签名
        val cookiePairs = cookie.split(";").mapNotNull {
            val idx = it.indexOf('=')
            if (idx <= 0) null else it.substring(0, idx).trim() to it.substring(idx + 1).trim()
        }
        fun cookieValue(name: String): String? =
            cookiePairs.firstOrNull { it.first.equals(name, ignoreCase = true) }?.second?.takeIf { it.isNotBlank() }

        // 登录态判据（2026-12-15 失效提醒）：扫码登录写入的 Cookie 必须带 sessionid；
        // 缺了说明 Cookie 已经不含登录身份（账号被登出 / 浏览器清过 / 只粘了半个 Cookie），
        // 按登录失效处理，由动态页清态 + 首页弹「以下登录已失效」。
        val sessionId = cookieValue("sessionid").orEmpty()
        if (sessionId.isBlank()) {
            throw DouyinAuthExpiredException("抖音 Cookie 缺少 sessionid，登录已失效")
        }

        val msToken = cookieValue("msToken").orEmpty()
        // uifid 必须同时出现在 header 和 query（服务端 ArgusSecurityPlugin 校验 "Uifid Not Found"）；
        // Cookie 里可能叫 uifid 或 UIFID，按大小写不敏感匹配
        val uifid = cookieValue("uifid").orEmpty()
        if (uifid.isBlank()) {
            // 没有 uifid 时服务端必报 "Uifid Not Found"；提前说清楚，免得和签名问题混一起。
            // 带上 Cookie 的键名（不含值）方便定位：到底是 WebView 没生成，还是保存时机太早
            val names = cookiePairs.joinToString(",") { it.first }
            throw IOException("抖音 Cookie 缺少 uifid，请到账号页重新打开抖音登录。已有键：$names")
        }

        // 参数照搬 JoeanAmier/TikTokDownloader `Account.generate_post_params()`，不自己加料
        val baseQuery = buildString {
            append("device_platform=webapp&aid=6383&channel=channel_pc_web")
            append("&pc_client_type=1&version_code=190500&version_name=19.5.0")
            append("&cookie_enabled=true&screen_width=1536&screen_height=864&browser_language=zh-CN")
            append("&browser_platform=Win32&browser_name=Chrome&browser_online=true&engine_name=Blink")
            append("&os_name=Windows&os_version=10&cpu_core_num=12&device_memory=8&platform=PC")
            append("&downlink=10&effective_type=4g&round_trip_time=200")
            append("&sec_user_id=").append(secUid)
            append("&max_cursor=").append(maxCursor)
            append("&locate_query=false&show_live_replay_strategy=1&need_time_list=1&time_list_query=0")
            append("&whale_cut_token=&cut_version=1&count=18&publish_video_strategy_type=2&from_user_page=1")
            append("&msToken=").append(msToken)
            append("&uifid=").append(uifid)
        }
        val aBogus = ABogus.sign(baseQuery)
        // 该接口有两层签名：a_bogus 之后再追加 x-secsdk-web-signature（缺了报 Signature Not Found）
        val signedQuery = WebSign.sign(
            query = "$baseQuery&a_bogus=${ABogus.urlEncode(aBogus)}",
            uifid = uifid,
        )
        val url = "$POST_API?$signedQuery"

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            .header("Cookie", cookie)
            .header("Referer", "https://www.douyin.com/user/$secUid")
            .header("Accept", "application/json, text/plain, */*")
            .apply { if (uifid.isNotBlank()) header("uifid", uifid) }
            .get()
            .build()

        val client = AppHttp.newBuilder().callTimeout(java.time.Duration.ofMillis(TIMEOUT_MS)).build()
        Log.w(TAG, "fetch: cursor=$maxCursor cookieLen=${cookie.length} msTokenLen=${msToken.length} uifidLen=${uifid.length} aBogusLen=${aBogus.length}")
        val raw = client.newCall(request).execute().use { resp ->
            val body = resp.body?.string()
            if (!resp.isSuccessful) {
                // 403 时服务端会在响应体里给原因（verify / 签名无效 / 缺 msToken）。
                // 真机 logcat 抓不到应用 W 级日志，所以把摘要直接拼进错误文案带到界面上。
                // ⚠️ 这里的 401/403 **不算**登录失效：实测 403 是 a_bogus / uifid 签名问题
                //（"Uifid Not Found" / "Signature Not Found"），登录态仍好 —— 当普通错误展示即可。
                val ct = resp.header("Content-Type") ?: "?"
                val brief = body?.take(160)?.replace(Regex("\\s+"), " ") ?: ""
                throw IOException("抖音接口返回 ${resp.code} [$ct] $brief")
            }
            body ?: throw IOException("抖音接口返回空")
        }
        val batch = parse(raw)
        // 真机 logcat 抓不到应用日志：解析结果为空时把摘要带进异常，界面能直接看到原因
        if (batch.items.isEmpty()) {
            val brief = raw.take(220).replace(Regex("\\s+"), " ")
            throw IOException("抖音返回 0 条作品（raw: $brief）")
        }
        batch
    }

    /** 单页结果。 */
    data class DouyinBatch(
        val items: List<HanserDynamic.DynamicItem>,
        val hasMore: Boolean,
        val nextMaxCursor: Long?,
    )

    /**
     * 解析 `/aweme/v1/web/aweme/post/` 的返回。
     *
     * 关注字段（已用开源实现样本核对）：
     *  - `aweme_list[].aweme_id` / `desc` / `create_time`（秒）
     *  - `aweme_list[].author.nickname` / `avatar_thumb.url_list[0]`
     *  - `aweme_list[].video.cover.url_list[0]`
     *  - `aweme_list[].statistics.digg_count` / `comment_count`
     */
    private fun parse(raw: String): DouyinBatch {
        val root = runCatching { JsonParser().parse(raw).asJsonObject }
            .getOrElse { throw IOException("抖音返回格式异常") }
        val list = root.getAsJsonArray("aweme_list")
            ?: throw IOException("抖音返回缺少 aweme_list")
        val hasMore = runCatching { root.get("has_more")?.asInt == 1 }.getOrDefault(false)
        val next = runCatching { root.get("max_cursor")?.asLong }.getOrNull()?.takeIf { it > 0L }
        val items = list.mapNotNull { el: JsonElement ->
            runCatching {
                val a = el.asJsonObject
                val id = a.get("aweme_id")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                if (id.isBlank() || id == "0") return@runCatching null
                val author = a.getAsJsonObject("author")
                val video = a.getAsJsonObject("video")
                val stats = a.getAsJsonObject("statistics")
                // video.cover 是对象 {uri, url_list[]}，不是数组
                val cover = video?.getAsJsonObject("cover")
                    ?.getAsJsonArray("url_list")?.firstOrNull()?.asString.orEmpty()
                val tsSec = a.get("create_time")?.takeIf { it.isJsonPrimitive }?.asString?.toLongOrNull()
                    ?: a.get("create_time")?.takeIf { it.isJsonPrimitive }?.asLong ?: 0L
                val tsMs = tsSec * 1000L
                val images = listOf(cover).filter { it.isNotBlank() }.map { it.toHttps() }
                // 共创作品：`author` 是对方，Hanser 在 `cooperation_info.co_creators[]` 里。
                // 合并成「Hanser 在前 + 其余共创者」——头像堆叠与名字顿号都按这个顺序。
                val authorName = author?.get("nickname")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                val authorAvatar = author?.getAsJsonObject("avatar_thumb")?.getAsJsonArray("url_list")
                    ?.firstOrNull()?.asString.orEmpty().toHttps()
                val authorSecUid = author?.get("sec_uid")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                val coCreators = a.getAsJsonObject("cooperation_info")
                    ?.getAsJsonArray("co_creators")?.mapNotNull { c: JsonElement ->
                        runCatching {
                            val o = c.asJsonObject
                            HanserDynamic.DynamicItem.CoAuthor(
                                name = o.get("nickname")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty(),
                                avatar = o.getAsJsonObject("avatar_thumb")?.getAsJsonArray("url_list")
                                    ?.firstOrNull()?.asString.orEmpty().toHttps(),
                            )
                        }.getOrNull()
                    }.orEmpty()
                // 首位必须是 Hanser：按 sec_uid 判定（权威值见 HANSER_SEC_UID）
                val coAuthors = buildList {
                    val main = HanserDynamic.DynamicItem.CoAuthor(authorName, authorAvatar)
                    val all = if (authorSecUid == HANSER_SEC_UID) listOf(main) + coCreators
                    else coCreators + listOf(main)
                    addAll(all.filter { it.name.isNotBlank() })
                }
                HanserDynamic.DynamicItem(
                    id = "douyin_$id",
                    source = "douyin",
                    title = "",
                    body = a.get("desc")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty(),
                    author = coAuthors.firstOrNull()?.name?.ifBlank { "Hanser" } ?: "Hanser",
                    avatar = coAuthors.firstOrNull()?.avatar.orEmpty(),
                    images = images,
                    timestampMs = tsMs,
                    timeText = HanserDynamic.relativeTime(tsMs),
                    likeCount = stats?.get("digg_count")?.takeIf { it.isJsonPrimitive }?.asInt ?: -1,
                    replyCount = stats?.get("comment_count")?.takeIf { it.isJsonPrimitive }?.asInt ?: -1,
                    url = "https://www.douyin.com/video/$id",
                    videoUrl = "https://www.douyin.com/video/$id",
                    cover = cover.toHttps(),
                )
            }.onFailure {
                Log.w(TAG, "抖音单条解析失败: ${it.javaClass.simpleName}: ${it.message}")
            }.getOrNull()
        }
        // raw 条数 vs 解析成功条数：不相等说明有条目被过滤（aweme_id 空 / 字段异常）
        Log.w(TAG, "parse: raw=${list.size()} ok=${items.size} hasMore=$hasMore next=$next")
        return DouyinBatch(items, hasMore, next)
    }

    private fun String.toHttps(): String =
        if (startsWith("http://", ignoreCase = true)) "https://" + substring(7) else this
}
