package com.sennagiapp.mgaide.data.mine

import android.content.Context
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.model.MusicItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 用户在「我的 → 音频小部件分区」里创建的本地歌单（2026-12-15 用户口径）。
 *
 * 落本地 SP（`mine_playlists_v1`，JSON 数组）。
 * 2026-12-19 用户「新增一下歌单云同步能力」：接入云 / WebDAV / 局域网三条同步链路，
 * 合并规则见 `data/sync/PlaylistMerge.kt`。[id] 同时是歌单在面板/网格里的实例 id：
 * `playlist_<自增序号>`，天然满足「实例 id 带 `#` 后缀表示同款多份」的约定（歌单 id 本身不舍 `#`）。
 *
 * [songs] 是歌单里的曲目（2026-12-15 补：音乐库编辑底栏「添加到」与歌曲详情弹窗「添加到歌单」）：
 * 旧数据没有这个字段 → 读出来是空列表，向后兼容。
 *
 * [updatedAt] 是最后一次修改时刻（改名 / 加曲 / 移除曲都刷新），跨设备 LWW 用；
 * 旧数据没有这个字段 → 读出来是 0，与远端比对时任何有时戳的一方都胜出。
 */
data class MinePlaylist(
    val id: String,
    val name: String,
    val songs: List<MusicItem> = emptyList(),
    val updatedAt: Long = 0L,
)

/** 歌单 id 前缀：面板/目录里都以它判断「是不是歌单条目」。 */
const val MinePlaylistIdPrefix = "playlist_"

/** 歌单 id 判定。 */
fun isMinePlaylistId(id: String): Boolean = id.startsWith(MinePlaylistIdPrefix)

/**
 * 不能被用作歌单名的保留名（用户口径：歌单不能叫「我的收藏」）。
 * 四语都算：用户切到日/英/粤语时看到的也是这颗收藏卡的名字。
 */
internal val MineReservedPlaylistNames: Set<String> = setOf(
    "我的收藏",
    "お気に入り",
    "My favorites",
    "我嘅收藏",
)

private const val KeyMinePlaylists = "mine_playlists_v1"

/** 歌单墓碑的 SP 键：id → 删除时刻（ms），与收藏墓碑同语义，让「删除歌单」能传到对端。 */
private const val KeyMinePlaylistTombstones = "mine_playlist_tombstones_v1"

/** 歌单墓碑保留期：与收藏墓碑同 30 天（对端超过这个时长没同步过，删除就不再传播，接受复活）。 */
internal const val PLAYLIST_TOMBSTONE_TTL_MILLIS = 30L * 24 * 60 * 60 * 1000

/** 全项目共享 Gson 单一出处（规则 9，见 AppJson）。 */
private val gson get() = AppJson.gson

/** 写盘用的 wire 结构：字段名固定，别直接序列化 data class 免得日后改字段破坏旧数据。 */
private data class WirePlaylist(
    val id: String = "",
    val name: String = "",
    /** 歌单曲目（旧数据没有这个字段 → Gson 给 null → 读成空列表）。 */
    val songs: List<MusicItem>? = null,
    /** 最后修改时刻（旧数据没有 → null → 读成 0）。 */
    val updatedAt: Long? = null,
)

/** 歌单列表的读盘版本号（写盘后 +1，供 Compose 当 key 重读）。 */
object MinePlaylistStore {
    private val _revision = MutableStateFlow(0)
    val revision: StateFlow<Int> = _revision.asStateFlow()

    /**
     * 任何写操作（建 / 删 / 加曲 / 移曲）落地后回调，由 ViewModel 启动时接到
     * `sync.scheduleCloudSync()`（与 `MusicFavorites` 的 scheduleCloudSync 同口径）。
     * 写在 Store 里而不是让 UI 各自调：UI 现有调用点一个都不用改，也不会漏。
     */
    @Volatile
    var onChanged: (() -> Unit)? = null

    private fun notifyChanged() {
        onChanged?.invoke()
    }

    /**
     * 曲目身份键（去重专用）：标题+歌手优先（同一首歌 url 从空被补齐不该被当成两首），
     * 标题为空时退回 [MusicItem.stableKey]。与 `MusicItem.identityKey()` 同口径。
     */
    fun songKey(item: MusicItem): String = item.identityKey()

