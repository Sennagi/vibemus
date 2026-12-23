package com.sennagiapp.mgaide.ui.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.rememberLocalFirstCover
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.sennagiapp.mgaide.ui.home.AlbumGroup
import com.sennagiapp.mgaide.ui.home.ArtistGroup
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable

/** 折叠态每个板块最多显示几行；多出来折叠成「查看更多」。 */
private const val MaxCollapsedRows = 2
private val SectionCardShape = RoundedCornerShape(20.dp)
private val ItemIconShape = RoundedCornerShape(10.dp)

/** 搜索结果的一条：歌曲 / 专辑 / 艺术家。 */
internal sealed interface SearchResultItem {
    val key: String
    val title: String
    val path: String

    data class Song(val item: MusicItem) : SearchResultItem {
        override val key: String get() = "song_${item.stableKey()}"
        override val title: String get() = item.title.orEmpty()
        override val path: String get() =
            "${item.artist?.takeIf { it.isNotBlank() } ?: tr("曲库", ja = "ライブラリ", en = "Library", hk = "曲庫")} · " +
                tr("歌曲", ja = "曲", en = "Song", hk = "歌曲")
    }

    data class Album(val album: AlbumGroup) : SearchResultItem {
        override val key: String get() = "album_${album.key}"
        override val title: String get() = album.name
        override val path: String get() = tr(
            "专辑 · ${album.artist.ifBlank { "未知歌手" }} · ${album.songs.size} 首",
            ja = "アルバム · ${album.artist.ifBlank { "不明" }} · ${album.songs.size} 曲",
            en = "Album · ${album.artist.ifBlank { "Unknown" }} · ${album.songs.size} songs",
            hk = "專輯 · ${album.artist.ifBlank { "未知歌手" }} · ${album.songs.size} 首",
        )
    }

    data class Artist(val artist: ArtistGroup) : SearchResultItem {
        override val key: String get() = "artist_${artist.name}"
        override val title: String get() = artist.name
        override val path: String get() = tr(
            "艺术家 · ${artist.songs.size} 首 · ${artist.albumCount} 张专辑",
            ja = "アーティスト · ${artist.songs.size} 曲 · ${artist.albumCount} 枚",
            en = "Artist · ${artist.songs.size} songs · ${artist.albumCount} albums",
            hk = "藝術家 · ${artist.songs.size} 首 · ${artist.albumCount} 張專輯",
        )
    }

    /**
     * 歌词命中：和 [Song] 长得一样（同一首歌、同样可播可长按），区别只在副标题 ——
     * 艺术家换成「搜索命中的那句歌词」，关键字用强调色标出来。
     */
    data class Lyric(val match: LyricMatch) : SearchResultItem {
        override val key: String get() = "lyric_${match.item.stableKey()}"
        override val title: String get() = match.item.title.orEmpty()
        override val path: String get() = match.line
    }
}

/** 一个结果板块：id + 标题 + 图标 + 图标底色 + 条目。 */
internal data class SearchSection(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val iconBg: Color,
    val items: List<SearchResultItem>,
)

