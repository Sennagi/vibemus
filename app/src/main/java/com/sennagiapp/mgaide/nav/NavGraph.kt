package com.sennagiapp.mgaide.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import top.yukonga.miuix.kmp.blur.layerBackdrop
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.ui.components.playback.LocalPlayerSheetTransition
import com.sennagiapp.mgaide.ui.components.playback.PlayerSheetArtworkOverlay
import com.sennagiapp.mgaide.ui.components.playback.PlayerSheetCompositor
import com.sennagiapp.mgaide.ui.components.playback.rememberPlayerSheetTransitionState
import com.sennagiapp.mgaide.ui.components.playback.stylePreviewPageBackdrop
import com.sennagiapp.mgaide.ui.components.playback.stylePreviewPagePush
import com.sennagiapp.mgaide.ui.components.stableStatusBarTop
import com.sennagiapp.mgaide.ui.components.consumeStatusBarCompensation
import com.sennagiapp.mgaide.ui.components.extendOverStatusBar
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState
import com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase
import top.yukonga.miuix.kmp.nav.core.NavController
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.core.rememberNavController
import top.yukonga.miuix.kmp.nav.transition.NavTransitions
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sennagiapp.mgaide.MGAideApplication
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.home.FullScreenPlayerOverlay
import com.sennagiapp.mgaide.ui.home.LocalRailState
import com.sennagiapp.mgaide.ui.home.LocalTownShortcutTab
import com.sennagiapp.mgaide.ui.home.RailFootprintWidth
import com.sennagiapp.mgaide.ui.home.RailTabSpec
import com.sennagiapp.mgaide.ui.home.SideNavigationRail
import com.sennagiapp.mgaide.ui.home.railStartInset
import com.sennagiapp.mgaide.ui.home.rememberIsRailWideScreen
import com.sennagiapp.mgaide.ui.home.rememberIsWideScreenLandscape
import com.sennagiapp.mgaide.ui.tools.TownAssistantTabs
import com.sennagiapp.mgaide.ui.settings.rememberHideToolsPageState
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import top.yukonga.miuix.kmp.basic.NavigationRailValue
import top.yukonga.miuix.kmp.basic.rememberNavigationRailState
import com.sennagiapp.mgaide.ui.home.MediaViewerNavTransition
import androidx.compose.runtime.snapshotFlow
import top.yukonga.miuix.kmp.glass.rememberGlassNavigationRailState
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * Provides the [NavController] to all screens via CompositionLocal.
 * Screens use this to push/pop routes instead of Intent-based navigation.
 */
val LocalNavController = compositionLocalOf<NavController?> { null }

/**
 * HomeScreen 内全屏播放界面可见状态（HomeScreen 写入，NavGraph 据此隐藏左栏，
 * 使播放界面横贯整屏、不被左栏限制在右半区）。
 */
val LocalPlayerOverlayVisible = compositionLocalOf<MutableState<Boolean>> { mutableStateOf(false) }

/**
 * 「打开播放界面并进入编辑」的一次性请求（2026-11-02 播放样式详情页「编辑样式」入口）。
 * 写入 true 后由播放界面消费并置回 false —— 进的就是长按播放界面那个编辑态，同一套 UI。
 */
val LocalPlayerEditRequest = compositionLocalOf<MutableState<Boolean>> { mutableStateOf(false) }

/**
 * Trigger to open the long-press MusicActionSheet from PlayerOverlayScreen.
 */
val LocalMusicActionSheetTrigger = compositionLocalOf<MutableState<MusicItem?>> { mutableStateOf(null) }

/**
 * 播放列表弹窗的全局开关（2026-10-28 用户要求"搬迁到外层，允许在播放界面以外单独拉起"）：
 * 播放页按钮与 mini 播放器队列按钮都写它，弹窗本体渲染在本层（NavGraph 根 Box），
 * 独立 Dialog 窗口天然盖住底栏/mini/播放页。
 */
val LocalQueueSheetOpen = compositionLocalOf<MutableState<Boolean>> { mutableStateOf(false) }

/**
 * 小镇转账弹窗的全局开关（2026-12-05 用户「选择收账人弹窗的层级还是比 mini 播放器低了」）：
 * 小镇助手页是 showMineSubpageMorph 的 z=1f 覆盖层，mini 播放器 z=3f 恒在它之上，
 * 页内就地绘制的 Nexio 弹窗（zIndex 1f）怎么都盖不过 mini —— 弹窗本体改挂 NavGraph
 * 根 Box 的 zIndex(5.5f) 兄弟节点（与播放列表弹窗同款），入口只写这个开关。
 */
val LocalTownTransferSheetOpen = compositionLocalOf<MutableState<Boolean>> { mutableStateOf(false) }

/**
 * 歌曲冷藏弹窗触发器：写入非空歌曲即弹出全局"冷藏模式"弹窗。
 * 两个入口共用（播放界面长按收藏 / 歌曲详情弹窗冷藏行），弹窗本体挂在本层。
 */
val LocalColdStorageTrigger = compositionLocalOf<MutableState<MusicItem?>> { mutableStateOf(null) }

/**
 * 媒体查看器的**全局触发状态**：写入非空 `Route.LyricBook` 即打开查看器。
 *
 * ⚠️ 查看器不再走 NavDisplay 路由压栈，而是渲染在本层（NavGraph 根 Box）的
 * [MediaViewerOverlay] 里 —— 它必须与歌曲详情弹窗/播放界面**同层**绘制才能盖过它们：
 * 之前走路由时，抬 NavDisplay 的层级会把容器内**不透明的其它页面**（如首页）一起抬上来，
 * 把弹窗整个盖死（真机截图证实：飞入时弹窗凭空消失）。
 *
 * 关闭 = 置回 null。`LyricBookViewer.onBack` 与系统返回键都走这条路径。
 */
val LocalMediaViewerRoute = compositionLocalOf<MutableState<Route.LyricBook?>> { mutableStateOf(null) }

/**
 * 媒体查看器**入场飞行是否已结束**（0→1 的共享元素动画播完）。
 *
 *
 * Renders a [NavDisplay] with [Route.Home] as the root. All sub-pages are registered
 * as [NavDisplay] entries and benefit from predictive-back gestures and continuous-depth
 * transitions provided by miuix-nav.
 *
 * @param onHomeContent lambda that renders the Home screen (tabs: Music / Tools / Mine)
 * @param onQuizContent lambda that renders the Quiz screen
 */
