package com.sennagiapp.mgaide.ui.home

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ThumbUp
import com.sennagiapp.mgaide.ui.theme.AppIcons
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import top.yukonga.miuix.kmp.basic.PullToRefreshDefaults
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.data.CommentSendResult
import com.sennagiapp.mgaide.data.bili.BiliAuth
import com.sennagiapp.mgaide.data.bili.BiliComments
import com.sennagiapp.mgaide.data.netease.NeteaseAuth
import com.sennagiapp.mgaide.data.netease.NeteaseClient
import com.sennagiapp.mgaide.data.netease.NeteaseComments
import com.sennagiapp.mgaide.data.netease.NeteaseEmotes
import com.sennagiapp.mgaide.data.netease.NeteaseComment
import com.sennagiapp.mgaide.data.netease.NeteaseSession
import com.sennagiapp.mgaide.data.netease.fetchNeteaseCommentsPage
import com.sennagiapp.mgaide.data.playback.SeekBarMode
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import com.sennagiapp.mgaide.ui.components.MgGlassTabRow
import com.sennagiapp.mgaide.ui.components.SheetGlassIconButton
import com.sennagiapp.mgaide.ui.mine.nexioSheetBottomCropCompensationDp
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.ui.components.BiliQrLoginDialog
import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator
import com.sennagiapp.mgaide.ui.components.miuixProgressColors
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.sennagiapp.mgaide.ui.components.LocalMgaideSheetTitleInset
import com.sennagiapp.mgaide.ui.components.mgaideSheetContentInset
import com.sennagiapp.mgaide.ui.components.NeteaseQrLoginDialog
import com.sennagiapp.mgaide.ui.components.TabRowVariant
import com.sennagiapp.mgaide.ui.components.solidGlassFallbackColor
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.MgScopedMiuixTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons


import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.SinkFeedback
import top.yukonga.miuix.kmp.utils.pressable
import top.yukonga.miuix.kmp.material.GlassShape

/**
 * 播放页「负一屏」：封面左侧那一屏（手指从封面往右滑进入），顶部两条轨道 tab
 * （哔哩哔哩 / 网易云），显示当前曲目在对应平台的热门评论，底部可发表评论。
 *
 * 数据口径：
 * - 哔哩哔哩只认曲库自带的 bvId / bvLink，解析成 aid 后取视频评论；
 * - 网易云只认 wyyLink，取 songId 后取歌曲评论；
 * - 没有对应链接时给空态，不按标题去搜（同听歌记录上报的口径，避免认错翻唱/伴奏）。
 *
 * 数据与 UI 分离：分页状态在 [BiliCommentsState] / [NeteaseCommentsState]，
 * 由播放页持有——切歌立即静默加载，评论页滑过去时数据已就绪；列表 UI 滑到哪渲染到哪。
 * 发表评论也由这两个 State 承担：现场读登录态 → 调数据层 → 成功后本地插入列表顶部。
 */

/**
 * 哔哩哔哩评论分页状态：与评论页 UI 解耦，由播放页持有，切歌即静默加载。
 * 连续切歌靠取消旧 job 保证只保留最后一次；加载失败静默落空态，不打断预加载。
 */
class BiliCommentsState(private val scope: CoroutineScope) {
    var items by mutableStateOf<List<PlayerCommentItem>>(emptyList())
        private set
    var hasMore by mutableStateOf(true)
        private set
    var loading by mutableStateOf(false)
        private set
    var loaded by mutableStateOf(false)
        private set
    /** B 站是否未登录（决定底部「仅显示热评」提示）。 */
    var anonymous by mutableStateOf(true)
        private set
    /** 发表评论中（发送按钮转圈、禁重复提交）。 */
    var sending by mutableStateOf(false)
        private set
    /** 当前歌曲在哔哩哔哩有对应视频（曲库填了 bvId / bvLink）。融合列表与渠道选择都看它。 */
    var available by mutableStateOf(false)
        private set

    private var cursor = 0L
    private var source: String? = null
    private var sessData: String? = null
    private var loadJob: Job? = null
    private var moreJob: Job? = null
    /** 正在点赞中的评论 id：连点去抖，请求在飞时忽略二次点击。 */
    private val likingIds = HashSet<String>()

    /** 切歌重置并静默加载第一页。 */
    fun restart(newSource: String?, newSessData: String?) {
        source = newSource
        sessData = newSessData
        anonymous = newSessData.isNullOrBlank()
        available = !newSource.isNullOrBlank()
        loadJob?.cancel()
        moreJob?.cancel()
        items = emptyList()
        cursor = 0L
        hasMore = true
        loading = false
        loaded = false
        sending = false
        val src = source ?: return
        loading = true
        loadJob = scope.launch {
            val page = runCatching {
                BiliComments.fetchBiliCommentsPage(src, 0L, 20, sessData)
            }.getOrNull()
            if (!isActive) return@launch
            if (page != null) {
                items = page.comments.map {
                    PlayerCommentItem(
                        id = "b:${it.id}",
                        author = it.author,
                        avatar = it.avatar,
                        content = it.content,
                        likes = it.likes,
                        timeText = it.timeText,
                        platform = 0,
                        liked = it.liked,
                        replyCount = it.replyCount,
                        // 2026-12-04：B 站表情映射（UI 层换成真实图标）
                        emotes = it.emotes,
                        images = it.images.map { img -> PlayerCommentImage(img.url, img.width, img.height) },
                        subReplies = it.subReplies.map { sub ->
                            PlayerCommentSubReply(
                                id = "b:${sub.id}",
                                author = sub.author,
                                avatar = sub.avatar,
                                content = sub.content,
                                timeText = sub.timeText,
                                platform = 0,
                                emotes = sub.emotes,
                                images = sub.images.map { img -> PlayerCommentImage(img.url, img.width, img.height) },
                                likes = sub.likes,
                                liked = sub.liked,
                            )
                        },
                    )
                }
                cursor = page.next
                hasMore = !page.isEnd && page.comments.isNotEmpty()
            }
            loading = false
            loaded = true
        }
    }

    /** 追加下一页（列表 nearEnd 预取 / footer 点击兜底都会调）。 */
    fun loadMore() {
        val src = source ?: return
        if (loading || !hasMore) return
        loading = true
        moreJob?.cancel()
        moreJob = scope.launch {
            val page = runCatching {
                BiliComments.fetchBiliCommentsPage(src, cursor, 20, sessData)
            }.getOrNull()
            if (!isActive) return@launch
            if (page != null) {
                items = appendComments(items, page.comments.map {
                    PlayerCommentItem(
                        id = "b:${it.id}",
                        author = it.author,
                        avatar = it.avatar,
                        content = it.content,
                        likes = it.likes,
                        timeText = it.timeText,
                        platform = 0,
                        liked = it.liked,
                        replyCount = it.replyCount,
                        // 2026-12-04：B 站表情映射（UI 层换成真实图标）
                        emotes = it.emotes,
                        images = it.images.map { img -> PlayerCommentImage(img.url, img.width, img.height) },
                        subReplies = it.subReplies.map { sub ->
                            PlayerCommentSubReply(
                                id = "b:${sub.id}",
                                author = sub.author,
                                avatar = sub.avatar,
                                content = sub.content,
                                timeText = sub.timeText,
                                platform = 0,
                                emotes = sub.emotes,
                                images = sub.images.map { img -> PlayerCommentImage(img.url, img.width, img.height) },
                                likes = sub.likes,
                                liked = sub.liked,
                            )
                        },
                    )
                })
                cursor = page.next
                hasMore = !page.isEnd && page.comments.isNotEmpty()
            }
            loading = false
        }
    }

    /**
     * 发表评论。登录态现读 [BiliAuth]，与切歌时传入的 sessData 解耦——
     * 用户在评论页内扫码登录后，无需切歌就能发。成功后本地插到列表顶部。
     *
     * [reply] 非 null = 回复模式（2026-12-05 回复功能）：正文自动带
     * 「回复 @对象 : 」前缀（B 站官方客户端同款），成功后把回复插进主评论的楼中楼预览。
     */
    suspend fun post(text: String, context: Context, reply: CommentReplyTarget? = null): CommentSendResult {
        if (sending) return CommentSendResult(false, tr("正在发送中", ja = "送信中です", en = "Sending", hk = "正在發送中"))
        val session = BiliAuth.session(context)
            ?: return CommentSendResult(false, tr("请先登录 B 站后再发表评论", ja = "先に bilibili にログインしてください", en = "Sign in to bilibili to comment", hk = "請先登入 B 站再發表評論"))
        val src = source ?: return CommentSendResult(false, tr("视频信息未加载完成", ja = "動画情報を読み込めませんでした", en = "Video info is not loaded yet", hk = "影片資料未載入完成"))
        sending = true
        val rootId = reply?.root?.id?.removePrefix("b:")?.toLongOrNull()
        val parentId = reply?.sub?.id?.removePrefix("b:")?.toLongOrNull() ?: rootId
        // B 站口径：正文自带「回复 @xxx : 」前缀，服务端原样存储、客户端渲染时高亮 @ 部分
        val message = if (reply != null) "回复 @${reply.author} : $text" else text
        val result = try {
            BiliComments.sendComment(src, session.sessData, session.csrf, message, root = rootId, parent = parentId)
        } finally {
            sending = false
        }
        if (result.ok) {
            if (reply != null) {
                // 回复：插进主评论的楼中楼预览 + 计数 +1（展开弹窗下次拉取会拿到全量）
                val mine = PlayerCommentSubReply(
                    id = "b:${result.commentId ?: "local_${System.currentTimeMillis()}"}",
                    author = session.uname.ifBlank { tr("我", ja = "自分", en = "Me", hk = "我") },
                    avatar = session.avatar,
                    content = message,
                    timeText = tr("刚刚", ja = "たった今", en = "Just now", hk = "啱啱"),
                    platform = 0,
                )
                items = items.map {
                    if (it.id == reply.root.id) {
                        it.copy(replyCount = it.replyCount + 1, subReplies = it.subReplies + mine)
                    } else {
                        it
                    }
                }
            } else {
                val mine = PlayerCommentItem(
                    id = "b:${result.commentId ?: "local_${System.currentTimeMillis()}"}",
                    author = session.uname.ifBlank { tr("我", ja = "自分", en = "Me", hk = "我") },
                    avatar = session.avatar,
                    content = text.trim(),
                    likes = 0,
                    timeText = tr("刚刚", ja = "たった今", en = "Just now", hk = "啱啱"),
                    platform = 0,
                )
                items = listOf(mine) + items
            }
        }
        return result
    }

    /**
     * 点赞 / 取消点赞。乐观更新 liked + likes 让图标立刻切，接口失败回滚并 Toast。
     * 登录态现读 [BiliAuth]（同 post 口径，扫码登录后无需切歌即可点赞）。
     */
    fun toggleLike(item: PlayerCommentItem, context: Context) {
        if (!likingIds.add(item.id)) return
        val session = BiliAuth.session(context)
        if (session == null) {
            likingIds.remove(item.id)
            Toast.makeText(context, tr("请先登录 B 站后再点赞", ja = "先に bilibili にログインしてください", en = "Sign in to bilibili to like comments", hk = "請先登入 B 站再點讚"), Toast.LENGTH_SHORT).show()
            return
        }
        val src = source
        if (src == null) {
            likingIds.remove(item.id)
            return
        }
        val liked = !item.liked
        val prev = item
        items = items.map {
            if (it.id == item.id) it.copy(liked = liked, likes = (it.likes + if (liked) 1 else -1).coerceAtLeast(0)) else it
        }
        scope.launch {
            try {
                val ok = BiliComments.likeComment(src, session.sessData, session.csrf, item.id.removePrefix("b:"), liked)
                if (!ok) {
                    items = items.map { if (it.id == item.id) prev else it }
                    Toast.makeText(context, tr("点赞失败", ja = "いいねに失敗しました", en = "Failed to like", hk = "點讚失敗"), Toast.LENGTH_SHORT).show()
                }
            } finally {
                likingIds.remove(item.id)
            }
        }
    }

    /**
     * 楼中楼分页（展开弹窗用）。cursor 0 = 首页，之后传上一页 [SubReplyPage.nextCursor]。
     * 登录态现读 [BiliAuth]（同 post 口径）；失败返回 null 由 UI 兜底。
     */
    suspend fun fetchSubReplies(rootId: String, cursor: Long, context: Context): SubReplyPage? {
        val src = source ?: return null
        val page = runCatching {
            BiliComments.fetchBiliSubReplies(src, rootId.removePrefix("b:"), cursor, BiliAuth.session(context)?.sessData)
        }.getOrNull() ?: return null
        return SubReplyPage(
            items = page.comments.map {
                PlayerCommentSubReply(
                    id = "b:${it.id}",
                    author = it.author,
                    avatar = it.avatar,
                    content = it.content,
                    timeText = it.timeText,
                    platform = 0,
                    emotes = it.emotes,
                    images = it.images.map { img -> PlayerCommentImage(img.url, img.width, img.height) },
                    likes = it.likes,
                    liked = it.liked,
                )
            },
            nextCursor = page.nextCursor,
            isEnd = page.isEnd,
        )
    }

    /**
     * 楼中楼回复点赞（2026-12-05 用户「层级回复弹窗里也要做点赞按钮」）。
     * B 站点赞接口按 rpid 走，楼中楼回复与主评论同一套；成功 true，失败 false 由 UI 回滚。
     */
    suspend fun likeSubReply(subReplyId: String, liked: Boolean, context: Context): Boolean {
        val session = BiliAuth.session(context) ?: return false
        val src = source ?: return false
        return runCatching {
            BiliComments.likeComment(src, session.sessData, session.csrf, subReplyId.removePrefix("b:"), liked)
        }.getOrDefault(false)
    }
}

/**
 * 网易云评论分页状态：与评论页 UI 解耦，由播放页持有，切歌即静默加载。
 * restart 内部先解析 songId（163cn.tv 短链走逐跳解析兜底）再拉第一页。
 */
class NeteaseCommentsState(private val scope: CoroutineScope) {
    var items by mutableStateOf<List<PlayerCommentItem>>(emptyList())
        private set
    var hasMore by mutableStateOf(true)
        private set
    var loading by mutableStateOf(false)
        private set
    var loaded by mutableStateOf(false)
        private set
    /** 发表评论中。 */
    var sending by mutableStateOf(false)
        private set
    /** 当前歌曲在网易云有原曲（曲库填了 wyyLink）。 */
    var available by mutableStateOf(false)
        private set

    private var offset = 0
    private var resolvedId = 0L
    private var moreJob: Job? = null
    private var loadJob: Job? = null
    /** 切歌时传入的登录态：拉评论带上它，服务端才回 liked 已赞态（否则切回来变灰、能重复赞）。 */
    private var session: NeteaseSession? = null
    /** 正在点赞中的评论 id：连点去抖，请求在飞时忽略二次点击。 */
    private val likingIds = HashSet<String>()

    /** 拉评论用的 Cookie：登录整罐优先，兜底 MUSIC_U 拼接；未登录空串（匿名）。 */
    private fun pageCookies(): String {
        val s = session ?: return ""
        return s.cookies.takeIf { it.isNotBlank() } ?: NeteaseClient.sessionCookie(s.musicU)
    }

    /** 切歌重置并静默加载第一页。 */
    fun restart(newLink: String?, newSession: NeteaseSession? = null) {
        session = newSession
        loadJob?.cancel()
        moreJob?.cancel()
        available = !newLink.isNullOrBlank()
        items = emptyList()
        offset = 0
        hasMore = true
        loading = false
        loaded = false
        sending = false
        resolvedId = 0L
        val src = newLink ?: return
        loading = true
        loadJob = scope.launch {
            // 普通链接同步解析；163cn.tv 等短链 songIdFromLink 会得 0，走逐跳解析兜底
            val id = NeteaseClient.songIdFromLink(src).takeIf { it > 0L }
                ?: NeteaseClient.resolveShareLinkSongId(src).takeIf { it > 0L }
            if (!isActive) return@launch
            if (id == null) {
                loading = false
                loaded = true
                return@launch
            }
            resolvedId = id
            val page = runCatching { fetchNeteaseCommentsPage(id, 0, 20, pageCookies()) }.getOrNull()
            if (!isActive) return@launch
            if (page != null) {
                items = page.comments.map {
                    PlayerCommentItem(
                        id = "n:${it.id}",
                        author = it.author,
                        avatar = it.avatar,
                        content = it.content,
                        likes = it.likes,
                        timeText = it.timeText,
                        platform = 1,
                        liked = it.liked,
                        replyCount = it.replyCount,
                        subReplies = it.subReplies.map { sub ->
                            PlayerCommentSubReply(
                                id = "n:${sub.id}",
                                author = sub.author,
                                avatar = sub.avatar,
                                content = sub.content,
                                timeText = sub.timeText,
                                platform = 1,
                                likes = sub.likes,
                                liked = sub.liked,
                            )
                        },
                    )
                }
                offset = page.nextOffset
                hasMore = page.hasMore && page.comments.isNotEmpty()
            }
            loading = false
            loaded = true
        }
    }

