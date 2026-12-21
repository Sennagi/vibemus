package com.sennagiapp.mgaide.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.sennagiapp.mgaide.MainActivity
import com.sennagiapp.mgaide.data.radar.RadarScanner
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * 持续雷达前台服务：开启「持续雷达」后托管雷达的广播与扫描，
 * 使本机在所有页面乃至应用退到后台时仍可被附近用户发现。
 * 前台通知同时是"雷达持续运行中"的用户可见提示。
 */
class RadarService : Service() {

    companion object {
        const val ChannelId = "radar_persistent"
        // v2：旧渠道是 IMPORTANCE_DEFAULT（不弹横幅，应用内"看不到"）——Android 渠道创建后
        // importance 不可改，只能换 ID 重建；旧渠道删除。
        const val DiscoveryChannelId = "radar_discovery_v2"
        private const val LegacyDiscoveryChannelId = "radar_discovery"

        /** 发现通知渠道（雷达后台发现用户时使用）——IMPORTANCE_HIGH 才会弹横幅 */
        fun ensureDiscoveryChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            runCatching { nm.deleteNotificationChannel(LegacyDiscoveryChannelId) }
            val existing = nm.getNotificationChannel(DiscoveryChannelId)
            if (existing != null) {
                if (existing.importance != NotificationManager.IMPORTANCE_HIGH) {
                    nm.deleteNotificationChannel(DiscoveryChannelId)
                } else {
                    return
                }
            }
            val channel = NotificationChannel(
                DiscoveryChannelId,
                "附近用户发现",
                NotificationManager.IMPORTANCE_HIGH
            )
            channel.description = "发现附近用户与擦肩留言时提醒"
            nm.createNotificationChannel(channel)
        }
        const val ExtraUid = "extra_uid"
        const val ExtraName = "extra_name"
        const val ExtraAdmin = "extra_admin"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(ChannelId) != null) return
            val channel = NotificationChannel(
                ChannelId,
                "持续雷达",
                NotificationManager.IMPORTANCE_LOW
            ).apply { setShowBadge(false) }
            nm.createNotificationChannel(channel)
        }

        /** 开启持续雷达（重复调用会用最新参数重启扫描，例如登录账号变化后） */
        fun start(context: Context, uid: String?, name: String?, isAdmin: Boolean) {
            ensureChannel(context)
            val intent = Intent(context, RadarService::class.java).apply {
                putExtra(ExtraUid, uid.orEmpty())
                putExtra(ExtraName, name.orEmpty())
                putExtra(ExtraAdmin, isAdmin)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, RadarService::class.java))
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // START_STICKY 被系统重建时 intent 为 null：从本地档案重读 uid/昵称，避免雷达静默失效
        val profile = if (intent == null) {
            runCatching {
                AppJson.gson.fromJson(
                    getSharedPreferences(PrefsFiles.Auth, MODE_PRIVATE).getString("mg_profile", null),
                    com.sennagiapp.mgaide.viewmodel.MgUserProfile::class.java
                )
            }.getOrNull()
        } else null
        val uid = intent?.getStringExtra(ExtraUid)
            ?: profile?.uid
            ?: com.sennagiapp.mgaide.data.radar.RadarPrefs.resolveRadarUid(this)
        val name = intent?.getStringExtra(ExtraName)
            ?: profile?.username
            ?: com.sennagiapp.mgaide.data.radar.RadarPrefs.resolveRadarName(this)
        val isAdmin = intent?.getBooleanExtra(ExtraAdmin, false) == true ||
            uid == "Dev000" || (name ?: "") == "管理员"

        startRadarForeground()

        // 用最新参数重启雷达（stop + start，保证 uid/昵称变化后广播内容正确）
        RadarScanner.stopScan()
        RadarScanner.initialize(applicationContext)
        RadarScanner.startScan(uid.ifBlank { null }, (name ?: "").ifBlank { null }, isAdmin)

        return START_STICKY
    }

    private fun startRadarForeground() {
        ensureChannel(this)
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, ChannelId)
            .setContentTitle("雷达持续运行中")
            .setContentText("查找毛怪中...")
            .setSmallIcon(com.sennagiapp.mgaide.R.drawable.mgicon_silhouette)
            .setColor(0xFFFFB86A.toInt())
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                2001,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            )
        } else {
            startForeground(2001, notification)
        }
    }

    override fun onDestroy() {
        // 服务停止（用户关闭持续雷达/系统回收）时停止雷达扫描与广播
        RadarScanner.stopScan()
        super.onDestroy()
    }
}
