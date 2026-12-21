package com.sennagiapp.mgaide.data.playback

import android.content.Context
import com.sennagiapp.mgaide.data.local.PrefsFiles

internal const val KeyPlaybackSpeed = "playback_speed"
internal const val KeySeekBarMode = "seek_bar_mode"

enum class SeekBarMode { RELATIVE_DRAG, TAP }

/** 编辑面板和播放器使用同一组可选倍速。 */
val PLAYBACK_SPEED_VALUES = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)

private fun normalizePlaybackSpeed(speed: Float): Float =
    PLAYBACK_SPEED_VALUES.firstOrNull { it == speed } ?: 1f

internal fun getPlaybackSpeed(context: Context): Float {
    val prefs = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
    return normalizePlaybackSpeed(prefs.getFloat(KeyPlaybackSpeed, 1f))
}

fun setPlaybackSpeedPref(context: Context, speed: Float) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putFloat(KeyPlaybackSpeed, normalizePlaybackSpeed(speed))
        .apply()
}

fun setSeekBarMode(context: Context, mode: SeekBarMode) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putString(KeySeekBarMode, mode.name)
        .apply()
}
