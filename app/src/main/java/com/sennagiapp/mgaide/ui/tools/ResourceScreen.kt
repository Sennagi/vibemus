package com.sennagiapp.mgaide.ui.tools


import android.widget.Toast
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons











import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.utils.pressable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.sennagiapp.mgaide.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import com.sennagiapp.mgaide.ui.components.BottomFadeOverlay
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.tools.*
import com.sennagiapp.mgaide.ui.home.StyledTopBarContainer
import com.kyant.backdrop.Backdrop
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.nav.pushUnique
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Calendar
import com.sennagiapp.mgaide.data.network.AppHttp
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * 工具卡规格：2026-11-13 用户口径「直接抄 Melox 音乐库的专辑那一栏」
 * （参考 Melox `AlbumLibraryScreen.AlbumGridItem` 的 TWO_SMALL 档）。
 *
 * 对齐要点：
 * - 卡片：圆角 16dp、白底（surfaceContainer）、左右内边距 6/12dp、上下 6dp，
 *   高度由「封面 54dp + 上下 6dp」撑成 66dp；
 * - 封面：54dp 圆角方形（10dp 圆角），直接放图标/图片资源，**不再垫彩色底板**；
 * - 文字：标题单行省略（Medium）+ 12sp 灰色副标题（约 5 个字的功能描述）；
 * - 网格：两列、行列间距 12dp、内容列左右 20dp。
 */
private val ToolCardCorner = 16.dp
private val ToolCardGap = 12.dp
private val ToolArtworkSize = 54.dp
private val ToolArtworkCorner = 10.dp
/** 卡片内边距：与 Melox 一致，左侧贴封面 6dp、右侧 12dp、上下 6dp。 */
private val ToolCardInsideStart = 6.dp
private val ToolCardInsideEnd = 12.dp
private val ToolCardInsideVertical = 6.dp
/** 矢量图标没有图片资源，直接画成字形，不垫底板。 */
private val ToolGlyphSize = 30.dp

/** 工具页内容列的左右内缩（LazyColumn contentPadding），对齐 Melox 的 20dp。 */
private val ToolContentHorizontalPadding = 20.dp

/**
 * 分组小标题（"线下"/"作品"/…）的额外起始内边距。
 *
 * 工具页顶栏是 Miuix [TopAppBar]（大标题随滚动折叠），它的标题水平内边距是
 * [TopAppBarDefaults.TitlePadding] = 26dp，而内容列内缩了
 * [ToolContentHorizontalPadding]，两者差额 —— 小标题会比顶栏标题往左凸出。
 * 这里补足差额，让小标题与顶栏（折叠）标题共用同一条左对齐线。
 */
private val ToolSectionTitleStartPadding =
    TopAppBarDefaults.TitlePadding - ToolContentHorizontalPadding

