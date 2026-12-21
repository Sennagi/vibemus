package com.sennagiapp.mgaide.viewmodel.playback

import androidx.media3.common.Player
import com.sennagiapp.mgaide.data.model.MusicItem

/**
 * 这次 `onMediaItemTransition` 是不是"队列被整体重设"，而不是真的换曲。
 *
 * `setMediaItems` 重建整个队列（富化、本地引用回填、队列重排）时，Media3 也会回调
 * `onMediaItemTransition`，reason = PLAYLIST_CHANGED，而**当前条目常常没变**。
 * 把它当换曲处理就会 `_progress.value = 0L`，而进度轮询要 250ms 后才把真实位置写回 ——
 * 观感正是进度条"概率性跳回 00 再弹回来"（用户 2026-09-21 反馈）。
 *
 * 判据刻意收紧到"同一条目"：换了条目的队列重设（点歌、跳播）仍然要归零。
 * 单曲循环重播（REASON_REPEAT）条目也不变，但那时音频真的回到了开头、必须归零 ——
 * 所以 reason 只看 PLAYLIST_CHANGED 这一个。
 */
internal fun isPlaylistRebuildTransition(
    reason: Int,
    newMediaId: String?,
    previousMediaId: String?,
): Boolean {
    if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) return false
    if (newMediaId == null || previousMediaId == null) return false
    if (newMediaId == previousMediaId) return true
    // mediaId = "stableKey#队列下标"（见 MusicItem.stableKeyWithIndex）：
    // 队列被重排/插入/删除时，当前歌的下标会变，整串 id 就跟着变，但 `#` 前的曲目身份不变。
    // 只比整串会把这种重建当"换曲"→ _progress 归零 → 进度闪 00:00、歌词拽回第一句
    //（2026-10-26 用户反馈"歌词和进度老是会跳到 00:00"，与 2026-09-21 那次是同一族问题，
    //  上次只堵住了 id 完全相同的分支，下标变化这条漏了）。
    // 真实切歌时 `#` 前的 stableKey 必然不同，所以按前缀比对不会把真换曲误判成重建。
    return newMediaId.substringBeforeLast('#') == previousMediaId.substringBeforeLast('#')
}

/** Prefer the exact queue entry, then its stable key, then title and artist for legacy items. */
internal fun findPlaybackTrack(
    mediaId: String,
    title: String,
    artist: String?,
    playlist: List<MusicItem>,
    otherTracks: () -> Sequence<MusicItem>,
): MusicItem? {
    if (mediaId.isNotEmpty()) {
        val key = mediaId.substringBefore("#")
        val index = mediaId.substringAfter("#", "").toIntOrNull()
        if (index != null) playlist.getOrNull(index)?.takeIf { it.stableKey() == key }?.let { return it }
        playlist.find { it.stableKey() == key }?.let { return it }
        otherTracks().find { it.stableKey() == key }?.let { return it }
    }
    return playlist.find { it.title == title && it.artist == artist }
        ?: otherTracks().find { it.title == title && it.artist == artist }
}