/** 按板块分组：歌曲优先、其次专辑、艺术家；每板块只装匹配项。匹配不区分大小写。 */
internal fun buildSearchSections(
    query: String,
    songs: List<MusicItem>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    lyricHits: List<LyricMatch> = emptyList(),
): List<SearchSection> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    val lower = q.lowercase()
    fun match(vararg fields: String?): Boolean = fields.any { it?.lowercase()?.contains(lower) == true }

    val songHits = songs.filter { match(it.title, it.artist, it.tag) }
    val albumHits = albums.filter { match(it.name, it.artist) }
    val artistHits = artists.filter { match(it.name) }

    return buildList {
        if (songHits.isNotEmpty()) {
            add(
                SearchSection(
                    id = "songs",
                    title = tr("歌曲", ja = "曲", en = "Songs", hk = "歌曲"),
                    icon = MgaideIcons.Music,
                    iconBg = Color(0xFFE3F2FD),
                    items = songHits.map { SearchResultItem.Song(it) },
                )
            )
        }
        if (albumHits.isNotEmpty()) {
            add(
                SearchSection(
                    id = "albums",
                    title = tr("专辑", ja = "アルバム", en = "Albums", hk = "專輯"),
                    icon = MgaideIcons.Notes,
                    iconBg = Color(0xFFF3E5F5),
                    items = albumHits.map { SearchResultItem.Album(it) },
                )
            )
        }
        if (artistHits.isNotEmpty()) {
            add(
                SearchSection(
                    id = "artists",
                    title = tr("艺术家", ja = "アーティスト", en = "Artists", hk = "藝術家"),
                    icon = MgaideIcons.Contacts,
                    iconBg = Color(0xFFFFE0E6),
                    items = artistHits.map { SearchResultItem.Artist(it) },
                )
            )
        }
        if (lyricHits.isNotEmpty()) {
            add(
                SearchSection(
                    id = "lyrics",
                    title = tr("歌词", ja = "歌詞", en = "Lyrics", hk = "歌詞"),
                    icon = com.sennagiapp.mgaide.ui.theme.AppIcons.Lyrics,
                    iconBg = Color(0xFFE8F5E9),
                    items = lyricHits.map { SearchResultItem.Lyric(it) },
                )
            )
        }
    }
}

/**
 * 搜索结果列表（照抄 MGAide `UnifiedSearchResultsContent`，只保留本地曲库的三类板块）。
 * 每板块最多显示 2 条 + 「查看更多」，点开原地展开全部，长按卡片收起。
 */