@Composable
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
fun ResourceScreen(
    gridState: LazyGridState = rememberLazyGridState(),
    scrollBehavior: top.yukonga.miuix.kmp.basic.ScrollBehavior? = null,
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val musicViewModel = remember {
        (context.applicationContext as com.sennagiapp.mgaide.MGAideApplication).sharedMusicViewModel
    }
    val isLoggedIn = musicViewModel.mgProfile.collectAsState().value != null

    // 动态副标题（2026-11-14 用户口径）：
    // - 活动情报：「显示最新活动的最新情况，就是那个预热中那一块的文案」；
    // - 文章推荐：「显示最新那一期的日期，今年就显示几月几日，不是今年显示未有新文章」。
    // 两份都带 10 分钟 TTL（见 ToolHotSubtitles），联网失败或没数据时保留静态兜底文案。
    var hotEventStatus by remember { mutableStateOf<String?>(null) }
    var hotArticleDate by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        launch { hotEventStatus = ToolHotSubtitles.latestEventStatus() }
        launch { hotArticleDate = ToolHotSubtitles.latestArticleLabel() }
    }

    val listState = rememberLazyListState()

    val tools = remember {
        listOf(
            // 线下
            ToolItem(
                id = "xiamen",
                // 中国城市名按国际惯例：英文用汉语拼音 Xiamen，日文用惯用名アモイ（Amoi），
                // 粤语用「廈門」（2026-12-11 用户「厦门那一块你自己上网搜一下怎么翻译中国城市名」）。
                title = tr("厦门", ja = "アモイ", en = "Xiamen", hk = "廈門"),
                subtitle = tr("憨的探店", ja = "ハンの食べ歩き", en = "HAN's food tour", hk = "憨嘅探店"),
                icon = MgaideIcons.Location,
                category = "线下",
                color = Color(0xFF2563EB), // 蓝
                shape = StarburstShape(12, 0.8f),
                onClick = { navController.pushUnique(Route.Xiamen) }
            ),
            ToolItem(
                id = "danmaku",
                title = tr("手持弹幕", ja = "手持ち弾幕", en = "Handheld danmaku", hk = "手持彈幕"),
                subtitle = tr("线下打call", ja = "現場コール", en = "Live support", hk = "線下打call"),
                icon = MgaideIcons.Phone, // Or TextFields
                category = "线下",
                color = Color(0xFF7C3AED), // 紫
                shape = RoundedCornerShape(12.dp),
                onClick = { navController.pushUnique(Route.DanmakuDisplay) }
            ),
            ToolItem(
                id = "event",
                title = tr("活动情报", ja = "イベント情報", en = "Events", hk = "活動情報"),
                // 只是接口还没回来时的兜底：真值由最新活动的 status 覆盖（见 ToolHotSubtitles）
                subtitle = tr("演出资讯", ja = "公演ニュース", en = "Show news", hk = "演出資訊"),
                icon = MgaideIcons.Alarm,
                category = "线下",
                color = Color(0xFF16A34A), // 绿
                shape = BlobShape(),
                onClick = { navController.pushUnique(Route.EventInfo) }
            ),
            ToolItem(
                id = "memorial",
                title = tr("纪念日", ja = "記念日", en = "Anniversaries", hk = "紀念日"),
                subtitle = tr("倒数日提醒", ja = "カウントダウン", en = "Countdown", hk = "倒數日提醒"),
                icon = MgaideIcons.Timer,
                category = "线下",
                color = Color(0xFFD97706), // 黄
                shape = RoundedCornerShape(12.dp),
                onClick = { navController.pushUnique(Route.MemorialDay) }
            ),
            ToolItem(
                id = "radar",
                // 「毛怪」统一译作 MG（既定口径），毛怪雷达 → MG Radar / MGレーダー
                title = tr("毛怪雷达", ja = "MGレーダー", en = "MG Radar", hk = "毛怪雷達"),
                subtitle = tr("抓毛怪", ja = "モンスターを探す", en = "Catch monsters", hk = "捉毛怪"),
                iconResId = R.drawable.tool_radar,
                category = "线下",
                color = Color(0xFF2563EB), // 蓝
                shape = RoundedCornerShape(12.dp),
                onClick = { navController.pushUnique(Route.Radar) }
            ),

            // 作品
            ToolItem(
                id = "fanart",
                title = tr("相册", ja = "アルバム", en = "Gallery", hk = "相簿"),
                subtitle = tr("同人作品", ja = "二次創作", en = "Fan art", hk = "同人作品"),
                iconResId = R.drawable.tool_album,
                category = "作品",
                color = Color(0xFFD97706), // 黄
                shape = TriangleShape(),
                onClick = { navController.pushUnique(Route.Fanart) }
            ),
            ToolItem(
                id = "market",
                title = tr("资源市场", ja = "リソース市場", en = "Market", hk = "資源市場"),
                subtitle = tr("毛怪的作品", ja = "MGの作品", en = "MG works", hk = "毛怪的作品"),
                icon = MgaideIcons.Store, // Or ShoppingBag
                category = "作品",
                color = Color(0xFFDC2626), // 红
                shape = CutCornerShape(10.dp),
                onClick = { navController.pushUnique(Route.Market) }
            ),

            // 交流
            ToolItem(
                id = "club",
                // 「毛怪俱乐部」统一译作 MG Club（既定口径），与毛怪小镇 MG Town 一致
                title = tr("毛怪俱乐部", ja = "MGクラブ", en = "MG Club", hk = "毛怪俱樂部"),
                subtitle = tr("官方社区", ja = "公式コミュニティ", en = "Official community", hk = "官方社群"),
                iconResId = R.drawable.club,
                category = "交流",
                color = Color(0xFF2563EB), // 蓝
                shape = SquircleShape(),
                onClick = { navController.pushUnique(Route.Club) }
            ),
            ToolItem(
                id = "group_rec",
                title = tr("群聊推荐", ja = "グループ推薦", en = "Group picks", hk = "群聊推薦"),
                subtitle = tr("找同好群", ja = "同好の群れを探す", en = "Find fan groups", hk = "找同好群"),
                iconResId = R.drawable.qq_group,
                category = "交流",
                color = Color(0xFF16A34A), // 绿
                shape = StarburstShape(8, 0.7f),
                onClick = { navController.pushUnique(Route.GroupRec) }
            ),
            ToolItem(
                id = "town",
                // 「毛怪小镇」统一译作 MG Town（既定口径）。副标题「一起Minecraft」：
                // 日/英直接显示 Minecraft 品牌名即可，中文保留原标题。
                title = tr("毛怪小镇", ja = "MGタウン", en = "MG Town", hk = "毛怪小鎮"),
                subtitle = tr("一起Minecraft", ja = "Minecraft", en = "Minecraft", hk = "一起Minecraft"),
                iconResId = R.drawable.town_mascot,
                category = "交流",
                color = Color(0xFF7C3AED), // 紫
                shape = RoundedCornerShape(14.dp),
                onClick = { navController.pushUnique(maoGuaiTownEntryRoute(context)) }
            ),

            // Hanser
            ToolItem(
                id = "wiki",
                title = tr("百科", ja = "百科事典", en = "Wiki", hk = "百科"),
                subtitle = tr("资料百科", ja = "資料百科", en = "Reference", hk = "資料百科"),
                icon = MgaideIcons.NotesFill,
                category = "Hanser",
                color = Color(0xFFD97706), // 黄
                shape = CircleShape,
                onClick = { navController.pushUnique(Route.Wiki) }
            ),
            ToolItem(
                id = "links",
                title = tr("相关链接", ja = "関連リンク", en = "Links", hk = "相關連結"),
                subtitle = tr("常用入口", ja = "よく使う入口", en = "Quick access", hk = "常用入口"),
                icon = MgaideIcons.Link,
                category = "Hanser",
                color = Color(0xFF2563EB), // 蓝
                shape = RoundedCornerShape(4.dp),
                onClick = { navController.pushUnique(Route.Links) }
            ),
            ToolItem(
                id = "bili_live_monitor",
                title = tr("直播监听", ja = "配信監視", en = "Live monitor", hk = "直播監聽"),
                subtitle = tr("开播提醒", ja = "配信開始通知", en = "Live alerts", hk = "開播提醒"),
                iconResId = R.drawable.tool_bili_live,
                category = "Hanser",
                color = Color(0xFFD97706), // 黄
                shape = RoundedCornerShape(18.dp),
                onClick = { navController.pushUnique(Route.BiliLiveMonitor()) }
            ),
            ToolItem(
                id = "article_rec",
                title = tr("文章推荐", ja = "記事推薦", en = "Articles", hk = "文章推薦"),
                // 兜底文案：真值是最新一期日期（见 ToolHotSubtitles）
                subtitle = tr("好文推荐", ja = "おすすめ記事", en = "Recommended", hk = "好文推薦"),
                icon = MgaideIcons.Notes,
                category = "Hanser",
                color = Color(0xFF7C3AED), // 紫
                shape = RoundedCornerShape(10.dp),
                onClick = { navController.pushUnique(Route.ArticleRec) }
            ),

            // 设备
            ToolItem(
                id = "device_ringtone",
                title = tr("响铃音效", ja = "着信音", en = "Ringtone", hk = "鈴聲音效"),
                subtitle = tr("来电音效", ja = "着信サウンド", en = "Call sound", hk = "來電音效"),
                icon = MgaideIcons.VolumeUp,
                category = "设备",
                color = Color(0xFF7C3AED), // 紫
                shape = RoundedCornerShape(16.dp),
                onClick = { navController.pushUnique(Route.DeviceRingtone) }
            ),
            ToolItem(
                id = "xiaoai",
                title = tr("超级小爱", ja = "スーパー小愛", en = "Super XiaoAi", hk = "超級小愛"),
                subtitle = tr("更换音色", ja = "音色を変更", en = "Change voice", hk = "更換音色"),
                iconResId = R.drawable.tool_xiaoai,
                category = "设备",
                color = Color(0xFFDC2626), // 红
                shape = RoundedCornerShape(12.dp),
                onClick = { navController.pushUnique(Route.XiaoAi) }
            )
        )
    }

    // 分类名同时是 ToolItem.category 的匹配键（下面 tools.filter { it.category == category }），
    // 所以键保持中文原值不动，只在渲染处现取译名。
    val categories = listOf("线下", "作品", "交流", "Hanser", "设备")

    // 顶栏已移至 HomeScreen 的 HorizontalPager 外部，这里只需内容区域
    val statusBarTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // 底部安全区（手势条 / 三键导航高度）。工具页最下面几行会被迷你播放器压住：
    // 迷你播放器下沿 = 底栏 64dp + 导航栏 - 12dp，自身还有 48dp 高，
    // 所以它占掉的是一段随导航栏高度变化的区域。原来固定只给 120dp、没算导航栏，
    // 三键导航（48dp）下最后一行直接被盖住（2026-10-27 用户反馈），
    // 这里与首页搜索列表 / 专辑详情页同口径：120dp + 导航栏高度。
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface)
            // 回弹只用 Miuix 一套（与工具子页面 / Melox 首页一致）：
            // 此前这里还叠了一层自研 bounceOverscroll，加上 LazyColumn 的默认 overscrollEffect，
            // 三层橡皮筋同时生效会导致位移被重复计入，回弹曲线失真、手感与子页面不一致。
            .overScrollVertical()
            .scrollEndHaptic()
    ) {
        CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(
                    // 2026-11-25 整体架构：内容让开侧栏（主壳连续值），页面背景仍整屏。
                    start = ToolContentHorizontalPadding +
                        com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current,
                    end = ToolContentHorizontalPadding,
                    bottom = 120.dp + navBarPadding,
                    top = statusBarTopPadding + 112.dp // 状态栏 + MIUIX TopAppBar 大标题高度
                ),
                // 关掉 Compose 自带越界效果，避免与上方 overScrollVertical 叠加（HyperOS 上同层叠加两套模糊还可能栈溢出）
                overscrollEffect = null,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (scrollBehavior != null)
                            Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                        else Modifier
                    )
            ) {
                // Categories
                categories.forEach { category ->
                    item {
                        Text(
                            text = categoryLabel(category),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            // 与顶栏（可折叠）大标题共用同一条左对齐线，见 ToolSectionTitleStartPadding
                            modifier = Modifier.padding(
                                start = ToolSectionTitleStartPadding,
                                bottom = ToolCardGap
                            )
                        )
                    }

                    val categoryTools = tools.filter { it.category == category }
                    items(categoryTools.chunked(2)) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ToolCardGap)
                        ) {
                            for (tool in rowItems) {
                                // 2026-12-12 用户「未登录时屏蔽一下群聊推荐的进入能力，参考毛怪雷达的效果」：
                                // 雷达与群聊推荐都是账号功能（要 uid 才能拉附近的人 / 群列表），
                                // 未登录一律压暗且不响应点击，与雷达同一套处理。
                                val toolEnabled =
                                    isLoggedIn || (tool.id != "radar" && tool.id != "group_rec")
                                ToolCard(
                                    tool = tool,
                                    modifier = Modifier.weight(1f),
                                    enabled = toolEnabled,
                                    // 活动情报 / 文章推荐的副标题是动态的，其余用条目自带的静态文案
                                    subtitleOverride = when (tool.id) {
                                        "event" -> hotEventStatus
                                        "article_rec" -> hotArticleDate
                                        else -> null
                                    },
                                    onClick = tool.onClick
                                )
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                        Spacer(modifier = Modifier.height(ToolCardGap))
                    }

                    item { Spacer(modifier = Modifier.height(ToolCardGap)) }
                }
                }
            }
        }
}

class BlobShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val w = size.width
        val h = size.height
        
        path.moveTo(w * 0.5f, 0f)
        path.cubicTo(w * 0.8f, h * 0.1f, w, h * 0.4f, w * 0.8f, h * 0.8f)
        path.cubicTo(w * 0.6f, h, w * 0.3f, h * 0.9f, w * 0.1f, h * 0.6f)
        path.cubicTo(-0.1f, h * 0.3f, w * 0.2f, 0f, w * 0.5f, 0f)
        
        path.close()
        return Outline.Generic(path)
    }
}

class TriangleShape(val cornerRadius: Float = 20f) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val w = size.width
        val h = size.height
        
        path.moveTo(w / 2, 0f)
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()
        
        // Simple triangle for now, rounded corners are complex to implement manually
        // But let's use a slightly curved triangle path
        val path2 = Path()
        path2.moveTo(w/2, h * 0.1f)
        path2.quadraticBezierTo(w, h * 0.9f, w * 0.8f, h * 0.9f)
        path2.lineTo(w * 0.2f, h * 0.9f)
        path2.quadraticBezierTo(0f, h * 0.9f, w/2, h * 0.1f)
        path2.close()
        
        return Outline.Generic(path2)
    }
}

class SquircleShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val w = size.width
        val h = size.height
        
        path.moveTo(w/2, 0f)
        path.cubicTo(w, 0f, w, h, w/2, h)
        path.cubicTo(0f, h, 0f, 0f, w/2, 0f)
        path.close()
        
        return Outline.Generic(path)
    }
}

