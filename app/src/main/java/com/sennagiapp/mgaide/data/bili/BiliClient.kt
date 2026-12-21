package com.sennagiapp.mgaide.data.bili

import android.net.Uri
import android.util.Log
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import com.sennagiapp.mgaide.data.network.AppHttp

/**
 * 哔哩哔哩 Web 接口的最小封装（不走 Retrofit：只有 5 个端点，且要手动带 Cookie/Referer）。
 *
 * 用的都是网页端同一套接口：
 *  - 扫码登录：`passport.bilibili.com/x/passport-login/web/qrcode/{generate,poll}`
 *  - 账号信息：`api.bilibili.com/x/web-interface/nav`
 *  - 视频信息：`api.bilibili.com/x/web-interface/view`（bvid → aid/cid，上报时必须用 aid）
 *  - 观看记录：`api.bilibili.com/x/v2/history/report`（纯上报，不碰播放量接口）
 *
 * 所有函数都在 IO 线程执行，失败统一返回 null / 空结果，绝不抛给调用方。
 *
 * 注：工程里 Gson 是 Retrofit 带来的 2.8.5，没有 `JsonParser.parseString` / `JsonObject.optXxx`，
 * 所以下面统一用 [str] / [num] / [obj] 这组本地扩展取字段。
 */
object BiliClient {

    const val TAG = "BiliAuth"

    private const val UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

    /**
     * 登录流程必须带 Cookie 罐。
     *
     * 2026-11-09 真机反馈「扫完就报网络异常」：新的扫码流程走
     * `account.bilibili.com/h5/account-h5/auth/scan-web`，登录态是随响应的
     * `Set-Cookie` 下发的（SESSDATA / bili_jct / DedeUserID），并不保证出现在
     * poll 返回的 `data.url` 里。没有 CookieJar 时这两个来源都拿不到 → 被判成失败。
     * 顺带 generate 阶段拿到的 buvid3 也会自动带上，降低风控概率。
     */
    private val cookieJar = BiliCookieJar()

    private val client: OkHttpClient by lazy {
        AppHttp.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .cookieJar(cookieJar)
            .build()
    }

    /** 解析 b23.tv 等分享短链：手动逐跳读 Location，不跟随 30x。 */
    private val redirectClient: OkHttpClient by lazy {
        AppHttp.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .retryOnConnectionFailure(true)
            .build()
    }

    data class QrTicket(val url: String, val key: String)

    /** bvid → aid/cid（上报历史必须带 aid；bvid 用于上报 Referer 与状态展示）。 */
    data class VideoRef(
        val bvid: String,
        val aid: Long,
        val cid: Long,
        val title: String,
        val durationSec: Int,
    )

    sealed class QrPoll {
        /** 未扫码 */
        data object Waiting : QrPoll()

        /** 已扫码，等待手机端确认 */
        data object Scanned : QrPoll()

        /** 二维码已失效 */
        data object Expired : QrPoll()

        /** 登录成功 */
        data class Success(val session: BiliSession) : QrPoll()

        data class Failed(val message: String) : QrPoll()
    }

    data class NavProfile(val mid: String, val uname: String, val avatar: String)

    /** 观看历史条目（`/x/web-interface/history/cursor`）。 */
    data class HistoryEntry(
        val bvid: String,
        val title: String,
        val author: String,
        val cover: String,
        val viewAtSec: Long,
        val durationSec: Int,
        val progressSec: Int,
    )

    sealed class HistoryResult {
        data class Ok(val entries: List<HistoryEntry>) : HistoryResult()

        /** SESSDATA 失效 / 未登录（-101 等）。 */
        data object Unauthorized : HistoryResult()

        data object Failed : HistoryResult()
    }

    // ── 扫码登录 ──────────────────────────────────────────────────────────

    suspend fun createQr(): QrTicket? = withContext(Dispatchers.IO) {
        val body = getJson(
            url = "https://passport.bilibili.com/x/passport-login/web/qrcode/generate?source=main-fe-header",
            referer = "https://www.bilibili.com/",
        ) ?: return@withContext null
        if (body.num("code").toInt() != 0) {
            Log.w(TAG, "generate 失败 code=${body.num("code")} msg=${body.str("message")}")
            return@withContext null
        }
        val data = body.obj("data") ?: return@withContext null
        val url = data.str("url").takeIf { it.isNotBlank() } ?: return@withContext null
        val key = data.str("qrcode_key").takeIf { it.isNotBlank() } ?: return@withContext null
        Log.i(TAG, "generate ok key=$key")
        QrTicket(url, key)
    }

