package com.sennagiapp.mgaide.ui.tools

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Window
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import com.sennagiapp.mgaide.ui.components.BottomFadeOverlay
import com.sennagiapp.mgaide.ui.components.FlatTabs
import com.sennagiapp.mgaide.ui.components.MgSlider
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.window.DialogWindowProvider
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.components.*
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import kotlinx.coroutines.CancellationException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.theme.MiuixTheme

// 弹幕方向/动效常量（原 DanmakuDisplayActivity 常量，迁移至此）
internal const val ORIENTATION_PORTRAIT = 0
internal const val ORIENTATION_LANDSCAPE = 1
internal const val MOTION_STATIC = 0
internal const val MOTION_SCROLLING = 1

@Composable
internal fun FullScreenDanmakuScreen(
    text: String,
    fontScale: Float,
    speedScale: Float,
    textColorArgb: Int,
    backgroundColorArgb: Int,
    orientation: Int,
    motion: Int,
    blink: Boolean,
    bold: Boolean,
    shakeStrength: Float,
    imageResId: Int,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context.findActivity()

    DisposableEffect(Unit) {
        val originalOrientation = activity?.requestedOrientation
        activity?.requestedOrientation =
            if (orientation == ORIENTATION_LANDSCAPE) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            else ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        activity?.window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // ⚠️ 系统栏的隐藏/恢复统一交给导航层（NavGraph 里按 Route.FullScreenDanmaku 处理）：
        // 那里在**路由切换的那一帧**就开始隐藏，转场全程保持；而页面级的 DisposableEffect
        // 要等组合+挂载之后才执行，隐藏太慢、时机不对还会静默失败。
        // 这里只负责屏幕常亮与方向。
        onDispose {
            val a = activity
            a?.requestedOrientation = originalOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            a?.window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = ComposeColor.Black) {
        FullScreenDanmaku(
            text = text,
            fontScale = fontScale,
            speedScale = speedScale,
            textColor = ComposeColor(textColorArgb),
            backgroundColor = ComposeColor(backgroundColorArgb),
            motion = motion,
            blink = blink,
            bold = bold,
            shakeStrength = shakeStrength,
            imageResId = imageResId
        )
    }
}


@Composable
internal fun FullScreenDanmaku(
    text: String,
    fontScale: Float,
    speedScale: Float,
    textColor: ComposeColor,
    backgroundColor: ComposeColor,
    motion: Int,
    blink: Boolean,
    bold: Boolean,
    shakeStrength: Float,
    imageResId: Int = 0
) {
    val density = LocalDensity.current
    val displayText = remember(text, motion) {
        val raw = text.ifBlank { " " }
        if (motion == MOTION_SCROLLING) {
            raw.replace('\n', ' ').replace(Regex("\\s+"), " ").trim().ifBlank { " " }
        } else {
            raw
        }
    }

    val infinite = rememberInfiniteTransition(label = "danmakuEffects")
    val blinkAlpha by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(animation = tween(520, easing = LinearEasing)),
        label = "blinkAlpha"
    )
    val shakePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(680, easing = LinearEasing)),
        label = "shakePhase"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor),
        contentAlignment = if (motion == MOTION_SCROLLING) Alignment.CenterStart else Alignment.Center
    ) {
        val systemBarPadding = WindowInsets.systemBars.asPaddingValues()
        val symmetricVerticalPadding =
            if (systemBarPadding.calculateTopPadding() > systemBarPadding.calculateBottomPadding()) {
                systemBarPadding.calculateTopPadding()
            } else {
                systemBarPadding.calculateBottomPadding()
            }

        if (imageResId != 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = symmetricVerticalPadding, bottom = symmetricVerticalPadding),
                contentAlignment = Alignment.Center

            ) {
                Image(
                    painter = painterResource(id = imageResId),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth(0.72f)
                )
            }
            return@BoxWithConstraints
        }

        val screenWidthPx = with(density) { maxWidth.toPx() }
        val fontSize = remember(fontScale) { (180f * fontScale).sp }
        val fontWeight = if (bold) FontWeight.Black else FontWeight.Bold
        val lineHeight = (fontSize.value * 1.05f).sp

        val textMeasurer = rememberTextMeasurer()
        val baseTextStyle = LocalTextStyle.current
        val textStyle = remember(baseTextStyle, fontSize, lineHeight, fontWeight) {
            baseTextStyle.merge(
                TextStyle(
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    fontWeight = fontWeight
                )
            )
        }
        val textWidthPx = remember(displayText, textStyle) {
            textMeasurer.measure(text = displayText, style = textStyle).size.width
        }

        val gapPx = with(density) { 255.dp.toPx() }
        val speedPxPerSecond = with(density) { (280.dp * speedScale).toPx() }
        
        val cycleWidthPx = remember(textWidthPx, gapPx) {
            (textWidthPx.coerceAtLeast(0).toFloat() + gapPx + 1f).coerceAtLeast(1f)
        }
        val durationMillis = remember(cycleWidthPx, speedPxPerSecond) {
            if (cycleWidthPx <= 0f || speedPxPerSecond <= 0f) 1000
            else ((cycleWidthPx / speedPxPerSecond) * 1000f).roundToInt().coerceAtLeast(1)
        }

        val scrollAnim = remember { Animatable(0f) }
        val isScrolling = motion == MOTION_SCROLLING && cycleWidthPx > 0f
        LaunchedEffect(isScrolling, cycleWidthPx, durationMillis) {
            if (!isScrolling) {
                scrollAnim.snapTo(0f)
                return@LaunchedEffect
            }
            scrollAnim.snapTo(0f)
            while (true) {
                scrollAnim.animateTo(
                    targetValue = -cycleWidthPx,
                    animationSpec = tween(durationMillis = durationMillis, easing = LinearEasing)
                )
                scrollAnim.snapTo(0f)
            }
        }

        val shakeOffsetPx = with(density) { (18.dp * shakeStrength).toPx() } * sin(shakePhase * 6.283185307f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = symmetricVerticalPadding, bottom = symmetricVerticalPadding),
            contentAlignment = if (motion == MOTION_SCROLLING) Alignment.CenterStart else Alignment.Center
        ) {
            if (motion == MOTION_SCROLLING) {
                if (cycleWidthPx > 0f) {
                    val count = kotlin.math.ceil(screenWidthPx / cycleWidthPx).toInt() + 2
                    for (i in 0 until count) {
                        Text(
                            text = displayText,
                            color = textColor.copy(alpha = textColor.alpha * if (blink) blinkAlpha else 1f),
                            fontSize = fontSize,
                            lineHeight = lineHeight,
                            fontWeight = fontWeight,
                            textAlign = TextAlign.Center,
                            softWrap = false,
                            modifier = Modifier
                                .wrapContentWidth(unbounded = true)
                                .offset { IntOffset((scrollAnim.value + i * cycleWidthPx).roundToInt(), shakeOffsetPx.roundToInt()) }
                        )
                    }
                }
            } else {
                Text(
                    text = displayText,
                    color = textColor.copy(alpha = textColor.alpha * if (blink) blinkAlpha else 1f),
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    fontWeight = fontWeight,
                    textAlign = TextAlign.Center,
                    softWrap = false,
                    modifier = Modifier
                        .wrapContentWidth(unbounded = true)
                        .offset { IntOffset(0, shakeOffsetPx.roundToInt()) }
                )
            }
        }
    }
}

private fun Context.findActivity(): android.app.Activity? {
    var context = this
    while (context is ContextWrapper) {
        if (context is android.app.Activity) return context
        context = context.baseContext
    }
    return null
}
