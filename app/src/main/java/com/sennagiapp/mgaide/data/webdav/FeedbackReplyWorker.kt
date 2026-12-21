package com.sennagiapp.mgaide.data.webdav

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters

/**
 * 反馈回复上传 Worker - 后台可靠上传用户回复
 *
 * 点击回复后弹窗立即关闭，本地列表乐观更新，真正的网络上传交给 WorkManager：
 * - 应用在前台时直接上传
 * - 应用退出或网络异常时自动重试（指数退避）
 * - 避免用户在弹窗前等待，杜绝重复点击导致多次发送
 */
class FeedbackReplyWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        const val WORK_NAME = "feedback_reply"
        const val TAG = "feedback_reply_tag"

        const val KEY_FOLDER_NAME = "folder_name"
        const val KEY_CONTENT = "content"
        const val KEY_ROLE = "role"

        /**
         * 启动回复上传任务
         * @param folderName 反馈文件夹名称
         * @param content 回复内容
         * @param role 回复角色："user" 或 "developer"
         */
        fun enqueue(
            context: Context,
            folderName: String,
            content: String,
            role: String = "user"
        ) {
            val inputData = Data.Builder()
                .putString(KEY_FOLDER_NAME, folderName)
                .putString(KEY_CONTENT, content)
                .putString(KEY_ROLE, role)
                .build()

            val request = OneTimeWorkRequestBuilder<FeedbackReplyWorker>()
                .setInputData(inputData)
                .addTag(TAG)
                .setBackoffCriteria(
                    androidx.work.BackoffPolicy.EXPONENTIAL,
                    10,
                    java.util.concurrent.TimeUnit.SECONDS
                )
                .build()

            // 使用唯一任务避免重复提交：相同 folder + content + role 会替换旧任务
            val uniqueWorkName = "${WORK_NAME}_${folderName}_${content.hashCode()}_${role.hashCode()}"
            WorkManager.getInstance(context).enqueueUniqueWork(
                uniqueWorkName,
                androidx.work.ExistingWorkPolicy.KEEP,
                request
            )
        }
    }

    private val webDavClient = WebDavClient()

    override suspend fun doWork(): Result {
        val folderName = inputData.getString(KEY_FOLDER_NAME) ?: return Result.failure()
        val content = inputData.getString(KEY_CONTENT) ?: return Result.failure()
        val role = inputData.getString(KEY_ROLE) ?: "user"

        return try {
            val folderPath = "${WebDavClient.FEEDBACK_PATH}/$folderName"
            val result = webDavClient.uploadReply(folderPath, content, role)
            if (result.isSuccess) {
                android.util.Log.d("FeedbackReplyWorker",
                    "回复上传成功: folder=$folderName")
                Result.success()
            } else {
                android.util.Log.w("FeedbackReplyWorker",
                    "回复上传失败，将重试: folder=$folderName, error=${result.exceptionOrNull()?.message}")
                Result.retry()
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            // Worker 被取消时正常取消，不要重试
            throw e
        } catch (e: Exception) {
            android.util.Log.w("FeedbackReplyWorker",
                "回复上传异常，将重试: folder=$folderName, error=${e.message}")
            Result.retry()
        }
    }
}
