package com.sennagiapp.mgaide.ui.home

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.mine.loadMineTabWidgets
import com.sennagiapp.mgaide.data.mine.saveMineTabWidgets
import com.sennagiapp.mgaide.data.mine.isMinePlaylistId
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable

// ── 小部件口径（与 MGAide MineScreen / MineWidgetGrid 逐值一致） ───────────────


/**
 * 卡片窗口矩形的**延迟求值**句柄（MGAide `MineWidgetBoundsTracker` 同实现）。
 *
 * ⚠ 不要在 `onGloballyPositioned` 里就把结果算成 [Rect] 存下来：按下时格子被 `widgetPressSink`
 * 缩放，`positionInWindow()` 含祖先变换、`coordinates.size` 不含 —— 存下来的矩形会偏。
 * 这里只留引用，等真正要用的那一刻现算：宿主会等按压回弹播完才开形变，那时缩放已是 1f。
 */
private class MineWidgetBoundsTracker {
    private var coordinates: LayoutCoordinates? = null

    fun update(c: LayoutCoordinates) {
        coordinates = c
    }

    /** 当前窗口矩形（未缩放口径）；还没量到或已脱离组合时返回 [Rect.Zero]。 */
    fun current(): Rect {
        val c = coordinates ?: return Rect.Zero
        if (!c.isAttached) return Rect.Zero
        val pos = c.positionInWindow()
        return Rect(pos.x, pos.y, pos.x + c.size.width, pos.y + c.size.height)
    }
}

/** 「我的」页分区 key（与 MGAide 一致：首页 / 音频 / 面基）。 */
internal object MineTab {
    const val Home = "custom"
    const val Audio = "audio"
    const val Meet = "meet"
    val order = listOf(Home, Audio, Meet)
}


// ── 页面内容 ─────────────────────────────────────────────────────────────────

/**
 * 「我的」页内容（MGAide 风格）：头像区 + 分类胶囊 + 小部件网格。
 *
 * 编辑态（长按进入）与添加弹窗状态由 [HomeScreen] 持有，切底栏 tab 不丢失。
 */