    /** [items] 中是否已经含有 [target]（按身份键判同一首）。 */
    fun containsSong(items: List<MusicItem>, target: MusicItem): Boolean {
        val key = songKey(target)
        return items.any { songKey(it) == key }
    }

    /** 单个歌单追加曲目后的结果：保留原有顺序，新歌按传入顺序接在末尾。 */
    data class MergeResult(
        val songs: List<MusicItem>,
        val addedCount: Int,
        val skippedCount: Int,
    )

    /**
     * 把 [items] 合并进 [existing]，**不允许重复添加同一首**：
     * 已在歌单里的、以及 [items] 自身重复的都算跳过（skipped）。
     */
    fun mergeSongs(existing: List<MusicItem>, items: List<MusicItem>): MergeResult {
        val seen = existing.mapTo(HashSet()) { songKey(it) }
        val merged = existing.toMutableList()
        var added = 0
        var skipped = 0
        items.forEach { item ->
            if (seen.add(songKey(item))) {
                merged += item
                added++
            } else {
                skipped++
            }
        }
        return MergeResult(merged, added, skipped)
    }

    fun load(context: Context): List<MinePlaylist> {
        val raw = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
            .getString(KeyMinePlaylists, null)
            ?: return emptyList()
        return runCatching {
            val arr = gson.fromJson(raw, Array<WirePlaylist>::class.java)
            arr?.mapNotNull { w ->
                val id = w.id?.trim().orEmpty()
                val name = w.name?.trim().orEmpty()
                if (id.isEmpty() || name.isEmpty()) null else MinePlaylist(id, name, w.songs.orEmpty(), w.updatedAt ?: 0L)
            }.orEmpty()
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, playlists: List<MinePlaylist>) {
        val payload = playlists.map { WirePlaylist(it.id, it.name, it.songs, it.updatedAt) }
        context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
            .edit()
            .putString(KeyMinePlaylists, gson.toJson(payload))
            .apply()
        _revision.value = _revision.value + 1
    }

    // ── 歌单墓碑（2026-12-19 云同步）：id → 删除时刻 ──
    // 与收藏墓碑（FavoriteTombstoneStore）同语义，只是落在同一 SP 里的一张小表：
    // 歌单数量级很小（几个到十几个），不值得单独开文件。

    fun tombstones(context: Context): Map<String, Long> {
        val raw = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
            .getString(KeyMinePlaylistTombstones, null) ?: return emptyMap()
        return runCatching {
            val type = object : com.google.gson.reflect.TypeToken<Map<String, Long>>() {}.type
            gson.fromJson<Map<String, Long>>(raw, type).orEmpty()
        }.getOrDefault(emptyMap())
    }

    private fun saveTombstones(context: Context, next: Map<String, Long>) {
        context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
            .edit()
            .putString(KeyMinePlaylistTombstones, gson.toJson(next))
            .apply()
    }

    /**
     * 同步合并后整体写回（远端拉下来的歌单 + 合并后的墓碑一起落盘）。
     * 这是唯一一个**不**触发 [onChanged] 的写入口：合并结果本身就是同步产物，
     * 再调一次只会让下一轮同步白跑。
     */
    fun replaceFromSync(context: Context, playlists: List<MinePlaylist>, mergedTombstones: Map<String, Long>) {
        save(context, playlists)
        saveTombstones(context, mergedTombstones)
    }

    /** 打包时裁掉过期墓碑（与收藏同 TTL：30 天），避免同步包无限增长。 */
    fun prunedTombstones(context: Context, now: Long = System.currentTimeMillis()): Map<String, Long> =
        tombstones(context).filterValues { now - it < PLAYLIST_TOMBSTONE_TTL_MILLIS }

    /** 生成本地唯一的歌单 id（现有最大序号 +1；不依赖时间戳，单测确定）。 */
    fun nextId(existing: List<MinePlaylist>): String {
        val maxSeq = existing.mapNotNull { p ->
            p.id.removePrefix(MinePlaylistIdPrefix).toIntOrNull()
        }.maxOrNull() ?: 0
        return MinePlaylistIdPrefix + (maxSeq + 1)
    }

    /** 歌单名是否合法：非空、不是保留名（「我的收藏」）、不与已有歌单重名（大小写不敏感）。 */
    fun validateName(name: String, existingNames: List<String>): Boolean {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed in MineReservedPlaylistNames) return false
        return existingNames.none { it.trim().equals(trimmed, ignoreCase = true) }
    }

