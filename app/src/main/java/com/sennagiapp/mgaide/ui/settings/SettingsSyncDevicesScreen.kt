package com.sennagiapp.mgaide.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.MGAideApplication
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.sync.DeviceIdentity
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.ui.components.NoneStateGif
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import com.sennagiapp.mgaide.viewmodel.sync.CloudSyncAdminApi
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 同步设备管理 + 版本历史（2026-12-08）。
 *
 * ## 为什么要有这一页
 *
 * 对标同行的云同步都有「我的设备」和「历史版本」两块：
 * - 设备列表：用户要知道「我的账号现在被哪些设备在同步」——多人共号、
 *   旧手机没清理、卖出前忘了登出，只有列表能看出来；
 * - 版本历史：整包覆盖式同步一旦顺序搞错（或误操作），用户没有自救手段。
 *   服务端每次覆盖前都归档了上一版（保留 30 份），缺的只是把入口做出来。
 *
 * 服务端接口已经就绪（[CloudSyncAdminApi]），本页只负责呈现。
 *
 * ## 2026-12-12 整页重做
 *
 * 用户原话：「全部推翻用 miuix 的控件去重做，天天自绘一堆奇形怪状的。
 * 设置-音频页这么好例子你不参考或者说照搬」。
 *
 * 之前自绘了 `SettingsSectionTitle` / `CardRow` / `rowShapeFor`：
 * 每行自己 clip 一次首尾圆角、自己背景色、自己 12dp 内边距，
 * 与 miuix 卡片的分隔线、内边距全不一致。现在照搬 [SettingsAudioScreen]：
 *
 * - 容器 `SettingsSecondaryPage`；
 * - 每组一个 item，小标题 `SmallTitle` + `Card(cornerRadius = 20.dp, insideMargin = 0)`；
 * - 行 `BasicComponent`，右侧动作用 miuix `TextButton`。
 */
