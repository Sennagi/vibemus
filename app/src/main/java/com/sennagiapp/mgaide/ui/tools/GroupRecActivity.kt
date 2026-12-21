package com.sennagiapp.mgaide.ui.tools

import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.animation.LinearInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.icon.MiuixIcons
import androidx.compose.material3.*
import androidx.compose.runtime.mutableIntStateOf
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.data.model.QqGroupItem
import com.sennagiapp.mgaide.data.network.RetrofitClient
import com.sennagiapp.mgaide.ui.components.GlassTabTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.MgGlassTabRow
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarAction
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.search.GlassSearchOverlay
import com.sennagiapp.mgaide.ui.search.glassSearchBarTransition
import com.sennagiapp.mgaide.ui.search.rememberGlassSearchBarAlpha
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.ui.components.TabRowVariant
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.Collator
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GroupRecScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    var tabIndex by rememberSaveable { mutableIntStateOf(0) }
    var isSearching by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var groups by remember { mutableStateOf<List<QqGroupItem>>(emptyList()) }
    val pulseAlpha = rememberPulseAlpha(enabled = isLoading)

    // ── 搜索态的顶栏 / 内容区退场（2026-12-02 用户「搜索动画要和首页一样，
    //    点击搜索时原本的顶栏和列表要有动画」）──────────────────────────────
    //
    // 首页（HomeScreen）进搜索态是**三件事同时发生**，这里逐条对齐：
    //  ① 原顶栏内容层：淡出 + 缩到 0.9 + 50px 模糊 —— `glassSearchBarTransition`；
    //  ② 内容区：上移 40dp + 淡出（220ms FastOutSlowInEasing）—— `glassContentShift`；
    //  ③ 搜索浮层自己从状态栏落下（GlassSearchOverlay 内部已实现，本页早就用上了）。
    // 此前本页只有 ③，① ② 完全没有，所以点搜索是「浮层凭空盖上来」，原页面一动不动。
    //
    // 复用首页那两条曲线而不是另写一套：`rememberGlassSearchBarAlpha` 与
    // `glassSearchBarTransition` 就在 ui/search/GlassSearchOverlay.kt 里，本来就是为
    // 「任意页面接入整页搜索」准备的，同一模块内 internal 可见。
    val searchBarAlpha = rememberGlassSearchBarAlpha(isSearching)
    val searchContentShift by animateFloatAsState(
        targetValue = if (isSearching) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "groupSearchContentShift",
    )

    LaunchedEffect(Unit) {
        isLoading = true
        errorText = null
        groups = emptyList()
        try {
            groups = RetrofitClient.apiService.getQqGroupList()
        } catch (e: Exception) {
            errorText = e.message?.trim().takeIf { !it.isNullOrBlank() }
                ?: tr("加载失败", ja = "読み込み失敗", en = "Failed to load", hk = "載入失敗")
        } finally {
            isLoading = false
        }
    }

    val displayedGroups = remember(groups, tabIndex, searchQuery) {
        val query = searchQuery.trim()
        val base =
            if (tabIndex == 0) groups.filter { it.cleanedCategory() == "常规" }
            else groups.filter { it.cleanedCategory() == "城市" }

        val queryFiltered = if (query.isBlank()) {
            base
        } else {
            val q = query.lowercase(Locale.getDefault())
            base.filter { matchesQuery(it, q) }
        }

        sortGroups(queryFiltered)
    }

    Box(modifier = Modifier.fillMaxSize()) {
    MgListPage(
        title = tr("群聊推荐", ja = "グループ推薦", en = "Group picks", hk = "群聊推薦"),
        onBack = onBack,
        actions = {
            // 2026-11-23 用户反馈「很多子页面右上角的那些按钮没有被改造」：
            // 统一换成玻璃操作钮，跟左侧返回钮同材质、同滚动联动。
            // 2026-11-30 用户「搜索动画/页面/逻辑改成首页右下角那个一样」：
            // 顶栏不再原地切成输入框，只留一颗常驻搜索钮，搜索交给整页玻璃浮层。
            // 2026-12-02 用户要求「修改群聊推荐页的右上角按钮」：换玻璃图标集 + 28dp，
            // 与左侧返回钮同族等大（`Basic.Search` 是 24dp 网格，画在 22dp 里偏小）。
            MgGlassTopBarAction(
                icon = MgaideIcons.Search,
                contentDescription = tr("搜索", ja = "検索", en = "Search", hk = "搜尋"),
                iconSize = 28.dp,
            ) { isSearching = true }
        },
        topBarBottomContent = {
            // 搜索态淡出（2026-12-02）：tab 行在顶栏的 bottomContent 槽位里，
            // 不经过 contentModifier，所以要自己挂一条同样的 alpha —— 否则顶栏标题淡走了、
            // 轨道 tab 还孤零零留在原位。这里只淡出不缩放：tab 是横向铺满的一条，
            // 跟着 0.9 缩放会明显缩边，与首页（首页 tab 在页面内、随内容盒整体淡出）观感不一致。
            Box(
                modifier = Modifier.graphicsLayer { alpha = searchBarAlpha.value }
            ) {
            BoxWithConstraints {
                // 2026-11-30 用户「小镇助手页和群聊推荐页的轨道 tab 左右边距不对，
                // 现在他似乎和下面的列表左右边距一致了」：
                // 这里原来是写死的 16.dp（更早是 20dp），两个值都跟列表卡片外边距纠缠。
                // 改用项目已有的 [GlassTabTopBarHorizontalPadding]（= miuix 官方
                // GlassTopAppBarDefaults.HorizontalPadding，反编译确认为 12dp），
                // 与返回按钮左边缘对齐。原变量名 listHorizontalPadding 也随之取消 ——
                // 它和列表的边距本来就不该是同一个值。
                val tabHorizontalPadding = GlassTabTopBarHorizontalPadding
                val isTablet = maxWidth > 600.dp

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = tabHorizontalPadding),
                    contentAlignment = if (isTablet) Alignment.TopStart else Alignment.Center
                ) {
                    // 2026-11-23 工具页子页面 tab 统一换 miuix 玻璃 tab（有轨道 → 玻璃有轨道变体）。
                    // 在 GlassTopAppBar 的 bottomContent 槽位内，backdrop 自动继承顶栏采样背板。
                    MgGlassTabRow(
                        tabs = listOf(
                            tr("常规", ja = "通常", en = "General", hk = "常規"),
                            tr("城市", ja = "地域", en = "City", hk = "城市"),
                        ),
                        selectedIndex = tabIndex,
                        onSelect = { tabIndex = it },
                        modifier = Modifier.fillMaxWidth(),
                        segmented = true,
                    )
                }
            }
            }
        },
        // 顶栏内容层退场（首页同一条：0.9 缩放 + 50px 模糊 + 150ms 淡出）
        topBarContentModifier = Modifier.glassSearchBarTransition(isSearching) {
            searchBarAlpha.value
        },
        // 内容区退场（首页同一条：上移 40dp + 同步淡出）
        contentTransitionModifier = Modifier.graphicsLayer {
            alpha = searchBarAlpha.value
            translationY = -40.dp.toPx() * searchContentShift
        },
    ) {
        if (isLoading) {
            items(7) { index ->
                GroupRowSkeletonCard(
                    pulseAlpha = pulseAlpha,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    isFirst = index == 0
                )
            }
        } else if (errorText != null) {
            item {
                Text(
                    text = errorText.orEmpty(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        } else if (displayedGroups.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val nullDrawable = remember(context) {
                        try {
                            val source = android.graphics.ImageDecoder.createSource(context.resources, R.drawable.null_state)
                            android.graphics.ImageDecoder.decodeDrawable(source) { _, _, _ -> }
                        } catch (_: Throwable) {
                            null
                        }
                    }
                    var emptyGifPlayed by remember { mutableStateOf(false) }
                    if (nullDrawable != null) {
                        AndroidView(
                            factory = { ctx ->
                                android.widget.ImageView(ctx).apply {
                                    setImageDrawable(nullDrawable)
                                }
                            },
                            modifier = Modifier.size(120.dp),
                            update = {
                                if (!emptyGifPlayed && nullDrawable is android.graphics.drawable.AnimatedImageDrawable && !nullDrawable.isRunning) {
                                    nullDrawable.repeatCount = 0
                                    nullDrawable.start()
                                    emptyGifPlayed = true
                                }
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = tr("暂无群聊", ja = "グループがありません", en = "No groups yet", hk = "暫無群聊"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            items(
                count = displayedGroups.size,
                key = { index ->
                    val item = displayedGroups[index]
                    val name = item.cleanedName()
                    val link = item.cleanedGroupLink().orEmpty()
                    "$name|$link|$index"
                }
            ) { index ->
                val item = displayedGroups[index]
                GroupRowCard(
                    item = item,
                    onClick = {
                        val link = item.cleanedGroupLink()
                        if (link.isNullOrBlank()) return@GroupRowCard
                        openGroupLinkInQq(context, link)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                )
            }
        }
    }

        // ── 首页同款整页搜索浮层（2026-11-30 用户口径）─────────────────────
        //
        // 常驻组合、用 expanded 驱动：GlassSearchOverlay 靠 updateTransition(expanded)
        // 演进出场，只有先以 false 组合过、再切成 true 才会有「搜索框落下 + 取消钮滑入」。
        // 内容仍是**本页**的群列表，不是首页那份搜索结果。
        GlassSearchOverlay(
            expanded = isSearching,
            onDismissRequest = {
                isSearching = false
                searchQuery = ""
            },
            label = tr("搜索QQ群名称或号码", ja = "QQグループ名・番号で検索", en = "Search QQ group name or number", hk = "搜尋QQ群名稱或號碼"),
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            modifier = Modifier.fillMaxSize(),
        ) { overlayQuery ->
            // 2026-12-02 用户「进入搜索时，如果没有输入文字就不要显示列表，输入才显示结果」：
            // 此前这里直接铺 displayedGroups —— 而空查询时它等于按 tab 过滤后的全量列表，
            // 于是浮层一打开就把整份群列表当成「搜索结果」摆在下面。
            // 现在空查询不渲染任何列表（浮层只有搜索框，键盘已自动弹出，等输入）。
            if (overlayQuery.isBlank()) return@GlassSearchOverlay
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 12.dp, bottom = 120.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    count = displayedGroups.size,
                    key = { index ->
                        val item = displayedGroups[index]
                        val name = item.cleanedName()
                        val link = item.cleanedGroupLink().orEmpty()
                        "search|$name|$link|$index"
                    },
                ) { index ->
                    val item = displayedGroups[index]
                    GroupRowCard(
                        item = item,
                        onClick = {
                            val link = item.cleanedGroupLink()
                            if (link.isNullOrBlank()) return@GroupRowCard
                            openGroupLinkInQq(context, link)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    )
                }
            }
        }
    }

}

@Composable
private fun rememberPulseAlpha(enabled: Boolean): Float {
    val alphaState = remember { mutableStateOf(0.45f) }
    DisposableEffect(enabled) {
        if (!enabled) {
            alphaState.value = 0.45f
            return@DisposableEffect onDispose { }
        }
        val animator = ValueAnimator.ofFloat(0.35f, 0.75f).apply {
            duration = 900L
            repeatMode = ValueAnimator.REVERSE
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener { alphaState.value = (it.animatedValue as Float) }
        }
        animator.start()
        onDispose { animator.cancel() }
    }
    return alphaState.value
}

@Composable
private fun CityPickerCard(
    selectedCity: String?,
    options: List<String>,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 12.dp)
        ) {
            Text(
                text = tr("城市", ja = "地域", en = "City", hk = "城市"),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // "全部" 是内部哨兵值（下面两处 `city == "全部"` 依赖），保持中文；显示时单独译
            val displayOptions = remember(options) { listOf("全部") + options }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(displayOptions.size, key = { displayOptions[it] }) { index ->
                    val city = displayOptions[index]
                    val selected = if (city == "全部") selectedCity.isNullOrBlank() else selectedCity == city
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onSelect(if (city == "全部") null else city)
                        },
                        label = {
                            Text(
                                text = groupRecCityLabel(city),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupRowSkeletonCard(
    pulseAlpha: Float,
    modifier: Modifier = Modifier,
    isFirst: Boolean = false
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = pulseAlpha))
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                val titleWidth = if (isFirst) 0.62f else 0.52f
                Box(
                    modifier = Modifier
                        .fillMaxWidth(titleWidth)
                        .height(16.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = pulseAlpha))
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = pulseAlpha))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.56f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = pulseAlpha))
                )
            }

            Box(
                modifier = Modifier
                    .padding(start = 10.dp, top = 8.dp)
                    .height(32.dp)
                    .width(46.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = pulseAlpha))
            )
        }
    }
}

