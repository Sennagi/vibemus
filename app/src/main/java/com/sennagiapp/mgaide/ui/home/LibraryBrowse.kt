package com.sennagiapp.mgaide.ui.home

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import coil.request.ImageRequest
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.rememberLocalFirstCover
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable

// ── 分组模型 ─────────────────────────────────────────────────────────────────

/** 一张专辑（按「专辑名 + 歌手」聚合）。 */
internal data class AlbumGroup(
    val name: String,
    val artist: String,
    val songs: List<MusicItem>,
) {
    val key: String get() = "$name\u0000$artist"
    val cover: MusicItem? get() = songs.firstOrNull { !it.cover.isNullOrBlank() } ?: songs.firstOrNull()

    /** 专辑年份：取专辑内曲目 `date` 字段（yyyy / yyyy-MM 等前四位）的众数，解析不出为 null。 */
    val year: Int? get() = songs.mapNotNull { it.date?.take(4)?.toIntOrNull() }
        .groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
}

/** 一位艺术家（按歌手名聚合）。 */
internal data class ArtistGroup(
    val name: String,
    val songs: List<MusicItem>,
) {
    val cover: MusicItem? get() = songs.firstOrNull { !it.cover.isNullOrBlank() } ?: songs.firstOrNull()

    /** 该艺术家下的专辑数（按 tag + artist 去重）。 */
    val albumCount: Int get() = songs.map { it.tag?.trim().orEmpty() }.distinct().size
}

private const val UNKNOWN_MARKER = "\u0000<unknown>"

/** 曲库 → 专辑分组。专辑名取 `tag` 字段（本地扫描时写入专辑名）；同专辑名不同歌手视为不同专辑。 */
internal fun groupByAlbum(songs: List<MusicItem>): List<AlbumGroup> {
    val map = LinkedHashMap<String, MutableList<MusicItem>>()
    songs.forEach { s ->
        val name = s.tag?.trim().takeIf { !it.isNullOrEmpty() } ?: UNKNOWN_MARKER
        val artist = s.artist?.trim().orEmpty()
        val k = "$name\u0000$artist"
        map.getOrPut(k) { mutableListOf() }.add(s)
    }
    return map.map { (k, list) ->
        val rawName = k.substringBefore('\u0000')
        val name = if (rawName == UNKNOWN_MARKER) "" else rawName
        AlbumGroup(name, k.substringAfter('\u0000'), list)
    }
}

/** 曲库 → 艺术家分组。歌手缺失归入「未知歌手」。 */
internal fun groupByArtist(songs: List<MusicItem>): List<ArtistGroup> {
    val map = LinkedHashMap<String, MutableList<MusicItem>>()
    songs.forEach { s ->
        val name = s.artist?.trim().takeIf { !it.isNullOrEmpty() } ?: UNKNOWN_MARKER
        map.getOrPut(name) { mutableListOf() }.add(s)
    }
    return map.map { (name, list) -> ArtistGroup(if (name == UNKNOWN_MARKER) "" else name, list) }
}

// ── 概览页（音乐库 tab 内容） ────────────────────────────────────────────────

/**
 * 音乐库概览（参考 Melox `LibraryOverviewScreen` 结构、原创实现）：
 * 「专辑」区块标题 + 3 列封面网格预览（2 行）；「艺术家」区块标题 + 白卡列表预览（4 行）。
 * 两个标题都可点，进入对应的全量二级页。
 */
