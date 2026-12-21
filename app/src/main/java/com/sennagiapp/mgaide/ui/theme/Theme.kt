package com.sennagiapp.mgaide.ui.theme

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.sennagiapp.mgaide.ui.components.DimPressIndication
import com.sennagiapp.mgaide.ui.components.miuixColorsFromMaterial
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme
import com.sennagiapp.mgaide.data.local.PrefsFiles

val LocalAdvancedMaterialEnabled = staticCompositionLocalOf { true }

/**
 * 「系统 uiMode 变过了」的失效信号（自增计数器）。
 *
 * Activity 声明了 `configChanges="…|uiMode"` 自己处理，系统切夜间模式时 Compose 的
 * `LocalConfiguration` 不会更新，[rememberSystemDarkTheme] 读它永远拿到旧值。
 * MainActivity 的 `onConfigurationChanged` 会 bump 这个值，凡是读了它的组合都会重算。
 *
 * 用 `CompositionLocal` 而不是别的方式：它天然跨进程内所有 Activity 共享一份，
 * 且只让**真正读了深色**的节点失效 —— 不会因为一次夜间切换整棵树重组。
 */
val LocalSystemUiModeTick = androidx.compose.runtime.compositionLocalOf { 0 }

/**
 * 「系统栏现在归播放界面管」的开关（2026-12-09，2026-12-12 两次修正）。
 *
 * 播放界面有自己的**局部深浅档**（编辑面板「深浅模式」），可能与全局深浅相反。
 * 它展开时 HomeScreen / 子页面仍原地组合着，各自那条
 * `SideEffect { isAppearanceLightStatusBars = !全局深浅 }` 会跟播放页抢着写状态栏 ——
 * 谁最后重组谁赢。用户看到的症状就是「切换下一首时状态栏图标突然变回另一种颜色」，
 * 因为切歌让 HomeScreen 一并重组了。
 *
 * 约定：凡是会写 `isAppearanceLightStatusBars` / `statusBarColor` 的**页面级**节点，
 * 都必须先读这个值、为 true 时整段跳过写入。
 *
 * ⚠️ 2026-12-12 修正一：原来它是 `compositionLocalOf { false }` + 播放页内部
 * `CompositionLocalProvider(... provides true)`。**这条路走不通** ——
 * `FullScreenPlayerOverlay` 与 `NavDisplay`（HomeScreen 在里面）是**兄弟节点**
 * （见 NavGraph 的调用点），CompositionLocal 只向下传，播放页 provide 的值
 * 永远到不了 HomeScreen，HomeScreen 读到的恒为默认 false，门根本没关上。
 *
 * ⚠️ 2026-12-12 修正二：改成可写 CompositionLocal 后仍然不够 ——
 * `MainActivity.onConfigurationChanged` 里那条 `applyThemeAwareSystemBars()`
 * 是**纯 Activity 层**调用，不在任何组合作用域内，拿不到 CompositionLocal。
 * 所以最终形态是**顶层单例状态**：任何层（Compose 页面 / Activity 回调）都能读写，
 * 读 `.value` 自动订阅快照变化。
 */
object PlayerSystemBars {
    /** 播放界面是否正在独占系统栏。 */
    val owns = androidx.compose.runtime.mutableStateOf(false)
}

/** 兼容旧读点：页面里照旧 `LocalPlayerOwnsSystemBars.current.value` 写法不变。 */
val LocalPlayerOwnsSystemBars =
    androidx.compose.runtime.staticCompositionLocalOf { PlayerSystemBars.owns }

private val DarkColorScheme = darkColorScheme(
    primary = AccentOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF6E3A00),
    onPrimaryContainer = Color(0xFFFFE8CC),
    secondary = Color(0xFF505050),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF434343),
    onSecondaryContainer = Color(0xFF7C7C7C),
    tertiary = SubtitleColorDark,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF3A3A3C),
    onTertiaryContainer = SubtitleColorDark,
    error = Color(0xFFF12522),
    onError = Color.White,
    errorContainer = Color(0xFF2E0603),
    onErrorContainer = Color(0xFFFFDAD6),
    background = AppBackgroundDark,
    onBackground = TextPrimaryDark,
    surface = AppBackgroundDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = SubtitleColorDark,
    outline = Color(0xFF404040),
    outlineVariant = Color(0xFF393939),
    surfaceContainerLowest = Color(0xFF101012),
    surfaceContainerLow = Color(0xFF1A1A1C),
    surfaceContainer = CardBackgroundDark,
    surfaceContainerHigh = Color(0xFF2A2A2C),
    surfaceContainerHighest = Color(0xFF303032),
    inverseSurface = Color.White,
    inverseOnSurface = Color.Black,
    inversePrimary = Color(0xFFFFD9A8),
    scrim = Color.Black.copy(alpha = 0.6f)
)

private val LightColorScheme = lightColorScheme(
    primary = AccentOrange,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE8CC),
    onPrimaryContainer = Color(0xFF6E3A00),
    secondary = Color(0xFFE6E6E6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0F0F0),
    onSecondaryContainer = Color(0xFFA9A9A9),
    tertiary = SubtitleColorLight,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF0EEEB),
    onTertiaryContainer = Color(0xFF575654),
    error = Color(0xFFE94634),
    onError = Color.White,
    errorContainer = Color(0xFFFDF6F4),
    onErrorContainer = Color(0xFF410002),
    background = AppBackgroundLight,
    onBackground = TextPrimaryLight,
    surface = AppBackgroundLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = Color(0xFFEFEBE5),
    onSurfaceVariant = SubtitleColorLight,
    outline = Color(0xFFD9D5CF),
    outlineVariant = Color(0xFFE5E1DB),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAF7F3),
    surfaceContainer = CardBackgroundLight,
    surfaceContainerHigh = Color(0xFFEDE9E3),
    surfaceContainerHighest = Color(0xFFE5E1DB),
    inverseSurface = Color(0xFF302F2C),
    inverseOnSurface = Color.White,
    inversePrimary = Color(0xFFFFD9A8),
    scrim = Color.Black.copy(alpha = 0.3f)
)

private val BlackWhiteDarkColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF2D2D2D),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF505050),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF434343),
    onSecondaryContainer = Color(0xFF7C7C7C),
    tertiary = Color(0xFFB0B0B6),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF3A3A3C),
    onTertiaryContainer = Color(0xFFB0B0B6),
    error = Color(0xFFF12522),
    onError = Color.White,
    errorContainer = Color(0xFF2E0603),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = SubtitleColorDark,
    outline = Color(0xFF404040),
    outlineVariant = Color(0xFF393939),
    surfaceContainerLowest = Color(0xFF101012),
    surfaceContainerLow = Color(0xFF1A1A1C),
    surfaceContainer = CardBackgroundDark,
    surfaceContainerHigh = Color(0xFF2A2A2C),
    surfaceContainerHighest = Color(0xFF303032),
    inverseSurface = Color.White,
    inverseOnSurface = Color.Black,
    inversePrimary = Color.Black,
    scrim = Color.Black.copy(alpha = 0.6f)
)

private val BlackWhiteLightColorScheme = lightColorScheme(
    primary = Color.Black,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8E8E8),
    onPrimaryContainer = Color.Black,
    secondary = Color(0xFFE6E6E6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0F0F0),
    onSecondaryContainer = Color(0xFFA9A9A9),
    tertiary = Color(0xFF616161),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEEEEEE),
    onTertiaryContainer = Color(0xFF444444),
    error = Color(0xFFE94634),
    onError = Color.White,
    errorContainer = Color(0xFFFDF6F4),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF6F6F6),
    onBackground = Color.Black,
    surface = Color(0xFFF6F6F6),
    onSurface = Color.Black,
    surfaceVariant = Color(0xFFE8E8E8),
    onSurfaceVariant = Color(0xFF616161),
    outline = Color(0xFFD9D9D9),
    outlineVariant = Color(0xFFE0E0E0),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFE8E8E8),
    surfaceContainerHighest = Color(0xFFE0E0E0),
    inverseSurface = Color.Black,
    inverseOnSurface = Color.White,
    inversePrimary = Color.White,
    scrim = Color.Black.copy(alpha = 0.3f)
)

