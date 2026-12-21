package com.sennagiapp.mgaide.update

import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.sennagiapp.mgaide.R

class UpdateApkDownloadReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != DownloadManager.ACTION_DOWNLOAD_COMPLETE) return
        val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1L)
        if (id <= 0L) return
        if (!isUpdateDownloadId(context, id)) return

        val appContext = context.applicationContext
        val dm = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return
        removeUpdateDownloadId(appContext, id)

        // ⚠️ 不再要求已授予安装权限：未授权时这里直接 return 会让完成通知消失，用户以为下载"没反应"。
        // 点击后走 UpdateApkInstallProxyActivity，它会自行申请「安装未知应用」权限后再拉起安装器。

        val apkUri = runCatching { dm.getUriForDownloadedFile(id) }.getOrNull() ?: return
        val installIntent = Intent(appContext, UpdateApkInstallProxyActivity::class.java).apply { data = apkUri }
        val pending =
            PendingIntent.getActivity(
                appContext,
                (id % Int.MAX_VALUE).toInt(),
                installIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
            )

        val channelId = "update_install"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel =
                NotificationChannel(channelId, "更新安装", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "用于提示安装已下载的更新包"
                }
            mgr.createNotificationChannel(channel)
        }
        val notif =
            NotificationCompat.Builder(appContext, channelId)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("更新下载完成")
                .setContentText("点此安装")
                .setAutoCancel(true)
                .setContentIntent(pending)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
        NotificationManagerCompat.from(appContext).notify(0x4D474149, notif)
    }
}
