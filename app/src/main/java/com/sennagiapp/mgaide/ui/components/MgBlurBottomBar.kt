package com.sennagiapp.mgaide.ui.components

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import top.yukonga.miuix.kmp.material.GlassColorBlendMode
import top.yukonga.miuix.kmp.material.GlassColorLayer
import top.yukonga.miuix.kmp.material.GlassMaterial
import top.yukonga.miuix.kmp.basic.Badge
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalWindowInfo

data class MgBottomBarItem(
    val id: Int,
    val icon: ImageVector,
    val label: String,
    /** 右上角数字角标，0 或负数 = 不显示。 */
    val badge: Int = 0,
)

/**
 * 玻璃底栏与 mini 播放器共用的左右边距。
 *
 * 16.dp 是 MIUIX 标准口径（2026-11-20 从误加的 32.dp 退回），之后按用户手感微调：
 * 8.6.270 +2 → 18.dp，8.6.280 +2 → 20.dp，8.6.281 再 +2 → 22.dp。
 * 两块浮层同源这一个常量，改一处即同步，不要分别写死。
 */
internal val BottomBarHorizontalPadding = 22.dp

/**
 * 手机**横屏**时底栏 / mini 播放器 / 搜索钮的左右边距。
 *
 * 2026-11-30 用户「现在优化手机横屏时的底栏和mini播放器、搜索。它们距屏幕左侧/右侧的
 * 距离要大于页面内容左右边距的 2dp」。
 *
 * 口径推导（不是随手拍的数）：
 *  · 页面内容左右边距 = 16dp —— 首页板块卡片的实际内容边距
 *    （`HomeAudioRecommend` 的 `RecentlyAddedHorizontalPadding = 16.dp`，
 *     音频页各板块卡片同档）；
 *  · 要求「大于内容边距 2dp」→ 16 + 2 = **18dp**。
 *
 * 竖屏仍用 [BottomBarHorizontalPadding]（22dp，那是历史上按手感逐步调出来的口径），
 * 两者互不影响。
 */
internal val LandscapeBottomBarHorizontalPadding = 18.dp

/**
 * 底部淡化遮罩向上额外延伸的高度。
 *
 * 遮罩画在底栏容器（高度 = 胶囊）上，但向上多画这么多，渐变才有淡出的行程。
 * 只影响绘制，不影响布局测量。
 */
private val BottomBarFadeExtra = 56.dp

/**
 * 胶囊整体下压的距离。
 *
 * 历史：2026-11-20 用户两次要求下调（先 4dp 再 6dp，累计 10dp），那是补偿 beta03 官方底距偏小
 * （`systemBottom<=16dp → 20dp`）。
 *
 * 2026-12-19 升级 miuix 0.9.5-rc06：官方把底距改成固定 `max(24dp, systemBottom)`，全面屏机型
 * 整体比 beta03 低了约 4dp，等于把我们当年的补偿做进了库里。用户口径「底栏之前我做了下移的
 * 调整，现在 miuix 官方做了下移调整，那我们的就调回来吧。不过在这个基础上再下移 1dp」：
 * 补偿归零，只保留官方新底距之上再压 1dp。
 * 同日追加「再下移 1dp」→ 2dp。
 *
 * 实现是 offset(y = BottomBarBottomNudge)，只改绘制位置、不参与测量
 * —— 负 padding 会让胶囊超出父容器测量边界，可能被裁掉下缘。
 *
 * ⚠️ mini 播放器的让位必须把这段下压算进去（见 [reportBottomBarHeight]）：
 * offset 不改变容器边界，若 mini 只按容器上沿让位，胶囊每下压 1dp 两者的视觉间距就少 1dp，
 * 压到 10dp 时 mini 直接叠在胶囊上（2026-12-19 用户截图「现在贴一起了」的根因）。
 */
internal val BottomBarBottomNudge = 2.dp

