package com.sennagiapp.mgaide.ui.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.i18n.tr
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.utils.SinkFeedback
import top.yukonga.miuix.kmp.utils.pressable
import kotlin.math.abs

// ────────────────────────────────────────────────────────────────────────────
// 年度总结 A26 版 · 骨架
//
// 视觉：设计稿 390×844 坐标系（每页元素绝对定位），整体按容器宽等比缩放、竖直居中。
// 背景：播放界面同款彩色流光（DynamicFlowBackground，COLOR_FLOW 深色档），由外层常驻铺底。
//
// 2026-12-17 用户「改成最原始的上下滑动切页，不要动效，不要数据变化特效、
// 不要专辑图缩放动效，所有内容都先静止」——本文件原先那套 320ms 补间 + 逐元素
// 入场（ArEnterState）+ 数字滚动 + 封面缩放 + 雷达淡入全部删除，只留两件事：
//   1. 上下滑动切页（跟手 → 松手补完，唯一状态是「当前页的竖直偏移」）；
//   2. 雷达同好头像的缓慢公转（用户上一轮明确要的「慢慢旋转」，保留）。
// 其余一切都是终态：没有 alpha 渐变、没有 scale、没有 delay。
// ────────────────────────────────────────────────────────────────────────────

/** 划页物理参数。 */
typealias ArEasing = (Float) -> Float

/** 显式构造函数对象，避免未实现 Function1 的 Easing 被直接强转成 (Float)->Float。 */
private fun cubicAr(x1: Float, y1: Float, x2: Float, y2: Float): ArEasing {
    val easing = CubicBezierEasing(x1, y1, x2, y2)
    return { f: Float -> easing.transform(f) }
}

internal object ArSwipe {
    /** 松手时的翻页阈值（占一页高度）。 */
    const val THRESHOLD = 0.40f
    /** 松手后补完/回弹的时长；线性，不做缓动，避免「先复位再闪现」的观感。 */
    const val COMMIT_MS = 220
    /** 快速甩动速度门槛（dp/s）：高于它不论位移是否过阈值都翻页。 */
    const val FLING_DP_S = 900f
}

/** 设计稿 390×844 坐标系。 */
internal object ArMetrics {
    const val W = 390f
    const val H = 844f
    /** 平板判定阈值（dp）：容器最短边 ≥ 此值时缩放封顶 [TABLET_MAX_SCALE]（手机不封顶，按宽度铺满）。 */
    const val TABLET_MIN_DP = 600f

    /** 平板上 390 画布的放大上限：再大字号就显巨大，且两侧只剩空白。 */
    const val TABLET_MAX_SCALE = 1.25f
}

/** 设计稿白色体系（底色为流光，统一白字 + 白透明层）。 */
internal object ArColor {
    val White = Color.White
    val White50 = Color.White.copy(alpha = 0.50f)
    val White60 = Color.White.copy(alpha = 0.60f)
    val White64 = Color.White.copy(alpha = 0.64f)
    val White68 = Color.White.copy(alpha = 0.68f)
    val White72 = Color.White.copy(alpha = 0.72f)
    val White80 = Color.White.copy(alpha = 0.80f)
    val White82 = Color.White.copy(alpha = 0.82f)
    val White84 = Color.White.copy(alpha = 0.84f)
    val White86 = Color.White.copy(alpha = 0.86f)
    val White88 = Color.White.copy(alpha = 0.88f)
    val White90 = Color.White.copy(alpha = 0.90f)
    val White92 = Color.White.copy(alpha = 0.92f)
    val White95 = Color.White.copy(alpha = 0.95f)
    val White97 = Color.White.copy(alpha = 0.97f)
    val Card = Color.White.copy(alpha = 0.10f)
    val CardSoft = Color.White.copy(alpha = 0.08f)
    val CardFaint = Color.White.copy(alpha = 0.07f)
    val CardMid = Color.White.copy(alpha = 0.09f)
    val Hair = Color.White.copy(alpha = 0.16f)
    val Divider = Color.White.copy(alpha = 0.18f)
    val Warm = Color(0xFFFFB86A)
    val Track = Color.White.copy(alpha = 0.28f)
    val TrackDim = Color.White.copy(alpha = 0.07f)
    val Ink = Color(0xFF1A1440)
    val CtaInk = Color(0xFF2A1030)
}

