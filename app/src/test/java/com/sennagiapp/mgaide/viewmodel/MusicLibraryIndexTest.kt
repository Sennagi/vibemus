package com.sennagiapp.mgaide.viewmodel

import com.sennagiapp.mgaide.data.model.MusicItem
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MusicLibraryIndexTest {
    @Test fun favoriteLookupTracksCatalogReplacement() {
        val original = MusicItem(index = 17, title = "Original", url = "test://first")
        val updated = original.copy(title = "Updated", url = "test://second")
        val quku = MutableStateFlow(listOf(original))
        val empty = MutableStateFlow(emptyList<MusicItem>())
        val index = MusicLibraryIndex(quku, empty, empty, empty)
        val key = MvFavoriteMusicKey(MvMusicCatalog.QUKU, 17)
        assertEquals(key, index.resolveFavoriteMusicKeyOrNull(original))
        quku.value = listOf(updated)
        assertEquals(updated, index.buildMusicKeyLookup()[key.encode()])
        assertEquals(updated, index.itemAt(MvMusicCatalog.QUKU, 17))
        assertNull(index.itemAt(null, 17))
        assertNull(index.findBestLibraryMatch(original))
    }
}
