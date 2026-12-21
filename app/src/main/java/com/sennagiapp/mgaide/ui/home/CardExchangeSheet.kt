package com.sennagiapp.mgaide.ui.home

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import com.sennagiapp.mgaide.ui.components.SheetGlassIconButton
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.kyant.backdrop.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.consumeAllChanges
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.ui.mine.IdentityCard
import com.sennagiapp.mgaide.ui.mine.identityCardScaledShape
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.sennagiapp.mgaide.ui.i18n.tr

@Composable
fun CardExchangeSheet(
    card: IdentityCard,
    backdrop: LayerBackdrop? = null,
    onDismissRequest: () -> Unit,
    onExchangeClick: () -> Unit
) {
    val latestOnExchangeClick by rememberUpdatedState(onExchangeClick)
    val context = LocalContext.current
    var hasClicked by remember { mutableStateOf(false) }

    var showSheet by remember { mutableStateOf(true) }
    var pendingAction by remember { mutableStateOf<() -> Unit>(onDismissRequest) }

    // 等退出动画（400ms）播完后再执行外层动作，与原 WindowBottomSheet.onDismissFinished 语义一致
    LaunchedEffect(showSheet) {
        if (!showSheet) {
            delay(400)
            pendingAction()
        }
    }

    MgaideBlurBottomSheet(
        show = showSheet,
        title = tr("收到名片", ja = "名刺を受け取りました", en = "Card received", hk = "收到名片"),
        onDismissRequest = {
            pendingAction = onDismissRequest
            showSheet = false
        },
        startAction = {
            SheetGlassIconButton(
                onClick = {
                    pendingAction = onDismissRequest
                    showSheet = false
                },
                icon = MgaideIcons.Close,
                contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = tr("确认保存到交换记录？", ja = "交換記録に保存しますか？", en = "Save to exchange history?", hk = "確認儲存到交換記錄？"),
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(32.dp))

            val density = LocalDensity.current.density

            var spinCompleted by remember { mutableStateOf(false) }
            val spinAnim = remember { Animatable(0f) }
            val alphaAnim = remember { Animatable(0f) }
            val scaleAnim = remember { Animatable(0.85f) }
            var assetsReady by remember(card.id) { mutableStateOf(false) }

            LaunchedEffect(card.id) {
                alphaAnim.snapTo(0f)
                spinCompleted = false
                spinAnim.snapTo(0f)
                scaleAnim.snapTo(0.85f)
                snapshotFlow { assetsReady }.filter { it }.first()
                launch {
                    alphaAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    scaleAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                    )
                }
                spinAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing)
                )
                spinCompleted = true
            }

            val baseRotationY = spinAnim.value * 720f
            val scale = scaleAnim.value
            val alpha = alphaAnim.value

            val (tiltX, tiltY, touchModifier) = rememberCardTiltState(
                enabled = spinCompleted,
                context = context
            )

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.81f)
                        .aspectRatio(1.6f)
                        .alpha(alpha)
                        .graphicsLayer {
                            rotationX = if (spinCompleted) tiltX else 0f
                            rotationY = baseRotationY + if (spinCompleted) tiltY else 0f
                            scaleX = scale
                            scaleY = scale
                            cameraDistance = 12f * density
                        }
                        .then(touchModifier)
                ) {
                    IdentityCard(
                        name = card.name,
                        uid = card.id,
                        avatarUrl = card.avatar,
                        style = card.cardStyle ?: 0,
                        webCardId = card.webCardId,
                        backgroundGradient = card.backgroundGradient,
                        backgroundImageUrl = card.backgroundImageUrl,
                        modifier = Modifier.fillMaxSize(),
                        enableGlare = false,
                        enableCraft = true,
                        tiltXDeg = tiltX,
                        tiltYDeg = tiltY,
                        onAssetsReadyChanged = { assetsReady = it }
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = {
                    if (!hasClicked) {
                        hasClicked = true
                        pendingAction = { latestOnExchangeClick() }
                        showSheet = false
                    }
                },
                enabled = !hasClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    color = MaterialTheme.colorScheme.primary,
                    disabledColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                cornerRadius = 16.dp
            ) {
                Text(
                    text = if (hasClicked) tr("保存中...", ja = "保存中...", en = "Saving...", hk = "儲存緊...") else tr("确认交换", ja = "交換する", en = "Confirm exchange", hk = "確認交換"),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (hasClicked)
                        MaterialTheme.colorScheme.onSurfaceVariant
                    else
                        MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@Composable
private fun rememberCardTiltState(
    enabled: Boolean,
    context: Context
): Triple<Float, Float, Modifier> {
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val rotationVector = remember(sensorManager) {
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    }

    var rawPitch by remember { mutableFloatStateOf(0f) }
    var rawRoll by remember { mutableFloatStateOf(0f) }

    var touchPitch by remember { mutableFloatStateOf(0f) }
    var touchRoll by remember { mutableFloatStateOf(0f) }
    var isTouching by remember { mutableStateOf(false) }

    DisposableEffect(enabled, rotationVector) {
        if (!enabled || rotationVector == null) return@DisposableEffect onDispose {}

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientation)

                rawPitch = orientation[1]
                rawRoll = orientation[2]
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sensorManager.unregisterListener(listener) }
    }

    val maxDeg = 15f
    val gyroPitchDeg = (-rawPitch * 57.29578f).coerceIn(-maxDeg, maxDeg)
    val gyroRollDeg = (rawRoll * 57.29578f).coerceIn(-maxDeg, maxDeg)

    val targetPitch = if (isTouching) touchPitch else gyroPitchDeg
    val targetRoll = if (isTouching) touchRoll else gyroRollDeg

    val animatedX by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetPitch,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessLow
        ),
        label = "cardTiltX"
    )
    val animatedY by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetRoll,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessLow
        ),
        label = "cardTiltY"
    )

    LaunchedEffect(enabled) {
        if (!enabled) {
            rawPitch = 0f
            rawRoll = 0f
        }
    }

    val touchModifier = Modifier.pointerInput(Unit) {
        detectDragGestures(
            onDragStart = { isTouching = true },
            onDragEnd = { isTouching = false; touchPitch = 0f; touchRoll = 0f },
            onDragCancel = { isTouching = false; touchPitch = 0f; touchRoll = 0f },
            onDrag = { change, dragAmount ->
                change.consumeAllChanges()
                touchPitch = (touchPitch - dragAmount.y * 0.2f).coerceIn(-maxDeg, maxDeg)
                touchRoll = (touchRoll + dragAmount.x * 0.2f).coerceIn(-maxDeg, maxDeg)
            }
        )
    }

    return Triple(animatedX, animatedY, touchModifier)
}
