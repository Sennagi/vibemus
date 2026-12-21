/** 模糊工具类 - 提供高斯模糊效果 */
package com.sennagiapp.mgaide.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun rememberBlurBackdrop(): LayerBackdrop? {
    if (!isRuntimeShaderSupported()) return null
    val surfaceColor = MiuixTheme.colorScheme.surface
    return rememberLayerBackdrop(backgroundColor = surfaceColor)
}

/**
 * 统一的毛玻璃压色：以页面 surface 色做 SrcOver 半透明（深浅由主题自带）。
 *
 * 不要再白/黑 Screen/Multiply —— 那层会把玻璃整体提亮/压暗，和页面底色差一档
 * （2026-11-02 用户口径：底栏/过渡态「偏白」，最初没有那层白）。
 * [saturation] 保留给既有调用方维持原观感，新写的底栏一律用默认 1f。
 */
@Composable
fun surfaceGlassBlurColors(blendAlpha: Float = 0.7f, saturation: Float = 1f) = BlurDefaults.blurColors(
    blendColors = listOf(
        BlendColorEntry(
            rgbGradientPageBase(MiuixTheme.colorScheme.surface).copy(alpha = blendAlpha),
            BlurBlendMode.SrcOver
        )
    ),
    brightness = 0f,
    contrast = 1f,
    saturation = saturation
)

@Composable
fun BlurredBar(
    backdrop: LayerBackdrop?,
    blurEnabled: Boolean,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = if (blurEnabled && backdrop != null) {
            Modifier.textureBlur(
                backdrop = backdrop,
                shape = RectangleShape,
                blurRadius = 25f,
                colors = surfaceGlassBlurColors(0.8f),
            )
        } else {
            Modifier
        },
    ) {
        content()
    }
}