package com.sennagiapp.mgaide.ui.tools

import androidx.compose.runtime.DisposableEffect
import com.sennagiapp.mgaide.data.radar.RadarPrefs
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import android.Manifest
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.layout.ContentScale as ImageContentScale
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.google.gson.Gson
import com.sennagiapp.mgaide.data.radar.EmojiStickerStore
import com.sennagiapp.mgaide.data.radar.RadarChat.MsgBody
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.PhotoCamera
import com.sennagiapp.mgaide.ui.theme.MgaideIcons






import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.data.radar.RadarChat
import com.sennagiapp.mgaide.data.radar.RadarPeerStore
import com.sennagiapp.mgaide.data.radar.RadarScanner
import com.sennagiapp.mgaide.data.radar.RadarChat.ChatMessage
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.ui.components.MgContentPage
import com.sennagiapp.mgaide.ui.components.NoneStateGif
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.BlurColors
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons



import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.home.openMediaViewer
import com.sennagiapp.mgaide.ui.home.viewerRoute
import com.sennagiapp.mgaide.ui.home.viewerThumbRect

/**
 * 雷达私聊子页：MgContentPage 统一封装（miuix 顶栏 + 高级材质模糊，与雷达页同管线），
 * 消息气泡列表 + 底部固定输入栏（与顶栏同款 textureBlur 材质；挂 Scaffold bottomBar
 * 槽位，不参与 overScroll 越界回弹）。仅同一网络（局域网）可私聊——可达性实时判定
 * （订阅 RadarScanner.onlinePeers），对方离开即冻结输入框但保留已输入草稿。
 */
