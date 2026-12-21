package com.sennagiapp.mgaide.ui.tools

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
import androidx.lifecycle.viewmodel.compose.viewModel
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
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.data.local.AppJson

@Composable
internal fun DepartureTabContent(
    uiState: DepartureUiState,
    hanserPickUiState: HanserPickUiState,
    onOpenCategory: (title: String, isSnackCategory: Boolean) -> Unit,
    /**
     * 请求打开「在导航上查看」弹窗（2026-12-02）。
     *
     * 弹窗**不能**在本函数里渲染：本函数的整块内容被塞在厦门页的 `LazyColumn` 的一个
     * `item {}` 里，而 NexioUI 的连底弹窗不是 Dialog、没有自己的 Window，只是普通组合
     * 节点 —— 挂在列表项内部就会被 LazyColumn 的视口裁掉（用户看到的现象就是
     * 「弹窗没显示出来」；列表项一旦滚出屏幕，连组合都会消失）。
     * 所以状态与渲染都上提到 `XiamenScreen` 页面级，与 LazyColumn 做兄弟节点。
     */
    onRequestNavSheet: (List<HanserPickLink>) -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        val context = LocalContext.current
        val navController = LocalNavController.current
        val originalLink = (hanserPickUiState as? HanserPickUiState.Ready)?.original?.link.orEmpty()
        val navLinks = (hanserPickUiState as? HanserPickUiState.Ready)?.navLinks.orEmpty()
        val hasOriginal = originalLink.isNotBlank()
        val hasNavLinks = navLinks.isNotEmpty()

        when (uiState) {
            DepartureUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MgInfiniteProgressIndicator()
                }
            }

            is DepartureUiState.Error -> {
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


            is DepartureUiState.Ready -> {
                val categories = uiState.categories
                val normalizedCategories = categories
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                val snackTitle = normalizedCategories.firstOrNull()
                    ?: tr("小吃", ja = "軽食", en = "Snacks", hk = "小食")
                val dishesByCategory = uiState.dishes.groupBy { it.category.trim() }
                val knownCategories = normalizedCategories.drop(1).toSet()
                val otherItems = uiState.dishes.filter { item ->
                    val c = item.category.trim()
                    c.isBlank() || c !in knownCategories
                }
                val screenWidthDp = LocalConfiguration.current.screenWidthDp
                val screenWidth = screenWidthDp.dp
                val rowPadding = 20.dp
                val rowSpacing = 12.dp
                val snackPeekCount = when {
                    screenWidthDp >= 1000 -> 5.2f
                    screenWidthDp >= 840 -> 4.2f
                    screenWidthDp >= 600 -> 3.4f
                    else -> 2.8f
                }
                val snackAvailableWidth = (screenWidth - rowPadding * 2 - rowSpacing * 2).coerceAtLeast(1.dp)
                val snackCardWidth = (snackAvailableWidth / snackPeekCount).coerceAtMost(240.dp)
                val dishPeekCount = 1.15f
                val dishAvailableWidth = (screenWidth - rowPadding * 2 - rowSpacing * 1).coerceAtLeast(1.dp)
                val dishCardWidth = dishAvailableWidth / dishPeekCount
                val dishGridColumns = remember(screenWidthDp) {
                    when {
                        screenWidthDp >= 1000 -> 4
                        screenWidthDp >= 840 -> 3
                        else -> 2
                    }
                }
                
                // Snacks Section
                Column(modifier = Modifier.padding(bottom = 24.dp)) {
                    CategoryHeaderRow(
                        title = xiamenCategoryLabel(snackTitle),
                        modifier = Modifier.padding(top = 16.dp, bottom = 12.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = rowPadding),
                        horizontalArrangement = Arrangement.spacedBy(rowSpacing)
                    ) {
                        items(uiState.snacks) { item ->
                            val context = LocalContext.current
                            SnackCard(
                                item = item,
                                cardWidth = snackCardWidth,
                                onClick = { navController?.push(Route.SnackDetail(itemJson = AppJson.gson.toJson(item))) }
                            )
                        }
                    }
                }

                // Other Categories
                normalizedCategories
                    .drop(1)
                    .forEach { category ->
                        val itemsForCategory = dishesByCategory[category].orEmpty().withClosedStoresLast()
                        Column(modifier = Modifier.padding(bottom = 24.dp)) {
                            CategoryHeaderRow(
                                title = xiamenCategoryLabel(category),
                                modifier = Modifier.padding(bottom = 12.dp)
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
                                                val isPlaceholderStore = isPlaceholderStore(item)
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
                                        val isPlaceholderStore = isPlaceholderStore(item)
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

                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .navigationBarsPadding(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ToolCard(
                tool = ToolItem(
                    id = "xiamen_hanser_raw",
                    title = tr("查看原文", ja = "元記事を見る", en = "View original", hk = "查看原文"),
                    subtitle = tr("原文链接", ja = "元記事リンク", en = "Original link", hk = "原文連結"),
                    icon = Icons.Rounded.OpenInNew,
                    category = "厦门",
                    color = Color(0xFF7C3AED) // 紫（与工具页色板一致）
                ),
                enabled = hasOriginal,
                modifier = Modifier.weight(1f),
                onClick = { openRawUri(context, originalLink) }
            )
            ToolCard(
                tool = ToolItem(
                    id = "xiamen_hanser_nav",
                    title = tr("导航上查看", ja = "地図で見る", en = "Open in map", hk = "導航上查看"),
                    subtitle = tr("路线导航", ja = "ルート案内", en = "Route", hk = "路線導航"),
                    icon = Icons.Rounded.NearMe,
                    category = "厦门",
                    color = Color(0xFF2563EB) // 蓝（与工具页色板一致）
                ),
                enabled = hasNavLinks,
                modifier = Modifier.weight(1f),
                onClick = { onRequestNavSheet(navLinks) }
            )
        }
    }
}

@Composable

internal fun SnackCard(
    item: SnackItem,
    cardWidth: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Card(
        cornerRadius = 16.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        modifier = modifier
            .then(if (cardWidth == androidx.compose.ui.unit.Dp.Unspecified) Modifier else Modifier.width(cardWidth))
            .aspectRatio(1f)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier.fillMaxSize()
        ) {
            Text(
                text = item.name,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 10.dp, start = 10.dp)
            )
            AsyncImage(
                model = item.imageUrl,
                contentDescription = item.name,
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomEnd,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .fillMaxSize(0.85f)
                    .padding(bottom = 2.dp, end = 4.dp)
            )
        }
    }
}

@Composable

internal fun DishCard(
    item: DishItem,
    cardWidth: androidx.compose.ui.unit.Dp = androidx.compose.ui.unit.Dp.Unspecified,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    XiamenDishCard(
        item = item,
        cardWidth = cardWidth,
        modifier = modifier,
        onClick = onClick
    )
}

/**
 * 厦门页分类标题的展示名。
 *
 * 分类键来自云端 JSON（`categories` / `item.category`），是**数据原值**，
 * 所以只在渲染点换名、绝不改动键本身 —— 下游还有 `categoryTitle == "其他"`
 * 这类匹配依赖原值。只有「其他」是本地哨兵值，可以翻。
 */
internal fun xiamenCategoryLabel(key: String): String = when (key) {
    "其他" -> tr("其他", ja = "その他", en = "Others", hk = "其他")
    "小吃" -> tr("小吃", ja = "軽食", en = "Snacks", hk = "小食")
    else -> key
}

@Composable
internal fun CategoryHeaderRow(
    title: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable

internal fun DepartureCategoryDetailContent(
    uiState: DepartureUiState.Ready,
    categoryTitle: String,
    isSnackCategory: Boolean,
    navBarPadding: androidx.compose.ui.unit.Dp,
    topBarHeight: Dp = 0.dp
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val snackGridColumns = remember(screenWidthDp) {
        when {
            screenWidthDp >= 1000 -> 6
            screenWidthDp >= 840 -> 5
            screenWidthDp >= 600 -> 4
            else -> 3
        }
    }
    val dishGridColumns = remember(screenWidthDp) {
        when {
            screenWidthDp >= 1000 -> 4
            screenWidthDp >= 840 -> 3
            screenWidthDp >= 600 -> 2
            else -> 1
        }
    }
    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(if (isSnackCategory) snackGridColumns else dishGridColumns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = topBarHeight + SecondaryPageContentTopPadding,
                bottom = 24.dp + navBarPadding
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isSnackCategory) {
                val snackItems = uiState.snacks
                gridItems(items = snackItems, key = { it.name }) { item ->
                    SnackCard(
                        item = item,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { navController?.push(Route.SnackDetail(itemJson = AppJson.gson.toJson(item))) }
                    )
                }
            } else {
                val categories = uiState.categories
                val knownCategories = categories
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .drop(1)
                    .toSet()
                val dishItems = if (categoryTitle == "其他") {
                    uiState.dishes.filter { it.category.trim().isBlank() || it.category.trim() !in knownCategories }
                } else {
                    uiState.dishes.filter { it.category.trim() == categoryTitle }
                }.withClosedStoresLast()
                gridItems(items = dishItems, key = { it.name }) { item ->
                    DishCard(
                        item = item,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val isPlaceholderStore = isPlaceholderStore(item)
                            if (!isPlaceholderStore || item.isClosedStore()) navController?.push(Route.StoreDetail(itemJson = AppJson.gson.toJson(item)))
                        }
                    )
                }
            }
        }
    }
}

internal sealed interface DepartureUiState {
    data object Loading : DepartureUiState
    data class Ready(
        val categories: List<String>,
        val snacks: List<SnackItem>,
        val dishes: List<DishItem>
    ) : DepartureUiState

    data class Error(val error: Throwable) : DepartureUiState
}

internal sealed interface MaoRecommendationUiState {
    data object Loading : MaoRecommendationUiState
    data class Ready(
        val dishes: List<DishItem>
    ) : MaoRecommendationUiState

    data class Error(val error: Throwable) : MaoRecommendationUiState
}

internal sealed interface HanserPickUiState {
    data object Loading : HanserPickUiState
    data class Ready(
        val original: HanserPickLink?,
        val navLinks: List<HanserPickLink>
    ) : HanserPickUiState

    data class Error(val error: Throwable) : HanserPickUiState
}

