package com.sennagiapp.mgaide.ui.home

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.sennagiapp.mgaide.data.mine.MinePlaylistStore
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.nav.LocalPlayerOverlayVisible
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarAction
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.search.GlassSearchOverlay
import com.sennagiapp.mgaide.ui.search.appendWholeList
import com.sennagiapp.mgaide.ui.search.glassSearchBarTransition
import com.sennagiapp.mgaide.ui.search.rememberGlassSearchBarAlpha
import com.sennagiapp.mgaide.ui.theme.rememberSystemDarkTheme
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberScreenBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons







import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 歌单详情页（2026-12-15）：「我的」页音频分区的歌单卡片点开后进入。
 *
 * 版式与「我的收藏」详情页（[FavoritesDetailScreen]）同一套：MorphPageShell 一镜到底 +
 * MgListPage 折叠大标题 + [favoritesGroupedItems] 歌曲列表/网格（无置顶分组）。
 * 数据从 [MinePlaylistStore] 实时读（revision 驱动）：音乐库「添加到」/ 歌曲详情「添加到歌单」
 * 写入后卡片与这里同步刷新。
 *
 * 编辑态底栏照搬收藏页（[MgEditBottomBarContainer] + 4 个 [MgFloatingGlassAction]，
 * 与 mini 播放器同套升降 / 模糊动画），只把最左侧「取消收藏」换成「移除」——
 * 把选中的歌从歌单里删掉（[MinePlaylistStore.removeSongs]），不动「我的收藏」。
 */
@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    fallbackName: String,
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
    contentWindowOffsetX: Float = 0f,
    onEditModeActiveChange: (Boolean) -> Unit = {},
    onContentBackdropChange: (LayerBackdrop?) -> Unit = {},
) {
    // 编辑态上提到外层：预测性返回时先退出编辑，而不是直接关页面（与收藏页一致）
    var isEditMode by rememberSaveable(playlistId) { mutableStateOf(false) }
    var selectedKeys by remember(playlistId) { mutableStateOf<Set<String>>(emptySet()) }

    // 编辑态同步给宿主（HomeScreen 的 bottomBarDockTarget）：让 mini 播放器走与
    // 收藏页 / 搜索态同一套 dockFadeBlur（50px 模糊 + 缩到 0.72 + 淡出）联动退场。
    LaunchedEffect(isEditMode) { onEditModeActiveChange(isEditMode) }
    DisposableEffect(Unit) { onDispose { onEditModeActiveChange(false) } }

    // 播放界面是更上层的浮层：它可见时不接管返回，让系统返回先去关播放界面。
    val playerOverlayOpen = LocalPlayerOverlayVisible.current.value
    val predictiveBackEnabled = com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState().value
    val isDark = rememberSystemDarkTheme()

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
            if (isEditMode) {
                isEditMode = false
                selectedKeys = emptySet()
                true
            } else {
                false
            }
        },
        modifier = modifier,
    ) { _, canvasSize, onPageBack ->
        PlaylistDetailContent(
            playlistId = playlistId,
            fallbackName = fallbackName,
            contentWidthPx = canvasSize.width,
            viewModel = viewModel,
            onBackClick = onPageBack,
            onShowMusicActions = onShowMusicActions,
            isEditMode = isEditMode,
            selectedKeys = selectedKeys,
            onEditModeChange = { editing ->
                isEditMode = editing
                if (!editing) selectedKeys = emptySet()
            },
            onSelectedKeysChange = { selectedKeys = it },
            onContentBackdropChange = onContentBackdropChange,
        )
    }
}

