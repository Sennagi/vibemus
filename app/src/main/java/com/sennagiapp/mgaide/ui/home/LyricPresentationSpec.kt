/*
 * 歌词呈现规格：把「歌词长什么样」从「歌词怎么交互」里拆出来。
 *
 * 本文件中的 [lyricTranslationAlpha]、[lyricBlurRadiusTarget]、
 * [lyricLineVerticalPaddingDp]、[LYRIC_FOCUS_SCALE_IN_DURATION_MS] 等
 * 数值与公式移植自 Melox 项目的 ui/screen/playback/LyricsView.kt。
 *
 *   上游项目：https://github.com/Inefy-03/Melox
 *   上游文件：app/src/main/java/com/melox/player/ui/screen/playback/LyricsView.kt
 *   许可：    Apache License 2.0（该文件首行 SPDX-License-Identifier: Apache-2.0）
 *
 * 依 Apache-2.0 第 4 条，此处声明所做改动：
 *   · 只取其中的呈现参数与纯函数，未沿用其 LazyColumn + 程序化滚动的滚动体系
 *     （MGAide 用自绘绝对定位 + 每行独立弹簧，见 SpringLyricsList）；
 *   · 参数改为按 MGAide 的数据模型（LrcEntry / LrcWord）与命名习惯重写；
 *   · 未移植其 programmaticTranslationY 整表软追赶（MGAide 的逐行波浪 stagger
 *     在换行衔接上更细），亦未移植其音节级平衡换行
 *     （MGAide 走 TextLayoutResult 的像素级扫过，已支持字符级）。
 *
 * 所有函数均为纯函数，便于单测锁死行为。
 */

package com.sennagiapp.mgaide.ui.home

import androidx.compose.ui.unit.dp

// ---------------------------------------------------------------------------
// 文字亮度与缩放
// ---------------------------------------------------------------------------

/** 非焦点行文字不透明度。 */
internal const val LYRIC_INACTIVE_TEXT_ALPHA = 0.4f

/** 焦点行文字不透明度。 */
internal const val LYRIC_FOCUSED_TEXT_ALPHA = 1f

/** 播放中非焦点行的缩放；焦点行与暂停态一律 100%。 */
internal const val LYRIC_UNFOCUSED_SCALE = 0.98f

/** 文字亮度的渐变时长（ms）。 */
internal const val LYRIC_FOCUS_ALPHA_DURATION_MS = 180

/** 焦点行缩放时长（ms）：入场慢、出场快。 */
internal const val LYRIC_FOCUS_SCALE_IN_DURATION_MS = 600
internal const val LYRIC_FOCUS_SCALE_OUT_DURATION_MS = 300

/** 某行的文字亮度目标。 */
internal fun lyricLineAlphaTarget(isFocused: Boolean): Float =
    if (isFocused) LYRIC_FOCUSED_TEXT_ALPHA else LYRIC_INACTIVE_TEXT_ALPHA

/** 某行的缩放目标。暂停时不缩放，避免静止画面里行还在微动。 */
internal fun lyricLineScaleTarget(isFocused: Boolean, isPlaying: Boolean): Float =
    if (!isPlaying || isFocused) 1f else LYRIC_UNFOCUSED_SCALE

/** 某行缩放动画的时长：焦点行入场慢、其余出场快。 */
internal fun lyricFocusScaleDurationMs(isFocused: Boolean): Int =
    if (isFocused) LYRIC_FOCUS_SCALE_IN_DURATION_MS else LYRIC_FOCUS_SCALE_OUT_DURATION_MS

// ---------------------------------------------------------------------------
// 翻译行
// ---------------------------------------------------------------------------

/**
 * 翻译行不透明度。
 *
 * 译文在整行 alpha 之外再乘一层，用来把它的**绝对亮度拉回基准**
 * （即 [LYRIC_INACTIVE_TEXT_ALPHA]，上游同名常量为 0.4）：
 *
 *   焦点行   整行 alpha 1.0  × 本函数 0.4   → 绝对 0.4
 *   非焦点行 整行 alpha 0.4  × 本函数 1.0   → 绝对 0.4
 *
 * 于是译文在任何焦点状态下亮度一致 —— 译文是参照文本，不该跟着焦点一起闪。
 * 这是与「给译文一个固定 alpha、再被整行 alpha 乘一遍」的关键差别：那种做法
 * 会让非焦点行的译文暗到几乎读不出来。
 */
