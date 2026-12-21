package com.sennagiapp.mgaide.ui.settings


import android.app.Activity

import android.content.ClipData

import android.content.ClipboardManager

import android.content.ContentUris

import android.content.Context

import android.content.Intent

import android.database.Cursor

import android.net.Uri

import android.os.Build

import android.os.Bundle

import android.os.Environment

import android.provider.MediaStore

import android.text.format.DateUtils

import android.text.format.Formatter

import android.webkit.MimeTypeMap

import android.widget.Toast

import android.Manifest

import android.content.pm.PackageManager

import android.provider.Settings

import com.sennagiapp.mgaide.ui.tools.MapAppKind

import com.sennagiapp.mgaide.ui.tools.isMapAppInstalled

import com.sennagiapp.mgaide.mcp.McpService

import com.sennagiapp.mgaide.mcp.McpHttpServer

import com.sennagiapp.mgaide.mcp.McpUtils

import android.app.DownloadManager

import androidx.activity.ComponentActivity

import androidx.activity.SystemBarStyle

import androidx.activity.compose.setContent

import androidx.activity.enableEdgeToEdge

import androidx.activity.compose.rememberLauncherForActivityResult

import androidx.activity.result.contract.ActivityResultContracts

import androidx.compose.animation.AnimatedVisibility

import androidx.compose.animation.core.Animatable

import androidx.compose.animation.core.CubicBezierEasing

import androidx.compose.animation.core.FastOutSlowInEasing

import androidx.compose.animation.core.LinearEasing

import androidx.compose.animation.core.animateDpAsState

import androidx.compose.animation.core.animateFloatAsState

import androidx.compose.animation.core.spring

import androidx.compose.animation.core.tween

import androidx.compose.animation.core.Spring

import androidx.compose.animation.expandVertically

import androidx.compose.animation.fadeIn

import androidx.compose.animation.fadeOut

import androidx.compose.animation.shrinkVertically

import androidx.compose.animation.slideInVertically

import androidx.compose.animation.slideOutVertically

import androidx.compose.foundation.BorderStroke

import androidx.compose.foundation.Image

import androidx.compose.foundation.LocalOverscrollConfiguration

import androidx.compose.foundation.background

import androidx.compose.foundation.border

import androidx.compose.foundation.combinedClickable

import androidx.compose.foundation.gestures.detectTapGestures

import androidx.compose.foundation.ExperimentalFoundationApi

import androidx.compose.foundation.interaction.MutableInteractionSource

import androidx.compose.foundation.isSystemInDarkTheme

import androidx.compose.foundation.layout.Box

import androidx.compose.foundation.layout.Column

import androidx.compose.foundation.layout.ColumnScope

import androidx.compose.foundation.layout.Arrangement

import androidx.compose.foundation.layout.PaddingValues

import androidx.compose.foundation.layout.Row

import androidx.compose.foundation.layout.Spacer

import androidx.compose.foundation.layout.WindowInsets

import androidx.compose.foundation.layout.aspectRatio

import androidx.compose.foundation.layout.asPaddingValues

import androidx.compose.foundation.layout.fillMaxSize

import androidx.compose.foundation.layout.fillMaxHeight

import androidx.compose.foundation.layout.fillMaxWidth

import androidx.compose.foundation.layout.height

import androidx.compose.foundation.layout.heightIn

import androidx.compose.foundation.layout.imePadding

import androidx.compose.foundation.layout.navigationBars

import androidx.compose.foundation.layout.navigationBarsPadding

import androidx.compose.foundation.layout.padding

import androidx.compose.foundation.layout.size

import androidx.compose.foundation.layout.statusBarsPadding

import androidx.compose.foundation.layout.width

import androidx.compose.foundation.lazy.LazyColumn

import androidx.compose.foundation.lazy.LazyListState

import androidx.compose.foundation.lazy.LazyListScope

import androidx.compose.foundation.lazy.items

import androidx.compose.foundation.lazy.rememberLazyListState

import androidx.compose.foundation.shape.CircleShape

import androidx.compose.foundation.shape.RoundedCornerShape

