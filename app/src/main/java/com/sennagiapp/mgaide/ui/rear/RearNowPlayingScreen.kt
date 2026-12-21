package com.sennagiapp.mgaide.ui.rear

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.sennagiapp.mgaide.data.bili.BiliAuth
import com.sennagiapp.mgaide.data.netease.NeteaseAuth
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.AlbumTones
import com.sennagiapp.mgaide.ui.components.FlowingBackground
import com.sennagiapp.mgaide.ui.components.artwork.ArtworkBlend
import com.sennagiapp.mgaide.ui.components.artwork.ArtworkDirectionState
import com.sennagiapp.mgaide.ui.components.artwork.PlayerArtwork
import com.sennagiapp.mgaide.ui.components.artwork.rememberArtworkBitmap
import com.sennagiapp.mgaide.ui.components.artwork.rememberArtworkBlend
import com.sennagiapp.mgaide.ui.components.artwork.rememberArtworkDirection
import com.sennagiapp.mgaide.ui.components.bg.DynamicFlowBackground
import com.sennagiapp.mgaide.ui.components.bg.DynamicFlowBackgroundState
import com.sennagiapp.mgaide.ui.components.bg.rememberDynamicFlowBackgroundState
import com.sennagiapp.mgaide.ui.home.BiliCommentsState
import com.sennagiapp.mgaide.ui.home.LyricsView
import com.sennagiapp.mgaide.ui.home.NeteaseCommentsState
import com.sennagiapp.mgaide.ui.home.PlayerCommentsComposeState
import com.sennagiapp.mgaide.ui.home.PlayerCommentsView
import com.sennagiapp.mgaide.ui.home.TRACK_SKIP_BAR_PIVOT_Y
import com.sennagiapp.mgaide.ui.home.TRACK_SKIP_BAR_TRAVEL
import com.sennagiapp.mgaide.ui.home.TRACK_SKIP_TRIANGLE_TRAVEL
import com.sennagiapp.mgaide.ui.home.TrackSkipIconMotion
import com.sennagiapp.mgaide.ui.home.playerControlIconTransition
import com.sennagiapp.mgaide.ui.home.rememberPlayerControlPressed
import com.sennagiapp.mgaide.ui.settings.PlaybackStyle
import com.sennagiapp.mgaide.ui.settings.rememberPlaybackStyleState
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 内容左缘距 cutout 右缘的额外留白（dp）。
 *
 * 官方：封面左缘 358px、cutout 右缘 296px，差 62px = **22.0dp**。
 * 但实机验证后按要求再左移 20dp（原 22dp → 2dp），因为 cutout 在真实窗口里
 * 并不是从 x=0 起算，系统给 inset 时已经含了机身边距，直接叠加 22dp 会偏右。
 */
private val CONTENT_LEADING_PAD = 2.dp

/**
 * 内容右缘留白（dp）。
 *
 * 控件行铺满后右缘要落在 298dp：324.27 - 298 = **26.3dp**。
 * 由控件行实测反推：右按钮中心 282.7dp + 半按钮 16dp = 298.7dp。
 */
private val CONTENT_TRAILING_PAD = 26.dp

/** 封面边长：官方 180px ÷ 2.812 = 64.0dp。 */
private val COVER_SIZE = 64.dp

/**
 * 内容块上边距（dp），同时也是下边距。
 *
 * 官方原始：封面顶距 19.6dp、控件底距 33.4dp（上下不对称，控件贴底偏近）。
 * 按要求改成上下等距 —— 底距对齐顶距，控件整体往上抬。
 * 2026-12-03 用户「背屏模式的内容距离屏幕边缘的上下底距可以减少 2dp」：20 → 18。
 */
private val CONTENT_TOP_PAD = 18.dp

/** 封面切换的交叉淡入时长：与播放界面 `PLAYER_TRACK_ARTWORK_CROSSFADE_DURATION_MILLIS` 同量级。 */
private const val COVER_CROSSFADE_MILLIS = 320

