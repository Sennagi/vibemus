package com.sennagiapp.mgaide.ui.tools

import com.sennagiapp.mgaide.data.town.TownTransferHistoryStore
import com.sennagiapp.mgaide.data.town.TownTransferRecord
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import com.sennagiapp.mgaide.data.network.TownBalanceEvents
import com.sennagiapp.mgaide.data.network.TownEconomyInfo
import com.sennagiapp.mgaide.data.network.TownGatewayClient
import com.sennagiapp.mgaide.data.radar.RadarScanner
import com.sennagiapp.mgaide.data.sync.NearbyCardTransport
import com.sennagiapp.mgaide.ui.components.MgDialogButton
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton
import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.sheetTitleBarInset
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import com.sennagiapp.mgaide.ui.settings.SettingsFieldCard
import com.sennagiapp.mgaide.ui.mine.nexioSheetBottomCropCompensationDp
import com.sennagiapp.mgaide.viewmodel.MgUserProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons



import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.SinkFeedback
import top.yukonga.miuix.kmp.utils.pressable
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import java.math.BigDecimal
import java.util.Locale
import java.util.UUID

private const val TRANSFER_OWNER = "town_coin_transfer"

/** 近距阈值：低于该 RSSI 视为对方还没靠近，不发起握手（约 1~2 米内） */
private const val NEARBY_TRANSFER_RSSI = -65

/** 添加收账人输入框的默认占位；验证失败后换成注册提示 */
private const val ADD_RECIPIENT_PLACEHOLDER = "输入对方毛吧 ID"
private const val ADD_RECIPIENT_FAIL_PLACEHOLDER = "对方未进行注册或绑定"

/** 握手总时长：超过仍未拿到对方响应就判失败 */
private const val HANDSHAKE_TIMEOUT_MS = 25000L

/** 接收方等待对方扣款结果的时长，超时后允许手动关闭 */
private const val TRANSFER_CONFIRM_TIMEOUT_MS = 40000L

/** 成功态绿圈：与小镇状态页同款绿 */
private val SuccessGreen = Color(0xFF4CAF50)

/** 发送方弹窗的阶段：选择收账人 → 表单 → 蓝牙握手+扣款 → 发送成功（自动关闭） */
private enum class SenderStage { Picker, Form, Handshake, Sent, Failed }

/**
 * 「转账」连底弹窗：先在「选择收账人」里挑用户自己添加的收账人（4 列网格，
 * 首位固定「添加」按钮，添加时经小镇网关验证对方已注册/绑定）
 * → 大头像 + 数量/备注表单 → 中间转圈等握手 → 对方响应后走服务器扣款 → 发送成功自动关闭。
 * 身份确认不在这做：开启「进入时验证身份」后进小镇助手页已经验过一次。
 *
 * 对方那一侧靠主页蓝牙通道上的 `CMD:TRANSFER|REQ|…` 指令弹出收款弹窗：
 * 收到请求先转圈，等本机把 DONE/FAIL 指令发过去才切结果态，最后由对方手动点确认收起；
 * 收款方收到 DONE 时同步写一条收入记录，让两边的「近期交易」都能看到这笔交易。
 * 憨币实际由发起方调用 Gateway 结算，蓝牙指令只负责通知，不承载资金。
 */
