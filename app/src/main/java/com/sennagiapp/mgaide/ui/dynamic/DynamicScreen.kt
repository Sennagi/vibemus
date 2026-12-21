package com.sennagiapp.mgaide.ui.dynamic

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import com.sennagiapp.mgaide.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons



import com.sennagiapp.mgaide.ui.theme.AppIcons
import com.sennagiapp.mgaide.data.dynamic.HanserDynamic
import com.sennagiapp.mgaide.data.dynamic.HanserDynamic.DynamicItem
import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.home.LocalRailContentInset
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import androidx.compose.ui.semantics.Role
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import com.sennagiapp.mgaide.ui.home.playerControlIconTransition
import com.sennagiapp.mgaide.ui.home.rememberPlayerControlPressed
import androidx.compose.runtime.rememberCoroutineScope
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import androidx.compose.ui.graphics.graphicsLayer
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.data.dynamic.DynamicReadStore
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.ui.components.WindowDialogBackGate
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import kotlinx.coroutines.delay

/**
 * 折叠大标题占用的高度（不含状态栏）。
 *
 * 与工具页 [ResourceScreen] 的 `statusBarTopPadding + 112.dp` 同一口径，
 * 让「动态」页内容不压到大标题上。
 */
private val LargeTitleReserve = 112.dp

/**
 * 距离末尾还有这么多个条目时就开始拉下一页。
 *
 * 取 6：瀑布流一屏能放下 6~8 张卡，提前一屏预取做到「滑到底时下一批已经在手里」，
 * 不会出现明显等待。
 */
private const val PrefetchItems = 6

/**
 * 「动态」页内容（2026-11-25 用户要求「旧搜索页改成"动态"，竖向排列Hanser的动态
 * （https://space.bilibili.com/11073/dynamic 和 https://2550505.com/space/1），
 * 卡片样式暂时参考文章推荐页的」）。
 *
 * 2026-11-26 用户「1.横屏页的动态帮我做成如图这种错落卡片式的，手机横屏时是最多两竖列错落，
 * 平板横屏展开左侧栏时是两竖列，收起左侧栏变三竖列」：
 *  · 布局是**错落瀑布流**，列数按**可用宽度**算（可用宽度 = 页面宽度 − 侧栏避让 −
 *    左右内边距）：每列至少 300dp，最多 [MAX_COLUMNS_WIDE] —— 「手机竖屏单列
 *    （2026-12-05 改回）/ 手机横屏两列 / 平板横屏展开侧栏两列、收起侧栏三列」自动成立。
 *
 * 数据来源两个（见 [HanserDynamic]），并发拉取后按时间倒序合并。
 *
 * 2026-12-03 用户「动态那一块为什么不显示所有内容，是 2550505 和哔哩哔哩都返回不了
 * 所有内容还是你没做加载新内容」：是**没做加载**。两个接口都支持翻页，但原来都写死第一页
 * （B 站 `offset=""`、憨社 `page=1`），界面也没有任何加载更多入口，所以永远只有
 * 「B 站 13 条 + 憨社 10 条」。现在改成滚到底自动续拉。
 *
 * 2026-12-11 用户「看得越往下就越卡，前面的内容占用太高了，没有及时释放」：
 * 容器从「Column + verticalScroll 全量组合」换成 **LazyVerticalStaggeredGrid**。
 * 前者滚到 300 条时，300 张卡全在组合树里，每帧都要参与测量/绘制、滚出屏幕也不回收；
 * 后者只组合视口附近的条目，滚出去的自动释放。排版语义（列数、间距、错落、填充优先）
 * 与原来完全一致，成本却从 O(总数) 降到 O(视口)。
 */
