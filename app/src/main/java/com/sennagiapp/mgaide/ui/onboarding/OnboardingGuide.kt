package com.sennagiapp.mgaide.ui.onboarding

import android.Manifest
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Bluetooth
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberModalBottomSheetState
import com.sennagiapp.mgaide.ui.home.TemplateActionSheet
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.service.BiliLiveMonitorService
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import kotlin.math.sign

import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

import com.sennagiapp.mgaide.ui.home.LocalTemplateActionSheetDismiss
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import com.sennagiapp.mgaide.ui.i18n.tr

@Composable
fun OnboardingGuide(
    onAgree: () -> Unit,
    onDisagree: () -> Unit
) {
    // Start with access to Page 0 (Welcome) and Page 1 (Usage)
    var maxAllowedPage by remember { mutableIntStateOf(1) }
    var previousMaxAllowedPage by remember { mutableIntStateOf(1) }
    // Determine page count based on unlocked progress
    // Page 0, 1, 2, 3, 4. maxAllowedPage is the index of the last accessible page.
    // So pageCount should be maxAllowedPage + 1.
    val pagerState = rememberPagerState(pageCount = { maxAllowedPage + 1 })
    val scope = rememberCoroutineScope()

    // 点击“同意”后先更新 maxAllowedPage，等重组完成 pageCount 增加后再自动翻页，
    // 避免 target page 超出当前 pageCount 导致动画失败。
    LaunchedEffect(maxAllowedPage) {
        if (maxAllowedPage > previousMaxAllowedPage) {
            previousMaxAllowedPage = maxAllowedPage
            if (pagerState.currentPage < maxAllowedPage) {
                pagerState.animateScrollToPage(
                    maxAllowedPage,
                    animationSpec = tween(260, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    // Shake trigger state (timestamp) to notify pages
    var shakeTrigger by remember { mutableStateOf(0L) }

    // Set status bar color to transparent and icons to dark (for light background)
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val activity = context.findActivity()
        activity?.window?.let { window ->
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                }
                
                androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
                
                // Set status bar icons to dark (black)
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = true
                    isAppearanceLightNavigationBars = true 
                }
            }
        onDispose {}
    }

    // Dynamic background gradient colors based on page
    val color1 by animateColorAsState(
        targetValue = when (pagerState.currentPage) {
            0 -> MaterialTheme.colorScheme.surface
            1 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            2 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            3 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
            else -> MaterialTheme.colorScheme.background
        },
        animationSpec = tween(1000), label = "color1"
    )

    val color2 by animateColorAsState(
        targetValue = when (pagerState.currentPage) {
            0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            1 -> MaterialTheme.colorScheme.background
            2 -> MaterialTheme.colorScheme.background
            3 -> MaterialTheme.colorScheme.surface
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(1000), label = "color2"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(color1, color2)
                )
            )
            .pointerInput(pagerState.currentPage, maxAllowedPage) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val dragEvent = event.changes.firstOrNull()
                        if (dragEvent != null && dragEvent.pressed) {
                            val deltaX = dragEvent.position.x - dragEvent.previousPosition.x
                            val deltaY = dragEvent.position.y - dragEvent.previousPosition.y
                            val isHorizontalSwipe = deltaX.absoluteValue > deltaY.absoluteValue
                            // Detect swipe left attempt (dragging towards right content) when locked
                            // Threshold of -5 pixels to avoid accidental micro-movements
                            if (isHorizontalSwipe && deltaX < -5 && pagerState.currentPage == maxAllowedPage && !pagerState.isScrollInProgress) {
                                shakeTrigger = System.currentTimeMillis()
                            }
                        }
                    }
                }
            }
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            userScrollEnabled = true // Allow swipe navigation within allowed range
        ) { page ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                when (page) {
                    0 -> WelcomePage(
                        pagerState = pagerState,
                        pageIndex = 0,
                        onNext = { scope.launch { pagerState.animateScrollToPage(1, animationSpec = tween(600, easing = FastOutSlowInEasing)) } }
                    )
                    1 -> UsageNoticePage(
                        pagerState = pagerState,
                        pageIndex = 1,
                        shakeTrigger = shakeTrigger,
                        showButton = maxAllowedPage == 1,
                        onNext = { maxAllowedPage = maxOf(maxAllowedPage, 2) }
                    )
                    2 -> PrivacyAgreementPage(
                        pagerState = pagerState,
                        pageIndex = 2,
                        shakeTrigger = shakeTrigger,
                        showButton = maxAllowedPage == 2,
                        onNext = { maxAllowedPage = maxOf(maxAllowedPage, 3) }
                    )
                    3 -> PermissionGrantPage(
                        pagerState = pagerState,
                        pageIndex = 3,
                        onAgree = onAgree
                    )
                }
            }
        }
        
        // Simple Page Indicator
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