// ────────────────────────────────────────────────────────────────────────────
// 页面到达后的入场（2026-12-17 用户逐项恢复的三种动效）
//
// 划页本身仍是「跟手拖动 → 线性补完」，不引入回弹/缩放。页面内动效只由「到达代数」驱动：
// 页槽每次成为当前页（arrive）就在自己的 [ArArrival] 上 +1，页面里用
// [arEnterProgress] 订阅它，从 0 播到 1，播完即为终态。
// 未到达（含作为邻居页正被滑入时）进度恒为 0 —— 所以单曲页滑动时只有居中静默的小封面。
// ────────────────────────────────────────────────────────────────────────────

internal object ArMotion {
    /** 数字 count-up 时长（沿用厦门页百分比数字那套：700ms 缓出）。 */
    const val COUNT_MS = 700
    /** 数字 count-up 起始延迟：到达后再起跳。 */
    const val COUNT_DELAY_MS = 140f
    /** 单曲页封面从居中小图放大到终态。 */
    const val COVER_EXPAND_MS = 460
    /** 单曲页封面放大之后文字再浮现。 */
    const val TEXT_DELAY_MS = 240f
    const val TEXT_MS = 380
    /** 缓出（0.33, 0, 0.2, 1）——厦门页百分比数字那条曲线。 */
    val EaseOutSoft: ArEasing = cubicAr(0.33f, 0f, 0.2f, 1f)
}

@Stable
internal class ArArrival {
    /** 到达代数：每次「成为当前页」+1；页面内动效据此重播。 */
    var generation by mutableIntStateOf(0)
        internal set

    internal fun arrive() {
        generation++
    }
}

internal val LocalArArrival = staticCompositionLocalOf<ArArrival?> { null }

/**
 * 页内入场进度 0→1：在当前页到达时开始（延迟 [delayMs]、时长 [durationMs]、缓动 [easing]）。
 * 不在页槽内（无到达状态）时恒为 1，直接显示终态。
 */
@Composable
internal fun arEnterProgress(
    delayMs: Float = 0f,
    durationMs: Float = ArMotion.COUNT_MS.toFloat(),
    easing: ArEasing = ArMotion.EaseOutSoft,
    enabled: Boolean = true,
): State<Float> {
    val arrival = LocalArArrival.current ?: return remember { mutableFloatStateOf(1f) }
    val gen = arrival.generation
    val anim = remember { Animatable(0f) }
    LaunchedEffect(gen, enabled) {
        anim.snapTo(0f)
        if (gen <= 0 || !enabled) return@LaunchedEffect
        if (delayMs > 0f) kotlinx.coroutines.delay(delayMs.toLong())
        anim.animateTo(1f, tween(durationMs.toInt().coerceAtLeast(1), easing = easing))
    }
    return remember(anim) { derivedStateOf { anim.value } }
}

/** 文字浮现：透明度 [alpha] + 自下而上 [riseDp] 的位移（只刷渲染层）。 */
internal fun Modifier.arFadeRise(alpha: Float, riseDp: Float = 12f): Modifier {
    val a = alpha.coerceIn(0f, 1f)
    return this.graphicsLayer {
        this.alpha = a
        translationY = (1f - a) * riseDp * density
    }
}

/** 设计稿坐标系（390×844）：画布等比缩放，所有坐标用设计稿 dp 直接摆放；
 * 缩放与居中由页根（[ArPageRoot]）的 graphicsLayer 完成，这里不再重复换算。
 *
 * 平板（容器最短边 ≥ [ArMetrics.TABLET_MIN_DP]）走同一套画布，只是缩放封顶 1.25 倍并整体居中，
 * 页面内部不需要感知宽屏 —— 所以这里不区分设备形态。 */
@Stable
internal class ArSpace(
    val density: Float = 1f,
    val scale: Float = 1f,
    val leftDp: Float = 0f,
    val topDp: Float = 0f,
)

internal val LocalArSpace = staticCompositionLocalOf<ArSpace?> { null }

// ────────────────────────────────────────────────────────────────────────────
// 页容器
// ────────────────────────────────────────────────────────────────────────────