/**
 * 底栏：0.9.5 起优先使用官方 [GlassNavigationBar]（OS4 玻璃材质）。
 *
 * 此前是自绘实现 —— 手写 Row + 图标文字 + `textureBlur`，与 MIUIX 官方底栏在圆角、
 * 胶囊宽度动画、选中态指示器上都对不齐。0.9.5 的 `miuix-glass` 把官方 Demo 用的
 * 那颗底栏发了出来，直接换掉自绘那套。
 *
 * 对外签名保持不变（items / selectedId / onItemClick 等），调用方无需改动；
 * 玻璃不可用时（低版本 / 无 backdrop）回落到原纯色实现。
 * 关闭高级材质**不算**不可用：胶囊照常画，只是材质换成实色（见 [solidGlassMaterial]）。
 */
@Composable
fun MgBottomBar(
    items: List<MgBottomBarItem>,
    selectedId: Int,
    selectedPosition: Float? = null,
    onItemClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(0.dp),
    barHeight: Dp = 64.dp,
    containerColor: Color = MiuixTheme.colorScheme.surface,
    miuixBackdrop: LayerBackdrop? = null,
    blurColors: BlurColors? = null,
    /**
     * 底栏实测总高度（含它自带的导航条 inset）回报。
     *
     * mini 播放器要靠这个值算自己的下边距，否则只能写死一个猜的高度，
     * 屏幕/字重一变就会贴上去或离太远。
     */
    onHeightChange: ((Dp) -> Unit)? = null,
    /**
     * 胶囊**外面**、靠右的独立按钮（miuix 0.9.5 `GlassNavigationBar.trailingAction`）。
     *
     * 它自带尺寸与材质、跟随底栏的显隐过渡，增删时有尺寸/透明度/占位空间的动画。
     * 目前给首页底栏挂一个搜索入口；仅低版本纯色回落（无玻璃组件可用）时不渲染它 ——
     * 关闭高级材质时胶囊仍在，搜索按钮照常显示。
     */
    trailingAction: (@Composable () -> Unit)? = null,
    /**
     * 是否让 `GlassNavigationBar` 自己处理窗口 inset（默认 true，竖屏用）。
     *
     * 横屏底栏要传 false：那时底栏和 mini/搜索是**并排两个独立控件**，
     * 如果 inset 只由底栏内部消化，其它块就得在外面猜补偿量
     * （2026-11-29「底栏飞上去 / 没对齐」的根因）。
     * 关掉后由外层容器统一给所有块加一次底部留白，天然对齐。
     */
    defaultWindowInsetsPadding: Boolean = true,
    /**
     * 是否保留胶囊的「视觉下压」（[BottomBarBottomNudge]，官方 rc06 新底距之上再压 2dp）。
     *
     * 默认 true（竖屏用）。横屏底栏传 false：那里三块控件共用一条底边，
     * 任何一块自带内部偏移都会破坏对齐 —— 且外层用 offset 补偿是设备相关的
     * 魔数（2026-11-30 用户「你就没有代码型约束吗」）。关掉后胶囊底边 =
     * 布局底边，与 mini/搜索同基准；上报高度也不再扣 nudge。
     */
    keepBottomNudge: Boolean = true,
    /**
     * 是否绘制「底部渐变淡化遮罩」（HyperOS 官方做法：内容在底部压淡）。
     *
     * 默认 true（竖屏沿用）。横屏底栏传 false：那里底栏只是**左下角一块**，
     * `fillMaxWidth` 的遮罩会只画在底栏自己的 340dp 宽度里，右边缘正好卡在
     * 胶囊右缘 —— 看起来像"底栏右侧多了一条奇怪的渐变带"
     * （2026-11-30 用户「左边的底栏多了很奇怪的渐进式淡化遮罩」）。
     * 而横屏页面的内容压淡应由**整页**负责（内容本身滚出屏幕即可），
     * 不该由一块局部浮层自己画。
     */
    showFadeMask: Boolean = true,
    /**
     * 玻璃胶囊自身的左右内边距（覆盖默认的 [BottomBarHorizontalPadding]）。
     *
     * 默认 null = 用 [BottomBarHorizontalPadding]（22dp，竖屏口径）。
     * 横屏底栏传 0.dp：那里**外层已经给了 18dp 的边距**，内部再加 22dp
     * 会叠成 40dp —— 图标离屏幕边缘远得离谱（2026-11-30 用户
     * 「还是没有靠两边，感觉完全没动」的根因）。
     */
    glassHorizontalPadding: Dp? = null,
    /**
     * 是否让 `GlassNavigationBar` 自己消化**横向**系统 inset（挖孔 / 侧边导航栏）。
     *
     * 2026-12-11 用户「横屏切回竖屏时底栏会避让左侧的问题又出现了」（附截图）：
     * 截图里 mini 播放条左缘 ≈22dp（正确），而导航胶囊左缘 ≈69dp —— 整体右移约 46dp，
     * 右边也被推到只剩 ~45dp。这不是布局算错，而是**横屏的 displayCutout 左侧 inset
     * 残留在竖屏**：`GlassNavigationBar` 内部有
     * `windowInsetsPadding(displayCutout ∪ navigationBars, Horizontal)`，
     * 而本 Activity 自理 `configChanges`，旋转后系统有概率不再向 View 树重发 insets
     * （见 MainActivity.onConfigurationChanged 的注释），那一份横屏挖孔边距就一直留着。
     * mini 播放器不吃系统横向 inset，所以它是对的 —— 两块浮层左右基准就此分叉。
     *
     * 该横向 inset 是 `GlassNavigationBar` **硬编码**的，库没有开关参数。所以竖屏底栏
     * 传 false 时，在它外层 Box 上 `consumeWindowInsets(displayCutout ∪ navigationBars,
     * only(Horizontal))` 精准屏蔽 —— 只吃横向、不动纵向导航条避让，玻璃胶囊于是
     * 读到 0 横向 inset，左右边距只由 [glassHorizontalPadding]（[BottomBarHorizontalPadding]）
     * 决定，与 mini 播放器同源，旋转前后完全一致。
     * 竖屏本来就没有挖孔在左右两侧（挖孔在顶部），屏蔽不损失任何避让。
     *
     * 横屏路径走的是 [MgLandscapeBottomBar]（自己算边距），不经过这里。
     */
    consumeHorizontalInsets: Boolean = true,
) {
    // 系统导航条 inset 的稳定值（见 stableNavBarInset）：转屏/转场时它会短暂归零，
    // 直接用会让底栏贴到屏幕底边 —— 用户看到的就是「底栏被往下压」。
    // 见过非零值之后就不再接受 0，避免一帧抖动把底栏永久按到底。
    var stableNavInset by remember { mutableStateOf(0.dp) }
    val rawNavInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val resolvedNavInset = stableNavBarInset(stableNavInset, rawNavInset)
    if (resolvedNavInset != stableNavInset) stableNavInset = resolvedNavInset
    val navBarPadding = resolvedNavInset
    val selectedIndex = remember(items, selectedId) {
        items.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
    }
    val density = LocalDensity.current
    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    // 玻璃底栏要一张真实录制过内容的 backdrop 才画得出来（空图层会退化成纯色）。
    // 注意不看 blurColors：那是模糊管线的混合色，关闭高级材质时为 null，
    // 但底栏关闭态仍走 GlassNavigationBar（材质换实色），与 blurColors 无关。
    val glassAvailable = Build.VERSION.SDK_INT >= 33 && miuixBackdrop != null
    // 高级材质关闭时**仍走 GlassNavigationBar**，只是材质换成不透明实色：
    // 形态（悬浮胶囊 / 左右边距 / 下压 / 搜索按钮 / 高度回报）全部与开启态一致，
    // 仅「模糊」换成「实色」（2026-12-13 用户「底栏没必要变回连底，直接从模糊变成实色就行了」）。
    // 上一版在这里直接切回通栏回落条，形态跳变太大。
    // backdrop 照常传：实色材质三层都是不透明 SrcOver，完全盖住底下采到什么。
    val useGlass = glassAvailable
    val navMaterial = if (advancedMaterial) {
        GlassNavigationBarDefaults.material()
    } else {
        solidGlassMaterial(solidGlassFallbackColor())
    }

    if (useGlass) {
        // 小米官方 HyperOS 底栏的做法（MIUIX 是民间复刻，没有这一层，所以自绘）：
        // 底部有一层**从透明渐变到页面背景色**的遮罩，把内容在底部压淡。
        //
        // 位置很关键：遮罩必须贴在**屏幕底部、胶囊背后**，向上柔和地淡出。
        // 早先把它整体上移一个胶囊高度，结果它悬在迷你播放器和底栏之间，
        // 下缘正好卡在胶囊顶部，露出一条硬边的灰色带子 —— 那是错的位置。
        //
        // 用 drawBehind 画在外层 Box 上，而不是再套一个子 Box：
        //  - 子 Box 有高度，会把外层从胶囊的 ~82dp 撑到 150dp，改变调用方占位；
        //  - drawBehind 不参与测量，且可以画到自身边界之外（向上延伸），
        //    外层高度仍等于胶囊高度。
        val fadeColor = MiuixTheme.colorScheme.background
        // 窗口高度用 LocalWindowInfo，它是可靠的「整窗像素高」。
        //
        // 早先我错用了 coords.parentLayoutCoordinates.size.height —— 那是**父容器**
        // 的高度，与 positionInWindow() 的窗口坐标系不是一回事，算出来偏大很多，
        // mini 播放器因此被推得老高（2026-11-21 用户反馈「mini播放器依旧飞天」）。
        val windowHeightPx = with(density) {
            LocalWindowInfo.current.containerSize.height.toFloat()
        }
        // 上一次**可信**的实测值。异常测量（编辑态下沉 / dock 收起 / morph 冻结 /
        // 转屏 insets 归零）一律不采纳，沿用上一次 —— 否则底栏与 mini 会被永久推歪
        // （2026-12-10 用户「底栏被往下压了，重启又正常」，详见 BottomBarHeightGuard）。
        //
        // 初值按 rc06 真实口径（54 + max(24dp, 导航条)）再扣掉 nudge —— 首帧测量不可信时
        // 用它兜底，与真实布局只差亚像素级，mini 的 8dp 间距不会在首帧被吃掉
        // （2026-12-19 用户截图「这位用户的 mini 贴到底栏了」的根因之一）。
        var lastGoodHeight by remember {
            mutableStateOf(
                designBottomBarHeight(GlassNavigationBarDefaults.Height, navBarPadding) -
                    if (keepBottomNudge) BottomBarBottomNudge else 0.dp
            )
        }
        // 窗口高度变化（转屏 / 分屏 / 折叠屏展开）时：onGloballyPositioned 的 lambda 捕获了
        // windowHeightPx，Modifier 更换后 Compose 会重新回调一次，无需额外触发。
        Box(
            modifier = modifier
                .fillMaxWidth()
                .then(
                    // 竖屏底栏屏蔽横向系统 inset（见 consumeHorizontalInsets 的注释）：
                    // GlassNavigationBar 内部的横向 padding 是硬编码的，库没开关；在外层
                    // 消费掉 displayCutout ∪ navigationBars 的 Horizontal 部分，玻璃胶囊
                    // 就拿到 0 横向 inset，左右边距回归 pure 22dp，与 mini 播放器同源。
                    if (!consumeHorizontalInsets) {
                        Modifier.consumeWindowInsets(
                            WindowInsets.displayCutout
                                .union(WindowInsets.navigationBars)
                                .only(WindowInsetsSides.Horizontal)
                        )
                    } else {
                        Modifier
                    },
                )
                .onGloballyPositioned { coords ->
                    // 窗口高度还没就绪（首次组合 containerSize 可能为 0）：此时算出的
                    // 距离恒为 0 甚至负数，必须跳过，否则会把初值当成"实测"污染 lastGoodHeight。
                    if (windowHeightPx <= 0f) return@onGloballyPositioned
                    // 上报「胶囊**可见上沿**到窗口底」的距离，mini 播放器直接用它定位。
                    //
                    // ⚠️ 必须减掉 [BottomBarBottomNudge]。胶囊是用 offset 在容器内下压的，
                    // offset 只改绘制位置、不改容器边界，所以这里量到的是**容器**上沿
                    // （固定 = 胶囊高度 + 官方底距，与 nudge 无关）；而 mini 要避开的是
                    // 胶囊**看得见**的那条边，它比容器上沿低 nudge。
                    // 不减的话 nudge 只动胶囊、mini 永远钉在原地：nudge=10 时两者间隙 8dp，
                    // nudge=2 时贴死 —— 2026-12-19 用户两张截图「你调错了，现在只有底栏被改变了」
                    // 的根因。减掉之后，无论 nudge 取多少，mini 都跟着胶囊一起走。
                    val topInWindow = coords.positionInWindow().y
                    val distanceFromBottom =
                        (windowHeightPx - topInWindow).coerceAtLeast(0f)
                    val measured = with(density) { distanceFromBottom.toDp() } -
                        if (keepBottomNudge) BottomBarBottomNudge else 0.dp
                    val accepted = acceptBottomBarHeight(
                        previous = lastGoodHeight,
                        measured = measured,
                        capsuleHeight = GlassNavigationBarDefaults.Height,
                        navBarInset = navBarPadding,
                    )
                    if (accepted != lastGoodHeight) lastGoodHeight = accepted
                    onHeightChange?.invoke(accepted)
                }
                .then(
                    if (showFadeMask) {
                        Modifier.drawBehind {
                            // 向上多画 BottomBarFadeExtra，渐变才有淡出的行程。
                            val extra = BottomBarFadeExtra.toPx()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    1f to fadeColor,
                                    startY = -extra,
                                    endY = size.height
                                ),
                                topLeft = Offset(0f, -extra),
                                size = Size(size.width, size.height + extra)
                            )
                        }
                    } else {
                        Modifier
                    },
                )
        ) {
            GlassNavigationBar(
                items = items.map { item ->
                    GlassNavigationItem(
                        icon = item.icon,
                        label = item.label,
                        contentDescription = item.label,
                        // 数字角标走 miuix 自带的 Badge（内部 BadgedBox 贴到图标右上角）；
                        // 99 以上封顶，避免胶囊里被撑开
                        badge = if (item.badge > 0) {
                            {
                                Badge {
                                    Text(if (item.badge > 99) "99+" else item.badge.toString())
                                }
                            }
                        } else {
                            null
                        },
                    )
                },
                selectedIndex = selectedIndex,
                onSelect = { index -> items.getOrNull(index)?.let { onItemClick(it.id) } },
                backdrop = miuixBackdrop,
                material = navMaterial,
                // 左右 16dp（MIUIX 标准）。底距由 GlassNavigationBar 自带的
                // defaultWindowInsetsPadding 让开导航条（rc06 起固定 max(24dp, 导航条)），
                // 这里再用 offset 在官方新底距之上整体下压 1dp（2026-12-19 用户口径：
                // 「官方做了下移调整，那我们的就调回来吧。不过在这个基础上再下移 1dp」）。
                //
                // 用 offset 而不是负 bottom padding：负 padding 会让胶囊超出父容器
                // 的测量边界，在某些布局里被裁掉下缘；offset 只改绘制位置，不参与测量。
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (keepBottomNudge) {
                            Modifier.offset(y = BottomBarBottomNudge)
                        } else {
                            Modifier
                        },
                    )
                    .padding(horizontal = glassHorizontalPadding ?: BottomBarHorizontalPadding),
                trailingAction = trailingAction,
                defaultWindowInsetsPadding = defaultWindowInsetsPadding,
            )
        }
        return
    }

    // 回落：低版本（< API 33，没有运行时着色器）时，沿用原来的纯色实现。
    LaunchedEffect(barHeight, navBarPadding) {
        onHeightChange?.invoke(barHeight + navBarPadding)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight + navBarPadding)
            .then(
                if (Build.VERSION.SDK_INT >= 33 &&
                    miuixBackdrop != null && blurColors != null
                ) {
                    Modifier.textureBlur(
                        backdrop = miuixBackdrop,
                        shape = shape,
                        colors = blurColors
                    )
                } else {
                    Modifier.clip(shape).background(containerColor)
                }
            )
    ) {
        HorizontalDivider(
            modifier = Modifier.fillMaxWidth(),
            color = MiuixTheme.colorScheme.outline.copy(alpha = 0.5f)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val position = selectedPosition ?: selectedIndex.toFloat()
            items.forEachIndexed { index, item ->
                val distance = abs(position - index.toFloat()).coerceIn(0f, 1f)
                val fraction = FastOutSlowInEasing.transform(1f - distance)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(barHeight),
                    contentAlignment = Alignment.Center
                ) {
                    LegacyBottomBarItem(
                        icon = item.icon,
                        label = item.label,
                        selected = item.id == selectedId,
                        activeFraction = fraction,
                        onClick = { onItemClick(item.id) }
                    )
                    if (item.badge > 0) {
                        Badge(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 10.dp),
                        ) {
                            Text(if (item.badge > 99) "99+" else item.badge.toString())
                        }
                    }
                }
            }
        }
    }
}

