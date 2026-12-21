package com.sennagiapp.mgaide.ui.tools

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Monitor
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayCircle
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons



import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Watch
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.rememberGlassBandBrush
import com.sennagiapp.mgaide.data.network.CloudWallpaperItem
import com.sennagiapp.mgaide.data.repository.WallpaperRepository
import com.sennagiapp.mgaide.data.network.linkList
import com.sennagiapp.mgaide.data.network.primaryLink
import com.sennagiapp.mgaide.ui.components.BottomFadeOverlay
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarAction
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHeight
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconButtonSize
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarTitleFontSize
import com.sennagiapp.mgaide.ui.components.SecondaryPageContentTopPadding
import com.sennagiapp.mgaide.ui.components.MgContentPage
import com.sennagiapp.mgaide.ui.components.MgGlassScrollableTabRow
import com.sennagiapp.mgaide.ui.components.rememberBlurState
import com.sennagiapp.mgaide.ui.search.GlassSearchOverlay
import com.sennagiapp.mgaide.ui.search.glassSearchBarTransition
import com.sennagiapp.mgaide.ui.search.rememberGlassSearchBarAlpha
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import java.util.Locale
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import kotlin.math.PI
import kotlin.math.sin
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.utils.MiuixIndication
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.rememberCoroutineScope
import com.sennagiapp.mgaide.ui.home.viewerThumbRect
import com.sennagiapp.mgaide.ui.home.viewerRoute
import com.sennagiapp.mgaide.ui.home.viewerThumbRectFor
import com.sennagiapp.mgaide.ui.home.openMediaViewer
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * 相册分类。
 *
 * [fallbackTitle] 保留中文原值 —— 它同时充当**数据识别键**：云端条目的 tags 里就写着
 * 「漫画」「表情包」「竖屏精选」这些中文，`filter { "漫画" in it.tags }` 一类的判断全部依赖它，
 * 翻译了会直接过滤不到数据。所以字段本身不动，只在渲染处读 [title] 拿译文。
 *
 * [title] 是计算属性而非构造参数：enum 常量在类加载期就固定了，读构造参数只能拿到
 * 加载那一刻的语言；改成 `get()` 才能跟随运行时切换。
 */
enum class WallpaperCategory(val fallbackTitle: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    PORTRAIT("竖屏精选", Icons.Rounded.Smartphone),
    LANDSCAPE("横屏精选", Icons.Rounded.Monitor),
    WATCH("手表精选", Icons.Rounded.Watch),
    LIVE("动态壁纸", Icons.Rounded.PlayCircle),
    COMICS("漫画", Icons.Rounded.Book),
    EMOJI("表情包", Icons.Rounded.EmojiEmotions),
    UNCATEGORIZED("默认", Icons.Rounded.Category);

    val title: String
        get() = when (this) {
            PORTRAIT -> tr("竖屏精选", ja = "縦画面特集", en = "Portrait picks", hk = "豎屏精選")
            LANDSCAPE -> tr("横屏精选", ja = "横画面特集", en = "Landscape picks", hk = "橫屏精選")
            WATCH -> tr("手表精选", ja = "ウォッチ特集", en = "Watch picks", hk = "手錶精選")
            LIVE -> tr("动态壁纸", ja = "ライブ壁紙", en = "Live wallpaper", hk = "動態壁紙")
            COMICS -> tr("漫画", ja = "漫画", en = "Comics", hk = "漫畫")
            EMOJI -> tr("表情包", ja = "スタンプ", en = "Stickers", hk = "表情包")
            UNCATEGORIZED -> tr("默认", ja = "デフォルト", en = "Default", hk = "預設")
        }
}

/**
 * 相册日期排序键（2026-11-18 修）：云端日期是 "2026.11.18" / "2026.3.12" 这种
 * 月、日不补零的字符串，直接按字符串比较会把 "2026.9.x" 排在 "2026.11.x" 前面
 * （'9' > '1'），11 月就被挤到后面。这里按年/月/日的**数值**折算成可比较的 Long；
 * 空日期或解析不出来的一律排最后，不影响原有「近期上新」取前 N 条的逻辑。
 */
internal fun wallpaperDateSortKey(date: String?): Long {
    val text = date?.trim()?.takeIf { it.isNotEmpty() } ?: return Long.MIN_VALUE
    val numbers = text.split(Regex("""[.\-/年月日\s]+""")).mapNotNull { it.toIntOrNull() }
    if (numbers.isEmpty()) return Long.MIN_VALUE
    return when {
        numbers.size >= 3 -> numbers[0].toLong() * 10000 + numbers[1].toLong() * 100 + numbers[2].toLong()
        numbers.size == 2 -> numbers[0].toLong() * 10000 + numbers[1].toLong() * 100
        else -> numbers[0].toLong() * 10000L
    }
}

private var cachedWallpaperCollectionHash: Int = 0
private var cachedWallpaperCollectionItems: List<WallpaperItem> = emptyList()

private fun cloudWallpaperItemContentHash(item: CloudWallpaperItem): Int {
    var acc = 1
    acc = 31 * acc + item.pid.orEmpty().hashCode()
    acc = 31 * acc + item.title.orEmpty().hashCode()
    acc = 31 * acc + item.author.orEmpty().hashCode()
    acc = 31 * acc + item.tag.orEmpty().hashCode()
    acc = 31 * acc + item.type.orEmpty().hashCode()
    acc = 31 * acc + item.source.orEmpty().hashCode()
    acc = 31 * acc + item.sourcelink.orEmpty().hashCode()
    acc = 31 * acc + item.previewLink.orEmpty().hashCode()
    acc = 31 * acc + item.link?.toString().orEmpty().hashCode()
    acc = 31 * acc + item.date.orEmpty().hashCode()
    return acc
}

private fun cloudWallpaperListContentHash(list: List<CloudWallpaperItem>): Int {
    var acc = 1
    for (item in list) {
        acc = 31 * acc + cloudWallpaperItemContentHash(item)
    }
    return acc
}

private fun wallpaperItemContentHash(item: WallpaperItem): Int {
    var acc = 1
    acc = 31 * acc + item.pid.hashCode()
    acc = 31 * acc + item.title.hashCode()
    acc = 31 * acc + item.author.hashCode()
    acc = 31 * acc + (item.source?.hashCode() ?: 0)
    acc = 31 * acc + (item.previewLink?.hashCode() ?: 0)
    acc = 31 * acc + (item.link?.hashCode() ?: 0)
    acc = 31 * acc + item.pageUrls.joinToString(separator = ",").hashCode()
    acc = 31 * acc + item.tags.joinToString(separator = ",").hashCode()
    acc = 31 * acc + (item.type?.hashCode() ?: 0)
    acc = 31 * acc + (item.date?.hashCode() ?: 0)
    acc = 31 * acc + (item.imageUrl?.hashCode() ?: 0)
    acc = 31 * acc + item.isLive.hashCode()
    acc = 31 * acc + item.orientation.hashCode()
    return acc
}