/**
 * 年度总结 11 页的上下滑动容器。
 *
 * 全局只有一份状态：[offsetPxState] = 当前页相对屏幕的竖直偏移（负 = 已上移）。
 * - **拖动**：offset 直接跟手（±一页高度封顶；无缩放、无淡出、无橡皮筋）。
 * - **松手**：过 40% 页高或快速甩动 → 线性补完到 ±一页高度，到达后换页、offset 归零；
 *   未过阈值 → 线性补回 0。
 * - **绘制**：当前页与紧邻的一页参与绘制（邻居始终贴在 off ∓ 页高处），其余页 alpha 0。
 *
 * @param pageKey 保留参数：换年/换数据时调用方会变，但页面内容不再有入场动画，
 *   只用于让页槽重组拿到新数据。
 * @param onTap 点击（未拖动）时回调当前页索引
 */
@Composable
internal fun AnnualReviewPager(
    pageCount: Int,
    pageKey: (Int) -> Int,
    coverBitmap: android.graphics.Bitmap? = null,
    state: AnnualPagerState = rememberAnnualPagerState(pageCount),
    isPlaying: Boolean = false,
    onClose: () -> Unit = {},
    onPlayPause: () -> Unit = {},
    onTap: (Int) -> Unit = {},
    onBackgroundReady: () -> Unit = {},
    content: @Composable (index: Int, active: Boolean, settled: Boolean, forward: Boolean) -> Unit,
) {
    val pages = pageCount.coerceAtLeast(1)
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    // 页槽每帧读的状态：拖动/补完只写这里，容器本身不重组。
    val offsetPxState = remember { mutableFloatStateOf(0f) }
    val currentState = remember { mutableIntStateOf(0) }
    val forwardState = remember { mutableStateOf(true) }
    var scrollJob by remember { mutableStateOf<Job?>(null) }
    var litCount by remember(pageCount) { mutableIntStateOf(1) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density
    val pageHpx = containerSize.height.coerceAtLeast(1).toFloat()
    val flingPxS = ArSwipe.FLING_DP_S * density

    fun setOffset(px: Float) {
        offsetPxState.floatValue = px
    }

    /** 松手后的线性补完：把 offset 推到 [targetPx] 再换页（或回弹到 0）。 */
    fun settleTo(targetPx: Float, onArrive: (() -> Unit)? = null) {
        scrollJob?.cancel()
        val from = offsetPxState.floatValue
        if (from == targetPx) {
            onArrive?.invoke()
            return
        }
        scrollJob = scope.launch {
            Animatable(from).animateTo(
                targetValue = targetPx,
                animationSpec = tween(ArSwipe.COMMIT_MS, easing = LinearEasing),
            ) { setOffset(value) }
            setOffset(targetPx)
            onArrive?.invoke()
        }
    }

    fun arrive(to: Int, dir: Int) {
        Snapshot.withMutableSnapshot {
            currentState.intValue = to
            state.current = to
            forwardState.value = dir >= 0
            state.forward = dir >= 0
            setOffset(0f)
            val want = (to + 1).coerceIn(1, pages)
            if (want > litCount) litCount = want
        }
    }

    // 代码驱动翻页（系统返回 / 首页点击）：与手势走同一条补完路径
    LaunchedEffect(state) {
        state.requestAction = { target, dir ->
            if (target !in 0 until pages || target == state.current) {
                false
            } else {
                val h = pageHpx
                scrollJob?.cancel()
                scrollJob = scope.launch {
                    // 同手势路径：目标恒为整页高度，到达时邻居页对齐屏幕，offset 归零后完全连续
                    val targetPx = if (dir >= 0) -h else h
                    Animatable(offsetPxState.floatValue).animateTo(
                        targetValue = targetPx,
                        animationSpec = tween(ArSwipe.COMMIT_MS, easing = LinearEasing),
                    ) { setOffset(value) }
                    arrive(target, dir)
                }
                true
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .onSizeChanged { containerSize = it }
            .pointerInput(pages, pageHpx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    scrollJob?.cancel()
                    // 2026-12-18 用户「左上跳过按钮和最后一页的继续听歌点不动」：
                    // 之前这里直接 drag()，每一帧都 consume —— 叠在 pager 上的可点元素
                    // （页眉关闭钮 / 末页「继续听歌」）能收到 down 但 up 被这里吞掉，
                    // clickable 的 onClick 永远不触发。改为先等手指超过 touchSlop 再接管
                    // 拖动；没超过就是「点一下」，整个手势原样让给子元素。
                    val slop = viewConfiguration.touchSlop
                    var moved = 0f
                    var lastDy = 0f
                    var lastNanos = down.uptimeMillis
                    var velocity = 0f
                    // slop 之前累积的纵向位移，过 slop 的那一帧一次性补上
                    var pendingY = 0f
                    var pastSlop = false
                    drag(down.id) { change ->
                        val delta = change.positionChange()
                        moved += abs(delta.y) + abs(delta.x)
                        if (!pastSlop) {
                            // 还没过 slop：不消费，让 clickable 有机会在 up 时触发
                            if (moved < slop) {
                                pendingY += delta.y
                                return@drag
                            }
                            pastSlop = true
                        }
                        change.consume()
                        if (delta.y != 0f) {
                            // 速度只用来判「快速甩动」；用位移差/时间差粗算，够稳且不引入额外依赖。
                            val dt = (change.uptimeMillis - lastNanos).coerceAtLeast(1L)
                            velocity = (delta.y / dt) * 1000f
                            lastNanos = change.uptimeMillis
                            lastDy = delta.y
                            // 首尾页不越界：首页下滑 / 末页上滑都不跟手（避免拖出空白再弹回）
                            val cur = state.current
                            val minOff = if (cur == pages - 1) 0f else -pageHpx
                            val maxOff = if (cur == 0) 0f else pageHpx
                            val dy = delta.y + pendingY
                            pendingY = 0f
                            setOffset((offsetPxState.floatValue + dy).coerceIn(minOff, maxOff))
                        }
                    }
                    // 没过 slop 就松手 = 点一下：不消费 up，让子元素的 clickable 自己处理。
                    // 过了 slop 但 offset 几乎没动（比如点在按钮上轻微抖动）也交给子元素，
                    // 这样 clickable 的 up 不会被下面的翻页逻辑抢走。
                    if (!pastSlop) return@awaitEachGesture
                    val off = offsetPxState.floatValue
                    val dist = abs(off)
                    if (dist <= 0.01f && moved < viewConfiguration.touchSlop * 2f) {
                        onTap(state.current)
                        return@awaitEachGesture
                    }
                    val cur = state.current
                    val threshold = pageHpx * ArSwipe.THRESHOLD
                    when {
                        // 上滑 = 前进；末页不再回绕到首页（到头即回弹）
                        lastDy < 0f || off < 0f -> {
                            val go = cur < pages - 1 && (dist > threshold || velocity < -flingPxS)
                            if (go) {
                                // 目标必须是整页高度：到达时邻居页正好对齐屏幕，arrive 把 offset 归零
                                // 后画面完全连续。若按「剩余距离」算，划得越用力目标越接近 0，
                                // 就会先往回弹再切页。
                                settleTo(-pageHpx) { arrive(cur + 1, 1) }
                            } else {
                                settleTo(0f)
                            }
                        }
                        lastDy > 0f || off > 0f -> {
                            val go = cur > 0 && (dist > threshold || velocity > flingPxS)
                            if (go) {
                                settleTo(pageHpx) { arrive(cur - 1, -1) }
                            } else {
                                settleTo(0f)
                            }
                        }
                        else -> setOffset(0f)
                    }
                }
            },
    ) {
        // 背景：播放界面同款「彩色流光」（DynamicFlowBackground / COLOR_FLOW）深色档：
        // 年度单曲封面 2.5× 饱和 → 三层旋转漂移 → mesh 扭曲 → 模糊 30fps 输出，
        // 帧状态提到本层（整屏共用一份），不随页面滑动；无封面时走组件自带深色兜底。
        val dynamicFlowState = com.sennagiapp.mgaide.ui.components.bg.rememberDynamicFlowBackgroundState()
        com.sennagiapp.mgaide.ui.components.bg.DynamicFlowBackground(
            state = dynamicFlowState,
            artwork = coverBitmap,
            animate = true,
            modifier = Modifier.fillMaxSize(),
            dark = true,
            onFrameReady = onBackgroundReady,
        )

        // 画布 390×844 等比适配容器（取宽高比例的较小值），水平+竖直居中。
        // 手机：竖屏按宽度铺满。平板（容器最短边 ≥ [ArMetrics.TABLET_MIN_DP]）：若继续按宽度
        // 铺满会放大到 2 倍以上、字号巨大且两侧大片空白，所以缩放封顶 [ArMetrics.TABLET_MAX_SCALE]，
        // 下限 1 保证横屏（按高度算会 < 1）时不比手机还小；两侧留流光。
        val containerWDp = containerSize.width / density
        val containerHDp = containerSize.height / density
        val fitScale = minOf(containerWDp / ArMetrics.W, containerHDp / ArMetrics.H)
        val isTablet = minOf(containerWDp, containerHDp) >= ArMetrics.TABLET_MIN_DP
        val scale = if (isTablet) {
            fitScale.coerceIn(1f, ArMetrics.TABLET_MAX_SCALE)
        } else {
            fitScale.coerceAtLeast(0.01f)
        }
        val leftPx = (containerSize.width - ArMetrics.W * density * scale) / 2f
        val topPx = (containerSize.height - ArMetrics.H * density * scale) / 2f
        val space = ArSpace(density, scale, leftPx / density, topPx / density)

        // 位移在 ArPageSlot 的 graphicsLayer 里直接读偏移状态计算，容器不因拖动而重组。
        val slotFrame = ArSlotFrame(
            pageHpxPx = pageHpx,
            offsetPxState = offsetPxState,
            currentState = currentState,
            forwardState = forwardState,
        )
        ArPageHost(
            pages = pages,
            pageKey = pageKey,
            space = space,
            frame = slotFrame,
            content = content,
        )
        // 常驻页眉：miuix 顶栏按钮（关闭 / 播放暂停）+ 进度条与标题，不随页动
        // 2026-12-18 用户「顶部的进度条，要跟随页面而变化，往后走要跟着减」：
        // 原先传的是 litCount（到过的最远页，只增不减），回退时进度条不缩。
        // 改为直接读 currentState（当前页），每帧在 lambda 里取值，不触发页眉重组。
        AnnualReviewHeader(
            lit = { currentState.intValue + 1 },
            total = pages,
            isPlaying = isPlaying,
            onClose = onClose,
            onPlayPause = onPlayPause,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp),
        )
    }
}

/** 划页外部控制状态（系统返回 / 首页点击等）。 */
@Stable
internal class AnnualPagerState(pageCount: Int) {
    var pageCount by mutableIntStateOf(pageCount.coerceAtLeast(1))
    var current by mutableIntStateOf(0)
        internal set
    /** 最近一次到达的方向：true = 前进（含末页→首页回绕）。 */
    var forward by mutableStateOf(true)
        internal set
    /** 首屏交互（拖动 / 点击）是否已发生。 */
    var interacted by mutableStateOf(false)
        internal set
    internal var requestAction: ((target: Int, dir: Int) -> Boolean)? = null

    /** 以 [dir]（1 前进 / -1 后退）翻到 [target]。 */
    fun move(target: Int, dir: Int) {
        if (requestAction?.invoke(target, dir) == true) interacted = true
    }
}

@Composable
internal fun rememberAnnualPagerState(pageCount: Int): AnnualPagerState =
    remember { AnnualPagerState(pageCount) }.also { it.pageCount = pageCount }

/**
 * 页槽每帧读取的状态集合：拖动/补完只写这些 Snapshot 状态，页槽的 graphicsLayer 直接订阅，
 * 容器本身不重组。
 */
@Stable
internal class ArSlotFrame(
    val pageHpxPx: Float,
    val offsetPxState: State<Float>,
    val currentState: State<Int>,
    val forwardState: State<Boolean>,
)

/**
 * 页槽宿主：只组合「当前页 + 下一页（预载）」；下滑回滚时按需临时组合上一页。
 * 翻过去的旧页离开组合即释放（图片、动画与数字状态一并回收），
 * 回滚时重新组合、到达代数从 0 起，入场动画与计数完整重播。
 */
@Composable
private fun ArPageHost(
    pages: Int,
    pageKey: (Int) -> Int,
    space: ArSpace,
    frame: ArSlotFrame,
    content: @Composable (index: Int, active: Boolean, settled: Boolean, forward: Boolean) -> Unit,
) {
    val cur = frame.currentState.value
    val dragBack by remember(frame) {
        derivedStateOf { frame.offsetPxState.value > 0f }
    }
    val slots = buildList {
        add(cur)
        if (cur + 1 < pages) add(cur + 1)
        if (dragBack && cur - 1 >= 0) add(cur - 1)
    }.sorted()
    for (i in slots) {
        key("p-$i") {
            ArPageSlot(
                index = i,
                pageKey = pageKey(i),
                space = space,
                frame = frame,
                content = content,
            )
        }
    }
}

/**
 * 单页槽：由 [ArPageHost] 按需组合/释放。位移完全由 [ArSlotFrame.offsetPxState] 决定，
 * 没有缩放、没有淡出、没有入场动画 —— 松手补完的最后一帧与到达后的第一帧位移值都是 0，天然连续。
 */
@Composable
private fun ArPageSlot(
    index: Int,
    pageKey: Int,
    space: ArSpace,
    frame: ArSlotFrame,
    content: @Composable (index: Int, active: Boolean, settled: Boolean, forward: Boolean) -> Unit,
) {
    val isCurrent = index == frame.currentState.value
    val forward = frame.forwardState.value
    // 到达代数放在 key(pageKey) 之外：数据/年份变化导致内容子树重建时，不重新触发到达动画。
    val arrival = remember { ArArrival() }
    LaunchedEffect(isCurrent) { if (isCurrent) arrival.arrive() }
    // pageKey 只用于换年时重置页内状态；数据更新不该换 key（换 key 会重建页面里的
    // 入场进度 Animatable → 动画从 0 重播）。
    key(pageKey) {
        // derivedStateOf：拖动中 offset 每帧都变，但 settled 只在真假翻转时通知重组
        val settledState = remember {
            derivedStateOf { index == frame.currentState.value && frame.offsetPxState.value == 0f }
        }
        CompositionLocalProvider(LocalArSpace provides space, LocalArArrival provides arrival) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val cur = frame.currentState.value
                        val off = frame.offsetPxState.value
                        val h = frame.pageHpxPx
                        // 邻居：off<0（上滑前进）时是下一页，贴在自己下方 h 处；
                        // off>0（下滑后退）时是上一页，贴在自己上方 -h 处。
                        val nbr = if (off < 0f) cur + 1 else cur - 1
                        translationY = when {
                            index == cur -> off
                            index == nbr -> off + if (off < 0f) h else -h
                            else -> 0f
                        }
                        // 只有当前页与紧邻的一页参与绘制，其余页整页不可见。
                        alpha = if (index == cur || index == nbr) 1f else 0f
                    },
            ) {
                content(index, isCurrent, settledState.value, forward)
            }
        }
    }
}