/**
 * 「高级材质关闭」时所有悬浮玻璃控件（底栏 / mini 播放器 / 搜索按钮 / 左侧栏…）
 * 退化成实色后所用的颜色 —— **单一来源**。
 *
 * 2026-12-14 用户「配色逻辑有问题，全部改成大屏时可折叠左侧栏的配色，这个配的主题色是对的」：
 * 左侧栏（`GlassNavigationRail`）在 backdrop 为空时自行退化为 `surfaceContainer`，
 * 这是 miuix 官方给「玻璃不可用」准备的实色档，随主题色板走。
 * 此前底栏 / mini 用的是 `background`（页面底色，胶囊会"融"进页面里没有层次），
 * 横屏底栏又用 `surfaceContainer`，三处口径不一致。
 *
 * 凡是关闭态要给实色的地方都取这一个值，不要再各处手写颜色。
 */
@Composable
internal fun solidGlassFallbackColor(): Color = MiuixTheme.colorScheme.surfaceContainer

/**
 * 悬浮玻璃胶囊（底栏 / mini / 横屏底栏 / 评论栏 / 编辑底栏）**能否走玻璃渲染**的统一判定。
 *
 * 2026-12-14 用户「有做低安卓版本时自动降级吗」：此前各处的门是 `SDK >= 33`，
 * 而关闭高级材质只换材质、不改门 —— 两条降级路径各走各的：低版本走自绘
 * `background(surface)`，关闭态走 `solidGlassMaterial(surfaceContainer)`，
 * 同样是"实色"却不同色（mini 尤其明显，比左侧栏亮一档）。
 *
 * 现在把两种情况收成一条：**低版本**或**关闭高级材质**都不进玻璃路径，
 * 由调用方用 [solidGlassFallbackColor] 画同一个实色。
 * 低版本上即便开着开关，效果也与手动关闭完全一致。
 */