// 雷霆色V1主题配色方案 - 红底紫字
private val ThunderDarkColorScheme = darkColorScheme(
    primary = ThunderRed,
    onPrimary = ThunderPurple,
    primaryContainer = Color(0xFFE60000),
    onPrimaryContainer = ThunderPurple,
    secondary = ThunderPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC900CE),
    onSecondaryContainer = Color.White,
    tertiary = ThunderPurple,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB300B8),
    onTertiaryContainer = Color.White,
    error = Color(0xFFF12522),
    onError = Color.White,
    errorContainer = Color(0xFF2E0603),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFFB30000),
    onBackground = ThunderPurple,
    surface = Color(0xFFCC0000),
    onSurface = ThunderPurple,
    surfaceVariant = Color(0xFFAA0000),
    onSurfaceVariant = ThunderPurple.copy(alpha = 0.8f),
    outline = Color(0xFF8C0050),
    outlineVariant = Color(0xFF99005C),
    surfaceContainerLowest = Color(0xFF990000),
    surfaceContainerLow = Color(0xFFA60000),
    surfaceContainer = Color(0xFFDD0000),
    surfaceContainerHigh = Color(0xFFE60000),
    surfaceContainerHighest = Color(0xFFEF0000),
    inverseSurface = Color.White,
    inverseOnSurface = ThunderPurple,
    inversePrimary = ThunderPurple,
    scrim = Color.Black.copy(alpha = 0.6f)
)

private val ThunderLightColorScheme = lightColorScheme(
    primary = ThunderRed,
    onPrimary = ThunderPurple,
    primaryContainer = Color(0xFFFF3333),
    onPrimaryContainer = ThunderPurple,
    secondary = ThunderPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD94ADF),
    onSecondaryContainer = Color.White,
    tertiary = ThunderPurple,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFC933CE),
    onTertiaryContainer = Color.White,
    error = Color(0xFFE94634),
    onError = Color.White,
    errorContainer = Color(0xFFFDF6F4),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFF0000),
    onBackground = ThunderPurple,
    surface = Color(0xFFFF2222),
    onSurface = ThunderPurple,
    surfaceVariant = Color(0xFFFF3333),
    onSurfaceVariant = ThunderPurple.copy(alpha = 0.8f),
    outline = Color(0xFFCC0050),
    outlineVariant = Color(0xFFDD0060),
    surfaceContainerLowest = Color(0xFFEE0000),
    surfaceContainerLow = Color(0xFFF51111),
    surfaceContainer = Color(0xFFFF4444),
    surfaceContainerHigh = Color(0xFFFF5555),
    surfaceContainerHighest = Color(0xFFFF6666),
    inverseSurface = Color.White,
    inverseOnSurface = ThunderPurple,
    inversePrimary = ThunderPurple,
    scrim = Color.Black.copy(alpha = 0.3f)
)

// 雷霆色V2主题配色方案 - 蓝底红字
private val ThunderV2DarkColorScheme = darkColorScheme(
    primary = ThunderV2Blue,
    onPrimary = ThunderV2Red,
    primaryContainer = Color(0xFF3D00FF),
    onPrimaryContainer = ThunderV2Red,
    secondary = ThunderV2Red,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC40000),
    onSecondaryContainer = Color.White,
    tertiary = ThunderV2Red,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFB00000),
    onTertiaryContainer = Color.White,
    error = Color(0xFFF12522),
    onError = Color.White,
    errorContainer = Color(0xFF2E0603),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF110080),
    onBackground = ThunderV2Red,
    surface = Color(0xFF1A00AA),
    onSurface = ThunderV2Red,
    surfaceVariant = Color(0xFF2000BB),
    onSurfaceVariant = ThunderV2Red.copy(alpha = 0.8f),
    outline = Color(0xFF2E00D6),
    outlineVariant = Color(0xFF3800E8),
    surfaceContainerLowest = Color(0xFF140090),
    surfaceContainerLow = Color(0xFF16009C),
    surfaceContainer = Color(0xFF2E00C4),
    surfaceContainerHigh = Color(0xFF3800D6),
    surfaceContainerHighest = Color(0xFF4200E8),
    inverseSurface = Color.White,
    inverseOnSurface = ThunderV2Red,
    inversePrimary = ThunderV2Red,
    scrim = Color.Black.copy(alpha = 0.6f)
)

private val ThunderV2LightColorScheme = lightColorScheme(
    primary = ThunderV2Blue,
    onPrimary = ThunderV2Red,
    primaryContainer = Color(0xFF4A1AFF),
    onPrimaryContainer = ThunderV2Red,
    secondary = ThunderV2Red,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD94444),
    onSecondaryContainer = Color.White,
    tertiary = ThunderV2Red,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCC3333),
    onTertiaryContainer = Color.White,
    error = Color(0xFFE94634),
    onError = Color.White,
    errorContainer = Color(0xFFFDF6F4),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFF2800DD),
    onBackground = ThunderV2Red,
    surface = Color(0xFF3300EE),
    onSurface = ThunderV2Red,
    surfaceVariant = Color(0xFF3D00FF),
    onSurfaceVariant = ThunderV2Red.copy(alpha = 0.8f),
    outline = Color(0xFF4700C8),
    outlineVariant = Color(0xFF5500E0),
    surfaceContainerLowest = Color(0xFF2B00E6),
    surfaceContainerLow = Color(0xFF2E00EC),
    surfaceContainer = Color(0xFF4A1AFF),
    surfaceContainerHigh = Color(0xFF5A30FF),
    surfaceContainerHighest = Color(0xFF6A45FF),
    inverseSurface = Color.White,
    inverseOnSurface = ThunderV2Red,
    inversePrimary = ThunderV2Red,
    scrim = Color.Black.copy(alpha = 0.3f)
)

// 雷霆色V3主题配色方案 - 青底黄绿字
private val ThunderV3DarkColorScheme = darkColorScheme(
    primary = ThunderV3Cyan,
    onPrimary = ThunderV3Lime,
    primaryContainer = Color(0xFF95FFEC),
    onPrimaryContainer = Color(0xFF9ACB00),
    secondary = ThunderV3Lime,
    onSecondary = Color(0xFF3A4A00),
    secondaryContainer = Color(0xFFB0E400),
    onSecondaryContainer = Color(0xFF2B3500),
    tertiary = ThunderV3Lime,
    onTertiary = Color(0xFF3A4A00),
    tertiaryContainer = Color(0xFFA8DC00),
    onTertiaryContainer = Color(0xFF2B3500),
    error = Color(0xFFF12522),
    onError = Color.White,
    errorContainer = Color(0xFF2E0603),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF3FC9B8),
    onBackground = ThunderV3Lime,
    surface = Color(0xFF55DDCC),
    onSurface = ThunderV3Lime,
    surfaceVariant = Color(0xFF66EEDD),
    onSurfaceVariant = ThunderV3Lime.copy(alpha = 0.8f),
    outline = Color(0xFF3FB8A8),
    outlineVariant = Color(0xFF4AC8B8),
    surfaceContainerLowest = Color(0xFF3FC9B8),
    surfaceContainerLow = Color(0xFF47D2C0),
    surfaceContainer = Color(0xFF6BE8D8),
    surfaceContainerHigh = Color(0xFF80F0E2),
    surfaceContainerHighest = Color(0xFF95F6EA),
    inverseSurface = Color.White,
    inverseOnSurface = ThunderV3Lime,
    inversePrimary = ThunderV3Lime,
    scrim = Color.Black.copy(alpha = 0.6f)
)