/** 背屏 pager 页序（与手机横屏控制区完全一致）：0 = 评论 / 1 = 控件 / 2 = 歌词。 */
private const val REAR_PAGE_COMMENTS = 0
private const val REAR_PAGE_CONTROLS = 1
private const val REAR_PAGE_LYRICS = 2

/**
 * 背屏歌词字号（sp）。
 *
 * 2026-12-03 用户「歌词页……大小固定为和背屏主页的歌名一样大小」——
 * 主页歌名是 17sp 粗体（见 [RearControlsPage]），歌词直接取同一值，
 * 且不跟随播放界面的屏幕对角线插值（背屏只有 212dp 高，插值出来的 28sp 会撑爆）。
 */
private const val REAR_LYRIC_FONT_SP = 17f

/** 背屏评论正文字号（sp）：与主页歌手名一致。 */
private const val REAR_COMMENT_FONT_SP = 13f

/** 背屏评论昵称/时间字号（sp）：比正文再小一档，避免挤掉正文。 */
private const val REAR_COMMENT_META_FONT_SP = 11f

/** 背屏评论头像边长（dp）：13sp 正文配 24dp 头像，比播放页的 32dp 收一档。 */
private val REAR_COMMENT_AVATAR_SIZE = 24.dp

/**
 * 背屏「正在播放」界面。
 *
 * ## 尺寸来源
 * 实测 Xiaomi 18 Pro 背屏：912×596 px @450dpi = **324.27 × 211.91 dp**，
 * 左侧 296 px（105.24 dp）是摄像头挖孔。
 *
 * ## 版式（官方原生截图实测，1dp = 2.812px）
 * ```
 * cutout 296px(105dp) │ 可用区 616px(219dp)
 *                     │  ↕18dp
 *                     │  ┌──────┐          ← 封面 64dp，左缘 358px
 *                     │  └──────┘
 *                     │  热气球             ← 歌名 17sp，左缘 361px
 *                     │  Hanser            ← 歌手 13sp，左缘 361px
 *                     │  ◀    ⏸    ▶       ← 控件 32dp，中心 394/594/795px
 * ```
 *
 * ## 左右横滑（2026-12-03 用户口径）
 * 「背屏模式支持左右横滑切换到歌词和评论区，逻辑和手机横屏控制区域左右滑一样」——
 * 页序沿用手机横屏那套：**0 = 评论（负一屏）/ 1 = 控件 / 2 = 歌词**，初始停在控件页。
 * 背景与时间胶囊在 pager **之外**，横滑时只有内容平移，背景不跟着走。
 *
 * ## 三个容易做错的点
 * 1. **背景跟随播放界面三档**（[PlaybackStyle]）：模糊封面 / 取色流光 / 彩色流光，
 *    与播放页 `backdropForStyle` 同一套渲染。明暗档固定深色 —— 背屏只有 212dp 高，
 *    白字对比度必须靠深色底托住。
 * 2. **避开摄像头后是「左对齐」，不是居中**。
 *    实测封面/歌名/歌手左缘 358 / 361 / 361 px —— 三者几乎重合，左对齐无疑。
 * 3. **控件行是等距铺满可用区**：中心 394/593.5/795px，中心距 70.9/71.6dp。
 */
