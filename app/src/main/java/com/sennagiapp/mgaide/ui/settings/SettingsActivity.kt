package com.sennagiapp.mgaide.ui.settings

import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled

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

import top.yukonga.miuix.kmp.basic.TopAppBar as MiuixTopAppBar

import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior


import top.yukonga.miuix.kmp.icon.MiuixIcons

import com.sennagiapp.mgaide.ui.theme.MgaideIcons



import top.yukonga.miuix.kmp.utils.pressable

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

import androidx.compose.ui.platform.LocalHapticFeedback

import androidx.compose.foundation.isSystemInDarkTheme

import androidx.compose.foundation.layout.offset

import com.sennagiapp.mgaide.ui.components.MgListPage

import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator

import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.DropdownDefaults
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

import top.yukonga.miuix.kmp.basic.DropdownEntry

import top.yukonga.miuix.kmp.basic.DropdownItem

import top.yukonga.miuix.kmp.popup.OverlayDropdownPopup

import top.yukonga.miuix.kmp.popup.WindowDropdownPopup

import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.overlay.OverlayCascadingListPopup
import com.sennagiapp.mgaide.ui.components.BackDismissCascadingListPopup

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
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults

import com.sennagiapp.mgaide.ui.components.rememberGlassBandBrush

import com.sennagiapp.mgaide.ui.components.MgRadioCard


import com.sennagiapp.mgaide.ui.components.MgLoginForm
import com.sennagiapp.mgaide.ui.components.DonationNoticeDialog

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

import com.sennagiapp.mgaide.ui.theme.rememberAdvancedMaterialEnabledState
import com.sennagiapp.mgaide.ui.theme.rememberMorphTransitionEnabledState
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState

import com.sennagiapp.mgaide.ui.theme.rememberThemeStyleState

import com.sennagiapp.mgaide.ui.theme.setAdvancedMaterialEnabled
import com.sennagiapp.mgaide.ui.theme.setMorphTransitionEnabled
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

import com.sennagiapp.mgaide.ui.i18n.tr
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

@Composable

