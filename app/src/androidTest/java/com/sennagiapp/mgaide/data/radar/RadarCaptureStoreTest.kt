package com.sennagiapp.mgaide.data.radar

import android.content.Context
import android.content.ContextWrapper
import androidx.test.platform.app.InstrumentationRegistry
import com.sennagiapp.mgaide.data.local.AppJson
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RadarCaptureStoreTest {
    private val target = InstrumentationRegistry.getInstrumentation().targetContext
    @get:Rule val directory = TemporaryFolder(target.cacheDir)
    private val context = object : ContextWrapper(target) {
        override fun getApplicationContext(): Context = this
        override fun getFilesDir(): File = directory.root
    }
    private val store = RadarCaptureStore

    @After fun restoreApplicationMirror() {
        store.load(target)
    }

    private fun assertStored(expected: List<RadarCaptureRecord>) {
        assertEquals(expected, store.records.value)
        val json = File(context.filesDir, "radar_captures.json").readText()
        assertEquals(expected, AppJson.gson.fromJson(json, Array<RadarCaptureRecord>::class.java).toList())
    }

    @Test fun repeatedSyncKeysKeepOneRecordAndRespectDeletionTime() {
        val local = RadarCaptureRecord("peer", 50, "本机")
        val deleted = RadarCaptureRecord("peer", 100)
        val latest = RadarCaptureRecord("peer", 300, "首次同步")
        store.mergeFromSync(context, listOf(local, deleted))
        val batch = listOf(deleted, latest, latest.copy(city = "重复"), local.copy(city = "远端"))
        val stone = RadarCaptureDeleteTombstone(deleted.recordKey(), deleted.capturedAt)
        val expected = listOf(latest, local)

        assertEquals(expected, store.mergeFromSync(context, batch, listOf(stone)))
        assertStored(expected)
        assertEquals(listOf(stone), store.exportTombstones(context))
        assertEquals(expected, store.mergeFromSync(context, batch))
        assertStored(expected)
    }

    @Test fun deletingCaptureFromFasterClockSupersedesStaleTombstoneAndSurvivesRetry() {
        val future = RadarCaptureRecord("peer", System.currentTimeMillis() + 60_000)
        val stale = RadarCaptureDeleteTombstone(future.recordKey(), future.capturedAt - 1)
        val settled = RadarCaptureDeleteTombstone(RadarCaptureRecord("other", 10).recordKey(), 12)
        val remote = listOf(future)
        val remoteStones = listOf(stale, settled)
        assertEquals(remote, store.mergeFromSync(context, remote, remoteStones))
        assertStored(remote)

        assertTrue(store.deleteRecords(context, setOf(future.recordKey())).isEmpty())
        val deletion = store.exportTombstones(context).single { it.key == future.recordKey() }
        assertTrue(deletion.deletedAt >= future.capturedAt)
        assertTrue(store.mergeFromSync(context, remote, remoteStones).isEmpty())
        assertStored(emptyList())

        store.deleteRecords(context, setOf(future.recordKey(), settled.key))
        assertEquals(setOf(deletion, settled), store.exportTombstones(context).toSet())
    }

    @Test fun backupKeepsExistingOrderAndCountsEachNewKeyOnce() {
        File(context.filesDir, "radar_captures.json").writeText(
            """[{"uid":"peer","capturedAt":50,"city":"本机","name":"旧格式字段"}]"""
        )
        val local = RadarCaptureRecord("peer", 50, "本机")
        val first = RadarCaptureRecord("peer", 100, "先导入")
        val later = RadarCaptureRecord("second", 300)
        val batch = listOf(local.copy(city = "备份"), first, first.copy(city = "重复"), later)
        val expected = listOf(local, first, later)

        assertEquals(2, store.importBackup(context, batch))
        assertStored(expected)
        assertEquals(0, store.importBackup(context, batch))
        assertStored(expected)
    }

    @Test fun failedBackupWritePreservesStoredRecordsAndCanBeRetried() {
        val local = RadarCaptureRecord("local", 50)
        val incoming = RadarCaptureRecord("other", 100)
        assertEquals(1, store.importBackup(context, listOf(local)))

        val blocked = directory.newFolder("radar_captures.json.tmp")
        val blocker = File(blocked, "occupied").apply { writeText("test") }
        assertEquals(0, store.importBackup(context, listOf(incoming)))
        assertStored(listOf(local))

        check(blocker.delete() && blocked.delete())
        assertEquals(1, store.importBackup(context, listOf(incoming)))
        assertStored(listOf(local, incoming))
    }

    @Test fun lateAddressResultPreservesNewCapturesAndDoesNotRestoreDeletedOnes() = runBlocking {
        val kept = RadarCaptureRecord("kept", 100, "泉州市", 24.9, 118.6)
        val removed = RadarCaptureRecord("removed", 200, "福州市", 26.1, 119.3)
        store.mergeFromSync(context, listOf(kept, removed))
        lateinit var added: RadarCaptureRecord

        val result = resolveWhile {
            added = store.record(context, "new").single { it.uid == "new" }
            store.deleteRecords(context, setOf(removed.recordKey()))
        }

        val expected = listOf(added, kept.copy(city = detailedAddress))
        assertEquals(expected, result)
        assertStored(expected)
        assertEquals(removed.recordKey(), store.exportTombstones(context).single().key)
    }

    @Test fun clearingTheAccountDiscardsPendingAddressesEvenWhenKeysAndCoordinatesRecur() = runBlocking {
        val old = RadarCaptureRecord("peer", 100, "泉州市", 24.9, 118.6)
        val replacement = old.copy(city = "新城市")
        store.mergeFromSync(context, listOf(old))

        val result = resolveWhile {
            store.clearAll(context)
            store.importBackup(context, listOf(replacement))
        }

        assertEquals(listOf(replacement), result)
        assertStored(listOf(replacement))
    }

    private val detailedAddress = "泉州市测试路"

    private suspend fun resolveWhile(change: suspend () -> Unit): List<RadarCaptureRecord> = coroutineScope {
        val lookupStarted = CompletableDeferred<Unit>()
        val releaseLookup = CompletableDeferred<Unit>()
        val result = async {
            store.upgradeRoughAddresses(context) { _, _ ->
                lookupStarted.complete(Unit)
                withTimeout(10_000) { releaseLookup.await() }
                detailedAddress
            }
        }
        try {
            withTimeout(10_000) { lookupStarted.await() }
            change()
        } finally {
            releaseLookup.complete(Unit)
        }
        result.await()
    }
}
