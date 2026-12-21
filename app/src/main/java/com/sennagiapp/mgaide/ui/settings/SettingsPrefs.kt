package com.sennagiapp.mgaide.ui.settings


import com.sennagiapp.mgaide.data.playback.setPlaybackSpeedPref
import com.sennagiapp.mgaide.data.playback.setSeekBarMode
import com.sennagiapp.mgaide.data.playback.SeekBarMode
import com.sennagiapp.mgaide.data.playback.KeySeekBarMode
import com.sennagiapp.mgaide.data.playback.KeyPlaybackSpeed
import com.sennagiapp.mgaide.data.playback.getPlaybackSpeed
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

import com.sennagiapp.mgaide.ui.player.LocalPlayerSkin

import com.sennagiapp.mgaide.ui.player.PlayerSkin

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



private const val KeyListeningStatsEnabled = "listening_stats_enabled"

private const val KeyYhDeepNightFmEnabled = "yh_deep_night_fm_enabled"

private const val KeyHideToolsPageEnabled = "hide_tools_page_enabled"

private const val KeyKaraokeLyricsEnabled = "karaoke_lyrics_enabled"
private const val KeyLyricsBlurEnabled = "lyrics_blur_enabled"
private const val KeyLyricsTranslationEnabled = "lyrics_translation_enabled"
private const val KeyLyricFontScale = "lyric_font_scale"
private const val KeyLyricFontWeight = "lyric_font_weight"
private const val KeyLyricsCenterAligned = "lyrics_center_aligned"
// 逐字歌词的辉光泛光（外观弹窗「辉光歌词」，默认开；关闭后逐字路径不画泛光层）
private const val KeyGlowLyricsEnabled = "glow_lyrics_enabled"
// 歌曲标题跑马灯（外观弹窗「禁止歌曲标题滚动」，默认关；开启后溢出标题静态截断不滚动）
private const val KeySongTitleMarqueeDisabled = "song_title_marquee_disabled"
// 播放界面演示模式（外观弹窗「演示模式」，默认关；开启后播放界面定格在曲库
// 「室内系的TrackMaker」2:55 且不播放）。**不按皮肤记忆** —— 它是跨皮肤的预览开关，
// 换皮肤预览另一套样式时应当继续保持演示态，而不是跟着皮肤各记一份。
private const val KeyPlaybackDemoEnabled = "playback_demo_enabled"

// 设备类型标记（2026-11-06 用户需求："启动时记录设备类型，小屏、大屏。被标记小屏的
// 默认参数不变，大屏的需要播放界面的默认为40"）：MainActivity onCreate 写一次，
// 消费端读标记；标记缺失时按当前配置现算兜底
private const val KeyDeviceType = "device_type"
const val DEVICE_TYPE_LARGE = "large"

fun recordDeviceType(context: Context) {
    val large = context.resources.configuration.smallestScreenWidthDp >= 600
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putString(KeyDeviceType, if (large) DEVICE_TYPE_LARGE else "small")
        .apply()
}

fun isLargeScreenDevice(context: Context): Boolean {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .getString(KeyDeviceType, null)
        ?.let { return it == DEVICE_TYPE_LARGE }
    return context.resources.configuration.smallestScreenWidthDp >= 600
}

/**
 * 播放界面主歌词默认字号基准（sp）：小屏维持 28 + 6*fontT（手机 28 → 平板对角 34 连续插值），
 * 被标记大屏的设备固定 40 —— "播放界面的默认为40"。外观弹窗「歌词字号」滑条上标默认档的
 * keyPoints 圆点仍在 scale 1f（即默认档），大屏上该档显示值即 40（"默认点位圆球也要变成40"）。
 */
fun lyricMainBaseSp(fontT: Float, largeScreen: Boolean): Float =
    if (largeScreen) 40f else 28f + 6f * fontT

/**
 * 歌词字号缩放范围（Melox MIN/MAX_LYRIC_FONT_SCALE 口径：连续可调、不设档位数组；
 * 1f = 标准，作用于主歌词与译文，基准随屏幕对角线插值）。
 */
const val LYRIC_FONT_SCALE_MIN = 0.6666667f
const val LYRIC_FONT_SCALE_MAX = 2f

/**
 * 歌词字重档位（Melox lyricFontWeight 口径：100–900、步进 100 共 9 档，拖动条调节；
 * 默认 400 = Melox DEFAULT_LYRIC_FONT_WEIGHT，2026-10-30 用户要求初始值也对齐）。
 */
val LYRIC_FONT_WEIGHT_VALUES = listOf(100, 200, 300, 400, 500, 600, 700, 800, 900)

/** 歌词字重范围与步进（Melox MIN/MAX_LYRIC_FONT_WEIGHT、LYRICS_FONT_WEIGHT_STEP 口径） */
const val LYRIC_FONT_WEIGHT_MIN = 100
const val LYRIC_FONT_WEIGHT_MAX = 900
const val LYRIC_FONT_WEIGHT_STEP = 100

/** 与 Melox setLyricFontScale 同口径：字号缩放只做范围钳制（连续值，不落档） */
fun normalizeLyricFontScale(scale: Float): Float =
    scale.coerceIn(LYRIC_FONT_SCALE_MIN, LYRIC_FONT_SCALE_MAX)

/** 与 Melox normalizeLyricFontWeight 同公式：钳制 100–900 后四舍五入到最近的 100 步进 */
fun normalizeLyricFontWeight(weight: Int): Int =
    ((weight.coerceIn(LYRIC_FONT_WEIGHT_MIN, LYRIC_FONT_WEIGHT_MAX) + LYRIC_FONT_WEIGHT_STEP / 2) /
        LYRIC_FONT_WEIGHT_STEP) * LYRIC_FONT_WEIGHT_STEP

private const val KeyFlowingBackgroundEnabled = "flowing_background_enabled"

private const val KeyCarLyricsEnabled = "car_lyrics_enabled"

private const val KeyFloatingLyricsEnabled = "floating_lyrics_enabled"

private const val KeyKeepScreenOnEnabled = "keep_screen_on_enabled"
private const val KeyPlaybackPauseFade = "playback_pause_fade"

/**
 * 播放暂停淡入淡出开关的后台读取/监听（2026-10-30）：
 * 淡入淡出下沉到 PlaybackService 常驻生效，服务端用这组 API 读开关并跟随变化，
 * 偏好文件名/key 细节收在本文件内部（文件名本身见 PrefsFiles.Settings）。
 */
