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

import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import com.sennagiapp.mgaide.ui.components.MgGlassDropdownPreference
import com.sennagiapp.mgaide.ui.components.LocalSecondaryPageBackdrop
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.overlay.OverlayCascadingListPopup
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import com.sennagiapp.mgaide.ui.components.BackDismissCascadingListPopup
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
import androidx.compose.ui.platform.LocalHapticFeedback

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
import androidx.compose.ui.text.style.TextAlign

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

import com.sennagiapp.mgaide.ui.i18n.AppLanguage
import com.sennagiapp.mgaide.ui.i18n.L10n
import com.sennagiapp.mgaide.ui.i18n.tr
import top.yukonga.miuix.kmp.theme.MiuixTheme

import com.sennagiapp.mgaide.nav.Route

import com.sennagiapp.mgaide.nav.LocalNavController


internal data class UpdateLogEntry(

    val version: String,

    val link: String? = null,

    val linktype: String? = null,

    val date: String,

    val type: String,

    val changes: List<String>

)



internal fun parseVersionKey(raw: String): Long {

    val cleaned =

        raw

            .replace("Android_Ver", "", ignoreCase = true)

            .replace("MG Aide", "", ignoreCase = true)

            .replace(',', '.')

            .replace(Regex("[^0-9.]"), "")

            .trim('.')

    val parts = cleaned.split('.').filter { it.isNotBlank() }

    val major = parts.getOrNull(0)?.toIntOrNull() ?: 0

    val minor = parts.getOrNull(1)?.toIntOrNull() ?: 0

    val patch = parts.getOrNull(2)?.toIntOrNull() ?: 0

    return major.toLong() * 1_000_000L + minor.toLong() * 1_000L + patch.toLong()

}



internal fun extractVersionNumber(raw: String): String {

    val cleaned =

        raw

            .replace("Android_Ver", "", ignoreCase = true)

            .replace("MG Aide", "", ignoreCase = true)

            .replace(',', '.')

            .replace(Regex("[^0-9.]"), "")

            .trim('.')

    return cleaned.ifBlank { raw }

}



internal data class ChangeItem(val tag: String, val content: String)



internal fun parseChangeItem(line: String): ChangeItem {

    val trimmed = line.trim()

    val knownTags = listOf("新增", "优化", "修复", "删除")

    for (tag in knownTags) {

        if (trimmed.startsWith(tag)) {

            val content = trimmed.removePrefix(tag).trimStart()

            return ChangeItem(tag, content)

        }

    }

    return ChangeItem("", trimmed)

}



@Composable

internal fun ChangeTagBadge(tag: String) {

    val (bgColor, textColor) = when (tag) {

        "新增" -> Color(0xFFE3F2FD) to Color(0xFF1976D2)

        "优化" -> Color(0xFFE8F5E9) to Color(0xFF388E3C)

        "修复" -> Color(0xFFFFF3E0) to Color(0xFFF57C00)

        "删除" -> Color(0xFFFFEBEE) to Color(0xFFD32F2F)

        else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant

    }

    Box(

        modifier = Modifier

            .background(color = bgColor, shape = RoundedCornerShape(6.dp))

            .padding(horizontal = 8.dp, vertical = 2.dp)

    ) {

        Text(

            text = tag,

            color = textColor,

            fontSize = 12.sp,

            fontWeight = FontWeight.Medium

        )

    }

}



internal enum class UpdateDownloadState {

    Idle,

    Downloading,

    Success,

    Failed

}






