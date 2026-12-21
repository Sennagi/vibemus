package com.sennagiapp.mgaide.ui.tools

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Notifications
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.data.model.FeedbackNotificationPreferenceStore
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.theme.MGAideTheme

@Composable
internal fun FeedbackSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var notificationStyle by remember { mutableIntStateOf(FeedbackNotificationPreferenceStore.get(context)) }

    LaunchedEffect(Unit) {
        notificationStyle = FeedbackNotificationPreferenceStore.get(context)
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationStyle = FeedbackNotificationPreferenceStore.get(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    MgListPage(
        title = tr("反馈设置", ja = "フィードバック設定", en = "Feedback settings", hk = "回饋設定"),
        onBack = onBack,
    ) {
        // 2026-12-12 用户「问题反馈页……的列表左上小标题的样式你没有用 miuix 的，
        // 参考设置页的你改改」：本页原来完全没有分组小标题，一张卡片裸着。
        // 补一条与设置主页同一套的 `SectionHeader`（miuix SmallTitle + offset(-16dp)）。
        item {
            com.sennagiapp.mgaide.ui.settings.SectionHeader(
                tr("通知样式", ja = "通知のスタイル", en = "Notification style", hk = "通知樣式")
            )
        }
        item {
            FeedbackNotificationStyleList(
                selectedIndex = notificationStyle,
                onSelect = {
                    notificationStyle = it
                    FeedbackNotificationPreferenceStore.set(context, it)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun FeedbackNotificationStyleList(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val items = remember {
        listOf(
            Triple(
                0,
                tr("自动检测", ja = "自動判定", en = "Automatic", hk = "自動檢測"),
                tr("Android 16+ 自动使用实况通知", ja = "Android 16+ ではライブ通知を自動使用", en = "On Android 16+ live notifications are used automatically", hk = "Android 16+ 自動使用即時動態通知"),
            ),
            Triple(
                1,
                tr("普通通知", ja = "通常通知", en = "Standard notification", hk = "普通通知"),
                tr("传统的下拉通知栏进度显示", ja = "従来の通知シェードでの進捗表示", en = "Progress shown in the standard notification shade", hk = "傳統的下拉通知欄進度顯示"),
            ),
            Triple(
                2,
                tr("实况通知", ja = "ライブ通知", en = "Live notification", hk = "即時動態通知"),
                tr("Android 16+ 动态岛进度显示", ja = "Android 16+ のダイナミックアイランドに進捗を表示", en = "Progress shown on the Android 16+ dynamic island", hk = "Android 16+ 動態島進度顯示"),
            )
        )
    }

    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            items.forEach { (index, title, subtitle) ->
                val isSelected = index == selectedIndex
                val isDisabled = index == 2 && Build.VERSION.SDK_INT < 36
                val displaySubtitle = if (isDisabled) {
                    tr("需要 Android 16+", ja = "Android 16+ が必要", en = "Requires Android 16+", hk = "需要 Android 16+")
                } else subtitle

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (!isDisabled) {
                                onSelect(index)
                            } else {
                                android.widget.Toast.makeText(
                                    context,
                                    tr(
                                        "需要 Android 16+ 才能使用实况通知",
                                        ja = "ライブ通知には Android 16+ が必要です",
                                        en = "Live notifications require Android 16+",
                                        hk = "需要 Android 16+ 才能使用即時動態通知",
                                    ),
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val icon = when (index) {
                        0 -> Icons.Rounded.AutoAwesome
                        1 -> Icons.Rounded.Notifications
                        else -> Icons.Rounded.Bolt
                    }
                    Box(modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp))) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isDisabled) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f))
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = if (isDisabled)
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                            else
                                MaterialTheme.colorScheme.onBackground,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = displaySubtitle,
                            color = if (isDisabled)
                                MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }

                    Surface(
                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = CircleShape,
                        border = if (isSelected) null else BorderStroke(
                            2.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        ),
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}