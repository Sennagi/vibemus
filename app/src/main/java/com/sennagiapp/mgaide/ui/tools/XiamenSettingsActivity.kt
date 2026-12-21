package com.sennagiapp.mgaide.ui.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sennagiapp.mgaide.data.model.XiamenNavPreferenceStore
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.components.MgRadioCard
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.MGAideTheme

@Composable
internal fun XiamenSettingsScreen(onBack: () -> Unit) {
    XiamenSettingsPage(onBack = onBack)
}

@Composable
private fun ContributionEmailCard(
    title: String,
    email: String,
    onCopy: () -> Unit
) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 70.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
            ) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = email,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            }
            Surface(
                onClick = onCopy,
                shape = RoundedCornerShape(18.dp),
                color = MiuixTheme.colorScheme.surface,
                modifier = Modifier
                    .height(32.dp)
                    .width(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = tr("复制", ja = "コピー", en = "Copy", hk = "複製"),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun XiamenActionCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 70.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp,
                    lineHeight = 20.sp
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Surface(
                onClick = onClick,
                shape = RoundedCornerShape(18.dp),
                color = MiuixTheme.colorScheme.surface,
                modifier = Modifier
                    .height(32.dp)
                    .widthIn(min = 76.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = actionLabel,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun XiamenSettingsPage(onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var navPrefIndex by rememberSaveable { mutableIntStateOf(0) }
    val email = "sennagi@qq.com"
    val clipboardManager = remember(context) {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    }

    LaunchedEffect(Unit) {
        navPrefIndex = XiamenNavPreferenceStore.get(context)
    }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                navPrefIndex = XiamenNavPreferenceStore.get(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    MgListPage(
        title = tr("厦门设置", ja = "アモイ設定", en = "Xiamen settings", hk = "廈門設定"),
        showLargeTitle = true,
        onBack = onBack
    ) {
        XiamenSettingsContent(
            navPrefIndex = navPrefIndex,
            onNavPrefSelect = { index ->
                navPrefIndex = index
                XiamenNavPreferenceStore.set(context, index)
            },
            clipboardManager = clipboardManager,
            email = email,
            context = context
        )
    }
}

private fun LazyListScope.XiamenSettingsContent(
    navPrefIndex: Int,
    onNavPrefSelect: (Int) -> Unit,
    clipboardManager: ClipboardManager,
    email: String,
    context: Context
) {
    item {
        Card(
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
            cornerRadius = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            insideMargin = PaddingValues(0.dp)
        ) {
            com.sennagiapp.mgaide.ui.settings.NavPreferenceDropdownRow(
                selectedIndex = navPrefIndex,
                onSelect = onNavPrefSelect
            )
        }
    }
    item {
        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
            ContributionEmailCard(
                title = tr("内容贡献", ja = "コンテンツ提供", en = "Contribute", hk = "內容貢獻"),
                email = email,
                onCopy = {
                    clipboardManager.setPrimaryClip(ClipData.newPlainText("email", email))
                    android.widget.Toast.makeText(
                        context,
                        tr("复制成功", ja = "コピーしました", en = "Copied", hk = "複製成功"),
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            )
        }
    }
    item {
        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
            XiamenActionCard(
                title = tr("刷新云端内容", ja = "クラウド内容を更新", en = "Refresh cloud content", hk = "重新整理雲端內容"),
                subtitle = tr(
                    "清除厦门页 JSON 缓存，返回页面后会重新拉取最新内容。",
                    ja = "アモイページの JSON キャッシュを削除します。戻ると最新内容を再取得します。",
                    en = "Clears the cached Xiamen JSON. Going back will fetch the latest content again.",
                    hk = "清除廈門頁 JSON 緩存，返回頁面後會重新拉取最新內容。",
                ),
                actionLabel = tr("立即刷新", ja = "今すぐ更新", en = "Refresh now", hk = "立即重新整理"),
                onClick = {
                    clearXiamenCloudJsonCache(context)
                    android.widget.Toast.makeText(
                        context,
                        tr(
                            "已清除厦门缓存，返回页面后将重新拉取。",
                            ja = "アモイのキャッシュを削除しました。戻ると再取得します。",
                            en = "Xiamen cache cleared. Going back will refetch.",
                            hk = "已清除廈門緩存，返回頁面後將重新拉取。",
                        ),
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            )
        }
    }
}