private fun openLiveAlertNotificationSettings(context: Context) {
    val intent =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                putExtra(Settings.EXTRA_CHANNEL_ID, BiliLiveMonitorService.ChannelAlert)
            }
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        }
    runCatching { context.startActivity(intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

// Helper for scroll offset
fun PagerState.calculatePageOffset(pageIndex: Int): Float {
    return (currentPage - pageIndex) + currentPageOffsetFraction
}

@Composable
private fun onboardingHorizontalPadding(): androidx.compose.ui.unit.Dp {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val maxContentWidth = 520.dp
    val extraPadding = (screenWidth - maxContentWidth) / 2
    return maxOf(24.dp, extraPadding)
}

@Composable
private fun WelcomePage(
    pagerState: PagerState,
    pageIndex: Int,
    onNext: () -> Unit
) {
    // Scroll-driven animation state
    val pageOffset = pagerState.calculatePageOffset(pageIndex)
    
    // Initial entrance animation
    var isVisible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { isVisible = true }
    
    val entranceAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(1000)
    )

    val horizontalPadding = onboardingHorizontalPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = horizontalPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.weight(1f))
        
        // App Icon
        Box(
            modifier = Modifier
                .size(100.dp)
                .graphicsLayer {
                    // Combine entrance and scroll offset
                    val scale = (1f - pageOffset.absoluteValue * 0.5f).coerceIn(0f, 1f)
                    scaleX = scale * if (isVisible) 1f else 0.5f
                    scaleY = scale * if (isVisible) 1f else 0.5f
                    alpha = (1f - pageOffset.absoluteValue).coerceIn(0f, 1f) * entranceAlpha
                }
                .clip(RoundedCornerShape(24.dp))
                .background(Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_playstore),
                contentDescription = null,
                modifier = Modifier.size(100.dp)
            )
        }
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Text(
            text = tr("欢迎使用MG Aide", ja = "MG Aide へようこそ", en = "Welcome to MG Aide", hk = "歡迎使用MG Aide"),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.graphicsLayer {
                alpha = (1f - pageOffset.absoluteValue).coerceIn(0f, 1f) * entranceAlpha
                val easedOffset = FastOutSlowInEasing.transform(pageOffset.absoluteValue) * pageOffset.sign
                translationX = easedOffset * 200f // Faster parallax
            }
        )

        Spacer(modifier = Modifier.weight(1f))

        // Circular Arrow Button
        Box(
            modifier = Modifier
                .graphicsLayer {
                    val scale = (1f - pageOffset.absoluteValue).coerceIn(0f, 1f)
                    scaleX = scale
                    scaleY = scale
                    alpha = scale
                }
        ) {
            Button(
                onClick = onNext,
                modifier = Modifier.size(72.dp),
                cornerRadius = 36.dp,
                colors = ButtonDefaults.buttonColors(
                    color = MaterialTheme.colorScheme.primary
                ),
                insideMargin = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBackIosNew,
                    contentDescription = "Next",
                    tint = Color.White,
                    modifier = Modifier
                        .size(28.dp)
                        .rotate(180f)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(80.dp))
        Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
    }
}

