package com.sennagiapp.mgaide.ui.home

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.mutableFloatStateOf
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.view.WindowManager
import kotlinx.coroutines.CancellationException
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.MGAideApplication
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.nav.LocalMusicActionSheetTrigger
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.LocalPlayerOverlayVisible
import com.sennagiapp.mgaide.ui.history.ListeningHistoryScreen
import com.sennagiapp.mgaide.nav.LocalQueueSheetOpen
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.ui.components.BottomBarBottomNudge
import com.sennagiapp.mgaide.ui.components.RootOverlay
import com.sennagiapp.mgaide.ui.search.SearchModeEasing
import com.sennagiapp.mgaide.data.mine.MinePlaylist
import com.sennagiapp.mgaide.ui.components.dockFadeBlur
import com.sennagiapp.mgaide.ui.search.glassSearchBarTransition
import com.sennagiapp.mgaide.ui.search.rememberGlassSearchBarAlpha
import com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import com.sennagiapp.mgaide.ui.components.MgBottomBarItem
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.MiniPlayer
import com.sennagiapp.mgaide.ui.components.currentSecondaryPageBackdrop
import androidx.compose.foundation.layout.width
import com.sennagiapp.mgaide.ui.components.playback.LocalPlayerSheetTransition
import com.sennagiapp.mgaide.ui.components.playback.playerSheetDragGesture
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import com.sennagiapp.mgaide.viewmodel.MusicViewModel

/** 底栏 tab：0 = 首页，1 = 曲库，2 = 音乐库，3 = 我的。 */
private const val TAB_HOME = 0
private const val TAB_LIBRARY = 1
private const val TAB_BROWSE = 2
private const val TAB_MINE = 3

/** 「我的」页分区状态（页面级持有，切底栏 tab 不丢失）。 */
private object MineTabState {
    val selected = mutableStateOf(MineTab.Home)
}

/**
 * 本地播放器首页：四 tab（首页 / 曲库 / 音乐库 / 我的）。
 *
 * 页面壳统一走 [MgListPage]（折叠标题 + 渐进式模糊 + 玻璃底栏），底栏与 mini 播放器挂在
 * `floatingBottomContent`（与被采样的内容盒同级，不自采样）。
 *
 * 播放界面本身不在本页 —— 它是 NavGraph 层的 FullScreenPlayerOverlay，
 * 经 [LocalPlayerSheetTransition] 与本页的 mini 共享同一个进度对象。
 */
