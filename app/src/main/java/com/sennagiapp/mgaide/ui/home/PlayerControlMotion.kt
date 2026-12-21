package com.sennagiapp.mgaide.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * 「上一首 / 下一首」图标的点击动效（照搬 Melox 的 `TrackSkipIconMotion`）。
 *
 * 图标被拆成**三角形**和**竖条**两个独立图层，点一下各走各的曲线：
 * - 三角形：先快速前进一小段（60ms 线性出），再用 300ms 缓慢归位 —— 像被"推了一下"；
 * - 竖条：延迟 60ms 后 100ms 线性冲出，再用**临界阻尼**弹簧（`dampingRatio = 1f`）平滑归位，
 *   且把上一段的末速度接进来，所以归位不会顿；
 * - 整体同时缩到 0.82 再弹回 1（100ms 出 + 弹簧回）；
 * - 竖条自身高度压到 0.84 再弹回（模拟被"挤"了一下）。
 *
 * 三段动画并行、各自带弹簧收尾，所以连点也能保持顺滑（速度会被继承）。
 */
internal class TrackSkipIconMotion {
    val triangle = Animatable(0f, visibilityThreshold = 0.01f)
    val bar = Animatable(0f, visibilityThreshold = 0.01f)
    val scale = Animatable(1f, visibilityThreshold = 0.001f)
    val barHeight = Animatable(1f, visibilityThreshold = 0.001f)
    private var barVelocity = 0f

    suspend fun play() = coroutineScope {
        launch {
            triangle.animateTo(1f, tween(60, easing = LinearOutSlowInEasing))
            triangle.animateTo(0f, tween(300, easing = LinearOutSlowInEasing))
        }
        launch {
            bar.animateTo(
                1f,
                tween(100, delayMillis = if (bar.value == 0f) 60 else 0, easing = LinearEasing),
                initialVelocity = barVelocity,
            ) { barVelocity = velocity }
            bar.animateTo(
                0f,
                spring(dampingRatio = 1f, stiffness = 300f, visibilityThreshold = 0.01f),
                initialVelocity = barVelocity,
            ) { barVelocity = velocity }
            barVelocity = 0f
        }
        launch {
            scale.animateTo(0.82f, tween(100, easing = FastOutSlowInEasing))
            scale.animateTo(1f, spring(dampingRatio = 1f, stiffness = 300f, visibilityThreshold = 0.001f))
        }
        launch {
            barHeight.animateTo(
                0.84f,
                tween(160, delayMillis = if (barHeight.value == 1f) 60 else 0, easing = FastOutSlowInEasing),
            )
            barHeight.animateTo(
                1f,
                spring(dampingRatio = 1f, stiffness = 300f, visibilityThreshold = 0.001f),
            )
        }
    }
}

/** 图标字形的有效宽度（24 单位视口内），两个位移量都以它为基准换算 */
internal const val TRACK_SKIP_GLYPH_WIDTH = 22.3531f - 1.875f

/** 三角形前进距离 = 字宽 × 0.13 */
internal const val TRACK_SKIP_TRIANGLE_TRAVEL = TRACK_SKIP_GLYPH_WIDTH * 0.13f

/** 竖条前进距离 = 字宽 × 0.36（比三角形走得远，形成"错位"感） */
internal const val TRACK_SKIP_BAR_TRAVEL = TRACK_SKIP_GLYPH_WIDTH * 0.36f

/**
 * 竖条缩放的原点：仍以图标中心为横向基准，
 * 纵向放在竖条自身中心（24 视口下是 (0.75 + 23.3972) / 48），
 * 这样压高度时是从竖条中间往两头收，而不是整体上移。
 */
internal const val TRACK_SKIP_BAR_PIVOT_Y = (0.75f + 23.3972f) / 48f
