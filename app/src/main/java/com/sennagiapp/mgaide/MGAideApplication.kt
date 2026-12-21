package com.sennagiapp.mgaide

import android.app.Activity
import android.app.Application.ActivityLifecycleCallbacks
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.ImageDecoderDecoder
import coil.disk.DiskCache
import com.sennagiapp.mgaide.data.local.CacheMigrator
import com.sennagiapp.mgaide.receiver.PowerConnectionReceiver
import com.sennagiapp.mgaide.ui.components.updateMgCurrentActivity
import com.sennagiapp.mgaide.update.tryContinuePendingApkInstall
import coil.imageLoader
import coil.memory.MemoryCache
import com.sennagiapp.mgaide.service.BiliLiveMonitorService
import com.sennagiapp.mgaide.service.FloatingLyricsService
import com.sennagiapp.mgaide.service.RadarService
import com.sennagiapp.mgaide.data.radar.RadarPrefs
import com.sennagiapp.mgaide.utils.TownAssistantShortcut
import com.sennagiapp.mgaide.utils.ScreenProbe
import com.sennagiapp.mgaide.viewmodel.MgUserProfile
import com.sennagiapp.mgaide.mcp.McpService
import com.google.gson.Gson
import com.sennagiapp.mgaide.data.model.parseWebCardManifestWithRawByIdOrNull
import com.sennagiapp.mgaide.data.repository.WebCardManifestRepository
import com.sennagiapp.mgaide.webcard.WebCardStore
import com.sennagiapp.mgaide.webcard.WebCardDefaults
import com.sennagiapp.mgaide.ui.mine.WebCardPreCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.network.AppHttp

/**
 * 「首帧之后」到「恢复后台能力」之间再留的余量，见 [MGAideApplication.restoreBackgroundServices]。
 *
 * 400ms 这个值原先刚好落在"首帧画完、用户刚开始看界面"的窗口里：五个服务的
 * onCreate/onStartCommand 都要回到主线程跑（雷达还要起 BLE 扫描 + 建通知通道），
 * 于是启动动画/首屏滑动的第一下就被它们撞掉 —— 用户口径就是"冷启动时总会卡那么一下"。
 * 拉到 2s：这几个能力全是后台常驻型（直播监控、MCP、悬浮歌词、雷达），晚 1.6s 无人感知，
 * 但那一刻用户已经不在"等启动"的状态里了。
 */
private const val BACKGROUND_RESTORE_DELAY_MS = 2000L

/** 与 [ScreenProbe] 共用同一个 logcat tag：`adb logcat -s MGAideScreen` 能一次收全。 */
private const val TAG_SCREEN = "MGAideScreen"

class MGAideApplication : Application(), ImageLoaderFactory {

    /** 应用是否处于前台（任意 Activity 可见）；雷达后台通知的判定依据 */
    var isAppForeground: Boolean = true
        private set

    private var startedActivityCount = 0
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    // Shared MusicViewModel for cross-Activity state sharing (e.g., download progress)
    val sharedMusicViewModel: com.sennagiapp.mgaide.viewmodel.MusicViewModel by lazy {
        com.sennagiapp.mgaide.viewmodel.MusicViewModel(this@MGAideApplication)
    }

