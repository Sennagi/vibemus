package com.sennagiapp.mgaide.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.rememberLocalFirstCover
import com.sennagiapp.mgaide.ui.i18n.tr

/** 歌曲在分组中的位置（列表首/中/末/单条）。 */
internal enum class GroupCornerStyle {
    First, Middle, Last, Single
}

/**
 * 曲库扁平行（MGAide 常规曲库同款，对齐 Melox `MusicTrackRow`）：
 *  · 行本身没有卡片底色、没有圆角，就是列表里一条扁平行；
 *  · 内容内边距 start 16 / top 8 / end 14 / bottom 8；
 *  · 封面 48dp、圆角 6dp，与文字间距 12dp；
 *  · 标题 headline2 + Medium，副标题 footnote1；
 *  · 右端一颗 24dp 的「更多」图标（40dp 点击区）。
 */
@Composable
internal fun LibrarySongRow(
    item: MusicItem,
    isEditMode: Boolean,
    isSelected: Boolean,
    onMusicClick: (MusicItem) -> Unit,
    onLongClick: (MusicItem) -> Unit,
    onMoreClick: (MusicItem) -> Unit,
    onToggleSelect: (MusicItem) -> Unit,
    modifier: Modifier = Modifier,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    showArtwork: Boolean = true,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val localCover = rememberLocalFirstCover(item)
    val coverRequest = remember(localCover) {
        ImageRequest.Builder(context)
            .data(localCover)
            .crossfade(false)
            .size(200)
            .build()
    }
    // 多选选中时铺一层淡淡的高亮，其余时候保持透明
    val selectionColor =
        if (isEditMode && isSelected) {
            val base = MiuixTheme.colorScheme.surfaceContainer
            if (base.luminance() < 0.5f) {
                lerp(base, Color.White, 0.10f)
            } else {
                lerp(base, Color.Black, 0.06f)
            }
        } else {
            Color.Transparent
        }
    val titleColor = if (isCurrent) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onBackground
    val subtitleColor = MiuixTheme.colorScheme.onSurfaceContainerVariant

    val rowHorizontalPadding = 16.dp
    val rowVerticalPadding = 8.dp
    val artworkSize = 48.dp
    val artworkCorner = 6.dp
    val artworkGap = 12.dp

    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .background(selectionColor)
            .pressable(
                interactionSource = interactionSource,
                indication = MiuixIndication(MiuixTheme.colorScheme.onBackground)
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    if (isEditMode) {
                        onToggleSelect(item)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    } else {
                        onMusicClick(item)
                    }
                },
                onLongClick = {
                    if (isEditMode) {
                        onToggleSelect(item)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    } else {
                        onLongClick(item)
                    }
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = rowHorizontalPadding,
                    top = rowVerticalPadding,
                    end = 14.dp,
                    bottom = rowVerticalPadding,
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showArtwork) {
                Box(
                    modifier = Modifier
                        .size(artworkSize)
                        .clip(RoundedCornerShape(artworkCorner))
                        .background(Color.Gray.copy(alpha = 0.1f))
                ) {
                    AsyncImage(
                        model = coverRequest,
                        contentDescription = item.title,
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = if (showArtwork) artworkGap else 0.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isCurrent) {
                        // 正在播放：标题前一个小标记
                        Text(
                            text = if (isPlaying) "♪ " else "♩ ",
                            color = titleColor,
                            style = MiuixTheme.textStyles.footnote1,
                            maxLines = 1,
                        )
                    }
                    Text(
                        text = item.title ?: tr("未知标题", ja = "無題", en = "Untitled", hk = "未知標題"),
                        color = titleColor,
                        style = MiuixTheme.textStyles.headline2,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.artist ?: tr("未知歌手", ja = "不明なアーティスト", en = "Unknown artist", hk = "未知歌手"),
                    color = subtitleColor,
                    style = MiuixTheme.textStyles.footnote1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isEditMode) {
                Checkbox(
                    state = if (isSelected) ToggleableState.On else ToggleableState.Off,
                    onClick = { onToggleSelect(item) },
                    modifier = Modifier.size(26.dp)
                )
            } else {
                val moreInteraction = remember { MutableInteractionSource() }
                val morePressed by moreInteraction.collectIsPressedAsState()
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = moreInteraction,
                            indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                            role = Role.Button,
                            onClick = { onMoreClick(item) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "More",
                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(24.dp).alpha(if (morePressed) 0.45f else 1f)
                    )
                }
            }
        }
    }
}

/**
 * 曲库列表渲染（MGAide `categorySongItems` 同款）：列表态逐行扁平行，宫格态
 * `GridRowReflow` + [LibraryGridCard]。
 */
internal fun LazyListScope.librarySongItems(
    items: List<MusicItem>,
    isEditMode: Boolean = false,
    selectedKeys: Set<String> = emptySet(),
    currentKey: String? = null,
    isPlaying: Boolean = false,
    onMusicClick: (MusicItem) -> Unit = {},
    onLongClick: (MusicItem) -> Unit = {},
    onMoreClick: (MusicItem) -> Unit = {},
    onToggleSelect: (MusicItem) -> Unit = {},
    viewMode: LibraryViewMode = LibraryViewMode.List,
    gridColumns: Int = 2,
    gridReflow: GridReflowState? = null,
) {
    if (viewMode == LibraryViewMode.Grid) {
        if (items.isEmpty()) return
        val columns = gridColumns.coerceIn(2, 6)
        val rowCount = (items.size + columns - 1) / columns
        items(
            count = rowCount,
            key = { rowIdx -> "library_grid_row_$rowIdx" },
        ) { rowIdx ->
            GridRowReflow(
                reflow = gridReflow,
                rowIndex = rowIdx,
                columns = columns,
                modifier = Modifier.padding(horizontal = 20.dp),
            ) {
                for (col in 0 until columns) {
                    val index = rowIdx * columns + col
                    if (index < items.size) {
                        val item = items[index]
                        val songKey = item.stableKey()
                        key(songKey) {
                            LibraryGridCard(
                                modifier = Modifier.width(160.dp),
                                song = item,
                                isEditMode = isEditMode,
                                isSelected = selectedKeys.contains(songKey),
                                onSelectToggle = { onToggleSelect(item) },
                                onPlay = { onMusicClick(item) },
                                onLongPress = { onLongClick(item) },
                                onTitleClick = { onMoreClick(item) },
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
        return
    }
    items.forEachIndexed { index, item ->
        item(key = "library_song_${item.stableKeyWithIndex(index)}") {
            LibrarySongRow(
                item = item,
                isEditMode = isEditMode,
                isSelected = selectedKeys.contains(item.stableKey()),
                isCurrent = currentKey != null && item.stableKey() == currentKey,
                isPlaying = isPlaying,
                onMusicClick = onMusicClick,
                onLongClick = onLongClick,
                onMoreClick = onMoreClick,
                onToggleSelect = onToggleSelect,
            )
        }
    }
}
