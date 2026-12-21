package com.sennagiapp.mgaide.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.absoluteValue

/**
 * MGAide 自定义 Switch 组件
 * 参考 MIUIX Switch 设计，遵循项目主题色
 *
 * 尺寸：49dp x 28dp
 * 滑块：20dp（正常）/ 22.5dp（按压）
 * 背景：胶囊形状
 */
@Composable
fun MgSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: MgSwitchColors = MgSwitchDefaults.colors(),
    /** 拨动震动反馈开关（播放界面编辑页等需要静默的场合传 false） */
    hapticEnabled: Boolean = true,
) {
    val currentOnCheckedChange by rememberUpdatedState(onCheckedChange)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isDragged by interactionSource.collectIsDraggedAsState()

    val hapticFeedback = LocalHapticFeedback.current
    var hasVibrated by remember { mutableStateOf(false) }
    var hasVibratedOnce by remember { mutableStateOf(false) }
    var rawDragOffset by remember { mutableFloatStateOf(0f) }
    var currentDragInteraction by remember { mutableStateOf<DragInteraction.Start?>(null) }

    // 弹性动画规格
    val springSpec = remember { spring<Dp>(dampingRatio = 0.6f, stiffness = 987f) }

    var dragOffset by remember { mutableFloatStateOf(0f) }

    // 滑块位置动画
    val thumbOffsetState = animateDpAsState(
        targetValue = calculateThumbOffset(
            checked = checked,
            enabled = enabled,
            isPressed = isPressed,
            isDragged = isDragged,
            dragOffset = dragOffset
        ),
        animationSpec = springSpec,
        label = "thumbOffset"
    )

    // 滑块大小动画
    val thumbSizeState = animateDpAsState(
        targetValue = calculateThumbSize(
            enabled = enabled,
            isPressed = isPressed,
            isDragged = isDragged
        ),
        animationSpec = springSpec,
        label = "thumbSize"
    )

    // 滑块颜色动画
    val thumbColorState = animateColorAsState(
        targetValue = if (checked) {
            colors.checkedThumbColor(enabled)
        } else {
            colors.uncheckedThumbColor(enabled)
        },
        label = "thumbColor"
    )

    // 背景颜色动画
    val backgroundColorState = animateColorAsState(
        targetValue = if (checked) {
            colors.checkedTrackColor(enabled)
        } else {
            colors.uncheckedTrackColor(enabled)
        },
        animationSpec = tween(durationMillis = 200),
        label = "backgroundColor"
    )

    val toggleableModifier = if (currentOnCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            onValueChange = {
                currentOnCheckedChange!!(it)
                if (hapticEnabled) {
                    hapticFeedback.performHapticFeedback(
                        if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                    )
                }
            },
            enabled = enabled,
            role = Role.Switch,
            interactionSource = interactionSource,
            indication = null
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .wrapContentSize(Alignment.Center)
            .size(49.dp, 28.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .drawBehind {
                drawRect(backgroundColorState.value)
            }
            .then(toggleableModifier)
    ) {
        // 滑块
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset(thumbOffsetState.value.roundToPx(), 0) }
                .size(thumbSizeState.value)
                .drawBehind {
                    drawCircle(color = thumbColorState.value)
                }
                .then(
                    if (enabled) {
                        Modifier.draggable(
                            orientation = Orientation.Horizontal,
                            state = rememberDraggableState { dragAmount ->
                                rawDragOffset += dragAmount / 2f
                                dragOffset = if (checked) {
                                    rawDragOffset.coerceIn(-21f, 0f)
                                } else {
                                    rawDragOffset.coerceIn(0f, 21f)
                                }

                                // 震动反馈逻辑
                                if (dragOffset in -11f..-10f || dragOffset in 10f..11f) {
                                    hasVibratedOnce = false
                                } else if (dragOffset in -20f..-1f || dragOffset in 1f..20f) {
                                    hasVibrated = false
                                } else if (!hasVibrated) {
                                    if ((checked && dragOffset == -21f) || (!checked && dragOffset == 0f)) {
                                        if (hapticEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOff)
                                        hasVibrated = true
                                        hasVibratedOnce = true
                                    } else if ((checked && dragOffset == 0f) || (!checked && dragOffset == 21f)) {
                                        if (hapticEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOn)
                                        hasVibrated = true
                                        hasVibratedOnce = true
                                    }
                                }
                            },
                            onDragStarted = { _ ->
                                currentDragInteraction = DragInteraction.Start()
                                    .also { interactionSource.tryEmit(it) }
                                hasVibrated = true
                                hasVibratedOnce = false
                                rawDragOffset = 0f
                            },
                            onDragStopped = {
                                if (dragOffset.absoluteValue > 21f / 2f) {
                                    currentOnCheckedChange?.invoke(!checked)
                                }
                                if (!hasVibratedOnce && dragOffset.absoluteValue >= 1f) {
                                    if ((checked && dragOffset <= -11f) || (!checked && dragOffset <= 10f)) {
                                        if (hapticEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOff)
                                    } else if ((checked && dragOffset >= -10f) || (!checked && dragOffset >= 11f)) {
                                        if (hapticEnabled) hapticFeedback.performHapticFeedback(HapticFeedbackType.ToggleOn)
                                    }
                                }
                                currentDragInteraction?.let {
                                    interactionSource.tryEmit(DragInteraction.Stop(it))
                                }
                                dragOffset = 0f
                                rawDragOffset = 0f
                            }
                        )
                    } else {
                        Modifier
                    }
                )
        )
    }
}

