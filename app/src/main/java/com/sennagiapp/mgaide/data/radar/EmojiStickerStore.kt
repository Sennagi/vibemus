package com.sennagiapp.mgaide.data.radar

import android.content.Context
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.network.primaryLink
import com.sennagiapp.mgaide.data.repository.WallpaperRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * 私聊表情包数据源：图库（FanartActivity 同一云端数据）里带「表情包」标签的条目。
 * pid → 图片 URL 的映射带内存 + 磁盘缓存，收发双方各自解析，传输线上只走 pid。
 */
object EmojiStickerStore {

    data class Sticker(val pid: String, val url: String, val title: String)

    private val gson = AppJson.gson
    private val mutex = Mutex()

    @Volatile
    private var cache: List<Sticker> = emptyList()

    private fun cacheFile(context: Context) =
        File(context.applicationContext.filesDir, "radar_emoji_stickers.json")

    /** 当前可用表情（先返回内存/磁盘缓存，无缓存时触发拉取；空列表 = 图库尚未就绪） */
    fun peek(): List<Sticker> = cache

    /**
     * 取表情列表：内存 → 磁盘 → 云端。云端拉取成功后写盘；
     * 云端失败时回退磁盘缓存（保证离线也能发上一次会话里已有的表情）。
     */
    suspend fun load(context: Context): List<Sticker> {
        cache.takeIf { it.isNotEmpty() }?.let { return it }
        return mutex.withLock {
            cache.takeIf { it.isNotEmpty() }?.let { return it }
            val disk = readDisk(context)
            cache = disk
            if (disk.isNotEmpty()) return disk
            withContext(Dispatchers.IO) { fetchRemote(context) }
        }
    }

    /** 强制刷新（表情面板下拉/找不到 pid 时调用） */
    suspend fun refresh(context: Context): List<Sticker> {
        return mutex.withLock {
            withContext(Dispatchers.IO) { fetchRemote(context) }
        }
    }

    /** pid → 图片 URL；本地映射查不到时刷一次云端再试（对端刚更新的表情包） */
    suspend fun resolveUrl(context: Context, pid: String): String? {
        load(context).firstOrNull { it.pid == pid }?.let { return it.url }
        refresh(context).firstOrNull { it.pid == pid }?.let { return it.url }
        return null
    }

    private fun readDisk(context: Context): List<Sticker> {
        return runCatching {
            val f = cacheFile(context)
            if (!f.exists()) return emptyList()
            val type = object : TypeToken<List<Sticker>>() {}.type
            gson.fromJson<List<Sticker>>(f.readText(), type).orEmpty().filter { it.pid.isNotBlank() && it.url.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private suspend fun fetchRemote(context: Context): List<Sticker> {
        // 雷达只加载图库的表情包索引。
        val items = runCatching { WallpaperRepository.fetchEmojiPacks() }.getOrDefault(emptyList())
        val stickers = items.asSequence()
            .filter { "表情包" in (it.tag ?: "") }
            .map { Sticker(pid = it.pid.orEmpty(), url = it.primaryLink().orEmpty(), title = it.title.orEmpty()) }
            .filter { it.pid.isNotBlank() && it.url.isNotBlank() }
            .toList()
        if (stickers.isNotEmpty()) {
            cache = stickers
            runCatching { cacheFile(context).writeText(gson.toJson(stickers)) }
        }
        return stickers
    }
}
