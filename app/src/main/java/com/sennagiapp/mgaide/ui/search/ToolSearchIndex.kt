package com.sennagiapp.mgaide.ui.search

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons














import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image as ImageIcon
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Store
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.nav.Route
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 全局搜索里的「功能入口」条目。
 *
 * 与曲库/素材结果并列展示：左侧图标、右侧功能名 + 所在路径。点击后直接 push 到 [route]。
 *
 * 配色刻意与工具页 `ToolCard` 保持一致（同一套小米饱和色板 + 白图标），
 * 让用户在搜索结果里一眼认出同一个功能；卡片本身带副标题，尺寸仍用 64dp 不放缩。
 */
data class ToolSearchEntry(
    val id: String,
    val title: String,
    /** 展示用路径，如「工具 · Hanser」。 */
    val path: String,
    /** 额外的搜索关键词（别名、拼写、相关词），不参与展示。 */
    val keywords: List<String> = emptyList(),
    val icon: ImageVector? = null,
    val iconResId: Int? = null,
    val iconBg: Color,
    val route: Route,
)

/**
 * 可被搜索的功能入口清单。
 *
 * 收录范围：工具页的 14 个顶级入口，以及工具详情页里「拥有独立 Route」的二级入口。
 * 外链类入口（相关链接页里的微博/B站等）与纯信息卡片不在此列——它们没有可跳转的目的地。
 */