data class ToolItem(
    val id: String,
    val title: String,
    /** 卡面第二行的功能描述（约 5 个字，对应 Melox 专辑卡里的「N 首」副标题）。 */
    val subtitle: String = "",
    val icon: ImageVector? = null,
    val iconResId: Int? = null,
    val category: String,
    val color: Color,
    /** 旧版图标底板形状，卡面改版后不再使用，保留字段只为兼容既有调用。 */
    val shape: Shape = CircleShape,
    val onClick: () -> Unit = {}
)

class StarburstShape(
    private val points: Int = 12,
    private val innerRadiusRatio: Float = 0.85f,
    private val cornerRadiusRatio: Float = 0.1f // Adjust for roundedness
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val centerX = size.width / 2
        val centerY = size.height / 2
        val outerRadius = minOf(centerX, centerY)
        val innerRadius = outerRadius * innerRadiusRatio

        // Simplified scalloped shape
        val anglePerPoint = (2 * PI / points).toFloat()
        
        path.moveTo(centerX + outerRadius, centerY)

        for (i in 1..points) {
            val angle = i * anglePerPoint
            val midAngle = angle - anglePerPoint / 2
            
            val midX = centerX + innerRadius * cos(midAngle)
            val midY = centerY + innerRadius * sin(midAngle)
            
            val nextX = centerX + outerRadius * cos(angle)
            val nextY = centerY + outerRadius * sin(angle)
            
            path.quadraticBezierTo(midX, midY, nextX, nextY)
        }
        
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * 分类键 → 显示名。
 * 分类键本身是内部匹配键（`tools.filter { it.category == category }`），不能翻译；
 * 标题区渲染时经这里转一道，译文缺失自动回落中文原值。
 */
private fun categoryLabel(key: String): String = when (key) {
    "线下" -> tr("线下", ja = "オフライン", en = "Offline", hk = "線下")
    "作品" -> tr("作品", ja = "作品", en = "Works", hk = "作品")
    "交流" -> tr("交流", ja = "交流", en = "Community", hk = "交流")
    "设备" -> tr("设备", ja = "デバイス", en = "Device", hk = "裝置")
    else -> key // "Hanser" 是专名，不译
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ToolCard(
    tool: ToolItem,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** 覆盖 [ToolItem.subtitle]（活动情报 / 文章推荐的动态文案）；null 表示用条目静态文案。 */
    subtitleOverride: String? = null,
    onClick: () -> Unit = {}
) {
    val interactionSource = remember { MutableInteractionSource() }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ToolCardCorner))
            .pressable(interactionSource = interactionSource, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        cornerRadius = ToolCardCorner,
        // 内边距由下面的 Row 自己给（左右不对称：左侧 6dp 贴封面、右侧 12dp）
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = ToolCardInsideStart,
                    top = ToolCardInsideVertical,
                    end = ToolCardInsideEnd,
                    bottom = ToolCardInsideVertical,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ToolArtwork(tool = tool, enabled = enabled)

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tool.title,
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MiuixTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.45f)
                )
                Text(
                    text = subtitleOverride ?: tool.subtitle,
                    modifier = Modifier.padding(top = 2.dp),
                    style = MiuixTheme.textStyles.footnote1.copy(fontSize = 12.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(
                        alpha = if (enabled) 1f else 0.45f
                    )
                )
            }
        }
    }
}