object PlaybackPauseFadePref {
    // 默认 true（2026-12-06 用户「虽然是默认打开，但用户第一次安装的话这个功能只是被
    // 打开了，但没生效」）：此前 UI 侧状态默认 true、服务端 read() 默认 false ——
    // 首装时开关显示已开、服务端淡入淡出却没启用。两端统一 true（已显式关过的用户
    // 写过 false，不受默认值影响）。
    fun read(context: Context): Boolean =
        context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
            .getBoolean(KeyPlaybackPauseFade, true)

    /** 注册变更监听，返回反注册函数（服务销毁时调用） */
    fun registerListener(context: Context, onChange: (Boolean) -> Unit): () -> Unit {
        val prefs = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == KeyPlaybackPauseFade) onChange(p.getBoolean(KeyPlaybackPauseFade, true))
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        return { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
}

private const val KeyAllowConcurrentPlayback = "allow_concurrent_playback"

/**
 * 「允许同时播放」开关的后台读取/监听（2026-10-30 用户口径："新增一个播放功能，允许同时播放，
 * 默认关闭，关闭时其它应用播放时自动停止本应用播放"）：
 *
 * - **关闭（默认）**：ExoPlayer 托管音频焦点（handleAudioFocus=true）。其它播放器/来电/导航
 *   抢占焦点时自动暂停本应用；长时间失焦（其它播放器抢占）暂停且不自动恢复。
 * - **开启**：handleAudioFocus=false，既不申请焦点也不响应焦点丢失 —— 与其它应用同时出声，
 *   来电等瞬时抢占也不再自动暂停（代价，已在设置项摘要里说明）。
 *
 * 服务端启动时读一次 + 注册监听实时跟随（切换开关后正在播放的会话立即生效，
 * 不用重启服务）。
 */
object AllowConcurrentPlaybackPref {
    fun read(context: Context): Boolean =
        context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
            .getBoolean(KeyAllowConcurrentPlayback, false)

    fun registerListener(context: Context, onChange: (Boolean) -> Unit): () -> Unit {
        val prefs = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == KeyAllowConcurrentPlayback) onChange(p.getBoolean(KeyAllowConcurrentPlayback, false))
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        return { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
}

private const val KeyPlaybackStyle = "playback_style"

/** 播放界面样式（编辑态「背景」弹窗 / 设置-音频-流光背景开关选择） */
enum class PlaybackStyle {
    /** 默认：模糊封面 + 取色渐变底 */
    DEFAULT,

    /** 取色流光：MGAide 自研 AGSL 四色团（色团从封面取色，深色档深浅相间） */
    FLOWING,

    /**
     * 彩色流光（2026-10-30 用户口径「新增第三项彩色流光，抄 Melox 的流光效果，直接照搬」）：
     * 移植 Melox 的 DynamicFlow —— 封面按 2.5 倍饱和度化作三层旋转/漂移图层，叠 wash 色、
     * mesh 扭曲 + 高斯模糊，30fps 输出；观感比取色流光更「彩色、更大块地流动」。
     * 渲染见 ui/components/bg/DynamicFlowBackground.kt。
     */
    COLOR_FLOW;

    companion object {
        /** 容错解析：未知/旧值一律回落到 [DEFAULT]（旧版本存的是 DEFAULT/FLOWING 名称）。 */
        fun fromName(name: String?): PlaybackStyle =
            entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

private const val KeyArtworkSwitchStyle = "artwork_switch_style"

/**
 * 播放界面切歌时封面的切换动画样式（编辑态-外观，2026-11-18）。
 * - 渐变（GRADIENT）：ArtworkCrossfade 淡入淡出；
 * - 翻转（FLIP）：ArtworkFlip 沿 Y 轴翻 180°。
 *
 * 立体（STEREO）样式已按用户要求删除；旧数据里存过的 "STEREO" 由 [fromName] 回落 FLIP。
 */
enum class ArtworkSwitchStyle(val label: String) {
    GRADIENT("渐变"),
    FLIP("翻转");

    companion object {
        fun fromName(name: String?): ArtworkSwitchStyle =
            entries.firstOrNull { it.name == name } ?: FLIP
    }
}



data class AudioSettingsState(

    val listeningStatsEnabled: Boolean,

    val yhFmEnabled: Boolean,

    val karaokeLyricsEnabled: Boolean,

    val lyricsBlurEnabled: Boolean,

    val lyricsTranslationEnabled: Boolean,

    val flowingBackgroundEnabled: Boolean,

    val carLyricsEnabled: Boolean,

    val floatingLyricsEnabled: Boolean,

    val keepScreenOnEnabled: Boolean,
    val playbackPauseFade: Boolean,
    /** 允许同时播放（默认关）：关=其它应用播放时自动停止本应用播放；开=不理会音频焦点、与其它应用同时出声 */
    val allowConcurrentPlayback: Boolean,

    val seekBarMode: SeekBarMode,

    val playbackStyle: PlaybackStyle,

)



@Composable

fun rememberAudioSettingsState(): androidx.compose.runtime.MutableState<AudioSettingsState> {

    val context = LocalContext.current

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs) {

        mutableStateOf(

            AudioSettingsState(

                listeningStatsEnabled = prefs.getBoolean(KeyListeningStatsEnabled, true),

                yhFmEnabled = prefs.getBoolean(KeyYhDeepNightFmEnabled, false),

                karaokeLyricsEnabled = prefs.getBoolean(KeyKaraokeLyricsEnabled, true),
                lyricsBlurEnabled = prefs.getBoolean(KeyLyricsBlurEnabled, true),
                lyricsTranslationEnabled = prefs.getBoolean(KeyLyricsTranslationEnabled, true),

                flowingBackgroundEnabled = prefs.getBoolean(KeyFlowingBackgroundEnabled, false),

                carLyricsEnabled = prefs.getBoolean(KeyCarLyricsEnabled, true),

                floatingLyricsEnabled = prefs.getBoolean(KeyFloatingLyricsEnabled, false),

                keepScreenOnEnabled = prefs.getBoolean(KeyKeepScreenOnEnabled, false),
            playbackPauseFade = prefs.getBoolean(KeyPlaybackPauseFade, true),
            allowConcurrentPlayback = prefs.getBoolean(KeyAllowConcurrentPlayback, false),

                // 2026-10-30：默认改**点按式**（用户指示）。没写过的存量安装自然落到新默认，
                // 显式选过相对位移式的用户 SharedPreferences 里有值，不受影响，无需迁移。
                seekBarMode = when (prefs.getString(KeySeekBarMode, SeekBarMode.TAP.name) ?: SeekBarMode.TAP.name) {
                    SeekBarMode.RELATIVE_DRAG.name -> SeekBarMode.RELATIVE_DRAG
                    else -> SeekBarMode.TAP
                },

                playbackStyle = PlaybackStyle.fromName(prefs.getString(KeyPlaybackStyle, PlaybackStyle.DEFAULT.name))

            )

        )

    }

    DisposableEffect(prefs) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            val current = state.value

            if (key == KeyListeningStatsEnabled || key == KeyYhDeepNightFmEnabled || key == KeyKaraokeLyricsEnabled || key == KeyLyricsBlurEnabled || key == KeyLyricsTranslationEnabled || key == KeyFlowingBackgroundEnabled || key == KeyCarLyricsEnabled || key == KeyFloatingLyricsEnabled || key == KeyKeepScreenOnEnabled || key == KeyPlaybackPauseFade || key == KeyAllowConcurrentPlayback || key == KeySeekBarMode || key == KeyPlaybackStyle) {

                state.value = current.copy(

                    listeningStatsEnabled = if (key == KeyListeningStatsEnabled) p.getBoolean(key, current.listeningStatsEnabled) else current.listeningStatsEnabled,

                    yhFmEnabled = if (key == KeyYhDeepNightFmEnabled) p.getBoolean(key, current.yhFmEnabled) else current.yhFmEnabled,

                    karaokeLyricsEnabled = if (key == KeyKaraokeLyricsEnabled) p.getBoolean(key, current.karaokeLyricsEnabled) else current.karaokeLyricsEnabled,

                    lyricsBlurEnabled = if (key == KeyLyricsBlurEnabled) p.getBoolean(key, current.lyricsBlurEnabled) else current.lyricsBlurEnabled,

                    lyricsTranslationEnabled = if (key == KeyLyricsTranslationEnabled) p.getBoolean(key, current.lyricsTranslationEnabled) else current.lyricsTranslationEnabled,
                    flowingBackgroundEnabled = if (key == KeyFlowingBackgroundEnabled) p.getBoolean(key, current.flowingBackgroundEnabled) else current.flowingBackgroundEnabled,

                    carLyricsEnabled = if (key == KeyCarLyricsEnabled) p.getBoolean(key, current.carLyricsEnabled) else current.carLyricsEnabled,

                    floatingLyricsEnabled = if (key == KeyFloatingLyricsEnabled) p.getBoolean(key, current.floatingLyricsEnabled) else current.floatingLyricsEnabled,

                    keepScreenOnEnabled = if (key == KeyKeepScreenOnEnabled) p.getBoolean(key, current.keepScreenOnEnabled) else current.keepScreenOnEnabled,
        playbackPauseFade = if (key == KeyPlaybackPauseFade) p.getBoolean(key, current.playbackPauseFade) else current.playbackPauseFade,
        allowConcurrentPlayback = if (key == KeyAllowConcurrentPlayback) p.getBoolean(key, current.allowConcurrentPlayback) else current.allowConcurrentPlayback,

                    seekBarMode = if (key == KeySeekBarMode) when (p.getString(key, current.seekBarMode.name) ?: current.seekBarMode.name) {
                        SeekBarMode.TAP.name -> SeekBarMode.TAP
                        else -> SeekBarMode.RELATIVE_DRAG
                    } else current.seekBarMode,

                    playbackStyle = if (key == KeyPlaybackStyle) PlaybackStyle.fromName(p.getString(key, current.playbackStyle.name)) else current.playbackStyle

                )

            }

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}



@Composable

fun rememberListeningStatsEnabledState(): androidx.compose.runtime.MutableState<Boolean> {

    val context = LocalContext.current

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs) { mutableStateOf(prefs.getBoolean(KeyListeningStatsEnabled, true)) }