private val ThunderV3LightColorScheme = lightColorScheme(
    primary = ThunderV3Cyan,
    onPrimary = ThunderV3Lime,
    primaryContainer = Color(0xFFA0FFF4),
    onPrimaryContainer = Color(0xFF9ACB00),
    secondary = ThunderV3Lime,
    onSecondary = Color(0xFF3A4A00),
    secondaryContainer = Color(0xFFC8F020),
    onSecondaryContainer = Color(0xFF2B3500),
    tertiary = ThunderV3Lime,
    onTertiary = Color(0xFF3A4A00),
    tertiaryContainer = Color(0xFFBCE800),
    onTertiaryContainer = Color(0xFF2B3500),
    error = Color(0xFFE94634),
    onError = Color.White,
    errorContainer = Color(0xFFFDF6F4),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFF6BF0DF),
    onBackground = ThunderV3Lime,
    surface = Color(0xFF88FFEE),
    onSurface = ThunderV3Lime,
    surfaceVariant = Color(0xFF99FFEF),
    onSurfaceVariant = ThunderV3Lime.copy(alpha = 0.8f),
    outline = Color(0xFF55C9BA),
    outlineVariant = Color(0xFF66DCCB),
    surfaceContainerLowest = Color(0xFF6FF2E2),
    surfaceContainerLow = Color(0xFF7AF8E8),
    surfaceContainer = Color(0xFFA0FFF4),
    surfaceContainerHigh = Color(0xFFB5FFF8),
    surfaceContainerHighest = Color(0xFFC8FFFB),
    inverseSurface = Color.White,
    inverseOnSurface = ThunderV3Lime,
    inversePrimary = ThunderV3Lime,
    scrim = Color.Black.copy(alpha = 0.3f)
)

// 爱上雷神主题配色方案 - 紫底黄字
private val LoveThorDarkColorScheme = darkColorScheme(
    primary = LoveThorPurple,
    onPrimary = LoveThorYellow,
    primaryContainer = Color(0xFF9C5BF0),
    onPrimaryContainer = LoveThorYellow,
    secondary = LoveThorYellow,
    onSecondary = Color(0xFF4A3400),
    secondaryContainer = Color(0xFFE6BC00),
    onSecondaryContainer = Color(0xFF3B2B00),
    tertiary = LoveThorYellow,
    onTertiary = Color(0xFF4A3400),
    tertiaryContainer = Color(0xFFD8B200),
    onTertiaryContainer = Color(0xFF3B2B00),
    error = Color(0xFFF12522),
    onError = Color.White,
    errorContainer = Color(0xFF2E0603),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF2E005A),
    onBackground = LoveThorYellow,
    surface = Color(0xFF38006B),
    onSurface = LoveThorYellow,
    surfaceVariant = Color(0xFF4A148C),
    onSurfaceVariant = LoveThorYellow.copy(alpha = 0.8f),
    outline = Color(0xFF4A148C),
    outlineVariant = Color(0xFF5A1FA6),
    surfaceContainerLowest = Color(0xFF26004E),
    surfaceContainerLow = Color(0xFF2E005A),
    surfaceContainer = Color(0xFF4A148C),
    surfaceContainerHigh = Color(0xFF5A1FA6),
    surfaceContainerHighest = Color(0xFF6A2AB8),
    inverseSurface = Color(0xFFFFF3C4),
    inverseOnSurface = Color(0xFF4A148C),
    inversePrimary = LoveThorYellow,
    scrim = Color.Black.copy(alpha = 0.6f)
)

private val LoveThorLightColorScheme = lightColorScheme(
    primary = LoveThorPurple,
    onPrimary = LoveThorYellow,
    primaryContainer = Color(0xFF9C5BF0),
    onPrimaryContainer = LoveThorYellow,
    secondary = LoveThorYellow,
    onSecondary = Color(0xFF4A3400),
    secondaryContainer = Color(0xFFE6BC00),
    onSecondaryContainer = Color(0xFF3B2B00),
    tertiary = LoveThorYellow,
    onTertiary = Color(0xFF4A3400),
    tertiaryContainer = Color(0xFFD8B200),
    onTertiaryContainer = Color(0xFF3B2B00),
    error = Color(0xFFE94634),
    onError = Color.White,
    errorContainer = Color(0xFFFDF6F4),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFF2E005A),
    onBackground = LoveThorYellow,
    surface = Color(0xFF38006B),
    onSurface = LoveThorYellow,
    surfaceVariant = Color(0xFF4A148C),
    onSurfaceVariant = LoveThorYellow.copy(alpha = 0.8f),
    outline = Color(0xFF4A148C),
    outlineVariant = Color(0xFF5A1FA6),
    surfaceContainerLowest = Color(0xFF26004E),
    surfaceContainerLow = Color(0xFF2E005A),
    surfaceContainer = Color(0xFF4A148C),
    surfaceContainerHigh = Color(0xFF5A1FA6),
    surfaceContainerHighest = Color(0xFF6A2AB8),
    inverseSurface = Color(0xFFFFF3C4),
    inverseOnSurface = Color(0xFF4A148C),
    inversePrimary = LoveThorYellow,
    scrim = Color.Black.copy(alpha = 0.3f)
)

// MIUIX 主题配色方案 - Material3 colorScheme 用于 Material3 组件默认配色
// 注意: surface 设为与 surfaceContainer 相同值，让 Material3 Card 默认显示白色/深灰
// 页面背景用 MiuixTheme.colorScheme.surface (MIUIX 原生: 浅灰0xFFF7F7F7/黑色Black)
private val MiuixDarkColorScheme = darkColorScheme(
    primary = Color(0xFF277AF7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF338FE4),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFF505050),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF434343),
    onSecondaryContainer = Color(0xFF7C7C7C),
    tertiary = Color(0xFF4788FF),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF2B3B54),
    onTertiaryContainer = Color(0xFF4788FF),
    error = Color(0xFFF12522),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF2E0603),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF242424),
    onBackground = Color(0xE6FFFFFF),
    surface = Color(0xFF242424),
    onSurface = Color(0xFFF2F2F2),
    surfaceVariant = Color(0xFF242424),
    onSurfaceVariant = Color(0xFF808080),
    outline = Color(0xFF404040),
    outlineVariant = Color(0xFF393939),
    surfaceContainer = Color(0xFF242424),
    surfaceContainerLow = Color(0xFF242424),
    surfaceContainerHigh = Color(0xFF242424),
    surfaceContainerHighest = Color(0xFF2D2D2D),
    inverseSurface = Color.White,
    inverseOnSurface = Color.Black,
    inversePrimary = Color(0xFF99C7F1),
    scrim = Color.Black.copy(alpha = 0.6f)
)

private val MiuixLightColorScheme = lightColorScheme(
    primary = Color(0xFF3482FF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF5D9BFF),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFE6E6E6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0F0F0),
    onSecondaryContainer = Color(0xFFA9A9A9),
    tertiary = Color(0xFF3482FF),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFEAF2FF),
    onTertiaryContainer = Color(0xFF3482FF),
    error = Color(0xFFE94634),
    onError = Color.White,
    errorContainer = Color(0xFFFDF6F4),
    onErrorContainer = Color(0xFF410002),
    background = Color.White,
    onBackground = Color.Black,
    surface = Color.White,
    onSurface = Color.Black,
    surfaceVariant = Color.White,
    onSurfaceVariant = Color(0xFF999999),
    outline = Color(0xFFD9D9D9),
    outlineVariant = Color(0xFFE0E0E0),
    surfaceContainer = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainerHigh = Color(0xFFE8E8E8),
    surfaceContainerHighest = Color(0xFFE8E8E8),
    inverseSurface = Color.Black,
    inverseOnSurface = Color.White,
    inversePrimary = Color(0xFFAECDFF),
    scrim = Color.Black.copy(alpha = 0.3f)
)

