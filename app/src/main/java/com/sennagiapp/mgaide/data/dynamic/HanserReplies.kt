package com.sennagiapp.mgaide.data.dynamic

import android.util.Log
import com.google.gson.JsonParser
import com.sennagiapp.mgaide.data.bili.BiliComment
import com.sennagiapp.mgaide.data.bili.BiliCommentPage
import com.sennagiapp.mgaide.data.network.AppHttp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import com.sennagiapp.mgaide.data.CommentSendResult
import java.util.concurrent.TimeUnit

/**
 * 憨社（2550505.com）帖子楼层评论 —— 动态帖子详情页用。
 *
 * 接口与字段口径**直接照搬 MG Club 的 `ForumClient.fetchReplies`**（那边已验证可用）：
 * `GET https://2550505.com/reply/list/{postId}?page=N&pageSize=20`，免登录，
 * 返回 `{ code, msg, total, list[] }`；每条楼层：
 *  - `floorId` 楼层 id（列表 key）、`floor` 楼层号、`content` **HTML 片段**、
 *    `time` "yyyy-MM-dd HH:mm:ss"、`likes`、`author{avatar,nickname,isPostMaster}`、
 *    `replies[]` 楼中楼子回复（`id/content/time/author`）。
 *
 * 2026-12-15 用户「毛怪俱乐部的不是做 MGClub 有经验了吗」—— 评论展示模型复用
 * [BiliComment]（UI 层一套渲染通吃三平台），这里只做字段映射 + HTML 转纯文本。
 * 任何失败都返回空页且 failed=true，绝不抛异常给 UI。
 */
object HanserReplies {

    private const val TAG = "HanserReplies"
    private const val BASE = "https://2550505.com"
    private const val PAGE_SIZE = 20

    private const val UA =
        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36"

