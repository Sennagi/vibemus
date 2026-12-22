package com.sennagiapp.mgaide.ui.components

import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import com.sennagiapp.mgaide.ui.home.LocalRailContentInset
import com.sennagiapp.mgaide.ui.home.LocalRailState
import com.sennagiapp.mgaide.ui.home.LocalRailTitleFollow
import com.sennagiapp.mgaide.ui.home.rememberIsWideUi
import com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase

import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.sennagiapp.mgaide.ui.toolkit.mouseWheelScroll
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.gestures.detectTapGestures
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 子页面统一顶栏的玻璃返回钮。
 *
 * 2026-11-23 用户要求「把所有子页面的顶栏都换成 miuix 的新顶栏……记得左上角返回按钮的图标
 * 也要换，不要还留着旧的」：
 *
 * 旧实现是 `IconButton + MgaideIcons.Back`（细箭头，无底），与首页工具页 / 我的页那种
 * 「玻璃胶囊 + bloom 描边 + 投影」完全是两套观感。现在换成 miuix 官方 example 的做法
 * （component/BackNavigationIcon.kt）：
 *   - 外壳 `GlassIconButton`：玻璃胶囊，材质与尺寸经 `LocalGlassTopAppBarContext`
 *     从 [GlassTopAppBar] 继承，所以和顶栏按钮天然同一套；
 *   - 图标 `MgaideIcons.ChevronBackward`：玻璃图标集的粗折角箭头（28dp）。
 *
 * 不要在这里自己画底色或描边 —— 会和玻璃材质打架，也会让返回钮与右侧 action 不同材质。
 */
@Composable
private fun GlassBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassIconButton(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = MgaideIcons.ChevronBackward,
            contentDescription = tr("返回", ja = "戻る", en = "Back", hk = "返回"),
            tint = MiuixTheme.colorScheme.onSurface,
            // 官方示例用 28dp（玻璃图标本身按 28dp 画，缩到 24 会显钝）
            modifier = Modifier.size(28.dp),
        )
    }
}

/**
 * 子页面顶栏右上角的**玻璃操作钮**（统一入口）。
 *
 * 2026-11-23 用户反馈「很多子页面右上角的那些按钮没有被改造，现在好像只有厦门页是对的，
 * 上滑时会有新版 miuix 的特性」。
 *
 * 问题根源：8.6.314 只把**左侧返回钮**换成了 GlassIconButton，右侧 actions 一直是调用方
 * 各自写的裸 `IconButton` —— 于是滚动时返回钮会跟着顶栏 band 一起浮出玻璃质感，
 * 右侧按钮却始终是一块透明区域里的图标，两边的材质演进不同步。
 *
 * 这里统一封装：外页面只需要
 * ```
 * actions = { MgGlassTopBarAction(MgaideIcons.SettingsOutline, "设置") { ... } }
 * ```
 * 不必再自己套 GlassIconButton、也不用手动对齐尺寸/图标大小。
 *
 * 图标尺寸默认 22dp，按**图标集**区分（2026-12-02 用户「根据刚刚修改厦门页右上角图标
 * 素材按钮的大小经验，修改以下页面的右上角按钮」后的口径）：
 *  - 传玻璃图标集 `MgaideIcons.Glass.*` → 必须显式传 [iconSize] 28dp。
 *    玻璃图标按 28dp 网格绘制，缩到 22dp 会显小显钝，也会比左侧返回钮小一圈。
 *  - 传普通 `MiuixIcons.*`（24dp 网格）→ 保持默认 22dp，44dp 胶囊里留白正好。
 *
 * 之所以不做成「自动按图标集判断」：`ImageVector` 里读不到它来自哪个图标集，
 * 只能靠调用方声明，所以这里保留显式参数。
 */
