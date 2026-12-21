package com.sennagiapp.mgaide.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.animation.splineBasedDecay
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.consumeAllChanges
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs

/**
 * 可缩放分页图（**旧版交互全保留** + 共享元素飞行新增）。
 *
 * 旧版行为（必须保持不变）：
 * - 双指捏合 1–5 倍，带边界钳制；未放大时不抢占 Pager 横向翻页
 * - 双击在 1 倍与 2.6 倍间动画切换
 * - 单击切换顶栏/底栏显隐
 *
 * 新增（共享元素，移植 MG Club）：
 * - **入场飞行**：[srcRect] 非空时，图片从缩略图矩形原地长到全屏居中
 *   （等边方块 → 原比例形变，`clipRect(W(t))` + 等比缩放，全程零重组）
 * - **下拉丢回**：单指向下拖，跟手移动 + 黑幕同步变淡；过阈值归位关闭，未过阈值回弹
 * - **归位飞行**：关闭时飞回 [dismissTarget]（当前页缩略图矩形）
 * - srcRect 为 null（无起点）时退化为旧版的直接显示，行为与旧版一致
 *
 * ⚠️ 所有 per-frame 读取（enter / dragOffset）都在 drawWithContent / graphicsLayer 的
 * 延迟读块里，飞行期间零重组。
 *
 * @param srcRect 缩略图在**查看器容器局部坐标**的矩形；null = 无飞行起点
 * @param viewerOrigin 查看器容器在窗口中的原点（用于把窗口矩形换算成局部矩形）
 * @param enter 共享元素进度 0→1
 * @param dragOffset 下拉丢回手势位移（px，≥0）
 * @param imageAspect 原图宽高比；<=0 时飞行几何未就绪，整帧隐藏位图（避免闪全图）
 * @param aspectSettled 等待期（拿到比例 or 超时）是否已结束
 * @param dismissTarget 归位目标矩形（局部坐标）；非空且 dismissing 时启用归位飞行
 * @param dismissing 是否正在归位关闭
 * @param fadeOutAtEnd 归位末段是否淡出（目标非真实缩略图时）
 */
