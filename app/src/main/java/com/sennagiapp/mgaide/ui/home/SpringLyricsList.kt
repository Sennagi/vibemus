package com.sennagiapp.mgaide.ui.home

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.times
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.utils.LrcEntry
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Text

/**
 * AMLL 风格弹簧滚动歌词列表（自绘绝对定位布局 + 每行独立弹簧）。
 *
 * 动效策略移植自对 AMLL core 公开行为的观察，代码为原创 Compose 实现：
 * - 每行独立位置弹簧，换行/进度跳转/切歌统一自顶向下按 50ms/行排队生效
 *   形成波浪，焦点行之后的步长每行 ×1/1.05 递减收拢。
 * - 弹簧参数随「当前行与上一行的时间间隔」动态调整（ζ≈1.16 轻微过阻尼，
 *   快而柔、无过冲）；首行使用慢速软弹簧（ζ≈0.83）。
 * - 景深靠模糊而非透明度：按距焦点的档数线性增强（每档 3dp，不设上限），
 *   焦点行 0；手动浏览（偏离锚点）期间全部行保持清晰。
 * - 非焦点行缩放 98%（入场 600ms / 出场 300ms，缓动不同），暂停时恢复 100%。
 * - 非焦点行文字 alpha 0.4，焦点行 1.0。
 * - 译文亮度按整行 alpha 归一化，使其绝对亮度不随焦点浮动；行内边距按有无
 *   译文切换（12/16dp）。
 *
 * 上述[呈现规格]（亮度/缩放/模糊/译文/内边距/边缘渐隐）集中在
 * [com.sennagiapp.mgaide.ui.home.LyricPresentationSpec]，其中数项移植自
 * Melox 的 LyricsView.kt（Apache-2.0，改动已在其文件头声明）。
 * 本文件保留 MGAide 自己的交互体系：拖动跟手、惯性、橡皮筋越界、逐行波浪
 * stagger、按压反馈、逐字扫过、点击 seek。
 * - 手势：拖动直接跟手（绕过弹簧），松手带速度惯性滑行（指数衰减）；
 *   首行顶/末行底拉到容器中部即临界，越过临界进入橡皮筋阻力区（最多 140px），
 *   松手或滑行撞界快速回弹到临界，停止 [resumeDelayMs] 后弹簧归位锚点；
 *   可见范围随拖动/惯性偏移扩展，滑多远都有行可显示；
 *   点击任意歌词行触发 [onLineClick]（跳到该句进度），按压时整句文字亮起、松手淡出；
 *   长按「行内文字之外的空白」（文字右侧留白、行上下内边距、短句的行尾余宽）触发
 *   [onLongPress]；落在文字上不触发，且长按成立后不再补发点击（不会误 seek）；
 *   容器整体裁剪到自身边界，越界行不绘制也不响应点击。
 * - 载入/切歌：新歌词行从目标位下方一屏处起步，走同一套级联弹簧逐行入场。
 *   手动浏览（偏离锚点）期间换行不触发级联/缩放动画，仅新焦点行亮起，回归后静默对齐。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SpringLyricsList(
    lines: List<LrcEntry>,
    currentIndex: Int,
    // 逐字进度以 State 下发：仅在 draw 期读取，逐帧更新不触发重组
    progressState: androidx.compose.runtime.State<Long>,
    isPlaying: Boolean,
    karaokeEnabled: Boolean,
    // 逐字辉光泛光（外观弹窗「辉光歌词」，默认开）：false 时逐字路径不画泛光层
    glowEnabled: Boolean = true,
    // 歌词文字基色：默认白色（深色沉浸背景）；浅色模式播放页传深色强调色，
    // 副标题/逐字未唱部分按此基色的 alpha 分层
    textColor: Color = Color.White,
    onLineClick: ((LrcEntry) -> Unit)? = null,
    modifier: Modifier = Modifier,
    alignPosition: Float = 0.35f,
    mainFontSize: TextUnit = 26.sp,
    mainLineHeight: TextUnit = 36.sp,
    subFontSize: TextUnit = 20.sp,
    subLineHeight: TextUnit = 28.sp,
    // 主歌词字重（2026-10-29 编辑面板「歌词粗细」）：默认 Bold 保持现渲染口径
    mainFontWeight: androidx.compose.ui.text.font.FontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
    // 行间距缩放（2026-10-30 字号联动行距，Melox lyricLineVerticalPaddingDp 口径）：
    // 调字号时行间垂直留白按 1f + (字号缩放-1f)*0.25f 联动放大/缩小，避免字大了行距挤
    lineSpacingScale: Float = 1f,
    contentStartPadding: Dp = 32.dp,
    contentEndPadding: Dp = 32.dp,
    subSpacing: Dp = 4.dp,
    contentHorizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
    textAlign: TextAlign = TextAlign.Center,
    subTextAlign: TextAlign = TextAlign.Center,
    transformOrigin: TransformOrigin = TransformOrigin(0.5f, 0.5f),
    resumeDelayMs: Long = 1000L,
    edgeFade: Boolean = false,
    // 渐隐带厚度（dp）：默认 100，背屏精简模式收窄到 2（LYRIC_EDGE_FADE_COMPACT_DP）
    edgeFadeDp: Float = LYRIC_EDGE_FADE_DP,
    lyricBlurEnabled: Boolean = true,
    // 翻译显隐（Melox 口径）：数据不动（行列表永不重建、无重载/无入场动画），
    // 译文用「高度展开 + 淡入淡出」过渡。false 时行高按动画进度收缩。
    translationEnabled: Boolean = true,
    // 长按「行内文字之外的空白」回调：播放页用它进编辑模式。
    // 落在文字命中框内不触发（用户口径：歌词本身不改手势语义），只当普通按压；
    // 与点击互斥——combinedClickable 判定长按后不再补发 onClick，所以长按不会误 seek。
    onLongPress: (() -> Unit)? = null,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val haptic = LocalHapticFeedback.current
    // 记忆化：手势 lambda 每次重组新建会打断 pointerInput/combinedClickable 的稳定性
    val longPressAction: (() -> Unit)? = remember(onLongPress, haptic) {
        onLongPress?.let { callback ->
            {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                callback()
            }
        }
    }

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val containerW = containerSize.width
    val containerH = containerSize.height

    var manualOffset by remember { mutableFloatStateOf(0f) }
    // 本轮拖动的累计位移（未加阻力）：橡皮筋回程 1:1 释放，不做「越拉越难拉回」的粘滞
    var rawDrag by remember { mutableFloatStateOf(0f) }
    val returnOffset = remember { Animatable(0f) }
    val dragMin = remember { mutableFloatStateOf(0f) }
    val dragMax = remember { mutableFloatStateOf(0f) }
    // 手动浏览态：列表偏离锚点（拖动/惯性/归位中）——期间全部行保持清晰，
    // 归位完成（焦点回归）后才恢复景深模糊
    val isDisplaced = abs(manualOffset) > 0.5f || abs(returnOffset.value) > 0.5f

    // 每行测量高度 + 前缀和（等价 AMLL LayoutCalculator 的测高排版）
    // 键必须含字号/行距/字重：只按行数据与容器宽记忆，改字号档位后测高会停在旧字号，
    // 行锚点比实际排出来的矮一行，下一行就压到本行第二行上（与逐字漏底同一类错位）
    val layout = remember(
        lines,
        containerW,
        density.fontScale,
        lineSpacingScale,
        mainFontSize,
        mainLineHeight,
        mainFontWeight,
    ) {
        if (containerW <= 0) null else {
            val contentWidth = with(density) {
                (containerW - (contentStartPadding + contentEndPadding).toPx()).roundToInt().coerceAtLeast(1)
            }
            measureLineHeights(
                lines = lines,
                textMeasurer = textMeasurer,
                contentWidthPx = contentWidth,
                mainStyle = TextStyle(
                    fontSize = mainFontSize,
                    lineHeight = mainLineHeight,
                    fontWeight = mainFontWeight
                ),
                subStyle = TextStyle(
                    fontSize = subFontSize,
                    lineHeight = subLineHeight,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Normal
                ),
                paddingWithSubPx = with(density) { (LYRIC_LINE_PADDING_WITH_SUB * lineSpacingScale).toPx() },
                paddingNoSubPx = with(density) { (LYRIC_LINE_PADDING_NO_SUB * lineSpacingScale).toPx() },
                subGapPx = with(density) { subSpacing.toPx() }
            )
        }
    }

    val posY = remember(lines) { List(lines.size) { Animatable(OFFSCREEN_Y) } }
    val scales = remember(lines) { List(lines.size) { Animatable(1f) } }
    val lineAlphas = remember(lines) { List(lines.size) { Animatable(LYRIC_INACTIVE_TEXT_ALPHA) } }
    val blurs = remember(lines) { List(lines.size) { Animatable(0f) } }

    var lastLines by remember { mutableStateOf<List<LrcEntry>?>(null) }
    var lastK by remember { mutableStateOf(Int.MIN_VALUE) }
    // 波浪时间线：换行级联被打断时按原定时刻续走，避免行在 stagger 延迟里冻结堆积
    var waveStartNanos by remember(lines) { mutableLongStateOf(0L) }
    var waveSpanNanos by remember(lines) { mutableLongStateOf(0L) }

    // 翻译显隐动画（移植自 Melox LyricTranslationMotion，Apache-2.0）：
    // expansion = 临界阻尼弹簧（带速度续接，来回拨开关不重启进度），
    // opacity = 180ms LinearOutSlowIn 淡入淡出。两个 Animatable 只在
    // 布局/绘制阶段 lambda 里读取（Modifier.layout / offset / graphicsLayer），
    // 动画全程零重组 —— 行列表不重建，这正是「开关翻译不重载」的关键。
    val translationMotion = remember { LyricTranslationMotion(translationEnabled) }
    LaunchedEffect(translationEnabled, lines) {
        if (lines.any { !it.subText.isNullOrBlank() }) {
            translationMotion.transitionTo(translationEnabled)
        }
    }

    fun focalCenter(layout: LyricsLayout, k: Int): Float =
        layout.prefix[k] + layout.heights[k] / 2f

    fun targetY(layout: LyricsLayout, i: Int, k: Int): Float =
        containerH * alignPosition - focalCenter(layout, k) + layout.prefix[i]

    fun visibleRange(layout: LyricsLayout, k: Int, offset: Float = 0f): IntRange {
        val n = layout.heights.size
        val base = containerH * alignPosition - focalCenter(layout, k) + offset
        val margin = containerH * 0.5f + 300f
        var s = 0
        while (s < n && base + layout.prefix[s] + layout.heights[s] < -margin) s++
        var e = n - 1
        while (e >= s && base + layout.prefix[e] > containerH + margin) e--
        return if (s > e) k..k else s..e
    }

    // 拖动临界：首行顶/末行底最多拉到容器中部（屏幕中间位），越过临界进入橡皮筋阻力区，
    // 松手或惯性撞界都会快速回弹到临界，之后按 [resumeDelayMs] 延迟弹簧归位锚点
    SideEffect {
        val l = layout
        if (l != null && containerH > 0 && lines.isNotEmpty()) {
            val k = currentIndex.coerceIn(0, lines.size - 1)
            val fc = focalCenter(l, k)
            val midBias = containerH * (0.5f - alignPosition)
            dragMax.floatValue = max(0f, fc + midBias)
            dragMin.floatValue = min(0f, fc - l.totalHeight + midBias)
        }
    }

    // 松手惯性滑行：指数衰减（越界由渲染处截停），停止后 [resumeDelayMs] 弹簧归位。
    // 再次按下会取消惯性并把已有偏移并入跟手偏移，实现平滑接管。
    val scope = rememberCoroutineScope()
    val velocityTracker = remember { VelocityTracker() }
    var flingJob by remember { mutableStateOf<Job?>(null) }
    val decay = remember { exponentialDecay<Float>() }

    fun startFling(initialVelocity: Float) {
        flingJob?.cancel()
        flingJob = scope.launch {
            // 跟手偏移并入惯性偏移（总偏移不变，无跳变）
            returnOffset.snapTo(returnOffset.value + manualOffset)
            manualOffset = 0f
            val min = dragMin.floatValue
            val max = dragMax.floatValue
            val cur = returnOffset.value
            if (cur > max || cur < min) {
                // 在橡皮筋区松手：快速弹回临界点
                returnOffset.animateTo(cur.coerceIn(min, max), spring(dampingRatio = 0.9f, stiffness = 400f))
            } else if (abs(initialVelocity) > FLING_MIN_VELOCITY) {
                // 惯性滑行：越过临界的瞬间截停，并快速回弹到临界
                val decayJob = launch { returnOffset.animateDecay(initialVelocity, decay) }
                while (decayJob.isActive) {
                    val v = returnOffset.value
                    if (v > max || v < min) {
                        decayJob.cancel()
                        returnOffset.snapTo(v)
                        returnOffset.animateTo(v.coerceIn(min, max), spring(dampingRatio = 0.9f, stiffness = 300f))
                        break
                    }
                    withFrameNanos { }
                }
                decayJob.join()
            }
            delay(resumeDelayMs)
            returnOffset.animateTo(0f, spring(dampingRatio = 0.8333f, stiffness = 100f))
        }
    }

    // 位置弹簧：换行 / 进度跳转 / 切歌统一走同一套动态弹簧 + 波浪 stagger。
    // 波浪与运动方向镜像：前进（index 增）自顶向下，回退（index 减）自底向上。
    // 手动浏览（偏离锚点）期间不触发级联：行保持原位不跳动，仅记账，
    // 焦点回归后按「无位移差」静默对齐（随归位弹簧一起滑回）。
    LaunchedEffect(lines, currentIndex, layout, containerH, isDisplaced) {
        val l = layout
        if (containerH <= 0 || l == null || lines.isEmpty()) return@LaunchedEffect
        val n = lines.size
        val k = currentIndex.coerceIn(0, n - 1)
        val isRebuild = lastLines !== lines

        if (isDisplaced) {
            if (isRebuild) {
                // 浏览中切歌：直接就位到锚点排版（渲染时叠加浏览偏移），无入场动画
                for (i in 0 until n) posY[i].snapTo(targetY(l, i, k))
                lastK = k
            } else if (manualOffset == 0f && lastK in 0 until n && lastK != k) {
                // 浏览中换行（点按 seek / 进度条跳转 / 自动换行）：posY 平移到新锚点、
                // 浏览偏移反向平移，所有行的屏幕位置保持不变（无跳变），随后照常
                // resume 归位到新锚点。若不平移，posY 仍锚定旧行而渲染的组合范围按
                // 新行计算，可见行与组合集合错位，远距离 seek 后整屏会“飞空”，
                // 直到下次换行触发级联才恢复——已修。
                val shift = focalCenter(l, lastK) - focalCenter(l, k)
                for (i in 0 until n) posY[i].snapTo(posY[i].value + shift)
                returnOffset.snapTo(returnOffset.value - shift)
                startFling(0f)
                lastK = k
            }
            // manualOffset != 0（拖动进行中）不记账 lastK：posY 锚定行保持不变，
            // 拖动结束后的下一次换行仍从真实锚点平移
            lastLines = lines
            return@LaunchedEffect
        }

        val range = visibleRange(l, k)
        val delta = if (isRebuild || lastK == Int.MIN_VALUE) 0 else k - lastK

        if (isRebuild) {
            // 切歌/载入：新列表的行从目标位下方一屏处起步，随后走正常级联逐行入场
            for (i in 0 until n) {
                val target = targetY(l, i, k)
                posY[i].snapTo(if (i in range) target + containerH else target)
            }
        } else {
            // 不在新可见范围的行直接就位到新目标：它们最终都在屏幕外，若不清位，
            // 会以旧位置冻结在屏幕上（旧焦点行原地处不动）并和新级联的行叠在一起，
            // 远距离 seek 后的“堆在一起/方向错乱”就是它
            for (i in 0 until n) {
                if (i !in range) posY[i].snapTo(targetY(l, i, k))
            }
        }

        val nowNanos = System.nanoTime()
        val continueWave = waveStartNanos != 0L && nowNanos - waveStartNanos < waveSpanNanos
        if (!continueWave) waveStartNanos = nowNanos

        val spec = posYSpring(lines, k)
        val backward = delta < 0
        val order: IntProgression = if (backward) range.reversed() else range
        var delayMs = 0f
        var base = STAGGER_BASE_MS
        for (i in order) {
            // 绝对时间线排队：slot = 波浪起点 + 该行位次延迟；被打断重排时，
            // 已过号的行 remaining=0 立即续走（不冻结），未到号的行按原时刻触发
            val slotNanos = waveStartNanos + (delayMs * 1_000_000f).toLong()
            val remainingMs = ((slotNanos - nowNanos) / 1_000_000f).coerceAtLeast(0f)
            val target = targetY(l, i, k)
            launch {
                if (remainingMs > 1f) delay(remainingMs.toLong())
                posY[i].animateTo(target, spec)
            }
            val pastFocal = if (backward) i <= k else i >= k
            delayMs += base
            if (pastFocal) base /= STAGGER_DECAY
        }
        waveSpanNanos = (delayMs * 1_000_000f).toLong()
        lastLines = lines
        lastK = k
    }

    // 景深模糊：焦点行 0，其余按距焦点的档数（每档 LYRIC_BLUR_DP_PER_STEP，不设上限
    // —— 上限会把远处各行抹成同一档、景深塌掉）；手动浏览（偏离锚点）期间全部行
    // 保持清晰，归位完成后再恢复，避免松手后还在浏览时就糊掉、找不到滚到哪一行。
    // lyricBlurEnabled 必须进 key：开关一拨就重算全表模糊，否则要等下一次换行
    // （currentIndex 变化）才生效
    LaunchedEffect(lines, currentIndex, isDisplaced, lyricBlurEnabled) {
        if (lines.isEmpty()) return@LaunchedEffect
        val k = currentIndex.coerceIn(0, lines.size - 1)
        for (i in lines.indices) {
            val target = lyricBlurRadiusTarget(
                lyricBlurEnabled = lyricBlurEnabled,
                distanceFromFocus = abs(i - k),
                isUserBrowsingLyrics = isDisplaced
            )
            launch { blurs[i].animateTo(target, tween(LYRIC_BLUR_DURATION_MS)) }
        }
    }

    // 文字亮度：焦点行满亮，其余 LYRIC_INACTIVE_TEXT_ALPHA
    LaunchedEffect(lines, currentIndex) {
        if (lines.isEmpty()) return@LaunchedEffect
        val k = currentIndex.coerceIn(0, lines.size - 1)
        for (i in lines.indices) {
            launch { lineAlphas[i].animateTo(lyricLineAlphaTarget(i == k), tween(LYRIC_FOCUS_ALPHA_DURATION_MS)) }
        }
    }

    // 缩放：播放中非焦点行略缩，焦点行/暂停时 100%。
    // 入场慢、出场快（上游同一套时长与缓动），让新焦点行「长上来」而不是弹上来。
    // 浏览期间不缩放（避免行微动），回归后再对齐
    LaunchedEffect(lines, currentIndex, isPlaying, isDisplaced) {
        if (lines.isEmpty() || isDisplaced) return@LaunchedEffect
        val k = currentIndex.coerceIn(0, lines.size - 1)
        for (i in lines.indices) {
            val focused = i == k
            val spec = tween<Float>(
                durationMillis = lyricFocusScaleDurationMs(focused),
                easing = if (focused) LinearOutSlowInEasing else EaseInOut
            )
            launch { scales[i].animateTo(lyricLineScaleTarget(focused, isPlaying), spec) }
        }
    }

    Box(
        modifier
            .onSizeChanged { containerSize = it }
            // 裁剪到容器边界：Compose 默认不裁剪，锚点上/下方的行会画出容器外，
            // 压在头部播放按钮上（绘制 + 命中测试都越界），点按钮会同时触发歌词 seek
            .clipToBounds()
            .then(
                if (edgeFade) Modifier
                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                    .drawWithContent {
                        drawContent()
                        // 固定厚度渐隐（非百分比）：百分比在大屏上会吃掉过多可读区，
                        // 在矮容器里又几乎看不见；固定 dp 才能让淡出带厚度跨尺寸一致
                        val fade = lyricEdgeFadeFraction(
                            containerHeightPx = size.height,
                            fadePx = edgeFadeDp.dp.toPx()
                        )
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Transparent,
                                fade to Color.White,
                                1f - fade to Color.White,
                                1f to Color.Transparent
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
                else Modifier
            )
            .pointerInput(lines) {
                detectVerticalDragGestures(
                    onDragStart = {
                        // 接管进行中的惯性/归位：冻结偏移，从当前位置继续跟手（松手时再并入）
                        flingJob?.cancel()
                        velocityTracker.resetTracking()
                        // 若惯性停在临界之外（回弹中被按住）：从临界点继续累计，
                        // 显示本就被截停在临界附近，无跳变
                        rawDrag = returnOffset.value
                            .coerceIn(dragMin.floatValue, dragMax.floatValue) - returnOffset.value
                        manualOffset = 0f
                    },
                    onDragEnd = {
                        startFling(velocityTracker.calculateVelocity().y)
                    },
                    onDragCancel = {
                        startFling(0f)
                    },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                        rawDrag += dragAmount
                        // 以「冻结的惯性偏移 + 累计拖动」为原始位置；
                        // 越过临界后进入橡皮筋：阻力系数 0.25、最多 140px
                        val base = returnOffset.value
                        val raw = base + rawDrag
                        val min = dragMin.floatValue
                        val max = dragMax.floatValue
                        manualOffset = when {
                            raw > max ->
                                max + ((raw - max) * OVERSCROLL_RUBBER).coerceAtMost(OVERSCROLL_MAX) - base
                            raw < min ->
                                min - ((min - raw) * OVERSCROLL_RUBBER).coerceAtMost(OVERSCROLL_MAX) - base
                            else -> raw - base
                        }
                    }
                )
            }
    ) {
        val l = layout ?: return@Box
        if (containerH <= 0 || lines.isEmpty()) return@Box
        val k = currentIndex.coerceIn(0, lines.size - 1)
        // 拖动/惯性偏移必须参与可见范围计算：滑离当前行超过预载边距后，
        // 远处行才会被组合出来（否则整屏空白——「拉出空白」的根因）
        val dragOffset = (manualOffset + returnOffset.value).coerceIn(
            dragMin.floatValue - OVERSCROLL_MAX,
            dragMax.floatValue + OVERSCROLL_MAX
        )
        val range = visibleRange(l, k, dragOffset)

        // 文字命中框的横向起点：行内 Column 从 contentStartPadding 起排，宽度包住文字本身
        val startPadPx = with(density) { contentStartPadding.toPx() }
        val endPadPx = with(density) { contentEndPadding.toPx() }
        for (i in range) {
            val line = lines[i]
            val isCurrent = i == k
            val lineInteraction = remember(line) { MutableInteractionSource() }
            val pressBoost = remember(line) { Animatable(0f) }
            // 长按落点（行本地坐标）：只有落在文字框之外才进编辑模式，命中文字本身不响应
            val pressX = remember(line) { mutableFloatStateOf(Float.NaN) }
            val pressY = remember(line) { mutableFloatStateOf(Float.NaN) }
            val hasSub = !line.subText.isNullOrBlank()
            // 行内边距随有无译文切换（有译文时收窄）。必须与 measureLineHeights
            // 用同一判据（含 lineSpacingScale），否则每行的实际高度与锚点排版对不上，
            // 逐行累积错位
            val verticalPadding =
                (if (hasSub) LYRIC_LINE_PADDING_WITH_SUB else LYRIC_LINE_PADDING_NO_SUB) * lineSpacingScale
            val padPx = with(density) { verticalPadding.toPx() }
            // 文字框（行本地坐标）：x 取实宽（原文/译文取宽者），y 扣掉上下内边距。
            // 居中模式下文字块在行内水平居中，命中框跟着右移半个剩余宽（2026-10-30 歌词居中修复）
            val textLeft = if (contentHorizontalAlignment == Alignment.CenterHorizontally) {
                startPadPx + ((containerW - startPadPx - endPadPx).coerceAtLeast(0f) - l.textWidths[i])
                    .coerceAtLeast(0f) / 2f
            } else {
                startPadPx
            }
            val textRight = textLeft + l.textWidths[i]
            val textTop = padPx
            val textBottom = (l.heights[i] - padPx).coerceAtLeast(textTop)
            val rowLongPress: (() -> Unit)? = longPressAction?.let { action ->
                {
                    val x = pressX.floatValue
                    val y = pressY.floatValue
                    val onText = x >= textLeft && x <= textRight && y >= textTop && y <= textBottom
                    if (!onText) action()
                }
            }
            // 按压反馈：按住整句文字亮起，松手/取消淡出；新事件打断旧动画（快速淡入淡出）
            LaunchedEffect(lineInteraction) {
                lineInteraction.interactions.collect { interaction ->
                    when (interaction) {
                        is PressInteraction.Press ->
                            launch { pressBoost.animateTo(1f, tween(90)) }
                        is PressInteraction.Release, is PressInteraction.Cancel ->
                            launch { pressBoost.animateTo(0f, tween(180)) }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    // 翻译折叠（Melox 口径）：有译文的行在布局阶段按 expansion 收缩
                    // 自身高度（译文 + 行间距 + 内边距差），内容上移让上边距同步收窄。
                    // 全展开时短路，不给行套额外开销。folded 部分靠 opacity 归零隐没
                    // （与 Melox AuxiliaryLyricText 同策略，不做像素级裁剪）。
                    .then(
                        if (hasSub) Modifier.layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val e = translationMotion.expansion.value.coerceIn(0f, 1f)
                            if (e >= 0.9999f) {
                                layout(placeable.width, placeable.height) {
                                    placeable.place(0, 0)
                                }
                            } else {
                                val collapse = (l.subExtras[i] * (1f - e)).roundToInt()
                                val shift = (l.padDeltas[i] * (1f - e)).roundToInt()
                                layout(placeable.width, (placeable.height - collapse).coerceAtLeast(0)) {
                                    placeable.place(0, -shift)
                                }
                            }
                        } else Modifier
                    )
                    .offset {
                        // 渲染按「临界 ± 橡皮筋余量」截断（惯性越界一帧内即被截停回弹）
                        val offset = (manualOffset + returnOffset.value).coerceIn(
                            dragMin.floatValue - OVERSCROLL_MAX,
                            dragMax.floatValue + OVERSCROLL_MAX
                        )
                        // 翻译折叠修正（绘制阶段，零重组）：行 i 的视觉位置 =
                        // 基准排版 + 该行之前所有行的累计折叠量；焦点行再补自身
                        // 半折叠量，保证换行锚点在动画中途也停在 alignPosition。
                        val e = translationMotion.expansion.value
                        val transShift = if (e >= 0.9999f) 0f
                        else (l.cumSubBefore[i] - l.cumSubBefore[k]) * (e - 1f) +
                            l.subExtras[k] * (1f - e) * 0.5f
                        IntOffset(0, (posY[i].value + offset + transShift).roundToInt())
                    }
                    .then(
                        if (onLineClick != null || rowLongPress != null) Modifier
                            // 只记账落点、不消费：手势仍归 combinedClickable 与拖动手势
                            // （awaitEachGesture 会在块结束后自行等所有手指抬起）
                            .pointerInput(line) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    pressX.floatValue = down.position.x
                                    pressY.floatValue = down.position.y
                                }
                            }
                            // 点击歌词行跳到该句进度（seek 目标由调用方回扣歌词整体
                            // 提前量，落点为该句行首）；
                            // 按压反馈不用背景高亮，由 pressBoost 驱动整句文字亮起。
                            // 长按走 combinedClickable：成立后不再补发 onClick，不会误 seek。
                            // 是否进编辑由 rowLongPress 按落点判定 —— 整行是 fillMaxWidth，
                            // 文字右侧/上下的空白也算这一行，所以空白处长按能进编辑，
                            // 而按住歌词文字本身只当普通按压（2026-10-26 用户口径）
                            .combinedClickable(
                                interactionSource = lineInteraction,
                                indication = null,
                                onLongClick = rowLongPress,
                                onClick = { onLineClick?.invoke(line) }
                            )
                        else Modifier
                    )
                    .then(blurModifier(blurs[i].value))
                    .graphicsLayer {
                        // 按压时整句文字亮起（快速淡入），松手快速淡出
                        val base = lineAlphas[i].value
                        alpha = base + (1f - base) * pressBoost.value
                        scaleX = scales[i].value
                        scaleY = scales[i].value
                        this.transformOrigin = transformOrigin
                    }
            ) {
                val subText = line.subText
                Column(
                    // 撑满行宽（2026-10-30 歌词居中修复）：此前只包内容，主行文本自己决定
                    // 列宽、整块靠左，horizontalAlignment 只对更短的译文起效 —— 看起来
                    // "只有翻译居中"。撑满后主行/译文才真正按 contentHorizontalAlignment 排
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            top = verticalPadding,
                            bottom = verticalPadding,
                            start = contentStartPadding,
                            end = contentEndPadding
                        ),
                    horizontalAlignment = contentHorizontalAlignment
                ) {
                    LyricsMainText(
                        line = line,
                        progressState = if (isCurrent) progressState else null,
                        isCurrentLine = isCurrent,
                        fontSize = mainFontSize,
                        lineHeight = mainLineHeight,
                        fontWeight = mainFontWeight,
                        karaokeEnabled = karaokeEnabled,
                        glowEnabled = glowEnabled,
                        textColor = textColor,
                        textAlign = textAlign
                    )
                    if (hasSub) {
                        Spacer(Modifier.height(subSpacing))
                        // 译文亮度按整行 alpha 归一化：外层整行已乘过一次 alpha，
                        // 这里再乘一层把绝对值拉回基准，使译文在任何焦点状态下亮度一致
                        // （详见 lyricTranslationAlpha）。
                        // ⚠️ 必须在 graphicsLayer 内读 lineAlphas —— 组合期读会让本行在
                        // 180ms 亮度动画期间逐帧重组，正是本文件全程避免的事。
                        Text(
                            text = subText,
                            modifier = Modifier.graphicsLayer {
                                // 整行 alpha 归一化（见 lyricTranslationAlpha）× 译文开关
                                // 的全局淡入淡出 —— 翻译折叠动画期间译文随 opacity 显隐
                                alpha = lyricTranslationAlpha(lineAlphas[i].value) *
                                    translationMotion.opacity.value
                            },
                            color = textColor,
                            fontSize = subFontSize,
                            lineHeight = subLineHeight,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Normal,
                            textAlign = subTextAlign
                        )
                    }
                }
            }
        }
    }
}

private const val OFFSCREEN_Y = 100_000f
private const val STAGGER_BASE_MS = 50f
private const val STAGGER_DECAY = 1.05f

/** 低于该速度（px/s）的松手不做惯性滑行，直接进入归位延迟 */
private const val FLING_MIN_VELOCITY = 50f