    companion object {
        lateinit var instance: MGAideApplication
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        // 一次性迁移：旧内置预置账号全部自动退出（须早于任何会话读取）
        runCatching {
            com.sennagiapp.mgaide.viewmodel.account.forceLogoutLegacyPresetIfNeeded(this)
        }
        // 一次性迁移：雷达通知样式强制回落普通通知（用户下次手选实况通知再生效）
        runCatching {
            RadarPrefs.resetNotificationStyleToNormalOnce(this)
        }
        com.sennagiapp.mgaide.data.network.TownGatewayClient.init(this)
        // 云同步换 token 前也要过安装包校验（加固 2026-12-16），这里注入 Application 上下文
        com.sennagiapp.mgaide.viewmodel.sync.CloudAuth.setContext(this)

        // 日志录制的崩溃兜底：只注册 UncaughtExceptionHandler，不碰磁盘，
        // 上次中断的录制恢复丢在它自己的后台线程里，不占启动路径。
        runCatching { com.sennagiapp.mgaide.data.local.CrashLogHelper.install(this) }
        com.sennagiapp.mgaide.data.local.CrashLogHelper.trace("app", "cold_start", "sdk=${Build.VERSION.SDK_INT}")

        // 年度总结「今年启动次数」+1（2026-12-06 用户「今年你启动了 xx 次」）。
        // 只数进程冷启动——热启动回前台在用户的感知里不算「打开一次」。
        runCatching {
            com.sennagiapp.mgaide.data.history.AnnualReviewGate.recordLaunch(this)
        }

        // 云端服务端地址：上次解析到的优先于 APK 里编的兜底值。
        // 只灌缓存（同步、纯本地），真正的网盘拉取在同步流程里做 —— 启动不该等网络。
        runCatching {
            val prefs = getSharedPreferences(
                com.sennagiapp.mgaide.data.local.PrefsFiles.CloudSync,
                Context.MODE_PRIVATE
            )
            com.sennagiapp.mgaide.viewmodel.sync.CloudEndpoint.seedFromCache(
                prefs.getString(com.sennagiapp.mgaide.viewmodel.sync.CloudEndpoint.PREF_HOST, null)
            )
            // 停机维护 / 强制升级策略也先灌缓存：首帧即按上次策略显示
            com.sennagiapp.mgaide.viewmodel.sync.CloudEndpoint.seedPolicyFromCache(prefs)
            // 后台周期同步（2026-12-08）：App 不在前台时靠它兜底拉取另一台设备的改动。
            // 幂等，每次启动调一次即可 —— 用户中途改了「仅 WiFi」或开关，
            // 下次启动由这里按新设置重建约束。
            com.sennagiapp.mgaide.viewmodel.sync.CloudSyncWorker.reconcile(this, prefs)
        }

        // 上次进程停在播放界面演示态（样式被临时重置为默认）：还原本地自定义并关闭演示。
        // 用户口径：重新打开时直接关闭演示，不恢复演示态（2026-11-10）。
        runCatching {
            com.sennagiapp.mgaide.ui.settings.restorePlaybackDemoStyleIfNeeded(this)
        }

        // 动态注册电源广播接收器（Android 8.0+ 禁止静态注册隐式广播）
        val powerFilter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(PowerConnectionReceiver(), powerFilter, Context.RECEIVER_EXPORTED)
        } else {
            registerReceiver(PowerConnectionReceiver(), powerFilter)
        }

        // ── 后台能力恢复挪出首帧（2026-10-26 冷启动排查）──
        // 这段加起来是 5 次 prefs XML 全量读 + 一次 Gson 解析 + 4 个前台服务的启动，
        // 而服务的 onCreate/onStartCommand 跑在本进程主线程（雷达还要起 BLE 扫描、
        // 建通知通道），原先全压在 Application.onCreate 里 = 首帧前的主线程阻塞。
        // 现在延后几百毫秒到 IO 线程恢复：用户感知不到差别，首帧不再等它们。
        appScope.launch(com.sennagiapp.mgaide.data.local.AppDispatchers.Background) {
            delay(BACKGROUND_RESTORE_DELAY_MS)
            runCatching { restoreBackgroundServices() }
        }

        // ── 云端地址探测（2026-12-10）──
        //
        // 「云端 ip 没填 → 停机维护中」这条提示不能只挂在同步流程里：未登录 / 关了同步的
        // 用户一次同步都不会跑，维护状态就永远探测不到。这里在启动后独立拉一次配置。
        //
        // 放在首帧之后（[BACKGROUND_RESTORE_DELAY_MS] 同样的理由：拉配置要走网络，
        // 不能跟首屏渲染抢），且 **force = true** 忽略 TTL —— 冷启动是用户对
        // 「现在到底是不是维护中」最敏感的时刻，TTL 内的旧结果不够新。
        appScope.launch(com.sennagiapp.mgaide.data.local.AppDispatchers.Background) {
            delay(BACKGROUND_RESTORE_DELAY_MS)
            runCatching {
                val prefs = getSharedPreferences(PrefsFiles.CloudSync, MODE_PRIVATE)
                com.sennagiapp.mgaide.viewmodel.sync.CloudEndpoint.refresh(prefs, force = true)
            }
            // 预置账号外置：后台刷新远端 DevU.json 缓存（登录时读缓存，失败回退旧缓存）
            runCatching {
                com.sennagiapp.mgaide.data.account.PresetAccounts.refresh(this@MGAideApplication)
            }
            // 远端预置账号头像可能已更新：已登录的预置账号同步一次本地头像（2026-12-18）
            runCatching {
                sharedMusicViewModel.alignPresetAvatarFromCache()
            }
        }

