package com.sennagiapp.mgaide.ui.mine

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.haooz.nexioui.blurbottomsheet.sheetRimHighlight
import com.haooz.nexioui.overscroll.overScrollVertical
import com.haooz.nexioui.text.NexioText
import com.haooz.nexioui.theme.NexioTheme
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.sennagiapp.mgaide.ui.components.SheetGlassIconButton
import com.sennagiapp.mgaide.ui.components.SheetCollapsedBackGate
import com.sennagiapp.mgaide.ui.components.nexioSheetBgColor
import com.sennagiapp.mgaide.ui.components.nexioSheetFullHeight
import com.sennagiapp.mgaide.ui.components.nexioSheetShape
import com.sennagiapp.mgaide.ui.components.sheetActionHorizontalPadding
import com.sennagiapp.mgaide.ui.components.sheetActionVerticalLift
import com.sennagiapp.mgaide.ui.components.sheetContentBottomInset
import com.sennagiapp.mgaide.ui.components.sheetTitleVerticalLift
import com.sennagiapp.mgaide.ui.settings.loadMineGuideStep
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState
import com.sennagiapp.mgaide.viewmodel.MgUserProfile
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons


import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import com.sennagiapp.mgaide.ui.i18n.tr

/** 「小部件添加」连底弹窗：按分组列出现有小部件（分组名居左 + 两列预览），弹窗固定占满高度。 */
@Composable
internal fun MineWidgetAddSheet(
    show: Boolean,
    onDismiss: () -> Unit,
    /** 半漏状态继续下推拉杆 / 系统返回：关弹窗并一起退出编辑态。 */
    onExit: () -> Unit = {},
    /**
     * 取飞行落点的**实时快照**（不是 Rect 值）。必须有这一层间接：
     * 飞行终点在动画开始那一刻才读一次，而前置滚动会改变落点坐标；若直接传 Rect，
     * 弹窗拿到的是组合时的旧值，滚动完成后仍然是旧坐标（等于没滚）。
     */
    addSlotBounds: () -> Rect? = { null },
    /** 飞行动画落位后回调：宿主据此把小组件真正插进「我的」页网格（让位）。 */
    onWidgetAdded: (MineWidgetEntry) -> Unit = {},
    /**
     * 飞行卡**落地那一帧**回调（2026-12-07 用户「小部件下落之前就应该让好位置给新小部件，
     * 而非一起进行」）。
     *
     * 添加拆成两步：点「添加到组件」先调 [onWidgetAdded] 让数据插进去、旧卡整排后移
     *（新卡此时是透明占位，落点这块空着），等飞行卡飞到那一格再调这里让新卡显形。
     */
    onWidgetRevealed: () -> Unit = {},
    /**
     * 提前算好的「我的」页网格卡宽 / 列数（与曲库页同口径，2026-11-12 用户口径）：
     * 弹窗目录、预览卡、飞行层都必须和页面卡片同尺寸，否则飞行落点会缩放错。
     */
    widgetCell: Dp = MineWidgetCell,
    widgetColumns: Int = 3,
    todayListenHours: Int = 0,
    todayHourMinutes: IntArray = IntArray(24),
    favoritesList: List<MusicItem> = emptyList(),
    /** FM 收藏（2026-12-21）：「FM收藏」小部件预览卡的数据源，与音频页 FM 板块同一份 */
    fmFavoritesList: List<MusicItem> = emptyList(),
    qukuList: List<MusicItem> = emptyList(),
    exchangedCards: List<IdentityCard> = emptyList(),
    mgProfile: MgUserProfile? = null,
    cardStyle: Int = 0,
    webCardId: String? = null,
    residence: String = "",
    message: String = "",
    donationTotalText: String = "",
    bindName: String? = null,
    bindRank: Int = 0,
    bindAmount: Double = 0.0,
    /**
     * 动态目录条目（2026-12-15：用户在音频分区新建的歌单）。
     * 隐藏 tab 时宿主传空列表 —— 用户口径「隐藏 tab 时小部件连底弹窗分类里不显示歌单小部件」。
     * 列表变化时会自动同步到打开中的详情/分类页：
     *  - 已删掉的歌单落回首页；
     *  - 详情页同组翻页时用最新条目（新歌单立刻能翻到、删掉的不再出现）。
     */
    extraCatalog: List<MineWidgetEntry> = emptyList(),
    /**
     * 整条不进弹窗的 base id（2026-12-21）：设置「YH的深夜FM」屏蔽时宿主传 `setOf("fm_favorites")`，
     * 首页分类、分类二级页、详情页翻页都看不到它。
     */
    excludeBaseIds: Set<String> = emptySet(),
) {
    /** 本次组合内的完整目录 = 内置清单 + 动态歌单条目，分页/详情都按条目对象走，不再按 index 查。 */
    val catalog: List<MineWidgetEntry> = remember(extraCatalog, excludeBaseIds) {
        (mineWidgetCatalog + extraCatalog).filter { it.id !in excludeBaseIds }
    }

    // 分类二级页（2026-11-13 用户口径「点击全部时不是进入单个小组件详情，而是进入一个
    // 小部件二级页」）：打开的是该分类的整页网格，点其中一张才进单个小组件详情。
    //
    // 2026-11-15 用户口径「从右侧推了一个连底弹窗页进来」：分类页不再在弹窗内容区里换内容。
    // 2026-11-23 用户要求「全部换 NexioUI，小部件推入页/半漏/横屏抽屉一并去掉」：
    // NexioUI 的连底弹窗没有整页推入槽位，分类页改回在弹窗内容区里换内容（下方 categoryGroup 分支）。
    var categoryGroup by remember { mutableStateOf<String?>(null) }
    // 分类页要一直画到滑出屏幕为止（260ms），所以组名多留一份、收起播完再清：
    // categoryGroup 一归 null，正在滑出的那一页就会瞬间变空。
    var displayedCategoryGroup by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(categoryGroup) {
        val target = categoryGroup
        if (target != null) {
            displayedCategoryGroup = target
        } else if (displayedCategoryGroup != null) {
            delay(300)
            displayedCategoryGroup = null
        }
    }

    /** 一级列表点「全部 >」：进该分类的二级页（不是直接进单个小组件详情）。 */
    fun openCategoryPage(group: String) {
        categoryGroup = group
    }

    /** 二级页左上返回：回一级分类列表。 */
    fun backToWidgetHome() {
        categoryGroup = null
    }

    // 小部件详情页（2026-11-11 用户口径：点弹窗里的小部件进入新界面，布局照图）。
    // 2026-11-15 用户口径「点击小部件进入对应小部件详情页时也用这个动画，原本是元素共享式不要了」：
    // 详情页同样是整页从右侧推入的一层，元素共享飞行（卡片飞过去/飞回来）整套删掉。
    // 2026-12-15：详情页改按**条目对象**存（不再存 index）—— 目录里有动态歌单后，
    // 歌单增删会让 `mineWidgetCatalog` 的下标漂移，按 index 查会翻到错误的条目。
    var detailEntry by remember { mutableStateOf<MineWidgetEntry?>(null) }
    /** 详情页是否可见：驱动推入层滑入/滑出。 */
    var headerDetail by remember { mutableStateOf(false) }
    // 详情页标题栏居中显示的文字：当前小部件的所属分类（2026-11-11 用户口径，不再显示 MGAide 品牌行）
    var detailGroup by remember { mutableStateOf("") }
    // 详情页滑出期间内容要一直有效，所以 entry 多留一会儿，滑出动画播完再清
    LaunchedEffect(headerDetail) {
        if (!headerDetail && detailEntry != null) {
            delay(320)
            if (!headerDetail) detailEntry = null
        }
    }
    val slideScope = rememberCoroutineScope()
    /** 详情页当前页卡片的落点（窗口坐标，实时）：「添加到组件」的飞行起点用它。 */
    var flyTarget by remember { mutableStateOf<Rect?>(null) }
    var flyOrigin by remember { mutableStateOf(Offset.Zero) }
    // 飞行层（≈整张弹窗卡片）的高度：露头跟手拖动换算行程用
    var flyLayerHeight by remember { mutableFloatStateOf(0f) }
    // 「添加到组件」：弹窗下压到只剩标题（0 = 正常，1 = 半漏）
    val sheetCollapse = remember { Animatable(0f) }
    /** 是否已进入半漏接管：动画落位后才置 true，展开时立刻置 false 让窗口同步恢复全屏。 */
    var sheetCollapsed by remember { mutableStateOf(false) }
    /**
     * 折叠态判定 —— 按**进度值**取，不用 [sheetCollapsed] 标志位。
     *
     * [sheetCollapsed] 在 `addWidgetToMinePage` 里下沉**一开始**就置 true，而 `onDismissRequest`
     * 也读它：用户「刚添加完小部件，弹窗处于折叠态时触发系统返回请直接关闭这个弹窗，
     * 而不是触发返回那个弹窗的上一级」—— 那会儿 `headerDetail` 还是 true、`categoryGroup`
     * 可能还在，按标志位会先走「退一层详情页」，弹窗没关、只是退了一层。
     * 折叠态 = 屏幕上确实只剩露头（进度过半）或已落位；下沉刚开始那几百毫秒不在此列。
     */
    val sheetFolded = sheetCollapsed || sheetCollapse.value > 0.5f
    // 「添加到组件」的飞行：卡片从详情页飞出去到弹窗上方的空白处（独立于进入/返回那套）
    var addFlyEntry by remember { mutableStateOf<MineWidgetEntry?>(null) }
    val addFlyProgress = remember { Animatable(0f) }
    var addFlyArmed by remember { mutableStateOf(false) }
    // 一次添加流程（下沉 + 卡片飞出 + 落位插入）在跑：期间禁止重入，也禁止半漏的
    // 点击/上拉升回 —— 否则两条 sheetCollapse 动画会互相抢占（2026-11-12 用户反馈：
    // 第一次添加时弹窗「先下降 → 再飞顶 → 再下降」）。
    var addFlyInFlight by remember { mutableStateOf(false) }
    // 打开中的歌单被删掉（或隐藏 tab 后动态条目消失）：顺手落回首页列表。
    // 2026-12-16 用户「一添加歌单小组件到主页就闪退」：歌单点「添加到组件」的同一帧
    // 宿主就把它从 extraCatalog 里剔除（首页只加一次），但此刻飞行刚起跑 —— 必须等
    // 落位（addFlyInFlight 归 false）再收尾，否则 flyTarget 被置空、飞行卡半路消失。
    LaunchedEffect(extraCatalog, show, addFlyInFlight) {
        if (!addFlyInFlight && headerDetail && detailEntry != null &&
            catalog.none { it.id == detailEntry?.id }
        ) {
            headerDetail = false
            flyTarget = null
        }
    }

    /** 点列表/分类页里的卡片：详情页作为新的一层从右侧推入（不再有元素共享飞行）。 */
    fun openWidgetDetail(entry: MineWidgetEntry) {
        detailEntry = entry
        detailGroup = entry.group
        flyTarget = null
        headerDetail = true
    }

    /** 详情页左上返回：整页右滑出，露出下面那一层（分类页或一级列表）。 */
    fun backToWidgetList() {
        headerDetail = false
        flyTarget = null
    }

    /**
     * 半漏状态点返回按钮：整块弹窗升回来并回到「小部件添加」列表首页（返回 = 离开详情页），
     * 不关闭弹窗。sheetCollapsed 保持到升回动画结束（期间继续不压暗、不拦触摸）；窗口则由
     * sinkProgress 在第一帧就恢复全屏，升高动画不会被裁掉。
     */
    fun expandToWidgetHome() {
        headerDetail = false
        flyTarget = null
        slideScope.launch {
            val expandJob = launch { sheetCollapse.animateTo(0f, tween(320, easing = FastOutSlowInEasing)) }
            // 半漏状态点返回 = 回弹窗首页：详情页、分类页两层推入页一起右滑出
            categoryGroup = null
            expandJob.join()
            detailGroup = ""
            sheetCollapsed = false
        }
    }

    /**
     * 半漏状态点击或上拉露头：整块弹窗升回被压下去之前的原位 —— 页面状态原样保留
     * （停留在「添加到组件」详情页），不重置回「小部件添加」列表首页
     * （2026-11-12 用户口径：「上拉弹窗需要的是恢复被压下去的弹窗到原本的位置，
     * 而不是回到首页」）。sheetCollapsed 保持到升回动画结束（期间继续不压暗、不拦触摸）；
     * 窗口则由 sinkProgress 在第一帧就恢复全屏，升高动画不会被裁掉。
     */
    fun expandSheetInPlace() {
        // 添加流程还没收尾（弹窗正在下沉）时不接受升回：否则会把正在跑的下沉动画打断，
        // 弹窗表现为「沉到一半又被弹回去」。
        if (addFlyInFlight) return
        slideScope.launch {
            sheetCollapse.animateTo(0f, tween(320, easing = FastOutSlowInEasing))
            sheetCollapsed = false
        }
    }

    /**
     * 「添加到组件」：卡片从详情页飞出去实装，同时整块连底弹窗向下平移到只剩露头。
     * 下沉一开始就进入半漏语义（压暗渐隐、不再拦触摸）；窗口要等 sinkProgress 接近 1
     * 才缩到露头高度，避免动画中途裁切弹窗。
     */
    fun addWidgetToMinePage(entry: MineWidgetEntry) {
        // 防重入：一次点击只允许跑一遍「下沉 + 飞出 + 插入」。重复调用会让 sheetCollapse
        // 的 animateTo 反复抢占同一条动画（先往 1 走、被打断、再从半路往 1 走），
        // 表现为弹窗先沉下去又弹回来再沉下去。
        if (addFlyInFlight) return
        addFlyInFlight = true
        val src = flyTarget
        if (src != null) {
            addFlyEntry = entry
            addFlyArmed = false
        }
        sheetCollapsed = true
        slideScope.launch {
            // 弹窗下沉与卡片飞出并行（2026-12-05 用户「添加动画要伴随弹窗下降折叠时
            // 同时进行，不再分开」）。
            //
            // 2026-12-11 用户「小部件飞入的动画调整到按压添加到组件时，不需要等位置腾让好
            // 才飞过去」：取消「先让位、再下落」的串行等待。
            // 现在按压那一刻就让位 + 起飞同时发生 —— 飞行卡立刻离手，
            // 旧卡同时整排后移给新卡腾位置，两者在屏幕上并行，不再是
            // 「悬在原地等 300ms 让位播完才开始飞」。
            // 落点坐标仍在起手时读一次（[addSlotBounds] 是函数，读的是实时值），
            // 因此让位引起的坐标变化会被这一次读取带进来。
            val collapseJob = launch { sheetCollapse.animateTo(1f, tween(380, easing = FastOutSlowInEasing)) }
            if (src != null) {
                addFlyEntry = entry
                addFlyArmed = false
                addFlyProgress.snapTo(0f)
                // 飞行卡立刻接管预览卡（同一帧交接，位置尺寸一致看不出切换）
                addFlyArmed = true
                // 让位与起飞同一帧起跑：数据插入 + 旧卡整排后移 + 飞行卡离手
                onWidgetAdded(entry)
                val flyJob = launch { addFlyProgress.animateTo(1f, tween(320, easing = FastOutSlowInEasing)) }
                collapseJob.join()
                flyJob.join()
                // 落进格子的**同一帧**撤掉飞行卡、让真实卡片显形 —— 元素共享式交接
                onWidgetRevealed()
                addFlyEntry = null
                addFlyArmed = false
            } else {
                collapseJob.join()
                // 没有详情卡片落点（直接调用）时才走原来的顺序：先让位，再显形
                onWidgetAdded(entry)
                onWidgetRevealed()
            }
            addFlyInFlight = false
        }
    }

    // 弹窗关掉后下次再开应该回到列表：等弹窗降下去再复位，避免收起过程中内容跳回列表
    LaunchedEffect(show) {
        if (!show) {
            delay(450)
            headerDetail = false
            detailEntry = null
            detailGroup = ""
            categoryGroup = null
            flyTarget = null
            // 添加到组件留下的半漏状态也复位，下次打开是完整弹窗
            sheetCollapse.snapTo(0f)
            sheetCollapsed = false
            addFlyEntry = null
            addFlyArmed = false
            addFlyInFlight = false
        }
    }

    // 弹窗固定占满高度（2026-11-11 用户口径「要一直占满高度，点进小部件二级页也是占满」）：
    // 总高 = 屏高 − 状态栏，顶部正好停在状态栏下沿；列表页与详情页同高，滑动切换时弹窗不再伸缩。
    val statusBarTopDp = with(LocalDensity.current) {
        WindowInsets.statusBars.getTop(LocalDensity.current).toDp()
    }
    val fullSheetHeight =
        (LocalConfiguration.current.screenHeightDp.dp - statusBarTopDp).coerceAtLeast(240.dp)
    // 「添加到组件」后整块弹窗向下平移，屏幕底部只剩这截手柄 + 标题栏露头；
    // 弹窗自身高度始终不变，绝不压缩成另一个小弹窗。
    // 2026-11-25 用户反馈「那个暂时向下收缩可以往上拉一点，现在其实太矮了」：
    // 96dp 里还要被外壳下移的「状态栏 + 5dp」吃掉约 32dp，实际只剩 64dp 露在外面，
    // 手柄几乎捏不住。抬到 132dp（实际露出约 100dp），并且支持跟手往上拉（见 flyOverlay 热区）。
    // 2026-11-25 用户追加「还可以再略微往上一些」：再抬 20dp。
    // 2026-11-25 再追加「露头再往上 10dp」。
    val collapsedSheetHeight = 162.dp

    // 大屏连底 + 内容基准宽：宽 = 页面同款卡宽 × 页面列数（最多 4 列）+ 3×12dp 列间距 + 2×20 边距
    //（与曲库页同一套 160dp/12dp 口径），超屏宽按屏宽；手机传 Unspecified 维持铺满屏宽的原行为。
    val addSheetConfig = LocalConfiguration.current
    /**
     * 是否按「大屏悬浮卡片」排版。
     *
     * 2026-11-25 用户要求「单独优化这个小组件弹窗在大屏上为连底弹窗，不悬浮」：
     * 这个弹窗外壳改成 `bottomFlush = true`（大屏也走贴底实现），所以这里恒为 false ——
     * 卡片尺寸、内容顶距/底距、标题栏高度全部与手机同一套口径，
     * 否则内容按悬浮卡片算、外壳按连底画，底边会顶出屏幕。
     */
    val addSheetOnTablet = false
    // 2026-11-24 用户要求「我需要直接铺满屏，不要半屏」+「没有初始顶距，优化一下」：
    // 2026-11-24「高度统一成课程表那种」：弹窗高度改由共享层的 nexioSheetFullHeight()
    // 统一给出（与 resolvedContentCap 同源），这里不再自行计算。
    val sheetColumns = widgetColumns.coerceIn(2, 4)
    val addSheetTabletWidth = (
        widgetCell * sheetColumns +
            MineWidgetMinGap * (sheetColumns - 1) +
            MineWidgetSidePadding * 2
        ).coerceAtMost(addSheetConfig.screenWidthDp.dp)

    /**
     * 大屏下连底弹窗的**宽度上限**（Unspecified = 铺满屏宽）。
     *
     * 2026-11-25 用户要求「连底弹窗的小部件弹窗在大屏下还是需要左右边距的，
     * 和悬浮的那个左右边距一致就行」：
     * NexioUI 悬浮实现默认 `sheetMaxWidth = 560.dp` 居中，于是左边距 = (窗口宽 − 560) / 2。
     * 这里把同一个 560dp 交给连底实现（`bottomFlush = true` 时它只在宽度上生效，
     * 依旧贴屏幕底、只有上方圆角），左右边距就与悬浮态天然一致。
     * 判定用最小宽度 600dp —— 与共享层 [MgaideBlurBottomSheet] 的平板判定同一口径
     *（手机横屏 screenWidthDp 也会 ≥600，但最小宽度仍是 360–420，不该吃这个上限）。
     */
    val addSheetMaxWidth: Dp = if (addSheetConfig.smallestScreenWidthDp >= 600) {
        MINE_SHEET_MAX_WIDTH
    } else {
        Dp.Unspecified
    }

    // 卡片与「我的」页共用同一份卡宽（160dp）；大屏按弹窗宽度重推一次列数
    //（2026-11-12 用户口径「小部件的大小比例要和我的页的尺寸保持一致」）。
    // 提到弹窗调用之外，因为一级列表和整页推入的分类页要画同一张卡。
    val catalogDensity = LocalDensity.current
    val catalogCell = if (addSheetOnTablet) {
        remember(addSheetTabletWidth, catalogDensity) {
            mineWidgetGridSpec(
                availableWidth = addSheetTabletWidth - MineWidgetSidePadding * 2,
                density = catalogDensity,
            )
        }.cell
    } else {
        widgetCell
    }

    /**
     * 一级分类横向列表 / 分类页共用的卡片：直接把「我的」页那张真实卡片放进来，
     * 不另行绘制一套。2026-11-15 起进入/返回详情页改成整页推入，不再需要卡片坐标。
     */
    @Composable
    fun CatalogCard(
        entry: MineWidgetEntry,
        columnModifier: Modifier,
    ) {
        Column(
            modifier = columnModifier,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .widgetPressSink()
                    .clip(MineWidgetCardShape),
            ) {
                MineWidgetPreview(
                    entry = entry,
                    todayListenHours = todayListenHours,
                    todayHourMinutes = todayHourMinutes,
                    favoritesList = favoritesList,
                    fmFavoritesList = fmFavoritesList,
                    qukuList = qukuList,
                    exchangedCards = exchangedCards,
                    mgProfile = mgProfile,
                    cardStyle = cardStyle,
                    webCardId = webCardId,
                    residence = residence,
                    message = message,
                    donationTotalText = donationTotalText,
                    bindName = bindName,
                    bindRank = bindRank,
                    bindAmount = bindAmount,
                )
                // 预览里那张真卡片自带 clickable（「我的」页里本来就能点），
                // 会把点击吃掉 —— 之前点小部件没反应就是这个原因。
                // 盖一层透明点击层（在子项之上，先拿到点击）收到本层再进详情页。
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            openWidgetDetail(entry)
                        },
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${entry.displayGroup} · ${entry.displayTitle}",
                fontSize = 11.sp,
                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    val sheetContext = LocalContext.current

    /**
     * 弹窗内的覆盖页（「全部」分类页 / 小部件详情页）：一整张与弹窗同尺寸、同材质的卡片，
     * 从右侧滑入压在下一层之上，自带标题栏与返回键，停在标题栏之上、拖拽把手之下。
     */
    @Composable
    fun OverlayCard(
        visible: Boolean,
        title: String,
        onBack: () -> Unit,
        /**
         * 内容区顶距（相对覆盖卡片顶边）。
         *
         * 2026-11-24 用户反馈「唯一美中不足的是『全部』页的顶距没优化」：
         * 标题栏是**覆盖层**（76dp 高、不参与布局），所以内容顶距必须自己给。
         *   · 弹窗首页：58dp 之后先是一行分类标题文字，第一张卡实际落在 86dp；
         *   · 「全部」页：58dp 之后直接就是卡片，卡顶正好压在 76dp 标题栏里，视觉上贴着标题。
         * 所以「全部」页单独用「标题栏高度 + 10dp」（手机 86dp / 平板 84dp），
         * 让它的第一张卡与首页第一张卡落在同一条水平线上。
         */
        topInset: Dp = if (addSheetOnTablet) 56.dp else 58.dp,
        /**
         * 内容区底距覆盖值。null = 沿用弹窗外壳的 [sheetContentBottomInset]。
         *
         * 2026-11-24 用户要求「添加到组件的按钮帮我做到底距和左右边距保持一致」：
         * 详情页左右各 20dp，底距就也该是 20dp（从卡片下边缘量起），
         * 这里显式覆盖掉外壳那份「导航栏补偿」。
         */
        bottomInset: Dp? = null,
        content: @Composable () -> Unit,
    ) {
        // 进度值不能跟着卡片内容一起被丢弃重建：卡片不可见时整体不组合（否则会拦住下层点击），
        // 重新出现时 animateFloatAsState 这类「初值 = 目标值」的写法会直接停在终点、没有滑入。
        val slide = remember { Animatable(0f) }
        LaunchedEffect(visible) {
            slide.animateTo(
                targetValue = if (visible) 1f else 0f,
                animationSpec = tween(if (visible) 300 else 260, easing = FastOutSlowInEasing),
            )
        }
        if (!visible && slide.value <= 0.001f) return

        // 2026-11-25 用户要求「优化在『全部』或者小部件详情页弹窗时的系统返回逻辑，要触发的
        // 是退出这个详情页/『全部』…如果用户开了预测性返回的开关，还得触发和子页面一样动画
        // 逻辑的预测性返回，而不是触发小部件弹窗向下关闭的预测性返回动画」：
        // 覆盖页在场时由这一层接管系统返回 —— 它比弹窗内部的 back handler 注册得晚，
        // OnBackPressedDispatcher 是后进先出，所以会先跑到这里，弹窗的下滑关闭动画不会触发。
        // 动画口径与旧版推入子页面一致：手指左边缘右滑多少，卡片就往右让多少，
        // 松手取消就弹回原位，滑到底才把卡片推出去再退这一层。
        //
        // 2026-12-11 用户「部件详情页和全部页的返回动画没有接入预测性返回开关」：
        // 这里原先硬编码 `enabled = true`，开关关着也照样跟手。现在按开关分两条：
        //   · 开 → 走下面的跟手逻辑（与子页面同一套预测性返回观感）；
        //   · 关 → 只挂 BackHandler，直接退层、卡片不跟手位移。
        val predictiveBackEnabled = rememberPredictiveBackEnabledState().value
        if (visible) {
            if (predictiveBackEnabled) {
                PredictiveBackHandler(enabled = true) { events ->
                    try {
                        events.collect { event ->
                            slide.snapTo((1f - event.progress).coerceIn(0f, 1f))
                        }
                        // 手势走完：先把卡片推出屏幕，再真正退层（退层会清内容）
                        slide.animateTo(0f, tween(160, easing = FastOutSlowInEasing))
                        onBack()
                    } catch (cancellation: CancellationException) {
                        // 松手取消：卡片弹回原位
                        slide.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
                        throw cancellation
                    }
                }
            } else {
                BackHandler(enabled = true) { onBack() }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                // 被盖住的页面不响应触摸：子控件没吃掉的指针事件到这里吃掉。
                //
                // 2026-11-25 用户反馈「如图两边有切割」（卡片停在半页位置、左右都被切）：
                // 这里原来连 `up` 也一起 consume，于是详情页里 HorizontalPager 松手那一帧
                // 发现 up 已被消费，按「手势取消」处理 —— 不回弹、不吸附，
                // 永久停在滑到一半的偏移上（左边露出邻卡的切片、右边这张卡被裁掉）。
                // 只吞「按住的」未消费变化（move/down），**不要吞 up/cancel**：
                // 挡住下层点击的目的靠 down/move 就够，up 让子层正常收尾。
                //
                // ⚠️ 2026-12-07 用户「平板的小部件我依然无法点击添加，点添加到组件没任何反应」：
                // 上一版只放行 up、仍吞 move，但真实手指按下后必然有 1~2px 抖动 ——
                // 子控件的 `clickable` 在 `waitForUpOrCancellation` 里一看到 move 被消费
                // 就按「手势取消」处理，onClick 永不触发。`adb input tap` 不产生 move 帧，
                // 所以自动化点击一直正常、手指点一直没反应（与播放页编辑层那次同一个病根）。
                // 现在只吞**未被子控件消费的 down**（一次手势只吞一次），move / up 全部放行：
                // 下层页面拿不到「未经消费的 down」就起不了手，拦截目的不变。
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val down = event.changes.firstOrNull {
                                !it.isConsumed && it.pressed && it.previousPressed == false
                            }
                            down?.consume()
                        }
                    }
                }
                .graphicsLayer { translationX = (1f - slide.value) * size.width }
                // 左缘投影：滑入时在下一层上拖出一道轮廓；停稳后与弹窗自身边缘重合、被裁掉
                .shadow(elevation = 10.dp, shape = nexioSheetShape)
                .clip(nexioSheetShape)
                .background(nexioSheetBgColor())
                .sheetRimHighlight(isDark = NexioTheme.isDark, cornerRadius = 36.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxSize()
                    .then(
                        if (bottomInset != null) {
                            Modifier.padding(bottom = bottomInset)
                        } else {
                            Modifier.sheetContentBottomInset(isTablet = addSheetOnTablet, phoneExtra = 65.dp)
                        },
                    ),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Spacer(modifier = Modifier.height(topInset))
                    content()
                }
            }
            // ── 标题栏（2026-12-11 用户「标题位置高度不太对，还多了个渐进式遮罩，对齐第一页」）──
            //
            // 这里原先调库的 `BlurBottomSheetHeader`。反编译确认它做了两件我们不要的事：
            //   · 自带一层 verticalGradient（stop 0→1 依次是 sheetBgColor 的 1.0 / 0.95 /
            //     0.8 / 0.45 / 0.0），也就是那块「多出来的渐进式遮罩」，压在标题上把字冲淡；
            //   · 标题文字是画在这层渐变**之后**的，所以首页标题（overlay 槽、无渐变）
            //     与二级页标题颜色深浅不一样 —— 截图里「音频」明显比「小组件」灰。
            // 首页（MgaideBlurBottomSheet.mergedOverlay）根本不用这个 header，标题纯 NexioText、
            // 按钮由共享层补边距与上抬。二级页现在照同一口径自己排：
            //   按钮 10.5dp 左距 + 上抬 5.7dp；标题 74/76dp 盒居中 + 上抬 6.2dp —— 两条水平线
            //   与首页完全同源，且不再有任何渐变层。
            // 玻璃圆钮的采样背板由外层 MgaideBlurBottomSheet 的 paddedStartAction 提供，
            // 本卡片是它的子节点，CompositionLocal 自然继承。
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (addSheetOnTablet) 74.dp else 76.dp)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    modifier = Modifier
                        .padding(start = sheetActionHorizontalPadding)
                        .offset(y = -sheetActionVerticalLift),
                ) {
                    // 2026-11-25 用户要求「部件详情页和『全部』的返回按钮改用子页面左上角
                    // 同款图标」：子页面统一用玻璃图标集的粗折角箭头
                    // （MgSecondaryPage.kt:96-111 的 GlassBackButton，
                    // MgaideIcons.ChevronBackward + 28dp）。
                    SheetGlassIconButton(
                        onClick = onBack,
                        icon = MgaideIcons.ChevronBackward,
                        contentDescription = tr("返回", ja = "戻る", en = "Back", hk = "返回"),
                        iconSize = 28.dp,
                    )
                }
            }
            if (title.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (addSheetOnTablet) 74.dp else 76.dp)
                        .offset(y = -sheetTitleVerticalLift),
                    contentAlignment = Alignment.Center,
                ) {
                    NexioText(
                        text = title,
                        fontSize = NexioTheme.textStyles.title4.fontSize,
                        fontWeight = FontWeight.Medium,
                        color = NexioTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }

    val openedEntry = detailEntry

    @Composable
    fun DetailPage(entry: MineWidgetEntry) {
        // 只在本分类内左右翻页（2026-11-11 用户口径：音频的分类不要左右滑动到其它分类）
        // 2026-12-15：用最新目录（含动态歌单）筛同组，新歌单能翻到、删掉的不再出现。
        val liveEntries = remember(entry.id, extraCatalog) {
            catalog.filter { it.group == entry.group }
        }
        // 2026-12-16 用户「一添加歌单小组件到主页就闪退」：
        // 歌单点「添加到组件」的同一帧，宿主就把它从 extraCatalog 里剔除（首页只加一次），
        // 而详情页还要等飞行落位 + 滑出播完才关。同组列表若当场从 3 条缩成 2 条，
        // pager 的 currentPage 仍是 2 → entries[2] 抛 IndexOutOfBoundsException。
        // 打开详情页那一刻锁一份同组快照：当前条目还在目录里就按最新目录走（新歌单能翻到），
        // 一旦它被剔掉（刚添加到首页 / 被删 / 隐藏 tab）就退回快照撑到详情页滑出播完 ——
        // 列表不缩、pager 页码不越界，飞行卡也不会因为落点被清掉而半路消失。
        val openSnapshot = remember(entry.id) {
            catalog.filter { it.group == entry.group }
        }
        val detailEntries = if (liveEntries.any { it.id == entry.id }) liveEntries else openSnapshot
        MineWidgetDetailPage(
            onCardBounds = { flyTarget = it },
            // 飞行一开始就把详情页这张卡交给飞行层（同一矩形、同一尺寸 → 一镜到底）
            previewAlpha = { if (addFlyArmed && addFlyEntry != null) 0f else 1f },
            entries = detailEntries,
            initialIndex = detailEntries.indexOfFirst { it.id == entry.id }.coerceAtLeast(0),
            widgetCell = widgetCell,
            todayListenHours = todayListenHours,
            todayHourMinutes = todayHourMinutes,
            favoritesList = favoritesList,
            fmFavoritesList = fmFavoritesList,
            qukuList = qukuList,
            exchangedCards = exchangedCards,
            mgProfile = mgProfile,
            cardStyle = cardStyle,
            webCardId = webCardId,
            residence = residence,
            message = message,
            donationTotalText = donationTotalText,
            bindName = bindName,
            bindRank = bindRank,
            bindAmount = bindAmount,
            onAdd = {
                addWidgetToMinePage(it)
                android.widget.Toast.makeText(
                    sheetContext,
                    tr("「${it.displayTitle}」已添加到「我的」页", ja = "「${it.displayTitle}」をマイページに追加しました", en = "Added \"${it.displayTitle}\" to Mine", hk = "「${it.displayTitle}」已加入「我嘅」頁"),
                    android.widget.Toast.LENGTH_SHORT,
                ).show()
            },
        )
    }

    MgaideBlurBottomSheet(
        show = show,
        // 2026-11-13 用户口径：弹窗名就叫「小组件」，不再叫「小部件添加」。
        // 外层标题栏只属于首页；「全部」分类页 / 详情页是盖在它上面的覆盖卡片，
        // 自带标题栏随卡片一起从右侧滑入（见下方 overlay）。
        title = tr("小组件", ja = "ウィジェット", en = "Widgets", hk = "小組件"),
        backdrop = null,
        // 2026-11-25 用户要求「添加小部件弹窗要单独优化一下，这个不需要压暗背景，
        // 因为进入编辑态时的背景层压暗就够用了」：编辑态本来就压了一层暗，
        // 弹窗再叠 0.2 黑就成了压两次，页面看着发死。这里关掉弹窗自带的压暗。
        dimBackground = false,
        // 2026-11-25 用户要求「单独优化这个小组件弹窗在大屏上为连底弹窗，不悬浮」：
        // 大屏也走贴底实现（满宽、只有上方圆角、贴屏幕底、带拖拽把手），
        // 不再切成居中悬浮卡片。配套：上面 addSheetOnTablet 恒 false，
        // 内容顶距/底距/标题栏高度都按手机那套算，否则底边会顶出屏幕。
        bottomFlush = true,
        // 2026-11-25 用户要求「连底弹窗的小部件弹窗在大屏下还是需要左右边距的，
        // 和悬浮的那个左右边距一致就行」：大屏仍贴底，但宽度封顶成悬浮弹窗的 560dp，
        // 左右边距 = (窗口宽 − 560) / 2，与悬浮态完全一致；手机上仍是 Unspecified（铺满）。
        sheetMaxWidth = addSheetMaxWidth,
        // 系统返回 / 拖把手下拽 / 点弹窗外：按层级逐层退
        //   详情页 → 回分类页；分类页 → 回弹窗首页；首页 → 关弹窗。
        // 首页点关闭只收起弹窗。
        onDismissRequest = {
            when {
                // 2026-11-25：临时下沉（只剩露头）状态下没有任何页面在屏幕上，
                // 这时按下沉弹窗的语义收尾 = 关弹窗 + 退出编辑态，而不是"返回上一层"。
                // 2026-12-11 用户「弹窗处于折叠态时触发系统返回请直接关闭这个弹窗」：
                // 判定改成 [sheetFolded]（按进度），下沉刚起跑的那几百毫秒里详情页还在，
                // 按标志位会先退一层 —— 那正是用户抱怨的「返回了弹窗的上一级」。
                sheetFolded -> onExit()
                headerDetail -> backToWidgetList()
                categoryGroup != null -> backToWidgetHome()
                else -> onDismiss()
            }
        },
        // 「添加到组件」时整卡临时下沉，屏幕上只留手柄 + 标题露头
        collapseProgress = sheetCollapse.value,
        collapsedHeight = collapsedSheetHeight,
        // 飞行层：卡片从详情页预览卡的位置飞出去，落到「我的」页的加号格上
        flyOverlay = {
            val flyDensity = LocalDensity.current
            val cellPx = with(flyDensity) { widgetCell.toPx() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned {
                        flyOrigin = it.positionInWindow()
                        // 跟手拖动要用整段下沉行程做换算（飞行层≈整张卡片的高度）
                        flyLayerHeight = it.size.height.toFloat()
                    },
            ) {
                val addEntry = addFlyEntry
                val addSrc = flyTarget
                if (addEntry != null && addFlyArmed && addSrc != null && cellPx > 0f) {
                    val p = addFlyProgress.value
                    // 终点：「我的」页真实落位处（新组件要落进的下一格，宿主的实时坐标）。
                    // 2026-11-24 用户反馈「要飞到对应位置，现在我只看到它往上飞走就淡化消失了」：
                    // 旧实现飞向「页面顶部往下 180dp」的空白处，看着像飞走而不是装到页面上。
                    //
                    // 每次重组都重新读一次：前置滚动会把落点坐标整个改掉，这里若还用组合时的
                    // 值，滚动后卡片依旧飞向屏幕外的旧位置。
                    val dst = addSlotBounds()
                    val targetCx: Float
                    val targetCy: Float
                    val targetW: Float
                    if (dst != null) {
                        targetCx = dst.center.x
                        targetCy = dst.center.y
                        targetW = dst.width
                    } else {
                        // 兜底（加号格还没上报坐标）：页面上方 180dp，与旧行为一致
                        targetCx = addSrc.center.x
                        targetCy = flyOrigin.y + with(flyDensity) { 180.dp.toPx() }
                        targetW = addSrc.width
                    }
                    val cx = addSrc.center.x + (targetCx - addSrc.center.x) * p
                    val cy = addSrc.center.y + (targetCy - addSrc.center.y) * p
                    val curW = addSrc.width + (targetW - addSrc.width) * p
                    val addScale = curW / cellPx
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (cx - flyOrigin.x - cellPx / 2f).roundToInt(),
                                    (cy - flyOrigin.y - cellPx / 2f).roundToInt(),
                                )
                            }
                            .size(widgetCell)
                            .graphicsLayer {
                                scaleX = addScale
                                scaleY = addScale
                                // 不淡出：卡片一直实心飞到格子上，落位那一帧由真实卡片接手
                                // （2026-11-25 用户口径：这一段要是一镜到底的元素共享，
                                // 最后 12% 淡出会留一个"既没有飞行卡也没有卡片"的空档。
                                // 落点是页面网格里真实的下一格，尺寸刚好等于卡片，衔接不跳。）
                                alpha = 1f
                            },
                    ) {
                        MineWidgetPreview(
                            entry = addEntry,
                            todayListenHours = todayListenHours,
                            todayHourMinutes = todayHourMinutes,
                            favoritesList = favoritesList,
                            fmFavoritesList = fmFavoritesList,
                            qukuList = qukuList,
                            exchangedCards = exchangedCards,
                            mgProfile = mgProfile,
                            cardStyle = cardStyle,
                            webCardId = webCardId,
                            residence = residence,
                            message = message,
                            donationTotalText = donationTotalText,
                            bindName = bindName,
                            bindRank = bindRank,
                            bindAmount = bindAmount,
                        )
                    }
                }

                // 2026-11-25 用户反馈「下沉暂时折叠的连底弹窗拉不上来了…也应该有一个
                // 点击它的露头可以升上来的动作」：折叠后卡片只剩最底部那一截露头，
                // 拖拽把手已经沉到屏幕外，所以在这里铺一块只盖住露头的热区：
                // 点一下 / 向上拖一把都能把它升回去。
                //
                // 2026-11-25 用户要求「那个暂时向下收缩可以往上拉一点，现在其实太矮了」：
                // 拖动改成**跟手** —— 手指往上抬多少，弹窗就按同一比例往上升多少
                // （直接驱动 sheetCollapse，fork 那边就是按它算位移的）；
                // 松手时若已经拉起来超过四分之一就顺势升到顶，否则弹回露头高度。
                // 露头本身也从 96dp 抬到 132dp（实际露出约 100dp，捏得住）。
                if (sheetCollapsed) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(collapsedSheetHeight)
                            .align(Alignment.BottomCenter)
                            // 点露头 → 升回
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = { expandSheetInPlace() })
                            }
                            // 上拉 → 跟手；松手按已拉起比例决定「升到顶」还是「弹回露头」
                            .pointerInput(collapsedSheetHeight) {
                                val collapsedPx = with(flyDensity) { collapsedSheetHeight.toPx() }
                                // 整段下沉的行程：卡片近乎满屏，用飞行层高度近似
                                val travelPx =
                                    (flyLayerHeight - collapsedPx).coerceAtLeast(1f)
                                detectVerticalDragGestures(
                                    onDragStart = {},
                                    onDragEnd = {
                                        if (sheetCollapse.value <= 0.75f) {
                                            expandSheetInPlace()
                                        } else {
                                            slideScope.launch {
                                                sheetCollapse.animateTo(
                                                    1f,
                                                    tween(220, easing = FastOutSlowInEasing),
                                                )
                                            }
                                        }
                                    },
                                    onDragCancel = {},
                                ) { _, dragAmount ->
                                    // 手指向上（dragAmount < 0）→ collapse 减小 → 弹窗升高
                                    val next = (sheetCollapse.value - (-dragAmount) / travelPx)
                                        .coerceIn(0f, 1f)
                                    slideScope.launch { sheetCollapse.snapTo(next) }
                                }
                            },
                    )
                }
            }
        },
        startAction = {
            SheetGlassIconButton(
                onClick = { onDismiss() },
                icon = MgaideIcons.Close,
                contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
            )
        },
        overlay = {
            // 第二层：分类（全部）页 —— 盖在首页之上
            OverlayCard(
                visible = categoryGroup != null,
                title = displayedCategoryGroup.orEmpty(),
                onBack = { backToWidgetHome() },
                // 与弹窗首页第一张卡同一条水平线（标题栏 76/74dp + 10dp）
                topInset = if (addSheetOnTablet) 84.dp else 86.dp,
            ) {
                val group = displayedCategoryGroup
                MineWidgetCategoryPage(
                    entries = mineWidgetGroupedCatalog(extraCatalog, excludeBaseIds)
                        .firstOrNull { it.first == group }
                        ?.second.orEmpty(),
                    // 大屏弹窗变窄/变宽后列数要跟着变：手机仍是 2 列（原来写死的那种排法），
                    // 宽弹窗按 160dp 的卡宽尽量多排（2026-11-25）。
                    cellWidth = widgetCell,
                    card = { entry, columnModifier -> CatalogCard(entry, columnModifier) },
                )
            }

            // 第三层：小部件详情页 —— 盖在分类页之上
            OverlayCard(
                visible = headerDetail && openedEntry != null,
                // 2026-11-25 用户要求「部件详情页的最顶上标题显示对应分类就行，不需要加个点
                // 然后又显示部件名称」：标题栏只留分类名（分组名），部件名交给下面的大标题，
                // 不再「音频 · 我的收藏」重复一遍。
                title = openedEntry?.displayGroup.orEmpty(),
                onBack = { backToWidgetList() },
                // 与详情页左右边距（20dp）保持一致（2026-11-24 用户要求）。
                // 手机端卡片本身被外壳整体下移了「状态栏 + 5dp」（BlurBottomSheet.kt:291），
                // 那份偏移吃掉的是内容区底边，必须补回来 —— 否则按钮会被顶到屏幕外。
                bottomInset = if (addSheetOnTablet) 20.dp else statusBarTopDp + 25.dp,
            ) {
                // 滑出期间内容要留着，所以只看 detailEntry（退场播完才清）
                val opening = detailEntry
                if (opening != null) {
                    key(opening.id) { DetailPage(opening) }
                }
            }
        },
    ) {
        // 折叠态（刚添加完、只剩露头）下系统返回 = 直接关弹窗 + 退编辑态，不再「退一层」。
        // 挂在这里（内容最内层）才抢得到 Nexio 的 navigationevent 分派，见组件 KDoc。
        SheetCollapsedBackGate(enabled = sheetFolded, onBack = onExit)

        // 2026-11-24 用户要求「高度全部统一成课程表的添加课程连底弹窗那种高度」：
        // 课程表弹窗内容长，自然撑到共享层给的上限（resolvedContentCap），所以接近满屏；
        // 小部件弹窗内容短就矮一截。统一高度 = 内容**固定撑满同一个上限**。
        // 上限值由 nexioSheetFullHeight() 给出，与共享层 resolvedContentCap 完全同源
        // （屏高 − 状态栏 − 导航栏 − 16dp，见 MgaideBlurBottomSheet.kt:161-163）。
        // 顶距仍照 AddCourseDialog.kt:771：平板 56dp / 手机 58dp。
        val contentScroll = rememberScrollState()

        // 弹窗首页（一级分类横向列表）—— 抽成局部函数，供 Pager 第 0 页复用
        @Composable
        fun HomePage() {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(nexioSheetFullHeight())
                .overScrollVertical()
                .verticalScroll(contentScroll)
                .sheetContentBottomInset(isTablet = addSheetOnTablet, phoneExtra = 65.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // 初始顶距：与 AddCourseDialog.kt:771 完全一致（平板 56dp / 手机 58dp）
            Spacer(modifier = Modifier.height(if (addSheetOnTablet) 56.dp else 58.dp))
            mineWidgetGroupedCatalog(extraCatalog, excludeBaseIds).forEach { (catalogGroup, entries) ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = catalogGroup,
                            modifier = Modifier.weight(1f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.onSurface,
                        )
                        // 「全部 >」：进该分类的二级页（2026-11-13 用户口径）
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    openCategoryPage(catalogGroup)
                                }
                                .padding(start = 8.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = tr("全部", ja = "すべて", en = "All", hk = "全部"),
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            )
                            Icon(
                                imageVector = MgaideIcons.ChevronForward,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(MineWidgetMinGap),
                    ) {
                        items(entries, key = { it.id }) { entry ->
                            CatalogCard(entry, Modifier.width(catalogCell))
                        }
                    }
                }
            }
        }
        }

        // 底层：弹窗首页（始终在，不被卸载）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(nexioSheetFullHeight()),
        ) {
            HomePage()
        }
    }

}

