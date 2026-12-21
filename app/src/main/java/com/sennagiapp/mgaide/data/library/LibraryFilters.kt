package com.sennagiapp.mgaide.data.library

import android.content.Context
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.model.MusicItem

internal const val KeyBlockedArtists = "blocked_artists"
internal const val KeyBlockAccompaniment = "block_accompaniment"

/** 伴奏关键字：歌名或 tag 命中即视为伴奏 */
private const val AccompanimentKeyword = "伴奏"

/** 歌手字段按空白分词（部分歌曲含多位歌手，以空格间隔） */
fun tokenizeArtists(artist: String?): List<String> {
    if (artist.isNullOrBlank()) return emptyList()
    return artist.split(Regex("\\s+")).filter { it.isNotBlank() }
}

/**
 * 合并键：忽略英文大小写（中文/日文无大小写，不受影响）。
 * 英文完全一样仅大小写不同、或中文部分相同且英文部分仅大小写不同的歌手，视为同一位歌手。
 */
fun artistMergeKey(name: String): String = name.trim().lowercase()

/** 该作品的歌手是否命中屏蔽名单（忽略英文大小写） */
fun isMusicItemBlocked(item: MusicItem, blocked: Set<String>): Boolean {
    if (blocked.isEmpty()) return false
    val tokens = tokenizeArtists(item.artist)
    if (tokens.isEmpty()) return false
    val blockedKeys = blocked.map { artistMergeKey(it) }.toSet()
    return tokens.any { artistMergeKey(it) in blockedKeys }
}

/** 歌名或 tag 带「伴奏」即命中（屏蔽伴奏开启时整首过滤） */
fun isAccompanimentItem(item: MusicItem): Boolean {
    val title = item.title?.trim().orEmpty()
    val tag = item.tag?.trim().orEmpty()
    return title.contains(AccompanimentKeyword) || tag.contains(AccompanimentKeyword)
}

fun getBlockedArtists(context: Context): List<String> {
    val prefs = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
    val raw = prefs.getString(KeyBlockedArtists, "") ?: ""
    if (raw.isBlank()) return emptyList()
    return raw.split("\n").filter { it.isNotBlank() }
}

private fun setBlockedArtists(context: Context, artists: List<String>) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putString(KeyBlockedArtists, artists.joinToString("\n"))
        .apply()
}

fun blockArtists(context: Context, artists: Collection<String>) {
    val current = getBlockedArtists(context).toMutableList()
    var changed = false
    artists.forEach { artist ->
        if (artist.isNotBlank() && artist !in current) {
            current.add(artist)
            changed = true
        }
    }
    if (changed) setBlockedArtists(context, current)
}

/** 按 合并键 移除同一位歌手的所有大小写变体 */
fun unblockArtistGroup(context: Context, mergeKey: String) {
    val current = getBlockedArtists(context)
    val remaining = current.filter { artistMergeKey(it) != mergeKey }
    if (remaining.size != current.size) setBlockedArtists(context, remaining)
}

/** 屏蔽伴奏开关（持久化于 "mgaide_prefs"） */
fun getBlockAccompaniment(context: Context): Boolean {
    return context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .getBoolean(KeyBlockAccompaniment, false)
}

fun setBlockAccompaniment(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KeyBlockAccompaniment, enabled)
        .apply()
}