internal fun LazyListScope.mineContent(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    onCreatePlaylistClick: () -> Unit,
    library: List<MusicItem>,
    favorites: List<MusicItem>,
    history: List<com.sennagiapp.mgaide.data.model.PlaybackRecord>,
    playlists: List<com.sennagiapp.mgaide.data.mine.MinePlaylist>,
    widgetEditing: Boolean,
    onWidgetEditingChange: (Boolean) -> Unit,
    widgetAddSheetShowing: Boolean,
    onWidgetAddSheetChange: (Boolean) -> Unit,
    widgetLayoutRevision: Int,
    onWidgetIdsChanged: () -> Unit,
    /** 网格上报「可视区最左上可用槽位」（插入下标 to 落点矩形），给添加弹窗的飞行终点用。 */
    onInsertSlotInfo: (Pair<Int, Rect>?) -> Unit = {},
    /** 网格上报「加号格 / 末尾下一格」的落点矩形（空表时弹窗的飞行终点）。 */
    onAddSlotBounds: (Rect?) -> Unit = {},
    /** 正在等飞行卡落地的新卡 id：落地那一帧才显形。 */
    pendingRevealId: String? = null,
    /** 打开歌单详情；[bounds] 取卡片窗口矩形（一镜到底起点），返回 Rect.Zero 时走普通推入。 */
    onOpenPlaylist: (playlist: com.sennagiapp.mgaide.data.mine.MinePlaylist, bounds: () -> Rect) -> Unit = { _, _ -> },
    /** 打开听歌记录页；[bounds] 取卡片窗口矩形（一镜到底起点），返回 Rect.Zero 时走普通推入。 */
    onOpenHistory: (bounds: () -> Rect) -> Unit,
    /** 打开我的收藏页；[bounds] 同上。 */
    onOpenFavorites: (bounds: () -> Rect) -> Unit,
    onOpenLibrary: () -> Unit,
    /** 拖动光晕状态：由页面层持有，网格只写光心 / 半径 / 卡矩形，绘制在页面层（MGAide 同款）。 */
    dragGlow: MineDragGlowState? = null,
    /**
     * 正在 morph 的源卡 id：那张卡原位 alpha 0 占位（MGAide mineMorphWidget 同口径）。
     * 必须在**冻结整页快照之前**生效，快照里才不留原位卡片 —— 预测性返回时看到的
     * 背景就是这张快照，有残影就会露出原卡（2026-11-28 用户反馈）。
     */
    mineMorphWidgetId: String? = null,
) {
    // ── 头部：头像 / 昵称（MGAide MineScreen 头像区同款） ──
    item(key = "mine_header") {
        MineHeader()
    }

    // ── 横向滚动胶囊 ──
    item(key = "mine_pills") {
        Spacer(Modifier.height(40.dp))
        MinePills(selectedTab = selectedTab, onTabSelected = onTabSelected)
        Spacer(Modifier.height(16.dp))
    }

    // 今日逐小时收听（分钟）：听歌记录卡的 24 根小时柱数据源
    val todayHourMinutes = computeTodayHourMinutes(history)
    val todayListenHours = todayHourMinutes.sum() / 60

    item(key = "mine_widgets") {
        val context = LocalContext.current
        // 每个 tab 一份清单（与 MGAide `tabWidgetIds` 同口径）；布局被外部改写时按 revision 重读
        var widgetIds by remember(selectedTab, widgetLayoutRevision) {
            mutableStateOf(loadMineTabWidgets(context, selectedTab, defaultMineTabWidgets(selectedTab)))
        }
        /**
         * 按基础 id 找卡片；歌单 id（playlist_N）按名字走收藏卡。
         * 点击走 [open]（由网格传入按压门控版本：等回弹播完再真正打开）。
         */
        fun cardFor(id: String, open: (bounds: () -> Rect) -> Unit): (@Composable () -> Unit)? {
            val base = mineWidgetBaseId(id)
            // 正在 morph 的源卡原位 alpha 0 占位（三张可进入的卡 + 歌单卡都按 id 匹配）
            val isMorphSource = mineMorphWidgetId != null && (mineMorphWidgetId == base || mineMorphWidgetId == id)
            fun hide(c: @Composable () -> Unit): @Composable () -> Unit = { MineHiddenWhileMorphing(hidden = isMorphSource) { c() } }
            return when {
                base == "history" -> {
                    hide { MineHistoryWidgetCard(todayListenHours = todayListenHours, todayHourMinutes = todayHourMinutes, onOpen = open) }
                }
                base == "favorites" -> {
                    hide {
                        MineFavoritesWidgetCard(
                            favoritesList = favorites,
                            fallbackCovers = library.mapNotNull { it.cover?.takeIf { c -> c.isNotBlank() } },
                            onOpen = open,
                        )
                    }
                }
                base == "library" -> {
                    {
                        MineSimpleWidgetCard(
                            title = tr("本地音乐", ja = "ローカルミュージック", en = "Local music", hk = "本地音樂"),
                            summary = tr("%d 首", ja = "%d 曲", en = "%d songs", hk = "%d 首").format(library.size),
                            icon = MgaideIcons.Music,
                            onOpen = open,
                        )
                    }
                }
                base == "playlists" -> {
                    {
                        MineSimpleWidgetCard(
                            title = tr("歌单", ja = "プレイリスト", en = "Playlists", hk = "歌單"),
                            summary = tr("%d 个", ja = "%d 個", en = "%d", hk = "%d 個").format(playlists.size),
                            icon = MgaideIcons.NotesFill,
                            onOpen = open,
                        )
                    }
                }
                base == "exchange" -> { { MineExchangeActionWidgetCard(onOpen = open) } }
                isMinePlaylistId(base) -> {
                    val pl = playlists.firstOrNull { it.id == base } ?: return null
                    hide {
                        MineFavoritesWidgetCard(favoritesList = pl.songs, fallbackCovers = emptyList(), title = pl.name, onOpen = open)
                    }
                }
                else -> null
            }
        }
        fun writeIds(ids: List<String>) {
            widgetIds = ids
            saveMineTabWidgets(context, selectedTab, ids)
            onWidgetIdsChanged()
        }
        MineTabWidgets(
            widgetIds = widgetIds,
            cardFor = ::cardFor,
            editing = widgetEditing,
            onWidgetEditingChange = onWidgetEditingChange,
            onWidgetAddSheetChange = onWidgetAddSheetChange,
            persistKey = "mine_widgets_" + selectedTab,
            onWriteIds = ::writeIds,
            onDeletePlaylist = { id -> com.sennagiapp.mgaide.data.mine.MinePlaylistStore.delete(context, id) },
            onInsertSlotInfo = onInsertSlotInfo,
            onAddSlotBounds = onAddSlotBounds,
            pendingRevealId = pendingRevealId,
            dragGlow = dragGlow,
            mineMorphWidgetId = mineMorphWidgetId,
            tabKey = selectedTab,
            onOpenCard = { id, bounds ->
                val base = mineWidgetBaseId(id)
                when {
                    base == "history" -> onOpenHistory(bounds)
                    base == "favorites" -> onOpenFavorites(bounds)
                    base == "library" -> onOpenLibrary()
                    base == "playlists" -> onCreatePlaylistClick()
                    isMinePlaylistId(base) -> playlists.firstOrNull { it.id == base }?.let { onOpenPlaylist(it, bounds) }
                }
            },
        )
    }
}

