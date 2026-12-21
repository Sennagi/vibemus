package com.sennagiapp.mgaide.ui.tools

import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import com.sennagiapp.mgaide.ui.theme.MgaideIcons

import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.rememberGlassBandBrush
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled

import android.content.Context
import android.os.VibratorManager
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.OpenInNew
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.graphics.RectangleShape

import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.utils.MiuixIndication
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import com.sennagiapp.mgaide.ui.components.BottomFadeOverlay
import com.sennagiapp.mgaide.ui.components.MgGlassTabRow
import com.sennagiapp.mgaide.ui.components.SecondaryPageContentTopPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHeight
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconButtonSize
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconSize
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarTitleFontSize
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarAnimatedTitle
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import android.app.Activity
import android.content.pm.PackageManager
import androidx.compose.material.icons.rounded.ChevronRight
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import androidx.compose.ui.input.nestedscroll.nestedScroll
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.icon.MiuixIcons

import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sennagiapp.mgaide.data.model.QqGroupItem
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.abs
import top.yukonga.miuix.kmp.theme.MiuixTheme


fun ComponentActivity.enableToolEdgeToEdge() {
    enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        window.isNavigationBarContrastEnforced = false
    }
    window.navigationBarColor = AndroidColor.TRANSPARENT
    window.statusBarColor = AndroidColor.TRANSPARENT
    WindowCompat.setDecorFitsSystemWindows(window, false)
}

fun openUrlInBrowser(context: Context, rawUrl: String): Boolean {
    val trimmed = rawUrl.trim()
    if (trimmed.isBlank()) return false
    val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
    val uri = runCatching { Uri.parse(normalized) }.getOrNull() ?: return false
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

enum class MapAppKind {
    Amap,
    Baidu
}

fun isMapAppInstalled(context: Context, kind: MapAppKind): Boolean {
    val pkg = when (kind) {
        MapAppKind.Amap -> "com.autonavi.minimap"
        MapAppKind.Baidu -> "com.baidu.BaiduMap"
    }
    val pm = context.packageManager
    return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
        runCatching {
            pm.getPackageInfo(pkg, android.content.pm.PackageManager.PackageInfoFlags.of(0))
            true
        }.getOrDefault(false)
    } else {
        @Suppress("DEPRECATION")
        runCatching {
            pm.getPackageInfo(pkg, 0)
            true
        }.getOrDefault(false)
    }
}

fun installedMapApps(context: Context): List<MapAppKind> {
    return listOf(MapAppKind.Amap, MapAppKind.Baidu).filter { isMapAppInstalled(context, it) }
}

private const val MapPi = 3.1415926535897932384626
private const val MapA = 6378245.0
private const val MapEe = 0.00669342162296594323

private fun outOfChina(lat: Double, lon: Double): Boolean {
    return lon < 72.004 || lon > 137.8347 || lat < 0.8293 || lat > 55.8271
}

private fun transformLat(x: Double, y: Double): Double {
    var ret =
        -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * sqrt(abs(x))
    ret += (20.0 * sin(6.0 * x * MapPi) + 20.0 * sin(2.0 * x * MapPi)) * 2.0 / 3.0
    ret += (20.0 * sin(y * MapPi) + 40.0 * sin(y / 3.0 * MapPi)) * 2.0 / 3.0
    ret += (160.0 * sin(y / 12.0 * MapPi) + 320.0 * sin(y * MapPi / 30.0)) * 2.0 / 3.0
    return ret
}

private fun transformLon(x: Double, y: Double): Double {
    var ret =
        300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * sqrt(abs(x))
    ret += (20.0 * sin(6.0 * x * MapPi) + 20.0 * sin(2.0 * x * MapPi)) * 2.0 / 3.0
    ret += (20.0 * sin(x * MapPi) + 40.0 * sin(x / 3.0 * MapPi)) * 2.0 / 3.0
    ret += (150.0 * sin(x / 12.0 * MapPi) + 300.0 * sin(x / 30.0 * MapPi)) * 2.0 / 3.0
    return ret
}

