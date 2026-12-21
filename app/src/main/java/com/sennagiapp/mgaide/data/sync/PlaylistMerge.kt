package com.sennagiapp.mgaide.data.sync

import com.sennagiapp.mgaide.data.model.MusicItem

/**
 * 歌单同步的合并规则（纯函数，不碰存储、不碰 Android 上下文）。
 *
 * 与 [resolveFavoriteMerge] 同构：规则只写一份，云端 / WebDAV / 局域网三条链路共用，
 * 配 `PlaylistMergeTest` 锁死行为。
 *
 * ## 粒度与收藏不同
 *
 * 收藏是「一个集合」：合并 = 对 key 集合做并/差 + 墓碑。
 * 歌单是「多个集合，各自有名字」：先在**歌单**这一层按 id 对齐，再决定每个歌单的内容。
 *
 * ## 歌单层：墓碑让「删除」能传出去
 *
 * 没有墓碑时，「对端删了歌单」和「对端从没见过这个歌单」在数据上等价 ——
 * 只能 fail-safe 取并集，于是删除永远传不出去、下次又被并回来。
 * 与收藏一样用 `deletedAt` 把删除变成可比较的事件：
 *
 * ```
 * deletedAt >  updatedAt  → 删除生效（删发生在最后一次修改之后）
 * deletedAt <= updatedAt  → 墓碑失效（删完又建了同 id 的 —— 目前 id 自增不会复用，留作自洽）
 * ```
 *
 * ## 内容层：整个歌单 LWW（按 updatedAt）
 *
 * 名称与曲目共用同一个 [PlaylistSyncEntry.updatedAt]：谁改得晚谁整个生效。
 *
 * 为什么不像收藏那样对曲目做并集 + 逐首墓碑：
 * - 「从歌单移除一首」是高频操作，逐首墓碑要 `Map<playlistId, Map<songKey, deletedAt>>`，
 *   体积和复杂度都上一个量级；
 * - 同一个歌单在两台设备上**同时**改曲目的概率极低（歌单是本人整理的，不是多人协作）；
 * - 并集会让「移除」永远传不出去 —— 用户在手机上删了一首，平板同步完又长回来，
 *   这比「另一台设备刚好同时改了同一个歌单、晚的那份生效」糟得多。
 *
 * 本地时钟倒退 / 对端时钟超前的边界：两边都在同一账号下，LWW 只比较**彼此的相对大小**，
 * 与收藏的时间戳口径一致，可接受。
 */
internal data class PlaylistSyncEntry(
    val id: String,
    val name: String,
    val songs: List<MusicItem> = emptyList(),
    /** 本歌单最后一次修改时刻（ms）：改名 / 加曲 / 移除曲都会刷新。 */
    val updatedAt: Long = 0L,
)

internal data class PlaylistMergeDecision(
    /** 合并后的最终歌单（保持本地原有顺序，新拉下来的接在末尾）。 */
    val playlists: List<PlaylistSyncEntry>,
    /** 合并后应保留的歌单墓碑（两侧并集，已剔除失效项）。 */
    val tombstones: Map<String, Long>,
    /** 需要回推：远端缺本地的歌单、或本地新产生了远端不知道的墓碑、或本地某个歌单更新。 */
    val needPush: Boolean,
    val localOnlyCount: Int,
    val remoteOnlyCount: Int,
)

/**
 * @param local 本地歌单（不含已删除的）
 * @param remote 远端歌单
 * @param localTombstones 本地歌单墓碑 id → deletedAt
 * @param remoteTombstones 远端歌单墓碑
 */
internal fun resolvePlaylistMerge(
    local: List<PlaylistSyncEntry>,
    remote: List<PlaylistSyncEntry>,
    localTombstones: Map<String, Long>,
    remoteTombstones: Map<String, Long>,
): PlaylistMergeDecision {
    val tombstones = (localTombstones + remoteTombstones)
        .filterValues { it > 0L }

    /** 墓碑是否对这最后一次修改生效。没有 updatedAt 的旧条目按 0 处理（墓碑恒生效）。 */
    fun deleted(id: String, updatedAt: Long): Boolean {
        val d = tombstones[id] ?: return false
        return d > updatedAt
    }

    val localById = local.associateBy { it.id }
    val remoteById = remote.associateBy { it.id }

    val result = LinkedHashMap<String, PlaylistSyncEntry>()
    var localOnly = 0
    var remoteOnly = 0
    var needPush = false

    // 1) 先按本地顺序处理本地歌单：被任一侧删除的剔掉，其余与远端同名 id 比 updatedAt。
    for (lp in local) {
        if (deleted(lp.id, lp.updatedAt)) {
            // 本地还留着但墓碑说已删：对端删了（或本地删了但没来得及落盘），以墓碑为准。
            needPush = true
            continue
        }
        val rp = remoteById[lp.id]
        if (rp == null) {
            // 远端没有：本地新建的（远端无墓碑）→ 保留待推；远端有墓碑但已被上面的分支处理。
            localOnly++
            needPush = true
            result[lp.id] = lp
        } else if (rp.updatedAt > lp.updatedAt) {
            result[lp.id] = rp
        } else {
            result[lp.id] = lp
            if (rp.updatedAt != lp.updatedAt || rp != lp) needPush = true
        }
    }

    // 2) 再补上只在远端存在的歌单（保持远端顺序接在末尾）。
    for (rp in remote) {
        if (rp.id in result) continue
        if (deleted(rp.id, rp.updatedAt)) continue
        remoteOnly++
        result[rp.id] = rp
    }

    // 本地墓碑对端不知道 → 要推（对端可能还留着这个歌单）。
    if (localTombstones.any { (id, at) -> remoteTombstones[id] == null || (remoteTombstones[id] ?: 0L) < at }) {
        needPush = true
    }

    return PlaylistMergeDecision(
        playlists = result.values.toList(),
        tombstones = tombstones,
        needPush = needPush,
        localOnlyCount = localOnly,
        remoteOnlyCount = remoteOnly,
    )
}
