package com.sennagiapp.mgaide.ui.tools

import com.sennagiapp.mgaide.data.town.TownTransferHistoryStore
import com.sennagiapp.mgaide.data.town.TownTransferRecord
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.data.network.TownBalanceEvents
import com.sennagiapp.mgaide.data.network.TownEconomyInfo
import com.sennagiapp.mgaide.data.network.TownGatewayClient
import com.sennagiapp.mgaide.data.radar.RadarPeerStore
import com.sennagiapp.mgaide.data.radar.RadarScanner
import com.sennagiapp.mgaide.ui.home.BounceIconButton
import com.sennagiapp.mgaide.ui.mine.IdentityCard
import com.sennagiapp.mgaide.ui.mine.IdentityCardAspectRatio
import com.sennagiapp.mgaide.ui.mine.MaoGuaiTownCardBackgroundUrl
import com.sennagiapp.mgaide.ui.components.rememberSensorCraftTiltState
import com.sennagiapp.mgaide.viewmodel.MgUserProfile
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import java.util.Locale

/** 流水卡的圆角口径：与本页其它卡片一致，大屏「卡片即视口」也要用同一个形状裁边 */
private val TownTransferCardShape = RoundedCornerShape(20.dp)

/**
 * 小镇助手「交易」tab：名片（固定毛怪小镇卡面）+ 余额卡 + 近期交易。
 *
 * 排版参照 Apple Cash 钱包页，配色与圆角沿用 App 现有口径。
 * 网关没有流水接口，「近期交易」只展示本机成功发出的转账记录。
 */
@Composable
internal fun TownTradeTab(
    selfProfile: MgUserProfile?,
    onOpenTransfer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val uid = selfProfile?.uid?.trim().orEmpty()
    val balanceRefresh by TownBalanceEvents.version.collectAsState()

    var balance by remember(uid) { mutableStateOf<TownEconomyInfo?>(null) }
    var history by remember(uid) { mutableStateOf(emptyList<TownTransferRecord>()) }

    LaunchedEffect(uid, balanceRefresh) {
        if (uid.isEmpty()) {
            balance = null
            history = emptyList()
            return@LaunchedEffect
        }
        TownGatewayClient.queryBalance(uid)?.let { balance = it }
        history = TownTransferHistoryStore.load(context, uid)
    }

    // 大屏（平板最小宽度 ≥600dp；手机横屏仍是 360–420，不会误判）左右分栏：
    // 卡面+余额在左，流水在右
    val isWide = LocalConfiguration.current.smallestScreenWidthDp >= 600

    if (isWide) {
        // 大屏：左栏名片/余额常驻，右栏流水单独滚动。
        // 左侧不再参与整块越界回弹（那层零行程的滚动容器会把分栏高度算进去，右侧卡片底部容易看出被截）。
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
        ) {
            // 分栏内容区高度：上面还压了 12dp 顶边距
            val paneContentHeight = maxHeight - 12.dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp)
            ) {
                Column(modifier = Modifier.weight(0.9f)) {
                    TownCardAndBalance(
                        selfProfile = selfProfile,
                        balance = balance,
                        uid = uid,
                        onOpenTransfer = onOpenTransfer,
                    )
                }
                Spacer(modifier = Modifier.width(20.dp))
                // 卡片即视口：圆角外壳钉在分栏高度上，流水在卡片内部滚。
                // 底边永远是卡片自己的圆角，不再出现「卡片被屏幕截断」的切线；
                // 记录少时卡片只长到内容高，不会拖出一大块空白。
                Column(
                    modifier = Modifier
                        .weight(1.1f)
                        .clip(TownTransferCardShape)
                        .background(MiuixTheme.colorScheme.surfaceContainer)
                        // 高度上限放在外壳内层：外壳按裁完的高度画圆角，
                        // 记录多时钉在一屏、记录少时收着内容长
                        .heightIn(max = paneContentHeight)
                        .overScrollVertical()
                        .verticalScroll(rememberScrollState())
                ) {
                    if (history.isEmpty()) {
                        TownTransferEmptyHint()
                    } else {
                        TownTransferRows(history = history)
                    }
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp)
        ) {
            TownCardAndBalance(
                selfProfile = selfProfile,
                balance = balance,
                uid = uid,
                onOpenTransfer = onOpenTransfer,
            )

            Spacer(modifier = Modifier.height(24.dp))

            TownRecentTransfers(history = history)
        }
    }
}

