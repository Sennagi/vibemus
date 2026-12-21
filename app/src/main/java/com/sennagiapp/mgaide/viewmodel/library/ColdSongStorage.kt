package com.sennagiapp.mgaide.viewmodel.library

import android.app.Application
import android.content.Context
import com.sennagiapp.mgaide.data.local.AppDispatchers
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.viewmodel.ColdStorageEntry
import java.util.HashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal class ColdSongStorage(
    app: Application,
    private val scope: CoroutineScope,
    private val removeFromPlayback: suspend (String) -> Unit,
    private val lookupItems: () -> Sequence<MusicItem>,
) {
    private val prefs = app.getSharedPreferences(PrefsFiles.Music, Context.MODE_PRIVATE)
    private val deadlines = MutableStateFlow<Map<String, Long>>(emptyMap())
    val coldStorage: StateFlow<Map<String, Long>> = deadlines.asStateFlow()
    private val savedItems = mutableMapOf<String, MusicItem>()
    private val timers = mutableMapOf<String, Job>()

    fun coldStorageSong(item: MusicItem, unlockTime: Long) {
        scope.launch(Dispatchers.IO) {
            val key = item.stableKey()
            synchronized(this@ColdSongStorage) {
                savedItems[key] = item
                deadlines.value = deadlines.value + (key to unlockTime)
                prefs.edit().putLong("cold_storage_$key", unlockTime)
                    .putString("cold_storage_item_$key", AppJson.gson.toJson(item)).apply()
                scheduleUnlock(key, unlockTime)
            }
            removeFromPlayback(key)
        }
    }

    fun isColdStored(item: MusicItem): Boolean =
        (coldStorage.value[item.stableKey()] ?: 0L) > System.currentTimeMillis()

    // The caller holds the storage lock. A previous timer must not remove a renewed freeze.
    private fun scheduleUnlock(key: String, until: Long) {
        timers.remove(key)?.cancel()
        val remaining = until - System.currentTimeMillis()
        if (remaining <= 0) return
        timers[key] = scope.launch(Dispatchers.IO) {
            delay(remaining)
            synchronized(this@ColdSongStorage) {
                if (deadlines.value[key] == until) {
                    timers.remove(key)
                    remove(key)
                }
            }
        }
    }

    fun loadColdStorage() {
        // ⚠️ 低优先级：冷启动时要把整份冷数据（每条含一个完整 MusicItem 的 Gson JSON）
        // 读出来并反序列化，是启动期最重的一笔之一。走 BackgroundIo 后它只在 CPU 有空时
        // 抢核 —— 用户滑动优先，不动时照常跑完。
        scope.launch(AppDispatchers.BackgroundIo) {
            synchronized(this@ColdSongStorage) { restore() }
        }
    }

    private fun restore() {
        val now = System.currentTimeMillis()
        val stored = prefs.all
        val restored = mutableMapOf<String, Long>()
        val expired = prefs.edit()
        for ((name, value) in stored) {
            if (!name.startsWith("cold_storage_") || value !is Long) continue
            val key = name.removePrefix("cold_storage_")
            if (key.isBlank() || value <= now) {
                expired.remove(name).remove("cold_storage_item_$key")
                savedItems.remove(key)
                timers.remove(key)?.cancel()
                continue
            }
            restored[key] = value
            (stored["cold_storage_item_$key"] as? String)?.let { json ->
                runCatching { AppJson.gson.fromJson(json, MusicItem::class.java) }.getOrNull()
                    ?.let { savedItems[key] = it }
            }
            scheduleUnlock(key, value)
        }
        expired.apply()
        deadlines.value = restored
    }

    @Synchronized
    fun unfreezeColdStorage(stableKey: String) {
        if (stableKey !in deadlines.value) return
        timers.remove(stableKey)?.cancel()
        remove(stableKey)
    }

    private fun remove(stableKey: String) {
        savedItems.remove(stableKey)
        deadlines.value = deadlines.value - stableKey
        prefs.edit().remove("cold_storage_$stableKey").remove("cold_storage_item_$stableKey").apply()
    }

    @Synchronized
    fun coldStorageEntriesSnapshot(): List<ColdStorageEntry> {
        val cold = deadlines.value
        if (cold.isEmpty()) return emptyList()
        val byKey = HashMap<String, MusicItem>()
        val pool = lookupItems()
        for (item in pool) byKey.putIfAbsent(item.stableKey(), item)
        return cold.map { (key, time) ->
            val item = savedItems[key] ?: byKey[key] ?: MusicItem(title = "未知歌曲")
            ColdStorageEntry(key, item, time)
        }.sortedBy { it.unlockTime }
    }
}