private fun wgs84ToGcj02(lat: Double, lon: Double): Pair<Double, Double> {
    if (outOfChina(lat, lon)) return lat to lon
    var dLat = transformLat(lon - 105.0, lat - 35.0)
    var dLon = transformLon(lon - 105.0, lat - 35.0)
    val radLat = lat / 180.0 * MapPi
    var magic = sin(radLat)
    magic = 1 - MapEe * magic * magic
    val sqrtMagic = sqrt(magic)
    dLat = (dLat * 180.0) / ((MapA * (1 - MapEe)) / (magic * sqrtMagic) * MapPi)
    dLon = (dLon * 180.0) / (MapA / sqrtMagic * cos(radLat) * MapPi)
    val mgLat = lat + dLat
    val mgLon = lon + dLon
    return mgLat to mgLon
}

fun openMapSearch(context: Context, kind: MapAppKind, query: String) {
    val trimmed = query.trim()
    if (trimmed.isBlank()) return
    val encoded = runCatching { Uri.encode(trimmed) }.getOrElse { trimmed }
    fun tryStart(intent: Intent): Boolean {
        return runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    val started = when (kind) {
        MapAppKind.Amap -> {
            val pkg = "com.autonavi.minimap"
            val poi = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("androidamap://poi?sourceApplication=mgaide&keywords=$encoded&dev=0")
            )
                .addCategory(Intent.CATEGORY_DEFAULT)
                .setPackage(pkg)

            val poiAlt = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("amapuri://poi?sourceApplication=mgaide&keywords=$encoded&dev=0")
            )
                .addCategory(Intent.CATEGORY_DEFAULT)
                .setPackage(pkg)

            val keywordNavi = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("androidamap://keywordNavi?sourceApplication=mgaide&keyword=$encoded&style=2")
            )
                .addCategory(Intent.CATEGORY_DEFAULT)
                .setPackage(pkg)

            tryStart(poi) || tryStart(poiAlt) || tryStart(keywordNavi) || run {
                val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded"))
                    .addCategory(Intent.CATEGORY_DEFAULT)
                    .setPackage(pkg)
                tryStart(geo)
            }
        }

        MapAppKind.Baidu -> {
            val scheme = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("baidumap://map/place/search?query=$encoded&src=mgaide")
            )
            scheme.setPackage("com.baidu.BaiduMap")
            tryStart(scheme) || run {
                val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded"))
                geo.setPackage("com.baidu.BaiduMap")
                tryStart(geo)
            }
        }
    }

    if (!started) {
        openMapChooser(
            context = context,
            uri = Uri.parse("geo:0,0?q=$encoded"),
            title = tr("选择地图", ja = "地図アプリを選択", en = "Choose a map app", hk = "選擇地圖")
        )
    }
}

fun openMapLocation(context: Context, kind: MapAppKind, latitude: Double, longitude: Double, label: String? = null) {
    val lat = latitude
    val lon = longitude
    val safeLabel = label?.trim().orEmpty()
    val encodedLabel = if (safeLabel.isBlank()) "" else runCatching { Uri.encode(safeLabel) }.getOrElse { safeLabel }
    val geoQuery = if (encodedLabel.isBlank()) "$lat,$lon" else "$lat,$lon($encodedLabel)"
    val geoUri = Uri.parse("geo:$lat,$lon?q=$geoQuery")

    fun tryStart(intent: Intent): Boolean {
        return runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    val started = when (kind) {
        MapAppKind.Amap -> {
            val pkg = "com.autonavi.minimap"
            val viewMap = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("androidamap://viewMap?sourceApplication=mgaide&lat=$lat&lon=$lon&dev=0${if (encodedLabel.isBlank()) "" else "&poiname=$encodedLabel"}")
            )
                .addCategory(Intent.CATEGORY_DEFAULT)
                .setPackage(pkg)
            tryStart(viewMap) || run {
                val geo = Intent(Intent.ACTION_VIEW, geoUri)
                    .addCategory(Intent.CATEGORY_DEFAULT)
                    .setPackage(pkg)
                tryStart(geo)
            }
        }

        MapAppKind.Baidu -> {
            val uri = Uri.parse(
                "baidumap://map/marker?location=$lat,$lon${if (encodedLabel.isBlank()) "" else "&title=$encodedLabel"}&src=mgaide"
            )
            val scheme = Intent(Intent.ACTION_VIEW, uri).setPackage("com.baidu.BaiduMap")
            tryStart(scheme) || run {
                val geo = Intent(Intent.ACTION_VIEW, geoUri).setPackage("com.baidu.BaiduMap")
                tryStart(geo)
            }
        }
    }

    if (!started) {
        openMapChooser(context = context, uri = geoUri, title = mapChooserTitle())
    }
}

