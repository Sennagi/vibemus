package com.sennagiapp.mgaide.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarDropdown
import com.sennagiapp.mgaide.ui.components.currentSecondaryPageBackdrop
import com.sennagiapp.mgaide.ui.components.glassTopBarButtonCorner
import com.sennagiapp.mgaide.ui.components.rememberLocalFirstCover
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import com.sennagiapp.mgaide.ui.i18n.tr

/** 曲库视图模式：列表（默认）/ 宫格（封面网格） */
enum class LibraryViewMode { List, Grid }

/** 曲库排序（与 MGAide 口径一致：添加时间 / 歌曲日期 / 标题，各升降序）。 */
enum class MusicLibrarySortMode {
    AddedTimeDesc,
    AddedTimeAsc,
    DateDesc,
    DateAsc,
    TitleAsc,
    TitleDesc
}

/** 歌曲日期排序键：支持 yyyy/MM/dd、yyyy-MM-dd、yyyy.MM.dd、MM/dd 与纯数字。 */
fun musicDateSortKey(dateStr: String?): Long {
    val raw = dateStr?.trim().orEmpty()
    if (raw.isBlank()) return 0L
    return try {
        val parts = raw.split("/", "-", ".")
        when (parts.size) {
            3 -> {
                val year = parts[0].toIntOrNull() ?: 0
                val month = parts[1].toIntOrNull() ?: 1
                val day = parts[2].toIntOrNull() ?: 1
                year * 10000L + month * 100L + day
            }
            2 -> {
                val month = parts[0].toIntOrNull() ?: 1
                val day = parts[1].toIntOrNull() ?: 1
                month * 100L + day
            }
            else -> parts.firstOrNull()?.toLongOrNull() ?: 0L
        }
    } catch (_: Exception) {
        0L
    }
}

/** 曲库排序（与 MGAide `sortCategorySongs` 逐行一致）。 */
fun sortLibrarySongs(list: List<MusicItem>, sortMode: MusicLibrarySortMode): List<MusicItem> = when (sortMode) {
    MusicLibrarySortMode.AddedTimeDesc -> list.sortedByDescending { it.index ?: 0 }
    MusicLibrarySortMode.AddedTimeAsc -> list.sortedBy { it.index ?: 0 }
    MusicLibrarySortMode.DateDesc -> list.sortedByDescending { musicDateSortKey(it.date) }
    MusicLibrarySortMode.DateAsc -> list.sortedBy { musicDateSortKey(it.date) }
    MusicLibrarySortMode.TitleAsc ->
        list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() })
    MusicLibrarySortMode.TitleDesc ->
        list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title.orEmpty() }).asReversed()
}

/**
 * 宫格列数按屏宽自适应：以 160dp 目标卡宽 + 12dp 列间距连续计算，
 * 手机(~390dp)=2 列、平板竖屏(~800dp)=4 列、平板横屏(~1280dp)=6 列封顶。
 */
internal fun libraryGridColumns(screenWidthDp: Int): Int =
    (((screenWidthDp + 12) / 172f).toInt()).coerceIn(2, 6)

