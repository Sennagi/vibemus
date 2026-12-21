package com.sennagiapp.mgaide.viewmodel.account

import com.sennagiapp.mgaide.data.model.MgUserProfile
import com.sennagiapp.mgaide.viewmodel.MgMaobaPost
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MaobaFeedTest {
    private fun post(id: String) = MgMaobaPost(id, id, "", null, null, null, emptyList(), "")

    @Test fun showsFiveAtATimeAndStopsAfterDuplicateOnlyPage() = runBlocking {
        val requests = mutableListOf<Int>()
        val profile = MgUserProfile("test", "Test", null)
        val feed = MaobaFeed(this) {
            MaobaPageReader { _, page ->
                requests += page
                if (page == 1) (1..7).map { post(it.toString()) } else listOf(post("7"))
            }
        }
        feed.refresh(profile)
        yield()
        assertEquals((1..5).map { it.toString() }, feed.posts.value.map { it.id })
        feed.loadMore(profile)
        yield()
        assertEquals((1..7).map { it.toString() }, feed.posts.value.map { it.id })
        assertEquals(listOf(1, 2), requests)
        assertFalse(feed.hasMore.value)
    }

    @Test fun lateResponseFromPreviousIdentityCannotReplaceTheNewFeed() = runBlocking {
        val entered = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val newUid = "new"
        val feed = MaobaFeed(this) {
            MaobaPageReader { profile, _ ->
                if (profile.uid != newUid) {
                    entered.complete(Unit)
                    withContext(NonCancellable) { release.await() }
                }
                (1..5).map { post("${profile.uid}-$it") }
            }
        }
        feed.refresh(MgUserProfile("old", "Old", null))
        entered.await()
        feed.identityChanged(newUid)
        feed.refresh(MgUserProfile(newUid, "New", null))
        yield()
        release.complete(Unit)
        yield()
        assertEquals((1..5).map { "new-$it" }, feed.posts.value.map { it.id })
        assertFalse(feed.loading.value)
    }
}
