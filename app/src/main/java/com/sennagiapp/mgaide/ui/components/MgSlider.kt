package com.sennagiapp.mgaide.ui.components

import androidx.annotation.IntRange
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * MGAide 自定义 Slider 组件
 * 直接复制 MIUIX Slider 设计，遵循项目主题色
 *
 * 高度：28dp（默认）
 * 滑块：实心圆，位于轨道内部
 * 轨道：圆角矩形，进度填充到滑块中心
 */
@Composable
@NonRestartableComposable
fun MgSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    @IntRange(from = 0) steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    /** 档位/边缘震动反馈开关（编辑页整体静默口径传 false，与 MgSwitch.hapticEnabled 同款） */
    hapticEnabled: Boolean = true,
    reverseDirection: Boolean = false,
    height: Dp = MgSliderDefaults.MinHeight,
    colors: MgSliderColors = MgSliderDefaults.sliderColors(),
    /** 是否在轨道上画档位圆点（miuix Slider.showKeyPoints 口径） */
    showKeyPoints: Boolean = false,
    /**
     * 自定义圆点位置（miuix Slider.keyPoints 口径）：传入则按这些值画点（如字号滑条只在
     * 标准 1f 处画一个点）；null 且 [showKeyPoints] 时按 [steps] 均分位置画点。
     * 拖动时在 [magnetThreshold] 内磁吸到该点并触发震动。
     */
    keyPoints: List<Float>? = null,
    /** 磁吸阈值（miuix magnetThreshold 口径，占比 0–1）：拖动值距 keyPoint 小于该值时吸附 */
    magnetThreshold: Float = 0.02f,
) {
    require(steps >= 0) { "steps should be >= 0" }
    require(valueRange.start < valueRange.endInclusive) { "valueRange start should be less than end" }

    val hapticFeedback = LocalHapticFeedback.current
    val layoutDirection = LocalLayoutDirection.current
    val effectiveReverseDirection = if (layoutDirection == LayoutDirection.Rtl) !reverseDirection else reverseDirection
    val onValueChangeState by rememberUpdatedState(onValueChange)
    val onValueChangeFinishedState by rememberUpdatedState(onValueChangeFinished)
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var isHoveringThumb by remember { mutableStateOf(false) }
    var layoutWidth by remember { mutableIntStateOf(0) }
    var layoutHeight by remember { mutableIntStateOf(0) }
    val hapticState = remember { SliderHapticState() }
    val interactionSource = remember { MutableInteractionSource() }
    val shape: Shape = CircleShape
    val isPressed by interactionSource.collectIsPressedAsState()

    val coercedValue = value.coerceIn(valueRange.start, valueRange.endInclusive)

    val progressAnimationSpec = if (isDragging) {
        spring<Float>(dampingRatio = 0.9f, stiffness = 1755f)
    } else {
        spring<Float>(dampingRatio = 0.96f, stiffness = 322f)
    }
    val thumbScaleAnimationSpec = spring<Float>(dampingRatio = 0.6f, stiffness = 987f)

    val animatedValueState = animateFloatAsState(coercedValue, progressAnimationSpec)
    val animatedValue by animatedValueState
    val thumbScale by animateFloatAsState(if (isPressed || isDragging || isHoveringThumb) 1.127f else 1f, thumbScaleAnimationSpec)

    val stepFractions = remember(steps) { stepsToTickFractions(steps) }
    // 圆点位置（miuix computeKeyPointFractions 口径）：自定义 keyPoints 优先，否则 steps 均分点
    val keyPointFractions = remember(keyPoints, steps, valueRange, showKeyPoints) {
        when {
            keyPoints != null -> FloatArray(keyPoints.size) { i ->
                ((keyPoints[i] - valueRange.start) / (valueRange.endInclusive - valueRange.start))
                    .coerceIn(0f, 1f)
            }
            showKeyPoints -> stepFractions
            else -> FloatArray(0)
        }
    }
    // 磁吸/停点全集合（miuix computeAllKeyPointFractions 口径）：keyPoints 优先，否则 steps 均分点
    val allKeyPointFractions = remember(keyPoints, steps, valueRange) {
        when {
            keyPoints != null -> FloatArray(keyPoints.size) { i ->
                ((keyPoints[i] - valueRange.start) / (valueRange.endInclusive - valueRange.start))
                    .coerceIn(0f, 1f)
            }
            steps > 0 -> stepFractions
            else -> FloatArray(0)
        }
    }
    // 拖动值解析（miuix resolveValueFromFraction 口径）：steps>0 全量吸附到最近停点；
    // 自定义 keyPoints 在 magnetThreshold 内吸附到该点；其余连续
    val resolveValueFromFraction: (Float) -> Float = remember(steps, valueRange, allKeyPointFractions, magnetThreshold) {
        { fraction: Float ->
            val f = fraction.coerceIn(0f, 1f)
            if (steps > 0) {
                val stepCount = steps + 1
                val stepIndex = (f * stepCount).roundToInt().coerceIn(0, stepCount)
                valueRange.start + (valueRange.endInclusive - valueRange.start) * stepIndex / stepCount
            } else {
                val base = lerp(valueRange.start, valueRange.endInclusive, f)
                if (allKeyPointFractions.isEmpty()) {
                    base
                } else {
                    var closest = allKeyPointFractions[0]
                    var bestDist = abs(closest - f)
                    for (i in 1 until allKeyPointFractions.size) {
                        val dist = abs(allKeyPointFractions[i] - f)
                        if (dist < bestDist) {
                            closest = allKeyPointFractions[i]
                            bestDist = dist
                        }
                    }
                    if (bestDist < magnetThreshold) {
                        valueRange.start + (valueRange.endInclusive - valueRange.start) * closest
                    } else {
                        base
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .then(
                if (enabled) {
                    Modifier
                        .onSizeChanged {
                            layoutWidth = it.width
                            layoutHeight = it.height
                        }
                        .pointerInput(layoutWidth, layoutHeight, effectiveReverseDirection, valueRange) {
                            val thumbRadius = layoutHeight / 2f
                            val availableWidth = (layoutWidth - 2f * thumbRadius).coerceAtLeast(0f)
                            val knobRadius = thumbRadius * 0.72f
                            val hitRadius = knobRadius + (thumbRadius * 0.5f)

                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.last()

                                    if (event.type == PointerEventType.Exit ||
                                        event.type == PointerEventType.Release ||
                                        change.type != PointerType.Mouse
                                    ) {
                                        isHoveringThumb = false
                                        continue
                                    }

                                    val position = change.position
                                    val fraction = (animatedValueState.value - valueRange.start) / (valueRange.endInclusive - valueRange.start)
                                    val effectiveFraction = if (effectiveReverseDirection) 1f - fraction else fraction
                                    val thumbX = thumbRadius + effectiveFraction * availableWidth

                                    val isOver = abs(position.x - thumbX) <= hitRadius
                                    if (isHoveringThumb != isOver) {
                                        isHoveringThumb = isOver
                                    }
                                }
                            }
                        }
                        .hoverable(
                            interactionSource = interactionSource,
                            enabled = enabled,
                        )
                        .draggable(
                            orientation = Orientation.Horizontal,
                            state = rememberDraggableState { dragAmount ->
                                dragOffset += dragAmount
                                val visualFraction = horizontalVisualFraction(dragOffset, layoutWidth, layoutHeight)
                                val fractionForValue = if (effectiveReverseDirection) 1f - visualFraction else visualFraction
                                val calculatedValue = resolveValueFromFraction(fractionForValue)
                                onValueChangeState(calculatedValue)
                                if (hapticEnabled) {
                                    hapticState.handleHapticFeedback(
                                        calculatedValue,
                                        valueRange,
                                        hapticFeedback,
                                        keyPointFractions,
                                        hasCustomKeyPoints = keyPoints != null,
                                    )
                                }
                            },
                            onDragStarted = { offset ->
                                isDragging = true
                                dragOffset = offset.x
                                val visualFraction = horizontalVisualFraction(offset.x, layoutWidth, layoutHeight)
                                val fractionForValue = if (effectiveReverseDirection) 1f - visualFraction else visualFraction
                                val calculatedValue = resolveValueFromFraction(fractionForValue)
                                onValueChangeState(calculatedValue)
                                if (hapticEnabled) hapticState.reset(calculatedValue)
                            },
                            onDragStopped = {
                                isDragging = false
                                onValueChangeFinishedState?.invoke()
                            },
                        )
                        .indication(interactionSource, null)
                } else {
                    Modifier
                },
            )
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(
                    coercedValue,
                    valueRange.start..valueRange.endInclusive,
                    if (steps > 0) steps else 0,
                )
                setProgress { target ->
                    val clamped = target.coerceIn(valueRange.start, valueRange.endInclusive)
                    onValueChangeState(clamped)
                    true
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        SliderTrack(
            shape = shape,
            backgroundColor = colors.backgroundColor(enabled),
            foregroundColor = colors.foregroundColor(enabled),
            thumbColor = colors.thumbColor(enabled),
            keyPointColor = colors.keyPointColor(enabled),
            keyPointForegroundColor = colors.keyPointForegroundColor(enabled),
            value = animatedValue,
            valueRange = valueRange,
            isDragging = isDragging,
            stepFractions = stepFractions,
            keyPointFractions = keyPointFractions,
            thumbScale = thumbScale,
            reverseDirection = effectiveReverseDirection,
            modifier = Modifier.fillMaxWidth().height(height),
        )
    }
}

@Composable
private fun SliderTrack(
    shape: Shape,
    backgroundColor: Color,
    foregroundColor: Color,
    thumbColor: Color,
    keyPointColor: Color,
    keyPointForegroundColor: Color,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    isDragging: Boolean,
    stepFractions: FloatArray,
    keyPointFractions: FloatArray,
    thumbScale: Float,
    reverseDirection: Boolean,
    modifier: Modifier = Modifier,
) {
    val backgroundAlpha by animateFloatAsState(
        targetValue = if (isDragging) 0.044f else 0f,
        animationSpec = tween(150),
        label = "SliderTrackAlpha",
    )

    Canvas(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .drawBehind {
                drawRect(Color.Black, alpha = backgroundAlpha)
            },
    ) {
        val barHeight = size.height
        val barWidth = size.width
        val fraction = (value - valueRange.start) / (valueRange.endInclusive - valueRange.start)

        val thumbRadius = barHeight / 2f
        val availableWidth = (barWidth - 2f * thumbRadius).coerceAtLeast(0f)
        val effectiveFraction = if (reverseDirection) 1f - fraction else fraction
        val centerX = thumbRadius + effectiveFraction * availableWidth
        val startX = if (reverseDirection) barWidth else 0f

        drawLine(
            color = foregroundColor,
            start = Offset(startX, barHeight / 2f),
            end = Offset(centerX, barHeight / 2f),
            strokeWidth = barHeight,
            cap = StrokeCap.Round,
        )

        // 档位圆点（miuix Slider 同款：半径 = 轨高/7.5，滑块经过前的前景侧用高亮色、未到达侧用灰点）
        if (keyPointFractions.isNotEmpty()) {
            val keyPointRadius = barHeight / 7.5f
            for (stepFraction in keyPointFractions) {
                val effectiveStep = if (reverseDirection) 1f - stepFraction else stepFraction
                val x = thumbRadius + effectiveStep * availableWidth
                val isSelected = if (reverseDirection) x >= centerX else x <= centerX
                drawCircle(
                    color = if (isSelected) keyPointForegroundColor else keyPointColor,
                    radius = keyPointRadius,
                    center = Offset(x, barHeight / 2f),
                )
            }
        }

        drawCircle(
            color = thumbColor,
            radius = thumbRadius * 0.72f * thumbScale,
            center = Offset(centerX, barHeight / 2f),
        )
    }
}

/**
 * 滑条震动状态机（miuix SliderHapticEffect.Step 口径）：
 * - 到达两端边缘：GestureThresholdActivate（离边后复位，可再次触发）；
 * - 自定义 keyPoints：进入圆点（阈值 0.005 占比）时 TextHandleMove 一次；
 * - steps 停点：值变化且不在边缘时 TextHandleMove。
 */
internal class SliderHapticState {
    private var edgeFeedbackTriggered: Boolean = false
    private var lastStep: Float = 0f
    private var isAtKeyPoint: Boolean = false

    fun reset(currentValue: Float) {
        edgeFeedbackTriggered = false
        lastStep = currentValue
        isAtKeyPoint = false
    }

    fun handleHapticFeedback(
        currentValue: Float,
        valueRange: ClosedFloatingPointRange<Float>,
        hapticFeedback: HapticFeedback,
        keyPointFractions: FloatArray = floatArrayOf(),
        hasCustomKeyPoints: Boolean = false,
    ) {
        handleEdgeHaptic(currentValue, valueRange, hapticFeedback)
        handleStepHaptic(currentValue, valueRange, hapticFeedback, keyPointFractions, hasCustomKeyPoints)
    }

    private fun handleEdgeHaptic(
        currentValue: Float,
        valueRange: ClosedFloatingPointRange<Float>,
        hapticFeedback: HapticFeedback,
    ) {
        val isAtEdge = currentValue == valueRange.start || currentValue == valueRange.endInclusive
        if (isAtEdge && !edgeFeedbackTriggered) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            edgeFeedbackTriggered = true
        } else if (!isAtEdge) {
            edgeFeedbackTriggered = false
        }
    }

    private fun handleStepHaptic(
        currentValue: Float,
        valueRange: ClosedFloatingPointRange<Float>,
        hapticFeedback: HapticFeedback,
        keyPointFractions: FloatArray,
        hasCustomKeyPoints: Boolean,
    ) {
        val isNotAtEdge = currentValue != valueRange.start && currentValue != valueRange.endInclusive

        if (hasCustomKeyPoints && keyPointFractions.isNotEmpty()) {
            handleKeyPointHaptic(currentValue, valueRange, hapticFeedback, keyPointFractions, isNotAtEdge)
        } else if (currentValue != lastStep && isNotAtEdge) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            lastStep = currentValue
        }
    }

    private fun handleKeyPointHaptic(
        currentValue: Float,
        valueRange: ClosedFloatingPointRange<Float>,
        hapticFeedback: HapticFeedback,
        keyPointFractions: FloatArray,
        isNotAtEdge: Boolean,
    ) {
        val fraction = (currentValue - valueRange.start) / (valueRange.endInclusive - valueRange.start)
        val threshold = 0.005f

        var nearestDist = Float.MAX_VALUE
        for (i in keyPointFractions.indices) {
            val dist = abs(keyPointFractions[i] - fraction)
            if (dist < nearestDist) nearestDist = dist
        }
        val currentlyAtKeyPoint = nearestDist < threshold

        if (currentlyAtKeyPoint && !isAtKeyPoint && isNotAtEdge) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }

        isAtKeyPoint = currentlyAtKeyPoint
    }
}