/**
 * 卡片左侧的「封面」：直接放图片资源（有 iconResId 时），没有图片就画矢量字形。
 *
 * 2026-11-13 用户口径：原来图标下面垫的彩色底板不要了，完全按 Melox 的专辑卡来，
 * 54dp 圆角方形里直接放图。矢量图标没有图片资源，就按工具主色画成字形，
 * 不额外加底板，保持和 Melox 封面同样的占位体积。
 *
 * 2026-11-14 用户口径「为啥交流页的那几个图标特别大，能不能做成和其它分类的图标那种
 * 一样限制一下，一样的尺寸」：图片资源原来 fillMaxSize 撑满整个 54dp 封面，比矢量字形
 * 明显大一圈（交流那三张贴图最扎眼）。现在两种图标统一收进 [ToolGlyphSize]，
 * 封面盒子仍占 54dp，所以卡片高度与留白不变。
 */
@Composable
private fun ToolArtwork(tool: ToolItem, enabled: Boolean) {
    val contentAlpha = if (enabled) 1f else 0.45f
    Box(
        modifier = Modifier
            .size(ToolArtworkSize)
            .clip(RoundedCornerShape(ToolArtworkCorner)),
        contentAlignment = Alignment.Center
    ) {
        val resId = tool.iconResId
        if (resId != null) {
            Image(
                painter = painterResource(resId),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(ToolGlyphSize)
                    .graphicsLayer { alpha = contentAlpha }
            )
        } else {
            Icon(
                imageVector = tool.icon ?: Icons.Rounded.Extension,
                contentDescription = null,
                tint = tool.color.copy(alpha = contentAlpha),
                modifier = Modifier.size(ToolGlyphSize)
            )
        }
    }
}