@Composable
fun HomeScreen(
    viewModel: MusicViewModel = MGAideApplication.sharedMusicViewModel,
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val playerSheet = LocalPlayerSheetTransition.current
    val queueSheetOpen = LocalQueueSheetOpen.current
    val actionSheetTrigger = LocalMusicActionSheetTrigger.current

    val selectedTab by viewModel.selectedBottomTabIndexState.collectAsState()
    val library by viewModel.localLibrary.collectAsState()
    val scanning by viewModel.libraryScanning.collectAsState()
    val loadedOnce by viewModel.libraryLoadedOnce.collectAsState()
    val favorites by viewModel.favoritesList.collectAsState()
    val history by viewModel.playbackHistory.collectAsState()
    val favoriteKeys by viewModel.favoriteKeys.collectAsState()

    val currentSong by viewModel.currentSong.collectAsState()
    val playlist by viewModel.currentPlaylist.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()

    // 首次进入：扫描本地媒体库
    LaunchedEffect(Unit) { viewModel.scanLibrary() }

    val isPhoneLandscape = rememberIsPhoneLandscape()
    // 大屏形态（短边 ≥ 600dp，左栏在位）。提前声明：顶栏搜索钮的显隐要用它判定
    //（MGAide 2026-11-26 口径：竖屏搜索在底栏右侧，顶栏那颗只给平板/大屏）。
    val isWideUiNow = com.sennagiapp.mgaide.ui.home.rememberIsWideUi()

    // ── mini 播放器过渡图层（MiniPlayer 内部按角色登记） ──
    val miniCardLayer = rememberGraphicsLayer()
    val miniContentLayer = rememberGraphicsLayer()
    val density = LocalDensity.current
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    // 屏幕硬件圆角（px）：一镜到底过渡态全程按它裁（视觉半径恒定），对齐 MGAide HomeScreen 850-864。
    // WindowInsets.getRoundedCorner(int) 是 API 31+ 方法，Android 11 及以下会抛 NoSuchMethodError
    //（Error 类型，catch(Exception) 抓不到），所以先按 SDK 版本判一次；拿不到时为 0f（不裁）。
    // 之前这里写死 36.dp，和机器实际圆角对不上，过渡态四角会露出来（2026-12-22 用户反馈）。
    val configuration = LocalConfiguration.current
    val screenCornerRadius = remember(configuration.screenWidthDp, configuration.screenHeightDp) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                val windowMetrics = windowManager.currentWindowMetrics
                val insets = windowMetrics.windowInsets
                @SuppressLint("WrongConstant")
                insets.getRoundedCorner(0)?.radius?.toFloat() ?: 0f
            } catch (_: Exception) {
                0f
            }
        } else {
            0f
        }
    }
    val screenHeightState = rememberUpdatedState(screenHeightPx)
    val miniDragGesture = remember(playerSheet) {
        playerSheet?.let { Modifier.playerSheetDragGesture(it) { screenHeightState.value } } ?: Modifier
    }

    // 播放界面打开时，系统返回先关播放界面（含预测性返回的逐帧进度）
    val playerOverlayVisible = LocalPlayerOverlayVisible.current
    val playerOverlayOpen = playerOverlayVisible.value
    PredictiveBackHandler(enabled = playerOverlayOpen) {
        try {
            it.collect { }
            playerSheet?.close()
        } catch (_: CancellationException) {
        }
    }

    // ── 底栏高度口径（与 MGAide 一致）：胶囊可见上沿到屏幕底，由 MgBottomBar 实测回报 ──
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var bottomBarHeight by remember {
        mutableStateOf(
            top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults.Height +
                maxOf(24.dp, navBottom) - BottomBarBottomNudge
        )
    }
    // ⚠️ 不要再加 navBottom —— bottomBarHeight 已包含导航条；负 padding 会闪退，必须 coerceAtLeast
    val miniBottom = (bottomBarHeight + 4.dp).coerceAtLeast(0.dp)
    SideEffect { homeMiniPlayerRestingBottom.value = miniBottom }

    val hasMusic = currentSong != null && playlist.isNotEmpty()
    val currentKey = currentSong?.stableKey()

    // mini 播放器左右滑动时显示「将要切到的那首」（MGAide 同款），首/尾曲为 null
    val currentSongKey = currentSong?.stableKey()
    val miniPlaylistIndex = playlist.indexOfFirst { it.stableKey() == currentSongKey }
    val previousOfCurrent = if (miniPlaylistIndex > 0) playlist[miniPlaylistIndex - 1] else null
    val nextOfCurrent = if (miniPlaylistIndex in 0 until playlist.lastIndex) playlist[miniPlaylistIndex + 1] else null

    // 模板背板桥接到 homeScreenBlurBackdrop，让 NavGraph 的播放页过渡合成器采到同一块画面
    val templateBackdrop = currentSecondaryPageBackdrop
    SideEffect { homeScreenBlurBackdrop.value = templateBackdrop.value }
    DisposableEffect(templateBackdrop) {
        onDispose { if (homeScreenBlurBackdrop.value === templateBackdrop.value) homeScreenBlurBackdrop.value = null }
    }

    // 「我的」页照抄 MGAide MineScreen：无标题（大标题就是下面那组小部件），紧凑条 + 玻璃按钮。
    val isMineTab = selectedTab == TAB_MINE
    val title = when (selectedTab) {
        TAB_LIBRARY -> tr("曲库", ja = "ライブラリ", en = "Library", hk = "曲庫")
        TAB_BROWSE -> tr("音乐库", ja = "ミュージック", en = "Browse", hk = "音樂庫")
        TAB_MINE -> ""
        else -> "VibeMus"
    }

    // ── 曲库页：排序 / 视图模式状态（持久化到 Settings prefs） ──
    val prefs = remember { context.getSharedPreferences(com.sennagiapp.mgaide.data.local.PrefsFiles.Settings, Context.MODE_PRIVATE) }

    // ── 播放界面首次使用引导（照 MGAide 搬，见 PlayerGuideDialog）──
    // 触发条件 = 播放界面静止铺满（playerSheet.visibleAtRest，过渡/拖拽中不算）持续 1 秒。
    // 弹出后若用户收回播放界面，弹窗跟着关（不悬在首页上），下次展开仍会再提醒。
    var showPlayerEditGuide by remember { mutableStateOf(false) }
    LaunchedEffect(playerSheet, prefs) {
        if (prefs.getBoolean("player_edit_guide_shown", false)) return@LaunchedEffect
        snapshotFlow { playerSheet?.visibleAtRest == true }
            .distinctUntilChanged()
            .collectLatest { atRest ->
                if (!atRest) {
                    showPlayerEditGuide = false
                    return@collectLatest
                }
                delay(1000L)
                // 1 秒内被收回（atRest 已翻回 false）会走 cancel，不会走到这里
                if (!prefs.getBoolean("player_edit_guide_shown", false)) showPlayerEditGuide = true
            }
    }
    var sortMode by rememberSaveable {
        mutableStateOf(
            prefs.getString(KEY_SORT_MODE, null)?.let { runCatching { MusicLibrarySortMode.valueOf(it) }.getOrNull() }
                ?: MusicLibrarySortMode.TitleAsc
        )
    }
    var viewMode by rememberSaveable {
        mutableStateOf(
            if (prefs.getBoolean(KEY_GRID_VIEW, false)) LibraryViewMode.Grid else LibraryViewMode.List
        )
    }
    val displayedLibrary = remember(library, sortMode) { sortLibrarySongs(library, sortMode) }

    // 曲库宫格列数（按屏宽自适应）
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val gridReflow = rememberGridReflowState()
    val gridColumns = libraryGridColumns(screenWidthDp)

    // ── 音乐库页：专辑 / 艺术家分组 ──
    val albums = remember(library) { groupByAlbum(library) }
    val artists = remember(library) { groupByArtist(library) }

    // ── 首页板块顺序 / 显隐（MGAide：持久化到 Settings prefs） ──
    var sectionOrder by remember {
        mutableStateOf(HomeSection.fromPrefs(prefs.getString(KEY_SECTION_ORDER, null)))
    }
    var sectionHidden by remember {
        mutableStateOf(HomeSection.hiddenFromPrefs(prefs.getString(KEY_SECTION_HIDDEN, null)))
    }
    var sectionSheetOpen by rememberSaveable { mutableStateOf(false) }
    // 歌词块状态：页面级持有（进程级缓存），只有重启 / 下拉刷新才换歌
    val lyricPreview = rememberLyricPreview(library, homeRandomSeed.intValue)

    // ── 搜索浮层状态（照抄 MGAide：查询词 / 搜索记录 / 待删除的记录） ──
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchHistory by remember { mutableStateOf(com.sennagiapp.mgaide.data.search.SearchPrefs.history(context)) }
    var searchDeletingQuery by remember { mutableStateOf<String?>(null) }

    // ── 「我的」页分区状态 ──
    val mineTab = MineTabState.selected
    var minePlaylistDialogOpen by rememberSaveable { mutableStateOf(false) }
    // 我的歌单：MinePlaylistStore.revision 驱动实时读（新建 / 添加到 / 移除后自动刷新）
    val minePlaylistRevision by com.sennagiapp.mgaide.data.mine.MinePlaylistStore.revision.collectAsState()
    val minePlaylists = remember(minePlaylistRevision) {
        com.sennagiapp.mgaide.data.mine.MinePlaylistStore.load(context)
    }
    // ── 「我的」页小部件编辑态（MGAide MineScreen 1110-1140 同口径）──
    var mineWidgetEditing by rememberSaveable { mutableStateOf(false) }
    var mineWidgetAddSheet by rememberSaveable { mutableStateOf(false) }
    // 布局被添加弹窗改写后的版本号：变化时网格丢掉内存 order 重读 SP（MGAide widgetLayoutRevision 同口径）
    var mineWidgetLayoutRevision by remember { mutableIntStateOf(0) }
    // 网格上报的「可视区最左上可用槽位」与落点矩形（添加弹窗飞行终点 / 插入下标）
    var mineInsertSlot by remember { mutableStateOf<Pair<Int, Rect>?>(null) }
    var mineAddSlotBounds by remember { mutableStateOf<Rect?>(null) }
    // 正在等飞行卡落地的新卡 id：落地那一帧才显形（MGAide pendingRevealId 同口径）
    var minePendingRevealId by remember { mutableStateOf<String?>(null) }
    val isMineTabNow = selectedTab == TAB_MINE
    BackHandler(enabled = isMineTabNow && mineWidgetEditing && !mineWidgetAddSheet) {
        mineWidgetEditing = false
    }
    LaunchedEffect(mineWidgetEditing) {
        if (!mineWidgetEditing && mineWidgetAddSheet) mineWidgetAddSheet = false
    }

    // ── 「我的」页卡片 → 二级页 一镜到底（MGAide HomeScreen 915-1057 / 1089-1140 同款）──
    //
    // 形变背景不是实时页面，而是**点击那一帧冻结的整页快照**（内容层 + chrome 层两张纹理）：
    // 形变期间实时页面不再绘制，只对这两张纹理做 0.9 缩放 + 5px 模糊 —— 每帧缩放并模糊
    // 整棵 HomeScreen 等于每帧重建一层全屏离屏层，是掉帧第一来源（MGAide 2026-11-17 口径）。
    //
    // 预测性返回时看到的背景就是这张快照：冻页前先把源卡 alpha 0 压上再回读，快照里
    // 不留原位卡片（MGAide 2026-11-11 / 11-28 两次修的都是这个）。VibeMus 此前用实时页面
    // 缩放，源卡又只在歌单路径隐藏，返回时原位卡片就露出来了。
    var playlistMorphTarget by remember { mutableStateOf<MinePlaylist?>(null) }
    var playlistMorphBounds by remember { mutableStateOf<Rect?>(null) }
    // ── 「我的」页听歌记录卡 → 听歌记录页 一镜到底 ──
    var historyMorphOpen by remember { mutableStateOf(false) }
    var historyMorphBounds by remember { mutableStateOf<Rect?>(null) }
    // ── 「我的」页我的收藏卡 → 我的收藏页 一镜到底 ──
    var favoritesMorphOpen by remember { mutableStateOf(false) }
    var favoritesMorphBounds by remember { mutableStateOf<Rect?>(null) }
    // 任一 morph 浮层打开中
    val anyMorphPageOpen = playlistMorphTarget != null || historyMorphOpen || favoritesMorphOpen
    // 正在 morph 的源卡 id（mineContent 据此让那张卡原位 alpha 0 占位）。
    //
    // 由「卡片快照就绪」驱动，而不是按帧数延后（2026-12-22 实时形变）：浮层在快照回来前整层
    // 不画（MorphPageShell.snapshotPending，否则会露出 pageBackground 白底 —— 那就是闪白），
    // 源卡如果按固定帧数先隐藏，中间就有一帧「卡片没了、浮层也没画」的空窗。
    // 现在两者都挂在 morphCardSnapshot 上：快照赋值那一帧，浮层开始画（位图正好盖在源卡位置），
    // 源卡同一帧隐藏 —— 重组里同时生效、同帧绘制，没有空窗也没有白底。
    val mineMorphTargetId: String? = when {
        playlistMorphTarget != null -> playlistMorphTarget!!.id
        historyMorphOpen -> "history"
        favoritesMorphOpen -> "favorites"
        else -> null
    }
    var morphCardSnapshot by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    // 收回形变已落位、浮层正在淡出：源卡提前现身，浮层在它上面淡出（交叉过渡，不硬切）
    var morphCloseSettled by remember { mutableStateOf(false) }
    val mineMorphWidgetId: String? =
        if (morphCardSnapshot != null && !morphCloseSettled) mineMorphTargetId else null
    val morphScope = rememberCoroutineScope()
    // 设置里的两个开关（MGAide HomeScreen 4256-4329 同口径，2026-12-22 用户「我的页这些小部件
    // 展开/关闭没接入设置里的预测性返回开关」）：
    //  · 一镜到底开关 → useMorphAnimation：关掉走滑入降级，不从卡片放大
    //  · 预测性返回开关 → gestureEnabled：关掉退回 BackHandler，返回直接关闭、不跟手
    val morphTransitionEnabled by com.sennagiapp.mgaide.ui.theme.rememberMorphTransitionEnabledState()
    val predictiveBackEnabled by com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState()
    // 主内容层 / 卡片截图层（MGAide 同名；实时形变下 chrome 录制层与整页快照已不再使用）
    val mainGraphicsLayer = rememberGraphicsLayer()
    val morphCardCaptureLayer = rememberGraphicsLayer()
    val morphBackgroundScale = remember { Animatable(1f) }
    val managePageBlurRadius = remember { Animatable(0f) }
    // 展开放行闸门：卡片快照就绪前浮层停在起点卡态（LocalMorphPageStarted）
    var morphAnimStarted by remember { mutableStateOf(false) }
    // 主内容层按需录一帧（写 token 才录），平时不每帧录整页
    var mainLayerCaptureToken by remember { mutableIntStateOf(0) }
    var mainLayerRecordedToken by remember { mutableIntStateOf(0) }
    // 主内容盒在窗口里的偏移（卡片 bounds 是窗口坐标，截图时要减掉）
    var contentWindowOffsetX by remember { mutableFloatStateOf(0f) }
    var contentWindowOffsetY by remember { mutableFloatStateOf(0f) }
    // 列表层相对主内容盒的左侧 inset（大屏侧栏让位；手机为 0）
    val mainListStartInsetPx = with(density) { com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current.toPx() }

    // mini 播放器一镜到底时的下沉位移（MGAide HomeScreen 945 / 1075 同款）：
    // 底栏在缩放盒里、随整页一起被压走；mini **留在缩放盒外**（见下方根 Box 下的 mini 节点），
    // 不被缩放，只靠自己这段位移往下挪 —— 「mini 留下来且下移，不是跟着底栏一起压走」
    //（2026-12-22 用户口径）。
    val miniPlayerMorphOffsetY = remember { Animatable(0f) }
    val miniPlayerMorphTargetPx = with(density) {
        val navBarsPx = WindowInsets.navigationBars.getBottom(this)
        val restOffsetPx = 64.dp.toPx() + navBarsPx - 12.dp.toPx()
        (restOffsetPx - 10.dp.toPx()).coerceAtLeast(46.dp.toPx())
    }

    /** 把主内容层里 [left, top, width, height]（窗口坐标）那块裁成位图（MGAide captureCardSnapshot）。 */
    suspend fun captureCardSnapshot(left: Float, top: Float, width: Float, height: Float): android.graphics.Bitmap? =
        try {
            mainLayerCaptureToken++
            withFrameNanos { }
            withFrameNanos { }
            // 快照层录的是 LazyColumn（左侧让出侧栏 inset），原点要再右移 inset
            val x = (left - contentWindowOffsetX - mainListStartInsetPx).toInt().coerceAtLeast(0)
            val y = (top - contentWindowOffsetY).toInt().coerceAtLeast(0)
            val w = width.toInt().coerceAtLeast(1)
                .coerceAtMost((mainGraphicsLayer.size.width - x).coerceAtLeast(1))
            val h = height.toInt().coerceAtLeast(1)
                .coerceAtMost((mainGraphicsLayer.size.height - y).coerceAtLeast(1))
            morphCardCaptureLayer.record(density, LayoutDirection.Ltr, IntSize(w, h)) {
                translate(-x.toFloat(), -y.toFloat()) { drawLayer(mainGraphicsLayer) }
            }
            // 回读前等一帧：record 只是入队，层要下一帧才光栅化到位，立即 toImageBitmap 可能拿到空层
            withFrameNanos { }
            morphCardCaptureLayer.toImageBitmap().asAndroidBitmap()
        } catch (e: Exception) {
            android.util.Log.w("VibeMus", "captureCardSnapshot failed", e)
            null
        }

    /**
     * 放行形变（实时形变：不冻页、不回读整页快照）。
     * 浮层首帧以「起点卡态」上屏、卡片快照盖住源卡之后，再放行展开动画。
     */
    suspend fun releaseMorph() {
        withFrameNanos { }
        withFrameNanos { }
        morphAnimStarted = true
    }

    /**
     * 浮层已移除后的背景收尾（实时形变）。
     *
     * 正常关闭不走这里：closeMorph 的回程 tween 与浮层收起同为 320ms，浮层落地那一刻背景
     * 刚好回到 1/0。这里只兜底「回程被新的打开打断」—— 值停在半路时才归位。
     */
    suspend fun clearPageSnapshots() {
        if (morphBackgroundScale.value != 1f && !morphBackgroundScale.isRunning) morphBackgroundScale.snapTo(1f)
        if (managePageBlurRadius.value != 0f && !managePageBlurRadius.isRunning) managePageBlurRadius.snapTo(0f)
    }

    fun startMorph(bounds: Rect) {
        morphScope.launch {
            morphAnimStarted = false
            morphCloseSettled = false
            // 先裁源卡快照（此时源卡还在原位，录到的是它的真实画面）
            morphCardSnapshot = captureCardSnapshot(bounds.left, bounds.top, bounds.width, bounds.height)
            // 浮层已在组合（首帧以卡态上屏 + 卡片快照盖住源卡）；放行
            releaseMorph()
            launch { morphBackgroundScale.animateTo(MORPH_BACKGROUND_SHRINK, tween(560, easing = FastOutSlowInEasing)) }
            launch { managePageBlurRadius.animateTo(MORPH_BACKGROUND_BLUR_DP, tween(560, easing = FastOutSlowInEasing)) }
            // mini 留在缩放盒外，自己往下挪（MGAide 560ms 同款）
            launch { miniPlayerMorphOffsetY.animateTo(miniPlayerMorphTargetPx, tween(560, easing = FastOutSlowInEasing)) }
        }
    }

    fun closeMorph() {
        // 回程与浮层收起同长（MorphTransition.MORPH_EXIT_MILLIS = 320）：之前用 560ms，
        // 浮层 320ms 落地后背景还有 240ms 在缩，onBack 一到就 snapTo —— 用户看到的就是
        // 「关闭时动画快结束那一段直接跳脱到结尾」（2026-12-22）。
        morphScope.launch {
            morphBackgroundScale.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
        }
        morphScope.launch {
            managePageBlurRadius.animateTo(0f, tween(320, easing = FastOutSlowInEasing))
        }
        // mini 回程（MGAide 350ms 同款）
        morphScope.launch {
            miniPlayerMorphOffsetY.animateTo(0f, tween(350, easing = FastOutSlowInEasing))
        }
    }
    fun closePlaylistMorph() = closeMorph()
    fun closeHistoryMorph() = closeMorph()
    fun closeFavoritesMorph() = closeMorph()
    // 编辑态隐藏底栏与 mini 播放器（走 dock 曲线）。
    // 一镜到底**不**走这里：底栏 + mini 要随实时页面一起缩放（MGAide 同款），
    // 不能用搜索态那套模糊淡出，否则就成了「消失」而不是「下沉」。
    val hideBottomUi = isMineTabNow && mineWidgetEditing

    // ── 搜索态退场动画（MGAide HomeScreen 2716-2776 同款）──
    // 顶栏/页面退场透明度（官方 rememberGlassSearchBarAlpha）：进搜索时顶栏与内容一起淡出，
    // 搜索浮层淡入 —— 这就是「联动」的来源，不接这个顶栏会纹丝不动。
    val glassSearchBarAlpha = rememberGlassSearchBarAlpha(searchExpanded)
    // 底栏 / mini 退场：照搬搜索浮层关闭钮那套官方双曲线
    // ① 几何进度 tween(400, SearchModeEasing)：把 1 秒弹簧压进 400ms 的近临界阻尼解析解
    // ② 模糊进度 tween(150, Linear)：进搜索立即起糊；出搜索延迟 100ms 再从糊到清
    // 搜索态与编辑态合并成一个驱动布尔，两条路径共用同一组曲线与参数（MGAide 2026-11-24）。
    val glassDockTransition = updateTransition(hideBottomUi || searchExpanded, label = "glassDock")
    val glassDockProgress by glassDockTransition.animateFloat(
        transitionSpec = { tween(durationMillis = 400, easing = SearchModeEasing) },
        label = "glassDockProgress",
    ) { if (it) 1f else 0f }
    val glassDockBlurProgress by glassDockTransition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = 150,
                delayMillis = if (targetState) 0 else 100,
                easing = LinearEasing,
            )
        },
        label = "glassDockBlurProgress",
    ) { if (it) 1f else 0f }
    // 「已经完全收起来了」—— 用动画进度判定，收放动画本身照常播；
    // 只有进度真跑完才把底栏 / mini 挪出命中区。
    val bottomBarDockedAway by remember { derivedStateOf { glassDockProgress >= 0.999f } }
    // 内容区上移进度：比淡出稍慢（220ms 缓出），让「滑走」看得出来
    val glassContentShift by animateFloatAsState(
        targetValue = if (searchExpanded) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "glassContentShift",
    )

    // 「我的」页编辑态常亮压暗（MGAide MineScreen editDim 同口径，2026-11-14 用户口径
    // 「只要处于编辑状态就一直压暗，即便小部件弹窗收了起来」；0.40 嫌太深，改淡一档到 0.20）。
    // 目标值挂编辑态而不是弹窗下沉进度：弹窗收起后编辑态仍在，压暗就该继续；
    // animateFloatAsState 过渡，进出编辑态不硬切；alpha 在绘制阶段读取，只重绘不重组整页。
    val mineEditDim by animateFloatAsState(
        targetValue = if (isMineTabNow && mineWidgetEditing) 1f else 0f,
        animationSpec = tween(durationMillis = 240, easing = LinearOutSlowInEasing),
        label = "mineEditDim",
    )

    // ── 小部件拖动光晕（MGAide MineScreen 3876-3891 同款）──
    // 网格只写光心 / 半径 / 被拖卡矩形；绘制在页面层：拖动期间把整页列表内容录进
    // glowLayer 当 alpha 遮罩，光只落在已绘制的内容像素上（卡与卡之间不上光），
    // 并把被拖卡自身矩形抠掉（2026-11-14 用户口径「卡面不上光，只照亮周围控件」）。
    val mineDragGlow = remember { com.sennagiapp.mgaide.ui.home.MineDragGlowState() }
    val mineGlowLayer = rememberGraphicsLayer()
    var mineGlowLayerWindow by remember { mutableStateOf(Offset.Zero) }
    var mineGlowOverlayWindow by remember { mutableStateOf(Offset.Zero) }
    val mineGlowPlusPaint = remember { Paint().apply { blendMode = BlendMode.Plus } }
    val mineGlowMaskPaint = remember { Paint().apply { blendMode = BlendMode.DstIn } }
    val mineGlowCardPath = remember { Path() }

    // 一镜到底期间 mini 的采样背板（见下方「一镜到底采样背板」包装盒）。
    // 高级材质关闭时不建背板：mini 走 MiniPlayer 内建的实色路径，与平时关闭态一致。
    val morphMiniBackdrop = if (com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled.current) {
        top.yukonga.miuix.kmp.blur.rememberLayerBackdrop(
            backgroundColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface),
        )
    } else {
        null
    }

    // 根 Box：MgListPage 与搜索浮层是兄弟节点，浮层盖在最上（MGAide 同款：zIndex 21f）
    Box(modifier = Modifier.fillMaxSize()) {
    // ── 一镜到底实时背景形变（2026-12-22 用户口径「改成实时，不靠截图」）──
    // MGAide 的做法是冻结整页快照后对快照做 0.9 缩 + 5px 模糊（MorphPageBackdrop）；
    // 这里按用户要求改为：形变期间实时页面照常绘制，整页挂 graphicsLayer 缩放 + 模糊。
    // 模糊用 dockFadeBlur 无条件挂（它内部 blur <= 0.5 时直接 drawContent，零开销路径）：
    // 之前按 `managePageBlurRadius.value > 0.01f` 在组合期选 modifier，Animatable 起步那一帧
    // 还是 0、走的是空 Modifier 分支，之后动画值变了却不一定重组成有模糊的那支（2026-12-22 用户「实时的确实不错，不过没有模糊」）。
    // ── 一镜到底采样背板（2026-12-23 用户「进入小组件二级页的 mini 没有阴影没有模糊、描边也和外面不一样」）──
    // 之前形变期间直接给 mini 置空采样源，MiniPlayer 走的是低版本降级分支（实色 + 自绘细描边、
    // 不经 glassPanel），材质与平时整个换了一套。现在把「缩放盒 + 三个一镜到底浮层」包进同一块
    // 背板，mini 在包装盒**外**（兄弟节点、不自采样），形变期间采这块：玻璃 / 投影 / 描边全程同一条路径。
    // 只在形变期间录制（平时 mini 采 MgListPage 的页面背板，这里零开销）。
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (morphMiniBackdrop != null && anyMorphPageOpen) Modifier.layerBackdrop(morphMiniBackdrop) else Modifier),
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val s = morphBackgroundScale.value
                scaleX = s
                scaleY = s
            }
            .dockFadeBlur(
                progress = { 0f },
                // MGAide 口径 5dp（MorphPageBackdrop 里 managePageBlurRadius × density）
                blurPx = { managePageBlurRadius.value * density.density },
                scale = { 1f },
            ),
    ) {
    // 主内容盒：平时一帧都不录（零开销），写 token 才录一帧供卡片截图回读（实时形变不冻页）
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                // morph 期间不更新原点，否则横屏 / 回弹时快照坐标会偏
                if (!anyMorphPageOpen) {
                    val winPosition = coordinates.positionInWindow()
                    contentWindowOffsetX = winPosition.x
                    contentWindowOffsetY = winPosition.y
                }
            },
            // 卡片快照不在这里录（2026-12-23 用户「一镜到底展开时若上层有内容会一起捕捉进去，
            // 只捕捉悬浮层以下的内容」）：这一层包含悬浮底栏 / 顶栏，录进去后快照里会带着
            // 底栏的「我的」「音乐库」等，与实时底栏叠成重影。改到下方 contentDrawWith ——
            // LazyColumn 自己那一层，悬浮层都画在它之上，录不进去。
    ) {
    MgListPage(
        title = title,
        onBack = {},
        showTopBar = true,
        // 「我的」页不折叠（MGAide：expandable = false，title/largeTitle 都是空串）
        showLargeTitle = !isMineTab,
        enableBlur = true,
        hideBackButton = !isMineTab,
        // 进搜索态：顶栏只让**自己的内容层**缩放 0.9 + 50px 模糊 + 淡出（小米官方新做法）。
        // 挂 contentModifier 而不是整条顶栏：背景 band 不跟着缩放，否则像抽搐。
        topBarContentModifier = Modifier.glassSearchBarTransition(searchExpanded) {
            glassSearchBarAlpha.value
        },
        // 内容区退场：上移 40dp + 同步淡出。位移单独走 220ms 缓出，比 150ms 的淡出稍慢，
        // 视觉上才是「往上滑走」而不是「原地消失」。
        contentTransitionModifier = Modifier.graphicsLayer {
            alpha = glassSearchBarAlpha.value
            translationY = -40.dp.toPx() * glassContentShift
        },
        titleCrossfadeKey = selectedTab,
        // 「我的」页小部件编辑态压暗（MGAide MineScreen editDim 同层级）：
        // 压暗层垫在 LazyColumn **之下**，只压页面底色；头像 / 胶囊 / 卡片网格 / 顶栏 /
        // 完成胶囊都画在它上面，颜色不变。MGAide 里它是背景盒中 LazyColumn 的前一个兄弟节点。
        contentUnderlay = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val dim = mineEditDim * 0.20f
                        if (dim > 0.001f) {
                            drawRect(androidx.compose.ui.graphics.Color.Black.copy(alpha = dim))
                        }
                    },
            )
        },
        // 光晕遮罩快照（MGAide 4099-4109 同款）：挂在 LazyColumn 的 drawWithContent，
        // 拖动期间把整页列表内容录进 glowLayer；只在 maskActive 翻转与内容重绘时重录，
        // 光心跟手不 invalidate 本层（否则每帧重录整页，卡越多越掉帧）。
        contentDrawWith = {
            // record 的 lambda 是 CanvasDrawScope，里面的 drawContent() 会解析到内层接收者；
            // 先把外层 ContentDrawScope 的 drawContent 存成局部值再进 record。
            val scope = this
            if (mineDragGlow.maskActive) {
                mineGlowLayer.record { scope.drawContent() }
            }
            // 一镜到底卡片快照：只录列表内容（悬浮底栏 / 顶栏 / mini 都在这层之上，不会被录进去）。
            // 平时不录，写 token 才录一帧（实时形变不冻页）。
            if (mainLayerCaptureToken != mainLayerRecordedToken) {
                mainGraphicsLayer.record { scope.drawContent() }
                mainLayerRecordedToken = mainLayerCaptureToken
            }
            drawContent()
        },
        // 曲库页：歌曲数放到折叠标题的副文本区（Miuide 顶栏 bottomContent 槽，随标题折叠上移）
        topBarBottomContent = if (selectedTab == TAB_LIBRARY && displayedLibrary.isNotEmpty()) {
            {
                LibrarySongCountSubtitle(count = displayedLibrary.size)
            }
        } else null,
        bottomContentPadding = miniBottom + 72.dp + 12.dp,
        // 顶栏左侧导航槽：仅「我的」页放「新建歌单」（MGAide 的 navigationIcon 槽位，左上角）
        navigationIcon = if (isMineTab) {
            {
                GlassIconButton(onClick = { minePlaylistDialogOpen = true }) {
                    Icon(
                        imageVector = MgaideIcons.Add,
                        contentDescription = tr("新建歌单", ja = "新規プレイリスト", en = "New playlist", hk = "新建歌單"),
                        tint = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        } else null,
        // 顶栏右侧操作：曲库 → 排序钮；我的 → 设置钮。
        // 搜索钮（MGAide 2026-11-26 口径）：手机竖屏的搜索入口在**底栏右侧**那颗（trailingAction），
        // 手机横屏在右下角 mini 旁那颗；顶栏这颗只给平板 / 大屏（左栏在位、没有底栏）。
        // 三处互斥，否则会重复出现。
        actions = {
            if (isWideUiNow && !isPhoneLandscape) {
                GlassIconButton(onClick = { searchExpanded = true }) {
                    Icon(
                        imageVector = MgaideIcons.Search,
                        contentDescription = tr("搜索", ja = "検索", en = "Search", hk = "搜尋"),
                        modifier = Modifier.size(28.dp),
                        tint = MiuixTheme.colorScheme.onSurface,
                    )
                }
            }
            when (selectedTab) {
                TAB_LIBRARY -> {
                    LibrarySortButton(
                        sortMode = sortMode,
                        onSortModeChange = {
                            sortMode = it
                            prefs.edit().putString(KEY_SORT_MODE, it.name).apply()
                        },
                        viewMode = viewMode,
                        onViewModeChange = { mode ->
                            viewMode = mode
                            prefs.edit().putBoolean(KEY_GRID_VIEW, mode == LibraryViewMode.Grid).apply()
                        },
                    )
                }
                TAB_MINE -> {
                    // 玻璃图标集按 28dp 绘制（与顶栏返回钮同规格），24dp 网格图标画在 24dp 会显小一档
                    GlassIconButton(onClick = { navController?.push(Route.Settings) }) {
                        Icon(
                            imageVector = MgaideIcons.SettingsOutline,
                            contentDescription = tr("设置", ja = "設定", en = "Settings", hk = "設置"),
                            modifier = Modifier.size(28.dp),
                            tint = MiuixTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        // 页面 chrome（底栏 + mini）：实时形变下照常绘制（写 token 才录一帧，已无用可去）。
        // 真 mini 的 morph 下沉（miniPlayerMorphOffsetY）在下面 mini 盒上。
        floatingBottomContent = { backdrop, bottomBlurColors ->
            // ── 底栏 + mini 播放器（MGAide HomeScreen 4627 同口径：三形态）──
            //  · 手机竖屏：MgBottomBar 竖屏底栏 + 独立 mini
            //  · 手机横屏：MgLandscapeBottomBar（底栏 + mini + 搜索合一）
            //  · 大屏（平板/折叠屏展开）：竖屏底栏隐藏（tab 交给左栏），mini 限宽 480dp 居中保留
            val showPortraitBar = !isWideUiNow && !isPhoneLandscape

            if (isPhoneLandscape) {
                // ── 手机横屏：底栏 + mini + 搜索合一 ──
                HomeBottomControls(
                    phoneLandscape = true,
                    showNavigation = !hideBottomUi,
                    hasSong = currentSong != null,
                    // 横屏退场与竖屏 mini / 底栏同一条曲线（HomeBottomControls 内部转给 dockFadeBlur）
                    dockProgress = { glassDockProgress },
                    dockBlurPx = { 50f * glassDockBlurProgress },
                    dockScale = { 1f - 0.28f * glassDockProgress },
                    items = landscapeBottomItems(),
                    selectedId = selectedTab,
                    onSelect = { viewModel.setSelectedBottomTabIndex(it) },
                    onSearch = { searchExpanded = true },
                    backdrop = backdrop,
                    miniBackdrop = backdrop,
                    blurColors = bottomBlurColors,
                    miniModifier = { Modifier },
                    miniGestureModifier = { if (hasMusic) miniDragGesture else Modifier },
                ) { modifier, _, colors ->
                    MiniPlayer(
                        song = currentSong,
                        isPlaying = isPlaying,
                        previousTrack = null,
                        nextTrack = null,
                        onPreviousClick = { viewModel.playPrevious() },
                        onPlayPauseClick = { viewModel.togglePlayPause() },
                        onNextClick = { viewModel.playNext() },
                        onOpenQueue = { if (currentSong != null) queueSheetOpen.value = true },
                        onExpand = { if (hasMusic) playerSheet?.open() },
                        sheetState = playerSheet,
                        sheetCardLayer = miniCardLayer,
                        sheetContentLayer = miniContentLayer,
                        miuixBackdrop = backdrop,
                        blurColors = colors,
                        horizontalPadding = 0.dp,
                        modifier = modifier,
                    )
                }
            } else {
                // ── 大屏 / 手机竖屏：竖屏底栏（大屏隐藏）+ 独立 mini ──
                if (showPortraitBar) {
                    // 底栏常驻组合，退场由 dockFadeBlur 驱动（MGAide 4100-4106 同款）：
                    // 400ms SearchModeEasing 几何 + 150ms 线性模糊 + 缩到 0.72 + 淡出。
                    // 进度跑满才把命中区挪出屏幕（不能在起步时就挪，否则看不到退场过程）。
                    // 与搜索态 / 编辑态同一条曲线，不再是 AnimatedVisibility 的 220ms 淡入淡出。
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .offset { IntOffset(0, if (bottomBarDockedAway) 4000 else 0) }
                            .dockFadeBlur(
                                progress = { glassDockProgress },
                                blurPx = { 50f * glassDockBlurProgress },
                                scale = { 1f - 0.28f * glassDockProgress },
                                originY = 1f,
                            ),
                    ) {
                        // 竖屏底栏走 HomeBottomNavigationBar（MGAide 同口径）：搜索入口是
                        // 胶囊右侧那颗 trailingAction。VibeMus 没有 HorizontalPager，
                        // selectedPosition 直接给 selectedId 的浮点值（与 MgBottomBar
                        // 内部兜底一致）—— 指示器过渡由内部对 selectedId 的 spring 负责。
                        HomeBottomNavigationBar(
                            showNavigation = true,
                            items = portraitBottomItems(),
                            selectedId = selectedTab,
                            selectedPosition = { selectedTab.toFloat() },
                            onSelect = { viewModel.setSelectedBottomTabIndex(it) },
                            onSearch = { searchExpanded = true },
                            onHeightChange = { bottomBarHeight = it },
                            backdrop = backdrop,
                            blurColors = bottomBlurColors,
                            navigationModifier = { Modifier.fillMaxWidth() },
                        )
                    }
                }
            }
        },
    ) {
        when (selectedTab) {
            TAB_LIBRARY -> libraryPageContent(
                songs = displayedLibrary,
                viewMode = viewMode,
                gridColumns = gridColumns,
                gridReflow = gridReflow,
                currentKey = currentKey,
                isPlaying = isPlaying,
                loadedOnce = loadedOnce,
                scanning = scanning,
                onPlay = { item -> viewModel.playMusic(item, displayedLibrary) },
                onLongClick = { item -> actionSheetTrigger.value = item },
                onMoreClick = { item -> actionSheetTrigger.value = item },
                onRescan = { viewModel.scanLibrary(force = true) },
            )
            TAB_BROWSE -> libraryBrowseContent(
                albums = albums,
                artists = artists,
                onOpenAlbums = { navController?.push(Route.LibraryAlbums) },
                onOpenArtists = { navController?.push(Route.LibraryArtists) },
                onAlbumClick = { album -> navController?.push(Route.LibraryAlbumDetail(album.name, album.artist)) },
                onArtistClick = { artist -> navController?.push(Route.LibraryArtistDetail(artist.name)) },
                onLongClick = { songs -> songs.firstOrNull()?.let { actionSheetTrigger.value = it } },
            )
            TAB_MINE -> mineContent(
                selectedTab = mineTab.value,
                onTabSelected = { mineTab.value = it },
                onCreatePlaylistClick = { minePlaylistDialogOpen = true },
                library = library,
                favorites = favorites,
                history = history,
                playlists = minePlaylists,
                widgetEditing = mineWidgetEditing,
                onWidgetEditingChange = { mineWidgetEditing = it },
                widgetAddSheetShowing = mineWidgetAddSheet,
                onWidgetAddSheetChange = { mineWidgetAddSheet = it },
                widgetLayoutRevision = mineWidgetLayoutRevision,
                onWidgetIdsChanged = { mineWidgetLayoutRevision++ },
                onInsertSlotInfo = { mineInsertSlot = it },
                onAddSlotBounds = { mineAddSlotBounds = it },
                pendingRevealId = minePendingRevealId,
                // 源卡隐藏键：三张可进入的卡都要在冻结快照前原位 alpha 0（MGAide 2026-11-28 口径：
                // 返回时露出原位卡片的根因就是只隐藏了歌单那一张）
                mineMorphWidgetId = mineMorphWidgetId,
                onOpenPlaylist = { playlist, bounds ->
                    val b = bounds() 
                    if (b == Rect.Zero) {
                        navController?.push(Route.PlaylistDetail(playlist.id, playlist.name))
                    } else {
                        playlistMorphBounds = b
                        playlistMorphTarget = playlist
                        startMorph(b)
                    }
                },
                onOpenHistory = { bounds ->
                    val b = bounds()
                    if (b == Rect.Zero) {
                        navController?.push(Route.ListeningHistory)
                    } else {
                        historyMorphBounds = b
                        historyMorphOpen = true
                        startMorph(b)
                    }
                },
                onOpenFavorites = { bounds ->
                    val b = bounds()
                    if (b == Rect.Zero) {
                        navController?.push(Route.FavoritesDetail)
                    } else {
                        favoritesMorphBounds = b
                        favoritesMorphOpen = true
                        startMorph(b)
                    }
                },
                onOpenLibrary = { viewModel.setSelectedBottomTabIndex(TAB_LIBRARY) },
                dragGlow = mineDragGlow,
            )
            else -> homePageContent(
                library = library,
                loadedOnce = loadedOnce,
                scanning = scanning,
                sections = sectionOrder.filter { it !in sectionHidden },
                lyricPreview = lyricPreview,
                onPlay = { item, list -> viewModel.playMusic(item, list) },
                onPlayAt = { song, positionMs -> playMusicAt(viewModel, song, library, positionMs) },
                onLongClick = { item -> actionSheetTrigger.value = item },
                onRefresh = { homeRandomSeed.intValue++ },
                onCustomize = { sectionSheetOpen = true },
                onRescan = { viewModel.scanLibrary(force = true) },
            )
        }
    }


    // ── 玻璃搜索浮层（照抄 MGAide：整页覆盖，搜索框从状态栏落下） ──
    // 空查询 = 搜索记录；有查询 = 歌曲 / 专辑 / 艺术家 / 歌词四板块结果。
    // 歌词索引：曲库变化时后台补读歌词（进程级缓存，只在输入变化时查内存）。
    com.sennagiapp.mgaide.ui.search.rememberLyricSearchIndex(library)
    val lyricSearchRevision = com.sennagiapp.mgaide.ui.search.lyricSearchRevision()
    val searchSections = remember(searchQuery, library, albums, artists, lyricSearchRevision) {
        com.sennagiapp.mgaide.ui.search.buildSearchSections(
            query = searchQuery,
            songs = library,
            albums = albums,
            artists = artists,
            lyricHits = com.sennagiapp.mgaide.ui.search.searchLyricMatches(library, searchQuery),
        )
    }
    com.sennagiapp.mgaide.ui.search.GlassSearchOverlay(
        expanded = searchExpanded,
        modifier = Modifier
            .matchParentSize()
            .zIndex(21f),
        onDismissRequest = {
            searchExpanded = false
            searchQuery = ""
            searchDeletingQuery = null
        },
        label = tr("搜索歌曲、专辑、艺术家", ja = "曲・アルバム・アーティストを検索", en = "Search songs, albums, artists", hk = "搜尋歌曲、專輯、藝術家"),
        query = searchQuery,
        onQueryChange = { searchQuery = it },
        onQuerySubmit = { text ->
            val trimmed = text.trim()
            if (trimmed.isNotEmpty()) searchHistory = com.sennagiapp.mgaide.data.search.SearchPrefs.record(context, trimmed)
        },
    ) { query ->
        if (query.isBlank()) {
            com.sennagiapp.mgaide.ui.search.SearchHistoryContent(
                history = searchHistory,
                deletingQuery = searchDeletingQuery,
                onHistoryClick = { text ->
                    searchQuery = text
                    searchHistory = com.sennagiapp.mgaide.data.search.SearchPrefs.record(context, text)
                },
                onHistoryLongClick = { searchDeletingQuery = it },
                onHistoryRemove = { text ->
                    searchDeletingQuery = null
                    searchHistory = com.sennagiapp.mgaide.data.search.SearchPrefs.remove(context, text)
                },
                onDeletingExit = { searchDeletingQuery = null },
                onClearHistory = {
                    com.sennagiapp.mgaide.data.search.SearchPrefs.clear(context)
                    searchHistory = emptyList()
                },
            )
        } else {
            com.sennagiapp.mgaide.ui.search.SearchResultsContent(
                query = query,
                sections = searchSections,
                allSongs = library,
                onSongClick = { item, list ->
                    // 点结果：收起浮层再播，避免键盘/浮层压住播放页
                    searchExpanded = false
                    searchQuery = ""
                    viewModel.playMusic(item, list)
                },
                onSongLongClick = { item -> actionSheetTrigger.value = item },
                onAlbumClick = { album ->
                    searchExpanded = false
                    searchQuery = ""
                    navController?.push(Route.LibraryAlbumDetail(album.name, album.artist))
                },
                onArtistClick = { artist ->
                    searchExpanded = false
                    searchQuery = ""
                    navController?.push(Route.LibraryArtistDetail(artist.name))
                },
            )
        }
    }

    // 首页板块排序 / 显隐弹窗（底部「自定义」按钮进来；✓ 才落盘）
    HomeSectionOrderSheet(
        show = sectionSheetOpen,
        order = sectionOrder,
        hidden = sectionHidden,
        onDismiss = { sectionSheetOpen = false },
        onCommit = { nextOrder, nextHidden ->
            sectionOrder = nextOrder
            sectionHidden = nextHidden
            prefs.edit()
                .putString(KEY_SECTION_ORDER, HomeSection.toPrefs(nextOrder))
                .putString(KEY_SECTION_HIDDEN, HomeSection.hiddenToPrefs(nextHidden))
                .apply()
        },
    )

    // ── 拖动光晕浮层（MGAide MineScreen 5043-5096 同款）──
    // 独立于内容层：只有这一层跟随光心重绘，整页列表内容不参与。
    // 外层 Plus 提亮画径向光；内层 DstIn 把光乘上内容 alpha（遮罩来自 glowLayer）。
    // 被拖卡矩形用 ClipOp.Difference 抠掉，卡面一点光都不上。
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { mineGlowOverlayWindow = it.positionInWindow() }
            .drawWithContent {
                drawContent()
                val glowAlpha = mineDragGlow.alpha.value
                val radius = mineDragGlow.radiusPx
                if (glowAlpha <= 0.001f || radius <= 0f) return@drawWithContent
                // 遮罩快照用的是内容层坐标：浮层与内容层通常重合，越位回弹时补上差值
                val maskShift = mineGlowOverlayWindow - mineGlowLayerWindow
                val center = mineDragGlow.centerWindow - mineGlowLayerWindow
                val cardRect = mineDragGlow.cardRectWindow.translate(-mineGlowLayerWindow)
                val bounds = Rect(
                    center.x - radius,
                    center.y - radius,
                    center.x + radius,
                    center.y + radius,
                )
                drawIntoCanvas { canvas ->
                    canvas.save()
                    canvas.translate(maskShift.x, maskShift.y)
                    canvas.saveLayer(bounds, mineGlowPlusPaint)
                    val clipCard = cardRect.width > 0f && cardRect.height > 0f
                    if (clipCard) {
                        mineGlowCardPath.reset()
                        mineGlowCardPath.addRoundRect(
                            RoundRect(cardRect, CornerRadius(22.dp.toPx())),
                        )
                        canvas.save()
                        canvas.clipPath(mineGlowCardPath, ClipOp.Difference)
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            0f to Color.White.copy(alpha = 0.34f * glowAlpha),
                            0.5f to Color.White.copy(alpha = 0.16f * glowAlpha),
                            1f to Color.Transparent,
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                    )
                    if (clipCard) canvas.restore()
                    canvas.saveLayer(bounds, mineGlowMaskPaint)
                    drawLayer(mineGlowLayer)
                    canvas.restore()
                    canvas.restore()
                    canvas.restore()
                }
            },
    )

    // ── 编辑态顶栏飞行层（MGAide MineScreen 3220-3290 同款，与底栏同一条官方双曲线）──
    // 几何 tween(400, SearchModeEasing) 缩放 1.5 → 1；透明度 tween(150, Linear) 进场立即、退场延迟 100ms
    val mineTbTransition = updateTransition(mineWidgetEditing && isMineTabNow, label = "mineTopBarDock")
    val mineTbScale by mineTbTransition.animateFloat(
        transitionSpec = { tween(durationMillis = 400, easing = SearchModeEasing) },
        label = "mineTbScale",
    ) { if (it) 1f else 1.5f }
    val mineTbAlpha by mineTbTransition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = 150,
                delayMillis = if (targetState) 0 else 100,
                easing = LinearEasing,
            )
        },
        label = "mineTbAlpha",
    ) { if (it) 1f else 0f }
    var mineTbExiting by remember { mutableStateOf(false) }
    LaunchedEffect(mineWidgetEditing, isMineTabNow) {
        val editing = mineWidgetEditing && isMineTabNow
        if (editing) {
            mineTbExiting = true
        } else if (mineTbExiting) {
            delay(420)
            mineTbExiting = false
        }
    }
    if ((mineWidgetEditing && isMineTabNow) || mineTbExiting) {
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(30f)
                .graphicsLayer {
                    scaleX = mineTbScale
                    scaleY = mineTbScale
                    alpha = mineTbAlpha
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = statusBarTop)
                    .height(52.dp)
                    .padding(start = 12.dp, end = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MineAddCapsule(onClick = { mineWidgetAddSheet = true })
                MineDoneCapsule(onClick = { mineWidgetEditing = false })
            }
        }
    }
    } // 主内容盒

    } // 实时页面缩放盒（一镜到底：整页缩放 + 模糊，不冻页；morph 浮层在盒外、根 Box 内）

    // ── 一镜到底浮层：歌单卡 → 歌单详情页 ──
    val morphingPlaylist = playlistMorphTarget
    val morphBounds = playlistMorphBounds
    if (morphingPlaylist != null && morphBounds != null && morphBounds != Rect.Zero) {
        val density = LocalDensity.current
        val config = LocalConfiguration.current
        val scrim = MiuixTheme.colorScheme.onBackground.copy(alpha = 0.32f)
        val pageBg = MiuixTheme.colorScheme.surface
        // 卡片快照（MGAide captureCardSnapshot）：打开时从主内容层裁下源卡那块，浮层首帧
        // 用它盖在源卡上 —— 源卡隐藏那一帧才不会空洞。
        CompositionLocalProvider(LocalMorphPageStarted provides morphAnimStarted) {
            MorphPageShell(
                cardBounds = morphBounds,
                cardSnapshot = morphCardSnapshot,
                useMorphAnimation = morphTransitionEnabled,
                gestureEnabled = predictiveBackEnabled,
                screenWidth = with(density) { config.screenWidthDp.dp.toPx() },
                screenHeight = with(density) { config.screenHeightDp.dp.toPx() },
                screenCornerRadius = screenCornerRadius,
                scrimColor = scrim,
                pageBackground = pageBg,
                sourceCornerRadiusDp = 24f,
                sourceCornerSquircle = false,
                onBackStart = { closePlaylistMorph() },
                onCloseSettled = { morphCloseSettled = true },
                onBack = {
                    morphCloseSettled = false
                    playlistMorphTarget = null
                    playlistMorphBounds = null
                    morphCardSnapshot = null
                    morphScope.launch { clearPageSnapshots() }
                },
                modifier = Modifier.fillMaxSize().zIndex(1f),
            ) { _, _, onPageBack ->
                PlaylistDetailScreen(
                    playlistId = morphingPlaylist.id,
                    fallbackName = morphingPlaylist.name,
                    viewModel = viewModel,
                    onBack = { onPageBack() },
                    onShowMusicActions = { item, _ -> actionSheetTrigger.value = item },
                )
            }
        }
    }

    // ── 一镜到底浮层：听歌记录卡 → 听歌记录页 ──
    val historyBoundsNow = historyMorphBounds
    if (historyMorphOpen && historyBoundsNow != null && historyBoundsNow != Rect.Zero) {
        val density = LocalDensity.current
        val config = LocalConfiguration.current
        val scrim = MiuixTheme.colorScheme.onBackground.copy(alpha = 0.32f)
        val pageBg = MiuixTheme.colorScheme.surface
        CompositionLocalProvider(LocalMorphPageStarted provides morphAnimStarted) {
            MorphPageShell(
                cardBounds = historyBoundsNow,
                cardSnapshot = morphCardSnapshot,
                useMorphAnimation = morphTransitionEnabled,
                gestureEnabled = predictiveBackEnabled,
                screenWidth = with(density) { config.screenWidthDp.dp.toPx() },
                screenHeight = with(density) { config.screenHeightDp.dp.toPx() },
                screenCornerRadius = screenCornerRadius,
                scrimColor = scrim,
                pageBackground = pageBg,
                sourceCornerRadiusDp = 20f,
                sourceCornerSquircle = false,
                onBackStart = { closeHistoryMorph() },
                onCloseSettled = { morphCloseSettled = true },
                onBack = {
                    morphCloseSettled = false
                    historyMorphOpen = false
                    historyMorphBounds = null
                    morphCardSnapshot = null
                    morphScope.launch { clearPageSnapshots() }
                },
                modifier = Modifier.fillMaxSize().zIndex(1f),
            ) { _, _, onPageBack ->
                ListeningHistoryScreen(
                    viewModel = viewModel,
                    onBack = { onPageBack() },
                )
            }
        }
    }

    // ── 一镜到底浮层：我的收藏卡 → 我的收藏页 ──
    val favoritesBoundsNow = favoritesMorphBounds
    if (favoritesMorphOpen && favoritesBoundsNow != null && favoritesBoundsNow != Rect.Zero) {
        val density = LocalDensity.current
        val config = LocalConfiguration.current
        val scrim = MiuixTheme.colorScheme.onBackground.copy(alpha = 0.32f)
        val pageBg = MiuixTheme.colorScheme.surface
        CompositionLocalProvider(LocalMorphPageStarted provides morphAnimStarted) {
            MorphPageShell(
                cardBounds = favoritesBoundsNow,
                cardSnapshot = morphCardSnapshot,
                useMorphAnimation = morphTransitionEnabled,
                gestureEnabled = predictiveBackEnabled,
                screenWidth = with(density) { config.screenWidthDp.dp.toPx() },
                screenHeight = with(density) { config.screenHeightDp.dp.toPx() },
                screenCornerRadius = screenCornerRadius,
                scrimColor = scrim,
                pageBackground = pageBg,
                sourceCornerRadiusDp = 20f,
                sourceCornerSquircle = false,
                onBackStart = { closeMorph() },
                onCloseSettled = { morphCloseSettled = true },
                onBack = {
                    morphCloseSettled = false
                    favoritesMorphOpen = false
                    favoritesMorphBounds = null
                    morphCardSnapshot = null
                    morphScope.launch { clearPageSnapshots() }
                },
                modifier = Modifier.fillMaxSize().zIndex(1f),
            ) { _, _, onPageBack ->
                FavoritesDetailScreen(
                    viewModel = viewModel,
                    onBack = { onPageBack() },
                )
            }
        }
    }
    } // 一镜到底采样背板

    // ── mini 播放器：**缩放盒外**、根 Box 直接子节点（MGAide 4627-4681 HomeBottomControls 同结构）──
    // 一镜到底时底栏在缩放盒里随整页被压走，mini 留在这里不被缩放，只靠 miniPlayerMorphOffsetY
    // 自己往下挪 —— 「mini 留下来且下移，不是跟着底栏一起压走」（2026-12-22 用户口径）。
    // zIndex 3f（MGAide 4655 同款）：**高于 morph 浮层（1f，MGAide 4234 同款）**，mini 盖在浮层之上
    // 才是「留下来」；低于搜索浮层（21f）与编辑态顶栏（30f）。之前浮层给了 40f，把 mini 整个盖住了，
    // 进详情页看不到 mini（2026-12-22 用户截图）。
    // 大屏限宽 480dp 居中（MGAide 4656-4659 同口径）；退场与底栏同一条 dock 曲线，缩放原点在卡片下沿。
    // 形变期间改采「一镜到底采样背板」（缩放盒 + 浮层合成后的画面，底色铺页面渐变）：
    // 浮层没铺满时透明区由底色兜住，不会糊成灰黑；材质 / 投影 / 描边与平时同一条 glassPanel 路径。
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .zIndex(3f)
            .offset {
                val morph = miniPlayerMorphOffsetY.value
                val hidden = if (bottomBarDockedAway) 4000 else 0
                IntOffset(0, (morph + hidden).roundToInt())
            }
            .dockFadeBlur(
                progress = { glassDockProgress.coerceIn(0f, 1f) },
                blurPx = { 50f * glassDockBlurProgress.coerceIn(0f, 1f) },
                scale = { 1f - 0.28f * glassDockProgress.coerceIn(0f, 1f) },
                originY = 1f,
            ),
    ) {
        val railInset = com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current
        // 悬浮底栏模糊色与 MgListPage 同口径（surface@0.7 SrcOver）；无采样源时为 null
        val miniBackdrop = if (anyMorphPageOpen) morphMiniBackdrop else templateBackdrop.value
        val miniBlurColors = if (miniBackdrop != null) BlurDefaults.blurColors(
            blendColors = listOf(
                BlendColorEntry(rgbGradientPageBase(MiuixTheme.colorScheme.surface).copy(alpha = 0.7f), BlurBlendMode.SrcOver)
            ),
            brightness = 0f,
            contrast = 1f,
            saturation = 1f,
        ) else null
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = railInset)
                .then(
                    if (isWideUiNow) {
                        val maxWidth = (screenWidthDp.dp - railInset - 24.dp).coerceAtLeast(320.dp)
                        Modifier.width(minOf(480.dp, maxWidth))
                    } else {
                        Modifier.fillMaxWidth()
                    }
                )
                .padding(bottom = if (isWideUiNow) 20.dp else miniBottom)
                .then(if (hasMusic) miniDragGesture else Modifier),
        ) {
            MiniPlayer(
                song = currentSong,
                isPlaying = isPlaying,
                previousTrack = previousOfCurrent,
                nextTrack = nextOfCurrent,
                onPreviousClick = { viewModel.playPrevious() },
                onPlayPauseClick = { viewModel.togglePlayPause() },
                onNextClick = { viewModel.playNext() },
                onOpenQueue = { if (currentSong != null) queueSheetOpen.value = true },
                onExpand = { if (hasMusic) playerSheet?.open() },
                sheetState = playerSheet,
                sheetCardLayer = miniCardLayer,
                sheetContentLayer = miniContentLayer,
                miuixBackdrop = miniBackdrop,
                blurColors = miniBlurColors,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }


    // 「我的」页：新建歌单弹窗（MGAide 同款居中弹窗，退场动画跑完才真正关闭）
    if (minePlaylistDialogOpen) {
        NewPlaylistSheet(
            existingNames = com.sennagiapp.mgaide.data.mine.MinePlaylistStore.existingNamesForSheet(context),
            onDismissRequest = { minePlaylistDialogOpen = false },
            onCreate = { name -> com.sennagiapp.mgaide.data.mine.MinePlaylistStore.create(context, name) },
        )
    }
    // 「我的」页：小部件添加连底弹窗（MGAide MineWidgetAddSheet 同款：分组列表 → 分类页 → 详情页 → 飞入网格）
    if (mineWidgetAddSheet) {
        RootOverlay {
            // 今日听歌数据（与「我的」页听歌记录卡同一份算法）
            val todayHourMinutes = remember(history) { computeTodayHourMinutes(history) }
            // 动态目录：尚未添加到当前页的歌单（已添加的不再出现，移除后自动回来 —— MGAide 2026-12-16 口径）
            val addedIds = remember(mineWidgetLayoutRevision, mineTab.value) {
                com.sennagiapp.mgaide.data.mine.loadMineTabWidgets(context, mineTab.value, defaultMineTabWidgets(mineTab.value))
                    .map { it.substringBefore('#') }
                    .toSet()
            }
            val playlistEntries = remember(minePlaylists, addedIds) {
                minePlaylists.filter { it.id !in addedIds }.map { pl ->
                    MineWidgetEntry(pl.id, pl.name, "歌单", "音乐", MgaideIcons.NotesFill)
                }
            }
            MineWidgetAddSheet(
                show = mineWidgetAddSheet,
                onDismiss = { mineWidgetAddSheet = false },
                onExit = {
                    mineWidgetAddSheet = false
                    mineWidgetEditing = false
                },
                // 飞行终点取**实时快照**（前置让位会改坐标）
                addSlotBounds = { mineAddSlotBounds },
                onWidgetAdded = { entry ->
                    val tab = mineTab.value
                    // 默认值必须与 MineContent 同源：用户从未保存过时读到的是出厂清单，不能是空表
                    val cur = com.sennagiapp.mgaide.data.mine.loadMineTabWidgets(context, tab, defaultMineTabWidgets(tab))
                    val next = insertMineWidgetInstance(cur, entry.id, mineInsertSlot?.first)
                    // 实际插进去的实例 id（可能带 #N）：飞行卡落地时按它显形
                    val insertedId = next.first { it.substringBefore('#') == entry.id && it !in cur }
                    com.sennagiapp.mgaide.data.mine.saveMineTabWidgets(context, tab, next)
                    minePendingRevealId = insertedId
                    mineWidgetLayoutRevision++
                },
                onWidgetRevealed = { minePendingRevealId = null },
                widgetCell = MineWidgetCell,
                widgetColumns = 3,
                todayListenHours = todayHourMinutes.sum() / 60,
                todayHourMinutes = todayHourMinutes,
                favoritesList = favorites,
                extraCatalog = playlistEntries,
            )
        }
    }
    } // 根 Box

    // 播放界面首次使用提醒（照 MGAide 搬）：第一段「左右滑动查看评论与歌词」，
    // 第二段「长按空白处可进行个性化」。点「我已知晓」/「跳过」/直接关掉都算知晓，
    // 写入 prefs 后不再弹。
    PlayerGuideDialog(
        show = showPlayerEditGuide,
        backdrop = homeScreenBlurBackdrop.value,
        onFinish = {
            prefs.edit().putBoolean("player_edit_guide_shown", true).apply()
            showPlayerEditGuide = false
        },
    )
}

