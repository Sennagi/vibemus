package com.sennagiapp.mgaide.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.width
import androidx.compose.ui.layout.Layout
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role
import coil.compose.AsyncImage
import coil.request.ImageRequest
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.rememberLocalFirstCover
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 歌曲在分组中的位置。收藏和分类列表的扁平行共用同一种外观。
 */

internal enum class GroupCornerStyle {
    First, Middle, Last, Single
}

@Composable
private fun FavoritesSongRow(
    item: MusicItem,
    cornerStyle: GroupCornerStyle,
    isEditMode: Boolean,
    isSelected: Boolean,
    query: String = "",
    onMusicClick: (MusicItem) -> Unit,
    onLongClick: (MusicItem) -> Unit,
    onMoreClick: (MusicItem) -> Unit,
    onToggleSelect: (MusicItem) -> Unit,
    // ⚠️ 默认**不要**在行外侧再加水平内边距。
    //
    // 2026-11-30 用户「音乐库那四个加我的收藏的列表，你是不是多层嵌套了。边距有点大，
    // 和 melox 的不像」：原来这里默认 `padding(horizontal = 20.dp)`，而行内那个 Row
    // 又有 start 16 / end 14 —— 两头一叠，单侧实际 36dp，比 Melox 的 16dp 多出一倍多。
    //
    // Melox `MusicTrackRow` 的 `contentPadding` 就是它全部的内边距（modifier 从外部传，
    // 默认 Modifier，外头没人再补），所以这边把水平留白**唯一出处**收敛到行内 Row。
    // 需要的场景（如宫格分支）自己显式传 modifier。
    modifier: Modifier = Modifier,
    // 2026-11-28 用户口径「语音素材页虽然列表样式跟随我的收藏，但是右侧的更多按钮
    // 要做成之前旧版的一个下载加一个试听的按钮」：
    // 右端操作区做成插槽 —— 默认仍是那颗 40dp 的「更多」，素材页换成两枚圆形按钮。
    // 插槽只替换**非编辑态**的右端；编辑态永远是勾选框，两条路径互不干扰。
    trailing: (@Composable () -> Unit)? = null,
    /**
     * 是否显示左侧封面。
     *
     * 2026-11-29 用户「优化语音素材页的列表，它左侧不需要显示专辑图，可以把左侧的灰色图片占位块
     * 去掉」：素材条目基本没有专辑图，留着的就是那块灰占位。素材页传 false，
     * 隐藏封面时文字直接从行首内边距开始。
     */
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
    // 编辑态选中行的底色。
    //
    // 2026-11-30 改成 Melox 扁平行后，行本身不再有常驻卡片底色
    // （原来那个 surfaceContainer 融合块已去掉），所以这里只在**多选选中**时
    // 铺一层淡淡的高亮，其余时候保持透明 —— 与 Melox 的列表观感一致。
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
    val titleColor = MiuixTheme.colorScheme.onBackground
    val subtitleColor = MiuixTheme.colorScheme.onSurfaceContainerVariant

    // 2026-11-30 用户「常规曲库、线下Live、直播切片、音乐收藏页的歌曲列表改一下，
    // 改成和Melox的歌曲列表一样，但我们不需要显示那个SQ、HQ的音质标识，也不需要显示时长」：
    //
    // 对齐 Melox `MusicTrackRow`（参考项目 Melox-ssh/.../library/MusicTrackRow.kt）：
    //  · 行本身**没有卡片底色、没有圆角、没有融合块**，就是列表里一条扁平行；
    //  · 内容内边距 start 16 / top 8 / end 14 / bottom 8（那边 contentPadding 默认值）；
    //  · 封面 48dp、圆角 6dp，与文字间距 12dp；
    //  · 标题 headline2 + Medium，副标题 footnote1；
    //  · 右端一颗 24dp 的「更多」图标（IconButtonDefaults.MinWidth 宽的点击区）。
    // Melox 那边还有音质徽章与时长，用户明确说这两个都不要，所以这里不画。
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
                    // 有右端操作时右侧收窄，与 Melox 的 contentPadding.end 同口径
                    end = if (isEditMode || trailing != null || true) 14.dp else rowHorizontalPadding,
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
                val highlightColor = MiuixTheme.colorScheme.primary
                val annotatedTitle = remember(item.title, query) {
                    buildAnnotatedString {
                        val displayTitle = item.title ?: "Unknown"
                        if (query.isBlank()) {
                            append(displayTitle)
                        } else {
                            val lowerTitle = displayTitle.lowercase()
                            val lowerQuery = query.lowercase()
                            var start = 0
                            while (true) {
                                val idx = lowerTitle.indexOf(lowerQuery, start)
                                if (idx < 0) {
                                    append(displayTitle.substring(start))
                                    break
                                }
                                append(displayTitle.substring(start, idx))
                                withStyle(style = SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold)) {
                                    append(displayTitle.substring(idx, idx + query.length))
                                }
                                start = idx + query.length
                            }
                        }
                    }
                }
                Text(
                    text = annotatedTitle,
                    color = titleColor,
                    // Melox MusicTrackRow 用 MiuixTheme.textStyles.headline2 + Medium
                    style = MiuixTheme.textStyles.headline2,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.artist ?: "Unknown",
                    color = subtitleColor,
                    // Melox 副标题用 footnote1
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
            } else if (trailing != null) {
                trailing()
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

@Composable
internal fun FavoritesGroupHeader(
    title: String,
    count: Int,
    isPinned: Boolean,
    modifier: Modifier = Modifier
) {
    // 搜索详情页不显示分组头部文案
}

/**
 * 在 LazyListScope 内渲染收藏歌曲。置顶歌曲排在前面，两组之间留 [groupGap] 间隔。
 *
 * [viewMode] 为网格时改用与曲库页同一套网格卡片（[LibraryGridCard]）：分组头本来就是空实现，
 * 网格态直接按「置顶在前 + 其余在后」平铺（2026-11-05 用户口径「收藏页帮我加上网格排布」）。
 */
fun LazyListScope.favoritesGroupedItems(
    pinnedList: List<MusicItem>,
    unpinnedList: List<MusicItem>,
    isEditMode: Boolean = false,
    selectedKeys: Set<String> = emptySet(),
    groupGap: Dp = 12.dp,
    query: String = "",
    viewMode: LibraryViewMode = LibraryViewMode.List,
    gridColumns: Int = 2,
    // 网格换列一镜到底重排（2026-11-09）：列数变化时旧/新布局统一插值
    gridReflow: GridReflowState? = null,
    onMusicClick: (MusicItem) -> Unit = {},
    onLongClick: (MusicItem) -> Unit = {},
    onMoreClick: (MusicItem) -> Unit = {},
    onToggleSelect: (MusicItem) -> Unit = {}
) {
    if (viewMode == LibraryViewMode.Grid) {
        val all = pinnedList + unpinnedList
        if (all.isEmpty()) return
        val columns = gridColumns.coerceIn(2, 6)
        val rowCount = (all.size + columns - 1) / columns
        // 行 key 只跟行号走（2026-11-09 修"闪一下"，同曲库网格）
        items(
            count = rowCount,
            key = { rowIdx -> "fav_grid_row_$rowIdx" }
        ) { rowIdx ->
            GridRowReflow(
                reflow = gridReflow,
                rowIndex = rowIdx,
                columns = columns,
                // 同曲库网格：恢复 20dp 内容边距
                modifier = Modifier.padding(horizontal = 20.dp),
            ) {
                for (col in 0 until columns) {
                    val index = rowIdx * columns + col
                    if (index < all.size) {
                        val item = all[index]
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

    if (pinnedList.isNotEmpty()) {
        item(key = "fav_group_pinned_header") {
            FavoritesGroupHeader(title = tr("置顶", ja = "ピン留め", en = "Pinned", hk = "置頂"), count = pinnedList.size, isPinned = true)
        }
        pinnedList.forEachIndexed { index, item ->
            item(key = "fav_pinned_${item.stableKeyWithIndex(index)}") {
                FavoritesSongRow(
                    item = item,
                    // 2026-11-30 改成 Melox 扁平行后行不再融合成块，
                    // 外围圆角已无意义，统一传 Single 即可（行内不再消费它）。
                    cornerStyle = GroupCornerStyle.Single,
                    isEditMode = isEditMode,
                    isSelected = selectedKeys.contains(item.stableKey()),
                    query = query,
                    onMusicClick = onMusicClick,
                    onLongClick = onLongClick,
                    onMoreClick = onMoreClick,
                    onToggleSelect = onToggleSelect
                )
            }
        }
    }

    if (pinnedList.isNotEmpty() && unpinnedList.isNotEmpty()) {
        item(key = "fav_group_gap") {
            Spacer(modifier = Modifier.height(groupGap))
        }
    }

    if (unpinnedList.isNotEmpty()) {
        item(key = "fav_group_unpinned_header") {
            FavoritesGroupHeader(title = tr("收藏", ja = "お気に入り", en = "Favorites", hk = "收藏"), count = unpinnedList.size, isPinned = false)
        }
        unpinnedList.forEachIndexed { index, item ->
            item(key = "fav_unpinned_${item.stableKeyWithIndex(index)}") {
                FavoritesSongRow(
                    item = item,
                    cornerStyle = GroupCornerStyle.Single,
                    isEditMode = isEditMode,
                    isSelected = selectedKeys.contains(item.stableKey()),
                    query = query,
                    onMusicClick = onMusicClick,
                    onLongClick = onLongClick,
                    onMoreClick = onMoreClick,
                    onToggleSelect = onToggleSelect
                )
            }
        }
    }
}

/**
 * 分类页（常规曲库 / 线下Live / 直播切片 / 语音素材）的列表渲染。
 *
 * 分类页按传入的顺序渲染歌曲，每首歌复用收藏页的扁平行 [FavoritesSongRow]。
 *
 * [trailing] 透传给每一行，素材页用它把右端的「更多」换成「下载 + 试听」两枚按钮。
 * 网格态没有「右端插槽」这个概念，[trailing] 只作用于列表态（素材页本来也不给切宫格）。
 *
 * 2026-11-29 用户反馈「宫格现在点不了」：本函数原先只有列表形态，而分类页调用
 * [LibrarySortButton] 时没传 `viewMode` / `onViewModeChange`，菜单里那两项接了空 lambda。
 * 现在补上网格分支，与收藏详情页同一套 [GridRowReflow] + [LibraryGridCard]。
 */
fun LazyListScope.categorySongItems(
    items: List<MusicItem>,
    isEditMode: Boolean = false,
    selectedKeys: Set<String> = emptySet(),
    onMusicClick: (MusicItem) -> Unit = {},
    onLongClick: (MusicItem) -> Unit = {},
    onMoreClick: (MusicItem) -> Unit = {},
    onToggleSelect: (MusicItem) -> Unit = {},
    trailing: (@Composable (MusicItem) -> Unit)? = null,
    viewMode: LibraryViewMode = LibraryViewMode.List,
    gridColumns: Int = 2,
    gridReflow: GridReflowState? = null,
    // 素材页传 false：行内不要左侧封面（2026-11-29 用户口径，见 FavoritesSongRow.showArtwork）
    showArtwork: Boolean = true,
) {
    if (viewMode == LibraryViewMode.Grid) {
        if (items.isEmpty()) return
        val columns = gridColumns.coerceIn(2, 6)
        val rowCount = (items.size + columns - 1) / columns
        // 行 key 只跟行号走（2026-11-09 修"闪一下"，同收藏页 / 曲库页网格）
        items(
            count = rowCount,
            key = { rowIdx -> "category_grid_row_$rowIdx" },
        ) { rowIdx ->
            GridRowReflow(
                reflow = gridReflow,
                rowIndex = rowIdx,
                columns = columns,
                // 同收藏页网格：恢复 20dp 内容边距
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
        val style = when {
            items.size == 1 -> GroupCornerStyle.Single
            index == 0 -> GroupCornerStyle.First
            index == items.lastIndex -> GroupCornerStyle.Last
            else -> GroupCornerStyle.Middle
        }
        item(key = "category_song_${item.stableKeyWithIndex(index)}") {
            FavoritesSongRow(
                item = item,
                cornerStyle = style,
                isEditMode = isEditMode,
                isSelected = selectedKeys.contains(item.stableKey()),
                onMusicClick = onMusicClick,
                onLongClick = onLongClick,
                onMoreClick = onMoreClick,
                onToggleSelect = onToggleSelect,
                trailing = if (trailing != null) {
                    { trailing(item) }
                } else {
                    null
                },
                showArtwork = showArtwork,
            )
        }
    }
}
