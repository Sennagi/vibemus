package com.sennagiapp.mgaide.data.sync

internal sealed interface FmMerge {
    data object Keep : FmMerge
    data object Clear : FmMerge
    data class Apply(
        val indices: List<Int>, val remoteWins: Boolean,
        val recoveredPartialLocal: Boolean, val remoteCount: Int, val updatedAt: Long,
    ) : FmMerge
}

internal fun resolveFmFavorites(
    local: List<Int>, remoteIndices: List<Int>?, legacyIndices: List<Int>?,
    localTime: Long, remoteTime: Long, now: Long, protectPartialLocal: Boolean,
): FmMerge {
    val remoteWins = remoteTime > localTime
    val remote = (remoteIndices ?: legacyIndices)?.distinct()
        ?: return if (remoteWins) FmMerge.Clear else FmMerge.Keep
    if (remoteWins && remoteTime > 0 && remote.isEmpty()) return FmMerge.Clear
    val localWins = localTime > remoteTime
    val recover = protectPartialLocal && localWins && remote.isNotEmpty() &&
        (local.isEmpty() || local.size * 2 < remote.size)
    val indices = when {
        remoteWins || recover -> remote
        localWins -> local
        else -> (local + remote).distinct()
    }
    if (indices == local && remoteTime <= 0) return FmMerge.Keep
    val updatedAt = if (indices != remote || remoteTime <= 0) maxOf(now, localTime, remoteTime) else remoteTime
    return FmMerge.Apply(indices, remoteWins, recover, remote.size, updatedAt)
}
