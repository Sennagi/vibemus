package com.sennagiapp.mgaide.ui.tools

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.data.radar.RadarBlockStore
import com.sennagiapp.mgaide.data.radar.RadarCaptureRecord
import com.sennagiapp.mgaide.data.radar.RadarCaptureStore
import com.sennagiapp.mgaide.data.radar.RadarPeerProfile
import com.sennagiapp.mgaide.data.radar.RadarPeerStore
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.NoneStateGif
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import com.sennagiapp.mgaide.ui.settings.SettingsSecondaryPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton

/**
 * 雷达屏蔽名单（雷达设置二级页）：
 * 融合型 miuix 列表（一张 Card 内融合若干 ArrowPreference 行）展示已屏蔽用户；
 * 无屏蔽记录时展示空态 GIF + 「暂无屏蔽记录」（与下载页同款）。
 * 点击某行弹出 miuix 悬浮窗确认解除屏蔽（取消用卡片色 / 解除用强调色）。
 */
@Composable
internal fun RadarBlockListScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    // 档案 / 捕获记录 / 屏蔽集合都订阅成状态：名字与名单变化即时刷新
    val profiles by RadarPeerStore.profiles.collectAsState()
    val captures by RadarCaptureStore.records.collectAsState()
    val blockedUids by RadarBlockStore.blocked.collectAsState()
    LaunchedEffect(Unit) {
        RadarPeerStore.ensureLoaded(context)
        if (captures.isEmpty()) withContext(Dispatchers.IO) { RadarCaptureStore.load(context) }
        RadarBlockStore.load(context)
    }

    // 确认弹窗：dialogUid 非空即展示；关闭后保留到退场动画播完再清空
    var dialogUid by remember { mutableStateOf<String?>(null) }
    var showDialog by remember { mutableStateOf(false) }
    LaunchedEffect(showDialog) {
        if (!showDialog) {
            delay(400)
            dialogUid = null
        }
    }

    SettingsSecondaryPage(
        title = "屏蔽名单",
        onBack = onBack
    ) {
        item {
            if (blockedUids.isEmpty()) {
                NoneStateGif(
                    message = "暂无屏蔽记录",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 120.dp)
                )
            } else {
                // 融合型列表：一张 Card 内融合所有行（insideMargin 归零，行自带内边距）
                Card(
                    cornerRadius = 20.dp,
                    insideMargin = PaddingValues(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        blockedUids.forEach { uid ->
                            ArrowPreference(
                                title = resolveBlockedName(uid, profiles, captures),
                                summary = "UID $uid",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                                    dialogUid = uid
                                    showDialog = true
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // 解除屏蔽确认悬浮窗
    val targetUid = dialogUid
    val targetName = targetUid?.let { resolveBlockedName(it, profiles, captures) }.orEmpty()
    MgaideWindowDialog(
        show = showDialog,
        title = "是否解除屏蔽",
        summary = "$targetName\nUID $targetUid",
        onDismissRequest = { showDialog = false }
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate { showDialog = false }
        MiuixIndicationProvider {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "解除后双方重新可见，可再次被附近发现",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MgDialogTextButton(
                        text = "取消",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            showDialog = false
                        },
                        role = GlassDialogButtonRole.Normal,
                    )
                    MgDialogTextButton(
                        text = "解除",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                            targetUid?.let { uid ->
                                RadarBlockStore.unblock(context, uid)
                                Toast.makeText(context, "已解除屏蔽", Toast.LENGTH_SHORT).show()
                            }
                            showDialog = false
                        },
                        role = GlassDialogButtonRole.Primary,
                    )
                }
            }
        }
    }
}

/**
 * 被屏蔽用户的显示名：备注优先（与项目其它列表的展示口径一致）→ 档案昵称 →
 * 捕获记录里的名字 → 「未知用户」。
 */
private fun resolveBlockedName(
    uid: String,
    profiles: Map<String, RadarPeerProfile>,
    captures: List<RadarCaptureRecord>
): String {
    val profile = profiles[uid]
    profile?.remark?.takeIf { it.isNotBlank() }?.let { return it }
    profile?.name?.takeIf { it.isNotBlank() }?.let { return it }
    return "未知用户"
}