@Composable
internal fun DynamicScreen(
    modifier: Modifier = Modifier,
    // 2026-11-26 用户「顶部的搜索去掉，然后换上和我的页一样的上滑才显示出来的
    // miuix 顶部渐进式淡化模糊」：顶栏换成 GlassTopAppBar 后，滚动联动必须由页面
    // 把 nestedScroll 连接交给它，否则 band 永远不出来。
    // 类型是 miuix 的 ScrollBehavior（`MiuixScrollBehavior()` 是它的 Composable 工厂函数，
    // 不是类型名）。
    scrollBehavior: ScrollBehavior,
    listTopPadding: Dp = 0.dp,
    /**
     * 用户是否正在看这一页（2026-12-14 动态未读角标）。
     *
     * 首页 pager 会预组合动态页并触发首屏请求，那时用户并没有在看 ——
     * 已读基线只能在真正进入时建立，未读数也只在进入时清零。
     */
    isCurrentPage: Boolean = false,
    /**
     * 点卡片 → 打开帖子详情（2026-12-14 用户「动态页除了直播以外的单击事件都改成查看帖子详情」）。
     * 参数是被点卡片在**窗口**里的矩形：宿主用它录卡片快照 + 做一镜到底的起点。
     * null = 无宿主（极少数嵌入场景），卡片退回原行为（视频进播放页 / 外链开浏览器）。
     */
    onOpenDetail: ((DynamicItem, androidx.compose.ui.geometry.Rect) -> Unit)? = null,
    /**
     * 正在一镜到底打开详情页的那张卡 id（2026-12-19 用户「动态页的预测性返回有一些老毛病……
     * 预测性返回能看到内容留在原位。这些问题我的页的小组件都没有」）。
     *
     * 与「我的」页小部件的 `mineMorphWidget` 同一口径：被点的那张卡在列表里**原地 alpha 0**，
     * 这样宿主冻整页快照时不会把它拍进去 —— 否则预测性返回把详情页缩小，四周露出的
     * 就是这张「留在原位」的卡片（2026-11-11 专辑速听 / 2026-11-28 音乐库方块同款反馈）。
     * null = 没有正在打开的详情，所有卡照常画。
     */
    morphingItemId: String? = null,
) {
    // 2026-12-11 信息流性能：用 SnapshotStateList 而不是 `var items by mutableStateOf<List>`。
    // 续拉时原地 addAll，只有新增尾部参与组合；换成 `items = items + added` 会换 List 实例，
    // 整列 100+ 张卡全部重新组合，那一帧必掉。
    val items = remember { androidx.compose.runtime.mutableStateListOf<DynamicItem>() }
    var isLoading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    // B 站那一路的失败原因（2026-12-09 用户「我的哔哩哔哩动态怎么看不到了」）：
    // 原来 B 站挂掉、憨社有数据时界面完全不吭声，用户以为整页正常。
    var biliError by remember { mutableStateOf<String?>(null) }
    // 抖音那一路的失败原因（2026-12-14 接入）；未配置 Cookie 时恒为 null
    var douyinError by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    // 续拉状态：cursor 为下一页游标（两边都到底时 exhausted 为 true）
    var cursor by remember { mutableStateOf(HanserDynamic.Cursor()) }
    var isLoadingMore by remember { mutableStateOf(false) }
    // 连续「拉到内容但全是重复」的页数，见续拉末尾的注释。首屏/下拉刷新时归零。
    var emptyStreak by remember { mutableIntStateOf(0) }
    // 下拉刷新（2026-12-09 用户「动态页加一下下拉刷新」）：
    // 与首屏 isLoading 分开两个状态 —— 下拉时列表要留在原位（不能整块换成转圈），
    // 刷新头由 miuix PullToRefresh 自己画在内容之上。
    var isRefreshing by remember { mutableStateOf(false) }
    val pullState = top.yukonga.miuix.kmp.basic.rememberPullToRefreshState()
    // 下拉刷新的协程作用域：必须在 remember 里拿，onRefresh 回调里没法直接 launch。
    val refreshScope = androidx.compose.runtime.rememberCoroutineScope()
    // 2026-12-15 里外联动：compose 读一次共享快照状态——详情页写了新的点赞态/点赞数
    // （likeStateOverlay / likeCountOverlay），列表能感知并重组对应卡片；
    // 顺序列表项自己也会读 map，双保险。
    val likeFeedTick = HanserDynamic.likeFeedVersion.intValue
    // 2026-12-11 用户「看得越往下就越卡，前面的内容占用太高了，没有及时释放」：
    // 瀑布流从「Column + verticalScroll 全量组合」换成 LazyVerticalStaggeredGrid。
    // 原来 100+ 张卡全部在组合树里，滚动每帧都要参与测量/绘制，且滚出屏幕也不回收；
    // Lazy 版本只组合视口附近的条目，滚出去的自动释放。
    val gridState = rememberLazyStaggeredGridState()

    // ── 直播卡片（2026-12-14 用户「在动态页新增直播卡片，直播了之后可以在那里置顶显示，
    // 点击可以跳转到直播间，预览卡片要和直播提醒弹窗一样直接可以看到直播画面」）──
    // 状态与首页直播提醒同源（BiliLiveRepository），null = 未开播或还没查到。
    // 不做轮询：首屏 / 下拉刷新 / 续拉时各查一次足够 —— 用户停在页面等开播不是这个页面的用法。
    var liveStatus by remember { mutableStateOf<com.sennagiapp.mgaide.data.repository.BiliLiveRoomStatus?>(null) }
    val appCtx = androidx.compose.ui.platform.LocalContext.current.applicationContext

    // 需要登录的平台卡片（2026-12-16 用户「没登录毛怪俱乐部账户时动态页顶部没有显示要求
    // 用户登录对应平台的卡片」）：原实现只看 LoginExpiredRegistry（只有过期事件才登记），
    // 从未登录过的平台永远不会出现在卡片里。这里把「未登录/未绑定」也纳入判定：
    // - 毛怪俱乐部：非毛吧账号（未登录 / 模拟身份 / 预置账号）→ 需要登录
    // - 哔哩哔哩 / 抖音：无登录态 → 需要登录
    // - 网易云不与动态内容相关，只在登录失效时展示
    // 各第三方登录态不是 Compose 状态，页面恢复（从账号页返回）或切回本页时重读。
    val appVm = com.sennagiapp.mgaide.MGAideApplication.instance.sharedMusicViewModel
    val mgProfile by appVm.mgProfile.collectAsState()
    val simulatedProfile by appVm.simulatedProfile.collectAsState()
    var authRefreshTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) authRefreshTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val expiredPlatforms = com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.expiredPlatforms()
    val biliUnbound = remember(authRefreshTick, mgProfile?.uid) {
        runCatching { com.sennagiapp.mgaide.data.bili.BiliAuth.session(appCtx) }.getOrNull() == null
    }
    val douyinUnbound = remember(authRefreshTick, mgProfile?.uid) {
        !com.sennagiapp.mgaide.data.douyin.DouyinAuth.isConfigured(appCtx)
    }
    // 毛怪俱乐部：非毛吧账号（未登录 / 模拟身份 / 预置账号），或毛吧账号但本地 token
    // 缺失/已过期（Cookie 不可用）→ 需要登录，与账号页置灰/重登口径一致
    val hanserUnbound = remember(authRefreshTick, mgProfile?.uid, simulatedProfile?.uid) {
        val p = mgProfile
        val maoba = p != null && simulatedProfile == null &&
            com.sennagiapp.mgaide.data.account.PresetAccounts.isPresetUid(p.uid).not() &&
            com.sennagiapp.mgaide.data.account.PresetAccounts.findByUid(appCtx, p.uid) == null
        if (!maoba) return@remember true
        val prefs = appCtx.getSharedPreferences(
            com.sennagiapp.mgaide.data.local.PrefsFiles.Auth,
            android.content.Context.MODE_PRIVATE,
        )
        runCatching { HanserDynamic.mgTokenFromPrefs(prefs) }.getOrNull().isNullOrBlank()
    }
    val platformsNeedingLogin = buildList {
        if ("bili" in expiredPlatforms || biliUnbound) add("bili")
        if ("netease" in expiredPlatforms) add("netease")
        if ("douyin" in expiredPlatforms || douyinUnbound) add("douyin")
        if ("hanser" in expiredPlatforms || hanserUnbound) add("hanser")
    }
    val hasExpiredPlatform = platformsNeedingLogin.any { it in expiredPlatforms }

    // 毛怪俱乐部 Cookie 可用性检测（2026-12-16）：动态页这样在进入/回到页面时主动重检 token，
    // 登录态已失效立即登记 LoginExpiredRegistry（顶部卡片 / 账号页重登按钮随之出现）。
    LaunchedEffect(authRefreshTick, mgProfile?.uid, simulatedProfile?.uid) {
        val p = mgProfile
        val maoba = p != null && simulatedProfile == null &&
            com.sennagiapp.mgaide.data.account.PresetAccounts.isPresetUid(p.uid).not() &&
            com.sennagiapp.mgaide.data.account.PresetAccounts.findByUid(appCtx, p.uid) == null
        if (!maoba) {
            com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.clear("hanser")
            return@LaunchedEffect
        }
        val prefs = appCtx.getSharedPreferences(
            com.sennagiapp.mgaide.data.local.PrefsFiles.Auth,
            android.content.Context.MODE_PRIVATE,
        )
        val token = runCatching { HanserDynamic.mgTokenFromPrefs(prefs) }.getOrNull()
        if (token.isNullOrBlank()) {
            com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.markExpired("hanser")
        } else {
            when (HanserDynamic.checkMgTokenValid(token)) {
                true -> com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.clear("hanser")
                false -> com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.markExpired("hanser")
                null -> Unit
            }
        }
    }

    val biliLiveRepo = remember {
        com.sennagiapp.mgaide.data.repository.BiliLiveRepository(
            com.sennagiapp.mgaide.data.network.AppHttp.client
        )
    }
    val biliLiveUid = remember(appCtx) {
        appCtx.getSharedPreferences(
            com.sennagiapp.mgaide.service.BiliLiveMonitorService.PrefsName,
            android.content.Context.MODE_PRIVATE
        ).getString(com.sennagiapp.mgaide.service.BiliLiveMonitorService.KeyUid, null)
            .orEmpty().trim().ifBlank { "11073" }
    }
    suspend fun refreshLiveStatus() {
        val uid = biliLiveUid.toLongOrNull() ?: return
        if (uid <= 0L) return
        liveStatus = runCatching { biliLiveRepo.fetchRoomStatus(uid) }.getOrNull()
            ?.takeIf { it.liveStatus == 1 || it.liveStatus == 2 }
    }

    // 2026-12-18 用户「现在加多一个判断，当直播监听打开且监听 UID 是 11073 时，下面这张卡不用显示」：
    // 动态接口里的「直播中」卡（liveRoomId > 0）与置顶直播监听卡是同一场直播的两种来源；
    // 监听已打开且监听对象就是 Hanser（UID 11073）时，置顶 LiveCard 已经够用，列表里那张重复的
    // 直播卡直接不画。口径同首页 / 直播监控页：KeyMonitorEnabled 是用户意图开关，UID 缺省按 11073 算。
    val biliLivePrefs = remember(appCtx) {
        appCtx.getSharedPreferences(
            com.sennagiapp.mgaide.service.BiliLiveMonitorService.PrefsName,
            android.content.Context.MODE_PRIVATE
        )
    }
    var liveMonitorEnabled by remember {
        mutableStateOf(biliLivePrefs.getBoolean(com.sennagiapp.mgaide.service.BiliLiveMonitorService.KeyMonitorEnabled, false))
    }
    var liveMonitorUid by remember { mutableStateOf(biliLiveUid) }
    DisposableEffect(biliLivePrefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            when (key) {
                com.sennagiapp.mgaide.service.BiliLiveMonitorService.KeyMonitorEnabled ->
                    liveMonitorEnabled = p.getBoolean(com.sennagiapp.mgaide.service.BiliLiveMonitorService.KeyMonitorEnabled, false)
                com.sennagiapp.mgaide.service.BiliLiveMonitorService.KeyUid ->
                    liveMonitorUid = p.getString(com.sennagiapp.mgaide.service.BiliLiveMonitorService.KeyUid, null)
                        .orEmpty().trim().ifBlank { "11073" }
            }
        }
        biliLivePrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { biliLivePrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val hideMonitoredLiveCard = liveMonitorEnabled && liveMonitorUid == "11073"

    // 把登录态的 SESSDATA 交给数据层（2026-12-09 修「B 站动态看不到」）：
    // 匿名请求被风控软拦（code=0 但 items 空）的概率很高，带上登录态明显好转。
    // 每次加载前重新取一遍 —— 用户可能在应用里刚扫码登录 / 退出登录。
    val appContext = androidx.compose.ui.platform.LocalContext.current.applicationContext

    /**
     * 拉第一页并重置游标。
     *
     * @param showFullLoading true = 首屏 / 重试（整块转圈，列表清空）；
     *   false = 下拉刷新（列表留在原位，只有刷新头转）。
     */
    suspend fun loadFirstPage(showFullLoading: Boolean) {
        if (showFullLoading) isLoading = true
        error = null
        biliError = null
        douyinError = null
        cursor = HanserDynamic.Cursor()
        emptyStreak = 0
        // 数据层是单例、不持有 Context，登录态由这里注入
        HanserDynamic.sessData = runCatching {
            com.sennagiapp.mgaide.data.bili.BiliAuth.session(appContext)?.sessData
        }.getOrNull()
        // 抖音（2026-12-14 方案 1）：有 Cookie 才请求；没有就把抖音游标置空，数据层静默跳过
        val douyinCookie = runCatching {
            com.sennagiapp.mgaide.data.douyin.DouyinAuth.cookie(appContext)
        }.getOrNull()
        val douyinEnabled = !douyinCookie.isNullOrBlank()
        HanserDynamic.douyinCookie = douyinCookie?.takeIf { douyinEnabled }
        // 2026-12-15 已点赞对齐：毛怪帖子列表带 token 才返回真实 liked（匿名恒 false）
        HanserDynamic.mgToken = runCatching {
            HanserDynamic.mgTokenFromPrefs(appContext.getSharedPreferences(
                com.sennagiapp.mgaide.data.local.PrefsFiles.Auth, android.content.Context.MODE_PRIVATE
            ))
        }.getOrNull()
        val firstCursor = if (douyinEnabled) HanserDynamic.Cursor() else HanserDynamic.Cursor(douyinCursor = null)
        // 直播状态与动态并发拉；任一失败不影响另一个
        val result = coroutineScope {
            val liveDeferred = async { refreshLiveStatus() }
            // 数据层已把各路的失败原因带出来（只有全部拿不到内容时才非空），
            // 这里不再用 runCatching 兜——否则失败会被吞成「暂无动态」。
            val page = runCatching { HanserDynamic.load(firstCursor) }.getOrElse { e ->
                HanserDynamic.Page(
                    items = emptyList(),
                    next = HanserDynamic.Cursor(null, null, null),
                    error = e.message ?: tr("网络请求失败", ja = "通信に失敗しました", en = "Request failed", hk = "網絡請求失敗"),
                )
            }
            runCatching { liveDeferred.await() }
            page
        }
        items.clear()
        items.addAll(result.items)
        error = result.error
        biliError = result.biliError
        douyinError = result.douyinError
        // 抖音登录失效（2026-12-15 用户口径：改为动态页顶部失效平台卡片展示，不再弹窗）：
        // 只要抖音这一路吐出的失败是「登录失效」，就清掉登录态并登记进 LoginExpiredRegistry，
        // 由列表顶部的「绑定平台已失效」卡片展示（B 站 / 网易云失效同样登记在那里）。
        if (result.douyinAuthExpired) {
            com.sennagiapp.mgaide.data.douyin.DouyinAuth.clear(appContext)
            com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.markExpired(HanserDynamic.PLATFORM_DOUYIN)
        }
        val nextCursor = result.next
        cursor = if (result.douyinAuthExpired) nextCursor.copy(douyinCursor = null) else nextCursor
        if (showFullLoading) isLoading = false
        // 未读角标（2026-12-14）：正在看 → 这一屏记为已读；否则只算数量给底栏
        if (isCurrentPage) {
            DynamicReadStore.markAllRead(result.items)
        } else {
            DynamicReadStore.onFirstPageLoaded(result.items)
        }
    }

    // 2026-12-15 用户「动态页的列表直接能够触发点赞，抖音的点下去后提示抖音需要自行在 app 内点赞」：
    // 在途集合按动态 id 去抖，避免连点连发请求。
    val likeSendingIds = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateMapOf<String, Boolean>() }
    val likeScope = androidx.compose.runtime.rememberCoroutineScope()
    fun onToggleLike(raw: DynamicItem) {
        val currentLiked = HanserDynamic.likedOverlayOf(raw.id) ?: raw.liked
        val currentCount = (HanserDynamic.likeCountOverlayOf(raw.id) ?: raw.likeCount).coerceAtLeast(0)
        if (likeSendingIds[raw.id] == true) return
        if (raw.source == HanserDynamic.PLATFORM_DOUYIN) {
            android.widget.Toast.makeText(
                appContext,
                tr("抖音需在抖音 App 内点赞", ja = "Douyin のいいねは Douyin アプリ内で行ってください", en = "Like on Douyin inside the Douyin app", hk = "抖音要喺抖音 App 內讚好"),
                android.widget.Toast.LENGTH_SHORT,
            ).show()
            return
        }
        val nextLiked = !currentLiked
        val nextCount = currentCount + if (nextLiked) 1 else -1
        // 乐观更新：回执写进共享快照，列表与详情页同时亮/计数 +1
        HanserDynamic.rememberLikeState(raw.id, nextLiked, nextCount)
        likeSendingIds[raw.id] = true
        likeScope.launch {
            val result = HanserDynamic.likeDynamic(
                context = appContext,
                source = raw.source,
                dynId = raw.id,
                authorUid = raw.authorUid,
                nextLiked = nextLiked,
            )
            when (result) {
                HanserDynamic.LikeResult.SUCCESS -> Unit
                HanserDynamic.LikeResult.UNSUPPORTED_DOUYIN -> {
                    HanserDynamic.rememberLikeState(raw.id, currentLiked, currentCount)
                    android.widget.Toast.makeText(
                        appContext,
                        tr("抖音需在抖音 App 内点赞", ja = "Douyin のいいねは Douyin アプリ内で行ってください", en = "Like on Douyin inside the Douyin app", hk = "抖音要喺抖音 App 內讚好"),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
                HanserDynamic.LikeResult.NEED_BILI_LOGIN -> {
                    HanserDynamic.rememberLikeState(raw.id, currentLiked, currentCount)
                    android.widget.Toast.makeText(
                        appContext,
                        tr("请先登录 B 站", ja = "先に Bilibili にログインしてください", en = "Sign in to bilibili first", hk = "請先登入 B 站"),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
                HanserDynamic.LikeResult.NEED_MG_LOGIN -> {
                    HanserDynamic.rememberLikeState(raw.id, currentLiked, currentCount)
                    android.widget.Toast.makeText(
                        appContext,
                        tr("请先登录毛怪俱乐部账号", ja = "先に MGクラブ にログインしてください", en = "Sign in to MG Club first", hk = "請先登入毛怪俱樂部帳號"),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
                HanserDynamic.LikeResult.MG_EXPIRED -> {
                    HanserDynamic.rememberLikeState(raw.id, currentLiked, currentCount)
                    android.widget.Toast.makeText(
                        appContext,
                        tr("毛怪俱乐部登录已过期，请重新登录", ja = "MGクラブのログインの有効期限が切れました。再度ログインしてください", en = "MG Club sign-in expired. Please sign in again.", hk = "毛怪俱樂部登入已過期，請重新登入"),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
                HanserDynamic.LikeResult.FAILED -> {
                    HanserDynamic.rememberLikeState(raw.id, currentLiked, currentCount)
                    android.widget.Toast.makeText(
                        appContext,
                        tr("点赞失败", ja = "いいねに失敗しました", en = "Failed to like", hk = "點讚失敗"),
                        android.widget.Toast.LENGTH_SHORT,
                    ).show()
                }
            }
            likeSendingIds.remove(raw.id)
        }
    }

    /** 首屏刷新 / 重试：清空列表重新从第一页拉。 */
    LaunchedEffect(refreshKey) {
        loadFirstPage(showFullLoading = true)
    }

    // ── 未读角标与首次提醒（2026-12-14 用户「除了第一次使用时不买点进行提醒，看了一次之后
    // 就要记录，下一次打开时如果动态页有帖子更新，底栏就要显示对应数量」）──
    //
    // 进入页面时：列表可能早在预组合期间就加载好了，那一刻走的是「只算数量」分支，
    // 所以这里要补一次「标为已读」；列表为空时 markAllRead 不动旧基线，等加载完再标。
    var showUnreadGuide by remember { mutableStateOf(false) }
    LaunchedEffect(isCurrentPage) {
        if (!isCurrentPage) {
            showUnreadGuide = false
            return@LaunchedEffect
        }
        // 切回本页时重读第三方登录态（从账号页登录/退出后返回也要刷新卡片）
        authRefreshTick++
        if (items.isNotEmpty()) DynamicReadStore.markAllRead(items)
        delay(600)
        if (!DynamicReadStore.guideShown.value) showUnreadGuide = true
    }
    val guideDismiss: () -> Unit = {
        showUnreadGuide = false
        DynamicReadStore.markGuideShown()
    }
    MgaideWindowDialog(
        show = showUnreadGuide,
        title = tr("动态更新提醒", ja = "動態の更新通知", en = "Dynamic updates", hk = "動態更新提醒"),
        summary = tr(
            "Hanser 有新动态时，底栏会显示数量。",
            ja = "Hanser の新しい動態があると、下部バーに件数が表示されます。",
            en = "The bottom bar shows a count when Hanser posts something new.",
            hk = "Hanser 有新動態時，底欄會顯示數量。"
        ),
        onDismissRequest = guideDismiss,
    ) {
        WindowNavigationEventBridge()
        WindowDialogBackGate(onDismissRequest = guideDismiss)
        MiuixIndicationProvider {
            MgDialogTextButton(
                text = tr("知道了", ja = "わかった", en = "Got it", hk = "知道了"),
                modifier = Modifier.fillMaxWidth(),
                onClick = guideDismiss,
                role = GlassDialogButtonRole.Primary,
            )
        }
    }

    /**
     * 滚到接近底部时续拉下一页。
     *
     * 判据是**最后一个可见条目的索引**：`lastVisible >= total - [PrefetchItems]` 就开始拉，
     * 让用户在还没看到底时就先把下一批拿到。首屏不满一屏时 `lastVisible` 直接等于末尾，
     * 天然满足条件，会自动连拉几页把屏铺满，不需要额外特判。
     *
     * 2026-12-11 换成 LazyVerticalStaggeredGrid 后，`snapshotFlow` 仍保留 —— 不能把
     * 布局状态当 `LaunchedEffect` 的 key：布局状态一变 effect 就重启，**正在进行的
     * 续拉协程被取消**，请求发出去了却拿不到结果，UI 上就是「滑到底什么都没发生」。
     */
    LaunchedEffect(gridState, cursor, isLoading, isRefreshing) {
        if (isLoading || isRefreshing || cursor.exhausted) return@LaunchedEffect
        snapshotFlow {
            val info = gridState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            val total = info.totalItemsCount
            // 只在「能否续拉」这个结论翻转时才发信号，避免滚动中每一像素都触发
            total > 0 && last >= total - PrefetchItems
        }
            .distinctUntilChanged()
            .collect { atBottom ->
                if (!atBottom) return@collect
                child@ run {
                    if (isLoadingMore || cursor.exhausted || items.isEmpty()) return@run
                    // 续拉同样带着登录态（用户可能刚在应用里登录）
                    HanserDynamic.sessData = runCatching {
                        com.sennagiapp.mgaide.data.bili.BiliAuth.session(appContext)?.sessData
                    }.getOrNull()
                    HanserDynamic.douyinCookie = runCatching {
                        com.sennagiapp.mgaide.data.douyin.DouyinAuth.cookie(appContext)
                    }.getOrNull()
                    HanserDynamic.mgToken = runCatching {
                        HanserDynamic.mgTokenFromPrefs(appContext.getSharedPreferences(
                            com.sennagiapp.mgaide.data.local.PrefsFiles.Auth, android.content.Context.MODE_PRIVATE
                        ))
                    }.getOrNull()
                    val cur = cursor
                    isLoadingMore = true
                    val result = runCatching { HanserDynamic.load(cur) }.getOrElse { e ->
                        HanserDynamic.Page(
                            items = emptyList(),
                            next = cur,
                            error = e.message ?: tr("网络请求失败", ja = "通信に失敗しました", en = "Request failed", hk = "網絡請求失敗"),
                        )
                    }
                    if (result.douyinAuthExpired) {
                        com.sennagiapp.mgaide.data.douyin.DouyinAuth.clear(appContext)
                        com.sennagiapp.mgaide.data.auth.LoginExpiredRegistry.markExpired(HanserDynamic.PLATFORM_DOUYIN)
                    }
                    // 按 id 去重：两边翻页时 B 站偶发把同一条塞在相邻页（置顶动态尤其明显）
                    val existing = items.mapTo(HashSet()) { it.id }
                    val added = result.items.filter { existing.add(it.id) }
                    // 2026-12-11 信息流性能：`items = items + added` 每次都会换一个全新的
                    // List 实例，等于把整个列表标脏 —— 已挂在屏幕上的 100+ 张卡全部重新
                    // 组合一遍，续拉那一瞬间必掉帧。用 SnapshotStateList 原地 addAll，
                    // 只有新增的尾部会组合（配合上面的 key(item.id)，已有卡片直接复用）。
                    items.addAll(added)
                    // 2026-12-09 用户「动态页上滑想查看更多内容时那个加载圈会一直转但是没显示出新内容」：
                    //
                    // 真因是**死循环**。原来这里无条件 `cursor = result.next`，而憨社（2550505）的
                    // 游标只在「本页返回 < 10 条」时才置 null。接口若持续返回满 10 条、但内容全被
                    // id 去重挡掉（B 站相邻页重叠、或憨社翻页回到旧数据），added 就是空 ——
                    // 列表不变，可 effect 的 key（cursor）变了，于是又拉一次，一圈接一圈。
                    //
                    // 2026-12-11 第二处修正：原来还有一道「本页一条新增都没有 → 两边都判到底」，
                    // 那道闸把两个来源的进度**绑死**在一起 —— B 站那一路失败时，憨社这页若恰好
                    // 是重复内容，added 为空就把 B 站游标也清成 null，B 站那边永远不再翻页。
                    // 现在只按游标推进判断，各走各的；真到底了数据层自己会给 null。
                    cursor = if (result.next == cur) {
                        HanserDynamic.Cursor(null, null, null)
                    } else {
                        // 连续 3 页零新增才收尾，防止游标一直推进但内容全是旧的
                        val stall = added.isEmpty()
                        emptyStreak = if (stall) emptyStreak + 1 else 0
                        if (stall && emptyStreak >= 3) HanserDynamic.Cursor(null, null, null) else result.next
                    }
                    isLoadingMore = false
                }
            }
    }

    // 直播监听已开且监听的是 Hanser 时，动态接口里的「直播中」卡不再展示（置顶 LiveCard 已代表）
    val visibleItems by remember {
        derivedStateOf { if (hideMonitoredLiveCard) items.filter { it.liveRoomId <= 0L } else items }
    }

    val railInset = LocalRailContentInset.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val horizontalPadding = 12.dp
        val gap = 8.dp
        val usable = maxWidth - railInset - horizontalPadding * 2
        // 2026-12-05 用户「手机竖屏时的动态页还是改回单列吧」：
        // 撤掉 2026-11-30 的「手机一律 2 列」特例，恢复统一公式 ——
        // 竖屏可用宽 ~369dp ÷ 300dp 只算得出 1 列（单列文章卡），
        // 手机横屏 ~760dp 仍是 2 列、平板维持原规则。
        val columnCount = (usable / MIN_COLUMN_WIDTH).toInt().coerceIn(1, MAX_COLUMNS_WIDE)
        // 列宽足够窄（手机竖屏 ~165dp）时用小红书版式：整卡顶部全出血图 + 图上文下；
        // 宽列（平板）保留原来的「文章卡」版式（16dp 内边距 + 4:3 固定封面）。
        val compactCard = usable / columnCount < 220.dp

        MiuixIndicationProvider {
            // 下拉刷新（2026-12-09 用户「动态页加一下下拉刷新」）。
            //
            // ⚠️ 8.6.706 修正「下拉刷新没做」：回弹层必须挂在 **PullToRefresh 外面**。
            //
            // 8.6.704 原来把顺序写成「PullToRefresh(外) → bounceOverscroll(中) →
            // verticalScroll(内)」，心想「夹在中间就没事」—— 这是错的，用户装到手机上
            // 下拉只有回弹、从不刷新。根因在 nestedScroll 的 onPostScroll 分发方向是
            // **从内到外**：verticalScroll 滚到顶后剩余位移先到回弹层，而
            // `BounceOverscroll` 的实现是 `return available`（把它声明成"我吃了一部分"），
            // 于是 PullToRefresh 的连接收到的永远是 0，攒不够阈值，刷新头压根不出现。
            //
            // 正确顺序（MineScreen 2026-12-08 已经踩过并写在注释里）：
            //   verticalScroll（内）→ PullToRefresh（中，先取走下拉位移）
            //     → bounceOverscroll（外，剩下的才轮到回弹）
            // 所以 bounceOverscroll 挂在这个 Box 上，PullToRefresh 在它里面。
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .bounceOverscroll(),
            ) {
            top.yukonga.miuix.kmp.basic.PullToRefresh(
                isRefreshing = isRefreshing,
                onRefresh = {
                    if (!isRefreshing) {
                        isRefreshing = true
                        refreshScope.launch {
                            loadFirstPage(showFullLoading = false)
                            // 动画至少走完一个来回：请求太快时刷新头会一闪而过，很脏。
                            kotlinx.coroutines.delay(420)
                            isRefreshing = false
                        }
                    }
                },
                modifier = Modifier.fillMaxSize(),
                pullToRefreshState = pullState,
                // 刷新头落点只由 contentPadding.top 决定（miuix 是
                // `RefreshHeader(offset(y = contentPadding.calculateTopPadding()))`）。
                // 本页顶部是「状态栏 + 折叠大标题」，所以这里必须与内容同一让位，
                // 否则指示器会被钉在状态栏里、压在大标题上。
                contentPadding = PaddingValues(
                    top = listTopPadding + statusBarTop + LargeTitleReserve,
                    bottom = 120.dp,
                ),
                // 传顶栏滚动行为：指示器按折叠高度下沉，落在大标题条下面
                // （与音频页同一做法，反编译确认过）。
                topAppBarScrollBehavior = scrollBehavior,
                refreshTexts = listOf(
                    tr("下拉刷新", ja = "引いて更新", en = "Pull to refresh", hk = "下拉重新整理"),
                    tr("松手刷新", ja = "離して更新", en = "Release to refresh", hk = "鬆手重新整理"),
                    tr("刷新中…", ja = "更新中…", en = "Refreshing…", hk = "重新整理緊…"),
                    tr("已刷新", ja = "更新しました", en = "Refreshed", hk = "已重新整理"),
                ),
            ) {
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    MgInfiniteProgressIndicator()
                }
            } else if (visibleItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = error?.let { tr("加载失败：$it", ja = "読み込みに失敗：$it", en = "Failed to load: $it", hk = "載入失敗：$it") } ?: tr("暂无动态", ja = "アクティビティはありません", en = "No activity", hk = "暫無動態"),
                            fontSize = 14.sp,
                            color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = tr("重试", ja = "再試行", en = "Retry", hk = "重試"),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = MiuixTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(percent = 50))
                                .clickable { refreshKey++ }
                                .padding(horizontal = 24.dp, vertical = 10.dp),
                        )
                    }
                }
            } else {
                // ⚠️ modifier 从外到内生效：nestedScroll 必须在 grid 之前，
                // 滚动事件才会先经顶栏折叠逻辑、再进真正的滚动容器。
                // 2026-11-30 用户「动态页帮我加水折叠标题和渐进式顶栏模糊，就像工具页一样」：
                // 原来写反了（滚动容器在外、nestedScroll 在内），滚动全被内层吃掉，
                // scrollBehavior 累积不到 contentOffset，于是顶栏 band 永远不浮出来、
                // 大标题也不会折叠。
                // 注意：bounceOverscroll 已上移到外层 Box，这里不再挂（挂这里会吃掉下拉位移）。
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(columnCount),
                    state = gridState,
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(scrollBehavior.nestedScrollConnection),
                    // 内容让开侧栏（主壳连续值）；页面背景仍整屏，
                    // 所以侧栏底部透出的是本页内容。
                    // 顶部让开「状态栏 + 折叠大标题」——与工具页（ResourceScreen）
                    // 的 `statusBarTopPadding + 112.dp` 同一口径。
                    // ⚠️ 下拉刷新的 contentPadding 已给了同样的 top，这里不再叠加
                    // （给了会让内容掉到标题条下面一大截）。
                    contentPadding = PaddingValues(
                        start = railInset + horizontalPadding,
                        end = horizontalPadding,
                        top = listTopPadding + statusBarTop + LargeTitleReserve,
                        bottom = 120.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalItemSpacing = gap,
                ) {
                    // 顶部提示区（平台登录卡片 / 直播卡片 / 来源失败提示）全部收进**同一个固定槽位**。
                    // 2026-12-16 用户「时不时切过去会有如图的堆叠问题」：原先是 4 个各自条件组合的
                    // 置顶 item —— 进入页面后这些状态是异步出来的（Cookie 校验 / 拉直播状态 / 首屏
                    // 重试），在用户停在顶部时于 index 0 处「插入新条目」会让 LazyStaggeredGrid
                    // 按 key 锚定住原先的第一张卡，把新条目摆到 contentPadding 上方（大标题底下），
                    // 表现为卡片压在大标题上。固定 key 的单一槽位只是**高度变化**，锚点不变，
                    // 内容自然从标题下方展开。
                    item(span = StaggeredGridItemSpan.FullLine, key = "dynamic_top_banners") {
                        val hasBiliError = biliError != null
                        val hasDouyinError = douyinError != null
                        if (platformsNeedingLogin.isNotEmpty() || liveStatus != null ||
                            hasBiliError || hasDouyinError
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(gap),
                            ) {
                                // 需要登录的平台卡片（2026-12-15 失效平台卡片；2026-12-16 扩展为
                                // 未登录/未绑定平台同样展示）：放在列表最顶部、全宽。
                                if (platformsNeedingLogin.isNotEmpty()) {
                                    ExpiredPlatformsBanner(
                                        platforms = platformsNeedingLogin,
                                        hasExpired = hasExpiredPlatform,
                                    )
                                }
                                // 直播卡片置顶（2026-12-14）：开播中才出现，全宽，预览直接播画面
                                liveStatus?.let { live ->
                                    LiveCard(live = live)
                                }
                                // B 站那一路挂了、憨社还有数据时，置顶一条可见提示。
                                // 2026-12-09 用户「我的哔哩哔哩动态怎么看不到了」：原来这种情况完全不吭声，
                                // 用户只看到憨社那几条，以为 B 站动态本来就没了。
                                if (hasBiliError) {
                                    SourceFailedBanner(
                                        title = tr(
                                            "哔哩哔哩动态没加载出来",
                                            ja = "bilibili の動態を読み込めませんでした",
                                            en = "Couldn't load bilibili activity",
                                            hk = "嗶哩嗶哩動態載入唔到",
                                        ),
                                        message = biliError.orEmpty(),
                                        onRetry = { refreshKey++ },
                                    )
                                }
                                // 抖音那一路挂了（2026-12-14 接入）：只在配置了 Cookie 且请求失败时出现
                                if (hasDouyinError) {
                                    SourceFailedBanner(
                                        title = tr(
                                            "抖音动态没加载出来",
                                            ja = "Douyin の動態を読み込めませんでした",
                                            en = "Couldn't load Douyin activity",
                                            hk = "抖音動態載入唔到",
                                        ),
                                        message = douyinError.orEmpty(),
                                        onRetry = { refreshKey++ },
                                    )
                                }
                            }
                        }
                    }
                    // 填充优先由 grid 自己保证：新条目会放进**当前最矮的列**，
                    // 不再需要原来手写的估算高度分配（2026-12-11 用户「左边堆了三张卡片了，
                    // 右侧竟然一张都没有」就是轮转分配造成的，这次换 grid 一并解决）。
                    // key = item.id：续拉时只在尾部增长，已有卡片复用不重新组合。
                    items(items = visibleItems, key = { it.id }) { raw ->
                        // 2026-12-15 已点赞对齐：详情页点过赞后本地回执覆盖列表旧状态（列表不重新请求也能对上）
                        val overlay = HanserDynamic.likedOverlayOf(raw.id)
                        // 2026-12-15 里外联动：点赞数也读详情页回写的真实数（点完 +1 / 取消 -1），
                        // 不能只联动拇指高亮、数量还停在接口旧值。
                        val countOverlay = HanserDynamic.likeCountOverlayOf(raw.id)
                        val item = raw.copy(
                            liked = overlay ?: raw.liked,
                            likeCount = countOverlay ?: raw.likeCount,
                        )
                        // 2026-12-18 动态接口返回的「直播中」卡（带 live_rcmd.live_play_info）：
                        // 没有直播中胶囊时它只是一张带封面的普通卡，分不清是直播还是普通动态。
                        val liveRoomId = item.liveRoomId
                        // 窄列 → 小红书版式（图占满卡顶、圆角只在图上）
                        DynamicCard(
                            item = item,
                            compact = compactCard,
                            liveRoomId = liveRoomId,
                            onOpenDetail = onOpenDetail,
                            onLike = { onToggleLike(raw) },
                            // 正在打开详情的那张卡原地隐藏（见 morphingItemId 说明）
                            morphing = morphingItemId != null && morphingItemId == item.id,
                        )
                    }
                    // 读到版本号让本列表订阅回执变化：详情页写回执后列表即时重组（静态引用避免未使用告警）
                    @Suppress("UNUSED_EXPRESSION")
                    HanserDynamic.likeFeedVersion.intValue
                    // 底部状态行：续拉中转圈、到底了明说一句。
                    // 不做成「点击加载」按钮 —— 用户的口径是「不显示所有内容」，
                    // 自动续拉才是要的效果。
                    if (isLoadingMore) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(72.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                MgInfiniteProgressIndicator()
                            }
                        }
                    } else if (cursor.exhausted) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = tr(
                                        "没有更多了",
                                        ja = "これ以上ありません",
                                        en = "No more",
                                        hk = "沒有更多了",
                                    ),
                                    fontSize = 13.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                )
                            }
                        }
                    }
                }
            }
            }   // PullToRefresh
            }   // 外层 Box（承载 bounceOverscroll，必须在 PullToRefresh 外面）
        }
    }
}

