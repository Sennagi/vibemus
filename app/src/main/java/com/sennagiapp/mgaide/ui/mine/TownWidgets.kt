package com.sennagiapp.mgaide.ui.mine

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.sennagiapp.mgaide.data.network.TownBalanceEvents
import com.sennagiapp.mgaide.data.network.TownGatewayClient
import com.sennagiapp.mgaide.ui.tools.TownRecipientContact
import com.sennagiapp.mgaide.ui.tools.TownRecipientStore
import com.sennagiapp.mgaide.ui.tools.TownStatusRepository
import com.sennagiapp.mgaide.ui.tools.TownStatusResult
import com.sennagiapp.mgaide.ui.tools.formatStatusClock
import com.sennagiapp.mgaide.ui.tools.statusBreakdownText
import com.sennagiapp.mgaide.data.town.TownTransferHistoryStore
import com.sennagiapp.mgaide.data.town.TownTransferRecord
import com.sennagiapp.mgaide.ui.tools.townSkinAssetSummary
import com.sennagiapp.mgaide.ui.tools.townSkinHeadBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 「毛怪小镇」小部件的数据快照（2026-11-13 新增分类）。
 *
 * 小镇本身没有本地数据库：可展示的东西只有两类 ——
 * 1) **本地就能拿到**：憨币转账流水（[TownTransferHistoryStore]）、收款人通讯录
 *    （[TownRecipientStore]），按 UID 分桶，进页面即可显示；
 * 2) **要过网关**：玩家资料 / 憨币余额 / 家园传送点（`TownGatewayClient.queryPlayer`）
 *    与服务器在线状态（[TownStatusRepository]）。
 *
 * 网关数据用 [TownWidgetCache] 做内存缓存 + 5 分钟节流，避免每次重组都打网络；
 * 转账成功后 [TownBalanceEvents] 会自增版本号，这里订阅它强制刷新一次余额。
 *
 * 2026-11-13 重做卡片时补了 [transferHistory] / [contacts] / [monitorStatuses]：
 * 新卡底部的柱状、斜纹、阶梯图必须画真实数据，不能拿装饰性假数据糊弄。
 */
internal data class TownWidgetSnapshot(
    val loading: Boolean = false,
    /** 是否已拿到网关数据（false 时卡片显示占位文案，不显示 0）。 */
    val remoteReady: Boolean = false,
    val playerName: String? = null,
    val online: Boolean = false,
    val balanceText: String? = null,
    val homesCount: Int = 0,
    val homeLabel: String? = null,
    /**
     * 可直接复制的传送指令（2026-11-14 新增）。
     *
     * 玩家往往有好几个家（home / farm / shop…），小部件的复制按钮只针对**名为 home** 的那个；
     * 没有就叫 home 的还是退第一个，保证「复制」永远有东西可复制。空 = 家园服务未就绪。
     */
    val homeCommand: String? = null,
    /**
     * 家园传送点的坐标纯文本（2026-11-14 用户口径「副文本下面加多一行显示坐标」）。
     *
     * 就是把 [homeCommand] 去掉 `/tp ` 前缀的那三个数，卡面上单独占一行；
     * 没有任何传送点时为空，那一行整行不画（不留空行）。
     */
    val homeCoords: String? = null,
    val statusText: String? = null,
    val statusDetail: String? = null,
    val statusOk: Boolean = true,
    val recentTransfer: TownTransferRecord? = null,
    val recentContact: TownRecipientContact? = null,
    /** 最近 7 笔流水，倒序；给「最近憨币」卡片画迷你柱状图。 */
    val transferHistory: List<TownTransferRecord> = emptyList(),
    /** 收款人通讯录；给「快捷交易」卡片提供真实人数。 */
    val contacts: List<TownRecipientContact> = emptyList(),
    /** 每个监控点的最后一次状态：1 在线 / 0 故障 / 3 维护，用于阶梯心跳图。 */
    val monitorStatuses: List<Int> = emptyList(),
    /** 与 [monitorStatuses] 一一对应的响应延迟，给阶梯图提供真实起伏，避免全在线时画成一条直线。 */
    val monitorPings: List<Int> = emptyList(),
)

internal object TownWidgetCache {
    /** 网关数据的节流窗口：小镇数据变化很慢，5 分钟足够，也避免切页时反复请求。 */
    private const val RefreshIntervalMs = 5 * 60 * 1000L

    private var cached: TownWidgetSnapshot? = null
    private var cachedUid: String? = null
    private var cachedAt: Long = 0L

