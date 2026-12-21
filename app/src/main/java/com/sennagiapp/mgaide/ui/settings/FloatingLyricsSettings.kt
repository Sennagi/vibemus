package com.sennagiapp.mgaide.ui.settings

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.DropdownArrowEndAction
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.overlay.OverlayCascadingListPopup
import com.sennagiapp.mgaide.ui.components.BackDismissCascadingListPopup
import com.sennagiapp.mgaide.ui.theme.rememberPredictiveBackEnabledState
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.style.TextAlign
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import com.sennagiapp.mgaide.ui.components.MgColorPalette
import com.sennagiapp.mgaide.ui.components.MgGlassDropdownPreference
import com.sennagiapp.mgaide.ui.components.LocalSecondaryPageBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons


import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.basic.Surface
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.sennagiapp.mgaide.service.FloatingLyricsBus
import com.sennagiapp.mgaide.service.FloatingLyricsSnapshot
import com.sennagiapp.mgaide.service.FloatingLyricsStyle
import com.sennagiapp.mgaide.service.FloatingLyricsStylePrefs
import com.sennagiapp.mgaide.service.rememberFloatingLyricsStyleState
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.MgSlider
import com.sennagiapp.mgaide.ui.i18n.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import com.sennagiapp.mgaide.ui.components.MgGlassTabRow

private const val FloatingLyricsPreviewOffsetMs = 1000L

/**
 * 悬浮歌词二级页：固定尺寸预览窗固定在顶栏底部（随标题折叠上移），
 * 下方依次为开关、字号与调色板（排版与手持弹幕设置页一致）。
 */
