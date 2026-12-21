package com.sennagiapp.mgaide.ui.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import com.sennagiapp.mgaide.MGAideApplication
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.data.history.AnnualReview
import com.sennagiapp.mgaide.data.history.AnnualReviewGate
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.sync.DeviceDirectory
import com.sennagiapp.mgaide.data.sync.DeviceIdentity
import com.sennagiapp.mgaide.ui.i18n.AppLang
import com.sennagiapp.mgaide.ui.i18n.AppLanguage
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.home.RecentlyAddedArtworkSizePx
import com.sennagiapp.mgaide.ui.home.RecentlyAddedReflectionArtwork
import com.sennagiapp.mgaide.ui.home.createRecentlyAddedReflection
import com.sennagiapp.mgaide.ui.mine.IdentityCard
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.random.Random
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/** 「继续听歌」退出的缩放时长：与 `res/anim/annual_review_exit.xml` 的 duration 一致。 */
internal const val EXIT_ZOOM_MS = 380

/**
 * 年度总结 · 2026-12-17 按 Pixso A26 设计稿（390×844 十一页）重做。
 *
 * - **背景**：播放界面同款彩色流光（`DynamicFlowBackground`，COLOR_FLOW 深色档），
 *   常驻不随页移动；不再叠加额外的弥散圆光斑。
 * - **版式**：页画布 390×844 等比适配容器（平板横屏居中留流光）。页内布局以「左对齐 + 纵向流式」
 *   为主，大数字后面的单位/说明跟随数字自适应排布（ArNumber 宽度锁定终值），不再按设计稿硬坐标定死。
 * - **动效**：划页、逐元素入场、常驻进度条见 [AnnualReviewMotion.kt]。
 */