    /** 只读本地部分（转账流水 + 通讯录），无网络也能立刻出内容。 */
    fun local(context: Context, uid: String?): TownWidgetSnapshot {
        val id = uid?.trim().orEmpty()
        if (id.isEmpty()) return TownWidgetSnapshot()
        val transfers = TownTransferHistoryStore.load(context, id)
        val contacts = TownRecipientStore.load(context, id)
        return TownWidgetSnapshot(
            recentTransfer = transfers.firstOrNull(),
            recentContact = contacts.firstOrNull(),
            transferHistory = transfers.take(7),
            contacts = contacts,
        )
    }

    /** 本地 + 网关（带 5 分钟缓存）。未登录直接返回本地部分。 */
    suspend fun refresh(context: Context, uid: String?): TownWidgetSnapshot {
        val local = local(context, uid)
        val id = uid?.trim().orEmpty()
        if (id.isEmpty()) {
            return local
        }
        val now = System.currentTimeMillis()
        val hit = cached
        // monitorStatuses 为空 = 当初就没拉到监控数据（老版本把失败态也缓存了），这种缓存不复用
        if (hit != null && cachedUid == id && now - cachedAt < RefreshIntervalMs &&
            hit.monitorStatuses.isNotEmpty()
        ) {
            // 命中缓存：本地流水可能刚更新（转账成功），所以本地字段用新的，远端字段复用缓存
            return local.copy(
                playerName = hit.playerName,
                online = hit.online,
                balanceText = hit.balanceText,
                homesCount = hit.homesCount,
                homeLabel = hit.homeLabel,
                homeCommand = hit.homeCommand,
                homeCoords = hit.homeCoords,
                statusText = hit.statusText,
                statusDetail = hit.statusDetail,
                statusOk = hit.statusOk,
                remoteReady = hit.remoteReady,
                monitorStatuses = hit.monitorStatuses,
                monitorPings = hit.monitorPings,
            )
        }

        val player = runCatching { TownGatewayClient.queryPlayer(id) }.getOrNull()?.data
        val economy = player?.economy
        val homes = player?.huskhomes
        // 复制按钮只针对名为 home 的那个传送点（2026-11-14 用户口径「只复制 home 那个」）；
        // 没有叫 home 的才退回第一个，保证按钮永远可用
        val homeEntry = homes?.homes?.firstOrNull { it.name.equals("home", ignoreCase = true) }
            ?: homes?.homes?.firstOrNull()
        val balanceText = when {
            economy == null -> null
            !economy.available -> tr("服务未就绪", ja = "サービス準備中", en = "Service not ready", hk = "服務未就緒")
            else -> economy.formatted?.takeIf { it.isNotBlank() }
                ?: String.format("%.2f %s", economy.balance, economy.currency.orEmpty())
        }
        val homeLabel = homeEntry?.let { h ->
            val server = listOfNotNull(h.server, h.world).filter { it.isNotBlank() }.joinToString("/")
            if (server.isBlank()) h.name else "${h.name} · $server"
        }
        // 与二级页「复制传送指令」同一格式（/tp x, y, z，坐标取整）
        val homeCommand = homeEntry?.let {
            String.format(Locale.US, "/tp %.0f, %.0f, %.0f", it.x, it.y, it.z)
        }
        // 卡片上单独一行的坐标（去掉 /tp 前缀），与复制指令同源，不会两处对不上
        val homeCoords = homeEntry?.let {
            String.format(Locale.US, "%.0f, %.0f, %.0f", it.x, it.y, it.z)
        }

        // 服务器状态：先用未过期的内存缓存，过期/没有就拉一次
        //（2026-11-14 用户反馈「我都下午了还显示刷新于早上八点」：原来 cached 不过期，
        // 小部件永远用第一次拉到的那份）
        //
        // 2026-11-15 用户反馈「小镇今天炸了吗页面能正常显示，但小部件显示网络异常/暂无监控数据」：
        // 公开状态接口偶尔一次失败（冷启动抢网络），结果被写进 5 分钟缓存；而页面自己刷新成功
        // 只更新 TownStatusRepository 的缓存，不会回写小部件这份 —— 于是整段时间只有小部件是灰的。
        // 这里失败补一次重试，并且失败结果不再入缓存（见下面的 remoteOk）。
        suspend fun loadStatus(): TownStatusResult? {
            TownStatusRepository.cachedIfFresh()?.takeIf { it.success }?.let { return it }
            val first = runCatching { TownStatusRepository.refresh() }.getOrNull()
            if (first?.success == true) return first
            delay(700)
            return runCatching { TownStatusRepository.refresh() }.getOrNull() ?: first
        }
        val statusResult = loadStatus()
        val monitors = statusResult?.page?.groups?.flatMap { it.monitors }.orEmpty()
        val heartbeats = statusResult?.heartbeats.orEmpty()
        val lastHeartbeats = monitors.mapNotNull { m -> heartbeats[m.id]?.lastOrNull() }
        val lastStatuses = lastHeartbeats.map { it.status }
        val lastPings = lastHeartbeats.map { it.ping }
        val downCount = lastStatuses.count { it == 0 }
        val onlineCount = lastStatuses.count { it == 1 }
        val maintenanceCount = lastStatuses.count { it == 3 }
        // status=2「检测中」（详情页那颗橙点）：既不是在线也不是故障，单独一档
        val pendingCount = lastStatuses.count { it == 2 }
        val lastTime = heartbeats.values.mapNotNull { it.lastOrNull()?.time }.maxOrNull()
        val statusText = when {
            statusResult?.success != true -> tr("网络异常", ja = "ネットワークエラー", en = "Network error", hk = "網絡異常")
            monitors.isEmpty() -> tr("暂无监控数据", ja = "監視データなし", en = "No monitor data", hk = "暫無監控數據")
            downCount > 0 && onlineCount + maintenanceCount + pendingCount == 0 -> tr("全部服务出现故障", ja = "すべてのサービスが停止中", en = "All services are down", hk = "全部服務出現故障")
            downCount > 0 -> tr("部分服务出现故障", ja = "一部のサービスが停止中", en = "Some services are down", hk = "部分服務出現故障")
            maintenanceCount > 0 && onlineCount + pendingCount == 0 -> tr("正在维护", ja = "メンテナンス中", en = "Under maintenance", hk = "正在維護")
            pendingCount > 0 -> tr("部分监控点检测中", ja = "一部の監視点を確認中", en = "Checking some monitors", hk = "部分監控點檢測中")
            else -> tr("所有服务运行正常", ja = "すべて正常に稼働中", en = "All services are healthy", hk = "所有服務運行正常")
        }
        val statusDetail = buildString {
            if (monitors.isNotEmpty()) {
                append(tr("共 ${monitors.size} 个监控点", ja = "全 ${monitors.size} か所", en = "${monitors.size} monitors", hk = "共 ${monitors.size} 個監控點"))
                append(statusBreakdownText(onlineCount, pendingCount, downCount, maintenanceCount))
            }
            formatStatusClock(lastTime)?.let { clock ->
                if (isNotEmpty()) append(" · ")
                append(tr("更新于 $clock", ja = "$clock 更新", en = "Updated $clock", hk = "更新於 $clock"))
            }
        }.ifBlank { null }

        val snapshot = local.copy(
            remoteReady = player != null,
            playerName = player?.minecraft?.username,
            online = player?.minecraft?.online == true,
            balanceText = balanceText,
            homesCount = homes?.homesCount ?: 0,
            homeLabel = homeLabel,
            homeCommand = homeCommand,
            homeCoords = homeCoords,
            statusText = statusText,
            statusDetail = statusDetail,
            statusOk = downCount == 0 && statusResult?.success == true,
            monitorStatuses = lastStatuses,
            monitorPings = lastPings,
        )
        // 远端一个都没拿到（网关 + 状态页全失败）时不要把这份写进 5 分钟缓存：
        // 否则「页面正常、小部件网络异常」会持续整个缓存窗口，用户只能等它过期
        if (player != null || statusResult?.success == true) {
            cached = snapshot
            cachedUid = id
            cachedAt = now
        }
        return snapshot
    }

