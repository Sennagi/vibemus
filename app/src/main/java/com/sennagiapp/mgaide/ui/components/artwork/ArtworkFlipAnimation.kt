package com.sennagiapp.mgaide.ui.components.artwork

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.channels.Channel
import kotlin.math.sin
import kotlin.math.PI
import kotlin.math.roundToInt

internal data class ArtworkFlipFrame(
    val showBack: Boolean,
    val rotationY: Float,
    val blurFraction: Float,
)

internal fun artworkFlipCameraDistance(width: Float, height: Float): Float =
    // RenderNode forwards this to SkCamera in inches, which converts to points.
    // A three-edge distance shortens the far edge as in the supplied reference.
    maxOf(width, height, 1f) * 3f / 72f

internal fun artworkFlipFrame(progress: Float, direction: Int): ArtworkFlipFrame {
    // ⚠️ 这里**不能**把 progress 夹到 0..1：结尾过冲段会到 1.06，
    // 夹住就没越界效果了。但 showBack / 模糊要按"夹住后的值"判断：
    // - showBack：p >= 0.5 就是背面，过冲段（1.06）当然也是背面；
    // - 模糊：过冲段已经"翻正"了，不该再模糊，否则会闪一下糊。
    val raw = progress
    val p = raw.coerceIn(0f, 1f)
    val showBack = p >= 0.5f
    val sign = if (direction < 0) -1f else 1f
    return ArtworkFlipFrame(
        showBack = showBack,
        // 用未夹住的 raw 算角度：超过 1 时 rotationY 会略微反向（越过 0° 一点）
        rotationY = sign * (180f * raw - if (showBack) 180f else 0f),
        // 只有真正的"翻到侧面"才模糊；过冲段（raw > 1）视为已到位
        blurFraction = if (raw <= 0f || raw >= 1f) 0f else sin(PI * p).toFloat(),
    )
}

/** 一次翻转请求（见 [rememberArtworkFlipState] 的队列说明） */
private data class FlipRequest<T>(
    val target: ArtworkTarget<T>,
    val targetReady: Boolean,
    val animate: Boolean,
    val direction: Int,
    val durationMillis: Int,
)

@Composable
internal fun <T> rememberArtworkFlipState(
    target: ArtworkTarget<T>,
    requestedContentKey: Any?,
    targetReady: Boolean,
    animate: Boolean,
    direction: Int,
    durationMillis: Int,
): ArtworkFlipState<T> {
    val state = remember { ArtworkFlipState(target.value, target.contentKey) }
    // ── 请求队列（conflated）驱动动画，而不是 LaunchedEffect 直接跑动画 ──
    //
    // 旧实现：LaunchedEffect(target, ready, direction…) { transitionTo(…) }，
    // 任何一个 key 变化都会**取消**进行中的 animateTo —— 快速切歌时这一圈被停在
    // 半路，下一次调用又从半路重来，观感就是"来不及转，抖了两下就不转了"，极端情况
    // 还会停在半路（progress 卡在中间，没人再推它）。
    //
    // 现在 key 变化只往队列塞一个"最新请求"（未处理的旧请求被覆盖），动画由
    // 独立协程按顺序执行：当前这一圈一定转完（越界回弹也完整播完），再立刻转最新目标。
    // 顺带修掉 targetReady 抖动导致的"翻到一半又倒回去"（settleVisible 排到转完之后，
    // 那时已经不是在转状态，直接空转返回）。
    val requests = remember { Channel<FlipRequest<T>>(Channel.CONFLATED) }
    LaunchedEffect(state) {
        for (request in requests) {
            val value = request.target.value
            when {
                !request.animate -> state.snapTo(value, request.target.contentKey)
                !request.targetReady -> state.settleVisible(request.durationMillis)
                value == null -> state.snapTo(null, request.target.contentKey)
                else -> state.transitionTo(
                    value,
                    request.target.contentKey,
                    request.direction,
                    request.durationMillis,
                )
            }
        }
    }
    LaunchedEffect(target, requestedContentKey, targetReady, animate, direction, durationMillis) {
        requests.trySend(FlipRequest(target, targetReady, animate, direction, durationMillis))
    }
    return state
}