@Composable
internal fun glassCapsuleAvailable(): Boolean =
    LocalAdvancedMaterialEnabled.current && Build.VERSION.SDK_INT >= 33

/**
 * 「高级材质关闭」时悬浮胶囊（底栏 / mini 播放器）的**不透明实色材质**。
 *
 * 2026-12-13 用户「底栏没必要变回连底，直接从模糊变成实色就行了」：
 * 关闭态仍用 miuix 的玻璃组件画胶囊（形态、边距、描边、投影、动画全保留），
 * 只把三层材质全部换成不透明 [color]、`SrcOver` 混合 ——
 * 三层都给满是为了不依赖库内部的层数与混合顺序，任何一层生效都能得到纯实色。
 *
 * 颜色请传 [solidGlassFallbackColor]，全 App 同一档。
 */
internal fun solidGlassMaterial(color: Color): GlassMaterial {
    val solid = GlassColorLayer(color = color, mode = GlassColorBlendMode.SrcOver)
    return GlassMaterial(
        blurRadius = 0.dp,
        first = solid,
        second = solid,
        third = solid,
    )
}

@Composable
private fun LegacyBottomBarItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    activeFraction: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = lerp(
        MiuixTheme.colorScheme.onSurfaceContainerVariant,
        MiuixTheme.colorScheme.onSurfaceContainer,
        activeFraction
    )

    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            color = contentColor,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
