package com.sennagiapp.mgaide.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.ui.graphics.graphicsLayer
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 市场同款「单表面变形」下载按钮（资源市场详情页 / 更新页共用）：
 * - 常态：胶囊按钮，文案随状态变化（下载/安装/更新/打开）
 * - 下载中：宽度收窄成正圆，底色透明 + 进度环 + 中心小方块（点击取消）
 * - 下载完成：圆圈沿变形动画涨回胶囊并显示目标文案，形状全程连续无跳变
 */
@Composable
internal fun MorphActionButton(
    label: String,
    downloading: Boolean,
    progress: Float,
    onCancelDownload: () -> Unit,
    onClick: () -> Unit
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontSize = 14.sp, lineHeight = 16.sp)
    val idleWidth = remember(label, density.fontScale) {
        with(density) {
            textMeasurer
                .measure(AnnotatedString(label), style = labelStyle, maxLines = 1)
                .size
                .width
                .toDp() + 32.dp
        }
    }
    // 一体变形表面：同一个 Box 同时驱动宽度、底色与内容透明度，36dp 时恰为正圆
    val width by animateDpAsState(
        targetValue = if (downloading) 36.dp else idleWidth,
        animationSpec = tween(200),
        label = "morphActionWidth"
    )
    val surfaceColor by animateColorAsState(
        targetValue = if (downloading) Color.Transparent else MiuixTheme.colorScheme.primary,
        animationSpec = tween(200),
        label = "morphActionColor"
    )
    val morphT by animateFloatAsState(
        targetValue = if (downloading) 1f else 0f,
        animationSpec = tween(200),
        label = "morphActionContent"
    )

    Box(
        modifier = Modifier
            .width(width)
            .height(36.dp)
            .clip(CircleShape)
            .background(surfaceColor)
            .clickable(enabled = !downloading) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            lineHeight = 16.sp,
            color = MiuixTheme.colorScheme.onPrimary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .wrapContentSize(Alignment.Center, unbounded = true)
                .graphicsLayer { alpha = 1f - morphT }
        )
        if (morphT > 0f) {
            Box(
                modifier = Modifier.graphicsLayer { alpha = morphT },
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.size(36.dp),
                    color = MiuixTheme.colorScheme.primary,
                    strokeWidth = 2.dp,
                    trackColor = MiuixTheme.colorScheme.secondaryContainer,
                    // M3 1.4 默认在轨道与进度弧之间留 4dp 缺口（观感"断开"），归零保持圆环连贯
                    gapSize = 0.dp,
                )
                // 中心小方块（应用商店下载标记）：点击取消下载
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(MiuixTheme.colorScheme.primary)
                        .clickable { onCancelDownload() }
                )
            }
        }
    }
}
