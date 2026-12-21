package com.sennagiapp.mgaide.data.webdav

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 已删除反馈的指纹记录
 *
 * 由于部分 WebDAV 服务端存在写后读延迟，删除后云端可能仍短暂返回旧数据。
 * 本 Store 在本地持久化保存被删除反馈的标题、正文、日期等指纹信息，
 * 列表加载时若云端仍返回相同反馈，则自动屏蔽并触发二次删除。
 */
data class DeletedFeedbackFingerprint(
    val title: String,
    val description: String,
    val date: String,
    val timestamp: Long = 0L,
    val bugId: Int = 0,
    val folderName: String = "",
    val deletedAt: Long = System.currentTimeMillis()
)

object DeletedFeedbackStore {
    private const val FILE_NAME = "deleted_feedback_fingerprints.json"

    private fun getFile(context: Context): File =
        File(context.filesDir, FILE_NAME)

    /**
     * 添加一条已删除反馈指纹
     */
    fun addFingerprint(
        context: Context,
        title: String,
        description: String,
        date: String,
        timestamp: Long = 0L,
        bugId: Int = 0,
        folderName: String = ""
    ) {
        try {
            val list = readFingerprints(context).toMutableList()
            val normalizedTitle = title.trim()
            val normalizedDesc = description.trim()
            val normalizedDate = date.trim()
            val normalizedFolder = folderName.trim()

            // 避免重复添加相同指纹（按唯一标识判断）
            // 注意：bugId 会复用（删除后新上传会复用旧 id），不能作为唯一标识
            val exists = list.any {
                (normalizedFolder.isNotBlank() && it.folderName == normalizedFolder) ||
                        (it.title == normalizedTitle &&
                                it.description == normalizedDesc &&
                                it.date == normalizedDate &&
                                it.timestamp == timestamp)
            }
            if (exists) return

            list.add(
                DeletedFeedbackFingerprint(
                    title = normalizedTitle,
                    description = normalizedDesc,
                    date = normalizedDate,
                    timestamp = timestamp,
                    bugId = bugId,
                    folderName = normalizedFolder
                )
            )
            writeFingerprints(context, list)
        } catch (_: Exception) {
        }
    }

    /**
     * 获取所有已删除反馈指纹
     */
    fun getFingerprints(context: Context): List<DeletedFeedbackFingerprint> {
        return readFingerprints(context)
    }

    /**
     * 判断某条云端反馈是否匹配已删除指纹
     */
    fun findMatchingFingerprint(
        context: Context,
        bug: BugItem
    ): DeletedFeedbackFingerprint? {
        val fingerprints = readFingerprints(context)
        return fingerprints.find { matches(it, bug) }
    }

    /**
     * 清理已失效的指纹（云端已不存在对应反馈时删除本地记录）
     */
    fun cleanupFingerprints(context: Context, serverBugs: List<BugItem>) {
        try {
            val fingerprints = readFingerprints(context)
            val cleaned = fingerprints.filter { fp ->
                serverBugs.any { bug -> matches(fp, bug) }
            }
            writeFingerprints(context, cleaned)
        } catch (_: Exception) {
        }
    }

    /**
     * 移除指定指纹
     */
    fun removeFingerprint(context: Context, fp: DeletedFeedbackFingerprint) {
        try {
            val list = readFingerprints(context).filterNot {
                it.title == fp.title &&
                        it.description == fp.description &&
                        it.date == fp.date
            }
            writeFingerprints(context, list)
        } catch (_: Exception) {
        }
    }

    private fun matches(fp: DeletedFeedbackFingerprint, bug: BugItem): Boolean {
        // 注意：bugId 会复用（删除后新上传会复用旧 id），不能作为唯一标识
        // 1. 优先按 folderName 匹配（每个反馈云端文件夹唯一，最可靠）
        if (fp.folderName.isNotBlank() && fp.folderName == bug.folderName) return true
        // 2. 按 timestamp 匹配（毫秒级，基本唯一）
        if (fp.timestamp != 0L && fp.timestamp == bug.timestamp) return true
        // 3. fallback：完整内容匹配（标题+日期+正文+timestamp）
        //    仅当 folderName 和 timestamp 都无法匹配时使用（极端情况）
        return fp.title == bug.title.trim() &&
                fp.date == bug.date.trim() &&
                fp.timestamp != 0L &&
                fp.timestamp == bug.timestamp &&
                fp.description == bug.description.trim()
    }

    private fun readFingerprints(context: Context): List<DeletedFeedbackFingerprint> {
        return try {
            val file = getFile(context)
            if (!file.exists()) return emptyList()
            val json = file.readText()
            if (json.isBlank()) return emptyList()
            val array = JSONArray(json)
            val list = mutableListOf<DeletedFeedbackFingerprint>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    DeletedFeedbackFingerprint(
                        title = obj.optString("title", ""),
                        description = obj.optString("description", ""),
                        date = obj.optString("date", ""),
                        timestamp = obj.optLong("timestamp", 0L),
                        bugId = obj.optInt("bugId", 0),
                        folderName = obj.optString("folderName", ""),
                        deletedAt = obj.optLong("deletedAt", System.currentTimeMillis())
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeFingerprints(context: Context, list: List<DeletedFeedbackFingerprint>) {
        try {
            val array = JSONArray()
            list.forEach { fp ->
                val obj = JSONObject().apply {
                    put("title", fp.title)
                    put("description", fp.description)
                    put("date", fp.date)
                    put("timestamp", fp.timestamp)
                    put("bugId", fp.bugId)
                    put("folderName", fp.folderName)
                    put("deletedAt", fp.deletedAt)
                }
                array.put(obj)
            }
            getFile(context).writeText(array.toString())
        } catch (_: Exception) {
        }
    }
}