@Composable
fun RadarChatScreen(
    peerUid: String,
    peerName: String,
    peerHost: String,
    // 蓝牙页专属模式：仅表情工具 + 24 字文字，发送=定向擦肩留言（双方都不进聊天记录）
    greetingOnly: Boolean = false,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val owner = RadarScanner.retainPage(context)
        val uid = RadarPrefs.resolveRadarUid(context)
        val name = RadarPrefs.resolveRadarName(context)
        RadarScanner.startScan(uid, name, uid == "Dev000" || name == "管理员")
        onDispose { RadarScanner.releasePage(owner) }
    }
    val history by RadarChat.messages.collectAsState()
    // 通道隔离：蓝牙页（greetingOnly）只显示定向留言（ble），局域网私聊页只显示 LAN 消息
    val msgs = history[peerUid].orEmpty().filter { if (greetingOnly) it.channel == "ble" else it.channel != "ble" }
    // 2026-12-12 用户「雷达页私聊页加入时间标识，显示设计学习小米短信」：
    // 小米短信的做法是「只在需要的时候插一条居中的灰色小字」，不是每条消息都带时间。
    // 需要 = 与上一条（同一会话内）间隔超过 5 分钟，或跨了自然日 —— 这样连续聊天
    // 不会满屏时间戳，隔了很久再说话才有一道分隔。
    // 用 [remember] 缓存，避免每次重组都重算（列表最多几百条，但重组很频繁）。
    val timeDividerIndex = remember(msgs) {
        val set = HashSet<Int>()
        var prevAt: Long? = null
        msgs.forEachIndexed { index, msg ->
            val prev = prevAt
            if (prev == null || shouldShowChatTimeDivider(prev, msg.at)) set.add(index)
            prevAt = msg.at
        }
        set
    }
    // 本会话进行中的媒体传输 ghost 气泡（发送/接收两侧共用一条数据流，按 peerUid 过滤）
    val allTransfers by RadarChat.transferBubbles.collectAsState()
    val sessionTransfers = allTransfers.filter { it.peerUid == peerUid }
    var input by remember { mutableStateOf(TextFieldValue("")) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    // 多媒体查看器路由：图片/表情气泡点击进入 LyricBookViewer 大图查看（与图库点图同管线）
    val navController = LocalNavController.current

    // 对方是否仍在同一局域网：订阅扫描器的在线对端表实时判定。
    // 路由带入的 peerHost 只是「进入页面那一刻」的快照——对方离开后它不会变，
    // 会导致输入框一直亮着让用户误以为还能发。这里以实时表为准，地址也从表里取最新的。
    val onlinePeers by RadarScanner.onlinePeers.collectAsState()
    val liveHost = onlinePeers[peerUid]

    // ── 私聊可达性 ── 局域网私聊：LAN TCP 唯一通道（实时在线表）。
    // 蓝牙私聊页（greetingOnly）：BLE 邻居也可达——留言无 IP 时由 BleGreetingTransport
    // 单次 GATT 投递送达，不再误显「不在同一网络」
    val blePeers by RadarScanner.blePeers.collectAsState()
    val canChat = !liveHost.isNullOrBlank() || (greetingOnly && peerUid in blePeers)

    // ── 工具栏：语音/照片/相机/表情/文件 ──
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    var showEmojiPanel by remember { mutableStateOf(false) }
    // 语音模式：输入框+发送按钮整块替换为「按住说话」矩形（工具栏第一项同时变成「文字」）
    var voiceMode by remember { mutableStateOf(false) }

    // 表情列表：图库「表情包」条目（pid → URL 收发双方各自解析）
    var stickers by remember { mutableStateOf(EmojiStickerStore.peek()) }
    LaunchedEffect(showEmojiPanel) {
        if (showEmojiPanel) stickers = EmojiStickerStore.load(context)
    }

    // 文件：系统文件选择器（SAF），选中后走富消息协议发送（≤1MB 内嵌 base64）
    val filePickLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { sendFileFromUri(context, it, peerUid, peerName, liveHost.orEmpty()) } }

    // 图片/拍照选择结果统一走 sendImage
    val imagePickLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { sendImageFromUri(context, it, peerUid, peerName, liveHost.orEmpty()) } }

    // 拍照：先建目标文件再 TakePicture（相机写该 uri，onOk 后压缩发送）
    val cameraTarget = remember { mutableStateOf<java.io.File?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { ok ->
        val f = cameraTarget.value
        if (ok && f != null && f.length() > 0) {
            sendImageFromUri(context, androidx.core.content.FileProvider.getUriForFile(
                context, context.packageName + ".fileprovider", f
            ), peerUid, peerName, liveHost.orEmpty())
        }
    }

    // 语音：RECORD_AUDIO 运行时权限 + MediaRecorder（点击开始，再次点击停止并发送）
    var recording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<android.media.MediaRecorder?>(null) }
    var recordStartAt by remember { mutableStateOf(0L) }

    fun beginRecording() {
        runCatching {
            val r = if (Build.VERSION.SDK_INT >= 31) android.media.MediaRecorder(context)
            else @Suppress("DEPRECATION") android.media.MediaRecorder()
            r.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(32_000)
            r.setAudioSamplingRate(22_050)
            r.setOutputFile(java.io.File(context.cacheDir, "radar_voice_tmp.m4a").absolutePath)
            r.prepare()
            r.start()
            recorder = r
            recordStartAt = System.currentTimeMillis()
            recording = true
            showEmojiPanel = false
        }.onFailure {
            android.widget.Toast.makeText(context, "录音启动失败：" + it.message, android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    fun stopRecordingAndSend() {
        val r = recorder ?: return
        recorder = null
        recording = false
        runCatching { r.stop() }
        runCatching { r.release() }
        val seconds = ((System.currentTimeMillis() - recordStartAt) / 1000).toInt().coerceIn(1, 300)
        val tmp = java.io.File(context.cacheDir, "radar_voice_tmp.m4a")
        if (!tmp.isFile || tmp.length() == 0L) {
            android.widget.Toast.makeText(context, "录音失败", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        val voiceFile = java.io.File(context.cacheDir, "radar_voice_${System.currentTimeMillis()}.m4a")
        tmp.renameTo(voiceFile)
        scope.launch {
            val sent = sendVoiceFile(context, voiceFile, seconds, peerUid, peerName, liveHost.orEmpty())
            if (!sent) android.widget.Toast.makeText(
                context, "发送失败：" + (RadarChat.lastSendError ?: "对方未在线或未开启雷达"),
                android.widget.Toast.LENGTH_SHORT
            ).show()
            runCatching { voiceFile.delete() }
        }
    }

    /** 取消录音（切回文字模式等场景）：丢弃临时文件，不发送 */
    fun cancelRecording() {
        val r = recorder ?: return
        recorder = null
        recording = false
        runCatching { r.stop() }
        runCatching { r.release() }
        runCatching { java.io.File(context.cacheDir, "radar_voice_tmp.m4a").delete() }
    }

    // RECORD_AUDIO 是运行时权限（所有 API 级别）。
    // 注意：授权回调里**不自动开始录音**——语音模式是「按住说话」，弹授权窗的期间
    // 手指早已抬起，自动开录会导致没有对应的松开事件去停止发送。
    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            android.widget.Toast.makeText(context, "未授予麦克风权限", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    // CAMERA 同为运行时权限：manifest 声明后，未授权时 TakePicture Intent 会被系统直接
    // 拒绝（SecurityException），之前被 runCatching 静默吞掉，表现为「点击相机毫无反应」。
    // 已授权直接拍照，未授权先请求；拒绝与启动失败都 Toast 说明，不再无声无息。
    fun launchTakePicture() {
        runCatching {
            val dir = java.io.File(
                context.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES),
                "radar_chat"
            ).apply { mkdirs() }
            val target = java.io.File(dir, "take_${System.currentTimeMillis()}.jpg")
            cameraTarget.value = target
            cameraLauncher.launch(
                androidx.core.content.FileProvider.getUriForFile(
                    context, context.packageName + ".fileprovider", target
                )
            )
        }.onFailure {
            android.widget.Toast.makeText(context, "无法打开相机", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchTakePicture()
        else android.widget.Toast.makeText(context, "未授予相机权限，无法拍照发送", android.widget.Toast.LENGTH_SHORT).show()
    }

    /** 相机工具项点击：已授权直接拍照，未授权先请求 CAMERA 权限 */
    fun onCameraClicked() {
        showEmojiPanel = false
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                context, Manifest.permission.CAMERA
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            launchTakePicture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    /** 语音矩形按下：已授权直接开录，未授权请求权限（下次按住生效） */
    fun onVoicePressStart() {
        if (recording) return
        if (androidx.core.content.ContextCompat.checkSelfPermission(
                context, Manifest.permission.RECORD_AUDIO
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            beginRecording()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // 输入栏被冻结（对方离开）时保留已输入的文字：input 状态本身不主动清空，
    // 但对端回来后要能接着编辑——恢复时把光标移到末尾（冻结期间 state 里的
    // selection 可能停留在旧位置，直接复用会让光标跳回开头）。
    LaunchedEffect(canChat) {
        if (canChat && input.text.isNotEmpty()) {
            input = input.copy(selection = TextRange(input.text.length))
        }
    }

    // 长按消息快捷菜单：目标消息 + 气泡锚点；退场动画播完再清空目标（240ms > 退场时长）
    var menuTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var menuVisible by remember { mutableStateOf(false) }
    var menuAnchor by remember { mutableStateOf(Rect.Zero) }
    // 内容窗格在组合根里的偏移与宽度：气泡的 boundsInRoot 是窗口根坐标，而菜单挂在
    // 内容窗格坐标系里——平板横屏带左栏时直接用根坐标会让菜单右移一个侧栏宽度
    // （与首页一镜到底当初的错位同源）。气泡锚点必须换算成窗格本地坐标。
    var paneOrigin by remember { mutableStateOf(Offset.Zero) }
    var paneWidthPx by remember { mutableStateOf(0) }

    fun closeChatMenu() {
        if (!menuVisible) return
        menuVisible = false
        scope.launch {
            delay(240)
            menuTarget = null
        }
    }

    // Android 17（API 37）本地网络权限预检：未授权时本机 Socket 收发均被系统拦截
    val lanPermission = "android.permission.ACCESS_LOCAL_NETWORK"
    var lanDenied by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT >= 37 &&
                androidx.core.content.ContextCompat.checkSelfPermission(context, lanPermission) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }

    // 输入栏与顶栏同款材质：自建 backdrop 采样消息列表绘制内容做 textureBlur（与
    // MgBottomBar 模式一致）；高级材质关闭或 SDK<33 时降级为页面基色纯色
    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    val backgroundColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface)
    val inputBackdrop = rememberLayerBackdrop(backgroundColor = backgroundColor)
    val inputBlurColors = BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(backgroundColor.copy(alpha = 0.7f), BlurBlendMode.SrcOver)
        ),
        brightness = 0f, contrast = 1f, saturation = 1.2f
    )
    val useInputBlur = advancedMaterial && Build.VERSION.SDK_INT >= 33

    // 新消息到达时滚到底部（权限横幅作为首个 item 时索引 +1）；
    // 只在消息数增加时滚（删除消息也会改变 size，但不能把列表拽到底部）
    var lastMsgCount by remember { mutableStateOf(-1) }
    LaunchedEffect(msgs.size, lanDenied) {
        if (msgs.isNotEmpty() && msgs.size > lastMsgCount) {
            listState.animateScrollToItem(msgs.lastIndex + if (lanDenied) 1 else 0)
        }
        lastMsgCount = msgs.size
    }

    // ghost 传输气泡出现时贴底（接收大文件时人在会话里要能看到进度）；
    // 延迟一拍等新条目完成布局再取 totalItemsCount，避免滚到不含新条目的旧底部
    var lastTransferCount by remember { mutableStateOf(-1) }
    LaunchedEffect(sessionTransfers.size) {
        if (sessionTransfers.size > lastTransferCount && sessionTransfers.isNotEmpty()) {
            delay(80)
            val last = listState.layoutInfo.totalItemsCount - 1
            if (last >= 0) listState.animateScrollToItem(last)
        }
        lastTransferCount = sessionTransfers.size
    }

    // 输入栏升起时把最新消息顶上来：键盘弹出后列表可视区变矮，原先贴底的会话会被顶出视野
    val density = LocalDensity.current
    // WindowInsets.ime 是 @Composable getter，只能先在组合里取到实例，再在 derivedStateOf 里读值；
    // 用 derivedStateOf 收敛：IME 动画期间 inset 每帧都在变，只在「可见 / 不可见」翻转时才通知重组
    val imeInsets = WindowInsets.ime
    val imeVisible by remember(density, imeInsets) {
        derivedStateOf { imeInsets.getBottom(density) > 0 }
    }
    LaunchedEffect(imeVisible) {
        if (!imeVisible) return@LaunchedEffect
        // 键盘弹起动画约 250ms，期间列表高度持续收缩；分两次贴底（动画中 + 动画结束后），
        // 保证最终停在最新一条（末尾索引直接取 totalItemsCount，避免闭包持有旧的 msgs）
        repeat(2) { round ->
            delay(if (round == 0) 140L else 200L)
            val last = listState.layoutInfo.totalItemsCount - 1
            if (last >= 0) listState.scrollToItem(last)
        }
    }

    // 入场动画用：以「进入页面时已有的历史消息」播种，避免一进页面整屏级联播放；
    // 之后才出现的 key 才算新消息（发送 / 接收都走这条）。列表复用重建的旧条目已在集合内，不会重播。
    val seenMsgKeys = remember { msgs.map { it.at }.toMutableSet() }

    // 顶栏标题：备注优先（响应式——备注保存后实时刷新）
    val peerProfiles by RadarPeerStore.profiles.collectAsState()
    val displayTitle = peerProfiles[peerUid]?.remark?.takeIf { it.isNotBlank() }
        ?: peerProfiles[peerUid]?.name?.takeIf { it.isNotBlank() }
        ?: peerName.ifBlank { "未知用户" }

    // ── 私聊设置弹窗（2026-12-05）：必须挂在页面根部 —— 顶栏 actions 槽是只有按钮
    // 大小的小盒子，弹窗在那里就地绘制会被它的约束定位成「飞到右上角」。
    //
    // ⚠️ 2026-12-12 用户「雷达页的私聊页的右上角按钮现在点了之后没反应。也不能说没反应，
    // 就是系统返回两次才能出去，可能遮罩是出来的了」：
    // 根因是**组合顺序**。弹窗原先写在本函数 `MgContentPage(...)` **之前**，
    // 而 Compose 的绘制顺序 = 组合顺序（后者在上）。`MgContentPage` 根部是一个
    // `Box(fillMaxSize)`，于是整页内容盖在弹窗上面 —— 弹窗确实"出来了"（遮罩与卡片都画了），
    // 但被页面挡住看不见；同时 Nexio 的返回拦截（`InlineOverlayBackGate`）**已经注册**，
    // 所以第一次返回被弹窗吃掉（用户看不见它在动），第二次才轮到页面返回。
    // 修法：把弹窗移到 `MgContentPage(...)` **之后**（见函数末尾），并补 `BackHandler` 兜底。
    var showChatSettings by remember { mutableStateOf(false) }

    // 页面与弹窗同处一个 Box：弹窗必须写在 MgContentPage **之后**才画在页面之上。
    Box(modifier = Modifier.fillMaxSize()) {
    MgContentPage(
        title = displayTitle,
        onBack = onBack,
        showLargeTitle = false,
        enableBlur = true,
        blurListState = listState,
        // 键盘/导航栏避让由底栏内容自行消费（见 bottomBarContent：背景铺满到屏幕底、内容垫高），
        // imeAware 仅作标注；不能在 Scaffold 根部做 inset（整页缩小 → 导航栏条带露灰底）
        imeAware = true,
        actions = {
            RadarChatSettingsButton(
                peerUid = peerUid,
                peerName = peerName.ifBlank { "未知用户" },
                onOpenSettings = { showChatSettings = true },
            )
        },
        bottomBarContent = {
            // 输入栏：毛玻璃背景铺满到屏幕最底（含系统导航栏条带）——如果让外层把整个底栏
            // 用 inset 垫起来，背景会在导航栏上沿被切断，露出一条未模糊的页面基色，
            // 看起来就是「输入栏底下空了一截」。正确姿势：背景铺满，由内容列消费底部 inset
            // （IME ∪ 导航栏取最大值，only(Bottom) 防横屏把左右 inset 加给整栏）：
            // 键盘/表情面板弹起时贴其顶部，收起时贴导航栏顶，模糊材质始终连续到屏幕底。
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (useInputBlur) Modifier.textureBlur(
                            backdrop = inputBackdrop,
                            shape = RectangleShape,
                            colors = inputBlurColors
                        ) else Modifier.background(backgroundColor)
                    )
            ) {
                HorizontalDivider(
                    modifier = Modifier.fillMaxWidth(),
                    color = MiuixTheme.colorScheme.outline.copy(alpha = 0.5f)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.navigationBars.union(WindowInsets.ime)
                                .only(WindowInsetsSides.Bottom)
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedContent(
                            targetState = voiceMode,
                            modifier = Modifier.weight(1f),
                            // 语音/文字平滑切换：语音矩形「拉长」入场、「收缩」退场（点文字反向收回）。
                            // 两分支同锚 Start 交叉过渡，读起来像输入框与长按空间互相推挤的连贯形变
                            transitionSpec = {
                                val easing = FastOutSlowInEasing
                                (fadeIn(tween(240, easing = easing)) + expandHorizontally(
                                    tween(260, easing = easing), expandFrom = Alignment.Start
                                )) togetherWith (fadeOut(tween(200, easing = easing)) + shrinkHorizontally(
                                    tween(260, easing = easing), shrinkTowards = Alignment.Start
                                ))
                            },
                            contentAlignment = Alignment.CenterStart,
                            label = "voiceTextInputSwitch"
                        ) { isVoice ->
                            if (isVoice) {
                            // 语音模式：矩形占满整个输入区（挤掉发送按钮），按住录音、松开发送
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        if (recording) MiuixTheme.colorScheme.primary
                                        else MiuixTheme.colorScheme.surfaceContainer.copy(
                                            alpha = if (canChat) 1f else 0.45f
                                        )
                                    )
                                    .pointerInput(canChat) {
                                        if (!canChat) return@pointerInput
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            down.consume()
                                            onVoicePressStart()
                                            // 按住期间消费全部事件，抬起即发送
                                            while (true) {
                                                val e = awaitPointerEvent()
                                                if (e.changes.none { it.pressed }) break
                                                e.changes.forEach { it.consume() }
                                            }
                                            if (recording) stopRecordingAndSend()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (recording) "松开发送" else "长按 发送 语音",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (recording) MiuixTheme.colorScheme.onPrimary
                                    else MiuixTheme.colorScheme.onSurfaceContainer
                                )
                            }
                            } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                            TextField(
                            value = input,
                            onValueChange = { if (it.text.length <= if (greetingOnly) 24 else 200) input = it },
                            // 面板与键盘互斥：输入框拿到焦点（点输入框切回键盘）就收起表情面板，
                            // 否则键盘顶上来会和面板叠在一起，把输入栏挤到屏幕外
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { if (it.isFocused) showEmojiPanel = false },
                            // 卡片观感：卡片色底 + 列表卡片同款 20dp 圆角；
                            // 对方离开局域网时整块压灰，配合 enabled=false 与占位文案一起表达「不可用」
                            colors = if (canChat) {
                                TextFieldDefaults.textFieldColors(
                                    backgroundColor = MiuixTheme.colorScheme.surfaceContainer,
                                    labelColor = MiuixTheme.colorScheme.onSurfaceContainerVariant
                                )
                            } else {
                                TextFieldDefaults.textFieldColors(
                                    backgroundColor = MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f),
                                    labelColor = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.7f)
                                )
                            },
                            cornerRadius = 20.dp,
                            // 宽到上限自动换行，最多 3 行；超出后输入框内部上下滚动
                            maxLines = 3,
                            // 不可达时禁用（不获取焦点、不弹键盘）；占位文案就是原因，省掉单独一行提示
                            enabled = canChat,
                            label = if (canChat) "" else "不在同一网络",
                            useLabelAsPlaceholder = true
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (canChat) MiuixTheme.colorScheme.primary
                                    else MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f)
                                )
                                .clickable(enabled = canChat) {
                                    if (input.text.isNotBlank()) {
                                        val text = input.text
                                        input = TextFieldValue("")
                                        scope.launch {
                                            // 发送中 ghost 气泡：半透明镜像文字气泡，成功后从左往右填实
                                            val bubble = RadarChat.beginTransfer(
                                                key = "send-text-" + System.nanoTime(),
                                                peerUid = peerUid,
                                                kind = RadarChat.TransferKind.TEXT,
                                                label = text,
                                                mine = true
                                            )
                                            // 蓝牙页：定向擦肩留言（≤24 字）
                                            val sent = if (greetingOnly) {
                                                RadarChat.sendGreeting(
                                                    RadarChat.Peer(uid = peerUid, name = peerName, host = liveHost.orEmpty()),
                                                    text
                                                )
                                            } else {
                                                RadarChat.send(
                                                    RadarChat.Peer(uid = peerUid, name = peerName, host = liveHost.orEmpty()),
                                                    text
                                                )
                                            }
                                            // 成功即交接：ghost 补满后与真实消息同帧切换（真实消息
                                            // 已在 send 内部落列表，此处不能停留——多停一帧就是两个气泡）
                                            if (sent) bubble.progress.value = 1f
                                            RadarChat.endTransfer(bubble)
                                            if (!sent) {
                                                android.widget.Toast.makeText(
                                                    context,
                                                    "发送失败：" + (RadarChat.lastSendError ?: "对方未在线或未开启雷达"),
                                                    android.widget.Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = MgaideIcons.Send,
                                contentDescription = "发送",
                                tint = if (canChat) {
                                    MiuixTheme.colorScheme.onPrimary
                                } else {
                                    MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.7f)
                                },
                                // 光学居中：Send 是朝右上方的纸飞机，墨迹重心比几何外框中心偏右
                                // （栅格化实测 8.39% 宽，20dp 图标上约 1.68dp）。按比例左移，
                                // 让「视觉重量」而不是「外框」落在圆钮正中；改图标尺寸无需重算。
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { translationX = size.width * SendIconOpticalDxRatio }
                            )
                        }
                            }
                            }
                        }
                    }

                    // 表情面板：QQ 式在输入区下方展开（替代键盘区域），点选即发。
                    // 展开/收起走与「活动情报页·备注信息」同款的纵向展开动画（高度展开 + 淡入淡出），
                    // 不再瞬间出现——240dp 的面板直接蹦出来会带着输入栏和消息列表一起跳一下。
                    // 面板自身高度固定（LazyVerticalGrid 240.dp），展开时只是父容器裁剪范围变大，
                    // 不会触发网格重排；键盘收起动画（约 250ms）与展开同时进行，观感是「键盘下滑、面板上推」
                    AnimatedVisibility(
                        visible = showEmojiPanel && canChat,
                        enter = expandVertically(
                            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                            expandFrom = Alignment.Top
                        ) + fadeIn(animationSpec = tween(durationMillis = 200)),
                        exit = shrinkVertically(
                            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                            shrinkTowards = Alignment.Top
                        ) + fadeOut(animationSpec = tween(durationMillis = 150))
                    ) {
                        EmojiStickerPanel(
                            stickers = stickers,
                            onPick = { sticker ->
                                showEmojiPanel = false
                                scope.launch {
                                    val payload = "[emo:${sticker.pid}]"
                                    // 发送中 ghost 气泡：显示真图，成功后从左往右填实
                                    val bubble = RadarChat.beginTransfer(
                                        key = "send-emo-" + System.nanoTime(),
                                        peerUid = peerUid,
                                        kind = RadarChat.TransferKind.EMOJI,
                                        label = "[表情]",
                                        localModel = sticker.url,
                                        mine = true
                                    )
                                    // 蓝牙页：表情也走定向擦肩留言
                                    val sent = if (greetingOnly) {
                                        RadarChat.sendGreeting(
                                            RadarChat.Peer(uid = peerUid, name = peerName, host = liveHost.orEmpty()),
                                            payload
                                        )
                                    } else {
                                        RadarChat.sendPayload(
                                            RadarChat.Peer(uid = peerUid, name = peerName, host = liveHost.orEmpty()),
                                            payload,
                                            payload
                                        )
                                    }
                                    if (sent) bubble.progress.value = 1f
                                    RadarChat.endTransfer(bubble)
                                    if (!sent) {
                                        android.widget.Toast.makeText(
                                            context,
                                            "发送失败：" + (RadarChat.lastSendError ?: "对方未在线或未开启雷达"),
                                            android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            },
                            onRetry = { scope.launch { stickers = EmojiStickerStore.refresh(context) } }
                        )
                    }

                    // 工具栏：语音/照片/相机/表情/文件（参照 QQ，横排均分）
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 语音：仅局域网页（蓝牙页只留表情，定向留言不支持语音）
                        if (!greetingOnly) {
                        ChatToolItem(
                            icon = if (voiceMode) MgaideIcons.Edit else MgaideIcons.Mic,
                            label = if (voiceMode) "文字" else "语音",
                            tint = if (recording) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceContainer,
                            enabled = canChat,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                showEmojiPanel = false
                                if (voiceMode) {
                                    // 切回文字模式：语音中未发送的录音直接丢弃
                                    cancelRecording()
                                    voiceMode = false
                                } else {
                                    keyboard?.hide()
                                    voiceMode = true
                                }
                            }
                        )
                        }
                        // 照片/相机不适用于定向擦肩留言（蓝牙页不渲染）
                        if (!greetingOnly) {
                        ChatToolItem(
                            icon = MgaideIcons.Photos,
                            label = "照片",
                            tint = MiuixTheme.colorScheme.onSurfaceContainer,
                            enabled = canChat,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                showEmojiPanel = false
                                imagePickLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                        ChatToolItem(
                            icon = Icons.Rounded.PhotoCamera,
                            label = "相机",
                            tint = MiuixTheme.colorScheme.onSurfaceContainer,
                            enabled = canChat,
                            modifier = Modifier.weight(1f),
                            onClick = { onCameraClicked() }
                        )
                        }
                        ChatToolItem(
                            icon = Icons.Rounded.EmojiEmotions,
                            label = "表情",
                            tint = if (showEmojiPanel) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceContainer,
                            enabled = canChat,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                keyboard?.hide()
                                showEmojiPanel = !showEmojiPanel
                            }
                        )
                        if (!greetingOnly) {
                        ChatToolItem(
                            icon = MgaideIcons.File,
                            label = "文件",
                            tint = MiuixTheme.colorScheme.onSurfaceContainer,
                            enabled = canChat,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                showEmojiPanel = false
                                runCatching {
                                    filePickLauncher.launch(arrayOf("*/*"))
                                }.onFailure {
                                    android.widget.Toast.makeText(context, "无法打开文件选择器", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                        }
                    }
                }
            }
        }
    ) { paddingValues, _ ->
        // 消息列表：不用 padding 避让顶栏/输入栏，改用 contentPadding，
        // 让气泡能滚入两者后方供 textureBlur 采样（与 MgListPage 同机制）
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(inputBackdrop)
                .onGloballyPositioned {
                    paneOrigin = it.boundsInRoot().topLeft
                    paneWidthPx = it.size.width
                },
            contentPadding = PaddingValues(
                top = paddingValues.calculateTopPadding() + 8.dp,
                bottom = paddingValues.calculateBottomPadding() + 8.dp
            )
        ) {
            // Android 17 本地网络权限未授予：收发都会被系统静默拦截
            if (lanDenied) {
                item(key = "lan_banner") {
                    Text(
                        text = "缺少本地网络权限，消息无法收发。请到系统设置授予后返回重试。",
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MiuixTheme.colorScheme.errorContainer)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
            // 无消息时不显示「对方不在同一局域网」这类状态文字——输入框的占位文案已表达该原因，
            // 列表区只保留一段与屏蔽名单页一致的空态（动图 + 文案），避免页面出现两处重复提示
            if (msgs.isEmpty()) {
                item(key = "empty_none") {
                    NoneStateGif(
                        message = if (greetingOnly) "发送你的擦肩留言吧" else "发送你们的第一条消息吧",
                        drawableRes = R.drawable.send_now,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 120.dp)
                    )
                }
            }
            itemsIndexed(msgs, key = { _, msg -> msg.at }) { msgIndex, msg ->
                // 时间分隔（小米短信样式）：居中灰色小字，只在该条需要时插一行。
                // 索引来自上面算好的 timeDividerIndex（与 itemsIndexed 同一份 msgs，索引一致）。
                if (msgIndex in timeDividerIndex) {
                    ChatTimeDivider(at = msg.at)
                }                // 消息入场动画：淡入 + 自下方平滑升起（发送与接收走同一条路径）。
                // isNew 由 seenMsgKeys 判定——进入页面时的历史消息已播种，不会级联播放；
                // 列表复用重建的旧条目同样已在集合内，滑回来也不会重播。
                val isNewMessage = remember(msg.at) { seenMsgKeys.add(msg.at) }
                // ghost→真实消息交接：进度与外观已由 ghost 气泡表达过，真实消息原位呈现，
                // 不再播「下方升起」入场动画（否则 ghost 和消息先后出现，一眼就是两个东西）
                val ghostHandoff = remember(msg.at) { RadarChat.consumeRecentGhostHandoff(peerUid) }
                val appear = remember(msg.at) { Animatable(if (isNewMessage && !ghostHandoff) 0f else 1f) }
                LaunchedEffect(msg.at) {
                    if (isNewMessage && !ghostHandoff) {
                        appear.animateTo(1f, tween(durationMillis = 260, easing = MessageEnterEasing))
                    }
                }
                // 新收到媒体（图/语音/文件）：先 25% 半透，实色从左往右快速填入（~450ms）。
                // b64 消息原子到达没有真实进度，用补间表达「快速填充」；发送侧(mine)由 ghost
                // 气泡负责进度不重播；HTTP 大文件接收侧同理（consumeRecentHttpReceipt 命中则跳过）。
                // ghost 交接的消息同样跳过：填充过程 ghost 已演完一遍
                val mediaReveal = remember(msg.at) {
                    Animatable(
                        if (isNewMessage && !msg.mine && !ghostHandoff &&
                            !RadarChat.consumeRecentHttpReceipt(peerUid)
                        ) 0f else 1f
                    )
                }
                LaunchedEffect(msg.at) {
                    if (mediaReveal.value < 1f) {
                        mediaReveal.animateTo(1f, tween(durationMillis = 450, easing = MessageEnterEasing))
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = appear.value
                            // 从气泡下方约 18dp 处升起，位移随进度归零
                            translationY = (1f - appear.value) * 18.dp.toPx()
                        }
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    contentAlignment = if (msg.mine) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    // 气泡根坐标：长按弹快捷菜单时用于定位（菜单贴气泡外缘、悬在气泡上方）
                    var bubbleBounds by remember { mutableStateOf(Rect.Zero) }
                    // 长按菜单对所有消息类型通用（菜单里「复制」项仅文本消息提供）。
                    // **点击与长按必须交给同一个手势检测器**：气泡内部原本各有一个 clickable，
                    // 若长按另挂一个外层检测器，内层 clickable 只在「非 up 事件被消费」时才取消，
                    // 而「长按后原地抬手」那一拍只有 up → changedToUp 分支直接返回、不看 isConsumed，
                    // 于是菜单弹出的同时又补了一次点击（打开大图 / 播放语音）。现在长按由各气泡的
                    // combinedClickable 统一处理：长按触发后内部 consumeUntilUp，抬手不再补点击。
                    val boundsModifier = Modifier.onGloballyPositioned { bubbleBounds = it.boundsInRoot() }
                    // 长按菜单共用回调：气泡根坐标 → 内容窗格本地坐标
                    //（平板带左栏时两者差一个侧栏宽度）
                    val openLongPressMenu = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (bubbleBounds != Rect.Zero) {
                            menuAnchor = bubbleBounds.translate(-paneOrigin)
                            menuTarget = msg
                            menuVisible = true
                        }
                    }
                    when (val body = remember(msg.text) { RadarChat.parseBody(msg.text) }) {
                        is MsgBody.Text -> Text(
                            text = body.text,
                            fontSize = 14.sp,
                            color = if (msg.mine) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface,
                            // 文本气泡本来就没有点击（无涟漪），长按菜单挂在这里；
                            // combinedClickable 与其它气泡同一套手势（长按触发后不再补点击）
                            modifier = boundsModifier
                                .combinedClickable(
                                    interactionSource = null,
                                    indication = null,
                                    hapticFeedbackEnabled = false,
                                    onLongClick = openLongPressMenu,
                                    onClick = {}
                                )
                                .widthIn(max = 280.dp)
                                .clip(
                                    RoundedCornerShape(
                                        topStart = 16.dp,
                                        topEnd = 16.dp,
                                        bottomStart = if (msg.mine) 16.dp else 4.dp,
                                        bottomEnd = if (msg.mine) 4.dp else 16.dp
                                    )
                                )
                                .background(
                                    if (msg.mine) MiuixTheme.colorScheme.primary
                                    else MiuixTheme.colorScheme.surfaceContainer
                                )
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                        is MsgBody.Emoji -> EmojiBubbleView(
                            pid = body.pid,
                            modifier = boundsModifier,
                            onLongPress = openLongPressMenu,
                            // 点击进多媒体查看器大图（表情存的是图库 URL，Coil 直接可加载）
                            onClick = { url ->
                                // viewerRoute 会自动从缩略图注册表取起点矩形 →
                                // 打开/关闭都走共享元素飞行，与图库里的图片一致
                                openMediaViewer(
                                    viewerRoute(
                                        url = url,
                                        urls = listOf(url),
                                        title = "表情",
                                    )
                                )
                            }
                        )
                        is MsgBody.Image -> ProgressRevealBox(
                            fraction = mediaReveal.value,
                            shape = RoundedCornerShape(16.dp),
                            smooth = false
                        ) {
                            ImageBubbleView(
                                body = body,
                                modifier = boundsModifier,
                                onLongPress = openLongPressMenu,
                                // 点击进多媒体查看器大图；本地 md5 路径须转 file:// URI
                                //（Coil 对纯路径字符串不识别，file scheme 才走 FileUriFetcher）
                                onClick = { path ->
                                    val fileUrl = android.net.Uri.fromFile(java.io.File(path)).toString()
                                    openMediaViewer(
                                        viewerRoute(
                                            url = fileUrl,
                                            urls = listOf(fileUrl),
                                            title = "图片",
                                        )
                                    )
                                }
                            )
                        }
                        is MsgBody.RemoteImage -> ProgressRevealBox(
                            fraction = mediaReveal.value,
                            shape = RoundedCornerShape(16.dp),
                            smooth = false
                        ) {
                            // 同步自其它设备的图片：显示专用提示图，点击不进媒体查看器
                            RemoteImageBubbleView(
                                modifier = boundsModifier,
                                onLongPress = openLongPressMenu
                            )
                        }
                        is MsgBody.Voice -> ProgressRevealBox(
                            fraction = mediaReveal.value,
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (msg.mine) 16.dp else 4.dp,
                                bottomEnd = if (msg.mine) 4.dp else 16.dp
                            ),
                            smooth = false
                        ) {
                            VoiceBubbleView(
                                body = body,
                                mine = msg.mine,
                                modifier = boundsModifier,
                                onLongPress = openLongPressMenu
                            )
                        }
                        is MsgBody.RemoteVoice -> ProgressRevealBox(
                            fraction = mediaReveal.value,
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (msg.mine) 16.dp else 4.dp,
                                bottomEnd = if (msg.mine) 4.dp else 16.dp
                            ),
                            smooth = false
                        ) {
                            VoiceBubbleView(
                                body = MsgBody.Voice(null, null, body.seconds),
                                mine = msg.mine,
                                remote = true,
                                modifier = boundsModifier,
                                onLongPress = openLongPressMenu
                            )
                        }
                        is MsgBody.File -> ProgressRevealBox(
                            fraction = mediaReveal.value,
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (msg.mine) 16.dp else 4.dp,
                                bottomEnd = if (msg.mine) 4.dp else 16.dp
                            ),
                            smooth = false
                        ) {
                            FileBubbleView(
                                body = body,
                                mine = msg.mine,
                                modifier = boundsModifier,
                                onLongPress = openLongPressMenu
                            )
                        }
                        is MsgBody.RemoteFile -> ProgressRevealBox(
                            fraction = mediaReveal.value,
                            shape = RoundedCornerShape(
                                topStart = 16.dp,
                                topEnd = 16.dp,
                                bottomStart = if (msg.mine) 16.dp else 4.dp,
                                bottomEnd = if (msg.mine) 4.dp else 16.dp
                            ),
                            smooth = false
                        ) {
                            FileBubbleView(
                                body = MsgBody.File(null, null, body.nameB64),
                                mine = msg.mine,
                                remote = true,
                                modifier = boundsModifier,
                                onLongPress = openLongPressMenu
                            )
                        }
                    }
                }
            }
            // 传输进度 ghost 气泡：进行中的媒体传输（发送/接收两侧），排在全部消息之后
            items(sessionTransfers, key = { "transfer:" + it.key }) { bubble ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    contentAlignment = if (bubble.mine) Alignment.CenterEnd else Alignment.CenterStart
                ) {
                    TransferBubbleView(bubble)
                }
            }
        }

        // 快捷菜单遮罩：点击气泡外任意处关闭（退场动画期间继续拦截）
        if (menuTarget != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { closeChatMenu() }
            )
        }

        // 悬浮快捷菜单：与课程表长按菜单同款交互（缩放入退场 + 玻璃模糊底）；
        // 复制仅对文本消息提供（图片/语音/表情没有可复制的原文），删除始终可用
        menuTarget?.let { targetMsg ->
            ChatShortcutMenu(
                show = menuVisible,
                items = buildList {
                    if (RadarChat.parseBody(targetMsg.text) is MsgBody.Text) {
                        add(
                            ChatMenuItem(
                                icon = MgaideIcons.Copy,
                                label = "复制",
                                onClick = {
                                    clipboard.setText(AnnotatedString(targetMsg.text))
                                    android.widget.Toast.makeText(context, "已复制", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            )
                        )
                    }
                    add(
                        ChatMenuItem(
                            icon = MgaideIcons.Delete,
                            label = "删除",
                            onClick = {
                                RadarChat.delete(peerUid, targetMsg.at)
                                android.widget.Toast.makeText(context, "已删除", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        )
                    )
                },
                anchor = menuAnchor,
                // 气泡在哪一侧（我的消息在右、对方在左）：菜单贴气泡外缘展开、从外侧角落生长
                fromMe = targetMsg.mine,
                topBarBottomPx = with((LocalDensity.current)) { paddingValues.calculateTopPadding().toPx() },
                paneWidthPx = paneWidthPx,
                backdrop = inputBackdrop,
                blurColors = inputBlurColors,
                useBlur = useInputBlur,
                fallbackColor = backgroundColor,
                onDismiss = { closeChatMenu() }
            )
        }
    }

    // 私聊设置弹窗：**必须**在 MgContentPage 之后组合（Compose 的绘制顺序 = 组合顺序，
    // 后者在上）。写在前面的那一版会被整页 Box 盖住 —— 遮罩画了但看不见，
    // 而返回拦截已注册，于是"点按钮像没反应、返回要按两次"。
    if (showChatSettings) {
        RadarChatSettingsSheet(
            peerUid = peerUid,
            peerName = peerName.ifBlank { "未知用户" },
            show = true,
            onDismiss = { showChatSettings = false }
        )
    }
    }
}

/** 长按消息快捷菜单项（图标即按钮，无文字标签位） */
private data class ChatMenuItem(
    val icon: ImageVector,
    val label: String,
    val onClick: () -> Unit
)

// 与课程表 ShortcutMenu 同款动效参数：带过冲的入场缓动 / 平滑退场缓动 / 外扩阴影内边距
private val MenuEnterEasing = CubicBezierEasing(0.3f, 1.25f, 0.32f, 1f)
private val MenuExitEasing = CubicBezierEasing(0.3f, 1f, 0.3f, 1f)
private val MenuShadowPadding = 12.dp

// 消息入场缓动：快速起步 + 长尾收束，配合 18dp 上移读起来像「从底部顶上来」
private val MessageEnterEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * 发送图标的光学居中补偿（占图标边长的比例，负值向左）。
 *
 * `MgaideIcons.Regular.Send` 是朝右上方的纸飞机，几何外框（bbox）在 1148.4 视口里是居中的
 * （bbox 中心 575.9 vs 视口中心 574.2），但**墨迹重心**在 670.5 —— 比几何中心偏右 8.39% 宽，
 * 20dp 图标上约 1.68dp，所以纯代码居中看着偏右。栅格化实测脚本见
 * `.mgaide-build2/send_icon_analyze.py`；按比例补偿后换图标尺寸也无需重算。
 */
private const val SendIconOpticalDxRatio = -0.0839f

/**
 * 聊天气泡长按悬浮菜单（复刻课程表 ShortcutMenu 交互）：
 * 缩放+淡入入场、淡出缩小退场、BlurMaskFilter 外扩阴影；
 * 玻璃底复用消息列表 backdrop 的 textureBlur（与输入栏同管线），材质关闭时降级纯色。
 *
 * 定位：**贴气泡外缘**——对方消息（气泡靠左）可见左缘对齐气泡左缘，我的消息（气泡靠右）
 * 可见右缘对齐气泡右缘；可见底边距气泡顶 4dp，顶部越界时翻到气泡下方。
 * 生长原点 = 可见卡面**离气泡最近的那个角**（也就是那一侧的外角）：贴右缘时从右下角长出、
 * 贴左缘时从左下角长出；翻到下方时改成上角。原点按可见卡面算，不含 12dp 外扩阴影内边距。
 *
 * @param fromMe 被长按的气泡是否自己的消息（决定贴左缘还是贴右缘）
 */
@Composable
private fun ChatShortcutMenu(
    show: Boolean,
    items: List<ChatMenuItem>,
    anchor: Rect,
    fromMe: Boolean,
    topBarBottomPx: Float,
    // 内容窗格宽度（平板带左栏时小于窗口宽度）：右缘溢出钳制以此为准
    paneWidthPx: Int,
    backdrop: LayerBackdrop,
    blurColors: BlurColors,
    useBlur: Boolean,
    fallbackColor: Color,
    onDismiss: () -> Unit
) {
    val containerWidthPx = paneWidthPx

    var menuWidthPx by remember { mutableStateOf(0) }
    var menuHeightPx by remember { mutableStateOf(0) }

    // 菜单位于气泡上方(默认)或下方(顶部空间不足翻转)——入场动画从贴气泡的一侧展开
    var belowBubble by remember { mutableStateOf(false) }
    // 最终落位靠右缘（贴右角生长）还是靠左缘：贴边方向 + 屏幕安全边距钳制后的结果
    var originAtEnd by remember { mutableStateOf(fromMe) }

    val scale = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(show) {
        if (show) {
            launch { scale.animateTo(1f, tween(420, easing = MenuEnterEasing)) }
            launch { alpha.animateTo(1f, tween(240)) }
        } else {
            launch { scale.animateTo(0.24f, tween(240, easing = MenuExitEasing)) }
            launch { alpha.animateTo(0f, tween(120)) }
        }
    }

    if (alpha.value <= 0f && !show) return

    val itemSize = 36.dp
    val horizontalPadding = 16.dp
    val verticalPadding = 8.dp
    val spacing = 16.dp

    Box(
        modifier = Modifier
            .offset {
                val pad = MenuShadowPadding.toPx()
                // 可见区域的安全边距：偏移量作用在含 12dp 阴影内边距的外框上，故内外差一个 pad
                val minX = 4.dp.toPx() - pad
                val maxX = containerWidthPx - 4.dp.toPx() + pad - menuWidthPx
                // x：贴气泡外缘——我的消息（气泡靠右）可见右缘对齐气泡右缘，对方消息对齐左缘
                var x = if (fromMe) anchor.right + pad - menuWidthPx else anchor.left - pad
                if (x > maxX) x = maxX
                if (x < minX) x = minX
                // 生长原点跟随最终落位（贴边方向被安全边距钳制时以钳制结果为准）
                originAtEnd = when {
                    x >= maxX - 0.5f -> true
                    x <= minX + 0.5f -> false
                    else -> fromMe
                }
                // y：默认悬在气泡上方（可见底边距气泡顶 4dp）；可见顶边会越过顶栏底边
                // （气泡头顶就是顶栏）时翻到气泡下方——同时记录方向供入场动画使用
                var y = anchor.top + 8.dp.toPx() - menuHeightPx
                val minVisibleTop = topBarBottomPx + 4.dp.toPx()
                val flipped = y + MenuShadowPadding.toPx() < minVisibleTop
                if (flipped) {
                    y = anchor.bottom - MenuShadowPadding.toPx() + 4.dp.toPx()
                }
                if (belowBubble != flipped) belowBubble = flipped
                IntOffset(x.roundToInt(), y.roundToInt())
            }
            .wrapContentSize()
            .onGloballyPositioned { coordinates ->
                menuWidthPx = coordinates.size.width
                menuHeightPx = coordinates.size.height
            }
            .graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
                this.alpha = alpha.value
                // 生长原点 = 可见卡面**离气泡最近的那个角**（12dp 外扩阴影内边距不算卡面，
                // 否则原点落到卡面之外，看着像从别处冒出来）：贴右缘取右角、贴左缘取左角；
                // 菜单位于气泡上方取底角、翻到气泡下方取顶角。
                val pad = MenuShadowPadding.toPx()
                transformOrigin = if (menuWidthPx > 0 && menuHeightPx > 0) {
                    TransformOrigin(
                        if (originAtEnd) (menuWidthPx - pad) / menuWidthPx else pad / menuWidthPx,
                        if (belowBubble) pad / menuHeightPx else (menuHeightPx - pad) / menuHeightPx
                    )
                } else {
                    TransformOrigin(if (originAtEnd) 1f else 0f, if (belowBubble) 0f else 1f)
                }
                clip = false
            }
            .drawBehind {
                val paint = Paint().apply {
                    color = "#0A000000".toColorInt()
                    maskFilter = BlurMaskFilter(16.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                }
                drawIntoCanvas { canvas ->
                    canvas.nativeCanvas.drawRoundRect(
                        MenuShadowPadding.toPx(), MenuShadowPadding.toPx(),
                        size.width - MenuShadowPadding.toPx(), size.height - MenuShadowPadding.toPx(),
                        20.dp.toPx(), 20.dp.toPx(),
                        paint
                    )
                }
            }
    ) {
        Box(
            modifier = Modifier
                .wrapContentSize()
                .padding(MenuShadowPadding)
                .then(
                    if (useBlur) Modifier.textureBlur(
                        backdrop = backdrop,
                        shape = RoundedCornerShape(18.dp),
                        colors = blurColors
                    ) else Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(fallbackColor)
                )
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) {}
        ) {
            Row(
                modifier = Modifier.padding(horizontal = horizontalPadding, vertical = verticalPadding),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    Box(
                        modifier = Modifier
                            .size(itemSize)
                            .clip(CircleShape)
                            .clickable {
                                onDismiss()
                                item.onClick()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
    }
}

// ══════════════════════════════ 输入栏工具栏 / 表情面板 / 富消息气泡 ══════════════════════════════

/** 工具栏单项：竖排图标+文案（QQ 同构），图标占主体 */
@Composable
private fun ChatToolItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tint else tint.copy(alpha = 0.4f),
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            maxLines = 1
        )
    }
}

/** 表情面板：图库「表情包」条目网格（pid 传输、双方各自从图库解析 URL） */
@Composable
private fun EmojiStickerPanel(
    stickers: List<EmojiStickerStore.Sticker>,
    onPick: (EmojiStickerStore.Sticker) -> Unit,
    onRetry: () -> Unit
) {
    if (stickers.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("表情包图库为空或未加载", fontSize = 13.sp, color = MiuixTheme.colorScheme.onSurfaceContainerVariant)
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                text = "重新加载",
                onClick = onRetry,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                cornerRadius = 14.dp
            )
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(4),
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    ) {
        gridItems(stickers, key = { it.pid }) { sticker ->
            AsyncImage(
                model = sticker.url,
                contentDescription = sticker.title,
                contentScale = ImageContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MiuixTheme.colorScheme.surfaceContainer.copy(alpha = 0.5f))
                    .clickable { onPick(sticker) }
                    .padding(6.dp)
            )
        }
    }
}

