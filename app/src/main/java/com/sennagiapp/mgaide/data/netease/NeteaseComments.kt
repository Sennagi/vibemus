package com.sennagiapp.mgaide.data.netease

import android.util.Log
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.sennagiapp.mgaide.data.CommentSendResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit
import com.sennagiapp.mgaide.data.network.AppHttp

/**
 * 单条网易云歌曲评论。
 *
 * 字段口径与网页版评论列表接口 `/weapi/comment/list` 对齐：
 *  - author  ：`user.nickname`，昵称缺失时给占位文案；
 *  - avatar  ：`user.avatarUrl`，统一把 http 升成 https；
 *  - content ：`content`，评论正文；
 *  - likes   ：`likedCount`，点赞数；
 *  - timeText：`time`（Unix 毫秒）转成的相对时间文本，如「3天前」。
 */
data class NeteaseComment(
    /** 平台评论 id（commentId），用于列表 key / 跨页去重，必须唯一。 */
    val id: String,
    val author: String,
    val avatar: String,
    val content: String,
    val likes: Int,
    val timeText: String,
    /** 当前登录用户是否已赞该评论（接口 liked 字段；未登录恒 false）。 */
    val liked: Boolean = false,
    /** 楼中楼回复总数（replyCount，缺失按 replies 预览条数兜底；0 = 无子回复）。 */
    val replyCount: Int = 0,
    /** 列表接口自带的子回复预览（通常前几条；展开弹窗时再拉全量）。 */
    val subReplies: List<NeteaseComment> = emptyList(),
    /**
     * 本条回复的目标评论 id（子回复才有；主评论恒空）。
     * = 主评论 id 表示直接回复主评论（网易云 web 不显示「回复 @」前缀）；
     * = 同楼另一条子回复 id 表示楼层内互评（渲染「回复 @昵称」的层级依据，2026-12-06）。
     */
    val beRepliedCommentId: String = "",
)

/** 一页楼中楼子回复（游标是时间：-1=首页，之后传上一页 [NeteaseSubReplyPage.nextCursor]）。 */
data class NeteaseSubReplyPage(
    val comments: List<NeteaseComment>,
    val nextCursor: Long,
    val isEnd: Boolean,
)

/**
 * 一页评论及翻页游标，供上拉加载更多使用。
 *
 * offset 口径：网易云评论接口用「从第 offset 条开始取 limit 条」的分页方式，
 * 不是 page/pageSize。因此下一页的起点不能用 `offset + limit`，必须用本页**实际**
 * 返回的条数 [nextOffset] = 传入 offset + 本页条数 —— 服务端可能少给、去重或过滤评论，
 * 用 limit 累加会漏条。
 *
 * @param comments   本页评论（已按接口顺序，失败时为 emptyList）
 * @param nextOffset 下一页请求的 offset，等于传入 offset + 本页实际条数；失败时原样返回传入 offset
 * @param hasMore    是否还有更多；优先取响应里的 `more`/`hasMore`，缺失时按「offset+本页条数 < total」兜底
 */
data class NeteaseCommentPage(
    val comments: List<NeteaseComment>,
    val nextOffset: Int,
    val hasMore: Boolean,
)

/**
 * 网易云歌曲评论获取（纯数据层）。
 *
 * 接口与字段口径（2026-11-18 实测校准）：
 *  - 端点：`https://music.163.com/weapi/v1/resource/comments/R_SO_4_{songId}`，
 *    POST `params` + `encSecKey`。旧端点 `/weapi/comment/list` 已被服务端废弃，
 *    现在匿名请求一律返回 `code=404 / 接口未找到！`（song/detail、search 等 WEAPI 正常，
 *    只有评论端点 404 —— 端点失效，不是加密或 UA 的问题），故换用上面这个 resource 端点。
 *  - 加密：复用 [NeteaseCrypto.encrypt]（即 WEAPI：两层 AES-CBC + RSA），不重复造轮子；
 *  - 参数：`{ rid: 歌曲id, limit, offset, beforeTime: 0 }`（新端点认 rid，不再是 id/type）；
 *  - 响应：`{ code: 200, comments: [ { user:{nickname,avatarUrl}, content, likedCount, time }, … ],
 *    total, more }`；新端点翻页标志叫 `more`（布尔），没有 `hasMore`；
 *    `comments` 可能为 null，必须容错成空列表。
 *
 * 匿名请求也能拿到部分评论，不强制登录；任何失败（网络 / 加密 / 解析 / 风控）一律返回空结果，
 * 绝不向调用方抛异常。
 */
