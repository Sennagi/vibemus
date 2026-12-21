package com.sennagiapp.mgaide.ui.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.RadioButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.data.network.DonationEntry
import com.sennagiapp.mgaide.data.network.DonationResponse
import com.sennagiapp.mgaide.data.network.RetrofitClient
import com.sennagiapp.mgaide.ui.components.MgGlassTabRow
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.sennagiapp.mgaide.ui.home.TemplateActionSheet
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import com.sennagiapp.mgaide.ui.i18n.tr
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons

/**
 * 支付宝收款码对应的 qr.alipay.com 链接。
 * 获取方式：打开支付宝 -> 收钱码 -> 保存二维码图片 -> 用解码工具读出链接（形如 https://qr.alipay.com/xxxxx）。
 * 将下面的占位链接替换为你的真实链接即可启用"一键跳转"。
 */
private const val ALIPAY_QRCODE_URL = "https://qr.alipay.com/fkx17564iex2h4vogjqsh14"

/**
 * 分页步长（2026-12-08 用户「只加载用户可见的列表数里面的数据，不可见的先不加载，
 * 后面的可以和播放界面的评论区一样，滑动后加载更多，不需要一次性加载完」）。
 *
 * 取 20：一屏（手机竖屏）大约能看到 8~10 条打赏记录 / 12~14 名榜单，20 条足够铺满
 * 首屏且留一点余量，让「上拉加载」在手感上不是刚进来就触发。
 */
private const val DONATE_PAGE_SIZE = 20

/**
 * 「打赏记录」的展示块 —— **一个块 = 一个 LazyColumn item**。
 *
 * 2026-12-08 用户「你这个融合型列表别乱用啊，之前不是给过你记忆了，要以 MIUIx 为基础啊，
 * 参考设置页里的融合型列表」：上一版把每行做成一小块、用 `Box + clip + background`
 * 自拼「首/中/末」三种圆角 —— 这既不是 miuix 的做法，也是本页圆角五花八门的来源。
 *
 * 现在回到设置页（`SettingsGroupCard`）的口径：**小标题 + 一张 miuix `Card` 装整组行**
 *（`cornerRadius = 20.dp`、`insideMargin = PaddingValues(0.dp)`），
 * 组内行退化成 `BasicComponent`，圆角天然只由卡片外框提供，全页必然统一。
 *
 * 分页仍成立：以**块**为单位切片，一个月的记录一次性进入同一张卡（卡片不能劈开），
 * 首屏只组合前若干块。
 */
private sealed interface DonationHistoryBlock {
    /** 稳定唯一的 key（LazyColumn 用）。 */
    val key: String

    /** 该块大约占多少行，用于分页预算。 */
    val rowCount: Int

    /** 独立小标题（"历史"），下面不带卡。 */
    data class Standalone(val text: String) : DonationHistoryBlock {
        override val key get() = "hdr-$text"
        override val rowCount get() = 1
    }

    /**
     * 一张融合卡片。
     *
     * @param header 卡片上方的小标题（月份 / 渠道），与卡片在**同一个 item 里** ——
     *   拆成两个 item 的话 `spacedBy(12dp)` 会在标题和卡之间又插一段，正是
     *   2026-12-08 修「设置页小标题离列表太远」时踩过的坑。
     * @param headerStrong 月份用主字号，渠道用次级字号（层级不同）。
     */
    data class Card(
        override val key: String,
        val header: String?,
        val headerStrong: Boolean,
        val entries: List<DonationEntry>,
    ) : DonationHistoryBlock {
        override val rowCount get() = entries.size + if (header != null) 1 else 0
    }
}

/** 把解析好的分组摊平成块序列。顺序与原先嵌套渲染完全一致。 */
private fun buildDonationHistoryBlocks(
    months: List<DonationMonthGroup>,
    historical: List<DonationHistoricalGroup>,
): List<DonationHistoryBlock> = buildList {
    months.forEach { group ->
        add(
            DonationHistoryBlock.Card(
                key = "m-${group.year}-${group.month}",
                header = "${group.year}年${group.month}月",
                headerStrong = true,
                entries = group.entries,
            )
        )
    }
    if (historical.isNotEmpty()) {
        add(DonationHistoryBlock.Standalone("历史"))
        // 渠道名可能重复（不同批次同名），所以 key 带上分组下标保证唯一
        historical.forEachIndexed { groupIndex, group ->
            add(
                DonationHistoryBlock.Card(
                    key = "h-$groupIndex-${group.channel}",
                    header = group.channel,
                    headerStrong = false,
                    entries = group.entries,
                )
            )
        }
    }
}

/**
 * 按「行数预算」切块，切分点落在块边界（卡片整张进或整张不进，不劈开）。
 */
private fun pageHistoryBlocks(
    blocks: List<DonationHistoryBlock>,
    maxRows: Int,
): List<DonationHistoryBlock> {
    if (blocks.isEmpty()) return blocks
    var rows = 0
    var end = 0
    for (block in blocks) {
        end += 1
        rows += block.rowCount
        if (rows >= maxRows) break
    }
    return if (end >= blocks.size) blocks else blocks.subList(0, end.coerceAtLeast(1))
}

