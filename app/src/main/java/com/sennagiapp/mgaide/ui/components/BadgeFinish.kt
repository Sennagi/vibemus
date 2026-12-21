package com.sennagiapp.mgaide.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.draw.drawWithCache
import com.sennagiapp.mgaide.data.model.craftToFinishId
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun BadgeBaseBackground(
    style: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = listOf(Color(0xFF111827), Color(0xFF1F2937)),
                start = Offset(0f, Float.POSITIVE_INFINITY),
                end = Offset(Float.POSITIVE_INFINITY, 0f)
            )
        )
    )
}

@Composable
fun BadgeFinishOverlay(
    finishId: String?,
    modifier: Modifier = Modifier,
    tiltXDeg: Float? = null,
    tiltYDeg: Float? = null
) {
    val id = craftToFinishId(finishId)
    if (id.isNullOrBlank()) return

    val sensor by rememberSensorTilt2DState()
    val rawPitchDeg = tiltXDeg ?: sensor.pitchDeg
    val rawRollDeg = tiltYDeg ?: sensor.rollDeg
    val quant = 0.4f
    val dead = 0.6f
    val pitchDeg = ((rawPitchDeg / quant).roundToInt() * quant).let { if (kotlin.math.abs(it) < dead) 0f else it }
    val rollDeg = ((rawRollDeg / quant).roundToInt() * quant).let { if (kotlin.math.abs(it) < dead) 0f else it }
    
    when (id) {
        "glossy", "glossy_v1" -> GlossyOverlay(modifier = modifier, pitchDeg = pitchDeg, rollDeg = rollDeg)
        "holo", "holo_v1" -> HoloOverlay(modifier = modifier, pitchDeg = pitchDeg, rollDeg = rollDeg)
        "silver", "silver_v1" -> SilverOverlay(modifier = modifier, pitchDeg = pitchDeg, rollDeg = rollDeg)
        "laser_plain", "laser_plain_v1" -> LaserPlainOverlay(modifier = modifier, pitchDeg = pitchDeg, rollDeg = rollDeg)
        "fine_glitter", "fine_glitter_v1" -> FineGlitterOverlay(modifier = modifier, pitchDeg = pitchDeg, rollDeg = rollDeg)
        "brushed_silver", "brushed_silver_v1" -> BrushedSilverOverlay(modifier = modifier, pitchDeg = pitchDeg, rollDeg = rollDeg)
        "glass_glitter", "glass_glitter_v1" -> GlassGlitterOverlay(modifier = modifier, pitchDeg = pitchDeg, rollDeg = rollDeg)
        else -> Unit
    }
}

@Composable
fun FinishIdForStyle(style: Int, manifestFinish: String?): String? {
    val fromManifest = craftToFinishId(manifestFinish)
    if (!fromManifest.isNullOrBlank()) return fromManifest
    return null
}

private data class ReflectionBand(
    val bandX: Float,
    val bandY: Float,
    val mag: Float
)

private fun androidx.compose.ui.graphics.drawscope.DrawScope.computeSilverReflectionBand(
    pitchDeg: Float,
    rollDeg: Float
): ReflectionBand {
    val w = size.width
    val mag = (hypot(pitchDeg, rollDeg) / 15f).coerceIn(0f, 1f)
    val x = (rollDeg / 15f) * (w * 1.0f) - w * 0.5f
    val bandX = (x + w * 0.45f) / w
    val bandY = (0.5f + (pitchDeg / 15f) * 0.20f).coerceIn(0f, 1f)
    return ReflectionBand(bandX = bandX, bandY = bandY, mag = mag)
}

@Composable
private fun GlossyOverlay(
    modifier: Modifier = Modifier,
    pitchDeg: Float,
    rollDeg: Float
) {
    Canvas(modifier = modifier) {
        val mag = (hypot(pitchDeg, rollDeg) / 15f).coerceIn(0f, 1f)
        if (mag <= 0f) return@Canvas
        drawRect(color = Color.White.copy(alpha = 0.06f * mag), blendMode = BlendMode.Screen)
    }
}

@Composable
private fun HoloOverlay(
    modifier: Modifier = Modifier,
    pitchDeg: Float,
    rollDeg: Float
) {
    val colors = remember {
        listOf(
            Color(0xFFFF5AF7),
            Color(0xFF55F7FF),
            Color(0xFF8BFF5A),
            Color(0xFFFFD35A),
            Color(0xFFFF5AF7)
        )
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val mag = (hypot(pitchDeg, rollDeg) / 15f).coerceIn(0f, 1f)
        val x = (rollDeg / 15f) * (w * 0.9f) - w * 0.45f
        val y = (pitchDeg / 15f) * (h * 0.35f)
        val shimmer = (0.25f + 0.75f * mag).coerceIn(0f, 1f)
        val brush = Brush.linearGradient(
            colors = colors.map { it.copy(alpha = 0.16f + 0.18f * shimmer) },
            start = Offset(x, 0f) + Offset(0f, y),
            end = Offset(x + w, h) + Offset(0f, y)
        )
        drawRect(brush = brush, blendMode = BlendMode.ColorDodge)
    }
}