/**
 * 分组小标题（miuix [SmallTitle]），与「设置-音频」「手持弹幕」两页逐像素对齐。
 *
 * ── 为什么以前老是调好几次才对（2026-12-12 用户直接问了这个问题）──
 *
 * 对齐基准其实只有一个，而且是确定的：
 *   · 文字左缘距**屏幕** 28dp（[SmallTitle] 自带 insideMargin 左右各 28dp，反编译
 *     `SmallTitleDefaults.InsideMargin` 确认过是 `PaddingValues(28dp, 8dp)`）；
 *   · 卡片左缘距**屏幕** 16dp；
 *   · 于是标题比卡片多缩进 12dp —— 这就是用户眼里「对」的样子。
 *
 * 但「怎么凑出这 28dp」取决于**调用方容器的横向 padding**，各页不同：
 *   · 设置主页：LazyColumn contentPadding 左右 16dp、卡片 0 → 标题要 offset(-16) 才回到 0；
 *   · 设置-音频 / 手持弹幕：容器 0、卡片自己 16dp → 净效果 0（`padding(16)+offset(-16)`）；
 *   · 同步设备页 / 问题反馈页：容器 0、卡片自己 16dp → 也该是 0。
 *
 * 以前这个函数把 `offset(-16)` **写死**了，等于假设调用方容器一定是 16dp。
 * 同步设备页容器是 0，于是标题被推到 -16+28=12dp 起，比卡片(16dp)还靠左 4dp，
 * 看着就是"歪了"。每次换一页就得重新试 offset —— 这才是反复调不对的根因：
 * **把「相对容器的修正量」写死成常量，而它是随容器变化的。**
 *
 * 现在改成显式传参：[containerPadding] 是调用方容器（LazyColumn contentPadding /
 * 外层 padding）已经给掉的横向值，函数自己算出该补多少，不再靠猜。
 * 默认 16dp 保持设置主页既有行为不变。
 *
 * @param containerPadding 调用方容器已经施加的横向 padding（左右同值）。卡片若是自己
 *   带 16dp 而容器为 0，传 0.dp。
 */
@Composable

internal fun SectionHeader(
    text: String,
    containerPadding: androidx.compose.ui.unit.Dp = 16.dp,
) {

    // 目标：文字左缘距屏幕 28dp。SmallTitle 自带 28dp，所以本函数需要施加的净位移
    // = 28 − containerPadding − 28 = −containerPadding。
    // 用 offset 而不是 padding：offset 不参与布局测量，不会把卡片挤窄。
    SmallTitle(

        text = text,

        modifier = Modifier.offset(x = (-containerPadding))

    )

}



@Composable

internal fun SettingsIcon(

    icon: ImageVector,

    backgroundColor: Color,

    contentDescription: String? = null

) {

    Box(

        modifier = Modifier

            .padding(end = 16.dp)

            .size(24.dp)

            .clip(RoundedCornerShape(7.dp))

            .background(backgroundColor.copy(alpha = 0.15f)),

        contentAlignment = Alignment.Center

    ) {

        Icon(

            modifier = Modifier.size(16.dp),

            imageVector = icon,

            contentDescription = contentDescription,

            tint = backgroundColor

        )

    }

}



@Composable

fun SettingsGroupCard(

    modifier: Modifier = Modifier,

    content: @Composable ColumnScope.() -> Unit

) {

    top.yukonga.miuix.kmp.basic.Card(

        modifier = modifier,

        cornerRadius = 20.dp,

        insideMargin = PaddingValues(0.dp)

    ) {

        Column(modifier = Modifier.fillMaxWidth()) {

            content()

        }

    }

}



@Composable

