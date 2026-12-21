package com.sennagiapp.mgaide.update

import android.content.Context
import android.os.Environment
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

object IdleUpdateDownloader {
    private const val PrefsName = "mgaide_update_idle"
    private const val KeyDownloadedVersion = "idle_downloaded_version"
    private const val KeyDownloadedPath = "idle_downloaded_path"

    fun getDownloadedVersion(context: Context): String? {
        val prefs = context.applicationContext.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        return prefs.getString(KeyDownloadedVersion, null)
    }

    fun getDownloadedPath(context: Context): String? {
        val prefs = context.applicationContext.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        return prefs.getString(KeyDownloadedPath, null)
    }

    fun clearDownloaded(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        prefs.edit().remove(KeyDownloadedVersion).remove(KeyDownloadedPath).apply()
    }

    fun markDownloaded(context: Context, versionRaw: String, file: File) {
        val prefs = context.applicationContext.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        prefs.edit().putString(KeyDownloadedVersion, versionRaw).putString(KeyDownloadedPath, file.absolutePath).apply()
    }

    fun resolveDownloadedFile(context: Context, versionRaw: String): File? {
        val v = getDownloadedVersion(context) ?: return null
        if (v != versionRaw) return null
        val path = getDownloadedPath(context) ?: return null
        val file = File(path)
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    suspend fun downloadSilently(context: Context, client: OkHttpClient, url: String, versionRaw: String, versionText: String): File? {
        val appContext = context.applicationContext
        val existing = resolveDownloadedFile(appContext, versionRaw)
        if (existing != null) return existing

        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            val dir = File(appContext.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "updates")
            dir.mkdirs()
            val target = File(dir, "MG_Aide_${versionText}.apk")
            if (target.exists() && target.length() > 0L) {
                markDownloaded(appContext, versionRaw, target)
                return@withContext target
            }
            val tmp = File(dir, "${target.name}.tmp")
            runCatching { tmp.delete() }
            val req = Request.Builder().url(url).get().build()
            try {
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext null
                    val body = resp.body ?: return@withContext null
                    FileOutputStream(tmp).use { out ->
                        body.byteStream().use { input ->
                            input.copyTo(out)
                        }
                    }
                }
                if (tmp.length() <= 0L) {
                    runCatching { tmp.delete() }
                    return@withContext null
                }
                runCatching { target.delete() }
                if (!tmp.renameTo(target)) {
                    tmp.copyTo(target, overwrite = true)
                    runCatching { tmp.delete() }
                }
                markDownloaded(appContext, versionRaw, target)
                target
            } catch (_: Exception) {
                runCatching { tmp.delete() }
                null
            }
        }
    }
}