    suspend fun pollQr(key: String): QrPoll = withContext(Dispatchers.IO) {
        val body = getJson(
            url = "https://passport.bilibili.com/x/passport-login/web/qrcode/poll" +
                "?qrcode_key=${Uri.encode(key)}&source=main-fe-header",
            referer = "https://www.bilibili.com/",
        ) ?: return@withContext QrPoll.Failed("网络异常（poll 请求失败）")
        if (body.num("code").toInt() != 0) {
            val message = body.str("message").ifBlank { "请求失败" }
            Log.w(TAG, "poll 外层失败 code=${body.num("code")} msg=$message")
            return@withContext QrPoll.Failed(message)
        }
        val data = body.obj("data") ?: return@withContext QrPoll.Failed("响应异常")
        val innerCode = data.num("code").toInt()
        Log.i(
            TAG,
            "poll code=$innerCode msg=${data.str("message")} url=${data.str("url").take(60)} jar=${cookieJar.names()}",
        )
        when (innerCode) {
            0 -> {
                val fromUrl = parseSessionFromRedirect(data.str("url"))
                val session = fromUrl?.takeIf { it.sessData.isNotBlank() } ?: cookieJar.session()
                if (session == null) {
                    Log.w(TAG, "登录成功但没拿到 SESSDATA：url=${data.str("url")} jar=${cookieJar.names()}")
                    com.sennagiapp.mgaide.data.local.CrashLogHelper.trace(
                        "login", "bili_no_sessdata", "jar=${cookieJar.names()}"
                    )
                    QrPoll.Failed("登录态解析失败")
                } else {
                    com.sennagiapp.mgaide.data.local.CrashLogHelper.trace("login", "bili_success")
                    QrPoll.Success(session)
                }
            }
            86101 -> QrPoll.Waiting
            86090 -> QrPoll.Scanned
            86038 -> QrPoll.Expired
            else -> QrPoll.Failed(data.str("message").ifBlank { "登录失败($innerCode)" })
        }
    }

    /**
     * 扫码成功时服务端不直接下发 Cookie，而是给一条带参数的跳转地址：
     * `https://passport.biligame.com/crossDomain?DedeUserID=..&SESSDATA=..&bili_jct=..&Expires=..`
     */
    private fun parseSessionFromRedirect(redirect: String): BiliSession? {
        if (redirect.isBlank()) return null
        val uri = runCatching { Uri.parse(redirect) }.getOrNull() ?: return null
        fun q(name: String): String = uri.getQueryParameter(name).orEmpty()
        val sess = q("SESSDATA")
        if (sess.isBlank()) return null
        val expiresSec = q("Expires").toLongOrNull() ?: 0L
        return BiliSession(
            sessData = sess,
            csrf = q("bili_jct"),
            mid = q("DedeUserID"),
            uname = "",
            avatar = "",
            expiresAt = if (expiresSec > 0L) expiresSec * 1000L else 0L,
        )
    }

    // ── 账号信息 ──────────────────────────────────────────────────────────

    suspend fun fetchNav(sessData: String): NavProfile? = withContext(Dispatchers.IO) {
        val body = getJson(
            url = "https://api.bilibili.com/x/web-interface/nav",
            referer = "https://www.bilibili.com/",
            cookie = "SESSDATA=$sessData",
        ) ?: return@withContext null
        if (body.num("code").toInt() != 0) return@withContext null
        val data = body.obj("data") ?: return@withContext null
        if (!data.bool("isLogin")) return@withContext null
        NavProfile(
            mid = data.num("mid").toString(),
            uname = data.str("uname"),
            avatar = data.str("face"),
        )
    }

    // ── 视频信息（bvid / av / 短链 → aid/cid） ─────────────────────────────

    /**
     * 曲目标识 → aid/cid。
     *
     * [source] 可以是 BV 号、av 号或任何 B 站链接（含 `b23.tv` 分享短链）——
     * 曲库 `bvId` / `bvLink` / `link` 字段怎么填都能落地，上报侧不再假设分区。
     * 短链逐跳读 Location（最多 5 跳），取出 BV / av 后再查 view 接口。
     */
    suspend fun resolveVideo(source: String): VideoRef? = withContext(Dispatchers.IO) {
        var current = source.trim()
        repeat(5) {
            BiliIds.bvOf(current)?.let { return@withContext fetchView("bvid", it) }
            BiliIds.avOf(current)?.let { return@withContext fetchView("aid", it.toString()) }
            if (!current.startsWith("http", ignoreCase = true)) return@withContext null
            current = followOnce(current).orEmpty()
            if (current.isEmpty()) return@withContext null
        }
        null
    }

