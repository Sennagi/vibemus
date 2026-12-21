package com.sennagiapp.mgaide.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import top.yukonga.miuix.kmp.basic.ButtonColors
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorColors
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.TextButtonColors
import top.yukonga.miuix.kmp.theme.Colors

/**
 * 用当前 MaterialTheme 的颜色构造 miuix ProgressIndicatorColors，
 * 避免必须包裹 MiuixTheme 才能使用 miuix 进度指示器。
 */
@Composable
fun miuixProgressColors(
    foregroundColor: Color = MaterialTheme.colorScheme.primary,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceVariant,
): ProgressIndicatorColors = ProgressIndicatorColors(
    foregroundColor = foregroundColor,
    disabledForegroundColor = foregroundColor.copy(alpha = 0.38f),
    backgroundColor = backgroundColor,
)

/**
 * 统一封装 MIUIX 无限旋转指示器，使用 miuix 默认颜色，不跟随主题色。
 * 所有需要显示加载圈的地方都调用此函数，便于统一调整。
 */
@Composable
fun MgInfiniteProgressIndicator(
    modifier: Modifier = Modifier,
    size: Dp = ProgressIndicatorDefaults.DefaultInfiniteProgressIndicatorSize,
    strokeWidth: Dp = ProgressIndicatorDefaults.DefaultInfiniteProgressIndicatorStrokeWidth,
    orbitingDotSize: Dp = ProgressIndicatorDefaults.DefaultInfiniteProgressIndicatorOrbitingDotSize,
) = InfiniteProgressIndicator(
    modifier = modifier,
    size = size,
    strokeWidth = strokeWidth,
    orbitingDotSize = orbitingDotSize,
)

/**
 * 用当前 MaterialTheme 的颜色构造 miuix 主按钮颜色。
 */
@Composable
fun miuixPrimaryButtonColors(
    color: Color = MaterialTheme.colorScheme.primary,
    disabledColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    disabledContentColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
): ButtonColors = ButtonColors(
    color = color,
    disabledColor = disabledColor,
    contentColor = contentColor,
    disabledContentColor = disabledContentColor,
)

/**
 * 用当前 MaterialTheme 的颜色构造 miuix 文字/填充按钮颜色（取消按钮样式）。
 */
@Composable
fun miuixTonalButtonColors(
    color: Color = MaterialTheme.colorScheme.surfaceVariant,
    disabledColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
    textColor: Color = MaterialTheme.colorScheme.onSurface,
    disabledTextColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
): TextButtonColors = TextButtonColors(
    color = color,
    disabledColor = disabledColor,
    textColor = textColor,
    disabledTextColor = disabledTextColor,
)

/**
 * 用当前 MaterialTheme 的错误色构造 miuix 危险按钮颜色。
 */
@Composable
fun miuixErrorButtonColors(
    color: Color = MaterialTheme.colorScheme.error,
    disabledColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
    textColor: Color = MaterialTheme.colorScheme.onError,
    disabledTextColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
): TextButtonColors = TextButtonColors(
    color = color,
    disabledColor = disabledColor,
    textColor = textColor,
    disabledTextColor = disabledTextColor,
)

/**
 * 根据指定的 Material3 [ColorScheme] 构造一套完整的 miuix [Colors]，
 * 让 miuix 的 WindowDialog 等需要读取 MiuixTheme.colorScheme 的组件
 * 在不单独配置 MiuixTheme 时也能正常工作。
 *
 * 注意：必须传入当前主题计算好的 colorScheme，不能在 MaterialTheme 设置前
 * 通过 MaterialTheme.colorScheme 读取，否则会得到默认的紫色配色。
 */
fun miuixColorsFromMaterial(
    cs: androidx.compose.material3.ColorScheme,
    darkTheme: Boolean,
): Colors {
    val colors = Colors(
        primary = cs.primary,
        onPrimary = cs.onPrimary,
        primaryVariant = cs.primaryContainer,
        onPrimaryVariant = cs.onPrimaryContainer,
        error = cs.error,
        onError = cs.onError,
        errorContainer = cs.errorContainer,
        onErrorContainer = cs.onErrorContainer,
        disabledPrimary = cs.primary.copy(alpha = 0.38f),
        disabledOnPrimary = cs.onPrimary.copy(alpha = 0.38f),
        disabledPrimaryButton = cs.primary.copy(alpha = 0.38f),
        disabledOnPrimaryButton = cs.onPrimary.copy(alpha = 0.38f),
        disabledPrimarySlider = cs.primary.copy(alpha = 0.38f),
        primaryContainer = cs.primaryContainer,
        onPrimaryContainer = cs.onPrimaryContainer,
        secondary = cs.secondary,
        onSecondary = cs.onSecondary,
        secondaryVariant = cs.secondaryContainer,
        onSecondaryVariant = cs.onSecondaryContainer,
        disabledSecondary = cs.secondary.copy(alpha = 0.38f),
        disabledOnSecondary = cs.secondary.copy(alpha = 0.38f),
        disabledSecondaryVariant = cs.secondary.copy(alpha = 0.38f),
        disabledOnSecondaryVariant = cs.secondary.copy(alpha = 0.38f),
        secondaryContainer = cs.secondaryContainer,
        onSecondaryContainer = cs.onSecondaryContainer,
        secondaryContainerVariant = cs.secondaryContainer,
        onSecondaryContainerVariant = cs.onSecondaryContainer,
        tertiaryContainer = cs.tertiaryContainer,
        onTertiaryContainer = cs.onTertiaryContainer,
        tertiaryContainerVariant = cs.tertiaryContainer,
        background = cs.background,
        onBackground = cs.onBackground,
        onBackgroundVariant = cs.onBackground.copy(alpha = 0.7f),
        surface = cs.surface,
        onSurface = cs.onSurface,
        surfaceVariant = cs.surfaceVariant,
        onSurfaceSecondary = cs.onSurface.copy(alpha = 0.7f),
        onSurfaceVariantSummary = cs.onSurfaceVariant,
        onSurfaceVariantActions = cs.onSurfaceVariant,
        disabledOnSurface = cs.onSurface.copy(alpha = 0.38f),
        surfaceContainer = cs.surfaceContainer,
        onSurfaceContainer = cs.onSurface,
        onSurfaceContainerVariant = cs.onSurfaceVariant,
        surfaceContainerHigh = cs.surfaceContainerHigh,
        onSurfaceContainerHigh = cs.onSurface,
        surfaceContainerHighest = cs.surfaceContainerHighest,
        onSurfaceContainerHighest = cs.onSurface,
        outline = cs.outline,
        dividerLine = cs.outlineVariant,
        windowDimming = if (darkTheme) Color.Black.copy(alpha = 0.6f) else Color.Black.copy(alpha = 0.3f),
        sliderKeyPoint = cs.primary,
        sliderKeyPointForeground = cs.onPrimary,
        sliderBackground = cs.surfaceVariant,
    )
    return colors
}
