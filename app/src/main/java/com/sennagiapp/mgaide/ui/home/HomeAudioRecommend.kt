package com.sennagiapp.mgaide.ui.home

import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.gestures.Orientation
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.rememberLocalFirstCover
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import com.sennagiapp.mgaide.ui.i18n.tr

// 下面这组几何照搬 Melox 的推荐大卡（参考项目/Melox-ssh .../screen/home/HomeScreen.kt
// L952-968）：卡宽 = 封面边长 220dp，卡高 = 220 + 信息区 70 = 290dp，圆角 20dp，
// 卡间距 12dp，左右 contentPadding 16dp，卡片边缘对齐屏幕 16dp（与 Melox 首页一致）。
private val RecentlyAddedCardWidth = 220.dp
private val RecentlyAddedInfoHeight = 70.dp
private val RecentlyAddedCorner = 20.dp
private val RecentlyAddedPageSpacing = 12.dp
private val RecentlyAddedHorizontalPadding = 16.dp
private val RecentlyAddedMetadataHorizontalPadding = 18.dp
private val RecentlyAddedMetadataBottomPadding = 14.dp

/**
 * 「近期上新」横滑大卡 —— Melox 同款。
 *
 * 2026-11-25 用户口径「Melox同款推荐大卡片（我们改名叫近期上新，用来显示之前头图的内容）」。
 *
 * 对齐 Melox `HomeRecommendationCard` 的要点：
 *  · [HorizontalPager] + [PageSize.Fixed]：一张卡一整页，横滑到相邻卡是「一页一页」地吸附，
 *    不是 LazyRow 那种自由滚动 —— 这是 Melox 那张大卡的标志性手感；
 *  · 卡片 = 顶部正方形封面（220dp）+ 下方信息区（70dp），信息区底色是
 *    「封面主色压暗 48%」的纯色带，歌名白色 body1 Bold 单行、歌手白色 68% 单行；
 *  · 封面下半段压着一层「倒影玻璃」（见 [RecentlyAddedReflectionArtwork]）；
 *  · 整卡是一张 miuix [Card]（20dp 圆角、`pressFeedbackType = Sink` 按下下沉）；
 *  · 左右 16dp、卡与卡 12dp、板块底部 14dp（Melox 的 contentPadding / pageSpacing /
 *    HomeRecommendationSectionBottomSpacing）。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RecentlyAddedCarousel(
    songs: List<MusicItem>,
    onMusicClick: (MusicItem) -> Unit,
    onLongClick: (MusicItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (songs.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { songs.size })
    val currentOnClick by rememberUpdatedState(onMusicClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)

    HorizontalPager(
        state = pagerState,
        pageSize = PageSize.Fixed(RecentlyAddedCardWidth),
        contentPadding = PaddingValues(horizontal = RecentlyAddedHorizontalPadding),
        pageSpacing = RecentlyAddedPageSpacing,
        beyondViewportPageCount = 1,
        // 卡片自己是可点击的，横向拖拽仍归 pager
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = AudioSectionBottomSpacing)
            .height(RecentlyAddedCardWidth + RecentlyAddedInfoHeight)
            // ① 左右拉到边界的 miuix 回弹（2026-11-25 用户「近期上新做一下左右拉到边界的
            //    miuix横向越界回弹效果」）。
            //
            // 2026-11-26 用户「优化近期上新、常规曲库、线下Live直播切片、语音素材 这几个在音频页
            // 的横向滑动的越界回弹。现在这几个无法再用户用力滑动后触发，只有在尽头停止时才触发，
            // 这个是不对的。（是不是因为你的miuix越界回弹没有套对）」：
            // 原来这里套的是自研 `bounceOverscroll` —— 它只认 `NestedScrollSource.UserInput`
            // 的位移，甩动（SideEffect）越界的位移全被丢掉，只在 `onPostFling` 里拿残余速度
            // 从 0 弹一下，于是「只有停下才弹、甩到位不弹」。
            // 改成 miuix 自己的 `overScrollHorizontal()`（与音频页竖向 `overScrollVertical()`
            // 同一套实现，甩动越界当时就拉伸回弹，手感/曲线与竖向一致），
            // pager 自带的 overscrollEffect 仍然关掉，避免两套叠加。
            .overScrollHorizontal(),
        overscrollEffect = null,
        // ② 用力滑动多张 + 吸附停下（2026-11-25 用户「改造近期上新允许用户用力滑动时滚动多个
        //    卡片再停下来吸附停止」）：默认 flingBehavior 的 PagerSnapDistance.atMost(1)
        //    只允许越 1 页，甩一下也就走一张；高速时放开到一次最多越 100 页，
        //    低速仍是逐张吸附，松手后由 Pager 自己对齐到最近一页停下。
        flingBehavior = PagerDefaults.flingBehavior(
            state = pagerState,
            pagerSnapDistance = PagerSnapDistance.atMost(100),
        ),
        key = { page -> songs.getOrNull(page)?.stableKey() ?: "recent_$page" },
    ) { page ->
        val song = songs.getOrNull(page) ?: return@HorizontalPager
        RecentlyAddedCard(
            song = song,
            onClick = { currentOnClick(song) },
            onLongClick = { currentOnLongClick(song) },
        )
    }
}

/**
 * 「近期上新」单张卡 —— **完整复刻** Melox 的 `HomeRecommendationCard`
 * （参考项目/Melox-ssh .../screen/home/HomeScreen.kt L691-813）。
 *
 * 构成：
 *  · 卡 = miuix [Card]，圆角 20dp、`insideMargin = 0`、`pressFeedbackType = Sink`（按下整体下沉），
 *    尺寸 220 × (220 + 70)；
 *  · 封面**只占顶部 220dp 那块方图**，自己不带圆角（由 Card 裁掉四角）；
 *  · 下面 70dp 是**信息区**，底色不是渐变，而是「封面主色压暗 48%」
 *    （`lerp(dominantColor, Color.Black, 0.48f)`，取不到就用纯黑）——
 *    所以每首歌的信息区颜色都不一样、跟封面同色系；
 *  · 封面下半段叠加那层「倒影玻璃」，和 Melox 一样是 [RecentlyAddedReflectionArtwork]
 *    画出来的（mesh 扭曲 + 提饱和 + 压暗 + 模糊 + DST_IN 渐变遮罩）；
 *  · 信息区里歌名 `textStyles.body1` + Bold 纯白、歌手 `textStyles.footnote1` 白色 68%，
 *    左右 18dp、底 14dp、两行间距 2dp，都是单行省略。
 *
 * **一张位图干三件事**（跟 Melox 一样）：512px 封面位图同时用于
 * ① 显示、② 取主色、③ 造倒影 —— 不再为取色或倒影把同一张封面解第二遍。
 *
 * 封面还没解出来时走 Melox 的 `homeRecommendationCardReady` 逻辑：先占位一个同样大小的
 * 空盒子、不画卡（避免半张卡闪一下）。倒影还没算好时退回纯封面（Melox 的
 * `homeRecommendationUsesReflection == false` 分支）。
 */