/** 各 tab 出厂默认清单（与 MGAide `defaultIds` 同口径，VibeMus 只放已实装的小部件）。 */
internal fun defaultMineTabWidgets(tab: String): List<String> = when (tab) {
    MineTab.Audio -> listOf("favorites", "history")
    MineTab.Meet -> listOf("exchange", "playlists")
    else -> listOf("history", "favorites", "library", "playlists")
}

/**
 * 「我的」页某一 tab 的小部件网格（MGAide `MineTabGrid` 同口径）：
 * 空表 → 虚线加号卡；非空 → [MineAdaptiveWidgetGrid]（长按拖动排序 / 编辑态红点删除）。
 */
@Composable
private fun MineTabWidgets(
    widgetIds: List<String>,
    cardFor: (id: String, open: (bounds: () -> Rect) -> Unit) -> (@Composable () -> Unit)?,
    editing: Boolean,
    onWidgetEditingChange: (Boolean) -> Unit,
    onWidgetAddSheetChange: (Boolean) -> Unit,
    persistKey: String,
    onWriteIds: (List<String>) -> Unit,
    onDeletePlaylist: (String) -> Unit,
    onInsertSlotInfo: (Pair<Int, Rect>?) -> Unit,
    onAddSlotBounds: (Rect?) -> Unit,
    pendingRevealId: String?,
    onOpenCard: (id: String, bounds: () -> Rect) -> Unit,
    dragGlow: MineDragGlowState? = null,
    /** 当前分区 key（"custom" 主页 / "audio" 音频 …），决定删除规则（MGAide 2026-12-15 口径）。 */
    tabKey: String = "",
    /** 正在 morph 的源卡 id：那张卡原位 alpha 0 占位（在冻结快照前生效）。 */
    mineMorphWidgetId: String? = null,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val pressGate = remember { MineWidgetPressGate() }
    // 复位刻度：点击卡片那一刻递增，让 widgetPressSink 立刻 snapTo(1f)（不等回弹的兜底复位，
    // 浮层盖住后 Release 可能送不到，缩放会停在 0.94）
    var widgetTapTick by remember { mutableIntStateOf(0) }
    val editingNow by rememberUpdatedState(editing)
    // 点击门控（2026-12-22 用户口径「展开动画不要等按压结束才进行，要直接进行」）：
    // 不再像 MGAide 那样 awaitPressSettled 等回弹播完 —— 点击当场就打开形变。
    // 但 bounds 不能直接用：按下时格子被 widgetPressSink 缩放，positionInWindow() 含祖先变换，
    // 量到的矩形带下沉量（MGAide 注释：形变按它落地就是左/上缺一条）。这里用 gate 回写的
    // 当前缩放做逆变换，还原成未缩放口径的窗口矩形 —— 缩放绕中心，所以中心不动、边长 ÷ s。
    // 返回对接：源卡在回弹中途就被抽走，缩放可能停在 0.94~1 之间；落地时 syncMorphTarget 的
    // 抑制窗口会让 graphicsLayer 按 1f 画（见 widgetPressSink），落地那一帧不会露下沉比例。
    val gatedOpen: (String) -> (bounds: () -> Rect) -> Unit = { id ->
        { bounds ->
            if (!editingNow) {
                val b = bounds()
                if (b != Rect.Zero) {
                    val s = pressGate.sinkScale
                    val fixed = if (s > 0.01f && s != 1f) {
                        // 量到的 b 是缩放后的视觉矩形（左上角 + 未缩放 size）：
                        // positionInWindow 给的是缩放后左上角，size 是未缩放值。
                        // 视觉边长 = size × s；中心 = 左上 + 视觉边长/2；还原 = 中心 ± size/2。
                        val visW = b.width * s
                        val visH = b.height * s
                        val cx = b.left + visW / 2f
                        val cy = b.top + visH / 2f
                        Rect(cx - b.width / 2f, cy - b.height / 2f, cx + b.width / 2f, cy + b.height / 2f)
                    } else {
                        b
                    }
                    // 立刻复位刻度：浮层盖上来后 pressable 的 Release 可能送不到（MGAide 注释里的
                    // 「Release 丢了」场景），缩放会停在 0.94。不等回弹就要在这里兜底 ——
                    // resetKey 一变 widgetPressSink 就 snapTo(1f)，返回落地时卡片一定是正常比例。
                    widgetTapTick++
                    onOpenCard(id) { fixed }
                }
            }
        }
    }
    // cells 与 cellIds 必须严格一一对应：卡片资源缺失的 id 要同时从两边剔掉
    val ids = widgetIds.filter { cardFor(it, gatedOpen(it)) != null }
    val cells = ids.map { cardFor(it, gatedOpen(it))!! }
    var tabWasEmpty by remember { mutableStateOf(cells.isEmpty()) }
    val firstFromEmpty = tabWasEmpty && cells.isNotEmpty()
    SideEffect { if (tabWasEmpty != cells.isEmpty()) tabWasEmpty = cells.isEmpty() }

    var pendingRemoveId by remember { mutableStateOf<String?>(null) }
    // 这次删除是否为「彻底删除歌单」（音频分区歌单规则）——决定弹窗文案与炸完后是否删歌单本体
    var pendingRemoveIsPlaylistDelete by remember { mutableStateOf(false) }
    var burstRemoveId by remember { mutableStateOf<String?>(null) }
    // 炸完后要彻底删除的歌单基础 id（非歌单移除时为 null）
    var burstDeletesPlaylistId by remember { mutableStateOf<String?>(null) }
    // 「添加到组件」落点：空表时报加号格；非空时按首格 + 网格规格推「可视区最左上整行行首」
    var addSlotBounds by remember { mutableStateOf<Rect?>(null) }
    var firstCellBounds by remember { mutableStateOf<Rect?>(null) }
    var insertSlotInfo by remember { mutableStateOf<Pair<Int, Rect>?>(null) }
    var gridSpec by remember { mutableStateOf<MineWidgetGridSpec?>(null) }
    // 落点 / 插入下标在 LazyColumn 的 item 里算，弹窗拿不到，上抛给页面级状态（MGAide 同口径）
    LaunchedEffect(addSlotBounds, insertSlotInfo) {
        onAddSlotBounds(addSlotBounds)
        onInsertSlotInfo(insertSlotInfo)
    }

    val pendingEntry = pendingRemoveId?.let { id -> mineWidgetEntryOf(id) }
    MineWidgetRemoveDialog(
        show = pendingRemoveId != null && pendingEntry != null,
        widgetTitle = pendingEntry?.displayTitle.orEmpty(),
        // 歌单规则下的删除 → 「删除歌单」文案（不可恢复）；
        // 主页对歌单的移除仍是「移除小部件」（MGAide 2026-12-15 口径）
        deletePlaylist = pendingRemoveIsPlaylistDelete,
        onDismissRequest = {
            pendingRemoveId = null
            pendingRemoveIsPlaylistDelete = false
        },
        onConfirm = {
            val id = pendingRemoveId ?: return@MineWidgetRemoveDialog
            val isPlaylistDelete = pendingRemoveIsPlaylistDelete
            pendingRemoveId = null
            pendingRemoveIsPlaylistDelete = false
            WidgetRemoveSound.play(context)
            burstDeletesPlaylistId = if (isPlaylistDelete) mineWidgetBaseId(id) else null
            burstRemoveId = id
        },
    )

    if (cells.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = MineWidgetSidePadding)) {
            Box(
                modifier = Modifier
                    .size(MineWidgetCell)
                    .onGloballyPositioned { c ->
                        val pos = c.positionInWindow()
                        addSlotBounds = Rect(pos.x, pos.y, pos.x + c.size.width, pos.y + c.size.height)
                        insertSlotInfo = null
                    },
            ) {
                MineWidgetAddCell(onClick = { onWidgetAddSheetChange(true) })
            }
        }
    } else {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val spec = remember(maxWidth, density) { mineWidgetGridSpec(maxWidth - MineWidgetSidePadding * 2, density) }
            // 「添加到可视区最左上」（MGAide 2026-12-05 口径）：落点 = 可视区里最靠上的整行行首，
            // 插入时该行及以下组件整体后移一行，新卡片正好出现在眼前。顶部让出 120dp、底部让出 96dp。
            val screenH = with(density) { androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp.toPx() }
            LaunchedEffect(firstCellBounds, spec, ids.size, screenH) {
                val first = firstCellBounds
                insertSlotInfo = if (first == null || screenH <= 0f) {
                    null
                } else {
                    val cellPx = with(density) { spec.cell.toPx() }
                    val stepPx = cellPx + spec.gapPx
                    val columns = spec.columns.coerceAtLeast(1)
                    val safeTop = with(density) { 120.dp.toPx() }
                    val safeBottom = screenH - with(density) { 96.dp.toPx() }
                    if (safeBottom > safeTop) {
                        var found: Pair<Int, Rect>? = null
                        for (r in 0..(ids.size / columns)) {
                            val top = first.top + r * stepPx
                            val bottom = top + cellPx
                            if (top >= safeTop && bottom <= safeBottom) {
                                found = (r * columns) to Rect(first.left, top, first.left + cellPx, bottom)
                                break
                            }
                        }
                        found
                    } else {
                        null
                    }
                }
                addSlotBounds = insertSlotInfo?.second ?: first
            }
            // 删除规则（MGAide MineScreen 4515-4582 同口径，2026-12-15）：
            // · 主页（custom）：除不可删项外全部可「移除小部件」，歌单也只移除、不删歌单本体；
            // · 音频分区（audio）：**只有歌单能删**，且是「彻底删除歌单」（从本地库删掉），
            //   听歌记录 / 我的收藏等非歌单条目不给红点、也不接删除回调；
            // · 其它分区：编辑态只用来拖动排序，不可删。
            // VibeMus 没有 mineTabBarHidden（tab 栏常显），歌单规则 = 当前在音频分区。
            val playlistRuleActive = tabKey == "audio"
            val customRemoveActive = tabKey == "custom"
            val removeAllowedHere = playlistRuleActive || customRemoveActive
            MineAdaptiveWidgetGrid(
                // ⚠️ 口径与 MGAide 一致：传**不含**左右边距的可用宽（网格内部自己 padding 20dp，
                // 再把边距加回去算列数）。之前误传整行宽 maxWidth，列宽/间距/inset 全按多 40dp 算，
                // 整个网格向右偏移，右列卡片被裁出屏幕。
                availableWidth = maxWidth - MineWidgetSidePadding * 2,
                cells = cells,
                persistKey = persistKey,
                readOrder = { count -> com.sennagiapp.mgaide.data.mine.loadMineWidgetOrder(context, persistKey, count) },
                writeOrder = { order -> com.sennagiapp.mgaide.data.mine.saveMineWidgetOrder(context, persistKey, order) },
                layoutRevision = 0,
                cellIds = ids,
                editing = editing,
                allowRemove = removeAllowedHere,
                onRemoveCell = { id ->
                    // 双保险：红点按 canRemoveCell 隐了，这里再拦一次非本分区可删项
                    val base = mineWidgetBaseId(id)
                    val isPlaylist = isMinePlaylistId(base)
                    val playlistDelete = playlistRuleActive && isPlaylist
                    val customRemove = customRemoveActive &&
                        !mineWidgetUndeletableIds.contains(base)
                    if (playlistDelete || customRemove) {
                        pendingRemoveId = id
                        pendingRemoveIsPlaylistDelete = playlistDelete
                    }
                },
                canRemoveCell = { id ->
                    val base = mineWidgetBaseId(id)
                    val isPlaylist = isMinePlaylistId(base)
                    val playlistDelete = playlistRuleActive && isPlaylist
                    val customRemove = customRemoveActive &&
                        !mineWidgetUndeletableIds.contains(base)
                    playlistDelete || customRemove
                },
                pressResetKey = widgetTapTick,
                pressGate = pressGate,
                burstRemoveId = burstRemoveId,
                onBurstFinished = {
                    val id = burstRemoveId ?: return@MineAdaptiveWidgetGrid
                    burstRemoveId = null
                    onWriteIds(ids - id)
                    // 音频分区对歌单的删除是「彻底删除歌单」：除从网格清单去掉，
                    // 还要把歌单本体从本地库删掉（MGAide 2026-12-15）。主页移除不动歌单。
                    val base = burstDeletesPlaylistId
                    burstDeletesPlaylistId = null
                    if (base != null && isMinePlaylistId(base)) onDeletePlaylist(base)
                },
                onFirstCellBounds = { firstCellBounds = it },
                onGridBounds = {},
                onLongDragStart = { if (!editing) onWidgetEditingChange(true) },
                pendingRevealId = pendingRevealId,
                firstCellIsNew = firstFromEmpty,
                // 拖动光晕：状态由页面层持有，网格只驱动 alpha 与光心（MGAide 同款）。
                // 不传时网格内部走 localGlowAlpha，光只亮小部件本身、照不到头像 / 胶囊。
                dragGlow = dragGlow,
            )
        }
    }
}

