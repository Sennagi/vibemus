package com.sennagiapp.mgaide.data.webdav

import android.content.Context
import com.sennagiapp.mgaide.utils.DeviceInfoUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit
import com.sennagiapp.mgaide.data.network.AppHttp

/**
 * WebDAV 客户端 - 用于上传反馈数据
 * 服务器: https://akidepot.com/dav
 */
class WebDavClient {

    companion object {
        const val BASE_URL = "https://akidepot.com/dav"
        private const val USERNAME = "2385646346@qq.com"
        private const val PASSWORD = "DfBindWurzpBhjqgkivbuDfChIJQ8Tao"
        const val FEEDBACK_PATH = "/feedback"

        /**
         * 获取WebDAV认证头（供外部使用，如图片加载）
         */
        fun getAuthHeader(): String {
            val credentials = "$USERNAME:$PASSWORD"
            return "Basic " + android.util.Base64.encodeToString(
                credentials.toByteArray(),
                android.util.Base64.NO_WRAP
            )
        }
    }

    private val client: OkHttpClient = AppHttp.newBuilder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    // 专门用于上传文件（图片/视频）的客户端，超时更长
    // 图片上传比文字上传耗时得多，需要更充裕的超时时间避免 SocketTimeoutException
    private val fileUploadClient: OkHttpClient = AppHttp.newBuilder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(300, TimeUnit.SECONDS)
        .writeTimeout(300, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private fun createAuthHeader(): String {
        val credentials = "$USERNAME:$PASSWORD"
        return "Basic " + android.util.Base64.encodeToString(
            credentials.toByteArray(),
            android.util.Base64.NO_WRAP
        )
    }

    /**
     * 创建文件夹
     * @param path 文件夹路径（相对于BASE_URL）
     */
    suspend fun createDirectory(path: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val emptyBody = ByteArray(0).toRequestBody(null)
            val request = Request.Builder()
                .url("$BASE_URL$path")
                .header("Authorization", createAuthHeader())
                .method("MKCOL", emptyBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful || response.code == 405 || response.code == 409) {
                    Result.success(Unit)
                } else {
                    Result.failure(IOException("创建文件夹失败: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(IOException("创建文件夹异常: ${e.message}"))
        }
    }

    /**
     * 上传文件
     * @param localFile 本地文件
     * @param remotePath 远程路径（相对于BASE_URL）
     */
    suspend fun uploadFile(localFile: File, remotePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        val fullUrl = "$BASE_URL$remotePath"
        val fileSizeKB = localFile.length() / 1024
        android.util.Log.d("WebDavClient",
            "uploadFile 开始: file=${localFile.name}, size=${fileSizeKB}KB, url=$fullUrl")
        val startTime = System.currentTimeMillis()
        try {
            val mediaType = when (localFile.extension.lowercase()) {
                "jpg", "jpeg" -> "image/jpeg"
                "png" -> "image/png"
                "gif" -> "image/gif"
                "mp4" -> "video/mp4"
                "mov" -> "video/quicktime"
                "txt" -> "text/plain"
                "json" -> "application/json"
                else -> "application/octet-stream"
            }.toMediaTypeOrNull()

            val requestBody = localFile.asRequestBody(mediaType)

            val request = Request.Builder()
                .url(fullUrl)
                .header("Authorization", createAuthHeader())
                .put(requestBody)
                .build()

            // 使用专门的 fileUploadClient，超时更长（300s），避免大文件上传超时
            fileUploadClient.newCall(request).execute().use { response ->
                val elapsed = (System.currentTimeMillis() - startTime) / 1000
                if (response.isSuccessful) {
                    android.util.Log.d("WebDavClient",
                        "uploadFile 成功: ${localFile.name}, ${fileSizeKB}KB, 耗时=${elapsed}s")
                    Result.success(Unit)
                } else {
                    val errorBody = response.body?.string()?.take(200) ?: ""
                    android.util.Log.w("WebDavClient",
                        "uploadFile 失败: HTTP ${response.code} ${response.message}, url=$fullUrl, 耗时=${elapsed}s, body=$errorBody")
                    Result.failure(IOException("上传文件失败: HTTP ${response.code} ${response.message}"))
                }
            }
        } catch (_: java.net.UnknownHostException) {
            Result.failure(IOException("无法连接到服务器，请检查网络"))
        } catch (e: java.net.SocketTimeoutException) {
            val elapsed = (System.currentTimeMillis() - startTime) / 1000
            android.util.Log.w("WebDavClient",
                "uploadFile 超时: ${localFile.name}, ${fileSizeKB}KB, 耗时=${elapsed}s, type=${e.message}")
            Result.failure(IOException("连接超时（${elapsed}s），文件大小=${fileSizeKB}KB，请检查网络或缩小图片"))
        } catch (e: javax.net.ssl.SSLException) {
            Result.failure(IOException("SSL证书错误: ${e.message}"))
        } catch (e: Exception) {
            Result.failure(IOException("上传文件异常: ${e.javaClass.simpleName} - ${e.message}"))
        }
    }

    /**
     * 上传文本内容
     * @param content 文本内容
     * @param remotePath 远程路径
     */
    suspend fun uploadText(content: String, remotePath: String): Result<Unit> = withContext(Dispatchers.IO) {
        val fullUrl = "$BASE_URL$remotePath"
        try {
            val requestBody = content.toRequestBody("text/plain; charset=utf-8".toMediaTypeOrNull())

            val request = Request.Builder()
                .url(fullUrl)
                .header("Authorization", createAuthHeader())
                .put(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    Result.success(Unit)
                } else {
                    Result.failure(IOException("上传文本失败: HTTP ${response.code}"))
                }
            }
        } catch (_: java.net.UnknownHostException) {
            Result.failure(IOException("无法连接到服务器，请检查网络"))
        } catch (_: java.net.SocketTimeoutException) {
            Result.failure(IOException("连接超时，请稍后重试"))
        } catch (e: javax.net.ssl.SSLException) {
            Result.failure(IOException("SSL证书错误: ${e.message}"))
        } catch (e: Exception) {
            Result.failure(IOException("上传文本异常: ${e.javaClass.simpleName} - ${e.message}"))
        }
    }

    /**
     * 创建反馈文件夹并上传所有内容
     * @param description 问题描述
     * @param type 问题类型
     * @param contact 联系方式
     * @param mediaFiles 媒体文件列表（图片/视频）
     * @param userUid 用户UID（用于标识反馈归属）
     * @return 上传结果
     */
    suspend fun submitFeedback(
        context: Context,
        description: String,
        type: String?,
        contact: String,
        mediaFiles: List<File>,
        userUid: String? = null,
        username: String? = null,
        avatarUrl: String? = null
    ): Result<String> {
        return try {
            createDirectory(FEEDBACK_PATH)

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val randomSuffix = (1000..9999).random()
            val uidSuffix = if (!userUid.isNullOrBlank()) "_${userUid}" else ""
            val folderName = "feedback_${timestamp}_${randomSuffix}${uidSuffix}"
            val folderPath = "$FEEDBACK_PATH/$folderName"
            createDirectory(folderPath)

            val infoBuilder = StringBuilder()
            val appVersion = DeviceInfoUtils.getAppVersionName(context)
            val buildDate = DeviceInfoUtils.getAppBuildDate(context)
            val deviceModel = DeviceInfoUtils.getDeviceName(context)
            val osVersion = DeviceInfoUtils.getOsVersion()

            val fallbackTitle = description.take(50) + if (description.length > 50) "..." else ""
            infoBuilder.appendLine("标题：${fallbackTitle}")
            infoBuilder.appendLine("反馈时间：${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())}")
            infoBuilder.appendLine("程序版本：${appVersion}")
            infoBuilder.appendLine("发布日期：${buildDate}")
            infoBuilder.appendLine("手机型号：${deviceModel}")
            infoBuilder.appendLine("手机系统：${osVersion}")
            infoBuilder.appendLine("状态：待解决")
            infoBuilder.appendLine("日期：${SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())}")
            infoBuilder.appendLine()
            infoBuilder.appendLine("描述：")
            infoBuilder.appendLine(description)
            infoBuilder.appendLine()
            infoBuilder.appendLine("媒体文件数量：${mediaFiles.size}")

            uploadText(infoBuilder.toString(), "$folderPath/info.txt").getOrThrow()

            mediaFiles.forEachIndexed { index, file ->
                val extension = file.extension.ifEmpty { "bin" }
                val fileName = "media_${index + 1}.$extension"
                uploadFile(file, "$folderPath/$fileName").getOrThrow()
            }

            addBugToList(
                title = description.take(50) + if (description.length > 50) "..." else "",
                uid = userUid ?: "",
                username = username ?: "",
                avatarUrl = avatarUrl ?: "",
                description = description,
                contact = contact,
                category = type ?: "未分类",
                folderName = folderName,
                appVersion = appVersion,
                buildDate = buildDate,
                deviceModel = deviceModel,
                osVersion = osVersion
            )

            Result.success(folderName)
        } catch (e: Exception) {
            Result.failure(IOException("上传失败: ${e.message}"))
        }
    }

    /**
     * 获取反馈列表
     * @return 反馈文件夹名称列表（按时间倒序）
     */
    suspend fun listFeedbacks(): Result<List<FeedbackInfo>> {
        return try {
            val request = Request.Builder()
                .url("$BASE_URL$FEEDBACK_PATH")
                .header("Authorization", createAuthHeader())
                .method("PROPFIND", null)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: ""
                    val feedbacks = parsePropFindResponse(body)
                    Result.success(feedbacks.sortedByDescending { it.folderName })
                } else {
                    Result.failure(IOException("获取反馈列表失败: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 获取反馈详情
     * @param folderName 反馈文件夹名称
     * @return 反馈详细信息
     */
    suspend fun getFeedbackDetail(folderName: String): Result<FeedbackDetail> {
        return try {
            val folderPath = "$FEEDBACK_PATH/$folderName"

            // 1. 获取文件夹内文件列表
            val request = Request.Builder()
                .url("$BASE_URL$folderPath")
                .header("Authorization", createAuthHeader())
                .method("PROPFIND", null)
                .build()

            val files = client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: ""
                    parsePropFindResponse(body).map { it.folderName }
                } else {
                    emptyList()
                }
            }

            // 2. 读取 info.txt（带时间戳参数，避免读到缓存旧内容）
            val infoContent = files.find { it == "info.txt" }?.let {
                downloadText("$folderPath/info.txt", noCache = true).getOrNull()
            } ?: ""

            // 3. 获取媒体文件列表
            val mediaFiles = files.filter { it.startsWith("media_") }

            // 从 folderName 解析 UID：feedback_YYYYMMDD_HHMMSS_随机_UID
            val userId = folderName.substringAfterLast("_", "")

            Result.success(
                FeedbackDetail(
                    folderName = folderName,
                    infoContent = infoContent,
                    mediaFiles = mediaFiles,
                    mediaFileUrls = mediaFiles.map { "$BASE_URL$folderPath/$it" },
                    userId = userId
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 更新反馈状态（修改 info.txt 和对应用户 buglist_{uid}.json 中的状态）
     * @param folderName 反馈文件夹名称
     * @param status 新状态：待解决 / 已立项 / 已优化
     * @param uid 反馈所属用户 UID
     * @return 上传结果
     */
    suspend fun updateFeedbackStatus(folderName: String, status: String, uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (folderName.isBlank()) {
                return@withContext Result.failure(IOException("folderName 为空，无法更新状态"))
            }

            val folderPath = "$FEEDBACK_PATH/$folderName"
            val remotePath = "$folderPath/info.txt"

            // 1. 读取现有 info.txt（带时间戳参数，避免读到缓存旧内容）
            val infoContent = downloadText(remotePath, noCache = true).getOrThrow()
            android.util.Log.d("WebDavClient",
                "updateFeedbackStatus 读取 info.txt: folder=$folderName, length=${infoContent.length}, lines=${infoContent.lines().size}")

            if (infoContent.isBlank()) {
                return@withContext Result.failure(IOException("info.txt 内容为空，无法更新状态"))
            }

            // 2. 替换状态行
            val newInfo = if (infoContent.contains("状态：")) {
                infoContent.replace(Regex("状态：.*"), "状态：$status")
            } else {
                // 兼容旧数据：在开头插入状态行
                "状态：$status\n$infoContent"
            }
            android.util.Log.d("WebDavClient",
                "updateFeedbackStatus 新 info.txt: length=${newInfo.length}, lines=${newInfo.lines().size}")

            // 3. 上传更新后的 info.txt
            uploadText(newInfo, remotePath).getOrThrow()

            // 4. 同步更新对应用户 buglist 中的 status 字段
            if (uid.isNotBlank()) {
                updateBugListStatus(uid, folderName, status).onFailure {
                    android.util.Log.w("WebDavClient", "updateFeedbackStatus 更新 buglist 失败: ${it.message}")
                }
            }

            // 5. 验证并处理 WebDAV 写后读延迟：重试读取确认
            repeat(5) { attempt ->
                kotlinx.coroutines.delay(500L * (attempt + 1))
                val verify = downloadText(remotePath, noCache = true).getOrNull()
                if (verify != null && verify.contains("状态：$status")) {
                    android.util.Log.d("WebDavClient", "updateFeedbackStatus 验证成功: $folderName -> $status")
                    return@withContext Result.success(Unit)
                }
                android.util.Log.w("WebDavClient", "updateFeedbackStatus 验证失败，重试 ${attempt + 1}/5")
            }

            Result.failure(IOException("状态已上传但云端未生效，请稍后重试"))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 更新指定用户 buglist 中指定反馈的状态字段
     */
    private suspend fun updateBugListStatus(uid: String, folderName: String, status: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val existingJson = getBugList(uid).getOrDefault("{ \"bugs\": [] }")
            val rootObject = JSONObject(existingJson)
            val bugsArray = rootObject.optJSONArray("bugs") ?: JSONArray()

            var found = false
            for (i in 0 until bugsArray.length()) {
                val bug = bugsArray.getJSONObject(i)
                if (bug.optString("folderName") == folderName) {
                    bug.put("status", status)
                    found = true
                    break
                }
            }

            if (!found) {
                return@withContext Result.failure(IOException("buglist_${uid}.json 中未找到 folderName=$folderName 的反馈"))
            }

            rootObject.put("bugs", bugsArray)
            updateBugList(uid, rootObject.toString(2))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 下载文本文件
     * @param remotePath 远程路径
     * @param noCache 是否禁用缓存（通过 URL 时间戳参数，避免 WebDAV 写后读延迟）
     * @return 文件内容
     */
    suspend fun downloadText(remotePath: String, noCache: Boolean = false): Result<String> {
        return try {
            val url = if (noCache) {
                "$BASE_URL$remotePath?t=${System.currentTimeMillis()}"
            } else {
                "$BASE_URL$remotePath"
            }
            val request = Request.Builder()
                .url(url)
                .header("Authorization", createAuthHeader())
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val content = response.body?.string() ?: ""
                    Result.success(content)
                } else {
                    Result.failure(IOException("下载文件失败: ${response.code}, path=$remotePath"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 获取指定反馈的回复列表
     * @param folderPath 反馈文件夹路径，如 /feedback/feedback_xxx
     */
    suspend fun fetchReplies(folderPath: String): Result<List<FeedbackReply>> = withContext(Dispatchers.IO) {
        val remotePath = "$folderPath/replies.json"
        try {
            val result = downloadText(remotePath)
            if (result.isSuccess) {
                val json = result.getOrThrow()
                val array = org.json.JSONArray(json)
                val replies = mutableListOf<FeedbackReply>()
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    replies.add(
                        FeedbackReply(
                            role = obj.optString("role", "user"),
                            content = obj.optString("content", ""),
                            timestamp = obj.optLong("timestamp", 0L)
                        )
                    )
                }
                Result.success(replies)
            } else {
                val error = result.exceptionOrNull()
                // 404 表示还没有回复，返回空列表
                if (error is IOException && error.message?.contains("404") == true) {
                    Result.success(emptyList())
                } else {
                    Result.failure(error ?: IOException("获取回复失败"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 追加一条回复到指定反馈
     * @param folderPath 反馈文件夹路径
     * @param content 回复内容
     * @param role 回复角色："user" 或 "developer"（管理员回复用 developer）
     */
    suspend fun uploadReply(
        folderPath: String,
        content: String,
        role: String = "user"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // 先读取现有回复
            val existing = fetchReplies(folderPath).getOrDefault(emptyList())
            val newReplies = existing + FeedbackReply(role = role, content = content)

            // 构造 JSON
            val array = org.json.JSONArray()
            newReplies.forEach { reply ->
                val obj = org.json.JSONObject()
                obj.put("role", reply.role)
                obj.put("content", reply.content)
                obj.put("timestamp", reply.timestamp)
                array.put(obj)
            }

            uploadText(array.toString(), "$folderPath/replies.json")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 解析 PROPFIND 响应
     */
    private fun parsePropFindResponse(xml: String): List<FeedbackInfo> {
        val feedbacks = mutableListOf<FeedbackInfo>()
        val regex = "<d:href>([^<]+)</d:href>".toRegex()
        val matches = regex.findAll(xml)

        matches.forEach { match ->
            val href = match.groupValues[1]
            val name = href.substringAfterLast("/").removeSuffix("/")
            if (name.isNotBlank() && name != "feedback" && !name.contains(".")) {
                // 解析时间戳
                val timestamp = try {
                    val datePart = name.substringAfter("feedback_").substringBefore("_")
                    val timePart = name.substringAfter(datePart + "_").substringBefore("_")
                    SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).parse("${datePart}_$timePart")
                } catch (e: Exception) {
                    null
                }

                feedbacks.add(
                    FeedbackInfo(
                        folderName = name,
                        displayTime = timestamp?.let {
                            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(it)
                        } ?: name
                    )
                )
            }
        }

        return feedbacks
    }

    /**
     * 用户 buglist 文件路径（按 UID 分片，避免多用户并发覆盖）
     */
    private fun bugListPath(uid: String) = "$FEEDBACK_PATH/buglist_${uid}.json"

    /**
     * 旧版统一 buglist.json 路径（仅用于数据迁移）
     */
    private fun legacyBugListPath() = "$FEEDBACK_PATH/buglist.json"

    /**
     * 从旧版统一 buglist.json 中提取属于指定 UID 的条目
     */
    private fun extractUserBugsFromLegacy(uid: String, legacyJson: String): String {
        return try {
            val legacyRoot = JSONObject(legacyJson)
            val legacyArray = legacyRoot.optJSONArray("bugs") ?: JSONArray()
            val userArray = JSONArray()
            for (i in 0 until legacyArray.length()) {
                val bug = legacyArray.getJSONObject(i)
                if (bug.optString("uid", "") == uid) {
                    userArray.put(bug)
                }
            }
            JSONObject().put("bugs", userArray).toString(2)
        } catch (_: Exception) {
            "{ \"bugs\": [] }"
        }
    }

    /**
     * 获取指定用户的 buglist_{uid}.json 内容
     * 首次使用时会尝试从旧版 buglist.json 迁移该用户的数据
     * @param uid 用户 UID
     * @return JSON 字符串
     */
    suspend fun getBugList(uid: String): Result<String> = withContext(Dispatchers.IO) {
        val result = downloadText(bugListPath(uid), noCache = true)
        if (result.isSuccess) {
            val content = result.getOrThrow()
            val safeContent = if (content.isBlank()) "{ \"bugs\": [] }" else content
            Result.success(safeContent)
        } else {
            val exception = result.exceptionOrNull()
            if (exception is IOException && exception.message?.contains("404") == true) {
                // 404 说明该用户还没有分片文件，尝试从旧版统一文件迁移
                try {
                    val legacyResult = downloadText(legacyBugListPath(), noCache = true)
                    if (legacyResult.isSuccess) {
                        val legacyJson = legacyResult.getOrThrow()
                        val migratedJson = extractUserBugsFromLegacy(uid, legacyJson)
                        updateBugList(uid, migratedJson)
                        android.util.Log.d("WebDavClient",
                            "已从旧版 buglist.json 迁移数据到 ${bugListPath(uid)}")
                        Result.success(migratedJson)
                    } else {
                        Result.success("{ \"bugs\": [] }")
                    }
                } catch (_: Exception) {
                    Result.success("{ \"bugs\": [] }")
                }
            } else {
                Result.failure(IOException("获取 ${bugListPath(uid)} 失败: ${exception?.message}"))
            }
        }
    }

    /**
     * 获取所有用户的 buglist 内容（管理员用）
     * @return List<Pair<uid, jsonString>>
     */
    suspend fun getAllBugLists(): Result<List<Pair<String, String>>> = withContext(Dispatchers.IO) {
        try {
            val listRequest = Request.Builder()
                .url("$BASE_URL$FEEDBACK_PATH")
                .header("Authorization", createAuthHeader())
                .header("Depth", "1")
                .method("PROPFIND", null)
                .build()

            val fileNames = client.newCall(listRequest).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: ""
                    android.util.Log.d("WebDavClient",
                        "getAllBugLists PROPFIND response code=${response.code} bodyLength=${body.length}")
                    val parsed = parsePropFindFiles(body, FEEDBACK_PATH)
                    android.util.Log.d("WebDavClient",
                        "getAllBugLists parsed fileNames=$parsed")
                    parsed
                } else {
                    android.util.Log.d("WebDavClient",
                        "getAllBugLists PROPFIND failed code=${response.code}")
                    emptyList()
                }
            }

            // 优先使用新版分片文件；如果有分片文件，则忽略旧版统一文件避免重复
            val shardFiles = fileNames.filter { it.startsWith("buglist_") && it.endsWith(".json") }
            val bugListFiles = if (shardFiles.isNotEmpty()) {
                shardFiles
            } else {
                fileNames.filter { it == "buglist.json" }
            }

            if (bugListFiles.isEmpty()) {
                return@withContext Result.success(emptyList())
            }

            val semaphore = Semaphore(5)
            val deferredList = bugListFiles.map { fileName ->
                async {
                    val uid = when (fileName) {
                        "buglist.json" -> "legacy"
                        else -> fileName.removePrefix("buglist_").removeSuffix(".json")
                    }
                    val json = semaphore.withPermit {
                        downloadText("$FEEDBACK_PATH/$fileName", noCache = true).getOrNull()
                    }
                    if (json != null) Pair(uid, json) else null
                }
            }
            Result.success(deferredList.awaitAll().filterNotNull())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 获取 Bug 列表（解析后的对象）
     * @param uid 当前用户 UID
     * @param isAdmin 是否为管理员
     * @return BugItem 列表
     */
    suspend fun getBugItems(uid: String, isAdmin: Boolean): Result<List<BugItem>> = withContext(Dispatchers.IO) {
        try {
            if (isAdmin) {
                getAllBugLists().map { pairs ->
                    val allBugs = JSONArray()
                    pairs.forEach { (_, json) ->
                        val root = JSONObject(json)
                        val arr = root.optJSONArray("bugs") ?: JSONArray()
                        for (i in 0 until arr.length()) {
                            allBugs.put(arr.getJSONObject(i))
                        }
                    }
                    parseBugListFromJson(JSONObject().put("bugs", allBugs).toString(2))
                        .sortedByDescending { it.timestamp }
                }
            } else {
                getBugList(uid).map { parseBugListFromJson(it) }
            }
        } catch (e: Exception) {
            Result.failure(IOException("获取 Bug 列表异常: ${e.message}"))
        }
    }

    /**
     * 解析 buglist.json（公开方法，供外部缓存使用）
     */
    fun parseBugListFromJson(jsonString: String): List<BugItem> {
        val bugs = mutableListOf<BugItem>()
        try {
            val rootObject = JSONObject(jsonString)
            val bugsArray = rootObject.optJSONArray("bugs") ?: return bugs

            for (i in 0 until bugsArray.length()) {
                val bugObj = bugsArray.getJSONObject(i)
                val tagsArray = bugObj.optJSONArray("tags") ?: JSONArray()
                val tags = mutableListOf<String>()
                for (j in 0 until tagsArray.length()) {
                    tags.add(tagsArray.getString(j))
                }
                val imagesArray = bugObj.optJSONArray("images") ?: JSONArray()
                val images = mutableListOf<String>()
                for (j in 0 until imagesArray.length()) {
                    images.add(imagesArray.getString(j))
                }

                bugs.add(
                    BugItem(
                        id = bugObj.optInt("id", 0),
                        title = bugObj.optString("title", ""),
                        uid = bugObj.optString("uid", ""),
                        username = bugObj.optString("username", ""),
                        avatarUrl = bugObj.optString("avatarUrl", ""),
                        date = bugObj.optString("date", ""),
                        timestamp = bugObj.optLong("timestamp", 0L),
                        status = bugObj.optString("status", "待处理"),
                        description = bugObj.optString("description", ""),
                        contact = bugObj.optString("contact", ""),
                        tags = tags,
                        category = bugObj.optString("category", ""),
                        folderName = bugObj.optString("folderName", ""),
                        images = images,
                        isUploading = bugObj.optBoolean("isUploading", false),
                        appVersion = bugObj.optString("appVersion", ""),
                        buildDate = bugObj.optString("buildDate", ""),
                        deviceModel = bugObj.optString("deviceModel", ""),
                        osVersion = bugObj.optString("osVersion", "")
                    )
                )
            }
        } catch (_: Exception) {
        }
        return bugs
    }

    /**
     * 清理 buglist 中文件夹已不存在的幽灵条目
     * @param uid 指定用户 UID，null 表示清理所有用户（管理员）
     * @return 清理结果（移除的条目数量）
     */
    suspend fun cleanupBugList(uid: String? = null): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val listsToClean = if (uid != null) {
                listOf(uid to getBugList(uid).getOrDefault("{ \"bugs\": [] }"))
            } else {
                getAllBugLists().getOrDefault(emptyList())
                    .filter { it.first != "legacy" }
            }

            if (listsToClean.isEmpty()) {
                return@withContext Result.success(0)
            }

            var totalRemoved = 0
            val semaphore = Semaphore(5)

            listsToClean.forEach { (currentUid, json) ->
                val rootObject = JSONObject(json)
                val bugsArray = rootObject.optJSONArray("bugs") ?: JSONArray()
                if (bugsArray.length() == 0) return@forEach

                val validBugs = JSONArray()
                var removedCount = 0

                coroutineScope {
                    val results = (0 until bugsArray.length()).map { index ->
                        async<Pair<JSONObject?, Int>> {
                            val bug = bugsArray.getJSONObject(index)
                            val folderName = bug.optString("folderName", "")
                            if (folderName.isBlank()) {
                                return@async Pair(null, index)
                            }
                            val exists = semaphore.withPermit {
                                folderExists("$FEEDBACK_PATH/$folderName")
                            }
                            if (exists) Pair(bug, index) else Pair(null, index)
                        }
                    }
                    results.awaitAll().forEach { pair ->
                        val bug = pair.first
                        if (bug != null) {
                            validBugs.put(bug)
                        } else {
                            removedCount++
                        }
                    }
                }

                if (removedCount > 0) {
                    android.util.Log.d("WebDavClient",
                        "cleanupBugList 清理 [$currentUid]: 移除 $removedCount 个，剩余 ${validBugs.length()} 个")
                    rootObject.put("bugs", validBugs)
                    updateBugList(currentUid, rootObject.toString(2))
                    totalRemoved += removedCount
                }
            }

            Result.success(totalRemoved)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 检查 WebDAV 文件夹是否存在
     */
    private suspend fun folderExists(folderPath: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("$BASE_URL$folderPath/")
                .header("Authorization", createAuthHeader())
                .method("PROPFIND", null)
                .build()
            client.newCall(request).execute().use { response ->
                response.isSuccessful || response.code == 207
            }
        } catch (_: Exception) {
            false
        }
    }

    /**
     * 更新指定用户的 buglist_{uid}.json 内容
     * @param uid 用户 UID
     * @param jsonContent JSON 字符串
     * @return 更新结果
     */
    suspend fun updateBugList(uid: String, jsonContent: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val mediaType = "application/json".toMediaTypeOrNull()
            val requestBody = jsonContent.toRequestBody(mediaType)

            val request = Request.Builder()
                .url("$BASE_URL${bugListPath(uid)}")
                .header("Authorization", createAuthHeader())
                .put(requestBody)
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful || response.code == 201) {
                    Result.success(Unit)
                } else {
                    Result.failure(IOException("更新 ${bugListPath(uid)} 失败: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(IOException("更新 ${bugListPath(uid)} 异常: ${e.message}"))
        }
    }

    /**
     * 添加 Bug 到对应用户的 buglist_{uid}.json
     */
    private suspend fun addBugToList(
        title: String,
        uid: String,
        username: String,
        avatarUrl: String,
        description: String,
        contact: String,
        category: String,
        folderName: String,
        appVersion: String = "",
        buildDate: String = "",
        deviceModel: String = "",
        osVersion: String = ""
    ) {
        try {
            val existingJson = getBugList(uid).getOrDefault("{ \"bugs\": [] }")
            val rootObject = JSONObject(existingJson)
            val bugsArray = rootObject.optJSONArray("bugs") ?: JSONArray()

            var maxId = 0
            for (i in 0 until bugsArray.length()) {
                val bug = bugsArray.getJSONObject(i)
                val id = bug.optInt("id", 0)
                if (id > maxId) maxId = id
            }
            val newId = maxId + 1

            val newBug = JSONObject().apply {
                put("id", newId)
                put("title", title)
                put("uid", uid)
                if (username.isNotBlank()) put("username", username)
                if (avatarUrl.isNotBlank()) put("avatarUrl", avatarUrl)
                put("date", SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
                put("timestamp", System.currentTimeMillis())
                put("status", "待解决")
                put("description", description)
                put("contact", contact)
                put("tags", JSONArray())
                put("category", category)
                put("folderName", folderName)
                put("appVersion", appVersion)
                put("buildDate", buildDate)
                put("deviceModel", deviceModel)
                put("osVersion", osVersion)
            }

            val newBugsArray = JSONArray()
            newBugsArray.put(newBug)
            for (i in 0 until bugsArray.length()) {
                newBugsArray.put(bugsArray.getJSONObject(i))
            }

            rootObject.put("bugs", newBugsArray)
            val formattedJson = rootObject.toString(2)
            updateBugList(uid, formattedJson)
        } catch (_: Exception) {
            // 不影响主流程
        }
    }

    /**
     * 从所有用户的 buglist 中删除指定 Bug
     * @param bugId 要删除的 Bug ID
     * @return 删除结果
     */
    suspend fun deleteBugFromList(bugId: Int): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val allLists = getAllBugLists().getOrDefault(emptyList())
                .filter { it.first != "legacy" }
            if (allLists.isEmpty()) {
                return@withContext Result.failure(IOException("Bug not found: $bugId"))
            }

            var foundUid: String? = null
            for ((uid, json) in allLists) {
                val rootObject = JSONObject(json)
                val bugsArray = rootObject.optJSONArray("bugs") ?: JSONArray()

                var found = false
                val newBugsArray = JSONArray()
                for (i in 0 until bugsArray.length()) {
                    val bug = bugsArray.getJSONObject(i)
                    if (bug.optInt("id", -1) != bugId) {
                        newBugsArray.put(bug)
                    } else {
                        found = true
                    }
                }

                if (found) {
                    rootObject.put("bugs", newBugsArray)
                    val updateResult = updateBugList(uid, rootObject.toString(2))
                    if (updateResult.isFailure) {
                        return@withContext Result.failure(
                            IOException("更新 ${bugListPath(uid)} 失败: ${updateResult.exceptionOrNull()?.message}")
                        )
                    }
                    foundUid = uid
                    break
                }
            }

            if (foundUid == null) {
                return@withContext Result.failure(IOException("Bug not found: $bugId"))
            }

            // 写后读验证：轮询确认 bug 已从所有清单中移除
            repeat(8) { attempt ->
                kotlinx.coroutines.delay(1000L)
                val verifyLists = getAllBugLists().getOrDefault(emptyList())
                    .filter { it.first != "legacy" }
                var stillExists = false
                for ((_, json) in verifyLists) {
                    val verifyRoot = JSONObject(json)
                    val verifyArray = verifyRoot.optJSONArray("bugs") ?: JSONArray()
                    for (i in 0 until verifyArray.length()) {
                        if (verifyArray.getJSONObject(i).optInt("id", -1) == bugId) {
                            stillExists = true
                            break
                        }
                    }
                    if (stillExists) break
                }
                if (!stillExists) {
                    return@withContext Result.success(Unit)
                }
                android.util.Log.w("WebDavClient",
                    "deleteBugFromList 验证失败 (${attempt + 1}/8): bug $bugId 仍存在于服务器")
            }

            Result.failure(IOException("删除验证失败: bug $bugId 仍存在于服务器"))
        } catch (e: Exception) {
            Result.failure(IOException("删除 Bug 失败: ${e.message}"))
        }
    }

    /**
     * 解析 PROPFIND 响应获取文件列表（不过滤，返回所有文件和子文件夹）
     */
    private fun parsePropFindFiles(xml: String, parentPath: String): List<String> {
        val files = mutableListOf<String>()
        // 大小写不敏感匹配 <d:href> 或 <D:href>，WebDAV 不同服务器命名空间大小写不同
        val regex = "<[dD]:href>([^<]+)</[dD]:href>".toRegex()
        val matches = regex.findAll(xml)

        val parentName = parentPath.substringAfterLast("/")
        matches.forEach { match ->
            val href = match.groupValues[1]
            // 提取相对于 parentPath 的文件名
            val fullPath = href.removeSuffix("/")
            val name = fullPath.substringAfterLast("/")
            // 跳过 parentPath 本身（即空名称或等于父文件夹名）
            if (name.isNotBlank() && name != parentName) {
                files.add(name)
            }
        }

        return files
    }

    suspend fun deleteFolder(folderPath: String, onProgress: ((current: Int, total: Int) -> Unit)? = null): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val listRequest = Request.Builder()
                .url("$BASE_URL$folderPath")
                .header("Authorization", createAuthHeader())
                .header("Depth", "1")
                .method("PROPFIND", null)
                .build()

            val files = client.newCall(listRequest).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string() ?: ""
                    parsePropFindFiles(body, folderPath)
                } else {
                    emptyList()
                }
            }

            val totalFiles = files.size
            var deletedCount = 0

            // 串行删除文件（WebDAV 服务端对并发删除敏感）
            for (fileName in files) {
                val filePath = "$folderPath/$fileName"
                try {
                    val deleteFileRequest = Request.Builder()
                        .url("$BASE_URL$filePath")
                        .header("Authorization", createAuthHeader())
                        .delete()
                        .build()
                    client.newCall(deleteFileRequest).execute().use { response ->
                        // 404 也算成功（文件已不存在）
                    }
                } catch (_: Exception) {
                    // 单个文件删除失败不影响整体
                }
                deletedCount++
                onProgress?.invoke(deletedCount, totalFiles)
            }

            val request = Request.Builder()
                .url("$BASE_URL$folderPath")
                .header("Authorization", createAuthHeader())
                .delete()
                .build()

            client.newCall(request).execute().use { response ->
                if (response.isSuccessful || response.code == 404) {
                    Result.success(Unit)
                } else {
                    Result.failure(IOException("删除文件夹失败: ${response.code}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(IOException("删除文件夹异常: ${e.message}"))
        }
    }

    /**
     * 删除 Bug（从列表和云盘）
     * @param bugId Bug ID
     * @param folderName 文件夹名称
     * @param onProgress 进度回调 (current, total)
     * @return 删除结果
     */
    suspend fun deleteBug(bugId: Int, folderName: String, onProgress: ((current: Int, total: Int) -> Unit)? = null): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // 1. 先从 buglist.json 移除（最关键，决定了列表是否还显示该条目）
            val listResult = deleteBugFromList(bugId)

            // 2. 删除云盘文件夹（best-effort，失败不影响整体结果）
            val folderResult = deleteFolder("$FEEDBACK_PATH/$folderName", onProgress)

            // 3. 只要 buglist.json 移除成功（或 bug 已不存在），就视为成功
            //    文件夹删除失败可以后续清理，不影响用户体验
            if (listResult.isFailure) {
                val errorMsg = listResult.exceptionOrNull()?.message ?: ""
                if (!errorMsg.contains("Bug not found")) {
                    return@withContext listResult
                }
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IOException("删除 Bug 异常: ${e.message}"))
        }
    }
}

/**
 * 反馈信息
 */
data class FeedbackInfo(
    val folderName: String,
    val displayTime: String
)

/**
 * 反馈详情
 */
data class FeedbackDetail(
    val folderName: String,
    val infoContent: String,
    val mediaFiles: List<String>,
    val mediaFileUrls: List<String>,
    val userName: String = "",
    val userAvatar: String = "",
    val userId: String = "",
    val bugId: Int = 0,
    val isMine: Boolean = false,
    val isAdmin: Boolean = false
) : java.io.Serializable

/**
 * 反馈回复条目
 */
data class FeedbackReply(
    val role: String,       // "user" 或 "developer"
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Bug 条目
 */
data class BugItem(
    val id: Int,
    val title: String,
    val uid: String,
    val username: String = "",
    val avatarUrl: String = "",
    val date: String,
    val timestamp: Long = 0L,
    val status: String,
    val description: String,
    val contact: String,
    val tags: List<String>,
    val category: String,
    val folderName: String,
    val images: List<String> = emptyList(),
    val isUploading: Boolean = false,
    val appVersion: String = "",
    val buildDate: String = "",
    val deviceModel: String = "",
    val osVersion: String = ""
)
