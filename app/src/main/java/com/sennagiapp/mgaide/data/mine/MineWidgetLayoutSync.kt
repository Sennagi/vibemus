package com.sennagiapp.mgaide.data.mine

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 「我的」页小部件布局的**同步投影**（2026-11-13 WebDAV 云同步前置工作）。
 *
 * ## 为什么不再新建一张 Room 表
 *
 * 布局是一份**整体**数据：5 个 tab 各自的实例清单 + 每个 tab 内的摆放顺序，改动粒度是
 * 「整份布局」，没有按行累加/按事件流回放的需求（这一点和听歌记录正相反 —— 那边必须
 * append-only 事件表）。当前本地事实源是两条 SP 记录：`mine_tab_widgets_<tab>`（该 tab 的
 * 实例 id 清单）与 `mine_widget_order:<grid>`（槽位 → 下标），删一个 tab 的 key 就等于删干净，
 * 天然原子、天然可整份覆盖。再落一张 Room 表只会多一套迁移和一份可能与 SP 不一致的副本，
 * 换不来任何好处。
 *
 * 真正缺的是**每条记录的属性**（同步时要知道"这是什么、排第几、谁摆的、什么时候摆的"）
 * 和**一个时间戳**。所以这里补的是：
 * - [MineWidgetLayoutEntry]：`id`（实例 id，重复添加的是 `history#2`）、`baseId`、
 *   `position`（该 tab 内的最终位次）、`origin`（[MineWidgetOrigin]）；
 * - [MineWidgetLayoutDoc]：`version` / `updatedAt` / `deviceId` + 各 tab 的条目。
 *
 * 布局本体仍然写在 SP 里，这份 doc 只在同步时**按需投影出来**、导入时再落回 SP。
 *
 * ## 新手引导 / 使用常识不参与同步
 *
 * 用户口径：这两个「不用被记录」，重装后必须重新出现在 home（`custom` tab）最前面两位；
 * 除非用户自己在「小部件 → 添加」里又拉了一个新手引导，那一份要算用户添加、正常记录。
 *
 * 判定就是「base id 属于 [BuiltinPinnedBaseIds] 且实例 id 里没有 `#` 后缀」——
 * 自动补位的那份是裸 id（`guide` / `quiz`），用户手动加的会拿到 `guide#2` 这样的实例 id。
 * 于是：导出时过滤掉内置条目；导入时内置条目一律按本机当前状态钉在最前面（不会被远端搬走），
 * 用户添加的那份则当作普通用户条目参与合并。重装后的首次插入仍由
 * `MineScreen.migrateCustomMineWidgets` 负责（SP 被清空 → `mine_guide_inserted` 为 false →
 * 引导补到 0 位、常识测试补到 1 位）。
 *
 * ## 接进同步链路的位置
 *
 * 载荷侧是 `MvCloudSyncPullResponse.mineWidgetLayout` /
 * `mineWidgetLayoutUpdatedAt`（可空，旧载荷缺字段不影响）；写入侧由
 * `saveMineTabWidgets` / `saveMineWidgetOrder` 自动打时间戳。
 */
object MineWidgetLayoutSync {

    /** 同步包格式版本；未来改结构时递增，导入方按「大于自己的版本就先不动」处理。 */
    const val VERSION = 1

    /** 参与同步的 tab（顺序即界面顺序）。 */
    val TabKeys = listOf("custom", "audio", "face", "donate", "town")

    /**
     * 内置补位、不参与同步的小部件 base id：新手引导 + 使用常识测试。
     *
     * 注意「使用常识测试」还有另一个身份：它本身是**不可删**的（完成答题后自动爆散消失），
     * 与这里"不记录"的口径并不冲突 —— 它永远由本机状态决定，从不从云端拉回来。
     */
    val BuiltinPinnedBaseIds = setOf("guide", "tab_guide", "quiz")

    /**
     * 布局被同步改写过的次数。
     *
     * 「我的」页把每个 tab 的清单放在 `remember` 里（不在组合期读 SP），同步落库后必须有个
     * 信号让它重读 —— 这个计数器就是那个 key，[applyDoc] 改写成功时 +1。
     */
    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    /** 网格顺序存的 key（与「我的」页传给网格的 persistKey 同一份口径）。 */
    fun orderKey(tab: String): String = "mine_widgets_$tab"

    /** 实例 id → 基础 id（`history#2` → `history`）。 */
    fun baseIdOf(instanceId: String): String = instanceId.substringBefore('#')

    /** 是否「内置补位」的那一份（裸 id 且属于 [BuiltinPinnedBaseIds]）。 */
    fun isBuiltinPinned(instanceId: String): Boolean =
        '#' !in instanceId && baseIdOf(instanceId) in BuiltinPinnedBaseIds