/** 小部件 id → 目录条目（删除弹窗文案用）。歌单条目的标题就是歌单名。 */
private fun mineWidgetEntryOf(id: String): MineWidgetEntry? {
    val base = mineWidgetBaseId(id)
    return mineWidgetCatalog.firstOrNull { it.id == base }
        ?: if (isMinePlaylistId(base)) {
            MineWidgetEntry(base, base, "", "音乐", MgaideIcons.NotesFill)
        } else {
            null
        }
}

/** 今日逐小时收听分钟数（MGAide MineScreen `todayHourMinutes` 同款算法）。 */
internal fun computeTodayHourMinutes(history: List<com.sennagiapp.mgaide.data.model.PlaybackRecord>): IntArray {
    val today = java.time.LocalDate.now()
    val arr = IntArray(24)
    history.forEach { r ->
        val start = java.time.Instant.ofEpochMilli(r.timestamp)
            .atZone(java.time.ZoneId.systemDefault()).toLocalDateTime()
        if (start.toLocalDate() == today) {
            var remaining = r.msListened.coerceAtLeast(0L)
            var hour = start.hour
            var offsetInHour = (start.minute * 60 + start.second) * 1000L
            var guard = 0
            while (remaining > 0 && hour < 24 && guard < 48) {
                val avail = 3_600_000L - offsetInHour
                val take = minOf(remaining, avail)
                arr[hour] += (take / 60_000L).toInt()
                remaining -= take
                offsetInHour = 0
                hour++
                guard++
            }
        }
    }
    return arr
}

