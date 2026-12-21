package com.sennagiapp.mgaide.update

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import java.io.File

private const val PrefsName = "mgaide_update_download"
private const val KeyUpdateDownloadIds = "update_download_ids"

internal fun isUpdateDownloadId(context: Context, downloadId: Long): Boolean {
    if (downloadId <= 0L) return false
    val prefs = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
    val ids = prefs.getStringSet(KeyUpdateDownloadIds, emptySet()).orEmpty()
    return downloadId.toString() in ids
}

internal fun removeUpdateDownloadId(context: Context, downloadId: Long) {
    val prefs = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
    val ids = prefs.getStringSet(KeyUpdateDownloadIds, emptySet()).orEmpty().toMutableSet()
    if (!ids.remove(downloadId.toString())) return
    prefs.edit().putStringSet(KeyUpdateDownloadIds, ids).apply()
}

internal fun markUpdateDownloadId(context: Context, downloadId: Long) {
    if (downloadId <= 0L) return
    val prefs = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
    val ids = prefs.getStringSet(KeyUpdateDownloadIds, emptySet()).orEmpty().toMutableSet()
    ids.add(downloadId.toString())
    prefs.edit().putStringSet(KeyUpdateDownloadIds, ids).apply()
}

fun enqueueUpdateApkDownload(context: Context, url: String, version: String): Long? {
    val appContext = context.applicationContext
    val dm = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
    if (dm == null) {
        Toast.makeText(appContext, "下载组件不可用", Toast.LENGTH_SHORT).show()
        return null
    }
    val uri = Uri.parse(url)
    // ⚠️ 文件名必须唯一：DownloadManager 的目标文件已存在时直接失败（ERROR_FILE_ALREADY_EXISTS），
    // 同一版本重复下载（装过的包还在 / 闲时下载先下过 / 手动下过一次再点）就会永远失败 ——
    // 用户反馈的"下载不了"大多是这个。加时间戳保证每次入队都是新文件，随时可下。
    val stamp = java.text.SimpleDateFormat("yyyyMMddHHmmss", java.util.Locale.US).format(java.util.Date())
    val filename = "MG_Aide_${version}_${stamp}.apk"
    runCatching {
        File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "MG Aide").mkdirs()
    }
    val req =
        DownloadManager.Request(uri)
            .setTitle("MG Aide $version")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "MG Aide/$filename")
            .setAllowedOverRoaming(false)
            .setAllowedOverMetered(true)
    val downloadId = runCatching { dm.enqueue(req) }.getOrNull()
    if (downloadId != null) {
        markUpdateDownloadId(appContext, downloadId)
        Toast.makeText(appContext, "已开始下载：$filename", Toast.LENGTH_SHORT).show()
        return downloadId
    }
    Toast.makeText(appContext, "下载失败", Toast.LENGTH_SHORT).show()
    return null
}
