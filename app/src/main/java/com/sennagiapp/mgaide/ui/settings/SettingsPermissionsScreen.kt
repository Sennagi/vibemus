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
import com.sennagiapp.mgaide.service.BiliLiveMonitorService
import com.sennagiapp.mgaide.utils.TownAssistantShortcut
import com.sennagiapp.mgaide.utils.rememberTownAccountBound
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

    // 2026-12-16：未绑定毛怪小镇的账号不显示「小镇助手」快捷方式权限行
    val townBound = rememberTownAccountBound()

    val lifecycleOwner = LocalLifecycleOwner.current



    fun openAppDetails() {

        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {

            data = Uri.fromParts("package", context.packageName, null)

            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        }

        runCatching { context.startActivity(intent) }

    }



    fun openAlertNotificationSettings() {

        val intent =

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

                Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {

                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

                    putExtra(Settings.EXTRA_CHANNEL_ID, BiliLiveMonitorService.ChannelAlert)

                }

            } else {

                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {

                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)

                }

            }

        runCatching { context.startActivity(intent) }

    }



    fun openInstallPermissionSettings() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {

                data = Uri.parse("package:${context.packageName}")

            }

            runCatching { context.startActivity(intent) }

        } else {

            openAppDetails()

        }

    }



    fun resolveNotificationsEnabled(): Boolean {

        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            val nm = context.getSystemService(NotificationManager::class.java) ?: return true

            val ch = nm.getNotificationChannel(BiliLiveMonitorService.ChannelAlert) ?: return true

            return ch.importance != NotificationManager.IMPORTANCE_NONE

        }

        return true

    }



    fun resolveLocationGranted(): Boolean {

        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    }



    fun resolveNotificationPermissionGranted(): Boolean {

        return if (Build.VERSION.SDK_INT >= 33) {

            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

        } else {

            true

        }

    }



    fun resolveCameraGranted(): Boolean {

        return ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    }



    fun resolveInstallGranted(): Boolean {

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            context.packageManager.canRequestPackageInstalls()

        } else {

            true

        }

    }



    // Android 17（targetSdk 37）起局域网访问需要 ACCESS_LOCAL_NETWORK 运行时权限
    fun resolveLanGranted(): Boolean {
        if (Build.VERSION.SDK_INT < 37) return true
        return ContextCompat.checkSelfPermission(context, "android.permission.ACCESS_LOCAL_NETWORK") == PackageManager.PERMISSION_GRANTED
    }



    fun resolveBluetoothGranted(): Boolean {

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&

            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED &&

            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

        } else {

            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED &&

            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_ADMIN) == PackageManager.PERMISSION_GRANTED

        }

    }



    fun resolveBluetoothEnabled(): Boolean {

        val adapter = android.bluetooth.BluetoothAdapter.getDefaultAdapter()

        return adapter?.isEnabled == true

    }



    fun resolveOverlayGranted(): Boolean {

        return Settings.canDrawOverlays(context)

    }



    var notificationsEnabled by remember { mutableStateOf(resolveNotificationsEnabled()) }

    var notificationPermissionGranted by remember { mutableStateOf(resolveNotificationPermissionGranted()) }

    var locationGranted by remember { mutableStateOf(resolveLocationGranted()) }

    var cameraGranted by remember { mutableStateOf(resolveCameraGranted()) }

    var installGranted by remember { mutableStateOf(resolveInstallGranted()) }

    var bluetoothGranted by remember { mutableStateOf(resolveBluetoothGranted()) }

    var bluetoothEnabled by remember { mutableStateOf(resolveBluetoothEnabled()) }

    var overlayGranted by remember { mutableStateOf(resolveOverlayGranted()) }

    var lanGranted by remember { mutableStateOf(resolveLanGranted()) }



    val permissionLauncher =

        rememberLauncherForActivityResult(contract = ActivityResultContracts.RequestMultiplePermissions()) {

            notificationPermissionGranted = resolveNotificationPermissionGranted()

            notificationsEnabled = resolveNotificationsEnabled()

            locationGranted = resolveLocationGranted()

            cameraGranted = resolveCameraGranted()

            installGranted = resolveInstallGranted()

            bluetoothGranted = resolveBluetoothGranted()

            bluetoothEnabled = resolveBluetoothEnabled()

            overlayGranted = resolveOverlayGranted()

            lanGranted = resolveLanGranted()

            if (notificationPermissionGranted) {

                BiliLiveMonitorService.ensureNotificationChannels(context)

            }

        }



    DisposableEffect(lifecycleOwner) {

        val observer = LifecycleEventObserver { _, event ->

            if (event == Lifecycle.Event.ON_RESUME) {

                notificationPermissionGranted = resolveNotificationPermissionGranted()

                notificationsEnabled = resolveNotificationsEnabled()

                locationGranted = resolveLocationGranted()

                cameraGranted = resolveCameraGranted()

                installGranted = resolveInstallGranted()

                bluetoothGranted = resolveBluetoothGranted()

                bluetoothEnabled = resolveBluetoothEnabled()

                overlayGranted = resolveOverlayGranted()

                lanGranted = resolveLanGranted()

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

                            text = tr("用于直播提醒通知（可在系统设置中管理）", ja = "ライブ配信の通知に使用します（システム設定で管理できます）", en = "Used for live-stream alerts (manage in system settings)", hk = "用於直播提醒通知（可在系統設定中管理）"),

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

                                    BiliLiveMonitorService.ensureNotificationChannels(context)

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

                            text = tr("相机权限", ja = "カメラ権限", en = "Camera", hk = "相機權限"),

                            color = MaterialTheme.colorScheme.onBackground,

                            fontSize = 16.sp,

                            fontWeight = FontWeight.Bold,

                            maxLines = 1,

                            overflow = TextOverflow.Ellipsis

                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(

                            text = tr("用于扫码传递名片", ja = "QRコードでカードを交換する際に使用します", en = "Used to exchange cards by scanning a QR code", hk = "用於掃碼傳遞名片"),

                            color = MaterialTheme.colorScheme.onSurfaceVariant,

                            fontSize = 13.sp,

                            lineHeight = 20.sp

                        )

                    }

                    Switch(

                        checked = cameraGranted,

                        onCheckedChange = { next ->

                            if (next) {

                                permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA))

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

                            text = tr("局域网权限", ja = "LAN権限", en = "Local network", hk = "區域網絡權限"),

                            color = MaterialTheme.colorScheme.onBackground,

                            fontSize = 16.sp,

                            fontWeight = FontWeight.Bold,

                            maxLines = 1,

                            overflow = TextOverflow.Ellipsis

                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(

                            text = tr("用于局域网同步发现设备（Android 17 及以上需要）", ja = "LAN同期でのデバイス検出に使用します（Android 17 以降で必要）", en = "Used to discover devices for LAN sync (required on Android 17+)", hk = "用於區域網絡同步發現裝置（Android 17 及以上需要）"),

                            color = MaterialTheme.colorScheme.onSurfaceVariant,

                            fontSize = 13.sp,

                            lineHeight = 20.sp

                        )

                    }

                    Switch(

                        checked = lanGranted,

                        onCheckedChange = { next ->

                            if (next) {

                                if (Build.VERSION.SDK_INT >= 37) {

                                    permissionLauncher.launch(arrayOf("android.permission.ACCESS_LOCAL_NETWORK"))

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

                            text = tr("安装权限", ja = "インストール権限", en = "Install apps", hk = "安裝權限"),

                            color = MaterialTheme.colorScheme.onBackground,

                            fontSize = 16.sp,

                            fontWeight = FontWeight.Bold,

                            maxLines = 1,

                            overflow = TextOverflow.Ellipsis

                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(

                            text = tr("用于下载更新后自动跳转安装", ja = "更新のダウンロード後、自動でインストール画面へ遷移します", en = "Jumps to the installer after an update is downloaded", hk = "用於下載更新後自動跳轉安裝"),

                            color = MaterialTheme.colorScheme.onSurfaceVariant,

                            fontSize = 13.sp,

                            lineHeight = 20.sp

                        )

                    }

                    Switch(

                        checked = installGranted,

                        onCheckedChange = {

                            openInstallPermissionSettings()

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

                            text = tr("定位权限", ja = "位置情報権限", en = "Location", hk = "定位權限"),

                            color = MaterialTheme.colorScheme.onBackground,

                            fontSize = 16.sp,

                            fontWeight = FontWeight.Bold,

                            maxLines = 1,

                            overflow = TextOverflow.Ellipsis

                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(

                            text = tr("用于“碰一碰”交换名片时记录城市信息", ja = "タップでカードを交換する際の都市情報の記録に使用します", en = "Records the city when exchanging cards by tap", hk = "用於「碰一碰」交換名片時記錄城市資訊"),

                            color = MaterialTheme.colorScheme.onSurfaceVariant,

                            fontSize = 13.sp,

                            lineHeight = 20.sp

                        )

                    }

                    Switch(

                        checked = locationGranted,

                        onCheckedChange = { next ->

                            if (next) {

                                permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))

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

                            text = tr("蓝牙权限", ja = "Bluetooth権限", en = "Bluetooth", hk = "藍牙權限"),

                            color = MaterialTheme.colorScheme.onBackground,

                            fontSize = 16.sp,

                            fontWeight = FontWeight.Bold,

                            maxLines = 1,

                            overflow = TextOverflow.Ellipsis

                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(

                            text = tr("用于\"靠近\"模式发现附近设备并交换名片", ja = "「ネア」モードで近くのデバイスを発見しカードを交換します", en = "Used by Near mode to discover nearby devices and exchange cards", hk = "用於「靠近」模式發現附近裝置並交換名片"),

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

                                    val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {

                                        arrayOf(

                                            Manifest.permission.BLUETOOTH_SCAN,

                                            Manifest.permission.BLUETOOTH_ADVERTISE,

                                            Manifest.permission.BLUETOOTH_CONNECT

                                        )

                                    } else {

                                        arrayOf(

                                            Manifest.permission.BLUETOOTH,

                                            Manifest.permission.BLUETOOTH_ADMIN,

                                            Manifest.permission.ACCESS_FINE_LOCATION

                                        )

                                    }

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
                            text = tr("本地网络权限", ja = "ローカルネットワーク権限", en = "Local network", hk = "本地網絡權限"),
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tr("用于局域网同步发现设备并互传数据（Android 17+）", ja = "LAN同期でのデバイス検出とデータ転送に使用します（Android 17+）", en = "Discover devices and transfer data over LAN (Android 17+)", hk = "用於區域網絡同步發現裝置並互傳數據（Android 17+）"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }

                    Switch(

                        checked = lanGranted,

                        onCheckedChange = { next ->

                            if (next) {

                                if (Build.VERSION.SDK_INT >= 37 && !lanGranted) {

                                    permissionLauncher.launch(arrayOf("android.permission.ACCESS_LOCAL_NETWORK"))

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

        if (townBound == true) {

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

                            text = tr("快捷方式权限", ja = "ショートカット権限", en = "Shortcuts", hk = "捷徑權限"),

                            color = MaterialTheme.colorScheme.onBackground,

                            fontSize = 16.sp,

                            fontWeight = FontWeight.Bold,

                            maxLines = 1,

                            overflow = TextOverflow.Ellipsis

                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(

                            text = tr("在系统桌面创建「小镇助手」快捷方式（移除请在桌面长按图标）", ja = "ホーム画面に「タウンアシスタント」のショートカットを作成します（削除はアイコンを長押し）", en = "Creates the Town Assistant shortcut on your home screen (long-press the icon to remove)", hk = "在系統桌面建立「小鎮助手」捷徑（移除請在桌面長按圖示）"),

                            color = MaterialTheme.colorScheme.onSurfaceVariant,

                            fontSize = 13.sp,

                            lineHeight = 20.sp

                        )

                    }

                    Text(

                        text = tr("添加", ja = "追加", en = "Add", hk = "添加"),

                        color = MaterialTheme.colorScheme.primary,

                        fontSize = 15.sp,

                        fontWeight = FontWeight.Medium,

                        modifier = Modifier

                            .clickable {

                                val result = TownAssistantShortcut.requestPin(context)

                                android.widget.Toast.makeText(

                                    context,

                                    TownAssistantShortcut.messageFor(result),

                                    android.widget.Toast.LENGTH_LONG

                                ).show()

                            }

                            .padding(horizontal = 12.dp, vertical = 6.dp)

                    )

                }

            }

        }

        }

    }

}