// ── 头像区（MGAide MineScreen 4122-4207 行同款） ─────────────────────────────

/** 头像 100dp + 白色 4dp 描边 + 昵称 24sp Bold + 副标题 14sp 60%。 */
@Composable
private fun MineHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(100.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .border(4.dp, Color.White, CircleShape),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MiuixTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MgaideIcons.Music,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier.size(44.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "VibeMus",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = tr("本地音乐播放器", ja = "ローカル音楽プレーヤー", en = "Local music player", hk = "本地音樂播放器"),
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onBackground.copy(alpha = 0.6f),
        )
    }
}

// ── 分类胶囊（MGAide MineScreen 4240-4330 行同款） ───────────────────────────

/**
 * 横向滚动胶囊：18dp 圆角、选中主色动画、miuix 按压反馈、EFFECT_TICK 震动；
 * 首页为 36dp 正圆图标胶囊、其余为文字胶囊（水平 20dp 内边距）。
 */
@Composable
private fun MinePills(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
) {
    val context = LocalContext.current
    val labels = mapOf(
        MineTab.Home to tr("首页", ja = "ホーム", en = "Home", hk = "首頁"),
        MineTab.Audio to tr("音频", ja = "オーディオ", en = "Audio", hk = "音頻"),
        MineTab.Meet to tr("面基", ja = "オフ会", en = "Meetup", hk = "面基"),
    )
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(
            count = MineTab.order.size,
            key = { MineTab.order[it] },
        ) { index ->
            val tabKey = MineTab.order[index]
            val title = labels[tabKey] ?: tabKey
            val isSelected = tabKey == selectedTab
            val isHomePill = tabKey == MineTab.Home
            val backgroundColor by androidx.compose.animation.animateColorAsState(
                targetValue = if (isSelected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceContainer,
                label = "minePillBg",
            )
            val contentColor by androidx.compose.animation.animateColorAsState(
                targetValue = if (isSelected) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                label = "minePillContent",
            )
            val tabInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .then(if (isHomePill) Modifier.width(36.dp) else Modifier)
                    .clip(if (isHomePill) CircleShape else RoundedCornerShape(18.dp))
                    .background(backgroundColor)
                    .pressable(
                        interactionSource = tabInteraction,
                        indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                    )
                    .combinedClickable(
                        interactionSource = tabInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            @Suppress("DEPRECATION")
                            (context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
                                ?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                            onTabSelected(tabKey)
                        },
                    )
                    .then(if (isHomePill) Modifier else Modifier.padding(horizontal = 20.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (isHomePill) {
                    Icon(
                        imageVector = MgaideIcons.Home,
                        contentDescription = title,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp),
                    )
                } else {
                    Text(
                        text = title,
                        color = contentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                    )
                }
            }
        }
    }
}