import androidx.compose.material.icons.automirrored.rounded.Logout

import androidx.compose.material.icons.filled.SortByAlpha

import androidx.compose.material.icons.rounded.ChevronRight

import androidx.compose.material.icons.rounded.Close

import androidx.compose.material.icons.rounded.ContentCopy

import androidx.compose.material.icons.rounded.DarkMode

import androidx.compose.material.icons.rounded.Description

import androidx.compose.material.icons.rounded.Check

import androidx.compose.material.icons.rounded.Search

import androidx.compose.material.icons.rounded.Block

import androidx.compose.material.icons.rounded.ArrowBackIosNew

import androidx.compose.material.icons.rounded.Cloud

import androidx.compose.material.icons.rounded.CloudDownload

import androidx.compose.material.icons.rounded.CloudUpload

import androidx.compose.material.icons.rounded.Sync

import androidx.compose.material.icons.rounded.Wifi

import androidx.compose.material.icons.rounded.HelpOutline

import androidx.compose.material.icons.rounded.Palette

import androidx.compose.material.icons.rounded.Person

import androidx.compose.material.icons.rounded.Podcasts

import androidx.compose.material.icons.rounded.Tune

import androidx.compose.material.icons.rounded.VisibilityOff

import androidx.compose.material.icons.rounded.VolunteerActivism

import androidx.compose.material.icons.rounded.Delete

import androidx.compose.material.icons.rounded.Edit

import androidx.compose.material.icons.rounded.HomeRepairService

import androidx.compose.material.icons.rounded.KeyboardArrowDown

import androidx.compose.material.icons.rounded.KeyboardArrowUp

import androidx.compose.material.icons.rounded.MoreVert

import androidx.compose.material.icons.rounded.MusicNote

import androidx.compose.material.icons.rounded.NearMe

import androidx.compose.material.icons.rounded.Folder

import androidx.compose.material.icons.rounded.PhoneAndroid

import androidx.compose.material.icons.rounded.Computer

import androidx.compose.material.icons.rounded.Visibility

import androidx.compose.material.icons.rounded.Notifications

import androidx.compose.material.icons.rounded.LocationOn

import androidx.compose.material.icons.rounded.Memory

import androidx.compose.animation.animateContentSize

import androidx.compose.material.icons.rounded.Security

import androidx.compose.material.icons.rounded.FolderZip

import androidx.compose.material.icons.rounded.InsertDriveFile

import androidx.compose.material.icons.rounded.PhoneAndroid

import androidx.compose.material.icons.rounded.Science

import androidx.compose.material.icons.rounded.Contactless

import androidx.compose.material.icons.rounded.BugReport

import androidx.compose.material.icons.rounded.Add

import androidx.compose.material.icons.rounded.GridView

import androidx.compose.material.icons.rounded.Widgets

import top.yukonga.miuix.kmp.basic.Card

import top.yukonga.miuix.kmp.basic.CardDefaults

import top.yukonga.miuix.kmp.basic.Button

import top.yukonga.miuix.kmp.basic.ButtonDefaults

import top.yukonga.miuix.kmp.basic.BasicComponent

import top.yukonga.miuix.kmp.preference.ArrowPreference

import top.yukonga.miuix.kmp.utils.MiuixIndication

import androidx.compose.foundation.LocalIndication

import androidx.compose.runtime.CompositionLocalProvider

import top.yukonga.miuix.kmp.basic.Scaffold

import top.yukonga.miuix.kmp.basic.CircularProgressIndicator

import top.yukonga.miuix.kmp.basic.SmallTitle

import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar

import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior

import top.yukonga.miuix.kmp.basic.IconButton

import top.yukonga.miuix.kmp.icon.MiuixIcons

import com.sennagiapp.mgaide.ui.theme.MgaideIcons


import top.yukonga.miuix.kmp.blur.layerBackdrop

import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

import top.yukonga.miuix.kmp.blur.textureBlur

import top.yukonga.miuix.kmp.blur.BlendColorEntry

import top.yukonga.miuix.kmp.blur.BlurBlendMode

