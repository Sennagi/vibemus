package com.sennagiapp.mgaide.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.glass.glassPressScale
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 手机横屏底栏：左下角导航胶囊，右下角 mini 播放器 + 搜索钮。
 *
 * ## 对齐策略（2026-11-30 二次重写，用户「你就没有代码型约束吗，一直打补丁又不是全机型针对的」）
 *
 * 前一版靠**像素实测反推补偿常数**（`offset(y = N.dp)`）凑齐三块底边 ——
 * 那是在给单台 2670×1200 打补丁：换机型、换缩放、换导航栏形态必然重新错位，
 * 而且 `offset` 与 `graphicsLayer` 缩放叠加后不是线性关系，本质上不可推导。
 *
 * 现在改为**让每个控件在源头声明自己的视觉底边**，外层只做两件事：
 *
 * 1. **统一纵向基准**：三块贴外层 `Box` 的同一条底边
 *    （`Alignment.BottomStart` / `BottomEnd`），底边位置只由
 *    `padding(bottom = navBarInset + LandscapeSeat)` 决定。
 * 2. **控件自报告内容底边**：
 *    · 左侧胶囊 [LandscapeGlassBar] 高度恒等于 `GlassNavigationBarDefaults.Height`，
 *      胶囊底边 = 布局底边；
 *    · [MiniPlayer] 传 `cardAlignment = Alignment.BottomCenter` —— 卡片贴
 *      62dp 容器底边，不再居中悬空 4dp；
 *    · 搜索钮本身 54dp 无内部留白，无需处理。
 *    这些都是**控件自己的参数**，改默认值要去控件源头改，外层不猜。
 * 3. **缩放不改布局**：`graphicsLayer` 锚底边缩放，布局底边 = 视觉底边。
 *
 * ## 约束自检
 *
 * 改这个文件时**禁止**引入任何形如 `offset(y = 具体 dp)` 的对齐补偿。
 * 需要调整整体离屏间距就调 [LandscapeSeat]（设计值，不是补偿值）；
 * 某块控件内部结构导致视觉底边不齐，去改那个控件的参数或默认值。
 */
@Composable
internal fun MgLandscapeBottomBar(
    items: List<MgBottomBarItem>,
    selectedId: Int,
    onItemClick: (Int) -> Unit,
    miniPlayer: @Composable (Modifier) -> Unit,
    onSearchClick: () -> Unit,
    backdrop: LayerBackdrop?,
    blurColors: BlurColors?,
    modifier: Modifier = Modifier,
    /** 三块共用的缩放比（只影响绘制）。 */
    contentScale: Float = LandscapeContentScale,
    /**
     * 左下角导航胶囊的**宽度上限**（缩放前的设计值）。
     *
     * 2026-12-10 用户「其实横屏时是左图标右名称的，不是直接延续竖屏的」（附小米相册横屏截图）：
     * 胶囊内部从「竖排图标/文字、四格均分固定宽度」改成「横排图标+文字、宽度跟随内容」，
     * 所以这里从固定宽度改成上限 [barMaxWidth] —— 实际宽度由文案决定，
     * 中文四格约 344dp，日文最长（マイページ）也不会顶到上限。
     */
    barMaxWidth: Dp = LandscapeBarMaxWidth,
    /** 右下角 mini 播放器的宽度（缩放前）。 */
    miniWidth: Dp = 300.dp,
    /**
     * 左侧内容避让量（侧栏展开时的 [LocalRailContentInset] 等价物）。
     *
     * 横屏宽屏下页面内容会因为左侧栏而整体右移，底栏要跟内容保持同一条边距基准，
     * 所以左边距 = [contentInsetStart] + [LandscapeBottomBarHorizontalPadding]。
     * 侧栏收起时为 0，退化成纯粹的 18dp 边距。
     */
    contentInsetStart: Dp = 0.dp,
    /**
     * 退场驱动，与竖屏 [com.sennagiapp.mgaide.ui.home.dockFadeBlur] 的三个入参一一对应。
     *
     * 2026-12-13 用户「横屏模式下的编辑态时，底栏不是推向两侧外部，是向内底部模糊消失，
     * 那个模糊消失的动画和 mini 播放器的进入退出要一样」：
     * 左右两块各自以**自身底边中心**为锚点缩小 + 模糊 + 淡出，与竖屏 mini / 底栏完全同一条动画。
     *（上一版做成了向两侧平移，方向错了。）
     * 常态下 dockFadeBlur 直接 drawContent，玻璃材质照常实时采样；
     * 只有动画期间才录离屏图层，那时整块正在快速模糊淡出，背景定格一帧看不出来。
     */
    dockProgress: () -> Float = { 0f },
    dockBlurPx: () -> Float = { 0f },
    dockScale: () -> Float = { 1f },
) {
    val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = contentInsetStart + LandscapeBottomBarHorizontalPadding,
                end = LandscapeBottomBarHorizontalPadding,
                bottom = navBarInset + LandscapeSeat,
            ),
    ) {
        // ── 左下角：导航胶囊 ──
        //
        // 缩放用 **ScaledByDensity**（提供缩小后的 Density），不用 graphicsLayer：
        // miuix 的 LayerBackdrop 采样坐标来自 LayoutCoordinates（布局坐标，不含
        // layer 变换），套 graphicsLayer 就会出现「视觉被缩、采样窗口没缩」→
        // 模糊映射错位（2026-11-30 用户「三个的模糊映射都是错位的」）。
        // 改 density 后布局尺寸 == 视觉尺寸，没有 layer 变换，采样天然对齐。
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .dockFadeBlur(dockProgress, dockBlurPx, dockScale, originY = 1f),
        ) {
            ScaledByDensity(scale = contentScale) {
                LandscapeGlassBar(
                    items = items,
                    selectedId = selectedId,
                    onItemClick = onItemClick,
                    backdrop = backdrop,
                    maxWidth = barMaxWidth,
                )
            }
        }

        // ── 右下角：mini + 搜索，整组贴右下角 ──
        //
        // 同样用 ScaledByDensity（不用 graphicsLayer）：mini 与搜索都要采样 backdrop，
        // 而 miuix 的采样坐标是布局坐标 —— 有 layer 缩放就错位。
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .dockFadeBlur(dockProgress, dockBlurPx, dockScale, originY = 1f),
        ) {
            ScaledByDensity(scale = contentScale) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(LandscapeClusterSpacing),
                ) {
                    miniPlayer(Modifier.width(miniWidth))
                    SearchRoundButton(backdrop = backdrop, onClick = onSearchClick)
                }
            }
        }
    }
}

