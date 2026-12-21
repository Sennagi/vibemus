package com.sennagiapp.mgaide.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntSize
import top.yukonga.miuix.kmp.nav.transition.NavMotion
import top.yukonga.miuix.kmp.nav.transition.NavRole
import top.yukonga.miuix.kmp.nav.transition.NavSettleSpec
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import top.yukonga.miuix.kmp.nav.transition.NavTransition
import top.yukonga.miuix.kmp.nav.transition.navGraphicsTransition
import kotlin.math.abs

/**
 * 媒体查看器专用的**导航转场**（per-route override，见 NavDisplay 的 `entry(transition = …)`）。
 *
 * 这是「连续打开/关闭」能成立的前提 —— 之前漏了它，所以看到的是
 * 「查看页从右侧滑入」（导航层动画）和查看器内部飞行**同时进行**，
 * 两层叠加：页面在横向位移，而图片飞行按静态容器算局部坐标，
 * 于是图片看起来是从查看页**左上角**冒出来的。
 *
 * 三条关键约束（与 MG Club 的 ForumViewerNavTransition 一致）：
 * 1. **入场恒等**：缩略图→全屏的飞行由查看器内部逐帧驱动，导航层不能再叠滑入；
 * 2. **programmatic 压到 0ms**：压栈/弹栈瞬时完成，不产生圆角裁剪窗口，
 *    也不给查看器自己的进入/返回动画掺任何导航层位移 —— 这是"页面瞬间就位、
 *    只有图片在飞"的关键；
 * 3. **scrim 恒 0**：NavDisplayEffects 默认 dimAmount=0.5，这里彻底关掉压暗，
 *    黑幕由查看器自己的 drawBehind 负责（才能露出底层的缩略图）。
 *
 * 退场仍保留淡出（系统返回等没走查看器内部动画的路径），配轻微缩小收尾。
 */
val MediaViewerNavTransition: NavTransition = navGraphicsTransition(
    opaqueDepth = 1f,
    dismissDirection = NavSwipeDirection.None,
    motion = NavMotion(
        commit = NavMotion.Default.commit,
        cancel = NavMotion.Default.cancel,
        // 0ms：压栈/弹栈瞬时到位，把"运动"完全让给查看器内部的共享元素飞行
        programmatic = NavSettleSpec.Tween(durationMillis = 0, easing = LinearEasing),
    ),
    scrim = { 0f },
) { scope ->
    if (scope.relativeDepth < 0f && scope.role == NavRole.Outgoing) {
        // 退场：整页淡出 + 轻微缩小（仅在没走查看器内部归位动画时才可见）
        val t = (-scope.relativeDepth).coerceIn(0f, 1f)
        alpha = 1f - t
        val s = 1f - 0.10f * t
        scaleX = s
        scaleY = s
    }
    // d <= 0 的入场（Incoming）与被覆盖段：恒等，底层缩略图保持原样可见
}

/** 布局节点的窗口坐标矩形：缩略图点击位置 → 飞行起点 */
internal fun LayoutCoordinates.windowRect(): Rect {
    val p = positionInWindow()
    return Rect(p.x, p.y, p.x + size.width, p.y + size.height)
}

/**
 * 矩形是否与查看器视口相交（部分可见也算）。
 *
 * 归位飞行用它筛掉落点：查到的缩略图矩形可能在视口之外（列表滚走了、
 * 或者这张图压根不在当前可见区），那种矩形不能当飞行终点 —— 否则图片会
 * 飞向屏幕外。此时改走"中心淡出"兜底。
 */
internal fun rectInViewport(rect: Rect, origin: Offset, size: IntSize): Boolean {
    if (size.width <= 0 || size.height <= 0) return false
    return rect.bottom > origin.y && rect.top < origin.y + size.height &&
        rect.right > origin.x && rect.left < origin.x + size.width
}

/** 一帧飞行的完整几何（形变窗口 + 缩放 + 平移） */
internal data class FlightGeometry(
    val windowLeft: Float,
    val windowTop: Float,
    val windowRight: Float,
    val windowBottom: Float,
    val scale: Float,
    val translationX: Float,
    val translationY: Float,
)

/**
 * @param t 飞行进度 0（缩略图）→ 1（全屏居中）
 * @param src 缩略图在**查看器容器局部坐标**里的矩形
 * @param containerWidth / containerHeight 查看器容器尺寸
 * @param imageAspect 原图宽高比（宽/高）；<=0 时调用方应走兜底逻辑
 */
