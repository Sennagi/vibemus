package com.sennagiapp.mgaide.download

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class DownloadQueueTest {
    private fun task(id: Int) = DownloadTask(
        id.toString(), "file$id", "file", state = MutableStateFlow(DownloadTaskState.Queued),
        progress = MutableStateFlow(0f), speed = MutableStateFlow(0L), etaSeconds = MutableStateFlow(0),
    )

    @Test fun fiveSlotsQueuedCancellationAndRunningCancellation() = runBlocking {
        val started = mutableListOf<String>()
        val release = CompletableDeferred<Unit>()
        val five = CompletableDeferred<Unit>()
        val next = CompletableDeferred<Unit>()
        val done = CompletableDeferred<DownloadTaskState>()
        val queue = DownloadQueue(this, { task ->
            started += task.id
            if (started.size == 5) five.complete(Unit)
            if (task.id == "6") next.complete(Unit)
            release.await()
        }, {}, { done.complete(it) })
        val tasks = (0..6).map(::task)
        queue.enqueue(tasks, {}, {})
        five.await()
        assertEquals(listOf("0", "1", "2", "3", "4"), started)
        queue.cancel("5")
        queue.cancel("0")
        next.await()
        assertEquals(DownloadTaskState.Cancelled, tasks[5].state.value)
        assertFalse("5" in started)
        release.complete(Unit)
        assertEquals(DownloadTaskState.Success, done.await())
        assertEquals(emptyList<DownloadTask>(), queue.tasks.value)
    }

    @Test fun aFailedWorkerReleasesItsSlot() = runBlocking {
        val drained = CompletableDeferred<Unit>()
        val release = CompletableDeferred<Unit>()
        val queue = DownloadQueue(this, { task ->
            if (task.id == "0") error("test failure")
            release.await()
        }, {}, { drained.complete(Unit) })
        val tasks = (0..5).map(::task)
        queue.enqueue(tasks, {}, {})
        release.complete(Unit)
        drained.await()
        assertEquals(DownloadTaskState.Failed, tasks.first().state.value)
        assertEquals(DownloadTaskState.Success, tasks.last().state.value)
    }
}
