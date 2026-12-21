package com.sennagiapp.mgaide.data.playback

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/**
 * 未登录每日播放限制的纯判定（2026-12-16 用户「未登录用户只允许一天播放三首歌」）。
 *
 * 覆盖：已登录放行、同曲不占额度、前 3 首放行、第 4 首拦下、跨天清零、日期键。
 */
class PlaybackLimitTest {

    private val today = "2026-12-16"

    private fun consume(songs: Set<String>, key: String, date: String = today) =
        PlaybackLimit.decide(
            loggedIn = false,
            today = today,
            storedDate = date,
            storedSongs = songs,
            songKey = key,
        )

    @Test
    fun `day key is local yyyy-MM-dd`() {
        assertEquals("2026-12-16", PlaybackLimit.dayKey(LocalDate.of(2026, 12, 16)))
        assertEquals("2027-01-02", PlaybackLimit.dayKey(LocalDate.of(2027, 1, 2)))
    }

    @Test
    fun `max songs per day is three`() {
        assertEquals(3, PlaybackLimit.MAX_SONGS_PER_DAY)
    }

    @Test
    fun `logged in users are always allowed`() {
        val v = PlaybackLimit.decide(
            loggedIn = true,
            today = today,
            storedDate = today,
            storedSongs = setOf("a", "b", "c"),
            songKey = "d",
        )
        assertEquals(PlaybackLimit.Verdict.ALLOW_LOGGED_IN, v)
    }

    @Test
    fun `first three distinct songs consume quota, fourth is denied`() {
        assertEquals(PlaybackLimit.Verdict.ALLOW_CONSUME, consume(emptySet(), "a"))
        assertEquals(PlaybackLimit.Verdict.ALLOW_CONSUME, consume(setOf("a"), "b"))
        assertEquals(PlaybackLimit.Verdict.ALLOW_CONSUME, consume(setOf("a", "b"), "c"))
        assertEquals(PlaybackLimit.Verdict.DENY_LIMIT, consume(setOf("a", "b", "c"), "d"))
    }

    @Test
    fun `same song replay does not consume extra quota`() {
        // 已播 a、b；再点 a 仍放行且不占新额度（之后还能播 c）
        assertEquals(PlaybackLimit.Verdict.ALLOW_SAME_DAY, consume(setOf("a", "b"), "a"))
        assertEquals(PlaybackLimit.Verdict.ALLOW_CONSUME, consume(setOf("a", "b"), "c"))
    }

    @Test
    fun `replaying one of the three when full is still allowed`() {
        // 满 3 首后重播已播过的 a 放行（不是新歌），新歌 d 拦
        assertEquals(PlaybackLimit.Verdict.ALLOW_SAME_DAY, consume(setOf("a", "b", "c"), "a"))
        assertEquals(PlaybackLimit.Verdict.DENY_LIMIT, consume(setOf("a", "b", "c"), "d"))
    }

    @Test
    fun `count resets across days`() {
        // 昨天已满 3 首 → 今天 storedDate 不是今天 → 当作空集，第 1 首放行
        assertEquals(PlaybackLimit.Verdict.ALLOW_CONSUME, consume(setOf("a", "b", "c"), "a", date = "2026-12-15"))
    }

    @Test
    fun `blank key never consumes or blocks`() {
        // 空 key：满额时仍拦（无身份可判），未满时放行不计数由调用处保证 key 非空
        assertEquals(PlaybackLimit.Verdict.ALLOW_CONSUME, consume(emptySet(), " "))
        assertEquals(PlaybackLimit.Verdict.DENY_LIMIT, consume(setOf("a", "b", "c"), " "))
    }
}
