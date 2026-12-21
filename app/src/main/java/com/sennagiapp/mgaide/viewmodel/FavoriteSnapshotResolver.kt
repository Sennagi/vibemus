package com.sennagiapp.mgaide.viewmodel

import com.google.gson.annotations.SerializedName
import com.sennagiapp.mgaide.data.model.MusicItem

/**
 * 收藏条目的本地快照（2026-11-17 用户口径「本地要记录歌单名、歌手名、专辑图，
 * 以用于失效时能够弹窗提示用户该内容失效，是否移除」）。
 *
 * 收藏只存 `q:67` 这样的 key，显示时回曲库查找表取条目 —— 条目一旦从云端消失，
 * 收藏页就只剩「收藏 q:67 / Unknown」：认不出是哪首歌，也就没法提示用户处理。
 * 这里在每次成功解析时把歌名 / 歌手 / 封面记下来，`stableKey` 是记录当时条目自身的身份键
 * （含 url），失效后仍能用它去播放缓存里找回封面文件。
 */
data class FavoriteSnapshot(
    @SerializedName("t") val title: String? = null,
    @SerializedName("a") val artist: String? = null,
    @SerializedName("c") val cover: String? = null,
    @SerializedName("k") val stableKey: String? = null,
)

/** 一条解析不到（= 已失效）的收藏：原始收藏 key + 展示用的条目 + 当时记下的快照。 */
data class InvalidFavorite(
    val key: String,
    val snapshot: FavoriteSnapshot?,
    /**
     * 进收藏列表的那条记录。它的 [placeholderKey] 是编辑态反查原始 key 的凭据 ——
     * 失效条目在曲库里查不到，`toggleFavorite` 那套按条目解析 key 的路径对它无解，
     * 只能靠这个键把收藏直接摘掉。
     */
    val placeholder: MusicItem,
) {
    val placeholderKey: String = placeholder.stableKey()
}

/**
 * 收藏 key → 展示条目 / 失效条目 / 快照更新。
 *
 * 刻意做成不依赖 Android 的纯函数：失效判定错一步就会把好收藏从用户列表里删掉，
 * 这套规则得能脱离曲库跑单测（见 FavoriteSnapshotResolverTest）。
 */
object FavoriteSnapshotResolver {

    data class Result(
        val items: List<MusicItem>,
        val invalid: List<InvalidFavorite>,
        val snapshots: Map<String, FavoriteSnapshot>,
    )

    fun snapshotOf(item: MusicItem): FavoriteSnapshot =
        FavoriteSnapshot(
            title = item.title,
            artist = item.artist,
            cover = item.cover,
            stableKey = item.stableKey(),
        )

    /**
     * @param keys 收藏 key（曲库 `"q:67"` / FM `"fm:3"`），顺序即列表顺序
     * @param lookup key → 曲库条目；查不到即视为失效
     * @param snapshots 已记录的快照
     * @param indexFor 从 key 取 index，占位条目要带上它，排序与去重口径才和以前一致
     * @param fallbackItemFor 没有快照时的老式占位（`"收藏 q:67"`），保证不凭空冒出空行
     */
    fun resolve(
        keys: List<String>,
        lookup: Map<String, MusicItem>,
        snapshots: Map<String, FavoriteSnapshot>,
        indexFor: (String) -> Int? = { null },
        fallbackItemFor: (String) -> MusicItem,
    ): Result {
        val nextSnapshots = LinkedHashMap(snapshots)
        val items = ArrayList<MusicItem>(keys.size)
        val invalid = ArrayList<InvalidFavorite>()
        keys.forEach { key ->
            val fromLibrary = lookup[key]
            if (fromLibrary != null) {
                val recorded = merge(nextSnapshots[key], snapshotOf(fromLibrary))
                if (recorded != nextSnapshots[key]) nextSnapshots[key] = recorded
                items += fromLibrary
                return@forEach
            }
            val snapshot = snapshots[key]
            val placeholder = snapshot?.let {
                MusicItem(title = it.title, artist = it.artist, cover = it.cover, index = indexFor(key))
            } ?: fallbackItemFor(key)
            items += placeholder
            invalid += InvalidFavorite(key = key, snapshot = snapshot, placeholder = placeholder)
        }
        return Result(items = items, invalid = invalid, snapshots = nextSnapshots)
    }

    /**
     * 新记录优先，但**空字段不覆盖已有值**：云端某次拉取少带了封面是常态，
     * 不能因此把已经记好的专辑图抹掉 —— 抹掉就正好丢掉了用户要的「失效时还能报出专辑图」。
     */
    private fun merge(
        old: FavoriteSnapshot?,
        new: FavoriteSnapshot,
    ): FavoriteSnapshot {
        if (old == null) return new
        return FavoriteSnapshot(
            title = new.title?.takeIf { it.isNotBlank() } ?: old.title,
            artist = new.artist?.takeIf { it.isNotBlank() } ?: old.artist,
            cover = new.cover?.takeIf { it.isNotBlank() } ?: old.cover,
            stableKey = new.stableKey?.takeIf { it.isNotBlank() } ?: old.stableKey,
        )
    }
}
