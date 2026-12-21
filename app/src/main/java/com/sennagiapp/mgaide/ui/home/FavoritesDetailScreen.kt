@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.sennagiapp.mgaide.ui.home

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.onSizeChanged
import kotlin.math.roundToInt
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FavoriteBorder
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.DropdownEntry
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarDropdown
import com.sennagiapp.mgaide.ui.search.GlassSearchOverlay
import com.sennagiapp.mgaide.ui.search.glassSearchBarTransition
import com.sennagiapp.mgaide.ui.search.rememberGlassSearchBarAlpha
import com.sennagiapp.mgaide.ui.components.sheetTitleBarInset
import com.sennagiapp.mgaide.ui.components.currentRootDialogBackdrop
import com.sennagiapp.mgaide.ui.components.currentSecondaryPageBackdrop
import com.sennagiapp.mgaide.ui.components.LocalSecondaryPageBackdrop
import com.sennagiapp.mgaide.ui.components.glassTopBarButtonCorner
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import com.sennagiapp.mgaide.ui.components.BackDismissCascadingListPopup
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarAction
import com.sennagiapp.mgaide.ui.components.InvalidFavoritesDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.nav.LocalPlayerOverlayVisible
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons











import top.yukonga.miuix.kmp.basic.HorizontalDivider
import androidx.compose.ui.graphics.vector.ImageVector
import android.os.Build
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberScreenBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import com.kyant.backdrop.backdrops.rememberLayerBackdrop as kyantRememberLayerBackdrop
import com.sennagiapp.mgaide.ui.theme.isBlurSupported
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.ui.i18n.tr

// region Sort helpers (moved from HomeScreen for reuse)
enum class MusicLibrarySortMode {
    AddedTimeDesc,
    AddedTimeAsc,
    DateDesc,
    DateAsc,
    TitleAsc,
    TitleDesc
}

fun musicDateSortKey(dateStr: String?): Long {
    val raw = dateStr?.trim().orEmpty()
    if (raw.isBlank()) return 0L
    return try {
        val parts = raw.split("/", "-", ".")
        when (parts.size) {
            3 -> {
                val year = parts[0].toIntOrNull() ?: 0
                val month = parts[1].toIntOrNull() ?: 1
                val day = parts[2].toIntOrNull() ?: 1
                year * 10000L + month * 100L + day
            }
            2 -> {
                val month = parts[0].toIntOrNull() ?: 1
                val day = parts[1].toIntOrNull() ?: 1
                month * 100L + day
            }
            else -> parts.firstOrNull()?.toLongOrNull() ?: 0L
        }
    } catch (_: Exception) {
        0L
    }
}
// endregion

/**
 * 收藏页排序弹层定位：算法与 miuix DropdownPositionProvider 一致（横向右对齐锚点、
 * 垂直方向优先锚点下方），但 miuix 默认实现 getMargins() 横向边距为 0.dp，
 * 弹层被窗口右缘钳制时会贴边 —— 这里补 16dp 横向安全边距（与下载页排序一致）。
 */
private val FavoritesSortPopupPositionProvider = object : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowBounds: IntRect,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
        popupMargin: IntRect,
        alignment: PopupPositionProvider.Align
    ): IntOffset {
        val offsetX = anchorBounds.right - popupContentSize.width - popupMargin.right
        val x = offsetX.coerceIn(
            windowBounds.left + popupMargin.left,
            (windowBounds.right - popupContentSize.width - popupMargin.right)
                .coerceAtLeast(windowBounds.left + popupMargin.left)
        )
        val offsetY =
            if (windowBounds.bottom - anchorBounds.bottom > popupContentSize.height) {
                anchorBounds.bottom + popupMargin.bottom
            } else if (anchorBounds.top - windowBounds.top > popupContentSize.height) {
                anchorBounds.top - popupContentSize.height - popupMargin.top
            } else {
                anchorBounds.top + anchorBounds.height / 2 - popupContentSize.height / 2
            }
        val y = offsetY.coerceIn(
            (windowBounds.top + popupMargin.top)
                .coerceAtMost(windowBounds.bottom - popupContentSize.height - popupMargin.bottom),
            windowBounds.bottom - popupContentSize.height - popupMargin.bottom
        )
        return IntOffset(x, y)
    }

    override fun getMargins(): PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
}

/** 收藏页排序字段（0=添加时间 1=歌曲日期 2=标题）与升/降序 -> 排序模式（与曲库页下拉一致） */
private fun favoritesSortModeFor(field: Int, ascending: Boolean): MusicLibrarySortMode = when (field) {
    0 -> if (ascending) MusicLibrarySortMode.AddedTimeAsc else MusicLibrarySortMode.AddedTimeDesc
    1 -> if (ascending) MusicLibrarySortMode.DateAsc else MusicLibrarySortMode.DateDesc
    else -> if (ascending) MusicLibrarySortMode.TitleAsc else MusicLibrarySortMode.TitleDesc
}

/**
 * 我的收藏卡片形变展开全屏页。
 * 参考 hyper_schedule CourseDetailScreen 的卡片形变过渡动画实现。
 */
