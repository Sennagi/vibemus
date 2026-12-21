package com.sennagiapp.mgaide.viewmodel.playback

import android.app.Application
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.sennagiapp.mgaide.data.local.SongCache
import com.sennagiapp.mgaide.data.model.MusicItem
import java.util.HashMap
import java.util.WeakHashMap
import kotlinx.coroutines.flow.StateFlow

internal data class CachedMediaItems(
    val mediaItems: List<MediaItem>,
    val mediaIdToIndex: Map<String, Int>,
    /** 不带 #index 的 stableKey → 队列下标（同曲多条目取首个）。供精确 mediaId miss 时的兜底定位。 */
    val stableKeyToIndex: Map<String, Int> = emptyMap()
)

internal class PlaybackTimeline(
    private val app: Application,
    private val coldSongs: StateFlow<Map<String, Long>>,
) {
    private val mediaItemsCache = WeakHashMap<List<MusicItem>, CachedMediaItems>()

    private val mediaItemsCacheLock = Any()

    /** 某首歌写入缓存后，使包含它的已构建 MediaItem 队列失效（下次播放改用本地文件 URI） */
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
        // 不带 #index 的 stableKey → 队列下标（同曲多条目时登记首个）。
        // 用途：playMusic/恢复进度里"带 index 的 mediaId 查不到"时的兜底定位 ——
        // 队列构建会跳过冷藏/url 为空的条目，队列下标与列表下标从此错位，
        // 只按"列表下标拼 mediaId"查找会静默 miss（调用处回落 0 = 从第一首播）。
        val stableKeyToIndex = HashMap<String, Int>(playlist.size)
        var mediaIndex = 0

        // Filter out cold-stored songs
        val now = System.currentTimeMillis()
        val coldStorage = coldSongs.value

        for (index in playlist.indices) {
            val musicItem = playlist[index]
            // Skip cold-stored songs
            if (musicItem.stableKey() in coldStorage) {
                val unlockTime = coldStorage[musicItem.stableKey()] ?: continue
                if (now < unlockTime) continue
            }

            val url = musicItem.url ?: continue

            // 已缓存的歌曲直接读本地音频文件，不再走云端在线
            val cachedAudio = SongCache.audioUri(app, musicItem.stableKey())
            // 网易云 outer/url 端点对播放器 UA 有风控（返回 JSON 而非音频，extractor 报
            // "could not read stream"）：在构建队列时用 OkHttp（浏览器 UA）自行解析出
            // 真实 CDN 直链（带 vuutv 签名，有效期数分钟），播放器直连 CDN。
            val playUri = cachedAudio ?: Uri.parse(url)

            val metadata = MediaMetadata.Builder()
                .setTitle(musicItem.title)
                .setArtist(musicItem.artist)
                .setArtworkUri(if (musicItem.cover != null) Uri.parse(musicItem.cover) else null)
                .build()

            val mediaId = musicItem.stableKeyWithIndex(index)
            val mediaItem = MediaItem.Builder()
                .setUri(playUri)
                .setMediaMetadata(metadata)
                .setMediaId(mediaId)
                .build()

            mediaIdToIndex[mediaId] = mediaIndex
            // 同曲多条目只登记首个：playMusic 的兜底查找只需要"任一可播位置"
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
     * 三级查找：带 #index 的精确 mediaId → 不带 index 的 stableKey 兜底 → 列表下标换算校验。
     * 全部 miss 才回落 0 并打日志（静默回落 0 = 用户点第 N 首却从第一首播，正是
     * "专辑详情页有概率播到别首歌"的出口：队列构建会跳过冷藏/url 为空的条目，
     * 队列下标与列表下标从此错位，纯下标拼接的 mediaId 必然查不到）。
     */
    fun resolveStartIndex(
        cached: CachedMediaItems,
        item: MusicItem,
        playlist: List<MusicItem>,
    ): Int {
        val originalIndex = playlist.indexOf(item).takeIf { it >= 0 } ?: 0
        cached.mediaIdToIndex[item.stableKeyWithIndex(originalIndex)]?.let { return it }
        cached.stableKeyToIndex[item.stableKey()]?.let { return it }
        // 同名同歌手兜底（与 sameSongAs 的身份口径一致）：富化/换链导致 stableKey 变化时仍能对上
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