@Composable
internal fun ViewerZoomableImage(
    url: String,
    onTap: () -> Unit,
    onScaleChanged: (Float) -> Unit,
    srcRect: Rect? = null,
    /**
     * 起点缩略图自身的旋转角（度）。卡片歪着显示时（曲库 playfulGridItemModifier ±6°）必须传：
     * 飞行几何按**轴对齐矩形**算，旋转在 graphicsLayer 里从该角度渐变到 0，
     * 于是"落点与卡片完全重合、飞行途中逐渐摆正"。
     */
    srcRotation: Float = 0f,
    viewerOrigin: Offset = Offset.Zero,
    enter: Animatable<Float, AnimationVector1D>? = null,
    /**
     * 关闭前"先把缩放复原到 1 倍"的进度（1 = 保持当前缩放，0 = 已复原）。
     *
     * 由宿主的 `dismissViewer` 驱动，并且在归位飞行开始**之前**就播完 ——
     * 所以这里的 0 意味着"图片已经是 1 倍居中"，归位飞行只负责位移与形变。
     */
    zoomReset: Animatable<Float, AnimationVector1D>? = null,
    /** 阻尼后的**竖直**位移（保留此名：黑幕/阈值按竖直方向在用） */
    dragOffset: Float = 0f,
    /** 阻尼后的**水平**位移（跟随手指左右推） */
    dragOffsetX: Float = 0f,
    /** 阻尼后的**总位移距离**：缩放/黑幕按它算，保证任意方向手感一致 */
    dragDistance: Float = 0f,
    imageAspect: Float = 0f,
    aspectSettled: Boolean = true,
    /**
     * 起点控件的圆角半径（px）。形变窗口按 `radius × (1 - t)` 收角：
     * 起点是缩略图那个圆角，飞到全屏时归 0（方形）—— 点开/关闭都不会方圆硬切。
     */
    srcCornerRadiusPx: Float = 0f,
    /** 归位目标控件的圆角半径（px）；关闭时用它收角，0 = 方形 */
    dismissCornerRadiusPx: Float = 0f,
    /**
     * 这一页是不是 Pager **稳定停住**的那一页。
     *
     * 用来做"放大着翻页离开后，这页的缩放要复位"：
     * 用 settledPage 而不是 currentPage —— 拖动过半时 currentPage 就变了，
     * 那一刻旧页还在屏幕上滑出去，当场复位会被看见；等停稳再复位它已经在屏幕外了。
     */
    isSettledPage: Boolean = true,
    dismissTarget: Rect? = null,
    dismissing: Boolean = false,
    fadeOutAtEnd: Boolean = false,
    onDragDelta: (dx: Float, dy: Float) -> Unit = { _, _ -> },
    onDismissDragStart: () -> Unit = {},
    onDismissDragEnd: (velocityY: Float) -> Unit = { _ -> },
    /** 原图宽高比回填（解码成功后由调用方记下，飞行几何要用） */
    onAspect: (Float) -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    var scale by remember(url) { mutableFloatStateOf(1f) }
    var offset by remember(url) { mutableStateOf(Offset.Zero) }
    var containerSize by remember(url) { mutableStateOf(IntSize.Zero) }
    var doubleTapJob by remember(url) { mutableStateOf<Job?>(null) }
    // 放大后的"松手惯性滑动"任务：新手指按下 / 双击 / 重新捏合都要先取消它
    var glideJob by remember(url) { mutableStateOf<Job?>(null) }
    // pointerInput 的 lambda 只在 url 变化时重建，直接捕获 imageAspect 会拿到旧值（多半是 0）。
    // 边界计算要用"当前"比例，所以走 rememberUpdatedState。
    val currentAspect by rememberUpdatedState(imageAspect)

    /**
     * 当前缩放下允许的最大位移。
     *
     * ⚠️ 必须以**图片实际占用的矩形**为边界，不能用容器尺寸：
     * 图片是 `ContentScale.Fit` 画在容器里的，宽图上下本来就留白、长图左右本来就留白。
     * 若按容器算，那个方向就能被拖出空白 —— 也就是"能把图片拖到画面之外"。
     *
     * 规则（与系统相册一致）：只有"放大后超出容器的那一半"可以移动；
     * 该方向不溢出时位移恒为 0（只能居中）。
     */
    fun maxOffsetFor(s: Float): Offset {
        val cw = containerSize.width.toFloat()
        val ch = containerSize.height.toFloat()
        if (cw <= 0f || ch <= 0f) return Offset.Zero
        // Fit 后的图片尺寸：与 AsyncImage(ContentScale.Fit) 的布局一致
        val fw: Float
        val fh: Float
        if (currentAspect > 0f) {
            fw = minOf(cw, ch * currentAspect)
            fh = fw / currentAspect
        } else {
            fw = cw
            fh = ch
        }
        return Offset(
            ((fw * s - cw) / 2f).coerceAtLeast(0f),
            ((fh * s - ch) / 2f).coerceAtLeast(0f),
        )
    }

    /**
     * 松手后的惯性滑动（相册同款"还能再滑一段"）。
     *
     * 用**系统同款 fling 物理**（`splineBasedDecay`，就是 RecyclerView / ScrollView
     * 惯性滚动用的那条曲线），而不是自己写几个固定常数：
     * - 滑行距离完全由松手速度决定 —— 轻扫一点点，用力甩能滑很远（没有距离上限）；
     * - 减速率走系统滚动摩擦，手感与列表/相册一致；
     * - `Offset` 二维一起衰减，斜着推也是同一条曲线。
     *
     * 边界照旧遵守"图片边缘"：每帧把位置夹进 [maxOffsetFor]，撞边就停在那儿（不回弹）。
     */
    suspend fun glideWithFling(velocityPxPerSec: Offset) {
        if (velocityPxPerSec.getDistance() < FLING_MIN_VELOCITY) return
        // 该方向本来就没有可移动余量（图片没溢出容器）→ 没必要起滑
        val maxNow = maxOffsetFor(scale)
        if (maxNow.x <= 0f && maxNow.y <= 0f) return
        val spec = splineBasedDecay<Offset>(density)
        val start = offset
        val anim = Animatable(Offset.Zero, Offset.VectorConverter)
        anim.animateDecay(velocityPxPerSec, spec) {
            val max = maxOffsetFor(scale)
            offset = Offset(
                (start.x + value.x).coerceIn(-max.x, max.x),
                (start.y + value.y).coerceIn(-max.y, max.y),
            )
        }
    }

    /**
     * 放大状态下这次横向拖动**还给不给我们拦**。
     *
     * 有横向余量（还能把图片往这个方向拖）→ true：拦下来拖图，Pager 不动；
     * 已经顶到图片边缘、或该方向本来就没余量 → false：不拦，让 Pager 翻页。
     * 于是"放大后第一次滑是碰壁、第二次滑才切图"。
     */
    fun canConsumePanX(panX: Float): Boolean {
        if (scale <= 1.01f) return false
        // 竖向滑动（panX ≈ 0）永远由我们处理
        if (panX == 0f) return true
        val maxX = maxOffsetFor(scale).x
        if (maxX <= 0f) return false
        // 留 1px 容差，避免刚好贴边时来回抖
        return if (panX > 0f) offset.x < maxX - 0.5f else offset.x > -maxX + 0.5f
    }

    // 有飞行起点但比例未回填 ⇒ 几何未就绪 ⇒ 位图先藏着，避免"完整 Fit"裸露一帧再跳回方块。
    // ⚠️ 这个判据里**不能**再叠加 aspectSettled：等待期结束后比例仍可能没到（超时兜底），
    // 那时若解除隐藏，就会在飞行途中闪出"整屏 Fit 的大图"再瞬间被裁回缩略图 ——
    // 正是"点击时闪一帧全屏"。只要没有比例，就一直藏到比例到位为止（几何一就绪就现形）。
    val hideUntilAspect = srcRect != null && imageAspect <= 0f

    LaunchedEffect(scale) {
        onScaleChanged(scale)
    }

    // 翻页离开这一页 → 缩放/平移复位：再滑回来时以"原比例"显示，不保留上次的放大。
    // 时机选在**停稳之后**（isSettledPage 变 false 时这页已经滑出屏幕），所以看不见复位动作。
    LaunchedEffect(isSettledPage) {
        if (!isSettledPage) {
            glideJob?.cancel()
            doubleTapJob?.cancel()
            scale = 1f
            offset = Offset.Zero
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // 共享元素飞行：把图片裁进「缩略图矩形 → 全屏适配矩形」的形变窗口。
            // clipRect 在绘制期读状态，只触发重绘、不重组
            .drawWithContent {
                val t = enter?.value ?: 1f
                var clip: Rect? = null
                // 归位时以 dismissTarget 为参考矩形（它同时是 t=0 的落点与 t=1 的全屏基准），
                // 因此**不要求有 srcRect** —— 非起始页关闭走虚拟落点时也要能飞回。
                val flightTarget = if (dismissing) dismissTarget else srcRect
                // 纯"中心缩小淡化"（fadeOutAtEnd = 没有真实原位）**不做任何裁剪**：
                // 形变窗口是为了把图片塞进缩略图那块矩形里，而这里要的是
                // "原比例、绕中心整体缩小再淡掉"，裁剪只会把它切掉一块。
                val centeredFade = dismissing && fadeOutAtEnd
                // 入场用 spring 驱动 enter，t 会短暂超过 1（过冲）。此时几何**照常用 t 外推**，
                // 窗口随之外扩 —— 图片沿放大方向冲出屏幕边缘，这正是要的回弹方向。
                // ⚠️ 但过冲段**不能再用窗口裁剪**：窗口是容器内的矩形，
                // 把放大后的图片裁进一个"最多等于容器"的窗口里，永远画不到屏幕外
                //（这正是"公式有过冲、画面只向内缩"的另一半原因）。
                // 过冲段直接整帧绘制，让 graphicsLayer 的放大自然溢出屏幕。
                val overshoot = t > 1f
                // ⚠️ 上界必须是 1（不能是 1.15）：t=1 表示飞行已经到位，
                // 此时窗口就是**原比例的 Fit 矩形**，再拿它去裁剪会把用户捏合放大的内容
                // 也裁进那一块 → "放大后显示的还是原来那一块、而且被裁成原比例"。
                // （Club 原版写的是 t < 0.999；之前为了过冲放宽到 1.15，把到位后的裁剪带回来了。
                //   过冲段本来就有 overshoot 兜着，不需要靠这个上界。）
                if (!centeredFade && flightTarget != null && imageAspect > 0f && t < 1f && !overshoot &&
                    size.width > 0f && size.height > 0f
                ) {
                    val local = Rect(
                        flightTarget.left - viewerOrigin.x,
                        flightTarget.top - viewerOrigin.y,
                        flightTarget.right - viewerOrigin.x,
                        flightTarget.bottom - viewerOrigin.y,
                    )
                    // enter 本身即 0=缩略图 / 1=全屏，退场时从 1→0 自然就是归位，不要反向
                    val g = flightGeometry(
                        t = t,
                        src = local,
                        containerWidth = size.width,
                        containerHeight = size.height,
                        imageAspect = imageAspect,
                    )
                    clip = Rect(g.windowLeft, g.windowTop, g.windowRight, g.windowBottom)
                    // ⚠️ 裁剪窗口必须跟随拖拽平移 + dragScale 缩放：
                    // graphicsLayer 里图片带着 (dragOffsetX, dragOffset) 位移、又按 dragScale 缩小，
                    // 窗口若不同步，图片会出窗被切（"拖得狠时归位飞回来的是裁过的"）。
                    // 先围绕窗口中心按同一比例缩放，再同步平移 —— 图片在窗口内始终完整对齐。
                    // 注意拖拽是**二维**的：X/Y 两个分量都要跟，缩放按总距离算。
                    if (dragOffset != 0f || dragOffsetX != 0f) {
                        val ds = dragScale(dragDistance, size.height)
                        if (ds != 1f) {
                            val cx = (clip.left + clip.right) / 2f
                            val cy = (clip.top + clip.bottom) / 2f
                            val hw = clip.width / 2f * ds
                            val hh = clip.height / 2f * ds
                            clip = Rect(cx - hw, cy - hh, cx + hw, cy + hh)
                        }
                        clip = Rect(
                            clip.left + dragOffsetX,
                            clip.top + dragOffset,
                            clip.right + dragOffsetX,
                            clip.bottom + dragOffset,
                        )
                    }
                    // ⚠️ 同理：关闭前的"复原缩放"已完成（zoomReset=0），
                    // 归位飞行从 1 倍开始，窗口与内容天然对齐，不需要再放大窗口。

                }
                // 取成局部 val：lambda 里才能智能转换（var 的 null 检查在闭包里不成立）
                val window = clip
                if (window != null) {
                    // 起点卡片可能带旋转：裁剪区必须跟着转同样的角度，
                    // 否则 t=0 时图片被摆正后会被轴对齐窗口切掉四角。
                    val deg = srcRotation * (1f - t)
                    // 圆角同样随进度收回：起点是缩略图那个圆角，飞到全屏时归 0（方形）。
                    // 不做的话，"点开"会在起飞瞬间由圆角硬切成方形、"关闭"再硬切回去。
                    val cornerPx = (if (dismissing) dismissCornerRadiusPx else srcCornerRadiusPx) * (1f - t)
                    val drawClipped: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit = {
                        if (cornerPx > 0.5f) {
                            clipPath(
                                path = Path().apply {
                                    addRoundRect(RoundRect(window, CornerRadius(cornerPx, cornerPx)))
                                },
                            ) {
                                this@drawWithContent.drawContent()
                            }
                        } else {
                            clipRect(window.left, window.top, window.right, window.bottom) {
                                this@drawWithContent.drawContent()
                            }
                        }
                    }
                    if (deg != 0f) {
                        rotate(deg, pivot = window.center) { drawClipped() }
                    } else {
                        drawClipped()
                    }
                } else {
                    drawContent()
                }
            }
            // 单指向下拖 = 下拉丢回（与缩放手势分开：pointerInput 的 key 不同才会并行检测）
            // ⚠️ 启动判定必须保持"向下为主"：横向拖动要留给 Pager 翻页。
            // 一旦进入拖拽态，之后**两个轴都跟随手指**（可斜推/横推），
            // 阻尼由 ViewerFlightState.setRawDrag 按总距离统一施加。
            .pointerInput(url) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var totalDy = 0f
                    var dragging = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val canceled = event.changes.any { it.isConsumed }
                        if (canceled) break
                        val pan = event.calculatePan()
                        val zoom = event.calculateZoom()
                        // 单指、未放大、向下拖 → 进入拖拽态
                        if (!dragging && event.changes.size == 1 && scale <= 1.01f && pan.y > 0f && abs(pan.y) > abs(pan.x)) {
                            dragging = true
                            onDismissDragStart()
                        }
                        if (dragging) {
                            if (abs(zoom - 1f) > 0.01f) break
                            totalDy += pan.y
                            // 两个轴都上报：图片跟着手指往任意方向走
                            onDragDelta(pan.x, pan.y)
                            event.changes.forEach {
                                if (it.positionChanged()) it.consumeAllChanges()
                            }
                        }
                        if (event.changes.none { it.pressed }) {
                            if (dragging) onDismissDragEnd(totalDy)
                            break
                        }
                    }
                }
            }
            .pointerInput(url) {
                detectTapGestures(
                    onTap = {
                        // 点一下要能"按住"滑行中的图片，否则点击像是没反应
                        glideJob?.cancel()
                        onTap()
                    },
                    onDoubleTap = { tap ->
                        glideJob?.cancel()
                        val targetScale = if (scale > 1.01f) 1f else 2.6f
                        val targetOffset = if (targetScale <= 1.01f || containerSize.width <= 0 || containerSize.height <= 0) {
                            Offset.Zero
                        } else {
                            val center = Offset(containerSize.width / 2f, containerSize.height / 2f)
                            val dx = (center.x - tap.x) * (targetScale - 1f)
                            val dy = (center.y - tap.y) * (targetScale - 1f)
                            // 边界同样按"图片实际占用的矩形"算，别按容器
                            val max = maxOffsetFor(targetScale)
                            Offset(
                                x = dx.coerceIn(-max.x, max.x),
                                y = dy.coerceIn(-max.y, max.y)
                            )
                        }
                        doubleTapJob?.cancel()
                        val startScale = scale
                        val startOffset = offset
                        doubleTapJob = coroutineScope.launch {
                            val progress = Animatable(0f)
                            progress.animateTo(1f, animationSpec = tween(220)) {
                                val t = value.coerceIn(0f, 1f)
                                scale = startScale + (targetScale - startScale) * t
                                offset = Offset(
                                    x = startOffset.x + (targetOffset.x - startOffset.x) * t,
                                    y = startOffset.y + (targetOffset.y - startOffset.y) * t
                                )
                            }
                            scale = targetScale
                            offset = targetOffset
                        }
                    }
                )
            }
            .pointerInput(url) {
                detectViewerZoomGestures(
                    // 放大后：横向还有余量 → 本组件拦截（拖动图片）；
                    // 已经顶到图片边缘（或该方向本来就没余量）→ 不拦截，交给 Pager 翻页。
                    // 这样"第一次滑是碰壁、第二次滑才切图"：同一个手势一旦开始拦就拦到底，
                    // 拖到边缘也不会半途交棒。
                    canConsumePan = { panX -> canConsumePanX(panX) },
                    onGesture = { _, pan, zoom, _ ->
                        // 手指一动就接管：正在滑行的图片必须立刻停下（否则会出现"跟你抢"）
                        glideJob?.cancel()
                        doubleTapJob?.cancel()
                        val newScale = (scale * zoom).coerceIn(1f, 5f)
                        scale = if (newScale <= 1.01f) 1f else newScale

                        offset = if (scale <= 1.01f) {
                            Offset.Zero
                        } else {
                            val next = offset + pan
                            val max = maxOffsetFor(scale)
                            Offset(
                                x = next.x.coerceIn(-max.x, max.x),
                                y = next.y.coerceIn(-max.y, max.y)
                            )
                        }
                    },
                    // 松手：放大状态下按手指速度再滑一小段（系统相册同款手感）
                    onGestureEnd = { velocity ->
                        if (scale > 1.01f) {
                            glideJob = coroutineScope.launch { glideWithFling(velocity) }
                        }
                    },
                )
            }
            .onSizeChanged { containerSize = it },
        contentAlignment = Alignment.Center
    ) {
        // ⚠️ 不能在这里 return@Box 跳过 AsyncImage：
        // 原图宽高比是靠 AsyncImage 的 onSuccess 回填的，不组合它 => 回调永不触发
        // => onAspect 拿不到比例 => 每次都等满超时后退化成淡入，形变永远不生效。
        // 正确做法：照常组合（继续解码），只把绘制透明度压到 0。
        val request = remember(url, containerSize) {
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(false)
                .allowHardware(true)
                .apply {
                    if (containerSize.width > 0 && containerSize.height > 0) {
                        size(
                            (containerSize.width * 2).coerceAtMost(MAX_VIEWER_BITMAP_SIDE),
                            (containerSize.height * 2).coerceAtMost(MAX_VIEWER_BITMAP_SIDE),
                        )
                        // ⚠️ INEXACT（按比例缩进这个框），不能用 EXACT：
                        // EXACT 会把长图强行拉成框的比例（例如 2160×4096），
                        // 既让"特别高"的图失真、又把长边顶到 4096 —— 部分 GPU 的
                        // 纹理上限就是这个数，超了硬件位图画不出来，连带 backdrop
                        // 采样一起失效（表现为顶/底栏模糊消失）。
                        precision(Precision.INEXACT)
                    } else {
                        // 还没测量到容器：给一个安全上限，绝不直接解原图
                        size(MAX_VIEWER_BITMAP_SIDE, MAX_VIEWER_BITMAP_SIDE)
                        precision(Precision.INEXACT)
                    }
                }
                // 解码成功后回填原图宽高比（飞行几何的终点 F 要用）
                .listener(
                    onSuccess = { _, result ->
                        val d = result.drawable
                        val w = d?.intrinsicWidth ?: 0
                        val h = d?.intrinsicHeight ?: 0
                        if (w > 0 && h > 0) onAspect(w.toFloat() / h.toFloat())
                    }
                )
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val t = enter?.value ?: 1f
                    // 比例未回填：整帧透明（仍需组合以触发解码回调，见上方注释）
                    if (hideUntilAspect) {
                        alpha = 0f
                        return@graphicsLayer
                    }
                    // ⚠️ 还在出发点上（飞行的第一帧，t≈0）时，图片与缩略图**完全重合**，
                    // 这一帧必须整帧不画：缩略图已经被隐藏了（hideThumbForViewer），
                    // 若这里按 t=0 画出"Fit 大图"，就会先在原位闪出一张整屏大小的图。
                    // 用 0.02 的容差：过了起点就开始接飞行动画，与缩略图无缝衔接。
                    if (t <= 0.02f && !dismissing) {
                        alpha = 0f
                        return@graphicsLayer
                    }
                    // 归位末段淡出：落点不是这张图自己的真实缩略图时（视口外 / 列表里没有它
                    // → 归位到中间的虚拟落点），图片**自己**融进背景。
                    // ⚠️ 必须用 graphicsLayer 的 alpha 让图片淡出；
                    // 早先那版是在整帧绘制完再叠一层黑矩形，结果不是"溶解"而是"整屏发黑"。
                    // ⚠️ alpha 只在最后一点**进度**里掉（t<0.08，此时图片已缩到 8% 以下）：
                    // 缩放（下面那条分支）是线性收到底的，若 alpha 提前融掉，
                    // 观感就是"还没缩多少就没了"。两者分开管 → 一直缩到几乎只剩一个点才消失。
                    if (dismissing && fadeOutAtEnd) {
                        alpha = if (t >= CENTERED_FADE_ALPHA_FROM) {
                            1f
                        } else {
                            (t / CENTERED_FADE_ALPHA_FROM).coerceIn(0f, 1f)
                        }
                    }
                    // 共享元素：等比缩放 + 平移到形变窗口中心（飞行结束后回归用户手势的 scale/offset）
                    // 归位时只认 dismissTarget：srcRect 是**入场**起点，关闭时若还拿它当路径，
                    // 会出现"从别页关回来却飞向打开时那张"的错位。
                    val flightTarget = if (dismissing) dismissTarget else srcRect
                    // ── 关闭时把"用户缩放/平移"收回 1 倍 ──
                    // ⚠️ 这是**先跑完的前置步骤**（[zoomReset] 由宿主在归位飞行之前播完），
                    // 不是和归位同时插值：同时叠加时"缩放复原"与"飞回缩略图"两个形变
                    // 会揉在一起，轨迹看着糊。
                    val zoomResetValue = zoomReset?.value ?: 1f
                    val zoomFactor = if (dismissing) 1f + (scale - 1f) * zoomResetValue else scale
                    val panX = if (dismissing) offset.x * zoomResetValue else offset.x
                    val panY = if (dismissing) offset.y * zoomResetValue else offset.y
                    // ⚠️ 没有真实原位时的"中心淡化"要**原比例**缩小，不能套 flightGeometry：
                    // 那套是"覆盖缩放 k0 = max(宽比,高比) + 形变窗口"，为了让图片盖满缩略图，
                    // 它必然把图裁成落点那个方框（这正是"消失动画被裁切"的来源）。
                    // 这里只借用落点的**中心点**，缩放/裁剪全都绕容器中心等比进行。
                    if (dismissing && fadeOutAtEnd && flightTarget != null && imageAspect > 0f &&
                        containerSize.width > 0 && containerSize.height > 0
                    ) {
                        // 尺寸随进度**线性**收缩到 CENTERED_FADE_END_SCALE（配合 alpha 的同步淡出，
                        // 不会缩成一个点）；用 t 本身而不是缓动后的值：归位动画已经在缓动，
                        // 这里再缓会显得拖。
                        val s0 = zoomFactor * dragScale(dragDistance, containerSize.height.toFloat())
                        val s = s0 * (CENTERED_FADE_END_SCALE + (1f - CENTERED_FADE_END_SCALE) * t)
                        scaleX = s
                        scaleY = s
                        // 落点中心相对容器中心的偏移随 t 收为 0：
                        // t=1 是屏幕中心（与入场恒等状态连续），t=0 停在落点中心（"中间偏上"）。
                        val tx = (flightTarget.center.x - viewerOrigin.x - containerSize.width / 2f) * (1f - t) * 0.5f
                        val ty = (flightTarget.center.y - viewerOrigin.y - containerSize.height / 2f) * (1f - t) * 0.5f
                        translationX = panX + dragOffsetX + tx
                        translationY = panY + dragOffset + ty
                        rotationZ = 0f
                        return@graphicsLayer
                    }
                    // t 在入场 spring 过冲时会短暂 >1（当前参数峰值约 1.095），
                    // 不能用 t < 0.999 作上界：那会在**正要冲出屏幕**的帧跳到 else 分支，
                    // 把 scale 重置为 1 —— 正是"公式有过冲、画面却只向内缩"的直接 bug。
                    // 1.15 覆盖当前 spring 的完整过冲段；t=1 时几何本身是恒等变换。
                    if (flightTarget != null && imageAspect > 0f && t < 1.15f &&
                        containerSize.width > 0 && containerSize.height > 0
                    ) {
                        val local = Rect(
                            flightTarget.left - viewerOrigin.x,
                            flightTarget.top - viewerOrigin.y,
                            flightTarget.right - viewerOrigin.x,
                            flightTarget.bottom - viewerOrigin.y,
                        )
                        // enter 本身即 0=缩略图 / 1=全屏，退场时从 1→0 自然就是归位，不要反向。
                        // ⚠️ 过冲时必须用**真实 t**（可以 >1）算几何，不要夹到 1：
                        // flightGeometry 对 t>1 是线性外推 —— k>1、窗口边界外扩，
                        // 正是"沿放大路径继续往外冲"的数学表达。
                        // 之前夹到 1 再额外乘缩放，导致 t 回落时几何先缩、乘数再放大，
                        // 观感成了"向内回弹"，方向正好反了。
                        val g = flightGeometry(
                            t = t,
                            src = local,
                            containerWidth = containerSize.width.toFloat(),
                            containerHeight = containerSize.height.toFloat(),
                            imageAspect = imageAspect,
                        )
                        // 飞行缩放与用户缩放叠加（飞行结束时 g.scale == 1，无缝交给手势）
                        // ⚠️ 还要乘上拖拽缩放 dragScale：下拉丢回时图片已缩到 ~0.7，
                        // 松手进入归位分支若丢掉这一项，会先"弹回原比例"再缩回原位。
                        // 归位时拖拽量逐帧衰减 → dragScale 平滑回到 1，与飞行无缝衔接。
                        val s = g.scale * zoomFactor * dragScale(dragDistance, containerSize.height.toFloat())
                        scaleX = s
                        scaleY = s
                        translationX = g.translationX + panX + dragOffsetX
                        // 拖拽位移同理：归位分支也要带上，否则松手瞬间图片会先"跳回"到
                        // 无位移的飞行轨迹上（表现为回溯一下）。
                        translationY = g.translationY + panY + dragOffset
                        // 起点是斜着的卡片 → 从该角度渐变回 0（t=0 时完全等于卡片角度，
                        // t=1 时归正）。要用 1-t 而不是 t：enter 是"离开卡片"的进度。
                        rotationZ = srcRotation * (1f - t)
                    } else {
                        // 下拉丢回：位移越大图片越小（小米相册同款，两侧露出背景），
                        // 也是"还能拉多少"的视觉反馈。归位时拖拽量已衰减到 0，自动回到 1。
                        // 缩放按**总距离**算，X/Y 都跟随手指 —— 斜推/横推手感一致。
                        val dragS = dragScale(dragDistance, containerSize.height.toFloat())
                        scaleX = zoomFactor * dragS
                        scaleY = zoomFactor * dragS
                        translationX = panX + dragOffsetX
                        translationY = panY + dragOffset
                        rotationZ = 0f
                    }
                },
            contentScale = ContentScale.Fit
        )
    }
}

