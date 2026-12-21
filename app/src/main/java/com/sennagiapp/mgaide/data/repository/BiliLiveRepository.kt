package com.sennagiapp.mgaide.data.repository

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

data class BiliLiveRoomStatus(
    val uid: Long,
    val roomId: Long,
    val liveStatus: Int,
    val title: String?,
    val coverUrl: String?
)

data class BiliLivePlayUrls(
    val primaryUrl: String?,
    val fallbackUrl: String?
)

class BiliLiveRepository(private val httpClient: OkHttpClient) {
    private val defaultUserAgent =
        "Mozilla/5.0 (Linux; Android; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36"

    suspend fun fetchUserAvatarUrl(uid: Long): String? = withContext(Dispatchers.IO) {
        val url = "https://api.bilibili.com/x/space/acc/info?mid=$uid&jsonp=jsonp"
        val root = httpGetJson(url) ?: return@withContext null
        val data = root.get("data")?.takeIf { it.isJsonObject }?.asJsonObject ?: return@withContext null
        normalizeUrl(data.get("face")?.asStringOrNull()?.trim()?.takeIf { it.isNotBlank() })
    }

    suspend fun resolveRoomIdByUid(uid: Long): Long? = withContext(Dispatchers.IO) {
        val url = "https://api.live.bilibili.com/live_user/v1/Master/info?uid=$uid"
        val root = httpGetJson(url) ?: return@withContext null
        val data = root.get("data")?.takeIf { it.isJsonObject }?.asJsonObject ?: return@withContext null
        data.get("room_id")?.asLongOrNull()?.takeIf { it > 0L }
    }

    /**
     * 按 uid 查直播状态。
     *
     * 2026-12-14 用户「直播提醒弹不出来了」：原实现先走 `live_user/v1/Master/info` 拿 room_id，
     * 但该接口返回里**已不再带 room_id**（只剩 info / exp / follower_num）→ 解析为 null → 整条链
     * 静默返回 null，弹窗永远不触发。改用 `getRoomInfoOld?mid=`：一次请求就给出 roomid /
     * liveStatus / title / cover，正好是弹窗需要的全部字段，还省一次请求。
     */
    suspend fun fetchRoomStatus(uid: Long): BiliLiveRoomStatus? = withContext(Dispatchers.IO) {
        val url = "https://api.live.bilibili.com/room/v1/Room/getRoomInfoOld?mid=$uid"
        val root = httpGetJson(url) ?: return@withContext null
        val data = root.get("data")?.takeIf { it.isJsonObject }?.asJsonObject ?: return@withContext null
        val roomId = data.get("roomid")?.asLongOrNull()?.takeIf { it > 0L } ?: return@withContext null
        val liveStatus = data.get("liveStatus")?.asIntOrNull() ?: return@withContext null
        BiliLiveRoomStatus(
            uid = uid,
            roomId = roomId,
            liveStatus = liveStatus,
            title = data.get("title")?.asStringOrNull()?.trim()?.takeIf { it.isNotBlank() },
            coverUrl = normalizeUrl(data.get("cover")?.asStringOrNull()?.trim()?.takeIf { it.isNotBlank() })
        )
    }

    suspend fun fetchRoomStatus(uid: Long, roomId: Long): BiliLiveRoomStatus? = withContext(Dispatchers.IO) {
        val initUrl = "https://api.live.bilibili.com/room/v1/Room/room_init?id=$roomId"
        val initRoot = httpGetJson(initUrl) ?: return@withContext null
        val initData = initRoot.get("data")?.takeIf { it.isJsonObject }?.asJsonObject ?: return@withContext null
        val liveStatus = initData.get("live_status")?.asIntOrNull() ?: return@withContext null
        val (title, coverUrl) = if (liveStatus == 1 || liveStatus == 2) fetchRoomInfo(roomId = roomId, uid = uid) else (null to null)
        BiliLiveRoomStatus(
            uid = uid,
            roomId = roomId,
            liveStatus = liveStatus,
            title = title,
            coverUrl = coverUrl
        )
    }

    suspend fun fetchLivePlayUrls(roomId: Long, qn: Int = 10000): BiliLivePlayUrls = withContext(Dispatchers.IO) {
        val hlsDirect = fetchLiveHlsPlayUrl(roomId = roomId, quality = 1)
        if (!hlsDirect.isNullOrBlank()) {
            val fallback = fetchLivePlayUrlsFromPlayInfo(roomId = roomId, qn = qn)
            return@withContext BiliLivePlayUrls(
                primaryUrl = hlsDirect,
                fallbackUrl = fallback.primaryUrl
            )
        }

        fetchLivePlayUrlsFromPlayInfo(roomId = roomId, qn = qn)
    }

