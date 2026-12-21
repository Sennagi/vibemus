package com.sennagiapp.mgaide.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.data.repository.BiliLiveRepository
import com.sennagiapp.mgaide.ui.tools.BiliLiveOpenProxyActivity
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit
import okhttp3.Request
import com.sennagiapp.mgaide.data.network.AppHttp

class BiliLiveMonitorService : Service() {
    companion object {
        const val ActionStart = "com.sennagiapp.mgaide.action.BILI_LIVE_MONITOR_START"
        const val ActionStop = "com.sennagiapp.mgaide.action.BILI_LIVE_MONITOR_STOP"
        const val ActionUpdateOngoing = "com.sennagiapp.mgaide.action.BILI_LIVE_MONITOR_UPDATE_ONGOING"

        const val ExtraUid = "uid"
        const val ExtraIntervalMs = "intervalMs"

        const val PrefsName = "bili_live_monitor"
        // User intent: whether monitoring is enabled. This should survive service/process restarts.
        const val KeyMonitorEnabled = "monitor_enabled"
        const val KeyUid = "uid"
        const val KeyIntervalMs = "interval_ms"
        // Runtime state: best-effort indicator of whether service is currently running.
        const val KeyServiceRunning = "service_running"
        const val KeyStrongNotif = "strong_notif_enabled"
        const val KeyAlwaysIsland = "always_island_enabled"
        const val KeyAvatarUrl = "avatar_url"
        const val KeyLastLiveStatus = "last_live_status"  // 持久化直播状态
        const val KeyLastLiveStatusAt = "last_live_status_at"  // 该状态最后一次成功确认的单调时间戳（ms）

        const val ChannelOngoing = "bili_live_monitor_ongoing"
        const val ChannelAlert = "bili_live_monitor_alert"
        private const val OngoingNotificationId = 41010
        private const val AlertNotificationId = 41011

        fun start(context: Context, uid: Long, intervalMs: Long) {
            context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KeyMonitorEnabled, true)
                .apply()
            val strongNotif =
                context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE).getBoolean(KeyStrongNotif, true)
            val intent = Intent(context, BiliLiveMonitorService::class.java).apply {
                action = ActionStart
                putExtra(ExtraUid, uid)
                putExtra(ExtraIntervalMs, intervalMs)
            }
            if (strongNotif && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KeyMonitorEnabled, false)
                .putBoolean(KeyServiceRunning, false)
                .apply()
            val intent = Intent(context, BiliLiveMonitorService::class.java).apply { action = ActionStop }
            context.startService(intent)
        }

        fun updateOngoingNotification(context: Context) {
            val intent = Intent(context, BiliLiveMonitorService::class.java).apply { action = ActionUpdateOngoing }
            context.startService(intent)
        }

        fun ensureNotificationChannels(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(NotificationManager::class.java) ?: return

            val ongoing = NotificationChannel(
                ChannelOngoing,
                tr("直播监听", ja = "配信監視", en = "Live monitor", hk = "直播監聽"),
                NotificationManager.IMPORTANCE_MIN
            )
            ongoing.setShowBadge(false)
            nm.createNotificationChannel(ongoing)

            val alert = NotificationChannel(
                ChannelAlert,
                tr("直播通知", ja = "配信通知", en = "Live alerts", hk = "直播通知"),
                NotificationManager.IMPORTANCE_HIGH
            )
            nm.createNotificationChannel(alert)
        }
    }

    private val scope = CoroutineScope(Dispatchers.Main.immediate)
    private var pollJob: Job? = null
    private val httpClient by lazy {
        AppHttp.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .build()
    }
    private val repo by lazy { BiliLiveRepository(httpClient) }

    private var currentUid: Long = 0L
    private var currentRoomId: Long = 0L
    private var intervalMs: Long = 5000L
    private var lastLiveStatus: Int? = null
    /** 上一次确认到直播状态的单调时钟（elapsedRealtime）。网络失败时据此判定状态是否已过期 */
    private var lastLiveStatusConfirmedAtMs: Long = 0L
    private var cachedAvatarUid: Long = 0L
    private var cachedAvatarBitmap: Bitmap? = null
    private var lastOngoingUid: Long = 0L
    private var lastOngoingIntervalMs: Long = 0L
    /** 应用回到前台（或亮屏）时置位：轮询协程见到后立刻重查一次，不等下一个 interval */
    @Volatile
    private var refreshRequested: Boolean = false

    /** 状态过期阈值：3 个轮询周期，且不低于 30s、不高于 120s */
    private fun staleStatusThresholdMs(): Long =
        (this.intervalMs * 3L).coerceIn(30_000L, 120_000L)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannels()
    }

    override fun onDestroy() {
        pollJob?.cancel()
        pollJob = null
        getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KeyServiceRunning, false)
            .apply()
        super.onDestroy()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // When a START_STICKY service is restarted, intent may be null. In that case we should
        // rehydrate from prefs to keep monitoring alive in background.
        if (intent == null) {
            resumeMonitoringFromPrefs()
            return START_STICKY
        }

        val action = intent.action.orEmpty()
        return when (action) {
            ActionStop -> {
                stopForeground(STOP_FOREGROUND_REMOVE)
                runCatching { NotificationManagerCompat.from(this).cancel(AlertNotificationId) }.getOrNull()
                stopSelf()
                START_NOT_STICKY
            }

            ActionStart -> {
                val uid = intent.getLongExtra(ExtraUid, 0L) ?: 0L
                val interval = intent.getLongExtra(ExtraIntervalMs, 0L) ?: 0L
                startMonitoring(uid = uid, intervalMs = interval)
                START_STICKY
            }

            ActionUpdateOngoing -> {
                if (pollJob?.isActive != true) {
                    resumeMonitoringFromPrefs()
                }
                // 用户回到应用 / 亮屏：实况卡可能已经过期（下播后还显示「直播中」），
                // 不等下一个 interval，立刻让轮询重查一次。
                if (pollJob?.isActive == true) {
                    refreshRequested = true
                }
                updateOngoingNotificationFromPrefs()
                START_STICKY
            }

            else -> {
                resumeMonitoringFromPrefs()
                START_STICKY
            }
        }
    }

    private fun resumeMonitoringFromPrefs() {
        val prefs = getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean(KeyMonitorEnabled, false)
        if (!enabled) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            runCatching { NotificationManagerCompat.from(this).cancel(OngoingNotificationId) }.getOrNull()
            runCatching { NotificationManagerCompat.from(this).cancel(AlertNotificationId) }.getOrNull()
            stopSelf()
            return
        }

        val uid =
            prefs.getString(KeyUid, null)
                .orEmpty()
                .trim()
                .toLongOrNull()
                ?: 0L
        val interval = prefs.getLong(KeyIntervalMs, 5000L)

        // 恢复上次的直播状态
        val savedLiveStatus = prefs.getInt(KeyLastLiveStatus, -1)
        if (savedLiveStatus >= 0) {
            lastLiveStatus = savedLiveStatus
            val savedAt = prefs.getLong(KeyLastLiveStatusAt, 0L)
            if (savedAt > 0L) {
                val age = android.os.SystemClock.elapsedRealtime() - savedAt
                // 存的是 elapsedRealtime：设备重启后它从 0 重新计数，算出的 age 为负 → 视为过期
                lastLiveStatusConfirmedAtMs = if (age in 0..staleStatusThresholdMs()) savedAt else 0L
            }
        }

        if (uid > 0L) {
            startMonitoring(uid = uid, intervalMs = interval)
        } else {
            stopForeground(STOP_FOREGROUND_REMOVE)
            runCatching { NotificationManagerCompat.from(this).cancel(OngoingNotificationId) }.getOrNull()
            stopSelf()
        }
    }

    private fun startMonitoring(uid: Long, intervalMs: Long) {
        val safeUid = uid.takeIf { it > 0L } ?: return
        val safeIntervalMs = intervalMs.coerceIn(1000L, 60_000L)
        val uidChanged = currentUid > 0L && currentUid != safeUid
        currentUid = safeUid
        this.intervalMs = safeIntervalMs
        cachedAvatarUid = 0L
        cachedAvatarBitmap = null
        if (uidChanged) {
            currentRoomId = 0L
            lastLiveStatus = null
            runCatching { cancelLiveUpdateOngoing() }.getOrNull()
            runCatching { NotificationManagerCompat.from(this).cancel(AlertNotificationId) }.getOrNull()
        }

        val prefs = getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KeyUid, safeUid.toString())
            .putLong(KeyIntervalMs, safeIntervalMs)
            .putBoolean(KeyServiceRunning, true)
            .apply()

        val strongNotif = prefs.getBoolean(KeyStrongNotif, true)
        if (strongNotif) {
            updateOngoingForegroundIfNeeded(force = true)
        } else {
            stopForeground(STOP_FOREGROUND_REMOVE)
            NotificationManagerCompat.from(this).cancel(OngoingNotificationId)
        }

        pollJob?.cancel()
        pollJob = scope.launch {
            var resolvedRoomId: Long? = currentRoomId.takeIf { it > 0L }
            
            // 启动时立即预加载头像，确保动态岛首次显示就有UP主头像
            launch {
                runCatching { resolveAvatarBitmap(currentUid) }.getOrNull()
            }
            
            while (isActive) {
                // 单次轮询总超时保护，防止卡住
                withTimeoutOrNull(15_000L) {
                    if (resolvedRoomId == null) {
                        resolvedRoomId = runCatching { repo.resolveRoomIdByUid(currentUid) }.getOrNull()
                        if (resolvedRoomId != null && resolvedRoomId!! > 0L) {
                            currentRoomId = resolvedRoomId!!
                        }
                    }

                    val status = runCatching {
                        val rid = resolvedRoomId ?: return@runCatching null
                        repo.fetchRoomStatus(uid = currentUid, roomId = rid)
                    }.getOrNull()

                val alwaysIslandEnabled = prefs.getBoolean(KeyAlwaysIsland, false)

                if (status != null) {
                    val strongNotifInLoop = prefs.getBoolean(KeyStrongNotif, true)
                    val prev = lastLiveStatus
                    val statusChanged = prev != null && status.liveStatus != prev
                    lastLiveStatus = status.liveStatus
                    // 成功确认的时间戳：网络失败时据此判断「缓存状态」还能不能信
                    lastLiveStatusConfirmedAtMs = android.os.SystemClock.elapsedRealtime()

                    // 持久化直播状态，服务重启后可恢复
                    if (statusChanged || prev == null) {
                        prefs.edit().putInt(KeyLastLiveStatus, status.liveStatus).apply()
                    }
                    prefs.edit().putLong(KeyLastLiveStatusAt, lastLiveStatusConfirmedAtMs).apply()

                    val t = status.title.orEmpty().trim()
                    val wasLive = prev == 1 || prev == 2
                    val isLive = status.liveStatus == 1 || status.liveStatus == 2
                    val justWentOffline = wasLive && !isLive
                    
                    // 1. Alert 通知（直播通知/常驻岛）
                    if (Build.VERSION.SDK_INT >= 36) {
                        // Android 16+: 常驻岛模式使用 Alert 通知 + 动态岛
                        if (alwaysIslandEnabled) {
                            // 常驻岛模式：每次轮询成功都更新通知，确保状态同步
                            postPromotedAlert(roomId = status.roomId, liveStatus = status.liveStatus, title = t, shouldAlert = statusChanged && status.liveStatus == 1)
                        } else {
                            // 非常驻岛模式：开播时上岛，下播时取消
                            if (status.liveStatus == 1 && prev != 1) {
                                // 刚开播，显示动态岛通知
                                postPromotedAlert(roomId = status.roomId, liveStatus = 1, title = t, shouldAlert = true)
                            }
                            // 下播时取消通知（直播中 / 轮播中 都算在播）
                            if (justWentOffline) {
                                NotificationManagerCompat.from(this@BiliLiveMonitorService).cancel(AlertNotificationId)
                            }
                        }
                    } else {
                        // Android 15 及以下：传统通知
                        if (alwaysIslandEnabled) {
                            if (statusChanged) {
                                notifyLiveStatusChanged(roomId = status.roomId, liveStatus = status.liveStatus, title = t)
                            }
                        } else {
                            if (status.liveStatus == 1 && prev != 1) {
                                notifyLiveStarted(status.roomId, t)
                            }
                        }
                    }
                } else if (alwaysIslandEnabled && Build.VERSION.SDK_INT >= 36) {
                    // 2026-12-19 修「下播了还在显示直播中」：网络失败时**不再**无条件用缓存的
                    // lastLiveStatus 重发通知 —— 那条路会把过期的「直播中」一直贴回实况栏。
                    // 只有状态在「确认时间」的有效期内才允许保持，超期就清掉实况通知，
                    // 让用户看到「未知」而不是一个假的「直播中」。
                    val now = android.os.SystemClock.elapsedRealtime()
                    val cached = lastLiveStatus
                    val age = if (lastLiveStatusConfirmedAtMs > 0L) now - lastLiveStatusConfirmedAtMs else Long.MAX_VALUE
                    if (cached != null && age in 0..staleStatusThresholdMs()) {
                        postPromotedAlert(
                            roomId = currentRoomId.takeIf { it > 0L } ?: 0L,
                            liveStatus = cached,
                            title = "",
                            shouldAlert = false
                        )
                    } else {
                        // 状态已过期：撤回实况，不让旧「直播中」继续挂着
                        runCatching { NotificationManagerCompat.from(this@BiliLiveMonitorService).cancel(AlertNotificationId) }.getOrNull()
                    }
                }
                }

                // 应用回到前台 / 亮屏（ActionUpdateOngoing）时 refreshRequested 置位：
                // 跳过剩余等待立刻重查一次，不等下一个 interval。
                if (refreshRequested) {
                    refreshRequested = false
                    continue
                }
                delay(this@BiliLiveMonitorService.intervalMs)
            }
        }
    }

    private fun updateOngoingNotificationFromPrefs() {
        val prefs = getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        val strongNotif = prefs.getBoolean(KeyStrongNotif, true)
        
        // 1. 前台服务通知（直播监听/强效通知）- 只需要保活
        if (strongNotif && currentUid > 0L) {
            updateOngoingForegroundIfNeeded(force = true)
        } else if (!strongNotif) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            NotificationManagerCompat.from(this).cancel(OngoingNotificationId)
        }

        // 2. Alert 通知（直播通知/常驻岛）- 根据模式处理
        val alwaysIslandEnabled = prefs.getBoolean(KeyAlwaysIsland, false)
        if (Build.VERSION.SDK_INT >= 36 && alwaysIslandEnabled && currentUid > 0L) {
            scope.launch {
                // 2026-12-19 用户「下播了还在显示直播中」：
                // 原实现在这里**无条件**拿内存里的 lastLiveStatus 重画一次实况通知，
                // 于是「上次看是直播中」会被重新贴回去，即使服务刚刚已经取消过。
                // 现在改成「先查一次真实状态，再按查到的结果画/撤」：
                //  · 查到开播中 → 画直播中
                //  · 查到未开播 → 撤掉实况卡（不再把旧的「直播中」贴回去）
                //  · 查不到（断网） → 只在该状态仍处有效期内才保留，不再无限期续命
                val status = withTimeoutOrNull(8000L) {
                    runCatching {
                        val rid = currentRoomId.takeIf { it > 0L }
                            ?: repo.resolveRoomIdByUid(currentUid)?.also { currentRoomId = it }
                        rid?.let { repo.fetchRoomStatus(uid = currentUid, roomId = it) }
                    }.getOrNull()
                }
                val live = status?.liveStatus
                if (live != null) {
                    lastLiveStatus = live
                    lastLiveStatusConfirmedAtMs = android.os.SystemClock.elapsedRealtime()
                    prefs.edit()
                        .putInt(KeyLastLiveStatus, live)
                        .putLong(KeyLastLiveStatusAt, lastLiveStatusConfirmedAtMs)
                        .apply()
                    if (live == 1 || live == 2) {
                        // 尝试缓存+网络获取头像
                        var avatar = resolveAvatarBitmapCached(currentUid)
                        if (avatar == null) {
                            avatar = withTimeoutOrNull(3000L) { resolveAvatarBitmap(currentUid) }
                        }
                        postPromotedAlert(
                            roomId = status.roomId,
                            liveStatus = live,
                            title = status.title.orEmpty().trim(),
                            shouldAlert = false
                        )
                    } else {
                        // 已下播 / 轮播结束：撤回实况，避免继续显示旧的「直播中」
                        runCatching {
                            NotificationManagerCompat.from(this@BiliLiveMonitorService).cancel(AlertNotificationId)
                        }.getOrNull()
                    }
                } else {
                    val cached = lastLiveStatus
                    val age = if (lastLiveStatusConfirmedAtMs > 0L) {
                        android.os.SystemClock.elapsedRealtime() - lastLiveStatusConfirmedAtMs
                    } else {
                        Long.MAX_VALUE
                    }
                    if (cached != null && age in 0..staleStatusThresholdMs()) {
                        var avatar = resolveAvatarBitmapCached(currentUid)
                        if (avatar == null) {
                            avatar = withTimeoutOrNull(3000L) { resolveAvatarBitmap(currentUid) }
                        }
                        postPromotedAlert(
                            roomId = currentRoomId.takeIf { it > 0L } ?: 0L,
                            liveStatus = cached,
                            title = "",
                            shouldAlert = false
                        )
                    }
                }
            }
        }
    }

    private fun updateOngoingForegroundIfNeeded(force: Boolean = false) {
        if (currentUid <= 0L) return
        val changed = lastOngoingUid != currentUid || lastOngoingIntervalMs != intervalMs
        if (!force && !changed) return

        val notification = buildOngoingNotification()
        runCatching { startForeground(OngoingNotificationId, notification) }.getOrNull()
        lastOngoingUid = currentUid
        lastOngoingIntervalMs = intervalMs
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(NotificationManager::class.java) ?: return

        val ongoing = NotificationChannel(
            ChannelOngoing,
            "直播监听",
            NotificationManager.IMPORTANCE_MIN
        )
        ongoing.setShowBadge(false)
        nm.createNotificationChannel(ongoing)

        val alert = NotificationChannel(
            ChannelAlert,
            "直播通知",
            NotificationManager.IMPORTANCE_HIGH
        )
        nm.createNotificationChannel(alert)
    }

    private fun buildOngoingNotification(): android.app.Notification {
        // 强效通知：只负责保活，固定文案"直播监听中"
        val text = "UID $currentUid · " +
            tr(
                "每 ${intervalMs / 1000}s 检测一次",
                ja = "${intervalMs / 1000}秒ごとに確認",
                en = "checks every ${intervalMs / 1000}s",
                hk = "每 ${intervalMs / 1000}s 檢測一次",
            )

        val builder =
            NotificationCompat.Builder(this, ChannelOngoing)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(tr("直播监听中", ja = "配信監視中", en = "Monitoring", hk = "直播監聽中"))
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(buildOpenLivePending(roomId = currentRoomId.takeIf { it > 0L } ?: 0L, requestCode = 0))

        // 强效通知不需要动态岛，不需要头像

        return builder.build()
    }

    @SuppressLint("MissingPermission")
    private suspend fun postPromotedAlert(roomId: Long, liveStatus: Int, title: String, shouldAlert: Boolean) {
        if (Build.VERSION.SDK_INT < 36) return
        if (!canPostNotifications()) return
        val openPending = buildOpenLivePending(roomId = roomId, requestCode = 1)

        // 获取头像：优先缓存，缓存为空则网络请求（带超时）
        var avatar = resolveAvatarBitmapCached(uid = currentUid)
        if (avatar == null && currentUid > 0L) {
            avatar = withTimeoutOrNull(3000L) { resolveAvatarBitmap(currentUid) }
        }

        val contentTitle =
            when (liveStatus) {
                0 -> tr("未开播", ja = "オフライン", en = "Offline", hk = "未開播")
                1 -> tr("直播中", ja = "配信中", en = "Live", hk = "直播中")
                2 -> tr("轮播中", ja = "ループ再生中", en = "Looping", hk = "輪播中")
                else -> tr("直播状态", ja = "配信状態", en = "Live status", hk = "直播狀態")
            }
        val contentText =
            when (liveStatus) {
                1 -> title.ifBlank { tapToEnterLabel() }
                2 -> tr("轮播中", ja = "ループ再生中", en = "Looping", hk = "輪播中") + " · " + tapToEnterLabel()
                0 -> tr("未开播", ja = "オフライン", en = "Offline", hk = "未開播") + " · " + tapToEnterLabel()
                else -> tapToEnterLabel()
            }

        // 必须使用原生 Notification.Builder 才能调用 setRequestPromotedOngoing
        val builder =
            Notification.Builder(this, ChannelAlert)
                .setContentTitle(contentTitle)
                .setContentText(contentText)
                .setContentIntent(openPending)
                .setOngoing(true)  // 常驻岛模式：通知持续显示
                .setOnlyAlertOnce(!shouldAlert)
                .setWhen(System.currentTimeMillis())  // 更新时间戳强制刷新
                .setShowWhen(true)
        
        // 动态岛收起时左侧显示 smallIcon，需要用头像创建
        if (avatar != null) {
            val smallIconBitmap = createSmallIconBitmap(avatar)
            val icon = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Icon.createWithAdaptiveBitmap(smallIconBitmap)
            } else {
                Icon.createWithBitmap(smallIconBitmap)
            }
            builder.setSmallIcon(icon)
            builder.setLargeIcon(avatar)
        } else {
            builder.setSmallIcon(R.mipmap.ic_launcher_round)
        }
        
        if (shouldAlert) {
            builder.setDefaults(Notification.DEFAULT_ALL)
        }

        // 设置 promoted 标志，让常驻岛显示在动态岛
        builder.extras.putBoolean("android.requestPromotedOngoing", true)
        runCatching {
            val m = builder.javaClass.getMethod("setRequestPromotedOngoing", Boolean::class.javaPrimitiveType)
            m.invoke(builder, true)
        }.getOrNull()

        val notification = builder.build()

        // 使用系统 NotificationManager 确保更新
        val nm = getSystemService(NotificationManager::class.java)
        runCatching { nm?.notify(AlertNotificationId, notification) }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    private suspend fun notifyLiveStarted(roomId: Long, title: String) {
        if (!canPostNotifications()) return
        val openPending = buildOpenLivePending(roomId = roomId, requestCode = 0)

        // 获取缓存的头像
        val avatar = runCatching { resolveAvatarBitmapCached(currentUid) }.getOrNull()

        val nm = NotificationManagerCompat.from(this)
        val contentTitle = tr("直播通知", ja = "配信通知", en = "Live alerts", hk = "直播通知")
        val contentText = if (title.isBlank()) {
            tr("直播间 $roomId 已开播", ja = "配信ルーム $roomId が開始しました", en = "Room $roomId is live", hk = "直播間 $roomId 已開播")
        } else title
        
        val builder = NotificationCompat.Builder(this, ChannelAlert)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
        
        if (avatar != null) {
            builder.setLargeIcon(avatar)
        }
        
        runCatching { nm.notify(AlertNotificationId, builder.build()) }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    private suspend fun notifyLiveStatusChanged(roomId: Long, liveStatus: Int, title: String) {
        if (!canPostNotifications()) return
        val openPending = buildOpenLivePending(roomId = roomId, requestCode = 0)

        // 获取缓存的头像
        val avatar = runCatching { resolveAvatarBitmapCached(currentUid) }.getOrNull()

        val stateStr =
            when (liveStatus) {
                0 -> tr("未开播", ja = "オフライン", en = "Offline", hk = "未開播")
                1 -> tr("直播中", ja = "配信中", en = "Live", hk = "直播中")
                2 -> tr("轮播中", ja = "ループ再生中", en = "Looping", hk = "輪播中")
                else -> tr("未知状态", ja = "不明な状態", en = "Unknown", hk = "未知狀態")
            }
        val contentTitle = tr("直播状态更新", ja = "配信状態の更新", en = "Live status update", hk = "直播狀態更新")
        val contentText =
            when (liveStatus) {
                1 -> title.ifBlank {
                    tr("已开播", ja = "配信開始", en = "Live now", hk = "已開播") + " · " + tapToEnterLabel()
                }
                2 -> tr("轮播中", ja = "ループ再生中", en = "Looping", hk = "輪播中") + " · " + tapToEnterLabel()
                0 -> tr("未开播", ja = "オフライン", en = "Offline", hk = "未開播") + " · " + tapToEnterLabel()
                else -> "$stateStr · " + tapToEnterLabel()
            }

        val builder = NotificationCompat.Builder(this, ChannelAlert)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setSubText("UID $currentUid")
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setOnlyAlertOnce(false)
        
        if (avatar != null) {
            builder.setLargeIcon(avatar)
        }

        runCatching {
            NotificationManagerCompat.from(this).notify(AlertNotificationId, builder.build())
        }.getOrNull()
    }

    private fun buildOpenLivePending(roomId: Long, requestCode: Int): PendingIntent {
        val openIntent =
            Intent(this, BiliLiveOpenProxyActivity::class.java).apply {
                putExtra(BiliLiveOpenProxyActivity.ExtraRoomId, roomId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        return PendingIntent.getActivity(
            this,
            requestCode,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /**
     * 将头像裁剪成正方形并缩放到适合通知小图标的尺寸
     */
    private fun createSmallIconBitmap(source: Bitmap): Bitmap {
        val side = minOf(source.width, source.height).coerceAtLeast(1)
        val x = ((source.width - side) / 2f).toInt().coerceAtLeast(0)
        val y = ((source.height - side) / 2f).toInt().coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(source, x, y, side, side)
        val target = 128
        if (cropped.width == target && cropped.height == target) return cropped
        return Bitmap.createScaledBitmap(cropped, target, target, true)
    }

    /**
     * 只使用缓存获取头像，不执行网络请求
     * 用于后台更新通知时避免网络请求阻塞
     */
    private suspend fun resolveAvatarBitmapCached(uid: Long): Bitmap? {
        if (uid <= 0L) return null
        // 检查内存缓存
        val cached = cachedAvatarBitmap
        if (cached != null && cachedAvatarUid == uid) return cached
        // 检查磁盘缓存（带超时保护）
        val cacheFile = File(cacheDir, "bili_avatar_$uid.bin")
        val diskCached = withTimeoutOrNull(500L) {
            runCatching {
                if (cacheFile.exists() && cacheFile.length() > 0L) {
                    val bytes = withContext(Dispatchers.IO) { cacheFile.readBytes() }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } else null
            }.getOrNull()
        }
        if (diskCached != null) {
            cachedAvatarUid = uid
            cachedAvatarBitmap = diskCached
            return diskCached
        }
        return null
    }

    private suspend fun resolveAvatarBitmap(uid: Long): Bitmap? {
        if (uid <= 0L) return null
        val cached = cachedAvatarBitmap
        if (cached != null && cachedAvatarUid == uid) return cached
        val cacheFile = File(cacheDir, "bili_avatar_$uid.bin")
        val diskCached =
            runCatching {
                if (cacheFile.exists() && cacheFile.length() > 0L) {
                    val bytes = withContext(Dispatchers.IO) { cacheFile.readBytes() }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } else null
            }.getOrNull()
        if (diskCached != null) {
            cachedAvatarUid = uid
            cachedAvatarBitmap = diskCached
            return diskCached
        }
        return try {
            val prefs = getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
            val cachedUrl = prefs.getString(KeyAvatarUrl, null).orEmpty().trim()
            val freshUrl = runCatching { repo.fetchUserAvatarUrl(uid) }.getOrNull().orEmpty().trim()
            val avatarUrl =
                when {
                    freshUrl.isNotBlank() -> {
                        prefs.edit().putString(KeyAvatarUrl, freshUrl).apply()
                        freshUrl
                    }
                    cachedUrl.isNotBlank() -> cachedUrl
                    else -> ""
                }
            if (avatarUrl.isBlank()) return null
            val bitmap =
                withContext(Dispatchers.IO) {
                    val request =
                        Request.Builder()
                            .url(avatarUrl)
                            .get()
                            .header(
                                "User-Agent",
                                "Mozilla/5.0 (Linux; Android; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36"
                            )
                            .header("Accept", "image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
                            .header("Referer", "https://live.bilibili.com/")
                            .header("Origin", "https://live.bilibili.com")
                            .build()
                    httpClient.newCall(request).execute().use { resp ->
                        if (!resp.isSuccessful) return@withContext null
                        val bytes = resp.body?.bytes() ?: return@withContext null
                        runCatching { cacheFile.writeBytes(bytes) }.getOrNull()
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    }
                }
            if (bitmap != null) {
                cachedAvatarUid = uid
                cachedAvatarBitmap = bitmap
            }
            bitmap
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    // 取消独立的 Alert 通知（现在统一使用前台服务通知，此函数主要用于清理旧通知）
    private fun cancelLiveUpdateOngoing() {
        if (Build.VERSION.SDK_INT < 36) return
        NotificationManagerCompat.from(this).cancel(AlertNotificationId)
    }

    private fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT < 33) return true
        return checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }
}

/** 通知副标题里的「点击进入直播间」。 */
private fun tapToEnterLabel(): String =
    tr("点击进入直播间", ja = "タップして配信ルームへ", en = "Tap to enter the live room", hk = "點擊進入直播間")
