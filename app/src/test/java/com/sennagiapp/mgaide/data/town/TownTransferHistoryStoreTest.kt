package com.sennagiapp.mgaide.data.town

import com.sennagiapp.mgaide.data.local.AppJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class TownTransferHistoryStoreTest {
    @Test fun legacyOutgoingRecordKeepsItsIdentityWhenMergedWithAnotherDevice() {
        val legacyJson = """{"recipientId":"73","amount":"10","timestampMs":123}"""
        val existing = AppJson.gson.fromJson(legacyJson, TownTransferRecord::class.java)
        val duplicate = TownTransferRecord(recipientId = "73", amount = "10", timestampMs = 123)
        val incoming = duplicate.copy(incoming = true)

        assertFalse(existing.incoming)
        assertEquals("憨币", existing.currency)
        assertEquals(duplicate.dedupeKey(), existing.dedupeKey())
        assertEquals(listOf(existing, incoming), TownTransferHistoryStore.mergeRecords(listOf(existing), listOf(duplicate, incoming)))
    }
}
