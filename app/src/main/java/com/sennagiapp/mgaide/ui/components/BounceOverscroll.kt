package com.sennagiapp.mgaide.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

private fun rubberBand(distance: Float, dimension: Float, constant: Float = 0.55f): Float {
    val x = abs(distance)
    if (x <= 0f) return 0f
    val d = dimension.coerceAtLeast(1f)
    val result = (x * d * constant) / (d + constant * x)
    return sign(distance) * result
}

@Composable
fun rememberBounceOverscroll(orientation: Orientation = Orientation.Vertical): Modifier {
    val scope = rememberCoroutineScope()
    val overscrollRaw = remember { Animatable(0f) }
    var lengthPx by remember { mutableStateOf(1f) }
    var snapJob by remember { mutableStateOf<Job?>(null) }

    fun axis(offset: Offset): Float {
        return if (orientation == Orientation.Vertical) offset.y else offset.x
    }

    fun axisVelocity(velocity: Velocity): Float {
        return if (orientation == Orientation.Vertical) velocity.y else velocity.x
    }

    fun axisOffset(value: Float): Offset {
        return if (orientation == Orientation.Vertical) Offset(0f, value) else Offset(value, 0f)
    }

    fun axisSizePx(width: Int, height: Int): Float {
        return if (orientation == Orientation.Vertical) height.toFloat() else width.toFloat()
    }

    fun snapTo(value: Float) {
        snapJob?.cancel()
        snapJob = scope.launch { overscrollRaw.snapTo(value) }
    }

    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                val current = overscrollRaw.value
                if (abs(current) <= 0.5f) return Offset.Zero

                val delta = axis(available)
                val next = current + delta
                val currentSign = sign(current)
                val nextSign = sign(next)

                if (currentSign != 0f && nextSign != 0f && currentSign != nextSign) {
                    snapTo(0f)
                    return axisOffset(-current)
                }

                snapTo(next)
                return available
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                val delta = axis(available)
                if (abs(delta) <= 0.5f) return Offset.Zero

                val previous = overscrollRaw.value
                val newValue = previous + delta
                val target =
                    when {
                        previous > 0f -> newValue.coerceAtLeast(0f)
                        previous < 0f -> newValue.coerceAtMost(0f)
                        else -> newValue
                    }
                snapTo(target)
                return available
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val current = overscrollRaw.value
                if (abs(current) <= 0.5f) return Velocity.Zero
                snapJob?.cancel()
                overscrollRaw.animateTo(
                    targetValue = 0f,
                    initialVelocity = axisVelocity(available),
                    animationSpec = spring(stiffness = Spring.StiffnessLow)
                )
                return available
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val v = axisVelocity(available)
                if (abs(v) <= 0.5f) return Velocity.Zero
                snapJob?.cancel()
                overscrollRaw.animateTo(
                    targetValue = 0f,
                    initialVelocity = v,
                    animationSpec = spring(stiffness = Spring.StiffnessLow)
                )
                return available
            }
        }
    }

    return Modifier
        .onSizeChanged { size -> lengthPx = axisSizePx(size.width, size.height).coerceAtLeast(1f) }
        .nestedScroll(connection)
        .drawWithContent {
            val d = rubberBand(overscrollRaw.value, lengthPx)
            clipRect {
                if (orientation == Orientation.Vertical) {
                    translate(top = d) { this@drawWithContent.drawContent() }
                } else {
                    translate(left = d) { this@drawWithContent.drawContent() }
                }
            }
        }
}

@Composable
fun Modifier.bounceOverscroll(orientation: Orientation = Orientation.Vertical): Modifier {
    return this.then(rememberBounceOverscroll(orientation))
}
