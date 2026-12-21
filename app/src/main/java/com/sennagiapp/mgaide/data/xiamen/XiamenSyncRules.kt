package com.sennagiapp.mgaide.data.xiamen

import com.sennagiapp.mgaide.data.model.XiamenMarkDelete
import com.sennagiapp.mgaide.data.model.XiamenMarkedStore
import com.sennagiapp.mgaide.data.model.XiamenMarksStore

internal data class XiamenMarkTimes(val marksAt: Long, val deletesAt: Long)

internal data class XiamenMarkSnapshot(
    val marks: List<XiamenMarkedStore>,
    val deletes: List<XiamenMarkDelete>,
)

/** A missing section, an explicitly empty section, and a timestamped clear have different wire semantics. */
internal data class RemoteXiamenMarks(
    val ids: List<String>?,
    val keys: List<String>?,
    val marks: List<XiamenMarkedStore>?,
    val deletes: List<XiamenMarkDelete>?,
    val updatedAt: Long,
    val deletesUpdatedAt: Long,
) {
    val hasSection get() = ids != null || keys != null || marks != null || deletes != null

    fun normalized(index: XiamenStoreIndex?): RemoteXiamenMarks = if (index == null) this else copy(
        ids = ids?.let(index::normalizeIds),
        keys = keys?.let(index::normalizeIds),
        marks = marks?.let(index::normalizeMarks),
        deletes = deletes?.let(index::normalizeDeletes),
    )

    fun withoutUndatedEmptyLists() = copy(
        ids = ids?.takeIf { it.isNotEmpty() || updatedAt > 0L },
        keys = keys?.takeIf { it.isNotEmpty() || updatedAt > 0L },
        marks = marks?.takeIf { it.isNotEmpty() || updatedAt > 0L },
        deletes = deletes?.takeIf { it.isNotEmpty() || deletesUpdatedAt > 0L },
    )
}

/** Null lists leave the corresponding file untouched. */
internal data class XiamenMarkChanges(
    val marks: List<XiamenMarkedStore>? = null,
    val deletes: List<XiamenMarkDelete>? = null,
    val marksAt: Long? = null,
    val deletesAt: Long? = null,
    // Cloud and LAN historically override only the primary file's mtime after a normal store write.
    val primaryMarksAt: Long? = null,
)

internal enum class XiamenSyncBackend { CLOUD, LAN, WEBDAV }

private fun mergeRemoteDeletes(
    local: List<XiamenMarkDelete>,
    remote: List<XiamenMarkDelete>,
    replace: Boolean,
): List<XiamenMarkDelete> {
    val latest = XiamenMarksStore.mergeDeletes(emptyList(), remote)
    return if (replace) latest else XiamenMarksStore.mergeDeletes(local, latest)
}

private fun mergeRemoteMarks(
    local: List<XiamenMarkedStore>,
    remote: RemoteXiamenMarks,
    localAt: Long,
    useFullMarksFirst: Boolean,
): List<XiamenMarkedStore> {
    val full = remote.marks
    val ids = remote.ids ?: remote.keys
    return when {
        full != null && (useFullMarksFirst || ids == null) ->
            if (full.isEmpty() && remote.updatedAt > localAt) emptyList() else mergeXiamenMarks(local, full)
        ids != null -> mergeXiamenMarkIds(local, ids, remote.updatedAt)
        else -> local
    }
}

