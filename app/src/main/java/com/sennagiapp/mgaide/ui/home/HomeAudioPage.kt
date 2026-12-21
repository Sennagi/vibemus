package com.sennagiapp.mgaide.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.IntOffset
import top.yukonga.miuix.kmp.glass.GlassPopupAnchor
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import androidx.compose.ui.graphics.RectangleShape
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import kotlin.math.roundToInt
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.sennagiapp.mgaide.data.model.AlbumData
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.RootOverlay
import com.sennagiapp.mgaide.ui.components.rememberGlassBandBrush
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
// 大屏折叠态标题淡出用的两个 CompositionLocal（本页同包，可直接引用）。
import com.sennagiapp.mgaide.ui.home.LocalRailState
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 各栏目统一的**卡片**内缩 16dp（Melox `HomeRecommendationHorizontalContentPadding`）。
 *
 * 页面 LazyColumn 的左右 contentPadding 故意留 0 —— 各栏目自己带这条内缩，
 * 页面再内缩一次就是双层，8.6.390 的「边距好大」就是这么来的。
 */
internal val AudioContentInset = 16.dp

/** 小标题内缩（Melox `HomeSectionTitle`：start 28 / top 2 / end 16 / bottom 10）。 */
internal val AudioSectionTitleStartPadding = 28.dp
internal val AudioSectionTitleTopPadding = 2.dp
internal val AudioSectionTitleEndPadding = 16.dp
internal val AudioSectionTitleBottomPadding = 10.dp

/** 板块之间的竖向留白（Melox `HomeRecommendationSectionBottomSpacing`）。 */
internal val AudioSectionBottomSpacing = 14.dp

/**
 * 展开态顶栏占的高度估算（内容顶部让位用）。
 *
 * miuix 的可折叠顶栏把大标题画在**自己那一层**里（`TopAppBarLayout`：
 * 大标题 Box 的 top padding = `CollapsedHeight` 52dp，底下再垫 4dp 的
 * `LargeTitleBottomPadding`），所以展开时整条顶栏 = 52 + 大标题行高 + 4。
 * 大标题字号由 miuix 自己定（title1 档，行高约 40dp）。
 *
 * 2026-11-25 用户「问候语下面帮我新增一行副文本小字」后用 `subtitle` 加了一行日期，
 * 展开态从「52 + 40 + 4」变成「52 + 40 + 副标题行(约 22) + 4」——原来按 96dp 让位，
 * 内容会被顶栏压住一截；平板上更明显（用户反馈「问候语在平板上没显示成功，空了一块出来」）。
 * 这里补到 120dp。
 *
 * 2026-11-26 用户「音频页上滑时，日期不用跟着上折叠小标题」，随后补充
 * 「未折叠的情况下还是要把日期那一块归属折叠标题区域，只是上滑折叠上去我不要显示而已」：
 * 日期仍然挂在顶栏的 `subtitle` 上（那一块归顶栏/折叠标题区域，不属于列表内容），
 * 顶栏展开态维持 120dp；只是在折叠进度过线后把 subtitle 换成零宽空格 ——
 * 行高不变（布局零跳动），字面上什么都不显示，也就不会跟着大标题钻进折叠小标题。
 */
private val AudioExpandedTopBarHeight = 120.dp

/**
 * 宽屏侧栏（GlassNavigationRail）展开时的面板宽度。
 *
 * 取 miuix 的默认值 `GlassNavigationRailDefaults.ExpandedWidth`（也是主壳实际使用的宽度）：
 * 顶栏要往左外扩这么多，band 才能覆盖到侧栏那块区域下面。
 * 若哪天主壳给 rail 传了别的 expandedWidth，这里要跟着改。
 */
private val HomeRailExpandedWidth = 250.dp

/** 顶栏右上角搜索按钮的直径（与 miuix 玻璃按钮的常规尺寸一致）。 */
private val SearchButtonSize = 40.dp