/**
 * 工具卡上两条「动态副标题」的数据源（2026-11-14 用户口径）：
 * - 活动情报：显示最新活动的最新情况，就是活动情报页里「预热中」那一块的文案；
 * - 文章推荐：显示最新那一期的日期，今年只显示几月几日，不是今年显示「未有新文章」。
 *
 * 这两份数据原本只活在各自子页面的 Composable 里（进页面才现拉、没有缓存）。
 * 这里抽一份轻量实现：工具页首次进入各拉一次，[TtlMs] 内复用；失败返回 null，
 * 卡片继续显示静态兜底文案，不阻塞 UI，也不影响子页面自己那套加载逻辑。
 */
private object ToolHotSubtitles {
    private const val TtlMs = 10 * 60 * 1000L
    private const val EventJsonUrl =
        "https://cdn.lightxi.com/cloudreve/uploads/2026/05/17/dhf7QOgZ_%E6%B4%BB%E5%8A%A8%E6%83%85%E6%8A%A5.json"
    private const val ArticleJsonUrl =
        "https://cdn.lightxi.com/cloudreve/uploads/2026/05/17/NN7vkXWu_%E6%8E%A8%E8%8D%90%E6%96%87%E7%AB%A0.json"

    /** 文章日期在接口里是「2026.8.26. 17:41」这种纯展示字符串，这里只取年月日。 */
    private val DateRegex = Regex("(\\d{4})\\.(\\d{1,2})\\.(\\d{1,2})")

