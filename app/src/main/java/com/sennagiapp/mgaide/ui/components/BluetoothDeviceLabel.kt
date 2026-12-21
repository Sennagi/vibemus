package com.sennagiapp.mgaide.ui.components

import android.bluetooth.BluetoothManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.settings.rememberShowBluetoothDeviceLabelState

/**
 * 当前已连接的蓝牙 A2DP 输出设备名（车机 / 蓝牙耳机），无连接时为 null。
 *
 * 2026-12-05 用户「播放界面的进度条下面居中显示已连接在播放的蓝牙设备名称」：
 * 经 [AudioManager.registerAudioDeviceCallback] 监听输出设备增减，取第一个
 * TYPE_BLUETOOTH_A2DP 设备的 friendly name。AudioDeviceInfo 没有 getName()
 *（getProductName() 多为空/通用名），friendly name 走 BluetoothManager +
 * getRemoteDevice(address).name；读取需要 BLUETOOTH_CONNECT（S+，清单已声明、
 * 雷达功能已申请），未授权时 runCatching 兜底返回 null —— 不显示，不影响布局。
 */
@Composable
fun rememberConnectedBluetoothDeviceName(): State<String?> {
    val context = androidx.compose.ui.platform.LocalContext.current
    val name = remember { mutableStateOf<String?>(null) }
    DisposableEffect(context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        fun read() {
            name.value = runCatching {
                val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                    .firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP }
                    ?.address?.toString()?.takeIf { it.isNotBlank() }
                    ?.let { btManager?.adapter?.getRemoteDevice(it)?.name?.toString() }
            }.getOrNull()
        }
        read()
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = read()
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = read()
        }
        audioManager.registerAudioDeviceCallback(callback, null)
        onDispose { audioManager.unregisterAudioDeviceCallback(callback) }
    }
    return name
}

/**
 * 播放界面进度条下方的蓝牙设备名标签：外观面板开关打开且确有蓝牙设备在播才显示文字。
 * 布局占满宽度、文字水平居中（2026-12-05 用户口径「进度条下面居中显示」）。
 *
 * 关闭或无设备时**仍保留占位**（2026-12-14 用户「把蓝牙设备名显示关掉之后，右侧的时长会跑到左侧」）：
 * 调用方把它放在两侧时长之间并给 `weight(1f)`，若这里直接 return，占位随之消失，
 * 右侧时长就会贴到左侧。现在改为只隐藏文字、空占位继续承接 weight。
 */
