package com.sennagiapp.mgaide.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.RoundedCorner
import android.view.View
import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.material3.ModalBottomSheet
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.sennagiapp.mgaide.ui.tools.isClosedStore
import com.sennagiapp.mgaide.ui.tools.xiamenDisplayName
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sennagiapp.mgaide.data.model.BlankFieldsError
import com.sennagiapp.mgaide.data.model.DishItem
import com.sennagiapp.mgaide.viewmodel.MgUserProfile

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.ClickableText
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.util.fastRoundToInt
import top.yukonga.miuix.kmp.basic.TabRowDefaults
import top.yukonga.miuix.kmp.squircle.squircleBackground
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import com.sennagiapp.mgaide.ui.i18n.tr

val SecondaryTopBarHeight = 56.dp
val SecondaryTopBarHorizontalPadding = 20.dp
val SecondaryTopBarIconButtonSize = 36.dp
val SecondaryTopBarIconSize = 18.dp
val SecondaryTopBarTitleFontSize = 20.sp
val SecondaryPageContentTopPadding = 8.dp

@Composable
fun SecondaryTopBarAnimatedTitle(
    title: String,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = updateTransition(targetState = visible, label = "secondary_top_bar_title")
    val alpha: Float by transition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = if (targetState) 180 else 160,
                easing = LinearEasing
            )
        },
        label = "secondary_top_bar_title_alpha"
    ) { if (it) 1f else 0f }
    val offsetY: Dp by transition.animateDp(
        transitionSpec = { tween(durationMillis = 220, easing = FastOutSlowInEasing) },
        label = "secondary_top_bar_title_offset_y"
    ) { if (it) 0.dp else 12.dp }
    val density = LocalDensity.current

    Text(
        text = title,
        fontSize = SecondaryTopBarTitleFontSize,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            translationY = density.run { offsetY.toPx() }
        }
    )
}

val LocalPredictiveBackProgress = compositionLocalOf { 0f }

private object MgCurrentActivityHolder {
    private val lock = Any()
    private var current: Activity? = null

    fun set(activity: Activity?) {
        synchronized(lock) {
            current = activity
        }
    }

    fun get(): Activity? {
        synchronized(lock) {
            return current
        }
    }
}

internal fun updateMgCurrentActivity(activity: Activity?) {
    MgCurrentActivityHolder.set(activity)
}

internal fun getMgCurrentActivity(): Activity? {
    return MgCurrentActivityHolder.get()
}

