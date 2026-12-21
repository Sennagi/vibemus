package com.sennagiapp.mgaide.ui.components.playback

import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 播放/暂停时的音量淡入淡出（移植 Melox `PlaybackVolumeFade`）。
 *
 * ## 为什么要在**播放器音量**上做，而不是在 UI 上做
 *
 * 暂停淡出要求"声音先消失、再真正暂停" —— 只能通过 `player.volume` 渐变实现。
 * UI 层的任何淡出都影响不到音频输出。
 *
 * ## 关键状态机（与 Melox 一致）
 *
 * - **播放**：先把音量置 0 → `play()` → 250ms 拉到 1.0
 * - **暂停**：先把音量从当前值 250ms 拉到 0 → **再** `pause()` → 音量复位为 1.0
 * - 音量复位很重要：不复位的话下次播放会从 0 开始且不再渐变，直接无声。
 *
 * ## 与自己触发的状态变化区分
 *
 * 淡出结束时会主动 `pause()`，这会回调 `onPlayWhenReadyChanged`。
 * 若不加标记，回调里又会启动一次淡出 —— 死循环。用 [internalPause] / [resumingForFade]
 * 两个标记把"自己造成的"变化区分出来，直接跳过。
 */
internal class PlaybackVolumeFade(
    private val player: Player,
    private val scope: CoroutineScope,
    private val rampDurationMillis: Long = 250L,
) {
    private var enabled = false
    private var volumeJob: Job? = null
    private var internalPause = false
    private var resumingForFade = false

    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        if (!enabled) {
            volumeJob?.cancel()
            volumeJob = null
            internalPause = false
            resumingForFade = false
            player.volume = 1f
        }
    }

    /** 执行一次带渐变的播放/暂停。 */
    fun togglePlayPause(play: Boolean) {
        volumeJob?.cancel()
        volumeJob = null
        if (!enabled) {
            if (play) {
                if (player.playbackState == Player.STATE_IDLE) player.prepare()
                player.play()
            } else {
                player.pause()
            }
            player.volume = 1f
            return
        }
        if (play) {
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            if (!player.playWhenReady) {
                player.volume = 0f
                resumingForFade = true
                player.play()
            }
            volumeJob = scope.launch { rampVolume(player.volume, 1f) }
        } else {
            if (player.playbackState == Player.STATE_READY) {
                volumeJob = scope.launch {
                    rampVolume(player.volume, 0f)
                    internalPause = true
                    player.pause()
                    player.volume = 1f
                }
            } else {
                player.pause()
                player.volume = 1f
            }
        }
    }

    /** 音量线性渐变到 [target]，每帧一步。 */
    private suspend fun rampVolume(from: Float, target: Float) {
        val start = from.coerceIn(0f, 1f)
        if (start == target) {
            player.volume = target
            return
        }
        val steps = (rampDurationMillis / FRAME_MILLIS).coerceAtLeast(1L)
        val delta = (target - start) / steps
        var value = start
        repeat(steps.toInt()) {
            value += delta
            player.volume = value.coerceIn(0f, 1f)
            delay(FRAME_MILLIS)
        }
        player.volume = target
    }

    /**
     * 播放器状态变化回调：只处理**外部**触发的播放/暂停（耳机按键、通知栏等）。
     * 自己造成的（[internalPause] / [resumingForFade]）直接跳过。
     */
    fun onPlayWhenReadyChanged(playWhenReady: Boolean) {
        if (internalPause) {
            internalPause = false
            return
        }
        if (resumingForFade) {
            resumingForFade = false
            return
        }
        if (!enabled) return
        volumeJob?.cancel()
        if (playWhenReady) {
            player.volume = 0f
            volumeJob = scope.launch { rampVolume(0f, 1f) }
        } else if (player.playbackState == Player.STATE_READY) {
            resumingForFade = true
            player.play()
            volumeJob = scope.launch {
                rampVolume(player.volume, 0f)
                internalPause = true
                player.pause()
                player.volume = 1f
            }
        }
    }

    private companion object {
        const val FRAME_MILLIS = 16L
    }
}
