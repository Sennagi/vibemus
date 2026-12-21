package com.sennagiapp.mgaide.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sennagiapp.mgaide.MGAideApplication
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.nav.LocalMusicActionSheetTrigger
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarAction
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.home.MgFloatingGlassAction
import com.sennagiapp.mgaide.ui.home.MgFloatingGlassBar
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import com.sennagiapp.mgaide.ui.i18n.tr
import top.yukonga.miuix.kmp.icon.MiuixIcons
// 底栏用的是普通图标集（24dp 网格，与悬浮底栏 24dp 图标位匹配）
import com.sennagiapp.mgaide.ui.theme.MgaideIcons






// 顶栏两项用玻璃图标集（28dp 网格），须显式 import 扩展属性



import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/**
 * 四个分类页（常规曲库 / 线下Live / 直播切片 / 语音素材）的编辑态共享开关。
 *
 * 2026-12-05 用户口径「长按进入编辑态要收起 mini 播放器显示编辑底栏，现在只有音乐
 * 收藏页有这个逻辑」：分类页是独立 Route，渲染在 NavGraph 的 Scaffold content 里，
 * HomeScreen 摸不到它的本地状态 —— 所以把编辑态提到文件级，HomeScreen 的
 * `hideMiniForOverlay` 直接读这里来收 mini（与 libraryEditMode / favoritesEditMode
 * 同一条链路）。离开页面时清零，避免下次进入别的分类页残留编辑态。
 */
internal val CategoryEditModeActive = mutableStateOf(false)

/**
 * 「常规曲库 / 线下Live / 直播切片 / 语音素材」各自的完整列表页。
 *
 * 2026-11-25 用户口径：
 *  「点击之后可以进入一个新页面展示列表（列表样式参考现有的常规页所有特性，
 *    进入动画参考Melox的音乐库页进入艺术家那样用常规的miuix进入，且保持底栏和mini播放器，
 *    顶部有可折叠标题和返回按钮、排序按钮）」
 *
 * 逐条对应：
 *  · **新页面 + 常规 miuix 进入动画**：注册成 NavGraph 的一个普通 Route（[Route.HomeCategory]），
 *    走 NavDisplay 的标准推入转场（就是「音乐库页进入艺术家页」那一套），不做自定义 morph。
 *  · **保持底栏和 mini 播放器**：Route 渲染在 NavGraph 的 Scaffold content 里，
 *    底栏与 mini 播放器是它的兄弟节点，天然还在。
 *  · **可折叠标题 + 返回按钮 + 排序按钮**：整页用 [MgListPage]（miuix 玻璃顶栏 +
 *    GlassTopAppBar 的大标题折叠 + 玻璃返回钮），`actions` 里挂 [LibrarySortButton]。
 *
 * 2026-11-28 三项调整：
 *  ① 列表通过 [categorySongItems] 复用收藏页的扁平歌曲行。
 *  ② 语音素材页右侧的「更多」换成旧版素材卡那对按钮：下载 + 试听。
 *  ③ 语音素材页去掉排序下拉里的列表/网格切换 —— 素材卡片是固定形态的单列卡，
 *    网格态没有对应实现，切过去只会得到一个没有按钮的降级视图。
 *
 * 2026-11-29 用户口径「常规曲库 线下Live 直播切片的右侧更多按钮，点击触发歌曲详情弹窗，
 * 而不是现在的进入多选状态」：右端「更多」原先接的是与长按同一个分支（进多选并勾中该行），
 * 现在改走 NavGraph 根级的 [LocalMusicActionSheetTrigger]，弹的是收藏页那同一个歌曲菜单。
 * 长按进多选的入口保持不变。
 */