    /** 追加下一页（列表 nearEnd 预取 / footer 点击兜底都会调）。 */
    fun loadMore() {
        val id = resolvedId.takeIf { it > 0L } ?: return
        if (loading || !hasMore) return
        loading = true
        moreJob?.cancel()
        moreJob = scope.launch {
            val page = runCatching { fetchNeteaseCommentsPage(id, offset, 20, pageCookies()) }.getOrNull()
            if (!isActive) return@launch
            if (page != null) {
                items = appendComments(items, page.comments.map {
                    PlayerCommentItem(
                        id = "n:${it.id}",
                        author = it.author,
                        avatar = it.avatar,
                        content = it.content,
                        likes = it.likes,
                        timeText = it.timeText,
                        platform = 1,
                        liked = it.liked,
                        replyCount = it.replyCount,
                        emotes = NeteaseEmotes,
                        subReplies = it.subReplies.map { sub ->
                            PlayerCommentSubReply(
                                id = "n:${sub.id}",
                                author = sub.author,
                                avatar = sub.avatar,
                                content = sub.content,
                                timeText = sub.timeText,
                                platform = 1,
                                likes = sub.likes,
                                liked = sub.liked,
                                emotes = NeteaseEmotes,
                                replyToAuthor = neteaseReplyToAuthor(sub, it.id, it.subReplies),
                            )
                        },
                    )
                })
                offset = page.nextOffset
                hasMore = page.hasMore && page.comments.isNotEmpty()
            }
            loading = false
        }
    }

    /**
     * 发表评论。登录态现读 [NeteaseAuth]，songId 用切歌时解析好的。成功后本地插到列表顶部。
     *
     * [reply] 非 null = 回复模式：数据层改走独立 reply 端点（2026-12-06，add 接口
     * 不认 commentId、只发普通评论），成功后把回复插进主评论的楼中楼预览
     * （正文不拼「回复 @xxx」前缀 —— 网易云层级由 beRepliedCommentId 表达，渲染时拼）。
     */
    suspend fun post(text: String, context: Context, reply: CommentReplyTarget? = null): CommentSendResult {
        if (sending) return CommentSendResult(false, tr("正在发送中", ja = "送信中です", en = "Sending", hk = "正在發送中"))
        val session = NeteaseAuth.session(context)
            ?: return CommentSendResult(false, tr("请先登录网易云后再发表评论", ja = "先に NetEase Cloud Music にログインしてください", en = "Sign in to NetEase Cloud Music to comment", hk = "請先登入網易雲再發表評論"))
        val id = resolvedId.takeIf { it > 0L }
            ?: return CommentSendResult(false, tr("歌曲信息未加载完成", ja = "曲情報を読み込めませんでした", en = "Song info is not loaded yet", hk = "歌曲資料未載入完成"))
        sending = true
        // 网易云 reply 端点的 commentId = 被回复评论 id（主评论或楼内子回复均可，
        // 服务端按它落 beRepliedCommentId）；回复楼内某条时取 sub 的 id（2026-12-06）
        val replyToId = (reply?.sub?.id ?: reply?.root?.id)?.removePrefix("n:")
        val result = try {
            NeteaseComments.sendComment(id, session, text, replyCommentId = replyToId)
        } finally {
            sending = false
        }
        if (result.ok) {
            if (reply != null) {
                val mine = PlayerCommentSubReply(
                    id = "n:${result.commentId ?: "local_${System.currentTimeMillis()}"}",
                    author = session.nickname.ifBlank { tr("我", ja = "自分", en = "Me", hk = "我") },
                    avatar = session.avatarUrl,
                    content = text.trim(),
                    timeText = tr("刚刚", ja = "たった今", en = "Just now", hk = "啱啱"),
                    platform = 1,
                    emotes = NeteaseEmotes,
                    // 楼层互评（回复对象是子回复）：本地立即渲染「回复 @xxx」前缀，
                    // 与刷新后的 beRepliedCommentId 渲染口径一致
                    replyToAuthor = reply.sub?.author.orEmpty(),
                )
                items = items.map {
                    if (it.id == reply.root.id) {
                        it.copy(replyCount = it.replyCount + 1, subReplies = it.subReplies + mine)
                    } else {
                        it
                    }
                }
            } else {
                val mine = PlayerCommentItem(
                    id = "n:${result.commentId ?: "local_${System.currentTimeMillis()}"}",
                    author = session.nickname.ifBlank { tr("我", ja = "自分", en = "Me", hk = "我") },
                    avatar = session.avatarUrl,
                    content = text.trim(),
                    likes = 0,
                    timeText = tr("刚刚", ja = "たった今", en = "Just now", hk = "啱啱"),
                    platform = 1,
                    emotes = NeteaseEmotes,
                )
                items = listOf(mine) + items
            }
        }
        return result
    }

    /**
     * 点赞 / 取消点赞。乐观更新 liked + likes 让图标立刻切，接口失败回滚并 Toast。
     * 登录态现读 [NeteaseAuth]，songId 用切歌时解析好的（同 post 口径）。
     */
    fun toggleLike(item: PlayerCommentItem, context: Context) {
        if (!likingIds.add(item.id)) return
        val session = NeteaseAuth.session(context)
        if (session == null || !session.isValid) {
            likingIds.remove(item.id)
            Toast.makeText(context, tr("请先登录网易云后再点赞", ja = "先に NetEase Cloud Music にログインしてください", en = "Sign in to NetEase Cloud Music to like comments", hk = "請先登入網易雲再點讚"), Toast.LENGTH_SHORT).show()
            return
        }
        val id = resolvedId.takeIf { it > 0L }
        if (id == null) {
            likingIds.remove(item.id)
            return
        }
        val liked = !item.liked
        val prev = item
        items = items.map {
            if (it.id == item.id) it.copy(liked = liked, likes = (it.likes + if (liked) 1 else -1).coerceAtLeast(0)) else it
        }
        scope.launch {
            try {
                val ok = NeteaseComments.likeComment(id, session, item.id.removePrefix("n:"), liked)
                if (!ok) {
                    items = items.map { if (it.id == item.id) prev else it }
                    Toast.makeText(context, tr("点赞失败", ja = "いいねに失敗しました", en = "Failed to like", hk = "點讚失敗"), Toast.LENGTH_SHORT).show()
                }
            } finally {
                likingIds.remove(item.id)
            }
        }
    }

    /**
     * 楼中楼分页（展开弹窗用）。cursor -1 = 首页，之后传上一页 [SubReplyPage.nextCursor]。
     * Cookie 走 [pageCookies]（登录态才回 liked）；失败返回 null 由 UI 兜底。
     */
    suspend fun fetchSubReplies(rootId: String, cursor: Long): SubReplyPage? {
        val id = resolvedId.takeIf { it > 0L } ?: return null
        val page = runCatching {
            NeteaseComments.fetchNeteaseSubReplies(id, rootId.removePrefix("n:"), cursor, pageCookies())
        }.getOrNull() ?: return null
        return SubReplyPage(
            items = page.comments.map {
                PlayerCommentSubReply(
                    id = "n:${it.id}",
                    author = it.author,
                    avatar = it.avatar,
                    content = it.content,
                    timeText = it.timeText,
                    platform = 1,
                    likes = it.likes,
                    liked = it.liked,
                    emotes = NeteaseEmotes,
                    replyToAuthor = neteaseReplyToAuthor(it, rootId.removePrefix("n:"), page.comments),
                )
            },
            nextCursor = page.nextCursor,
            isEnd = page.isEnd,
        )
    }

    /**
     * 楼中楼回复点赞。网易云点赞接口按 commentId 走，楼层回复与主评论同一套；
     * 成功 true，失败 false 由 UI 回滚。
     */
    suspend fun likeSubReply(subReplyId: String, liked: Boolean, context: Context): Boolean {
        val session = NeteaseAuth.session(context) ?: return false
        val id = resolvedId.takeIf { it > 0L } ?: return false
        return runCatching {
            NeteaseComments.likeComment(id, session, subReplyId.removePrefix("n:"), liked)
        }.getOrDefault(false)
    }
}

/**
 * 网易云楼层内互评的「回复 @昵称」来源（2026-12-06 层级回复适配）。
 *
 * 网易云与 B 站不同：正文**不带**「回复 @xxx : 」前缀，层级由子回复的
 * `beRepliedCommentId` 字段表达 —— 指向同楼另一条子回复 = 楼内互评（web 端渲染
 * 「回复 @昵称」）；指向主评论 = 直接回复主楼（web 端也不显示前缀）。
 * 昵称只能在**可见集合**内解析（预览卡用预览集、弹窗用当前页），跨页查不到返回空、
 * 该条按普通回复渲染，与网易云 web 的可见性口径一致。
 */
private fun neteaseReplyToAuthor(
    sub: NeteaseComment,
    rootId: String,
    visibleSubs: List<NeteaseComment>,
): String {
    if (sub.beRepliedCommentId.isBlank() || sub.beRepliedCommentId == rootId) return ""
    return visibleSubs.firstOrNull { it.id == sub.beRepliedCommentId }?.author.orEmpty()
}

@Composable
fun PlayerCommentsView(
    accentColor: Color,
    bili: BiliCommentsState,
    netease: NeteaseCommentsState,
    /** 弹窗状态由宿主持有（见下方 [PlayerCommentsComposeState] 的说明），这里只读与转发。 */
    compose: PlayerCommentsComposeState,
    /**
     * 播放页 ViewModel：顶部控制区（2026-12-04 用户「评论区顶部也加上歌词页顶部一样的
     * 控制区域」）读歌名/封面/播放态/进度插值全靠它。
     */
    viewModel: MusicViewModel,
    /** 进度条拖动模式（与歌词页同款透传）。 */
    seekBarMode: SeekBarMode = SeekBarMode.TAP,
    modifier: Modifier = Modifier,
    /** 评论页是否正处于 pager 当前页：滑进来为 true，用于把列表拉回第一条。 */
    active: Boolean = true,
    /**
     * 是否渲染底部「写评论」入口。
     *
     * 2026-12-03 用户「去掉评论输入框，背屏不做发布评论」——背屏传 false。
     */
    showComposeLauncher: Boolean = true,
    /**
     * 是否渲染顶部控制区（歌词页同款：专辑图/歌名歌手/播放键/进度条）。
     * 背屏只有 212dp 高且走了精简口径（同日用户「歌词页不用显示进度条、播放暂停按钮」），
     * 评论页同口径传 false。
     */
    showTopHeader: Boolean = true,
    /**
     * 顶部小专辑图作为封面飞行锚点的身份（null = 不参与上报）。
     *
     * 2026-12-12 用户「评论页的下拉和展开，那个专辑图没做连贯动效，参考歌词页做一下」：
     * 播放页的评论页传 [com.sennagiapp.mgaide.ui.components.playback.PlayerSheetArtworkAnchor.COMMENTS_PAGE]，
     * 停在评论页下拉时封面就从这张小图起飞；背屏与其它宿主传 null。
     */
    artworkAnchor: com.sennagiapp.mgaide.ui.components.playback.PlayerSheetArtworkAnchor? = null,
    /** 正文字号（sp）。背屏传与主页歌手名一致的 13sp。 */
    contentFontSizeSp: Float = 13f,
    /** 昵称字号（sp）。 */
    authorFontSizeSp: Float = 13f,
    /** 时间字号（sp）。 */
    timeFontSizeSp: Float = 11f,
    /** 头像边长（dp）。 */
    avatarSize: androidx.compose.ui.unit.Dp = 32.dp,
    /**
     * 列表项横向内边距（dp）。
     *
     * 播放页由本组件自己留边，因此默认 20dp；背屏已由调用方在外层做过摄像头避让与
     * 右缘留白（可用宽度只剩约 191dp），这里传 0 免得二次挤压。
     */
    rowPaddingHorizontal: androidx.compose.ui.unit.Dp = 20.dp,
    /**
     * 播放页局部深浅档（null = 跟随全局）。
     *
     * 2026-12-08 用户「播放页的评论区块的文字颜色没做深浅处理，这个要跟随播放页的编辑页的
     * 深浅模式进行变化。包括评论区块呼出的那个评论弹窗的背景色也是」：
     * 评论页所有读 `MiuixTheme.colorScheme` 的地方（昵称/时间/楼层卡/空态/输入弹窗）
     * 此前都拿全局深浅，播放页选「深色」而全局「浅色」时不跟手。这里按调用方的
     * 播放页明暗档覆写一次，弹窗再把同一个值传给 `MgaideBlurBottomSheet.darkTheme`。
     */
    dark: Boolean? = null,
    /**
     * 当前曲目是否属于「直播切片」。
     *
     * 2026-12-12 用户「切片的歌曲改成不许用户评论」：
     * 切片是主播直播的二次剪辑，评论该落在原直播场次，落在切片条目下没意义，
     * 而且 B 站/网易云对这类曲目往往也没有可用的评论区（bvId 指向的是切片视频本身）。
     * 这里只做**读**的保留（评论照常展示、翻页照常可用），只关掉「写」的两个入口：
     * 底部悬浮输入条 + 点评论行的回复弹窗，两者都由 [canCompose] 统一收口。
     */
    sliceOnly: Boolean = false,
) {
    // 弹窗渲染在宿主层（pager 之外），拿不到这里的 CompositionLocal —— 必须显式带过去
    LaunchedEffect(dark) { compose.dark = dark }

    // 能否写评论：切片曲目一律不许（见形参 [sliceOnly] 的说明）。
    // 宿主持有的弹窗状态也同步一份，避免上一首歌开着输入框、切到切片后弹窗还留着。
    val canCompose = showComposeLauncher && !sliceOnly
    LaunchedEffect(canCompose) {
        if (!canCompose) compose.closeForReadOnly()
    }

    // 这首歌有哪些社区：曲库里填了 bvId/bvLink = B 站有，填了 wyyLink = 网易云有。
    // 单社区时强制走该渠道（不显示渠道选择），双社区时默认发到第一个可用的。
    val hasBili = bili.available
    val hasNetease = netease.available
    // 把可用性同步给宿主持有的弹窗状态：渠道选择的显隐、单社区强制都读它
    LaunchedEffect(hasBili, hasNetease) {
        compose.hasBili = hasBili
        compose.hasNetease = hasNetease
    }
    // 融合列表：两个社区的评论按点赞倒序穿插成一条（用户口径：去掉切换 tab，加平台标识）。
    // 排序只在「评论集合」变化（加载 / 翻页）时重算；点赞只改 likes/liked 不触发重排——
    // 平台自身也不因点赞重排，否则点一下赞评论就当面跳位置。
    val context = LocalContext.current
    val mergedOrderKey = remember(bili.items, netease.items) {
        (bili.items + netease.items).joinToString(" ") { it.id }
    }
    val mergedOrder = remember(mergedOrderKey) { mergeComments(bili.items, netease.items).map { it.id } }
    val merged = remember(mergedOrder, bili.items, netease.items) {
        val live = HashMap<String, PlayerCommentItem>(mergedOrder.size)
        bili.items.forEach { live[it.id] = it }
        netease.items.forEach { live[it.id] = it }
        mergedOrder.mapNotNull { live[it] }
    }
    // 点赞分发：0 = B 站 / 1 = 网易云；未登录由各自 state 弹 Toast
    val onToggleLike: (PlayerCommentItem) -> Unit = {
        if (it.platform == 0) bili.toggleLike(it, context) else netease.toggleLike(it, context)
    }
    // 打开楼中楼展开弹窗（宿主渲染，见 PlayerCommentsComposeHost）
    val onOpenSubReply: (PlayerCommentItem) -> Unit = { compose.subReplyItem = it }
    // 点击评论行 → 回复该评论（2026-12-05 回复功能）
    // 2026-12-12 切片曲目不许评论：canCompose 为 false 时这里退化成空操作，
    // 列表行的点击依旧有按压反馈，只是不再弹输入框。
    val onReplyComment: (PlayerCommentItem) -> Unit = {
        if (canCompose) {
            compose.replyTarget = CommentReplyTarget(root = it)
            compose.sheetOpen = true
        }
    }
    val mergedLoaded = bili.loaded || netease.loaded
    val mergedLoading = bili.loading || netease.loading
    val mergedHasMore = (hasBili && bili.hasMore) || (hasNetease && netease.hasMore)

    val listState = rememberLazyListState()
    // 列表文字色按播放页局部明暗档走（见形参 [dark] 的说明），
    // 所以整块内容都放进作用域主题里。
    MgScopedMiuixTheme(dark = dark) {
    // 2026-12-19 用户「你住手吧，越改越乱了，改回这个对话之前的，然后把评论框改成实色吧」：
    // 评论区底部输入框不再走玻璃采样（miuix 0.9.5-rc06 的 LayerBackdropNode 改为
    // 「只录不画」后，采样层录进来的列表内容在玻璃模糊下出现带硬边的色块伪影，
    // 多轮排查未能定位到可修的点），改为全 App 同一档的实色胶囊 —— 形态、描边、
    // 投影、染色层全部保留，只是不再透出背后的内容。采样层随之整体撤掉。
    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶部控制区（2026-12-04 用户「评论区顶部也加上歌词页顶部一样的控制区域」）：
            // 专辑图 + 歌名歌手 + 播放键 + 粗进度条，与歌词页完全同一块组件。
            // 2026-12-12 用户「评论页的下拉和展开，那个专辑图没做连贯动效，参考歌词页做一下」：
            // 这里原来固定不上报锚点，导致停在评论页下拉时飞行终点还是封面页那张已滑走的大卡片。
            // 现在按宿主传入的 [artworkAnchor] 上报（播放页传 COMMENTS_PAGE，背屏传 null）。
            // 背屏不渲染（showTopHeader = false，精简口径）。
            val progressState = rememberLyricsProgressClock(viewModel)
            if (showTopHeader) {
                LyricsTopControlHeader(
                    viewModel = viewModel,
                    accentColor = accentColor,
                    seekBarMode = seekBarMode,
                    progressState = progressState,
                    artworkAnchor = artworkAnchor,
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // 顶部 / 底部渐进式淡化盒：包在采样盒外面（DstIn 遮罩不进采样）。
                // 只有对应方向还能滚（canScrollBackward/Forward）才画该端遮罩——静止在
                // 顶/底时首末条不被淡化。canScroll* 是 State，draw 阶段读取只触发重绘不重组。
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            val h = size.height
                            if (h <= 0f) return@drawWithContent
                            val fadePx = 24.dp.toPx()
                            var top = if (listState.canScrollBackward) fadePx else 0f
                            var bottom = if (listState.canScrollForward) fadePx else 0f
                            val total = top + bottom
                            if (total > h) {
                                val k = h / total
                                top *= k
                                bottom *= k
                            }
                            if (top <= 0f && bottom <= 0f) return@drawWithContent
                            val stops = buildList {
                                if (top > 0f) {
                                    add(0f to Color.Transparent)
                                    add((top / h).coerceIn(0f, 1f) to Color.Black)
                                }
                                if (bottom > 0f) {
                                    add(((h - bottom) / h).coerceIn(0f, 1f) to Color.Black)
                                    add(1f to Color.Transparent)
                                }
                            }
                            drawRect(
                                brush = Brush.verticalGradient(*stops.toTypedArray()),
                                blendMode = BlendMode.DstIn,
                            )
                        },
                ) {
                    // 列表盒（2026-12-19 起不再挂玻璃采样层，输入框已改实色）
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            // 竖直拖拽就地吃掉：滑动列表不再触发播放界面下滑关闭，
                            // 列表之外（顶部控制区 / 平板左栏）维持原行为。
                            // 只有真有内容可滑时才拦（见 blockSheetVerticalDrag 的说明）。
                            .blockSheetVerticalDrag(enabled = mergedLoaded && merged.isNotEmpty()),
                    ) {
                        CommentList(
                            items = merged,
                            hasMore = mergedHasMore,
                            loading = mergedLoading,
                            loaded = mergedLoaded,
                            emptyTitle = when {
                                // 有平台但还没评论：保持原口径（这是"评论为空"，不是"没上架"）
                                hasBili && hasNetease -> tr("两个社区都还没有评论", ja = "どちらのコミュニティにもまだコメントがありません", en = "No comments on either platform yet", hk = "兩個社區都仲未有評論")
                                hasBili -> tr("这首歌没有关联的 B 站视频", ja = "この曲に紐づく bilibili 動画がありません", en = "No bilibili video linked to this song", hk = "呢首歌冇關聯嘅 B 站影片")
                                hasNetease -> tr("这首歌没有网易云链接", ja = "この曲に NetEase のリンクがありません", en = "No NetEase link for this song", hk = "呢首歌冇網易雲連結")
                                // 完全没有关联社区（2026-12-09 用户口径）
                                else -> tr("这首歌曲没有平台上架", ja = "この曲はどのプラットフォームにも配信されていません", en = "This song isn't on any platform", hk = "呢首歌冇平台上架")
                            },
                            // 2026-12-09 用户「没有关联社区时显示『这首歌曲没有平台上架』就行了，
                            // 不需要副文本说明」：空态副文案整体撤掉（只留主标题），
                            // 主标题也统一收成一句 —— 不再按"缺 B 站 / 缺网易云"分三种说法，
                            // 用户要的是「这首歌没有平台上架」这一个口径。
                            emptyHint = "",
                            accentColor = accentColor,
                            // 匿名态只有 3 条热评且不能翻页，底部明确告知原因
                            footerHint = if (hasBili && bili.anonymous) tr("B站未登录 · 仅显示热评", ja = "bilibili 未ログイン · 人気コメントのみ表示", en = "Not signed in to bilibili · top comments only", hk = "B站未登入 · 只顯示熱評") else null,
                            onLoadMore = {
                                if (hasBili && bili.hasMore && !bili.loading) bili.loadMore()
                                if (hasNetease && netease.hasMore && !netease.loading) netease.loadMore()
                            },
                            onToggleLike = onToggleLike,
                            onOpenSubReply = onOpenSubReply,
                            onReply = onReplyComment,
                            active = active,
                            contentFontSizeSp = contentFontSizeSp,
                            authorFontSizeSp = authorFontSizeSp,
                            timeFontSizeSp = timeFontSizeSp,
                            avatarSize = avatarSize,
                            rowPaddingHorizontal = rowPaddingHorizontal,
                            // 悬浮输入条不再参与 Column 布局，列表自己垫高避让（54 条高 + 8 底距 + 12 呼吸）
                            bottomContentPadding = if (canCompose) 74.dp else 0.dp,
                            listState = listState,
                        )
                    }
                }
            }
        }
        // 悬浮输入条：点击只把展开标志交给宿主，弹窗由宿主在整页之上渲染
        if (canCompose) {
            CommentComposeLauncher(
                // 头像：当前可用登录头像（B站优先，其次网易云），未登录给 Person 占位
                avatarUrl = BiliAuth.session(context)?.avatar?.takeIf { it.isNotBlank() }
                    ?: NeteaseAuth.session(context)?.avatarUrl?.takeIf { it.isNotBlank() }
                    ?: "",
                accentColor = accentColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                onClick = compose.onOpen,
            )
        }
    }
    }
}