@Composable
fun RearNowPlayingScreen(
    viewModel: MusicViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val song by viewModel.currentSong.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    // 封面呼吸的判据（与播放界面 PlayerOverlayScreen 同一套）：缓冲 / 切歌空窗算"在播"，
    // 否则加载中途封面会缩一下、出声后又涨回去。按钮图标仍看 isPlaying。
    val isPlaybackIntended by viewModel.isPlaybackIntended.collectAsState()
    val isPlaybackLoading by viewModel.isPlaybackLoading.collectAsState()
    val coverExpanded = isPlaybackIntended || isPlaybackLoading
    val cover = song?.cover
    val songKey = song?.identityKey()

    // ── 封面位图（与播放界面同一套缓存链路，尺寸按背屏封面 64dp 请求）──
    val coverBitmap = rememberArtworkBitmap(song = song, imageSize = 256)

    // 切歌方向：与播放界面一致，用于决定翻转动画的朝向
    val artworkDirection = rememberArtworkDirection(songKey)

    // 切歌渐变 + 翻转：与播放界面同一个 rememberArtworkBlend，
    // 所以经典皮肤的"渐变+翻转"和黑胶皮肤的黑胶盘都自动跟随，无需在此分支。
    val coverBlend = rememberArtworkBlend(
        targetBitmap = coverBitmap,
        animate = true,
        durationMillis = COVER_CROSSFADE_MILLIS,
        contentKey = songKey,
        transitionDirection = artworkDirection.direction,
        flipAnimationEnabled = true,
        targetReady = coverBitmap != null,
    )

    // ── 背景：跟随播放界面三档（2026-12-03 用户口径「背屏模式下的背景样式也要跟随播放界面」）──
    val playbackStyle by rememberPlaybackStyleState()
    // 彩色流光的帧状态：背屏与主界面是同一 Activity 的互斥分支，不会同时组合，
    // 各建一份是安全的（DynamicFlowBackground 内部按「最先组合者」派发渲染权）。
    val dynamicFlowState = rememberDynamicFlowBackgroundState()

    // 一次解码同时喂三处：取色（流光）、渐变两端色（模糊封面档）、软件位图（彩色流光）。
    // 与播放界面同尺寸 512 / allowHardware(false) —— DynamicFlow 要 getPixels，硬件位图读不了。
    //
    // 取色是异步的（要解码封面），期间返回 null 而不是空数组：
    // 用 null 区分「还没取到」和「确实没有封面」，前者沿用上一首的颜色，
    // 后者才落到兜底色 —— 否则每次切歌都会先闪一下兜底色再变过去。
    val backdropData by produceState<RearBackdrop?>(initialValue = null, cover) {
        value = if (cover.isNullOrBlank()) {
            RearBackdrop(colors = IntArray(0), bitmap = null)
        } else runCatching {
            val req = ImageRequest.Builder(context)
                .data(cover)
                .size(512)
                .allowHardware(false)
                .build()
            val bmp = (context.imageLoader.execute(req) as? SuccessResult)?.drawable?.let {
                (it as? android.graphics.drawable.BitmapDrawable)?.bitmap
            } ?: return@runCatching RearBackdrop(IntArray(0), null)
            RearBackdrop(AlbumTones.tonesFor(bmp, isDark = true, sourceKey = cover), bmp)
        }.getOrDefault(RearBackdrop(IntArray(0), null))
    }

    // 取色未回来时保留上一次的配色，避免开屏/切歌闪兜底色
    var lastTones by remember { mutableStateOf<IntArray?>(null) }
    LaunchedEffect(backdropData) {
        backdropData?.colors?.takeIf { it.isNotEmpty() }?.let { lastTones = it }
    }
    val effectiveTones = backdropData?.colors?.takeIf { it.isNotEmpty() } ?: lastTones

    // 4 个色团逐个做颜色过渡：切歌时背景不闪，而是渐变到新配色。
    //
    // 关键：**固定 4 个状态槽**，不能按列表长度动态 map ——
    // 有封面/无封面之间切换时列表长度会跳变，
    // 动态 map 会让 Compose 的状态槽错位，颜色从错误的起点开始动画（表现为闪一下）。
    // 无封面时 4 个槽都填兜底色，视觉上是一块纯色流光。
    val targetColors: List<Color> = run {
        val mapped = effectiveTones?.takeIf { it.isNotEmpty() }?.map { Color(it) }
        when {
            mapped == null -> RearFallbackColors
            mapped.size >= 4 -> mapped
            else -> mapped + List(4 - mapped.size) { mapped[mapped.size - 1] }
        }
    }
    val animatedColors = List(4) { index -> animateColorAsStateInternal(targetColors[index]) }

    // ── 评论数据（切歌静默预加载，滑到评论页时数据已就绪）──
    // 与播放界面同一套状态类：评论页是 pager 第 0 页，默认不组合，滑过去才渲染。
    val commentsScope = rememberCoroutineScope()
    val biliCommentsState = remember { BiliCommentsState(commentsScope) }
    val neteaseCommentsState = remember { NeteaseCommentsState(commentsScope) }
    LaunchedEffect(songKey) {
        val current = song
        biliCommentsState.restart(
            current?.bvId?.takeIf { it.isNotBlank() } ?: current?.bvLink?.takeIf { it.isNotBlank() },
            BiliAuth.session(context)?.sessData,
        )
        neteaseCommentsState.restart(current?.wyyLink?.takeIf { it.isNotBlank() }, NeteaseAuth.session(context))
    }
    val commentsCompose = remember { PlayerCommentsComposeState() }

    // 初始停在控件页（1），页序与手机横屏一致
    val pagerState = rememberPagerState(initialPage = REAR_PAGE_CONTROLS, pageCount = { 3 })

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
    ) {
        val cameraInset = RearModeSpec.cameraInsetDp(maxWidth)

        // ── 背景：三档材质，与播放界面同一套渲染（单一事实源在 PlayerOverlayScreen）──
        RearBackdropLayer(
            style = playbackStyle,
            colors = animatedColors,
            coverUrl = cover,
            bitmap = backdropData?.bitmap,
            dynamicFlowState = dynamicFlowState,
            playing = isPlaying,
            modifier = Modifier.fillMaxSize(),
        )

        // 压一层薄暗：背屏只有 212dp 高，色团/封面太亮会顶掉白字的对比度。
        // 与播放界面不同 —— 那边整屏高，有足够留白托字。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x33000000)),
        )

        // ── 内容 pager：0 评论 / 1 控件 / 2 歌词（左滑去歌词、右滑回评论区）──
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            beyondViewportPageCount = 0,
        ) { page ->
            when (page) {
                REAR_PAGE_COMMENTS -> PlayerCommentsView(
                    accentColor = Color.White,
                    bili = biliCommentsState,
                    netease = neteaseCommentsState,
                    compose = commentsCompose,
                    viewModel = viewModel,
                    modifier = Modifier
                        .fillMaxSize()
                        // 2026-12-03 用户「背屏的歌词和评论区没有做摄像头避让，
                        // 参考背屏中心主页来修改」：与控件页同一套内边距口径。
                        .padding(
                            start = cameraInset + CONTENT_LEADING_PAD,
                            end = CONTENT_TRAILING_PAD,
                        ),
                    // 与播放页同口径：用 settledPage（落定）而非 currentPage ——
                    // 后者滑动越过中点就翻转，列表会在半屏可见时硬跳回第一条
                    //（2026-12-08 播放页「滑向评论页抖动」的同款成因）。
                    active = pagerState.settledPage == REAR_PAGE_COMMENTS,
                    // 背屏不做发布评论：去掉底部输入框入口
                    showComposeLauncher = false,
                    // 背屏精简口径：不渲染顶部控制区（212dp 高放不下，同歌词页）
                    showTopHeader = false,
                    // 评论文字大小与背屏主页的歌手名一致（13sp）
                    contentFontSizeSp = REAR_COMMENT_FONT_SP,
                    authorFontSizeSp = REAR_COMMENT_FONT_SP,
                    timeFontSizeSp = REAR_COMMENT_META_FONT_SP,
                    avatarSize = REAR_COMMENT_AVATAR_SIZE,
                    // 外层已经做过摄像头避让 + 右缘留白，行内不再重复留边
                    rowPaddingHorizontal = 0.dp,
                    // 背屏恒为暗底 + 白字（上方压了 0x33000000 薄暗层），
                    // 明暗档必须锁死为 dark，否则全局浅色时评论文字变成深灰、在暗底上糊掉。
                    dark = true,
                )

                REAR_PAGE_CONTROLS -> RearControlsPage(
                    song = song,
                    isPlaying = isPlaying,
                    coverExpanded = coverExpanded,
                    coverBlend = coverBlend,
                    artworkDirection = artworkDirection,
                    cameraInset = cameraInset,
                    onPlayPause = { viewModel.togglePlayPause() },
                    onPrevious = { viewModel.playPrevious() },
                    onNext = { viewModel.playNext() },
                )

                else -> LyricsView(
                    viewModel = viewModel,
                    accentColor = Color.White,
                    // 2026-12-03 用户「歌词页不用显示进度条、播放暂停按钮、专辑图，
                    // 只需要显示歌词，大小固定为和背屏主页的歌名一样大小」
                    compactMode = true,
                    compactFontSp = REAR_LYRIC_FONT_SP,
                    compactStartPadding = cameraInset + CONTENT_LEADING_PAD,
                    compactEndPadding = CONTENT_TRAILING_PAD,
                )
            }
        }

        // 右上角时间胶囊：官方实测 x724-854（46.2dp 宽）、y65-101（12.8dp 高），
        // 右距 912-854=58px = 20.6dp，上距 65px = 23.1dp。
        // 只挂在控件页 —— 评论/歌词页顶部有自己的内容，胶囊压上去会打架。
        val timeAlpha by animateFloatAsState(
            targetValue = if (pagerState.currentPage == REAR_PAGE_CONTROLS) 1f else 0f,
            animationSpec = tween(180),
            label = "rearTimeCapsuleAlpha",
        )
        if (timeAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .graphicsLayer { alpha = timeAlpha }
                    .padding(top = 23.dp, end = 21.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x40000000))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = rememberCurrentTime(),
                    color = Color(0xF0FFFFFF),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