@Composable
private fun RecentlyAddedCard(
    song: MusicItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val context = LocalContext.current
    val cover = rememberLocalFirstCover(song)

    // ① 封面位图（512px，软件位图 —— 取色和 mesh 都要读像素）
    //    解码 + 取色一起在后台做完再一起交出去：Palette 扫 512×512 在主线程上跑会掉帧，
    //    而这两件事本来就依赖同一张位图，拆成两个 state 只会多一帧半成品。
    val artwork by produceState<CardArtwork?>(initialValue = null, key1 = cover) {
        val data = cover ?: run {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            try {
                val request = ImageRequest.Builder(context)
                    .data(data)
                    .size(RecentlyAddedArtworkSizePx)
                    .allowHardware(false)
                    .build()
                val bitmap =
                    (context.imageLoader.execute(request) as? SuccessResult)?.drawable?.toBitmap()
                bitmap?.let { CardArtwork(it, dominantCardColor(it)) }
            } catch (_: Exception) {
                null
            }
        }
    }

    // ② 倒影（mesh + 模糊，放后台算）
    //    高级材质关闭时不算：倒影是模糊材质效果，关闭态直接走下方「纯封面」降级分支
    //    （即加载中本来就会显示的那一版，2026-12-13 用户「直接调用它自带的降级方案」）。
    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    val reflection by produceState<Bitmap?>(initialValue = null, key1 = artwork, key2 = advancedMaterial) {
        if (!advancedMaterial) {
            value = null
            return@produceState
        }
        val source = artwork?.bitmap
        if (source == null) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            runCatching { createRecentlyAddedReflection(source) }.getOrNull()
        }
    }

    // 委派属性没法智能转换，先落成局部值再判空
    val cardArtwork: CardArtwork = artwork ?: run {
        // 封面没就绪：占位同样尺寸的空盒子，不画卡（Melox homeRecommendationCardReady 同款）
        Box(
            modifier = Modifier
                .width(RecentlyAddedCardWidth)
                .height(RecentlyAddedCardWidth + RecentlyAddedInfoHeight),
        )
        return
    }
    val clearArtwork: Bitmap = cardArtwork.bitmap
    val image: ImageBitmap = remember(clearArtwork) { clearArtwork.asImageBitmap() }
    val reflectedArtwork: Bitmap? = reflection

    Card(
        modifier = Modifier
            .width(RecentlyAddedCardWidth)
            .height(RecentlyAddedCardWidth + RecentlyAddedInfoHeight),
        cornerRadius = RecentlyAddedCorner,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(
            color = cardArtwork.infoColor,
            contentColor = Color.White,
        ),
        pressFeedbackType = PressFeedbackType.Sink,
        onClick = onClick,
        onLongPress = onLongClick,
    ) {
        Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
            if (reflectedArtwork != null) {
                // 有倒影：清晰封面 + 倒影一起画（Melox homeRecommendationUsesReflection 分支）
                RecentlyAddedReflectionArtwork(
                    clearArtwork = clearArtwork,
                    reflectedArtwork = reflectedArtwork,
                    clearArtworkHeight = RecentlyAddedCardWidth,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // 倒影还没算好 / 高级材质关闭：只显示清晰封面，别让卡片空着
                Image(
                    bitmap = image,
                    contentDescription = song.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .width(RecentlyAddedCardWidth)
                        .height(RecentlyAddedCardWidth),
                )
            }

            // 信息区：压在卡底，落在下面那 70dp 的纯色带上
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(
                        start = RecentlyAddedMetadataHorizontalPadding,
                        end = RecentlyAddedMetadataHorizontalPadding,
                        bottom = RecentlyAddedMetadataBottomPadding,
                    ),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = song.title?.takeIf { it.isNotBlank() } ?: tr("未知标题", ja = "無題", en = "Untitled", hk = "未知標題"),
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = song.artist?.takeIf { it.isNotBlank() } ?: tr("未知歌手", ja = "不明なアーティスト", en = "Unknown artist", hk = "未知歌手"),
                    style = MiuixTheme.textStyles.footnote1,
                    color = Color.White.copy(alpha = 0.68f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 一张卡片所需的两样东西：封面位图 + 信息区底色。
 * 它们必须同时就绪（底色来自位图），所以打成一个包再交给 UI，避免「先出图再变色」的闪动。
 */
private class CardArtwork(
    val bitmap: Bitmap,
    val infoColor: Color,
)

/**
 * 信息区底色 = 封面主色压暗 48%（Melox `extractArtworkColor()` 后 `lerp(color, Black, 0.48f)`）。
 *
 * 取不到主色就用纯黑兜底 —— 跟 Melox `?: Color.Black` 一致。
 * 注意本函数会扫整张位图，**必须在后台线程调用**。
 */
private fun dominantCardColor(bitmap: Bitmap): Color = runCatching {
    val dominant = Palette.from(bitmap)
        .generate()
        .getDominantColor(Color.Black.toArgb())
    lerp(Color(dominant), Color.Black, 0.48f)
}.getOrDefault(Color.Black)