    DisposableEffect(prefs) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == KeyListeningStatsEnabled) state.value = p.getBoolean(KeyListeningStatsEnabled, true)

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}



fun setListeningStatsEnabled(context: Context, enabled: Boolean) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(KeyListeningStatsEnabled, enabled)

        .apply()

}



@Composable

fun rememberYhFmEnabledState(): androidx.compose.runtime.MutableState<Boolean> {

    val context = LocalContext.current

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs) { mutableStateOf(prefs.getBoolean(KeyYhDeepNightFmEnabled, false)) }

    DisposableEffect(prefs) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == KeyYhDeepNightFmEnabled) state.value = p.getBoolean(KeyYhDeepNightFmEnabled, false)

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}



fun setYhFmEnabled(context: Context, enabled: Boolean) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(KeyYhDeepNightFmEnabled, enabled)

        .apply()

}



@Composable

fun rememberLyricsBlurEnabledState(): androidx.compose.runtime.MutableState<Boolean> {

    val context = LocalContext.current

    val skin = LocalPlayerSkin.current

    val prefKey = skinScopedKey(KeyLyricsBlurEnabled, skin)

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs, prefKey) { mutableStateOf(prefs.getBoolean(prefKey, prefs.getBoolean(KeyLyricsBlurEnabled, true))) }

    DisposableEffect(prefs, prefKey) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == prefKey) state.value = p.getBoolean(prefKey, prefs.getBoolean(KeyLyricsBlurEnabled, true))

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}



fun setLyricsBlurEnabled(context: Context, enabled: Boolean, skin: PlayerSkin) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(skinScopedKey(KeyLyricsBlurEnabled, skin), enabled)

        .apply()

}


@Composable

fun rememberGlowLyricsEnabledState(): androidx.compose.runtime.MutableState<Boolean> {

    val context = LocalContext.current

    val skin = LocalPlayerSkin.current

    val prefKey = skinScopedKey(KeyGlowLyricsEnabled, skin)

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs, prefKey) { mutableStateOf(prefs.getBoolean(prefKey, prefs.getBoolean(KeyGlowLyricsEnabled, true))) }

    DisposableEffect(prefs, prefKey) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == prefKey) state.value = p.getBoolean(prefKey, p.getBoolean(KeyGlowLyricsEnabled, true))

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}


fun setGlowLyricsEnabled(context: Context, enabled: Boolean, skin: PlayerSkin) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(skinScopedKey(KeyGlowLyricsEnabled, skin), enabled)

        .apply()

}


@Composable

fun rememberSongTitleMarqueeDisabledState(): androidx.compose.runtime.MutableState<Boolean> {

    val context = LocalContext.current

    val skin = LocalPlayerSkin.current

    val prefKey = skinScopedKey(KeySongTitleMarqueeDisabled, skin)

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs, prefKey) { mutableStateOf(prefs.getBoolean(prefKey, prefs.getBoolean(KeySongTitleMarqueeDisabled, false))) }

    DisposableEffect(prefs, prefKey) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == prefKey) state.value = p.getBoolean(prefKey, p.getBoolean(KeySongTitleMarqueeDisabled, false))

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}


fun setSongTitleMarqueeDisabled(context: Context, disabled: Boolean, skin: PlayerSkin) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(skinScopedKey(KeySongTitleMarqueeDisabled, skin), disabled)

        .apply()

}