fun SettingsScreen(onBack: () -> Unit) {

    val listState = rememberLazyListState()

    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val context = LocalContext.current

    val navController = LocalNavController.current

    // 用应用级共享实例：导航作用域副本从未加载听歌历史，销毁时会把时长文件清零
    val musicViewModel: MusicViewModel = com.sennagiapp.mgaide.MGAideApplication.instance.sharedMusicViewModel

    val syncPrefs = remember { context.getSharedPreferences(PrefsFiles.CloudSync, Context.MODE_PRIVATE) }

    val mgProfile by musicViewModel.mgProfile.collectAsState()

    val refreshTick = remember { mutableIntStateOf(0) }


    // 打赏须知弹窗开关（投喂打赏入口点击时若尚未同意则先弹窗）
    var showDonationNotice by remember { mutableStateOf(false) }

    val haptic = LocalHapticFeedback.current

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {

        val observer = LifecycleEventObserver { _, event ->

            if (event == Lifecycle.Event.ON_RESUME) {

                musicViewModel.refreshMgProfileFromPrefs()

                refreshTick.intValue = refreshTick.intValue + 1

            }

        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }

    }

    // 2026-12-08 用户「设置页用户名字下面显示用户UID：xxxx就行了，不需要显示是否同步」：
    // 原先这里算 syncSubtitle（未开启 / 同步中 / 已同步 …），现在换成 UID。
    // 同步状态在「我的」页的下拉刷新与账号页都能看到，设置主页这行不必再报一次；
    // 而且「已同步」这种瞬时状态放在设置项副标题上，刷新一次就变，反而让人以为设置没生效。
    // 2026-12-12 用户「未登录时设置页的账户管理下面副文案显示未登录，不要空着」：
    // 原来未登录时 uid 为 null → orEmpty() → 空串，summary 整行不画。
    val accountSubtitle = mgProfile?.uid?.takeIf { it.isNotBlank() }?.let { "UID $it" }
        ?: tr("未登录", ja = "未ログイン", en = "Not signed in", hk = "未登入")

    val scrollBehavior = MiuixScrollBehavior()

    val advancedMaterial = LocalAdvancedMaterialEnabled.current

    val backgroundColor = MiuixTheme.colorScheme.surface

    val backdrop = rememberLayerBackdrop(backgroundColor = backgroundColor)

    // 常驻模糊: 顶栏始终保持半透明模糊, 不依赖滚动状态

    val blendAlpha = 0.7f

    // 2026-11-23 换 GlassTopAppBar 后，原来的 textureBlur 顶栏配色（topBarColor /
    // topAppBarColors）不再需要 —— 顶栏材质改由 GlassTopAppBar 内部按 backdrop 采样，
    // 这里只保留 backgroundColor 作为 Scaffold 容器色。

    Box(modifier = Modifier.fillMaxSize()) {

      CompositionLocalProvider(LocalIndication provides MiuixIndication(MiuixTheme.colorScheme.onBackground)) {

        Scaffold(

            // 2026-12-12 用户「进入设置页后，再进入设置的二级页时，会发现设置页在被往左推
            // 退出的同时慢慢会变成半透明」：
            // 这里原来没传 containerColor，Scaffold 用的是 miuix 默认容器色（半透明），
            // 平时下面没有别的东西看不出来；一旦转场把二级页推上来，设置页就被看穿。
            // 所有二级页（MgListPage / MgContentPage）都显式传 containerColor，
            // 所以只有设置主页有这个问题。改用与它们同一个口径 rgbGradientPageBase。
            containerColor = com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase(backgroundColor),

            topBar = {

                // 2026-11-23 用户反馈「设置页的顶栏你还没改造，还是澎湃3样式」：
                // 8.6.314 那批只覆盖了走 MgSecondaryPage / MgListPage 的子页面，
                // 设置**主页**是自建 Scaffold + MiuixTopAppBar + textureBlur 整块磨砂，
                // 被漏在外面。这里换成与其它子页同一套的 GlassTopAppBar。
                GlassTopAppBar(

                    title = tr("设置", ja = "設定", en = "Settings", hk = "設定"),

                    // 内容滚动判定（齐 miuix glass 指南 5.4）：搜索跳转等程序化滚动需要它。
                    isContentScrolled = com.sennagiapp.mgaide.ui.components.rememberIsContentScrolled(
                        listState, scrollBehavior,
                    ),
                    largeTitle = tr("设置", ja = "設定", en = "Settings", hk = "設定"),

                    // 设置主页保留大标题折叠（与首页工具页 / 我的页一致）。
                    expandable = true,

                    backdrop = if (advancedMaterial) backdrop else null,

                    scrollBehavior = scrollBehavior,

                    progressiveBlur = advancedMaterial,

                    bandBrush = rememberGlassBandBrush(),

                    bandOverhang = GlassTopAppBarDefaults.BandOverhang,

                    defaultWindowInsetsPadding = false, // 关掉横向挖孔避让（横屏标题右移，竖屏残留）

                    navigationIcon = {

                        GlassIconButton(onClick = onBack) {

                            Icon(
                                imageVector = MgaideIcons.ChevronBackward,
                                contentDescription = tr("返回", ja = "戻る", en = "Back", hk = "返回"),
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp),
                            )

                        }

                    },

                )

            }

        ) { paddingValues ->

            Box(

                modifier = Modifier

                    .fillMaxSize()

                    .then(if (advancedMaterial) Modifier.layerBackdrop(backdrop) else Modifier)

            ) {

                LazyColumn(

                    state = listState,

                    modifier = Modifier.fillMaxSize()

                        .overScrollVertical()

                        .scrollEndHaptic(hapticFeedbackType = HapticFeedbackType.TextHandleMove)

                        .nestedScroll(scrollBehavior.nestedScrollConnection),

                    contentPadding = PaddingValues(

                        start = 16.dp,

                        end = 16.dp,

                        top = paddingValues.calculateTopPadding() + SecondaryPageContentTopPadding,

                        bottom = 120.dp

                    ),

                    verticalArrangement = Arrangement.spacedBy(12.dp)

                ) {

                item {

                    // 2026-12-12 用户「设置页改成 账号：账户管理、我的下载 / 功能：音频、工具、我的 /
                    // 全局：主题、小部件、使用偏好、权限、语言、更新、MCP AI / 支持：问题反馈、
                    // 投喂打赏、制作人员、官网、条款、隐私、参考」—— 四组，四组都带标题。
                    // （此前账号组无标题，是"身份区一眼能认"的老口径，本轮统一。）
                    SectionHeader(tr("账号", ja = "アカウント", en = "Account", hk = "帳號"))

                    val username = mgProfile?.username ?: tr("账户管理", ja = "アカウント管理", en = "Account", hk = "賬戶管理")

                    val avatarUrl = mgProfile?.avatarUrl

                    SettingsGroupCard(

                        modifier = Modifier.fillMaxWidth()

                    ) {

                        ArrowPreference(

                            title = username,

                            summary = accountSubtitle,

                            onClick = { navController?.push(Route.SettingsAccount) }

                        )

                        ArrowPreference(

                            title = tr("我的下载", ja = "マイダウンロード", en = "My downloads", hk = "我的下載"),

                            summary = "Download/MG Aide",

                            onClick = { navController?.push(Route.SettingsDownloads) }

                        )

                    }

                }

                // 2026-12-07 用户「设置页的列表，从 音频工具我的 那一个融合型列表开始
                // 加左上角小标题」：账号组保持无标题（它是身份区，一眼能认），
                // 从这里起每组补一个左上角小标题。
                //
                // ⚠️ 别照抄音频页的 `padding(start = 16.dp).offset(x = (-16).dp)`：
                // 音频页的列表**没有横向 contentPadding**、卡片自己带 16dp，所以那对参数
                // 净效果为 0，标题距卡边 12dp（SmallTitle 自带 28dp 起始内边距 − 16）。
                // 本页 LazyColumn 已经有 start/end = 16dp 的 contentPadding，再叠一个
                // padding(start = 16) 就多缩进 16dp，标题离卡边 28dp —— 看着明显歪。
                // 这里用项目里现成的 [SectionHeader]（只做 offset(-16)），两页视觉一致。
                // 2026-12-12 用户四组重排：本组为「功能」，只留 音频 / 工具 / 我的。
                // （「音频与工具」这个名字在拆出「全局」组之后已经不准确，改叫「功能」。）
                item {
                    SectionHeader(tr("功能", ja = "機能", en = "Features", hk = "功能"))

                    SettingsGroupCard(

                        modifier = Modifier.fillMaxWidth()

                    ) {

                        ArrowPreference(

                            title = tr("音频", ja = "オーディオ", en = "Audio", hk = "音訊"),

                            onClick = { navController?.push(Route.SettingsAudio) }

                        )

                        ArrowPreference(

                            title = tr("工具", ja = "ツール", en = "Tools", hk = "工具"),

                            onClick = { navController?.push(Route.SettingsTools) }

                        )

                        // 2026-11-14 用户口径「设置页在工具下面新增一个『我的』」：
                        // 里面目前只有「隐藏tab」开关（开启后仅显示自定义小部件）
                        ArrowPreference(

                            title = tr("我的", ja = "マイ", en = "Mine", hk = "我的"),

                            onClick = { navController?.push(Route.SettingsMine) }

                        )

                    }

                }

                item {
                    SectionHeader(tr("全局", ja = "全体", en = "Global", hk = "全域"))

                    SettingsGroupCard(

                        modifier = Modifier.fillMaxWidth()

                    ) {

                        ArrowPreference(

                            title = tr("主题", ja = "テーマ", en = "Theme", hk = "主題"),

                            onClick = { navController?.push(Route.SettingsTheme) }

                        )

                        ArrowPreference(

                            title = tr("小部件", ja = "ウィジェット", en = "Widgets", hk = "小組件"),

                            onClick = { navController?.push(Route.SettingsWidgets) }

                        )

                        ArrowPreference(

                            title = tr("使用偏好", ja = "使用設定", en = "Preferences", hk = "使用偏好"),

                            onClick = { navController?.push(Route.SettingsPreferences) }

                        )


                        ArrowPreference(

                            title = tr("权限", ja = "権限", en = "Permissions", hk = "權限"),

                            onClick = { navController?.push(Route.SettingsPermissions) }

                        )

                        ArrowPreference(

                            title = tr("语言", ja = "言語", en = "Language", hk = "語言"),

                            onClick = { navController?.push(Route.SettingsLanguage) }

                        )

                        ArrowPreference(

                            title = tr("更新", ja = "アップデート", en = "Updates", hk = "更新"),

                            onClick = { navController?.push(Route.SettingsUpdate) }

                        )

                        ArrowPreference(

                            title = "MCP AI",

                            onClick = { navController?.push(Route.SettingsMcp) }

                        )

                    }

                }

                item {
                    SectionHeader(tr("支持", ja = "サポート", en = "Support", hk = "支援"))

                    SettingsGroupCard(

                        modifier = Modifier.fillMaxWidth()

                    ) {

                        // 问题反馈（2026-12-08 用户「设置-问题反馈去掉下拉菜单的响应，改成直接放
                        // 两个圆形图标在右侧让用户直接选择。一个是 QQ，工具页的交流里有图标，
                        // 直接用，套个背景色的圆形背景。邮件就用 miuix 的图标再套和 QQ 一样的背景」）：
                        //
                        // 2026-12-11 用户「问题反馈也做成进入子页面查看更多吧，然后就是挨个排下来：
                        // 日志录制、Q群反馈、邮箱反馈、日志历史」：
                        // 这一行回到 ArrowPreference，点进 SettingsFeedback 子页，
                        // 原来的两颗圆钮与新增的日志录制/历史都在那一页里。
                        ArrowPreference(
                            title = tr("问题反馈", ja = "フィードバック", en = "Feedback", hk = "問題回報"),
                            onClick = { navController?.push(Route.SettingsFeedback) },
                        )

                        ArrowPreference(

                            title = tr("投喂打赏", ja = "寄付", en = "Donate", hk = "投餵打賞"),

                            onClick = {
                                // 打赏须知：未同意先弹窗，同意后才进打赏页
                                if (musicViewModel.donationNoticeAgreedState.value) {
                                    navController?.push(Route.Donate)
                                } else {
                                    showDonationNotice = true
                                }
                            }

                        )

                        // 2026-12-12 用户四组重排：制作人员 / 官网 / 条款 / 隐私 / 参考 从原来
                        // 独立的无标题卡片**并入「支持」组**，与问题反馈、投喂打赏同卡。
                        ArrowPreference(

                            title = tr("制作人员", ja = "クレジット", en = "Credits", hk = "製作人員"),

                            onClick = { navController?.push(Route.Credits) }

                        )

                        ArrowPreference(

                            title = tr("访问官网", ja = "公式サイト", en = "Website", hk = "訪問官網"),

                            onClick = { openInExternalBrowser(context, "https://mgaide.rth2.xyz") }

                        )

                        ArrowPreference(

                            title = tr("软件使用条款", ja = "利用規約", en = "Terms of Use", hk = "軟件使用條款"),

                            onClick = { navController?.push(Route.TermsOfService) }

                        )

                        ArrowPreference(

                            title = tr("隐私协议", ja = "プライバシーポリシー", en = "Privacy Policy", hk = "隱私協議"),

                            onClick = { navController?.push(Route.PrivacyPolicy) }

                        )

                        ArrowPreference(

                            title = tr("参考列表", ja = "ライセンス", en = "Licenses", hk = "參考列表"),

                            onClick = { navController?.push(Route.OpenSourceLicenses) }

                        )

                    }

                }

                }

            }

        }

      }

    }

    // 打赏须知确认弹窗：同意 → 写入标记并进入打赏页；取消 → 仅收起
    DonationNoticeDialog(
        show = showDonationNotice,
        onAgree = {
            musicViewModel.agreeDonationNotice()
            showDonationNotice = false
            navController?.push(Route.Donate)
        },
        onDismiss = { showDonationNotice = false }
    )

}

