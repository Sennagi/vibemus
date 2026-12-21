package com.sennagiapp.mgaide.viewmodel.account

import android.net.Uri
import com.google.gson.JsonParser
import com.sennagiapp.mgaide.data.model.MgUserProfile
import com.sennagiapp.mgaide.viewmodel.MgMaobaPost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

internal class MaobaPostSource(private val http: OkHttpClient) : MaobaPageReader {
    private val mgMaobaPostDetailCache = mutableMapOf<String, MgMaobaPostDetail>()

    override suspend fun read(profile: MgUserProfile, page: Int): List<MgMaobaPost> {
        return withContext(Dispatchers.IO) {
            val url = "https://2550505.com/post/user/list?uid=${profile.uid}&page=$page"
            val req = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
                .build()

            val text = http.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                body
            }

            val el = JsonParser.parseString(text)
            if (!el.isJsonObject) error("帖子列表返回不是 JSON 对象")
            val root = el.asJsonObject

            val code = root.get("code")?.takeIf { it.isJsonPrimitive }?.asInt ?: -1
            if (code != 0) {
                val msg = root.get("msg")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                error((msg.ifEmpty { "获取帖子列表失败" }) + "（code=$code）")
            }

            val arr = mgPickFirstArray(root) ?: return@withContext emptyList()
            val avatarKey = profile.avatarUrl?.takeIf { it.isNotBlank() }?.let { mgCanonicalImageKey(it) }
            val basePosts = arr.mapNotNull { node ->
                if (!node.isJsonObject) return@mapNotNull null
                val obj = node.asJsonObject

                val id = sequenceOf("id", "postId", "_id")
                    .mapNotNull { k ->
                        obj.get(k)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive?.let { p ->
                            when {
                                p.isString -> p.asString.trim().takeIf { it.isNotEmpty() }
                                p.isNumber -> p.asNumber.toString()
                                else -> null
                            }
                        }
                    }
                    .firstOrNull()
                    ?: return@mapNotNull null

                val titleRaw = obj.get("title")?.takeIf { it.isJsonPrimitive }?.asString
                val title = mgStripHtml(titleRaw).ifEmpty { "（无标题）" }

                val contentRaw = sequenceOf("content", "text", "summary")
                    .mapNotNull { k -> obj.get(k)?.takeIf { it.isJsonPrimitive }?.asString }
                    .firstOrNull()
                val content = mgStripHtml(contentRaw)

                val createdAt = sequenceOf(
                    "createTime",
                    "create_time",
                    "createdAt",
                    "created_at",
                    "post_time",
                    "postTime"
                )
                    .mapNotNull { k ->
                        obj.get(k)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive?.let { p ->
                            when {
                                p.isString -> p.asString.trim().takeIf { it.isNotEmpty() }
                                p.isNumber -> p.asNumber.toString()
                                else -> null
                            }
                        }
                    }
                    .firstOrNull()

                val likeCount = sequenceOf("likeCount", "likes", "like")
                    .mapNotNull { k -> obj.get(k)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive }
                    .mapNotNull { p ->
                        when {
                            p.isNumber -> p.asInt
                            p.isString -> p.asString.toIntOrNull()
                            else -> null
                        }
                    }
                    .firstOrNull()

                val replyCount = sequenceOf("replyCount", "reply_count", "replies", "reply")
                    .mapNotNull { k -> obj.get(k)?.takeIf { it.isJsonPrimitive }?.asJsonPrimitive }
                    .mapNotNull { p ->
                        when {
                            p.isNumber -> p.asInt
                            p.isString -> p.asString.toIntOrNull()
                            else -> null
                        }
                    }
                    .firstOrNull()

                val imageUrls = buildList {
                    sequenceOf(
                        "primaryPictures",
                        "primary_pictures",
                        "pictures",
                        "picture"
                    )
                        .mapNotNull { k -> obj.get(k) }
                        .firstOrNull()
                        ?.takeIf { it.isJsonArray }
                        ?.asJsonArray
                        ?.forEach { itEl ->
                            val urlCandidate = when {
                                itEl.isJsonPrimitive -> mgNormalizeUrl(itEl.asString)
                                itEl.isJsonObject -> {
                                    val o = itEl.asJsonObject
                                    mgNormalizeUrl(
                                        sequenceOf("url", "src", "link", "path", "file", "preview", "cover")
                                            .mapNotNull { key -> o.get(key)?.takeIf { it.isJsonPrimitive }?.asString }
                                            .firstOrNull()
                                    )
                                }
                                else -> null
                            }
                            if (urlCandidate != null) add(urlCandidate)
                        }

                    obj.get("images")?.takeIf { it.isJsonArray }?.asJsonArray?.forEach { itEl ->
                        val urlCandidate = when {
                            itEl.isJsonPrimitive -> mgNormalizeUrl(itEl.asString)
                            itEl.isJsonObject -> {
                                val o = itEl.asJsonObject
                                mgNormalizeUrl(
                                    sequenceOf("url", "src", "link", "path", "file", "preview", "cover")
                                        .mapNotNull { key -> o.get(key)?.takeIf { it.isJsonPrimitive }?.asString }
                                        .firstOrNull()
                                )
                            }
                            else -> null
                        }
                        if (urlCandidate != null) add(urlCandidate)
                    }
                    sequenceOf("pics", "pic", "imgs", "imgList", "img", "covers")
                        .mapNotNull { k -> obj.get(k) }
                        .firstOrNull()
                        ?.takeIf { it.isJsonArray }
                        ?.asJsonArray
                        ?.forEach { itEl ->
                            val urlCandidate = when {
                                itEl.isJsonPrimitive -> mgNormalizeUrl(itEl.asString)
                                itEl.isJsonObject -> {
                                    val o = itEl.asJsonObject
                                    mgNormalizeUrl(
                                        sequenceOf("url", "src", "link", "path", "file", "preview", "cover")
                                            .mapNotNull { key -> o.get(key)?.takeIf { it.isJsonPrimitive }?.asString }
                                            .firstOrNull()
                                    )
                                }
                                else -> null
                            }
                            if (urlCandidate != null) add(urlCandidate)
                        }
                    addAll(mgExtractImageUrls(contentRaw))
                }
                    .filterNot { url -> avatarKey != null && mgCanonicalImageKey(url) == avatarKey }
                    .distinctBy { mgCanonicalImageKey(it) }
                    .take(3)

                MgMaobaPost(
                    id = id,
                    title = title,
                    content = content,
                    createdAt = mgNormalizeCreatedAt(createdAt),
                    likeCount = likeCount,
                    replyCount = replyCount,
                    imageUrls = imageUrls,
                    postUrl = "https://2550505.com/post/${Uri.encode(id)}"
                )
            }

            suspend fun fetchDetail(id: String, postUrl: String): MgMaobaPostDetail? {
                mgMaobaPostDetailCache[id]?.let { return it }
                if (postUrl.isBlank()) return null
                val detailReq = Request.Builder()
                    .url(postUrl)
                    .get()
                    .header("Accept", "text/html")
                    .build()
                val html = http.newCall(detailReq).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) return null
                    body
                }