/** 单列的最小宽度：小于它就减一列（300dp 时三列在平板横屏仍能放下 4 行标题）。 */
private val MIN_COLUMN_WIDTH = 300.dp

/**
 * 某一路来源失败时的置顶提示条（2026-12-09 用户「我的哔哩哔哩动态怎么看不到了」）。
 *
 * 只在「其它来源有数据、这一路失败」时出现 —— 全部失败走整页空态，不重复提示。
 * 文案不写内部错误码，只说明现象和动作；错误详情留在日志里。
 * 2026-12-14 抖音接入后由 B 站专用泛化为通用：标题由调用方传入。
 */
@Composable
private fun SourceFailedBanner(title: String, message: String, onRetry: () -> Unit) {
    Card(
        cornerRadius = 14.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                // 错误原文只在非空时补一行小字，便于用户反馈时对照
                if (message.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = message,
                        fontSize = 11.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = tr("重试", ja = "再試行", en = "Retry", hk = "重試"),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}

/** 宽屏（平板横向）最多三列 —— 用户口径「收起左侧栏变三竖列」。 */
private const val MAX_COLUMNS_WIDE = 3

/**
 * 失效的绑定平台卡片（2026-12-15 用户「动态页的列表顶部可以加一个横向的长方体卡片用来
 * 显示所有失效的绑定平台，然后之前那个弹窗式提醒就不要了」）。
 *
 * 横向长方体：全宽 × 固定矮高（不随内容撑高），左侧竖条强调色 + 失效平台图标并排 +
 * 简要提示；整块可点 → 进账号页重新登录。
 */
@Composable
private fun ExpiredPlatformsBanner(
    platforms: List<String>,
    hasExpired: Boolean = false,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val navController = com.sennagiapp.mgaide.nav.LocalNavController.current
    val interactionSource = remember { MutableInteractionSource() }
    Card(
        cornerRadius = 14.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier
            .fillMaxWidth()
            .pressable(interactionSource = interactionSource, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
            ) {
                if (navController != null) {
                    navController.push(com.sennagiapp.mgaide.nav.Route.SettingsAccount)
                }
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 左侧竖条：提示色，整体一眼能认是「有东西要处理」
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MiuixTheme.colorScheme.primary),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (hasExpired) {
                        tr("绑定平台已失效", ja = "連携プラットフォームの有効期限切れ", en = "Linked platform expired", hk = "綁定平台已失效")
                    } else {
                        tr("请登录对应平台", ja = "対応プラットフォームにログインしてください", en = "Sign in to these platforms", hk = "請登入對應平台")
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    platforms.forEach { platform ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Image(
                                painter = painterResource(
                                    id = when (platform) {
                                        HanserDynamic.PLATFORM_BILI -> R.drawable.ic_bilibili
                                        HanserDynamic.PLATFORM_DOUYIN -> R.drawable.ic_douyin
                                        "netease" -> R.drawable.ic_netease
                                        "hanser" -> R.drawable.club
                                        else -> R.drawable.ic_netease
                                    }
                                ),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = when (platform) {
                                    HanserDynamic.PLATFORM_BILI -> tr("哔哩哔哩", ja = "bilibili", en = "bilibili", hk = "嗶哩嗶哩")
                                    HanserDynamic.PLATFORM_DOUYIN -> tr("抖音", ja = "Douyin", en = "Douyin", hk = "抖音")
                                    "netease" -> tr("网易云", ja = "NetEase", en = "NetEase", hk = "網易雲")
                                    "hanser" -> tr("毛怪俱乐部", ja = "MGクラブ", en = "MG Club", hk = "毛怪俱樂部")
                                    else -> platform
                                },
                                fontSize = 12.sp,
                                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (hasExpired) {
                    tr("重新登录", ja = "再ログイン", en = "Sign in again", hk = "重新登入")
                } else {
                    tr("去登录", ja = "ログインへ", en = "Sign in", hk = "去登入")
                },
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.primary,
            )
        }
    }
}

/**
 * 单条动态卡片。版式对齐文章推荐页的 `ArticleCard`（单列模式）：
 * 卡 16dp 圆角 + surfaceContainer 底色 + 16dp 内边距；
 * 有配图 → 先 160dp 高封面（12dp 圆角）再 12dp 间距；标题 2 行加粗；
 * 底部一行「作者 · 时间」，右侧点赞/评论数。
 *
 * @param compact 小红书版式（2026-11-30 用户「手机竖屏做成小红书这种错落型列表」）：
 *   图片**全出血**占满卡片顶部（无内边距、只有顶部圆角），正文区 12dp 内边距；
 *   图片比例不再固定 4:3 / 1:1，而是**按图原始比例自然伸展**（NoScale 上限 4:5），
 *   这样不同图片高度不同，列间天然错落 —— 这是小红书瀑布流的核心。
 *   宽列（平板）仍走原版式。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DynamicCard(
    item: DynamicItem,
    compact: Boolean = false,
    liveRoomId: Long = 0L,
    onOpenDetail: ((DynamicItem, androidx.compose.ui.geometry.Rect) -> Unit)? = null,
    onLike: (() -> Unit)? = null,
    /** 本卡是否正作为一镜到底的源卡（true = 原地 alpha 0，避免被拍进整页快照）。 */
    morphing: Boolean = false,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val navController = com.sennagiapp.mgaide.nav.LocalNavController.current
    // 本卡在窗口里的矩形：点下去那一刻交给宿主做一镜到底起点。只在回调存在时量。
    var cardBounds by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }

    // 2026-12-09 用户「当转发内容是视频时（尤其是小视频），点击它应该跳转到视频详情页」。
    //
    // 判据是 `videoUrl` 非空（不是「类型是视频」）：转发视频的主体挂在 `major.archive`，
    // 数据层已经把它解析成可播放地址了。有地址就进应用内播放页
    // （`Route.VideoPlayer`，与「毛怪小镇」同一条路由），不再往外跳浏览器 ——
    // 小视频在外链里要重新登录、还带一堆推荐位，体验断档。
    // 没有视频地址的按原行为开原文。
    val hasVideo = item.videoUrl.isNotBlank()
    // 卡片按下反馈不用原生 ripple（项目约定），interactionSource 只在这里持有
    val interactionSource = androidx.compose.runtime.remember {
        androidx.compose.foundation.interaction.MutableInteractionSource()
    }
    // 2026-12-11 信息流性能：lambda 用 remember 包住。
    // 不 remember 的话每次重组都会 new 一个 onClick 实例，`clickable` 的
    // indication/interactionSource 随之判为「参数变了」而重建水波状态，
    // 滚动时几十张卡一起抖 —— 这类隐性开销在信息流里格外明显。
    // 依赖只有 item 与 navController，卡不变就不会重建。
    val onClick: () -> Unit = androidx.compose.runtime.remember(item.id, navController, item, onOpenDetail) {
        {
            // 2026-12-14 用户「动态页除了直播以外的单击事件都改成查看帖子详情」：
            // 有宿主就进详情页（起点 = 本卡窗口矩形），没有宿主才退回旧行为。
            if (onOpenDetail != null) {
                onOpenDetail(item, cardBounds ?: androidx.compose.ui.geometry.Rect.Zero)
                return@remember
            }
            when {
                hasVideo -> {
                    if (navController != null) {
                        navController.push(
                            com.sennagiapp.mgaide.nav.Route.VideoPlayer(url = item.videoUrl),
                        )
                    } else {
                        // 没有导航宿主（极少数嵌入场景）：退回系统浏览器
                        openExternal(context, item.videoUrl)
                    }
                }
                item.url.isNotBlank() -> openExternal(context, item.url)
                else -> Unit
            }
        }
    }

    // 2026-12-14 用户「加一个动态页长按直接跳对应 app 访问」：按平台跳 App，未装回落浏览器。
    val onLongClick: () -> Unit = androidx.compose.runtime.remember(item.url, item.videoUrl, item.source, context) {
        {
            openInPlatformApp(context, item.source, item.url.ifBlank { item.videoUrl })
        }
    }

    Card(
        cornerRadius = 18.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            // 一镜到底源卡：原地 alpha 0 占位（仍参与布局、仍上报 bounds），
            // 宿主冻页快照里就不会残留这张卡。与「我的」页小部件 mineMorphWidget 同口径。
            .graphicsLayer { alpha = if (morphing) 0f else 1f }
            .onGloballyPositioned { cardBounds = it.positionInWindow().let { o -> androidx.compose.ui.geometry.Rect(o.x, o.y, o.x + it.size.width.toFloat(), o.y + it.size.height.toFloat()) } }
            // indication = null：项目约定不用 Android 原生水波（用 miuix 的 SinkFeedback）。
            // 顺带也是性能优化 —— ripple 会给每张卡挂一层独立的绘制层，
            // 信息流里几十张卡叠在一起，滚动时这层是纯负担。
            // interactionSource 用 remember 持有，避免每次重组新建。
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick,
            ),
    ) {
        SocialCardBody(item, compact, liveRoomId = liveRoomId, onLike = onLike)
    }
}

