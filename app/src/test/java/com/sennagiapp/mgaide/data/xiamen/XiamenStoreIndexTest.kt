package com.sennagiapp.mgaide.data.xiamen

import com.sennagiapp.mgaide.data.model.DishItem
import com.sennagiapp.mgaide.data.model.XiamenMarkDelete
import com.sennagiapp.mgaide.data.model.XiamenMarkedStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class XiamenStoreIndexTest {
    private fun dish(name: String, address: String, id: String) =
        DishItem(name, "", "", null, null, address = address, shopId = id)

    @Test fun detailUsesNameAndAddressWhileLegacyKeysKeepTheirOriginalLookupOrder() {
        val first = dish("茶·馆", "湖里路 8 号", "first")
        val second = dish("茶馆", "中山路 1 号", "second")
        val index = buildXiamenStoreIndex(listOf(first, second))

        assertEquals("second", index.resolveDish(second.copy(shopId = "")))
        assertEquals("supplied", index.resolveDish(second.copy(shopId = "supplied")))
        assertEquals("second", index.resolveLegacyKey("茶馆|中山路1"))
        assertEquals("first", index.resolveLegacyKey("茶·馆|中山路 1 号"))
        assertEquals("unknown", index.resolveLegacyKey("  unknown  "))
        assertNull(index.resolveDish(dish("新店", "", "")))
    }

    @Test fun persistedIndexPreservesFirstMarkAndNewestTombstonePerCanonicalId() {
        val index = requireNotNull(decodeXiamenStoreIndex(
            """{"byNameKey":{"旧名":"s42","":"ignored"},"byNameAddressKey":{}}"""
        ))
        val old = XiamenMarkedStore("旧名", favorite = true, updatedAt = 9L)
        val same = XiamenMarkedStore("s42", checkedIn = true, updatedAt = 8L)
        assertEquals(listOf(old.copy(shopId = "s42")), index.normalizeMarks(listOf(old, same)))
        assertEquals(listOf(XiamenMarkDelete("s42", 12)), index.normalizeDeletes(
            listOf(XiamenMarkDelete("旧名", 10), XiamenMarkDelete("s42", 12))
        ))
        assertNull(decodeXiamenStoreIndex("""{"byNameKey":{"":"s42"}}"""))
    }
}