// 壁纸主题在 Android 12 以下（没有系统动态取色）时的兜底色阶（2026-11-02）。
// 不能直接搬 MiuixLight/DarkColorScheme：它们的 surface 与 surfaceContainer 同值
// （浅色都是纯白、深色都是 #242424），页面底、列表卡片、分段轨道会糊成一片。
// 有动态取色的机型不用这套，直接走系统莫奈调色板（见 MGAideTheme 的 Wallpaper 分支）。
private val WallpaperLightColorScheme = MiuixLightColorScheme.copy(
    background = Color(0xFFF7F7F7),
    surface = Color(0xFFF7F7F7),
    surfaceVariant = Color(0xFFF0F0F0),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFE8E8E8),
    surfaceContainerHighest = Color(0xFFE8E8E8),
)

private val WallpaperDarkColorScheme = MiuixDarkColorScheme.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceVariant = Color(0xFF2E2E30),
    surfaceContainerLowest = Color(0xFF1A1A1C),
    surfaceContainerLow = Color(0xFF1F1F21),
    surfaceContainer = Color(0xFF242424),
    surfaceContainerHigh = Color(0xFF2D2D2D),
    surfaceContainerHighest = Color(0xFF333335),
)

private const val KeyDynamicColorEnabled = "dynamic_color_enabled"
private const val KeyThemeStyle = "theme_style"
private const val KeyThemeMode = "theme_mode"
private const val KeyForceNightMode = "force_night_mode"
private const val KeyRgbFlowEnabled = "rgb_flow_enabled"

enum class AppThemeStyle(val persistedValue: String) {
    MaoGuai("mao_guai"),
    BlackWhite("black_white"),
    Wallpaper("wallpaper"),
    Thunder("thunder"),
    ThunderV2("thunder_v2"),
    ThunderV3("thunder_v3"),
    LoveThor("love_thor"),
    Rgb("rgb"),
    RgbGradient("rgb_gradient"),
    Miuix("miuix");

    companion object {
        fun fromPersisted(value: String?): AppThemeStyle {
            return entries.firstOrNull { it.persistedValue == value } ?: Miuix
        }
    }
}

enum class AppThemeMode(val persistedValue: String) {
    FollowSystem("follow_system"),
    Light("light"),
    Dark("dark");

    companion object {
        fun fromPersisted(value: String?): AppThemeMode {
            return entries.firstOrNull { it.persistedValue == value } ?: FollowSystem
        }
    }
}

/**
 * **系统**当前是不是深色 —— 应用内主题设置一概不看。
 *
 * 2026-12-09 用户「现在系统切换到夜间模式时，应用没法跟随立刻切换了，需要重启才更替」：
 *
 * 根因是 Activity 声明了 `configChanges="…|uiMode"`（为了自己处理旋转与深色，不重建）。
 * 自己处理 `uiMode` 之后，Compose 的 `isSystemInDarkTheme()` 在这批设备上**不刷新** ——
 * 它读的是组合期的 `LocalConfiguration`，而 `uiMode` 被我们接管后系统不再向 Compose
 * 重发这份快照（旋转靠 containerSize 翻转兜底，深色没有这样的几何信号）。
 * 于是 `rememberThemeModeState() == FollowSystem` 时永远拿到启动那一刻的值，重启才变。
 *
 * 解法：不走 Compose 的配置快照，直接读 `Resources` 的 uiMode（系统切夜间时会更新它），
 * 再用 `onConfigurationChanged` 主动 bump 一次的 [LocalSystemUiModeTick] 当失效信号。
 *
 * ⚠️ 与 [isSystemInDarkTheme] 的差别只在「会不会跟着系统实时变」，取值口径一致
 * （都是 UI_MODE_NIGHT_YES 判真）。凡是需要**跟随系统**的地方都该用它。
 */