/**
 * 控件页（pager 第 1 页）：封面 + 歌名 + 歌手 + 三个按钮。
 *
 * 单独抽出来是为了让「摄像头避让」只作用在这一页 —— 评论页和歌词页要整宽。
 */
@Composable
private fun RearControlsPage(
    song: MusicItem?,
    isPlaying: Boolean,
    coverExpanded: Boolean,
    coverBlend: ArtworkBlend,
    artworkDirection: ArtworkDirectionState,
    cameraInset: Dp,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    // ── 封面"呼吸"（播放界面同款）：用**内边距**收缩，而不是 graphicsLayer 缩放 ──
    //
    // 播放界面 PlayerOverlayScreen:2961 的做法：播放 6dp / 暂停 24dp，spring 过渡 ——
    // 缩放会把圆角和阴影一起缩变形，内边距只收缩"内容盒"，观感才是同一套。
    // 背屏封面只有 64dp，照搬 24dp 会把图压到 16dp，所以按比例收到 6dp；
    // 播放态取 0dp = 与改造前的静止尺寸完全一致，只在暂停时收一次。
    // spring 参数与播放界面逐字相同（dampingRatio 0.6 / stiffness 200）。
    val artworkPadding by animateDpAsState(
        targetValue = if (coverExpanded) 0.dp else 6.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 200f),
        label = "rearArtworkPadding",
    )
    // 内容整体让开左侧摄像头，然后在可用区里**左对齐**。
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = cameraInset + CONTENT_LEADING_PAD, end = CONTENT_TRAILING_PAD),
        horizontalAlignment = Alignment.Start,
    ) {
        Spacer(Modifier.height(CONTENT_TOP_PAD))

        // 封面：走播放界面的 PlayerArtwork，自动具备
        //   · 切歌交叉渐变 + 翻转（跟随播放界面用户选用的样式）
        //   · 黑胶皮肤下自动换成旋转黑胶盘（内部读 LocalPlayerSkin）
        // 容器比内容大 PLAYER_ARTWORK_CONTAINER_EXPANSION，用于承载呼吸外扩，
        // 所以这里用 COVER_SIZE + 6dp 的容器包住，视觉尺寸仍是 64dp。
        Box(
            modifier = Modifier.size(COVER_SIZE + 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            PlayerArtwork(
                size = COVER_SIZE,
                // 播放界面同款呼吸：播放 0dp / 暂停 6dp，spring 逐帧读值（零重组）
                artworkPadding = { artworkPadding },
                artworkBlend = coverBlend,
                // 与播放界面经典档同一个圆角（PLAYER_FULL_ARTWORK_CORNER_RADIUS）；
                // 黑胶档内部会忽略该值改用圆盘。
                cornerRadius = 12.dp,
                sharedArtworkVisible = true,
                onArtworkGeometryChanged = { _, _ -> },
            )
        }

        Spacer(Modifier.height(12.dp))

        // 歌名：官方实测字高 32px ≈ 11.4dp 字面，对应约 17sp 粗体
        Text(
            text = song?.title?.takeIf { it.isNotBlank() } ?: tr("未在播放", ja = "再生していません", en = "Not playing", hk = "未在播放"),
            color = Color.White,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
        )

        Spacer(Modifier.height(1.dp))

        // 歌手：13sp，白色 55% 不透明度
        Text(
            text = song?.artist?.takeIf { it.isNotBlank() } ?: "—",
            color = Color(0x8CFFFFFF),
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium,
        )

        Spacer(Modifier.weight(1f))

        // 控件行：官方实测中心 394 / 593.5 / 795 px，中心距 70.9 / 71.6 dp —— 等距。
        //
        // ⚠️ 必须走 artworkDirection.previous / .next，不能直接调 onPrevious / onNext：
        // 方向标记不写进去，artworkFlipFrame 的 sign 就恒回落 +1，
        // 「上一首」的封面会按下一首的方向翻（2026-12-03 用户反馈「上一首的方向反了」）。
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RearTrackSkipButton(
                direction = -1,
                onClick = { artworkDirection.previous(onPrevious) },
            )
            RearPlayPauseButton(
                playing = isPlaying,
                onClick = onPlayPause,
            )
            RearTrackSkipButton(
                direction = 1,
                onClick = { artworkDirection.next(onNext) },
            )
        }

        // 底部留白与顶距相同，让内容块在垂直方向上下对称。
        Spacer(Modifier.height(CONTENT_TOP_PAD))
    }
}