@Composable
fun FavoritesDetailScreen(
    favoritesList: List<MusicItem>,
    viewModel: MusicViewModel,
    cardBounds: Rect,
    cardSnapshot: Bitmap?,
    screenWidth: Float,
    screenHeight: Float,
    screenCornerRadius: Float,
    onBackStart: () -> Unit,
    onBack: () -> Unit,
    onShowMusicActions: (MusicItem, List<MusicItem>) -> Unit,
    modifier: Modifier = Modifier,
    useMorphAnimation: Boolean = true,
    enterEditModeSignal: Int = 0,
    editModeActive: Boolean = false,
    onEditModeActiveChange: (Boolean) -> Unit = {},
    contentWindowOffsetX: Float = 0f,
    // 页内内容层 backdrop 上报（2026-10-28）：本页是 HomeScreen 内容盒之外的覆盖层，
    // mini 播放器的模糊材质采样不到这里 —— 显示期间把 editBarBackdrop 上报给宿主切换
    onContentBackdropChange: (LayerBackdrop?) -> Unit = {}
) {
    var detailSelectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }

    // 播放界面是更上层的浮层：它可见时不接管返回，让系统返回先去关播放界面。
    val playerOverlayOpen = LocalPlayerOverlayVisible.current.value
    val predictiveBackEnabled = com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState().value
    // 2026-12-09：跟随系统的实时版（isSystemInDarkTheme 在本工程自理 uiMode 的
    // Activity 上不刷新，夜间模式要重启才变）。详见 rememberSystemDarkTheme。
    val isDark = com.sennagiapp.mgaide.ui.theme.rememberSystemDarkTheme()

    // 2026-11-11：外层形变换成课程表迁移过来的 MorphTransition（三进度 + 绘制期裁切 +
    // 预测性返回跟手）。内容层与原实现完全一致，只是把 onBackClick 接到 morph.close()。
    MorphPageShell(
        cardBounds = cardBounds,
        cardSnapshot = cardSnapshot,
        screenWidth = screenWidth,
        screenHeight = screenHeight,
        screenCornerRadius = screenCornerRadius,
        scrimColor = if (isDark) Color(0xFF2C2C2C) else Color.Black,
        pageBackground = MiuixTheme.colorScheme.surface,
        onBackStart = onBackStart,
        onBack = onBack,
        useMorphAnimation = useMorphAnimation,
        contentWindowOffsetX = contentWindowOffsetX,
        backEnabled = !playerOverlayOpen,
        gestureEnabled = predictiveBackEnabled,
        interceptBack = {
            // 编辑态下系统返回应退出编辑，而非关闭页面
            if (editModeActive) {
                onEditModeActiveChange(false)
                detailSelectedKeys = emptySet()
                true
            } else {
                false
            }
        },
        modifier = modifier,
    ) { _, canvasSize, onPageBack ->
        FavoritesDetailContent(
            favoritesList = favoritesList,
            contentWidthPx = canvasSize.width,
            viewModel = viewModel,
            onBackClick = onPageBack,
            onShowMusicActions = onShowMusicActions,
            isDarkTheme = isDark,
            enterEditModeSignal = enterEditModeSignal,
            editModeActive = editModeActive,
            onEditModeActiveChange = onEditModeActiveChange,
            onContentBackdropChange = onContentBackdropChange,
        )
    }
}

/**
 * 音乐收藏详情内容。
 * 顶栏采用与手持弹幕页一致的 MgListPage 折叠大标题样式，
 * 排序/编辑/搜索按钮位于顶栏右侧，长按列表进入选择模式。
 */
