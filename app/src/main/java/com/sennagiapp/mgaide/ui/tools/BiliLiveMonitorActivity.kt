package com.sennagiapp.mgaide.ui.tools

import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.draw.clip
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.data.repository.BiliLiveRepository
import com.sennagiapp.mgaide.service.BiliLiveMonitorService
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import top.yukonga.miuix.kmp.basic.Switch
import com.sennagiapp.mgaide.service.BiliLiveMonitorService as MonitorService
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import okhttp3.OkHttpClient
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.data.network.AppHttp
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton

// 首页入口开关 prefs key（原 BiliLiveMonitorActivity companion 常量，仅此 UI 使用）
private const val KeyHomeEntry = "home_entry_enabled"

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun BiliLiveMonitorScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(MonitorService.PrefsName, Context.MODE_PRIVATE) }
    // 与工具页那张卡同名（原来叫「B站直播监听」，两处对不上）
    val title = tr("直播监听", ja = "配信監視", en = "Live monitor", hk = "直播監聽")
    val haptic = LocalHapticFeedback.current

    var isMonitorEnabled by remember {
        mutableStateOf(prefs.getBoolean(MonitorService.KeyMonitorEnabled, prefs.getBoolean(MonitorService.KeyServiceRunning, false)))
    }
    var uid by remember {
        mutableStateOf(
            prefs.getString(MonitorService.KeyUid, null)
                .orEmpty()
                .trim()
                .ifBlank { "11073" }
        )
    }
    // 2026-12-14 与 HomeScreen 同步改为默认开启（见那边的注释）
    var homeEntryEnabled by remember { mutableStateOf(prefs.getBoolean(KeyHomeEntry, true)) }
    var strongNotifEnabled by remember { mutableStateOf(prefs.getBoolean(MonitorService.KeyStrongNotif, true)) }
    var alwaysIslandEnabled by remember { mutableStateOf(prefs.getBoolean(MonitorService.KeyAlwaysIsland, false)) }

    var showUidDialog by remember { mutableStateOf(false) }
    var statusInfo by remember {
        mutableStateOf(tr("检测中...", ja = "確認中...", en = "Checking...", hk = "檢測中..."))
    }

    val httpClient = remember { AppHttp.client }
    val repo = remember(httpClient) { BiliLiveRepository(httpClient) }

    LaunchedEffect(uid) {
        while (isActive) {
            try {
                val uidLong = uid.toLongOrNull()
                if (uidLong != null) {
                    val status = repo.fetchRoomStatus(uidLong)
                    statusInfo = if (status != null) {
                        val stateStr = when (status.liveStatus) {
                            0 -> tr("未开播", ja = "オフライン", en = "Offline", hk = "未開播")
                            1 -> tr("直播中", ja = "配信中", en = "Live", hk = "直播中")
                            2 -> tr("轮播中", ja = "ループ再生中", en = "Looping", hk = "輪播中")
                            else -> tr("未知状态", ja = "不明な状態", en = "Unknown", hk = "未知狀態")
                        }
                        "$uid : $stateStr"
                    } else {
                        "$uid : " + tr("获取失败", ja = "取得失敗", en = "Failed", hk = "獲取失敗")
                    }
                } else {
                    statusInfo = tr("无效UID", ja = "無効なUID", en = "Invalid UID", hk = "無效UID")
                }
            } catch (_: Exception) {
                statusInfo = tr("网络错误", ja = "通信エラー", en = "Network error", hk = "網絡錯誤")
            }
            delay(10000)
        }
    }

    fun toggleService(enable: Boolean) {
        val uidLong = uid.trim().toLongOrNull()
        isMonitorEnabled = enable
        prefs.edit().putBoolean(MonitorService.KeyMonitorEnabled, enable).apply()

        if (enable) {
            if (uidLong != null && uidLong > 0L) {
                MonitorService.start(
                    context = context,
                    uid = uidLong,
                    intervalMs = 5000L
                )
            } else {
                isMonitorEnabled = false
                prefs.edit().putBoolean(MonitorService.KeyMonitorEnabled, false).apply()
            }
        } else {
            MonitorService.stop(context)
        }
    }

    MgListPage(
        title = title,
        onBack = onBack
    ) {
        item {
                            SettingsCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                SettingsRowItem(
                                    title = tr("直播通知", ja = "配信通知", en = "Live alerts", hk = "直播通知"),
                                    subtitle = tr("实时监测直播动态并迅速通知", ja = "配信状況を監視してすぐ通知", en = "Watch and notify you instantly", hk = "即時監測直播動態並迅速通知"),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        toggleService(!isMonitorEnabled)
                                    },
                                    trailing = {
                                        Switch(
                                            checked = isMonitorEnabled,
                                            onCheckedChange = { toggleService(it) }
                                        )
                                    }
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tr("当前状态", ja = "現在の状態", en = "Current status", hk = "當前狀態"),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = statusInfo,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        item {
                            SettingsCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                SettingsRowItem(
                                    title = tr("自定义UP", ja = "カスタムUP", en = "Custom UP", hk = "自訂UP"),
                                    subtitle = tr("填写其他UP的UID监听直播状态", ja = "他のUPのUIDを入力して監視", en = "Enter another UP's UID to monitor", hk = "填寫其他UP的UID監聽直播狀態"),
                                    onClick = { showUidDialog = true },
                                    trailing = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = uid,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.ChevronRight,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                )

                                SettingsRowItem(
                                    title = tr("首页弹窗", ja = "ホームのポップアップ", en = "Home popup", hk = "首頁彈窗"),
                                    subtitle = tr("有直播时在首页弹出提醒快速进入直播间", ja = "配信開始時にホームで通知し、すぐ入室できるようにします", en = "Pop up on Home when live so you can jump in", hk = "有直播時在首頁彈出提醒快速進入直播間"),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val next = !homeEntryEnabled
                                        homeEntryEnabled = next
                                        prefs.edit().putBoolean(KeyHomeEntry, next).apply()
                                    },
                                    trailing = {
                                        Switch(
                                            checked = homeEntryEnabled,
                                            onCheckedChange = {
                                                homeEntryEnabled = it
                                                prefs.edit().putBoolean(KeyHomeEntry, it).apply()
                                            }
                                        )
                                    }
                                )

                                SettingsRowItem(
                                    title = tr("强效通知", ja = "常駐通知", en = "Persistent notification", hk = "強效通知"),
                                    subtitle = tr("通过常驻通知保活后台运行", ja = "常駐通知でバックグラウンド動作を維持", en = "Keep running in background via a persistent notification", hk = "透過常駐通知保活後台執行"),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val next = !strongNotifEnabled
                                        strongNotifEnabled = next
                                        prefs.edit().putBoolean(MonitorService.KeyStrongNotif, next).apply()
                                        if (isMonitorEnabled) {
                                            MonitorService.updateOngoingNotification(context)
                                        }
                                    },
                                    trailing = {
                                        Switch(
                                            checked = strongNotifEnabled,
                                            onCheckedChange = {
                                                strongNotifEnabled = it
                                                prefs.edit().putBoolean(MonitorService.KeyStrongNotif, it).apply()
                                                if (isMonitorEnabled) {
                                                    MonitorService.updateOngoingNotification(context)
                                                }
                                            }
                                        )
                                    }
                                )

                                SettingsRowItem(
                                    title = tr("常驻岛", ja = "常駐アイランド", en = "Persistent island", hk = "常駐島"),
                                    subtitle = tr(
                                        "开启后岛将一直存在，实时显示直播情况包括未播、轮播、直播中",
                                        ja = "オンにするとアイランドが常に表示され、オフライン・ループ・配信中の状態をリアルタイムに示します",
                                        en = "Keep the island visible at all times, showing offline, looping, or live status in real time",
                                        hk = "開啟後島將一直存在，即時顯示直播情況包括未播、輪播、直播中",
                                    ),
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val next = !alwaysIslandEnabled
                                        alwaysIslandEnabled = next
                                        prefs.edit().putBoolean(MonitorService.KeyAlwaysIsland, next).apply()
                                        if (isMonitorEnabled) {
                                            MonitorService.updateOngoingNotification(context)
                                        }
                                    },
                                    trailing = {
                                        Switch(
                                            checked = alwaysIslandEnabled,
                                            onCheckedChange = {
                                                alwaysIslandEnabled = it
                                                prefs.edit().putBoolean(MonitorService.KeyAlwaysIsland, it).apply()
                                                if (isMonitorEnabled) {
                                                    MonitorService.updateOngoingNotification(context)
                                                }
                                            }
                                        )
                                    }
                                )
                            }
                        }

                        item {
                            SettingsCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
                                    Text(
                                        text = tr("使用须知", ja = "ご利用にあたって", en = "Before you start", hk = "使用須知"),
                                        color = MaterialTheme.colorScheme.onBackground,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = tr(
                                            "由于没有接入任何一家通知推送，故需要您手动进入手机设置里设置应用的后台为「无限制」，或者进入后台中锁定MG Aide，方可接收到通知。",
                                            ja = "外部のプッシュサービスを利用していないため、端末設定で本アプリのバックグラウンドを「制限なし」に設定するか、タスク一覧でMG Aideをロックしないと通知を受け取れません。",
                                            en = "No third-party push service is used, so set this app's background to unrestricted in system settings, or lock MG Aide in recents, to receive notifications.",
                                            hk = "由於沒有接入任何一家通知推送，故需要您手動進入手機設定裡設定應用的後台為「無限制」，或者進入後台中鎖定MG Aide，方可接收到通知。",
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Image(
                                        painter = painterResource(id = com.sennagiapp.mgaide.R.drawable.bili_live_monitor_guide),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 480.dp)
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = tr(
                                            "该应用支持Android16的动态通知，OPPO、小米、Pixel、三星可留意是否开启了 动态岛/实时动态 通知权限，直播后可以最醒目的方式提示您。",
                                            ja = "Android 16のライブ通知に対応しています。OPPO・Xiaomi・Pixel・Samsungでは「ダイナミックアイランド／ライブ更新」の通知権限が有効かご確認ください。配信開始時に目立つ形でお知らせします。",
                                            en = "Supports Android 16 live notifications. On OPPO, Xiaomi, Pixel and Samsung, check that the dynamic island / live updates permission is on — it is the most visible way to alert you.",
                                            hk = "該應用支援Android16的動態通知，OPPO、小米、Pixel、三星可留意是否開啟了 動態島／即時動態 通知權限，直播後可以最醒目的方式提示您。",
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        }

                        item { Spacer(modifier = Modifier.height(8.dp)) }
    }

    // 我的页居住弹窗同款：内部可见状态 + 退出动画播完后再真正移除，避免动画被截断
    var showUidDialogAnim by remember { mutableStateOf(false) }
    var pendingUidDismiss by remember { mutableStateOf<() -> Unit>({}) }

    // 打开：showUidDialog 被置为 true 即弹出（入场动画）
    LaunchedEffect(showUidDialog) {
        if (showUidDialog) showUidDialogAnim = true
    }

    // 退出动画播完后再执行真正的关闭逻辑
    LaunchedEffect(showUidDialogAnim) {
        if (!showUidDialogAnim) {
            delay(400)
            pendingUidDismiss()
        }
    }

    val dismissUidDialog: (() -> Unit) -> Unit = { after ->
        pendingUidDismiss = after
        showUidDialogAnim = false
    }

    if (showUidDialog) {
        // 草稿：仅在弹窗打开时从真实值初始化；取消不写回，确认才提交
        var tempUid by remember { mutableStateOf(uid) }

        MgaideWindowDialog(
            show = showUidDialogAnim,
            title = tr("自定义UP", ja = "カスタムUP", en = "Custom UP", hk = "自訂UP"),
            onDismissRequest = { dismissUidDialog { showUidDialog = false } }
        ) {
            WindowNavigationEventBridge()
            WindowDialogBackGate { dismissUidDialog { showUidDialog = false } }
            MiuixIndicationProvider {
                // 不叠 imePadding：本 Activity 已 adjustResize，miuix DialogContent 也自带
                // imePadding，内容再让一次是重复补偿，首次弹键盘会「顶上去又掉回」。
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    TextField(
                        value = tempUid,
                        onValueChange = { next -> tempUid = next.filter { it.isDigit() } },
                        label = tr("填写UP的UID", ja = "UPのUIDを入力", en = "Enter the UP's UID", hk = "填寫UP的UID"),
                        useLabelAsPlaceholder = true,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, autoCorrect = false),
                        cornerRadius = 20.dp,
                        colors = TextFieldDefaults.textFieldColors(
                            backgroundColor = MiuixTheme.colorScheme.surface,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .heightIn(min = 56.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MgDialogTextButton(
                            text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                            onClick = { dismissUidDialog { showUidDialog = false } },
                            modifier = Modifier.weight(1f),
                        )
                        MgDialogTextButton(
                            text = tr("保存", ja = "保存", en = "Save", hk = "儲存"),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                dismissUidDialog {
                                    val v = tempUid.trim().ifBlank { "11073" }
                                    uid = v
                                    prefs.edit().putString(MonitorService.KeyUid, v).apply()
                                    showUidDialog = false
                                    if (isMonitorEnabled) {
                                        toggleService(true)
                                    }
                                }
                            },
                            role = GlassDialogButtonRole.Primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsRowItem(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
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
        trailing()
    }
}
