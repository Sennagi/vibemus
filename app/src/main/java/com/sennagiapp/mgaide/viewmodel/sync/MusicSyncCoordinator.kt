package com.sennagiapp.mgaide.viewmodel.sync

import com.sennagiapp.mgaide.viewmodel.xiamen.XiamenMarksController
import android.app.Application
import android.content.Context
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.viewmodel.cards.ExchangedCardHistory
import com.sennagiapp.mgaide.viewmodel.CardProfile
import com.sennagiapp.mgaide.viewmodel.MgUserProfile
import com.sennagiapp.mgaide.viewmodel.MusicFavorites
import com.sennagiapp.mgaide.viewmodel.MusicLibraryIndex
import com.sennagiapp.mgaide.viewmodel.MusicPlaybackHistory
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import okhttp3.OkHttpClient

internal interface MusicSyncLocalData {
    val uid: String?
    val profile: MgUserProfile?
    val cardProfile: CardProfile
    fun restoreProfile(profile: MgUserProfile, updatedAt: Long)
    fun restoreCardProfile(profile: CardProfile, updatedAt: Long)
    suspend fun awaitLibraryLoaded()
    suspend fun enrichLibraryAndWait()

}

internal interface AccountSyncActions {
    fun scheduleCloudSync(delayMs: Long = 1500L)
    fun requestSyncNow()
    fun disableCloudSyncNow()
    fun clearPendingAccountSelection()
    fun onProfileChanged(nextUid: String?)
}

