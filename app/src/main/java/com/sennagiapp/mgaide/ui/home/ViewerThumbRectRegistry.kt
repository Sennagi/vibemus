package com.sennagiapp.mgaide.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp

/**
 * 共享元素起点注册表（进程级单例）。
 *
 * 解决的问题：媒体查看器的「入场飞行」需要被点缩略图的**窗口坐标**，
 * 但 Route 是 @Serializable、跨页面传递坐标系很麻烦；而且调用点有十几处，
 * 逐个手写坐标既啰嗦又容易漏。
 *
 * 方案：让缩略图自己上报。任何承图的 Composable 只要挂上
 * [rememberViewerThumbRect]（一个 Modifier 扩展），就会在布局时把窗口矩形
 * 按 URL 登记进来；导航前用 [ViewerThumbRectRegistry.rectOf] 取出来塞进
 * `Route.LyricBook(srcLeft/Top/Right/Bottom)` 即可。
 *
 * 生命周期：用 DisposableEffect 在离开组合时移除，避免列表滚动后残留旧坐标
 * （LazyColumn 会把不可见的 item dispose 掉，正好对应"不再可见"）。
 *
 * ⚠️ 只对本进程有效。横竖屏切换 / 窗口大小变化会导致旧坐标失效 —— 但那种
 * 情况下用户也不会正好点到边界，且查看器侧有兜底（拿不到矩形就走淡入）。
 */
object ViewerThumbRectRegistry {
    private val rects = java.util.concurrent.ConcurrentHashMap<String, Rect>()

    /**
     * 当前被查看器"取走"的那张图（其 URL 对应的缩略图应画成透明，让原位变空白 ——
     * 观感是"图片真的被拿去放大了"，而不是列表里还留着一张、查看器里又一张）。
     *
     * 由 [openMediaViewer] 写入、查看器完全关闭（含归位动画播完）后清除。
     * mutableStateOf：缩略图在绘制期读它，值变化即触发重绘。
     */
    val hiddenThumbUrl = androidx.compose.runtime.mutableStateOf<String?>(null)

    /**
     * 缩略图自身的旋转角（度）。
     *
     * 有些卡片是"歪着"显示的（例如曲库的 playfulGridItemModifier 给每张卡
     * 随机 ±6° 的 rotationZ）。`positionInWindow()` 返回的是**布局矩形**，
     * 不含 graphicsLayer 的旋转 —— 只按矩形起飞会让起点是正的、和斜着的
     * 卡片对不上（表现为"入场的图片是正的，落地瞬间才转成斜的"）。
     * 这里把角度一并登记，起飞时作为起始旋转渐变回 0。
     */
    private val rotations = java.util.concurrent.ConcurrentHashMap<String, Float>()

    /**
     * 缩略图自身的圆角半径（px）。
     *
     * 起点的形变窗口要与缩略图的圆角一致，否则"点开/关闭"是方形与圆角之间的硬切。
     * 与 [rotations] 同理：按 URL 登记，飞行开始时按它把窗口做成圆角，随进度收回 0。
     */
    private val cornerRadii = java.util.concurrent.ConcurrentHashMap<String, Float>()

    /**
     * 图片**真正画出来**的那块矩形（px，窗口坐标）。
     *
     * 与 [rects]（控件布局矩形）的区别：控件可能是「方形框 + Crop 的图」，
     * 两者并不重合。视觉上"那张图"占的是 Crop 之后的内容矩形，
     * 打开/关闭的落点如果按控件矩形算，就会在落地瞬间和它错位
     *（典型表现：关闭时遮罩凭空消失、预览图才在原位出现）。
     *
     * 内容矩形与控件矩形的宽高比一致时（即 Crop 不裁切）这里不登记，按控件矩形处理。
     */
    private val contentRects = java.util.concurrent.ConcurrentHashMap<String, Rect>()

    fun put(
        url: String,
        rect: Rect,
        rotation: Float = 0f,
        cornerRadiusPx: Float = 0f,
        contentRect: Rect? = null,
    ) {
        val key = url.trim()
        if (key.isNotBlank()) {
            rects[key] = rect
            if (rotation != 0f) rotations[key] = rotation else rotations.remove(key)
            if (cornerRadiusPx > 0f) cornerRadii[key] = cornerRadiusPx else cornerRadii.remove(key)
            if (contentRect != null) contentRects[key] = contentRect else contentRects.remove(key)
        }
    }

    fun remove(url: String) {
        val key = url.trim()
        rects.remove(key)
        rotations.remove(key)
        cornerRadii.remove(key)
        contentRects.remove(key)
    }

    /** 图片实际占用的矩形；没有登记（或与控件矩形等价）时回落到控件矩形 */
    fun contentRectOf(url: String?): Rect? {
        val key = url?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return contentRects[key] ?: rects[key]
    }

    fun rectOf(url: String?): Rect? {
        val key = url?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return rects[key]
    }

    fun rotationOf(url: String?): Float {
        val key = url?.trim()?.takeIf { it.isNotBlank() } ?: return 0f
        return rotations[key] ?: 0f
    }

    /** 缩略图圆角半径（px）；没有登记就是 0（方形） */
    fun cornerRadiusOf(url: String?): Float {
        val key = url?.trim()?.takeIf { it.isNotBlank() } ?: return 0f
        return cornerRadii[key] ?: 0f
    }

