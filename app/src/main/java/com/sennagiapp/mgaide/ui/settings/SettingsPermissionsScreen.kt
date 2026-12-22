package com.sennagiapp.mgaide.ui.settings
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.Manifest
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import top.yukonga.miuix.kmp.basic.Switch
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import android.app.NotificationManager
import kotlinx.coroutines.launch
import com.sennagiapp.mgaide.ui.i18n.tr
import top.yukonga.miuix.kmp.theme.MiuixTheme
@Composable
internal fun SettingsPermissionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    fun openAppDetails() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
    fun openAlertNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        runCatching { context.startActivity(intent) }
    }
    fun resolveNotificationsEnabled(): Boolean {
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    fun resolveNotificationPermissionGranted(): Boolean {
        return if (Build.VERSION.SDK_INT >= 33) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
    // 本地播放器只需读「已连接蓝牙设备名」，Android 12+ 对应 BLUETOOTH_CONNECT（Manifest 已声明）；
    // 原版的 SCAN/ADVERTISE 是「靠近交换名片」用的，未声明也不要请求 —— 请求未声明权限会被系统静默拒绝，开关永远点不上。
    fun resolveBluetoothGranted(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            // Android 11 及以下：BLUETOOTH 是安装即授予的普通权限，无需运行时申请
            true
        }
    }
    fun resolveBluetoothEnabled(): Boolean {
        val adapter = android.bluetooth.BluetoothAdapter.getDefaultAdapter()
        return adapter?.isEnabled == true
    }
    fun resolveOverlayGranted(): Boolean {
        return Settings.canDrawOverlays(context)
    }
    // 媒体读取（音视频）：本地曲库扫描的核心权限。Android 13+ 是 READ_MEDIA_AUDIO，
    // 12L 及以下对应 READ_EXTERNAL_STORAGE（Manifest 已声明，maxSdkVersion=32）。
    // 2026-12-22 用户「现在权限申请里其实并没有音视频查看权限，是我手动授权才有的」：
    // 此前只在 Manifest 声明、从未运行时申请，权限页也没有这一项。
    fun mediaPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    fun resolveMediaGranted(): Boolean =
        mediaPermissions().all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    var mediaGranted by remember { mutableStateOf(resolveMediaGranted()) }
    var notificationsEnabled by remember { mutableStateOf(resolveNotificationsEnabled()) }
    var notificationPermissionGranted by remember { mutableStateOf(resolveNotificationPermissionGranted()) }
    var bluetoothGranted by remember { mutableStateOf(resolveBluetoothGranted()) }
    var bluetoothEnabled by remember { mutableStateOf(resolveBluetoothEnabled()) }
    var overlayGranted by remember { mutableStateOf(resolveOverlayGranted()) }
    val permissionLauncher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestMultiplePermissions()) {
            mediaGranted = resolveMediaGranted()
            notificationPermissionGranted = resolveNotificationPermissionGranted()
            notificationsEnabled = resolveNotificationsEnabled()
            bluetoothGranted = resolveBluetoothGranted()
            bluetoothEnabled = resolveBluetoothEnabled()
            overlayGranted = resolveOverlayGranted()
        }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                mediaGranted = resolveMediaGranted()
                notificationPermissionGranted = resolveNotificationPermissionGranted()
                notificationsEnabled = resolveNotificationsEnabled()
                            bluetoothGranted = resolveBluetoothGranted()
                bluetoothEnabled = resolveBluetoothEnabled()
                overlayGranted = resolveOverlayGranted()
                }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val notificationChecked = notificationsEnabled && notificationPermissionGranted
    SettingsSecondaryPage(
        title = tr("权限", ja = "権限", en = "Permissions", hk = "權限"),
        onBack = onBack
    ) {
        item {
            Card(
                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("媒体读取权限", ja = "メディア読み取り権限", en = "Media access", hk = "媒體讀取權限"),
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tr("用于扫描本地音乐（音视频文件）", ja = "ローカル音楽（音声・動画ファイル）のスキャンに使用します", en = "Used to scan local music (audio and video files)", hk = "用於掃描本地音樂（音視頻文件）"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }
                    Switch(
                        checked = mediaGranted,
                        onCheckedChange = { next ->
                            if (next) {
                                if (!mediaGranted) {
                                    permissionLauncher.launch(mediaPermissions())
                                }
                            } else {
                                // 运行时权限不能由 App 自行撤销，只能去系统设置里关
                                openAppDetails()
                            }
                        }
                    )
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    // 卡片外边距对齐「设置-音频」（16dp，原来是 20dp）
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // 行内边距对齐音频页口径（16/12，原来 18/10）
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("通知权限", ja = "通知権限", en = "Notifications", hk = "通知權限"),
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tr("用于播放通知与媒体控制（可在系统设置中管理）", ja = "再生の通知とメディア操作に使用します（システム設定で管理できます）", en = "Used for playback notification and media controls (manage in system settings)", hk = "用於播放通知與媒體控制（可在系統設定中管理）"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }
                    Switch(
                        checked = notificationChecked,
                        onCheckedChange = { next ->
                            if (next) {
                                if (Build.VERSION.SDK_INT >= 33 && !notificationPermissionGranted) {
                                    permissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                                } else {
                                                        openAlertNotificationSettings()
                                }
                            } else {
                                openAlertNotificationSettings()
                            }
                        }
                    )
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    // 卡片外边距对齐「设置-音频」（16dp，原来是 20dp）
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // 行内边距对齐音频页口径（16/12，原来 18/10）
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("蓝牙权限", ja = "Bluetooth権限", en = "Bluetooth", hk = "藍牙權限"),
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tr("用于显示已连接的蓝牙设备名称", ja = "接続中のBluetoothデバイス名を表示するために使用します", en = "Used to show the connected Bluetooth device name", hk = "用於顯示已連接的藍牙裝置名稱"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }
                    Switch(
                        checked = bluetoothGranted && bluetoothEnabled,
                        onCheckedChange = { next ->
                            if (next) {
                                if (!bluetoothGranted) {
                                    val permissions = arrayOf(Manifest.permission.BLUETOOTH_CONNECT)
                                    permissionLauncher.launch(permissions)
                                } else if (!bluetoothEnabled) {
                                    val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                                    runCatching { context.startActivity(intent) }
                                }
                            } else {
                                openAppDetails()
                            }
                        }
                    )
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    // 卡片外边距对齐「设置-音频」（16dp，原来是 20dp）
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // 行内边距对齐音频页口径（16/12，原来 18/10）
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("悬浮窗权限", ja = "オーバーレイ権限", en = "Display over other apps", hk = "懸浮窗權限"),
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tr("用于在其他应用上方显示悬浮歌词", ja = "他アプリの上に浮動歌詞を表示します", en = "Shows floating lyrics above other apps", hk = "用於在其他應用上方顯示懸浮歌詞"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }
                    Switch(
                        checked = overlayGranted,
                        onCheckedChange = { next ->
                            if (next) {
                                openOverlayPermissionSettings(context)
                            } else {
                                openAppDetails()
                            }
                        }
                    )
                }
            }
        }
    }
}