@Composable
fun XiamenDishCard(
    item: DishItem,
    cardWidth: Dp = Dp.Unspecified,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val isPlaceholderStore = item.kind == null && item.images.isEmpty()
    // 关闭状态区分（2026-10-31 用户口径）：
    // · [关闭]     → 维持「压灰」标准（标题灰 + 封面黑白），左上星星换成红色 ×
    // · [原店已关] → **不压灰**：标题正常色、封面彩色，星星照旧
    val isClosed = item.isClosedStore()
    val isPlainClosed = isClosed && item.closedTag != com.sennagiapp.mgaide.ui.tools.XIAMEN_TAG_ORIGINAL_CLOSED
    // 标题一律不带中括号标签（解析时已剥离，这里再兜一层旧缓存/旧书签）
    val displayName = remember(item.name, item.closedTag) { item.xiamenDisplayName() }
    // 关闭店铺的封面统一做黑白（灰度）处理
    val grayscaleFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }
    val cover = item.imageUrl.takeIf { it.isNotBlank() } ?: item.images.firstOrNull { it.isNotBlank() }.orEmpty()
    Card(
        cornerRadius = 16.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        modifier = modifier
            .then(if (cardWidth == Dp.Unspecified) Modifier else Modifier.width(cardWidth))
            .wrapContentHeight()
            // 仅「占位店铺」（数据缺失、无图无 kind）保持不可点；已关闭的店一律可点进去
            .clickable(enabled = !isPlaceholderStore || isClosed) { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(start = 9.dp, top = 9.dp, bottom = 4.dp, end = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                val rating = (item.starRating ?: 0).coerceIn(0, 5)
                val starColor = when {
                    rating >= 5 -> Color(0xFFFFD700)
                    rating == 4 -> Color(0xFFFFE082)
                    rating == 3 -> Color(0xFFFFF59D)
                    else -> MaterialTheme.colorScheme.outlineVariant
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isPlainClosed) {
                        // [关闭]：左上星星换成红色 ×（2026-10-31 用户口径）
                        Text(
                            text = "×",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE53935),
                            modifier = Modifier.padding(end = 2.dp)
                        )
                    } else {
                        repeat(rating) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = starColor,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                val textMeasurer = rememberTextMeasurer()
                val fontScale = LocalConfiguration.current.fontScale
                val textStyle = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    lineHeight = 16.sp
                )

                var availableWidthPx by remember { mutableStateOf(0) }
                val formattedName = remember(displayName, availableWidthPx, fontScale) {
                    if (availableWidthPx <= 0) return@remember displayName
                    val availableWidth = availableWidthPx.coerceAtLeast(1)
                    val measureResult = textMeasurer.measure(
                        text = displayName,
                        style = textStyle,
                        constraints = androidx.compose.ui.unit.Constraints(maxWidth = availableWidth)
                    )

                    if (measureResult.lineCount <= 1) return@remember displayName

                    val fullText = displayName
                    var bestSplitText = fullText
                    var minScore = Float.MAX_VALUE
                    var hasPreferred = false

                    fun cleanBottom(raw: String): String {
                        var s = raw
                        while (s.isNotEmpty() && (s.first().isWhitespace() || !s.first().isLetterOrDigit())) {
                            s = s.drop(1)
                        }
                        return s
                    }

                    fun pickCandidate(
                        top: String,
                        bottomRaw: String,
                        score: Float,
                        requirePreferred: Boolean
                    ) {
                        val bottom = cleanBottom(bottomRaw)
                        if (bottom.isEmpty()) return
                        if (requirePreferred && hasPreferred.not()) {
                            hasPreferred = true
                            minScore = score
                            bestSplitText = "$top\n$bottom"
                            return
                        }
                        if (requirePreferred != hasPreferred) return
                        if (score < minScore) {
                            minScore = score
                            bestSplitText = "$top\n$bottom"
                        }
                    }

                    for (i in 1 until fullText.length) {
                        val top = fullText.substring(0, i)
                        val bottomRaw = fullText.substring(i)
                        val bottom = cleanBottom(bottomRaw)
                        if (bottom.isEmpty()) continue

                        val w1 = textMeasurer.measure(top, style = textStyle).size.width
                        val w2 = textMeasurer.measure(bottom, style = textStyle).size.width

                        if (w1 <= availableWidth && w2 <= availableWidth) {
                            val score = (availableWidth - w2).toFloat()
                            val preferred = (bottom.length - top.length) == 2
                            if (preferred) pickCandidate(top = top, bottomRaw = bottomRaw, score = score, requirePreferred = true)
                            else pickCandidate(top = top, bottomRaw = bottomRaw, score = score, requirePreferred = false)
                        }
                    }

                    if (minScore == Float.MAX_VALUE) {
                        for (i in 1 until fullText.length) {
                            val bottomRaw = fullText.substring(i)
                            val bottom = cleanBottom(bottomRaw)
                            if (bottom.isEmpty()) continue
                            val w2 = textMeasurer.measure(bottom, style = textStyle).size.width
                            if (w2 <= availableWidth) {
                                bestSplitText = "${fullText.substring(0, i)}\n$bottom"
                                break
                            }
                        }
                    }

                    bestSplitText
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onSizeChanged { size -> availableWidthPx = size.width }
                ) {
                    Text(
                        text = formattedName,
                        // 压灰只对 [关闭]；[原店已关] 与正常店铺同色（2026-10-31 用户口径）
                        color = if (isPlaceholderStore || isPlainClosed) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f) else MaterialTheme.colorScheme.onSurface,
                        style = textStyle,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MiuixTheme.colorScheme.surfaceContainer)
            ) {
                if (isPlaceholderStore) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    )
                } else {
                    AsyncImage(
                        model = cover,
                        contentDescription = displayName,
                        contentScale = ContentScale.Crop,
                        // 压灰（黑白封面）只对 [关闭]；[原店已关] 封面彩色（2026-10-31 用户口径）
                        colorFilter = if (isPlainClosed) grayscaleFilter else null,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
fun FlatTabs(
    options: List<String>,
    selectedIndex: Int,
    onOptionSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    variant: TabRowVariant = TabRowVariant.Surface,
) {
    // FlatTabs 默认放置在白色/亮色卡片控件之上（variant = Surface，Miuix 原版配色）；
    // 若调用方实际将其放在灰色背景层之上，可显式传入 TabRowVariant.Background。
    MgaideTabRow(
        tabs = options,
        selectedTabIndex = selectedIndex,
        onTabSelected = onOptionSelected,
        modifier = modifier,
        variant = variant,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MgRadioCard(
    title: String,
    subtitle: String? = null,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: @Composable (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier
            .heightIn(min = 70.dp)
            .clip(RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leading != null) {
                leading()
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            MgCheckbox(
                checked = selected,
                onCheckedChange = null,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
fun BottomFadeOverlay(
    modifier: Modifier = Modifier,
    height: Dp = 52.dp,
    strength: Float = 1f
) {
    val alpha by animateFloatAsState(
        targetValue = strength.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "bottomFadeAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .alpha(alpha)
            .background(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to MaterialTheme.colorScheme.background.copy(alpha = 0f),
                        0.35f to MaterialTheme.colorScheme.background.copy(alpha = 0.25f),
                        0.7f to MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
                        1f to MaterialTheme.colorScheme.background
                    )
                )
            )
    )
}

@Composable
fun MgLoginForm(
    account: String,
    password: String,
    isLoading: Boolean,
    errorText: String?,
    onTermsClick: () -> Unit = {},
    onPrivacyClick: () -> Unit = {},
    onAccountChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var passwordVisible by remember { mutableStateOf(false) }

    // 2026-12-12 用户「登录毛怪俱乐部账户页，如果用户没有输入账户密码就按登录时，
    // 不要在下面显示"请填写账号与密码"，改成栏账号密码输入框亮起红色描边，哪个没输入亮哪个」：
    // 提交时按字段各自判空，把「该亮红框」的字段记下来；用户一开始输入就清掉自己那一侧的标记，
    // 不必等下次提交。
    var accountInvalid by remember { mutableStateOf(false) }
    var passwordInvalid by remember { mutableStateOf(false) }
    val errorColor = MaterialTheme.colorScheme.error
    // ── 描边色（2026-12-12 用户「你并没有成功改回强调色的选中状态，现在是灰色的，
    //    选中会导致两个同时亮起灰色，而且只亮一秒。像是被你改坏了」）──
    //
    // 根因（反编译 miuix `TextFieldDefaults.textFieldColors-RGew2ao` 确认）：
    // 它的默认值走的是**参数位掩码**（字节码里 `iload 9 & 1/2/4` 判"这次传没传"），
    // 只有**不传**这个参数才拿默认的 `Colors.getPrimary()`。
    // 之前写 `borderColor = if (invalid) errorColor else Color.Unspecified` 是错的：
    // `Color.Unspecified` 是一个真实的 0UL 色值，被原样塞进 `TextFieldColors`，
    // 再经 `TextFieldChrome` 里那句 `animateColorAsState(if (focused) borderColor else bg)`
    // 插值 —— 于是"选中亮灰、一秒后动画到无色"，正是用户看到的现象。
    // 正确做法：**显式**给强调色，别指望 Unspecified 当默认。
    val accentBorder = MiuixTheme.colorScheme.primary
    // 空字段提交 → 只亮红框、不出文字；其余错误（网络/凭据错误）仍照旧走下面的文字提示。
    val showTextError = !errorText.isNullOrBlank() && errorText != BlankFieldsError

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TextField(
            value = account,
            onValueChange = {
                accountInvalid = false
                onAccountChange(it)
            },
            label = tr("账号", ja = "アカウント", en = "Account", hk = "帳號"),
            useLabelAsPlaceholder = true,
            singleLine = true,
            // ⚠️ 2026-12-12：这里原来叠了一层手绘 `Modifier.border(1.5.dp, errorColor, ...)`，
            // 与 miuix 自己的描边**同时**绘制 ⇒ 无效态下"两个同时亮起"。删除，描边只由 colors 表达。
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            enabled = !isLoading,
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Text),
            colors = TextFieldDefaults.textFieldColors(
                backgroundColor = MiuixTheme.colorScheme.surfaceContainer,
                // 2026-12-12 用户「怎么把原本的选中强调色描边做成灰色了，颜色改回去」
                // + 「现在是灰色的，选中会导致两个同时亮起灰色」：
                // 无效 → 红；有效 → **显式**强调色（不能用 Color.Unspecified，见上方 accentBorder 注释）。
                borderColor = if (accountInvalid) errorColor else accentBorder,
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        TextField(
            value = password,
            onValueChange = {
                passwordInvalid = false
                onPasswordChange(it)
            },
            label = tr("密码", ja = "パスワード", en = "Password", hk = "密碼"),
            useLabelAsPlaceholder = true,
            singleLine = true,
            // 同上：删除手绘 border，避免与 miuix 描边叠加成"双亮"
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp,
            enabled = !isLoading,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Password),

            trailingIcon = {

                IconButton(

                    onClick = { passwordVisible = !passwordVisible },

                    modifier = Modifier.padding(end = 16.dp)

                ) {

                    Icon(

                        imageVector = if (passwordVisible) MgaideIcons.Hide else MgaideIcons.Show,

                        contentDescription = null,

                        tint = MaterialTheme.colorScheme.onSurfaceVariant

                    )

                }

            },
            colors = TextFieldDefaults.textFieldColors(
                backgroundColor = MiuixTheme.colorScheme.surfaceContainer,
                // 同上：无效红 / 有效**显式**强调色（Unspecified 会被当真色值插值成灰）
                borderColor = if (passwordInvalid) errorColor else accentBorder,
            )
        )

        Spacer(modifier = Modifier.height(24.dp))

        val agreementText = buildAnnotatedString {
            pushStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp))
            append(tr("登录即代表已阅读并同意", ja = "ログインすると以下に同意したものとみなされます", en = "By signing in you agree to", hk = "登入即代表已閱讀並同意"))
            pop()
            pushStringAnnotation(tag = "privacy", annotation = "privacy")
            pushStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium))
            append(tr("《用户隐私协议》", ja = "「プライバシーポリシー」", en = "the Privacy Policy", hk = "《用戶私隱協議》"))
            pop()
            pop()
            pushStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp))
            append(tr("和", ja = "および", en = " and ", hk = "同"))
            pop()
            pushStringAnnotation(tag = "terms", annotation = "terms")
            pushStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium))
            append(tr("《软件使用条款》", ja = "「利用規約」", en = "the Terms of Use", hk = "《軟件使用條款》"))
            pop()
            pop()
        }
        ClickableText(
            text = agreementText,
            modifier = Modifier.fillMaxWidth(),
            onClick = { offset ->
                agreementText.getStringAnnotations(tag = "privacy", start = offset, end = offset)
                    .firstOrNull()
                    ?.let { onPrivacyClick() }
                agreementText.getStringAnnotations(tag = "terms", start = offset, end = offset)
                    .firstOrNull()
                    ?.let { onTermsClick() }
            }
        )
        Spacer(modifier = Modifier.height(24.dp))

        if (showTextError) {
            Text(
                text = errorText.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        Button(
            onClick = {
                // 空字段不上抛：只把对应输入框点亮红框（2026-12-12 用户口径）
                accountInvalid = account.isBlank()
                passwordInvalid = password.isBlank()
                if (!accountInvalid && !passwordInvalid) onSubmit()
            },
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                color = MaterialTheme.colorScheme.primary,
                disabledColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
            ),
            cornerRadius = 20.dp
        ) {
            Text(
                text = if (isLoading) tr("登录中…", ja = "ログイン中…", en = "Signing in…", hk = "登入緊…") else tr("登录", ja = "ログイン", en = "Sign in", hk = "登入"),
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

// ==================== DimPressIndication 暗色遮罩按压效果 ====================

private const val DIM_PRESS_ANIM_DURATION = 120
private const val DIM_PRESS_ALPHA_DELTA = 0.10f

class DimPressIndication(
    private val color: Color = Color.Black,
) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        DimPressIndicationInstance(interactionSource, color)

    override fun hashCode(): Int = color.hashCode()
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DimPressIndication) return false
        return color == other.color
    }

    private class DimPressIndicationInstance(
        private val interactionSource: InteractionSource,
        private val color: Color,
    ) : Modifier.Node(), DrawModifierNode {
        private var isPressed = false
        private val animatedAlpha = Animatable(0f)

        private fun updateState() {
            val targetAlpha = if (isPressed) DIM_PRESS_ALPHA_DELTA else 0f
            coroutineScope.launch {
                animatedAlpha.animateTo(
                    targetValue = targetAlpha,
                    animationSpec = tween(durationMillis = DIM_PRESS_ANIM_DURATION, easing = LinearEasing),
                )
            }
        }

        override fun onAttach() {
            coroutineScope.launch {
                interactionSource.interactions.collect { interaction ->
                    when (interaction) {
                        is PressInteraction.Press -> {
                            isPressed = true
                            updateState()
                        }
                        is PressInteraction.Release, is PressInteraction.Cancel -> {
                            isPressed = false
                            updateState()
                        }
                        else -> {}
                    }
                }
            }
        }

        override fun ContentDrawScope.draw() {
            drawContent()
            drawRect(color = color, alpha = animatedAlpha.value, size = size)
        }
    }
}