    private val client by lazy { AppHttp.client }

    @Volatile
    private var eventCache: Pair<Long, String?>? = null

    @Volatile
    private var articleCache: Pair<Long, String?>? = null

    /** 最新活动的状态文案（「预热中」「进行中」…）；取不到返回 null。 */
    suspend fun latestEventStatus(): String? {
        val now = System.currentTimeMillis()
        eventCache?.let { (at, value) -> if (now - at < TtlMs) return value }
        val value = runCatching { fetchEventStatus() }.getOrNull()
        if (value != null) eventCache = now to value
        return value
    }

    /** 最新一期文章的日期文案（「8月26日」/「未有新文章」）；取不到返回 null。 */
    suspend fun latestArticleLabel(): String? {
        val now = System.currentTimeMillis()
        articleCache?.let { (at, value) -> if (now - at < TtlMs) return value }
        val value = runCatching { fetchLatestArticleDate() }.getOrNull()?.let(::formatArticleDate)
        if (value != null) articleCache = now to value
        return value
    }

    private suspend fun fetchEventStatus(): String? = withContext(Dispatchers.IO) {
        val body = client.newCall(Request.Builder().url(EventJsonUrl).build())
            .execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            } ?: return@withContext null
        // 按 date 取日期最大的那条当「最新活动」；解析不了的一律排在最后。
        // 状态文案直接用接口给的 status（活动情报页里"预热中"那一块就是它）。
        AppJson.gson.fromJson(body, EventResponse::class.java)
            ?.events
            ?.filter { it.status.isNotBlank() }
            ?.maxByOrNull { dateSortKey(it.date) }
            ?.status
    }

    private suspend fun fetchLatestArticleDate(): String? = withContext(Dispatchers.IO) {
        val body = client.newCall(Request.Builder().url(ArticleJsonUrl).build())
            .execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            } ?: return@withContext null
        // 最新一期 = date 最大的那条（接口本身也是新→旧，按日期取更稳）
        AppJson.gson.fromJson(body, ArticleResponse::class.java)
            ?.Text
            ?.map { it.date }
            ?.filter { it.isNotBlank() }
            ?.maxByOrNull { dateSortKey(it) }
    }

    /** 把「2026.8.26」「2026.12.27 - 12.29」这类串压成 y*10000+m*100+d 用于比较；解析失败返回 0。 */
    private fun dateSortKey(raw: String): Int {
        val match = DateRegex.find(raw) ?: return 0
        val year = match.groupValues[1].toIntOrNull() ?: return 0
        val month = match.groupValues[2].toIntOrNull() ?: return 0
        val day = match.groupValues[3].toIntOrNull() ?: return 0
        return year * 10000 + month * 100 + day
    }

    private fun formatArticleDate(raw: String): String? {
        val match = DateRegex.find(raw) ?: return null
        val year = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        val day = match.groupValues[3].toIntOrNull() ?: return null
        return if (year == Calendar.getInstance().get(Calendar.YEAR)) {
            // 日期格式随语言走（中文「8月26日」/ 日英「8/26」）
            tr(
                "${month}月${day}日",
                ja = "$month/$day",
                en = "$month/$day",
                hk = "${month}月${day}日",
            )
        } else {
            // 用户口径：不是今年的一律显示「未有新文章」
            tr("未有新文章", ja = "新しい記事はありません", en = "No new articles", hk = "未有新文章")
        }
    }
}
