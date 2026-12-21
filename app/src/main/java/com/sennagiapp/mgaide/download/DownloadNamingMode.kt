package com.sennagiapp.mgaide.download

import android.content.Context
import com.sennagiapp.mgaide.data.local.PrefsFiles

enum class DownloadNamingMode {
    SongArtist,
    ArtistSong,
    SongOnly;

    fun formatFileName(title: String?, artist: String?, extension: String): String {
        var t = title.orEmpty().ifBlank { "Unknown" }
        // 移除标题中的文件扩展名
        val commonExtensions = listOf(".mp3", ".flac", ".wav", ".aac", ".m4a", ".ogg", ".wma", ".lrc", ".txt")
        for (ext in commonExtensions) {
            if (t.endsWith(ext, ignoreCase = true)) {
                t = t.substring(0, t.length - ext.length)
                break
            }
        }
        val a = artist.orEmpty().ifBlank { "Unknown" }
        val raw = when (this) {
            SongArtist -> "$t - $a$extension"
            ArtistSong -> "$a - $t$extension"
            SongOnly -> "$t$extension"
        }
        return raw
            .replace("/", "_")
            .replace("\\", "_")
            .replace(":", "_")
            .replace("*", "_")
            .replace("?", "_")
            .replace("\"", "_")
            .replace("<", "_")
            .replace(">", "_")
            .replace("|", "_")
    }
}

internal const val KeyDownloadNamingMode = "download_naming_mode"

fun getDownloadNamingMode(context: Context): DownloadNamingMode {
    val prefs = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
    val defaultModeName = DownloadNamingMode.SongArtist.name
    val modeName = prefs.getString(KeyDownloadNamingMode, defaultModeName) ?: defaultModeName
    return runCatching { DownloadNamingMode.valueOf(modeName) }.getOrDefault(DownloadNamingMode.SongArtist)
}

fun setDownloadNamingMode(context: Context, mode: DownloadNamingMode) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putString(KeyDownloadNamingMode, mode.name)
        .apply()
}