internal fun SettingsRow(

    title: String,

    subtitle: String?,

    leadingIcon: ImageVector,

    trailing: @Composable () -> Unit,

    onClick: (() -> Unit)?

) {

    val backgroundColor = remember(title) {

        val colors = listOf(

            Color(0xFFEC5D5D), // Red

            Color(0xFF5D9CEC), // Blue

            Color(0xFFA0D468), // Green

            Color(0xFFFFCE54), // Yellow

            Color(0xFFAC92EC), // Purple

            Color(0xFF4FC1E9), // Light Blue

            Color(0xFFFC6E51), // Orange

            Color(0xFF48CFAD)  // Teal

        )

        colors[kotlin.math.abs(title.hashCode()) % colors.size]

    }



    Row(

        modifier = Modifier

            .fillMaxWidth()

            .clickable(enabled = onClick != null) { onClick?.invoke() }

            .padding(horizontal = 16.dp, vertical = 14.dp),

        verticalAlignment = Alignment.CenterVertically

    ) {

        Box(

            modifier = Modifier

                .size(36.dp)

                .background(backgroundColor, CircleShape),

            contentAlignment = Alignment.Center

        ) {

            Icon(

                imageVector = leadingIcon,

                contentDescription = null,

                tint = Color.White,

                modifier = Modifier.size(20.dp)

            )

        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {

            Text(

                text = title,

                fontWeight = FontWeight.SemiBold,

                color = MaterialTheme.colorScheme.onSurface,

                fontSize = 17.sp,

                maxLines = 1,

                overflow = TextOverflow.Ellipsis

            )

            if (!subtitle.isNullOrBlank()) {

                Spacer(modifier = Modifier.height(2.dp))

                Text(

                    text = subtitle,

                    color = MaterialTheme.colorScheme.onSurfaceVariant,

                    fontSize = 14.sp,

                    lineHeight = 20.sp

                )

            }

        }

        // 右侧控件与左侧标题块之间留固定间距（2026-11-15 用户口径：所有列表向「设置-音频」看齐，
        // 标题/副标题与右侧按钮/开关/内容的间距要一致）。与 miuix preference 的 endActions 间距同值。
        Spacer(modifier = Modifier.width(12.dp))

        trailing()

    }

}



@Composable

internal fun SettingsAvatarRow(

    title: String,

    subtitle: String?,

    avatarUrl: String,

    trailing: @Composable () -> Unit,

    onClick: (() -> Unit)?

) {

    val context = LocalContext.current

    val request = remember(avatarUrl) {

        ImageRequest.Builder(context)

            .data(avatarUrl)

            .crossfade(true)

            .build()

    }



    Row(

        modifier = Modifier

            .fillMaxWidth()

            .clickable(enabled = onClick != null) { onClick?.invoke() }

            .padding(horizontal = 16.dp, vertical = 14.dp),

        verticalAlignment = Alignment.CenterVertically

    ) {

        Box(

            modifier = Modifier

                .size(36.dp)

                .clip(CircleShape)

                .background(MiuixTheme.colorScheme.surfaceContainer),

            contentAlignment = Alignment.Center

        ) {

            AsyncImage(

                model = request,

                contentDescription = null,

                contentScale = ContentScale.Crop,

                modifier = Modifier.fillMaxSize()

            )

        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {

            Text(

                text = title,

                fontWeight = FontWeight.SemiBold,

                color = MaterialTheme.colorScheme.onSurface,

                fontSize = 17.sp,

                maxLines = 1,

                overflow = TextOverflow.Ellipsis

            )

            if (!subtitle.isNullOrBlank()) {

                Spacer(modifier = Modifier.height(2.dp))

                Text(

                    text = subtitle,

                    color = MaterialTheme.colorScheme.onSurfaceVariant,

                    fontSize = 14.sp,

                    lineHeight = 20.sp

                )

            }

        }

        // 右侧控件与左侧标题块之间留固定间距（2026-11-15 用户口径：所有列表向「设置-音频」看齐，
        // 标题/副标题与右侧按钮/开关/内容的间距要一致）。与 miuix preference 的 endActions 间距同值。
        Spacer(modifier = Modifier.width(12.dp))

        trailing()

    }

}



@Composable

internal fun WebDavBackupRow(

    icon: ImageVector,

    title: String,

    trailingText: String? = null,

    trailing: (@Composable () -> Unit)? = null,

    showChevron: Boolean,

    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,

    onClick: (() -> Unit)?

) {

    Row(

        modifier = Modifier

            .fillMaxWidth()

            .clickable(enabled = onClick != null) { onClick?.invoke() }

            .padding(horizontal = 18.dp, vertical = 18.dp),

        verticalAlignment = Alignment.CenterVertically

    ) {

        Icon(

            imageVector = icon,

            contentDescription = null,

            tint = iconTint,

            modifier = Modifier.size(28.dp)

        )

        Spacer(modifier = Modifier.width(14.dp))

        Text(

            text = title,

            fontSize = 18.sp,

            fontWeight = FontWeight.SemiBold,

            color = MaterialTheme.colorScheme.onBackground,

            modifier = Modifier.weight(1f),

            maxLines = 1,

            overflow = TextOverflow.Ellipsis

        )

        if (trailing != null) {

            // 同 SettingsRow：右侧内容前固定 12dp，与「设置-音频」口径一致
            Spacer(modifier = Modifier.width(12.dp))

            trailing()

        } else if (!trailingText.isNullOrBlank()) {

            Text(

                text = trailingText,

                fontSize = 16.sp,

                color = MaterialTheme.colorScheme.onSurfaceVariant,

                maxLines = 1,

                overflow = TextOverflow.Ellipsis,

                modifier = Modifier.padding(start = 12.dp)

            )

        }

        if (showChevron) {

            Spacer(modifier = Modifier.width(10.dp))

            Icon(

                imageVector = MgaideIcons.ChevronForward,

                contentDescription = null,

                tint = MaterialTheme.colorScheme.onSurfaceVariant

            )

        }

    }

}




@Composable

fun SettingsRowWithSwitch(

    title: String,

    subtitle: String?,

    leadingIcon: ImageVector? = null,

    checked: Boolean,

    onCheckedChange: (Boolean) -> Unit

) {

    val backgroundColor = remember(title) {

        val colors = listOf(

            Color(0xFFEC5D5D), // Red

            Color(0xFF5D9CEC), // Blue

            Color(0xFFA0D468), // Green

            Color(0xFFFFCE54), // Yellow

            Color(0xFFAC92EC), // Purple

            Color(0xFF4FC1E9), // Light Blue

            Color(0xFFFC6E51), // Orange

            Color(0xFF48CFAD)  // Teal

        )

        colors[kotlin.math.abs(title.hashCode()) % colors.size]

    }



    val haptic = LocalHapticFeedback.current

    Row(

        modifier = Modifier

            .fillMaxWidth()

            .clickable {

                haptic.performHapticFeedback(HapticFeedbackType.Confirm)

                onCheckedChange(!checked)

            }

            .padding(horizontal = 16.dp, vertical = 14.dp),

        verticalAlignment = Alignment.CenterVertically

    ) {

        if (leadingIcon != null) {

            Box(

                modifier = Modifier

                    .size(36.dp)

                    .background(backgroundColor, CircleShape),

                contentAlignment = Alignment.Center

            ) {

                Icon(

                    imageVector = leadingIcon,

                    contentDescription = null,

                    tint = Color.White,

                    modifier = Modifier.size(20.dp)

                )

            }

            Spacer(modifier = Modifier.width(16.dp))

        }

        Column(modifier = Modifier.weight(1f)) {

            Text(

                text = title,

                fontWeight = FontWeight.SemiBold,

                color = MaterialTheme.colorScheme.onSurface,

                fontSize = 17.sp,

                maxLines = 1,

                overflow = TextOverflow.Ellipsis

            )

            if (!subtitle.isNullOrBlank()) {

                Spacer(modifier = Modifier.height(2.dp))

                Text(

                    text = subtitle,

                    color = MaterialTheme.colorScheme.onSurfaceVariant,

                    fontSize = 14.sp,

                    lineHeight = 20.sp

                )

            }

        }

        // 开关前固定 12dp（原来是 Column(weight(1f)) 直接贴，标题长一点就顶到开关上）
        Spacer(modifier = Modifier.width(12.dp))

        Switch(

            checked = checked,

            onCheckedChange = onCheckedChange

        )

    }

}




@Composable

internal fun SettingsToolStyleRow(

    icon: ImageVector,

    title: String,

    subtitle: String?,

    trailing: (@Composable () -> Unit)?,

    showChevron: Boolean,

    onClick: (() -> Unit)?

) {

    Row(

        modifier = Modifier

            .fillMaxWidth()

            .clickable(enabled = onClick != null) { onClick?.invoke() }

            .padding(horizontal = 16.dp, vertical = 14.dp),

        verticalAlignment = Alignment.CenterVertically

    ) {

        Box(

            modifier = Modifier.size(28.dp),

            contentAlignment = Alignment.Center

        ) {

            Icon(

                imageVector = icon,

                contentDescription = null,

                tint = MaterialTheme.colorScheme.onSurfaceVariant,

                modifier = Modifier.size(22.dp)

            )

        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {

            Text(

                text = title,

                color = MaterialTheme.colorScheme.onBackground,

                fontSize = 16.sp,

                fontWeight = FontWeight.Bold,

                maxLines = 1,

                overflow = TextOverflow.Ellipsis

            )

            if (!subtitle.isNullOrBlank()) {

                // 副标题间距统一为 2dp（原来这一支是 4dp，与同文件的 SettingsRow 不一致）
                Spacer(modifier = Modifier.height(2.dp))

                Text(

                    text = subtitle,

                    color = MaterialTheme.colorScheme.onSurfaceVariant,

                    fontSize = 13.sp,

                    lineHeight = 20.sp,

                    maxLines = 1,

                    overflow = TextOverflow.Ellipsis

                )

            }

        }

        if (trailing != null) {

            // 同 SettingsRow：右侧内容前固定 12dp
            Spacer(modifier = Modifier.width(12.dp))

            trailing()

        }

        if (showChevron) {

            Spacer(modifier = Modifier.width(10.dp))

            Icon(

                imageVector = MgaideIcons.ChevronForward,

                contentDescription = null,

                tint = MaterialTheme.colorScheme.onSurfaceVariant

            )

        }

    }

}




internal data class OpenSourceLibrary(

    val name: String,

    val author: String,

    val license: String,

    /** GitHub 仓库地址（非空则整行可点开）；空则该行不可点 */
    val url: String = ""

)



@Composable

fun OpenSourceLicensesScreen(onBack: () -> Unit) {

    val context = LocalContext.current

    // 依赖清单与 app/build.gradle.kts 一一对应（2026-10-27 按当前依赖重排并补全）：
    // 增删依赖时这张表要跟着改，别只加不删。
    // 2026-11-06 换血：行只留「项目名 + 协议名」（用途/作者不再显示）、整行可点开
    // GitHub 仓库、液态玻璃（Backdrop/Shapes）提到第一项。
    val dependencies = remember {

        listOf(

            OpenSourceLibrary("Backdrop / Shapes", "kyant", "Apache-2.0", url = "https://github.com/kyant/Backdrop"),

            OpenSourceLibrary("Kotlin", "JetBrains", "Apache-2.0", url = "https://github.com/JetBrains/kotlin"),

            OpenSourceLibrary("Kotlin Coroutines / Serialization", "JetBrains", "Apache-2.0", url = "https://github.com/Kotlin/kotlinx.coroutines"),

            OpenSourceLibrary("AndroidX / Jetpack", "Google", "Apache-2.0", url = "https://github.com/androidx/androidx"),

            OpenSourceLibrary("Jetpack Compose", "Google", "Apache-2.0", url = "https://github.com/androidx/androidx"),

            OpenSourceLibrary("Material Components for Android", "Google", "Apache-2.0", url = "https://github.com/material-components/material-components-android"),

            OpenSourceLibrary("Media3 (ExoPlayer)", "Google", "Apache-2.0", url = "https://github.com/androidx/media"),

            OpenSourceLibrary("compose-miuix", "MIUIX Team (yukonga)", "Apache-2.0", url = "https://github.com/miuix-kotlin/miuix"),

            OpenSourceLibrary("Reorderable", "Calvin Liang", "Apache-2.0", url = "https://github.com/Calvin-LL/Reorderable"),

            OpenSourceLibrary("Retrofit", "Square", "Apache-2.0", url = "https://github.com/square/retrofit"),

            OpenSourceLibrary("OkHttp", "Square", "Apache-2.0", url = "https://github.com/square/okhttp"),

            OpenSourceLibrary("Gson", "Google", "Apache-2.0", url = "https://github.com/google/gson"),

            OpenSourceLibrary("Coil", "coil-kt", "Apache-2.0", url = "https://github.com/coil-kt/coil"),

            OpenSourceLibrary("NanoHTTPD", "Nanno", "BSD-3-Clause", url = "https://github.com/NanoHttpd/nanohttpd"),

            OpenSourceLibrary("ML Kit Barcode Scanning", "Google", "Apache-2.0", url = "https://github.com/googlesamples/mlkit"),

            OpenSourceLibrary("ZXing Core", "ZXing Team", "Apache-2.0", url = "https://github.com/zxing/zxing")

        )

    }

    // 视觉参考（2026-11-06 改名，原"参考与移植的开源项目"）：它们不是直接依赖，是本应用
    // 部分界面的交互、动效与视觉写法参考甚至移植了其公开源码。行只留项目名。
    // ⚠️ Melox 是 GPL-3.0、Nexio 课程表是 AGPL-3.0：以后再整段搬它们的实现，务必先评估协议。
    val referenceProjects = remember {

        listOf(

            OpenSourceLibrary("Melox", "Inefy-03", "GPL-3.0", url = "https://github.com/Inefy-03/Melox"),

            OpenSourceLibrary("Nexio 课程表 (NexioSchedule)", "HaoZai000", "AGPL-3.0", url = "https://github.com/HaoZai000/NexioSchedule"),


        )

    }



    SettingsSecondaryPage(

        title = tr("参考列表", ja = "ライセンス", en = "Licenses", hk = "參考列表"),

        onBack = onBack

    ) {

        // 分组小标题对齐设置-音频页（SmallTitle + padding(start=16).offset(x=-16)，
        // 卡片 horizontal 16dp 同款）；列表以外的文案已删（2026-11-06 用户口径）
        item {

            SmallTitle(text = tr("第三方依赖", ja = "第三者ライブラリ", en = "Third-party libraries", hk = "第三方依賴"), modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp))

        }

        item {

            Card(

                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),

                cornerRadius = 20.dp,

                modifier = Modifier

                    .fillMaxWidth()

                    .padding(horizontal = 16.dp),

                insideMargin = PaddingValues(0.dp)

            ) {

                Column(modifier = Modifier.fillMaxWidth()) {

                    dependencies.forEach { lib ->

                        // 设置-音频页同款 ArrowPreference 行（2026-11-06 用户口径：直接用
                        // 设置-音频页的列表去做）：整行点击开 GitHub 仓库
                        ArrowPreference(

                            title = lib.name,

                            summary = lib.license,

                            onClick = { openLibUrl(context, lib) }

                        )

                    }

                }

            }

        }

        item { Spacer(modifier = Modifier.height(18.dp)) }

        item {

            SmallTitle(text = tr("视觉参考", ja = "ビジュアル参考", en = "Visual references", hk = "視覺參考"), modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp))

        }

        item {

            Card(

                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),

                cornerRadius = 20.dp,

                modifier = Modifier

                    .fillMaxWidth()

                    .padding(horizontal = 16.dp),

                insideMargin = PaddingValues(0.dp)

            ) {

                Column(modifier = Modifier.fillMaxWidth()) {

                    referenceProjects.forEach { lib ->

                        // 视觉参考区只留项目名（用途/协议不再显示）
                        ArrowPreference(

                            title = lib.name,

                            onClick = { openLibUrl(context, lib) }

                        )

                    }

                }

            }

        }

    }

}

