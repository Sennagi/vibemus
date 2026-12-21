package com.sennagiapp.mgaide.data.repository

import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.network.AppHttp
import com.sennagiapp.mgaide.data.network.CloudWallpaperItem
import com.sennagiapp.mgaide.data.network.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Request

internal object WallpaperRepository {
    private const val EmojiPacksUrl = "https://cdn.lightxi.com/cloudreve/uploads/2026/03/12/15PAfhCz_tremoji.json"
    private const val ComicsUrl = "https://cdn.lightxi.com/cloudreve/uploads/2026/03/12/w5nxNtou_trcomic.json"
    private val listType = object : TypeToken<List<CloudWallpaperItem>>() {}.type

    suspend fun fetchCollection(): List<CloudWallpaperItem> = coroutineScope {
        val base = async { runCatching { RetrofitClient.apiService.getWallpaperCollection() }.getOrDefault(emptyList()) }
        val emojis = async { fetchEmojiPacks() }
        val comics = async { fetchSupplement(ComicsUrl) }
        base.await() + emojis.await() + comics.await()
    }

    suspend fun fetchEmojiPacks(): List<CloudWallpaperItem> = fetchSupplement(EmojiPacksUrl)

    private suspend fun fetchSupplement(url: String): List<CloudWallpaperItem> = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(url).build()
        AppHttp.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use emptyList()
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return@use emptyList()
            runCatching { AppJson.gson.fromJson<List<CloudWallpaperItem>>(body, listType) }.getOrDefault(emptyList())
        }
    }
}
