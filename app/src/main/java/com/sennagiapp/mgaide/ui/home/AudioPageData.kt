package com.sennagiapp.mgaide.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.sennagiapp.mgaide.data.model.AlbumData
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 推荐页「随机推荐」下面那几行卡片的分类（2026-11-25 用户口径
 * 「随机推荐下面帮我新增几行新卡片：常规曲库、线下Live、直播切片、语音素材」）。
 *
 * 四行各自对应曲库已有的一个数据源，不是新接口：
 *  · [Library]  → `qukuList`（常规曲库，与「常规」分栏同一个源）
 *  · [Live]     → `liveList`（线下 Live，与「活动」分栏同一个源）
 *  · [Slice]    → `sliceList`（直播切片，与「切片」分栏同一个源）
 *  · [Material] → `materialList`（语音素材，与「素材」分栏同一个源）
 *
 * 进页面时用 [name]（字符串）做路由参数，避免给枚举加序列化器；
 * 回来用 [fromKey] 反查，未知值兜底成常规曲库。
 */
internal enum class AudioCategory(val fallbackTitle: String) {
    Library("常规曲库"),
    Live("线下Live"),
    Slice("直播切片"),
    Material("语音素材"),
    // ── 2026-12-21 用户「在音频页的专辑速听下面新增之前就有的 FM 板块。设计和音乐库一样，
    // 分为 FmS1、FmS2、FmS3、我的收藏。里面的二级页也照抄音乐库的二级页的设计就行」──
    // 直接扩进同一个枚举：二级页 HomeCategoryScreen 完全由 category 驱动，
    // 这样四个 FM 分类零结构改动就能复用同一套列表 / 宫格 / 排序 / 编辑态。
    // 数据源：S1~S3 是 FMData 的静态资源，「我的收藏」是收藏列表里属于 FM 的那部分。
    FmS1("FMS1"),
    FmS2("FMS2"),
    FmS3("FMS3"),
    FmFavorites("FM收藏");

    /**
     * 展示用的分类名。
     *
     * 不能写成 enum 构造参数里的 `tr(...)`：enum 常量在**类加载期**就固定了，
     * 那时读不到运行时语言，切换语言后不会变。所以文案在渲染时实时取。
     */
    val title: String
        get() = when (this) {
            Library -> tr("常规曲库", ja = "通常ライブラリ", en = "Library", hk = "常規曲庫")
            Live -> tr("线下Live", ja = "ライブ", en = "Live", hk = "線下Live")
            Slice -> tr("直播切片", ja = "配信切り抜き", en = "Stream clips", hk = "直播切片")
            Material -> tr("语音素材", ja = "音声素材", en = "Voice assets", hk = "語音素材")
            // 季名沿用 FMData 里的叫法「YH的深夜FMS1」，方块上只留短名、二级页标题用全名
            FmS1 -> tr("FMS1", ja = "FMS1", en = "FMS1", hk = "FMS1")
            FmS2 -> tr("FMS2", ja = "FMS2", en = "FMS2", hk = "FMS2")
            FmS3 -> tr("FMS3", ja = "FMS3", en = "FMS3", hk = "FMS3")
            FmFavorites -> tr("我的收藏", ja = "お気に入り", en = "Favorites", hk = "我的收藏")
        }

    /** 属于 FM 板块（音频页「专辑速听」下方那一组方块）。 */
    val isFm: Boolean
        get() = this == FmS1 || this == FmS2 || this == FmS3 || this == FmFavorites

    /** 「音乐库」板块的四块（不含 FM）。 */
    val isLibraryGroup: Boolean
        get() = !isFm

    companion object {
        /** 「音乐库」板块的方块（顺序即展示顺序）。 */
        val LibraryGroup: List<AudioCategory> = entries.filter { it.isLibraryGroup }

        /** 「FM」板块的方块（顺序即展示顺序：S1、S2、S3、我的收藏）。 */
        val FmGroup: List<AudioCategory> = entries.filter { it.isFm }

        fun fromKey(key: String?): AudioCategory =
            entries.firstOrNull { it.name == key } ?: Library
    }
}

/** 一行「分类卡片」的数据：分类 + 该分类下的曲目（顺序即横向滑动顺序）。 */
internal class AudioCategoryRow(
    val category: AudioCategory,
    val songs: List<MusicItem>,
)


/**
 * 音频页的数据包，在 [HomeAudioPage] 的**组合期**一次性收齐。
 *
 * 为什么要有这一层：内容 [audioHomeContent] 是 LazyListScope 扩展，跑在 builder lambda 里，
 * 那不是可组合作用域 —— 里面不能 `remember`、不能 `collectAsState`。
 * 所以所有状态流统一在页面组合期订阅，结果打包成这个对象再传进去。
 *
 * 2026-11-25 用户「把tab及其tab会显示的列表删掉，刚刚做的丢进二级页够用了，首页不需要了」：
 * 首页不再是「六个分栏各自一份列表」，只剩推荐流那几个板块，
 * 因此这里只保留推荐流要用的数据（曲库各分栏的列表搬到了 [HomeCategoryScreen] 里自己订阅）。
 */