/** 越过临界点后的橡皮筋：阻力系数与最大可视越界距离（px） */
private const val OVERSCROLL_RUBBER = 0.25f
private const val OVERSCROLL_MAX = 140f

/**
 * 歌词进度整体提前量：换行判定、逐字高亮、点击跳转共用的同一时钟 =
 * 真实播放进度 + 此值（进度条和时间显示始终用真实进度）。
 * 校准结论：LRC 时间戳与音频精确对齐（同音频同歌词在权威本地播放器
 * seek 落点即行首），故为 0；仅当特定输出链路（如蓝牙耳机）存在
 * 固定延迟时再整体调大，勿在单处单独补偿。
 */
internal const val LYRICS_TIME_OFFSET_MS = 0L

/** 位置弹簧参数：按行间隔动态调整（ζ≈1.16 轻微过阻尼），首行用慢速软弹簧（ζ≈0.83） */
private fun posYSpring(lines: List<LrcEntry>, k: Int): SpringSpec<Float> {
    return if (k <= 0) {
        spring(dampingRatio = 0.8333f, stiffness = 100f)
    } else {
        val interval = (lines[k].time - lines[k - 1].time).coerceIn(100L, 800L).toFloat()
        var ratio = 1f - (interval - 100f) / 700f
        ratio = ratio.pow(0.2f)
        spring(dampingRatio = 1.16f, stiffness = (170f + ratio * 50f) / 0.9f)
    }
}