internal fun LazyListScope.libraryBrowseContent(
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    onOpenAlbums: () -> Unit,
    onOpenArtists: () -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit,
    onArtistClick: (ArtistGroup) -> Unit,
    onLongClick: (List<MusicItem>) -> Unit = {},
) {
    item(key = "library_albums_title") {
        BrowseSectionTitle(
            title = tr("专辑", ja = "アルバム", en = "Albums", hk = "專輯"),
            onClick = onOpenAlbums,
        )
    }
    item(key = "library_albums_grid") {
        if (albums.isEmpty()) {
            BrowseEmptyCard()
        } else {
            AlbumGridPreview(
                albums = albums.take(BrowseAlbumColumns * BrowseAlbumPreviewRows),
                columns = BrowseAlbumColumns,
                onAlbumClick = onAlbumClick,
                onLongClick = onLongClick,
            )
        }
    }

    item(key = "library_artists_title") {
        BrowseSectionTitle(
            title = tr("艺术家", ja = "アーティスト", en = "Artists", hk = "藝術家"),
            onClick = onOpenArtists,
        )
    }
    item(key = "library_artists_preview") {
        if (artists.isEmpty()) {
            BrowseEmptyCard()
        } else {
            ArtistPreviewCard(
                artists = artists.take(BrowseArtistPreviewRows),
                onArtistClick = onArtistClick,
            )
        }
    }
}

/**
 * 区块标题（MGAide `AudioSectionTitle` 同口径，2026-12-22 用户「点击专辑、艺术家时不要整行
 * 触发按压反馈，仅右侧小箭头即可」）：
 * · 标题文字**不可点**、整行没有按压反馈 —— 规格 Melox `HomeSectionTitle`
 *   （start 28 / top 2 / end 16 / bottom 10，title4 Medium）；
 * · 右侧 chevron 做成 40dp 圆钮，只有它带 miuix 按压反馈（圆形蒙层）并响应点击，
 *   与 MGAide 随机推荐标题行那颗「换一批」同一种做法。
 */
@Composable
private fun BrowseSectionTitle(title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 28.dp, top = 2.dp, end = 16.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.title4,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        val interaction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .pressable(
                    interactionSource = interaction,
                    indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MgaideIcons.ChevronForward,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private const val BrowseAlbumColumns = 3
private const val BrowseAlbumPreviewRows = 2
private const val BrowseArtistPreviewRows = 4
private val BrowseAlbumHorizontalPadding = 16.dp
private val BrowseAlbumSpacing = 12.dp
private val BrowseSectionBottomPadding = 14.dp

/** 专辑网格（概览 2 行预览 / 全量页共用）：每行 [columns] 张，不足补空位。 */
@Composable
internal fun AlbumGridPreview(
    albums: List<AlbumGroup>,
    columns: Int,
    onAlbumClick: (AlbumGroup) -> Unit,
    onLongClick: (List<MusicItem>) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = BrowseAlbumHorizontalPadding)) {
        albums.chunked(columns).forEach { rowAlbums ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BrowseAlbumSpacing),
            ) {
                rowAlbums.forEach { album ->
                    AlbumGridItem(
                        album = album,
                        onClick = { onAlbumClick(album) },
                        onLongClick = { onLongClick(album.songs) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - rowAlbums.size) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.height(BrowseSectionBottomPadding))
        }
    }
}

/**
 * 专辑卡（Melox `AlbumGridItem` THREE 样式）：18dp 圆角正方形封面 + 6dp 间距 +
 * 专辑名（body2 Medium，单行）+「N 首 年份」（footnote1 12sp，弱色）。
 */
@Composable
internal fun AlbumGridItem(
    album: AlbumGroup,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cover = rememberLocalFirstCover(album.cover)
    val coverRequest = remember(cover) {
        ImageRequest.Builder(context).data(cover).crossfade(false).size(600).build()
    }
    val interaction = remember { MutableInteractionSource() }
    val sinkScale = remember { androidx.compose.animation.core.Animatable(1f) }
    val sinkSpec = remember { androidx.compose.animation.core.spring<Float>(dampingRatio = 0.8f, stiffness = 600f) }
    androidx.compose.runtime.LaunchedEffect(interaction) {
        interaction.interactions.collect { i ->
            when (i) {
                is androidx.compose.foundation.interaction.PressInteraction.Press -> sinkScale.animateTo(0.94f, sinkSpec)
                is androidx.compose.foundation.interaction.PressInteraction.Release,
                is androidx.compose.foundation.interaction.PressInteraction.Cancel -> sinkScale.animateTo(1f, sinkSpec)
            }
        }
    }
    Column(
        modifier = modifier
            .graphicsLayer { scaleX = sinkScale.value; scaleY = sinkScale.value }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(MiuixTheme.colorScheme.surfaceVariant)
        ) {
            AsyncImage(
                model = coverRequest,
                contentDescription = album.name.ifBlank { null },
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Text(
            text = album.name.ifBlank { tr("未知专辑", ja = "不明なアルバム", en = "Unknown album", hk = "未知專輯") },
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp, top = 6.dp, end = 6.dp),
        )
        Text(
            text = albumSubtitle(album),
            style = MiuixTheme.textStyles.footnote1.copy(fontSize = 12.sp),
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 6.dp, top = 2.dp, end = 6.dp),
        )
    }
}