/**
 * 横屏导航胶囊：**图标在左、文字在右**，整条宽度跟随内容。
 *
 * 2026-12-10 用户「优化一下手机横屏的底栏。左侧的那个。其实横屏时是左图标右名称的，
 * 不是直接延续竖屏的」（附小米相册横屏截图作为标准）。
 *
 * ## 这是 `GlassNavigationBar` 的**改造**，不是重写
 *
 * 2026-12-10 用户第二轮批评：「你这是自己自绘的底栏。你要拿原本左下角那个 miuix 的底栏
 * 出来改造一下位置就行了，你自绘没动画根本不对」。
 *
 * 上一版只用了**一个** `Animatable` 推 left + width，把原生那一整套动画全丢了：
 *  · 双 edge 弹簧（leading 用 `navIndicator` 0.7/0.4，trailing 用 `navIndicatorTrail`
 *    0.75/0.5）—— 移动时胶囊会被**拉长再回缩**，这是 miuix 底栏最显眼的手感；
 *  · 按下即预览：手指按下就把指示块移到那一格，**松手才提交** onSelect，取消则回原位；
 *  · 拖动跟随：按住横拖，指示块跟着走，越界时边缘被挤压；
 *  · 按下时指示块填色淡入 + 按压缩放（`glassPressScale`）；
 *  · 图标/文字颜色走 `navContent()` 曲线淡变，按下整格 alpha 降到 `PressedAlpha`。
 *
 * 所以本实现**逐条对齐** [GlassNavigationBar] 的源码（miuix 0.9.5-beta03
 * `GlassNavigationBar.kt`），只在两处不同：
 *  ① 每格内容 `Column` → `Row`（图标在左、文字在右）；
 *  ② 每格 `weight(1f)`（等宽）→ `wrapContentWidth`（宽度跟随文案）。
 * 材质 / 描边 / 投影 / 指示块取色 / 全部动画规格**一律取自 miuix**，不分叉。
 *
 * 每格宽度不再等宽，所以「哪一格在哪个 x 区间」必须**实测**（`itemBounds`），
 * 不能像原生那样用 `index * slotWidth` 推算 —— 四语文案长度差很多
 * （Audio / オーディオ / マイページ）。
 */