/**
 * 外观弹窗「演示模式」开关状态（默认关，全局一份、不按皮肤记忆）。
 *
 * 开启后播放界面不播放，定格在曲库「室内系的TrackMaker」的 2:55：
 * 进度条、逐字歌词、封面都停在那一帧，播放键恒为「播放」且点击不改变进度。
 * 用于截图 / 展示界面样式，退出开关后恢复进入前正在听的歌与进度。
 */
@Composable

fun rememberPlaybackDemoEnabledState(): androidx.compose.runtime.MutableState<Boolean> {

    val context = LocalContext.current

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs) { mutableStateOf(prefs.getBoolean(KeyPlaybackDemoEnabled, false)) }

    DisposableEffect(prefs) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == KeyPlaybackDemoEnabled) state.value = p.getBoolean(KeyPlaybackDemoEnabled, false)

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}


fun setPlaybackDemoEnabled(context: Context, enabled: Boolean) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(KeyPlaybackDemoEnabled, enabled)

        .apply()

}



@Composable

fun rememberLyricsTranslationEnabledState(): androidx.compose.runtime.MutableState<Boolean> {

    val context = LocalContext.current

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs) { mutableStateOf(prefs.getBoolean(KeyLyricsTranslationEnabled, true)) }

    DisposableEffect(prefs) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == KeyLyricsTranslationEnabled) state.value = p.getBoolean(KeyLyricsTranslationEnabled, true)

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}



fun setLyricsTranslationEnabled(context: Context, enabled: Boolean) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(KeyLyricsTranslationEnabled, enabled)

        .apply()

}

@Composable

fun rememberLyricFontScaleState(): androidx.compose.runtime.MutableState<Float> {

    val context = LocalContext.current

    val skin = LocalPlayerSkin.current

    val prefKey = skinScopedKey(KeyLyricFontScale, skin)

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs, prefKey) { mutableStateOf(normalizeLyricFontScale(prefs.getFloat(prefKey, prefs.getFloat(KeyLyricFontScale, 1f)))) }

    DisposableEffect(prefs, prefKey) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == prefKey) state.value = normalizeLyricFontScale(p.getFloat(prefKey, prefs.getFloat(KeyLyricFontScale, 1f)))

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}



fun setLyricFontScale(context: Context, scale: Float, skin: PlayerSkin) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putFloat(skinScopedKey(KeyLyricFontScale, skin), normalizeLyricFontScale(scale))

        .apply()

}



@Composable

fun rememberLyricFontWeightState(): androidx.compose.runtime.MutableState<Int> {

    val context = LocalContext.current

    val skin = LocalPlayerSkin.current

    val prefKey = skinScopedKey(KeyLyricFontWeight, skin)

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs, prefKey) { mutableStateOf(normalizeLyricFontWeight(prefs.getInt(prefKey, prefs.getInt(KeyLyricFontWeight, 400)))) }

    DisposableEffect(prefs, prefKey) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == prefKey) state.value = normalizeLyricFontWeight(p.getInt(prefKey, prefs.getInt(KeyLyricFontWeight, 400)))

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}



fun setLyricFontWeight(context: Context, weight: Int, skin: PlayerSkin) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putInt(skinScopedKey(KeyLyricFontWeight, skin), normalizeLyricFontWeight(weight))

        .apply()

}



@Composable

fun rememberLyricsCenterAlignedState(): androidx.compose.runtime.MutableState<Boolean> {

    val context = LocalContext.current
    val skin = LocalPlayerSkin.current

    val prefKey = skinScopedKey(KeyLyricsCenterAligned, skin)


    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs, prefKey) { mutableStateOf(prefs.getBoolean(prefKey, prefs.getBoolean(KeyLyricsCenterAligned, false))) }

    DisposableEffect(prefs, prefKey) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == prefKey) state.value = p.getBoolean(prefKey, p.getBoolean(KeyLyricsCenterAligned, false))

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}



fun setLyricsCenterAligned(context: Context, enabled: Boolean, skin: PlayerSkin) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(skinScopedKey(KeyLyricsCenterAligned, skin), enabled)

        .apply()

}

/** 「歌词居中已按默认关做过一次重置」的标记位（见 [migrateLyricsCenterAlignedDefaultOff]）。 */
private const val KeyLyricsCenterAlignedDefaultOffDone = "lyrics_center_aligned_default_off_v1"

/**
 * 一次性迁移（2026-10-30 用户口径「歌词居中开关默认关掉」）：
 * 偏好本来的缺省值就是 false，但装过测试包的设备里可能已经被写成 true，之后每次启动都还是
 * 居中。这里在升级后的**第一次**启动把值抹回 false，让所有人先看到"关"；
 * 标记位只写一次，之后用户自己在面板里打开就正常持久化，不会被反复重置。
 *
 * 放在 Application 的后台恢复段里调用（IO 线程 + 首帧之后），不碰冷启动路径。
 */
fun migrateLyricsCenterAlignedDefaultOff(context: Context) {
    val prefs = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
    if (prefs.getBoolean(KeyLyricsCenterAlignedDefaultOffDone, false)) return
    prefs.edit()
        .putBoolean(KeyLyricsCenterAligned, false)
        .putBoolean(KeyLyricsCenterAlignedDefaultOffDone, true)
        .apply()
}

private const val KeyQuickSwitchGestureEnabled = "quick_switch_gesture_enabled"

private const val KeyQuickSwitchGestureMode = "quick_switch_gesture_mode"

/**
 * 快切手势切换方式（2026-10-30 功能面板）：SWIPE = 水平滑动封面切歌；
 * DOUBLE_TAP_SIDES = 双击封面两侧切歌（左上一首/右下一首）。
 * 默认值 = DOUBLE_TAP_SIDES（2026-10-30 用户口径「修改默认的切换手势为双击」）。
 */
enum class QuickSwitchGestureMode { DOUBLE_TAP_SIDES, SWIPE }

/**
 * 归一化：只有明确存过 SWIPE 才返回滑动，其余（null / 未识别的旧值 / 双击）一律按双击处理
 * —— 默认双击。枚举顺序也把 DOUBLE_TAP_SIDES 放第一位，与下拉列表顺序一致。
 */
fun normalizeQuickSwitchGestureMode(stored: String?): QuickSwitchGestureMode =
    if (stored == QuickSwitchGestureMode.SWIPE.name) {
        QuickSwitchGestureMode.SWIPE
    } else {
        QuickSwitchGestureMode.DOUBLE_TAP_SIDES
    }

@Composable