/** 页眉圆形按钮（40dp，miuix 按压下沉反馈，禁用原生 ripple）。 */
@Composable
private fun ArHeaderIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
            .pressable(interactionSource = interaction, indication = SinkFeedback())
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** 常驻页眉：miuix 顶栏按钮（左关闭 / 右播放暂停）+ 进度条 + 图标 + 标题。 */
@Composable
private fun AnnualReviewHeader(
    lit: () -> Int,
    total: Int,
    isPlaying: Boolean,
    onClose: () -> Unit,
    onPlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp),
    ) {
        // 顶栏：左关闭 / 中标题 / 右播放暂停（标题并入按钮行，避免页眉增高后压到页标题）
        Row(
            modifier = Modifier.fillMaxWidth().height(40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ArHeaderIconButton(
                onClick = onClose,
                contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
            ) {
                Icon(
                    imageVector = MgaideIcons.Close,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.95f),
                    modifier = Modifier.size(22.dp),
                )
            }
            Row(
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(R.drawable.annual_hdr_icon),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp).clip(RoundedCornerShape(4.dp)),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tr(
                        "MG Aide 2026 年度使用报告",
                        ja = "MG Aide 2026 年間利用レポート",
                        en = "MG Aide 2026 Year in Review",
                        hk = "MG Aide 2026 年度使用報告",
                    ),
                    fontSize = 14.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.97f),
                    maxLines = 1,
                    softWrap = false,
                )
            }
            ArHeaderIconButton(
                onClick = onPlayPause,
                contentDescription = if (isPlaying) {
                    tr("暂停", ja = "一時停止", en = "Pause", hk = "暫停")
                } else {
                    tr("播放", ja = "再生", en = "Play", hk = "播放")
                },
            ) {
                Icon(
                    painter = painterResource(
                        if (isPlaying) R.drawable.mg_ic_player_pause else R.drawable.mg_ic_player_play,
                    ),
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.95f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        // 进度条：在顶栏按钮下方（左右各缩 6dp，合计与原 22dp 页边距一致）
        BoxWithConstraints(modifier = Modifier.padding(horizontal = 6.dp).fillMaxWidth().height(6.dp)) {
            val gap = 4.dp
            val segW = (maxWidth - gap * (total - 1)) / total
            val litColor = Color.White.copy(alpha = 0.95f)
            val dimColor = Color.White.copy(alpha = 0.30f)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                repeat(total) { i ->
                    // 亮度在 draw 阶段读 lit()：翻页时每段颜色随当前页即时切换并
                    // 以 animateValueAsState 做短过渡（往后走减、往前走增都跟手）。
                    val targetAlpha = if (i < lit()) litColor.alpha else dimColor.alpha
                    val alpha by animateFloatAsState(
                        targetValue = targetAlpha,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        label = "arSegAlpha",
                    )
                    Box(
                        modifier = Modifier
                            .width(segW)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = alpha)),
                    )
                }
            }
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────
// 设计稿坐标系容器与放置
// ────────────────────────────────────────────────────────────────────────────

