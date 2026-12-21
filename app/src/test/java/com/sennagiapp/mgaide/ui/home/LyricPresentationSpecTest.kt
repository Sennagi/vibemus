package com.sennagiapp.mgaide.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 歌词呈现规格的不变式测试。
 *
 * 这些函数的数值移植自 Melox 的 LyricsView.kt（Apache-2.0），单测的作用是：
 * 一旦有人「顺手」把某个参数调了，或者把归一化逻辑改回固定 alpha，这里会立刻红。
 */
class LyricPresentationSpecTest {

    // --- 译文亮度归一化 ---------------------------------------------------

    /**
     * 核心不变式：译文在任何焦点状态下的**绝对亮度**必须相同。
     * 绝对亮度 = 整行 alpha × 译文分身 alpha。
     */
    @Test
    fun translation_alpha_keeps_absolute_brightness_constant() {
        val focusedAbs = lyricLineAlphaTarget(true) * lyricTranslationAlpha(lyricLineAlphaTarget(true))
        val unfocusedAbs =
            lyricLineAlphaTarget(false) * lyricTranslationAlpha(lyricLineAlphaTarget(false))

        assertEquals(0.4f, focusedAbs, 1e-4f)
        assertEquals(0.4f, unfocusedAbs, 1e-4f)
        assertEquals(focusedAbs, unfocusedAbs, 1e-4f)
    }

    @Test
    fun translation_alpha_normalizes_focused_line_down() {
        // 焦点行整行 alpha=1.0，译文分身必须压到基准 0.4
        assertEquals(0.4f, lyricTranslationAlpha(1f), 1e-4f)
    }

    @Test
    fun translation_alpha_does_not_amplify_unfocused_line() {
        // 非焦点行整行 alpha 本就等于基准，分身必须钳在 1.0（不能放大）
        assertEquals(1f, lyricTranslationAlpha(LYRIC_INACTIVE_TEXT_ALPHA), 1e-4f)
    }

    @Test
    fun translation_alpha_clamps_when_line_alpha_below_baseline() {
        // 行 alpha 低于基准时也不能放大 —— 否则暗行会浮到前景
        assertEquals(1f, lyricTranslationAlpha(0.1f), 1e-4f)
        assertEquals(1f, lyricTranslationAlpha(0f), 1e-4f)
    }

    // --- 文字亮度与缩放 ---------------------------------------------------

    @Test
    fun line_alpha_target_is_full_for_focus_only() {
        assertEquals(1f, lyricLineAlphaTarget(true), 1e-4f)
        assertEquals(0.4f, lyricLineAlphaTarget(false), 1e-4f)
    }

    @Test
    fun scale_target_never_scales_while_paused() {
        // 暂停时静止画面里行还在微动会很怪
        assertEquals(1f, lyricLineScaleTarget(isFocused = false, isPlaying = false), 1e-4f)
        assertEquals(1f, lyricLineScaleTarget(isFocused = true, isPlaying = false), 1e-4f)
    }

    @Test
    fun scale_target_shrinks_unfocused_only_while_playing() {
        assertEquals(1f, lyricLineScaleTarget(isFocused = true, isPlaying = true), 1e-4f)
        assertEquals(0.98f, lyricLineScaleTarget(isFocused = false, isPlaying = true), 1e-4f)
    }

    @Test
    fun focus_scale_in_is_slower_than_out() {
        assertEquals(600, lyricFocusScaleDurationMs(true))
        assertEquals(300, lyricFocusScaleDurationMs(false))
        assertTrue(lyricFocusScaleDurationMs(true) > lyricFocusScaleDurationMs(false))
    }

    // --- 景深模糊 ---------------------------------------------------------

    @Test
    fun blur_is_zero_on_focus_line() {
        assertEquals(0f, lyricBlurRadiusTarget(true, 0, false), 1e-4f)
    }

    @Test
    fun blur_is_linear_in_distance_and_uncapped() {
        assertEquals(3f, lyricBlurRadiusTarget(true, 1, false), 1e-4f)
        assertEquals(9f, lyricBlurRadiusTarget(true, 3, false), 1e-4f)
        // 不设上限：远处各行必须继续拉开差距，否则景深会塌成同一档
        assertEquals(30f, lyricBlurRadiusTarget(true, 10, false), 1e-4f)
        assertTrue(
            lyricBlurRadiusTarget(true, 10, false) > lyricBlurRadiusTarget(true, 4, false)
        )
    }

    @Test
    fun blur_is_cleared_while_browsing_or_disabled() {
        assertEquals(0f, lyricBlurRadiusTarget(true, 5, true), 1e-4f)
        assertEquals(0f, lyricBlurRadiusTarget(false, 5, false), 1e-4f)
    }

    // --- 译文行内边距 -----------------------------------------------------

    @Test
    fun vertical_padding_narrows_when_translation_present() {
        assertEquals(12f, lyricLineVerticalPaddingDp(true), 1e-4f)
        assertEquals(16f, lyricLineVerticalPaddingDp(false), 1e-4f)
        assertTrue(lyricLineVerticalPaddingDp(true) < lyricLineVerticalPaddingDp(false))
    }

    /** 测高用的 dp 常量必须与 [lyricLineVerticalPaddingDp] 同值 —— 不同源会逐行累积错位。 */
    @Test
    fun padding_dp_constants_match_spec_function() {
        assertEquals(lyricLineVerticalPaddingDp(true), LYRIC_LINE_PADDING_WITH_SUB.value, 1e-4f)
        assertEquals(lyricLineVerticalPaddingDp(false), LYRIC_LINE_PADDING_NO_SUB.value, 1e-4f)
    }

    // --- 边缘渐隐 ---------------------------------------------------------

    @Test
    fun edge_fade_is_fixed_thickness_not_percentage() {
        val container = 1000f
        val fadePx = 100f
        // 同一物理厚度，在不同高度容器上占的比例不同 —— 这正是「固定厚度」的含义
        assertEquals(0.1f, lyricEdgeFadeFraction(container, fadePx), 1e-4f)
        assertEquals(0.2f, lyricEdgeFadeFraction(500f, fadePx), 1e-4f)
    }

    @Test
    fun edge_fade_caps_at_half_container() {
        // 兜底：极小容器里上下两条渐隐带不得重叠、把整屏抹掉
        assertEquals(0.5f, lyricEdgeFadeFraction(100f, 100f), 1e-4f)
        assertEquals(0.5f, lyricEdgeFadeFraction(1f, 100f), 1e-4f)
    }

    @Test
    fun edge_fade_survives_zero_height_without_dividing_by_zero() {
        assertEquals(0.5f, lyricEdgeFadeFraction(0f, 100f), 1e-4f)
        assertEquals(0f, lyricEdgeFadeFraction(1000f, 0f), 1e-4f)
    }

    // --- 手动浏览恢复 -----------------------------------------------------

    @Test
    fun manual_follow_resume_delay_is_five_seconds() {
        // 滚开去看后面的歌词时，太早弹回当前行等于没得看
        assertEquals(5_000L, LYRICS_MANUAL_FOLLOW_RESUME_DELAY_MS)
    }
}
