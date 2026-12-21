package com.sennagiapp.mgaide.ui.home

import android.graphics.Bitmap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.rememberLocalFirstCover
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import kotlinx.coroutines.Dispatchers
import kotlin.math.max
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
import top.yukonga.miuix.kmp.utils.pressable

// ── 区块几何（MGAide / Melox 口径） ──────────────────────────────────────────
internal val AudioContentInset = 16.dp
internal val AudioSectionTitleStartPadding = 28.dp
internal val AudioSectionTitleTopPadding = 2.dp
internal val AudioSectionTitleEndPadding = 16.dp
internal val AudioSectionTitleBottomPadding = 10.dp
internal val AudioSectionBottomSpacing = 14.dp

private val RecentlyAddedCardWidth = 220.dp
private val RecentlyAddedInfoHeight = 70.dp
private val RecentlyAddedCorner = 20.dp
private val RecentlyAddedPageSpacing = 12.dp
private val RecentlyAddedHorizontalPadding = 16.dp
private val RecentlyAddedMetadataHorizontalPadding = 18.dp
private val RecentlyAddedMetadataBottomPadding = 14.dp

/** 随机推荐最多展示的列数（每列三首）。 */
internal const val HorizontalItemLimit = 10
internal val RandomColumnWidth = 240.dp
internal val RandomPortraitPeek = 28.dp
internal val RandomTabletColumnWidth = 480.dp

/**
 * 区块标题（Melox `HomeSectionTitle` 规格）：标题 28dp、卡片 16dp，标题比卡片多缩进 12dp。
 */
@Composable
internal fun AudioSectionTitle(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = AudioSectionTitleStartPadding,
                top = AudioSectionTitleTopPadding,
                end = AudioSectionTitleEndPadding,
                bottom = AudioSectionTitleBottomPadding,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = MiuixTheme.textStyles.title4,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onBackground,
        )
        trailing?.invoke()
    }
}

// ── 近期上新 ───────────────────────────────────────────────────────────────

/**
 * 「近期上新」横滑大卡（Melox 同款）：`HorizontalPager` + `PageSize.Fixed`，一卡一页吸附；
 * 卡 = 顶部正方形封面（220dp）+ 下方 70dp 信息区，信息区底色为「封面主色压暗 48%」；
 * 封面下半段叠一层倒影玻璃；整卡 miuix Card，按下下沉。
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
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = AudioSectionBottomSpacing)
            .height(RecentlyAddedCardWidth + RecentlyAddedInfoHeight)
            .overScrollHorizontal(),
        overscrollEffect = null,
        // 用力滑动多张 + 吸附停下：高速时放开到一次最多越 100 页，低速仍是逐张吸附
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

/** 一张卡片所需的两样东西：封面位图 + 信息区底色。 */
private class CardArtwork(
    val bitmap: Bitmap,
    val infoColor: Color,
)