@Composable
fun MgGlassTopBarAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    iconSize: androidx.compose.ui.unit.Dp = 22.dp,
    onClick: () -> Unit,
) {
    GlassIconButton(
        onClick = onClick,
        modifier = modifier,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * 子页面顶栏的玻璃 band 画刷。
 *
 * 与首页工具页 / 我的页同源：`GlassTopAppBarDefaults.bandBrush(surface)` + `BandOverhang`，
 * 保证「滚动才浮出的那条渐变」在所有页面是同一档浓度。
 *
 * 必须是 @Composable（要读 MiuixTheme），但不能再套 remember：bandBrush 本身只是
 * 造一个 TopAppBarBandBrush，包 remember 反而会被编译器判成「在非组合上下文调用组合函数」。
 *
 * ⚠️ 返回类型必须是 `Brush`：[GlassTopAppBarDefaults.bandBrush] 返回的 `TopAppBarBandBrush`
 * 是库内部类型，这里返回类型写死它会让调用方拿不到（库没有把它导出）。
 *
 * ── 为什么关闭态不能换成 SolidColor（2026-12-13 用户「顶栏的降级不太对，从渐进式淡化模糊
 * 改成渐进式淡化遮罩就行了」）──
 * miuix 的 `GlassTopAppBar` 内部对 bandBrush 做了 `instanceof TopAppBarBandBrush` 判断：
 *  · 是  → 包成 `TopAppBarFadeBrush`，画一条**向上淡出的渐进式遮罩**；
 *  · 否  → 直接 `drawRect` 一块硬边实色（上一版降级成 SolidColor 就是这样，顶栏变成硬边带）。
 * 所以关闭态必须**保留 `TopAppBarBandBrush` 类型**，渐进淡化的形态才在。
 *
 * 但那条带子的不透明度序列是库内固定的，底端最大只到 0.9 —— 开着材质时底下还有玻璃补足，
 * 关掉后单靠它会漏出 10% 的内容。剩余部分由 [topBarFallbackMaskModifier] 用一层同形状、
 * 底端到 100% 的实色遮罩补齐（见该函数注释）。
 */
@Composable
internal fun rememberGlassBandBrush(): Brush {
    val surface = MiuixTheme.colorScheme.surface
    // 开关关闭时也返回 TopAppBarBandBrush：保住 miuix 的渐进淡化路径。
    return GlassTopAppBarDefaults.bandBrush(surface)
}

/**
 * 关闭高级材质时，顶栏**实色渐进遮罩**的 Modifier。
 *
 * miuix 自带的那条渐进带底端只到 90% 不透明，关闭态没有玻璃垫底，会漏 10% 内容。
 * 这里在顶栏内容**后面**再画一层「顶部实色 → 向下透明」的遮罩，把漏掉的部分补齐：
 *  - 上端 100% surface（标题区完全遮住后面的内容）；
 *  - 向下渐变到透明（与 miuix 带子的淡出方向一致，两条渐变叠加后仍是渐进的）。
 *
 * 画在内容后面（drawBehind），标题/按钮仍画在其上；不影响布局测量。
 * 开启高级材质时返回 [Modifier]（空），不画。
 */
@Composable
internal fun topBarFallbackMaskModifier(): Modifier {
    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    if (advancedMaterial) return Modifier
    val surface = MiuixTheme.colorScheme.surface
    return Modifier.drawBehind {
        drawRect(
            brush = Brush.verticalGradient(
                0f to surface,
                1f to surface.copy(alpha = 0f)
            )
        )
    }
}

/**
 * 子页面顶栏模糊状态计算
 */
/**
 * 子页面顶栏模糊状态计算
 */
@Composable
internal fun rememberBlurState(
    enableBlur: Boolean,
    listState: LazyListState?
): Triple<Boolean, Color, top.yukonga.miuix.kmp.blur.BlurColors> =
    rememberBlurStateCore(enableBlur, listState != null)

/**
 * 正文是**普通可滚动容器**（`Modifier.verticalScroll`）时的版本。
 *
 * 2026-11-29 用户「使用常识测试页的折叠标题不会折叠，而且上滑列表也没看见顶部的
 * 渐进式淡化模糊」：
 * 旧版只认 LazyListState —— 测验页正文是 `verticalScroll`，传不进 listState，
 * 于是 `blurActive` 恒为 false，顶栏既不模糊也不折叠。
 * 这里放开判定：只要调用方给了 ScrollState（哪怕是 null，代表「我自己兜底」），
 * 就认为有滚动源可采样。
 */
@Composable
internal fun rememberBlurState(
    enableBlur: Boolean,
    scrollState: androidx.compose.foundation.ScrollState?
): Triple<Boolean, Color, top.yukonga.miuix.kmp.blur.BlurColors> =
    rememberBlurStateCore(enableBlur, scrollState != null)

@Composable
private fun rememberBlurStateCore(
    enableBlur: Boolean,
    hasScrollSource: Boolean,
): Triple<Boolean, Color, top.yukonga.miuix.kmp.blur.BlurColors> {
    val backgroundColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface)

    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    val blurActive = advancedMaterial && enableBlur && hasScrollSource
    // 常驻模糊: 顶栏始终保持半透明模糊, 不依赖滚动状态
    val blendAlpha = if (blurActive) 0.7f else 1f
    // 模糊激活时顶栏背景透明(让textureBlur透出), 否则用不透明背景色
    val topBarColor = if (blurActive) Color.Transparent else backgroundColor

    // 顶栏压色口径不变（surface 基准 + 原来的饱和度），只是集中到 helper
    val topAppBarColors = surfaceGlassBlurColors(blendAlpha, saturation = 1.2f)

    return Triple(blurActive, topBarColor, topAppBarColors)
}

/**
 * 列表型子页面 — 统一封装（顶栏模糊 + MiuixIndication 按压反馈 + 合适顶距 + overScroll + 双击回顶）
 *
 * 适用于以 LazyColumn 卡片列表为主的子页面。
 *
 * @param title 顶栏标题（同时作为大标题）
 * @param onBack 返回回调
 * @param showTopBar 是否显示顶栏（顶栏含返回键与标题；false 时用状态栏高度补内容顶距，
 *        用于快捷方式直达这类没有上一页的顶层页面）
 * @param showLargeTitle 是否显示折叠大标题
 * @param enableBlur 是否启用顶栏动态模糊
 * @param actions 顶栏右侧操作按钮
 * @param topBarBottomContent 顶栏底部内容（如 TabRow），随标题折叠上移
 * @param bottomBarContent 底部栏内容
 * @param fixedHeaderContent 内容区顶部固定内容（不随列表滚动）
 * @param floatingBottomContent 悬浮底栏内容（与内容 Box 同级渲染，可安全使用传入的 backdrop 做高斯模糊；
 *        参数为页面 backdrop 与底栏模糊色，未开启高级材质/不支持模糊时均为 null）。
 *        调用方用 `Modifier.align(Alignment.BottomCenter)` 定位即可，层级无需自己加 zIndex（内部已抬到 2f，
 *        高于内容盒的 1f；否则底栏可见但点不到——zIndex 同时决定命中测试顺序）
 * @param bottomContentPadding 底部 padding 覆盖
 * @param content LazyColumn 内容
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MgListPage(
    title: String,
    onBack: () -> Unit,
    showTopBar: Boolean = true,
    showLargeTitle: Boolean = true,
    enableBlur: Boolean = true,
    /** 外部提供的采样背板（见 [MgContentPage.backdropOverride]）。null = 内部自建。 */
    backdropOverride: top.yukonga.miuix.kmp.blur.LayerBackdrop? = null,
    // 隐藏顶栏返回按钮、保留标题（2026-11-06 小镇助手快捷方式进入：系统返回/手势
    // 已由页面 BackHandler 接管 finish()，左上角不再放返回键）
    hideBackButton: Boolean = false,
    /**
     * 顶栏左侧导航区的自定义内容（2026-12-12 分类页长按编辑态「关闭按钮显示在左侧替换掉返回按钮」）。
     * 非 null 时**替换**默认的返回键；null = 走原逻辑（返回键，或 [hideBackButton] 时留空）。
     */
    navigationIcon: (@Composable () -> Unit)? = null,
    /**
     * 编辑态下替换左侧导航区的内容，与常态之间**交叉淡入**（2026-12-12 用户「顶栏的标题和
     * 图标的切换要加入渐变动画，不要生硬切」）。非 null 时按 [editing] 分两态：
     * 常态画默认返回键（或 [navigationIcon]），编辑态画这一份。
     */
    editingNavigationIcon: (@Composable () -> Unit)? = null,
    /** 同 [editingNavigationIcon]：编辑态下替换右侧操作区。 */
    editingActions: (@Composable RowScope.() -> Unit)? = null,
    /** 当前是否处于编辑态（仅当上面两个 editing 槽位非 null 时有意义）。 */
    editing: Boolean = false,
    actions: (@Composable RowScope.() -> Unit)? = null,
    topBarBottomContent: (@Composable () -> Unit)? = null,
    bottomBarContent: (@Composable () -> Unit)? = null,
    fixedHeaderContent: (@Composable () -> Unit)? = null,
    pinnedContent: (@Composable BoxScope.() -> Unit)? = null,
    /**
     * pinnedContent 是否忽略输入法避让（2026-12-16 用户「居于底部的没有密码会被顶上去，
     * 页面底部不该顶上去」）：true 时固定层不随 IME 上移，恒贴物理屏底；列表仍照常 imePadding。
     */
    pinnedContentIgnoresIme: Boolean = false,
    floatingBottomContent: (@Composable BoxScope.(LayerBackdrop?, BlurColors?) -> Unit)? = null,
    bottomContentPadding: Dp? = null,
    itemSpacing: Dp = 12.dp,
    /**
     * 顶栏**内容层**的额外 Modifier（2026-12-02）。
     *
     * 唯一用途是「进搜索态时原顶栏退场」：调用方挂
     * `Modifier.glassSearchBarTransition(isSearching) { alpha }`（缩放 0.9 + 50px 模糊 + 淡出），
     * 与首页顶栏同一条动画。挂 `contentModifier` 而不是整条顶栏，是为了让顶栏背景 band
     * 不跟着缩放（首页注释里点过：缩放整条会像抽搐）。
     */
    topBarContentModifier: Modifier = Modifier,
    /**
     * 标题切换的交叉淡入开关（2026-12-12 用户「标题和图标的切换要加入渐变动画，不要生硬切」）。
     *
     * miuix 的 GlassTopAppBar 只对「大标题 ↔ 小标题」做动画，`title` 这个 String 一变就是
     * 硬切。这里非 null 时按它做 key：值一变，标题先淡出（150ms）再淡入（200ms），
     * 期间顶栏背景 band 不参与动画（只动 `titleAlpha`），不会出现两条 band 叠加变深。
     */
    titleCrossfadeKey: Any? = null,
    /**
     * 内容区（LazyColumn 那一层）的额外 Modifier（2026-12-02）。
     *
     * 用途同上：挂 `graphicsLayer { alpha = …; translationY = -40dp * … }`，
     * 让列表在搜索浮层落下时上移 + 淡出，与首页内容区同一条 220ms 缓出路径。
     *
     * 应用位置在 `layerBackdrop` **之后** —— 采样背板录到的才是已经位移/淡化过的实时画面，
     * 顶栏磨砂不会采到一张「没动过」的旧图（首页同一处也是这个顺序）。
     */
    contentTransitionModifier: Modifier = Modifier,
    /**
     * 盖在列表内容之上、顶栏与悬浮底栏之下的覆盖层（2026-12-22）。
     *
     * 层级 1.5f：高于内容盒（1f），低于 floatingBottomContent（2f）。
     * ⚠️ 它会压住列表里的所有内容（卡片 / 头像等），只适合「整体遮罩」；
     * 「我的」页编辑态压暗**不要**用它（会把卡片网格一起压暗，与 MGAide 不符），
     * 请改用 [contentUnderlay]。
     */
    contentOverlay: (@Composable () -> Unit)? = null,
    /**
     * 垫在列表内容**之下**、页面底色之上的衬层（2026-12-22）。
     *
     * 用途：「我的」页小部件编辑态的背景压暗（MGAide MineScreen `editDim` 同口径）——
     * MGAide 的压暗层是 LazyColumn 的**前一个兄弟节点**，只盖「页面底色 + 头图」，
     * 头像 / 顶栏 / 卡片面板 / 网格都画在它上面，颜色不变。
     * 这里对应：层级 0.5f，低于内容盒（1f），高于 Scaffold 的 containerColor。
     */
    contentUnderlay: (@Composable () -> Unit)? = null,
    /**
     * 挂在 LazyColumn 的 `drawWithContent` 上的额外绘制（2026-12-22）。
     *
     * 用途：「我的」页小部件拖动光晕的遮罩快照（MGAide MineScreen `glowLayer.record` 同位置）——
     * 拖动期间把**整页列表内容**录进一张 graphicsLayer，光晕浮层再用它的 alpha 当遮罩，
     * 光只落在已绘制的内容像素上（卡片之间的空隙不上光）。
     * 回调在 [ContentDrawScope] 内执行，必须自己调 `drawContent()`。
     */
    contentDrawWith: (androidx.compose.ui.graphics.drawscope.ContentDrawScope.() -> Unit)? = null,
    content: LazyListScope.() -> Unit
) {
    val listState = rememberLazyListState()
    // 2026-11-25 用户要求「不上滑时那些tab不显示阴影，上滑才淡入显示阴影」：
    // 把本页的列表状态透给 stickyGlassTabRow，让它自己判断「有没有上滑」，
    // 页面侧不用再各自持有/回传一份 LazyListState。
    androidx.compose.runtime.CompositionLocalProvider(
        com.sennagiapp.mgaide.ui.components.LocalLazyListStateProbe provides listState,
    ) {
        MgListPageBody(
            listState = listState,
            title = title,
            onBack = onBack,
            showTopBar = showTopBar,
            showLargeTitle = showLargeTitle,
            enableBlur = enableBlur,
            backdropOverride = backdropOverride,
            hideBackButton = hideBackButton,
            navigationIcon = navigationIcon,
            editingNavigationIcon = editingNavigationIcon,
            editingActions = editingActions,
            editing = editing,
            actions = actions,
            topBarBottomContent = topBarBottomContent,
            bottomBarContent = bottomBarContent,
            fixedHeaderContent = fixedHeaderContent,
            pinnedContent = pinnedContent,
            pinnedContentIgnoresIme = pinnedContentIgnoresIme,
            floatingBottomContent = floatingBottomContent,
            bottomContentPadding = bottomContentPadding,
            itemSpacing = itemSpacing,
            topBarContentModifier = topBarContentModifier,
            titleCrossfadeKey = titleCrossfadeKey,
            contentTransitionModifier = contentTransitionModifier,
            contentOverlay = contentOverlay,
            contentUnderlay = contentUnderlay,
            contentDrawWith = contentDrawWith,
            content = content,
        )
    }
}

