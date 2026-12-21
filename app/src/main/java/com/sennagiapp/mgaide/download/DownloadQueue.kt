package com.sennagiapp.mgaide.download

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.yield

/** Queue transitions run on the supplied serial scope. The worker dispatches file I/O separately. */
internal class DownloadQueue(
    private val scope: CoroutineScope,
    private val execute: suspend (DownloadTask) -> Unit,
    private val completed: (DownloadTask) -> Unit,
    private val drained: (DownloadTaskState) -> Unit,
) {
    private val slots = Semaphore(5)
    private val jobs = mutableMapOf<String, Job>()
    private val activeTasks = MutableStateFlow<List<DownloadTask>>(emptyList())
    val tasks = activeTasks.asStateFlow()

    fun enqueue(batch: List<DownloadTask>, accepted: () -> Unit, onSuccess: () -> Unit) {
        scope.launch {
            if (batch.isEmpty() || activeTasks.value.any { it.id == batch.first().id }) return@launch
            val added = batch.filter { candidate -> activeTasks.value.none { it.id == candidate.id } }
            activeTasks.value += added
            accepted()
            var successes = 0
            for (task in added) {
                val previous = jobs[task.id]
                val job = scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    try {
                        yield()
                        // A cancelled writer may still be closing its stream for this file.
                        previous?.join()
                        slots.withPermit {
                            task.state.value = DownloadTaskState.Downloading
                            execute(task)
                        }
                        task.state.value = DownloadTaskState.Success
                        task.progress.value = 1f
                        task.speed.value = 0L
                        task.etaSeconds.value = 0
                        completed(task)
                        successes++
                        if (successes == added.size) onSuccess()
                    } catch (cancelled: CancellationException) {
                        task.state.value = DownloadTaskState.Cancelled
                        throw cancelled
                    } catch (error: Exception) {
                        task.state.value = DownloadTaskState.Failed
                        com.sennagiapp.mgaide.data.local.CrashLogHelper.trace(
                            "download", "failed", "${task.title} | ${error.javaClass.simpleName}: ${error.message}"
                        )
                        error.printStackTrace()
                    } finally {
                        if (jobs[task.id] === coroutineContext[Job]) jobs.remove(task.id)
                        if (activeTasks.value.any { it === task }) {
                            activeTasks.value = activeTasks.value.filterNot { it === task }
                            if (activeTasks.value.isEmpty()) drained(task.state.value)
                        }
                    }
                }
                if (!job.isCompleted) jobs[task.id] = job
            }
        }
    }

    fun cancel(id: String) {
        scope.launch {
            val task = activeTasks.value.firstOrNull { it.id == id } ?: return@launch
            task.state.value = DownloadTaskState.Cancelled
            activeTasks.value = activeTasks.value.filterNot { it === task }
            jobs[id]?.cancel()
            if (activeTasks.value.isEmpty()) drained(DownloadTaskState.Cancelled)
        }
    }
}