/**
 * 背屏背景层：三档材质，与播放界面 `backdropForStyle` 同一套语义。
 *
 * 明暗档固定深色（背屏只有 212dp 高，浅色底压不住白字）。
 * 模糊封面档的模糊半径按「本层宽 / 屏宽」同比缩小 —— 与播放界面编辑态预览卡同一口径，
 * 否则 50dp 在窄窗口里会把封面糊成一块纯色。
 */
@Composable
private fun RearBackdropLayer(
    style: PlaybackStyle,
    colors: List<Color>,
    coverUrl: String?,
    bitmap: android.graphics.Bitmap?,
    dynamicFlowState: DynamicFlowBackgroundState,
    playing: Boolean,
    modifier: Modifier = Modifier,
) {
    when (style) {
        PlaybackStyle.COLOR_FLOW -> DynamicFlowBackground(
            state = dynamicFlowState,
            artwork = bitmap,
            animate = true,
            modifier = modifier,
            dark = true,
        )

        PlaybackStyle.FLOWING -> FlowingBackground(
            colors = colors,
            modifier = modifier,
            playing = playing,
            isDark = true,
        )

        else -> BoxWithConstraints(modifier = modifier) {
            // 渐变两端取流光的首末色（播放界面同口径：gradientTop = 种子色、bottom = 第 4 色）
            val gradientTop = colors.firstOrNull() ?: Color(0xFF1F2A35)
            val gradientBottom = colors.lastOrNull() ?: Color(0xFF0E1419)
            val screenWidthDp = LocalConfiguration.current.screenWidthDp.toFloat().coerceAtLeast(1f)
            val blurDp = (50f * maxWidth.value / screenWidthDp).coerceIn(6f, 50f).dp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(gradientTop, gradientBottom)))
            )
            Crossfade(
                targetState = coverUrl,
                animationSpec = tween(260),
                label = "rearBackdropCover",
            ) { url ->
                if (!url.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(url)
                            // 背景整体过高斯模糊，细节全丢：小尺寸解码再放大模糊，观感几乎一致，
                            // 但模糊/合成要处理的像素面积降一个数量级。
                            .size(192)
                            .crossfade(false)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Modifier.blur(blurDp)
                                } else {
                                    Modifier.alpha(0.3f)
                                }
                            )
                            .alpha(0.5f),
                    )
                }
            }
        }
    }
}