@Composable
private fun MgListPageBody(
    listState: androidx.compose.foundation.lazy.LazyListState,
    title: String,
    onBack: () -> Unit,
    showTopBar: Boolean = true,
    showLargeTitle: Boolean = true,
    enableBlur: Boolean = true,
    backdropOverride: top.yukonga.miuix.kmp.blur.LayerBackdrop? = null,
    hideBackButton: Boolean = false,
    navigationIcon: (@Composable () -> Unit)? = null,
    /**
     * 编辑态下替换左侧导航区的内容，与常态之间**交叉淡入**（2026-12-12 用户「顶栏的标题和
     * 图标的切换要加入渐变动画，不要生硬切」）。非 null 时按 [editing] 分两态：
     * 常态画默认返回键（或 [navigationIcon]），编辑态画这一份。
     */
    editingNavigationIcon: (@Composable () -> Unit)? = null,
    /** 同 [editingNavigationIcon]：编辑态下替换右侧操作区。 */
    editingActions: (@Composable RowScope.() -> Unit)? = null,
    /** 当前是否处于编辑态（仅当上面两个 editing 槽位非 null 时有意义）。 */
    editing: Boolean = false,
    actions: (@Composable RowScope.() -> Unit)? = null,
    topBarBottomContent: (@Composable () -> Unit)? = null,
    bottomBarContent: (@Composable () -> Unit)? = null,
    fixedHeaderContent: (@Composable () -> Unit)? = null,
    pinnedContent: (@Composable BoxScope.() -> Unit)? = null,
    pinnedContentIgnoresIme: Boolean = false,
    floatingBottomContent: (@Composable BoxScope.(LayerBackdrop?, BlurColors?) -> Unit)? = null,
    bottomContentPadding: Dp? = null,
    itemSpacing: Dp = 12.dp,
    topBarContentModifier: Modifier = Modifier,
    titleCrossfadeKey: Any? = null,
    contentTransitionModifier: Modifier = Modifier,
    contentOverlay: (@Composable () -> Unit)? = null,
    contentUnderlay: (@Composable () -> Unit)? = null,
    contentDrawWith: (androidx.compose.ui.graphics.drawscope.ContentDrawScope.() -> Unit)? = null,
    content: LazyListScope.() -> Unit
) {
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // 无顶栏时不消费 Scaffold 的 top inset，需要自己补状态栏高度（外层 stableStatusBarTop 只是隐藏补偿）
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()
    // 顶栏折叠进度：0 = 大标题完全展开，1 = 完全收拢（tab 已吸顶到位）。
    // 2026-11-27 用户口径「只有吸顶的被折叠上去之后才要模糊」——
    // stickyGlassTabRow 读它决定是否开磨砂（见 LocalTopBarCollapseProgress）。
    val collapseProgressState = remember(scrollBehavior) {
        androidx.compose.runtime.derivedStateOf {
            val st = scrollBehavior.state
            val limit = st.heightOffsetLimit
            if (limit == 0f) {
                // 不可折叠（小标题页）：tab 一进顶栏就算吸附完成
                if (st.heightOffset < -1f) 1f else 0f
            } else {
                (st.heightOffset / limit).coerceIn(0f, 1f)
            }
        }
    }

    // 2026-12-05 用户口径（大屏左栏形态的标题行为）：
    // ① 「大屏时的折叠标题不需要展示未折叠态，全部折叠到顶部即可」——
    //    大屏（rail 形态）下大标题直接不展示展开态，恒为折叠后的紧凑条；
    // ② 「可折叠左侧栏上到顶部后（折叠成药丸），折叠的标题就不用显示了，直接淡化消失，
    //    用户把它点回左侧栏时顶栏标题才需要重新出现」——
    //    标题 alpha 直接从让位 inset / 侧栏占宽连续推导，与 rail morph 共用同一条曲线，
    //    不另开动画（alpha 与 rail morph 共用同一展开度）。
    // 工具页子页面 / 手机形态：左栏不在位（LocalRailTitleFollow = false），标题恒显、行为不变。
    val railState = LocalRailState.current
    // 2026-12-13 用户「手机的横屏从我的页进去的页面会不显示折叠后的标题」：
    // 原判据只看窗口宽 ≥ 600dp —— 手机横屏命中，但它没有左栏、progress 恒 0，标题 alpha 恒 0。
    // 改为「左栏在位的大屏」（短边 ≥ 600dp），与 NavGraph.railMounted 同口径。
    val isRailWideUi = railState != null && rememberIsWideUi()
    val railTitleFollow = isRailWideUi && LocalRailTitleFollow.current
    val topBarTitleAlpha: () -> Float = if (railTitleFollow) {
        // 8.6.635 item 8：竖屏悬浮化后 LocalRailContentInset 竖屏恒 0（不再承载 morph 值），
        // 标题 alpha 直读 railState.progress —— 横屏（inset = footprint × progress）语义等价。
        { (railState?.progress ?: 0f).coerceIn(0f, 1f) }
    } else {
        { 1f }
    }

    // 标题交叉淡入（[MgListPage.titleCrossfadeKey]，2026-12-12 用户「长按进入选择态时的标题
    // 变化并没有实现渐变，现在是纯闪烁」+「选择数量有变化时不用渐变，只需要 0 帧变数字」）：
    //
    // 根因：上一版用单条标题「先淡到 0 → 换字 → 再淡回 1」，中间那一瞬全透明，看着就是闪。
    // 真正的交叉渐变需要新旧两条标题**同时在场**，所以这里把整条顶栏包进 AnimatedContent，
    // 让旧实例淡出的同时新实例淡入。
    //
    // · 动画只认「常态 ↔ 编辑态」这一下切换（[stage] 两值）；已选择数量变化时 [stage] 不变，
    //   当前实例直接重组换字 —— 0 帧换数字，不播动画。
    // · 两条顶栏叠加时 band（滚动才浮出的那条渐变背景）会叠深，所以**退场实例不画背景**
    //   （backgroundAlpha = 0），只留标题与按钮在淡出；背景始终只有进入实例那一条。
    // · 退场实例必须显示**旧标题**，否则淡出的已经是新字、看不出交叉 → 用 [stageTitle] 记住
    //   每个 stage 对应的标题文字。
    // · 未启用（key 为 null）的页面完全不进这条分支，行为与之前逐字节一致。
    val crossfadeEnabled = titleCrossfadeKey != null
    val editingStage = editing
    // 每个 stage 对应的标题快照（key = stage，常态 false / 编辑态 true）。
    //
    // 为什么不直接在 AnimatedContent 里读外层 title：交叉淡入进行中父作用域会持续重组，
    // 退场实例若读「当前 title」，数字一变它也会跟着跳成新字 —— 旧的还没淡走就换成新的。
    // 所以这里按 stage 各存一份：退场实例永远拿它自己那个 stage 的最后一版标题。
    // 当前 stage 的那份每次组合都刷新（数量变化 0 帧换字）；
    // 另一个 stage 的那份只在它还是「当前」时更新，切换后就冻结，正是退场要用的旧字。
    val stageTitles = remember { androidx.compose.runtime.mutableStateMapOf<Boolean, String>() }
    stageTitles[editingStage] = title
    // 组合期直接写 ordinary Map 不触发重组；用 snapshot map 保证退场实例能读到稳定值
    val titleForStage: (Boolean) -> String = { stage -> stageTitles[stage] ?: title }

    val backgroundColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface)
    val internalBackdrop = if (enableBlur) rememberLayerBackdrop(backgroundColor = backgroundColor) else null
    // 高级材质关闭时整页不给采样源：顶栏 / 悬浮底栏 / 页内下拉菜单 / 全局弹窗背板
    // 都从这一个值取，置空后它们各自回落到实色实现
    // （2026-12-13 用户「高级材质关闭后的垫底实色材质没做，很多控件直接透明了」）。
    val backdrop = (backdropOverride ?: internalBackdrop)
        .takeIf { LocalAdvancedMaterialEnabled.current }
    // 顶栏换成 GlassTopAppBar 后，只有 blurActive 还有用（决定 layerBackdrop 与
    // 悬浮底栏的模糊色）；顶栏自身的压色/背景色改由玻璃材质负责，不再需要
    // topBarColor / topAppBarColors，故只取第一项。
    val blurActive = rememberBlurState(enableBlur, listState).first

    // 把背板发布到全局（见 currentSecondaryPageBackdrop 的注释）：
    // 页面里的弹窗写在模板闭合之后，CompositionLocal 已出作用域，只能靠这条全局引用。
    // 弹窗经根 Scaffold 的 popup 槽渲染，与本 Box 是兄弟关系，不会自采样。
    //
    // ⚠️ 这里必须是**组合期间直接写**，不能用 SideEffect。
    // SideEffect 在应用阶段（首帧绘制前）才跑，而页面里的弹窗往往和模板在同一次组合里
    // 就把 show 置为 true —— 弹窗那次组合读到的是还没写入的 null，于是退成不透明面板。
    // 直接在组合期赋值，后组合的弹窗读到的就是新值（写 MutableState 本身不会反向触发
    // 本函数重组，因为这里只写不读）。
    currentSecondaryPageBackdrop.value = backdrop
    androidx.compose.runtime.DisposableEffect(backdrop) {
        onDispose {
            if (currentSecondaryPageBackdrop.value === backdrop) {
                currentSecondaryPageBackdrop.value = null
            }
        }
    }

    val topBarTapModifier = Modifier.pointerInput(Unit) {
        detectTapGestures(
            onTap = { },
            onDoubleTap = { scope.launch { listState.animateScrollToItem(0) } }
        )
    }

    CompositionLocalProvider(
        LocalIndication provides MiuixIndication(MiuixTheme.colorScheme.onBackground),
        // 折叠进度：供 stickyGlassTabRow 判断「是否已吸顶收拢」→ 决定是否开磨砂
        // （2026-11-27 用户口径：只有吸顶折叠之后才要模糊）
        com.sennagiapp.mgaide.ui.components.LocalTopBarCollapseProgress provides
            collapseProgressState,
        // ⚠️ 必须透出页面背板（2026-11-27 用户「没变化」的根因）：
        // 顶栏槽位里的玻璃 tab 靠这个 CompositionLocal 拿采样源。此前 MgListPage
        // **从未提供**它（只有 MgContentPage 提供），顶栏 tab 读到的永远是 null →
        // 退回「只画页面底色」的兜底背板 → 采到一片纯色 → 看起来就是实色，没有磨砂。
        // 安全性：顶栏（Scaffold 的 topBar 槽）与内容 Box（backdrop 的 layerBackdrop 挂载处）
        // 是兄弟节点，tab 不在背板录制子树内，不会自采样。
        LocalSecondaryPageBackdrop provides backdrop,
    ) {
        Scaffold(
            containerColor = backgroundColor,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (!showTopBar) {
                    // 顶层直达页：不画顶栏（无返回键/标题），顶距由 contentPadding 用状态栏高度补齐
                } else {
                    // 2026-11-23 用户要求「把所有子页面的顶栏都换成 miuix 的新顶栏」：
                    // 统一换成 miuix 0.9.5 的 GlassTopAppBar（与首页工具页 / 我的页同一套）。
                    //
                    // 与旧 TopAppBar/SmallTopAppBar 的差别：
                    // ① 顶栏本身不再是整块磨砂面板，而是「滚动才浮出的 band 渐变」；
                    //    返回/操作按钮各是一颗独立玻璃胶囊。
                    // ② 大标题折叠时做景深模糊（TitleBlurRadius 8dp）。
                    // ③ 大/小标题两档合并成一个组件，靠 expandable 区分 —— 旧代码在这里
                    //    分叉成 TopAppBar / SmallTopAppBar 两个分支，逻辑重复且容易改漏一边。
                    //
                    // backdrop 用本页的采样背板（listState 为空或没开高级材质时为 null，
                    // 组件内部会自行回落纯色，不需要外面再判一次）。
                    //
                    // [drawTopBar] 画一条顶栏；[forStage] = 这条顶栏对应的 stage（常态 / 编辑态），
                    // [isOutgoing] = 它是 AnimatedContent 里正在退场的那条（用旧标题、不画背景，
                    // 见上方「标题交叉淡入」注释）。槽位内容按 [forStage] 固定，
                    // 这样新旧两条各自画自己那一侧的按钮，才是真正的交叉。
                    val drawTopBar: @Composable (forStage: Boolean, isOutgoing: Boolean) -> Unit = { forStage, isOutgoing ->
                    val slotEditing = if (crossfadeEnabled) forStage else editing
                    // 标题按 stage 取：退场实例拿旧 stage 的标题，进场实例拿当前的
                    val stageTitle = if (crossfadeEnabled) titleForStage(forStage) else title
                    GlassTopAppBar(
                        title = stageTitle,
                        // 内容是否滚下去（齐指南第 5.4）：阈值 -1f 而非 0f，并叠加 overscrollOffset，
                        // 否则回弹抖边会闪、短页上拉越界时材质不浮起。
                        isContentScrolled = rememberIsContentScrolled(listState, scrollBehavior),
                        largeTitle = stageTitle,
                        // showLargeTitle = false 即「小标题栏」：不折叠、恒定紧凑条。
                        // 2026-12-05 大屏（rail 形态）下统一折叠到顶部：不展示未折叠大标题态。
                        expandable = showLargeTitle && !isRailWideUi,
                        backdrop = backdrop,
                        scrollBehavior = scrollBehavior,
                        progressiveBlur = LocalAdvancedMaterialEnabled.current,
                        bandBrush = rememberGlassBandBrush(),
                        bandOverhang = GlassTopAppBarDefaults.BandOverhang,
                        // 标题随左栏 morph 连续淡入淡出（rail 展开显、折叠成顶部药丸隐）。
                        titleAlpha = topBarTitleAlpha,
                        // 关掉横向避让：miuix 会把挖孔(displayCutout)横向 insets 加给整条顶栏，
                        // 横屏时返回键+标题被推出大半屏宽；状态栏顶距由组件内部无条件补齐。
                        defaultWindowInsetsPadding = false,
                        // 2026-11-25 整体架构（用户「换成整体架构，不要左右分的」）：
                        // 顶栏**画布保持整屏**（它自带的 band / progressiveBlur 因此横跨整屏，
                        // 铺到左侧栏下面也采得到内容），只用内容层左内边距把标题让开侧栏。
                        contentModifier = Modifier
                            .then(topBarFallbackMaskModifier())
                            .padding(start = LocalRailContentInset.current)
                            // 调用方的顶栏退场动画（搜索态缩放 + 模糊 + 淡出）。
                            // 放在 padding 之后：动画只做绘制变换，不改测量，顺序无副作用。
                            .then(topBarContentModifier),
                        navigationIcon = {
                            // 常态导航区：自定义优先，其次按 hideBackButton 决定留空还是默认返回键
                            val normalNav: @Composable () -> Unit = navigationIcon
                                ?: if (hideBackButton) {
                                    { Box(modifier = Modifier) }
                                } else {
                                    {
                                        GlassBackButton(
                                            modifier = Modifier.then(topBarTapModifier),
                                            onClick = { onBack() },
                                        )
                                    }
                                }
                            val editingNav = editingNavigationIcon
                            if (editingNav != null) {
                                MgTopBarEditCrossfade(
                                    editMode = slotEditing,
                                    // 这一处槽位里恒只有一个按钮，间距保持默认 0
                                    normal = { normalNav() },
                                    editing = { editingNav() },
                                )
                            } else {
                                normalNav()
                            }
                        },
                        actions = if (editingActions != null) {
                            // 编辑态切换：常态 actions 与编辑态 actions 交叉淡入。
                            // 间距传给交叉淡入组件**内部**的 Row —— 外层这个 Row 只看得到
                            // 组件这一个节点，spacedBy 对它无效（2026-12-13「搜索和排序重叠」的根因）。
                            {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    MgTopBarEditCrossfade(
                                        editMode = slotEditing,
                                        itemSpacing = 10.dp,
                                        normal = { actions?.invoke(this) },
                                        editing = { editingActions(this) },
                                    )
                                }
                            }
                        } else if (actions != null) {
                            {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    actions()
                                }
                            }
                        } else {
                            { Box(modifier = Modifier) }
                        },
                        // 退场实例不画背景 band（否则与新实例叠深），也不画 bottomContent（tab 等），
                        // 它只负责把旧标题、旧按钮淡出去。
                        backgroundAlpha = { if (isOutgoing) 0f else 1f },
                        // 2026-12-14：标出「这是顶栏槽位」+ 透出顶栏自己的 isContentScrolled，
                        // 让槽位内的玻璃 tab 上滑时淡入 miuix 阴影（见 GlassTabs 的 LocalTabTopBarScrolled）。
                        bottomContent = {
                            if (!isOutgoing) {
                                androidx.compose.runtime.CompositionLocalProvider(
                                    com.sennagiapp.mgaide.ui.components.LocalTabTopBarScrolled provides
                                        rememberIsContentScrolled(listState, scrollBehavior),
                                ) {
                                    topBarBottomContent?.invoke()
                                }
                            }
                        },
                    )
                    }
                    if (crossfadeEnabled) {
                        androidx.compose.animation.AnimatedContent(
                            targetState = editingStage,
                            transitionSpec = {
                                androidx.compose.animation.fadeIn(
                                    androidx.compose.animation.core.tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                                ) togetherWith androidx.compose.animation.fadeOut(
                                    androidx.compose.animation.core.tween(180, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                                ) using SizeTransform(clip = false)
                            },
                            label = "topBarStageCrossfade",
                        ) { stage ->
                            // 当前 target 那条是进场实例；其余是正在退场的旧实例
                            drawTopBar(stage, stage != editingStage)
                        }
                    } else {
                        drawTopBar(editing, false)
                    }
                }
            },
            bottomBar = {
                if (floatingBottomContent == null) bottomBarContent?.invoke()
            }
        ) { innerPadding ->
            val density = LocalDensity.current
            var fixedHeaderHeight by remember { mutableStateOf(0.dp) }
            // 悬浮底栏模糊色：与顶栏同一口径（以页面 surface 色做 SrcOver 半透明），
            // 保证底栏和页面同色系。原来走白玻璃（White@0.8 Screen + saturation 1.2），
            // 叠在彩色/深色主题上会发白提亮（2026-11-02 用户口径：底栏偏白）
            val bottomBlurColors = if (blurActive) BlurDefaults.blurColors(
                blendColors = listOf(
                    BlendColorEntry(backgroundColor.copy(alpha = 0.7f), BlurBlendMode.SrcOver)
                ),
                brightness = 0f,
                contrast = 1f,
                saturation = 1f
            ) else null

            Box(modifier = Modifier.fillMaxSize()) {
                // layerBackdrop 挂在全屏 Box 上, 捕获 LazyColumn 全屏内容(含滚入 topBar 后方的列表项)
                // 不用 Modifier.padding 避让 topBar, 改用 LazyColumn.contentPadding, 让列表项能滚入 topBar 后方供模糊采样
                // 2026-12-16：imePadding 从外层挪到这层与悬浮底栏，pinnedContent(可单独忽略 IME) 不再被一起顶上去。
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .then(if (blurActive && backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                        .zIndex(1f)
                ) {
                    // 衬层：垫在 LazyColumn 之下、layerBackdrop 录制范围之内。
                    //
                    // 「我的」页编辑态压暗用它 —— 与 MGAide MineScreen 完全同构：
                    // MGAide 的「我的」页是一个裸 Box，四个兄弟节点按声明顺序叠放：
                    //   ① 底色 Box(background = containerColor)
                    //   ② 头图 Image
                    //   ③ 压暗层 (editDim × 0.20)
                    //   ④ LazyColumn（头像 / 胶囊 / 卡片网格）← 画在压暗层之上，颜色不变
                    //
                    // ⚠️ 必须放在**内容盒内部**（layerBackdrop 挂载点的子树里），不能做成
                    // 内容盒的兄弟节点：miuix 的 layerBackdrop 把内容盒包进独立 graphicsLayer
                    // 录制，同一父 Box 内 zIndex 低于它的兄弟节点会被这个合成层盖住，
                    // 真机实测 zIndex 0.5f 的纯色块完全不显示（关掉 enableBlur 才可见）。
                    // 放进内容盒里之后，它与 LazyColumn 是同一 graphicsLayer 下的兄弟，
                    // 声明顺序即层级，且顶栏模糊采到的也是压暗后的真实画面。
                    if (contentUnderlay != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(backgroundColor),
                        ) {
                            contentUnderlay()
                        }
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            // 2026-11-25 整体架构：列表内容让开侧栏（背景/背板仍整屏）。
                            .padding(start = LocalRailContentInset.current)
                            // 搜索态内容区上移 + 淡出（2026-12-02）。
                            // ⚠️ 必须在 layerBackdrop **之后**（下面那行的 then 在前面），
                            // 背板才录到位移/淡化后的实时画面。
                            .then(contentTransitionModifier)
                            .overScrollVertical()
                            .scrollEndHaptic()
                            // 折叠顶栏的连接只在**真的有可折叠大标题**时挂：
                            // 小标题栏（expandable = false）高度恒为 CollapsedHeight，
                            // 没有可折叠的高度，挂了只会把上滑手势全部吃掉、页面滑不动。
                            .then(
                                if (showTopBar && showLargeTitle) {
                                    Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                                } else {
                                    Modifier
                                }
                            )
                            .mouseWheelScroll(listState)
                            // 遮罩快照钩子（「我的」页拖动光晕）：与 MGAide 同位置 ——
                            // 挂在 LazyColumn 的 drawWithContent，录到的是整页列表内容。
                            .then(
                                contentDrawWith?.let { Modifier.drawWithContent(it) } ?: Modifier
                            ),
                        overscrollEffect = null,
                        contentPadding = PaddingValues(
                            top = (if (showTopBar) innerPadding.calculateTopPadding() else statusBarPadding) +
                                fixedHeaderHeight + SecondaryPageContentTopPadding,
                            bottom = bottomContentPadding
                                ?: if (bottomBarContent == null && floatingBottomContent == null) 24.dp + navBarPadding else 12.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(itemSpacing)
                    ) {
                        content()
                    }

                    // fixedHeaderContent 叠加在 topBar 下方(不随列表滚动)
                    if (fixedHeaderContent != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = innerPadding.calculateTopPadding())
                                .onSizeChanged { size ->
                                    fixedHeaderHeight = with(density) { size.height.toDp() }
                                }
                        ) {
                            fixedHeaderContent()
                        }
                    }

                    // 固定内容层：盖在列表上、不随列表滚动（大屏分栏页让左侧常驻、右侧独立滚动）。
                    // 只跳过顶栏与底栏高度，内容自己决定怎么排。
                    if (pinnedContent != null && !pinnedContentIgnoresIme) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    // 2026-12-05 用户「交易页的列表内容没做避让」：
                                    // 固定内容层（小镇助手大屏交易分栏）与列表同口径让开左栏
                                    start = LocalRailContentInset.current,
                                    top = if (showTopBar) {
                                        innerPadding.calculateTopPadding()
                                    } else {
                                        statusBarPadding
                                    },
                                    bottom = bottomContentPadding
                                        ?: if (bottomBarContent == null && floatingBottomContent == null) {
                                            24.dp + navBarPadding
                                        } else {
                                            12.dp
                                        }
                                )
                                .zIndex(1f)
                        ) {
                            pinnedContent()
                        }
                    }
                }

                // 内容覆盖层（zIndex 1.5f）：盖在列表上、压在悬浮底栏（2f）下。
                // 「我的」页编辑态压暗用它 —— 不能挂到 contentTransitionModifier 上，那是作用在
                // LazyColumn 本身的 alpha，会把卡片内容一起变透明，不是「压暗」。
                if (contentOverlay != null) {
                    Box(modifier = Modifier.fillMaxSize().zIndex(1.5f)) {
                        contentOverlay()
                    }
                }

                // 悬浮底栏必须与被采样的内容 Box 同级（兄弟），不能放进 layerBackdrop Box 内：
                // 子节点再对同一个 backdrop 做 textureBlur 会自引用采样 → libhwui.so 无限递归闪退。
                // 并且必须 zIndex 高于内容盒（内容盒是 1f）：Compose 的 zIndex 同时决定命中测试顺序，
                // 层级低于内容盒时底栏看得见却点不到（触摸被 LazyColumn 先接走）。
                // 外面套一层 fillMaxSize 透明 Box 只是为了抬层级，调用方的 align() 相对它仍等于全屏对齐。
                if (floatingBottomContent != null) {
                    Box(modifier = Modifier.fillMaxSize().imePadding().zIndex(2f)) {
                        floatingBottomContent(if (blurActive) backdrop else null, bottomBlurColors)
                    }
                }

                // 忽略 IME 的固定内容层（2026-12-16 用户「居于底部的没有密码会被顶上去，
                // 页面底部不该顶上去」）：挂在不吃 imePadding 的外层，键盘弹出时仍恒贴物理屏底。
                if (pinnedContent != null && pinnedContentIgnoresIme) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = LocalRailContentInset.current,
                                top = if (showTopBar) {
                                    innerPadding.calculateTopPadding()
                                } else {
                                    statusBarPadding
                                },
                                bottom = bottomContentPadding
                                    ?: if (bottomBarContent == null && floatingBottomContent == null) {
                                        24.dp + navBarPadding
                                    } else {
                                        12.dp
                                    }
                            )
                            .zIndex(1f)
                    ) {
                        pinnedContent()
                    }
                }
            }
        }
    }
}

