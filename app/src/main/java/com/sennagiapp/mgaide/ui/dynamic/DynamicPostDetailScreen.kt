package com.sennagiapp.mgaide.ui.dynamic

import android.annotation.SuppressLint
import android.content.Intent
import android.content.res.Configuration
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sennagiapp.mgaide.data.bili.BiliAuth
import com.sennagiapp.mgaide.data.bili.BiliComment
import com.sennagiapp.mgaide.data.bili.BiliComments
import com.sennagiapp.mgaide.data.dynamic.HanserDynamic
import com.sennagiapp.mgaide.data.dynamic.HanserDynamic.DynamicItem
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.dynamic.HanserReplies
import com.sennagiapp.mgaide.ui.home.openMediaViewer
import com.sennagiapp.mgaide.ui.home.viewerRoute
import com.sennagiapp.mgaide.ui.home.viewerThumbRect
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import com.sennagiapp.mgaide.ui.components.LocalLazyListStateProbe
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.sennagiapp.mgaide.ui.components.mgaideSheetContentInset
import com.sennagiapp.mgaide.ui.components.sheetContentBottomInset
import com.sennagiapp.mgaide.ui.components.nexioSheetFullHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import com.sennagiapp.mgaide.ui.home.playerControlIconTransition
import com.sennagiapp.mgaide.ui.home.rememberPlayerControlPressed
import androidx.compose.ui.platform.LocalConfiguration
import com.sennagiapp.mgaide.ui.components.MgaideTabRow
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.RootOverlay
import com.sennagiapp.mgaide.ui.components.TabRowVariant
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.AppIcons
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons



import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.data.CommentSendResult
import com.sennagiapp.mgaide.ui.components.BiliQrLoginDialog
import top.yukonga.miuix.kmp.glass.GlassIconButton
import com.sennagiapp.mgaide.ui.home.CommentComposeSheetCore
import com.sennagiapp.mgaide.ui.home.CommentReplyTarget
import com.sennagiapp.mgaide.ui.home.PlayerCommentImage
import com.sennagiapp.mgaide.ui.home.PlayerCommentItem
import com.sennagiapp.mgaide.ui.home.PlayerCommentSubReply
import com.sennagiapp.mgaide.ui.home.SubReplyPage
import com.sennagiapp.mgaide.ui.home.SubReplySheetCore
import com.sennagiapp.mgaide.ui.home.CommentRow
import com.sennagiapp.mgaide.ui.home.LocalRailContentInset

/**
 * 动态帖子详情页（2026-12-14 用户「把动态页除了直播以外的单击事件都改成查看帖子详情，
 * 帖子页可以取项目文件夹 MG Club 里面找帖子详情页」）。
 *
 * UI 形态照搬 MG Club 的 `ForumPostDetailScreen`：
 * `MgListPage`（小标题顶栏 + 返回键）→ 帖子头（作者行 + 平台标 + 标题）→ 完整正文 / 配图 /
 * 转发原帖 → 4dp 分隔 → 评论区头（「共 xx 回复」+ 最早/最新/热门 TabRow）→ 回复列表
 * （末尾自动翻页）→ 悬浮底栏（发言胶囊 + 原文 / 转发 / 点赞）。
 *
 * 数据对接按平台分开（用户口径「其它对接能力肯定你得单独做额外工作，毕竟这边是三个平台」）：
 * - **B 站**：评论走 `/x/v2/reply`（type=17，oid=动态 id），复用 [BiliComments] 的两条路径
 *   （登录态 main 游标 / 匿名 legacy 热评）。正文不另请求 —— 信息流卡片已带全量字段。
 * - **憨社 / 抖音**：暂无公开评论接口，评论区给一句「暂不支持查看评论」。
 *
 * 页面跑在 HomeScreen 的 morph 浮层里（`MinePageMorphScreen` 的 content）。配图走程序内媒体
 * 查看器（[openMediaViewer]）：查看器是 NavGraph 层的全局覆盖层、不进主导航栈，浮层盖住
 * NavDisplay 也不影响；起点矩形由缩略图按 URL 登记（[viewerThumbRect]），共享元素飞行照常。
 * 视频（[onOpenVideo]）由宿主处理 —— 必须先收起浮层再 push 真实路由，宿主负责在视频页
 * 返回后把详情页重新打开。
 */