/**
 * 插入一份小部件并给它分配一个未被占用的实例 id；旧数据里已有的 #N 不会被复用
 * （MGAide `insertMineWidgetInstance` 同实现）。[index] 为 null 或越界时追加到末尾。
 */
private fun insertMineWidgetInstance(ids: List<String>, baseId: String, index: Int?): List<String> {
    var n = 1
    var candidate = baseId
    while (candidate in ids) {
        n++
        candidate = "$baseId#$n"
    }
    if (index == null || index !in ids.indices) return ids + candidate
    return buildList {
        addAll(ids)
        add(index, candidate)
    }
}

/** 首页随机推荐的换一批种子。 */
private val homeRandomSeed = mutableIntStateOf(0)

/**
 * 首页：按 [sections] 顺序渲染板块（歌词显示 / 近期上新 / 随机推荐），末尾「自定义」按钮。
 * 板块顺序 / 显隐由用户在排序弹窗里定制，持久化在 prefs（MGAide 同款）。
 */
private fun LazyListScope.homePageContent(
    library: List<MusicItem>,
    loadedOnce: Boolean,
    scanning: Boolean,
    sections: List<HomeSection>,
    lyricPreview: LyricPreviewState,
    onPlay: (MusicItem, List<MusicItem>) -> Unit,
    onPlayAt: (MusicItem, Long) -> Unit,
    onLongClick: (MusicItem) -> Unit,
    onRefresh: () -> Unit,
    onCustomize: () -> Unit,
    onRescan: () -> Unit,
) {
    if (!loadedOnce && scanning) {
        item { EmptyHint(tr("正在扫描本地音乐…", ja = "ローカル楽曲をスキャン中…", en = "Scanning local music…", hk = "正在掃描本地音樂…")) }
        return
    }
    if (library.isEmpty()) {
        item {
            LibraryEmptyHint(
                text = tr("没有找到本地音乐。请确认手机中存在音频文件。", ja = "ローカル楽曲が見つかりません。音声ファイルが存在することを確認してください", en = "No local music found. Make sure there are audio files on this device.", hk = "沒有找到本地音樂。請確認手機中存在音頻文件。"),
                onGranted = onRescan,
            )
        }
        return
    }

    sections.forEach { section ->
        when (section) {
            HomeSection.LyricPreview -> item(key = "home_lyric_preview") {
                // 读完发现没歌词 ⇒ 整块不渲染（MGAide：不拿歌名/歌手凑一个"歌词块"，也不留空白）
                val noLyric = lyricPreview.loaded && lyricPreview.hasNoLyric
                if (!noLyric) {
                    AudioLyricPreview(state = lyricPreview, onPlayAt = onPlayAt)
                }
            }
            HomeSection.RecentlyAdded -> {
                item(key = "home_recently_title") {
                    AudioSectionTitle(section.title())
                }
                item(key = "home_recently_carousel") {
                    RecentlyAddedCarousel(
                        songs = library.sortedByDescending { it.index ?: 0 }.take(12),
                        onMusicClick = { item -> onPlay(item, library) },
                        onLongClick = onLongClick,
                    )
                }
            }
            HomeSection.RandomRecommend -> item(key = "home_random_section") {
                val seed = homeRandomSeed.intValue
                val random = remember(seed, library) {
                    if (library.size <= 15) library.shuffled() else library.shuffled().take(15)
                }
                RandomRecommendationSection(
                    list = random,
                    onMusicClick = { item -> onPlay(item, random) },
                    onLongClick = onLongClick,
                    onRefresh = onRefresh,
                )
            }
        }
    }

    // 最下面的「自定义」按钮：打开板块排序弹窗（不参与排序，永远在最后）
    item(key = "home_section_customize") {
        HomeSectionCustomizeButton(onClick = onCustomize)
    }
}