/**
 * 自由内容型子页面 — 统一封装（顶栏模糊 + MiuixIndication 按压反馈 + overScroll + 双击回顶）
 *
 * 适用于内容为自定义布局（非纯 LazyColumn）的子页面。
 *
 * @param title 顶栏标题（同时作为大标题）
 * @param onBack 返回回调
 * @param showLargeTitle 是否显示折叠大标题
 * @param enableBlur 是否启用顶栏动态模糊
 * @param blurListState 用于计算模糊渐变的 LazyListState（传入则动态模糊，不传则不模糊）
 * @param actions 顶栏右侧操作按钮
 * @param topBarBottomContent 顶栏底部内容（如 TabRow），随标题折叠上移
 * @param bottomBarContent 底部栏内容
 * @param imeAware 输入栏类页面置 true（仅作标注，inset 消费在调用方）：底部 inset（IME ∪ 导航栏
 *        取最大）由调用方在 bottomBarContent **内部**消费——底栏背景铺到屏幕最底（含导航栏条带），
 *        内容整体垫高：
 *        `Box(背景铺满) { Divider; Column(Modifier.windowInsetsPadding(
 *        WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom))) { … } }`
 *        ⚠️ 两个反面教材（都踩过）：① inset 加在 Scaffold 根部 → 整页缩小、导航栏条带无人绘制 → 灰底；
 *        ② inset 套在 bottomBar 槽位外层 → 调用方模糊背景被抬起，导航栏条带露出未模糊基色 →
 *        输入栏底下"空一段"。底栏内部也不要再写 `imePadding()`。
 * @param content 内容区域
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MgContentPage(
    title: String,
    onBack: () -> Unit,
    showLargeTitle: Boolean = true,
    enableBlur: Boolean = true,
    blurListState: LazyListState? = null,
    /**
     * 正文是**普通可滚动容器**（`Modifier.verticalScroll`）时传这个。
     *
     * 2026-11-29 用户「使用常识测试页的折叠标题不会折叠，而且上滑列表也没看见顶部的
     * 渐进式淡化模糊」：测验页正文用的是 `verticalScroll`，没有 LazyListState，
     * 于是 [rememberBlurState] 判定 `blurActive = false` —— 顶栏不模糊，
     * `rememberIsContentScrolled` 也只看 LazyListState，永远 false → 大标题不折叠。
     * 传了它之后模糊与折叠判定都改用本状态。
     */
    scrollState: androidx.compose.foundation.ScrollState? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    topBarBottomContent: (@Composable () -> Unit)? = null,
    bottomBarContent: (@Composable () -> Unit)? = null,
    imeAware: Boolean = false,
    /**
     * 外部提供的采样背板（2026-11-27）。
     *
     * 场景：顶栏 `topBarBottomContent` 里的玻璃 tab 要采页面内容做磨砂。
     * 但 `LocalSecondaryPageBackdrop` 是在 Scaffold 的 **content lambda 内部** provide 的，
     * 与 topBar 是兄弟 → 顶栏里的 tab 读不到（永远 null）。
     * 所以允许调用方在**本函数之外**建一块 backdrop 传进来，本函数负责挂载，
     * 顶栏与内容都引用同一块 —— 与厦门页（XiamenActivity）同一套做法。
     *
     * 传 null 时保持原行为（内部自建）。
     */
    backdropOverride: top.yukonga.miuix.kmp.blur.LayerBackdrop? = null,
    /**
     * 顶栏内容层的退场动画（搜索态）：见 [MgListPage] 同名参数。
     * 相册页进搜索时整页浮层盖上来，原顶栏要淡出 + 缩放 + 模糊。
     */
    topBarContentModifier: Modifier = Modifier,
    /**
     * 内容区的退场动画（搜索态）：见 [MgListPage] 同名参数。
     * 这里作用在整页内容 Box 上（本模板正文不是单一 LazyColumn，内容形态由调用方决定）。
     */
    contentTransitionModifier: Modifier = Modifier,
    content: @Composable BoxScope.(PaddingValues, NestedScrollConnection) -> Unit
) {
    val scope = rememberCoroutineScope()
    val scrollBehavior = MiuixScrollBehavior()
    val nestedScrollConnection = scrollBehavior.nestedScrollConnection

    // ⚠️ 小标题栏（showLargeTitle = false）必须把折叠量钉成 0，否则页面滑不动。
    //
    // 旧实现用 SmallTopAppBar，它内部有 SideEffect 把 heightOffsetLimit / heightOffset
    // 都压成 0（源码注释 "Pin the bar"）。换成 GlassTopAppBar 后**没有这个行为** ——
    // 它压根不碰 nestedScrollConnection，而本函数仍把该连接交给调用方去挂
    // （见 content 的第二个参数）。不补这一手，小标题页的上滑会被当成"折叠大标题"
    // 全额吃掉，页面纹丝不动（样式详情页历史上踩过同一个坑）。
    //
    // 只在 showLargeTitle = false 时钉：大标题页需要真实的可折叠范围。
    if (!showLargeTitle) {
        SideEffect {
            val state = scrollBehavior.state
            if (state.heightOffsetLimit != 0f) state.heightOffsetLimit = 0f
            if (state.heightOffset != 0f) state.heightOffset = 0f
        }
    }

    val backgroundColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface)
    // 两种滚动源二选一：LazyColumn（blurListState）或普通 verticalScroll（scrollState）。
    // 任一个非空就说明本页有滚动内容可采样，模糊才有意义。
    val hasScrollSource = blurListState != null || scrollState != null
    val internalBackdrop = if (enableBlur && hasScrollSource) rememberLayerBackdrop(backgroundColor = backgroundColor) else null
    // 同 MgListPage：高级材质关闭时整页不给采样源，各控件回落实色
    val backdrop = (backdropOverride ?: internalBackdrop)
        .takeIf { LocalAdvancedMaterialEnabled.current }
    // 同 MgListPage：顶栏改玻璃后只需 blurActive（决定 layerBackdrop 是否挂载）。
    val blurActive = if (scrollState != null) {
        rememberBlurState(enableBlur, scrollState).first
    } else {
        rememberBlurState(enableBlur, blurListState).first
    }

    // 「内容是否已被滚下去」判定：普通滚动容器没有 canScrollBackward，
    // 直接看 value > 0（用 derivedStateOf 避免每帧重组）。阈值给 1px，
    // 与 isContentScrolledNow 里 `< -1f` 的口径一致，防止回弹抖动让顶栏闪。
    val scrolledByPlainScroll = remember(scrollState) {
        scrollState?.let { androidx.compose.runtime.derivedStateOf { it.value > 1 } }
    }
    val isContentScrolled = rememberIsContentScrolled(blurListState, scrollBehavior) ||
        (scrolledByPlainScroll?.value == true)

    // 同 MgListPageBody：大屏统一折叠到顶部 + 标题随左栏 morph 淡入淡出（2026-12-05）
    val railState = LocalRailState.current
    // 2026-12-13：判据同上，手机横屏不再误入（见 MgListPageBody 处注释）
    val isRailWideUi = railState != null && rememberIsWideUi()
    val railTitleFollow = isRailWideUi && LocalRailTitleFollow.current
    val topBarTitleAlpha: () -> Float = if (railTitleFollow) {
        // 8.6.635 item 8：竖屏悬浮化后 LocalRailContentInset 竖屏恒 0（不再承载 morph 值），
        // 标题 alpha 直读 railState.progress —— 横屏（inset = footprint × progress）语义等价。
        { (railState?.progress ?: 0f).coerceIn(0f, 1f) }
    } else {
        { 1f }
    }

    // 同 MgListPage：组合期直接发布背板，供模板闭合之后的弹窗使用。
    currentSecondaryPageBackdrop.value = backdrop
    androidx.compose.runtime.DisposableEffect(backdrop) {
        onDispose {
            if (currentSecondaryPageBackdrop.value === backdrop) {
                currentSecondaryPageBackdrop.value = null
            }
        }
    }

    val topBarTapModifier = Modifier.pointerInput(Unit) {
        detectTapGestures(
            onTap = { },
            onDoubleTap = {
                blurListState?.let { scope.launch { it.animateScrollToItem(0) } }
            }
        )
    }

    @Composable
    fun ContentWithScroll(paddingValues: PaddingValues, transitionModifier: Modifier = Modifier) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .overScrollVertical()
                .scrollEndHaptic()
        ) {
            // 搜索态内容区退场（上移 + 淡出）。放在最外层 Box 内部，
            // 只做绘制变换，不影响 content 的测量语义。
            Box(modifier = Modifier.fillMaxSize().then(transitionModifier)) {
                content(paddingValues, nestedScrollConnection)
            }
        }
    }

    CompositionLocalProvider(LocalIndication provides MiuixIndication(MiuixTheme.colorScheme.onBackground)) {
        Scaffold(
            containerColor = backgroundColor,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                // 同 MgListPage：统一换成 miuix 的 GlassTopAppBar，
                // 大/小标题两档合并成一个组件（旧代码在这里也分叉了 TopAppBar / SmallTopAppBar）。
                GlassTopAppBar(
                    title = title,
                    // 同 MgListPage：内容滚动判定见 rememberIsContentScrolled 的注释。
                    // 这里正文列表由调用方经 blurListState 传入（可为 null，只有滚动量兜底）。
                    isContentScrolled = isContentScrolled,
                    largeTitle = title,
                    // 同 MgListPage：大屏统一折叠到顶部 + 标题随左栏 morph 淡入淡出
                    expandable = showLargeTitle && !isRailWideUi,
                    backdrop = backdrop,
                    scrollBehavior = scrollBehavior,
                    progressiveBlur = LocalAdvancedMaterialEnabled.current,
                    bandBrush = rememberGlassBandBrush(),
                    bandOverhang = GlassTopAppBarDefaults.BandOverhang,
                    titleAlpha = topBarTitleAlpha,
                    // 同上：关掉横向挖孔避让，避免横屏时顶栏内容整体右移
                    defaultWindowInsetsPadding = false,
                    navigationIcon = {
                        GlassBackButton(
                            modifier = Modifier.then(topBarTapModifier),
                            onClick = { onBack() },
                        )
                    },
                    actions = if (actions != null) {
                        {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                actions()
                            }
                        }
                    } else {
                        { Box(modifier = Modifier) }
                    },
                    // 2026-12-14：标出「这是顶栏槽位」+ 透出顶栏自己的 isContentScrolled，
                    // 让槽位内的玻璃 tab 上滑时淡入 miuix 阴影。
                    bottomContent = {
                        androidx.compose.runtime.CompositionLocalProvider(
                            com.sennagiapp.mgaide.ui.components.LocalTabTopBarScrolled provides isContentScrolled,
                        ) {
                            topBarBottomContent?.invoke()
                        }
                    },
                    // 搜索态顶栏退场（与 MgListPage 同一套）。
                    // 2026-12-05 用户「三个页面没有做左侧栏未折叠时的避让」：
                    // 本模板（交换记录/卡面更替等 MgContentPage 页）顶栏此前没有侧栏避让，
                    // 大屏保留左栏的子页标题/返回键会压在左栏下面。补上让位 ——
                    // 不保留左栏的页面 inset 恒为 0，行为不变；bottomContent（tab 等）随
                    // contentModifier 一起让位，与 MgListPage 口径一致。
                    contentModifier = Modifier
                        .then(topBarFallbackMaskModifier())
                        .padding(start = LocalRailContentInset.current)
                        .then(topBarContentModifier),
                )
            },
            bottomBar = {
                // imeAware 页面的底栏：底部 inset（IME ∪ 系统导航栏，取最大值）由**调用方在
                // bottomBarContent 内部**消费——底栏背景要一直铺到屏幕最底（含导航栏条带），
                // 只有内容垫高。不能在这里给整个底栏套 windowInsetsPadding：调用方的模糊背景
                // 会被一起抬起，导航栏那条露出未模糊的页面基色 → 输入栏底下"空一段"（材质断层）。
                // 也不能把 inset 加在 Scaffold 根部：Scaffold 被整体缩小，导航栏那条无人绘制
                // → 露出灰底（两个坑都踩过）。调用方写法：
                //   Box(背景铺满) { Divider; Column(windowInsetsPadding(nav ∪ ime).only(Bottom)) { … } }
                bottomBarContent?.invoke()
            }
        ) { innerPadding ->
            // 把本页的采样背板经 CompositionLocal 透给内容：玻璃下拉菜单（GlassDropdownPreference）
            // 需要一个"不含弹层自身"的 backdrop 才能出正确的折射/模糊。
            // 官方 example 的做法是页面自建 rememberBlurBackdrop 再逐层传参；
            // 这里 MgListPage 内部已经有这块背板（挂在下面这个 Box 上），
            // 直接透出去比让 44 个调用页面各自再建一块更省，也不会出现两块背板坐标不一致。
            CompositionLocalProvider(LocalSecondaryPageBackdrop provides backdrop) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (blurActive && backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                        .zIndex(1f)
                ) {
                    ContentWithScroll(innerPadding, contentTransitionModifier)
                }
            }
        }
    }
}

