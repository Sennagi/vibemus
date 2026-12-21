package com.sennagiapp.mgaide.viewmodel

import com.sennagiapp.mgaide.viewmodel.playback.isPlaylistRebuildTransition
import androidx.media3.common.Player
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * "队列重设 vs 真的换曲"的判据（[isPlaylistRebuildTransition]）。
 *
 * 这一组是"进度条概率性跳回 00 再弹回来"的护栏：`setMediaItems` 重建整个队列
 *（富化 / 本地引用回填 / 队列重排）时 Media3 也会回调 `onMediaItemTransition`，
 * reason = PLAYLIST_CHANGED，而当前条目往往没变。把它当换曲就会 `_progress.value = 0L`，
 * 而进度轮询要 250ms 后才把真实位置写回 —— 观感就是进度条闪回 00（用户 2026-09-21 反馈）。
 */
class PlaybackTransitionRulesTest {

    private val playlistChanged = Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED

    @Test
    fun `队列重设且条目未变不算换曲`() {
        assertTrue(isPlaylistRebuildTransition(playlistChanged, "url:a#0", "url:a#0"))
    }

    @Test
    fun `队列重设但条目变了仍算换曲`() {
        assertFalse(isPlaylistRebuildTransition(playlistChanged, "url:b#1", "url:a#0"))
    }

    @Test
    fun `单曲循环重播必须归零`() {
        // REASON_REPEAT 时条目也不变，但音频真的回到了开头 —— 不归零的话进度条会停在末尾。
        assertFalse(
            isPlaylistRebuildTransition(
                Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT, "url:a#0", "url:a#0",
            )
        )
    }

    @Test
    fun `自动续播与跳播必须归零`() {
        assertFalse(
            isPlaylistRebuildTransition(
                Player.MEDIA_ITEM_TRANSITION_REASON_AUTO, "url:a#0", "url:a#0",
            )
        )
        assertFalse(
            isPlaylistRebuildTransition(
                Player.MEDIA_ITEM_TRANSITION_REASON_SEEK, "url:a#0", "url:a#0",
            )
        )
    }

    @Test
    fun `没有上一次回调记录时不当成重设`() {
        assertFalse(isPlaylistRebuildTransition(playlistChanged, "url:a#0", null))
        assertFalse(isPlaylistRebuildTransition(playlistChanged, null, "url:a#0"))
    }
}