internal class ArtworkFlipState<T>(
    initialValue: T?, initialKey: Any?, initialPlaceholder: Boolean = false,
) {
    var front by mutableStateOf(initialValue)
        private set
    var back by mutableStateOf<T?>(null)
        private set
    private var frontIsPlaceholder by mutableStateOf(initialPlaceholder)
    private var backIsPlaceholder by mutableStateOf(false)
    private var frontKey: Any? = initialKey
    private var backKey: Any? = null
    private var direction by mutableStateOf(1)
    val progress = Animatable(1f)
    // Keep the incoming face active until it is promoted to the front.
    val isRunning: Boolean get() = back != null
    val frame: ArtworkFlipFrame
        get() {
            val p = if (isRunning) progress.value else 0f
            return artworkFlipFrame(p, direction)
        }
    val visibleValue: T? get() = if (isRunning && frame.showBack) back else front

    /**
     * 组合期读取的"可见内容"（2026-10-24 流畅度改造）：
     * 只随 front/back 两个 mutableStateOf 变化（换歌翻过中点时切一次），
     * **不读 progress**——翻转每帧推进不再触发 FlipLayer 重组，
     * rotationY/blur/showBack 全部在绘制阶段读 [frame]。
     *
     * ⚠️ 2026-10-26：`progress.value >= 0.5f` 必须包在 derivedStateOf 里。
     * 直接在组合期读 progress 是"每帧写都会让读者失效"——快照系统不做阈值判断，
     * 结果就是翻转期间 FlipLayer 每帧重组一次（内容节点重建），快切时观感发颤。
     * derivedStateOf 只在布尔结果翻转（翻过中点）时通知一次。
     */
    private val visibleIsBack by derivedStateOf { isRunning && progress.value >= 0.5f }
    val visibleValueForComposition: T?
        get() = if (visibleIsBack) back ?: front else front
    val visibleContentKey: Any? get() = if (isRunning && frame.showBack) backKey else frontKey
    val visibleIsPlaceholder: Boolean
        get() = if (isRunning && frame.showBack) backIsPlaceholder else frontIsPlaceholder

    suspend fun snapTo(value: T?, key: Any?, isPlaceholder: Boolean = false) {
        front = value
        frontKey = key
        frontIsPlaceholder = isPlaceholder
        back = null
        backKey = null
        backIsPlaceholder = false
        progress.snapTo(1f)
    }

    suspend fun transitionTo(
        value: T,
        key: Any?,
        requestedDirection: Int,
        durationMillis: Int,
        isPlaceholder: Boolean = false,
        canStartNextTurn: () -> Boolean = { true },
    ) {
        if (front == null) {
            snapTo(value, key, isPlaceholder)
            return
        }
        if (isRunning) {
            if (key == backKey || value === back) {
                back = value
                backKey = key
                backIsPlaceholder = isPlaceholder
                finish(durationMillis)
                return
            }
            if (progress.value < 0.5f) {
                if (key == frontKey || value === front) {
                    // ⚠️ 顺序：先收回到正面（挂起动画），**之后**再改 frontKey/front。
                    // 反过来的话，收回途中一旦被打断，就会留下"frontKey 已是新内容、front
                    // 还是旧图"的不一致；等同一首歌的封面补全再来时走 key==frontKey 分支 →
                    // 直接换图、不翻转，观感就是"突然不转了"。
                    settleToFront(durationMillis)
                    front = value
                    frontKey = key
                    frontIsPlaceholder = isPlaceholder
                    return
                }
                back = value
                backKey = key
                backIsPlaceholder = isPlaceholder
                finish(durationMillis)
                return
            }
            finish(durationMillis)
            if (!canStartNextTurn()) return
        }
        if (key == frontKey) {
            front = value
            frontIsPlaceholder = isPlaceholder
            return
        }
        // Confirmed identical artwork can belong to consecutive songs.
        if (value === front) {
            frontKey = key
            frontIsPlaceholder = isPlaceholder
            return
        }
        // Reset before installing the next back so it cannot inherit the endpoint.
        progress.snapTo(0f)
        back = value
        backKey = key
        backIsPlaceholder = isPlaceholder
        direction = if (requestedDirection < 0) -1 else 1
        finish(durationMillis)
    }

    suspend fun settleVisible(durationMillis: Int) {
        if (!isRunning) return
        if (progress.value < 0.5f) settleToFront(durationMillis) else finish(durationMillis)
    }

    private suspend fun settleToFront(durationMillis: Int) {
        progress.animateTo(
            0f,
            tween((durationMillis * progress.value).roundToInt(), easing = FastOutSlowInEasing),
        )
        back = null
        backKey = null
        backIsPlaceholder = false
    }

    private suspend fun finish(durationMillis: Int) {
        // ── 结尾轻微越界再回正 ──
        // 参考实现是直接 tween(1f) 收住，观感像"啪"地贴上；
        // 这里先冲过 1 一点点，再**用弹簧**回到 1。
        //
        // ⚠️ 2026-10-24 用户口径：结尾回弹"太重，像撞到东西弹回来"——
        // 要的是"没力继续压下去才轻缓落回来"。原 1.05（≈9°）+ 刚度 220 太冲，
        // 改为 1.02（≈3.6°）+ 刚度 140：越位幅度减半以上、回程更慢更软。
        //
        // ⚠️ 回程用 spring 而不是 tween：
        // 之前用 tween(180, FastOutSlowIn) 收，速度先快后慢、末端硬停，看着"生硬"。
        // 弹簧是"减速进入终点"的物理曲线，收尾自然、没有顿挫感。
        // dampingRatio 取 1.0（临界阻尼）—— 不会再弹第二次，只平滑贴合。
        //
        // ⚠️ 重入安全（同步自 Melox 修复）：切歌时 transitionTo 可能对同一 back 再次进入 finish。
        // 若 progress 已到达过冲点（>=1），再 animateTo(1.04, tween(0)) 会瞬跳一下；
        // 此时直接从当前角度 spring 回正即可，过冲已在上一轮完成。
        val start = progress.value
        if (start < 1f) {
            val remaining = (durationMillis * (1f - start)).roundToInt().coerceAtLeast(60)
            progress.animateTo(
                ARTWORK_FLIP_OVERSHOOT,
                tween(remaining, easing = FastOutSlowInEasing),
            )
            progress.animateTo(
                1f,
                spring(
                    dampingRatio = 1f,
                    stiffness = 100f,
                    visibilityThreshold = 0.001f,
                ),
            )
        } else {
            progress.animateTo(
                1f,
                spring(
                    dampingRatio = 1f,
                    stiffness = 100f,
                    visibilityThreshold = 0.001f,
                ),
            )
        }
        front = back
        frontKey = backKey
        frontIsPlaceholder = backIsPlaceholder
        back = null
        backKey = null
        backIsPlaceholder = false
    }
}

/** 翻转结尾的越界量：1.05 = 约 9°（180° 的 5%） */
// 结尾越位幅度：1.04 ≈ 越过平面 7.2°（2026-10-24 用户口径：旋转角度要大一些）。
// 收尾不再用硬弹簧（220 像撞墙回弹），刚度 100 + 临界阻尼 = 力度耗尽后轻缓落回。
private const val ARTWORK_FLIP_OVERSHOOT = 1.04f