@Composable
fun FavoritesDetailContent(
    favoritesList: List<MusicItem>,
    // 浮层实测宽 px（由外层 morph 根布局 onSizeChanged 上报）：列数按它算，感知侧栏开关
    contentWidthPx: Int = 0,
    viewModel: MusicViewModel,
    onBackClick: () -> Unit,
    onShowMusicActions: (MusicItem, List<MusicItem>) -> Unit,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    // 默认值是内部识别键（多处以 == "音乐收藏" 匹配），不能翻译；
    // 顶部栏展示文案由 categoryDetailDisplayTitle() 负责。
    title: String = "音乐收藏",
    enterEditModeSignal: Int = 0,
    editModeActive: Boolean = false,
    onEditModeActiveChange: (Boolean) -> Unit = {},
    onContentBackdropChange: (LayerBackdrop?) -> Unit = {}
) {
    val context = LocalContext.current
    val view = LocalView.current

    var isSearching by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchSortSheet by remember { mutableStateOf(false) }
    var searchSortMode by rememberSaveable { mutableStateOf(MusicLibrarySortMode.DateDesc) }

    var showDetailSortMenu by remember { mutableStateOf(false) }
    var detailSortMode by rememberSaveable { mutableStateOf(MusicLibrarySortMode.AddedTimeDesc) }

    // 视图模式（列表/网格，2026-11-05 用户口径「收藏页帮我加上网格排布以及右上角下拉菜单里新增选项」）：
    // 与曲库页同一口径——prefs 持久化、列数按屏宽自适应（[libraryGridColumns]）
    val detailViewPrefs = remember {
        context.getSharedPreferences(PrefsFiles.Settings, android.content.Context.MODE_PRIVATE)
    }
    var detailViewMode by rememberSaveable {
        mutableStateOf(
            if (detailViewPrefs.getBoolean("favorites_grid_view", false)) {
                LibraryViewMode.Grid
            } else {
                LibraryViewMode.List
            }
        )
    }
    // 列数按浮层实测宽（realCanvasSize 由根布局 onSizeChanged 实测）：浮层铺在侧栏
    // 旁的内容区，开关侧栏宽度会变，列数跟着重排（2026-11-08 用户反馈
    // "收藏页还是原本几格，关掉侧边栏就还是几格，变了尺寸"）
    // 列数在浮层宽度停稳后再重排（2026-11-09 同主列表去抖口径）：侧栏开关的
    // 320ms 宽度动画先走完，停稳 80ms 后一次重排 + 滑动补位
    var settledContentWidthPx by remember { mutableStateOf(0) }
    LaunchedEffect(contentWidthPx) {
        if (contentWidthPx > 0) {
            if (settledContentWidthPx == 0) {
                // 进页面首次拿到实测宽：立刻采用（此刻没有宽度动画，不存在"抖动"），
                // 避免先按屏宽兜底排一遍、80ms 后再改列 → 用户看到"进去还在调位"
                settledContentWidthPx = contentWidthPx
            } else {
                delay(80)
                settledContentWidthPx = contentWidthPx
            }
        }
    }
    val detailScreenWidthDp = if (settledContentWidthPx > 0) {
        with(LocalDensity.current) {
            // 2026-11-25 转 Mishka 契约后浮层（morph 根）铺满全屏、不再被侧栏挤窄，
            // 上面"开关侧栏宽度会变"的前提没了；侧栏让位改由内容自查（LocalRailContentInset）。
            // 列数必须按**让位后**的实际网格宽算，否则侧栏展开时网格被挤压错配
            //（2026-12-06 用户"平板左侧栏展开时音乐收藏没有变成 4 竖列"）。
            // 侧栏收起时 inset=0，行为与旧版一致。
            (settledContentWidthPx.toDp().value -
                com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current.value)
                .roundToInt()
        }
    } else {
        LocalConfiguration.current.screenWidthDp
    }
    // 网格换列「一镜到底」（2026-11-09）：分屏/旋转/横竖切换时列数变化，
    // 旧列数反推旧槽位 + 新旧布局统一插值，不再"先闪一下再滑"
    val detailGridReflow = rememberGridReflowState()
    val detailGridColumns = rememberReflowedColumns(
        targetColumns = libraryGridColumns(detailScreenWidthDp),
        widthKey = settledContentWidthPx,
        reflow = detailGridReflow,
    )
    fun setDetailViewMode(mode: LibraryViewMode) {
        detailViewMode = mode
        detailViewPrefs.edit().putBoolean("favorites_grid_view", mode == LibraryViewMode.Grid).apply()
    }

    // 当前排序的字段（0=添加时间 1=歌曲日期 2=标题）与方向（true=升序）——与曲库页排序下拉一致
    val detailSortField = when (detailSortMode) {
        MusicLibrarySortMode.AddedTimeDesc, MusicLibrarySortMode.AddedTimeAsc -> 0
        MusicLibrarySortMode.DateDesc, MusicLibrarySortMode.DateAsc -> 1
        MusicLibrarySortMode.TitleAsc, MusicLibrarySortMode.TitleDesc -> 2
    }
    val detailSortAscending = detailSortMode == MusicLibrarySortMode.AddedTimeAsc ||
        detailSortMode == MusicLibrarySortMode.DateAsc ||
        detailSortMode == MusicLibrarySortMode.TitleAsc

    // 多选选中集合（编辑态批量操作）
    var detailSelectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }

    // 「添加到」歌单选择弹窗（2026-12-15）：点「添加到」时记下当前选中的歌，弹窗关闭后清空
    var addToPlaylistItems by remember { mutableStateOf<List<MusicItem>>(emptyList()) }

    // 编辑模式（多选批量操作）：由底部操作栏的"编辑"入口触发
    val isDetailEditMode = editModeActive

    LaunchedEffect(enterEditModeSignal) {
        if (enterEditModeSignal > 0) {
            onEditModeActiveChange(true)
            detailSelectedKeys = emptySet()
        }
    }

    // 播放界面展开期间由它独占系统栏，本页跳过写入（见 LocalPlayerOwnsSystemBars）
    val playerOwnsSystemBars = com.sennagiapp.mgaide.ui.theme.LocalPlayerOwnsSystemBars.current.value
    if (!view.isInEditMode && !playerOwnsSystemBars) {
        SideEffect {
            val window = (view.context as android.app.Activity).window
            val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, view)
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            insetsController.isAppearanceLightStatusBars = !isDarkTheme
            insetsController.isAppearanceLightNavigationBars = !isDarkTheme
        }
    }

    // 失效收藏的一键移除入口（2026-11-17 用户口径「音乐收藏页的那些歌曲顶部加一行单独的列表，
    // 图标用miuix垃圾桶，文案是『发现失效歌曲 xxx 首』，点击之后要也出那个一键移除弹窗」）：
    // 自动提醒只弹一次，用户点了「取消」后条目还留在收藏里，这里给它一个常驻入口。
    val invalidFavorites by viewModel.favoriteInvalidEntries.collectAsState()
    var showInvalidFavoritesDialog by remember { mutableStateOf(false) }

    // 2026-12-13 用户「去掉我的收藏里的置顶功能，如果涉及云端或者其它情况，记得一并调整」：
    // 置顶分组整条移除，歌曲只按排序模式排列，不再拆「置顶 / 其余」两组。
    val displayedDetailList = remember(favoritesList, detailSortMode) {
        when (detailSortMode) {
            MusicLibrarySortMode.AddedTimeDesc -> favoritesList.asReversed()
            MusicLibrarySortMode.AddedTimeAsc -> favoritesList
            MusicLibrarySortMode.DateDesc -> favoritesList.sortedByDescending { musicDateSortKey(it.date) }
            MusicLibrarySortMode.DateAsc -> favoritesList.sortedBy { musicDateSortKey(it.date) }
            MusicLibrarySortMode.TitleAsc ->
                favoritesList.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() })
            MusicLibrarySortMode.TitleDesc ->
                favoritesList.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() }).asReversed()
        }
    }

    val detailSelectedItems = remember(displayedDetailList, detailSelectedKeys) {
        if (detailSelectedKeys.isEmpty()) emptyList()
        else displayedDetailList.filter { detailSelectedKeys.contains(it.stableKey()) }
    }

    LaunchedEffect(searchQuery) {
        viewModel.search(searchQuery, favoritesList)
    }

    val searchResults by viewModel.searchResults.collectAsState()
    val searchTabs = remember { listOf(tr("曲库", ja = "ライブラリ", en = "Library", hk = "曲庫"), tr("素材", ja = "素材", en = "Assets", hk = "素材")) }
    val displayedSearchResults = remember(searchResults, searchSortMode) {
        val filtered = searchResults.filter { !viewModel.isMaterial(it) && !viewModel.isFM(it) }
        when (searchSortMode) {
            MusicLibrarySortMode.AddedTimeDesc -> filtered.asReversed()
            MusicLibrarySortMode.AddedTimeAsc -> filtered
            MusicLibrarySortMode.DateDesc -> filtered.sortedByDescending { musicDateSortKey(it.date) }
            MusicLibrarySortMode.DateAsc -> filtered.sortedBy { musicDateSortKey(it.date) }
            MusicLibrarySortMode.TitleAsc ->
                filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() })
            MusicLibrarySortMode.TitleDesc ->
                filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() }).asReversed()
        }
    }

    if (showSearchSortSheet) {
        MusicLibrarySortSheet(
            current = searchSortMode,
            onSelect = { mode -> searchSortMode = mode },
            onDismissRequest = { showSearchSortSheet = false }
        )
    }

    val editBarSurface = MiuixTheme.colorScheme.surface
    val editBarBackdrop = rememberScreenBackdrop(backgroundColor = editBarSurface)
    val editBarBlurEnabled = LocalAdvancedMaterialEnabled.current && Build.VERSION.SDK_INT >= 33
    // editBarBackdrop 恒挂在本页全屏内容盒上（见下方 layerBackdrop），始终在录制，可直接上报
    DisposableEffect(editBarBackdrop) {
        onContentBackdropChange(editBarBackdrop)
        onDispose { onContentBackdropChange(null) }
    }
    // ── 搜索态的顶栏 / 内容区退场（2026-12-04 用户「音乐收藏页的搜索动画，原本的页面的
    //    顶栏和列表没有联动动画，参考首页的搜索动画优化」）────────────────────────────
    //
    // 首页进搜索态是三件事同时发生，这里逐条对齐：
    //  ① 原顶栏内容层：淡出 + 缩到 0.9 + 50px 模糊 —— `glassSearchBarTransition`；
    //  ② 内容区：上移 40dp + 淡出（220ms FastOutSlowInEasing）—— `searchContentShift`；
    //  ③ 搜索浮层自己从状态栏落下（GlassSearchOverlay 内部已实现，本页早就用上了）。
    //
    // 上一版（2026-11-30）把 AnimatedContent 的进出全设成 None，主列表在点搜索那一帧
    // 直接从组合里蒸发 —— 顶栏与列表一动不动，只剩 ③ 在演，所以「没有联动动画」。
    // 现在与首页 / 群聊推荐页同口径：主列表常驻组合，退场交给上面两条曲线。
    // 复用首页那两条曲线而不是另写一套：`rememberGlassSearchBarAlpha` 与
    // `glassSearchBarTransition` 就在 ui/search/GlassSearchOverlay.kt 里，
    // 本来就是为「任意页面接入整页搜索」准备的，同模块 internal 可见。
    val searchBarAlpha = rememberGlassSearchBarAlpha(isSearching)
    val searchContentShift by animateFloatAsState(
        targetValue = if (isSearching) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "favoritesSearchContentShift",
    )

    Box(modifier = modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().layerBackdrop(editBarBackdrop)) {
        // 主列表常驻组合，不再按 isSearching 卸载；搜索结果仍在下方 GlassSearchOverlay 里
        // （本页自己的收藏搜索，不是首页那份 —— 用户明确要求「不要直接把首页的搜索页接进来」）。
        MgListPage(
            // 2026-12-12 用户「音乐库的长按进入编辑态的改动同步到我的收藏页里」：
            // 编辑态标题换成选择状态（与分类页同一套三态文案），并由 titleCrossfadeKey
            // 驱动模板做「旧标题淡出、新标题淡入」，不再硬切。
            title = if (isDetailEditMode) {
                if (detailSelectedKeys.isEmpty()) {
                    tr("请选择歌曲", ja = "曲を選択してください", en = "Select songs", hk = "請選擇歌曲")
                } else {
                    tr(
                        "已选择${detailSelectedKeys.size}首",
                        ja = "${detailSelectedKeys.size}曲を選択中",
                        en = "${detailSelectedKeys.size} selected",
                        hk = "已選擇${detailSelectedKeys.size}首",
                    )
                }
            } else {
                title
            },
            titleCrossfadeKey = if (isDetailEditMode) {
                if (detailSelectedKeys.isEmpty()) "edit:none" else "edit:${detailSelectedKeys.size}"
            } else {
                "normal"
            },
            onBack = onBackClick,
            bottomContentPadding = 120.dp,
            itemSpacing = 0.dp,
            // 左侧：返回键 ↔ 关闭钮交叉淡入。关闭钮挪到左侧与分类页对齐
            //（原先在右侧 actions 里，与分类页「左侧关闭 + 右侧多选」的口径不一致）。
            editingNavigationIcon = {
                MgGlassTopBarAction(
                    icon = MgaideIcons.Close,
                    iconSize = 28.dp,
                    contentDescription = tr("完成", ja = "完了", en = "Done", hk = "完成"),
                ) {
                    onEditModeActiveChange(false)
                    detailSelectedKeys = emptySet()
                }
            },
            // 右侧编辑态：仅多选（与分类页一致）
            editingActions = {
                val allSelected = displayedDetailList.isNotEmpty() &&
                    detailSelectedKeys.size == displayedDetailList.size
                MgGlassTopBarAction(
                    icon = if (allSelected) MgaideIcons.SelectAll else MgaideIcons.MultiSelect,
                    iconSize = 28.dp,
                    contentDescription = tr("全选", ja = "すべて選択", en = "Select all", hk = "全選"),
                ) {
                    detailSelectedKeys = if (allSelected) {
                        emptySet()
                    } else {
                        displayedDetailList.map { it.stableKey() }.toSet()
                    }
                }
            },
            editing = isDetailEditMode,
            // 顶栏内容层退场（首页同一条：0.9 缩放 + 50px 模糊 + 150ms 淡出）。
            // 挂 contentModifier 而不是整条顶栏：背景 band 不跟着缩放，否则像抽搐。
            topBarContentModifier = Modifier.glassSearchBarTransition(isSearching) {
                searchBarAlpha.value
            },
            // 内容区退场（首页同一条：上移 40dp + 同步淡出）。
            // 位移单独走 220ms 缓出，比 150ms 的淡出稍慢，视觉上才是「往上滑走」。
            contentTransitionModifier = Modifier.graphicsLayer {
                alpha = searchBarAlpha.value
                translationY = -40.dp.toPx() * searchContentShift
            },
            actions = {
                        // 2026-11-23 用户反馈「很多子页面右上角的那些按钮没有被改造」：
                        // 统一换成玻璃操作钮，跟左侧返回钮同材质、同滚动联动。
                        run {
                            MgGlassTopBarAction(
                                icon = MgaideIcons.Search,
                                contentDescription = tr("搜索", ja = "検索", en = "Search", hk = "搜尋"),
                            ) { isSearching = true }
                            // 2026-11-23 用户要求「一些顶栏点击会有排序下拉弹窗，那个请更新成miuix新样式」：
                            // 与曲库页同款玻璃胶囊 + glassPopupAnchor（点开时按钮形变成面板）。
                            val haptic = LocalHapticFeedback.current
                            val sortAnchor = top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor()
                            MiuixIndicationProvider {
                                Box {
                                    top.yukonga.miuix.kmp.glass.GlassIconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                            showDetailSortMenu = !showDetailSortMenu
                                        },
                                        modifier = Modifier.glassPopupAnchor(
                                            anchor = sortAnchor,
                                            cornerRadius = glassTopBarButtonCorner,
                                            floating = true,
                                        ),
                                    ) {
                                        Icon(
                                            imageVector = MgaideIcons.Tune,
                                            contentDescription = tr("排序", ja = "並べ替え", en = "Sort", hk = "排序"),
                                            modifier = Modifier
                                                .size(22.dp)
                                                .glassPopupAnchorContent(sortAnchor),
                                            tint = MiuixTheme.colorScheme.onSurface,
                                        )
                                    }
                                    // ⚠️ miuix 硬上限（与曲库页 [LibrarySortButton] 同源）：
                                    // GlassPopupColumn 的 `POPUP_PROBE_COUNT = 8` 只累加前 8 个子项
                                    //（行 + 分隔线一起计数）来算面板高度，超出的丢弃 → 面板矮一行、
                                    // 最后几项被压进滚动区。本菜单 3 组 = 9 个子项，「宫格」落选。
                                    // 不并组（会破坏小米原生的三段式分组观感）；
                                    // 要真全展开只能绕开这个库组件（见 02-优化目标.md 待办 L1-7）。
                                    // 2026-11-29：文案「网格」按用户要求改名「宫格」（两处菜单保持一致）
                                    val detailSortEntries = listOf(
                                            DropdownEntry(
                                                items = listOf(
                                                    DropdownItem(
                                                        text = tr("升序", ja = "昇順", en = "Ascending", hk = "升序"),
                                                        selected = detailSortAscending,
                                                        onClick = {
                                                            detailSortMode = favoritesSortModeFor(detailSortField, true)
                                                        },
                                                    ),
                                                    DropdownItem(
                                                        text = tr("降序", ja = "降順", en = "Descending", hk = "降序"),
                                                        selected = !detailSortAscending,
                                                        onClick = {
                                                            detailSortMode = favoritesSortModeFor(detailSortField, false)
                                                        },
                                                    ),
                                                ),
                                            ),
                                            DropdownEntry(
                                                items = listOf(
                                                    DropdownItem(
                                                        text = tr("添加时间", ja = "追加日時", en = "Date added", hk = "加入時間"),
                                                        selected = detailSortField == 0,
                                                        onClick = {
                                                            detailSortMode = favoritesSortModeFor(0, detailSortAscending)
                                                        },
                                                    ),
                                                    DropdownItem(
                                                        text = tr("歌曲日期", ja = "曲の日付", en = "Song date", hk = "歌曲日期"),
                                                        selected = detailSortField == 1,
                                                        onClick = {
                                                            detailSortMode = favoritesSortModeFor(1, detailSortAscending)
                                                        },
                                                    ),
                                                    DropdownItem(
                                                        text = tr("标题AZ", ja = "曲名 A→Z", en = "Title A→Z", hk = "標題AZ"),
                                                        selected = detailSortField == 2,
                                                        onClick = {
                                                            detailSortMode = favoritesSortModeFor(2, detailSortAscending)
                                                        },
                                                    ),
                                                ),
                                            ),
                                            // 视图分类（2026-11-05 用户口径）：列表 / 宫格，与曲库页下拉同口径
                                            DropdownEntry(
                                                items = listOf(
                                                    DropdownItem(
                                                        text = tr("列表", ja = "リスト", en = "List", hk = "列表"),
                                                        selected = detailViewMode == LibraryViewMode.List,
                                                        onClick = { setDetailViewMode(LibraryViewMode.List) },
                                                    ),
                                                    DropdownItem(
                                                        text = tr("宫格", ja = "グリッド", en = "Grid", hk = "格仔"),
                                                        selected = detailViewMode == LibraryViewMode.Grid,
                                                        onClick = { setDetailViewMode(LibraryViewMode.Grid) },
                                                    ),
                                                ),
                                            ),
                                        )
                                    // 2026-11-23：换成 miuix 玻璃下拉（与曲库页同款）。
                                    //
                                    // 旧实现是独立窗口的 BackDismissCascadingListPopup —— 当初选它，
                                    // 是因为 Overlay 版内联绘制会被底栏盖住，而且它自带最大高度、
                                    // 选项一多就要上下滚（2026-11-13 口径要求「全展开」）。
                                    // 现在渲染上浮到根级浮层（RootOverlayHost），既不会被底栏压住，
                                    // 又能拿到 miuix 的玻璃材质与锚点形变动画。
                                    MgGlassTopBarDropdown(
                                        show = showDetailSortMenu,
                                        onDismissRequest = { showDetailSortMenu = false },
                                        anchor = sortAnchor,
                                        anchorContent = {
                                            Icon(
                                                imageVector = MgaideIcons.Tune,
                                                contentDescription = null,
                                                modifier = Modifier.size(22.dp),
                                            )
                                        },
                                        entries = detailSortEntries,
                                        // ⚠️ 不能传根级背板（2026-11-25 同类闪退）：
                                        // 根级背板挂在 NavGraph 的全屏 Box 上，而下拉的根级浮层宿主
                                        // 本身就在这个 Box 里 —— 面板一开就采到「自己正在被录制
                                        // 的那一层」，libhwui 无限递归，点开即闪退。
                                        //
                                        // 2026-11-30 用户「音乐收藏页的右上下拉菜单面板现在是透明加阴影，
                                        // 没有那个模糊面板，请修复」：原来这里写死 null，miuix 拿不到
                                        // backdrop 就退回「透明 + 阴影」的兜底外观 —— 不是模糊面板。
                                        // 改成与曲库页 [LibrarySortButton] 同一条兜底链：
                                        //   页面自己传的 > 模板 CompositionLocal > 全局最近一块页面背板。
                                        // 这三块都是**页面内容**的背板（挂在 MgListPage 的内容 Box 上），
                                        // 下拉经根级浮层渲染，两者是兄弟 —— 不含面板自身，不会自采样。
                                        backdrop = LocalSecondaryPageBackdrop.current
                                            ?: currentSecondaryPageBackdrop.value,
                                    )
                                }
                            }
                        }
                    },
                    fixedHeaderContent = {
                    }
                ) {
                    if (invalidFavorites.isNotEmpty() && !isDetailEditMode) {
                        item(key = "favorites_invalid_entry") {
                            FavoritesInvalidEntryRow(
                                count = invalidFavorites.size,
                                onClick = {
                                    // 全局的一次性提醒若还挂着，先收掉再开本页这一份，避免两层弹窗叠在一起
                                    viewModel.dismissInvalidFavoritesPrompt()
                                    showInvalidFavoritesDialog = true
                                },
                            )
                        }
                    }
                    favoritesGroupedItems(
                        // 2026-12-13 收藏置顶功能已移除：不再拆组，全部歌曲作为「其余」组渲染，
                        // 置顶组传空 → 「置顶」分组标题自然不出现，网格/编辑态等渲染逻辑不变。
                        pinnedList = emptyList(),
                        unpinnedList = displayedDetailList,
                        isEditMode = isDetailEditMode,
                        selectedKeys = detailSelectedKeys,
                        groupGap = 12.dp,
                        viewMode = detailViewMode,
                        gridColumns = detailGridColumns,
                        gridReflow = detailGridReflow,
                        onMusicClick = { clicked ->
                            viewModel.playMusic(clicked, displayedDetailList)
                        },
                        onLongClick = { clicked ->
                            onEditModeActiveChange(true)
                            detailSelectedKeys = setOf(clicked.stableKey())
                        },
                        onMoreClick = { clicked ->
                            onShowMusicActions(clicked, displayedDetailList)
                        },
                        onToggleSelect = { item ->
                            val k = item.stableKey()
                            detailSelectedKeys =
                                if (detailSelectedKeys.contains(k)) detailSelectedKeys - k else detailSelectedKeys + k
                        }
                    )
                }
        }
        // ── 首页同款整页搜索浮层（2026-11-30 用户口径）─────────────────────────
        //
        // 必须**常驻组合**、用 expanded 驱动：GlassSearchOverlay 内部靠
        // updateTransition(expanded) 演进出场，只有先以 false 组合过、再切成 true
        // 才会播放「搜索框落下 + 取消钮滑入」那段动画。挂在 if (isSearching) 里
        // 首次组合就是 true，动画会被整段跳过。
        val favoritesSearchListState = rememberLazyListState()
        GlassSearchOverlay(
            expanded = isSearching,
            onDismissRequest = {
                isSearching = false
                searchQuery = ""
                onEditModeActiveChange(false)
                detailSelectedKeys = emptySet()
            },
            label = tr("搜索收藏歌曲", ja = "お気に入りを検索", en = "Search favorites", hk = "搜尋收藏歌曲"),
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            modifier = Modifier
                .align(Alignment.TopStart)
                .zIndex(21f),
        ) { q ->
            // 内容仍是**本页**的收藏搜索结果（复用原有 SearchResultsContent），
            // 只是外壳换成了首页那套浮层 —— 用户明确要求「不要直接把首页的搜索页接进来」。
            if (q.isBlank()) {
                Box(modifier = Modifier.fillMaxWidth().height(120.dp))
            } else {
                SearchResultsContent(
                    searchResults = displayedSearchResults,
                    searchListState = favoritesSearchListState,
                    viewModel = viewModel,
                    onSortClick = { showSearchSortSheet = true },
                    searchSelectedTabIndex = 0,
                    onSearchTabSelect = {},
                    searchTabs = searchTabs,
                    searchQuery = searchQuery,
                    showSearchTabs = false,
                    showSortButton = false,
                    showEditButton = false,
                    onMusicClick = { item, list -> viewModel.playMusic(item, list) },
                    onLongClick = { item, _ ->
                        onEditModeActiveChange(true)
                        detailSelectedKeys = setOf(item.stableKey())
                    },
                    onMoreClick = { item, list -> onShowMusicActions(item, list) },
                    listTopPadding = 0.dp,
                    headerInList = true,
                    editModeExternal = isDetailEditMode,
                    selectedKeysExternal = detailSelectedKeys,
                    onToggleSelectExternal = { item ->
                        val k = item.stableKey()
                        detailSelectedKeys =
                            if (detailSelectedKeys.contains(k)) detailSelectedKeys - k else detailSelectedKeys + k
                    }
                )
            }
        }

        // 2026-12-12 用户「音乐库的长按进入编辑态的改动同步到我的收藏页里」：
        // 底栏换成与分类页同款的悬浮玻璃胶囊（MgFloatingGlassBar），并新增发送 / 添加到。
        // 取消收藏是收藏页专属动作，保留；下载沿用原有批量下载。
        // （置顶动作已于 2026-12-13 随功能一并移除）
        // 位置不变：仍在父盒上对齐底部（父盒挂着 editBarBackdrop，底栏是它的兄弟，
        // 不在录制子树内，不会自采样）。
        // 2026-12-12 用户「编辑底栏没有任何动画，要做上升和下降动画，并且伴随和 mini 播放器
        // 进入退出一样的模糊渐变效果」：外壳换成 MgEditBottomBarContainer（与分类页同一个）。
        // 悬浮高度已含在 MgFloatingGlassBar 内，这里不再加 bottom padding。
        val barForeground = if (com.sennagiapp.mgaide.ui.theme.rememberEffectiveDarkTheme()) {
            Color.White
        } else {
            Color(0xFF1A1A1A)
        }
        MgEditBottomBarContainer(
            visible = isDetailEditMode,
            backdrop = editBarBackdrop,
            lightContent = barForeground == Color(0xFF1A1A1A),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
                MgFloatingGlassAction(
                    label = tr("取消收藏", ja = "解除", en = "Unfavorite", hk = "取消收藏"),
                    icon = MgaideIcons.Favorites,
                    enabled = detailSelectedItems.isNotEmpty(),
                    onClick = {
                        // unfavorite 而不是 toggleFavorite：已失效的条目在曲库里解析不出收藏 key，
                        // 走 toggle 会被当成「新增收藏」，用户点了等于没反应
                        //（2026-11-17 用户口径：弹窗里没移除的，要能在编辑态选中取消收藏移除）。
                        detailSelectedItems.forEach { viewModel.unfavorite(it) }
                        onEditModeActiveChange(false)
                        detailSelectedKeys = emptySet()
                        android.widget.Toast.makeText(
                            context,
                            tr("已取消收藏", ja = "お気に入りから外しました", en = "Removed from favorites", hk = "已取消收藏"),
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    },
                    contentColor = barForeground,
                    modifier = editBarActionWidth(),
                )
                MgFloatingGlassAction(
                    label = tr("下载", ja = "ダウンロード", en = "Download", hk = "下載"),
                    icon = MgaideIcons.Download,
                    enabled = detailSelectedItems.isNotEmpty(),
                    onClick = {
                        detailSelectedItems.forEach { viewModel.downloadMusic(it) }
                        android.widget.Toast.makeText(
                            context,
                            tr("已开始下载 ${detailSelectedItems.size} 首", ja = "${detailSelectedItems.size} 曲のダウンロードを開始しました", en = "Started downloading ${detailSelectedItems.size} songs", hk = "已開始下載 ${detailSelectedItems.size} 首"),
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    },
                    contentColor = barForeground,
                    modifier = editBarActionWidth(),
                )
                MgFloatingGlassAction(
                    label = tr("发送", ja = "送信", en = "Send", hk = "發送"),
                    icon = MgaideIcons.Send,
                    enabled = detailSelectedItems.isNotEmpty(),
                    onClick = { startBatchShare(context, viewModel, detailSelectedItems) },
                    contentColor = barForeground,
                    modifier = editBarActionWidth(),
                )
                MgFloatingGlassAction(
                    label = tr("添加到", ja = "追加先", en = "Add to", hk = "加入至"),
                    icon = MgaideIcons.AddCircle,
                    enabled = detailSelectedItems.isNotEmpty(),
                    onClick = { addToPlaylistItems = detailSelectedItems },
                    contentColor = barForeground,
                    modifier = editBarActionWidth(),
                )
        }
        // 「添加到」歌单选择弹窗（2026-12-15）：根级浮层，压住编辑底栏 / mini 播放器
        if (addToPlaylistItems.isNotEmpty()) {
            com.sennagiapp.mgaide.ui.components.RootOverlay {
                AddToPlaylistSheet(
                    songs = addToPlaylistItems,
                    onDismissRequest = { addToPlaylistItems = emptyList() },
                    onAdded = {
                        // 加完退出编辑态（与「取消收藏」动作一致）
                        onEditModeActiveChange(false)
                        detailSelectedKeys = emptySet()
                    },
                )
            }
        }
        // 「发送」的下载进度弹窗（与分类页同一个组件）
        val batchShareRunning by viewModel.batchShareRunning.collectAsState()
        BatchShareProgressDialog(
            viewModel = viewModel,
            show = batchShareRunning,
            onCancel = { viewModel.cancelBatchShare() },
        )
        // 一键移除弹窗与自动提醒共用同一个组件；本页的入口不受「同一个 key 只自动弹一次」的
        // 记账限制 —— 用户自己点的，任何时候都要能移除。
        InvalidFavoritesDialog(
            entries = if (showInvalidFavoritesDialog) invalidFavorites else emptyList(),
            onRemove = {
                showInvalidFavoritesDialog = false
                viewModel.removeInvalidFavorites(invalidFavorites)
            },
            onDismissRequest = { showInvalidFavoritesDialog = false },
        )
    }
}