/**
 * 回复目标（2026-12-05 用户「点击对应对话进行回复对应评论」）：
 * [root] 被回复的主评论；[sub] 非 null = 楼中楼弹窗里点的是某条子回复（B 站 root/parent 分开传）。
 */
data class CommentReplyTarget(
    val root: PlayerCommentItem,
    val sub: PlayerCommentSubReply? = null,
) {
    /** 展示用的对象昵称。 */
    val author: String get() = sub?.author ?: root.author

    /**
     * 这条回复该发往哪个平台（0 = B 站 / 1 = 网易云）。
     *
     * 以 [root] 为准：楼中楼里的子回复必然与主评论同平台（跨平台不会有同一条对话），
     * 而 [sub] 在本地刚插入时 platform 可能还没回填。
     */
    val platform: Int get() = root.platform
}

/**
 * 本轮真正要发往的平台列表（2026-12-08 修「回复 B 站评论却要求登录网易云」）。
 *
 * 抽成纯函数是为了可测：改前 UI 的登录门和 [PlayerCommentsComposeState] 的提交逻辑
 * **各算了一遍**，登录门那份漏了回复模式，于是「回复 B 站评论、没登录网易云」时
 * 输入框被整块顶掉换成登录按钮，用户根本没法回复。
 *
 * @param replyPlatform 回复模式下被回复评论所在平台；null = 普通发表评论
 * @param biliEnabled / @param neteaseEnabled 普通模式下两个平台的开关
 */
internal fun commentTargets(
    replyPlatform: Int?,
    biliEnabled: Boolean,
    neteaseEnabled: Boolean,
): List<Int> = if (replyPlatform != null) {
    // 回复模式只发被回复评论所在平台：另一平台没有这条对话，发了也没意义，
    // 而且**不该**因为没登录它而阻断本次回复。
    listOf(replyPlatform)
} else {
    buildList {
        if (biliEnabled) add(0)
        if (neteaseEnabled) add(1)
    }
}

/** 评论弹窗的宿主侧状态：谁渲染评论页，谁就持有它（见 [PlayerCommentsView] 的说明）。 */
class PlayerCommentsComposeState {
    var sheetOpen by mutableStateOf(false)
        internal set
    var loginTab by mutableIntStateOf(-1)
        internal set
    var hasBili by mutableStateOf(false)
        internal set
    var hasNetease by mutableStateOf(false)
        internal set
    /** 展开的楼中楼：非 null 时渲染子回复弹窗（谁渲染评论页，谁就持有它）。 */
    var subReplyItem by mutableStateOf<PlayerCommentItem?>(null)
        internal set
    /** 当前回复目标：非 null 时评论弹窗切「回复 @xxx」模式。 */
    var replyTarget by mutableStateOf<CommentReplyTarget?>(null)
        internal set

    /**
     * 登录态版本号：扫码登录成功时 +1。
     *
     * [BiliAuth.isLoggedIn] / [NeteaseAuth.isLoggedIn] 读的是 SharedPreferences，
     * **不是快照状态**，重组时读到新值也只能靠"恰好发生了别的原因引起的重组"。
     * 输入弹窗的登录门（`pendingLogin`）就是靠它计算的 —— 不观察这个计数器的话，
     * 扫码登录成功后弹窗仍停在"登录哔哩哔哩"按钮那一块，用户必须关掉再打开才会变成输入框。
     * 2026-12-08 修回复能力时一并补上。
     */
    var loginEpoch by mutableIntStateOf(0)
        internal set
    /**
     * 播放页局部深浅档（null = 跟随全局）。
     *
     * 弹窗渲染在宿主层、pager 之外，读不到评论页的作用域主题，只能由
     * [PlayerCommentsView] 把播放页明暗档同步过来，弹窗再显式转发给
     * `MgaideBlurBottomSheet.darkTheme`（否则弹窗底色恒按全局深浅走）。
     */
    var dark by mutableStateOf<Boolean?>(null)
        internal set

    /** 打开输入弹窗（平台启用态在弹窗内自管，默认双启用）。 */
    val onOpen: () -> Unit = { sheetOpen = true }

    /**
     * 当前曲目不许写评论时强制收起输入弹窗（切片曲目，见 [PlayerCommentsView] 的 sliceOnly）。
     *
     * 只关输入/回复，不动楼中楼查看弹窗 —— 那一个是纯读的。
     */
    internal fun closeForReadOnly() {
        sheetOpen = false
        replyTarget = null
    }
}

/**
 * 评论弹窗（宿主层调用，必须渲染在任何 pager 之外）：
 * 输入弹窗 + 扫码登录弹窗，登录成功后自动弹回输入框。
 */
@Composable
fun PlayerCommentsComposeHost(
    compose: PlayerCommentsComposeState,
    bili: BiliCommentsState,
    netease: NeteaseCommentsState,
    accentColor: Color,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // 楼中楼展开弹窗（同弹窗口径：渲染在整页之上，随宿主走）
    compose.subReplyItem?.let { subItem ->
        SubReplySheet(
            item = subItem,
            bili = bili,
            netease = netease,
            accentColor = accentColor,
            dark = compose.dark,
            // 点某条子回复 → 以它为回复对象拉起输入弹窗（2026-12-05 回复功能）
            onReplySubReply = { root, sub ->
                compose.replyTarget = CommentReplyTarget(root = root, sub = sub)
                compose.sheetOpen = true
            },
            onDismiss = { compose.subReplyItem = null },
        )
    }

    // 发表评论弹窗放在楼中楼弹窗**之后**渲染（2026-12-05 用户「在查看层级回复弹窗里
    // 触发对应用户评论时，评论弹窗层级不够被遮住了」）：两者都是就地绘制的同级浮层，
    // 后组合者在上面 —— 楼中楼里点回复时，输入弹窗要压在楼中楼之上。
    if (compose.sheetOpen) {
        CommentComposeSheet(
            bili = bili,
            netease = netease,
            accentColor = accentColor,
            dark = compose.dark,
            scope = scope,
            context = context,
            replyTarget = compose.replyTarget,
            /** 登录态版本号：扫码登录成功后递增，用来让登录门重算（见 [PlayerCommentsComposeState.loginEpoch]）。 */
            loginEpoch = compose.loginEpoch,
            onRequestLogin = { platform ->
                compose.sheetOpen = false
                compose.loginTab = platform
            },
            onDismiss = {
                compose.sheetOpen = false
                compose.replyTarget = null
            },
        )
    }

    // 扫码登录弹窗（2026-12-05 用户「登录二维码弹窗没有关闭动画」）：两个弹窗常驻组合、
    // show 跟随 loginTab —— `if (loginTab >= 0) { dialog(show = true) }` 的写法会在关闭
    // 瞬间销毁组合，NexioUI 的收起动画没机会播（账号页 628 同款修法）。
    // show=false 时弹窗内部的轮询 LaunchedEffect 直接 return，不耗资源。
    val onQrLoggedIn: () -> Unit = {
        compose.loginTab = -1
        compose.sheetOpen = true
        // 让输入弹窗的登录门重算（isLoggedIn 读的是 prefs，不是快照状态）
        compose.loginEpoch++
        Toast.makeText(context, tr("登录成功，可以发表评论了", ja = "ログインしました。コメントできます", en = "Signed in. You can comment now", hk = "登入成功，可以發表評論喇"), Toast.LENGTH_SHORT).show()
    }
    BiliQrLoginDialog(
        show = compose.loginTab == 0,
        onLoggedIn = { onQrLoggedIn() },
        onDismissRequest = { compose.loginTab = -1 },
    )
    NeteaseQrLoginDialog(
        show = compose.loginTab == 1,
        onLoggedIn = { onQrLoggedIn() },
        onDismissRequest = { compose.loginTab = -1 },
    )
}

/** 悬浮输入条胶囊高度（与 mini 播放器同档，全圆角半径 = 半高）。 */
private val CommentBarHeight = 54.dp

/** 登录按钮平台色：哔哩哔哩蓝 / 网易云红（2026-12-05 用户口径）。 */
private val BiliLoginBlue = Color(0xFF00A1D6)
private val NeteaseLoginRed = Color(0xFFC20C0C)

/** 平台开关胶囊提示「点了 × 就不再显示」的 SharedPreferences key。 */
private const val COMPOSE_PLATFORM_HINT_DISMISSED = "compose_platform_hint_dismissed"

/**
 * 悬浮输入条：54dp 全圆角胶囊浮在评论列表底部之上，内容从它背后滚过。
 *
 * 2026-12-19 用户「你住手吧，越改越乱了，改回这个对话之前的，然后把评论框改成实色吧」：
 * 不再走玻璃采样（miuix 0.9.5-rc06 的 LayerBackdropNode 改为「只录不画」后，采样层内容
 * 在玻璃模糊下出现带硬边的色块伪影），统一走实色胶囊 —— 颜色取 [solidGlassFallbackColor]
 * （与底栏 / mini / 左侧栏关闭态同一档），描边、投影、染色层、按压反馈全部保留。
 * 不参与 Column 布局——调用方 align(BottomCenter)，列表用 contentPadding 避让。
 */
@Composable
private fun CommentComposeLauncher(
    avatarUrl: String,
    /**
     * 播放控件强调色（= 播放页 `playerAccent`：深色档白、浅色档封面主色压到近黑）。
     * 2026-12-12 用户「评论输入框改成跟随其他播放控件的颜色」—— 直接用这个色，
     * 不再自己判明暗（见下方染色层注释）。
     */
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val launcherInteraction = remember { MutableInteractionSource() }
    // 2026-12-19 起输入框恒为实色（见函数头注释），不再按 isDark / 高级材质开关分支。
    val fallbackBorderColor = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    // 2026-12-12 用户「评论输入框改成跟随其他播放控件的颜色，深色就淡白，浅色就淡黑」，
    // 随后「你做反了，换一下」，再后来「你还是没做对啊。深色模式是指夜间模式下啊，
    // 夜间模式它要变白啊，怎么还是黑的，浅色模式道理一样。而且明明控制区域和字体
    // 颜色的颜色都对了，这个你怎么就不理解」。
    //
    // 前两版都错在**判断依据**而不是色值方向：
    //   第一版 `isDark = MiuixTheme...background.luminance() < 0.5f` —— 读全局主题；
    //   第二版改用 `accentColor` 当染色源（方向对了），但 `isDark` 仍然读 MiuixTheme，
    //   于是「玻璃用浅色 style + 染色用白色」这种半对半错的状态还在。
    // 现在染色源与玻璃档**都**从 accentColor 推：深色档白 → 淡白，浅色档近黑 → 淡黑，
    // 与播放/上一首/下一首那排控件、以及歌名字体色永远是同一档，不可能再反过来。
    val barVeil = accentColor
    // 0.12 太淡，浅色档（近黑）几乎看不出染色，深色档（白）也不够"淡白"。
    // 提到 0.18 才是肉眼可辨、又不盖住玻璃质感的程度。
    val barVeilAlpha = 0.18f
    Box(
        modifier = modifier
            .padding(horizontal = 22.dp)
            .padding(bottom = 8.dp)
            .height(CommentBarHeight),
    ) {
        // 实色材质 + 手势都挂在最外层；内容包在里层 Row。
        // ⚠️ pressable 与 clickable 必须共用同一个 interactionSource，且 clickable 传
        // indication = null——原生 ripple 不用（用户口径）；按压走 miuix MiuixIndication。
        Row(
            modifier = Modifier
                .fillMaxSize()
                // 实色胶囊：颜色与底栏 / mini / 左侧栏关闭态同一档，自绘细描边保留层次。
                .squircleClip(CommentBarHeight / 2)
                .background(solidGlassFallbackColor())
                .drawWithContent {
                    drawContent()
                    val stroke = 1.dp.toPx()
                    val inset = stroke / 2f
                    drawRoundRect(
                        color = fallbackBorderColor,
                        topLeft = Offset(inset, inset),
                        size = Size(
                            width = (size.width - stroke).coerceAtLeast(0f),
                            height = (size.height - stroke).coerceAtLeast(0f),
                        ),
                        cornerRadius = CornerRadius(
                            ((CommentBarHeight / 2).toPx() - inset).coerceAtLeast(0f),
                        ),
                        style = Stroke(width = stroke),
                    )
                }
                .pressable(
                    interactionSource = launcherInteraction,
                    indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                )
                .clickable(
                    interactionSource = launcherInteraction,
                    indication = null,
                    onClick = onClick,
                ),
        ) {
            // 材质 + 手势都在这层 Row 上，内容留空 —— 染色层与内容作为兄弟节点叠上来。
        }
        // 2026-12-05 用户「输入栏染上和进度条轨道一样的颜色，但保持半透模糊材质」：
        // 染色层夹在玻璃与内容之间 —— 玻璃（采样）→ 染色 → 头像/文字。
        // 上一版把染色层塞进了玻璃 Row 的内容里（RowScope 子项会占宽），把头像/文字
        // 挤出了可视区 —— 现在改为三兄弟叠加（用户「头像要保留，加回去」）。
        // ⚠️ 染色层必须裁成胶囊形：直角矩形的四个角会溢出玻璃圆端，
        // 露出一圈直角色带（用户截图里的「黑色直角阴影」）。
        // 2026-12-12：染色源直接用播放控件色 `accentColor`（深色档白 → 淡白，
        // 浅色档近黑 → 淡黑），不再自己判全局明暗。
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(GlassShape(CommentBarHeight / 2))
                .background(barVeil.copy(alpha = barVeilAlpha)),
        )
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (avatarUrl.isNotBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MiuixTheme.colorScheme.surfaceContainer),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MiuixTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MiuixTheme.colorScheme.onSurfaceSecondary,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = tr("说点什么…", ja = "コメントを入力…", en = "Say something…", hk = "講啲嘢…"),
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                fontSize = 15.sp,
            )
        }
    }
}

