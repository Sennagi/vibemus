package com.sennagiapp.mgaide.viewmodel.cards

import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.model.IdentityCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardExchangeRulesTest {
    @Test fun receivingACardCapturesTheLocalIdentityAndStartsWithPendingLocation() {
        val peer = IdentityCard("peer", "A", "", "", 10, exchangeCity = "旧位置", exchangeLatitude = 1.0)
        val mine = IdentityCard("me", "B", "", "", 15)
        val received = newExchangeRecord(peer, 20, mine)
        assertEquals("peer", received.id)
        assertEquals(20L, received.exchangeDate)
        assertEquals("定位获取中", received.exchangeCity)
        assertNull(received.exchangeLatitude)
        assertNull(received.exchangeLongitude)
        assertEquals(mine, AppJson.gson.fromJson(received.myCardJson, IdentityCard::class.java))
        assertNull(newExchangeRecord(peer, 30, null).myCardJson)
    }

    @Test fun locationAgeAndAccuracyRespectExistingBoundaryValues() {
        val now = 40_000_000L
        assertTrue(isRecentExchangeLocation(now - 21_600_000L, now))
        assertFalse(isRecentExchangeLocation(now - 21_600_001L, now))
        assertTrue(canShareExchangeCoordinates(null))
        assertTrue(canShareExchangeCoordinates(1000f))
        assertFalse(canShareExchangeCoordinates(1001f))
    }
}