@Composable
fun rememberSystemDarkTheme(): Boolean {
    // 读一下 tick：系统 uiMode 变化时它自增，本组合随之失效重算。
    LocalSystemUiModeTick.current
    val context = LocalContext.current
    return (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
}

/**
 * 应用实际生效的深色模式（AppThemeMode.FollowSystem 时跟随系统）。
 * 主题色板之外的自绘组件（底栏、流光等）应使用它而非 isSystemInDarkTheme()，
 * 否则设置里切主题不会生效。
 */
@Composable
fun rememberEffectiveDarkTheme(): Boolean = when (rememberThemeModeState().value) {
    AppThemeMode.FollowSystem -> rememberSystemDarkTheme()
    AppThemeMode.Light -> false
    AppThemeMode.Dark -> true
}

/**
 * 按**指定明暗档**给一段内容套上 miuix 配色（不改变主题风格）。
 *
 * 2026-12-08 用户「播放页的评论区块的文字颜色没做深浅处理，这个要跟随播放页的编辑页的
 * 深浅模式进行变化。包括评论区块呼出的那个评论弹窗的背景色也是。文字我看到变了，
 * 但是弹窗背景没变色」：
 *
 * 评论区的正文一直用 `accentColor`（那个已经按播放页局部档取色），所以"文字变了"；
 * 但昵称/时间/楼层卡/空态这些读的是 `MiuixTheme.colorScheme`，而播放页**没有**
 * 局部覆写 MiuixTheme —— 它拿到的是 app 全局深浅，于是播放页选「深色」而全局「浅色」时
 * 这些文字仍是深色档的色值（反之亦然）。弹窗同理：`MgaideBlurBottomSheet` 的
 * `darkTheme` 形参缺省 null，内部退回 [rememberEffectiveDarkTheme]。
 *
 * 传 null 表示跟随全局，与改造前的行为完全一致（其余调用点不受影响）。
 */
@Composable
fun MgScopedMiuixTheme(
    dark: Boolean?,
    content: @Composable () -> Unit,
) {
    if (dark == null || dark == rememberEffectiveDarkTheme()) {
        // 与全局一致：直接用 ambient 的 Colors，避免多算一套色板（也不产生额外节点）
        content()
        return
    }
    MiuixTheme(
        colors = miuixColorsFromMaterial(
            cs = aideColorSchemeForDark(dark),
            darkTheme = dark,
        ),
    ) {
        content()
    }
}

@Composable
fun MGAideTheme(
    // 默认值必须是「跟随系统」且**实时**：isSystemInDarkTheme() 在自理 uiMode 的
    // Activity 上不刷新（见 rememberSystemDarkTheme 的 KDoc），夜间模式要重启才生效。
    darkTheme: Boolean = rememberSystemDarkTheme(),
    dynamicColor: Boolean? = null,
    content: @Composable () -> Unit
) {
    val themeStyle = rememberThemeStyleState().value
    val themeMode = rememberThemeModeState().value
    val effectiveDarkTheme =
        when (themeMode) {
            AppThemeMode.FollowSystem -> darkTheme
            AppThemeMode.Light -> false
            AppThemeMode.Dark -> true
        }
    val effectiveDynamicColor = dynamicColor ?: (themeStyle == AppThemeStyle.Wallpaper)

    val colorScheme =
        when (themeStyle) {
            AppThemeStyle.Wallpaper -> {
                if (effectiveDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    // 照莫奈取色的角色分配（参考 NexioSchedule 的 Monet 映射）：页面底用
                    // surface（浅 tone 98 / 深 tone 6）、卡片用 surfaceContainer（94 / 12）、
                    // 弹窗层 92 / 17、分段轨道 90 / 22，全部由壁纸的中性色阶派生，
                    // 不再是 MIUIX 的纯白 / 纯灰。这里直接采用系统动态方案的全部角色，
                    // 只把主色再提升一次饱和度。
                    val context = LocalContext.current
                    val dynamicScheme =
                        if (effectiveDarkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                    dynamicScheme.copy(primary = dynamicScheme.primary.increaseSaturation(1.6f))
                } else {
                    if (effectiveDarkTheme) WallpaperDarkColorScheme else WallpaperLightColorScheme
                }
            }

            AppThemeStyle.BlackWhite -> {
                if (effectiveDarkTheme) BlackWhiteDarkColorScheme else BlackWhiteLightColorScheme
            }

            AppThemeStyle.MaoGuai -> {
                if (effectiveDarkTheme) DarkColorScheme else LightColorScheme
            }

            AppThemeStyle.Thunder -> {
                if (effectiveDarkTheme) ThunderDarkColorScheme else ThunderLightColorScheme
            }

            AppThemeStyle.ThunderV2 -> {
                if (effectiveDarkTheme) ThunderV2DarkColorScheme else ThunderV2LightColorScheme
            }

            AppThemeStyle.ThunderV3 -> {
                if (effectiveDarkTheme) ThunderV3DarkColorScheme else ThunderV3LightColorScheme
            }

            AppThemeStyle.LoveThor -> {
                if (effectiveDarkTheme) LoveThorDarkColorScheme else LoveThorLightColorScheme
            }

            AppThemeStyle.Rgb -> {
                val flowEnabled = rememberRgbFlowEnabledState().value
                val phase = rememberRgbFlowPhase(active = flowEnabled).value
                rgbFlowColorScheme(phase, effectiveDarkTheme)
            }

            AppThemeStyle.RgbGradient -> {
                val flowEnabled = rememberRgbFlowEnabledState().value
                val phase = rememberRgbFlowPhase(active = flowEnabled).value
                rgbGradientColorScheme(phase, effectiveDarkTheme)
            }

            AppThemeStyle.Miuix -> {
                if (effectiveDarkTheme) MiuixDarkColorScheme else MiuixLightColorScheme
            }
        }
    
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            
            // StatusBar is always transparent
            window.statusBarColor = Color.Transparent.toArgb()
            
            // NavigationBar Logic
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                // Android 10+: Disable system scrim for gesture nav
                window.isNavigationBarContrastEnforced = false
                window.navigationBarColor = Color.Transparent.toArgb()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                // Android 8-9: Transparent is fine (we can change icon color)
                window.navigationBarColor = Color.Transparent.toArgb()
            } else {
                // Android < 8: Icons are always white.
                // If light theme, use semi-transparent scrim so icons are visible.
                if (!effectiveDarkTheme) {
                    window.navigationBarColor = Color(0x80000000).toArgb()
                } else {
                    window.navigationBarColor = Color.Transparent.toArgb()
                }
            }

            // Ensure edge-to-edge
            WindowCompat.setDecorFitsSystemWindows(window, false)

            // Update icon colors
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !effectiveDarkTheme
                isAppearanceLightNavigationBars = !effectiveDarkTheme
            }
        }
    }

    val dimPressIndication = remember { DimPressIndication(Color.Black) }

    // MIUIX 主题直接用 miuix 原生配色，其它主题从当前 Material3 colorScheme 映射
    // 注意：必须传入已计算好的 colorScheme，不能在 MaterialTheme 设置后通过
    // MaterialTheme.colorScheme 读取（因为此时 MaterialTheme 尚未设置，会得到默认紫色配色）
    val miuixColors = when (themeStyle) {
        AppThemeStyle.Miuix -> {
            if (effectiveDarkTheme) miuixDarkColorScheme() else miuixLightColorScheme()
        }
        else -> miuixColorsFromMaterial(cs = colorScheme, darkTheme = effectiveDarkTheme)
    }

    MiuixTheme(colors = miuixColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}

/**
 * 编辑面板「深浅模式」局部主题（2026-10-30）：播放界面的深浅色独立于全局设置（比设置里的
 * 全局深浅模式更精细），需要在**全局主题风格不变**的前提下取指定明暗档的配色 ——
 * 与 [MGAideTheme] 完全同一套风格分支；Rgb 动态流彩取静态相位快照（状态栏底色这类
 * 单色读取足够，不追求逐帧流动）。
 */
@Composable
fun aideColorSchemeForDark(dark: Boolean): androidx.compose.material3.ColorScheme {
    val themeStyle = rememberThemeStyleState().value
    val context = LocalContext.current
    return when (themeStyle) {
        AppThemeStyle.Wallpaper -> {
            // 与 MGAideTheme 的壁纸分支同一套莫奈角色分配，保证播放页局部深浅与全局观感一致
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val dynamicScheme =
                    if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                dynamicScheme.copy(primary = dynamicScheme.primary.increaseSaturation(1.6f))
            } else {
                if (dark) WallpaperDarkColorScheme else WallpaperLightColorScheme
            }
        }

        AppThemeStyle.BlackWhite -> if (dark) BlackWhiteDarkColorScheme else BlackWhiteLightColorScheme
        AppThemeStyle.MaoGuai -> if (dark) DarkColorScheme else LightColorScheme
        AppThemeStyle.Thunder -> if (dark) ThunderDarkColorScheme else ThunderLightColorScheme
        AppThemeStyle.ThunderV2 -> if (dark) ThunderV2DarkColorScheme else ThunderV2LightColorScheme
        AppThemeStyle.ThunderV3 -> if (dark) ThunderV3DarkColorScheme else ThunderV3LightColorScheme
        AppThemeStyle.LoveThor -> if (dark) LoveThorDarkColorScheme else LoveThorLightColorScheme
        AppThemeStyle.Rgb -> rgbFlowColorScheme(0f, dark)
        AppThemeStyle.RgbGradient -> rgbGradientColorScheme(0f, dark)
        AppThemeStyle.Miuix -> if (dark) MiuixDarkColorScheme else MiuixLightColorScheme
    }
}

/** 播放界面局部深浅色：当前主题风格在指定明暗下的 miuix surface 色（播放页状态栏底色用） */
@Composable
fun playerScopedMiuixSurface(dark: Boolean): Color =
    when (rememberThemeStyleState().value) {
        AppThemeStyle.Miuix -> if (dark) miuixDarkColorScheme().surface else miuixLightColorScheme().surface
        else -> miuixColorsFromMaterial(cs = aideColorSchemeForDark(dark), darkTheme = dark).surface
    }

/**
 * 「玻璃材质该用深色玻璃还是浅色玻璃」的**唯一判据**（过渡容器 / 描边 / 迷你条模糊配色）。
 *
 * 只看**全局**的两路（2026-10-30 用户口径："过渡态只跟系统和设置里的全局，不跟播放界面的"）：
 *   ① 应用全局深浅（设置-主题：跟随系统 / 浅色 / 深色）→ [rememberEffectiveDarkTheme]；
 *   ② 全局 surface 的实际亮度（动态取色 / 壁纸取色 / 皮肤可能把全局底色压得很暗，
 *      而 ① 仍可能报"浅色"——这时按底色兜底）。
 *
 * ⚠️ 这里**刻意不读**播放页局部深浅（长按编辑面板「深浅模式」）：那档只作用于播放界面
 * 与歌词，属于播放页自己的临时口味；一旦让它参与，用户在编辑面板里切一下浅/深，
 * 返回首页后迷你条与展开/收起过渡的玻璃就会跟着变 —— 那是首页的东西，不该被牵动。
 * （历史：曾经把"播放界面自己同步过来的明暗档"也并进来，就是为了修"非系统触发深色时
 * 过渡态发白"；那个场景的正确答案其实是 ②，即看**底色**，而不是看播放页的开关。）
 */
