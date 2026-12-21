package com.sennagiapp.mgaide.viewmodel.playback

import com.sennagiapp.mgaide.data.model.MusicItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackTrackMatchingTest {
    @Test fun indexedRepeatResolvesToThatQueueEntryEvenWithCarMetadata() {
        val first = MusicItem(title = "First", url = "test://track")
        val second = first.copy(title = "Second")
        val queue = listOf(first, second)
        val match = findPlaybackTrack(second.stableKeyWithIndex(1), "Lyric line", "Metadata", queue) {
            error("An exact queue match doesn't need a catalog lookup")
        }
        assertEquals(second, match)
    }

    @Test fun catalogKeyTakesPrecedenceOverQueueTitleAndLegacyMetadataStillWorks() {
        val queued = MusicItem(title = "Song", artist = "Artist", url = "test://queue")
        val fromCatalog = queued.copy(url = "test://catalog")
        val queue = listOf(queued)
        val candidates = { sequenceOf(fromCatalog) }
        assertEquals(fromCatalog, findPlaybackTrack(fromCatalog.stableKeyWithIndex(5), "Song", "Artist", queue, candidates))
        assertEquals(queued, findPlaybackTrack("", "Song", "Artist", queue, candidates))
        assertNull(findPlaybackTrack("", "Unknown", null, queue, candidates))
    }
}