/** 表情气泡：pid → 图库 URL → 图片（120dp）；URL 解析失败退化为占位文字 */
@Composable
private fun EmojiBubbleView(
    pid: String,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
    onClick: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var url by remember(pid) { mutableStateOf<String?>(null) }
    var failed by remember(pid) { mutableStateOf(false) }
    LaunchedEffect(pid) {
        url = EmojiStickerStore.resolveUrl(context, pid)
        if (url == null) failed = true
    }
    Box(
        modifier = modifier
            .size(120.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MiuixTheme.colorScheme.surfaceContainer)
            // 登记缩略图矩形：查看器打开/关闭时按它做共享元素飞行
            //（与图库、表情包页同一套注册表，openMediaViewer 侧自动取用）
            // 表情按 Fit 显示且四周有 6dp 内边距，所以内容矩形要按"内缩 6dp 的方块"算
            .viewerThumbRect(
                url = url,
                cornerRadius = 16.dp,
                aspectRatio = if (url != null) 1f else 0f,
            )
            // 长按与点击必须是同一个手势检测器。外层再挂独立长按检测器拦不住内层
            // clickable：内层走的 waitForUpOrCancellation 只在「非 up 事件被消费」时取消，
            // 而「长按后原地抬手」那一拍只有 up 事件，changedToUp 分支直接返回、
            // 不看 isConsumed → 菜单弹出的同时又被判成一次点击。
            // 手势常开：长按菜单（删除等）不依赖表情是否已解析出 URL；点击仍在 URL 就绪时才生效
            .combinedClickable(
                interactionSource = null,
                indication = if (url != null) LocalIndication.current else null,
                hapticFeedbackEnabled = false,
                onLongClick = onLongPress,
                onClick = { url?.let(onClick) }
            ),
        contentAlignment = Alignment.Center
    ) {
        val resolved = url
        if (resolved != null) {
            AsyncImage(
                model = resolved,
                contentDescription = "表情",
                contentScale = ImageContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(6.dp)
            )
        } else {
            Text(
                text = if (failed) "[表情]" else "…",
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
        }
    }
}

/** 图片气泡：消息里存本地文件名（md5），落盘后直接展示；未就绪显示占位 */
@Composable
private fun ImageBubbleView(
    body: MsgBody.Image,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null,
    onClick: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var mediaPath by remember(body.file) { mutableStateOf<String?>(null) }
    // 防御：万一直接收到 b64 版消息（旧发送路径），组合期落盘一次（IO 线程，解码+写盘不占主线程）
    LaunchedEffect(body.b64) {
        val b64 = body.b64 ?: return@LaunchedEffect
        val stored = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            RadarChat.storeMedia(context, b64, "jpg")
        }
        mediaPath = stored?.let { RadarChat.mediaFile(context, it)?.absolutePath }
    }
    LaunchedEffect(body.file) {
        mediaPath = body.file?.let { RadarChat.mediaFile(context, it)?.absolutePath }
    }
    Box(
        modifier = modifier
            .widthIn(max = 220.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MiuixTheme.colorScheme.surfaceContainer)
            // 登记缩略图矩形：气泡内部图片是 Crop + 1.25 宽高比，
            // 直接把 aspectRatio 传进去，注册表会算出 Crop 之后真正显示的内容矩形，
            // 关闭时才能严丝合缝地飞回这块图（而不是卡片外框）。
            .viewerThumbRect(
                // ⚠️ 必须与点击时构造的打开 URL **逐字符一致**，否则注册表查不到起点，
                // 飞行会静默退化成"直接显示"。这里统一用 Uri.fromFile 的字符串形式。
                url = mediaPath?.let { android.net.Uri.fromFile(java.io.File(it)).toString() },
                cornerRadius = 16.dp,
                aspectRatio = 1.25f,
            )
            // 同 EmojiBubbleView：点击与长按交给同一个 combinedClickable
            .combinedClickable(
                interactionSource = null,
                indication = if (mediaPath != null) LocalIndication.current else null,
                hapticFeedbackEnabled = false,
                onLongClick = onLongPress,
                onClick = { mediaPath?.let(onClick) }
            ),
        contentAlignment = Alignment.Center
    ) {
        val path = mediaPath
        if (path != null) {
            AsyncImage(
                model = java.io.File(path),
                contentDescription = "图片",
                contentScale = ImageContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.25f)
            )
        } else {
            Text(
                text = "[图片]",
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)
            )
        }
    }
}