@Composable
internal fun FloatingLyricsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val audioState = rememberAudioSettingsState()
    var overlayGranted by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                overlayGranted = Settings.canDrawOverlays(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val enabled = audioState.value.floatingLyricsEnabled
    val style = rememberFloatingLyricsStyleState().value
    val busSnapshot by FloatingLyricsBus.snapshot.collectAsState()
    val switchSubtitle = when {
        !overlayGranted -> tr(
            "需要悬浮窗权限，开启时将前往系统设置授权",
            ja = "オーバーレイ権限が必要です。オンにするとシステム設定に移動します",
            en = "Needs overlay permission. Turning on opens system settings",
            hk = "需要懸浮窗權限，開啟時會去系統設定授權"
        )
        enabled -> tr(
            "已开启，长按悬浮窗可关闭",
            ja = "オンです。長押しで閉じられます",
            en = "On. Long-press the overlay to close",
            hk = "已開啟，長按懸浮窗可以關閉"
        )
        else -> tr(
            "关闭后不再显示悬浮歌词",
            ja = "オフにすると歌詞は表示されません",
            en = "Off. Lyrics won't be shown",
            hk = "關閉之後唔會再顯示懸浮歌詞"
        )
    }

    MgListPage(
        title = tr("悬浮歌词", ja = "オーバーレイ歌詞", en = "Floating lyrics", hk = "懸浮歌詞"),
        onBack = onBack,
        topBarBottomContent = {
            // 预览窗固定在顶栏底部，随标题折叠一起向上移动，预览本身为固定尺寸区域
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                FloatingLyricsPreview(snapshot = busSnapshot, style = style)
            }
        }
    ) {
        item {
            // 开关卡片：排版与手持弹幕设置页的卡片一致（横向 20 边距 / 内边距 14,12 / 16sp Bold 标题）
            Card(
                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .heightIn(min = 70.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("悬浮歌词", ja = "オーバーレイ歌詞", en = "Floating lyrics", hk = "懸浮歌詞"),
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = tr("以悬浮形式全局展示歌词", ja = "歌詞をオーバーレイで常時表示します", en = "Show lyrics as a system-wide overlay", hk = "以懸浮形式全局顯示歌詞"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = { next ->
                            if (next && !Settings.canDrawOverlays(context)) {
                                android.widget.Toast.makeText(
                                    context,
                                    tr(
                                        "请先在系统设置中授予悬浮窗权限",
                                        ja = "先にシステム設定でオーバーレイ権限を許可してください",
                                        en = "Grant overlay permission in system settings first",
                                        hk = "請先喺系統設定授予懸浮窗權限"
                                    ),
                                    android.widget.Toast.LENGTH_SHORT
                                ).show()
                                openOverlayPermissionSettings(context)
                            } else {
                                setFloatingLyricsEnabled(context, next)
                            }
                        }
                    )
                }
            }
        }
        item {
            // 小标题与卡片放同一 item（与手持弹幕页一致），避免 itemSpacing 拉开间距
            SmallTitle(text = tr("基础设置", ja = "基本設定", en = "Basics", hk = "基礎設定"), modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp))
            FloatingLyricsSettingsRowCard(
                iconVector = MgaideIcons.Tune,
                title = tr("文字大小", ja = "文字サイズ", en = "Text size", hk = "文字大小"),
                value = style.fontScale,
                valueRange = 0.6f..1.4f,
                onValueChange = { FloatingLyricsStylePrefs.setFontScale(context, it) },
                onReset = { FloatingLyricsStylePrefs.setFontScale(context, 1f) }
            )
            Spacer(modifier = Modifier.height(12.dp))
            // 歌词对齐（2026-11-06 新增）：歌词头部在悬浮窗中的水平位置（居左/居中/居右）。
            //
            // 2026-11-25 全局查漏补缺（用户「优化像厦门设置页-地图选择 这种下拉菜单为新控件，
            // 我看好像只有设置-音频页换了，其它页面没换，你全局查漏补缺一下」）：
            // 旧实现是 BasicComponent 触发行 + Overlay/BackDismiss 两套 CascadingListPopup
            // （按预测性返回分叉、无玻璃材质），换成与「设置-音频」同一个 miuix 新控件
            // GlassDropdownPreference —— 行样式、玻璃浮层、展开/收起动画全部交给库。
            val alignOptions = remember {
                listOf(
                    "left" to tr("居左", ja = "左寄せ", en = "Left", hk = "靠左"),
                    "center" to tr("居中", ja = "中央", en = "Center", hk = "置中"),
                    "right" to tr("居右", ja = "右寄せ", en = "Right", hk = "靠右")
                )
            }
            val currentAlign = style.align
            val haptic = LocalHapticFeedback.current
            Card(
                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                MgGlassDropdownPreference(
                    title = tr("歌词对齐", ja = "歌詞の揃え", en = "Lyric alignment", hk = "歌詞對齊"),
                    summary = tr(
                        "歌词头部在悬浮窗中的水平位置",
                        ja = "オーバーレイ内での歌詞の水平位置",
                        en = "Horizontal position of lyrics in the overlay",
                        hk = "歌詞頭部喺懸浮窗入面嘅水平位置"
                    ),
                    items = alignOptions.map { it.second },
                    selectedIndex = alignOptions.indexOfFirst { it.first == currentAlign }
                        .coerceAtLeast(0),
                    onSelectedIndexChange = { index ->
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        alignOptions.getOrNull(index)?.let { (value, _) ->
                            FloatingLyricsStylePrefs.setAlign(context, value)
                        }
                    },
                    backdrop = LocalSecondaryPageBackdrop.current,
                )
            }
        }
        item {
            SmallTitle(text = tr("颜色", ja = "色", en = "Color", hk = "顏色"), modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp))
            DanmakuCustomPalettePicker(
                textColor = Color(style.textColorArgb),
                backgroundColor = Color(style.backgroundColorArgb),
                onTextColorChange = { FloatingLyricsStylePrefs.setTextColorArgb(context, it.toArgb()) },
                onBackgroundColorChange = { FloatingLyricsStylePrefs.setBackgroundColorArgb(context, it.toArgb()) }
            )
        }
    }
}

/** 基础设置卡片：小图标 + 标题 + Slider（样式对齐设置-音频页其他卡片） */
@Composable
private fun FloatingLyricsSettingsRowCard(
    iconVector: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onReset: () -> Unit
) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .heightIn(min = 70.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                onClick = onReset,
                shape = CircleShape,
                color = MiuixTheme.colorScheme.surface,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = MgaideIcons.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        MgSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 4.dp, end = 14.dp, bottom = 14.dp),
            height = 28.dp
        )
    }
}

/** 悬浮歌词样式预览：固定尺寸圆角底板（仿手持弹幕设置页的弹幕预览），底板中央显示歌词胶囊；始终显示固定歌词 */
@Composable
private fun FloatingLyricsPreview(snapshot: FloatingLyricsSnapshot?, style: FloatingLyricsStyle) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(MiuixTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .background(Color(style.backgroundColorArgb), RoundedCornerShape(22.dp))
                .padding(horizontal = 16.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "坐落在那地极的 Fashion Center",
                color = Color(style.textColorArgb),
                fontSize = (14f * style.fontScale).sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 280.dp)
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 以下两个设置控件原在 ui.tools.DanmakuSettingsComponents（随在线工具页删除），
// 悬浮歌词设置页仍需要它们，迁至此处。
// ─────────────────────────────────────────────────────────────────────────────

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