internal class AudioPageData(
    /** 近期上新：有封面 + 按歌曲日期降序 + 最多 12 首 */
    val recentSongs: List<MusicItem>,
    val randomRecommendationList: List<MusicItem>,
    val albumList: List<AlbumData>,
    /** 全库曲目（歌词预览从这里随机抽一首，与近期上新同一份源） */
    val librarySongs: List<MusicItem>,
    /**
     * 首屏数据还在路上（`viewModel.isLoading`）。
     *
     * 2026-11-28 用户「优化首页流畅度，添加加载骨架」：
     * 以前首屏只有「自定义」一个按钮，各板块因为 `list.isEmpty()` 直接 return，
     * 数据一到整页「长」出来；现在按板块铺骨架占位，数据到位再换成真内容，
     * 高低与真内容同构，所以不会跳。
     */
    val isLoading: Boolean,
    val onReshuffleRandom: () -> Unit,
    /**
     * 「近期上新」当前选中的来源（2026-11-30 用户要求可编辑显示内容）。
     *
     * 页面用它渲染编辑弹窗的勾选状态；`onToggleRecentSource` 改选。
     */
    val recentSources: Set<RecentSource> = RecentSource.entries.filter { it.defaultOn }.toSet(),
    val onToggleRecentSource: (RecentSource) -> Unit = {},
)

/** 收齐 [AudioPageData]。 */
@Composable
internal fun rememberAudioPageData(
    viewModel: MusicViewModel,
    onReshuffleRandom: () -> Unit,
): AudioPageData {
    val context = androidx.compose.ui.platform.LocalContext.current
    val qukuList by viewModel.qukuList.collectAsState()
    val randomRecommendationList by viewModel.randomRecommendationList.collectAsState()
    val albumList by viewModel.albumSpeedListenList.collectAsState()
    val isLoadingFlow by viewModel.isLoading.collectAsState()

    // 首屏是否还在等数据。
    //
    // 不能直接用 `isLoading`：它的初值是 false —— 首帧会先按「加载完了」画一帧空页面，
    // 下一刻 fetch 才把 isLoading 置 true，骨架闪一下才出现，比不做骨架更难看。
    // 这里改成「没见过 loading 开始，就一律认为还没加载完」：
    //  · 首帧 isLoading=false、sawLoading=false → 算加载中（骨架直接铺上，无空帧）；
    //  · 曲库一到（含离线快照）→ 立刻算加载完，不等 isLoading 翻回 false；
    //  · 加载跑完（sawLoading 且 !isLoading）→ 算加载完，真·空库时不会再挂骨架。
    var sawLoading by remember { mutableStateOf(false) }
    LaunchedEffect(isLoadingFlow) { if (isLoadingFlow) sawLoading = true }
    val isLoading = qukuList.isEmpty() && (!sawLoading || isLoadingFlow)

    // 骨架只在**首屏**出现一次：一旦曲库有过内容，这套骨架就不该再回来 ——
    // 否则后台对账、下拉刷新会把整页打回骨架，而「骨架只出现一次」正是
    // 那套「交叉淡出 + 逐块浮现」成立的前提（后台静默更新不该整页重演动画）。
    var everLoaded by remember { mutableStateOf(false) }
    if (qukuList.isNotEmpty()) everLoaded = true
    val skeletonLoading = isLoading && !everLoaded

    // 近期上新：与原头图同一条筛选规则
    //
    // 2026-11-30 用户「近期上新标题右侧加一个设置编辑按钮，图标用 miuix 的 Edit。
    // 点击之后允许编辑近期上新显示的内容。默认只显示常规曲库（也就是现状），
    // 可以选择是否显示线下 Live、直播切片的上新」：
    // 数据源从「只有 qukuList」扩展成「按用户勾选合并曲库/Live/切片」，
    // 三路各自按歌曲日期降序取前 12，再合并按日期重排取前 12 ——
    // 这样勾选 Live 之后不会因为曲库本身够 12 首而看不到 Live 的新歌。
    val recentSources = rememberReadRecentSources()
    // 可写副本：编辑弹窗勾选后要立即生效（store 是 Set，用 State 承载）
    val recentSourcesState = remember { mutableStateOf(recentSources) }
    // 外部（其它入口改 prefs）变化时同步进来
    LaunchedEffect(recentSources) { recentSourcesState.value = recentSources }
    val liveList by viewModel.liveList.collectAsState()
    val sliceList by viewModel.sliceList.collectAsState()
    val recentSongs = remember(qukuList, liveList, sliceList, recentSourcesState.value) {
        buildList {
            if (RecentSource.Library in recentSourcesState.value) addAll(qukuList)
            if (RecentSource.Live in recentSourcesState.value) addAll(liveList)
            if (RecentSource.Slice in recentSourcesState.value) addAll(sliceList)
        }
            .filter { !it.cover.isNullOrBlank() }
            .sortedByDescending { musicDateSortKey(it.date) }
            .take(12)
    }
    // 随机推荐池随曲库更新（原音频页在 qukuList 变化时同步一次随机键）
    LaunchedEffect(qukuList) { viewModel.updateRandomKeys(qukuList) }

    return remember(
        recentSongs,
        randomRecommendationList,
        albumList,
        qukuList,
        skeletonLoading,
        recentSourcesState.value,
    ) {
        AudioPageData(
            recentSongs = recentSongs,
            randomRecommendationList = randomRecommendationList,
            albumList = albumList,
            librarySongs = qukuList,
            isLoading = skeletonLoading,
            onReshuffleRandom = onReshuffleRandom,
            recentSources = recentSourcesState.value,
            onToggleRecentSource = { source ->
                val current = recentSourcesState.value
                // 常规曲库是主源，不允许取消
                if (source != RecentSource.Library) {
                    recentSourcesState.value = if (source in current) {
                        current - source
                    } else {
                        current + source
                    }
                    setRecentSources(context, recentSourcesState, recentSourcesState.value)
                }
            },
        )
    }
}
