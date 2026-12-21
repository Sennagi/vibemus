package com.sennagiapp.mgaide.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import com.sennagiapp.mgaide.data.model.AlbumData
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.ui.components.RootOverlay
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 音频页首页内容 —— 往页面那一个 LazyColumn 里追加 item。
 *
 * 2026-11-25 用户口径：
 *  ·「把tab及其tab会显示的列表删掉，刚刚做的丢进二级页够用了，首页不需要了」——
 *    首页不再是「六个分栏各自一份列表」，只剩推荐流；曲库各分栏的列表搬进
 *    [HomeCategoryScreen]（点分类方块进）。
 *  ·「近期上新上面加一些新内容，新内容参考VibeMus，加上那个歌词显示和问候语」——
 *    歌词显示作为首屏板块（[AudioLyricPreview]），问候语写在折叠标题上（见 [HomeAudioPage]）。
 *  ·「近期上新重新加上小标题」——轮播重新带「近期上新」四个字。
 *  ·「音频页最下面加一个编辑按钮，点击之后出现一个连底弹窗可以排序音频页内容的顺序」——
 *    最后一个 item 是编辑按钮，板块顺序由 [AudioSection] 持久化顺序决定。
 *
 * 2026-11-28 用户「底下的常规曲库、线下Live、直播切片、语音素材改造成如图这种方块」：
 * 这四个板块原本各是一条横滑歌曲卡，现在合并成 [AudioLibraryGridSection] 一个方块网格板块，
 * 方块即入口，点进各自的完整列表页。板块顺序里它们已合并为 [AudioSection.CategoryGrid]。
 *
 * ⚠️ 结构约束（踩过的坑）：这个函数体内**不能**出现 `remember` / `collectAsState` /
 * `LaunchedEffect` —— Kotlin 编译器不把 LazyListScope 的 builder lambda 当作可组合作用域，
 * 所有状态都必须在 [HomeAudioPage] 的组合期准备好再传进来（见 [AudioPageData]）。
 */
/** 并列模式下左右外边距（与各板块自身 16dp 内容边距协调）。 */
private val AudioMergeHorizontalPadding = 8.dp

/** 并列模式下两栏之间的间距。 */
private val AudioMergeGap = 12.dp

/**
 * 并列模式下「只剩一块」时的槽位：保持半栏宽度、靠左，不横向拉伸。
 *
 * 2026-12-06 用户「如果关掉音乐库只留下专辑速听，专辑速听会很大。我希望关掉音乐库
 * 只是单纯把专辑速听那一块左移，而不是放大」。几何与并列时的右栏严格一致：
 * 可用宽 = 整行 − 2×[AudioMergeHorizontalPadding]，半栏 = (可用宽 − [AudioMergeGap]) / 2。
 *
 * @param enabled 非并列（窄屏）形态时不套约束，交给内容吃满整行。
 */
@Composable
private fun MergedHalfSlot(enabled: Boolean, content: @Composable () -> Unit) {
    if (!enabled) {
        content()
        return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AudioMergeHorizontalPadding),
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                // 留下与并列时同等的栏间距，让这块的宽度与并列右栏逐像素相同
                .padding(end = AudioMergeGap),
        ) {
            content()
        }
        // 右侧占位：把可用宽度劈成「半栏 + 间距 + 半栏」，这块只吃左边那份
        Spacer(modifier = Modifier.weight(1f))
    }
}

