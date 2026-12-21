package com.sennagiapp.mgaide.ui.tools

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Window
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.Close
import top.yukonga.miuix.kmp.basic.IconButton
import com.sennagiapp.mgaide.ui.theme.MgaideIcons



import androidx.compose.material.icons.rounded.Settings
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import com.sennagiapp.mgaide.ui.components.BottomFadeOverlay
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarAction
import com.sennagiapp.mgaide.ui.components.MgGlassTabRow
import com.sennagiapp.mgaide.ui.components.MgSlider
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.window.DialogWindowProvider
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.components.*
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import kotlinx.coroutines.CancellationException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole


internal data class HandheldDanmakuSettings(
    val fontScale: Float,
    val speedScale: Float,
    val colorScheme: Int,
    val textColorArgb: Int,
    val backgroundColorArgb: Int,
    val orientation: Int,
    val motion: Int,
    val blink: Boolean,
    val bold: Boolean,
    val shakeStrength: Float
)

internal object HandheldDanmakuSettingsPrefs {
    private const val PrefsName = "handheld_danmaku_prefs"
    private const val KeyFontScale = "font_scale"
    private const val KeySpeedScale = "speed_scale"
    private const val KeyColorScheme = "color_scheme"
    private const val KeyTextColorArgb = "text_color_argb"
    private const val KeyBackgroundColorArgb = "background_color_argb"
    private const val KeyOrientation = "orientation"
    private const val KeyMotion = "motion"
    private const val KeyBlink = "blink"
    private const val KeyBold = "bold"
    private const val KeyShakeStrength = "shake_strength"
    private const val KeyRecentDanmaku = "recent_danmaku"
    private const val MaxRecentDanmaku = 20

    const val ColorSchemeBlackBgWhiteText = 0
    const val ColorSchemeWhiteBgBlackText = 1
    const val ColorSchemeCustom = 2

    private fun prefs(context: Context) =
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)

    fun read(context: Context): HandheldDanmakuSettings {
        val p = prefs(context)
        val colorScheme = p.getInt(KeyColorScheme, ColorSchemeBlackBgWhiteText)
        val customTextColor = p.getInt(KeyTextColorArgb, Color.WHITE)
        val customBackgroundColor = p.getInt(KeyBackgroundColorArgb, Color.BLACK)
        val (resolvedTextColor, resolvedBackgroundColor) = when (colorScheme) {
            ColorSchemeWhiteBgBlackText -> Color.BLACK to Color.WHITE
            ColorSchemeCustom -> customTextColor to customBackgroundColor
            else -> Color.WHITE to Color.BLACK
        }
        return HandheldDanmakuSettings(
            fontScale = p.getFloat(KeyFontScale, 1f),
            speedScale = p.getFloat(KeySpeedScale, 1f),
            colorScheme = colorScheme,
            textColorArgb = resolvedTextColor,
            backgroundColorArgb = resolvedBackgroundColor,
            orientation = p.getInt(KeyOrientation, ORIENTATION_LANDSCAPE),
            motion = p.getInt(KeyMotion, MOTION_STATIC),
            blink = p.getBoolean(KeyBlink, false),
            bold = p.getBoolean(KeyBold, false),
            shakeStrength = p.getFloat(KeyShakeStrength, 0f)
        )
    }

    fun setFontScale(context: Context, value: Float) {
        prefs(context).edit().putFloat(KeyFontScale, value).apply()
    }

    fun setSpeedScale(context: Context, value: Float) {
        prefs(context).edit().putFloat(KeySpeedScale, value).apply()
    }

    fun setColorScheme(context: Context, value: Int) {
        prefs(context).edit().putInt(KeyColorScheme, value).apply()
    }

    fun setTextColorArgb(context: Context, value: Int) {
        prefs(context).edit()
            .putInt(KeyTextColorArgb, value)
            .putInt(KeyColorScheme, ColorSchemeCustom)
            .apply()
    }

    fun setBackgroundColorArgb(context: Context, value: Int) {
        prefs(context).edit()
            .putInt(KeyBackgroundColorArgb, value)
            .putInt(KeyColorScheme, ColorSchemeCustom)
            .apply()
    }

    fun setOrientation(context: Context, value: Int) {
        prefs(context).edit().putInt(KeyOrientation, value).apply()
    }

    fun setMotion(context: Context, value: Int) {
        prefs(context).edit().putInt(KeyMotion, value).apply()
    }

    fun setBlink(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KeyBlink, value).apply()
    }

    fun setBold(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KeyBold, value).apply()
    }

    fun setShakeStrength(context: Context, value: Float) {
        prefs(context).edit().putFloat(KeyShakeStrength, value).apply()
    }

    fun resetAll(context: Context) {
        prefs(context).edit().clear().apply()
    }

    fun getRecentDanmaku(context: Context): List<String> {
        val json = prefs(context).getString(KeyRecentDanmaku, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) add(arr.getString(i))
            }
        }.getOrDefault(emptyList())
    }

    fun addRecentDanmaku(context: Context, raw: String) {
        val text = raw.trim()
        if (text.isEmpty()) return
        val list = getRecentDanmaku(context).toMutableList().apply {
            remove(text)
            add(0, text)
            while (size > MaxRecentDanmaku) removeAt(lastIndex)
        }
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        prefs(context).edit().putString(KeyRecentDanmaku, arr.toString()).apply()
    }
}