val ToolSearchEntries: List<ToolSearchEntry> = listOf(
    // ── 工具 · 线下 ──────────────────────────────────────────────────────
    ToolSearchEntry(
        id = "xiamen",
        title = "厦门",
        path = "工具 · 线下",
        keywords = listOf("xiamen", "线下", "地图", "巡游", "鼓浪屿", "探索", "美食"),
        icon = MgaideIcons.Location,
        iconBg = Color(0xFF2563EB), // 蓝
        route = Route.Xiamen,
    ),
    ToolSearchEntry(
        id = "danmaku",
        title = "手持弹幕",
        path = "工具 · 线下",
        keywords = listOf("danmaku", "弹幕", "应援", "举牌"),
        icon = MgaideIcons.Phone,
        iconBg = Color(0xFF7C3AED), // 紫
        route = Route.DanmakuDisplay,
    ),
    ToolSearchEntry(
        id = "event",
        title = "活动情报",
        path = "工具 · 线下",
        keywords = listOf("活动", "情报", "演出", "线下"),
        icon = MgaideIcons.Alarm,
        iconBg = Color(0xFF16A34A), // 绿
        route = Route.EventInfo,
    ),
    ToolSearchEntry(
        id = "memorial",
        title = "纪念日",
        path = "工具 · 线下",
        keywords = listOf("memorial", "纪念日", "倒计时", "日历", "节日", "农历"),
        icon = MgaideIcons.Timer,
        iconBg = Color(0xFFD97706), // 黄
        route = Route.MemorialDay,
    ),

    // ── 工具 · 作品 ──────────────────────────────────────────────────────
    ToolSearchEntry(
        id = "fanart",
        // 工具页 2026-11-14 改名为「相册」，旧词「图库」仍留在 keywords 里兼容老习惯
        title = "相册",
        path = "工具 · 作品",
        keywords = listOf("fanart", "图库", "图片", "壁纸", "同人", "画"),
        icon = MgaideIcons.Image,
        iconBg = Color(0xFFD97706), // 黄
        route = Route.Fanart,
    ),
    ToolSearchEntry(
        id = "market",
        title = "资源市场",
        path = "工具 · 作品",
        keywords = listOf("market", "资源", "市场", "下载", "应用"),
        icon = MgaideIcons.Store,
        iconBg = Color(0xFFDC2626), // 红
        route = Route.Market,
    ),

    // ── 工具 · 交流 ──────────────────────────────────────────────────────
    ToolSearchEntry(
        id = "club",
        title = "毛怪俱乐部",
        path = "工具 · 交流",
        keywords = listOf("club", "毛怪", "俱乐部", "弹幕组"),
        iconResId = R.drawable.club,
        iconBg = Color(0xFF2563EB), // 蓝
        route = Route.Club,
    ),
    ToolSearchEntry(
        id = "group_rec",
        title = "群聊推荐",
        path = "工具 · 交流",
        keywords = listOf("群聊", "qq群", "加群", "推荐"),
        iconResId = R.drawable.qq_group,
        iconBg = Color(0xFF16A34A), // 绿
        route = Route.GroupRec,
    ),
    ToolSearchEntry(
        id = "town",
        title = "毛怪小镇",
        path = "工具 · 交流",
        keywords = listOf("town", "小镇", "毛怪"),
        iconResId = R.drawable.town_mascot,
        iconBg = Color(0xFF7C3AED), // 紫
        route = Route.MaoGuaiTown,
    ),

    // ── 工具 · Hanser ───────────────────────────────────────────────────
    ToolSearchEntry(
        id = "wiki",
        title = "百科",
        path = "工具 · Hanser",
        keywords = listOf("wiki", "百科", "资料", "简介", "hanser"),
        icon = MgaideIcons.NotesFill,
        iconBg = Color(0xFFD97706), // 黄
        route = Route.Wiki,
    ),
    ToolSearchEntry(
        id = "links",
        title = "相关链接",
        path = "工具 · Hanser",
        keywords = listOf("链接", "微博", "b站", "网易云", "抖音", "主页", "link"),
        icon = MgaideIcons.Link,
        iconBg = Color(0xFF2563EB), // 蓝
        route = Route.Links,
    ),
    ToolSearchEntry(
        id = "bili_live_monitor",
        title = "直播监听",
        path = "工具 · Hanser",
        keywords = listOf("直播", "监听", "b站", "开播", "提醒", "live"),
        icon = MgaideIcons.Play,
        iconBg = Color(0xFFD97706), // 黄
        route = Route.BiliLiveMonitor(),
    ),
    ToolSearchEntry(
        id = "article_rec",
        title = "文章推荐",
        path = "工具 · Hanser",
        keywords = listOf("文章", "推荐", "阅读"),
        icon = MgaideIcons.Notes,
        iconBg = Color(0xFF7C3AED), // 紫
        route = Route.ArticleRec,
    ),

    // ── 工具 · 设备 ──────────────────────────────────────────────────────
    ToolSearchEntry(
        id = "device_ringtone",
        title = "响铃音效",
        path = "工具 · 设备",
        keywords = listOf("铃声", "音效", "来电", "通知", "ringtone"),
        icon = MgaideIcons.VolumeUp,
        iconBg = Color(0xFF7C3AED), // 紫
        route = Route.DeviceRingtone,
    ),
    ToolSearchEntry(
        id = "xiaoai",
        // 工具页 2026-11-14 改名为「超级小爱」，旧词「小爱同学」仍留在 keywords 里
        title = "超级小爱",
        path = "工具 · 设备",
        keywords = listOf("xiaoai", "小爱同学", "小爱", "音箱", "语音", "音色"),
        icon = MgaideIcons.Mic,
        iconBg = Color(0xFFDC2626), // 红
        route = Route.XiaoAi,
    ),

    // ── 详情页里的二级入口（有独立 Route） ────────────────────────────────
    ToolSearchEntry(
        id = "xiamen_settings",
        title = "厦门设置",
        path = "工具 · 厦门",
        keywords = listOf("厦门", "设置", "导航偏好", "地图", "探索度"),
        icon = MgaideIcons.Settings,
        iconBg = Color(0xFF2563EB), // 蓝
        route = Route.XiamenSettings,
    ),
    ToolSearchEntry(
        id = "fanart_search",
        title = "图库搜索",
        path = "工具 · 图库",
        keywords = listOf("图库", "搜索", "找图", "fanart"),
        icon = MgaideIcons.Search,
        iconBg = Color(0xFFD97706), // 黄
        route = Route.FanartSearch,
    ),
    ToolSearchEntry(
        id = "danmaku_settings",
        title = "弹幕设置",
        path = "工具 · 手持弹幕",
        keywords = listOf("弹幕", "设置", "字号", "速度", "颜色"),
        icon = MgaideIcons.Tune,
        iconBg = Color(0xFF7C3AED), // 紫
        route = Route.HandheldDanmakuSettings,
    ),
)