/** 左栏：名片 + 憨币余额（两端排版一致，只有宽度随分栏变化） */
@Composable
private fun TownCardAndBalance(
    selfProfile: MgUserProfile?,
    balance: TownEconomyInfo?,
    uid: String,
    onOpenTransfer: () -> Unit,
) {
    if (selfProfile != null) {
        // 名片整块复用名片组件：不可翻面，工艺光晕走重力感应常开（卡片本体不倾斜）；
        // 卡面固定走毛怪小镇（style 3 且无 webCardId）。
        // 2026-12-16 用户「交易页的闪付卡卡面一直用毛怪小镇卡面，不需要跟随用户的交换名片卡面」：
        // 本地 WebCardStore 里所有网页卡都是 style=3（含交换来的），按 style 读 manifest 会拿到
        // 用户的交换卡面，这里用 forcedImageUrl 强制固定小镇卡面，不再读写本地 manifest。
        // 2026-11-05 用户口径「去掉交易页那个卡面的出现动画，和名片一样静静的在那」：
        // IdentityCard 的 deferEnterUntilLoaded 默认 true，会等资源加载完做 220ms 淡入 +
        // 320ms 缩放；「我的」页主名片传 false 保持静态，这里对齐同一口径。
        val craftTilt by rememberSensorCraftTiltState()
        IdentityCard(
            name = selfProfile.username,
            uid = selfProfile.uid,
            avatarUrl = selfProfile.avatarUrl,
            style = 3,
            webCardId = null,
            forcedImageUrl = MaoGuaiTownCardBackgroundUrl,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(IdentityCardAspectRatio),
            enableFlip = false,
            enableGlare = true,
            enableCraft = true,
            tiltXDeg = craftTilt.pitchDeg,
            tiltYDeg = craftTilt.rollDeg,
            tiltRotatesCard = false,
            pressable = false,
            brandLabel = "MG Town | 闪付卡",
            clipToShape = false,
            deferEnterUntilLoaded = false,
        )
    } else {
        InfoCard(
            title = "尚未登录",
            content = "登录 MG Aide 后，这里会自动显示你的毛怪小镇名片与憨币余额。"
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    TownBalanceCard(
        balance = balance,
        loggedIn = uid.isNotEmpty(),
        onAction = onOpenTransfer,
    )
}

/** 竖屏：近期交易小标题 + 流水卡（空态/列表两种）。大屏分栏不走这里，卡片直接当视口。 */
@Composable
private fun TownRecentTransfers(history: List<TownTransferRecord>) {
    SmallTitle(text = "近期交易", modifier = Modifier.offset(x = (-16).dp))

    if (history.isEmpty()) {
        Card(
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
            cornerRadius = 20.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            TownTransferEmptyHint()
        }
    } else {
        Card(
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
            cornerRadius = 20.dp,
            modifier = Modifier.fillMaxWidth(),
            insideMargin = PaddingValues(0.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                TownTransferRows(history = history)
            }
        }
    }
}

/** 空态一行文案（窄屏包在 Card 里，大屏直接放进「卡片即视口」的滚动容器） */
@Composable
private fun TownTransferEmptyHint() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "暂无记录，发起你的第一次转账吧~",
            fontSize = 14.sp,
            color = MiuixTheme.colorScheme.onSurfaceContainerVariant
        )
    }
}