internal fun flightGeometry(
    t: Float,
    src: Rect,
    containerWidth: Float,
    containerHeight: Float,
    imageAspect: Float,
): FlightGeometry {
    // 终点 F：原图比例 Fit 进容器
    val fw = minOf(containerWidth, containerHeight * imageAspect)
    val fh = if (imageAspect > 0f) fw / imageAspect else containerHeight
    val fl = (containerWidth - fw) / 2f
    val ft = (containerHeight - fh) / 2f
    // 起点覆盖缩放：恰好盖住缩略图矩形
    val k0 = maxOf(src.width / fw, src.height / fh)
    val k = k0 + (1f - k0) * t
    // 形变窗口：逐边插值（方块 → 原比例）
    val wl = src.left + (fl - src.left) * t
    val wt = src.top + (ft - src.top) * t
    val wr = src.right + (fl + fw - src.right) * t
    val wb = src.bottom + (ft + fh - src.bottom) * t
    val cx = (wl + wr) / 2f
    val cy = (wt + wb) / 2f
    return FlightGeometry(
        windowLeft = wl,
        windowTop = wt,
        windowRight = wr,
        windowBottom = wb,
        scale = k,
        translationX = cx - containerWidth / 2f,
        translationY = cy - containerHeight / 2f,
    )
}

/**
 * 下拉丢回时的**阻尼位移**：手指拉得越远，实际位移增长越慢，到极限后几乎拖不动。
 *
 * 参照小米相册：前 [FREE_START] 比例内 1:1 跟手（"拉得动"的手感），
 * 之后按 `FREE_END + (x - FREE_START) * decay` 衰减，无限逼近 [MAX_RATIO] 但永不越过 ——
 * 就是"到极限位置不能再往下拉"的效果。
 *
 * @param raw 手指累计位移（px，≥0）
 * @param height 容器高度（px）
 */
internal fun dampedDragOffset(raw: Float, height: Float): Float {
    if (height <= 0f || raw <= 0f) return 0f
    val free = height * FREE_START
    if (raw <= free) return raw
    val over = raw - free
    // 指数逼近：位移增量按 e 衰减，越拖越沉
    val extraMax = height * (MAX_RATIO - FREE_START)
    val decayed = extraMax * (1f - kotlin.math.exp(-over / (extraMax * DECAY_SCALE)))
    return free + decayed
}

/**
 * 把手指原始位移换算成「已走完多少行程」（0..1，永远到不了 1）。
 *
 * 这是媒体查看器图片退出那套手感的**唯一来源**，一镜到底的预测性返回也复用同一份，
 * 保证两处「推出去的极限」完全一致：
 * - 自由区 [FREE_START] 内 1:1 跟手；
 * - 之后按指数衰减，无限逼近 [MAX_RATIO] 但永不越过 —— 也就是"到极限位置推不动"。
 *
 * @param raw 手指原始位移（px，≥0）
 * @param reference 参考长度（px）：下拉用容器高、侧拉用容器宽
 */
internal fun dampedTravelRatio(raw: Float, reference: Float): Float {
    if (reference <= 0f || raw <= 0f) return 0f
    val damped = dampedDragOffset(raw, reference)
    return (damped / (reference * MAX_RATIO)).coerceIn(0f, 1f)
}

/** 跟手区占屏高的比例（此区间内 1:1 跟随，不阻尼） */
private const val FREE_START = 0.18f

/** 位移上限占屏高的比例（阻尼后无限逼近此值） */
private const val MAX_RATIO = 0.42f

/** 衰减尺度：越小越早进入"拖不动"状态 */
private const val DECAY_SCALE = 0.55f

/**
 * 下拉丢回时的**缩放**：位移越大图片越小（小米相册同款，两侧露出背景）。
 *
 * 极限位置约为 [MAX_RATIO] 屏高时缩到 [MIN_SCALE]，可用作"还能拉多少"的视觉反馈。
 */
internal fun dragScale(dragOffset: Float, height: Float): Float {
    if (height <= 0f) return 1f
    val ratio = (dragOffset / height).coerceIn(0f, MAX_RATIO)
    val t = (ratio / MAX_RATIO).coerceIn(0f, 1f)
    // 缓出曲线：开始缩得慢、接近极限时缩得多，手感更"压得住"
    val eased = t * t * (3f - 2f * t)
    return 1f - (1f - MIN_SCALE) * eased
}

/** 极限位置时的缩放 */
private const val MIN_SCALE = 0.62f


/**
 * 查看器共享元素状态：一屏一份，驱动入场飞行与归位飞行。
 *
 * ⚠️ 这里**必须全部用 Compose 状态**（`by mutableStateOf`），不能用普通字段：
 * - [dragOffset] 在绘制期读、在手指回调里写 —— 普通字段不会让绘制失效，下拉时图片不跟手；
 * - [dismissTarget] / [dismissFadeOut] 是**作为参数传进** ViewerZoomableImage 的，
 *   普通字段变化不会触发重组，参数会一直停在初始的 null，归位飞行根本不会启动。
 */