/**
 * 发表评论连底弹窗：输入 + 发送。
 *
 * 2026-12-04 用户口径改版：
 *  · 发送按钮那行左侧放 B 站 / 网易云两个平台图标，默认都启用 —— 一次发送两个平台；
 *    点图标切灰（动效同播放页下载按钮），灰色平台不发布。原「发送到 xx」选择逻辑删除。
 *  · 字数上限不再显示在左下角，输入满 500 字时 Toast 提醒。
 *  · 标题固定「发表评论」（「回复 xxx」留给以后回复指定用户的场景）。
 */
/**
 * 发表评论连底弹窗（播放页版）：双平台输入 + 发送，转发给数据无关内核 [CommentComposeSheetCore]。
 *
 * 2026-12-04 用户口径改版：
 *  · 发送按钮那行左侧放 B 站 / 网易云两个平台图标，默认都启用 —— 一次发送两个平台；
 *    点图标切灰（动效同播放页下载按钮），灰色平台不发布。原「发送到 xx」选择逻辑删除。
 *  · 字数上限不再显示在左下角，输入满 500 字时 Toast 提醒。
 *  · 标题固定「发表评论」（「回复 xxx」留给以后回复指定用户的场景）。
 */
@Composable
private fun CommentComposeSheet(
    bili: BiliCommentsState,
    netease: NeteaseCommentsState,
    accentColor: Color,
    /** 播放页局部深浅档（null = 跟随全局），见 [PlayerCommentsView] 的说明。 */
    dark: Boolean?,
    scope: CoroutineScope,
    context: Context,
    /** 非 null = 回复模式（2026-12-05）：标题切「回复 @对象」，只发对应平台。 */
    replyTarget: CommentReplyTarget?,
    /** 登录态版本号：只用来在被读取时建立快照依赖，值本身不参与计算。 */
    loginEpoch: Int,
    /** 拉起指定平台（0 = B 站 / 1 = 网易云）的扫码登录。 */
    onRequestLogin: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    CommentComposeSheetCore(
        accentColor = accentColor,
        dark = dark,
        scope = scope,
        context = context,
        replyTarget = replyTarget,
        loginEpoch = loginEpoch,
        onRequestLogin = onRequestLogin,
        isLoggedIn = { p -> if (p == 0) BiliAuth.isLoggedIn(context) else NeteaseAuth.isLoggedIn(context) },
        post = { p, text, reply ->
            if (p == 0) bili.post(text, context, reply = reply) else netease.post(text, context, reply = reply)
        },
        sending = bili.sending || netease.sending,
        onDismiss = onDismiss,
    )
}

/**
 * 发表评论弹窗的**数据无关内核**：标题 / 输入框 / 500 字上限 / 平台开关 / 登录门 /
 * 发送按钮 / 收起动画全部在这里，平台差异由 [isLoggedIn] 与 [post] 注入。
 *
 * 2026-12-15 用户「那个发表评论的弹窗你直接用播放界面那个就好了，怎么重做了一个，
 * 内容边距都不对」—— 动态帖子详情页因此改为直接调用这一份，边距 / 字号 / 关闭动画
 * 与播放页逐像素一致，不再各自造一套。
 *
 * @param isLoggedIn 该平台是否已登录（读 SharedPreferences，配合 [loginEpoch] 建立快照依赖）
 * @param post 发往该平台；reply 非 null = 回复模式
 * @param sending 任一平台正在发送
 */
@Composable
internal fun CommentComposeSheetCore(
    accentColor: Color,
    dark: Boolean?,
    scope: CoroutineScope,
    context: Context,
    replyTarget: CommentReplyTarget?,
    loginEpoch: Int,
    onRequestLogin: (Int) -> Unit,
    isLoggedIn: (Int) -> Boolean,
    post: suspend (platform: Int, text: String, reply: CommentReplyTarget?) -> CommentSendResult,
    sending: Boolean,
    /**
     * 本次可发布的平台集合。播放页双平台传 [listOf]`(0, 1)`（默认）；
     * 动态帖子详情页只有 B 站一个平台，传 `listOf(0)` —— 平台开关行随之隐藏，
     * 免得出现一个点了也没意义的网易云图标。
     */
    platforms: List<Int> = listOf(0, 1),
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    // 平台启用态：默认双启用、一次发两平台；点图标切灰后该平台不发布
    var biliEnabled by remember { mutableStateOf(true) }
    var neteaseEnabled by remember { mutableStateOf(true) }
    // 平台开关胶囊提示：点 × 后永久隐藏（SharedPreferences 持久化，重启不回来）
    val prefs = remember {
        context.getSharedPreferences(PrefsFiles.Settings, android.content.Context.MODE_PRIVATE)
    }
    var showPlatformHint by rememberSaveable {
        mutableStateOf(!prefs.getBoolean(COMPOSE_PLATFORM_HINT_DISMISSED, false))
    }
    // 回复模式只发被回复评论所在平台（另一平台没有这条对话，发了也没意义）
    val replyPlatform = replyTarget?.root?.platform

    /**
     * 本轮真正要发往的平台（2026-12-08 修）。
     *
     * ⚠️ **必须由 UI 的登录门与 [submit] 共用同一份**。改前 UI 那边（原 1406 行）
     * 自己独立算了一遍 `enabledPlatforms`，只按开关、不看 [replyPlatform] ——
     * 于是「回复 B 站评论、但没登录网易云」时，登录门认为网易云是待登录平台，
     * 把整个输入框顶掉换成登录按钮，用户根本没法输入（用户原话：
     * 「回复哔哩哔哩的评论，但是我只登录了哔哩哔哩，没登录网易云时会让我登录网易云，
     * 没法直接回复」）。判定本身见 [commentTargets]。
     */
    val targets = if (replyPlatform != null) {
        // 回复模式只发被回复评论所在平台：另一平台没有这条对话，发了也没意义，
        // 而且**不该**因为没登录它而阻断本次回复。
        listOf(replyPlatform)
    } else {
        platforms.filter { p -> if (p == 0) biliEnabled else neteaseEnabled }
    }

    // 退出动画（播放列表弹窗同款，2026-12-04 用户「发表评论和查看层级评论弹窗没有关闭动画」）：
    // 关闭时先置 false 播 NexioUI 的收起动画，400ms 后再真正移除组合。
    var showSheet by remember { mutableStateOf(true) }
    LaunchedEffect(showSheet) {
        if (!showSheet) {
            delay(400)
            onDismiss()
        }
    }
    fun closeSheet() {
        if (!sending) showSheet = false
    }

    fun platformName(p: Int) = platformBadge(p).third

    fun submit() {
        val text = draft.trim()
        if (text.isEmpty() || sending) return
        if (targets.isEmpty()) {
            Toast.makeText(context, tr("先点亮至少一个平台", ja = "少なくとも1つのプラットフォームを選んでください", en = "Enable at least one platform", hk = "至少点亮一个平台啦"), Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            // 登录门（2026-12-09 用户口径再改）：
            //
            // 改前：「全部未登录」时拉起第一个待登录平台的扫码。问题是普通发表评论时
            // 用户可能只想发已登录的那个平台，却被自动拉去登录另一个。
            //
            // 现在：
            // - **回复模式**：只发一个平台，未登录就直接拉起该平台登录（别无选择）。
            // - **普通发表评论**：未登录的平台**不再自动拉起登录**（图标已压灰，
            //   用户想登录会自己点）。全部未登录时只 Toast 提示，不打断输入。
            val notLoggedIn = targets.filter { !isLoggedIn(it) }
            if (notLoggedIn.size == targets.size) {
                Toast.makeText(
                    context,
                    tr("先登录再发表评论", ja = "先にログインしてください", en = "Sign in first", hk = "先登入先啦"),
                    Toast.LENGTH_SHORT,
                ).show()
                // 回复模式只此一家，直接拉起；普通模式由用户点压灰图标触发登录
                if (replyPlatform != null) onRequestLogin(notLoggedIn.first())
                return@launch
            }
            val okNames = mutableListOf<String>()
            val failMsgs = mutableListOf<String>()
            // 未登录的平台不参与本次发布，但**必须出一行说明**：
            // 否则"已发布"的 Toast 会让人以为那个平台也发了。
            for (p in notLoggedIn) {
                failMsgs += tr(
                    "${platformName(p)}未登录，未发布",
                    ja = "${platformName(p)} にログインしていないため送信していません",
                    en = "not signed in to ${platformName(p)}; skipped",
                    hk = "${platformName(p)}未登入，冇發布到",
                )
            }
            for (p in targets) {
                if (!isLoggedIn(p)) continue // 未登录的平台本轮不发布（上方已说明）
                val result = post(p, text, replyTarget.takeIf { replyPlatform == p })
                if (result.ok) okNames += platformName(p) else failMsgs += "${platformName(p)}：${result.message}"
            }
            val message = when {
                failMsgs.isEmpty() -> tr("已发布", ja = "送信しました", en = "Posted", hk = "發布咗")
                okNames.isEmpty() -> failMsgs.joinToString(tr("；", ja = "；", en = "; ", hk = "；"))
                else -> tr("已发布到 ", ja = "送信先: ", en = "Posted to ", hk = "已發布到 ") +
                    okNames.joinToString(tr("、", ja = "、", en = ", ", hk = "、")) + "；" + failMsgs.joinToString(tr("；", ja = "；", en = "; ", hk = "；"))
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            // 只有"目标平台全都发成功"才收起弹窗。改前判据是 `failMsgs.isEmpty()`，
            // 而"某平台未登录"现在也算进 failMsgs —— 一并收起会显得像失败了。
            // 成功的部分已经发出去，收起是对的；未登录那条只作告知。
            if (okNames.isNotEmpty()) {
                draft = ""
                showSheet = false
            }
        }
    }

    // 底距：NexioUI 把整张卡片向下偏移「状态栏 + 5dp」，内容按卡片自身高度排版
    // 自认为放得下，于是最后一块（登录按钮 / 发送按钮）会被屏幕底缘裁掉。
    // 与 AudioSectionOrderSheet / RecentSourcesSheet 同一口径：
    // bottom = 状态栏 + 5dp + 导航栏 + 12dp。
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    MgaideBlurBottomSheet(
        show = showSheet,
        title = if (replyTarget != null) {
            tr("回复 @${replyTarget.author}", ja = "@${replyTarget.author} に返信", en = "Reply to @${replyTarget.author}", hk = "回覆 @${replyTarget.author}")
        } else {
            tr("发表评论", ja = "コメントする", en = "Post a comment", hk = "發表評論")
        },
        backdrop = null,
        // 2026-12-08 用户「文字我看到变了，但是弹窗背景没变色」：底色此前恒按全局深浅取，
        // 播放页选深色而全局浅色时弹窗还是浅底 —— 显式把播放页明暗档带进来。
        darkTheme = dark,
        startAction = {
            SheetGlassIconButton(
                onClick = { closeSheet() },
                icon = MgaideIcons.Close,
                contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "閂"),
            )
        },
        onDismissRequest = { closeSheet() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .mgaideSheetContentInset()
                .padding(horizontal = 20.dp)
                .padding(
                    bottom = statusBarPadding + 5.dp + navBarPadding + 12.dp,
                ),
            // ⚠️ 不加 imePadding（2026-12-04 用户「第一次点击随输入法升起后会消失，第二次点击才出现」）：
            // 本 app 已设 adjustResize（MainActivity），键盘弹出时窗口整体让开、NexioUI 卡片
            // 贴底自动跟着上移；内容再垫 imePadding 是双重补偿——第一次打开时 collapsedHeight
            // 尚未随 IME 收敛，内容被挤出卡片可视区（表现为"消失"），第二次才恢复正常。
            // 项目里其它 Nexio 弹窗都没有 imePadding，同口径去掉。
            // 2026-12-14 再修：「弹回」真正根因在 PlayerOverlayScreen —— 它用
            // ViewCompat.setOnApplyWindowInsetsListener 覆盖了 Compose 的 insets 监听，
            // 键盘弹出后 WindowInsets.ime 约 170ms 就归零，卡片让位后又落回键盘底下。
            // 已在那边改掉；这里继续不加，卡片靠 Nexio 自身 imePadding 让位即可。
        ) {
            // 2026-11-24：NexioUI 标题栏是浮在内容之上的 98dp 覆盖层（手柄 22 + 标题栏 76），
            // 不参与内容布局，首项顶距必须内容自己给，否则会贴住标题栏。
            // 启用了但未登录的平台：给登录入口（2026-12-05 用户口径：左哔哩哔哩蓝、
            // 右网易云红两个按钮，去掉「已启用但未登录」文案）
            //
            // ⚠️ 判据必须是 [targets] 而不是"两个开关的组合"（2026-12-08 修，见 [targets]
            // 的注释）：登录门若把"本轮根本不会发往的平台"也算进来，回复 B 站评论时
            // 会因为没登录网易云而整块顶掉输入框，用户无法回复。
            //
            // loginEpoch 在这里只是 **建立快照依赖**：isLoggedIn 读的是 SharedPreferences
            // （不可观察），不读它的话扫码登录成功后这一块不会重算，输入框换不回来。
            @Suppress("UNUSED_VARIABLE")
            val loginStamp = loginEpoch
            // 登录门（2026-12-09 用户口径再改）：
            //
            // 改前：普通发表评论时，只要有一个目标平台未登录，就把整块输入框顶掉换成
            // 登录按钮行 —— 用户只想在已登录的那个平台发一条，却被逼着先登录另一个。
            //
            // 现在分两种模式：
            // - **回复模式**（replyPlatform != null）：只发被回复评论所在的那个平台。
            //   未登录就必须先登录，否则没法发 —— 保留登录按钮行（单一平台、文案清晰）。
            // - **普通发表评论**：未登录的平台**不顶输入框**，改由下方平台图标
            //   黑白压灰表示"未启动"，用户点图标时再弹登录。已登录的平台照常可发。
            val pendingLogin = if (replyPlatform != null) {
                targets.filter { !isLoggedIn(it) }
            } else {
                emptyList()
            }
            if (pendingLogin.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pendingLogin.forEach { p ->
                        Button(
                            modifier = Modifier.weight(1f),
                            onClick = { onRequestLogin(p) },
                            colors = ButtonDefaults.buttonColors(
                                color = if (p == 0) BiliLoginBlue else NeteaseLoginRed
                            ),
                            cornerRadius = 16.dp,
                        ) {
                            Text(
                                text = tr(
                                    "登录${platformName(p)}",
                                    ja = "${platformName(p)} にログイン",
                                    en = "Sign in to ${platformName(p)}",
                                    hk = "登入${platformName(p)}",
                                ),
                                color = Color.White,
                                fontSize = 15.sp,
                            )
                        }
                    }
                }
            } else {
                TextField(
                    value = draft,
                    onValueChange = { input ->
                        // 字数上限（2026-12-04 用户口径）：不显示左下角计数，满字 Toast 提醒
                        if (input.length > 500) {
                            if (draft.length <= 500) {
                                Toast.makeText(
                                    context,
                                    tr("最多 500 字", ja = "最大500文字です", en = "500 characters max", hk = "最多 500 字"),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                            draft = input.take(500)
                        } else {
                            draft = input
                        }
                    },
                    label = tr("写下你的评论…", ja = "コメントを書く…", en = "Write a comment…", hk = "寫低你嘅評論…"),
                    useLabelAsPlaceholder = true,
                    singleLine = false,
                    maxLines = 5,
                    enabled = !sending,
                    cornerRadius = 20.dp,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submit() }),
                    colors = TextFieldDefaults.textFieldColors(
                        backgroundColor = MiuixTheme.colorScheme.surfaceContainer,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 112.dp),
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 左侧：平台启用开关（默认双启用一次发两平台；点图标切灰 = 不发布该平台）。
                    // 回复模式只发被回复评论所在平台，开关没有意义，整组隐藏。
                    //
                    // 2026-12-09 用户口径：未登录的平台**黑白压灰**表示"未启动"，
                    // 点击时弹登录而不是切换开关。已登录时才是开/关切换。
                    if (replyPlatform == null && platforms.size > 1) {
                        platforms.forEachIndexed { index, p ->
                            if (index > 0) Spacer(Modifier.width(6.dp))
                            val signedIn = isLoggedIn(p)
                            val enabled = if (p == 0) biliEnabled else neteaseEnabled
                            ComposePlatformToggle(
                                platform = p,
                                enabled = enabled,
                                loggedIn = signedIn,
                                onClick = {
                                    if (signedIn) {
                                        if (p == 0) biliEnabled = !biliEnabled else neteaseEnabled = !neteaseEnabled
                                    } else {
                                        onRequestLogin(p)
                                    }
                                },
                            )
                        }
                        // 胶囊提示（2026-12-05 用户口径）：「可开关发送的平台 |×」，
                        // × 用 miuix 图标，点了以后永久不再显示。
                        if (showPlatformHint) {
                            Spacer(Modifier.width(8.dp))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(MiuixTheme.colorScheme.surfaceContainer)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = tr(
                                        "可开关发送的平台",
                                        ja = "送信先は切り替え可能",
                                        en = "Toggle platforms to post",
                                        hk = "可開關發送嘅平台",
                                    ),
                                    fontSize = 11.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceSecondary,
                                )
                                Spacer(Modifier.width(4.dp))
                                val hintCloseInteraction = remember { MutableInteractionSource() }
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .pressable(
                                            interactionSource = hintCloseInteraction,
                                            indication = MiuixIndication(MiuixTheme.colorScheme.onSurface),
                                        )
                                        .clickable(
                                            interactionSource = hintCloseInteraction,
                                            indication = null,
                                            onClick = {
                                                prefs.edit()
                                                    .putBoolean(COMPOSE_PLATFORM_HINT_DISMISSED, true)
                                                    .apply()
                                                showPlatformHint = false
                                            },
                                        )
                                        .padding(3.dp),
                                ) {
                                    Icon(
                                        imageVector = MgaideIcons.Close,
                                        contentDescription = tr(
                                            "不再显示",
                                            ja = "今後表示しない",
                                            en = "Don't show again",
                                            hk = "唔再顯示",
                                        ),
                                        modifier = Modifier.size(12.dp),
                                        tint = MiuixTheme.colorScheme.onSurfaceSecondary,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.weight(1f))
                    } else if (replyPlatform != null) {
                        Text(
                            text = if (replyPlatform == 0) {
                                tr("将回复到哔哩哔哩", ja = "bilibili に返信します", en = "Replying on bilibili", hk = "會回覆到嗶哩嗶哩")
                            } else {
                                tr("将回复到网易云音乐", ja = "NetEase Cloud Music に返信します", en = "Replying on NetEase Cloud Music", hk = "會回覆到網易雲音樂")
                            },
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        // 单平台发表（动态帖子详情页）：没有可切换的平台，左侧留白即可
                        Spacer(Modifier.weight(1f))
                    }
                    // 右侧：胶囊发送按钮（2026-12-04 用户「我说的胶囊体按钮是发送按钮」）
                    // contentPadding 显式归零（2026-12-04 用户「发送按钮文字显示不全，被切割了」）：
                    // miuix Button 默认 InsideMargin = horizontal 16 / vertical 13dp，
                    // 固定 40dp 高后内容区只剩 14dp，15sp 文字垂直被裁。纵向归零、横向收 16dp。
                    Button(
                        onClick = { submit() },
                        enabled = draft.isNotBlank() && !sending,
                        colors = ButtonDefaults.buttonColorsPrimary(),
                        cornerRadius = 20.dp,
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        modifier = Modifier.height(40.dp).widthIn(min = 96.dp),
                    ) {
                        Text(
                            text = if (sending) tr("发送中…", ja = "送信中…", en = "Sending…", hk = "發送緊…") else tr("发送", ja = "送信", en = "Send", hk = "發送"),
                            color = Color.White,
                            fontSize = 15.sp,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 发表评论弹窗里的平台启用开关：
 * 2026-12-04 用户「那两个平台按钮图标要做成圆形」—— 两平台都画成圆形（账号页同款）：
 * B 站 = 品牌蓝圆底 + 白色小电视（Icon 才吃 tint），网易云 = 原色 logo 圆形裁切。
 * 禁用态整枚压暗（网易云再叠灰度）。启用 → 灰的切换动效沿用播放页下载按钮同款
 * （playerControlIconTransition）。
 * 2026-12-04 用户「点击哔哩哔哩和网易云图标时不需要阴影反馈，保留回弹就行」：
 * 不再挂 MiuixIndication 蒙层（26dp 小圆上蒙层看着像阴影）——反馈只保留
 * AnimatedContent 的图标切换回弹，按压层仅剩 clickable(indication = null)。
 */
@Composable
private fun ComposePlatformToggle(
    platform: Int,
    enabled: Boolean,
    onClick: () -> Unit,
    /**
     * 未登录档（2026-12-09 用户口径：「如果有一个未登录时，那一个平台的图标在那个
     * "发表评论"弹窗里做成黑白压灰处理，代表未启动，用户点击时可以再出现那个登录弹窗」）。
     *
     * 与"用户手动关掉"（enabled = false）区分：
     * - 关掉 = 不发这个平台，视觉是低饱和的浅色徽章；
     * - 未登录 = **想发但发不了**，黑白压灰 + 一把小锁角标，点击拉起登录。
     *
     * 未登录时 [onClick] 收到的是"请求登录"，由调用方分流。
     */
    loggedIn: Boolean = true,
) {
    val (iconRes, brandColor, name) = platformBadge(platform)
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = onClick,
            )
            // 26dp 圆形徽章 + 6dp 热区
            .padding(6.dp),
    ) {
        AnimatedContent(
            targetState = enabled to loggedIn,
            transitionSpec = { playerControlIconTransition() },
            label = "composePlatformToggle$platform",
        ) { (on, signedIn) ->
            if (platform == 0) {
                // B 站：蓝圆底 + 白色小电视（账号页 44dp/24dp 比例 → 26dp/14dp）
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                !signedIn -> MiuixTheme.colorScheme.onSurface.copy(alpha = 0.18f)
                                on -> brandColor
                                else -> MiuixTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = name,
                        tint = when {
                            !signedIn -> MiuixTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                            on -> Color.White
                            else -> MiuixTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                        },
                        modifier = Modifier.size(14.dp),
                    )
                }
            } else {
                // 网易云：原色 logo 圆形裁切；禁用 / 未登录压暗 + 灰度
                Image(
                    painter = painterResource(id = iconRes),
                    contentDescription = name,
                    alpha = if (on && signedIn) 1f else 0.35f,
                    colorFilter = if (on && signedIn) {
                        null
                    } else {
                        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                    },
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape),
                )
            }
        }
    }
}

/** 统一给两个平台用的评论行数据，隔离各自 API 的 data class。 */
data class PlayerCommentItem(
    /** 平台评论唯一 id（B站 rpid / 网易云 commentId），用作 LazyColumn key 与去重依据。 */
    val id: String,
    val author: String,
    val avatar: String,
    val content: String,
    val likes: Int,
    val timeText: String,
    /** 来源平台：0 = 哔哩哔哩 / 1 = 网易云。融合列表里用它画角标。 */
    val platform: Int = 0,
    /** 当前登录用户是否已赞（平台 action/liked 字段；未登录恒 false）。 */
    val liked: Boolean = false,
    /** 楼中楼回复总数（0 = 无子回复；>0 时行内出预览卡）。 */
    val replyCount: Int = 0,
    /** 列表接口自带的子回复预览（前几条，供卡片内联；展开弹窗时再拉全量）。 */
    val subReplies: List<PlayerCommentSubReply> = emptyList(),
    /**
     * 正文里的表情映射：`"[笑]" -> "https://i0.hdslb.com/...png"`。
     *
     * 2026-12-04 用户「哔哩哔哩的那些标签能不能也显示进去，而不是一堆中括号包着中文」：
     * B 站评论正文里的表情就是纯文本 `[表情名]`，接口另有 emote 映射给出图片 URL。
     * 网易云接口不回图片信息，2026-12-06 起统一传本地映射 [NeteaseEmotes]。
     * 这里带出来交给 [commentAnnotatedText] 换成真实图标。
     */
    val emotes: Map<String, String> = emptyMap(),
    /** 评论附图（B 站 `content.picture[]`；无图恒空）。 */
    val images: List<PlayerCommentImage> = emptyList(),
)

/** 一张评论附图（宽高来自接口，UI 按比例排版）。 */
data class PlayerCommentImage(val url: String, val width: Int, val height: Int)

/** 楼中楼子回复的展示模型（预览卡与展开弹窗共用）。 */
data class PlayerCommentSubReply(
    /** 平台评论 id（带 b:/n: 前缀，作弹窗列表 key）。 */
    val id: String,
    val author: String,
    val avatar: String,
    val content: String,
    val timeText: String,
    /** 0 = 哔哩哔哩 / 1 = 网易云。 */
    val platform: Int,
    /** 正文表情映射（B 站来自接口 emote；网易云传本地 [NeteaseEmotes]）。 */
    val emotes: Map<String, String> = emptyMap(),
    /**
     * 楼内互评的回复目标昵称（网易云 beRepliedCommentId 解析，B 站恒空——B 站正文自带
     * 「回复 @xxx : 」前缀）。非空时昵称行尾渲染「 回复 @xxx」（2026-12-06 层级回复适配）。
     */
    val replyToAuthor: String = "",
    /** 评论附图（B 站楼中楼也有；网易云恒空）。 */
    val images: List<PlayerCommentImage> = emptyList(),
    /** 点赞数（2026-12-05 用户「层级回复弹窗里也要做点赞按钮」）。 */
    val likes: Int = 0,
    /** 当前登录用户是否已赞（未登录恒 false）。 */
    val liked: Boolean = false,
)

/** 楼中楼一页（两平台统一游标语义：B站 = 页码 0 起，网易云 = 时间 -1 起）。 */
data class SubReplyPage(
    val items: List<PlayerCommentSubReply>,
    val nextCursor: Long,
    val isEnd: Boolean,
)

/**
 * 追加一页评论：按 id 去重后接在尾部（保留原有顺序），
 * 避免分页重叠产生重复 key 导致 LazyColumn 崩溃。
 */
private fun appendComments(
    old: List<PlayerCommentItem>,
    incoming: List<PlayerCommentItem>,
): List<PlayerCommentItem> {
    if (incoming.isEmpty()) return old
    val seen = HashSet<String>(old.size + incoming.size)
    old.forEach { seen += it.id }
    val added = incoming.filter { seen.add(it.id) }
    return if (added.isEmpty()) old else old + added
}

/**
 * 融合两个平台的评论并**按点赞倒序**穿插排成一条列表。
 *
 * 两边都是各自点赞降序，这里做一次归并（与分页无关，只排当前已加载的部分）。
 * key 必须带平台前缀：两站 rpid/commentId 都是纯数字，直接混用会撞 key
 *（LazyColumn 同 key 直接崩）。
 */
private fun mergeComments(
    bili: List<PlayerCommentItem>,
    netease: List<PlayerCommentItem>,
): List<PlayerCommentItem> {
    if (bili.isEmpty()) return netease
    if (netease.isEmpty()) return bili
    val out = ArrayList<PlayerCommentItem>(bili.size + netease.size)
    var i = 0
    var j = 0
    while (i < bili.size && j < netease.size) {
        if (bili[i].likes >= netease[j].likes) out += bili[i++] else out += netease[j++]
    }
    while (i < bili.size) out += bili[i++]
    while (j < netease.size) out += netease[j++]
    return out
}

/** 评论角标用的平台图标 + 主色（与设置-账号页的平台图标同源）。 */
internal fun platformBadge(platform: Int): Triple<Int, Color, String> = when (platform) {
    0 -> Triple(R.drawable.ic_bilibili, Color(0xFF00AEEC), tr("哔哩哔哩", ja = "bilibili", en = "bilibili", hk = "嗶哩嗶哩"))
    1 -> Triple(R.drawable.ic_netease_logo, Color(0xFFC62F2F), tr("网易云", ja = "NetEase", en = "NetEase", hk = "網易雲"))
    // 2 = 憨社（毛怪社区）：2026-12-15 动态帖子详情页复用本页评论组件时接入
    else -> Triple(R.drawable.club, Color(0xFF6E7BF2), tr("毛怪社区", ja = "MGコミュ", en = "MG Community", hk = "毛怪社區"))
}

/**
 * 评论者头像（2026-12-04 用户口径：平台标不再压在头像右下角，
 * 改为 [PlatformTag] 放在用户名前面 ——「图标 | 用户名」）。
 */
@Composable
internal fun PlatformAvatar(
    avatarUrl: String,
    platform: Int,
    accentColor: Color,
    size: Dp = 40.dp,
) {
    AsyncImage(
        model = avatarUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(accentColor.copy(alpha = 0.12f)),
    )
}

/**
 * 平台小标（账号页同款画法，放在用户名前面）：
 * B站 = 蓝圆底 + 白色小电视（Icon 才吃 tint，Image 画出来是黑的）；
 * 网易云 = 红底圆形裁切原图（位图不吃 tint，保持原色）。
 */
@Composable
internal fun PlatformTag(
    platform: Int,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
) {
    val (iconRes, brandColor, name) = platformBadge(platform)
    // 只有 B 站图标是单色矢量（吃 tint）；网易云 / 憨社都是彩色位图，按原色画。
    if (platform == 0) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(brandColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = name,
                tint = Color.White,
                modifier = Modifier.size(size * 0.55f),
            )
        }
    } else {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = name,
            modifier = modifier
                .size(size)
                .clip(CircleShape),
        )
    }
}

