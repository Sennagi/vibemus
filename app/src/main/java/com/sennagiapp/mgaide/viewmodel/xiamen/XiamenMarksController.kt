package com.sennagiapp.mgaide.viewmodel.xiamen

import com.sennagiapp.mgaide.data.xiamen.XiamenMarkTimes
import android.content.Context
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.model.DishItem
import com.sennagiapp.mgaide.data.model.XiamenMarkedStore
import com.sennagiapp.mgaide.data.model.XiamenMarksStore
import com.sennagiapp.mgaide.data.xiamen.RemoteXiamenMarks
import com.sennagiapp.mgaide.data.xiamen.XiamenMarkChanges
import com.sennagiapp.mgaide.data.xiamen.XiamenMarkSnapshot
import com.sennagiapp.mgaide.data.xiamen.XiamenSyncBackend
import com.sennagiapp.mgaide.data.xiamen.buildXiamenStoreIndex
import com.sennagiapp.mgaide.data.xiamen.cachedXiamenStoreIndex
import com.sennagiapp.mgaide.data.xiamen.mergeSyncedXiamenMarks
import com.sennagiapp.mgaide.data.xiamen.normalizeDeletes
import com.sennagiapp.mgaide.data.xiamen.normalizeMarks
import com.sennagiapp.mgaide.data.xiamen.pruneXiamenDeletesAgainstMarks
import com.sennagiapp.mgaide.data.xiamen.restoreXiamenMarks
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class XiamenMarksController(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private val current = MutableStateFlow(emptyList<XiamenMarkedStore>())
    val marks = current.asStateFlow()

    // Disk reads, updates and publication share this monitor with detail-page toggles.
    private var loadJob: Job? = null
    private var loaded = false
    private var accountGeneration = 0L

    @Synchronized
    fun ensureLoaded(force: Boolean = false) {
        if ((!force && loaded) || loadJob?.isActive == true) return
        val generation = accountGeneration
        loadJob = scope.launch(Dispatchers.IO) {
            synchronized(this@XiamenMarksController) {
                if (generation != accountGeneration) return@launch
                try {
                    current.value = XiamenMarksStore.load(context)
                } catch (e: Exception) {
                    e.printStackTrace()
                } finally {
                    loaded = true
                }
            }
        }
    }

    @Synchronized
    fun alignWithDishes(dishes: List<DishItem>) {
        if (dishes.isEmpty()) return
        val generation = accountGeneration
        ensureLoaded()
        val loading = loadJob
        scope.launch(Dispatchers.IO) {
            try {
                loading?.join()
                val index = buildXiamenStoreIndex(dishes)
                if (index.byNameKey.isEmpty() && index.byNameAddressKey.isEmpty()) return@launch
                synchronized(this@XiamenMarksController) {
                    if (generation != accountGeneration) return@launch
                    val stored = read()
                    val aligned = index.normalizeMarks(stored.marks)
                    val tombstones = index.normalizeDeletes(stored.deletes)
                    if (aligned != stored.marks) {
                        XiamenMarksStore.save(context, aligned)
                        current.value = aligned
                    }
                    if (tombstones != stored.deletes) {
                        XiamenMarksStore.saveDeletes(context, tombstones, updatedAt = System.currentTimeMillis())
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    @Synchronized
    fun update(item: DishItem, favorite: Boolean?, checkedIn: Boolean?) {
        current.value = XiamenMarksStore.update(context, item, favorite, checkedIn)
    }

    @Synchronized
    fun hideOnLogout() {
        accountGeneration++
        loadJob?.cancel()
        loadJob = null
        current.value = emptyList()
    }

    @Synchronized
    fun discardPreviousUserData() {
        hideOnLogout()
        XiamenMarksStore.removeMarksFile(context)
        context.getSharedPreferences(PrefsFiles.XiamenProgress, Context.MODE_PRIVATE).edit().clear().apply()
        context.getSharedPreferences(PrefsFiles.XiamenCloudJson, Context.MODE_PRIVATE).edit().clear().apply()
    }

    @Synchronized
    fun timestamps() = XiamenMarkTimes(XiamenMarksStore.updatedAtOrZero(context), XiamenMarksStore.deletesUpdatedAtOrZero(context))

    private fun read() = XiamenMarkSnapshot(XiamenMarksStore.load(context), XiamenMarksStore.loadDeletes(context))

    private fun persist(changes: XiamenMarkChanges) {
        changes.deletes?.let { XiamenMarksStore.saveDeletes(context, it, changes.deletesAt) }
        changes.marks?.let {
            XiamenMarksStore.save(context, it, changes.marksAt)
            changes.primaryMarksAt?.let { stamp -> XiamenMarksStore.setPrimaryUpdatedAt(context, stamp) }
            current.value = it
        }
    }

    suspend fun applyRemote(
        backend: XiamenSyncBackend,
        remote: RemoteXiamenMarks,
        now: Long,
        // Cloud and LAN compare with timestamps captured before the pull. WebDAV reads them on apply.
        comparedAt: XiamenMarkTimes? = null,
    ) {
        if (!remote.hasSection) return
        withContext(Dispatchers.IO) {
            synchronized(this@XiamenMarksController) {
                val index = if (backend == XiamenSyncBackend.WEBDAV) cachedXiamenStoreIndex(context) else null
                val times = comparedAt ?: timestamps()
                persist(mergeSyncedXiamenMarks(backend, read(), times.marksAt, times.deletesAt, remote, now, index))
            }
        }
    }

    suspend fun restore(remote: RemoteXiamenMarks, now: Long) {
        if (!remote.hasSection) return
        withContext(Dispatchers.IO) {
            synchronized(this@XiamenMarksController) {
                persist(restoreXiamenMarks(remote, cachedXiamenStoreIndex(context), now))
            }
        }
    }

    suspend fun snapshotForSync(): XiamenMarkSnapshot = withContext(Dispatchers.IO) {
        synchronized(this@XiamenMarksController) {
            read().also { current.value = it.marks }
        }
    }

    suspend fun snapshotForWebDav(now: Long): XiamenMarkSnapshot = withContext(Dispatchers.IO) {
        synchronized(this@XiamenMarksController) {
            val stored = read()
            val index = cachedXiamenStoreIndex(context)
            if (index == null) {
                current.value = stored.marks
                return@synchronized stored
            }
            val aligned = index.normalizeMarks(stored.marks)
            val pruned = pruneXiamenDeletesAgainstMarks(aligned, index.normalizeDeletes(stored.deletes))
            if (aligned != stored.marks) XiamenMarksStore.save(context, aligned)
            current.value = aligned
            if (pruned != stored.deletes) {
                XiamenMarksStore.saveDeletes(context, pruned, maxOf(now, pruned.maxOfOrNull { it.deletedAt } ?: 0L))
            }
            XiamenMarkSnapshot(aligned, pruned)
        }
    }
}
