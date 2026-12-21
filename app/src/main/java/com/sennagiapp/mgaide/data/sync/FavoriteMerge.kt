package com.sennagiapp.mgaide.data.sync

/**
 * 收藏同步的合并规则（纯函数，不碰存储、不碰 Android 上下文）。
 *
 * ## 为什么单独一个文件
 *
 * 合并规则属于「同步」这个领域，不属于收藏的本地状态（`MusicFavorites` 管的是收藏列表
 * 与它的落盘时机）。同一件事在三个地方各写一份 —— 云端、WebDAV、局域网 —— 曾经长出
 * 三套不一致的判据，其中两套各错过一次。收口到这里，配 `FavoriteMergeTest` 锁死行为。
 *
 * 与 FM 收藏的 [resolveFmFavorites] 同构：都是「纯决策函数 + 显式结果类型」。
 *
 * ## 为什么需要墓碑
 *
 * 没有墓碑时，「云端删了这首」和「云端从没见过这首」在数据上完全等价 —— 因为删除的
 * 同时那首的收藏时间也被从时间表里滤掉了。于是只要两侧清单不是包含关系，就只能
 * fail-safe 取并集：**用户取消收藏永远传不出去，下次同步又被并回来。**
 *
 * [FavoriteTombstone] 把删除变成一个可比较的事件，让「删」和「没见过」区分开。
 *
 * ## 判据：删除与添加必须对称
 *
 * 一条墓碑 `key → deletedAt` 是否生效，只能拿它跟**最后一次添加**比：
 *
 * ```
 * deletedAt >  addedAt   → 删除生效（删发生在最后一次加之后）
 * deletedAt <= addedAt   → 墓碑失效（删完又加回来了）
 * ```
 *
 * ⚠️ 不能用 `favoriteTimes` 当「最后一次添加」的证据。那个表存的是**首次**收藏时刻
 * （管「添加时间」排序），合并时取 min，于是「删了又加回来」会被对端那份旧时间拉回
 * 首次时刻，判据重新变成「删除晚于首次收藏」→ 生效 → 歌又被删掉，且删除继续推给对端。
 * 8.6.571 就是这么把「重新收藏」做死的：一首歌删过一次就再也加不回来。
 *
 * 所以 [addedAt] 单独一张表，与墓碑一样按 **max** 合并 —— 两种事件都是「取最晚的那次」，
 * 判据才自洽。它只在「有墓碑的 key」上才有意义，因此不需要全量保留（见调用方的裁剪）。
 *
 * 比较的都是**同一台设备上记录的两个时刻**，不受跨设备时钟偏移影响。
 */
internal data class FavoriteMergeDecision(
    /** 合并后的最终收藏（未按收藏时间排序）。 */
    val keys: List<String>,
    /**
     * 需要回推：远端缺少本地的某些收藏，或本地新产生了远端不知道的墓碑。
     * 不回推的话远端会一直是残缺 / 复活的状态。
     */
    val needPush: Boolean,
    /** 采用了「以远端为准」的抢救分支（本地疑似数据丢失）。 */
    val adoptedRemoteWholesale: Boolean,
    val localOnlyCount: Int,
    val remoteOnlyCount: Int,
    /** 本次合并后应当保留的墓碑（两侧并集，已剔除「删了又加回来」的失效项）。 */
    val tombstones: List<FavoriteTombstone>,
    /**
     * 本次合并后应当保留的「最后添加时刻」（两侧 max 并集）。
     *
     * 只保留**还有墓碑的 key** —— 没有墓碑时它不参与任何判断，留着只是让同步包变大。
     * 但「墓碑已失效」的 key 必须继续保留一轮：对端手里可能还攥着旧墓碑，
     * 要靠这份时间把它判成失效，否则下一轮又会被删回来（两端乒乓）。
     */
    val addedAt: Map<String, Long>,
)

