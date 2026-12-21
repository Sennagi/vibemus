package com.sennagiapp.mgaide.ui.tools

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MenuBook
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Surface
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator
import com.sennagiapp.mgaide.ui.home.libraryGridColumns
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.utils.openInExternalBrowser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import com.sennagiapp.mgaide.ui.home.openMediaViewer
import com.sennagiapp.mgaide.data.network.AppHttp
import com.sennagiapp.mgaide.data.local.AppJson

data class ArticleResponse(val Text: List<ArticleItem>)

data class ArticleItem(
    val title: String,
    val author: String,
    val date: String,
    val tag: String,
    val link: List<String>,
    val sourcelink: String,
    val cover: String,
    val source: String = ""
)

@Composable
fun ArticleRecScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var articles by remember { mutableStateOf<List<ArticleItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshKey) {
        isLoading = true
        error = null
        withContext(Dispatchers.IO) {
            try {
                val client = AppHttp.client
                val request = Request.Builder()
                    .url("https://cdn.lightxi.com/cloudreve/uploads/2026/05/17/NN7vkXWu_%E6%8E%A8%E8%8D%90%E6%96%87%E7%AB%A0.json")
                    .build()
                val response = client.newCall(request).execute()
                val body = response.body?.string()
                    ?: throw IOException(tr("响应内容为空", ja = "レスポンスが空です", en = "Empty response", hk = "回應內容為空"))
                val gson = AppJson.gson
                val type = object : TypeToken<ArticleResponse>() {}.type
                val data: ArticleResponse? = gson.fromJson(body, type)
                articles = data?.Text ?: emptyList()
            } catch (e: Exception) {
                error = e.message
                    ?: tr("网络请求失败", ja = "通信に失敗しました", en = "Request failed", hk = "網絡請求失敗")
            } finally {
                isLoading = false
            }
        }
    }

    // 大屏适配（2026-11-14 用户口径「文章推荐页做一下大屏适配，像曲库页一样启用动态网格，
    // 仅横屏和大屏的横竖屏时启用」）：手机竖屏仍旧是单列大卡；手机横屏、以及宽屏（平板）
    // 的横竖屏改成与曲库同口径的动态列网格（列数见 libraryGridColumns，卡宽 160dp）。
    val configuration = LocalConfiguration.current
    val gridEnabled = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
        configuration.screenWidthDp >= 600

    // 列数按**实测可用宽度**算（大屏横屏时左侧栏会占掉一部分，用 screenWidthDp 会多算一列）。
    // 2026-11-15 用户口径「你这个文章推荐页的网格不用那么多，2-3 格之间调整就行了」：
    // 曲库那套列数最多到 6 列，文章卡文字多、卡太窄标题全被省略，这里封顶 3 列。
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (gridEnabled) {
            libraryGridColumns(maxWidth.value.toInt())
                .coerceAtMost(3)
                .coerceAtMost(articles.size.coerceAtLeast(1))
        } else {
            1
        }
        // 间距固定 12dp，卡片按行宽**弹性平分**：如果还锁 160dp 卡宽，2~3 列时余量全摊到
        // 列间距上，中间会空出一大块（用户截图里两列卡之间就是这种大片空白）。
        val columnGap = 12.dp

        MgListPage(
            title = tr("文章推荐", ja = "記事推薦", en = "Articles", hk = "文章推薦"),
            showLargeTitle = true,
            onBack = onBack
        ) {
            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        MgInfiniteProgressIndicator()
                    }
                }
            } else if (error != null) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = tr("加载失败", ja = "読み込み失敗", en = "Failed to load", hk = "載入失敗") + ": $error",
                                color = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Surface(
                                onClick = { refreshKey++ },
                                shape = RoundedCornerShape(12.dp),
                                color = MiuixTheme.colorScheme.surface,
                                modifier = Modifier.height(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = tr("重试", ja = "再試行", en = "Retry", hk = "重試"),
                                        color = MaterialTheme.colorScheme.primary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 32.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (articles.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tr("暂无文章推荐", ja = "おすすめ記事がありません", en = "No articles yet", hk = "暫無文章推薦"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (gridEnabled) {
                // 网格：一行一个 item（与曲库页同样的「列表行模拟网格」做法），
                // 卡片按行宽弹性平分、末行左对齐且与上一排等宽。
                val rowCount = (articles.size + columns - 1) / columns
                items(rowCount) { rowIndex ->
                    val start = rowIndex * columns
                    val end = minOf(start + columns, articles.size)
                    Row(
                        // 行内等高：标题可能 1 行也可能 2 行，不拉齐的话一排卡片参差不齐
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(columnGap)
                    ) {
                        for (index in start until end) {
                            ArticleCard(
                                article = articles[index],
                                gridMode = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                        // 末行不满时补等宽空位，别让最后剩下的那张被 weight 拉成一整行宽
                        repeat(columns - (end - start)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                items(articles) { article ->
                    ArticleCard(article = article)
                }
            }
        }
    }
}

/**
 * 文章卡片。
 *
 * [gridMode] = true 时按大屏网格里的定宽卡渲染（外部给宽度、去掉自身左右 20dp 外边距，
 * 封面改成 1:1，作者/tag 收敛到一行），单列模式一切照旧。
 */
@Composable
fun ArticleCard(
    article: ArticleItem,
    gridMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    var isPressed by remember { mutableStateOf(false) }
    val pressEasing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)
    val pressedAlpha by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = if (isPressed) {
            tween(durationMillis = 100, easing = pressEasing)
        } else {
            spring(stiffness = 400f, dampingRatio = 0.8f)
        },
        label = "article_alpha"
    )
    Card(
        cornerRadius = 16.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        modifier = modifier
            .then(
                // 单列沿用原来的「铺满 + 左右 20dp」；网格里宽度由行容器给，外边距也由行给
                if (gridMode) Modifier else Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            )
            .graphicsLayer {
                alpha = pressedAlpha
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        tryAwaitRelease()
                        isPressed = false
                    },
                    onTap = {
                        val picUrls = article.link.map { it.trim('`').trim() }.filter { it.isNotBlank() }
                        if (picUrls.isNotEmpty()) {
                            openMediaViewer(
                                Route.LyricBook(
                                    title = article.title,
                                    urlsJson = AppJson.gson.toJson(picUrls),
                                    verticalMode = true,
                                    sourceLink = article.sourcelink.trim('`').trim().takeIf { it.isNotBlank() }
                                )
                            )
                        }
                    },
                    onLongPress = {
                        val url = article.sourcelink.trim('`').trim()
                        if (url.isNotBlank()) {
                            openInExternalBrowser(context, url)
                        }
                    }
                )
            }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            val coverUrl = article.cover.trim('`')
            if (coverUrl.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        // 网格卡是弹性宽度（2~3 列平分），封面高度压到 150dp 保持横向比例
                        // （不用 aspectRatio：行内做了 IntrinsicSize 等高测量）
                        .height(if (gridMode) 150.dp else 160.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                ) {
                    AsyncImage(
                        model = coverUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            Text(
                text = article.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = article.author,
                    // 窄卡里作者名可能很长：让出空间、单行省略，日期始终可见
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = article.date,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (article.tag.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                val tags = article.tag.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                // 网格卡宽度有限，标签最多留两个（超出省略），避免撑出卡外
                val shownTags = if (gridMode) tags.take(2) else tags
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    shownTags.forEach { tag ->
                        Box(
                            modifier = Modifier
                                .then(if (gridMode) Modifier.weight(1f, fill = false) else Modifier)
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
