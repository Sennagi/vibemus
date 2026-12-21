package com.sennagiapp.mgaide.viewmodel.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.sennagiapp.mgaide.data.model.MusicItem
import java.util.HashMap
import java.util.WeakHashMap

internal data class CachedMediaItems(
    val mediaItems: List<MediaItem>,
    val mediaIdToIndex: Map<String, Int>,
    /** 不带 #index 的 stableKey → 队列下标（同曲多条目取首个）。供精确 mediaId miss 时的兜底定位。 */
    val stableKeyToIndex: Map<String, Int> = emptyMap()
)

/**
 * 播放队列构建：把 [MusicItem] 列表映射成 Media3 [MediaItem] 队列。
 *
 * 本地播放器版：`MusicItem.url` 就是 MediaStore 的 content URI，直接作为播放源，
 * 不再经过「播放缓存 → CDN 解析」那一层。
 */
internal class PlaybackTimeline {

    private val mediaItemsCache = WeakHashMap<List<MusicItem>, CachedMediaItems>()

    private val mediaItemsCacheLock = Any()

    /** 队列内容变化（例如曲库重扫）后让已构建的 MediaItem 队列失效。 */
    fun invalidate(key: String) {
        synchronized(mediaItemsCacheLock) {
            val iterator = mediaItemsCache.entries.iterator()
            while (iterator.hasNext()) {
                if (iterator.next().key.any { it.stableKey() == key }) iterator.remove()
            }
        }
    }

    fun getOrBuildMediaItems(playlist: List<MusicItem>): CachedMediaItems {
        synchronized(mediaItemsCacheLock) {
            mediaItemsCache[playlist]?.let { return it }
        }

        val mediaItems = ArrayList<MediaItem>(playlist.size)
        val mediaIdToIndex = HashMap<String, Int>(playlist.size)
        val stableKeyToIndex = HashMap<String, Int>(playlist.size)
        var mediaIndex = 0

        for (index in playlist.indices) {
            val musicItem = playlist[index]
            val url = musicItem.url ?: continue

            val metadata = MediaMetadata.Builder()
                .setTitle(musicItem.title)
                .setArtist(musicItem.artist)
                .setAlbumTitle(musicItem.tag)
                .setArtworkUri(musicItem.cover?.let { Uri.parse(it) })
                .build()

            val mediaId = musicItem.stableKeyWithIndex(index)
            val mediaItem = MediaItem.Builder()
                .setUri(url)
                .setMediaMetadata(metadata)
                .setMediaId(mediaId)
                .build()

            mediaIdToIndex[mediaId] = mediaIndex
            if (!stableKeyToIndex.containsKey(musicItem.stableKey())) {
                stableKeyToIndex[musicItem.stableKey()] = mediaIndex
            }
            mediaItems.add(mediaItem)
            mediaIndex++
        }

        val built = CachedMediaItems(
            mediaItems = mediaItems,
            mediaIdToIndex = mediaIdToIndex,
            stableKeyToIndex = stableKeyToIndex,
        )
        synchronized(mediaItemsCacheLock) {
            mediaItemsCache[playlist] = built
        }
        return built
    }

    /**
     * 在已构建队列里定位 [item] 的起始下标。
     *
     * 三级查找：带 #index 的精确 mediaId → 不带 index 的 stableKey 兜底 → 同名同歌手。
     * 全部 miss 才回落 0 并打日志。
     */
    fun resolveStartIndex(
        cached: CachedMediaItems,
        item: MusicItem,
        playlist: List<MusicItem>,
    ): Int {
        val originalIndex = playlist.indexOf(item).takeIf { it >= 0 } ?: 0
        cached.mediaIdToIndex[item.stableKeyWithIndex(originalIndex)]?.let { return it }
        cached.stableKeyToIndex[item.stableKey()]?.let { return it }
        val fallback = cached.mediaItems.indexOfFirst { mediaItem ->
            mediaItem.mediaMetadata.title == item.title && mediaItem.mediaMetadata.artist == item.artist
        }
        if (fallback >= 0) return fallback
        android.util.Log.w(
            "MgaideTune",
            "resolveStartIndex miss: item=${item.title}/${item.stableKey()} playlistSize=${playlist.size} " +
                "queueSize=${cached.mediaItems.size} → 回落 0"
        )
        return 0
    }

    fun clear() {
        synchronized(mediaItemsCacheLock) { mediaItemsCache.clear() }
    }
}