@Composable
internal fun DynamicPostDetailScreen(
    item: DynamicItem,
    onBack: () -> Unit,
    onOpenVideo: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // 平板左栏避让：帖子页跑在首页 morph 浮层里，属于 keepsRailOverlay，
    // LocalRailContentInset 有效（2026-12-15 用户「帖子详情页的底栏没有做左侧栏避让」）。
    val railInset = LocalRailContentInset.current

    // ── 评论区状态 ──
    // 三平台分发：B 站走 BiliComments（oid/type 取动态条目的评论区字段）、
    // 憨社走 HanserReplies（2550505 楼层接口，口径同 MG Club）、抖音暂未接入。
    val isBili = item.source == "bili"
    val isHanser = item.source == "hanser"
    // 2026-12-15 用户「毛吧的帖子详情页怎么没做最早、最新、热门的 tab？请补上并实现」：
    // 毛吧（hanser）与 B 站一样走同一个排序 TabRow，排序逻辑在本地做（同 MG Club 口径）：
    // 最早=楼层正序（默认）/ 最新=楼层倒序 / 热门=点赞数倒序。
    val commentsSupported = isBili || isHanser
    val supportsSort = isBili || isHanser
    val dynamicId = remember(item.id) { item.id.removePrefix("bili_") }
    val hanserPostId = remember(item.id) { item.id.removePrefix("hanser_").toLongOrNull() ?: 0L }
    val replyOid = remember(item.replyOid, dynamicId) { item.replyOid.ifBlank { dynamicId } }
    val replies = remember { mutableStateListOf<BiliComment>() }
    var replyCursor by remember { mutableStateOf(0L) }
    var replyEndReached by remember { mutableStateOf(false) }
    var replyLoading by remember { mutableStateOf(false) }
    var replyError by remember { mutableStateOf(false) }
    var replySortMode by remember { mutableStateOf(0) }
    // 评论首屏失败后的重试信号（重试行点击时 +1）
    var replyReloadTick by remember { mutableStateOf(0) }
    val visibleReplies = remember(replies.size, replySortMode) {
        // B 站回复 JSON 没有 floor（恒 0），按 ctime 排；毛吧楼层有真实 floor，先按 floor。
        // 同值再按 createdAt / rpid 兜底，保证「最早 / 最新」切换一定有序。
        val byTime = compareBy<BiliComment>(
            { it.floor },
            { it.createdAt },
            { it.id.toLongOrNull() ?: 0L },
        )
        when (replySortMode) {
            // 最新：楼层倒序（B 站按时间倒序）
            1 -> replies.sortedWith(byTime.reversed())
            // 热门：点赞数倒序（稳定排序，同赞保持楼层正序）
            2 -> replies.sortedByDescending { it.likes }
            // 最早：楼层正序 / B 站按时间正序
            else -> replies.sortedWith(byTime)
        }
    }

    fun sessData() = runCatching { BiliAuth.session(context)?.sessData }.getOrNull()

    fun mgPrefs() = context.applicationContext.getSharedPreferences(PrefsFiles.Auth, android.content.Context.MODE_PRIVATE)

    // 憨社楼层点赞 / 取消赞（/reply/floor/like/{floorId}，带毛怪账号 token + hash 签名）
    suspend fun likeHanserFloor(floorId: String, likedNow: Boolean): Boolean {
        val token = HanserDynamic.mgToken(mgPrefs()) ?: return false
        val fid = floorId.removePrefix("b:").toLongOrNull() ?: return false
        return HanserReplies.likeFloor(floorId = fid, liked = likedNow, token = token)
    }

    suspend fun loadReplies(reset: Boolean) {
        if (replyLoading || (!reset && replyEndReached)) return
        replyLoading = true
        if (reset) {
            replies.clear()
            replyCursor = 0L
            replyEndReached = false
            replyError = false
        }
        val page = if (isHanser) {
            HanserReplies.fetchPage(hanserPostId, next = replyCursor)
        } else {
            BiliComments.fetchDynamicRepliesPage(
                replyOid = replyOid,
                replyType = item.replyType,
                next = replyCursor,
                limit = 20,
                sessData = sessData(),
            )
        }
        val fresh = page.comments.filter { c -> replies.none { it.id == c.id } }
        replies.addAll(fresh)
        replyCursor = page.next
        replyEndReached = page.isEnd
        // 失败判定：接口明确报失败，或「卡片说有 N 条评论却一条都没拿到」
        replyError = page.failed || (fresh.isEmpty() && replies.isEmpty() && item.replyCount > 0)
        replyLoading = false
    }

    LaunchedEffect(item.id) {
        if (commentsSupported) loadReplies(reset = true) else replyEndReached = true
    }

    LaunchedEffect(replyReloadTick) {
        if (commentsSupported && replyReloadTick > 0) loadReplies(reset = true)
    }

    // ── 悬浮底栏动作 ──
    var showComposer by remember { mutableStateOf(false) }
    var composerSending by remember { mutableStateOf(false) }
    // 2026-12-15 用户「帖子详情的查看视频你改成打开一个连底弹窗打开查看，不要进入新的子页面看」：
    // 点「查看视频」不再 push Route.VideoPlayer 子页（也不收起详情浮层），而是就地弹
    // MgaideBlurBottomSheet，内嵌 WebView 播放（口径与 VideoPlayerScreen 的 B 站播放器一致）。
    var showVideoSheet by remember { mutableStateOf(false) }
    // 2026-12-15 已点赞对齐 + 里外联动：
    // 初始态优先取本地回执（详情页点过、列表还没刷新时不能回弹），否则用条目的 liked。
    // 回执是 SnapshotStateMap：列表卡片与这里读同一份，任一页写入两边同时重组。
    var liked by remember(item.id) { mutableStateOf(HanserDynamic.likedOverlayOf(item.id) ?: item.liked) }
    // 用户是否手动点过赞：对齐结果回来时若用户已动过手就不覆盖
    var userTouchedLike by remember(item.id) { mutableStateOf(false) }
    // 点赞请求在途：防抖，避免连点发两次
    var likeSending by remember { mutableStateOf(false) }
    // 对齐接口返回的「服务器已赞态」先暂存，等拿完后统一落；用户一旦手动点过赞就不再覆盖。
    var serverLiked by remember(item.id) { mutableStateOf<Boolean?>(null) }
    // likeCount 是接口返回时的总数（已含本人那一票）；界面按 liked 相对「对齐后的基准」做偏移。
    val likeBaseline = serverLiked ?: item.liked
    // 2026-12-15 里外联动：本地的点赞数回执（详情页点的、对齐写的）优先，
    // 否则用接口原数按基准偏移。列表卡片读同一份回执 → 里外一致。
    val localLikeCount = HanserDynamic.likeCountOverlayOf(item.id)
    val baseLikeCount = localLikeCount ?: (item.likeCount.coerceAtLeast(0) +
        (if (likeBaseline && !liked) -1 else if (!likeBaseline && liked) 1 else 0))

    // 2026-12-15 里外联动：详情页的点赞状态/数量任何变化（点/取消/回滚/对齐）
    // 都回写给列表卡片 —— 否则退出去外面还是旧数，与「里面显示 X+1」对不上。
    // 数量按接口原数 + 基准偏移算（不能读 baseLikeCount —— 那是回写值本身）。
    fun pushLikeToFeed(likedNow: Boolean) {
        val baseline = serverLiked ?: item.liked
        val count = item.likeCount.coerceAtLeast(0) +
            (if (baseline && !likedNow) -1 else if (!baseline && likedNow) 1 else 0)
        HanserDynamic.rememberLikeState(item.id, likedNow, count)
    }

    // 2026-12-15 已点赞对齐：进入详情页时用登录态接口核对一次真实已赞态。
    // - B 站：列表匿名请求 `like.status` 恒 false；detail 接口带 SESSDATA 才返回真实值。
    // - 毛怪：列表已带 token，liked 就是真实值，不需要再请求。
    LaunchedEffect(item.id) {
        // 本地回执优先：列表可能缓存了旧状态，读完评论后按服务端对齐结果刷新回执。
        val real = when {
            isBili -> sessData()?.takeIf { it.isNotBlank() }?.let { s ->
                HanserDynamic.biliDynamicLiked(dynId = dynamicId, sessData = s)
            }
            isHanser -> item.liked
            else -> null
        }
        if (real == null) return@LaunchedEffect
        if (!userTouchedLike) {
            serverLiked = real
            liked = real
            pushLikeToFeed(real)
        }
    }

    // 展开中的楼中楼（2026-12-15 用户「层级评论点开的功能也直接抄播放界面评论区那个」）
    var subReplyItem by remember { mutableStateOf<PlayerCommentItem?>(null) }
    // 回复目标（点评论行 / 点楼中楼里的某条 → 输入弹窗切「回复 @xxx」）
    var replyTarget by remember { mutableStateOf<CommentReplyTarget?>(null) }
    // 扫码登录弹窗（0 = B 站 / -1 = 关闭）
    var loginTab by remember { mutableStateOf(-1) }
    // 登录态版本号：扫码登录成功后 +1，让输入弹窗的登录门重算
    var loginEpoch by remember { mutableStateOf(0) }
    // 评论列表的点赞去抖
    val likingIds = remember { HashSet<String>() }

    fun share() {
        val url = item.url.ifBlank { "https://t.bilibili.com/$dynamicId" }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TITLE, item.title)
            putExtra(Intent.EXTRA_SUBJECT, item.title)
            putExtra(Intent.EXTRA_TEXT, "${item.title}\n$url")
        }
        runCatching {
            context.startActivity(Intent.createChooser(send, tr("分享", ja = "共有", en = "Share", hk = "分享")))
        }
    }

    // 配图 → 程序内媒体查看器（2026-12-14 用户「查看图片时要用程序里的媒体查看器对接」）。
    // 查看器是 NavGraph 层的全局覆盖层（不进主导航栈），morph 浮层盖住 NavDisplay 也不影响；
    // 起点矩形由 TappableImage 上的 viewerThumbRect 按 URL 登记，viewerRoute 自己查。
    val openImages: (List<String>, Int) -> Unit = { urls, index ->
        openMediaViewer(
            viewerRoute(
                url = urls.getOrNull(index),
                urls = urls,
                startIndex = index,
                title = item.author,
            ),
        )
    }

    // ── 顶栏折叠标题：作者行滚出屏幕后浮现作者名（MG Club 同款 alpha + 位移）──
    val listState = LocalLazyListStateProbe.current
    val density = LocalDensity.current
    val collapsePx = with(density) { 120.dp.toPx() }
    val authorScrolledOff by remember(listState) {
        derivedStateOf {
            val st = listState ?: return@derivedStateOf false
            st.firstVisibleItemIndex > 0 ||
                (st.firstVisibleItemIndex == 0 && st.firstVisibleItemScrollOffset > collapsePx)
        }
    }
    val topTitleAlpha = remember { Animatable(0f) }
    val topTitleTranslationY = remember { Animatable(20f) }
    LaunchedEffect(authorScrolledOff) {
        val inSpec = spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        )
        if (authorScrolledOff) {
            scope.launch { topTitleAlpha.animateTo(1f, inSpec) }
            scope.launch { topTitleTranslationY.animateTo(0f, inSpec) }
        } else {
            scope.launch { topTitleAlpha.animateTo(0f, tween(150)) }
            scope.launch { topTitleTranslationY.animateTo(20f, tween(150)) }
        }
    }

    // 顶栏平台按钮：2026-12-15 用户「点开帖子详情页的顶部平台和原文跳转按钮去掉，
    // 在右上角也就是 miuix 的顶栏来加按钮，遵循 miuix 规范，图标的话用平台图标」。
    // 平台图标是 drawable 位图，MgGlassTopBarAction 只吃 ImageVector，这里直接用
    // GlassIconButton 包一层（材质/尺寸与返回键同源）。
    val platformIconRes = when (item.source) {
        "bili" -> R.drawable.ic_bilibili
        "douyin" -> R.drawable.ic_douyin
        else -> R.drawable.club
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MgListPage(
            title = "",
            onBack = onBack,
            showLargeTitle = false,
            itemSpacing = 12.dp,
            bottomContentPadding = 84.dp + navBarPadding,
            actions = if (item.url.isNotBlank()) {
                {
                    GlassIconButton(
                        onClick = { openInPlatformApp(context, item.source, item.url) },
                    ) {
                        Image(
                            painter = painterResource(id = platformIconRes),
                            contentDescription = tr("打开原文", ja = "元の投稿を開く", en = "Open original", hk = "打開原文"),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            } else {
                null
            },
            floatingBottomContent = { backdrop, blurColors ->
                DynamicPostBottomBar(
                    likeCount = baseLikeCount,
                    liked = liked,
                    commentsSupported = commentsSupported,
                    onComment = {
                        if (commentsSupported) {
                            replyTarget = null
                            showComposer = true
                        }
                    },
                    onLike = {
                        if (likeSending) return@DynamicPostBottomBar
                        // 抖音：接口侧的点赞不可用（无公开签名/接口不稳定），统一提示用户去抖音 App 内操作
                        if (item.source == HanserDynamic.PLATFORM_DOUYIN) {
                            Toast.makeText(
                                context,
                                tr("抖音需在抖音 App 内点赞", ja = "Douyin のいいねは Douyin アプリ内で行ってください", en = "Like on Douyin inside the Douyin app", hk = "抖音要喺抖音 App 內讚好"),
                                Toast.LENGTH_SHORT,
                            ).show()
                            return@DynamicPostBottomBar
                        }
                        when (item.source) {
                            "bili" -> {
                                val session = BiliAuth.session(context)
                                if (session == null) {
                                    Toast.makeText(
                                        context,
                                        tr("请先登录 B 站", ja = "先に Bilibili にログインしてください", en = "Sign in to bilibili first", hk = "請先登入 B 站"),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                } else {
                                    val next = !liked
                                    userTouchedLike = true
                                    liked = next
                                    // 里外联动：把回执 + 数量一起写出去，列表卡片同步亮拇指、同步计数
                                    pushLikeToFeed(next)
                                    likeSending = true
                                    scope.launch {
                                        val ok = HanserDynamic.biliLikeDynamic(
                                            dynId = dynamicId,
                                            like = next,
                                            sessData = session.sessData,
                                            csrf = session.csrf,
                                        )
                                        if (!ok) {
                                            liked = !next
                                            pushLikeToFeed(!next)
                                            Toast.makeText(context, tr("点赞失败", ja = "いいねに失敗しました", en = "Failed to like", hk = "點讚失敗"), Toast.LENGTH_SHORT).show()
                                        }
                                        likeSending = false
                                    }
                                }
                            }
                            "hanser" -> {
                                val mgPrefs = context.applicationContext
                                    .getSharedPreferences(PrefsFiles.Auth, android.content.Context.MODE_PRIVATE)
                                val token = HanserDynamic.mgToken(mgPrefs)
                                if (token == null) {
                                    Toast.makeText(
                                        context,
                                        tr("请先登录毛怪俱乐部账号", ja = "先に MGクラブ にログインしてください", en = "Sign in to MG Club first", hk = "請先登入毛怪俱樂部帳號"),
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                } else {
                                    val next = !liked
                                    userTouchedLike = true
                                    liked = next
                                    pushLikeToFeed(next)
                                    likeSending = true
                                    scope.launch {
                                        // 接口按「当前状态」翻转，传的是点击前的状态
                                        val code = HanserDynamic.hanserLikePostCode(
                                            postId = hanserPostId,
                                            authorUid = item.authorUid,
                                            currentlyLiked = !next,
                                            token = token,
                                        )
                                        if (code != 0) {
                                            liked = !next
                                            pushLikeToFeed(!next)
                                            if (code == 401) {
                                                com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.markExpired("hanser")
                                                Toast.makeText(
                                                    context,
                                                    tr(
                                                        "毛怪俱乐部登录已过期，请重新登录",
                                                        ja = "MGクラブのログインの有効期限が切れました。再度ログインしてください",
                                                        en = "MG Club sign-in expired. Please sign in again.",
                                                        hk = "毛怪俱樂部登入已過期，請重新登入",
                                                    ),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            } else {
                                                Toast.makeText(context, tr("点赞失败", ja = "いいねに失敗しました", en = "Failed to like", hk = "點讚失敗"), Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                        likeSending = false
                                    }
                                }
                            }
                            else -> liked = !liked
                        }
                    },
                    onShare = ::share,
                    onOpenOriginal = { if (item.url.isNotBlank()) openInPlatformApp(context, item.source, item.url) },
                    miuixBackdrop = backdrop,
                    blurColors = blurColors,
                    // 平板悬浮底栏让开左侧栏（同上，railInset 由 morph 浮层提供）
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = railInset),
                )
            },
        ) {
            item(key = "post_head") { DynamicPostHeadBlock(item = item) }
            item(key = "post_content") {
                DynamicPostContentBlock(
                    item = item,
                    onOpenImages = openImages,
                    onOpenVideo = { showVideoSheet = true },
                )
            }
            item(key = "content_divider") {
                // 2026-12-16 用户「正文和评论区之间的白色分割线换成 1dp 灰色细线，左右边距和下方评论块一样」：
                // 原先是 4dp 全宽 surfaceContainer 色块（浅色主题下是白色）；评论行 / 评论头都是 16dp 左右边距。
                HorizontalDivider(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    thickness = 1.dp,
                    color = MiuixTheme.colorScheme.dividerLine,
                )
            }
            item(key = "reply_header") {
                DynamicPostReplyHeader(
                    replyCount = item.replyCount.coerceAtLeast(0),
                    supportsSort = supportsSort,
                    sortMode = replySortMode,
                    onSortChange = { replySortMode = it },
                )
            }
            if (!commentsSupported) {
                item(key = "reply_unsupported") {
                    Text(
                        text = tr(
                            "该平台暂不支持查看评论",
                            ja = "このプラットフォームのコメントは表示できません",
                            en = "Comments are not available on this platform",
                            hk = "呢個平台暫不支持查看評論",
                        ),
                        fontSize = 14.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                    )
                }
            } else {
                if (visibleReplies.isEmpty() && replyError) {
                    item(key = "reply_error") {
                        DynamicPostRetryRow(
                            message = tr("评论加载失败，点此重试", ja = "コメントの読み込みに失敗。タップで再試行", en = "Failed to load comments. Tap to retry", hk = "評論載入失敗，點此重試"),
                            onClick = { replyReloadTick++ },
                        )
                    }
                }
                items(visibleReplies, key = { it.id }) { reply ->
                    val display = reply.toPlayerCommentItem(
                        platform = if (isHanser) 2 else 0,
                        isPostMaster = reply.isPostMaster || reply.author == item.author,
                    )
                    CommentRow(
                        item = display,
                        accentColor = MiuixTheme.colorScheme.onSurface,
                        contentFontSizeSp = 16f,
                        authorFontSizeSp = 16f,
                        timeFontSizeSp = 12f,
                        avatarSize = 40.dp,
                        paddingHorizontal = 16.dp,
                        onToggleLike = { target ->
                            if (!likingIds.add(target.id)) return@CommentRow
                            val next = !target.liked
                            replies.replaceAll { c ->
                                if (c.id == reply.id) c.copy(liked = next, likes = (c.likes + if (next) 1 else -1).coerceAtLeast(0)) else c
                            }
                            scope.launch {
                                val ok = if (isBili) {
                                    val session = BiliAuth.session(context)
                                    if (session == null) false else BiliComments.likeDynamicComment(
                                        replyOid = replyOid,
                                        replyType = item.replyType,
                                        sessData = session.sessData,
                                        csrf = session.csrf,
                                        rpid = reply.id,
                                        like = next,
                                    )
                                } else {
                                    likeHanserFloor(reply.id, next)
                                }
                                if (!ok) {
                                    replies.replaceAll { c ->
                                        if (c.id == reply.id) c.copy(liked = !next, likes = (c.likes + if (next) -1 else 1).coerceAtLeast(0)) else c
                                    }
                                    Toast.makeText(context, tr("点赞失败", ja = "いいねに失敗しました", en = "Failed to like", hk = "點讚失敗"), Toast.LENGTH_SHORT).show()
                                }
                                likingIds.remove(target.id)
                            }
                        },
                        onOpenSubReply = { subReplyItem = it },
                        onReply = { target ->
                            if (isBili || isHanser) {
                                replyTarget = CommentReplyTarget(root = target)
                                showComposer = true
                            }
                        },
                    )
                }
                if (!replyEndReached) {
                    item(key = "reply_sentinel") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                strokeWidth = 2.5.dp,
                            )
                        }
                        LaunchedEffect(replies.size, replyError) {
                            if (!replyError) loadReplies(reset = false)
                        }
                    }
                } else if (visibleReplies.isEmpty() && !replyError) {
                    item(key = "reply_empty") {
                        Text(
                            text = tr("还没有评论", ja = "コメントはまだありません", en = "No comments yet", hk = "還未有評論"),
                            fontSize = 14.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                        )
                    }
                }
            }
        }

        // 顶栏浮现的作者名（折叠标题动画），与小标题栏同高居中
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .height(52.dp)
                .fillMaxWidth(0.6f),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = item.author,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer {
                    alpha = topTitleAlpha.value
                    translationY = topTitleTranslationY.value
                },
            )
        }

        // ── 楼中楼弹窗（复用播放页 SubReplySheetCore：UI / 上拉加载 / 点赞 / 回复全同源）──
        // 2026-12-15 用户「平板下的动态页里的两个回复弹窗层级需要调整，具体参考交换记录页的名片
        // 详情弹窗」：本页是 HomeScreen 内嵌的 morph 二级页（MinePageMorphScreen），弹窗就地
        // 绘制压不过 HomeScreen 根层的底栏 / mini 播放器 / 侧栏。走根级浮层通道 [RootOverlay]
        // （宿主挂在 NavGraph 最顶层，与交换记录页名片详情弹窗同一套机制）上浮渲染。
        // 楼中楼在输入弹窗**之前**注册 → 输入弹窗后注册者在上（楼中楼里点回复时输入框压住楼中楼）。
        RootOverlay {
        subReplyItem?.let { subItem ->
            SubReplySheetCore(
                item = subItem,
                accentColor = MiuixTheme.colorScheme.onSurface,
                dark = null,
                initialCursor = 0L,
                loader = { cursor -> loadSubReplies(subItem, cursor, isBili, replyOid, item.replyType, context) },
                liker = { id, likedNow ->
                    if (isBili) {
                        val session = BiliAuth.session(context)
                        if (session == null) false else BiliComments.likeDynamicComment(
                            replyOid = replyOid,
                            replyType = item.replyType,
                            sessData = session.sessData,
                            csrf = session.csrf,
                            rpid = id.removePrefix("b:"),
                            like = likedNow,
                        )
                    } else {
                        likeHanserFloor(id.removePrefix("b:"), likedNow)
                    }
                },
                onReplySubReply = { root, sub ->
                    if (isBili || isHanser) {
                        replyTarget = CommentReplyTarget(root = root, sub = sub)
                        showComposer = true
                    }
                },
                onDismiss = { subReplyItem = null },
            )
        }

        // ── 发表评论弹窗（复用播放页 CommentComposeSheetCore：边距 / 字号 / 关闭动画全同源）──
        // 与楼中楼同一个 [RootOverlay] 块：后注册者在上 —— 楼中楼里点回复时输入弹窗要压在楼中楼之上。
        if (showComposer) {
            CommentComposeSheetCore(
                accentColor = MiuixTheme.colorScheme.onSurface,
                dark = null,
                scope = scope,
                context = context,
                replyTarget = replyTarget,
                loginEpoch = loginEpoch,
                onRequestLogin = { platform ->
                    // 憨社走毛怪账号（登录入口在账号页），没有扫码弹窗：只提示去登录
                    if (platform == 2) {
                        Toast.makeText(
                            context,
                            tr("请先到账号页登录毛怪俱乐部账号", ja = "MGクラブ のアカウントはアカウントページでログインしてください", en = "Sign in to MG Club from the account page", hk = "請先到帳號頁登入毛怪俱樂部帳號"),
                            Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        loginTab = platform
                    }
                },
                isLoggedIn = { platform ->
                    when (platform) {
                        0 -> BiliAuth.isLoggedIn(context)
                        2 -> HanserDynamic.mgToken(mgPrefs()) != null
                        else -> false
                    }
                },
                post = { platform, text, reply ->
                    composerSending = true
                    val result = try {
                        if (isHanser) {
                            val token = HanserDynamic.mgToken(mgPrefs())
                                ?: return@CommentComposeSheetCore CommentSendResult(false, tr("请先登录毛怪俱乐部账号", ja = "先に MGクラブ にログインしてください", en = "Sign in to MG Club first", hk = "請先登入毛怪俱樂部帳號"))
                            val floorId = reply?.root?.id?.removePrefix("b:")?.toLongOrNull()
                            val subId = reply?.sub?.id?.removePrefix("b:")?.toLongOrNull()
                            when {
                                floorId == null -> HanserReplies.createReply(
                                    postId = hanserPostId,
                                    text = text,
                                    token = token,
                                    authorUid = HanserDynamic.mgUid(mgPrefs()),
                                )
                                subId != null && subId > 0L -> {
                                    // 楼中楼里回复某条子回复：/reply/sub/floor/{subId}
                                    HanserReplies.createSubFloorReply(
                                        postId = hanserPostId,
                                        floorId = floorId,
                                        subId = subId,
                                        text = text,
                                        token = token,
                                        authorUid = HanserDynamic.mgUid(mgPrefs()),
                                    )
                                }
                                else -> HanserReplies.createFloorReply(
                                    postId = hanserPostId,
                                    floorId = floorId,
                                    text = text,
                                    token = token,
                                )
                            }
                        } else {
                            val session = BiliAuth.session(context)
                                ?: return@CommentComposeSheetCore CommentSendResult(false, tr("请先登录 B 站", ja = "先に Bilibili にログインしてください", en = "Sign in to bilibili first", hk = "請先登入 B 站"))
                            val rootId = reply?.root?.id?.removePrefix("b:")?.toLongOrNull()
                            val parentId = reply?.sub?.id?.removePrefix("b:")?.toLongOrNull() ?: rootId
                            val message = if (reply != null) "回复 @${reply.author} : $text" else text
                            BiliComments.sendDynamicReply(
                                replyOid = replyOid,
                                replyType = item.replyType,
                                sessData = session.sessData,
                                csrf = session.csrf,
                                message = message,
                                root = rootId,
                                parent = parentId,
                            )
                        }
                    } finally {
                        composerSending = false
                    }
                    if (result.ok) replyReloadTick++
                    result
                },
                sending = composerSending,
                // 憨社（platform=2）也支持发表评论 / 回复
                platforms = if (isHanser) listOf(2) else listOf(0),
                onDismiss = {
                    showComposer = false
                    replyTarget = null
                },
            )
        }
        } // end RootOverlay（楼中楼 + 输入弹窗 + 视频弹窗，层级同交换记录页名片详情弹窗）

        // ── 视频连底弹窗（2026-12-15 用户「帖子详情的查看视频你改成打开一个连底弹窗打开查看，
        // 不要进入新的子页面看」）：就地弹 MgaideBlurBottomSheet，内嵌 WebView 播放。
        // 与楼中楼/输入弹窗同一套 RootOverlay 通道（压过 HomeScreen 根层）。
        // ⚠️ 2026-12-15 修复：只有在点了「查看视频」（showVideoSheet = true）后才出现 ——
        // 之前漏了 `if (showVideoSheet)` 判断，一进帖子详情就把弹窗直接弹出来了。
        // 且必须包进 RootOverlay（就地绘制压不过 HomeScreen 根层的底栏 / mini 播放器）。
        RootOverlay {
            if (showVideoSheet && item.videoUrl.isNotBlank()) {
                // 退出动画沿用旧 400ms 语义（与播放列表等弹窗一致）：先播退场，再真正移除
                var videoSheetShow by remember { mutableStateOf(true) }
                androidx.compose.runtime.LaunchedEffect(videoSheetShow) {
                    if (!videoSheetShow) {
                        kotlinx.coroutines.delay(400)
                        showVideoSheet = false
                    }
                }
                MgaideBlurBottomSheet(
                    show = videoSheetShow,
                    title = tr("查看视频", ja = "動画を見る", en = "Watch video", hk = "查看視頻"),
                    onDismissRequest = { videoSheetShow = false },
                ) {
                    PostVideoSheetContent(url = item.videoUrl)
                }
            }
        }

        // 扫码登录（登录成功后自动弹回输入框，与播放页同口径）
        BiliQrLoginDialog(
            show = loginTab == 0,
            onLoggedIn = {
                loginTab = -1
                showComposer = true
                loginEpoch++
                Toast.makeText(
                    context,
                    tr("登录成功，可以发表评论了", ja = "ログインしました。コメントできます", en = "Signed in. You can comment now", hk = "登入成功，可以發表評論喇"),
                    Toast.LENGTH_SHORT,
                ).show()
            },
            onDismissRequest = { loginTab = -1 },
        )
    }
}

/**
 * 评论展示模型转换：动态详情页用 [CommentRow] / [SubReplyPreviewCard] 渲染，
 * 那两个组件吃的是播放页的 [PlayerCommentItem]，这里做一层薄映射。
 *
 * @param platform 0 = B 站 / 2 = 憨社（[platformBadge] 已同步支持 2）
 */
private fun BiliComment.toPlayerCommentItem(
    platform: Int,
    isPostMaster: Boolean,
): PlayerCommentItem = PlayerCommentItem(
    id = "b:$id",
    author = author,
    avatar = avatar,
    content = content,
    likes = likes,
    timeText = timeText,
    platform = platform,
    liked = liked,
    replyCount = replyCount,
    subReplies = subReplies.map { it.toPlayerCommentSubReply(platform) },
    emotes = emotes,
    images = images.map { PlayerCommentImage(it.url, it.width, it.height) },
)

private fun BiliComment.toPlayerCommentSubReply(platform: Int): PlayerCommentSubReply =
    PlayerCommentSubReply(
        id = "b:$id",
        author = author,
        avatar = avatar,
        content = content,
        timeText = timeText,
        platform = platform,
        emotes = emotes,
        images = images.map { PlayerCommentImage(it.url, it.width, it.height) },
        likes = likes,
        liked = liked,
    )

/**
 * 楼中楼一页：B 站动态走 [BiliComments.fetchDynamicSubReplies]；
 * 憨社楼层没有分页子接口，直接用列表接口自带的 `replies[]`（一次全给）。
 */
private suspend fun loadSubReplies(
    root: PlayerCommentItem,
    cursor: Long,
    isBili: Boolean,
    replyOid: String,
    replyType: Int,
    context: android.content.Context,
): SubReplyPage? {
    if (!isBili) {
        // 憨社：本地全量，一页给完
        return SubReplyPage(root.subReplies, 0L, true)
    }
    val sessData = runCatching { BiliAuth.session(context)?.sessData }.getOrNull()
    val page = BiliComments.fetchDynamicSubReplies(
        replyOid = replyOid,
        replyType = replyType,
        rootRpid = root.id.removePrefix("b:"),
        cursor = cursor,
        sessData = sessData,
    )
    return SubReplyPage(
        items = page.comments.map { it.toPlayerCommentSubReply(0) },
        nextCursor = page.nextCursor,
        isEnd = page.isEnd,
    )
}

// ===================== 子组件 =====================

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PostVideoSheetContent(url: String) {
    // 标题栏顶距 + 底部留白（2026-12-15 用户「弹窗查看视频，没做初始顶距底距优化」）：
    // 顶距走 mgaideSheetContentInset（标题栏 58/56dp 让位，内容从标题栏下方开始）；
    // 底距走 sheetContentBottomInset 共享口径（手机 = 状态栏高 + 60dp，平板 = 16dp），
    // 抵消 NexioUI 整卡下移「状态栏 + 5dp」。
    //
    // 2026-12-16 用户「查看视频弹窗竖屏时可以占满高度留下状态栏就行，就像小部件弹窗。横屏的不用变」：
    // 竖屏内容高度固定取 nexioSheetFullHeight()（与小部件弹窗同源 = 容器整高；NexioUI 手机分支
    // 把整卡下移「状态栏 + 5dp」，顶部正好停在状态栏下沿），WebView 用 weight 吃掉剩余高度；
    // 横屏维持原样（内容包裹 + 280dp 固定高）。
    val configuration = LocalConfiguration.current
    val isTablet = configuration.smallestScreenWidthDp >= 600
    val isPortrait = configuration.orientation == Configuration.ORIENTATION_PORTRAIT
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isPortrait) Modifier.height(nexioSheetFullHeight()) else Modifier)
            .padding(horizontal = 16.dp)
            .then(if (isTablet) Modifier else Modifier.navigationBarsPadding())
            .mgaideSheetContentInset()
            .sheetContentBottomInset(isTablet = isTablet)
            .padding(top = 8.dp),
    ) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = android.view.ViewGroup.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        builtInZoomControls = true
                        displayZoomControls = false
                        mediaPlaybackRequiresUserGesture = false
                    }
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest): Boolean {
                            val raw = request.url.toString()
                            val scheme = request.url.scheme?.lowercase()
                            // 与全屏 VideoPlayerScreen 同口径：http/https 一律放行（抖音页会跳
                            // m.douyin.com / 校验域名，按 B 站白名单拦会导致整页空白）；
                            // 只有 bilibili:// 这类深链才重写成站内播放页，其余 scheme 吞掉。
                            if (scheme == "http" || scheme == "https") {
                                val normalized = com.sennagiapp.mgaide.ui.home.normalizeVideoPlaybackUrl(raw)
                                return if (normalized != raw) {
                                    view.loadUrl(normalized)
                                    true
                                } else {
                                    false
                                }
                            }
                            val normalized = com.sennagiapp.mgaide.ui.home.normalizeVideoPlaybackUrl(raw)
                            if (normalized.startsWith("http://") || normalized.startsWith("https://")) {
                                view.loadUrl(normalized)
                            }
                            return true
                        }
                    }
                    loadUrl(com.sennagiapp.mgaide.ui.home.normalizeVideoPlaybackUrl(url))
                }
            },
            update = { webView ->
                webView.post {
                    val parent = webView.parent as? android.view.ViewGroup
                    val targetHeight = parent?.height ?: android.view.ViewGroup.LayoutParams.MATCH_PARENT
                    val params = webView.layoutParams
                    if (params.height != targetHeight) {
                        params.height = targetHeight
                        webView.layoutParams = params
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isPortrait) Modifier.weight(1f) else Modifier.height(280.dp))
                .clip(RoundedCornerShape(12.dp)),
        )
    }
}