/**
 * 评论列表竖直拖拽的**主轴判定**：累计位移越过阈值后，这一笔该归竖直还是横向。
 *
 * 抽成纯函数是为了可测（见 PlayerCommentsScreenGestureTest）：阈值与两侧归属一旦搞反，
 * 要么列表滑动仍会关掉播放界面，要么评论页再也左右滑不动 —— 两个都是明显故障。
 *
 * @return [DragAxis.None] 还没越过阈值（继续观察）；[DragAxis.Vertical] 归列表 + 不关播放界面；
 *   [DragAxis.Horizontal] 让给 pager 翻页，本次手势全程放手。
 */
internal enum class DragAxis { None, Vertical, Horizontal }

/** 主轴判定阈值（px）。与宿主横向翻页的 24px 判据同档。 */
internal const val COMMENT_DRAG_AXIS_SLOP_PX = 26f

internal fun commentDragAxis(dx: Float, dy: Float): DragAxis = when {
    kotlin.math.abs(dx) <= COMMENT_DRAG_AXIS_SLOP_PX &&
        kotlin.math.abs(dy) <= COMMENT_DRAG_AXIS_SLOP_PX -> DragAxis.None
    kotlin.math.abs(dy) > kotlin.math.abs(dx) -> DragAxis.Vertical
    else -> DragAxis.Horizontal
}

/**
 * 评论列表内的竖直拖拽「就地吃掉」，阻止它冒泡成播放界面的「下滑关闭」。
 *
 * 2026-12-09 用户「处于评论区时，任何地方下滑都无法再触发下滑关闭播放界面。请你改成只是
 * 滑动评论列表时不触发，其他位置比如手机竖屏时下滑顶部的歌曲控制区域、平板时的左侧正片
 * 区域都继续正常触发」：屏蔽范围从「整页关掉宿主手势」收窄到「只有列表这块吃掉竖直拖拽」。
 * 宿主那条整屏 `draggable` 因此恢复，顶部控制区与平板左栏照常能下滑收起播放界面。
 *
 * 挂在 LazyColumn **外**一层。Main pass 是由内向外传：列表自己的 `scrollable` 先处理，
 * 这里拿到的正是它滚不动的残余量（滚到顶还继续往下拉的那部分）—— 消费掉，父级收不到。
 * 列表能滚时残余量为零，这里什么都不做，滚动与惯性手感不受影响。
 *
 * 两条纪律：
 * - **不消费 down**：点击、长按、横向翻页都要照常收到；
 * - **横向为主立即放手**：评论页是 pager 的一页，左右滑要能翻到控制页 / 歌词页。
 *
 * @param enabled 列表是否真有内容可滑。空态 / 首屏未加载时没有"滑动列表"这回事，
 *   不拦 —— 那时下滑本来就该收起播放界面。
 */
private fun Modifier.blockSheetVerticalDrag(enabled: Boolean): Modifier = this.pointerInput(enabled) {
    if (!enabled) return@pointerInput
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var axis = DragAxis.None
        var dx = 0f
        var dy = 0f
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            if (axis == DragAxis.None) {
                dx += change.position.x - change.previousPosition.x
                dy += change.position.y - change.previousPosition.y
                axis = commentDragAxis(dx, dy)
            }
            if (axis == DragAxis.Vertical) change.consume()
        }
    }
}

