package com.sennagiapp.mgaide.ui.home

import androidx.compose.animation.core.Easing
import androidx.compose.runtime.State
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

// region Easing (mirrors hyper_schedule reference)
internal val OobeQuadraticOutEasing = Easing { fraction ->
    1f - (1f - fraction) * (1f - fraction)
}

internal val OobeCubicOutEasing = Easing { fraction ->
    1f - (1f - fraction) * (1f - fraction) * (1f - fraction)
}

internal val OobeQuartOutEasing = Easing { fraction ->
    val inverse = 1f - fraction
    1f - inverse * inverse * inverse * inverse
}

internal val OobeFifthpowerOutEasing = Easing { fraction ->
    val inverse = 1f - fraction
    1f - inverse * inverse * inverse * inverse * inverse
}
// endregion

// region Morph animation internals
internal data class AnimState(
    val bgAlpha: Float,
    val snapshotAlpha: Float,
    val contentAlpha: Float,
    val translationX: Float,
    val translationY: Float,
    val scale: Float,
    val clipLeft: Float,
    val clipTop: Float,
    val clipRight: Float,
    val clipBottom: Float,
    val progress: Float
)

internal class MorphClipShape(
    private val screenCornerRadiusPx: Float,
    private val startCornerRadiusPx: Float,
    private val animState: State<AnimState>
) : Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val s = animState.value
        val radiusPx = when {
            s.progress >= 1f -> 0f
            s.progress <= 0.7f -> startCornerRadiusPx + (screenCornerRadiusPx - startCornerRadiusPx) * (s.progress / 0.7f)
            else -> screenCornerRadiusPx
        }
        val radiusDp = (radiusPx / s.scale / density.density).dp
        val radius = with(density) { radiusDp.toPx() }
        val left = if (s.clipLeft.isFinite()) s.clipLeft else 0f
        val top = if (s.clipTop.isFinite()) s.clipTop else 0f
        val right = if (s.clipRight > 0f && s.clipRight.isFinite()) s.clipRight else size.width
        val bottom = if (s.clipBottom > 0f && s.clipBottom.isFinite()) s.clipBottom else size.height
        return Outline.Rounded(
            RoundRect(
                rect = Rect(
                    left = left.coerceAtLeast(0f),
                    top = top.coerceAtLeast(0f),
                    right = right.coerceAtMost(size.width),
                    bottom = bottom.coerceAtMost(size.height)
                ),
                topLeft = CornerRadius(radius, radius),
                topRight = CornerRadius(radius, radius),
                bottomRight = CornerRadius(radius, radius),
                bottomLeft = CornerRadius(radius, radius)
            )
        )
    }
}
// endregion