    /** 各 tab 的出厂默认清单（与「我的」页初始值同源）。 */
    fun defaultIds(tab: String): List<String> = when (tab) {
        "custom" -> listOf("history", "favorites", "card_style", "exchange_history", "donate")
        // 2026-12-21 FM 收藏小部件：音频页默认带上；老用户由 [ensureFmFavoritesEntry] 一次性补位
        "audio" -> listOf("history", "favorites", "fm_favorites")
        "face" -> listOf("exchange", "card_style", "exchange_history", "city", "note")
        "donate" -> listOf("donate")
        "town" -> listOf(
            "town_player", "town_coin", "town_home",
            "town_status", "town_transfer",
        )
        else -> emptyList()
    }

    /** FM 收藏小部件的 base id（音频页内置条目，2026-12-21）。 */
    const val FM_FAVORITES_ID = "fm_favorites"

    /** 老用户「已补过 FM 收藏小部件」标记（一次性迁移，补过就不再动）。 */
    private const val KeyFmFavoritesMigrated = "mine_widget_fm_favorites_migrated"

    /**
     * 老用户音频页一次性补上 FM 收藏小部件（2026-12-21）。
     *
     * `loadIds(audio)` 只在 SP 从没写过时才用 [defaultIds]，升级上来的用户已有清单，
     * 新条目不会自己长出来。这里照 [ensurePlaylistEntries] 的「只补缺、不动已有」口径：
     * 清单里没有 `fm_favorites` 就追加到末尾（不打乱用户摆好的顺序），并用独立标记
     * 记住「补过」—— 用户之后手动删掉这张卡，不会再被补回来。
     *
     * 返回是否补了（补了会刷新 [revision] 让页面重读）。
     */
    fun ensureFmFavoritesEntry(context: Context): Boolean {
        val prefs = context.getSharedPreferences(
            com.sennagiapp.mgaide.data.local.PrefsFiles.Settings,
            Context.MODE_PRIVATE,
        )
        if (prefs.getBoolean(KeyFmFavoritesMigrated, false)) return false
        // 读 SP **原始值**而不是 loadIds 的默认兜底：老用户音频页从没增删过小部件时 SP 里根本没这条 key，
        // loadIds 会返回新默认（已含 fm_favorites），看起来"已经有了"就只写迁移标记不落盘 —— 结果
        // 用户第一次增删小部件时才把清单写进去，期间一直靠默认值撑着；若默认值以后再变就会错位。
        val raw = prefs.getString("mine_tab_widgets_audio", null)
        val current = raw?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()
        if (current.any { baseIdOf(it) == FM_FAVORITES_ID }) {
            prefs.edit().putBoolean(KeyFmFavoritesMigrated, true).apply()
            return false
        }
        // SP 从没写过 → 用新默认清单（已含 fm_favorites）；写过但缺这条 → 追加到末尾
        val next = if (raw == null) defaultIds("audio") else current + FM_FAVORITES_ID
        // 内置补位不是用户操作，不打布局时间戳（否则重装/升级后会盖掉云端那份用户摆过的布局）
        saveMineTabWidgets(context, "audio", next, touchLayoutUpdatedAt = false)
        // 用户拖过音频页顺序：旧映射是「槽位 → 旧下标」（长度 N），追加后清单变 N+1，
        // 直接沿用会因长度不符被 loadMineWidgetOrder 判非法回退默认 —— 用户排好的顺序就丢了。
        // 这里把新卡的下标 N 补到末尾槽位，旧顺序原样保留。
        val oldOrder = loadMineWidgetOrder(context, orderKey("audio"), current.size)
        val nextOrder = oldOrder?.plus(current.size) ?: next.indices.toList()
        saveMineWidgetOrder(context, orderKey("audio"), nextOrder, touchLayoutUpdatedAt = false)
        prefs.edit().putBoolean(KeyFmFavoritesMigrated, true).apply()
        _revision.value = _revision.value + 1
        return true
    }

    /**
     * 读取某个 tab 当前的实例清单。
     *
     * `custom` 页要兼容旧版只写在 `mine_custom_widgets` 里的数据，所以默认值走了那条老链路
     * （与「我的」页 `tabWidgetIds` 初始化完全同源，不能在这里另立一套默认）。
     */
    fun loadIds(context: Context, tab: String): List<String> = when (tab) {
        "custom" -> loadMineTabWidgets(
            context,
            tab,
            loadMineCustomWidgets(context).ifEmpty { defaultIds(tab) },
        )
        else -> loadMineTabWidgets(context, tab, defaultIds(tab))
    }