/**
 * 收藏合并的唯一入口。
 *
 * @param favoriteTimes 合并后的收藏时间表（key → 首次收藏时刻），**只用于排序**，不参与墓碑判据。
 * @param localTombstones 本地墓碑（key → 删除时刻）
 * @param remoteTombstones 远端墓碑
 * @param localAddedAt 本地「最后添加时刻」（key → 添加时刻），只对墓碑生效性有用
 * @param remoteAddedAt 远端「最后添加时刻」
 * @param remoteKeysForPush 用于判断「要不要回推」的远端清单，默认同 [remoteKeys]。
 *   WebDAV 一台设备一个文件，本机只写得了自己那份 —— 别的设备的文件里还留着已删的
 *   歌，本机推一百次也改不掉。所以调用方应传「本机可写的那些文件」的并集，
 *   否则「远端仍列着已删项」会永远成立，每轮都空推一次全量同步包。
 */
internal fun resolveFavoriteMerge(
    localKeys: List<String>,
    remoteKeys: List<String>,
    localUpdatedAt: Long,
    remoteUpdatedAt: Long,
    favoriteTimes: Map<String, Long>,
    localTombstones: Map<String, Long> = emptyMap(),
    remoteTombstones: Map<String, Long> = emptyMap(),
    localAddedAt: Map<String, Long> = emptyMap(),
    remoteAddedAt: Map<String, Long> = emptyMap(),
    remoteKeysForPush: List<String> = remoteKeys,
): FavoriteMergeDecision {
    // ── 1. 两侧墓碑 / 添加时刻各取并集：同一首取更晚的那次（后发生的覆盖先发生的） ──
    //
    // 8.6.571 的脏墓碑（判据拿首次收藏时刻当「最后添加」，把「删了又加回来」判成删除
    // 仍生效）在本地侧靠墓碑文件 v1→v2 换名清掉；但脏墓碑会经同步传播到对端并落进
    // 对端的 v2 文件，所以合并逻辑里还必须再挡一次 —— 见下面第 2 步的「无 addedAt 且
    // 仍在列表里 → 墓碑失效」。曾试过「d 有内容而 a 全空就整份丢弃」，但那会误伤
    // 对端从未「重新收藏」过的合法墓碑（它的 a 本来就是空的），故不用。
    val mergedTombstones = maxMerge(localTombstones, remoteTombstones)
    val mergedAddedAt = maxMerge(localAddedAt, remoteAddedAt)

    // ── 2. 判定哪些墓碑生效 ──
    // 生效 = 删除时刻晚于该 key 最后一次被添加的时刻。缺添加记录时按 0 处理（视为
    // 远古添加），这样升级前留下的墓碑仍然有效 —— 不能因为缺新字段就把历史删除全作废。
    //
    // ⚠️ 8.6.575 回退：8.6.574 曾在这里把「无 addedAt 且远端列表还有该 key」判成脏墓碑，
    // 那是错的。record() 记删除时本来就不写 added（added 只在「删了又加回来」时才写），
    // 所以正常删除的墓碑都没有 addedAt；而删除后对端列表里当然还留着那首，直到本机
    // 把新列表推上去。按这个判据会把正常删除全部作废，表现为「删掉的歌一直被同步回来」。
    // 真正的脏墓碑问题已由 v1→v2 换名解决（见 MusicFavorites.tombstones）。
    val activeTombstones = mergedTombstones.filter { (key, deletedAt) ->
        deletedAt > (mergedAddedAt[key] ?: 0L)
    }
    val deletedKeys = activeTombstones.keys

    val effectiveLocal = localKeys.filter { it !in deletedKeys }
    val effectiveRemote = remoteKeys.filter { it !in deletedKeys }

    // ── 3. 剩余清单按包含关系合并 ──
    val remoteIsNewer = remoteUpdatedAt > localUpdatedAt
    val localIsNewer = localUpdatedAt > remoteUpdatedAt
    val remoteSet = effectiveRemote.toHashSet()
    val localSet = effectiveLocal.toHashSet()
    val localOnly = effectiveLocal.filter { it !in remoteSet }
    val remoteOnly = effectiveRemote.filter { it !in localSet }

    // 本地是远端的真子集且明显残缺（疑似数据丢失 / 未加载完）→ 以远端为准恢复本地。
    // 本地有生效墓碑时不算残缺：那是用户主动删剩的，不是丢了。
    val localLooksLost = localOnly.isEmpty() && activeTombstones.isEmpty() &&
        (effectiveLocal.isEmpty() || effectiveLocal.size * 2 < effectiveRemote.size)

    val baseKeys = when {
        localOnly.isEmpty() && remoteOnly.isEmpty() ->
            // 两侧完全一致：保留时间较新一侧的顺序即可
            if (remoteIsNewer) effectiveRemote else effectiveLocal

        localIsNewer && localLooksLost -> effectiveRemote

        // 其余一切情况取并集：宁可多留，不可误删
        else -> (effectiveLocal + remoteOnly).distinct()
    }

    // ── 4. 收尾：并集可能把墓碑删掉的 key 又带回来，最后再筛一遍 ──
    val finalKeys = baseKeys.filter { it !in deletedKeys }

    // 远端缺少本地独有项 → 要回推；本地有远端不知道的生效墓碑 → 也要回推（否则删除传不出去）
    val localTombstoneUnknownToRemote = activeTombstones.keys.any { it !in remoteTombstones }
    // 本机写得着的那几份文件里还列着已删的 key → 也要回推，否则那份文件永远带着那首
    // （远端有墓碑却仍列着它，说明它自己没把墓碑应用到列表上，只能由本机推一份干净的过去）
    //
    // ⚠️ 8.6.576：这里必须用 remoteKeysForPush（本机可写文件），不能用 remoteKeys（全设备并集）。
    // 用全并集会形成一个死循环：别的设备文件里留着已删的歌 → 判 needPush=true → 本机推自己
    // 那份 → 下一轮那份又并回 remoteKeys → 仍然 true。本机永远改不掉别人的文件，
    // 于是每 13 秒空推一次整包（实测手机端日志每轮「需推送=true」，云端明细从没变过）。
    val remoteStillListsDeleted = remoteKeysForPush.any { it in deletedKeys }
    val needPush = localOnly.isNotEmpty() || localTombstoneUnknownToRemote || remoteStillListsDeleted

    return FavoriteMergeDecision(
        keys = finalKeys,
        needPush = needPush,
        adoptedRemoteWholesale = localIsNewer && localLooksLost,
        localOnlyCount = localOnly.size,
        remoteOnlyCount = remoteOnly.size,
        tombstones = activeTombstones.map { (key, at) -> FavoriteTombstone(key = key, deletedAt = at) },
        // 只留有墓碑的 key：失效墓碑的添加时刻也要留（见 addedAt 注释），没墓碑的丢掉
        addedAt = mergedAddedAt.filterKeys { it in mergedTombstones },
    )
}

