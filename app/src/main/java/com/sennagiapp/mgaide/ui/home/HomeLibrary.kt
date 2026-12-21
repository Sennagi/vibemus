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
import com.sennagiapp.mgaide.ui.components.LocalSecondaryPageBackdrop
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarDropdown
import com.sennagiapp.mgaide.ui.components.currentRootDialogBackdrop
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
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import com.sennagiapp.mgaide.ui.i18n.tr

/** 曲库视图模式：列表（默认）/ 网格（按封面分组的两列大图） */
enum class LibraryViewMode { List, Grid }

/**
 * 网格列数按屏宽自适应（2026-10-24 用户口径：平板一行多列）：
 * 以 160dp 目标卡宽 + 12dp 列间距连续计算，手机(~390dp)=2 列、
 * 平板竖屏(~800dp)=4 列、平板横屏(~1280dp)=6 列封顶。
 */
internal fun libraryGridColumns(screenWidthDp: Int): Int =
    // 卡宽固定 160dp + 12dp 列间距：n 列需 n*160+(n-1)*12 <= W，即 n=(W+12)/172
    // （2026-11-09 用户口径：开关侧栏卡片不放大缩小，位置滑动补位）
    (((screenWidthDp + 12) / 172f).toInt()).coerceIn(2, 6)

/** 网格模式单曲卡片：大封面 + 歌名 + 歌手；编辑态勾选框显示在封面中心 */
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
        // 必须沿用调用方传入的宽度约束（2026-11-09 修：上一版移除了外层
        // Box(width(160.dp))，但这里仍写死 fillMaxWidth()，卡片被撑满整行；
        // 而行 Layout 仍按 160dp 步进摆放，相邻卡片大面积重叠、只露出左侧一条）
        modifier = modifier.fillMaxWidth()
    ) {
        // 按压反馈只落在专辑图上（2026-10-24 用户口径）：交互手势与 miuix 反馈都在封面 Box，
        // 标题区域不参与按压反馈；卡片本体不再带圆角（圆角只属于封面）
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
                // 选中态（2026-11-05 用户口径「做成被选中的进行整张专辑图按压」）：
                // 按压感落在**整张专辑图**上，铺满整张封面，而不是只在中心留一个标记。
                // 浅色主题压暗、深色主题提亮。2026-12-13 用户「优化网格模式下选中专辑图后的
                // 压暗，加深一些」：浅色主题的压暗由 6% 提到 12%。深色主题那条是「提亮」
                // 而非压暗，不随之改动 —— 否则深色下选中的封面会变得更亮，与诉求相反。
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
                // 勾选框：未选中不画任何占位（原先无论选中与否都在中心画一圈半透明黑底，
                // 用户反馈「没有被选中的项目不要中间显示一个圈」「checkbox 外面多套了一层阴影」，
                // 那层圆形底色已去掉）；选中后勾选框直接压在封面中心。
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
        // 歌名：点击/长按弹歌曲菜单；按压反馈用 miuix 压暗式**圆角矩形**（不用原生 ripple）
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
                text = song.title ?: "Unknown",
                color = MiuixTheme.colorScheme.onBackground,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = song.artist ?: "Unknown",
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}


/**
 * 曲库分类页顶栏的排序和视图模式下拉按钮。
 *
 * 顶栏槽位里 `GlassIconButton` 会经 `LocalGlassTopAppBarContext` 继承顶栏的玻璃材质，
 * 与旁边的搜索/设置按钮天然同一套（与 [MgGlassTopBarAction] 同理）。
 *
 * @param dropdownBackdrop 下拉面板采样的背板。**必须是「面板身后那块画面」且不含面板自身**，
 *   否则就会踩本项目反复出现的那类坑：面板采到「正在录制自己」的那一层 →
 *   libhwui 无限递归 → 点开即闪退。
 *
 *   默认取 `null`（= miuix 兜底：采按钮自己那块背板，天然不含面板，安全）。
 *   ⚠️ 千万别拿根级背板（[currentRootDialogBackdrop]）当顶栏下拉的采样源：
 *   根级背板挂在 NavGraph 那个全屏 Box 上，而根级浮层宿主（下拉就渲染在那儿）本身也在
 *   这个 Box 里 —— 面板一开就采到「自己正在被录制的那一层」，于是「点了就闪退」。
 *   音频页显式传自己的页面背板（挂在内容 Box 上、与顶栏是兄弟，同样不含面板）。
 */
