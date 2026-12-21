package com.sennagiapp.mgaide.data.library

import com.sennagiapp.mgaide.data.model.AlbumData
import com.sennagiapp.mgaide.data.model.MusicItem
import java.util.HashMap

private fun musicIncrementalKeys(item: MusicItem): List<String> = buildList {
    item.index?.let { add("i:$it") }
    add("k:${item.stableKey()}")
    val title = item.title?.trim().orEmpty()
    if (title.isNotEmpty()) add("t:$title\u0000${item.artist?.trim().orEmpty()}")
}

internal fun incrementalMusicList(old: List<MusicItem>, fresh: List<MusicItem>): List<MusicItem> {
    if (old.isEmpty() || fresh.isEmpty()) return fresh
    val oldByKey = HashMap<String, MusicItem>(old.size * 2)
    for (item in old) for (key in musicIncrementalKeys(item)) oldByKey[key] = item
    val merged = ArrayList<MusicItem>(fresh.size)
    for (item in fresh) {
        val prev = musicIncrementalKeys(item).firstNotNullOfOrNull { oldByKey[it] }
        merged.add(if (prev != null && prev == item) prev else item)
    }
    if (merged.size == old.size && merged.indices.all { merged[it] === old[it] }) return old
    return merged
}

internal fun incrementalAlbumList(old: List<AlbumData>, fresh: List<AlbumData>): List<AlbumData> {
    if (old.isEmpty() || fresh.isEmpty()) return fresh
    val oldByKey = HashMap<String, AlbumData>(old.size * 2)
    for (album in old) {
        oldByKey["t:${album.title.trim()}"] = album
        oldByKey["c:${album.cover.trim()}"] = album
    }
    val merged = ArrayList<AlbumData>(fresh.size)
    for (album in fresh) {
        val prev = oldByKey["t:${album.title.trim()}"] ?: oldByKey["c:${album.cover.trim()}"]
        merged.add(if (prev != null && prev == album) prev else album)
    }
    if (merged.size == old.size && merged.indices.all { merged[it] === old[it] }) return old
    return merged
}