    /** 转账成功等场景下丢弃缓存，让下一次进入立刻重拉余额。 */
    fun invalidate() {
        cached = null
        cachedUid = null
        cachedAt = 0L
    }
}

/**
 * 小镇小部件快照入口：先把本地流水/通讯录显示出来，再异步补网关数据。
 * 订阅 [TownBalanceEvents] 的版本号，转账完成后自动重拉一次余额。
 */
@Composable
internal fun rememberTownWidgetSnapshot(uid: String?): TownWidgetSnapshot {
    val context = androidx.compose.ui.platform.LocalContext.current
    val balanceVersion by TownBalanceEvents.version.collectAsState()
    var snapshot by remember(context, uid) {
        mutableStateOf(TownWidgetCache.local(context, uid))
    }
    LaunchedEffect(context, uid, balanceVersion) {
        if (balanceVersion > 0) TownWidgetCache.invalidate()
        snapshot = TownWidgetCache.local(context, uid)
        if (!uid.isNullOrBlank()) {
            snapshot = snapshot.copy(loading = true)
            snapshot = TownWidgetCache.refresh(context, uid)
            // 状态接口偶发失败（冷启动抢网络）会让小部件一直显示「网络异常 / 暂无监控数据」，
            // 而详情页自己刷新又能成功（2026-11-15 用户反馈）。这里短延迟补拉一次兜底。
            if (snapshot.monitorStatuses.isEmpty()) {
                delay(2500)
                TownWidgetCache.invalidate()
                snapshot = TownWidgetCache.refresh(context, uid)
            }
        }
    }
    return snapshot
}

