package com.sennagiapp.mgaide.data.local

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.sennagiapp.mgaide.data.model.MusicItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * 本地曲库：扫描设备上的音频文件（MediaStore.Audio），映射为 [MusicItem]。
 *
 * 设计口径（2026-12-21 「掏空做成本地播放器」）：
 * - **复用 [MusicItem]**，不新建模型。`url` 字段承载 `content://media/...` URI，
 *   播放器、UI、小组件、歌词、历史全部照旧消费 MusicItem，一行 UI 代码都不用改。
 * - 封面用 `MediaStore.Audio.Albums` 的 album URI（`content://media/external/audio/albumart/<albumId>`），
 *   Coil 可以直接加载 content URI，不需要自己解码内嵌图片。
 * - 歌词：优先同目录同名 `.lrc` / `.ttml` 文件（通过 MediaStore 的 DATA 列拿到路径，
 *   Android 11+ 仍允许读同目录文件；读不到就为 null，播放页走内嵌歌词/无歌词态）。
 * - 扫描在 [AppDispatchers.BackgroundIo] 上跑，结果通过 [library] 流发布。
 */
object LocalMusicLibrary {

    private val _library = MutableStateFlow<List<MusicItem>>(emptyList())
    val library: StateFlow<List<MusicItem>> = _library.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError.asStateFlow()

    /** 扫描完成过至少一次（用于区分「还没扫」和「扫完是空的」）。 */
    private val _loadedOnce = MutableStateFlow(false)
    val loadedOnce: StateFlow<Boolean> = _loadedOnce.asStateFlow()

    @Volatile
    private var lastScanAt: Long = 0L

    /**
     * 扫描设备上的全部音乐。
     *
     * @param force 为 false 且距上次成功扫描不足 [MIN_RESCAN_INTERVAL_MS] 时直接返回。
     */
    suspend fun scan(context: Context, force: Boolean = false) {
        if (!force && System.currentTimeMillis() - lastScanAt < MIN_RESCAN_INTERVAL_MS) return
        if (_scanning.value) return
        _scanning.value = true
        _scanError.value = null
        try {
            val items = withContext(AppDispatchers.BackgroundIo) { queryAudio(context) }
            android.util.Log.i("VibeMusScan", "scan done: ${items.size} items, permission=${context.checkSelfPermission(android.Manifest.permission.READ_MEDIA_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED}")
            _library.value = items
            lastScanAt = System.currentTimeMillis()
            _loadedOnce.value = true
        } catch (e: Exception) {
            android.util.Log.e("VibeMusScan", "scan failed", e)
            _scanError.value = e.message ?: e.javaClass.simpleName
        } finally {
            _scanning.value = false
        }
    }

    /** 按 stableKey 查找；找不到返回 null。 */
    fun find(key: String): MusicItem? = _library.value.firstOrNull { it.stableKey() == key }

    private fun queryAudio(context: Context): List<MusicItem> {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.SIZE,
        )
        // IS_MUSIC 过滤掉录音/通知音等短音频，DURATION 兜底排除 < 10s 的碎片
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf(MIN_DURATION_MS.toString())
        // MediaProvider 的 SQL 解析器不认 SQLite 的 `COLLATE LOCALIZED`（会抛 "Invalid token LOCALIZED"），
        // 这里只按原始字符串排序；需要本地化顺序时在 Kotlin 侧用 Collator 重排。
        val sortOrder = "${MediaStore.Audio.Media.ARTIST} ASC, " +
            "${MediaStore.Audio.Media.ALBUM} ASC, " +
            "${MediaStore.Audio.Media.TRACK} ASC"

        val items = ArrayList<MusicItem>(256)
        context.contentResolver.query(collection, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val data = cursor.getString(dataCol) ?: ""
                val durationMs = cursor.getLong(durationCol)
                val albumId = cursor.getLong(albumIdCol)
                val uri = ContentUris.withAppendedId(collection, id).toString()
                val title = cursor.getString(titleCol)?.trim().orEmpty().ifEmpty { data.substringAfterLast('/') }
                val artist = cursor.getString(artistCol)?.trim().orEmpty().ifEmpty { UNKNOWN_ARTIST }
                val album = cursor.getString(albumCol)?.trim().orEmpty()
                val year = cursor.getInt(yearCol).takeIf { it > 0 }?.toString()

                items += MusicItem(
                    title = title,
                    artist = artist,
                    url = uri,
                    // 封面：专辑艺术图 content URI；没有专辑图时 Coil 失败，UI 自然回落占位图
                    cover = if (albumId > 0) albumArtUri(albumId) else null,
                    // 歌词：同名 .lrc（优先）/ .ttml 伴生文件
                    lyrics = sidecarLyricUri(data),
                    duration = formatDuration(durationMs),
                    // 复用 index 字段承载 MediaStore 音频 id，供后续精确定位/刷新
                    index = id.toInt(),
                    date = year,
                    tag = album,
                )
            }
        }
        return items
    }

    private fun albumArtUri(albumId: Long): String =
        ContentUris.withAppendedId(UriAlbumArt, albumId).toString()

    /**
     * 同目录同名歌词文件：`/a/b/song.mp3` → `/a/b/song.lrc`（或 `.ttml`）。
     * 返回 `file://` 或直接绝对路径（[com.sennagiapp.mgaide.viewmodel.playback.PlaybackLyrics]
     * 的 readLocalLyricText 对本地路径与 file:// 都支持）。
     */
    private fun sidecarLyricUri(audioPath: String): String? {
        if (audioPath.isBlank()) return null
        val base = audioPath.substringBeforeLast('.')
        for (ext in LYRIC_EXTENSIONS) {
            val f = java.io.File("$base$ext")
            if (f.isFile && f.canRead()) return f.absolutePath
        }
        return null
    }

    private fun formatDuration(ms: Long): String {
        val totalSec = ms / 1000
        val m = totalSec / 60
        val s = totalSec % 60
        return if (m >= 60) {
            val h = m / 60
            "%d:%02d:%02d".format(h, m % 60, s)
        } else {
            "%d:%02d".format(m, s)
        }
    }

    private val UriAlbumArt = android.net.Uri.parse("content://media/external/audio/albumart")

    private const val UNKNOWN_ARTIST = "未知歌手"
    private const val MIN_DURATION_MS = 10_000L
    private const val MIN_RESCAN_INTERVAL_MS = 30_000L
    private val LYRIC_EXTENSIONS = listOf(".lrc", ".ttml", ".TTML", ".LRC")
}
