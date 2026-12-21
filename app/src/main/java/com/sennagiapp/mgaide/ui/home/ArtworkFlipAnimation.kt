package com.sennagiapp.mgaide.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 封面翻转动画（照搬 Melox 的 `ArtworkFlipAnimation` / `ArtworkFlipLayer`）。
 *
 * 切歌时封面沿 **Y 轴翻转 180°**：
 * - 前 50% 旧封面向后翻走（转出侧面 + 逐渐模糊），
 * - 过了中点换成新封面，从另一侧转正（模糊逐渐消退），
 * - 翻转方向由上/下一首决定（下一首往一个方向、上一首往反方向）。
 *
 * 转轴用 `rotationY` + `cameraDistance`（透视让远端边缘缩短），
 * 模糊用动态半径 `min(w,h) * 0.08 * sin(π·p)` —— 侧面时最糊、正对时清晰。
 */
internal data class ArtworkFlipFrame(
    val showBack: Boolean,
    val rotationY: Float,
    val blurFraction: Float,
)

/**
 * 透视相机距离：Skia 以英寸为单位、再换算成点，
 * 取三倍边长（`max(w,h) * 3 / 72`）使翻转时远端边缘的收缩程度与参考实现一致。
 */
internal fun artworkFlipCameraDistance(width: Float, height: Float): Float =
    maxOf(width, height, 1f) * 3f / 72f

/**
 * 按进度算一帧：
 * @param progress 0 = 完全显示旧封面，1 = 完全显示新封面
 * @param direction <0 = 反向翻转（上一首），>0 = 正向（下一首）
 */
internal fun artworkFlipFrame(progress: Float, direction: Int): ArtworkFlipFrame {
    val p = progress.coerceIn(0f, 1f)
    val showBack = p >= 0.5f
    val sign = if (direction < 0) -1f else 1f
    return ArtworkFlipFrame(
        showBack = showBack,
        // 过中点后减去 180°，让"背面"以正面朝向出现，读起来是同一面继续转正
        rotationY = sign * (180f * p - if (showBack) 180f else 0f),
        // 两端为 0、中点（侧面）最大 —— 侧面看过去最糊
        blurFraction = if (p == 0f || p == 1f) 0f else sin(PI * p).toFloat(),
    )
}

/**
 * 翻转状态机：维护「正面 / 背面」两张封面与翻转进度。
 *
 * 关键点是**被打断时的处理**：连续快速切歌时不能从头再来，
 * 而是根据当前进度决定"先收回到正面"还是"先转完这一圈再开下一圈"，
 * 避免封面闪回上一张。这部分逻辑与参考实现逐条对应。
 */
internal class ArtworkFlipState<T>(
    initialValue: T?,
    initialKey: Any?,
    initialPlaceholder: Boolean = false,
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

    /** 是否正在翻转（存在背面内容） */
    val isRunning: Boolean get() = back != null

    val frame: ArtworkFlipFrame
        get() = artworkFlipFrame(if (isRunning) progress.value else 0f, direction)

    /** 当前应该画哪一张 */
    val visibleValue: T? get() = if (isRunning && frame.showBack) back else front

    val visibleContentKey: Any?
        get() = if (isRunning && frame.showBack) backKey else frontKey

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
            // 已翻过一半：这一圈还没转完就跑来新内容 —— 直接把背面换掉，继续转完
            if (key == backKey) {
                back = value
                backKey = key
                backIsPlaceholder = isPlaceholder
                finish(durationMillis)
                return
            }
            if (progress.value < 0.5f) {
                // 还没过半：要是新内容其实还是原来那张，就收回到正面
                if (key == frontKey) {
                    frontKey = key
                    settleToFront(durationMillis)
                    front = value
                    frontIsPlaceholder = isPlaceholder
                    return
                }
                // 否则用新内容替换背面，继续转完
                back = value
                backKey = key
                backIsPlaceholder = isPlaceholder
                finish(durationMillis)
                return
            }
            // 过半了：先转完这一圈，再决定能不能开下一圈
            finish(durationMillis)
            if (!canStartNextTurn()) return
        }
        if (key == frontKey) {
            // 同一首歌刷新（封面补全等）：只更新内容，不翻转
            front = value
            frontIsPlaceholder = isPlaceholder
            return
        }
        // 封面已经对了、只是 key 变了（富化）：同样不翻转
        if (value === front) {
            frontKey = key
            frontIsPlaceholder = isPlaceholder
            return
        }
        // 新的一圈：进度归零再装背面，否则会继承上一圈的终点
        progress.snapTo(0f)
        back = value
        backKey = key
        backIsPlaceholder = isPlaceholder
        direction = if (requestedDirection < 0) -1 else 1
        finish(durationMillis)
    }

    /** 数据没就绪时，把翻转停在"看起来最合理"的那一面 */
    suspend fun settleVisible(durationMillis: Int) {
        if (!isRunning) return
        if (progress.value < 0.5f) settleToFront(durationMillis) else finish(durationMillis)
    }

    /** 收回正面（中止翻转） */
    private suspend fun settleToFront(durationMillis: Int) {
        progress.animateTo(
            0f,
            tween((durationMillis * progress.value).roundToInt(), easing = FastOutSlowInEasing),
        )
        back = null
        backKey = null
        backIsPlaceholder = false
    }

    /** 转完这一圈，把背面提为正面 */
    private suspend fun finish(durationMillis: Int) {
        progress.animateTo(
            1f,
            tween((durationMillis * (1f - progress.value)).roundToInt(), easing = FastOutSlowInEasing),
        )
        front = back
        frontKey = backKey
        frontIsPlaceholder = backIsPlaceholder
        back = null
        backKey = null
        backIsPlaceholder = false
    }
}

/**
 * 把 [ArtworkFlipState] 与"当前应显示的封面"绑定起来。
 *
 * @param target 目标封面（可为 null = 还没有封面）
 * @param requestedContentKey 目标封面所属的曲目身份
 * @param targetReady 封面是否已就绪（未就绪时不动画，只把翻转停在合理的一侧）
 * @param animate false = 直接吸附（进入播放界面时不该播翻转）
 * @param direction 翻转方向：>0 下一首，<0 上一首
 */
@Composable
internal fun <T> rememberArtworkFlipState(
    target: T?,
    requestedContentKey: Any?,
    targetReady: Boolean,
    animate: Boolean,
    direction: Int,
    durationMillis: Int,
): ArtworkFlipState<T> {
    val state = remember { ArtworkFlipState(target, requestedContentKey) }
    LaunchedEffect(target, requestedContentKey, targetReady, animate, direction, durationMillis) {
        if (!animate) {
            state.snapTo(target, requestedContentKey)
        } else if (!targetReady) {
            state.settleVisible(durationMillis)
        } else if (target == null) {
            state.snapTo(null, requestedContentKey)
        } else {
            state.transitionTo(target, requestedContentKey, direction, durationMillis)
        }
    }
    return state
}
