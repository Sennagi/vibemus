package com.sennagiapp.mgaide.ui.tools

import com.sennagiapp.mgaide.MGAideApplication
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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Store
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.*
import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.sennagiapp.mgaide.ui.components.MgGlassTabRow
import com.sennagiapp.mgaide.ui.components.XiamenDishCard
import com.sennagiapp.mgaide.ui.home.TemplateActionSheet
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.ui.theme.resolveAppBackgroundArgb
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
import com.sennagiapp.mgaide.data.model.XiamenMarksStore
import com.sennagiapp.mgaide.ui.home.LocalTemplateActionSheetDismiss
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.data.local.AppJson

@Composable
internal fun MaoRecommendationTabContent(
    uiState: MaoRecommendationUiState
) {
    val navController = LocalNavController.current
    when (uiState) {
        MaoRecommendationUiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 40.dp),
                contentAlignment = Alignment.Center
            ) {
                MgInfiniteProgressIndicator()
            }
        }

        is MaoRecommendationUiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                Text(
                    text = tr("加载失败：%s", ja = "読み込み失敗：%s", en = "Failed to load: %s", hk = "載入失敗：%s")
                        .format(uiState.error.message.orEmpty()),
                    color = MaterialTheme.colorScheme.error
                )
            }
        }

        is MaoRecommendationUiState.Ready -> {
            val dishes = uiState.dishes
            val categories = remember(dishes) {
                dishes
                    .map { it.category.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
            }
            val dishesByCategory = remember(dishes) { dishes.groupBy { it.category.trim() } }
            val knownCategories = remember(categories) { categories.toSet() }
            val otherItems = remember(dishes, knownCategories) {
                dishes.filter { item ->
                    val c = item.category.trim()
                    c.isBlank() || c !in knownCategories
                }
            }
            val rowPadding = 20.dp
            val rowSpacing = 12.dp
            val screenWidthDp = LocalConfiguration.current.screenWidthDp
            val dishGridColumns = remember(screenWidthDp) {
                when {
                    screenWidthDp >= 1000 -> 4
                    screenWidthDp >= 840 -> 3
                    else -> 2
                }
            }

            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                if (dishes.isEmpty()) {
                    Text(
                        text = tr("暂无条目", ja = "項目がありません", en = "No items", hk = "暫無條目"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)
                    )
                    return@Column
                }

                categories.forEachIndexed { index, category ->
                    val itemsForCategory = dishesByCategory[category].orEmpty().withClosedStoresLast()
                    Column(modifier = Modifier.padding(bottom = 24.dp)) {
                        CategoryHeaderRow(
                            title = xiamenCategoryLabel(category),
                            modifier = Modifier.padding(
                                top = if (index == 0) 16.dp else 0.dp,
                                bottom = 12.dp
                            )
                        )
                        if (itemsForCategory.isEmpty()) {
                            Text(
                                text = tr("暂无条目", ja = "項目がありません", en = "No items", hk = "暫無條目"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 20.dp)
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = rowPadding),
                                verticalArrangement = Arrangement.spacedBy(rowSpacing)
                            ) {
                                itemsForCategory.chunked(dishGridColumns).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(rowSpacing)
                                    ) {
                                        rowItems.forEach { item ->
                                            val context = LocalContext.current
                                            val isPlaceholderStore = item.kind == null && item.images.isEmpty()
                                            DishCard(
                                                item = item,
                                                modifier = Modifier.weight(1f),
                                                onClick = { if (!isPlaceholderStore || item.isClosedStore()) navController?.push(Route.StoreDetail(itemJson = AppJson.gson.toJson(item))) }
                                            )
                                        }
                                        repeat((dishGridColumns - rowItems.size).coerceAtLeast(0)) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (otherItems.isNotEmpty()) {
                    val itemsForCategory = otherItems.withClosedStoresLast()
                    Column(modifier = Modifier.padding(bottom = 24.dp)) {
                        CategoryHeaderRow(
                            title = xiamenCategoryLabel("其他"),
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = rowPadding),
                            verticalArrangement = Arrangement.spacedBy(rowSpacing)
                        ) {
                            itemsForCategory.chunked(dishGridColumns).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(rowSpacing)
                                ) {
                                    rowItems.forEach { item ->
                                        val context = LocalContext.current
                                        val isPlaceholderStore = item.kind == null && item.images.isEmpty()
                                        DishCard(
                                            item = item,
                                            modifier = Modifier.weight(1f),
                                            onClick = { if (!isPlaceholderStore || item.isClosedStore()) navController?.push(Route.StoreDetail(itemJson = AppJson.gson.toJson(item))) }
                                        )
                                    }
                                    repeat((dishGridColumns - rowItems.size).coerceAtLeast(0)) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable

internal fun XiamenHomeTabContent(
    totalStoreCount: Int? = null,
    validStoreIds: Set<String>? = null,
    dishes: List<DishItem>? = null,
    snacks: List<SnackItem>? = null,
    maoDishes: List<DishItem>? = null,
    horizontalPadding: Dp = 20.dp,
    topPadding: Dp = 8.dp,
    bottomPadding: Dp = 10.dp
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val musicViewModel = MGAideApplication.instance.sharedMusicViewModel
    val marks by musicViewModel.xiamenMarks.collectAsState()
    var marksTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val storesForMarks = remember(dishes, snacks, maoDishes) {
        buildList {
            addAll(dishes.orEmpty())
            snacks.orEmpty().forEach { snack ->
                addAll(snack.shops)
                addAll(snack.mgShops)
            }
            addAll(maoDishes.orEmpty())
        }
    }
    val dishByMarkId = remember(storesForMarks) {
        storesForMarks
            .asSequence()
            .map { item ->
                val id = item.shopId.trim()
                id to item
            }
            .filter { it.first.isNotBlank() }
            .distinctBy { it.first }
            .toMap()
    }

    LaunchedEffect(Unit) {
        musicViewModel.ensureXiamenMarksLoaded()
    }
    LaunchedEffect(storesForMarks) {
        if (storesForMarks.isNotEmpty()) {
            musicViewModel.alignXiamenMarksWithDishes(storesForMarks)
        }
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                musicViewModel.reloadXiamenMarks()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val favorites = remember(marks) {
        marks.filter { it.favorite }.sortedByDescending { it.updatedAt }
    }
    val checkedIn = remember(marks) {
        marks.filter { it.checkedIn }.sortedByDescending { it.updatedAt }
    }
    val explorePercent = remember(marks, totalStoreCount, validStoreIds) {
        val explored = if (validStoreIds.isNullOrEmpty()) {
            marks.size
        } else {
            marks.count { it.shopId in validStoreIds }
        }
        val total = totalStoreCount ?: 0
        if (total > 0) ((explored.toFloat() / total) * 100f).roundToInt().coerceIn(0, 100) else 76
    }
    val exploreEasing = remember {
        Easing { t ->
            val inv = 1f - t
            1f - (inv * inv * inv)
        }
    }
    val exploreAnim = remember { Animatable(100f) }
    var exploreAnimPlayed by remember { mutableStateOf(false) }
    LaunchedEffect(explorePercent) {
        if (!exploreAnimPlayed) {
            exploreAnim.snapTo(100f)
            exploreAnimPlayed = true
        }
        exploreAnim.animateTo(
            targetValue = explorePercent.toFloat(),
            animationSpec = tween(durationMillis = 1600, easing = exploreEasing)
        )
    }
    val displayExplorePercent = remember(exploreAnim.value) {
        exploreAnim.value.roundToInt().coerceIn(0, 100)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = topPadding, bottom = bottomPadding)
    ) {
        Card(
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
            cornerRadius = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
                .height(200.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Image(
                    painter = painterResource(id = R.drawable.eimenhandpic),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.1f),
                                    Color.Black.copy(alpha = 0.6f)
                                )
                            )
                        )
                )
                Text(
                    text = tr("厦门探索度", ja = "アモイ探索度", en = "Xiamen progress", hk = "廈門探索度"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 20.dp, start = 20.dp)
                )
                Text(
                    text = "$displayExplorePercent%",
                    fontSize = 68.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 10.dp)
                )
                Surface(
                    color = Color.White,
                    shape = CircleShape,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2026-12-19 用户「算了，你改成tab外置方案吧，也就是专辑详情页那种，那种没直角。
        // 不把tab做进卡片里了」。此前 tab 嵌在卡片内部并按 12-02 口径做反色（轨道 = 背景色 /
        // 滑块 = 卡片色），但 miuix 的 GlassSegmentedTabRow 轨道是按固定 Height=40dp 构造的
        // GlassShape，嵌进卡内后实际布局高度与之不一致，shape 退化为直角矩形；多轮裁切都无法根治。
        // 现照专辑详情页口径把 tab **外置**：作为卡片的兄弟节点放在卡片上方、带页面横向留白，
        // 不传任何反色参数，走 MgGlassTabRow 的全局默认配色（miuix 主题下自动用 miuix 原生
        // indicatorColor，其他主题实色 background）—— 与全 App 其他轨道 tab 观感一致、无直角。
        MgGlassTabRow(
            tabs = listOf(
                tr("打卡", ja = "チェックイン", en = "Check-ins", hk = "打卡"),
                tr("收藏", ja = "お気に入り", en = "Favorites", hk = "收藏"),
            ),
            selectedIndex = marksTabIndex,
            onSelect = { marksTabIndex = it },
            segmented = true,
            modifier = Modifier.padding(horizontal = horizontalPadding + 4.dp),
        )

        Spacer(modifier = Modifier.height(12.dp))

        Surface(
            color = MiuixTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val currentList = if (marksTabIndex == 0) checkedIn else favorites
                if (currentList.isEmpty()) {
                    Surface(
                        color = Color.Transparent,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (marksTabIndex == 0) {
                                    tr("暂无打卡", ja = "チェックインなし", en = "No check-ins", hk = "暫無打卡")
                                } else {
                                    tr("暂无收藏", ja = "お気に入りなし", en = "No favorites", hk = "暫無收藏")
                                },
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    for (marked in currentList) {
                        val resolved = remember(marked, dishByMarkId) {
                            dishByMarkId[marked.shopId]
                        }
                        val resolvedItem = remember(marked, resolved) {
                            resolved ?: DishItem(
                                name = tr("未知店铺", ja = "不明な店舗", en = "Unknown store", hk = "未知店鋪"),
                                category = "",
                                imageUrl = "",
                                kind = null,
                                starRating = null,
                                address = ""
                            )
                        }
                        MarkedStoreRowCard(
                            item = resolvedItem,
                            enabled = resolved != null,
                            onClick = { navController?.push(Route.StoreDetail(itemJson = AppJson.gson.toJson(resolvedItem))) }
                        )
                    }
                }
            }
        }
    }
}

@Composable

internal fun SubmissionCard(
    title: String,
    icon: ImageVector,
    backgroundResId: Int,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 24.dp,
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = backgroundResId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.4f)),
                            startY = 0f,
                            endY = Float.POSITIVE_INFINITY
                        )
                    )
            )
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.9f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
                    .size(72.dp)
            )
        }
    }
}

@Composable

internal fun MarkedStoreRowCard(
    item: DishItem,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = { if (enabled) onClick() },
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(70.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 4.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val cover = item.imageUrl.takeIf { it.isNotBlank() } ?: item.images.firstOrNull().orEmpty()
            if (cover.isNotBlank()) {
                AsyncImage(
                    model = cover,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MiuixTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.size(50.dp)
                ) {}
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.xiamenDisplayName().ifBlank {
                        tr("未命名", ja = "無題", en = "Untitled", hk = "未命名")
                    },
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.address.ifBlank {
                        tr("暂无地址信息", ja = "住所なし", en = "No address", hk = "暫無地址資訊")
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            JoinButton(
                enabled = enabled,
                onClick = onClick
            )
        }
    }
}

@Composable

internal fun HomeEmptyCard(
    text: String,
    horizontalPadding: Dp
) {
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .height(86.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