/** 参考列表行点击：整行跳 GitHub 仓库（无浏览器/地址为空时静默） */
private fun openLibUrl(context: android.content.Context, lib: OpenSourceLibrary) {

    if (lib.url.isBlank()) return

    runCatching {

        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(lib.url)))

    }

}




@OptIn(ExperimentalFoundationApi::class)

@Composable

internal fun SettingsSecondaryPage(

    title: String,

    onBack: () -> Unit,

    bottomBarContent: (@Composable () -> Unit)? = null,

    bottomContentPadding: androidx.compose.ui.unit.Dp? = null,

    topBarTrailingContent: (@Composable androidx.compose.foundation.layout.RowScope.() -> Unit)? = null,

    fixedHeaderContent: (@Composable () -> Unit)? = null,

    floatingBottomContent: (@Composable androidx.compose.foundation.layout.BoxScope.(top.yukonga.miuix.kmp.blur.LayerBackdrop?, top.yukonga.miuix.kmp.blur.BlurColors?) -> Unit)? = null,

    showTitleAlways: Boolean = false,

    showLargeTitle: Boolean = true,

    hideBackButton: Boolean = false,

    content: LazyListScope.() -> Unit

) {

    MgListPage(

        title = title,

        onBack = onBack,

        hideBackButton = hideBackButton,

        showLargeTitle = showLargeTitle,

        enableBlur = LocalAdvancedMaterialEnabled.current,

        actions = topBarTrailingContent,

        bottomBarContent = bottomBarContent,

        fixedHeaderContent = fixedHeaderContent,

        floatingBottomContent = floatingBottomContent,

        bottomContentPadding = bottomContentPadding,

        content = content

    )

}