    private suspend fun fetchLivePlayUrlsFromPlayInfo(roomId: Long, qn: Int): BiliLivePlayUrls {
        val base = "https://api.live.bilibili.com/xlive/web-room/v2/index/getRoomPlayInfo"
        val tryUrls =
            listOf(
                "$base?room_id=$roomId&protocol=0&format=0&codec=0&qn=$qn&platform=h5&ptype=8",
                "$base?room_id=$roomId&protocol=0,1&format=0,1,2&codec=0,1&qn=$qn&platform=h5&ptype=8"
            )

        for (url in tryUrls) {
            val root = httpGetJson(url) ?: continue
            val urls = parsePlayUrls(root)
            if (!urls.primaryUrl.isNullOrBlank()) return urls
        }

        return BiliLivePlayUrls(primaryUrl = null, fallbackUrl = null)
    }

    private suspend fun fetchLiveHlsPlayUrl(roomId: Long, quality: Int): String? {
        val url =
            "https://api.live.bilibili.com/room/v1/Room/playUrl" +
                "?cid=$roomId" +
                "&platform=h5" +
                "&otype=json" +
                "&quality=$quality"
        val root = httpGetJson(url) ?: return null
        val data = root.get("data")?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val durl = data.get("durl")?.takeIf { it.isJsonArray }?.asJsonArray ?: return null
        val first = durl.firstOrNull()?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        return normalizeUrl(first.get("url")?.asStringOrNull())
    }

    private fun parsePlayUrls(root: JsonObject): BiliLivePlayUrls {
        val data =
            root.get("data")?.takeIf { it.isJsonObject }?.asJsonObject
                ?: return BiliLivePlayUrls(primaryUrl = null, fallbackUrl = null)
        val playurlInfo =
            data.get("playurl_info")?.takeIf { it.isJsonObject }?.asJsonObject
                ?: return BiliLivePlayUrls(primaryUrl = null, fallbackUrl = null)
        val playurl =
            playurlInfo.get("playurl")?.takeIf { it.isJsonObject }?.asJsonObject
                ?: return BiliLivePlayUrls(primaryUrl = null, fallbackUrl = null)
        val streams =
            playurl.get("stream")?.takeIf { it.isJsonArray }?.asJsonArray
                ?: return BiliLivePlayUrls(primaryUrl = null, fallbackUrl = null)

        val flvCandidates = ArrayList<Pair<Int, String>>()
        val hlsCandidates = ArrayList<Pair<Int, String>>()

        for (streamEl in streams) {
            val streamObj = streamEl.takeIf { it.isJsonObject }?.asJsonObject ?: continue
            val protocolName = streamObj.get("protocol_name")?.asStringOrNull().orEmpty()
            val formats = streamObj.get("format")?.takeIf { it.isJsonArray }?.asJsonArray ?: continue
            for (formatEl in formats) {
                val formatObj = formatEl.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                val formatName = formatObj.get("format_name")?.asStringOrNull().orEmpty()
                val codecs = formatObj.get("codec")?.takeIf { it.isJsonArray }?.asJsonArray ?: continue
                for (codecEl in codecs) {
                    val codecObj = codecEl.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                    val baseUrl = codecObj.get("base_url")?.asStringOrNull().orEmpty()
                    val urlInfos = codecObj.get("url_info")?.takeIf { it.isJsonArray }?.asJsonArray ?: continue
                    val firstInfo = urlInfos.firstOrNull()?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                    val host = firstInfo.get("host")?.asStringOrNull().orEmpty()
                    val extra = firstInfo.get("extra")?.asStringOrNull().orEmpty()
                    if (host.isBlank() || baseUrl.isBlank()) continue
                    val fullUrl = host + baseUrl + extra
                    val isHls =
                        protocolName.contains("hls", ignoreCase = true) ||
                            baseUrl.contains(".m3u8", ignoreCase = true) ||
                            formatName.contains("ts", ignoreCase = true)
                    val isFlv =
                        protocolName.contains("http_stream", ignoreCase = true) ||
                            baseUrl.contains(".flv", ignoreCase = true) ||
                            formatName.contains("flv", ignoreCase = true)

                    if (isFlv) {
                        val score =
                            (if (protocolName.contains("http_stream", ignoreCase = true)) 100 else 0) +
                                (if (formatName.contains("flv", ignoreCase = true)) 80 else 0) +
                                (if (baseUrl.contains(".flv", ignoreCase = true)) 80 else 0)
                        flvCandidates += score to fullUrl
                    } else if (isHls) {
                        val score =
                            (if (protocolName.contains("hls", ignoreCase = true)) 100 else 0) +
                                (if (baseUrl.contains(".m3u8", ignoreCase = true)) 100 else 0) +
                                (if (formatName.contains("ts", ignoreCase = true)) 50 else 0)
                        hlsCandidates += score to fullUrl
                    }
                }
            }
        }

        val flv = flvCandidates.maxByOrNull { it.first }?.second
        val hls = hlsCandidates.maxByOrNull { it.first }?.second
        return BiliLivePlayUrls(primaryUrl = flv ?: hls, fallbackUrl = if (flv != null) hls else null)
    }

