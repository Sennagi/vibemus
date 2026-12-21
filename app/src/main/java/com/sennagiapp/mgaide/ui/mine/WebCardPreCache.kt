package com.sennagiapp.mgaide.ui.mine

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonParser
import com.sennagiapp.mgaide.data.model.WebCardManifest
import com.sennagiapp.mgaide.data.model.parseWebCardManifestOrNull
import com.sennagiapp.mgaide.data.model.resolvePrimaryImageUrl
import com.sennagiapp.mgaide.data.repository.WebCardManifestRepository
import com.sennagiapp.mgaide.webcard.WebCardDefaults
import com.sennagiapp.mgaide.webcard.cacheImage
import com.sennagiapp.mgaide.webcard.normalizeWebCardLink
import com.sennagiapp.mgaide.webcard.webCardImageFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * 首次启动（以及后续启动中遇到尚未缓存的卡面）自动把云端所有卡面图片
 * （背景图 + 各图层图）下载并写入本地 web_card_image 缓存。
 *
 * 这与 MineIdentityCard 加载卡面时使用的本地缓存路径完全一致：
 * 命中后 resolveCachedImageUrl 直接返回本地文件，交换/兑换/记录等所有
 * 展示卡面的页面都能秒加载，即使该卡面尚未被解锁。
 */
object WebCardPreCache {
    private const val MaxConcurrency = 4

    suspend fun preCacheAllCardImages(context: Context) = withContext(Dispatchers.IO) {
        val gson = AppJson.gson
        val repo = WebCardManifestRepository(context)
        val fetched = runCatching { repo.fetchManifest(WebCardDefaults.DefaultManifestUrl) }.getOrNull() ?: return@withContext
        val raw = fetched.rawJson ?: return@withContext
        val manifests = parseAllWebCardManifests(raw, gson)
        if (manifests.isEmpty()) return@withContext

        // 收集所有需要缓存的图片 URL（背景图 + 各图层图），去重。
        val urls = LinkedHashSet<String>()
        for (m in manifests) {
            val bg = m.resolvePrimaryImageUrl()?.takeIf { it.isNotBlank() }?.let { normalizeWebCardLink(it) }
            if (bg != null) urls.add(bg)
            m.layers?.forEach { layer ->
                val img = layer?.image?.takeIf { it.isNotBlank() }?.let { normalizeWebCardLink(it) }
                if (img != null) urls.add(img)
            }
        }
        if (urls.isEmpty()) return@withContext

        val sem = Semaphore(MaxConcurrency)
        urls.map { url ->
            async {
                sem.withPermit {
                    // 已缓存则跳过，避免每次启动重复下载。
                    val file = webCardImageFile(context, url)
                    if (file.exists() && file.length() > 0L) return@withPermit
                    val bytes = runCatching { mineHttpGetBytes(url) }.getOrNull()
                    if (bytes != null && bytes.isNotEmpty()) cacheImage(context, url, bytes)
                }
            }
        }.awaitAll()
    }

    private fun parseAllWebCardManifests(rawJson: String, gson: Gson): List<WebCardManifest> {
        val root = runCatching { JsonParser().parse(rawJson) }.getOrNull() ?: return emptyList()
        val out = ArrayList<WebCardManifest>()
        fun addObj(obj: com.google.gson.JsonObject) {
            val m = runCatching { gson.fromJson(obj, WebCardManifest::class.java) }.getOrNull() ?: return
            if (m.id.isNullOrBlank() && m.baseImage.isNullOrBlank() && m.layers.isNullOrEmpty()) return
            out.add(m)
        }
        when {
            root.isJsonObject -> {
                val obj = root.asJsonObject
                val cards = runCatching { obj.getAsJsonArray("cards") }.getOrNull()
                if (cards != null) {
                    for (el in cards) {
                        val item = runCatching { el.asJsonObject }.getOrNull() ?: continue
                        val manifestObj = item.get("manifest")?.let { runCatching { it.asJsonObject }.getOrNull() } ?: item
                        addObj(manifestObj)
                    }
                } else {
                    addObj(obj)
                }
            }
            root.isJsonArray -> {
                for (el in root.asJsonArray) {
                    val obj = runCatching { el.asJsonObject }.getOrNull() ?: continue
                    val manifestObj = obj.get("manifest")?.let { runCatching { it.asJsonObject }.getOrNull() } ?: obj
                    addObj(manifestObj)
                }
            }
        }
        return out
    }
}