/** 远端占位图片气泡：图片同步自其它设备（不含数据），显示专用提示图；
 *  点击不进媒体查看器，提示该消息来自其它设备 */
@Composable
private fun RemoteImageBubbleView(
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .widthIn(max = 220.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .combinedClickable(
                hapticFeedbackEnabled = false,
                onLongClick = onLongPress,
                onClick = {
                    android.widget.Toast.makeText(context, "该消息来自其它设备，无法查看", android.widget.Toast.LENGTH_SHORT).show()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.radar_media_unavailable),
            contentDescription = "图片来自其它设备",
            contentScale = ImageContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.25f)
        )
    }
}

/** 全局语音播放器：同时只播一条，重复点击同一气泡 = 停止 */
private object RadarVoicePlayer {
    private var player: android.media.MediaPlayer? = null
    private var playingPath: String? = null

    /** @return true = 已开始播放；false = 已停止（再次点击同一气泡或播放失败） */
    fun toggle(path: String, onStop: () -> Unit): Boolean {
        if (playingPath == path) {
            stop(); onStop(); return false
        }
        stop()
        return runCatching {
            val p = android.media.MediaPlayer()
            p.setDataSource(path)
            p.prepare()
            p.setOnCompletionListener { stop(); onStop() }
            p.start()
            player = p
            playingPath = path
            true
        }.getOrDefault(false)
    }