fun openMapCoordinateNavi(context: Context, kind: MapAppKind, latitude: Double, longitude: Double) {
    val lat = latitude
    val lon = longitude
    val coordLabel = runCatching {
        "${String.format(Locale.US, "%.6f", lat)},${String.format(Locale.US, "%.6f", lon)}"
    }.getOrElse {
        "$lat,$lon"
    }
    val encodedLabel = runCatching { Uri.encode(coordLabel) }.getOrElse { coordLabel }

    fun tryStart(intent: Intent): Boolean {
        return runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        }.getOrDefault(false)
    }

    val started = when (kind) {
        MapAppKind.Amap -> {
            val (gcjLat, gcjLon) = wgs84ToGcj02(lat, lon)
            val pkg = "com.autonavi.minimap"
            val viewMap = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("androidamap://viewMap?sourceApplication=mgaide&lat=$gcjLat&lon=$gcjLon&dev=0&poiname=$encodedLabel")
            )
                .addCategory(Intent.CATEGORY_DEFAULT)
                .setPackage(pkg)
            tryStart(viewMap) || run {
                val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lon?q=$lat,$lon($encodedLabel)"))
                    .addCategory(Intent.CATEGORY_DEFAULT)
                    .setPackage(pkg)
                tryStart(geo)
            }
        }

        MapAppKind.Baidu -> {
            val pkg = "com.baidu.BaiduMap"
            val marker = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("baidumap://map/marker?location=$lat,$lon&title=$encodedLabel&coord_type=wgs84&src=mgaide")
            ).setPackage(pkg)
            tryStart(marker) || run {
                val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lon?q=$lat,$lon($encodedLabel)"))
                    .setPackage(pkg)
                tryStart(geo)
            }
        }
    }

    if (!started) {
        openMapChooser(
            context = context,
            uri = Uri.parse("geo:$lat,$lon?q=$lat,$lon"),
            title = mapChooserTitle()
        )
    }
}