private fun blurModifier(radiusDp: Float): Modifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radiusDp > 0.05f) {
        Modifier.blur(radiusDp.dp)
    } else Modifier

/**
 * @param textWidths 每行文字的实宽（原文与译文取宽者）。长按命中判定用它把「文字本身」
 *   从整行里挖出来——文字之外的空白才允许进编辑模式。
 * @param subExtras 翻译折叠量：行高里随译文显隐变化的部分 = 译文高 + 行间距 +
 *   上下内边距差（有译文收窄）。expansion=1 即全量在排，=0 全部折叠。
 * @param padDeltas 单侧内边距差（有译文收窄档 − 无译文档），折叠时内容整体上移
 *   一半差值，视觉内边距从「有译文档」平滑过渡到「无译文档」。
 * @param cumSubBefore 排在行 i 之前的所有行折叠量之和（exclusive 前缀和）。
 *   折叠动画期间行 i 的视觉位置 = 基准排版位置 + cumSubBefore[i]×(expansion−1)，
 *   焦点行再补自身半折叠量 —— 排版基准（posY 锚点/拖动临界/可见范围）全程
 *   按全展开计算不变，折叠只发生在布局/绘制阶段，所以行列表永远不用重算重载。
 */
private class LyricsLayout(
    val heights: FloatArray,
    val prefix: FloatArray,
    val textWidths: FloatArray,
    val subExtras: FloatArray,
    val padDeltas: FloatArray,
    val cumSubBefore: FloatArray
) {
    val totalHeight: Float = prefix[prefix.size - 1]
}

