package com.sennagiapp.mgaide.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalConfiguration
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 音频页各板块的**加载骨架**。
 *
 * ── 原则一：骨架复用真卡的同一个容器，只把叶子换成灰块 ──
 *
 * 2026-11-28 用户「骨架和实际内容的板式相差有点大……他们的我看着就像往骨架里填内容一样，
 * 不像我们的根本不连贯」—— 这句话点出的正是之前写错的地方。
 *
 * 上一版把骨架当成「另一套 UI」来画：在页面底色上摆一个灰方块当封面、再在它**下面**
 * 摆两条灰条当文字。而真卡是一整张卡（20dp 圆角 · 封面 · 卡片自己的信息色带 · 压在色带上的
 * 白字）。两者是**不同的结构**，所以数据一到，文字要从卡外跳进卡内、卡片凭空长出圆角和底色，
 * 看着就是「换了一版」而不是「填进去」。
 *
 * 现在按业界通行做法（Nielsen Norman「structural parity」/ M3 Skeleton Standards）：
 *  · **容器照抄**：圆角、底色、内距、对齐方式全部沿用真组件；
 *  · **只换叶子**：`AsyncImage` → 灰块、`Text` → 灰条，位置尺寸一点不动。
 * 于是骨架与真内容同构，数据到位只是把灰块换成图/字，卡片本身原地不动。
 *
 * ── 原则二：灰的层次要跟真卡的层次对应 ──
 *
 *  · **卡底**一律用 `surfaceContainer`（与真卡完全同一个 token），所以「这是一张卡」一眼可见；
 *  · **卡内叶子**用 `onSurface` 低透明（比卡底再深/浅一档），看着像「填在卡里的东西」。
 *
 * 之前几个板块拿 `onSurface.copy(alpha = 0.04f)` 当卡底 —— 浅色主题下几乎等于页面底色，
 * 「卡」根本不存在，所以怎么对尺寸都不像。这是本次一并修掉的。
 *
 * ── 原则三：骨架里的板块标题画**真实文字**，不画灰条 ──
 *
 * 标题是静态文案，不依赖数据。骨架与内容两侧都渲染同一句真文字、落在同一位置，
 * 交叉淡出时两层完全重合 —— 视觉上标题恒定不动。
 * 反之若骨架这侧画一条灰条，切换时「灰条 → 真文字」会明显跳一下，那是另一处不连贯。
 *
 * 骨架本身不参与浮现（加载期必须完整可见），只由 `RevealSwitcher` 跟着时间轴整体淡出。
 */

/** 骨架叶子：一个带扫光的圆角块。只描述形状，扫光交给 [shimmerEffect]。 */
@Composable
private fun SkeletonBlock(
    shimmer: ShimmerState,
    modifier: Modifier = Modifier,
    corner: Int = 8,
    shape: Shape = RoundedCornerShape(corner.dp),
) {
    Box(modifier = modifier.clip(shape).shimmerEffect(shimmer))
}

/**
 * 每个板块占几个「浮现块」——用于把序号沿整页连续排下去。
 *
 * 与 `audioHomeContent` 里实际包 `revealBlock` 的层数必须一致，
 * 否则序号会断档（表现为某块等太久才出现）。
 *
 * 除「歌词块」和「音乐库」外都是 2 块：**标题一块、数据区一块**。
 */
internal fun AudioSection.revealBlockCount(): Int = when (this) {
    AudioSection.LyricPreview -> 1
    AudioSection.RecentlyAdded -> 2
    AudioSection.RandomRecommend -> 1
    AudioSection.CategoryGrid -> 1
    AudioSection.AlbumSpeedListen -> 1
    // FM 板块（2026-12-21）：与音乐库同款，一个 revealBlock 包住标题 + 网格
    AudioSection.FmGrid -> 1
}

/** 按用户排好的板块顺序，算出每个板块的起始序号。 */
internal fun revealIndexBase(sectionOrder: List<AudioSection>): Map<AudioSection, Int> {
    var cursor = 0
    val result = LinkedHashMap<AudioSection, Int>(sectionOrder.size)
    sectionOrder.forEach { section ->
        result[section] = cursor
        cursor += section.revealBlockCount()
    }
    return result
}

// ── 近期上新 ────────────────────────────────────────────────────────────────