@Composable
private fun LaserPlainOverlay(
    modifier: Modifier = Modifier,
    pitchDeg: Float,
    rollDeg: Float
) {
    val colors = remember {
        listOf(
            Color(0xFFFF5AF7),
            Color(0xFF55F7FF),
            Color(0xFF8BFF5A),
            Color(0xFFFFD35A),
            Color(0xFFFF5AF7)
        )
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val mag = (hypot(pitchDeg, rollDeg) / 15f).coerceIn(0f, 1f)
        val x = (rollDeg / 15f) * (w * 0.8f) - w * 0.4f
        val y = (pitchDeg / 15f) * (h * 0.25f)
        val shimmer = (0.15f + 0.65f * mag).coerceIn(0f, 1f)
        val brush = Brush.linearGradient(
            colors = colors.map { it.copy(alpha = 0.10f + 0.14f * shimmer) },
            start = Offset(x, 0f) + Offset(0f, y),
            end = Offset(x + w, h) + Offset(0f, y)
        )
        drawRect(brush = brush, blendMode = BlendMode.ColorDodge)
        drawRect(color = Color.White.copy(alpha = 0.03f + 0.04f * shimmer), blendMode = BlendMode.Screen)
    }
}

@Composable
private fun SilverOverlay(
    modifier: Modifier = Modifier,
    pitchDeg: Float,
    rollDeg: Float
) {
    val seedBase = remember { 20260308 }
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val area = w * h
            val sizeScale = (min(w, h) / 560f).coerceIn(0.7f, 1.35f)
            val count = (area * 0.0010f).toInt().coerceIn(900, 3200)
            val rnd = Random(seedBase + count)
            val u = FloatArray(count)
            val v = FloatArray(count)
            val s = FloatArray(count)
            for (i in 0 until count) {
                u[i] = rnd.nextFloat()
                v[i] = rnd.nextFloat()
                s[i] = rnd.nextFloat()
            }
            onDrawBehind {
                val mag = (hypot(pitchDeg, rollDeg) / 15f).coerceIn(0f, 1f)
                val alphaBase = (0.03f + 0.10f * mag).coerceIn(0.03f, 0.16f)
                for (i in 0 until count) {
                    val alpha = (alphaBase * (0.6f + 0.8f * s[i])).coerceIn(0f, 0.22f)
                    val r = (0.45f + 0.85f * s[i]) * sizeScale
                    drawCircle(
                        color = Color.White.copy(alpha = alpha),
                        radius = r,
                        center = Offset(u[i] * w, v[i] * h),
                        blendMode = BlendMode.Screen
                    )
                }
            }
        }
    )
}