                val createdAt = mgExtractFirstDateTimeFromHtml(html)
                    ?.let { mgNormalizeCreatedAt(it) }
                val imageUrls = mgExtractImageUrls(html)
                    .filterNot { url -> avatarKey != null && mgCanonicalImageKey(url) == avatarKey }
                return MgMaobaPostDetail(
                    createdAt = createdAt,
                    imageUrls = imageUrls
                ).also { mgMaobaPostDetailCache[id] = it }
            }

            val enriched = mutableListOf<MgMaobaPost>()
            for (post in basePosts) {
                var createdAt = post.createdAt
                var images = post.imageUrls

                val cached = mgMaobaPostDetailCache[post.id]
                if (createdAt.isNullOrBlank()) createdAt = cached?.createdAt
                if (images.isEmpty()) images = cached?.imageUrls.orEmpty()

                if (createdAt.isNullOrBlank() || images.isEmpty()) {
                    val detail = fetchDetail(post.id, post.postUrl)
                    if (createdAt.isNullOrBlank()) createdAt = detail?.createdAt
                    if (images.isEmpty()) images = detail?.imageUrls.orEmpty()
                }

                enriched.add(
                    post.copy(
                        createdAt = createdAt?.let { mgNormalizeCreatedAt(it) },
                        imageUrls = images.distinctBy { mgCanonicalImageKey(it) }.take(3)
                    )
                )
            }

            enriched
        }
    }
}

private data class MgMaobaPostDetail(
    val createdAt: String?,
    val imageUrls: List<String>
)