/** 背屏取色结果：4 色种子 + 彩色流光要用的软件位图。 */
private data class RearBackdrop(
    val colors: IntArray,
    val bitmap: android.graphics.Bitmap?,
)

/** 无封面时的兜底色团（深色档），与 FlowingBackground 的 FallbackFlowColorsDark 同色系。 */
private val RearFallbackColors = listOf(
    Color(0xFF8C4A6B),
    Color(0xFF6B54A0),
    Color(0xFF4E7CA6),
    Color(0xFFA6714E),
)

/**
 * 单个颜色的过渡包装。
 *
 * 单独抽出来是为了让每个色团**各自**持有 animateColorAsState 的状态槽 ——
 * 如果在外层 map 里直接调用，切歌导致列表重建时状态槽会错位，
 * 颜色会从错误的起点开始动画（表现为闪一下）。
 */
@Composable
private fun animateColorAsStateInternal(target: Color): Color {
    val animated by androidx.compose.animation.animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = COVER_CROSSFADE_MILLIS, easing = LinearOutSlowInEasing),
        label = "rearFlowColor",
    )
    return animated
}

/**
 * 当前时间 `HH:mm`，每分钟自动刷新。
 *
 * 用 produceState + delay 而不是订阅系统时间广播：背屏这块只显示到分钟，
 * 轮询到下一个整分即可，省一次 BroadcastReceiver 注册。
 */