@Composable
private fun FineGlitterOverlay(
    modifier: Modifier = Modifier,
    pitchDeg: Float,
    rollDeg: Float
) {
    val seedBase = remember { 20260306 }
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val area = w * h
            val targetCount = (area * 0.0016f).toInt().coerceIn(700, 2600)
            val rnd = Random(seedBase + targetCount)
            val u = FloatArray(targetCount)
            val v = FloatArray(targetCount)
            val a = FloatArray(targetCount)
            val s = FloatArray(targetCount)
            val cosA = FloatArray(targetCount)
            val sinA = FloatArray(targetCount)
            for (i in 0 until targetCount) {
                u[i] = rnd.nextFloat()
                v[i] = rnd.nextFloat()
                val ang = rnd.nextFloat() * (2f * PI).toFloat()
                a[i] = ang
                s[i] = rnd.nextFloat()
                cosA[i] = cos(ang.toDouble()).toFloat()
                sinA[i] = sin(ang.toDouble()).toFloat()
            }

            onDrawBehind {
                val mag = (hypot(pitchDeg, rollDeg) / 15f).coerceIn(0f, 1f)
                if (mag <= 0f) return@onDrawBehind

                val sizeScale = (min(w, h) / 560f).coerceIn(0.7f, 1.35f)
                val visibleBoost = 3f
                val angle = atan2(pitchDeg, rollDeg)
                val cosAngle = cos(angle.toDouble()).toFloat()
                val sinAngle = sin(angle.toDouble()).toFloat()
                val reflection = computeSilverReflectionBand(pitchDeg = pitchDeg, rollDeg = rollDeg)
                val bandX = reflection.bandX
                val bandY = reflection.bandY
                val bandShift = (rollDeg / 15f) * 0.9f + (pitchDeg / 15f) * 0.55f
                val magFactor = 0.35f + 0.65f * mag
                for (i in 0 until targetCount) {
                    val du = (u[i] - bandX)
                    val dv = (v[i] - bandY)
                    val band = (1f - (du * du * 18f + dv * dv * 22f)).coerceIn(0f, 1f)
                    if (band <= 0f && mag < 0.1f) continue

                    val align = cosAngle * cosA[i] + sinAngle * sinA[i]
                    val base = (align - 0.35f).coerceIn(0f, 1f)
                    val flicker = (sin((s[i] * 19.7f + bandShift * 7.2f).toDouble()) * 0.5 + 0.5).toFloat()
                    val intensity = (base * base) * (0.30f + 0.70f * flicker) * (0.30f + 0.70f * band) * magFactor
                    val isFlash = intensity >= 0.035f
                    val alphaRaw =
                        if (isFlash) {
                            (0.22f + 0.95f * intensity)
                        } else {
                            val faint = (0.050f + 0.140f * band) * (0.50f + 0.50f * mag)
                            faint
                        }
                    val alpha = (alphaRaw * visibleBoost).coerceIn(0f, 1f)
                    if (alpha <= 0.012f) continue
                    val r = (0.95f + 1.60f * s[i]) * (0.95f + 1.10f * intensity) * sizeScale
                    drawCircle(
                        color = Color.White.copy(alpha = alpha),
                        radius = r,
                        center = Offset(u[i] * w, v[i] * h),
                        blendMode = BlendMode.Screen
                    )
                    if (isFlash) {
                        val coreAlpha = (alpha * 0.9f).coerceIn(0f, 1f)
                        val coreR = r * 0.38f
                        drawCircle(
                            color = Color.White.copy(alpha = coreAlpha),
                            radius = coreR,
                            center = Offset(u[i] * w, v[i] * h),
                            blendMode = BlendMode.ColorDodge
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun BrushedSilverOverlay(
    modifier: Modifier = Modifier,
    pitchDeg: Float,
    rollDeg: Float
) {
    val seedBase = remember { 123 }
    val shimmerTransition = rememberInfiniteTransition(label = "brushedSilverShimmer")
    val shimmerPhase by shimmerTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing)
        ),
        label = "brushedSilverPhase"
    )
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val sizeScale = (min(w, h) / 560f).coerceIn(0.7f, 1.35f)
            
            // 只生成竖向拉丝纹路
            val lineCount = (w / 4f).toInt().coerceIn(160, 480)
            val rnd = Random(seedBase + lineCount)
            val lines = Array(lineCount) {
                BrushLineData(
                    pos = rnd.nextFloat(),
                    thickness = 0.5f + rnd.nextFloat() * 0.8f,
                    brightness = 0.3f + rnd.nextFloat() * 0.7f,
                    phase = rnd.nextFloat(),
                    sparkle = rnd.nextFloat(),
                    speed = 0.6f + rnd.nextFloat() * 1.8f
                )
            }
            
            onDrawBehind {
                val mag = (hypot(pitchDeg, rollDeg) / 15f).coerceIn(0f, 1f)
                val angle = atan2(pitchDeg, rollDeg)
                
                // 根据水平倾斜角度计算可见度
                // 左右倾斜时纹路更明显
                val rollVisibility = (abs(rollDeg) / 15f).coerceIn(0f, 1f)
                val visibility = mag * (0.5f + 0.5f * rollVisibility)
                val bandCenter = (0.5f + (rollDeg / 15f) * 0.35f + (pitchDeg / 15f) * 0.15f +
                    sin((shimmerPhase * 0.6f).toDouble()).toFloat() * 0.08f).coerceIn(0f, 1f)
                
                for (line in lines) {
                    // 让每一列有不同节奏的闪动（类似细闪的微闪），受重力感应影响
                    val timeShift = shimmerPhase * line.speed
                    val perColumnPhase = line.phase * (8.5f + line.sparkle * 6.5f)
                    val shimmer = (sin((timeShift + perColumnPhase + angle * 3.6f + mag * 5.1f).toDouble()) * 0.5 + 0.5).toFloat()
                    
                    // 根据位置计算条纹的相对亮度变化（模拟光线扫过效果）
                    val posX = line.pos
                    val lightBand = (sin((posX * 12.5f - rollDeg * 0.3f + pitchDeg * 0.2f)) * 0.5 + 0.5).toFloat()
                    val band = (1f - ((posX - bandCenter) * (posX - bandCenter) * 18f)).coerceIn(0f, 1f)
                    
                    val sparkleGain = 0.35f + 0.65f * line.sparkle
                    val flickerBoost = 0.45f + 0.55f * shimmer
                    val base = 0.02f + 0.05f * line.brightness
                    val shimmerSpark = (shimmer * shimmer) * (0.25f + 0.75f * sparkleGain)
                    val micro = shimmerSpark * shimmer * 0.35f
                    val alpha = (base +
                        0.12f * visibility * line.brightness * (0.45f + 0.55f * lightBand) * (0.45f + 0.55f * band) +
                        0.10f * visibility * shimmerSpark * (0.5f + 0.5f * band) +
                        0.08f * micro * (0.4f + 0.6f * band) * flickerBoost)
                        .coerceIn(0f, 0.35f)
                    
                    if (alpha < 0.015f) continue
                    
                    val x = line.pos * w
                    val strokeWidth = line.thickness * sizeScale
                    
                    drawLine(
                        color = Color.White.copy(alpha = alpha),
                        start = Offset(x, 0f),
                        end = Offset(x, h),
                        strokeWidth = strokeWidth,
                        blendMode = BlendMode.Screen
                    )
                }
            }
        }
    )
}

