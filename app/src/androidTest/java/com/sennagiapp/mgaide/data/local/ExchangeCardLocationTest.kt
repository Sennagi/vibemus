package com.sennagiapp.mgaide.data.local

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExchangeCardLocationTest {
    @Test fun missingFixPreservesCoordinatesButAResolvedCoarseFixCanClearThem() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val dao = db.identityCardDao()
            val pending = "定位获取中"
            val entry = IdentityCardEntity(cardId = "peer", name = "A", avatar = "", signature = "",
                exchangeDate = 10, exchangeCity = pending, exchangeLatitude = 24.0, exchangeLongitude = 118.0)
            dao.insertAll(listOf(entry, entry.copy(exchangeDate = 20)))

            dao.completePendingLocation("peer", 10, pending, "未知地点", null, null, keepCoordinates = true, updatedAt = 120)
            val missing = checkNotNull(dao.findByCardIdAndDate("peer", 10))
            assertEquals("未知地点", missing.exchangeCity)
            assertEquals(24.0, missing.exchangeLatitude!!, 0.0)
            assertEquals(118.0, missing.exchangeLongitude!!, 0.0)

            dao.completePendingLocation("peer", 20, pending, "厦门", null, null, keepCoordinates = false, updatedAt = 140)
            val coarse = checkNotNull(dao.findByCardIdAndDate("peer", 20))
            assertEquals("厦门", coarse.exchangeCity)
            assertNull(coarse.exchangeLatitude)
            assertNull(coarse.exchangeLongitude)
        } finally {
            db.close()
        }
    }

    @Test fun lateLocationOnlyUpdatesTheMatchingPendingExchange() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val dao = db.identityCardDao()
            val pending = "定位获取中"
            val card = IdentityCardEntity(cardId = "peer", name = "A", avatar = "", signature = "",
                exchangeDate = 11, exchangeCity = pending, myCardJson = "snapshot")
            dao.insertAll(listOf(card, card.copy(exchangeDate = 12, exchangeCity = "用户编辑")))
            suspend fun resolve(date: Long) = dao.completePendingLocation("peer", date, pending, "厦门", 24.0, 118.0, keepCoordinates = false, updatedAt = 200)

            assertEquals(1, resolve(11))
            assertEquals(0, resolve(11))
            assertEquals(0, resolve(12))
            assertEquals("用户编辑", dao.findByCardIdAndDate("peer", 12)?.exchangeCity)
            val updated = checkNotNull(dao.findByCardIdAndDate("peer", 11))
            assertEquals("厦门", updated.exchangeCity)
            assertEquals("snapshot", updated.myCardJson)
            assertEquals(200L, updated.updatedAt)
            dao.deleteByCardIdAndDate("peer", 11)
            assertEquals(0, resolve(11))
            assertNull(dao.findByCardIdAndDate("peer", 11))
        } finally {
            db.close()
        }
    }
}