/**
 * 跳到对应平台的 App 打开这条动态（2026-12-14 用户「长按直接跳对应 app 访问」）。
 *
 * 按平台路由：B 站 / 抖音走各自 scheme 直达动态 / 作品，失败再退回带包名的 http AppLinks
 * （毛怪俱乐部就靠 http 链接直达帖子），最后才是启动 App 主页；均不可用才回落系统浏览器。
 */
internal fun openInPlatformApp(context: android.content.Context, source: String, url: String) {
    if (url.isBlank()) return
    // 2026-12-15 修（用户「动态页只有毛怪俱乐部能打开 app 并且访问对应帖子，其他都只是单纯打开」）：
    // 旧实现拿到 `getLaunchIntentForPackage(pkg)` 后把 action/data 覆盖成 ACTION_VIEW ——
    // 而 LAUNCHER intent 是**组件显式** intent，带 component 时 Android 不看 data，
    // 于是所有平台都只是"启动 App 主页"；只有毛怪俱乐部 http 链接命中 AppLinks 才直达帖子。
    // 现在改成：① 有专用跳转 scheme 的平台走 scheme；② 同域 http 链接用 setPackage 限定
    // 交给该 App 的 AppLinks；③ 最后才启动 App 本体。
    val packageName = when (source) {
        "bili" -> "tv.danmaku.bili"
        "douyin" -> "com.ss.android.ugc.aweme"
        "hanser" -> "com.hanser.clubnext"
        else -> null
    }
    if (packageName != null) {
        val candidates = ArrayList<android.content.Intent>(8)
        // ① 一键直达具体动态：B 站走 opus scheme、抖音走 aweme detail scheme；
        //   毛怪俱乐部没有 scheme，直接走 ②（它的 https://2550505.com/post/<id> 本身就带 AppLinks）。
        val id = url.substringAfterLast('/').substringBefore('?')
        when (source) {
            "bili" -> if (id.isNotBlank()) {
                // 命令行实测（本机 AOSP）：只有 bilibili://opus/<id> 的 authority 被 B 站 App 声明
                // （opendynamic / dynamic 均未命中）；失败再走 ② 的 t.bilibili.com AppLinks。
                candidates += android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("bilibili://opus/$id"))
            }
            "douyin" -> if (id.isNotBlank()) {
                candidates += android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("snssdk1128://aweme/detail/$id"))
            }
        }
        // ② App Links：已安装且域名登记过的 App 会接住 http 链接（系统解析到 App 的 VIEW Activity）。
        //   抖音的 www.douyin.com 不在 AppLink 白名单（实测只认 m.douyin.com / v.douyin.com），
        //   故改用同一作品号的 m.douyin.com/share/video/<id>。
        val appLinkUrl = if (source == "douyin" && id.isNotBlank()) {
            "https://m.douyin.com/share/video/$id"
        } else {
            url
        }
        candidates += android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(appLinkUrl)).setPackage(packageName)
        // ③ 仅启动 App 本体（链接不被任何 Activity 认时的兜底；这才是"单纯打开"）
        context.packageManager.getLaunchIntentForPackage(packageName)?.let { candidates += it }
        for (intent in candidates) {
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            val ok = runCatching { context.startActivity(intent); true }.getOrDefault(false)
            if (ok) return
        }
    }
    openExternal(context, url)
}