private fun matchesQuery(item: QqGroupItem, queryLower: String): Boolean {
    val name = item.cleanedName().lowercase(Locale.getDefault())
    val desc = item.cleanedDescription().lowercase(Locale.getDefault())
    val tags = item.cleanedTags().joinToString(separator = " ").lowercase(Locale.getDefault())
    return name.contains(queryLower) || desc.contains(queryLower) || tags.contains(queryLower)
}

private fun sortGroups(list: List<QqGroupItem>): List<QqGroupItem> {
    val pinned = list
        .filter { it.pinOrder != null }
        .sortedBy { it.pinOrder }

    val collator = Collator.getInstance(Locale.CHINA)
    val normal = list
        .filter { it.pinOrder == null }
        .sortedWith { a, b ->
            val ao = a.shelfOrder ?: Int.MIN_VALUE
            val bo = b.shelfOrder ?: Int.MIN_VALUE
            if (ao != bo) bo.compareTo(ao) else collator.compare(a.cleanedName(), b.cleanedName())
        }

    return pinned + normal
}

/** 城市筛选的「全部」哨兵 → 显示文案；其余城市名是数据值，原样返回。 */
private fun groupRecCityLabel(key: String): String =
    if (key == "全部") tr("全部", ja = "すべて", en = "All", hk = "全部") else key