/**
 * 点歌词块的某一句 → 播那首歌并 seek 到该句（照抄 MGAide `playMusicAt`）。
 *
 * 为什么不是 `playMusic(...); seekTo(...)` 连着调：playMusic 内部是异步的 ——
 * 它在 `Dispatchers.Default` 里取媒体项，再回主线程 `setMediaItems(items, startIndex, 0L)`，
 * 那里显式把位置写成 0。紧跟着 seekTo 大概率被随后那次「归零」覆盖，听起来就是从 0 开始。
 * 所以延后两次再 seek：64ms（两帧后，queue 已切过去）+ 200ms 兜底。
 */
private fun playMusicAt(
    viewModel: MusicViewModel,
    song: MusicItem,
    playlist: List<MusicItem>,
    positionMs: Long,
) {
    if (positionMs <= 0L) {
        viewModel.playMusic(song, playlist)
        return
    }
    viewModel.playMusic(song, playlist)
    val handler = android.os.Handler(android.os.Looper.getMainLooper())
    handler.postDelayed({ runCatching { viewModel.seekTo(positionMs) } }, 64L)
    handler.postDelayed({ runCatching { viewModel.seekTo(positionMs) } }, 200L)
}

/** 曲库页：全部歌曲，列表 / 宫格切换，右上角排序。 */
private fun LazyListScope.libraryPageContent(
    songs: List<MusicItem>,
    viewMode: LibraryViewMode,
    gridColumns: Int,
    gridReflow: GridReflowState,
    currentKey: String?,
    isPlaying: Boolean,
    loadedOnce: Boolean,
    scanning: Boolean,
    onPlay: (MusicItem) -> Unit,
    onLongClick: (MusicItem) -> Unit,
    onMoreClick: (MusicItem) -> Unit,
    onRescan: () -> Unit,
) {
    if (!loadedOnce && scanning) {
        item { EmptyHint(tr("正在扫描本地音乐…", ja = "ローカル楽曲をスキャン中…", en = "Scanning local music…", hk = "正在掃描本地音樂…")) }
        return
    }
    if (songs.isEmpty()) {
        item {
            LibraryEmptyHint(
                text = tr("没有找到本地音乐。请确认手机中存在音频文件。", ja = "ローカル楽曲が見つかりません。音声ファイルが存在することを確認してください", en = "No local music found. Make sure there are audio files on this device.", hk = "沒有找到本地音樂。請確認手機中存在音頻文件。"),
                onGranted = onRescan,
            )
        }
        return
    }
    librarySongItems(
        items = songs,
        currentKey = currentKey,
        isPlaying = isPlaying,
        onMusicClick = onPlay,
        onLongClick = onLongClick,
        onMoreClick = onMoreClick,
        viewMode = viewMode,
        gridColumns = gridColumns,
        gridReflow = gridReflow,
    )
}

