package com.sennagiapp.mgaide.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.data.playback.SeekBarMode
import com.sennagiapp.mgaide.ui.components.miuixProgressColors
import com.sennagiapp.mgaide.ui.components.solidGlassFallbackColor
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.AppIcons
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable

// ── 数据模型（与 MGAide 同构；后续用户填 BV 号后由数据层填充） ─────────────────

data class PlayerCommentItem(
    /** 平台评论唯一 id（B站 rpid / 网易云 commentId），用作 LazyColumn key 与去重依据。 */
    val id: String,
    val author: String,
    val avatar: String,
    val content: String,
    val likes: Int,
    val timeText: String,
    /** 来源平台：0 = 哔哩哔哩 / 1 = 网易云。 */
    val platform: Int = 0,
    /** 当前登录用户是否已赞。 */
    val liked: Boolean = false,
    /** 楼中楼回复总数（0 = 无子回复；>0 时行内出预览卡）。 */
    val replyCount: Int = 0,
    /** 列表接口自带的子回复预览（前几条，供卡片内联）。 */
    val subReplies: List<PlayerCommentSubReply> = emptyList(),
    /** 评论附图（无图恒空）。 */
    val images: List<PlayerCommentImage> = emptyList(),
)

/** 一张评论附图（宽高来自接口，UI 按比例排版）。 */
data class PlayerCommentImage(val url: String, val width: Int, val height: Int)

/** 楼中楼子回复的展示模型。 */
data class PlayerCommentSubReply(
    val id: String,
    val author: String,
    val avatar: String,
    val content: String,
    val timeText: String,
    /** 0 = 哔哩哔哩 / 1 = 网易云。 */
    val platform: Int,
    /** 楼内互评的回复目标昵称。非空时正文前缀「回复 @xxx : 」。 */
    val replyToAuthor: String = "",
    val images: List<PlayerCommentImage> = emptyList(),
    val likes: Int = 0,
    val liked: Boolean = false,
)

/** 评论区整体状态（宿主持有，后续接 BV 号时由数据层驱动）。 */
class PlayerCommentsState {
    /** 两个平台的评论是否已加载过一次（决定空态文案）。 */
    var loaded: Boolean = false
    var loading: Boolean = false
    var hasMore: Boolean = false
    var items: List<PlayerCommentItem> = emptyList()
    /** 这首歌是否关联了 B 站（bvId / bvLink 非空）。 */
    var hasBili: Boolean = false
    /** 这首歌是否关联了网易云（wyyLink 非空）。 */
    var hasNetease: Boolean = false
}

// ── 页面 ───────────────────────────────────────────────────────────────────

/**
 * 播放界面「评论负一屏」（pager 第 0 页）：顶部控制区 + 评论列表 + 底部悬浮输入条。
 *
 * 照抄 MGAide `PlayerCommentsView` 的展示层，去掉 B 站 / 网易云的 API、登录与发表弹窗；
 * 数据由 [state] 提供（目前恒为空 → 显示「这首歌曲没有平台上架」空态），
 * 后续用户填写 BV 号后由数据层填充即可点亮。
 *
 * @param accentColor 播放控件强调色（= 播放页 playerAccent）。
 * @param active 本页是否正**落定**在 pager 当前页（按 settledPage 传入）。离开时列表回顶。
 */