@Composable
internal fun SettingsSyncDevicesScreen(onBack: () -> Unit) {
    val app = MGAideApplication.instance
    val syncPrefs = remember {
        app.getSharedPreferences(PrefsFiles.CloudSync, android.content.Context.MODE_PRIVATE)
    }
    // ⚠️ uid 只能从 MusicViewModel.currentUid 取，不能自己解析 prefs（2026-12-08 修的 bug）。
    //
    // 这里原先写的是 `auth prefs.getString("mg_uid")` —— 那个 key 根本不存在：
    // 登录态是 `mg_profile` 里的一段 JSON，uid 只是其中一个字段。于是无论用户
    // 登录与否，读出来永远是空串，页面恒显示「请先登录」。
    // 而且 uid 还要叠加「用户模拟」这一层（`simulated_profile` 优先），自己解析就是
    // 第三份实现，必然和同步链路走岔。
    val musicViewModel: MusicViewModel = remember { app.sharedMusicViewModel }
    val uid by musicViewModel.currentUid.collectAsState()

    // 本机设备 id：与推送时载荷里带的那个 id 同源（DeviceIdentity.snapshot），
    // 服务端就是按这个 id 登记设备足迹的，所以能精确判出「哪一行是本机」。
    // 2026-12-08 用户需求「在本机后面标注[本机]」。
    val localDeviceId = remember { DeviceIdentity.snapshot(app).id }

    val scope = rememberCoroutineScope()

    // null = 还没加载完 / 加载失败；空列表 = 真的没有
    var devices by remember { mutableStateOf<List<CloudSyncAdminApi.Device>?>(null) }
    var history by remember { mutableStateOf<List<CloudSyncAdminApi.HistoryEntry>?>(null) }
    var loadFailed by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }

    suspend fun reload(currentUid: String) {
        refreshing = true
        val d = CloudSyncAdminApi.listDevices(syncPrefs, currentUid)
        val h = CloudSyncAdminApi.listHistory(syncPrefs, currentUid)
        devices = d
        history = h
        loadFailed = d == null && h == null
        refreshing = false
    }

    LaunchedEffect(uid) {
        val current = uid.orEmpty()
        if (current.isBlank()) return@LaunchedEffect
        reload(current)
    }

    // 待确认的破坏性操作：统一走一次确认弹窗，避免误点
    var confirmForget by remember { mutableStateOf<CloudSyncAdminApi.Device?>(null) }
    var confirmRollback by remember { mutableStateOf<CloudSyncAdminApi.HistoryEntry?>(null) }

    SettingsSecondaryPage(
        title = tr("云数据管理", ja = "クラウドデータ管理", en = "Cloud data", hk = "雲數據管理"),
        onBack = onBack
    ) {
        val currentUid = uid.orEmpty()
        if (currentUid.isBlank()) {
            item {
                NoneStateGif(
                    message = tr(
                        "请先登录后再查看同步设备",
                        ja = "ログインすると同期デバイスを確認できます",
                        en = "Sign in to see your synced devices",
                        hk = "請先登入再睇同步裝置"
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 120.dp)
                )
            }
            return@SettingsSecondaryPage
        }

        // ── 设备列表 ──
        val deviceRows = devices.orEmpty()
        item {
            SmallTitle(
                text = tr("我的设备", ja = "マイデバイス", en = "My devices", hk = "我嘅裝置"),
                modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp)
            )
            Card(
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                insideMargin = PaddingValues(0.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (devices != null && deviceRows.isEmpty()) {
                        BasicComponent(
                            title = tr("还没有设备同步过", ja = "まだ同期したデバイスがありません", en = "No device has synced yet", hk = "仲未有裝置同步過"),
                            summary = tr(
                                "任意一台设备完成一次同步后会出现在这里",
                                ja = "いずれかの端末で同期するとここに表示されます",
                                en = "They appear here once any device completes a sync",
                                hk = "任何一部裝置完成一次同步之後就會出現喺呢度"
                            ),
                            onClick = null
                        )
                    } else {
                        deviceRows.forEach { device ->
                            val isLocal = device.id == localDeviceId
                            BasicComponent(
                                // 2026-12-12 用户「本机的标识也跟在设备名后面」：
                                // 原来徽章挂在 endActions（最右侧），跟「移除」抢同一块位置。
                                // 改用 miuix `content` 重载（自定义标题区，注意它没有 summary
                                // 形参 —— 副标题必须自己画在 content 里），徽章紧跟设备名、
                                // 同一行同一基线；右侧 endActions 只留给操作按钮。
                                content = {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = device.name,
                                                style = MiuixTheme.textStyles.body1,
                                                color = MiuixTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (isLocal) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                LocalBadge()
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = buildDeviceSubtitle(device),
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                },
                                endActions = {
                                    // 本机不提供「移除」（2026-12-08）：
                                    //
                                    // 移除只是删服务端的一行足迹，本机下次同步立刻会重新登记 ——
                                    // 点了等于「删了又马上回来」，纯粹是骗自己。真正的动作应该是
                                    // 「退出登录」（清掉本机登录态 + token），那是账号页的事。
                                    // 与其给一个无效按钮，不如不给，避免用户以为能「停掉本机同步」。
                                    if (!isLocal) {
                                        // 移除足迹用文字按钮：图标按钮在窄屏上歧义太大（看起来像删除数据）
                                        TextButton(
                                            text = tr("移除", ja = "削除", en = "Remove", hk = "移除"),
                                            onClick = { confirmForget = device },
                                            textStyle = MiuixTheme.textStyles.body2,
                                        )
                                    }
                                },
                                onClick = null
                            )
                        }
                    }
                }
            }
        }

        // ── 版本历史 ──
        val historyRows = history.orEmpty()
        item {
            SmallTitle(
                text = tr("历史版本", ja = "履歴バージョン", en = "Versions", hk = "歷史版本"),
                modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp)
            )
            Card(
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                insideMargin = PaddingValues(0.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (history != null && historyRows.isEmpty()) {
                        BasicComponent(
                            title = tr("还没有可回滚的历史版本", ja = "戻せる履歴はまだありません", en = "No versions yet", hk = "仲未有可以回滾嘅歷史版本"),
                            summary = tr(
                                "同步几次后会自动归档上一版，最多保留 30 份",
                                ja = "数回同期すると前の版が自動で保存されます（最大30件）",
                                en = "Previous versions are archived automatically after a few syncs, up to 30",
                                hk = "同步幾次之後會自動存起上一版，最多保留 30 份"
                            ),
                            onClick = null
                        )
                    } else {
                        historyRows.forEach { entry ->
                            val entryIsLocal = entry.deviceId.isNotBlank() && entry.deviceId == localDeviceId
                            BasicComponent(
                                // 同设备行：本机徽章跟在标题后面，右侧只留「恢复」
                                content = {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = formatTime(entry.updatedAt),
                                                style = MiuixTheme.textStyles.body1,
                                                color = MiuixTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (entryIsLocal) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                LocalBadge()
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = buildHistorySubtitle(entry),
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                },
                                endActions = {
                                    TextButton(
                                        text = tr("恢复", ja = "復元", en = "Restore", hk = "還原"),
                                        onClick = { confirmRollback = entry },
                                        textStyle = MiuixTheme.textStyles.body2,
                                    )
                                },
                                onClick = null
                            )
                        }
                    }
                }
            }
        }

        if (loadFailed) {
            item {
                Card(
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    insideMargin = PaddingValues(0.dp)
                ) {
                    BasicComponent(
                        title = if (refreshing) {
                            tr("正在重试…", ja = "再試行中…", en = "Retrying…", hk = "重試中…")
                        } else {
                            tr("读取失败", ja = "取得に失敗しました", en = "Failed to load", hk = "讀取失敗")
                        },
                        summary = tr(
                            "请检查网络后重进本页",
                            ja = "通信を確認して再度開いてください",
                            en = "Check your network and reopen this page",
                            hk = "請檢查網絡後再入本頁"
                        ),
                        onClick = null
                    )
                }
            }
        }
    }

    // ── 移除设备确认 ──
    //
    // ⚠️ 必须「常驻组合 + show 跟随状态」（2026-12-08 用户「弹窗退出没动画」）。
    // 原先写成 `confirmForget?.let { ConfirmDialog(...) }`：点确认/取消时 confirmForget
    // 变 null，整个 Composable 立刻从组合树里消失，`show` 从头到尾都是 true、
    // 从未经历 true→false，GlassDialog 的收起动画根本没机会播。
    // 与 2026-12-05「退出登录弹窗没有收起动画」是同一个坑。
    ConfirmDialog(
        show = confirmForget != null,
        title = tr("移除该设备？", ja = "このデバイスを削除しますか？", en = "Remove this device?", hk = "移除呢個裝置？"),
        body = tr(
            "只从这份列表里删掉它的同步记录。云端数据和这台设备上的数据都不会被删除，其他设备也不受影响。\n\n" +
                "它下次同步时会重新出现。想让一台设备彻底停止同步，请在那一台上退出登录。",
            ja = "この一覧から同期記録を消すだけです。クラウドのデータも、このデバイス上のデータも削除されません。他のデバイスにも影響しません。\n\n次回同期すると再び表示されます。完全に同期を止めたい場合は、その端末でログアウトしてください",
            en = "Only removes its sync record from this list. Neither your cloud data nor that device's data is deleted, and other devices are unaffected.\n\nIt reappears after its next sync. To stop a device syncing for good, sign out on that device.",
            hk = "只係由呢個列表刪咗佢嘅同步記錄。雲端數據同嗰部裝置上嘅數據都唔會刪，其他裝置亦唔受影響。\n\n佢下次同步會再出現。想部裝置徹底停止同步，就要喺嗰部機登出"
        ),
        confirmText = tr("移除", ja = "削除", en = "Remove", hk = "移除"),
        onDismiss = { confirmForget = null },
        onConfirm = {
            val device = confirmForget
            confirmForget = null
            if (device != null) {
                scope.launch {
                    CloudSyncAdminApi.forgetDevice(syncPrefs, uid.orEmpty(), device.id)
                    reload(uid.orEmpty())
                }
            }
        }
    )

    // ── 回滚确认 ──
    // 同上：常驻组合 + show 跟随状态，别用 `confirmRollback?.let { ... }`。
    ConfirmDialog(
        show = confirmRollback != null,
        title = tr("恢复到这个版本？", ja = "このバージョンに戻しますか？", en = "Restore this version?", hk = "還原到呢個版本？"),
        body = tr(
            "云端数据会被替换成该版本，所有设备下次同步时套用。当前版本会先存档，滚错了还能再滚回来。",
            ja = "クラウドのデータがこのバージョンに置き換わり、次回同期時にすべてのデバイスへ適用されます。現在のバージョンは事前に保存されるため、やり直せます",
            en = "Cloud data is replaced with this version and applied on every device's next sync. The current version is archived first, so you can undo.",
            hk = "雲端數據會換成呢個版本，所有裝置下次同步時套用。當前版本會先存檔，滾錯咗都可以再滾返"
        ),
        confirmText = tr("恢复", ja = "復元", en = "Restore", hk = "還原"),
        onDismiss = { confirmRollback = null },
        onConfirm = {
            val entry = confirmRollback
            confirmRollback = null
            if (entry != null) {
                scope.launch {
                    CloudSyncAdminApi.rollback(syncPrefs, uid.orEmpty(), entry.id)
                    reload(uid.orEmpty())
                }
            }
        }
    )
}

