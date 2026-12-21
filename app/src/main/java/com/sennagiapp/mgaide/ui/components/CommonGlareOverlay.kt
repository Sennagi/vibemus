package com.sennagiapp.mgaide.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Composable
fun CommonGlareOverlay(
    modifier: Modifier = Modifier,
    tiltXDeg: Float? = null,
    tiltYDeg: Float? = null
) {
    val density = LocalDensity.current
    // 外部已给全 tiltX/tiltY 时（例如卡面预览在页面进入动画期间被冻结为 0），
    // 光晕位置完全由传入值决定，不必再注册第二份传感器做无意义的高频重组。
    val sensor by rememberSensorTilt2DState(
        gateEnabled = tiltXDeg == null || tiltYDeg == null
    )
    val quant = 0.4f
    val dead = 0.6f
    val rawX = tiltXDeg ?: sensor.pitchDeg
    val rawY = tiltYDeg ?: sensor.rollDeg
    val xDeg = ((rawX / quant).roundToInt() * quant).let { if (kotlin.math.abs(it) < dead) 0f else it }
    val yDeg = ((rawY / quant).roundToInt() * quant).let { if (kotlin.math.abs(it) < dead) 0f else it }
    val glareOffset = with(density) {
        val d = 80.dp.toPx()
        Offset(
            x = (yDeg / 15f) * d,
            y = (xDeg / 15f) * d
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.0f),
                        Color.White.copy(alpha = 0.18f),
                        Color.White.copy(alpha = 0.0f),
                        Color.Transparent
                    ),
                    start = Offset(0f, 0f) + glareOffset,
                    end = Offset(260f, 260f) + glareOffset
                )
            )
    )
}