// ── 卡片本体 ─────────────────────────────────────────────────────────────────
// 2026-11-13 用户口径「小镇的小部件设计太AI味了，没有设计感，参考如图重新做一批……
// 也可以参考音频、面基、打赏这些已有的小部件设计。要大胆点，必要时自己画图标」：
//
// 彻底弃用 MineGalleryCard。那一套「20sp 标题 + 10sp 副行 + 38dp 软色圆底图标 +
// 弹性留白把内容压到底部」六张卡共用，只换文字和强调色，正是模板味/AI 味的来源。
// 现在按参考图里 MIUI 系统小部件的语言重排：
//   · 纯色卡片、与全站小部件一致的 [MineWidgetCardRadius] 大圆角、无阴影，
//     卡内留白远多于文字（2026-11-13 用户口径「去掉阴影就行，大圆角保留」）；
//   · 数字是唯一主角：近黑超大字重 + 紧跟的小单位；彩色只出现在徽章和图表里，
//     不再把金额/数量本身整块染成强调色（沿用「听歌记录 / 交换记录 / 打赏」的克制）；
//   · 六张卡六种构图（大数字身份卡 / 金币插画 / 柱状 / 阶梯心跳 / 斜纹柱 / 衬线数字），
//     不共用版式；底部图表沿用「听歌记录」的 24 小时柱与「打赏」的整块药丸思路；
//   · 徽章、图标、金币插画全部 Canvas 自绘（MC 苦力怕脸、盾牌、双向箭头、圆环小屋、
//     双人、叠放金币），不再用 Material 默认图标。

private val TownBlue = Color(0xFF4C8DFF)
private val TownGold = Color(0xFFFFB500)
private val TownGoldLight = Color(0xFFFFD15C)
private val TownGreen = Color(0xFF3FCB72)
private val TownMint = Color(0xFF34C759)
private val TownPurple = Color(0xFF9B6BFF)
private val TownOrange = Color(0xFFFF7A45)
private val TownAlert = Color(0xFFFF9500)

/** 故障红：2026-11-14 起「故障」用红色，橙色专门留给「检测中」，两者不再混用。 */
private val TownDown = Color(0xFFFF3B30)
private val TownChartBlue = Color(0xFF3D7BFA)

/** 卡片底：白卡 + 全站统一大圆角，不加阴影（按压反馈仍由网格外层提供）。 */
@Composable
private fun TownWidgetSurface(
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(MineWidgetCardShape)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(14.dp),
        content = content,
    )
}

/** 参考图里的小灰标签：一律 11sp 上下、单行省略，不做多行说明。 */
@Composable
private fun TownLabel(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 11.sp,
    color: Color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.46f),
) {
    Text(
        text = text,
        modifier = modifier,
        fontSize = fontSize,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

private enum class TownGlyph { CREEPER, SHIELD, SWAP, HOUSE, PEOPLE }

/** 实心彩色圆徽章 + 白色自绘图形（参考图右上角的绿盾 / 粉花）。 */
@Composable
private fun TownBadge(
    accent: Color,
    glyph: TownGlyph,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
) {
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(accent),
        contentAlignment = Alignment.Center,
    ) {
        // 画布拉到 22dp：20dp 时苦力怕脸会糊成一堆小点（截图里像 X 形点阵）
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            drawTownGlyph(glyph, Color.White, accent)
        }
    }
}

