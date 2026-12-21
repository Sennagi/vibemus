package com.sennagiapp.mgaide.viewmodel.library

import android.app.Application
import androidx.test.platform.app.InstrumentationRegistry
import com.sennagiapp.mgaide.data.backup.BackupLibrary
import com.sennagiapp.mgaide.data.local.LibrarySnapshotStore
import com.sennagiapp.mgaide.data.model.MusicItem
import java.io.File
import java.nio.file.Files
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class OfflineLibraryCatalogTest {
    @Test fun restoresOlderSnapshotAndDoesNotOverwriteHiddenSongs() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext.applicationContext as Application
        val dir = Files.createTempDirectory(app.cacheDir.toPath(), "catalog-").toFile()
        val job = SupervisorJob()
        try {
            // Older snapshots can contain only some of the four collections.
            File(dir, "content_snapshot.json").writeText(
                """{"savedAt":10,"quku":[{"title":"Archived","url":"file:///archived.mp3","index":8}]}"""
            )
            val cold = MutableStateFlow(emptyMap<String, Long>())
            val scope = CoroutineScope(job + Dispatchers.Default)
            val catalog = MusicLibraryCatalog(
                LibrarySnapshotStore(dir), scope, LibraryVisibility(app, scope, cold),
                isNetworkAvailable = { false }, syncFields = { _, _ -> },
                enrichDependents = {}, refreshPlayingFields = {}, reportError = {},
            )
            catalog.fetchAllLists(force = false, eagerNonCritical = true)
            val restored = withTimeout(5000) { catalog.qukuList.first { it.isNotEmpty() }.single() }
            assertEquals("Archived", restored.title)
            cold.value = mapOf(restored.stableKey() to Long.MAX_VALUE)
            withTimeout(5000) { catalog.qukuList.first { it.isEmpty() } }

            assertFalse(catalog.importIfEmpty(BackupLibrary.Quku, listOf(MusicItem(title = "Replacement"))))
            cold.value = emptyMap()
            assertEquals(restored, withTimeout(5000) { catalog.qukuList.first { it.isNotEmpty() }.single() })
        } finally {
            job.cancelAndJoin()
            dir.deleteRecursively()
        }
    }
}
