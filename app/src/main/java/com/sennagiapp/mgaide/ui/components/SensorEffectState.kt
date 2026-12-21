package com.sennagiapp.mgaide.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class SensorTilt2D(
    val pitchDeg: Float,
    val rollDeg: Float
)

/**
 * Returns a State<Float> representing the device's tilt along the X-axis (roll).
 * The value is normalized roughly to [0f, 1f] range for UI effects.
 * 0.5f represents "flat" or "center".
 * < 0.5f represents tilting left.
 * > 0.5f represents tilting right.
 */
@Composable
fun rememberSensorTiltState(): State<Float> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val predictiveBackProgress = LocalPredictiveBackProgress.current
    val enabled = predictiveBackProgress <= 0f
    
    // Initial value is 0.5f (centered)
    val tiltState = remember { mutableFloatStateOf(0.5f) }

    DisposableEffect(lifecycleOwner, context, enabled) {
        if (!enabled) return@DisposableEffect onDispose {}
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) 
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event ?: return
                
                // Simplified tilt calculation
                // We want a value that maps tilt to 0..1 range
                var tilt = 0f
                if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                    // Rotation Vector
                    // values[0] = x*sin(theta/2) -> Rotation around X axis (Pitch)
                    // values[1] = y*sin(theta/2) -> Rotation around Y axis (Roll)
                    // We want Roll (tilting left/right).
                    val axisY = event.values[1]
                    // Range is typically small for handheld.
                    // Clamp and map -0.2..0.2 to 0..1
                    tilt = ((-axisY / 0.2f) * 0.5f + 0.5f).coerceIn(0f, 1f)
                } else {
                    // Accelerometer
                    // values[0] is acceleration on X axis (m/s^2)
                    // ~9.8 when tilted 90 degrees
                    val axisX = event.values[0]
                    // Clamp and map -5..5 to 0..1
                    // When tilting left (lifting right), X gets negative gravity?
                    // Let's assume standard orientation.
                    tilt = ((-axisX / 5f) * 0.5f + 0.5f).coerceIn(0f, 1f)
                }
                
                // Apply some smoothing could be good, but for now direct mapping
                // Using a simple low-pass filter to reduce jitter
                tiltState.floatValue = tiltState.floatValue * 0.9f + tilt * 0.1f
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (sensor != null) {
                    sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
                }
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                if (sensor != null) {
                    sensorManager.unregisterListener(listener)
                }
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (sensor != null) {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    return tiltState
}

@Composable
fun rememberSensorTilt2DState(gateEnabled: Boolean = true): State<SensorTilt2D> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val predictiveBackProgress = LocalPredictiveBackProgress.current
    val enabled = gateEnabled && predictiveBackProgress <= 0f
    val tiltState = remember { mutableStateOf(SensorTilt2D(pitchDeg = 0f, rollDeg = 0f)) }

    DisposableEffect(lifecycleOwner, context, enabled) {
        if (!enabled) return@DisposableEffect onDispose {}
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event ?: return
                val maxDeg = 15f
                val (pitchDeg, rollDeg) =
                    if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        val pitch = (-orientation[1] * 57.29578f).coerceIn(-maxDeg, maxDeg)
                        val roll = (orientation[2] * 57.29578f).coerceIn(-maxDeg, maxDeg)
                        pitch to roll
                    } else {
                        val ax = event.values.getOrNull(0) ?: 0f
                        val ay = event.values.getOrNull(1) ?: 0f
                        val pitch = ((-ay / 5f) * maxDeg).coerceIn(-maxDeg, maxDeg)
                        val roll = ((-ax / 5f) * maxDeg).coerceIn(-maxDeg, maxDeg)
                        pitch to roll
                    }

                val current = tiltState.value
                val nextPitch = current.pitchDeg * 0.75f + pitchDeg * 0.25f
                val nextRoll = current.rollDeg * 0.75f + rollDeg * 0.25f
                tiltState.value = SensorTilt2D(pitchDeg = nextPitch, rollDeg = nextRoll)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (sensor != null) {
                    sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
                }
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                if (sensor != null) {
                    sensorManager.unregisterListener(listener)
                }
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (sensor != null) {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    return tiltState
}

/**
 * 工艺专用感应：只用来驱动卡面材质流光，不做卡片本体倾斜。
 * 直立时沿用 pitch/roll；接近水平（pitch/roll 趋近 0）时改用方位角——
 * 绕竖轴水平转动手机也能产生连续的流光变化，效果不会在水平状态消失。
 *
 * @param gateEnabled 外部闸门：false 时**完全不注册传感器**、返回值恒为 0，
 *   用于「页面进入动画期间卡面纯静态」。置回 true 后从 0 开始低通平滑，不会突然跳变。
 *   默认 true，其余调用点行为不变。
 */
@Composable
fun rememberSensorCraftTiltState(gateEnabled: Boolean = true): State<SensorTilt2D> {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val predictiveBackProgress = LocalPredictiveBackProgress.current
    val enabled = gateEnabled && predictiveBackProgress <= 0f
    val tiltState = remember { mutableStateOf(SensorTilt2D(pitchDeg = 0f, rollDeg = 0f)) }

    DisposableEffect(lifecycleOwner, context, enabled) {
        if (!enabled) return@DisposableEffect onDispose {}
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event ?: return
                val maxDeg = 15f
                val (pitchDeg, rollDeg) =
                    if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        SensorManager.getOrientation(rotationMatrix, orientation)
                        val pitch = (-orientation[1] * 57.29578f).coerceIn(-maxDeg, maxDeg)
                        val roll = (orientation[2] * 57.29578f).coerceIn(-maxDeg, maxDeg)
                        // flatness=1 表示完全水平，此时方位角（水平转手机）全额折算成虚拟 pitch/roll
                        val flatness = (1f - hypot(pitch, roll) / maxDeg).coerceIn(0f, 1f)
                        val azimuthRad = Math.toRadians(orientation[0] * 57.29578f.toDouble())
                        val flatPitch = cos(azimuthRad).toFloat() * 9f * flatness
                        val flatRoll = sin(azimuthRad).toFloat() * 9f * flatness
                        (pitch + flatPitch).coerceIn(-maxDeg, maxDeg) to
                            (roll + flatRoll).coerceIn(-maxDeg, maxDeg)
                    } else {
                        val ax = event.values.getOrNull(0) ?: 0f
                        val ay = event.values.getOrNull(1) ?: 0f
                        val pitch = ((-ay / 5f) * maxDeg).coerceIn(-maxDeg, maxDeg)
                        val roll = ((-ax / 5f) * maxDeg).coerceIn(-maxDeg, maxDeg)
                        pitch to roll
                    }

                val current = tiltState.value
                val nextPitch = current.pitchDeg * 0.75f + pitchDeg * 0.25f
                val nextRoll = current.rollDeg * 0.75f + rollDeg * 0.25f
                tiltState.value = SensorTilt2D(pitchDeg = nextPitch, rollDeg = nextRoll)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (sensor != null) {
                    sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
                }
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                if (sensor != null) {
                    sensorManager.unregisterListener(listener)
                }
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (sensor != null) {
                sensorManager.unregisterListener(listener)
            }
        }
    }

    return tiltState
}
