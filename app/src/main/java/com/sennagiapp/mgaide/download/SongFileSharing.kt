package com.sennagiapp.mgaide.download

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.network.AppHttp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request

/** Reuses a published audio file before downloading another copy for the Android share sheet. */
internal class SongFileSharing(
    private val context: Context,
    private val scope: CoroutineScope,
    private val downloads: MusicDownloads,
) {
    private val _state = MutableStateFlow(ShareButtonState.Idle)
    val state = _state.asStateFlow()
    private val _progress = MutableStateFlow(0f)
    val progress = _progress.asStateFlow()
    private var job: Job? = null

    fun reset() {
        job?.cancel()
        job = null
        _state.value = ShareButtonState.Idle
        _progress.value = 0f
    }

    fun share(item: MusicItem, onComplete: (Uri) -> Unit) {
        val wasDownloading = _state.value == ShareButtonState.Downloading
        reset()
        if (wasDownloading) return

        _state.value = ShareButtonState.Downloading
        job = scope.launch(Dispatchers.Main) {
            try {
                val uri = prepareAudio(item) { _progress.value = it }
                _state.value = ShareButtonState.Success
                _progress.value = 1f
                onComplete(uri)
                delay(2000)
                _state.value = ShareButtonState.Idle
                _progress.value = 0f
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                error.printStackTrace()
                _state.value = ShareButtonState.Idle
                _progress.value = 0f
            }
        }
    }

    suspend fun prepareAudio(
        item: MusicItem,
        onProgress: (Float) -> Unit
    ): Uri = withContext(Dispatchers.IO) {
        val filename = downloads.getFileName(item)
        val file = downloads.getMusicFile(filename)

        val existingUri = downloads.findExistingDownloadedAudioUriByTitle(context, item.title, item.artist)
        if (existingUri != null) {
            withContext(Dispatchers.Main) { onProgress(1f) }
            return@withContext existingUri
        }

        if (file.exists() && file.length() > 0) {
            val deferred = kotlinx.coroutines.CompletableDeferred<Uri>()
            android.media.MediaScannerConnection.scanFile(
                context,
                arrayOf(file.absolutePath),
                arrayOf("audio/mpeg")
            ) { _, uri ->
                if (uri != null) {
                    deferred.complete(uri)
                } else {
                    deferred.completeExceptionally(Exception("Failed to scan file"))
                }
            }
            withContext(Dispatchers.Main) { onProgress(1f) }
            return@withContext deferred.await()
        }

        val url = item.down ?: item.url ?: error("Missing url")

        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, filename)
            put(MediaStore.Downloads.MIME_TYPE, "audio/mpeg")
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/MG Aide")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }

        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, values) ?: error("Failed to create MediaStore item")

        try {
            val request = Request.Builder().url(url).build()
            val call = AppHttp.client.newCall(request)

            val ctx = currentCoroutineContext()
            ctx[Job]?.invokeOnCompletion { call.cancel() }

            call.execute().use { response ->
                if (!response.isSuccessful) error("HTTP ${response.code}")
                val body = response.body ?: error("Empty body")
                val totalBytes = body.contentLength().coerceAtLeast(-1L)
                if (totalBytes <= 0) {
                    withContext(Dispatchers.Main) { onProgress(-1f) }
                }

                resolver.openOutputStream(uri)?.use { out ->
                    body.byteStream().use { input ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var downloaded = 0L
                        var lastEmitMs = 0L

                        while (true) {
                            ctx.ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            out.write(buffer, 0, read)
                            downloaded += read.toLong()

                            if (totalBytes > 0) {
                                val now = SystemClock.uptimeMillis()
                                if (now - lastEmitMs >= 50) {
                                    lastEmitMs = now
                                    val p = (downloaded.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
                                    withContext(Dispatchers.Main) { onProgress(p) }
                                }
                            }
                        }
                        out.flush()
                    }
                } ?: error("Failed to open output stream")
            }

            withContext(Dispatchers.Main) { onProgress(1f) }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } catch (t: Throwable) {
            resolver.delete(uri, null, null)
            throw t
        }
    }
}