/**
 * 音频页：折叠标题 + 单条推荐流。
 *
 * 2026-11-25 用户本轮的改法（原话，逐条）：
 *  1.「把顶栏再次改成有折叠标题的，把tab及其tab会显示的列表删掉，刚刚做的丢进二级页够用了，
 *     首页不需要了」—— 顶栏回到「大标题 + 折叠成小标题」，六个分栏 tab 与它们各自的列表
 *     整体删掉；曲库那几档列表全部搬进 [HomeCategoryScreen]（点分类行右侧箭头进）。
 *  2.「音频页首页右上角的直播按钮也可以去掉了」—— actions 里不再挂任何按钮。
 *  3.「近期上新重新加上小标题」—— 见 `audioHomeContent`。
 *  4.「近期上新上面加一些新内容，新内容参考VibeMus，加上那个歌词显示和问候语。不过那个问候语
 *     把歌友改成毛怪。然后这个问候语其实我是要你写在折叠标题上的，不过我又需要你折叠上去之后，
 *     显示的是“音频”而不是问候语」——
 *     大标题（展开）= 问候语，小标题（折叠）=「音频」。miuix 的 `GlassTopAppBar` 正好有
 *     `largeTitle` 参数（默认等于 `title`），一个给展开态、一个给折叠态。
 *  5.「音频页最下面加一个编辑按钮，点击之后出现一个连底弹窗可以排序音频页内容的顺序」——
 *     见 [AudioSectionEditButton] / [AudioSectionOrderSheet]。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun HomeAudioPage(
    viewModel: MusicViewModel,
    onMusicClick: (MusicItem, List<MusicItem>) -> Unit,
    onLongClick: (MusicItem) -> Unit,
    onAlbumClick: (AlbumData, Rect) -> Unit,
    topAppBarColors: top.yukonga.miuix.kmp.blur.BlurColors?,
    railCollapsed: Boolean,
    // 宽屏（横屏/平板）上主壳左侧有 GlassNavigationRail 压在本页上，顶栏要按它外扩。
    // 缺省 false = 手机竖屏没有侧栏，行为与之前一致。
    isWideScreen: Boolean = false,
    // 侧栏是否处于展开态（展开时它会把内容右推，顶栏内容要跟着推）。
    railExpanded: Boolean = false,
    toolsGridState: LazyGridState,
    // 分类行右侧箭头 → 进该分类的完整列表页（2026-11-25）
    onCategoryEnter: (AudioCategory, Rect) -> Unit,
    // 2026-11-25 用户「搜索放在音频页和工具页右上角就行了」：
    // 非 null 时在顶栏右上角画一颗玻璃搜索按钮，点击进入新搜索页。
    onSearchClick: (() -> Unit)? = null,
    /**
     * 歌词块的全部状态（2026-12-02 用户「从歌曲页切换到我的页，再从我的页切回音频页，
     * 歌词块会被刷新，请修复」）。
     *
     * 必须由**宿主（HomeScreen）在 Pager 之外**持有并传进来，不能在本页 `remember`：
     * 本页是 `HorizontalPager` 的第 0 页，`beyondViewportPageCount` 只预取相邻两页，
     * 切到「我的」（page 3）后本页超出预取窗口 → 组合被销毁、`remember` 全部归零 →
     * 切回来是全新一次组合，重新抽歌 + 重读歌词，视觉上就是「歌词块被刷新了」。
     * 状态放到 Pager 之外，页面反复销毁重建都只是重画。
     */
    lyricPreview: LyricPreviewState,
    /** 用户下拉刷新时通知宿主把换歌令牌 +1（音频页自己不再持有那个令牌）。 */
    onLyricRefresh: () -> Unit,
) {
    val prefs = remember(viewModel) { viewModel.audioPagePrefs() }

    // ── 板块顺序（用户可在底部「编辑」里拖） ───────────────────────────────
    var sectionOrder by remember {
        mutableStateOf(AudioSection.fromPrefs(prefs.getString("audio_section_order", null)))
    }
    // 「自定义」弹窗里勾掉的板块（2026-11-29 用户要求列表改成小米官方那套卡片 + 勾选样式，
    // 那颗勾接的是「在首页显示/隐藏这块板」，不是装饰）。
    var hiddenSections by remember {
        mutableStateOf(AudioSection.hiddenFromPrefs(prefs.getString("audio_section_hidden", null)))
    }
    // 真正铺到首页上的板块：顺序 × 可见性。骨架的块数、内容列表都用这一份，
    // 否则隐藏之后骨架会留一块空位。
    val visibleSections = remember(sectionOrder, hiddenSections) {
        sectionOrder.filter { it !in hiddenSections }
    }
    // 2026-11-30 用户「优化大屏时的音乐库和专辑速听显示，他们改成并列显示」：
    // ⚠️ 必须在这里（组合期）读 LocalConfiguration —— audioHomeContent 的
    // body 是 LazyListScope builder，不是可组合作用域，里面读 CompositionLocal 会编译不过
    // （与文件头那条「builder 里不能 remember/collectAsState」是同一个限制）。
    val isLargeScreen = LocalConfiguration.current.smallestScreenWidthDp >= 600
    var showSectionSheet by remember { mutableStateOf(false) }
    // 「YH的深夜FM」开关（2026-12-21 FM 板块随它显隐）：与 HomeScreen 的 FM 搜索 tab 同一个状态源
    val fmEnabled = com.sennagiapp.mgaide.ui.settings.rememberYhFmEnabledState().value

    // 折叠标题上的问候语（展开态）。折叠态显示「音频」。
    val greeting = remember { audioGreeting() }
    // 2026-11-29 用户「上滑后不显示副标题的文本……现在只是二次隐藏而已；问候语变成『音频』
    // 是直接变的，那你把副标题设置为空格无内容就不会多显示那一下」，随后补充「非折叠态时我要日期」。
    //
    // 机制（miuix-ui TopAppBar.kt 的 TopAppBarLayout）：**同一个 subtitle 字符串用在两处** ——
    // 展开态是大标题下面那行，折叠态是「音频」下面那行（源码里的 smallSubtitle）。
    // 所以只要 subtitle 有字，折起来后「音频」下面必然再冒出一次日期，那就是「二次」。
    //
    // 两件事同时成立才能不露馅：
    //   ① 折叠时必须抹掉文本 —— 但要用零宽空格而不是空串：空串会让 smallSubtitle 不存在，
    //      contentTop 少算一行、顶栏高度和列表顶距当场跳 18dp；
    //   ② 抹掉的时机必须**早到小标题还没露头**。原来 0.75 太晚：那时大标题已经裁掉大半，
    //      小标题组已经可见，于是先看到日期跑到「音频」底下、再被抹掉。
    // 现在 0.15 —— 大标题还盖着那一块，日期就在这一步消失，之后只剩「裁掉大标题 → 音频」一次切换。
    // 2026-11-30 用户「音频页的日期显示改成『今天是 xxxx年xx月xx日』，也给我加一个"今天是"」。
    val greetingSubtitle = remember {
        val cal = java.util.Calendar.getInstance()
        val y = cal.get(java.util.Calendar.YEAR)
        val mo = cal.get(java.util.Calendar.MONTH) + 1
        val d = cal.get(java.util.Calendar.DAY_OF_MONTH)
        tr(
            "今天是 ${y}年${mo}月${d}日",
            ja = "今日は ${y}年${mo}月${d}日",
            en = "Today is ${y}-${mo}-${d}",
            hk = "今日係 ${y}年${mo}月${d}日"
        )
    }


    // 全库一次订阅，歌词预览与「随机推荐换一批」共用
    val qukuForReshuffle by viewModel.qukuList.collectAsState()
    val pageData = rememberAudioPageData(
        viewModel = viewModel,
        onReshuffleRandom = { viewModel.reshuffleRandomRecommendation(qukuForReshuffle) },
    )

    val listState = rememberLazyListState()

    // ── 下拉刷新（miuix 标准组件 + 原有检查逻辑）─────────────────────────────
    val audioPageRefresh by viewModel.audioPageRefresh.collectAsState()
    // 歌词块状态由宿主传入（见参数 lyricPreview 的注释）：本页被 Pager 销毁重建时它依然存活。
    // 骨架的扫光相位同样提到页面级：几十个占位块共用一个动画，
    // 且动画在绘制阶段推进，不触发占位块重组（见 shimmerEffect）。
    val skeletonShimmer = rememberShimmerState()
    // 整页「骨架 → 内容」的浮现时间轴（页面级一条，2026-11-28 参考提示词那套过渡）。
    // 必须在这里 remember：它要跨 item 存活，才可能在整页范围内连续错开。
    // 块数按用户排好的板块顺序累加（顺序被调过也不会算错时间轴长度）。
    val revealState = rememberRevealState(
        loading = pageData.isLoading,
        blocks = visibleSections.sumOf { it.revealBlockCount() },
    )
    val audioPagePullState = rememberPullToRefreshState()
    val audioPageRefreshTexts = remember(audioPageRefresh) {
        val progressText = "(${audioPageRefresh.progress}/${audioPageRefresh.total})"
        listOf(
            tr("下拉检查内容更新", ja = "引いて更新を確認", en = "Pull to check for updates", hk = "下拉檢查內容更新"),
            // 2026-11-25 用户「我们的文案也改成松手刷新」：
            // 与 Melox 歌曲页同一口径（下拉刷新 / 松手刷新 / 检查中 / 已最新）。
            tr("松手刷新", ja = "離して更新", en = "Release to refresh", hk = "鬆手刷新"),
            // 2026-11-29 用户「下拉刷新音频页时，不用显示『检查内容更新中（0/5）』，直接显示 加载中」：
            // 检查进度对用户没有意义（它不反映任何他能操作的东西），统一收成一句「加载中」。
            when {
                audioPageRefresh.hasChanges -> tr("加载中", ja = "読み込み中", en = "Loading", hk = "載入緊")
                audioPageRefresh.finished -> tr("内容已最新", ja = "最新の状態です", en = "Up to date", hk = "內容已最新")
                else -> tr("加载中", ja = "読み込み中", en = "Loading", hk = "載入緊")
            },
            if (audioPageRefresh.hasChanges) {
                tr("更新了 ${audioPageRefresh.changedCount} 首歌曲信息", ja = "${audioPageRefresh.changedCount} 曲の情報を更新しました", en = "Updated ${audioPageRefresh.changedCount} songs", hk = "更新咗 ${audioPageRefresh.changedCount} 首歌嘅資料")
            } else {
                tr("内容已最新", ja = "最新の状態です", en = "Up to date", hk = "內容已最新")
            },
        )
    }

    // ── 顶栏模糊采样背板 ───────────────────────────────────────────────────
    // 与工具页 / 子页面同一结构：内容盒挂 layerBackdrop，顶栏作为同级兄弟采样它。
    // 顶栏绝不能放进内容盒里 —— 会自采样（无限递归 → 闪退）。
    val pageColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface)
    val backdrop: LayerBackdrop = rememberLayerBackdrop(backgroundColor = pageColor)
    val advanced = LocalAdvancedMaterialEnabled.current
    // ⚠️ 必须 remember —— 这是「展开时日期闪现」屡修不好的真正病根（2026-12-12 定案）。
    //
    // 原来是裸的 `val scrollBehavior = MiuixScrollBehavior()`：每次重组都 new 一个实例。
    // 而下面 hideGreetingSubtitle 用 `remember(scrollBehavior)` 做 key、LaunchedEffect 也以它
    // 为 key —— key 一换，门闩当场归零（false）、收集协程也重启。
    //
    // 音频页在滚动过程中**每帧都在重组**（contentTopPadding 依赖 collapseOffsetDp），于是：
    //   · 往展开方向拖时，fraction 从 1 一路降，每帧 scrollBehavior 都是新的 →
    //     每帧 hideGreetingSubtitle 被重置成 false → 那一帧就把日期渲染出来 → 立刻又被
    //     新的 collect 设回 true。视觉上就是「往下拉准备转非折叠态时闪现一下日期」。
    //   · 常驻折叠态 / 往上折叠时 fraction 大，重置后第一帧就被设回 true，
    //     且大标题还盖着那块区域，所以看不出来 —— 与用户描述的三种场景完全对得上。
    //
    // 写法：MiuixScrollBehavior() 自身是 @Composable，不能塞进 remember 的 lambda 里，
    // 所以先取一次再 remember —— 这一次取到的实例会被永久沿用，后续重组不再新建。
    val scrollBehaviorProbe = MiuixScrollBehavior()
    val scrollBehavior = remember { scrollBehaviorProbe }

    // 折叠进度过线（早于小标题露头）就把 subtitle 换成零宽空格，见上面 greetingSubtitle 那段。
    //
    // 2026-11-29 用户「上滑不会闪了，但下滑准备变成大标题时还是会看到一帧日期」：
    // 单向阈值不够 —— 展开时 fraction 从 1 掉回 0.15 就把日期放回来，可这时小标题还没退场。
    // 改成**带回差的门闩**：一旦藏了，要一路展开到 fraction 归零（大标题完全回到原位）才恢复。
    //
    // 恢复阈值取 **0.001f 而不是原来的 0.01f**：miuix 的 TopAppBarLayout 里小标题组
    // （smallTitle + smallSubtitle）的可见度是 `(collapsedFraction × 3f).coerceIn(0f, 1f)`，
    // 也就是 fraction 到 1/3 就完全显形、要到归零才彻底退场。原阈值 0.01f 留的余量
    // 意味着 fraction ∈ (0, 0.01] 这段小标题组仍可能有残影，日期就落进那一行里。
    // 收紧到 0.001f（小标题组 alpha ≤ 0.003，肉眼不可见）既堵住了这个缝，
    // 又不像「精确 0」那样可能被浮点误差 / 回弹残留卡住而永不恢复。
    var hideGreetingSubtitle by remember(scrollBehavior) { mutableStateOf(false) }
    LaunchedEffect(scrollBehavior) {
        snapshotFlow { scrollBehavior.state.collapsedFraction }
            .collect { fraction ->
                hideGreetingSubtitle = when {
                    // 折叠方向：早于小标题露头就抹掉（大标题还盖着那一块，看不出文字变化）
                    fraction > 0.15f -> true
                    // 展开方向：必须一路退到几乎归零，小标题组彻底退场才把日期放回来
                    fraction <= 0.001f -> false
                    // 中间态（0.001 < fraction ≤ 0.15）：保持现状，回差区，不许翻面
                    else -> hideGreetingSubtitle
                }
            }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // 侧栏避让量（主壳下发的连续值，直接就是 `railState.progress × 262dp`）。
    // 组合期读一次即可：它每帧都变，但**只有这一个读取点**，
    // 失效范围就是本页这层，不会因为放在 lambda 里而被反复失效。
    val railContentInset = LocalRailContentInset.current

    // ── 大屏：侧栏折叠到顶栏后，折叠态小标题要淡出 ─────────────────────────────
    // 2026-12-12 用户「大屏时的左侧栏折叠到顶栏时，音频页的折叠后小标题要隐藏掉，
    // 如果不是折叠态的标题才不用隐藏」。
    //
    // 口径与工具页（HomeScreen:3532-3541）、子页模板（MgSecondaryPage:355-371）、
    // 听歌历史（ListeningHistoryScreen:440）、我的页（MineScreen:4757）完全一致，
    // 不另开一套判据：
    //  · 判据用 `LocalRailState.progress`（玻璃栏自己 morph 出来的连续值），
    //    侧栏折叠成药丸 → progress 0 → 折叠态标题 alpha 归零；点回侧栏 → 淡入；
    //  · 只在 rail 形态（大屏且左栏在位）生效，手机形态走 else 恒 1f，行为不变。
    // 注意别用 railContentInset 当判据：8.6.635 起竖屏悬浮化，它竖屏恒 0，
    // 而大屏竖屏也要跟着侧栏折叠 —— progress 才是唯一正确的连续值。
    val railStateForTitle = LocalRailState.current
    // 2026-12-13 用户「手机横屏时会受到平板的逻辑影响不显示折叠标题和非折叠标题」：
    // 原判据 `isWideScreen && railState != null` —— 手机横屏宽 812dp 命中 isWideScreen，
    // 但它没有左栏，progress 恒 0 → 标题 alpha 恒 0，两种标题全没了。
    // 与 HomeScreen / NavGraph.railMounted 同口径：短边 ≥ 600dp 才是左栏在位的大屏形态。
    val isRailWideUi = isWideScreen && railStateForTitle != null &&
        com.sennagiapp.mgaide.ui.home.rememberIsWideUi()
    val topBarTitleAlpha: () -> Float = if (isRailWideUi) {
        { (railStateForTitle?.progress ?: 1f).coerceIn(0f, 1f) }
    } else {
        { 1f }
    }

    // 副标题（日期）在「侧栏展开度」这条时间线上的额外隐藏条件。
    //
    // 2026-12-12 用户附截图「折叠态恢复成非折叠态时还是能看到日期那行副文本」：
    // 上一版只把日期绑在**列表折叠进度**（collapsedFraction）上，忽略了另一条时间线 ——
    // 大屏侧栏从折叠态恢复成展开态时，`railState.progress` 从 0 涨到 1，
    // 折叠态小标题组（「音频」+ smallSubtitle 那一行日期）跟着 alpha 一起淡入。
    // 此时列表还在顶部、fraction = 0，日期被判为「该显示」，于是那行日期在
    // 「音频」底下淡入出来 —— 正是截图红圈里的样子。
    //
    // 修法：日期在 rail 形态下必须等侧栏**完全展开**（progress 回到 1）才允许出现。
    // 用 0.999 而不是 1f 是留浮点余量（morph 动画收尾常常停在 0.9999…）。
    // 非 rail 形态恒 false，手机行为完全不变。
    val hideSubtitleByRail = isRailWideUi && (railStateForTitle?.progress ?: 1f) < 0.999f

    // 顶栏外扩用的锚点（见下方 GlassTopAppBar 那段注释：零尺寸、只为让胶囊按钮拿到背板）
    val railAnchor = remember { GlassPopupAnchor() }
    val isWideScreenActive = isWideScreen
    val railExpandedActive = railExpanded

    // 列表顶部让位 = 状态栏 + 折叠标题展开后的高度 + 一点呼吸 + **顶栏当前折叠了多少**
    //
    // 2026-11-29 用户「微微上滑时标题被折叠后，下方内容应该吸附上去，miuix 应该是有这特性的，
    // 我们的音频页没做」：原来这里是常量，标题缩了、内容还钉在原位，中间留一条越来越宽的空档。
    // miuix 官方示例走 Scaffold(topBar = …) 直接吃 innerPadding；本页没有 Scaffold，
    // 所以自己把 scrollBehavior 的折叠位移补进来 —— `heightOffset` 是负值（0 → -展开高度），
    // 加进来正好让顶距随折叠一起减小，内容就贴着折叠后的标题条走。
    val collapseOffsetDp = with(LocalDensity.current) { scrollBehavior.state.heightOffset.toDp() }
    val contentTopPadding = statusBarTop + AudioExpandedTopBarHeight + 8.dp + collapseOffsetDp

    // 顶栏「向左出血」的量：宽屏时等于侧栏展开宽（把渐进模糊铺到侧栏下层），窄屏为 0。
    //
    // 2026-11-25 用户「我让你拓展到左侧侧边栏区域，不是换啊」——
    // 这里只动**布局宽度**，不动渲染方式：miuix 自带的 band / 渐进模糊随顶栏图层一起变宽，
    // 于是自然铺到侧栏那一整块下面；offset 与 padding 把位置与内容都还原回原位。
    val density = LocalDensity.current
    val barLeftBleedPx = with(density) {
        if (isWideScreenActive) HomeRailExpandedWidth.toPx() else 0f
    }
    val barLeftBleedDp = if (isWideScreenActive) HomeRailExpandedWidth else 0.dp

    // 2026-11-25 用户「你不要直接把内容往左挪，现在的问题是左侧栏区域根本就过不去」：
    //
    // 8.6.414 我把整个根 Box 往左挪了一个侧栏宽 —— 确实"过不去"的问题没解决，
    // 反而把页面内容一起左移了。那是错的：**内容不该动一分一毫**。
    //
    // 真正要解决的只是「顶栏那一层画不过去」。所以根 Box 恢复成朴素的 fillMaxSize（内容原位），
    // 顶栏单独作为一个**超出父级边界**的子项来绘制 —— 见下方 GlassTopAppBar 的 modifier：
    // 用 layout 写回比父级更宽的区域并负向摆放，让它在绘制阶段真正伸到侧栏那块下面。
    Box(modifier = Modifier.fillMaxSize()) {
        // ⚠️ 采样盒保持朴素 fillMaxSize（内容原位，不参与任何加宽）。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop)
        ) {
            // 下拉刷新（2026-11-25 用户「做一下音频页的下拉刷新，逻辑和之前原有的一致就行，
            // 但是动画只需要用miuix的标准动画就行」）：
            // 逻辑原样沿用 6feeefd0 那一版 —— viewModel.refreshAudioPage() 逐个检查各云端
            // JSON 新旧，没变化 →「内容已最新」，有变化 →「加载新内容中 (xx/xx)」，
            // 结束 →「更新了 xx 首歌曲信息」；动画直接交给 miuix 的 PullToRefresh 标准实现，
            // 不自绘、不加 zIndex 覆盖（Indicator 由组件自己画在内容之上）。
            PullToRefresh(
                isRefreshing = audioPageRefresh.running,
                onRefresh = {
                    // 用户主动下拉 = 允许歌词块换一首（唯一除重启之外的换歌时机）
                    onLyricRefresh()
                    viewModel.refreshAudioPage()
                },
                // 2026-11-26 用户「你那个音频页的刷新没有做左侧来在的时候避让后再居中，
                // 就和前面说的mini播放器一样的问题，中轴线选得不对」：
                //
                // PullToRefresh 的刷新头是组件自己画的，横向居中基准是**本节点的宽度**。
                // 之前本节点是整屏，所以指示器钉在整屏中轴 —— 而页面内容（和折叠标题）
                // 的中轴是「内容区」（侧栏右边那块）的中轴，两者差 railInset / 2。
                // 和 mini 播放器同一个修法：先把侧栏宽度从测量里让开，居中的基准就变成内容区。
                //
                // 配套：列表自己的 contentPadding.start 同时归 0 —— 让位已经从容器做掉了，
                // 否则会缩进两次，内容会被推到侧栏右边 262dp 之外。
                // 2026-12-01 用户「左侧栏展开和收起时，右侧内容宽度会发生变化，MGAide 和 Mishka
                // 分别是怎么处理的，他们的看起来很流畅」，方案 B：改**测量期位移**（railLayoutInset），
                // 不再用 padding。
                //
                // padding 每一步都在改子节点的可用宽度 → LazyColumn 逐层重排（行宽、折行、
                // 图片尺寸全重算），再叠上 HomeScreen 那层 `animateDpAsState(tween(320))`
                // 与 `railState.progress` 两条时间线，就成了 Mishka 没有的那种「拖不干净」。
                // railLayoutInset 只测量一次、纯 placeRelative 平移，内容随侧栏同一时钟刚性滑动。
                modifier = Modifier
                    .fillMaxSize()
                    .railLayoutInset { railContentInset },
                pullToRefreshState = audioPagePullState,
                // 与列表自身一致：底部 120dp 让出底栏 + 导航栏，否则指示器落点会偏
                //
                // 2026-11-25 用户「音频页的刷新动画有误，应做在折叠标题下面才对，
                // 参考Melox在歌曲页的做法」——
                // 反编译 miuix 的 PullToRefreshKt 确认：刷新头部是
                // `RefreshHeader(modifier = Modifier.offset(y = contentPadding.calculateTopPadding()))`，
                // 也就是说**指示器的落点只由 contentPadding.top 决定**。
                // 我们之前只给了 bottom，top = 0 → 指示器被钉在整页最顶端、压在折叠标题上。
                // 这里补 top = 列表内容真正的起点（状态栏 + 折叠标题块 + 呼吸），
                // 指示器就从标题块下方落下 —— 与 Melox 歌曲页里 Scaffold 的
                // innerPadding.top（顶栏高度）同一个语义。
                contentPadding = PaddingValues(
                    top = contentTopPadding,
                    bottom = 120.dp + navBarPadding,
                ),
                // 2026-11-25 用户「音频页的刷新动画有误，应做在折叠标题下面才对，
                // 参考Melox在歌曲页的做法」：
                //
                // 关键就是这一行。`PullToRefresh` 的这个参数（底栏/顶栏滚动行为）决定
                // 刷新头部按哪条顶栏的**折叠高度**下沉 —— 不传时它把自己当成整页最顶端，
                // 指示器会顶到状态栏里、被折叠标题压住；传了之后按
                // scrollBehavior.state.heightOffset 落在**折叠态标题条的下面**。
                // Melox MusicListScreen 的 PullToRefresh 就是这么传的（同一个 miuix 组件）。
                topAppBarScrollBehavior = scrollBehavior,
                refreshTexts = audioPageRefreshTexts,
            ) {
                // 整页浮现时间轴下发：列表里的每个块据此错开（见 SkeletonReveal）。
                CompositionLocalProvider(LocalRevealState provides revealState) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        // 回弹只用 Miuix 一套（与工具页一致），避免三层 overscroll 叠加
                        .overScrollVertical()
                        .scrollEndHaptic()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    contentPadding = PaddingValues(
                        // 2026-11-25 整体架构：内容让开侧栏（主壳连续值）。
                        // 页面背景与采样背板仍是整屏，所以侧栏底部透出的是本页内容 ——
                        // 顶栏渐进模糊铺到那儿也采得到东西（不再是空白切割）。
                        //
                        // 2026-11-26：这个让位已经上移到 PullToRefresh 容器上了
                        // （用户「刷新…中轴线选得不对」），这里归 0，避免缩进两次。
                        start = 0.dp,
                        end = 0.dp,
                        top = contentTopPadding,
                        bottom = 120.dp + navBarPadding,
                    ),
                    overscrollEffect = null,
                ) {
                    audioHomeContent(
                        data = pageData,
                        sectionOrder = visibleSections,
                        // 大屏把「音乐库」与「专辑速听」并排显示（见 isLargeScreen 的注释）
                        mergeLibraryWithAlbums = isLargeScreen,
                        fmEnabled = fmEnabled,
                        onMusicClick = onMusicClick,
                        onLongClick = onLongClick,
                        onAlbumClick = onAlbumClick,
                        onCategoryEnter = onCategoryEnter,
                        lyricPreview = lyricPreview,
                        shimmer = skeletonShimmer,
                        onLyricPlay = { song, timeMs ->
                            // 「点击之后要直接从那句话开始播放」：换歌后等播放器把这首准备好
                            // 再 seek，否则 seek 会被随后应用的新 queue 覆盖回 0。
                            playMusicAt(viewModel, song, pageData.librarySongs, timeMs)
                        },
                        onEditSections = { showSectionSheet = true },
                        // 2026-11-25 用户「音频页的刷新动画有误，应做在折叠标题下面才对，
                        // 参考Melox在歌曲页的做法」——
                        // 上一版（8.6.40x）把刷新提示塞在歌词块末尾（「歌词块下面」那版口径），
                        // 那是**把状态文字当成动画**：真正的刷新动画由 PullToRefresh 自己画。
                        // 现在动画归位到折叠标题下方（见上面 topAppBarScrollBehavior），
                        // 歌词块这一行就撤掉，避免同一件事在同一屏出现两处。
                        lyricBottomSlot = null,
                    )
                }
                }
            }
        }

        // 顶栏与内容采样层同宽且位于其上方；渐进模糊覆盖侧栏，按钮可以接收触摸。
        GlassTopAppBar(
            // 折叠态标题（用户口径「折叠上去之后，显示的是“音频”而不是问候语」）
            // 2026-12-11：日语与底栏标签统一为「音楽」，避免底栏叫音楽、点进去标题还是オーディオ。
            title = tr("音频", ja = "音楽", en = "Audio", hk = "音頻"),
            // 内容滚动判定（齐 miuix glass 指南 5.4）：切 tab 回顶这类程序化滚动不经
            // NestedScrollConnection，不传这个的话模糊带追不上。
            isContentScrolled = com.sennagiapp.mgaide.ui.components.rememberIsContentScrolled(
                listState, scrollBehavior,
            ),
            // 展开态大标题 = 问候语；展开态副标题 = 当天日期。
            // 折叠到 0.15 之后换成零宽空格：抹掉「音频」下面那一行，但不改行高（见上方说明）。
            largeTitle = greeting,
            subtitle = if (hideGreetingSubtitle || hideSubtitleByRail) "\u200B" else greetingSubtitle,
            // 2026-12-12 用户「大屏时的左侧栏折叠到顶栏时，音频页的折叠后小标题要隐藏掉，
            // 如果不是折叠态的标题才不用隐藏」：
            // 与工具页 / 子页模板同一口径 —— 大屏（rail 形态）下折叠态标题的 alpha 直读
            // `railState.progress`，侧栏折叠成药丸即淡出，点回侧栏再淡入；
            // 手机形态（无左栏）恒 1f，行为不变。
            // titleAlpha 只作用在**折叠态**那层小标题（largeTitle 展开态不受影响），
            // 所以「不是折叠态的标题才不用隐藏」这句要求自动满足。
            titleAlpha = topBarTitleAlpha,
            expandable = true,
            // 关闭高级材质时置空，让顶栏回落到实色带（否则玻璃层盖住带子，等于没垫底）
            backdrop = backdrop.takeIf { advanced },
            scrollBehavior = scrollBehavior,
            // 恢复组件自带的渐进模糊（8.6.413：不再用自绘带子替换它）
            progressiveBlur = advanced,
            bandBrush = rememberGlassBandBrush(),
            // band 用 miuix 默认的对称外扩（叠圆角用），"铺到侧栏下面"由整屏宽的布局本身解决
            bandOverhang = GlassTopAppBarDefaults.BandOverhang,
            // 与工具页 / 子页面一致：关掉横向挖孔避让，横屏时顶栏内容不被推出屏
            defaultWindowInsetsPadding = false,
            modifier = Modifier
                // 2026-11-25 整体架构（用户「换成整体架构，不要左右分的」）：
                //
                // 顶栏画布**就是整屏宽**（外层已不再收窄 NavDisplay，本页也铺满整屏），
                // 所以它自带的 band / 渐进模糊天然横跨到侧栏下面，不需要任何加宽补偿。
                // 标题避让由 contentModifier 的左内边距负责 —— 与 Mishka 的
                // `LocalTopBarStartInset` 完全同一口径：只挪内容，不裁画布。
                .zIndex(2f),
            // 内容避让：顶栏标题/胶囊让开侧栏（连续值），画布保持整屏。
            // 与内容根同一个 modifier（测量期位移）：顶栏内容与列表内容共用一条
            // 「可用宽度 = 整屏 − inset、落位 = inset」的规则，任何 progress 下都严丝合缝。
            contentModifier = Modifier.railLayoutInset { railContentInset },
            // 2026-11-25 用户「音频页首页右上角的直播按钮也可以去掉了」：
            // tab 行与排序按钮随分栏列表一起删掉，右上角不再有按钮。
            //
            // 但这里仍要挂一枚**零尺寸锚点**：miuix 的 GlassButtonSurface 只有自己的
            // modifier 链上带着 GlassPopupAnchorElement 时，才会把 anchor.surface
            // （它采样到的页面背板）发布出去；否则顶栏里那颗折叠胶囊按钮会退化成实心面。
            // 尺寸 0、挂在 actions 最后，视觉与布局都不受影响。
            // 2026-11-25 用户「搜索放在音频页和工具页右上角就行了。而且要链接到新搜索页」：
            // 右上角挂一颗玻璃搜索按钮，点击打开 GlassSearchOverlay（新搜索页）。
            // 下面那枚零尺寸锚点仍放在最后（见下），保证折叠胶囊材质正常。
            actions = {
                if (onSearchClick != null) {
                    GlassIconButton(
                        onClick = onSearchClick,
                        // 显式传采样源：顶栏场景里 GlassIconButton 不会自动拿到页面背板，
                        // 不传会退化成纯白圆（与底栏那颗同一处理）。
                        backdrop = backdrop,
                        size = SearchButtonSize,
                    ) {
                        Icon(
                            imageVector = MgaideIcons.Search,
                            contentDescription = tr("搜索", ja = "検索", en = "Search", hk = "搜尋"),
                            tint = MiuixTheme.colorScheme.onBackground,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(0.dp)
                        .glassPopupAnchor(anchor = railAnchor, cornerRadius = 0.dp),
                )
            },
        )
    }

    // 板块排序 / 显示弹窗：经 RootOverlay 上浮到根级浮层宿主（画在底栏与 mini 播放器之上），
    // 这是「标签排序弹窗显示层级错误」那类问题的正解。
    RootOverlay {
        AudioSectionOrderSheet(
            show = showSectionSheet,
            order = sectionOrder,
            hidden = hiddenSections,
            // 8.6.642 用户「大屏时的音乐库和专辑速听因为是在同一行，所以自定义弹窗里，
            // 它们也要在同一行；也支持用户单独把其中一个上下拉调整位置，然后它的右侧
            // 就要空出位置，原本在右侧的那个也就要靠左移动」：大屏走 2 列 Grid 排序，
            // 相邻的两块自然同排，拖走一块后 Grid 自动流式补位（留下的靠左、右侧空出）。
            pairLibraryWithAlbums = isLargeScreen,
            onDismiss = { showSectionSheet = false },
            // 8.6.643 用户「调整过程真实布局不调整，点了右上角的打勾才调整」：
            // 弹窗内部走草稿态，这里只在用户点 ✓ 时收到一次最终顺序 + 可见性。
            onCommit = { nextOrder, nextHidden ->
                sectionOrder = nextOrder
                hiddenSections = nextHidden
                prefs.edit()
                    .putString("audio_section_order", AudioSection.toPrefs(nextOrder))
                    .putString("audio_section_hidden", AudioSection.hiddenToPrefs(nextHidden))
                    .apply()
            },
        )
    }

    // 工具页的网格状态 / 顶栏色由上层持有；音频页不用，参数保留只为与工具页签名对齐。
    @Suppress("UNUSED_EXPRESSION")
    toolsGridState
    @Suppress("UNUSED_EXPRESSION")
    topAppBarColors
    @Suppress("UNUSED_EXPRESSION")
    railCollapsed
}