@Composable
private fun LandscapeGlassBar(
    items: List<MgBottomBarItem>,
    selectedId: Int,
    onItemClick: (Int) -> Unit,
    backdrop: LayerBackdrop?,
    maxWidth: Dp,
) {
    val density = LocalDensity.current
    val height = GlassNavigationBarDefaults.Height
    val corner = height / 2
    val selectedIndex = remember(items, selectedId) {
        items.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
    }
    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    // 低版本 / 关闭高级材质走同一条实色路径（见 glassCapsuleAvailable）。
    val useGlass = backdrop != null && glassCapsuleAvailable()

    // 指示块比每格边界两侧各外扩这么多，原因见归位 effect 处。
    val overhang = with(density) { GlassNavigationBarDefaults.IndicatorOverhang.toPx() }

    // ── 每格实测边界（**胶囊自身坐标系**，px） ──
    // 不等宽，所以不能像原生那样用 index * slotWidth 推算。
    //
    // ⚠️ 坐标系必须显式换算，不能用 boundsInParent()：
    // 指示块画在这个 Box 里，而每格外面还套着 `Row.padding(horizontal = 8dp)`。
    // `Modifier.padding` 会插入一个布局节点，于是 `boundsInParent()` 报的是
    // 「相对那个 padding 节点」的坐标 —— 比 Box 坐标系少掉 8dp。
    // 2026-12-10 用户「滑块的边距 4 个都好像对不准」：实测指示块比内容偏左 8.2dp，
    // 正好是 ContentPaddingHorizontal 的值，就是这条。
    //
    // 正解：先拿到 Box 的 LayoutCoordinates，再用 localBoundingBoxOf 把每格
    // 换算进来 —— 中间隔几层 padding 都不受影响。
    val itemBounds = remember { mutableStateMapOf<Int, Rect>() }
    var barCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // 每格原始的 LayoutCoordinates：换算依赖 barCoords 就绪，而两者谁先报不确定
    // （外层 Box 的 onGloballyPositioned 与每格的可能同帧但顺序不定）。
    // 所以先存原始坐标，等两边都到齐再统一换算，避免「首帧算不出来、要等下次布局」。
    val itemCoords = remember { mutableStateMapOf<Int, LayoutCoordinates>() }
    // 每次有格子重新上报就 +1，用来触发重新换算（同格宽度变化时 size 不变）。
    var boundsGeneration by remember { mutableIntStateOf(0) }
    val barWidthPx = remember { mutableIntStateOf(0) }

    // 任一侧坐标变化 → 重新换算全部格子边界。
    LaunchedEffect(barCoords, itemCoords.size, boundsGeneration) {
        val bar = barCoords ?: return@LaunchedEffect
        itemCoords.forEach { (index, coords) ->
            itemBounds[index] = bar.localBoundingBoxOf(coords, clipBounds = false)
        }
    }

    // ── 双 edge 指示器（对齐原生 left/right 两个 Animatable） ──
    // 为什么是两条边而不是 left+width：移动时 leading 与 trailing 用不同刚度的弹簧，
    // 胶囊会被拉长再回缩；只推 left+width 是「整块平移」，手感完全不同。
    val left = remember { Animatable(0f) }
    val right = remember { Animatable(0f) }

    // 按下/拖动时预览的那一格；-1 表示没有手指在上面。
    val pressedIndexState = remember { mutableIntStateOf(-1) }
    val dragging = remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // 松手后 selection 由调用方提交，用代数触发一次归位（对齐原生 settleGeneration）。
    var settleGeneration by remember { mutableIntStateOf(0) }

    fun animateIndicator(
        newLeft: Float,
        newRight: Float,
        leftSpring: SpringSpec<Float> = GlassMotion.edgeSpring(newLeft <= left.value),
        rightSpring: SpringSpec<Float> = GlassMotion.edgeSpring(newLeft > left.value),
    ) {
        if (left.targetValue == newLeft && right.targetValue == newRight) return
        // 共用同一个 Animatable，target 变化时保留速度 —— 连点不会顿一下。
        scope.launch { left.animateTo(newLeft, leftSpring) }
        scope.launch { right.animateTo(newRight, rightSpring) }
    }

    // 归位：选中项变化、或每格实测宽度变化（转屏/换语言/字体缩放）时重算目标。
    LaunchedEffect(selectedIndex, settleGeneration, itemBounds.size, barWidthPx.intValue) {
        if (dragging.value) return@LaunchedEffect
        val rect = itemBounds[selectedIndex] ?: return@LaunchedEffect
        // 指示块比格子两侧各外扩 IndicatorOverhang(5dp)。
        //
        // 2026-12-10 用户「是不是因为太宽了，左右边距在第一个和最后一个项目来看还是有问题」。
        // 上一版（8.6.711）为了修「双重计算」把 overhang 整个删了，指示块正好盖住格子边界，
        // 结果左右留 8dp（ContentPaddingHorizontal）而上下留 3dp（IndicatorPaddingVertical）——
        // **四个方向的留白不等**，在胶囊圆端处最刺眼：首项左空 5.8dp、末项右空 6.7dp，
        // 而上下只有 3dp。用户看到的「首尾边距不对」就是这条，与胶囊总宽无关。
        //
        // 原生公式（miuix 0.9.5-beta03 GlassNavigationBar.kt:313）：
        //   targetLeft  = contentStart - overhang + index * slotWidth
        //   targetRight = contentStart + overhang + (index + 1) * slotWidth
        // 即首格左缘 = 8 - 5 = 3dp，与上下 3dp 一致。
        //
        // 另一个几何佐证：胶囊圆角半径 27dp、指示块半高 24dp，左缘取 3dp 时
        // 指示块的圆角圆心正好落在胶囊圆角圆心上 —— 两段圆弧同心。删掉 overhang
        // 就把这个同心关系破坏了。
        //
        // ⚠️ 但每格的 padding **不能再叠 overhang**（8.6.711 已修正）：
        // 格子宽度只需 17dp 内边距，overhang 只作用在指示块这一侧，
        // 否则会变成「格子 22dp + 指示块再外扩 5dp」的重复计算。
        val targetLeft = rect.left - overhang
        val targetRight = rect.right + overhang
        if (right.value <= left.value) {
            // 首帧：直接就位，不要从 0 滑过来（冷启动会看到一次横滑）
            left.snapTo(targetLeft)
            right.snapTo(targetRight)
        } else {
            animateIndicator(targetLeft, targetRight)
        }
    }

    val chipPressed by remember { computedStateOf { pressedIndexState.intValue >= 0 } }
    // 指示块左右位置已含 overhang（见归位 effect），取色与竖屏底栏同源。
    val indicatorColor = GlassNavigationBarDefaults.indicatorColor()
    val indicatorPressedColor = GlassNavigationBarDefaults.indicatorPressedColor()
    val selectedColor = if (MiuixTheme.isDynamicColor) {
        MiuixTheme.colorScheme.primary
    } else {
        MiuixTheme.colorScheme.onBackground
    }
    val unselectedColor = MiuixTheme.colorScheme.onBackground
    // 关闭高级材质时的实色：全 App 统一口径（solidGlassFallbackColor = 左侧栏退化色）。
    val surfaceFallback = solidGlassFallbackColor()

    // 文字尺寸对齐原生：字体缩放 ≥1.6 时换 LargeLabelSize（11dp → 16dp）。
    // 横排下 11dp 配 25dp 图标比例失衡，所以按小米横屏的比例放大（见 LandscapeBarLabelSize）。
    val fontScale = density.fontScale
    val labelSize = if (fontScale >= 1.6f) {
        with(density) { GlassNavigationBarDefaults.LargeLabelSize.toSp() }
    } else {
        LandscapeBarLabelSize
    }

    Box(
        modifier = Modifier
            .wrapContentWidth()
            .widthIn(max = maxWidth)
            .height(height)
            .onSizeChanged { barWidthPx.intValue = it.width }
            // 采集胶囊自身的坐标系 —— 每格边界要换算到这里（见 itemBounds 说明）。
            .onGloballyPositioned { barCoords = it }
            .then(
                if (useGlass) {
                    Modifier
                        // 高级材质关闭：在玻璃面板下面垫一层同形状实色（原因见 MiniPlayer.kt 同处注释）。
                        // 垫底后描边 / 投影仍由 glassPanel 画，形态与开启态一致。
                        .then(
                            if (advancedMaterial) {
                                Modifier
                            } else {
                                Modifier
                                    .squircleClip(corner)
                                    .background(surfaceFallback)
                            }
                        )
                        .glassPanel(
                            backdrop = backdrop!!,
                            shape = GlassShape(corner),
                            style = GlassDefaults.style(
                                isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f,
                            ),
                            // 高级材质关闭：材质换成不透明实色（与竖屏底栏 / mini 同一个函数）。
                            material = if (advancedMaterial) {
                                GlassNavigationBarDefaults.material()
                            } else {
                                solidGlassMaterial(surfaceFallback)
                            },
                            stroke = GlassNavigationBarDefaults.stroke(),
                            // 与竖屏底栏 / mini 播放器同档投影
                            shadow = GlassShadows.Float,
                            shading = false,
                        )
                } else {
                    // 低版本降级（无玻璃组件）：实色胶囊。
                    Modifier.squircleClip(corner).background(surfaceFallback)
                },
            )
            // 拖动跟手：整条胶囊一个 pointerInput，按下即预览、松手才提交（对齐原生）。
            .pointerInput(items.size, itemBounds.size) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val bounds = items.indices.mapNotNull { itemBounds[it] }
                    if (bounds.size != items.size) return@awaitEachGesture

                    fun indexAt(x: Float): Int =
                        bounds.indexOfFirst { x >= it.left && x <= it.right }
                            .let { if (it >= 0) it else if (x < bounds.first().left) 0 else bounds.lastIndex }

                    val downX = down.position.x
                    var current = indexAt(downX)
                    pressedIndexState.intValue = current
                    dragging.value = true
                    // 按下立刻把指示块挪到该格（预览），但**不**调 onSelect。
                    // 外扩量必须与归位 effect 一致，否则按下瞬间会看到指示块「缩一下」。
                    animateIndicator(
                        bounds[current].left - overhang,
                        bounds[current].right + overhang,
                        GlassMotion.navDragFollow(),
                        GlassMotion.navDragFollow(),
                    )
                    var grabOffset = Float.NaN
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed) break
                            if (!change.pressed) {
                                if (change.changedToUp()) {
                                    // 松手才提交最终目的地 —— 取消手势不触发回调（原生行为）
                                    onItemClick(items[current].id)
                                    change.consume()
                                }
                                break
                            }
                            val x = change.position.x
                            if (grabOffset.isNaN()) {
                                if (abs(x - downX) < viewConfiguration.touchSlop) continue
                                grabOffset = downX - (bounds[current].left - overhang)
                            }
                            // 指示块跟着手指走，边缘夹在整条胶囊内（越界时被挤压而不是溢出）
                            val travelStart = bounds.first().left - overhang
                            val travelEnd = bounds.last().right + overhang
                            val chipWidth = bounds[current].right - bounds[current].left + overhang * 2
                            val chipLeft = (x - grabOffset).coerceIn(
                                travelStart,
                                (travelEnd - chipWidth).coerceAtLeast(travelStart),
                            )
                            animateIndicator(chipLeft, chipLeft + chipWidth)
                            val next = indexAt(x)
                            if (next != current) {
                                current = next
                                pressedIndexState.intValue = next
                            }
                            change.consume()
                        }
                    } finally {
                        pressedIndexState.intValue = -1
                        dragging.value = false
                        settleGeneration++
                    }
                }
            },
    ) {
        // 指示块：位置/宽度由两条 Animatable 决定，铺满整条胶囊高度减去上下 3dp。
        // 按下时的填色淡入与缩放由 miuix 的 GlassNavigationIndicator 语义承担
        // （这里手写等价实现：原生那个是 internal，不能直接调）。
        val pressScale by animateFloatAsState(
            targetValue = if (chipPressed) {
                glassPressScale(
                    with(density) {
                        (height - GlassNavigationBarDefaults.IndicatorPaddingVertical * 2).toPx()
                    },
                    density.density,
                )
            } else {
                1f
            },
            animationSpec = if (chipPressed) GlassMotion.pressDown() else GlassMotion.pressUp(),
            label = "landscapeNavIndicatorPress",
        )
        val fill by animateColorAsState(
            targetValue = if (chipPressed) indicatorPressedColor else indicatorColor,
            animationSpec = if (chipPressed) GlassMotion.navPressEnter() else GlassMotion.navPressExit(),
            label = "landscapeNavIndicatorFill",
        )
        if (right.value > left.value) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(left.value.roundToInt(), 0) }
                    .width(with(density) { (right.value - left.value).toDp() })
                    .fillMaxHeight()
                    .padding(vertical = GlassNavigationBarDefaults.IndicatorPaddingVertical)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .clip(CircleShape)
                    .background(fill),
            )
        }

        Row(
            modifier = Modifier
                .wrapContentWidth()
                .fillMaxHeight()
                .padding(horizontal = GlassNavigationBarDefaults.ContentPaddingHorizontal),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items.forEachIndexed { index, item ->
                LandscapeBarItem(
                    item = item,
                    selected = index == selectedIndex,
                    pressed = pressedIndexState.intValue == index,
                    selectedColor = selectedColor,
                    unselectedColor = unselectedColor,
                    labelSize = labelSize,
                    onSelect = { onItemClick(item.id) },
                    // 只记原始坐标，换算统一交给上面的 LaunchedEffect
                    // （见 itemBounds 处关于 padding 节点坐标系的说明）。
                    onBounds = { coords ->
                        itemCoords[index] = coords
                        // 同一格宽度变了（换语言/字体缩放）时也要重新换算：
                        // itemCoords.size 不变，靠这个代数触发。
                        boundsGeneration++
                    },
                )
            }
        }
    }
}