@Stable
internal class ViewerFlightState {
    /** 0 = 缩略图形状，1 = 全屏居中 */
    val enter: Animatable<Float, AnimationVector1D> = Animatable(0f)

    /**
     * 关闭时"**先把缩放复原到 1 倍**"的进度：1 = 保持用户当前缩放，0 = 已复原。
     *
     * 与 [enter] 分开、并且**先后执行**（不是同时）：放大状态下按返回，
     * 先跑这一段把图片恢复到原比例（`LyricBookActivity.dismissViewer` 等它播完），
     * 再开始 [enter] 的归位飞行 —— 这样"复原"和"收回"各自清楚，不会两个形变叠在一起。
     */
    val zoomReset: Animatable<Float, AnimationVector1D> = Animatable(1f)


    /**
     * 下拉丢回的手势位移（px）—— **阻尼后**的实际位移，驱动图片平移/缩放/黑幕。
     *
     * 由手指原始量经 [dampedDragOffset] 换算而来；阻尼作用在**总位移距离**上，
     * 再把同一个缩放系数摊到两个轴，所以斜着推和直着推的"阻力增长"是一致的。
     *
     * [dragOffset] 是**竖直**分量（保留这个名字，很多地方按竖直方向在用：
     * 黑幕淡出、丢回阈值），[dragX] 是水平分量。
     */
    var dragOffset: Float by mutableStateOf(0f)

    /** 水平分量（阻尼后）。跟随手指左右推。 */
    var dragX: Float by mutableStateOf(0f)

    /** 手指原始累计位移（px）。阻尼的输入，不参与绘制。 */
    var rawDragOffset: Float by mutableStateOf(0f)

    /** 手指原始累计水平位移（px）。 */
    var rawDragX: Float by mutableStateOf(0f)

    /** 阻尼后的**总位移距离**：缩放与黑幕按它算，保证任意方向手感一致。 */
    val dragDistance: Float get() = kotlin.math.hypot(dragX, dragOffset)

    /**
     * 按当前手指位移重算阻尼位移。**所有改拖拽量的地方都应经过这里**，
     * 保证原始量与阻尼量始终一致。
     *
     * 阻尼是"按距离"的：先求总距离，算出阻尼后的距离，再把系数摊回两个轴 ——
     * 因此斜着推也是越来越难推，而不是只有竖直方向变难。
     *
     * @param rawX 新的手指累计水平位移
     * @param rawY 新的手指累计竖直位移
     */
    fun setRawDrag(rawX: Float, rawY: Float) {
        rawDragX = rawX
        rawDragOffset = rawY
        val dist = kotlin.math.hypot(rawX, rawY)
        if (dist <= 0f) {
            dragX = 0f
            dragOffset = 0f
            return
        }
        // ⚠️ 阻尼的参考长度要按**拖动的主轴**取：
        // 下拉用高度、侧拉用宽度。之前一律用 height —— 竖屏下 height 远大于 width，
        // 于是侧拉要推很远才开始阻尼（能一路推到屏幕边缘），和下拉手感完全不一致。
        // 现在两种方向都是"自由区 18% → 极限 42%"，推到边缘就明显变沉。
        val ref = if (abs(rawX) > abs(rawY)) {
            size.width.toFloat()
        } else {
            size.height.toFloat()
        }
        val damped = dampedDragOffset(dist, ref)
        val k = damped / dist
        dragX = rawX * k
        dragOffset = rawY * k
    }

    /** 查看器容器在窗口中的原点与尺寸（onGloballyPositioned 回填） */
    var origin: Offset by mutableStateOf(Offset.Zero)
    var size: IntSize by mutableStateOf(IntSize.Zero)

    /** 归位目标矩形（动画开跑前一次性算好的确定值；null = 无路径，走兜底淡出） */
    var dismissTarget: Rect? by mutableStateOf(null)

    /** 归位末段是否淡出（目标不是真实缩略图：九宫格 +N / 视口外虚拟落点） */
    var dismissFadeOut: Boolean by mutableStateOf(false)

    /**
     * 归位目标控件的圆角半径（px；0 = 方形）。
     *
     * 关闭时形变窗口按 `半径 × (1 - t)` 收角 —— t=0 刚好贴回那个圆的缩略图。
     * 不传就会"方形飞回去、落地瞬间才变成圆角"。
     */
    var dismissCornerRadiusPx: Float by mutableStateOf(0f)

    /**
     * 归位起点的黑幕透明度（0..1）。
     *
     * 下拉丢回时黑幕已随手指淡到 `1 - dragOffset/(h*0.35)`；松手进入归位那一刻
     * 若直接用 `enter`（=1，全黑）会跳变。这里记下松手瞬间的实际值，
     * 归位期间用它做**起点**按 enter 单调衰减，视觉上连续。
     */
    var dismissScrimStart: Float by mutableStateOf(1f)
}
