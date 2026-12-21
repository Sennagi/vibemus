package com.sennagiapp.mgaide.mcp

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonArray
import com.google.gson.JsonPrimitive
import com.sennagiapp.mgaide.data.network.CloudWallpaperItem
import com.sennagiapp.mgaide.data.network.RetrofitClient
import com.sennagiapp.mgaide.data.network.primaryLink
import com.sennagiapp.mgaide.data.repository.BiliLiveRepository
import com.sennagiapp.mgaide.data.repository.IdentityCardRepository
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.Dispatchers
import okhttp3.OkHttpClient
import java.io.File
import java.io.FileReader
import java.io.PipedInputStream
import java.io.PipedOutputStream
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import com.sennagiapp.mgaide.data.network.AppHttp
import com.sennagiapp.mgaide.data.local.AppJson

class McpHttpServer(
    private val context: Context,
    private val musicViewModel: MusicViewModel? = null,
    port: Int = 0
) : NanoHTTPD(port) {

    private val gson = AppJson.gson
    private val biliRepo = BiliLiveRepository(AppHttp.client)
    private val cardRepo = IdentityCardRepository(context)

    companion object {
        const val TAG = "McpHttpServer"
        const val DEFAULT_PORT = 8848
        const val MCP_VERSION = "2025-03-26"
        const val SERVER_NAME = "mgaide-mcp-server"
        const val SERVER_VERSION = "1.0.0"
        const val SESSION_TIMEOUT_MS = 300000L

        val CAPABILITIES = listOf(
            McpCapability("get_live_status", "获取直播状态", "获取B站直播间状态信息，包括是否直播中、标题、封面等"),
            McpCapability("get_wallpapers", "获取相册壁纸", "获取毛怪助手相册中的壁纸列表"),
            McpCapability("search_music", "搜索音乐", "搜索毛怪助手曲库中的音乐"),
            McpCapability("get_favorites", "获取收藏列表", "获取用户收藏的音乐列表"),
            McpCapability("get_quku", "获取曲库列表", "获取毛怪助手完整曲库列表"),
            McpCapability("get_listening_history", "获取听歌记录", "获取用户的听歌历史记录"),
            McpCapability("get_card_exchange_records", "获取名片交换记录", "获取蓝牙名片交换的历史记录"),
            McpCapability("get_history_debug", "听歌数据诊断", "导出时长账本、次数账本与播放明细的当前状态，用于排查统计与明细不一致")
        )
    }

    data class McpCapability(
        val id: String,
        val name: String,
        val description: String
    )

    private val sessions = ConcurrentHashMap<String, SessionState>()
    private val cleanupExecutor = Executors.newSingleThreadScheduledExecutor()

    private class SessionState {
        val id: String = UUID.randomUUID().toString()
        val createdAt: Long = System.currentTimeMillis()
        var lastActivity: Long = System.currentTimeMillis()
        val sseClients = ConcurrentHashMap<String, PipedOutputStream>()
    }

    init {
        cleanupExecutor.scheduleWithFixedDelay({
            cleanupExpiredSessions()
        }, 60, 60, TimeUnit.SECONDS)
    }

    private fun cleanupExpiredSessions() {
        val now = System.currentTimeMillis()
        val expired = sessions.filterValues { now - it.lastActivity > SESSION_TIMEOUT_MS }
        expired.forEach { (id, state) ->
            state.sseClients.values.forEach {
                runCatching { it.close() }
            }
            sessions.remove(id)
            Log.d(TAG, "Cleaned up expired session: $id")
        }
    }

    override fun start() {
        super.start()
        Log.d(TAG, "MCP server started on port $listeningPort")
    }

    override fun stop() {
        cleanupExecutor.shutdown()
        sessions.values.forEach { state ->
            state.sseClients.values.forEach {
                runCatching { it.close() }
            }
        }
        sessions.clear()
        super.stop()
        Log.d(TAG, "MCP server stopped")
    }

    override fun serve(session: IHTTPSession): Response {
        val uri = session.uri
        val method = session.method

        return try {
            when {
                uri == "/mcp" || uri == "/mcp/" -> handleMcpEndpoint(session)
                uri == "/" -> newFixedLengthResponse(
                    Response.Status.OK,
                    "application/json",
                    gson.toJson(mapOf(
                        "name" to SERVER_NAME,
                        "version" to SERVER_VERSION,
                        "protocol" to "mcp-streamable-http",
                        "capabilities" to CAPABILITIES.map { mapOf(
                            "id" to it.id,
                            "name" to it.name,
                            "description" to it.description
                        )}
                    ))
                )
                else -> corsResponse(
                    Response.Status.NOT_FOUND,
                    mapOf("error" to "Not found")
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Serve error", e)
            corsResponse(
                Response.Status.OK,
                jsonRpcError(null, -32603, "Internal error: ${e.message}")
            )
        }
    }

    private fun handleMcpEndpoint(session: IHTTPSession): Response {
        if (session.method == Method.OPTIONS) {
            return corsOptionsResponse()
        }

        return when (session.method) {
            Method.GET -> handleMcpGet(session)
            Method.POST -> handleMcpPost(session)
            Method.DELETE -> handleMcpDelete(session)
            else -> corsResponse(Response.Status.METHOD_NOT_ALLOWED, mapOf("error" to "Method not allowed"))
        }
    }

    private fun handleMcpGet(session: IHTTPSession): Response {
        val sessionId = getSessionId(session)

        val state = sessionId
            ?.let(sessions::get)
            ?.also { it.lastActivity = System.currentTimeMillis() }
            ?: SessionState().also { sessions[it.id] = it }

        val pipedInput = PipedInputStream()
        val pipedOutput = PipedOutputStream(pipedInput)
        val clientId = UUID.randomUUID().toString()
        state.sseClients[clientId] = pipedOutput

        val response = newChunkedResponse(Response.Status.OK, "text/event-stream", pipedInput)
        response.addHeader("Content-Type", "text/event-stream")
        response.addHeader("Cache-Control", "no-cache")
        response.addHeader("Connection", "keep-alive")
        response.addHeader("Mcp-Session-Id", state.id)
        response.addHeader("Access-Control-Allow-Origin", "*")
        response.addHeader("Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS")
        response.addHeader("Access-Control-Allow-Headers", "Content-Type, Authorization, Mcp-Session-Id")
        response.addHeader("Access-Control-Expose-Headers", "Mcp-Session-Id")

        sendSseEvent(pipedOutput, "endpoint", "/mcp?session_id=${state.id}")

        return response
    }

    private fun handleMcpPost(session: IHTTPSession): Response {
        val body = readBody(session)

        if (body.isBlank()) {
            return corsResponse(Response.Status.BAD_REQUEST, mapOf("error" to "Empty request body"))
        }

        val request = runCatching { gson.fromJson(body, JsonObject::class.java) }.getOrNull()
            ?: return corsResponse(Response.Status.BAD_REQUEST, mapOf("error" to "Invalid JSON"))

        val jsonrpc = request.get("jsonrpc")?.asString
        val id = request.get("id")
        val methodName = request.get("method")?.asString

        if (jsonrpc != "2.0") {
            return corsResponse(
                Response.Status.OK,
                jsonRpcError(id, -32600, "Invalid Request")
            )
        }

        if (methodName == null) {
            return corsResponse(
                Response.Status.OK,
                jsonRpcError(id, -32600, "Missing method")
            )
        }

        val sessionId = getSessionId(session)
        sessionId?.let(sessions::get)?.lastActivity = System.currentTimeMillis()

        val params = request.getAsJsonObject("params")

        val result = when (methodName) {
            "initialize" -> handleInitialize(params)
            "tools/list" -> handleToolsList()
            "tools/call" -> handleToolsCall(params)
            "resources/list" -> handleResourcesList()
            "prompts/list" -> handlePromptsList()
            "notifications/initialized" -> {
                return corsResponse(Response.Status.ACCEPTED, "")
            }
            else -> jsonRpcError(id, -32601, "Method not found: $methodName")
        }

        val responseObj = JsonObject().apply {
            addProperty("jsonrpc", "2.0")
            add("id", id ?: JsonPrimitive(null as String?))
            if (result.has("error")) {
                add("error", result.get("error"))
            } else {
                add("result", result.get("result") ?: JsonObject())
            }
        }

        val response = corsResponse(Response.Status.OK, responseObj)
        if (sessionId != null) {
            response.addHeader("Mcp-Session-Id", sessionId)
        }
        return response
    }

    private fun handleMcpDelete(session: IHTTPSession): Response {
        val sessionId = getSessionId(session)
        if (sessionId != null) {
            sessions.remove(sessionId)?.sseClients?.values?.forEach {
                runCatching { it.close() }
            }
        }
        return corsResponse(Response.Status.OK, mapOf("status" to "closed"))
    }

    private fun getSessionId(session: IHTTPSession): String? {
        return session.headers["mcp-session-id"]
            ?: session.headers["Mcp-Session-Id"]
            ?: session.parms["session_id"]
    }

    private fun sendSseEvent(output: PipedOutputStream, event: String, data: String) {
        try {
            output.write("event: $event\n".toByteArray())
            output.write("data: $data\n\n".toByteArray())
            output.flush()
        } catch (_: Exception) {}
    }

    private fun handleInitialize(params: JsonObject?): JsonObject {
        val result = JsonObject().apply {
            addProperty("protocolVersion", MCP_VERSION)
            add("serverInfo", JsonObject().apply {
                addProperty("name", SERVER_NAME)
                addProperty("version", SERVER_VERSION)
            })
            add("capabilities", JsonObject().apply {
                add("tools", JsonObject().apply {
                    addProperty("listChanged", false)
                })
                add("resources", JsonObject().apply {
                    addProperty("listChanged", false)
                    addProperty("subscribe", false)
                })
                add("logging", JsonObject())
            })
        }
        return JsonObject().apply { add("result", result) }
    }

    private fun handleToolsList(): JsonObject {
        val toolsArray = JsonArray()
        CAPABILITIES.forEach { cap ->
            toolsArray.add(JsonObject().apply {
                addProperty("name", cap.id)
                addProperty("description", cap.description)
                add("inputSchema", JsonObject().apply {
                    addProperty("type", "object")
                    add("properties", when (cap.id) {
                        "get_live_status" -> JsonObject().apply {
                            add("uid", JsonObject().apply {
                                addProperty("type", "integer")
                                addProperty("description", "B站用户UID")
                            })
                        }
                        "search_music" -> JsonObject().apply {
                            add("query", JsonObject().apply {
                                addProperty("type", "string")
                                addProperty("description", "搜索关键词")
                            })
                        }
                        else -> JsonObject()
                    })
                    when (cap.id) {
                        "get_live_status" -> add("required", JsonArray().apply { add("uid") })
                        "search_music" -> add("required", JsonArray().apply { add("query") })
                        else -> add("required", JsonArray())
                    }
                })
            })
        }
        val result = JsonObject().apply {
            add("tools", toolsArray)
        }
        return JsonObject().apply { add("result", result) }
    }

    private fun handleToolsCall(params: JsonObject?): JsonObject {
        val name = params?.get("name")?.asString ?: return jsonRpcError(null, -32602, "Missing tool name")
        val arguments = params.getAsJsonObject("arguments") ?: JsonObject()

        val result = runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(30000L) {
                when (name) {
                    "get_live_status" -> {
                        val uid = arguments.get("uid")?.asLong ?: return@withTimeoutOrNull toolError("缺少 uid 参数")
                        val status = biliRepo.fetchRoomStatus(uid)
                        if (status == null) {
                            toolResult("未找到该用户的直播间信息")
                        } else {
                            val statusText = when (status.liveStatus) {
                                1 -> "直播中"
                                2 -> "轮播中"
                                0 -> "未开播"
                                else -> "未知状态"
                            }
                            toolResult("""
                                直播间状态：$statusText
                                房间号：${status.roomId}
                                标题：${status.title ?: "无标题"}
                                封面：${status.coverUrl ?: "无封面"}
                            """.trimIndent())
                        }
                    }
                    "get_wallpapers" -> {
                        val wallpapers = fetchWallpapers()
                        if (wallpapers.isEmpty()) {
                            toolResult("暂无壁纸数据")
                        } else {
                            val sb = StringBuilder("相册壁纸列表：\n")
                            wallpapers.take(20).forEachIndexed { i, w ->
                                sb.append("${i + 1}. ${w.title ?: "未命名"} - ${w.author ?: "未知作者"} - ${w.primaryLink() ?: "无链接"}\n")
                            }
                            if (wallpapers.size > 20) sb.append("... 共 ${wallpapers.size} 张壁纸")
                            toolResult(sb.toString())
                        }
                    }
                    "search_music" -> {
                        val query = arguments.get("query")?.asString ?: return@withTimeoutOrNull toolError("缺少 query 参数")
                        val results = searchMusic(query)
                        if (results.isEmpty()) {
                            toolResult("未找到匹配的音乐")
                        } else {
                            val sb = StringBuilder("搜索结果：\n")
                            results.take(20).forEachIndexed { i, m ->
                                sb.append("${i + 1}. ${m.title} - ${m.artist ?: "未知歌手"}\n")
                            }
                            if (results.size > 20) sb.append("... 共 ${results.size} 首")
                            toolResult(sb.toString())
                        }
                    }
                    "get_favorites" -> {
                        val favorites = getFavorites()
                        if (favorites.isEmpty()) {
                            toolResult("暂无收藏音乐")
                        } else {
                            val sb = StringBuilder("收藏列表：\n")
                            favorites.take(30).forEachIndexed { i, m ->
                                sb.append("${i + 1}. ${m.title} - ${m.artist ?: "未知歌手"}\n")
                            }
                            if (favorites.size > 30) sb.append("... 共 ${favorites.size} 首")
                            toolResult(sb.toString())
                        }
                    }
                    "get_quku" -> {
                        val quku = getQuku()
                        if (quku.isEmpty()) {
                            toolResult("曲库暂无数据")
                        } else {
                            val sb = StringBuilder("曲库列表（前30首）：\n")
                            quku.take(30).forEachIndexed { i, m ->
                                sb.append("${i + 1}. ${m.title} - ${m.artist ?: "未知歌手"}\n")
                            }
                            if (quku.size > 30) sb.append("... 共 ${quku.size} 首")
                            toolResult(sb.toString())
                        }
                    }
                    "get_listening_history" -> {
                        val history = getListeningHistory()
                        if (history.isEmpty()) {
                            toolResult("暂无听歌记录")
                        } else {
                            val sb = StringBuilder("听歌记录（最近30条）：\n")
                            history.take(30).forEachIndexed { i, (title, count) ->
                                sb.append("${i + 1}. $title - 播放 $count 次\n")
                            }
                            if (history.size > 30) sb.append("... 共 ${history.size} 条")
                            toolResult(sb.toString())
                        }
                    }
                    "get_card_exchange_records" -> {
                        val cards = cardRepo.getExchangedCards()
                        if (cards.isEmpty()) {
                            toolResult("暂无名片交换记录")
                        } else {
                            val sb = StringBuilder("名片交换记录：\n")
                            cards.take(30).forEachIndexed { i, card ->
                                sb.append("${i + 1}. ${card.name} - ${card.exchangeCity ?: "未知地点"}\n")
                            }
                            if (cards.size > 30) sb.append("... 共 ${cards.size} 条")
                            toolResult(sb.toString())
                        }
                    }
                    "get_history_debug" -> toolResult(buildHistoryDebugReport())
                    else -> toolError("未知工具：$name")
                }
            } ?: toolError("请求超时")
        }

        return JsonObject().apply { add("result", result) }
    }

    private fun handleResourcesList(): JsonObject {
        val result = JsonObject().apply {
            add("resources", JsonArray())
        }
        return JsonObject().apply { add("result", result) }
    }

    private fun handlePromptsList(): JsonObject {
        val result = JsonObject().apply {
            add("prompts", JsonArray())
        }
        return JsonObject().apply { add("result", result) }
    }

    private fun toolResult(text: String): JsonObject {
        return JsonObject().apply {
            add("content", JsonArray().apply {
                add(JsonObject().apply {
                    addProperty("type", "text")
                    addProperty("text", text)
                })
            })
            addProperty("isError", false)
        }
    }

    private fun toolError(text: String): JsonObject {
        return JsonObject().apply {
            add("content", JsonArray().apply {
                add(JsonObject().apply {
                    addProperty("type", "text")
                    addProperty("text", text)
                })
            })
            addProperty("isError", true)
        }
    }

    private suspend fun fetchWallpapers(): List<CloudWallpaperItem> {
        return try {
            RetrofitClient.apiService.getWallpaperCollection()
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun searchMusic(query: String): List<com.sennagiapp.mgaide.data.model.MusicItem> {
        val vm = musicViewModel ?: return emptyList()
        val allMusic = vm.qukuList.value + vm.favoritesList.value
        if (query.isBlank()) return allMusic
        val q = query.lowercase()
        return allMusic.filter {
            ((it.title ?: "").lowercase().contains(q)) ||
            ((it.artist ?: "").lowercase().contains(q))
        }.distinctBy { (it.title ?: "") + (it.artist ?: "") }
    }

    private fun getFavorites(): List<com.sennagiapp.mgaide.data.model.MusicItem> {
        return musicViewModel?.favoritesList?.value ?: emptyList()
    }

    private fun getQuku(): List<com.sennagiapp.mgaide.data.model.MusicItem> {
        return musicViewModel?.qukuList?.value ?: emptyList()
    }

    /**
     * 听歌数据诊断：把三个历史文件的现状原样摊开 —— 时长账本（listening_history.json）、
     * 次数账本（play_count_history.json）、播放明细（playback_history.json）。
     * 用途：排查"某天有时长/次数、明细却为空"这类账实不符
     *（2026-10-28 用户反馈，账本/明细的增删路径有 5、6 处，光看代码对不上账）。
     */
    private fun buildHistoryDebugReport(): String {
        val dir: File = context.filesDir
        fun readText(name: String): String? = try {
            val f = File(dir, name)
            if (!f.exists()) null else FileReader(f).use { it.readText() }
        } catch (e: Exception) {
            null
        }

        val sb = StringBuilder()
        val dayFmt = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        fun fmtFile(name: String): String {
            val f = File(dir, name)
            val bak = File(dir, "$name.bak")
            return if (!f.exists()) "缺失" else
                "${f.length()}B, mtime=${dayFmt.format(java.time.Instant.ofEpochMilli(f.lastModified()).atZone(java.time.ZoneId.systemDefault()))}" +
                (if (bak.exists()) ", bak mtime=${dayFmt.format(java.time.Instant.ofEpochMilli(bak.lastModified()).atZone(java.time.ZoneId.systemDefault()))}" else "")
        }

        // 账本（按天倒序，最多 14 天）
        fun dumpMap(json: String?, title: String) {
            sb.append("== $title ==\n")
            sb.append("文件: ${fmtFile(if (title.contains("时长")) "listening_history.json" else "play_count_history.json")}\n")
            val map: Map<String, Long> = try {
                val t = object : com.google.gson.reflect.TypeToken<Map<String, Long>>() {}.type
                gson.fromJson(json, t) ?: emptyMap()
            } catch (e: Exception) {
                sb.append("解析失败: ${e.message}\n")
                emptyMap()
            }
            if (map.isEmpty()) sb.append("（空）\n")
            map.entries.sortedByDescending { it.key }.take(14).forEach { (k, v) ->
                sb.append("$k = $v\n")
            }
        }
        val listeningJson = readText("listening_history.json")
        val countsJson = readText("play_count_history.json")
        dumpMap(listeningJson, "时长账本 listening_history.json (ms)")
        dumpMap(countsJson, "次数账本 play_count_history.json (次)")

        // 明细
        sb.append("== 播放明细 playback_history.json ==\n")
        sb.append("文件: ${fmtFile("playback_history.json")}\n")
        val records: List<com.sennagiapp.mgaide.viewmodel.MvPlaybackRecord> = try {
            val t = object : com.google.gson.reflect.TypeToken<List<com.sennagiapp.mgaide.viewmodel.MvPlaybackRecord>>() {}.type
            gson.fromJson(readText("playback_history.json"), t) ?: emptyList()
        } catch (e: Exception) {
            sb.append("解析失败: ${e.message}\n")
            emptyList()
        }
        sb.append("共 ${records.size} 条\n")
        val zone = java.time.ZoneId.systemDefault()
        val today = java.time.LocalDate.now(zone)
        val yesterday = today.minusDays(1)
        fun dumpDay(date: java.time.LocalDate, tag: String) {
            val day = records.filter {
                java.time.Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() == date
            }
            sb.append("$tag($date) ${day.size} 条\n")
            day.take(10).forEach { r ->
                val t = dayFmt.format(java.time.Instant.ofEpochMilli(r.timestamp).atZone(zone))
                val item = r.item
                sb.append("  $t | ${item.title} | ${item.artist} | tag=${item.tag} | url=${!item.url.isNullOrBlank()} idx=${item.index}\n")
            }
        }
        dumpDay(today, "今天")
        dumpDay(yesterday, "昨天")
        sb.append("最近 5 条（任意日期）:\n")
        records.take(5).forEach { r ->
            val t = dayFmt.format(java.time.Instant.ofEpochMilli(r.timestamp).atZone(zone))
            sb.append("  $t | ${r.item.title} | tag=${r.item.tag} | url=${!r.item.url.isNullOrBlank()}\n")
        }
        return sb.toString()
    }

    private fun getListeningHistory(): List<Pair<String, Long>> {
        return try {
            val file = File(context.filesDir, "listening_history.json")
            if (!file.exists()) return emptyList()
            val json = FileReader(file).use { it.readText() }
            val type = object : com.google.gson.reflect.TypeToken<Map<String, Long>>() {}.type
            val map = gson.fromJson<Map<String, Long>>(json, type) ?: emptyMap()
            map.toList().sortedByDescending { it.second }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun jsonRpcError(id: com.google.gson.JsonElement?, code: Int, message: String): JsonObject {
        return JsonObject().apply {
            addProperty("jsonrpc", "2.0")
            add("id", id ?: JsonPrimitive(null as String?))
            add("error", JsonObject().apply {
                addProperty("code", code)
                addProperty("message", message)
            })
        }
    }

    private fun corsResponse(status: Response.Status, obj: Any): Response {
        val text = when (obj) {
            is String -> obj
            else -> gson.toJson(obj)
        }
        val response = newFixedLengthResponse(status, "application/json", text)
        response.addHeader("Access-Control-Allow-Origin", "*")
        response.addHeader("Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS")
        response.addHeader("Access-Control-Allow-Headers", "Content-Type, Authorization, Mcp-Session-Id")
        response.addHeader("Access-Control-Expose-Headers", "Mcp-Session-Id")
        return response
    }

    private fun corsOptionsResponse(): Response {
        val response = newFixedLengthResponse(Response.Status.OK, "text/plain", "")
        response.addHeader("Access-Control-Allow-Origin", "*")
        response.addHeader("Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS")
        response.addHeader("Access-Control-Allow-Headers", "Content-Type, Authorization, Mcp-Session-Id")
        response.addHeader("Access-Control-Expose-Headers", "Mcp-Session-Id")
        response.addHeader("Access-Control-Max-Age", "86400")
        return response
    }

    private fun readBody(session: IHTTPSession): String {
        val map = HashMap<String, String>()
        session.parseBody(map)
        return map["postData"] ?: ""
    }
}