import top.yukonga.miuix.kmp.blur.BlurDefaults

import top.yukonga.miuix.kmp.utils.overScrollVertical

import top.yukonga.miuix.kmp.utils.scrollEndHaptic

import androidx.compose.ui.input.nestedscroll.nestedScroll

import androidx.compose.ui.graphics.lerp

import androidx.compose.ui.graphics.RectangleShape

import androidx.compose.runtime.snapshotFlow

import androidx.compose.ui.hapticfeedback.HapticFeedbackType

import androidx.compose.foundation.isSystemInDarkTheme

import androidx.compose.foundation.layout.offset

import com.sennagiapp.mgaide.ui.components.MgListPage

import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator

import com.sennagiapp.mgaide.ui.components.miuixProgressColors

import androidx.compose.material3.ExperimentalMaterial3Api

import androidx.compose.material3.FilledIconButton

import androidx.compose.material3.FloatingActionButton

import androidx.compose.material3.IconButtonDefaults

import androidx.compose.material3.MaterialTheme

import androidx.compose.material3.ModalBottomSheet

import top.yukonga.miuix.kmp.basic.Icon

import top.yukonga.miuix.kmp.basic.HorizontalDivider

import top.yukonga.miuix.kmp.basic.TextField

import top.yukonga.miuix.kmp.basic.TextFieldDefaults

import top.yukonga.miuix.kmp.basic.Surface

import top.yukonga.miuix.kmp.basic.Text

import androidx.compose.material3.dynamicDarkColorScheme

import androidx.compose.material3.dynamicLightColorScheme

import androidx.compose.material3.rememberModalBottomSheetState

import androidx.compose.runtime.Composable

import androidx.compose.runtime.DisposableEffect

import androidx.compose.runtime.LaunchedEffect

import androidx.compose.runtime.collectAsState

import androidx.compose.runtime.derivedStateOf

import androidx.compose.runtime.getValue

import androidx.compose.runtime.mutableIntStateOf

import androidx.compose.runtime.mutableStateOf

import androidx.compose.runtime.CompositionLocalProvider

import androidx.compose.runtime.remember

import androidx.compose.runtime.rememberCoroutineScope

import androidx.compose.runtime.saveable.rememberSaveable

import androidx.compose.runtime.setValue

import androidx.compose.ui.Alignment

import androidx.compose.ui.Modifier

import androidx.compose.ui.draw.alpha

import androidx.compose.ui.draw.clip

import androidx.compose.ui.draw.rotate

import androidx.compose.ui.draw.scale

import androidx.compose.ui.graphics.graphicsLayer

import androidx.compose.ui.graphics.Brush

import androidx.compose.ui.graphics.Color

import androidx.compose.ui.graphics.luminance

import androidx.compose.ui.graphics.vector.ImageVector

import androidx.compose.ui.input.pointer.pointerInput

import androidx.compose.ui.layout.ContentScale

import androidx.compose.ui.platform.LocalConfiguration

import androidx.compose.ui.platform.LocalContext

import androidx.compose.ui.platform.LocalLifecycleOwner

import androidx.compose.ui.platform.LocalDensity

import androidx.compose.ui.platform.LocalView

import androidx.compose.ui.res.painterResource

import androidx.compose.ui.text.font.FontWeight

import androidx.compose.ui.text.input.KeyboardType

import androidx.compose.ui.text.input.PasswordVisualTransformation

import androidx.compose.ui.text.input.VisualTransformation

import androidx.compose.ui.text.style.TextOverflow

import androidx.compose.ui.unit.dp

import androidx.compose.ui.unit.sp

import androidx.compose.ui.zIndex

import androidx.compose.ui.window.DialogWindowProvider

import androidx.core.view.WindowCompat

import androidx.compose.foundation.text.KeyboardOptions

import androidx.lifecycle.Lifecycle

import androidx.lifecycle.LifecycleEventObserver

import androidx.lifecycle.viewModelScope

import androidx.lifecycle.viewmodel.compose.viewModel

import coil.compose.AsyncImage

import coil.request.CachePolicy

import coil.request.ImageRequest