// ── 小部件网格（MGAide MineAdaptiveWidgetGrid 的 Layout 口径） ──────────────

// ── 小部件卡片 ───────────────────────────────────────────────────────────────

/**
 * 听歌记录卡（MGAide `MineHistoryWidgetCard` 同款）：20sp 标题 + 10sp「今日 N 小时」+
 * 24 根小时柱（primary，透明度随分钟数 40%→100%）+ 00:00 / 24:00。
 */
@Composable
internal fun MineHistoryWidgetCard(
    todayListenHours: Int,
    todayHourMinutes: IntArray,
    modifier: Modifier = Modifier,
    onOpen: (bounds: () -> Rect) -> Unit = {},
) {
    val bounds = remember { MineWidgetBoundsTracker() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MineWidgetCardShape)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .onGloballyPositioned { bounds.update(it) }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onOpen { bounds.current() } }
            .padding(14.dp)
    ) {
        Text(
            text = tr("听歌记录", ja = "再生履歴", en = "Listening history", hk = "聽歌記錄"),
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = tr("今日 $todayListenHours 小时", ja = "今日 $todayListenHours 時間", en = "$todayListenHours h today", hk = "今日 $todayListenHours 小時"),
            fontSize = 10.sp,
            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.41f),
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            repeat(24) { hour ->
                val listened = todayHourMinutes.getOrNull(hour) ?: 0
                val frac = (listened / 60f).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(100))
                        .background(
                            if (listened > 0) {
                                MiuixTheme.colorScheme.primary.copy(alpha = 0.4f + 0.6f * frac)
                            } else {
                                MiuixTheme.colorScheme.onSurface.copy(alpha = 0.16f)
                            }
                        )
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("00:00", fontSize = 9.sp, color = MiuixTheme.colorScheme.onSurface)
            Text("24:00", fontSize = 9.sp, color = MiuixTheme.colorScheme.onSurface)
        }
    }
}