@Composable
internal fun PlayerCommentsView(
    state: PlayerCommentsState,
    accentColor: Color,
    viewModel: MusicViewModel,
    seekBarMode: SeekBarMode,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    artworkAnchor: com.sennagiapp.mgaide.ui.components.playback.PlayerSheetArtworkAnchor? = null,
) {
    val listState = rememberLazyListState()
    val canCompose = state.hasBili || state.hasNetease

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶部控制区（与歌词页同一块组件）：专辑图 + 歌名歌手 + 播放键 + 粗进度条
            val progressState = rememberLyricsProgressClock(viewModel)
            LyricsTopControlHeader(
                viewModel = viewModel,
                accentColor = accentColor,
                seekBarMode = seekBarMode,
                progressState = progressState,
                artworkAnchor = artworkAnchor,
            )
            Spacer(Modifier.height(8.dp))
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // 顶 / 底渐进式淡化：只有对应方向还能滚才画
                Box(
                    modifier = Modifier
                        .fillMaxSize()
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
                                brush = androidx.compose.ui.graphics.Brush.verticalGradient(*stops.toTypedArray()),
                                blendMode = androidx.compose.ui.graphics.BlendMode.DstIn,
                            )
                        },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            // 列表竖直拖拽就地吃掉，不冒泡成播放界面的下滑关闭
                            .blockSheetVerticalDrag(enabled = state.items.isNotEmpty()),
                    ) {
                        CommentList(
                            items = state.items,
                            hasMore = state.hasMore,
                            loading = state.loading,
                            loaded = state.loaded,
                            emptyTitle = when {
                                state.hasBili && state.hasNetease -> tr("两个社区都还没有评论", ja = "どちらのコミュニティにもまだコメントがありません", en = "No comments on either platform yet", hk = "兩個社區都仲未有評論")
                                state.hasBili -> tr("这首歌没有关联的 B 站视频", ja = "この曲に紐づく bilibili 動画がありません", en = "No bilibili video linked to this song", hk = "呢首歌冇關聯嘅 B 站影片")
                                state.hasNetease -> tr("这首歌没有网易云链接", ja = "この曲に NetEase のリンクがありません", en = "No NetEase link for this song", hk = "呢首歌冇網易雲連結")
                                else -> tr("这首歌曲没有平台上架", ja = "この曲はどのプラットフォームにも配信されていません", en = "This song isn't on any platform", hk = "呢首歌冇平台上架")
                            },
                            emptyHint = "",
                            accentColor = accentColor,
                            footerHint = null,
                            onLoadMore = {},
                            onToggleLike = {},
                            onOpenSubReply = {},
                            onReply = {},
                            active = active,
                            bottomContentPadding = if (canCompose) 74.dp else 0.dp,
                            listState = listState,
                        )
                    }
                }
            }
        }
        // 悬浮输入条：只在歌曲关联了社区时显示（与 MGAide canCompose 口径一致）
        if (canCompose) {
            CommentComposeLauncher(
                avatarUrl = "",
                accentColor = accentColor,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                onClick = {},
            )
        }
    }
}

// ── 列表 ───────────────────────────────────────────────────────────────────