@Composable
private fun CommentList(
    items: List<PlayerCommentItem>,
    hasMore: Boolean,
    loading: Boolean,
    loaded: Boolean,
    emptyTitle: String,
    emptyHint: String,
    accentColor: Color,
    /** 非 null 时替换底部「没有更多评论了」文案（如 B 站匿名态提示登录）。 */
    footerHint: String? = null,
    onLoadMore: () -> Unit,
    /** 点赞 / 取消点赞（meta 行右端爱心列点击）。 */
    onToggleLike: (PlayerCommentItem) -> Unit,
    /** 打开楼中楼展开弹窗（行内预览卡点击）。 */
    onOpenSubReply: (PlayerCommentItem) -> Unit,
    /** 点击评论行 → 回复该评论（2026-12-05 回复功能）。 */
    onReply: (PlayerCommentItem) -> Unit,
    /**
     * 本页是否正**落定**在 pager 当前页（调用方按 `settledPage` 传入，不用 `currentPage`）。
     *
     * 这里只关心「已完全移出屏幕」这个确定状态：列表在 `!active` 时回顶到第一条
     *（见下方 LaunchedEffect）。用 currentPage 的话滑动越过中点就会翻转，
     * 半屏可见时硬跳一次列表 —— 那是滑向评论页抖动的一半来源（2026-12-08）。
     */
    active: Boolean = true,
    /** 正文字号（sp）。 */
    contentFontSizeSp: Float = 13f,
    /** 昵称字号（sp）。 */
    authorFontSizeSp: Float = 13f,
    /** 时间字号（sp）。 */
    timeFontSizeSp: Float = 11f,
    /** 头像边长（dp）。 */
    avatarSize: androidx.compose.ui.unit.Dp = 32.dp,
    /**
     * 列表项横向内边距（dp）。
     *
     * 播放页由本组件自己留边，因此默认 20dp；背屏已由调用方在外层做过摄像头避让与
     * 右缘留白（可用宽度只剩约 191dp），这里传 0 免得二次挤压。
     */
    rowPaddingHorizontal: androidx.compose.ui.unit.Dp = 20.dp,
    /**
     * 列表底部 contentPadding（悬浮输入条的高度避让）。
     * 输入条是浮层，不再参与 Column 布局，最后几条评论要靠这个垫高才不会被盖住。
     */
    bottomContentPadding: androidx.compose.ui.unit.Dp = 0.dp,
    /**
     * 列表滚动状态：由调用方持有。2026-12-04 起顶/底渐隐遮罩画在本组件**外面**的一层
     * （遮罩不能进玻璃采样层，见 PlayerCommentsView），遮罩绘制要读 canScroll*，
     * 所以状态必须提升出去共享。
     */
    listState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState(),
) {
    // 负一屏被 pager 保留时 LazyColumn 会记住上次滚动位置，滑过来停在中段，
    // 所以每次都要回到第一条。但回顶的**时机**必须落在「本页已经整页滑走」之后 ——
    // 2026-12-08 用户「滑动到评论页能感受到一些抖动」的一半原因就在这里：
    // 原先判据是 currentPage，滑动越过中点它就翻转、立刻 scrollToItem(0)，
    // 而此刻本页还在手指底下、半屏可见 —— 等于在滑动过程中硬跳一次列表。
    //
    // 现在 active 由调用方按 settledPage 传入（落定才算），且这里改成**在离开时**回顶：
    // settledPage 落到别的页说明本页已完全移出屏幕，此刻回顶不可见，
    // 下次滑进来时列表已经在第一条 —— 语义与「滑进来回顶」完全一致，但零可见跳变。
    LaunchedEffect(active, loaded) {
        // 数据尚未到位时 items 为空，scrollToItem 无意义且会挂起，等 loaded 再回顶。
        if (!active && loaded && items.isNotEmpty()) listState.scrollToItem(0)
    }
    // 滑到倒数第 3 条就预取下一页，别等滚到底才卡一下。
    // 注意：这里不能用 remember { derivedStateOf { ... items ... } } 捕获 items 参数——
    // remember 无 key 时 derivation lambda 只创建一次，闭包里引用的会是首次组合时的
    // 空列表，加载出第一页后 items.isNotEmpty() 仍为 false，nearEnd 永远 false，
    // 上拉加载因此从不触发。改用 layoutInfo.totalItemsCount（它本身是会更新的 State），
    // 就不依赖任何会在重组中换引用的外部参数了。
    val nearEnd by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            // total 含 footer 那一项，倒数第 3 条评论的 index 约为 total - 4
            total > 1 && last >= total - 4
        }
    }
    LaunchedEffect(nearEnd, hasMore, loading) {
        if (nearEnd && hasMore && !loading) onLoadMore()
    }

    if (!loaded && !loading) {
        CommentEmpty(emptyTitle, emptyHint, accentColor, contentFontSizeSp)
        return
    }
    if (loaded && items.isEmpty()) {
        CommentEmpty(
            tr("暂无评论", ja = "コメントなし", en = "No comments", hk = "暫無評論"),
            tr("这个平台还没有人评论", ja = "このプラットフォームにはまだコメントがありません", en = "No one has commented here yet", hk = "呢個平台仲未有人評論"),
            accentColor,
            contentFontSizeSp,
        )
        return
    }

    // 顶部 / 底部渐进式淡化**已移到 PlayerCommentsView 的外层渐隐盒**（2026-12-04）：
    // DstIn 遮罩层被录进玻璃采样后模糊出花块（8.6.614→615 的踩坑），现在采样盒只包
    // 干净列表，遮罩在采样范围之外画，玻璃与渐隐互不污染。
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = bottomContentPadding),
        modifier = Modifier.fillMaxSize(),
    ) {
        // key 用平台唯一 id，绝不能用 author+timeText+content.hashCode()——
        // 相对时间/昵称/正文都可能重复，分页加载后一旦碰撞就直接崩溃
        // （真机实测崩在 Key "…3个月前23375813" was already used）。
        items(items, key = { it.id }) { item ->
            CommentRow(
                item = item,
                accentColor = accentColor,
                contentFontSizeSp = contentFontSizeSp,
                authorFontSizeSp = authorFontSizeSp,
                timeFontSizeSp = timeFontSizeSp,
                avatarSize = avatarSize,
                paddingHorizontal = rowPaddingHorizontal,
                onToggleLike = onToggleLike,
                onOpenSubReply = onOpenSubReply,
                onReply = onReply,
            )
        }
        item(key = "footer") {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp)
                    // 点击兜底：自动上拉失效或用户想手动触发时也能加载
                    .then(
                        if (hasMore && !loading) Modifier.clickable { onLoadMore() }
                        else Modifier
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (loading) {
                    // 2026-12-04 用户「评论区这块用进度条，通过背景色和透明度」：
                    // 加载态不再用一行小字，改 miuix 线性进度条（不定态）——
                    // 轨道 = 前景色 15% 透明度，进度条 = 前景色，透明度分档全在颜色里。
                    LinearProgressIndicator(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 48.dp),
                        null,
                        miuixProgressColors(
                            foregroundColor = accentColor,
                            backgroundColor = accentColor.copy(alpha = 0.15f),
                        ),
                    )
                } else {
                    Text(
                        text = when {
                            hasMore -> tr("上拉加载更多 · 点击加载", ja = "上に引いてさらに読み込む · タップで読み込む", en = "Pull up or tap to load more", hk = "上拉載入更多 · 點擊載入")
                            footerHint != null -> footerHint
                            else -> tr("没有更多评论了", ja = "これ以上コメントはありません", en = "No more comments", hk = "冇更多評論喇")
                        },
                        color = accentColor.copy(alpha = 0.55f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentEmpty(
    title: String,
    hint: String,
    accentColor: Color,
    contentFontSizeSp: Float = 13f,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(title, color = accentColor, fontSize = (contentFontSizeSp + 3f).sp, fontWeight = FontWeight.Medium)
        // 2026-12-09 用户「没有关联社区时显示『这首歌曲没有平台上架』就行了，
        // 不需要副文本说明」：hint 为空时整段不渲染 —— 否则会留一个 8dp 的
        // 空 Spacer + 一个零高 Text，视觉上标题会略微偏上。
        if (hint.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(
                hint,
                color = accentColor.copy(alpha = 0.6f),
                fontSize = contentFontSizeSp.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * 评论正文：把 B 站的 `[表情名]` 换成真实表情图标。
 *
 * 2026-12-04 用户「哔哩哔哩的那些标签能不能也显示进去，而不是一堆中括号包着中文」。
 *
 * ## 为什么不用 inlineContent
 *
 * 常规做法是 `AnnotatedString` + `Text(inlineContent = …)`，但当前 Compose 版本的
 * `AnnotatedString.Builder` **没有 `appendInlineContent`**，只支持 String/Tts/Url/Link
 * 四类 annotation（反编译 ui-text-runtime.jar 确认），`Placeholder` 也加不进去。
 * 硬走那条路编译不过。
 *
 * ## 实际做法：按表情把正文切成若干段，横向流式拼接
 *
 * 命中 `[笑]` 这类片段就切出来，文本段用 `Text`、表情段用 `AsyncImage`，
 * 一起放进 `FlowRow` —— 换行交给 FlowRow，与纯文本的自动换行观感一致。
 *  · 没有表情映射（网易云、普通评论）时直接走纯文本，零额外开销；
 *  · 未命中映射的中括号（如 `[视频]`）原样留在文本段里，不猜、不吞原文。
 */

/**
 * 正文里的 @提及（B 站「回复 @某人 : 内容」）：提及部分用强调色标出
 * （2026-12-05 用户「回复 @xxx用户 的这一部分要用主题强调色标出」，B 站官方同款）。
 * [mentionColor] 为 null 时不做高亮（保持单色 Text 的最快路径）。
 */
private val mentionRegex = Regex("@[^\\s：:，,。！!？?]+")

private fun mentionAnnotated(text: String, color: Color, mentionColor: Color?): androidx.compose.ui.text.AnnotatedString {
    if (mentionColor == null || !text.contains('@')) return androidx.compose.ui.text.AnnotatedString(text)
    return buildAnnotatedString {
        var last = 0
        for (m in mentionRegex.findAll(text)) {
            append(text.substring(last, m.range.first))
            withStyle(SpanStyle(color = mentionColor)) { append(m.value) }
            last = m.range.last + 1
        }
        append(text.substring(last))
    }
}

@Composable
internal fun CommentContentText(
    text: String,
    emotes: Map<String, String>,
    color: Color,
    fontSizeSp: Float,
    /** @提及高亮色（null = 不高亮）。评论场景传主题强调色（MiuixTheme primary），不用专辑强调色。 */
    mentionColor: Color? = null,
) {
    // 表情边长：比字号略大，与中文字面高度相当
    val emoteSize = (fontSizeSp * 1.3f).dp
    val lineHeight = (fontSizeSp * 1.45f).sp

    val segments = remember(text, emotes) { splitByEmotes(text, emotes) }

    // 没有表情：纯文本（最常见路径）
    if (segments.size == 1 && segments[0].url == null) {
        Text(
            text = mentionAnnotated(text, color, mentionColor),
            color = color,
            fontSize = fontSizeSp.sp,
            lineHeight = lineHeight,
        )
        return
    }

    FlowRow(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        segments.forEach { seg ->
            if (seg.url == null) {
                Text(
                    text = mentionAnnotated(seg.text, color, mentionColor),
                    color = color,
                    fontSize = fontSizeSp.sp,
                    lineHeight = lineHeight,
                )
            } else {
                AsyncImage(
                    model = seg.url,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(emoteSize)
                        // 与文字基线大致对齐
                        .offset(y = 1.dp),
                )
            }
        }
    }
}

/** 正文切段结果：[url] 非空 = 表情图标，为空 = 普通文本。 */
internal class CommentTextSegment(val text: String, val url: String?)

/**
 * 按表情把正文切成若干段。
 *
 * 顺序扫描而不是正则：表情 key 本身含中括号，正则要把每个 key 转义拼成交替式，
 * key 一多就是长正则，性能与可读性都差。
 */
internal fun splitByEmotes(text: String, emotes: Map<String, String>): List<CommentTextSegment> {
    if (emotes.isEmpty() || text.isEmpty()) {
        return listOf(CommentTextSegment(text, null))
    }
    val out = ArrayList<CommentTextSegment>()
    val buffer = StringBuilder()
    var i = 0
    while (i < text.length) {
        if (text[i] == '[') {
            val close = text.indexOf(']', i + 1)
            if (close > i) {
                val url = emotes[text.substring(i, close + 1)]
                if (url != null) {
                    if (buffer.isNotEmpty()) {
                        out += CommentTextSegment(buffer.toString(), null)
                        buffer.setLength(0)
                    }
                    out += CommentTextSegment("", url)
                    i = close + 1
                    continue
                }
            }
        }
        buffer.append(text[i])
        i++
    }
    if (buffer.isNotEmpty()) out += CommentTextSegment(buffer.toString(), null)
    return out.ifEmpty { listOf(CommentTextSegment(text, null)) }
}

/**
 * 评论行（MGClub 评论区同款结构）：头像列 → 昵称行 → 正文 →
 * meta 行（时间 ｜ 右端 点赞图标 + 计数）→ 楼中楼预览卡。
 * 点赞图标 ThumbUp（MGClub 口径：单图标换色，未赞灰 / 已赞主色高亮），
 * 切换动效沿用播放页下载按钮同款过渡。
 */
@Composable
internal fun CommentRow(
    item: PlayerCommentItem,
    accentColor: Color,
    contentFontSizeSp: Float = 13f,
    authorFontSizeSp: Float = 13f,
    timeFontSizeSp: Float = 11f,
    avatarSize: Dp = 40.dp,
    paddingHorizontal: Dp = 20.dp,
    onToggleLike: (PlayerCommentItem) -> Unit,
    onOpenSubReply: (PlayerCommentItem) -> Unit,
    /** 点击评论行任意处（点赞/预览卡除外）→ 回复该评论（2026-12-05）。 */
    onReply: (PlayerCommentItem) -> Unit,
) {
    // 整行点击 = 回复该评论；行内的点赞按钮与楼中楼预览卡自带 clickable（子级优先消费）。
    // 反馈口径与全站一致：pressable 挂 miuix 蒙层 + clickable(indication = null)。
    val rowInteraction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(
                interactionSource = rowInteraction,
                indication = MiuixIndication(accentColor),
            )
            .clickable(
                interactionSource = rowInteraction,
                indication = null,
                onClick = { onReply(item) },
            )
            .padding(horizontal = paddingHorizontal, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        PlatformAvatar(
            avatarUrl = item.avatar,
            platform = item.platform,
            accentColor = accentColor,
            size = avatarSize,
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            // 昵称行（2026-12-04 用户口径：平台标放用户名前面 ——「图标 | 用户名」）
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlatformTag(platform = item.platform, size = 14.dp)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = tr("｜", ja = "｜", en = "｜", hk = "｜"),
                    color = accentColor.copy(alpha = 0.45f),
                    fontSize = authorFontSizeSp.sp,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = item.author,
                    color = accentColor,
                    fontSize = authorFontSizeSp.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            CommentContentText(
                text = item.content,
                emotes = item.emotes,
                color = accentColor,
                fontSizeSp = contentFontSizeSp,
                mentionColor = MiuixTheme.colorScheme.primary,
            )
            // 评论附图（2026-12-04 用户「有些评论是带图片的，你也做一下」）
            if (item.images.isNotEmpty()) {
                CommentImagesRow(images = item.images, accentColor = accentColor)
            }
            // meta 行：时间 ｜ 右端 点赞图标 + 计数（MGClub 位置）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.timeText,
                    color = accentColor.copy(alpha = 0.55f),
                    fontSize = timeFontSizeSp.sp,
                    maxLines = 1,
                )
                Spacer(Modifier.weight(1f))
                // 按压反馈只用 miuix 标准水波（MiuixIndication），禁用 Android 原生 ripple
                //
                // 2026-12-04 用户「为什么评论页有一个按压回弹特别离谱的按压反馈，
                // 这个去掉，换成 miuix 普通的按压反馈就行了」：
                // 这里原先用 SinkFeedback(sinkAmount = 0.64f) —— 那是"整块内容向内下沉"
                // 的材质反馈，64% 的下沉量在这个小图标上显得像被压扁又弹回，观感很跳。
                // 换成与全站一致的 MiuixIndication（圆形蒙层），不再改变元素尺寸。
                val likeInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .pressable(
                            interactionSource = likeInteraction,
                            indication = MiuixIndication(accentColor),
                        )
                        .clickable(
                            interactionSource = likeInteraction,
                            indication = null,
                            onClick = { onToggleLike(item) },
                        )
                        // 扩热区：MGClub 图标本体 15dp，四周垫 4dp 才好点
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                ) {
                    // 切换走播放页下载按钮同款过渡（playerControlIconTransition）：
                    // 旧图标先收掉、新图标后长出来
                    AnimatedContent(
                        targetState = item.liked,
                        transitionSpec = { playerControlIconTransition() },
                        label = "commentLikeIcon",
                    ) { liked ->
                        Icon(
                            // 2026-12-05 用户「未点赞时用空心的」：未赞描边 ThumbUpOutline
                            // （MGClub 同款手绘，AppIcons.ThumbUpOutline），已赞实心 Rounded.ThumbUp
                            imageVector = if (liked) Icons.Rounded.ThumbUp else AppIcons.ThumbUpOutline,
                            contentDescription = null,
                            tint = if (liked) accentColor else accentColor.copy(alpha = 0.55f),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (item.likes > 0) item.likes.toString() else "",
                    color = if (item.liked) accentColor else accentColor.copy(alpha = 0.55f),
                    fontSize = timeFontSizeSp.sp,
                )
            }
            if (item.replyCount > 0) {
                SubReplyPreviewCard(
                    item = item,
                    accentColor = accentColor,
                    contentFontSizeSp = contentFontSizeSp,
                    onOpen = { onOpenSubReply(item) },
                )
            }
        }
    }
}

/**
 * 楼中楼预览卡（MGClub 同款）：淡灰底 14dp 圆角，内联前 2 条「昵称: 内容」，
 * 回复数没被预览覆盖时尾部给「查看 N 条回复 ›」。点卡片任意处打开展开弹窗。
 * 预览为空（平台没回 replies）也出卡，点击再拉全量。
 */
@Composable
internal fun SubReplyPreviewCard(
    item: PlayerCommentItem,
    accentColor: Color,
    contentFontSizeSp: Float,
    onOpen: () -> Unit,
) {
    val preview = item.subReplies.take(2)
    val cardInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            // 2026-12-04 用户「层级评论块背景要做半透明，不要实色」（8.6.617 追加「还是实色的」）：
            // surfaceVariant 0.55 仍偏实，再压到 0.35 让内容真正透出来
            .background(MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .pressable(
                interactionSource = cardInteraction,
                // 2026-12-04 用户「层级评论区块按压还是有一个巨夸张的按压缩放，
                // 去掉改成 miuix 按压反馈」：
                // 这张预览卡原来用 SinkFeedback(sinkAmount = 0.64f) —— 整块内容向内
                // 下沉 64%，卡片面积大，缩起来比小图标更夸张。换成标准 MiuixIndication
                // （圆形水波蒙层），不再改变元素尺寸。
                indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
            )
            .clickable(
                interactionSource = cardInteraction,
                indication = null,
                onClick = onOpen,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column {
            preview.forEachIndexed { index, sub ->
                if (index > 0) Spacer(Modifier.height(8.dp))
                // 2026-12-04 用户「层级评论里的表情没有渲染出来」：
                // 预览卡同样走表情渲染。FlowRow 没有 maxLines 截断能力，
                // 有表情时把内容截到 40 字符兜底（纯文本路径仍走 Text 自带的 2 行截断）。
                val previewText = buildString {
                    append(sub.author)
                    append(": ")
                    // 网易云楼层互评同弹窗口径：内容前缀「回复 @xxx : 」（App 同款）
                    if (sub.replyToAuthor.isNotBlank()) {
                        append("回复 @${sub.replyToAuthor} : ")
                    }
                    append(sub.content.take(40))
                    if (sub.content.length > 40) append("…")
                    if (sub.images.isNotEmpty()) append(" ").append(tr("[图片]", ja = "[画像]", en = "[image]", hk = "[圖片]"))
                }
                if (sub.emotes.isEmpty()) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = MiuixTheme.colorScheme.onSurfaceSecondary)) {
                                append(sub.author)
                                append(": ")
                                if (sub.replyToAuthor.isNotBlank()) {
                                    append("回复 @${sub.replyToAuthor} : ")
                                }
                                if (sub.content.length > 40) {
                                    append(sub.content.take(40) + "…")
                                } else {
                                    append(sub.content)
                                    if (sub.images.isNotEmpty()) append(" " + tr("[图片]", ja = "[画像]", en = "[image]", hk = "[圖片]"))
                                }
                            }
                        },
                        color = MiuixTheme.colorScheme.onSurface,
                        fontSize = contentFontSizeSp.sp,
                        lineHeight = (contentFontSizeSp * 1.45f).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    CommentContentText(
                        text = previewText,
                        emotes = sub.emotes,
                        color = MiuixTheme.colorScheme.onSurface,
                        fontSizeSp = contentFontSizeSp,
                        mentionColor = MiuixTheme.colorScheme.primary,
                    )
                }
            }
            // >2 条才有「查看 N 条回复」；预览为空（replyCount>0 但没回 replies）也给入口
            if (item.replyCount > preview.size) {
                if (preview.isNotEmpty()) Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = tr(
                            "查看 ${item.replyCount} 条回复",
                            ja = "${item.replyCount} 件の返信を見る",
                            en = "View ${item.replyCount} replies",
                            hk = "查看 ${item.replyCount} 條回覆",
                        ),
                        color = MiuixTheme.colorScheme.onSurfaceSecondary,
                        fontSize = contentFontSizeSp.sp,
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

/**
 * 楼中楼展开弹窗（MGClub 楼中楼同款）：懒加载分页——打开拉首页，footer 点击翻页；
 * 每条 = 28dp 平台头像 + 昵称/时间 + 正文。游标语义两平台统一藏在各自的 fetchSubReplies 里。
 */
@Composable
private fun SubReplySheet(
    item: PlayerCommentItem,
    bili: BiliCommentsState,
    netease: NeteaseCommentsState,
    accentColor: Color,
    /** 播放页局部深浅档（null = 跟随全局），见 [PlayerCommentsView] 的说明。 */
    dark: Boolean?,
    /** 点击某条子回复 → 回复它（2026-12-05 回复功能）。 */
    onReplySubReply: (PlayerCommentItem, PlayerCommentSubReply) -> Unit,
    onDismiss: () -> Unit,
) {
    // 数据层口径全塞进 loader：动态帖子详情页（2026-12-15 用户「层级评论点开的功能，
    // 你也直接抄播放界面评论区那个，逻辑可以一模一样」）复用同一个弹窗，
    // 只换 loader，UI / 上拉加载 / 点赞 / 回复一条都不重写。
    val context = LocalContext.current
    val loader: suspend (cursor: Long) -> SubReplyPage? = { c ->
        if (item.platform == 0) bili.fetchSubReplies(item.id, c, context) else netease.fetchSubReplies(item.id, c)
    }
    val liker: suspend (id: String, liked: Boolean) -> Boolean = { id, liked ->
        if (item.platform == 0) bili.likeSubReply(id, liked, context) else netease.likeSubReply(id, liked, context)
    }
    SubReplySheetCore(
        item = item,
        accentColor = accentColor,
        dark = dark,
        initialCursor = if (item.platform == 0) 0L else -1L,
        loader = loader,
        liker = liker,
        onReplySubReply = onReplySubReply,
        onDismiss = onDismiss,
    )
}

/**
 * 楼中楼弹窗的**数据无关内核**：UI、上拉加载手势、点赞、回复全部在这里，
 * 数据来源由 [loader] / [liker] 注入。
 *
 * 播放页（B 站 + 网易云双平台）与动态帖子详情页（B 站动态 / 憨社楼层）共用这一份，
 * 保证两处的显示逻辑、字号、颜色、交互完全一致（2026-12-15 用户「UI 也是得抄一下」）。
 *
 * @param initialCursor 首页游标（B 站 0 起、网易云 -1 起、憨社 0 起）
 * @param loader 拉一页子回复；null 表示失败
 * @param liker 点赞 / 取消赞；false 由 UI 回滚
 */
@Composable
internal fun SubReplySheetCore(
    item: PlayerCommentItem,
    accentColor: Color,
    dark: Boolean?,
    initialCursor: Long,
    loader: suspend (cursor: Long) -> SubReplyPage?,
    liker: suspend (id: String, liked: Boolean) -> Boolean,
    onReplySubReply: (PlayerCommentItem, PlayerCommentSubReply) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var subs by remember(item.id) { mutableStateOf<List<PlayerCommentSubReply>>(emptyList()) }
    // 2026-12-04 用户「点击出现的评论回复弹窗先用 miuix 加载圈来掩盖加载问题，
    // 不要直接载入，现在顿一下才弹窗体验不好」：
    // 初值改成 true —— 弹窗一出现就是「转圈」状态，而不是先给一个空列表、
    // 等网络回来才"跳"出内容。首屏拉完（成功或失败）才置 false。
    var loading by remember(item.id) { mutableStateOf(true) }
    // 首屏是否已经结束（用来区分「首屏转圈」与「翻页加载中」两种文案）
    var firstLoadDone by remember(item.id) { mutableStateOf(false) }
    var hasMore by remember(item.id) { mutableStateOf(true) }
    var cursor by remember(item.id) { mutableStateOf(initialCursor) }

    suspend fun load(more: Boolean) {
        if (loading && firstLoadDone) return
        loading = true
        val page = loader(cursor)
        if (page != null) {
            subs = if (more) subs + page.items else page.items
            cursor = page.nextCursor
            hasMore = !page.isEnd
        } else if (!more) {
            // 首页就失败：停掉翻页，别让用户对着空列表反复点
            hasMore = false
        }
        loading = false
        firstLoadDone = true
    }
    LaunchedEffect(item.id) { load(more = false) }

    // ── 上拉加载更多（2026-12-05 用户「点击加载更多改成用户用手势上拉直接触发
    // miuix 的加载动画（下拉加载的上下翻转）来加载」）──
    //
    // miuix 的 PullToRefresh 连接只认 available.y > 0（下拉），且嵌套滚动 delta 不受
    // graphicsLayer 旋转影响 —— 纯旋转翻转行不通。这里按 miuix PullToRefresh.kt 的
    // 状态机/阻尼/绘制**镜像**一份（方向取反、几何上下翻转），视觉与手感逐一对齐：
    //   拉动 = 圆环描边渐显（SpringMath 阻尼）→ 过阈值 = 圆环向内容方向拉伸成弹弓
    //   → 松手 = 收到指示器高度转圈加载 → 完成 = 圆环缩小淡出（或停在「没有更多」）。
    var pullPhase by remember(item.id) { mutableStateOf(SubReplyPullPhase.Idle) }
    // 已阻尼拉动量（px，向下为负、向上为正）与原始触点累计，镜像 miuix applyDrag
    val pullOffset = remember(item.id) { mutableFloatStateOf(0f) }
    val rawTouch = remember(item.id) { mutableFloatStateOf(0f) }
    val gestureActive = remember(item.id) { mutableStateOf(false) }
    // miuix 同口径：maxDrag = 窗口高，阈值 = 窗口高 × 1/6 × 1/4，触发 = 0.25 × 全阻尼程
    val maxDragPx = LocalWindowInfo.current.containerSize.height.toFloat().coerceAtLeast(1f)
    val thresholdPx = maxDragPx / 24f
    val triggerPx = dampedPullDistance(1f, maxDragPx) * 0.25f

    fun applyPullDrag(delta: Float) {
        if (delta == 0f) return
        rawTouch.floatValue = (rawTouch.floatValue + delta).coerceIn(-maxDragPx, maxDragPx)
        val normalized = (kotlin.math.abs(rawTouch.floatValue) / maxDragPx).coerceIn(0f, 1f)
        pullOffset.floatValue = kotlin.math.sign(rawTouch.floatValue) *
            dampedPullDistance(normalized, maxDragPx)
        pullPhase = when {
            pullOffset.floatValue >= triggerPx -> SubReplyPullPhase.Threshold
            pullOffset.floatValue > 0f -> SubReplyPullPhase.Pulling
            else -> SubReplyPullPhase.Idle
        }
    }

    // 逐帧写入 pullOffset 的简易缓动（miuix 用内部 SpringEngine，这里 easeOut 等效）
    suspend fun animatePullTo(target: Float, durationMs: Long) {
        val from = pullOffset.floatValue
        val startAt = withFrameNanos { it }
        val durationNs = durationMs * 1_000_000
        while (true) {
            val now = withFrameNanos { it }
            val frac = ((now - startAt).toFloat() / durationNs).coerceIn(0f, 1f)
            val eased = 1f - (1f - frac) * (1f - frac)
            pullOffset.floatValue = from + (target - from) * eased
            if (frac >= 1f) break
        }
    }

    fun onPullRelease() {
        if (pullPhase != SubReplyPullPhase.Pulling && pullPhase != SubReplyPullPhase.Threshold) return
        scope.launch {
            if (pullOffset.floatValue >= triggerPx && hasMore && !loading) {
                // 收到指示器高度（= 阈值）并转圈加载（miuix Refreshing 的落点）
                animatePullTo(thresholdPx, 220)
                pullPhase = SubReplyPullPhase.Loading
                load(more = true)
            } else {
                animatePullTo(0f, 280)
                pullPhase = SubReplyPullPhase.Idle
                // ⚠️ 2026-12-12 用户「如果是加载过一次之后，再继续看下面的评论，第二次上拉刷新时，
                // 它会没有『上拉加载更多』的阶段，直接变成了松手加载阶段，而且已经是被拉长的状态了」：
                // 根因是 [rawTouch] 只在 applyPullDrag 里累加、**从不归零** —— 第二次上拉时它
                // 还停着上次的累计值，`normalized` 一起手就接近 1，pullOffset 立刻越过 triggerPx，
                // 于是跳过 Pulling 直接进 Threshold、还是拉长态。每次手势结束必须一起复位。
                rawTouch.floatValue = 0f
            }
        }
    }

    // 加载结束：还有下一页 → 圆环缩小淡出归零；没有下一页 → 停在「没有更多回复了」
    var wasLoading by remember(item.id) { mutableStateOf(false) }
    LaunchedEffect(loading) {
        if (wasLoading && !loading && pullPhase == SubReplyPullPhase.Loading) {
            if (hasMore) {
                pullPhase = SubReplyPullPhase.Complete
                animatePullTo(0f, 320)
                pullPhase = SubReplyPullPhase.Idle
            } else {
                pullPhase = SubReplyPullPhase.End
                // 同上：End 之后手势也结束了，rawTouch 必须归零，否则下次上拉直接是拉长态
                animatePullTo(0f, 200)
            }
            rawTouch.floatValue = 0f
        }
        wasLoading = loading
    }

    val pullConnection = remember(item.id) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // 加载中吞掉全部滚动（miuix 同款），列表与弹窗都别动
                if (pullPhase == SubReplyPullPhase.Loading) return available
                // 指示器外露时向下拖：先收指示器，再轮到列表回滚（镜像 miuix onPreScroll）
                if (source == NestedScrollSource.UserInput && gestureActive.value &&
                    available.y > 0f && pullOffset.floatValue > 0f
                ) {
                    applyPullDrag(-available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (pullPhase == SubReplyPullPhase.Loading) return available
                // 列表到底还往上拉：收进指示器（镜像 miuix canPullDown 的 y > 0）。
                // ⚠️ 不能按「列表为空」门控：629 加过 subs.isEmpty() 导致有内容时也触发不了，
                // 630 用户反馈回归——口径是「滚到底再上拉就出现」，与 628 前一致。
                if (source == NestedScrollSource.UserInput && gestureActive.value &&
                    available.y < 0f && pullPhase != SubReplyPullPhase.End && hasMore
                ) {
                    applyPullDrag(-available.y)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }
        }
    }

    // 楼中楼点赞（2026-12-05 用户「层级回复弹窗里也要做点赞按钮」）：
    // 乐观更新本地列表，接口失败回滚并 Toast。正在点赞中的 id 去抖防连点。
    val likingIds = remember { HashSet<String>() }
    fun toggleLike(sub: PlayerCommentSubReply) {
        if (!likingIds.add(sub.id)) return
        val liked = !sub.liked
        subs = subs.map {
            if (it.id == sub.id) {
                it.copy(liked = liked, likes = (it.likes + if (liked) 1 else -1).coerceAtLeast(0))
            } else {
                it
            }
        }
        scope.launch {
            val ok = liker(sub.id, liked)
            if (!ok) {
                subs = subs.map { if (it.id == sub.id) sub else it }
                Toast.makeText(context, tr("点赞失败", ja = "いいねに失敗しました", en = "Failed to like", hk = "點讚失敗"), Toast.LENGTH_SHORT).show()
            }
            likingIds.remove(sub.id)
        }
    }

    // 退出动画（发表评论弹窗同款）：关闭时先播 NexioUI 收起动画，400ms 后移除组合
    //（2026-12-04 用户「发表评论和查看层级评论弹窗没有关闭动画，请优化」）。
    var showSheet by remember { mutableStateOf(true) }
    LaunchedEffect(showSheet) {
        if (!showSheet) {
            delay(400)
            onDismiss()
        }
    }

    MgaideBlurBottomSheet(
        show = showSheet,
        title = tr(
            "查看 ${item.replyCount} 条回复",
            ja = "${item.replyCount} 件の返信を見る",
            en = "View ${item.replyCount} replies",
            hk = "查看 ${item.replyCount} 條回覆",
        ),
        backdrop = null,
        // 与发表评论弹窗同口径：弹窗底色跟播放页局部明暗档
        darkTheme = dark,
        startAction = {
            SheetGlassIconButton(
                onClick = { showSheet = false },
                icon = MgaideIcons.Close,
                contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "閂"),
            )
        },
        onDismissRequest = { showSheet = false },
    ) {
        // 2026-12-05 用户「查看层级回复的切割的范围更加往下了，WebDAV 弹窗你不是做得好好的吗」：
        // 8.6.618 在共享顶距上再垫 20dp 是**反方向**——首行移到了渐变带（76dp）之外，
        // 列表滚出去的内容在视口顶边被硬切，切痕反而露得更明显。
        // WebDAV/铃声弹窗的正确做法是：**视口从弹窗顶铺起**（标题栏是浮在内容之上的覆盖层），
        // 顶距交给 contentPadding 首项 —— 内容滚上去时钻进标题栏底下被渐隐，与其它弹窗同观感。
        // 高度仍是 3/4 屏（2026-12-04 口径）。
        val containerHeight = with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height.toDp()
        }
        val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        // 全部加载完（没有下一页）：底部常驻「已加载所有评论」提示（2026-12-05 用户口径）
        val allLoaded = firstLoadDone && !loading && !hasMore
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(containerHeight * 3f / 4f),
        ) {
            if (loading && !firstLoadDone) {
                // 首屏加载：整块占位 + miuix 加载圈，把"空白 → 内容"的跳变藏起来。
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    MgInfiniteProgressIndicator()
                }
            } else {
                // 2026-12-05 用户「底距加到外部边距了，我要加的是内部底距，加外部就会有
                // 一种内容没有沉浸的感觉」：整段底距搬进列表 contentPadding —— 视口铺到
                // 弹窗卡底缘，内容滚到底时末项仍沉在卡内被导航栏/底距收住，才是沉浸。
                // 口径不变：状态栏+5dp（手机 Nexio 卡底探出补偿）+ 导航栏 + 12dp。
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(pullConnection)
                        // 按压/释放跟踪（miuix pointerModifier 同款）：松手才判定是否触发加载
                        .pointerInput(item.id) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val active = event.changes.any { it.pressed && it.type != PointerType.Mouse }
                                    if (gestureActive.value != active) {
                                        gestureActive.value = active
                                        if (!active) onPullRelease()
                                    }
                                }
                            }
                        },
                ) {
                    LazyColumn(
                        state = rememberLazyListState(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            // 2026-12-05 用户「上拉加载的圈拉伸的时候要把上面的评论也
                            // 顶上去」：列表整体随阻尼拉动量上移（graphicsLayer 逐帧读，
                            // 不触发重组）。footer 是底部覆盖层，露出的区域正好给它；
                            // 松手/加载完成回弹时 pullOffset 动画归零，列表跟着落回。
                            .graphicsLayer { translationY = -pullOffset.floatValue },
                        contentPadding = PaddingValues(
                            // 2026-12-05 用户「初始顶距还是需要单独加 6dp，头像很靠近关闭按钮」：
                            // 渐隐视口口径（58dp）之上再垫 6dp —— 只加这一处，其余弹窗不动。
                            top = LocalMgaideSheetTitleInset.current + 6.dp,
                            // 2026-12-05 二次修正：横向缩进**不能**放 contentPadding —— 它会
                            // 收缩 item 的分配宽度（行只剩视口-40dp），按压蒙层跟着变窄，
                            // 用户看到的「还是有左右边距」就是这个。缩进挪进 [SubReplyRow]
                            // 内部（pressable 之后），行铺满视口、蒙层贴边、内容留 20dp。
                            bottom = 12.dp + navBarPadding + nexioSheetBottomCropCompensationDp(),
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(subs, key = { it.id }) { sub ->
                            SubReplyRow(
                                sub = sub,
                                accentColor = accentColor,
                                onToggleLike = ::toggleLike,
                                // 点击子回复 = 回复它（主评论作为 root，B 站楼中楼按 root/parent 分传）
                                onReply = { onReplySubReply(item, sub) },
                            )
                        }
                        // 一条回复都没有：列表内给静态提示（footer 只负责「没有更多」态）
                        if (subs.isEmpty() && !hasMore && !loading) {
                            item(key = "empty") {
                                Box(
                                    // 空态提示同样按行内缩进口径（contentPadding 不再有 start/end）
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = tr("没有回复", ja = "返信なし", en = "No replies", hk = "冇回覆"),
                                        color = accentColor.copy(alpha = 0.55f),
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                        // 2026-12-12 用户「那个已加载所有评论要显示在评论的底部，而不是悬浮在底部，
                        // 它是接在下面的」：改成列表的最后一个 item —— 跟着内容一起滚，
                        // 滚到底才露出来，不再是钉在容器底缘的覆盖层。
                        if (allLoaded && subs.isNotEmpty()) {
                            item(key = "all_loaded") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = tr(
                                            "已加载所有评论",
                                            ja = "すべてのコメントを読み込みました",
                                            en = "All comments loaded",
                                            hk = "已載入所有評論",
                                        ),
                                        color = accentColor.copy(alpha = 0.55f),
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }

                // 楼中楼底部 footer（2026-12-05 用户口径）：
                // ① 加载条只在**列表没有内容**继续上滑时出现（有内容时上拉不再触发加载）；
                // ② 固定在距弹窗底部 20dp 处。
                //
                // 2026-12-12 用户「那个已加载所有评论要显示在评论的底部，而不是悬浮在底部，
                // 它是接在下面的」：End 阶段原本是这块覆盖层画的常驻文案，现在
                // 「已加载所有评论」搬进 LazyColumn 最后一个 item（跟内容一起滚），
                // footer 只负责拉动手势那一段 —— End 态直接不渲染。
                if (pullPhase != SubReplyPullPhase.Idle && pullPhase != SubReplyPullPhase.End) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 20.dp + navBarPadding + nexioSheetBottomCropCompensationDp()),
                    ) {
                        SubReplyPullUpFooter(
                            pullOffset = pullOffset.floatValue,
                            thresholdPx = thresholdPx,
                            maxDragPx = maxDragPx,
                            phase = pullPhase,
                            endText = tr(
                                "已加载所有评论",
                                ja = "すべてのコメントを読み込みました",
                                en = "All comments loaded",
                                hk = "已載入所有評論",
                            ),
                        )
                    }
                }
            }
        }
    }
}

/** 楼中楼上拉加载阶段（镜像 miuix RefreshState：Idle/Pulling/Threshold/Refreshing/Complete）。 */
internal enum class SubReplyPullPhase { Idle, Pulling, Threshold, Loading, Complete, End }

/**
 * miuix `SpringMath.obtainDampingDistance` 的等价实现（该类 internal 拿不到）：
 * 阻尼公式 x − x² + x³/3，与 miuix 下拉刷新/回弹同一手感。
 */
internal fun dampedPullDistance(normalizedInput: Float, range: Float): Float {
    val x = normalizedInput.coerceIn(0f, 1f).toDouble()
    val dampedFactor = x - x * x + x * x * x / 3.0
    return (dampedFactor * range).toFloat()
}

/**
 * 楼中楼上拉加载 footer —— miuix `PullToRefresh` 刷新头的**上下翻转镜像**。
 *
 * 2026-12-05 用户「点击加载更多改成用户用手势上拉直接触发 miuix 的加载动画
 * （下拉加载的上下翻转）来加载」。PullToRefresh 的嵌套滚动连接只认下拉
 * （available.y > 0），delta 又不受 graphicsLayer 旋转影响，纯翻转组件行不通；
 * 于是按 miuix PullToRefresh.kt 的绘制逐条镜像：圆环描边渐显 → 过阈值向内容方向
 * 拉伸成弹弓 → 加载转环 + 环绕圆点 → 完成圆环缩小淡出；文字翻到指示器上方，
 * 高度公式与 [top.yukonga.miuix.kmp.basic.PullToRefreshDefaults] 同口径
 * （circleSize 20dp + 36dp 基高、拉伸 = pull − threshold）。
 *
 * footer 不参与 LazyColumn 滚动：它在列表下方占位，拉动时把列表视口顶上去 ——
 * 与下拉刷新把内容压下来是同一观感的镜像。
 */
@Composable
internal fun SubReplyPullUpFooter(
    /** 已阻尼拉动量（px，向上为正） */
    pullOffset: Float,
    /** 触发阈值（px） */
    thresholdPx: Float,
    /** 最大拖动量（px，拉伸上限） */
    maxDragPx: Float,
    phase: SubReplyPullPhase,
    /** End 阶段的常驻文案（没有更多 / 没有回复） */
    endText: String,
) {
    if (phase == SubReplyPullPhase.Idle) return
    val color = PullToRefreshDefaults.color
    val circleSize = PullToRefreshDefaults.circleSize
    val density = LocalDensity.current
    val baseHeight = circleSize + 36.dp
    val thresholdDp = with(density) { thresholdPx.toDp() }
    val maxDragDp = with(density) { maxDragPx.toDp() }
    // 高度公式：镜像 miuix RefreshHeightModifier（Idle=0；拉伸超出阈值时线性加高）
    //
    // 2026-12-12 用户「上拉刷新怎么显示不完整，会被裁切，要到松手加载阶段才显示得完整」：
    // 原公式未过阈值时是 `baseHeight * progress`，Pulling 早期容器只有几 dp ——
    // Column 量孩子时给的 maxHeight 就是这个几 dp，`Modifier.size(20.dp)` 会被父约束
    // 收紧成不足 20dp，圆环和文字一起被压扁裁掉；只有越过阈值走 `baseHeight + ...`
    // 分支时才够高，正好对上「要到松手阶段才完整」。
    // 改成容器恒 ≥ baseHeight，出场感交给下面 Column 的位移 + 既有 alpha 渐显。
    val height = when (phase) {
        SubReplyPullPhase.End -> 40.dp
        else -> {
            val stretchExtra = with(density) { (pullOffset - thresholdPx).toDp() }
            if (stretchExtra > 0.dp) {
                baseHeight + stretchExtra.coerceAtMost(maxDragDp - thresholdDp)
            } else {
                baseHeight
            }
        }
    }
    val progress = if (thresholdPx > 0f) (pullOffset / thresholdPx).coerceIn(0f, 1f) else 0f
    val text = when (phase) {
        SubReplyPullPhase.Pulling -> tr("上拉加载更多", ja = "上にスワイプで続きを読み込む", en = "Pull up to load more", hk = "上拉載入更多")
        SubReplyPullPhase.Threshold -> tr("松手加载", ja = "離して読み込む", en = "Release to load", hk = "鬆手載入")
        SubReplyPullPhase.Loading -> tr("加载中…", ja = "読み込み中…", en = "Loading…", hk = "載入緊…")
        SubReplyPullPhase.Complete -> tr("加载完成", ja = "読み込み完了", en = "Loaded", hk = "載入完成")
        SubReplyPullPhase.End -> endText
        SubReplyPullPhase.Idle -> ""
    }
    // 文字透明度：镜像 miuix refreshTextAlpha
    val textAlpha = when (phase) {
        SubReplyPullPhase.Pulling -> if (progress > 0.6f) (progress - 0.5f) * 2f else 0f
        SubReplyPullPhase.Complete -> progress
        SubReplyPullPhase.Idle -> 0f
        else -> 1f
    }
    // 指示器透明度：Pulling 从 0.2 起 渐显，Complete 随收缩淡出，其余全显
    val indicatorAlpha = when (phase) {
        SubReplyPullPhase.Pulling -> (progress - 0.2f).coerceAtLeast(0f)
        SubReplyPullPhase.Complete -> progress
        else -> 1f
    }
    // 加载中才起旋转动画（miuix animateRotation 同款 800ms 线性一圈）
    val rotation: State<Float> = if (phase == SubReplyPullPhase.Loading) {
        val infinite = rememberInfiniteTransition(label = "subReplyPullSpin")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Restart),
            label = "subReplyPullSpinValue",
        )
    } else {
        remember { mutableStateOf(0f) }
    }
    // 过阈值后的拉伸长度（px）：圆环向上拉出多少，Canvas 就要多高，否则线段被裁。
    val stretchLinePx = (pullOffset - thresholdPx)
        .coerceIn(0f, (maxDragPx - thresholdPx).coerceAtLeast(0f))
    val stretchLineDp = with(density) { stretchLinePx.toDp() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
        horizontalAlignment = Alignment.CenterHorizontally,
        // 翻转锚点：指示器贴底、文字在指示器下方
        //（2026-12-05 用户「上拉加载更多的动画，文字要放在加载圈的下方」）
        verticalArrangement = Arrangement.Bottom,
    ) {
        Canvas(
            modifier = Modifier
                // 2026-12-12：高度随拉伸量增长，圆心贴 Canvas 底缘 ——
                // 原来固定 20dp、圆心按 h − h/1.8 偏上，圆环上缘本身溢出 1.1dp，
                // 拉伸线段更是整段跑到画布外，所以只有松手阶段看着才完整。
                .width(circleSize)
                .height(circleSize + stretchLineDp)
                .graphicsLayer { alpha = indicatorAlpha },
        ) {
            val strokeWidth = size.width / 11f
            val radius = size.width / 2f - strokeWidth / 2f
            // 圆心贴底：向上拉伸的余量正好是 Canvas 多出来的那段高度
            val center = Offset(size.width / 2f, size.height - radius - strokeWidth / 2f)
            when (phase) {
                SubReplyPullPhase.Pulling, SubReplyPullPhase.Threshold -> {
                    val lineLength = stretchLinePx
                    if (lineLength <= 0f) {
                        // 未过阈值：纯圆环描边（与下拉头的 Pulling 同款）
                        drawCircle(
                            color = color,
                            radius = radius,
                            center = center,
                            style = Stroke(strokeWidth, cap = StrokeCap.Round),
                        )
                    } else {
                        // 过阈值：圆环向上（朝内容方向）拉伸成弹弓 —— 逐条镜像
                        // miuix drawThresholdIndicator 的三段几何
                        val anchorY = center.y
                        val stretchY = center.y - lineLength
                        drawArc(
                            color = color,
                            startAngle = 0f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(center.x - radius, anchorY - radius),
                            size = Size(radius * 2, radius * 2),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = color,
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = Offset(center.x - radius, stretchY - radius),
                            size = Size(radius * 2, radius * 2),
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                        drawLine(
                            color = color,
                            start = Offset(center.x - radius, anchorY),
                            end = Offset(center.x - radius, stretchY),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = color,
                            start = Offset(center.x + radius, anchorY),
                            end = Offset(center.x + radius, stretchY),
                            strokeWidth = strokeWidth,
                            cap = StrokeCap.Round,
                        )
                    }
                }

                SubReplyPullPhase.Loading -> {
                    // 转环 + 环绕圆点（镜像 miuix drawRefreshingIndicator：y 取反）
                    drawCircle(
                        color = color,
                        radius = radius,
                        center = center,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round),
                    )
                    val orbitRadius = radius - 2 * strokeWidth
                    val angle = rotation.value * PI / 180.0
                    val dotCenter = center + Offset(
                        x = (orbitRadius * cos(angle)).toFloat(),
                        y = -(orbitRadius * sin(angle)).toFloat(),
                    )
                    drawCircle(color = color, radius = strokeWidth, center = dotCenter)
                }

                SubReplyPullPhase.Complete -> {
                    // 完成收尾：圆环随进度缩小淡出（镜像 miuix drawRefreshCompleteIndicator，
                    // 半径下限 0.9r，消失靠 alpha）
                    val animatedRadius = radius * progress.coerceAtLeast(0.9f)
                    drawCircle(
                        color = color.copy(alpha = (progress - 0.35f).coerceAtLeast(0f)),
                        radius = animatedRadius,
                        center = center,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round),
                    )
                }

                else -> Unit
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.graphicsLayer { alpha = textAlpha },
        )
    }
}

/** 楼中楼单条（MGClub 楼中楼弹窗同款）：28dp 头像 → 平台标/昵称 → 正文 → meta 行（日期左 ｜ 点赞右，与外层评论同款位置）。 */
@Composable
internal fun SubReplyRow(
    sub: PlayerCommentSubReply,
    accentColor: Color,
    onToggleLike: (PlayerCommentSubReply) -> Unit,
    onReply: () -> Unit,
) {
    // 整行点击 = 回复该条（2026-12-05 用户「点击对应对话进行回复对应评论」）；
    // 点赞图标与整行回复共用一个反馈口径：pressable 挂蒙层 + clickable(indication = null)。
    val rowInteraction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressable(
                interactionSource = rowInteraction,
                indication = MiuixIndication(accentColor),
            )
            .clickable(
                interactionSource = rowInteraction,
                indication = null,
                onClick = onReply,
            )
            // 横向缩进放 pressable 之后：蒙层铺满整行视口（贴弹窗边），
            // 内容仍留 20dp（2026-12-05 用户「我要的是整行的按压」）。
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.Top,
    ) {
        PlatformAvatar(
            avatarUrl = sub.avatar,
            platform = sub.platform,
            accentColor = accentColor,
            size = 28.dp,
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlatformTag(platform = sub.platform, size = 13.dp)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = tr("｜", ja = "｜", en = "｜", hk = "｜"),
                    color = accentColor.copy(alpha = 0.45f),
                    fontSize = 13.sp,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = sub.author,
                    color = accentColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(2.dp))
            // 网易云楼层互评（replyToAuthor 非空）：内容前缀「回复 @xxx : 」，App 同款——
            // @xxx 会被 mentionAnnotated 标强调色；B 站正文自带前缀、此处恒不拼。
            val subDisplayContent =
                if (sub.replyToAuthor.isNotBlank()) "回复 @${sub.replyToAuthor} : ${sub.content}"
                else sub.content
            CommentContentText(
                text = subDisplayContent,
                emotes = sub.emotes,
                color = accentColor,
                fontSizeSp = 14f,
                mentionColor = MiuixTheme.colorScheme.primary,
            )
            if (sub.images.isNotEmpty()) {
                CommentImagesRow(images = sub.images, accentColor = accentColor)
            }
            // meta 行：日期左 ｜ 右端点赞图标 + 计数 —— 位置与样式同 [CommentRow] 的 meta 行
            //（2026-12-05 用户「层级回复弹窗里也要做点赞按钮，日期和点赞的位置都要和外面的评论一样」）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = sub.timeText,
                    color = accentColor.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                    maxLines = 1,
                )
                Spacer(Modifier.weight(1f))
                val likeInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .pressable(
                            interactionSource = likeInteraction,
                            indication = MiuixIndication(accentColor),
                        )
                        .clickable(
                            interactionSource = likeInteraction,
                            indication = null,
                            onClick = { onToggleLike(sub) },
                        )
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                ) {
                    AnimatedContent(
                        targetState = sub.liked,
                        transitionSpec = { playerControlIconTransition() },
                        label = "subReplyLikeIcon",
                    ) { liked ->
                        Icon(
                            // 与主评论区同口径：未赞描边、已赞实心
                            imageVector = if (liked) Icons.Rounded.ThumbUp else AppIcons.ThumbUpOutline,
                            contentDescription = null,
                            tint = if (liked) accentColor else accentColor.copy(alpha = 0.55f),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (sub.likes > 0) sub.likes.toString() else "",
                    color = if (sub.liked) accentColor else accentColor.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                )
            }
        }
    }
}