    private suspend fun fetchRoomInfo(roomId: Long, uid: Long): Pair<String?, String?> {
        val (oldTitle, oldCover) = fetchRoomInfoOld(uid)

        val url = "https://api.live.bilibili.com/room/v1/Room/get_info?room_id=$roomId"
        val root = httpGetJson(url)
        val data = root?.get("data")?.takeIf { it.isJsonObject }?.asJsonObject

        val title = data?.get("title")?.asStringOrNull()?.trim()?.takeIf { it.isNotBlank() } ?: oldTitle
        val userCover = data?.get("user_cover")?.asStringOrNull()?.trim()?.takeIf { it.isNotBlank() }
        val keyframe = data?.get("keyframe")?.asStringOrNull()?.trim()?.takeIf { it.isNotBlank() }

        val coverRaw = oldCover ?: userCover ?: keyframe
        val cover = normalizeUrl(coverRaw)
        return title to cover
    }

    private suspend fun fetchRoomInfoOld(uid: Long): Pair<String?, String?> {
        val url = "https://api.live.bilibili.com/room/v1/Room/getRoomInfoOld?mid=$uid"
        val root = httpGetJson(url) ?: return null to null
        val data = root.get("data")?.takeIf { it.isJsonObject }?.asJsonObject ?: return null to null
        val title = data.get("title")?.asStringOrNull()?.trim()?.takeIf { it.isNotBlank() }
        val cover = normalizeUrl(data.get("cover")?.asStringOrNull()?.trim()?.takeIf { it.isNotBlank() })
        return title to cover
    }

    private fun normalizeUrl(raw: String?): String? {
        val v = raw?.trim().orEmpty()
        if (v.isBlank()) return null
        return when {
            v.startsWith("//") -> "https:$v"
            v.startsWith("http://") -> "https://${v.removePrefix("http://")}"
            else -> v
        }
    }

    private suspend fun httpGetJson(url: String): JsonObject? = withTimeoutOrNull(10_000L) {
        val request =
            Request.Builder()
                .url(url)
                .get()
                .header("User-Agent", defaultUserAgent)
                .header("Referer", "https://live.bilibili.com/")
                .header("Origin", "https://live.bilibili.com")
                .build()
        val raw =
            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@withTimeoutOrNull null
                resp.body?.string().orEmpty()
            }.trim()
        if (raw.isBlank()) return@withTimeoutOrNull null
        val el = runCatching { JsonParser().parse(raw) }.getOrNull() ?: return@withTimeoutOrNull null
        el.takeIf { it.isJsonObject }?.asJsonObject
    }
}

private fun com.google.gson.JsonElement.asStringOrNull(): String? {
    if (!isJsonPrimitive) return null
    val p = asJsonPrimitive
    return if (p.isString) p.asString else p.toString()
}

private fun com.google.gson.JsonElement.asLongOrNull(): Long? {
    if (!isJsonPrimitive) return null
    val p = asJsonPrimitive
    return when {
        p.isNumber -> runCatching { p.asLong }.getOrNull()
        p.isString -> p.asString.trim().toLongOrNull()
        else -> null
    }
}

private fun com.google.gson.JsonElement.asIntOrNull(): Int? {
    if (!isJsonPrimitive) return null
    val p = asJsonPrimitive
    return when {
        p.isNumber -> runCatching { p.asInt }.getOrNull()
        p.isString -> p.asString.trim().toIntOrNull()
        else -> null
    }
}
