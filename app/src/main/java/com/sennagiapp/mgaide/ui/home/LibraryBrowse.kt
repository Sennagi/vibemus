package com.sennagiapp.mgaide.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.rememberLocalFirstCover
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable

/** 一张专辑（按「专辑名 + 歌手」聚合）。 */
internal data class AlbumGroup(
    val name: String,
    val artist: String,
    val songs: List<MusicItem>,
) {
    val key: String get() = "$name\u0000$artist"
    val cover: MusicItem? get() = songs.firstOrNull { !it.cover.isNullOrBlank() } ?: songs.firstOrNull()
}

/** 一位艺术家（按歌手名聚合）。 */
internal data class ArtistGroup(
    val name: String,
    val songs: List<MusicItem>,
) {
    val cover: MusicItem? get() = songs.firstOrNull { !it.cover.isNullOrBlank() } ?: songs.firstOrNull()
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

/**
 * 音乐库页内容（参考 Melox 结构、原创实现）：上半「专辑」2 列封面网格（专辑名 + 歌手），
 * 下半「艺术家」列表（圆形头像 + 名字 + 歌曲数）。
 *
 * 作为 LazyListScope 扩展挂到 MgListPage 的内容里，顶栏 / 底栏 / mini 由 HomeScreen 统一管。
 */
internal fun LazyListScope.libraryBrowseContent(
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    onAlbumClick: (AlbumGroup) -> Unit,
    onArtistClick: (ArtistGroup) -> Unit,
    onLongClick: (List<MusicItem>) -> Unit = {},
) {
    if (albums.isEmpty() && artists.isEmpty()) return

    item(key = "library_albums_title") {
        AudioSectionTitle(tr("专辑", ja = "アルバム", en = "Albums", hk = "專輯"))
    }
    item(key = "library_albums_grid") {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val columns = 2
            val spacing = 12.dp
            val horizontal = 16.dp
            Column(modifier = Modifier.padding(horizontal = horizontal)) {
                albums.chunked(columns).forEach { rowAlbums ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing),
                    ) {
                        rowAlbums.forEach { album ->
                            AlbumCard(
                                album = album,
                                onClick = { onAlbumClick(album) },
                                onLongClick = { onLongClick(album.songs) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        // 最后一行不足两列时补空位，保持卡宽一致
                        repeat(columns - rowAlbums.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }

    item(key = "library_artists_title") {
        Spacer(Modifier.height(4.dp))
        AudioSectionTitle(tr("艺术家", ja = "アーティスト", en = "Artists", hk = "藝術家"))
    }
    items(
        count = artists.size,
        key = { "library_artist_${artists[it].name}" },
        contentType = { "library_artist_row" },
    ) { index ->
        val artist = artists[index]
        ArtistRow(
            artist = artist,
            onClick = { onArtistClick(artist) },
            onLongClick = { onLongClick(artist.songs) },
        )
    }
}

/** 专辑卡：正方形封面（圆角 14dp）+ 专辑名（单行）+ 歌手（单行，弱色）。 */
@Composable
private fun AlbumCard(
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
    Column(
        modifier = modifier
            .pressable(
                interactionSource = interaction,
                indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
            )
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Gray.copy(alpha = 0.1f))
        ) {
            AsyncImage(
                model = coverRequest,
                contentDescription = album.name.ifBlank { null },
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = album.name.ifBlank { tr("未知专辑", ja = "不明なアルバム", en = "Unknown album", hk = "未知專輯") },
            color = MiuixTheme.colorScheme.onBackground,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = album.artist.ifBlank { tr("未知歌手", ja = "不明なアーティスト", en = "Unknown artist", hk = "未知歌手") },
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 艺术家行：52dp 圆形头像 + 名字（headline2）+ 歌曲数（footnote1）+ 右侧箭头。 */
@Composable
private fun ArtistRow(
    artist: ArtistGroup,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cover = rememberLocalFirstCover(artist.cover)
    val coverRequest = remember(cover) {
        ImageRequest.Builder(context).data(cover).crossfade(false).size(200).build()
    }
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .pressable(
                interactionSource = interaction,
                indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
            )
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(start = 16.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(Color.Gray.copy(alpha = 0.1f))
        ) {
            AsyncImage(
                model = coverRequest,
                contentDescription = artist.name.ifBlank { null },
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp)
        ) {
            Text(
                text = artist.name.ifBlank { tr("未知歌手", ja = "不明なアーティスト", en = "Unknown artist", hk = "未知歌手") },
                color = MiuixTheme.colorScheme.onBackground,
                style = MiuixTheme.textStyles.headline2,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = tr("%d 首歌曲", ja = "%d 曲", en = "%d songs", hk = "%d 首歌曲").format(artist.songs.size),
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                style = MiuixTheme.textStyles.footnote1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = MgaideIcons.ChevronForward,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(20.dp),
        )
    }
}