    /**
     * 把本地布局投影成同步文档。
     *
     * 只带用户摆过的条目（内置的引导/常识测试被过滤掉），`position` 取**显示位置**
     * （即槽位序号，已按用户拖出来的顺序算过），这样导入方不需要知道槽位映射就能重排。
     *
     * [updatedAtOverride]：导入落地后本地戳故意不刷新（见 [applyDoc]，防 LWW 反转），
     * 于是本地戳会比刚采纳的远端戳**旧**。此时若因别的字段触发推送，把本地戳写进包里
     * 就等于把云端布局的版本号**降级**，别的设备再也不会认为云端更新过 —— 卡面同步
     * 静默失效。调用方必须把「本轮已知的最新布局戳」传进来顶上去。
     */
    fun buildDoc(
        context: Context,
        updatedAtOverride: Long = 0L,
    ): MineWidgetLayoutDoc {
        val tabs = TabKeys.map { tab ->
            val all = loadIds(context, tab)
            val order = loadMineWidgetOrder(context, orderKey(tab), all.size) ?: all.indices.toList()
            val livePlaylistIds: Set<String> = MinePlaylistStore.load(context).mapTo(HashSet()) { it.id }
            val entries = order.mapIndexedNotNull { slot, cellIndex ->
                val id = all.getOrNull(cellIndex) ?: return@mapIndexedNotNull null
                if (isBuiltinPinned(id)) return@mapIndexedNotNull null
                // 歌单条目跟本体走：本体已删的残留条目不推（否则对端会渲染出找不到内容的空卡）
                val base = baseIdOf(id)
                if (isMinePlaylistId(base) && base !in livePlaylistIds) return@mapIndexedNotNull null
                MineWidgetLayoutEntry(
                    id = id,
                    baseId = baseIdOf(id),
                    position = slot,
                    origin = MineWidgetOrigin.USER,
                )
            }
            MineWidgetTabLayout(key = tab, entries = entries)
        }
        val localUpdatedAt = loadMineWidgetLayoutUpdatedAt(context)
        return MineWidgetLayoutDoc(
            version = VERSION,
            updatedAt = maxOf(localUpdatedAt, updatedAtOverride),
            deviceId = loadMineWidgetLayoutDeviceId(context),
            tabs = tabs,
        )
    }

    /**
     * 把远端文档落地到本地布局并回写 SP。
     *
     * 合并规则（[mergeIds]）：文档里出现的 tab 以远端清单为准（增删排一起生效）→
     * 内置的引导/常识测试钉回最前面；文档里没出现的 tab 保持本机现状。
     * 返回是否真的改写了本地布局（调用方据此决定要不要重读清单）。
     *
     * 整份覆盖语义：调用方必须先用 `updatedAt` 做过 LWW 判定（远端更新才调用）。
     * 本机未上传的改动靠自己的时间戳保护 —— 本地戳更新时调用方推本地、不会走到这里。
     *
     * ## 歌单条目（2026-12-19 修复「一刷新歌单从音频分区消失」）
     *
     * 歌单卡片在网格里是 `playlist_<id>` 实例条目，但歌单**本体**（名称、曲目）由
     * [MinePlaylistStore] 独立同步。两者是两份数据：布局管「摆在哪」，Store 管「是什么」。
     * 远端布局文档里可能带 `playlist_*` 条目（对端摆过的），合并时按**本机 Store 的当前状态**
     * 过滤：本体还在的保留、本体已不在的剔除 —— 本体不在 = 对端删了歌单（墓碑已传播），
     * 条目留着只会渲染出一张找不到内容的空卡。本机刚建、还没推上去的歌单条目也在
     * 本机 Store 里，自然不会被误剔。调用方须保证 **先合并歌单本体、再应用布局**。
     */
    fun applyDoc(context: Context, doc: MineWidgetLayoutDoc): Boolean {
        // 来自更新版本的布局结构：看不懂就不动，免得把用户摆好的位置洗掉
        if (doc.version > VERSION) return false
        val livePlaylistIds: Set<String> = MinePlaylistStore.load(context).mapTo(HashSet()) { it.id }
        var changed = false
        doc.tabs.forEach { tab ->
            if (tab.key !in TabKeys) return@forEach
            val remoteOrder = tab.entries
                .asSequence()
                .filter { it.id.isNotBlank() }
                .filter { entry ->
                    // 歌单条目跟本体走：本体不在本机 Store 里的条目不落地（见函数注释）
                    val base = baseIdOf(entry.id)
                    !isMinePlaylistId(base) || base in livePlaylistIds
                }
                .sortedBy { it.position }
                .map { it.id }
                .toList()
            val local = loadIds(context, tab.key)
            val merged = mergeIds(local, remoteOrder)
            if (merged == local) return@forEach
            // 同步导入不是「本机用户改过布局」：两次回写都不能打本地时间戳。否则本机戳会被
            // 刷成 now，比刚拉下来的远端布局还新，下一次同步就把导入结果当成本机最新改动推上去
            // （LWW 反转），别的设备之后再也盖不过来。
            saveMineTabWidgets(context, tab.key, merged, touchLayoutUpdatedAt = false)
            // 清单按合并后的顺序写好后，槽位顺序就是恒等映射（省得再维护一份会漂移的旧顺序）
            saveMineWidgetOrder(
                context,
                orderKey(tab.key),
                merged.indices.toList(),
                touchLayoutUpdatedAt = false,
            )
            changed = true
        }
        if (changed) _revision.value = _revision.value + 1
        return changed
    }