    fun stop() {
        runCatching { player?.release() }
        player = null
        playingPath = null
    }
}

/** 语音气泡：麦克风图标 + 时长，点击播放/停止；媒体未就绪显示占位。
 *  remote = 同步自其它设备的占位消息（媒体数据不在本机）：外观一致，点击提示不可查看 */
@Composable
private fun VoiceBubbleView(
    body: MsgBody.Voice,
    mine: Boolean,
    remote: Boolean = false,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var playing by remember { mutableStateOf(false) }
    var mediaPath by remember(body.file) { mutableStateOf<String?>(null) }
    if (!remote) {
        LaunchedEffect(body.b64) {
            val b64 = body.b64 ?: return@LaunchedEffect
            val stored = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                RadarChat.storeMedia(context, b64, "m4a")
            }
            mediaPath = stored?.let { RadarChat.mediaFile(context, it)?.absolutePath }
        }
        LaunchedEffect(body.file) {
            mediaPath = body.file?.let { RadarChat.mediaFile(context, it)?.absolutePath }
        }
    }
    val bubbleShape = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = if (mine) 16.dp else 4.dp,
        bottomEnd = if (mine) 4.dp else 16.dp
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(bubbleShape)
            .background(if (mine) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceContainer)
            .combinedClickable(
                hapticFeedbackEnabled = false,
                onLongClick = onLongPress,
                onClick = {
                    if (remote) {
                        android.widget.Toast.makeText(context, "该消息来自其它设备，无法查看", android.widget.Toast.LENGTH_SHORT).show()
                    } else {
                        val path = mediaPath
                        if (path != null) {
                            playing = RadarVoicePlayer.toggle(path) { playing = false }
                        }
                    }
                }
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = MgaideIcons.Mic,
            contentDescription = "语音",
            tint = if (mine) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (remote || mediaPath != null) "${body.seconds}\"" else "[语音]${body.seconds}\"",
            fontSize = 14.sp,
            color = if (mine) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface
        )
    }
}

