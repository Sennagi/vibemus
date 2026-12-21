package com.sennagiapp.mgaide.ui.tools

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import top.yukonga.miuix.kmp.utils.pressable
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import android.widget.Toast
import coil.compose.AsyncImage
import com.sennagiapp.mgaide.data.radar.RadarBlockStore
import com.sennagiapp.mgaide.data.radar.RadarCaptureRecord
import com.sennagiapp.mgaide.data.radar.RadarCaptureStore
import com.sennagiapp.mgaide.data.radar.recordKey
import com.sennagiapp.mgaide.data.radar.RadarChat
import com.sennagiapp.mgaide.data.radar.RadarPeerStore
import com.sennagiapp.mgaide.data.radar.RadarPrefs
import com.sennagiapp.mgaide.data.radar.RadarScanner
import com.sennagiapp.mgaide.data.radar.normalizeRadarAvatarUrl
import com.sennagiapp.mgaide.data.radar.resolveRadarAvatarUrl
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.service.RadarService
import com.sennagiapp.mgaide.ui.home.MgEditBottomBarContainer
import com.sennagiapp.mgaide.ui.home.MgFloatingGlassAction
import com.sennagiapp.mgaide.ui.home.editBarActionWidth
import com.sennagiapp.mgaide.ui.components.GlassTabTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.MgGlassTabRow
import com.sennagiapp.mgaide.ui.components.MgGlassTopBarAction
import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.TabRowVariant
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import com.sennagiapp.mgaide.viewmodel.MgUserProfile
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons



import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import com.sennagiapp.mgaide.ui.i18n.tr