/**
 * 一格：**图标在左、文字在右**。
 *
 * 对齐原生 `GlassNavigationBarItemContent` 的动画与语义，只有排列方向与宽度策略不同：
 *  · 颜色：`animateColorAsState` + `GlassMotion.navContent()`（150ms 贝塞尔淡变）；
 *  · 按下：整格 alpha 降到 `GlassNavigationBarDefaults.PressedAlpha`（0.6），
 *    用 `computedStateOf` 直接读共享的 pressedIndex，不各自持有状态；
 *  · 语义：`Role.Tab` + `selected` + `contentDescription`，与原生一致。
 *
 * ⚠️ 这里**不用** `pressable` + `MiuixIndication`：原生底栏的按压反馈是
 * 「整格淡出 + 指示块缩放」，不是水波纹。两者叠加会同时出现淡出和圆形波纹。
 * 按压状态由外层拖动手势统一驱动（`pressed` 参数），所以 `clickable` 只留语义与点击。
 */
@Composable
private fun LandscapeBarItem(
    item: MgBottomBarItem,
    selected: Boolean,
    pressed: Boolean,
    selectedColor: Color,
    unselectedColor: Color,
    labelSize: TextUnit,
    onSelect: () -> Unit,
    onBounds: (LayoutCoordinates) -> Unit,
) {
    val tint by animateColorAsState(
        targetValue = if (selected) selectedColor else unselectedColor,
        animationSpec = GlassMotion.navContent(),
        label = "landscapeNavTint",
    )
    val pressAlpha by animateFloatAsState(
        targetValue = if (pressed) GlassNavigationBarDefaults.PressedAlpha else 1f,
        animationSpec = GlassMotion.navContentFloat(),
        label = "landscapeNavPress",
    )

    Row(
        modifier = Modifier
            // 只上报 LayoutCoordinates，坐标换算交给外层（用 localBoundingBoxOf）——
            // 这里拿不到胶囊的坐标系，直接 boundsInParent() 会踩 padding 节点的坑。
            .onGloballyPositioned(onBounds)
            .fillMaxHeight()
            .graphicsLayer { alpha = pressAlpha }
            .then(
                Modifier
                    .semantics(mergeDescendants = true) {
                        role = Role.Tab
                        this.selected = selected
                        contentDescription = item.label
                        // ⚠️ 用 semantics 的 onClick，**不用** clickable：
                        // 指针事件已由外层 pointerInput 统一处理（按下预览 / 拖动跟随 /
                        // 松手才提交），这里再挂 clickable 会抢先消费 up 事件，
                        // 外层 `change.isConsumed` 一断，拖动和预览就全失效。
                        // 原生 `GlassNavigationBarItemContent` 也是只给 semantics + focusable。
                        onClick {
                            onSelect()
                            true
                        }
                    }
                    .focusable(),
            )
            .padding(
                vertical = GlassNavigationBarDefaults.ContentPaddingVertical,
            )
            // 每格左右内边距：**这 17dp 只决定格宽与内容留白** ——
            // 宽度 = 图标 + 间距 + 文字 + 两侧 17dp。
            //
            // ⚠️ 这里**不叠 `IndicatorOverhang`（5dp）**：overhang 只作用在指示块那一侧
            // （见归位 effect 的 `rect.left - overhang`）。两边都加就是 8.6.710 的
            // 双重计算 —— 每侧 22dp、指示块又额外外扩 5dp，实测宽 119dp（理论 108dp），
            // 用户「滑块的边距 4 个都好像对不准」。
            .padding(horizontal = LandscapeBarItemHorizontalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(LandscapeBarIconSize),
        )
        Spacer(modifier = Modifier.width(LandscapeBarIconGap))
        Text(
            text = item.label,
            color = tint,
            fontSize = labelSize,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 单个 tab 的左右内边距：决定"图标离胶囊边缘多远"，也决定整条宽度。
 *
 * 2026-12-10 像素实测（用户「你自己像素级对比一下异同」）：
 *  · 我们胶囊左缘 → 图标左缘 = 66px；小米 = 98px（胶囊高几乎相同，可直接比）。
 *  · 换算：我们 22.4dp 视觉，小米 **33.7dp 视觉** —— 我们的内边距窄了约 11dp。
 *  · 我们的构成是 外层 18 + 内容 8 + 本值 13 = 39dp 设计（×0.78 = 30.4dp 视觉）。
 *  · 对齐小米需要 43dp 设计，所以本值 13 → **17dp**（18 + 8 + 17 = 43dp）。
 */
private val LandscapeBarItemHorizontalPadding = 17.dp

/** 图标与文字之间的间距。 */
private val LandscapeBarIconGap = 6.dp

/**
 * 横屏 tab 图标尺寸。
 *
 * 2026-12-10 用户「你自己像素级对比一下异同，继续精细化图标和文字的大小」（附小米横屏截图）。
 * 像素实测（两张截图同宽 2436，且两边胶囊高度几乎相同 —— 我们 124px、小米 122px，
 * 所以 px 可直接比）：
 *  · 图标：我们 39px（占胶囊 31%）vs 小米 **60px（占 49%）** —— 我们小了 35%；
 *  · 文字字高：我们 31px（25%）vs 小米 27px（22%）—— 我们大了 15%；
 *  · 图标/文字比：我们 1.26 vs 小米 **2.22** —— 横排时图标必须占主导，我们的比例是失衡的。
 *
 * 小米那个 60/122 = 49%，正好等于 miuix 原生比例 `IconSize 25dp / Height 54dp`（46%）。
 * 也就是说**小米用的就是标准 25dp 图标**，而我们的 22dp 还被 [LandscapeContentScale]
 * 缩到了 17.2dp —— 这就是「图标显小」的根因。
 *
 * 所以设计值取 `25 / 0.78 ≈ 32dp`：缩放后视觉正好等于 miuix 标准的 25dp。
 */
private val LandscapeBarIconSize = 32.dp

/**
 * 横屏 tab 文字尺寸。
 *
 * 小米字高占胶囊 22%，我们占 25% —— 偏大，按比例收到 `15 × 22/25 ≈ 13sp`。
 *
 * ⚠️ 这里是**缩放前**的 sp（外层 [ScaledByDensity] 会一起收），
 * 所以比例不会因为 [LandscapeContentScale] 而改变。
 * 字体缩放 ≥1.6 时改用 `GlassNavigationBarDefaults.LargeLabelSize`（对齐原生）。
 */
private val LandscapeBarLabelSize = 13.sp

/**
 * 横屏胶囊宽度上限（缩放前的设计值）。
 *
 * 2026-12-10 图标 22→32dp、文字 15→13sp、内边距 13→17dp 后，单格宽
 * `17 + 32 + 6 + 文字`，中文四格约 408dp、英文约 439dp、**日文（オーディオ）约 564dp**。
 *
 * 上限按「不跟右下角重叠」定：外层可用 776dp（812 − 左右各 18），
 * 右下角组（mini 300 + 间距 10 + 搜索 54 = 364dp 视觉）= 467dp 设计坐标，
 * 胶囊设计宽到 **500dp**（视觉 390dp）时两者合计 754dp，还留 22dp 间隙。
 * 取 500dp —— 四语最长组合也不截断，且不会撞上 mini。
 */
private val LandscapeBarMaxWidth = 500.dp

/**
 * 按比例缩放一块内容，**布局尺寸就是最终视觉尺寸**（不用 graphicsLayer 缩回）。
 *
 * ## 为什么必须是这个实现（2026-11-30 用户「三个的模糊映射都是错位的」）
 *
 * miuix 的 `LayerBackdrop.drawBackdrop()` 用 `LayoutCoordinates.localPositionOf()`
 * 与 `positionInWindow()` 计算采样偏移 —— **全是布局坐标，不含 graphicsLayer 变换**
 * （反编译 miuix-blur 0.9.3 `LayerBackdrop` 确认）。
 *
 * 于是只要给模糊组件套了 graphicsLayer 缩放，就会出现
 * 「视觉位置被缩放、采样窗口按未缩放算」→ **模糊映射错位**。
 * 底栏 / mini / 搜索三块都会采样 backdrop，所以三个一起错 —— 与用户观察一致。
 *
 * 之前两版都不对：
 *  · 只挂 graphicsLayer（布局原尺寸）：布局≠视觉，过渡态几何错位；
 *  · 先按 1/scale 放大测量再 layer 缩回（8.6.551）：布局被放大，**采样坐标错位**。
 *
 * 正解：**在缩放容器内提供一个缩小后的 [Density]**。
 * 子项内部所有 dp（以及 miuix 组件内部的尺寸计算）都会按 density 自动换算成小像素，
 * 于是布局尺寸 == 最终视觉尺寸，**没有 layer 变换**，
 * 采样坐标与视觉位置天然一致，过渡态几何也天然正确。
 *
 * 唯一代价：没有 layer 变换 = 不享受 GPU 纹理缓存。但这里是三块小控件，可忽略。
 */
@Composable
private fun ScaledByDensity(
    scale: Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val base = LocalDensity.current
    val scaled = remember(base, scale) {
        Density(
            density = base.density * scale,
            fontScale = base.fontScale,
        )
    }
    CompositionLocalProvider(LocalDensity provides scaled) {
        Box(modifier = modifier) { content() }
    }
}

@Composable
private fun SearchRoundButton(
    backdrop: LayerBackdrop?,
    onClick: () -> Unit,
) {
    // 高级材质关闭：不给采样源，GlassIconButton 内部退化为不透明填充色。
    // fill 与横屏底栏胶囊的实色同用主题 background，并排不出色差（2026-12-13）。
    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    GlassIconButton(
        onClick = onClick,
        backdrop = backdrop.takeIf { advancedMaterial },
        size = GlassNavigationBarDefaults.Height,
        fill = if (advancedMaterial) GlassTopAppBarDefaults.buttonFill()
        else solidGlassFallbackColor(),
    ) {
        Icon(
            imageVector = MgaideIcons.Search,
            contentDescription = tr("搜索", ja = "検索", en = "Search", hk = "搜尋"),
            tint = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** 右下角两块之间的布局间距（会被缩放同比例收，与竖屏比例一致）。 */
private val LandscapeClusterSpacing = 10.dp

/** 横屏三块共用的缩放比（单一来源，mini 的过渡态几何上报也要用同一个值）。 */
internal const val LandscapeContentScale = 0.78f

/** 整体离屏幕底缘的设计间距（导航栏 inset 之外的部分）。这是设计值，不是补偿值。 */
private val LandscapeSeat = 6.dp

/** dock 模糊的扩散余量：模糊与阴影会画出节点边界，采样时需向外扩这么多。 */
private val DOCK_BLUR_HALO = 56.dp

/**
 * dock 收起/展开时的模糊 + 缩放 + 淡入淡出（从原 HomeScreen.kt 迁入）。
 *
 * 只用一个节点自绘：alpha / scale / 模糊全部交给同一层 GraphicsLayer，
 * 这样先按 halo 扩画布再模糊，扩散部分不会被节点边界裁掉。
 */
internal fun Modifier.dockFadeBlur(
    progress: () -> Float,
    blurPx: () -> Float,
    scale: () -> Float,
    originY: Float = 1f,
    originX: (nodeWidth: Int) -> Float = { 0.5f },
): Modifier = this.drawWithCache {
    val halo = DOCK_BLUR_HALO.toPx().toInt().coerceAtLeast(0)
    val nodeW = size.width.toInt()
    val nodeH = size.height.toInt()
    val layerSize = IntSize(nodeW + halo * 2, nodeH + halo * 2)
    val layer = obtainGraphicsLayer()
    onDrawWithContent {
        val p = progress()
        val blur = blurPx()
        val sc = scale()
        if (p <= 0.001f && blur <= 0.5f) {
            drawContent()
        } else {
            layer.record(density = this@drawWithCache, size = layerSize) {
                translate(halo.toFloat(), halo.toFloat()) { this@record.drawContent() }
            }
            layer.alpha = (1f - p).coerceIn(0f, 1f)
            if (blur > 0.5f) layer.renderEffect = BlurEffect(blur, blur, TileMode.Decal)
            layer.pivotOffset = Offset(
                halo + nodeW * originX(nodeW).coerceIn(0f, 1f),
                halo + nodeH * originY,
            )
            layer.scaleX = sc
            layer.scaleY = sc
            translate(-halo.toFloat(), -halo.toFloat()) { drawLayer(layer) }
        }
    }
}
