package com.sennagiapp.mgaide

import android.content.Intent
import android.content.Context
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import android.os.Bundle
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Modifier
import com.sennagiapp.mgaide.ui.home.HomeScreen
import com.sennagiapp.mgaide.ui.onboarding.OnboardingGuide
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.ui.theme.AppThemeStyle
import com.sennagiapp.mgaide.ui.theme.RgbGradientBackdrop
import com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase
import com.sennagiapp.mgaide.ui.theme.rememberThemeStyleState
import com.sennagiapp.mgaide.ui.theme.rememberAdvancedMaterialEnabledState
import com.sennagiapp.mgaide.ui.theme.applyThemeAwareSystemBars
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import com.sennagiapp.mgaide.utils.openBiliLiveRoom
import com.sennagiapp.mgaide.utils.isTownAssistantShortcut
import android.widget.Toast
import com.sennagiapp.mgaide.data.local.PrefsFiles

// 引导页版本号常量
// 格式: 主版本.次版本.修订号 (如 8.3.000)
// 当引导页内容更新时，增加此版本号，用户需要重新完成引导
const val ONBOARDING_VERSION = "8.2.000"
const val QUIZ_VERSION = "8.2.000"

class MainActivity : ComponentActivity() {

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.sennagiapp.mgaide.ui.i18n.AppLanguage.wrap(newBase))
    }

    // 桌面快捷方式入口：冷启动用 launchedFromTownShortcut 决定初始栈，热启动靠 tick 触发导航
    private var launchedFromTownShortcut = false
    private val townShortcutRequest = mutableIntStateOf(0)

    /**
     * 「系统 uiMode 变过了」的失效信号（2026-12-09）。
     *
     * 本 Activity 声明了 `configChanges="…|uiMode"` 自己处理，代价是系统切夜间模式时
     * Compose 的 `LocalConfiguration` 不刷新 —— `isSystemInDarkTheme()` 永远拿到启动
     * 那一刻的值，应用要重启才跟随。这里在 [onConfigurationChanged] 里自增，
     * 经 [com.sennagiapp.mgaide.ui.theme.LocalSystemUiModeTick] 下发给所有读深色的节点。
     */
    private val systemUiModeTick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_MGAide)
        super.onCreate(savedInstanceState)

        launchedFromTownShortcut = intent?.isTownAssistantShortcut() == true

        // 启动时记录设备类型（小屏/大屏，2026-11-06 用户需求）：被标记小屏的默认参数
        // 不变，大屏的播放界面默认（主歌词字号）为 40；消费端读这份标记
        com.sennagiapp.mgaide.ui.settings.recordDeviceType(this)

        // 液态玻璃模式已删除：曾选液态玻璃的用户开屏自动带回 HyperOS3（2026-11-06）
        com.sennagiapp.mgaide.ui.theme.migrateLiquidGlassPreference(this)

        // Edge-to-edge: match hyper_schedule's status bar immersion
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.TRANSPARENT,
                Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        applyThemeAwareSystemBars()

        // 键盘弹出时窗口压缩（EDGE-TO-EDGE 下默认 adjustNothing 会导致 imePadding 失效）
        window.setSoftInputMode(
            android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )

        setContent {
            // 系统 uiMode 失效信号（见 systemUiModeTick）：必须包在**所有**内容之外，
            // 否则背屏模式那条分支拿不到实时深浅。
            CompositionLocalProvider(
                com.sennagiapp.mgaide.ui.theme.LocalSystemUiModeTick provides systemUiModeTick.intValue,
            ) {
            // 背屏模式：窗口被第三方投到 displayId=1 后，可用区只剩约 219×212dp。
            // 主界面那套导航壳在这个尺寸下完全排不下，整屏换成专用的播放界面。
            //
            // 用 if/else 分支而不是提前 return：投屏与回主屏是**双向**的，
            // 两个分支必须是同一层 if 的两侧，Compose 才会在切换时正确销毁旧内容
            //（提前 return 会让两段代码变成不同的执行路径，副作用清不干净）。
            // 强制升级门禁（2026-12-16 ipcha.json「强制升级」）：低于最低版本号时整屏只显示更新页，
            // 不接受返回、不经由任何入口（含小镇助手快捷方式冷/热启动）进入其它页面。
            // 放在最外层：背屏模式与常规主壳都在它之下，策略变化（StateFlow）由 Compose 自动切入。
            val cloudPolicy by com.sennagiapp.mgaide.viewmodel.sync.CloudEndpoint.policy
                .collectAsStateWithLifecycle()
            if (com.sennagiapp.mgaide.viewmodel.sync.CloudEndpoint.requiresForceUpdate(policy = cloudPolicy)) {
                ForceUpdateContent()
            } else if (com.sennagiapp.mgaide.ui.rear.RearModeSpec.isActive()) {
                RearModeContent()
            } else {
                MainScreenContent()
            }
            }
        }
        if (!com.sennagiapp.mgaide.viewmodel.sync.CloudEndpoint.requiresForceUpdate()) {
            handleOpenLiveIntent(intent)
        }
        // Handle timer shutdown trigger from TimerShutdownReceiver
        if (intent?.getBooleanExtra("timer_shutdown_trigger", false) == true) {
            finishAndRemoveTask()
        }
    }

    /**
     * 2026-12-05 用户「从横屏恢复到竖屏时，Nexio 连底弹窗有概率变窄」：
     * 本 Activity 自己处理旋转（configChanges），应用内强制方向（媒体查看器的方向锁）
     * 转一圈回来后，系统有概率**不再向 View 树重发 WindowInsets** ——
     * NexioUI 的贴底弹窗宽度 = fillMaxWidth − safeDrawing(左右)，横屏刘海的左右 inset
     * 残留在竖屏上，弹窗就凭空窄了一截（实测残留值 ≈ 横屏挖孔边距）。
     * 这里在配置变化后强制请求一次 insets 重发。
     *
     * 2026-12-06 用户「从横屏恢复到竖屏时仍然会出现左边距」（dock 右偏 / 弹窗左黑边）：
     * 单次 post 有竞态 —— dispatch 若早于窗口按新方向完成布局，重发的仍是横屏旧值。
     * 加 150/400ms 两级延时兜底；确定性触发在 [MainScreenContent] 里以 containerSize
     * 宽高翻转为信号（Compose 侧的几何信号不吃这套 ROM 的坑，8.6.637 已验证）。
     */
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        // 2026-12-09 用户「系统切换到夜间模式时，应用没法跟随立刻切换，需要重启才更替」：
        // 本 Activity 自理 uiMode，系统不会把新配置推给 Compose —— 只能自己 bump 一次，
        // 让 rememberSystemDarkTheme 重读 Resources 的 uiMode。
        // 无条件 bump：旋转也会走这里，多一次深色重算的代价可以忽略，换来的是
        // 「任何配置变化后深浅都一定是新的」这条简单不变式。
        systemUiModeTick.intValue++
        // 系统栏图标跟着重刷（applyThemeAwareSystemBars 直接读 Resources，不依赖 Compose）
        applyThemeAwareSystemBars()
        window.decorView.post { window.decorView.requestApplyInsets() }
        window.decorView.postDelayed({ window.decorView.requestApplyInsets() }, 150)
        window.decorView.postDelayed({ window.decorView.requestApplyInsets() }, 400)
    }

    /**
     * 主界面（非背屏模式下的一切）。
     *
     * 从 `setContent` 里原样抽出，只为让背屏模式能在同一层 `if/else` 里与它互斥 ——
     * 两段内容必须是平级分支，Compose 才能在投屏/回主屏时正确丢弃另一侧的状态。
     */
    @androidx.compose.runtime.Composable
    private fun MainScreenContent() {
        val advancedMaterial by rememberAdvancedMaterialEnabledState()
        // 2026-12-06 用户「从横屏恢复到竖屏时仍然会出现左边距」（dock 右偏 / 弹窗左黑边，
        // 残留值 ≈ 横屏挖孔左右 inset）：onConfigurationChanged 里的 requestApplyInsets
        // 与窗口按新方向完成布局存在竞态 —— dispatch 早于布局完成时重发的仍是旧值。
        // 这批自理 configChanges 的 ROM 上 Configuration 字段都不可靠，但 Compose 的
        // containerSize 实时反映窗口像素（8.6.637 弹窗侧板判据已验证）。这里以
        // 「宽高关系翻转」为确定性信号：翻转意味着布局已按新几何完成，此刻再强制
        // 重发 insets 拿到的才是新值；150/400ms 延时兜底 WM 状态落定更慢的情况。
        val insetsRefreshView = androidx.compose.ui.platform.LocalView.current
        val insetsContainerSize = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize
        val insetsPortraitNow = insetsContainerSize.height > insetsContainerSize.width
        LaunchedEffect(insetsPortraitNow) {
            if (insetsContainerSize.width > 0 && insetsContainerSize.height > 0) {
                insetsRefreshView.requestApplyInsets()
                kotlinx.coroutines.delay(150)
                insetsRefreshView.requestApplyInsets()
                kotlinx.coroutines.delay(250)
                insetsRefreshView.requestApplyInsets()
            }
        }
        MGAideTheme {
            CompositionLocalProvider(LocalAdvancedMaterialEnabled provides advancedMaterial) {
                RgbGradientBackdrop {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = rgbGradientPageBase(MiuixTheme.colorScheme.surface)
                    ) {
                    val prefs = remember(this@MainActivity) {
                        getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
                    }
                    val savedQuizVersion = prefs.getString("quiz_version", "0.0.0") ?: "0.0.0"
                    var quizDone by remember {
                        mutableStateOf(compareVersion(savedQuizVersion, QUIZ_VERSION) >= 0)
                    }

                    // 首次打开应用时请求蓝牙权限
                    LaunchedEffect(Unit) {
                        val permissionsToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            arrayOf(
                                Manifest.permission.BLUETOOTH_SCAN,
                                Manifest.permission.BLUETOOTH_ADVERTISE,
                                Manifest.permission.BLUETOOTH_CONNECT,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            )
                        } else {
                            arrayOf(
                                Manifest.permission.BLUETOOTH,
                                Manifest.permission.BLUETOOTH_ADMIN,
                                Manifest.permission.ACCESS_FINE_LOCATION
                            )
                        }

                        val missingPermissions = permissionsToRequest.filter {
                            ActivityCompat.checkSelfPermission(this@MainActivity, it) != PackageManager.PERMISSION_GRANTED
                        }

                        if (missingPermissions.isNotEmpty()) {
                            ActivityCompat.requestPermissions(
                                this@MainActivity,
                                missingPermissions.toTypedArray(),
                                1001
                            )
                        }
                    }

                    com.sennagiapp.mgaide.nav.MgaideNavHost(
                        onHomeContent = {
                            HomeScreen(
                                quizDone = quizDone,
                                onQuizCompleted = {
                                    prefs.edit().putString("quiz_version", QUIZ_VERSION).apply()
                                    quizDone = true
                                }
                            )
                        },
                        onQuizCompleted = {
                            prefs.edit().putString("quiz_version", QUIZ_VERSION).apply()
                            quizDone = true
                        },
                        launchedFromTownShortcut = launchedFromTownShortcut,
                        townShortcutRequest = townShortcutRequest.intValue,
                    )
                    }
                }
            }
        }

        // 年度总结直进（2026-12-06 用户「我不是让你触发页面内的，我是让你找一个衔接
        // 进入主页的 activity 动画」）：年度总结已拆成独立 Activity，启动时若今年没完整
        // 看过，直接把它拉到前台 —— 主页留在底下，看完点「继续使用」走真正的 Activity
        // 过渡动画回主页。
        if (!launchedFromTownShortcut &&
            com.sennagiapp.mgaide.data.history.AnnualReviewGate.shouldOpenOnLaunch(this)
        ) {
            // 启动直进：开场「26」入场推迟到背景首帧与帧节奏稳定后再播（见 AnnualReviewActivity）
            com.sennagiapp.mgaide.ui.settings.AnnualReviewActivity.launch(this, deferOpening = true)
        }
    }

    /** 强制升级整屏：更新页，无返回键、系统返回被吃掉。 */
    @androidx.compose.runtime.Composable
    private fun ForceUpdateContent() {
        MGAideTheme {
            RgbGradientBackdrop {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = rgbGradientPageBase(MiuixTheme.colorScheme.surface)
                ) {
                    com.sennagiapp.mgaide.ui.settings.SettingsUpdateScreen(
                        onBack = {},
                        forceUpdate = true,
                    )
                }
            }
        }
    }

    /**
     * 背屏模式的整屏内容。
     *
     * 直接复用 [MGAideApplication.sharedMusicViewModel] —— 背屏与主界面是**同一个进程、
     * 同一个播放器**，不是第二个播放实例。所以在背屏上按暂停，主屏的迷你播放器
     * 也会同步停下来。
     *
     * 2026-12-03：这里必须补齐主壳（NavGraph）provide 的那几个 CompositionLocal ——
     * 背屏走的是本 Activity 的另一条分支，**完全不在 NavGraph 子树里**，
     * 所以 `LocalPlayerSkin` / `LocalVinylDiscStyle` 会读成默认值（经典 / 网易云），
     * 表现为「播放界面切成黑胶了，背屏还是经典矩形」。
     */
    @androidx.compose.runtime.Composable
    private fun RearModeContent() {
        val vm = (application as com.sennagiapp.mgaide.MGAideApplication).sharedMusicViewModel
        val isPlaying by vm.isPlaying.collectAsStateWithLifecycle()

        // 背屏也要有完整主题：歌词页 / 评论区用的是 miuix 与 Nexio 的组件，
        // 没有主题包裹会取到默认色板（白底黑字），压在流光背景上直接不可读。
        MGAideTheme {
            CompositionLocalProvider(
                com.sennagiapp.mgaide.ui.player.LocalPlayerSkin provides
                    com.sennagiapp.mgaide.ui.player.rememberPlayerSkin(),
                com.sennagiapp.mgaide.ui.player.LocalVinylDiscStyle provides
                    com.sennagiapp.mgaide.ui.player.rememberVinylDiscStyleState().value,
            ) {
                // 黑胶旋转的驱动源平时挂在 NavGraph 主壳；背屏同样不在那棵树上，
                // 不在这里驱动的话背屏的黑胶盘是静止的。
                com.sennagiapp.mgaide.ui.player.DriveVinylRotation(isPlaying = isPlaying)
                com.sennagiapp.mgaide.ui.rear.RearNowPlayingScreen(viewModel = vm)
            }
        }
    }

    protected override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // 强制升级期间：快捷方式/直播入口一律失效，只停留在更新页
        if (com.sennagiapp.mgaide.viewmodel.sync.CloudEndpoint.requiresForceUpdate()) return
        if (intent.isTownAssistantShortcut()) {
            townShortcutRequest.intValue += 1
        }
        handleOpenLiveIntent(intent)
        // Handle timer shutdown when app is already in foreground
        if (intent?.getBooleanExtra("timer_shutdown_trigger", false) == true) {
            finishAndRemoveTask()
        }
    }

    private fun consumeOpenLiveIntentIfNeeded() {
        val i = intent ?: return
        handleOpenLiveIntent(i)
    }

    private fun handleOpenLiveIntent(i: Intent) {
        val roomId =
            when {
                i.action == "com.sennagiapp.mgaide.action.OPEN_BILI_LIVE" -> i.getLongExtra("room_id", 0L)
                i.hasExtra("room_id") -> i.getLongExtra("room_id", 0L)
                else -> 0L
            }
        if (roomId <= 0L) return

        runCatching {
            val ok = openBiliLiveRoom(context = this, roomId = roomId)
            if (!ok) {
                Toast.makeText(this, "未检测到可打开的哔哩哔哩直播入口", Toast.LENGTH_SHORT).show()
            }
        }
    }

}

/**
 * 比较两个版本号
 * @return 负数表示 v1 < v2，0 表示相等，正数表示 v1 > v2
 * 版本号格式: x.y.z (如 8.1.001, 8.3.000)
 */
fun compareVersion(v1: String, v2: String): Int {
    val parts1 = v1.split(".").map { it.toIntOrNull() ?: 0 }
    val parts2 = v2.split(".").map { it.toIntOrNull() ?: 0 }
    
    val maxLength = maxOf(parts1.size, parts2.size)
    
    for (i in 0 until maxLength) {
        val num1 = parts1.getOrElse(i) { 0 }
        val num2 = parts2.getOrElse(i) { 0 }
        
        if (num1 != num2) {
            return num1 - num2
        }
    }
    
    return 0
}
