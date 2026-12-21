package com.sennagiapp.mgaide.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

private fun rubberBand(distance: Float, dimension: Float, constant: Float = 0.55f): Float {
    val x = abs(distance)
    if (x <= 0f) return 0f
    val d = dimension.coerceAtLeast(1f)
    val result = (x * d * constant) / (d + constant * x)
    return sign(distance) * result
}

/**
 * 分层越位回弹状态
 * 用于追踪越位偏移量
 */
class LayeredOverscrollState {
    val overscrollY = Animatable(0f)

    // 参与回弹的根容器尺寸（px），由 rootModifier 的 onSizeChanged 写入
    var lengthPx by mutableFloatStateOf(1f)
}

/**
 * 分层越位回弹效果
 * 
 * 向下拉时：顶部区域阻力更大（移动更少），底部区域正常阻力
 * 向上拉时：统一效果
 *
 * @param state 越位状态
 * @param topResistMultiplier 顶部区域阻力倍数（向下滑动时生效，值越大阻力越大）
 * @param orientation 方向
 * @return Triple<rootModifier, topModifier, bottomModifier>
 *         rootModifier 应用在最外层容器
 *         topModifier 应用在顶部区域（背景图+头像等）
 *         bottomModifier 应用在底部区域（内容区域）
 */
@Composable
fun rememberLayeredBounceOverscroll(
    state: LayeredOverscrollState = remember { LayeredOverscrollState() },
    topResistMultiplier: Float = 1.6f,
    orientation: Orientation = Orientation.Vertical
): Triple<Modifier, Modifier, Modifier> {
    val scope = rememberCoroutineScope()
    var snapJob by remember { mutableStateOf<Job?>(null) }

    fun axis(offset: Offset): Float = if (orientation == Orientation.Vertical) offset.y else offset.x
    fun axisVelocity(velocity: Velocity): Float = if (orientation == Orientation.Vertical) velocity.y else velocity.x
    fun axisOffset(value: Float): Offset = if (orientation == Orientation.Vertical) Offset(0f, value) else Offset(value, 0f)
    fun axisSizePx(width: Int, height: Int): Float = if (orientation == Orientation.Vertical) height.toFloat() else width.toFloat()

    fun snapTo(value: Float) {
        snapJob?.cancel()
        snapJob = scope.launch { state.overscrollY.snapTo(value) }
    }

    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero

                val current = state.overscrollY.value
                if (abs(current) <= 0.5f) return Offset.Zero

                val delta = axis(available)
                val next = current + delta
                val currentSign = sign(current)
                val nextSign = sign(next)

                if (currentSign != 0f && nextSign != 0f && currentSign != nextSign) {
                    snapTo(0f)
                    return axisOffset(-current)
                }

                snapTo(next)
                return available
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero

                val delta = axis(available)
                if (abs(delta) <= 0.5f) return Offset.Zero

                val previous = state.overscrollY.value
                val newValue = previous + delta
                val target = when {
                    previous > 0f -> newValue.coerceAtLeast(0f)
                    previous < 0f -> newValue.coerceAtMost(0f)
                    else -> newValue
                }
                snapTo(target)
                return available
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val current = state.overscrollY.value
                if (abs(current) <= 0.5f) return Velocity.Zero

                snapJob?.cancel()
                state.overscrollY.animateTo(
                    targetValue = 0f,
                    initialVelocity = axisVelocity(available),
                    animationSpec = spring(stiffness = Spring.StiffnessLow)
                )
                return available
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val v = axisVelocity(available)
                if (abs(v) <= 0.5f) return Velocity.Zero

                snapJob?.cancel()
                state.overscrollY.animateTo(
                    targetValue = 0f,
                    initialVelocity = v,
                    animationSpec = spring(stiffness = Spring.StiffnessLow)
                )
                return available
            }
        }
    }

    val rootModifier = Modifier
        .onSizeChanged { size -> state.lengthPx = axisSizePx(size.width, size.height).coerceAtLeast(1f) }
        .nestedScroll(connection)

    // 顶部区域 Modifier：向下拉时阻力更大
    val topModifier = Modifier.drawWithContent {
        val raw = state.overscrollY.value
        // 向下拉（正值）时增加阻力，向上拉（负值）时正常
        val adjusted = if (raw > 0) raw / topResistMultiplier else raw
        val d = rubberBand(adjusted, state.lengthPx)
        clipRect {
            if (orientation == Orientation.Vertical) {
                translate(top = d) { this@drawWithContent.drawContent() }
            } else {
                translate(left = d) { this@drawWithContent.drawContent() }
            }
        }
    }

    // 底部区域 Modifier：正常阻力
    val bottomModifier = Modifier.drawWithContent {
        val d = rubberBand(state.overscrollY.value, state.lengthPx)
        clipRect {
            if (orientation == Orientation.Vertical) {
                translate(top = d) { this@drawWithContent.drawContent() }
            } else {
                translate(left = d) { this@drawWithContent.drawContent() }
            }
        }
    }

    return Triple(rootModifier, topModifier, bottomModifier)
}

/**
 * 无裁剪回弹平移：与 bottomModifier 使用完全相同的 rubberBand 位移量，
 * 但通过 graphicsLayer 平移，渲染可超出自身布局边界，不会被自身边界裁断。
 *
 * 用于独立于滚动列表之外的图层（如背景图），使其与列表内容保持同一层跟随。
 */
fun Modifier.unclippedBounceTranslation(state: LayeredOverscrollState): Modifier =
    graphicsLayer {
        translationY = rubberBand(state.overscrollY.value, state.lengthPx)
    }
