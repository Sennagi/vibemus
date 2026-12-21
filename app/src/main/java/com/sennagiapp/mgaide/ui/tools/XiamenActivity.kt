package com.sennagiapp.mgaide.ui.tools

import com.sennagiapp.mgaide.data.xiamen.buildXiamenStoreIndex
import com.sennagiapp.mgaide.data.xiamen.cache
import com.sennagiapp.mgaide.data.xiamen.resolveDish
import com.sennagiapp.mgaide.MGAideApplication
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled

import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollConfiguration
import top.yukonga.miuix.kmp.utils.MiuixIndication
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhoneAndroid
import com.sennagiapp.mgaide.ui.theme.MgaideIcons



import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Store
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons

import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.*
import com.sennagiapp.mgaide.ui.components.MgGlassScrollableTabRow
import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator
import com.sennagiapp.mgaide.ui.components.rememberGlassBandBrush
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.ui.home.HomeSkeleton
import com.sennagiapp.mgaide.ui.components.SecondaryPageContentTopPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHeight
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconButtonSize
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconSize
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarTitleFontSize
import com.sennagiapp.mgaide.ui.components.FlatTabs
import com.sennagiapp.mgaide.ui.components.XiamenDishCard
import com.sennagiapp.mgaide.ui.home.TemplateActionSheet
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.ui.theme.resolveAppBackgroundArgb
import com.sennagiapp.mgaide.ui.i18n.tr
import java.io.ByteArrayInputStream
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