        // 桌面快捷方式存的是图标快照，换图标后要主动推一次才会刷新
        appScope.launch {
            runCatching { TownAssistantShortcut.refreshPinnedIconIfNeeded(this@MGAideApplication) }
        }

        // 屏幕取证：启动打一次，之后听 Display 增删/变化。
        // 背屏（小米 17 Pro / 18 Pro 的妙享背屏）是 displayId=1 的独立 Display，
        // 随折叠/翻转动态增删 —— 只在启动打一次会漏掉「背屏刚亮起」这个关键时刻。
        // 过滤：adb logcat -s MGAideScreen
        runCatching { ScreenProbe.dump(this, "app-onCreate") }
        registerDisplayProbe()

        registerActivityLifecycleCallbacks(
            object : ActivityLifecycleCallbacks {
                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

                override fun onActivityStarted(activity: Activity) {
                    val firstStart = startedActivityCount == 0
                    startedActivityCount++
                    isAppForeground = true
                    // 2026-12-19 用户「直播监听实况通知下播了还显示」：回到应用时立刻让
                    // 直播监听的实况卡重查一次状态，别等下一个轮询周期（5s）或网络失败兜底。
                    if (firstStart) requestLiveMonitorRefresh()
                }

                override fun onActivityResumed(activity: Activity) {
                    updateMgCurrentActivity(activity)
                    tryContinuePendingApkInstall(activity)
                }

                override fun onActivityPaused(activity: Activity) = Unit

                override fun onActivityStopped(activity: Activity) {
                    startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
                    if (startedActivityCount == 0) isAppForeground = false
                }

                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

                override fun onActivityDestroyed(activity: Activity) = Unit
            }
        )

        // SharedPreferences 首次打开会把整份 XML 交给自己的线程解析，而**第一次 getString
        // 会阻塞等解析完** —— 首帧窗口里 MusicViewModel / MGAideTheme / HomeScreen 会依次
        // 首次触碰下面这几份，谁先摸到谁在主线程上等。
        // 这里先把它们"点"一遍（getSharedPreferences 只是启动异步加载、不阻塞），
        // 解析与后续启动流程并行，等主线程真要读时基本已经在内存里了。
        // 名单本身在 PrefsFiles.StartupWarmup 里，这里不再重写一遍字面量
        PrefsFiles.StartupWarmup.forEach { name ->
            runCatching { getSharedPreferences(name, MODE_PRIVATE) }
        }

        // Coil 的 ImageLoader 是**懒建单例**（见 newImageLoader）：首次取图时才 build，
        // 而 build 里的 `DiskCache.Builder().build()` 要初始化磁盘 journal（同步 I/O），
        // MemoryCache 也要按比例算预算。首页 hero 的 AsyncImage 恰好在**首帧组合期**发起
        // 第一个请求 ⇒ 这份磁盘 I/O 以前就落在首帧上。
        // 先在 IO 线程把它建好：首帧只需命中缓存并发出请求（真正的解码本来就在 IO）。
        appScope.launch {
            runCatching { imageLoader }
        }