object NeteaseComments {

    private const val TAG = "NeteaseComments"
    private const val BASE = "https://music.163.com"

    /** 评论列表端点前缀（2026-11 现行；末尾拼 `R_SO_4_{songId}`，旧 /weapi/comment/list 已 404）。 */
    private const val COMMENT_PATH_PREFIX = "/weapi/v1/resource/comments/R_SO_4_"

    /** 与 NeteaseClient 保持一致的桌面版 UA，避免移动端 UA 触发风控。 */
    private const val UA =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) " +
            "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36"

    private val client: OkHttpClient by lazy {
        AppHttp.newBuilder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    /**
     * 分页拉取歌曲评论，供上拉加载更多使用。全程 IO 线程，失败返回空页、不抛异常。
     *
     * @param songId 歌曲 id（可用 [NeteaseClient.songIdFromLink] 从分享链接解析）
     * @param offset 起始条数（**不是页码**），首次传 0，之后传上一页返回的 [NeteaseCommentPage.nextOffset]
     * @param limit  本页期望条数，默认 20
     * @param cookies 登录 Cookie（整罐）；传了服务端才回 `liked` 初始已赞态，空 = 匿名恒 false
     */
    suspend fun fetchNeteaseCommentsPage(
        songId: Long,
        offset: Int = 0,
        limit: Int = 20,
        cookies: String = "",
    ): NeteaseCommentPage = withContext(Dispatchers.IO) {
        runCatching {
            // 业务明文参数：新端点认 rid（歌曲 id）；offset 是「从第几条开始」，不是页码
            val params = JsonObject().apply {
                addProperty("rid", songId)
                addProperty("limit", limit)
                addProperty("offset", offset)
                addProperty("beforeTime", 0)
            }
            // WEAPI 加密：encrypted.params / encrypted.encSecKey，口径与 NeteaseClient 一致
            val encrypted = NeteaseCrypto.encrypt(params.toString())
            val form = FormBody.Builder()
                .add("params", encrypted.params)
                .add("encSecKey", encrypted.encSecKey)
                .build()
            val request = Request.Builder()
                .url(BASE + COMMENT_PATH_PREFIX + songId)
                .post(form)
                .header("User-Agent", UA)
                .header("Referer", "$BASE/")
                .header("Origin", BASE)
                // 登录态带整罐 Cookie，服务端才回 liked 已赞态；空则匿名（只带网页版基础头）
                .header("Cookie", cookies.ifBlank { "os=pc; appver=3.1.17" })
                .build()

            val text = client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "评论列表 HTTP ${resp.code}")
                    return@runCatching emptyPage(offset)
                }
                resp.body?.string().orEmpty()
            }
            if (text.isBlank()) return@runCatching emptyPage(offset)

            val root = JsonParser().parse(text).asJsonObject
            val code = runCatching { root.get("code")?.asInt }.getOrNull() ?: -1
            if (code != 200) {
                Log.w(TAG, "评论列表失败 code=$code msg=${root.str("message")}")
                return@runCatching emptyPage(offset)
            }

            // 响应可能是扁平结构，也可能把 comments/hasMore/total 包在 data 里，两种都取
            val data = root.obj("data")

            // comments 为 null / 非数组一律当空列表（未登录、风控或无评论都会这样）
            val comments = root.get("comments") ?: data?.get("comments")
                ?: return@runCatching emptyPage(offset)
            if (!comments.isJsonArray || comments.isJsonNull) return@runCatching emptyPage(offset)
            val array = comments.asJsonArray
            val result = parseCommentArray(array, "nc_$offset")

            // 新端点翻页标志是 more（布尔），兼容旧版 hasMore；缺失时按 offset+本页条数 < total 兜底
            val explicitHasMore = runCatching {
                (root.get("more") ?: root.get("hasMore")
                    ?: data?.get("more") ?: data?.get("hasMore"))
                    ?.takeIf { !it.isJsonNull }?.asBoolean
            }.getOrNull()
            // total 一并解析：more 缺失时用它兜底翻页判定
            val total = runCatching {
                (root.get("total") ?: data?.get("total"))
                    ?.takeIf { !it.isJsonNull }?.asLong
            }.getOrNull() ?: 0L
            val hasMore = explicitHasMore ?: (total > 0L && offset.toLong() + result.size < total).also {
                if (it) Log.d(TAG, "评论接口未返回 more，按 total 兜底 offset=$offset count=${result.size} total=$total")
            }

            // 关键：nextOffset 用本页实际条数累加，不能用 limit 累加（服务端可能少给/去重/过滤）
            NeteaseCommentPage(result, offset + result.size, hasMore)
        }.getOrElse { t ->
            Log.w(TAG, "获取网易云评论失败", t)
            emptyPage(offset)
        }
    }

    /**
     * 只取第一页评论的便利封装（签名保持不变）。
     * 等价于 [fetchNeteaseCommentsPage] 传 offset=0 后取 [NeteaseCommentPage.comments]。
     */
    suspend fun fetchNeteaseComments(
        songId: Long,
        limit: Int = 20,
    ): List<NeteaseComment> = fetchNeteaseCommentsPage(songId, 0, limit).comments

    /**
     * 发表歌曲评论 / 回复评论。
     *
     * 直接发主评论：`POST /weapi/v1/resource/comments/add`，载荷只有 threadId + content。
     * 回复（2026-12-06 用户实测「云端只是普通评论」）：add 接口**不认** commentId 字段，
     * 回复必须走独立端点 `POST /weapi/resource/comments/reply`（注意路径无 v1），
     * 载荷 `{threadId, commentId: 被回复评论id, content, csrf_token}` —— 这是网易云
     * 网页版「回复」按钮的真实请求口径。
     *
     * 必须登录（MUSIC_U + __csrf）。threadId 认歌曲资源串 `R_SO_4_{songId}`，
     * csrf_token 既进加密载荷也进 URL query —— 网易云写操作的标准口径，
     * 缺一个会返回 460（csrf 校验失败）。WEAPI 加密复用 [NeteaseCrypto.encrypt]。
     * 全程 IO 线程，任何失败都返回友好的 [CommentSendResult]，绝不抛异常给 UI。
     *
     * @param songId  歌曲 id（已解析好的数字 id）
     * @param session 登录态（musicU / csrf / 整罐 cookies）
     * @param content 评论正文
     * @param replyCommentId 回复模式（2026-12-05）：被回复的评论 id；null = 直接发主评论
     */
    suspend fun sendComment(
        songId: Long,
        session: NeteaseSession,
        content: String,
        replyCommentId: String? = null,
    ): CommentSendResult = withContext(Dispatchers.IO) {
        val body = content.trim()
        if (body.isEmpty()) return@withContext CommentSendResult(false, "评论内容不能为空")
        if (songId <= 0L) return@withContext CommentSendResult(false, "歌曲信息未加载完成，请稍后重试")
        runCatching {
            val threadId = "R_SO_4_$songId"
            val csrf = session.csrf
            // 两个端点 / 两种载荷：回复走独立 reply 端点（add 会忽略 commentId）
            val path =
                if (replyCommentId != null) "/weapi/resource/comments/reply"
                else "/weapi/v1/resource/comments/add"
            val params = JsonObject().apply {
                addProperty("threadId", threadId)
                addProperty("content", body)
                if (replyCommentId != null) addProperty("commentId", replyCommentId)
                addProperty("csrf_token", csrf)
            }
            val encrypted = NeteaseCrypto.encrypt(params.toString())
            val form = FormBody.Builder()
                .add("params", encrypted.params)
                .add("encSecKey", encrypted.encSecKey)
                .build()
            // Cookie 优先用登录时拿到的整罐（含 NMTID 等设备标识），缺则兜底拼 MUSIC_U
            val cookie = session.cookies.takeIf { it.isNotBlank() }
                ?: NeteaseClient.sessionCookie(session.musicU)
            val request = Request.Builder()
                .url("$BASE$path?csrf_token=$csrf")
                .post(form)
                .header("User-Agent", UA)
                .header("Referer", "$BASE/song?id=$songId")
                .header("Origin", BASE)
                .header("Cookie", cookie)
                .build()
            val text = client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "发评论 HTTP ${resp.code}")
                    return@runCatching CommentSendResult(false, "网络异常（${resp.code}），请稍后重试")
                }
                resp.body?.string().orEmpty()
            }
            if (text.isBlank()) return@runCatching CommentSendResult(false, "发送失败，请稍后重试")
            val root = JsonParser().parse(text).asJsonObject
            val code = runCatching { root.get("code")?.asInt }.getOrNull() ?: -1
            if (code == 200) {
                // 成功响应 comment.commentId；没有就回落到根目录 commentId
                val data = root.obj("comment") ?: root.obj("data")?.obj("comment")
                val cid = data?.str("commentId").orEmpty().ifBlank { root.str("commentId") }
                    .takeIf { it.isNotBlank() }
                Log.i(TAG, "发评论成功 songId=$songId cid=$cid")
                CommentSendResult(true, "评论发布成功", cid)
            } else {
                Log.w(TAG, "发评论失败 code=$code msg=${root.str("message")}")
                CommentSendResult(false, sendErrorMessage(code, root.str("message")))
            }
        }.getOrElse { t ->
            Log.w(TAG, "发评论异常", t)
            CommentSendResult(false, "发送失败，请检查网络后重试")
        }
    }

    /**
     * 点赞/取消点赞评论：`POST https://music.163.com/weapi/v1/comment/like`（取消为 `unlike`）。
     *
     * 必须登录（MUSIC_U + __csrf）。载荷只有 threadId（`R_SO_4_{songId}`）与 commentId，
     * csrf_token 既进加密载荷也进 URL query——与 [sendComment] 同口径，缺一会 460。
     * WEAPI 加密复用 [NeteaseCrypto.encrypt]。全程 IO 线程，任何失败都返回 false，绝不抛给 UI。
     *
     * @param songId    歌曲 id（已解析好的数字 id）
     * @param session   登录态（musicU / csrf / 整罐 cookies）
     * @param commentId 目标评论 id
     * @param like      true=点赞，false=取消赞
     */
    suspend fun likeComment(
        songId: Long,
        session: NeteaseSession,
        commentId: String,
        like: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        if (songId <= 0L || commentId.isBlank()) return@withContext false
        if (session.musicU.isBlank()) return@withContext false
        runCatching {
            val csrf = session.csrf
            val params = JsonObject().apply {
                addProperty("threadId", "R_SO_4_$songId")
                addProperty("commentId", commentId)
                addProperty("csrf_token", csrf)
            }
            val encrypted = NeteaseCrypto.encrypt(params.toString())
            val form = FormBody.Builder()
                .add("params", encrypted.params)
                .add("encSecKey", encrypted.encSecKey)
                .build()
            val cookie = session.cookies.takeIf { it.isNotBlank() }
                ?: NeteaseClient.sessionCookie(session.musicU)
            val request = Request.Builder()
                .url("$BASE/weapi/v1/comment/${if (like) "like" else "unlike"}?csrf_token=$csrf")
                .post(form)
                .header("User-Agent", UA)
                .header("Referer", "$BASE/song?id=$songId")
                .header("Origin", BASE)
                .header("Cookie", cookie)
                .build()
            val text = client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "评论点赞 HTTP ${resp.code}")
                    return@runCatching false
                }
                resp.body?.string().orEmpty()
            }
            if (text.isBlank()) return@runCatching false
            val root = JsonParser().parse(text).asJsonObject
            val code = runCatching { root.get("code")?.asInt }.getOrNull() ?: -1
            if (code != 200) Log.w(TAG, "评论点赞失败 code=$code msg=${root.str("message")} cid=$commentId like=$like")
            code == 200
        }.getOrElse { t ->
            Log.w(TAG, "评论点赞异常", t)
            false
        }
    }

    /**
     * 把 comment JSON 数组解析成展示模型（主列表与楼中楼共用）。
     * content 空的（纯表情/已删）跳过；commentId 极端缺失时用「前缀+下标」合成页内唯一串，
     * 保证任何情况下两个不同 item 的 key 都不会撞（内容相同也不行）。
     */
    private fun parseCommentArray(
        array: com.google.gson.JsonArray,
        idPrefix: String,
    ): List<NeteaseComment> {
        val result = ArrayList<NeteaseComment>(array.size())
        for (i in 0 until array.size()) {
            val item = array.get(i)?.takeIf { it.isJsonObject }?.asJsonObject ?: continue
            val content = item.str("content")
            if (content.isBlank()) continue
            val user = item.obj("user")
            val cid = item.str("commentId").ifBlank { "${idPrefix}_$i" }
            val subs = parseSubReplies(item, idPrefix)
            result += NeteaseComment(
                id = cid,
                author = user?.str("nickname").orEmpty().ifBlank { "网易云用户" },
                avatar = user?.str("avatarUrl").orEmpty().replace("http://", "https://"),
                content = content,
                likes = item.num("likedCount").toInt().coerceAtLeast(0),
                timeText = relativeTime(item.num("time")),
                liked = runCatching {
                    item.get("liked")?.takeIf { !it.isJsonNull }?.asBoolean
                }.getOrNull() ?: false,
                replyCount = item.num("replyCount").toInt().coerceAtLeast(0).coerceAtLeast(subs.size),
                subReplies = subs,
                beRepliedCommentId = item.str("beRepliedCommentId"),
            )
        }
        return result
    }

    /** 解析评论自带的子回复预览（`replies` 数组，null 容错）。 */
    private fun parseSubReplies(item: JsonObject, idPrefix: String): List<NeteaseComment> {
        val arr = item.get("replies")?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()
        return parseCommentArray(arr, "${idPrefix}_sub")
    }

    /**
     * 分页拉取楼中楼子回复：`POST https://music.163.com/api/resource/comment/floor/get`。
     * weapi 加密，载荷 `{parentCommentId, threadId: R_SO_4_{songId}, time, limit}`；
     * 游标是时间（首页 -1，翻页传上一页返回的 time）。Cookie 口径同主列表
     * （登录态才回 liked）。任何失败返回空页且 isEnd=true，绝不抛异常。
     *
     * @param cursor 时间游标：-1 = 首页，之后传上一页 [NeteaseSubReplyPage.nextCursor]
     */
    suspend fun fetchNeteaseSubReplies(
        songId: Long,
        parentCommentId: String,
        cursor: Long,
        cookies: String = "",
    ): NeteaseSubReplyPage = withContext(Dispatchers.IO) {
        runCatching {
            if (songId <= 0L || parentCommentId.isBlank()) {
                return@runCatching NeteaseSubReplyPage(emptyList(), cursor, true)
            }
            val params = JsonObject().apply {
                addProperty("parentCommentId", parentCommentId)
                addProperty("threadId", "R_SO_4_$songId")
                addProperty("time", cursor)
                addProperty("limit", 20)
            }
            val encrypted = NeteaseCrypto.encrypt(params.toString())
            val form = FormBody.Builder()
                .add("params", encrypted.params)
                .add("encSecKey", encrypted.encSecKey)
                .build()
            val request = Request.Builder()
                .url("$BASE/api/resource/comment/floor/get")
                .post(form)
                .header("User-Agent", UA)
                .header("Referer", "$BASE/song?id=$songId")
                .header("Origin", BASE)
                .header("Cookie", cookies.ifBlank { "os=pc; appver=3.1.17" })
                .build()
            val text = client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "楼中楼 HTTP ${resp.code}")
                    return@runCatching NeteaseSubReplyPage(emptyList(), cursor, true)
                }
                resp.body?.string().orEmpty()
            }
            if (text.isBlank()) return@runCatching NeteaseSubReplyPage(emptyList(), cursor, true)
            val root = JsonParser().parse(text).asJsonObject
            val code = runCatching { root.get("code")?.asInt }.getOrNull() ?: -1
            if (code != 200) {
                Log.w(TAG, "楼中楼失败 code=$code msg=${root.str("message")} parent=$parentCommentId")
                return@runCatching NeteaseSubReplyPage(emptyList(), cursor, true)
            }
            // 响应可能把 comments/time/more 包在 data 里，两种都取
            val data = root.obj("data") ?: root
            val arr = data.get("comments")?.takeIf { it.isJsonArray }?.asJsonArray
                ?: return@runCatching NeteaseSubReplyPage(emptyList(), cursor, true)
            val result = parseCommentArray(arr, "nfr_$parentCommentId")
            val nextTime = data.num("time")
            val more = runCatching {
                data.get("more")?.takeIf { !it.isJsonNull }?.asBoolean
            }.getOrNull()
            val isEnd = result.isEmpty() || (more ?: (nextTime <= 0L))
            NeteaseSubReplyPage(result, if (nextTime > 0L) nextTime else -1L, isEnd)
        }.getOrElse { t ->
            Log.w(TAG, "楼中楼异常 parent=$parentCommentId", t)
            NeteaseSubReplyPage(emptyList(), cursor, true)
        }
    }

    /** 网易云发评论错误码 → 中文提示（460=csrf 失效，301/-201=登录失效）。 */
    private fun sendErrorMessage(code: Int, raw: String): String = when (code) {
        301, 460, -201 -> "登录已失效，请重新登录网易云"
        403 -> "没有评论权限，请检查登录状态"
        405 -> "评论内容包含敏感信息"
        409 -> "评论发布失败，请检查内容后重试"
        else -> raw.takeIf { it.isNotBlank() } ?: "发送失败（$code）"
    }

    /** 失败 / 风控时的空页：保留调用方传入的 offset，hasMore=false 让上层停止加载。 */
    private fun emptyPage(offset: Int): NeteaseCommentPage =
        NeteaseCommentPage(emptyList(), offset, false)

    /** Unix 毫秒转相对时间文本：刚刚 / x分钟前 / x小时前 / x天前 / x个月前 / x年前。 */
    private fun relativeTime(timeMs: Long): String {
        if (timeMs <= 0L) return ""
        val delta = System.currentTimeMillis() - timeMs
        if (delta < 0L) return "" // 异常的未来时间，不展示
        val minute = 60_000L
        val hour = 60 * minute
        val day = 24 * hour
        return when {
            delta < minute -> "刚刚"
            delta < hour -> "${delta / minute}分钟前"
            delta < day -> "${delta / hour}小时前"
            delta < 30 * day -> "${delta / day}天前"
            delta < 365 * day -> "${delta / (30 * day)}个月前"
            else -> "${delta / (365 * day)}年前"
        }
    }

    // Gson 2.8.5 没有 JsonParser.parseString / optXxx，这几个扩展兜住「缺字段 / 类型不符」
    private fun JsonObject.str(name: String): String =
        runCatching { get(name)?.takeIf { !it.isJsonNull }?.asString }.getOrNull().orEmpty()

    private fun JsonObject.num(name: String): Long =
        runCatching { get(name)?.takeIf { !it.isJsonNull }?.asLong }.getOrNull() ?: 0L

    private fun JsonObject.obj(name: String): JsonObject? =
        get(name)?.takeIf { it.isJsonObject }?.asJsonObject
}

/** 顶层分页入口，等价于 [NeteaseComments.fetchNeteaseCommentsPage]。 */
suspend fun fetchNeteaseCommentsPage(
    songId: Long,
    offset: Int = 0,
    limit: Int = 20,
    cookies: String = "",
): NeteaseCommentPage = NeteaseComments.fetchNeteaseCommentsPage(songId, offset, limit, cookies)

/** 顶层便利入口，等价于 [NeteaseComments.fetchNeteaseComments]（取第一页）。 */
suspend fun fetchNeteaseComments(
    songId: Long,
    limit: Int = 20,
): List<NeteaseComment> = NeteaseComments.fetchNeteaseComments(songId, limit)