fun rememberQuickSwitchGestureState(): androidx.compose.runtime.MutableState<Boolean> {

    val context = LocalContext.current

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs) { mutableStateOf(prefs.getBoolean(KeyQuickSwitchGestureEnabled, true)) }

    DisposableEffect(prefs) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == KeyQuickSwitchGestureEnabled) state.value = p.getBoolean(KeyQuickSwitchGestureEnabled, true)

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}

@Composable

fun rememberQuickSwitchGestureModeState(): androidx.compose.runtime.MutableState<QuickSwitchGestureMode> {

    val context = LocalContext.current

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs) { mutableStateOf(normalizeQuickSwitchGestureMode(prefs.getString(KeyQuickSwitchGestureMode, null))) }

    DisposableEffect(prefs) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == KeyQuickSwitchGestureMode) state.value = normalizeQuickSwitchGestureMode(p.getString(KeyQuickSwitchGestureMode, null))

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}

fun setQuickSwitchGestureEnabled(context: Context, enabled: Boolean) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(KeyQuickSwitchGestureEnabled, enabled)

        .apply()

}

fun setQuickSwitchGestureMode(context: Context, mode: QuickSwitchGestureMode) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putString(KeyQuickSwitchGestureMode, mode.name)

        .apply()

}

private const val KeyPlayerThemeMode = "player_theme_mode"

/**
 * 播放界面局部深浅模式（2026-10-30 编辑面板「深浅模式」）：只作用于播放界面、播放控件与
 * 歌词，**不改变整个程序**——与设置里的全局深浅模式（[AppThemeMode]）是两回事，
 * 本档是比全局更精细的自定义；FOLLOW = 跟随全局设置。
 */
enum class PlayerThemeMode { FOLLOW, LIGHT, DARK }

fun normalizePlayerThemeMode(stored: String?): PlayerThemeMode = when (stored) {
    PlayerThemeMode.LIGHT.name -> PlayerThemeMode.LIGHT
    PlayerThemeMode.DARK.name -> PlayerThemeMode.DARK
    else -> PlayerThemeMode.FOLLOW
}

@Composable

fun rememberPlayerThemeModeState(): androidx.compose.runtime.MutableState<PlayerThemeMode> {

    val context = LocalContext.current
    val skin = LocalPlayerSkin.current

    val prefKey = skinScopedKey(KeyPlayerThemeMode, skin)


    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs, prefKey) { mutableStateOf(normalizePlayerThemeMode(prefs.getString(prefKey, prefs.getString(KeyPlayerThemeMode, null)))) }

    DisposableEffect(prefs, prefKey) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == prefKey) state.value = normalizePlayerThemeMode(p.getString(prefKey, p.getString(KeyPlayerThemeMode, null)))

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}

fun setPlayerThemeMode(context: Context, mode: PlayerThemeMode, skin: PlayerSkin) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putString(skinScopedKey(KeyPlayerThemeMode, skin), mode.name)

        .apply()

}

private const val KeyImmersiveLandscapeMode = "player_immersive_landscape_mode"

/**
 * 平板横屏沉浸模式（2026-11-17 用户要求）：只在平板横屏编辑页的「外观」面板出现。
 * - [AUTO] 播放满 5 秒自动进入，单击专辑图立刻退出；
 * - [MANUAL] 长按专辑图进出（原有行为，默认值）；
 * - [PERMANENT] 始终保持沉浸。
 * 全局一份，不按皮肤记忆。
 */
enum class ImmersiveLandscapeMode(val title: String) {
    AUTO("自动进入"),
    MANUAL("手动进入"),
    PERMANENT("永久沉浸"),
}

fun normalizeImmersiveLandscapeMode(stored: String?): ImmersiveLandscapeMode = when (stored) {
    ImmersiveLandscapeMode.AUTO.name -> ImmersiveLandscapeMode.AUTO
    ImmersiveLandscapeMode.PERMANENT.name -> ImmersiveLandscapeMode.PERMANENT
    else -> ImmersiveLandscapeMode.MANUAL
}

@Composable

fun rememberImmersiveLandscapeModeState(): androidx.compose.runtime.MutableState<ImmersiveLandscapeMode> {

    val context = LocalContext.current

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs) {
        mutableStateOf(normalizeImmersiveLandscapeMode(prefs.getString(KeyImmersiveLandscapeMode, null)))
    }

    DisposableEffect(prefs) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == KeyImmersiveLandscapeMode) {
                state.value = normalizeImmersiveLandscapeMode(p.getString(KeyImmersiveLandscapeMode, null))
            }

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}

fun setImmersiveLandscapeMode(context: Context, mode: ImmersiveLandscapeMode) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putString(KeyImmersiveLandscapeMode, mode.name)

        .apply()

}



@Composable

fun rememberPlaybackSpeedState(): androidx.compose.runtime.MutableState<Float> {

    val context = LocalContext.current

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs) { mutableStateOf(getPlaybackSpeed(context)) }

    DisposableEffect(prefs) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->

            if (key == KeyPlaybackSpeed) state.value = getPlaybackSpeed(context)

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}







@Composable

fun rememberKaraokeLyricsEnabledState(): androidx.compose.runtime.MutableState<Boolean> {

    val context = LocalContext.current
    val skin = LocalPlayerSkin.current

    val prefKey = skinScopedKey(KeyKaraokeLyricsEnabled, skin)


    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs, prefKey) { mutableStateOf(prefs.getBoolean(prefKey, prefs.getBoolean(KeyKaraokeLyricsEnabled, true))) }

    DisposableEffect(prefs, prefKey) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == prefKey) state.value = p.getBoolean(prefKey, p.getBoolean(KeyKaraokeLyricsEnabled, true))

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}



fun setKaraokeLyricsEnabled(context: Context, enabled: Boolean, skin: PlayerSkin) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(skinScopedKey(KeyKaraokeLyricsEnabled, skin), enabled)

        .apply()

}



/**
 * 按皮肤作用域的偏好 key（2026-10-30 用户口径：选择不同主题时，长按编辑里的外观设置
 * 单独记忆，免得切来切去要重调）：key = "base@SKIN"。
 * 读取侧一律带**旧 key 回退**（scoped 缺失时读全局旧值），老用户升级无感迁移。
 */
fun skinScopedKey(base: String, skin: PlayerSkin): String = "$base@${skin.name}"



private const val KeyDisableRotatingCover = "disable_rotating_cover"



/** 「禁用旋转封面」（仅黑胶主题出现，按皮肤记忆）：开启后黑胶盘不旋转、盘面停正 */
@Composable

fun rememberDisableRotatingCoverState(skin: PlayerSkin): androidx.compose.runtime.MutableState<Boolean> {

    val context = LocalContext.current

    val prefKey = skinScopedKey(KeyDisableRotatingCover, skin)

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs, prefKey) { mutableStateOf(prefs.getBoolean(prefKey, false)) }

    DisposableEffect(prefs, prefKey) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == prefKey) state.value = p.getBoolean(prefKey, false)

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}



