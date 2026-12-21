package com.sennagiapp.mgaide.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.components.MgContentPage
import com.sennagiapp.mgaide.ui.components.MgListPage
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowBottomSheet
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.sennagiapp.mgaide.ui.components.BackDismissListPopup

// ── 列表型子页面 Demo ────────────────────────────────────────────────

@Composable
fun DemoListPageScreen(onBack: () -> Unit) {
    MgListPage(
        title = "列表型子页面",
        onBack = onBack
    ) {
        item {
            DemoCard(
                title = "MgListPage",
                subtitle = "列表型子页面封装：顶栏动态模糊 + MiuixIndication 按压反馈 + 合适顶距 + overScroll + 双击回顶。适用于以 LazyColumn 卡片列表为主的子页面。"
            )
        }
        repeat(8) { index ->
            item {
                DemoCard(
                    title = "示例卡片 ${index + 1}",
                    subtitle = "卡片自动按 12.dp 间距排列，第一张卡距大标题 8.dp。"
                )
            }
        }
    }
}

// ── 自由内容型子页面 Demo ────────────────────────────────────────────

@Composable
fun DemoContentPageScreen(onBack: () -> Unit) {
    MgContentPage(
        title = "自由内容型子页面",
        onBack = onBack
    ) { paddingValues, _ ->
        Box(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DemoCard(
                    title = "MgContentPage",
                    subtitle = "自由内容型子页面封装：顶栏动态模糊 + MiuixIndication 按压反馈 + overScroll + 双击回顶。适用于内容为自定义布局的子页面。"
                )
                Text(
                    text = "内容区可放置任意自定义布局",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

// ── 连底弹窗 Demo ────────────────────────────────────────────────────

@Composable
fun DemoBottomSheetScreen(onBack: () -> Unit) {
    var showSheet by remember { mutableStateOf(false) }

    MgContentPage(
        title = "连底弹窗",
        onBack = onBack
    ) { paddingValues, _ ->
        Box(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            Button(onClick = { showSheet = true }) {
                Text("展示", color = MiuixTheme.colorScheme.onPrimary)
            }
        }
    }

    if (showSheet) {
        MgaideBlurBottomSheet(
            show = showSheet,
            title = "连底弹窗 Demo",
            backdrop = null,
            onDismissRequest = { showSheet = false },
            startAction = {
                IconButton(
                    onClick = { showSheet = false },
                ) {
                    Icon(
                        imageVector = MgaideIcons.Close,
                        contentDescription = "Close",
                        tint = MiuixTheme.colorScheme.onBackground
                    )
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "这是 MIUIX WindowBottomSheet 连底弹窗",
                    fontSize = 14.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }
    }
}

// ── 悬浮弹窗 Demo ────────────────────────────────────────────────────

@Composable
fun DemoPopupScreen(onBack: () -> Unit) {
    var showPopup by remember { mutableStateOf(false) }

    MgContentPage(
        title = "悬浮弹窗",
        onBack = onBack
    ) { paddingValues, _ ->
        Box(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            Box {
                Button(onClick = { showPopup = true }) {
                    Text("展示", color = MiuixTheme.colorScheme.onPrimary)
                }
                BackDismissListPopup(
                    show = showPopup,
                    alignment = PopupPositionProvider.Align.Start,
                    onDismissRequest = { showPopup = false }
                ) {
                    ListPopupColumn {
                        Text(
                            text = "悬浮弹窗 Demo",
                            fontSize = 14.sp,
                            color = MiuixTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

// ── 通用卡片 ─────────────────────────────────────────────────────────

@Composable
private fun DemoCard(title: String, subtitle: String) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
