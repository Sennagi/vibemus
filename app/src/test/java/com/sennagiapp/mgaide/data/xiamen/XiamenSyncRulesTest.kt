package com.sennagiapp.mgaide.data.xiamen

import com.sennagiapp.mgaide.data.model.XiamenMarkDelete
import com.sennagiapp.mgaide.data.model.XiamenMarkedStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class XiamenSyncRulesTest {
    private val empty = XiamenMarkSnapshot(emptyList(), emptyList())
    private val plain = RemoteXiamenMarks(null, null, null, null, 0, 0)

    @Test fun cloudAndLanPreferLegacyIdsWhileWebDavPrefersFullRecords() {
        val mark = XiamenMarkedStore("full", favorite = true, updatedAt = 10)
        val remote = plain.copy(ids = listOf("legacy"), marks = listOf(mark), updatedAt = 10)
        val legacy = XiamenMarkedStore("legacy", checkedIn = true, updatedAt = 10)
        for (backend in listOf(XiamenSyncBackend.CLOUD, XiamenSyncBackend.LAN)) {
            val changes = mergeSyncedXiamenMarks(backend, empty, 0, 0, remote, 30)
            assertEquals(listOf(legacy), changes.marks)
            assertEquals(if (backend == XiamenSyncBackend.CLOUD) 10L else 30L, changes.primaryMarksAt)
        }
        val dav = mergeSyncedXiamenMarks(XiamenSyncBackend.WEBDAV, empty, 0, 0, remote, 30)
        assertEquals(listOf(mark), dav.marks)
        assertEquals(10L, dav.marksAt)
    }

    @Test fun newerLocalMarkSurvivesOldDeleteAndCheckInAndFavoriteAreMerged() {
        val mark = XiamenMarkedStore("s", favorite = true, updatedAt = 11)
        val incoming = plain.copy(
            marks = listOf(XiamenMarkedStore("s", checkedIn = true, updatedAt = 8)),
            deletes = listOf(XiamenMarkDelete("s", 10)), updatedAt = 8, deletesUpdatedAt = 10,
        )
        val result = mergeSyncedXiamenMarks(XiamenSyncBackend.WEBDAV, XiamenMarkSnapshot(listOf(mark), emptyList()), 11, 0, incoming, 15)
        assertEquals(listOf(mark.copy(checkedIn = true)), result.marks)
        assertNull(result.deletes)
    }

    @Test fun emptyUndatedLanListsAreAbsentButDatedFullClearIsApplied() {
        val local = XiamenMarkSnapshot(listOf(XiamenMarkedStore("s", favorite = true, updatedAt = 7)), emptyList())
        val noSections = plain.copy(ids = emptyList(), marks = emptyList(), deletes = emptyList())
        assertEquals(XiamenMarkChanges(), mergeSyncedXiamenMarks(XiamenSyncBackend.LAN, local, 7, 0, noSections, 15))
        val clear = plain.copy(marks = emptyList(), updatedAt = 10)
        assertEquals(emptyList<XiamenMarkedStore>(), mergeSyncedXiamenMarks(XiamenSyncBackend.LAN, local, 7, 0, clear, 15).marks)
    }

    @Test fun restoringOnlyDeletesPreservesMarksAndDeleteWinsAnEqualTimestamp() {
        val deletion = XiamenMarkDelete("s", 11)
        val deletionOnly = restoreXiamenMarks(plain.copy(deletes = listOf(deletion)), null, 20)
        assertNull(deletionOnly.marks)
        assertEquals(listOf(deletion), deletionOnly.deletes)
        assertEquals(20L, deletionOnly.deletesAt)
        val restore = restoreXiamenMarks(plain.copy(
            marks = listOf(XiamenMarkedStore("s", favorite = true, updatedAt = 11)),
            deletes = listOf(deletion), updatedAt = 11,
        ), null, 20)
        assertEquals(emptyList<XiamenMarkedStore>(), restore.marks)
        assertEquals(11L, restore.marksAt)
    }
}