fun setDisableRotatingCover(context: Context, enabled: Boolean, skin: PlayerSkin) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(skinScopedKey(KeyDisableRotatingCover, skin), enabled)

        .apply()

}




/** 「蓝牙设备名」（播放界面外观面板）：开启后进度条下方居中显示正在播放的蓝牙设备名 */
private const val KeyShowBluetoothDeviceLabel = "show_bluetooth_device_label"

@Composable

fun rememberShowBluetoothDeviceLabelState(): androidx.compose.runtime.MutableState<Boolean> {

    val context = LocalContext.current

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs) { mutableStateOf(prefs.getBoolean(KeyShowBluetoothDeviceLabel, true)) }

    DisposableEffect(prefs) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == KeyShowBluetoothDeviceLabel) state.value = p.getBoolean(key, true)

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}



fun setShowBluetoothDeviceLabel(context: Context, enabled: Boolean) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(KeyShowBluetoothDeviceLabel, enabled)

        .apply()

}



@Composable

fun rememberFlowingBackgroundEnabledState(): androidx.compose.runtime.MutableState<Boolean> {

    val context = LocalContext.current

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs) { mutableStateOf(prefs.getBoolean(KeyFlowingBackgroundEnabled, false)) }

    DisposableEffect(prefs) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == KeyFlowingBackgroundEnabled) state.value = p.getBoolean(KeyFlowingBackgroundEnabled, false)

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}



fun setFlowingBackgroundEnabled(context: Context, enabled: Boolean) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(KeyFlowingBackgroundEnabled, enabled)

        .apply()

}



fun setKeepScreenOnEnabled(context: Context, enabled: Boolean) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(KeyKeepScreenOnEnabled, enabled)

        .apply()

}



fun setPlaybackStyle(context: Context, style: PlaybackStyle) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putString(KeyPlaybackStyle, style.name)
        .apply()
}

@Composable
fun rememberPlaybackStyleState(): androidx.compose.runtime.MutableState<PlaybackStyle> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs) {
        mutableStateOf(PlaybackStyle.fromName(prefs.getString(KeyPlaybackStyle, PlaybackStyle.DEFAULT.name)))
    }

    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == KeyPlaybackStyle) {
                state.value = PlaybackStyle.fromName(p.getString(key, PlaybackStyle.DEFAULT.name))
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    return state
}

fun setArtworkSwitchStyle(context: Context, style: ArtworkSwitchStyle) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putString(KeyArtworkSwitchStyle, style.name)
        .apply()
}

@Composable
fun rememberArtworkSwitchStyleState(): androidx.compose.runtime.MutableState<ArtworkSwitchStyle> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }
    val state = remember(prefs) {
        mutableStateOf(ArtworkSwitchStyle.fromName(prefs.getString(KeyArtworkSwitchStyle, ArtworkSwitchStyle.FLIP.name)))
    }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == KeyArtworkSwitchStyle) {
                state.value = ArtworkSwitchStyle.fromName(p.getString(key, ArtworkSwitchStyle.FLIP.name))
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}



@Composable

fun rememberCarLyricsEnabledState(): androidx.compose.runtime.MutableState<Boolean> {

    val context = LocalContext.current

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs) { mutableStateOf(prefs.getBoolean(KeyCarLyricsEnabled, true)) }

    DisposableEffect(prefs) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == KeyCarLyricsEnabled) state.value = p.getBoolean(KeyCarLyricsEnabled, true)

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}



fun setCarLyricsEnabled(context: Context, enabled: Boolean) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(KeyCarLyricsEnabled, enabled)

        .apply()

}



fun setFloatingLyricsEnabled(context: Context, enabled: Boolean) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(KeyFloatingLyricsEnabled, enabled)

        .apply()

    if (enabled) {

        com.sennagiapp.mgaide.service.FloatingLyricsService.start(context)

    } else {

        com.sennagiapp.mgaide.service.FloatingLyricsService.stop(context)

    }

}



/** 跳转系统"显示在其他应用上层"设置页（悬浮窗权限） */

fun openOverlayPermissionSettings(context: Context) {

    val intent = android.content.Intent(

        android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,

        android.net.Uri.parse("package:${context.packageName}")

    )

    intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)

    runCatching { context.startActivity(intent) }

}



@Composable

fun rememberHideToolsPageState(): androidx.compose.runtime.MutableState<Boolean> {

    val context = LocalContext.current

    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }

    val state = remember(prefs) { mutableStateOf(prefs.getBoolean(KeyHideToolsPageEnabled, false)) }

    DisposableEffect(prefs) {

        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->

            if (key == KeyHideToolsPageEnabled) state.value = p.getBoolean(KeyHideToolsPageEnabled, false)

        }

        prefs.registerOnSharedPreferenceChangeListener(listener)

        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }

    }

    return state

}



fun setHideToolsPageEnabled(context: Context, enabled: Boolean) {

    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)

        .edit()

        .putBoolean(KeyHideToolsPageEnabled, enabled)

        .apply()

}

/** 播放/暂停时做 250ms 音量淡入淡出（参考 Melox PlaybackVolumeFade）。默认开启。 */
fun setPlaybackPauseFade(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KeyPlaybackPauseFade, enabled)
        .apply()
}

/** 「允许同时播放」开关（默认关）：关=其它应用播放时自动停止本应用播放；开=与其它应用同时出声。 */
fun setAllowConcurrentPlayback(context: Context, enabled: Boolean) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KeyAllowConcurrentPlayback, enabled)
        .apply()
}

// ── 播放界面底部功能按钮自定义（2026-10-25：长按封面进入编辑模式，参考 NexioSchedule 的编辑交互） ──

private const val KeyPlayerBottomActions = "player_bottom_actions"

/** 播放界面底部可配置的功能按钮。[order] 即展示顺序；hidden 集合里的不展示。 */
enum class PlayerBottomAction(val title: String) {
    MODE("播放模式"),
    DOWNLOAD("下载"),
    DETAIL("更多"),
    TIMER("定时"),
    PLAYLIST("列表"),
    ;

    companion object {
        fun fromName(raw: String?): PlayerBottomAction? =
            raw?.let { n -> entries.firstOrNull { it.name == n } }
    }
}

data class PlayerBottomActionsConfig(
    val order: List<PlayerBottomAction>,
    val hidden: Set<PlayerBottomAction>,
) {
    /** 实际展示的按钮（按顺序、剔除隐藏） */
    val visible: List<PlayerBottomAction> get() = order.filterNot { it in hidden }

    companion object {
        val DEFAULT = PlayerBottomActionsConfig(PlayerBottomAction.entries.toList(), emptySet())
    }
}