fun openMapChooser(context: Context, uri: Uri, title: String = mapChooserTitle()) {
    runCatching {
        val chooser = Intent.createChooser(Intent(Intent.ACTION_VIEW, uri), title)
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}

@Composable
fun ToolExternalLinkCard(
    displayText: String,
    url: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val context = LocalContext.current
    val clickHandler: () -> Unit = onClick ?: { openUrlInBrowser(context, url) }
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = enabled) { clickHandler() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingContent != null) {
                leadingContent()
                Spacer(modifier = Modifier.width(10.dp))
            }
            Text(
                text = displayText,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(10.dp))
            if (trailingContent != null) {
                trailingContent()
            } else {
                Icon(
                    imageVector = Icons.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * 延迟加载内容，避免页面进入动画期间因重内容组合导致卡顿。
 * miuix-nav push 动画约 500ms，默认延迟 350ms 让动画先跑完大部分。
 */
@Composable
fun DeferredContent(
    delayMillis: Long = 350L,
    content: @Composable () -> Unit
) {
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(delayMillis)
        ready = true
    }
    if (ready) {
        content()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ToolPageWrapper(
    title: String,
    showTitle: Boolean = true,
    onBack: () -> Unit,
    onTopBarDoubleTap: (() -> Unit)? = null,
    actions: (@Composable (topBarIconButtonColor: Color) -> Unit)? = null,
    showTabs: Boolean = false,
    tabOptions: List<String> = emptyList(),
    selectedTabIndex: Int = 0,
    onTabSelected: (Int) -> Unit = {},
    enableBounceOverscroll: Boolean = true,
    topBarBottomContent: (@Composable () -> Unit)? = null,
    blurListState: LazyListState? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val topBarIconButtonColor = MiuixTheme.colorScheme.surfaceContainer
    val scrollBehavior = MiuixScrollBehavior()
    val topBarTapModifier =
        Modifier.pointerInput(onTopBarDoubleTap) {
            detectTapGestures(
                onTap = { },
                onDoubleTap = { onTopBarDoubleTap?.invoke() }
            )
        }

    // 顶栏动态模糊
    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    val enableBlur = advancedMaterial && blurListState != null
    val backgroundColor = MiuixTheme.colorScheme.surface
    val backdrop = if (enableBlur) rememberLayerBackdrop(backgroundColor = backgroundColor) else null
    var listScrollY by remember { mutableIntStateOf(0) }
    if (enableBlur && blurListState != null) {
        LaunchedEffect(blurListState) {
            snapshotFlow { blurListState.firstVisibleItemScrollOffset }
                .collect { listScrollY = it }
        }
    }
    val blurAlpha = if (enableBlur) {
        if (listScrollY < 50) 0f else ((listScrollY - 50) / 50f).coerceIn(0f, 0.7f)
    } else 0f
    // 顶栏压色：叠的是页面底色本身（半透明 SrcOver），不再按深浅叠白/黑。
    // 原来浅色用 White@0.7、深色用 Black@0.7：那层会把顶栏整体提亮/压暗，和页面底色差一档
    // （2026-11-02 用户口径：底栏/过渡态「偏白」，工具页顶栏同一批问题）。
    val topBarColor = if (enableBlur && listScrollY >= 50) {
        backgroundColor.copy(alpha = ((listScrollY - 50) / 50f).coerceIn(0f, 0.7f))
    } else backgroundColor
    val topAppBarColors = BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(backgroundColor.copy(alpha = blurAlpha), BlurBlendMode.SrcOver)
        ),
        brightness = 0f, contrast = 1f, saturation = 1.2f
    )

    CompositionLocalProvider(LocalIndication provides MiuixIndication(MiuixTheme.colorScheme.onBackground)) {
        Scaffold(
            containerColor = backgroundColor,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                // 2026-11-23 用户反馈「很多子页面右上角的那些按钮没有被改造，现在好像只有
                // 厦门页是对的，上滑时会有新版 miuix 的特性」：
                // ToolPageWrapper 是工具页子页面的公共外壳，之前仍是旧 TopAppBar +
                // textureBlur，导致整批页面（不只这一个）都缺新版顶栏特性。
                // 这里换成 GlassTopAppBar 后，所有走本封装的页面一次性到位。
                GlassTopAppBar(
                    title = if (showTitle) title else "",
                    // 内容滚动判定（齐 miuix glass 指南 5.4）：blurListState 可为空，
                    // 那时只能靠 scrollBehavior 的滚动量兜底。
                    isContentScrolled = com.sennagiapp.mgaide.ui.components.rememberIsContentScrolled(
                        blurListState, scrollBehavior,
                    ),
                    largeTitle = if (showTitle) title else "",
                    expandable = true,
                    backdrop = if (enableBlur) backdrop else null,
                    scrollBehavior = scrollBehavior,
                    progressiveBlur = enableBlur,
                    bandBrush = rememberGlassBandBrush(),
                    bandOverhang = GlassTopAppBarDefaults.BandOverhang,
                    defaultWindowInsetsPadding = false, // 关掉横向挖孔避让（横屏顶栏右移，含展开菜单按钮等顶栏内容）
                    navigationIcon = {
                        GlassIconButton(
                            modifier = Modifier.then(topBarTapModifier),
                            onClick = { onBack() },
                        ) {
                            Icon(
                                imageVector = MgaideIcons.ChevronBackward,
                                contentDescription = tr("返回", ja = "戻る", en = "Back", hk = "返回"),
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    },
                    actions = {
                        if (actions != null) {
                            Box(
                                modifier = Modifier.then(topBarTapModifier),
                                contentAlignment = Alignment.Center
                            ) {
                                actions(topBarIconButtonColor)
                            }
                        } else {
                            Box(modifier = Modifier.then(topBarTapModifier))
                        }
                    },
                    bottomContent = {
                        // 2026-12-14：标出顶栏槽位 + 透出顶栏自己的 isContentScrolled —— 让本壳所有
                        // 子页的顶部玻璃 tab 上滑后淡入 miuix 阴影（见 GlassTabs 的 LocalTabTopBarScrolled）。
                        androidx.compose.runtime.CompositionLocalProvider(
                            com.sennagiapp.mgaide.ui.components.LocalTabTopBarScrolled provides
                                com.sennagiapp.mgaide.ui.components.rememberIsContentScrolled(
                                    blurListState, scrollBehavior,
                                ),
                        ) {
                        if (showTabs) {
                            // 2026-11-23 工具页子页面 tab 统一换 miuix 玻璃 tab。
                            // 原来是无轨道的 ToolTopTextTabs → 玻璃无轨道变体。
                            // 注意：这里已换成 GlassTopAppBar，理论上槽位内会自动继承顶栏
                            // 采样背板；但显式传本页 backdrop 更稳（兜底逻辑仍在）。
                            MgGlassTabRow(
                                tabs = tabOptions,
                                selectedIndex = selectedTabIndex,
                                onSelect = onTabSelected,
                                backdrop = backdrop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            )
                        }
                        topBarBottomContent?.invoke()
                        }
                    }
                )
            }
        ) { innerPadding ->
            if (enableBounceOverscroll) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .then(if (enableBlur && backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                        .overScrollVertical()
                        .scrollEndHaptic()
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .zIndex(1f)
                ) {
                    content()
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .then(if (enableBlur && backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                        .nestedScroll(scrollBehavior.nestedScrollConnection)
                        .zIndex(1f)
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun GroupRowCard(
    item: QqGroupItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    joinEnabledOverride: Boolean? = null,
    avatarGray: Boolean = false,
    clickableEnabled: Boolean = true
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp
    ) {
        GroupRow(
            item = item,
            onClick = onClick,
            joinEnabledOverride = joinEnabledOverride,
            avatarGray = avatarGray,
            clickableEnabled = clickableEnabled,
        )
    }
}

/** 群聊行内容（不含外层 Card），供融合型卡片直接嵌入。 */
@Composable
fun GroupRow(
    item: QqGroupItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    joinEnabledOverride: Boolean? = null,
    avatarGray: Boolean = false,
    clickableEnabled: Boolean = true
) {
    val context = LocalContext.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = clickableEnabled) { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        val avatarUrl = item.cleanedAvatarUrl()
        val name = item.cleanedName().ifBlank {
            tr("未命名群聊", ja = "名称未設定のグループ", en = "Untitled group", hk = "未命名群聊")
        }
        val firstChar = name.trim().firstOrNull()?.toString().orEmpty()

        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(avatarUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MiuixTheme.colorScheme.surfaceContainer)
                    .alpha(if (avatarGray) 0.35f else 1f),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MiuixTheme.colorScheme.surfaceContainer)
                    .alpha(if (avatarGray) 0.35f else 1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = firstChar,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 16.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val desc = item.cleanedDescription()
            if (desc.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = desc,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        val link = item.cleanedGroupLink()
        val joinEnabled = joinEnabledOverride ?: !link.isNullOrBlank()
        JoinButton(
            enabled = joinEnabled,
            onClick = {
                if (!link.isNullOrBlank()) openGroupLinkInQq(context, link)
            },
            modifier = Modifier
                .padding(start = 10.dp, top = 8.dp)
        )
    }
}

@Composable
fun JoinButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (enabled) {
        Surface(
            onClick = onClick,
            enabled = true,
            shape = RoundedCornerShape(18.dp),
            color = MiuixTheme.colorScheme.surface,
            modifier = modifier
                .height(32.dp)
                .width(46.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MiuixTheme.colorScheme.surface,
            modifier = modifier
                .height(32.dp)
                .width(46.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

fun openGroupLinkInQq(context: Context, rawLink: String): Boolean {
    val link = rawLink.trim()
    val joinUri = buildQqJoinUriOrNull(link)
    if (joinUri != null) {
        val intent = Intent(Intent.ACTION_VIEW, joinUri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        if (tryStartActivity(context, intent, preferPackages = qqPackages(context))) return true
    }

    val httpsUri = runCatching { Uri.parse(link) }.getOrNull() ?: return false
    
    // Check if the link is just a group number (all digits)
    if (link.all { it.isDigit() }) {
        val groupUin = link
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("mqqapi://card/show_pslcard?src_type=internal&version=1&uin=$groupUin&card_type=group&source=qrcode"))
        if (tryStartActivity(context, intent, preferPackages = qqPackages(context))) return true
    }

    val qqIntent = Intent(Intent.ACTION_VIEW, httpsUri).apply { addCategory(Intent.CATEGORY_BROWSABLE) }
    if (tryStartActivity(context, qqIntent, preferPackages = qqPackages(context))) return true

    val fallback = Intent(Intent.ACTION_VIEW, httpsUri).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
    }
    return tryStartActivity(context, fallback)
}

fun buildQqJoinUriOrNull(link: String): Uri? {
    val trimmed = link.trim()
    if (trimmed.startsWith("mqqopensdkapi://", ignoreCase = true)) return Uri.parse(trimmed)
    if (trimmed.startsWith("mqqapi://", ignoreCase = true)) return Uri.parse(trimmed)
    if (trimmed.startsWith("mqqwpa://", ignoreCase = true)) return Uri.parse(trimmed)

    val parsed = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return null
    val kFromQuery = parsed.getQueryParameter("k")?.trim().orEmpty()
    val kFromPath = if (kFromQuery.isBlank() && parsed.host?.contains("qm.qq.com", ignoreCase = true) == true) {
        val segments = parsed.pathSegments
        if (segments.size >= 2 && segments[0].equals("q", ignoreCase = true)) segments[1].trim() else ""
    } else {
        ""
    }
    val k = (kFromQuery.ifBlank { kFromPath }).trim()
    if (k.isBlank()) return null

    val url =
        "https://qm.qq.com/cgi-bin/qm/qr?from=app&p=android&k=$k"
    val encoded = Uri.encode(url)
    return Uri.parse("mqqopensdkapi://bizAgent/qm/qr?url=$encoded")
}

fun qqPackages(context: Context): List<String> {
    val candidates = listOf(
        "com.tencent.mobileqq",
        "com.tencent.tim",
        "com.tencent.qqlite",
        "com.tencent.minihd.qq"
    )
    val pm = context.packageManager
    return candidates.filter { pkg ->
        runCatching { pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES); true }.getOrDefault(false)
    }
}

fun tryStartActivity(
    context: Context,
    intent: Intent,
    preferPackages: List<String> = emptyList()
): Boolean {
    val base = Intent(intent).apply {
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    if (preferPackages.isNotEmpty()) {
        for (pkg in preferPackages) {
            val packaged = Intent(base).setPackage(pkg)
            if (runCatching { context.startActivity(packaged); true }.getOrDefault(false)) return true
        }
    }

    return runCatching { context.startActivity(base); true }.getOrDefault(false)
}

/**
 * 地图选择弹窗标题。
 * 默认参数不能直接写 tr()（默认值求值时机不可控），统一走这个函数现取。
 */
internal fun mapChooserTitle(): String =
    tr("选择地图", ja = "地図アプリを選択", en = "Choose a map app", hk = "選擇地圖")