private fun mergeWallpaperItems(old: List<WallpaperItem>, fresh: List<WallpaperItem>): List<WallpaperItem> {
    if (old.isEmpty()) return fresh
    val oldById = old.associateBy { it.id }
    var anyChanged = false
    val merged = ArrayList<WallpaperItem>(fresh.size)
    for (item in fresh) {
        val prev = oldById[item.id]
        if (prev != null && wallpaperItemContentHash(prev) == wallpaperItemContentHash(item)) {
            merged.add(prev)
        } else {
            anyChanged = true
            merged.add(item)
        }
    }
    if (!anyChanged && old.size == fresh.size && old.zip(merged).all { (a, b) -> a === b }) {
        return old
    }
    return merged
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WallpaperCollectionScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val categories = remember {
        listOf(WallpaperCategory.UNCATEGORIZED) + WallpaperCategory.values()
            .filter { it != WallpaperCategory.UNCATEGORIZED }
    }
    // tab 标签直接读 WallpaperCategory.title（计算属性，跟随运行时语言）
    val tabOptions = remember { listOf(tr("主页", ja = "ホーム", en = "Home", hk = "主頁")) + categories.map { it.title } }
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var activeCategory by rememberSaveable { mutableStateOf<WallpaperCategory?>(null) }
    val homeListState = rememberLazyListState()
    // 本页采样背板（2026-11-27）：与厦门页同款 —— 页面自己建一块，
    // 内容 Box 挂 layerBackdrop，顶栏里的 tab 直接引用它做玻璃采样。
    // 不能在 topBar 里读 LocalSecondaryPageBackdrop：那个 CompositionLocal 是在
    // Scaffold 的 content lambda 内部 provide 的，与 topBar 是兄弟，读不到（永远 null）。
    val advancedMaterialForTab = com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled.current
    val pageBaseColor = MiuixTheme.colorScheme.surface
    val pageBackdrop = rememberLayerBackdrop(backgroundColor = pageBaseColor)
    var wallpaperItems by remember { mutableStateOf(cachedWallpaperCollectionItems) }
    var lastHash by remember { mutableIntStateOf(cachedWallpaperCollectionHash) }
    var isLoading by remember { mutableStateOf(true) }

    // ── 搜索态（2026-12-02 用户「相册页的搜索也改造成和群聊推荐页一样的」）──────
    // 原来是 `navController?.push(Route.FanartSearch)` 跳独立页（FanartSearchScreen）。
    // 现在改成和群聊推荐页同一套：常驻搜索钮 + 整页玻璃浮层，原顶栏与列表退场。
    // 独立页仍保留在路由里（其他地方可能还有入口），只是本页不再跳它。
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val searchBarAlpha = rememberGlassSearchBarAlpha(isSearching)
    val searchContentShift by animateFloatAsState(
        targetValue = if (isSearching) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "fanartSearchContentShift",
    )
    // 空查询不显示任何结果（同群聊推荐页口径）；有输入才过滤
    val searchResults = remember(wallpaperItems, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) {
            emptyList()
        } else {
            wallpaperItems.filter { item ->
                val haystacks = buildList {
                    add(item.pid)
                    add(item.title)
                    add(item.author)
                    add(item.source.orEmpty())
                    add(item.date.orEmpty())
                    add(item.type.orEmpty())
                    addAll(item.tags)
                }
                haystacks.any { it.trim().lowercase(Locale.ROOT).contains(q) }
            }
        }
    }

    LaunchedEffect(Unit) {
        isLoading = true
        val fetched = WallpaperRepository.fetchCollection()
        runCatching { cloudWallpaperListContentHash(fetched) }.onSuccess { newHash ->
            if (newHash != lastHash) {
                val freshItems =
                    fetched
                        .mapIndexed { index, item -> item.toWallpaperItem(fallbackIndex = index) }
                        .sortedByDescending { wallpaperDateSortKey(it.date) }
                // 合并会保留旧条目的位置，缓存里可能还是旧规则排出来的顺序，这里重排一次纠正
                val merged = mergeWallpaperItems(wallpaperItems, freshItems)
                    .sortedByDescending { wallpaperDateSortKey(it.date) }
                wallpaperItems = merged
                lastHash = newHash
                cachedWallpaperCollectionItems = merged
                cachedWallpaperCollectionHash = newHash
            }
        }.onFailure { }
        isLoading = false
    }

    fun openViewer(title: String, items: List<WallpaperItem>, startIndex: Int) {
        val item = items.getOrNull(startIndex) ?: return
        if ("漫画" in item.tags && item.pageUrls.isNotEmpty()) {
            // 漫画长图：无共享元素起点（竖屏长图模式本身不做飞行）
            openMediaViewer(
                Route.LyricBook(
                    title = item.title,
                    urlsJson = AppJson.gson.toJson(item.pageUrls),
                    verticalMode = true
                )
            )
            return
        }
        val url = item.resolveViewerUrl().takeIf { it.isNotBlank() } ?: return
        val detailFields = mutableMapOf<String, String>()
        if (item.title.isNotBlank()) detailFields["title"] = item.title
        if (item.author.isNotBlank()) detailFields["author"] = item.author
        if (item.date.orEmpty().isNotBlank()) detailFields["date"] = item.date.orEmpty()
        if (item.pid.isNotBlank()) detailFields["pid"] = item.pid
        if (item.tags.joinToString(separator = "、").isNotBlank()) detailFields["tag"] = item.tags.joinToString(separator = "、")
        if (item.source.orEmpty().isNotBlank()) detailFields["source"] = item.source.orEmpty()
        // 共享元素起点：从注册表查被点那张图的窗口矩形（图库各入口的缩略图都会上报）
        val src = viewerThumbRectFor(url)
        openMediaViewer(Route.LyricBook(
            title = item.title.ifBlank { item.author },
            urlsJson = AppJson.gson.toJson(listOf(url)),
            detailFieldsJson = AppJson.gson.toJson(detailFields),
            sourceLink = item.sourcelink,
        // 动态壁纸：把列表里那张预览图带过去 —— 打开/关闭的飞行都用它，
        // 播放器只在两端出现（中间才是"秒切视频"）。
        // ⚠️ 只有**真是图片**的才带：动态壁纸的 previewLink 往往就是 mp4 本身，
        // 把它当"预览图"去解码会一路失败 —— 打开时黑闪、关闭时抓不到帧，
        // 之前那两个毛病都是这么来的。视频地址交给 link，预览图宁可为空。
        posterUrl = item.imageUrl
            .orEmpty()
            .trim()
            .takeIf { it.isNotBlank() && !it.isLikelyVideoUrl() },
            srcLeft = src?.left ?: 0f,
            srcTop = src?.top ?: 0f,
            srcRight = src?.right ?: 0f,
            srcBottom = src?.bottom ?: 0f,
        ))
    }

    // 搜索浮层要盖在整页之上（含顶栏），所以最外层套一个 Box。
    Box(modifier = Modifier.fillMaxSize()) {
    MgContentPage(
        // 2026-11-14 起工具页那张卡改叫「相册」，子页面标题跟着统一（旧名"图库"不再出现在 UI 上）
        title = tr("相册", ja = "アルバム", en = "Gallery", hk = "相簿"),
        onBack = {
            onBack()
        },
        showLargeTitle = true,
        blurListState = homeListState,
        // 把本页背板交给 MgContentPage 挂载（顶栏 tab 与内容共用同一块）
        backdropOverride = if (advancedMaterialForTab) pageBackdrop else null,
        actions = {
            // 2026-12-02：与厦门页顶栏同规范 —— 玻璃图标集 + 28dp。
            // 原来是 `MgaideIcons.Search`（24dp 网格）画在默认 22dp，比左侧返回钮小一圈。
            // 同文件里 `extended.Search` 已占位（内容区还在用），玻璃那个走别名导入。
            MgGlassTopBarAction(
                icon = MgaideIcons.Search,
                contentDescription = tr("搜索", ja = "検索", en = "Search", hk = "搜尋"),
                iconSize = 28.dp,
            ) { isSearching = true }
        },
        // 搜索态顶栏退场（2026-12-02 与群聊推荐页/首页同一条：
        // 淡出 + 缩到 0.9 + 50px 模糊）
        topBarContentModifier = Modifier.glassSearchBarTransition(isSearching) {
            searchBarAlpha.value
        },
        // 搜索态内容区退场（上移 40dp + 同步淡出）
        contentTransitionModifier = Modifier.graphicsLayer {
            alpha = searchBarAlpha.value
            translationY = -40.dp.toPx() * searchContentShift
        },
        topBarBottomContent = {
            // 2026-11-23 工具页子页面 tab 统一换 miuix 玻璃 tab。
            // 原来是无轨道的 ToolTopTextTabs（LazyRow + 每项独立圆角胶囊、无外框）。
            // 这里用可滚动玻璃版：tabOptions = "主页" + 7 个壁纸分类 = 8 项，
            // miuix 的 GlassTabRow 是等分不滚动的，8 项会被挤成几个字宽，
            // 所以保留横向滚动（与原 ToolTopTextTabs 手感一致）。
            //
            // 2026-12-02 用户要求「优化相册页，顶部 tab 同步厦门页顶部 tab 的所有特性和规范」：
            // 与厦门页对齐三处（厦门页见 XiamenActivity 的 bottomContent）：
            //  ① 首项「主页」走 iconTabs 画成圆胶囊（厦门页是 MgaideIcons.Home），
            //     不再是一个带文字「主页」的普通胶囊；
            //  ② 点击给系统 Vibrator 的 EFFECT_TICK 震动（与厦门页、「我的」页胶囊 tab 同路）；
            //  ③ 首末边距都用顶栏常量 HorizontalPadding（12dp），
            //     让 tab 行左右边缘与顶栏返回钮 / 搜索钮对齐。
            MgGlassScrollableTabRow(
                tabs = tabOptions,
                // 第 0 项（主页）只画图标，宽度自然收成一个圆。
                iconTabs = listOf(MgaideIcons.Home),
                selectedIndex = selectedTabIndex,
                onSelect = { index ->
                    // 与厦门页同一路实现：系统 Vibrator 的 EFFECT_TICK，
                    // 比 Compose 的 HapticFeedbackType 更明确（后者在部分 ROM 上
                    // 会被映射成极轻的触碰反馈）。取不到马达时静默跳过。
                    @Suppress("DEPRECATION")
                    val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
                    vibrator?.vibrate(android.os.VibrationEffect.createPredefined(android.os.VibrationEffect.EFFECT_TICK))
                    selectedTabIndex = index
                    activeCategory = if (index == 0) {
                        null
                    } else {
                        categories.getOrNull(index - 1)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                // 2026-11-27 用户口径「首先你就不能把相册页的 tab 删掉直接把厦门页的复制过来吗」：
                // 照做 —— 与厦门页完全一致，显式传本页的 backdrop（第 715 行那块）。
                //
                // 之前用 usePageBackdrop = true 读 LocalSecondaryPageBackdrop 无效，
                // 因为那个 CompositionLocal 是在 Scaffold 的 **content lambda 内部** provide 的，
                // 而 tab 在 **topBar lambda** 里 —— 两者是兄弟，tab 读到的永远是 null。
                // 本页自己的 backdrop 在 Scaffold 之外创建，topBar 能直接访问。
                backdrop = if (advancedMaterialForTab) pageBackdrop else null,
                // 首末边距对齐顶栏返回钮 / 搜索钮（同厦门页）。
                contentPadding = PaddingValues(
                    start = GlassTopAppBarDefaults.HorizontalPadding,
                    end = GlassTopAppBarDefaults.HorizontalPadding,
                ),
            )
        }
    ) { paddingValues, nestedScroll ->
        // 挂上顶栏折叠的 nestedScroll 连接，让大标题随列表上滑收起
        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScroll)
        ) {
            if (isLoading && wallpaperItems.isEmpty()) {
                LoadingPulse(modifier = Modifier.fillMaxSize())
            } else if (activeCategory != null) {
                CategoryDetailContent(
                    paddingValues = paddingValues,
                    category = activeCategory!!,
                    items = wallpaperItems,
                    onScroll = {},
                    onItemClick = { list, index -> openViewer(activeCategory!!.title, list, index) }
                )
            } else if (wallpaperItems.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = tr("暂无内容", ja = "コンテンツがありません", en = "Nothing here", hk = "暫無內容"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                WallpaperHomeSectionsList(
                    paddingValues = paddingValues,
                    listState = homeListState,
                    items = wallpaperItems,
                    onSectionClick = { section ->
                        navController?.push(
                            Route.FanartSpecialSection(
                                sectionTitle = section.title
                            )
                        )
                    }
                )
            }
        }
    }

    // ── 整页玻璃搜索浮层（与群聊推荐页 / 首页同一套）──────────────────
    // 常驻组合、用 expanded 驱动：GlassSearchOverlay 靠 updateTransition(expanded)
    // 演进出场，只有先以 false 组合过、再切成 true 才会有「搜索框落下 + 取消钮滑入」。
    GlassSearchOverlay(
        expanded = isSearching,
        onDismissRequest = {
            isSearching = false
            searchQuery = ""
        },
        label = tr("输入图片标题、作者、日期", ja = "タイトル・作者・日付で検索", en = "Search title, author, date", hk = "輸入圖片標題、作者、日期"),
        query = searchQuery,
        onQueryChange = { searchQuery = it },
        modifier = Modifier.fillMaxSize(),
    ) {
        // 空查询不渲染列表（同群聊推荐页：浮层一打开只有搜索框，等用户输入）
        if (searchQuery.isBlank()) return@GlassSearchOverlay
        if (searchResults.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(top = 64.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("无结果", ja = "該当なし", en = "No results", hk = "無結果"),
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    fontSize = 14.sp,
                )
            }
            return@GlassSearchOverlay
        }
        val searchColumns = when {
            LocalConfiguration.current.screenWidthDp >= 1000 -> 5
            LocalConfiguration.current.screenWidthDp >= 840 -> 4
            LocalConfiguration.current.screenWidthDp >= 600 -> 3
            else -> 2
        }
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(searchColumns),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 120.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalItemSpacing = 14.dp,
            modifier = Modifier.fillMaxSize(),
        ) {
            items(count = searchResults.size, key = { index -> searchResults[index].id }) { index ->
                val item = searchResults[index]
                Box(modifier = playfulGridItemModifier(item.id)) {
                    WallpaperCard(
                        item = item,
                        showBadge = true,
                        onClick = { openViewer(tr("搜索结果", ja = "検索結果", en = "Search results", hk = "搜尋結果"), searchResults, index) },
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun WallpaperHomeSectionsList(
    paddingValues: PaddingValues,
    listState: LazyListState,
    items: List<WallpaperItem>,
    onSectionClick: (HomeSection) -> Unit
) {
    var animatedSectionTitles by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val configuration = LocalConfiguration.current
    val sectionColumns = remember(configuration.screenWidthDp) {
        if (configuration.screenWidthDp >= 600) 2 else 1
    }
    val gridState = rememberLazyGridState()

    val sections = remember(items) {
        val grouped = items.filter { it.type != null }.groupBy { it.type!! }
        val typeSections = grouped.map { (type, typeItems) ->
            val latestDate = typeItems.mapNotNull { it.date }.maxByOrNull { wallpaperDateSortKey(it) } ?: ""
            HomeSection(
                title = type,
                items = typeItems.take(5),
                totalCount = typeItems.size,
                latestDate = latestDate
            )
        }.sortedByDescending { wallpaperDateSortKey(it.latestDate) }

        val recentSection = HomeSection(
            title = "近期上新",
            items = items.take(15),
            totalCount = items.size.coerceAtMost(15),
            latestDate = items.firstOrNull()?.date ?: ""
        )

        listOf(recentSection) + typeSections
    }

    val contentPadding = remember(paddingValues) {
        PaddingValues(start = 20.dp, end = 20.dp, top = paddingValues.calculateTopPadding() + SecondaryPageContentTopPadding, bottom = 24.dp)
    }
    if (sectionColumns <= 1) {
        LazyColumn(
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(sections, key = { it.title }) { section ->
                val shouldAnimate = section.title !in animatedSectionTitles
                HomeHorizontalSection(
                    section = section,
                    shouldAnimate = shouldAnimate,
                    onAnimated = {
                        if (section.title !in animatedSectionTitles) {
                            animatedSectionTitles = animatedSectionTitles + section.title
                        }
                    },
                    onClick = { onSectionClick(section) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    } else {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(2),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(sections, key = { it.title }) { section ->
                val shouldAnimate = section.title !in animatedSectionTitles
                HomeHorizontalSection(
                    section = section,
                    shouldAnimate = shouldAnimate,
                    onAnimated = {
                        if (section.title !in animatedSectionTitles) {
                            animatedSectionTitles = animatedSectionTitles + section.title
                        }
                    },
                    onClick = { onSectionClick(section) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun CategoryDetailContent(
    paddingValues: PaddingValues,
    category: WallpaperCategory,
    items: List<WallpaperItem>,
    onScroll: (Int) -> Unit,
    onItemClick: (List<WallpaperItem>, Int) -> Unit
) {
    when (category) {
        WallpaperCategory.PORTRAIT -> StaticWallpapersContent(paddingValues = paddingValues, onScroll = onScroll, items = items, filter = 1, onItemClick = onItemClick)
        WallpaperCategory.LANDSCAPE -> StaticWallpapersContent(paddingValues = paddingValues, onScroll = onScroll, items = items, filter = 2, onItemClick = onItemClick)
        WallpaperCategory.WATCH -> StaticWallpapersContent(paddingValues = paddingValues, onScroll = onScroll, items = items, filter = 3, onItemClick = onItemClick)
        WallpaperCategory.LIVE -> LiveWallpapersContent(paddingValues = paddingValues, onScroll = onScroll, items = items, onItemClick = onItemClick)
        WallpaperCategory.COMICS -> ComicsContent(paddingValues = paddingValues, onScroll = onScroll, items = items, onItemClick = onItemClick)
        WallpaperCategory.EMOJI -> EmojiPacksContent(paddingValues = paddingValues, onScroll = onScroll, items = items, onItemClick = onItemClick)
        WallpaperCategory.UNCATEGORIZED -> UncategorizedContent(paddingValues = paddingValues, onScroll = onScroll, items = items, onItemClick = onItemClick)
    }
}

@Composable
private fun HomeHorizontalSection(
    section: HomeSection,
    shouldAnimate: Boolean,
    onAnimated: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = fanartSectionLabel(section.title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clickable { onClick() }
        ) {
            val configuration = LocalConfiguration.current
            val isPortrait = remember(configuration.screenWidthDp, configuration.screenHeightDp) {
                configuration.screenWidthDp < configuration.screenHeightDp
            }
            val displayCount = remember(maxWidth, section.items.size, isPortrait) {
                val size = section.items.size
                if (size <= 0) return@remember 0
                val target = when {
                    maxWidth >= 520.dp -> size.coerceAtMost(5)
                    maxWidth >= 360.dp -> size.coerceAtMost(4)
                    else -> size.coerceAtMost(3)
                }
                val minCount = if (isPortrait) 4 else 1
                target.coerceAtLeast(minCount).coerceAtLeast(1).coerceAtMost(size)
            }
            StackedWallpaperRow(
                items = section.items,
                totalCount = section.totalCount,
                shouldAnimate = shouldAnimate,
                onAnimated = onAnimated,
                displayCount = displayCount,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
internal fun WallpaperSpecialSectionScreen(
    title: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    var wallpaperItems by remember { mutableStateOf(cachedWallpaperCollectionItems) }
    var lastHash by remember { mutableIntStateOf(cachedWallpaperCollectionHash) }
    var isLoading by remember { mutableStateOf(false) }
    var showLoading by remember { mutableStateOf(false) }

    fun openViewer(items: List<WallpaperItem>, startIndex: Int) {
        val item = items.getOrNull(startIndex) ?: return
        if ("漫画" in item.tags && item.pageUrls.isNotEmpty()) {
            openMediaViewer(
                Route.LyricBook(
                    title = item.title,
                    urlsJson = AppJson.gson.toJson(item.pageUrls),
                    verticalMode = true
                )
            )
            return
        }
        val url = item.resolveViewerUrl().takeIf { it.isNotBlank() } ?: return
        val detailFields = mutableMapOf<String, String>()
        if (item.title.isNotBlank()) detailFields["title"] = item.title
        if (item.author.isNotBlank()) detailFields["author"] = item.author
        if (item.date.orEmpty().isNotBlank()) detailFields["date"] = item.date.orEmpty()
        if (item.pid.isNotBlank()) detailFields["pid"] = item.pid
        if (item.tags.joinToString(separator = "、").isNotBlank()) detailFields["tag"] = item.tags.joinToString(separator = "、")
        if (item.source.orEmpty().isNotBlank()) detailFields["source"] = item.source.orEmpty()
        // 共享元素起点：从注册表查被点那张卡的窗口矩形（图库各入口的缩略图都会上报）
        val src = viewerThumbRectFor(url)
        openMediaViewer(Route.LyricBook(
            title = item.title.ifBlank { item.author },
            urlsJson = AppJson.gson.toJson(listOf(url)),
            detailFieldsJson = AppJson.gson.toJson(detailFields),
            sourceLink = item.sourcelink,
        // 动态壁纸：把列表里那张预览图带过去 —— 打开/关闭的飞行都用它，
        // 播放器只在两端出现（中间才是"秒切视频"）。
        // ⚠️ 只有**真是图片**的才带：动态壁纸的 previewLink 往往就是 mp4 本身，
        // 把它当"预览图"去解码会一路失败 —— 打开时黑闪、关闭时抓不到帧，
        // 之前那两个毛病都是这么来的。视频地址交给 link，预览图宁可为空。
        posterUrl = item.imageUrl
            .orEmpty()
            .trim()
            .takeIf { it.isNotBlank() && !it.isLikelyVideoUrl() },
            srcLeft = src?.left ?: 0f,
            srcTop = src?.top ?: 0f,
            srcRight = src?.right ?: 0f,
            srcBottom = src?.bottom ?: 0f,
        ))
    }

    LaunchedEffect(Unit) {
        delay(360)
        isLoading = true
        val fetched = WallpaperRepository.fetchCollection()
        runCatching { cloudWallpaperListContentHash(fetched) }.onSuccess { newHash ->
            if (newHash != lastHash) {
                val freshItems =
                    fetched
                        .mapIndexed { index, item -> item.toWallpaperItem(fallbackIndex = index) }
                        .sortedByDescending { wallpaperDateSortKey(it.date) }
                // 合并会保留旧条目的位置，缓存里可能还是旧规则排出来的顺序，这里重排一次纠正
                val merged = mergeWallpaperItems(wallpaperItems, freshItems)
                    .sortedByDescending { wallpaperDateSortKey(it.date) }
                wallpaperItems = merged
                lastHash = newHash
                cachedWallpaperCollectionItems = merged
                cachedWallpaperCollectionHash = newHash
            }
        }.onFailure { }
        isLoading = false
    }

    LaunchedEffect(Unit) {
        delay(1100)
        showLoading = true
    }

    val sectionItems = remember(wallpaperItems, title) {
        if (title == "近期上新") {
            wallpaperItems.take(15)
        } else {
            wallpaperItems.filter { it.type == title }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        WallpaperSpecialSectionPage(
            title = fanartSectionLabel(title.ifBlank { "特辑" }),
            items = sectionItems,
            onBack = onBack,
            onItemClick = { list, index -> openViewer(list, index) }
        )

        if (showLoading && isLoading) {
            LoadingPulse(modifier = Modifier.fillMaxSize())
        }
    }
}

private fun Int.floorMod(other: Int): Int {
    if (other == 0) return 0
    val mod = this % other
    return if (mod < 0) mod + other else mod
}

@Composable
private fun WallpaperSpecialSectionPage(
    title: String,
    items: List<WallpaperItem>,
    onBack: () -> Unit,
    onItemClick: (List<WallpaperItem>, Int) -> Unit
) {
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val gridState = rememberLazyStaggeredGridState()
    val displayItems = remember(items) { items }
    val configuration = LocalConfiguration.current
    val gridColumns = remember(configuration.screenWidthDp) {
        when {
            configuration.screenWidthDp >= 1000 -> 5
            configuration.screenWidthDp >= 840 -> 4
            configuration.screenWidthDp >= 600 -> 3
            else -> 2
        }
    }

    val scope = rememberCoroutineScope()
    val topBarTapModifier = Modifier.pointerInput(Unit) {
        detectTapGestures(
            onTap = { },
            onDoubleTap = { scope.launch { gridState.animateScrollToItem(0) } }
        )
    }

    val backgroundColor = MiuixTheme.colorScheme.surface
    val advancedMaterial = com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled.current
    val backdrop = rememberLayerBackdrop(backgroundColor = backgroundColor)
    val blendAlpha = 0.7f
    val topBarColor = if (advancedMaterial) Color.Transparent else backgroundColor
    // 2026-11-23 换成 GlassTopAppBar 后需要滚动联动（原来是 SmallTopAppBar + null）。
    val scrollBehavior = top.yukonga.miuix.kmp.basic.MiuixScrollBehavior()
    val topAppBarColors = top.yukonga.miuix.kmp.blur.BlurDefaults.blurColors(
        blendColors = listOf(
            top.yukonga.miuix.kmp.blur.BlendColorEntry(backgroundColor.copy(alpha = blendAlpha), top.yukonga.miuix.kmp.blur.BlurBlendMode.SrcOver)
        ),
        brightness = 0f, contrast = 1f, saturation = 1.2f
    )

    CompositionLocalProvider(LocalIndication provides MiuixIndication(MiuixTheme.colorScheme.onBackground)) {
        Scaffold(
            containerColor = backgroundColor,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                // 2026-11-23 用户反馈「很多子页面右上角的那些按钮没有被改造」：
                // 这处自建 Scaffold 的 SmallTopAppBar 换成 GlassTopAppBar（玻璃返回钮 + band）。
                GlassTopAppBar(
                    title = fanartSectionLabel(title),
                    // 内容滚动判定（齐 miuix glass 指南 5.4）：双指双击回顶是程序化滚动。
                    isContentScrolled = com.sennagiapp.mgaide.ui.components.rememberIsContentScrolled(
                        gridState, scrollBehavior,
                    ),
                    largeTitle = fanartSectionLabel(title),
                    expandable = true,
                    backdrop = if (advancedMaterial) backdrop else null,
                    scrollBehavior = scrollBehavior,
                    progressiveBlur = advancedMaterial,
                    bandBrush = rememberGlassBandBrush(),
                    bandOverhang = GlassTopAppBarDefaults.BandOverhang,
                    defaultWindowInsetsPadding = false, // 关掉横向挖孔避让（横屏顶栏右移）
                    navigationIcon = {
                        GlassIconButton(
                            modifier = Modifier.then(topBarTapModifier),
                            onClick = { onBack() },
                        ) {
                            Icon(
                                imageVector = MgaideIcons.ChevronBackward,
                                contentDescription = tr("返回", ja = "戻る", en = "Back", hk = "返回"),
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    },
                )
            }
        ) { innerPadding ->
            val contentTopPad = innerPadding.calculateTopPadding() + SecondaryPageContentTopPadding
            val contentBottomPad = 12.dp + navBarPadding
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                    .zIndex(1f)
            ) {
                LazyVerticalStaggeredGrid(
                    state = gridState,
                    columns = StaggeredGridCells.Fixed(gridColumns),
                    contentPadding = PaddingValues(start = 20.dp, top = contentTopPad, end = 20.dp, bottom = contentBottomPad),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalItemSpacing = 14.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        // 2026-12-14 用户「相册页的首页那几个分类点进去的详情页，顶栏没有折叠态和渐进式淡化模糊」：
                        // 顶栏虽然配了 expandable + scrollBehavior + progressiveBlur，但滚动容器
                        // 没接 nestedScroll 连线，顶栏收不到滚动事件，大标题不折叠、模糊进度恒为 0。
                        // 与 AlbumDetailScreen 同款补上。
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .bounceOverscroll()
                ) {
                    items(count = displayItems.size, key = { index -> displayItems[index].id }) { index ->
                        val item = displayItems[index]
                        Box(modifier = playfulGridItemModifier(item.id)) {
                            WallpaperCard(item, onClick = { onItemClick(displayItems, index) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StackedWallpaperRow(
    items: List<WallpaperItem>,
    totalCount: Int,
    shouldAnimate: Boolean,
    onAnimated: () -> Unit,
    displayCount: Int = 4,
    modifier: Modifier = Modifier
) {
    val resolvedDisplayCount = displayCount.coerceAtMost(items.size).coerceAtLeast(1)
    val displayItems = items.take(resolvedDisplayCount)
    val showOverflow = totalCount > resolvedDisplayCount

    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }

    BoxWithConstraints(modifier = modifier) {
        val overlap = 40.dp
        val n = displayItems.size
        if (n == 0) return@BoxWithConstraints

        LaunchedEffect(shouldAnimate, n) {
            if (!shouldAnimate) return@LaunchedEffect
            val totalDelayMs = (n - 1) * 120L + 650L
            delay(totalDelayMs)
            onAnimated()
        }

        val maxAllowedCardWidth = (maxWidth + overlap * (n - 1)) / n
        val baseCardWidthByHeight = maxHeight * 0.7f
        val cardWidth = baseCardWidthByHeight.coerceAtMost(maxAllowedCardWidth)
        val cardHeight = (cardWidth / 0.7f).coerceAtMost(maxHeight)

        val stepX = cardWidth - overlap
        val groupWidth = cardWidth * n - overlap * (n - 1)
        val baseX = (maxWidth - groupWidth) / 2
        val baseY = (maxHeight - cardHeight) / 2

        displayItems.forEachIndexed { index, item ->
            val isLast = index == n - 1
            val isOverflow = isLast && showOverflow
            val zIndex = index.toFloat()

            // 摆正：不再给每张卡随机倾斜与纵向抖动（原为 Random ±8° / ±10）。
            // 横向滑入 + 淡入的入场动画保留，只是落位时不再歪着。
            val rotation = 0f
            val offsetY = 0f

            val translationXAnim = if (shouldAnimate) remember(item.id, screenWidthPx) { Animatable(screenWidthPx) } else null
            // 入场只做「横向滑入 + 淡入」：不再从 30° 旋转转正（会显得歪）
            val rotationAnim = if (shouldAnimate) remember(item.id) { Animatable(0f) } else null
            val alphaAnim = if (shouldAnimate) remember(item.id) { Animatable(0f) } else null

            if (shouldAnimate) {
                LaunchedEffect(item.id) {
                    delay(index * 120L)

                    launch {
                        translationXAnim?.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(
                                durationMillis = 600,
                                easing = FastOutSlowInEasing
                            )
                        )
                    }
                    launch {
                        rotationAnim?.animateTo(
                            targetValue = rotation,
                            animationSpec = tween(
                                durationMillis = 600,
                                easing = FastOutSlowInEasing
                            )
                        )
                    }
                    launch {
                        alphaAnim?.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 400)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .offset(x = baseX + stepX * index, y = baseY)
                    .size(width = cardWidth, height = cardHeight)
                    .zIndex(zIndex)
                    .graphicsLayer {
                        rotationZ = rotationAnim?.value ?: rotation
                        translationY = offsetY
                        translationX = translationXAnim?.value ?: 0f
                        alpha = alphaAnim?.value ?: 1f
                    }
            ) {
                StackedWallpaperCard(
                    item = item,
                    isOverflow = isOverflow,
                    overflowCount = if (isOverflow) totalCount - (resolvedDisplayCount - 1) else 0
                )
            }
        }
    }
}

@Composable
fun StackedWallpaperCard(
    item: WallpaperItem,
    isOverflow: Boolean,
    overflowCount: Int,
    modifier: Modifier = Modifier.fillMaxSize()
) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 12.dp,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Image Background
            if (!item.imageUrl.isNullOrBlank()) {
                val imageModifier = Modifier
                    .fillMaxSize()
                    .let {
                        if (isOverflow && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                            it.blur(10.dp)
                        } else {
                            it
                        }
                    }
                AsyncImage(
                    model = item.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = imageModifier
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(item.color)
                )
            }

            // Overlay for overflow or just better contrast
            if (isOverflow) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+$overflowCount",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (item.isLive) {
                ShimmerOverlay(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(12.dp)),
                    highlightAlpha = 0.12f
                )
                Icon(
                    imageVector = Icons.Rounded.PlayCircle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(24.dp)
                )
            }
        }
    }
}

@Composable
fun EmojiPacksContent(paddingValues: PaddingValues, onScroll: (Int) -> Unit, items: List<WallpaperItem>, onItemClick: (List<WallpaperItem>, Int) -> Unit) {
    val gridState = rememberLazyStaggeredGridState()
    val scrollBehavior = MiuixScrollBehavior()
    LaunchedEffect(gridState.firstVisibleItemIndex) { onScroll(gridState.firstVisibleItemIndex) }
    val configuration = LocalConfiguration.current
    val gridColumns = remember(configuration.screenWidthDp) {
        when {
            configuration.screenWidthDp >= 1000 -> 7
            configuration.screenWidthDp >= 840 -> 6
            configuration.screenWidthDp >= 600 -> 5
            else -> 3
        }
    }

    val displayItems = remember(items) {
        items.filter { "表情包" in it.tags }
    }

    val topPad = paddingValues.calculateTopPadding() + SecondaryPageContentTopPadding
    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalStaggeredGrid(
            state = gridState,
            columns = StaggeredGridCells.Fixed(gridColumns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, top = topPad, end = 20.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalItemSpacing = 14.dp
        ) {
            items(count = displayItems.size, key = { index -> displayItems[index].id }) { index ->
                val item = displayItems[index]
                Box(modifier = playfulGridItemModifier(item.id)) {
                    WallpaperCard(item, showBadge = false, onClick = { onItemClick(displayItems, index) })
                }
            }
        }
    }
}

@Composable
fun UncategorizedContent(paddingValues: PaddingValues, onScroll: (Int) -> Unit, items: List<WallpaperItem>, onItemClick: (List<WallpaperItem>, Int) -> Unit) {
    val gridState = rememberLazyStaggeredGridState()
    val scrollBehavior = MiuixScrollBehavior()
    LaunchedEffect(gridState.firstVisibleItemIndex) { onScroll(gridState.firstVisibleItemIndex) }
    val configuration = LocalConfiguration.current
    val gridColumns = remember(configuration.screenWidthDp) {
        when {
            configuration.screenWidthDp >= 1000 -> 5
            configuration.screenWidthDp >= 840 -> 4
            configuration.screenWidthDp >= 600 -> 3
            else -> 2
        }
    }

    val displayItems = remember(items) {
        items.filter {
            !it.isLive &&
                "漫画" !in it.tags &&
                "表情包" !in it.tags
        }
    }

    val topPad = paddingValues.calculateTopPadding() + SecondaryPageContentTopPadding
    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalStaggeredGrid(
            state = gridState,
            columns = StaggeredGridCells.Fixed(gridColumns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, top = topPad, end = 20.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalItemSpacing = 14.dp
        ) {
            items(count = displayItems.size, key = { index -> displayItems[index].id }) { index ->
                val item = displayItems[index]
                Box(modifier = playfulGridItemModifier(item.id)) {
                    WallpaperCard(item, showBadge = false, onClick = { onItemClick(displayItems, index) })
                }
            }
        }
    }
}

private data class HomeSection(
    /**
     * 分组名。**保留中文原值**：它同时是 LazyList 的 key、以及点进特辑页时传下去的路由参数，
     * 特辑页里 `if (title == "近期上新")` 也靠它判断。渲染时经 [fanartSectionLabel] 现取译文。
     */
    val title: String,
    val items: List<WallpaperItem>,
    val totalCount: Int = 0,
    val latestDate: String = ""
)

/**
 * 相册分组名 → 显示文案。
 *
 * 分组名一部分是本地造的（「近期上新」「特辑」），一部分直接来自云端条目的 `type` 字段
 * （「漫画」「表情包」「竖屏精选」…），后者本身就是数据值，不能改。所以只在渲染处转一道，
 * 认不出的原样返回。
 */
private fun fanartSectionLabel(key: String): String = when (key) {
    "近期上新" -> tr("近期上新", ja = "新着", en = "New arrivals", hk = "近期上新")
    "特辑" -> tr("特辑", ja = "特集", en = "Collection", hk = "特輯")
    "竖屏精选" -> tr("竖屏精选", ja = "縦画面特集", en = "Portrait picks", hk = "豎屏精選")
    "横屏精选" -> tr("横屏精选", ja = "横画面特集", en = "Landscape picks", hk = "橫屏精選")
    "手表精选" -> tr("手表精选", ja = "ウォッチ特集", en = "Watch picks", hk = "手錶精選")
    "动态壁纸" -> tr("动态壁纸", ja = "ライブ壁紙", en = "Live wallpaper", hk = "動態壁紙")
    "漫画" -> tr("漫画", ja = "漫画", en = "Comics", hk = "漫畫")
    "表情包" -> tr("表情包", ja = "スタンプ", en = "Stickers", hk = "表情包")
    "默认" -> tr("默认", ja = "デフォルト", en = "Default", hk = "預設")
    "常规" -> tr("常规", ja = "通常", en = "All", hk = "常規")
    else -> key
}

@Composable
private fun LoadingPulse(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition()
    val t by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        )
    )

    val baseColor = MaterialTheme.colorScheme.onSurfaceVariant
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            val shifts = listOf(0f, 0.22f, 0.44f)
            shifts.forEach { shift ->
                val phase = ((t + shift) % 1f) * (2f * PI).toFloat()
                val wave = (sin(phase) + 1f) * 0.5f
                val alpha = 0.25f + 0.75f * wave
                val scale = 0.75f + 0.35f * wave
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .scale(scale)
                        .background(baseColor.copy(alpha = alpha), shape = androidx.compose.foundation.shape.CircleShape)
                )
            }
        }
    }
}

@Composable
private fun ShimmerOverlay(
    modifier: Modifier = Modifier,
    highlightAlpha: Float = 0.22f
) {
    BoxWithConstraints(modifier = modifier) {
        val density = LocalDensity.current
        val widthPx = with(density) { maxWidth.toPx() }
        val heightPx = with(density) { maxHeight.toPx() }
        if (widthPx <= 0f || heightPx <= 0f) return@BoxWithConstraints

        val transition = rememberInfiniteTransition()
        val x by transition.animateFloat(
            initialValue = -widthPx * 2f,
            targetValue = widthPx * 2f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            )
        )

        val bandWidth = widthPx * 0.60f
        val brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = highlightAlpha),
                Color.Transparent
            ),
            start = Offset(x, 0f),
            end = Offset(x + bandWidth, heightPx)
        )

        Box(modifier = Modifier.matchParentSize().background(brush))
    }
}

@Composable
private fun SkeletonShimmer(
    modifier: Modifier = Modifier,
    shape: Shape
) {
    Box(
        modifier = modifier
            .clip(shape)
            .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.75f))
    ) {
        ShimmerOverlay(modifier = Modifier.matchParentSize(), highlightAlpha = 0.25f)
    }
}

/**
 * 曲库卡片的随机倾斜角（度）。
 *
 * 曾经是"每张卡随机 ±6° 歪着摆"的 playful 效果，现按需求**取消倾斜**、统一摆正，
 * 固定返回 0。保留成函数是因为共享元素上报也读它（单一真源）：
 * 两处必须一致，否则飞行起点会与卡片视觉角度对不上。
 */
internal fun playfulItemRotation(id: Int): Float = 0f

/**
 * 曲库卡片的位置微扰 modifier。
 *
 * 原来会给每张卡随机 ±6° 旋转 + ±6dp 位移，做出"随手摆放"的观感；
 * 现在统一摆正：不再旋转、不再位移（返回 [`Modifier`] 空实现）。
 *
 * ⚠️ 保留函数名与签名（7 处调用点无需改动）。若日后恢复随机摆放，
 * 记得同步 [playfulItemRotation]，否则从卡片点进媒体查看器时共享元素起点会算错角度。
 */
@Composable
internal fun playfulGridItemModifier(id: Int): Modifier = Modifier

@Composable
fun StaticWallpapersContent(
    paddingValues: PaddingValues,
    onScroll: (Int) -> Unit,
    items: List<WallpaperItem>,
    filter: Int? = null,
    onItemClick: (List<WallpaperItem>, Int) -> Unit
) {
    val subTabs = listOf("常规", "竖屏精选", "横屏精选", "手表精选")
    var internalSelectedSubTab by remember { mutableIntStateOf(0) }
    val selectedSubTab = filter ?: internalSelectedSubTab
    val gridState = rememberLazyStaggeredGridState()
    val scrollBehavior = MiuixScrollBehavior()
    val configuration = LocalConfiguration.current
    val gridColumns = remember(configuration.screenWidthDp) {
        when {
            configuration.screenWidthDp >= 1000 -> 5
            configuration.screenWidthDp >= 840 -> 4
            configuration.screenWidthDp >= 600 -> 3
            else -> 2
        }
    }

    LaunchedEffect(gridState.firstVisibleItemIndex) {
        onScroll(gridState.firstVisibleItemIndex)
    }

    val displayItems = remember(selectedSubTab, items) {
        val base = items.filter { !it.isLive }
        when (selectedSubTab) {
            1 -> base.filter { "竖屏精选" in it.tags }
            2 -> base.filter { "横屏精选" in it.tags }
            3 -> base.filter { "手表精选" in it.tags }
            else -> base
        }
    }

    val topPad = paddingValues.calculateTopPadding()
    Column(modifier = Modifier
        .fillMaxSize()
        .padding(top = topPad)) {
        // Sub-tabs
        if (filter == null) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(subTabs.size) { index ->
                    FilterChip(
                        selected = selectedSubTab == index,
                        onClick = { internalSelectedSubTab = index },
                        label = { Text(fanartSectionLabel(subTabs[index])) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        shape = RoundedCornerShape(16.dp)
                    )
                }
            }
        }

        val gridTopPadding = SecondaryPageContentTopPadding
        Box(modifier = Modifier.fillMaxSize()) {
            LazyVerticalStaggeredGrid(
                state = gridState,
                columns = StaggeredGridCells.Fixed(gridColumns),
                modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = PaddingValues(start = 20.dp, top = gridTopPadding, end = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalItemSpacing = 14.dp
            ) {
                items(count = displayItems.size, key = { index -> displayItems[index].id }) { index ->
                    val item = displayItems[index]
                    Box(modifier = playfulGridItemModifier(item.id)) {
                        WallpaperCard(item, onClick = { onItemClick(displayItems, index) })
                    }
                }
            }
        }
    }
}

@Composable
fun LiveWallpapersContent(paddingValues: PaddingValues, onScroll: (Int) -> Unit, items: List<WallpaperItem>, onItemClick: (List<WallpaperItem>, Int) -> Unit) {
    val gridState = rememberLazyStaggeredGridState()
    val scrollBehavior = MiuixScrollBehavior()
    LaunchedEffect(gridState.firstVisibleItemIndex) { onScroll(gridState.firstVisibleItemIndex) }
    val configuration = LocalConfiguration.current
    val gridColumns = remember(configuration.screenWidthDp) {
        when {
            configuration.screenWidthDp >= 1000 -> 5
            configuration.screenWidthDp >= 840 -> 4
            configuration.screenWidthDp >= 600 -> 3
            else -> 2
        }
    }

    val displayItems = remember(items) {
        items.filter { it.isLive || "动态壁纸" in it.tags }
    }

    val topPad = paddingValues.calculateTopPadding() + SecondaryPageContentTopPadding
    Column {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            LazyVerticalStaggeredGrid(
                state = gridState,
                columns = StaggeredGridCells.Fixed(gridColumns),
                contentPadding = PaddingValues(start = 20.dp, top = topPad, end = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalItemSpacing = 14.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                items(count = displayItems.size, key = { index -> displayItems[index].id }) { index ->
                    val item = displayItems[index]
                    Box(modifier = playfulGridItemModifier(item.id)) {
                        WallpaperCard(item, onClick = { onItemClick(displayItems, index) })
                    }
                }
            }
        }
    }
}

@Composable
fun ComicsContent(paddingValues: PaddingValues, onScroll: (Int) -> Unit, items: List<WallpaperItem>, onItemClick: (List<WallpaperItem>, Int) -> Unit) {
    val gridState = rememberLazyStaggeredGridState()
    val scrollBehavior = MiuixScrollBehavior()
    LaunchedEffect(gridState.firstVisibleItemIndex) { onScroll(gridState.firstVisibleItemIndex) }
    val configuration = LocalConfiguration.current
    val gridColumns = remember(configuration.screenWidthDp) {
        when {
            configuration.screenWidthDp >= 1000 -> 5
            configuration.screenWidthDp >= 840 -> 4
            configuration.screenWidthDp >= 600 -> 3
            else -> 2
        }
    }

    val displayItems = remember(items) {
        items.filter { "漫画" in it.tags }
    }

    val topPad = paddingValues.calculateTopPadding() + SecondaryPageContentTopPadding
    Column {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
        ) {
            LazyVerticalStaggeredGrid(
                state = gridState,
                columns = StaggeredGridCells.Fixed(gridColumns),
                contentPadding = PaddingValues(start = 20.dp, top = topPad, end = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalItemSpacing = 14.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                items(count = displayItems.size, key = { index -> displayItems[index].id }) { index ->
                    val item = displayItems[index]
                    Box(modifier = playfulGridItemModifier(item.id)) {
                        WallpaperCard(item, showBadge = false, onClick = { onItemClick(displayItems, index) })
                    }
                }
            }
        }
    }
}

data class WallpaperItem(
    val id: Int,
    val pid: String,
    val title: String,
    val author: String,
    val source: String? = null,
    val previewLink: String? = null,
    val link: String? = null,
    val pageUrls: List<String> = emptyList(),
    val color: Color,
    val aspectRatio: Float,
    val isLive: Boolean = false,
    val imageUrl: String? = null,
    val orientation: WallpaperOrientation = WallpaperOrientation.UNKNOWN,
    val tags: List<String> = emptyList(),
    val type: String? = null,
    val date: String? = null,
    val sourcelink: String? = null
)

private val wallpaperAspectRatioCache = mutableStateMapOf<Int, Float>()

@Composable
fun WallpaperCard(item: WallpaperItem, showBadge: Boolean = true, onClick: (() -> Unit)? = null) {
    val cardShape = RoundedCornerShape(12.dp)
    var imageAspectRatio by remember(item.id) {
        mutableFloatStateOf(wallpaperAspectRatioCache[item.id] ?: item.aspectRatio)
    }

    val content: @Composable () -> Unit = {
        Box(modifier = Modifier.fillMaxWidth()) {
            val resolvedAspectRatio = remember(item.id, imageAspectRatio) {
                imageAspectRatio.takeIf { it.isFinite() && it > 0f } ?: 0.7f
            }

            val contentModifier = Modifier
                .fillMaxWidth()
                .aspectRatio(resolvedAspectRatio)
                .clip(cardShape)

            if (!item.imageUrl.isNullOrBlank()) {
                Box(modifier = contentModifier) {
                    // 上报窗口坐标 + 旋转角：曲库卡片是"歪着"显示的（playfulGridItemModifier
                    // 曾经给每张卡随机 ±6° rotationZ，现已统一摆正），只上报布局矩形会让飞行起点是正的、
                    // 与斜着的卡片对不上。角度必须一起报，起飞时由查看器渐变回 0。
                    val viewerUrl = remember(item.id) { item.resolveViewerUrl() }
                    val viewerRotation = remember(item.id) { playfulItemRotation(item.id) }
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            // 带上图片比例：卡片是 Crop 显示的方形/固定框，图可能更瘦长，
                            // 登记"内容真正占用的矩形"后，打开/关闭的落点才和视觉一致
                            .viewerThumbRect(
                                viewerUrl,
                                viewerRotation,
                                cornerRadius = 12.dp,
                                aspectRatio = imageAspectRatio,
                            )
                    ) {
                    SubcomposeAsyncImage(
                        model = item.imageUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    ) {
                        if (painter.state is AsyncImagePainter.State.Success) {
                            val intrinsicSize = painter.intrinsicSize
                            if (intrinsicSize.width > 0f && intrinsicSize.height > 0f) {
                                val ratio = intrinsicSize.width / intrinsicSize.height
                                if (ratio.isFinite() && ratio > 0f && kotlin.math.abs(ratio - imageAspectRatio) > 0.01f) {
                                    SideEffect {
                                        imageAspectRatio = ratio
                                        wallpaperAspectRatioCache[item.id] = ratio
                                    }
                                }
                            }
                            SubcomposeAsyncImageContent(
                                modifier = Modifier.matchParentSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            SkeletonShimmer(modifier = Modifier.matchParentSize(), shape = cardShape)
                        }
                    }
                    }   // ← rememberViewerThumbRect 的 Box
                    if (item.isLive && showBadge) {
                        ShimmerOverlay(modifier = Modifier.matchParentSize(), highlightAlpha = 0.14f)
                    }
                }
            } else {
                Box(modifier = contentModifier.background(item.color)) {
                    if (item.isLive && showBadge) {
                        ShimmerOverlay(modifier = Modifier.matchParentSize(), highlightAlpha = 0.14f)
                    }
                }
            }
            
            if (item.isLive && showBadge) {
                Box(
                    modifier = Modifier.matchParentSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        
                        imageVector = Icons.Rounded.PlayCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(32.dp)
                            .graphicsLayer {
                                shadowElevation = 8.dp.toPx()
                                shape = androidx.compose.foundation.shape.CircleShape
                                clip = false
                            }
                    )
                }
            }
        }
    }
    if (onClick != null) {
        Card(
            onClick = onClick,
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
            cornerRadius = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { content() }
    } else {
        Card(
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
            cornerRadius = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { content() }
    }
}

enum class WallpaperOrientation {
    PORTRAIT,
    LANDSCAPE,
    WATCH,
    UNKNOWN
}

internal fun CloudWallpaperItem.toWallpaperItem(fallbackIndex: Int): WallpaperItem {
    val rawTitle = title.orEmpty()
    val rawPid = pid.orEmpty()
    val rawAuthor = author.orEmpty()
    val baseTags = (tag ?: "").split("[,，]".toRegex()).map { it.trim() }.filter { it.isNotBlank() }
    val normalizedType = type?.trim().orEmpty()
    val tags = if (normalizedType.isNotBlank() && normalizedType !in baseTags) baseTags + normalizedType else baseTags
    val links = linkList()
    val primaryLink = primaryLink()
    val isLive = "动态壁纸" in tags || "动态" in tags || (primaryLink?.endsWith(".mp4", ignoreCase = true) == true)

    val orientation = when {
        "手表精选" in tags || "手表" in tags || rawTitle.contains("手表") -> WallpaperOrientation.WATCH
        "横屏精选" in tags || "横屏" in tags || rawTitle.contains("横屏") -> WallpaperOrientation.LANDSCAPE
        "竖屏精选" in tags || "竖屏" in tags || rawTitle.contains("竖屏") -> WallpaperOrientation.PORTRAIT
        else -> WallpaperOrientation.UNKNOWN
    }

    // Default aspect ratios if we can't determine from image
    val aspectRatio = when (orientation) {
        WallpaperOrientation.PORTRAIT -> 0.6f
        WallpaperOrientation.LANDSCAPE -> 1.5f
        WallpaperOrientation.WATCH -> 1.0f
        WallpaperOrientation.UNKNOWN -> 0.7f
    }

    val numericId = rawPid.removePrefix("p").toIntOrNull()
    val stableId = numericId ?: (previewLink ?: primaryLink ?: rawTitle).hashCode().let { if (it == Int.MIN_VALUE) fallbackIndex else kotlin.math.abs(it) }
    val stableSeed = (previewLink ?: primaryLink ?: rawPid).hashCode()
    val r = ((stableSeed shr 16) and 0xFF)
    val g = ((stableSeed shr 8) and 0xFF)
    val b = (stableSeed and 0xFF)
    val color = Color((0xFF shl 24) or (r shl 16) or (g shl 8) or b)

    return WallpaperItem(
        id = stableId,
        pid = rawPid,
        title = rawTitle.ifBlank { tr("无描述", ja = "説明なし", en = "No description", hk = "無描述") },
        author = rawAuthor.ifBlank { tr("未知", ja = "不明", en = "Unknown", hk = "未知") },
        source = source,
        previewLink = previewLink,
        link = primaryLink,
        pageUrls = if ("漫画" in tags) links else emptyList(),
        color = color,
        aspectRatio = aspectRatio,
        isLive = isLive,
        orientation = orientation,
        tags = tags,
        type = normalizedType.takeIf { it.isNotBlank() },
        date = date?.takeIf { it.isNotBlank() },
        imageUrl = previewLink ?: primaryLink,
        sourcelink = sourcelink?.trim('`')?.trim()?.takeIf { it.isNotBlank() }
    )
}

/** URL 看起来是不是视频（扩展名判断；查询串之类先剥掉） */
internal fun String.isLikelyVideoUrl(): Boolean {
    val path = substringBefore('?').substringBefore('#').lowercase()
    return path.endsWith(".mp4") || path.endsWith(".webm") || path.endsWith(".mov") ||
        path.endsWith(".m4v") || path.endsWith(".mkv")
}

internal fun WallpaperItem.resolveViewerUrl(): String {    val link = this.link.orEmpty().trim()
    val preview = this.previewLink.orEmpty().trim()
    return when {
        link.isNotBlank() -> link
        preview.isNotBlank() -> preview
        this.imageUrl.orEmpty().trim().isNotBlank() -> this.imageUrl.orEmpty().trim()
        else -> ""
    }
}
