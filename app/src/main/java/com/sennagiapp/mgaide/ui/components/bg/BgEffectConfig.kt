// Copyright 2026, compose-miuix-ui contributors
// SPDX-License-Identifier: Apache-2.0
//
// Modified for MGAide: builds a Config from album-extracted colors. 取色逻辑
// 与 miuix BgEffect 时代保持一致（同一套 HSV 调优/底色/色团透明度），仅流光
// 渲染方案（shader）为自研；Config 字段按新 painter 需要裁剪。

package com.sennagiapp.mgaide.ui.components.bg

import androidx.compose.ui.graphics.Color

internal object BgEffectConfig {

    internal class Config(
        val colors1: FloatArray,
        val colors2: FloatArray,
        val colors3: FloatArray,
        val colorInterpPeriod: Float,
        val lightOffset: Float,
        val saturateOffset: Float,
    )

    /**
     * MGAide: build a palette-driven Config（规则与 miuix 时代完全一致）。
     * The four album-extracted colors become the four drifting blobs;
     * colors2/colors3 are cyclic permutations of colors1 so the color-stage
     * cycling keeps migrating hues between blobs.
     * 深色模式：低明度高饱和深色团（深而鲜艳，非运行时压暗）；
     * 浅色模式：明度 0.84–0.95 亮调，杜绝“取到黑”，与深色强调色拉开明度差。
     */
    internal fun fromPalette(colors: List<Color>, isDark: Boolean, isTablet: Boolean = false): Config {
        val tuned = FloatArray(16) { 0f }
        val src = if (colors.isEmpty()) DEFAULT_PALETTE else colors.take(4)
        // 浅色色团不透明度略降（0.8→0.72）：配合下方更亮的明度带，
        // 底色渐变能透出来一点，整体更"淡"（2026-10-26 用户口径）
        val blobAlpha = if (isDark) 0.7f else 0.72f
        for (i in 0 until 4) {
            val c = src[i.coerceAtMost(src.lastIndex)]
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(
                android.graphics.Color.argb(
                    (c.alpha * 255f).toInt(),
                    (c.red * 255f).toInt(),
                    (c.green * 255f).toInt(),
                    (c.blue * 255f).toInt()
                ),
                hsv
            )
            if (isDark) {
                // 深色流光（2026-10-30 用户口径：「太阴暗了，要加入一些当前深色取色的淡色糅杂，
                // 原本的深色主色可以略微鲜艳一点点」）：
                // 原先四个色团一律按「低明度高饱和」压暗（S×1.35、V 夹在 0.32~0.65），
                // 叠在同样很深的底色渐变上，整块画面就是一团黑。
                // 现在改成**深浅相间**：第 1/3 个色团维持深色但略抬明度、略提饱和（主色更艳一点），
                // 第 2/4 个色团换成**同色相的淡色**（低饱和 + 高明度）—— 同色相所以是"糅"不是撞色，
                // 暗底上透出几团浅调，画面立刻松快。色轮转（colors2/colors3 循环位移）时
                // 深浅位置还会互相迁移，像色团在缓慢呼吸。
                if (i % 2 == 1) {
                    // 淡色团：同色相、低饱和、高明度（不是白色，仍带封面主色的调子）
                    hsv[1] = (hsv[1] * 0.50f).coerceIn(0.14f, 0.38f)
                    hsv[2] = (0.70f + 0.12f * hsv[2]).coerceIn(0.70f, 0.82f)
                } else {
                    // 主色团：比原来亮一点、艳一点点（原来是 S×1.35 / V 0.32~0.65）
                    hsv[1] = (hsv[1] * 1.25f).coerceIn(0.58f, 1f)
                    hsv[2] = (0.42f + 0.34f * hsv[2]).coerceIn(0.42f, 0.72f)
                }
            } else {
                // 浅色（2026-10-26 用户口径：比深色更"淡"）：明度抬到 0.89–0.965 的近白档，
                // 饱和度只做温和保留（×0.9、上限 0.55），色团不抢封面和文字的戏；
                // 原来是 ×1.15 且明度 0.84–0.95，浅色下会显得偏艳
                hsv[1] = (hsv[1] * 0.9f).coerceAtMost(0.55f)
                hsv[2] = (0.89f + 0.08f * hsv[2]).coerceIn(0.89f, 0.965f)
            }
            val argb = android.graphics.Color.HSVToColor(hsv)
            tuned[i * 4] = ((argb shr 16 and 0xFF) / 255f)
            tuned[i * 4 + 1] = ((argb shr 8 and 0xFF) / 255f)
            tuned[i * 4 + 2] = ((argb and 0xFF) / 255f)
            tuned[i * 4 + 3] = blobAlpha
        }
        return Config(
            colors1 = tuned,
            colors2 = cyclicShift(tuned, 1),
            colors3 = cyclicShift(tuned, 2),
            colorInterpPeriod = if (isTablet) 7.0f else if (isDark) 8.0f else 5.0f,
            // 深色档给一点点提亮（0 → 0.05）：shader 里这档是 `color += noise * uLightOffset`，
            // 原来的 0 让噪声区完全没有起伏，暗部就是一整片，观感发闷（2026-10-30 用户口径「太阴暗」）
            lightOffset = if (isDark) 0.05f else 0.1f,
            saturateOffset = if (isTablet) {
                if (isDark) 0.0f else 0.2f
            } else {
                // 深色档 0.17 → 0.10：这档是 `hsv.y = mix(hsv.y, 0, noise * offset)`，
                // 也就是按噪声去色；调低一点 = 颜色保住得更多 = 主色看起来更新鲜
                if (isDark) 0.10f else 0.2f
            },
        )
    }

    /** Shift the four colors (16 floats) forward by `by` blobs, keeping RGBA grouping. */
    private fun cyclicShift(src: FloatArray, by: Int): FloatArray = FloatArray(16) { i ->
        val c = (i / 4 + by).mod(4)
        src[c * 4 + (i % 4)]
    }

    private val DEFAULT_PALETTE = listOf(
        Color(0xFFC98BA6), Color(0xFF9E8AC9), Color(0xFF8FB8D9), Color(0xFFD9A08C)
    )
}