@Composable
private fun PlaylistDetailContent(
    playlistId: String,
    fallbackName: String,
    contentWidthPx: Int,
    viewModel: MusicViewModel,
    onBackClick: () -> Unit,
    onShowMusicActions: (MusicItem, List<MusicItem>) -> Unit,
    isEditMode: Boolean,
    selectedKeys: Set<String>,
    onEditModeChange: (Boolean) -> Unit,
    onSelectedKeysChange: (Set<String>) -> Unit,
    onContentBackdropChange: (LayerBackdrop?) -> Unit,
) {
    val context = LocalContext.current
    val revision by MinePlaylistStore.revision.collectAsState()
    val playlist = remember(revision, playlistId) {
        MinePlaylistStore.load(context).firstOrNull { it.id == playlistId }
    }
    val title = playlist?.name ?: fallbackName
    val songs = playlist?.songs.orEmpty()

    val selectedItems = remember(songs, selectedKeys) {
        songs.filter { selectedKeys.contains(it.stableKey()) }
    }
    fun exitEdit() {
        onEditModeChange(false)
    }
    // 「添加到」歌单选择弹窗（2026-12-15）：点「添加到」时记下当前选中的歌
    var addToPlaylistItems by remember { mutableStateOf<List<MusicItem>>(emptyList()) }

    // ── 搜歌（2026-12-16 用户「歌单页补上搜索，具体实现参考我的收藏页」）：──
    // 与收藏页同一条链路：顶栏搜索钮 → GlassSearchOverlay 浮层 → viewModel.search(q, songs)
    // 只在当前歌单歌曲里搜 → SearchResultsContent 渲染，长按同样进编辑态。
    var isSearching by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showSearchSortSheet by remember { mutableStateOf(false) }
    var searchSortMode by rememberSaveable { mutableStateOf(MusicLibrarySortMode.DateDesc) }
    LaunchedEffect(searchQuery) {
        viewModel.search(searchQuery, songs)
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
    // 搜索态顶栏 / 内容区退场（与收藏页、首页同一条曲线）
    val searchBarAlpha = rememberGlassSearchBarAlpha(isSearching)
    val searchContentShift by animateFloatAsState(
        targetValue = if (isSearching) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "playlistSearchContentShift",
    )

    // ── 视图模式与网格列数：与收藏页同一口径（容器实测宽 + 去抖 + 扣侧栏让位）──
    var viewMode by rememberSaveable { mutableStateOf(LibraryViewMode.List) }
    var settledWidthPx by remember { mutableStateOf(0) }
    LaunchedEffect(contentWidthPx) {
        if (contentWidthPx > 0) {
            if (settledWidthPx == 0) {
                settledWidthPx = contentWidthPx
            } else {
                kotlinx.coroutines.delay(80)
                settledWidthPx = contentWidthPx
            }
        }
    }
    val screenWidthDp = if (settledWidthPx > 0) {
        with(LocalDensity.current) {
            (settledWidthPx.toDp().value - LocalRailContentInset.current.value).roundToInt()
        }
    } else {
        LocalConfiguration.current.screenWidthDp
    }
    val gridReflow = rememberGridReflowState()
    val gridColumns = rememberReflowedColumns(
        targetColumns = libraryGridColumns(screenWidthDp),
        widthKey = settledWidthPx,
        reflow = gridReflow,
    )

    // ── 编辑底栏玻璃材质：照搬收藏页的页面背板录制 + 上报 ──
    val editBarSurface = MiuixTheme.colorScheme.surface
    val editBarBackdrop = rememberScreenBackdrop(backgroundColor = editBarSurface)
    DisposableEffect(editBarBackdrop) {
        onContentBackdropChange(editBarBackdrop)
        onDispose { onContentBackdropChange(null) }
    }

    if (showSearchSortSheet) {
        MusicLibrarySortSheet(
            current = searchSortMode,
            onSelect = { mode -> searchSortMode = mode },
            onDismissRequest = { showSearchSortSheet = false }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize().layerBackdrop(editBarBackdrop)) {
            MgListPage(
                title = if (isEditMode) {
                    if (selectedKeys.isEmpty()) {
                        tr("请选择歌曲", ja = "曲を選択してください", en = "Select songs", hk = "請選擇歌曲")
                    } else {
                        tr(
                            "已选择${selectedKeys.size}首",
                            ja = "${selectedKeys.size}曲を選択中",
                            en = "${selectedKeys.size} selected",
                            hk = "已選擇${selectedKeys.size}首",
                        )
                    }
                } else {
                    title
                },
                titleCrossfadeKey = if (isEditMode) {
                    if (selectedKeys.isEmpty()) "edit:none" else "edit:${selectedKeys.size}"
                } else {
                    "normal"
                },
                onBack = onBackClick,
                editing = isEditMode,
                editingNavigationIcon = {
                    MgGlassTopBarAction(
                        icon = MgaideIcons.Close,
                        iconSize = 28.dp,
                        contentDescription = tr("完成", ja = "完了", en = "Done", hk = "完成"),
                    ) { exitEdit() }
                },
                editingActions = {
                    if (songs.isNotEmpty()) {
                        val allSelected = selectedKeys.size == songs.size
                        MgGlassTopBarAction(
                            icon = if (allSelected) MgaideIcons.SelectAll else MgaideIcons.MultiSelect,
                            iconSize = 28.dp,
                            contentDescription = tr("全选", ja = "すべて選択", en = "Select all", hk = "全選"),
                        ) {
                            onSelectedKeysChange(
                                if (allSelected) {
                                    emptySet()
                                } else {
                                    songs.map { it.stableKey() }.toSet()
                                }
                            )
                        }
                    }
                },
                // 顶栏内容层退场（与收藏页 / 首页同一条：0.9 缩放 + 50px 模糊 + 150ms 淡出）
                topBarContentModifier = Modifier.glassSearchBarTransition(isSearching) {
                    searchBarAlpha.value
                },
                actions = {
                    if (songs.isNotEmpty() && !isEditMode) {
                        MgGlassTopBarAction(
                            icon = MgaideIcons.Search,
                            contentDescription = tr("搜索", ja = "検索", en = "Search", hk = "搜尋"),
                        ) { isSearching = true }
                        LibrarySortButton(
                            sortMode = MusicLibrarySortMode.AddedTimeDesc,
                            onSortModeChange = {},
                            viewMode = viewMode,
                            onViewModeChange = { viewMode = it },
                            showViewModeSwitch = true,
                        )
                    }
                },
                // 内容区退场（收藏页同一条：上移 40dp + 同步淡出），仍保留宽度实测回调
                contentTransitionModifier = Modifier
                    .onSizeChanged { settledWidthPx = it.width }
                    .graphicsLayer {
                        alpha = searchBarAlpha.value
                        translationY = -40.dp.toPx() * searchContentShift
                    },
                bottomContentPadding = 120.dp,
                itemSpacing = 0.dp,
            ) {
                if (songs.isEmpty()) {
                    item(key = "playlist_empty") {
                        Text(
                            text = tr(
                                "歌单里还没有歌曲",
                                ja = "プレイリストにはまだ曲がありません",
                                en = "No songs in this playlist yet",
                                hk = "歌單入面仲未有歌",
                            ),
                            fontSize = 15.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 48.dp),
                        )
                    }
                } else {
                    favoritesGroupedItems(
                        // 歌单没有置顶分组：全部作为「其余」渲染（置顶组传空 → 不出现置顶标题）
                        pinnedList = emptyList(),
                        unpinnedList = songs,
                        isEditMode = isEditMode,
                        selectedKeys = selectedKeys,
                        groupGap = 12.dp,
                        viewMode = viewMode,
                        gridColumns = gridColumns,
                        gridReflow = gridReflow,
                        onMusicClick = { clicked -> viewModel.playMusic(clicked, songs) },
                        onLongClick = { clicked ->
                            onEditModeChange(true)
                            onSelectedKeysChange(setOf(clicked.stableKey()))
                        },
                        onMoreClick = { clicked -> onShowMusicActions(clicked, songs) },
                        onToggleSelect = { item ->
                            val k = item.stableKey()
                            onSelectedKeysChange(
                                if (selectedKeys.contains(k)) selectedKeys - k else selectedKeys + k
                            )
                        },
                    )
                }
            }
        }

        // 搜歌浮层（2026-12-16，与收藏页同款首页搜索浮层；必须常驻组合用 expanded 驱动进出场动画）
        val playlistSearchListState = rememberLazyListState()
        GlassSearchOverlay(
            expanded = isSearching,
            onDismissRequest = {
                isSearching = false
                searchQuery = ""
                exitEdit()
                onSelectedKeysChange(emptySet())
            },
            label = tr("搜索歌单歌曲", ja = "プレイリストの曲を検索", en = "Search playlist", hk = "搜尋歌單歌曲"),
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            modifier = Modifier
                .align(Alignment.TopStart)
                .zIndex(21f),
        ) { q ->
            if (q.isBlank()) {
                Box(modifier = Modifier.fillMaxWidth().height(120.dp))
            } else {
                SearchResultsContent(
                    searchResults = displayedSearchResults,
                    searchListState = playlistSearchListState,
                    viewModel = viewModel,
                    onSortClick = { showSearchSortSheet = true },
                    searchSelectedTabIndex = 0,
                    onSearchTabSelect = {},
                    searchTabs = searchTabs,
                    searchQuery = searchQuery,
                    showSearchTabs = false,
                    showSortButton = false,
                    showEditButton = false,
                    // 2026-12-16 用户「歌单搜索点击后先排搜索结果，然后播放整个歌单」：
                    // 命中项在前，整个歌单去重接在后面。
                    onMusicClick = { item, list -> viewModel.playMusic(item, appendWholeList(list, songs)) },
                    onLongClick = { item, _ ->
                        onEditModeChange(true)
                        onSelectedKeysChange(setOf(item.stableKey()))
                    },
                    onMoreClick = { item, list -> onShowMusicActions(item, list) },
                    listTopPadding = 0.dp,
                    headerInList = true,
                    editModeExternal = isEditMode,
                    selectedKeysExternal = selectedKeys,
                    onToggleSelectExternal = { item ->
                        val k = item.stableKey()
                        onSelectedKeysChange(
                            if (selectedKeys.contains(k)) selectedKeys - k else selectedKeys + k
                        )
                    }
                )
            }
        }

        // 编辑态底部操作栏：与收藏页同一套（MgEditBottomBarContainer 升降 + 模糊动画，
        // 与 mini 播放器联动），最左侧「取消收藏」换成「移除」。
        val barForeground = if (com.sennagiapp.mgaide.ui.theme.rememberEffectiveDarkTheme()) {
            Color.White
        } else {
            Color(0xFF1A1A1A)
        }
        MgEditBottomBarContainer(
            visible = isEditMode,
            backdrop = editBarBackdrop,
            lightContent = barForeground == Color(0xFF1A1A1A),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            MgFloatingGlassAction(
                label = tr("移除", ja = "削除", en = "Remove", hk = "移除"),
                icon = MgaideIcons.Delete,
                enabled = selectedItems.isNotEmpty(),
                onClick = {
                    val count = selectedItems.size
                    if (count > 0) {
                        MinePlaylistStore.removeSongs(context, playlistId, selectedItems)
                        android.widget.Toast.makeText(
                            context,
                            tr(
                                "已移除 $count 首",
                                ja = "$count 曲を削除しました",
                                en = "Removed $count songs",
                                hk = "已移除 $count 首",
                            ),
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    }
                    exitEdit()
                },
                contentColor = barForeground,
                modifier = editBarActionWidth(),
            )
            MgFloatingGlassAction(
                label = tr("下载", ja = "ダウンロード", en = "Download", hk = "下載"),
                icon = MgaideIcons.Download,
                enabled = selectedItems.isNotEmpty(),
                onClick = {
                    selectedItems.forEach { viewModel.downloadMusic(it) }
                    android.widget.Toast.makeText(
                        context,
                        tr(
                            "已开始下载 ${selectedItems.size} 首",
                            ja = "${selectedItems.size} 曲のダウンロードを開始しました",
                            en = "Started downloading ${selectedItems.size} songs",
                            hk = "已開始下載 ${selectedItems.size} 首",
                        ),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                },
                contentColor = barForeground,
                modifier = editBarActionWidth(),
            )
            MgFloatingGlassAction(
                label = tr("发送", ja = "送信", en = "Send", hk = "發送"),
                icon = MgaideIcons.Send,
                enabled = selectedItems.isNotEmpty(),
                onClick = { startBatchShare(context, viewModel, selectedItems) },
                contentColor = barForeground,
                modifier = editBarActionWidth(),
            )
            MgFloatingGlassAction(
                label = tr("添加到", ja = "追加先", en = "Add to", hk = "加入至"),
                icon = MgaideIcons.AddCircle,
                enabled = selectedItems.isNotEmpty(),
                onClick = { addToPlaylistItems = selectedItems },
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
                    onAdded = { exitEdit() },
                )
            }
        }
        // 「发送」的下载进度弹窗（与收藏页同一个组件）
        val batchShareRunning by viewModel.batchShareRunning.collectAsState()
        BatchShareProgressDialog(
            viewModel = viewModel,
            show = batchShareRunning,
            onCancel = { viewModel.cancelBatchShare() },
        )
    }
}
