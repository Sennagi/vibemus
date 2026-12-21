package com.sennagiapp.mgaide.viewmodel

import com.sennagiapp.mgaide.data.model.MusicItem
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackHistoryStatisticsTest {
    @Test fun dailyRankingUsesOnlyRecordsInsideTheSelectedLocalDay() {
        val date = LocalDate.of(2026, 11, 30)
        val start = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val current = MusicItem(title = "current", artist = "artist", url = "test://current")
        val previous = MusicItem(title = "previous", artist = "artist", url = "test://previous")
        val result = computeHistoryStatsForDate(
            MvHistoryViewMode.DAY, date,
            listOf(MvPlaybackRecord(previous, start - 1), MvPlaybackRecord(current, start)),
            mapOf(date.toString() to 12000L), mapOf(date.toString() to 2),
        )
        assertEquals(current to 1, result.mostPlayedSong)
        assertEquals(2, result.totalPlayCount)
        assertEquals(12000L, result.totalDurationMs)
    }

    @Test fun rankingExcludesSongsWithUnknownTitleOrArtist() {
        val date = LocalDate.of(2026, 11, 30)
        val start = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val ok = MusicItem(title = "known", artist = "artist", url = "test://known")
        val unknownTitle = MusicItem(title = null, artist = "artist", url = "test://no-title")
        val unknownArtist = MusicItem(title = "song", artist = null, url = "test://no-artist")
        val result = computeHistoryStatsForDate(
            MvHistoryViewMode.DAY, date,
            listOf(
                MvPlaybackRecord(ok, start),
                MvPlaybackRecord(unknownTitle, start),
                MvPlaybackRecord(unknownTitle, start + 1),
                MvPlaybackRecord(unknownArtist, start),
                MvPlaybackRecord(unknownArtist, start + 1),
                MvPlaybackRecord(unknownArtist, start + 2),
            ),
            mapOf(date.toString() to 60000L), mapOf(date.toString() to 6),
        )
        assertEquals(listOf(ok to 1), result.topSongs)
        assertEquals(ok to 1, result.mostPlayedSong)
    }
}