    /** 新建歌单：校验通过则落盘并返回新歌单，否则返回 null。 */
    fun create(context: Context, name: String): MinePlaylist? {
        val trimmed = name.trim()
        val current = load(context)
        if (!validateName(trimmed, current.map { it.name })) return null
        val created = MinePlaylist(id = nextId(current), name = trimmed, updatedAt = System.currentTimeMillis())
        save(context, current + created)
        notifyChanged()
        return created
    }

    /**
     * 把 [items] 加入指定歌单（按身份键去重，不重复添加同一首）。
     * 歌单不存在返回 null；否则返回合并结果（addedCount 可能为 0 = 全部已存在被跳过）。
     */
    fun addSongsToPlaylist(context: Context, playlistId: String, items: List<MusicItem>): MergeResult? {
        if (items.isEmpty()) return null
        val current = load(context)
        val index = current.indexOfFirst { it.id == playlistId }
        if (index < 0) return null
        val result = mergeSongs(current[index].songs, items)
        if (result.addedCount > 0) {
            val updated = current.toMutableList().apply {
                set(index, current[index].copy(songs = result.songs, updatedAt = System.currentTimeMillis()))
            }
            save(context, updated)
            notifyChanged()
        }
        return result
    }

    /** 新建歌单并直接放入 [items]（「添加到」弹窗里的新建入口：新建即加入）。 */
    fun createWithSongs(context: Context, name: String, items: List<MusicItem>): MinePlaylist? {
        val created = create(context, name) ?: return null
        if (items.isEmpty()) return created
        val result = addSongsToPlaylist(context, created.id, items) ?: return created
        return created.copy(songs = result.songs)
    }

    /**
     * 从歌单里移除 [items]（按身份键匹配，歌单详情页编辑态「移除」）。
     * 返回实际移除的曲目数；歌单不存在返回 0。
     */
    fun removeSongs(context: Context, playlistId: String, items: List<MusicItem>): Int {
        if (items.isEmpty()) return 0
        val current = load(context)
        val index = current.indexOfFirst { it.id == playlistId }
        if (index < 0) return 0
        val removeKeys = items.mapTo(HashSet()) { songKey(it) }
        val remaining = current[index].songs.filterNot { songKey(it) in removeKeys }
        val removed = current[index].songs.size - remaining.size
        if (removed > 0) {
            val updated = current.toMutableList().apply {
                set(index, current[index].copy(songs = remaining, updatedAt = System.currentTimeMillis()))
            }
            save(context, updated)
            notifyChanged()
        }
        return removed
    }

    /** 改名（2026-12-19 云同步补：此前歌单没有改名入口，加上后与曲目共用 updatedAt）。 */
    fun rename(context: Context, id: String, newName: String): Boolean {
        val trimmed = newName.trim()
        val current = load(context)
        val index = current.indexOfFirst { it.id == id }
        if (index < 0) return false
        val others = current.filterIndexed { i, _ -> i != index }.map { it.name }
        if (!validateName(trimmed, others)) return false
        val updated = current.toMutableList().apply {
            set(index, current[index].copy(name = trimmed, updatedAt = System.currentTimeMillis()))
        }
        save(context, updated)
        notifyChanged()
        return true
    }

    /**
     * 删除歌单（用户口径：这是彻底删除歌单，不是从首页移除）。返回是否真的删到了。
     * 2026-12-19 云同步：同时落墓碑，删除才能传到对端（否则下次同步又被并回来）。
     */
    fun delete(context: Context, id: String): Boolean {
        val current = load(context)
        val next = current.filterNot { it.id == id }
        if (next.size == current.size) return false
        save(context, next)
        saveTombstones(context, tombstones(context) + (id to System.currentTimeMillis()))
        notifyChanged()
        return true
    }

    /** 给 `NewPlaylistSheet` 的「已存在名字」清单：已有歌单 + 保留名（拦住「我的收藏」）。 */
    fun existingNamesForSheet(context: Context): List<String> =
        load(context).map { it.name } + MineReservedPlaylistNames
}
