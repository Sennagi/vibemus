package com.sennagiapp.mgaide.data.sync

import com.sennagiapp.mgaide.data.local.AppJson
import java.io.File

/**
 * 收藏墓碑的本地存储（key → 删除时刻，外加 key → 最后添加时刻）。
 *
 * ## 为什么单独一个文件
 *
 * 墓碑有**独立的状态**（一份 key→时间 的映射）、**独立的数据来源**（落盘文件）、
 * **独立的生命周期**（用户取消收藏时写入，同步打包时读取），三者都不属于
 * `MusicFavorites` 的收藏列表本体。按判据 F 建独立文件，不往收藏类里塞。
 *
 * ## 为什么还要存「最后添加时刻」
 *
 * 判据是 `deletedAt > addedAt`，两个时刻必须来自**同一类事件**（都是「用户最后动了这首歌」），
 * 才能对称比较。`favoriteTimes` 存的是首次收藏时刻、合并时取 min，拿它比会把「删了又加回来」
 * 判成「删除仍生效」，歌就再也加不回来了（8.6.571 的事故）。
 *
 * 所以这里存两张表，都按 **max** 合并：
 * - `deleted`：key → 最后一次取消收藏时刻
 * - `added`：key → 最后一次收藏时刻（只对**有墓碑的 key**保留，其余不记）
 *
 * 两张表同文件落盘：它们只有一起读才有意义，分两个文件只会多一次 IO 和一次不一致风险。
 *
 * ## 写时机
 *
 * 「取消收藏」「重新收藏」「同步合并后确认」三处。**不做定期清理**：过期裁剪发生在
 * 打包路径（[pruneFavoriteTombstones]），因为裁剪需要 `now`，而合并路径必须看到全量
 * 墓碑才能判对。
 */
