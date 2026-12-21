package com.sennagiapp.mgaide.data.netease

import android.net.Uri
import android.util.Log
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import com.sennagiapp.mgaide.data.network.AppHttp

/**
 * 网易云音乐 Web 接口的最小封装（不走 Retrofit：端点少，且要手动带 WEAPI 加密与 Cookie）。
 *
 * 用的都是网页端同一套接口：
 *  - 扫码登录：`music.163.com/weapi/login/qrcode/{unikey,client/login}`
 *  - 账号信息：`music.163.com/api/nuser/account/get`（带 MUSIC_U Cookie 即返回昵称/UID/头像）
 *
 * 所有函数都在 IO 线程执行，失败统一返回 null / 空结果，绝不抛给调用方。
 *
 * 注：工程里 Gson 是 Retrofit 带来的 2.8.5，没有 `JsonParser.parseString` / `JsonObject.optXxx`，
 * 所以下面统一用 [str] / [num] / [obj] 这组本地扩展取字段。
 */
object NeteaseClient {

    const val TAG = "NeteaseAuth"

    private const val BASE = "https://music.163.com"

    /** 桌面版 UA：网易云对移动端 UA 的登录接口风控更严，PC Web 这套最稳。 */
    private const val UA =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) " +
            "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36"

    /** 短链跳转用移动端 UA：163cn.tv 在 App 分享语境下跳 y.music.163.com。 */
    private const val MOBILE_UA =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/125.0.0.0 Mobile Safari/537.36"

    /**
     * 播放日志上报域名。
     *
     * 这不是猜的：官方网页播放器的 biLog 就打到这里（2026-11-16 实测抓包确认，
     * `clientlogusf.music.163.com/weapi/feedback/weblog?csrf_token=…`，WEAPI 加密，
     * 浏览器带完整 Cookie 罐）。同一条链路在真账号上验证过：网页端点一次播放后，
     * 该歌立刻出现在「最近播放」里。
     */
    private const val CLIENTLOG_BASE = "https://clientlogusf.music.163.com"

    /** 官方网页版 biLog 的路径：把 `/api/feedback/weblog` 换成 `/weapi/` 前缀。 */
    private const val CLIENTLOG_PATH = "/weapi/feedback/weblog"

    /**
     * 排行计数（`play`）只认这个通道：同名接口发到 music.163.com 现在会回
     * `{"code":200,"data":"success"}` 但静默丢弃，最近播放能进、排行不涨。
     * 换到 clientlog 的 EAPI 并伪装成 macOS 桌面客户端后才记账（2026-11 参考实现实测）。
     *
     * 注意两个路径不一样：加密校验里写的是 `/api/feedback/weblog`，
     * 实际请求要打到 `/eapi/feedback/weblog`。
     */
    private const val EAPI_CLIENTLOG_BASE = "https://clientlog.music.163.com"
    private const val EAPI_DIGEST_PATH = "/api/feedback/weblog"
    private const val EAPI_URL_PATH = "/eapi/feedback/weblog"

    /** macOS 桌面客户端身份：UA 尾巴、Cookie 里的 os/appver 都要和它自洽。 */
    private const val EAPI_UA =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36 NeteaseMusicDesktop/3.1.14.3459"

    private val EAPI_COOKIES = linkedMapOf(
        "os" to "osx",
        "osver" to "27.2.1",
        "appver" to "3.1.14",
        "channel" to "netease",
    )

    /** 设备标识：第一次上报时由 NetEaseReporter 落盘后填进来，之后每次启动复用。 */
    @Volatile
    var deviceId: String = ""

    private val client: OkHttpClient by lazy {
        AppHttp.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    /** 短链解析专用：不自动跟随跳转，自己读 Location 取 songId。 */
    private val redirectClient: OkHttpClient by lazy {
        AppHttp.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }

    /** 登录链路用到的临时 Cookie（MUSIC_U / __csrf）；登录成功后只把凭据加密落盘。 */
    private val jar = ConcurrentHashMap<String, String>()

    data class QrTicket(val url: String, val key: String)

    sealed class QrPoll {
        /** 未扫码 */
        data object Waiting : QrPoll()

        /** 已扫码，等待手机端确认 */
        data object Scanned : QrPoll()

        /** 二维码已失效 */
        data object Expired : QrPoll()

        /** 登录成功 */
        data class Success(
            val musicU: String,
            val csrf: String,
            val nickname: String,
            val avatarUrl: String,
        ) : QrPoll()

        data class Failed(val message: String) : QrPoll()
    }

    data class AccountProfile(val uid: String, val nickname: String, val avatarUrl: String)

    /** 最近播放条目（`/weapi/play-record/song/list`）。 */
    data class RecentPlay(
        val songId: Long,
        val name: String,
        val artists: String,
        val cover: String,
        val playTimeMs: Long,
    )

    sealed class RecentResult {
        data class Ok(val entries: List<RecentPlay>) : RecentResult()

        /** MUSIC_U 失效 / 未登录（301 / -201）。 */
        data object Unauthorized : RecentResult()

        data object Failed : RecentResult()
    }

    // ── 分享链接 / 回读 ───────────────────────────────────────────────────

    /**
     * 从分享链接里取 songId（纯字符串解析，不联网）。
     *
     * 支持 `music.163.com/song?id=…`、`music.163.com/#/song?id=…`、
     * `y.music.163.com/m/song?id=…`、纯数字。`163cn.tv` 短链里没有 id，
     * 要走一次跳转，见 [resolveShareLinkSongId]。
     */
    fun songIdFromLink(link: String?): Long {
        val text = link?.trim().orEmpty()
        if (text.isEmpty()) return 0L
        if (text.all { it.isDigit() }) return text.toLongOrNull() ?: 0L
        if (!text.contains("163.com", ignoreCase = true)) return 0L
        Regex("[?&#]id=(\\d+)").find(text)?.let { match ->
            return match.groupValues[1].toLongOrNull() ?: 0L
        }
        Regex("/song/(\\d+)").find(text)?.let { match ->
            return match.groupValues[1].toLongOrNull() ?: 0L
        }
        return 0L
    }

    /**
     * 从播客节目链接里取 programId（`…/program?id=…`，含 `#/program?id=`）。
     *
     * 节目的 mainSong.id 是 voice 歌曲，没有独立歌曲页（`/song?id=` 会 404），
     * 上报也不能当 song 处理 —— 官方网页版对节目用的是 `type:"dj"` + 节目 id。
     */
    fun programIdFromLink(link: String?): Long {
        val text = link?.trim().orEmpty()
        if (!text.contains("program", ignoreCase = true)) return 0L
        Regex("program\\?id=(\\d+)").find(text)?.let { match ->
            return match.groupValues[1].toLongOrNull() ?: 0L
        }
        return 0L
    }

    /**
     * 解析 `163cn.tv` 分享短链：不跟随跳转，逐跳读 Location 直到出现 song id。
     * 落地页如果不再跳转，再从 HTML 里兜一次。
     */
    suspend fun resolveShareLinkSongId(link: String): Long = withContext(Dispatchers.IO) {
        var current = link.trim()
        if (current.isEmpty()) return@withContext 0L
        repeat(5) {
            songIdFromLink(current).takeIf { it > 0L }?.let { return@withContext it }
            val request = Request.Builder()
                .url(current)
                .header("User-Agent", MOBILE_UA)
                .get()
                .build()
            try {
                redirectClient.newCall(request).execute().use { resp ->
                    val location = resp.header("Location")
                    if (resp.isRedirect && !location.isNullOrBlank()) {
                        current = if (location.startsWith("http", ignoreCase = true)) {
                            location
                        } else {
                            runCatching { java.net.URI(current).resolve(location).toString() }
                                .getOrDefault("")
                        }
                        if (current.isBlank()) return@withContext 0L
                        return@repeat
                    }
                    val html = resp.body?.string().orEmpty()
                    Regex("[/=]song\\?id=(\\d+)").find(html)?.let { match ->
                        return@withContext match.groupValues[1].toLongOrNull() ?: 0L
                    }
                    return@withContext 0L
                }
            } catch (t: Throwable) {
                Log.w(TAG, "短链解析失败 $current", t)
                return@withContext 0L
            }
        }
        0L
    }

    /**
     * 最近播放（`/weapi/play-record/song/list`）：倒序、带播放时间，网页「最近播放」同源。
     * 未登录回 301 / -201；空列表也回 200 + 空 list。
     */
    suspend fun fetchRecentSongs(musicU: String, limit: Int = 100): RecentResult =
        withContext(Dispatchers.IO) {
            val body = postWeApi(
                path = "/weapi/play-record/song/list",
                params = JsonObject().apply {
                    addProperty("limit", limit)
                    addProperty("offset", 0)
                    addProperty("type", 1)
                },
                cookie = sessionCookie(musicU),
            ) ?: return@withContext RecentResult.Failed
            when (val code = body.num("code").toInt()) {
                200 -> Unit
                301, 302, -201 -> return@withContext RecentResult.Unauthorized
                else -> {
                    Log.w(TAG, "play-record 失败 code=$code msg=${body.str("message")}")
                    return@withContext RecentResult.Failed
                }
            }
            val list = body.obj("data")
                ?.get("list")
                ?.takeIf { it.isJsonArray }?.asJsonArray
                ?: return@withContext RecentResult.Ok(emptyList())
            val entries = ArrayList<RecentPlay>(list.size())
            for (i in 0 until list.size()) {
                val item = list.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                val song = item.obj("data") ?: continue
                val id = song.num("id")
                if (id <= 0L) continue
                val ar = song.get("ar")?.takeIf { it.isJsonArray }?.asJsonArray
                val artists = if (ar == null) "" else (0 until ar.size())
                    .mapNotNull { j ->
                        ar.get(j)?.takeIf { it.isJsonObject }?.asJsonObject
                            ?.str("name")?.takeIf { it.isNotBlank() }
                    }
                    .joinToString(" / ")
                entries += RecentPlay(
                    songId = id,
                    name = song.str("name"),
                    artists = artists,
                    cover = song.obj("al")?.str("picUrl").orEmpty().replace("http://", "https://"),
                    playTimeMs = item.num("playTime"),
                )
            }
            RecentResult.Ok(entries)
        }

    // ── 扫码登录 ──────────────────────────────────────────────────────────

    suspend fun createQr(): QrTicket? = withContext(Dispatchers.IO) {
        // 新一轮扫码先清掉上一轮的 Cookie（Mei 同款做法）：否则旧会话的 MUSIC_U
        // 可能被后续 poll 误当成新登录结果
        jar.clear()
        val body = postWeApi(
            path = "/weapi/login/qrcode/unikey",
            params = JsonObject().apply { addProperty("type", 1) },
        ) ?: return@withContext null
        val unikey = body.str("unikey").takeIf { it.isNotBlank() }
        if (unikey == null) {
            Log.w(TAG, "unikey 失败 code=${body.num("code")} msg=${body.str("message")}")
            return@withContext null
        }
        // 二维码内容就是网页版登录地址，网易云 App 扫它会进登录确认页
        QrTicket(
            url = "$BASE/login?codekey=${Uri.encode(unikey)}",
            key = unikey,
        )
    }

    suspend fun pollQr(key: String): QrPoll = withContext(Dispatchers.IO) {
        val params = JsonObject().apply {
            addProperty("key", key)
            addProperty("type", 1)
            addProperty("csrf_token", jar["__csrf"].orEmpty())
        }
        val body = postWeApi("/weapi/login/qrcode/client/login", params)
            ?: return@withContext QrPoll.Failed("网络异常（poll 请求失败）")
        when (val code = body.num("code").toInt()) {
            800 -> QrPoll.Expired
            801 -> QrPoll.Waiting
            802 -> QrPoll.Scanned
            803 -> {
                // MUSIC_U 可能只出现在响应体的 cookie 字段，也可能只出现在 Set-Cookie 头里，两边都取
                val musicU = extractMusicU(body.str("cookie"))
                    ?: jar["MUSIC_U"]?.takeIf { it.isNotBlank() }
                    ?: return@withContext QrPoll.Failed("登录态解析失败").also {
                        com.sennagiapp.mgaide.data.local.CrashLogHelper.trace("login", "netease_no_music_u")
                    }
                com.sennagiapp.mgaide.data.local.CrashLogHelper.trace("login", "netease_success")
                QrPoll.Success(
                    musicU = musicU,
                    csrf = jar["__csrf"].orEmpty(),
                    nickname = body.str("nickname"),
                    avatarUrl = body.str("avatarUrl"),
                )
            }
            else -> {
                Log.w(TAG, "poll 失败 code=$code msg=${body.str("message")}")
                QrPoll.Failed(body.str("message").ifBlank { "登录失败($code)" })
            }
        }
    }

    // ── 账号信息 ──────────────────────────────────────────────────────────

    /**
     * 查账号资料（昵称 / UID / 头像）。
     * @return null = 登录态失效或网络异常（调用方据此清登录态）
     */
    suspend fun fetchAccount(musicU: String): AccountProfile? = withContext(Dispatchers.IO) {
        val body = postJson(
            path = "/api/nuser/account/get",
            body = JsonObject(),
            cookie = "MUSIC_U=$musicU",
        ) ?: return@withContext null
        if (body.num("code").toInt() != 200) {
            Log.w(TAG, "account/get 失败 code=${body.num("code")} msg=${body.str("message")}")
            return@withContext null
        }
        val profile = body.obj("profile") ?: return@withContext null
        AccountProfile(
            uid = profile.num("userId").toString(),
            nickname = profile.str("nickname"),
            avatarUrl = profile.str("avatarUrl").replace("http://", "https://"),
        )
    }

    /**
     * 登录态健康检查：只想要「Ok / 失效 / 网络异常」三种结论时用。
     *
     * 服务端未登录时 `account/get` 回 `code=301`（部分接口回 -201/302），
     * 200 但 `profile` 为空也算失效；其余一律当网络/服务异常，不动登录态。
     */
    sealed class AccountState {
        data class Ok(val profile: AccountProfile) : AccountState()
        data object Expired : AccountState()
        data object Error : AccountState()
    }

    suspend fun fetchAccountState(cookie: String): AccountState = withContext(Dispatchers.IO) {
        val body = postJson(
            path = "/api/nuser/account/get",
            body = JsonObject(),
            cookie = cookie,
        ) ?: return@withContext AccountState.Error
        val code = body.num("code").toInt()
        val profile = body.obj("profile")
        when {
            code == 200 && profile != null -> AccountState.Ok(
                AccountProfile(
                    uid = profile.num("userId").toString(),
                    nickname = profile.str("nickname"),
                    avatarUrl = profile.str("avatarUrl").replace("http://", "https://"),
                )
            )

            code == 200 || code == 301 || code == 302 || code == -201 ->
                AccountState.Expired

            else -> {
                Log.w(TAG, "account/get 异常 code=$code msg=${body.str("message")}")
                AccountState.Error
            }
        }
    }

    // ── 播放上报 ──────────────────────────────────────────────────────────

    /**
     * 上报「开始播放」。
     *
     * 歌曲：只进「最近播放」，排行计数靠 [reportPlay]；
     * 播客（dj）：涨节目页「播放次数」。
     *
     * 通道与官方网页播放器一致（WEAPI clientlogusf）。2026-11-16 冷门节目对照：EAPI
     * clientlog 的同一条 startplay 也是 +2，换通道不影响服务端加几次，故保持网页口径。
     */
    suspend fun reportStartPlay(
        cookie: String,
        csrf: String,
        songId: Long,
        dj: Boolean = false,
    ): Boolean = withContext(Dispatchers.IO) {
        val payload = JsonObject().apply {
            addProperty("id", songId)
            addProperty("type", if (dj) "dj" else "song")
            addProperty("content", "id=$songId")
            addProperty("mainsite", "1")
            addProperty("mainsiteWeb", "1")
        }
        sendClientLog(cookie, csrf, "startplay", payload)
    }

    /**
     * 上报「一次播放结束」，这是涨听歌排行的那条。
     *
     * @param playedSeconds 实际播放秒数：不足 60 秒服务端不计入听歌量，调用方不要上报
     * @param end playend=正常播完 / ui=用户切歌 / interrupt=被打断
     */
    suspend fun reportPlay(
        cookie: String,
        csrf: String,
        songId: Long,
        playedSeconds: Int,
        end: String,
    ): Boolean = withContext(Dispatchers.IO) {
        val payload = JsonObject().apply {
            addProperty("type", "song")
            addProperty("wifi", 0)
            addProperty("download", 0)
            addProperty("id", songId)
            addProperty("time", playedSeconds)
            addProperty("end", end)
            addProperty("source", "list")
            addProperty("sourceId", songId)
            addProperty("mainsite", "1")
            addProperty("mainsiteWeb", "1")
            addProperty("content", "id=$songId")
        }
        sendClientLog(cookie, csrf, "play", payload)
    }

    /**
     * 播客节目「收听」上报：`music.163.com/weapi/dj/program/listen`。
     *
     * 官方网页播放器开播瞬间会发它（载荷 `{"id":节目id}`），按官方口径照发；但 2026-11-16
     * 屏蔽对照确认它本身不涨「播放次数」（涨次数的是 [reportStartPlay] 的 dj 分支）。
     * 服务端回空 body，所以这里不走 [execute] 的 JSON 解析，只看 HTTP 状态。
     */
    suspend fun reportProgramListen(
        cookie: String,
        csrf: String,
        programId: Long,
    ): Boolean = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("id", programId)
            addProperty("csrf_token", csrf)
        }
        val encrypted = NeteaseCrypto.encrypt(body.toString())
        val request = Request.Builder()
            .url("$BASE/weapi/dj/program/listen?csrf_token=$csrf")
            .post(
                FormBody.Builder()
                    .add("params", encrypted.params)
                    .add("encSecKey", encrypted.encSecKey)
                    .build()
            )
            .header("User-Agent", UA)
            .header("Referer", "$BASE/")
            .header("Origin", BASE)
            .header("Cookie", cookie)
            .build()
        try {
            client.newCall(request).execute().use { resp ->
                resp.headers.values("Set-Cookie").forEach { absorbCookie(it) }
                if (!resp.isSuccessful) {
                    Log.w(TAG, "program/listen HTTP ${resp.code}")
                    false
                } else {
                    true
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "program/listen 请求异常", t)
            false
        }
    }

    /**
     * 打一条播放日志。
     *
     * 请求体是 `params` + `encSecKey`（WEAPI 双层 AES + RSA），业务 JSON 放在
     * `logs` 里、且本身就是一段 JSON 字符串 —— 与官方 biLog 的格式逐字对齐。
     */
    private fun sendClientLog(
        cookie: String,
        csrf: String,
        action: String,
        payload: JsonObject,
    ): Boolean {
        val logs = JsonArray().apply {
            add(
                JsonObject().apply {
                    addProperty("action", action)
                    add("json", payload)
                }
            )
        }
        val body = JsonObject().apply {
            addProperty("logs", logs.toString())
            addProperty("csrf_token", csrf)
        }
        val encrypted = NeteaseCrypto.encrypt(body.toString())
        // 只有歌曲的 play 要 EAPI 才涨排行；startplay 仍走官方网页的 WEAPI 通道。
        val eapiPlay = action == "play"
        val request = if (eapiPlay) {
            // 排行计数走 clientlog 的 EAPI；WEAPI 那条只进最近播放，不涨排行
            val header = eapiHeader(csrf, cookie)
            val eapiBody = JsonObject().apply {
                addProperty("logs", logs.toString())
                addProperty("e_r", false)
                add("header", JsonObject().apply {
                    header.forEach { (name, value) -> addProperty(name, value) }
                })
            }
            Request.Builder()
                .url(EAPI_CLIENTLOG_BASE + EAPI_URL_PATH)
                .post(
                    FormBody.Builder()
                        .add(
                            "params",
                            NeteaseCrypto.eapi(EAPI_DIGEST_PATH, eapiBody.toString()),
                        )
                        .build()
                )
                .header("User-Agent", EAPI_UA)
                .header(
                    "Cookie",
                    header.entries.joinToString("; ") {
                        "${Uri.encode(it.key)}=${Uri.encode(it.value)}"
                    },
                )
                .build()
        } else {
            val form = FormBody.Builder()
                .add("params", encrypted.params)
                .add("encSecKey", encrypted.encSecKey)
                .build()
            Request.Builder()
                .url("$CLIENTLOG_BASE$CLIENTLOG_PATH?csrf_token=$csrf")
                .post(form)
                .header("User-Agent", UA)
                .header("Referer", "$BASE/")
                .header("Origin", BASE)
                .header("Cookie", cookie)
                .build()
        }
        val response = execute(
            request,
            if (eapiPlay) EAPI_URL_PATH else CLIENTLOG_PATH,
        ) ?: run {
            Log.w(TAG, "clientlog $action 无响应（HTTP/解析失败）")
            return false
        }
        // 服务端对格式正确的日志统一回 {"code":200,"data":"success"}，只当"请求送达"看
        val ok = response.num("code").toInt() == 200
        if (!ok) {
            Log.w(TAG, "clientlog $action 失败 code=${response.num("code")} msg=${response.str("message")}")
        }
        return ok
    }

    /**
     * 登录期拿到的整罐 Cookie（`MUSIC_U` / `__csrf` / `NMTID` / …）。
     *
     * 上报要连整罐一起发：官方客户端就是把浏览器 Cookie 原样带上，服务端据此
     * 把日志归属到账号与设备，只塞 MUSIC_U 有可能被静默丢弃。
     */
    fun cookieJar(): String = jar.entries
        .filter { it.key.isNotBlank() && it.value.isNotBlank() }
        .joinToString("; ") { "${it.key}=${it.value}" }

    /**
     * EAPI 的 `header`：客户端身份 + 会话凭据，服务端会拿它校验来源。
     * 同一份内容既进加密载荷，也当 Cookie 头（官方 macOS 客户端就是这样发的）。
     */
    private fun eapiHeader(csrf: String, cookie: String): LinkedHashMap<String, String> {
        val jar = cookie.split(";").map { it.trim() }
            .filter { it.isNotEmpty() && it.contains('=') }
            .associate { it.substringBefore('=').trim() to it.substringAfter('=').trim() }
        val header = linkedMapOf(
            "__csrf" to csrf,
            "deviceId" to deviceId,
            "requestId" to "${System.currentTimeMillis()}_${(1000..9999).random()}",
        )
        header.putAll(EAPI_COOKIES)
        jar["MUSIC_A"]?.let { header["MUSIC_A"] = it }
        jar["MUSIC_U"]?.let { header["MUSIC_U"] = it }
        return header
    }

    // ── 基础 ──────────────────────────────────────────────────────────────

    /** WEAPI：表单提交加密后的 params + encSecKey。 */
    private fun postWeApi(path: String, params: JsonObject, cookie: String? = null): JsonObject? {
        val encrypted = NeteaseCrypto.encrypt(params.toString())
        val form = FormBody.Builder()
            .add("params", encrypted.params)
            .add("encSecKey", encrypted.encSecKey)
            .build()
        val request = Request.Builder()
            .url(BASE + path)
            .post(form)
            .header("User-Agent", UA)
            .header("Referer", "$BASE/")
            .header("Origin", BASE)
            .header("Cookie", cookie ?: cookieHeader())
            .build()
        return execute(request, path)
    }

    /** 普通 API：明文 JSON。 */
    private fun postJson(path: String, body: JsonObject, cookie: String? = null): JsonObject? {
        val request = Request.Builder()
            .url(BASE + path)
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .header("User-Agent", UA)
            .header("Referer", "$BASE/")
            .header("Origin", BASE)
            .header("Cookie", cookie ?: cookieHeader())
            .build()
        return execute(request, path)
    }

    private fun execute(request: Request, path: String): JsonObject? {
        val text = try {
            client.newCall(request).execute().use { resp ->
                resp.headers.values("Set-Cookie").forEach { absorbCookie(it) }
                val bodyText = resp.body?.string()
                if (!resp.isSuccessful) {
                    Log.w(TAG, "HTTP ${resp.code} $path -> ${bodyText?.take(200)}")
                    null
                } else {
                    bodyText
                }
            }
        } catch (t: Throwable) {
            // 这里必须留痕：扫码失败在界面上只会显示"网络异常"，没有日志等于盲猜
            Log.w(TAG, "请求异常 $path", t)
            null
        } ?: return null
        return runCatching { JsonParser().parse(text).asJsonObject }.getOrElse {
            Log.w(TAG, "JSON 解析失败 $path -> ${text.take(200)}")
            null
        }
    }

    private fun cookieHeader(): String = buildString {
        append("os=pc; appver=3.1.17")
        jar.forEach { (name, value) ->
            if (value.isNotBlank()) append("; $name=$value")
        }
    }

    /** 已登录账号的 Cookie：网页端 os/appver + MUSIC_U + 登录时拿到的整罐 Cookie。 */
    fun sessionCookie(musicU: String): String = buildString {
        append("os=pc; appver=3.1.17")
        if (musicU.isNotBlank()) append("; MUSIC_U=$musicU")
        jar.forEach { (name, value) ->
            if (value.isNotBlank() && name != "MUSIC_U") append("; $name=$value")
        }
    }

    private fun absorbCookie(raw: String) {
        val pair = raw.substringBefore(';').trim()
        val name = pair.substringBefore('=').trim()
        val value = pair.substringAfter('=', "").trim()
        if (name.isNotEmpty() && value.isNotEmpty()) jar[name] = value
    }

    private fun extractMusicU(cookieText: String): String? {
        if (cookieText.isBlank()) return null
        val match = Regex("(?:^|[;,\\s])MUSIC_U=([^;,\\s]+)", RegexOption.IGNORE_CASE)
            .find(cookieText) ?: return null
        return match.groupValues[1].trim().trim('"').takeIf { it.isNotEmpty() }
    }

    // Gson 2.8.5 没有 JsonObject.optXxx，这几个扩展统一兜住「缺字段 / 类型不符」
    private fun JsonObject.str(name: String): String =
        runCatching { get(name)?.takeIf { !it.isJsonNull }?.asString }.getOrNull().orEmpty()

    private fun JsonObject.num(name: String): Long =
        runCatching { get(name)?.takeIf { !it.isJsonNull }?.asLong }.getOrNull() ?: 0L

    private fun JsonObject.obj(name: String): JsonObject? =
        get(name)?.takeIf { it.isJsonObject }?.asJsonObject
}