// ══════════════════════════════ 媒体传输进度 UI（半透 → 从左往右填充实色） ══════════════════════════════

/**
 * 半透 → 从左往右填充实色的进度容器。
 * 未填满时两层：底层 25% alpha 影子（同内容，兼作尺寸来源），顶层按 fraction
 * 从左往右裁剪的实色内容（clipRect 前沿即填充边界）；fraction >= 1f 只留单层实色。
 * content 在未填满期间会被组合两次，内容必须幂等渲染（气泡视图均满足）。
 *
 * @param smooth true = 内部补间（ghost 气泡的 1% 步进进度）；false = 调用方已平滑
 *（新消息 reveal 的 Animatable），避免双重缓动拖泥带水
 */
@Composable
private fun ProgressRevealBox(
    fraction: Float,
    shape: Shape,
    modifier: Modifier = Modifier,
    smooth: Boolean = true,
    content: @Composable () -> Unit
) {
    val animated = if (smooth) {
        val s by animateFloatAsState(
            targetValue = fraction.coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 220)
        )
        s
    } else {
        fraction.coerceIn(0f, 1f)
    }
    Box(modifier = modifier.clip(shape)) {
        if (animated < 1f) {
            Box(modifier = Modifier.graphicsLayer { alpha = 0.25f }) { content() }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithContent {
                        // 0% 时实色层完全不画，只露影子；之后从左往右揭开
                        //（drawContent 须显式指向外层 ContentDrawScope：clipRect 的内层
                        // DrawScope 接收者会遮蔽隐式调用，Kotlin 直接报错）
                        if (animated > 0f) {
                            clipRect(right = size.width * animated) {
                                this@drawWithContent.drawContent()
                            }
                        }
                    }
            ) { content() }
        } else {
            content()
        }
    }
}