/** 自绘图标，坐标按画布短边归一化；[holeColor] 用徽章底色挖出小屋的门。 */
private fun DrawScope.drawTownGlyph(glyph: TownGlyph, color: Color, holeColor: Color = Color.Transparent) {
    val w = size.minDimension
    val u = w / 8f
    when (glyph) {
        // MC 苦力怕脸：两只大方形眼 + 一竖一横的 T 形嘴。原先五块小方块在 34dp
        // 徽章里糊成了「X + 点阵」，这里减到四块、每块都放大。
        TownGlyph.CREEPER -> {
            drawRect(color = color, topLeft = Offset(u * 1.2f, u * 1.6f), size = Size(u * 2.2f, u * 2.2f))
            drawRect(color = color, topLeft = Offset(u * 4.6f, u * 1.6f), size = Size(u * 2.2f, u * 2.2f))
            drawRect(color = color, topLeft = Offset(u * 3.4f, u * 3.8f), size = Size(u * 1.2f, u * 2f))
            drawRect(color = color, topLeft = Offset(u * 2.4f, u * 5.4f), size = Size(u * 3.2f, u * 1.2f))
        }
        // 盾牌：状态卡沿用参考图「100 手机很安全」的那枚绿盾
        TownGlyph.SHIELD -> {
            val p = Path().apply {
                moveTo(w * 0.5f, w * 0.06f)
                lineTo(w * 0.9f, w * 0.23f)
                lineTo(w * 0.85f, w * 0.6f)
                cubicTo(w * 0.8f, w * 0.82f, w * 0.64f, w * 0.94f, w * 0.5f, w * 0.98f)
                cubicTo(w * 0.36f, w * 0.94f, w * 0.2f, w * 0.82f, w * 0.15f, w * 0.6f)
                lineTo(w * 0.1f, w * 0.23f)
                close()
            }
            drawPath(path = p, color = color)
        }
        // 双向箭头：憨币流水的收/支
        TownGlyph.SWAP -> {
            val t = w * 0.34f
            val b = w * 0.68f
            val sw = 2.dp.toPx()
            drawLine(color = color, start = Offset(w * 0.1f, t), end = Offset(w * 0.9f, t), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(color = color, start = Offset(w * 0.68f, t - u * 1.1f), end = Offset(w * 0.9f, t), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(color = color, start = Offset(w * 0.68f, t + u * 1.1f), end = Offset(w * 0.9f, t), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(color = color, start = Offset(w * 0.1f, b), end = Offset(w * 0.9f, b), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(color = color, start = Offset(w * 0.32f, b - u * 1.1f), end = Offset(w * 0.1f, b), strokeWidth = sw, cap = StrokeCap.Round)
            drawLine(color = color, start = Offset(w * 0.32f, b + u * 1.1f), end = Offset(w * 0.1f, b), strokeWidth = sw, cap = StrokeCap.Round)
        }
        // 白色小屋：原先「圆环套小屋」在 34dp 里糊成一个靶心（截图里完全看不出房子），
        // 改成单一三角屋顶 + 房身 + 用底色挖出的门，轮廓一眼可辨。
        TownGlyph.HOUSE -> {
            val roof = Path().apply {
                moveTo(w * 0.5f, w * 0.08f)
                lineTo(w * 0.94f, w * 0.47f)
                lineTo(w * 0.06f, w * 0.47f)
                close()
            }
            drawPath(path = roof, color = color)
            drawRect(color = color, topLeft = Offset(w * 0.2f, w * 0.5f), size = Size(w * 0.6f, w * 0.4f))
            drawRect(color = holeColor, topLeft = Offset(w * 0.42f, w * 0.66f), size = Size(w * 0.16f, w * 0.24f))
        }
        // 双人：收款人通讯录
        TownGlyph.PEOPLE -> {
            drawCircle(color = color, radius = u * 1.15f, center = Offset(u * 2.8f, u * 2.7f))
            drawCircle(color = color, radius = u * 0.9f, center = Offset(u * 5.9f, u * 3f))
            drawArc(
                color = color,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(u * 0.9f, u * 4.3f),
                size = Size(u * 3.8f, u * 3.4f),
            )
            drawArc(
                color = color,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(u * 4.4f, u * 4.6f),
                size = Size(u * 3f, u * 2.9f),
            )
        }
    }
}

/**
 * 憨币余额卡右下角的插画：三枚叠放金币 + 内圈高光。
 * 截图里那块实心灰椭圆像一坨污渍、白色方孔又让金币像纽扣，两处都去掉。
 */
private fun DrawScope.drawTownCoin(cx: Float, cy: Float, r: Float, color: Color) {
    drawCircle(color = color, radius = r, center = Offset(cx, cy))
    // 细内圈 = 硬币边缘；左上高光弧 = 反光。不画中心孔/点，否则又变成纽扣。
    drawCircle(
        color = Color.White.copy(alpha = 0.5f),
        radius = r * 0.74f,
        center = Offset(cx, cy),
        style = Stroke(width = r * 0.07f),
    )
    drawArc(
        color = Color.White.copy(alpha = 0.75f),
        startAngle = 200f,
        sweepAngle = 68f,
        useCenter = false,
        topLeft = Offset(cx - r * 0.86f, cy - r * 0.86f),
        size = Size(r * 1.72f, r * 1.72f),
        style = Stroke(width = r * 0.1f, cap = StrokeCap.Round),
    )
}

@Composable
private fun TownCoinIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // 2026-11-14 用户口径「金币图案底距太大了，要等于右边距」：
        // 三枚币的包围盒右边距是 0.10w（最右 0.90w），底部原来却留了 0.18h（最低 0.82h），
        // 视觉上就是吊在卡中间偏上。画布是正方形，整体下移 0.08w 后底部留白正好也是 0.10w。
        drawTownCoin(w * 0.28f, h * 0.62f + w * 0.08f, w * 0.2f, Color(0xFFF09A00))
        drawTownCoin(w * 0.72f, h * 0.64f + w * 0.08f, w * 0.18f, TownGold)
        drawTownCoin(w * 0.5f, h * 0.42f + w * 0.08f, w * 0.24f, TownGoldLight)
    }
}

/**
 * 最近 7 笔憨币：折线图（2026-11-14 用户口径「柱子有点奇怪，改成折线图吧」）。
 *
 * 存储顺序是最新在前，画之前倒成左→右的时间顺序；金额按最大值归一化到卡片高度。
 * 折线下方铺一层很淡的填充表示"趋势"，最后一个点加一圈光晕，底部保留听歌记录那套虚线基线。
 * 没有流水时只留基线，不画一条贴底的折线（免得像"余额一直是 0"）。
 */
@Composable
private fun TownTransferSparkline(
    records: List<TownTransferRecord>,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val track = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.13f)
    Canvas(modifier = modifier.fillMaxWidth().height(34.dp)) {
        val n = 7
        val base = size.height - 2.dp.toPx()
        drawLine(
            color = track,
            start = Offset(0f, base),
            end = Offset(size.width, base),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx()), 0f),
        )
        if (records.isEmpty()) return@Canvas
        val amounts = List(n) { i ->
            records.getOrNull(n - 1 - i)?.amount?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        }
        val max = amounts.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
        val stepX = size.width / (n - 1)
        val topPad = 4.dp.toPx()
        val points = amounts.mapIndexed { i, v ->
            val ratio = (v / max).toFloat().coerceIn(0f, 1f)
            Offset(i * stepX, base - (base - topPad) * ratio)
        }
        val line = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
        }
        val fill = Path().apply {
            addPath(line)
            lineTo(points.last().x, base)
            lineTo(points.first().x, base)
            close()
        }
        drawPath(fill, accent.copy(alpha = 0.12f))
        drawPath(
            path = line,
            color = accent,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        points.forEachIndexed { i, point ->
            val last = i == points.lastIndex
            if (last) drawCircle(accent.copy(alpha = 0.18f), radius = 5.dp.toPx(), center = point)
            drawCircle(accent, radius = if (last) 3.dp.toPx() else 2.dp.toPx(), center = point)
        }
    }
}

