package com.sennagiapp.mgaide.viewmodel.playback

import android.app.Application
import android.content.Context
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.model.MusicItem

internal class PlaybackSessionPreferences(app: Application) {
    private val prefs = app.getSharedPreferences(PrefsFiles.Music, Context.MODE_PRIVATE)

    fun savePlayModeState(mode: Int) {
        try {
            prefs.edit().putInt("play_mode", mode).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun saveLastSong(song: MusicItem) {
        try {
            prefs.edit().apply {
                putString("last_song_title", song.title ?: "")
                putString("last_song_artist", song.artist ?: "")
                putString("last_song_cover", song.cover ?: "")
                putString("last_song_url", song.url ?: "")
                putString("last_song_down", song.down ?: "")
                putString("last_song_link", song.link ?: "")
                putString("last_song_lyrics", song.lyrics ?: "")
                putString("last_song_bvId", song.bvId ?: "")
                putString("last_song_bvLink", song.bvLink ?: "")
                putString("last_song_wyyLink", song.wyyLink ?: "")
                putString("last_song_duration", song.duration ?: "")
                putString("last_song_tips", song.tips ?: "")
                song.index?.let { putInt("last_song_index", it) }
                putString("last_song_date", song.date ?: "")
                putString("last_song_tag", song.tag ?: "")
                putBoolean("has_last_song", true)
            }.apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun saveLastPlaylist(playlist: List<MusicItem>) {
        try {
            val type = object : TypeToken<List<MusicItem>>() {}.type
            prefs.edit().putString("last_playlist", AppJson.gson.toJson(playlist, type)).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun saveLastProgress(position: Long) {
        try {
            prefs.edit().putLong("last_progress", position).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun restoreLastSong(): MusicItem? {
        return try {
            if (!prefs.getBoolean("has_last_song", false)) return null

            val title = prefs.getString("last_song_title", "") ?: ""
            if (title.isBlank()) return null

            MusicItem(
                title = title,
                artist = prefs.getString("last_song_artist", null)?.takeIf { it.isNotBlank() },
                url = prefs.getString("last_song_url", null)?.takeIf { it.isNotBlank() },
                down = prefs.getString("last_song_down", null)?.takeIf { it.isNotBlank() },
                link = prefs.getString("last_song_link", null)?.takeIf { it.isNotBlank() },
                cover = prefs.getString("last_song_cover", null)?.takeIf { it.isNotBlank() },
                lyrics = prefs.getString("last_song_lyrics", null)?.takeIf { it.isNotBlank() },
                bvId = prefs.getString("last_song_bvId", null)?.takeIf { it.isNotBlank() },
                bvLink = prefs.getString("last_song_bvLink", null)?.takeIf { it.isNotBlank() },
                wyyLink = prefs.getString("last_song_wyyLink", null)?.takeIf { it.isNotBlank() },
                duration = prefs.getString("last_song_duration", null)?.takeIf { it.isNotBlank() },
                tips = prefs.getString("last_song_tips", null)?.takeIf { it.isNotBlank() },
                index = if (prefs.contains("last_song_index")) prefs.getInt("last_song_index", 0) else null,
                date = prefs.getString("last_song_date", null)?.takeIf { it.isNotBlank() },
                tag = prefs.getString("last_song_tag", null)?.takeIf { it.isNotBlank() }
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun restoreLastPlaylist(): List<MusicItem>? {
        return try {
            val json = prefs.getString("last_playlist", null) ?: return null
            val type = object : TypeToken<List<MusicItem>>() {}.type
            AppJson.gson.fromJson<List<MusicItem>>(json, type)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun lastPosition(): Long = prefs.getLong("last_progress", 0L)

    fun playMode(): Int = prefs.getInt("play_mode", 0)
}