/** 传输 ghost 气泡：镜像真实气泡的形状/配色/内容，进度由 ProgressRevealBox 表达 */
@Composable
private fun TransferBubbleView(bubble: RadarChat.TransferBubble) {
    val mine = bubble.mine
    val shape = when (bubble.kind) {
        RadarChat.TransferKind.IMAGE -> RoundedCornerShape(16.dp)
        else -> RoundedCornerShape(
            topStart = 16.dp,
            topEnd = 16.dp,
            bottomStart = if (mine) 16.dp else 4.dp,
            bottomEnd = if (mine) 4.dp else 16.dp
        )
    }
    val widthModifier = when (bubble.kind) {
        RadarChat.TransferKind.IMAGE -> Modifier.widthIn(max = 220.dp)
        RadarChat.TransferKind.FILE -> Modifier.widthIn(max = 260.dp)
        RadarChat.TransferKind.TEXT -> Modifier.widthIn(max = 280.dp)
        RadarChat.TransferKind.EMOJI -> Modifier.widthIn(max = 120.dp)
        RadarChat.TransferKind.VOICE -> Modifier
    }
    val progress by bubble.progress.collectAsState()
    ProgressRevealBox(
        fraction = progress,
        shape = shape,
        modifier = widthModifier
    ) { TransferGhostContent(bubble) }
}

/** ghost 气泡内容：按 kind 镜像三种真实气泡的背景/图标/文案/内边距（不含点击交互） */
@Composable
private fun TransferGhostContent(bubble: RadarChat.TransferBubble) {
    val mine = bubble.mine
    val contentColor = if (mine) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface
    val subColor = if (mine) MiuixTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
    else MiuixTheme.colorScheme.onSurfaceContainerVariant
    // 图片气泡背景恒 surfaceContainer（与 ImageBubbleView 一致）；语音/文件/文字 mine 侧 primary
    val bg = if (mine && bubble.kind != RadarChat.TransferKind.IMAGE) MiuixTheme.colorScheme.primary
    else MiuixTheme.colorScheme.surfaceContainer
    Box(modifier = Modifier.background(bg)) {
        when (bubble.kind) {
            // 文字 ghost：镜像真实文本气泡的排版（shape 圆角由 TransferBubbleView 传入）
            RadarChat.TransferKind.TEXT -> Text(
                text = bubble.label,
                fontSize = 14.sp,
                color = contentColor,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .widthIn(max = 280.dp)
            )
            // 表情 ghost：直接显示真图（pid → 图库 URL），无 URL 时占位
            // 排版与 EmojiBubbleView 对齐（surfaceContainer 底 + 6dp 内边距 + Fit），
            // 交接瞬间才不会从「裁切满铺」跳变成「留白完整图」
            RadarChat.TransferKind.EMOJI -> {
                if (bubble.localModel != null) {
                    AsyncImage(
                        model = bubble.localModel,
                        contentDescription = "表情",
                        contentScale = ImageContentScale.Fit,
                        modifier = Modifier
                            .size(120.dp)
                            .padding(6.dp)
                    )
                } else {
                    Text(
                        text = "[表情]",
                        fontSize = 13.sp,
                        color = contentColor,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }
            RadarChat.TransferKind.IMAGE -> {
                val model = bubble.localModel
                if (model != null) {
                    AsyncImage(
                        model = model,
                        contentDescription = "图片",
                        contentScale = ImageContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().aspectRatio(1.25f)
                    )
                } else {
                    Text(
                        text = "[图片]",
                        fontSize = 13.sp,
                        color = subColor,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)
                    )
                }
            }
            RadarChat.TransferKind.VOICE -> Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = MgaideIcons.Mic,
                    contentDescription = "语音",
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "${bubble.seconds}\"", fontSize = 14.sp, color = contentColor)
            }
            RadarChat.TransferKind.FILE -> Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = MgaideIcons.File,
                    contentDescription = "文件",
                    tint = contentColor,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = bubble.label,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = contentColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (bubble.sizeBytes > 0) formatChatFileSize(bubble.sizeBytes) else "…",
                        fontSize = 11.sp,
                        color = subColor
                    )
                }
            }
        }
    }
}

// ══════════════════════════════ 富消息发送辅助（图片 / 语音 / 文件） ══════════════════════════════

/** 文件大小格式化（气泡副文本用） */
private fun formatChatFileSize(bytes: Long): String = when {
    bytes >= 1 shl 20 -> "%.1fMB".format(bytes / 1048576f)
    bytes >= 1 shl 10 -> "%.0fKB".format(bytes / 1024f)
    else -> "$bytes B"
}

/** 经 FileProvider 用系统应用打开私聊收到的文件 */
private fun openChatFile(context: android.content.Context, file: java.io.File, displayName: String) {
    runCatching {
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context, context.packageName + ".fileprovider", file
        )
        val mime = android.webkit.MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(RadarChat.fileExt(displayName))
            ?: "application/octet-stream"
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    android.content.Intent.FLAG_ACTIVITY_NEW_TASK
            )
        }
        context.startActivity(intent)
    }.onFailure {
        android.widget.Toast.makeText(context, "无法打开该文件", android.widget.Toast.LENGTH_SHORT).show()
    }
}

