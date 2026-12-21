/**
 * 连底弹窗标题栏玻璃圆钮。
 *
 * 2026-12-11 用户「现在优化连底弹窗动画与材质：1.背景材质更新为 Melox 的模糊材质；
 * 2.上滑下滑时出现的那个圆形背景材质和出现消失逻辑，以及出现消失的动画都要和 Melox 一样，
 * 这一部分不再用 Nexio」（配图确认「圆形背景」= 标题栏三颗圆钮背后的圆形玻璃底）。
 *
 * 杂交口径：**弹窗外壳仍是 Nexio**（贴底滑入 / 拖拽 / 压暗 / 标题栏几何都不动），
 * 只把这三颗圆钮的 **材质 + 显隐逻辑 + 显隐动画** 换成 Melox（Miuix 玻璃）那一套：
 *  · 材质：Miuix `GlassIconButton`（磨砂模糊 + 半透明 + 细描边 + 轻投影），与 Melox 的
 *    `BottomSheetHeaderButton → GlassIconButton` 完全同一套默认值；
 *  · 显隐：`updateTransition(floating)` 驱动 `GlassMotion.topBarButtonFloat()` 弹簧，
 *    不再用旧版 Nexio `IconButton` 的 `liquidLens = false` + 自研 `tween(180)`；
 *  · 模糊源：改用 Miuix `LayerBackdrop`（[LocalMgaideSheetBlurBackdrop]，由
 *    [MgaideBlurBottomSheet] 用 `rememberLayerBackdrop` 录「弹窗底色 + 内容」），
 *    彻底不再用 Nexio 的 `LocalSheetContentBackdrop` / SoftGlass `GlassBackdrop`。
 *
 * 输入信号沿用共享层已经修好的滚动进度 [LocalMgaideSheetTopBarAlpha]（Nexio 库自带的
 * contentOffset 是纯累加、回顶不归零，不能直接用）；`atContentTop` 是调用方用真实列表位置
 * 做的权威判断，三态见下。只是把这个信号从「tween 驱动 alpha」换成「弹簧驱动 floating」。
 *
 * 边距不在这里加 —— 由 [MgaideBlurBottomSheet] 在共享层统一补 12dp，避免叠成双份。
 */
package com.sennagiapp.mgaide.ui.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassMotion
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 弹窗标题栏玻璃圆钮（Miuix 玻璃版，材质/逻辑/动画对齐 Melox）。
 *
 * @param onClick 点击回调
 * @param icon 图标
 * @param contentDescription 无障碍描述
 * @param modifier 附加修饰符
 * @param iconSize 图标尺寸（Melox 参考实现用 24dp；个别调用点 28dp）
 * @param atContentTop 调用方对「内容是否停在顶部」的权威判断，三态：
 *   · `null`（默认）—— 不判断，由共享层手势滚动进度 [LocalMgaideSheetTopBarAlpha] 驱动
 *     （绝大多数弹窗，正常在顶部打开、靠手滑切换）；
 *   · `true` —— 确认内容停在顶部 → 圆底收起（弹簧淡出）；
 *   · `false` —— 确认内容已滚离顶部 → 圆底展开（弹簧淡入）。
 *     播放列表弹窗一打开就 `scrollToItem` 到当前歌曲（可能在第 5 首），这是程序化滚动、
 *     不产生手势进度，内容明明已离开顶部却读不到 —— 必须靠调用方这个 `false` 权威展开，
 *     否则圆底一直处于收起态（2026-12-11 用户「播放列表一点开就滑到中间，那层不是 miuix
 *     圆形背景」）。
 */
@Composable
fun SheetGlassIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    iconSize: Dp = 24.dp,
    atContentTop: Boolean? = null,
) {
    // Miuix 采样背板（弹窗底色 + 内容）。缺失时 GlassIconButton 内部退化为不透明填充色；
    // 正常路径一定有（[MgaideBlurBottomSheet] 在包住按钮的 padded 动作 lambda 里 provide）。
    val backdrop = LocalMgaideSheetBlurBackdrop.current
    // 共享层修正过的滚动进度（0 = 内容在顶部、圆底收起；1 = 内容离开顶部、圆底全显）。
    val correctedAlpha = LocalMgaideSheetTopBarAlpha.current

    // 显隐目标（三态）：调用方给了权威判断就听它的；否则听手势进度。
    // 注意：false（确认已离开顶部）直接给 1f，让圆底从第一帧就是完整正圆 —— 程序化
    // scrollToItem 打开时也立刻正确，不再停在 0 的收起态、露出非圆形的半透明残影。
    val target = when (atContentTop) {
        true -> 0f
        false -> 1f
        null -> correctedAlpha ?: 0f
    }
    val floating = target > 0.001f

    // 出现 / 消失动画全照 Melox：updateTransition + GlassMotion.topBarButtonFloat() 弹簧。
    // Melox GlassIconButton 的 alpha 由 floating 过渡的 materialProgress 驱动；这里把同一根
    // 弹簧换算成 surfaceAlpha —— 0 完全无玻璃底、1 全显，中间随弹簧平滑过渡。
    val transition = updateTransition(targetState = floating, label = "mgSheetGlassButtonFloat")
    val progress by transition.animateFloat(
        transitionSpec = { GlassMotion.topBarButtonFloat() },
        label = "mgSheetGlassButtonMaterial",
    ) { isFloating -> if (isFloating) 1f else 0f }

    GlassIconButton(
        onClick = onClick,
        modifier = modifier,
        backdrop = backdrop,
        surfaceAlpha = progress,
        shape = GlassShape(GlassTopAppBarDefaults.ButtonSize / 2),
        size = GlassTopAppBarDefaults.ButtonSize,
        material = GlassTopAppBarDefaults.buttonMaterial(),
        fill = GlassTopAppBarDefaults.buttonFill(),
        stroke = GlassTopAppBarDefaults.buttonStroke(),
        shadow = GlassShadows.Regular,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize),
            tint = MiuixTheme.colorScheme.onSurface,
        )
    }
}
