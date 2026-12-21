package com.sennagiapp.mgaide.update

import android.app.DownloadManager
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.sennagiapp.mgaide.ui.components.getMgCurrentActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

fun canInstallApk(context: Context): Boolean {
    val appContext = context.applicationContext
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        appContext.packageManager.canRequestPackageInstalls()
    } else {
        true
    }
}

fun launchApkInstaller(context: Context, apkUri: Uri): Boolean {
    val appContext = context.applicationContext
    markPendingApkInstall(appContext, apkUri)
    val proxyIntent =
        Intent(appContext, UpdateApkInstallProxyActivity::class.java).apply {
            data = apkUri
        }
    return runCatching {
        val activity: Activity? = (context as? Activity) ?: getMgCurrentActivity()
        if (activity != null) {
            activity.startActivity(proxyIntent)
        } else {
            proxyIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(proxyIntent)
        }
        true
    }.getOrElse { false }
}

suspend fun awaitDownloadedApkUri(context: Context, downloadId: Long, timeoutMs: Long = 15 * 60 * 1000L): Uri? {
    if (downloadId <= 0L) return null
    val appContext = context.applicationContext
    val dm = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return null
    return withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val query = DownloadManager.Query().setFilterById(downloadId)
        while (System.currentTimeMillis() - start < timeoutMs) {
            val status =
                runCatching {
                    dm.query(query)?.use { c ->
                        if (!c.moveToFirst()) return@use null
                        val idxStatus = c.getColumnIndex(DownloadManager.COLUMN_STATUS)
                        val idxLocal = c.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                        val s = if (idxStatus >= 0) c.getInt(idxStatus) else null
                        val local = if (idxLocal >= 0) c.getString(idxLocal) else null
                        Pair(s, local)
                    }
                }.getOrNull()
            val s = status?.first
            val localUri = status?.second
            if (s == DownloadManager.STATUS_SUCCESSFUL) {
                val uri = runCatching { dm.getUriForDownloadedFile(downloadId) }.getOrNull()
                return@withContext uri ?: localUri?.let(Uri::parse)
            }
            if (s == DownloadManager.STATUS_FAILED) {
                return@withContext null
            }
            delay(350L)
        }
        null
    }
}