/**
 * 子页面采样背板（[MgListPage] / [MgContentPage] 内部创建的那一块）。
 *
 * 用途：玻璃组件（尤其 `GlassDropdownPreference` 的下拉浮层）需要页面背板来采样身后的
 * 内容。miuix 官方注释明确写着 "The [backdrop] must exclude the popup host to avoid
 * self-sampling" —— 也就是说弹层本身不能录进背板里。`MgListPage` 的背板挂在内容 Box 上、
 * 浮层挂在根 Scaffold 上，两者是兄弟关系，正好满足这个前提。
 *
 * 页面没有开模糊（[MgListPage] 的 enableBlur = false）时这里是 null，
 * 玻璃下拉菜单会按 miuix 的兜底走不透明填充，不会画错。
 */
val LocalSecondaryPageBackdrop = androidx.compose.runtime.compositionLocalOf<LayerBackdrop?> { null }

/**
 * 最近一个 [MgListPage] / [MgContentPage] 的采样背板（全局可读）。
 *
 * 2026-11-23 用户反馈「新的弹窗我没有看到玻璃效果」时定位到的问题：
 *
 * [LocalSecondaryPageBackdrop] 是 CompositionLocal，作用域只到 `MgListPage` 的 content 内部。
 * 但页面里的弹窗**几乎都写在 `MgListPage { ... }` 之后**（模板先闭合、再 `xxx?.let { 弹窗 }`），
 * 那是函数体同级的兄弟位置，CompositionLocal 早已出了作用域 → 弹窗读到的恒为 null →
 * GlassDialog 拿不到 backdrop → 退回不透明 containerColor → 看起来"和以前一样"。
 *
 * 所以这里再补一个全局可读的引用：由模板在 `SideEffect` 里写入、离开时清空，
 * 弹窗读它就能跨作用域拿到同一块背板。与 [homeScreenBlurBackdrop] 同一套做法。
 *
 * 安全性：背板挂在模板的内容 Box 上，弹窗经根 Scaffold 的 popup 槽渲染，
 * 两者是兄弟关系，不在录制子树里 —— 不会自采样。
 */