import com.google.gson.Gson

import com.google.gson.reflect.TypeToken

import com.sennagiapp.mgaide.R

import com.sennagiapp.mgaide.BuildConfig

import com.sennagiapp.mgaide.data.model.QqGroupItem

import com.sennagiapp.mgaide.data.model.NavPreferenceStore

import com.sennagiapp.mgaide.data.network.RetrofitClient

import com.sennagiapp.mgaide.service.BiliLiveMonitorService

import com.sennagiapp.mgaide.ui.components.BottomFadeOverlay

import com.sennagiapp.mgaide.ui.components.MgCheckbox

import top.yukonga.miuix.kmp.basic.Switch

import com.sennagiapp.mgaide.ui.components.MgRadioCard


import com.sennagiapp.mgaide.ui.components.MgLoginForm

import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHeight

import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHorizontalPadding

import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconButtonSize

import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconSize


import com.sennagiapp.mgaide.ui.components.SecondaryTopBarTitleFontSize

import com.sennagiapp.mgaide.ui.components.SecondaryTopBarAnimatedTitle

import com.sennagiapp.mgaide.ui.components.SecondaryPageContentTopPadding

import com.sennagiapp.mgaide.ui.components.bounceOverscroll



import com.sennagiapp.mgaide.ui.components.dimClickable

import com.sennagiapp.mgaide.ui.components.NoneStateGif

import com.sennagiapp.mgaide.ui.home.LocalTemplateActionSheetDismiss

import com.sennagiapp.mgaide.ui.home.TemplateActionSheet

import com.sennagiapp.mgaide.ui.theme.AppThemeMode

import com.sennagiapp.mgaide.ui.theme.AppThemeStyle

import com.sennagiapp.mgaide.ui.theme.AppIcons

import com.sennagiapp.mgaide.ui.theme.AccentOrange

import com.sennagiapp.mgaide.ui.theme.CardBackgroundDark

import com.sennagiapp.mgaide.ui.theme.CardBackgroundLight

import com.sennagiapp.mgaide.ui.theme.MGAideTheme

import com.sennagiapp.mgaide.ui.theme.ThunderPurple

import com.sennagiapp.mgaide.ui.theme.ThunderRed

import com.sennagiapp.mgaide.ui.theme.ThunderV2Blue

import com.sennagiapp.mgaide.ui.theme.ThunderV2Red

import com.sennagiapp.mgaide.ui.theme.ThunderV3Cyan

import com.sennagiapp.mgaide.ui.theme.ThunderV3Lime

import com.sennagiapp.mgaide.ui.theme.LoveThorPurple

import com.sennagiapp.mgaide.ui.theme.LoveThorYellow

import com.sennagiapp.mgaide.ui.theme.rememberThemeModeState

import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState

import com.sennagiapp.mgaide.ui.theme.rememberThemeStyleState

import com.sennagiapp.mgaide.ui.theme.setPredictiveBackEnabled

import com.sennagiapp.mgaide.ui.theme.setDynamicColorEnabled

import com.sennagiapp.mgaide.ui.theme.setThemeMode

import com.sennagiapp.mgaide.ui.theme.setThemeStyle

import com.sennagiapp.mgaide.ui.tools.GroupRowCard

import com.sennagiapp.mgaide.ui.tools.JoinButton

import com.sennagiapp.mgaide.ui.tools.ToolPageWrapper

import com.sennagiapp.mgaide.ui.tools.openGroupLinkInQq

import com.sennagiapp.mgaide.utils.openInExternalBrowser

import com.sennagiapp.mgaide.update.enqueueUpdateApkDownload

import com.sennagiapp.mgaide.update.IdleUpdateDownloader

import com.sennagiapp.mgaide.update.apkUriForFile

import com.sennagiapp.mgaide.update.launchApkInstaller

import com.sennagiapp.mgaide.viewmodel.MgUserProfile

import com.sennagiapp.mgaide.viewmodel.MusicViewModel

import androidx.core.content.ContextCompat

import androidx.core.app.NotificationManagerCompat

import android.app.NotificationManager

import kotlinx.coroutines.Job