internal class FavoriteTombstoneStore(
    private val file: File,
    private val gson: com.google.gson.Gson = AppJson.gson,
) {
    /** 落盘格式：`{"deleted":{...},"added":{...}}`。老版本写的是裸 `{key:ts}`，读侧兼容。 */
    private data class Snapshot(
        val deleted: Map<String, Long>? = null,
        val added: Map<String, Long>? = null,
    )

    private var cached: Snapshot? = null

    private fun snapshot(): Snapshot {
        cached?.let { return it }
        val loaded = runCatching {
            if (!file.isFile) return@runCatching Snapshot()
            val text = file.readText()
            // 先按新格式读；解析出来两个字段都空，再按老格式（裸 map）读一次。
            val parsed = gson.fromJson(text, Snapshot::class.java)
            if (parsed != null && (parsed.deleted != null || parsed.added != null)) {
                parsed
            } else {
                val type = object : com.google.gson.reflect.TypeToken<Map<String, Long>>() {}.type
                val legacy: Map<String, Long>? = gson.fromJson(text, type)
                Snapshot(deleted = legacy.orEmpty())
            }
        }.getOrDefault(Snapshot())
        val clean = Snapshot(
            deleted = loaded.deleted.orEmpty().filterValues { it > 0L },
            added = loaded.added.orEmpty().filterValues { it > 0L },
        )
        cached = clean
        return clean
    }

    /** 读取全部墓碑；文件不存在或损坏时返回空表（不让坏文件阻断同步）。 */
    fun load(): Map<String, Long> = snapshot().deleted.orEmpty()

    /** 读取「最后添加时刻」表（只含被删过的 key）。 */
    fun loadAddedAt(): Map<String, Long> = snapshot().added.orEmpty()

    /**
     * 记录一次删除。
     *
     * 同一首重复删除时取**较晚**时刻 —— 最后一次删除才是有效的删除意图。
     */
    fun record(key: String, deletedAt: Long) {
        if (key.isBlank() || deletedAt <= 0L) return
        val cur = snapshot()
        val deleted = cur.deleted.orEmpty().toMutableMap()
        val existed = deleted[key]
        deleted[key] = if (existed == null) deletedAt else maxOf(existed, deletedAt)
        write(Snapshot(deleted = deleted, added = cur.added))
    }

    /** 批量记录（同步合并后一次性写回，避免逐条刷盘）。 */
    fun recordAll(tombstones: Map<String, Long>) {
        if (tombstones.isEmpty()) return
        val cur = snapshot()
        val deleted = cur.deleted.orEmpty().toMutableMap()
        tombstones.forEach { (key, at) ->
            if (key.isBlank() || at <= 0L) return@forEach
            val existed = deleted[key]
            deleted[key] = if (existed == null) at else maxOf(existed, at)
        }
        write(Snapshot(deleted = deleted, added = cur.added))
    }

    /**
     * 记录一次收藏（「删了又加回来」的唯一证据）。
     *
     * 同时把墓碑**清掉**：用户明确加了回来，那条删除意图已经作废。留着一个必然失效的墓碑
     * 只会让同步包越滚越大，还会让对端在缺 `addedAt` 时误判成删除。
     */
    fun recordAdded(key: String, addedAt: Long) {
        if (key.isBlank() || addedAt <= 0L) return
        val cur = snapshot()
        val deleted = cur.deleted.orEmpty().toMutableMap()
        val added = cur.added.orEmpty().toMutableMap()
        // 只有「确实删过」或「已有添加记录」的 key 才需要留痕，其余不记（表不膨胀）
        if (deleted.remove(key) == null && added[key] == null) return
        val existed = added[key]
        added[key] = if (existed == null) addedAt else maxOf(existed, addedAt)
        write(Snapshot(deleted = deleted, added = added))
    }

    /** 忘掉某首的删除痕迹（重新收藏且原本没有墓碑时无需调用，[recordAdded] 已覆盖）。 */
    fun forget(key: String) {
        if (key.isBlank()) return
        val cur = snapshot()
        val deleted = cur.deleted.orEmpty()
        val added = cur.added.orEmpty()
        if (key !in deleted && key !in added) return
        write(
            Snapshot(
                deleted = deleted - key,
                added = added - key,
            )
        )
    }

    /**
     * 用合并结果**整份替换**本地墓碑。
     *
     * 同步合并后调用：合并已经把两侧墓碑并好、剔除了失效项，直接落库最准确。
     * 注意这里不是 `recordAll` 的增量语义 —— 失效墓碑（删了又加回来）必须能被移除，
     * 否则它会一直生效把重新收藏的歌曲删掉。
     */
    fun replace(tombstones: Map<String, Long>, addedAt: Map<String, Long> = emptyMap()) {
        write(
            Snapshot(
                deleted = tombstones.filterValues { it > 0L },
                // 只留有墓碑的 key：合并结果里已经这样裁过，这里再兜一次
                added = addedAt.filterValues { it > 0L }.filterKeys { it in tombstones },
            )
        )
    }

    /** 裁掉过期墓碑并落盘，返回裁剪后的表。打包路径调用。 */
    fun prune(now: Long, ttl: Long = FAVORITE_TOMBSTONE_TTL_MILLIS): Map<String, Long> {
        val cur = snapshot()
        val pruned = pruneFavoriteTombstones(cur.deleted.orEmpty(), now, ttl)
        if (pruned.size != cur.deleted.orEmpty().size) {
            write(Snapshot(deleted = pruned, added = cur.added.orEmpty().filterKeys { it in pruned }))
        }
        return pruned
    }

    /** 打包用：裁掉过期墓碑后的「最后添加时刻」（只留有墓碑的 key）。 */
    fun pruneAddedAt(now: Long, ttl: Long = FAVORITE_TOMBSTONE_TTL_MILLIS): Map<String, Long> {
        val live = prune(now, ttl)
        return snapshot().added.orEmpty().filterKeys { it in live }
    }

    private fun write(next: Snapshot) {
        val deleted = next.deleted.orEmpty().filterValues { it > 0L }
        val added = next.added.orEmpty().filterValues { it > 0L }.filterKeys { it in deleted }
        cached = Snapshot(deleted = deleted, added = added)
        runCatching {
            if (deleted.isEmpty() && added.isEmpty()) {
                if (file.isFile) file.delete()
            } else {
                file.parentFile?.mkdirs()
                file.writeText(gson.toJson(Snapshot(deleted = deleted, added = added)))
            }
        }
    }
}
