package com.sennagiapp.mgaide.ui.tools

import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sennagiapp.mgaide.data.model.DishItem
import com.sennagiapp.mgaide.data.model.SnackItem
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHeight
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconButtonSize
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconSize
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarTitleFontSize
import com.sennagiapp.mgaide.ui.components.XiamenDishCard
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase
import com.google.gson.Gson
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.ui.theme.resolveAppBackgroundArgb
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.data.local.AppJson

@Composable
@OptIn(ExperimentalFoundationApi::class)
fun SnackDetailScreen(item: SnackItem, onBack: () -> Unit) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val density = LocalDensity.current
    val scrollState = rememberScrollState()
    val clipboardManager = LocalClipboardManager.current
    val collapseThresholdPx = remember(density) {
        with(density) { (300.dp - SecondaryTopBarHeight).toPx() }
    }
    val isCollapsed by remember {
        derivedStateOf { scrollState.value.toFloat() > collapseThresholdPx }
    }
    val topBarAlpha by animateFloatAsState(if (isCollapsed) 1f else 0f, label = "snackDetailTopBarAlpha")
    val titleAlpha by animateFloatAsState(if (isCollapsed) 1f else 0f, label = "snackDetailTopBarTitleAlpha")
    val topBarIconButtonColor = MiuixTheme.colorScheme.surfaceContainer

    val introParts = remember(item.intro, item.reviews) {
        if (item.reviews.isNotEmpty()) {
            SnackIntroParts(
                description = item.intro.replace("\r\n", "\n").trim(),
                reviews = parseReviewEntries(item.reviews)
            )
        } else {
            parseSnackIntro(item.intro)
        }
    }
    val hanserShops = remember(item.shops) {
        item.shops
            .distinctBy { it.name.trim() }
            .filter { it.name.isNotBlank() }
    }

    Scaffold(
        containerColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface),
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .bounceOverscroll()
                            .verticalScroll(scrollState)
                            .padding(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(300.dp)
                        ) {
                            val posterUrl = item.posterUrl.trim()
                            if (posterUrl.isNotEmpty()) {
                                AsyncImage(
                                    model = posterUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .offset(y = (-20).dp)
                                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                                .background(MiuixTheme.colorScheme.surface)
                                .padding(top = 24.dp, bottom = 24.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                                Text(
                                    text = item.name,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.pointerInput(item.name) {
                                        detectTapGestures(
                                            onLongPress = {
                                                clipboardManager.setText(AnnotatedString(item.name))
                                            }
                                        )
                                    }
                                )

                                if (introParts.description.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = introParts.description,
                                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.pointerInput(introParts.description) {
                                            detectTapGestures(
                                                onLongPress = {
                                                    val raw = introParts.description.trim()
                                                    if (raw.isNotBlank()) {
                                                        clipboardManager.setText(AnnotatedString(raw))
                                                    }
                                                }
                                            )
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                                Text(
                                    text = tr("评价", ja = "レビュー", en = "Reviews", hk = "評價"),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                if (introParts.reviews.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                        introParts.reviews.forEach { review ->
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = review.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onBackground
                                                )
                                                Text(
                                                    text = review.content,
                                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(80.dp)
                                    ) {}
                                }
                            }

                            if (hanserShops.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(24.dp))

                                Text(
                                    text = tr("Hanser推荐店铺", ja = "Hanser おすすめの店", en = "Shops Hanser recommends", hk = "Hanser推薦店鋪"),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(horizontal = 24.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                Column(
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    hanserShops.chunked(2).forEach { rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            rowItems.forEach { shop ->
                                                val shopCover = shop.images.firstOrNull { it.isNotBlank() }.orEmpty()
                                                XiamenDishCard(
                                                    item = if (shopCover.isNotBlank()) shop.copy(imageUrl = shopCover) else shop,
                                                    modifier = Modifier.weight(1f),
                                                    onClick = { navController?.push(Route.StoreDetail(itemJson = AppJson.gson.toJson(shop))) }
                                                )
                                            }

                                            if (rowItems.size == 1) {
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

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MiuixTheme.colorScheme.surface.copy(alpha = topBarAlpha))
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(SecondaryTopBarHeight)
                        .padding(horizontal = SecondaryTopBarHorizontalPadding),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(SecondaryTopBarIconButtonSize)
                            .clip(CircleShape)
                            .background(topBarIconButtonColor)
                            .clickable { onBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBackIosNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(SecondaryTopBarIconSize)
                        )
                    }

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        val offsetPx = with(density) { 12.dp.roundToPx() }
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isCollapsed,
                            enter = slideInVertically(initialOffsetY = { offsetPx }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { offsetPx }) + fadeOut()
                        ) {
                            Text(
                                text = item.name,
                                fontSize = SecondaryTopBarTitleFontSize,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.size(SecondaryTopBarIconButtonSize))
                }
            }
        }
    }
}

private data class SnackIntroParts(
    val description: String,
    val reviews: List<ReviewEntry>
)

private data class ReviewEntry(
    val rawName: String,
    val displayName: String,
    val content: String
)

private fun reviewerDisplayName(rawName: String): String {
    return rawName
}

private fun parseReviewEntries(reviews: List<String>): List<ReviewEntry> {
    return reviews.mapNotNull { raw ->
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return@mapNotNull null
        val parsed = splitReviewerBlock(trimmed)
        if (parsed != null) {
            ReviewEntry(
                rawName = parsed.first,
                displayName = reviewerDisplayName(parsed.first),
                content = parsed.second
            )
        } else {
            // displayName 是解析出来的「评价者名」，缺名时兜底成「评价」二字；
            // 它属于数据而非界面文案，翻译反而会显示成怪异的作者名，故保留中文。
            ReviewEntry(rawName = "", displayName = "评价", content = trimmed)
        }
    }
}

private fun parseSnackIntro(intro: String): SnackIntroParts {
    val normalized = intro.replace("\r\n", "\n").trim()
    if (normalized.isBlank()) return SnackIntroParts(description = "", reviews = emptyList())

    val blocks = normalized
        .split(Regex("\n\\s*\n"))
        .map { it.trim() }
        .filter { it.isNotBlank() }

    val reviews = mutableListOf<ReviewEntry>()
    val descBlocks = mutableListOf<String>()

    blocks.forEach { block ->
        val parsed = splitReviewerBlock(block)
        if (parsed != null) {
            reviews.add(
                ReviewEntry(
                    rawName = parsed.first,
                    displayName = reviewerDisplayName(parsed.first),
                    content = parsed.second
                )
            )
        } else {
            descBlocks.add(block)
        }
    }

    return SnackIntroParts(
        description = descBlocks.joinToString("\n\n").trim(),
        reviews = reviews
    )
}

private fun splitReviewerBlock(block: String): Pair<String, String>? {
    val trimmed = block.trim()
    if (trimmed.isBlank()) return null
    val idxs = listOf(trimmed.indexOf(':'), trimmed.indexOf('：')).filter { it > 0 }
    val idx = idxs.minOrNull() ?: return null
    val name = trimmed.substring(0, idx).trim()
    val content = trimmed.substring(idx + 1).trim().trimStart(':', '：', ' ')
    if (name.isBlank() || content.isBlank()) return null
    if (name.length > 12) return null
    return name to content
}