    fun clear() {
        rects.clear()
        rotations.clear()
        cornerRadii.clear()
    }
}

/**
 * 把当前节点的窗口矩形登记到 [ViewerThumbRectRegistry]（键 = [url]）。
 *
 * 用法：
 * ```kotlin
 * AsyncImage(
 *     model = url,
 *     modifier = Modifier
 *         .size(120.dp)
 *         .rememberViewerThumbRect(url)   // ← 加这一行
 * )
 * ```
 *
 * @param rotation 该缩略图当前的旋转角（度）。卡片有 graphicsLayer rotationZ 时必须传，
 *   否则飞行起点会是正的、与斜着的卡片对不上。见 [ViewerThumbRectRegistry] 的说明。
 * @param aspectRatio 图自身的宽高比（宽/高）。传了就会把控件矩形**换算成 Crop 之后
 *   内容真正占用的那块**再登记（见 [ViewerThumbRectRegistry.contentRectOf]）——
 *   方形控件里放一张竖图时，视觉上的"那张图"比控件小，落点必须按它算，
 *   否则关闭时会在落地前"凭空消失"。
 *
 * 零成本：只在布局变化时回调，不参与每帧绘制。
 */
fun Modifier.rememberViewerThumbRect(
    url: String?,
    rotation: Float = 0f,
    cornerRadiusPx: Float = 0f,
    aspectRatio: Float = 0f,
): Modifier {
    val key = url?.trim()?.takeIf { it.isNotBlank() } ?: return this
    return this
        .onGloballyPositioned { coords ->
            val p = coords.positionInWindow()
            val box = Rect(p.x, p.y, p.x + coords.size.width, p.y + coords.size.height)
            ViewerThumbRectRegistry.put(
                key,
                box,
                rotation,
                cornerRadiusPx,
                contentRect = cropContentRect(box, aspectRatio),
            )
        }
        // 原位让位：这张图正被查看器展示时画成全透明 —— 观感是"图片被拿去放大了"，
        // 列表里只剩一个空位；关闭后恢复。绘制期读状态，只在开关翻转时重绘一次。
        .drawWithContent {
            if (ViewerThumbRectRegistry.hiddenThumbUrl.value == key) return@drawWithContent
            drawContent()
        }
}

/**
 * 带自动注销的版本（推荐用于 LazyColumn item / 会销毁的子树）。
 *
 * [onGloballyPositioned] 本身不会在 dispose 时清理注册表，长列表滚动后会
 * 累积一堆不可见 item 的旧坐标；这一版用 DisposableEffect 保证离开组合即移除。
 *
 * @param cornerRadius 缩略图的圆角（dp）。与控件实际的 `clip(RoundedCornerShape(…))` 保持一致，
 *   查看器会把飞行窗口做成同样的圆角，再随进度收回方形。
 * @param aspectRatio 图自身的宽高比（宽/高）。用于把控件矩形换算成 Crop 之后的内容矩形。
 */
@Composable
fun Modifier.viewerThumbRect(
    url: String?,
    rotation: Float = 0f,
    cornerRadius: androidx.compose.ui.unit.Dp = 0.dp,
    aspectRatio: Float = 0f,
): Modifier {
    val key = url?.trim()?.takeIf { it.isNotBlank() } ?: return this
    val cornerRadiusPx = with(androidx.compose.ui.platform.LocalDensity.current) { cornerRadius.toPx() }
    DisposableEffect(key) {
        onDispose { ViewerThumbRectRegistry.remove(key) }
    }
    return this.rememberViewerThumbRect(url, rotation, cornerRadiusPx, aspectRatio)
}

/**
 * Crop 之后内容真正占用的矩形：控件框按比例外扩、居中、再裁回控件范围内。
 *
 * 例：控件 200×200、图 3:4（宽/高）→ 内容按高度撑满 200，宽 150，左右各裁 25。
 * 比例缺失或与控件一致时返回 null（= 按控件矩形处理）。
 */
private fun cropContentRect(box: Rect, aspectRatio: Float): Rect? {
    if (aspectRatio <= 0f || !aspectRatio.isFinite()) return null
    val bw = box.width
    val bh = box.height
    if (bw <= 0f || bh <= 0f) return null
    val scale = maxOf(bw / (bh * aspectRatio), bh / (bw / aspectRatio)).coerceAtLeast(1f)
    if (scale <= 1.001f) return null
    val cx = box.center.x
    val cy = box.center.y
    val hw = minOf(bw * scale / 2f, bw / 2f)
    val hh = minOf(bh * scale / 2f, bh / 2f)
    return Rect(cx - hw, cy - hh, cx + hw, cy + hh)
}

/** 导航前取起点矩形；没有登记就返回 null（查看器会退化成淡入） */
fun viewerThumbRectFor(url: String?): Rect? = ViewerThumbRectRegistry.rectOf(url)

/** 导航前取起点旋转角（度）；没有登记就是 0 */
fun viewerThumbRotationFor(url: String?): Float = ViewerThumbRectRegistry.rotationOf(url)

/** 导航前取起点圆角半径（px）；没有登记就是 0 */
fun viewerThumbCornerRadiusFor(url: String?): Float = ViewerThumbRectRegistry.cornerRadiusOf(url)