internal fun mergeSyncedXiamenMarks(
    backend: XiamenSyncBackend,
    local: XiamenMarkSnapshot,
    localAt: Long,
    localDeletesAt: Long,
    incoming: RemoteXiamenMarks,
    now: Long,
    index: XiamenStoreIndex? = null,
): XiamenMarkChanges {
    if (backend == XiamenSyncBackend.WEBDAV) {
        val remote = incoming.normalized(index)
        if (!remote.hasSection) return XiamenMarkChanges()
        val deletes = remote.deletes?.let { mergeRemoteDeletes(local.deletes, it, remote.deletesUpdatedAt > localDeletesAt) }
            ?: local.deletes
        val merged = mergeRemoteMarks(local.marks, remote, localAt, useFullMarksFirst = true)
        val pruned = pruneXiamenDeletesAgainstMarks(merged, index?.normalizeDeletes(deletes) ?: deletes)
        val afterDeletes = XiamenMarksStore.applyDeletes(merged, pruned)
        val final = index?.normalizeMarks(afterDeletes) ?: afterDeletes
        val changedDeletes = pruned.takeIf { it != local.deletes }
        return XiamenMarkChanges(
            marks = final.takeIf { it != local.marks },
            deletes = changedDeletes,
            marksAt = maxOf(localAt, remote.updatedAt, final.maxOfOrNull { it.updatedAt } ?: 0L, if (changedDeletes != null) now else 0L),
            deletesAt = maxOf(now, remote.deletesUpdatedAt),
        )
    }

    val lan = backend == XiamenSyncBackend.LAN
    val remote = if (lan) incoming.withoutUndatedEmptyLists() else incoming
    if (!remote.hasSection) return XiamenMarkChanges()
    val applyMarks = shouldApplyXiamenMarks(local.marks, remote.ids, remote.keys, remote.marks, remote.updatedAt, localAt)
    val newerDeletes = remote.deletesUpdatedAt > localDeletesAt
    val applyDeletes = remote.deletes != null && (newerDeletes || (localDeletesAt == 0L && remote.deletes.isNotEmpty()))
    if (!lan && !applyMarks && !applyDeletes) return XiamenMarkChanges()

    val deletes = remote.deletes?.takeIf { !lan || applyDeletes }?.let { mergeRemoteDeletes(local.deletes, it, newerDeletes) }
    val merged = mergeRemoteMarks(local.marks, remote, localAt, useFullMarksFirst = false)
    val final = XiamenMarksStore.applyDeletes(merged, deletes ?: local.deletes)
    val saveMarks = applyMarks || applyDeletes || final != local.marks
    val primaryStamp = when {
        lan && final != local.marks -> maxOf(now, localAt, remote.updatedAt)
        remote.updatedAt > 0L -> remote.updatedAt
        lan -> localAt
        else -> 0L
    }
    return XiamenMarkChanges(
        marks = final.takeIf { saveMarks },
        deletes = deletes,
        deletesAt = remote.deletesUpdatedAt.takeIf { it > 0L } ?: now,
        primaryMarksAt = primaryStamp.takeIf { it > 0L },
    )
}

internal fun restoreXiamenMarks(remote: RemoteXiamenMarks, index: XiamenStoreIndex?, now: Long): XiamenMarkChanges {
    if (!remote.hasSection) return XiamenMarkChanges()
    val stamp = remote.updatedAt.takeIf { it > 0L } ?: now
    val deletesStamp = remote.deletesUpdatedAt.takeIf { it > 0L } ?: now
    val base = remote.marks?.let { index?.normalizeMarks(it) ?: it }
        ?: (remote.ids ?: remote.keys)?.let { mergeXiamenMarkIds(emptyList(), index?.normalizeIds(it) ?: it, stamp) }
    val normalizedDeletes = XiamenMarksStore.mergeDeletes(emptyList(), remote.deletes.orEmpty())
    val deletes = index?.normalizeDeletes(normalizedDeletes) ?: normalizedDeletes
    val pruned = base?.let { pruneXiamenDeletesAgainstMarks(it, deletes) } ?: deletes
    val final = base?.let { XiamenMarksStore.applyDeletes(it, pruned) }
    return XiamenMarkChanges(
        marks = final?.let { index?.normalizeMarks(it) ?: it },
        deletes = pruned,
        marksAt = stamp,
        deletesAt = deletesStamp,
        primaryMarksAt = stamp,
    )
}
