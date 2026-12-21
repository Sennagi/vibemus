package com.sennagiapp.mgaide.data.network

import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * 网易云播客公开接口客户端（免登录）。
 * 仅读数据 + 解析音频直链；音频实际播放/缓存由播放器与 SongCache 走 URL 完成。
 */
object NeteaseRadioClient {

    // 你的切片来源播客（云村七月·Hanser直播翻唱合辑）
    const val DEFAULT_RADIO_ID = "960627777"

    private const val UA =
        "Mozilla/5.0 (Linux; Android 16) Chrome/120 Mobile Safari/537.36"

    private val client = AppHttp.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private fun getJson(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            .header("Referer", "https://music.163.com/")
            .header("Accept", "application/json")
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code}")
            return body
        }
    }

    /** 节目列表一页（按发布时间倒序，offset 从 0 开始） */
    fun fetchPrograms(radioId: String, limit: Int, offset: Int): List<NeteaseProgram> {
        val url = "https://music.163.com/api/dj/program/byradio?radioId=$radioId&limit=$limit&offset=$offset"
        val body = getJson(url)
        // 手动解析（避免为两个端点引入完整 DTO 树）：直接取 programs 数组
        val programs = mutableListOf<NeteaseProgram>()
        val obj = com.google.gson.JsonParser().parse(body).asJsonObject
        val arr = obj.getAsJsonArray("programs") ?: return programs
        for (el in arr) {
            val p = el.asJsonObject
            val mainSong = p.getAsJsonObject("mainSong")
            programs.add(
                NeteaseProgram(
                    name = p.get("name")?.asString,
                    createTime = p.get("createTime")?.asLong ?: 0L,
                    coverUrl = p.get("coverUrl")?.asString,
                    mainSong = mainSong?.let {
                        NeteaseSong(
                            id = it.get("id")?.asLong ?: 0L,
                            name = it.get("name")?.asString,
                            duration = it.get("duration")?.asLong ?: 0L
                        )
                    }
                )
            )
        }
        return programs
    }

    /** 电台信息 */
    fun fetchRadioInfo(radioId: String): NeteaseDjRadio? = runCatching {
        val body = getJson("https://music.163.com/api/djradio/get?id=$radioId")
        val dj = com.google.gson.JsonParser().parse(body).asJsonObject.getAsJsonObject("djRadio")
        NeteaseDjRadio(
            id = dj.get("id")?.asLong ?: 0L,
            name = dj.get("name")?.asString,
            programCount = dj.get("programCount")?.asInt ?: 0,
            desc = dj.get("desc")?.asString
        )
    }.getOrNull()

    /** mainSong id → outer/url 地址（302 到 CDN；需再解析，见 resolveAudioUrl） */
    fun audioOuterUrl(songId: Long): String =
        "https://music.163.com/song/media/outer/url?id=$songId.mp3"

    /**
     * outer/url → 真实 CDN 直链：用浏览器 UA 跟随重定向，绕开播放器 UA 的风控
     * （播放器直接请求 outer/url 会被返回 JSON，extractor 报 could-not-read-stream）。
     * 非外链 URL 原样返回。阻塞网络调用：须在播放器 IO 线程（ResolvingDataSource 内）执行。
     */
    fun resolveAudioUrl(url: String): String {
        if (!url.contains("music.163.com/song/media/outer/url")) return url
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", UA)
                .header("Referer", "https://music.163.com/")
                .build()
            client.newCall(req).execute().use { resp ->
                val finalUrl = resp.request.url.toString()
                val ct = resp.header("Content-Type").orEmpty()
                if (resp.isSuccessful && (ct.contains("audio", true) || ct.contains("octet", true))) {
                    android.util.Log.d("NeteaseSlice", "直链解析成功: $finalUrl")
                    finalUrl
                } else {
                    android.util.Log.e("NeteaseSlice", "直链解析返回非音频 ($ct)，HTTP ${resp.code}")
                    url
                }
            }
        }.getOrDefault(url)
    }

    /** 分享链接/radio 链接中提取 radioId（music.163.com/radio?id=xxx 或纯数字） */
    fun extractRadioId(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.matches(Regex("\\d{6,}"))) return trimmed
        Regex("radio\\?id=(\\d+)").find(trimmed)?.let { return it.groupValues[1] }
        Regex("[?&]id=(\\d+)").find(trimmed)?.let { return it.groupValues[1] }
        return null
    }
}