/**
 * 动态正文：把 B 站的 `[表情名]` 换成真实表情图标。
 *
 * 2026-12-11 用户「动态页没适配哔哩哔哩的表情，参考播放界面评论区来优化」。
 * 做法与播放页评论区（PlayerCommentsScreen.CommentContentText）同一套：
 * 按表情把正文切段，文本段用 Text、表情段用 AsyncImage，一起放进 FlowRow，
 * 换行交给 FlowRow。表情映射由数据层从 `rich_text_nodes[].emoji.icon_url` 收好。
 *
 * 与评论区的唯一差异是**需要截断**：评论不截断，信息流卡片必须限行。
 * FlowRow 不支持 maxLines，所以这里用 `heightIn(max = 行数 × 行高)` 限制高度 +
 * 裁剪兜底 —— 视觉上等价于 maxLines（最后一行的下半截会被裁掉，
 * 但本页正文本身允许「半行」的观感，比整段不截断撑爆卡片要好）。
 */
@Composable
internal fun EmoteBodyText(
    text: String,
    emotes: Map<String, String>,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    color: Color,
    maxLines: Int,
    /** 粗体等字重；null = 常规（正文）。title 兜底场景传 Bold。 */
    fontWeight: FontWeight? = null,
) {
    // 没有表情：走纯 Text，能正常按 maxLines 截断加省略号（最常见路径）
    if (emotes.isEmpty() || text.none { it == '[' }) {
        Text(
            text = text,
            fontSize = fontSize,
            lineHeight = lineHeight,
            fontWeight = fontWeight,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
        return
    }

    val segments = remember(text, emotes) { splitByEmotes(text, emotes) }
    // 没有真正命中表情（`[` 只是普通文字）：仍走纯 Text
    if (segments.size == 1 && segments[0].second == null) {
        Text(
            text = text,
            fontSize = fontSize,
            lineHeight = lineHeight,
            fontWeight = fontWeight,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
        return
    }

    val emoteSize = (fontSize.value * 1.3f).dp
    // 行高是 TextUnit(sp)，heightIn 要 Dp。用 density 精确换算 sp→px→dp，
    // 直接取 .value 会在用户改系统字号时算错（sp 缩放被忽略）。
    val density = androidx.compose.ui.platform.LocalDensity.current
    val maxHeight = with(density) {
        (lineHeight.toDp() * maxLines)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = maxHeight)
            // heightIn 只限高、不裁剪：不加这个的话超出的半行会继续画到卡片外面
            .clipToBounds(),
    ) {
        FlowRow(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            segments.forEach { (segText, segUrl) ->
                if (segUrl == null) {
                    Text(
                        text = segText,
                        color = color,
                        fontSize = fontSize,
                        lineHeight = lineHeight,
                        fontWeight = fontWeight,
                    )
                } else {
                    AsyncImage(
                        model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                            .data(segUrl)
                            // 信息流同口径：关掉淡入（见 ImageGrid 里的说明）
                            .crossfade(false)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(emoteSize)
                            // 与文字基线大致对齐（评论区同款 1dp 补偿）
                            .offset(y = 1.dp),
                    )
                }
            }
        }
    }
}

/**
 * 按表情把正文切成若干段，返回 `(文本, 表情图URL)`：
 * 第二项非空 = 表情图标，为空 = 普通文本。
 *
 * 顺序扫描而不是正则：表情 key 本身含中括号，正则要把每个 key 转义拼成交替式，
 * key 一多就是长正则，性能与可读性都差。（与播放页评论区同一实现。）
 */
internal fun splitByEmotes(text: String, emotes: Map<String, String>): List<Pair<String, String?>> {
    if (emotes.isEmpty() || text.isEmpty()) return listOf(text to null)
    val out = ArrayList<Pair<String, String?>>()
    val buffer = StringBuilder()
    var i = 0
    while (i < text.length) {
        if (text[i] == '[') {
            val close = text.indexOf(']', i + 1)
            if (close > i) {
                val url = emotes[text.substring(i, close + 1)]
                if (url != null) {
                    if (buffer.isNotEmpty()) {
                        out += buffer.toString() to null
                        buffer.setLength(0)
                    }
                    out += "" to url
                    i = close + 1
                    continue
                }
            }
        }
        buffer.append(text[i])
        i++
    }
    if (buffer.isNotEmpty()) out += buffer.toString() to null
    return out.ifEmpty { listOf(text to null) }
}

/**
 * 用系统浏览器打开外链（无导航宿主时的兜底）。
 *
 * 不用 `ui/home` 里那个同名工具：它是 `private`，跨包拿不到；
 * 本页只需要最朴素的 ACTION_VIEW。
 */
internal fun openExternal(context: android.content.Context, url: String) {
    if (url.isBlank()) return
    runCatching {
        context.startActivity(
            android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/**
 * 社交动态卡（2026-12-07 用户「卡片改成如图的样式」）。
 *
 * 版式取自参考图，从上到下四段：
 *  ① **作者行**：左边圆形头像 + 作者名（大字），右侧原先是「⋯」，这里换成
 *     **来源平台图标**（B 站走账号页同款 `ic_bilibili`，憨社走工具页毛怪俱乐部的
 *     `club`）—— 用户口径「那三个点我们则显示成对应平台的图标」。
 *  ② **正文**：标题（若有）用粗体，正文 14sp 深色，留白宽松。
 *  ③ **图片区**：1 张 → 16:9 大图；2~3 张 → 三列等高网格；4 张以上 → 三列九宫格
 *     （最多 9 张，超出用「+N」压住最后一格），圆角 10dp，格间 4dp —— 参考图那种紧凑宫格。
 *  ④ **底部操作行**：转发 / 评论 / 点赞三个「图标 + 数字」，弱化色，等距分布。
 *
 * 宽列（平板）只是把字号与内边距放大一档，结构完全一致 —— 之前两套版式分裂过，
 * 用户要的是一眼认得出的同一种卡。
 *
 * 2026-12-11 用户「有些动态是 hanser 转发别人的，显示不出原帖内容，只显示了转发时附带
 * 的表情。原内容要显示在卡片里面，加一层嵌套去显示原帖」：转发动态（数据层 `orig` 非空）
 * 在作者行/正文/图片之后、底部操作行之前，插一层 [QuotedCard] 承载原帖。
 * 嵌套层用 `surfaceContainerHigh` 背景填充，内部只显示头像/名字/正文/图片，
 * **不显示**右上角平台标识与转发评论点赞行。
 */
@Composable
private fun SocialCardBody(item: DynamicItem, compact: Boolean, liveRoomId: Long = 0L, onLike: (() -> Unit)? = null) {
    // 字号/内边距档位：宽/窄两档。抽成局部变量供作者行、正文、嵌套层共用同一套口径。
    val hPad = if (compact) 12.dp else 16.dp
    val avatarSize = if (compact) 34.dp else 40.dp
    val nameSize = if (compact) 14.sp else 16.sp
    val titleSize = if (compact) 15.sp else 17.sp
    val bodySize = if (compact) 14.sp else 15.sp
    val titleLines = if (compact) 2 else 3
    val bodyLines = if (compact) 6 else 8

    Column(modifier = Modifier.padding(hPad)) {
        // ① 作者行（外层转发者：Hanser）
        AuthorRow(
            avatar = item.avatar,
            author = item.author,
            timeText = item.timeText,
            avatarSize = avatarSize,
            nameSize = nameSize,
            trailing = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 2026-12-18 用户「直播时顶上那个是来自直播监听的卡片，下面那个没文字的是动态监听的直播卡片，
                    // 你看看下面的能不能识别状态后文字里显示直播中文案」：动态页这条来自 B 站动态接口的
                    // 「直播中」卡（带 live_rcmd.live_play_info）在作者行右侧补一枚「直播中」胶囊，
                    // 与置顶 LiveCard 的左上角胶囊同一套样式；liveRoomId > 0 说明数据层已识别为直播卡。
                    if (liveRoomId > 0L) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFFB7299).copy(alpha = 0.92f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = tr("直播中", ja = "配信中", en = "Live", hk = "直播中"),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    SourcePlatformIcon(source = item.source)
                }
            },
            coAuthors = item.coAuthors,
        )
        // ②③ 正文 + 图片（外层：Hanser 转发时附带的文字/表情）
        PostContent(
            item = item,
            compact = compact,
            titleSize = titleSize,
            bodySize = bodySize,
            titleLines = titleLines,
            bodyLines = bodyLines,
        )

        // ②' 转发原帖的嵌套层（2026-12-11）。不显示平台图标与操作行。
        item.orig?.let { orig ->
            Spacer(modifier = Modifier.height(10.dp))
            QuotedCard(orig = orig, compact = compact)
        }

        // ④ 底部操作行（只属于外层转发卡）
        Spacer(modifier = Modifier.height(12.dp))
        SocialActionRow(item = item, onLike = onLike)
    }
}

/**
 * 作者行：圆形头像 + 作者名 + 时间，右侧由 [trailing] 决定放什么。
 *
 * 抽出来是为了让**外层卡**（右侧放平台图标）和**嵌套的原帖卡**（右侧什么都不放）
 * 共用同一套排版，只差右侧插槽。
 */
@Composable
internal fun AuthorRow(
    avatar: String,
    author: String,
    timeText: String,
    avatarSize: Dp,
    nameSize: TextUnit,
    trailing: (@Composable () -> Unit)? = null,
    coAuthors: List<HanserDynamic.DynamicItem.CoAuthor> = emptyList(),
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (coAuthors.size >= 2) AvatarStack(authors = coAuthors, avatarSize = avatarSize)
        else AvatarSingle(avatar = avatar, avatarSize = avatarSize)
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                // 共创：名字按头像同序，Hanser 在前，其余用顿号接在后面
                text = if (coAuthors.size >= 2) coAuthors.joinToString("\u3001") { it.name } else author,
                fontSize = nameSize,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (timeText.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = timeText,
                    fontSize = 11.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    maxLines = 1,
                )
            }
        }
        trailing?.invoke()
    }
}

