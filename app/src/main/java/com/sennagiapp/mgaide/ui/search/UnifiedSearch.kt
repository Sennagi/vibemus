package com.sennagiapp.mgaide.ui.search

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import coil.compose.SubcomposeAsyncImage
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import com.sennagiapp.mgaide.ui.home.LocalMorphSourceCard
import com.sennagiapp.mgaide.ui.home.MorphSourceCard
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role
import com.sennagiapp.mgaide.data.model.AlbumData
import com.sennagiapp.mgaide.data.model.FMData
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import com.sennagiapp.mgaide.ui.i18n.tr

private val SectionCardShape = RoundedCornerShape(20.dp)
private val ItemIconShape = RoundedCornerShape(12.dp)
private val PressEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
private const val MaxCollapsedRows = 2

/**
 * 全局搜索（底栏「搜索」页）统一结果卡片式 UI。
 *
 * 按板块分组：曲库、素材、专辑、听歌记录、我的收藏、工具页、我的页。
 * 曲库优先；每板块最多显示 2 条内容 + 第 3 行「查看更多」，点击展开全部，长按卡片收起。
 */
@Composable
internal fun UnifiedSearchResultsContent(
    query: String,
    categorizedResults: MusicViewModel.CategorizedSearchResult,
    toolEntries: List<ToolSearchEntry>,
    mineEntries: List<MineSearchEntry>,
    enabledSections: Set<String>,
    searchListState: LazyListState,
    listTopPadding: Dp = 0.dp,
    viewModel: MusicViewModel,
    onMusicClick: (MusicItem, List<MusicItem>) -> Unit,
    onMusicLongClick: (MusicItem) -> Unit,
    onAlbumClick: (AlbumData, Rect) -> Unit,
    onToolEntryClick: (ToolSearchEntry) -> Unit,
    onMineEntryClick: (MineSearchEntry) -> Unit,
    onSectionViewMore: (SearchSection, android.graphics.Rect) -> Unit = { _, _ -> },
) {
    val navBarPadding = androidx.compose.foundation.layout.WindowInsets.navigationBars
        .asPaddingValues()
        .calculateBottomPadding()

    val sections = remember(
        query,
        categorizedResults,
        toolEntries,
        mineEntries,
        enabledSections
    ) {
        buildSearchSections(
            query = query,
            categorizedResults = categorizedResults,
            toolEntries = toolEntries,
            mineEntries = mineEntries,
            enabledSections = enabledSections,
        )
    }

    var expandedSections by rememberSaveable { mutableStateOf<Set<String>>(emptySet()) }

    Box(modifier = Modifier.fillMaxSize().bounceOverscroll().scrollEndHaptic()) {
        LazyColumn(
            state = searchListState,
            modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = listTopPadding + 16.dp,
            bottom = 120.dp + navBarPadding,
            start = 16.dp,
            end = 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (sections.isEmpty()) {
            item(key = "empty") {
                EmptySearchState(query = query)
            }
        } else {
            items(
                count = sections.size,
                key = { index -> "section_${sections[index].id}" },
            ) { index ->
                val section = sections[index]
                SearchSectionCard(
                    section = section,
                    query = query,
                    isExpanded = expandedSections.contains(section.id),
                    onToggleExpand = { bounds ->
                        onSectionViewMore(section, bounds)
                    },
                    onCollapse = {
                        expandedSections = expandedSections - section.id
                    },
                    onItemClick = { item, bounds ->
                        // 2026-12-16 用户「不管是歌单搜索还是全局搜索，点击后先排搜索结果，
                        // 然后播放这首歌所属的整个歌单」。
                        when (item) {
                            is SearchResultItem.Song -> onMusicClick(
                                item.item,
                                appendWholeList(
                                    section.items.filterIsInstance<SearchResultItem.Song>().map { it.item },
                                    unifiedSearchFullListFor(section.id, item.item, viewModel)
                                )
                            )
                            is SearchResultItem.Material -> onMusicClick(
                                item.item,
                                appendWholeList(
                                    section.items.filterIsInstance<SearchResultItem.Material>().map { it.item },
                                    unifiedSearchFullListFor(section.id, item.item, viewModel)
                                )
                            )
                            is SearchResultItem.Album -> onAlbumClick(item.album, bounds)
                            is SearchResultItem.Favorite -> onMusicClick(
                                item.item,
                                appendWholeList(
                                    section.items.filterIsInstance<SearchResultItem.Favorite>().map { it.item },
                                    unifiedSearchFullListFor(section.id, item.item, viewModel)
                                )
                            )
                            is SearchResultItem.FM -> onMusicClick(
                                item.item,
                                appendWholeList(
                                    section.items.filterIsInstance<SearchResultItem.FM>().map { it.item },
                                    unifiedSearchFullListFor(section.id, item.item, viewModel)
                                )
                            )
                            is SearchResultItem.Tool -> onToolEntryClick(item.entry)
                            is SearchResultItem.Mine -> onMineEntryClick(item.entry)
                        }
                    },
                    onItemLongClick = { item ->
                        when (item) {
                            is SearchResultItem.Song,
                            is SearchResultItem.Material,
                            is SearchResultItem.Favorite,
                            is SearchResultItem.FM -> onMusicLongClick(item.targetMusicItem())
                            else -> { }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        }
    }
}

internal sealed interface SearchResultItem {
    val key: String
    val title: String
    val path: String

    data class Song(val item: MusicItem) : SearchResultItem {
        override val key: String get() = "song_${item.stableKey()}"
        override val title: String get() = item.title.orEmpty()
        override val path: String get() = "${item.artist?.takeIf { it.isNotBlank() } ?: tr("曲库", ja = "ライブラリ", en = "Library", hk = "曲庫")} · " + tr("歌曲", ja = "曲", en = "Song", hk = "歌曲")
    }

    data class Material(val item: MusicItem) : SearchResultItem {
        override val key: String get() = "mat_${item.stableKey()}"
        override val title: String get() = item.title.orEmpty()
        override val path: String get() = "${item.artist?.takeIf { it.isNotBlank() } ?: tr("素材", ja = "素材", en = "Assets", hk = "素材")} · " + tr("素材", ja = "素材", en = "Assets", hk = "素材")
    }

    data class Album(val album: AlbumData) : SearchResultItem {
        override val key: String get() = "album_${album.title}"
        override val title: String get() = album.title
        override val path: String get() = tr("专辑速听 · ${album.songs.size} 首", ja = "アルバム · ${album.songs.size} 曲", en = "Album · ${album.songs.size} songs", hk = "專輯速聽 · ${album.songs.size} 首")
    }

    data class Favorite(val item: MusicItem) : SearchResultItem {
        override val key: String get() = "fav_${item.stableKey()}"
        override val title: String get() = item.title.orEmpty()
        override val path: String get() = "${item.artist?.takeIf { it.isNotBlank() } ?: tr("我的收藏", ja = "お気に入り", en = "My favorites", hk = "我嘅收藏")} · " + tr("我的收藏", ja = "お気に入り", en = "My favorites", hk = "我嘅收藏")
    }

    data class FM(val item: MusicItem) : SearchResultItem {
        override val key: String get() = "fm_${item.stableKey()}"
        override val title: String get() = item.title.orEmpty()
        override val path: String get() = "${item.artist?.takeIf { it.isNotBlank() } ?: "FM"} · FM"
    }

    data class Tool(val entry: ToolSearchEntry) : SearchResultItem {
        override val key: String get() = "tool_${entry.id}"
        // 条目本身保留中文原值（搜索匹配要靠它），显示时才转译。
        override val title: String get() = searchEntryLabel(entry.title)
        override val path: String get() = searchPathLabel(entry.path)
    }

    data class Mine(val entry: MineSearchEntry) : SearchResultItem {
        override val key: String get() = "mine_${entry.id}"
        override val title: String get() = searchEntryLabel(entry.title)
        override val path: String get() = searchPathLabel(entry.path)
    }
}

private fun SearchResultItem.targetMusicItem(): MusicItem = when (this) {
    is SearchResultItem.Song -> item
    is SearchResultItem.Material -> item
    is SearchResultItem.Favorite -> item
    is SearchResultItem.FM -> item
    else -> error("not a music item")
}

internal data class SearchSection(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val iconBg: Color,
    val items: List<SearchResultItem>,
)

private fun buildSearchSections(
    query: String,
    categorizedResults: MusicViewModel.CategorizedSearchResult,
    toolEntries: List<ToolSearchEntry>,
    mineEntries: List<MineSearchEntry>,
    enabledSections: Set<String>,
): List<SearchSection> {
    val sections = mutableListOf<SearchSection>()

    if ("songs" in enabledSections && categorizedResults.songs.isNotEmpty()) {
        sections.add(
            SearchSection(
                id = "songs",
                title = tr("曲库", ja = "ライブラリ", en = "Library", hk = "曲庫"),
                icon = Icons.Rounded.MusicNote,
                iconBg = Color(0xFFE3F2FD),
                items = categorizedResults.songs.map { SearchResultItem.Song(it) }
            )
        )
    }
    if ("materials" in enabledSections && categorizedResults.materials.isNotEmpty()) {
        sections.add(
            SearchSection(
                id = "materials",
                title = tr("素材", ja = "素材", en = "Assets", hk = "素材"),
                icon = Icons.Rounded.MusicNote,
                iconBg = Color(0xFFFFF3E0),
                items = categorizedResults.materials.map { SearchResultItem.Material(it) }
            )
        )
    }
    if ("albums" in enabledSections && categorizedResults.albums.isNotEmpty()) {
        sections.add(
            SearchSection(
                id = "albums",
                title = tr("专辑", ja = "アルバム", en = "Albums", hk = "專輯"),
                icon = Icons.Rounded.Album,
                iconBg = Color(0xFFF3E5F5),
                items = categorizedResults.albums.map { SearchResultItem.Album(it) }
            )
        )
    }
    if ("favorites" in enabledSections && categorizedResults.favorites.isNotEmpty()) {
        sections.add(
            SearchSection(
                id = "favorites",
                title = tr("我的收藏", ja = "お気に入り", en = "My favorites", hk = "我嘅收藏"),
                icon = Icons.Rounded.Favorite,
                iconBg = Color(0xFFFFE0E6),
                items = categorizedResults.favorites.map { SearchResultItem.Favorite(it) }
            )
        )
    }
    if ("fms" in enabledSections && categorizedResults.fms.isNotEmpty()) {
        sections.add(
            SearchSection(
                id = "fms",
                title = "FM",
                icon = Icons.Rounded.MusicNote,
                iconBg = Color(0xFFFCE4EC),
                items = categorizedResults.fms.map { SearchResultItem.FM(it) }
            )
        )
    }
    if ("tools" in enabledSections && toolEntries.isNotEmpty()) {
        sections.add(
            SearchSection(
                id = "tools",
                title = tr("工具页", ja = "ツール", en = "Tools", hk = "工具頁"),
                icon = Icons.Rounded.Apps,
                iconBg = Color(0xFFE0F7FA),
                items = toolEntries.map { SearchResultItem.Tool(it) }
            )
        )
    }
    if ("mine" in enabledSections && mineEntries.isNotEmpty()) {
        sections.add(
            SearchSection(
                id = "mine",
                title = tr("我的页", ja = "マイページ", en = "Mine", hk = "我嘅頁"),
                icon = Icons.Rounded.Person,
                iconBg = Color(0xFFECEFF1),
                items = mineEntries.map { SearchResultItem.Mine(it) }
            )
        )
    }
    return sections
}

@Composable
private fun SearchSectionCard(
    section: SearchSection,
    query: String,
    isExpanded: Boolean,
    onToggleExpand: (android.graphics.Rect) -> Unit,
    onCollapse: () -> Unit,
    onItemClick: (SearchResultItem, Rect) -> Unit,
    onItemLongClick: (SearchResultItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val showMore = section.items.size > MaxCollapsedRows
    val displayItems = if (isExpanded || !showMore) section.items else section.items.take(MaxCollapsedRows)

    // 正被一镜到底展开的就是这个板块：只把「查看更多」那一行原位藏起来（2026-11-11 用户口径
    // 「要消失而已，不是要整个那一张卡片消失」），板块卡本体照常留在原位。
    val hiddenWhileMorphing = LocalMorphSourceCard.current.let {
        it is MorphSourceCard.SearchSection && it.sectionId == section.id
    }
    Column(
        modifier = modifier
            .clip(SectionCardShape)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = { onCollapse() }
                )
            }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // 板块标题
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(color = section.iconBg, shape = RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = section.icon,
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = section.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "${section.items.size}",
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 内容行
        displayItems.forEachIndexed { index, item ->
            SearchResultRow(
                item = item,
                query = query,
                onClick = { bounds -> onItemClick(item, bounds) },
                onLongClick = { onItemLongClick(item) }
            )
            if (index < displayItems.lastIndex) {
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        // 「查看更多」
        if (showMore && !isExpanded) {
            Spacer(modifier = Modifier.height(6.dp))
            val interactionSource = remember { MutableInteractionSource() }
            val moreButtonBounds = remember { android.graphics.Rect() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (hiddenWhileMorphing) 0f else 1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MiuixTheme.colorScheme.surface)
                    .onGloballyPositioned { coords ->
                        val position = coords.positionInWindow()
                        val size = coords.size
                        moreButtonBounds.set(
                            position.x.toInt(),
                            position.y.toInt(),
                            (position.x + size.width).toInt(),
                            (position.y + size.height).toInt()
                        )
                    }
                    .pressable(interactionSource = interactionSource, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = { onToggleExpand(moreButtonBounds) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tr("查看更多", ja = "もっと見る", en = "See more", hk = "查看更多"),
                    fontSize = 14.sp,
                    color = MiuixTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
internal fun SearchResultRow(
    item: SearchResultItem,
    query: String,
    onClick: (Rect) -> Unit,
    onLongClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    // 封面图在窗口里的实际矩形：一镜到底只从这块图片区域展开（2026-11-11 用户口径
    // 「不要带上下面的标题，图片区域触发即可」），行里的标题/副标题不参与形变。
    var coverBounds by remember { mutableStateOf(Rect.Zero) }
    // 这一行是正被展开的那张专辑：只藏封面图，标题保持原样
    val hiddenWhileMorphing = (item as? SearchResultItem.Album)?.let { albumItem ->
        LocalMorphSourceCard.current.let { it is MorphSourceCard.Album && it.cover == albumItem.album.cover }
    } ?: false

    val iconBg: Color
    val iconVector: ImageVector?
    val iconResId: Int?
    var coverUrl: String? = null
    when (item) {
        is SearchResultItem.Tool -> {
            iconBg = item.entry.iconBg
            iconVector = item.entry.icon
            iconResId = item.entry.iconResId
        }
        is SearchResultItem.Mine -> {
            iconBg = item.entry.iconBg
            iconVector = item.entry.icon
            iconResId = null
        }
        is SearchResultItem.Song -> {
            iconBg = Color(0xFFE3F2FD)
            iconVector = Icons.Rounded.MusicNote
            iconResId = null
            coverUrl = item.item.cover
        }
        is SearchResultItem.Material -> {
            iconBg = Color(0xFFFFF3E0)
            iconVector = Icons.Rounded.MusicNote
            iconResId = null
            coverUrl = item.item.cover
        }
        is SearchResultItem.Album -> {
            iconBg = Color(0xFFF3E5F5)
            iconVector = Icons.Rounded.Album
            iconResId = null
            coverUrl = item.album.cover
        }
        is SearchResultItem.FM -> {
            iconBg = Color(0xFFFCE4EC)
            iconVector = Icons.Rounded.MusicNote
            iconResId = null
            coverUrl = item.item.cover
        }

        is SearchResultItem.Favorite -> {
            iconBg = Color(0xFFFFE0E6)
            iconVector = Icons.Rounded.Favorite
            iconResId = null
            coverUrl = item.item.cover
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Transparent)
            .pressable(interactionSource = interactionSource, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = { onClick(coverBounds) },
                onLongClick = onLongClick
            )
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .alpha(if (hiddenWhileMorphing) 0f else 1f)
                    .clip(ItemIconShape)
                    .background(color = iconBg, shape = ItemIconShape)
                    .onGloballyPositioned { coords ->
                        val position = coords.positionInWindow()
                        val size = coords.size
                        coverBounds = Rect(
                            position.x,
                            position.y,
                            position.x + size.width,
                            position.y + size.height
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if (coverUrl?.isNotBlank() == true) {
                    SubcomposeAsyncImage(
                        model = coverUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        error = {
                            Icon(
                                imageVector = iconVector ?: Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = iconTintFor(iconBg),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    )
                } else if (iconResId != null) {
                    Image(
                        painter = painterResource(iconResId),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Icon(
                        imageVector = iconVector ?: Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = iconTintFor(iconBg),
                        modifier = Modifier.size(22.dp)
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
                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.9f)
                )
                Spacer(modifier = Modifier.height(1.dp))
                HighlightText(
                    text = item.path,
                    query = query,
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
            }
        }
    }
}

@Composable
private fun HighlightText(
    text: String,
    query: String,
    fontSize: TextUnit,
    color: Color,
    fontWeight: FontWeight? = null,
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
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun EmptySearchState(query: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 48.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Text(
            text = if (query.isBlank()) {
                tr("搜索歌曲、素材或作者", ja = "曲・素材・作者を検索", en = "Search songs, assets or creators", hk = "搜尋歌曲、素材或作者")
            } else {
                tr("无结果", ja = "結果なし", en = "No results", hk = "冇結果")
            },
            fontSize = 15.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
    }
}

@Composable
private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier = this.then(
    clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick
    )
)

/**
 * 搜索条目标题 → 显示文案。
 *
 * 条目数据里的 title 同时是搜索匹配依据（`entry.title.contains(q)` 以及 keywords 都按中文写），
 * 所以数据保持中文原值不动，只在这里按语言现取译文；认不出的原样返回。
 */
private fun searchEntryLabel(key: String): String = when (key) {
    // 工具入口
    "手持弹幕" -> tr("手持弹幕", ja = "手持ち弾幕", en = "Handheld danmaku", hk = "手持彈幕")
    "活动情报" -> tr("活动情报", ja = "イベント情報", en = "Events", hk = "活動情報")
    "纪念日" -> tr("纪念日", ja = "記念日", en = "Anniversaries", hk = "紀念日")
    "相册" -> tr("相册", ja = "アルバム", en = "Gallery", hk = "相簿")
    "资源市场" -> tr("资源市场", ja = "リソース市場", en = "Market", hk = "資源市場")
    "毛怪俱乐部" -> tr("毛怪俱乐部", ja = "MGクラブ", en = "MG Club", hk = "毛怪俱樂部")
    // 强地域功能（厦门）也按语言显示译文；毛怪小镇同样走 MG Town。
    "厦门" -> tr("厦门", ja = "アモイ", en = "Xiamen", hk = "廈門")
    "厦门设置" -> tr("厦门设置", ja = "アモイ設定", en = "Xiamen settings", hk = "廈門設定")
    "毛怪小镇" -> tr("毛怪小镇", ja = "MGタウン", en = "MG Town", hk = "毛怪小鎮")
    "毛怪雷达" -> tr("毛怪雷达", ja = "MGレーダー", en = "MG Radar", hk = "毛怪雷達")
    "群聊推荐" -> tr("群聊推荐", ja = "グループ推薦", en = "Group picks", hk = "群聊推薦")
    "百科" -> tr("百科", ja = "百科事典", en = "Wiki", hk = "百科")
    "相关链接" -> tr("相关链接", ja = "関連リンク", en = "Links", hk = "相關連結")
    "直播监听" -> tr("直播监听", ja = "配信監視", en = "Live monitor", hk = "直播監聽")
    "文章推荐" -> tr("文章推荐", ja = "記事推薦", en = "Articles", hk = "文章推薦")
    "响铃音效" -> tr("响铃音效", ja = "着信音", en = "Ringtone", hk = "鈴聲音效")
    "超级小爱" -> tr("超级小爱", ja = "スーパー小愛", en = "Super XiaoAi", hk = "超級小愛")
    "图库搜索" -> tr("图库搜索", ja = "アルバム検索", en = "Search gallery", hk = "圖庫搜尋")
    "弹幕设置" -> tr("弹幕设置", ja = "弾幕設定", en = "Danmaku settings", hk = "彈幕設定")
    // 我的
    "账号设置" -> tr("账号设置", ja = "アカウント設定", en = "Account settings", hk = "帳號設定")
    "个性名片" -> tr("个性名片", ja = "プロフィールカード", en = "Profile card", hk = "個性名片")
    "交换记录" -> tr("交换记录", ja = "交換履歴", en = "Exchange history", hk = "交換記錄")
    "名片交换" -> tr("名片交换", ja = "カード交換", en = "Card exchange", hk = "名片交換")
    "居住" -> tr("居住", ja = "居住地", en = "Location", hk = "居住")
    "留言" -> tr("留言", ja = "メッセージ", en = "Message", hk = "留言")
    "我的打赏" -> tr("我的打赏", ja = "投げ銭履歴", en = "My tips", hk = "我的打賞")
    "使用常识测试" -> tr("使用常识测试", ja = "使い方クイズ", en = "Usage quiz", hk = "使用常識測試")
    "数据同步" -> tr("数据同步", ja = "データ同期", en = "Data sync", hk = "資料同步")
    "应用设置" -> tr("应用设置", ja = "アプリ設定", en = "App settings", hk = "應用設定")
    // 跳过的强地域功能（厦门 / 毛怪小镇），按既定口径保持中文
    else -> key
}

/**
 * 搜索条目路径（如「工具 · 线下」）→ 显示文案。
 * 按「 · 」拆段逐段转译，认不出的段原样保留。
 */
private fun searchPathLabel(path: String): String =
    path.split(" · ").joinToString(" · ") { segment ->
        when (segment) {
            "工具" -> tr("工具", ja = "ツール", en = "Tools", hk = "工具")
            "我的" -> tr("我的", ja = "マイページ", en = "Mine", hk = "我的")
            "线下" -> tr("线下", ja = "オフライン", en = "Offline", hk = "線下")
            "作品" -> tr("作品", ja = "作品", en = "Works", hk = "作品")
            "交流" -> tr("交流", ja = "交流", en = "Community", hk = "交流")
            "设备" -> tr("设备", ja = "デバイス", en = "Device", hk = "裝置")
            "图库" -> tr("图库", ja = "アルバム", en = "Gallery", hk = "圖庫")
            "手持弹幕" -> tr("手持弹幕", ja = "手持ち弾幕", en = "Handheld danmaku", hk = "手持彈幕")
            "厦门" -> tr("厦门", ja = "アモイ", en = "Xiamen", hk = "廈門")
            "账号" -> tr("账号", ja = "アカウント", en = "Account", hk = "帳號")
            "名片" -> tr("名片", ja = "カード", en = "Card", hk = "名片")
            "信息" -> tr("信息", ja = "情報", en = "Info", hk = "資訊")
            "捐赠榜" -> tr("捐赠榜", ja = "支援者一覧", en = "Donors", hk = "捐贈榜")
            "入口" -> tr("入口", ja = "入口", en = "Entry", hk = "入口")
            "设置" -> tr("设置", ja = "設定", en = "Settings", hk = "設定")
            else -> segment
        }
    }

/**
 * 2026-12-16 用户「不管是歌单搜索还是全局搜索，点击后先排搜索结果，然后播放这首歌所属的整个歌单」：
 * 命中项排在前面（保留搜索结果的显示顺序），后面按「所属整表」顺序去重追加。
 */
internal fun appendWholeList(hits: List<MusicItem>, whole: List<MusicItem>): List<MusicItem> {
    if (whole.isEmpty()) return hits
    val seen = HashSet<String>(hits.size + whole.size)
    val out = ArrayList<MusicItem>(hits.size + whole.size)
    for (item in hits) if (seen.add(item.stableKey())) out.add(item)
    for (item in whole) if (seen.add(item.stableKey())) out.add(item)
    return out
}

/**
 * 全局搜索板块对应的「整表」：搜索命中的歌属于哪张表，点播后就把那张表整张接在结果后面。
 * 曲库板块的搜索结果可能来自常规曲库 / 线下 Live / 直播切片（搜索时合并了这三张表），
 * 按命中项实际所在的那张表取整表；三张都不在时退回三表合并。
 */
internal fun unifiedSearchFullListFor(
    sectionId: String?,
    clicked: MusicItem,
    viewModel: MusicViewModel,
): List<MusicItem> = when (sectionId) {
    "songs" -> {
        val key = clicked.stableKey()
        val quku = viewModel.qukuList.value
        val live = viewModel.liveList.value
        val slice = viewModel.sliceList.value
        when {
            quku.any { it.stableKey() == key } -> quku
            live.any { it.stableKey() == key } -> live
            slice.any { it.stableKey() == key } -> slice
            else -> quku + live + slice
        }
    }
    "materials" -> viewModel.materialList.value
    "favorites" -> viewModel.favoritesList.value
    "fms" -> FMData.allFM.flatMap { it.second }
    else -> emptyList()
}