private fun stepsToTickFractions(steps: Int): FloatArray = if (steps == 0) floatArrayOf() else FloatArray(steps + 2) { it.toFloat() / (steps + 1) }

private fun horizontalVisualFraction(offsetX: Float, sizeWidth: Int, sizeHeight: Int): Float {
    val thumbRadius = sizeHeight / 2f
    val availableWidth = (sizeWidth.toFloat() - 2f * thumbRadius).coerceAtLeast(0f)
    return if (availableWidth == 0f) 0f else ((offsetX - thumbRadius) / availableWidth).coerceIn(0f, 1f)
}

object MgSliderDefaults {
    val MinHeight = 28.dp

    @Composable
    fun sliderColors(
        foregroundColor: Color = MaterialTheme.colorScheme.primary,
        disabledForegroundColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
        backgroundColor: Color = MaterialTheme.colorScheme.surfaceVariant,
        disabledBackgroundColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f),
        thumbColor: Color = Color.White,
        disabledThumbColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        // 档位圆点（miuix sliderKeyPoint / sliderKeyPointForeground 口径：未到达侧灰点、已覆盖侧亮点）
        keyPointColor: Color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f),
        keyPointForegroundColor: Color = Color.White,
    ): MgSliderColors = MgSliderColors(
        foregroundColor = foregroundColor,
        disabledForegroundColor = disabledForegroundColor,
        backgroundColor = backgroundColor,
        disabledBackgroundColor = disabledBackgroundColor,
        thumbColor = thumbColor,
        disabledThumbColor = disabledThumbColor,
        keyPointColor = keyPointColor,
        keyPointForegroundColor = keyPointForegroundColor,
    )
}

@Immutable
data class MgSliderColors(
    private val foregroundColor: Color,
    private val disabledForegroundColor: Color,
    private val backgroundColor: Color,
    private val disabledBackgroundColor: Color,
    private val thumbColor: Color,
    private val disabledThumbColor: Color,
    private val keyPointColor: Color,
    private val keyPointForegroundColor: Color,
) {
    @Stable
    internal fun foregroundColor(enabled: Boolean): Color = if (enabled) foregroundColor else disabledForegroundColor

    @Stable
    internal fun backgroundColor(enabled: Boolean): Color = if (enabled) backgroundColor else disabledBackgroundColor

    @Stable
    internal fun thumbColor(enabled: Boolean): Color = if (enabled) thumbColor else disabledThumbColor

    @Stable
    internal fun keyPointColor(enabled: Boolean): Color = if (enabled) keyPointColor else keyPointColor.copy(alpha = 0.38f)

    @Stable
    internal fun keyPointForegroundColor(enabled: Boolean): Color =
        if (enabled) keyPointForegroundColor else keyPointForegroundColor.copy(alpha = 0.38f)
}