/**
 * 按关键字匹配功能入口。
 *
 * 排序上让「标题命中」优先于「关键词命中」，再优先于「路径命中」，
 * 这样搜「厦门」时「厦门」排在「厦门设置」前面，而不是被别名条目挤掉。
 */
fun searchToolEntries(query: String, limit: Int = 8): List<ToolSearchEntry> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return emptyList()

    val scored = ArrayList<Pair<ToolSearchEntry, Int>>()
    for (entry in ToolSearchEntries) {
        val title = entry.title.lowercase()
        val score = when {
            title == q -> 0
            title.startsWith(q) -> 1
            title.contains(q) -> 2
            entry.keywords.any { it.lowercase().startsWith(q) } -> 3
            entry.keywords.any { it.lowercase().contains(q) } -> 4
            entry.path.lowercase().contains(q) -> 5
            else -> -1
        }
        if (score >= 0) scored.add(entry to score)
    }
    return scored.sortedBy { it.second }.take(limit).map { it.first }
}

/**
 * 依据图标底板亮度选图标色：浅色(Pale*)底沿用默认深色图标；
 * 工具入口改成小米那套饱和实色后必须切白图标，否则深紫/深红底上黑图标看不清。
 * 阈值 0.8f：Pale* 浅底亮度 0.92~0.97，饱和色板 0.47~0.76，可干净分界。
 * 工具搜索卡 / 搜索结果行 / 搜索详情页三处共用，避免各自维护一套判断。
 */
fun iconTintFor(background: Color): Color {
    val luminance = background.red * 0.299f + background.green * 0.587f + background.blue * 0.114f
    return if (luminance < 0.8f) Color.White else Color.Unspecified
}

private val EntryCardHeight = 64.dp
private val EntryCardShape = RoundedCornerShape(25.dp)
private val EntryIconShape = RoundedCornerShape(12.dp)
private val PressEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

/**
 * 搜索结果里的功能入口卡片：左图标 + 右「功能名 / 路径」。
 *
 * 按压时叠一层主题色高光并轻微缩放，作为跳转前的按压反馈。
 */
@Composable
fun ToolSearchResultCard(
    entry: ToolSearchEntry,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    var isPressed by remember { mutableStateOf(false) }

    val flash by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = if (isPressed) {
            tween(durationMillis = 70, easing = PressEasing)
        } else {
            tween(durationMillis = 420, easing = PressEasing)
        },
        label = "toolSearchFlash"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = if (isPressed) {
            tween(durationMillis = 80, easing = PressEasing)
        } else {
            spring(stiffness = 500f, dampingRatio = 0.7f)
        },
        label = "toolSearchScale"
    )

    val baseColor = MiuixTheme.colorScheme.surfaceContainer
    val flashColor = MiuixTheme.colorScheme.primary
    val containerColor = lerp(baseColor, flashColor, 0.22f * flash)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(EntryCardHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(EntryCardShape)
            .background(color = containerColor, shape = EntryCardShape)
            .pointerInput(onClick) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = { onClick() }
                )
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(color = entry.iconBg, shape = EntryIconShape),
                contentAlignment = Alignment.Center
            ) {
                val resId = entry.iconResId
                if (resId != null) {
                    Image(
                        painter = painterResource(resId),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Icon(
                        imageVector = entry.icon ?: Icons.Rounded.Extension,
                        contentDescription = null,
                        tint = iconTintFor(entry.iconBg),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = entry.path,
                    fontSize = 12.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