/**
 * 「本机」小徽章。
 *
 * 用 primary 色的极淡底 + 同色文字，避免抢设备名的视觉权重 ——
 * 它只是身份标注，不是可点元素，所以不做任何按压反馈。
 */
@Composable
private fun LocalBadge() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = tr("本机", ja = "この端末", en = "This device", hk = "本機"),
            color = MiuixTheme.colorScheme.primary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun ConfirmDialog(
    show: Boolean,
    title: String,
    body: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    // show 必须由调用方传入并跟随状态变化，不能写死 true（否则没有收起动画）。
    // 这里不额外判 show 来决定是否组合内容 —— 内容始终组合，动画期间还要画出来。
    MgaideWindowDialog(show = show, title = title, onDismissRequest = onDismiss) {
        WindowDialogBackGate(onDismiss)
        MiuixIndicationProvider {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = body,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    fontSize = 14.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MgDialogTextButton(
                        text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                    )
                    MgDialogTextButton(
                        text = confirmText,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        onClick = onConfirm,
                        role = GlassDialogButtonRole.Primary,
                    )
                }
            }
        }
    }
}

/**
 * 历史版本的副标题：`设备名 · 数据量`。
 *
 * 设备名是 2026-12-08 才由服务端归档进历史的，此前产生的版本没有这段 ——
 * 那时只显示数据量，不能编一个「未知设备」出来（会让用户以为数据坏了）。
 */