@Composable
internal fun SearchResultsContent(
    query: String,
    sections: List<SearchSection>,
    allSongs: List<MusicItem>,
    onSongClick: (MusicItem, List<MusicItem>) -> Unit,
    onSongLongClick: (MusicItem) -> Unit,
    onAlbumClick: (AlbumGroup) -> Unit,
    onArtistClick: (ArtistGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expandedSections by rememberSaveable { mutableStateOf<Set<String>>(emptySet()) }

    Box(modifier = modifier.fillMaxSize().bounceOverscroll()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 16.dp,
                bottom = 120.dp,
                start = 16.dp,
                end = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (sections.isEmpty()) {
                item(key = "empty") { EmptySearchState(query = query) }
            } else {
                items(
                    count = sections.size,
                    key = { index -> "section_${sections[index].id}" },
                ) { index ->
                    val section = sections[index]
                    SearchSectionCard(
                        section = section,
                        query = query,
                        isExpanded = section.id in expandedSections,
                        onToggleExpand = {
                            expandedSections =
                                if (section.id in expandedSections) expandedSections - section.id
                                else expandedSections + section.id
                        },
                        onItemClick = { item ->
                            when (item) {
                                is SearchResultItem.Song -> onSongClick(
                                    item.item,
                                    // MGAide 口径「点击后先排搜索结果，然后播放这首歌所属的整个列表」：
                                    // 队列 = 本板块搜索命中 + 全库其余（去重）
                                    appendWholeList(
                                        section.items.filterIsInstance<SearchResultItem.Song>().map { it.item },
                                        allSongs,
                                    ),
                                )
                                is SearchResultItem.Lyric -> onSongClick(
                                    item.match.item,
                                    appendWholeList(
                                        section.items.filterIsInstance<SearchResultItem.Lyric>().map { it.match.item },
                                        allSongs,
                                    ),
                                )
                                is SearchResultItem.Album -> onAlbumClick(item.album)
                                is SearchResultItem.Artist -> onArtistClick(item.artist)
                            }
                        },
                        onItemLongClick = { item ->
                            when (item) {
                                is SearchResultItem.Song -> onSongLongClick(item.item)
                                is SearchResultItem.Lyric -> onSongLongClick(item.match.item)
                                else -> Unit
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** MGAide `appendWholeList`：先排搜索命中，再接上整个列表里没命中的歌（按 stableKey 去重）。 */
internal fun appendWholeList(hits: List<MusicItem>, whole: List<MusicItem>): List<MusicItem> {
    val hitKeys = hits.map { it.stableKey() }.toSet()
    return hits + whole.filter { it.stableKey() !in hitKeys }
}

/**
 * 板块卡片（照抄 MGAide `SearchSectionCard`）：surfaceContainer 卡 + 20dp 圆角 + 内边距 16×12，
 * 标题行 = 28dp 圆角图标块 + 16sp Bold 标题 + 右侧 13sp 数量；内容行间距 6dp；
 * 「查看更多」是 surface 底 + 12dp 圆角 + 高 ≥44dp + primary 14sp Medium。
 */
@Composable
private fun SearchSectionCard(
    section: SearchSection,
    query: String,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onItemClick: (SearchResultItem) -> Unit,
    onItemLongClick: (SearchResultItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val showMore = section.items.size > MaxCollapsedRows
    val displayItems = if (isExpanded || !showMore) section.items else section.items.take(MaxCollapsedRows)

    Column(
        modifier = modifier
            .clip(SectionCardShape)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        // 板块标题
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(color = section.iconBg, shape = RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = section.icon,
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(16.dp),
                )
            }
            Text(
                text = section.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "${section.items.size}",
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 内容行
        displayItems.forEachIndexed { index, item ->
            SearchResultRow(
                item = item,
                query = query,
                onClick = { onItemClick(item) },
                onLongClick = { onItemLongClick(item) },
            )
            if (index < displayItems.lastIndex) {
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        // 「查看更多」
        if (showMore && !isExpanded) {
            Spacer(modifier = Modifier.height(6.dp))
            val interactionSource = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MiuixTheme.colorScheme.surface)
                    .pressable(
                        interactionSource = interactionSource,
                        indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                    )
                    .combinedClickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = onToggleExpand,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("查看更多", ja = "もっと見る", en = "See more", hk = "查看更多"),
                    fontSize = 14.sp,
                    color = MiuixTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

/**
 * 结果行（照抄 MGAide `SearchResultRow`）：40dp 圆角封面/图标块 + 高亮标题 15sp Medium +
 * 高亮副标题 12sp；行高 ≥56dp；点击播 / 长按弹歌曲菜单。
 */
@Composable
private fun SearchResultRow(
    item: SearchResultItem,
    query: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val context = LocalContext.current

    val iconBg: Color
    val iconVector: ImageVector
    val coverModel: Any?
    when (item) {
        is SearchResultItem.Song -> {
            iconBg = Color(0xFFE3F2FD)
            iconVector = MgaideIcons.Music
            val localCover = rememberLocalFirstCover(item.item)
            coverModel = remember(localCover) {
                localCover?.let {
                    ImageRequest.Builder(context).data(it).crossfade(false).size(200).build()
                }
            }
        }
        is SearchResultItem.Lyric -> {
            // 歌词命中：与歌曲行完全同款（封面 + 歌名），副标题是命中的那句歌词
            iconBg = Color(0xFFE3F2FD)
            iconVector = MgaideIcons.Music
            val localCover = rememberLocalFirstCover(item.match.item)
            coverModel = remember(localCover) {
                localCover?.let {
                    ImageRequest.Builder(context).data(it).crossfade(false).size(200).build()
                }
            }
        }
        is SearchResultItem.Album -> {
            iconBg = Color(0xFFF3E5F5)
            iconVector = MgaideIcons.Notes
            val localCover = rememberLocalFirstCover(item.album.cover)
            coverModel = remember(localCover) {
                localCover?.let {
                    ImageRequest.Builder(context).data(it).crossfade(false).size(200).build()
                }
            }
        }
        is SearchResultItem.Artist -> {
            iconBg = Color(0xFFFFE0E6)
            iconVector = MgaideIcons.Contacts
            val localCover = rememberLocalFirstCover(item.artist.cover)
            coverModel = remember(localCover) {
                localCover?.let {
                    ImageRequest.Builder(context).data(it).crossfade(false).size(200).build()
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .pressable(
                interactionSource = interactionSource,
                indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(ItemIconShape)
                    .background(color = iconBg, shape = ItemIconShape),
                contentAlignment = Alignment.Center,
            ) {
                if (coverModel != null) {
                    AsyncImage(
                        model = coverModel,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = null,
                        tint = iconTintFor(iconBg),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                HighlightText(
                    text = item.title,
                    query = query,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                )
                Spacer(modifier = Modifier.height(1.dp))
                if (item is SearchResultItem.Lyric) {
                    // 歌词命中：副标题是命中的那句歌词，关键字用强调色高亮。
                    // 若关键字在句子里偏后、单行省略会把高亮截掉，就把句首让出来保证命中词可见。
                    HighlightText(
                        text = highlightWindow(item.match.line, query),
                        query = query,
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        maxLines = 2,
                    )
                } else {
                    HighlightText(
                        text = item.path,
                        query = query,
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    )
                }
            }
        }
    }
}

/** 图标底色对应的图标着色：这些底色全是浅色，取偏深的同色相（照 MGAide `iconTintFor` 的效果）。 */
private fun iconTintFor(bg: Color): Color = when (bg) {
    Color(0xFFE3F2FD) -> Color(0xFF1E88E5)
    Color(0xFFF3E5F5) -> Color(0xFF8E24AA)
    Color(0xFFFFE0E6) -> Color(0xFFD81B60)
    Color(0xFFE8F5E9) -> Color(0xFF43A047)
    else -> Color(0xFF666666)
}

/**
 * 歌词行展示窗口：保留从命中的关键字附近开始的片段，前面加「…」。
 * 单/双行省略从左到右截断，若不裁句首，命中词在长句后半段时高亮会被省略号吃掉。
 * 命中词在 40% 以内原样返回；否则从句首往后留一点上下文（约 6 个字符）。
 */
private fun highlightWindow(line: String, query: String): String {
    if (query.isBlank()) return line
    val lowerLine = line.lowercase()
    val lowerQuery = query.lowercase()
    val idx = lowerLine.indexOf(lowerQuery)
    if (idx < 0) return line
    val keepStart = (line.length * 0.4).toInt()
    if (idx <= keepStart) return line
    val start = (idx - 6).coerceAtLeast(0)
    return "…" + line.substring(start)
}

/** 高亮文本（照抄 MGAide `HighlightText`）：命中部分用 primary + Bold。 */
@Composable
private fun HighlightText(
    text: String,
    query: String,
    fontSize: TextUnit,
    color: Color,
    fontWeight: FontWeight? = null,
    maxLines: Int = 1,
) {
    val highlightColor = MiuixTheme.colorScheme.primary
    val annotated = remember(text, query) {
        buildAnnotatedString {
            if (query.isBlank()) {
                append(text)
            } else {
                val lowerText = text.lowercase()
                val lowerQuery = query.lowercase()
                var start = 0
                while (true) {
                    val idx = lowerText.indexOf(lowerQuery, start)
                    if (idx < 0) {
                        append(text.substring(start))
                        break
                    }
                    append(text.substring(start, idx))
                    withStyle(style = SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold)) {
                        append(text.substring(idx, idx + query.length))
                    }
                    start = idx + query.length
                }
            }
        }
    }

    Text(
        text = annotated,
        fontSize = fontSize,
        color = color,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/** 空结果提示（照抄 MGAide `EmptySearchState`）。 */
@Composable
private fun EmptySearchState(query: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 48.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Text(
            text = if (query.isBlank()) {
                tr("搜索歌曲、专辑或艺术家", ja = "曲・アルバム・アーティストを検索", en = "Search songs, albums or artists", hk = "搜尋歌曲、專輯或藝術家")
            } else {
                tr("无结果", ja = "結果なし", en = "No results", hk = "冇結果")
            },
            fontSize = 15.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
        )
    }
}