@Composable
private fun CommentList(
    items: List<PlayerCommentItem>,
    hasMore: Boolean,
    loading: Boolean,
    loaded: Boolean,
    emptyTitle: String,
    emptyHint: String,
    accentColor: Color,
    footerHint: String? = null,
    onLoadMore: () -> Unit,
    onToggleLike: (PlayerCommentItem) -> Unit,
    onOpenSubReply: (PlayerCommentItem) -> Unit,
    onReply: (PlayerCommentItem) -> Unit,
    active: Boolean = true,
    contentFontSizeSp: Float = 13f,
    authorFontSizeSp: Float = 13f,
    timeFontSizeSp: Float = 11f,
    avatarSize: Dp = 32.dp,
    rowPaddingHorizontal: Dp = 20.dp,
    bottomContentPadding: Dp = 0.dp,
    listState: LazyListState = rememberLazyListState(),
) {
    // 离开本页时回顶（落定到别的页才回，不可见）
    LaunchedEffect(active, loaded) {
        if (!active && loaded && items.isNotEmpty()) listState.scrollToItem(0)
    }
    val nearEnd by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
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

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(bottom = bottomContentPadding),
        modifier = Modifier.fillMaxSize(),
    ) {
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
                    .then(if (hasMore && !loading) Modifier.clickable { onLoadMore() } else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                if (loading) {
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

// ── 评论行 ─────────────────────────────────────────────────────────────────

/** 正文里的 @提及用主题强调色标出。 */
private val mentionRegex = Regex("@[^\\s：:，,。！!？?]+")

private fun mentionAnnotated(text: String, color: Color, mentionColor: Color?): androidx.compose.ui.text.AnnotatedString {
    if (mentionColor == null || !text.contains('@')) return androidx.compose.ui.text.AnnotatedString(text, SpanStyle(color = color))
    return buildAnnotatedString {
        withStyle(SpanStyle(color = color)) {
            var last = 0
            for (m in mentionRegex.findAll(text)) {
                append(text.substring(last, m.range.first))
                withStyle(SpanStyle(color = mentionColor)) { append(m.value) }
                last = m.range.last + 1
            }
            append(text.substring(last))
        }
    }
}

@Composable
internal fun CommentContentText(
    text: String,
    color: Color,
    fontSizeSp: Float,
    mentionColor: Color? = null,
) {
    Text(
        text = mentionAnnotated(text, color, mentionColor),
        fontSize = fontSizeSp.sp,
        lineHeight = (fontSizeSp * 1.45f).sp,
    )
}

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
    onReply: (PlayerCommentItem) -> Unit,
) {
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
            // 昵称行：平台标 | 用户名
            Row(verticalAlignment = Alignment.CenterVertically) {
                PlatformTag(platform = item.platform, size = 14.dp)
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "｜",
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
                color = accentColor,
                fontSizeSp = contentFontSizeSp,
                mentionColor = MiuixTheme.colorScheme.primary,
            )
            if (item.images.isNotEmpty()) {
                CommentImagesRow(images = item.images, accentColor = accentColor)
            }
            // meta 行：时间 ｜ 右端 点赞图标 + 计数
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
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                ) {
                    AnimatedContent(
                        targetState = item.liked,
                        transitionSpec = { playerControlIconTransition() },
                        label = "commentLikeIcon",
                    ) { liked ->
                        Icon(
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

/** 楼中楼预览卡：淡灰底 14dp 圆角，内联前 2 条「昵称: 内容」，尾部「查看 N 条回复 ›」。 */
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
            .background(MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            .pressable(
                interactionSource = cardInteraction,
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
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = MiuixTheme.colorScheme.onSurfaceSecondary)) {
                            append(sub.author)
                            append(": ")
                            if (sub.replyToAuthor.isNotBlank()) append("回复 @${sub.replyToAuthor} : ")
                            if (sub.content.length > 40) append(sub.content.take(40) + "…")
                            else {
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
            }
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

/** 评论附图（单张 120dp 高，多张横滑）。 */
@Composable
internal fun CommentImagesRow(images: List<PlayerCommentImage>, accentColor: Color) {
    androidx.compose.foundation.lazy.LazyRow(
        modifier = Modifier.padding(top = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(images.size, key = { images[it].url }) { i ->
            val img = images[i]
            AsyncImage(
                model = img.url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .height(120.dp)
                    .width((120f * (img.width.coerceAtLeast(1) / img.height.coerceAtLeast(1).toFloat())).coerceIn(80f, 220f).dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.08f)),
            )
        }
    }
}

// ── 平台标 / 头像 ──────────────────────────────────────────────────────────

internal fun platformBadge(platform: Int): Triple<Int, Color, String> = when (platform) {
    0 -> Triple(R.drawable.ic_bilibili, Color(0xFF00AEEC), tr("哔哩哔哩", ja = "bilibili", en = "bilibili", hk = "嗶哩嗶哩"))
    else -> Triple(R.drawable.ic_netease, Color(0xFFC62F2F), tr("网易云", ja = "NetEase", en = "NetEase", hk = "網易雲"))
}

/** 评论者头像。 */
@Composable
internal fun PlatformAvatar(
    avatarUrl: String,
    platform: Int,
    accentColor: Color,
    size: Dp = 40.dp,
) {
    if (avatarUrl.isBlank()) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Person,
                contentDescription = null,
                modifier = Modifier.size(size * 0.55f),
                tint = accentColor.copy(alpha = 0.55f),
            )
        }
        return
    }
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

/** 平台小标（放在用户名前面）：B站 = 蓝圆底 + 白色小电视；网易云 = 原图圆形裁切。 */
@Composable
internal fun PlatformTag(
    platform: Int,
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
) {
    val (iconRes, brandColor, name) = platformBadge(platform)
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

// ── 底部悬浮输入条 ─────────────────────────────────────────────────────────

private val CommentBarHeight = 44.dp

/** 实色胶囊输入条（2026-12-19 MGAide 口径：不走玻璃采样，实色 + 自绘细描边 + 染色层）。 */
@Composable
private fun CommentComposeLauncher(
    avatarUrl: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val launcherInteraction = remember { MutableInteractionSource() }
    val fallbackBorderColor = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val barVeilAlpha = 0.18f
    Box(
        modifier = modifier
            .padding(horizontal = 22.dp)
            .padding(bottom = 8.dp)
            .height(CommentBarHeight),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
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
                        cornerRadius = CornerRadius((CommentBarHeight / 2).toPx() - inset),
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
        ) {}
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(GlassShape(CommentBarHeight / 2))
                .background(accentColor.copy(alpha = barVeilAlpha)),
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

// ── 手势 ───────────────────────────────────────────────────────────────────

internal enum class DragAxis { None, Vertical, Horizontal }

/** 主轴判定阈值（px）。与宿主横向翻页的 24px 判据同档。 */
internal const val COMMENT_DRAG_AXIS_SLOP_PX = 26f

internal fun commentDragAxis(dx: Float, dy: Float): DragAxis = when {
    kotlin.math.abs(dx) <= COMMENT_DRAG_AXIS_SLOP_PX && kotlin.math.abs(dy) <= COMMENT_DRAG_AXIS_SLOP_PX -> DragAxis.None
    kotlin.math.abs(dy) > kotlin.math.abs(dx) -> DragAxis.Vertical
    else -> DragAxis.Horizontal
}

/**
 * 评论列表内的竖直拖拽「就地吃掉」，阻止它冒泡成播放界面的「下滑关闭」。
 * 不消费 down；横向为主立即放手（评论页是 pager 的一页，左右滑要能翻页）。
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
