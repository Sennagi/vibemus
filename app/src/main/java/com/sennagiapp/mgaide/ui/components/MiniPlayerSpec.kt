package com.sennagiapp.mgaide.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 迷你播放器的尺寸口径（照搬 Melox `MiniPlayer.kt` 里的那组函数）。
 *
 * Melox 有「小播放栏」（`smallPlayerBar`）开关：
 * - 关闭：高 68dp、封面 48dp、圆角 7dp、封面与文字间距 6dp —— 常规尺寸；
 * - 打开：高 54dp、封面 36dp、圆角 6dp、间距 4dp —— 更矮更紧凑，尽量不挡内容。
 *
 * ⚠️ 与 MGAide 原有形态的差异：
 * MGAide 之前是「胶囊」样式（`cornerRadius = 100.dp`、固定 54dp 卡片），
 * 没有"小播放栏"这个概念。这里把 Melox 的两档尺寸搬过来，让两者可以切换。
 */

/** 是否使用"小播放栏"紧凑样式（对应 Melox 的 smallPlayerBar） */
internal val MiniPlayerSmallBarDefault = false

/**
 * 卡片高度。
 *
 * ⚠️ 这里比 Melox 的原始值（68dp / 54dp）更矮：MGAide 的底栏是 64dp 且页面内容更密，
 * 68dp 的迷你条压上去会显得厚重。收到 48dp / 44dp 后整体更薄，
 * 配合圆形封面在 48dp 高度里刚好留出 7dp 上下余量。
 */
internal fun miniPlayerHeight(smallBar: Boolean): Dp =
    if (smallBar) 44.dp else 48.dp

/**
 * 封面边长：高度 - 14dp（上下各留 7dp）。
 *
 * 比 Melox 的「高度 - 20dp」留得更紧，因为卡片本身矮了；
 * 若仍按 -20，封面会小得跟文字不成比例。
 */
internal fun miniPlayerArtworkSize(smallBar: Boolean): Dp =
    if (smallBar) 30.dp else miniPlayerHeight(false) - 14.dp

/** 封面圆角 */
internal fun miniPlayerArtworkCornerRadius(smallBar: Boolean): Dp =
    if (smallBar) 6.dp else 7.dp

/** 封面与歌名之间的水平间距 */
internal fun miniPlayerArtworkMetadataSpacing(smallBar: Boolean): Dp =
    if (smallBar) 4.dp else 6.dp

/** 封面左侧起始内边距（参考实现：普通栏 10dp / 小栏 14dp / 浮动 16dp） */
internal fun miniPlayerArtworkStartPadding(smallBar: Boolean): Dp =
    if (smallBar) 14.dp else 10.dp

/**
 * 外壳圆角。
 *
 * 参考实现：`if (isNormal) 18.dp else 32.dp` —— 普通栏 18dp 更方，
 * 浮动（无底栏）时 32dp 更圆；小播放栏在此基础上不再单独改圆角。
 */
internal fun miniPlayerSurfaceCornerRadius(smallBar: Boolean): Dp =
    // 圆角取最大 = 胶囊形（半径 = 高度/2）。Melox 用 18dp 圆角矩形，
    // 这里按用户要求改成"圆角值最大"。
    miniPlayerHeight(smallBar) / 2
