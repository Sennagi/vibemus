package com.sennagiapp.mgaide.ui.components.miniplayer

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.effect
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShadow
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults

@Composable
internal fun Modifier.miniPlayerSurface(
    cornerRadius: Dp,
    backdrop: LayerBackdrop?,
    blurActive: Boolean,
    isDark: Boolean,
    followsNavigationBar: Boolean,
    // 0.9.5 移除了 miuix-blur 的 highlight 包（Highlight / TiltLight 迁到 miuix-material，
    // 且 OS3 高光栈整体改为 EdgeStroke）。这两个参数本来就是死参数：函数体从未读过
    // 它们，也没有任何调用方传过 floatingHighlight。随升级一并删除。
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    /** 染色：按专辑图主色算出的底色（为空则用主题色） */
    surfaceTint: Color? = null,
    /** 材质整体透明度（0=完全透明）。收起动画期间由 0 渐显到 1 */
    surfaceAlpha: Float = 1f,
): Modifier {
    val surfaceColor = surfaceTint ?: if (followsNavigationBar) {
        MiuixTheme.colorScheme.surface
    } else {
        MiuixTheme.colorScheme.surfaceContainer
    }
    val usableBackdrop = backdrop.takeIf { blurActive }
    val samplingShape = RoundedCornerShape(cornerRadius)

    // 与底栏同材质（1:1 照搬 Melox 的思路）。
    //
    // 关键不是"参数长得像"，而是**直接调底栏的同一组默认值**：
    // GlassNavigationBar 内部用的就是 GlassNavigationBarDefaults.material() /
    // stroke()，这里也调它们，而不是自己写 GlassMaterials.puredThinGlass(isDark)
    // 之类的等价字面量 —— 后者一旦 MIUIX 改了默认材质，两边就会重新分叉。
    //
    // 没有 backdrop（关闭高级材质 / 低版本）时回落实色，形状仍保持 squircle 圆角。
    if (usableBackdrop != null) {
        return then(
            Modifier
                .glassPanel(
                    backdrop = usableBackdrop,
                    shape = GlassShape(cornerRadius),
                    style = GlassDefaults.style(isDark),
                    material = GlassNavigationBarDefaults.material(),
                    stroke = GlassNavigationBarDefaults.stroke(),
                    // ⭐ 与底栏同档投影（补上原先漏掉的这一项，
                    // 2026-11-30 用户「mini播放器的阴影比底栏重的多」）
                    shadow = MiniPlayerBarShadow,
                    // 收起动画期间整体淡出
                    alpha = surfaceAlpha.coerceIn(0f, 1f),
                    shading = false,
                )
                .then(
                    if (surfaceTint != null) {
                        // 专辑主色作为染色叠在材质之上
                        Modifier.background(
                            color = surfaceTint.copy(alpha = 0.35f * surfaceAlpha.coerceIn(0f, 1f)),
                            shape = samplingShape,
                        )
                    } else {
                        Modifier
                    }
                )
        )
    }

    return then(
        Modifier.squircleBackground(
            color = surfaceColor.copy(alpha = surfaceAlpha.coerceIn(0f, 1f)),
            cornerRadius = cornerRadius,
        ),
    )
}

internal fun Modifier.miuixFloatingBarShadow(
    cornerRadius: Dp,
    isDark: Boolean,
    alpha: Float = 1f,
): Modifier = miuixFloatingBarShadow(
    shape = RoundedCornerShape(cornerRadius),
    isDark = isDark,
    alpha = alpha,
)

/**
 * mini 播放器的投影档位 —— **与底栏同一个值**。
 *
 * 2026-11-30 用户「mini播放器的阴影比底栏重的多，能不能同步从底栏的阴影」。
 *
 * 底栏（`GlassNavigationBar`）用的是 miuix 默认的 [GlassShadows.Float]
 * （反编译确认：color alpha 0.05、offset(0, 70)、radius 96、dispersion 0.5）。
 * 而这里原先手写 `Shadow(radius = 10.dp, alpha = isDark ? 0.2f : 0.1f)` ——
 * 单看 radius 小，但 alpha 是 0.05 的 **2~4 倍**，实际观感反而更重，
 * 这就是"mini 比底栏阴影重"的根因。
 *
 * 现在直接引用底栏那同一个常量，而不是抄一份等价字面量：
 * miuix 日后调档位，两边自动同步，不会再分叉。
 * （与同文件里 `GlassNavigationBarDefaults.material()/stroke()` 的取法一致。）
 */
internal val MiniPlayerBarShadow: GlassShadow
    @Composable get() = GlassShadows.Float

/**
 * 按 [alphaScale] 稀释底栏同档投影的浓度，**不改 radius / offset**。
 *
 * 用途：过渡态容器从 54dp 一路长到接近整屏，同一档投影摊在大面积上视觉会变淡，
 * 需要按容器尺寸抬高浓度（2026-11-21「程度不太一样→还是淡了→这次对了」）。
 *
 * ⚠️ 只缩放颜色 alpha，绝不放大 radius —— radius 放大会让每帧的模糊采样量暴涨，
 * 正是 2026-11-21「开始变卡了」的根因。
 */
internal fun GlassShadow.scaledAlpha(alphaScale: Float): GlassShadow {
    val scale = alphaScale.coerceAtLeast(0f)
    if (scale == 1f) return this
    val base = color
    return copy(color = base.copy(alpha = (base.alpha * scale).coerceIn(0f, 1f)))
}

internal fun Modifier.miuixFloatingBarShadow(
    shape: Shape,
    isDark: Boolean,
    alpha: Float = 1f,
): Modifier {
    val resolvedAlpha = alpha.coerceIn(0f, 1f)
    if (resolvedAlpha <= 0f) return this
    // 非玻璃路径（无 backdrop / 低版本）才用手写 dropShadow 兜底；
    // 玻璃路径请改用 glassPanel(shadow = MiniPlayerBarShadow)，与底栏同一条渲染路径。
    return dropShadow(
        shape = shape,
        shadow = Shadow(
            radius = 10.dp,
            color = Color.Black,
            alpha = (if (isDark) 0.2f else 0.1f) * resolvedAlpha,
        ),
    )
}