import com.sennagiapp.mgaide.data.model.DishItem
import com.sennagiapp.mgaide.data.model.SnackItem
import com.sennagiapp.mgaide.data.model.PriceItem
import com.sennagiapp.mgaide.data.model.NavLink
import com.sennagiapp.mgaide.data.model.XiamenMarkedStore
import com.sennagiapp.mgaide.ui.home.LocalTemplateActionSheetDismiss
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun XiamenScreen(
    onBack: () -> Unit,
    containerColor: Color = Color.Unspecified
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val musicViewModel = MGAideApplication.instance.sharedMusicViewModel
    val lifecycleOwner = LocalLifecycleOwner.current
    val listState = rememberLazyListState()
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedCategoryTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedCategoryIsSnack by rememberSaveable { mutableStateOf(false) }
    var cloudReloadToken by rememberSaveable { mutableLongStateOf(readXiamenCloudReloadToken(context)) }
    // 「在导航上查看」弹窗（2026-12-02）：状态与渲染都在页面级。
    // 弹窗不能挂进 LazyColumn 的 item —— NexioUI 的连底弹窗是普通组合节点、
    // 没有独立 Window，放进列表项会被视口裁剪（表现为「弹窗没显示出来」）。
    var navSheetLinks by remember { mutableStateOf<List<HanserPickLink>>(emptyList()) }
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    DisposableEffect(lifecycleOwner, context, cloudReloadToken) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val latestToken = readXiamenCloudReloadToken(context)
                if (latestToken != cloudReloadToken) {
                    cloudReloadToken = latestToken
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) {
        musicViewModel.syncEvents.collect { msg ->
            val m = msg.trim()
            if (
                m.contains("同步成功") || m.contains("已是最新") ||
                m.contains("同步完成") || m.contains("已同步") || m.contains("恢复成功")
            ) {
                musicViewModel.reloadXiamenMarks()
            }
        }
    }
    val departureUiState by produceState<DepartureUiState>(
        initialValue = DepartureUiState.Loading,
        key1 = cloudReloadToken
    ) {
        value = runCatching {
            val categoriesRaw = httpGetText(context, XIAMEN_CATEGORIES_URL)
            val snacksRaw = httpGetText(context, XIAMEN_SNACKS_URL)
            val dishesRaw = httpGetText(context, XIAMEN_DISHES_URL)

            val categories = parseStringListFromJson(raw = categoriesRaw, key = "categories")
            val dishes = parseDishesFromJson(dishesRaw)
            val snacks = parseSnacksFromJson(raw = snacksRaw, dishes = dishes)

            DepartureUiState.Ready(
                categories = categories,
                snacks = snacks,
                dishes = dishes
            )
        }.getOrElse { DepartureUiState.Error(it) }
    }
    val hanserPickUiState by produceState<HanserPickUiState>(
        initialValue = HanserPickUiState.Loading,
        key1 = cloudReloadToken
    ) {
        value = runCatching {
            val raw = httpGetText(context, HANSER_PICK_URL)
            val links = parseHanserPickLinks(raw)
            val original = links.firstOrNull { it.title.trim() == "Hanser原文" }
            val navLinks = links.filterNot { it == original }
            HanserPickUiState.Ready(
                original = original,
                navLinks = navLinks
            )
        }.getOrElse { HanserPickUiState.Error(it) }
    }
    val maoRecommendationUiState by produceState<MaoRecommendationUiState>(
        initialValue = MaoRecommendationUiState.Loading,
        key1 = cloudReloadToken
    ) {
        value = runCatching {
            val raw = httpGetText(context, MAO_RECOMMENDATION_URL)
            val dishes = parseDishesFromJson(raw)
            MaoRecommendationUiState.Ready(dishes = dishes)
        }.getOrElse { MaoRecommendationUiState.Error(it) }
    }

    // tab 名只用于渲染（索引与字符串无关），可以翻。
    val tabs = remember {
        listOf(
            tr("主页", ja = "ホーム", en = "Home", hk = "主頁"),
            tr("憨推", ja = "ハン推し", en = "Hanser picks", hk = "憨推"),
            tr("毛推", ja = "マオ推し", en = "Mao picks", hk = "毛推"),
            tr("鼓浪屿", ja = "コロンス島", en = "Gulangyu", hk = "鼓浪嶼"),
            tr("圣地巡游", ja = "聖地巡礼", en = "Location tour", hk = "聖地巡遊"),
        )
    }
    val safeTabIndex = tabIndex.coerceIn(0, tabs.lastIndex)
    LaunchedEffect(safeTabIndex) {
        if (tabIndex != safeTabIndex) tabIndex = safeTabIndex
    }
    val isDepartureDetail =
        safeTabIndex == 1 && selectedCategoryTitle != null && departureUiState is DepartureUiState.Ready
    val resolvedContainerColor = if (containerColor == Color.Unspecified) {
        MiuixTheme.colorScheme.surface
    } else {
        containerColor
    }
    val scrollBehavior = MiuixScrollBehavior()
    val scope = rememberCoroutineScope()

    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    val backgroundColor = MiuixTheme.colorScheme.surface
    // 页面采样背板：顶栏（GlassTopAppBar）与内容区的玻璃都从这块取。
    // 必须先 drawRect 铺页面底色再 drawContent —— 只 drawContent 的话，
    // 列表还没铺满时玻璃会采到窗口底色的透明区域。
    val backdrop = rememberLayerBackdrop(backgroundColor = backgroundColor)

    Scaffold(
        containerColor = resolvedContainerColor,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            XiamenActivityTopBar(
                title = selectedCategoryTitle?.let { xiamenCategoryLabel(it) }
                    ?: tr("厦门", ja = "アモイ", en = "Xiamen", hk = "廈門"),
                onBack = {
                    if (selectedCategoryTitle != null) {
                        selectedCategoryTitle = null
                        selectedCategoryIsSnack = false
                    } else {
                        onBack()
                    }
                },
                showTabs = selectedCategoryTitle == null,
                tabOptions = tabs,
                selectedTabIndex = safeTabIndex,
                onTabSelected = {
                    tabIndex = it
                    selectedCategoryTitle = null
                    selectedCategoryIsSnack = false
                },
                scrollBehavior = scrollBehavior,
                onTopBarDoubleTap = { scope.launch { listState.animateScrollToItem(0) } },
                backdrop = backdrop,
                blurActive = advancedMaterial,
                actions = {
                    // 设置钮也走玻璃胶囊：顶栏换成 GlassTopAppBar 后，
                    // 右侧若还是裸 IconButton 会与左侧玻璃返回钮不是一套材质。
                    //
                    // 2026-12-02 用户要求「右上角的按钮图标素材大小太小了，看看 miuix 的 glass
                    // 类顶栏控件是怎么规范大小的」：
                    // 原来用的是 `MgaideIcons.Settings`（basic 扩展图标集，24dp 网格）画在 22dp 方框里。
                    // 两处不合规范：
                    //  ① 图标集不对 —— miuix glass 顶栏的规范是同族配同族：玻璃钮配**玻璃图标集**
                    //     （`MgaideIcons.Glass.*`），与左侧返回钮的 ChevronBackward 同源；
                    //  ② 尺寸不对 —— 玻璃图标集按 **28dp** 绘制（GlassIconButton 官方 demo 与参考项目
                    //     一致），24dp 网格图标缩到 22dp 会显小显钝。左侧返回钮一直就是 28dp，
                    //     右侧却 22dp，两边不等大正是「太小」的观感来源。
                    // 现在换成 `MgaideIcons.SettingsOutline` + 28dp，与返回钮等大、同族。
                    GlassIconButton(
                        onClick = { navController?.push(Route.XiamenSettings) },
                    ) {
                        Icon(
                            imageVector = MgaideIcons.SettingsOutline,
                            contentDescription = tr("厦门设置", ja = "アモイ設定", en = "Xiamen settings", hk = "廈門設定"),
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        val topBarHeight = innerPadding.calculateTopPadding()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                .overScrollVertical()
                .scrollEndHaptic()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .zIndex(1f)
        ) {
            if (isDepartureDetail) {
                BackHandler {
                    selectedCategoryTitle = null
                    selectedCategoryIsSnack = false
                }
            }

            if (isDepartureDetail) {
                DepartureCategoryDetailContent(
                    uiState = departureUiState as DepartureUiState.Ready,
                    categoryTitle = selectedCategoryTitle.orEmpty(),
                    isSnackCategory = selectedCategoryIsSnack,
                    navBarPadding = navBarPadding,
                    topBarHeight = topBarHeight
                )
            } else {
                if (
                    (safeTabIndex == 1 && departureUiState == DepartureUiState.Loading) ||
                    (safeTabIndex == 2 && maoRecommendationUiState == MaoRecommendationUiState.Loading)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topBarHeight + SecondaryPageContentTopPadding)
                    ) {
                        HomeSkeleton()
                    }
                } else {
                    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                        val departureReadyForMarks = departureUiState as? DepartureUiState.Ready
                            val baseStoresForMarks = remember(departureReadyForMarks) {
                                if (departureReadyForMarks == null) {
                                    emptyList()
                                } else {
                                    buildList {
                                        addAll(departureReadyForMarks.dishes)
                                        departureReadyForMarks.snacks.forEach { snack ->
                                            addAll(snack.shops)
                                            addAll(snack.mgShops)
                                        }
                                    }
                                }
                            }
                            val baseStoreIdIndex = remember(baseStoresForMarks) {
                                buildXiamenStoreIndex(baseStoresForMarks)
                            }
                            val resolvedMaoDishesForMarks = remember(maoRecommendationUiState, baseStoreIdIndex) {
                                val maoReady = maoRecommendationUiState as? MaoRecommendationUiState.Ready
                                    ?: return@remember emptyList()
                                maoReady.dishes.map { item ->
                                    val resolvedId = baseStoreIdIndex.resolveDish(item).orEmpty()
                                    if (resolvedId.isBlank()) item else item.copy(shopId = resolvedId)
                                }
                            }
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    top = topBarHeight + SecondaryPageContentTopPadding,
                                    bottom = 24.dp + navBarPadding
                                )
                            ) {
                                item {
                                    when (safeTabIndex) {
                                        0 -> {
                                            val (totalStoreCount, validStoreIds) = remember(departureUiState) {
                                                val ready = departureUiState as? DepartureUiState.Ready
                                                val snackStores = ready
                                                    ?.snacks
                                                    ?.asSequence()
                                                    ?.flatMap { (it.shops + it.mgShops).asSequence() }
                                                    ?.toList()
                                                    .orEmpty()
                                                val allStores = (ready?.dishes.orEmpty() + snackStores)
                                                val validStores = allStores
                                                    .filter { it.shopId.trim().isNotBlank() }
                                                    .filter { it.images.isNotEmpty() && it.images.any(String::isNotBlank) }
                                                    .distinctBy { it.shopId.trim() }
                                                validStores.size to validStores.map { it.shopId.trim() }.toSet()
                                            }
                                            val progressPrefs = remember {
                                                context.getSharedPreferences("xiamen_progress_cache", Context.MODE_PRIVATE)
                                            }
                                            LaunchedEffect(validStoreIds) {
                                                if (validStoreIds.isNotEmpty()) {
                                                    progressPrefs.edit().putStringSet("valid_store_ids", validStoreIds).apply()
                                                }
                                            }
                                            LaunchedEffect(baseStoreIdIndex) {
                                                baseStoreIdIndex.cache(context)
                                            }
                                            XiamenHomeTabContent(
                                                totalStoreCount = totalStoreCount,
                                                validStoreIds = validStoreIds,
                                                dishes = (departureUiState as? DepartureUiState.Ready)?.dishes,
                                                snacks = (departureUiState as? DepartureUiState.Ready)?.snacks,
                                                maoDishes = resolvedMaoDishesForMarks
                                            )
                                        }

                                        1 -> DepartureTabContent(
                                            uiState = departureUiState,
                                            hanserPickUiState = hanserPickUiState,
                                            onOpenCategory = { title, isSnack ->
                                                selectedCategoryTitle = title
                                                selectedCategoryIsSnack = isSnack
                                            },
                                            // 弹窗本体渲染在 LazyColumn 之外（见本文件末尾的
                                            // navSheetLinks 分支）—— 塞在这个 item 里会被视口裁剪。
                                            onRequestNavSheet = { links -> navSheetLinks = links }
                                        )

                                        2 -> Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                        ) {
                                            val resolvedMaoUiState = remember(maoRecommendationUiState, baseStoreIdIndex) {
                                                val maoReady = maoRecommendationUiState as? MaoRecommendationUiState.Ready
                                                    ?: return@remember maoRecommendationUiState
                                                if (baseStoreIdIndex.byNameKey.isEmpty() && baseStoreIdIndex.byNameAddressKey.isEmpty()) {
                                                    return@remember maoRecommendationUiState
                                                }
                                                val nextDishes = maoReady.dishes.map { item ->
                                                    val resolvedId = baseStoreIdIndex.resolveDish(item).orEmpty()
                                                    if (resolvedId.isBlank()) item else item.copy(shopId = resolvedId)
                                                }
                                                maoReady.copy(dishes = nextDishes)
                                            }
                                            MaoRecommendationTabContent(uiState = resolvedMaoUiState)
                                        }

                                        3 -> GulangyuContent()

                                        4 -> SacredSiteContent()
                                    }
                                }
                            }
                        }
                }
            }
        }
    }

    // 「在导航上查看」弹窗：与 Scaffold（以及里面的 LazyColumn）是兄弟节点。
    // 2026-12-02 用户「憨推页的导航上查看的弹窗似乎层级不对，没显示出来」：
    // 原来它声明在 DepartureTabContent 内部，而那块内容整体是 LazyColumn 的一个 item ——
    // NexioUI 的连底弹窗不是 Dialog，只是普通组合节点，挂在列表项里会被视口裁掉。
    // 移到页面级后既不被裁剪，也能盖住 tab 行与底栏。
    if (navSheetLinks.isNotEmpty()) {
        val dismiss = LocalTemplateActionSheetDismiss.current
        TemplateActionSheet(
            title = tr("在导航上查看", ja = "地図アプリで開く", en = "Open in map app", hk = "在導航上查看"),
            leftIcon = MgaideIcons.Close,
            // 同一个类里 `Close` 已被 `top.yukonga.miuix.kmp.icon.extended.Close` 占位
            //（import 顺序决定），`Icons.Rounded.Close` 在这里会 receiver mismatch。
            // 该按钮本就不显示（showRightButton = false），用同一个图标即可。
            rightIcon = MgaideIcons.Close,
            onDismissRequest = { navSheetLinks = emptyList() },
            onLeftClick = { navSheetLinks = emptyList() },
            onRightClick = {},
            showRightButton = false,
            bottomPadding = 0.dp
        ) {
            HanserPickNavSheetList(
                items = navSheetLinks,
                onClick = { item ->
                    dismiss {
                        openRawUri(context, item.link)
                        navSheetLinks = emptyList()
                    }
                }
            )
        }
    }
}