private fun parsePlayerBottomActions(raw: String?): PlayerBottomActionsConfig {
    if (raw.isNullOrBlank()) return PlayerBottomActionsConfig.DEFAULT
    return runCatching {
        val obj = org.json.JSONObject(raw)
        val orderJson = obj.optJSONArray("order") ?: return@runCatching PlayerBottomActionsConfig.DEFAULT
        val order = (0 until orderJson.length()).mapNotNull { PlayerBottomAction.fromName(orderJson.optString(it)) }
        // 缺失的已知按钮补到尾部：版本升级新增按钮时，旧配置不至于把新按钮"存丢"
        val orderFull = order + PlayerBottomAction.entries.filterNot { it in order }
        val hiddenJson = obj.optJSONArray("hidden")
        val hidden = if (hiddenJson == null) emptySet()
        else (0 until hiddenJson.length()).mapNotNull { PlayerBottomAction.fromName(hiddenJson.optString(it)) }.toSet()
        PlayerBottomActionsConfig(orderFull, hidden)
    }.getOrDefault(PlayerBottomActionsConfig.DEFAULT)
}

/** 底部按钮自定义的可观察状态（设置页/编辑模式写 prefs → 播放界面即时切换）。 */
@Composable
fun rememberPlayerBottomActionsState(): androidx.compose.runtime.MutableState<PlayerBottomActionsConfig> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }
    val state = remember(prefs) {
        mutableStateOf(parsePlayerBottomActions(prefs.getString(KeyPlayerBottomActions, null)))
    }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == KeyPlayerBottomActions) {
                state.value = parsePlayerBottomActions(p.getString(KeyPlayerBottomActions, null))
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

fun savePlayerBottomActions(context: Context, order: List<PlayerBottomAction>, hidden: Set<PlayerBottomAction>) {
    val obj = org.json.JSONObject()
    obj.put("order", org.json.JSONArray(order.map { it.name }))
    obj.put("hidden", org.json.JSONArray(hidden.map { it.name }))
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit().putString(KeyPlayerBottomActions, obj.toString()).apply()
}

// ── 「首次使用说明」小部件（2026-11-13 用户口径）─────────────────────────────────
private const val KeyMineGuideInserted = "mine_guide_inserted"
private const val KeyMineGuideStep = "mine_guide_step"

// ── 「首次使用说明 · 标签栏」小部件（2026-12-11 新增，2026-12-12 去掉步骤）──────────
// 与上面那张同构：只插一次、可删。2026-12-12 用户「直接一次性显示完整文案，
// 不要做成长按才显示下一句」—— 步骤状态整体作废，只保留「是否插入过」。
private const val KeyMineTabGuideInserted = "mine_tab_guide_inserted"

/** 「标签栏引导」是否已经自动插入过（删掉后不再被迁移加回来）。 */
fun loadMineTabGuideInserted(context: Context): Boolean =
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .getBoolean(KeyMineTabGuideInserted, false)

fun saveMineTabGuideInserted(context: Context) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit().putBoolean(KeyMineTabGuideInserted, true).apply()
}

/**
 * 「首次使用说明」是否已经自动插入过。
 *
 * 只用它决定「要不要插到第一位」：用户按引导把自己删掉之后，不能再被迁移逻辑加回来
 * （删掉后可以在「小部件添加 → 其他」里手动加，那是另一条链路）。
 */
fun loadMineGuideInserted(context: Context): Boolean =
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .getBoolean(KeyMineGuideInserted, false)

fun saveMineGuideInserted(context: Context) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit().putBoolean(KeyMineGuideInserted, true).apply()
}

/** 引导步骤：0 = 第一步「长按小组件」，1 = 已长按过，文案换成第二步。 */
fun loadMineGuideStep(context: Context): Int =
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .getInt(KeyMineGuideStep, 0)

fun saveMineGuideStep(context: Context, step: Int) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit().putInt(KeyMineGuideStep, step).apply()
}

// ── 「我的」页标签（分类）顺序与显隐（2026-11-13 用户口径）──────────────────────
// 长按标签弹出排序弹窗：可拖动调整顺序、可显示/隐藏（至少保留一个）。
private const val KeyMineTabOrder = "mine_tab_order_v1"
private const val KeyMineTabHidden = "mine_tab_hidden_v1"

/** 读取标签顺序；返回 null 表示用户还没调整过（调用方用自己的默认顺序）。 */
fun loadMineTabOrder(context: Context): List<String>? {
    val raw = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .getString(KeyMineTabOrder, null) ?: return null
    val list = raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    return list.ifEmpty { null }
}

fun saveMineTabOrder(context: Context, keys: List<String>) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit().putString(KeyMineTabOrder, keys.joinToString(",")).apply()
}

/** 被隐藏的标签 key 集合。 */
fun loadMineTabHidden(context: Context): Set<String> {
    val raw = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .getString(KeyMineTabHidden, null) ?: return emptySet()
    return raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}

fun saveMineTabHidden(context: Context, hidden: Set<String>) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit().putString(KeyMineTabHidden, hidden.joinToString(",")).apply()
}

// ── 「我的」页隐藏分类 tab 栏（设置 → 我的 → 隐藏tab，2026-11-14 用户口径）────────────
// 开启后「我的」页顶部那条分类胶囊整条不画，可见分类收敛成只有「自定义」，
// 于是页面上只剩自定义小部件（读取侧见 MineScreen 的 mineTabBarHidden）。
private const val KeyMineTabBarHidden = "mine_tab_bar_hidden_v1"

@Composable
fun rememberMineTabBarHiddenState(): androidx.compose.runtime.MutableState<Boolean> {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
    }
    val state = remember(prefs) { mutableStateOf(prefs.getBoolean(KeyMineTabBarHidden, false)) }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == KeyMineTabBarHidden) state.value = p.getBoolean(KeyMineTabBarHidden, false)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

fun setMineTabBarHidden(context: Context, hidden: Boolean) {
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit().putBoolean(KeyMineTabBarHidden, hidden).apply()
}

// ══════════════════════════════════════════════════════════════════════════════
// 演示模式 · 播放样式临时重置为默认（2026-11-10 用户口径）
//
// 演示模式改由「长按背景按钮」开关；开启后把外观/背景/功能三个编辑面板 + 底部按钮布局
// 全部临时置为默认值，关闭后写回用户自定义（**不动播放皮肤**）。
//
// 实现：进入时把「全局 key + 当前皮肤的 scoped key」原值备份到 `demo_style_backup:<key>`
//（原本不存在的 key 记到 `demo_style_missing:<key>`），再写默认；退出时按备份逐条还原，
// 原本不存在的直接移除、让读取侧回落默认。`playback_demo_style_backed_up` 标记是否已备份，
// 供 [restorePlaybackDemoStyleIfNeeded] 在「演示中被杀进程」后启动兜底。
// ══════════════════════════════════════════════════════════════════════════════