@Composable
fun rememberGlassDarkSurface(): Boolean {
    val appDark = rememberEffectiveDarkTheme()
    val surfaceDark = MiuixTheme.colorScheme.surface.luminance() < 0.3f
    return appDark || surfaceDark
}

@Composable
fun rememberDynamicColorEnabledState(): androidx.compose.runtime.MutableState<Boolean> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }
    val state = remember(prefs) { mutableStateOf(prefs.getBoolean(KeyDynamicColorEnabled, true)) }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == KeyDynamicColorEnabled) {
                state.value = p.getBoolean(KeyDynamicColorEnabled, true)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

fun setDynamicColorEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KeyDynamicColorEnabled, enabled)
        .apply()
}

@Composable
fun rememberThemeStyleState(): androidx.compose.runtime.MutableState<AppThemeStyle> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }
    val state = remember(prefs) {
        mutableStateOf(AppThemeStyle.fromPersisted(prefs.getString(KeyThemeStyle, AppThemeStyle.MaoGuai.persistedValue)))
    }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == KeyThemeStyle) {
                state.value = AppThemeStyle.fromPersisted(p.getString(KeyThemeStyle, AppThemeStyle.MaoGuai.persistedValue))
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

fun setThemeStyle(context: Context, style: AppThemeStyle) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putString(KeyThemeStyle, style.persistedValue)
        .apply()
}

@Composable
fun rememberThemeModeState(): androidx.compose.runtime.MutableState<AppThemeMode> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }
    val state = remember(prefs) {
        val persisted = prefs.getString(KeyThemeMode, null)
        if (persisted == null && prefs.contains(KeyForceNightMode)) {
            if (prefs.getBoolean(KeyForceNightMode, false)) AppThemeMode.Dark else AppThemeMode.FollowSystem
        } else {
            AppThemeMode.fromPersisted(persisted)
        }.let { mutableStateOf(it) }
    }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == KeyThemeMode || key == KeyForceNightMode) {
                val persisted = p.getString(KeyThemeMode, null)
                state.value =
                    if (persisted == null && p.contains(KeyForceNightMode)) {
                        if (p.getBoolean(KeyForceNightMode, false)) AppThemeMode.Dark else AppThemeMode.FollowSystem
                    } else {
                        AppThemeMode.fromPersisted(persisted)
                    }
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

fun setThemeMode(context: Context, mode: AppThemeMode) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putString(KeyThemeMode, mode.persistedValue)
        .apply()
}

@Composable
fun rememberForceNightModeState(): androidx.compose.runtime.MutableState<Boolean> {
    val modeState = rememberThemeModeState()
    val state = remember { mutableStateOf(false) }
    DisposableEffect(modeState.value) {
        state.value = modeState.value == AppThemeMode.Dark
        onDispose { }
    }
    return state
}

fun setForceNightMode(context: Context, enabled: Boolean) {
    setThemeMode(context, if (enabled) AppThemeMode.Dark else AppThemeMode.FollowSystem)
}

private const val KeyPredictiveBackEnabled = "predictive_back_enabled"

@Composable
fun rememberPredictiveBackEnabledState(): androidx.compose.runtime.MutableState<Boolean> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }
    val state = remember(prefs) { mutableStateOf(prefs.getBoolean(KeyPredictiveBackEnabled, false)) }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == KeyPredictiveBackEnabled) {
                state.value = p.getBoolean(KeyPredictiveBackEnabled, false)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

fun setPredictiveBackEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KeyPredictiveBackEnabled, enabled)
        .apply()
}
private const val KeyAdvancedMaterialEnabled = "advanced_material_enabled"

@Composable
fun rememberAdvancedMaterialEnabledState(): androidx.compose.runtime.MutableState<Boolean> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }
    val supported = remember { Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU }
    val state = remember(prefs) { mutableStateOf(if (supported) prefs.getBoolean(KeyAdvancedMaterialEnabled, true) else false) }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == KeyAdvancedMaterialEnabled && supported) {
                state.value = p.getBoolean(KeyAdvancedMaterialEnabled, true)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

fun setAdvancedMaterialEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KeyAdvancedMaterialEnabled, enabled)
        .apply()
}

private const val KeyMorphTransitionEnabled = "morph_transition_enabled"

/**
 * 「一镜到底」开关（2026-12 用户「在使用偏好的高级材质下新增一镜到底开关。关闭后
 * 专辑速听、动态页、小部件这些用一镜到底动画的页面改用普通的 miuix 过渡动画」）。
 *
 * 只管**专辑速听 / 动态详情 / 「我的」页小部件**三类页面：关掉后它们不再录卡片快照、
 * 不再冻结整页做形变，改走 [com.sennagiapp.mgaide.ui.home.MorphPageShell] 的滑入降级
 * （从右滑入 / 滑出 + 半透明底幕），与 miuix 页面切换同一种观感。
 * 收藏 / 歌单 / 听歌记录 / 搜索结果 / 音乐库分类不受这个开关影响。
 * 默认开启；Android 13 以下本就不支持形变，恒为 false。
 */
@Composable
fun rememberMorphTransitionEnabledState(): androidx.compose.runtime.MutableState<Boolean> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }
    val supported = remember { Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU }
    val state = remember(prefs) { mutableStateOf(if (supported) prefs.getBoolean(KeyMorphTransitionEnabled, true) else false) }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == KeyMorphTransitionEnabled && supported) {
                state.value = p.getBoolean(KeyMorphTransitionEnabled, true)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

fun setMorphTransitionEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KeyMorphTransitionEnabled, enabled)
        .apply()
}

/**
 * 「小播放栏」开关（照搬参考项目的 smallPlayerBar）。
 *
 * 打开后迷你播放器整体收紧：高度 68→54dp、封面 48→36dp、圆角与外边距同步缩小，
 * 尽量少挡内容。默认关闭（与参考项目默认值一致）。
 */
@Composable
fun rememberSmallPlayerBarEnabledState(): androidx.compose.runtime.MutableState<Boolean> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }
    val state = remember(prefs) { mutableStateOf(prefs.getBoolean(KeySmallPlayerBar, false)) }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == KeySmallPlayerBar) {
                state.value = p.getBoolean(KeySmallPlayerBar, false)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

fun setSmallPlayerBarEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KeySmallPlayerBar, enabled)
        .apply()
}

/** "小播放栏"偏好的 key */
private const val KeySmallPlayerBar = "small_player_bar"

fun resolveAppBackgroundArgb(context: Context): Int {
    val prefs = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
    val style = AppThemeStyle.fromPersisted(prefs.getString(KeyThemeStyle, AppThemeStyle.MaoGuai.persistedValue))
    val persistedMode = prefs.getString(KeyThemeMode, null)
    val mode =
        if (persistedMode == null && prefs.contains(KeyForceNightMode)) {
            if (prefs.getBoolean(KeyForceNightMode, false)) AppThemeMode.Dark else AppThemeMode.FollowSystem
        } else {
            AppThemeMode.fromPersisted(persistedMode)
        }
    val systemDark =
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
    val darkTheme =
        when (mode) {
            AppThemeMode.FollowSystem -> systemDark
            AppThemeMode.Light -> false
            AppThemeMode.Dark -> true
        }
    return when (style) {
        AppThemeStyle.BlackWhite -> (if (darkTheme) Color.Black else Color(0xFFF6F6F6)).toArgb()
        AppThemeStyle.MaoGuai -> (if (darkTheme) AppBackgroundDark else AppBackgroundLight).toArgb()
        AppThemeStyle.Wallpaper -> (if (darkTheme) AppBackgroundDark else AppBackgroundLight).toArgb()
        AppThemeStyle.Thunder -> ThunderRed.toArgb()
        AppThemeStyle.ThunderV2 -> ThunderV2Blue.toArgb()
        AppThemeStyle.ThunderV3 -> ThunderV3Cyan.toArgb()
        AppThemeStyle.LoveThor -> LoveThorPurple.toArgb()
        AppThemeStyle.Rgb -> rgbStaticBackgroundArgb(darkTheme)
        AppThemeStyle.RgbGradient -> rgbStaticBackgroundArgb(darkTheme)
        AppThemeStyle.Miuix -> (if (darkTheme) Color(0xFF1A1A1A) else Color(0xFFF7F7F7)).toArgb()
    }
}