@Composable

private fun XiamenActivityTopBar(
    title: String,
    onBack: () -> Unit,
    showTabs: Boolean = false,
    tabOptions: List<String> = emptyList(),
    selectedTabIndex: Int = 0,
    onTabSelected: (Int) -> Unit = {},
    scrollBehavior: top.yukonga.miuix.kmp.basic.ScrollBehavior,
    onTopBarDoubleTap: (() -> Unit)? = null,
    backdrop: top.yukonga.miuix.kmp.blur.LayerBackdrop? = null,
    blurActive: Boolean = false,
    actions: (@Composable (topBarIconButtonColor: Color) -> Unit)? = null
) {
    val context = LocalContext.current
    val topBarTapModifier = if (onTopBarDoubleTap != null) {
        Modifier.pointerInput(onTopBarDoubleTap) {
            detectTapGestures(
                onTap = { },
                onDoubleTap = { onTopBarDoubleTap.invoke() }
            )
        }
    } else Modifier

    // 返回/设置等顶栏按钮与其他子页一致：使用 miuix 按压反馈（矩形变暗）
    CompositionLocalProvider(LocalIndication provides MiuixIndication(MiuixTheme.colorScheme.onBackground)) {
        // 2026-11-23 用户反馈「厦门页你没有改造顶栏材质，只换了 tab」：
        // 8.6.314 那批「子页面顶栏统一换 miuix 新顶栏」只覆盖了走 MgSecondaryPage 的页面，
        // 厦门页是**自建 Scaffold + 私有顶栏**（本函数），被漏在外面，仍是旧的
        // TopAppBar + textureBlur 整块磨砂 + MgaideIcons.Back 细箭头。
        // 现在与 MgListPage / MgContentPage 完全同一套：GlassTopAppBar + 玻璃返回钮。
        GlassTopAppBar(
            title = title,
            // 内容滚动判定（齐 miuix glass 指南 5.4）：本顶栏封装只收到 scrollBehavior，
            // 拿不到 listState，靠它的 contentOffset / overscrollOffset 兜底。
            isContentScrolled = com.sennagiapp.mgaide.ui.components.rememberIsContentScrolled(
                scrollBehavior,
            ),
            largeTitle = title,
            // 2026-11-23 用户要求「厦门页也要做折叠标题，不要一直固定在上面」：
            // 原来写死 expandable = false（恒定紧凑条），大标题永远不动。
            // 改成 true —— 列表已通过 .nestedScroll(scrollBehavior.nestedScrollConnection)
            // 接上折叠联动（见下方 LazyColumn 的 modifier），上滑时大标题会收起。
            expandable = true,
            backdrop = if (blurActive) backdrop else null,
            scrollBehavior = scrollBehavior,
            progressiveBlur = LocalAdvancedMaterialEnabled.current,
            bandBrush = rememberGlassBandBrush(),
            bandOverhang = GlassTopAppBarDefaults.BandOverhang,
            // 关掉横向避让（理由同 MgListPage：横屏挖孔 inset 会把返回键+标题推出屏）。
            defaultWindowInsetsPadding = false,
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
            actions = {
                if (actions != null) {
                    Box(
                        modifier = Modifier.then(topBarTapModifier),
                        contentAlignment = Alignment.Center
                    ) {
                        actions(MiuixTheme.colorScheme.onSurface)
                    }
                } else {
                    Box(modifier = Modifier.then(topBarTapModifier))
                }
            },
            bottomContent = {
                if (showTabs) {
                    // 2026-12-14：标出顶栏槽位 + 透出顶栏自己的滚动判定 —— 让厦门页顶部滚动 tab
                    // 上滑后淡入 miuix 阴影（见 GlassTabs 的 LocalTabTopBarScrolled）。
                    androidx.compose.runtime.CompositionLocalProvider(
                        com.sennagiapp.mgaide.ui.components.LocalTabTopBarScrolled provides
                            com.sennagiapp.mgaide.ui.components.rememberIsContentScrolled(scrollBehavior),
                    ) {
                        // 2026-11-23 用户反馈「如图1是小米官方的做法，允许用户左右滑动切换分区，
                    // 而不是你现在厦门页那种固定死在手机宽度内一次性显示完全」：
                    // 厦门 5 项（主页/憨推/毛推/鼓浪屿/圣地巡游）用等分版会被挤成
                    // 「鼓…」「圣…」，所以换成按内容定宽、可横向滚动的玻璃 tab 行。
                    //
                    // 2026-12-02 用户要求「主页那个按钮要和右侧的那几个 tab 并在一起，
                    // 和他们用一样的控件和按压震动反馈，不要单独一个出来」：
                    // 原先行首是一颗自绘的 36dp 正圆（自己一套 clip/background/clickable），
                    // 和右侧玻璃胶囊既不同材质、也没有同一套按压反馈与震动。
                    // 现在「主页」就是这条 LazyRow 的第 0 项，靠 iconTabs 传图标渲染成
                    // 正圆胶囊 —— 选中态、按压反馈、震动全部由 MgGlassScrollableTabRow 统一给，
                    // 不再有第二套控件。索引口径不变：home = 0，其余映射到 1..n。
                    MgGlassScrollableTabRow(
                        tabs = tabOptions,
                        // 第 0 项（主页）只画图标，宽度自然收成一个圆。
                        iconTabs = listOf(MgaideIcons.Home),
                        // 主页的选中态现在由第 0 项自己表达，不再需要 -1 那套规避。
                        selectedIndex = selectedTabIndex,
                        // 2026-12-02 用户要求「厦门页的 tab 点击要有震动反馈」：
                        // 与「我的」页顶部胶囊 tab 同一路实现 —— 系统 Vibrator 的
                        // EFFECT_TICK，比 Compose 的 HapticFeedbackType 更明确
                        // （后者在部分 ROM 上会被映射成极轻的触碰反馈）。
                        // 取不到马达时静默跳过，不影响切换。
                        onSelect = {
                            @Suppress("DEPRECATION")
                            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
                            vibrator?.vibrate(android.os.VibrationEffect.createPredefined(android.os.VibrationEffect.EFFECT_TICK))
                            onTabSelected(it)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        // ⚠️ 必须显式传页面背板。
                        //
                        // 2026-11-23 用户反馈「未选中项我没看到模糊效果，现在是实色的」：
                        // miuix 官方 GlassTabRow 内部会读 LocalGlassTopAppBarContext，
                        // 在顶栏槽位里自动继承**顶栏的**采样背板（GlassTabRow.kt:315-316
                        // `topBarContext?.backdrop ?: backdrop`）。而那个 Context 是
                        // miuix 的 internal API，我们自己写的滚动版读不到 —— 于是退回到
                        // 「只画页面底色」的兜底背板，玻璃采到一片纯色，看起来就是实色胶囊。
                        //
                        // 本页的内容 Box（下方 body）挂了同一块 backdrop，且与顶栏是兄弟
                        // 节点（tab 行不在那块 Box 内）→ 不存在自引用采样，可以安全透传。
                        backdrop = backdrop,
                        // 首末项边距对齐顶栏返回钮 / 设置钮（HorizontalPadding 12dp）。
                        contentPadding = PaddingValues(
                            start = GlassTopAppBarDefaults.HorizontalPadding,
                            end = GlassTopAppBarDefaults.HorizontalPadding,
                        ),
                    )
                    }
                }
            },
        )
    }
}