/**
 * 打赏页的融合型卡片容器 —— **与设置-音频页的 `Card` 逐字符相同**：
 * `Card(fillMaxWidth().padding(horizontal = 16.dp), cornerRadius = 20.dp, insideMargin = PaddingValues(0.dp))`。
 *
 * 2026-12-08 用户「投喂打赏页的列表还是没有统一边距和圆角的细节，请一切以设置-音频页的标准来做」：
 * 上一版把 16dp 边距挂在**外层 Box** 上，结果凡是漏挂 Box 的列表项（打赏榜整页卡、
 * 绑定弹窗）就贴满屏宽，而挂了的又和标题缩进错位。现在把边距**收进这个外壳自带**，
 * 调用方一律不写 horizontal padding —— 只要用 [DonateGroupCard]，左右边距必然 16dp。
 *
 * 形状同理：圆角只由这一层提供，页内所有列表的圆角必然 20dp。
 */
@Composable
private fun DonateGroupCard(
    modifier: Modifier = Modifier,
    /**
     * 横向外边距。页面列表用 16dp；**弹窗里要传 0.dp** ——
     * 弹窗外壳 TemplateActionSheet 已经自带 24dp 横向内边距，
     * 再叠这里 16dp 就是左右各 40dp（2026-12-12 用户「选择绑定弹窗左右边距现在好大，
     * 你看看是不是多层嵌套导致的」）。弹窗内卡片应贴齐外壳的 24dp 那一层。
     */
    horizontalPadding: Dp = DonateListHorizontalPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/** 列表内容的统一横向边距（16dp），与音频页的 `Card.padding(horizontal = 16.dp)` 同一个值。 */
private val DonateListHorizontalPadding = 16.dp

/**
 * 分组小标题 —— 与设置-音频页的 `SmallTitle` 逐字符相同：
 * `SmallTitle(text, Modifier.padding(start = 16.dp).offset(x = (-16).dp))`。
 *
 * ⚠️ 不能图省事用 `SectionHeader`（那个只带 `offset(x = -16.dp)`）：
 * 它靠 SettingsActivity 的 `LazyColumn(contentPadding = 16.dp)` 提供那 16dp 左内距，
 * 而本页走 `MgListPage`、LazyColumn **没有左右 contentPadding**。
 * 少了 `padding(start = 16.dp)` 的话标题会比卡片内文字左移 16dp（用户看到的「没统一」）。
 */
@Composable
private fun DonateSectionHeader(text: String) {
    SmallTitle(
        text = text,
        modifier = Modifier
            .padding(start = DonateListHorizontalPadding)
            .offset(x = (-DonateListHorizontalPadding)),
    )
}

/**
 * 上拉加载哨兵。
 *
 * 与播放界面评论区同一套判据（`PlayerCommentsScreen` 的 `nearEnd`）：看的是
 * `layoutInfo` 的可见末项是否接近总数，而不是「这个哨兵自己被组合出来了」——
 * LazyColumn 会预组合视口外的若干项，哨兵被组合**不等于**用户滚到了底，
 * 用它当触发条件会导致一口气把全部数据都拉完，分页形同虚设。
 *
 * [pageKey] 参与 `LaunchedEffect` 的 key，**不能省**：大屏（平板横屏 / 折叠展开）
 * 一屏能放下两页以上，加载完一页之后 `nearEnd` 仍然为 true —— 只依赖 nearEnd 的话
 * effect 不会重跑，分页就永远卡在第一页、列表下半截是空的。
 *
 * 哨兵自身只占一个极小的空位，没有可见内容（用户感知不到它存在）。
 */
@Composable
private fun LoadMoreSentinel(pageKey: Any?, onTrigger: () -> Unit) {
    // 用宿主列表的状态，不是自己的 —— 哨兵本身不是滚动容器。
    // MgListPage 通过 LocalLazyListStateProbe 把它的 LazyListState 下发下来。
    val state = com.sennagiapp.mgaide.ui.components.LocalLazyListStateProbe.current
        ?: return
    val nearEnd by remember(state) {
        derivedStateOf {
            val info = state.layoutInfo
            val total = info.totalItemsCount
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            total > 0 && last >= total - 3
        }
    }
    LaunchedEffect(nearEnd, pageKey) {
        if (nearEnd) onTrigger()
    }
    Spacer(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DonateScreen(viewModel: MusicViewModel, onBack: () -> Unit) {
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var reloadTick by remember { mutableIntStateOf(0) }
    // 首次进入即开始拉取（三个 tab 共用同一份响应），所以 loading 初值为 true。
    var donationLoading by remember { mutableStateOf(true) }
    var donationLoaded by remember { mutableStateOf(false) }
    var donationError by remember { mutableStateOf<String?>(null) }
    var donationMonthGroups by remember { mutableStateOf<List<DonationMonthGroup>>(emptyList()) }
    var donationHistoricalGroups by remember { mutableStateOf<List<DonationHistoricalGroup>>(emptyList()) }
    var donationRankings by remember { mutableStateOf<List<DonationRankingItem>>(emptyList()) }
    // 绑定弹窗的显示态与「当前选中项」**必须提到这里**（2026-12-08）。
    // 原先它们写在 DonateQrSection 里、而 DonateQrSection 是 LazyColumn 的一个 item ——
    // NexioUI 的弹窗在本工程是就地绘制（无独立 Window，见 MgaideBlurBottomSheet 的说明），
    // 声明在列表 item 内部就会被 LazyColumn 的裁剪框住，表现为「弹窗根本出不来」。
    // 同款坑在「我的」页小部件弹窗上踩过一次（弹窗移出列表即修复）。
    var showBindDialog by remember { mutableStateOf(false) }
    var selectedBindIndex by remember { mutableIntStateOf(-1) }
    // 绑定态（2026-12-08 从 DonateQrSection 上提，见那里的注释）
    val context = LocalContext.current
    val bindPrefs = remember(context) {
        context.getSharedPreferences("donation_bind", Context.MODE_PRIVATE)
    }
    var bindName by remember { mutableStateOf(bindPrefs.getString("bind_name", null)) }
    // 金额统一用 Double（榜单里是 Double，prefs 存的是 Float，读出来转一次即可）
    var bindAmount by remember { mutableStateOf(bindPrefs.getFloat("bind_amount", 0f).toDouble()) }
    var bindRank by remember { mutableIntStateOf(bindPrefs.getInt("bind_rank", 0)) }

    // ── 分页游标（2026-12-08）──
    //
    // 两个 tab 各自记「已展示多少行」，滑到底再往前推一页。
    // 状态放在**本组件**、而不是各 tab 的内容里 —— 用户要求「切换到别的分区时不要释放，
    // 在页面退出前都保留本次缓存」，只有提到这里才不会被切 tab 时的重组丢掉。
    var historyVisibleCount by remember { mutableIntStateOf(DONATE_PAGE_SIZE) }
    var rankingVisibleCount by remember { mutableIntStateOf(DONATE_PAGE_SIZE) }

    // 打赏记录先按「小标题 + 整组卡」摊成块，再按行数预算切片（切分点落在卡边界）。
    val historyBlocks = remember(donationMonthGroups, donationHistoricalGroups) {
        buildDonationHistoryBlocks(donationMonthGroups, donationHistoricalGroups)
    }
    val visibleHistoryBlocks = remember(historyBlocks, historyVisibleCount) {
        pageHistoryBlocks(historyBlocks, historyVisibleCount)
    }
    // 总行数 / 已展开行数，用于判断「还有没有下一页」
    val historyTotalRows = remember(historyBlocks) { historyBlocks.sumOf { it.rowCount } }
    val historyShownRows = remember(visibleHistoryBlocks) { visibleHistoryBlocks.sumOf { it.rowCount } }
    val visibleRankings = remember(donationRankings, rankingVisibleCount) {
        if (donationRankings.size <= rankingVisibleCount) donationRankings
        else donationRankings.subList(0, rankingVisibleCount)
    }

    // 榜单回来后把「已绑定的人」定位到弹窗里的选中行：
    // 只在榜单集合变化时重算，避免每次重组都 indexOf 一遍。
    LaunchedEffect(donationRankings, bindName) {
        val name = bindName ?: return@LaunchedEffect
        val found = donationRankings.indexOfFirst { it.name == name }
        if (found >= 0) selectedBindIndex = found
    }

    // 数据只拉一次：三个 tab 共用同一份响应。
    //
    // 2026-12-08 用户「优化一下切换到打赏记录页和打赏榜的加载逻辑，现在这俩切过去总是卡一下」：
    // 原先有两处问题 ——
    //   ① 每切到「打赏记录」都重新发请求，且请求前先把列表清空（`= emptyList()`），
    //      于是必然经历「内容消失 → 空白 → 重新铺满」三段，切一次卡一次；
    //   ② 进页面时另有一个 `LaunchedEffect(Unit)` 单独拉一遍算榜单 ——
    //      与 ① 的请求完全重复，两个回包还会互相覆盖。
    // 现在合成一处：进页面拉一次、解析也在 IO 线程做（原先解析在主线程），
    // 切 tab 纯切内容、不发请求、不清数据；失败重试走 reloadTick。
    LaunchedEffect(reloadTick) {
        donationLoading = true
        donationError = null
        runCatching {
            // 解析一起放进 IO：`parseDonationContent` / `parseDonationRankings`
            // 都要遍历全部年份×月份的条目，主线程做会在切 tab 那一下顶出掉帧。
            val result = withContext(Dispatchers.IO) {
                val resp = RetrofitClient.apiService.getDonations()
                parseDonationContent(resp) to parseDonationRankings(resp)
            }
            donationMonthGroups = result.first.months
            donationHistoricalGroups = result.first.historical
            donationRankings = result.second
            donationLoaded = true
        }.onFailure { e ->
            donationError = e.message
                ?: tr("加载失败", ja = "読み込みに失敗", en = "Failed to load", hk = "載入失敗")
        }
        donationLoading = false
    }

    // 顶栏与列表结构对齐群聊推荐页（2026-10-27 用户反馈"投喂打赏页下方的列表距离顶部太远"）：
    // tab 栏原先作为列表第一项，白占一整行高度 + 16dp 下边距 + 12dp 项间距，
    // 再把"列表内容"推到很下面；挪进 topBarBottomContent 后它随大标题一起折叠上移，
    // 列表内容紧贴 tab 下方（只剩 MgListPage 的 8dp 内容顶距），与群聊推荐页一致。
    MgListPage(
        title = tr("投喂打赏", ja = "支援する", en = "Support", hk = "投餵打賞"),
        onBack = onBack,
        topBarBottomContent = {
            BoxWithConstraints {
                val isTablet = maxWidth > 600.dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = com.sennagiapp.mgaide.ui.components.GlassTabTopBarHorizontalPadding),
                    contentAlignment = if (isTablet) Alignment.TopStart else Alignment.Center
                ) {
                    // 2026-11-30 用户「投喂打赏页的顶部轨道 tab 还没换成新的，请优化」：
                    // 原来用的是旧版 FlatTabs（TabRowVariant.Background 平铺 tab）。
                    // 换成全站统一的新版玻璃轨道 tab [MgGlassTabRow]（segmented = true
                    // → GlassSegmentedTabRow，选中项用主题强调色），
                    // 与群聊推荐页 / 毛怪雷达页等子页面顶栏 tab 完全同一套。
                    //
                    // backdrop 传 null：本 tab 在 GlassTopAppBar 的 bottomContent 槽位内，
                    // 会自动继承顶栏采样背板（见 MgGlassTabRow 注释）。
                    MgGlassTabRow(
                        tabs = listOf(
                        tr("扫码投喂", ja = "QR で支援", en = "Scan to tip", hk = "掃碼投餵"),
                        tr("打赏记录", ja = "履歴", en = "History", hk = "打賞記錄"),
                        tr("打赏榜", ja = "ランキング", en = "Leaderboard", hk = "打賞榜")
                    ),
                        selectedIndex = selectedTabIndex,
                        onSelect = { selectedTabIndex = it },
                        modifier = Modifier.fillMaxWidth(),
                        segmented = true,
                    )
                }
            }
        }
    ) {
                if (selectedTabIndex == 0) {
                    item {
                        DonateQrSection(
                            donationRankings = donationRankings,
                            bindName = bindName,
                            bindAmount = bindAmount,
                            bindRank = bindRank,
                            selectedBindIndex = selectedBindIndex,
                            onOpenBindDialog = { showBindDialog = true },
                        )
                    }
                } else if (selectedTabIndex == 1) {
                    if (donationLoading && !donationLoaded) {
                        item(key = "history-loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = DonateListHorizontalPadding, vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tr("加载中…", ja = "読み込み中…", en = "Loading…", hk = "載入中…"),
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    } else if (donationError != null) {
                        item(key = "history-error") {
                            Card(
                                onClick = { reloadTick += 1 },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = DonateListHorizontalPadding),
                                cornerRadius = 20.dp,
                                insideMargin = PaddingValues(0.dp),
                                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = donationError.orEmpty(),
                                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                        fontSize = 14.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = tr("点我重试", ja = "タップして再試行", en = "Tap to retry", hk = "撳我重試"),
                                        color = MiuixTheme.colorScheme.primary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    } else {
                        // ── 小标题 + 融合卡（2026-12-08 对齐设置-音频页口径）──
                        //
                        // 每个块是一个 item：标题与它的卡片**在同一个 item 里**，
                        // 中间不经过 `spacedBy(12dp)`（拆两个 item 会在标题和卡之间
                        // 多插一段，正是设置页那个「小标题离列表太远」的同款坑）。
                        //
                        // 横向边距不要在这一层写 —— [DonateGroupCard] 与 [DonateSectionHeader]
                        // 各自自带 16dp，这一层再挂就会变成 32dp。
                        //
                        // 分页以块为单位，卡片整张进或整张不进 —— 不劈开，否则又得
                        // 自己拼首/中/末圆角，那就退回上一版的做法了。
                        item(key = "donation-manual-note") {
                            // 说明卡片：打赏记录靠人工登记，提示备注 id 可同步显示、存在延迟
                            DonationManualNoteCard()
                        }
                        items(visibleHistoryBlocks, key = { it.key }) { block ->
                            when (block) {
                                is DonationHistoryBlock.Standalone -> DonateSectionHeader(block.text)

                                is DonationHistoryBlock.Card -> Column(
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    block.header?.let { header ->
                                        // 月份标题走 tr()（en 按年-月口径）；渠道名是服务端
                                        // 下发的中文原名，原样显示。
                                        DonateSectionHeader(
                                            if (block.headerStrong) {
                                                tr(
                                                    header,
                                                    ja = header,
                                                    en = header.replace("年", "-").replace("月", ""),
                                                    hk = header
                                                )
                                            } else {
                                                header
                                            }
                                        )
                                    }
                                    DonateGroupCard {
                                        block.entries.forEach { entry ->
                                            DonationEntryRow(entry = entry)
                                        }
                                    }
                                }
                            }
                        }
                        // 上拉加载：与播放界面评论区同一套判据（看 layoutInfo 的可见末项
                        // 是否接近总数），预取一页，不要等滚到最底才卡一下。
                        if (historyShownRows < historyTotalRows) {
                            item(key = "history-load-more") {
                                LoadMoreSentinel(
                                    pageKey = historyVisibleCount,
                                    onTrigger = {
                                        historyVisibleCount += DONATE_PAGE_SIZE
                                    }
                                )
                            }
                        }
                    }
                } else if (selectedTabIndex == 2) {
                    // 榜单同样要区分「还在加载」与「确实没有」：
                    // 原先进来榜单还没回来就直接判空、显示「暂无打赏记录」，
                    // 等回包到了再突然铺满 —— 这就是切过去"卡一下"的观感来源之一。
                    if (donationLoading && !donationLoaded) {
                        item(key = "ranking-loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = DonateListHorizontalPadding, vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tr("加载中…", ja = "読み込み中…", en = "Loading…", hk = "載入中…"),
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    } else if (donationRankings.isEmpty()) {
                        item(key = "ranking-empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = DonateListHorizontalPadding, vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tr("暂无打赏记录", ja = "まだ記録がありません", en = "No tips yet", hk = "暫無打賞記錄"),
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    } else {
                        // 榜单也收成**一张 miuix 融合卡**（2026-12-08 用户「圆角统一一下，
                        // 参考设置页」）：原先每条一张独立卡、各自 20dp 圆角 + 6dp 间距，
                        // 整页散成十几张。现在与「打赏记录」完全同一套外壳 [DonateGroupCard]。
                        //
                        // 横向边距由 [DonateGroupCard] 自带 —— 上一版这里是裸 Card、
                        // 没挂任何 padding，所以打赏榜是唯一「贴满屏宽」的分区，正是
                        // 用户看到的「边距没统一」。
                        //
                        // 分页仍以「行」为单位切片 —— 榜单行之间没有分组的语义，
                        // 不需要像记录页那样按整组进。
                        item(key = "ranking-card") {
                            DonateGroupCard {
                                visibleRankings.forEachIndexed { index, item ->
                                    DonationRankingRow(rank = index + 1, item = item)
                                }
                            }
                        }
                        if (visibleRankings.size < donationRankings.size) {
                            item(key = "ranking-load-more") {
                                LoadMoreSentinel(
                                    pageKey = rankingVisibleCount,
                                    onTrigger = {
                                        rankingVisibleCount = minOf(
                                            rankingVisibleCount + DONATE_PAGE_SIZE,
                                            donationRankings.size,
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
    }

    // 绑定列表弹窗：**必须渲染在 MgListPage 的列表之外，且要上浮到根级浮层**。
    //
    // ① 不能在列表 item 里（2026-12-08 用户「投喂打赏页的绑定列表弹窗出不来了」）：
    //    DonateQrSection 是 LazyColumn 的一个 item，而 NexioUI 的弹窗在本工程是就地绘制
    //    （无独立 Window，见 MgaideBlurBottomSheet 的说明），声明在 item 内部会被列表的
    //    裁剪框住，点了卡片什么都不出现。现在挪到 content lambda 尾部（列表的兄弟位置）。
    //
    // ② 只挪出列表还不够 —— 用户随后反馈「层级比 mini 播放器低了，导致被覆盖」：
    //    本页挂在 HomeScreen 的 showMineSubpageMorph 覆盖层（z = 1f）里，而 mini 播放器是
    //    z = 3f，页内就地绘制的弹窗（NexioUI 给的是 zIndex 1f）永远盖不过它。
    //    修法走现成的根级浮层通道（[RootOverlay] → NavGraph 末尾的 RootOverlayHost，
    //    排在所有 zIndex 浮层之后），与「我的」页常识测试弹窗、顶栏玻璃下拉同一套机制。
    //    弹窗自己的状态（showBindDialog / selectedBindIndex）仍留在本页面，只是**渲染**上浮。
    if (showBindDialog) {
        com.sennagiapp.mgaide.ui.components.RootOverlay {
            DonateBindDialog(
                rankings = donationRankings,
                selectedIndex = selectedBindIndex,
                onSelect = { index ->
                    selectedBindIndex = index
                    val now = System.currentTimeMillis()
                    if (index >= 0 && index < donationRankings.size) {
                        val selected = donationRankings[index]
                        bindPrefs.edit().apply {
                            putString("bind_name", selected.name)
                            putFloat("bind_amount", selected.totalAmount.toFloat())
                            putInt("bind_rank", index + 1)
                            putLong("bind_updated_at", now)
                            apply()
                        }
                        bindName = selected.name
                        bindAmount = selected.totalAmount
                        bindRank = index + 1
                    } else {
                        // 再次点同一项 = 取消绑定
                        bindPrefs.edit().apply {
                            remove("bind_name")
                            remove("bind_amount")
                            remove("bind_rank")
                            putLong("bind_updated_at", now)
                            apply()
                        }
                        bindName = null
                        bindAmount = 0.0
                        bindRank = 0
                    }
                    showBindDialog = false
                },
                onDismiss = { showBindDialog = false },
            )
        }
    }
}

/**
 * 「扫码投喂」页内容。
 *
 * 2026-12-08 用户「投喂打赏页的绑定列表弹窗出不来了」：
 * 绑定态（[bindName] / [bindAmount] / [bindRank]）与弹窗开关原先都 remember 在**本组件内部**，
 * 而本组件是 LazyColumn 的一个 item —— NexioUI 的弹窗在本工程就地绘制、没有独立窗口，
 * 声明在列表 item 里就被列表的裁剪框住，弹窗根本露不出来。现在状态全部上提到
 * [DonateScreen]，本组件只负责展示与回调。
 */
@Composable
fun DonateQrSection(
    donationRankings: List<DonationRankingItem> = emptyList(),
    bindName: String? = null,
    bindAmount: Double = 0.0,
    bindRank: Int = 0,
    selectedBindIndex: Int = -1,
    onOpenBindDialog: () -> Unit = {},
) {
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val isWideScreen = screenWidth > 600.dp

    // 本区块是 LazyColumn 的**单个 item**，内部各块拿不到宿主的 `spacedBy(12dp)`，
    // 所以自己给一层 12dp —— 与音频页卡片之间的节奏同值。
    // 横向边距不在这里写：绑定卡/二维码卡各自自带 16dp（见各自的 `Card`）。
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 绑定按钮卡片（圆角 20dp、左右 16dp，全部来自下面这份与音频页一致的口径）
        Card(
            onClick = onOpenBindDialog,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DonateListHorizontalPadding),
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(0.dp),
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val currentBindName = bindName
                if (currentBindName != null && bindRank > 0) {
                    // 已绑定：显示排名徽章
                    val rankBadgeColor = when (bindRank) {
                        1 -> Color(0xFFFFD54F)
                        2 -> Color(0xFFB0BEC5)
                        3 -> Color(0xFFFFCC80)
                        else -> MiuixTheme.colorScheme.surfaceVariant
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(rankBadgeColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = bindRank.toString(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurfaceContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = currentBindName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceContainer,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = String.format(Locale.US, "%.2f ", bindAmount) + tr("元", ja = "元", en = "CNY", hk = "元"),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.primary
                    )
                } else {
                    // 未绑定：显示默认样式
                    Text(
                        text = tr("绑定", ja = "連携", en = "Link", hk = "綁定"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceContainer,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = tr("暂未绑定", ja = "未連携", en = "Not linked", hk = "暫未綁定"),
                        fontSize = 14.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (isWideScreen) {
            // 大屏：两个二维码并排居中显示
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DonateListHorizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 微信支付二维码
                DonateQrCardCompact(
                    title = tr("微信支付", ja = "WeChat Pay", en = "WeChat Pay", hk = "微信支付"),
                    imageResId = R.drawable.donate_wechat_qr,
                    modifier = Modifier.weight(1f, fill = false)
                )
                // 支付宝二维码
                DonateQrCardCompact(
                    title = tr("支付宝", ja = "Alipay", en = "Alipay", hk = "支付寶"),
                    imageResId = R.drawable.donate_alipay_qr,
                    modifier = Modifier.weight(1f, fill = false),
                    quickJumpUrl = ALIPAY_QRCODE_URL
                )
            }
        } else {
            // 小屏：单列，卡片自带横向边距（见 [DonateQrCard]），这里不再叠
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DonateQrCard(
                    title = tr("微信支付", ja = "WeChat Pay", en = "WeChat Pay", hk = "微信支付"),
                    imageResId = R.drawable.donate_wechat_qr
                )
                DonateQrCard(
                    title = tr("支付宝", ja = "Alipay", en = "Alipay", hk = "支付寶"),
                    imageResId = R.drawable.donate_alipay_qr,
                    quickJumpUrl = ALIPAY_QRCODE_URL
                )
            }
        }
    }
}

@Composable
fun DonateQrCardCompact(
    title: String,
    imageResId: Int,
    modifier: Modifier = Modifier,
    quickJumpUrl: String? = null
) {
    val context = LocalContext.current
    val painter = painterResource(id = imageResId)
    val imageAspectRatio = remember(painter) {
        val size = painter.intrinsicSize
        if (size.width.isFinite() && size.height.isFinite() && size.height > 0f) {
            (size.width / size.height).coerceIn(0.1f, 10f)
        } else {
            1f
        }
    }

    // 大屏时固定最大尺寸
    val maxWidth = 280.dp
    val maxHeight = 360.dp

    Card(
        modifier = modifier
            .widthIn(max = maxWidth)
            .heightIn(max = maxHeight),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painter,
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(imageAspectRatio)
            )
            if (quickJumpUrl != null) {
                // 支付宝蓝色按钮，参考活动情报页样式
                Surface(
                    onClick = { openAlipayTransfer(context, quickJumpUrl) },
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF1677FF), // 支付宝蓝
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = tr("一键跳转", ja = "アプリで開く", en = "Open in app", hk = "一鍵跳轉"),
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DonateQrCard(
    title: String,
    imageResId: Int,
    quickJumpUrl: String? = null
) {
    val context = LocalContext.current
    val painter = painterResource(id = imageResId)
    val imageAspectRatio = remember(painter) {
        val size = painter.intrinsicSize
        if (size.width.isFinite() && size.height.isFinite() && size.height > 0f) {
            (size.width / size.height).coerceIn(0.1f, 10f)
        } else {
            1f
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = DonateListHorizontalPadding)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(),
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(0.dp),
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painter,
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(imageAspectRatio)
                )
                if (quickJumpUrl != null) {
                    // 支付宝蓝色按钮，参考活动情报页样式
                    Surface(
                        onClick = { openAlipayTransfer(context, quickJumpUrl) },
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1677FF), // 支付宝蓝
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .height(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tr("一键跳转", ja = "アプリで開く", en = "Open in app", hk = "一鍵跳轉"),
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 拉起支付宝跳转到收款码转账页
 * @param qrcodeUrl 收款码对应的 qr.alipay.com 链接
 */
private fun openAlipayTransfer(context: Context, qrcodeUrl: String) {
    val scheme = "alipays://platformapi/startapp?saId=10000007&qrcode=" + Uri.encode(qrcodeUrl)
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(scheme)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(
            context,
            tr("未检测到支付宝，请先安装", ja = "Alipay が見つかりません。インストールしてください", en = "Alipay not found. Install it first", hk = "未偵測到支付寶，請先安裝"),
            Toast.LENGTH_SHORT
        ).show()
    }
}

private data class DonationMonthGroup(
    val year: Int,
    val month: Int,
    val entries: List<DonationEntry>
)

private data class DonationHistoricalGroup(
    val channel: String,
    val entries: List<DonationEntry>
)

private data class DonationParsedContent(
    val months: List<DonationMonthGroup>,
    val historical: List<DonationHistoricalGroup>
)

data class DonationRankingItem(
    val name: String,
    val totalAmount: Double,
    val giftCount: Int = 0
)

private fun parseDonationContent(resp: DonationResponse): DonationParsedContent {
    val yearMap = resp.donations
    val years = yearMap.keys.mapNotNull { it.toIntOrNull() }.sortedDescending()
    val groups = mutableListOf<DonationMonthGroup>()
    for (year in years) {
        val monthsMap = yearMap[year.toString()].orEmpty()
        val months = monthsMap.keys.mapNotNull { it.toIntOrNull() }.sortedDescending()
        for (month in months) {
            val entries = monthsMap[month.toString()].orEmpty()
            groups += DonationMonthGroup(year = year, month = month, entries = entries)
        }
    }

    val historicalMap = yearMap["historical"].orEmpty()
    val preferredOrder = listOf("WeChat", "Alipay", "QQ")
    val orderedChannels = buildList {
        addAll(preferredOrder.filter { it in historicalMap })
        addAll(historicalMap.keys.filter { it !in preferredOrder }.sorted())
    }
    val historicalGroups = orderedChannels.map { channel ->
        DonationHistoricalGroup(channel = channel, entries = historicalMap[channel].orEmpty())
    }

    return DonationParsedContent(months = groups, historical = historicalGroups)
}

internal fun parseDonationRankings(resp: DonationResponse): List<DonationRankingItem> {
    val yearMap = resp.donations
    val years = yearMap.keys.mapNotNull { it.toIntOrNull() }.sortedDescending()
    val nameAmountMap = mutableMapOf<String, Double>()
    
    for (year in years) {
        val monthsMap = yearMap[year.toString()].orEmpty()
        for ((_, entries) in monthsMap) {
            for (entry in entries) {
                if (entry.isMoneyType()) {
                    val current = nameAmountMap[entry.name] ?: 0.0
                    nameAmountMap[entry.name] = current + entry.getAmountAsDouble()
                }
            }
        }
    }

    return nameAmountMap
        .map { (name, amount) -> DonationRankingItem(name = name, totalAmount = amount) }
        .sortedByDescending { it.totalAmount }
}

/**
 * 「打赏记录」tab 顶部的说明卡片：记录靠人工登记，提示打赏时备注 id 可同步显示，
 * 并说明存在延迟（最迟两天内）与联系方式。
 *
 * 与其它卡片同一套外壳（[DonateGroupCard]，20dp 圆角 + 16dp 横向边距、自带），
 * 不再自带 `horizontalPadding` 形参 —— 否则和别的卡对不齐。
 */
@Composable
private fun DonationManualNoteCard() {
    DonateGroupCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Text(
                text = tr("手动记录中...", ja = "手動記録中…", en = "Recorded manually…", hk = "手動記錄中…"),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onSurfaceContainer
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tr(
                    "打赏时可以备注自己的id，可同步显示在下方。古法手动登记，会存在延迟，最迟两天内。" +
                        "有疑问请联系sennagi@qq.com",
                    ja = "投げ銭の際にご自身の ID を添えていただくと、下の一覧に反映されます。手作業で登録するため、反映まで最大 2 日ほどかかります。" +
                        "ご不明な点は sennagi@qq.com までご連絡ください",
                    en = "Add your ID in the tip note and it shows up below. Entries are added by hand, so allow up to two days. " +
                        "Questions: sennagi@qq.com",
                    hk = "打賞嗰陣可以備註自己嘅 id，會同步顯示喺下面。古法手動登記，會有延遲，最遲兩日內。" +
                        "有疑問請聯絡 sennagi@qq.com"
                ),
                fontSize = 13.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                lineHeight = 20.sp
            )
        }
    }
}

/**
 * 打赏记录的**卡内单行**（不含卡片外壳，外壳由 [DonateGroupCard] 提供）。
 *
 * 2026-12-08 用户「你这个融合型列表别乱用啊，要以 MIUIx 为基础」：上一版这里自己
 * `Box + clip + background` 拼「首/中/末」三种圆角，是圆角不统一的来源。
 * 现在退化成普通行 —— 圆角全部由外层那张 miuix `Card` 提供。
 *
 * 配色也一并回到 miuix 色板（2026-12-08 用户「一切以设置-音频页的标准来做」）：
 * 卡片底色是 `surfaceContainer`，行内文字却用 Material 的 `onBackground` /
 * `onSurfaceVariant` —— 两套色板在深色主题下对不上（卡内文字比卡外标题更亮）。
 * 设置页统一用 `onSurfaceContainer` / `onSurfaceContainerVariant`，这里对齐。
 */
@Composable
private fun DonationEntryRow(entry: DonationEntry) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = entry.name,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onSurfaceContainer,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = entry.getRightDisplayText(),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (entry.isMoneyType()) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceContainerVariant,
            modifier = Modifier.weight(1f),
            maxLines = if (entry.isMoneyType()) 1 else 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End
        )
    }
}

/** 榜单的**卡内单行**（不含卡片外壳，外壳由 [DonateGroupCard] 提供）。 */
@Composable
private fun DonationRankingRow(
    rank: Int,
    item: DonationRankingItem,
) {
    val rankBadgeColor = when (rank) {
        1 -> Color(0xFFFFD54F)
        2 -> Color(0xFFB0BEC5)
        3 -> Color(0xFFFFCC80)
        else -> MiuixTheme.colorScheme.surfaceVariant
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(rankBadgeColor),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = rank.toString(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurfaceContainer
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = item.name,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onSurfaceContainer,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = String.format(Locale.US, "%.2f ", item.totalAmount) + tr("元", ja = "元", en = "CNY", hk = "元"),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.primary
        )
    }
}

@Composable
fun DonateBindDialog(
    rankings: List<DonationRankingItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    // 弹窗内临时选择：点条目只改它（再次点同一项 = 取消绑定）；右上角勾勾才落盘，
    // 下滑与左上角关闭均不保存——与「选择充电提示音」弹窗逻辑一致
    var tentativeIndex by remember { mutableStateOf(selectedIndex) }
    // 平板判定与共享层同口径用 smallestScreenWidthDp（screenWidthDp 会把手机横屏误判成平板，
    // 底距从「状态栏 + 5 + 24dp」掉到 24dp，最后一项被手势条切掉）。
    val isTablet = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp >= 600
    TemplateActionSheet(
        title = tr("选择绑定", ja = "連携先を選ぶ", en = "Choose account", hk = "選擇綁定"),
        leftIcon = MgaideIcons.Close,
        rightIcon = MgaideIcons.Ok,
        showRightButton = true,
        onDismissRequest = onDismiss,
        onLeftClick = onDismiss,
        onRightClick = { onSelect(tentativeIndex) },
        // 2026-12-12 用户「选择绑定弹窗左右边距现在好大，你看看是不是多层嵌套导致的」：
        // 是嵌套——外壳自带 24dp，里面 DonateGroupCard 又自带 16dp ⇒ 左右各 40dp。
        // 对齐首页那三个自定义弹窗（列表自己给 16dp、外壳不加）：
        // `scrollableContent = true` 让外壳不再施加横向 24dp，横向边距全部由列表 contentPadding 给。
        scrollableContent = true,
        bottomPadding = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .bounceOverscroll()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                // 2026-12-08 用户「列表初始顶距没做好」：
                // NexioUI 的标题栏是浮在内容之上的覆盖层、不参与内容布局，顶距必须内容自己给。
                // 原来写死 top = 8.dp（叠上外壳 contentTopSpacing 8dp 也才 16dp），首项仍被
                // 标题栏压住 —— 与「设置 → 铃声 / WebDAV」两个弹窗同一处境，照它们的口径：
                // 顶距 sheetTitleBarInset（手机 58 / 平板 56，随设备自适应）。
                //
                // 底距还要多补一段：NexioUI 把整张弹窗向下偏移了「状态栏高度 + 5dp」，
                // 写死的 24dp 正好落进这段偏移里、被推出屏幕，最后一行贴在手势条外面。
                // 与 DeviceRingtoneActivity 的音效弹窗、WebDavLanSync 的确认按钮同一公式：
                // 手机 = 状态栏 + 5dp + 24dp；平板走居中悬浮卡片、没有这段偏移，只留 24dp。
                contentPadding = PaddingValues(
                    // 横向 16dp = 首页自定义弹窗口径（外壳的 24dp 已由 scrollableContent 关掉）
                    start = 16.dp,
                    end = 16.dp,
                    top = com.sennagiapp.mgaide.ui.components.sheetTitleBarInset,
                    bottom = if (isTablet) {
                        24.dp
                    } else {
                        WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 5.dp + 24.dp
                    },
                )
            ) {
                if (rankings.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tr("暂无打赏记录", ja = "まだ記録がありません", en = "No tips yet", hk = "暫無打賞記錄"),
                                fontSize = 14.sp,
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant
                            )
                        }
                    }
                    return@LazyColumn
                }

                // 2026-12-08 用户「圆角统一一下，参考设置页」：这里原先是自拼「首/中/末」
                // 三种圆角，现在改成与页面列表完全同一个外壳 [DonateGroupCard] ——
                // 一张 miuix Card 装整组，圆角只由卡片外框提供。
                item(key = "bind-card") {
                    DonateGroupCard(horizontalPadding = 0.dp) {
                        rankings.forEachIndexed { index, item ->
                            val isSelected = index == tentativeIndex
                            BasicComponent(
                                title = item.name,
                                summary = String.format(Locale.US, "%.2f ", item.totalAmount) + tr("元", ja = "元", en = "CNY", hk = "元"),
                                startAction = {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when (index) {
                                                    0 -> Color(0xFFFFD54F)
                                                    1 -> Color(0xFFB0BEC5)
                                                    2 -> Color(0xFFFFCC80)
                                                    else -> MiuixTheme.colorScheme.surfaceVariant
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MiuixTheme.colorScheme.onSurface
                                        )
                                    }
                                },
                                endActions = {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { tentativeIndex = if (tentativeIndex == index) -1 else index }
                                    )
                                },
                                onClick = { tentativeIndex = if (tentativeIndex == index) -1 else index }
                            )
                        }
                    }
                }
            }
        }
    }
}
