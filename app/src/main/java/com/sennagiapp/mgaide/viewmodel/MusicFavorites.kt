package com.sennagiapp.mgaide.viewmodel

import android.app.Application
import android.content.SharedPreferences
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.model.FMData
import com.sennagiapp.mgaide.data.model.MusicItem
import java.io.File
import java.io.FileReader
import java.util.HashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class MusicFavorites(
    private val app: Application,
    private val scope: CoroutineScope,
    private val libraryIndex: MusicLibraryIndex,
    private val cloudPrefs: SharedPreferences,
    private val settingsPrefs: SharedPreferences,
    private val cloudSyncMutex: Mutex,
    private val scheduleCloudSync: () -> Unit,
    private val scheduleLibraryEnrichment: () -> Unit,
) {
    private var favoritesJob: Job? = null
    private var favoritesLoadedOnce = false

    private val _favoritesList = MutableStateFlow<List<MusicItem>>(emptyList())
    private val _favoritesLoaded = MutableStateFlow(false)
    val favoritesLoaded: StateFlow<Boolean> = _favoritesLoaded.asStateFlow()

    private val _fmFavoritesList = MutableStateFlow<List<MusicItem>>(emptyList())

    private val _favoriteKeys = MutableStateFlow<List<String>>(emptyList())
    private val _fmFavoriteIndices = MutableStateFlow<List<Int>>(emptyList())

    /**
     * 收藏时间（key → 首次收藏时刻 ms）。
     *
     * 2026-11-13 用户口径「收藏的歌曲要记录收藏时间，收藏页的『添加时间』排序是收藏的先后顺序，
     * 同步到其它设备要一致」：旧实现只存一个有序 key 数组，顺序随同步包按曲库分组而丢失，
     * 所以各设备看到的先后不一样。这里给每首歌记时间，顺序一律由时间推导，
     * 时间随同步包一起走（见 WebDAV fav 分区 / 云端 DTO 的 favoriteTimes）。
     */
    private val _favoriteTimes = MutableStateFlow<Map<String, Long>>(emptyMap())

    /**
     * 收藏快照（收藏 key → 记录当时的歌名 / 歌手 / 封面）。
     *
     * 2026-11-17 用户口径「本地要记录歌单名、歌手名、专辑图，以用于失效时能够弹窗提示用户该内容失效，
     * 是否移除」：收藏只有 `q:67` 这种 key，条目从云端消失后列表里就只剩「收藏 q:67 / Unknown」，
     * 既认不出是哪首歌，也没法提示用户处理。每次解析成功都记一份，失效时靠它报出内容。
     * 仅本地持久化（与置顶 key 同一口径，不参与云端收藏 payload）。
     */
    private val _favoriteSnapshots = MutableStateFlow<Map<String, FavoriteSnapshot>>(emptyMap())

    /** 上次真正写盘的内容，用来跳过「每次刷新都重写一遍同样的 JSON」。 */
    private var savedFavoriteSnapshots: Map<String, FavoriteSnapshot> = emptyMap()

    /**
     * 收藏墓碑（key → 取消收藏时刻，外加 key → 最后添加时刻）。
     *
     * 没有它时「云端删了」和「云端没见过」在数据上等价，取消收藏永远传不出去
     * （下次同步又被并回来）。规则与存储都归 `data/sync/FavoriteMerge.kt` 与
     * `FavoriteTombstoneStore`，这里只保留一个引用，避免收藏类继续膨胀。
     *
     * ⚠️ 文件名是 **v2** 不是 v1：v1 是 8.6.571 写的，而那一版的生效判据是错的
     * （拿首次收藏时刻当「最后添加」，把「删了又加回来」判成删除仍生效），
     * 留下的墓碑里混着**本来不该删的歌**。那些条目没有 addedAt 可供修正，
     * 留着就会永久删歌。升级时换文件名让 v1 自然作废，代价是丢掉一次真实的删除记录
     * （可接受：用户重新删一次即可），换来的是不会误删收藏。
     */
    internal val tombstones: com.sennagiapp.mgaide.data.sync.FavoriteTombstoneStore by lazy {
        // v1 是错误判据那版留下的脏数据（混着不该删的歌），换名即作废；
        // 顺手把文件删掉，免得以后有人翻出来以为是有效状态。
        runCatching {
            java.io.File(app.filesDir, "favorites_tombstones_v1.json").takeIf { it.isFile }?.delete()
        }
        // ⚠️ 8.6.575 回退：8.6.574 曾在这里「清理无 addedAt 的墓碑」，那是错的。
        // record() 记删除时本来就只写 deleted、不写 added（added 只在 recordAdded
        // 也就是「删了又加回来」时才写），所以「有 deleted 没 added」是**正常删除的常态**。
        // 按它清理等于把所有正常删除全清空，表现为「删掉的歌一直被同步回来」。
        com.sennagiapp.mgaide.data.sync.FavoriteTombstoneStore(
            java.io.File(app.filesDir, "favorites_tombstones_v2.json")
        )
    }

    /** 当前解析不到的收藏条目（曲库 + FM），收藏页与移除路径都按它反查原始 key。 */
    private val _favoriteInvalidEntries = MutableStateFlow<List<InvalidFavorite>>(emptyList())
    val favoriteInvalidEntries: StateFlow<List<InvalidFavorite>> = _favoriteInvalidEntries.asStateFlow()

    /** 待用户答复的失效提醒：同一个 key 只弹一次，选「取消」后不再打扰（收藏页顶部有常驻入口）。 */
    private val _favoriteInvalidPrompt = MutableStateFlow<List<InvalidFavorite>>(emptyList())
    val favoriteInvalidPrompt: StateFlow<List<InvalidFavorite>> = _favoriteInvalidPrompt.asStateFlow()

    /** FM 收藏在快照 / 失效记录里的 key 前缀（曲库用 `q:` `l:` `s:` `m:`，四个 catalog code 都不叫 fm）。 */
    private val fmFavoriteKeyPrefix = "fm:"

    /** 「已经提示过」的失效 key 存这个偏好键（只影响提醒节奏，不进云端）。 */
    private val favoritesInvalidPromptedPrefKey = "favorites_invalid_prompted"

    // Exposed for UI to observe favorite changes and recompose.
    val favoriteKeys: StateFlow<List<String>> = _favoriteKeys.asStateFlow()
    val fmFavoriteIndices: StateFlow<List<Int>> = _fmFavoriteIndices.asStateFlow()
    val favoriteTimes: StateFlow<Map<String, Long>> = _favoriteTimes.asStateFlow()
    var legacyFavoritesPendingResolve: List<MusicItem> = emptyList()
    var legacyFmFavoritesPendingResolve: List<MusicItem> = emptyList()

    fun refreshFavoritesFromCurrentLists() {
        val musicKeyLookup = libraryIndex.buildMusicKeyLookup()
        val fmIndexLookup = libraryIndex.buildFmIndexLookup()

        // 如果音乐查找表为空，说明音乐列表还没加载，不应该覆盖已解析的收藏
        val shouldRefreshMusicFavorites = musicKeyLookup.isNotEmpty()
        val shouldRefreshFmFavorites = fmIndexLookup.isNotEmpty()

        // 先在当前线程（Default/IO）完成所有计算，最后一次性更新 StateFlow，减少主线程重组次数
        var nextFavoriteKeys = _favoriteKeys.value
        var nextLegacyPending = legacyFavoritesPendingResolve
        var nextFmFavoriteIndices = _fmFavoriteIndices.value
        var nextLegacyFmPending = legacyFmFavoritesPendingResolve

        if (nextLegacyPending.isNotEmpty()) {
            val resolved = nextLegacyPending
                .mapNotNull { libraryIndex.resolveFavoriteMusicKeyOrNull(it)?.encode() }
                .distinct()
            if (resolved.isNotEmpty()) {
                nextFavoriteKeys = (nextFavoriteKeys + resolved).distinct()
                nextLegacyPending = nextLegacyPending.filter { libraryIndex.resolveFavoriteMusicKeyOrNull(it) == null }
            }
        }

        if (nextLegacyFmPending.isNotEmpty()) {
            val resolved = nextLegacyFmPending.mapNotNull { resolveFavoriteFmIndexOrNull(it) }.distinct()
            if (resolved.isNotEmpty()) {
                nextFmFavoriteIndices = (nextFmFavoriteIndices + resolved).distinct()
                nextLegacyFmPending = nextLegacyFmPending.filter { resolveFavoriteFmIndexOrNull(it) == null }
            }
        }

        // 只有在查找表有数据时才刷新收藏列表
        //
        // ── 2026-11-17 用户口径「本地要记录歌单名、歌手名、专辑图，失效时弹窗提示是否移除」──
        // 解析交给 FavoriteSnapshotResolver：查到就顺手记一份快照，查不到用快照回填歌名/歌手/封面，
        // 并登记成「已失效」。以前这里有个「保留已有收藏数据」的分支，实际是死代码 —— 它拿
        // 收藏 key（"q:67"）去查按 stableKey 建的表，永远查不到，所以条目一消失就退化成
        // 「收藏 q:67 / Unknown」。快照就是补这个缺口的：它按收藏 key 存，条目没了也还在。
        var nextSnapshots = _favoriteSnapshots.value
        val nextInvalidEntries = ArrayList<InvalidFavorite>()

        // ⚠️ 失效判定按 key 所属目录单独把关：直播/切片/素材是启动后延迟拉取的
        // （fetchAllLists(eagerNonCritical = false) 延后 1.8s），那几张表还没到位时查找表本来就不全，
        // 这时候判失效会把好好活着的收藏误报成失效。以前要求四个目录全部到位，代价是曲库里的
        // 失效条目要等最慢那张表 —— 用户 2026-11-17 反馈「失效过滤似乎没有生效」就是这个：
        // 只看 key 自己的目录有没有加载完即可，`q:67` 只归曲库说了算。
        // 回填显示不受此限制（显示成快照里的歌名总比对用户说「收藏 l:5」有用）。
        val catalogLoaded: (String) -> Boolean = { key ->
            MvFavoriteMusicKey.parseOrNull(key)?.catalog?.let(libraryIndex::hasItems) ?: false
        }

        var nextFavoritesList = _favoritesList.value
        if (shouldRefreshMusicFavorites) {
            val resolved = FavoriteSnapshotResolver.resolve(
                keys = nextFavoriteKeys.distinct(),
                lookup = musicKeyLookup,
                snapshots = nextSnapshots,
                indexFor = { key -> MvFavoriteMusicKey.parseOrNull(key)?.index },
                fallbackItemFor = { key ->
                    val parsed = MvFavoriteMusicKey.parseOrNull(key)
                    val label = parsed?.let { "${it.catalog.code}:${it.index}" } ?: key
                    MusicItem(title = "收藏 $label", index = parsed?.index)
                },
            )
            nextSnapshots = resolved.snapshots
            nextInvalidEntries += resolved.invalid.filter { catalogLoaded(it.key) }
            nextFavoritesList = (resolved.items + nextLegacyPending)
                .distinctBy { it.stableKey() + "#" + (it.index?.toString().orEmpty()) }
        }

        // FM 是随包的静态资源，index 查找表本来就完整，可以直接判失效
        var nextFmFavoritesList = _fmFavoritesList.value
        if (shouldRefreshFmFavorites) {
            val fmLookup = fmIndexLookup.entries.associate { (index, item) -> fmFavoriteKey(index) to item }
            val resolved = FavoriteSnapshotResolver.resolve(
                keys = nextFmFavoriteIndices.map { fmFavoriteKey(it) },
                lookup = fmLookup,
                snapshots = nextSnapshots,
                indexFor = { key -> key.substringAfter(':').toIntOrNull() },
                fallbackItemFor = { key ->
                    MusicItem(title = "FM收藏 #${key.substringAfter(':')}", index = key.substringAfter(':').toIntOrNull())
                },
            )
            nextSnapshots = resolved.snapshots
            nextInvalidEntries += resolved.invalid
            nextFmFavoritesList = (resolved.items + nextLegacyFmPending)
                .distinctBy { it.index ?: it.stableKey() }
        }

        // 一次性提交所有状态变更，避免多次重组
        legacyFavoritesPendingResolve = nextLegacyPending
        legacyFmFavoritesPendingResolve = nextLegacyFmPending
        // 由 legacy 占位解析出来的新 key 补一个「最新」的收藏时间（它们在列表末尾追加），
        // 否则下次加载会被当成老数据排到最前面（2026-11-13 收藏时间）。
        if (nextFavoriteKeys != _favoriteKeys.value) {
            val missing = nextFavoriteKeys.filter { (_favoriteTimes.value[it] ?: 0L) <= 0L }
            if (missing.isNotEmpty()) {
                val times = _favoriteTimes.value.toMutableMap()
                var cursor = System.currentTimeMillis()
                missing.forEach { key ->
                    cursor += 1L
                    times[key] = cursor
                }
                _favoriteTimes.value = times.filterKeys { nextFavoriteKeys.contains(it) }
            }
            _favoriteKeys.value = nextFavoriteKeys
        }
        if (nextFmFavoriteIndices != _fmFavoriteIndices.value) _fmFavoriteIndices.value = nextFmFavoriteIndices
        if (nextFavoritesList != _favoritesList.value) _favoritesList.value = nextFavoritesList
        if (nextFmFavoritesList != _fmFavoritesList.value) _fmFavoritesList.value = nextFmFavoritesList
        if (nextSnapshots != _favoriteSnapshots.value) _favoriteSnapshots.value = nextSnapshots
        if (nextInvalidEntries != _favoriteInvalidEntries.value) _favoriteInvalidEntries.value = nextInvalidEntries
        publishFavoriteInvalidPrompt(nextInvalidEntries)
    }

    /**
     * 失效提醒的记账（2026-11-17 用户口径）：
     *  - 同一个 key 只弹一次，用户选「取消」后不再自动打扰 —— 收藏页顶部那行「发现失效歌曲 N 首」
     *    随时能再打开弹窗，也可以长按进编辑态选中取消收藏；
     *  - 已记过账的 key 会在它恢复有效或被移除后从账上抹掉，所以「重新收藏同一首仍然失效的歌」还会再提醒；
     *  - 弹窗挂着时若有新条目被判失效，不抢现有弹窗，等这一轮答复完再补；
     *  - **没记过快照的老收藏也照样弹**：以前只弹有歌名的，结果功能上线前就已失效的条目
     *    永远不进弹窗（用户 2026-11-17 反馈「失效过滤似乎没有生效」）；报不出歌名至少要说清
     *    这条已经没了、可以移除，否则它就一直挂在收藏页里。
     */
    private fun publishFavoriteInvalidPrompt(entries: List<InvalidFavorite>) {
        val invalidKeys = entries.mapTo(HashSet()) { it.key }
        val prompted = loadFavoritePromptedKeys().filterTo(HashSet()) { invalidKeys.contains(it) }
        val pending = entries.filterNot { prompted.contains(it.key) }
        if (pending.isNotEmpty()) {
            if (_favoriteInvalidPrompt.value.isEmpty()) {
                prompted += pending.map { it.key }
                saveFavoritePromptedKeys(prompted)
                _favoriteInvalidPrompt.value = pending
            }
            return
        }
        // 弹窗还挂着但条目已经不失效了（云端同步把它补回来了 / 在别处被移除）→ 收掉
        val showing = _favoriteInvalidPrompt.value
        if (showing.isNotEmpty()) {
            val stillInvalid = showing.filter { invalidKeys.contains(it.key) }
            if (stillInvalid.size != showing.size) _favoriteInvalidPrompt.value = stillInvalid
        }
    }

    /** 已提示过的失效 key（只影响提醒节奏，本地偏好即可）。 */
    private fun loadFavoritePromptedKeys(): Set<String> {
        val raw = settingsPrefs.getString(favoritesInvalidPromptedPrefKey, "") ?: ""
        if (raw.isBlank()) return emptySet()
        return runCatching {
            AppJson.gson.fromJson(raw, Array<String>::class.java)?.toList().orEmpty().toSet()
        }.getOrElse { emptySet() }
    }

    private fun saveFavoritePromptedKeys(keys: Set<String>) {
        settingsPrefs.edit().putString(favoritesInvalidPromptedPrefKey, AppJson.gson.toJson(keys.toList())).apply()
    }

    private fun fmFavoriteKey(index: Int): String = "$fmFavoriteKeyPrefix$index"

    private fun isFmFavoriteKey(key: String): Boolean = key.startsWith(fmFavoriteKeyPrefix)

    /**
     * 取消收藏。
     *
     * 正常条目走 [toggleFavorite]；**已失效条目**（曲库里查不到、只剩本地快照的那批）解析不出
     * 收藏 key，`toggleFavorite` 会把「取消收藏」当成「新增收藏」，用户点了没反应 —— 这里按
     * 记录下来的原始 key 直接摘掉（2026-11-17 用户口径：当时没移除的要能自己移除）。
     */
    fun unfavorite(item: MusicItem) {
        val stable = item.stableKey()
        val invalid = _favoriteInvalidEntries.value.firstOrNull { it.placeholderKey == stable }
        if (invalid == null) {
            if (isFavorite(item)) toggleFavorite(item)
            return
        }
        removeInvalidFavorites(listOf(invalid))
    }

    /**
     * 批量移除失效收藏：弹窗的「移除」与收藏页编辑态的「取消收藏」共用一条路径。
     * 曲库 key 与 FM index 分开落，各自的持久化与同步标记按原来的口径走。
     *
     * 2026-11-17 用户口径「点了移除之后要立刻进行一次刷新呀，现在用户要退出去再进来才显示移除掉了」：
     * 内存态改动当场就做（先乐观改一次，界面立刻少条目），落盘与云端同步才排队 ——
     * 原先整套变更都在 `awaitFavoritesLoaded()` + `cloudSyncMutex` 后面，曲库延迟拉取或云端同步
     * 正在跑时，点「移除」半天界面无变化，看着就像没生效。
     */
    fun removeInvalidFavorites(entries: List<InvalidFavorite>) {
        if (entries.isEmpty()) return
        val musicKeys = entries.map { it.key }.filterNotTo(HashSet()) { isFmFavoriteKey(it) }
        val fmIndices = entries
            .filter { isFmFavoriteKey(it.key) }
            .mapNotNullTo(HashSet()) { it.key.substringAfter(':').toIntOrNull() }
        // 当场一次：收藏页立刻按新列表重组，不等加载与同步
        applyInvalidFavoriteRemoval(musicKeys, fmIndices)
        _favoriteInvalidPrompt.value = emptyList()
        scope.launch {
            awaitFavoritesLoaded()
            cloudSyncMutex.withLock {
                // 排队期间曲库/收藏可能又落了一次盘，锁内照同一口径再补一次（幂等），再落盘
                applyInvalidFavoriteRemoval(musicKeys, fmIndices)
                saveFavorites(isFM = false)
                if (fmIndices.isNotEmpty()) saveFavorites(isFM = true)
                markFavoritesUpdated(isFM = false)
                if (fmIndices.isNotEmpty()) markFavoritesUpdated(isFM = true)
                scheduleCloudSync()
            }
        }
    }

    /**
     * 失效收藏的移除本体（纯内存、幂等，可重复执行）：key / 时间 / 快照 / FM index 各摘一遍，
     * 并把同一个 key 从老收藏的 pending 里一起摘掉 —— 否则 refresh 会把 pending 里的同一条
     * 回填进收藏列表（`toggleFavorite` 本来就有这一步，失效路径以前漏了）。
     */
    private fun applyInvalidFavoriteRemoval(musicKeys: Set<String>, fmIndices: Set<Int>) {
        if (musicKeys.isNotEmpty()) {
            _favoriteKeys.value = _favoriteKeys.value.filterNot { musicKeys.contains(it) }
            _favoriteTimes.value = _favoriteTimes.value.filterKeys { !musicKeys.contains(it) }
            _favoriteSnapshots.value = _favoriteSnapshots.value.filterKeys { !musicKeys.contains(it) }
            // 失效清理同样是「用户不再要这首」，留墓碑防止别的设备把它并回来
            val removedAt = System.currentTimeMillis()
            musicKeys.forEach { tombstones.record(it, removedAt) }
            legacyFavoritesPendingResolve = legacyFavoritesPendingResolve.filterNot { pending ->
                val encoded = libraryIndex.resolveFavoriteMusicKeyOrNull(pending)?.encode()
                encoded != null && musicKeys.contains(encoded)
            }
        }
        if (fmIndices.isNotEmpty()) {
            _fmFavoriteIndices.value = _fmFavoriteIndices.value.filterNot { fmIndices.contains(it) }
            _favoriteSnapshots.value = _favoriteSnapshots.value.filterKeys { key ->
                !(isFmFavoriteKey(key) && fmIndices.contains(key.substringAfter(':').toIntOrNull()))
            }
            legacyFmFavoritesPendingResolve = legacyFmFavoritesPendingResolve.filterNot { pending ->
                pending.index?.let { fmIndices.contains(it) } == true
            }
        }
        refreshFavoritesFromCurrentLists()
    }

    /** 弹窗「取消」：收起提醒，条目留在收藏页（顶部那行入口仍可再次打开弹窗）。 */
    fun dismissInvalidFavoritesPrompt() {
        _favoriteInvalidPrompt.value = emptyList()
        publishFavoriteInvalidPrompt(_favoriteInvalidEntries.value)
    }

    /** 收藏并集导入，返回新增条数。 */
    fun importFavoritesMerge(items: List<MusicItem>, fm: Boolean): Int {
        if (items.isEmpty()) return 0
        val target = if (fm) _fmFavoritesList else _favoritesList
        val old = target.value
        val oldKeys = old.mapNotNull { it.stableKey().ifBlank { null } }.toHashSet()
        val added = items.filter { it.stableKey().ifBlank { null }?.let { k -> k !in oldKeys } ?: true }
        if (added.isEmpty()) return 0
        target.value = old + added
        // key 表只在主收藏侧维护（FM 侧用的是下标表），两边都补一次不会错
        _favoriteKeys.value = (_favoriteKeys.value + added.map { it.stableKey() })
            .filter { it.isNotBlank() }
            .distinct()
        saveFavorites(isFM = fm)
        refreshFavoritesFromCurrentLists()
        return added.size
    }

    private fun resolveFavoriteFmIndexOrNull(item: MusicItem): Int? {
        val stable = item.stableKey().trim().takeIf { it.isNotBlank() }
        val title = item.title?.trim()?.takeIf { it.isNotEmpty() }
        val artist = item.artist?.trim()?.takeIf { it.isNotEmpty() }

        if (stable != null) {
            for ((_, list) in FMData.allFM) {
                for (candidate in list) {
                    if (candidate.stableKey().trim() == stable) return candidate.index
                }
            }
        }

        if (title != null && artist != null) {
            for ((_, list) in FMData.allFM) {
                for (candidate in list) {
                    if (candidate.title?.trim() == title && candidate.artist?.trim() == artist) return candidate.index
                }
            }
        }

        return null
    }

    private fun legacyFavoriteMatches(a: MusicItem, b: MusicItem): Boolean {
        val aStable = a.stableKey().trim()
        val bStable = b.stableKey().trim()
        if (aStable.isNotBlank() && bStable.isNotBlank()) return aStable == bStable
        return a.title == b.title && a.artist == b.artist
    }

    private fun applyImmediateFavoriteListMutation(item: MusicItem, nowFavorite: Boolean, isFmItem: Boolean) {
        if (isFmItem) {
            val before = _fmFavoritesList.value
            val filtered =
                before.filterNot {
                    legacyFavoriteMatches(it, item) || (it.index != null && item.index != null && it.index == item.index)
                }
            _fmFavoritesList.value =
                if (nowFavorite) {
                    (filtered + libraryIndex.enrichMusicItemFromLibrary(item)).distinctBy { it.index ?: it.stableKey() }
                } else {
                    filtered
                }
            return
        }

        val before = _favoritesList.value
        val filtered =
            before.filterNot {
                legacyFavoriteMatches(it, item) || (it.index != null && item.index != null && it.index == item.index)
            }
        _favoritesList.value =
            if (nowFavorite) {
                (filtered + libraryIndex.enrichMusicItemFromLibrary(item))
                    .distinctBy { it.stableKey() + "#" + (it.index?.toString().orEmpty()) }
            } else {
                filtered
            }
    }

    fun toggleFavorite(item: MusicItem) {
        scope.launch {
            awaitFavoritesLoaded()

            // Prevent an in-flight sync (WebDAV/LAN) from applying remote favorites while we mutate locally.
            cloudSyncMutex.withLock {
                val isFmItem = libraryIndex.isFM(item)
                if (isFmItem) {
                    val index = resolveFavoriteFmIndexOrNull(item)
                    if (index == null) {
                        val before = legacyFmFavoritesPendingResolve
                        val existed = before.any { legacyFavoriteMatches(it, item) }
                        legacyFmFavoritesPendingResolve =
                            if (existed) {
                                before.filterNot { legacyFavoriteMatches(it, item) }
                            } else {
                                (before + item).distinctBy {
                                    it.stableKey().trim().ifBlank { "${it.title.orEmpty().trim()}|${it.artist.orEmpty().trim()}" }
                                }
                            }
                        applyImmediateFavoriteListMutation(item = item, nowFavorite = !existed, isFmItem = true)
                        refreshFavoritesFromCurrentLists()
                        saveFavorites(isFM = true)
                        markFavoritesUpdated(isFM = true)
                        scheduleCloudSync()
                        return@withLock
                    }
                    val current = _fmFavoriteIndices.value.toMutableList()
                    if (current.contains(index)) current.remove(index) else current.add(index)
                    _fmFavoriteIndices.value = current.distinct()
                    // Ensure legacy pending entries won't keep the item "stuck" as favorite in UI.
                    legacyFmFavoritesPendingResolve = legacyFmFavoritesPendingResolve.filterNot { legacyFavoriteMatches(it, item) }
                    val nowFavorite = _fmFavoriteIndices.value.contains(index)
                    applyImmediateFavoriteListMutation(item = item, nowFavorite = nowFavorite, isFmItem = true)
                    refreshFavoritesFromCurrentLists()
                    saveFavorites(isFM = true)
                    markFavoritesUpdated(isFM = true)
                    scheduleCloudSync()
                    return@withLock
                }

                val key = libraryIndex.resolveFavoriteMusicKeyOrNull(item)?.encode()
                if (key == null) {
                    val before = legacyFavoritesPendingResolve
                    val existed = before.any { legacyFavoriteMatches(it, item) }
                    legacyFavoritesPendingResolve =
                        if (existed) {
                            before.filterNot { legacyFavoriteMatches(it, item) }
                        } else {
                            (before + item).distinctBy {
                                it.stableKey().trim().ifBlank { "${it.title.orEmpty().trim()}|${it.artist.orEmpty().trim()}" }
                            }
                        }
                    applyImmediateFavoriteListMutation(item = item, nowFavorite = !existed, isFmItem = false)
                    refreshFavoritesFromCurrentLists()
                    saveFavorites(isFM = false)
                    markFavoritesUpdated(isFM = false)
                    scheduleCloudSync()
                    return@withLock
                }

                val current = _favoriteKeys.value.toMutableList()
                val times = _favoriteTimes.value.toMutableMap()
                val at = System.currentTimeMillis()
                if (current.contains(key)) {
                    current.remove(key)
                    times.remove(key)
                    // 取消收藏要留墓碑：否则「删了」和「没见过」在同步包里等价，
                    // 别的设备下次同步会把它并回来（用户看到「删掉的收藏又回来了」）。
                    tombstones.record(key, at)
                } else {
                    current.add(key)
                    // 记录收藏时间：顺序与同步都以它为准（多设备同一首取更早的那次）
                    times[key] = at
                    // 重新收藏要把「添加时刻」记下来并清掉旧墓碑 —— 否则那条删除会一直生效，
                    // 下次同步又把它删掉（判据见 data/sync/FavoriteMerge.kt）。
                    tombstones.recordAdded(key, at)
                }
                _favoriteKeys.value = current.distinct()
                _favoriteTimes.value = times
                // Ensure legacy pending entries won't keep the item "stuck" as favorite in UI.
                legacyFavoritesPendingResolve = legacyFavoritesPendingResolve.filterNot { legacyFavoriteMatches(it, item) }
                val nowFavorite = _favoriteKeys.value.contains(key)
                applyImmediateFavoriteListMutation(item = item, nowFavorite = nowFavorite, isFmItem = false)
                refreshFavoritesFromCurrentLists()
                saveFavorites(isFM = false)
                markFavoritesUpdated(isFM = false)
                scheduleCloudSync()
            }
        }
    }

    fun clearAllFavorites() {
        scope.launch {
            awaitFavoritesLoaded()
            // 清空是最大范围的删除意图：全部留墓碑，否则别的设备下次同步会把整份收藏并回来
            val clearedAt = System.currentTimeMillis()
            val cleared = _favoriteKeys.value
            _favoriteKeys.value = emptyList()
            _favoriteTimes.value = emptyMap()
            cleared.forEach { tombstones.record(it, clearedAt) }
            legacyFavoritesPendingResolve = emptyList()
            refreshFavoritesFromCurrentLists()
            saveFavorites(isFM = false)
            markFavoritesUpdated(isFM = false)
            scheduleCloudSync()
        }
    }

    fun clearAllFmFavorites() {
        scope.launch {
            awaitFavoritesLoaded()
            _fmFavoriteIndices.value = emptyList()
            legacyFmFavoritesPendingResolve = emptyList()
            refreshFavoritesFromCurrentLists()
            saveFavorites(isFM = true)
            markFavoritesUpdated(isFM = true)
            scheduleCloudSync()
        }
    }

    fun isFavorite(item: MusicItem): Boolean {
        // 失效条目：曲库/FM 里都查不到 key，但它确实还在收藏里（收藏页显示的就是这条记录）。
        // 不认的话爱心状态会显示成「未收藏」，编辑态的批量取消也会跳过它。
        val stable = item.stableKey()
        if (_favoriteInvalidEntries.value.any { it.placeholderKey == stable }) return true

        if (libraryIndex.isFM(item)) {
            val index = resolveFavoriteFmIndexOrNull(item)
            return if (index != null) {
                _fmFavoriteIndices.value.contains(index)
            } else {
                legacyFmFavoritesPendingResolve.any { legacyFavoriteMatches(it, item) }
            }
        }

        val key = libraryIndex.resolveFavoriteMusicKeyOrNull(item)?.encode()
        return if (key != null) {
            _favoriteKeys.value.contains(key)
        } else {
            legacyFavoritesPendingResolve.any { legacyFavoriteMatches(it, item) }
        }
    }

    // ── 收藏时间（key → 首次收藏时刻 ms） ─────────────────────────────────────

    private fun favoriteTimesFile(): File =
        File(app.filesDir, "favorites_times_v1.json")

    /** 收藏快照（key → 歌名/歌手/封面），与收藏时间表同一套存法。 */
    private fun favoriteSnapshotsFile(): File =
        File(app.filesDir, "favorites_snapshots_v1.json")

    /**
     * 写收藏快照：只保留仍在收藏里的 key（移除即清，不让它无界增长），
     * 内容没变就不碰磁盘 —— 刷新收藏列表的路径很多，每次都重写一遍没必要。
     */
    private fun saveFavoriteSnapshots() {
        val keySet = HashSet<String>(_favoriteKeys.value.size + _fmFavoriteIndices.value.size).apply {
            addAll(_favoriteKeys.value)
            _fmFavoriteIndices.value.forEach { add(fmFavoriteKey(it)) }
        }
        val pruned = _favoriteSnapshots.value.filterKeys { keySet.contains(it) }
        if (pruned == savedFavoriteSnapshots) return
        runCatching {
            favoriteSnapshotsFile().writeText(AppJson.gson.toJson(pruned))
            savedFavoriteSnapshots = pruned
        }
    }

    private fun loadFavoriteSnapshots() {
        val file = favoriteSnapshotsFile()
        if (!file.isFile) return
        runCatching {
            val type = object : TypeToken<Map<String, FavoriteSnapshot>>() {}.type
            val loaded: Map<String, FavoriteSnapshot> = AppJson.gson.fromJson<Map<String, FavoriteSnapshot>>(file.readText(), type).orEmpty()
            _favoriteSnapshots.value = loaded
            savedFavoriteSnapshots = loaded
        }
    }

    /**
     * 补齐收藏时间：老数据只有 key 数组、没有时间，按它在数组里的位置合成「每秒递增」的
     * 伪时间戳，保证迁移后顺序跟原来一模一样（第一个最早、最后一个最新）。
     *
     * 时间缺失项一律排在已有的真实时间之前（老数据本来就是先收藏的），这样迁移后
     * 新收藏永远在老收藏后面。
     */
    fun normalizeFavoriteTimes(
        keys: List<String>,
        times: Map<String, Long>,
    ): Map<String, Long> {
        if (keys.isEmpty()) return emptyMap()
        val base = times.values.filter { it > 0L }.maxOrNull() ?: System.currentTimeMillis()
        val missing = keys.count { (times[it] ?: 0L) <= 0L }
        var cursor = base - (missing.coerceAtLeast(1).toLong() + 1L) * 1000L
        val result = LinkedHashMap<String, Long>(keys.size)
        keys.forEach { key ->
            val existed = times[key] ?: 0L
            if (existed > 0L) {
                result[key] = existed
            } else {
                cursor += 1000L
                result[key] = cursor
            }
        }
        return result
    }

    /** 按收藏时间升序（= 收藏先后）排序；时间相同按原下标稳定排序。 */
    fun orderFavoriteKeysByTime(
        keys: List<String>,
        times: Map<String, Long>,
    ): List<String> = keys.withIndex()
        .sortedWith(compareBy({ times[it.value] ?: Long.MAX_VALUE }, { it.index }))
        .map { it.value }

    /** 合并两侧时间：同一首取更早的首次收藏时刻，避免来回同步把顺序抖来抖去。 */
    private fun mergeFavoriteTimes(
        local: Map<String, Long>,
        remote: Map<String, Long>,
    ): Map<String, Long> {
        if (local.isEmpty()) return remote
        if (remote.isEmpty()) return local
        val merged = HashMap<String, Long>(local.size + remote.size)
        merged.putAll(local)
        remote.forEach { (key, ts) ->
            if (ts <= 0L) return@forEach
            val existed = merged[key]
            merged[key] = if (existed == null || existed <= 0L) ts else minOf(existed, ts)
        }
        return merged
    }

    /**
     * 解析对端收藏时间：
     * - 对端带时间表 → 规范化后与本地合并（同一首取更早的首次收藏时刻）；
     * - 对端是旧版（没有时间表）→ **不拿合成时间参与合并**，只把本地缺失的远端 key
     *   追加成「最新」，避免合成出来的假时间把本地已有顺序打乱。
     */
    fun resolveRemoteFavoriteTimes(
        remoteKeys: List<String>,
        remoteTimes: Map<String, Long>?,
    ): Map<String, Long> {
        val local = _favoriteTimes.value
        if (!remoteTimes.isNullOrEmpty()) {
            return mergeFavoriteTimes(local, normalizeFavoriteTimes(remoteKeys, remoteTimes))
        }
        val missing = remoteKeys.filter { (local[it] ?: 0L) <= 0L }
        if (missing.isEmpty()) return local
        val result = HashMap<String, Long>(local)
        var cursor = System.currentTimeMillis()
        missing.forEach { key ->
            cursor += 1L
            result[key] = cursor
        }
        return result
    }

    fun saveFavorites(isFM: Boolean) {
        scope.launch(Dispatchers.IO) {
            // 快照与收藏同批落盘：曲库条目随时可能从云端消失，快照要抢在那之前记下歌名/歌手/封面
            saveFavoriteSnapshots()
            val indices = if (isFM) _fmFavoriteIndices.value else emptyList()
            val keys = if (isFM) emptyList() else _favoriteKeys.value
            val pending = if (isFM) legacyFmFavoritesPendingResolve else legacyFavoritesPendingResolve
            runCatching {
                if (isFM) {
                    val internalFile = File(
                        app.filesDir,
                        "favorites_fm_indices_v2.json"
                    )
                    internalFile.writeText(AppJson.gson.toJson(indices))
                } else {
                    val keysFile = File(
                        app.filesDir,
                        "favorites_keys_v3.json"
                    )
                    keysFile.writeText(AppJson.gson.toJson(keys))

                    val indicesFile = File(
                        app.filesDir,
                        "favorites_indices_v2.json"
                    )
                    val legacyIndices = keys
                        .mapNotNull { MvFavoriteMusicKey.parseOrNull(it)?.index }
                        .distinct()
                    indicesFile.writeText(AppJson.gson.toJson(legacyIndices))

                    // 收藏时间表（key → ms），只保留当前仍在收藏里的条目
                    runCatching {
                        val keySet = keys.toHashSet()
                        val times = _favoriteTimes.value.filterKeys { keySet.contains(it) }
                        favoriteTimesFile().writeText(AppJson.gson.toJson(times))
                    }.onFailure { it.printStackTrace() }
                }
            }.onFailure { it.printStackTrace() }

            runCatching {
                val pendingFile = File(
                    app.filesDir,
                    if (isFM) "favorites_fm_pending_v2.json" else "favorites_pending_v2.json"
                )
                pendingFile.writeText(AppJson.gson.toJson(pending))
            }.onFailure { it.printStackTrace() }
        }
    }

    // Overload for internal usage if needed, but we mostly use the parameterized one
    fun saveFavorites() {
        saveFavorites(isFM = false)
    }

    fun loadFavorites() {
        favoritesJob?.cancel()
        favoritesJob = scope.launch(Dispatchers.IO) {
            // Load Music Favorites
            try {
                val keysFile = File(app.filesDir, "favorites_keys_v3.json")
                val indicesFile = File(app.filesDir, "favorites_indices_v2.json")

                if (keysFile.exists()) {
                    val json = keysFile.readText()
                    val type = object : TypeToken<List<String>>() {}.type
                    val keys = AppJson.gson
                        .fromJson<List<String>>(json, type)
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .distinct()
                    _favoriteKeys.value = keys

                    val pendingFile = File(app.filesDir, "favorites_pending_v2.json")
                    if (pendingFile.exists()) {
                        val pendingJson = pendingFile.readText()
                        val pendingType = object : TypeToken<List<MusicItem>>() {}.type
                        val pending = AppJson.gson.fromJson<List<MusicItem>>(pendingJson, pendingType)
                        legacyFavoritesPendingResolve = pending
                    }
                } else if (indicesFile.exists()) {
                    val json = indicesFile.readText()
                    val type = object : TypeToken<List<Int>>() {}.type
                    val indices = AppJson.gson.fromJson<List<Int>>(json, type).distinct()
                    _favoriteKeys.value = indices
                        .map { MvFavoriteMusicKey(catalog = MvMusicCatalog.QUKU, index = it).encode() }
                        .distinct()

                    val pendingFile = File(app.filesDir, "favorites_pending_v2.json")
                    if (pendingFile.exists()) {
                        val pendingJson = pendingFile.readText()
                        val pendingType = object : TypeToken<List<MusicItem>>() {}.type
                        val pending = AppJson.gson.fromJson<List<MusicItem>>(pendingJson, pendingType)
                        legacyFavoritesPendingResolve = pending
                    }

                    saveFavorites(isFM = false)
                } else {
                    val legacyInternal = File(app.filesDir, "favorites.json")
                    val legacyFile = when {
                        legacyInternal.exists() -> legacyInternal
                        else -> null
                    }
                    if (legacyFile != null) {
                        val json = FileReader(legacyFile).use { it.readText() }
                        val type = object : TypeToken<List<MusicItem>>() {}.type
                        val list = AppJson.gson.fromJson<List<MusicItem>>(json, type)
                        _favoritesList.value = list
                        legacyFavoritesPendingResolve = list.filter { it.index == null }
                        _favoriteKeys.value = list.mapNotNull { libraryIndex.resolveFavoriteMusicKeyOrNull(it)?.encode() }.distinct()
                        saveFavorites(isFM = false)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }

            // Load FM Favorites
            try {
                val indicesFile = File(app.filesDir, "favorites_fm_indices_v2.json")
                if (indicesFile.exists()) {
                    val json = indicesFile.readText()
                    val type = object : TypeToken<List<Int>>() {}.type
                    val indices = AppJson.gson.fromJson<List<Int>>(json, type)
                    _fmFavoriteIndices.value = indices.distinct()

                    val pendingFile = File(app.filesDir, "favorites_fm_pending_v2.json")
                    if (pendingFile.exists()) {
                        val pendingJson = pendingFile.readText()
                        val pendingType = object : TypeToken<List<MusicItem>>() {}.type
                        val pending = AppJson.gson.fromJson<List<MusicItem>>(pendingJson, pendingType)
                        legacyFmFavoritesPendingResolve = pending
                    }
                } else {
                    val legacyInternal = File(app.filesDir, "favorites_fm.json")
                    val legacyFile = when {
                        legacyInternal.exists() -> legacyInternal
                        else -> null
                    }
                    if (legacyFile != null) {
                        val json = FileReader(legacyFile).use { it.readText() }
                        val type = object : TypeToken<List<MusicItem>>() {}.type
                        val list = AppJson.gson.fromJson<List<MusicItem>>(json, type)
                        _fmFavoritesList.value = list
                        legacyFmFavoritesPendingResolve = list.filter { it.index == null }
                        _fmFavoriteIndices.value = list.mapNotNull { it.index }.distinct()
                        saveFavorites(true)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                // 快照要在第一次刷新收藏列表前读出来，否则老收藏一上来就被当成「没有记录」
                loadFavoriteSnapshots()
                // 收藏时间：读时间表 → 补齐缺失 → 按时间重排 key。
                // 迁移后 _favoriteKeys 的顺序就等价于「收藏先后」，收藏页「添加时间」直接用它。
                runCatching {
                    val timesFile = favoriteTimesFile()
                    val stored: Map<String, Long> = if (timesFile.exists()) {
                        val type = object : TypeToken<Map<String, Long>>() {}.type
                        AppJson.gson.fromJson<Map<String, Long>>(timesFile.readText(), type).orEmpty()
                    } else {
                        emptyMap()
                    }
                    val loadedKeys = _favoriteKeys.value
                    val normalized = normalizeFavoriteTimes(loadedKeys, stored)
                    _favoriteTimes.value = normalized
                    _favoriteKeys.value = orderFavoriteKeysByTime(loadedKeys, normalized)
                    if (normalized != stored && loadedKeys.isNotEmpty()) {
                        saveFavorites(isFM = false)
                    }
                }.onFailure { it.printStackTrace() }
                refreshFavoritesFromCurrentLists()
                favoritesLoadedOnce = true
                _favoritesLoaded.value = true
                // 曲库加载完成后调度历史占位符解析，避免新安装同步后统计页长期显示"曲库#N"
                scheduleLibraryEnrichment()
            }
        }
    }

    fun ensureFavoritesLoaded(force: Boolean = false) {
        if (!force && favoritesLoadedOnce) return
        if (favoritesJob?.isActive == true) return
        loadFavorites()
    }

    suspend fun awaitFavoritesLoaded() {
        ensureFavoritesLoaded(force = false)
        favoritesJob?.join()
    }

    private fun markFavoritesUpdated(isFM: Boolean) {
        val key = if (isFM) "fm_favorites_updated_at" else "favorites_updated_at"
        // Never move updated_at backwards (device clock can be behind server time),
        // otherwise sync conflict resolution may incorrectly treat remote as newer and "restore" favorites.
        val current = cloudPrefs.getLong(key, 0L)
        val now = System.currentTimeMillis()
        val next = maxOf(now, current + 1L)
        // Use commit() to ensure the timestamp is visible immediately to any in-flight sync job.
        cloudPrefs.edit().putLong(key, next).commit()
    }

    val musicItems = _favoritesList.asStateFlow()

    val radioItems = _fmFavoritesList.asStateFlow()

    var keys: List<String>
        get() = _favoriteKeys.value
        set(value) { _favoriteKeys.value = value }

    var radioIndices: List<Int>
        get() = _fmFavoriteIndices.value
        set(value) { _fmFavoriteIndices.value = value }

    var times: Map<String, Long>
        get() = _favoriteTimes.value
        set(value) { _favoriteTimes.value = value }

    var rawMusicItems: List<MusicItem>
        get() = _favoritesList.value
        set(value) { _favoritesList.value = value }

    var rawRadioItems: List<MusicItem>
        get() = _fmFavoritesList.value
        set(value) { _fmFavoritesList.value = value }

    init {
        // 2026-12-13 用户「去掉我的收藏里的置顶功能，如果涉及云端或者其它情况，记得一并调整」：
        // 收藏置顶整条链路（界面分组 / 编辑栏按钮 / 歌曲弹窗 / 本地存储 / 云端字段）已移除。
        // 这里做一次性清理：把旧版本残留在本地的置顶列表删掉。
        // 云端载荷里的 pinnedKeys 不需要迁移 —— 裸 Gson 反序列化时会直接丢弃模型里不存在的字段，
        // 新版下一次推送成功后，云端那份数据自然不再带它。
        // 旧键名固定为 "pinned_keys"，与移除前的 loadPinnedKeys() 读取的键一致。
        if (settingsPrefs.contains("pinned_keys")) {
            settingsPrefs.edit().remove("pinned_keys").apply()
        }
    }
}

