package com.sennagiapp.mgaide.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build

private const val PrefsName = "mgaide_update_install"
private const val KeyPendingUri = "pending_apk_uri"
private const val KeyPendingSinceMs = "pending_since_ms"
private const val KeyPendingAttempts = "pending_attempts"

fun markPendingApkInstall(context: Context, apkUri: Uri) {
    val appContext = context.applicationContext
    val prefs = appContext.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
    prefs.edit()
        .putString(KeyPendingUri, apkUri.toString())
        .putLong(KeyPendingSinceMs, System.currentTimeMillis())
        .putInt(KeyPendingAttempts, 0)
        .apply()
}

fun clearPendingApkInstall(context: Context) {
    val appContext = context.applicationContext
    val prefs = appContext.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
    prefs.edit()
        .remove(KeyPendingUri)
        .remove(KeyPendingSinceMs)
        .remove(KeyPendingAttempts)
        .apply()
}

fun tryContinuePendingApkInstall(activity: Activity): Boolean {
    val appContext = activity.applicationContext
    val prefs = appContext.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
    val uriStr = prefs.getString(KeyPendingUri, null) ?: return false
    val since = prefs.getLong(KeyPendingSinceMs, 0L)
    val attempts = prefs.getInt(KeyPendingAttempts, 0)
    val now = System.currentTimeMillis()
    val expired = since <= 0L || now - since > 20 * 60 * 1000L
    if (expired || attempts >= 6) {
        clearPendingApkInstall(appContext)
        return false
    }
    prefs.edit().putInt(KeyPendingAttempts, attempts + 1).apply()

    if (!canInstallApk(appContext)) return false

    val uri = runCatching { Uri.parse(uriStr) }.getOrNull() ?: run {
        clearPendingApkInstall(appContext)
        return false
    }
    val intent =
        Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
            data = uri
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
            putExtra(Intent.EXTRA_RETURN_RESULT, false)
        }
    val started =
        runCatching {
            activity.startActivity(intent)
            true
        }.getOrDefault(false)
    if (started) {
        clearPendingApkInstall(appContext)
    }
    return started
}

