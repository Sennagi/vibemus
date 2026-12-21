package com.sennagiapp.mgaide.data.xiamen

import com.sennagiapp.mgaide.data.model.XiamenMarkDelete
import com.sennagiapp.mgaide.data.model.XiamenMarkedStore
import com.sennagiapp.mgaide.data.model.XiamenMarksStore

internal fun pruneXiamenDeletesAgainstMarks(
    marks: List<XiamenMarkedStore>,
    deletes: List<XiamenMarkDelete>
): List<XiamenMarkDelete> {
    if (deletes.isEmpty()) return deletes
    if (marks.isEmpty()) return deletes
    val markUpdatedAtById = marks
        .asSequence()
        .mapNotNull { it.shopId.trim().takeIf(String::isNotBlank)?.let { id -> id to it.updatedAt } }
        .toMap()
    val kept = deletes.filter { del ->
        val id = del.key.trim()
        if (id.isBlank()) return@filter false
        val markUpdatedAt = markUpdatedAtById[id]
        markUpdatedAt == null || markUpdatedAt <= del.deletedAt
    }
    return XiamenMarksStore.mergeDeletes(emptyList(), kept)
}

internal fun mergeXiamenMarkIds(
    local: List<XiamenMarkedStore>,
    remoteIds: List<String>,
    remoteUpdatedAt: Long
): List<XiamenMarkedStore> {
    val map = local.associateBy { it.shopId }.toMutableMap()
    val appliedUpdatedAt = remoteUpdatedAt.takeIf { it > 0L } ?: System.currentTimeMillis()
    for (raw in remoteIds) {
        val id = raw.trim()
        if (id.isBlank()) continue
        val current = map[id]
        if (current == null) {
            map[id] = XiamenMarkedStore(
                shopId = id,
                favorite = false,
                checkedIn = true,
                updatedAt = appliedUpdatedAt
            )
        } else {
            map[id] = current.copy(updatedAt = maxOf(current.updatedAt, appliedUpdatedAt), checkedIn = true)
        }
    }
    return map.values.sortedByDescending { it.updatedAt }
}

internal fun shouldApplyXiamenMarks(
    localMarks: List<XiamenMarkedStore>,
    remoteIds: List<String>?,
    remoteKeys: List<String>?,
    remoteMarks: List<XiamenMarkedStore>?,
    remoteUpdatedAt: Long,
    localUpdatedAt: Long
): Boolean {
    val remoteIdList = remoteIds ?: remoteKeys
    val remoteHasData =
        remoteUpdatedAt > 0L ||
            remoteMarks?.isNotEmpty() == true ||
            remoteIdList?.isNotEmpty() == true
    if (!remoteHasData) return false
    if (remoteUpdatedAt > localUpdatedAt) return true
    if (localUpdatedAt == 0L) return true
    if (remoteMarks != null) {
        val localById = localMarks
            .asSequence()
            .mapNotNull { it.shopId.trim().takeIf(String::isNotBlank)?.let { id -> id to it } }
            .toMap()
        for (remote in remoteMarks) {
            val id = remote.shopId.trim()
            if (id.isBlank()) continue
            val local = localById[id] ?: return true
            if (local.favorite != remote.favorite || local.checkedIn != remote.checkedIn) return true
        }
        return false
    }
    if (!remoteIdList.isNullOrEmpty()) {
        val localIds = localMarks
            .asSequence()
            .mapNotNull { it.shopId.trim().takeIf(String::isNotBlank) }
            .toSet()
        if (localIds.isEmpty()) return true
        return remoteIdList.any { it.trim().isNotBlank() && it.trim() !in localIds }
    }
    return false
}

internal fun mergeXiamenMarks(local: List<XiamenMarkedStore>, remote: List<XiamenMarkedStore>): List<XiamenMarkedStore> {
    val map = local
        .asSequence()
        .filter { it.shopId.trim().isNotBlank() }
        .associateBy { it.shopId.trim() }
        .toMutableMap()
    for (r in remote) {
        val id = r.shopId.trim()
        if (id.isBlank()) continue
        val l = map[id]
        if (l == null) {
            map[id] = r.copy(shopId = id)
            continue
        }
        map[id] = XiamenMarkedStore(
            shopId = id,
            favorite = l.favorite || r.favorite,
            checkedIn = l.checkedIn || r.checkedIn,
            updatedAt = maxOf(l.updatedAt, r.updatedAt)
        )
    }
    return map.values.sortedByDescending { it.updatedAt }
}