@Composable
private fun UsageNoticePage(
    pagerState: PagerState,
    pageIndex: Int,
    shakeTrigger: Long = 0L,
    showButton: Boolean = true,
    onNext: () -> Unit
) {
    val context = LocalContext.current
    val appName = remember { context.getString(R.string.app_name) }
    ContentPageTemplate(
        pagerState = pagerState,
        pageIndex = pageIndex,
        title = tr("使用须知", ja = "ご利用にあたって", en = "Before you start", hk = "使用須知"),
        subtitle = tr(
            "在使用本软件之前，请你仔细阅读以下内容，并确保你充分理解并同意：",
            ja = "本ソフトウェアを使う前に、以下の内容をよく読み、十分に理解し同意してください：",
            en = "Please read the following carefully and make sure you understand and accept it before using this software:",
            hk = "使用本軟件之前，請你仔細閱讀以下內容，並確保你充分理解同同意："
        ),
        onNext = onNext,
        buttonText = tr("同意", ja = "同意する", en = "Agree", hk = "同意"),
        shakeTrigger = shakeTrigger,
        showButton = showButton,
        flatTransition = true
    ) {
        // 长法务文本按语言整篇存放，见 OnboardingTexts（塞进 tr() 会有几百行、易漏段）
        val body = remember(appName) { OnboardingTexts.usageNotice(appName) }

        body.forEachIndexed { index, line ->
            ScrollAnimatedItem(
                pagerState = pagerState,
                pageIndex = pageIndex,
                itemIndex = index,
                flatTransition = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (line.isBlank()) 0.dp else 12.dp)
            ) {
                if (line.isBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                } else if (line.matches(Regex("^\\d+、.*"))) {
                    Text(
                        text = line,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = line,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

// 用前测试答题页面
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuizPage(
    pagerState: PagerState,
    pageIndex: Int,
    showButton: Boolean = true,
    onNext: () -> Unit
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    
    // 答题状态
    var q1Month by remember { mutableStateOf("") }
    var q1Day by remember { mutableStateOf("") }
    var q2Answer by remember { mutableStateOf<Boolean?>(null) }
    var q3Answer by remember { mutableStateOf<Int?>(null) }
    var q4Answer by remember { mutableStateOf<Int?>(null) }
    var q5Answer by remember { mutableStateOf<Int?>(null) }
    
    // 错误状态
    var showErrors by remember { mutableStateOf(false) }
    var firstErrorIndex by remember { mutableIntStateOf(-1) }
    
    // 检查是否所有题目都已回答
    val allAnswered = q1Month.isNotEmpty() && q1Day.isNotEmpty() && 
                      q2Answer != null && q3Answer != null && 
                      q4Answer != null && q5Answer != null
    
    // 验证答案
    fun validateAnswers(): Boolean {
        val errors = mutableListOf<Int>()
        
        // 第1题: 5月15日
        if (q1Month != "5" || q1Day != "15") errors.add(0)
        
        // 第2题: 对 (true)
        if (q2Answer != true) errors.add(1)
        
        // 第3题: 毛怪助手反馈群 (index 0)
        if (q3Answer != 0) errors.add(2)
        
        // 第4题: Hanser粉丝的称呼 (index 1)
        if (q4Answer != 1) errors.add(3)
        
        // 第5题: 只是提取的低音质 (index 1)
        if (q5Answer != 1) errors.add(4)
        
        firstErrorIndex = if (errors.isNotEmpty()) errors.first() else -1
        return errors.isEmpty()
    }
    
    // 交卷处理
    fun onSubmit() {
        if (!allAnswered) return
        
        if (validateAnswers()) {
            showErrors = false
            onNext()
        } else {
            showErrors = true
            // 滚动到第一个错误题目
            scope.launch {
                scrollState.animateScrollTo(0)
            }
        }
    }
    
    val horizontalPadding = onboardingHorizontalPadding()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = horizontalPadding)
    ) {
        Spacer(modifier = Modifier.height(48.dp))
        
        // 标题
        Text(
            text = tr("使用常识测试", ja = "常識テストについて", en = "Common sense test", hk = "使用常識測試"),
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(16.dp))
        
        // 副标题
        Text(
            text = tr(
                "为确保用户能在使用时保有一定的使用常识，必须要有该环节。如若不会，你可以问AI，也可以在哔哩哔哩私聊 千凪Sennagi。此环节验证你是否有搜索和询问的能力。",
                ja = "一定の常識を持って使っていただくため、このステップは必須です。分からない場合は AI に聞くか、bilibili で 千凪Sennagi にメッセージしてください。検索し質問する力を確認します。",
                en = "This step is required so that users have basic common sense when using the app. If unsure, ask an AI, or message 千凪Sennagi on bilibili. It checks your ability to search and ask.",
                hk = "為確保用戶使用時有一定嘅常識，必須要有呢個環節。如果唔識，你可以問 AI，亦可以喺嗶哩嗶哩私訊 千凪Sennagi。呢個環節驗證你有冇搜尋同詢問嘅能力。"
            ),
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            lineHeight = 22.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        // 答题区域
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .bounceOverscroll()
        ) {
            CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // 第1题: 憨的生日
                    QuizQuestionCard(
                        question = tr("1. 憨的生日是？", ja = "1. 憨の誕生日は？", en = "1. When is Han's birthday?", hk = "1. 憨嘅生日係？"),
                        isError = showErrors && (q1Month != "5" || q1Day != "15"),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuizNumberInput(
                                value = q1Month,
                                onValueChange = { if (it.length <= 2 && it.all { c -> c.isDigit() }) q1Month = it },
                                placeholder = "",
                                modifier = Modifier.width(56.dp)
                            )
                            Text(text = tr("月", ja = "月", en = "/", hk = "月"), fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                            QuizNumberInput(
                                value = q1Day,
                                onValueChange = { if (it.length <= 2 && it.all { c -> c.isDigit() }) q1Day = it },
                                placeholder = "",
                                modifier = Modifier.width(56.dp)
                            )
                            Text(text = tr("日", ja = "日", en = "", hk = "日"), fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // 第2题: 毛怪助手是民间独立产物
                    QuizQuestionCard(
                        question = tr("2. 毛怪助手是民间独立产物，和毛怪俱乐部没有任何关系", ja = "2. MG アシスタントは有志による独立したもので、MGクラブとは一切関係ありません", en = "2. MGAide is an independent fan project with no connection to the MG Club", hk = "2. 毛怪助手係民間獨立產物，同毛怪俱樂部冇任何關係"),
                        isError = showErrors && q2Answer != true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QuizOptionButton(
                            text = tr("对", ja = "正しい", en = "True", hk = "啱"),
                            isSelected = q2Answer == true,
                            onClick = { q2Answer = true },
                            modifier = Modifier.weight(1f)
                        )
                        QuizOptionButton(
                            text = tr("错", ja = "誤り", en = "False", hk = "錯"),
                            isSelected = q2Answer == false,
                            onClick = { q2Answer = false },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // 第3题: 有问题在哪里反馈
                    QuizQuestionCard(
                        question = tr("3. 有问题我将在____里进行反馈", ja = "3. 問題は ____ で報告します", en = "3. I will report issues in ____", hk = "3. 有問題我會喺____入面反饋"),
                        isError = showErrors && q3Answer != 0,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QuizOptionButton(
                            text = tr("毛怪助手反馈群", ja = "MG アシスタント報告グループ", en = "MGAide feedback group", hk = "毛怪助手反饋群"),
                            isSelected = q3Answer == 0,
                            onClick = { q3Answer = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        QuizOptionButton(
                            text = tr("毛怪俱乐部", ja = "MGクラブ", en = "MG Club", hk = "毛怪俱樂部"),
                            isSelected = q3Answer == 1,
                            onClick = { q3Answer = 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // 第4题: "毛怪"是指什么
                    QuizQuestionCard(
                        question = tr("4. \"毛怪\"是指什么", ja = "4. 「毛怪」とは何を指しますか", en = "4. What does \"MaoGuai\" refer to?", hk = "4. \"毛怪\" 係指咩"),
                        isError = showErrors && q4Answer != 1,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QuizOptionButton(
                            text = tr("《怪兽电力公司》的", ja = "『モンスターズ・インク』の", en = "The one from Monsters, Inc.", hk = "《怪獸電力公司》嘅"),
                            isSelected = q4Answer == 0,
                            onClick = { q4Answer = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        QuizOptionButton(
                            text = tr("憨粉丝的称呼", ja = "憨のファンの呼称", en = "The name for Han's fans", hk = "憨粉絲嘅稱呼"),
                            isSelected = q4Answer == 1,
                            onClick = { q4Answer = 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // 第5题: 毛怪助手的歌曲都是官方正版
                    QuizQuestionCard(
                        question = tr("5. 毛怪助手的歌曲都是官方正版", ja = "5. MG アシスタントの曲はすべて公式の正規版です", en = "5. All songs in MGAide are official releases", hk = "5. 毛怪助手嘅歌曲全部係官方正版"),
                        isError = showErrors && q5Answer != 1,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        QuizOptionButton(
                            text = tr("对的对的", ja = "そのとおり", en = "Yes, of course", hk = "啱嘅啱嘅"),
                            isSelected = q5Answer == 0,
                            onClick = { q5Answer = 0 },
                            modifier = Modifier.weight(1f)
                        )
                        QuizOptionButton(
                            text = tr("只是提取的低音质", ja = "抽出した低音質のものです", en = "They are extracted low-bitrate files", hk = "只係提取嘅低音質"),
                            isSelected = q5Answer == 1,
                            onClick = { q5Answer = 1 },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
        
        // 交卷按钮（长按可跳过）
        if (showButton) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val haptic = LocalHapticFeedback.current
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (allAnswered) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                        )
                        .combinedClickable(
                            onClick = { onSubmit() },
                            onLongClick = {
                                // 长按跳过答题
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onNext()
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tr("交卷", ja = "提出する", en = "Submit", hk = "交卷"),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (allAnswered) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
    }
}

// 答题问题卡片
@Composable
private fun QuizQuestionCard(
    question: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    // 列表卡片填充卡片色（surfaceContainer）；出错时混入错误色并亮起错误描边
    val borderColor = if (isError) MaterialTheme.colorScheme.error else Color.Transparent
    val backgroundColor = if (isError)
        lerp(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.error, 0.08f)
    else
        MaterialTheme.colorScheme.surfaceContainer
    
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = backgroundColor,
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = if (isError) 2.dp else 0.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(16.dp)
    ) {
        Text(
            text = question,
            fontSize = 15.sp,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            lineHeight = 22.sp,
            modifier = Modifier.fillMaxWidth()
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            content()
        }
    }
}

// 数字输入框
@Composable
private fun QuizNumberInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    // 输入卡片填充背景色；聚焦时亮起主色描边（与登录页输入框聚焦效果一致）
    var isFocused by remember { mutableStateOf(false) }
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(durationMillis = 200),
        label = "quizInputBorderColor"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isFocused) 2.dp else 0.dp,
        animationSpec = tween(durationMillis = 200),
        label = "quizInputBorderWidth"
    )

    Box(
        modifier = modifier
            .height(44.dp)
            .background(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp)
            )
            .border(
                width = borderWidth,
                color = borderColor,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.text.BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            ),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.Center) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                    }
                    innerTextField()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { isFocused = it.isFocused }
        )
    }
}

// 选项按钮
@Composable
private fun QuizOptionButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 选项卡片填充背景色；选中时亮起主色描边（与登录页输入框聚焦效果一致）
    val contentColor = if (isSelected)
        MaterialTheme.colorScheme.primary
    else
        MaterialTheme.colorScheme.onSurface

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 2.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
        ),
        modifier = modifier.height(44.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = text,
                fontSize = 14.sp,
                color = contentColor,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
        }
    }
}

@Composable
private fun PrivacyAgreementPage(
    pagerState: PagerState,
    pageIndex: Int,
    shakeTrigger: Long = 0L,
    showButton: Boolean = true,
    onNext: () -> Unit
) {
    val context = LocalContext.current
    val appName = context.getString(R.string.app_name)
    
    ContentPageTemplate(
        pagerState = pagerState,
        pageIndex = pageIndex,
        title = tr("隐私协议", ja = "プライバシーポリシー", en = "Privacy Policy", hk = "私隱協議"),
        subtitle = tr(
            "在使用本软件之前，请你仔细阅读以下内容，并确保你充分理解并同意：",
            ja = "本ソフトウェアを使う前に、以下の内容をよく読み、十分に理解し同意してください：",
            en = "Please read the following carefully and make sure you understand and accept it before using this software:",
            hk = "使用本軟件之前，請你仔細閱讀以下內容，並確保你充分理解同同意："
        ),
        onNext = onNext,
        buttonText = tr("同意", ja = "同意する", en = "Agree", hk = "同意"),
        shakeTrigger = shakeTrigger,
        showButton = showButton,
        flatTransition = true
    ) {
        // 长法务文本按语言整篇存放，见 OnboardingTexts（塞进 tr() 会有几百行、易漏段）
        val body = remember(appName) { OnboardingTexts.privacy(appName) }

        body.forEachIndexed { index, line ->
            ScrollAnimatedItem(
                pagerState = pagerState,
                pageIndex = pageIndex,
                itemIndex = index,
                flatTransition = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (line.isBlank()) 0.dp else 12.dp)
            ) {
                if (line.isBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                } else if (line.matches(Regex("^\\d+、.*"))) {
                    Text(
                        text = line,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = line,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionGrantPage(
    pagerState: PagerState,
    pageIndex: Int,
    onAgree: () -> Unit
) {
    val context = LocalContext.current
    
    // Permission states
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= 33) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }
    
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    var canInstallPackages by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.packageManager.canRequestPackageInstalls()
            } else {
                true
            }
        )
    }

    // 蓝牙权限状态
    var hasBluetoothPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED
            } else {
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    // Launcher for requests
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = permissions[Manifest.permission.POST_NOTIFICATIONS] ?: hasNotificationPermission
            hasNotificationPermission = granted
            if (granted) {
                BiliLiveMonitorService.ensureNotificationChannels(context)
            }
        }
        hasLocationPermission = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: hasLocationPermission
        hasCameraPermission = permissions[Manifest.permission.CAMERA] ?: hasCameraPermission
        
        // 更新蓝牙权限状态
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            hasBluetoothPermission = (permissions[Manifest.permission.BLUETOOTH_SCAN] ?: false) &&
                                     (permissions[Manifest.permission.BLUETOOTH_ADVERTISE] ?: false)
        } else {
            hasBluetoothPermission = permissions[Manifest.permission.BLUETOOTH] ?: hasBluetoothPermission
        }
    }

    // Refresh permissions when app resumes
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (Build.VERSION.SDK_INT >= 33) {
                     hasNotificationPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                }
                hasLocationPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                hasCameraPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                canInstallPackages =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.packageManager.canRequestPackageInstalls()
                    } else {
                        true
                    }
                // 刷新蓝牙权限状态
                hasBluetoothPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED
                } else {
                    ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val allGranted = hasNotificationPermission && hasLocationPermission && hasCameraPermission && canInstallPackages && hasBluetoothPermission
    var showSkipDialog by remember { mutableStateOf(false) }

    if (showSkipDialog) {
        TemplateActionSheet(
            title = tr("功能受限提示", ja = "機能が制限されます", en = "Some features will be limited", hk = "功能受限提示"),
            leftIcon = MgaideIcons.Close,
            rightIcon = Icons.Rounded.Warning, // Placeholder
            showRightButton = false,
            onDismissRequest = { showSkipDialog = false },
            onLeftClick = { showSkipDialog = false },
            onRightClick = {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                SkipAuthWarningItem(
                    icon = Icons.Rounded.Notifications,
                    title = tr("通知权限", ja = "通知の権限", en = "Notifications", hk = "通知權限"),
                    subtitle = tr("无法推送直播提醒", ja = "配信リマインダーを送信できません", en = "Cannot send live reminders", hk = "唔可以推送直播提醒")
                )
                SkipAuthWarningItem(
                    icon = Icons.Rounded.PhotoCamera,
                    title = tr("相机权限", ja = "カメラの権限", en = "Camera", hk = "相機權限"),
                    subtitle = tr("无法扫码传递名片", ja = "QR コードで名刺を渡せません", en = "Cannot pass cards by QR code", hk = "唔可以掃碼傳遞名片")
                )
                SkipAuthWarningItem(
                    icon = Icons.Rounded.SystemUpdateAlt,
                    title = tr("安装权限", ja = "インストールの権限", en = "Install apps", hk = "安裝權限"),
                    subtitle = tr("无法自动跳转安装更新", ja = "更新のインストールへ自動で移動できません", en = "Cannot open the installer for updates", hk = "唔可以自動跳轉安裝更新")
                )
                SkipAuthWarningItem(
                    icon = Icons.Rounded.LocationOn,
                    title = tr("定位权限", ja = "位置情報の権限", en = "Location", hk = "定位權限"),
                    subtitle = tr("无法记录名片交换的城市信息", ja = "名刺交換した都市を記録できません", en = "Cannot record the city of an exchange", hk = "唔可以記錄名片交換嘅城市資料")
                )
                SkipAuthWarningItem(
                    icon = Icons.Rounded.Bluetooth,
                    title = tr("蓝牙权限", ja = "Bluetooth の権限", en = "Bluetooth", hk = "藍牙權限"),
                    subtitle = tr("无法使用近距离名片交换功能", ja = "近接での名刺交換を使えません", en = "Cannot use proximity card exchange", hk = "唔可以使用近距離名片交換功能")
                )

                Spacer(modifier = Modifier.height(16.dp))
                
                val dismiss = LocalTemplateActionSheetDismiss.current
                Button(
                    onClick = {
                        dismiss {
                            showSkipDialog = false
                            onAgree()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    cornerRadius = 16.dp,
                    colors = ButtonDefaults.buttonColors(
                        color = Color(0xFFD32F2F),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = tr("仍要跳过", ja = "それでもスキップ", en = "Skip anyway", hk = "仍然跳過"),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    ContentPageTemplate(
        pagerState = pagerState,
        pageIndex = pageIndex,
        title = tr("权限授予", ja = "権限の許可", en = "Permissions", hk = "權限授予"),
        subtitle = tr("为了提供完整的功能体验，我们需要以下权限：", ja = "すべての機能をご利用いただくため、次の権限が必要です：", en = "To provide the full experience, we need the following permissions:", hk = "為咗提供完整嘅功能體驗，我哋需要以下權限："),
        onNext = onAgree,
        buttonText = tr("进入应用", ja = "アプリを開く", en = "Enter the app", hk = "進入應用"),
        isButtonEnabled = allGranted,
        flatTransition = true,
        footerContent = {
            if (allGranted) {
                Text(
                    text = tr("跳过授权", ja = "権限をスキップ", en = "Skip permissions", hk = "跳過授權"),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0f),
                    fontSize = 14.sp,
                    textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                    modifier = Modifier.padding(8.dp)
                )
            } else {
                Text(
                    text = tr("跳过授权", ja = "権限をスキップ", en = "Skip permissions", hk = "跳過授權"),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    fontSize = 14.sp,
                    textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { showSkipDialog = true }
                        .padding(8.dp)
                )
            }
        }
    ) {
        ScrollAnimatedItem(pagerState = pagerState, pageIndex = pageIndex, itemIndex = 0, flatTransition = true) {
            PermissionItem(
                icon = Icons.Rounded.Notifications,
                title = tr("通知权限", ja = "通知の権限", en = "Notifications", hk = "通知權限"),
                description = tr("允许程序推送直播提醒", ja = "配信リマインダーの送信を許可", en = "Allow live reminders", hk = "允許程式推送直播提醒"),
                isGranted = hasNotificationPermission,
                onGrantClick = {
                    if (Build.VERSION.SDK_INT >= 33) {
                        launcher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                    }
                }
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))

        ScrollAnimatedItem(pagerState = pagerState, pageIndex = pageIndex, itemIndex = 1, flatTransition = true) {
            PermissionItem(
                icon = Icons.Rounded.PhotoCamera,
                title = tr("相机权限", ja = "カメラの権限", en = "Camera", hk = "相機權限"),
                description = tr("用于扫码传递名片", ja = "QR コードで名刺を渡すために使用", en = "Used to pass cards by QR code", hk = "用嚟掃碼傳遞名片"),
                isGranted = hasCameraPermission,
                onGrantClick = { launcher.launch(arrayOf(Manifest.permission.CAMERA)) }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        ScrollAnimatedItem(pagerState = pagerState, pageIndex = pageIndex, itemIndex = 2, flatTransition = true) {
            PermissionItem(
                icon = Icons.Rounded.SystemUpdateAlt,
                title = tr("安装权限", ja = "インストールの権限", en = "Install apps", hk = "安裝權限"),
                description = tr("用于下载更新后自动跳转安装", ja = "更新のダウンロード後にインストーラーへ移動するために使用", en = "Used to open the installer after an update download", hk = "用嚟下載更新後自動跳轉安裝"),
                isGranted = canInstallPackages,
                onGrantClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                            data = Uri.parse("package:${context.packageName}")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        ScrollAnimatedItem(pagerState = pagerState, pageIndex = pageIndex, itemIndex = 3, flatTransition = true) {
            PermissionItem(
                icon = Icons.Rounded.LocationOn,
                title = tr("定位权限", ja = "位置情報の権限", en = "Location", hk = "定位權限"),
                description = tr("用于碰一碰交换名片时记录城市信息", ja = "タッチ交換時に都市を記録するために使用", en = "Used to record the city when exchanging cards", hk = "用嚟碰一碰交換名片時記錄城市資料"),
                isGranted = hasLocationPermission,
                onGrantClick = {
                    launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        ScrollAnimatedItem(pagerState = pagerState, pageIndex = pageIndex, itemIndex = 4, flatTransition = true) {
            PermissionItem(
                icon = Icons.Rounded.Bluetooth,
                title = tr("蓝牙权限", ja = "Bluetooth の権限", en = "Bluetooth", hk = "藍牙權限"),
                description = tr("用于近距离名片交换功能", ja = "近接での名刺交換に使用", en = "Used for proximity card exchange", hk = "用嚟近距離名片交換功能"),
                isGranted = hasBluetoothPermission,
                onGrantClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        launcher.launch(arrayOf(
                            Manifest.permission.BLUETOOTH_SCAN,
                            Manifest.permission.BLUETOOTH_ADVERTISE,
                            Manifest.permission.BLUETOOTH_CONNECT
                        ))
                    } else {
                        launcher.launch(arrayOf(Manifest.permission.BLUETOOTH, Manifest.permission.BLUETOOTH_ADMIN))
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContentPageTemplate(
    pagerState: PagerState,
    pageIndex: Int,
    title: String,
    subtitle: String,
    buttonText: String,
    isButtonEnabled: Boolean = true,
    shakeTrigger: Long = 0L,
    showButton: Boolean = true,
    flatTransition: Boolean = false,
    onNext: () -> Unit,
    footerContent: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val scrollState = rememberScrollState()
    val pageOffset = pagerState.calculatePageOffset(pageIndex)
    
    // Shake animation
    val shakeAnim = remember { Animatable(0f) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0L) {
            shakeAnim.animateTo(20f, spring(stiffness = Spring.StiffnessHigh))
            shakeAnim.animateTo(-20f, spring(stiffness = Spring.StiffnessHigh))
            shakeAnim.animateTo(10f, spring(stiffness = Spring.StiffnessHigh))
            shakeAnim.animateTo(-10f, spring(stiffness = Spring.StiffnessHigh))
            shakeAnim.animateTo(0f, spring(stiffness = Spring.StiffnessHigh))
        }
    }

    val horizontalPadding = onboardingHorizontalPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = horizontalPadding)
    ) {
        if (flatTransition) {
            Spacer(modifier = Modifier.height(48.dp))

            Spacer(modifier = Modifier.height(18.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .bounceOverscroll()
            ) {
                CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = title,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        Text(
                            text = subtitle,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            lineHeight = 24.sp,
                            textAlign = TextAlign.Center
                        )

                        if (footerContent != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            footerContent()
                        }

                        Spacer(modifier = Modifier.height(32.dp))

                        content()

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(48.dp))

                Spacer(modifier = Modifier.height(18.dp))

                // Title
                Text(
                    text = title,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier =
                        Modifier.graphicsLayer {
                            alpha = (1f - pageOffset.absoluteValue).coerceIn(0f, 1f)
                            val easedOffset = FastOutSlowInEasing.transform(pageOffset.absoluteValue) * pageOffset.sign
                            translationX = easedOffset * 300f
                        }
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Subtitle
                Text(
                    text = subtitle,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    lineHeight = 24.sp,
                    textAlign = TextAlign.Center,
                    modifier =
                        Modifier.graphicsLayer {
                            alpha = (1f - pageOffset.absoluteValue * 1.2f).coerceIn(0f, 1f)
                            val easedOffset = FastOutSlowInEasing.transform(pageOffset.absoluteValue) * pageOffset.sign
                            translationX = easedOffset * 200f
                        }
                )

                // Footer content (Skip Auth) placed BELOW the subtitle
                if (footerContent != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    footerContent()
                }

                Spacer(modifier = Modifier.height(32.dp))

                content()

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // Button and Footer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
                .then(
                    if (flatTransition) {
                        Modifier
                    } else {
                        Modifier.graphicsLayer {
                            alpha = (1f - pageOffset.absoluteValue * 2f).coerceIn(0f, 1f)
                            scaleX = (1f - pageOffset.absoluteValue * 0.2f).coerceIn(0.8f, 1f)
                            scaleY = (1f - pageOffset.absoluteValue * 0.2f).coerceIn(0.8f, 1f)
                        }
                    }
                )
                .offset { IntOffset(shakeAnim.value.roundToInt(), 0) }, // Apply shake offset
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showButton) {
                Button(
                    onClick = onNext,
                    enabled = isButtonEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    cornerRadius = 16.dp,
                    colors = ButtonDefaults.buttonColors(
                        color = MaterialTheme.colorScheme.primary,
                        disabledColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                    )
                ) {
                    Text(
                        text = buttonText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                 // Placeholder to maintain some spacing if needed, or just let it collapse.
                 // User asked not to show it.
                 Spacer(modifier = Modifier.height(56.dp))
            }
        }
        
        Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
    }
}

@Composable
private fun ScrollAnimatedItem(
    pagerState: PagerState,
    pageIndex: Int,
    itemIndex: Int,
    flatTransition: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (flatTransition) {
        Box(modifier = modifier) { content() }
        return
    }
    val pageOffset = pagerState.calculatePageOffset(pageIndex)
    
    // Smooth non-linear parallax effect
    // Instead of using sign which causes jumps, we use the raw offset with a speed factor
    // We add a subtle curve to make it less linear
    val parallaxSpeed = 150f + (itemIndex * 30f)
    val easedOffset = FastOutSlowInEasing.transform(pageOffset.absoluteValue) * pageOffset.sign
    
    Box(
        modifier = modifier.graphicsLayer {
            // Smooth alpha transition
            alpha = (1f - pageOffset.absoluteValue * 1.5f).coerceIn(0f, 1f)
            
            // Continuous translation without sign flipping artifacts
            translationX = easedOffset * parallaxSpeed
            
            // Subtle scale effect for "softness"
            val scale = 1f - (pageOffset.absoluteValue * 0.05f).coerceIn(0f, 0.1f)
            scaleX = scale
            scaleY = scale
        }
    ) {
        content()
    }
}

@Composable
private fun PermissionItem(
    icon: ImageVector,
    title: String,
    description: String,
    isGranted: Boolean,
    onGrantClick: () -> Unit
) {
    val backgroundColor = if (isGranted) Color(0xFF2E7D32) else MaterialTheme.colorScheme.surface
    val iconColor = if (isGranted) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
    val titleColor = if (isGranted) Color.White else MaterialTheme.colorScheme.onSurface
    val descColor = if (isGranted) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = backgroundColor,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(32.dp)
        )
        
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = titleColor
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = descColor
            )
        }
        
        if (!isGranted) {
            Button(
                onClick = onGrantClick,
                insideMargin = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp),
                colors = ButtonDefaults.buttonColors(
                    color = MaterialTheme.colorScheme.primary
                ),
                cornerRadius = 18.dp
            ) {
                Text(
                    text = tr("授权", ja = "許可", en = "Allow", hk = "授權"),
                    fontSize = 13.sp
                )
            }
        }
    }
}

// Extension to help with window insets padding if needed
@Composable
fun Modifier.windowInsetsPadding(insets: WindowInsets): Modifier {
    return this.padding(insets.asPaddingValues())
}

@Composable
private fun SkipAuthWarningItem(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .height(70.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Gray.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