private val TownAmountPattern = Regex("^\\s*([\\d,]+(?:\\.\\d+)?)\\s*(.*)$")

/** 把 "1280.50 憨币" 拆成数字 + 小单位；"服务未就绪" 之类非数字文案返回 null。 */
private fun splitTownBalance(text: String?): Pair<String, String>? {
    val match = text?.let { TownAmountPattern.find(it) } ?: return null
    return match.groupValues[1] to match.groupValues[2].trim().ifEmpty { tr("憨币", ja = "憨幣", en = "coins", hk = "憨幣") }
}

/**
 * 余额简写（2026-11-14 用户口径「过万的话省略 k 以后的数量，比如 100,000 写成 100k」）。
 *
 * 不足一万保持网关给的原文（已经带千分位）；过万直接取整到 k，不再显示后面的零头。
 */
private fun formatTownBalanceAmount(digits: String): String {
    val raw = digits.replace(",", "").trim().toDoubleOrNull() ?: return digits
    if (raw < 10_000.0) return digits
    return "${(raw / 1000.0).toInt()}k"
}

private fun townTransferDate(ms: Long): String =
    if (ms <= 0L) tr("最近一笔", ja = "直近", en = "Latest", hk = "最近一筆") else SimpleDateFormat(tr("M月d日", ja = "M月d日", en = "MMM d", hk = "M月d日"), Locale.CHINA).format(Date(ms))

// ── 六张卡（每张一个构图，不再共用 MineGalleryCard 版式）────────────────────

/**
 * 我的皮肤（原「小镇玩家」卡，2026-11-14 用户口径改版）。
 *
 * 排版照「名片交换」：20sp 大标题 + 10sp 副文本 + 大片留白。副文本就是小镇助手
 * 「皮肤模型 → 皮肤图片素材」右侧那行文案（自选图片时显示文件名，前 5 字 + 后缀）。
 *
 * 皮肤设置存在 SharedPreferences，没有可订阅的事件流，所以回到前台（ON_RESUME）重读一次，
 * 保证在小镇里换完皮肤回到「我的」页时这里的名字跟着变。
 */