/** 与 RecentlyAddedCarousel 同一组几何（卡宽 220 / 信息区 70 / 圆角 20 / 间距 12）。 */
private val RecentCardWidth = 220.dp
private val RecentInfoHeight = 70.dp
private val RecentCorner = 20.dp
private val RecentPageSpacing = 12.dp

/**
 * 「近期上新」骨架：**标题真文字 + 一整张 220×290 的卡**，与真板块逐层对应。
 *
 * 真卡 = Card(20dp 圆角) 里 { 顶部 220dp 封面 · 下方 70dp 信息色带 · 色带上压着白字 }。
 * 骨架完全照这个结构来：
 *
 *  ┌──────────────┐ ← 卡外框（20dp 圆角，把上下两块一起剪进来）
 *  │    封面灰块    │  220dp
 *  ├──────────────┤
 *  │ ▁▁▁▁▁▁       │  70dp 信息色带（深一档，模拟「封面主色压暗 48%」）
 *  │ ▁▁▁▁         │        文字条压在色带上（不是压在页面底色上）
 *  └──────────────┘
 *
 * 上一版是「220 灰方块 + 卡外两条灰条」，数据一到文字要从卡外跳进卡内 —— 这就是不连贯的来源。
 */
@Composable
internal fun AudioSkeletonRecentlyAdded(shimmer: ShimmerState) {
    // 标题画**真文字**：与内容侧那一份完全重合，交叉淡出时像素一致，看不出来。
    AudioSectionTitle(title = tr("近期上新", ja = "新着", en = "Recently added", hk = "近期上新"))
    // 数据区：与真 pager 同高（290dp）、同两侧内缩
    //
    // ⚠️ 摆放不能再走 Row / wrapContentWidth(unbounded)（2026-11-28 实机截图发现骨架卡片
    // 贴屏幕左边缘、少了 16dp 起始内缩）。改成盒子里**绝对定位**：`MatchParentSize` 的子
    // 节点不参与父 `Box` 的尺寸协商，内容超出盒子时也不会把盒子撑大/被居中，位置由
    // `contentPadding + index * (pageWidth + pageSpacing)` 算出来，与真 pager 逐像素一致。
    // 第一张 x=16dp、第二张 x=16+220+12。
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = AudioSectionBottomSpacing)
            .height(RecentCardWidth + RecentInfoHeight)
            .clipToBounds(),
    ) {
        // 一张完整 + 一张露头，位置与真 pager 完全一致
        SkeletonRecentCard(
            shimmer = shimmer,
            modifier = Modifier
                .matchParentSize()
                .wrapContentSize(Alignment.TopStart)
                .offset(x = AudioContentInset),
        )
        SkeletonRecentCard(
            shimmer = shimmer,
            modifier = Modifier
                .matchParentSize()
                .wrapContentSize(Alignment.TopStart)
                .offset(x = AudioContentInset + RecentCardWidth + RecentPageSpacing),
        )
    }
}

/** 一张近期上新卡的骨架：外框与信息区照抄真卡，只有封面和文字是灰的。 */
@Composable
private fun SkeletonRecentCard(shimmer: ShimmerState, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(RecentCardWidth)
            .height(RecentCardWidth + RecentInfoHeight)
            // 整卡一次剪裁：封面与信息色带是同一张卡的两段，不能各自剪出接缝
            .clip(RoundedCornerShape(RecentCorner)),
    ) {
        // 封面 220dp：真卡这里是 AsyncImage（不带自己的圆角，靠 Card 裁），骨架同款
        SkeletonBlock(
            shimmer = shimmer,
            modifier = Modifier.fillMaxWidth().height(RecentCardWidth),
            shape = RoundedCornerShape(0.dp),
        )
        // 信息区 70dp：真卡是「封面主色压暗 48%」的纯色带（无纹理、不扫光），
        // 骨架用比封面深一档的实色模拟 —— 「卡片下半段是色带」这件事仍然成立。
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(RecentInfoHeight)
                .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.10f)),
        )
        // 文字压在这条色带上，位置与真卡一致：左右 18dp、底 14dp、两行间距 2dp
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(
                    start = 18.dp,
                    end = 18.dp,
                    bottom = 14.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            // 歌名 body1 Bold
            SkeletonBlock(
                shimmer = shimmer,
                modifier = Modifier.fillMaxWidth(0.62f).height(18.dp),
                corner = 5,
            )
            // 歌手 footnote1
            SkeletonBlock(
                shimmer = shimmer,
                modifier = Modifier.fillMaxWidth(0.40f).height(14.dp),
                corner = 5,
            )
        }
    }
}