@Composable
private fun rememberCurrentTime(): String {
    val time by produceState(initialValue = currentHhMm()) {
        while (true) {
            value = currentHhMm()
            // 睡到下一个整分，避免每秒空转
            val now = System.currentTimeMillis()
            delay(60_000L - now % 60_000L)
        }
    }
    return time
}

private fun currentHhMm(): String {
    val cal = java.util.Calendar.getInstance()
    return String.format(
        java.util.Locale.US,
        "%02d:%02d",
        cal.get(java.util.Calendar.HOUR_OF_DAY),
        cal.get(java.util.Calendar.MINUTE),
    )
}

/**
 * 「上一首 / 下一首」按钮（与播放界面 `MeloxTrackSkipButton` 同一套动效）。
 *
 * 图标由**三角形**和**竖条**两块拼成，点击时各自按 [TrackSkipIconMotion] 的曲线运动：
 * 三角形前冲再缓缓归位；竖条晚 60ms 冲出、走得更远、并用弹簧归位。
 * 两个图层错位运动，观感像"往那个方向推了一把"。
 */
@Composable
private fun RearTrackSkipButton(
    direction: Int,
    onClick: () -> Unit,
) {
    val motion = remember { TrackSkipIconMotion() }
    val scope = rememberCoroutineScope()
    var animationJob by remember { mutableStateOf<Job?>(null) }
    val (pressModifier, pressScale) = rememberPlayerControlPressed()
    val next = direction > 0
    // 24dp：上下一首要比中间的播放键明显小一档。
    //
    // 注意不能只看参数：mg_ic_player_next_bar 的竖条占了 viewport 的 94%
    //（y 0.75→23.397），三角形占 87%，而 pause 图标只占 92% ——
    // 所以同样参数下上下一首反而显得更高。按渲染高度对齐后：
    //   上下一首 24 × 0.944 = 22.7dp
    //   播放暂停 30 × 0.92  = 27.6dp
    // 差 4.9dp，视觉上正好是"比中间小一圈"。
    val iconSize = 24.dp

    Box(
        modifier = Modifier
            .size(32.dp)
            .then(pressModifier)
            .clickable(interactionSource = null, indication = null) {
                onClick()
                animationJob?.cancel()
                animationJob = scope.launch { motion.play() }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.size(iconSize).graphicsLayer {
                val s = motion.scale.value * pressScale
                scaleX = s
                scaleY = s
            },
            contentAlignment = Alignment.Center,
        ) {
            // 三角形：单向位移
            Icon(
                painter = painterResource(
                    if (next) {
                        com.sennagiapp.mgaide.R.drawable.mg_ic_player_next_triangle
                    } else {
                        com.sennagiapp.mgaide.R.drawable.mg_ic_player_previous_triangle
                    }
                ),
                contentDescription = if (next) tr("下一首", ja = "次の曲", en = "Next", hk = "下一首") else tr("上一首", ja = "前の曲", en = "Previous", hk = "上一首"),
                tint = Color.White,
                modifier = Modifier.size(iconSize).graphicsLayer {
                    translationX = direction * TRACK_SKIP_TRIANGLE_TRAVEL * size.width / 24f *
                        motion.triangle.value
                },
            )
            // 竖条：位移 + 高度压缩（从自身中心往两头收）
            Icon(
                painter = painterResource(
                    if (next) {
                        com.sennagiapp.mgaide.R.drawable.mg_ic_player_next_bar
                    } else {
                        com.sennagiapp.mgaide.R.drawable.mg_ic_player_previous_bar
                    }
                ),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(iconSize).graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, TRACK_SKIP_BAR_PIVOT_Y)
                    scaleY = motion.barHeight.value
                    translationX = direction * TRACK_SKIP_BAR_TRAVEL * size.width / 24f *
                        motion.bar.value
                },
            )
        }
    }
}