@Composable
internal fun TownSkinWidgetCard(
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val context = LocalContext.current
    var skinLabel by remember { mutableStateOf(townSkinAssetSummary(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                skinLabel = townSkinAssetSummary(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // 皮肤头像：从皮肤贴图里裁 8×8 的头部（含第二层叠加），放大到 44dp 用最近邻采样
    val headBitmap by produceState<ImageBitmap?>(initialValue = null, context, skinLabel) {
        value = withContext(Dispatchers.IO) { townSkinHeadBitmap(context)?.asImageBitmap() }
    }
    TownWidgetSurface(modifier = modifier, onClick = onClick) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = tr("我的皮肤", ja = "マイスキン", en = "My skin", hk = "我嘅皮膚"),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            TownLabel(text = skinLabel, fontSize = 10.sp)
            Spacer(modifier = Modifier.weight(1f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    val head = headBitmap
                    if (head != null) {
                        Image(
                            bitmap = head,
                            contentDescription = tr("皮肤头像", ja = "スキンのアイコン", en = "Skin avatar", hk = "皮膚頭像"),
                            contentScale = ContentScale.Crop,
                            filterQuality = FilterQuality.None,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

/**
 * 憨币余额（2026-11-14 用户口径第二次改版）：
 *
 * 排版照「我的皮肤」—— 20sp 大标题 + 大片留白，**没有副标题**；
 * 额度作**底部文本**，字号对齐「交换记录」那张卡（30sp 粗体）；
 * 自绘的三枚金币缩小后放在额度**上一行**（原来是 60dp 绝对贴右下角）。
 *
 * 底部文本仍走 [formatTownBalanceAmount]：过万简写成 k（100,000 → 100k），
 * 数字右侧不再带「憨币」单位。
 */
@Composable
internal fun TownCoinWidgetCard(
    snapshot: TownWidgetSnapshot,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val ink = MiuixTheme.colorScheme.onSurface
    val parts = splitTownBalance(snapshot.balanceText)
    // 拿不到数字（未登录 / 服务未就绪）时把网关原话当底部文本，别只剩一个破折号
    val bottomText = parts?.let { formatTownBalanceAmount(it.first) }
        ?: snapshot.balanceText?.takeIf { it.isNotBlank() }
        ?: "—"
    TownWidgetSurface(modifier = modifier, onClick = onClick) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = tr("憨币余额", ja = "憨幣残高", en = "Coin balance", hk = "憨幣餘額"),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = ink,
            )
            Spacer(modifier = Modifier.weight(1f))
            // 图案：额度上一行，尺寸收到 36dp（原 60dp）
            TownCoinIllustration(modifier = Modifier.size(36.dp))
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = bottomText,
                // 具体额度与「交换记录」的底部数字同字号
                fontSize = if (parts == null) 15.sp else 30.sp,
                fontWeight = FontWeight.Bold,
                color = if (parts == null) ink.copy(alpha = 0.42f) else ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 家园传送点（2026-11-14 用户口径改版）：排版照「名片交换」—— 大标题 + 副文本 + 右下角圆形按钮。
 * 按钮复制传送指令（`/tp x, y, z`，与小镇二级页同一个格式），且**只针对名为 home 的那个**传送点；
 * 家园服务没就绪时点按钮只提示，不复制空指令。
 */
@Composable
internal fun TownHomeWidgetCard(
    snapshot: TownWidgetSnapshot,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val command = snapshot.homeCommand
    TownWidgetSurface(modifier = modifier, onClick = onClick) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = tr("家园传送点", ja = "ホーム転送ポイント", en = "Home teleport", hk = "家園傳送點"),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            TownLabel(
                // 2026-11-14 用户口径：副标题要给完整名称（"home · SurvivalWorld"），
                // 不再只留家名；放不下的部分交给 maxLines=1 的省略号
                text = snapshot.homeLabel ?: tr("还没有设置传送点", ja = "転送ポイントが未設定です", en = "No teleport point set", hk = "仲未設定傳送點"),
                fontSize = 10.sp,
                modifier = Modifier.fillMaxWidth(),
            )
            // 2026-11-14 用户口径「副文本下面加多一行显示坐标」：
            // 与复制按钮同源（同一个传送点），没有传送点时整行不占位
            snapshot.homeCoords?.let { coords ->
                Spacer(modifier = Modifier.height(1.dp))
                TownLabel(
                    text = tr("坐标 $coords", ja = "座標 $coords", en = "Coords $coords", hk = "座標 $coords"),
                    fontSize = 10.sp,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF34C759), Color(0xFF7BE39B)))
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            if (command == null) {
                                Toast.makeText(context, tr("还没设置家园传送点", ja = "ホーム転送ポイントが未設定です", en = "No home teleport point set", hk = "仲未設定家園傳送點"), Toast.LENGTH_SHORT).show()
                            } else {
                                clipboard.setText(AnnotatedString(command))
                                Toast.makeText(context, tr("已复制传送指令", ja = "転送コマンドをコピーしました", en = "Teleport command copied", hk = "已複製傳送指令"), Toast.LENGTH_SHORT).show()
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MgaideIcons.Copy,
                        contentDescription = tr("复制传送指令", ja = "転送コマンドをコピー", en = "Copy teleport command", hk = "複製傳送指令"),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

/**
 * 服务器状态（2026-11-14 用户口径改版：内容排版照「听歌记录」）。
 *
 * 原来是盾牌徽章 + 超大「正常/异常」 + 阶梯心跳线，视觉重心全在两个字上；
 * 现在改成听歌记录那套语言：20sp 标题、10sp 状态副文本、整块高的竖条阵列（每个监控点一根，
 * 在线绿 / 故障橙 / 维护灰）、底部两端小字，一眼能看出是"哪几个点掉了"而不是"整体红绿"。
 */
@Composable
internal fun TownStatusWidgetCard(
    snapshot: TownWidgetSnapshot,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val ink = MiuixTheme.colorScheme.onSurface
    // 监控点可能有十几个，132dp 宽里塞 24 根就成毛边了，取前 12 根与听歌记录同一个密度
    val statuses = snapshot.monitorStatuses.take(12)
    val online = statuses.count { it == 1 }
    // 卡片底部只画前 12 根柱子，文案也按这 12 根统计，避免"图与数对不上"。
    // 2026-11-14 用户口径：橙色是"检测中"、红色才是故障，两者分开写，不能只报"在线几个"。
    val breakdown = buildList {
        if (online > 0) add(tr("在线 $online", ja = "稼働 $online", en = "$online online", hk = "在線 $online"))
        val pending = statuses.count { it == 2 }
        if (pending > 0) add(tr("检测 $pending", ja = "確認 $pending", en = "$pending checking", hk = "檢測 $pending"))
        val down = statuses.count { it == 0 }
        if (down > 0) add(tr("故障 $down", ja = "停止 $down", en = "$down down", hk = "故障 $down"))
        val maint = statuses.count { it == 3 }
        if (maint > 0) add(tr("维护 $maint", ja = "保守 $maint", en = "$maint maintenance", hk = "維護 $maint"))
    }.joinToString(" · ")
    TownWidgetSurface(modifier = modifier, onClick = onClick) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = tr("服务器状态", ja = "サーバー状態", en = "Server status", hk = "伺服器狀態"),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = ink,
            )
            Spacer(modifier = Modifier.height(2.dp))
            TownLabel(snapshot.statusText ?: tr("正在获取状态…", ja = "状態を取得中…", en = "Fetching status…", hk = "正在獲取狀態…"), fontSize = 10.sp)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (statuses.isEmpty()) {
                    // 空态画一排浅灰轨道，与听歌记录"没有数据也是一张表"的观感一致
                    repeat(12) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(100))
                                .background(ink.copy(alpha = 0.16f)),
                        )
                    }
                } else {
                    statuses.forEach { status ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(100))
                                .background(
                                    when (status) {
                                        1 -> TownMint
                                        2 -> TownAlert
                                        0 -> TownDown
                                        3 -> TownChartBlue
                                        else -> ink.copy(alpha = 0.24f)
                                    }
                                ),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TownLabel(
                    text = if (statuses.isEmpty()) tr("暂无监控数据", ja = "監視データなし", en = "No monitor data", hk = "暫無監控數據") else breakdown,
                    fontSize = 9.sp,
                )
                TownLabel(tr("此刻", ja = "現在", en = "Now", hk = "此刻"), fontSize = 9.sp)
            }
        }
    }
}

/**
 * 近期交易（2026-11-14 用户口径第二次改版）：左上角的紫色徽章与右上角的日期文案都去掉，
 * 改成与「我的皮肤」同一套大标题（副标题无）；金额与七笔折线图保持不变。
 */
@Composable
internal fun TownTransferWidgetCard(
    snapshot: TownWidgetSnapshot,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val ink = MiuixTheme.colorScheme.onSurface
    val record = snapshot.recentTransfer
    TownWidgetSurface(modifier = modifier, onClick = onClick) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = tr("近期交易", ja = "最近の取引", en = "Recent trades", hk = "近期交易"),
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = ink,
            )
            Spacer(modifier = Modifier.weight(1f))
            if (record == null) {
                Text(
                    text = tr("暂无转账", ja = "送金はありません", en = "No transfers", hk = "暫無轉賬"),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = ink.copy(alpha = 0.28f),
                )
            } else {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = if (record.incoming) "+" else "−",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (record.incoming) TownGreen else TownPurple,
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = record.amount,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }
            // 2026-11-14 用户口径「近期交易小部件去掉来自 xxxx」：
            // 那行对方名字整行删掉，金额下面直接接折线图
            Spacer(modifier = Modifier.height(7.dp))
            TownTransferSparkline(snapshot.transferHistory, TownPurple)
            Spacer(modifier = Modifier.height(3.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                TownLabel(tr("最近 7 笔", ja = "直近7件", en = "Last 7", hk = "最近 7 筆"), fontSize = 9.sp)
                Spacer(modifier = Modifier.weight(1f))
                TownLabel(tr("憨币", ja = "憨幣", en = "Coins", hk = "憨幣"), fontSize = 9.sp)
            }
        }
    }
}

// 2026-11-14 用户口径「删掉快捷支付小部件」：原「快捷交易」卡（town_contact）整张删除，
// 它的入口合并到「憨币余额」卡上（点余额直接进交易 tab）。卡片不留空壳，避免又有人从
// 目录里加回来。