/**
 * 计算滑块位置
 */
private fun calculateThumbOffset(
    checked: Boolean,
    enabled: Boolean,
    isPressed: Boolean,
    isDragged: Boolean,
    dragOffset: Float
): androidx.compose.ui.unit.Dp {
    return if (checked) {
        if (!enabled) {
            25.dp
        } else if (isPressed || isDragged) {
            23.75.dp
        } else {
            25.dp
        }
    } else {
        if (!enabled) {
            4.dp
        } else if (isPressed || isDragged) {
            2.75.dp
        } else {
            4.dp
        }
    } + dragOffset.dp
}

/**
 * 计算滑块大小
 */
private fun calculateThumbSize(
    enabled: Boolean,
    isPressed: Boolean,
    isDragged: Boolean
): androidx.compose.ui.unit.Dp {
    return if (!enabled) {
        20.dp
    } else if (isPressed || isDragged) {
        22.5.dp
    } else {
        20.dp
    }
}

/**
 * Switch 颜色配置类
 */
class MgSwitchColors(
    private val checkedThumbColor: Color,
    private val uncheckedThumbColor: Color,
    private val disabledCheckedThumbColor: Color,
    private val disabledUncheckedThumbColor: Color,
    private val checkedTrackColor: Color,
    private val uncheckedTrackColor: Color,
    private val disabledCheckedTrackColor: Color,
    private val disabledUncheckedTrackColor: Color
) {
    fun checkedThumbColor(enabled: Boolean): Color =
        if (enabled) checkedThumbColor else disabledCheckedThumbColor

    fun uncheckedThumbColor(enabled: Boolean): Color =
        if (enabled) uncheckedThumbColor else disabledUncheckedThumbColor

    fun checkedTrackColor(enabled: Boolean): Color =
        if (enabled) checkedTrackColor else disabledCheckedTrackColor

    fun uncheckedTrackColor(enabled: Boolean): Color =
        if (enabled) uncheckedTrackColor else disabledUncheckedTrackColor
}

/**
 * Switch 默认配置
 */
object MgSwitchDefaults {
    @Composable
    fun colors(
        checkedThumbColor: Color = Color.White,
        uncheckedThumbColor: Color = Color.White,
        disabledCheckedThumbColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        disabledUncheckedThumbColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        checkedTrackColor: Color = MaterialTheme.colorScheme.primary,
        uncheckedTrackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
        disabledCheckedTrackColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
        disabledUncheckedTrackColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
    ): MgSwitchColors = MgSwitchColors(
        checkedThumbColor = checkedThumbColor,
        uncheckedThumbColor = uncheckedThumbColor,
        disabledCheckedThumbColor = disabledCheckedThumbColor,
        disabledUncheckedThumbColor = disabledUncheckedThumbColor,
        checkedTrackColor = checkedTrackColor,
        uncheckedTrackColor = uncheckedTrackColor,
        disabledCheckedTrackColor = disabledCheckedTrackColor,
        disabledUncheckedTrackColor = disabledUncheckedTrackColor
    )
}
