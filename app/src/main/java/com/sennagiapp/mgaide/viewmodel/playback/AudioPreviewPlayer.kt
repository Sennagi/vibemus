package com.sennagiapp.mgaide.viewmodel.playback

import android.app.Application
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal class AudioPreviewPlayer(
    private val app: Application,
    private val scope: CoroutineScope,
    private val pauseMainIfPlaying: () -> Unit,
    private val reportError: (String) -> Unit,
) {
    // Preview Player State
    private var previewPlayer: androidx.media3.exoplayer.ExoPlayer? = null

    private val _previewState = MutableStateFlow<String?>(null) // URL of currently playing preview

    val previewState: StateFlow<String?> = _previewState.asStateFlow()


    private val _previewProgress = MutableStateFlow(0f) // 0.0 to 1.0

    val previewProgress: StateFlow<Float> = _previewProgress.asStateFlow()

    private var previewProgressJob: Job? = null

    fun playPreview(url: String) {
        if (_previewState.value == url) {
            stopPreview()
            return
        }

        // Stop any existing preview
        stopPreview()

        // Pause main player if playing
        // ⚠️ 判据用播放器真值：_isPlaying 现在带乐观回填（点一下就先翻），
        // 拿它当判据会在「刚点播放、还没真出声」时多 toggle 一次，反而把主播放器拉起来
        pauseMainIfPlaying()

        try {
            // Initialize preview player if needed
            if (previewPlayer == null) {
                previewPlayer = androidx.media3.exoplayer.ExoPlayer.Builder(app).build()
                previewPlayer?.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) {
                            _previewProgress.value = 0f
                        } else if (playbackState == Player.STATE_ENDED) {
                            _previewProgress.value = 1f
                            stopPreview()
                        }
                    }

                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        error.printStackTrace()
                        stopPreview()
                        reportError("试听失败: ${error.message}")
                    }
                })
            }

            val mediaItem = MediaItem.fromUri(url)
            previewPlayer?.setMediaItem(mediaItem)
            previewPlayer?.prepare()
            previewPlayer?.play()
            _previewState.value = url

            // Start progress update
            startPreviewProgressUpdate()
        } catch (e: Exception) {
            e.printStackTrace()
            stopPreview()
            reportError("试听出错: ${e.message}")
        }
    }

    fun stopPreview() {
        previewProgressJob?.cancel()
        previewProgressJob = null
        previewPlayer?.stop()
        previewPlayer?.clearMediaItems()
        _previewState.value = null
        _previewProgress.value = 0f
    }

    private fun startPreviewProgressUpdate() {
        previewProgressJob?.cancel()
        previewProgressJob = scope.launch(Dispatchers.Main) {
            while (isActive && _previewState.value != null) {
                previewPlayer?.let { player ->
                    val state = player.playbackState
                    if (state == Player.STATE_ENDED) {
                        _previewProgress.value = 1f
                    } else {
                        val durationMs = player.duration
                        val positionMs = player.currentPosition
                        val denom = when {
                            durationMs > 0L && durationMs != C.TIME_UNSET -> durationMs
                            positionMs > 0L -> positionMs
                            else -> 1L
                        }
                        _previewProgress.value = (positionMs.toFloat() / denom.toFloat()).coerceIn(0f, 1f)
                    }
                }
                delay(120)
            }
        }
    }

    fun release() {
        previewProgressJob?.cancel()
        previewPlayer?.release()
        previewPlayer = null
    }
}
