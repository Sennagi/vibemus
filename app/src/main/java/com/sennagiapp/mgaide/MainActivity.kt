package com.sennagiapp.mgaide

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.ui.theme.applyThemeAwareSystemBars
import com.sennagiapp.mgaide.ui.theme.rememberThemeStyleState

class MainActivity : androidx.activity.ComponentActivity() {

    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.sennagiapp.mgaide.ui.i18n.AppLanguage.wrap(newBase))
    }

    /**
     * 「系统 uiMode 变过了」的失效信号。
     *
     * 本 Activity 声明了 `configChanges="…|uiMode"` 自己处理，代价是系统切夜间模式时
     * Compose 的 `LocalConfiguration` 不刷新。这里在 [onConfigurationChanged] 里自增，
     * 经 LocalSystemUiModeTick 下发给所有读深色的节点。
     */
    private val systemUiModeTick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_MGAide)
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        applyThemeAwareSystemBars()

        // 键盘弹出时窗口压缩（EDGE-TO-EDGE 下默认 adjustNothing 会导致 imePadding 失效）
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        setContent {
            // ⚠️ 必须用 Application 级共享实例，不能用 Compose 的 viewModel()：
            // MgaideNavHost / 播放页 / 所有二级页都拿 MGAideApplication.sharedMusicViewModel，
            // viewModel() 会另建一个 Activity 作用域的孤儿实例 —— controller 连到孤儿上，
            // 真正被 UI 使用的共享实例 mediaController 永远为 null，点播放只会打「播放被跳过」。
            val vm: com.sennagiapp.mgaide.viewmodel.MusicViewModel = com.sennagiapp.mgaide.MGAideApplication.sharedMusicViewModel
            LaunchedEffect(Unit) { vm.initializePlayer() }

            CompositionLocalProvider(
                com.sennagiapp.mgaide.ui.theme.LocalSystemUiModeTick provides systemUiModeTick.intValue,
            ) {
                MGAideTheme {
                    // 背屏模式：窗口被第三方投到 displayId=1 后，可用区只剩约 219×212dp。
                    // 主界面那套导航壳在这个尺寸下完全排不下，整屏换成专用的播放界面。
                    //
                    // 用 if/else 分支而不是提前 return：投屏与回主屏是**双向**的，
                    // 两个分支必须是同一层 if 的两侧，Compose 才会在切换时正确销毁旧内容
                    //（提前 return 会让两段代码变成不同的执行路径，副作用清不干净）。
                    if (com.sennagiapp.mgaide.ui.rear.RearModeSpec.isActive()) {
                        RearModeContent(vm)
                    } else {
                        val insetsRefreshView = LocalView.current
                        val insetsContainerSize = LocalWindowInfo.current.containerSize
                        val insetsPortraitNow = insetsContainerSize.height > insetsContainerSize.width
                        // 从横屏恢复到竖屏时，系统有概率不再向 View 树重发 WindowInsets，
                        // 导致贴底弹窗宽度残留横屏 inset（2026-12-05/06 两次用户反馈）。
                        // 以「宽高关系翻转」为确定性信号，翻转后强制重发Insets。
                        LaunchedEffect(insetsPortraitNow) {
                            if (insetsContainerSize.width > 0 && insetsContainerSize.height > 0) {
                                insetsRefreshView.requestApplyInsets()
                                kotlinx.coroutines.delay(150)
                                insetsRefreshView.requestApplyInsets()
                                kotlinx.coroutines.delay(250)
                                insetsRefreshView.requestApplyInsets()
                            }
                        }
                        com.sennagiapp.mgaide.nav.MgaideNavHost()
                    }
                }
            }
        }

        if (intent?.getBooleanExtra("timer_shutdown_trigger", false) == true) {
            finishAndRemoveTask()
        }
    }

    /**
     * 背屏模式专用壳（2026-12-15 用户要求，照 MGAide 搬）。
     *
     * 2026-12-03 MGAide 的经验：这里必须补齐主壳（NavGraph）provide 的那几个 CompositionLocal ——
     * 背屏走的是本 Activity 的另一条分支，**完全不在 NavGraph 子树里**，
     * 所以 `LocalPlayerSkin` / `LocalVinylDiscStyle` 会读成默认值（经典 / 网易云），
     * 表现为「播放界面切成黑胶了，背屏还是经典矩形」。
     */
    @androidx.compose.runtime.Composable
    private fun RearModeContent(vm: com.sennagiapp.mgaide.viewmodel.MusicViewModel) {
        val isPlaying by vm.isPlaying.collectAsStateWithLifecycle()

        // 背屏也要有完整主题：歌词页 / 评论区用的是 miuix 与 Nexio 的组件，
        // 没有主题包裹会取到默认色板（白底黑字），压在流光背景上直接不可读。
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

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        // 自理 uiMode：系统不会把新配置推给 Compose，只能自己 bump 一次。
        systemUiModeTick.intValue++
        applyThemeAwareSystemBars()
        window.decorView.post { window.decorView.requestApplyInsets() }
        window.decorView.postDelayed({ window.decorView.requestApplyInsets() }, 150)
        window.decorView.postDelayed({ window.decorView.requestApplyInsets() }, 400)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // 定时关闭到点时应用已在前台：直接退出
        if (intent.getBooleanExtra("timer_shutdown_trigger", false)) {
            finishAndRemoveTask()
        }
    }
}
