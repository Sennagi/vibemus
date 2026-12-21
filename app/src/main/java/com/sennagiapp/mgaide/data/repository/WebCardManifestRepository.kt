package com.sennagiapp.mgaide.data.repository

import android.content.Context
import com.google.gson.Gson
import com.sennagiapp.mgaide.data.model.parseWebCardManifestOrNull
import com.sennagiapp.mgaide.data.model.WebCardManifest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import com.sennagiapp.mgaide.data.network.AppHttp
import com.sennagiapp.mgaide.data.local.AppJson

class WebCardManifestRepository(private val context: Context) {
    private val gson = AppJson.gson
    private val httpClient = AppHttp.client

    private fun cacheFileFor(url: String): File {
        val dir = File(context.filesDir, "web_card_cache")
        dir.mkdirs()
        val safe = url.hashCode().toString()
        return File(dir, "manifest_$safe.json")
    }

    data class ManifestFetch(
        val manifest: WebCardManifest?,
        val rawJson: String?
    )

    suspend fun getManifest(url: String): WebCardManifest? = fetchManifest(url).manifest

    suspend fun getCachedManifest(url: String): ManifestFetch? = withContext(Dispatchers.IO) {
        val cacheFile = cacheFileFor(url)
        val cached = readCacheOrNull(cacheFile)
        if (cached == null) null else ManifestFetch(manifest = cached.manifest, rawJson = cached.rawJson)
    }

    private fun buildFetchUrl(originalUrl: String): String {
        // Some CDNs are aggressively cached. Add a cache-busting query parameter for known CDN hosts
        // while keeping the cache key stable (based on originalUrl).
        val httpUrl = originalUrl.toHttpUrlOrNull() ?: return originalUrl
        val host = httpUrl.host
        val shouldBust = host.endsWith("lightxi.com") || host.contains("cdn")
        if (!shouldBust) return originalUrl
        return httpUrl.newBuilder()
            .addQueryParameter("_ts", System.currentTimeMillis().toString())
            .build()
            .toString()
    }

    suspend fun fetchManifest(url: String): ManifestFetch = withContext(Dispatchers.IO) {
        val cacheFile = cacheFileFor(url)
        val cached = readCacheOrNull(cacheFile)

        val fetchUrl = buildFetchUrl(url)
        val req = Request.Builder()
            .url(fetchUrl)
            .get()
            .header("Cache-Control", "no-cache")
            .header("Pragma", "no-cache")
            .build()

        val fetched = runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            }
        }.getOrNull()

        if (fetched.isNullOrBlank()) {
            return@withContext ManifestFetch(manifest = cached?.manifest, rawJson = cached?.rawJson)
        }

        val manifest = parseWebCardManifestOrNull(fetched, gson)
        if (manifest == null) {
            return@withContext ManifestFetch(manifest = cached?.manifest, rawJson = fetched)
        }

        val now = System.currentTimeMillis()
        val wrapper = CachedManifest(
            fetchedAt = now,
            rawJson = fetched,
            manifest = manifest
        )
        writeCache(cacheFile, wrapper)
        ManifestFetch(manifest = manifest, rawJson = fetched)
    }

    private fun readCacheOrNull(file: File): CachedManifest? {
        if (!file.exists()) return null
        return runCatching {
            val raw = file.readText()
            gson.fromJson(raw, CachedManifestSurrogate::class.java)
        }.getOrNull()?.toCachedManifest(gson)
    }

    private fun writeCache(file: File, cached: CachedManifest) {
        runCatching {
            val surrogate = CachedManifestSurrogate(
                fetchedAt = cached.fetchedAt,
                rawJson = cached.rawJson
            )
            file.writeText(gson.toJson(surrogate))
        }
    }

    private data class CachedManifest(
        val fetchedAt: Long,
        val rawJson: String,
        val manifest: WebCardManifest
    )

    private data class CachedManifestSurrogate(
        val fetchedAt: Long = 0L,
        val rawJson: String? = null
    ) {
        fun toCachedManifest(gson: Gson): CachedManifest? {
            val raw = rawJson?.takeIf { it.isNotBlank() } ?: return null
            val manifest = parseWebCardManifestOrNull(raw, gson) ?: return null
            return CachedManifest(
                fetchedAt = fetchedAt,
                rawJson = raw,
                manifest = manifest
            )
        }
    }
}