/** 单头像（非共创），与原实现一致。 */
@Composable
internal fun AvatarSingle(avatar: String, avatarSize: Dp) {
    Box(
        modifier = Modifier
            .size(avatarSize)
            .clip(CircleShape)
            .background(MiuixTheme.colorScheme.surfaceContainerHigh),
    ) {
        if (avatar.isNotBlank()) {
            // 2026-12-11 信息流性能：头像只有 34/40dp，必须显式把目标尺寸告诉 Coil，
            // 否则它按原图完整解码（B 站头像常见 200+ px，憨社也是 128 px），
            // 100 张卡就是 100 次多余的大图解码 —— 滚动掉帧的常见来源。
            // 用 Modifier.size 而不是 fillMaxSize：size 会作为约束进 ImageRequest，
            // Coil 据此下采样到接近显示尺寸。
            AsyncImage(
                model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                    .data(avatar)
                    // 信息流里几十张图同时淡入 = 每帧多一层动画合成。
                    // 全局 ImageLoader 开了 crossfade(true)，这里单独关掉：
                    // 缩略图淡入本来就看不出来，关掉能明显减轻滚动时的合成负担。
                    .crossfade(false)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(avatarSize),
            )
        }
    }
}

/**
 * 共创头像堆叠（2026-12-14 用户「Hanser 的头像放在最前面，其他人的放在右侧底部，
 * 被 Hanser 的头像覆盖着堆叠显示」）。
 *
 * 列表首位是 Hanser（数据层已排序），**画在最高层**；其余头像依次向右下错位、压在下面。
 * 与卡片同色的描边让重叠处有清晰边界，不致糊成一团。
 */