/**
 * 帖子头部（MG Club `ForumDetailHeadBlock` 形态）：作者头像/名字/时间 → 标题（22sp 粗体）。
 *
 * 2026-12-15 用户「点开帖子详情页的顶部平台和原文跳转按钮去掉，在右上角也就是 miuix 的
 * 顶栏来加按钮」：原来这里有一行「平台图标 + 平台名 + 原文」的平台条，已整体移除，
 * 平台图标改到顶栏右上角（见 [DynamicPostDetailScreen] 的 actions）。
 */
@Composable
private fun DynamicPostHeadBlock(item: DynamicItem) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp),
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        // 作者行：头像 + 名字 + 时间（复用信息流卡的 AuthorRow）
        AuthorRow(
            avatar = item.avatar,
            author = item.author,
            timeText = item.timeText,
            avatarSize = 40.dp,
            nameSize = 17.sp,
            trailing = null,
            coAuthors = item.coAuthors,
        )
        // 标题（纯图动态可能没有，这时用正文首行兜底，与信息流卡口径一致）
        val title = item.title.ifBlank { item.body.lineSequence().firstOrNull().orEmpty() }
        if (title.isNotBlank()) {
            Spacer(modifier = Modifier.height(14.dp))
            EmoteBodyText(
                text = title,
                emotes = item.emotes,
                fontSize = 22.sp,
                lineHeight = 30.sp,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = Int.MAX_VALUE,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/**
 * 正文块：完整正文（不截断）+ 配图（点击进程序内媒体查看器）+ 转发原帖（嵌套）+ 视频入口。
 *
 * 图片区复用信息流卡的 [ImageGrid]（单图按原比例 / 多图宫格 / 抖音 4:3），这里只补上
 * 「每张图可点 → 进查看器」这一层；起点矩形由 [TappableImage] 上的 viewerThumbRect 登记。
 */
@Composable
private fun DynamicPostContentBlock(
    item: DynamicItem,
    onOpenImages: (List<String>, Int) -> Unit,
    onOpenVideo: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp),
    ) {
        // 正文（标题已在头部展示；body == title 时不重复）
        val bodyText = item.body.trim()
        if (bodyText.isNotBlank() && bodyText != item.title) {
            EmoteBodyText(
                text = bodyText,
                emotes = item.emotes,
                fontSize = 16.sp,
                lineHeight = 25.sp,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = Int.MAX_VALUE,
            )
        }
        // 配图 / 视频封面
        val displayImages = item.images.ifEmpty { listOfNotNull(item.cover.takeIf { it.isNotBlank() }) }
        if (displayImages.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            DetailImageGrid(
                images = displayImages,
                source = item.source,
                onOpenImages = onOpenImages,
            )
        }
        // 视频入口（信息流卡是点整卡进播放页，这里给一条明确入口）
        if (item.videoUrl.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            val interaction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MiuixTheme.colorScheme.surfaceContainer)
                    .pressable(interactionSource = interaction, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
                    .clickable(interactionSource = interaction, indication = null) { onOpenVideo(item.videoUrl) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = MgaideIcons.Play,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tr("查看视频", ja = "動画を見る", en = "Watch video", hk = "查看視頻"),
                    fontSize = 14.sp,
                    color = MiuixTheme.colorScheme.primary,
                )
            }
        }
        // 转发原帖（嵌套，与信息流卡同款底色）
        item.orig?.let { orig ->
            Spacer(modifier = Modifier.height(12.dp))
            QuotedCard(orig = orig, compact = false)
        }
    }
}