internal data class ThemeOption(val title: String, val style: AppThemeStyle)



@OptIn(ExperimentalMaterial3Api::class)

@Composable

internal fun SettingsActionSheet(

    title: String,

    leftIcon: ImageVector,

    onDismissRequest: () -> Unit,

    onLeftClick: () -> Unit,

    content: @Composable ColumnScope.() -> Unit

) {

    TemplateActionSheet(

        title = title,

        leftIcon = leftIcon,

        rightIcon = Icons.Rounded.Close,

        onDismissRequest = onDismissRequest,

        onLeftClick = onLeftClick,

        onRightClick = onDismissRequest,

        showRightButton = false

    ) {

        content()

    }

}



@Composable

internal fun <T> SettingsSheetList(

    items: List<T>,

    selectedKey: Any?,

    itemContent: @Composable (item: T, selected: Boolean) -> Unit

) {

    val screenHeight = LocalConfiguration.current.screenHeightDp.dp

    val maxHeight = minOf(420.dp, screenHeight * 0.55f)

    val listState = rememberLazyListState()

    val topStrength by remember(listState) { derivedStateOf { if (listState.canScrollBackward) 1f else 0f } }

    val bottomStrength by remember(listState) { derivedStateOf { if (listState.canScrollForward) 1f else 0f } }



    Box(

        modifier = Modifier

            .fillMaxWidth()

            .heightIn(min = 220.dp, max = maxHeight)

            .padding(top = 8.dp)

    ) {

        LazyColumn(

            state = listState,

            modifier = Modifier.fillMaxSize(),

            contentPadding = PaddingValues(top = 0.dp, bottom = 24.dp)

        ) {

            items(items = items) { item ->

                itemContent(item, item == selectedKey)

            }

        }



        TopFadeOverlay(modifier = Modifier.align(Alignment.TopCenter), strength = topStrength)

        BottomFadeOverlay(modifier = Modifier.align(Alignment.BottomCenter), strength = bottomStrength)

    }

}