// ── 随机推荐 ────────────────────────────────────────────────────────────────

/** 融合卡单行高度（真组件 72dp = 封面 48 + 上下各 12）。 */
private val RecommendRowHeight = 72.dp

/**
 * 「随机推荐」骨架的数据区：一列三行拼成一张融合卡，与 RandomRecommendationItemCard 对应。
 *
 * 每行照抄真组件：
 *  · 行 72dp、底色 `surfaceContainer`、首行圆上/末行圆下/中间直角（同一套分段圆角）；
 *  · 行内左右 12dp、封面 48dp / 10dp 圆角、文字左距 16dp、歌名与歌手间距 4dp；
 *  · **右侧留出 40dp 的「更多」按钮位** —— 真卡这个位置被按钮占着，文字列可用宽度因此少 40dp。
 *    上一版漏了它，文字条一路顶到最右，宽度全是错的。
 */
@Composable
internal fun AudioSkeletonRandomRecommendation(shimmer: ShimmerState) {
    // 标题画**真文字**，与内容侧重合。
    //
    // ⚠️ 末尾那个 40dp 空位不能省：真标题行右侧挂着 40dp 的「换一批」圆钮，
    // 标题行的高度因此由它撑着（40dp > 文字行高）。骨架这侧若只画文字，
    // 这一行会矮约 18dp —— 数据一到下面整块内容就往下跳一下，正是「不连贯」的观感。
    // 这里放一个 40dp 的透明占位，只保留几何、不呈现任何可点的东西。
    AudioSectionTitle(
        title = tr("随机推荐", ja = "ランダムおすすめ", en = "Random picks", hk = "隨機推薦"),
        trailing = { Spacer(modifier = Modifier.size(40.dp)) },
    )
    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(bottom = AudioSectionBottomSpacing)) {
        // 与真组件同一套列宽：竖屏列宽吃满可用宽（左右各 16dp），
        // 平板固定 480dp（2026-12-15 用户「平板下的随机推荐保持一张卡宽480dp就行」），
        // 手机横屏固定 240dp。
        val isTablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
        val columnWidth = when {
            isTablet -> RandomTabletColumnWidth
            maxWidth < 600.dp -> maxWidth - AudioContentInset * 2
            else -> RandomColumnWidth
        }
        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = AudioContentInset)) {
            Column(modifier = Modifier.width(columnWidth)) {
                repeat(3) { rowIndex ->
                    SkeletonRecommendationRow(shimmer = shimmer, rowIndex = rowIndex)
                }
            }
        }
    }
}

/** 融合卡里的一行骨架（分段圆角与真组件 `randomRowShape` 同款）。 */
@Composable
private fun SkeletonRecommendationRow(shimmer: ShimmerState, rowIndex: Int) {
    val rowShape = when (rowIndex) {
        0 -> RoundedCornerShape(topStart = RecentCorner, topEnd = RecentCorner)
        2 -> RoundedCornerShape(bottomStart = RecentCorner, bottomEnd = RecentCorner)
        else -> RoundedCornerShape(0.dp)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(RecommendRowHeight)
            .clip(rowShape)
            // 真卡的卡底就是 surfaceContainer，骨架必须用同一个 token ——
            // 「这一行是一张卡」才立得住（上一版用 onSurface 0.04，等于没有卡）。
            .background(MiuixTheme.colorScheme.surfaceContainer, rowShape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 封面 48dp / 10dp 圆角
        SkeletonBlock(shimmer = shimmer, modifier = Modifier.size(48.dp), corner = 10)
        Column(modifier = Modifier.weight(1f).padding(start = 16.dp)) {
            // 歌名 16sp Bold
            SkeletonBlock(
                shimmer = shimmer,
                modifier = Modifier.fillMaxWidth(0.58f).height(16.dp),
                corner = 5,
            )
            Spacer(modifier = Modifier.height(4.dp))
            // 歌手 13sp
            SkeletonBlock(
                shimmer = shimmer,
                modifier = Modifier.fillMaxWidth(0.36f).height(13.dp),
                corner = 5,
            )
        }
        // 右侧「更多」按钮位：真卡是 40dp 圆形可点区 + 22dp 图标。
        // 骨架只留几何 —— 有这一块，文字列的宽度才是对的。
        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
            SkeletonBlock(shimmer = shimmer, modifier = Modifier.size(22.dp), corner = 6)
        }
    }
}