/**
 * 收藏页歌曲列表上方那一行独立入口（2026-11-17 用户口径「顶部加一行单独的列表，如图这样」）。
 *
 * 版式跟本页歌曲行同一口径：20dp 横向边距、20dp 圆角、surfaceContainer 卡底；
 * 左侧垃圾桶（与搜索历史清空同图标）、右侧灰色尖括号，整行可点。
 */
@Composable
private fun FavoritesInvalidEntryRow(count: Int, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MiuixTheme.colorScheme.surfaceContainer,
        // 按压反馈显式给 miuix 压暗（与本页歌曲行同口径），不依赖 LocalIndication 继承
        interactionSource = remember { MutableInteractionSource() },
        indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
            .height(64.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MgaideIcons.Delete,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = MiuixTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = tr("发现失效歌曲 $count 首", ja = "無効な曲が $count 件あります", en = "Found $count unavailable songs", hk = "發現失效歌曲 $count 首"),
                fontSize = 16.sp,
                color = MiuixTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = MgaideIcons.ChevronForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
fun MusicLibrarySortSheet(
    current: MusicLibrarySortMode,
    onSelect: (MusicLibrarySortMode) -> Unit,
    onDismissRequest: () -> Unit
) {
    TemplateActionSheet(
        title = tr("排序", ja = "並べ替え", en = "Sort", hk = "排序"),
        leftIcon = MgaideIcons.Close,
        rightIcon = Icons.Rounded.Close,
        onDismissRequest = onDismissRequest,
        onLeftClick = onDismissRequest,
        onRightClick = onDismissRequest,
        showRightButton = false,
        bottomPadding = 0.dp
    ) {
        val dismiss = LocalTemplateActionSheetDismiss.current
        Box(modifier = Modifier.fillMaxWidth().bounceOverscroll()) {
            CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(top = sheetTitleBarInset, bottom = 24.dp)
            ) {
                val options = listOf(
                    MusicLibrarySortMode.AddedTimeDesc to tr("添加时间 从新到旧", ja = "追加日時の新しい順", en = "Date added, newest first", hk = "加入時間 由新到舊"),
                    MusicLibrarySortMode.AddedTimeAsc to tr("添加时间 从旧到新", ja = "追加日時の古い順", en = "Date added, oldest first", hk = "加入時間 由舊到新"),
                    MusicLibrarySortMode.DateDesc to tr("时间 从新到旧", ja = "日付の新しい順", en = "Date, newest first", hk = "時間 由新到舊"),
                    MusicLibrarySortMode.DateAsc to tr("时间 从旧到新", ja = "日付の古い順", en = "Date, oldest first", hk = "時間 由舊到新"),
                    MusicLibrarySortMode.TitleAsc to tr("标题 A → Z", ja = "曲名 A → Z", en = "Title A → Z", hk = "標題 A → Z"),
                    MusicLibrarySortMode.TitleDesc to tr("标题 Z → A", ja = "曲名 Z → A", en = "Title Z → A", hk = "標題 Z → A")
                )

                items(options.size, key = { index -> options[index].first }) { index ->
                    val (mode, label) = options[index]
                    val isSelected = mode == current
                    Surface(
                        onClick = {
                            dismiss {
                                onSelect(mode)
                                onDismissRequest()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = MiuixTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .padding(horizontal = 0.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )

                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    modifier = Modifier.size(22.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
}
