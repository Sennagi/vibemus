package com.sennagiapp.mgaide.ui.settings

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.components.BackDismissCascadingListPopup
import kotlin.math.roundToInt
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.widget.MusicWidgetCore
import com.sennagiapp.mgaide.widget.WidgetStyleStore
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Text
import com.sennagiapp.mgaide.ui.components.MgGlassDropdownPreference
import com.sennagiapp.mgaide.ui.components.LocalSecondaryPageBackdrop
import top.yukonga.miuix.kmp.overlay.OverlayCascadingListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 预览卡固定物理宽度：与真机 4×2 组件同量级，平板也不跟着屏宽放大。 */
private val WidgetPreviewMaxWidth = 340.dp

/** 4×2 组件预览统一宽高比 */
private const val WidgetPreviewRatio4x2 = 2.15f

/** 翻转卡模糊出血：RenderEffect 会裁到图层边界 */
private val WidgetPreviewBlurBleed = 8.dp

/** 说明文字 / 适应布局选择器与预览卡共用一条列宽 */
private data class WidgetGalleryEntry(
    val key: String,
    val ratio: Float,
    val title: String,
    val stateKey: String,
    val compact: Boolean = false,
)

/**
 * 设置 - 小部件：照 NexioSchedule 的 WidgetIntroScreen 复刻的五页画廊。
 *
 * 播放 / 歌词 / 快捷三张标准 + 播放 / 快捷两张紧凑，左右滑动带翻转；
 * 下方是跑动指示器、一张融合设置卡（深浅模式 / 字号 / 背景模式 / 适应布局），
 * 再下面是「添加到桌面」的纯说明卡片。外观改动一次写到三种小部件，桌面与预览同步。
 */
