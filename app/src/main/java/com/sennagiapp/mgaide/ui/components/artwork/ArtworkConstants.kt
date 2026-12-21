package com.sennagiapp.mgaide.ui.components.artwork

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ── 从 Melox 拷贝的封面相关常量 ──
// 这些原本散落在 PlayerSheetTransition.kt / PlayerLayoutSpec.kt / PlayerSheetRenderer.kt
// 三个大文件里，移植时只取需要的部分，避免把上千行与之无关的代码带进来。

/** 切歌时封面淡入淡出的时长（ms） */
internal const val PLAYER_TRACK_ARTWORK_CROSSFADE_DURATION_MILLIS = 400

/** 同一首歌换更高分辨率封面时的短过渡时长（ms） */
internal const val PLAYER_ARTWORK_RESOLUTION_CROSSFADE_DURATION_MILLIS = 100

/** 背景层切换的过渡时长（ms） */
internal const val PLAYBACK_BACKGROUND_TRANSITION_DURATION_MILLIS = 400

/** 封面纵向位移曲线里线性运动所占的比例 */
internal const val PLAYER_ARTWORK_VERTICAL_LINEAR_WEIGHT = 0.4f

/** 封面淡入淡出的缓动 */
internal val PLAYER_TRACK_ARTWORK_CROSSFADE_EASING: Easing = FastOutSlowInEasing

/** 全屏播放器封面位图的请求边长 */
internal val PLAYER_FULL_ARTWORK_REQUEST_SIZE: Dp = 420.dp

/** 全屏播放器封面的圆角 */
internal val PLAYER_FULL_ARTWORK_CORNER_RADIUS: Dp = 12.dp

/** 播放页封面区域：外层容器相对封面的宽高总扩展量 */
internal val PLAYER_ARTWORK_CONTAINER_EXPANSION: Dp = 12.dp

/** 迷你播放器用直角封面时的圆角缩减量 */
internal val MINI_PLAYER_RECTANGULAR_ARTWORK_CORNER_REDUCTION: Dp = 2.dp

/** 迷你播放器层级完全让位给全屏播放器的进度 */
internal const val PLAYER_LAYER_HANDOFF_END_PROGRESS = 0.2f

// ── 从 PlayerSheetRenderer.kt 取的小工具 ──
// （lerp / easeOutCubic 已由 PlayerSheetGeometry.kt 提供，这里不再重复定义）

/**
 * 占位封面（还没有真实封面时）的透明度随播放界面展开进度变化：
 * 从 0.3 渐变到 0.9 —— 面板刚展开时更透，完全展开后才实。
 */
internal fun playerSheetPlaceholderArtworkAlpha(progress: Float): Float {
    val handoff = (progress.coerceIn(0f, 1f) / PLAYER_LAYER_HANDOFF_END_PROGRESS).coerceIn(0f, 1f)
    return lerp(0.3f, 0.9f, easeOutCubic(handoff))
}