/** 流水行本体（不含卡片外壳）；卡片由调用方决定是 Card 还是「卡片即视口」 */
@Composable
private fun TownTransferRows(history: List<TownTransferRecord>) {
    val context = LocalContext.current
    // 旧记录没存对方头像：先查本地雷达档案，再尽力回源 2550505 补齐
    val resolvedAvatars = remember { mutableStateMapOf<String, String>() }
    LaunchedEffect(history) {
        val pending = history
            .filter { it.avatarUrl.isBlank() && it.recipientId.isNotBlank() }
            .map { it.recipientId.trim() }
            .distinct()
            .filterNot { it in resolvedAvatars }
            .take(8)
        if (pending.isEmpty()) return@LaunchedEffect
        val peers = RadarPeerStore.load(context)
        pending.forEach { peerUid ->
            val cached = peers[peerUid]?.avatarUrl.orEmpty()
            val avatar = cached.ifBlank {
                runCatching { RadarScanner.fetchMgUserInfo(peerUid) }.getOrNull()
                    ?.first.orEmpty()
            }
            if (avatar.isNotBlank()) resolvedAvatars[peerUid] = avatar
        }
    }

    history.forEachIndexed { index, record ->
        TransferHistoryRow(
            record = record,
            avatarUrl = record.avatarUrl.ifBlank {
                resolvedAvatars[record.recipientId.trim()].orEmpty()
            },
        )
        if (index != history.lastIndex) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 72.dp, end = 16.dp)
                    .height(0.5.dp)
                    .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            )
        }
    }
}

@Composable
private fun TownBalanceCard(
    balance: TownEconomyInfo?,
    loggedIn: Boolean,
    onAction: () -> Unit,
) {
    val amountText = when {
        !loggedIn -> "未登录"
        else -> String.format(Locale.CHINA, "%.2f", balance?.balance ?: 0.0)
    }

    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "憨币余额",
                    fontSize = 14.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                // 加载占位与真实余额共用同一套字号/颜色，避免数字滚入前先闪一下小号灰字
                RollingBalanceText(
                    text = amountText,
                    fontSize = if (loggedIn) 28.sp else 20.sp,
                    color = if (loggedIn) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MiuixTheme.colorScheme.onSurfaceContainerVariant
                    }
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            // 与播放界面「应用」同款胶囊：84×40dp / 圆角 20dp / 按压缩放回弹
            BounceIconButton(onClick = onAction) {
                Box(
                    modifier = Modifier
                        .width(84.dp)
                        .height(40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "转账",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * 逐位数字滚动（对照苹果 SwiftUI `contentTransition(.numericText)` 的行为，
 * 即系统时钟倒计时/钱包余额的数字滚动效果）：
 * 旧数字向下滚出、淡出并小幅缩小；新数字从上方滚入、小幅放大，
 * 弹簧低阻尼让它过冲一次后回位。等宽数字（tnum）避免换位时宽度抖动。
 */
@Composable
private fun RollingBalanceText(
    text: String,
    fontSize: TextUnit,
    color: Color,
) {
    Row {
        text.forEach { char ->
            AnimatedContent(
                targetState = char,
                transitionSpec = {
                    (slideInVertically(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        initialOffsetY = { -it / 2 }
                    ) + fadeIn(tween(140)) + scaleIn(
                        initialScale = 0.85f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                    )).togetherWith(
                        slideOutVertically(
                            animationSpec = tween(170, easing = FastOutLinearInEasing),
                            targetOffsetY = { it / 2 }
                        ) + fadeOut(tween(150)) + scaleOut(targetScale = 0.85f)
                    )
                },
                label = "balance_digit_roll"
            ) { c ->
                Text(
                    text = c.toString(),
                    fontSize = fontSize,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }
    }
}

@Composable
private fun TransferHistoryRow(
    record: TownTransferRecord,
    avatarUrl: String,
) {
    val incoming = record.incoming
    val displayName = record.recipientName?.takeIf { it.isNotBlank() } ?: record.recipientId
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(42.dp)) {
            TownPresetAvatar(
                url = avatarUrl,
                initial = displayName,
                size = 42.dp,
                fallbackFontSize = 16.sp,
            )
            // 方向角标压在头像右下角：外圈用卡片底色留 1dp 描边，避免和头像糊成一块
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 2.dp, y = 2.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(MiuixTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (incoming) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = (if (incoming) "收自 " else "转给 ") + displayName,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            val timeText = DateUtils.getRelativeTimeSpanString(
                record.timestampMs,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE
            ).toString()
            val note = record.reason?.takeIf { it.isNotBlank() }
            Text(
                text = if (note != null) "$timeText · $note" else timeText,
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${if (incoming) "+" else "-"}${record.amount} 憨币",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = if (incoming) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1
            )
            val balanceAfter = record.balanceAfter?.takeIf { it.isNotBlank() }
            if (balanceAfter != null) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "余额 $balanceAfter",
                    fontSize = 11.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    maxLines = 1
                )
            }
        }
    }
}