@Composable
internal fun SettingsAnnualReviewScreen(onBack: () -> Unit, deferOpening: Boolean = false) {
    val context = LocalContext.current
    val viewModel = remember { MGAideApplication.instance.sharedMusicViewModel }

    val events by viewModel.playEvents.collectAsState()
    val years = remember(events) { AnnualReview.availableYears(events) }
    // 2026-12-18 用户「年度总结到 2027 年 1 月 1 日的 00:00 之后用户启动才显示」：
    // 本届报告回顾的是 2026 年。开放后（2027 年）若用户当天已听过歌，years 的末项
    // 就是 2027，按 lastOrNull() 选年会直接展示一份 2027 的空报告。锁定到报告年份，
    // 数据里没有该年记录时才退回有数据的最近一年。
    val selectedYear = remember(years) {
        if (AnnualReviewGate.REPORT_YEAR in years) AnnualReviewGate.REPORT_YEAR else years.lastOrNull() ?: AnnualReviewGate.REPORT_YEAR
    }

    val deviceNames = remember(events) {
        runCatching {
            val map = LinkedHashMap<String, Pair<String, String>>()
            DeviceDirectory.all(context).forEach { e ->
                val name = e.name.trim()
                if (name.isNotBlank()) map[e.id] = name to e.kind.trim()
            }
            val self = DeviceIdentity.snapshot(context)
            map[self.id] = self.name to self.kind
            map
        }.getOrDefault(emptyMap())
    }
    val localDeviceId = remember {
        runCatching { DeviceIdentity.snapshot(context).id }.getOrDefault("")
    }
    val summary = remember(events, selectedYear, deviceNames, localDeviceId) {
        AnnualReview.summarize(
            events = events,
            year = selectedYear,
            deviceNames = deviceNames,
            localDeviceId = localDeviceId,
        )
    }
    // 名片交换记录：优先跟 viewModel 的 Room 流（实时）；流尚未发出首帧时用仓库一次性读兜底，
    // 避免首次组合时读到初始空列表而把名片交换统计成 0。
    val exchangedCards by viewModel.exchangedCards.collectAsState()
    var cardRecordsFallback by remember { mutableStateOf<List<com.sennagiapp.mgaide.data.model.IdentityCard>>(emptyList()) }
    LaunchedEffect(exchangedCards.isEmpty()) {
        if (exchangedCards.isEmpty() && cardRecordsFallback.isEmpty()) {
            cardRecordsFallback = withContext(Dispatchers.IO) {
                runCatching {
                    com.sennagiapp.mgaide.data.repository.IdentityCardRepository(context).getExchangedCards()
                }.getOrDefault(emptyList())
            }
        }
    }
    val annualCards = remember(exchangedCards, cardRecordsFallback) {
        if (exchangedCards.isNotEmpty()) exchangedCards else cardRecordsFallback
    }
    // 雷达数据响应式订阅（2026-12-18 用户「平板只显示了三个人，手机是正常的 6 个」）：
    // 擦肩记录 / 对端档案 / 在线列表都是异步落盘的，年度页只在组合时取一次快照，
    // 平板上同步慢于进入页面就会少算。订阅它们的内存镜像，后到即重算。
    val radarCaptureRecords by com.sennagiapp.mgaide.data.radar.RadarCaptureStore.records.collectAsState()
    val radarPeerProfiles by com.sennagiapp.mgaide.data.radar.RadarPeerStore.profiles.collectAsState()
    val radarOnlinePeers by com.sennagiapp.mgaide.data.radar.RadarScanner.radarUsers.collectAsState()
    val extras = remember(selectedYear, annualCards, radarCaptureRecords, radarPeerProfiles, radarOnlinePeers) {
        computeAnnualExtras(context, selectedYear, annualCards)
    }
    val firstMeetDate = remember(events) {
        val ts = AnnualReview.firstEverTs(events)
        if (ts > 0L) {
            runCatching { Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate() }.getOrNull()
        } else null
    }
    // 年度单曲页「曲库照片墙」要用的封面池：曲库/活动/切片/素材里所有带封面的歌（去重）。
    // 2026-12-18 用户「歌单墙上直接从曲库里获取图片，不是从用户听过的里面获取，不然有些
    // 只听了两首的会很奇怪」：原先只读 ViewModel 的四个列表，但那是经屏蔽过滤、且冷启动
    // 直进年度总结时往往还没拉到（fetchAllLists 异步）的内存态 —— 墙上 70 格就只剩年度单曲
    // 一张封面反复铺，看起来像「只听过两首」。这里再从本地曲库快照 content_snapshot.json
    // 直接读一遍（与首页冷启动同一份持久化），两路合并去重，保证墙始终是整个曲库的封面。
    val qukuSongs by viewModel.qukuList.collectAsState()
    val liveSongs by viewModel.liveList.collectAsState()
    val sliceSongs by viewModel.sliceList.collectAsState()
    val materialSongs by viewModel.materialList.collectAsState()
    val snapshotCovers by produceState<List<String>>(initialValue = emptyList(), Unit) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val snap = com.sennagiapp.mgaide.data.local.LibrarySnapshotStore(context.filesDir).read()
                buildList {
                    listOf(snap?.quku, snap?.live, snap?.slice, snap?.material).forEach { list ->
                        list?.forEach { item -> item.cover?.trim()?.takeIf { it.isNotBlank() }?.let { add(it) } }
                    }
                }.distinct()
            }.getOrDefault(emptyList())
        }
    }
    val libraryCovers = remember(qukuSongs, liveSongs, sliceSongs, materialSongs, snapshotCovers) {
        buildList {
            addAll(snapshotCovers)
            listOf(qukuSongs, liveSongs, sliceSongs, materialSongs).forEach { list ->
                list.forEach { item ->
                    val c = item.cover?.trim().orEmpty()
                    if (c.isNotBlank()) add(c)
                }
            }
        }.distinct()
    }
    // 照片墙预取（2026-12-18 用户「有些用户来不及下载显示对应的图，尽量在冷启动后到达那一页之前下载」）：
    // 单曲页是第 3 页，用户至少要划两次才到，这期间足够把 70 张封面拉进内存缓存。
    // 进入年度总结即按墙格实际显示尺寸（120dp × density）预取——与 TopSongWall 里 AsyncImage
    // 的目标尺寸一致，Coil 按 size 命中同一份缓存键，到页时不再等待网络。
    // 冷启动时曲库快照先到（snapshotCovers），先预取快照里的；网络列表到齐后补预取增量。
    val wallTilePx = with(LocalDensity.current) { WALL_TILE.dp.roundToPx() }
    LaunchedEffect(libraryCovers) {
        if (libraryCovers.isEmpty()) return@LaunchedEffect
        val loader = context.imageLoader
        val gate = kotlinx.coroutines.sync.Semaphore(6)
        // 每次最多并发 6 张，避免抢占冷启动期其它图片解码的带宽
        coroutineScope {
            libraryCovers.take(WALL_PREFETCH_MAX).forEach { url ->
                launch {
                    gate.withPermit {
                        runCatching {
                            loader.enqueue(
                                ImageRequest.Builder(context)
                                    .data(url)
                                    .size(coil.size.Size(wallTilePx, wallTilePx))
                                    .build()
                            )
                        }
                    }
                }
            }
        }
    }
    val content = remember(summary, extras, firstMeetDate, events, selectedYear, libraryCovers) {
        AnnualContent(
            summary = summary,
            extras = extras,
            firstMeetDate = firstMeetDate,
            artistCovers = AnnualReview.artistCovers(events, selectedYear),
            libraryCovers = libraryCovers,
        )
    }
    // 单日峰值页的时段词（晚上/下午…）由当天最早记录的小时决定
    val peakDayStartHour = remember(summary, events, selectedYear) {
        val d = AnnualReview.peakDay(summary.calendar)?.date
        val zone = ZoneId.systemDefault()
        val hour = if (d == null) null else events.filter { it.ts > 0L }
            .filter { Instant.ofEpochMilli(it.ts).atZone(zone).toLocalDate() == d }
            .minOfOrNull { Instant.ofEpochMilli(it.ts).atZone(zone).hour }
        hour ?: 20
    }

    val flowCover = summary.topSong?.cover.orEmpty()
    // 彩色流光背景（与播放界面 COLOR_FLOW 同款）需要的封面位图：
    // 与播放界面同口径 allowHardware(false)（DynamicFlow 要读像素），无封面时为 null 走组件深色兜底
    val flowCoverBitmap by produceState<android.graphics.Bitmap?>(initialValue = null, flowCover) {
        value = null
        if (flowCover.isBlank()) return@produceState
        value = runCatching {
            val request = ImageRequest.Builder(context)
                .data(flowCover)
                .allowHardware(false)
                .size(512)
                .build()
            val drawable = context.imageLoader.execute(request).drawable ?: return@runCatching null
            javaBitmapFromDrawable(drawable)
        }.getOrNull()
    }

    // 自动开播：曲库与播放器就绪后立刻播年度单曲（音量渐入）。
    // 桌面直进时 MainActivity 在后台组合、HomeScreen 的 initializePlayer() 可能还没被调
    //（或播放器正在连接、曲库还没拉取），只等 mediaControllerReady 会永远等不到 →
    // 这里主动补齐：确保播放器初始化 + 曲库开始拉取，并在播放器未就绪时重试。
    val librarySongs = remember {
        listOf(viewModel.qukuList, viewModel.liveList, viewModel.sliceList, viewModel.materialList)
    }
    val songCounts by remember { derivedStateOf { librarySongs.map { it.value.size } } }
    val hasTopSong = summary.topSong != null
    var songStarted by remember(selectedYear) { mutableStateOf(false) }
    val nowPlaying by viewModel.isPlaying.collectAsState()
    val currentSong by viewModel.currentSong.collectAsState()
    // 自动开播（桌面直进时 MainActivity 留在底下，首页的 initializePlayer / fetchAllLists
    // 可能还没跑到或起得很晚）：进入总结页即自己确保播放器连接 + 曲库拉取，不依赖 readyToken。
    LaunchedEffect(selectedYear, hasTopSong) {
        if (!hasTopSong || songStarted) return@LaunchedEffect
        repeat(60) {
            if (songStarted) return@LaunchedEffect
            // 已经真的在播了（比如恢复会话/别处已起播）就别再抢入一个新队列
            val top = content.summary.topSong
            if (nowPlaying && top != null && currentSong?.stableKey() == top.songKey) {
                songStarted = true
                return@LaunchedEffect
            }
            if (playAnnualSong(viewModel, content)) {
                songStarted = true
                return@LaunchedEffect
            }
            // 播放器未连上 / 曲库未到位：补一次初始化与拉取（各自幂等，有在飞的任务会跳过）
            viewModel.initializePlayer()
            if (songCounts.none { it > 0 }) {
                viewModel.fetchAllLists(force = false, eagerNonCritical = false)
            }
            kotlinx.coroutines.delay(500)
        }
    }

    // 跳过 / 走完最后一页时先弹「稍后在哪看」引导，点「好的」再真正退出。
    // 系统返回键/手势退出不弹——那是「返回」心智，不该被打断。
    var showLaterGuide by remember { mutableStateOf(false) }
    // 只有翻到尾页点「继续听歌」才算看完；左上角跳过不算，下次启动仍会进入。
    var finishedByUser by remember { mutableStateOf(false) }
    // 2026-12-18 用户「弹窗上出来了，可是变透明了」：
    // 本页是独立 Activity，不走 MgListPage，LocalSecondaryPageBackdrop 为 null；
    // 而 MgaideWindowDialog 的全局兜底 currentRootDialogBackdrop / currentSecondaryPageBackdrop
    // 是进程级状态，里面残留的是**底下主页**的 LayerBackdrop —— 那块背板录的是另一个 Window，
    // 本页根本没有往里画，采到的就是一片透明。所以本页自建一块背板：根 Box 用
    // layerBackdrop 把页面内容录进去，再显式传给弹窗（与 HomeScreen 无网弹窗同一做法）。
    val pageBackdrop = rememberLayerBackdrop()
    fun exitWithZoom(finished: Boolean) {
        finishedByUser = finished
        showLaterGuide = true
    }
    fun reallyExit() {
        if (finishedByUser) AnnualReviewGate.markWatched(context, selectedYear)
        showLaterGuide = false
        onBack()
    }
    com.sennagiapp.mgaide.ui.home.AnnualReviewLaterGuideDialog(
        show = showLaterGuide,
        backdrop = pageBackdrop,
        onFinish = { reallyExit() },
    )

    val pageCount = AnnualPageKind.entries.size
    val pagerState = rememberAnnualPagerState(pageCount)

    // 启动直进年度总结（deferOpening）时：冷启动并发着主页组合、曲库恢复、70 张封面解码和流光背景首帧，
    // 立刻播「26」入场会被抢帧拖卡。改为等流光背景首帧就绪 + 帧节奏连续平稳后再放开场动画，
    // 期间只显示背景与常驻页眉（开场页内容在进度 0 时本来就不可见）。
    // 从账号页入口进入不推迟，立即播。
    var bgReady by remember { mutableStateOf(false) }
    var openingReady by remember { mutableStateOf(!deferOpening) }
    LaunchedEffect(deferOpening, bgReady) {
        if (!deferOpening || openingReady || !bgReady) return@LaunchedEffect
        // 先让出 320ms 给冷启动的图片解码 / 曲库恢复等并行任务落定，再要求连续 3 帧不超过 34ms
        kotlinx.coroutines.delay(320)
        var last = withFrameNanos { it }
        val startNs = last
        var stable = 0
        while (stable < 3 && last - startNs < 650_000_000L) {
            val now = withFrameNanos { it }
            val dtMs = (now - last) / 1_000_000f
            if (dtMs <= 34f) stable++ else stable = 0
            last = now
        }
        openingReady = true
    }

    // 系统返回：不在首页时回上一页，首页才退出
    ImmersiveBackGate(
        enabled = true,
        onBack = {
            val cur = pagerState.current
            if (cur > 0) pagerState.move(cur - 1, -1) else onBack()
        },
    )

    // 根 Box 录进本页背板：引导弹窗（挂在 Activity 的 MiuixPopupHost 里、与本 Box 是兄弟）
    // 采这块背板出玻璃，满足 miuix「背板含页面但不含弹窗宿主」的前提，不会自采样。
    Box(
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(pageBackdrop),
    ) {
        AnnualReviewPager(
            pageCount = pageCount,
            // 只用年份做页槽 key：events/统计是异步装进来的（首帧空表 → 随后到齐），
            // 把 totalPlays 之类算进 key 会在数据到达时重建整棵页面子树，
            // 入场/数字动画随之从 0 重播一遍。数据更新走正常重组即可。
            pageKey = { selectedYear },
            coverBitmap = flowCoverBitmap,
            state = pagerState,
            isPlaying = nowPlaying,
            onClose = { exitWithZoom(finished = false) },
            onPlayPause = { viewModel.togglePlayPause() },
            onTap = { cur ->
                if (AnnualPageKind.entries[cur] == AnnualPageKind.OPENING) pagerState.move(1, 1)
            },
            onBackgroundReady = { bgReady = true },
        ) { index, active, settled, forward ->
            when (AnnualPageKind.entries[index]) {
                AnnualPageKind.OPENING -> OpeningPage(content, openingReady)
                AnnualPageKind.TOTALS -> TotalsPage(content)
                AnnualPageKind.TOP_SONG -> TopSongPage(content)
                AnnualPageKind.TOP_ARTIST -> TopArtistPage(content)
                AnnualPageKind.TIME_PERIOD -> TimePeriodPage(content.summary)
                AnnualPageKind.PEAK_DAY -> PeakDayPage(content.summary, peakDayStartHour)
                AnnualPageKind.SEASONS -> SeasonsPage(content)
                AnnualPageKind.CALENDAR -> CalendarYearPage(content.summary)
                AnnualPageKind.RADAR -> RadarPage(content)
                AnnualPageKind.CARD_EXCHANGE -> CardExchangePage(content)
                AnnualPageKind.XIAMEN -> XiamenPage(content.extras)
                AnnualPageKind.FINALE -> FinalePage(content, selectedYear, active, onContinue = { exitWithZoom(finished = true) })
            }
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────
// 页面枚举
// ────────────────────────────────────────────────────────────────────────────

/** 十二页（A26 设计稿顺序）。 */
private enum class AnnualPageKind {
    OPENING, TOTALS, TOP_SONG, TOP_ARTIST, TIME_PERIOD, PEAK_DAY,
    SEASONS, CALENDAR, RADAR, CARD_EXCHANGE, XIAMEN, FINALE,
}

// ────────────────────────────────────────────────────────────────────────────
// 数据拼装
// ────────────────────────────────────────────────────────────────────────────

/** 聚合层结论 + 初遇日 + 雷达/厦门（本机维度）+ 年度歌手封面。 */
private data class AnnualContent(
    val summary: AnnualReview.Summary,
    val extras: AnnualExtras,
    val firstMeetDate: LocalDate?,
    val artistCovers: Map<String, String> = emptyMap(),
    /** 曲库全部带封面的歌（年度单曲页照片墙的封面池）。 */
    val libraryCovers: List<String> = emptyList(),
) {
    /** 年度歌手主头像（首位歌手封面；无则用年度单曲封面兜底）。 */
    val topArtistCover: String
        get() = summary.topArtists.firstOrNull()?.let { artistCovers[it.name] }.orEmpty()
            .ifBlank { summary.topSong?.cover.orEmpty() }
}

/**
 * 年度总结里**只有本机数据**能支撑的两块：
 * - 雷达：蓝牙 + 局域网 + 擦肩记录里发现过的毛怪数（UID 去重），以及其中带对端档案头像的人。
 * - 厦门：标记过的店铺总数 + 打卡数 + 收藏数。
 */
private data class AnnualExtras(
    val radarPeerCount: Int = 0,
    val radarMessageCount: Int = 0,
    /** 雷达发现过的毛怪头像（`RadarPeerStore` 档案头像；不含交换名片头像）。 */
    val radarAvatars: List<String> = emptyList(),
    val xiamenTotal: Int = 0,
    val xiamenCheckedIn: Int = 0,
    val xiamenFavorite: Int = 0,
    val xiamenNewThisYear: Int = 0,
    /** 厦门探索度口径：全部有效推荐点数（与厦门工具页同一份 `valid_store_ids` 缓存）。 */
    val xiamenStoreTotal: Int = 0,
    /** 其中已标记（打卡/收藏）的店数。 */
    val xiamenExplored: Int = 0,
    /** 名片交换：本年度交换过的同好数（按名片 id 去重）。 */
    val cardExchangeCount: Int = 0,
    /** 交换涉及的城市数。 */
    val cardExchangeCities: Int = 0,
    /** 其中一个城市名（城市数=1 时展示用）。 */
    val cardExchangeCity: String? = null,
    /** 8 月 21–24 日在上海（演唱会期间）交换过的同好数。 */
    val cardExchangeConcertCount: Int = 0,
    /** 交换名片对端头像（仅 http 可直接加载的）。 */
    val cardExchangeAvatars: List<String> = emptyList(),
    /** 本年度交换过的对端名片（最近优先，最多 4 张）：名片页直接用真 [IdentityCard] 组件渲染。 */
    val cardExchangeCards: List<com.sennagiapp.mgaide.data.model.IdentityCard> = emptyList(),
    /** 厦门页照片带：已标记店铺的封面（优先用户标记过的，不足用全部店铺补），最多 12 张。 */
    val xiamenStorePhotos: List<String> = emptyList(),
) {
    val hasRadar: Boolean get() = radarPeerCount > 0 || radarMessageCount > 0
    val hasXiamen: Boolean get() = xiamenTotal > 0
}

/** 本机用户头像：`mg_auth/mg_profile` 里的 `avatarUrl`（与雷达/账号同一口径）。 */
private fun loadSelfAvatar(context: Context): String = runCatching {
    val raw = context.applicationContext
        .getSharedPreferences(PrefsFiles.Auth, Context.MODE_PRIVATE)
        .getString("mg_profile", null) ?: return ""
    com.sennagiapp.mgaide.data.local.AppJson.gson
        .fromJson(raw, com.sennagiapp.mgaide.data.model.MgUserProfile::class.java)
        ?.avatarUrl?.trim().orEmpty()
}.getOrDefault("")

/**
 * 雷达同好头像：只认雷达自己发现过的人（蓝牙在线 ∪ 局域网在线 ∪ 擦肩记录，UID 去重），
 * 头像只取 `RadarPeerStore` 里的对端档案；**不再用交换名片头像兜底**（名片不属于雷达）。
 */
private fun collectRadarAvatars(context: Context, uids: Collection<String>): List<String> {
    val appCtx = context.applicationContext
    return runCatching {
        com.sennagiapp.mgaide.data.radar.RadarPeerStore.ensureLoaded(appCtx)
        val profiles = com.sennagiapp.mgaide.data.radar.RadarPeerStore.load(appCtx)
        // 按 UID 去重，不按头像 URL 去重（2026-12-18 用户「平板只显示了三个人，手机是正常的 6 个」）：
        // 多人档案缺头像时会一起回退到同一张预置默认图，按 URL 去重会把它们压成一个环绕位。
        val out = ArrayList<String>()
        for (uid in uids) {
            // 档案缺头像时回退预置账号，并统一归一化 http/相对地址
            val url = com.sennagiapp.mgaide.data.radar.resolveRadarAvatarUrl(
                appCtx, uid, profiles[uid]?.avatarUrl,
            )
            // 完全没有头像的人也占位（空串 → ArAvatar 回落品牌图标），保证环绕人数 = 雷达遇见人数
            out.add(url)
            if (out.size >= ArRadar.MAX) break
        }
        out
    }.getOrDefault(emptyList())
}

private fun computeAnnualExtras(
    context: Context,
    year: Int,
    cardRecords: List<com.sennagiapp.mgaide.data.model.IdentityCard>,
): AnnualExtras {
    // 毛怪雷达口径（2026-12-17 用户）：蓝牙 + 局域网 + 记录里发现过的毛怪，按 UID 去重后的数量。
    // 在线发现（蓝牙/局域网）来自 RadarScanner 的实时列表，历史来自 RadarCaptureStore 的记录。
    val radarUids = LinkedHashSet<String>()
    // 1) 蓝牙 / 局域网在线发现（扫描中）：附近列表 + BLE 设备表 + 局域网在线表
    runCatching {
        com.sennagiapp.mgaide.data.radar.RadarScanner.radarUsers.value.forEach { u ->
            if (u.deviceId.isNotBlank()) radarUids.add(u.deviceId)
        }
    }
    runCatching {
        com.sennagiapp.mgaide.data.radar.RadarScanner.blePeers.value.forEach { uid ->
            if (uid.isNotBlank()) radarUids.add(uid)
        }
    }
    runCatching {
        com.sennagiapp.mgaide.data.radar.RadarScanner.onlinePeers.value.keys.forEach { uid ->
            if (uid.isNotBlank()) radarUids.add(uid)
        }
    }
    runCatching {
        com.sennagiapp.mgaide.data.radar.RadarScanner.discoveredUidsSnapshot().forEach { uid ->
            if (uid.isNotBlank()) radarUids.add(uid)
        }
    }
    // 2) 蓝牙 / 局域网历史发现：每次发现都会写入 RadarPeerStore 档案 + 每日发现表（captureDayMap）
    runCatching {
        com.sennagiapp.mgaide.data.radar.RadarPeerStore.load(context).keys.forEach { uid ->
            if (uid.isNotBlank()) radarUids.add(uid)
        }
    }
    runCatching {
        com.sennagiapp.mgaide.data.radar.RadarPrefs.getCaptureDayMap(context).keys.forEach { uid ->
            if (uid.isNotBlank()) radarUids.add(uid)
        }
    }
    runCatching {
        com.sennagiapp.mgaide.data.radar.RadarPrefs.getAllowAgainMap(context).keys.forEach { uid ->
            if (uid.isNotBlank()) radarUids.add(uid)
        }
    }
    // 3) 擦肩记录（记录页）
    runCatching {
        com.sennagiapp.mgaide.data.radar.RadarCaptureStore.load(context).forEach { rec ->
            if (rec.uid.isNotBlank()) radarUids.add(rec.uid)
        }
    }
    // 私聊历史：消息总数 + 会话对端 UID（有些对端只剩聊天记录/档案未及时建档，也算雷达遇见过）
    val radarChatMap: Map<String, List<com.google.gson.JsonObject>> = runCatching {
        val f = File(context.filesDir, "radar_chat_history.json")
        if (!f.exists()) emptyMap() else {
            val raw = f.readText()
            if (raw.isBlank()) emptyMap() else {
                val type = object : com.google.gson.reflect.TypeToken<Map<String, List<com.google.gson.JsonObject>>>() {}.type
                com.sennagiapp.mgaide.data.local.AppJson.gson.fromJson<Map<String, List<com.google.gson.JsonObject>>>(raw, type).orEmpty()
            }
        }
    }.getOrDefault(emptyMap())
    val msgCount = radarChatMap.values.sumOf { it.size }
    radarChatMap.keys.forEach { uid -> if (uid.isNotBlank()) radarUids.add(uid) }
    val marks = runCatching {
        com.sennagiapp.mgaide.data.model.XiamenMarksStore.load(context)
    }.getOrDefault(emptyList())
    val yearStart = LocalDate.of(year, 1, 1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val yearEnd = LocalDate.of(year + 1, 1, 1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    // 厦门探索度：与厦门工具页同一个口径（已标记店数 / 全部有效推荐点数）。
    // 工具页把有效店铺 id 缓存在 xiamen_progress_cache 的 valid_store_ids 里，这里直接读同一份。
    // 年度页原先用 打卡/(打卡+收藏) 当「已打卡占比」：收藏与打卡重复计同一家店，分母被撑大 → 94%。
    val validStoreIds: Set<String> = runCatching {
        context.applicationContext
            .getSharedPreferences("xiamen_progress_cache", Context.MODE_PRIVATE)
            .getStringSet("valid_store_ids", null)
    }.getOrNull().orEmpty()
    val xiamenExplored = if (validStoreIds.isNotEmpty()) {
        marks.count { it.shopId.trim() in validStoreIds }
    } else 0
    // 名片交换总结（仅本年度）：按名片 id 去重；8/21–8/24 在上海的算「演唱会遇见」
    val zone = ZoneId.systemDefault()
    val yearCards = cardRecords.filter { card ->
        runCatching { Instant.ofEpochMilli(card.exchangeDate).atZone(zone).year == year }.getOrDefault(false)
    }
    val concertCards = yearCards.filter { card ->
        val city = card.exchangeCity.orEmpty()
        if (!city.contains("上海")) return@filter false
        val d = runCatching { Instant.ofEpochMilli(card.exchangeDate).atZone(zone).toLocalDate() }.getOrNull()
            ?: return@filter false
        d.monthValue == 8 && d.dayOfMonth in 21..24
    }
    val cardCities = yearCards.mapNotNull { it.exchangeCity?.trim()?.takeIf { c -> c.isNotBlank() } }.distinct()
    val cardAvatars = yearCards.mapNotNull { card ->
        card.avatar.trim().takeIf { it.startsWith("http://") || it.startsWith("https://") }
    }.distinct().take(4)
    // 名片页直接渲染真名片：按交换时间倒序取最近 3 张（扇形三张位）
    val cardShowcase = yearCards
        .distinctBy { it.id }
        .sortedByDescending { it.exchangeDate }
        .take(3)
    return AnnualExtras(
        radarPeerCount = radarUids.size,
        radarMessageCount = msgCount,
        radarAvatars = collectRadarAvatars(context, radarUids),
        xiamenTotal = marks.size,
        xiamenCheckedIn = marks.count { it.checkedIn },
        xiamenFavorite = marks.count { it.favorite },
        xiamenNewThisYear = marks.count { it.updatedAt in yearStart until yearEnd },
        xiamenStoreTotal = validStoreIds.size,
        xiamenExplored = xiamenExplored,
        cardExchangeCount = yearCards.map { it.id }.distinct().size,
        cardExchangeCities = cardCities.size,
        cardExchangeCity = cardCities.singleOrNull(),
        cardExchangeConcertCount = concertCards.map { it.id }.distinct().size,
        cardExchangeAvatars = cardAvatars,
        cardExchangeCards = cardShowcase,
        xiamenStorePhotos = collectXiamenStorePhotos(context, marks.map { it.shopId.trim() }.filter { it.isNotBlank() }),
    )
}

/**
 * 厦门页照片带：从厦门工具页的云端 JSON **本地缓存**里取店铺照片（不发网络请求）。
 * 用户标记过的店排前面（按标记时间倒序），其余按原顺序补齐；**每家店的多张图都收**，
 * 共取 [XIAMEN_PHOTO_MAX] 张，保证照片带有足够的图持续循环。
 * 缓存 prefs 为 `xiamen_cloud_json_cache`，key = base64(url) + "_body"（见 `httpGetText`）。
 */
private const val XIAMEN_PHOTO_MAX = 12

private fun collectXiamenStorePhotos(context: Context, markedIds: List<String>): List<String> {
    return runCatching {
        val prefs = context.applicationContext.getSharedPreferences(
            "xiamen_cloud_json_cache", Context.MODE_PRIVATE,
        )
        fun bodyOf(url: String): String? {
            val key = android.util.Base64.encodeToString(url.toByteArray(), android.util.Base64.NO_WRAP)
            return prefs.getString("${key}_body", null)?.takeIf { it.isNotBlank() }
        }
        val dishes = bodyOf(com.sennagiapp.mgaide.ui.tools.XIAMEN_DISHES_URL)
            ?.let { com.sennagiapp.mgaide.ui.tools.parseDishesFromJson(it) }
            .orEmpty()
        val photos = ArrayList<String>(XIAMEN_PHOTO_MAX)
        fun push(url: String): Boolean {
            val u = url.trim()
            if (u.isBlank() || photos.contains(u)) return false
            photos.add(u)
            return photos.size >= XIAMEN_PHOTO_MAX
        }
        // 标记过的店优先（marks 已按 updatedAt 倒序，保留传入顺序）；每家店主图在前、多图补齐
        fun pushDish(d: com.sennagiapp.mgaide.data.model.DishItem): Boolean {
            if (push(d.imageUrl)) return true
            for (u in d.images) if (push(u)) return true
            return false
        }
        for (id in markedIds) {
            val hit = dishes.firstOrNull { it.shopId.trim() == id } ?: continue
            if (pushDish(hit)) return photos
        }
        for (d in dishes) if (pushDish(d)) return photos
        photos
    }.getOrDefault(emptyList())
}

private fun javaBitmapFromDrawable(drawable: android.graphics.drawable.Drawable): android.graphics.Bitmap {
    val w = drawable.intrinsicWidth.coerceAtLeast(1)
    val h = drawable.intrinsicHeight.coerceAtLeast(1)
    val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    drawable.setBounds(0, 0, w, h)
    drawable.draw(canvas)
    return bmp
}

// ────────────────────────────────────────────────────────────────────────────
// 版式小件（全部走流式布局：左对齐、间距自适应、文字不裁切）
// ────────────────────────────────────────────────────────────────────────────

/** 页内绝对锚点（设计稿 dp，相对页画布左上角；盒内按内容自适应大小）。 */
private fun Modifier.at(x: Float, y: Float): Modifier = this.offset(x.dp, y.dp)

/** 流程文字：不设固定高度、默认不裁切（`overflow = Visible`）；[ellipsis] 仅用于定宽单行项。 */
@Composable
private fun ArLabel(
    text: String,
    size: Float,
    lineHeight: Float,
    weight: Int,
    color: Color = Color.White,
    align: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    ellipsis: Boolean = false,
) {
    val single = singleLine || ellipsis
    Text(
        text = text,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
        fontWeight = FontWeight(weight),
        color = color,
        textAlign = align,
        maxLines = if (single) 1 else Int.MAX_VALUE,
        softWrap = !single,
        overflow = if (ellipsis) TextOverflow.Ellipsis else TextOverflow.Visible,
        modifier = modifier,
    )
}

/** 页标题的一行（单行不换行：长文案交给字号自适应，不允许折行后与下一行叠印）。 */
@Composable
private fun ArTitleLine(text: String) {
    Text(
        text = text,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        fontWeight = FontWeight.Black,
        color = Color.White,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Visible,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * 两行标题（36/44 Black）。
 * 2026-12-18 用户「热力图和最久一天的顶部文字标题重叠了」：
 * 两个 [ArTitleLine] 各自是独立 `Text`，在被 `Box(graphicsLayer)` 包裹做上浮入场时，
 * 上一行的字形会溢出到下一行的行框里造成叠印。改为单个 `Text` 用 `\n` 拼两行，
 * 行距由同一个 `lineHeight` 统一控制，彻底不会叠；`includeFontPadding=false`
 * 去掉首行顶部多余的字体留白，让行框与字形严格对齐。
 *
 * 同日用户「有些页面文案去到三行的，但第三行会被吞掉」：原先 `maxLines = 2`，第二行过长
 * 自动折行后第三行直接被裁。改为不限制行数，由下方内容按实际高度自然顺延。
 */
@Composable
private fun ArTitlePair(line1: String, line2: String) {
    Text(
        text = "$line1\n$line2",
        style = TextStyle(
            fontSize = 36.sp,
            lineHeight = 44.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
        maxLines = Int.MAX_VALUE,
        overflow = TextOverflow.Visible,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** 圆角卡片底（纯白透明层，无阴影）。 */
private fun Modifier.arCardBg(radius: Float, color: Color): Modifier =
    this.clip(RoundedCornerShape(radius.dp)).background(color)

private fun isEnglishLocale(): Boolean = AppLanguage.resolved == AppLang.EN

// ────────────────────────────────────────────────────────────────────────────
// 空数据兜底（2026-12-18 用户「雷达页的文案也需要兜底优化；你看看其他页有没有还需要兜底文案的」）
// ────────────────────────────────────────────────────────────────────────────

/** 全年一条播放记录都没有：所有「数据型」页面（总量/单曲/艺人/时段/最久一天/四季/热力图）统一走空态。 */
private val AnnualReview.Summary.isEmptyYear: Boolean
    get() = totalPlays <= 0 && totalMs <= 0L && calendar.isEmpty()

/**
 * 空态页：标题保留原页的两行，下方只放一句温和的兜底文案，不再出现「0 首歌 / 0% / 春天 0%」这类空数字。
 * 文案各页可自定义，默认是通用的「今年还没有听歌记录」。
 */
@Composable
private fun ArEmptyStatePage(
    line1: String,
    line2: String,
    hint: String,
    modifier: Modifier = Modifier,
) {
    val reveal = arEnterProgress(delayMs = 420f, durationMs = 560f, easing = { t -> easeOutCubic(t) })
    ArPageRoot {
        Column(modifier = modifier.at(24f, 124f).width(342.dp)) {
            ArTitlePair(line1, line2)
            Spacer(Modifier.height(28.dp))
            ArLabel(
                text = hint, size = 17f, lineHeight = 26f, weight = 600, color = ArColor.White80,
                modifier = Modifier.fillMaxWidth().arFadeRiseBy(reveal, 0f, 1f),
            )
        }
    }
}

private fun arEmptyHint(): String = tr(
    "今年还没有听歌记录，等有声音了再来回看吧",
    ja = "今年はまだ再生記録がありません。音ができたらまた振り返ろう",
    en = "No listening records this year — come back once there's some music",
    hk = "今年還沒有聽歌記錄，等有聲音了再來回看吧",
)

// ────────────────────────────────────────────────────────────────────────────
// 01 开场
// ────────────────────────────────────────────────────────────────────────────

@Composable
private fun OpeningPage(c: AnnualContent, startReady: Boolean) {
    val year = c.summary.year
    val yy = (year % 100).toString().padStart(2, '0')
    // 2026-12-17 用户逐项要求：进入第一页时先只出现「26」——
    // 在页面正中硬切浮现（不是从屏幕底部升起）、略微上浮，随后缓缓左移到版式里的位置；
    // 其余文字在它左移的过程中上浮淡入。
    // 启动直进时等性能稳定（背景首帧 + 帧节奏平稳）再放行，避免冷启动卡顿把「26」入场拖花。
    val p by arEnterProgress(durationMs = 1250f, easing = { f -> f }, enabled = startReady)
    // 2026-12-17 用户「有一帧错位」：原来宽度靠 onSizeChanged 回填，首帧 yyWidthDp 还是 0，
    // translationX 直接给 171dp → 「26」首帧偏到右侧被裁掉半截。改成用 TextMeasurer
    // 在组合期同步量出终宽，并且位移挂在定宽盒子上（居中/靠左都由盒子决定，不依赖绘制宽）。
    val densityObj = LocalDensity.current
    val density = densityObj.density
    val yyStyle = remember {
        TextStyle(
            fontSize = 236.sp,
            lineHeight = 236.sp,
            fontWeight = FontWeight(900),
            color = ArColor.White95,
        )
    }
    val yyMeasurer = rememberTextMeasurer()
    val yyWidthDp = remember(yy, yyStyle, densityObj) {
        with(densityObj) { yyMeasurer.measure(yy, yyStyle, softWrap = false, maxLines = 1).size.width.toDp().value }
    }
    val rise = easeOutCubic(seg(p, 0f, 0.26f))
    val slide = easeInOutCubic(seg(p, 0.26f, 1f))
    // 版式里「26」左缘在 x=24；居中时它的中心要落在 195 → 左移量 = 195 - 24 - 宽/2
    val centeredTx = 171f - yyWidthDp / 2f
    val yyTx = centeredTx * (1f - slide)
    // 居中位比终态低 18dp（26 的行盒中心 404，屏幕中心 422）；出现时再低 22dp 往上浮
    val yyTy = 18f * (1f - slide) + 22f * (1f - rise)
    val textA = easeOutCubic(seg(p, 0.30f, 0.62f))
    val textB = easeOutCubic(seg(p, 0.36f, 0.68f))
    val textC = easeOutCubic(seg(p, 0.42f, 0.74f))
    val hintP = easeOutCubic(seg(p, 0.62f, 0.95f))

    ArPageRoot {
        Column(modifier = Modifier.at(24f, 250f).width(342.dp)) {
            ArLabel(
                text = tr("Replay", ja = "リプレイ", en = "Replay", hk = "Replay"),
                size = 28f, lineHeight = 34f, weight = 700, color = ArColor.White95, singleLine = true,
                modifier = Modifier.arFadeRise(textA),
            )
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .width(yyWidthDp.dp)
                    .graphicsLayer {
                        translationX = yyTx * density
                        translationY = yyTy * density
                    },
            ) {
                Text(
                    text = yy,
                    style = yyStyle,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                )
            }
            Spacer(Modifier.height(10.dp))
            ArLabel(
                text = tr("回看你的 $year", ja = "$year を振り返る", en = "Look back at $year", hk = "回看你的 $year"),
                size = 24f, lineHeight = 32f, weight = 900, singleLine = true,
                modifier = Modifier.fillMaxWidth().arFadeRise(textB),
            )
            Spacer(Modifier.height(8.dp))
            ArLabel(
                text = tr(
                    "尽管数据残破，不影响我们回忆这一年",
                    ja = "データは欠けていても、この一年の記憶は変わらない",
                    en = "Even if the data is broken, the memories remain",
                    hk = "儘管數據殘破，不影響我們回憶這一年",
                ),
                size = 15f, lineHeight = 22f, weight = 500, color = ArColor.White86,
                modifier = Modifier.fillMaxWidth().arFadeRise(textC),
            )
        }

        // 底部提示区：hint-line + 「向上滑动继续」（无箭头），随入场最后浮现
        Column(modifier = Modifier.at(26f, 704f).width(342.dp).arFadeRise(hintP, riseDp = 10f)) {
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(Color.White.copy(alpha = 0.70f)),
            )
            Spacer(Modifier.height(10.dp))
            ArLabel(
                text = tr("向上滑动继续", ja = "上へスワイプで続ける", en = "Swipe up to continue", hk = "向上滑動繼續"),
                size = 15f, lineHeight = 22f, weight = 700, color = Color.White.copy(alpha = 0.94f), singleLine = true,
            )
        }
    }
}

/** 入场分段归一化：把总进度 [p] 在 [from]..[to] 区间映射为 0..1。 */
private fun seg(p: Float, from: Float, to: Float): Float =
    ((p - from) / (to - from)).coerceIn(0f, 1f)

private fun easeOutCubic(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return 1f - (1f - c) * (1f - c) * (1f - c)
}

/** 比 cubic 更柔：前段快、尾段极缓，适合「轻轻落定」的文字浮现。 */
private fun easeOutQuint(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    val r = 1f - c
    return 1f - r * r * r * r * r
}

/** 指数式淡出：起手极快、几乎无回弹感，用于声波 / 透明度这类「呼吸」量。 */
private fun easeOutExpo(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return if (c >= 1f) 1f else 1f - Math.pow(2.0, -10.0 * c).toFloat()
}

private fun easeInOutCubic(t: Float): Float {
    val c = t.coerceIn(0f, 1f)
    return if (c < 0.5f) 4f * c * c * c else 1f - (-2f * c + 2f) * (-2f * c + 2f) * (-2f * c + 2f) / 2f
}

/** 回弹缓出（0→1 略过冲后回落），用于图标「放大出现」。 */
private fun easeOutBack(t: Float, overshoot: Float = 1.0f): Float {
    val c = t.coerceIn(0f, 1f)
    val c3 = c - 1f
    return 1f + (overshoot + 1f) * c3 * c3 * c3 + overshoot * c3 * c3
}

// ────────────────────────────────────────────────────────────────────────────
// 02 总量
// ────────────────────────────────────────────────────────────────────────────

@Composable
private fun TotalsPage(c: AnnualContent) {
    val s = c.summary
    if (s.isEmptyYear) {
        ArEmptyStatePage(
            line1 = tr("这一年，", ja = "この一年、", en = "This year,", hk = "這一年，"),
            line2 = tr("你还没有听过歌", ja = "まだ曲を聴いていない", en = "you haven't listened yet", hk = "你還沒有聽過歌"),
            hint = arEmptyHint(),
        )
        return
    }
    val totalHours = (s.totalMs / 3_600_000L).toLong()
    val together = remember(c.firstMeetDate, s.year) { AnnualReview.daysTogether(c.firstMeetDate, s.year) }
    val startDate = c.firstMeetDate ?: run {
        val ts = s.firstTs
        if (ts > 0L) runCatching { Instant.ofEpochMilli(ts).atZone(ZoneId.systemDefault()).toLocalDate() }.getOrNull() else null
    }
    val sinceTxt = startDate?.let {
        val d = "%d.%02d.%02d".format(it.year, it.monthValue, it.dayOfMonth)
        tr("自 $d 起", ja = "$d から", en = "Since $d", hk = "自 $d 起")
    } ?: tr("自相遇那天起", ja = "出会った日から", en = "Since we met", hk = "自相遇那天起")
    val unitHour = tr("小时", ja = "時間", en = "h", hk = "小時")
    val unitPlay = tr("次", ja = "回", en = "plays", hk = "次")
    val unitDay = tr("天", ja = "日", en = "days", hk = "天")
    val labels = listOf(
        tr("总聆听时长", ja = "総再生時間", en = "Total listening", hk = "總聆聽時長"),
        tr("总播放次数", ja = "総再生回数", en = "Total plays", hk = "總播放次數"),
        tr("总播放日", ja = "再生した日数", en = "Days played", hk = "總播放日"),
    )
    val values = longArrayOf(totalHours, s.totalPlays.toLong(), s.activeDays.toLong())
    val units = listOf(unitHour, unitPlay, unitDay)

    // 入场：先居中放大出现时长 icon（秒表指针转满一圈），再缩小淡出，随后数据内容浮现计数。
    // 1080ms 时间轴：0~200ms 放大出现、150~790ms 指针转一圈、810~1040ms 缩小淡出；
    // 内容 1020ms 起淡入上浮，数字 1080ms 起从 0 计数（700ms）。
    val intro = arEnterProgress(durationMs = 1080f, easing = { f -> f })
    val contentReveal = arEnterProgress(delayMs = 1020f, durationMs = 380f, easing = { f -> f })

    ArPageRoot {
        Column(
            modifier = Modifier
                .at(24f, 124f)
                .width(342.dp)
                .arFadeRiseBy(contentReveal, 0f, 1f, riseDp = 10f),
        ) {
            ArTitlePair(
                tr("这一年，", ja = "この一年、", en = "This year,", hk = "這一年，"),
                tr("你一共听了", ja = "合計で聴いたのは", en = "you listened to", hk = "你一共聽了"),
            )
            Spacer(Modifier.height(26.dp))

            // 1,286 / 首歌（数字定宽到终值，单位紧随其后）
            Row(verticalAlignment = Alignment.Bottom) {
                ArNumber(
                    target = s.distinctSongs.toLong(), size = 94f, lineHeight = 100f, weight = 900,
                    groupedFormat = true, delayMs = 1080f,
                )
                Spacer(Modifier.width(8.dp))
                ArLabel(
                    text = tr("首歌", ja = "曲", en = "songs", hk = "首歌"),
                    size = 15f, lineHeight = 22f, weight = 500, color = ArColor.White84, singleLine = true,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            Spacer(Modifier.height(18.dp))

            // 342 / 位歌手
            Row(verticalAlignment = Alignment.Bottom) {
                ArNumber(
                    target = s.distinctArtists.toLong(), size = 64f, lineHeight = 70f, weight = 900,
                    groupedFormat = false, delayMs = 1080f,
                )
                Spacer(Modifier.width(8.dp))
                ArLabel(
                    text = tr("位歌手", ja = "組のアーティスト", en = "artists", hk = "位歌手"),
                    size = 16f, lineHeight = 24f, weight = 500, color = ArColor.White86, singleLine = true,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Spacer(Modifier.height(18.dp))

            // 三块 tile
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (i in 0 until 3) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .arCardBg(18f, ArColor.Card)
                            .padding(horizontal = 10.dp, vertical = 11.dp),
                    ) {
                        ArNumber(
                            target = values[i], size = 27f, lineHeight = 32f, weight = 900,
                            groupedFormat = true, delayMs = 1080f,
                        )
                        Spacer(Modifier.height(2.dp))
                        ArLabel(units[i], 12f, 16f, 700, ArColor.White92, singleLine = true)
                        Spacer(Modifier.height(2.dp))
                        ArLabel(labels[i], 11f, 15f, 500, ArColor.White60, singleLine = true, ellipsis = true)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))

            // 底部 banner：42 天 / 1018 天
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .arCardBg(20f, ArColor.CardSoft)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        ArNumber(
                            target = s.longestStreak.toLong(), size = 28f, lineHeight = 34f, weight = 900,
                            groupedFormat = false, delayMs = 1080f,
                        )
                        Spacer(Modifier.width(4.dp))
                        ArLabel(
                            text = tr("天", ja = "日", en = "days", hk = "天"),
                            size = 15f, lineHeight = 22f, weight = 700, color = ArColor.White86, singleLine = true,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    ArLabel(
                        text = tr("最长连续收听", ja = "最長連続再生", en = "Longest streak", hk = "最長連續收聽"),
                        size = 12.5f, lineHeight = 18f, weight = 500, color = ArColor.White68, singleLine = true, ellipsis = true,
                    )
                }
                Box(Modifier.width(1.dp).height(48.dp).background(ArColor.Divider))
                Column(modifier = Modifier.weight(1f).padding(start = 16.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        ArNumber(
                            target = (together ?: 0).toLong(), size = 28f, lineHeight = 34f, weight = 900,
                            groupedFormat = false, delayMs = 1080f,
                        )
                        Spacer(Modifier.width(4.dp))
                        ArLabel(
                            text = tr("天", ja = "日", en = "days", hk = "天"),
                            size = 15f, lineHeight = 22f, weight = 700, color = ArColor.White86, singleLine = true,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    ArLabel(
                        text = sinceTxt, size = 12.5f, lineHeight = 18f, weight = 500, color = ArColor.White68,
                        singleLine = true, ellipsis = true,
                    )
                }
            }
        }

        // 居中时长 icon（120dp，中心落在画布 195,422）
        TotalsIntroIcon(progress = intro, modifier = Modifier.at(135f, 362f))
    }
}

/**
 * 总量页的开场「时长 icon」：秒表造型（表环 + 表冠 + 中心指针）。
 * 进度时间轴 1080ms：0~200ms 放大出现（带轻回弹）、150~790ms 指针从 12 点顺时针转满一圈
 * （表环暖色弧同步扫完）、810~1040ms 缩小淡出。全部由 [progress] 在绘制/图层里读取，不触发重组。
 */
@Composable
private fun TotalsIntroIcon(progress: State<Float>, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(120.dp)
            .graphicsLayer {
                val u = progress.value
                val ap = easeOutBack(seg(u, 0f, 0.20f), 0.9f)
                val ep = easeInOutCubic(seg(u, 0.75f, 0.96f))
                val aIn = easeOutCubic(seg(u, 0f, 0.13f))
                alpha = aIn * (1f - ep)
                val sc = (0.55f + 0.45f * ap) * (1f - 0.34f * ep)
                scaleX = sc
                scaleY = sc
                transformOrigin = TransformOrigin(0.5f, 0.5f)
            }
            .drawBehind {
                val u = progress.value
                if (u <= 0f || u >= 1f) return@drawBehind
                val hp = easeInOutCubic(seg(u, 0.14f, 0.73f))
                val d = size.minDimension
                val cx = size.width / 2f
                val cy = size.height * 0.55f
                val r = d * 0.355f
                val ringStroke = 6.dp.toPx()
                val capStroke = 6.dp.toPx()
                val handStroke = 5.5.dp.toPx()
                // 表环轨道
                drawCircle(
                    color = Color.White.copy(alpha = 0.22f),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(ringStroke),
                )
                // 满一圈的弧随指针扫满（白色，不用主题强调色）
                if (hp > 0f) {
                    drawArc(
                        color = Color.White,
                        startAngle = -90f,
                        sweepAngle = 360f * hp,
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(ringStroke, cap = StrokeCap.Round),
                    )
                }
                // 表冠：竖杆 + 顶横杆
                val crownTop = cy - r - 11.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.86f),
                    start = Offset(cx, cy - r - 2.dp.toPx()),
                    end = Offset(cx, crownTop),
                    strokeWidth = capStroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.86f),
                    start = Offset(cx - 10.dp.toPx(), crownTop),
                    end = Offset(cx + 10.dp.toPx(), crownTop),
                    strokeWidth = capStroke,
                    cap = StrokeCap.Round,
                )
                // 指针：12 点方向起顺时针转满一圈
                val angle = Math.toRadians((-90f + 360f * hp).toDouble())
                val tip = Offset(
                    cx + kotlin.math.cos(angle).toFloat() * r * 0.60f,
                    cy + kotlin.math.sin(angle).toFloat() * r * 0.60f,
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.96f),
                    start = Offset(cx, cy),
                    end = tip,
                    strokeWidth = handStroke,
                    cap = StrokeCap.Round,
                )
                drawCircle(color = Color.White, radius = 5.dp.toPx(), center = Offset(cx, cy))
            },
    )
}

// ────────────────────────────────────────────────────────────────────────────
// 03 年度歌曲
// ────────────────────────────────────────────────────────────────────────────

/** 按到达进度区间 [from]..[to] 淡入并自下而上浮 [riseDp]（只刷渲染层，不触发重组）。 */
private fun Modifier.arFadeRiseBy(
    progress: State<Float>,
    from: Float,
    to: Float,
    riseDp: Float = 12f,
): Modifier = this.graphicsLayer {
    val a = easeOutCubic(seg(progress.value, from, to))
    alpha = a
    translationY = (1f - a) * riseDp * density
}

// 年度单曲 · 曲库照片墙网格参数（设计稿 390×844 坐标，墙比画布大出一圈，
// 四边留够滑动余量，翻寻时不会露边）
private const val WALL_COLS = 5
private const val WALL_ROWS = 14
private const val WALL_TILE = 120f
/** 预取上限：墙上实际只显示 70 格，多取一点余量（目标格替换成年度单曲封面后仍够铺）。 */
private const val WALL_PREFETCH_MAX = 90
private const val WALL_GAP = 8f
private const val WALL_X = 0f
private const val WALL_Y = 0f
private const val WALL_STEP = WALL_TILE + WALL_GAP
/** 年度单曲落在墙上的格子（第 10 行第 3 列：初始在屏幕下方视野外，翻寻两次后才找到）。 */
private const val WALL_TARGET_TILE = 9 * WALL_COLS + 2
/** 墙的实时偏移（px→dp）：0 = 墙左上贴画布左上；负值 = 墙被往左上带。 */
private const val WALL_OFF_START_X = 0f
private const val WALL_OFF_START_Y = 0f
/** 第一次翻寻：向左上扫。 */
private const val WALL_OFF_SCAN1_X = -242f
private const val WALL_OFF_SCAN1_Y = -240f
/** 第二次翻寻：折回右侧微上。 */
private const val WALL_OFF_SCAN2_X = -10f
private const val WALL_OFF_SCAN2_Y = -282f
/** 第三次找到：目标格停在画布中心 (195,403)。 */
private const val WALL_OFF_FOUND_X = -121f
private const val WALL_OFF_FOUND_Y = -809f
/** 年度单曲终态封面卡：左上 (24,232)、边长 342，中心 (195,403)。 */
private const val COVER_CARD_X = 24f
private const val COVER_CARD_Y = 232f
private const val COVER_CARD_SIZE = 342f
/**
 * 年度单曲入场 3600ms 时间轴（2026-12-18 用户：放大衔接要连贯并延长 0.4s）。
 * - 0~2400ms（0 → 0.667）：三次翻寻，速度/停顿与原先一致（每次 720ms 上下，停 72ms）；
 * - 2400~3438ms（0.667 → 0.955）：封面卡原地放大（约 1038ms，原先仅 544ms）；
 * - 2664~3474ms（0.74 → 0.965）：其余封面 easeInOut 渐隐（原先前半程 easeOut 几乎瞬间消失，
 *   放大还没起步背景就空了，是「不连贯」的主因）；
 * - 2844ms 起文案浮现，2720ms 起播放次数从 0 计数（720ms）。
 */
private const val TS_SCAN1_END = 0.20f
private const val TS_SCAN2_START = 0.22f
private const val TS_SCAN2_END = 0.42f
private const val TS_SCAN3_START = 0.44f
private const val TS_FOUND = 0.667f
private const val TS_FADE_START = 0.74f
private const val TS_FADE_END = 0.965f
private const val TS_ZOOM_START = TS_FOUND
private const val TS_ZOOM_END = 0.955f
/** 墙格圆角与终态封面卡圆角（dp）。 */
private const val TS_TILE_RADIUS = 10f
private const val TS_CARD_RADIUS = 26f

/**
 * 曲库照片墙：5×14 张大封面铺满整页，整面墙按到达进度做三次翻寻：
 * 左上滑 → 折回右侧 → 上滑到中心找到年度单曲；随后原地放大成封面卡并淡出其余封面。
 * 移动/淡出全在 graphicsLayer 里读进度，不触发 70 张封面的重组。
 */
@Composable
private fun TopSongWall(
    covers: List<String>,
    topCover: String,
    progress: State<Float>,
) {
    Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progress.value
                    val a = easeInOutCubic(seg(p, 0f, TS_SCAN1_END))
                    val b = easeInOutCubic(seg(p, TS_SCAN2_START, TS_SCAN2_END))
                    val c = easeInOutCubic(seg(p, TS_SCAN3_START, TS_FOUND))
                    val tx = WALL_OFF_START_X + (WALL_OFF_SCAN1_X - WALL_OFF_START_X) * a +
                        (WALL_OFF_SCAN2_X - WALL_OFF_SCAN1_X) * b +
                        (WALL_OFF_FOUND_X - WALL_OFF_SCAN2_X) * c
                    val ty = WALL_OFF_START_Y + (WALL_OFF_SCAN1_Y - WALL_OFF_START_Y) * a +
                        (WALL_OFF_SCAN2_Y - WALL_OFF_SCAN1_Y) * b +
                        (WALL_OFF_FOUND_Y - WALL_OFF_SCAN2_Y) * c
                    translationX = tx * density
                    translationY = ty * density
                    alpha = 1f - easeInOutCubic(seg(p, TS_FADE_START, TS_FADE_END))
                },
        ) {
            for (r in 0 until WALL_ROWS) {
                for (c in 0 until WALL_COLS) {
                    val idx = r * WALL_COLS + c
                    val url = if (idx == WALL_TARGET_TILE) {
                        topCover
                    } else if (covers.isNotEmpty()) {
                        covers[idx % covers.size]
                    } else ""
                    Box(
                        modifier = Modifier
                            .offset(
                                (WALL_X + c * WALL_STEP).dp,
                                (WALL_Y + r * WALL_STEP).dp,
                            )
                            .size(WALL_TILE.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.08f)),
                    ) {
                        if (url.isNotBlank()) {
                            ArCoverImage(url = url, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}

/**
 * 年度单曲（2026-12-17 用户）：入场先铺满曲库封面的照片墙，墙先左上滑再右下滑，
 * 把年度单曲那一格送到中心「找到」；随后它放大成 342 的终态封面卡，其余封面淡去，
 * 文案与数字再浮现。
 */
@Composable
private fun TopSongPage(c: AnnualContent) {
    val s = c.summary
    if (s.isEmptyYear) {
        ArEmptyStatePage(
            line1 = tr("今年，", ja = "今年、", en = "This year,", hk = "今年，"),
            line2 = tr("还没有属于你的年度单曲", ja = "まだ今年の一曲がない", en = "no song of the year yet", hk = "還沒有屬於你的年度單曲"),
            hint = arEmptyHint(),
        )
        return
    }
    val top = s.topSong ?: AnnualReview.Favorite(
        name = tr("今年还没有年度歌曲", ja = "今年の一曲はまだありません", en = "No top song yet", hk = "今年還沒有年度歌曲"),
    )
    val cover = top.cover
    val playCount = top.playCount.toLong()
    val minText = if (top.msListened > 0L) formatHourMin(top.msListened) else ""
    val wallCovers = remember(c.libraryCovers, cover) {
        val base = c.libraryCovers.filter { it.isNotBlank() }.distinct()
        // 固定种子打乱：曲库封面数恰为列数整数倍时，顺序取模会让同一列全是同一张图。
        (if (base.isNotEmpty()) base else listOf(cover).filter { it.isNotBlank() })
            .shuffled(Random(base.size * 31 + base.hashCode()))
    }
    // 总时长 3600ms（在原 3200ms 上延长 0.4s）：0~2400ms 三次翻寻找到年度单曲，
    // 2400ms 起封面卡用约 1s 从墙格原地放大；圆角 10→26dp、卡片从墙格同图淡入、
    // 其余封面在放大起步后再缓缓淡去，使「墙格 → 放大 → 完整卡片」连贯不断层。
    val progress = arEnterProgress(durationMs = 3600f, easing = { f -> f })
    val tileScale = WALL_TILE / COVER_CARD_SIZE

    ArPageRoot {
        TopSongWall(covers = wallCovers, topCover = cover, progress = progress)

        // 年度单曲封面卡（终态左上 24,232 / 342×342，中心 195,403）：
        // 找到前隐藏；找到时以墙格大小/圆角贴在中心（与墙格逐像素重合），随后原地放大。
        Box(
            modifier = Modifier
                .at(COVER_CARD_X, COVER_CARD_Y)
                .size(COVER_CARD_SIZE.dp)
                .graphicsLayer {
                    val p = progress.value
                    if (p < TS_ZOOM_START) {
                        alpha = 0f
                        clip = false
                        return@graphicsLayer
                    }
                    val z = easeInOutCubic(seg(p, TS_ZOOM_START, TS_ZOOM_END))
                    val sc = tileScale + (1f - tileScale) * z
                    scaleX = sc
                    scaleY = sc
                    // 渲染后的视觉圆角从墙格 10dp 连续过渡到卡片 26dp（层内用 localRadius 抵消缩放）
                    val visualRadius = TS_TILE_RADIUS + (TS_CARD_RADIUS - TS_TILE_RADIUS) * z
                    shape = RoundedCornerShape((visualRadius / sc).dp)
                    clip = true
                    // 起点与墙格同图叠合，极短淡入消除接缝
                    alpha = easeOutCubic(seg(p, TS_ZOOM_START, TS_ZOOM_START + 0.035f))
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                }
                .background(Color.White.copy(alpha = 0.10f)),
        ) {
            if (cover.isNotBlank()) {
                ArCoverImage(url = cover, modifier = Modifier.fillMaxSize())
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(R.drawable.annual_hdr_icon),
                        contentDescription = null,
                        modifier = Modifier.size(84.dp).clip(RoundedCornerShape(18.dp)),
                    )
                }
            }
        }

        Column(modifier = Modifier.at(24f, 124f).width(342.dp)) {
            Column(modifier = Modifier.fillMaxWidth().arFadeRiseBy(progress, 0.79f, 0.925f)) {
                ArTitlePair(
                    tr("今年，", ja = "今年、", en = "This year,", hk = "今年，"),
                    tr("你听得最多的是", ja = "一番聴いたのは", en = "your most played is", hk = "你聽得最多的是"),
                )
            }
            Spacer(Modifier.height(20.dp))
            // 占位：给绝对定位的封面卡留出版式高度
            Spacer(Modifier.height(COVER_CARD_SIZE.dp))
            Spacer(Modifier.height(20.dp))

            // 歌名
            ArLabel(
                text = top.name, size = 20f, lineHeight = 28f, weight = 700, color = ArColor.White95,
                modifier = Modifier.fillMaxWidth().arFadeRiseBy(progress, 0.80f, 0.94f),
            )
            Spacer(Modifier.height(10.dp))

            // 401 次播放（「次播放」跟在数字后面）
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.arFadeRiseBy(progress, 0.82f, 0.955f),
            ) {
                ArNumber(
                    target = playCount, size = 64f, lineHeight = 70f, weight = 900,
                    groupedFormat = false,
                    delayMs = 2720f,
                    durationMs = 720f,
                )
                Spacer(Modifier.width(8.dp))
                ArLabel(
                    text = tr("次播放", ja = "回再生", en = "plays", hk = "次播放"),
                    size = 17f, lineHeight = 24f, weight = 500, color = ArColor.White86, singleLine = true,
                    modifier = Modifier.padding(bottom = 9.dp),
                )
            }
            if (minText.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                // 23 小时 12 分
                ArLabel(
                    text = minText, size = 22f, lineHeight = 28f, weight = 900, color = ArColor.White80,
                    singleLine = true,
                    modifier = Modifier.arFadeRiseBy(progress, 0.83f, 0.965f),
                )
            }
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────
// 04 年度艺人
// ────────────────────────────────────────────────────────────────────────────

// 年度艺人头像轮盘：五张 Hanser 头像（用户 2026-12-18 提供）。
// 进入该页先在页面正中铺满整宽的横向轨道上循环滚动，减速停到随机一张；
// 该头像再从轨道中心飞到居中的 136 圆形成品位，之后文字数据才浮现。
private val HANSER_AVATARS = intArrayOf(
    R.drawable.hanser_avatar_1,
    R.drawable.hanser_avatar_2,
    R.drawable.hanser_avatar_3,
    R.drawable.hanser_avatar_4,
    R.drawable.hanser_avatar_5,
)
private const val ARTIST_AVATAR_SIZE = 136f
/** 轨道滚动头像尺寸与间距（铺满 390 宽，约同时可见 3 张） */
private const val ARTIST_TRACK_ITEM = 104f
private const val ARTIST_TRACK_GAP = 18f
private const val ARTIST_TRACK_STEP = ARTIST_TRACK_ITEM + ARTIST_TRACK_GAP
/** 目标头像在轨道序列里的下标：前面 2 整轮（10 项）之后 */
private const val ARTIST_TRACK_INDEX = 10
/** 目标之后再补 3 项，保证落定时轨道铺满整宽 */
private const val ARTIST_TRACK_COUNT = 14
private const val ARTIST_TRACK_BAND_H = 160f
/** 轮盘终点滚动距离（dp）：目标头像中心正好停在页面水平中线 x=195 */
private const val ARTIST_TRACK_SCROLL =
    ARTIST_TRACK_STEP * ARTIST_TRACK_INDEX + ARTIST_TRACK_ITEM / 2f - 195f
private const val ARTIST_REEL_MS = 1200f
private const val ARTIST_FLY_DELAY = ARTIST_REEL_MS
private const val ARTIST_FLY_MS = 360f
// 2026-12-18 用户「年度艺人页的头像有概率和上面的文案重合」：原先文字 1520ms 起浮现，
// 而轨道要到 fly 进度 0.5（≈1380ms）才开始淡出、1700ms 才完全消失 —— 1520~1700ms 这段
// 歌手名已浮现而轨道还在，两者在纵向（轨道带 342~502 vs 歌手名 378~462）交叠。
// 文字改为等轨道完全淡出后再起（1700ms + 40ms 余量）。
private const val ARTIST_TEXT_DELAY = 1760f
private const val ARTIST_TEXT_MS = 440f

@Composable
private fun TopArtistPage(c: AnnualContent) {
    val s = c.summary
    if (s.isEmptyYear) {
        ArEmptyStatePage(
            line1 = tr("今年，", ja = "今年、", en = "This year,", hk = "今年，"),
            line2 = tr("还没有属于你的年度艺人", ja = "まだ今年のアーティストがいない", en = "no artist of the year yet", hk = "還沒有屬於你的年度藝人"),
            hint = arEmptyHint(),
        )
        return
    }
    val top = s.topArtists.firstOrNull()
    val name = top?.name?.takeIf { it.isNotBlank() }
        ?: tr("今年还没有年度艺人", ja = "今年のアーティストはまだ", en = "No top artist yet", hk = "今年還沒有年度藝人")
    val plays = (top?.playCount ?: 0).toLong()
    val mins = top?.msListened ?: 0L
    val sub = buildString {
        append(tr("次播放", ja = "回再生", en = "plays", hk = "次播放"))
        if (mins > 0L) {
            append(tr(",", ja = "、", en = ", ", hk = ","))
            append(formatHourMin(mins))
        }
    }
    val runners = s.topArtists.drop(1).take(4)
    val smallLine = tr(
        "毛怪助手里听歌，能是别人就怪了",
        ja = "MGアシスタントの中で聴くのは、他の人のはずがない",
        en = "Listening inside MG Assistant — who else could it be?",
        hk = "毛怪助手里聽歌，能是別人就怪了",
    )
    val densityPx = LocalDensity.current.density
    val painters = listOf(
        painterResource(HANSER_AVATARS[0]),
        painterResource(HANSER_AVATARS[1]),
        painterResource(HANSER_AVATARS[2]),
        painterResource(HANSER_AVATARS[3]),
        painterResource(HANSER_AVATARS[4]),
    )

    // 每次到达重新随机一张作为最终头像（页面被释放后重进也会重摇）
    val arrival = LocalArArrival.current
    val gen = arrival?.generation ?: 0
    val pickedIdx = remember(gen) { Random.nextInt(HANSER_AVATARS.size) }
    val pickedPainter = painters[pickedIdx]
    // 成品位（居中 136 正圆）在页面里的纵向中心；随标题行数自适应，布局后测量
    var heroCenterY by remember { mutableStateOf(298f) }

    val reel = arEnterProgress(durationMs = ARTIST_REEL_MS, easing = { easeOutCubic(it) })
    val fly = arEnterProgress(
        delayMs = ARTIST_FLY_DELAY,
        durationMs = ARTIST_FLY_MS,
        easing = { easeInOutCubic(it) },
    )
    val contentReveal = arEnterProgress(
        delayMs = ARTIST_TEXT_DELAY,
        durationMs = ARTIST_TEXT_MS,
        easing = { easeOutCubic(it) },
    )

    ArPageRoot {
        Column(modifier = Modifier.at(24f, 124f).width(342.dp)) {
            Box(modifier = Modifier.arFadeRiseBy(contentReveal, 0f, 1f, riseDp = 10f)) {
                Column {
                    ArTitlePair(
                        tr("今年，", ja = "今年、", en = "This year,", hk = "今年，"),
                        tr("你的年度艺人是", ja = "あなたの今年のアーティストは", en = "your artist of the year is", hk = "你的年度藝人是"),
                    )
                }
            }
            Spacer(Modifier.height(18.dp))

            // 成品位占位：水平居中于页面中线（24 + 342/2 = 195），测量其页面纵坐标供飞行落点使用
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .size(ARTIST_AVATAR_SIZE.dp)
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        val cy = (pos.y + coords.size.height / 2f) / densityPx
                        if (cy > 0f && kotlin.math.abs(cy - heroCenterY) > 0.5f) heroCenterY = cy
                    },
            )
            Spacer(Modifier.height(12.dp))

            Column(modifier = Modifier.arFadeRiseBy(contentReveal, 0f, 1f, riseDp = 14f)) {
                // 歌手名（行高给足，不裁底）
                ArLabel(
                    text = name, size = 64f, lineHeight = 84f, weight = 900,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(2.dp))

                // 426 次播放, 24 小时 40 分 —— 说明紧跟数字
                Row(verticalAlignment = Alignment.Bottom) {
                    ArNumber(
                        target = plays, size = 48f, lineHeight = 56f, weight = 900,
                        groupedFormat = false,
                        delayMs = ARTIST_TEXT_DELAY + 60f,
                    )
                    Spacer(Modifier.width(8.dp))
                    ArLabel(
                        text = sub, size = 16f, lineHeight = 24f, weight = 500, color = ArColor.White86,
                        modifier = Modifier.padding(bottom = 7.dp).weight(1f),
                    )
                }
                Spacer(Modifier.height(6.dp))
                ArLabel(
                    text = smallLine,
                    size = 12.5f, lineHeight = 18f, weight = 500, color = ArColor.White60,
                    singleLine = true, ellipsis = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(16.dp))

                // 2–5 名行（340×50 圆角 16，间距 8）
                if (runners.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .arCardBg(16f, ArColor.CardSoft)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        ArLabel(
                            text = tr("今年还没有更多上榜歌手", ja = "ほかにはまだランクインしていません", en = "No more ranked artists yet", hk = "今年還沒有更多上榜歌手"),
                            size = 15f, lineHeight = 20f, weight = 500, color = ArColor.White80, singleLine = true, ellipsis = true,
                        )
                    }
                } else {
                    runners.forEachIndexed { i, fav ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .arCardBg(16f, ArColor.CardSoft)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ArLabel(
                                text = "${i + 2}", size = 19f, lineHeight = 26f, weight = 900, color = ArColor.White90,
                                singleLine = true, modifier = Modifier.width(24.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            ArLabel(
                                text = fav.name, size = 17f, lineHeight = 26f, weight = 700, color = Color.White,
                                ellipsis = true, modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ArNumber(
                                    target = fav.playCount.toLong(), size = 14f, lineHeight = 24f, weight = 500,
                                    color = ArColor.White82, groupedFormat = false, align = TextAlign.End,
                                    delayMs = ARTIST_TEXT_DELAY + 120f,
                                )
                                Spacer(Modifier.width(3.dp))
                                ArLabel(
                                    text = tr("次", ja = "回", en = "plays", hk = "次"),
                                    size = 14f, lineHeight = 24f, weight = 500, color = ArColor.White82, singleLine = true,
                                )
                            }
                        }
                        if (i < runners.lastIndex) Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }

        // 全宽滚动轨道：与头像成品位同一纵向中心（heroCenterY），五张头像循环两轮，
        // 减速后随机停在页面水平中线
        Canvas(
            modifier = Modifier
                .at(0f, heroCenterY - ARTIST_TRACK_BAND_H / 2f)
                .size(width = 390.dp, height = ARTIST_TRACK_BAND_H.dp)
                .clipToBounds()
                .graphicsLayer {
                    // 飞出头像时其余轨道淡出
                    alpha = 1f - seg(fly.value, 0f, 0.5f)
                },
        ) {
            val p = reel.value.coerceIn(0f, 1f)
            val itemPx = ARTIST_TRACK_ITEM * density
            val stepPx = ARTIST_TRACK_STEP * density
            val scrollPx = ARTIST_TRACK_SCROLL * p * density
            val top = (size.height - itemPx) / 2f
            // 选中头像飞出的同一刻，轨道里的原位项立即让位（不再留一个头像在下面）
            val flying = fly.value > 0f
            for (i in 0 until ARTIST_TRACK_COUNT) {
                if (flying && i == ARTIST_TRACK_INDEX) continue
                val left = i * stepPx - scrollPx
                if (left > size.width || left + itemPx < 0f) continue
                val painter = if (i == ARTIST_TRACK_INDEX) pickedPainter else painters[i % painters.size]
                val oval = Path().apply {
                    addOval(Rect(left, top, left + itemPx, top + itemPx))
                }
                clipPath(oval) {
                    translate(left = left, top = top) {
                        with(painter) {
                            draw(size = Size(itemPx, itemPx))
                        }
                    }
                }
            }
        }

        // 被选中的头像：从轨道正中（104dp）飞到居中的成品位（136dp，圆形成品）
        // 轨道与成品位现在同心，飞行只是原地放大（translationY 恒为 0），不再有纵向穿越文案的问题。
        Box(
            modifier = Modifier
                .at(195f - ARTIST_AVATAR_SIZE / 2f, heroCenterY - ARTIST_AVATAR_SIZE / 2f)
                .size(ARTIST_AVATAR_SIZE.dp)
                .graphicsLayer {
                    val f = fly.value.coerceIn(0f, 1f)
                    alpha = if (f > 0f) 1f else 0f
                    val startScale = ARTIST_TRACK_ITEM / ARTIST_AVATAR_SIZE
                    val sc = startScale + (1f - startScale) * f
                    scaleX = sc
                    scaleY = sc
                }
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.10f)),
        ) {
            Image(
                painter = pickedPainter,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────
// 05 收听时段
// ────────────────────────────────────────────────────────────────────────────

@Composable
private fun TimePeriodPage(s: AnnualReview.Summary) {
    if (s.isEmptyYear) {
        ArEmptyStatePage(
            line1 = tr("哪个时段，", ja = "どの時間帯に", en = "At what hour", hk = "哪個時段，"),
            line2 = tr("你最爱听歌？", ja = "一番聴いた？", en = "did you listen most?", hk = "你最愛聽歌？"),
            hint = arEmptyHint(),
        )
        return
    }
    val hours = remember(s.hours) { s.hours.takeIf { it.size >= 24 } ?: List(24) { 0L } }
    val (period, ratio) = remember(hours) { AnnualReview.peakPeriod(hours) }
    val nightPct = (ratio * 100f).roundToInt().coerceIn(0, 100).toLong()
    val periodTxt = when (period) {
        AnnualReview.Period.DAWN -> tr("凌晨", ja = "深夜", en = "at dawn", hk = "凌晨")
        AnnualReview.Period.MORNING -> tr("早晨", ja = "朝", en = "in the morning", hk = "早晨")
        AnnualReview.Period.AFTERNOON -> tr("午后", ja = "午後", en = "in the afternoon", hk = "午後")
        AnnualReview.Period.EVENING -> tr("夜晚", ja = "夜", en = "at night", hk = "夜晚")
    }
    val range = when (period) {
        AnnualReview.Period.DAWN -> "00:00 — 05:00"
        AnnualReview.Period.MORNING -> "06:00 — 11:00"
        AnnualReview.Period.AFTERNOON -> "12:00 — 17:00"
        AnnualReview.Period.EVENING -> "18:00 — 23:00"
    }
    // 高亮区间 = 峰值时段对应的 6 个小时
    val hlFrom = when (period) {
        AnnualReview.Period.DAWN -> 0
        AnnualReview.Period.MORNING -> 6
        AnnualReview.Period.AFTERNOON -> 12
        AnnualReview.Period.EVENING -> 18
    }
    // 折线图入场：到达后从左往右揭示（easeOutCubic 先快后慢）；
    // 2026-12-18 用户：先只出曲线图，其余标题/数字/说明等曲线画完再浮现。
    val reveal by arEnterProgress(delayMs = 60f, durationMs = 1200f, easing = { t -> easeOutCubic(t) })
    val contentReveal = arEnterProgress(
        delayMs = 1060f,
        durationMs = 460f,
        easing = { t -> easeOutCubic(t) },
    )

    ArPageRoot {
        Column(modifier = Modifier.at(24f, 124f).width(342.dp)) {
            Box(modifier = Modifier.arFadeRiseBy(contentReveal, 0f, 1f, riseDp = 10f)) {
                ArTitlePair(
                    tr("你最喜欢", ja = "一番聴くのは", en = "Your favorite time", hk = "你最喜歡"),
                    tr("在几点听？", ja = "何時ですか？", en = "to listen is?", hk = "在幾點聽？"),
                )
            }
            Spacer(Modifier.height(22.dp))

            // 40% + 的收听时长 / 发生在夜晚 —— 小字紧跟百分数
            Box(modifier = Modifier.arFadeRiseBy(contentReveal, 0f, 1f, riseDp = 14f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    ArNumber(
                        target = nightPct, size = 100f, lineHeight = 106f, weight = 900,
                        groupedFormat = false,
                        delayMs = 1120f,
                    )
                    ArLabel(
                        text = "%", size = 54f, lineHeight = 106f, weight = 900, singleLine = true,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.padding(bottom = 18.dp)) {
                        ArLabel(
                            text = tr("的收听时长", ja = "の再生時間は", en = "of listening time", hk = "的收聽時長"),
                            size = 16f, lineHeight = 22f, weight = 700, color = ArColor.White90, singleLine = true, ellipsis = true,
                        )
                        Spacer(Modifier.height(4.dp))
                        ArLabel(
                            text = tr("发生在$periodTxt", ja = "$periodTxt に", en = "happened $periodTxt", hk = "發生在$periodTxt"),
                            size = 16f, lineHeight = 22f, weight = 700, color = ArColor.White90, singleLine = true, ellipsis = true,
                        )
                    }
                }
            }
            Spacer(Modifier.height(42.dp))

            // 24 小时平滑折线图：单调三次插值（平滑且不过冲），入场从左往右揭示（先快后慢）
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .drawBehind {
                        val rv = reveal.coerceIn(0f, 1f)
                        if (rv <= 0f) return@drawBehind
                        val u = density
                        val w = size.width
                        val h = 240f * u
                        val padX = 6f * u
                        val topPad = 12f * u
                        val bottom = h - 2f * u
                        val usableH = bottom - topPad
                        val maxHour = (hours.maxOrNull() ?: 0L).coerceAtLeast(1L).toFloat()
                        val stepX = (w - padX * 2f) / 23f
                        fun px(i: Int) = padX + stepX * i
                        fun py(i: Int) = bottom - usableH * (hours[i].toFloat() / maxHour)
                        val pts = List(24) { Offset(px(it), py(it)) }
                        // Fritsch–Carlson 单调切线，控制点放在 1/3 处做三次贝塞尔
                        val n = pts.size
                        val d = FloatArray(n - 1) { i -> (pts[i + 1].y - pts[i].y) / (pts[i + 1].x - pts[i].x) }
                        val m = FloatArray(n)
                        m[0] = d[0]
                        m[n - 1] = d[n - 2]
                        for (i in 1 until n - 1) {
                            m[i] = if (d[i - 1] * d[i] <= 0f) 0f else (d[i - 1] + d[i]) / 2f
                        }
                        for (i in 0 until n - 1) {
                            if (d[i] == 0f) {
                                m[i] = 0f
                                m[i + 1] = 0f
                                continue
                            }
                            val a = m[i] / d[i]
                            val b = m[i + 1] / d[i]
                            val sq = a * a + b * b
                            if (sq > 9f) {
                                val t = 3f / kotlin.math.sqrt(sq)
                                m[i] = t * a * d[i]
                                m[i + 1] = t * b * d[i]
                            }
                        }
                        fun curve(from: Int, to: Int): Path = Path().apply {
                            moveTo(pts[from].x, pts[from].y)
                            for (i in from until to) {
                                val dx = pts[i + 1].x - pts[i].x
                                cubicTo(
                                    pts[i].x + dx / 3f, pts[i].y + m[i] * dx / 3f,
                                    pts[i + 1].x - dx / 3f, pts[i + 1].y - m[i + 1] * dx / 3f,
                                    pts[i + 1].x, pts[i + 1].y,
                                )
                            }
                        }
                        val hlEnd = (hlFrom + 5).coerceAtMost(23)
                        clipRect(right = w * rv) {
                            // 基线
                            drawLine(
                                color = Color.White.copy(alpha = 0.14f),
                                start = Offset(padX, bottom),
                                end = Offset(w - padX, bottom),
                                strokeWidth = 1f * u,
                            )
                            val line = curve(0, 23)
                            val area = Path().apply {
                                addPath(line)
                                lineTo(px(23), bottom)
                                lineTo(px(0), bottom)
                                close()
                            }
                            drawPath(
                                path = area,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.22f),
                                        Color.White.copy(alpha = 0.02f),
                                    ),
                                    startY = topPad,
                                    endY = bottom,
                                ),
                            )
                            drawPath(
                                path = line,
                                color = Color.White.copy(alpha = 0.72f),
                                style = Stroke(width = 2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                            // 峰值时段的那 6 小时段：纯白加粗（不用主题强调色，背景流光随专辑图变化）
                            if (hlEnd > hlFrom) {
                                drawPath(
                                    path = curve(hlFrom, hlEnd),
                                    color = Color.White,
                                    style = Stroke(width = 3f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                            }
                            // 每个整点的小圆点
                            for (i in 0 until 24) {
                                val inHl = i in hlFrom..hlEnd
                                drawCircle(
                                    color = if (inHl) Color.White else Color.White.copy(alpha = 0.55f),
                                    radius = (if (inHl) 2.6f else 1.8f) * u,
                                    center = pts[i],
                                )
                            }
                        }
                    },
            )
            Spacer(Modifier.height(6.dp))
            // 横轴整点刻度
            Box(modifier = Modifier.fillMaxWidth().arFadeRiseBy(contentReveal, 0f, 1f, riseDp = 6f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    listOf("0", "6", "12", "18", "23").forEach { t ->
                        ArLabel(
                            text = t, size = 12.5f, lineHeight = 16f, weight = 500, color = ArColor.White60,
                            singleLine = true,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            Column(modifier = Modifier.arFadeRiseBy(contentReveal, 0f, 1f, riseDp = 10f)) {
                // 最常打开的时刻 + 说明
                ArLabel(
                    text = range, size = 26f, lineHeight = 32f, weight = 900, singleLine = true,
                )
                Spacer(Modifier.height(4.dp))
                ArLabel(
                    text = tr("是你最常打开的时刻", ja = "一番よく開いていた時間帯", en = "is when you opened it most", hk = "是你最常打開的時刻"),
                    size = 15f, lineHeight = 22f, weight = 500, color = ArColor.White86,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────
// 06 单日峰值
// ────────────────────────────────────────────────────────────────────────────

@Composable
private fun PeakDayPage(s: AnnualReview.Summary, dayStartHour: Int) {
    if (s.isEmptyYear) {
        ArEmptyStatePage(
            line1 = tr("哪一天，", ja = "どの日、", en = "Which day", hk = "哪一天，"),
            line2 = tr("你听得最久？", ja = "一番長く聴いた？", en = "did you listen the longest?", hk = "你聽得最久？"),
            hint = arEmptyHint(),
        )
        return
    }
    val peak = remember(s.calendar) { AnnualReview.peakDay(s.calendar) }
    val date = peak?.date ?: LocalDate.of(s.year, 1, 1)
    val hasDay = peak != null
    val peakMs = peak?.msListened ?: 0L
    val weekdayChips = listOf("一", "二", "三", "四", "五", "六", "日")
    val cnWeek = when (date.dayOfWeek.value) {
        1 -> tr("星期一", ja = "月曜日", en = "Monday", hk = "星期一")
        2 -> tr("星期二", ja = "火曜日", en = "Tuesday", hk = "星期二")
        3 -> tr("星期三", ja = "水曜日", en = "Wednesday", hk = "星期三")
        4 -> tr("星期四", ja = "木曜日", en = "Thursday", hk = "星期四")
        5 -> tr("星期五", ja = "金曜日", en = "Friday", hk = "星期五")
        6 -> tr("星期六", ja = "土曜日", en = "Saturday", hk = "星期六")
        else -> tr("星期日", ja = "日曜日", en = "Sunday", hk = "星期日")
    }
    val partWord = when (dayStartHour) {
        in 0..4 -> tr("凌晨", ja = "深夜", en = "early morning", hk = "凌晨")
        in 5..11 -> tr("上午", ja = "午前", en = "morning", hk = "上午")
        in 12..17 -> tr("下午", ja = "午後", en = "afternoon", hk = "下午")
        else -> tr("晚上", ja = "夜", en = "night", hk = "晚上")
    }
    val dateLine = "%d.%02d.%02d · %s · %s".format(date.year, date.monthValue, date.dayOfMonth, cnWeek, partWord)

    // 2026-12-18 用户：先只浮现 1 月的日历 → 横向滚到最常听的那一月（过冲再回弹）
    // → 标记最久的那一天（听歌记录页月视图同款专辑图回弹动画）→ 其余内容再浮现。
    val arrival = LocalArArrival.current
    val gen = arrival?.generation ?: 0
    val cardReveal = remember { Animatable(0f) }
    val scrollIdx = remember { Animatable(0f) }
    val markReveal = remember { Animatable(0f) }
    val dayBounce = remember { Animatable(1f) }
    val numReveal = remember { Animatable(0f) }
    val numState = remember { derivedStateOf { numReveal.value } }
    var marked by remember { mutableStateOf(false) }

    LaunchedEffect(gen) {
        cardReveal.snapTo(0f)
        scrollIdx.snapTo(0f)
        markReveal.snapTo(0f)
        dayBounce.snapTo(1f)
        numReveal.snapTo(0f)
        marked = false
        if (gen <= 0) return@LaunchedEffect
        cardReveal.animateTo(1f, tween(360, easing = { t -> easeOutCubic(t) }))
        delay(180)
        val target = (date.monthValue - 1).toFloat()
        if (target > 0f) {
            // 先滚到目标月并略微过冲，再用低阻尼弹簧回弹到位
            scrollIdx.animateTo(target + 0.16f, tween(600, easing = { t -> easeOutCubic(t) }))
            scrollIdx.animateTo(target, spring(dampingRatio = 0.45f, stiffness = 380f))
        } else {
            scrollIdx.animateTo(-0.10f, tween(220, easing = { t -> easeOutCubic(t) }))
            scrollIdx.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 380f))
        }
        marked = hasDay
        coroutineScope {
            if (hasDay) {
                launch {
                    // 听歌记录页月视图专辑图回弹：缩到 0.85（70ms）再低阻尼弹簧弹回 1
                    dayBounce.animateTo(0.85f, tween(70))
                    dayBounce.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 380f))
                }
            }
            launch { markReveal.animateTo(1f, tween(420, easing = { t -> easeOutCubic(t) })) }
            launch {
                delay(60)
                numReveal.animateTo(1f, tween(ArMotion.COUNT_MS, easing = ArMotion.EaseOutSoft))
            }
        }
    }

    ArPageRoot {
        Column(modifier = Modifier.at(24f, 124f).width(342.dp)) {
            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = easeOutCubic(cardReveal.value.coerceIn(0f, 1f))
                },
            ) {
                ArTitlePair(
                    tr("听得最久的一天，", ja = "一番長く聴いた日は、", en = "Your longest day,", hk = "聽得最久的一天，"),
                    tr("是哪一天？", ja = "どの日ですか？", en = "which day was it?", hk = "是哪一天？"),
                )
            }
            Spacer(Modifier.height(16.dp))

            // 日历卡：外框固定（圆角底 + 内边距），内部横向 12 个月轮播并裁切在卡内
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val a = easeOutCubic(cardReveal.value.coerceIn(0f, 1f))
                        alpha = a
                        translationY = (1f - a) * 14f * density
                    }
                    .arCardBg(26f, ArColor.CardMid)
                    .clipToBounds()
                    .padding(16.dp),
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth().clipToBounds()) {
                    val pageW = maxWidth
                    Row(
                        modifier = Modifier
                            .wrapContentWidth(Alignment.Start, unbounded = true)
                            .width(pageW * 12)
                            .graphicsLayer {
                                translationX = -scrollIdx.value * pageW.toPx()
                            },
                    ) {
                        for (m in 1..12) {
                            MonthSheet(
                                year = date.year,
                                month = m,
                                width = pageW,
                                weekdayChips = weekdayChips,
                                peakDay = if (hasDay && m == date.monthValue) date.dayOfMonth else null,
                                marked = marked && hasDay && m == date.monthValue,
                                bounce = dayBounce,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))

            Box(
                modifier = Modifier.graphicsLayer {
                    val a = easeOutCubic(markReveal.value.coerceIn(0f, 1f))
                    alpha = a
                    translationY = (1f - a) * 12f * density
                },
            ) {
                Column {
                    // 6 小时 24 分（2026-12-17 用户：小时 / 分的单位字号太大 → 数字 64 保持，单位收小到 24）
                    if (hasDay && peakMs > 0L) {
                        ArDuration(ms = peakMs, progress = numState)
                    } else {
                        ArLabel(
                            text = tr("这一天", ja = "この日", en = "This day", hk = "這一天"),
                            size = 64f, lineHeight = 72f, weight = 900, singleLine = true,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    // 2026.07.18 · 星期六 · 晚上
                    ArLabel(
                        text = dateLine, size = 18f, lineHeight = 26f, weight = 700,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/** 月历单页：月份大数字 + 星期行 + 固定 6 行日期格（行数固定，滚动时卡高不变）。 */
@Composable
private fun MonthSheet(
    year: Int,
    month: Int,
    width: Dp,
    weekdayChips: List<String>,
    peakDay: Int?,
    marked: Boolean,
    bounce: Animatable<Float, AnimationVector1D>,
) {
    val firstCol = ((LocalDate.of(year, month, 1).dayOfWeek.value - 1) + 7) % 7
    val daysInMonth = LocalDate.of(year, month, 1).lengthOfMonth()
    val monthEn = remember(month) {
        LocalDate.of(2024, month, 1).month.getDisplayName(JavaTextStyle.SHORT, Locale.ENGLISH).uppercase(Locale.ENGLISH)
    }
    Column(modifier = Modifier.width(width)) {
        // 月份大数字 + 小月份英文
        Row(verticalAlignment = Alignment.Bottom) {
            ArLabel(
                text = month.toString(), size = 44f, lineHeight = 48f, weight = 900,
                singleLine = true,
            )
            Spacer(Modifier.width(6.dp))
            ArLabel(
                text = monthEn, size = 11f, lineHeight = 16f, weight = 400, color = ArColor.White72,
                singleLine = true, modifier = Modifier.padding(bottom = 7.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        // 星期行
        Row(modifier = Modifier.fillMaxWidth()) {
            weekdayChips.forEach { wd ->
                ArLabel(
                    text = wd, size = 11f, lineHeight = 16f, weight = 700, color = ArColor.White50,
                    align = TextAlign.Center, singleLine = true, modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        // 日期格：固定 6 行，保证横向滚动过程中卡片高度恒定
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0 until 6) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (col in 0 until 7) {
                        val d = r * 7 + col - firstCol + 1
                        if (d !in 1..daysInMonth) {
                            Spacer(Modifier.weight(1f).height(32.dp))
                        } else if (marked && d == peakDay) {
                            // 高亮格：暖色填满 + 回弹缩放（只刷渲染层）
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .graphicsLayer {
                                        scaleX = bounce.value
                                        scaleY = bounce.value
                                    }
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.White),
                                contentAlignment = Alignment.Center,
                            ) {
                                ArLabel(
                                    text = "$d", size = 14f, lineHeight = 18f, weight = 900,
                                    color = ArColor.Ink, singleLine = true,
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(ArColor.CardFaint),
                                contentAlignment = Alignment.Center,
                            ) {
                                ArLabel(
                                    text = "$d", size = 13f, lineHeight = 18f, weight = 500,
                                    color = ArColor.White72, singleLine = true,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────
// 07 四季
// ────────────────────────────────────────────────────────────────────────────

@Composable
private fun SeasonsPage(c: AnnualContent) {
    val s = c.summary
    if (s.isEmptyYear) {
        ArEmptyStatePage(
            line1 = tr("哪一个季节，", ja = "どの季節に", en = "Which season", hk = "哪一個季節，"),
            line2 = tr("你听得最投入？", ja = "一番夢中でしたか？", en = "were you most into?", hk = "你聽得最投入？"),
            hint = arEmptyHint(),
        )
        return
    }
    val shares = remember(s.months) { AnnualReview.seasonShares(s.months.months) }
    val peakIdx = shares.indices.maxByOrNull { shares[it] } ?: 0
    val peakShare = shares.getOrElse(peakIdx) { 0f }.coerceAtLeast(0.0001f)
    val peakPct = (peakShare * 100f).roundToInt()
    val peakSong = s.seasonTopSongs.getOrNull(peakIdx)
    val peakSongLine = remember(peakSong) {
        val artist = peakSong?.subtitle?.takeIf { it.isNotBlank() } ?: peakSong?.name.orEmpty()
        val title = peakSong?.name.orEmpty()
        if (title.isBlank()) "" else "$artist《$title》"
    }
    val seasonTitles = listOf(
        tr("春天", ja = "春", en = "Spring", hk = "春天"),
        tr("夏天", ja = "夏", en = "Summer", hk = "夏天"),
        tr("秋天", ja = "秋", en = "Autumn", hk = "秋天"),
        tr("冬天", ja = "冬", en = "Winter", hk = "冬天"),
    )
    // 入场时间轴（设计稿坐标）：
    //  0–560ms   四张卡在正中叠成一簇放大浮现（bloom）
    //  420–1040ms 卡簇散开：峰值季卡落到中间并放到满尺寸，其余三张按收听比例等比缩小落到两侧
    //  980ms 起  标题 / 说明文字上浮
    val arrival = LocalArArrival.current
    val gen = arrival?.generation ?: 0
    val bloom = remember { Animatable(0f) }
    val spread = remember { Animatable(0f) }
    val text = remember { Animatable(0f) }
    LaunchedEffect(gen) {
        bloom.snapTo(0f); spread.snapTo(0f); text.snapTo(0f)
        if (gen <= 0) return@LaunchedEffect
        coroutineScope {
            launch { bloom.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 380f)) }
            launch {
                delay(420)
                spread.animateTo(1f, tween(620, easing = { t -> easeInOutCubic(t) }))
            }
            launch {
                delay(980)
                text.animateTo(1f, tween(520, easing = { t -> easeOutCubic(t) }))
            }
        }
    }
    val bloomV by remember { derivedStateOf { bloom.value } }
    val spreadV by remember { derivedStateOf { spread.value } }
    val textV by remember { derivedStateOf { text.value } }

    ArPageRoot {
        // 标题（左对齐 124 起）：卡簇散开后再上浮
        Column(
            modifier = Modifier
                .at(24f, 124f)
                .width(342.dp)
                .graphicsLayer {
                    alpha = textV
                    translationY = (1f - textV) * 14f * density
                },
        ) {
            ArTitlePair(
                tr("哪一个季节，", ja = "どの季節に", en = "Which season", hk = "哪一個季節，"),
                tr("你听得最投入？", ja = "一番夢中でしたか？", en = "were you most into?", hk = "你聽得最投入？"),
            )
        }

        // 四季卡：峰值季在中间满尺寸，其余三张按收听比例等比缩小分列两侧
        Box(
            modifier = Modifier
                .at(24f, 236f)
                .width(342.dp)
                .height(330.dp),
        ) {
            // 布局槽位（设计稿 dp）：中 / 左 / 右 / 再左（四张并列：春 夏 秋 冬 按季节顺序，峰值居中）
            // 最终水平位置：以 171 为中轴，其它卡按自身宽度与间距向两侧排
            val order = remember(peakIdx) {
                // 其余三季保持春夏秋冬顺序，峰值居中；左侧最多 2 张，右侧 1 张
                val others = (0 until 4).filter { it != peakIdx }
                listOf(others.getOrNull(0), others.getOrNull(1), peakIdx, others.getOrNull(2), others.getOrNull(3))
            }
            // 每张卡终态宽度 = 满尺寸 × (该季占比 / 峰值占比)，最低 0.46 倍避免过小
            val fullW = 150f
            val ratios = remember(shares, peakIdx) {
                shares.mapIndexed { i, sh -> (sh / peakShare).coerceIn(0.46f, 1f) }
            }
            // 终态 X（相对 342 宽容器）：按顺序排开，间距 8，整体居中。
            // 四张卡视觉总宽超过 342 时先压间距，仍超则全部等比缩小（fitK < 1），保证最左最右完整显示在手机宽度内。
            val fit = remember(order, ratios) {
                val count = order.count { it != null }.coerceAtLeast(1)
                var widths = order.map { idx -> if (idx == null) 0f else fullW * ratios[idx] }
                var gap = 8f
                var total = widths.sum() + gap * (count - 1)
                var k = 1f
                if (total > 342f) {
                    gap = ((342f - widths.sum()) / (count - 1)).coerceAtLeast(0f)
                    total = widths.sum() + gap * (count - 1)
                    if (total > 342f) {
                        k = 342f / total
                        widths = widths.map { it * k }
                        total = 342f
                    }
                }
                var x = (342f - total) / 2f
                val out = FloatArray(4)
                order.forEachIndexed { slot, idx ->
                    if (idx != null) {
                        out[idx] = x
                        x += widths[slot] + gap
                    }
                }
                out to k
            }
            val slotX = fit.first
            val fitK = fit.second
            // 散开前：所有卡叠在容器中轴（171）附近，带一点随机的小角度，像一摞卡被拿在手里
            val stackAngles = floatArrayOf(-9f, 6f, -4f, 11f)
            for (i in 0 until 4) {
                val ratio = ratios[i]
                // 缩放终态 = 占比比例 × 适配系数；视觉宽度据此计算
                val endScale = ratio * fitK
                val w = fullW * endScale
                val isPeak = i == peakIdx
                // z 序：峰值最上
                val z = if (isPeak) 4f else (if (i < peakIdx) 1f + i * 0.1f else 2f + i * 0.1f)
                val b = bloomV.coerceIn(0f, 1f)
                val sp = spreadV.coerceIn(0f, 1f)
                // 入场：先在中轴放大浮现（0.62→1），散开时再插值到各自终态
                val startScale = 0.62f + 0.38f * easeOutCubic(b)
                val startAlpha = easeOutCubic(seg(b, 0f, 0.7f))
                val sc = startScale * (1f - sp) + endScale * sp
                // 垂直位置：graphicsLayer 缩放围绕盒子中心，所以要让「缩放后的底边」对齐同一基准线，
                // 盒子顶边须为 base - fullH/2 × (1 + sc)。散开前叠簇居中（基准 = 容器中轴），
                // 散开后基准 = 容器底边，四张卡底部齐平（2026-12-18 用户「展开后四张卡片的底部高度一样」）。
                val fullH = fullW + SEASON_INFO_H
                val stackBase = 330f / 2f + fullH / 2f
                val endBase = 330f
                val base = stackBase * (1f - sp) + endBase * sp
                val top = base - fullH / 2f * (1f + sc)
                // 散开后：卡落到按缩放后视觉宽度排好的位置（slotX 已保证最外侧不超出屏幕）
                val tx = (slotX[i] + w / 2f - 171f) * sp
                Box(
                    modifier = Modifier
                        .zIndex(z)
                        .align(Alignment.TopStart)
                        .offset(x = (171f - fullW / 2f).dp, y = top.dp)
                        .size(width = fullW.dp, height = fullH.dp)
                        // 缩放终态是 ratio（< 1 时卡面整体缩小），布局位置已按缩放后的视觉宽度计算
                        .graphicsLayer {
                            alpha = startAlpha
                            scaleX = sc
                            scaleY = sc
                            translationX = tx * density
                            rotationZ = stackAngles[i] * (1f - sp)
                            transformOrigin = TransformOrigin(0.5f, 0.5f)
                        },
                ) {
                    ArSeasonCard(
                        title = "${(shares.getOrElse(i) { 0f } * 100f).roundToInt()}%",
                        subtitle = s.seasonTopSongs.getOrNull(i)?.subtitle?.takeIf { it.isNotBlank() }
                            ?: s.seasonTopSongs.getOrNull(i)?.name
                            ?: tr("暂无记录", ja = "記録なし", en = "No records", hk = "暫無記錄"),
                        cover = s.seasonTopSongs.getOrNull(i)?.cover.orEmpty(),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // 文案：峰值季节名 + 时长 + 最爱歌曲，上浮浮现
        Column(
            modifier = Modifier
                .at(24f, 590f)
                .width(342.dp)
                .graphicsLayer {
                    alpha = textV
                    translationY = (1f - textV) * 18f * density
                },
        ) {
            val seasonMs = peakShare * s.totalMs
            val seasonHourTxt = formatHourMin(seasonMs.toLong())
            ArLabel(
                text = tr(
                    "${seasonTitles[peakIdx]}，你听了 $seasonHourTxt",
                    ja = "${seasonTitles[peakIdx]}は $seasonHourTxt 聴いた",
                    en = "${seasonTitles[peakIdx]}: $seasonHourTxt listened",
                    hk = "${seasonTitles[peakIdx]}，你聽了 $seasonHourTxt",
                ),
                size = 17f, lineHeight = 26f, weight = 700, color = ArColor.White95,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            ArLabel(
                text = tr(
                    "占全年 $peakPct%，是你最投入的季节",
                    ja = "全年の $peakPct% を占め、一番夢中になった季節",
                    en = "$peakPct% of the year — your most devoted season",
                    hk = "佔全年 $peakPct%，是你最投入的季節",
                ),
                size = 17f, lineHeight = 26f, weight = 700, color = Color.White,
                modifier = Modifier.fillMaxWidth(),
            )
            if (peakSongLine.isNotBlank()) {
                Spacer(Modifier.height(14.dp))
                ArLabel(
                    text = peakSongLine,
                    size = 17f, lineHeight = 26f, weight = 700, color = ArColor.White95,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(4.dp))
                ArLabel(
                    text = tr("是你在${seasonTitles[peakIdx]}最爱的歌", ja = "${seasonTitles[peakIdx]}に一番聴いた曲", en = "was your favorite this season", hk = "是你在${seasonTitles[peakIdx]}最愛的歌"),
                    size = 17f, lineHeight = 26f, weight = 700, color = ArColor.White95,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** 季节卡信息区高度（满尺寸时，dp）。 */
private const val SEASON_INFO_H = 46f

/** 一张卡所需的两样东西：封面位图 + 信息区底色（取色与倒影都在后台算好一起交出）。 */
private class SeasonCardArtwork(val bitmap: android.graphics.Bitmap, val infoColor: Color, val reflection: android.graphics.Bitmap?)

/**
 * 季节卡：复刻音频页「近期上新」卡片（[com.sennagiapp.mgaide.ui.home.RecentlyAddedCard] 口径）——
 * 上方封面 + 下方信息区（标题 = 占比百分比，副标题 = 该季最爱歌手），底色为封面主色压暗 48%，
 * 高级材质开启时封面下半段叠一层倒影玻璃。卡随外层 [graphicsLayer] 缩放，内部按满尺寸绘制。
 */
@Composable
private fun ArSeasonCard(
    title: String,
    subtitle: String,
    cover: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    val artwork by produceState<SeasonCardArtwork?>(initialValue = null, key1 = cover, key2 = advancedMaterial) {
        val url = cover
        if (url.isBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val request = ImageRequest.Builder(context)
                    .data(url)
                    .size(RecentlyAddedArtworkSizePx)
                    .allowHardware(false)
                    .build()
                val bitmap = (context.imageLoader.execute(request) as? SuccessResult)?.drawable?.toBitmap()
                    ?: return@runCatching null
                val dominant = Palette.from(bitmap).generate().getDominantColor(android.graphics.Color.BLACK)
                val info = lerp(Color(dominant), Color.Black, 0.48f)
                val reflection = if (advancedMaterial) runCatching { createRecentlyAddedReflection(bitmap) }.getOrNull() else null
                SeasonCardArtwork(bitmap, info, reflection)
            }.getOrNull()
        }
    }
    val art = artwork
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(art?.infoColor ?: Color.White.copy(alpha = 0.10f)),
    ) {
        if (art == null) {
            // 封面未就绪：只显示底色，避免半张卡闪一下
            return@Box
        }
        val image = remember(art.bitmap) { art.bitmap.asImageBitmap() }
        if (art.reflection != null) {
            RecentlyAddedReflectionArtwork(
                clearArtwork = art.bitmap,
                reflectedArtwork = art.reflection,
                clearArtworkHeight = SEASON_CARD_FULL_W.dp,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .height(SEASON_CARD_FULL_W.dp),
            )
        }
        // 信息区：压在卡底（标题 = 百分比，副标题 = 艺术家）
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 9.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MiuixTheme.textStyles.footnote1,
                color = Color.White.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** 季节卡满尺寸宽度（dp）：峰值季卡就是这个宽度。 */
private const val SEASON_CARD_FULL_W = 150f

// ────────────────────────────────────────────────────────────────────────────
// 08 年历
// ────────────────────────────────────────────────────────────────────────────
// ────────────────────────────────────────────────────────────────────────────
// 08 年历
// ────────────────────────────────────────────────────────────────────────────

// GitHub 贡献图风格热力图：每月一行（12 行，第 1 行=1 月、第 12 行=12 月）、每行 31 格（日）；
// 同色相 4 档透明度 + 空白天暗格，右下角配「少 □□□□■ 多」图例。
private const val HEAT_COLS = 31
private const val HEAT_CELL = 7.85f
private const val HEAT_GAP_X = 2.4f
private const val HEAT_GAP_Y = 4.0f
private const val HEAT_LABEL_W = 26f
private const val HEAT_STEP_X = HEAT_CELL + HEAT_GAP_X
private const val HEAT_STEP_Y = HEAT_CELL + HEAT_GAP_Y
private const val HEAT_HEIGHT = 12f * HEAT_STEP_Y - HEAT_GAP_Y
/** 入场起始放大倍数：先只露出热力图中心的一小块局部 */
private const val HEAT_ZOOM = 2.15f

@Composable
private fun CalendarYearPage(s: AnnualReview.Summary) {
    if (s.isEmptyYear) {
        ArEmptyStatePage(
            line1 = tr("这一年，", ja = "この一年、", en = "This year,", hk = "這一年，"),
            line2 = tr("哪些日子有音乐陪伴？", ja = "どの日々に音楽があった？", en = "which days had music?", hk = "哪些日子有音樂陪伴？"),
            hint = arEmptyHint(),
        )
        return
    }
    // 12 个月 × 31 天按 (月, 日) 直排；ratio 0 = 当天没有听歌
    val lit = remember(s.year, s.calendar) {
        val peak = s.calendar.maxOfOrNull { it.msListened }?.coerceAtLeast(1L) ?: 1L
        val byDate = s.calendar.associateBy { it.date }
        FloatArray(12 * HEAT_COLS).also { arr ->
            for (m in 1..12) {
                val len = LocalDate.of(s.year, m, 1).lengthOfMonth()
                for (d in 1..len) {
                    val ms = byDate[LocalDate.of(s.year, m, d)]?.msListened ?: 0L
                    arr[(m - 1) * HEAT_COLS + (d - 1)] = (ms.toFloat() / peak).coerceIn(0f, 1f)
                }
            }
        }
    }
    val monthLens = remember(s.year) { IntArray(12) { LocalDate.of(s.year, it + 1, 1).lengthOfMonth() } }
    val monthLabels = remember {
        (1..12).map { m ->
            val short = LocalDate.of(2024, m, 1).month.getDisplayName(JavaTextStyle.SHORT, Locale.ENGLISH)
            tr("${m}月", ja = "${m}月", en = short, hk = "${m}月")
        }
    }
    // 浓度只用白色的深浅表达：背景流光随专辑图变化，固定的强调色会与之打架（2026-12-18 用户）
    val heat = Color.White
    val levelAlphas = floatArrayOf(0.22f, 0.45f, 0.72f, 1f)
    val days = s.activeDays.toLong().coerceAtLeast(0L)

    // 2026-12-18 用户：先只显示热力图中心的局部并上浮到位，再缩小展开完整热力图，
    // 同时其余内容（标题/图例/天数）一起浮现计数。
    val arrival = LocalArArrival.current
    val gen = arrival?.generation ?: 0
    val rise = remember { Animatable(0f) }
    val zoom = remember { Animatable(HEAT_ZOOM) }
    val extra = remember { Animatable(0f) }
    LaunchedEffect(gen) {
        rise.snapTo(0f)
        zoom.snapTo(HEAT_ZOOM)
        extra.snapTo(0f)
        if (gen <= 0) return@LaunchedEffect
        rise.animateTo(1f, tween(420, easing = { t -> easeOutCubic(t) }))
        coroutineScope {
            launch { zoom.animateTo(1f, tween(700, easing = { t -> easeInOutCubic(t) })) }
            launch {
                delay(120)
                extra.animateTo(1f, tween(500, easing = { t -> easeOutCubic(t) }))
            }
        }
    }

    ArPageRoot {
        Column(modifier = Modifier.at(24f, 124f).width(342.dp)) {
            Box(
                modifier = Modifier.graphicsLayer {
                    alpha = easeOutCubic(extra.value.coerceIn(0f, 1f))
                },
            ) {
                ArTitlePair(
                    tr("这一年，", ja = "この一年、", en = "This year,", hk = "這一年，"),
                    tr("有多少天有歌？", ja = "何日、歌と一緒だった？", en = "how many days had music?", hk = "有多少天有歌？"),
                )
            }
            Spacer(Modifier.height(78.dp))

            // 热力图：左侧逐行月份标签（1 月→12 月），右侧 31 列 × 12 行。
            // 入场：视口先只是中心一小块（内容放大 2.15 倍，像局部特写）并从下方上浮到位，
            // 随后视口随 zoom→1 张开，完整热力图「缩小」展开，同时标签/图例/天数浮现。
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(HEAT_HEIGHT.dp)
                    .graphicsLayer { alpha = rise.value.coerceIn(0f, 1f) },
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val u = density
                            val a = rise.value.coerceIn(0f, 1f)
                            if (a <= 0f) return@drawBehind
                            val w = size.width
                            val h = size.height
                            val z = zoom.value.coerceAtLeast(1f)
                            val vw = w / z
                            val vh = h / z
                            val left = (w - vw) / 2f
                            val top = (h - vh) / 2f + (1f - a) * 110f * u
                            clipRect(left = left, top = top, right = left + vw, bottom = top + vh) {
                                withTransform({
                                    translate(
                                        left = w / 2f - z * w / 2f,
                                        top = (top + vh / 2f) - z * h / 2f,
                                    )
                                    scale(z, z, pivot = Offset.Zero)
                                }) {
                                    val labelW = HEAT_LABEL_W * u
                                    val cell = HEAT_CELL * u
                                    val stepX = HEAT_STEP_X * u
                                    val stepY = HEAT_STEP_Y * u
                                    val rad = CornerRadius(2f * u, 2f * u)
                                    for (m in 0 until 12) {
                                        val y = m * stepY
                                        for (d in 0 until monthLens[m]) {
                                            val ratio = lit[m * HEAT_COLS + d]
                                            val color = if (ratio <= 0.001f) {
                                                Color.White.copy(alpha = 0.06f)
                                            } else {
                                                val v = kotlin.math.sqrt(ratio)
                                                val ca = when {
                                                    v < 0.25f -> levelAlphas[0]
                                                    v < 0.5f -> levelAlphas[1]
                                                    v < 0.75f -> levelAlphas[2]
                                                    else -> levelAlphas[3]
                                                }
                                                heat.copy(alpha = ca)
                                            }
                                            drawRoundRect(
                                                color = color,
                                                topLeft = Offset(labelW + d * stepX, y),
                                                size = Size(cell, cell),
                                                cornerRadius = rad,
                                            )
                                        }
                                    }
                                }
                            }
                        },
                )
                // 月份标签随其余内容一起浮现（不参与热力图的放大缩小）
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = easeOutCubic(extra.value.coerceIn(0f, 1f)) },
                ) {
                    for (m in 0 until 12) {
                        ArLabel(
                            text = monthLabels[m], size = 9.5f, lineHeight = 12f, weight = 500,
                            color = ArColor.White50, singleLine = true,
                            modifier = Modifier.offset(y = (m * HEAT_STEP_Y - 2.1f).dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.graphicsLayer {
                    val e = easeOutCubic(extra.value.coerceIn(0f, 1f))
                    alpha = e
                    translationY = (1f - e) * 12f * density
                },
            ) {
                Spacer(Modifier.height(12.dp))

                // 图例：少 □□□□■ 多
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArLabel(
                        text = tr("少", ja = "少", en = "Less", hk = "少"),
                        size = 11f, lineHeight = 14f, weight = 500, color = ArColor.White50, singleLine = true,
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.06f)),
                    )
                    for (a in levelAlphas) {
                        Spacer(Modifier.width(3.dp))
                        Box(
                            modifier = Modifier.size(8.dp).clip(RoundedCornerShape(2.dp))
                                .background(heat.copy(alpha = a)),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    ArLabel(
                        text = tr("多", ja = "多", en = "More", hk = "多"),
                        size = 11f, lineHeight = 14f, weight = 500, color = ArColor.White50, singleLine = true,
                    )
                }
                Spacer(Modifier.height(46.dp))

                // 298 + 天，都有歌陪伴
                Row(verticalAlignment = Alignment.Bottom) {
                    ArNumber(
                        target = days, size = 78f, lineHeight = 84f, weight = 900,
                        groupedFormat = false,
                        delayMs = 560f,
                    )
                    Spacer(Modifier.width(10.dp))
                    ArLabel(
                        text = tr("天，\n都有歌陪伴", ja = "日、\n歌がそばにあった", en = "days\nwith music", hk = "天，\n都有歌陪伴"),
                        size = 17f, lineHeight = 22f, weight = 500, color = ArColor.White86,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────
// 09 雷达
// ────────────────────────────────────────────────────────────────────────────

// 2026-12-18 用户雷达页开场：工具页雷达图标居中 → 全屏 360° 扫描一圈 →
// 同好头像从四面八方飞入并环绕（中心图标渐变切换为用户头像）→ 文案数据浮现。
private const val RADAR_ICON_SIZE = 104f
private const val RADAR_SWEEP_RADIUS = 560f
private const val RADAR_FLY_RADIUS = 520f
private const val RADAR_SWEEP_DELAY = 260
private const val RADAR_SWEEP_MS = 960
private const val RADAR_FLY_DELAY = 1180
private const val RADAR_FLY_MS = 860
private const val RADAR_MIN_RADIUS = 74f
private const val RADAR_CROSS_DELAY = 1180
private const val RADAR_CROSS_MS = 560
private const val RADAR_TEXT_DELAY = 1680f

/** 8 个槽位各自不同的轨道半径 / 头像大小 / 公转周期（像行星与卫星，不同环不同速）。 */
private val RADAR_RINGS = floatArrayOf(84f, 112f, 74f, 102f, 92f, 116f, 79f, 106f)
private val RADAR_SIZES = floatArrayOf(38f, 30f, 42f, 28f, 35f, 26f, 40f, 32f)
private val RADAR_PERIOD_S = floatArrayOf(26f, 32f, 23f, 36f, 27f, 34f, 24f, 30f)

@Composable
private fun RadarPage(c: AnnualContent) {
    val count = remember(c.extras) { c.extras.radarPeerCount.toLong() }
    val ctx = LocalContext.current
    val selfAvatar = remember { loadSelfAvatar(ctx) }
    val centerAvatar = selfAvatar.ifBlank { c.topArtistCover }
    val ex = c.extras
    val reveal = arEnterProgress(delayMs = RADAR_TEXT_DELAY, durationMs = 480f, easing = { t -> easeOutCubic(t) })
    // 2026-12-18 用户「雷达页的文案也需要兜底优化」：一个毛怪都没遇见时不出「0 位同好」，
    // 改为「今年还没有在雷达里遇见毛怪」+ 一句引导（去工具页打开雷达）；雷达舞台照常播
    // 扫描动画（只有自己的头像在中心），扫描完没人飞入本身就是「没找到」的视觉表达。
    val hasPeers = count > 0
    val emptyLine1 = tr("今年还没有在雷达里", ja = "今年はまだレーダーで", en = "No one on the Radar", hk = "今年還沒有在雷達裡")
    val emptyLine2 = tr("遇见毛怪", ja = "毛怪に出会っていない", en = "this year", hk = "遇見毛怪")
    val emptyHint = tr(
        "打开工具页的毛怪雷达，下一次擦肩就会被记下",
        ja = "ツールページの毛怪レーダーを開けば、次すれ違いも記録される",
        en = "Open MG Radar in Tools — the next encounter will be captured",
        hk = "打開工具頁的毛怪雷達，下一次擦肩就會被記下",
    )

    ArPageRoot {
        ArRadarStage(avatars = ex.radarAvatars, centerAvatarUrl = centerAvatar)

        // 标题左对齐（124 起），开场结束后浮现
        Column(
            modifier = Modifier.at(24f, 124f).width(342.dp).graphicsLayer {
                val a = easeOutCubic(reveal.value.coerceIn(0f, 1f))
                alpha = a
                translationY = (1f - a) * 10f * density
            },
        ) {
            ArTitlePair(
                tr("在毛怪雷达里，", ja = "毛怪レーダーで、", en = "On the Radar,", hk = "在毛怪雷達裡，"),
                tr("你遇见了多少人？", ja = "何人と出会った？", en = "how many did you meet?", hk = "你遇見了多少人？"),
            )
        }

        // 128 + 两行说明：全部居中（在圆环下方留出上下呼吸空间）
        Column(
            modifier = Modifier.at(24f, 486f).width(342.dp).graphicsLayer {
                val a = easeOutCubic(reveal.value.coerceIn(0f, 1f))
                alpha = a
                translationY = (1f - a) * 14f * density
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (hasPeers) {
                ArNumber(
                    target = count, size = 112f, lineHeight = 118f, weight = 900,
                    groupedFormat = false, align = TextAlign.Center,
                    delayMs = RADAR_TEXT_DELAY + 40f,
                )
                Spacer(Modifier.height(6.dp))
                ArLabel(
                    text = tr("位同好，在毛怪雷达里", ja = "人の仲間が、毛怪レーダーに", en = "kindred spirits on the Radar", hk = "位同好，在毛怪雷達裡"),
                    size = 20f, lineHeight = 28f, weight = 700, color = Color.White,
                    align = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                ArLabel(
                    text = when {
                        count >= 10 -> tr("你的身边有不少毛怪呢", ja = "あなたの周りには毛怪がたくさん", en = "There are quite a few around you", hk = "你的身邊有不少毛怪呢")
                        count >= 3 -> tr("原来你们离得这么近", ja = "意外と近くにいたんだね", en = "You were closer than you thought", hk = "原來你們離得這麼近")
                        else -> tr("每一次擦肩，都算一次遇见", ja = "すれ違いも出会いのうち", en = "Every pass counts as a meeting", hk = "每一次擦肩，都算一次遇見")
                    },
                    size = 20f, lineHeight = 28f, weight = 700, color = ArColor.White80,
                    align = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            } else {
                ArLabel(
                    text = "$emptyLine1$emptyLine2",
                    size = 24f, lineHeight = 32f, weight = 800, color = Color.White,
                    align = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                ArLabel(
                    text = emptyHint, size = 17f, lineHeight = 24f, weight = 600, color = ArColor.White80,
                    align = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/**
 * 雷达开场舞台（整页 390×844 设计坐标）：
 * 1. 工具页绿色雷达图标在中心放大出现；
 * 2. 底层全屏 360° 扫描（同心环 + 拖尾光扇 + 亮扫描线，绿色系与图标呼应）；
 * 3. 扫完一圈后同好头像从屏幕外沿各自方向飞入（spring 过冲回弹落位），落到不同半径的轨道上开始环绕；
 * 4. 头像飞入的同时中心图标由交叉淡入渐变切换为用户自己的头像；
 *    扫描的四圈同心环**不消失**，而是收缩到头像附近继续淡淡地呼吸（缩小范围围在头像周围）；
 * 5. 环绕时各轨道半径 / 尺寸 / 周期都不同，并按前后（sin）做近大远小与明暗。
 */
@Composable
private fun ArRadarStage(avatars: List<String>, centerAvatarUrl: String) {
    val arrival = LocalArArrival.current
    val gen = arrival?.generation ?: 0
    val iconIn = remember { Animatable(0f) }
    val sweep = remember { Animatable(0f) }
    val fly = remember { Animatable(0f) }
    val cross = remember { Animatable(0f) }
    var orbitSec by remember { mutableFloatStateOf(0f) }
    val n = avatars.size.coerceAtMost(ArRadar.MAX)
    val hasCenterAvatar = centerAvatarUrl.isNotBlank()

    LaunchedEffect(gen) {
        iconIn.snapTo(0f)
        sweep.snapTo(0f)
        fly.snapTo(0f)
        cross.snapTo(0f)
        orbitSec = 0f
        if (gen <= 0) return@LaunchedEffect
        coroutineScope {
            launch { iconIn.animateTo(1f, tween(300, easing = { t -> easeOutCubic(t) })) }
            launch {
                delay(RADAR_SWEEP_DELAY.toLong())
                sweep.animateTo(1f, tween(RADAR_SWEEP_MS, easing = LinearEasing))
            }
            launch {
                delay(RADAR_FLY_DELAY.toLong())
                fly.animateTo(1f, tween(RADAR_FLY_MS, easing = { t -> easeOutCubic(t) }))
                // 飞入完成后开始持续环绕（单调时间 → 各头像不同周期都不会跳变）
                if (n > 0) {
                    val start = withFrameNanos { it }
                    while (true) {
                        val now = withFrameNanos { it }
                        orbitSec = (now - start) / 1_000_000_000f
                    }
                }
            }
            launch {
                delay(RADAR_CROSS_DELAY.toLong())
                cross.animateTo(1f, tween(RADAR_CROSS_MS, easing = { t -> easeInOutCubic(t) }))
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 底层：全屏 360° 扫描 → 扫完后同心环收缩到头像附近常驻
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = density
            val sv = sweep.value
            val cv = cross.value.coerceIn(0f, 1f)
            val center = Offset(ArRadar.CX * u, ArRadar.CY * u)
            // 扫描段：前 6% 淡入，最后 14% 淡出（扫描线与光扇）
            val sweepFade = seg(sv, 0f, 0.06f) * (1f - seg(sv, 0.86f, 1f))
            // 常驻环：扫描淡出时接棒淡入（不随雷达图标消失），随后随 cross 收缩范围
            val ringAlpha = 0.06f * (seg(sv, 0f, 0.06f) * (1f - seg(sv, 0.86f, 1f)) + cv * 0.55f)
            if (sweepFade > 0f || ringAlpha > 0f) {
                val big = floatArrayOf(130f, 260f, 390f, 520f)
                val small = floatArrayOf(46f, 64f, 82f, 100f)
                for (k in big.indices) {
                    val r = (big[k] + (small[k] - big[k]) * easeInOutCubic(cv)) * u
                    drawCircle(
                        color = Color.White.copy(alpha = ringAlpha),
                        radius = r,
                        center = center,
                        style = Stroke(1.2f * u),
                    )
                }
            }
            if (sweepFade > 0f) {
                val fade = sweepFade
                val radius = RADAR_SWEEP_RADIUS * u
                rotate(degrees = 360f * sv, pivot = center) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            0f to Color.Transparent,
                            0.74f to Color.Transparent,
                            0.93f to ArRadarGreen.copy(alpha = 0.12f * fade),
                            1f to ArRadarGreen.copy(alpha = 0.46f * fade),
                            center = center,
                        ),
                        startAngle = -78f,
                        sweepAngle = 78f,
                        useCenter = true,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2f, radius * 2f),
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.82f * fade),
                        start = center,
                        end = Offset(center.x + radius, center.y),
                        strokeWidth = 2.2f * u,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        // 中心：工具页雷达图标 → 渐变交叉切换为用户自己的头像
        Box(
            modifier = Modifier
                .at(ArRadar.CX - RADAR_ICON_SIZE / 2f, ArRadar.CY - RADAR_ICON_SIZE / 2f)
                .size(RADAR_ICON_SIZE.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.tool_radar),
                contentDescription = null,
                modifier = Modifier
                    .size(RADAR_ICON_SIZE.dp)
                    .graphicsLayer {
                        val c = cross.value.coerceIn(0f, 1f)
                        val ip = iconIn.value.coerceIn(0f, 1f)
                        val sc = (0.74f + 0.26f * easeOutBack(ip)) * (1f + 0.16f * c)
                        scaleX = sc
                        scaleY = sc
                        alpha = easeOutCubic(ip) * (1f - c)
                    },
            )
            Box(
                modifier = Modifier
                    .size(ArRadar.CENTER.dp)
                    .graphicsLayer {
                        val c = cross.value.coerceIn(0f, 1f)
                        alpha = c
                        val sc = 0.86f + 0.14f * c
                        scaleX = sc
                        scaleY = sc
                    },
            ) {
                if (hasCenterAvatar) {
                    ArAvatar(url = centerAvatarUrl, size = ArRadar.CENTER)
                } else {
                    Image(
                        painter = painterResource(R.drawable.annual_hdr_icon),
                        contentDescription = null,
                        modifier = Modifier.size(ArRadar.CENTER.dp).clip(CircleShape),
                    )
                }
            }
        }

        // 同好头像：从四面八方飞入 → 落到各自轨道持续环绕（近大远小、各环不同速）
        for (i in 0 until n) {
            val url = avatars[i % avatars.size]
            val sz = RADAR_SIZES[i % 8]
            val ring = RADAR_RINGS[i % 8]
            val periodS = RADAR_PERIOD_S[i % 8]
            val baseDeg = 360f * i / n + 15f
            val stagger = i * 0.05f
            Box(
                modifier = Modifier
                    .at(ArRadar.CX - sz / 2f, ArRadar.CY - sz / 2f)
                    .size(sz.dp)
                    .graphicsLayer {
                        val f = easeOutCubic(seg(fly.value, stagger, stagger + 0.62f))
                        if (f <= 0f) {
                            alpha = 0f
                            return@graphicsLayer
                        }
                        val deg = baseDeg + (orbitSec / periodS) * 360f
                        val rad = Math.toRadians(deg.toDouble())
                        val cx = kotlin.math.cos(rad).toFloat()
                        val sy = kotlin.math.sin(rad).toFloat()
                        // 半径夹在 [内圈, 飞入起点]：无论轨道多小，都不会越过内圈压到中心头像上
                        val r = (RADAR_FLY_RADIUS + (ring - RADAR_FLY_RADIUS) * f)
                            .coerceIn(RADAR_MIN_RADIUS, RADAR_FLY_RADIUS)
                        translationX = cx * r * density
                        translationY = sy * r * density
                        // 近大远小：sin>0（偏下）在前更大更亮，sin<0 在后更小更暗
                        val depth = ((sy + 1f) / 2f).coerceIn(0f, 1f)
                        val sc = (0.70f + 0.30f * f) * (0.78f + 0.36f * depth)
                        scaleX = sc
                        scaleY = sc
                        alpha = f * (0.70f + 0.30f * depth)
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    }
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape),
            ) {
                ArAvatar(url = url, size = sz)
            }
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────
// 10 名片交换
// ────────────────────────────────────────────────────────────────────────────

/**
 * 名片交换总结（独立页）：三张对端名片扇形叠放逐张落位 + 大数字 0 计数。
 * - 本年度交换过的同好数（按名片 id 去重）；对端头像取交换记录里可加载的。
 * - 8 月 21–24 日在上海（演唱会期间）交换的：说明句点名演唱会，底部统计右列暖色强调。
 * - 底部两列：交换涉及城市数 / 演唱会期间遇见的同好数。
 */
@Composable
private fun CardExchangePage(c: AnnualContent) {
    val ex = c.extras
    val concertCount = ex.cardExchangeConcertCount
    val cities = ex.cardExchangeCities
    // 逐张落位：延迟依次 +110ms，先快后慢
    val fan0 by arEnterProgress(delayMs = 60f, durationMs = 640f, easing = { t -> easeOutCubic(t) })
    val fan1 by arEnterProgress(delayMs = 170f, durationMs = 640f, easing = { t -> easeOutCubic(t) })
    val fan2 by arEnterProgress(delayMs = 280f, durationMs = 640f, easing = { t -> easeOutCubic(t) })
    val copyReveal = arEnterProgress(delayMs = 480f, durationMs = 620f, easing = { t -> easeOutCubic(t) })
    val statReveal = arEnterProgress(delayMs = 700f, durationMs = 620f, easing = { t -> easeOutCubic(t) })
    val cards = ex.cardExchangeCards
    val count = ex.cardExchangeCount
    // 2026-12-18 用户「名片那一块做好降级，有些用户只交换了两张、一张、甚至没有交换的，
    // 文案和上方的卡要变化。没有卡时可以做一张半透的居中一个问号」：
    // 卡面按实际张数分级：0 → 单张半透问号卡居中；1 → 单张正放居中；2 → 两张左右微叠；
    // ≥3 → 原三张扇形。大数字与说明句同步降级，不出现「0 位同好」这种空话。
    val isNone = count <= 0 || cards.isEmpty()
    val isSingle = !isNone && cards.size == 1
    val isPair = !isNone && cards.size == 2
    val headline = when {
        isNone -> tr(
            "今年还没有交换名片",
            ja = "今年はまだ名刺交換していない",
            en = "No cards exchanged this year",
            hk = "今年還沒有交換名片",
        )
        isSingle -> tr(
            "有位同好，和你交换了名片",
            ja = "一人と名刺を交換した",
            en = "One kindred spirit exchanged cards with you",
            hk = "有位同好，和你交換了名片",
        )
        else -> tr(
            "位同好，和你交换了名片",
            ja = "人と名刺を交換した",
            en = "kindred spirits exchanged cards with you",
            hk = "位同好，和你交換了名片",
        )
    }
    val copy = remember(ex, isNone) {
        when {
            isNone -> tr(
                "在演唱会、音乐节，或下一次相遇时，把名片递出去吧",
                ja = "ライブやフェス、次の出会いで名刺を渡してみよう",
                en = "Hand one out at the next concert, festival, or chance meeting",
                hk = "在演唱會、音樂節，或下一次相遇時，把名片遞出去吧",
            )
            concertCount > 0 -> tr(
                "其中 $concertCount 位，是在 8 月上海演唱会上遇见的",
                ja = "うち $concertCount 人は8月の上海ライブで出会った",
                en = "$concertCount met at the August Shanghai concert",
                hk = "其中 $concertCount 位，是在 8 月上海演唱會上遇見的",
            )
            cities > 1 -> tr(
                "来自 $cities 座城市",
                ja = "$cities の都市から",
                en = "from $cities cities",
                hk = "來自 $cities 座城市",
            )
            ex.cardExchangeCity != null -> tr(
                "都在${ex.cardExchangeCity}相遇",
                ja = "${ex.cardExchangeCity} で出会った",
                en = "all met in ${ex.cardExchangeCity}",
                hk = "都在${ex.cardExchangeCity}相遇",
            )
            else -> tr(
                "每一次交换，都是一次相遇",
                ja = "名刺を交わすたび、出会いがある",
                en = "Every exchange is a chance meeting",
                hk = "每一次交換，都是一次相遇",
            )
        }
    }

    ArPageRoot {
        // 标题左对齐（124 起）
        Column(modifier = Modifier.at(24f, 124f).width(342.dp)) {
            ArTitlePair(
                tr("名片，", ja = "名刺は、", en = "Cards,", hk = "名片，"),
                tr("承载着我们的记忆", ja = "私たちの記憶を乗せている", en = "carry our memories", hk = "承載著我們的記憶"),
            )
        }

        // 真名片扇形叠放（中心 195，高 240 附近）：按张数分级布局
        // 2026-12-18 用户「名片改成直接用真正的名片去显示，不用另外绘制」：
        // 这里直接挂 [IdentityCard] 组件（对端交换时记录的卡面），不再手绘占位卡。
        Box(modifier = Modifier.at(24f, 240f).width(342.dp).height(186.dp)) {
            if (isNone) {
                // 没有交换记录：单张半透明卡居中，卡面正中一个问号
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = 186.dp, height = 116.dp)
                        .graphicsLayer {
                            val e = fan2.coerceIn(0f, 1f)
                            alpha = e * 0.55f
                            val sc = 0.92f + 0.08f * e
                            scaleX = sc
                            scaleY = sc
                        }
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    ArLabel(
                        text = "?", size = 56f, lineHeight = 64f, weight = 900,
                        color = Color.White.copy(alpha = 0.70f), align = TextAlign.Center,
                    )
                }
            } else if (isSingle) {
                // 只有一张：正放居中，无扇形
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = 186.dp, height = 116.dp)
                        .graphicsLayer {
                            val e = fan2.coerceIn(0f, 1f)
                            alpha = e
                            translationY = (1f - e) * 30f
                            val sc = 0.92f + 0.08f * e
                            scaleX = sc
                            scaleY = sc
                        }
                        .clip(RoundedCornerShape(18.dp)),
                ) {
                    val card = cards[0]
                    IdentityCard(
                        name = card.name,
                        uid = card.id,
                        avatarUrl = card.avatar,
                        style = card.cardStyle ?: 0,
                        webCardId = card.webCardId,
                        backgroundGradient = card.backgroundGradient,
                        backgroundImageUrl = card.backgroundImageUrl,
                        message = card.message,
                        residence = card.residence,
                        modifier = Modifier.fillMaxSize(),
                        cornerRadius = 18.dp,
                        pressable = false,
                        enableGlare = false,
                        enableCraft = false,
                        deferEnterUntilLoaded = false,
                    )
                }
            } else if (isPair) {
                // 两张：左右微叠，各偏 11°，右张在上
                val pairAngles = listOf(-8f, 8f)
                val pairTx = listOf(-26f, 26f)
                val pairProg = listOf(fan0, fan1)
                for (i in 0..1) {
                    val e = pairProg[i].coerceIn(0f, 1f)
                    val card = cards[i]
                    Box(
                        modifier = Modifier
                            .zIndex(if (i == 1) 2f else 1f)
                            .align(if (i == 0) Alignment.CenterStart else Alignment.CenterEnd)
                            .size(width = 186.dp, height = 116.dp)
                            .graphicsLayer {
                                alpha = e
                                translationX = pairTx[i] * (0.4f + 0.6f * e) * density
                                translationY = 8f * density + (1f - e) * 30f * density
                                rotationZ = pairAngles[i] * (0.55f + 0.45f * e)
                                val sc = 0.90f + 0.10f * e
                                scaleX = sc
                                scaleY = sc
                            }
                            .clip(RoundedCornerShape(18.dp)),
                    ) {
                        IdentityCard(
                            name = card.name,
                            uid = card.id,
                            avatarUrl = card.avatar,
                            style = card.cardStyle ?: 0,
                            webCardId = card.webCardId,
                            backgroundGradient = card.backgroundGradient,
                            backgroundImageUrl = card.backgroundImageUrl,
                            message = card.message,
                            residence = card.residence,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 18.dp,
                            pressable = false,
                            enableGlare = false,
                            enableCraft = false,
                            deferEnterUntilLoaded = false,
                        )
                    }
                }
            } else {
                // ≥3 张：原三张扇形（左 -11° / 右 +11° / 中间正放）
                val fanAngles = listOf(-11f, 11f, 0f)
                val fanTx = listOf(-30f, 30f, 0f)
                val fanTy = listOf(8f, 8f, 0f)
                val fanSc = listOf(0.88f, 0.88f, 1f)
                val fanProg = listOf(fan0, fan1, fan2)
                for (i in listOf(0, 1, 2)) {
                    val e = fanProg[i].coerceIn(0f, 1f)
                    val card = cards[i]
                    Box(
                        modifier = Modifier
                            .zIndex(if (i == 2) 3f else 1f + i * 0.1f)
                            .align(if (i == 0) Alignment.CenterStart else if (i == 1) Alignment.CenterEnd else Alignment.Center)
                            .offset(x = when (i) {
                                0 -> 16.dp
                                1 -> (-16).dp
                                else -> 0.dp
                            })
                            .size(width = 186.dp, height = 116.dp)
                            .graphicsLayer {
                                alpha = e
                                val tx = fanTx[i] * (0.4f + 0.6f * e)
                                val ty = fanTy[i] + (1f - e) * 30f
                                translationX = tx * density
                                translationY = ty * density
                                rotationZ = fanAngles[i] * (0.55f + 0.45f * e)
                                val sc = fanSc[i] * (0.92f + 0.08f * e)
                                scaleX = sc
                                scaleY = sc
                            }
                            .clip(RoundedCornerShape(18.dp)),
                    ) {
                        IdentityCard(
                            name = card.name,
                            uid = card.id,
                            avatarUrl = card.avatar,
                            style = card.cardStyle ?: 0,
                            webCardId = card.webCardId,
                            backgroundGradient = card.backgroundGradient,
                            backgroundImageUrl = card.backgroundImageUrl,
                            message = card.message,
                            residence = card.residence,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 18.dp,
                            pressable = false,
                            enableGlare = false,
                            enableCraft = false,
                            deferEnterUntilLoaded = false,
                        )
                    }
                }
            }
        }

        // 大数字 + 说明：居中（y 452 起）
        Column(
            modifier = Modifier.at(24f, 452f).width(342.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (isNone) {
                // 没有交换：不出大数字，直接一行说明
                ArLabel(
                    text = headline, size = 24f, lineHeight = 32f, weight = 800, color = Color.White,
                    align = TextAlign.Center, modifier = Modifier.fillMaxWidth().arFadeRiseBy(copyReveal, 0f, 1f),
                )
                Spacer(Modifier.height(10.dp))
                ArLabel(
                    text = copy, size = 17f, lineHeight = 24f, weight = 600,
                    color = ArColor.White80,
                    align = TextAlign.Center, modifier = Modifier.fillMaxWidth().arFadeRiseBy(statReveal, 0f, 1f),
                )
            } else {
                ArNumber(
                    target = count.toLong(), size = 104f, lineHeight = 110f, weight = 900,
                    groupedFormat = false, align = TextAlign.Center,
                    delayMs = 360f, durationMs = 700f,
                )
                Spacer(Modifier.height(6.dp))
                ArLabel(
                    text = headline, size = 20f, lineHeight = 28f, weight = 700, color = Color.White,
                    align = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                ArLabel(
                    text = copy, size = 17f, lineHeight = 24f, weight = 600,
                    color = ArColor.White80,
                    align = TextAlign.Center, modifier = Modifier.fillMaxWidth().arFadeRiseBy(copyReveal, 0f, 1f),
                )
            }
        }

        // 底部统计卡：交换城市数 / 演唱会遇见数（暖色强调），到达后淡入上浮。
        // 没有交换记录时不出统计卡（两个 0 没有信息量）。
        if (!isNone) {
            Row(
                modifier = Modifier
                    .at(24f, 676f)
                    .width(342.dp)
                    .height(118.dp)
                    .arFadeRiseBy(statReveal, 0f, 1f)
                    .arCardBg(24f, ArColor.CardMid)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ArNumber(
                        target = cities.toLong(), size = 34f, lineHeight = 40f, weight = 900,
                        groupedFormat = false, align = TextAlign.Center,
                        delayMs = 760f, durationMs = 700f,
                    )
                    Spacer(Modifier.height(6.dp))
                    ArLabel(
                        text = tr("座城市", ja = "都市", en = "cities", hk = "座城市"), size = 13f, lineHeight = 18f,
                        weight = 500, color = ArColor.White68, singleLine = true, align = TextAlign.Center,
                    )
                }
                Box(Modifier.width(1.dp).height(72.dp).background(ArColor.Hair))
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ArNumber(
                        target = concertCount.toLong(), size = 34f, lineHeight = 40f, weight = 900,
                        color = Color.White,
                        groupedFormat = false, align = TextAlign.Center,
                        delayMs = 860f, durationMs = 700f,
                    )
                    Spacer(Modifier.height(6.dp))
                    ArLabel(
                        text = tr("演唱会遇见", ja = "ライブで", en = "at the concert", hk = "演唱會遇見"), size = 13f, lineHeight = 18f,
                        weight = 500, color = ArColor.White68, singleLine = true, align = TextAlign.Center,
                    )
                }
            }
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────
// 11 厦门
// ────────────────────────────────────────────────────────────────────────────

@Composable
private fun XiamenPage(extras: AnnualExtras) {
    val total = extras.xiamenCheckedIn + extras.xiamenFavorite
    // 2026-12-18 用户「其他页有没有还需要兜底文案的」：一个店都没标记过时不出「0% 的店已打卡」，
    // 改为「今年还没有在厦门留下足迹」+ 引导（去工具页打开厦门）。
    if (total <= 0 && extras.xiamenExplored <= 0) {
        ArEmptyStatePage(
            line1 = tr("厦门，", ja = "厦門、", en = "Xiamen,", hk = "廈門，"),
            line2 = tr("今年还没有留下足迹", ja = "今年はまだ足あとがない", en = "no footprints this year", hk = "今年還沒有留下足跡"),
            hint = tr(
                "打开工具页的厦门地图，下一个推荐点等你去点亮",
                ja = "ツールページの厦門マップを開けば、次のおすすめスポットが待っている",
                en = "Open the Xiamen map in Tools — the next spot is waiting",
                hk = "打開工具頁的廈門地圖，下一個推薦點等你去點亮",
            ),
        )
        return
    }
    // 与厦门工具页「厦门探索度」同口径：已标记店数 / 全部有效推荐点数（15/34 = 44%）。
    // 缓存缺失（没打开过厦门页）才退回旧口径 打卡/(打卡+收藏)。
    val pct = when {
        extras.xiamenStoreTotal > 0 ->
            ((extras.xiamenExplored.toFloat() / extras.xiamenStoreTotal) * 100f).roundToInt().coerceIn(0, 100).toLong()
        total > 0 ->
            ((extras.xiamenCheckedIn.toFloat() / total.toFloat()) * 100f).roundToInt().coerceIn(0, 100).toLong()
        else -> 0L
    }
    // 到达后从 0 数到终值（沿用旧版厦门页百分比数字的 700ms 缓出；圆环同步扫到终值）
    val p by arEnterProgress(delayMs = 220f, durationMs = ArMotion.COUNT_MS.toFloat())
    val pv = p.coerceIn(0f, 1f)
    val curPct = (pct * pv).roundToInt().coerceIn(0, 100).toLong()
    // 数字位数越多字号越小，保证不撑出圆环内壁（按终值位数判断，避免计数途中跳字号）
    val digits = pct.toString().length
    val bigSize = when {
        digits >= 3 -> 72.sp
        digits == 2 -> 94.sp
        else -> 116.sp
    }
    val bigLine = when {
        digits >= 3 -> 80.sp
        digits == 2 -> 104.sp
        else -> 124.sp
    }
    val pctSize = when {
        digits >= 3 -> 34.sp
        digits == 2 -> 44.sp
        else -> 52.sp
    }
    val pctLine = when {
        digits >= 3 -> 44.sp
        digits == 2 -> 54.sp
        else -> 60.sp
    }

    ArPageRoot {
        Column(
            modifier = Modifier.at(24f, 124f).width(342.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 标题：左对齐，第二行过长自动折两行
            ArTitlePair(
                tr("厦门，", ja = "厦門、", en = "Xiamen,", hk = "廈門，"),
                tr("你去过多少主播的推荐点？", ja = "配信者のおすすめスポットをいくつ訪れた？", en = "How many streamer spots have you visited?", hk = "你去過多少主播的推薦點？"),
            )
            Spacer(Modifier.height(36.dp))

            // 圆环 200（加粗：stroke 7 → 12），中间数字 + %
            ArProgressRing(
                progress = (pct / 100f) * pv,
                diameter = 200f,
                stroke = 12f,
                track = Color.White.copy(alpha = 0.14f),
                fill = Color.White,
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = curPct.toString(),
                        fontSize = bigSize,
                        lineHeight = bigLine,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        modifier = Modifier.alignByBaseline(),
                    )
                    Text(
                        text = "%",
                        fontSize = pctSize,
                        lineHeight = pctLine,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible,
                        modifier = Modifier.alignByBaseline(),
                    )
                }
            }
            Spacer(Modifier.height(28.dp))

            // 说明（补位，居中，过长可折两行）
            ArLabel(
                text = tr(
                    "的店已打卡 · 今年在厦门点亮的小小足迹",
                    ja = "のお店にチェックイン · 今年厦門で灯した小さな足あと",
                    en = "spots visited · little footprints lit in Xiamen this year",
                    hk = "的店已打卡 · 今年在廈門點亮的小小足跡",
                ),
                size = 15f, lineHeight = 22f, weight = 500, color = ArColor.White86,
                align = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(18.dp))

            // 环下店铺照片带：横向自动滚动，左右两侧柔化过渡（2026-12-18 用户）
            if (extras.xiamenStorePhotos.isNotEmpty()) {
                ArXiamenPhotoStrip(photos = extras.xiamenStorePhotos, reveal = pv)
                Spacer(Modifier.height(20.dp))
            }

            // 统计卡：收藏 / 打卡 两列
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp)
                    .arCardBg(24f, ArColor.Card)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ArNumber(
                        target = extras.xiamenFavorite.toLong(), size = 34f, lineHeight = 40f, weight = 900,
                        groupedFormat = false, align = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    ArLabel(
                        text = tr("收藏", ja = "お気に入り", en = "Saved", hk = "收藏"), size = 13f, lineHeight = 18f,
                        weight = 500, color = ArColor.White68, singleLine = true, align = TextAlign.Center,
                    )
                }
                Box(Modifier.width(1.dp).height(82.dp).background(ArColor.Hair))
                // 右列
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ArNumber(
                        target = extras.xiamenCheckedIn.toLong(), size = 34f, lineHeight = 40f, weight = 900,
                        groupedFormat = false, align = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    ArLabel(
                        text = tr("打卡", ja = "チェックイン", en = "Visited", hk = "打卡"), size = 13f, lineHeight = 18f,
                        weight = 500, color = ArColor.White68, singleLine = true, align = TextAlign.Center,
                    )
                }
            }
        }
    }
}

/**
 * 厦门页店铺照片带（2026-12-18 用户「环的底部横向滚动显示各个店铺的照片，左右两侧做柔化过渡」）：
 * 一排 120×92 圆角封面无限横向漂移（用两次平铺 + 取模位移实现，不依赖 LazyRow 的循环 key），
 * 首尾相接处无缝；左右两端各盖一层从流光底色渐变到透明的遮罩，边缘照片被柔和地「吃」进背景。
 * [reveal] 0..1 控制整条淡入（跟随圆环计数进度）。
 */
@Composable
private fun ArXiamenPhotoStrip(photos: List<String>, reveal: Float) {
    val a = reveal.coerceIn(0f, 1f)
    // 帧时钟驱动位移：每张 128 宽（120 + 8 间距），每秒 22dp，循环周期 = 128*n / 22 秒
    var offsetPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val stepPx = with(density) { 128.dp.toPx() }
    val speedPxPerMs = with(density) { 22.dp.toPx() } / 1000f
    LaunchedEffect(a > 0f, photos.size) {
        if (a <= 0f || photos.isEmpty()) return@LaunchedEffect
        val total = stepPx * photos.size
        // 速度：22dp/s；用帧时间累积位移并对总宽取模 → 无缝循环
        val start = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            offsetPx = ((now - start) / 1_000_000f * speedPxPerMs) % total
        }
    }
    // 左右渐进淡化（与播放页歌词 fadingEdge 同款）：用 DstIn 让照片本身的 alpha 渐隐，
    // 底下的流光自然透出来，不再盖一层黑色遮罩。
    val fadeBrush = Brush.horizontalGradient(
        0f to Color.Transparent,
        0.12f to Color.Black,
        0.88f to Color.Black,
        1f to Color.Transparent,
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .graphicsLayer {
                alpha = a
                compositingStrategy = CompositingStrategy.Offscreen
            }
            .drawWithContent {
                drawContent()
                drawRect(brush = fadeBrush, blendMode = BlendMode.DstIn)
            }
            .clipToBounds(),
    ) {
        Row(
            // 不受父容器宽度约束：两遍平铺的总宽必须完整布局出来，超出部分由外层 clipToBounds 裁掉
            modifier = Modifier
                .wrapContentWidth(Alignment.Start, unbounded = true)
                .graphicsLayer { translationX = -offsetPx },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 两次平铺：第一遍移出左侧时第二遍已经补上，形成无限循环
            repeat(2) { pass ->
                for ((idx, url) in photos.withIndex()) {
                    key(pass, idx) {
                        Box(
                            modifier = Modifier
                                .size(width = 120.dp, height = 92.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.08f)),
                        ) {
                            ArCoverImage(url = url, modifier = Modifier.fillMaxSize())
                        }
                    }
                }
            }
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────
// 12 收尾
// ────────────────────────────────────────────────────────────────────────────

/**
 * 收尾页（2026-12-18 用户「最后一页可以再艺术一点，缓动一点，内容可以加一加」）。
 *
 * 「声波托起新年」：
 * 1. 背景一条横向声波（多条正弦叠加，Canvas 绘制）从一条细线缓缓泛起，像声音在呼吸；
 *    数字升起时波幅随之鼓一下，随后保持轻柔起伏。
 * 2. 「你好，」逐字上浮浮现，字间距从松到紧收拢，像在轻轻打招呼。
 * 3. 新年份四位数字**从声波里升起**：每位带独立延迟，自下方 60dp 带过冲上浮到终位；
 *    年份下方一截渐隐倒影随声波轻轻晃动（像映在水面上）。
 * 4. 副文案缓缓升起淡入；按钮最后浮现（白底黑字），带一次缓慢的呼吸脉冲。
 *
 * 整体时间轴约 3s，各段用 easeOutQuint / easeOutExpo 等「前快后极缓」的缓动，避免生硬落定。
 */
@Composable
private fun FinalePage(c: AnnualContent, year: Int, active: Boolean, onContinue: () -> Unit) {
    val nextYear = year + 1
    val arrival = LocalArArrival.current
    val gen = arrival?.generation ?: 0
    val wave = remember { Animatable(0f) }
    val hello = remember { Animatable(0f) }
    val digits = remember { Animatable(0f) }
    val body = remember { Animatable(0f) }
    val cta = remember { Animatable(0f) }
    LaunchedEffect(gen) {
        wave.snapTo(0f); hello.snapTo(0f); digits.snapTo(0f); body.snapTo(0f); cta.snapTo(0f)
        if (gen <= 0) return@LaunchedEffect
        coroutineScope {
            launch { wave.animateTo(1f, tween(1800, easing = { t -> easeInOutCubic(t) })) }
            launch {
                delay(320)
                hello.animateTo(1f, tween(820, easing = { t -> easeOutQuint(t) }))
            }
            launch {
                delay(920)
                digits.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 220f))
            }
            launch {
                delay(1700)
                body.animateTo(1f, tween(900, easing = { t -> easeOutQuint(t) }))
            }
            launch {
                delay(2180)
                cta.animateTo(1f, tween(820, easing = { t -> easeOutQuint(t) }))
            }
        }
    }
    val waveV by remember { derivedStateOf { wave.value } }
    val helloV by remember { derivedStateOf { hello.value } }
    val digitsV by remember { derivedStateOf { digits.value } }
    val bodyV by remember { derivedStateOf { body.value } }
    val ctaV by remember { derivedStateOf { cta.value } }
    // 声波相位：用帧时钟持续累加，让波一直活着
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(waveV > 0f) {
        if (waveV <= 0f) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            phase = (now - start) / 1_000_000_000f
        }
    }
    // 数字过冲上浮的位移（>1 时表示冲过终位再回弹）
    val digitRise = ((1f - digitsV) * 60f).coerceAtLeast(-10f)
    val digitAlpha = (digitsV * 1.6f).coerceIn(0f, 1f)
    val yearText = "$nextYear"
    val digitStyle = remember {
        TextStyle(
            fontSize = 104.sp,
            lineHeight = 112.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            fontFeatureSettings = "tnum",
        )
    }
    val helloText = tr("你好，", ja = "こんにちは、", en = "Hello,", hk = "你好，")

    ArPageRoot {
        // 背景声波：横贯页面中部（年份底部），振幅随 wave 进度泛起，数字升起时再鼓一下
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = density
            val w = size.width
            val cy = 300f * u
            val ampBase = 18f * easeInOutCubic(waveV.coerceIn(0f, 1f))
            val lift = sin((digitsV.coerceIn(0f, 1.4f)) * PI.toFloat()).coerceAtLeast(0f)
            val amp = (ampBase + 26f * lift) * u
            // 波还没泛起时先画一条极淡的细线（静默 → 呼吸的过渡），不至于完全空白
            if (amp <= 0.5f) {
                drawLine(
                    color = Color.White.copy(alpha = 0.05f * waveV.coerceIn(0f, 1f)),
                    start = Offset(0f, cy),
                    end = Offset(w, cy),
                    strokeWidth = 1f * u,
                    cap = StrokeCap.Round,
                )
                return@Canvas
            }
            // 最底下垫一条粗而极淡的「光晕」，让波有体积感
            run {
                val path = Path()
                var x = 0f
                val step = 6f * u
                while (x <= w) {
                    val t = x / w
                    val y = cy + (
                        sin(t * 6.28f * 1.2f + phase * 0.9f) * amp +
                            sin(t * 6.28f * 2.3f - phase * 1.4f) * amp * 0.35f
                        )
                    if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                    x += step
                }
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.05f),
                    style = Stroke(width = 10f * u, cap = StrokeCap.Round),
                )
            }
            // 三条不同频率/相位的正弦叠加，透明度递减，像谐波
            val layers = floatArrayOf(1f, 0.55f, 0.32f)
            for ((k, alphaMul) in layers.withIndex()) {
                val step = 6f * u
                val path = Path()
                var x = 0f
                while (x <= w) {
                    val t = x / w
                    val y = cy + (
                        sin(t * 6.28f * (1.2f + k * 0.7f) + phase * (0.9f + k * 0.5f)) * amp +
                            sin(t * 6.28f * 2.3f - phase * 1.4f) * amp * 0.35f
                        ) * (if (k == 0) 1f else 0.7f)
                    if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
                    x += step
                }
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.16f * alphaMul),
                    style = Stroke(width = (if (k == 0) 2f else 1.2f) * u, cap = StrokeCap.Round),
                )
            }
        }

        Column(modifier = Modifier.at(24f, 206f).width(342.dp)) {
            // 「你好，」逐字上浮；字间距从松到紧收拢（像在轻轻打招呼）
            Row(modifier = Modifier.fillMaxWidth()) {
                for ((idx, ch) in helloText.withIndex()) {
                    val t = ((helloV - idx * 0.14f) / 0.62f).coerceIn(0f, 1f)
                    val e = easeOutQuint(t)
                    Text(
                        text = ch.toString(),
                        fontSize = 64.sp,
                        lineHeight = 72.sp,
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.graphicsLayer {
                            alpha = e
                            translationY = (1f - e) * 22f * density
                            // 字间距：从两侧松开，随浮现收拢到原位
                            translationX = (1f - e) * (idx - 1.5f) * 14f * density
                        },
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            // 新年份：四位数字从声波里升起（逐位延迟 + 过冲）
            Row(modifier = Modifier.fillMaxWidth()) {
                for ((idx, d) in yearText.withIndex()) {
                    val t = ((digitsV - idx * 0.08f) / 0.8f).coerceAtLeast(0f)
                    val e = t  // 保留过冲（>1）
                    val alpha = (e * 1.6f).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier.graphicsLayer {
                            this.alpha = alpha
                            translationY = (1f - e) * 60f * density
                        },
                    ) {
                        Text(
                            text = d.toString(),
                            style = digitStyle,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Visible,
                        )
                        // 倒影：紧贴数字底边只露一小截（纵向压扁 + 低透明度 + 向下迅速渐隐），
                        // 随声波相位横向轻微摆动；固定高度容器裁掉下半截，不再压到下方的年度回声
                        Box(
                            modifier = Modifier
                                .offset(y = 116.dp)
                                .size(width = 72.dp, height = 30.dp)
                                .clipToBounds(),
                        ) {
                            Text(
                                text = d.toString(),
                                style = digitStyle,
                                color = Color.White.copy(alpha = 0.26f),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Visible,
                                modifier = Modifier
                                    .graphicsLayer {
                                        // 以中心翻转压扁后再下移：让镜像顶部（数字底边的像）落在容器顶部附近
                                        scaleY = -0.42f
                                        translationY = 76f * density
                                        translationX = sin(phase * 1.6f + idx * 0.9f) * 3f * density
                                        this.alpha = alpha
                                    }
                                    .drawWithContent {
                                        drawContent()
                                        drawRect(
                                            brush = Brush.verticalGradient(
                                                0f to Color.Black,
                                                1f to Color.Transparent,
                                            ),
                                            blendMode = BlendMode.DstIn,
                                        )
                                    },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(64.dp))

            // 副文案：年份落定后缓缓升起淡入（2026-12-18 用户「去掉那 3 个数据，改成那段话和继续听歌缓缓升起」；
            // 同日「最后一页的文案改成"…让我们继续浸泡…"」）
            ArLabel(
                text = tr(
                    "新的一年，让我们继续浸泡在她的声音里\n继续憨憨满盈的一年",
                    ja = "新しい一年、彼女の声に浸り続けよう\nのんきで幸せな一年を",
                    en = "A new year — let's keep soaking in her voice,\nand another year full of joy.",
                    hk = "新的一年，讓我們繼續浸泡在她的聲音裡\n繼續憨憨滿盈的一年",
                ),
                size = 19f, lineHeight = 27f, weight = 540, color = ArColor.White92,
                modifier = Modifier.fillMaxWidth().graphicsLayer {
                    alpha = bodyV
                    translationY = (1f - bodyV) * 28f * density
                },
            )
            Spacer(Modifier.height(56.dp))

            // 按钮：继续听歌（白底黑字），最后缓缓升起并带一次缓慢的呼吸脉冲
            ArPillButton(
                text = tr("继续听歌", ja = "聴き続ける", en = "Keep listening", hk = "繼續聽歌"),
                primary = true,
                onClick = onContinue,
                // 只有本页是当前页时才可点：所有页槽常驻组合，否则别的页面点到这块区域会误触退出
                enabled = active,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .graphicsLayer {
                        alpha = ctaV
                        translationY = (1f - ctaV) * 24f * density
                        // 呼吸脉冲：出现后轻微起伏，像在等着被按下
                        val pulse = if (ctaV >= 1f) 1f + 0.012f * sin(phase * 1.2f) else 1f
                        scaleX = pulse
                        scaleY = pulse
                    },
            )
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────
// 播放年度单曲（音量渐入）
// ────────────────────────────────────────────────────────────────────────────

private fun playAnnualSong(
    viewModel: com.sennagiapp.mgaide.viewmodel.MusicViewModel,
    content: AnnualContent,
): Boolean {
    // 桌面直进时播放器可能还没开始连接（initializePlayer 只在 HomeScreen 组合后调）：
    // 这里主动补一次，下一次重试时就会就绪。
    if (!viewModel.mediaControllerReady.value) {
        viewModel.initializePlayer()
        return false
    }
    return runCatching {
        val top = content.summary.topSong ?: return false
        val library: List<com.sennagiapp.mgaide.data.model.MusicItem> = buildList {
            addAll(viewModel.qukuList.value)
            addAll(viewModel.liveList.value)
            addAll(viewModel.sliceList.value)
            addAll(viewModel.materialList.value)
        }
        val target = library.firstOrNull { it.stableKey() == top.songKey }
            ?: library.firstOrNull {
                (it.title ?: "") == top.name && (it.artist ?: "") == top.subtitle
            }
            ?: return false
        viewModel.playMusicFadeIn(target, listOf(target))
        true
    }.getOrDefault(false)
}

// ────────────────────────────────────────────────────────────────────────────
// 返回键
// ────────────────────────────────────────────────────────────────────────────

@Composable
private fun ImmersiveBackGate(enabled: Boolean, onBack: () -> Unit) {
    if (!enabled) return
    val currentOnBack by rememberUpdatedState(onBack)
    val navState = rememberNavigationEventState(NavigationEventInfo.None)
    NavigationBackHandler(
        state = navState,
        isBackEnabled = true,
        onBackCancelled = {},
        onBackCompleted = { currentOnBack() },
    )
    BackHandler(enabled = true) { currentOnBack() }
}

// ────────────────────────────────────────────────────────────────────────────
// 文案与格式
// ────────────────────────────────────────────────────────────────────────────

/**
 * 「6 小时 24 分」：数字保持 64 大字（从 0 计数），单位收小到 24。
 * 2026-12-17 用户「听的最久的一天的下方小时和分字号太大了，可以缩小一些」。
 */
@Composable
private fun ArDuration(
    ms: Long,
    bigSize: Float = 64f,
    bigLine: Float = 72f,
    unitSize: Float = 24f,
    progress: State<Float>? = null,
) {
    val totalMinutes = ms / 60_000L
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    Row(verticalAlignment = Alignment.Bottom) {
        if (hours > 0) {
            ArNumber(
                target = hours, size = bigSize, lineHeight = bigLine, weight = 900,
                groupedFormat = false, progress = progress,
            )
            Spacer(Modifier.width(8.dp))
            ArLabel(
                text = tr("小时", ja = "時間", en = "h", hk = "小時"),
                size = unitSize, lineHeight = 32f, weight = 700, color = ArColor.White90, singleLine = true,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            if (minutes > 0) Spacer(Modifier.width(12.dp))
        }
        if (minutes > 0 || hours == 0L) {
            ArNumber(
                target = minutes, size = bigSize, lineHeight = bigLine, weight = 900,
                groupedFormat = false, progress = progress,
            )
            Spacer(Modifier.width(8.dp))
            ArLabel(
                text = if (hours == 0L) tr("分钟", ja = "分", en = "min", hk = "分鐘") else tr("分", ja = "分", en = "min", hk = "分"),
                size = unitSize, lineHeight = 32f, weight = 700, color = ArColor.White90, singleLine = true,
                modifier = Modifier.padding(bottom = 12.dp),
            )
        }
    }
}

/** 「23 小时 12 分」/「24 小时 40 分」。 */
private fun formatHourMin(ms: Long): String {
    if (ms <= 0L) return "0${tr("分钟", ja = "分", en = " min", hk = "分鐘")}"
    val totalMinutes = ms / 60_000L
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours > 0 && minutes > 0 -> tr("$hours 小时 $minutes 分", ja = "$hours 時間 $minutes 分", en = "${hours}h ${minutes}m", hk = "$hours 小時 $minutes 分")
        hours > 0 -> tr("$hours 小时", ja = "$hours 時間", en = "${hours}h", hk = "$hours 小時")
        else -> tr("$minutes 分钟", ja = "$minutes 分", en = "${minutes}m", hk = "$minutes 分鐘")
    }
}

private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}