private fun buildHistorySubtitle(entry: CloudSyncAdminApi.HistoryEntry): String {
    val size = tr(
        "数据量 ${formatBytes(entry.payloadBytes)}",
        ja = "データ量 ${formatBytes(entry.payloadBytes)}",
        en = "${formatBytes(entry.payloadBytes)} of data",
        hk = "數據量 ${formatBytes(entry.payloadBytes)}"
    )
    val name = entry.deviceName.trim()
    if (name.isBlank()) return size
    return "$name · $size"
}

private fun buildDeviceSubtitle(device: CloudSyncAdminApi.Device): String {
    val kind = when (device.kind.lowercase(Locale.ROOT)) {
        "tablet" -> tr("平板", ja = "タブレット", en = "Tablet", hk = "平板")
        "phone" -> tr("手机", ja = "スマホ", en = "Phone", hk = "手機")
        else -> tr("设备", ja = "デバイス", en = "Device", hk = "裝置")
    }
    val when_ = if (device.lastSyncAt > 0L) {
        tr(
            "${formatTime(device.lastSyncAt)} 同步",
            ja = "${formatTime(device.lastSyncAt)} に同期",
            en = "Synced ${formatTime(device.lastSyncAt)}",
            hk = "${formatTime(device.lastSyncAt)} 同步"
        )
    } else {
        tr("尚未同步", ja = "未同期", en = "Not synced", hk = "未同步")
    }
    return "$kind · $when_"
}

/** 时间统一按本地时区显示到分钟：秒对本场景没有信息量。 */
private fun formatTime(ms: Long): String {
    if (ms <= 0L) return "—"
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(ms))
}

private fun formatBytes(bytes: Int): String = when {
    bytes <= 0 -> "—"
    bytes < 1024 -> "$bytes B"
    bytes < 1024 * 1024 -> String.format(Locale.US, "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}