@Composable

internal fun HomePreview(

    effectiveDarkTheme: Boolean,

    modifier: Modifier = Modifier

) {

    val containerShape = RoundedCornerShape(28.dp)

    var checked by rememberSaveable { mutableStateOf(true) }

    Surface(

        color = MiuixTheme.colorScheme.surfaceContainer,

        shape = containerShape,

        modifier = modifier

            .fillMaxWidth()

            .padding(horizontal = 20.dp, vertical = 10.dp)

            .height(220.dp)

    ) {

        Box(

            modifier = Modifier.fillMaxSize(),

            contentAlignment = Alignment.Center

        ) {

            Switch(

                checked = checked,

                onCheckedChange = { checked = it },

                modifier = Modifier.scale(4.2f)

            )

        }

    }

}

@Composable

internal fun SettingsPreferencesScreen(onBack: () -> Unit) {

    val context = LocalContext.current

    val predictiveBackEnabled by rememberPredictiveBackEnabledState()
    val advancedMaterialEnabled by rememberAdvancedMaterialEnabledState()
    val morphTransitionEnabled by rememberMorphTransitionEnabledState()

    SettingsSecondaryPage(

        title = tr("使用偏好", ja = "使用設定", en = "Preferences", hk = "使用偏好"),

        onBack = onBack

    ) {

        item {

            Card(

                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),

                cornerRadius = 20.dp,

                modifier = Modifier

                    .fillMaxWidth()

                    .padding(horizontal = 20.dp),

            ) {

                SettingsRowWithSwitch(

                    title = tr("预测性返回", ja = "予測バック", en = "Predictive back", hk = "預測性返回"),

                    subtitle = tr("开启后返回手势跟手缩放（需 Android 13+）", ja = "戻るジェスチャーに画面が追従して縮小します（Android 13+）", en = "Back gesture shrinks the page in real time (Android 13+)", hk = "開啟後返回手勢跟手縮放（需 Android 13+）"),

                    checked = predictiveBackEnabled,

                    onCheckedChange = {
                        com.sennagiapp.mgaide.data.local.CrashLogHelper.trace("settings", "predictive_back", it.toString())
                        setPredictiveBackEnabled(context, it)
                    }

                )
                SettingsRowWithSwitch(
                    title = tr("高级材质", ja = "高品質マテリアル", en = "Advanced material", hk = "高級材質"),
                    subtitle = tr("关闭后顶栏、底栏与弹窗使用实色背景", ja = "オフにするとトップバー・ボトムバー・ダイアログが単色背景になります", en = "Off: top bar, bottom bar and dialogs use solid colors", hk = "關閉後頂欄、底欄與彈窗使用實色背景"),
                    checked = advancedMaterialEnabled,
                    onCheckedChange = {
                        com.sennagiapp.mgaide.data.local.CrashLogHelper.trace("settings", "advanced_material", it.toString())
                        setAdvancedMaterialEnabled(context, it)
                    }

                )

                SettingsRowWithSwitch(
                    title = tr("一镜到底", ja = "シームレス遷移", en = "Seamless transition", hk = "一鏡到底"),
                    subtitle = tr("关闭后专辑速听、动态详情与小部件页面改为普通滑入过渡（需 Android 13+）", ja = "オフにするとアルバム・投稿・ウィジェットのページが通常のスライド遷移になります（Android 13+）", en = "Off: album, post and widget pages use a plain slide transition (Android 13+)", hk = "關閉後專輯速聽、動態詳情與小部件頁面改為普通滑入過渡（需 Android 13+）"),
                    checked = morphTransitionEnabled,
                    onCheckedChange = {
                        com.sennagiapp.mgaide.data.local.CrashLogHelper.trace("settings", "morph_transition", it.toString())
                        setMorphTransitionEnabled(context, it)
                    }

                )

            }

        }

    }

}


/**
 * 问题反馈行的圆形渠道钮（2026-12-08 用户「设置-问题反馈去掉下拉菜单的响应，改成直接放
 * 两个圆形图标在右侧让用户直接选择。一个是 QQ，工具页的交流里有图标，直接用，套个背景色的
 * 圆形背景。邮件就用 miuix 的图标再套和 QQ 一样的背景」）。
 *
 * 两个渠道共用这一个外壳，保证尺寸/圆角/按压反馈完全一致 —— 用户要的就是「成对」的观感。
 * 底色用 `background`（2026-12-08 用户「他们俩的圆形背景要用背景色填充」）：
 * 原来用 `surfaceContainer`，与所在卡片同色，圆底几乎看不出来、像两枚裸图标；
 * 换成 `background` 后在卡片上能看出实心圆，与 miuix「卡片内嵌圆钮」的观感一致。
 *
 * 按压反馈按项目口径走 miuix：`pressable` 给 Sink 反馈、`clickable` 的 indication 显式置 null
 * （禁用 Android 原生 ripple），两者共用同一个 interactionSource。
 */
@Composable
private fun FeedbackCircleButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(MiuixTheme.colorScheme.background)
            .pressable(
                interactionSource = interactionSource,
                indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
