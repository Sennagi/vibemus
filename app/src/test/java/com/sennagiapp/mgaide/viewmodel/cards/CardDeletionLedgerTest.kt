package com.sennagiapp.mgaide.viewmodel.cards

import com.sennagiapp.mgaide.viewmodel.MvExchangedCardDelete
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CardDeletionLedgerTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun legacyAndExactExchangeMarkersSurviveReloadAndRetry() = runBlocking {
        val file = File(folder.root, "exchanged_cards_deleted.json")
        file.writeText("""[{"id":"peer","deletedAt":10}]""")
        val ledger = CardDeletionLedger(folder.root)
        val legacy = MvExchangedCardDelete("peer", deletedAt = 10)
        val record = MvExchangedCardDelete("peer", exchangeDate = 5, deletedAt = 20)
        val stamp = 1_700_000_000_000L

        ledger.merge(listOf(record.copy(deletedAt = 11), record), stamp)
        ledger.merge(listOf(record), stamp)
        assertEquals(listOf(record, legacy), CardDeletionLedger(folder.root).read())
        assertEquals(stamp, ledger.updatedAt())
        ledger.clear()
        assertFalse(file.exists())
        assertFalse(File(folder.root, "exchanged_cards_deleted.json.bak").exists())
    }

    @Test fun racingDeletesKeepBothRecordsAndDiskKeepsTheNewest800() = runBlocking {
        val ledger = CardDeletionLedger(folder.root)
        val entries = (1L..798L).map { MvExchangedCardDelete("peer", it, it) }
        ledger.merge(entries, 0L)
        coroutineScope {
            for (time in 799L..801L) launch(Dispatchers.Default) {
                ledger.merge(listOf(MvExchangedCardDelete("peer", time, time)), 0L)
            }
        }
        val persisted = ledger.read()
        assertEquals((801L downTo 2L).toList(), persisted.map { it.exchangeDate })
    }
}