/** 音频页读偏好（曲库视图模式、板块顺序都持久化在 mgaide_prefs 里）。分类页共用同一份。 */
internal fun MusicViewModel.audioPagePrefs(): android.content.SharedPreferences =
    com.sennagiapp.mgaide.MGAideApplication.instance
        .getSharedPreferences(PrefsFiles.Settings, android.content.Context.MODE_PRIVATE)

/**
 * 「从那句歌词开始播放」（2026-11-25 用户「音频页的那个歌词显示点击之后要直接从那句话开始播放」）。
 *
 * 为什么不是 `playMusic(...); seekTo(...)` 连着调：playMusic 内部是异步的 ——
 * 它在 `Dispatchers.Default` 里取媒体项，再回到主线程 `setMediaItems(items, startIndex, 0L)`
 * 或 `player.seekTo(startIndex, 0L)`，两处都显式把位置写成 0。
 * 如果紧跟着 seekTo(lineTime)，大概率被随后那次「归零」覆盖，听起来就是从 0 开始 ——
 * 这正是用户反馈的现象。
 *
 * 这里改成：换歌后先把这首真正切过去（等 isPlaying / currentSong 落地），再 seek。
 * 同一首歌（本来就播着）就直接 seek，不打断。
 */
internal fun playMusicAt(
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
    // 与 playMusic 里那次「归零」抢时序：两帧（约 32ms）后主线程才轮到设位置，
    // 此时 queue 已经切过去；再补一次 150ms 兜底，覆盖网络/解码准备偏慢的情况。
    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(
        { runCatching { viewModel.seekTo(positionMs) } },
        64L,
    )
    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(
        { runCatching { viewModel.seekTo(positionMs) } },
        200L,
    )
}