// ============================== RGB 流彩主题 ==============================
// 土味三色渐变动态主题：色相循环驱动强调色（primary/secondary/tertiary），
// 背景/容器保持静态深浅底色保证可读性。动画用 InfiniteTransition 驱动一个
// 0..1 的相位值，只在 RGB 主题激活时重建，开销为单个色相计算，无逐帧重组风暴
// 之外的结构性成本（重组范围与普通主题切换相同）。

/** RGB 流彩主题一个周期内第 [phase]（0..1）时刻的强调色（HSV 全饱和全亮色相环）。 */
private fun rgbFlowAccent(phase: Float): Color {
    val hue = (phase % 1f + 1f) % 1f * 360f
    val hsv = floatArrayOf(hue, 1f, 1f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/** 背景随强调色缓慢同步流动：同色相低亮度（深色）/高亮度（浅色），保证前景对比。 */
private fun rgbFlowBackground(phase: Float, darkTheme: Boolean): Color {
    val hue = (phase % 1f + 1f) % 1f * 360f
    val hsv = if (darkTheme) {
        // 深色=深而鲜艳：低亮度高饱和，避免发灰
        floatArrayOf(hue, 0.85f, 0.22f)
    } else {
        // 浅色=亮背景：高亮度中饱和
        floatArrayOf(hue, 0.45f, 0.94f)
    }
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/** 基于 RGB 流彩相位生成整套 Material3 ColorScheme。 */
private fun rgbFlowColorScheme(phase: Float, darkTheme: Boolean): ColorScheme {
    val accent = rgbFlowAccent(phase)
    val bg = rgbFlowBackground(phase, darkTheme)
    // 三色渐变的"三色"感：强调色错开 120° 色相
    val second = rgbFlowAccent(phase + 1f / 3f)
    val third = rgbFlowAccent(phase + 2f / 3f)
    val onAccent = if (android.graphics.Color.luminance(accent.toArgb()) > 0.5f) Color.Black else Color.White
    // 暗色遮罩：页面背景在流彩底色之上再压一层暗色（夹在背景与卡片之间），
    // 卡片表面沿用原流彩底色，从而与页面背景拉开层次。
    val pageBg = if (darkTheme) bg.darken(0.38f) else bg.darken(0.05f)
    return if (darkTheme) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.28f),
            onPrimaryContainer = Color.White,
            secondary = second,
            onSecondary = Color.Black,
            secondaryContainer = second.copy(alpha = 0.25f),
            onSecondaryContainer = Color.White,
            tertiary = third,
            onTertiary = Color.Black,
            tertiaryContainer = third.copy(alpha = 0.25f),
            onTertiaryContainer = Color.White,
            error = Color(0xFFF12522),
            onError = Color.White,
            errorContainer = Color(0xFF2E0603),
            onErrorContainer = Color(0xFFFFDAD6),
            background = pageBg,
            onBackground = Color.White,
            surface = pageBg,
            onSurface = Color.White,
            surfaceVariant = bg.copy(alpha = 0.85f),
            onSurfaceVariant = Color(0xFFCCCCCC),
            outline = Color.White.copy(alpha = 0.25f),
            outlineVariant = Color.White.copy(alpha = 0.18f),
            surfaceContainerLowest = bg.darken(0.12f),
            surfaceContainerLow = bg.darken(0.06f),
            surfaceContainer = bg,
            surfaceContainerHigh = bg.lighten(0.08f),
            surfaceContainerHighest = bg.lighten(0.14f),
            inverseSurface = Color.White,
            inverseOnSurface = Color.Black,
            inversePrimary = accent,
            scrim = Color.Black.copy(alpha = 0.6f)
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFF1A1A1A),
            secondary = second,
            onSecondary = Color.Black,
            secondaryContainer = second.copy(alpha = 0.20f),
            onSecondaryContainer = Color(0xFF1A1A1A),
            tertiary = third,
            onTertiary = Color.Black,
            tertiaryContainer = third.copy(alpha = 0.20f),
            onTertiaryContainer = Color(0xFF1A1A1A),
            error = Color(0xFFE94634),
            onError = Color.White,
            errorContainer = Color(0xFFFDF6F4),
            onErrorContainer = Color(0xFF410002),
            background = pageBg,
            onBackground = Color(0xFF141414),
            surface = pageBg,
            onSurface = Color(0xFF141414),
            surfaceVariant = bg.copy(alpha = 0.9f),
            onSurfaceVariant = Color(0xFF555555),
            outline = Color.Black.copy(alpha = 0.25f),
            outlineVariant = Color.Black.copy(alpha = 0.15f),
            surfaceContainerLowest = bg.lighten(0.05f),
            surfaceContainerLow = bg.lighten(0.03f),
            surfaceContainer = bg.lighten(0.02f),
            surfaceContainerHigh = bg.darken(0.03f),
            surfaceContainerHighest = bg.darken(0.06f),
            inverseSurface = Color(0xFF141414),
            inverseOnSurface = Color.White,
            inversePrimary = accent,
            scrim = Color.Black.copy(alpha = 0.3f)
        )
    }
}

/**
 * RGB 渐变光主题：页面背景由「顶部新色相 → 底部旧色相」的竖向三色渐变构成，
 * 相位推进时新颜色从顶部涌入、旧颜色从底部流出。强调色取渐变中段的色相。
 * 相位与 RGB 动态光共用 [rememberRgbFlowPhase] 循环，但映射到 3 倍色相跨度，
 * 保证竖向同时存在三种颜色。
 */
