package com.sennagiapp.mgaide.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

/**
 * MGAide 自定义 Checkbox 组件
 * 参考 MIUIX Checkbox 设计，遵循项目主题色
 *
 * 尺寸：26dp x 26dp
 * 形状：圆形
 * 动画：勾选勾号绘制动画
 */
@Composable
fun MgCheckbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: MgCheckboxColors = MgCheckboxDefaults.colors()
) {
    val currentOnCheckedChange by rememberUpdatedState(onCheckedChange)
    val hapticFeedback = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    // 按压缩放动画
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.85f else 1f,
        animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing),
        label = "checkboxScale"
    )

    // 背景颜色动画
    val backgroundColor = if (checked) {
        if (enabled) colors.checkedBackgroundColor else colors.disabledCheckedBackgroundColor
    } else {
        if (enabled) colors.uncheckedBackgroundColor else colors.disabledUncheckedBackgroundColor
    }

    // 前景颜色（勾号）
    val foregroundColor = if (checked) {
        if (enabled) colors.checkedForegroundColor else colors.disabledCheckedForegroundColor
    } else {
        if (enabled) colors.uncheckedForegroundColor else colors.disabledUncheckedForegroundColor
    }

    // 勾号透明度动画
    val checkAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (checked) {
            tween(durationMillis = 10, easing = FastOutSlowInEasing)
        } else {
            tween(durationMillis = 150, easing = FastOutSlowInEasing)
        },
        label = "checkAlpha"
    )

    // 勾号绘制动画 - 起始点修剪
    val checkStartTrim by animateFloatAsState(
        targetValue = if (checked) 0.186f else 0.1f,
        animationSpec = if (checked) {
            tween(durationMillis = 200, easing = FastOutSlowInEasing)
        } else {
            keyframes {
                durationMillis = 300
                0.1f at 300
            }
        },
        label = "checkStartTrim"
    )

    // 勾号绘制动画 - 结束点修剪
    val checkEndTrim by animateFloatAsState(
        targetValue = if (checked) 0.803f else 0.1f,
        animationSpec = if (checked) {
            keyframes {
                durationMillis = 300
                0.85f at 200 using FastOutSlowInEasing
                0.803f at 300 using FastOutSlowInEasing
            }
        } else {
            keyframes {
                durationMillis = 300
                0.1f at 300
            }
        },
        label = "checkEndTrim"
    )

    val checkPath = remember { Path() }

    val finalModifier = if (currentOnCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            onValueChange = {
                currentOnCheckedChange!!(it)
                hapticFeedback.performHapticFeedback(
                    if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                )
            },
            enabled = enabled,
            role = Role.Checkbox,
            indication = null,
            interactionSource = interactionSource
        )
    } else {
        modifier
    }

    Box(
        modifier = modifier
            .wrapContentSize(Alignment.Center)
            .requiredSize(26.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(androidx.compose.foundation.shape.CircleShape)
            .drawWithCache {
                // 视口大小参考 MIUIX 设计
                val viewportSize = 23f
                val strokeWidth = size.width * 0.09f
                val centerX = size.width / 2
                val centerY = size.height / 2
                val viewportCenterX = viewportSize / 2
                val viewportCenterY = viewportSize / 2

                // 勾号三个点坐标
                val startPoint = Offset(
                    centerX + ((5f - viewportCenterX) / viewportSize * size.width),
                    centerY + ((9.4f - viewportCenterY) / viewportSize * size.height)
                )
                val middlePoint = Offset(
                    centerX + ((10.3f - viewportCenterX) / viewportSize * size.width),
                    centerY + ((14.9f - viewportCenterY) / viewportSize * size.height)
                )
                val endPoint = Offset(
                    centerX + ((17.9f - viewportCenterX) / viewportSize * size.width),
                    centerY + ((5.1f - viewportCenterY) / viewportSize * size.height)
                )

                val firstSegmentLength = (middlePoint - startPoint).getDistance()
                val secondSegmentLength = (endPoint - middlePoint).getDistance()

                val cache = CheckmarkCache(
                    startPoint = startPoint,
                    middlePoint = middlePoint,
                    endPoint = endPoint,
                    firstSegmentLength = firstSegmentLength,
                    secondSegmentLength = secondSegmentLength,
                    strokeWidth = strokeWidth
                )

                onDrawBehind {
                    // 绘制背景圆形（选中时填充，未选中时透明）
                    drawCircle(color = backgroundColor)

                    // 未选中时绘制外圈圆环，与选中填充圆保持同外径
                    if (checkAlpha < 1f) {
                        drawCircle(
                            color = foregroundColor,
                            alpha = 1f - checkAlpha,
                            style = Stroke(width = strokeWidth)
                        )
                    }

                    // 绘制勾号
                    if (checkAlpha > 0) {
                        drawTrimmedCheckmark(
                            color = foregroundColor,
                            alpha = checkAlpha,
                            trimStart = checkStartTrim,
                            trimEnd = checkEndTrim,
                            path = checkPath,
                            cache = cache
                        )
                    }
                }
            }
            .then(finalModifier)
    ) {}
}