@Composable
fun RadarScreen(
    onBack: () -> Unit,
    myProfile: MgUserProfile?,
) {
    val context = LocalContext.current
    val navController = LocalNavController.current
    val radarUsers by RadarScanner.radarUsers.collectAsState()
    val isScanning by RadarScanner.isScanning.collectAsState()
    val phoneHeading by RadarScanner.phoneHeading.collectAsState()
    val radarDirection by RadarScanner.radarDirection.collectAsState()

    // 屏蔽名单（本机屏蔽 + 对端屏蔽本机）：附近 / 私聊 / 记录三处统一过滤，
    // 屏蔽后立即消失，不必等下一轮扫描把条目剔除
    val myBlockedUids by RadarBlockStore.blocked.collectAsState()
    val peerBlockedUids by RadarBlockStore.blockedByPeers.collectAsState()
    val hiddenUids = remember(myBlockedUids, peerBlockedUids) { myBlockedUids + peerBlockedUids }
    val visibleRadarUsers = remember(radarUsers, hiddenUids) {
        if (hiddenUids.isEmpty()) radarUsers else radarUsers.filterNot { it.deviceId in hiddenUids }
    }

    // Android 17（targetSdk 37）起局域网 UDP/mDNS 需要 ACCESS_LOCAL_NETWORK 运行时权限，
    // 未授权时雷达的局域网通道会静默失效（表现为搜不到任何用户），先请求再启动；
    // 授权入口亦可走 设置-权限 页的「本地网络权限」开关
    val lanPermission = "android.permission.ACCESS_LOCAL_NETWORK"
    var lanPermissionGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < 37 ||
                ContextCompat.checkSelfPermission(context, lanPermission) == PackageManager.PERMISSION_GRANTED
        )
    }
    val lanPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        lanPermissionGranted = granted
        if (granted) {
            // 授权后重启雷达：UDP/NSD 通道此前被系统拦截，需要重新绑定
            RadarScanner.stopScan()
            RadarScanner.initialize(context)
            RadarScanner.startScan(
                myProfile?.uid ?: RadarPrefs.resolveRadarUid(context),
                myProfile?.username ?: RadarPrefs.resolveRadarName(context),
                myProfile?.uid == "Dev000" || myProfile?.username == "管理员"
            )
        }
    }

    val isAdmin = myProfile?.uid == "Dev000" || myProfile?.username == "管理员"
    // uid/昵称：登录用账号（实时取 VM 档案），未登录用自定义昵称，再退到本机匿名 uid
    val radarUid = myProfile?.uid ?: RadarPrefs.resolveRadarUid(context)
    val radarName = myProfile?.username?.takeIf { it.isNotBlank() }
        ?: RadarPrefs.getRadarNickname(context).takeIf { it.isNotBlank() }
        ?: ("MGAide-" + radarUid.takeLast(4))

    LaunchedEffect(Unit) {
        // 屏蔽名单：先把磁盘名单读进内存镜像，附近/私聊/记录的过滤立刻生效
        RadarBlockStore.load(context)
        if (!lanPermissionGranted) {
            lanPermissionLauncher.launch(lanPermission)
            return@LaunchedEffect
        }
        RadarScanner.initialize(context)
        // 持续模式：前台服务已在应用启动时开始广播/扫描（uid/昵称为最新），页面只负责渲染；
        // 仅在雷达未运行（页面模式/服务启动失败）时才由页面启动
        if (!RadarScanner.isScanning.value) {
            RadarScanner.startScan(radarUid, radarName, isAdmin)
        }
    }

    DisposableEffect(lanPermissionGranted) {
        val owner = if (lanPermissionGranted) RadarScanner.retainPage(context) else null
        onDispose { owner?.let { RadarScanner.releasePage(it) } }
    }

    // 后台私聊通知点击 → 应用回前台后自动进入对应会话
    LaunchedEffect(Unit) {
        RadarChat.pendingOpenPeer.collect { pending ->
            if (pending != null && RadarChat.consumePendingOpenPeer() != null) {
                navController?.push(
                    Route.RadarPrivateChat(
                        peerUid = pending.first,
                        peerName = pending.second,
                        peerHost = ""
                    )
                )
            }
        }
    }

    var tabIndex by remember { mutableIntStateOf(0) }

    // 记录页多选模式：长按行直接进入多选并选中该条（曲库页同款）；系统返回退出
    var recordEditMode by rememberSaveable { mutableStateOf(false) }
    val recordSelected = remember { mutableStateListOf<String>() }
    val screenScope = rememberCoroutineScope()
    var deletingRecords by remember { mutableStateOf(false) }
    BackHandler(enabled = recordEditMode) {
        recordEditMode = false
        recordSelected.clear()
    }

    // 记录 tab 数据：按「捕获时间 + 位置」分组（小标题=时间+位置，行=用户名+UID·留言），
    // 订阅 store 的内存镜像——新捕获（含授权「允许再次通知」后的再次捕获）落盘即插入列表，
    // 不必切 tab 才刷新；旧记录缺地址 / 只到市级时后台补录成街道级（Geocoder 反编码）
    val captureRecords by RadarCaptureStore.records.collectAsState()
    // 屏蔽名单过滤后再分组：被屏蔽用户的捕获记录不再展示（数据仍在磁盘，解除屏蔽即恢复）
    val visibleCaptureRecords = remember(captureRecords, hiddenUids) {
        if (hiddenUids.isEmpty()) captureRecords else captureRecords.filterNot { it.uid in hiddenUids }
    }
    val captureGroups = remember(visibleCaptureRecords) { groupCaptureRecords(visibleCaptureRecords) }
    LaunchedEffect(Unit) {
        // 11-06 白天那批只写了市级的记录，用落盘坐标补成街道级完整地址（失败保持原值）
        // 读取也交给它：upgradeRoughAddresses 内部先 load 再补全，不必单独再 load 一次。
        RadarCaptureStore.upgradeRoughAddresses(context)
    }
    // 私聊历史：有聊天记录的对端即使当前不在线也保留会话入口
    val chatHistory by RadarChat.messages.collectAsState()
    // 对端档案（备注/昵称/头像）：响应式流——备注保存后附近/私聊/记录/聊天标题实时刷新
    val peerProfiles by RadarPeerStore.profiles.collectAsState()
    // 头像/昵称补齐：聊天历史、捕获记录、对端档案里缺头像或昵称的 UID，进入雷达页即触发云端资料解析。
    // 原先只在记录 tab 触发，蓝牙/局域网的离线会话（只有聊天里带出的昵称）头像一直空着；
    // 预置账号（Dev000 / Dev001 / Dev007）走本地配置兜底，不去查服务端。
    val repairTargets = remember(peerProfiles, chatHistory, captureRecords) {
        val ids = LinkedHashSet<String>()
        chatHistory.keys.forEach { if (it.isNotBlank()) ids.add(it) }
        captureRecords.forEach { if (it.uid.isNotBlank()) ids.add(it.uid) }
        peerProfiles.forEach { (uid, p) ->
            if (p.avatarUrl.isBlank() || p.name.isBlank()) ids.add(uid)
        }
        ids.filter { uid ->
            !com.sennagiapp.mgaide.data.account.PresetAccounts.isPresetUid(uid) &&
                run {
                    val prof = peerProfiles[uid]
                    prof == null || prof.avatarUrl.isBlank() || prof.name.isBlank()
                }
        }
    }
    LaunchedEffect(repairTargets) {
        repairTargets.forEach { uid -> RadarScanner.fetchUserInfoByUid(uid) }
    }
    // 2026-12-19 用户「找不到毛怪文案优化：这个状态（空列表）时要显示在页面底边；
    // 如果是有对话列表的话，就跟在对话列表之下显示」：提示不再按「全局有没有联系人」判显隐，
    // 改为按**当前 tab 有没有列表**定位置 —— 空列表固定页面底边（pinnedContent），
    // 有列表则作为列表末尾一项跟在列表之下（见下方 currentTabHasList 与 no_monster_hint）。

    // 列表副文本：与该用户最新一条对话记录（替代原先的"BLE + UDP + NSD"来源通道标识）；
    // 自己发的加「我: 」前缀，图片/语音/表情显示类型摘要。无记录返回 null（不渲染副文本行）。
    // 通道隔离：蓝牙 tab（ble=true）只显示定向留言（channel=ble），局域网 tab 只显示 LAN 消息
    fun lastLineFor(uid: String, ble: Boolean): String? {
        val last = chatHistory[uid]
            ?.filter { if (ble) it.channel == "ble" else it.channel != "ble" }
            ?.lastOrNull() ?: return null
        val body = RadarChat.summarize(last.text)
        return (if (last.mine) "我: " else "") + body
    }

    // 长按用户卡片 → 弹出私聊设置弹窗（与会话页右上角入口同一 Sheet）。
    // 2026-12-19：弹窗改挂根级浮层 [RootOverlay]（见文件末尾），遮罩天然盖住顶栏，
    // 不再需要给顶栏单独压暗（之前那层 `topBarDim` 会在顶栏上糊出一整块灰底）。
    var sheetPeer by remember { mutableStateOf<Pair<String, String>?>(null) }
    // 底部「找不到毛怪」提示点开的引导弹窗
    var showNoMonsterGuide by remember { mutableStateOf(false) }

    // 显示名：备注优先，其次档案昵称/广播名（三大列表与聊天标题统一走这里）
    fun displayName(uid: String, fallback: String): String =
        peerProfiles[uid]?.remark?.takeIf { it.isNotBlank() }
            ?: peerProfiles[uid]?.name?.takeIf { it.isNotBlank() }
            ?: fallback

    // 原名：不含备注（私聊路由带入的名字用这个——备注另走显示优先级，不能被当成原名）
    fun realName(uid: String, fallback: String): String =
        peerProfiles[uid]?.name?.takeIf { it.isNotBlank() } ?: fallback

    // Tab 人数角标：**只计在线**（2026-10-24 用户口径；列表仍显示离线历史，但角标不数）。
    // 蓝牙 = BLE 扫描到的在线人数（屏蔽过滤后）；局域网 = 有 IP 的 LAN 在线人数；
    // 超过 99 人显示 (99+)，未超过显示实际人数（英文括号）
    val bleUsers = remember(visibleRadarUsers) { visibleRadarUsers.filter { "BLE" in it.technologies } }
    val bleOnlineIds = bleUsers.map { it.deviceId }.toSet()
    val nearbyCount = bleOnlineIds.size
    val lanOnlineIds = visibleRadarUsers.filter { !it.hostAddress.isNullOrBlank() }.map { it.deviceId }.toSet()
    val lanCount = lanOnlineIds.size
    fun peopleTag(count: Int): String = "(" + if (count > 99) "99+" else count.toString() + ")"

    // 三个 tab 的列表数据集中在顶层算一次：列表渲染与「找不到毛怪」提示的位置判断
    // （当前 tab 有没有列表）共用同一份数据，避免两处口径漂移。
    val offlineBle = remember(chatHistory, bleOnlineIds, hiddenUids, peerProfiles) {
        chatHistory.mapNotNull { (uid, msgs) ->
            // 蓝牙 tab 只看 ble 通道的历史会话（LAN 消息归局域网 tab）
            if (uid in bleOnlineIds || msgs.none { it.channel == "ble" }) return@mapNotNull null
            if (uid in hiddenUids) return@mapNotNull null
            val profile = peerProfiles[uid]
            RadarScanner.RadarUser(
                deviceId = uid,
                name = profile?.name?.takeIf { it.isNotBlank() }
                    ?: msgs.lastOrNull { !it.mine }?.fromName?.takeIf { it.isNotBlank() }
                    ?: ("MGAide-" + uid.takeLast(4)),
                avatarUrl = profile?.avatarUrl.orEmpty(),
                distanceMeters = 0.0,
                distanceText = "",
                technologies = emptyList()
            )
        }
    }
    val lanPeers = remember(visibleRadarUsers) {
        visibleRadarUsers.filter { !it.hostAddress.isNullOrBlank() }
    }
    val offlineLan = remember(chatHistory, lanOnlineIds, hiddenUids, peerProfiles) {
        chatHistory.mapNotNull { (uid, msgs) ->
            // 蓝牙定向留言不构成局域网会话（通道隔离）
            if (uid in lanOnlineIds || msgs.none { it.channel != "ble" }) return@mapNotNull null
            // 屏蔽名单（本机屏蔽 / 对端屏蔽本机）的会话直接不展示
            if (uid in hiddenUids) return@mapNotNull null
            // 对端档案：持久化的昵称/头像；无档案再退回消息内昵称、匿名 uid
            val profile = peerProfiles[uid]
            RadarScanner.RadarUser(
                deviceId = uid,
                name = profile?.name?.takeIf { it.isNotBlank() }
                    ?: msgs.lastOrNull { !it.mine }?.fromName?.takeIf { it.isNotBlank() }
                    ?: ("MGAide-" + uid.takeLast(4)),
                avatarUrl = profile?.avatarUrl.orEmpty(),
                distanceMeters = 0.0,
                distanceText = "",
                technologies = emptyList()
            )
        }
    }
    // 当前 tab 有没有列表（在线/离线用户卡、记录分组）：「找不到毛怪」随之定位置。
    val currentTabHasList = when (tabIndex) {
        0 -> bleUsers.isNotEmpty() || offlineBle.isNotEmpty()
        1 -> lanPeers.isNotEmpty() || offlineLan.isNotEmpty()
        else -> captureGroups.isNotEmpty()
    }

    MgListPage(
        // 工具页那张卡叫「毛怪雷达」，子页面标题与它统一
        title = if (recordEditMode) {
            if (recordSelected.isEmpty()) {
                tr("请选择记录", ja = "記録を選択してください", en = "Select records", hk = "請選擇記録")
            } else {
                tr(
                    "已选择${recordSelected.size}条",
                    ja = "${recordSelected.size}件を選択中",
                    en = "${recordSelected.size} selected",
                    hk = "已選擇${recordSelected.size}條",
                )
            }
        } else {
            tr("毛怪雷达", ja = "MGレーダー", en = "MG Radar", hk = "毛怪雷達")
        },
        // 编辑态标题三态用 key 驱动模板的标题交叉淡入，数字变化走渐变而非硬切
        titleCrossfadeKey = when {
            !recordEditMode -> "radar:normal"
            recordSelected.isEmpty() -> "radar:edit:none"
            else -> "radar:edit:${recordSelected.size}"
        },
        onBack = onBack,
        // 左侧：返回键 ↔ 关闭钮交叉淡入（与歌单页编辑态同一套）
        editingNavigationIcon = {
            MgGlassTopBarAction(
                icon = MgaideIcons.Close,
                iconSize = 28.dp,
                contentDescription = tr("完成", ja = "完了", en = "Done", hk = "完成"),
            ) {
                recordEditMode = false
                recordSelected.clear()
            }
        },
        editing = recordEditMode,
        // 记录 tab 编辑态下，给悬浮底栏让出高度（与歌单页同口径 120dp），最后几条记录不被挡住；
        // 其余情况回 null 走模板默认留白，不给没有底栏的 tab 白加一截空白。
        bottomContentPadding = if (tabIndex == 2 && recordEditMode) 120.dp else null,
        // 底部提示（2026-12-16 用户「雷达页底部显示和登录页底部的没有密码一样的提示文案，
        // 文案写"找不到毛怪"点击后弹窗显示这张图」）：固定在页面底部居中，样式同账号页「没有密码」。
        // 2026-12-19 用户「图里这个状态（空列表）时要显示在页面底边；有对话列表的话就跟在对话列表之下显示」：
        // 当前 tab 列表为空 → 固定在页面底边；列表非空 → 不在这里画，改为列表末尾一项
        // （见内容 lambda 末尾的 no_monster_hint），随列表滚动跟在对话列表之下。
        pinnedContent = {
            if (!currentTabHasList) Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    // 本页传了 floatingBottomContent，MgListPage 固定层只留 12dp 底距，
                    // 这里自行补导航栏避让，避免「找不到毛怪」压在手势条/按键上
                    .padding(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()),
                contentAlignment = Alignment.Center,
            ) {
                NoMonsterHint(onClick = { showNoMonsterGuide = true })
            }
        },
        floatingBottomContent = { miuixBackdrop, blurColors ->
            // 记录页多选底栏（2026-12-18 用户「换成歌单页的那种新悬浮底栏，动画特性做齐全」）：
            // MgEditBottomBarContainer（升降 + 模糊渐变，与 mini 播放器收放同一条曲线）
            // → MgFloatingGlassBar（玻璃胶囊外壳）→ MgFloatingGlassAction（条目带滑块按压反馈）。
            // 槽位必须常驻，显隐交给容器内部的 visible 驱动，退场动画才有机会播完。
            val barForeground = if (com.sennagiapp.mgaide.ui.theme.rememberEffectiveDarkTheme()) {
                Color.White
            } else {
                Color(0xFF1A1A1A)
            }
            MgEditBottomBarContainer(
                visible = tabIndex == 2 && recordEditMode,
                backdrop = miuixBackdrop,
                lightContent = barForeground == Color(0xFF1A1A1A),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                MgFloatingGlassAction(
                    label = tr("删除", ja = "削除", en = "Delete", hk = "刪除"),
                    icon = MgaideIcons.Delete,
                    enabled = recordSelected.isNotEmpty() && !deletingRecords,
                    onClick = delete@{
                        if (deletingRecords || recordSelected.isEmpty()) return@delete
                        val requested = recordSelected.toSet()
                        deletingRecords = true
                        screenScope.launch {
                            try {
                                val deleted = withContext(Dispatchers.IO) {
                                    val absent = requested.toMutableSet()
                                    RadarCaptureStore.deleteRecords(context, requested).forEach { absent.remove(it.recordKey()) }
                                    absent
                                }
                                recordSelected.removeAll(deleted)
                                if (recordSelected.isEmpty()) recordEditMode = false
                                val message = if (deleted.size == requested.size) "记录已删除" else "删除失败，请重试"
                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                            } finally {
                                deletingRecords = false
                            }
                        }
                    },
                    contentColor = barForeground,
                    modifier = editBarActionWidth(),
                )
                MgFloatingGlassAction(
                    label = tr("允许再次通知", ja = "再通知を許可", en = "Allow again", hk = "允許再次通知"),
                    icon = MgaideIcons.Info,
                    enabled = recordSelected.isNotEmpty() && !deletingRecords,
                    onClick = notify@{
                        if (deletingRecords) return@notify
                        val at = System.currentTimeMillis() + 5_000
                        captureRecords
                            .filter { it.recordKey() in recordSelected }
                            .map { it.uid }
                            .distinct()
                            .forEach { uid -> RadarScanner.allowNotifyAgain(uid, at) }
                        recordSelected.clear()
                        recordEditMode = false
                        Toast.makeText(context, "5秒后生效", Toast.LENGTH_SHORT).show()
                    },
                    contentColor = barForeground,
                    modifier = editBarActionWidth(),
                )
            }
        },
        actions = {
                // 2026-12-02 用户「毛怪雷达页的设置按钮图标素材大小不对，参考厦门页的来改」：
                // 与厦门页右上角设置钮同规格 —— 玻璃图标集 + 28dp。
                // 原来是 `MgaideIcons.Settings`（24dp 网格的 extended 集）画在默认 22dp，
                // 比左侧玻璃返回钮小一圈、也偏钝；玻璃集按 28dp 绘制才是顶栏标准尺寸。
                MgGlassTopBarAction(
                    icon = MgaideIcons.SettingsOutline,
                    contentDescription = "雷达设置",
                    iconSize = 28.dp,
                ) { navController?.push(Route.RadarSettings) }
        },
        // 轨道 tab 留在 GlassTopAppBar 的 bottomContent 槽位（2026-12-19 用户「现在颜色是对了，
        // 但是你这 tab 是下 list 的，我要在 TopAppBar」）。写法与投喂打赏 / 小镇助手 / 群聊推荐
        // 一致：左右让 GlassTabTopBarHorizontalPadding（= miuix 顶栏 HorizontalPadding 12dp，
        // 与返回钮左边缘对齐）、平板左对齐 / 手机居中；backdrop 不传，槽位内自动继承顶栏背板。
        // 长按弹窗已改挂根级 RootOverlay（见文件末尾）：遮罩天然盖住顶栏与 tab，
        // 不再需要 topBarDimAlpha 给顶栏单独糊一层灰底（之前顶栏发灰的根因）。
        topBarBottomContent = {
            BoxWithConstraints {
                val isTablet = maxWidth > 600.dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = GlassTabTopBarHorizontalPadding),
                    contentAlignment = if (isTablet) Alignment.TopStart else Alignment.Center
                ) {
                    MgGlassTabRow(
                        tabs = listOf("蓝牙" + peopleTag(nearbyCount), "局域网" + peopleTag(lanCount), "记录"),
                        selectedIndex = tabIndex,
                        onSelect = { tabIndex = it },
                        modifier = Modifier.fillMaxWidth(),
                        segmented = true,
                    )
                }
            }
        },
    ) {
        when (tabIndex) {
            // ── 附近：在线（BLE 扫描到）与离线（有 ble 通道历史会话）分组各成一张融合卡 ──
            // 与局域网 tab 同款逻辑（2026-10-24 用户口径：离线也显示，让用户看历史记录）
            0 -> {
                val onlineBle = bleUsers
                if (isScanning && onlineBle.isEmpty() && offlineBle.isEmpty()) {
                    item(key = "ble_empty") {
                        // 空态占满视口并垂直居中：转圈 + 扫描提示文案
                        RadarScanningEmptyState()
                    }
                }
                if (onlineBle.isNotEmpty()) {
                    item(key = "ble_online_card") {
                        FusedUserCard(users = onlineBle) { user ->
                            RadarUserItem(
                                user = user.copy(name = displayName(user.deviceId, user.name)),
                                lastLine = lastLineFor(user.deviceId, ble = true),
                                onLongPress = {
                                    sheetPeer = user.deviceId to realName(user.deviceId, user.name)
                                },
                                onClick = {
                                    navController?.push(
                                        Route.RadarBleChat(
                                            peerUid = user.deviceId,
                                            peerName = realName(user.deviceId, user.name)
                                        )
                                    )
                                },
                                fused = true,
                                statusText = "在线",
                                statusOnline = true
                            )
                        }
                    }
                }
                if (offlineBle.isNotEmpty()) {
                    item(key = "ble_offline_card") {
                        FusedUserCard(users = offlineBle) { user ->
                            RadarUserItem(
                                user = user.copy(name = displayName(user.deviceId, user.name)),
                                lastLine = lastLineFor(user.deviceId, ble = true),
                                onLongPress = {
                                    sheetPeer = user.deviceId to realName(user.deviceId, user.name)
                                },
                                onClick = {
                                    navController?.push(
                                        Route.RadarBleChat(
                                            peerUid = user.deviceId,
                                            peerName = realName(user.deviceId, user.name)
                                        )
                                    )
                                },
                                fused = true,
                                statusText = "离线"
                            )
                        }
                    }
                }
            }

            // ── 局域网：在线与不在线分组各成一张融合卡；行内不显示靠近/远离，右侧留空 ──
            1 -> {
                val onlinePeers = lanPeers
                val offlinePeers = offlineLan
                // 空态与蓝牙 tab 完全统一（2026-12-19 用户「局域网那里的加载没有蓝牙的那个文案的，
                // 统一一下」）：同样只在扫描中且无任何列表项时显示 —— 转圈 + 「请打开蓝牙与WIFI…」
                // 占满视口垂直居中（原来只有一颗贴顶 60dp 的转圈，且不看 isScanning）。
                if (isScanning && onlinePeers.isEmpty() && offlinePeers.isEmpty()) {
                    item(key = "lan_empty") {
                        RadarScanningEmptyState()
                    }
                }
                if (onlinePeers.isNotEmpty()) {
                    item(key = "lan_online_card") {
                        FusedUserCard(users = onlinePeers) { user ->
                            RadarUserItem(
                                user = user.copy(name = displayName(user.deviceId, user.name)),
                                lastLine = lastLineFor(user.deviceId, ble = false),
                                onLongPress = {
                                    sheetPeer = user.deviceId to realName(user.deviceId, user.name)
                                },
                                onClick = {
                                    navController?.push(
                                        Route.RadarPrivateChat(
                                            peerUid = user.deviceId,
                                            peerName = realName(user.deviceId, user.name),
                                            peerHost = user.hostAddress.orEmpty()
                                        )
                                    )
                                },
                                fused = true,
                                statusText = "在线",
                                statusOnline = true
                            )
                        }
                    }
                }
                if (offlinePeers.isNotEmpty()) {
                    item(key = "lan_offline_card") {
                        FusedUserCard(users = offlinePeers) { user ->
                            RadarUserItem(
                                user = user.copy(name = displayName(user.deviceId, user.name)),
                                lastLine = lastLineFor(user.deviceId, ble = false),
                                onLongPress = {
                                    sheetPeer = user.deviceId to realName(user.deviceId, user.name)
                                },
                                onClick = {
                                    navController?.push(
                                        Route.RadarPrivateChat(
                                            peerUid = user.deviceId,
                                            peerName = realName(user.deviceId, user.name),
                                            peerHost = user.hostAddress.orEmpty()
                                        )
                                    )
                                },
                                fused = true,
                                statusText = "离线"
                            )
                        }
                    }
                }
            }

            // ── 记录：捕获过的所有信号（小标题=捕获时间+位置，行=用户名+UID·擦肩留言） ──
            2 -> {
                if (captureGroups.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 60.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            MgInfiniteProgressIndicator()
                        }
                    }
                } else {
                    items(captureGroups, key = { it.key }) { group ->
                        // 长按小标题在「具体地址 ↔ 经纬度」间切换（与名片交换一致）
                        var showCoordinates by remember(group.key) { mutableStateOf(false) }
                        Box(
                            modifier = Modifier.combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {},
                                onLongClick = if (group.coordinateTitle != null) {
                                    { showCoordinates = !showCoordinates }
                                } else null
                            )
                        ) {
                            SmallTitle(
                                text = if (showCoordinates && group.coordinateTitle != null) {
                                    group.coordinateTitle!!
                                } else {
                                    group.title
                                },
                                modifier = Modifier.padding(start = 16.dp).offset(x = (-16).dp)
                            )
                        }
                        Card(
                            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                            cornerRadius = 20.dp,
                            insideMargin = PaddingValues(0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                group.records.forEach { record ->
                                    // 同一 uid 可能有多条记录（再次捕获各占一条），选中态按记录唯一键判定
                                    val key = record.recordKey()
                                    CaptureRow(
                                        record = record,
                                        displayName = displayName(record.uid, ""),
                                        avatarUrl = peerProfiles[record.uid]?.avatarUrl.orEmpty(),
                                        editMode = recordEditMode,
                                        selected = key in recordSelected,
                                        onToggleSelect = {
                                            if (key in recordSelected) {
                                                recordSelected.remove(key)
                                            } else {
                                                recordSelected.add(key)
                                            }
                                        },
                                        // 与曲库页一致：长按直接进入多选模式并选中该项
                                        onEnterEditMode = {
                                            recordEditMode = true
                                            recordSelected.clear()
                                            recordSelected.add(key)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        // 当前 tab 有对话列表时，「找不到毛怪」跟在列表之下（作为列表最后一项随滚动）；
        // 空列表时这一项不出现，由 pinnedContent 固定在页面底边（见上）。
        if (currentTabHasList) {
            item(key = "no_monster_hint") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    NoMonsterHint(onClick = { showNoMonsterGuide = true })
                }
            }
        }
    }

    // 长按用户卡片弹出的私聊设置弹窗：挂根级浮层（NavGraph 末尾 RootOverlayHost，zIndex 7f）。
    // 之前挂在 MgListPage 的 floatingBottomContent 里，位于 Scaffold 内容层 → 画在顶栏之下，
    // 遮罩盖不住顶栏（之前只能靠 topBarDimAlpha 手动把顶栏涂成灰色）；上浮到根级后遮罩
    // 天然覆盖顶栏与状态栏，与其它页面弹窗同一层级口径。
    com.sennagiapp.mgaide.ui.components.RootOverlay {
        sheetPeer?.let { (uid, name) ->
            RadarChatSettingsSheet(
                peerUid = uid,
                peerName = name,
                show = true,
                onDismiss = { sheetPeer = null }
            )
        }
    }

    // 「找不到毛怪」引导弹窗（点底部提示文案弹出）
    com.sennagiapp.mgaide.ui.home.RadarNoMonsterGuideDialog(
        show = showNoMonsterGuide,
        backdrop = com.sennagiapp.mgaide.ui.components.LocalSecondaryPageBackdrop.current,
        onFinish = { showNoMonsterGuide = false },
    )
}

/**
 * 「找不到毛怪」提示文案（可点，弹引导图）。空列表时挂在 pinnedContent 固定页面底边，
 * 有列表时作为列表末项跟在列表之下 —— 两处共用同一份样式与点击行为。
 */
@Composable
private fun NoMonsterHint(onClick: () -> Unit) {
    Text(
        text = tr("找不到毛怪", ja = "毛怪が見つかりません", en = "MG not found", hk = "搵唔到毛怪"),
        fontSize = 14.sp,
        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = top.yukonga.miuix.kmp.utils.SinkFeedback(),
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

/**
 * 雷达扫描空态：占满视口垂直居中，转圈 + 扫描提示文案。
 * 蓝牙 tab 与局域网 tab 共用这一份（2026-12-19 用户「局域网那里的加载没有蓝牙的那个文案的，统一一下」）。
 */
@Composable
private fun LazyItemScope.RadarScanningEmptyState() {
    Box(
        modifier = Modifier.fillParentMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MgInfiniteProgressIndicator()
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "请打开蓝牙与WIFI，扫描距离约15米内",
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * 用户行：左头像右文字（悬浮歌词页同款规格）。
 * 蓝牙 tab（fused=false）：整卡 miuix 按压反馈；右侧距离 + 缩小版信号条，信号条右侧带
 * 「↑/↓」小箭头（手机信号旁上下行箭头样式）表达靠近/远离；长按走 Card 自带 onLongPress。
 * 局域网 tab（fused=true）：融合卡内行——无卡片外壳、副文本不带趋势，
 * 右侧显示「在线/离线」状态文字；点击/长按走 combinedClickable；长按弹私聊设置弹窗。
 */
@Composable
private fun RadarUserItem(
    user: RadarScanner.RadarUser,
    onClick: () -> Unit,
    lastLine: String? = null,
    onLongPress: (() -> Unit)? = null,
    fused: Boolean = false,
    // 局域网融合卡行右侧的状态文字（在线/离线）；蓝牙 tab 不传
    statusText: String? = null,
    statusOnline: Boolean = false
) {
    if (fused) {
        val interactionSource = remember { MutableInteractionSource() }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MiuixTheme.colorScheme.surfaceContainer)
                .pressable(
                    interactionSource = interactionSource,
                    indication = MiuixIndication(MiuixTheme.colorScheme.onBackground)
                )
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongPress
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadarUserRowContent(
                user = user,
                lastLine = lastLine,
                showRight = false,
                nameColumnModifier = Modifier.weight(1f),
                statusText = statusText,
                statusOnline = statusOnline
            )
        }
    } else {
        Card(
            onClick = onClick,
            // 长按交给 Card 自身的 combinedClickable（miuix 0.9.3 起提供 onLongPress）：
            // 单一手势检测器，长按触发后内部 consumeUntilUp，抬手不会再补一次 onClick。
            // 旧写法是外层再挂一个独立长按检测器——内层 clickable 在「长按后原地抬手」时
            // 会把 up 当点击返回（waitForUpOrCancellation 的 changedToUp 分支不看 isConsumed），
            // 于是设置弹窗弹出的同时又被判成一次点击、顺手进了私聊页
            onLongPress = onLongPress,
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
            cornerRadius = 20.dp,
            showIndication = true, // 整卡覆盖 miuix 按压反馈
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .heightIn(min = 70.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadarUserRowContent(
                    user = user,
                    lastLine = lastLine,
                    showRight = true,
                    nameColumnModifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/** 局域网融合卡：一张 surfaceContainer 圆角卡包多个用户行（记录页同款结构） */
@Composable
private fun FusedUserCard(
    users: List<RadarScanner.RadarUser>,
    row: @Composable (RadarScanner.RadarUser) -> Unit
) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            users.forEach { row(it) }
        }
    }
}

/**
 * 雷达头像：URL 归一化（http→https、相对路径补域名）+ Coil 失败/空值回落名字首字。
 * 不再直接拿档案里的原始地址交给 AsyncImage——明文 http 被系统拦截或空地址时只剩一颗空灰圆。
 */
@Composable
private fun RadarAvatar(
    url: String,
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val context = LocalContext.current
    val fixed = remember(url) { normalizeRadarAvatarUrl(url) }
    var failed by remember(fixed) { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MiuixTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        if (fixed.isNotBlank() && !failed) {
            coil.compose.AsyncImage(
                model = coil.request.ImageRequest.Builder(context)
                    .data(fixed)
                    .crossfade(true)
                    .build(),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                onState = { st ->
                    when (st) {
                        is coil.compose.AsyncImagePainter.State.Error -> failed = true
                        is coil.compose.AsyncImagePainter.State.Success -> failed = false
                        else -> Unit
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (fixed.isBlank() || failed) {
            Text(
                text = name.trim().firstOrNull()?.toString().orEmpty().ifEmpty { "?" },
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
            )
        }
    }
}

/** 用户行内容：头像 + 名字/副文本 + 右侧（可选距离/缩小信号条/趋势箭头，或状态文字） */
@Composable
private fun RadarUserRowContent(
    user: RadarScanner.RadarUser,
    lastLine: String?,
    showRight: Boolean,
    // 名字/副文本列的 Modifier 由调用处传：weight 只在 RowScope 里可用（ChatToolItem 同款约定）
    nameColumnModifier: Modifier = Modifier,
    // 局域网融合卡行右侧的「在线/离线」状态文字；null 不渲染
    statusText: String? = null,
    statusOnline: Boolean = false
) {
    val avatarContext = LocalContext.current
    val resolvedAvatar = remember(user.deviceId, user.avatarUrl) {
        resolveRadarAvatarUrl(avatarContext, user.deviceId, user.avatarUrl)
    }
    RadarAvatar(url = resolvedAvatar, name = user.name)

    Spacer(modifier = Modifier.width(12.dp))

    Column(modifier = nameColumnModifier) {
        Text(
            text = user.name,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!lastLine.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = lastLine,
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    if (statusText != null) {
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = statusText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (statusOnline) MiuixTheme.colorScheme.primary
            else MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
    }

    if (showRight) {
        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = user.displayDistance,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(3.dp))
            // 缩小版信号强度条 + 趋势小箭头（手机信号旁上下行箭头样式）：
            // 底部对齐从矮到高，信号越强从左往右点亮越多；箭头 ↑=靠近 ↓=远离
            Row(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val level = when {
                    user.rssi >= -50 -> 4
                    user.rssi >= -65 -> 3
                    user.rssi >= -78 -> 2
                    user.rssi >= -90 -> 1
                    else -> 0
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    for (i in 1..4) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height((3 + (i - 1) * 3).dp)
                                .background(
                                    if (i <= level) MiuixTheme.colorScheme.primary
                                    else MiuixTheme.colorScheme.surface
                                )
                        )
                    }
                }
                when (user.trend) {
                    RadarScanner.RadarTrend.Approaching -> Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = "靠近中",
                        tint = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    RadarScanner.RadarTrend.Receding -> Icon(
                        imageVector = Icons.Rounded.ArrowDownward,
                        contentDescription = "远离中",
                        tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    RadarScanner.RadarTrend.Steady -> {}
                }
            }
        }
    }
}

/**
 * 记录行：标题=用户名（按 UID 解析），副文本=UID；左侧头像同样按 UID 解析（档案/云资料）。
 * 长按行为与曲库页一致：非多选态长按 → 直接进入多选模式并选中该项；多选态下点击/长按 → 切换选中。
 */
@Composable
private fun CaptureRow(
    record: RadarCaptureRecord,
    editMode: Boolean,
    selected: Boolean,
    onToggleSelect: () -> Unit,
    onEnterEditMode: () -> Unit,
    // 记录 uid-only（2026-10-24 大减法）：名字/头像由调用方按 UID 解析（对端档案+云资料）
    displayName: String,
    avatarUrl: String,
) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    // 选中态底色：与曲库页 RecommendationItem 同款（surfaceContainer 向白/黑轻微 lerp）
    val baseContainerColor = MiuixTheme.colorScheme.surfaceContainer
    val containerColor = if (editMode && selected) {
        if (baseContainerColor.luminance() < 0.5f) lerp(baseContainerColor, Color.White, 0.10f)
        else lerp(baseContainerColor, Color.Black, 0.06f)
    } else baseContainerColor
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(containerColor)
            .pressable(
                interactionSource = interaction,
                indication = MiuixIndication(MiuixTheme.colorScheme.onBackground)
            )
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    if (editMode) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleSelect()
                    }
                },
                onLongClick = {
                    if (editMode) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleSelect()
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onEnterEditMode()
                    }
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 头像：按 UID 解析（对端档案/云资料 + 预置账号兜底），URL 归一化、加载失败退首字
        val avatarContext = LocalContext.current
        val resolvedAvatar = remember(record.uid, avatarUrl) {
            resolveRadarAvatarUrl(avatarContext, record.uid, avatarUrl)
        }
        RadarAvatar(url = resolvedAvatar, name = displayName)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "UID${record.uid}",
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (editMode) {
            Spacer(modifier = Modifier.width(10.dp))
            Checkbox(
                state = if (selected) ToggleableState.On else ToggleableState.Off,
                onClick = { onToggleSelect() },
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

/** 记录分组：一个小标题（捕获时间+位置）+ 一张融合卡片内的若干用户行（设置-音频页样式）；
 *  coordinateTitle 为同一时间点的经纬度标题（长按小标题切换显示）；
 *  key 是 LazyColumn 唯一键（组内首条记录的 recordKey），与展示用 title 解耦 */
private data class CaptureGroup(
    val key: String,
    val title: String,
    val coordinateTitle: String?,
    val records: List<RadarCaptureRecord>
)

/**
 * 记录分组：同一分钟内同地点的捕获共卡；同一用户重复捕获另起一卡（标题精确到秒区分）。
 * 标题 = 时间（+ 城市地址，如有）；coordinateTitle = 长按切换显示的经纬度（如有坐标）。
 */
private fun groupCaptureRecords(records: List<RadarCaptureRecord>): List<CaptureGroup> {
    val timeFormat = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
    val secondFormat = SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault())
    class Builder(val timePrefix: String, val address: String) {
        val seenUids = mutableSetOf<String>()
        val records = mutableListOf<RadarCaptureRecord>()
    }
    val order = mutableListOf<Builder>()
    records.forEach { record ->
        val minute = timeFormat.format(Date(record.capturedAt))
        val address = record.city?.takeIf { it.isNotBlank() }.orEmpty()
        val target = order.lastOrNull {
            it.timePrefix == minute && it.address == address && record.uid !in it.seenUids
        }
        if (target != null) {
            target.seenUids.add(record.uid)
            target.records.add(record)
        } else {
            val repeated = order.any { it.timePrefix == minute && it.address == address }
            val prefix = if (repeated) secondFormat.format(Date(record.capturedAt)) else minute
            order.add(Builder(prefix, address).also {
                it.seenUids.add(record.uid)
                it.records.add(record)
            })
        }
    }
    return order.map { builder ->
        val lat = builder.records.firstNotNullOfOrNull { it.latitude }
        val lon = builder.records.firstNotNullOfOrNull { it.longitude }
        CaptureGroup(
            key = builder.records.first().recordKey(),
            title = if (builder.address.isNotBlank()) {
                builder.timePrefix + " · " + builder.address
            } else {
                builder.timePrefix
            },
            coordinateTitle = if (lat != null && lon != null) {
                val df = java.text.DecimalFormat("0.0000")
                builder.timePrefix + " · " + df.format(lat) + ", " + df.format(lon)
            } else null,
            records = builder.records
        )
    }
}

