package com.sennagiapp.mgaide.data.sync

import org.junit.Assert.assertEquals
import org.junit.Test

class FmFavoriteMergeTest {
    private val local = listOf(1, 2)
    private val remote = listOf(3, 4, 5, 6, 7)

    @Test fun missingAndClearedFieldsFollowTimestamps() {
        assertEquals(FmMerge.Keep, resolveFmFavorites(local, null, null, 3, 2, 5, true))
        assertEquals(FmMerge.Clear, resolveFmFavorites(local, null, null, 2, 3, 5, true))
        assertEquals(FmMerge.Clear, resolveFmFavorites(local, emptyList(), remote, 2, 3, 5, true))
    }

    @Test fun legacyAndEqualTimestampsPreserveOrder() {
        assertEquals(FmMerge.Apply(remote, true, false, 5, 3), resolveFmFavorites(local, null, remote, 2, 3, 5, true))
        assertEquals(FmMerge.Apply(local + remote, false, false, 5, 5), resolveFmFavorites(local, remote, null, 3, 3, 5, true))
    }

    @Test fun transportSpecificRecoveryIsPreserved() {
        assertEquals(FmMerge.Apply(remote, false, true, 5, 2), resolveFmFavorites(local, remote, null, 3, 2, 5, true))
        assertEquals(FmMerge.Apply(local, false, false, 5, 5), resolveFmFavorites(local, remote, null, 3, 2, 5, false))
    }
}
