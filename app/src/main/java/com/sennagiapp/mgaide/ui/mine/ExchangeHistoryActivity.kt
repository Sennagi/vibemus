package com.sennagiapp.mgaide.ui.mine

import com.sennagiapp.mgaide.MGAideApplication
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons

import top.yukonga.miuix.kmp.basic.IconButton

import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.ui.components.MgContentPage
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarAction
import com.sennagiapp.mgaide.ui.components.SecondaryPageContentTopPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHeight
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconButtonSize
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconSize
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarTitleFontSize
import com.sennagiapp.mgaide.ui.mine.ExchangeCardHeader
import com.sennagiapp.mgaide.ui.mine.IdentityCardDetailSheet
import com.sennagiapp.mgaide.ui.mine.IdentityCard
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.ui.theme.resolveAppBackgroundArgb
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.ui.tools.enableToolEdgeToEdge
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.ui.graphics.RectangleShape
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import com.sennagiapp.mgaide.ui.i18n.tr
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import com.sennagiapp.mgaide.ui.search.glassSearchBarTransition
import com.sennagiapp.mgaide.ui.search.rememberGlassSearchBarAlpha
import androidx.compose.runtime.LaunchedEffect

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ExchangeHistoryScreen(
    onBack: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val navController = LocalNavController.current
    val viewModel = MGAideApplication.instance.sharedMusicViewModel
    val cards by viewModel.exchangedCards.collectAsState()
    val listState = rememberLazyStaggeredGridState()
    val showTopTitle by remember(listState) { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var selectedCard by remember { mutableStateOf<IdentityCard?>(null) }

    // ── 搜索态（2026-12-12 用户「优化交换记录页的搜索页，动画效果要做成和音乐收藏那个搜索一样」）──
    //
    // 原来是 `navController.push(Route.ExchangeHistorySearch)` —— 整页滑入一个独立 Activity，
    // 与音乐收藏那套「页内浮层 + 顶栏/内容区联动退场」完全是两回事。
    // 现在照 FavoritesDetailScreen 原样接入（同一组 internal 工具，见 ui/search/GlassSearchOverlay.kt）：
    //  ① 原顶栏内容层：淡出 + 缩到 0.9 + 50px 模糊 —— `glassSearchBarTransition`；
    //  ② 内容区：上移 40dp + 淡出（220ms FastOutSlowInEasing）—— `searchContentShift`；
    //  ③ 搜索浮层自己从状态栏落下（GlassSearchOverlay 内部实现）。
    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<IdentityCard>>(emptyList()) }
    var searchRunning by remember { mutableStateOf(false) }
    val normalizedQuery = remember(searchQuery) { searchQuery.trim() }
    LaunchedEffect(normalizedQuery) {
        if (normalizedQuery.isBlank()) {
            searchResults = emptyList()
            searchRunning = false
        } else {
            searchRunning = true
            searchResults = viewModel.searchExchangedCards(normalizedQuery)
            searchRunning = false
        }
    }
    val searchBarAlpha = rememberGlassSearchBarAlpha(searchActive)
    val searchContentShift by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (searchActive) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = 220,
            easing = androidx.compose.animation.core.FastOutSlowInEasing,
        ),
        label = "exchangeSearchContentShift",
    )

    val zoneId = remember { ZoneId.systemDefault() }
    val dayFormatter = remember {
        DateTimeFormatter.ofPattern(tr("yyyy年MM月dd日", ja = "yyyy年MM月dd日", en = "yyyy-MM-dd", hk = "yyyy年MM月dd日"))
    }

    val groups = remember(cards, dayFormatter) {
        buildExchangeGroups(cards, zoneId, dayFormatter)
    }
    val searchGroups = remember(searchResults, dayFormatter) {
        buildExchangeGroups(searchResults, zoneId, dayFormatter)
    }

    val backgroundColor = MiuixTheme.colorScheme.surface
    val backdrop = rememberLayerBackdrop(backgroundColor = backgroundColor)
    val topAppBarColors = BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(backgroundColor.copy(alpha = 0.7f), BlurBlendMode.SrcOver)
        ),
        brightness = 0f,
        contrast = 1f,
        saturation = 1.2f
    )

    // 整页包一层 Box：搜索浮层要 align(TopStart) + zIndex 压在页面之上
    Box(modifier = Modifier.fillMaxSize()) {
    MgContentPage(
        title = tr("交换记录", ja = "交換履歴", en = "Exchange history", hk = "交換記錄"),
        onBack = onBack,
        blurListState = rememberLazyListState(),
        // 搜索态：顶栏内容层淡出 + 缩到 0.9 + 50px 模糊（与音乐收藏 / 首页同一条）
        topBarContentModifier = Modifier.glassSearchBarTransition(searchActive) {
            searchBarAlpha.value
        },
        // 搜索态：内容区上移 40dp + 同步淡出（220ms 缓出，比 150ms 淡出稍慢才像"滑走"）
        contentTransitionModifier = Modifier.graphicsLayer {
            alpha = searchBarAlpha.value
            translationY = -40.dp.toPx() * searchContentShift
        },
        actions = {
            // 与图库页 / 音乐收藏页同一枚图标、同样不设尺寸：
            // 原先用的是 Material 的 Icons.Rounded.Search，字形比 miuix 那套细一号，
            // 顶栏里跟相邻图标不成比例（2026-11-05 用户口径："换成新的图标和大小"）。
            MgGlassTopBarAction(
                icon = MgaideIcons.Search,
                contentDescription = tr("搜索", ja = "検索", en = "Search", hk = "搜尋"),
            ) { searchActive = true }
        }
    ) { innerPadding, nestedScroll ->
        // 挂上顶栏折叠的 nestedScroll 连接，让大标题随列表上滑收起
        Box(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(nestedScroll)
        ) {
            CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Adaptive(300.dp),
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(
                            // 2026-12-05 用户「大屏左栏未折叠时没有避让」：与列表模板同口径让开左栏
                            // 2026-12-12：左右从 20dp 收到 16dp，与音频页卡片边距对齐
                            start = 16.dp + com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current,
                            end = 16.dp,
                            top = innerPadding.calculateTopPadding() + SecondaryPageContentTopPadding,
                            bottom = navBarPadding + 16.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalItemSpacing = 16.dp
                    ) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        if (groups.isEmpty()) {
                            item(span = StaggeredGridItemSpan.FullLine) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tr("暂无名片", ja = "名刺がありません", en = "No cards yet", hk = "暫無名片"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            groups.forEachIndexed { groupIndex, group ->
                                item(key = "exchange_group_${groupIndex}_${group.dayText}_${group.cityText.orEmpty()}") {
                                    Card(
                                        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                                        cornerRadius = 24.dp,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            ExchangeCardHeader(
                                                dateText = group.dayText,
                                                cityText = group.cityText,
                                                modifier = Modifier.fillMaxWidth()
                                            )

                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                group.cards.chunked(2).forEach { rowCards ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        rowCards.forEach { card ->
                                                            IdentityCard(
                                                                name = card.name,
                                                                uid = card.id,
                                                                avatarUrl = card.avatar,
                                                                style = card.cardStyle ?: 0,
                                                                webCardId = card.webCardId,
                                                                backgroundGradient = card.backgroundGradient,
                                                                backgroundImageUrl = card.backgroundImageUrl,
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .aspectRatio(1.7f),
                                                                cornerRadius = 16.dp,
                                                                enableGlare = false,
                                                                enableCraft = false,
                                                                deferEnterUntilLoaded = true,
                                                                onClick = { selectedCard = card }
                                                            )
                                                        }
                                                        if (rowCards.size == 1) {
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
                }
        }
    }

    // ── 搜索浮层（2026-12-12）：与音乐收藏同一套 GlassSearchOverlay ──
    // 内容仍是本页的「日期+城市」分组卡片，只是外壳换成首页那套整页搜索浮层。
    com.sennagiapp.mgaide.ui.search.GlassSearchOverlay(
        expanded = searchActive,
        onDismissRequest = {
            searchActive = false
            searchQuery = ""
        },
        label = tr("搜索名片、记录或城市", ja = "名刺・記録・都市を検索", en = "Search cards, records or cities", hk = "搜尋名片、記錄或城市"),
        query = searchQuery,
        onQueryChange = { searchQuery = it },
        modifier = Modifier
            .align(Alignment.TopStart)
            .zIndex(21f),
    ) { q ->
        when {
            q.isBlank() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tr("搜索名片、记录或城市", ja = "名刺・記録・都市を検索", en = "Search cards, records or cities", hk = "搜尋名片、記錄或城市"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        fontSize = 14.sp,
                    )
                }
            }
            searchGroups.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tr("未找到相关名片", ja = "該当する名刺が見つかりません", en = "No matching cards", hk = "搵唔到相關名片"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                    )
                }
            }
            else -> {
                ExchangeSearchResultList(
                    groups = searchGroups,
                    onCardClick = { selectedCard = it },
                )
            }
        }
    }
    } // 搜索浮层所在的整页 Box 结束

    val currentSelectedCard = remember(selectedCard, cards) {
        selectedCard?.let { selected ->
            cards.find { it.dbId == selected.dbId && it.dbId > 0 }
                ?: cards.find { it.id == selected.id && it.exchangeDate == selected.exchangeDate }
                ?: selected
        }
    }

    // 2026-12-05 用户「交换记录页的名片详情弹窗层级比 mini 播放器低了，会被遮住」：
    // 本页是 HomeScreen 内嵌的 morph 二级页，NexioUI 连底弹窗就地绘制在页面内部，
    // 压不过 HomeScreen 根层的 mini 播放器 / 底栏。走根级浮层通道 [RootOverlay]
    // （宿主挂在 NavGraph 最顶层，与我的页小部件弹窗同一套机制）上浮渲染。
    com.sennagiapp.mgaide.ui.components.RootOverlay {
        if (currentSelectedCard != null) {
            IdentityCardDetailSheet(
                card = currentSelectedCard,
                onDismissRequest = { selectedCard = null },
                onDeleteCard = { card ->
                    viewModel.deleteExchangedCard(card)
                    selectedCard = null
                },
                onSaveCard = { card ->
                    viewModel.saveExchangedCard(card)
                }
            )
        }
    }
}

/**
 * 交换记录的分组（按「日期 + 城市」切块）—— 主列表与搜索结果共用同一份逻辑。
 *
 * 2026-12-12 从 [ExchangeHistoryScreen] 内部抽出来：搜索改成页内浮层后，
 * 两份数据（全量 / 搜索结果）都要按同样的规则分组，不能各写一遍。
 */
internal data class ExchangeGroup(
    val dayText: String,
    val cityText: String?,
    val cards: List<IdentityCard>,
)

internal fun buildExchangeGroups(
    cards: List<IdentityCard>,
    zoneId: ZoneId,
    dayFormatter: DateTimeFormatter,
): List<ExchangeGroup> {
    val sorted = cards.sortedByDescending { it.exchangeDate }
    val result = mutableListOf<ExchangeGroup>()
    val builder = mutableListOf<IdentityCard>()
    var currentDay: String? = null
    var currentCityNormalized: String? = null
    var currentCityText: String? = null

    fun flush() {
        val day = currentDay ?: return
        result.add(ExchangeGroup(dayText = day, cityText = currentCityText, cards = builder.toList()))
        builder.clear()
    }

    for (card in sorted) {
        val dayText = Instant.ofEpochMilli(card.exchangeDate)
            .atZone(zoneId)
            .toLocalDate()
            .format(dayFormatter)
        val cityNormalized = card.exchangeCity?.trim().orEmpty()
        val cityText = cityNormalized.takeIf { it.isNotEmpty() }
        val shouldStartNewGroup =
            currentDay == null || currentDay != dayText || currentCityNormalized != cityNormalized
        if (shouldStartNewGroup) {
            if (builder.isNotEmpty()) flush()
            currentDay = dayText
            currentCityNormalized = cityNormalized
            currentCityText = cityText
        }
        builder.add(card)
    }
    if (builder.isNotEmpty()) flush()
    return result.toList()
}

/**
 * 搜索结果列表（页内浮层正文）：与主列表同一套分组卡片，只是数据源换成搜索结果。
 *
 * 2026-12-12：搜索从独立页面改成页内浮层后新增。滚动容器用 LazyColumn
 * （浮层正文是 ColumnScope，高度由外层给），卡片结构与主列表保持一致。
 */
@Composable
private fun ExchangeSearchResultList(
    groups: List<ExchangeGroup>,
    onCardClick: (IdentityCard) -> Unit,
) {
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        // 2026-12-12 用户「交换记录页的列表宽度（左右边距规范）以及小标题距离下方列表的距离
        // 都不对，参考音频页改改」：
        // 原来整块没有左右内边距，卡片直接贴屏幕边缘（截图里卡片顶到屏幕边）。
        // 音频页的口径是「卡片 16dp 起」，这里照抄。
        //（小标题已在同日按用户「搜索的那个左小角小标题去掉吧」整段删除，不再需要
        // 「小标题多缩进 12dp / 标题下方 10dp」那套，top 也一并从 8dp 收到 4dp ——
        //  免得搜索框与首张卡之间空一截。）
        contentPadding = PaddingValues(
            start = 16.dp + com.sennagiapp.mgaide.ui.home.LocalRailContentInset.current,
            end = 16.dp,
            top = 4.dp,
            bottom = navBarPadding + 16.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 2026-12-12 用户「交换记录页搜索的那个左小角小标题去掉吧」：
        // 原来这里有一个「找到 N 个结果」的小标题，与页面上方的搜索框重复表达同一件事，
        // 且它占据了列表第一项的位置、把首张卡片往下压了一截。整段删除。
        items(groups.size, key = { i -> "search_group_${i}_${groups[i].dayText}_${groups[i].cityText.orEmpty()}" }) { groupIndex ->
            val group = groups[groupIndex]
            Card(
                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ExchangeCardHeader(
                        dateText = group.dayText,
                        cityText = group.cityText,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        group.cards.chunked(2).forEach { rowCards ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rowCards.forEach { card ->
                                    IdentityCard(
                                        name = card.name,
                                        uid = card.id,
                                        avatarUrl = card.avatar,
                                        style = card.cardStyle ?: 0,
                                        webCardId = card.webCardId,
                                        backgroundGradient = card.backgroundGradient,
                                        backgroundImageUrl = card.backgroundImageUrl,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1.7f),
                                        cornerRadius = 12.dp,
                                        enableGlare = false,
                                        enableCraft = false,
                                        deferEnterUntilLoaded = true,
                                        onClick = { onCardClick(card) },
                                    )
                                }
                                if (rowCards.size == 1) {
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