private const val KeyPlaybackDemoStyleBackedUp = "playback_demo_style_backed_up"
private const val DemoStyleBackupPrefix = "demo_style_backup:"
private const val DemoStyleMissingPrefix = "demo_style_missing:"

/** 演示会临时重置的全局设置 key（不按皮肤）。 */
private val DemoGlobalStyleKeys = listOf(
    KeyPlaybackStyle,
    KeyPlaybackSpeed,
    KeyPlaybackPauseFade,
    KeyLyricsTranslationEnabled,
    KeySeekBarMode,
    KeyQuickSwitchGestureEnabled,
    KeyQuickSwitchGestureMode,
    KeyPlayerBottomActions,
)

/** 演示会临时重置的 per-skin 设置基名（按当前皮肤拼成 `base@SKIN`）。 */
private val DemoScopedStyleBaseKeys = listOf(
    KeyPlayerThemeMode,
    KeyLyricFontScale,
    KeyLyricFontWeight,
    KeyLyricsCenterAligned,
    KeySongTitleMarqueeDisabled,
    KeyDisableRotatingCover,
    KeyKaraokeLyricsEnabled,
    KeyLyricsBlurEnabled,
    KeyGlowLyricsEnabled,
)

private fun demoManagedKeys(skin: PlayerSkin): List<String> =
    DemoGlobalStyleKeys + DemoScopedStyleBaseKeys.map { skinScopedKey(it, skin) }

/** 进入演示：备份当前样式（仅一次）并写入默认值。[skin] = 当前播放皮肤，重置不涉及皮肤本身。 */
fun applyPlaybackDemoStyleDefaults(context: Context, skin: PlayerSkin) {
    val prefs = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
    if (!prefs.getBoolean(KeyPlaybackDemoStyleBackedUp, false)) {
        val all = prefs.all
        val editor = prefs.edit()
        // 清掉可能残留的旧备份/缺失标记
        all.keys.filter {
            it.startsWith(DemoStyleBackupPrefix) || it.startsWith(DemoStyleMissingPrefix)
        }.forEach { editor.remove(it) }
        demoManagedKeys(skin).forEach { key ->
            when (val value = all[key]) {
                null -> editor.putBoolean(DemoStyleMissingPrefix + key, true)
                is Boolean -> editor.putBoolean(DemoStyleBackupPrefix + key, value)
                is Int -> editor.putInt(DemoStyleBackupPrefix + key, value)
                is Long -> editor.putLong(DemoStyleBackupPrefix + key, value)
                is Float -> editor.putFloat(DemoStyleBackupPrefix + key, value)
                is String -> editor.putString(DemoStyleBackupPrefix + key, value)
                is Set<*> -> {
                    @Suppress("UNCHECKED_CAST")
                    editor.putStringSet(DemoStyleBackupPrefix + key, value as Set<String>)
                }
            }
        }
        editor.putBoolean(KeyPlaybackDemoStyleBackedUp, true)
        editor.apply()
    }
    writePlaybackStyleDefaults(context, skin)
}

/** 退出演示：按备份写回用户自定义（原本不存在的 key 直接移除，回落默认）。 */
fun restorePlaybackDemoStyleDefaults(context: Context) {
    val prefs = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
    if (!prefs.getBoolean(KeyPlaybackDemoStyleBackedUp, false)) return
    val all = prefs.all
    val editor = prefs.edit()
    all.keys.filter { it.startsWith(DemoStyleMissingPrefix) }.forEach { marker ->
        editor.remove(marker.removePrefix(DemoStyleMissingPrefix))
        editor.remove(marker)
    }
    all.keys.filter { it.startsWith(DemoStyleBackupPrefix) }.forEach { backup ->
        val key = backup.removePrefix(DemoStyleBackupPrefix)
        when (val value = all[backup]) {
            is Boolean -> editor.putBoolean(key, value)
            is Int -> editor.putInt(key, value)
            is Long -> editor.putLong(key, value)
            is Float -> editor.putFloat(key, value)
            is String -> editor.putString(key, value)
            is Set<*> -> {
                @Suppress("UNCHECKED_CAST")
                editor.putStringSet(key, value as Set<String>)
            }
        }
        editor.remove(backup)
    }
    editor.remove(KeyPlaybackDemoStyleBackedUp)
    editor.apply()
}

/**
 * 启动兜底：若上次进程停在演示态（样式已是默认），还原用户自定义并关掉演示
 * —— 用户口径「重新打开时直接关闭演示，不恢复演示态」。
 */
fun restorePlaybackDemoStyleIfNeeded(context: Context) {
    val prefs = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
    val demoOn = prefs.getBoolean(KeyPlaybackDemoEnabled, false)
    val backedUp = prefs.getBoolean(KeyPlaybackDemoStyleBackedUp, false)
    if (!demoOn && !backedUp) return
    if (backedUp) restorePlaybackDemoStyleDefaults(context)
    if (demoOn) prefs.edit().putBoolean(KeyPlaybackDemoEnabled, false).apply()
}

/** 演示默认值：外观/背景/功能三面板 + 底部按钮布局（按皮肤写 scoped）。 */
private fun writePlaybackStyleDefaults(context: Context, skin: PlayerSkin) {
    setPlayerThemeMode(context, PlayerThemeMode.FOLLOW, skin)
    setLyricFontScale(context, 1f, skin)
    setLyricFontWeight(context, 400, skin)
    setLyricsCenterAligned(context, false, skin)
    // 演示模式一并开启两个「禁用」：禁止歌曲标题滚动 + 禁止黑胶旋转（2026-11-10 用户口径）
    setSongTitleMarqueeDisabled(context, true, skin)
    setDisableRotatingCover(context, true, skin)
    setKaraokeLyricsEnabled(context, true, skin)
    setLyricsBlurEnabled(context, true, skin)
    setGlowLyricsEnabled(context, true, skin)
    setPlaybackStyle(context, PlaybackStyle.DEFAULT)
    setPlaybackSpeedPref(context, 1f)
    setPlaybackPauseFade(context, true)
    setLyricsTranslationEnabled(context, true)
    setSeekBarMode(context, SeekBarMode.TAP)
    setQuickSwitchGestureEnabled(context, true)
    setQuickSwitchGestureMode(context, QuickSwitchGestureMode.DOUBLE_TAP_SIDES)
    savePlayerBottomActions(
        context,
        PlayerBottomActionsConfig.DEFAULT.order,
        PlayerBottomActionsConfig.DEFAULT.hidden,
    )
}
