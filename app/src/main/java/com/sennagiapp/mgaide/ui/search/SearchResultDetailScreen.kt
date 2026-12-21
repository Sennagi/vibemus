package com.sennagiapp.mgaide.ui.search

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.compose.material3.IconButton
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons






import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.LocalIndication
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.RectangleShape
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.nav.LocalPlayerOverlayVisible
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarAction
import com.sennagiapp.mgaide.ui.components.rememberBlurState
import com.sennagiapp.mgaide.ui.components.SecondaryPageContentTopPadding
import com.sennagiapp.mgaide.ui.home.*
import com.sennagiapp.mgaide.ui.home.OobeCubicOutEasing
import com.sennagiapp.mgaide.ui.home.OobeFifthpowerOutEasing
import com.sennagiapp.mgaide.ui.home.OobeQuadraticOutEasing
import com.sennagiapp.mgaide.ui.home.OobeQuartOutEasing
import com.sennagiapp.mgaide.ui.home.AnimState
import com.sennagiapp.mgaide.ui.home.MorphClipShape
import com.sennagiapp.mgaide.ui.search.SearchResultItem
import com.sennagiapp.mgaide.ui.search.ToolSearchEntry
import com.sennagiapp.mgaide.ui.search.MineSearchEntry
import com.sennagiapp.mgaide.ui.home.GroupCornerStyle
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import com.sennagiapp.mgaide.ui.home.FavoritesGroupHeader
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch






import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import kotlin.math.max
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 搜索结果详情一镜到底页面（通用，支持曲库/素材/听歌记录等所有类型）。
 */
@Composable
internal fun SearchResultDetailScreen(
    title: String,
    items: List<MusicItem>,
    viewModel: MusicViewModel,
    cardBounds: Rect,
    cardSnapshot: Bitmap?,
    screenWidth: Float,
    screenHeight: Float,
    screenCornerRadius: Float,
    query: String = "",
    extraItems: List<SearchResultItem>? = null,
    /** tools/mine sections: pass original entries to render with their icons */
    entryList: List<SearchResultItem>? = null,
    onBackStart: () -> Unit,
    onBack: () -> Unit,
    onMusicClick: (MusicItem, List<MusicItem>) -> Unit,
    onLongClick: (MusicItem, List<MusicItem>) -> Unit,
    onToolEntryClick: (ToolSearchEntry) -> Unit = {},
    onMineEntryClick: (MineSearchEntry) -> Unit = {},
    onEditModeChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
    useMorphAnimation: Boolean = true,
    bottomPadding: Dp = 120.dp,
    contentWindowOffsetX: Float = 0f,
) {
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    // 播放界面是更上层的浮层：它可见时不接管返回，让系统返回先去关播放界面
    // （PredictiveBackHandler 后注册者优先，本页注册在 HomeScreen 统一处理器之后）。
    val playerOverlayOpen = LocalPlayerOverlayVisible.current.value
    val predictiveBackEnabled = rememberPredictiveBackEnabledState().value

    // 2026-11-11：外层形变换成课程表迁移过来的 MorphTransition（三进度 + 绘制期裁切 +
    // 预测性返回跟手），与「我的收藏 / 专辑详情」同一套引擎；内容层原样保留。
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
        // 源控件是搜索板块卡里那行「查看更多」：RoundedCornerShape(12.dp) 的普通圆角条
        //（UnifiedSearch.SearchSectionCard），不是 miuix Card 的 squircle，半径也不是 20dp。
        sourceCornerRadiusDp = 12f,
        sourceCornerSquircle = false,
        modifier = modifier,
    ) { _, _, onPageBack ->
        SearchResultDetailContent(
            title = title,
            items = items,
            viewModel = viewModel,
            query = query,
            extraItems = extraItems,
            entryList = entryList,
            onBackClick = {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                onPageBack()
            },
            onMusicClick = onMusicClick,
            onLongClick = onLongClick,
            onToolEntryClick = onToolEntryClick,
            onMineEntryClick = onMineEntryClick,
            onEditModeChange = onEditModeChange,
            isDarkTheme = isDark,
            bottomPadding = bottomPadding,
        )
    }
}