/**
 * 我的收藏卡（MGAide `MineFavoritesWidgetCard` 同款）：封面铺底 + 45%→100% 黑色渐变 +
 * 底部白字 20sp；无收藏时显示「未收藏」小字，并用曲库封面 2s 轮播兜底。
 */
@Composable
internal fun MineFavoritesWidgetCard(
    favoritesList: List<MusicItem>,
    fallbackCovers: List<String>,
    modifier: Modifier = Modifier,
    title: String? = null,
    onOpen: (bounds: () -> Rect) -> Unit = {},
) {
    val context = LocalContext.current
    val bounds = remember { MineWidgetBoundsTracker() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MineWidgetCardShape)
            .onGloballyPositioned { bounds.update(it) }
            .background(MiuixTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.BottomStart,
    ) {
        val hasFav = favoritesList.isNotEmpty()
        val libCovers = remember(fallbackCovers) { fallbackCovers.distinct() }
        var bottomCover by remember { mutableStateOf<String?>(null) }
        var topCover by remember { mutableStateOf<String?>(null) }
        var topLoaded by remember { mutableStateOf(false) }
        val topAlpha = remember { androidx.compose.animation.core.Animatable(0f) }
        LaunchedEffect(hasFav, libCovers) {
            if (!hasFav && libCovers.size > 1) {
                if (bottomCover == null) bottomCover = libCovers.first()
                var idx = libCovers.indexOf(bottomCover).coerceAtLeast(0)
                while (true) {
                    delay(2000)
                    idx = (idx + 1) % libCovers.size
                    val next = libCovers[idx]
                    topLoaded = false
                    topCover = next
                    topAlpha.snapTo(0f)
                    val ok = kotlinx.coroutines.withTimeoutOrNull(3_000) {
                        while (!topLoaded) delay(32)
                        true
                    } ?: false
                    if (ok) {
                        topAlpha.animateTo(1f, tween(600))
                        bottomCover = next
                    }
                    topCover = null
                }
            }
        }
        if (hasFav) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(favoritesList.lastOrNull()?.cover ?: "")
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        } else if (bottomCover != null) {
            Box(modifier = Modifier.matchParentSize()) {
                AsyncImage(
                    model = bottomCover ?: "",
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                if (topCover != null) {
                    AsyncImage(
                        model = topCover ?: "",
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        onState = { state -> topLoaded = state is coil.compose.AsyncImagePainter.State.Success },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = topAlpha.value },
                    )
                }
            }
        } else {
            Box(modifier = Modifier.matchParentSize())
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.5f),
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp),
        ) {
            if (favoritesList.isEmpty()) {
                Text(
                    text = tr("未收藏", ja = "未登録", en = "Not favorited", hk = "未收藏"),
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            Text(
                text = title ?: tr("我的收藏", ja = "お気に入り", en = "My favorites", hk = "我嘅收藏"),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onOpen { bounds.current() } }
        )
    }
}