/**
 * 问候语 —— 照抄 VibeMus `GreetingText()`（`VibeMus/…/MainActivity.kt` L1015-1025），
 * 只按用户口径把「歌友」换成「毛怪」。
 */
private fun audioGreeting(): String {
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    // 「毛怪」是品牌昵称：日英沿用 MG，粤语保留「毛怪」（2026-12-04 用户口径）
    val who = tr("毛怪", ja = "MG", en = "MG", hk = "毛怪")
    return when (hour) {
        in 5..11 -> tr("早上好，$who。", ja = "おはようございます、$who。", en = "Good morning, $who.", hk = "早晨，$who。")
        in 12..13 -> tr("中午好，$who。", ja = "こんにちは、$who。", en = "Good afternoon, $who.", hk = "晏晝好，$who。")
        in 14..17 -> tr("下午好，$who。", ja = "こんにちは、$who。", en = "Good afternoon, $who.", hk = "下晝好，$who。")
        else -> if (hour in 18..22) {
            tr("晚上好，$who。", ja = "こんばんは、$who。", en = "Good evening, $who.", hk = "晚上好，$who。")
        } else {
            tr("凌晨好，$who。", ja = "おやすみなさい、$who。", en = "Good night, $who.", hk = "凌晨好，$who。")
        }
    }
}