internal class MusicSyncCoordinator(
    val app: Application,
    val syncScope: CoroutineScope,
    val cloudSyncMutex: Mutex,
    val logoutEpoch: AtomicLong,
    val cloudHttpClient: OkHttpClient,
    val libraryIndex: MusicLibraryIndex,
    val favorites: MusicFavorites,
    val history: MusicPlaybackHistory,
    val cardHistory: ExchangedCardHistory,
    val xiamen: XiamenMarksController,
    val deviceData: MusicSyncLocalData,
) : AccountSyncActions {
    val mgPrefs = app.getSharedPreferences(PrefsFiles.Auth, Context.MODE_PRIVATE)
    val cloudPrefs = app.getSharedPreferences(PrefsFiles.CloudSync, Context.MODE_PRIVATE)
    val settingsPrefs = app.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

    /**
     * 本机在云端同步文件里的短标识（2026-10-29）。
     * 云端存储是最终一致的：两端交替 PUT 同一个文件会互相覆盖（实测同一秒两端读到不同
     * ETag：手机写完 5093 条，平板立刻用 5080 条覆盖，双方永远只看到自己那一版）。
     * 改为每台设备只写自己的 mgaide.sync_<uid>_<dev>.json，读取时合并目录里同账号的
     * 所有设备文件 —— 文件只增不覆盖，并集才补得齐。
     */
    val deviceSyncToken: String by lazy {
        val raw = runCatching {
            android.provider.Settings.Secure.getString(
                app.contentResolver,
                android.provider.Settings.Secure.ANDROID_ID
            )
        }.getOrNull().orEmpty()
        if (raw.isBlank()) "dev" else raw.takeLast(6).lowercase(Locale.ROOT)
    }

    private var cloudSyncDebounceJob: Job? = null
    private var manualCloudSyncJob: Job? = null
    private var lastAutoSyncRequestAt: Long = 0L
    private val _syncEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val syncEvents: SharedFlow<String> = _syncEvents.asSharedFlow()

    fun emitSyncEvent(message: String) {
        val m = message.trim()
        if (m.isBlank()) return
        cloudPrefs.edit()
            .putString("last_sync_event", m)
            .putLong("last_sync_event_at", System.currentTimeMillis())
            .apply()
        _syncEvents.tryEmit(m)
    }

    /**
     * 发一个同步里程碑（2026-12-08）。
     *
     * 同步的终态一律走这个重载，不要手写字符串 —— 那颗灯的状态判定以前靠
     * 子串匹配，手写文案少一个字就永远停在「同步中」。文案集中在 [SyncMilestone]，
     * UI 侧按枚举上灯，不再猜字。
     */
    fun emitSyncEvent(milestone: SyncMilestone) {
        cloudPrefs.edit()
            .putString("last_sync_event", milestone.message)
            .putString("last_sync_milestone", milestone.name)
            .putLong("last_sync_event_at", System.currentTimeMillis())
            .apply()
        _syncEvents.tryEmit(milestone.message)
    }

    var homeCardSendJob: Job? = null
    // 音频页设置云同步：监听 mgaide_prefs 中 8 个同步 key 的本地变更（init 中注册，onCleared 注销）
    private var audioSettingsPrefsListener: android.content.SharedPreferences.OnSharedPreferenceChangeListener? = null
    // 注：原 `applyingRemoteAudioSettings`（volatile 布尔）已删除 —— 它压不住回声，
    // 因为 SharedPreferences 监听器是异步派发的，标志早被 finally 复位。
    // 现在改由 MusicSyncSections 的「已同步值快照」按内容判定，见 onSyncedSettingChanged。
    // 「我的」页小部件布局 / 小镇助手交易记录：本机一改动就防抖调度一次云同步。
    // 官方同步没有周期轮询，不主动调度的话，刚拖好的位置 / 刚记的一笔账
    // 要等下次进音乐收藏详情页或手动点同步才传得出去。
    private var mineWidgetLayoutPrefsListener: android.content.SharedPreferences.OnSharedPreferenceChangeListener? = null
    private var townTransferPrefsListener: android.content.SharedPreferences.OnSharedPreferenceChangeListener? = null
    /**
     * 本机有改动 → 防抖调度一次云同步。
     *
     * ## 三条约束（2026-12-08 加后两条）
     *
     * 1. 防抖：连续改动只跑最后一次（[delayMs] 默认 1.5s）；
     * 2. **退避**：上一轮失败且还没到允许重试的时刻，本次延时被抬到那个时刻
     *    ——否则用户不停改设置就会把失败请求打成 1.5s 一轮，服务端还挂着时纯属打自己；
     * 3. **欠推标记**：进 prefs，进程被杀也能在下次启动续上（见 [startBackendObserver]）。
     *
     * 手动同步（[requestSyncNow]）**不受退避限制** —— 用户点了就该立刻试。
     */
    override fun scheduleCloudSync(delayMs: Long) {
        CloudSyncBackoff.markDirty(cloudPrefs)
        val backoff = CloudSyncBackoff.delayUntilAllowed(cloudPrefs)
        val effectiveDelay = maxOf(delayMs, backoff)
        if (backoff > 0L) {
            android.util.Log.i("MgaideSync", "退避中：${backoff}ms 后才允许重试")
        }
        cloudSyncDebounceJob?.cancel()
        cloudSyncDebounceJob = syncScope.launch(Dispatchers.Default) {
            delay(effectiveDelay)
            launchCloudSyncAndReschedule()
        }
    }

    override fun requestSyncNow() {
        manualCloudSyncJob?.cancel()
        manualCloudSyncJob = syncScope.launch(Dispatchers.Default) {
            launchCloudSyncAndReschedule()
        }
    }

    /**
     * 跑一次同步，并按结局决定「要不要退避重排」（2026-12-08）。
     *
     * 旧实现跑完就结束：失败时本机改动留在本地，但没有任何机制记得
     * 「它还欠推一次」。地铁里改的设置，出站后可能一整天都传不上去。
     */
    private suspend fun launchCloudSyncAndReschedule() {
        val outcome = runCatching { runCloudSync() }
            .getOrElse { e ->
                android.util.Log.w("MgaideSync", "同步异常: ${e.message}")
                com.sennagiapp.mgaide.data.local.CrashLogHelper.trace(
                    "sync", "exception", "${e.javaClass.simpleName}: ${e.message}"
                )
                // 异常不会走到 runCloudSync 内部的任何 emit，这里必须补一句 ——
                // 否则界面上「同步中」的灯会一直转到用户杀掉 App。
                emitSyncEvent(SyncMilestone.FAILED_EXCEPTION)
                CloudSyncOutcome.FAILED
            }
        when (outcome) {
            CloudSyncOutcome.PUSHED -> {
                CloudSyncBackoff.recordSuccess(cloudPrefs)
                com.sennagiapp.mgaide.data.local.CrashLogHelper.trace("sync", "pushed")
            }

            CloudSyncOutcome.UP_TO_DATE -> {
                // 没有东西要推，欠推标记可以清了；但退避计数留着 ——
                // 那几次失败是真实发生过的连接问题，不该被「这轮恰好无事可推」抹掉。
                CloudSyncBackoff.clearPending(cloudPrefs)
            }

            CloudSyncOutcome.FAILED -> {
                val wait = CloudSyncBackoff.recordFailure(cloudPrefs)
                android.util.Log.w(
                    "MgaideSync",
                    "同步失败，${wait}ms 后重试（第 ${CloudSyncBackoff.retryCount(cloudPrefs)} 次）"
                )
                com.sennagiapp.mgaide.data.local.CrashLogHelper.trace(
                    "sync", "failed",
                    "retry=${CloudSyncBackoff.retryCount(cloudPrefs)} wait=${wait}ms backend=${readSyncBackend(cloudPrefs)}"
                )
                cloudSyncDebounceJob?.cancel()
                cloudSyncDebounceJob = syncScope.launch(Dispatchers.Default) {
                    delay(wait)
                    launchCloudSyncAndReschedule()
                }
            }

            CloudSyncOutcome.DEFERRED -> {
                // 停机维护期间不上传：保留欠推标记、不计失败，到维护截止时刻后自动再排一次。
                val until = CloudEndpoint.currentPolicy().maintenanceUntilMs
                val now = System.currentTimeMillis()
                val wait = if (until != null && until > now) {
                    (until - now + 2_000L).coerceAtLeast(5_000L)
                } else {
                    60_000L
                }
                cloudSyncDebounceJob?.cancel()
                cloudSyncDebounceJob = syncScope.launch(Dispatchers.Default) {
                    delay(wait)
                    launchCloudSyncAndReschedule()
                }
            }

            CloudSyncOutcome.NOT_APPLICABLE -> {
                // 没登录 / 管理员账号 / 同步已关：一个请求都没发，什么都不会 emit。
                // 手动点过同步的话，灯此刻正停在「同步中」，同样要给它一个终态。
                //
                // ⚠️ 这里两句都**必须含 token 表里的词**（失败 / 已同步 等），
                // 否则 syncPillStateFromSyncEvent 返回 null，灯继续卡在「同步中」——
                // 我第一版写的「同步未开启」就踩了这个坑。
                emitSyncEvent(
                    if (readSyncBackend(cloudPrefs) == SYNC_BACKEND_NONE) SyncMilestone.DISABLED
                    else SyncMilestone.FAILED_NO_ACCOUNT
                )
            }
        }
    }

    fun requestSyncIfStale(minIntervalMs: Long = 60_000L) {
        val now = System.currentTimeMillis()
        if (now - lastAutoSyncRequestAt < minIntervalMs) return
        lastAutoSyncRequestAt = now
        requestSyncNow()
    }

    /**
     * 只结束**本次会话**的同步，不改用户的同步开关。
     *
     * 2026-12-08：原先这里会把 `sync_backend` 写成 `none`，而登出流程
     * （[com.sennagiapp.mgaide.viewmodel.account.MusicAccountSession.mgLogout]）
     * 无条件调它 —— 于是「退出登录」被记成「用户主动关闭同步」，
     * 重新登录后读到 `none` 仍然一次都不同步。
     *
     * 「关闭同步」是设置页 [SettingsAccountScreen] 里选「单独使用」的语义，
     * 由那边显式写 prefs，不归登出管。
     */
    override fun disableCloudSyncNow() {
        logoutEpoch.incrementAndGet()
        // 会话级 token 必须跟着登出一起清掉：否则换号登录后会拿上一个账号的
        // token 去请求，服务端按 token 反查 uid，equal 于读写别人的数据。
        com.sennagiapp.mgaide.viewmodel.sync.CloudAuth.clear(cloudPrefs)
        cloudSyncDebounceJob?.cancel()
        cloudSyncDebounceJob = null
        manualCloudSyncJob?.cancel()
        manualCloudSyncJob = null
    }

    fun observeSettings(onDonationNoticeChanged: (Boolean) -> Unit) {
        // 设置项云同步：SYNCED_SETTINGS_KEYS 的本地变更 → 更新该 key 时间戳 → 防抖调度云同步
        run {
            val prefs = app.getSharedPreferences(PrefsFiles.Settings, android.content.Context.MODE_PRIVATE)
            audioSettingsPrefsListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
                if (key == null || !isSyncedSettingsKey(key)) return@OnSharedPreferenceChangeListener
                // 打赏须知：本机同意或云同步写入后，都要把状态流同步过来（UI 据此决定是否还弹须知）
                if (key == "donation_notice_agreed") {
                    onDonationNoticeChanged(p.getBoolean(key, false))
                }
                // ── 回声抑制（2026-12-08 审查重写）──
                //
                // 旧实现靠 `applyingRemoteAudioSettings` 这个 volatile 布尔把写入包起来，
                // 但 SharedPreferences 的监听器**不是**在 apply() 内同步调用的 ——
                // 它被派发到主线程消息队列，等它跑起来时 finally 早就把标志复位了。
                // 于是「云端采纳的值」被当成本机改动 → bump 出 now 的时间戳 →
                // 下一轮反而用它去覆盖别的设备，两台设备来回抖。
                //
                // 现在改比内容：`onSyncedSettingChanged` 拿当前值与「已同步快照」比对，
                // 相等就是回声，直接返回 false。没有时间窗，不受派发时机影响。
                if (!onSyncedSettingChanged(key)) return@OnSharedPreferenceChangeListener
                bumpAudioSettingsTimestamp(key)
                scheduleCloudSync()
            }.also { prefs.registerOnSharedPreferenceChangeListener(it) }
        }
        // 「我的」页小部件布局：只认布局时间戳这一个 key。本机增删/拖动时
        // saveMineTabWidgets / saveMineWidgetOrder 会写它；同步导入回写传
        // touchLayoutUpdatedAt = false 不写它，所以天然没有「导入 → 调度 → 再导入」的回声。
        run {
            val prefs = app.getSharedPreferences(PrefsFiles.Settings, android.content.Context.MODE_PRIVATE)
            mineWidgetLayoutPrefsListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key != "mine_widget_layout_updated_at") return@OnSharedPreferenceChangeListener
                scheduleCloudSync()
            }.also { prefs.registerOnSharedPreferenceChangeListener(it) }
        }
        // 小镇助手「近期交易」：这份 prefs 只有本机 append / 同步 mergeRemote 两个写入方，
        // 后者最多额外触发一次防抖同步（那次 shouldPush 为 false，不会再写盘）。
        run {
            val prefs = app.getSharedPreferences(PrefsFiles.TownTransferHistory, android.content.Context.MODE_PRIVATE)
            townTransferPrefsListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == null) return@OnSharedPreferenceChangeListener
                scheduleCloudSync()
            }.also { prefs.registerOnSharedPreferenceChangeListener(it) }
        }
    }

    fun startBackendObserver() {
        // 官方同步没有启动预热：同步由账号态变化和本机改动触发（见 scheduleCloudSync）。
        // 保留这个入口是为了让启动路径不需要判断「当前是哪种同步方式」。
        //
        // 2026-12-08 补：上次进程退出时如果还欠着一次推送（prefs 里的 pending 标记），
        // 这里立刻续传。没有这一条，地铁里改完设置杀掉 App，改动要等下次本机再动
        // 或者用户手动点同步才传得出去。
        val pending = CloudSyncBackoff.isPending(cloudPrefs)
        if (!pending) return
        val age = System.currentTimeMillis() - CloudSyncBackoff.pendingSince(cloudPrefs)
        android.util.Log.i("MgaideSync", "续传上次未完成的同步（已欠推 ${age / 1000}s）")
        scheduleCloudSync(delayMs = 3_000L)
    }

    override fun clearPendingAccountSelection() = Unit

    override fun onProfileChanged(nextUid: String?) {
        if (!nextUid.isNullOrBlank()) requestSyncNow()
    }

    fun close() {
        runCatching {
            townTransferPrefsListener?.let {
                app.getSharedPreferences(PrefsFiles.TownTransferHistory, android.content.Context.MODE_PRIVATE)
                    .unregisterOnSharedPreferenceChangeListener(it)
            }
        }
        townTransferPrefsListener = null
        runCatching {
            mineWidgetLayoutPrefsListener?.let {
                app.getSharedPreferences(PrefsFiles.Settings, android.content.Context.MODE_PRIVATE)
                    .unregisterOnSharedPreferenceChangeListener(it)
            }
        }
        mineWidgetLayoutPrefsListener = null
        runCatching {
            audioSettingsPrefsListener?.let {
                app.getSharedPreferences(PrefsFiles.Settings, android.content.Context.MODE_PRIVATE)
                    .unregisterOnSharedPreferenceChangeListener(it)
            }
        }
        audioSettingsPrefsListener = null
        runCatching { homeCardSendJob?.cancel() }
        homeCardSendJob = null
    }

}