        // Warm up and sync web-card manifests at app start so previews are up-to-date.
        // ⚠️ 低优先级：这是启动期的一串网络往返 + Gson 解析，原先跑在 Dispatchers.IO
        //（THREAD_PRIORITY_DEFAULT，与 UI 渲染同档）。冷启动前 2 秒它和曲库/冷数据/同步
        // 一起抢 8 核，用户滑动时渲染线程只能排队 —— 换成 Background 后只在 CPU 有空时跑。
        appScope.launch(com.sennagiapp.mgaide.data.local.AppDispatchers.Background) {
            val context = this@MGAideApplication
            val repo = WebCardManifestRepository(context)
            val gson = AppJson.gson
            val ids = WebCardStore.getUnlockedCardIdsSuspend(context)
            for (id in ids) {
                val url = WebCardStore.getStoredManifestUrlByIdSuspend(context, id)
                    ?: WebCardStore.getStoredManifestUrlSuspend(context, 3)
                    ?: WebCardDefaults.DefaultManifestUrl
                val fetched = runCatching { repo.fetchManifest(url) }.getOrNull()
                val raw = fetched?.rawJson
                val picked = parseWebCardManifestWithRawByIdOrNull(raw, gson, id)
                val pickedRaw = picked?.second?.trim().orEmpty()
                if (pickedRaw.isBlank()) continue
                val storedRaw = WebCardStore.getStoredManifestJsonByIdSuspend(context, id)?.trim().orEmpty()
                if (storedRaw != pickedRaw) {
                    WebCardStore.setManifestJsonByIdSuspend(context, id, pickedRaw)
                }
            }
        }

