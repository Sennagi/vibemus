package com.sennagiapp.mgaide.viewmodel

import androidx.test.platform.app.InstrumentationRegistry
import com.sennagiapp.mgaide.MGAideApplication
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalSyncSnapshotTest {
    @Test fun sharedViewModelExportsLocalFavoritesAndListeningHistory() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext.applicationContext as MGAideApplication
        lateinit var vm: MusicViewModel
        instrumentation.runOnMainSync { vm = app.sharedMusicViewModel }
        val snapshot = runBlocking {
            withTimeout(90_000) { JSONObject(vm.exportLanSyncSnapshotJson()) }
        }
        assertTrue(vm.favoritesLoaded.value)
        assertTrue(vm.playbackHistoryLoaded.value)
        assertNotNull(snapshot.getJSONArray("favoritesKey"))
        assertNotNull(snapshot.getJSONArray("fmFavoritesIndex"))
        assertNotNull(snapshot.getJSONObject("listeningHistory"))
        assertNotNull(snapshot.getJSONArray("playbackHistory"))
        assertNotNull(snapshot.getJSONObject("device"))
    }
}