internal fun LazyListScope.audioHomeContent(
    data: AudioPageData,
    sectionOrder: List<AudioSection>,
    onMusicClick: (MusicItem, List<MusicItem>) -> Unit,
    onLongClick: (MusicItem) -> Unit,
    onAlbumClick: (AlbumData, Rect) -> Unit,
    onCategoryEnter: (AudioCategory, Rect) -> Unit,
    onLyricPlay: (MusicItem, Long) -> Unit,
    onEditSections: () -> Unit,
    // 歌词块的状态（抽中的歌 / 抽中的两句）。**必须由页面级持有**：
    // 这个 item 滚出视口会被销毁，状态若留在 item 里，滚回来就会重新抽一次
    // （2026-11-28 用户「滑到下面看内容，再回到顶部就变了」）。见 rememberLyricPreview。
    lyricPreview: LyricPreviewState,
    // 板块骨架的扫光相位（2026-11-28 用户「添加加载骨架」）。
    // 同样必须页面级持有 —— 在 item 里 remember 会在滚动中反复重建动画。
    shimmer: ShimmerState,
    // 2026-11-25 用户「触发刷新动画的位置不对，你要做在歌词块下面，近期上新上面」：
    // 刷新提示以 slot 形式传进来，由歌词块这个 item 在末尾发出去 ——
    // 这样它就正好落在「歌词块下方、近期上新上方」，而不是被 PullToRefresh 画到整页顶部。
    lyricBottomSlot: (@Composable () -> Unit)? = null,
    /**
     * 是否把「音乐库」与「专辑速听」并排显示。
     *
     * 2026-11-30 用户「优化大屏时的音乐库和专辑速听显示，他们改成并列显示，
     * 一行显示这两个，不做成一个一个」。由页面按窗口宽度决定（大屏 true）。
     */
    mergeLibraryWithAlbums: Boolean = false,
    /**
     * 设置里「YH的深夜FM」开关（2026-12-21 FM 板块随它显隐）。
     * 关闭时 [AudioSection.FmGrid] 整个不渲染（排序弹窗里那一项仍保留，用户的顺序不丢）。
     */
    fmEnabled: Boolean = true,
) {
    // 整页浮现的序号表：按用户排好的板块顺序累加，保证错开从页首连续铺到页尾。
    val revealBase = revealIndexBase(sectionOrder)

    sectionOrder.forEach { section ->
        val base = revealBase[section] ?: 0
        when (section) {
            AudioSection.LyricPreview -> item(key = "audio_lyric_preview") {
                // 2026-12-12 用户「有些歌没歌词你直接把歌名和作者名写在歌词块了。没歌词的你要直接过滤掉」：
                // 读完了、且过滤后一句有效歌词都不剩 ⇒ 这首歌没歌词，**整块不渲染**
                // （连骨架也不画，否则会留一片空白等一个永远不会来的内容）。
                // 只把刷新提示 slot 照旧发出去，保持「歌词块下方」的位置语义不变。
                val noLyric = lyricPreview.loaded && lyricPreview.hasNoLyric
                if (noLyric) {
                    lyricBottomSlot?.invoke()
                    return@item
                }
                // 歌词块也走交叉容器（2026-11-28 用户「过渡是自然了，但内容更加对不上了」）：
                // 原先它只挂了 revealBlock —— 骨架期 alpha 0 占位、内容不显示，
                // 数据一到两句歌词凭空冒出来，把下面整块推下去。现在它有同构骨架。
                //
                // 就绪条件：抽中的歌已定 且 歌词读完。
                RevealSwitcher(
                    loading = lyricPreview.song == null || !lyricPreview.loaded,
                    skeleton = { AudioSkeletonLyricPreview(shimmer) },
                ) {
                    // 仍然挂页面级浮现序号：歌词块是页首第一块，让它领起整页的错开节奏。
                    Box(modifier = Modifier.revealBlock(base)) {
                        AudioLyricPreview(
                            state = lyricPreview,
                            onPlayAt = onLyricPlay,
                        )
                    }
                }
                // 2026-11-25 用户「触发刷新动画的位置不对，你要做在歌词块下面，近期上新上面」：
                // 刷新提示挂在歌词块这个 item 的最后一段 —— 视觉上就是歌词块下方、
                // 近期上新上方，不再由 PullToRefresh 画到整页顶端。
                lyricBottomSlot?.invoke()
            }

            AudioSection.RecentlyAdded -> item(key = "recently_added_carousel") {
                // 骨架/内容交叉切换：数据到位时骨架淡出、内容自上而下逐块浮现。
                //
                // 2026-11-28 用户「骨架和实际内容的板式相差有点大……不像我们的根本不连贯」：
                // 骨架**复刻真卡的容器**（同一张 20dp 圆角的卡，封面 + 信息色带 + 压在色带上的
                // 文字条），所以数据到位是「往骨架里填内容」，不是「换一版」。
                // 标题两边都画同一句真文字、落在同一位置 —— 交叉时两层像素重合，看不出来。
                RevealSwitcher(
                    loading = data.isLoading,
                    skeleton = { AudioSkeletonRecentlyAdded(shimmer) },
                ) {
                    // 2026-11-25 用户「近期上新重新加上小标题」
                    // 2026-11-30 用户「近期上新标题右侧（相当于随机推荐的刷新按钮的位置）
                    // 帮我加一个设置编辑按钮，图标用 miuix 的 Edit，点击之后允许编辑
                    // 近期上新显示的内容」。
                    var showRecentSourcesSheet by remember { mutableStateOf(false) }
                    Box(modifier = Modifier.revealBlock(base)) {
                        AudioSectionTitle(
                            title = tr("近期上新", ja = "新着", en = "Recently added", hk = "近期上新"),
                            trailing = {
                                AudioSectionEditButton(
                                    onClick = { showRecentSourcesSheet = true },
                                )
                            },
                        )
                    }
                    // 与音频页那个「自定义」弹窗（HomeAudioPage:510）同一处理：经 RootOverlay
                    // 上浮到根级浮层宿主，画在底栏与 mini 播放器之上。直接内联会因为
                    // 它处在 LazyColumn item 里，被 NavGraph 中 zIndex(4.2f) 的底栏 / mini 播放器盖住。
                    RootOverlay {
                        RecentSourcesSheet(
                            show = showRecentSourcesSheet,
                            selected = data.recentSources,
                            onDismiss = { showRecentSourcesSheet = false },
                            onToggle = { data.onToggleRecentSource(it) },
                        )
                    }
                    Box(modifier = Modifier.revealBlock(base + 1)) {
                        RecentlyAddedCarousel(
                            songs = data.recentSongs,
                            onMusicClick = { item -> onMusicClick(item, data.recentSongs) },
                            onLongClick = onLongClick,
                        )
                    }
                }
            }

            AudioSection.RandomRecommend -> item(key = "random_recommend_section") {
                RevealSwitcher(
                    loading = data.isLoading,
                    skeleton = { AudioSkeletonRandomRecommendation(shimmer) },
                ) {
                    Box(modifier = Modifier.revealBlock(base)) {
                        RandomRecommendationSection(
                            list = data.randomRecommendationList,
                            onMusicClick = { item -> onMusicClick(item, data.randomRecommendationList) },
                            onLongClick = onLongClick,
                            onRefresh = data.onReshuffleRandom,
                        )
                    }
                }
            }

            AudioSection.CategoryGrid -> item(key = "audio_library_grid") {
                // 2026-11-30 用户「优化大屏时的音乐库和专辑速听显示，他们改成并列显示，
                // 一行显示这两个，不做成一个一个」：
                // 大屏（宽屏）把「音乐库」与「专辑速听」并排放在**同一个 item** 里各占一半宽度；
                // 窄屏保持原样（各自一个 item、上下排列）。
                //
                // 2026-12-06 用户「隐藏音乐库或者专辑速听其中一个时并不生效（大屏时）」：
                // 并列时这一项只在排序里「音乐库」出现的位置渲染，而顺序表已被可见性过滤——
                // 把「音乐库」隐藏后，这个 item 根本不进列表，**顺带把「专辑速听」也一起吞了**；
                // 反过来隐藏「专辑速听」时下面那一支又被 `mergeLibraryWithAlbums` 跳过，
                // 于是「音乐库」那半边的宽度还占着、右边空掉。
                // 修法：合并模式下两个板块在此**各自判断可见性**，只剩一个时让它独占整行。
                // 2026-12-06 用户「如果关掉音乐库只留下专辑速听，专辑速听会很大。
                // 我希望关掉音乐库只是单纯把专辑速听那一块左移，而不是放大」：
                // 合并模式下单独出现的板块**不独占整行**，仍取半栏宽、靠左对齐 ——
                // 宽度沿用并列时的 `(整行 − 左右边距 − 栏间距) / 2`，只是不再拉伸。
                val showLibrary = AudioSection.CategoryGrid in sectionOrder
                val showAlbums = AudioSection.AlbumSpeedListen in sectionOrder
                Box(modifier = Modifier.revealBlock(base)) {
                    if (mergeLibraryWithAlbums && showLibrary && showAlbums) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = AudioMergeHorizontalPadding),
                            horizontalArrangement = Arrangement.spacedBy(AudioMergeGap),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                AudioLibraryGridSection(onEnter = onCategoryEnter)
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                RevealSwitcher(
                                    loading = data.isLoading,
                                    skeleton = { AudioSkeletonAlbumSpeedListen(shimmer) },
                                ) {
                                    AlbumSpeedListenSection(
                                        albumList = data.albumList,
                                        onAlbumClick = onAlbumClick,
                                    )
                                }
                            }
                        }
                    } else if (showLibrary) {
                        // 只剩音乐库：同样保持半栏，左侧对齐
                        MergedHalfSlot(enabled = mergeLibraryWithAlbums) {
                            AudioLibraryGridSection(onEnter = onCategoryEnter)
                        }
                    } else {
                        MergedHalfSlot(enabled = mergeLibraryWithAlbums) {
                            RevealSwitcher(
                                loading = data.isLoading,
                                skeleton = { AudioSkeletonAlbumSpeedListen(shimmer) },
                            ) {
                                AlbumSpeedListenSection(
                                    albumList = data.albumList,
                                    onAlbumClick = onAlbumClick,
                                )
                            }
                        }
                    }
                }
            }

            AudioSection.AlbumSpeedListen -> {
                // 合并模式下这一块由上面 CategoryGrid 那个 item 接管（两个板块共用一处渲染，
                // 否则会画两遍）—— **但前提是那个 item 真的存在**。
                // 2026-12-06：`sectionOrder` 是**已按可见性过滤**的列表（HomeAudioPage 的
                // visibleSections），隐藏「音乐库」后 `CategoryGrid` 整个不在里面，
                // 于是两个板块一起消失。所以这里按「CategoryGrid 是否在列表里」决定：
                //   · 窄屏 → 各自独立成 item；
                //   · 合并 + CategoryGrid 在位 → 跳过（上面已画）；
                //   · 合并 + CategoryGrid 不在位（音乐库被隐藏）→ 由本项单独渲染，
                //     仍取半栏宽、靠左（不放大）。
                val mergedIntoLibrary = mergeLibraryWithAlbums &&
                    AudioSection.CategoryGrid in sectionOrder
                if (!mergedIntoLibrary) {
                    item(key = "album_speed_listen_section") {
                        RevealSwitcher(
                            loading = data.isLoading,
                            skeleton = { AudioSkeletonAlbumSpeedListen(shimmer) },
                        ) {
                            Box(modifier = Modifier.revealBlock(base)) {
                                MergedHalfSlot(enabled = mergeLibraryWithAlbums) {
                                    AlbumSpeedListenSection(
                                        albumList = data.albumList,
                                        onAlbumClick = onAlbumClick,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 「FM」方块板块（2026-12-21 用户「在音频页的专辑速听下面新增之前就有的 FM 板块」）：
            // 与「音乐库」同款方块网格，四块 = FMS1 / FMS2 / FMS3 / 我的收藏。
            // 设置里「YH的深夜FM」关闭时整个板块不渲染；FM 是静态资源，不需要骨架。
            AudioSection.FmGrid -> if (fmEnabled) {
                item(key = "audio_fm_grid") {
                    Box(modifier = Modifier.revealBlock(base)) {
                        AudioFmGridSection(onEnter = onCategoryEnter)
                    }
                }
            }
        }
    }

    // 最下面的「自定义」按钮：打开板块排序的连底弹窗（不参与排序，永远在最后）
    item(key = "audio_section_customize") {
        AudioSectionCustomizeButton(onClick = onEditSections)
    }

    item(key = "audio_bottom_spacer") {
        Spacer(modifier = Modifier.height(20.dp))
    }
}