        // 预缓存云端所有卡面图片（背景图 + 图层），使交换/兑换/记录等所有
        // 展示卡面的页面即使尚未解锁也能秒加载。仅下载尚未缓存的图片，重复启动开销极小。
        // ⚠️ 同样降优先级：下载 + 解码在冷启动窗口里与首屏渲染抢核。
        appScope.launch(com.sennagiapp.mgaide.data.local.AppDispatchers.Background) {
            runCatching { WebCardPreCache.preCacheAllCardImages(this@MGAideApplication) }
        }
    }


    /**
     * 冷启动后（首帧之后）恢复各后台能力：缓存迁移续跑 + 四个前台服务。
     *
     * 全部是 prefs 读 + 服务启动，放主线程只会拖慢首帧；服务本身在主线程跑，
     * 这里只是把"什么时候开始跑"从 onCreate 推到首帧之后。
     */
    private fun restoreBackgroundServices() {
        // 上次换缓存位置被打断（进程被杀/失败）就接着搬；没有待搬运目标时是一次空调用。
        // 放在这里而不是页面里：用户可能根本不会再进那个设置页。
        runCatching { CacheMigrator.start(this) }

        // 一次性迁移：歌词居中开关回到默认「关」（2026-10-30 用户口径）。
        // 和上面的缓存续跑一样放这儿 —— 只写一次 prefs，没必要占用首帧。
        runCatching {
            com.sennagiapp.mgaide.ui.settings.migrateLyricsCenterAlignedDefaultOff(this)
        }.getOrNull()

        runCatching {
            val prefs = getSharedPreferences(BiliLiveMonitorService.PrefsName, MODE_PRIVATE)
            // Migration: older versions used KeyServiceRunning as the user toggle.
            val enabled =
                prefs.getBoolean(BiliLiveMonitorService.KeyMonitorEnabled, false) ||
                    prefs.getBoolean(BiliLiveMonitorService.KeyServiceRunning, false)
            if (enabled && !prefs.getBoolean(BiliLiveMonitorService.KeyMonitorEnabled, false)) {
                prefs.edit().putBoolean(BiliLiveMonitorService.KeyMonitorEnabled, true).apply()
            }
            if (enabled) {
                val uid =
                    prefs.getString(BiliLiveMonitorService.KeyUid, null)
                        .orEmpty()
                        .trim()
                        .toLongOrNull()
                        ?: 0L
                if (uid > 0L) {
                    val interval = prefs.getLong(BiliLiveMonitorService.KeyIntervalMs, 5000L)
                    BiliLiveMonitorService.start(context = this, uid = uid, intervalMs = interval)
                }
            }
        }.getOrNull()

        runCatching {
            val mcpPrefs = getSharedPreferences(PrefsFiles.McpSettings, MODE_PRIVATE)
            if (mcpPrefs.getBoolean("mcp_enabled", false)) {
                McpService.start(this)
            }
        }.getOrNull()

        // 悬浮歌词：开关已开启则恢复悬浮窗服务（内部含权限与启动失败保护）
        runCatching {
            val prefs = getSharedPreferences(PrefsFiles.Settings, MODE_PRIVATE)
            if (prefs.getBoolean(FloatingLyricsService.KeyEnabled, false)) {
                FloatingLyricsService.start(this)
            }
        }.getOrNull()

        // 持续雷达：开关开启则恢复前台服务。uid 用登录账号，未登录用本机匿名 uid
        //（首次自动生成并持久化），保证冷启动不进雷达页也能被附近用户发现
        runCatching {
            if (RadarPrefs.isPersistent(this)) {
                val profileJson = getSharedPreferences(PrefsFiles.Auth, MODE_PRIVATE)
                    .getString("mg_profile", null)
                val profile = profileJson?.let {
                    runCatching { AppJson.gson.fromJson(it, MgUserProfile::class.java) }.getOrNull()
                }
                val uid = profile?.uid?.takeIf { it.isNotBlank() } ?: RadarPrefs.resolveRadarUid(this)
                val name = profile?.username
                RadarService.start(
                    this,
                    uid,
                    name,
                    uid == "Dev000" || name == "管理员"
                )
            }
        }.getOrNull()
    }

    /**
     * 应用回到前台时，若直播监听处于开启状态，让服务立刻重查一次状态并刷新实况通知。
     *
     * 只在 `KeyMonitorEnabled` 为真时发：否则每次回到前台都会把服务拉起来。
     */
    private fun requestLiveMonitorRefresh() {
        runCatching {
            val prefs = getSharedPreferences(BiliLiveMonitorService.PrefsName, MODE_PRIVATE)
            val enabled = prefs.getBoolean(BiliLiveMonitorService.KeyMonitorEnabled, false) ||
                prefs.getBoolean(BiliLiveMonitorService.KeyServiceRunning, false)
            if (enabled) {
                BiliLiveMonitorService.updateOngoingNotification(this)
            }
        }.getOrNull()
    }

    /**
     * 屏幕取证：启动后（首帧之后）打印一次，并常驻一个 DisplayListener。
     *
     * 放首帧之后：`getRealMetrics` 要走 DisplayManager 的 binder 往返，没必要卡启动。
     * 常驻监听：背屏亮起/熄灭对应 Display 的 add/remove，这是唯一能抓到「背屏刚出现」
     * 那一刻的时机（Activity 的 onConfigurationChanged 在背屏变化时不一定触发）。
     */
    private fun registerDisplayProbe() {
        val dm = getSystemService(Context.DISPLAY_SERVICE) as? android.hardware.display.DisplayManager
            ?: return
        val listener = object : android.hardware.display.DisplayManager.DisplayListener {
            override fun onDisplayAdded(displayId: Int) {
                Log.i(TAG_SCREEN, "onDisplayAdded id=$displayId")
                if (displayId == 1) runCatching { ScreenProbe.dump(this@MGAideApplication, "display-added-1") }
            }

            override fun onDisplayRemoved(displayId: Int) {
                Log.i(TAG_SCREEN, "onDisplayRemoved id=$displayId")
            }

            override fun onDisplayChanged(displayId: Int) {
                // 背屏旋转/分辨率变化都走这里。主屏的打点会太吵，只跟 1。
                if (displayId == 1) runCatching { ScreenProbe.dump(this@MGAideApplication, "display-changed-1") }
            }
        }
        // 传 null Handler = 回调走调用线程（Application.onCreate 是主线程，不会跨线程踩 UI）
        runCatching { dm.registerDisplayListener(listener, null) }
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient { AppHttp.client }
            .components {
                add(ImageDecoderDecoder.Factory())
            }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizePercent(0.05) // 5% of disk space
                    .build()
            }
            .crossfade(true) // Enable crossfade globally
            .build()
    }
}
