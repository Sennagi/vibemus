package com.sennagiapp.mgaide.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import com.sennagiapp.mgaide.ui.components.bg.BgEffectConfig
import com.sennagiapp.mgaide.ui.components.bg.BgEffectPainter
import com.sennagiapp.mgaide.ui.components.bg.bgEffectDraw
import com.sennagiapp.mgaide.ui.theme.rememberEffectiveDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import kotlin.math.floor

/**
 * 取色流光背景（播放界面）。
 *
 * 引擎为 MGAide 自研（AGSL，见 ui/components/bg/BgEffectShader.kt）：按
 * Apple Music 流光的观感原理实现 —— 大半径高斯色团无限柔和融合、低频噪声
 * 域扭曲使色团互相熔化、宽高比校正坐标（横屏大屏不拉伸、无取景边缘）、
 * 覆盖度透明度、噪声场饱和/亮度调制与抖动去色带；绘制管线（RuntimeShader/
 * painter/modifier 结构）沿用 miuix BgEffect 的组织方式，颜色轮转插值
 * （colors1→colors2→colors3 spring 迁移）与专辑取色能力保留。
 *
 * 底色为取色纵向渐变（不掺纯黑），流光色团以较高不透明度叠在其上；
 * API 33 以下退化为同一取色渐变。
 * 深色模式跟随应用主题；专辑取色按主题各取一套（浅色取亮调 swatch，
 * 深色取 DarkVibrant/DarkMuted 深色 swatch）。
 */

private val FallbackFlowColors = listOf(
    Color(0xFFC98BA6), Color(0xFF9E8AC9), Color(0xFF8FB8D9), Color(0xFFD9A08C)
)

/** 深色模式无取色时的默认色团（同一组色相的深色套装，非运行时压暗） */
private val FallbackFlowColorsDark = listOf(
    Color(0xFF8C4A6B), Color(0xFF6B54A0), Color(0xFF4E7CA6), Color(0xFFA6714E)
)

/** 跨组合重建延续的颜色轮转进度（旋转等重挂载后配色不跳回初始阶段） */
@Volatile
private var LastFlowingColorStage: Float = 0f

@Composable
fun FlowingBackground(
    colors: List<Color>,
    modifier: Modifier = Modifier,
    // 冻结（编辑模式）：色团漂移与颜色轮转全部静止，画面定格
    playing: Boolean = true,
    // 明暗档位（2026-10-30 用户反馈「长按编辑里的深浅模式切换要把播放界面的背景也改了」）：
    // 播放界面有自己的一档局部深浅模式（跟随/浅色/深色），必须由调用方传进来 ——
    // 原先这里硬读全局 rememberEffectiveDarkTheme()，播放页选「浅色」而全局是深色时，
    // 色团仍按深色档调味（饱和度拉高、明度压到 0.32~0.65），背景怎么切都不亮。
    // 传 null 时退回旧口径（跟随全局主题），其它调用点行为不变。
    isDark: Boolean? = null,
) {
    // 深色模式：优先取调用方传入的播放页明暗，未指定时跟随应用主题（AppThemeMode + 跟随系统）
    val isDark = isDark ?: rememberEffectiveDarkTheme()
    // 设备形态：screenWidthDp >= 600 视为 PAD（影响色彩轮转周期等参数）
    val isTablet = LocalConfiguration.current.screenWidthDp >= 600

    val rawColors = remember(colors, isDark) {
        val fallback = if (isDark) FallbackFlowColorsDark else FallbackFlowColors
        val raw = colors.filter { it != Color.Unspecified }.take(4)
        if (raw.isEmpty()) fallback else raw + List(4 - raw.size) { raw.last() }
    }
    // 取色已按主题各取一套（浅色亮调 / 深色 Dark swatch），底色直接沿用（miuix 时代同款）。
    // 深色档再把底色整体抬一档（2026-10-30 用户口径「太阴暗」）：色团交汇/边缘仍有约三成
    // 底色透出来，而底色本身是 0.26~0.57 的深调，不抬的话整块画面还是发闷。
    // 往白里混 12% —— 暗部依旧有层次，但不至于糊成一片黑。浅色档不动（本来就是亮底）。
    val baseColors = if (isDark) rawColors.map { lerp(it, Color.White, 0.12f) } else rawColors

    val shaderSupported = remember { isRuntimeShaderSupported() }

    if (!shaderSupported) {
        // 低版本回退：取色纵向渐变
        Box(
            modifier = modifier.drawBehind {
                drawRect(Brush.verticalGradient(baseColors))
            }
        )
        return
    }

    val painter = remember { BgEffectPainter() }
    val config = remember(colors, isDark, isTablet) { BgEffectConfig.fromPalette(colors, isDark, isTablet) }

    // 与 miuix 原版一致：每 colorInterpPeriod×500ms 用 spring 把颜色在
    // colors1→colors2→colors3 三组间轮转插值，色相在色团间缓慢迁移
    val colorStage = remember { Animatable(LastFlowingColorStage) }
    LaunchedEffect(config, playing) {
        if (!playing) return@LaunchedEffect
        try {
            var targetStage = floor(colorStage.value) + 1f
            while (isActive) {
                delay((config.colorInterpPeriod * 500).toLong())
                colorStage.animateTo(
                    targetValue = targetStage,
                    animationSpec = spring(dampingRatio = 0.9f, stiffness = 35f),
                )
                targetStage += 1f
            }
        } finally {
            // 组合销毁/重启时记录当前轮转进度，供下次挂载无缝接续
            LastFlowingColorStage = colorStage.value
        }
    }

    Box(
        modifier = modifier
            // 流光绘制节点每帧 invalidateDraw()，必须给它一个独立 RenderNode：
            // 否则绘制失效会一路冒泡到播放页绘制树根，整页（专辑图/控件/文字）
            // 每帧被重放一遍绘制命令，专辑图的缩放/切歌动画随之掉帧。
            // 加 layer 后每帧只重绘这一层 —— 它本身就是全屏 shader 输出，
            // 该层每帧重绘是必需的、成本恒定的。
            .graphicsLayer()
            // 先铺取色渐变底（取代纯黑，避免整体发黑），流光色团再叠加其上
            .drawBehind {
                drawRect(Brush.verticalGradient(baseColors))
            }
            .bgEffectDraw(
                painter = painter,
                preset = config,
                surface = Color.Transparent,
                playing = playing,
                colorStage = { colorStage.value },
                alpha = { 1f },
            )
    )
}