// 全局单例实例，避免重复创建
private val DefaultDimPressIndication = DimPressIndication(Color.Black)

@Composable
fun rememberDimPressIndication(color: Color = Color.Black): DimPressIndication {
    return remember(color) { DimPressIndication(color) }
}

@Composable
inline fun Modifier.dimClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: androidx.compose.ui.semantics.Role? = null,
    crossinline onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val indication = rememberDimPressIndication(Color.Black)
    clickable(
        interactionSource = interactionSource,
        indication = indication,
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role,
        onClick = { onClick() }
    )
}

/**
 * 通用空状态 GIF 图（循环播放）+ 文案
 *
 * @param message 空状态提示文案
 * @param gifSize GIF 尺寸
 * @param drawableRes GIF 资源 ID（需为 AnimatedImageDrawable，如 WebP/GIF）
 */
@Composable
fun NoneStateGif(
    message: String,
    modifier: Modifier = Modifier,
    gifSize: androidx.compose.ui.unit.Dp = 120.dp,
    drawableRes: Int = R.drawable.none_state
) {
    val context = LocalContext.current
    Column(
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        val drawable = remember(context) {
            try {
                val source = android.graphics.ImageDecoder.createSource(context.resources, drawableRes)
                android.graphics.ImageDecoder.decodeDrawable(source) { _, _, _ -> }
            } catch (_: Throwable) {
                null
            }
        }
        if (drawable != null) {
            AndroidView(
                factory = { ctx ->
                    android.widget.ImageView(ctx).apply {
                        setImageDrawable(drawable)
                        if (drawable is android.graphics.drawable.AnimatedImageDrawable) {
                            drawable.repeatCount = android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE
                            drawable.start()
                        }
                    }
                },
                modifier = Modifier.size(gifSize),
                update = {
                    val anim = drawable as? android.graphics.drawable.AnimatedImageDrawable ?: return@AndroidView
                    if (!anim.isRunning) {
                        anim.repeatCount = android.graphics.drawable.AnimatedImageDrawable.REPEAT_INFINITE
                        anim.start()
                    }
                }
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * 全应用统一的带轮廓(capsule) TabRow 组件。
 *
 * 外观 100% 复用 Miuix 的 TabRowWithContour（squircle 形状 + 5.dp contour 留白 + body2 字号文字），
 * 仅把指示滑块动画由库默认的 `tween(200, LinearEasing)` 换成 `spring`，
 * 从而获得与曲库子 Tab「常规/活动/切片」一致的非线性（不僵硬）手感。
 *
 * 为什么不直接用 Miuix 的 TabRowWithContour：它的指示滑块动画由库内部控制、外部无法定制，观感偏硬。
 *
 * 场景识别（[variant] 决定配色，调用方必须根据实际放置的背景显式指定）：
 * - [TabRowVariant.Surface]：放置在白色/亮色卡片控件之上（如 FlatTabs 放在 surface 卡片内）。
 *   采用 Miuix 原版配色——轨道 `surface`(亮)、滑块 `surfaceContainer`(灰)、
 *   未选文字 `onSurfaceVariantSummary`(浅)、选中文字 `onBackground`(深)。
 * - [TabRowVariant.Background]：直接放置在页面灰色背景层之上（如首页、排序栏、FM 季 Tab）。
 *   需将四个色对称互换（反相）——轨道 `surfaceContainer`(深灰)、滑块 `surface`(亮)、
 *   未选文字 `onBackground`(深)、选中文字 `onSurfaceVariantSummary`(浅)，
 *   否则滑块会糊在灰底上看不清。
 *
 * 注：Miuix 的 TabRowColors.backgroundColor()/contentColor() 是 internal，跨模块不可访问，
 * 故这里直接取 MiuixTheme.colorScheme 的对应色（与 TabRowDefaults.tabRowColors() 默认值一致）。
 */
enum class TabRowVariant {
    /** 放在白色/亮色卡片控件之上：Miuix 原版配色（亮轨道 + 灰滑块）。 */
    Surface,

    /** 放在页面灰色背景层之上：四个色对称互换（反相）配色。 */
    Background,
}

@Composable
fun MgaideTabRow(
    tabs: List<String>,
    selectedTabIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    variant: TabRowVariant = TabRowVariant.Background,
    /** 非 null 时完全接管配色（如播放页等非主题背景场景：控件色跟随页面文字色），variant 失效。 */
    colorsOverride: TabRowColors? = null,
    minWidth: Dp = TabRowDefaults.TabRowWithContourMinWidth,
    maxWidth: Dp = TabRowDefaults.TabRowWithContourMaxWidth,
    height: Dp = TabRowDefaults.TabRowWithContourHeight,
    cornerRadius: Dp = TabRowDefaults.TabRowWithContourCornerRadius,
    itemSpacing: Dp = 5.dp,
    contentAlignment: Alignment = Alignment.Center,
    listState: LazyListState? = null,
    interactionSource: MutableInteractionSource? = null,
) {
    val currentOnTabSelected by rememberUpdatedState(onTabSelected)

    // 切换选项时触发轻量震动反馈（首次组合不震，仅真正切换时震）。
    val haptic = LocalHapticFeedback.current
    var lastHapticTabIndex by remember { mutableIntStateOf(-1) }
    LaunchedEffect(selectedTabIndex) {
        if (lastHapticTabIndex != -1 && lastHapticTabIndex != selectedTabIndex) {
            haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        }
        lastHapticTabIndex = selectedTabIndex
    }

    val contourPadding = 5.dp
    val outerCornerRadius = cornerRadius + contourPadding

    // 场景识别：外部配色优先，否则按 variant 选择配色
    val colors = colorsOverride ?: when (variant) {
        // 卡片之上：Miuix 原版配色（亮轨道 + 灰滑块）
        TabRowVariant.Surface -> TabRowColors(
            unselectedBg = MiuixTheme.colorScheme.surface,
            selectedBg = MiuixTheme.colorScheme.surfaceContainer,
            unselectedText = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            selectedText = MiuixTheme.colorScheme.onBackground,
        )
        // 背景层之上：反相配色（深灰轨道 + 亮滑块），否则滑块糊在灰底看不见
        TabRowVariant.Background -> TabRowColors(
            unselectedBg = MiuixTheme.colorScheme.surfaceContainer,
            selectedBg = MiuixTheme.colorScheme.surface,
            unselectedText = MiuixTheme.colorScheme.onBackground,
            selectedText = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .then(modifier)
            .height(height),
    ) {
        val lazyRowAvailableWidth = this.maxWidth - (contourPadding * 2)
        val config = rememberTabRowConfig(
            tabs = tabs,
            minWidth = minWidth,
            maxWidth = maxWidth,
            cornerRadius = cornerRadius,
            spacing = itemSpacing,
            lazyRowAvailableWidth = lazyRowAvailableWidth,
            listState = listState,
        )
        val density = LocalDensity.current
        val tabWidthPx = with(density) { config.tabWidth.toPx() }
        val spacingPx = with(density) { itemSpacing.toPx() }
        val indicatorOffset = remember { Animatable(0f) }
        val availableWidth = this.maxWidth
        var lastSettledSelectedTabIndex by remember(config.listState) { mutableIntStateOf(-1) }

        LaunchedEffect(selectedTabIndex, tabWidthPx, spacingPx) {
            val target = selectedTabIndex * (tabWidthPx + spacingPx)
            if (lastSettledSelectedTabIndex < 0 || lastSettledSelectedTabIndex == selectedTabIndex) {
                indicatorOffset.snapTo(target)
            } else {
                // 原 Miuix：tween(200, easing = LinearEasing) —— 线性、僵硬。
                // 改为 spring：非线性（不僵硬）手感。
                indicatorOffset.animateTo(target, spring(stiffness = Spring.StiffnessMediumLow))
            }
        }

        LaunchedEffect(selectedTabIndex, availableWidth, config.listState, config.tabWidth) {
            val centerOffset = (availableWidth - (contourPadding * 2) - config.tabWidth) / 2
            val offsetPx = with(density) { -centerOffset.toPx() }.fastRoundToInt()
            if (lastSettledSelectedTabIndex < 0 || lastSettledSelectedTabIndex == selectedTabIndex) {
                config.listState.scrollToItem(selectedTabIndex, offsetPx)
            } else {
                config.listState.animateScrollToItem(selectedTabIndex, offsetPx)
            }
            lastSettledSelectedTabIndex = selectedTabIndex
        }

        val scrollOffset by remember {
            derivedStateOf {
                val state = config.listState
                val firstIndex = state.firstVisibleItemIndex
                val firstOffset = state.firstVisibleItemScrollOffset
                firstIndex * (tabWidthPx + spacingPx) + firstOffset
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .squircleBackground(color = colors.unselectedBg, cornerRadius = outerCornerRadius)
                .padding(contourPadding),
        ) {
            Box(
                Modifier
                    .offset { IntOffset((indicatorOffset.value - scrollOffset).fastRoundToInt(), 0) }
                    .width(config.tabWidth)
                    .fillMaxHeight()
                    .squircleBackground(color = colors.selectedBg, cornerRadius = config.cornerRadius),
            )
            LazyRow(
                state = config.listState,
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { collectionInfo = CollectionInfo(rowCount = 1, columnCount = tabs.size) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                overscrollEffect = null,
            ) {
                itemsIndexed(tabs) { index, tabText ->
                    TabItemWithContour(
                        text = tabText,
                        index = index,
                        isSelected = selectedTabIndex == index,
                        onClick = { currentOnTabSelected.invoke(index) },
                        cornerRadius = config.cornerRadius,
                        width = config.tabWidth,
                        color = if (selectedTabIndex == index) colors.selectedText else colors.unselectedText,
                        contentAlignment = contentAlignment,
                        interactionSource = interactionSource,
                    )
                }
            }
        }
    }
}

@Composable
private fun TabItemWithContour(
    text: String,
    index: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
    cornerRadius: Dp,
    width: Dp,
    color: Color = Color.Unspecified,
    contentAlignment: Alignment = Alignment.Center,
    interactionSource: MutableInteractionSource? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .width(width)
            // tab 仅承载选中态指示，不做任何按压反馈（miuix 压暗/原生水波纹均不需要）
            .selectable(
                selected = isSelected,
                onClick = onClick,
                role = Role.Tab,
                interactionSource = interactionSource,
                indication = null,
            )
            .semantics {
                collectionItemInfo = CollectionItemInfo(
                    rowIndex = 0,
                    rowSpan = 1,
                    columnIndex = index,
                    columnSpan = 1,
                )
            },
        contentAlignment = contentAlignment,
    ) {
        Text(
            text = text,
            color = color,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            fontSize = MiuixTheme.textStyles.body2.fontSize,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

data class TabRowColors(
    val unselectedBg: Color,
    val selectedBg: Color,
    val unselectedText: Color,
    val selectedText: Color,
)

private data class TabRowConfig(
    val tabWidth: Dp,
    val cornerRadius: Dp,
    val listState: LazyListState,
)

@Composable
private fun rememberTabRowConfig(
    tabs: List<String>,
    minWidth: Dp,
    maxWidth: Dp,
    cornerRadius: Dp,
    spacing: Dp,
    lazyRowAvailableWidth: Dp,
    listState: LazyListState? = null,
): TabRowConfig {
    val resolvedListState = listState ?: rememberLazyListState()
    val tabWidth = remember(tabs.size, minWidth, maxWidth, lazyRowAvailableWidth, spacing) {
        calculateTabWidth(tabs.size, minWidth, maxWidth, spacing, lazyRowAvailableWidth)
    }
    return TabRowConfig(tabWidth, cornerRadius, resolvedListState)
}

private fun calculateTabWidth(
    tabCount: Int,
    minWidth: Dp,
    maxWidth: Dp,
    spacing: Dp,
    availableWidth: Dp,
): Dp {
    if (tabCount == 0) return minWidth

    val totalSpacing = if (tabCount > 1) spacing * (tabCount - 1) else 0.dp
    val contentWidth = availableWidth - totalSpacing

    return if (contentWidth <= 0.dp) {
        minWidth
    } else {
        val idealWidth = contentWidth / tabCount
        when {
            idealWidth < minWidth -> minWidth

            idealWidth > maxWidth -> {
                val totalMaxWidth = maxWidth * tabCount + totalSpacing
                if (totalMaxWidth < availableWidth) {
                    idealWidth
                } else {
                    maxWidth
                }
            }

            else -> idealWidth
        }
    }
}