val currentSecondaryPageBackdrop: androidx.compose.runtime.MutableState<LayerBackdrop?> =
    androidx.compose.runtime.mutableStateOf(null)

/**
 * 顶栏「浏览态 ↔ 编辑态」交叉淡入（从原 HomeTopBar.kt 迁入）。
 *
 * 这是一个 AnimatedContent，会把传入的整组按钮包成**一个**节点，所以有多个按钮的槽位
 * 要把间距传进来，在组件内部的 Row 上排开，外层 Row 的 spacedBy 对它是无效的。
 */
@Composable
internal fun MgTopBarEditCrossfade(
    editMode: Boolean,
    modifier: Modifier = Modifier,
    itemSpacing: Dp = 0.dp,
    normal: @Composable RowScope.() -> Unit,
    editing: @Composable RowScope.() -> Unit,
) {
    androidx.compose.animation.AnimatedContent(
        targetState = editMode,
        transitionSpec = {
            (
                androidx.compose.animation.fadeIn(
                    androidx.compose.animation.core.tween(220, delayMillis = 60, easing = FastOutSlowInEasing)
                ) + androidx.compose.animation.scaleIn(
                    initialScale = 0.92f,
                    animationSpec = androidx.compose.animation.core.tween(220, delayMillis = 60, easing = FastOutSlowInEasing),
                )
                ) togetherWith androidx.compose.animation.fadeOut(
                    androidx.compose.animation.core.tween(140, easing = FastOutSlowInEasing)
                )
        },
        modifier = modifier,
        label = "topBarEditCrossfade",
    ) { isEditing ->
        androidx.compose.foundation.layout.Row(
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(itemSpacing),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            if (isEditing) editing() else normal()
        }
    }
}