/**
 * 小部件真实卡片预览（弹窗列表与详情页共用一份，不另画一套缩略图）。
 *
 * 2026-11-10 用户口径「照搬，不是仿造」：这里只是把页面里那张卡片原样渲染出来。
 */
@Composable
private fun MineWidgetPreview(
    entry: MineWidgetEntry,
    todayListenHours: Int,
    todayHourMinutes: IntArray,
    favoritesList: List<MusicItem>,
    fmFavoritesList: List<MusicItem>,
    qukuList: List<MusicItem>,
    exchangedCards: List<IdentityCard>,
    mgProfile: MgUserProfile?,
    cardStyle: Int,
    webCardId: String?,
    residence: String,
    message: String,
    donationTotalText: String,
    bindName: String?,
    bindRank: Int,
    bindAmount: Double,
) {
    when (entry.id) {
        "history" -> MineHistoryWidgetCard(todayListenHours, todayHourMinutes)
        "favorites" -> MineFavoritesWidgetCard(favoritesList, qukuList)
        // FM 收藏小部件预览：与「我的收藏」同一张照片墙卡，数据换成 FM 收藏
        "fm_favorites" -> MineFavoritesWidgetCard(fmFavoritesList, emptyList())
        "exchange" -> MineExchangeActionWidgetCard()
        "card_style" -> MineCardStyleWidgetCard(mgProfile, cardStyle, webCardId)
        "exchange_history" -> MineExchangeHistoryWidgetCard(exchangedCards)
        "city" -> MineResidenceWidgetCard(residence)
        "note" -> MineNoteWidgetCard(message)
        "guide" -> {
            val ctx = LocalContext.current
            val previewStep = remember { loadMineGuideStep(ctx) }
            MineFirstUseGuideWidgetCard(
                step = previewStep,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            )
        }
        "tab_guide" -> {
            MineTabGuideWidgetCard(
                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            )
        }
        // 毛怪小镇：弹窗里也直接渲染真卡（1:1 预览），数据走同一份缓存
        "town_player", "town_coin", "town_home", "town_status", "town_transfer" -> {
            val uid by com.sennagiapp.mgaide.MGAideApplication.instance
                .sharedMusicViewModel.currentUid.collectAsState()
            val snapshot = rememberTownWidgetSnapshot(uid)
            when (entry.id) {
                "town_player" -> TownSkinWidgetCard(Modifier.fillMaxWidth().aspectRatio(1f))
                "town_coin" -> TownCoinWidgetCard(snapshot, Modifier.fillMaxWidth().aspectRatio(1f))
                "town_home" -> TownHomeWidgetCard(snapshot, Modifier.fillMaxWidth().aspectRatio(1f))
                "town_status" -> TownStatusWidgetCard(snapshot, Modifier.fillMaxWidth().aspectRatio(1f))
                else -> TownTransferWidgetCard(snapshot, Modifier.fillMaxWidth().aspectRatio(1f))
            }
        }
        // 2026-12-15：用户新建的歌单 —— 样式与「我的收藏」一致，标题用歌单名
        else -> if (entry.isPlaylist) {
            MineFavoritesWidgetCard(favoritesList, qukuList, title = entry.displayTitle)
        } else {
            MineDonateWidgetCard(donationTotalText, bindName, bindRank, bindAmount)
        }
    }
}