private fun rgbGradientColorScheme(phase: Float, darkTheme: Boolean): ColorScheme {
    // 竖向渐变：底部=相位处旧色相，顶部=相位前方的“新”色相（多转半圈，形成三色带）
    val topHue = ((phase * 1.5f) % 1f + 1f) % 1f * 360f
    val midHue = (topHue + 120f) % 360f
    val bottomHue = (topHue + 240f) % 360f
    fun hueColor(hue: Float): Color {
        val hsv = if (darkTheme) floatArrayOf(hue, 0.85f, 0.22f) else floatArrayOf(hue, 0.45f, 0.94f)
        return Color(android.graphics.Color.HSVToColor(hsv))
    }
    val top = hueColor(topHue)
    val mid = hueColor(midHue)
    val bottom = hueColor(bottomHue)
    // 强调色跟随渐变中段色相；强调色本身用全饱和全亮
    val accentHsv = floatArrayOf(midHue, 1f, 1f)
    val accent = Color(android.graphics.Color.HSVToColor(accentHsv))
    val second = Color(android.graphics.Color.HSVToColor(floatArrayOf(bottomHue, 1f, 1f)))
    val third = Color(android.graphics.Color.HSVToColor(floatArrayOf(topHue, 1f, 1f)))
    val onAccent = if (android.graphics.Color.luminance(accent.toArgb()) > 0.5f) Color.Black else Color.White
    // 暗色遮罩与 RGB 动态光一致：压暗页面背景、保留卡片鲜亮
    val pageBg = if (darkTheme) mid.darken(0.38f) else mid.darken(0.05f)
    return if (darkTheme) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.28f),
            onPrimaryContainer = Color.White,
            secondary = second,
            onSecondary = Color.Black,
            secondaryContainer = second.copy(alpha = 0.25f),
            onSecondaryContainer = Color.White,
            tertiary = third,
            onTertiary = Color.Black,
            tertiaryContainer = third.copy(alpha = 0.25f),
            onTertiaryContainer = Color.White,
            error = Color(0xFFF12522),
            onError = Color.White,
            errorContainer = Color(0xFF2E0603),
            onErrorContainer = Color(0xFFFFDAD6),
            background = pageBg,
            onBackground = Color.White,
            surface = pageBg,
            onSurface = Color.White,
            surfaceVariant = mid.copy(alpha = 0.85f),
            onSurfaceVariant = Color(0xFFCCCCCC),
            outline = Color.White.copy(alpha = 0.25f),
            outlineVariant = Color.White.copy(alpha = 0.18f),
            surfaceContainerLowest = mid.darken(0.12f),
            surfaceContainerLow = mid.darken(0.06f),
            surfaceContainer = mid,
            surfaceContainerHigh = mid.lighten(0.08f),
            surfaceContainerHighest = mid.lighten(0.14f),
            inverseSurface = Color.White,
            inverseOnSurface = Color.Black,
            inversePrimary = accent,
            scrim = Color.Black.copy(alpha = 0.6f)
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFF1A1A1A),
            secondary = second,
            onSecondary = Color.Black,
            secondaryContainer = second.copy(alpha = 0.20f),
            onSecondaryContainer = Color(0xFF1A1A1A),
            tertiary = third,
            onTertiary = Color.Black,
            tertiaryContainer = third.copy(alpha = 0.20f),
            onTertiaryContainer = Color(0xFF1A1A1A),
            error = Color(0xFFE94634),
            onError = Color.White,
            errorContainer = Color(0xFFFDF6F4),
            onErrorContainer = Color(0xFF410002),
            background = pageBg,
            onBackground = Color(0xFF141414),
            surface = pageBg,
            onSurface = Color(0xFF141414),
            surfaceVariant = mid.copy(alpha = 0.9f),
            onSurfaceVariant = Color(0xFF555555),
            outline = Color.Black.copy(alpha = 0.25f),
            outlineVariant = Color.Black.copy(alpha = 0.15f),
            surfaceContainerLowest = mid.lighten(0.05f),
            surfaceContainerLow = mid.lighten(0.03f),
            surfaceContainer = mid.lighten(0.02f),
            surfaceContainerHigh = mid.darken(0.03f),
            surfaceContainerHighest = mid.darken(0.06f),
            inverseSurface = Color(0xFF141414),
            inverseOnSurface = Color.White,
            inversePrimary = accent,
            scrim = Color.Black.copy(alpha = 0.3f)
        )
    }
}

/** 非 Compose 场景可直接取用的 RGB 渐变光竖向渐变（顶部/中部/底部 ARGB）。 */
fun rgbGradientStopsArgb(phase: Float, darkTheme: Boolean): Triple<Int, Int, Int> {
    val topHue = ((phase * 1.5f) % 1f + 1f) % 1f * 360f
    val midHue = (topHue + 120f) % 360f
    val bottomHue = (topHue + 240f) % 360f
    fun hueColor(hue: Float): Int {
        val hsv = if (darkTheme) floatArrayOf(hue, 0.85f, 0.22f) else floatArrayOf(hue, 0.45f, 0.94f)
        return android.graphics.Color.HSVToColor(hsv)
    }
    return Triple(hueColor(topHue), hueColor(midHue), hueColor(bottomHue))
}

/** 提亮（向白色插值）。 */
private fun Color.lighten(fraction: Float): Color = lerpTo(Color.White, fraction)

/** 压暗（向黑色插值）。 */
private fun Color.darken(fraction: Float): Color = lerpTo(Color.Black, fraction)

private fun Color.lerpTo(target: Color, fraction: Float): Color {
    val f = fraction.coerceIn(0f, 1f)
    return Color(
        red = red + (target.red - red) * f,
        green = green + (target.green - green) * f,
        blue = blue + (target.blue - blue) * f,
        alpha = alpha
    )
}

private const val RgbFlowPeriodMs = 9000

/** RGB 流彩相位状态：仅在 RGB 主题激活时启动色相循环，返回 0..1 相位。 */
@Composable
private fun rememberRgbFlowPhase(active: Boolean): State<Float> {
    return if (active) {
        val transition = rememberInfiniteTransition(label = "rgbFlow")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(RgbFlowPeriodMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "rgbFlowPhase"
        )
    } else {
        remember { mutableStateOf(0f) }
    }
}

@Composable
fun rememberRgbFlowEnabledState(): androidx.compose.runtime.MutableState<Boolean> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }
    val state = remember(prefs) { mutableStateOf(prefs.getBoolean(KeyRgbFlowEnabled, true)) }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == KeyRgbFlowEnabled) {
                state.value = p.getBoolean(KeyRgbFlowEnabled, true)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

fun setRgbFlowEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KeyRgbFlowEnabled, enabled)
        .apply()
}

/** 非 Compose 场景（Widget 等）取 RGB 主题的代表性背景色：取静态三色中间值。 */
private fun rgbStaticBackgroundArgb(darkTheme: Boolean): Int {
    return rgbFlowBackground(0.33f, darkTheme).toArgb()
}

/**
 * RGB 渐变光的根级竖向渐变背景。
 * 仅当当前主题为 RGB渐变光 时绘制（顶部新色相 → 底部旧色相，同时存在三种颜色）。
 * 注意：组合结构必须恒定——无论是否为渐变光都保持相同的 Box 包装，仅背景 brush 条件化。
 * 若按主题分支包裹/放行 content，主题切换时子树 rememberSaveable 槽位失配，
 * 导航栈会重置回首页（切换进/出渐变光各跳一次）。
 */
@Composable
fun RgbGradientBackdrop(content: @Composable () -> Unit) {
    val isGradient = rememberThemeStyleState().value == AppThemeStyle.RgbGradient
    val brush = if (isGradient) {
        val flowEnabled = rememberRgbFlowEnabledState().value
        val phase = rememberRgbFlowPhase(active = flowEnabled).value
        val darkTheme = rememberEffectiveDarkTheme()
        val (top, mid, bottom) = rgbGradientStopsArgb(phase, darkTheme)
        Brush.verticalGradient(
            colors = listOf(
                Color(top),
                Color(mid),
                Color(bottom)
            )
        )
    } else {
        null
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (brush != null) Modifier.background(brush) else Modifier)
    ) {
        content()
    }
}

private fun Color.increaseSaturation(factor: Float): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(this.toArgb(), hsv)
    hsv[1] = (hsv[1] * factor).coerceIn(0f, 1f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

/**
 * RGB渐变光主题下页面级「基底色」：仅充当页面底色的 surface/background 应传入此 helper，
 * 在渐变光主题下返回透明，让根级 RgbGradientBackdrop 的竖向三色渐变透出；
 * 其它主题原样返回传入色。卡片/顶栏模糊/mini播放器等表面色继续用
 * MiuixTheme.colorScheme.surfaceContainer 系（保持不透明），不受影响。
 */
@Composable
fun rgbGradientPageBase(base: Color): Color {
    if (base == Color.Transparent) return base
    val style = rememberThemeStyleState().value
    return if (style == AppThemeStyle.RgbGradient) Color.Transparent else base
}