    /**
     * 确保 [playlistIds] 里每个歌单在音频分区网格里都有一张卡（2026-12-19）。
     *
     * 已有条目的位置 / 顺序 / 实例后缀一概不动，只把**缺的**按传入顺序追加到 `audio` tab 末尾。
     * 返回是否补了（补了会刷新布局时间戳，让这次补齐作为本机改动推到对端）。
     *
     * 与 [applyDoc] 的分工：[applyDoc] 管「远端布局里有的歌单条目要不要落地」，
     * 这里管「本体在、布局里却没有条目」的补齐 —— 两者合起来才是完整链路。
     * 不在 [playlistIds] 里的条目（本体已删的残留）也顺带清掉。
     */
    fun ensurePlaylistEntries(context: Context, playlistIds: List<String>): Boolean {
        val live = playlistIds.toSet()
        val current = loadIds(context, "audio")
        // 先剔残留（本体不在的），再按顺序补缺的
        val kept = current.filterNot { id ->
            val base = baseIdOf(id)
            isMinePlaylistId(base) && base !in live
        }
        val present = kept.filter { isMinePlaylistId(baseIdOf(it)) }.mapTo(HashSet()) { baseIdOf(it) }
        val missing = playlistIds.filter { it !in present }
        val next = kept + missing
        if (next == current) return false
        saveMineTabWidgets(context, "audio", next, touchLayoutUpdatedAt = true)
        saveMineWidgetOrder(context, orderKey("audio"), next.indices.toList(), touchLayoutUpdatedAt = false)
        _revision.value = _revision.value + 1
        return true
    }

    /**
     * 见 [applyDoc]：远端清单就是合并后的清单，只把内置条目钉在最前。
     *
     * 曾经这里会把「本地有、远端没有」的实例追加在末尾，想把本机刚加的东西兜住；
     * 但这份兜底把**删除**也一起挡住了：A 删掉小部件推上去，B 导入时又把被删的补回末尾，
     * B 再一推删除就被顶回去，两端永远删不掉同一份。本机新加的实例有自己的布局时间戳
     * （`saveMineTabWidgets` 会刷新），LWW 在调用方就能保护它，不需要在合并层兜底。
     */
    fun mergeIds(local: List<String>, remoteOrder: List<String>): List<String> {
        // 内置条目（引导/常识）保持本机现状与相对顺序，永远在最前，且不参与远端的排序
        val builtin = local.filter { isBuiltinPinned(it) }
        val merged = ArrayList<String>(builtin.size + remoteOrder.size)
        remoteOrder.forEach { id ->
            if (isBuiltinPinned(id)) return@forEach
            if (id.isNotBlank() && id !in merged) merged.add(id)
        }
        return builtin + merged
    }
}

/** 小部件实例的来源：内置补位的不进同步记录（重装/换机会重新长在前两位）。 */
object MineWidgetOrigin {
    const val BUILTIN = "builtin"
    const val USER = "user"
}

/** 同步包里的一条小部件位置记录（字段名即 wire format，改名前先升 [MineWidgetLayoutSync.VERSION]）。 */
data class MineWidgetLayoutEntry(
    val id: String = "",
    val baseId: String = "",
    val position: Int = 0,
    val origin: String = MineWidgetOrigin.USER,
)

/** 某个 tab 的布局：条目按 [MineWidgetLayoutEntry.position] 升序即为显示顺序。 */
data class MineWidgetTabLayout(
    val key: String = "",
    val entries: List<MineWidgetLayoutEntry> = emptyList(),
)

/** 整份小部件布局的同步文档。 */
data class MineWidgetLayoutDoc(
    val version: Int = MineWidgetLayoutSync.VERSION,
    val updatedAt: Long = 0L,
    val deviceId: String = "",
    val tabs: List<MineWidgetTabLayout> = emptyList(),
)