/** 小部件弹窗标题栏内容：小图标 + 所属分类（对齐小米「应用图标 + 应用名」的标题行）。 */
@Composable
private fun MineWidgetSheetTitle(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(MiuixTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onPrimary,
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            text = text,
            fontSize = MiuixTheme.textStyles.title4.fontSize,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface,
        )
    }
}

/**
 * 分类二级页（2026-11-13 用户口径「点击全部时不是进入单个小组件详情，而是进入一个小部件
 * 二级页」）：2026-11-23 起直接在弹窗内容区里换内容（NexioUI 的连底弹窗没有整页推入槽位），
 * 这里只负责 2 列、可垂直滚动的卡片网格（每张卡下有「分类 · 名称」）。
 *
 * 2026-11-15 用户口径「全部去掉顶部的『音频 全部尺寸√ 付费+免费』」：顶部那行筛选胶囊
 * 整行删掉了 —— 目录里本来只有 1:1 一种尺寸、也没有付费标记，那三颗点了也没反应。
 */
@Composable
private fun MineWidgetCategoryPage(
    entries: List<MineWidgetEntry>,
    /** 期望的卡宽：列数按「这块宽度里能排下几张 160dp 的卡」推，卡本身仍均分。 */
    cellWidth: Dp,
    card: @Composable (MineWidgetEntry, Modifier) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            // 2026-11-24 用户反馈「全部页的初始顶距没有了」：
            // 顶距由覆盖卡片统一给（与弹窗首页同源），这里只留底部留白。
            .padding(bottom = 24.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            // 2026-11-25 用户要求「连底弹窗的小部件弹窗在大屏下还是需要左右边距的」：
            // 弹窗宽度封顶后，这里不能再写死 2 列 —— 手机 329dp 可用宽推出 2 列（与原行为一致），
            // 大屏 560dp 弹窗推 3 列，卡宽维持在 160dp 上下，不会被拉成两张大卡。
            val columns = if (maxWidth <= 0.dp) {
                2
            } else {
                ((maxWidth + MineWidgetMinGap) / (cellWidth + MineWidgetMinGap))
                    .roundToInt()
                    .coerceIn(1, 6)
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                entries.chunked(columns).forEach { rowEntries ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(MineWidgetMinGap),
                    ) {
                        rowEntries.forEach { entry ->
                            card(entry, Modifier.weight(1f))
                        }
                        // 最后一行不满时补占位，保证卡片不会被拉宽
                        repeat(columns - rowEntries.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/**
 * 小部件详情页（2026-11-11 用户口径 + 参考图）：
 *
 * 顶部栏只留「返回 + 所属分类」→ 组件名 + 一句说明 → 居中的**原始尺寸**预览卡
 * → 页码点 → 底部「添加到组件」按钮（圆角/高度/底距对齐 WebDAV 弹窗的确认按钮）。
 *
 * 左右翻页只在**同一分类内**浏览（2026-11-11 用户口径：音频的分类不要左右滑动到其它分类），
 * 从列表点哪个就落在哪一页；只有一页时不显示页码点。
 */
@Composable
private fun MineWidgetDetailPage(
    entries: List<MineWidgetEntry>,
    initialIndex: Int,
    /** 卡片落点（窗口坐标）回报给宿主：「添加到组件」的飞行起点用它。 */
    onCardBounds: (Rect) -> Unit = {},
    /**
     * 预览卡透明度：飞行开始后置 0，把这张卡交给飞行层接手。
     *
     * 2026-11-25 用户反馈「添加动画依旧不是一镜到底的，是不是没用元素共享？」：
     * 之前飞行卡是**另画一份**、原位那张还亮着，重叠期看得出来是两张；
     * 现在飞行卡起飞的瞬间（同一矩形、同一尺寸）原位那张同时隐藏，
     * 视觉上一直是同一张卡，落地才插入真卡片。
     */
    previewAlpha: () -> Float = { 1f },
    /** 「我的」页提前算好的卡宽：预览卡与页面同尺寸。 */
    widgetCell: Dp = MineWidgetCell,
    todayListenHours: Int,
    todayHourMinutes: IntArray,
    favoritesList: List<MusicItem>,
    fmFavoritesList: List<MusicItem>,
    qukuList: List<MusicItem>,
    exchangedCards: List<IdentityCard>,
    mgProfile: MgUserProfile?,
    cardStyle: Int,
    webCardId: String?,
    residence: String,
    message: String,
    donationTotalText: String,
    bindName: String?,
    bindRank: Int,
    bindAmount: Double,
    onAdd: (MineWidgetEntry) -> Unit,
) {
    if (entries.isEmpty()) return
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, entries.lastIndex),
    ) { entries.size }
    // 兜底：目录变短（歌单被删 / 刚添加后从弹窗目录剔除）时把 pager 拉回有效页，
    // 别停在越界页上（2026-12-16 添加歌单小部件闪退的同类风险）。
    LaunchedEffect(entries.size) {
        if (entries.isNotEmpty() && pagerState.currentPage > entries.lastIndex) {
            pagerState.scrollToPage(entries.lastIndex)
        }
    }
    // 兜底：任何情况下都不允许停在「半页」上（卡片会左右都被切）。
    // 2026-11-25 用户反馈「如图两边有切割」的根因是外层把 up 消费掉导致 pager 不回弹，
    // 那处已修；这里再加一层保险 —— 滚动一旦停下还有偏移就吸回整页。
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.isScrollInProgress }
            .collect { scrolling ->
                if (!scrolling && kotlin.math.abs(pagerState.currentPageOffsetFraction) > 0.01f) {
                    pagerState.animateScrollToPage(pagerState.currentPage)
                }
            }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            // 详情页也铺满弹窗内容区（弹窗是固定高度），按钮用下面的 weight 顶到底部
            .fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // 标题块不跟随左右滑动（2026-11-11 用户口径「滑动之后直接淡入淡出切换显示」）：
        // 文字放在 pager 外面，按 settledPage 淡入淡出，拖动过程中不动。
        //
        // 2026-11-25 用户反馈「你左右的外边距导致内容切割，让你优化切割」：
        // 左右 20dp 边距从整页挪到「两块文字 + 页码点 + 按钮」各自身上，
        // **pager 本身改成满宽** —— 它的裁剪边界就从「离屏幕 20dp 的那条线」
        // 变成屏幕边（见下方 HorizontalPager 注释）。
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Crossfade(
                targetState = pagerState.settledPage.coerceIn(0, entries.lastIndex),
                // 切换即秒变：120ms 的快速淡入淡出，不再慢慢交叉
                animationSpec = tween(120, easing = FastOutSlowInEasing),
                label = "widgetDetailTitle",
            ) { page ->
                // Crossfade 退场期间可能还拿着旧的 page（列表刚缩短时越界），跳过不崩。
                val entry = entries.getOrNull(page) ?: return@Crossfade
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = entry.displayTitle,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = tr("${entry.displaySubtitle} · 长按「我的」页可拖动排布", ja = "${entry.displaySubtitle} · マイページを長押しで並べ替え", en = "${entry.displaySubtitle} · Long-press Mine to rearrange", hk = "${entry.displaySubtitle} · 長按「我嘅」頁可以拖動排布"),
                        fontSize = 14.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }

        // 上下两个等 weight：卡片在「标题块以下、按钮以上」这块区域里竖轴居中，
        // 页码点挂在卡片下方固定 24dp（2026-11-11 用户口径「至少小组件要竖轴上居中」）
        Spacer(modifier = Modifier.weight(1f))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                // 2026-11-25 用户反馈「左右的外边距导致内容切割，让你优化切割」：
                // pager 铺满整屏宽 —— 之前它在 20dp 边距里面，裁剪边界离屏幕边还有 20dp，
                // 左右滑动时邻卡就被那条线切成一块「悬在半空」的切片（截图左边那块白卡）。
                // 满宽之后裁剪边界落在屏幕边，滑动时邻卡是从屏幕边外进来的，不再有内部切口；
                // 当前卡仍然是 widgetCell 尺寸、在每页里居中，与「我的」页那张卡同尺寸。
                .fillMaxWidth()
                .height(widgetCell),
            // 页间不留空隙：滑动时两侧不该露出外边距
            pageSpacing = 0.dp,
        ) { page ->
            // 目录缩短的当帧 page 可能还越界（还没被 LaunchedEffect 拉回），直接跳过不崩。
            val pageEntry = entries.getOrNull(page) ?: return@HorizontalPager
            // 预览卡按「我的」页提前算好的格子尺寸（widgetCell）显示，不放大
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                // 卡片落点报给宿主：「添加到组件」的飞行层要用它当起点
                Box(
                    modifier = Modifier
                        .size(widgetCell)
                        .onGloballyPositioned { c ->
                            // 只报当前页：左右翻页时邻页也会被组合，报上来会让落点跑到屏幕外
                            if (page == pagerState.currentPage) {
                                val pos = c.positionInWindow()
                                onCardBounds(
                                    Rect(
                                        pos.x,
                                        pos.y,
                                        pos.x + c.size.width,
                                        pos.y + c.size.height,
                                    )
                                )
                            }
                        },
                ) {
                    // 飞行开始即隐藏原位预览卡，由飞行层接手同一张卡（一镜到底）
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = previewAlpha() },
                    ) {
                        MineWidgetPreview(
                            entry = pageEntry,
                            todayListenHours = todayListenHours,
                            todayHourMinutes = todayHourMinutes,
                            favoritesList = favoritesList,
                            fmFavoritesList = fmFavoritesList,
                            qukuList = qukuList,
                            exchangedCards = exchangedCards,
                            mgProfile = mgProfile,
                            cardStyle = cardStyle,
                            webCardId = webCardId,
                            residence = residence,
                            message = message,
                            donationTotalText = donationTotalText,
                            bindName = bindName,
                            bindRank = bindRank,
                            bindAmount = bindAmount,
                        )
                    }
                }
            }
        }

        // 下半区：页码点贴着卡片下方，其余留白（本分类只有一个组件时不显示点）
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (entries.size > 1) {
                Row(
                    modifier = Modifier.padding(top = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    entries.indices.forEach { index ->
                        val active = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .size(if (active) 6.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) {
                                        MiuixTheme.colorScheme.onBackground
                                    } else {
                                        MiuixTheme.colorScheme.onBackground.copy(alpha = 0.28f)
                                    }
                                ),
                        )
                    }
                }
            }
        }

        // 添加到组件：底距由外层覆盖卡片统一给（与左右 20dp 边距同宽），
        // 圆角用 miuix 的平滑圆角（squircle），不再是 RoundedCornerShape 的圆弧。
        val addInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .squircleClip(MineWidgetAddButtonCorner)
                    .squircleBackground(
                        color = MiuixTheme.colorScheme.primary,
                        cornerRadius = MineWidgetAddButtonCorner,
                    )
                    .pressable(
                        interactionSource = addInteraction,
                        indication = MiuixIndication(MiuixTheme.colorScheme.onPrimary),
                    )
                    .clickable(
                        interactionSource = addInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            entries.getOrNull(pagerState.currentPage)?.let(onAdd)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("添加到组件", ja = "ウィジェットに追加", en = "Add widget", hk = "加入組件"),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onPrimary,
                )
            }
        }
    }
}