    /** 只跟一跳：返回 Location 的绝对地址；不是跳转就返回 null。 */
    private fun followOnce(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", UA)
            .build()
        return runCatching {
            redirectClient.newCall(request).execute().use { resp ->
                val location = resp.header("Location") ?: return@use null
                if (location.startsWith("http", ignoreCase = true)) {
                    location
                } else {
                    resp.request.url.resolve(location)?.toString()
                }
            }
        }.getOrNull()
    }

    private fun fetchView(key: String, value: String): VideoRef? {
        val body = getJson(
            url = "https://api.bilibili.com/x/web-interface/view?$key=${Uri.encode(value)}",
            referer = "https://www.bilibili.com/",
        ) ?: return null
        if (body.num("code").toInt() != 0) return null
        val data = body.obj("data") ?: return null
        val aid = data.num("aid")
        if (aid <= 0L) return null
        // 多 P 视频取第一 P 的 cid（歌曲类条目基本都是单 P）
        var cid = data.num("cid")
        if (cid <= 0L) {
            cid = data.get("pages")
                ?.takeIf { it.isJsonArray }
                ?.asJsonArray
                ?.firstOrNull()
                ?.takeIf { it.isJsonObject }
                ?.asJsonObject
                ?.num("cid") ?: 0L
        }
        if (cid <= 0L) return null
        val bvid = BiliIds.bvOf(data.str("bvid")) ?: if (key == "bvid") value else ""
        return VideoRef(
            bvid = bvid,
            aid = aid,
            cid = cid,
            title = data.str("title"),
            durationSec = data.num("duration").toInt(),
        )
    }

    // ── 观看记录上报 ──────────────────────────────────────────────────────

