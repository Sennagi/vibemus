package com.sennagiapp.mgaide.ui.mine

import org.junit.Assert.assertEquals
import org.junit.Test

class MineWidgetOrderTest {
    @Test fun addingAndRemovingKeepRelativeOrderOfSurvivingInstances() {
        val oldIds = listOf("history", "note", "history#2")
        val ids = listOf("history", "history#2", "city")
        assertEquals(listOf(1, 0, 2), remapMineWidgetOrder(oldIds, ids, listOf(2, 1, 0)))
    }

    @Test fun staleIndicesAndDuplicatesStillPlaceEveryCellExactlyOnce() {
        assertEquals(listOf(1, 0), remapMineWidgetOrder(listOf("a", "b"), listOf("a", "b"), listOf(3, 1, 1, -1)))
    }
}
