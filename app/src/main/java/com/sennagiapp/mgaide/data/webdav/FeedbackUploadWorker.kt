package com.sennagiapp.mgaide.data.webdav

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.data.model.FeedbackNotificationPreferenceStore
import com.sennagiapp.mgaide.utils.DeviceInfoUtils
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 反馈上传 Worker - 后台上传反馈内容
 * 支持多线程并行上传媒体文件 + Android 16 实况通知（动态岛）
 */
class FeedbackUploadWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        const val WORK_NAME = "feedback_upload"
        const val CHANNEL_ID = "feedback_upload_channel"
        const val CHANNEL_ID_PROMOTED = "feedback_upload_promoted"
        const val NOTIFICATION_ID = 1001

        // Input keys
        const val KEY_TITLE = "title"
        const val KEY_DESCRIPTION = "description"
        const val KEY_TYPE = "type"
        const val KEY_CONTACT = "contact"
        const val KEY_USER_UID = "user_uid"
        const val KEY_USERNAME = "username"
        const val KEY_AVATAR_URL = "avatar_url"
        const val KEY_MEDIA_FILES = "media_files"
        const val KEY_FOLDER_NAME = "folder_name"
        const val KEY_TEMP_ID = "temp_id"

        // Progress keys
        const val KEY_PROGRESS = "progress"
        const val KEY_STATUS = "status"
        const val KEY_ERROR = "error"
    }

    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private val webDavClient = WebDavClient()

    override suspend fun doWork(): Result {
        createNotificationChannels()

        val title = inputData.getString(KEY_TITLE) ?: ""
        val description = inputData.getString(KEY_DESCRIPTION) ?: return Result.failure()
        val type = inputData.getString(KEY_TYPE)
        val contact = inputData.getString(KEY_CONTACT) ?: ""
        val userUid = inputData.getString(KEY_USER_UID)
        val username = inputData.getString(KEY_USERNAME)
        val avatarUrl = inputData.getString(KEY_AVATAR_URL)
        val mediaFilesArray = inputData.getStringArray(KEY_MEDIA_FILES) ?: emptyArray()
        val preCreatedFolderName = inputData.getString(KEY_FOLDER_NAME)

        val mediaFiles = mediaFilesArray.map { File(it) }.filter { it.exists() }
        val totalSteps = 2 + mediaFiles.size
        var currentStep = 0

        try {
            setForeground(getForegroundInfo())

            webDavClient.createDirectory(WebDavClient.FEEDBACK_PATH).getOrThrow()

            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val randomSuffix = (1000..9999).random()
            val uidSuffix = if (!userUid.isNullOrBlank()) "_${userUid}" else ""
            val folderName = "feedback_${timestamp}_${randomSuffix}${uidSuffix}"
            val folderPath = "${WebDavClient.FEEDBACK_PATH}/$folderName"
            webDavClient.createDirectory(folderPath).getOrThrow()
            currentStep++
            updateProgress(currentStep, totalSteps, "创建文件夹...")

            val appVersion = DeviceInfoUtils.getAppVersionName(applicationContext)
            val buildDate = DeviceInfoUtils.getAppBuildDate(applicationContext)
            val deviceModel = DeviceInfoUtils.getDeviceName(applicationContext)
            val osVersion = DeviceInfoUtils.getOsVersion()

            val infoBuilder = StringBuilder()
            infoBuilder.appendLine("标题：${title.ifEmpty { "未填写" }}")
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

            webDavClient.uploadText(infoBuilder.toString(), "$folderPath/info.txt").getOrThrow()
            currentStep++
            updateProgress(currentStep, totalSteps, "上传描述信息...")

            // 4. 并行上传媒体文件（限制并发数，避免服务器压力过大）
            // 之前串行上传 5 张要 160s+，并行后可大幅缩短
            val mediaFileUrls = mutableListOf<String>()
            val failedFiles = mutableListOf<String>()
            if (mediaFiles.isNotEmpty()) {
                // 用 coroutineScope 提供 CoroutineScope，使 async 可用
                kotlinx.coroutines.coroutineScope {
                    // 并发数限制为 3（WebDAV 服务端对并发敏感，3 是经验值）
                    val maxConcurrency = 3
                    val semaphore = Semaphore(maxConcurrency)
                    val completedCount = java.util.concurrent.atomic.AtomicInteger(0)
                    val totalFiles = mediaFiles.size

                    val uploadJobs = mediaFiles.mapIndexed { index, file ->
                        async(Dispatchers.IO) {
                            semaphore.withPermit {
                                val extension = file.extension.ifEmpty { "bin" }
                                val fileName = "media_${index + 1}.$extension"
                                val fileUrl = "${WebDavClient.BASE_URL}$folderPath/$fileName"

                                android.util.Log.d("FeedbackUploadWorker",
                                    "准备上传图片 ${index + 1}/${totalFiles}: ${file.absolutePath}, " +
                                    "exists=${file.exists()}, size=${if (file.exists()) file.length() else -1}, " +
                                    "remotePath=$folderPath/$fileName")

                                var uploaded = false
                                for (attempt in 1..2) {
                                    try {
                                        val result = webDavClient.uploadFile(file, "$folderPath/$fileName")
                                        if (result.isSuccess) {
                                            uploaded = true
                                            android.util.Log.d("FeedbackUploadWorker",
                                                "图片 ${index + 1} 上传成功 (第${attempt}次尝试)")
                                            break
                                        } else {
                                            val lastError = result.exceptionOrNull()?.message ?: "未知错误"
                                            android.util.Log.w("FeedbackUploadWorker",
                                                "图片 ${index + 1} 上传失败 (第${attempt}次): $lastError")
                                        }
                                    } catch (e: Exception) {
                                        val lastError = "${e.javaClass.simpleName}: ${e.message}"
                                        android.util.Log.w("FeedbackUploadWorker",
                                            "图片 ${index + 1} 上传异常 (第${attempt}次): $lastError")
                                    }
                                    if (attempt < 2) kotlinx.coroutines.delay(1500L)
                                }

                                val done = completedCount.incrementAndGet()
                                updateProgress(2 + done, totalSteps, "上传媒体文件 ($done/$totalFiles)")

                                Pair(index, if (uploaded) fileUrl else null)
                            }
                        }
                    }

                    // 等待所有上传任务完成
                    val results = uploadJobs.map { it.await() }

                    // 按原顺序整理结果
                    results.sortedBy { it.first }.forEach { (index, url) ->
                        if (url != null) {
                            mediaFileUrls.add(url)
                        } else {
                            val extension = mediaFiles[index].extension.ifEmpty { "bin" }
                            failedFiles.add("media_${index + 1}.$extension")
                        }
                    }
                }
            }

            val newId = addBugToList(
                title = title.ifEmpty { description.take(50) + if (description.length > 50) "..." else "" },
                uid = userUid ?: "",
                username = username ?: "",
                avatarUrl = avatarUrl ?: "",
                description = description,
                contact = contact,
                category = type ?: "未分类",
                folderName = folderName,
                images = mediaFileUrls,
                appVersion = appVersion,
                buildDate = buildDate,
                deviceModel = deviceModel,
                osVersion = osVersion
            )
            currentStep++
            updateProgress(currentStep, totalSteps, "完成")

            val tempId = inputData.getInt(KEY_TEMP_ID, 0)
            if (tempId != 0 && newId > 0) {
                updateLocalCacheAfterUpload(
                    tempId, newId, folderName, title, description, userUid, username, avatarUrl, mediaFileUrls,
                    appVersion = appVersion,
                    buildDate = buildDate,
                    deviceModel = deviceModel,
                    osVersion = osVersion
                )
            }

            showCompletionNotification(true)

            // 如果有图片但全部上传失败，返回 failure 让 WorkManager 重试整个任务
            if (mediaFiles.isNotEmpty() && mediaFileUrls.isEmpty()) {
                return Result.failure(
                    Data.Builder()
                        .putString(KEY_ERROR, "所有图片上传失败")
                        .putInt(KEY_PROGRESS, (currentStep * 100) / totalSteps)
                        .putString(KEY_STATUS, "failure")
                        .build()
                )
            }

            return Result.success(
                Data.Builder()
                    .putString(KEY_FOLDER_NAME, folderName)
                    .putInt(KEY_PROGRESS, 100)
                    .putString(KEY_STATUS, "success")
                    .build()
            )
        } catch (e: Exception) {
            showCompletionNotification(false, e.message)
            return Result.failure(
                Data.Builder()
                    .putString(KEY_ERROR, e.message ?: "上传失败")
                    .putInt(KEY_PROGRESS, (currentStep * 100) / totalSteps)
                    .putString(KEY_STATUS, "failure")
                    .build()
            )
        }
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        createNotificationChannels()
        val notification = createOngoingNotification(0, "准备上传...")

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    private suspend fun updateProgress(current: Int, total: Int, message: String) {
        val progress = if (total > 0) (current * 100) / total else 0
        setProgress(
            Data.Builder()
                .putInt(KEY_PROGRESS, progress)
                .putString(KEY_STATUS, message)
                .build()
        )
        updateNotification(progress, message)
    }

    private fun updateNotification(progress: Int, message: String) {
        val notification = createOngoingNotification(progress, message)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    /**
     * 创建进行中的通知（统一使用一个通知ID，避免重复显示）
     * Android 16+ 且选择了实况通知时，添加 requestPromotedOngoing 标志
     */
    private fun createOngoingNotification(progress: Int, message: String): android.app.Notification {
        val effectiveStyle = FeedbackNotificationPreferenceStore.getEffectiveStyle(applicationContext)
        val usePromoted = effectiveStyle == 2 && Build.VERSION.SDK_INT >= 36

        return if (usePromoted) {
            val builder = Notification.Builder(applicationContext, CHANNEL_ID_PROMOTED)
                .setContentTitle("上传反馈中")
                .setContentText(message)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setWhen(System.currentTimeMillis())
                .setShowWhen(true)
                .setProgress(100, progress, false)

            builder.extras.putBoolean("android.requestPromotedOngoing", true)
            builder.build()
        } else {
            NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setContentTitle("正在上传反馈")
                .setContentText(message)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setOngoing(true)
                .setProgress(100, progress, false)
                .setOnlyAlertOnce(true)
                .build()
        }
    }

    private fun showCompletionNotification(success: Boolean, errorMsg: String? = null) {
        val title = if (success) "反馈上传成功" else "反馈上传失败"
        val text = if (success) "您的反馈已成功提交" else (errorMsg ?: "请检查网络后重试")
        val icon = if (success) android.R.drawable.ic_menu_save else android.R.drawable.ic_dialog_alert

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(icon)
            .setOngoing(false)
            .setAutoCancel(true)
            .setProgress(0, 0, false)
            .build()

        notificationManager.notify(NOTIFICATION_ID + 1, notification)
        notificationManager.cancel(NOTIFICATION_ID)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "反馈上传",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "显示反馈上传进度"
                setShowBadge(false)
            }
            notificationManager.createNotificationChannel(channel)

            if (Build.VERSION.SDK_INT >= 36) {
                val promotedChannel = NotificationChannel(
                    CHANNEL_ID_PROMOTED,
                    "反馈上传实况",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "在动态岛显示上传进度"
                    setShowBadge(false)
                }
                notificationManager.createNotificationChannel(promotedChannel)
            }
        }
    }

    private suspend fun addBugToList(
        title: String,
        uid: String,
        username: String,
        avatarUrl: String,
        description: String,
        contact: String,
        category: String,
        folderName: String,
        images: List<String>,
        appVersion: String = "",
        buildDate: String = "",
        deviceModel: String = "",
        osVersion: String = ""
    ): Int {
        try {
            var existingJson = webDavClient.getBugList(uid).getOrDefault("{ \"bugs\": [] }")
            if (existingJson.isBlank()) {
                existingJson = "{ \"bugs\": [] }"
            }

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
                val imagesArray = JSONArray()
                images.forEach { imagesArray.put(it) }
                put("images", imagesArray)
            }

            val newBugsArray = JSONArray()
            newBugsArray.put(newBug)
            for (i in 0 until bugsArray.length()) {
                newBugsArray.put(bugsArray.getJSONObject(i))
            }

            rootObject.put("bugs", newBugsArray)
            val formattedJson = rootObject.toString(2)

            val updateResult = webDavClient.updateBugList(uid, formattedJson)
            if (updateResult.isSuccess) {
                return newId
            } else {
                val errorMsg = updateResult.exceptionOrNull()?.message ?: "未知错误"
                throw IOException("更新 buglist_${uid}.json 失败: $errorMsg")
            }
        } catch (e: Exception) {
            throw e
        }
    }

    private fun updateLocalCacheAfterUpload(
        tempId: Int,
        newId: Int,
        folderName: String,
        title: String,
        description: String,
        userUid: String?,
        username: String?,
        avatarUrl: String?,
        images: List<String>,
        appVersion: String = "",
        buildDate: String = "",
        deviceModel: String = "",
        osVersion: String = ""
    ) {
        try {
            val cacheFile = File(applicationContext.cacheDir, "buglist_cache.json")
            if (!cacheFile.exists()) return

            val root = JSONObject(cacheFile.readText())
            val bugsArray = root.optJSONArray("bugs") ?: return

            val newBugsArray = JSONArray()
            var removed = false

            for (i in 0 until bugsArray.length()) {
                val bugObj = bugsArray.getJSONObject(i)
                if (bugObj.optInt("id") == tempId && bugObj.optBoolean("isUploading", false)) {
                    val newBug = JSONObject().apply {
                        put("id", newId)
                        put("title", title)
                        put("uid", userUid ?: "")
                        if (!username.isNullOrBlank()) put("username", username)
                        if (!avatarUrl.isNullOrBlank()) put("avatarUrl", avatarUrl)
                        put("date", SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))
                        put("timestamp", System.currentTimeMillis())
                        put("status", "待解决")
                        put("description", description)
                        put("contact", "")
                        put("tags", JSONArray())
                        put("category", "未分类")
                        put("folderName", folderName)
                        put("appVersion", appVersion)
                        put("buildDate", buildDate)
                        put("deviceModel", deviceModel)
                        put("osVersion", osVersion)
                        val imagesArray = JSONArray()
                        images.forEach { imagesArray.put(it) }
                        put("images", imagesArray)
                        put("isUploading", false)
                    }
                    newBugsArray.put(newBug)
                    removed = true
                } else {
                    newBugsArray.put(bugObj)
                }
            }

            if (removed) {
                root.put("bugs", newBugsArray)
                cacheFile.writeText(root.toString())
            }
        } catch (_: Exception) {
            // 本地缓存更新失败不影响主流程
        }
    }

}