@Composable
internal fun LibrarySortButton(
    sortMode: MusicLibrarySortMode,
    onSortModeChange: (MusicLibrarySortMode) -> Unit,
    modifier: Modifier = Modifier,
    // 视图模式（列表/网格）：菜单最底部的分类，状态由调用方持有并持久化
    viewMode: LibraryViewMode = LibraryViewMode.List,
    onViewModeChange: (LibraryViewMode) -> Unit = {},
    dropdownBackdrop: top.yukonga.miuix.kmp.blur.Backdrop? = null,
    // 2026-11-28 用户口径「语音素材页右上角的下拉菜单里去掉列表网格的切换，这个不需要也不让切」：
    // 素材卡片本身带「下载 + 试听」两枚按钮，是固定形态的单列卡片，网格态没有对应实现，
    // 切过去只会得到一个没有按钮的降级视图。所以这一页直接不给切换项，而不是切了再忽略。
    showViewModeSwitch: Boolean = true,
) {
    // 2026-11-25 用户反馈「我进入常规曲库、线下Live这些的二级页的右上角排序没有玻璃效果，
    // 变成完全透明了」：
    //
    // 面板本身拿不到采样背板 → miuix 的玻璃层没有可采样的画面，只剩边框和投影，
    // 看起来就是「完全透明、菜单项直接叠在封面上」。
    //
    // 根因是作用域：排序按钮挂在 MgListPage 的 `actions`（顶栏），而
    // LocalSecondaryPageBackdrop 是在 MgListPage 的 **content 内部** provide 的，
    // actions 在它外面 → 读到的恒为 null。全项目也没有任何调用点传 dropdownBackdrop。
    //
    // 用 currentSecondaryPageBackdrop（模板在 SideEffect 里写入的全局可读引用，
    // 专为「跨作用域拿同一块背板」而设，与 HomeScreen 的 homeScreenBlurBackdrop 同一套做法）。
    // 显式传入的 dropdownBackdrop 优先，保持向后兼容。
    //
    // 安全性：背板挂在模板的内容 Box 上，下拉经根级浮层渲染，两者是兄弟 —— 不会自采样。
    val pageBackdrop = currentSecondaryPageBackdrop.value
    val effectiveDropdownBackdrop =
        dropdownBackdrop ?: LocalSecondaryPageBackdrop.current ?: pageBackdrop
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

    // 2026-11-23 用户要求「一些顶栏点击会有排序下拉弹窗，那个请更新成miuix新样式」：
    // 触发钮从 Surface + 实色圆底换成 miuix 玻璃胶囊（GlassIconButton），
    // 并用 glassPopupAnchor 把自身矩形报给下拉 —— 点开时按钮会**形变**成面板，
    // 这是 miuix 玻璃下拉的标志性动画，普通 ListPopup 没有。
    val sortAnchor = rememberGlassPopupAnchor()
    Box(modifier = modifier) {
        // ⚠️ 锚点必须挂在 GlassIconButton **身上**（2026-11-25 修回）。
        //
        // 8.6.397 一度把它挪到外面一层普通 Box 上（想让 anchor.surface 保持 null、
        // 不把顶栏材质交给面板），结果出了个手感问题：面板不再继承按钮的
        // surfaceFloating / surfaceVisibility，一打开就在锚点位置画出一块
        // **不透明的玻璃胶囊 + 投影**，而且收起时要等动画播完才消失 ——
        // 用户口径「那层圆圈背景和阴影是用户上滑之后才会有的，但是你这个点击展开再收回
        // 的时候不管有没有都会出现那个背景，动画结束才消失」。
        //
        // 正确做法：锚点留在按钮上，让面板和按钮是同一套材质、同一个浮起状态；
        // 闪退的根因不在这里，而在背板（见 dropdownBackdrop 参数说明）。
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
        // ⚠️ 这里的**分组数**受 miuix 内部硬上限约束，不能随手加。
        //
        // miuix-glass 的 GlassPopupColumn 里有个 `POPUP_PROBE_COUNT = 8`：
        // 面板高度 = min(内容 minIntrinsicHeight, sizing.maxHeight)，
        // 而那个 minIntrinsicHeight **只累加前 8 个子项**（行与分隔线一起计数），
        // 超出的直接丢弃 → 面板矮一截、最后几项被压进滚动区。
        // 本菜单 3 组 = 7 行 + 2 条分隔线 = **9 个子项**，第 9 项「宫格」落选，
        // 实测面板正好 312dp（6 行 264 + 2 分隔线 32 + 竖向内边距 16），少一行。
        //
        // 抬 sizing.maxHeight 无效 —— viewport 先被截断的 intrinsic 高度卡住。
        // 也不用「并组到 8 个子项」绕：那会改掉小米原生的三段式分组观感。
        // 真要在保持三组的前提下全展开，只能绕开这个库组件（见 02-优化目标.md 待办 L1-7）。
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
            // 视图分类（2026-10-24 用户口径）：列表 / 网格
            // 2026-11-28：素材页传 showViewModeSwitch = false 时整组不出现（见参数说明）。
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
                                // 2026-11-29 用户口径「网格改名为宫格」
                                text = tr("宫格", ja = "グリッド", en = "Grid", hk = "格仔"),
                                selected = viewMode == LibraryViewMode.Grid,
                                onClick = { onViewModeChange(LibraryViewMode.Grid) },
                            ),
                        ),
                    )
                )
            }
        }
        // 2026-11-23：换成 miuix 玻璃下拉。
        //
        // 旧实现是独立窗口的 BackDismissCascadingListPopup —— 选它是因为
        // OverlayCascadingListPopup 内联绘制会被底栏盖住。但独立窗口没有玻璃材质、
        // 没有锚点形变动画，与 miuix 新样式差距很大。
        //
        // MgGlassTopBarDropdown 把**渲染**上浮到 NavGraph 的根级浮层
        //（RootOverlayHost，排在所有 zIndex 浮层之后），既拿到 miuix 的玻璃与动画，
        // 又不会被底栏 / mini 播放器压住。状态仍留在本页。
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
            // 采样「面板身后那块画面」，且不含面板自身（见参数说明）。
            backdrop = effectiveDropdownBackdrop,
        )
    }
}