/** 文件气泡：文件名 + 大小，点击打开；媒体未就绪显示占位 */
@Composable
private fun FileBubbleView(
    body: MsgBody.File,
    mine: Boolean,
    remote: Boolean = false,
    modifier: Modifier = Modifier,
    onLongPress: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var mediaPath by remember(body.file) { mutableStateOf<String?>(null) }
    if (!remote) {
        // 防御：直接收到 b64 版消息（跨版本兼容），组合期落盘一次。
        // 必须 IO 线程：1MB 文件的 base64 解码 + MD5 + 写盘放主线程会把 UI 卡死数百毫秒
        LaunchedEffect(body.b64) {
            val b64 = body.b64 ?: return@LaunchedEffect
            val ext = RadarChat.fileExt(RadarChat.fileName(body.nameB64))
            val stored = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                RadarChat.storeMedia(context, b64, ext)
            }
            mediaPath = stored?.let { RadarChat.mediaFile(context, it)?.absolutePath }
        }
        LaunchedEffect(body.file) {
            mediaPath = body.file?.let { RadarChat.mediaFile(context, it)?.absolutePath }
        }
    }
    val name = RadarChat.fileName(body.nameB64)
    val bubbleShape = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = if (mine) 16.dp else 4.dp,
        bottomEnd = if (mine) 4.dp else 16.dp
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .widthIn(max = 260.dp)
            .clip(bubbleShape)
            .background(if (mine) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.surfaceContainer)
            .combinedClickable(
                hapticFeedbackEnabled = false,
                onLongClick = onLongPress,
                onClick = {
                    if (remote) {
                        android.widget.Toast.makeText(context, "该消息来自其它设备，无法查看", android.widget.Toast.LENGTH_SHORT).show()
                    } else {
                        val path = mediaPath
                        if (path != null) {
                            openChatFile(context, java.io.File(path), name)
                        } else {
                            android.widget.Toast.makeText(context, "文件未就绪", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Icon(
            imageVector = MgaideIcons.File,
            contentDescription = "文件",
            tint = if (mine) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface,
            modifier = Modifier.size(26.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = if (mine) MiuixTheme.colorScheme.onPrimary else MiuixTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = when {
                    remote -> "—"
                    mediaPath != null -> formatChatFileSize(java.io.File(mediaPath!!).length())
                    else -> "…"
                },
                fontSize = 11.sp,
                color = if (mine) MiuixTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                else MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
        }
    }
}

/** 图片压缩上限（最长边 px）：私聊预览足够，JPEG 后 base64 一般 200~400KB */
private const val CHAT_IMAGE_MAX_DIM = 1280

/**
 * uri → 压缩 JPEG → base64 → 走富消息协议发送。
 * 本机侧消息与接收端一样以 md5 文件名落盘（同图只存一份）。
 */
private fun sendImageFromUri(
    context: android.content.Context,
    uri: android.net.Uri,
    peerUid: String,
    peerName: String,
    host: String
) {
    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
        // ghost 气泡入口即创建（本地 uri 直接作预览图），解码/压缩/发送全程可见
        val bubble = RadarChat.beginTransfer(
            key = "send-img-" + System.nanoTime(),
            peerUid = peerUid,
            kind = RadarChat.TransferKind.IMAGE,
            label = "图片",
            localModel = uri.toString(),
            mine = true
        )
        val sent = runCatching {
            // 流式解码（decodeScaled 内部两次开流：先 bounds 后按需 sample）：
            // 任何大小的原图都不再整文件 readBytes——此前选 100MB+ 的图会先把整个文件吃进堆
            val bmp = decodeScaled { context.contentResolver.openInputStream(uri) }
                ?: run {
                    RadarChat.endTransfer(bubble)
                    return@launch notifySendFailed(context, "图片解码失败")
                }
            val out = java.io.ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 80, out)
            bmp.recycle()
            val b64 = android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
            if (b64.length > 1_500_000) {
                RadarChat.endTransfer(bubble)
                notifySendFailed(context, "图片过大，发送失败")
                return@launch
            }
            val mineFile = RadarChat.storeMedia(context, b64, "jpg")
            val mineText = if (mineFile != null) "[img:$mineFile]" else "[图片]"
            RadarChat.sendPayload(
                RadarChat.Peer(uid = peerUid, name = peerName, host = host),
                "[img:$b64]",
                mineText
            )
        }
        // 异常也要留痕：否则 Toast 落到「对方未在线」兜底，掩盖真实原因
        .onFailure {
            RadarChat.lastSendError = it.javaClass.simpleName + (it.message?.let { m -> ": $m" } ?: "")
        }.getOrDefault(false)
        // 成功即交接：ghost 补满后与真实消息同帧切换（endTransfer 内部带交接标记，
        // 真实消息不再播入场动画）；不能停留——多停一帧屏幕上就是两个同样的气泡
        if (sent) bubble.progress.value = 1f
        RadarChat.endTransfer(bubble)
        withContextOnUiThread(sent, context)
    }
}

/** 语音文件 → base64 → 富消息协议发送（[voice:base64:秒]）；须在协程内调用 */
private suspend fun sendVoiceFile(
    context: android.content.Context,
    file: java.io.File,
    seconds: Int,
    peerUid: String,
    peerName: String,
    host: String
): Boolean {
    // ghost 气泡：发送全程可见（录音完成即显示，含时长）
    val bubble = RadarChat.beginTransfer(
        key = "send-voice-" + System.nanoTime(),
        peerUid = peerUid,
        kind = RadarChat.TransferKind.VOICE,
        label = "语音",
        sizeBytes = file.length(),
        seconds = seconds,
        mine = true
    )
    val sent = runCatching {
        val b64 = android.util.Base64.encodeToString(file.readBytes(), android.util.Base64.NO_WRAP)
        if (b64.length > 1_500_000) {
            RadarChat.lastSendError = "语音过长"
            return@runCatching false
        }
        val mineFile = RadarChat.storeMedia(context, b64, "m4a")
        val mineText = if (mineFile != null) "[voice:$mineFile:$seconds]" else "[语音]${seconds}s"
        RadarChat.sendPayload(
            RadarChat.Peer(uid = peerUid, name = peerName, host = host),
            "[voice:$b64:$seconds]",
            mineText
        )
    }
    // 异常也要留痕：否则 Toast 会落到「对方未在线」兜底文案，掩盖真实原因
    .onFailure {
        RadarChat.lastSendError = it.javaClass.simpleName + (it.message?.let { m -> ": $m" } ?: "")
    }.getOrDefault(false)
    // 成功即交接：ghost 补满后与真实消息同帧切换（endTransfer 内部带交接标记，
    // 真实消息不再播入场动画）；不能停留——多停一帧屏幕上就是两个同样的气泡
    if (sent) bubble.progress.value = 1f
    RadarChat.endTransfer(bubble)
    return sent
}

/** b64 协议分界线：≤此值走 b64 行协议（兼容旧版本），>此值走 HTTP POST 大文件直传 */
private const val CHAT_FILE_MAX_BYTES = 1_000_000

/**
 * SAF uri → 读字节 → [file:b64:b64文件名] 富消息发送。
 * 文件名也 base64（字母表无冒号/竖线/方括号）；本机侧同样落盘 md5 文件名。
 */
private fun sendFileFromUri(
    context: android.content.Context,
    uri: android.net.Uri,
    peerUid: String,
    peerName: String,
    host: String
) {
    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
        val sent = runCatching {
            val name = queryDisplayName(context, uri) ?: "file"
            val nameB64 = android.util.Base64.encodeToString(
                name.toByteArray(Charsets.UTF_8), android.util.Base64.NO_WRAP
            )
            // 先流式落盘（内存占用恒定，与文件大小无关）：
            // >1MB 走 HTTP POST 直传（无大小上限，业界标准方案）；≤1MB 保持 b64 行协议（兼容旧版本）
            val stored = RadarChat.storeMediaFromUri(context, uri, RadarChat.fileExt(name))
                ?: return@launch notifySendFailed(context, "无法读取所选文件")
            val mediaFile = RadarChat.mediaFile(context, stored)
                ?: return@launch notifySendFailed(context, "无法读取所选文件")
            if (mediaFile.length() > CHAT_FILE_MAX_BYTES) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    android.widget.Toast.makeText(
                        context,
                        "正在发送大文件（${formatChatFileSize(mediaFile.length())}），请保持双方在同一网络…",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
                RadarChat.sendLargeFile(
                    RadarChat.Peer(uid = peerUid, name = peerName, host = host),
                    mediaFile,
                    nameB64
                )
            } else {
                // ≤1MB b64 协议：ghost 立即显示，成功补满后与真实消息同帧切换
                //（>1MB 的进度由 sendLargeFile 内部负责）
                val bubble = RadarChat.beginTransfer(
                    key = "send-file-b64-" + System.nanoTime(),
                    peerUid = peerUid,
                    kind = RadarChat.TransferKind.FILE,
                    label = name,
                    sizeBytes = mediaFile.length(),
                    mine = true
                )
                val b64 = android.util.Base64.encodeToString(mediaFile.readBytes(), android.util.Base64.NO_WRAP)
                val ok = RadarChat.sendPayload(
                    RadarChat.Peer(uid = peerUid, name = peerName, host = host),
                    "[file:$b64:$nameB64]",
                    "[file:$stored:$nameB64]"
                )
                if (ok) bubble.progress.value = 1f
                RadarChat.endTransfer(bubble)
                ok
            }
        }
        // 异常也要留痕（SAF 读取被拒/解码失败等）：否则 Toast 落到「对方未在线」兜底，
        // 真实原因（如 SecurityException）被吞掉，用户以为对方不在线
        .onFailure {
            RadarChat.lastSendError = it.javaClass.simpleName + (it.message?.let { m -> ": $m" } ?: "")
        }.getOrDefault(false)
        withContextOnUiThread(sent, context)
    }
}

/** SAF uri → 显示名（OpenableColumns.DISPLAY_NAME，退 lastPathSegment） */
private fun queryDisplayName(context: android.content.Context, uri: android.net.Uri): String? {
    return runCatching {
        context.contentResolver.query(
            uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { c ->
            if (c.moveToFirst()) c.getString(0)?.takeIf { it.isNotBlank() } else null
        } ?: uri.lastPathSegment?.takeIf { it.isNotBlank() }
    }.getOrNull()
}

/** 流式解码并按最长边 1280 降采样（两次开流：先 bounds 后 sample；全程不整读字节，内存与原图大小无关） */
private fun decodeScaled(open: () -> java.io.InputStream?): Bitmap? {
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        // inJustDecodeBounds 恒返回 null bitmap，以 outWidth/outHeight 判定是否可用
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= CHAT_IMAGE_MAX_DIM) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = open()?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        val maxSide = maxOf(bmp.width, bmp.height)
        if (maxSide > CHAT_IMAGE_MAX_DIM) {
            val scale = CHAT_IMAGE_MAX_DIM.toFloat() / maxSide
            val scaled = Bitmap.createScaledBitmap(
                bmp, (bmp.width * scale).toInt().coerceAtLeast(1),
                (bmp.height * scale).toInt().coerceAtLeast(1), true
            )
            if (scaled !== bmp) bmp.recycle()
            return scaled
        }
        bmp
    }.getOrNull()
}

private fun notifySendFailed(context: android.content.Context, reason: String) {
    android.widget.Toast.makeText(context, reason, android.widget.Toast.LENGTH_SHORT).show()
    RadarChat.lastSendError = reason
}

/** 发送结果统一在主线程 Toast（IO 协程里直接 Toast 会崩） */
private suspend fun withContextOnUiThread(sent: Boolean, context: android.content.Context) {
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
        if (!sent) {
            android.widget.Toast.makeText(
                context,
                "发送失败：" + (RadarChat.lastSendError ?: "对方未在线或未开启雷达"),
                android.widget.Toast.LENGTH_SHORT
            ).show()
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// 聊天时间标识（2026-12-12 用户「雷达页私聊页加入时间标识，显示设计学习小米短信」）
// ─────────────────────────────────────────────────────────────────────────────

/** 两条消息间隔超过这个时长就插一条时间分隔（小米短信的节奏感，5 分钟）。 */
private const val CHAT_TIME_DIVIDER_GAP_MS = 5 * 60 * 1000L

/**
 * 是否需要在 [current] 这条消息上方插入时间分隔。
 *
 * 小米短信的判据是「换了时段就标一次」，落成两条规则：
 *  · 跨自然日 → 必插（新的一天从日期开始）；
 *  · 同一天内间隔超过 5 分钟 → 插（聊完一段隔一会儿再说，重新起头）；
 *  · 连续聊天（间隔很短）→ 不插，避免满屏时间戳。
 */
private fun shouldShowChatTimeDivider(prevAt: Long, currentAt: Long): Boolean {
    if (currentAt - prevAt >= CHAT_TIME_DIVIDER_GAP_MS) return true
    return !sameLocalDay(prevAt, currentAt)
}

private fun sameLocalDay(a: Long, b: Long): Boolean {
    val calA = java.util.Calendar.getInstance().apply { timeInMillis = a }
    val calB = java.util.Calendar.getInstance().apply { timeInMillis = b }
    return calA.get(java.util.Calendar.YEAR) == calB.get(java.util.Calendar.YEAR) &&
        calA.get(java.util.Calendar.DAY_OF_YEAR) == calB.get(java.util.Calendar.DAY_OF_YEAR)
}

/**
 * 时间分隔文案（小米短信口径）：
 *  · 今天   → 「10:24」
 *  · 昨天   → 「昨天 18:03」
 *  · 今年内 → 「3月8日 18:03」
 *  · 跨年   → 「2024年3月8日 18:03」
 */
private fun formatChatTimeDivider(at: Long): String {
    val target = java.util.Calendar.getInstance().apply { timeInMillis = at }
    val now = java.util.Calendar.getInstance()
    val hhmm = String.format(
        "%02d:%02d",
        target.get(java.util.Calendar.HOUR_OF_DAY),
        target.get(java.util.Calendar.MINUTE),
    )
    if (sameLocalDay(now.timeInMillis, at)) return hhmm
    val yesterday = java.util.Calendar.getInstance().apply {
        timeInMillis = now.timeInMillis
        add(java.util.Calendar.DAY_OF_YEAR, -1)
    }
    if (sameLocalDay(yesterday.timeInMillis, at)) return "昨天 $hhmm"
    val month = target.get(java.util.Calendar.MONTH) + 1
    val day = target.get(java.util.Calendar.DAY_OF_MONTH)
    return if (target.get(java.util.Calendar.YEAR) == now.get(java.util.Calendar.YEAR)) {
        "${month}月${day}日 $hhmm"
    } else {
        "${target.get(java.util.Calendar.YEAR)}年${month}月${day}日 $hhmm"
    }
}

/**
 * 居中的时间分隔小字（小米短信样式：无胶囊底、无分割线，只有一行灰字）。
 *
 * 颜色取 onSurfaceContainerVariant 再降一档 alpha，保证在深浅两种底上都能读，
 * 又不会抢气泡的视觉重量。
 */
@Composable
private fun ChatTimeDivider(at: Long) {
    val text = remember(at) { formatChatTimeDivider(at) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant.copy(alpha = 0.6f),
        )
    }
}