/**
 * 播放 / 暂停按钮（与播放界面 `MeloxPlayPauseButton` 同一套动效）：
 * 图标切换走 [playerControlIconTransition]（淡入淡出 + 缩放交叉），外层叠加按压反馈。
 *
 * 含**乐观更新**：点击帧图标立即切换，不等 isPlaying 从 MediaController 回流
 *（暂停还有 250ms 音量淡出才真正 pause）。600ms 兜底。
 */
@Composable
private fun RearPlayPauseButton(
    playing: Boolean,
    onClick: () -> Unit,
) {
    val (pressModifier, pressScale) = rememberPlayerControlPressed()
    var optimisticPlaying by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(playing) {
        if (playing == optimisticPlaying) optimisticPlaying = null
    }
    LaunchedEffect(optimisticPlaying) {
        if (optimisticPlaying != null) {
            delay(600)
            optimisticPlaying = null
        }
    }
    val displayPlaying = optimisticPlaying ?: playing
    // 30dp：主播放键比上下一首大一档，形成明确的主次层级。
    // 图标字形只占 viewport 的 92%，实际渲染高度约 27.6dp。
    val iconSize = 30.dp

    Box(
        modifier = Modifier
            .size(32.dp)
            .then(pressModifier)
            .clickable(interactionSource = null, indication = null) {
                optimisticPlaying = !displayPlaying
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            // 按压缩放挂容器：交叉过渡期间两枚图标同时带着同一个缩放，不会各缩各的
            modifier = Modifier.graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
            targetState = displayPlaying,
            transitionSpec = { playerControlIconTransition() },
            label = "rearPlayPauseIcon",
        ) { isPlayingNow ->
            Icon(
                painter = painterResource(
                    if (isPlayingNow) {
                        com.sennagiapp.mgaide.R.drawable.mg_ic_player_pause
                    } else {
                        com.sennagiapp.mgaide.R.drawable.mg_ic_player_play
                    }
                ),
                contentDescription = if (isPlayingNow) tr("暂停", ja = "一時停止", en = "Pause", hk = "暫停") else tr("播放", ja = "再生", en = "Play", hk = "播放"),
                tint = Color.White,
                modifier = Modifier.size(iconSize),
            )
        }
    }
}
