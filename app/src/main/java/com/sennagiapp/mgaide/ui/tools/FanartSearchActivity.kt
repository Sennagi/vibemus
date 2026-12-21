package com.sennagiapp.mgaide.ui.tools

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.data.repository.WallpaperRepository
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.sennagiapp.mgaide.ui.home.HomeSearchPageTopBar
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import java.util.Locale
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import com.sennagiapp.mgaide.ui.theme.isBlurSupported
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.BlurDefaults.blurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as miuixRememberLayerBackdrop
import com.kyant.backdrop.backdrops.LayerBackdrop as kyantLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberScreenBackdrop
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.home.openMediaViewer
import com.sennagiapp.mgaide.ui.tools.isLikelyVideoUrl
import com.sennagiapp.mgaide.ui.home.viewerThumbCornerRadiusFor
import com.sennagiapp.mgaide.ui.home.viewerThumbRectFor
import com.sennagiapp.mgaide.ui.home.viewerThumbRotationFor
import com.sennagiapp.mgaide.data.local.AppJson

@Composable
internal fun FanartSearchScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val gridState = rememberLazyStaggeredGridState()

    var query by rememberSaveable { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var cloudItems by remember { mutableStateOf(emptyList<com.sennagiapp.mgaide.data.network.CloudWallpaperItem>()) }

    LaunchedEffect(Unit) {
        isLoading = true
        cloudItems = WallpaperRepository.fetchCollection()
        isLoading = false
    }

    val allItems = remember(cloudItems) {
        cloudItems
            .mapIndexed { index, item -> item.toWallpaperItem(fallbackIndex = index) }
            .sortedByDescending { wallpaperDateSortKey(it.date) }
    }

    val normalizedQuery = remember(query) { query.trim().lowercase(Locale.ROOT) }
    val results = remember(allItems, normalizedQuery) {
        if (normalizedQuery.isBlank()) {
            allItems.take(60)
        } else {
            allItems.filter { item ->
                val haystacks = buildList {
                    add(item.pid)
                    add(item.title)
                    add(item.author)
                    add(item.source.orEmpty())
                    add(item.date.orEmpty())
                    add(item.type.orEmpty())
                    addAll(item.tags)
                }
                haystacks.any { it.trim().lowercase(Locale.ROOT).contains(normalizedQuery) }
            }
        }
    }

    fun openViewer(items: List<WallpaperItem>, startIndex: Int) {
        val item = items.getOrNull(startIndex) ?: return
        // 原值是「漫画」在早前某次编码转换中被写坏的乱码，导致漫画永远进不了图册模式。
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
        // 共享元素起点：搜索结果卡片和曲库一样会上报窗口矩形，这里必须带上，
        // 否则点开就是"没有飞入飞出"的硬切。
        val src = viewerThumbRectFor(url)
        openMediaViewer(Route.LyricBook(
            title = item.title.ifBlank { item.author },
            urlsJson = AppJson.gson.toJson(listOf(url)),
            detailFieldsJson = AppJson.gson.toJson(detailFields),
            sourceLink = item.sourcelink,
            // 动态壁纸：预览图带过去，打开/关闭都用它飞（只有真图片才带，mp4 不能当预览图解码）
            posterUrl = item.imageUrl
                .orEmpty()
                .trim()
                .takeIf { it.isNotBlank() && !it.isLikelyVideoUrl() },
            srcLeft = src?.left ?: 0f,
            srcTop = src?.top ?: 0f,
            srcRight = src?.right ?: 0f,
            srcBottom = src?.bottom ?: 0f,
            srcRotation = viewerThumbRotationFor(url),
            srcCornerRadius = viewerThumbCornerRadiusFor(url),
        ))
    }

    val searchDensity = LocalDensity.current
    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    val searchBlurSurface = MiuixTheme.colorScheme.surface
    val screenBackdrop = rememberScreenBackdrop(backgroundColor = searchBlurSurface)
    val topAppBarColors: BlurColors? = if (advancedMaterial) blurColors(
        blendColors = listOf(
            BlendColorEntry(
                searchBlurSurface.copy(alpha = 0.75f),
                BlurBlendMode.SrcOver
            )
        ),
        brightness = 0f,
        contrast = 1f,
        saturation = 1f
    ) else null
    var searchExpanded by remember { mutableStateOf(false) }
    var searchTopBarHeight by remember { mutableStateOf(0.dp) }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (advancedMaterial && screenBackdrop != null) Modifier.layerBackdrop(screenBackdrop) else Modifier)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(searchBlurSurface)
                        .imePadding()
                ) {
                    if (!isLoading && results.isEmpty() && normalizedQuery.isNotBlank()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
                                    text = tr("无结果", ja = "該当なし", en = "No results", hk = "無結果"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        val columns = when {
                            LocalConfiguration.current.screenWidthDp >= 1000 -> 5
                            LocalConfiguration.current.screenWidthDp >= 840 -> 4
                            LocalConfiguration.current.screenWidthDp >= 600 -> 3
                            else -> 2
                        }
                        Box(modifier = Modifier.fillMaxSize().bounceOverscroll()) {
                            LazyVerticalStaggeredGrid(
                                state = gridState,
                                columns = StaggeredGridCells.Fixed(columns),
                                contentPadding = PaddingValues(
                                    start = 20.dp,
                                    end = 20.dp,
                                    top = searchTopBarHeight,
                                    bottom = 24.dp + navBarPadding
                                ),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalItemSpacing = 14.dp,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(count = results.size, key = { index -> results[index].id }) { index ->
                                    val item = results[index]
                                    Box(modifier = playfulGridItemModifier(item.id)) {
                                        WallpaperCard(item = item, showBadge = true, onClick = { openViewer(results, index) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        HomeSearchPageTopBar(
            searchQuery = query,
            onSearchQueryChange = { query = it },
            searchExpanded = searchExpanded,
            onSearchExpandedChange = { expanded ->
                if (!expanded) {
                    // keep search open, just collapse the bar
                }
            },
            onBack = { onClose() },
            placeholder = tr("输入图片标题、作者、日期", ja = "タイトル・作者・日付で検索", en = "Search title, author, date", hk = "輸入圖片標題、作者、日期"),
            miuixBackdrop = screenBackdrop,
            topAppBarColors = topAppBarColors,
            onHeightChange = { h -> searchTopBarHeight = with(searchDensity) { h.toDp() } },
            modifier = Modifier.fillMaxWidth()
        )
    }
}