@Composable
internal fun SettingsWidgetsScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    // 2026-12-12 用户「小部件只留下"MG Aide音乐"和"MG Aide快捷…"(2×2那个)就行了。
    // 然后这俩都关系是手机和平板专用是关系。所以小部件页里，要坚持是手机还是大屏
    // 去显示对应的小部件」：
    //
    // 只保留两个物理小部件 —— 手机 4×2（播放控制）、平板 2×1（播放控制(Pad)），
    // 并且**本页按当前设备只展示对应的那一个**。判据与播放界面「平板横屏」同源：
    // 短边 ≥ 600dp 即大屏（不能用 smallestScreenWidthDp —— 平板竖屏也算大屏，
    // 而本页要的是"这台设备该用哪个小部件"，与横竖屏无关，所以直接看短边）。
    val isLargeScreen = LocalConfiguration.current.smallestScreenWidthDp >= 600
    val pages = remember(isLargeScreen) {
        if (isLargeScreen) {
            listOf(
                WidgetGalleryEntry(
                    WidgetStyleStore.KEY_PLAYER,
                    2f,
                    tr("播放控制(Pad)", ja = "再生コントロール(Pad)", en = "Playback control (Pad)", hk = "播放控制(Pad)"),
                    "player_pad",
                    compact = true,
                ),
            )
        } else {
            listOf(
                WidgetGalleryEntry(
                    WidgetStyleStore.KEY_PLAYER,
                    WidgetPreviewRatio4x2,
                    tr("播放控制", ja = "再生コントロール", en = "Playback control", hk = "播放控制"),
                    "player",
                ),
            )
        }
    }
    val pagerState = rememberPagerState(pageCount = { pages.size })

    // 外观变更计数：融合列表改档后自增，逼五页重读（key 不变只靠 remember 刷不出来）
    var appearanceRevision by remember { mutableIntStateOf(0) }

    var layoutMode by remember { mutableIntStateOf(WidgetStyleStore.loadLayoutMode(context)) }
    val layoutLabels = listOf(
        tr("标准", ja = "標準", en = "Standard", hk = "標準"),
        "4×6",
        "4×7",
        tr("4×6 无字", ja = "4×6 文字なし", en = "4×6 no text", hk = "4×6 無字"),
        tr("4×7 无字", ja = "4×7 文字なし", en = "4×7 no text", hk = "4×7 無字"),
    )

    // 融合列表的当前外观：从任一槽位读（saveAppearanceToAll 保证三种一致），以 player 为准
    val baseStyle = remember(appearanceRevision) {
        WidgetStyleStore.loadStyle(context, WidgetStyleStore.KEY_PLAYER)
    }
    var themeMode by remember(appearanceRevision) { mutableStateOf(baseStyle.themeMode) }
    var textScale by remember(appearanceRevision) { mutableStateOf(baseStyle.textScale) }
    var backgroundMode by remember(appearanceRevision) { mutableStateOf(baseStyle.backgroundMode) }
    val textScaleLabels = listOf("80%", "85%", "90%", "95%", "100%", "105%", "110%", "115%", "120%", "125%", "130%", "135%", "140%")

    // 外观落到磁盘并刷新桌面：一次写三种，改字号/深浅/背景/布局都走这里
    fun applyAppearance(
        mode: Int = layoutMode,
        theme: WidgetStyleStore.ThemeMode = themeMode,
        scale: Float = textScale,
        bg: WidgetStyleStore.BackgroundMode = backgroundMode,
    ) {
        layoutMode = mode
        themeMode = theme
        textScale = scale
        backgroundMode = bg
        WidgetStyleStore.saveLayoutMode(context, mode)
        WidgetStyleStore.saveAppearanceToAll(context, theme, scale, bg)
        appearanceRevision++
        // 合成多尺寸背景是重活，别占主线程；桌面刷新自己吞异常
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launch {
            MusicWidgetCore.refreshAll(context)
        }
    }

    val title = remember(appearanceRevision) { MusicWidgetCore.stateTitle(context) }
    val cover by produceState<ImageBitmap?>(null, appearanceRevision) {
        value = withContext(Dispatchers.IO) {
            MusicWidgetCore.cachedCover(context)?.asImageBitmap()
        }
    }

    Box(Modifier.fillMaxSize()) {
        SettingsSecondaryPage(
            title = tr("小部件", ja = "ウィジェット", en = "Widgets", hk = "小組件"),
            onBack = onBack,
            showLargeTitle = true,
        ) {
            item {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    // 预览卡与说明列共用同一条 340dp 限宽；只有可用宽度不足时才收敛
                    val availableWidth = maxWidth - 32.dp
                    val previewWidth = if (availableWidth < WidgetPreviewMaxWidth) {
                        availableWidth.coerceAtLeast(160.dp)
                    } else {
                        WidgetPreviewMaxWidth
                    }
                    val previewHeight = previewWidth / WidgetPreviewRatio4x2
                    val slotWidth = previewWidth + WidgetPreviewBlurBleed * 2
                    val slotHeight = previewHeight + WidgetPreviewBlurBleed * 2

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(slotHeight + 24.dp),
                        contentPadding = PaddingValues(
                            horizontal = ((maxWidth - slotWidth) / 2).coerceAtLeast(0.dp)
                        ),
                        pageSpacing = 8.dp,
                        beyondViewportPageCount = 1,
                        verticalAlignment = Alignment.CenterVertically,
                    ) { page ->
                        val spec = pages[page]
                        // 紧凑规格按真实落点给预览：2×1 是横条、1×1 是正方形
                        val pagePreviewWidth = if (spec.compact) previewWidth * 0.58f else previewWidth
                        val pagePreviewHeight = when {
                            spec.compact && spec.ratio <= 1f -> pagePreviewWidth
                            spec.compact -> pagePreviewWidth / 2f
                            else -> pagePreviewWidth / WidgetPreviewRatio4x2
                        }
                        val position = pagerState.currentPage + pagerState.currentPageOffsetFraction
                        val offset = (position - page).coerceIn(-1f, 1f)
                        val absOffset = abs(offset)
                        val blurProgress = ((absOffset - 0.12f) / 0.88f).coerceIn(0f, 1f)

                        val pageStyle = remember(spec.stateKey, appearanceRevision) {
                            WidgetStyleStore.loadStyle(context, spec.key)
                        }
                        val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
                        val pageDark = remember(pageStyle.themeMode, cover) {
                            when (pageStyle.themeMode) {
                                WidgetStyleStore.ThemeMode.DARK -> true
                                WidgetStyleStore.ThemeMode.LIGHT -> false
                                WidgetStyleStore.ThemeMode.FOLLOW_PLAYER ->
                                    WidgetStyleStore.resolvePlayerThemeDark(context, systemDark)
                                WidgetStyleStore.ThemeMode.FOLLOW_SYSTEM -> cover?.let { image ->
                                    runCatching {
                                        WidgetStyleStore.measureLightness(image.asAndroidBitmap())
                                            ?.let { light -> !light }
                                    }.getOrNull()
                                } ?: systemDark
                            }
                        }

                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(slotWidth)
                                    .height(slotHeight)
                                    .graphicsLayer {
                                        cameraDistance = 48f * density
                                        rotationY = -offset * 56f
                                        val scale = 1f - 0.2f * absOffset
                                        scaleX = scale
                                        scaleY = scale
                                    }
                                    .then(
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurProgress > 0.01f) {
                                            Modifier.blur((blurProgress * 8f).dp)
                                        } else Modifier
                                    )
                                    .padding(WidgetPreviewBlurBleed),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier.size(pagePreviewWidth, pagePreviewHeight)
                                ) {
                                    WidgetPreview(
                                        widgetKey = spec.key,
                                        style = pageStyle,
                                        dark = pageDark,
                                        title = title ?: tr("歌曲名", ja = "曲名", en = "Song title", hk = "歌曲名"),
                                        isPlaying = true,
                                        cover = cover,
                                        layoutMode = layoutMode,
                                        compact = spec.compact,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(4.dp))
                    WidgetPagerIndicator(pagerState = pagerState, pageCount = pages.size)
                    Spacer(Modifier.height(24.dp))
                }
            }

            // 融合型列表：深浅模式 / 字号 / 背景模式 / 适应布局，一次写到三种小部件
            item {
                Card(
                    cornerRadius = 20.dp,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    insideMargin = PaddingValues(0.dp),
                ) {
                    Column(Modifier.fillMaxWidth()) {
                        WidgetSettingDropdownRow(
                            title = tr("深浅模式", ja = "ダーク／ライト", en = "Color mode", hk = "深淺模式"),
                            summary = tr("组件界面的深浅色，跟随 = 使用系统设置", ja = "ウィジェットの配色。 Follow = システム設定に従う", en = "Widget color scheme. Follow = use system setting", hk = "組件介面的深淺色，跟隨 = 使用系統設定"),
                            valueText = themeModeLabel(themeMode),
                            options = WidgetStyleStore.ThemeMode.entries.map { it to themeModeLabel(it) },
                            onPick = { applyAppearance(theme = it) },
                        )
                        // 2026-12-13 用户「平板时的小部件设置页不需要显示字号和适应布局的选项」：
                        // 平板那张 2×1 紧凑小部件不做字号/留白调节，这两项只在手机显示。
                        if (!isLargeScreen) {
                            WidgetSettingDropdownRow(
                                title = tr("字号", ja = "文字サイズ", en = "Text size", hk = "字號"),
                                summary = tr("组件文字大小，与播放界面独立", ja = "ウィジェットの文字サイズ。再生画面とは独立", en = "Widget text size, independent of the player", hk = "組件文字大小，與播放介面獨立"),
                                valueText = textScaleLabels[
                                    (((textScale - 0.8f) / 0.05f).roundToInt()).coerceIn(0, textScaleLabels.lastIndex)
                                ],
                                options = textScaleLabels.indices.map { i -> i to textScaleLabels[i] },
                                onPick = { applyAppearance(scale = 0.8f + it * 0.05f) },
                            )
                        }
                        WidgetSettingDropdownRow(
                            title = tr("背景模式", ja = "背景モード", en = "Background", hk = "背景模式"),
                            summary = tr("与播放界面同款：模糊封面 / 取色流光 / 彩色流光", ja = "再生画面と同じ：ぼかしカバー / 取色流光 / カラフル流光", en = "Same as the player: blurred cover / tone glow / colorful glow", hk = "與播放介面同款：模糊封面 / 取色流光 / 彩色流光"),
                            valueText = backgroundModeLabel(backgroundMode),
                            options = WidgetStyleStore.BackgroundMode.entries.map { it to backgroundModeLabel(it) },
                            onPick = { applyAppearance(bg = it) },
                        )
                        if (!isLargeScreen) {
                            WidgetSettingDropdownRow(
                                title = tr("小组件适应布局", ja = "レイアウトに合わせる", en = "Fit layout", hk = "小組件適應佈局"),
                                summary = tr("按桌面格子调整卡片上下留白", ja = "ホーム画面のグリッドに合わせて余白を調整", en = "Adjust card padding to fit the home grid", hk = "按桌面格子調整卡片上下留白"),
                                valueText = layoutLabels[layoutMode.coerceIn(0, layoutLabels.lastIndex)],
                                options = layoutLabels.indices.map { it to layoutLabels[it] },
                                onPick = { applyAppearance(mode = it) },
                            )
                        }
                    }
                }
            }

            // 添加到桌面：纯说明，不可点
            item {
                Card(
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = tr("添加到桌面", ja = "ホーム画面に追加", en = "Add to home screen", hk = "添加到桌面"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = MiuixTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = tr("长按桌面空白处 → 小部件 → 找到「MG Aide」，拖到桌面即可。", ja = "ホーム画面の空き場所を長押し → ウィジェット → 「MG Aide」を見つけて拖曳してください。", en = "Long-press an empty spot → Widgets → find MG Aide and drag it to the home screen.", hk = "長按桌面空白處 → 小部件 → 找到「MG Aide」，拖到桌面即可。"),
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/** 跑动胶囊指示器：当前页拉长，滑动时连续收放，点一下跳页。 */
@Composable
private fun WidgetPagerIndicator(pagerState: androidx.compose.foundation.pager.PagerState, pageCount: Int) {
    val scope = rememberCoroutineScope()
    val activeColor = MiuixTheme.colorScheme.primary
    val inactiveColor = MiuixTheme.colorScheme.onSurfaceVariantActions.copy(alpha = 0.12f)
    val dot = 6.dp
    val gap = 6.dp
    val stretch = 12.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
            .pointerInput(pageCount) {
                detectTapGestures { offset ->
                    val dotPx = dot.toPx()
                    val gapPx = gap.toPx()
                    val stretchPx = stretch.toPx()
                    val position = pagerPosition(pagerState, pageCount)
                    var left = (size.width - indicatorWidth(pageCount, position, dotPx, gapPx, stretchPx)) / 2f
                    for (index in 0 until pageCount) {
                        val width = dotPx + stretchPx * indicatorWeight(index, position)
                        if (offset.x >= left && offset.x <= left + width) {
                            if (index != pagerState.currentPage) {
                                scope.launch { pagerState.animateScrollToPage(index) }
                            }
                            break
                        }
                        left += width + gapPx
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val dotPx = dot.toPx()
            val gapPx = gap.toPx()
            val stretchPx = stretch.toPx()
            val position = pagerPosition(pagerState, pageCount)
            var left = (size.width - indicatorWidth(pageCount, position, dotPx, gapPx, stretchPx)) / 2f
            val centerY = size.height / 2f
            for (index in 0 until pageCount) {
                val weight = indicatorWeight(index, position)
                val width = dotPx + stretchPx * weight
                drawRoundRect(
                    color = lerp(inactiveColor, activeColor, weight),
                    topLeft = Offset(left, centerY - dotPx / 2f),
                    size = Size(width, dotPx),
                    cornerRadius = CornerRadius(dotPx / 2f),
                )
                left += width + gapPx
            }
        }
    }
}

private fun pagerPosition(
    pagerState: androidx.compose.foundation.pager.PagerState,
    pageCount: Int,
): Float = (pagerState.currentPage + pagerState.currentPageOffsetFraction)
    .coerceIn(0f, (pageCount - 1).coerceAtLeast(0).toFloat())

private fun indicatorWeight(index: Int, position: Float): Float =
    (1f - abs(position - index)).coerceIn(0f, 1f)

private fun indicatorWidth(
    pageCount: Int,
    position: Float,
    dotPx: Float,
    gapPx: Float,
    stretchPx: Float,
): Float {
    if (pageCount <= 0) return 0f
    var total = gapPx * (pageCount - 1)
    for (index in 0 until pageCount) {
        total += dotPx + stretchPx * indicatorWeight(index, position)
    }
    return total
}

/** 小部件状态档位文案：按当前应用语言取，避免 enum label 缓存导致切语言不刷新。 */
private fun widgetLabel(zh: String, ja: String, en: String, hk: String): String = tr(zh, ja = ja, en = en, hk = hk)

private fun themeModeLabel(mode: WidgetStyleStore.ThemeMode): String = when (mode) {
    WidgetStyleStore.ThemeMode.FOLLOW_SYSTEM -> widgetLabel("跟随", "フォロー", "Follow", "跟隨")
    WidgetStyleStore.ThemeMode.FOLLOW_PLAYER -> widgetLabel("跟随播放界面", "再生画面に従う", "Follow player", "跟隨播放介面")
    WidgetStyleStore.ThemeMode.DARK -> widgetLabel("深色", "ダーク", "Dark", "深色")
    WidgetStyleStore.ThemeMode.LIGHT -> widgetLabel("浅色", "ライト", "Light", "淺色")
}

private fun backgroundModeLabel(mode: WidgetStyleStore.BackgroundMode): String = when (mode) {
    WidgetStyleStore.BackgroundMode.FOLLOW_COVER -> widgetLabel("模糊封面", "ぼかしカバー", "Blurred cover", "模糊封面")
    WidgetStyleStore.BackgroundMode.TONE_FLOW -> widgetLabel("取色流光", "取色流光", "Tone glow", "取色流光")
    WidgetStyleStore.BackgroundMode.COLOR_FLOW -> widgetLabel("彩色流光", "カラフル流光", "Colorful glow", "彩色流光")
}

/**
 * 融合列表中的下拉行：title + summary，右侧当前值 + 箭头，点击弹下拉菜单。
 *
 * 2026-11-25 全局查漏补缺（用户「优化像厦门设置页-地图选择 这种下拉菜单为新控件，
 * 我看好像只有设置-音频页换了，其它页面没换，你全局查漏补缺一下」）：
 * 旧实现是 BasicComponent 触发行 + `OverlayCascadingListPopup` / `BackDismissCascadingListPopup`
 * 两套浮层（按预测性返回是否可用分叉，普通列表弹窗、没有玻璃材质）。
 * 这里换成与「设置-音频」同一个新控件 [GlassDropdownPreference]：
 * 行样式、玻璃浮层、锚点跟随、展开/收起动画全部由 miuix 库负责。
 */
@Composable
private fun <T> WidgetSettingDropdownRow(
    title: String,
    summary: String,
    valueText: String,
    options: List<Pair<T, String>>,
    onPick: (T) -> Unit,
) {
    val selectedIndex = options.indexOfFirst { it.second == valueText }.coerceAtLeast(0)
    MgGlassDropdownPreference(
        title = title,
        summary = summary,
        items = options.map { it.second },
        selectedIndex = selectedIndex,
        onSelectedIndexChange = { index ->
            options.getOrNull(index)?.let { (value, _) -> onPick(value) }
        },
        // 页面背板由 MgListPage 经 LocalSecondaryPageBackdrop 透出；未开模糊时为 null，
        // miuix 会回落不透明填充。
        backdrop = LocalSecondaryPageBackdrop.current,
    )
}