// ── 音乐库 ──────────────────────────────────────────────────────────────────

/** 方块高度（真组件 80dp）。 */
private val LibraryTileHeight = 80.dp

/**
 * 「音乐库」骨架的整体（这个板块的标题也归它，因为真组件把标题和网格写在同一个
 * Composable 里、且是纯本地数据不需要等）。
 *
 * 方块 = `surfaceContainer` 的卡（18dp 圆角）+ 内部「图标居上、文字居下」两个叶子，
 * 与真方块的 `Arrangement.SpaceBetween` 对位。
 * 上一版连方块底色也写成 `onSurface 0.05`，浅色主题下四个方块几乎看不见、只剩小灰块飘着。
 */
@Composable
internal fun AudioSkeletonLibraryGrid(shimmer: ShimmerState) {
    Column(modifier = Modifier.padding(bottom = AudioSectionBottomSpacing)) {
        AudioSectionTitle(title = tr("音乐库", ja = "ミュージックライブラリ", en = "Music library", hk = "音樂庫"))
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().padding(horizontal = AudioContentInset),
        ) {
            val gap = 12.dp
            val columns = if (maxWidth >= 600.dp) 4 else 2
            // 真组件固定 4 个分类（AudioCategory.entries）
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                (0 until 4).chunked(columns).forEach { rowIndices ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        rowIndices.forEach {
                            SkeletonLibraryTile(shimmer = shimmer, modifier = Modifier.weight(1f))
                        }
                        // 末行不满时补空位，保证每块宽度与上面几行一致（真组件同款）
                        repeat(columns - rowIndices.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/** 一块入口方块的骨架：卡底 + 图标位 + 文字位。 */
@Composable
private fun SkeletonLibraryTile(shimmer: ShimmerState, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(LibraryTileHeight)
            .clip(RoundedCornerShape(18.dp))
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // 图标位（真方块 24dp，靠上）
            SkeletonBlock(shimmer = shimmer, modifier = Modifier.size(24.dp), corner = 6)
            // 文字位（真方块 15sp 单行，靠下）
            SkeletonBlock(
                shimmer = shimmer,
                modifier = Modifier.fillMaxWidth(0.62f).height(15.dp),
                corner = 4,
            )
        }
    }
}

// ── 专辑速听 ────────────────────────────────────────────────────────────────

/**
 * 「专辑速听」骨架：标题真文字 + 两张正方封面 + 专辑名，与 AlbumSpeedListenCard 对位
 * （封面 20dp 圆角、间距 15dp、封面下 8dp、标题 16sp）。
 *
 * 真卡没有额外底色 —— 封面自己就是卡（`Card(cornerRadius = 20)` 包住封面）。
 * 所以这里也用 20dp 圆角的灰块直接充当「卡」，不再套一层 surfaceContainer。
 */
@Composable
internal fun AudioSkeletonAlbumSpeedListen(shimmer: ShimmerState) {
    AudioSectionTitle(title = tr("专辑速听", ja = "アルバムをざっと聴く", en = "Album quick listen", hk = "專輯速聽"))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AudioContentInset)
            .padding(bottom = AudioSectionBottomSpacing),
        horizontalArrangement = Arrangement.spacedBy(15.dp),
    ) {
        repeat(2) {
            Column(modifier = Modifier.weight(1f)) {
                SkeletonBlock(
                    shimmer = shimmer,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                    corner = 20,
                )
                Spacer(modifier = Modifier.height(8.dp))
                // 专辑名 16sp —— 条高取 21dp，对齐 16sp 的实际行高（约 1.3 倍），
                // 少一点都会让骨架比真卡矮，数据一到整块往下长。
                SkeletonBlock(
                    shimmer = shimmer,
                    modifier = Modifier.fillMaxWidth(0.62f).height(21.dp),
                    corner = 5,
                )
            }
        }
    }
}