/**
 * 双指缩放手势（与旧版 LyricBookActivity.detectZoomGestures 同参数同行为）。
 *
 * 抽到这里是为了让查看器的图组件自足：本文件不再依赖 LyricBookActivity 的私有实现。
 * 保留"按需消费"语义 —— 未放大时不消费事件（Pager 正常翻页）；放大后也只在
 * 还有可拖动余量时才消费，顶到图片边缘就交还给 Pager。
 */
internal suspend fun androidx.compose.ui.input.pointer.PointerInputScope.detectViewerZoomGestures(
    panZoomLock: Boolean = false,
    /**
     * 单指平移时"这次拖动是否由我们消费"。
     *
     * 返回 false 就不消费事件 —— 交给外层（Pager / 列表）处理，
     * 典型用途：放大后图片已经顶到边缘，再滑就该翻页了。
     * **同一个手势一旦开始消费就一直消费到底**（碰壁了也不半途交棒）。
     */
    canConsumePan: (panX: Float) -> Boolean = { true },
    onGesture: (centroid: Offset, pan: Offset, zoom: Float, rotation: Float) -> Unit,
    /** 手势结束时回调松手瞬间的速度（px/s，已做平滑），用于惯性滑动 */
    onGestureEnd: (velocity: Offset) -> Unit = {},
) {
    awaitEachGesture {
        var rotation = 0f
        var zoom = 1f
        var pan = Offset.Zero
        var pastTouchSlop = false
        val touchSlop = viewConfiguration.touchSlop
        var lockedToPanZoom = false
        // 手指速度采样：相册的"松手还能滑一段"靠它
        val velocityTracker = VelocityTracker()
        // 本手势是否已由我们接管（一旦接管就不再交还，保证"一次滑只做一件事"）
        var consuming = false

        awaitFirstDown(requireUnconsumed = false)
        // 声明在循环外：循环结束后还要用它判断"是被别人抢走了、还是正常松手"
        var canceled = false
        do {
            val event = awaitPointerEvent()
            // calculatePan 用的是整组指针的位移；速度按首指位置采即可（单指拖动就是它）
            event.changes.firstOrNull()?.let {
                velocityTracker.addPosition(it.uptimeMillis, it.position)
            }
            canceled = event.changes.any { it.isConsumed }
            if (!canceled) {
                val zoomChange = event.calculateZoom()
                val rotationChange = event.calculateRotation()
                val panChange = event.calculatePan()

                if (!pastTouchSlop) {
                    zoom *= zoomChange
                    rotation += rotationChange
                    pan += panChange

                    val centroidSize = event.calculateCentroidSize(useCurrent = false)
                    val zoomMotion = abs(1 - zoom) * centroidSize
                    val rotationMotion = abs(rotation * PI.toFloat() * centroidSize / 180f)
                    val panMotion = pan.getDistance()

                    if (zoomMotion > touchSlop ||
                        rotationMotion > touchSlop ||
                        panMotion > touchSlop
                    ) {
                        pastTouchSlop = true
                        lockedToPanZoom = panZoomLock && rotationMotion < touchSlop
                    }
                }

                if (pastTouchSlop) {
                    val centroid = event.calculateCentroid(useCurrent = false)
                    val effectiveRotation = if (lockedToPanZoom) 0f else rotationChange
                    if (effectiveRotation != 0f ||
                        zoomChange != 1f ||
                        panChange != Offset.Zero
                    ) {
                        onGesture(centroid, panChange, zoomChange, effectiveRotation)
                    }

                    if (!consuming) {
                        // 首次判定：多指（缩放）永远接管；单指平移看还有没有余量
                        consuming = event.changes.size > 1 || canConsumePan(panChange.x)
                    }
                    if (consuming) {
                        event.changes.forEach {
                            if (it.positionChanged()) {
                                it.consumeAllChanges()
                            }
                        }
                    }
                }
            }
        } while (!canceled && event.changes.any { it.pressed })
        // 松手：把速度交给调用方。被其它手势抢走（canceled）时不回调 ——
        // 那种情况下位移已经不属于我们，不该再带着图片滑。
        if (!canceled && pastTouchSlop) {
            val v = velocityTracker.calculateVelocity()
            onGestureEnd(Offset(v.x, v.y))
        }
    }
}