/** 一页的根：390×844 设计稿画布按容器等比缩放并居中（手机铺满宽；平板封顶 1.25 倍，两侧留流光）。 */
@Composable
internal fun ArPageRoot(content: @Composable BoxScope.() -> Unit) {
    val sp = LocalArSpace.current
    Box(
        modifier = Modifier
            .wrapContentSize(Alignment.TopStart, unbounded = true)
            .graphicsLayer {
                if (sp != null) {
                    scaleX = sp.scale
                    scaleY = sp.scale
                    translationX = sp.leftDp * density
                    // 2026-12-17 用户：顶部加了按钮，页眉与下方内容重叠 → 全部页面内容整体下移 10dp
                    translationY = (sp.topDp + 10f) * density
                }
                transformOrigin = TransformOrigin(0f, 0f)
            }
            .size(ArMetrics.W.dp, ArMetrics.H.dp),
        content = content,
    )
}

/** 设计稿坐标：左上角 (x, y)，可选宽高（设计稿 390×844 坐标系，整页统一缩放）。 */
@Composable
internal fun Modifier.arPlace(x: Float, y: Float, w: Float? = null, h: Float? = null): Modifier {
    var m: Modifier = this
        .wrapContentSize(Alignment.TopStart, unbounded = true)
        .offset(x.dp, y.dp)
    if (w != null) m = m.then(Modifier.width(w.dp))
    if (h != null) m = m.then(Modifier.height(h.dp))
    return m
}