internal fun lyricTranslationAlpha(lineAlpha: Float): Float = (
    LYRIC_INACTIVE_TEXT_ALPHA / lineAlpha.coerceAtLeast(LYRIC_INACTIVE_TEXT_ALPHA)
    ).coerceIn(0f, 1f)

/** 行内竖直内边距（dp）：有译文时收窄，否则「原文 + 译文」会把行距撑得过开。 */
internal val LYRIC_LINE_PADDING_WITH_SUB = 12.dp
internal val LYRIC_LINE_PADDING_NO_SUB = 16.dp

internal fun lyricLineVerticalPaddingDp(hasTranslation: Boolean): Float =
    if (hasTranslation) 12f else 16f

// ---------------------------------------------------------------------------
// 景深
// ---------------------------------------------------------------------------

/** 景深模糊：每远离焦点一档增加的模糊半径（dp）。 */
private const val LYRIC_BLUR_DP_PER_STEP = 3f

/** 模糊半径的渐变时长（ms）。 */
internal const val LYRIC_BLUR_DURATION_MS = 300

/**
 * 某行的景深模糊半径（dp）。
 *
 * 焦点行 0；其余按距焦点的档数线性增强，**不设上限** —— 上限会把远处各行
 * 抹成同一档模糊、景深塌掉。用户手动浏览时全部归零：正在翻找时把行糊掉，
 * 只会让人找不到自己滚到哪儿了。
 */
internal fun lyricBlurRadiusTarget(
    lyricBlurEnabled: Boolean,
    distanceFromFocus: Int,
    isUserBrowsingLyrics: Boolean,
): Float = if (lyricBlurEnabled && distanceFromFocus > 0 && !isUserBrowsingLyrics) {
    distanceFromFocus * LYRIC_BLUR_DP_PER_STEP
} else {
    0f
}

// ---------------------------------------------------------------------------
// 边缘渐隐
// ---------------------------------------------------------------------------

/** 边缘渐隐高度（dp），上下各一档。 */
internal const val LYRIC_EDGE_FADE_DP = 100f

/**
 * 背屏精简模式的边缘渐隐高度（dp）。
 *
 * 2026-12-03 用户口径「背屏模式下的歌词页上下的渐进式淡化遮罩和渐进模糊
 * 可以范围缩小到仅有 2dp，不需要现在这么大范围」：背屏歌词区只有 212dp 高，
 * 100dp 的渐隐带上下各吃掉近一半、几乎整屏都在淡出；收成 2dp 只留一道发丝过渡。
 */
internal const val LYRIC_EDGE_FADE_COMPACT_DP = 2f

/**
 * 边缘渐隐占容器高度的比例。
 *
 * 用固定高度而非固定百分比：百分比在大屏上会吃掉过多可读区，在矮容器里又几乎
 * 看不见；固定 dp 才能让「淡出带」的物理厚度在各种尺寸下一致。
 * 上限 0.5 兜底，避免极小容器里上下两条渐隐带重叠、整屏被抹掉。
 */
internal fun lyricEdgeFadeFraction(containerHeightPx: Float, fadePx: Float): Float =
    (fadePx / containerHeightPx.coerceAtLeast(1f)).coerceAtMost(0.5f)

// ---------------------------------------------------------------------------
// 手动浏览
// ---------------------------------------------------------------------------

/**
 * 用户手动滚动歌词后，恢复自动跟随的延迟。
 *
 * 上游取 5s：滚开去看后面的歌词时，若很快弹回当前行，等于没得看。
 * 播放中、且用户已停手，才计时恢复。
 */
internal const val LYRICS_MANUAL_FOLLOW_RESUME_DELAY_MS = 5_000L