/** 归位/回弹共用的缓动 */
internal val ViewerSettleEasing = FastOutSlowInEasing

/**
 * 「没有真实原位」时中心收缩淡化的**终点缩放**。
 *
 * 不再缩成一个点（那样看着像"塌陷"）：尺寸线性收到 30% 的同时 alpha 已经淡完，
 * 观感是"往中间收一段、然后化掉"。只影响这条兜底路径（fadeOutAtEnd）。
 */
private const val CENTERED_FADE_END_SCALE = 0.3f

/** 中心淡化里 alpha 开始下降的进度点：t 低于它之后线性融到 0。
 *
 * 取 0.55 —— 也就是行程过半就开始淡，边缩边化，
 * 不会出现"一直清楚地缩成一个小点、最后啪地消失"。
 */
private const val CENTERED_FADE_ALPHA_FROM = 0.55f

/**
 * 放大后松手惯性滑动的**起滑速度门槛**（px/s）。
 *
 * 低于它就不起滑（慢慢挪一下不该飘）。而滑行**距离不设常量** ——
 * 交给 `splineBasedDecay` 按松手速度算，所以"用力甩能滑很远"。
 */
private const val FLING_MIN_VELOCITY = 120f

/**
 * 查看器位图的**长边上限**（px）。
 *
 * 4096 是相当一部分 GPU 的单张纹理上限；超过它硬件位图会画不出来，
 * 而且模糊（backdrop 采样）也跟着失效 —— "图片特别高时顶栏底栏不模糊"就是这个。
 * 解码请求统一按这个上限 INEXACT 缩放（保持比例），不再直接解原图。
 */
internal const val MAX_VIEWER_BITMAP_SIDE = 4096