private fun measureLineHeights(
    lines: List<LrcEntry>,
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    contentWidthPx: Int,
    mainStyle: TextStyle,
    subStyle: TextStyle,
    paddingWithSubPx: Float,
    paddingNoSubPx: Float,
    subGapPx: Float
): LyricsLayout {
    val n = lines.size
    val heights = FloatArray(n)
    val textWidths = FloatArray(n)
    val subExtras = FloatArray(n)
    val padDeltas = FloatArray(n)
    for (i in 0 until n) {
        val line = lines[i]
        val main = textMeasurer
            .measure(line.mainText, mainStyle, constraints = Constraints(maxWidth = contentWidthPx))
        var h = main.size.height.toFloat()
        var w = main.size.width.toFloat()
        val sub = line.subText
        val hasSub = !sub.isNullOrBlank()
        if (hasSub) {
            val subLayout = textMeasurer
                .measure(sub, subStyle, constraints = Constraints(maxWidth = contentWidthPx))
            h += subGapPx + subLayout.size.height
            w = max(w, subLayout.size.width.toFloat())
            // 折叠量 = 译文 + 行间距 + 两侧内边距差（有译文档收窄）
            padDeltas[i] = paddingWithSubPx - paddingNoSubPx
            subExtras[i] = subGapPx + subLayout.size.height + padDeltas[i] * 2f
        }
        textWidths[i] = w
        // 有译文时收窄内边距：否则「原文 + 译文」两行各带一档边距会把行距撑开，
        // 同屏可读行数变少。这里必须与 item 里实际用的内边距同源，否则锚点错位。
        heights[i] = h + (if (hasSub) paddingWithSubPx else paddingNoSubPx) * 2f
    }
    val prefix = FloatArray(n + 1)
    val cumSubBefore = FloatArray(n)
    var acc = 0f
    for (i in 0 until n) {
        prefix[i + 1] = prefix[i] + heights[i]
        cumSubBefore[i] = acc
        acc += subExtras[i]
    }
    return LyricsLayout(heights, prefix, textWidths, subExtras, padDeltas, cumSubBefore)
}

/**
 * Melox LyricTranslationMotion 的移植（Apache-2.0，改动：去 romanization 分支）。
 * 所有行共享同一实例：lazy 项延迟进入组合时不会重放译文入场动画。
 */
private class LyricTranslationMotion(initiallyVisible: Boolean) {
    val expansion = Animatable(if (initiallyVisible) 1f else 0f)
    val opacity = Animatable(if (initiallyVisible) 1f else 0f)
    private var expansionVelocity = 0f

    suspend fun transitionTo(visible: Boolean) = kotlinx.coroutines.coroutineScope {
        val target = if (visible) 1f else 0f
        launch {
            if (opacity.value != target) {
                opacity.animateTo(
                    targetValue = target,
                    animationSpec = tween(180, easing = LinearOutSlowInEasing),
                )
            }
        }
        launch {
            if (expansion.value != target) {
                expansion.animateTo(
                    targetValue = target,
                    animationSpec = spring(dampingRatio = 1f, stiffness = 300f),
                    initialVelocity = expansionVelocity,
                ) { expansionVelocity = velocity }
                expansionVelocity = 0f
            }
        }
    }
}