/** 详情页图片区：在 [ImageGrid] 外包一层可点容器，每张图登记为查看器飞行起点。 */
@Composable
private fun DetailImageGrid(
    images: List<String>,
    source: String,
    onOpenImages: (List<String>, Int) -> Unit,
) {
    // ImageGrid 自己按 1 / 2~3 / 4+ 分三种排法；这里用 Box 包整块。
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cellGap = 4.dp
        val shown = images.take(9)
        if (shown.size == 1) {
            TappableImage(
                url = shown[0],
                source = source,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onOpenImages(images, 0) },
            )
            return@BoxWithConstraints
        }
        Column(verticalArrangement = Arrangement.spacedBy(cellGap)) {
            shown.chunked(3).forEachIndexed { rowIdx, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(cellGap)) {
                    row.forEachIndexed { colIdx, url ->
                        val isLastCell = rowIdx == (shown.size - 1) / 3 && colIdx == row.lastIndex
                        Box(modifier = Modifier.weight(1f)) {
                            TappableImage(
                                url = url,
                                source = source,
                                modifier = Modifier.fillMaxWidth(),
                                square = true,
                                onClick = { onOpenImages(images, images.indexOf(url).coerceAtLeast(0)) },
                            )
                            if (isLastCell && images.size > 9) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(MiuixTheme.colorScheme.surface.copy(alpha = 0.62f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "+${images.size - 9}",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MiuixTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                    repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * 单张可点图。窗口矩形按 URL 登记到查看器注册表，作为共享元素飞行起点。
 *
 * @param square true = 多图宫格里的格子（强制 1:1 裁切）；false = 单图（按原比例 / 抖音 4:3）。
 */
@Composable
private fun TappableImage(
    url: String,
    source: String,
    modifier: Modifier = Modifier,
    square: Boolean = false,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            // 登记为媒体查看器的飞行起点（圆角与下方 clip 一致）
            .viewerThumbRect(url = url, cornerRadius = 10.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
            .pressable(interactionSource = interaction, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
            .clickable(interactionSource = interaction, indication = null) { onClick() },
    ) {
        if (square) {
            AsyncImage(
                model = coil.request.ImageRequest.Builder(LocalContext.current)
                    .data(url)
                    .crossfade(false)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            )
        } else if (source == "douyin") {
            DouyinPreview(url = url)
        } else {
            SingleImage(url = url)
        }
    }
}

/** 评论区头：左「共 xx 回复」，右排序 TabRow（最早 / 最新 / 热门；B 站与毛吧均支持）。 */
@Composable
private fun DynamicPostReplyHeader(
    replyCount: Int,
    supportsSort: Boolean,
    sortMode: Int,
    onSortChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // 2026-12-15 用户「帖子详情页的共xxx回复左边距请对齐下方帖子的左边距」：
            // 帖子正文/配图块是 padding(horizontal = 16.dp)，评论行也是 paddingHorizontal = 16dp；
            // 这里原先 start = 28.dp（沿 MG Club 口径），改为与正文块同一 16dp。
            .padding(start = 16.dp, end = 16.dp, top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = tr(
                "共 $replyCount 回复",
                ja = "返信 $replyCount 件",
                en = "$replyCount replies",
                hk = "共 $replyCount 回覆",
            ),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        if (supportsSort) {
            Spacer(modifier = Modifier.weight(1f))
            MgaideTabRow(
                tabs = listOf(
                    tr("最早", ja = "古い順", en = "Oldest", hk = "最早"),
                    tr("最新", ja = "新しい順", en = "Newest", hk = "最新"),
                    tr("热门", ja = "人気順", en = "Hot", hk = "熱門"),
                ),
                selectedTabIndex = sortMode,
                onTabSelected = onSortChange,
                modifier = Modifier.width(150.dp),
                variant = TabRowVariant.Background,
                height = 32.dp,
                itemSpacing = 2.dp,
                minWidth = 30.dp,
            )
        }
    }
}

/** 首屏评论失败的重试行。 */
@Composable
private fun DynamicPostRetryRow(message: String, onClick: () -> Unit) {
    Text(
        text = message,
        fontSize = 13.sp,
        color = MiuixTheme.colorScheme.primary,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp)
            .wrapContentWidth(Alignment.CenterHorizontally),
    )
}

/** 悬浮底栏（MG Club `ForumReplyBottomBar` 形态）：发言胶囊 + 原文 / 转发 / 点赞。 */
@Composable
private fun DynamicPostBottomBar(
    likeCount: Int,
    liked: Boolean,
    commentsSupported: Boolean,
    onComment: () -> Unit,
    onLike: () -> Unit,
    onShare: () -> Unit,
    onOpenOriginal: () -> Unit,
    miuixBackdrop: LayerBackdrop?,
    blurColors: BlurColors?,
    modifier: Modifier = Modifier,
) {
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val barHeight = 60.dp
    val useBlur = LocalAdvancedMaterialEnabled.current && miuixBackdrop != null && blurColors != null
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(barHeight + navBarPadding)
            .then(
                if (useBlur) {
                    Modifier.textureBlur(backdrop = miuixBackdrop!!, shape = RectangleShape, colors = blurColors!!)
                } else {
                    Modifier.clip(RectangleShape).background(MiuixTheme.colorScheme.surface)
                },
            ),
    ) {
        HorizontalDivider(
            modifier = Modifier.fillMaxWidth(),
            color = MiuixTheme.colorScheme.outline.copy(alpha = 0.5f),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 发言胶囊（不支持评论的平台置灰、点了给提示）
            val capsuleInteraction = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .background(MiuixTheme.colorScheme.surfaceVariant)
                    .pressable(
                        interactionSource = capsuleInteraction,
                        indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                    )
                    .clickable(interactionSource = capsuleInteraction, indication = null) { onComment() },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(modifier = Modifier.width(14.dp))
                Text(
                    text = if (commentsSupported) {
                        tr("说说你的想法……", ja = "考えを書きましょう…", en = "Say something…", hk = "講下你嘅諗法…")
                    } else {
                        tr("该平台暂不支持评论", ja = "このプラットフォームはコメント非対応", en = "Comments unavailable", hk = "呢個平台暫不支持評論")
                    },
                    fontSize = 15.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            BarAction(icon = MgaideIcons.OpenWithOtherApp, label = tr("原文", ja = "原文", en = "Original", hk = "原文"), onClick = onOpenOriginal)
            BarAction(icon = MgaideIcons.Share, label = tr("转发", ja = "転送", en = "Share", hk = "轉發"), onClick = onShare)
            // 2026-12-15 点赞图标切换走播放页下载按钮同款交错过渡（旧图标先收掉、新图标再长出来），
            // 按压缩放同样由 BarAction 内部的 rememberPlayerControlPressed 提供（数字不参与）。
            // 2026-12-16 点赞前后统一为 miuix glass LikeSelected 一系：未赞用同款空心
            // AppIcons.LikeOutline，已赞用原实心 MgaideIcons.LikeSelected（染 primary）。
            BarAction(
                icon = if (liked) MgaideIcons.LikeSelected else AppIcons.LikeOutline,
                label = if (likeCount > 0) formatCount(likeCount) else tr("点赞", ja = "いいね", en = "Like", hk = "點讚"),
                active = liked,
                onClick = onLike,
                animatedIcon = true,
                iconKey = liked,
            )
        }
    }
}

/** 底栏操作：图标在上、说明/数量在下（active 以 primary 高亮）。 */
@Composable
private fun BarAction(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit,
    animatedIcon: Boolean = false,
    iconKey: Any? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    // 2026-12-15 用户「点赞、转发、原文按钮的按压动画去掉 miuix 阴影，做成播放页下载按钮那种动画。
    // 不过数字记得不参与」：用播放页同一套 rememberPlayerControlPressed（按下缩到 0.94 / 松开弹回），
    // 只作用在图标上；文字/数字不挂缩放层，保持原样。
    val (pressModifier, pressScale) = com.sennagiapp.mgaide.ui.home.rememberPlayerControlPressed()
    Column(
        modifier = Modifier
            .padding(horizontal = 9.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .then(pressModifier)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                },
        ) {
            if (animatedIcon) {
                androidx.compose.animation.AnimatedContent(
                    targetState = iconKey,
                    transitionSpec = { playerControlIconTransition() },
                    label = "barActionIcon",
                ) { state ->
                    val selected = state == true
                    Icon(
                        imageVector = if (selected) MgaideIcons.LikeSelected else AppIcons.LikeOutline,
                        contentDescription = label,
                        modifier = Modifier.size(22.dp),
                        tint = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                    )
                }
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    modifier = Modifier.size(22.dp),
                    tint = if (active) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                )
            }
        }
        Text(
            text = label,
            fontSize = 11.sp,
            color = if (active) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(top = 1.dp),
        )
    }
}