@Composable
internal fun HomeCategoryScreen(
    category: AudioCategory,
    onBack: () -> Unit,
) {
    val viewModel: MusicViewModel = MGAideApplication.instance.sharedMusicViewModel
    val context = LocalContext.current
    // 全局歌曲菜单触发器（NavGraph 根级 provider）。
    // 写一个非空 MusicItem 就会弹出 MusicActionSheet —— 与收藏页、曲库页长按同一个弹窗。
    val actionSheetTrigger = LocalMusicActionSheetTrigger.current
    val qukuList by viewModel.qukuList.collectAsState()
    val liveList by viewModel.liveList.collectAsState()
    val sliceList by viewModel.sliceList.collectAsState()
    val materialList by viewModel.materialList.collectAsState()
    // FM 四页（2026-12-21）：S1~S3 读 FMData 的静态资源；「我的收藏」读**独立的 FM 收藏存储**
    // （MusicFavorites.fmFavoritesList，key 前缀 fmFavoriteKeyPrefix）。
    // 2026-12-21 用户「那个收藏要收藏到 FM 板块的我的收藏里，而不是我的页的我的收藏」：
    // 此前用 `favoritesList.filter { isFM }` 是「我的」页收藏 ∩ FM 的错误口径，已改。
    // 底层 toggleFavorite / isFavorite 对 FM 曲目已自动分流到 FM 收藏，这里只需换数据源。
    val fmFavoritesList by viewModel.fmFavoritesList.collectAsState()

    // 四类各对应曲库页已有的一个数据源，与推荐页那四行卡片同一个源
    val source = when (category) {
        AudioCategory.Library -> qukuList
        AudioCategory.Live -> liveList
        AudioCategory.Slice -> sliceList
        AudioCategory.Material -> materialList
        AudioCategory.FmS1 -> com.sennagiapp.mgaide.data.model.FMData.s1
        AudioCategory.FmS2 -> com.sennagiapp.mgaide.data.model.FMData.s2
        AudioCategory.FmS3 -> com.sennagiapp.mgaide.data.model.FMData.s3
        AudioCategory.FmFavorites -> fmFavoritesList
    }
    // 语音素材是「素材卡」形态，不是歌曲：列表行右侧给下载 + 试听，而不是「更多」菜单。
    val isMaterial = category == AudioCategory.Material

    // 排序：进页面默认「歌曲日期降序」，与常规页同一默认值；按分类各记一份
    var sortMode by rememberSaveable(category) { mutableStateOf(MusicLibrarySortMode.DateDesc) }
    // 多选编辑态（长按进入，与常规页口径一致）；按 MutableState 委托读写共享状态，
    // 见 [CategoryEditModeActive]
    var editMode by CategoryEditModeActive
    var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    DisposableEffect(Unit) { onDispose { CategoryEditModeActive.value = false } }
    // 编辑态下返回键先退出多选，不退出页面（与收藏页同口径）
    BackHandler(enabled = editMode) {
        editMode = false
        selectedKeys = emptySet()
    }

    // ── 视图模式（列表 / 宫格）────────────────────────────────────────────────
    // 2026-11-29 用户反馈「宫格现在点不了」：原先本页调用 [LibrarySortButton] 时
    // 没传 viewMode / onViewModeChange，菜单里那两项接的是组件默认的空 lambda ——
    // 点下去什么都不发生。这里补齐状态，并按分类各记一份（与 sortMode 同口径）。
    //
    // 显式用 `rememberSaveable(category)` 而不是全局一份：常规曲库切宫格不该顺带
    // 把线下Live 也切成宫格，那四个分类的数据形态互不相同。
    val viewPrefs = remember {
        context.getSharedPreferences(PrefsFiles.Settings, android.content.Context.MODE_PRIVATE)
    }
    var viewMode by rememberSaveable(category) {
        mutableStateOf(
            if (viewPrefs.getBoolean(viewModePrefKey(category), false)) {
                LibraryViewMode.Grid
            } else {
                LibraryViewMode.List
            }
        )
    }
    // ── 列数按容器实测宽度自适应（与收藏页同款）──────────────────────────────
    // 2026-12-15 用户「音乐库那三个可以切换为宫格的页面……现在那三个我看横竖屏没有
    // 自适应网格，坏掉了」：这里原先读 `LocalConfiguration.current.screenWidthDp`。
    // 本 Activity 自理 orientation|screenSize（configChanges），这批 ROM 上 Configuration
    // 字段不可靠（见 MainActivity 与 SettingsPlaybackStyleScreen 的注释），横竖切换后
    // 屏宽仍报旧值 → 列数永远不跟着变。
    // 改用布局实测宽（`onSizeChanged` 上报，横竖切换时必然重测）：
    //   · 本页浮层（MorphPageShell）铺满全屏，侧栏让位由 `LocalRailContentInset` 承担，
    //     所以列数要按「扣掉侧栏后的可用宽」算（收藏页同一口径）；
    //   · 宽度停稳 80ms 后再重排（首次实测立即采用），侧栏开关的宽度动画先走完，
    //     避免中途按过渡宽度反复换列。
    val categoryDensity = LocalDensity.current
    val railContentInsetDp = LocalRailContentInset.current.value
    var categoryContentWidthPx by remember { mutableStateOf(0) }
    var settledCategoryWidthPx by remember { mutableStateOf(0) }
    LaunchedEffect(categoryContentWidthPx) {
        if (categoryContentWidthPx > 0) {
            if (settledCategoryWidthPx == 0) {
                settledCategoryWidthPx = categoryContentWidthPx
            } else {
                kotlinx.coroutines.delay(80)
                settledCategoryWidthPx = categoryContentWidthPx
            }
        }
    }
    val categoryScreenWidthDp = if (settledCategoryWidthPx > 0) {
        with(categoryDensity) {
            (settledCategoryWidthPx.toDp().value - railContentInsetDp).roundToInt()
        }
    } else {
        LocalConfiguration.current.screenWidthDp
    }
    val categoryGridReflow = rememberGridReflowState()
    val categoryGridColumns = rememberReflowedColumns(
        targetColumns = libraryGridColumns(categoryScreenWidthDp),
        widthKey = settledCategoryWidthPx,
        reflow = categoryGridReflow,
    )
    // 容器实测宽（px）：挂在内容层顶部的 Box 上，横竖切换 / 侧栏开关都会重新上报
    val categorySizeModifier = Modifier.onSizeChanged { categoryContentWidthPx = it.width }
    fun setViewMode(mode: LibraryViewMode) {
        viewMode = mode
        viewPrefs.edit().putBoolean(viewModePrefKey(category), mode == LibraryViewMode.Grid).apply()
    }

    // 素材页不给切宫格（见文件头第 ③ 条），那边 viewMode 恒为 List。
    val effectiveViewMode = if (isMaterial) LibraryViewMode.List else viewMode

    val displayedList = remember(source, sortMode) { sortCategorySongs(source, sortMode) }

    // ── 编辑底栏（2026-12-12 用户「底栏换成和媒体查看页底部一样的悬浮底栏」）────
    // 换成悬浮玻璃胶囊（MgFloatingGlassBar）：与媒体查看页底栏同一套材质与投影。
    // 采样背板直接用 MgListPage 的 floatingBottomContent 回调入参（模板内容盒的背板），
    // 不再自建内容盒 + 第二块背板 —— 顶栏与底栏采同一份画面，也省掉一层布局。
    // mini 播放器的收起仍由 HomeScreen 读 [CategoryEditModeActive] 完成。
    val categorySelectedItems = remember(displayedList, selectedKeys) {
        displayedList.filter { selectedKeys.contains(it.stableKey()) }
    }
    // 「添加到」歌单选择弹窗（2026-12-15）：点「添加到」时记下当前选中的歌，弹窗关闭后清空。
    var addToPlaylistItems by remember { mutableStateOf<List<MusicItem>>(emptyList()) }

    // ── 语音素材的试听 / 下载状态 ──────────────────────────────────────────────
    //
    // ⚠️ 试听走 viewModel.playPreview（独立 previewPlayer），**不经过主播放器**，
    // 所以 mini 播放器不会接管、也不会进听歌记录。2026-11-28 用户口径
    // 「语音试听点了之后会用mini播放器来播放，之前不是说过了要直接试听，
    //  不要用mini播放器去对接也不要计入听歌记录里」——之前分类页把点击接到了
    // playMusic，这次一并改回 playPreview。
    val previewState by viewModel.previewState.collectAsState()
    val previewProgress by viewModel.previewProgress.collectAsState()
    val downloadState by viewModel.downloadState.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()
    val currentDownloadItem by viewModel.currentDownloadItem.collectAsState()
    val downloadedFiles by viewModel.downloadedFiles.collectAsState()

    // 「发送」批量下载进度弹窗：显隐直接跟随 ViewModel 的运行态，
    // 下载结束（成功或失败）自动收起；取消走 cancelBatchShare。
    val batchShareRunning by viewModel.batchShareRunning.collectAsState()

    fun exitEditMode() {
        editMode = false
        selectedKeys = emptySet()
    }

    // 编辑态标题：选择状态文案（Melox 口径）。三态用 key 驱动模板的标题交叉淡入，
    // 字符串一变（0 首 → x 首 → 分类名）都走「旧标题淡出、新标题淡入」而不是硬切。
    val editTitleKey: Any = when {
        !editMode -> category
        selectedKeys.isEmpty() -> "edit:none"
        else -> "edit:${selectedKeys.size}"
    }

    MgListPage(
        title = if (editMode) {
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
            category.title
        },
        titleCrossfadeKey = editTitleKey,
        onBack = onBack,
        // 左侧：返回键 ↔ 关闭钮交叉淡入（2026-12-12 用户「图标的切换要加入渐变动画」）。
        // 返回键由模板自己画，这里只给编辑态那一份，两态之间由模板做交叉淡入。
        editingNavigationIcon = {
            // 玻璃图标集按 28dp 网格绘制，必须显式给 28dp（与返回键、排序钮同规格）
            MgGlassTopBarAction(
                icon = MgaideIcons.Close,
                iconSize = 28.dp,
                contentDescription = tr("完成", ja = "完了", en = "Done", hk = "完成"),
            ) { exitEditMode() }
        },
        editing = editMode,
        // 容器实测宽：挂在内容层顶部（列表宽度即整页可用宽），横竖切换时必重测
        contentTransitionModifier = categorySizeModifier,
        // 与收藏详情页同口径：给底栏 / mini 播放器留出高度
        bottomContentPadding = 120.dp,
        // 2026-11-30 列表改成 Melox 的「扁平行」后，行自身靠 8dp 上下内边距留白，
        // 不再需要外部行间距（原来这里填 0.dp 是因为那时每行是同一个圆角融合块的组成部分，
        // 加了间距会把块拆开）。保留 0 即可，不要再改大 —— 否则行会显得散。
        itemSpacing = 0.dp,
        // 悬浮编辑底栏：模板把它渲染在内容盒的**兄弟**层（zIndex 2f），
        // 传入的 backdrop 就是内容盒的采样背板 —— 不会自采样（旧实现靠手工双层 Box 保证这一点）。
        // ⚠️ 槽位必须**常驻**（不能写成 `if (editMode) … else null`）：否则退出编辑态那一帧
        // 整个槽位被移出组合，MgEditBottomBarContainer 的下降 + 模糊退场动画没机会播。
        // 显隐交给容器内部的 visible 驱动，退场跑完它自己 return。
        floatingBottomContent = { pageBackdrop, _ ->
                // 2026-12-12 用户「编辑底栏没有任何动画，要做上升和下降动画，并且伴随和
                // mini 播放器进入退出一样的模糊渐变效果」：外壳换成 MgEditBottomBarContainer，
                // 与搜索态收放 mini / 底栏同一条 dockFadeBlur 曲线。
                // 悬浮高度（导航条避让 + 下压 10dp）已含在 MgFloatingGlassBar 内，这里不再加 bottom padding。
                val barForeground = if (com.sennagiapp.mgaide.ui.theme.rememberEffectiveDarkTheme()) {
                    Color.White
                } else {
                    Color(0xFF1A1A1A)
                }
                MgEditBottomBarContainer(
                    visible = editMode,
                    backdrop = pageBackdrop,
                    lightContent = barForeground == Color(0xFF1A1A1A),
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                        MgFloatingGlassAction(
                            label = tr("收藏", ja = "お気に入り", en = "Favorites", hk = "收藏"),
                            icon = MgaideIcons.Favorites,
                            enabled = categorySelectedItems.isNotEmpty(),
                            onClick = {
                                    val items = categorySelectedItems
                                    if (items.isEmpty()) {
                                        android.widget.Toast.makeText(
                                            context,
                                            tr("请选择歌曲", ja = "曲を選択してください", en = "Select a song", hk = "請選擇歌曲"),
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        items.forEach { item ->
                                            if (!viewModel.isFavorite(item)) viewModel.toggleFavorite(item)
                                        }
                                        selectedKeys = emptySet()
                                        editMode = false
                                        android.widget.Toast.makeText(
                                            context,
                                            tr("收藏成功 ${items.size} 首", ja = "${items.size} 曲をお気に入りに追加しました", en = "Added ${items.size} songs to favorites", hk = "已收藏 ${items.size} 首"),
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                            },
                            contentColor = barForeground,
                            modifier = editBarActionWidth(),
                        )
                        MgFloatingGlassAction(
                            label = tr("下载", ja = "ダウンロード", en = "Download", hk = "下載"),
                            icon = MgaideIcons.Download,
                            enabled = categorySelectedItems.isNotEmpty(),
                            onClick = {
                                val items = categorySelectedItems
                                if (items.isEmpty()) {
                                    android.widget.Toast.makeText(
                                        context,
                                        tr("请选择歌曲", ja = "曲を選択してください", en = "Select a song", hk = "請選擇歌曲"),
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    items.forEach { item ->
                                        viewModel.downloadMusicWithProgress(context, item) {}
                                    }
                                    android.widget.Toast.makeText(
                                        context,
                                        tr("已添加 ${items.size} 个下载任务", ja = "${items.size} 件のダウンロードを追加しました", en = "Added ${items.size} downloads", hk = "已加入 ${items.size} 個下載任務"),
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                            contentColor = barForeground,
                            modifier = editBarActionWidth(),
                        )
                        // 2026-12-12 新增「发送」：先把选中的全部下载好，再弹系统分享面板
                        MgFloatingGlassAction(
                            label = tr("发送", ja = "送信", en = "Send", hk = "發送"),
                            icon = MgaideIcons.Send,
                            enabled = categorySelectedItems.isNotEmpty(),
                            onClick = {
                                val items = categorySelectedItems
                                if (items.isEmpty()) {
                                    android.widget.Toast.makeText(
                                        context,
                                        tr("请选择歌曲", ja = "曲を選択してください", en = "Select a song", hk = "請選擇歌曲"),
                                        android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    startBatchShare(context, viewModel, items)
                                }
                            },
                            contentColor = barForeground,
                            modifier = editBarActionWidth(),
                        )
                        // 2026-12-15「添加到」：打开歌单选择弹窗，选已有歌单或新建（不允许重复添加同一首）
                        // 2026-12-21 用户「FM 页的编辑底栏不需要“添加到”」：FM 三季 + FM 收藏四页不渲染
                        if (!category.isFm) {
                            MgFloatingGlassAction(
                                label = tr("添加到", ja = "追加先", en = "Add to", hk = "加入至"),
                                icon = MgaideIcons.AddCircle,
                                enabled = categorySelectedItems.isNotEmpty(),
                                onClick = { addToPlaylistItems = categorySelectedItems },
                                contentColor = barForeground,
                                modifier = editBarActionWidth(),
                            )
                        }
                }
        },
        actions = {
            LibrarySortButton(
                sortMode = sortMode,
                onSortModeChange = { sortMode = it },
                // 视图模式（列表 / 宫格）
                viewMode = effectiveViewMode,
                onViewModeChange = { setViewMode(it) },
                // 素材页不给视图切换（见文件头第 ③ 条）
                showViewModeSwitch = !isMaterial,
            )
        },
        // 右侧：排序钮 ↔ 多选钮交叉淡入（2026-12-12 用户「右侧变成多选」）
        editingActions = {
            val allSelected = displayedList.isNotEmpty() && selectedKeys.size == displayedList.size
            MgGlassTopBarAction(
                icon = if (allSelected) MgaideIcons.SelectAll else MgaideIcons.MultiSelect,
                iconSize = 28.dp,
                contentDescription = tr("全选", ja = "すべて選択", en = "Select all", hk = "全選"),
            ) {
                selectedKeys = if (allSelected) {
                    emptySet()
                } else {
                    displayedList.map { it.stableKey() }.toSet()
                }
            }
        },
    ) {
        // 2026-11-30 用户「你是不是多层嵌套了。边距有点大，和 melox 的不像」：
        // 这里原来有一个 `Spacer(height = 8.dp)` 的 category_top_gap，而 MgListPage
        // 的 contentPadding.top 里已经含 SecondaryPageContentTopPadding(8dp) ——
        // 两层一叠，列表首行被推下 16dp。Melox 那边没有这层额外 gap，故移除。
        categorySongItems(
            items = displayedList,
            isEditMode = editMode,
            selectedKeys = selectedKeys,
            // 2026-11-29 用户「优化语音素材页的列表，它左侧不需要显示专辑图」：
            // 素材条目本来就没有封面，留着只是那块灰占位，直接去掉。
            showArtwork = !isMaterial,
            onMusicClick = { item ->
                if (isMaterial) {
                    // 素材：直接试听，不占主播放器
                    item.url?.let { viewModel.playPreview(it) }
                } else {
                    viewModel.playMusic(item, displayedList)
                }
            },
            // 长按进入多选（用户口径「比如长按进入多选模式」）
            onLongClick = { item ->
                editMode = true
                selectedKeys = setOf(item.stableKey())
            },
            // 2026-11-29 用户口径「常规曲库 线下Live 直播切片的右侧更多按钮，点击触发
            // 歌曲详情弹窗，而不是现在的进入多选状态」：
            // 之前这里跟 onLongClick 一模一样（进多选并勾中该行），右端那颗「更多」和长按
            // 成了同一个动作 —— 用户看到的是「点更多 = 进多选」。
            // 现在改为走 NavGraph 根级的全局歌曲菜单（MusicActionSheetOverlay）：
            // 它与收藏页、曲库页长按弹的是同一个 MusicActionSheet，行为天然一致。
            // 素材页不吃这条 —— 它的右端是 trailing 插槽（下载 + 试听），压根没有「更多」。
            onMoreClick = { item ->
                actionSheetTrigger.value = item
            },
            onToggleSelect = { item ->
                val k = item.stableKey()
                selectedKeys = if (selectedKeys.contains(k)) selectedKeys - k else selectedKeys + k
            },
            // 素材页右端换成旧版那对圆按钮；其余三页保持「更多」。
            trailing = if (isMaterial) {
                { item ->
                    val isPreviewing = previewState == item.url
                    val isDownloading =
                        downloadState == ShareButtonState.Downloading && currentDownloadItem == item
                    val isDownloadSuccess =
                        downloadState == ShareButtonState.Success && currentDownloadItem == item

                    val expectedFileName = remember(item.title, item.artist) {
                        viewModel.getFileName(item)
                    }
                    val downloadedNames = remember(downloadedFiles) {
                        downloadedFiles.mapNotNull {
                            it.tips ?: it.url?.let { path -> java.io.File(path).name }
                        }.toHashSet()
                    }
                    var isDownloaded by remember(item.url, expectedFileName) {
                        mutableStateOf(
                            downloadedNames.contains(expectedFileName) ||
                                downloadedNames.map { it.removeSuffix(".mp3") }
                                    .contains(expectedFileName.removeSuffix(".mp3"))
                        )
                    }
                    androidx.compose.runtime.LaunchedEffect(downloadState, currentDownloadItem) {
                        if (downloadState == ShareButtonState.Success && currentDownloadItem == item) {
                            kotlinx.coroutines.delay(500)
                            isDownloaded = true
                        }
                    }

                    MaterialRowActions(
                        isPreviewing = isPreviewing,
                        previewProgress = previewProgress,
                        isDownloading = isDownloading,
                        isDownloadSuccess = isDownloadSuccess,
                        downloadProgress = downloadProgress,
                        isDownloaded = isDownloaded,
                        onDownloadClick = {
                            if (!isDownloaded) {
                                viewModel.downloadMusicWithProgress(context, item) {}
                            }
                        },
                        onDownloadCancel = { viewModel.cancelMusicDownload(item) },
                        onPreviewClick = { item.url?.let { viewModel.playPreview(it) } },
                    )
                }
            } else {
                null
            },
            // 视图模式（列表 / 宫格）：宫格复用收藏页那套 GridRowReflow + LibraryGridCard
            viewMode = effectiveViewMode,
            gridColumns = categoryGridColumns,
            gridReflow = categoryGridReflow,
        )
    }

    // 「添加到」歌单选择弹窗（2026-12-15）：点「添加到」时记下当前选中的歌，弹窗关闭后清空。
    if (addToPlaylistItems.isNotEmpty()) {
        // 根级浮层：压住编辑底栏 / mini 播放器（与 MineScreen 新建歌单弹窗同口径）
        com.sennagiapp.mgaide.ui.components.RootOverlay {
            AddToPlaylistSheet(
                songs = addToPlaylistItems,
                onDismissRequest = { addToPlaylistItems = emptyList() },
                onAdded = {
                    // 加完退出编辑态（与「收藏」动作一致）
                    selectedKeys = emptySet()
                    editMode = false
                },
            )
        }
    }

    // 「发送」的下载进度弹窗：下载期间显示，结束自动收起
    BatchShareProgressDialog(
        viewModel = viewModel,
        show = batchShareRunning,
        onCancel = { viewModel.cancelBatchShare() },
    )
}

/**
 * 分类页各分类独立的「宫格」开关 prefs key。
 *
 * 四个分类数据形态不同（歌曲 / 活动 / 切片 / 语音素材），共用一份会让切宫格串味。
 * 键名沿用收藏页 `favorites_grid_view` 的命名风格。
 */
private fun viewModePrefKey(category: AudioCategory): String =
    when (category) {
        AudioCategory.Library -> "category_grid_view_library"
        AudioCategory.Live -> "category_grid_view_live"
        AudioCategory.Slice -> "category_grid_view_slice"
        AudioCategory.Material -> "category_grid_view_material"
        AudioCategory.FmS1 -> "category_grid_view_fm_s1"
        AudioCategory.FmS2 -> "category_grid_view_fm_s2"
        AudioCategory.FmS3 -> "category_grid_view_fm_s3"
        AudioCategory.FmFavorites -> "category_grid_view_fm_favorites"
    }

/**
 * 分类页的排序 —— 与 [rememberAudioPageData] 里那段 `when (sortMode)` 逐行一致，
 * 保证同一个分栏在推荐页列表和分类页列表里的顺序相同。
 */
private fun sortCategorySongs(
    list: List<MusicItem>,
    sortMode: MusicLibrarySortMode,
): List<MusicItem> = when (sortMode) {
    MusicLibrarySortMode.AddedTimeDesc -> list.sortedByDescending { it.index ?: 0 }
    MusicLibrarySortMode.AddedTimeAsc -> list.sortedBy { it.index ?: 0 }
    MusicLibrarySortMode.DateDesc -> list.sortedByDescending { musicDateSortKey(it.date) }
    MusicLibrarySortMode.DateAsc -> list.sortedBy { musicDateSortKey(it.date) }
    MusicLibrarySortMode.TitleAsc ->
        list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() })
    MusicLibrarySortMode.TitleDesc ->
        list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() }).asReversed()
}