private data class BrushLineData(
    val pos: Float,
    val thickness: Float,
    val brightness: Float,
    val phase: Float,
    val sparkle: Float,
    val speed: Float
)

@Composable
private fun GlassGlitterOverlay(
    modifier: Modifier = Modifier,
    pitchDeg: Float,
    rollDeg: Float
) {
    val seedBase = remember { 789 }
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val area = w * h
            val sizeScale = (min(w, h) / 560f).coerceIn(0.7f, 1.35f)
            val count = (area * 0.00220f).toInt().coerceIn(260, 2200)
            val rnd = Random(seedBase + count)
            val shards = ArrayList<ShardData>(count)
            for (i in 0 until count) {
                val u = rnd.nextFloat()
                val v = rnd.nextFloat()
                val seed = rnd.nextFloat()
                val rot = rnd.nextFloat() * 360f
                val s = (12f + rnd.nextFloat() * 30f) * sizeScale
                val aspect = 0.55f + rnd.nextFloat() * 0.95f
                shards.add(ShardData(u, v, seed, rot, s, aspect))
            }
            val path = Path()
            onDrawBehind {
                val angle = atan2(pitchDeg, rollDeg)
                val reflection = computeSilverReflectionBand(pitchDeg = pitchDeg, rollDeg = rollDeg)
                val mag = reflection.mag
                val bandShift = (rollDeg / 15f) * 0.95f + (pitchDeg / 15f) * 0.60f
                for (shard in shards) {
                    val align = cos((angle - shard.seed * (2f * PI).toFloat()).toDouble()).toFloat()
                    val base = (align - 0.45f).coerceIn(0f, 1f)
                    val flicker = (sin((shard.seed * 9.7f + bandShift * 5.6f).toDouble()) * 0.5 + 0.5).toFloat()
                    val intensity = (base * base) * (0.30f + 0.70f * flicker) * (0.35f + 0.65f * mag)
                    val cx = shard.u * w
                    val cy = shard.v * h
                    val hue = (shard.seed * 360f + (rollDeg / 15f) * 160f + (pitchDeg / 15f) * 90f) % 360f
                    val color = hsvToColor(hue, 0.68f + 0.28f * intensity, 0.64f + 0.46f * intensity)
                    val alpha =
                        if (intensity > 0.045f) {
                            (0.14f + 0.70f * intensity).coerceIn(0f, 0.85f)
                        } else {
                            val faint = (0.026f + 0.050f * mag)
                            faint.coerceIn(0f, 0.10f)
                        }
                    if (alpha <= 0.01f) continue

                    path.reset()
                    val halfSize = shard.size / 2
                    val width = shard.size * shard.aspect
                    path.moveTo(0f, -halfSize)
                    path.lineTo(width / 2, halfSize)
                    path.lineTo(-width / 2, halfSize)
                    path.close()

                    withTransform({
                        translate(cx, cy)
                        rotate(shard.rot)
                    }) {
                        drawPath(path, color.copy(alpha = alpha), blendMode = BlendMode.ColorDodge)
                    }
                }
            }
        }
    )
}

// Helper to create Color from HSV (simple approximation or using Android API)
private fun hsvToColor(hue: Float, saturation: Float, value: Float): Color {
    val h = (hue % 360).toInt()
    val c = value * saturation
    val x = c * (1 - kotlin.math.abs((h / 60.0) % 2 - 1)).toFloat()
    val m = value - c
    
    val (r, g, b) = when (h / 60) {
        0 -> Triple(c, x, 0f)
        1 -> Triple(x, c, 0f)
        2 -> Triple(0f, c, x)
        3 -> Triple(0f, x, c)
        4 -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    
    return Color(r + m, g + m, b + m)
}

private data class ShardData(val u: Float, val v: Float, val seed: Float, val rot: Float, val size: Float, val aspect: Float)