@Composable
fun MgaideNavHost(
    onHomeContent: @Composable () -> Unit,
    onQuizCompleted: () -> Unit = {},
    launchedFromTownShortcut: Boolean = false,
    townShortcutRequest: Int = 0,
) {
    // 桌面快捷方式冷启动：直接把小镇助手快捷页压在首页之上。
    // 年度总结直进已迁到独立 Activity（AnnualReviewActivity，2026-12-06），不再走路由。
    val navController = rememberNavController<Route>(
        *when {
            launchedFromTownShortcut -> arrayOf<Route>(Route.Home, Route.TownPlayShortcut)
            else -> arrayOf<Route>(Route.Home)
        }
    )
    // 热启动（应用已在后台时点桌面快捷方式）：回到首页根，再压入快捷页
    LaunchedEffect(townShortcutRequest) {
        if (townShortcutRequest <= 0) return@LaunchedEffect
        if (navController.backStack.lastOrNull() is Route.TownPlayShortcut) return@LaunchedEffect
        navController.popUntil { it is Route.Home }
        navController.push(Route.TownPlayShortcut)
    }
    val predictiveBackEnabled by rememberPredictiveBackEnabledState()

    // 大屏横屏：左栏作为持久外壳（NavDisplay 之上常驻），Home 页与设置页等子页面共用同一 railState，
    // NavDisplay 内容始终在右半区做过渡，左栏不参与导航动画（避免整窗一起右滑）。
    val configuration = LocalConfiguration.current
    // 判据与页面侧共用同一函数（小镇助手快捷页据此把 tab 让给左栏），避免两边口径漂移
    val isWideScreenLandscape = rememberIsWideScreenLandscape()
    // 「该有左栏」按 Mishka 口径单独判一次：窗口宽 ≥ 600dp（竖屏平板也算）。
    // 左栏实例从此只有这一份（竖屏那份已从 HomeScreen 移除）。
    //
    // 2026-11-29 用户「手机横屏小底栏没生效，还显示着可折叠左侧栏」：
    // 手机横屏窗口宽也会过 600dp，但那是手机形态 —— 不该出左栏。
    // 判据统一到 rememberIsWideUi()（短边 ≥ 600dp 才算大屏），
    // 与 HomeScreen 的 isWideScreen / rememberIsPhoneLandscape 同一口径，三处不再各说各话。
    val isPhoneLandscape = com.sennagiapp.mgaide.ui.home.rememberIsPhoneLandscape()
    val isWideUi = com.sennagiapp.mgaide.ui.home.rememberIsWideUi()
    val isRailWideScreen = rememberIsRailWideScreen() && isWideUi && !isPhoneLandscape
    val viewModel: MusicViewModel = MGAideApplication.instance.sharedMusicViewModel
    val selectedBottomTabIndex by viewModel.selectedBottomTabIndexState.collectAsState()
    val showToolsPage = !rememberHideToolsPageState().value

    // ── 左栏状态：Mishka 同款 rememberGlassNavigationRailState ──
    //
    // Mishka 用的是 miuix-glass 的 GlassNavigationRail + rememberGlassNavigationRailState
    // （不是 basic.NavigationRail），初值参数是 Boolean expanded。
    //
    // 保留原有的一条行为约定：**横屏**直接就是展开态（2026-10-27 用户口径「直接显示，
    // 不要展开动画」）；竖屏平板的左栏是抽屉形态，初值折叠。
    // 用 key 让状态在环境变化时重建，使首帧初值即目标值。
    val railState = androidx.compose.runtime.key(isRailWideScreen) {
        rememberGlassNavigationRailState(initialExpanded = isWideScreenLandscape)
    }

    // 全屏展示类路由（全屏弹幕/多媒体查看器/视频播放器）不保留左栏，真正整屏覆盖
    val currentRoute = navController.backStack.lastOrNull()
    // 2026-11-25 用户「工具页的入口点击去做成全屏覆盖的，不要现在这种只改变右侧覆盖的逻辑。
    // 我的页的小部件点进去也是」：
    // 工具页 / 我的页的入口不再"换掉首页右半边内容"，而是推入**真实子页面**
    // （Route.HomeCategory），由主导航栈 + MiuixDefault 转场整屏滑入，
    // 底栏与 mini 播放器照常保留（与 Melox 音乐库进艺术家页同一个口径）。
    // 具体接线见 HomeScreen 里的 toolEntryRoute() / ToolSearchEntry.route.toCategory()。
    //
    // 2026-11-25 用户补充「我让你做整屏覆盖包括左侧栏」：
    // 上面的推入还不够 —— 左栏是 NavGraph 主壳的兄弟节点（见下面的 showRail），
    // 推入子页面时它仍然留在左边，"整屏"就没做到。所以把这类二级页一并算进整屏路由：
    // 进入时左栏整体让位，页面真正占满屏幕（含原来左栏那块区域）。
    // 全屏路由：进入后要盖住整个首页（含左侧栏）。
    //
    // 2026-11-27 用户反馈「工具页里进入的那些页面要把整个首页覆盖，包括左侧栏和 mini 播放器。
    // 现在只有 mini 播放器跟着画面走了，左侧栏没走」：
    // mini 播放器在 HomeScreen 内部，随转场自然被推走；而左栏是 NavDisplay 之外的持久外壳，
    // 必须由这里显式收起。工具页跳转到的子页面统一归入全屏路由。
    val isFullscreenRoute = currentRoute is Route.FullScreenDanmaku ||
        currentRoute is Route.LyricBook ||
        currentRoute is Route.VideoPlayer ||
        currentRoute is Route.HomeCategory

    // 小镇助手快捷页的 tab 选中态：平板横屏时四个 tab 由左栏承载，
    // 左栏（本层）与页面（[LocalTownShortcutTab]）读写同一个值 —— 点击左栏直接切页面内容。
    val townShortcutTab = remember { mutableIntStateOf(0) }

    // ── 全屏弹幕：**全程隐藏系统栏**（进入前就藏、转场全程保持、离开才恢复）──
    //
    // ⚠️ 不能交给页面自己的 DisposableEffect：那要等页面组合、视图挂载之后才执行，
    // 中间隔着入场转场（几百毫秒），期间状态栏还亮着 —— 就是"隐藏得太慢"；
    // 而且 hide() 依赖窗口 insets 已就绪，时机不对会静默失败（"有时候隐藏失败"）。
    // 这里在**路由变化的那一帧**就调，并在转场期间重复确认，退出时统一恢复。
    val danmakuFullscreen = currentRoute is Route.FullScreenDanmaku
    val hostView = androidx.compose.ui.platform.LocalView.current
    LaunchedEffect(danmakuFullscreen) {
        val activity = generateSequence(hostView.context as android.content.Context) {
            (it as? android.content.ContextWrapper)?.baseContext
        }.filterIsInstance<android.app.Activity>().firstOrNull() ?: return@LaunchedEffect
        val window = activity.window
        val decor = window.decorView
        val controller = androidx.core.view.WindowInsetsControllerCompat(window, decor)
        if (danmakuFullscreen) {
            // 记住进入前的图标配色，离开时原样还回去（别把别的页面的主题设置冲掉）
            val prevLight = controller.isAppearanceLightStatusBars
            controller.systemBarsBehavior =
                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            // 底色是纯黑：状态栏图标必须是浅色，否则在隐藏生效前那几帧看不清
            controller.isAppearanceLightStatusBars = false
            fun hideNow() {
                controller.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            }
            // 立即隐藏一次（此刻路由已切换，系统栏马上收起来）
            hideNow()
            // 转场期间再确认几次：转场/转屏会重新分发 insets，个别机型会把栏吐回来
            listOf(0L, 120L, 320L, 600L).forEach { d ->
                if (d == 0L) decor.post { hideNow() } else
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({ hideNow() }, d)
            }
            try {
                kotlinx.coroutines.awaitCancellation()
            } finally {
                // 离开该路由（或被取消）：把图标配色还回去
                runCatching { controller.isAppearanceLightStatusBars = prevLight }
            }
        } else {
            // 离开：恢复系统栏并把行为复位
            controller.systemBarsBehavior =
                androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            controller.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
            androidx.core.view.ViewCompat.requestApplyInsets(decor)
        }
    }
    // 全屏播放界面（HomeScreen 触发、渲染在 NavDisplay/左栏之上的最顶层浮层）——
    // 左栏保持原样，播放界面自身从底部全屏展开覆盖整屏，不受左栏影响
    // 播放界面的过渡状态：单一 progress（0f = 迷你播放器归位，1f = 播放界面铺满整屏）。
    // 迷你播放器在 NavDisplay 内的 HomeScreen 里，播放界面在 NavDisplay 之上 ——
    // 两者分属不同的宿主子树，只有共享这一个状态对象，下面的 PlayerSheetCompositor
    // 才能把两边的离屏图层合成成一个「会变形的共享容器」。
    val playerSheetState = rememberPlayerSheetTransitionState()
    // 兼容既有读点：三个 morph 详情页（专辑速听 / 我的收藏 / 搜索结果详情）用它的值让出
    // 返回键给"关播放界面"。改为从单一 progress 的 targetOpen 派生，语义与原来完全一致，
    // 但不再需要 HomeScreen ↔ NavGraph 双向回写那两个布尔量。
    val playerOverlayVisible = remember { mutableStateOf(false) }
    // 播放样式详情页「编辑样式」的一次性编辑请求（消费方在 PlayerOverlayScreen）
    val playerEditRequest = remember { mutableStateOf(false) }
    LaunchedEffect(playerSheetState.targetOpen) {
        playerOverlayVisible.value = playerSheetState.targetOpen
        // 播放界面一收起就作废未消费的编辑请求：防止「点了编辑样式又立刻退出」留下的
        // true 在下次正常打开播放界面时把编辑态又带出来
        if (!playerSheetState.targetOpen) playerEditRequest.value = false
    }
    LaunchedEffect(currentRoute) {
    }
    // ── 冷启动静默预热（2026-12-09 用户：「冷启动后的第一次展开还是必定卡，之后才流畅」）──
    //
    // 根因是 hasBeenShown：冷启动后第一次展开时它还是 false，播放界面根本不在组合树里，
    // 整页要从零走一遍 —— 3000+ 行重组 + 布局、封面解码、AlbumTones 取色（三次
    // createScaledBitmap）、两路整屏图层首录（离屏纹理 + 50dp 高斯 + AGSL 着色器首次编译）。
    // 全挤在动画第一帧，那就是用户摸到的那次顿挫。第二次之后流畅，是因为这些全缓存好了。
    //
    // 所以这里在首页空闲时提前把这份成本付掉 —— 效果等于把「第一次」变成「第二次」。
    //
    // ⚠️ 为什么必须 delay：预热本身要付 30~60ms 主线程 + 两块全屏离屏纹理。放在首帧
    // 就等于把省下来的卡顿换成启动变慢，用户会更早摸到它。必须等首页入场跑完、
    // 首屏曲库/封面基本加载完，落在「用户在看但还没动手」的那段空隙里。
    //
    // ⚠️ 为什么不在首帧就挂载：冷启动时首页自己还在加载，硬插一段 3000 行组合进去
    // 会把首屏拖慢 —— 那是把一个卡顿换成另一个更早的卡顿。
    //
    // 失败不重试、不做补偿：预热纯属优化，任何一步没等到就照旧走原来的首次展开路径
    //（8.6.701 的 FRAME_READY_WAIT_MS 仍在，最坏只是没变快，不会变慢、不会出错）。
    LaunchedEffect(playerSheetState) {
        kotlinx.coroutines.delay(IDLE_PREWARM_DELAY_MS)
        // 这段时间里用户可能已经自己点开了 —— 那就不必预热。
        // beginIdlePrewarm 内部还有一层幂等守卫（已展开/拖拽中一律返回），这里先判一次
        // 是为了不白跑一次状态写入。
        if (!playerSheetState.hasBeenShown &&
            !playerSheetState.targetOpen &&
            !playerSheetState.isDragging
        ) {
            playerSheetState.beginIdlePrewarm()
        }
    }
    // 所以过渡结束那一帧两边圆角天然一致，无需再猜系统小窗圆角。
    val playerSheetCornerPx = with(LocalDensity.current) { rememberNavSystemCornerRadius().toPx() }
    LaunchedEffect(playerSheetCornerPx, configuration) {
        playerSheetState.screenCornerRadius = playerSheetCornerPx
    }
    // 「编辑样式」下沉页压到底时的缩放：与长按编辑那张预览卡**同一档**
    //（判据也与 PlayerOverlayScreen 里完全一致：平板看最小屏宽、手机横屏看方向）。
    // 这里算一次，绘制阶段只读结果 —— 缩放/圆角随 pagePush 在绘制里逐帧插值，不重组。
    val stylePreviewPageScale = com.sennagiapp.mgaide.ui.home.playerEditSteadyScale(
        isWideScreen = configuration.smallestScreenWidthDp >= 600,
        isPhoneLandscape = configuration.smallestScreenWidthDp < 600 &&
            configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE,
    )
    // 封面飞行层的图源 —— **必须与两侧实际显示的封面同源**：
    // 迷你播放器与播放界面拿的都是 currentSong（MiniPlayer(song = currentSong)、
    // AnimatedAlbumCover(song = currentSong)）。早先这里取的是 displaySong.cover，
    // 而 displaySong 是经过 300ms 去抖 + "与播放器当前条目对账"才上屏的副本，
    // 对账不通过就永远为 null（源码里那条 `displaySong 不上屏` 日志即是它放弃的出口）。
    // 一旦它为 null：预取不跑、位图不来、飞行层整段不接管 ——
    // 屏幕上就只剩播放界面自己那张封面在跟随滑动淡入淡出（2026-09-21 事故）。
    //
    // ⚠️ 而且**必须订阅 StateFlow**，不能在 derivedStateOf 里读 `currentSong.value`：
    // StateFlow.value 不是 Compose 快照状态，derivedStateOf 读它等于零依赖 ——
    // 算一次就永不失效。于是预取只在启动时跑过一次、artworkCoverUrl 也停在那个地址上，
    // 判据"位图地址 == 当前地址"恒真 ⇒ **过渡里永远放着启动时那张封面**
    //（2026-09-21 第 8 轮：切歌后飞行封面不换，而迷你播放器与播放界面两侧都是好的）。
    // 用 map + distinctUntilChanged 收口：只有封面地址真的变了才重组，避免 currentSong
    // 被反复写成新对象（富化 / 队列重建 / 本地引用回填）时连带重组整棵导航树。
    val playerCoverUrl by remember(viewModel) {
        viewModel.currentSong
            .map { it?.cover }
            .distinctUntilChanged()
    }.collectAsState(initial = null)
    val artworkContext = LocalContext.current
    // 封面地址回填给过渡状态：飞行层要不要接管，判据里有一条是"当前地址 == 有位图的地址"
    // —— 只存布尔量的话，换曲后仍躺在缓存里的上一张位图会被判成"就绪"，放出上一首的封面。
    // 用 SideEffect 而不是在组合体里直接写：它在组合应用之后、布局绘制之前跑，同一帧生效。
    androidx.compose.runtime.SideEffect { playerSheetState.artworkCoverUrl = playerCoverUrl }
    // 换曲时就把封面按**飞行尺寸**解码好，位图本体交给过渡状态 —— 点开播放界面时它早已就绪。
    // 展开之前不依赖任何"过渡开始才挂载"的东西去加载图片。
    LaunchedEffect(playerCoverUrl) {
        com.sennagiapp.mgaide.ui.components.playback.playerSheetArtworkPreload(
            artworkContext,
            playerCoverUrl,
            playerSheetState,
        )
    }
    val musicActionSheetTrigger = remember { mutableStateOf<MusicItem?>(null) }
    // 播放列表弹窗全局开关（渲染见下方 MusicActionSheetOverlay 之后的挂载块）
    val queueSheetOpen = remember { mutableStateOf(false) }
    // 小镇转账弹窗全局开关（见 LocalTownTransferSheetOpen 的说明）
    val townTransferSheetOpen = remember { mutableStateOf(false) }
    // 歌曲冷藏弹窗触发器（两个入口共用：播放界面长按收藏 / 歌曲详情弹窗冷藏行）
    val coldStorageTrigger = remember { mutableStateOf<MusicItem?>(null) }
    // 媒体查看器全局状态：非 null = 打开。查看器渲染在本层（MediaViewerOverlay），
    // 不再走 NavDisplay 路由 —— 层级原因见 LocalMediaViewerRoute 的注释。
    // （不要用"压栈后立刻 pop 转手"的兼容层：pop 前有一帧 NavDisplay 会尝试渲染
    //  已无 entry 的 Route.LyricBook，直接 IllegalStateException 闪退。）
    val mediaViewerRoute = remember { mutableStateOf<Route.LyricBook?>(null) }
    // 双向同步进程级 openMediaViewer 状态 ↔ 渲染用状态：
    // 调用点（非组合上下文）写静态 mediaViewerState；这里同步给 Overlay 并支持关闭回写。
    LaunchedEffect(Unit) {
        snapshotFlow { com.sennagiapp.mgaide.ui.home.mediaViewerState.value }.collect {
            mediaViewerRoute.value = it
        }
    }
    LaunchedEffect(mediaViewerRoute.value) {
        if (mediaViewerRoute.value == null) com.sennagiapp.mgaide.ui.home.mediaViewerState.value = null
    }
    // 长文模式查看器：openMediaViewer 把路由转存到 pendingLongFormRoute（非组合上下文
    // 读不到 LocalNavController），这里读出来 push 进主导航栈，成为真实子页面。
    LaunchedEffect(com.sennagiapp.mgaide.ui.home.pendingLongFormRoute.value) {
        val route = com.sennagiapp.mgaide.ui.home.pendingLongFormRoute.value ?: return@LaunchedEffect
        com.sennagiapp.mgaide.ui.home.pendingLongFormRoute.value = null
        navController.push(route)
    }
    // 2026-11-26 用户「横屏进入专辑速听详情页时，要把左侧栏页盖上…不过mini播放器不需要盖」：
    // 这类详情页是**首页内嵌**的整页浮层（不是 NavDisplay 路由），左栏是它的兄弟且画在它上面，
    // 所以页面自己铺满只会「延伸到左栏底下」再被压住 —— 必须由这一层把左栏整块收起。
    // 状态由 HomeScreen 写（见 homeOverlayCoversRail 的注释），mini 播放器在 HomeScreen 内部，
    // zIndex 高于浮层，不受影响。
    val overlayCoversRail by com.sennagiapp.mgaide.ui.home.homeOverlayCoversRail
    // 工具页子页面：只收左栏，不改变其它全屏语义（歌曲详情弹窗等仍照常可见）。
    // 清单由 tools 目录下所有 push(Route.X) 全量提取（2026-11-27）。
    val toolSubpageCoversRail = currentRoute is Route.ArticleRec ||
        currentRoute is Route.BiliLiveMonitor ||
        currentRoute is Route.Club ||
        currentRoute is Route.DanmakuDisplay ||
        currentRoute is Route.DeviceRingtone ||
        currentRoute is Route.EventInfo ||
        currentRoute is Route.EventLinkList ||
        currentRoute is Route.Fanart ||
        currentRoute is Route.FanartSearch ||
        currentRoute is Route.GroupRec ||
        currentRoute is Route.HandheldDanmakuSettings ||
        currentRoute is Route.Links ||
        currentRoute is Route.MaoGuaiTown ||
        currentRoute is Route.Market ||
        currentRoute is Route.MarketAppDetail ||
        currentRoute is Route.MarketCategory ||
        currentRoute is Route.MarketResourceDetail ||
        currentRoute is Route.MemorialDay ||
        currentRoute is Route.Radar ||
        currentRoute is Route.RadarBlockList ||
        currentRoute is Route.RadarSettings ||
        currentRoute is Route.SnackDetail ||
        currentRoute is Route.StoreDetail ||
        currentRoute is Route.StorePhotos ||
        currentRoute is Route.TownGuide ||
        currentRoute is Route.TownPlay ||
        currentRoute is Route.Wiki ||
        currentRoute is Route.Xiamen ||
        currentRoute is Route.XiamenSettings ||
        currentRoute is Route.XiaoAi ||
        // 2026-12-15 用户「动态页左上角，大屏的竖屏进入设置页会发现顶栏还在，工具页进入厦门页
        // 那些不会这样的」：设置全系（主页 + 全部二级页）与工具子页同口径 —— 整块不挂载左栏，
        // 折叠药丸顶栏自然收起；此前只有工具目录内页被列入，设置页打着顶栏压在新页上。
        currentRoute is Route.Settings ||
        currentRoute is Route.SettingsAccount ||
        currentRoute is Route.SettingsSyncDevices ||
        currentRoute is Route.ShareableData ||
        currentRoute is Route.SettingsTheme ||
        currentRoute is Route.SettingsWidgets ||
        currentRoute is Route.SettingsPreferences ||
        currentRoute is Route.SettingsDownloads ||
        currentRoute is Route.SettingsAudio ||
        currentRoute is Route.SettingsSongCache ||
        currentRoute is Route.SettingsPlaybackStyle ||
        currentRoute is Route.SettingsPlaybackStyleDetail ||
        currentRoute is Route.SettingsRearScreenStyle ||
        currentRoute is Route.SettingsColdStorage ||
        currentRoute is Route.SettingsDataMigration ||
        currentRoute is Route.SettingsAnnualReview ||
        currentRoute is Route.BlockedArtists ||
        currentRoute is Route.FloatingLyrics ||
        currentRoute is Route.SettingsTools ||
        currentRoute is Route.SettingsMine ||
        currentRoute is Route.SettingsPermissions ||
        currentRoute is Route.SettingsLanguage ||
        currentRoute is Route.SettingsUpdate ||
        currentRoute is Route.SettingsMcp ||
        currentRoute is Route.SettingsFeedback ||
        currentRoute is Route.ChangelogList ||
        currentRoute is Route.OpenSourceLicenses ||
        currentRoute is Route.Credits ||
        currentRoute is Route.TermsOfService ||
        currentRoute is Route.PrivacyPolicy ||
        currentRoute is Route.Donate
    // 左栏是否「挂载」：工具页子页面也挂载，只是让它跟着转场被推出左侧
    //（2026-11-27 用户口径「不能不消失然后跟着一起被新页面覆盖吗」）。
    // 真正要整块收起的只有：全屏路由 / 首页内嵌浮层（那些是页面自己铺满，不需要左栏陪着走）。
    //
    // 2026-12-06 用户「顶栏还是能跟着进入工具页的子页面」（8.6.643 仍未修好）：
    // 折叠药丸 / 顶栏是左栏组件**自身**的一部分，不靠 translationX 就看不见 ——
    // 它跟别的子项走的是同一条 glass 转场，`railShiftPx` 一为 0 它就原地留在新页面上。
    // 上一版把它交给「推出去」这条路（见其后的 railRouteExitProgress 兜底），但实测
    // 部分工具子页既不驱动 navAnimatedTop、兜底动画也会被同一帧的重组抹平，
    // 顶栏就静态压在新页面上。既然口径本就是「新页面覆盖整个首页」，
    // 工具子页直接**整块不挂载**最干净：不会推不完、也不会有残影。
    val railMounted = isRailWideScreen && !isFullscreenRoute &&
        !overlayCoversRail && !toolSubpageCoversRail &&
        // 2026-12-13 用户「大屏的竖屏确实有问题，用的是手机竖屏的底栏，你要做成大屏的顶栏呀」
        //「要显示折叠左侧栏的顶栏形态，具体参考首页」：
        // 捷径页在大屏上与首页同构 —— 页签归左栏，横屏是并排侧栏、竖屏是折叠药丸顶栏。
        //（此前竖屏整块不挂载左栏，页面只剩手机底栏。）与页面侧 tabsOnRail 同源判据。
        (!(currentRoute is Route.TownPlayShortcut) || isRailWideScreen)
    // 左栏跟随转场：NavDisplay 通过回调把它内部的驱动值（Animatable）交出来。
    // ⚠️ 不要把左栏挪进 entry<Route.Home> 内部 —— 它与 mini 播放器的玻璃合成器
    // 互相引用绘制源，会形成循环导致 RenderNode 递归爆栈闪退（2026-11-27 实测 tombstone）。
    var navAnimatedTop by remember {
        mutableStateOf<androidx.compose.animation.core.Animatable<Float, androidx.compose.animation.core.AnimationVector1D>?>(null)
    }
    // 8.6.457 口径：整条按**自身宽度**左移推出屏幕，与页面滑动共用同一进度值
    val railWidthPx = with(androidx.compose.ui.platform.LocalDensity.current) {
        RailFootprintWidth.toPx()
    }
    // 8.6.642 用户「工具页进入子页面时，顶栏（折叠的左侧栏）要跟着旧页面退出，不要在新页面出现」：
    // 原实现完全依赖 NavDisplay 的 onAnimatedTop —— 实测部分工具子页转场它不驱动（停在 0），
    // 折叠药丸/顶栏就静态留在新页面上。加自开动画兜底：以「当前路由是否还在首页」为目标值，
    // 取两者较大值 —— onAnimatedTop 正常驱动时与页面滑动同帧；不驱动时兜底动画保证
    // 顶栏必然跟着旧页退出、返回时再回来。
    // 2026-12-13 用户「平板模式下通过捷径进入小镇助手页时没有显示左侧栏，请补回」：
    // 捷径页（[Route.TownPlayShortcut]）与首页共用左栏（四个 tab 由左栏承载），本不该被推走；
    // 但原判据只认 `is Route.Home`，捷径页一进来就被这条兜底动画整块推出屏幕。
    // 现把捷径页与首页同等对待。
    val isHomeOrTownShortcut = currentRoute is Route.Home || currentRoute is Route.TownPlayShortcut
    val isTownShortcutRoute = currentRoute is Route.TownPlayShortcut
    val railRouteExitProgress = androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isHomeOrTownShortcut) 0f else 1f,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = 300,
            easing = androidx.compose.animation.core.FastOutSlowInEasing,
        ),
        label = "railRouteExit",
    )
    // 捷径页与首页同属「左栏常驻」的路由，这里不再采信 navAnimatedTop，只由兜底动画决定
    //（它在捷径页恒为 0）。首页与其它路由的逻辑原样不动。
    val railProgress = {
        val transitionDriven = if (isTownShortcutRoute) 0f else (navAnimatedTop?.value ?: 0f)
        maxOf(
            transitionDriven,
            railRouteExitProgress.value,
        ).coerceIn(0f, 1f)
    }
    val railShiftPx = { -railWidthPx * railProgress() }
    val showRail = railMounted

    // 内容让位：**不再自己开一条动画**，直接乘组件自己的 morph 连续值
    //（2026-11-25 用户要求「按 Mishka 的契约改」）。
    //
    // Mishka：`LocalTopBarStartInset = (Margin + ExpandedWidth) * railState.progress`。
    // MGAide 之前是 `animateDpAsState(targetValue = if (expanded) 240.dp else 0.dp, tween(320))`：
    // ① 宽度取错（basic 的 240dp，玻璃栏实际 12 + 250 = 262dp）；
    // ② 时间线也不同 —— 组件按自己的 morph spec 变形，页面按 tween(320) 让位，
    //    展开/收起全程两者对不齐，看着就是「左栏和右侧布局相性不好」。
    // 这里返回 lambda：progress 每帧都变，必须在测量阶段读，不能组合期解包。
    val railFootprint = RailFootprintWidth
    val railInset: () -> Dp = {
        // 8.6.635 item 8（2026-12-06 用户「小米相册的做法」）：大屏**竖屏**时左栏悬浮盖上
        // 内容、不再并排推开 —— 让位量恒 0，面板浮在内容之上（绘制顺序天然在其上），
        // 点折叠药丸展开、选中或收起后回到药丸。横屏保持并排让位。
        if (showRail && isWideScreenLandscape) railFootprint * railState.progress else 0.dp
    }

    // 黑胶皮肤：唱片旋转驱动（全 App 唯一驱动源，播放中 10s/圈，暂停停在当前角度）
    val vinylIsPlaying by viewModel.isPlaying.collectAsState()
    com.sennagiapp.mgaide.ui.player.DriveVinylRotation(isPlaying = vinylIsPlaying)

    // 黑胶：一镜到底的"未落定"窗口（含手指按下预热）里暂停旋转。
    // 旋转盘会让 FULL_CONTENT 离屏图层每帧都算"内容有变"，整屏重录（背景流光 / 50dp 高斯 /
    // 歌词 / 进度）叠在容器变形上 —— 这是黑胶样式下过渡掉帧的主因（经典样式封面不转，
    // 内容层只在进度条跳动时才重录）。冻结只有 200~400ms，肉眼几乎无感，结束后从当前角度续转。
    //
    // 8.6.685 起宿主常驻（hasBeenShown），收起态播放界面也留在组合树里 —— 那时旋转同样
    // 没有任何意义（看不见），却会让 FULL_CONTENT 一直"内容有变"，配合收起态补录
    // 变成后台持续重录。所以冻结条件扩成「未落定 **或** 未可见」。
    LaunchedEffect(playerSheetState) {
        snapshotFlow { playerSheetState.needsLayers || !playerSheetState.visibleAtRest }
            .collect { holding ->
                com.sennagiapp.mgaide.ui.player.VinylRotation.transitionHold = holding
            }
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalNavController provides navController) {
        androidx.compose.runtime.CompositionLocalProvider(LocalRailState provides railState) {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalPlayerSheetTransition provides playerSheetState,
                com.sennagiapp.mgaide.ui.player.LocalPlayerSkin
                    provides com.sennagiapp.mgaide.ui.player.rememberPlayerSkin(),
                com.sennagiapp.mgaide.ui.player.LocalVinylDiscStyle
                    provides com.sennagiapp.mgaide.ui.player.rememberVinylDiscStyleState().value,
                LocalPlayerOverlayVisible provides playerOverlayVisible,
                LocalPlayerEditRequest provides playerEditRequest,
            ) {
                androidx.compose.runtime.CompositionLocalProvider(
                    LocalMusicActionSheetTrigger provides musicActionSheetTrigger,
                    LocalQueueSheetOpen provides queueSheetOpen,
                    LocalTownTransferSheetOpen provides townTransferSheetOpen,
                    LocalColdStorageTrigger provides coldStorageTrigger,
                    LocalMediaViewerRoute provides mediaViewerRoute,
                    LocalTownShortcutTab provides townShortcutTab,
                ) {
                // 2026-11-23 用户反馈「新的弹窗我没有看到玻璃效果，而且首页的那几个他们的
                // 层级错误了，应该比底栏要高才对」：
                //
                // 根因是 GlassDialog 换了宿主机制 —— 它走 OverlayDialog（Scaffold 托管的 popup 槽），
                // 不再是旧 WindowDialog 的**独立窗口**。独立窗口天然盖住一切；而 Scaffold 内的
                // popup 层只能盖住**同一个 Scaffold 内部**的内容。本项目根级原本没有 Scaffold，
                // 于是每个页面的弹窗都落在自己的页面 Scaffold 里，被 NavGraph 上那批
                // zIndex(4.2f/4.5f/5f/6f) 的浮层（迷你播放器合成器 / 播放界面 / 音乐操作面板 /
                // 媒体查看器）压住 —— 这就是「弹窗被底栏遮住一部分」。
                //
                // 解法：在这里补一个**根 Scaffold** 当宿主。miuix 的继承链是
                //   Scaffold: rootDialogStates = LocalRootDialogStates.current ?: dialogStates
                // 内层页面 Scaffold 会把 rootDialogStates 继承成根级这一份，内层弹窗
                //（renderInRootScaffold = true 默认）就自动上浮到**根级 popup 槽**渲染，
                // 层级高于上面所有浮层；同时它仍在 Scaffold 体系内，能正常采样 backdrop 出玻璃。
                //
                // contentWindowInsets 归零：根级不参与任何 inset 消费，各页面原本怎么处理仍怎么处理，
                // 避免这里多算一遍导致整体内容位移。
                // 根级浮层状态必须在 Provider **外面**创建，否则 provides 读不到它。
                val rootOverlayState = androidx.compose.runtime.remember {
                    com.sennagiapp.mgaide.ui.components.RootOverlayState()
                }
                androidx.compose.runtime.CompositionLocalProvider(
                    com.sennagiapp.mgaide.ui.components.LocalRootOverlay provides rootOverlayState,
                ) {
                top.yukonga.miuix.kmp.basic.Scaffold(
                    contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                    // 2026-11-28 齐 miuix glass 迁移指南 2.2「子页面 Scaffold 必须传 popupHost = {}，
                    // 否则弹窗落入 pageBackdrop 内触发自采样闪退」：
                    //
                    // 我们这套不是指南的 PageBackdropBox 结构 —— 弹窗走**根 Scaffold 的 popup 槽**，
                    // 而 rootDialogBackdrop 录的是下方那层全屏 Box（NavDisplay + 左栏 + mini +
                    // 播放界面 + 操作面板 + 查看器）。两者是**兄弟节点**，弹窗本来就不在录制子树里，
                    // 所以这里刻意保留默认 popupHost（根级要正常承载弹窗）。
                    //
                    // ⚠️ 若将来把弹窗挂进那层 Box 内部，就必须改成 popupHost = {} 隔离，
                    // 否则会退回 8.6.315 的自采样崩溃。
                    // 已核实：全项目没有任何 material3 Scaffold，GlassDialog 的宿主依赖成立。
                ) { _ ->
                // 2026-11-23：根级采样背板（弹窗用）。
                //
                // 用户截图里弹窗正压在 mini 播放器 + 底栏上方，而页面级背板录的是**页面内容**，
                // 不含 mini/底栏（它们是 zIndex(4.2f) 的兄弟浮层）。采页面背板等于拿"弹窗背后那块
                // 页面"去糊，与身后真实的 mini/底栏对不上，看起来就是"一点没透出来"。
                //
                // 这层 Box 是全屏容器，NavDisplay + 左栏 + mini 合成器 + 播放界面 + 操作面板 +
                // 查看器全在它内部，所以它录下来的就是弹窗身后真实的整屏画面。
                //
                // 弹窗自身不在其中：它经根 Scaffold 的 popup 槽渲染，是这层 Box 的兄弟节点，
                // 不在录制子树里 —— 不会自采样（避开 8.6.315 那个崩溃坑）。
                // 2026-11-23 用户要求「一些顶栏点击会有排序下拉弹窗，那个请更新成miuix新样式」：
                //
                // miuix 的玻璃下拉是**页面内联绘制**的（GlassIconDropdownMenu 内部
                // Box(matchParentSize)），不是独立窗口。画在页面里就会被下面这批
                // zIndex(4.2f/4.5f/5f/6f) 的浮层（mini 播放器 / 播放界面 / 操作面板 / 查看器）
                // 盖住 —— 旧代码因此一律退回独立窗口的 CascadingListPopup。
                //
                // 这里在**最外层**登记一个浮层宿主（放在所有浮层之后，见下方 RootOverlayHost），
                // 顶栏下拉经 MgGlassTopBarDropdown 把渲染上浮到这一层，于是既能用 miuix 的
                // 玻璃材质 + 锚点形变动画，又不会被底栏压住。
                //
                // 采样背板仍用 rootDialogBackdrop（它录的正是弹窗身后整屏真实画面），
                // 且下拉自身不在录制子树里 —— 不会自采样。
                val rootDialogBackdrop = top.yukonga.miuix.kmp.blur.rememberLayerBackdrop()
                // 发布到全局，供所有 MgaideWindowDialog 采样。
                com.sennagiapp.mgaide.ui.components.currentRootDialogBackdrop.value = rootDialogBackdrop
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(rgbGradientPageBase(top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface))
                        // 「编辑样式」按下层四周的深色底。必须挂在这层全屏 Box 上（NavDisplay 在
                        // 状态栏补偿内边距之内，挂在它身上就会漏出顶上那一条亮带）。
                        .stylePreviewPageBackdrop(playerSheetState)
                        .layerBackdrop(rootDialogBackdrop),
                ) {
            // 过渡采样底板：合成器的容器要采样下方列表内容做模糊，
            // 才能让"染色容器"保持模糊材质而不是实色片。声明留在包裹层外，合成器要用。
            //
            // ⚠️ 必须**先铺一层页面底色**再录内容（Mishka `rememberBlurBackdrop()` 同款）：
            // 内容没画到的区域（例如内容让位后左栏那一条、转场时露出的边）在录制结果里是透明的，
            // 采样方（左栏玻璃 / 弹窗 / 播放过渡壳）采到透明就会发灰发黑 —— 这正是左栏在横屏
            // 看着像"一块实色板"的另一半原因（2026-11-25 按 Mishka 契约统一）。
            val sheetBlurSurfaceColor = top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface
            val sheetBlurBackdrop = top.yukonga.miuix.kmp.blur.rememberLayerBackdrop(backgroundColor = sheetBlurSurfaceColor)
            // 2026-11-23 用户反馈「如图还是不透，这个弹窗下面是 mini 播放器和底栏，但是弹窗却
            // 一点没透出来」：
            //
            // 页面级背板（MgListPage/MineScreen 自己那块）录的是**页面内容**，不包含迷你播放器
            // 和底栏 —— 它们在 NavGraph 里是 zIndex(4.2f) 的兄弟浮层，压根不在页面的录制子树里。
            // 所以即便弹窗拿到了页面背板，弹窗压在 mini/底栏上面时，采样到的仍是"页面那块"，
            // 与它身后真实的 mini/底栏对不上；用户看到的就是"一点没透出来"。
            //
            // 这里再建一块**根级背板**：挂在覆盖所有浮层的那层 Box 上（NavDisplay + 左栏 +
            // mini 合成器 + 播放界面 + 操作面板 + 查看器全在里面），弹窗采样它才能透出身后的真实画面。
            //
            // 注意：弹窗自身不在这个 Box 里 —— 它经根 Scaffold 的 popup 槽渲染，是这层 Box 的
            // 兄弟节点，因此不会自采样（避开 8.6.315 那个崩溃坑）。
            // 发布到全局，供所有 MgaideWindowDialog 采样。
            com.sennagiapp.mgaide.ui.components.currentRootDialogBackdrop.value = rootDialogBackdrop
            // 「编辑样式」把「左侧栏 + 页面内容 + 展开侧栏按钮」当成**一整块页面**一起压下去
            //（2026-11-12 用户口径：「点击编辑样式时左侧栏没有跟着右侧内容一起压下去，要作为一个整体一起压」）。
            // 原先 stylePreviewPagePush 只挂在 NavDisplay 上，而横屏左栏是它的兄弟节点：
            // 右半边内容缩成了圆角卡片，左栏却仍铺满全高、不变暗、不带圆角，看着像两块拼在一起。
            // 现在统一包进这个全屏 Box，缩放 / 圆角 / 压暗一次施加；四周露出的深色底仍由外层
            // stylePreviewPageBackdrop 铺满窗口，播放界面浮层在本 Box 之外，不会被牵动。
            // 注意：这层只吃「编辑样式」的 pagePush；二级页一镜到底 morph 的背景模糊
            // 仍在 HomeScreen 内部，左栏按 2026-11-11 口径保持常态，两套效果互不干扰。
            Box(
                Modifier
                    .fillMaxSize()
                    .stylePreviewPagePush(playerSheetState, stylePreviewPageScale),
            ) {
            // 2026-11-25 整体架构（用户「换成整体架构，不要左右分的」
            // +「我进厦门页时的过渡动画还是只有右侧有」）：
            //
            // 之前 NavDisplay 被 railStartInset **收窄成右侧一栏**，
            // 所以页面背景、采样背板、转场动画全都只发生在右半边 ——
            // 顶栏模糊到不了左侧栏、子页转场只在右侧，都是这一个原因。
            //
            // 现在照 Mishka：NavDisplay 铺满整屏（转场/背景/背板都整屏），
            // 左栏作为兄弟节点浮在它上面；页面内容通过 LocalRailContentInset
            // 拿到连续避让量，自己在内部让开侧栏。
            // 2026-11-27 用户口径「现在不需要腾让出左侧放左侧栏了」：
            // 只有**保留左栏覆盖显示**的页面（专辑速听详情 / 我的收藏）才需要内容让位；
            // 其它二级页铺满整屏（左栏此时已随转场退场，不再占位置）。
            // 首页本身仍需让位 —— 左栏就在它左边、内容是并排布局。
            // ⚠️ overlayCoversRail 的语义是「浮层要盖住左栏」（左栏收起），
            // 与「需要让位」相反 —— 它 true 时左栏根本不显示，自然也不该让位。
            // 让位的条件只有两个：首页（左栏与内容并排）、以及保留左栏显示的详情浮层。
            val keepsRailOverlay by com.sennagiapp.mgaide.ui.home.homeOverlayKeepsRail
            // 捷径页与首页共用左栏（横屏），内容同样要让开侧栏，否则左栏盖住页面左侧
            val railTitleFollow = currentRoute is Route.Home || keepsRailOverlay || isTownShortcutRoute
            val railInsetForContent =
                if (railTitleFollow && isWideScreenLandscape) {
                    // 8.6.635 item 8：竖屏悬浮化 —— 让位恒 0（内容不动，面板盖上）；
                    // keepsRailOverlay 页面的标题 alpha 已改直读 railState.progress，不再依赖此值。
                    railState.progress.let { p -> RailFootprintWidth * p }
                } else {
                    0.dp
                }
            androidx.compose.runtime.CompositionLocalProvider(
                com.sennagiapp.mgaide.ui.home.LocalRailContentInset provides railInsetForContent,
                com.sennagiapp.mgaide.ui.home.LocalRailTitleFollow provides railTitleFollow,
                // 编辑悬浮底栏的底距真值：必须 provide 在 NavHost 这一层，NavDisplay 里所有
                // 路由（雷达页 / 我的下载页等）才读得到；只在 HomeScreen 里 provide 的话
                // 独立路由只能拿到默认 9dp，底栏会比歌单页低一截（2026-12-19 用户反馈）。
                com.sennagiapp.mgaide.ui.home.LocalMiniPlayerBottomOffset provides
                    com.sennagiapp.mgaide.ui.home.homeMiniPlayerRestingBottom.value,
            ) {
            // 左栏不再"先于 NavDisplay 绘制 + 靠内容 padding 躲开"，改成 Mishka 的契约：
            // NavDisplay 全出血铺满（自己不做任何左边距），左栏作为它的**兄弟节点、绘制在其之上**，
            // 内容靠 [railStartInset] 在测量期让位（2026-11-25 用户要求「完全照 Mishka 契约」）。
            NavDisplay(
                backStack = navController.backStack,
                onAnimatedTop = { navAnimatedTop = it },
                onBack = { navController.pop() },
                transition = NavTransitions.MiuixDefault,
                effects = NavDisplayEffects(
                    cornerClipRadius = rememberNavSystemCornerRadius(),
                ),
                predictiveBackEnabled = predictiveBackEnabled,
                modifier = Modifier
                    .fillMaxSize()
                    // 采样底板挂在这里：合成器从这块内容里取模糊源
                    //（左栏的玻璃也采它 —— 见下方 SideNavigationRail 的 backdrop 参数）
                    .layerBackdrop(sheetBlurBackdrop)
                    // 内容让位：测量期把内容右移 railInset，节点本身仍全宽
                    //（2026-11-25 从 `padding(start = railContentPad)` 改过来，
                    //  padding 会把节点本身变窄，页面背景/顶栏色带/采样层一起被切掉左边一条）
                    .railStartInset(railInset)
                    // 状态栏显隐补偿：查看器「无顶栏底栏」状态会隐藏系统状态栏，
                    // 而页面内部都按状态栏高度留白 —— 不补偿的话，关闭查看器时
                    // 底下那页会先少一段留白往上缩、等状态栏回来再掉回去（页面弹一下）。
                    // 补偿只在状态栏隐藏时生效，可见时恒为 0（正常状态与改动前完全一致）。
                    // ⚠️ 全屏弹幕**不参与补偿**：它要的是"黑色从第一帧就盖满整个窗口
                    //（含状态栏那一条）"。补偿是加在 NavDisplay 外面的**顶部内边距**，
                    // 条目再怎么向上画也越过不了它 —— 所以对这条路由直接不给补偿。
                    .then(
                        if (currentRoute is Route.FullScreenDanmaku) Modifier
                        else Modifier.stableStatusBarTop()
                    )
                    // 转场页面平移不得画出内容区盖到左侧栏上：左栏在 NavDisplay 之下，
                    // 内容（含 mini 播放器）必须自裁剪在 padding 内
                    // ⚠️ 长文查看器例外：它需要向上溢出状态栏那一条（见条目的 fillFromWindowTop），
                    // 这里若还裁剪，溢出部分会被切掉、顶部又变回空白条。
                    .then(
                        // 满屏页（全屏弹幕 / 长文查看器）需要向上溢出状态栏那一条，
                        // 这里不能再裁剪，否则溢出部分被切掉、顶部又变回空白条。
                        if (currentRoute is Route.LyricBook ||
                            currentRoute is Route.FullScreenDanmaku ||
                            currentRoute is Route.VideoPlayer
                        ) Modifier
                        else Modifier.clipToBounds()
                    ),
                    // 「编辑样式」的「整块页面压下去」已上移到外层包裹 Box（左栏 + 页面 +
                    // 展开按钮一起缩放 / 裁圆角 / 压暗），此处不再重复施加，避免缩放两次。
                    // ⚠️ 不要在这里抬 zIndex"让查看器盖过所有浮层"：
                    // 查看器在本容器内，而弹窗/播放界面在本容器外 —— 抬本容器时，
                    // 容器内**不透明的其它页面**（如首页）会跟着被抬上来，
                    // 把 z=5 的弹窗整个盖死（真机截图证实：飞入时弹窗凭空消失）。
                    // 查看器要盖过浮层，必须与浮层**同层**绘制 —— 见 MusicViewerOverlay。
            ) {
            // ── Root ──────────────────────────────────────────────────────
            entry<Route.Home> { onHomeContent() }
            entry<Route.Quiz> {
                com.sennagiapp.mgaide.ui.onboarding.QuizScreen(
                    onBack = { navController.pop() },
                    onComplete = {
                        onQuizCompleted()
                        navController.pop()
                    }
                )
            }

            // ── Settings (migrated) ───────────────────────────────────────
            entry<Route.Settings> {
                com.sennagiapp.mgaide.ui.settings.SettingsScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsAccount> {
                com.sennagiapp.mgaide.ui.settings.SettingsAccountScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsSyncDevices> {
                com.sennagiapp.mgaide.ui.settings.SettingsSyncDevicesScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.ShareableData> {
                com.sennagiapp.mgaide.ui.settings.ShareableDataScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsTheme> {
                com.sennagiapp.mgaide.ui.settings.SettingsThemeScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsWidgets> {
                com.sennagiapp.mgaide.ui.settings.SettingsWidgetsScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsPreferences> {
                com.sennagiapp.mgaide.ui.settings.SettingsPreferencesScreen(
                    onBack = { navController.pop() },
                )
            }
            // 音频页分类卡片（常规曲库 / 线下Live / 直播切片 / 语音素材）的完整列表页
            // （2026-11-25）。走 NavDisplay 的标准推入转场 —— 用户口径「进入动画参考Melox的
            // 音乐库页进入艺术家那样用常规的miuix进入」；渲染在这个 entry 里，底栏与
            // mini 播放器作为 Scaffold 的兄弟节点继续存在。
            entry<Route.HomeCategory> { route ->
                com.sennagiapp.mgaide.ui.home.HomeCategoryScreen(
                    category = com.sennagiapp.mgaide.ui.home.AudioCategory.fromKey(route.category),
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsDownloads> {
                com.sennagiapp.mgaide.ui.settings.SettingsDownloadsScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsAudio> {
                com.sennagiapp.mgaide.ui.settings.SettingsAudioScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsSongCache> {
                com.sennagiapp.mgaide.ui.settings.SettingsSongCacheScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsPlaybackStyle> {
                com.sennagiapp.mgaide.ui.settings.SettingsPlaybackStyleScreen(
                    onBack = { navController.pop() },
                    onOpenDetail = { skin ->
                        navController.push(
                            com.sennagiapp.mgaide.nav.Route.SettingsPlaybackStyleDetail(skin.name)
                        )
                    },
                )
            }
            entry<Route.SettingsPlaybackStyleDetail> { entry ->
                val skin = remember(entry.skin) {
                    runCatching {
                        com.sennagiapp.mgaide.ui.player.PlayerSkin.valueOf(entry.skin)
                    }.getOrDefault(com.sennagiapp.mgaide.ui.player.PlayerSkin.DEFAULT)
                }
                com.sennagiapp.mgaide.ui.settings.SettingsPlaybackStyleDetailScreen(
                    skin = skin,
                    onBack = { navController.pop() },
                )
            }
            // 设置 → 音频 → 背屏样式（2026-12-15）：仅小米 17/18 Pro 系列有入口。
            entry<Route.SettingsRearScreenStyle> {
                com.sennagiapp.mgaide.ui.settings.SettingsRearScreenStyleScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsColdStorage> {
                com.sennagiapp.mgaide.ui.settings.SettingsColdStorageScreen(
                    onBack = { navController.pop() },
                )
            }
            // 设置 → 数据迁移（2026-11-25 用户「能否做一个导出本质数据.zip，
            // 然后在另一个设备上导入进去做到数据手动迁移」）
            entry<Route.SettingsDataMigration> {
                com.sennagiapp.mgaide.ui.settings.SettingsDataMigrationScreen(
                    onBack = { navController.pop() },
                )
            }
            // 设置 → 账号 → 年度总结（2026-12-06）
            //
            // 2026-12-06 用户「点击继续使用后的缩放动画并没有连贯到桌面，而是会多一个
            // 向右退出的动画，说明你真正的 activity 动画是那个向右退出而已」：
            // 本页在 Compose 层自己做了「放大淡出」，但 pop 时 NavDisplay 还会再跑一遍
            entry<Route.BlockedArtists> {
                com.sennagiapp.mgaide.ui.settings.BlockedArtistsScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.FloatingLyrics> {
                com.sennagiapp.mgaide.ui.settings.FloatingLyricsScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsTools> {
                com.sennagiapp.mgaide.ui.settings.SettingsToolsScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsMine> {
                com.sennagiapp.mgaide.ui.settings.SettingsMineScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsPermissions> {
                com.sennagiapp.mgaide.ui.settings.SettingsPermissionsScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsLanguage> {
                com.sennagiapp.mgaide.ui.settings.SettingsLanguageScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsUpdate> {
                com.sennagiapp.mgaide.ui.settings.SettingsUpdateScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsMcp> {
                com.sennagiapp.mgaide.ui.settings.SettingsMcpScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SettingsFeedback> {
                com.sennagiapp.mgaide.ui.settings.SettingsFeedbackScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.Credits> {
                com.sennagiapp.mgaide.ui.settings.CreditsScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.TermsOfService> {
                com.sennagiapp.mgaide.ui.settings.TermsOfServiceScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.PrivacyPolicy> {
                com.sennagiapp.mgaide.ui.settings.PrivacyPolicyScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.ChangelogList> {
                com.sennagiapp.mgaide.ui.settings.ChangelogListScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.OpenSourceLicenses> {
                com.sennagiapp.mgaide.ui.settings.OpenSourceLicensesScreen(
                    onBack = { navController.pop() },
                )
            }

            // ── Settings / Donate (migrated) ─────────────────────────────
            entry<Route.Donate> {
                com.sennagiapp.mgaide.ui.settings.DonateScreen(
                    // 应用级共享实例：打赏须知确认位由它的设置同步监听器负责盖戳 + 调度云同步
                    viewModel = MGAideApplication.instance.sharedMusicViewModel,
                    onBack = { navController.pop() },
                )
            }
            // ── Component Demos ───────────────────────────────────────────
            entry<Route.DemoListPage> {
                com.sennagiapp.mgaide.ui.settings.DemoListPageScreen(onBack = { navController.pop() })
            }
            entry<Route.DemoContentPage> {
                com.sennagiapp.mgaide.ui.settings.DemoContentPageScreen(onBack = { navController.pop() })
            }
            entry<Route.DemoBottomSheet> {
                com.sennagiapp.mgaide.ui.settings.DemoBottomSheetScreen(onBack = { navController.pop() })
            }
            entry<Route.DemoPopup> {
                com.sennagiapp.mgaide.ui.settings.DemoPopupScreen(onBack = { navController.pop() })
            }
            // ⚠️ 媒体查看器不再走路由（原 entry<Route.LyricBook> 已移除）：
            // 它必须与弹窗/播放界面同层绘制才能盖过它们 —— 见 MediaViewerOverlay。
            // ── 长文模式（漫画 / 文章）的媒体查看器：**真实子页面** ──
            // 与其它子页面共用主导航栈和 MiuixDefault 转场 —— 进入时下一层真实页面
            // 会跟着缩放让位、本页浮动滑入（图片搜索页就是这套）。
            // 以前它渲染在覆盖层里套临时 NavDisplay，下层是空占位，
            // 所以"进入长图页"的转场永远不像子页面。
            // （图片/视频的共享元素飞行仍走覆盖层 MediaViewerOverlay，见 openMediaViewer。）
            entry<Route.LyricBook> { entry ->
                val urls = remember(entry.urlsJson) {
                    runCatching {
                        AppJson.gson.fromJson<List<String>>(entry.urlsJson, object : TypeToken<List<String>>() {}.type)
                    }.getOrDefault(emptyList())
                }
                val titles: List<String>? = remember(entry.titlesJson) {
                    if (entry.titlesJson.isNotEmpty() && entry.titlesJson != "[]") {
                        runCatching {
                            AppJson.gson.fromJson<List<String>>(entry.titlesJson, object : TypeToken<List<String>>() {}.type)
                        }.getOrNull()
                    } else null
                }
                val detailFields: Map<String, String> = remember(entry.detailFieldsJson) {
                    runCatching {
                        AppJson.gson.fromJson<Map<String, String>>(entry.detailFieldsJson, object : TypeToken<Map<String, String>>() {}.type)
                    }.getOrDefault(emptyMap())
                }
                // ⚠️ 打开时铺满整个窗口（含状态栏那一条）。
                //
                // 父层挂着 stableStatusBarTop()：状态栏隐藏时它会给整棵子树补一段顶部内边距，
                // 保证底下那些页面不跟着上移（图片/视频靠这个不跳）。但长图页自己是**满屏页**，
                // 那段补偿会把它顶下去、顶部留出一条底色空白。
                // consumeStatusBarCompensation() 把那段等量吃掉 —— 它与补偿**同在布局阶段**
                // 读同一份 inset，逐帧严格抵消，所以状态栏进出时页面不会抖。
                Box(modifier = Modifier.fillMaxSize().consumeStatusBarCompensation()) {
                    com.sennagiapp.mgaide.ui.home.LyricBookViewer(
                        title = entry.title,
                        urls = urls,
                        startIndex = entry.startIndex,
                        pageTitles = titles,
                        verticalMode = entry.verticalMode,
                        detailFields = detailFields,
                        sourceXhsUrl = entry.sourceXhsUrl,
                        sourceLink = entry.sourceLink,
                        // 走真实路由的都是长文模式（无共享元素起点），srcRect 必为 null
                        srcRect = null,
                        srcRotation = entry.srcRotation,
                        srcCornerRadius = entry.srcCornerRadius,
                        posterUrl = entry.posterUrl,
                        onBack = { navController.pop() },
                    )
                }
            }
            entry<Route.VideoPlayer> {entry -> 
                com.sennagiapp.mgaide.ui.home.VideoPlayerScreen(
                    url = entry.url,
                    onBack = { navController.pop() },
                )
            }
            entry<Route.ListeningHistory> {
                com.sennagiapp.mgaide.ui.history.ListeningHistoryScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.AllListeningStats> {
                // 用导航外层的应用级共享实例（= 历史文件属主），不再 viewModel() 造副本：
                // 副本落盘会把听歌时长清零，且读到的可能是旧快照
                val vm: MusicViewModel = MGAideApplication.instance.sharedMusicViewModel
                val playbackHistory by vm.playbackHistory.collectAsState()
                val listeningStats by vm.listeningStats.collectAsState()
                LaunchedEffect(Unit) {
                    vm.ensurePlaybackHistoryLoaded()
                    vm.ensureListeningHistoryLoaded()
                }
                com.sennagiapp.mgaide.ui.history.AllListeningStatsScreen(
                    listeningStats = listeningStats,
                    playbackHistory = playbackHistory,
                    onBack = { navController.pop() },
                    viewModel = vm,
                )
            }
            // ── Tools ────────────────────────────────────────────────────
            entry<Route.DanmakuDisplay> {
                com.sennagiapp.mgaide.ui.tools.HandheldDanmakuScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.HandheldDanmakuSettings> {
                com.sennagiapp.mgaide.ui.tools.HandheldDanmakuSettingsScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.FullScreenDanmaku> {entry -> 
                // 全屏弹幕：整页纯黑 + 全程隐藏系统栏。
                // 上面 NavDisplay 对这条路由**关掉了状态栏补偿**，所以这里就是真正的
                // 窗口全高 —— 黑底从第一帧起就盖满屏幕顶端，不会先露出根容器底色。
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(androidx.compose.ui.graphics.Color.Black)
                ) {
                    com.sennagiapp.mgaide.ui.tools.FullScreenDanmakuScreen(
                        text = entry.text,
                        fontScale = entry.fontScale,
                        speedScale = entry.speedScale,
                        textColorArgb = entry.textColorArgb,
                        backgroundColorArgb = entry.backgroundColorArgb,
                        orientation = entry.orientation,
                        motion = entry.motion,
                        blink = entry.blink,
                        bold = entry.bold,
                        shakeStrength = entry.shakeStrength,
                        imageResId = entry.imageResId,
                        onBack = { navController.pop() },
                    )
                }
            }
            entry<Route.Xiamen> {
                com.sennagiapp.mgaide.ui.tools.XiamenScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.XiamenSettings> {
                com.sennagiapp.mgaide.ui.tools.XiamenSettingsScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.FeedbackSettings> {
                com.sennagiapp.mgaide.ui.tools.FeedbackSettingsScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.StoreDetail> {entry ->
                val item: com.sennagiapp.mgaide.data.model.DishItem = AppJson.gson.fromJson(entry.itemJson, com.sennagiapp.mgaide.data.model.DishItem::class.java)
                com.sennagiapp.mgaide.ui.tools.StoreDetailScreen(
                    item = item,
                    onBack = { navController.pop() },
                )
            }
            entry<Route.StorePhotos> { entry ->
                val item: com.sennagiapp.mgaide.data.model.DishItem = AppJson.gson.fromJson(entry.itemJson, com.sennagiapp.mgaide.data.model.DishItem::class.java)
                com.sennagiapp.mgaide.ui.tools.StorePhotosScreen(
                    item = item,
                    startIndex = entry.startIndex,
                    onBack = { navController.pop() },
                )
            }
            entry<Route.DeviceRingtone> {
                com.sennagiapp.mgaide.ui.tools.DeviceRingtoneScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.XiaoAi> {
                com.sennagiapp.mgaide.ui.tools.XiaoAiScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.SnackDetail> {entry -> 
                val item: com.sennagiapp.mgaide.data.model.SnackItem = AppJson.gson.fromJson(entry.itemJson, com.sennagiapp.mgaide.data.model.SnackItem::class.java)
                com.sennagiapp.mgaide.ui.tools.SnackDetailScreen(
                    item = item,
                    onBack = { navController.pop() },
                )
            }
            entry<Route.EventInfo> {
                com.sennagiapp.mgaide.ui.tools.EventInfoScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.MemorialDay> {
                com.sennagiapp.mgaide.ui.tools.MemorialDayScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.EventLinkList> {entry -> 
                val links: List<com.sennagiapp.mgaide.ui.tools.EventLink> = AppJson.gson.fromJson(entry.linksJson, object : TypeToken<List<com.sennagiapp.mgaide.ui.tools.EventLink>>() {}.type) ?: emptyList()
                com.sennagiapp.mgaide.ui.tools.EventLinkListScreen(
                    links = links,
                    eventName = entry.eventName,
                    onBack = { navController.pop() },
                )
            }
            entry<Route.ArticleRec> {
                com.sennagiapp.mgaide.ui.tools.ArticleRecScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.Fanart> {
                com.sennagiapp.mgaide.ui.tools.WallpaperCollectionScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.FanartSpecialSection> {entry -> 
                com.sennagiapp.mgaide.ui.tools.WallpaperSpecialSectionScreen(
                    title = entry.sectionTitle,
                    onBack = { navController.pop() },
                )
            }
            entry<Route.FanartSearch> {
                com.sennagiapp.mgaide.ui.tools.FanartSearchScreen(
                    onClose = { navController.pop() },
                )
            }
            entry<Route.Market> {
                com.sennagiapp.mgaide.ui.tools.MarketScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.MarketAppDetail> {entry -> 
                val item: com.sennagiapp.mgaide.data.model.MarketResourceItem = AppJson.gson.fromJson(entry.itemJson, com.sennagiapp.mgaide.data.model.MarketResourceItem::class.java)
                com.sennagiapp.mgaide.ui.tools.MarketAppDetailScreen(
                    item = item,
                    onBack = { navController.pop() },
                )
            }
            entry<Route.MarketResourceDetail> {entry -> 
                val item: com.sennagiapp.mgaide.data.model.MarketResourceItem = AppJson.gson.fromJson(entry.resourceJson, com.sennagiapp.mgaide.data.model.MarketResourceItem::class.java)
                com.sennagiapp.mgaide.ui.tools.MarketResourceDetailScreen(
                    item = item,
                    onBack = { navController.pop() },
                )
            }
            entry<Route.MarketCategory> {entry -> 
                val items: List<com.sennagiapp.mgaide.data.model.MarketResourceItem> = AppJson.gson.fromJson(entry.itemsJson, object : TypeToken<List<com.sennagiapp.mgaide.data.model.MarketResourceItem>>() {}.type) ?: emptyList()
                com.sennagiapp.mgaide.ui.tools.MarketCategoryScreen(
                    title = entry.title,
                    items = items,
                    onBack = { navController.pop() },
                )
            }
            entry<Route.Club> {
                com.sennagiapp.mgaide.ui.tools.ClubScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.GroupRec> {
                com.sennagiapp.mgaide.ui.tools.GroupRecScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.MaoGuaiTown> {
                com.sennagiapp.mgaide.ui.tools.MaoGuaiTownScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.TownPlay> {
                com.sennagiapp.mgaide.ui.tools.MaoGuaiTownPlayScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.TownPlayShortcut> {
                // 快捷方式直达：tab 由底栏（手机）或左栏（平板横屏）承载，
                // 返回键由页面内 BackHandler 直接退出
                com.sennagiapp.mgaide.ui.tools.MaoGuaiTownPlayScreen(
                    onBack = { navController.pop() },
                    shortcutEntry = true,
                )
            }
            entry<Route.TownStatus> {
                com.sennagiapp.mgaide.ui.tools.TownStatusScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.TownGuide> { entry ->
                com.sennagiapp.mgaide.ui.tools.TownGuideScreen(
                    url = entry.url,
                    onBack = { navController.pop() },
                )
            }
            entry<Route.Wiki> {
                com.sennagiapp.mgaide.ui.tools.WikiScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.Links> {
                com.sennagiapp.mgaide.ui.tools.LinksScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.BiliLiveMonitor> {
                com.sennagiapp.mgaide.ui.tools.BiliLiveMonitorScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.CardStyle> {
                com.sennagiapp.mgaide.ui.mine.CardStyleScreen(
                    onBack = { navController.pop() },
                )
            }
            // 「我的」页小部件 → 整屏子页面（2026-11-25 用户「我的页的小部件点进去也是」）：
            // 收藏 / 听歌记录两张卡的落点。页面本体与 HomeScreen 内的形变浮层是同一个 composable，
            // 只是这里走主导航栈（MiuixDefault 整屏推入 + 预测性返回）。
            entry<Route.MineFavoritesDetail> {
                com.sennagiapp.mgaide.ui.home.MineFavoritesRouteScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.MineHistoryDetail> {
                com.sennagiapp.mgaide.ui.home.MineHistoryRouteScreen(
                    onBack = { navController.pop() },
                )
            }
            entry<Route.ExchangeHistory> {
                com.sennagiapp.mgaide.ui.mine.ExchangeHistoryScreen(
                    onBack = { navController.pop() },
                )
            }
                entry<Route.RadarPrivateChat> { entry ->
                    val chatRoute = entry as? Route.RadarPrivateChat
                    com.sennagiapp.mgaide.ui.tools.RadarChatScreen(
                        peerUid = chatRoute?.peerUid.orEmpty(),
                        peerName = chatRoute?.peerName.orEmpty(),
                        peerHost = chatRoute?.peerHost.orEmpty(),
                        onBack = { navController.pop() },
                    )
                }
                entry<Route.RadarBleChat> { entry ->
                    val bleRoute = entry as? Route.RadarBleChat
                    com.sennagiapp.mgaide.ui.tools.RadarChatScreen(
                        peerUid = bleRoute?.peerUid.orEmpty(),
                        peerName = bleRoute?.peerName.orEmpty(),
                        peerHost = "",
                        greetingOnly = true,
                        onBack = { navController.pop() },
                    )
                }
                entry<Route.RadarSettings> {
                    com.sennagiapp.mgaide.ui.tools.RadarSettingsScreen(
                        onBack = { navController.pop() },
                    )
                }
                entry<Route.RadarBlockList> {
                    com.sennagiapp.mgaide.ui.tools.RadarBlockListScreen(
                        onBack = { navController.pop() },
                    )
                }
                entry<Route.Radar> {
                    // 同上：统一用应用级共享实例，避免再产生一个"从未加载历史"的副本
                    val vm: MusicViewModel = MGAideApplication.instance.sharedMusicViewModel
                    val myProfile by vm.mgProfile.collectAsState()
                    com.sennagiapp.mgaide.ui.tools.RadarScreen(
                        onBack = { navController.pop() },
                        myProfile = myProfile,
                    )
                }
            }
            }
            // ── 大屏左栏：全 App 唯一一份 ────────────────────────────────────
            // 2026-11-25 按 Mishka 契约（参考项目 .../ui/navigation/AppNavigation.kt:597）：
            //  · 与 NavDisplay 同级、**绘制在其之上**（不再靠内容让位躲开）；
            //  · 不传 align/fillMaxHeight/background —— 组件自己按 Margin 落位、自己画玻璃；
            //  · backdrop 必须是真实采样源，否则玻璃没内容可采、只能退化成实色板。
            // 二级页不另建实例：selectedIndex 传 -1（见 [SideNavigationRail] 的 override），
            // 点击条目先弹回主路由再切 tab —— 与 Mishka 的 popUntil + 瞬时转场同义。

            // ── 大屏左栏：全 App 唯一一份 ────────────────────────────────────
            // 与 NavDisplay 同级、绘制在其之上；页面内容通过 LocalRailContentInset 让位。
            // 子页面压栈时它按页面 covered 层的同一套参数后退 + 淡出 + 压暗
            //（2026-11-27 用户口径「它没有被压暗是最容易看出独立的原因之一」）。
            if (showRail) {
                // ── 大屏竖屏悬浮侧栏的下层阴影（8.6.642 用户「展开覆盖在上层时下层要
                // 淡入覆盖阴影」）──：竖屏让位恒 0（8.6.635 item 8），内容不动、侧栏悬浮
                // 盖上；照小米相册抽屉口径给下层淡入压暗阴影，点阴影收起侧栏。
                // 横屏侧栏是并排让位形态，不压暗。progress≈0 时不组合（不拦点击）。
                if (railState.progress > 0.01f && !isWideScreenLandscape) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = (0.35f * railState.progress).coerceIn(0f, 1f)
                            }
                            .background(androidx.compose.ui.graphics.Color.Black)
                            .pointerInput(Unit) {
                                detectTapGestures {
                                    railState.expanded = false
                                }
                            },
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .graphicsLayer { translationX = railShiftPx() }
                ) {
                    // 2026-12-13 用户「平板模式下通过捷径进入小镇助手页时没有显示左侧栏，请补回」：
                    // 捷径页横屏时左栏承载小镇助手的四个页签（与页面底栏互斥，见 MaoGuaiTownPlayScreen
                    // 的 tabsOnRail）。点页签只切换页面内容、不弹回首页；真源是 [townShortcutTab]，
                    // 与页面读写同一个值。
                    val onTownShortcutRoute = currentRoute is Route.TownPlayShortcut
                    SideNavigationRail(
                        railState = railState,
                        visibleTabs = if (showToolsPage) listOf(0, 1, 3, 2) else listOf(0, 3, 2),
                        customTabs = if (onTownShortcutRoute) {
                            TownAssistantTabs.mapIndexed { index, tab ->
                                RailTabSpec(
                                    icon = tab.icon,
                                    label = tab.label,
                                    selected = townShortcutTab.intValue == index,
                                )
                            }
                        } else null,
                        selectedTabIndex = if (onTownShortcutRoute) townShortcutTab.intValue else selectedBottomTabIndex,
                        onTabClick = { tabIndex ->
                            if (onTownShortcutRoute) {
                                townShortcutTab.intValue = tabIndex
                                // 竖屏是悬浮抽屉语义，与首页同口径：选中即收起，不挡页面内容
                                if (!isWideScreenLandscape) railState.expanded = false
                            } else {
                                com.sennagiapp.mgaide.ui.home.homeTabClickTick.intValue++
                                viewModel.setSelectedBottomTabIndex(tabIndex)
                                while (navController.backStack.size > 1) navController.pop()
                                if (!isWideScreenLandscape) railState.expanded = false
                            }
                        },
                        // 捷径页由上面的 customTabs 自带选中态，不走「二级页一律无选中」的覆盖
                        selectedIndexOverride = when {
                            onTownShortcutRoute -> null
                            currentRoute is Route.Home -> null
                            else -> -1
                        },
                        onSettingsClick = if (onTownShortcutRoute) {
                            // 捷径页不在主路由栈里，「设置」没有落点 —— 不显示设置入口
                            null
                        } else {
                            {
                                // 8.6.642 用户「大屏竖屏召开左侧栏后点击设置后要收起左侧栏变回顶栏」：
                                // 与 onTabClick 同口径 —— 竖屏悬浮语义下选中即收起（横屏并排保持展开）
                                if (!isWideScreenLandscape) railState.expanded = false
                                com.sennagiapp.mgaide.ui.home.handleRailSettingsClick(navController)
                            }
                        },
                        backdrop = sheetBlurBackdrop,
                    )
                }
            }
            }
            // pagePush Box 到此为止：只包 NavDisplay + 左栏。曾因后续把浮层搬进根级
            // 采样 Box 时闭合点被推后，播放界面浮层被误包进来 —— 「编辑样式」入口下
            // pagePush 0.75 × 预览卡 cardScale 0.75 = 0.56² 双层嵌套（8.6.634 修复）。
            // 共享容器合成器：z 位于压暗层之上、播放界面真实节点之下。
            // 只在 0 < progress < 1 期间接管绘制 —— 静止在两端时各自由自己原地绘制，
            // 所以既没有双重绘制，也不需要在过渡结束后继续持有离屏图层。
            // 外壳底色取容器底色：过渡前 0.2 内由它顶着，迷你内容淡出时露出的是这层而不是列表。
            // 共享容器合成器。
            // z 必须**高于播放界面真实节点**（4f）：合成器读的是离屏图层的当前内容，
            // 排在节点之前画就只能读到上一帧的图层，过渡第一帧会是一块空壳。
            // 播放界面侧在过渡中本来就不原地绘制（见 playerSheetDrawsInPlace），所以
            // 抬高 z 不会造成双重绘制。
            // 静止在两端时合成器不接管，各自由自己原地绘制 —— 所以过渡结束后不留任何常驻图层。
            // 外壳底色取容器底色：前 0.2 内由它顶着，迷你内容淡出时露出的是这层而不是列表。
            // ⚠️ 合成器现在是**真实节点**（按容器矩形 offset/size），不能再给它 fillMaxSize：
            // 所以 fillMaxSize + zIndex 移到外层包裹 Box 上。
            Box(Modifier.fillMaxSize().zIndex(4.2f)) {
                // 外壳底色与合成器的玻璃明暗**必须同源**（[rememberGlassDarkSurface]）：
                // 只看**全局**——应用深浅（系统/设置-主题）∨ 全局 surface 亮度偏暗。
                // 明确**不看播放页局部深浅**（长按编辑面板那档）：那是播放界面自己的临时口味，
                // 不该牵动首页迷你条与展开/收起过渡（2026-10-30 用户口径："过渡态只跟系统和
                // 设置里的全局，不跟播放界面的"）。不同源的话，过渡前段（容器还没被播放界面
                // 背景接管时）会露出一块浅色底。
                val sheetPlayerDark = com.sennagiapp.mgaide.ui.theme.rememberGlassDarkSurface()
                // 采样源必须与静止态**同一块**：优先用 HomeScreen 透出的 screenBackdrop。
                //
                // 原先这里直接传挂在 NavDisplay 上的 sheetBlurBackdrop，而 entry<Route.Home>
                // 的内容就是整个 HomeScreen（含底栏、含 mini 播放器自己）—— 过渡态的玻璃于是
                // 采到「已经带玻璃的底栏 + mini 条」再糊一遍，玻璃叠玻璃，浓度更高、更不透，
                // 与静止态明显不是同一个材质（2026-11-23 用户反馈「过渡态会更模糊，没那么透」）。
                //
                // 参数逐项对齐解决不了这个问题：差异不在参数，在采样源。
                // 读不到时（HomeScreen 还没组合）退回 sheetBlurBackdrop，避免变成实色壳。
                val transitionBackdrop =
                    com.sennagiapp.mgaide.ui.home.homeScreenBlurBackdrop.value ?: sheetBlurBackdrop
                PlayerSheetCompositor(
                    state = playerSheetState,
                    // 浅色档用 surface（页面底色），不再用 surfaceContainer：后者在浅色主题里是纯白，
                    // 过渡时那层壳会顶出一块比页面亮一档的白（2026-11-02 用户口径："过渡态还是白色模糊"）。
                    shellColor = if (sheetPlayerDark) {
                        com.sennagiapp.mgaide.ui.theme.playerScopedMiuixSurface(true)
                    } else {
                        top.yukonga.miuix.kmp.theme.MiuixTheme.colorScheme.surface
                    },
                    backdrop = transitionBackdrop,
                )
            }
            PlayerSheetArtworkOverlay(
                state = playerSheetState,
                // 不能给 fillMaxSize：飞行层是"自己在屏幕上定位的小方块"，
                // 外层一旦固定成整屏，内部 size 就再也设不进去，offset 也会跟着失效。
                modifier = Modifier.zIndex(4.5f),
            )
            // 全屏播放界面浮层：渲染在左栏之上，完全不受左侧栏影响
            FullScreenPlayerOverlay(
                state = playerSheetState,
                viewModel = viewModel,
                onOpenMusicActionSheet = {
                    musicActionSheetTrigger.value = viewModel.currentSong.value
                },
            )
            // ── 歌曲详情弹窗：在播放界面之上，媒体查看器之下 ──
            // 层级：媒体查看器 > 弹窗 > 播放界面。
            //
            // 弹窗在 NavDisplay **之外**（本层），所以能盖住 NavDisplay 内的播放界面；
            // 而查看器打开时整个 NavDisplay 被抬到 z=10（见上面的 NavDisplay modifier），
            // 自然盖过本层 —— 因此弹窗**不需要再降级**，保持常驻即可：
            // 它从不销毁、不复位，查看页打开时只是被 NavDisplay 盖住，返回后又露出来。
            com.sennagiapp.mgaide.ui.home.MusicActionSheetOverlay(
                viewModel = viewModel,
                hideWhenViewerOpen = isFullscreenRoute,
                modifier = Modifier.zIndex(5f),
            )
            // ── 播放列表弹窗（2026-10-28 从播放页搬迁到本层）──
            // 触发：播放页按钮 / mini 播放器队列按钮（都写 LocalQueueSheetOpen）。
            //
            // 2026-11-29 用户「在播放界面呼出会发现它没有显示，下拉关闭播放界面才发现在下面那层」：
            // 原先的假设「走独立 Dialog 窗口，天然盖住播放页」不成立 —— NexioUI 的 DialogLayout
            // 只有在 **Nexio 的 Scaffold 宿主**存在时才挂到 popup 槽；本项目用的是 miuix Scaffold，
            // 不提供 LocalNexioRootDialogStates，于是它退回「就地绘制 + zIndex(1f)」
            //（DialogLayout.kt:32-43），比播放界面（3.9 / 4）、音乐操作面板（5）都低。
            // 从播放页拉起时就被压在下面，关掉播放界面才露出来。
            //
            // 修法与 MusicActionSheetOverlay 同源：外面包一个 zIndex 兄弟节点。
            // 取 5.5f —— 高于播放界面与操作面板，低于媒体查看器（6）与根级浮层宿主（7）。
            // 条件挂载以保住弹窗内部 400ms 退出动画（show=false 后仍需挂载）。
            if (queueSheetOpen.value) {
                val queuePlaylist by viewModel.currentPlaylist.collectAsState()
                val queueCurrentSong by viewModel.displaySong.collectAsState()
                Box(modifier = Modifier.zIndex(5.5f)) {
                    com.sennagiapp.mgaide.ui.home.PlayerQueueSheet(
                        show = queueSheetOpen.value,
                        playlist = queuePlaylist,
                        currentSong = queueCurrentSong,
                        // 2026-12-03 用户「播放列表弹窗在大屏时的大小要和音频页底部自定义
                        // 按钮拉出的自定义弹窗一样」：去掉原来硬塞的 52% 屏高，
                        // 高度改由 NexioUI 外壳按内容/容器上限决定（与 AudioSectionOrderSheet 同口径）。
                        onDismiss = { queueSheetOpen.value = false },
                        onJumpTo = { item -> viewModel.playMusic(item, queuePlaylist) },
                        onMove = { from, to -> viewModel.movePlaylistItem(from, to) },
                        onRemove = { index -> viewModel.removePlaylistItem(index) },
                    )
                }
            }
            // ── 小镇转账弹窗：渲染在本层（NavGraph 根 Box）──
            // 小镇助手页是 showMineSubpageMorph 的 z=1f 覆盖层，mini 播放器（z=3f）恒在其上，
            // 页内就地绘制的 Nexio 弹窗永远盖不过 mini（2026-12-05 用户截图：确认转账按钮被 mini 压住）。
            // 与播放列表弹窗同款修法：挂 zIndex(5.5f) 兄弟节点，入口只写 LocalTownTransferSheetOpen。
            // 身份信息直接读全局 sharedMusicViewModel 的 mgProfile（小镇页 presence 用的是同一份）。
            // 2026-12-16 用户「小镇助手页的转账弹窗没有关闭动画了」：
            // 原先外面套 `if (townTransferSheetOpen.value) { … }`，点关闭瞬间整棵子树卸载，
            // Nexio 壳的退场动画来不及播。改为常驻组合、只驱动 show（与歌曲详情弹窗同做法）。
            Box(modifier = Modifier.zIndex(5.5f)) {
                val townProfile by viewModel.mgProfile.collectAsState()
                com.sennagiapp.mgaide.ui.tools.TownCoinTransferSheet(
                    show = townTransferSheetOpen.value,
                    selfUid = townProfile?.uid?.trim().orEmpty(),
                    selfProfile = townProfile,
                    onDismiss = { townTransferSheetOpen.value = false },
                )
            }
            // ── 媒体查看器：**最高层**（z=6 > 弹窗 5 > 播放界面）──
            // 不走路由、渲染在本层，与弹窗同层竞争 zIndex ——
            // 这样飞行期间（查看器透明）弹窗能透出来，不会凭空消失。
            MediaViewerOverlay(modifier = Modifier.zIndex(6f))
            // 歌曲冷藏弹窗（全局唯一实例）：两个入口（播放界面长按收藏 / 歌曲详情弹窗冷藏行）
            // 都写 coldStorageTrigger，这里统一渲染。WindowDialog 自带独立窗口，天然盖在所有浮层上。
            com.sennagiapp.mgaide.ui.components.ColdStorageDialog(
                show = coldStorageTrigger.value != null,
                target = coldStorageTrigger.value,
                onDismissRequest = { coldStorageTrigger.value = null },
                viewModel = viewModel,
                // 传 NavGraph 自己那块背板（挂在 NavDisplay 上、与本弹窗是兄弟关系）。
                // 不能用全局 currentSecondaryPageBackdrop —— 那是上一个页面的。
                backdrop = sheetBlurBackdrop,
            )
            // ── 根级浮层宿主（顶栏玻璃下拉）──
            // 必须排在上面所有 zIndex 浮层之后，下拉才能盖住底栏 / mini 播放器 / 播放界面。
            // 它们走的是 zIndex 兄弟竞争，而这里靠**绘制顺序**取胜：同一 zIndex 下后画者在上，
            // 且本节点 zIndex 设为 7f 明确高于查看器的 6f。
            com.sennagiapp.mgaide.ui.components.RootOverlayHost(
                state = rootOverlayState,
                modifier = Modifier.zIndex(7f),
            )
            // ── 服务器维护提示（2026-12-16 用户口径：ipcha.json 的「停机维护」）──
            //
            // 挂在根级、zIndex 8f（高于 RootOverlayHost 的 7f 与查看器的 6f）：
            // 任何页面上都盖得住，经 MgaideWindowDialog 走根 Scaffold 的 popup 槽渲染。
            // 常驻挂载（不要用 if 包）：show 由组件内部跟随维护状态驱动，
            // 点「知道了」/ 到点收起时 GlassDialog 才能播退出动画。
            Box(modifier = Modifier.zIndex(8f)) {
                com.sennagiapp.mgaide.ui.components.CloudMaintenanceDialog(
                    onDismiss = { com.sennagiapp.mgaide.ui.components.dismissCloudMaintenance() },
                )
            }
            // ── 未登录每日播放上限提示（2026-12-16 用户「未登录用户只允许一天播放三首歌」）──
            // 与维护弹窗同层常驻挂载、只驱动 show；去登录时跳到账号页（已在账号页则不重复推栈）。
            Box(modifier = Modifier.zIndex(8f)) {
                com.sennagiapp.mgaide.ui.components.PlaybackLimitDialog(
                    onGoLogin = {
                        if (navController.backStack.lastOrNull() !is Route.SettingsAccount) {
                            navController.push(Route.SettingsAccount)
                        }
                    },
                )
            }
                }  // 根 Scaffold 收尾
                }  // CompositionLocalProvider（根级浮层）收尾
            }
            }
        }
    }
    }
}

/**
 * 冷启动后等多久才开始静默预热播放界面。
 *
 * 预热要付 30~60ms 主线程 + 两块全屏离屏纹理（见 `beginIdlePrewarm`）。这个数值是
 * 「首页入场动画跑完 + 首屏曲库/封面基本加载完」与「用户通常不会在 1.2 秒内点开播放器」
 * 之间的折中：
 * - 太短（<600ms）：会跟首页自己的首屏加载抢主线程，启动观感变差；
 * - 太长（>2s）：用户在首页停留不久就点开，预热还没跑，等于没做。
 *
 * 超时/失败都无害 —— 预热纯属优化，没跑成只是退回原来的首次展开路径。
 */
private const val IDLE_PREWARM_DELAY_MS = 1200L

/**
 * 防重复压栈：目标路由已是栈顶时不重复 push。
 * NavDisplay 要求返回栈 contentKey 唯一，重复压栈（快速双击/慢设备转场期间连点）
 * 会直接抛 IllegalArgumentException 闪退——工具页等按钮入口一律走这里。
 */
internal fun NavController?.pushUnique(route: Route) {
    if (this == null) return
    if (backStack.lastOrNull() == route) return
    push(route)
}

@Composable
private fun PlaceholderScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Text("Route pending migration")
    }
}
