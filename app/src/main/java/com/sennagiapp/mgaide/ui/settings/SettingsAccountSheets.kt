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

import androidx.compose.foundation.clickable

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

import androidx.compose.material.icons.Icons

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


import androidx.compose.material.icons.rounded.Notifications

import androidx.compose.material.icons.rounded.LocationOn

import androidx.compose.material.icons.rounded.Memory

import androidx.compose.material.icons.rounded.Refresh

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
import com.sennagiapp.mgaide.ui.mine.nexioSheetBottomCropCompensationDp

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
import com.sennagiapp.mgaide.ui.i18n.tr



@Composable

internal fun LogoutConfirmSheet(

    username: String,

    avatarUrl: String?,

    onDismissRequest: () -> Unit,

    onDisableSync: () -> Unit,

    onLogout: () -> Unit

) {

    val context = LocalContext.current

    val scope = rememberCoroutineScope()

    var isLoading by rememberSaveable { mutableStateOf(false) }

    var logoutJob by remember { mutableStateOf<Job?>(null) }



    fun cancelPendingLogout() {

        logoutJob?.cancel()

        logoutJob = null

        isLoading = false

    }



    TemplateActionSheet(

        title = tr("退出登录", ja = "ログアウト", en = "Sign out", hk = "退出登入"),

        leftIcon = MgaideIcons.Close,

        rightIcon = Icons.Rounded.Close,

        onDismissRequest = {

            cancelPendingLogout()

            onDismissRequest()

        },

        onLeftClick = {

            cancelPendingLogout()

            onDismissRequest()

        },

        onRightClick = {

            cancelPendingLogout()

            onDismissRequest()

        },

        showRightButton = false,

        dismissOnLeftClick = true,

        // 2026-12-08 用户「根据头像弹窗优化一下退出登录弹窗，它的内容各种顶距底距不对」：
        // 原来这里是 0dp —— 按钮自己写死 24dp 底距，且不补导航栏，
        // 手势条一开按钮就贴着手势条。改成与头像弹窗完全同款：
        // 20dp 基础底距（容器自动叠加 navigationBarsPadding），
        // 按钮再补回 NexioUI 卡底探出的裁切。
        bottomPadding = 20.dp

    ) {

        val dismissWithAnimation = LocalTemplateActionSheetDismiss.current

        val textAlpha by animateFloatAsState(

            targetValue = if (isLoading) 0f else 1f,

            animationSpec = tween(durationMillis = 180),

            label = "LogoutConfirmTextAlpha"

        )



        Box(

            modifier = Modifier

                .fillMaxWidth()

                .heightIn(min = 280.dp, max = minOf(420.dp, LocalConfiguration.current.screenHeightDp.dp * 0.55f))

        ) {

            Column(

                modifier = Modifier

                    .fillMaxWidth()

                    .padding(bottom = 112.dp),

                horizontalAlignment = Alignment.CenterHorizontally

            ) {

                // 顶距对齐头像弹窗（48dp）。原来是 18dp，标题栏一收就显得头像顶到边上。
                Spacer(modifier = Modifier.height(48.dp))



                Box(

                    modifier = Modifier

                        .size(112.dp)

                        .clip(CircleShape)

                        .background(MiuixTheme.colorScheme.surfaceContainer),

                    contentAlignment = Alignment.Center

                ) {

                    if (!avatarUrl.isNullOrBlank()) {

                        val req = remember(avatarUrl) {

                            ImageRequest.Builder(context)

                                .data(avatarUrl)

                                .crossfade(true)

                                .build()

                        }

                        AsyncImage(

                            model = req,

                            contentDescription = null,

                            contentScale = ContentScale.Crop,

                            modifier = Modifier.fillMaxSize()

                        )

                    } else {

                        Text(

                            text = username.trim().firstOrNull()?.toString().orEmpty(),

                            color = MaterialTheme.colorScheme.onSurfaceVariant,

                            fontWeight = FontWeight.Bold,

                            fontSize = 38.sp

                        )

                    }

                }



                Spacer(modifier = Modifier.height(18.dp))



                Text(

                    text = username.trim().ifBlank {
                        tr("当前账号", ja = "現在のアカウント", en = "Current account", hk = "當前帳號")
                    },

                    fontWeight = FontWeight.Bold,

                    color = MaterialTheme.colorScheme.onBackground,

                    fontSize = 22.sp,

                    maxLines = 1,

                    overflow = TextOverflow.Ellipsis

                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(

                    text = tr("即将退出当前账户", ja = "現在のアカウントからログアウトします", en = "You're about to sign out", hk = "即將退出當前帳戶"),

                    color = MaterialTheme.colorScheme.onSurfaceVariant,

                    fontSize = 13.sp

                )

            }



            Button(

                onClick = {

                    if (isLoading) return@Button

                    isLoading = true

                    logoutJob = scope.launch {

                        dismissWithAnimation {

                            onDismissRequest()

                            onDisableSync()

                            onLogout()

                        }

                    }

                },

                enabled = !isLoading,

                modifier = Modifier

                    .align(Alignment.BottomCenter)

                    .fillMaxWidth()

                    .padding(top = 16.dp)

                    // 与头像弹窗同款：sheet 已给 20dp 基础底距，这里只补回
                    // NexioUI「状态栏+5dp」卡底探出的裁切，否则按钮会被裁得贴着手势条
                    .padding(bottom = nexioSheetBottomCropCompensationDp())

                    .height(56.dp),

                colors = ButtonDefaults.buttonColorsPrimary(color = MaterialTheme.colorScheme.primary),

                cornerRadius = 16.dp

            ) {

                Box(

                    modifier = Modifier.fillMaxWidth(),

                    contentAlignment = Alignment.Center

                ) {

                    Text(

                        text = tr("确认退出", ja = "ログアウトする", en = "Sign out", hk = "確認退出"),

                        fontSize = 18.sp,

                        fontWeight = FontWeight.Bold,

                        color = MaterialTheme.colorScheme.onPrimary,

                        modifier = Modifier.graphicsLayer { alpha = textAlpha }

                    )

                    if (isLoading) {

                        CircularProgressIndicator(

                            colors = miuixProgressColors(foregroundColor = MaterialTheme.colorScheme.onPrimary),

                            strokeWidth = 2.5.dp,

                            modifier = Modifier.size(22.dp)

                        )

                    }

                }

            }

        }

    }

}



@Composable

internal fun AvatarRefreshSheet(

    avatarUrl: String?,

    username: String,

    onDismissRequest: () -> Unit,

    onRefreshAvatar: suspend () -> Result<Unit>

) {

    val context = LocalContext.current

    val scope = rememberCoroutineScope()

    var isLoading by rememberSaveable { mutableStateOf(false) }

    var refreshKey by rememberSaveable { mutableIntStateOf(0) }

    val textAlpha by animateFloatAsState(

        targetValue = if (isLoading) 0f else 1f,

        animationSpec = tween(durationMillis = 180),

        label = "AvatarRefreshTextAlpha"

    )



    TemplateActionSheet(

        title = tr("头像", ja = "プロフィール画像", en = "Avatar", hk = "頭像"),

        subtitle = tr("来自毛怪俱乐部", ja = "MG Club から", en = "From MG Club", hk = "來自毛怪俱樂部"),

        leftIcon = MgaideIcons.Close,

        rightIcon = Icons.Rounded.Close,

        onDismissRequest = { onDismissRequest() },

        onLeftClick = { onDismissRequest() },

        onRightClick = { onDismissRequest() },

        showRightButton = false,

        dismissOnLeftClick = true,

        // 2026-12-05 用户口径「重新拉取头像按钮底距参考其他带按钮连底弹窗优化」：
        // 与 MineCardSheets 同款 —— 20dp 基础底距（applyNavInset 自动补导航栏），
        // 按钮自己再补回 NexioUI 卡底探出的裁切。
        bottomPadding = 20.dp

    ) {

        val dismissWithAnimation = LocalTemplateActionSheetDismiss.current

        Box(

            modifier = Modifier

                .fillMaxWidth()

                .heightIn(min = 280.dp, max = minOf(420.dp, LocalConfiguration.current.screenHeightDp.dp * 0.55f))

        ) {

            Column(

                modifier = Modifier

                    .fillMaxWidth()

                    .padding(bottom = 112.dp),

                horizontalAlignment = Alignment.CenterHorizontally

            ) {

                // 2026-12-05 用户口径「头像顶距加 30dp」：18 → 48
                Spacer(modifier = Modifier.height(48.dp))



                Box(

                    modifier = Modifier

                        .size(112.dp)

                        .clip(CircleShape)

                        .background(MiuixTheme.colorScheme.surfaceContainer),

                    contentAlignment = Alignment.Center

                ) {

                    if (!avatarUrl.isNullOrBlank()) {

                        val req = remember(avatarUrl) {

                            ImageRequest.Builder(context)

                                .data(avatarUrl)

                                .crossfade(true)

                                .build()

                        }

                        AsyncImage(

                            model = req,

                            contentDescription = null,

                            contentScale = ContentScale.Crop,

                            modifier = Modifier.fillMaxSize()

                        )

                    } else {

                        Text(

                            text = username.trim().firstOrNull()?.toString().orEmpty(),

                            color = MaterialTheme.colorScheme.onSurfaceVariant,

                            fontWeight = FontWeight.Bold,

                            fontSize = 38.sp

                        )

                    }

                }

                // 2026-12-08 用户「头像距离下面的重新拉取头像按钮太近了，增加 20dp」：
                // 头像块与按钮之间原本只有 Box 的剩余高度在撑，密集屏上几乎贴住按钮。
                // 这里显式补一段固定间距，不再靠 min/maxHeight 的余量碰运气。
                Spacer(modifier = Modifier.height(20.dp))

            }



            Button(

                onClick = {

                    if (isLoading) return@Button

                    isLoading = true

                    scope.launch {

                        val result = onRefreshAvatar()

                        if (result.isSuccess) {

                            refreshKey++

                            dismissWithAnimation {

                                isLoading = false

                                onDismissRequest()

                            }

                        } else {

                            isLoading = false

                            Toast.makeText(

                                context,

                                result.exceptionOrNull()?.message
                                        ?: tr("刷新失败", ja = "更新に失敗", en = "Refresh failed", hk = "刷新失敗"),

                                Toast.LENGTH_SHORT

                            ).show()

                        }

                    }

                },

                enabled = !isLoading,

                modifier = Modifier

                    .align(Alignment.BottomCenter)

                    .fillMaxWidth()

                    .padding(top = 16.dp)

                    // 24dp → 补偿值：sheet 已给 20dp 基础底距，这里只需补回
                    // NexioUI「状态栏+5dp」卡底探出屏幕的裁切（手机），
                    // 否则按钮会被裁得贴着手势条
                    .padding(bottom = nexioSheetBottomCropCompensationDp())

                    .height(56.dp),

                colors = ButtonDefaults.buttonColorsPrimary(color = MaterialTheme.colorScheme.primary),

                cornerRadius = 16.dp

            ) {

                Box(

                    modifier = Modifier.fillMaxWidth(),

                    contentAlignment = Alignment.Center

                ) {

                    Text(

                        text = tr("重新拉取头像", ja = "画像を再取得", en = "Fetch again", hk = "重新拉取頭像"),

                        fontSize = 18.sp,

                        fontWeight = FontWeight.Bold,

                        color = MaterialTheme.colorScheme.onPrimary,

                        modifier = Modifier.graphicsLayer { alpha = textAlpha }

                    )

                    if (isLoading) {

                        CircularProgressIndicator(

                            colors = miuixProgressColors(foregroundColor = MaterialTheme.colorScheme.onPrimary),

                            strokeWidth = 2.5.dp,

                            modifier = Modifier.size(22.dp)

                        )

                    }

                }

            }

        }

    }

}