/** 曲库折叠标题下的「N 首歌曲」副文本：与 miuix 大标题副文本同款（footnote1 / onSurfaceVariantSummary）。 */
@Composable
private fun LibrarySongCountSubtitle(count: Int) {
    Text(
        text = tr("%d 首歌曲", ja = "%d 曲", en = "%d songs", hk = "%d 首歌曲").format(count),
        style = top.yukonga.miuix.kmp.theme.MiuixTheme.textStyles.footnote1,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(start = 28.dp, bottom = 8.dp),
    )
}

@Composable
private fun EmptyHint(text: String) {
    Text(
        text = text,
        fontSize = 14.sp,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
    )
}

/**
 * 曲库为空时的提示 + 「授权读取本地音乐」按钮（2026-12-22）。
 *
 * 此前媒体读取权限只在 Manifest 声明、全 App 没有任何运行时申请入口 ——
 * MGAide 的引导页申请的也只是通知 / 定位 / 蓝牙等在线权限，媒体权限同样要用户手动给。
 * 本地播放器没有它就扫不出歌，所以空状态下直接给一颗按钮：点击即申请，授权后 [onGranted] 重扫。
 * 已授权时只显示文案（此时为空是真的没有音频文件）。
 */
@Composable
private fun LibraryEmptyHint(text: String, onGranted: () -> Unit) {
    val context = LocalContext.current
    fun mediaPermissions(): Array<String> =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            arrayOf(android.Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            arrayOf(android.Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    fun granted(): Boolean = mediaPermissions().all {
        androidx.core.content.ContextCompat.checkSelfPermission(context, it) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }
    var hasPermission by remember { mutableStateOf(granted()) }
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        hasPermission = granted()
        if (hasPermission) onGranted()
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (hasPermission) text else tr(
                "还没有读取本地音乐的权限，授权后才能扫描歌曲。",
                ja = "ローカル音楽の読み取り権限がありません。許可すると楽曲をスキャンできます。",
                en = "Media access is needed to scan local music.",
                hk = "還沒有讀取本地音樂的權限，授權後才能掃描歌曲。",
            ),
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        if (!hasPermission) {
            top.yukonga.miuix.kmp.basic.TextButton(
                text = tr("授权读取本地音乐", ja = "読み取りを許可", en = "Allow media access", hk = "授權讀取本地音樂"),
                onClick = { launcher.launch(mediaPermissions()) },
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

private const val KEY_SORT_MODE = "library_sort_mode"
private const val KEY_GRID_VIEW = "library_grid_view"
private const val KEY_SECTION_ORDER = "audio_section_order"
private const val KEY_SECTION_HIDDEN = "audio_section_hidden"

/** 四个底部 tab（竖屏底栏 / 横屏底栏 / 大屏左栏共用同一组图标与文案）。 */
@Composable
private fun portraitBottomItems(): List<MgBottomBarItem> = listOf(
    MgBottomBarItem(TAB_HOME, MgaideIcons.Home, tr("首页", ja = "ホーム", en = "Home", hk = "首頁")),
    MgBottomBarItem(TAB_LIBRARY, MgaideIcons.Music, tr("曲库", ja = "ライブラリ", en = "Library", hk = "曲庫")),
    MgBottomBarItem(TAB_BROWSE, MgaideIcons.GridView, tr("音乐库", ja = "ミュージック", en = "Browse", hk = "音樂庫")),
    MgBottomBarItem(TAB_MINE, MgaideIcons.Contacts, tr("我的", ja = "マイページ", en = "Me", hk = "我的")),
)

/** 手机横屏底栏（与竖屏同一组 tab）。 */
@Composable
private fun landscapeBottomItems(): List<MgBottomBarItem> = portraitBottomItems()