@Composable
private fun RecentlyAddedCard(
    song: MusicItem,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val context = LocalContext.current
    val cover = rememberLocalFirstCover(song)

    // 封面位图（512px 软件位图）+ 主色一起在后台算好再交给 UI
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

    // 倒影（mesh + 模糊，放后台算）；高级材质关闭时不算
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

    val cardArtwork: CardArtwork = artwork ?: run {
        // 封面没就绪：占位同样尺寸的空盒子，不画卡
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
                RecentlyAddedReflectionArtwork(
                    clearArtwork = clearArtwork,
                    reflectedArtwork = reflectedArtwork,
                    clearArtworkHeight = RecentlyAddedCardWidth,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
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

/** 信息区底色 = 封面主色压暗 48%。取不到主色用纯黑兜底。**必须在后台线程调用**。 */
private fun dominantCardColor(bitmap: Bitmap): Color = runCatching {
    val dominant = Palette.from(bitmap)
        .generate()
        .getDominantColor(Color.Black.toArgb())
    lerp(Color(dominant), Color.Black, 0.48f)
}.getOrDefault(Color.Black)

// ── 随机推荐 ───────────────────────────────────────────────────────────────

/**
 * 「随机推荐」：一组三首拼成一张融合卡，横向滑动；手机竖屏按视口宽（扣掉 28dp 露头），
 * 手机横屏 / 平板按固定列宽。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RandomRecommendationSection(
    list: List<MusicItem>,
    onMusicClick: (MusicItem) -> Unit,
    onLongClick: (MusicItem) -> Unit,
    onRefresh: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    if (list.isEmpty()) return

    val columns = remember(list) { list.chunked(3).take(HorizontalItemLimit) }
    val contentPadding = AudioContentInset
    var settledAvailableWidth by remember { mutableStateOf(Float.NaN) }
    val columnSpacing = 12.dp
    val minColumnWidth = RandomColumnWidth
    val configuration = LocalConfiguration.current
    val isTablet = configuration.smallestScreenWidthDp >= 600
    val isPortrait = remember(configuration.screenWidthDp, configuration.screenHeightDp) {
        configuration.screenWidthDp < configuration.screenHeightDp
    }

    Column(modifier = modifier.padding(bottom = AudioSectionBottomSpacing)) {
        AudioSectionTitle(
            title = tr("随机推荐", ja = "ランダムおすすめ", en = "Random picks", hk = "隨機推薦"),
            trailing = if (onRefresh == null) {
                null
            } else {
                {
                    val refreshInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .pressable(
                                interactionSource = refreshInteraction,
                                indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                            )
                            .clickable(
                                interactionSource = refreshInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = onRefresh,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MgaideIcons.Refresh,
                            contentDescription = tr("换一批", ja = "入れ替え", en = "Shuffle", hk = "換一批"),
                            tint = MiuixTheme.colorScheme.onSurfaceContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            },
        )

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val liveAvailableWidth = maxWidth - contentPadding * 2
            LaunchedEffect(liveAvailableWidth.value) {
                delay(80)
                settledAvailableWidth = liveAvailableWidth.value
            }
            // 首帧还没有「停稳宽度」（NaN）时回退实时宽，避免 Dp 走 NaN 抛异常
            val settledWidthDp = if (settledAvailableWidth.isNaN()) {
                liveAvailableWidth
            } else {
                settledAvailableWidth.dp
            }
            val portraitColumnWidth = if (settledAvailableWidth.isNaN()) {
                liveAvailableWidth
            } else {
                (settledAvailableWidth.dp - RandomPortraitPeek).coerceAtLeast(120.dp)
            }
            val columnsPerPage = max(
                1,
                ((settledWidthDp + columnSpacing) / (minColumnWidth + columnSpacing)).toInt()
            )
            val columnWidth = if (isTablet) RandomTabletColumnWidth else RandomColumnWidth

            val rowState = androidx.compose.foundation.lazy.rememberLazyListState()
            // 甩动可跨多列，松手吸附到列边界（对齐近期上新的 Pager 手感）；
            // 必须显式 SnapPosition.Start —— 默认 Center 会把列吸到视口正中
            val snapFling = androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior(
                lazyListState = rowState,
                snapPosition = androidx.compose.foundation.gestures.snapping.SnapPosition.Start,
            )
            Box(modifier = Modifier.overScrollHorizontal()) {
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.foundation.LocalOverscrollConfiguration provides null,
                ) {
                    LazyRow(
                        state = rowState,
                        contentPadding = PaddingValues(horizontal = contentPadding),
                        horizontalArrangement = Arrangement.spacedBy(columnSpacing),
                        overscrollEffect = null,
                        flingBehavior = snapFling,
                    ) {
                        items(
                            count = columns.size,
                            key = { index ->
                                columns[index].firstOrNull()?.stableKeyWithIndex(index)
                                    ?: "random_column_$index"
                            },
                            contentType = { "random_recommendation_column" },
                        ) { index ->
                            val width = if (isPortrait && !isTablet) portraitColumnWidth else columnWidth
                            Column(modifier = Modifier.width(width)) {
                                columns[index].forEachIndexed { rowIndex, item ->
                                    RandomRecommendationItemCard(
                                        item = item,
                                        onMusicClick = onMusicClick,
                                        onLongClick = onLongClick,
                                        rowShape = randomRowShape(rowIndex, columns[index].size),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            // 引用一下，避免「未使用」告警（columnsPerPage 仅用于调试/后续扩展）
            @Suppress("UNUSED_EXPRESSION") columnsPerPage
        }
    }
}

/** 融合卡的逐行圆角：首行只圆上、末行只圆下、中间直角，组内只有一首时四角全圆。 */
private fun randomRowShape(index: Int, count: Int): RoundedCornerShape = when {
    count <= 1 -> RoundedCornerShape(20.dp)
    index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    index == count - 1 -> RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
    else -> RoundedCornerShape(0.dp)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RandomRecommendationItemCard(
    item: MusicItem,
    onMusicClick: (MusicItem) -> Unit,
    onLongClick: (MusicItem) -> Unit,
    rowShape: RoundedCornerShape = RoundedCornerShape(20.dp),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val localCover = rememberLocalFirstCover(item)
    val coverRequest = remember(localCover) {
        ImageRequest.Builder(context)
            .data(localCover)
            .crossfade(false)
            .size(160)
            .build()
    }

    // 行高 72dp = 封面 48 + 上下各 12
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(rowShape)
            .background(MiuixTheme.colorScheme.surfaceContainer, rowShape)
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pressable(interactionSource = interactionSource, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = { onMusicClick(item) },
                    onLongClick = { onLongClick(item) }
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Gray.copy(alpha = 0.1f))
                ) {
                    AsyncImage(
                        model = coverRequest,
                        contentDescription = item.title,
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp)
                ) {
                    Text(
                        text = item.title ?: tr("未知标题", ja = "無題", en = "Untitled", hk = "未知標題"),
                        color = MiuixTheme.colorScheme.onBackground,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.artist ?: tr("未知歌手", ja = "不明なアーティスト", en = "Unknown artist", hk = "未知歌手"),
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val moreInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = moreInteraction,
                            indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                            role = Role.Button,
                            onClick = { onLongClick(item) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MgaideIcons.MoreCircle,
                        contentDescription = "More",
                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
