package com.sennagiapp.mgaide.update

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity

class UpdateApkInstallProxyActivity : ComponentActivity() {
    private var apkUri: Uri? = null
    private var requestedSettings: Boolean = false

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.sennagiapp.mgaide.ui.i18n.AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedSettings = savedInstanceState?.getBoolean(KeyRequestedSettings) ?: false
        apkUri = intent?.data
        if (apkUri == null) {
            finish()
            return
        }
        if (canInstallApk(this)) {
            openInstaller()
            finish()
            return
        }
        if (!requestedSettings && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            requestedSettings = true
            val settingsIntent =
                Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:$packageName")
                }
            runCatching { startActivity(settingsIntent) }
                .onFailure {
                    Toast.makeText(this, "无法打开安装权限设置", Toast.LENGTH_SHORT).show()
                    finish()
                }
        }
    }

    override fun onResume() {
        super.onResume()
        if (apkUri == null) return
        if (canInstallApk(this)) {
            openInstaller()
            finish()
            return
        }
        if (requestedSettings) {
            Toast.makeText(this, "未授予安装权限", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun openInstaller() {
        val uri = apkUri ?: return
        val installIntent =
            Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
                data = uri
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                putExtra(Intent.EXTRA_NOT_UNKNOWN_SOURCE, true)
                putExtra(Intent.EXTRA_RETURN_RESULT, false)
            }
        runCatching { startActivity(installIntent) }
            .onFailure { Toast.makeText(this, "无法打开安装器", Toast.LENGTH_SHORT).show() }
        clearPendingApkInstall(this)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(KeyRequestedSettings, requestedSettings)
        super.onSaveInstanceState(outState)
    }

    private companion object {
        const val KeyRequestedSettings = "requested_settings"
    }
}
