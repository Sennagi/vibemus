package com.sennagiapp.mgaide.ui.tools

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.*
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Info
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.material3.*
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.utils.openInExternalBrowser

import androidx.compose.foundation.clickable
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import com.sennagiapp.mgaide.data.network.AppHttp
import com.sennagiapp.mgaide.data.local.AppJson

@Composable
internal fun EventInfoScreen(onBack: () -> Unit) {
    EventContent(onBack = onBack)
}

@Composable
fun EventContent(onBack: () -> Unit) {
    var events by remember { mutableStateOf<List<EventData>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val skeletonAlpha by rememberInfiniteTransition(label = "event_skeleton_alpha")
        .animateFloat(
            initialValue = 0.45f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "event_skeleton_alpha_anim"
        )

    LaunchedEffect(refreshKey) {
        isLoading = true
        loadError = null
        scope.launch(Dispatchers.IO) {
            try {
                val client = AppHttp.client
                val request = Request.Builder()
                    .url("https://cdn.lightxi.com/cloudreve/uploads/2026/05/17/dhf7QOgZ_%E6%B4%BB%E5%8A%A8%E6%83%85%E6%8A%A5.json")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) throw IOException("HTTP ${response.code}")

                    val responseData = response.body?.string()
                        ?: throw IOException(tr("响应内容为空", ja = "レスポンスが空です", en = "Empty response", hk = "回應內容為空"))
                    val eventResponse = AppJson.gson.fromJson(responseData, EventResponse::class.java)
                    withContext(Dispatchers.Main) {
                        events = eventResponse?.events ?: emptyList()
                        isLoading = false
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    loadError = e.message
                        ?: tr("网络请求失败", ja = "通信に失敗しました", en = "Request failed", hk = "網絡請求失敗")
                    isLoading = false
                }
            }
        }
    }

    MgListPage(title = tr("活动情报", ja = "イベント情報", en = "Events", hk = "活動情報"), onBack = onBack) {
        if (isLoading) {
            items(6) {
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    EventSkeletonCard(alpha = skeletonAlpha)
                }
            }
        } else if (loadError != null) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = tr("加载失败", ja = "読み込み失敗", en = "Failed to load", hk = "載入失敗") + ": $loadError",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
        } else if (events.isEmpty()) {
            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tr("暂无活动情报", ja = "イベント情報がありません", en = "No events yet", hk = "暫無活動情報"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(events) { event ->
                Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                    EventCard(event)
                }
            }
        }
    }
}

data class EventResponse(val events: List<EventData>)

data class EventData(
    val name: String,
    val location: String,
    val date: String,
    val status: String,
    val link: List<EventLink>? = null,
    val tips: List<EventTip>? = null
)

data class EventLink(
    val ltitle: String,
    val ltag: String,
    val llink: String
)

data class EventTip(
    val ttype: String,
    val tcontent: String
)

@Composable
fun EventCard(event: EventData) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val validLinks = event.link?.filter { it.llink.isNotBlank() } ?: emptyList()
    val hasValidLink = validLinks.isNotEmpty()

    // 备注折叠状态（同 NexioSchedule 更新日志：Chevron 旋转 + AnimatedVisibility）
    var tipsExpanded by remember(event.name) { mutableStateOf(false) }
    val tipsRotation by animateFloatAsState(
        targetValue = if (tipsExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "tipsChevronRotation"
    )

    Card(
        onClick = { tipsExpanded = !tipsExpanded },
        cornerRadius = 20.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        showIndication = true, // 整卡覆盖 miuix 按压反馈
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = event.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 10.dp)
                )
                StatusChip(event.status)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.LocationOn,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = event.location,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.outline
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = event.date,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            // 备注信息默认折叠（NexioSchedule 更新日志同款：Chevron 旋转 + AnimatedVisibility）
            if (!event.tips.isNullOrEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr("备注信息", ja = "備考", en = "Notes", hk = "備註資訊"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (tipsExpanded) {
                            tr("收起", ja = "閉じる", en = "Collapse", hk = "收起")
                        } else {
                            tr("展开", ja = "展開", en = "Expand", hk = "展開")
                        },
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(20.dp)
                            .graphicsLayer { rotationZ = tipsRotation }
                    )
                }
                AnimatedVisibility(
                    visible = tipsExpanded,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    // AnimatedVisibility 内容槽是 Box 式单组合槽，多条 Row 会全部叠在同一
                    // 位置；必须包 Column 逐条纵排
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        event.tips.forEach { tip ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.padding(bottom = 6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 6.dp, end = 8.dp)
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    if (tip.ttype.isNotBlank()) {
                                        Text(
                                            text = tip.ttype,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = tip.tcontent,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (hasValidLink) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    onClick = {
                        navController?.push(Route.EventLinkList(linksJson = AppJson.gson.toJson(validLinks), eventName = event.name))
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = MiuixTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = tr("查看更多资讯", ja = "もっと見る", en = "See more", hk = "查看更多資訊"),
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * 活动状态胶囊：**完全由 JSON 的 status 文字自动识别**（2026-11-27 用户口径）。
 *
 *  - 「已结束」→ 纯背景色、无脉冲、文字用卡片色（最安静的一档，不抢视线）
 *  - 「进行中」→ 绿色流动渐变
 *  - 「即将开始」→ 橙色流动渐变
 *  - 其它任何文字 → **特殊状态**：橙色流动渐变（JSON 里写了自定义文案就说明是特殊活动）
 */
@Composable
fun StatusChip(status: String) {
    if (status == "已结束") {
        // 已结束：背景色 + 无动效 + 文字与卡片同色系
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(MiuixTheme.colorScheme.surfaceContainer)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = status,
                style = MaterialTheme.typography.labelLarge,
                // 与卡片底色同源的文字色：不做强调，读起来就是「这条已经过去了」
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                fontWeight = FontWeight.Bold
            )
        }
        return
    }

    // 流动渐变的底色：按状态文字自动选档，未知文字统一按特殊状态（橙）
    val colors = when (status) {
        "进行中" -> listOf(Color(0xFF4CAF50), Color(0xFFA5D6A7), Color(0xFF4CAF50))
        "即将开始" -> listOf(Color(0xFFFF9800), Color(0xFFFFCC80), Color(0xFFFF9800))
        // 特殊状态（JSON 自定义文案）与兜底：橙
        else -> listOf(Color(0xFFFF8A00), Color(0xFFFFD8A8), Color(0xFFFF8A00))
    }

    val infiniteTransition = rememberInfiniteTransition(label = "status_anim")
    val offset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 200f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "offset"
    )
    val brush = Brush.linearGradient(
        colors = colors,
        start = Offset(offset, 0f),
        end = Offset(offset + 100f, 100f),
        tileMode = TileMode.Mirror
    )

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(brush)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = status,
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun EventSkeletonCard(alpha: Float) {
    val blockColor = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = alpha)
    Card(
        cornerRadius = 20.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(18.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(blockColor)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.46f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(blockColor)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(blockColor)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(blockColor)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(blockColor)
            )
        }
    }
}
