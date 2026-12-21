package com.sennagiapp.mgaide.viewmodel.account

import com.sennagiapp.mgaide.data.model.MgUserProfile
import com.sennagiapp.mgaide.viewmodel.MgMaobaPost
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal fun interface MaobaPageReader {
    suspend fun read(profile: MgUserProfile, page: Int): List<MgMaobaPost>
}

/** A reader and its detail cache belong to one identity. A completed old request cannot repopulate a reset feed. */
internal class MaobaFeed(
    private val scope: CoroutineScope,
    private val newReader: () -> MaobaPageReader,
) {
    private val _posts = MutableStateFlow<List<MgMaobaPost>>(emptyList())
    val posts = _posts.asStateFlow()
    private val _loading = MutableStateFlow(false)
    val loading = _loading.asStateFlow()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _hasMore = MutableStateFlow(true)
    val hasMore = _hasMore.asStateFlow()

    private var uid: String? = null
    private var reader: MaobaPageReader? = null
    private var job: Job? = null
    private var cache: List<MgMaobaPost> = emptyList()
    private var visibleCount = 5
    private var nextPage = 1

    @Synchronized
    fun refresh(profile: MgUserProfile?) {
        identityChanged(profile?.uid)
        if (_loading.value) return
        clearPageWindow()
        load(profile)
    }

    @Synchronized
    fun loadMore(profile: MgUserProfile?) {
        identityChanged(profile?.uid)
        if (_loading.value) return
        visibleCount += 5
        _posts.value = cache.take(visibleCount)
        load(profile)
    }

    /** Caller holds the monitor while assigning the job and capturing its first page. */
    private fun load(profile: MgUserProfile?) {
        if (profile == null) {
            _hasMore.value = false
            _error.value = "请先登录"
            return
        }
        if (!_hasMore.value || cache.size >= visibleCount) return
        uid = profile.uid
        val source = reader ?: newReader().also { reader = it }
        val firstPage = nextPage
        _loading.value = true
        _error.value = null
        val request = scope.launch(start = CoroutineStart.LAZY) {
            val runningJob = checkNotNull(coroutineContext[Job])
            try {
                var page = firstPage
                while (acceptPage(runningJob, source.read(profile, page))) page++
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                synchronized(this@MaobaFeed) {
                    if (job === runningJob) _error.value = failure.message ?: "加载失败"
                }
            } finally {
                synchronized(this@MaobaFeed) {
                    if (job === runningJob) {
                        _loading.value = false
                        job = null
                    }
                }
            }
        }
        job = request
        request.start()
    }

    @Synchronized
    private fun acceptPage(runningJob: Job, fetched: List<MgMaobaPost>): Boolean {
        if (job !== runningJob) return false
        val merged = (cache + fetched).distinctBy { it.id }
        if (merged.size == cache.size) {
            _hasMore.value = false
            return false
        }
        cache = merged
        nextPage++
        _posts.value = merged.take(visibleCount)
        return cache.size < visibleCount
    }

    private fun clearPageWindow() {
        nextPage = 1
        visibleCount = 5
        cache = emptyList()
        _posts.value = emptyList()
        _error.value = null
        _hasMore.value = true
    }

    @Synchronized
    fun identityChanged(nextUid: String?) {
        if (uid != null && uid != nextUid) reset()
    }

    @Synchronized
    fun reset() {
        reader = null
        uid = null
        job?.cancel()
        job = null
        _loading.value = false
        clearPageWindow()
    }
}