@Composable
fun TownCoinTransferSheet(
    show: Boolean,
    selfUid: String,
    selfProfile: MgUserProfile?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val uid = selfUid.trim()

    var recipient by rememberSaveable { mutableStateOf("") }
    var recipientName by rememberSaveable { mutableStateOf("") }
    var amountText by rememberSaveable { mutableStateOf("") }
    var reason by rememberSaveable { mutableStateOf("") }
    var balance by remember { mutableStateOf<TownEconomyInfo?>(null) }
    var balanceLoading by remember { mutableStateOf(false) }
    var stage by rememberSaveable { mutableStateOf(SenderStage.Picker) }
    var errorText by remember { mutableStateOf<String?>(null) }

    // 选择收账人 ↔ 转账表单的横向滑动进度：0 = 选择页，1 = 表单页。
    // 只动 offset，不动测量约束（包进动画容器会把 miuix 输入卡压成 0 高，8.6.036/037 装机复现过）
    val pageSlide = remember { Animatable(if (stage == SenderStage.Picker) 0f else 1f) }
    val slideScope = rememberCoroutineScope()
    var showDeleteDialog by remember { mutableStateOf(false) }
    // 标题栏目标页：按下动作（进入表单/返回）就切标题和按钮，不等滑动动画结束；
    // 页面本体仍由 stage + 滑动进度渲染，避免表单动画中途消失
    var headerPage by remember { mutableStateOf(if (stage == SenderStage.Picker) SenderStage.Picker else SenderStage.Form) }

    fun openFormPage() {
        headerPage = SenderStage.Form
        slideScope.launch {
            pageSlide.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
        }
    }

    /** 表单页左上角返回：好友列表从左滑回、表单向右滑出，标题当场切回选择页 */
    fun backToPickerPage(clearSelection: Boolean = false) {
        headerPage = SenderStage.Picker
        if (clearSelection) {
            recipient = ""
            recipientName = ""
            errorText = null
        }
        slideScope.launch {
            pageSlide.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
            if (stage == SenderStage.Form) stage = SenderStage.Picker
        }
    }

    // 用户自添加的预置收账人（选择收账人网格）
    val contacts = remember(uid) { mutableStateListOf<TownRecipientContact>() }
    LaunchedEffect(uid) {
        contacts.clear()
        contacts.addAll(TownRecipientStore.load(context, uid))
    }

    // 添加收账人弹窗状态：验证期间确定按钮显示加载圈，失败清空输入并换占位文案
    var showAddDialog by remember { mutableStateOf(false) }
    var addSubmitting by remember { mutableStateOf(false) }
    var addPlaceholder by remember { mutableStateOf(ADD_RECIPIENT_PLACEHOLDER) }
    var addResetTick by remember { mutableStateOf(0) }
    val addScope = rememberCoroutineScope()

    fun submitAddRecipient(raw: String) {
        val target = raw.trim()
        if (addSubmitting || target.isEmpty()) return
        addScope.launch {
            addSubmitting = true
            // 验证口径：小镇网关能返回玩家资料才算注册/绑定过（不能添加自己）
            val result = TownGatewayClient.queryPlayer(target)
            val registered = target != uid && result.isSuccess && result.data != null
            if (registered) {
                val name = result.data?.minecraft?.username?.takeIf { it.isNotBlank() } ?: target
                // 头像尽力补齐：2550505.com 取不到就留空走首字占位
                val avatar = runCatching { RadarScanner.fetchMgUserInfo(target).first }
                    .getOrNull().orEmpty()
                TownRecipientStore.append(context, uid, TownRecipientContact(target, name, avatar))
                contacts.clear()
                contacts.addAll(TownRecipientStore.load(context, uid))
                addPlaceholder = ADD_RECIPIENT_PLACEHOLDER
                showAddDialog = false
            } else {
                addPlaceholder = ADD_RECIPIENT_FAIL_PLACEHOLDER
                addResetTick++
            }
            addSubmitting = false
        }
    }
    var orderId by remember { mutableStateOf("") }
    var failureText by remember { mutableStateOf<String?>(null) }
    // 表单页 ↔ 状态页（转圈 / 结果）的纵向切换进度：0 = 表单页，1 = 状态页。
    // 表单输入卡不能进动画容器测量，所以只在宿主高度上插值，页面本身仍按原始约束测量
    val stageReveal = remember {
        Animatable(if (stage == SenderStage.Picker || stage == SenderStage.Form) 0f else 1f)
    }
    // 关闭后延迟复位：弹窗下降过程中保持当前画面（成功绿圈），降完再清空状态
    var closeTick by remember { mutableStateOf(0) }

    fun stopChannel() {
        NearbyCardTransport.stopHomeDetection(TRANSFER_OWNER)
    }

    fun backToForm(message: String? = null) {
        stage = if (recipientName.isBlank()) SenderStage.Picker else SenderStage.Form
        headerPage = stage
        // 重试直接回到表单页：滑页进度对齐阶段（进程恢复时进度可能不是 1）
        slideScope.launch {
            pageSlide.snapTo(if (stage == SenderStage.Form) 1f else 0f)
            stageReveal.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
        }
        orderId = ""
        errorText = message
    }

    fun closeSheet() {
        stopChannel()
        onDismiss()
        closeTick++
    }

    LaunchedEffect(closeTick) {
        if (closeTick == 0) return@LaunchedEffect
        delay(450)
        stageReveal.snapTo(0f)
        stage = SenderStage.Picker
        pageSlide.snapTo(0f)
        headerPage = SenderStage.Picker
        showDeleteDialog = false
        recipient = ""
        recipientName = ""
        amountText = ""
        reason = ""
        failureText = null
        errorText = null
    }

    LaunchedEffect(show, uid) {
        if (!show || uid.isEmpty()) return@LaunchedEffect
        balanceLoading = true
        balance = TownGatewayClient.queryBalance(uid)
        balanceLoading = false
    }

    val balanceText = when {
        uid.isEmpty() -> "未登录"
        balanceLoading -> "读取中…"
        balance == null -> "暂不可用"
        balance?.available != true -> "经济服务未就绪"
        else -> balance?.displayText() ?: "—"
    }

    fun validateInput(): String? {
        val target = recipient.trim()
        val amount = amountText.trim().toBigDecimalOrNull()
        return when {
            uid.isEmpty() -> "请先登录毛怪俱乐部账号"
            target.isEmpty() -> "请输入收款方毛吧 ID"
            target == uid -> "不能给自己转账"
            amount == null || amount <= BigDecimal.ZERO -> "请输入正确的憨币数量"
            balance?.available == true && amount > BigDecimal.valueOf(balance!!.balance) ->
                "余额不足，当前可用 ${balance!!.displayText()}"
            else -> null
        }
    }

    // 指纹阶段已移除：发起交易直接进入蓝牙握手
    val recipientKey = remember(recipient) { recipient.trim().filter { it.isLetterOrDigit() } }

    // 握手 + 扣款：扫描到收款方 UID 且已靠近 → 发指令拿对方 ACK → 调服务器转账 → 通知对方结果
    LaunchedEffect(stage, uid, recipientKey, orderId) {
        if (stage != SenderStage.Handshake || uid.isEmpty() || orderId.isEmpty()) return@LaunchedEffect
        NearbyCardTransport.initialize(context)
        NearbyCardTransport.startHomeDetection(
            context = context,
            deviceId = uid,
            deviceName = selfProfile?.username ?: "小镇助手",
            avatarUrl = selfProfile?.avatarUrl ?: "",
            isAdmin = uid == "Dev000" || selfProfile?.username == "管理员",
            owner = TRANSFER_OWNER,
            triggerExchange = false,
            scanEnabled = true,
            hostCommands = true,
        )

        val requestPayload = NearbyCardTransport.buildTransferRequest(
            orderId = orderId,
            uid = uid,
            name = selfProfile?.username.orEmpty(),
            amount = amountText.trim(),
            reason = reason.trim(),
        )
        val expectedAck = NearbyCardTransport.buildTransferAck(orderId)
        val deadline = System.currentTimeMillis() + HANDSHAKE_TIMEOUT_MS
        var peerAddress: String? = null
        var resultPayload: String? = null
        var succeeded = false
        var finished = false

        while (!finished && stage == SenderStage.Handshake && System.currentTimeMillis() < deadline) {
            val peer = findRecipientDevice(NearbyCardTransport.homeDiscoveredDevices.value, recipientKey)
            if (peer != null) {
                peerAddress = peer.deviceAddress
                val ack = NearbyCardTransport.sendHomeCommand(
                    context = context,
                    targetAddress = peer.deviceAddress,
                    payload = requestPayload,
                    awaitResponse = true,
                    timeoutMs = 6000L,
                ).getOrNull()
                if (ack == expectedAck) {
                    val result = TownGatewayClient.transferCoin(
                        mgclubId = uid,
                        recipientId = recipient.trim(),
                        amount = amountText.trim(),
                        reason = reason.trim(),
                    )
                    if (result.ok) {
                        succeeded = true
                        // 首页玩家卡与交易页余额靠这个版本号刷新
                        TownBalanceEvents.notifyChanged()
                        val data = result.data
                        balance = (balance ?: TownEconomyInfo(available = true)).copy(
                            balance = data?.senderBalance?.toDoubleOrNull() ?: balance?.balance ?: 0.0,
                            formatted = data?.senderBalance?.let { senderBalance ->
                                "$senderBalance ${data.currency?.takeIf { it.isNotBlank() } ?: "憨币"}"
                            } ?: balance?.formatted,
                        )
                        TownTransferHistoryStore.append(
                            context = context,
                            uid = uid,
                            record = TownTransferRecord(
                                orderId = data?.orderId,
                                recipientId = data?.recipientId ?: recipient.trim(),
                                recipientName = data?.recipientUsername,
                                amount = data?.amount ?: amountText.trim(),
                                currency = "憨币",
                                reason = reason.trim().takeIf { it.isNotEmpty() },
                                timestampMs = System.currentTimeMillis(),
                                avatarUrl = contacts.firstOrNull { it.uid == recipient.trim() }
                                    ?.avatarUrl.orEmpty(),
                                balanceAfter = data?.senderBalance?.takeIf { it.isNotBlank() },
                            ),
                        )
                    } else {
                        failureText = result.message ?: "转账失败，请稍后重试"
                    }
                    resultPayload = NearbyCardTransport.buildTransferNotify(
                        kind = if (result.ok) "DONE" else "FAIL",
                        orderId = orderId,
                    )
                    finished = true
                }
            }
            if (!finished) delay(700)
        }

        if (!finished && stage == SenderStage.Handshake) {
            failureText = "握手超时：请让对方停留在小镇助手页并靠近本机"
        }

        // 先把结果告诉对方（对方弹窗由转圈切到收款成功），再切本机状态：
        // 切阶段会重启这个协程，写在后面就发不出去了
        val address = peerAddress
        val payload = resultPayload
        if (address != null && payload != null) {
            repeat(2) { attempt ->
                NearbyCardTransport.sendHomeCommand(
                    context = context,
                    targetAddress = address,
                    payload = payload,
                    awaitResponse = false,
                    timeoutMs = 2500L,
                )
                if (attempt == 0) delay(200)
            }
        }

        if (stage == SenderStage.Handshake) {
            stage = if (succeeded) SenderStage.Sent else SenderStage.Failed
        }
        stopChannel()
    }

    // 发送成功：短暂展示后自动收起
    LaunchedEffect(stage) {
        if (stage != SenderStage.Sent) return@LaunchedEffect
        delay(1500)
        closeSheet()
    }

    DisposableEffect(Unit) {
        onDispose { NearbyCardTransport.stopHomeDetection(TRANSFER_OWNER) }
    }

    // 标题与标题栏按钮跟目标页走：返回一按下就切「选择收账人」+ 关闭按钮，
    // 滑动过程中就变化，和进入表单一样即时；状态页仍按真实阶段显示
    val headerStage = if (stage == SenderStage.Picker || stage == SenderStage.Form) headerPage else stage
    val title = when (headerStage) {
        SenderStage.Picker -> "选择收账人"
        SenderStage.Form -> "转账"
        SenderStage.Handshake -> "正在交易"
        SenderStage.Sent -> "发送成功"
        SenderStage.Failed -> "交易未完成"
    }
    // 握手与成功态不允许误关：成功态展示完绿圈会自动下降收起，期间也不需要标题栏按钮
    val headerLocked = stage == SenderStage.Handshake || stage == SenderStage.Sent

    MgaideBlurBottomSheet(
        show = show,
        title = title,
        backdrop = null,
        onDismissRequest = {
            if (!headerLocked) closeSheet()
        },
        startAction = {
            if (!headerLocked) {
                // 表单页左上角是返回：滑回选择收账人；其余阶段保持关闭（跟目标页即时切换）
                if (headerStage == SenderStage.Form) {
                    IconButton(onClick = { backToPickerPage() }) {
                        Icon(
                            imageVector = MgaideIcons.Back,
                            contentDescription = "返回选择收账人",
                            tint = MiuixTheme.colorScheme.onBackground,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                } else {
                    IconButton(onClick = { closeSheet() }) {
                        Icon(
                            imageVector = MgaideIcons.Close,
                            contentDescription = "关闭",
                            tint = MiuixTheme.colorScheme.onBackground,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        },
        endAction = {
            // 表单页右上角：删除当前收账人（先弹窗确认）
            if (headerStage == SenderStage.Form) {
                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(
                        imageVector = MgaideIcons.Delete,
                        contentDescription = "删除收账人",
                        tint = MiuixTheme.colorScheme.onBackground,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        },
    ) {
        // ⚠️ 别在表单外再包动画容器（Box+AnimatedVisibility/animateContentSize），
        // 也别给 Column 加 animateContentSize：它会把动画中的高度当作约束喂回子项，
        // miuix TextField 撑不住就被压成 0 高，三张输入卡叠成一坨、被固定高的「发起交易」按钮盖住
        // （2026-11-01 装机复现，弹窗整体塌到 200dp）。
        // 横向（选择 ↔ 表单）与纵向（表单 → 转圈/结果）两段切换都用 SubcomposeLayout：
        // 子项按父级原始约束测量，动画高度只作用于宿主自身。
        val pagesStage = if (stage == SenderStage.Picker || stage == SenderStage.Form) {
            stage
        } else {
            SenderStage.Form
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TransferStageHost(
                reveal = stageReveal,
                showPages = stage == SenderStage.Picker || stage == SenderStage.Form,
                showStatus = stage == SenderStage.Handshake ||
                    stage == SenderStage.Sent ||
                    stage == SenderStage.Failed,
                pages = {
                    SlidingPageHost(
                        slide = pageSlide,
                        secondPageVisible = pagesStage == SenderStage.Form,
                        firstPage = {
                            RecipientPicker(
                                contacts = contacts,
                                onSelect = { preset ->
                                    recipient = preset.uid
                                    recipientName = preset.name
                                    errorText = null
                                    stage = SenderStage.Form
                                    openFormPage()
                                },
                                onAdd = {
                                    addPlaceholder = ADD_RECIPIENT_PLACEHOLDER
                                    showAddDialog = true
                                },
                            )
                        },
                        secondPage = {
                            TransferForm(
                                recipientName = recipientName,
                                avatarUrl = contacts.firstOrNull { it.uid == recipient }?.avatarUrl.orEmpty(),
                                amountText = amountText,
                                onAmountChange = { amountText = sanitizeCoinAmount(it) },
                                reason = reason,
                                onReasonChange = { if (it.length <= 30) reason = it },
                                balanceText = balanceText,
                                errorText = errorText,
                                onStart = {
                                    // 淡出中的表单仍可点：只认第一次，避免重复下单
                                    if (stage == SenderStage.Form) {
                                        val error = validateInput()
                                        if (error != null) {
                                            errorText = error
                                        } else {
                                            errorText = null
                                            failureText = null
                                            focusManager.clearFocus(force = true)
                                            orderId = UUID.randomUUID().toString().take(8)
                                            stage = SenderStage.Handshake
                                            // 表单向下淡出、转圈与提示向下淡入（同步进行）
                                            slideScope.launch {
                                                stageReveal.animateTo(
                                                    targetValue = 1f,
                                                    animationSpec = tween(300, easing = FastOutSlowInEasing),
                                                )
                                            }
                                        }
                                    }
                                },
                            )
                        },
                    )
                },
                status = {
                    Box(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 300.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        when (stage) {
                            SenderStage.Handshake, SenderStage.Sent ->
                                TransferStatusProgress(succeeded = stage == SenderStage.Sent)

                            SenderStage.Failed -> TransferStatusFailed(
                                message = failureText,
                                onRetry = { backToForm() },
                                onClose = { closeSheet() },
                            )

                            else -> Unit
                        }
                    }
                },
            )
        }
    }

    AddRecipientDialog(
        show = showAddDialog,
        submitting = addSubmitting,
        placeholder = addPlaceholder,
        resetTick = addResetTick,
        onConfirm = { submitAddRecipient(it) },
        onDismiss = { showAddDialog = false },
    )

    DeleteRecipientDialog(
        show = showDeleteDialog,
        name = recipientName.ifBlank { recipient },
        onConfirm = {
            showDeleteDialog = false
            TownRecipientStore.remove(context, uid, recipient)
            contacts.clear()
            contacts.addAll(TownRecipientStore.load(context, uid))
            // 好友已删：滑回选择页并清掉当前选择
            backToPickerPage(clearSelection = true)
        },
        onDismiss = { showDeleteDialog = false },
    )
}

@Composable
private fun RecipientPicker(
    contacts: List<TownRecipientContact>,
    onSelect: (TownRecipientContact) -> Unit,
    onAdd: () -> Unit,
) {
    // 头像按 4 列排布，「添加」是网格的第一个格子，不是独立的一行
    val cells: List<TownRecipientContact?> = listOf(null) + contacts
    // 2026-12-05 用户口径「选择收账人弹窗默认直接占半屏高度，加内容的初始顶距和底距，
    // 参考 WebDAV 同步弹窗」：内容盒自己撑半屏（WebDAV 的 select 页同款做法），
    // 顶距让出 NexioUI 覆盖层标题栏（sheetTitleBarInset），底距给足 24dp。
    val pickerMinHeight = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp() / 2f
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = pickerMinHeight)
            .padding(top = sheetTitleBarInset)
            .padding(bottom = 24.dp)
    ) {
        cells.chunked(4).forEachIndexed { rowIndex, row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(4) { col ->
                    val index = rowIndex * 4 + col
                    val cell = row.getOrNull(col)
                    Box(modifier = Modifier.weight(1f)) {
                        when {
                            index == 0 ->
                                PickerCell(onClick = onAdd, modifier = Modifier.fillMaxWidth())
                            cell != null ->
                                PickerCell(
                                    contact = cell,
                                    onClick = { onSelect(cell) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                        }
                    }
                }
            }
        }
    }
}

/** 收账人网格单元：无参 = 添加按钮；带 contact = 头像 + 名字。按压用 miuix SinkFeedback 下沉反馈 */
@Composable
private fun PickerCell(
    contact: TownRecipientContact? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .pressable(interactionSource = null, indication = SinkFeedback())
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (contact == null) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MiuixTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "添加收账人",
                    tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "添加",
                fontSize = 11.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
        } else {
            TownPresetAvatar(
                url = contact.avatarUrl,
                initial = contact.name.ifBlank { contact.uid },
                size = 56.dp,
                fallbackFontSize = 20.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = contact.name.ifBlank { contact.uid },
                fontSize = 11.sp,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

/** 添加收账人弹窗：「居住」编辑弹窗同款 miuix WindowDialog（输入框 + 取消/确定）。 */
@Composable
private fun AddRecipientDialog(
    show: Boolean,
    submitting: Boolean,
    placeholder: String,
    resetTick: Int,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var draft by remember { mutableStateOf("") }

    // 每次打开都从空开始；验证失败时父级拨动 resetTick，清空输入让占位文案接管
    LaunchedEffect(show) {
        if (show) draft = ""
    }
    LaunchedEffect(resetTick) {
        if (resetTick > 0) draft = ""
    }

    MgaideWindowDialog(
        show = show,
        title = "添加收账人",
        summary = "对方需已在毛怪小镇注册并绑定",
        onDismissRequest = { if (!submitting) onDismiss() }
    ) {
        // 弹窗自带独立窗口，需把返回事件接到弹窗窗口上；开关关闭时直接关窗，打开时走 miuix 预测动画
        WindowNavigationEventBridge()
        WindowDialogBackGate { if (!submitting) onDismiss() }
        // miuix 按压反馈（2026-11-15 用户反馈「添加收账人弹窗的消极/积极按钮按压反馈请用 miuix」）：
        // WindowDialog 自带独立窗口，不会继承外层主题的 LocalIndication，取消/确定两个按钮
        // 就退化成 Material 涟漪（甚至没有反馈）。这里补上 miuix 的矩形变暗反馈。
        MiuixIndicationProvider {
        // 输入法让位只由 miuix 弹窗容器做（defaultWindowInsetsPadding = true 时 DialogContent
        // 已自带 imePadding）。这里不再叠 imePadding：两层让位时机不同，首帧会「顶上去又掉回来」。
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            // 2026-12-14 用户「添加收账人弹窗的输入框怎么是有一层绿色的，去掉」：
            // GlassTextField 的默认底色是 onBackground 调 alpha（为叠在玻璃背板上设计的），
            // 放进不透明弹窗面板后没有背板可混，直接露出主题色相（毛怪主题下偏绿）。
            // 与「居住」编辑弹窗同款：普通 TextField + 实色 surface 底色。
            TextField(
                value = draft,
                onValueChange = { draft = it },
                label = placeholder,
                useLabelAsPlaceholder = true,
                singleLine = true,
                cornerRadius = 20.dp,
                enabled = !submitting,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                colors = TextFieldDefaults.textFieldColors(
                    backgroundColor = MiuixTheme.colorScheme.surface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .heightIn(min = 56.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MgDialogTextButton(
                    text = "取消",
                    onClick = { if (!submitting) onDismiss() },
                    modifier = Modifier.weight(1f),
                )
                MgDialogButton(
                    modifier = Modifier.weight(1f),
                    onClick = { if (!submitting) onConfirm(draft) },
                    role = GlassDialogButtonRole.Primary,
                ) {
                    // 验证期间确定按钮整体变成居中加载圈（文章推荐页同款）
                    if (submitting) {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            MgInfiniteProgressIndicator(size = 22.dp)
                        }
                    } else {
                        Text(
                            text = "确定",
                            style = MiuixTheme.textStyles.button,
                        )
                    }
                }
            }
        }
        }
    }
}

/**
 * 表单页 ↔ 状态页（转圈 / 结果）的纵向切换宿主。
 *
 * 旧页面向下淡出、新页面从上方落下淡入，两边同时进行；宿主高度在两次测量高度之间
 * 按进度插值。与 [SlidingPageHost] 同口径：两页都用父级原始约束测量，动画高度绝不喂给
 * 子项（miuix 输入卡会被压成 0 高）。透明度与位移在 graphicsLayer 的绘制阶段读取进度，
 * 不触发重组。
 */
@Composable
private fun TransferStageHost(
    reveal: Animatable<Float, AnimationVector1D>,
    showPages: Boolean,
    showStatus: Boolean,
    pages: @Composable () -> Unit,
    status: @Composable () -> Unit,
) {
    SubcomposeLayout(modifier = Modifier.fillMaxWidth().clipToBounds()) { constraints ->
        val progress = reveal.value
        val pageConstraints = constraints.copy(minHeight = 0)
        val pagesPlaceable = if (showPages || progress < 1f) {
            subcompose("pages") {
                Box(
                    modifier = Modifier.graphicsLayer {
                        val p = reveal.value
                        alpha = 1f - p
                        translationY = p * 28.dp.toPx()
                    }
                ) { pages() }
            }.map { it.measure(pageConstraints) }.firstOrNull()
        } else null
        val statusPlaceable = if (showStatus || progress > 0f) {
            subcompose("status") {
                Box(
                    modifier = Modifier.graphicsLayer {
                        val p = reveal.value
                        alpha = p
                        translationY = -(1f - p) * 28.dp.toPx()
                    }
                ) { status() }
            }.map { it.measure(pageConstraints) }.firstOrNull()
        } else null

        val width = constraints.maxWidth
        val pagesHeight = pagesPlaceable?.height ?: 0
        val statusHeight = statusPlaceable?.height ?: pagesHeight
        val height = (pagesHeight + (statusHeight - pagesHeight) * progress)
            .roundToInt()
            .coerceIn(0, constraints.maxHeight)
        layout(width, height) {
            pagesPlaceable?.place(0, 0)
            statusPlaceable?.place(0, 0)
        }
    }
}

/**
 * 两页横向滑动的宿主（「选择收账人 ↔ 转账表单」与「小部件列表 ↔ 小部件详情/分类页」共用）。
 *
 * 两页始终用父级原始约束测量，动画中的高度只作用于宿主自己的 layout 尺寸、
 * 不会作为约束喂给子项（8.6.036/037 装机复现过：动画容器把压缩后的高度喂给
 * miuix 输入卡，三张卡被压成 0 高叠在一起）。宿主高度在两次测量高度之间按
 * 滑动进度插值，所以弹窗高度跟着滑动平滑变化，不是 0 帧变高。
 *
 * 两侧边缘在滑动中途用横向渐隐遮罩软化：新内容进出时不再被切出硬边；
 * 遮罩强度随 4p(1-p) 变化，静止在两端时强度为 0，不影响正常布局。
 *
 * [firstPageShift] 决定两页的运动关系：1 = 一级页也跟着左移出屏（整页互推，转账弹窗、
 * 小部件详情页都在用）；0 = 一级页原地不动、二级页从右侧盖上来（Android activity
 * 右滑入，2026-11-15 小部件「全部」页口径）。后者一级页左侧不能吃渐隐，且二级页必须
 * 自带一层不透明底色（[pageBackground]）—— 两页本身都没有背景，覆盖模式下不加底色
 * 就会「透出」下面那一页，观感就是用户说的「遮罩半透明」。
 */
@Composable
internal fun SlidingPageHost(
    slide: Animatable<Float, AnimationVector1D>,
    secondPageVisible: Boolean,
    firstPageShift: Float = 1f,
    /** 两页自带的不透明底色（覆盖模式下必填，取弹窗背景色，如 MiuixTheme.colorScheme.surface）。 */
    pageBackground: Color? = null,
    /**
     * 页面顶部圆角（仅 [pageBackground] 非空时生效）。覆盖模式下二级页要像个「新弹窗页」，
     * 左上角得自带和弹窗同半径的圆角（BlurBottomSheet 是 36dp），否则接缝是一条直角，
     * 参考实现里能明显看到那块圆角。滑到底时它与弹窗自己的圆角完全重合，看不出接缝。
     */
    pageCornerRadius: Dp = 0.dp,
    firstPage: @Composable () -> Unit,
    secondPage: @Composable () -> Unit,
) {
    SubcomposeLayout(
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
            // DstIn 渐隐需要离屏合成，否则会把遮罩混到弹窗背景上
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val p = slide.value
                val strength = (4f * p * (1f - p)).coerceIn(0f, 1f)
                // 覆盖模式（firstPageShift = 0）不画任何遮罩：接缝必须是硬边 ——
                // 2026-11-15 用户口径「你这遮罩半透明的，人家遮罩是这样的」，
                // 参考实现里新页就是一块不透明的面板整个盖上来，左缘一条干净直边。
                if (strength > 0.01f && firstPageShift >= 0.999f) {
                    val edge = 0.22f * strength
                    drawRect(
                        brush = Brush.horizontalGradient(
                            0f to Color.Transparent,
                            edge to Color.Black,
                            1f - edge to Color.Black,
                            1f to Color.Transparent,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                }
            }
    ) { constraints ->
        // 进度在测量阶段读取：滑动时只触发重新布局，不整页重组
        val progress = slide.value
        val showFirst = !secondPageVisible || progress < 1f
        val showSecond = secondPageVisible
        val pageConstraints = constraints.copy(minHeight = 0)
        // 覆盖模式：两页各自铺一层不透明底色，二级页才是「盖」上来而不是「透」上来
        @Composable
        fun Page(content: @Composable () -> Unit) {
            if (pageBackground == null) {
                content()
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(topStart = pageCornerRadius, topEnd = pageCornerRadius))
                        .background(pageBackground),
                ) {
                    content()
                }
            }
        }
        val firstPlaceable = if (showFirst) {
            subcompose("first") { Page(firstPage) }
                .map { it.measure(pageConstraints) }
                .firstOrNull()
        } else null
        val secondPlaceable = if (showSecond) {
            subcompose("second") { Page(secondPage) }
                .map { it.measure(pageConstraints) }
                .firstOrNull()
        } else null

        val width = constraints.maxWidth
        val firstHeight = firstPlaceable?.height ?: 0
        val secondHeight = secondPlaceable?.height ?: firstHeight
        val height = (firstHeight + (secondHeight - firstHeight) * progress)
            .roundToInt()
            .coerceIn(0, constraints.maxHeight)
        layout(width, height) {
            // firstPageShift = 0 时一级页原地不动，只有二级页从右侧盖上来
            firstPlaceable?.place(-(progress * width * firstPageShift).roundToInt(), 0)
            secondPlaceable?.place(((1f - progress) * width).roundToInt(), 0)
        }
    }
}

/** 删除收账人确认：悬浮弹窗（与添加弹窗同款 WindowDialog），取消 / 删除 */
@Composable
private fun DeleteRecipientDialog(
    show: Boolean,
    name: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    MgaideWindowDialog(
        show = show,
        title = "删除收账人",
        summary = "删除后「${name.ifBlank { "该好友" }}」不会出现在选择列表，需要时得重新添加",
        onDismissRequest = onDismiss
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate { onDismiss() }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MgDialogTextButton(
                text = "取消",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
            MgDialogTextButton(
                text = "删除",
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                role = GlassDialogButtonRole.Destructive,
            )
        }
    }
}

/** 头像加载三阶段：白色占位 → 模糊流光 → 头像模糊到清晰淡入；失败/无 URL 按调用方决定是否回落首字 */
private enum class AvatarPhase { White, Shimmer, Loaded, Failed }

/** 流光的底色：白占位上的浅灰，光带用纯白扫过 */
private val AvatarShimmerBase = Color(0xFFE9E9E9)

/**
 * 圆形头像：加载前白色占位圆块，加载后段变成模糊流光，成功后头像从模糊到清晰淡入。
 *
 * @param showInitialOnFailure 失败/无 URL 时是否回落显示名字首字。收款弹窗传 false，
 *        只保留「白 → 模糊 → 原图」的加载过程，不把首字糊到头像上。
 */
@Composable
internal fun TownPresetAvatar(
    url: String,
    initial: String,
    size: Dp,
    fallbackFontSize: androidx.compose.ui.unit.TextUnit,
    showInitialOnFailure: Boolean = true,
) {
    var imageState by remember(url) {
        mutableStateOf<AsyncImagePainter.State?>(null)
    }
    val phase = when {
        url.isBlank() -> AvatarPhase.Failed
        imageState is AsyncImagePainter.State.Success -> AvatarPhase.Loaded
        imageState is AsyncImagePainter.State.Error -> AvatarPhase.Failed
        imageState is AsyncImagePainter.State.Loading -> AvatarPhase.Shimmer
        else -> AvatarPhase.White
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MiuixTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(
            targetState = phase,
            animationSpec = tween(300),
            label = "avatarPhase",
            modifier = Modifier.fillMaxSize(),
        ) { current ->
            when (current) {
                AvatarPhase.White ->
                    Box(modifier = Modifier.fillMaxSize().background(Color.White))
                AvatarPhase.Shimmer -> AvatarShimmer()
                AvatarPhase.Loaded -> AvatarLoadedImage(url)
                AvatarPhase.Failed -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (showInitialOnFailure) Color.Transparent else Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    if (showInitialOnFailure) {
                        Text(
                            text = initial.take(1).ifBlank { "?" },
                            fontSize = fallbackFontSize,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                        )
                    }
                }
            }
        }
        // 驱动加载状态的隐形 AsyncImage：成功后从组合中移除，由 Loaded 阶段自己绘制
        if (phase != AvatarPhase.Loaded) {
            AsyncImage(
                model = url,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onState = { imageState = it },
            )
        }
    }
}

/** 加载后段的「模糊流光」：柔和光带周期扫过白底，示意快加载好了 */
@Composable
private fun AvatarShimmer() {
    val transition = rememberInfiniteTransition(label = "avatarShimmer")
    val sweep by transition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "avatarShimmerSweep",
    )
    var widthPx by remember { mutableStateOf(0f) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { widthPx = it.width.toFloat() }
            .background(
                Brush.linearGradient(
                    0f to AvatarShimmerBase,
                    0.42f to AvatarShimmerBase,
                    0.5f to Color.White,
                    0.58f to AvatarShimmerBase,
                    1f to AvatarShimmerBase,
                    start = Offset(sweep * widthPx, 0f),
                    end = Offset(sweep * widthPx + widthPx, widthPx),
                )
            )
    )
}

/** 成功阶段的头像：进入时带模糊+透明，随后动画到清晰（模糊到清晰） */
@Composable
private fun AvatarLoadedImage(url: String) {
    val reveal = remember(url) { Animatable(0f) }
    LaunchedEffect(url) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(450))
    }
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = reveal.value }
            .blur(((1f - reveal.value) * 8f).dp),
    )
}

@Composable
private fun TransferForm(
    recipientName: String,
    avatarUrl: String,
    amountText: String,
    onAmountChange: (String) -> Unit,
    reason: String,
    onReasonChange: (String) -> Unit,
    balanceText: String,
    errorText: String?,
    onStart: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // NexioUI 标题栏是覆盖层：表单页内容自己让出初始顶距；底部补整卡下移的裁切补偿
            .padding(top = sheetTitleBarInset)
            .padding(bottom = nexioSheetBottomCropCompensationDp()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        TownPresetAvatar(
            url = avatarUrl,
            initial = recipientName,
            size = 84.dp,
            fallbackFontSize = 30.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "转给 $recipientName",
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )

        Spacer(modifier = Modifier.height(18.dp))
        // 输入框复用设置页同款字段卡（surfaceContainer 底、20dp 圆角、最小 56dp 高）
        SettingsFieldCard(
            placeholder = "交易数量（憨币）",
            value = amountText,
            onValueChange = onAmountChange,
            keyboardType = KeyboardType.Decimal,
            isPassword = false,
        )
        SettingsFieldCard(
            placeholder = "备注（可选）",
            value = reason,
            onValueChange = onReasonChange,
            keyboardType = KeyboardType.Text,
            isPassword = false,
        )

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "可用余额",
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = balanceText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        errorText?.takeIf { it.isNotBlank() }?.let { message ->
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message,
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.error,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        MgDialogButton(
            onClick = onStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            cornerRadius = 18.dp,
            role = GlassDialogButtonRole.Primary,
        ) {
            Text(
                text = "确认转账",
                style = MiuixTheme.textStyles.button,
            )
        }
    }
}

/**
 * 握手转圈 → 成功的同一块内容：加载圈淡出缩小，绿色圆圈带白色 miuix 勾放大进场，
 * 下方提示文案同步淡出。成功态不再显示文字，随后由外层自动下降收起弹窗。
 */
@Composable
private fun TransferStatusProgress(succeeded: Boolean) {
    val morph = remember { Animatable(if (succeeded) 1f else 0f) }
    LaunchedEffect(succeeded) {
        if (succeeded) morph.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(64.dp), contentAlignment = Alignment.Center) {
            // 与名片交换页二维码加载前的指示器一致：22dp、miuix 默认灰色
            MgInfiniteProgressIndicator(
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        val t = (morph.value * 2f).coerceIn(0f, 1f)
                        alpha = 1f - t
                        scaleX = 1f - 0.35f * t
                        scaleY = 1f - 0.35f * t
                    },
            )
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .graphicsLayer {
                        val t = ((morph.value - 0.25f) / 0.75f).coerceIn(0f, 1f)
                        alpha = t
                        scaleX = 0.55f + 0.45f * t
                        scaleY = 0.55f + 0.45f * t
                    }
                    .clip(CircleShape)
                    .background(SuccessGreen),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MgaideIcons.Ok,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier
                        .size(30.dp)
                        .graphicsLayer {
                            alpha = ((morph.value - 0.35f) / 0.65f).coerceIn(0f, 1f)
                        },
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "请确认对方停留在小镇助手页，且双方蓝牙已开启",
            fontSize = 12.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .graphicsLayer { alpha = 1f - morph.value }
                .padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun TransferStatusFailed(
    message: String?,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "交易未完成",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.error
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message ?: "转账未完成，请稍后重试",
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MgDialogTextButton(
                text = "重试",
                onClick = onRetry,
                modifier = Modifier.weight(1f),
            )
            MgDialogTextButton(
                text = "关闭",
                onClick = onClose,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * 收款方弹窗：由发起方通过主页蓝牙通道发来的 `CMD:TRANSFER` 指令自动打开。
 * 收到请求先转圈等对方扣款，拿到 DONE 才显示收款成功，最后由本人点「确认」收起。
 * 收款成功即写一条收入记录到本地，并广播余额刷新，让收款方的「近期交易」也出现这笔。
 */
@Composable
fun TownIncomingTransferSheet(selfUid: String) {
    val context = LocalContext.current
    val signal by NearbyCardTransport.homeTransferSignal.collectAsState()
    // 发起方头像：取本机主页通道里已发现的同一台设备（网关资料不带头像，这里只作展示）
    val nearbyDevices by NearbyCardTransport.homeDiscoveredDevices.collectAsState()
    // 关闭动画期间信号已被清空，留最后一份内容继续渲染，避免闪白
    var shown by remember { mutableStateOf<NearbyCardTransport.HomeTransferSignal?>(null) }
    var timedOut by remember { mutableStateOf(false) }
    // 每个 orderId 只入账一次（重组/重放不会重复写记录）
    val recordedOrderIds = remember { mutableSetOf<String>() }

    LaunchedEffect(signal?.orderId, signal?.status) {
        val current = signal ?: return@LaunchedEffect
        shown = current
        if (current.status == "done" && recordedOrderIds.add(current.orderId)) {
            val uid = selfUid.trim()
            if (uid.isNotEmpty()) {
                val senderAvatar = NearbyCardTransport.homeDiscoveredDevices.value.firstOrNull {
                    current.fromUid.isNotBlank() && it.deviceId == current.fromUid
                }?.avatarUrl.orEmpty()
                // 到账后的余额：网关没有随收款下发的余额，单独查一次
                val balanceAfter = TownGatewayClient.queryBalance(uid)
                    ?.takeIf { it.available }
                    ?.let { String.format(Locale.CHINA, "%.2f", it.balance) }
                TownTransferHistoryStore.append(
                    context = context,
                    uid = uid,
                    record = TownTransferRecord(
                        orderId = current.orderId,
                        recipientId = current.fromUid,
                        recipientName = current.fromName,
                        amount = current.amount,
                        currency = "憨币",
                        reason = current.reason.takeIf { it.isNotBlank() },
                        timestampMs = System.currentTimeMillis(),
                        incoming = true,
                        avatarUrl = senderAvatar,
                        balanceAfter = balanceAfter,
                    ),
                )
                // 余额与近期交易列表都靠这个版本号刷新
                TownBalanceEvents.notifyChanged()
            }
        }
        if (current.status != "request") return@LaunchedEffect
        timedOut = false
        delay(TRANSFER_CONFIRM_TIMEOUT_MS)
        val latest = NearbyCardTransport.homeTransferSignal.value
        if (latest?.orderId == current.orderId && latest.status == "request") {
            timedOut = true
        }
    }

    fun dismiss() {
        timedOut = false
        NearbyCardTransport.clearHomeTransferSignal()
    }

    val current = shown
    val senderAvatar = current?.let { sig ->
        nearbyDevices.firstOrNull {
            (sig.deviceAddress.isNotBlank() && it.deviceAddress == sig.deviceAddress) ||
                (sig.fromUid.isNotBlank() && it.deviceId == sig.fromUid)
        }?.avatarUrl
    }.orEmpty()
    // 对方不一定是本机联系人，弹窗出现时主动补一次资料（失败节流在传输层）
    LaunchedEffect(signal?.fromUid) {
        val uid = signal?.fromUid.orEmpty()
        if (uid.isNotBlank()) NearbyCardTransport.fetchUserInfoByUid(uid)
    }
    MgaideBlurBottomSheet(
        show = signal != null && current != null,
        title = if (current == null) "收到转账" else incomingTransferTitle(current.fromName, current.fromUid),
        backdrop = null,
        onDismissRequest = { dismiss() },
        startAction = {
            IconButton(onClick = { dismiss() }) {
                Icon(
                    imageVector = MgaideIcons.Close,
                    contentDescription = "关闭",
                    tint = MiuixTheme.colorScheme.onBackground,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
    ) {
        if (current != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 只留头像 / UID / 金额；备注不在这里重复，近期交易列表里已有
                TownPresetAvatar(
                    url = senderAvatar,
                    initial = current.fromName.ifBlank { current.fromUid },
                    size = 84.dp,
                    fallbackFontSize = 30.sp,
                    showInitialOnFailure = false,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "UID： ${current.fromUid}",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${current.amount} 憨币",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface
                )

                // 收款完成不再显示任何状态文案，只保留头像 / UID / 金额
                if (current.status != "done") {
                    Spacer(modifier = Modifier.height(26.dp))
                    when {
                        current.status == "fail" -> {
                            Text(
                                text = "对方交易未完成",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "本次交易没有扣款，憨币余额不变",
                                fontSize = 13.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }

                        timedOut -> {
                            Text(
                                text = "等待对方完成支付超时",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MiuixTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "请让对方重试，或在交易记录里核对到账情况",
                                fontSize = 13.sp,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                textAlign = TextAlign.Center
                            )
                        }

                        else -> {
                            MgInfiniteProgressIndicator(modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "等待对方完成支付…",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "请保持在本页并靠近对方",
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                } else {
                    Spacer(modifier = Modifier.height(24.dp))
                }

                MgDialogButton(
                    onClick = { dismiss() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    cornerRadius = 18.dp,
                    role = GlassDialogButtonRole.Primary,
                ) {
                    Text(
                        text = "确认",
                        style = MiuixTheme.textStyles.button,
                    )
                }
            }
        }
    }
}

/** 收款标题：来自 {用户名}；用户名过长时只留 5 个字 + 省略号，避免把标题栏挤爆 */
private fun incomingTransferTitle(name: String, uid: String): String {
    val full = name.ifBlank { uid }
    val display = if (full.length > 6) full.take(5) + "…" else full
    return "来自 $display"
}

/** 扫描结果里挑收款方：UID 对上且已经靠近，取信号最强的一个 */
private fun findRecipientDevice(
    devices: List<NearbyCardTransport.NearbyDevice>,
    recipientKey: String,
): NearbyCardTransport.NearbyDevice? {
    if (recipientKey.isEmpty()) return null
    return devices
        .filter { it.rssi >= NEARBY_TRANSFER_RSSI }
        .filter { device ->
            val deviceKey = device.deviceId.filter { it.isLetterOrDigit() }
            deviceKey.isNotEmpty() &&
                (deviceKey.equals(recipientKey, ignoreCase = true) ||
                    // 部分系统广播的是短 UID（末 5 位），避免长 ID 匹配不上
                    (deviceKey.length <= 5 && recipientKey.endsWith(deviceKey, ignoreCase = true)))
        }
        .maxByOrNull { it.rssi }
}

/** 数量输入：只留数字与一个小数点，整数最多 12 位、小数最多 2 位 */
private fun sanitizeCoinAmount(raw: String): String {
    val filtered = raw.filter { it.isDigit() || it == '.' }
    val dotIndex = filtered.indexOf('.')
    val normalized = if (dotIndex < 0) {
        filtered.take(12)
    } else {
        val intPart = filtered.substring(0, dotIndex).take(12)
        val decPart = filtered.substring(dotIndex + 1).filter { it.isDigit() }.take(2)
        "$intPart.$decPart"
    }
    return if (normalized.startsWith(".")) "0$normalized" else normalized
}

private fun TownEconomyInfo.displayText(): String =
    formatted?.takeIf { it.isNotBlank() }
        ?: String.format("%.2f %s", balance, currency?.takeIf { it.isNotBlank() } ?: "憨币")