/** 「N 首 年份」；无年份时只显示「N 首」。 */
internal fun albumSubtitle(album: AlbumGroup): String {
    val count = tr("%d 首", ja = "%d 曲", en = "%d songs", hk = "%d 首").format(album.songs.size)
    val year = album.year
    return if (year != null) "$count $year" else count
}

/** 概览页「艺术家」白卡：每行 48dp 圆形头像 + 名字 + 歌曲数 + 右侧数字 + chevron。 */
@Composable
private fun ArtistPreviewCard(
    artists: List<ArtistGroup>,
    onArtistClick: (ArtistGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = BrowseSectionBottomPadding),
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
    ) {
        artists.forEachIndexed { index, artist ->
            ArtistRow(
                artist = artist,
                onClick = { onArtistClick(artist) },
                showChevron = true,
            )
            if (index != artists.lastIndex) BrowseCardDivider()
        }
    }
}

@Composable
private fun BrowseCardDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 76.dp, end = 16.dp)
            .height(0.75.dp)
            .background(MiuixTheme.colorScheme.surfaceContainerHigh),
    )
}

@Composable
private fun BrowseEmptyCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = BrowseSectionBottomPadding),
        insideMargin = PaddingValues(vertical = 32.dp),
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
    ) {
        Text(
            text = tr("暂无内容", ja = "コンテンツがありません", en = "Nothing here yet", hk = "暫無內容"),
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

/**
 * 艺术家行（Melox `LibraryPreviewRow` / `ArtistListItem` 同款）：
 * miuix `BasicComponent` + 48dp 圆形头像 + headline2 Medium 名字 + footnote1「N 首歌曲 · M 张专辑」+
 * 右侧歌曲数（body2 弱色）+ chevron（`onSurfaceVariantActions`）。
 */
@Composable
internal fun ArtistRow(
    artist: ArtistGroup,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showChevron: Boolean = true,
    showCountOnEnd: Boolean = true,
) {
    val context = LocalContext.current
    val cover = rememberLocalFirstCover(artist.cover)
    val coverRequest = remember(cover) {
        ImageRequest.Builder(context).data(cover).crossfade(false).size(200).build()
    }
    BasicComponent(
        modifier = modifier.fillMaxWidth(),
        // 行高口径：48dp 头像 + 上下 12dp = 72dp（与 Melox ArtistListItem 一致）
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        startAction = {
            Box(Modifier.padding(end = 12.dp)) { ArtistArtwork(coverRequest, 48.dp) }
        },
        endActions = if (showChevron || showCountOnEnd) {
            {
                if (showCountOnEnd) {
                    Text(
                        text = artist.songs.size.toString(),
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Spacer(Modifier.width(8.dp))
                }
                if (showChevron) {
                    Icon(
                        imageVector = MgaideIcons.ChevronForward,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        } else null,
        onClick = onClick,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = artist.name.ifBlank { tr("未知歌手", ja = "不明なアーティスト", en = "Unknown artist", hk = "未知歌手") },
                style = MiuixTheme.textStyles.headline2,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artistSubtitle(artist),
                style = MiuixTheme.textStyles.footnote1,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 「N 首歌曲 · M 张专辑」。 */
internal fun artistSubtitle(artist: ArtistGroup): String {
    val songs = tr("%d 首歌曲", ja = "%d 曲", en = "%d songs", hk = "%d 首歌曲").format(artist.songs.size)
    val albums = tr("%d 张专辑", ja = "%d 枚のアルバム", en = "%d albums", hk = "%d 張專輯").format(artist.albumCount)
    return "$songs · $albums"
}

/** 艺术家头像：48dp 圆形，封面缺失时显示 `secondaryContainer` 底 + 人像图标。 */
@Composable
private fun ArtistArtwork(coverRequest: ImageRequest, size: androidx.compose.ui.unit.Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MiuixTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (coverRequest.data != null) {
            AsyncImage(
                model = coverRequest,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Icon(
                imageVector = MgaideIcons.Contacts,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

// ── 二级页 ───────────────────────────────────────────────────────────────────

/** 音乐库 → 全部专辑（3 列网格，滚到底）。 */
@Composable
internal fun LibraryAlbumsScreen(
    albums: List<AlbumGroup>,
    onBack: () -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit,
    onLongClick: (List<MusicItem>) -> Unit = {},
) {
    MgListPage(
        title = tr("专辑", ja = "アルバム", en = "Albums", hk = "專輯"),
        onBack = onBack,
    ) {
        item(key = "albums_grid") {
            AlbumGridPreview(
                albums = albums,
                columns = BrowseAlbumColumns,
                onAlbumClick = onAlbumClick,
                onLongClick = onLongClick,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/** 音乐库 → 全部艺术家（A-Z 索引侧栏 + 列表）。 */
@Composable
internal fun LibraryArtistsScreen(
    artists: List<ArtistGroup>,
    onBack: () -> Unit,
    onArtistClick: (ArtistGroup) -> Unit,
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val sorted = remember(artists) { artists.sortedWith(compareBy({ it.name.isBlank() }, { it.name })) }
    // 字母索引：按名字首字母分桶（中文 / 其它统一进 #）
    val sectionIndex = remember(sorted) { artistSectionIndex(sorted) }
    MgListPage(
        title = tr("艺术家", ja = "アーティスト", en = "Artists", hk = "藝術家"),
        onBack = onBack,
        pinnedContent = {
            AlphabetSideBar(
                sections = sectionIndex,
                onSectionClick = { letter -> sectionIndex[letter]?.let { index -> scope.launch { listState.animateScrollToItem(index) } } },
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        },
    ) {
        items(
            count = sorted.size,
            key = { "artist_${sorted[it].name}" },
            contentType = { "artist_row" },
        ) { index ->
            val artist = sorted[index]
            ArtistRow(artist = artist, onClick = { onArtistClick(artist) })
        }
    }
}

/** 艺术家名 → 字母分区首索引（A-Z，其余归 #）。 */
internal fun artistSectionIndex(artists: List<ArtistGroup>): Map<String, Int> {
    val map = LinkedHashMap<String, Int>()
    artists.forEachIndexed { index, artist ->
        val letter = artistLetter(artist)
        map.getOrPut(letter) { index }
    }
    return map
}

internal fun artistLetter(artist: ArtistGroup): String {
    val name = artist.name.trim()
    if (name.isEmpty()) return "#"
    val c = name.first()
    return if (c in 'A'..'Z') c.toString() else if (c in 'a'..'z') c.uppercaseChar().toString() else "#"
}

/** 右侧 A-Z 字母索引条（拖动 / 点击跳到对应分区）。 */
@Composable
private fun AlphabetSideBar(
    sections: Map<String, Int>,
    onSectionClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val letters = remember(sections) { sections.keys.toList() }
    Column(
        modifier = modifier
            .padding(end = 4.dp)
            .width(24.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letters.forEach { letter ->
            val letterInteraction = remember(letter) { MutableInteractionSource() }
            Text(
                text = letter,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        interactionSource = letterInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = { onSectionClick(letter) },
                    )
                    .padding(vertical = 1.dp),
            )
        }
    }
}

/** 专辑 / 艺术家详情：封面 / 头像 + 标题 + 副标题 + 该组全部歌曲。 */
@Composable
internal fun LibraryGroupDetailScreen(
    title: String,
    subtitle: String,
    songs: List<MusicItem>,
    cover: MusicItem?,
    isArtist: Boolean,
    onBack: () -> Unit,
    currentKey: String?,
    isPlaying: Boolean,
    onPlay: (MusicItem, List<MusicItem>) -> Unit,
    onLongClick: (MusicItem) -> Unit,
    onMoreClick: (MusicItem) -> Unit,
) {
    val context = LocalContext.current
    val coverResolved = rememberLocalFirstCover(cover)
    val coverRequest = remember(coverResolved) {
        ImageRequest.Builder(context).data(coverResolved).crossfade(false).size(600).build()
    }
    MgListPage(
        title = "",
        onBack = onBack,
        showLargeTitle = false,
    ) {
        item(key = "group_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isArtist) 96.dp else 112.dp)
                        .clip(if (isArtist) CircleShape else RoundedCornerShape(18.dp))
                        .background(MiuixTheme.colorScheme.surfaceVariant),
                ) {
                    if (coverResolved != null) {
                        AsyncImage(
                            model = coverRequest,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Icon(
                            imageVector = if (isArtist) MgaideIcons.Contacts else MgaideIcons.Music,
                            contentDescription = null,
                            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            modifier = Modifier.size(36.dp).align(Alignment.Center),
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp),
                ) {
                    Text(
                        text = title,
                        style = MiuixTheme.textStyles.title2,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row { PlayShuffleButtons(songs = songs, onPlay = onPlay) }
                }
            }
        }
        librarySongItems(
            items = songs,
            currentKey = currentKey,
            isPlaying = isPlaying,
            onMusicClick = { item -> onPlay(item, songs) },
            onLongClick = onLongClick,
            onMoreClick = onMoreClick,
        )
    }
}

/** 详情页头部「播放全部 / 随机播放」两颗胶囊按钮。 */
@Composable
private fun PlayShuffleButtons(
    songs: List<MusicItem>,
    onPlay: (MusicItem, List<MusicItem>) -> Unit,
) {
    val playLabel = tr("播放全部", ja = "すべて再生", en = "Play all", hk = "播放全部")
    val shuffleLabel = tr("随机播放", ja = "シャッフル", en = "Shuffle", hk = "隨機播放")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ActionChip(
            icon = MgaideIcons.Play,
            label = playLabel,
            filled = true,
            onClick = { songs.firstOrNull()?.let { onPlay(it, songs) } },
        )
        ActionChip(
            icon = MgaideIcons.Play,
            label = shuffleLabel,
            filled = false,
            onClick = { songs.shuffled().firstOrNull()?.let { onPlay(it, songs.shuffled()) } },
        )
    }
}

@Composable
private fun ActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    filled: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val bg = if (filled) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceContainer
    val fg = if (filled) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .pressable(
                interactionSource = interaction,
                indication = MiuixIndication(fg),
            )
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Text(text = label, style = MiuixTheme.textStyles.footnote1, fontWeight = FontWeight.Medium, color = fg)
    }
}

/** 专辑 / 艺术家在当前曲库中已不存在（扫描刷新后分组消失）时的兜底页。 */
@Composable
internal fun LibraryGroupNotFound(onBack: () -> Unit) {
    MgListPage(
        title = tr("未找到", ja = "見つかりません", en = "Not found", hk = "未找到"),
        onBack = onBack,
    ) {
        item {
            Text(
                text = tr("该专辑或歌手已不在曲库中", ja = "このアルバムまたはアーティストはライブラリにありません", en = "This album or artist is no longer in your library", hk = "該專輯或歌手已不在曲庫中"),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
            )
        }
    }
}