@Composable
fun BluetoothDeviceLabel(
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val showLabel = rememberShowBluetoothDeviceLabelState().value
    val deviceName = rememberConnectedBluetoothDeviceName().value
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        if (showLabel && !deviceName.isNullOrBlank()) {
            Text(
                text = deviceName,
                color = accentColor.copy(alpha = 0.55f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 进度条下方居中的「拖动歌词」标签（2026-12-19 用户口径「做一下拖动进度条时，下方居中显示歌词的能力。
 * 字号字体和蓝牙名称一样就行。而且仅拖动时淡入显示，松手淡出。且出现时蓝牙名称若是开启就先暂退，
 * 松手再变回来。太长的句子做省略，和左右两边的时长文案保持 10dp 距离」）。
 *
 * 与 [BluetoothDeviceLabel] 同位同字号（11sp）：不拖动时这里就是蓝牙设备名；
 * 拖动进度条时歌词淡入、蓝牙名淡出让位，松手后歌词淡出、蓝牙名淡回。
 *
 * 布局：调用方把它放在 Row 里用 `weight(1f)` + `alignByBaseline()` 承接（2026-12-19 用户
 * 「中间那一行歌词/蓝牙名称文案的水平对齐没有对齐左右侧的时间」）。`alignByBaseline`
 * 让本标签与两侧时长共用同一条文字基线 —— 字号不同（11sp vs 12/13sp）时几何居中会让
 * 小字号的基线偏上、看起来「浮」在上面；按基线对齐后无论字号差多少都落在同一行。
 * 两侧让位由 Row 的 weight 区域天然完成，不再需要实测时长宽度 + padding。
 *
 * 歌词取法与 [com.sennagiapp.mgaide.viewmodel.playback.PlaybackLyrics] 车机口径一致：
 * 取最后一条 `time <= 拖动位置 + 1s 提前量` 的行（提前量让拖到句首时就能看到那句，而不是上一句）。
 *
 * @param scrubProgress 拖动中的实时进度 0..1；null = 未在拖动（对账完成后由进度条回调置空）
 * @param lyricsLines 当前歌曲歌词行（时间戳升序）
 */
@Composable
fun ScrubLyricLabel(
    scrubProgress: Float?,
    duration: Long,
    lyricsLines: List<com.sennagiapp.mgaide.utils.LrcEntry>,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val showLabel = rememberShowBluetoothDeviceLabelState().value
    val deviceName = rememberConnectedBluetoothDeviceName().value
    val haptic = LocalHapticFeedback.current
    val scrubbing = scrubProgress != null
    // 拖动时歌词淡入、蓝牙名淡出；松手反向。两条动画独立各自跑。
    val lyricAlpha by animateFloatAsState(
        targetValue = if (scrubbing) 1f else 0f,
        animationSpec = tween(if (scrubbing) 160 else 220),
        label = "scrubLyricAlpha",
    )
    val bluetoothAlpha by animateFloatAsState(
        targetValue = if (scrubbing) 0f else 1f,
        animationSpec = tween(if (scrubbing) 120 else 220),
        label = "scrubBluetoothAlpha",
    )
    // 上一次显示的歌词行号：拖动中行号翻转 = 跨句 → 触发一次轻震
    //（2026-12-19 用户「拖动的时候如果是切换了句子的，要触发系统震动」）。
    // 松手后置回 -1，下次按下落到第一句不算「切换」、不震。
    var lastLineIndex by remember { mutableIntStateOf(-1) }
    // 拖动期间才查行：非拖动态不算，也不订阅 lyricsLines 变化引起的重算
    val lyricText = if (scrubbing && lyricsLines.isNotEmpty()) {
        val scrubMs = (scrubProgress * duration).toLong()
        val shifted = scrubMs + LYRIC_SCRUB_OFFSET_MS
        val i = lyricsLines.binarySearch { it.time.compareTo(shifted) }
        var idx = if (i >= 0) i else -i - 2
        if (i >= 0) {
            while (idx + 1 < lyricsLines.size && lyricsLines[idx + 1].time <= shifted) idx++
        }
        idx = idx.coerceAtLeast(0)
        // TextHandleMove：Compose 专为「拖动经过离散刻度」设计的轻震档，
        // 比 LongPress 轻、比 Confirm 更像一档「咔哒」，拖动中连续触发不吵
        if (lastLineIndex >= 0 && idx != lastLineIndex) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
        lastLineIndex = idx
        lyricsLines.getOrNull(idx)?.mainText?.trim().orEmpty()
    } else {
        lastLineIndex = -1
        ""
    }

    // weight(1f) 区域内居中；左右各留 10dp 与两侧时长保持距离（2026-12-19 用户口径
    // 「和左右两边的时长文案保持 10dp 距离」），长句在本区域内省略。
    // 容器用自定义 Layout 而不是 Box：Box 不透传子项基线，而调用方要用 Row 的 alignByBaseline()
    // 把本标签与两侧时长对到同一条基线上（字号不同时几何居中会让 11sp 的基线偏上、看起来没对齐）。
    // 这里测量后把「当前可见的那层文字」的 FirstBaseline 作为容器的 FirstBaseline 报给父级。
    val showLyric = lyricAlpha > 0.01f
    val showBluetooth = bluetoothAlpha > 0.01f && showLabel && !deviceName.isNullOrBlank()
    androidx.compose.ui.layout.Layout(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp),
        content = {
            // 2026-12-19 用户「进度条拖动时，还是有顶起来的问题。要不那里你常驻一个空格文案占位吧」：
            // 两层都不显示时容器高度为 0，标签一出现就变成 11sp 行高 —— Row 按基线对齐后总高
            // = max(ascent) + max(descent)，11sp 文字的 descent 比例与 12/13sp 时长不同，
            // 叠出来比纯时长行略高，于是标签出现瞬间本行变高、控制区向上顶。
            // 常驻一个同字号空格 Text 占位：容器高度**恒为** 11sp 行高，不再在 0 与有高之间切换，
            // 本行高度从头到尾一个值，标签出现与否都不影响布局。
            if (showLyric) {
                Text(
                    text = lyricText,
                    color = accentColor.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer { alpha = lyricAlpha },
                )
            }
            if (showBluetooth) {
                Text(
                    text = deviceName,
                    color = accentColor.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer { alpha = bluetoothAlpha },
                )
            }
            if (!showLyric && !showBluetooth) {
                // 空格占位：与上面两层同字号同字体，撑起同样的行高与基线。透明色，不可见。
                Text(
                    text = " ",
                    color = Color.Transparent,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
        },
    ) { measurables, constraints ->
        // 各层文字同字号同字体，行高与基线位置一致；按「宽度最宽」的那层决定内容尺寸即可。
        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }
        val contentWidth = placeables.maxOfOrNull { it.width } ?: 0
        val contentHeight = placeables.maxOfOrNull { it.height } ?: 0
        val baseline = placeables.firstNotNullOfOrNull { it[FirstBaseline] }
        layout(constraints.maxWidth, contentHeight, alignmentLines = baseline?.let { mapOf(FirstBaseline to it) } ?: emptyMap()) {
            placeables.forEach { it.placeRelative(((constraints.maxWidth - it.width) / 2).coerceAtLeast(0), 0) }
        }
    }
}

/** 拖动歌词的时间提前量：与界面逐字歌词的 1s 提前量同口径。 */
private const val LYRIC_SCRUB_OFFSET_MS = 1000L