/**
 * 评论附图行（2026-12-04 用户「有些评论是带图片的，你也做一下」）：
 * B 站 `content.picture[]`。按接口给的宽高排版（限宽 180dp / 限高 150dp），
 * 圆角 10dp，多张横向流式排（放不下自动换行）。
 *
 * 2026-12-05 用户「评论区里的图片要能点开查看，用程序里内置的图片查看器」：
 * 点击整组图进 [LyricBookViewer]（openMediaViewer 覆盖层，无缩略图注册 → 直接淡入不走飞行）。
 */
@Composable
internal fun CommentImagesRow(
    images: List<PlayerCommentImage>,
    accentColor: Color,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        images.forEachIndexed { index, img ->
            val ratio = img.width.coerceAtLeast(1).toFloat() / img.height.coerceAtLeast(1).toFloat()
            // 限宽 180、限高 150：竖图压宽、横图压高，都不超过拇指图观感
            val w: Float
            val h: Float
            if (ratio >= 180f / 150f) {
                w = 180f; h = w / ratio
            } else {
                h = 150f; w = h * ratio
            }
            val interaction = remember { MutableInteractionSource() }
            AsyncImage(
                model = img.url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = w.dp, height = h.dp)
                    // 2026-12-05 用户「评论区点击图片时没有一镜到底的动画」：挂缩略图
                    // 注册（歌曲详情弹窗点开图片同一套），查看器即可从原位起飞/落回；
                    // 圆角与 clip 保持一致（10dp），起飞窗口随之收圆。
                    .viewerThumbRect(url = img.url, cornerRadius = 10.dp, aspectRatio = ratio)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.08f))
                    .pressable(
                        interactionSource = interaction,
                        indication = MiuixIndication(accentColor),
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                    ) {
                        openMediaViewer(
                            viewerRoute(
                                url = img.url,
                                urls = images.map { it.url },
                                startIndex = index,
                                title = tr("评论图片", ja = "コメント画像", en = "Comment image", hk = "評論圖片"),
                            )
                        )
                    },
            )
        }
    }
}
