package com.sennagiapp.mgaide.viewmodel.library

import com.google.gson.JsonElement
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.library.incrementalAlbumList
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.model.AlbumAsset
import com.sennagiapp.mgaide.data.model.AlbumData
import com.sennagiapp.mgaide.data.model.AlbumEntry
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.model.VideoItem
import com.sennagiapp.mgaide.data.network.AppHttp
import com.sennagiapp.mgaide.viewmodel.MvCloudAlbum
import com.sennagiapp.mgaide.viewmodel.MvCloudVideo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request

internal class AlbumCatalog(
    private val scope: CoroutineScope,
    visibility: LibraryVisibility,
    private val syncFields: (List<MusicItem>, List<String>) -> Unit,
) {
    private val raw = MutableStateFlow<List<AlbumData>>(emptyList())
    val rawAlbums = raw.asStateFlow()
    val visibleAlbums = visibility.albums(raw)
    private var activeFetch: Job? = null

    private typealias CloudAlbum = MvCloudAlbum

    private typealias CloudVideo = MvCloudVideo

    private fun jsonElementToString(element: JsonElement?): String? {
        if (element == null || element.isJsonNull) return null
        if (!element.isJsonPrimitive) return null
        val primitive = element.asJsonPrimitive
        if (!primitive.isString) return null
        return primitive.asString.trim().takeIf { it.isNotBlank() }
    }

    private fun parseAlbumAssets(element: JsonElement?): List<AlbumAsset> {
        if (element == null || element.isJsonNull) return emptyList()

        if (element.isJsonArray) {
            return element.asJsonArray.mapNotNull { item ->
                if (item == null || item.isJsonNull) return@mapNotNull null
                when {
                    item.isJsonPrimitive && item.asJsonPrimitive.isString -> {
                        val url = item.asString.trim()
                        if (url.isBlank()) null else AlbumAsset(title = "", url = url)
                    }
                    item.isJsonObject -> {
                        val obj = item.asJsonObject
                        val url = jsonElementToString(obj.get("url")) ?: jsonElementToString(obj.get("link")) ?: ""
                        if (url.isBlank()) return@mapNotNull null
                        val title = jsonElementToString(obj.get("title")) ?: ""
                        AlbumAsset(title = title, url = url)
                    }
                    else -> null
                }
            }
        }

        if (element.isJsonPrimitive && element.asJsonPrimitive.isString) {
            val url = element.asString.trim()
            return if (url.isBlank()) emptyList() else listOf(AlbumAsset(title = "", url = url))
        }

        return emptyList()
    }

    private fun parseLyricBook(element: JsonElement?): Pair<String?, List<AlbumAsset>> {
        if (element == null || element.isJsonNull) return null to emptyList()

        if (element.isJsonObject) {
            val obj = element.asJsonObject
            val title = jsonElementToString(obj.get("title"))
            val images = parseAlbumAssets(obj.get("images"))
            return title to images
        }

        if (element.isJsonArray || (element.isJsonPrimitive && element.asJsonPrimitive.isString)) {
            return null to parseAlbumAssets(element)
        }

        return null to emptyList()
    }

    private fun parseVideos(cloudVideo: CloudVideo?): List<VideoItem> {
        if (cloudVideo == null) return emptyList()

        val tempItems = mutableListOf<VideoItem>()

        // Handle videoList
        cloudVideo.videoList?.forEach { entry ->
            val title = entry.title?.trim().orEmpty()
            if (title.isNotBlank() || entry.link?.isNotBlank() == true || entry.bvId?.isNotBlank() == true) {
                tempItems.add(VideoItem(
                    title = title,
                    cover = entry.videoCover?.trim(),
                    link = entry.link?.trim() ?: entry.bvId?.trim()?.takeIf { it.isNotBlank() }?.let { "https://player.bilibili.com/player.html?bvid=$it&page=1&autoplay=1&high_quality=1&danmaku=0" },
                    bvId = entry.bvId?.trim()
                ))
            }
        }

        // Handle single video for backward compatibility
        if (tempItems.isEmpty()) {
            val title = cloudVideo.title?.trim().orEmpty()
            if (title.isNotBlank() || cloudVideo.link?.isNotBlank() == true || cloudVideo.bvId?.isNotBlank() == true) {
                tempItems.add(VideoItem(
                    title = title,
                    cover = cloudVideo.videoCover?.trim(),
                    link = cloudVideo.link?.trim() ?: cloudVideo.bvId?.trim()?.takeIf { it.isNotBlank() }?.let { "https://player.bilibili.com/player.html?bvid=$it&page=1&autoplay=1&high_quality=1&danmaku=0" },
                    bvId = cloudVideo.bvId?.trim()
                ))
            }
        }

        return tempItems
    }

    fun refresh(): Job = synchronized(this) {
        activeFetch?.takeIf { it.isActive } ?: scope.launch(Dispatchers.IO) {
            try {
                val request = Request.Builder()
                    .url("https://cdn.lightxi.com/cloudreve/uploads/2025/11/26/jnGiVAXj_album_per.json")
                    .build()
                val json = AppHttp.client.newCall(request).execute().use { it.body?.string() } ?: return@launch
                val fresh = parse(json)
                withContext(Dispatchers.Main) { raw.value = incrementalAlbumList(raw.value, fresh) }
                syncFields(fresh.flatMap { it.songs }, fresh.mapNotNull { it.cover.trim().takeIf { url -> url.startsWith("http") } })
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }.also { activeFetch = it }
    }

    private fun parse(json: String): List<AlbumData> {
        val root = runCatching { JsonParser.parseString(json) }.getOrNull()
        return when {
            root != null && root.isJsonArray && root.asJsonArray.size() > 0 -> {
                val first = root.asJsonArray[0]
                if (first.isJsonObject && first.asJsonObject.has("albumname")) {
                    val type = object : TypeToken<List<CloudAlbum>>() {}.type
                    val cloudAlbums = AppJson.gson.fromJson<List<CloudAlbum>>(json, type).orEmpty()

                    cloudAlbums.mapNotNull { album ->
                        val cover = album.cover?.trim().orEmpty()
                        val title = album.albumname?.trim().orEmpty()
                        if (cover.isBlank() || title.isBlank()) return@mapNotNull null
                        val lyricBook = parseLyricBook(album.lyricBook)
                        val videos = parseVideos(album.video)

                        AlbumData(
                            title = title,
                            cover = cover,
                            releaseDate = album.time?.trim().orEmpty(),
                            description = album.tips?.trim().orEmpty(),
                            songs = album.songs.orEmpty(),
                            pictureItems = parseAlbumAssets(album.picture?.picLink),
                            lyricBookTitle = lyricBook.first,
                            lyricBookImages = lyricBook.second,
                            videoTitle = album.video?.title?.trim(),
                            videoCover = album.video?.videoCover?.trim(),
                            videoLink = album.video?.link?.trim()
                                ?: album.video?.bvId?.trim()?.takeIf { it.isNotBlank() }?.let { "https://player.bilibili.com/player.html?bvid=$it&page=1&autoplay=1&high_quality=1&danmaku=0" },
                            videos = videos,
                            staff = album.staff
                        )
                    }
                } else {
                    val type = object : TypeToken<List<AlbumEntry>>() {}.type
                    val entries = AppJson.gson.fromJson<List<AlbumEntry>>(json, type).orEmpty()
                    entries.groupBy { it.cover }.map { (cover, group) ->
                        val firstEntry = group.first()
                        val songs = group.map { entry ->
                            MusicItem(
                                title = entry.title,
                                artist = entry.artist,
                                url = entry.url,
                                down = entry.down,
                                cover = entry.cover,
                                lyrics = entry.lyrics,
                                bvId = entry.bvId,
                                bvLink = entry.bvLink,
                                duration = entry.duration,
                                index = entry.index
                            )
                        }

                        AlbumData(
                            title = firstEntry.title,
                            cover = cover,
                            releaseDate = when (firstEntry.title) {
                                "二次元凶" -> "2025年9月1日"
                                "一抹憨色" -> "2022年9月15日"
                                else -> firstEntry.date ?: firstEntry.year ?: ""
                            },
                            description = when (firstEntry.title) {
                                "二次元凶" -> "Hanser第二个人专辑"
                                "一抹憨色" -> "Hanser第一个人专辑"
                                else -> "${firstEntry.artist} 专辑"
                            },
                            songs = songs
                        )
                    }
                }
            }

            else -> emptyList()
        }
    }
}