/**
 * 面基卡（MGAide `MineExchangeActionWidgetCard` 口径：surfaceContainer 底 + 图标 + 大标题）。
 */
@Composable
internal fun MineExchangeActionWidgetCard(
    modifier: Modifier = Modifier,
    onOpen: (bounds: () -> Rect) -> Unit = {},
) {
    val bounds = remember { MineWidgetBoundsTracker() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MineWidgetCardShape)
            .onGloballyPositioned { bounds.update(it) }
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onOpen { bounds.current() } }
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = MgaideIcons.Contacts,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Column {
            Text(
                text = tr("面基", ja = "オフ会", en = "Meetup", hk = "面基"),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = tr("与附近的朋友交换歌单", ja = "近くの友達とプレイリストを交換", en = "Swap playlists with nearby friends", hk = "與附近的朋友交換歌單"),
                fontSize = 10.sp,
                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.41f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 通用小部件卡：图标 + 大标题 20sp + 小字摘要 10sp。 */
@Composable
internal fun MineSimpleWidgetCard(
    title: String,
    summary: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onOpen: (bounds: () -> Rect) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val bounds = remember { MineWidgetBoundsTracker() }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(MineWidgetCardShape)
            .onGloballyPositioned { bounds.update(it) }
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onOpen { bounds.current() } }
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Column {
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = summary,
                fontSize = 10.sp,
                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.41f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