/** 两张表按 key 取并集，同一 key 取更晚的时刻。 */
private fun maxMerge(a: Map<String, Long>, b: Map<String, Long>): Map<String, Long> {
    if (b.isEmpty()) return a
    if (a.isEmpty()) return b
    val merged = HashMap<String, Long>(a.size + b.size)
    merged.putAll(a)
    b.forEach { (key, at) ->
        val existed = merged[key]
        merged[key] = if (existed == null) at else maxOf(existed, at)
    }
    return merged
}

/** 收藏墓碑：某台设备在 [deletedAt] 时刻取消了 [key] 的收藏。 */
internal data class FavoriteTombstone(
    val key: String,
    val deletedAt: Long,
)

/**
 * 墓碑保留期：超过这个时长且两侧都已确认删除的墓碑可以丢弃。
 *
 * 太短会复活（离线设备太久没同步，回来时看不到墓碑又把歌并回来）；
 * 太长会让同步包无限增长。90 天覆盖绝大多数「设备放着没用」的场景。
 */
internal const val FAVORITE_TOMBSTONE_TTL_MILLIS = 90L * 24 * 60 * 60 * 1000

/**
 * 裁掉过期墓碑。只在**写入 / 打包路径**调用。
 *
 * 合并路径不裁：合并要看到全量墓碑才能判对，提前裁会让删除信息丢失。
 */
internal fun pruneFavoriteTombstones(
    tombstones: Map<String, Long>,
    now: Long,
    ttl: Long = FAVORITE_TOMBSTONE_TTL_MILLIS,
): Map<String, Long> {
    if (now <= 0L) return tombstones
    return tombstones.filterValues { at -> at > 0L && now - at < ttl }
}