@Composable

internal fun TopFadeOverlay(

    modifier: Modifier = Modifier,

    height: androidx.compose.ui.unit.Dp = 52.dp,

    strength: Float = 1f

) {

    val alpha by animateFloatAsState(

        targetValue = strength.coerceIn(0f, 1f),

        animationSpec = tween(durationMillis = 420, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),

        label = "topFadeAlpha"

    )



    Box(

        modifier = modifier

            .fillMaxWidth()

            .height(height)

            .alpha(alpha)

            .background(

                brush = Brush.verticalGradient(

                    colorStops = arrayOf(

                        0f to MaterialTheme.colorScheme.background,

                        0.3f to MaterialTheme.colorScheme.background.copy(alpha = 0.65f),

                        0.65f to MaterialTheme.colorScheme.background.copy(alpha = 0.25f),

                        1f to MaterialTheme.colorScheme.background.copy(alpha = 0f)

                    )

                )

            )

    )

}



@Composable
internal fun NavPreferenceDropdownRow(
    modifier: Modifier = Modifier,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    // 地图应用名是品牌名不翻译；说明文案走 tr
    val items = listOf(
        Triple(0, tr("不选择", ja = "選択しない", en = "None", hk = "不選擇"), tr("每次手动选择地图应用", ja = "毎回手動で地図アプリを選択します", en = "Pick a map app each time", hk = "每次手動選擇地圖應用")),
        Triple(1, "高德地图", tr("跳转到高德进行地点搜索", ja = "高德マップで地点検索します", en = "Opens Amap to search places", hk = "跳轉到高德進行地點搜索")),
        Triple(2, "百度地图", tr("跳转到百度进行地点搜索", ja = "百度マップで地点検索します", en = "Opens Baidu Maps to search places", hk = "跳轉到百度進行地點搜索"))
    )

    val currentIndex = selectedIndex.coerceIn(0, items.lastIndex)

    // 2026-11-25 全局查漏补缺（用户「优化像厦门设置页-地图选择 这种下拉菜单为新控件，
    // 我看好像只有设置-音频页换了，其它页面没换，你全局查漏补缺一下」）：
    // 旧实现是 BasicComponent 触发行 + Overlay/BackDismiss 两套 CascadingListPopup
    // （按预测性返回分叉、列表弹窗无玻璃材质），换成与「设置-音频」同一个 miuix 新控件
    // GlassDropdownPreference。选中项若对应地图 App 未安装，仍按老口径弹 Toast 提示且不落设置。
    MgGlassDropdownPreference(
        title = tr("地图选择", ja = "地図アプリの選択", en = "Default map app", hk = "地圖選擇"),
        summary = items[currentIndex].third,
        items = items.map { it.second },
        selectedIndex = currentIndex,
        onSelectedIndexChange = { picked ->
            val (index, label, _) = items[picked.coerceIn(0, items.lastIndex)]
            val installed = when (index) {
                1 -> isMapAppInstalled(context, MapAppKind.Amap)
                2 -> isMapAppInstalled(context, MapAppKind.Baidu)
                else -> true
            }
            if (installed) {
                haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                onSelect(index)
            } else {
                Toast.makeText(
                    context,
                    L10n("未安装%s", ja = "%sが未インストールです", en = "%s is not installed", hk = "未安裝%s")
                        .pick(AppLanguage.resolved).format(label),
                    Toast.LENGTH_SHORT
                ).show()
            }
        },
        backdrop = LocalSecondaryPageBackdrop.current,
        modifier = modifier,
    )
}