@Composable
internal fun rememberHandheldDanmakuSettingsState(): androidx.compose.runtime.State<HandheldDanmakuSettings> {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("handheld_danmaku_prefs", Context.MODE_PRIVATE)
    }
    val state = remember(prefs) { mutableStateOf(HandheldDanmakuSettingsPrefs.read(context)) }
    DisposableEffect(prefs, context) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            state.value = HandheldDanmakuSettingsPrefs.read(context)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}


@Composable
internal fun HandheldDanmakuSettingsScreen(onBack: () -> Unit) {
    val settings = rememberHandheldDanmakuSettingsState().value
    val context = LocalContext.current
    MgListPage(
        title = tr("弹幕设置", ja = "弾幕設定", en = "Danmaku settings", hk = "彈幕設定"),
        onBack = onBack,
        actions = {
            // 2026-12-02 用户要求「根据刚刚修改厦门页右上角图标素材按钮的大小经验，
            // 修改以下页面的右上角按钮：弹幕设置页…」：
            // 换玻璃图标集 + 28dp —— 与左侧玻璃返回钮同族等大（普通 MiuixIcons 是
            // 24dp 网格，画在 22dp 里比返回钮小一圈，正是「素材偏小」的观感来源）。
            MgGlassTopBarAction(
                icon = MgaideIcons.Refresh,
                contentDescription = tr("重置", ja = "リセット", en = "Reset", hk = "重設"),
                iconSize = 28.dp,
            ) { HandheldDanmakuSettingsPrefs.resetAll(context) }
        },
        topBarBottomContent = {
            // 预览窗固定在顶栏底部，随标题折叠一起向上移动，但预览窗本身不缩小
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                HandheldDanmakuPreviewSimulator(
                    settings = settings,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    ) {
        HandheldDanmakuSettingsItems(context, settings)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable

internal fun HandheldDanmakuScreen(
    onBack: () -> Unit
) {
    val navController = LocalNavController.current
    val context = LocalContext.current
    // 分组键（"自定义" / "预置"）是内部识别键，下面两处 first { it.first == ... } 依赖它，
    // 不能翻译；标题文案在渲染处用 tr() 现取。
    val presetSections = remember {
        listOf(
            "自定义" to listOf("自定义弹幕"),
            "预置" to listOf(
                "Hanser",
                "憨憨放心飞\n毛怪永相随",
                "憨憨奶瓶所指\n毛怪心之所向",
                "小天使",
                "好听",
                "好听好听",
                "憨色儿",
                "好快的cece",
                "憨憨放心飞\n出事自己背"
            )
        )
    }

    var showCustomSheet by remember { mutableStateOf(false) }
    val settings = rememberHandheldDanmakuSettingsState().value

    val settingsUse: (String) -> Unit = { text ->
        val normalizedText =
            if (settings.motion == MOTION_SCROLLING) {
                text
                    .replace('\r', ' ')
                    .replace('\n', ' ')
                    .replace(Regex("\\s+"), " ")
                    .trim()
            } else {
                text
            }
        navController?.push(
            Route.FullScreenDanmaku(
                text = normalizedText,
                fontScale = settings.fontScale,
                speedScale = settings.speedScale,
                textColorArgb = settings.textColorArgb,
                backgroundColorArgb = settings.backgroundColorArgb,
                orientation = settings.orientation,
                motion = settings.motion,
                blink = settings.blink,
                bold = settings.bold,
                shakeStrength = settings.shakeStrength
            )
        )
    }

    val recentList = remember {
        mutableStateListOf<String>().apply {
            addAll(HandheldDanmakuSettingsPrefs.getRecentDanmaku(context).take(3))
        }
    }
    val useDanmaku: (String) -> Unit = { text ->
        HandheldDanmakuSettingsPrefs.addRecentDanmaku(context, text)
        recentList.remove(text)
        recentList.add(0, text)
        while (recentList.size > 3) recentList.removeAt(recentList.lastIndex)
        settingsUse(text)
    }

    val useImagePreset: () -> Unit = {
        navController?.push(
            Route.FullScreenDanmaku(
                text = "",
                fontScale = settings.fontScale,
                speedScale = settings.speedScale,
                textColorArgb = settings.textColorArgb,
                backgroundColorArgb = settings.backgroundColorArgb,
                orientation = ORIENTATION_PORTRAIT,
                motion = MOTION_STATIC,
                blink = settings.blink,
                bold = settings.bold,
                shakeStrength = settings.shakeStrength,
                imageResId = R.drawable.dm6_ico
            )
        )
    }

    MgListPage(
        title = tr("手持弹幕", ja = "手持ち弾幕", en = "Handheld danmaku", hk = "手持彈幕"),
        onBack = onBack,
        actions = {
            // 同弹幕设置页：玻璃图标集 + 28dp（2026-12-02）。
            MgGlassTopBarAction(
                icon = MgaideIcons.SettingsOutline,
                contentDescription = tr("弹幕设置", ja = "弾幕設定", en = "Danmaku settings", hk = "彈幕設定"),
                iconSize = 28.dp,
            ) { navController?.push(Route.HandheldDanmakuSettings) }
        }
    ) {
        val customItems = presetSections.first { it.first == "自定义" }.second
        val presetItems = presetSections.first { it.first == "预置" }.second

        item {
            SmallTitle(text = tr("自定义", ja = "カスタム", en = "Custom", hk = "自訂"), modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp))
            Card(
                cornerRadius = 20.dp,
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                insideMargin = PaddingValues(0.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    ArrowPreference(
                        title = tr("自定义弹幕", ja = "カスタム弾幕", en = "Custom danmaku", hk = "自訂彈幕"),
                        onClick = { showCustomSheet = true }
                    )
                    if (recentList.isNotEmpty()) {
                        Text(
                            text = tr("最近使用", ja = "最近使用", en = "Recently used", hk = "最近使用"),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 2.dp)
                        )
                        recentList.forEach { recent ->
                            ArrowPreference(
                                title = recent,
                                onClick = { useDanmaku(recent) }
                            )
                        }
                    }
                }
            }
        }

        item {
            SmallTitle(text = tr("预置", ja = "プリセット", en = "Presets", hk = "預設"), modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp))
            Card(
                cornerRadius = 20.dp,
                modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth(),
                insideMargin = PaddingValues(0.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    presetItems.forEach { text ->
                        if (text == "憨憨放心飞\n出事自己背") {
                            ArrowPreference(title = text, onClick = { useImagePreset() })
                        } else {
                            ArrowPreference(title = text, onClick = { settingsUse(text) })
                        }
                    }
                }
            }
        }
    }

    CustomDanmakuSheet(
        show = showCustomSheet,
        onDismissRequest = { showCustomSheet = false },
        onConfirm = { input ->
            showCustomSheet = false
            useDanmaku(input)
        }
    )
}


internal fun LazyListScope.HandheldDanmakuSettingsItems(
    context: Context,
    settings: HandheldDanmakuSettings
) {
    // 小标题与该组首张卡片放同一 item（与手持弹幕页一致），避免 itemSpacing 把标题和列表拉开
    item {
        DanmakuSettingsSectionHeader(text = tr("基础设置", ja = "基本設定", en = "Basics", hk = "基本設定"))
        DanmakuSliderSettingCard(
            glyph = "Tt",
            title = tr("文字大小", ja = "文字サイズ", en = "Text size", hk = "文字大小"),
            value = settings.fontScale,
            valueRange = 0.6f..1.4f,
            onValueChange = { HandheldDanmakuSettingsPrefs.setFontScale(context, it) },
            onReset = { HandheldDanmakuSettingsPrefs.setFontScale(context, 1f) }
        )
    }
    item {
        DanmakuSliderSettingCard(
            glyph = "A",
            title = tr("滚动速度", ja = "スクロール速度", en = "Scroll speed", hk = "滾動速度"),
            value = settings.speedScale,
            valueRange = 0.2f..5f,
            centerValue = 1f,
            onValueChange = { HandheldDanmakuSettingsPrefs.setSpeedScale(context, it) },
            onReset = { HandheldDanmakuSettingsPrefs.setSpeedScale(context, 1f) }
        )
    }
    item {
        DanmakuTabsSettingCard(
            title = tr("弹幕模式", ja = "弾幕モード", en = "Danmaku mode", hk = "彈幕模式"),
            options = listOf(
                tr("静止", ja = "静止", en = "Static", hk = "靜止"),
                tr("滚动", ja = "スクロール", en = "Scroll", hk = "滾動"),
            ),
            selectedIndex = if (settings.motion == MOTION_STATIC) 0 else 1,
            onOptionSelected = { index ->
                HandheldDanmakuSettingsPrefs.setMotion(
                    context,
                    if (index == 0) MOTION_STATIC else MOTION_SCROLLING
                )
            }
        )
    }
    item {
        DanmakuSettingsSectionHeader(text = tr("颜色", ja = "色", en = "Color", hk = "顏色"))
        DanmakuRadioSettingCard(
            title = tr("黑底白字", ja = "黒地に白文字", en = "White on black", hk = "黑底白字"),
            selected = settings.colorScheme == HandheldDanmakuSettingsPrefs.ColorSchemeBlackBgWhiteText,
            onClick = {
                HandheldDanmakuSettingsPrefs.setColorScheme(
                    context,
                    HandheldDanmakuSettingsPrefs.ColorSchemeBlackBgWhiteText
                )
            },
            modifier = Modifier
        )
    }
    item {
        DanmakuRadioSettingCard(
            title = tr("白底黑字", ja = "白地に黒文字", en = "Black on white", hk = "白底黑字"),
            selected = settings.colorScheme == HandheldDanmakuSettingsPrefs.ColorSchemeWhiteBgBlackText,
            onClick = {
                HandheldDanmakuSettingsPrefs.setColorScheme(
                    context,
                    HandheldDanmakuSettingsPrefs.ColorSchemeWhiteBgBlackText
                )
            },
            modifier = Modifier
        )
    }
    item {
        DanmakuRadioSettingCard(
            title = tr("自定义", ja = "カスタム", en = "Custom", hk = "自訂"),
            selected = settings.colorScheme == HandheldDanmakuSettingsPrefs.ColorSchemeCustom,
            onClick = {
                HandheldDanmakuSettingsPrefs.setColorScheme(
                    context,
                    HandheldDanmakuSettingsPrefs.ColorSchemeCustom
                )
            },
            modifier = Modifier
        )
    }
    if (settings.colorScheme == HandheldDanmakuSettingsPrefs.ColorSchemeCustom) {
        item {
            DanmakuCustomPalettePicker(
                textColor = ComposeColor(settings.textColorArgb),
                backgroundColor = ComposeColor(settings.backgroundColorArgb),
                onTextColorChange = { HandheldDanmakuSettingsPrefs.setTextColorArgb(context, it.toArgb()) },
                onBackgroundColorChange = { HandheldDanmakuSettingsPrefs.setBackgroundColorArgb(context, it.toArgb()) }
            )
        }
    }
    item {
        DanmakuSettingsSectionHeader(text = tr("更多", ja = "その他", en = "More", hk = "更多"))
        DanmakuTabsSettingCard(
            title = tr("显示方向", ja = "表示方向", en = "Orientation", hk = "顯示方向"),
            options = listOf(
                tr("横屏", ja = "横向き", en = "Landscape", hk = "橫屏"),
                tr("竖屏", ja = "縦向き", en = "Portrait", hk = "豎屏"),
            ),
            selectedIndex = if (settings.orientation == ORIENTATION_LANDSCAPE) 0 else 1,
            onOptionSelected = { index ->
                HandheldDanmakuSettingsPrefs.setOrientation(
                    context,
                    if (index == 0) ORIENTATION_LANDSCAPE else ORIENTATION_PORTRAIT
                )
            }
        )
    }
    // 2026-12-02 用户要求「文字闪烁和加粗字体，做成白底黑字那种一行过的控件，不要并在一起」：
    // 原先是同一个 Row 里两张 weight(1f) 的并排卡，半宽导致标题和勾选挤在一起。
    // 现在各占一行，与上方「黑底白字 / 白底黑字 / 自定义」三张单行卡同一版式
    // （DanmakuRadioSettingCard 的 70dp 单行 + 右侧标记），视觉上连成一组。
    item {
        DanmakuCheckboxSettingCard(
            title = tr("文字闪烁", ja = "文字の点滅", en = "Text blink", hk = "文字閃爍"),
            checked = settings.blink,
            onCheckedChange = { HandheldDanmakuSettingsPrefs.setBlink(context, it) },
            modifier = Modifier
        )
    }
    item {
        DanmakuCheckboxSettingCard(
            title = tr("加粗字体", ja = "太字", en = "Bold text", hk = "加粗字體"),
            checked = settings.bold,
            onCheckedChange = { HandheldDanmakuSettingsPrefs.setBold(context, it) },
            modifier = Modifier
        )
    }
    item {
        DanmakuSliderSettingCard(
            glyph = "T",
            title = tr("文字抖动", ja = "文字の揺れ", en = "Text shake", hk = "文字抖動"),
            value = settings.shakeStrength,
            valueRange = 0f..1f,
            onValueChange = { HandheldDanmakuSettingsPrefs.setShakeStrength(context, it) },
            onReset = { HandheldDanmakuSettingsPrefs.setShakeStrength(context, 0f) }
        )
    }
}

@Composable

internal fun HandheldDanmakuPreviewSimulator(
    settings: HandheldDanmakuSettings,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val minScreenDp = min(configuration.screenWidthDp, configuration.screenHeightDp).dp
    val maxScreenDp = max(configuration.screenWidthDp, configuration.screenHeightDp).dp
    val landscapeAspect = (maxScreenDp.value / minScreenDp.value).coerceAtLeast(1f)

    val previewTexts = remember {
        listOf(
            "Hanser",
            "憨憨放心飞\n毛怪永相随",
            "憨憨奶瓶所指\n毛怪心之所向",
            "小天使",
            "好听",
            "好听好听",
            "憨色儿",
            "好快的cece",
            "憨憨放心飞\n出事自己背"
        )
    }
    val pagerState = rememberPagerState(pageCount = { previewTexts.size })

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val maxW = maxWidth
        var phoneHeight = (minScreenDp * 0.22f).coerceIn(140.dp, 240.dp)
        var phoneWidth = phoneHeight * landscapeAspect
        if (phoneWidth > maxW) {
            phoneWidth = maxW
            phoneHeight = phoneWidth / landscapeAspect
        }

        val scaleFactor = (phoneHeight.value / minScreenDp.value).coerceAtLeast(0.1f)
        val baseFontSizeSp = 180f * scaleFactor
        val baseSpeedDp = 280.dp * scaleFactor
        val gapDp = 255.dp * scaleFactor

        Box(
            modifier = Modifier
                .width(phoneWidth)
                .height(phoneHeight)
                .clip(RoundedCornerShape(28.dp))
                .background(MiuixTheme.colorScheme.surfaceContainer)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                DanmakuPreview(
                    text = previewTexts[page],
                    fontScale = settings.fontScale,
                    speedScale = settings.speedScale,
                    textColor = ComposeColor(settings.textColorArgb),
                    backgroundColor = ComposeColor(settings.backgroundColorArgb),
                    motion = settings.motion,
                    blink = settings.blink,
                    bold = settings.bold,
                    shakeStrength = settings.shakeStrength,
                    baseFontSizeSp = baseFontSizeSp,
                    baseSpeedDp = baseSpeedDp,
                    gapDp = gapDp,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable

internal fun DanmakuPreview(
    text: String,
    fontScale: Float,
    speedScale: Float,
    textColor: ComposeColor,
    backgroundColor: ComposeColor,
    motion: Int,
    blink: Boolean,
    bold: Boolean,
    shakeStrength: Float,
    baseFontSizeSp: Float,
    baseSpeedDp: androidx.compose.ui.unit.Dp,
    gapDp: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val displayText = remember(text, motion) {
        val raw = text.ifBlank { " " }
        if (motion == MOTION_SCROLLING) {
            raw.replace('\n', ' ').replace(Regex("\\s+"), " ").trim().ifBlank { " " }
        } else {
            raw
        }
    }

    val infinite = rememberInfiniteTransition(label = "danmakuPreviewEffects")
    val blinkAlpha by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(animation = tween(520, easing = LinearEasing)),
        label = "blinkAlpha"
    )
    val shakePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(680, easing = LinearEasing)),
        label = "shakePhase"
    )

    BoxWithConstraints(
        modifier = modifier.background(backgroundColor),
        contentAlignment = if (motion == MOTION_SCROLLING) Alignment.CenterStart else Alignment.Center
    ) {
        val screenWidthPx = with(density) { maxWidth.toPx() }

        val fontSize = remember(fontScale, baseFontSizeSp) { (baseFontSizeSp * fontScale).sp }
        val fontWeight = if (bold) FontWeight.Black else FontWeight.Bold
        val lineHeight = (fontSize.value * 1.05f).sp

        val textMeasurer = rememberTextMeasurer()
        val baseTextStyle = LocalTextStyle.current
        val textStyle = remember(baseTextStyle, fontSize, lineHeight, fontWeight) {
            baseTextStyle.merge(
                TextStyle(
                    fontSize = fontSize,
                    lineHeight = lineHeight,
                    fontWeight = fontWeight
                )
            )
        }
        val textWidthPx = remember(displayText, textStyle) {
            textMeasurer.measure(text = displayText, style = textStyle).size.width
        }

        val gapPx = with(density) { gapDp.toPx() }
        val speedPxPerSecond = with(density) { (baseSpeedDp * speedScale).toPx() }
        
        val cycleWidthPx = remember(textWidthPx, gapPx) {
            (textWidthPx.coerceAtLeast(0).toFloat() + gapPx + 1f).coerceAtLeast(1f)
        }
        val durationMillis = remember(cycleWidthPx, speedPxPerSecond) {
            if (cycleWidthPx <= 0f || speedPxPerSecond <= 0f) 1000
            else ((cycleWidthPx / speedPxPerSecond) * 1000f).roundToInt().coerceAtLeast(1)
        }

        val scrollAnim = remember { Animatable(0f) }
        val isScrolling = motion == MOTION_SCROLLING && cycleWidthPx > 0f
        LaunchedEffect(isScrolling, cycleWidthPx, durationMillis) {
            if (!isScrolling) {
                scrollAnim.snapTo(0f)
                return@LaunchedEffect
            }
            scrollAnim.snapTo(0f)
            while (true) {
                scrollAnim.animateTo(
                    targetValue = -cycleWidthPx,
                    animationSpec = tween(durationMillis = durationMillis, easing = LinearEasing)
                )
                scrollAnim.snapTo(0f)
            }
        }

        val shakeOffsetPx = with(density) { (6.dp * shakeStrength).toPx() } * sin(shakePhase * 6.283185307f)

        if (motion == MOTION_SCROLLING) {
            if (cycleWidthPx > 0f) {
                val count = kotlin.math.ceil(screenWidthPx / cycleWidthPx).toInt() + 2
                for (i in 0 until count) {
                    Text(
                        text = displayText,
                        color = textColor.copy(alpha = textColor.alpha * if (blink) blinkAlpha else 1f),
                        fontSize = fontSize,
                        lineHeight = lineHeight,
                        fontWeight = fontWeight,
                        textAlign = TextAlign.Center,
                        softWrap = false,
                        modifier = Modifier
                            .wrapContentWidth(unbounded = true)
                            .offset { IntOffset((scrollAnim.value + i * cycleWidthPx).roundToInt(), shakeOffsetPx.roundToInt()) }
                    )
                }
            }
        } else {
            Text(
                text = displayText,
                color = textColor.copy(alpha = textColor.alpha * if (blink) blinkAlpha else 1f),
                fontSize = fontSize,
                lineHeight = lineHeight,
                fontWeight = fontWeight,
                textAlign = TextAlign.Center,
                softWrap = false,
                modifier = Modifier
                    .wrapContentWidth(unbounded = true)
                    .offset { IntOffset(0, shakeOffsetPx.roundToInt()) }
            )
        }
    }
}


@Composable
internal fun DanmakuPresetCard(
    text: String,
    onUse: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        cornerRadius = 20.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )

            // 右侧按钮与标题之间固定 12dp（原来是 weight 硬挤、紧贴）
            Spacer(modifier = Modifier.width(12.dp))

            Surface(
                onClick = onUse,
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(width = 72.dp, height = 36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = tr("使用", ja = "使用", en = "Use", hk = "使用"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable

internal fun CustomDanmakuSheet(
    show: Boolean,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var input by rememberSaveable { mutableStateOf("") }

    // 每次打开时清空输入
    LaunchedEffect(show) {
        if (show) input = ""
    }

    val close = {
        keyboardController?.hide()
        focusManager.clearFocus()
        onDismissRequest()
    }

    val submit = {
        val value = input.trim()
        if (value.isEmpty()) {
            Toast.makeText(context, tr("请输入弹幕内容", ja = "弾幕の内容を入力してください", en = "Enter danmaku text", hk = "請輸入彈幕內容"), Toast.LENGTH_SHORT).show()
        } else {
            keyboardController?.hide()
            focusManager.clearFocus()
            onConfirm(value)
        }
    }

    // 内部 showSheet 用于走完关闭动画；外部 show 仍是唯一真源。
    var showSheet by remember { mutableStateOf(show) }
    LaunchedEffect(show) {
        showSheet = show
    }

    // 2026-12-19 用户「修复手持弹幕页点击自定义弹幕，返回取消了弹窗后无法再次呼出的问题」：
    // 此前 MgaideWindowDialog 的 onDismissRequest 与 WindowDialogBackGate 都只写内部
    // `showSheet = false`，外部 `showCustomSheet` 仍停在 true。用户按返回键关掉弹窗后再点
    // 「自定义弹幕」，外部值 true → true 没有变化，上面的 LaunchedEffect(show) 不会重跑，
    // showSheet 一直是 false → 弹窗再也弹不出来。现在三处关闭入口（取消键 / 点外部 /
    // 返回键）统一走 [close]：收键盘、清焦点、回调 onDismissRequest 让外部状态归位。
    MgaideWindowDialog(
        show = showSheet,
        title = tr("自定义弹幕", ja = "カスタム弾幕", en = "Custom danmaku", hk = "自訂彈幕"),
        onDismissRequest = close,
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate(onDismissRequest = close)
        MiuixIndicationProvider {
            // 不叠 imePadding：本 Activity 已 adjustResize，miuix DialogContent 也自带
            // imePadding，内容再让一次是重复补偿，首次弹键盘会「顶上去又掉回」。
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                TextField(
                    value = input,
                    onValueChange = { input = it },
                    label = tr("输入弹幕内容，支持换行", ja = "弾幕の内容を入力（改行可）", en = "Enter danmaku text, line breaks allowed", hk = "輸入彈幕內容，支援換行"),
                    useLabelAsPlaceholder = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .heightIn(min = 56.dp),
                    singleLine = false,
                    maxLines = 6,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                    cornerRadius = 20.dp,
                    colors = TextFieldDefaults.textFieldColors(
                        backgroundColor = MiuixTheme.colorScheme.surface,
                    )
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MgDialogTextButton(
                        text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                        onClick = close,
                        modifier = Modifier.weight(1f),
                    )
                    MgDialogTextButton(
                        text = tr("保存", ja = "保存", en = "Save", hk = "儲存"),
                        modifier = Modifier.weight(1f),
                        onClick = submit,
                        role = GlassDialogButtonRole.Primary,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable

internal fun DanmakuSettingsSheet(
    fontScale: Float,
    onFontScaleChange: (Float) -> Unit,
    speedScale: Float,
    onSpeedScaleChange: (Float) -> Unit,
    colorScheme: Int,
    onColorSchemeChange: (Int) -> Unit,
    textColor: ComposeColor,
    onTextColorChange: (ComposeColor) -> Unit,
    backgroundColor: ComposeColor,
    onBackgroundColorChange: (ComposeColor) -> Unit,
    orientation: Int,
    onOrientationChange: (Int) -> Unit,
    motion: Int,
    onMotionChange: (Int) -> Unit,
    blink: Boolean,
    onBlinkChange: (Boolean) -> Unit,
    bold: Boolean,
    onBoldChange: (Boolean) -> Unit,
    shakeStrength: Float,
    onShakeStrengthChange: (Float) -> Unit,
    onDismissRequest: () -> Unit
) {
    com.sennagiapp.mgaide.ui.home.TemplateActionSheet(
        title = tr("弹幕设置", ja = "弾幕設定", en = "Danmaku settings", hk = "彈幕設定"),
        leftIcon = MgaideIcons.Close,
        rightIcon = MgaideIcons.Ok,
        onDismissRequest = onDismissRequest,
        onLeftClick = onDismissRequest,
        onRightClick = onDismissRequest
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        DanmakuSettingsList(
            fontScale = fontScale,
            onFontScaleChange = onFontScaleChange,
            speedScale = speedScale,
            onSpeedScaleChange = onSpeedScaleChange,
            colorScheme = colorScheme,
            onColorSchemeChange = onColorSchemeChange,
            textColor = textColor,
            onTextColorChange = onTextColorChange,
            backgroundColor = backgroundColor,
            onBackgroundColorChange = onBackgroundColorChange,
            orientation = orientation,
            onOrientationChange = onOrientationChange,
            motion = motion,
            onMotionChange = onMotionChange,
            blink = blink,
            onBlinkChange = onBlinkChange,
            bold = bold,
            onBoldChange = onBoldChange,
            shakeStrength = shakeStrength,
            onShakeStrengthChange = onShakeStrengthChange
        )
    }
}

@Composable

internal fun DanmakuSettingsList(
    fontScale: Float,
    onFontScaleChange: (Float) -> Unit,
    speedScale: Float,
    onSpeedScaleChange: (Float) -> Unit,
    colorScheme: Int,
    onColorSchemeChange: (Int) -> Unit,
    textColor: ComposeColor,
    onTextColorChange: (ComposeColor) -> Unit,
    backgroundColor: ComposeColor,
    onBackgroundColorChange: (ComposeColor) -> Unit,
    orientation: Int,
    onOrientationChange: (Int) -> Unit,
    motion: Int,
    onMotionChange: (Int) -> Unit,
    blink: Boolean,
    onBlinkChange: (Boolean) -> Unit,
    bold: Boolean,
    onBoldChange: (Boolean) -> Unit,
    shakeStrength: Float,
    onShakeStrengthChange: (Float) -> Unit
) {
    val screenHeight = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp
    val maxHeight = minOf(520.dp, screenHeight * 0.75f)
    val listState = rememberLazyListState()
    val topStrength by remember(listState) { derivedStateOf { if (listState.canScrollBackward) 1f else 0f } }
    val bottomStrength by remember(listState) { derivedStateOf { if (listState.canScrollForward) 1f else 0f } }
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 220.dp, max = maxHeight)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 0.dp, bottom = 24.dp + navBarPadding)
        ) {
            item {
                DanmakuSettingsSectionHeader(text = tr("基础设置", ja = "基本設定", en = "Basics", hk = "基本設定"))
            }
            item {
                DanmakuSliderSettingCard(
                    glyph = "Tt",
                    title = tr("文字大小", ja = "文字サイズ", en = "Text size", hk = "文字大小"),
                    value = fontScale,
                    valueRange = 0.6f..1.4f,
                    onValueChange = onFontScaleChange,
                    onReset = { onFontScaleChange(1f) },
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
            item {
                DanmakuSliderSettingCard(
                    glyph = "A",
                    title = tr("滚动速度", ja = "スクロール速度", en = "Scroll speed", hk = "滾動速度"),
                    value = speedScale,
                    valueRange = 0.2f..5f,
                    centerValue = 1f,
                    onValueChange = onSpeedScaleChange,
                    onReset = { onSpeedScaleChange(1f) },
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
            item {
                DanmakuTabsSettingCard(
                    title = tr("弹幕模式", ja = "弾幕モード", en = "Danmaku mode", hk = "彈幕模式"),
                    options = listOf(
                tr("静止", ja = "静止", en = "Static", hk = "靜止"),
                tr("滚动", ja = "スクロール", en = "Scroll", hk = "滾動"),
            ),
                    selectedIndex = if (motion == MOTION_STATIC) 0 else 1,
                    onOptionSelected = { index ->
                        onMotionChange(
                            if (index == 0) MOTION_STATIC
                            else MOTION_SCROLLING
                        )
                    }
                )
            }
            item {
                DanmakuSettingsSectionHeader(text = tr("颜色", ja = "色", en = "Color", hk = "顏色"))
            }
            item {
                DanmakuRadioSettingCard(
                    title = tr("黑底白字", ja = "黒地に白文字", en = "White on black", hk = "黑底白字"),
                    selected = colorScheme == HandheldDanmakuSettingsPrefs.ColorSchemeBlackBgWhiteText,
                    onClick = { onColorSchemeChange(HandheldDanmakuSettingsPrefs.ColorSchemeBlackBgWhiteText) },
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
            item {
                DanmakuRadioSettingCard(
                    title = tr("白底黑字", ja = "白地に黒文字", en = "Black on white", hk = "白底黑字"),
                    selected = colorScheme == HandheldDanmakuSettingsPrefs.ColorSchemeWhiteBgBlackText,
                    onClick = { onColorSchemeChange(HandheldDanmakuSettingsPrefs.ColorSchemeWhiteBgBlackText) },
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
            item {
                DanmakuRadioSettingCard(
                    title = tr("自定义", ja = "カスタム", en = "Custom", hk = "自訂"),
                    selected = colorScheme == HandheldDanmakuSettingsPrefs.ColorSchemeCustom,
                    onClick = { onColorSchemeChange(HandheldDanmakuSettingsPrefs.ColorSchemeCustom) },
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
            if (colorScheme == HandheldDanmakuSettingsPrefs.ColorSchemeCustom) {
                item {
                    DanmakuCustomPalettePicker(
                        textColor = textColor,
                        backgroundColor = backgroundColor,
                        onTextColorChange = onTextColorChange,
                        onBackgroundColorChange = onBackgroundColorChange
                    )
                }
            }
            item {
                DanmakuSettingsSectionHeader(text = tr("更多", ja = "その他", en = "More", hk = "更多"))
            }
            item {
                DanmakuTabsSettingCard(
                    title = tr("显示方向", ja = "表示方向", en = "Orientation", hk = "顯示方向"),
                    options = listOf(
                tr("横屏", ja = "横向き", en = "Landscape", hk = "橫屏"),
                tr("竖屏", ja = "縦向き", en = "Portrait", hk = "豎屏"),
            ),
                    selectedIndex = if (orientation == ORIENTATION_LANDSCAPE) 0 else 1,
                    onOptionSelected = { index ->
                        onOrientationChange(
                            if (index == 0) ORIENTATION_LANDSCAPE else ORIENTATION_PORTRAIT
                        )
                    },
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
                ) {
                    DanmakuCheckboxSettingCard(
                        title = tr("文字闪烁", ja = "文字の点滅", en = "Text blink", hk = "文字閃爍"),
                        checked = blink,
                        onCheckedChange = onBlinkChange,
                        modifier = Modifier.weight(1f)
                    )
                    DanmakuCheckboxSettingCard(
                        title = tr("加粗字体", ja = "太字", en = "Bold text", hk = "加粗字體"),
                        checked = bold,
                        onCheckedChange = onBoldChange,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                DanmakuSliderSettingCard(
                    glyph = "T",
                    title = tr("文字抖动", ja = "文字の揺れ", en = "Text shake", hk = "文字抖動"),
                    value = shakeStrength,
                    valueRange = 0f..1f,
                    onValueChange = onShakeStrengthChange,
                    onReset = { onShakeStrengthChange(0f) },
                    modifier = Modifier.padding(vertical = 6.dp)
                )
            }
        }

    }
}

@Composable

internal fun DanmakuSettingsSectionHeader(text: String) {
    // 与手持弹幕页一致：miuix SmallTitle 左上角小标题
    SmallTitle(text = text, modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp))
}

@Composable

internal fun DanmakuSliderSettingCard(
    glyph: String,
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    centerValue: Float? = null,
    onValueChange: (Float) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .heightIn(min = 70.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ComposeColor.Gray.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = glyph,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 16.dp)
                )

                Surface(
                    onClick = onReset,
                    shape = CircleShape,
                    color = MiuixTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = MgaideIcons.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            MgSlider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                modifier = Modifier.fillMaxWidth(),
                height = 28.dp
            )
        }
    }
}

@Composable

internal fun DanmakuTabsSettingCard(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onOptionSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .heightIn(min = 86.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(10.dp))
            // 2026-11-23 工具页子页面 tab 统一换 miuix 玻璃 tab（有轨道 → 玻璃有轨道变体）。
            // 在卡片内部，拿不到顶栏背板，由 MgGlassTabRow 用页面底色兜底。
            //
            // 2026-12-02 用户要求「两个 tab 配色方案改成厦门页的打卡/收藏轨道 tab」：
            // 处境与厦门页完全一致 —— 这组 tab 也嵌在 `surfaceContainer`（卡片色）的卡里，
            // 默认配色（轨道 = 卡片色 / 滑块 = 背景色）会让轨道和身后卡面同色、糊成一片。
            // 反色后：轨道 = 背景色（能看出轨道轮廓）、滑块 = 卡片色（选中块像从卡面上浮起）。
            // 滑块与卡面同色后「选中」只剩文字能表达，故未选中文字弱化为
            // onSurfaceContainerVariant（miuix 字段，不是 Material 的 onSurfaceVariant）。
            MgGlassTabRow(
                tabs = options,
                selectedIndex = selectedIndex,
                onSelect = onOptionSelected,
                segmented = true,
                trackColor = MiuixTheme.colorScheme.background,
                indicatorColor = MiuixTheme.colorScheme.surfaceContainer,
                selectedContentColor = MiuixTheme.colorScheme.onSurface,
                contentColor = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            )
        }
    }
}

@Composable

internal fun DanmakuCustomPalettePicker(
    textColor: ComposeColor,
    backgroundColor: ComposeColor,
    onTextColorChange: (ComposeColor) -> Unit,
    onBackgroundColorChange: (ComposeColor) -> Unit
) {
    var targetIndex by rememberSaveable { mutableStateOf(0) }

    // 2026-12-19 用户「悬浮歌词页的轨道 tab 也像厦门页的一样从内嵌搬到外层吧，这个也有直角问题」。
    // 与厦门页打卡/收藏 tab 同一根因：miuix 的 GlassSegmentedTabRow 轨道按固定 Height=40dp 构造
    // GlassShape，嵌进带 padding 的卡内后实际布局高度与之不一致，shape 退化为直角矩形
    //（详见 GlassTabs.kt 的说明）。现照厦门页同款把 tab **外置**到卡片上方作为兄弟节点：
    // 不再被卡片 padding 改变布局尺寸，miuix 自带的 clip 正常生效 → 完整胶囊。
    // 配色同时撤回 12-02 的反色参数（轨道 = 背景 / 滑块 = 卡片），改走 MgGlassTabRow 全局默认
    //（miuix 主题自动用 miuix 原生 indicatorColor，其他主题实色 background）——与全 App 其他轨道 tab 一致。
    // 本组件被悬浮歌词页 + 手持弹幕页（两处）共用，三处同步生效。
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        MgGlassTabRow(
            tabs = listOf(
                tr("文本", ja = "文字", en = "Text", hk = "文字"),
                tr("背景", ja = "背景", en = "Background", hk = "背景")
            ),
            selectedIndex = targetIndex,
            onSelect = { targetIndex = it },
            segmented = true,
            modifier = Modifier.padding(horizontal = 4.dp),
        )

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
            cornerRadius = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 70.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = tr("调色板", ja = "カラーパレット", en = "Palette", hk = "調色板"),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 2026-11-23 同上：调色板「文本/背景」换玻璃有轨道变体。
                // 2026-12-19 已外置到卡片上方（见本函数开头说明），这里只剩调色板本体。
                val currentColor = if (targetIndex == 0) textColor else backgroundColor
                val onColorChanged: (ComposeColor) -> Unit = {
                    if (targetIndex == 0) onTextColorChange(it)
                    else onBackgroundColorChange(it)
                }

                MgColorPalette(
                    color = currentColor,
                    onColorChanged = onColorChanged,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable

internal fun DanmakuToggleSettingCard(
    title: String,
    leading: @Composable () -> Unit,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(70.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            leading()
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp),
                maxLines = 1
            )
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable

internal fun DanmakuColorSettingCard(
    title: String,
    color: ComposeColor,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(70.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 16.dp),
                maxLines = 1
            )
        }
    }
}

@Composable

internal fun DanmakuCheckPill(selected: Boolean) {
    MgCheckbox(
        checked = selected,
        onCheckedChange = null,
        modifier = Modifier.size(26.dp)
    )
}

@Composable

internal fun DanmakuRadioSettingCard(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(70.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Spacer(modifier = Modifier.weight(1f))
            DanmakuCheckPill(selected = selected)
        }
    }
}

@Composable

internal fun DanmakuCheckboxSettingCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = { onCheckedChange(!checked) },
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(70.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Spacer(modifier = Modifier.weight(1f))
            DanmakuCheckPill(selected = checked)
        }
    }
}

@Composable

internal fun TopFadeOverlay(
    modifier: Modifier = Modifier,
    height: androidx.compose.ui.unit.Dp = 52.dp,
    strength: Float = 1f
) {
    val alpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = strength.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "topFadeAlpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer { this.alpha = alpha }
            .background(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to MiuixTheme.colorScheme.surface,
                        0.3f to MiuixTheme.colorScheme.surface.copy(alpha = 0.65f),
                        0.65f to MiuixTheme.colorScheme.surface.copy(alpha = 0.25f),
                        1f to MiuixTheme.colorScheme.surface.copy(alpha = 0f)
                    )
                )
            )
    )
}
