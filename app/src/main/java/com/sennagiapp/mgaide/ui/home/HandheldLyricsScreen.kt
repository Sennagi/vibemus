package com.sennagiapp.mgaide.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.sennagiapp.mgaide.ui.settings.rememberKaraokeLyricsEnabledState
import com.sennagiapp.mgaide.ui.settings.rememberGlowLyricsEnabledState
import com.sennagiapp.mgaide.ui.settings.rememberLyricsTranslationEnabledState
import com.sennagiapp.mgaide.utils.LrcEntry
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlinx.coroutines.isActive
import com.sennagiapp.mgaide.ui.i18n.tr

@Composable
fun HandheldLyricsScreen(viewModel: MusicViewModel) {
    // 歌名走秒切流（快切时立刻跟上，2026-12-19 用户口径）；此页无封面，整页只用标题
    val currentSong by viewModel.displayTitleSong.collectAsState()
    val lyricsLines by viewModel.lyricsLines.collectAsState()
    val progress by viewModel.progress.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val karaokeEnabled by rememberKaraokeLyricsEnabledState()
    val glowLyricsEnabled by rememberGlowLyricsEnabledState()
    val lyricsTranslationEnabled by rememberLyricsTranslationEnabledState()

    // 歌词字号与播放页歌名/歌手同口径：按屏幕「物理对角线」连续插值（见 PlayerControlsView
    // 的 lerpSp 注释），手机横屏 → 平板横屏平滑过渡。
    val cfg = androidx.compose.ui.platform.LocalConfiguration.current
    val diagonalDp = kotlin.math.sqrt(
        (cfg.screenWidthDp * cfg.screenWidthDp + cfg.screenHeightDp * cfg.screenHeightDp).toDouble()
    ).toFloat()
    val fontT = ((diagonalDp - 900f) / (2200f - 900f)).coerceIn(0f, 1f)
    // 大屏（启动时记录的设备类型标记）默认字号固定 40，小屏维持原插值
    val isLargeDevice = com.sennagiapp.mgaide.ui.settings.isLargeScreenDevice(androidx.compose.ui.platform.LocalContext.current)
    // 字号缩放/字重（编辑面板「外观」）：与播放页同源同档
    val lyricFontScale = com.sennagiapp.mgaide.ui.settings.rememberLyricFontScaleState().value
    val lyricFontWeightInt = com.sennagiapp.mgaide.ui.settings.rememberLyricFontWeightState().value
    val lyricMainFontSp = com.sennagiapp.mgaide.ui.settings.lyricMainBaseSp(fontT, isLargeDevice) * lyricFontScale   // 焦点行主歌词：小屏 28sp 插值 → 大屏 40sp
    val lyricMainLineSp = (38f + 9f * fontT) * lyricFontScale   // 行高随字号同步放大（2026-10-30 字号联动行距）
    val lyricSubFontSp = (20f + 4f * fontT) * lyricFontScale
    val lyricSubLineSp = (26f + 7f * fontT) * lyricFontScale

    // Interpolate progress for smooth 60fps karaoke (VM updates every 250ms).
    // Monotonic frame-clock advance. 回退只发生在真实回退 seek（VM 位置自身显著
    // 下降）时；音频短暂缓冲/停顿导致 VM 落后时「冻结推进」等 VM 追上，绝不把
    // 进度往回拨 —— 否则逐字高亮会概率性倒退几个字。进度以 State 下发，逐字层
    // 在 draw 期读取，避免逐帧重组。
    // ⚠️ progressState 必须**不带 key**：它是被下面 effect / derivedStateOf 长期捕获的 State 实例，
    // 而 lambda 捕获的是「创建时」的那个实例。若按歌曲 key 重建，自动连播时歌词（loadLyrics 立即
    // 加载）比 displaySong（300ms 去抖 + 与播放器对账）更早到达 ⇒ derivedStateOf 在旧实例上重建
    // 并永久读取它，而插值协程已切到新实例 ⇒ 行索引彻底冻结（只有重挂才恢复）。
    val progressState = remember { mutableLongStateOf(0L) }
    var interpolatedProgress by progressState
    LaunchedEffect(currentSong?.stableKey()) {
        // 换歌瞬间立刻对齐真实进度（替代原来靠 remember 初值）
        interpolatedProgress = progress
        var lastFrame = withFrameNanos { it }
        var lastVmProgress = progress
        while (isActive) {
            val now = withFrameNanos { it }
            val dtMs = (now - lastFrame) / 1_000_000
            lastFrame = now
            val vm = progress
            when {
                // 真实回退 seek：VM 位置自身明显下降 → 跟随回退
                vm < lastVmProgress - 100 -> interpolatedProgress = vm
                // 正常向前对齐：VM 领先插值较多（seek 前进/恢复播放）
                vm - interpolatedProgress > 60 -> interpolatedProgress = vm
                // VM 落后 >300ms（缓冲/停顿）：冻结推进，等 VM 追上
                else -> if (isPlaying && interpolatedProgress - vm <= 300) interpolatedProgress += dtMs
            }
            lastVmProgress = vm
        }
    }

    // 当前歌词归属哪首歌（loadLyrics 同步写入，比 displaySong 更早反映换歌）
    val lyricsOwnerKey by viewModel.lyricsOwnerKey.collectAsState()
    // 归属比对用 identityKey（标题+歌手）：与 loadLyrics 的 lyricsOwnerKey 同口径，
    // stableKey 会被缓存回填/富化改掉，用它会让过渡窗口误判（歌词页反复回首行）
    val displaySongKey = currentSong?.identityKey()
    // 过渡窗口：歌词已是新歌但展示流还停在旧歌 ⇒ 此刻 progress 是上一首末尾的大值，
    // 照它算会把歌词滚到末行再跳回开头；先停在首行，等展示流切过来（key 变化会重建）
    val ownerMismatch = !lyricsOwnerKey.isNullOrBlank() && !displaySongKey.isNullOrBlank() &&
        lyricsOwnerKey != displaySongKey
    val currentIndex by remember(lyricsLines, lyricsOwnerKey, displaySongKey) {
        derivedStateOf {
            if (lyricsLines.isEmpty() || ownerMismatch) 0
            else lyricsLines.indexOfLast { it.time <= interpolatedProgress + LYRICS_TIME_OFFSET_MS }.coerceAtLeast(0)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Background
        if (currentSong?.cover != null) {
            AnimatedContent(
                targetState = currentSong?.cover,
                transitionSpec = {
                    fadeIn(animationSpec = tween(500)) togetherWith fadeOut(animationSpec = tween(500))
                },
                label = "AlbumArtBackground"
            ) { coverUrl ->
                Image(
                    painter = rememberAsyncImagePainter(
                        ImageRequest.Builder(LocalContext.current)
                            .data(coverUrl)
                            .crossfade(true)
                            .build()
                    ),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(50.dp)
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.7f))
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )
        }

        // Lyrics (AMLL 风格弹簧滚动引擎)
        if (lyricsLines.isEmpty()) {
            Text(
                text = currentSong?.title ?: tr("暂无歌曲", ja = "曲がありません", en = "No song", hk = "暫無歌曲"),
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            // 稳定 lambda：progressState 每帧变化时 SpringLyricsList 才能整体跳过重组
            val onLineClick = remember(viewModel) {
                { entry: LrcEntry ->
                    // seek 目标回扣歌词整体提前量，落点为该句行首（与歌词时钟同基准）
                    viewModel.seekTo((entry.time - LYRICS_TIME_OFFSET_MS).coerceAtLeast(0L))
                }
            }
            SpringLyricsList(
                lines = lyricsLines,
                currentIndex = currentIndex,
                translationEnabled = lyricsTranslationEnabled,
                // 歌词专用进度（State，draw 期读取）：内部整体提前 LYRICS_TIME_OFFSET_MS 对齐歌声
                progressState = progressState,
                isPlaying = isPlaying,
                karaokeEnabled = karaokeEnabled,
                glowEnabled = glowLyricsEnabled,
                onLineClick = onLineClick,
                modifier = Modifier.fillMaxSize(),
                mainFontSize = lyricMainFontSp.sp,
                mainLineHeight = lyricMainLineSp.sp,
                mainFontWeight = androidx.compose.ui.text.font.FontWeight(lyricFontWeightInt),
                subFontSize = lyricSubFontSp.sp,
                subLineHeight = lyricSubLineSp.sp,
                // 行间距随字号档位联动（Melox lyricLineVerticalPaddingDp 口径）
                lineSpacingScale = 1f + (lyricFontScale - 1f) * 0.25f,
                contentStartPadding = 32.dp,
                contentEndPadding = 32.dp,
                contentHorizontalAlignment = Alignment.CenterHorizontally,
                textAlign = TextAlign.Center,
                subTextAlign = TextAlign.Center,
                transformOrigin = TransformOrigin(0.5f, 0.5f)
            )
        }
    }
}