@Composable
internal fun AvatarStack(authors: List<HanserDynamic.DynamicItem.CoAuthor>, avatarSize: Dp) {
    // 每层向右下各偏移头像直径的 1/5：既看得出是两张，又不撑大作者行
    val step = avatarSize * 0.2f
    val ring = (avatarSize * 0.06f).coerceAtLeast(2.dp)
    Box(
        modifier = Modifier
            .size(
                width = avatarSize + step * (authors.size - 1),
                height = avatarSize + step * (authors.size - 1),
            ),
    ) {
        // 先画后面的（z 序低），最后画 Hanser（z 序高）盖在最上面
        authors.asReversed().forEachIndexed { rIndex, person ->
            val index = authors.size - 1 - rIndex
            val offset = step * index
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = offset, y = offset)
                    .size(avatarSize)
                    .clip(CircleShape)
                    .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                    // 被上面那张盖住的部分靠这圈与卡片同色的描边分开
                    .border(ring, MiuixTheme.colorScheme.surfaceContainer, CircleShape),
            ) {
                if (person.avatar.isNotBlank()) {
                    AsyncImage(
                        model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                            .data(person.avatar)
                            .crossfade(false)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

/**
 * 正文 + 图片（不含作者行、不含底部操作行）。
 *
 * 外层卡与嵌套原帖卡共用：差别只在字号档位由调用方传入。
 */
@Composable
private fun PostContent(
    item: DynamicItem,
    compact: Boolean,
    titleSize: TextUnit,
    bodySize: TextUnit,
    titleLines: Int,
    bodyLines: Int,
) {
    // 标题
    //
    // 2026-12-11 表情修复：title 也走 EmoteBodyText。像「[Cat2_CatAMail]」这种
    // 正文只有一条表情的动态，数据层 title 为空时用正文首行兜底当 title，
    // body == title 会被下面的判重跳过 —— 只渲染 title。原来 title 用纯 Text，
    // 表情就永远渲染不出来（截图里显示一串中括号就是这个原因）。
    if (item.title.isNotBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        EmoteBodyText(
            text = item.title,
            emotes = item.emotes,
            fontSize = titleSize,
            lineHeight = (titleSize.value * 1.42f).sp,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = titleLines,
            fontWeight = FontWeight.Bold,
        )
    }
    val bodyText = item.body.trim()
    if (bodyText.isNotBlank() && bodyText != item.title) {
        Spacer(modifier = Modifier.height(if (item.title.isBlank()) 10.dp else 6.dp))
        EmoteBodyText(
            text = bodyText,
            emotes = item.emotes,
            fontSize = bodySize,
            lineHeight = (bodySize.value * 1.55f).sp,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = bodyLines,
        )
    }

    // 图片区
    //
    // 视频动态的 `images` 可能为空（主体在 `major.archive`，封面单独给），
    // 只判 `images` 会让视频卡退化成纯文字块、认不出哪张能点开播。
    // 所以「展示图 = images 非空取 images，否则退到 cover」。
    val displayImages = item.images.ifEmpty {
        listOfNotNull(item.cover.takeIf { it.isNotBlank() })
    }
    if (displayImages.isNotEmpty()) {
        Spacer(modifier = Modifier.height(10.dp))
        Box {
            ImageGrid(images = displayImages, compact = compact, source = item.source)
            // 视频封面盖一枚播放标。它**不加自己的 clickable** ——
            // 盖在图上会吃掉卡片点击，变成「点中间没反应、点边上才跳」。
            if (item.videoUrl.isNotBlank()) PlayBadge()
        }
    }
}

/**
 * 转发原帖的嵌套卡（2026-12-11 用户「原内容要显示在卡片里面，加一层嵌套去显示原帖」）。
 *
 * - 背景用 `surfaceContainerHigh` 填充，与外层 `surfaceContainer` 拉开一层；
 * - 内部结构与外层卡一致：作者行（头像/名字/时间）+ 正文 + 图片；
 * - **不显示**右上角平台标识（[AuthorRow] 的 trailing 传 null）、不显示底部操作行；
 * - 原帖自身不再嵌套（数据层已断掉递归，`orig.orig` 恒为 null）。
 */
@Composable
internal fun QuotedCard(orig: DynamicItem, compact: Boolean) {
    val pad = if (compact) 10.dp else 12.dp
    val avatarSize = if (compact) 26.dp else 30.dp
    val nameSize = if (compact) 13.sp else 14.sp
    val titleSize = if (compact) 14.sp else 15.sp
    val bodySize = if (compact) 13.sp else 14.sp
    val titleLines = if (compact) 2 else 3
    val bodyLines = if (compact) 5 else 6

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
            .padding(pad),
    ) {
        AuthorRow(
            avatar = orig.avatar,
            author = orig.author,
            timeText = orig.timeText,
            avatarSize = avatarSize,
            nameSize = nameSize,
            trailing = null,
        )
        PostContent(
            item = orig,
            compact = compact,
            titleSize = titleSize,
            bodySize = bodySize,
            titleLines = titleLines,
            bodyLines = bodyLines,
        )
    }
}

/**
 * 单图按原比例完整显示（2026-12-09 用户「单图时请完整显示，但要限制在宽度内」）。
 *
 * 做法：拿到图片真实尺寸 → 用**父级给出的宽度**算出确定的高度 → 图片 `Fit` 进这个盒子。
 * 宽度由父级约束，所以「限制在宽度内」自动成立；`Fit` 保证不裁切。
 *
 * ⚠️ 为什么不再用 `heightIn(max).aspectRatio(ratio)` ——
 * 这是 2026-12-09 用户报「控件之间冲突覆盖了，只有哔哩哔哩的视频封面会这样」的根因：
 * 那条链的顺序是 `fillMaxWidth()` → `heightIn(max)` → `aspectRatio(ratio)`。
 * `fillMaxWidth` 把 `minWidth` 钉成整宽后，`aspectRatio` 按高度上限反推的宽度小于
 * `minWidth`，协商失败 → fallback 成 `maxWidth × maxHeight`，**高度上限因此失效**，
 * 图片按原比例的高度画了出去：压住上方作者名、又被下方操作行压住。
 * 竖图（ratio < 1）必踩；憨社多图走九宫格所以没暴露，只有 B 站单封面视频中招。
 * 现在改成「父级量宽 → 自己算高 → 限死上限」，不做任何约束协商，结果确定。
 *
 * 两道兜底：
 *  · 竖长图超过 [SingleImageMaxHeight] 时压到上限，此时左右留白（`Fit`，而不是裁掉内容）；
 *  · 尺寸未到 → 先按 16:9 占位，避免加载完成瞬间卡片高度跳变。
 */
private val SingleImageMaxHeight = 420.dp

@Composable
internal fun SingleImage(url: String) {
    var intrinsic by remember(url) { mutableStateOf<androidx.compose.ui.geometry.Size?>(null) }
    val ratio = intrinsic?.let { s ->
        if (s.width > 0f && s.height > 0f) s.width / s.height else null
    }

    val shape = RoundedCornerShape(10.dp)
    val bg = MiuixTheme.colorScheme.surfaceContainerHigh

    // 父级量宽：宽度完全交给约束（卡片内容区），高度自己算 —— 不依赖 aspectRatio 协商。
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val boxWidth = maxWidth
        val boxHeight = if (ratio == null) {
            boxWidth * 9f / 16f                       // 尺寸未到：16:9 占位
        } else {
            (boxWidth / ratio).coerceAtMost(SingleImageMaxHeight)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(boxHeight)
                .clip(shape)
                .background(bg),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                    .data(url)
                    // 信息流：关掉淡入，见 ImageGrid 里的说明
                    .crossfade(false)
                    .build(),
                contentDescription = null,
                // Fit：完整显示，不裁切（被上限压住时左右留白，而不是裁掉内容）
                contentScale = ContentScale.Fit,
                // 与项目其它处同一写法（LyricBookActivity / ViewerZoomableImage）：
                // coil 2.x 的 SuccessResult 给的是 drawable，尺寸取 intrinsicWidth/Height。
                //
                // 2026-12-11 性能：原来用 SubcomposeAsyncImage —— 它为了给 loading/error
                // 插槽会让**每张图**多走一次子组合，信息流里是纯浪费（我们不用那两个插槽），
                // 换成普通 AsyncImage + onSuccess 拿尺寸，行为一致、开销低一半。
                onSuccess = { state ->
                    val d = state.result.drawable
                    val w = d.intrinsicWidth
                    val h = d.intrinsicHeight
                    if (w > 0 && h > 0) {
                        val s = androidx.compose.ui.geometry.Size(w.toFloat(), h.toFloat())
                        if (intrinsic != s) intrinsic = s
                    }
                },
                // 填满这个已确定的盒子，自己不参与尺寸协商
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * 抖音图片/视频预览卡（2026-12-14 用户「统一为 4:3，然后在里面完整显示，
 * 可以等比例缩小去占满高度/宽度」）。
 *
 * 与 [SingleImage] 的区别：盒子**固定 4:3**，不随封面原比例变高变矮。
 * 抖音封面横竖混杂（竖版 3:4、横版 16:9 都有），按原比例量高会让同屏卡片高低参差；
 * 固定 4:3 后每张卡的图片区等高，封面 `Fit` 进去——横图占满宽度、竖图占满高度，
 * 另一维留白（背景色），不裁切内容。
 *
 * 高度同样用「父级量宽 → 自己算高」，不用 `fillMaxWidth().aspectRatio()`：
 * 原因见 [SingleImage] 上方注释（约束协商失败会让比例失效）。
 */
@Composable
internal fun DouyinPreview(url: String) {
    val shape = RoundedCornerShape(10.dp)
    val bg = MiuixTheme.colorScheme.surfaceContainerHigh

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val boxHeight = maxWidth * 3f / 4f
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(boxHeight)
                .clip(shape)
                .background(bg),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                    .data(url)
                    // 信息流：关掉淡入，见 ImageGrid 里的说明
                    .crossfade(false)
                    .build(),
                contentDescription = null,
                // Fit：等比缩小到完整显示。横图占满宽度、竖图占满高度，不裁切
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * 图片区：1 张大图、2~3 张单行、4 张以上九宫格。
 *
 * 用「固定三列 + 等高格」而不是各图按原比例伸展：参考图那种宫格靠的是**每格等大**，
 * 原比例伸展会让同一行的图高矮不齐，反而乱。
 *
 * 2026-12-09 用户「优化近期页的图片展示，单图时请完整显示，但要限制在宽度内」：
 * 单图不再裁成 16:9，而是**按原比例完整显示**（见 [SingleImage]）。
 *
 * 2026-12-14 用户「单独优化抖音的下方图片/视频预览卡片，统一为 4:3，然后在里面完整显示」：
 * 抖音单图不走按原比例量高的 [SingleImage]，改走固定 4:3 的 [DouyinPreview]。
 */
@Composable
internal fun ImageGrid(images: List<String>, compact: Boolean, source: String) {
    val shown = images.take(9)
    val extra = images.size - shown.size
    val gap = 4.dp

    if (shown.size == 1) {
        if (source == "douyin") {
            DouyinPreview(url = shown[0])
        } else {
            SingleImage(url = shown[0])
        }
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        shown.chunked(3).forEachIndexed { rowIdx, row ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                row.forEachIndexed { colIdx, url ->
                    val isLastCell = rowIdx == (shown.size - 1) / 3 && colIdx == row.lastIndex
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MiuixTheme.colorScheme.surfaceContainerHigh),
                    ) {
                        AsyncImage(
                            model = coil.request.ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                                // 信息流：同屏几十张图，淡入动画只会拖慢每一帧，关掉
                                .data(url)
                                .crossfade(false)
                                .build(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (isLastCell && extra > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MiuixTheme.colorScheme.surface.copy(alpha = 0.62f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "+$extra",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MiuixTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
                // 末行不足三格补透明占位，避免整体往左塌
                repeat(3 - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * 视频封面上那枚播放标。
 *
 * 纯视觉提示：真正的点击由整张卡片承担（见 [DynamicCard] 的 onClick），
 * 所以这里**不加自己的 clickable**。
 */
@Composable
private fun BoxScope.PlayBadge() {
    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.42f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = MgaideIcons.Play,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * 来源平台图标（取代参考图右上角的「⋯」）。
 *
 * - B 站 → `ic_bilibili`，与账号页 B 站绑定行同一个图标
 * - 抖音 → `ic_douyin`（2026-12-14 接入）
 * - 憨社（2550505.com）→ `club`，与工具页「毛怪俱乐部」同一个图标
 */
@Composable
internal fun SourcePlatformIcon(source: String) {
    val isBili = source == "bili"
    val isDouyin = source == "douyin"
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(
                id = when {
                    isBili -> R.drawable.ic_bilibili
                    isDouyin -> R.drawable.ic_douyin
                    else -> R.drawable.club
                }
            ),
            contentDescription = when {
                isBili -> tr("哔哩哔哩", ja = "bilibili", en = "bilibili", hk = "嗶哩嗶哩")
                isDouyin -> tr("抖音", ja = "Douyin", en = "Douyin", hk = "抖音")
                else -> tr("毛怪社区", ja = "MGコミュ", en = "MG Community", hk = "毛怪社區")
            },
            modifier = Modifier.size(16.dp),
        )
    }
}

/** 底部操作行：评论 / 点赞。「数据里有才显示对应数字」。 */
@Composable
private fun SocialActionRow(item: DynamicItem, onLike: (() -> Unit)? = null) {
    val tint = MiuixTheme.colorScheme.onSurfaceContainerVariant
    // 2026-12-15 已点赞对齐：已赞的卡片拇指高亮（主色），未赞保持文字灰
    val likedTint = MiuixTheme.colorScheme.primary
    // 2026-12-15 用户「动态页所有点赞图标动画不对，是播放界面下载按钮那种动画，按压缩放，
    // 还有为啥点赞之后的图标还小了一圈」：
    // ① 按压走播放页同一套 rememberPlayerControlPressed（按下缩到 0.94 / 松开 140ms 弹回），
    //    只作用在图标上、数字不参与缩放（同 MakeMaterialDownloadActionButton）；
    // 2026-12-16 用户「miuix 里 LikeSelected 是实心的，根据那个做一个空心的用于点赞前，
    // 本有的实心染主题强调色用于点赞后」：已赞换回 MgaideIcons.LikeSelected（玻璃集实心，
    // 染 primary），未赞用据此衍生的同款空心 AppIcons.LikeOutline（同 28dp / 1333.33 视口，
    // 不再有「点赞后小一圈」的尺寸差）；
    // ② 图标切换走 playerControlIconTransition（旧图标先收掉、新图标再长出来）。
    val (likePressModifier, likePressScale) = com.sennagiapp.mgaide.ui.home.rememberPlayerControlPressed()
    // 2026-12-09 用户「动态页的卡片里底部的分享、评论数、点赞数的位置现在是居左，
    // 帮我改成居右」：行内元素本身不变，只把整组推到右侧（Arrangement.End）。
    // 2026-12-12 用户「动态页把分享图标按钮去掉」：分享入口移除，只留评论 + 点赞。
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(22.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ActionItem(
            // 2026-12-12 用户「动态页的评论图标换成 miuix 的 Annotation」。
            // 原来是 Messages（对话气泡），语义偏私信/聊天；Annotation 才是「批注/评论」。
            icon = MgaideIcons.Annotation,
            value = if (item.replyCount > 0) formatCount(item.replyCount) else "",
            tint = tint,
        )
        ActionItem(
            // 2026-12-16 点赞前后统一为 miuix glass LikeSelected 一系：未赞用同款空心
            // AppIcons.LikeOutline，已赞用原实心 MgaideIcons.LikeSelected（染 primary）。
            icon = if (item.liked) MgaideIcons.LikeSelected else AppIcons.LikeOutline,
            value = if (item.likeCount > 0) formatCount(item.likeCount) else "",
            tint = if (item.liked) likedTint else tint,
            modifier = Modifier
                .clickable(
                    interactionSource = null,
                    indication = null,
                    role = Role.Button,
                    onClick = { onLike?.invoke() },
                )
                .padding(vertical = 2.dp),
            animatedIcon = true,
            iconKey = item.liked,
            pressModifier = likePressModifier,
            pressScale = likePressScale,
        )
    }
}

@Composable
private fun ActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier,
    animatedIcon: Boolean = false,
    iconKey: Any? = null,
    pressModifier: Modifier = Modifier,
    pressScale: Float = 1f,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (animatedIcon) {
            Box(
                modifier = Modifier
                    .then(pressModifier)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    },
            ) {
                androidx.compose.animation.AnimatedContent(
                    targetState = iconKey,
                    transitionSpec = { playerControlIconTransition() },
                    label = "socialActionIcon",
                ) { state ->
                    val selected = state == true
                    Icon(
                        imageVector = if (selected) MgaideIcons.LikeSelected else AppIcons.LikeOutline,
                        contentDescription = null,
                        tint = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
        }
        if (value.isNotBlank()) {
            Text(text = value, fontSize = 12.sp, color = tint)
        }
    }
}

/** 大数压缩：1.5 万 / 2285。与参考图「1.5万」「2285」同一口径。 */
internal fun formatCount(n: Int): String = when {
    n >= 10_000 -> {
        val w = n / 10_000f
        val s = if (w >= 10f) "%.0f".format(w) else "%.1f".format(w)
        tr("$s 万", ja = "$s 万", en = "${s}w", hk = "$s 萬")
    }
    else -> "$n"
}

/**
 * 直播卡片（2026-12-14 用户「在动态页新增直播卡片，直播了之后可以在那里置顶显示直播卡片，
 * 点击可以跳转到直播间。预览卡片要和直播提醒弹窗一样直接可以看到直播画面」）。
 *
 * - 全宽置顶，底色 / 圆角与 [DynamicCard] 同一档，视觉上属于同一套卡片；
 * - 预览区与首页直播提醒弹窗同一实现：封面打底 + [BiliLiveVideoPlayer] 静音直播流，
 *   首帧到了做「模糊 → 清晰」转场，不播画面时退回封面；
 * - 整卡可点，跳直播间（`openBiliLiveRoom`）；按压反馈走 miuix pressable（项目约定，
 *   不用原生 ripple）；
 * - 不显示「前往直播间」按钮：整卡可点，按钮是重复的。
 */
@Composable
private fun LiveCard(live: com.sennagiapp.mgaide.data.repository.BiliLiveRoomStatus) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var playUrl by remember(live.roomId) { mutableStateOf<String?>(null) }
    var playFallbackUrl by remember(live.roomId) { mutableStateOf<String?>(null) }
    val revealVideoAlpha = remember(live.roomId) { androidx.compose.animation.core.Animatable(0f) }
    val revealBlurAlpha = remember(live.roomId) { Animatable(0f) }
    var hasFirstFrame by remember(live.roomId) { mutableStateOf(false) }

    // 拉直播流地址（与弹窗同一接口）。失败就停在封面，不报错 —— 这是个预览，不是播放页
    LaunchedEffect(live.roomId) {
        val urls = runCatching {
            com.sennagiapp.mgaide.data.repository.BiliLiveRepository(
                com.sennagiapp.mgaide.data.network.AppHttp.client
            ).fetchLivePlayUrls(roomId = live.roomId, qn = 80)
        }.getOrNull()
        playUrl = urls?.primaryUrl
        playFallbackUrl = urls?.fallbackUrl
    }

    // 按压反馈用 miuix pressable + clickable 共用一个 interactionSource（项目约定，不用原生 ripple）
    val liveInteraction = remember { MutableInteractionSource() }
    // ⚠️ 需要显式 clip(RoundedCornerShape(18.dp))：
    // MiuixIndication 画的是整块矩形 drawRect（不带圆角），Card 自己只做背景的 squircle 裁剪，不裁图层；
    // 不裁的话按压时矩形指示层会溢出圆角、四个角露出直角阴影。
    Card(
        cornerRadius = 18.dp,
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .pressable(interactionSource = liveInteraction, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
            .clickable(
                interactionSource = liveInteraction,
                indication = null,
                role = Role.Button,
            ) { com.sennagiapp.mgaide.utils.openBiliLiveRoom(context, live.roomId) },
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MiuixTheme.colorScheme.surfaceContainerHigh),
            ) {
                SubcomposeAsyncImage(
                    model = coil.request.ImageRequest.Builder(context)
                        .data(live.coverUrl)
                        .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36")
                        .addHeader("Referer", "https://live.bilibili.com/")
                        .addHeader("Origin", "https://live.bilibili.com")
                        .crossfade(false)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                ) {
                    when (painter.state) {
                        is coil.compose.AsyncImagePainter.State.Loading -> MgInfiniteProgressIndicator()
                        else -> SubcomposeAsyncImageContent()
                    }
                }
                if (!playUrl.isNullOrBlank()) {
                    com.sennagiapp.mgaide.ui.home.BiliLiveVideoPlayer(
                        playUrl = playUrl!!,
                        fallbackUrl = playFallbackUrl,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = revealVideoAlpha.value },
                        onFirstFrame = {
                            if (hasFirstFrame) return@BiliLiveVideoPlayer
                            hasFirstFrame = true
                            scope.launch {
                                revealBlurAlpha.snapTo(0f)
                                revealVideoAlpha.snapTo(0f)
                                revealBlurAlpha.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
                                revealVideoAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
                                revealBlurAlpha.animateTo(0f, tween(360, easing = FastOutSlowInEasing))
                            }
                        },
                        onBufferingChanged = {}
                    )
                }
                // 直播中标：左上角红色胶囊，一眼能认
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFFB7299).copy(alpha = 0.92f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (live.liveStatus == 2) {
                            tr("轮播", ja = "ループ", en = "Replay", hk = "輪播")
                        } else {
                            tr("直播中", ja = "配信中", en = "Live", hk = "直播中")
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = live.title?.takeIf { it.isNotBlank() }
                    ?: tr("Hanser 正在直播", ja = "Hanser が配信中", en = "Hanser is live", hk = "Hanser 正在直播"),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