/** 胶囊按钮（收尾页 cta：56 高、28 圆角、16sp/700）。 */
@Composable
internal fun ArPillButton(
    text: String,
    primary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(160, easing = cubicAr(0.23f, 1f, 0.32f, 1f)),
        label = "ar-pill",
    )
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(28.dp))
            .background(if (primary) Color.White.copy(alpha = 0.96f) else Color.White.copy(alpha = 0.16f))
            .then(
                if (primary) Modifier
                else Modifier.border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(28.dp))
            )
            // 非当前页的页槽虽然 alpha=0 仍参与命中测试：按钮必须按当前页启停，
            // 否则别的页面点到同一位置（隐形的「继续听歌」）会被误触退出年度总结。
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            fontWeight = FontWeight.Bold,
            color = if (primary) ArColor.CtaInk else Color.White,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Cover 图（coil，crop）。 */
@Composable
internal fun ArCoverImage(url: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val req = remember(url) {
        coil.request.ImageRequest.Builder(context).data(url).crossfade(true).build()
    }
    coil.compose.AsyncImage(
        model = req,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

/**
 * 头像 URL 兜底规范化：
 * - 明文 `http://` 会被 `usesCleartextTraffic=false`（networkSecurityConfig）拦下，Coil 永远加载失败；
 *   毛怪 CDN / 官网同时支持 https，这里对 2550505 域名自动升级。
 * - 协议相对 `//host/...` 补 `https:`；纯路径补 `https://2550505.com`。
 */
private fun normalizeAvatarUrl(raw: String): String =
    com.sennagiapp.mgaide.data.radar.normalizeRadarAvatarUrl(raw)

/**
 * 圆形头像：空白 URL / 相对路径 / http 失效链接自动纠正，加载失败时回落品牌图标，
 * 不再留下一颗空灰圆（2026-12-17 用户反馈「雷达页头像加载失败」）。
 */
@Composable
internal fun ArAvatar(url: String, size: Float, modifier: Modifier = Modifier) {
    val fixed = remember(url) { normalizeAvatarUrl(url) }
    var failed by remember(fixed) { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        if (fixed.isNotBlank() && !failed) {
            val context = LocalContext.current
            val req = remember(fixed) {
                coil.request.ImageRequest.Builder(context).data(fixed).crossfade(true).build()
            }
            coil.compose.AsyncImage(
                model = req,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onState = { st ->
                    when (st) {
                        is coil.compose.AsyncImagePainter.State.Error -> failed = true
                        is coil.compose.AsyncImagePainter.State.Success -> failed = false
                        else -> Unit
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (fixed.isBlank() || failed) {
            Image(
                painter = painterResource(R.drawable.annual_hdr_icon),
                contentDescription = null,
                modifier = Modifier.size((size * 0.58f).dp),
            )
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────
// 数字
// ────────────────────────────────────────────────────────────────────────────

/**
 * 大数字：页面到达后从 0 数到 [target]（时长/缓动沿用厦门页百分比数字那套）。
 *
 * - 数字本身是**单段文本**，只是把字符串换成当前计数，绝不做竖向滚轮 —— 不会出现
 *   「上下两行重叠」的老问题。
 * - 宽度锁定为终值文本（tnum 等宽）的测量宽，计数过程中后面的单位/说明不会左右跳动。
 */
@Composable
internal fun ArNumber(
    target: Long,
    size: Float,
    lineHeight: Float,
    weight: Int,
    color: Color = Color.White,
    groupedFormat: Boolean = true,
    align: TextAlign = TextAlign.Start,
    delayMs: Float = ArMotion.COUNT_DELAY_MS,
    durationMs: Float = ArMotion.COUNT_MS.toFloat(),
    progress: State<Float>? = null,
    modifier: Modifier = Modifier,
) {
    val entered = arEnterProgress(delayMs, durationMs)
    val v = (progress ?: entered).value.coerceIn(0f, 1f)
    val cur = (target * v).toLong().coerceIn(0L, target)
    val finalText = if (groupedFormat) "%,d".format(target) else target.toString()
    val curText = if (groupedFormat) "%,d".format(cur) else cur.toString()
    val style = remember(size, lineHeight, weight, color, align) {
        TextStyle(
            fontSize = size.sp,
            lineHeight = lineHeight.sp,
            fontWeight = FontWeight(weight),
            color = color,
            textAlign = align,
            fontFeatureSettings = "tnum",
        )
    }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val finalWDp = remember(finalText, style) {
        with(density) {
            measurer.measure(finalText, style, softWrap = false, maxLines = 1).size.width.toDp()
        }
    }
    val slotAlign = when (align) {
        TextAlign.Center -> Alignment.Center
        TextAlign.End, TextAlign.Right -> Alignment.CenterEnd
        else -> Alignment.CenterStart
    }
    Box(modifier = modifier.width(finalWDp), contentAlignment = slotAlign) {
        Text(
            text = curText,
            style = style,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Visible,
        )
    }
}

/** 圆环（12 点起顺时针，[progress] 0..1 由调用方直接给终值；轨道 + 前景）。 */
@Composable
internal fun ArProgressRing(
    progress: Float,
    diameter: Float,
    stroke: Float,
    track: Color,
    fill: Color,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(
        modifier = modifier
            .size(diameter.dp)
            .drawBehind {
                val sw = stroke.dp.toPx()
                val inset = sw / 2f
                val arcSize = Size(this.size.width - sw, this.size.height - sw)
                drawArc(
                    color = track,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(sw, cap = StrokeCap.Round),
                )
                drawArc(
                    color = fill,
                    startAngle = -90f,
                    sweepAngle = 360f * progress.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(sw, cap = StrokeCap.Round),
                )
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** 雷达环绕头像的布局常量（设计稿 390×844 坐标）。圆心 (195, 362.5) 是原中心头像的位置。 */
internal object ArRadar {
    const val CX = 195f
    const val CY = 362.5f
    const val CENTER = 81f
    const val AVATAR = 34f
    const val RING = 78f
    const val MAX = 8
    const val PERIOD_MS = 26000
}

/** 开场扫描雷达的绿色（与工具页雷达图标同色系）。 */
internal val ArRadarGreen = Color(0xFF34D07A)
