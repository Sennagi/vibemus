package com.sennagiapp.mgaide.webcard

internal object WebCardSyncMerger {
    data class Result(
        val local: List<WebCardStore.SyncedStyle>,
        val remote: List<WebCardStore.SyncedStyle>,
        val merged: List<WebCardStore.SyncedStyle>
    )

    fun merge(
        local: List<WebCardStore.SyncedStyle>,
        remote: List<WebCardStore.SyncedStyle>
    ): Result {
        val localNormalized = normalize(local)
        val remoteNormalized = normalize(remote)
        val mergedByKey = localNormalized.associateBy(::uniqueKey).toMutableMap()

        for ((key, remoteEntry) in remoteNormalized.associateBy(::uniqueKey)) {
            val localEntry = mergedByKey[key]
            mergedByKey[key] = if (localEntry == null) {
                remoteEntry
            } else {
                WebCardStore.SyncedStyle(
                    style = remoteEntry.style,
                    id = remoteEntry.id ?: localEntry.id,
                    manifestUrl = remoteEntry.manifestUrl ?: localEntry.manifestUrl,
                    manifestJson = remoteEntry.manifestJson ?: localEntry.manifestJson
                )
            }
        }

        return Result(localNormalized, remoteNormalized, mergedByKey.values.toList())
    }

    private fun normalize(entries: List<WebCardStore.SyncedStyle>): List<WebCardStore.SyncedStyle> =
        entries
            .asSequence()
            .filter { it.style > 0 && it.style != 4 }
            .map { entry ->
                entry.copy(
                    id = entry.id.cleanOrNull(),
                    manifestUrl = entry.manifestUrl.cleanOrNull(),
                    manifestJson = entry.manifestJson.cleanOrNull()
                )
            }
            .distinctBy(::uniqueKey)
            .toList()

    private fun uniqueKey(entry: WebCardStore.SyncedStyle): String =
        if (entry.style == 3 && !entry.id.isNullOrBlank()) "id:${entry.id}" else "style:${entry.style}"

    private fun String?.cleanOrNull(): String? = this?.trim()?.takeIf(String::isNotBlank)
}