    /**
     * @param progressSec 已观看秒数（服务端按这个值更新「看到哪」）
     * @return 接口 code，0 = 成功；-101 = 未登录；-111 = csrf 校验失败；-1 = 网络/解析失败
     */
    suspend fun reportHistory(
        sessData: String,
        csrf: String,
        bvid: String,
        ref: VideoRef,
        progressSec: Long,
    ): Int = withContext(Dispatchers.IO) {
        val form = FormBody.Builder()
            .add("aid", ref.aid.toString())
            .add("cid", ref.cid.toString())
            .add("progress", progressSec.coerceAtLeast(0L).toString())
            .add("platform", "pc")
            .add("csrf", csrf)
            .build()
        val request = Request.Builder()
            .url("https://api.bilibili.com/x/v2/history/report")
            .post(form)
            .header("User-Agent", UA)
            .header("Referer", "https://www.bilibili.com/video/$bvid")
            .header("Origin", "https://www.bilibili.com")
            .header("Cookie", "SESSDATA=$sessData; bili_jct=$csrf")
            .build()
        val text = runCatching {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            }
        }.getOrNull() ?: return@withContext -1
        runCatching { JsonParser().parse(text).asJsonObject.num("code").toInt() }.getOrDefault(-1)
    }

    // ── 观看历史读取 ──────────────────────────────────────────────────────

    /**
     * 拉取账号的观看历史（最近 [pages] × 30 条）。
     *
     * 翻页游标在 `data.cursor`：首屏不带 max/view_at，后续把上一页的游标带上；
     * `cursor.view_at == 0` 表示到底。type=archive 只取普通视频（番剧/直播不在这里）。
     */
    suspend fun fetchHistory(sessData: String, pages: Int = 3): HistoryResult =
        withContext(Dispatchers.IO) {
            val entries = mutableListOf<HistoryEntry>()
            var cursorMax = 0L
            var cursorViewAt = 0L
            repeat(pages.coerceAtLeast(1)) {
                val url = buildString {
                    append("https://api.bilibili.com/x/web-interface/history/cursor")
                    append("?ps=30&type=archive&business=archive")
                    if (cursorViewAt > 0L) append("&max=$cursorMax&view_at=$cursorViewAt")
                }
                val body = getJson(
                    url = url,
                    referer = "https://www.bilibili.com/account/history",
                    cookie = "SESSDATA=$sessData",
                ) ?: return@withContext HistoryResult.Failed
                when (body.num("code").toInt()) {
                    0 -> Unit
                    -101, -400, -403 -> return@withContext HistoryResult.Unauthorized
                    else -> return@withContext HistoryResult.Failed
                }
                val data = body.obj("data") ?: return@withContext HistoryResult.Ok(entries)
                val list = data.get("list")
                    ?.takeIf { it.isJsonArray }?.asJsonArray
                    ?: return@withContext HistoryResult.Ok(entries)
                for (i in 0 until list.size()) {
                    val item = list.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                    entries += HistoryEntry(
                        bvid = item.obj("history")?.str("bvid").orEmpty(),
                        title = item.str("title").ifBlank { item.str("show_title") },
                        author = item.str("author_name"),
                        // 封面常是 http://i0.hdslb.com/…，明文开不出去，统一升 https
                        cover = item.str("cover").replace("http://", "https://"),
                        viewAtSec = item.num("view_at"),
                        durationSec = item.num("duration").toInt(),
                        progressSec = item.num("progress").toInt(),
                    )
                }
                val cursor = data.obj("cursor") ?: return@withContext HistoryResult.Ok(entries)
                cursorMax = cursor.num("max")
                cursorViewAt = cursor.num("view_at")
                if (cursorViewAt <= 0L) return@withContext HistoryResult.Ok(entries)
            }
            HistoryResult.Ok(entries)
        }

    // ── 基础 ──────────────────────────────────────────────────────────────

    private fun getJson(url: String, referer: String, cookie: String? = null): JsonObject? {
        val builder = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", UA)
            .header("Referer", referer)
            .header("Origin", "https://www.bilibili.com")
            .header("Accept", "application/json, text/plain, */*")
        if (!cookie.isNullOrBlank()) builder.header("Cookie", cookie)
        val text = try {
            client.newCall(builder.build()).execute().use { resp ->
                val bodyText = resp.body?.string()
                if (!resp.isSuccessful) {
                    Log.w(TAG, "HTTP ${resp.code} $url -> ${bodyText?.take(200)}")
                    null
                } else {
                    bodyText
                }
            }
        } catch (t: Throwable) {
            // 这里必须留痕：扫码失败在界面上只会显示"网络异常"，没有日志等于盲猜
            Log.w(TAG, "请求异常 $url", t)
            null
        } ?: return null
        return runCatching { JsonParser().parse(text).asJsonObject }.getOrElse {
            Log.w(TAG, "JSON 解析失败 $url -> ${text.take(200)}")
            null
        }
    }

    // Gson 2.8.5 没有 JsonObject.optXxx，这几个扩展统一兜住「缺字段 / 类型不符」
    private fun JsonObject.str(name: String): String =
        runCatching { get(name)?.takeIf { !it.isJsonNull }?.asString }.getOrNull().orEmpty()

    private fun JsonObject.num(name: String): Long =
        runCatching { get(name)?.takeIf { !it.isJsonNull }?.asLong }.getOrNull() ?: 0L

    private fun JsonObject.bool(name: String): Boolean =
        runCatching { get(name)?.takeIf { !it.isJsonNull }?.asBoolean }.getOrNull() ?: false

    private fun JsonObject.obj(name: String): JsonObject? =
        get(name)?.takeIf { it.isJsonObject }?.asJsonObject
}

/**
 * 进程内的极简 Cookie 罐：只服务扫码登录这一条链路。
 * 键为 `domain|name`，覆盖同名不同域的重复下发；不做持久化（登录成功后只把
 * 三样凭据加密存进 [BiliAuth]，其余 buvid 之类的临时 cookie 丢了也无妨）。
 */
private class BiliCookieJar : CookieJar {

    private val jar = ConcurrentHashMap<String, Cookie>()

    private fun key(cookie: Cookie) = "${cookie.domain}|${cookie.name}"

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        cookies.forEach { jar[key(it)] = it }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> =
        jar.values.filter { it.matches(url) }

    fun names(): String = jar.keys.joinToString(",")

    private fun value(name: String): String? = jar.values
        .firstOrNull { it.name == name && it.expiresAt > System.currentTimeMillis() }
        ?.value

    fun session(): BiliSession? {
        val sess = value("SESSDATA")?.takeIf { it.isNotBlank() } ?: return null
        val cookie = jar.values.firstOrNull { it.name == "SESSDATA" }
        val expiresAt = cookie?.expiresAt?.takeIf { it in 1 until Long.MAX_VALUE } ?: 0L
        return BiliSession(
            sessData = sess,
            csrf = value("bili_jct").orEmpty(),
            mid = value("DedeUserID").orEmpty(),
            uname = "",
            avatar = "",
            expiresAt = expiresAt,
        )
    }
}