@Composable
private fun SearchResultDetailContent(
    title: String,
    items: List<MusicItem>,
    viewModel: MusicViewModel,
    query: String,
    extraItems: List<SearchResultItem>?,
    entryList: List<SearchResultItem>?,
    onBackClick: () -> Unit,
    onMusicClick: (MusicItem, List<MusicItem>) -> Unit,
    onLongClick: (MusicItem, List<MusicItem>) -> Unit,
    onToolEntryClick: (ToolSearchEntry) -> Unit,
    onMineEntryClick: (MineSearchEntry) -> Unit,
    onEditModeChange: (Boolean) -> Unit = {},
    isDarkTheme: Boolean,
    bottomPadding: Dp,
) {
    val view = LocalView.current

    val detailContext = LocalContext.current
    val detailIsWideScreen = LocalConfiguration.current.screenWidthDp >= 600
    var detailEditMode by remember { mutableStateOf(false) }
    var detailSelectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    // Initialize searchQuery from query parameter
    LaunchedEffect(query) {
        if (searchQuery.isBlank() && query.isNotBlank()) {
            searchQuery = query
        }
    }

    var showSearchSortSheet by remember { mutableStateOf(false) }
    var searchSortMode by rememberSaveable { mutableStateOf(MusicLibrarySortMode.DateDesc) }

    // 播放界面展开期间由它独占系统栏，本页跳过写入（见 LocalPlayerOwnsSystemBars）
    val playerOwnsSystemBars = com.sennagiapp.mgaide.ui.theme.LocalPlayerOwnsSystemBars.current.value
    if (!view.isInEditMode && !playerOwnsSystemBars) {
        SideEffect {
            val window = (view.context as android.app.Activity).window
            val insetsController = WindowCompat.getInsetsController(window, view)
            window.statusBarColor = android.graphics.Color.TRANSPARENT
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            insetsController.isAppearanceLightStatusBars = !isDarkTheme
            insetsController.isAppearanceLightNavigationBars = !isDarkTheme
        }
    }

    // 2026-12-13 用户「去掉我的收藏里的置顶功能，如果涉及云端或者其它情况，记得一并调整」：
    // 置顶分组整条移除，歌曲只按排序模式排列，不再拆「置顶 / 其余」两组。
    val displayedList = remember(items, searchSortMode) {
        when (searchSortMode) {
            MusicLibrarySortMode.AddedTimeDesc -> items.asReversed()
            MusicLibrarySortMode.AddedTimeAsc -> items
            MusicLibrarySortMode.DateDesc -> items.sortedByDescending { musicDateSortKey(it.date) }
            MusicLibrarySortMode.DateAsc -> items.sortedBy { musicDateSortKey(it.date) }
            MusicLibrarySortMode.TitleAsc -> items.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() })
            MusicLibrarySortMode.TitleDesc -> items.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() }).asReversed()
            else -> items
        }
    }

    val detailSelectedItems = remember(displayedList, detailSelectedKeys) {
        if (detailSelectedKeys.isEmpty()) emptyList()
        else displayedList.filter { detailSelectedKeys.contains(it.stableKey()) }
    }

    LaunchedEffect(detailEditMode) {
        onEditModeChange(detailEditMode)
    }

    LaunchedEffect(searchQuery) {
        viewModel.search(searchQuery, items)
    }

    val searchResults by viewModel.searchResults.collectAsState()
    val searchTabs = listOf(
        tr("曲库", ja = "ライブラリ", en = "Library", hk = "曲庫"),
        tr("素材", ja = "素材", en = "Assets", hk = "素材")
    )
    val displayedSearchResults = remember(searchResults, searchSortMode) {
        val filtered = searchResults.filter { !viewModel.isMaterial(it) && !viewModel.isFM(it) }
        when (searchSortMode) {
            MusicLibrarySortMode.AddedTimeDesc -> filtered.asReversed()
            MusicLibrarySortMode.AddedTimeAsc -> filtered
            MusicLibrarySortMode.DateDesc -> filtered.sortedByDescending { musicDateSortKey(it.date) }
            MusicLibrarySortMode.DateAsc -> filtered.sortedBy { musicDateSortKey(it.date) }
            MusicLibrarySortMode.TitleAsc -> filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() })
            MusicLibrarySortMode.TitleDesc -> filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() }).asReversed()
            else -> filtered
        }
    }

    if (showSearchSortSheet) {
        MusicLibrarySortSheet(
            current = searchSortMode,
            onSelect = { mode -> searchSortMode = mode },
            onDismissRequest = { showSearchSortSheet = false }
        )
    }

    val surfaceColor = MiuixTheme.colorScheme.surface
    val scope = rememberCoroutineScope()

    val onDetailFavorite = {
        if (detailSelectedItems.isEmpty()) {
            android.widget.Toast.makeText(detailContext, tr("请选择歌曲", ja = "曲を選択してください", en = "Select a song", hk = "請選擇歌曲"), android.widget.Toast.LENGTH_SHORT).show()
        } else {
            detailSelectedItems.forEach { item -> if (!viewModel.isFavorite(item)) viewModel.toggleFavorite(item) }
            detailSelectedKeys = emptySet()
            detailEditMode = false
            android.widget.Toast.makeText(detailContext, tr("收藏成功", ja = "お気に入りに追加しました", en = "Added to favorites", hk = "收藏成功"), android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    val onDetailDownload = {
        if (detailSelectedItems.isEmpty()) {
            android.widget.Toast.makeText(detailContext, tr("请选择歌曲", ja = "曲を選択してください", en = "Select a song", hk = "請選擇歌曲"), android.widget.Toast.LENGTH_SHORT).show()
        } else {
            detailSelectedItems.forEach { item -> viewModel.downloadMusicWithProgress(detailContext, item) {} }
            android.widget.Toast.makeText(detailContext, tr("已添加 ${detailSelectedItems.size} 个下载任务", ja = "${detailSelectedItems.size} 件のダウンロードを追加しました", en = "Added ${detailSelectedItems.size} downloads", hk = "已加入 ${detailSelectedItems.size} 個下載任務"), android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val detailBlurColors = BlurDefaults.blurColors(
        blendColors = listOf(BlendColorEntry(color = surfaceColor.copy(alpha = 0.8f)))
    )
    val detailBackdrop = rememberLayerBackdrop(backgroundColor = surfaceColor)

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(detailBackdrop),
            targetState = isSearching,
            transitionSpec = {
                if (targetState && !initialState) {
                    (slideInVertically { it / 10 } + fadeIn(tween(220))).togetherWith(
                        slideOutVertically { -it / 10 } + fadeOut(tween(180))
                    )
                } else {
                    (slideInVertically { -it / 10 } + fadeIn(tween(220))).togetherWith(
                        slideOutVertically { it / 10 } + fadeOut(tween(180))
                    )
                }
            },
            label = "SearchResultDetailSearchContentTransition"
        ) { searching ->
            if (searching) {
                val searchBackdrop = rememberLayerBackdrop(backgroundColor = surfaceColor)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(surfaceColor)
                ) {
                    TopBarSection(
                        tabs = emptyList(),
                        selectedTabIndex = 0,
                        onTabSelected = {},
                        selectedSubTabIndex = 0,
                        onSubTabSelected = {},
                        isSearching = true,
                        searchQuery = searchQuery,
                        onSearchQueryChange = { searchQuery = it },
                        onSearchActiveChange = { active ->
                            isSearching = active
                            if (!active) searchQuery = ""
                        },
                        isCategoryDetailVisible = true,
                        categoryTitle = title,
                        onBackClick = {
                            isSearching = false
                            searchQuery = ""
                            onBackClick()
                        },
                        isTopBarVisible = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                    )
                    Box(modifier = Modifier.fillMaxSize().then(if (searchBackdrop != null) Modifier.layerBackdrop(searchBackdrop) else Modifier)) {
                        SearchResultsContent(
                            searchResults = displayedSearchResults,
                            searchListState = rememberLazyListState(),
                            viewModel = viewModel,
                            onSortClick = { showSearchSortSheet = true },
                            searchSelectedTabIndex = 0,
                            onSearchTabSelect = {},
                            searchTabs = searchTabs,
                            searchQuery = searchQuery,
                            showSearchTabs = false,
                            onMusicClick = onMusicClick,
                            onLongClick = onLongClick,
                        )
                    }
                }
            } else {
                MgListPage(
                    title = title,
                    onBack = onBackClick,
                    showLargeTitle = true,
                    enableBlur = true,
                    actions = {
                        // 2026-11-23 用户反馈「很多子页面右上角的那些按钮没有被改造」：
                        // 统一换成玻璃操作钮，跟左侧返回钮同材质、同滚动联动。
                        if (detailEditMode) {
                            MgGlassTopBarAction(
                                icon = MgaideIcons.Close,
                                contentDescription = tr("完成", ja = "完了", en = "Done", hk = "完成"),
                            ) {
                                detailEditMode = false
                                detailSelectedKeys = emptySet()
                            }
                        } else {
                            MgGlassTopBarAction(
                                icon = MgaideIcons.Tune,
                                contentDescription = tr("排序", ja = "並べ替え", en = "Sort", hk = "排序"),
                            ) { showSearchSortSheet = true }
                        }
                    },
                    bottomBarContent = null,
                    fixedHeaderContent = null,
                    floatingBottomContent = { _, _ ->
                        if (bottomPadding > 0.dp) {
                            Box(modifier = Modifier.fillMaxWidth().padding(bottom = bottomPadding))
                        }
                    },
                    // 悬浮底栏只是画在列表之上的浮层，不参与 LazyColumn 的滚动高度。
                    // 这里必须把底距真正写进 contentPadding，否则列表滚到底时最后几项
                    // 正好压在 mini 播放器下面，既点不到也划不上来（用户反馈）。
                    // = 底部浮层高度 + 12dp 呼吸空间。
                    bottomContentPadding = bottomPadding + 12.dp,
                    itemSpacing = 0.dp,
                    content = {
                        if (extraItems != null) {
                            val pinnedExtra = extraItems
                            if (pinnedExtra.isNotEmpty()) {
                                item(key = "extra_group_header") {
                                    FavoritesGroupHeader(title = title, count = pinnedExtra.size, isPinned = false)
                                }
                                pinnedExtra.forEachIndexed { index, item ->
                                    val style = when {
                                        pinnedExtra.size == 1 -> GroupCornerStyle.Single
                                        index == 0 -> GroupCornerStyle.First
                                        index == pinnedExtra.lastIndex -> GroupCornerStyle.Last
                                        else -> GroupCornerStyle.Middle
                                    }
                                    item(key = "extra_${item.key}") {
                                        ExtraItemRow(
                                            item = item,
                                            cornerStyle = style,
                                            query = query,
                                            onClick = {
                                                when (item) {
                                                    is SearchResultItem.Tool -> onToolEntryClick(item.entry)
                                                    is SearchResultItem.Mine -> onMineEntryClick(item.entry)
                                                    else -> {}
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        } else if (entryList != null && entryList.isNotEmpty()) {
                            item(key = "entry_group_header") {
                                FavoritesGroupHeader(title = title, count = entryList.size, isPinned = false)
                            }
                            entryList.forEachIndexed { index, item ->
                                val style = when {
                                    entryList.size == 1 -> GroupCornerStyle.Single
                                    index == 0 -> GroupCornerStyle.First
                                    index == entryList.lastIndex -> GroupCornerStyle.Last
                                    else -> GroupCornerStyle.Middle
                                }
                                item(key = "entry_${item.key}") {
                                    ExtraItemRow(
                                        item = item,
                                        cornerStyle = style,
                                        query = query,
                                        onClick = {
                                            when (item) {
                                                is SearchResultItem.Tool -> onToolEntryClick(item.entry)
                                                is SearchResultItem.Mine -> onMineEntryClick(item.entry)
                                                else -> {}
                                            }
                                        }
                                    )
                                }
                            }
                        } else {
                            favoritesGroupedItems(
                                // 2026-12-13 收藏置顶功能已移除：不再拆组，全部作为「其余」组渲染
                                pinnedList = emptyList(),
                                unpinnedList = displayedList,
                                isEditMode = detailEditMode,
                                selectedKeys = detailSelectedKeys,
                                query = query,
                                groupGap = 12.dp,
                                onMusicClick = { clicked ->
                                    onMusicClick(clicked, displayedList)
                                },
                                onLongClick = { clicked ->
                                    detailEditMode = true
                                    detailSelectedKeys = setOf(clicked.stableKey())
                                },
                                onMoreClick = { clicked ->
                                    onLongClick(clicked, displayedList)
                                },
                                onToggleSelect = { item ->
                                    val k = item.stableKey()
                                    detailSelectedKeys =
                                        if (detailSelectedKeys.contains(k)) detailSelectedKeys - k else detailSelectedKeys + k
                                }
                            )
                        }
                    }
                )
            }

        }

        AnimatedVisibility(
            visible = detailEditMode,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(tween(220)),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .then(if (detailIsWideScreen) Modifier.padding(bottom = 24.dp) else Modifier)
        ) {
            EditActionBar(
                selectedCount = detailSelectedItems.size,
                floating = detailIsWideScreen,
                onFavorite = onDetailFavorite,
                onDownload = onDetailDownload,
                miuixBackdrop = detailBackdrop,
                blurColors = detailBlurColors
            )
        }
    }
}

@Composable
private fun ExtraItemRow(
    item: SearchResultItem,
    cornerStyle: GroupCornerStyle,
    query: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier.padding(horizontal = 20.dp)
) {
    val iconBg: Color
    val iconVector: ImageVector?
    val iconResId: Int?
    when (item) {
        is SearchResultItem.Tool -> {
            iconBg = item.entry.iconBg
            iconVector = item.entry.icon
            iconResId = item.entry.iconResId
        }
        is SearchResultItem.Mine -> {
            iconBg = item.entry.iconBg
            iconVector = item.entry.icon
            iconResId = null
        }
        else -> {
            iconBg = Color(0xFFECEFF1)
            iconVector = null
            iconResId = null
        }
    }

    val containerColor = MiuixTheme.colorScheme.surfaceContainer
    val titleColor = MiuixTheme.colorScheme.onBackground
    val subtitleColor = MiuixTheme.colorScheme.onSurfaceContainerVariant

    val radius = 20.dp
    val shape = when (cornerStyle) {
        GroupCornerStyle.First -> RoundedCornerShape(topStart = radius, topEnd = radius)
        GroupCornerStyle.Middle -> RoundedCornerShape(0.dp)
        GroupCornerStyle.Last -> RoundedCornerShape(bottomStart = radius, bottomEnd = radius)
        GroupCornerStyle.Single -> RoundedCornerShape(radius)
    }

    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(70.dp)
            .clip(shape)
            .background(containerColor, shape)
            .pressable(interactionSource = interactionSource, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = {}
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                if (iconResId != null) {
                    Image(
                        painter = painterResource(iconResId),
                        contentDescription = item.title,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Icon(
                        imageVector = iconVector ?: androidx.compose.material.icons.Icons.Rounded.Apps,
                        contentDescription = item.title,
                        tint = iconTintFor(iconBg),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp)
            ) {
                val highlightColor = MiuixTheme.colorScheme.primary
                val annotatedTitle = remember(item.title, query) {
                    buildAnnotatedString {
                        if (query.isBlank()) {
                            append(item.title)
                        } else {
                            val lowerTitle = item.title.lowercase()
                            val lowerQuery = query.lowercase()
                            var start = 0
                            while (true) {
                                val idx = lowerTitle.indexOf(lowerQuery, start)
                                if (idx < 0) {
                                    append(item.title.substring(start))
                                    break
                                }
                                append(item.title.substring(start, idx))
                                withStyle(style = SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold)) {
                                    append(item.title.substring(idx, idx + query.length))
                                }
                                start = idx + query.length
                            }
                        }
                    }
                }
                Text(
                    text = annotatedTitle,
                    color = titleColor,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.path,
                    color = subtitleColor,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}