import kotlinx.coroutines.Dispatchers

import kotlinx.coroutines.flow.collectLatest

import kotlinx.coroutines.delay

import kotlinx.coroutines.launch

import kotlinx.coroutines.withContext

import java.text.SimpleDateFormat

import java.util.Date

import java.util.Locale

import okhttp3.OkHttpClient

import okhttp3.Request

import top.yukonga.miuix.kmp.theme.MiuixTheme

import com.sennagiapp.mgaide.nav.Route

import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.ui.i18n.tr


@Composable

fun SettingsMcpScreen(onBack: () -> Unit) {

    val context = LocalContext.current

    val listState = rememberLazyListState()

    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val prefs = remember { context.getSharedPreferences(PrefsFiles.McpSettings, Context.MODE_PRIVATE) }



    var isServerEnabled by remember {

        mutableStateOf(prefs.getBoolean("mcp_enabled", false))

    }

    val localIp = remember { McpUtils.getLocalIpAddress(context) }

    val port = McpHttpServer.DEFAULT_PORT



    val clipboard = remember { context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager }



    fun copyToClipboard(text: String, label: String) {

        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))

        Toast.makeText(
            context,
            tr("已复制到剪贴板", ja = "クリップボードにコピーしました", en = "Copied to clipboard", hk = "已複製到剪貼簿"),
            Toast.LENGTH_SHORT
        ).show()

    }



    fun updateServerState(enabled: Boolean) {

        isServerEnabled = enabled

        prefs.edit().putBoolean("mcp_enabled", enabled).apply()

        if (enabled) {

            McpService.start(context)

        } else {

            McpService.stop(context)

        }

    }



    ToolPageWrapper(

        title = "MCP Server",

        onBack = onBack

    ) {

        Box(modifier = Modifier.fillMaxSize()) {

            LazyColumn(

                state = listState,

                modifier = Modifier.fillMaxSize(),

                contentPadding = PaddingValues(

                    top = SecondaryPageContentTopPadding,

                    bottom = 24.dp + navBarPadding

                )

            ) {

                item {

                    Text(

                        text = tr("服务状态", ja = "サービスの状態", en = "Status", hk = "服務狀態"),

                        fontSize = 13.sp,

                        fontWeight = FontWeight.Medium,

                        color = MaterialTheme.colorScheme.onSurfaceVariant,

                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp)

                    )

                }



                item {

                    SettingsGroupCard(

                        modifier = Modifier

                            .fillMaxWidth()

                            .padding(horizontal = 16.dp)

                    ) {

                        SettingsRowWithSwitch(

                            title = tr("启用 MCP Server", ja = "MCP Server を有効化", en = "Enable MCP Server", hk = "啟用 MCP Server"),

                            subtitle = tr(
                                "允许 AI 助手通过 MCP 协议访问数据",
                                ja = "AI アシスタントが MCP 経由でデータにアクセスできるようにします",
                                en = "Let AI assistants access your data over MCP",
                                hk = "允許 AI 助手透過 MCP 協議存取數據"
                            ),

                            checked = isServerEnabled,

                            onCheckedChange = { updateServerState(it) }

                        )



                        val isRunning = McpService.isRunning

                        Row(

                            modifier = Modifier

                                .fillMaxWidth()

                                .padding(horizontal = 16.dp, vertical = 14.dp),

                            verticalAlignment = Alignment.CenterVertically

                        ) {

                            Column(modifier = Modifier.weight(1f)) {

                                Text(

                                    text = tr("运行状态", ja = "稼働状況", en = "Running", hk = "運行狀態"),

                                    color = MaterialTheme.colorScheme.onBackground,

                                    fontSize = 16.sp,

                                    fontWeight = FontWeight.Bold

                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(

                                    text = if (isRunning) {
                                        tr("运行中", ja = "稼働中", en = "Running", hk = "運行中")
                                    } else {
                                        tr("已停止", ja = "停止中", en = "Stopped", hk = "已停止")
                                    },

                                    color = if (isRunning) androidx.compose.ui.graphics.Color(0xFF4CAF50) else MaterialTheme.colorScheme.onSurfaceVariant,

                                    fontSize = 13.sp

                                )

                            }

                            // 右侧动作统一用 miuix 图标 + miuix IconButton（自带圆形按压蒙层，
                            // 与设置页其他入口手感一致），不再用 Material 的裸 Icon + clickable
                            IconButton(
                                onClick = {
                                    if (isServerEnabled) {
                                        McpService.stop(context)
                                        McpService.start(context)
                                        Toast.makeText(
                                            context,
                                            tr("已刷新", ja = "更新しました", en = "Refreshed", hk = "已刷新"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = MgaideIcons.Refresh,
                                    contentDescription = tr("重启服务", ja = "サービスを再起動", en = "Restart service", hk = "重啟服務"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                        }

                    }

                }



                item { Spacer(modifier = Modifier.height(18.dp)) }



                item {

                    SettingsGroupCard(

                        modifier = Modifier

                            .fillMaxWidth()

                            .padding(horizontal = 16.dp)

                    ) {

                        Surface(

                            onClick = {

                                copyToClipboard(

                                    McpUtils.generateMcpConfigJson(port, localIp),

                                    tr("MCP 本机配置", ja = "MCP ローカル設定", en = "MCP local config", hk = "MCP 本機配置")

                                )

                            },

                            shape = RoundedCornerShape(20.dp),

                            color = MiuixTheme.colorScheme.surfaceContainer,

                            modifier = Modifier.fillMaxWidth()

                        ) {

                            Box(

                                modifier = Modifier

                                    .fillMaxWidth()

                                    .padding(vertical = 16.dp),

                                contentAlignment = Alignment.Center

                            ) {

                                Text(

                                    text = tr("复制本机配置", ja = "ローカル設定をコピー", en = "Copy local config", hk = "複製本機配置"),

                                    color = MaterialTheme.colorScheme.onBackground,

                                    fontSize = 16.sp,

                                    fontWeight = FontWeight.Bold

                                )

                            }

                        }



                        if (localIp != null) {

                            val lanIp = localIp

                            Surface(

                                onClick = {

                                    copyToClipboard(

                                        McpUtils.generateMcpConfigJsonLan(port, lanIp),

                                        tr("MCP 局域网配置", ja = "MCP LAN 設定", en = "MCP LAN config", hk = "MCP 區域網配置")

                                    )

                                },

                                shape = RoundedCornerShape(20.dp),

                                color = MiuixTheme.colorScheme.surfaceContainer,

                                modifier = Modifier.fillMaxWidth()

                            ) {

                                Box(

                                    modifier = Modifier

                                        .fillMaxWidth()

                                        .padding(vertical = 16.dp),

                                    contentAlignment = Alignment.Center

                                ) {

                                    Text(

                                        text = tr("复制局域网配置", ja = "LAN 設定をコピー", en = "Copy LAN config", hk = "複製區域網配置"),

                                        color = MaterialTheme.colorScheme.onBackground,

                                        fontSize = 16.sp,

                                        fontWeight = FontWeight.Bold

                                    )

                                }

                            }

                        }

                    }

                }



                item { Spacer(modifier = Modifier.height(18.dp)) }



                item {

                    Text(

                        text = tr("使用说明", ja = "使い方", en = "How to use", hk = "使用說明"),

                        fontSize = 13.sp,

                        fontWeight = FontWeight.Medium,

                        color = MaterialTheme.colorScheme.onSurfaceVariant,

                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp)

                    )

                }



                item {

                    Column(

                        modifier = Modifier.padding(horizontal = 16.dp)

                    ) {

                        Text(

                            text = tr(
                                "本机配置：本机使用，IP 固定不变",
                                ja = "ローカル設定：この端末用。IP は固定です",
                                en = "Local config: for this device, the IP stays fixed",
                                hk = "本機配置：本機用，IP 固定唔變"
                            ),

                            fontSize = 14.sp,

                            color = MaterialTheme.colorScheme.onSurfaceVariant,

                            lineHeight = 22.sp

                        )

                        Text(

                            text = tr(
                                "局域网配置：其他设备通过 WiFi 访问，当前 IP: ${localIp ?: tr("未连接", ja = "未接続", en = "not connected", hk = "未連接")}",
                                ja = "LAN 設定：他の端末から WiFi 経由でアクセスします。現在の IP: ${localIp ?: tr("未接続", ja = "未接続", en = "not connected", hk = "未連接")}",
                                en = "LAN config: other devices connect over Wi-Fi. Current IP: ${localIp ?: tr("未连接", ja = "未接続", en = "not connected", hk = "未連接")}",
                                hk = "區域網配置：其他裝置透過 WiFi 存取，當前 IP: ${localIp ?: tr("未连接", ja = "未接続", en = "not connected", hk = "未連接")}"
                            ),

                            fontSize = 14.sp,

                            color = MaterialTheme.colorScheme.onSurfaceVariant,

                            lineHeight = 22.sp

                        )

                    }

                }



                item { Spacer(modifier = Modifier.height(18.dp)) }



                item {

                    Text(

                        text = tr("AI 可用能力", ja = "AI が使える機能", en = "What AI can do", hk = "AI 可用能力"),

                        fontSize = 13.sp,

                        fontWeight = FontWeight.Medium,

                        color = MaterialTheme.colorScheme.onSurfaceVariant,

                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp)

                    )

                }



                item {

                    SettingsGroupCard(

                        modifier = Modifier

                            .fillMaxWidth()

                            .padding(horizontal = 16.dp)

                    ) {

                        val capabilities = McpHttpServer.CAPABILITIES

                        for (index in capabilities.indices) {

                            val cap = capabilities[index]

                            Row(

                                modifier = Modifier

                                    .fillMaxWidth()

                                    .padding(horizontal = 16.dp, vertical = 14.dp),

                                verticalAlignment = Alignment.CenterVertically

                            ) {

                                Text(

                                    text = mcpCapabilityLabel(cap.id, cap.name),

                                    color = MaterialTheme.colorScheme.onBackground,

                                    fontSize = 16.sp,

                                    fontWeight = FontWeight.Bold,

                                    modifier = Modifier.weight(1f)

                                )

                                Icon(

                                    imageVector = MgaideIcons.ChevronForward,

                                    contentDescription = null,

                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,

                                    modifier = Modifier.size(20.dp)

                                )

                            }

                        }

                    }

                }

            }

        }

    }

}

/**
 * MCP 能力的展示名。
 *
 * `McpHttpServer.CAPABILITIES` 里的 `name` / `description` 同时会作为 JSON 通过
 * `/capabilities` 接口发给 AI 助手，属于对外契约，**不能**跟着界面语言变；
 * 这里按 `id` 在 UI 层另做一层本地化，认不出的 id 直接回落接口里的原名。
 */
private fun mcpCapabilityLabel(id: String, fallback: String): String = when (id) {
    "get_live_status" -> tr("获取直播状态", ja = "配信状態を取得", en = "Get live status", hk = "獲取直播狀態")
    "get_wallpapers" -> tr("获取相册壁纸", ja = "壁紙を取得", en = "Get wallpapers", hk = "獲取相簿壁紙")
    "search_music" -> tr("搜索音乐", ja = "楽曲を検索", en = "Search music", hk = "搜尋音樂")
    "get_favorites" -> tr("获取收藏列表", ja = "お気に入りを取得", en = "Get favorites", hk = "獲取收藏列表")
    "get_quku" -> tr("获取曲库列表", ja = "ライブラリを取得", en = "Get library", hk = "獲取曲庫列表")
    "get_listening_history" -> tr("获取听歌记录", ja = "再生履歴を取得", en = "Get listening history", hk = "獲取聽歌記錄")
    "get_card_exchange_records" -> tr("获取名片交换记录", ja = "名刺交換の記録を取得", en = "Get card exchanges", hk = "獲取名片交換記錄")
    "get_history_debug" -> tr("听歌数据诊断", ja = "再生データの診断", en = "Listening data diagnostics", hk = "聽歌數據診斷")
    else -> fallback
}