    private val client by lazy {
        AppHttp.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    /**
     * 拉一页楼层。[next] 复用为「已取页数」（与 B 站 legacy 口径一致）：首页传 0 → 请求 page=1。
     * @param postId 帖子 id（`DynamicItem.id` 去掉 `hanser_` 前缀）
     */
    suspend fun fetchPage(postId: Long, next: Long = 0L): BiliCommentPage = withContext(Dispatchers.IO) {
        if (postId <= 0L) return@withContext failure(next)
        val page = (next + 1L).coerceAtLeast(1L)
        runCatching {
            val builder = Request.Builder()
                .url("$BASE/reply/list/$postId?page=$page&pageSize=$PAGE_SIZE")
                .header("User-Agent", UA)
                .header("Referer", "$BASE/post/$postId")
                .get()
            // 2026-12-15 已点赞对齐：带毛怪 token，楼层 `liked` 才返回当前账号真实值
            HanserDynamic.mgToken?.takeIf { it.isNotBlank() }?.let { builder.header("Cookie", "token=$it") }
            val request = builder.build()
            val text = client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "楼层 HTTP ${resp.code} postId=$postId")
                    return@withContext failure(next)
                }
                resp.body?.string().orEmpty()
            }
            val root = JsonParser().parse(text).asJsonObject
            val code = root.get("code")?.takeIf { it.isJsonPrimitive }?.asInt ?: -1
            if (code != 0) {
                Log.w(TAG, "楼层 code=$code msg=${root.get("msg")?.asString} postId=$postId")
                return@withContext failure(next)
            }
            val list = root.getAsJsonArray("list") ?: return@withContext BiliCommentPage(emptyList(), page, true)
            val total = root.get("total")?.takeIf { it.isJsonPrimitive }?.asInt ?: 0
            val out = ArrayList<BiliComment>(list.size())
            for (el in list) {
                val o = runCatching { el.asJsonObject }.getOrNull() ?: continue
                parseFloor(o)?.let { out += it }
            }
            val isEnd = out.isEmpty() || (total > 0 && page * PAGE_SIZE >= total)
            Log.i(TAG, "楼层 postId=$postId page=$page count=${out.size} total=$total isEnd=$isEnd")
            BiliCommentPage(out, page, isEnd)
        }.getOrElse { t ->
            Log.w(TAG, "楼层异常 postId=$postId", t)
            failure(next)
        }
    }

    /** 一条楼层 → 展示模型；无昵称且无正文的跳过。 */
    private fun parseFloor(o: com.google.gson.JsonObject): BiliComment? {
        val author = o.getAsJsonObject("author")
        val name = author?.get("nickname")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
        val parsed = HanserHtml.parseReply(o.get("content")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty())
        val content = parsed.text
        if (name.isEmpty() && content.isEmpty()) return null
        val floorId = o.get("floorId")?.takeIf { it.isJsonPrimitive }?.asLong ?: 0L
        val id = if (floorId > 0L) floorId.toString() else "hf_${o.get("floor")?.asInt}_${content.hashCode()}"
        val subArr = o.getAsJsonArray("replies")
        val subs = ArrayList<BiliComment>()
        if (subArr != null) {
            for (el in subArr) {
                val s = runCatching { el.asJsonObject }.getOrNull() ?: continue
                val sAuthor = s.getAsJsonObject("author")
                val sName = sAuthor?.get("nickname")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
                val sParsed = HanserHtml.parseReply(s.get("content")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty())
                if (sName.isEmpty() && sParsed.text.isEmpty()) continue
                val sId = s.get("id")?.takeIf { it.isJsonPrimitive }?.asLong ?: 0L
                subs += BiliComment(
                    id = if (sId > 0L) sId.toString() else "hs_${sParsed.text.hashCode()}",
                    author = sName,
                    avatar = sAuthor?.get("avatar")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty(),
                    content = sParsed.text,
                    likes = 0,
                    timeText = relativeFrom(s.get("time")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()),
                    liked = s.get("liked")?.takeIf { it.isJsonPrimitive }?.asBoolean == true,
                    floor = 0,
                    emotes = sParsed.emotes,
                    isPostMaster = sAuthor?.get("isPostMaster")?.takeIf { it.isJsonPrimitive }?.asBoolean == true,
                )
            }
        }
        return BiliComment(
            id = id,
            author = name,
            avatar = author?.get("avatar")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty(),
            content = content,
            likes = o.get("likes")?.takeIf { it.isJsonPrimitive }?.asInt ?: 0,
            timeText = relativeFrom(o.get("time")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()),
            floor = o.get("floor")?.takeIf { it.isJsonPrimitive }?.asInt ?: 0,
            liked = o.get("liked")?.takeIf { it.isJsonPrimitive }?.asBoolean == true,
            replyCount = subs.size,
            subReplies = subs,
            emotes = parsed.emotes,
            isPostMaster = author?.get("isPostMaster")?.takeIf { it.isJsonPrimitive }?.asBoolean == true,
        )
    }

    /** "yyyy-MM-dd HH:mm:ss" → 相对时间；解析失败原样返回。 */
    private fun relativeFrom(time: String): String {
        if (time.isBlank()) return ""
        return runCatching {
            val fmt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.CHINA)
            val ms = fmt.parse(time)?.time ?: return time
            val deltaSec = (System.currentTimeMillis() - ms) / 1000L
            when {
                deltaSec < 60L -> "刚刚"
                deltaSec < 3600L -> "${deltaSec / 60L}分钟前"
                deltaSec < 86400L -> "${deltaSec / 3600L}小时前"
                deltaSec < 30L * 86400L -> "${deltaSec / 86400L}天前"
                deltaSec < 365L * 86400L -> "${deltaSec / (30L * 86400L)}个月前"
                else -> "${deltaSec / (365L * 86400L)}年前"
            }
        }.getOrDefault(time)
    }

    private fun failure(next: Long) = BiliCommentPage(emptyList(), next, true, failed = true)

    // ════════════════ 写操作（2026-12-15 接入）：与 MG Club 同一套接口 + 官方 hash 签名 ════════════════

    private const val FORUM_CLIENT_VERSION = "980167e"

    private fun sha256Hex(input: String): String =
        java.security.MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    /** 与 JS JSON.stringify 对齐的字符串序列化（服务端按原文重算 hash，序化差异会签名失败） */
    private fun jsonString(s: String): String {
        val sb = StringBuilder(s.length + 8)
        sb.append('"')
        for (c in s) {
            when (c) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> if (c < ' ') sb.append("\\u%04x".format(c.code)) else sb.append(c)
            }
        }
        sb.append('"')
        return sb.toString()
    }

    /**
     * 带官方签名的 POST。与 MG Club `ForumClient.postSignedRaw` 同口径：
     * `hash = SHA256(path + (body ?: "undefined") + token)`，另附随机 authorization 与 X-Client-Version。
     * 返回 null 表示网络/HTTP 失败；返回正文由调用方解析 code。
     */
    private fun signedPostRaw(path: String, token: String, bodyJson: String?): String? = runCatching {
        val hash = sha256Hex(path + (bodyJson ?: "undefined") + token)
        val request = Request.Builder()
            .url("$BASE$path")
            .post((bodyJson ?: "").toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("User-Agent", UA)
            .header("Accept", "application/json")
            .header("Cookie", "token=$token")
            .header("hash", hash)
            .header("authorization", java.util.UUID.randomUUID().toString())
            .header("X-Client-Version", FORUM_CLIENT_VERSION)
            .header("Referer", "$BASE/")
            .header("Origin", BASE)
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "写操作 HTTP ${resp.code} path=$path")
                // 2026-12-16：401 明确是登录态失效 → 登记失效平台（动态页顶部卡片 / 账号页重登按钮）
                if (resp.code == 401) {
                    com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.markExpired("hanser")
                }
                null
            } else {
                resp.body?.string().orEmpty()
            }
        }
    }.getOrElse { t ->
        Log.w(TAG, "写操作异常 path=$path", t)
        null
    }

    /** 写操作响应壳：`{code, msg, liked?, status?}`；code==0 成功。 */
    private data class WriteResponse(
        val code: Int = -1,
        val msg: String? = null,
        val liked: Boolean? = null,
        val status: Int? = null,
    )

    /**
     * 帖子点赞 / 取消赞：`POST /post/like/{postId}`，body `{"author":作者uid,"liked":当前是否已赞}`。
     *
     * 注意服务端按「当前状态」**翻转**：传当前 liked=false 表示「点一下」→ 变成已赞。
     */
    suspend fun likePost(postId: Long, authorUid: Long, currentlyLiked: Boolean, token: String): Boolean =
        withContext(Dispatchers.IO) {
            if (postId <= 0L || token.isBlank()) return@withContext false
            val path = "/post/like/$postId"
            val body = """{"author":$authorUid,"liked":$currentlyLiked}"""
            val text = signedPostRaw(path, token, body) ?: return@withContext false
            val root = runCatching { JsonParser().parse(text).asJsonObject }.getOrNull() ?: return@withContext false
            val code = root.get("code")?.takeIf { it.isJsonPrimitive }?.asInt ?: -1
            if (code != 0) Log.w(TAG, "帖子点赞失败 code=$code postId=$postId liked=$currentlyLiked")
            if (code == 401) com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.markExpired("hanser")
            code == 0
        }

    /**
     * 楼层点赞 / 取消赞：`POST /reply/floor/like/{floorId}?liked={当前是否已赞}`（无 body）。
     */
    suspend fun likeFloor(floorId: Long, liked: Boolean, token: String): Boolean =
        withContext(Dispatchers.IO) {
            if (floorId <= 0L || token.isBlank()) return@withContext false
            val path = "/reply/floor/like/$floorId?liked=$liked"
            val text = signedPostRaw(path, token, null) ?: return@withContext false
            val root = runCatching { JsonParser().parse(text).asJsonObject }.getOrNull() ?: return@withContext false
            val code = root.get("code")?.takeIf { it.isJsonPrimitive }?.asInt ?: -1
            if (code != 0) Log.w(TAG, "楼层点赞失败 code=$code floorId=$floorId liked=$liked")
            if (code == 401) com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.markExpired("hanser")
            code == 0
        }

    /** 编辑框纯文本 → plaintext（表情占位保留原样；当前只做纯文本） */
    private fun plainOf(text: String): String = text

    /**
     * 发表评论（新楼层）：`POST /reply/{postId}`，body 键序与网页版一致
     * （postId/content/author/ats/pictures/videos/plaintext）。
     */
    suspend fun createReply(postId: Long, text: String, token: String, authorUid: Long = 0L): CommentSendResult =
        withContext(Dispatchers.IO) {
            if (postId <= 0L || token.isBlank()) return@withContext CommentSendResult(false, "请先登录毛怪俱乐部账号")
            val plain = plainOf(text.trim())
            if (plain.isEmpty()) return@withContext CommentSendResult(false, "评论内容不能为空")
            val html = "<p>${escapeHtml(plain)}</p>"
            val body = "{\"postId\":$postId,\"content\":${jsonString(html)},\"author\":$authorUid," +
                "\"ats\":[],\"pictures\":[],\"videos\":[],\"plaintext\":${jsonString(plain)}}"
            val resp = signedPostRaw("/reply/$postId", token, body)
                ?: return@withContext CommentSendResult(false, "发送失败，请检查网络后重试")
            parseWriteResult(resp)
        }

    /**
     * 楼中楼回复楼层：`POST /reply/floor/{floorId}`，body 键序 postId/content/floorId/ats/pictures/videos/plaintext。
     */
    suspend fun createFloorReply(postId: Long, floorId: Long, text: String, token: String): CommentSendResult =
        withContext(Dispatchers.IO) {
            if (postId <= 0L || floorId <= 0L || token.isBlank()) return@withContext CommentSendResult(false, "请先登录毛怪俱乐部账号")
            val plain = plainOf(text.trim())
            if (plain.isEmpty()) return@withContext CommentSendResult(false, "评论内容不能为空")
            val html = "<p>${escapeHtml(plain)}</p>"
            val body = "{\"postId\":$postId,\"content\":${jsonString(html)},\"floorId\":$floorId," +
                "\"ats\":[],\"pictures\":[],\"videos\":[],\"plaintext\":${jsonString(plain)}}"
            val resp = signedPostRaw("/reply/floor/$floorId", token, body)
                ?: return@withContext CommentSendResult(false, "发送失败，请检查网络后重试")
            parseWriteResult(resp)
        }

    /**
     * 楼中楼里回复某条子回复：`POST /reply/sub/floor/{subId}`，
     * body 键序 uid/postId/replyId/content/floorId/plaintext/ats（与网页版一致）。
     * `uid` = 被回复子回复的作者 uid（取不到传 0）。
     */
    suspend fun createSubFloorReply(
        postId: Long,
        floorId: Long,
        subId: Long,
        text: String,
        token: String,
        authorUid: Long = 0L,
    ): CommentSendResult = withContext(Dispatchers.IO) {
        if (postId <= 0L || subId <= 0L || token.isBlank()) return@withContext CommentSendResult(false, "请先登录毛怪俱乐部账号")
        val plain = plainOf(text.trim())
        if (plain.isEmpty()) return@withContext CommentSendResult(false, "评论内容不能为空")
        val html = "<p>${escapeHtml(plain)}</p>"
        val body = "{\"uid\":$authorUid,\"postId\":$postId,\"replyId\":$floorId,\"content\":${jsonString(html)}," +
            "\"floorId\":$floorId,\"plaintext\":${jsonString(plain)},\"ats\":[]}"
        val resp = signedPostRaw("/reply/sub/floor/$subId", token, body)
            ?: return@withContext CommentSendResult(false, "发送失败，请检查网络后重试")
        parseWriteResult(resp)
    }

    private fun parseWriteResult(resp: String): CommentSendResult {
        val root = runCatching { JsonParser().parse(resp).asJsonObject }.getOrNull()
            ?: return CommentSendResult(false, "发送失败，请稍后重试")
        val code = root.get("code")?.takeIf { it.isJsonPrimitive }?.asInt ?: -1
        if (code == 0) return CommentSendResult(true, root.get("msg")?.takeIf { it.isJsonPrimitive }?.asString ?: "发布成功", null)
        val msg = root.get("msg")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
        Log.w(TAG, "写操作失败 code=$code msg=$msg")
        return when (code) {
            401 -> {
                // 2026-12-16：评论 / 回复 401 同样登记失效平台（此前只提示文案、不亮重登入口）
                com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.markExpired("hanser")
                CommentSendResult(false, "登录已过期，请重新登录")
            }
            105 -> CommentSendResult(false, "请求校验失败，请更新应用后重试")
            else -> CommentSendResult(false, msg.ifEmpty { "操作失败（$code）" })
        }
    }

    private fun escapeHtml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