/** 宫格模式单曲卡片：大封面 + 歌名 + 歌手；多选态勾选框显示在封面中心。 */
@Composable
internal fun LibraryGridCard(
    song: MusicItem,
    isEditMode: Boolean,
    isSelected: Boolean,
    onSelectToggle: () -> Unit,
    onPlay: () -> Unit,
    onLongPress: () -> Unit,
    onTitleClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val localCover = rememberLocalFirstCover(song)
    val coverRequest = remember(localCover) {
        ImageRequest.Builder(context)
            .data(localCover)
            .crossfade(false)
            .size(600)
            .build()
    }
    val interactionSource = remember { MutableInteractionSource() }
    val titleInteraction = remember { MutableInteractionSource() }
    Column(
        // 必须沿用调用方传入的宽度约束，否则卡片会被撑满整行、与行布局的步进错位
        modifier = modifier.fillMaxWidth()
    ) {
        // 按压反馈只落在专辑图上；标题区域不参与按压反馈；卡片本体不带圆角（圆角只属于封面）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Gray.copy(alpha = 0.1f))
                .pressable(interactionSource = interactionSource, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = {
                        if (isEditMode) {
                            onSelectToggle()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else {
                            onPlay()
                        }
                    },
                    onLongClick = {
                        if (isEditMode) {
                            onSelectToggle()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else {
                            onLongPress()
                        }
                    }
                )
        ) {
            AsyncImage(
                model = coverRequest,
                contentDescription = song.title,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop
            )
            if (isEditMode && isSelected) {
                // 选中态：按压感落在整张专辑图上；浅色主题压暗、深色主题提亮
                val baseContainerColor = MiuixTheme.colorScheme.surfaceContainer
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            if (baseContainerColor.luminance() < 0.5f) {
                                Color.White.copy(alpha = 0.10f)
                            } else {
                                Color.Black.copy(alpha = 0.12f)
                            }
                        )
                )
                Box(modifier = Modifier.align(Alignment.Center)) {
                    Checkbox(
                        state = ToggleableState.On,
                        onClick = onSelectToggle,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        // 歌名：点击/长按弹歌曲菜单
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .then(
                    if (!isEditMode) {
                        Modifier
                            .pressable(interactionSource = titleInteraction, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
                            .combinedClickable(
                                interactionSource = titleInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = { onTitleClick() },
                                onLongClick = { onTitleClick() },
                            )
                    } else {
                        Modifier
                    }
                )
        ) {
            Text(
                text = song.title ?: tr("未知标题", ja = "無題", en = "Untitled", hk = "未知標題"),
                color = MiuixTheme.colorScheme.onBackground,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = song.artist ?: tr("未知歌手", ja = "不明なアーティスト", en = "Unknown artist", hk = "未知歌手"),
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * 曲库页顶栏的排序 / 视图模式下拉按钮（miuix 玻璃下拉）。
 *
 * 面板采样的背板默认取 `currentSecondaryPageBackdrop`（MgListPage 发布的页面内容背板，
 * 与下拉所在的根级浮层是兄弟节点，不会自采样）。
 */
@Composable
internal fun LibrarySortButton(
    sortMode: MusicLibrarySortMode,
    onSortModeChange: (MusicLibrarySortMode) -> Unit,
    modifier: Modifier = Modifier,
    viewMode: LibraryViewMode = LibraryViewMode.List,
    onViewModeChange: (LibraryViewMode) -> Unit = {},
    dropdownBackdrop: top.yukonga.miuix.kmp.blur.Backdrop? = null,
    showViewModeSwitch: Boolean = true,
) {
    val pageBackdrop = currentSecondaryPageBackdrop.value
    val effectiveDropdownBackdrop = dropdownBackdrop ?: pageBackdrop
    var showSortMenu by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    // 当前排序的字段（0=添加时间 1=歌曲日期 2=标题）与方向（true=升序）
    val sortField = when (sortMode) {
        MusicLibrarySortMode.AddedTimeDesc, MusicLibrarySortMode.AddedTimeAsc -> 0
        MusicLibrarySortMode.DateDesc, MusicLibrarySortMode.DateAsc -> 1
        MusicLibrarySortMode.TitleAsc, MusicLibrarySortMode.TitleDesc -> 2
    }
    val sortAscending = sortMode == MusicLibrarySortMode.AddedTimeAsc ||
        sortMode == MusicLibrarySortMode.DateAsc ||
        sortMode == MusicLibrarySortMode.TitleAsc
    fun sortModeFor(field: Int, ascending: Boolean): MusicLibrarySortMode = when (field) {
        0 -> if (ascending) MusicLibrarySortMode.AddedTimeAsc else MusicLibrarySortMode.AddedTimeDesc
        1 -> if (ascending) MusicLibrarySortMode.DateAsc else MusicLibrarySortMode.DateDesc
        else -> if (ascending) MusicLibrarySortMode.TitleAsc else MusicLibrarySortMode.TitleDesc
    }

    val sortAnchor = rememberGlassPopupAnchor()
    Box(modifier = modifier) {
        GlassIconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                showSortMenu = !showSortMenu
            },
            modifier = Modifier
                .glassPopupAnchor(
                    anchor = sortAnchor,
                    cornerRadius = glassTopBarButtonCorner,
                    floating = true,
                ),
        ) {
            Icon(
                imageVector = MgaideIcons.Tune,
                contentDescription = tr("排序", ja = "並べ替え", en = "Sort", hk = "排序"),
                modifier = Modifier
                    .size(22.dp)
                    .glassPopupAnchorContent(sortAnchor),
                tint = MiuixTheme.colorScheme.onSurface
            )
        }
        val sortEntries = buildList {
            add(
                DropdownEntry(
                    items = listOf(
                        DropdownItem(
                            text = tr("升序", ja = "昇順", en = "Ascending", hk = "升序"),
                            selected = sortAscending,
                            onClick = { onSortModeChange(sortModeFor(sortField, true)) },
                        ),
                        DropdownItem(
                            text = tr("降序", ja = "降順", en = "Descending", hk = "降序"),
                            selected = !sortAscending,
                            onClick = { onSortModeChange(sortModeFor(sortField, false)) },
                        ),
                    ),
                )
            )
            add(
                DropdownEntry(
                    items = listOf(
                        DropdownItem(
                            text = tr("添加时间", ja = "追加日時", en = "Date added", hk = "加入時間"),
                            selected = sortField == 0,
                            onClick = { onSortModeChange(sortModeFor(0, sortAscending)) },
                        ),
                        DropdownItem(
                            text = tr("歌曲日期", ja = "曲の日付", en = "Song date", hk = "歌曲日期"),
                            selected = sortField == 1,
                            onClick = { onSortModeChange(sortModeFor(1, sortAscending)) },
                        ),
                        DropdownItem(
                            text = tr("标题AZ", ja = "曲名 A→Z", en = "Title A→Z", hk = "標題AZ"),
                            selected = sortField == 2,
                            onClick = { onSortModeChange(sortModeFor(2, sortAscending)) },
                        ),
                    ),
                )
            )
            if (showViewModeSwitch) {
                add(
                    DropdownEntry(
                        items = listOf(
                            DropdownItem(
                                text = tr("列表", ja = "リスト", en = "List", hk = "列表"),
                                selected = viewMode == LibraryViewMode.List,
                                onClick = { onViewModeChange(LibraryViewMode.List) },
                            ),
                            DropdownItem(
                                text = tr("宫格", ja = "グリッド", en = "Grid", hk = "格仔"),
                                selected = viewMode == LibraryViewMode.Grid,
                                onClick = { onViewModeChange(LibraryViewMode.Grid) },
                            ),
                        ),
                    )
                )
            }
        }
        MgGlassTopBarDropdown(
            show = showSortMenu,
            onDismissRequest = { showSortMenu = false },
            anchor = sortAnchor,
            anchorContent = {
                Icon(
                    imageVector = MgaideIcons.Tune,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            },
            entries = sortEntries,
            backdrop = effectiveDropdownBackdrop,
        )
    }
}