/**
 * 勾号缓存数据
 */
private data class CheckmarkCache(
    val startPoint: Offset,
    val middlePoint: Offset,
    val endPoint: Offset,
    val firstSegmentLength: Float,
    val secondSegmentLength: Float,
    val strokeWidth: Float
)

/**
 * 绘制修剪后的勾号
 */
private fun DrawScope.drawTrimmedCheckmark(
    color: Color,
    alpha: Float = 1f,
    trimStart: Float,
    trimEnd: Float,
    path: Path,
    cache: CheckmarkCache
) {
    path.rewind()

    val totalLength = cache.firstSegmentLength + cache.secondSegmentLength
    val startDistance = totalLength * trimStart
    val endDistance = totalLength * trimEnd

    // 第一段（左下到中间）
    if (startDistance < cache.firstSegmentLength && endDistance > 0) {
        val segStartRatio = (startDistance / cache.firstSegmentLength).coerceIn(0f, 1f)
        val segEndRatio = (endDistance / cache.firstSegmentLength).coerceIn(0f, 1f)

        val startX = cache.startPoint.x + (cache.middlePoint.x - cache.startPoint.x) * segStartRatio
        val startY = cache.startPoint.y + (cache.middlePoint.y - cache.startPoint.y) * segStartRatio
        val endX = cache.startPoint.x + (cache.middlePoint.x - cache.startPoint.x) * segEndRatio
        val endY = cache.startPoint.y + (cache.middlePoint.y - cache.startPoint.y) * segEndRatio

        path.moveTo(startX, startY)
        path.lineTo(endX, endY)
    }

    // 第二段（中间到右上）
    if (endDistance > cache.firstSegmentLength) {
        val segStartRatio = ((startDistance - cache.firstSegmentLength) / cache.secondSegmentLength)
            .coerceIn(0f, 1f)
        val segEndRatio = ((endDistance - cache.firstSegmentLength) / cache.secondSegmentLength)
            .coerceIn(0f, 1f)

        val startX = cache.middlePoint.x + (cache.endPoint.x - cache.middlePoint.x) * segStartRatio
        val startY = cache.middlePoint.y + (cache.endPoint.y - cache.middlePoint.y) * segStartRatio
        val endX = cache.middlePoint.x + (cache.endPoint.x - cache.middlePoint.x) * segEndRatio
        val endY = cache.middlePoint.y + (cache.endPoint.y - cache.middlePoint.y) * segEndRatio

        if (startDistance < cache.firstSegmentLength) {
            path.lineTo(endX, endY)
        } else {
            path.moveTo(startX, startY)
            path.lineTo(endX, endY)
        }
    }

    drawPath(
        path = path,
        color = color,
        alpha = alpha,
        style = Stroke(
            width = cache.strokeWidth,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            miter = 10.0f
        )
    )
}

/**
 * Checkbox 颜色配置类
 */
class MgCheckboxColors(
    val checkedForegroundColor: Color,
    val uncheckedForegroundColor: Color,
    val disabledCheckedForegroundColor: Color,
    val disabledUncheckedForegroundColor: Color,
    val checkedBackgroundColor: Color,
    val uncheckedBackgroundColor: Color,
    val disabledCheckedBackgroundColor: Color,
    val disabledUncheckedBackgroundColor: Color
)

/**
 * Checkbox 默认配置
 */
object MgCheckboxDefaults {
    @Composable
    fun colors(
        checkedForegroundColor: Color = Color.White,
        uncheckedForegroundColor: Color = MaterialTheme.colorScheme.primary,
        disabledCheckedForegroundColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        disabledUncheckedForegroundColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        checkedBackgroundColor: Color = MaterialTheme.colorScheme.primary,
        uncheckedBackgroundColor: Color = Color.Transparent,
        disabledCheckedBackgroundColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
        disabledUncheckedBackgroundColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
    ): MgCheckboxColors = MgCheckboxColors(
        checkedForegroundColor = checkedForegroundColor,
        uncheckedForegroundColor = uncheckedForegroundColor,
        disabledCheckedForegroundColor = disabledCheckedForegroundColor,
        disabledUncheckedForegroundColor = disabledUncheckedForegroundColor,
        checkedBackgroundColor = checkedBackgroundColor,
        uncheckedBackgroundColor = uncheckedBackgroundColor,
        disabledCheckedBackgroundColor = disabledCheckedBackgroundColor,
        disabledUncheckedBackgroundColor = disabledUncheckedBackgroundColor
    )
}


