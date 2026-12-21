package com.sennagiapp.mgaide.download

import java.io.FileWriter
import com.sennagiapp.mgaide.data.local.AppJson
import android.app.DownloadManager
import android.app.Application
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.webkit.URLUtil
import com.sennagiapp.mgaide.data.local.SongCache
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.network.AppHttp
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request

internal class MusicDownloads(
    private val app: Application,
    private val scope: CoroutineScope,
    private val playlist: () -> List<MusicItem>,
    private val enrich: (MusicItem) -> MusicItem,
    private val cacheDownloadedMusic: suspend (Context, MusicItem) -> Unit,
    private val refreshFiles: () -> Unit,
) {
    private val _downloadState = MutableStateFlow<ShareButtonState>(ShareButtonState.Idle)
    val downloadState: StateFlow<ShareButtonState> = _downloadState.asStateFlow()

    private val _downloadProgress = MutableStateFlow(0f)
    val downloadProgress: StateFlow<Float> = _downloadProgress.asStateFlow()

    private val _currentDownloadItem = MutableStateFlow<MusicItem?>(null)
    val currentDownloadItem: StateFlow<MusicItem?> = _currentDownloadItem.asStateFlow()

    private val _downloadSpeed = MutableStateFlow(0L)
    val downloadSpeed: StateFlow<Long> = _downloadSpeed.asStateFlow()

    private val _downloadEtaSeconds = MutableStateFlow(0)
    val downloadEtaSeconds: StateFlow<Int> = _downloadEtaSeconds.asStateFlow()

    private fun getFileExtensionFromUrl(url: String?): String {
        if (url == null) return ".mp3"
        val path = url.split("?")[0] // 去掉查询参数

        // 尝试从路径中提取扩展名
        val lastDotIndex = path.lastIndexOf('.')
        if (lastDotIndex > 0 && lastDotIndex < path.length - 1) {
            val extension = path.substring(lastDotIndex).lowercase()
            // 验证扩展名是否有效（只包含字母数字）
            if (extension.matches(Regex("\\.[a-zA-Z0-9]+"))) {
                return extension
            }
        }

        // 回退到音乐文件检测
        return when {
            path.contains(".flac", ignoreCase = true) -> ".flac"
            path.contains(".wav", ignoreCase = true) -> ".wav"
            path.contains(".aac", ignoreCase = true) -> ".aac"
            path.contains(".m4a", ignoreCase = true) -> ".m4a"
            path.contains(".ogg", ignoreCase = true) -> ".ogg"
            path.contains(".wma", ignoreCase = true) -> ".wma"
            else -> ".mp3" // 默认为 mp3
        }
    }

    private fun getMimeTypeFromExtension(extension: String): String {
        return when (extension.lowercase()) {
            ".mp3" -> "audio/mpeg"
            ".flac" -> "audio/flac"
            ".wav" -> "audio/wav"
            ".aac" -> "audio/aac"
            ".m4a" -> "audio/mp4"
            ".ogg" -> "audio/ogg"
            ".wma" -> "audio/x-ms-wma"
            ".lrc" -> "application/lrc"
            ".apk" -> "application/vnd.android.package-archive"
            ".zip" -> "application/zip"
            ".7z" -> "application/x-7z-compressed"
            ".rar" -> "application/x-rar-compressed"
            ".tar" -> "application/x-tar"
            ".gz" -> "application/gzip"
            ".pdf" -> "application/pdf"
            ".txt" -> "text/plain"
            ".json" -> "application/json"
            ".xml" -> "application/xml"
            ".png" -> "image/png"
            ".jpg", ".jpeg" -> "image/jpeg"
            ".gif" -> "image/gif"
            ".webp" -> "image/webp"
            else -> "application/octet-stream" // 通用二进制流，不强制特定类型
        }
    }

    fun getFileName(item: MusicItem): String {
        val extension = getFileExtensionFromUrl(item.url)
        val mode = getDownloadNamingMode(app)
        return mode.formatFileName(item.title, item.artist, extension)
    }

    private fun getLyricFileName(item: MusicItem): String {
        val musicFileName = getFileName(item)
        val dotIndex = musicFileName.lastIndexOf('.')
        return if (dotIndex > 0) musicFileName.substring(0, dotIndex) + ".lrc" else "$musicFileName.lrc"
    }

    private fun downloadLyricFile(item: MusicItem) {
        val lyricUrl = item.lyrics
        if (lyricUrl.isNullOrBlank()) return

        scope.launch(Dispatchers.IO) {
            try {
                val content = if (lyricUrl.startsWith("http")) {
                    java.net.URL(lyricUrl).readText()
                } else {
                    val file = java.io.File(lyricUrl)
                    if (file.exists()) file.readText() else null
                }
                if (content.isNullOrBlank()) return@launch

                val context = app
                val fileName = getLyricFileName(item)

                val existingUri = runCatching {
                    val resolver = context.contentResolver
                    val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    resolver.query(
                        collection,
                        arrayOf(MediaStore.Downloads._ID),
                        "${MediaStore.Downloads.DISPLAY_NAME} = ? AND ${MediaStore.Downloads.RELATIVE_PATH} LIKE ?",
                        arrayOf(fileName, "%MG Aide%"),
                        null
                    )?.use { cursor -> if (cursor.moveToFirst()) true else false } ?: false
                }.getOrDefault(false)

                if (existingUri) return@launch

                val resolver = context.contentResolver
                val values = android.content.ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/lrc")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MG Aide")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }

                val uri = resolver.insert(
                    MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                    values
                ) ?: return@launch

                resolver.openOutputStream(uri)?.use { output ->
                    output.write(content.toByteArray())
                    output.flush()
                }

                val updateValues = android.content.ContentValues().apply {
                    put(MediaStore.Downloads.IS_PENDING, 0)
                }
                resolver.update(uri, updateValues, null, null)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun getMusicFile(filename: String): File {
        val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "MG Aide")
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return File(dir, filename)
    }

    private fun findExistingDownloadedAudioUri(
        context: Context,
        fileName: String,
        title: String?,
        artist: String?
    ): Uri? {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

        fun queryBySelection(selection: String, selectionArgs: Array<String>): Uri? {
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.SIZE
            )
            return runCatching {
                resolver.query(collection, projection, selection, selectionArgs, null)?.use { cursor ->
                    val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val sizeIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                    while (cursor.moveToNext()) {
                        val size = cursor.getLong(sizeIndex)
                        if (size > 0L) {
                            val id = cursor.getLong(idIndex)
                            return ContentUris.withAppendedId(collection, id)
                        }
                    }
                    null
                }
            }.getOrNull()
        }

        fun escapeLike(value: String): String {
            return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
        }

        val relativePathLike = "${Environment.DIRECTORY_DOWNLOADS}/MG Aide/%"
        val exact = queryBySelection(
            "${MediaStore.Downloads.DISPLAY_NAME} = ? AND ${MediaStore.Downloads.RELATIVE_PATH} LIKE ?",
            arrayOf(fileName, relativePathLike)
        )
        if (exact != null) return exact

        // 移除所有可能的音频文件后缀
        val baseName = fileName
            .removeSuffix(".mp3")
            .removeSuffix(".flac")
            .removeSuffix(".wav")
            .removeSuffix(".aac")
            .removeSuffix(".m4a")
            .removeSuffix(".ogg")
            .removeSuffix(".wma")

        val escapedBaseName = escapeLike(baseName)

        // 搜索所有可能的音频格式
        val audioExtensions = listOf(".mp3", ".flac", ".wav", ".aac", ".m4a", ".ogg", ".wma")
        for (ext in audioExtensions) {
            val result = queryBySelection(
                "${MediaStore.Downloads.DISPLAY_NAME} LIKE ? ESCAPE '\\' AND ${MediaStore.Downloads.RELATIVE_PATH} LIKE ?",
                arrayOf("${escapedBaseName}%$ext", relativePathLike)
            )
            if (result != null) return result
        }

        return null
    }

    fun findExistingDownloadedAudioUriByTitle(
        context: Context,
        title: String?,
        artist: String?
    ): Uri? {
        val t = title.orEmpty().ifBlank { return null }
        val a = artist.orEmpty()
        val extension = ".mp3"
        val possibleNames = listOf(
            DownloadNamingMode.SongArtist.formatFileName(t, a, extension),
            DownloadNamingMode.ArtistSong.formatFileName(t, a, extension),
            DownloadNamingMode.SongOnly.formatFileName(t, a, extension)
        )
        for (name in possibleNames) {
            val result = findExistingDownloadedAudioUri(context, name, t, a)
            if (result != null) return result
        }
        return null
    }

    fun isFileExists(item: MusicItem): Boolean {
        val context = app
        val existing = findExistingDownloadedAudioUriByTitle(context, item.title, item.artist)
        if (existing != null) return true
        val fileName = getFileName(item)
        val file = getMusicFile(fileName)
        return file.exists() && file.length() > 0
    }

    /** 取消当前歌曲的下载任务（播放界面下载转圈的中心小方块）：音乐 + 歌词一并取消 */
    fun cancelMusicDownload(item: MusicItem) {
        cancelDownloadTask("music_${item.title}_${item.artist}")
        cancelDownloadTask("lyric_${item.title}_${item.artist}")
    }

    fun downloadMusicWithProgress(item: MusicItem, onSuccess: () -> Unit) {
        val musicTaskId = "music_${item.title}_${item.artist}"
        val lyricTaskId = "lyric_${item.title}_${item.artist}"

        // 部分歌曲下载时不下歌词（2026-10-24 用户反馈）的原因：
        // currentSong 可能经过同步 fallback 重建（lyrics 字段被置 null）或富化未跟上，
        // 而播放队列里的原件带着完整歌词地址 —— 按 identityKey 找回，找不到才跳过歌词任务
        // 2026-11-06 再补两级兜底（云端 flac 条目 lyrics 字段缺失，用户反馈"云端 flac 下载
        // 不带 lrc"）：曲库/字段缓存富化一轮 → 播过就有 lyrics.lrc 缓存（executeLyricDownload
        // 支持 content:// 读取）
        val lyricSource = item.lyrics?.takeIf { it.isNotBlank() }
            ?: playlist().firstOrNull { it.identityKey() == item.identityKey() }
                ?.lyrics?.takeIf { it.isNotBlank() }
            ?: enrich(item).lyrics?.takeIf { it.isNotBlank() }
            ?: SongCache.cachedMetaOrNull(app, item.stableKey())?.lyrics?.takeIf { it.isNotBlank() }
            ?: SongCache.lyricsUri(app, item.stableKey())?.toString()
        val taskItem = if (item.lyrics.isNullOrBlank() && lyricSource != null) {
            item.copy(lyrics = lyricSource)
        } else {
            item
        }

        val musicTask = DownloadTask(
            id = musicTaskId,
            title = getFileName(item),
            type = "music",
            musicItem = item,
            state = MutableStateFlow(DownloadTaskState.Queued),
            progress = MutableStateFlow(0f),
            speed = MutableStateFlow(0L),
            etaSeconds = MutableStateFlow(0)
        )

        val lyricTasks = mutableListOf<DownloadTask>()
        if (!taskItem.lyrics.isNullOrBlank()) {
            lyricTasks.add(DownloadTask(
                id = lyricTaskId,
                title = getLyricFileName(taskItem),
                type = "lyric",
                musicItem = taskItem,
                state = MutableStateFlow(DownloadTaskState.Queued),
                progress = MutableStateFlow(0f),
                speed = MutableStateFlow(0L),
                etaSeconds = MutableStateFlow(0)
            ))
        }

        queue.enqueue(listOf(musicTask) + lyricTasks, { markDownloading(item) }, onSuccess)
    }

    private val queue = DownloadQueue(scope, ::executeTask, { refreshFiles() }, ::onQueueDrained)
    val downloadTasks = queue.tasks
    private var resetFeedback: Job? = null

    private fun markDownloading(item: MusicItem?) {
        resetFeedback?.cancel()
        _downloadState.value = ShareButtonState.Downloading
        _downloadProgress.value = 0f
        if (item != null) _currentDownloadItem.value = item
    }

    private fun onQueueDrained(result: DownloadTaskState) {
        resetFeedback?.cancel()
        if (result == DownloadTaskState.Success) {
            _downloadState.value = ShareButtonState.Success
            _downloadProgress.value = 1f
            resetFeedback = scope.launch {
                delay(2000)
                resetProgress()
            }
        } else {
            resetProgress()
        }
    }

    private fun resetProgress() {
        _downloadState.value = ShareButtonState.Idle
        _currentDownloadItem.value = null
        _downloadProgress.value = 0f
        _downloadSpeed.value = 0L
        _downloadEtaSeconds.value = 0
    }

    /** Each worker owns its pending row until publication, including during cancellation or retry. */
    private class PendingFile(var uri: Uri? = null)

    private suspend fun executeTask(task: DownloadTask) = withContext(Dispatchers.IO) {
        val pending = PendingFile()
        try {
            when (task.type) {
                "music" -> {
                    executeMusicDownload(app, task, pending)
                    task.musicItem?.let { cacheDownloadedMusic(app, it) }
                }
                "cache_music" -> executeCacheMusicDownload(app, task, pending)
                "lyric" -> executeLyricDownload(app, task, pending)
                "file" -> executeGenericFileDownload(app, task, pending)
            }
            Unit
        } finally {
            pending.uri?.let { uri -> runCatching { app.contentResolver.delete(uri, null, null) } }
        }
    }

    private suspend fun executeMusicDownload(context: Context, task: DownloadTask, pending: PendingFile) {
        val item = task.musicItem ?: _currentDownloadItem.value ?: return
        val fileName = getFileName(item)

        val existingUri = findExistingDownloadedAudioUriByTitle(context, item.title, item.artist)
        if (existingUri != null) return

        val file = getMusicFile(fileName)
        if (file.exists() && file.length() > 0) return

        if (item.url != null && !item.url.startsWith("http")) return

        val downloadUrl = item.url ?: return

        val request = Request.Builder().url(downloadUrl).build()

        AppHttp.client.newCall(request).execute().use { response ->
            val body = response.body
            if (!response.isSuccessful || body == null) return@use

            val total = body.contentLength()
            val extension = getFileExtensionFromUrl(item.url)
            val mimeType = getMimeTypeFromExtension(extension)

            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MG Aide")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(
                MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                values
            ) ?: return

            // 写流关闭后由所属任务清理未发布的条目
            pending.uri = uri

            resolver.openOutputStream(uri)?.use { output ->
                body.byteStream().use { input ->
                    val buffer = ByteArray(8 * 1024)
                    var copied = 0L
                    var lastCopied = 0L
                    var lastTime = System.currentTimeMillis()
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        copied += read.toLong()

                        val now = System.currentTimeMillis()
                        val elapsed = now - lastTime
                        if (elapsed >= 500L) {
                            val bytesPerSecond = ((copied - lastCopied) * 1000) / elapsed.coerceAtLeast(1)
                            task.speed.value = bytesPerSecond
                            _downloadSpeed.value = bytesPerSecond
                            if (total > 0 && bytesPerSecond > 0) {
                                val remainingBytes = total - copied
                                val eta = (remainingBytes / bytesPerSecond).toInt()
                                task.etaSeconds.value = eta
                                _downloadEtaSeconds.value = eta
                            }
                            lastCopied = copied
                            lastTime = now
                        }
                        if (total > 0) {
                            val p = (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            task.progress.value = p
                            _downloadProgress.value = p
                        }
                        kotlinx.coroutines.currentCoroutineContext().ensureActive()
                    }
                    output.flush()
                    task.speed.value = 0L
                    task.etaSeconds.value = 0
                    _downloadSpeed.value = 0L
                    _downloadEtaSeconds.value = 0
                }
            } ?: run {
                resolver.delete(uri, null, null)
                return
            }

            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            pending.uri = null
        }
    }

    /**
     * 把已缓存的歌复制一份到歌曲下载目录（Downloads/MG Aide，MediaStore）。
     * 源是本地缓存文件，走既有下载任务队列展示进度；与缓存删除互不影响。
     */
    fun downloadCachedMusic(item: MusicItem) {
        val key = item.stableKey()
        val musicTaskId = "cache_music_${key.hashCode()}"

        val musicTask = DownloadTask(
            id = musicTaskId,
            title = getFileName(item),
            type = "cache_music",
            musicItem = item,
            state = MutableStateFlow(DownloadTaskState.Queued),
            progress = MutableStateFlow(0f),
            speed = MutableStateFlow(0L),
            etaSeconds = MutableStateFlow(0)
        )
        queue.enqueue(listOf(musicTask), { markDownloading(item) }, {})
    }

    private suspend fun executeCacheMusicDownload(context: Context, task: DownloadTask, pending: PendingFile) {
        val item = task.musicItem ?: _currentDownloadItem.value ?: throw RuntimeException("No cache item")
        val audioKey = item.stableKey()
        val audioSize = SongCache.audioSize(app, audioKey)
        if (audioSize <= 0L) throw RuntimeException("缓存不存在")
        val fileName = getFileName(item)

        val existingUri = findExistingDownloadedAudioUriByTitle(context, item.title, item.artist)
        if (existingUri != null) return

        val file = getMusicFile(fileName)
        if (file.exists() && file.length() > 0) return

        val total = audioSize
        val extension = getFileExtensionFromUrl(item.url)
        val mimeType = getMimeTypeFromExtension(extension)

        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MG Aide")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }

        val resolver = context.contentResolver
        val uri = resolver.insert(
            MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
            values
        ) ?: return

        // 写流关闭后由所属任务清理未发布的条目
        pending.uri = uri

        resolver.openOutputStream(uri)?.use { output ->
            SongCache.openAudioInput(app, audioKey)?.use { input ->
                val buffer = ByteArray(64 * 1024)
                var copied = 0L
                var lastCopied = 0L
                var lastTime = System.currentTimeMillis()
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    output.write(buffer, 0, read)
                    copied += read.toLong()

                    val now = System.currentTimeMillis()
                    val elapsed = now - lastTime
                    if (elapsed >= 500L) {
                        val bytesPerSecond = ((copied - lastCopied) * 1000) / elapsed.coerceAtLeast(1)
                        task.speed.value = bytesPerSecond
                        _downloadSpeed.value = bytesPerSecond
                        if (total > 0 && bytesPerSecond > 0) {
                            val remainingBytes = total - copied
                            val eta = (remainingBytes / bytesPerSecond).toInt()
                            task.etaSeconds.value = eta
                            _downloadEtaSeconds.value = eta
                        }
                        lastCopied = copied
                        lastTime = now
                    }
                    if (total > 0) {
                        val p = (copied.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        task.progress.value = p
                        _downloadProgress.value = p
                    }
                    kotlinx.coroutines.currentCoroutineContext().ensureActive()
                }
                output.flush()
                task.speed.value = 0L
                task.etaSeconds.value = 0
                _downloadSpeed.value = 0L
                _downloadEtaSeconds.value = 0
            }
        } ?: run {
            resolver.delete(uri, null, null)
            return
        }

        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        pending.uri = null
    }

    private suspend fun executeLyricDownload(context: Context, task: DownloadTask, pending: PendingFile) {
        val item = task.musicItem ?: _currentDownloadItem.value ?: throw RuntimeException("No current download item")
        val lyricUrl = item.lyrics ?: throw RuntimeException("No lyric URL")

        task.progress.value = 0.1f

        val content = if (lyricUrl.startsWith("http")) {
            java.net.URL(lyricUrl).readText()
        } else if (lyricUrl.startsWith("content://")) {
            // 应用内歌词缓存（SongCache.lyricsUri）：流式读取，不走 java.io.File
            context.contentResolver.openInputStream(android.net.Uri.parse(lyricUrl))?.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            }
        } else {
            val file = java.io.File(lyricUrl)
            if (file.exists()) file.readText() else null
        }

        if (content.isNullOrBlank()) {
            throw RuntimeException("Lyric content is empty")
        }

        task.progress.value = 0.5f

        // 2026-12-12 用户「下载页里现在正在源源不断下载云端的歌词，你看看能不能过一遍
        // 寻找规律进行精准编写过滤规则」：云端 lrc 里混着成片的作词/作曲/录音棚等制作信息，
        // 原样落盘后本地播放器会当歌词滚过去。落盘前先过一遍统一过滤
        // （规则见 LyricMetadata，24 份真实歌词验证：过滤 140 行 / 漏网 0 / 歌词零误杀）。
        val filtered = com.sennagiapp.mgaide.utils.LyricMetadata.filterLrcText(
            content,
            com.sennagiapp.mgaide.utils.LyricContext(
                title = item.title,
                artist = item.artist,
            ),
        )

        val fileName = getLyricFileName(item)
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

        val existingCursor = runCatching {
            resolver.query(
                collection,
                arrayOf(MediaStore.MediaColumns._ID),
                "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
                arrayOf(fileName, "%${Environment.DIRECTORY_DOWNLOADS}/MG Aide%"),
                null
            )
        }.getOrNull()

        var updatedExisting = false
        existingCursor?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                val uri = ContentUris.withAppendedId(collection, id)
                resolver.openOutputStream(uri)?.use { output ->
                    output.write(filtered.toByteArray())
                    output.flush()
                }
                task.progress.value = 1f
                updatedExisting = true
            }
        }

        if (updatedExisting) return

        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, "application/lrc")
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MG Aide")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }

        val uri = resolver.insert(collection, values) ?: return
        pending.uri = uri
        resolver.openOutputStream(uri)?.use { output ->
            output.write(filtered.toByteArray())
            output.flush()
        }

        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        pending.uri = null

        task.progress.value = 1f
    }

    // Generic file download for Market/Resource downloads
    fun downloadGenericFile(url: String, fileName: String, mimeType: String?, onSuccess: () -> Unit) {
        val taskId = "file_${url.hashCode()}_${fileName.hashCode()}"

        val displayName = fileName.ifBlank { URLUtil.guessFileName(url, null, mimeType) }

        val fileTask = DownloadTask(
            id = taskId,
            title = displayName,
            type = "file",
            musicItem = null,
            url = url,
            state = MutableStateFlow(DownloadTaskState.Queued),
            progress = MutableStateFlow(0f),
            speed = MutableStateFlow(0L),
            etaSeconds = MutableStateFlow(0)
        )

        queue.enqueue(listOf(fileTask), { markDownloading(null) }, onSuccess)
    }

    fun cancelDownloadTask(taskId: String) = queue.cancel(taskId)

    private suspend fun executeGenericFileDownload(context: Context, task: DownloadTask, pending: PendingFile) {
        val downloadUrl = task.url ?: return
        val fileName = task.title

        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

        val existingCursor = runCatching {
            resolver.query(
                collection,
                arrayOf(MediaStore.MediaColumns._ID),
                "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
                arrayOf(fileName, "%${Environment.DIRECTORY_DOWNLOADS}/MG Aide%"),
                null
            )
        }.getOrNull()

        existingCursor?.use { cursor ->
            if (cursor.moveToFirst()) {
                task.progress.value = 1f
                return
            }
        }

        val request = Request.Builder().url(downloadUrl).build()

        AppHttp.client.newCall(request).execute().use { response ->
            val body = response.body
            if (!response.isSuccessful || body == null) throw RuntimeException("Download failed")

            val total = body.contentLength()
            val extension = getFileExtensionFromUrl(downloadUrl)
            val mimeType = getMimeTypeFromExtension(extension)

            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MG Aide")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }

            val uri = resolver.insert(collection, values) ?: throw RuntimeException("Failed to create file")

            // 写流关闭后由所属任务清理未发布的条目
            pending.uri = uri

            resolver.openOutputStream(uri)?.use { output ->
                body.byteStream().use { input ->
                    val buffer = ByteArray(8 * 1024)
                    var copied = 0L
                    var lastCopied = 0L
                    var lastTime = System.currentTimeMillis()
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        output.write(buffer, 0, read)
                        copied += read

                        if (total > 0) {
                            task.progress.value = copied.toFloat() / total.toFloat()

                            val now = System.currentTimeMillis()
                            val delta = now - lastTime
                            if (delta >= 500) {
                                val bytesDelta = copied - lastCopied
                                val speedBps = (bytesDelta * 1000f / delta).toLong()
                                task.speed.value = speedBps

                                val remaining = total - copied
                                val eta = if (speedBps > 0) (remaining / speedBps).toInt() else 0
                                task.etaSeconds.value = eta

                                lastCopied = copied
                                lastTime = now
                            }
                        }
                        // 取消检查：少了这一行，cancel() 之后这里会一路把整个文件拷完
                        currentCoroutineContext().ensureActive()
                    }
                    output.flush()
                }
            }

            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            pending.uri = null
        }
    }

    fun enqueuePublicDownload(item: MusicItem, onError: (String) -> Unit) {
        val url = item.down ?: item.url ?: return
        val filename = getFileName(item)

        scope.launch(Dispatchers.IO) {
            try {
                runCatching {
                    File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "MG Aide").mkdirs()
                }
                val request = DownloadManager.Request(Uri.parse(url))
                request.setAllowedNetworkTypes(DownloadManager.Request.NETWORK_MOBILE or DownloadManager.Request.NETWORK_WIFI)
                request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                request.setTitle(item.title)
                request.setDescription(item.artist)
                request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "MG Aide/$filename")

                val downloadManager = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                downloadManager.enqueue(request)

                saveDownloadMetadata(item, filename)

                downloadLyricFile(item)
            } catch (e: Exception) {
                e.printStackTrace()
                onError("Download failed: ${e.message}")
            }
        }
    }

    private fun saveDownloadMetadata(item: MusicItem, filename: String) {
        try {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "MG Aide")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, "信息.txt")

            val metadata = mapOf(
                "title" to (item.title ?: ""),
                "artist" to (item.artist ?: ""),
                "url" to (item.url ?: ""),
                "lyrics" to (item.lyrics ?: ""),
                "cover" to (item.cover ?: ""),
                "bvId" to (item.bvId ?: ""),
                "bvLink" to (item.bvLink ?: ""),
                "file" to filename
            )
            val json = AppJson.gson.toJson(metadata)
            FileWriter(file, true).use { it.write(json + "\n") }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