/**
 * 分类小标题 —— 规格**逐像素照搬** Melox 首页的 `HomeSectionTitle`
 * （参考项目/Melox-ssh .../screen/home/HomeScreen.kt L650-689）：
 *
 *  · 内边距 `start = 28dp, top = 2dp, end = 16dp, bottom = 10dp`；
 *  · 文字样式 `MiuixTheme.textStyles.title4` + `FontWeight.Medium`；
 *  · 标题文字 `weight(1f)` 撑开，右侧可挂一个动作（随机推荐的「换一批」就挂这儿，
 *    这样它的图标和别的板块标题共用同一条右侧 16dp 边线）。
 *
 * 2026-11-25 用户口径「小标题参考Melox首页的推荐和歌单，其它的格式也对着Melox的来抄就行了」。
 * 注意标题在 28dp、卡片在 16dp，标题比卡片多缩进 12dp —— 这是 Melox 原样的观感，
 * 不是笔误，别一时手顺把它们对齐成同一个值。
 */
@Composable
internal fun AudioSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = AudioSectionTitleStartPadding,
                top = AudioSectionTitleTopPadding,
                end = AudioSectionTitleEndPadding,
                bottom = AudioSectionTitleBottomPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.title4,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onBackground,
        )
        trailing?.invoke()
    }
}
