package com.sennagiapp.mgaide.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlinx.coroutines.delay
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import com.sennagiapp.mgaide.ui.theme.AppIcons
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.sennagiapp.mgaide.ui.components.OverlayBackConfirmGate
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.ui.components.mgaideSheetContentInset
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.SheetGlassIconButton
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyGridState
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons







import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
import top.yukonga.miuix.kmp.utils.pressable
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton

/**
 * 音频页首页的板块（2026-11-25 用户「音频页最下面加一个编辑按钮，点击之后出现一个连底弹窗
 * 可以排序音频页内容的顺序」）。
 *
 * 顺序持久化在 `mgaide_prefs` 的 `audio_section_order` 里（逗号分隔的 enum name）。
 * 底部「编辑」按钮、底部留白不属于板块，永远排在最后。
 */
internal enum class AudioSection {
    // 2026-11-28 用户「现在和音频页的内容对不上了呀，合并了很多，你显示的内容也要改了呀」：
    // 排序弹窗那一行不能只显示枚举的短名，得说清「排的这块在首页上到底是什么」。
    // 标题沿用首页板块自己的名字（与卡片里那句真文字一致），副标题一行讲清内容来源，
    // 用户拖动时才对得上号。
    // 2026-12-11 用户「音频页底部那个自定义呼出的自定义弹窗里面的内容似乎没有英文翻译，
    // 请补充」——真因不是没写翻译，而是**写在 enum 初始化里被固化了**：
    // 原来 `LyricPreview(tr(...))` 这种写法，`tr()` 在**枚举类首次加载时**就执行一次并写死，
    // 之后进程内切换语言只 recreate 不重启进程，枚举早已初始化，名称永远停在上次的旧语言。
    // 现在改成**不持有字符串**，用下面的纯枚举 + [title] / [subtitle] 在**每次组合时**求值，
    // 切语言后 recreate 重新组合，文案就跟着变。
    LyricPreview {
        override fun subtitle() = tr("随机一首歌的两句歌词，点歌词从那句开始播", ja = "ランダムな曲の2行の歌詞。タップした行から再生します", en = "Two lines from a random song. Tap a line to play from there", hk = "隨機一首歌嘅兩句歌詞，點歌詞由嗰句開始播")
    },
    RecentlyAdded {
        override fun subtitle() = tr("按歌曲日期取最近 12 首，横滑大卡", ja = "曲の日付が新しい12曲。横スワイプの大カード", en = "Latest 12 songs by date, swipeable cards", hk = "按歌曲日期攞最近 12 首，橫滑大卡")
    },
    RandomRecommend {
        override fun subtitle() = tr("从全库随机抽三首，点右上角换一批", ja = "ライブラリから3曲をランダムに。右上で入れ替え", en = "Three random songs from the library. Tap top right to shuffle", hk = "由全庫隨機抽三首，點右上角換一批")
    },
    // 2026-11-28 用户「底下的常规曲库、线下Live、直播切片、语音素材改造成如图这种方块」：
    // 原来四个独立板块（各自一条横滑歌曲卡）合并成这一个「音乐库」方块入口板块 ——
    // 方块本身就是入口，点进各自的完整列表页（HomeCategoryScreen）。
    // 副标题必须把合并进来的四项点名，否则老用户会以为那四块被删了。
    CategoryGrid {
        override fun subtitle() = tr("常规曲库、线下 Live、直播切片、语音素材四个入口", ja = "通常ライブラリ、ライブ、配信切り抜き、音声素材の4つ", en = "Library, live, stream clips and voice assets", hk = "常規曲庫、線下 Live、直播切片、語音素材四個入口")
    },
    AlbumSpeedListen {
        override fun subtitle() = tr("两张专辑封面，点进专辑详情", ja = "2枚のアルバムカバー。タップで詳細へ", en = "Two album covers. Tap for details", hk = "兩張專輯封面，點入專輯詳情")
    },
    // 2026-12-21 用户「在音频页的专辑速听下面新增之前就有的 FM 板块。设计和音乐库一样」：
    // 与 CategoryGrid 同款方块入口，四块 = FMS1 / FMS2 / FMS3 / 我的收藏（FM 收藏）。
    // 默认顺序紧跟专辑速听（见 [DefaultOrder]，entries 顺序即默认）。
    // 设置里「YH的深夜FM」关闭时整个板块不渲染，但排序弹窗里仍保留这一项 ——
    // 用户的自定义顺序不会因为临时关掉开关而丢。
    FmGrid {
        override fun subtitle() = tr("YH 的深夜 FM 三季与 FM 收藏四个入口", ja = "YHの深夜FM シーズン3つとFMのお気に入り、全4つ", en = "Three seasons of YH's late-night FM and FM favorites", hk = "YH 的深夜 FM 三季與 FM 收藏四個入口")
    };

    /**
     * 板块在首页 / 排序弹窗里显示的名字。
     *
     * ⚠️ 必须是**函数**，不能在枚举构造参数里写 `tr(...)`：enum 是进程级单例，
     * 构造参数里的 `tr()` 只在首次加载执行一次，进程内切语言（recreate 不重启）后会卡在旧语言。
     * 只有每次组合时调用，才能跟着 [com.sennagiapp.mgaide.ui.i18n.AppLanguage.resolved] 变。
     */
    fun title(): String = when (this) {
        LyricPreview -> tr("歌词显示", ja = "歌詞表示", en = "Lyrics display", hk = "歌詞顯示")
        RecentlyAdded -> tr("近期上新", ja = "新着", en = "Recently added", hk = "近期上新")
        RandomRecommend -> tr("随机推荐", ja = "ランダムおすすめ", en = "Random picks", hk = "隨機推薦")
        CategoryGrid -> tr("音乐库", ja = "ミュージックライブラリ", en = "Music library", hk = "音樂庫")
        AlbumSpeedListen -> tr("专辑速听", ja = "アルバムをざっと聴く", en = "Album quick listen", hk = "專輯速聽")
        FmGrid -> tr("FM", ja = "FM", en = "FM", hk = "FM")
    }

    /** 排序弹窗里的第二行小字：这块板在首页上实际展示什么。同样每次组合时求值。 */
    abstract fun subtitle(): String

    companion object {
        /** 升级口径 / 首次进入时的默认顺序 */
        val DefaultOrder: List<AudioSection> = entries.toList()

        /**
         * 老偏好里的板块名 → 现在对应的板块。
         *
         * 四个分类板块合并成 [CategoryGrid] 后，老用户的 `audio_section_order` 里还留着
         * `CategoryLibrary/CategoryLive/CategorySlice/CategoryMaterial` 四个名字。
         * 直接按名字查会查不到、被当成「缺失板块」补到末尾，用户排好的位置就丢了。
         * 这里把它们都映射到 [CategoryGrid]：第一次出现的位置保留，后面三个被 distinct 掉。
         */
        private val legacyAliases: Map<String, AudioSection> = mapOf(
            "CategoryLibrary" to CategoryGrid,
            "CategoryLive" to CategoryGrid,
            "CategorySlice" to CategoryGrid,
            "CategoryMaterial" to CategoryGrid,
        )

        /**
         * 从偏好里还原顺序：认不出来的名字丢掉、缺失的板块补到末尾。
         * 这样以后往首页加新板块时，老用户不会因为顺序里没有它而永远看不到。
         */
        fun fromPrefs(raw: String?): List<AudioSection> {
            if (raw.isNullOrBlank()) return DefaultOrder
            val saved = raw.split(',')
                .mapNotNull { rawName ->
                    val name = rawName.trim()
                    entries.firstOrNull { it.name == name } ?: legacyAliases[name]
                }
                .distinct()
            return saved + DefaultOrder.filter { it !in saved }
        }

        fun toPrefs(order: List<AudioSection>): String = order.joinToString(",") { it.name }

        /**
         * 从偏好还原「被用户勾掉的板块」（2026-11-29 起排序弹窗带显示/隐藏）。
         *
         * 认不出来的名字直接丢 —— 与 [fromPrefs] 同一口径，别因为一条脏数据把整页清空。
         */
        fun hiddenFromPrefs(raw: String?): Set<AudioSection> {
            if (raw.isNullOrBlank()) return emptySet()
            return raw.split(',')
                .mapNotNull { name -> entries.firstOrNull { it.name == name.trim() } }
                .toSet()
        }

        /** 落盘顺序按枚举定义走，与用户勾选先后无关，避免每次写出的字符串都不一样。 */
        fun hiddenToPrefs(hidden: Set<AudioSection>): String =
            entries.filter { it in hidden }.joinToString(",") { it.name }
    }
}

/**
 * 「音乐库」方块入口板块（2026-11-28 用户「底下的常规曲库、线下Live、直播切片、语音素材
 * 改造成如图这种方块」，参考图：平板上 4~6 块一排、手机上两列，方块里图标居上、文字居下）。
 *
 * 原来这四个板块各自是一条横滑歌曲卡（[LibraryCategorySection] / [MaterialSection]），
 * 现在合并成这一个网格：方块本身就是入口，点进各自的完整列表页（[HomeCategoryScreen]）。
 *
 * 尺寸口径（照参考图量的）：方块**固定高 80dp**，宽度由列数均分 ——
 * 两张参考图里方块高度都在 78~80dp、宽度随列数变，所以固定高度比锁宽高比更接近原样。
 * 列数：与我的页小组件/曲库页同源（[libraryGridColumns]）——160dp 目标卡宽 + 12dp
 * 列间距连续计算（2~6 列随**实测可用宽**自适应），不再按「屏宽 ≥600dp 定 4 列」：
 * 大屏展开左侧栏后内容区变窄，列数会随之减掉（2026-12-05 用户反馈「右左侧栏时
 * 没有自动调整一行的数量」）。
 */
@Composable
internal fun AudioLibraryGridSection(
    onEnter: (AudioCategory, Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    AudioCategoryGridSection(
        title = tr("音乐库", ja = "ミュージックライブラリ", en = "Music library", hk = "音樂庫"),
        categories = AudioCategory.LibraryGroup,
        onEnter = onEnter,
        modifier = modifier,
    )
}

/**
 * 「FM」方块入口板块（2026-12-21 用户「在音频页的专辑速听下面新增之前就有的 FM 板块。
 * 设计和音乐库一样，分为 FmS1、FmS2、FmS3、我的收藏」）。
 *
 * 与 [AudioLibraryGridSection] 共用同一个网格渲染（[AudioCategoryGridSection]），
 * 只是标题与方块集合不同；四块点进去都是 [HomeCategoryScreen]，与音乐库四页同一套二级页。
 * 板块显隐还受设置里「YH的深夜FM」开关控制（关闭则整个板块不渲染，见 audioHomeContent）。
 */
@Composable
internal fun AudioFmGridSection(
    onEnter: (AudioCategory, Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    AudioCategoryGridSection(
        title = tr("FM", ja = "FM", en = "FM", hk = "FM"),
        categories = AudioCategory.FmGroup,
        onEnter = onEnter,
        modifier = modifier,
    )
}

/**
 * 「方块入口板块」的通用渲染：标题 + 按列数均分的多行方块。
 * 音乐库与 FM 两个板块都走这里，尺寸 / 圆角 / 按压反馈完全一致。
 */
@Composable
private fun AudioCategoryGridSection(
    title: String,
    categories: List<AudioCategory>,
    onEnter: (AudioCategory, Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(bottom = AudioSectionBottomSpacing)) {
        AudioSectionTitle(title = title)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AudioContentInset),
        ) {
            val gap = 12.dp
            // libraryGridColumns 吃含边距的整行宽（与 mineWidgetGridSpec 同一口径），
            // 这里补回左右 AudioContentInset 得到整行宽
            val rowWidth = maxWidth + AudioContentInset * 2
            val columns = if (rowWidth.value <= 0f) 2
            else libraryGridColumns(rowWidth.value.roundToInt()).coerceIn(2, 6)
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                categories.chunked(columns).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        rowItems.forEach { category ->
                            AudioLibraryTile(
                                category = category,
                                onClick = { bounds -> onEnter(category, bounds) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        // 末行不满时补空位，保证每块宽度与上面几行一致
                        repeat(columns - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

/** 方块高度（两张参考图实测 78~80dp）。 */
private val AudioLibraryTileHeight = 80.dp

/**
 * 一个「只存不通知」的矩形格子。
 *
 * 用途：接 `onGloballyPositioned` 的实时坐标。滚动时这个回调每帧都来，
 * 若写进 `mutableStateOf` 就会每帧触发重组；写普通字段则静默 —— 值照旧是最新的，
 * 只在点击那一刻被读一次。用于一镜到底的起点几何就够。
 */
internal class RectHolder(var value: Rect = Rect.Zero)

/** 方块里的图标：全部取 miuix 扩展图标，与文字同一色（onSurface）。 */
private val AudioCategory.tileIcon: androidx.compose.ui.graphics.vector.ImageVector
    get() = when (this) {
        AudioCategory.Library -> MgaideIcons.Music
        AudioCategory.Live -> MgaideIcons.Mic
        AudioCategory.Slice -> MgaideIcons.Cut
        AudioCategory.Material -> MgaideIcons.RecordingTape
        // FM 四块（2026-12-21）：三季各取一枚与「声音」相关的图标，收藏用 miuix 的 Favorite
        AudioCategory.FmS1 -> MgaideIcons.Music
        AudioCategory.FmS2 -> MgaideIcons.Mic
        AudioCategory.FmS3 -> MgaideIcons.Notes
        AudioCategory.FmFavorites -> MgaideIcons.Favorites
    }

/** 一块入口方块：底色 surfaceContainer，图标居上、文字居下，均左对齐。 */
@Composable
private fun AudioLibraryTile(
    category: AudioCategory,
    onClick: (Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(18.dp)
    // 方块自己的窗口矩形：一镜到底的形变起点几何（与专辑速听卡片同一个口径 ——
    // 点击时把当前快照传出去，MorphPageShell 用它当起点矩形）。
    //
    // ⚠️ 2026-11-28 性能修复：这里原本是 `var tileBounds by mutableStateOf(Rect.Zero)`，
    // 而 onGloballyPositioned 在**列表滚动时每帧都会回调**（节点位置变了）。
    // 每帧写一次 state = 每帧重组一次方块 → 首屏滚动掉帧的主要来源之一。
    // 现在存进一个普通容器：坐标照旧实时更新，但写它不引起重组，
    // 只有真正点下去那一刻把值读出来传给 morph。
    val boundsHolder = remember { RectHolder() }
    // 正被一镜到底展开的就是这块：原位 alpha 0 占位（仍参与测量，行布局不跳）。
    // 用户口径同专辑速听「图片区域触发即可」—— 方块整块都是入口，所以整块让位。
    val hiddenWhileMorphing = LocalMorphSourceCard.current.let {
        it is MorphSourceCard.Category && it.category == category
    }
    Box(
        modifier = modifier
            .height(AudioLibraryTileHeight)
            .onGloballyPositioned { coordinates ->
                val position = coordinates.positionInWindow()
                val size = coordinates.size
                boundsHolder.value = Rect(
                    position.x,
                    position.y,
                    position.x + size.width,
                    position.y + size.height,
                )
            }
            .alpha(if (hiddenWhileMorphing) 0f else 1f)
            .clip(shape)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .pressable(
                interactionSource = interaction,
                indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = androidx.compose.ui.semantics.Role.Button,
                onClick = { onClick(boundsHolder.value) },
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(
                imageVector = category.tileIcon,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = category.title,
                color = MiuixTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}

private val CustomizeButtonWidth = 300.dp

/**
 * 音频页最下面的「自定义」按钮：打开板块排序弹窗。
 *
 * 2026-11-25 用户口径演进：
 *  · 先要「音频页最下面加一个编辑按钮，点击之后出现一个连底弹窗可以排序音频页内容的顺序」；
 *  · 本轮改成「改名为自定义，去掉左侧图标，然后宽度改成固定300dp后居中显示。
 *    卡片样式改成和左侧栏的选中项的颜色一样的灰色即可」——
 *    所以：文案「自定义」、无图标、固定 300dp 居中、
 *    底色用侧栏选中项的灰（`GlassNavigationBarDefaults.indicatorColor()`，
 *    即 GlassNavigationRail / 底栏选中指示块同一个取色），文字走 onSurface。
 */
@Composable
internal fun AudioSectionCustomizeButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val indicator = top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults.indicatorColor()
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .padding(vertical = 8.dp)
                .width(CustomizeButtonWidth)
                .clip(RoundedCornerShape(16.dp))
                .background(indicator)
                .pressable(
                    interactionSource = interaction,
                    indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = androidx.compose.ui.semantics.Role.Button,
                    onClick = onClick,
                )
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = tr("自定义", ja = "カスタム", en = "Custom", hk = "自訂"),
                color = MiuixTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
/** `Modifier.clickable` 的小包装：只在这一处用到，避免到处都是 import。 */
private fun Modifier.androidxClickable(
    interaction: androidx.compose.foundation.interaction.MutableInteractionSource,
    onClick: () -> Unit,
): Modifier = this.clickable(
    interactionSource = interaction,
    indication = null,
    role = androidx.compose.ui.semantics.Role.Button,
    onClick = onClick,
)

/**
 * 音频页板块排序 / 显示弹窗（底部「自定义」按钮进来）。
 *
 * 2026-11-29 用户口径「优化音频页底部自定义按钮进去的排序弹窗，列表UI改成如图小米官方的样式。
 * 但是你得用miuix的组件去组成，不要自绘和用其它自制组件」。
 *
 * 视觉全部由 miuix 组件拼成，没有任何自绘：
 *  · 每块板一张 `miuix Card`（20dp 圆角、独立卡片、卡片间距 10dp）——
 *    对应参考图里那种「一行一张白卡」的分组；
 *  · 行内容 = 拖动手柄 + miuix `Text`（标题 / 副标题）+ miuix `Checkbox`（圆形勾选）；
 *  · 底部「还原」也是同一张 `Card`，文字走 `colorScheme.primary`。
 *
 * 交互口径：
 *  · 拖动手柄长按拖动排序（reorderable 库，与「我的」页标签排序同一套）；
 *  · 点行 / 点勾选框 = 在首页显示或隐藏这块板；
 *  · **至少留一块**：只剩最后一可见板块时勾选框禁用，避免把首页清空；
 *  · 8.6.643 用户「自定义弹窗的每一次调位都要触发系统震动、用户调整过程真实布局不调整，
 *    要用户点了右上角的打勾才调整」：整段编辑走**草稿态** —— 打开时快照当前顺序/可见性，
 *    拖动 / 勾选 / 还原都只改草稿，跨位即震；点右上角 ✓ 才经 [onCommit] 落到真实布局。
 *  · 8.6.643 用户「如果用户调整完没点打勾，通过系统返回或者点击弹窗外空白处想退出的话，
 *    就要弹出提示」：有未提交改动时走关闭（✕ / 返回 / 点弹窗外）先弹「退出自定义排序?」
 *    确认框，取消留在弹窗、确定丢弃草稿退出。
 */
@Composable
internal fun AudioSectionOrderSheet(
    show: Boolean,
    order: List<AudioSection>,
    hidden: Set<AudioSection>,
    // 8.6.642 用户「大屏时的音乐库和专辑速听因为是在同一行，所以自定义弹窗里它们也要
    // 在同一行。不过也支持用户单独把其中一个上下拉调整位置，然后它的右侧就要空出位置，
    // 原本在右侧的那个也就要靠左移动」（参考小米相册自定义弹窗）：
    // 大屏走 2 列 LazyVerticalGrid —— 「音乐库」「专辑速听」两个单格项相邻时自然同排；
    // 单独拖走一个后 Grid 自动流式补位（留下的靠左、右侧空出），其余板块整行（maxLineSpan）。
    pairLibraryWithAlbums: Boolean = false,
    onDismiss: () -> Unit,
    // 点右上角 ✓：把草稿一次落到真实布局（父级写 prefs）
    onCommit: (order: List<AudioSection>, hidden: Set<AudioSection>) -> Unit,
) {
    // 不能 `if (!show) return`：提前摘掉组合会让容器没机会播收起动画（同 MineTabOrderSheet）
    val haptics = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // 2026-11-29 用户「还原只显示了个头 + 滑动不了」的根因（与使用常识测试弹窗按钮那条同源）：
    // NexioUI 把整张卡片向下偏移「状态栏 + 5dp」（BlurBottomSheet.kt:291），卡片底边因此被
    // 推出屏幕外。列表内容按卡片自身高度排版、自认为放得下，所以既不会滚动，最后一项
    // （还原，56dp）也只露出上面一小截。底部必须把这段偏移原样补回来，否则补多少都不够。
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // 草稿态：打开时快照，拖动/勾选/还原只改草稿；✓ 才 onCommit 落盘
    //
    // 2026-12-21 用户「设置里的屏蔽开启后是全局屏蔽的，包括自定义弹窗」：设置 → 音频 →
    // 「YH的深夜FM」是**功能开关**（true = FM 可用，与 HomeAudioPage 的 fmEnabled 同一语义），
    // 关掉它才是屏蔽；屏蔽时 FM 板块要从这张弹窗里整体消失（不能拖、不能勾）。
    // 处理口径：**渲染层过滤，持久化保留**——草稿只装可见板块；提交 / 还原时把被屏蔽的板块
    // 按 `DefaultOrder` 的相对位置并回去。这样重新打开 FM 后板块回到原来的位置，
    // 用户在屏蔽期间对其它板块的排序也不会被丢掉。
    val fmEnabled = com.sennagiapp.mgaide.ui.settings.rememberYhFmEnabledState().value
    val blockedSections: Set<AudioSection> = remember(fmEnabled) {
        if (fmEnabled) emptySet() else setOf(AudioSection.FmGrid)
    }
    var draftOrder by remember(show, blockedSections) {
        mutableStateOf(order.filter { it !in blockedSections })
    }
    var draftHidden by remember(show, blockedSections) {
        mutableStateOf(hidden - blockedSections)
    }
    var showExitConfirm by remember { mutableStateOf(false) }
    val hasUnsaved = draftOrder != order.filter { it !in blockedSections } ||
        draftHidden != hidden - blockedSections
    // 2026-12-06 真机坐实：返回通道（navigationevent）拿到的是**首次组合那一帧**的闭包，
    // 里面捕获的 draftOrder/draftHidden/order 都是旧快照 —— 真机上 toggleDraft 明明把
    // draftHidden 改成了 [AlbumSpeedListen]，requestClose 里却读到草案 == 真值（hasUnsaved=false），
    // 确认框因此永不出现。用一个随状态刷新、且不参与重建的镜像把最新值带过去。
    val latestHasUnsaved = remember { mutableStateOf(false) }
    latestHasUnsaved.value = hasUnsaved
    fun requestClose() {
        if (latestHasUnsaved.value) showExitConfirm = true else onDismiss()
    }
    fun moveDraft(from: Int, to: Int) {
        if (from != to && from in draftOrder.indices && to in draftOrder.indices) {
            draftOrder = draftOrder.toMutableList().apply { add(to, removeAt(from)) }
        }
    }
    fun toggleDraft(section: AudioSection) {
        val next = if (section in draftHidden) draftHidden - section else draftHidden + section
        // 兜底：不允许把整页藏空（只剩一块可见时勾选框也禁用）
        if (draftOrder.any { it !in next }) draftHidden = next
    }
    /**
     * 把弹窗里看不到的（被屏蔽的）板块并回完整列表。
     *
     * 口径与 [AudioSection.Companion.fromPrefs] 的「缺失补位」一致，只是缺失项**不堆到末尾**，
     * 而是按默认顺序落回原位：以默认顺序为骨架，可见项按用户草稿顺序填入，屏蔽项插在
     * 默认顺序里它前一个可见项的后面。这样关掉屏蔽后 FM 板块回到原来的位置。
     */
    fun mergeBlocked(visible: List<AudioSection>): List<AudioSection> {
        if (blockedSections.isEmpty()) return visible
        val result = visible.toMutableList()
        AudioSection.DefaultOrder.forEachIndexed { idx, section ->
            if (section !in blockedSections) return@forEachIndexed
            // 默认顺序里它前面最近的、当前可见的那一项；找不到就放最前
            val anchor = AudioSection.DefaultOrder.take(idx).lastOrNull { it in result }
            val insertAt = anchor?.let { result.indexOf(it) + 1 } ?: 0
            result.add(insertAt.coerceIn(0, result.size), section)
        }
        return result
    }
    fun commitAndClose() {
        onCommit(mergeBlocked(draftOrder), draftHidden + blockedSections)
        onDismiss()
    }
    if (pairLibraryWithAlbums) {
        AudioSectionOrderGrid(
            show = show,
            order = draftOrder,
            hidden = draftHidden,
            statusBarPadding = statusBarPadding,
            navBarPadding = navBarPadding,
            onClose = ::requestClose,
            onMove = ::moveDraft,
            onToggleVisible = ::toggleDraft,
            onReset = {
                draftOrder = AudioSection.DefaultOrder.filter { it !in blockedSections }
                draftHidden = emptySet()
            },
            onDone = ::commitAndClose,
        )
    } else {
        val reorderState = rememberReorderableLazyListState(listState) { from, to ->
            // 8.6.643 用户「每一次调位都要触发系统震动」：跨位即震（TextHandleMove 轻点）
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val fromIndex = draftOrder.indexOfFirst { it.name == from.key }
            val toIndex = draftOrder.indexOfFirst { it.name == to.key }
            if (fromIndex >= 0 && toIndex >= 0) moveDraft(fromIndex, toIndex)
        }
        val visibleCount = draftOrder.count { it !in draftHidden }
        MgaideBlurBottomSheet(
            show = show,
            title = tr("自定义", ja = "カスタム", en = "Custom", hk = "自訂"),
            subtitle = tr("自定义排序或隐藏内容", ja = "並び順の変更や非表示の設定", en = "Reorder or hide sections", hk = "自訂排序或隱藏內容"),
            backdrop = null,
            startAction = {
                SheetGlassIconButton(
                    onClick = ::requestClose,
                    icon = MgaideIcons.Close,
                    contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
                )
            },
            endAction = {
                SheetGlassIconButton(
                    onClick = ::commitAndClose,
                    icon = Icons.Rounded.Check,
                    contentDescription = tr("完成", ja = "完了", en = "Done", hk = "完成"),
                )
            },
            onDismissRequest = ::requestClose,
        ) {
            // 8.6.644 用户「我并没有看到未提交退出确认弹窗」的**真因修复**：
            // 8.6.643 只依赖容器（MgaideBlurBottomSheet）的关闭回调，但实测按返回时
            // 那个回调根本没被调用（日志为空），返回事件在 Nexio 内部就被吃掉了。
            // 改为在弹窗内容里自建三通道拦截，直接走 requestClose：
            // 有未提交改动 → 弹确认框；没有 → 原样关闭。
            // 2026-12-19 用户「音频页底部的自定义弹窗点开后无法触发预测性返回」：
            // 该拦截此前**无视开关**一律接管，把 Nexio 的跟手动画也压掉了。现在
            // [OverlayBackConfirmGate] 内部读开关：开 → 放行 Nexio 动画（完成后经
            // 容器 onDismissRequest 回到同一个 requestClose，确认框逻辑不变）；
            // 关 → 维持三通道直接关。
            OverlayBackConfirmGate(enabled = show, onBack = ::requestClose)
            MiuixIndicationProvider {
                // 2026-11-29：副标题走 `MgaideBlurBottomSheet` 的 subtitle（内部用 NexioUI 的
                // overlay 通道画在标题栏之上），内容区只剩列表本身，用 `mgaideSheetContentInset()`
                // 让出标题栏高度。底部留白必须补上 NexioUI「状态栏 + 5dp」的下移量，
                // 否则最后一项（还原）会被屏幕裁掉。
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .mgaideSheetContentInset(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        // 顶距对齐 WebDAV 同步弹窗：那边是 TemplateActionSheet 的 contentTopSpacing 8dp
                        // + 列表 contentPadding 58dp = 66dp 才落到第一张卡。
                        // 这里直接调 MgaideBlurBottomSheet，没有那 8dp 的外层间距，
                        // 所以补在 contentPadding 上，第一张卡同样落在 66dp。
                        top = 8.dp,
                        bottom = statusBarPadding + 5.dp + navBarPadding + 12.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(draftOrder, key = { _, section -> section.name }) { _, section ->
                        ReorderableItem(state = reorderState, key = section.name) {
                            AudioSectionOrderRow(
                                section = section,
                                visible = section !in draftHidden,
                                // 只剩这一块可见时不许再隐藏，否则首页会被清空
                                canToggle = section in draftHidden || visibleCount > 1,
                                onToggle = { toggleDraft(section) },
                                // 拖动热区必须在这一层建：`longPressDraggableHandle` 只在
                                // ReorderableItem 的作用域里可见，传进子 composable 就丢了 scope。
                                dragHandleModifier = Modifier.longPressDraggableHandle(
                                    onDragStopped = {
                                        haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                    },
                                ),
                            )
                        }
                    }
                    // 「还原」跟着列表走（参考图里它就是最后一行），不再单独钉在底部 ——
                    // 钉底的话列表一长就又回到「只露出个头」的老问题。
                    item(key = "audio_section_reset") {
                        AudioSectionResetRow(onReset = {
                            draftOrder = AudioSection.DefaultOrder.filter { it !in blockedSections }
                            draftHidden = emptySet()
                        })
                    }
                }
            }
        }
    }
    // 未提交改动时的退出确认框（8.6.643）：取消留在弹窗，确定丢弃草稿退出
    MgaideWindowDialog(
        show = showExitConfirm,
        title = tr("退出自定义排序?", ja = "並べ替えを破棄しますか？", en = "Exit without saving?", hk = "退出自訂排序?"),
        onDismissRequest = { showExitConfirm = false },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MgDialogTextButton(
                text = tr("取消", ja = "キャンセル", en = "Cancel", hk = "取消"),
                onClick = { showExitConfirm = false },
                modifier = Modifier.weight(1f),
            )
            MgDialogTextButton(
                text = tr("确定", ja = "OK", en = "OK", hk = "確定"),
                modifier = Modifier.weight(1f),
                onClick = {
                    showExitConfirm = false
                    onDismiss()
                },
                role = GlassDialogButtonRole.Primary,
            )
        }
    }
}

/**
 * 大屏排序弹窗（8.6.642 用户「大屏时的音乐库和专辑速听因为是在同一行，所以自定义弹窗里，
 * 它们也要在同一行。不过也支持用户单独把其中一个上下拉调整位置，然后它的右侧就要空出
 * 位置了，原本在右侧的那个也就要靠左移动」，参考小米相册自定义弹窗）：
 *
 * 2 列 [LazyVerticalGrid] 版排序 —— 「音乐库」「专辑速听」两个单格项相邻时自然同排
 * 各占一半（与首页并列口径一致）；单独拖走一个后 Grid 自动流式补位，留下的那块靠左、
 * 右侧空出；其余板块整行（GridItemSpan(maxLineSpan)）。「还原」整行跟着列表走。
 */
@Composable
private fun AudioSectionOrderGrid(
    show: Boolean,
    order: List<AudioSection>,
    hidden: Set<AudioSection>,
    statusBarPadding: Dp,
    navBarPadding: Dp,
    onClose: () -> Unit,
    onMove: (Int, Int) -> Unit,
    onToggleVisible: (AudioSection) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val gridState = rememberLazyGridState()
    val reorderState = rememberReorderableLazyGridState(gridState) { from, to ->
        // 8.6.643 用户「每一次调位都要触发系统震动」：跨位即震（TextHandleMove 轻点）
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val fromIndex = order.indexOfFirst { it.name == from.key }
        val toIndex = order.indexOfFirst { it.name == to.key }
        if (fromIndex >= 0 && toIndex >= 0) onMove(fromIndex, toIndex)
    }
    val visibleCount = order.count { it !in hidden }
    MgaideBlurBottomSheet(
        show = show,
        title = tr("自定义", ja = "カスタム", en = "Custom", hk = "自訂"),
        subtitle = tr("自定义排序或隐藏内容", ja = "並び順の変更や非表示の設定", en = "Reorder or hide sections", hk = "自訂排序或隱藏內容"),
        backdrop = null,
        startAction = {
            SheetGlassIconButton(
                onClick = onClose,
                icon = MgaideIcons.Close,
                contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
            )
        },
        endAction = {
            SheetGlassIconButton(
                onClick = onDone,
                icon = Icons.Rounded.Check,
                contentDescription = tr("完成", ja = "完了", en = "Done", hk = "完成"),
            )
        },
        onDismissRequest = onClose,
    ) {
        // 大屏 Grid 版同样要拦返回（见 List 分支的说明）：8.6.643 只在窄屏路径上依赖
        // 容器回调，平板走的正是这条 Grid 路径，所以「确认框」在平板上一律不出现。
        // 2026-12-19：与窄屏版同步 —— 开关打开时放行 Nexio 预测动画（完成后仍回到 onClose）。
        OverlayBackConfirmGate(enabled = show, onBack = onClose)
        MiuixIndicationProvider {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                modifier = Modifier
                    .fillMaxWidth()
                    .mgaideSheetContentInset(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    // 与窄屏 LazyColumn 版同一口径：顶 8dp、底部补 NexioUI「状态栏 + 5dp」下移量
                    top = 8.dp,
                    bottom = statusBarPadding + 5.dp + navBarPadding + 12.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                gridItemsIndexed(
                    order,
                    key = { _, section -> section.name },
                    span = { _, section ->
                        // 音乐库 / 专辑速听：单格（相邻时同排）；其余板块整行
                        if (section == AudioSection.CategoryGrid || section == AudioSection.AlbumSpeedListen) {
                            GridItemSpan(1)
                        } else {
                            GridItemSpan(maxLineSpan)
                        }
                    },
                ) { _, section ->
                    ReorderableItem(state = reorderState, key = section.name) {
                        AudioSectionOrderRow(
                            section = section,
                            visible = section !in hidden,
                            canToggle = section in hidden || visibleCount > 1,
                            onToggle = { onToggleVisible(section) },
                            dragHandleModifier = Modifier.longPressDraggableHandle(
                                onDragStopped = {
                                    haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                                },
                            ),
                        )
                    }
                }
                item(key = "audio_section_reset", span = { GridItemSpan(maxLineSpan) }) {
                    AudioSectionResetRow(onReset = onReset)
                }
            }
        }
    }
}

/** 排序弹窗里的一行：miuix Card + 拖动手柄 + 标题/副标题 + 圆形勾选。 */
@Composable
private fun AudioSectionOrderRow(
    section: AudioSection,
    visible: Boolean,
    canToggle: Boolean,
    onToggle: () -> Unit,
    dragHandleModifier: Modifier,
) {
    top.yukonga.miuix.kmp.basic.Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .androidxClickable(
                    interaction = remember { MutableInteractionSource() },
                    onClick = onToggle,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = AppIcons.DragHandleThree,
                contentDescription = tr("拖动排序", ja = "ドラッグで並べ替え", en = "Drag to reorder", hk = "拖動排序"),
                tint = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                modifier = Modifier
                    .size(24.dp)
                    .then(dragHandleModifier),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = section.title(),
                fontSize = 16.sp,
                color = MiuixTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(12.dp))
            top.yukonga.miuix.kmp.basic.Checkbox(
                state = if (visible) androidx.compose.ui.state.ToggleableState.On
                else androidx.compose.ui.state.ToggleableState.Off,
                onClick = if (canToggle) onToggle else null,
                enabled = canToggle,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

/** 「还原」：恢复默认顺序 + 全部显示。与上面几行同一张 miuix Card。 */
@Composable
private fun AudioSectionResetRow(
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    top.yukonga.miuix.kmp.basic.Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(horizontal = 16.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .androidxClickable(
                    interaction = remember { MutableInteractionSource() },
                    onClick = onReset,
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = tr("还原", ja = "リセット", en = "Reset", hk = "還原"),
                fontSize = 16.sp,
                color = MiuixTheme.colorScheme.primary,
            )
        }
    }
}

/**
 * 板块标题右侧的圆形操作钮（40dp，miuix 按压反馈）。
 *
 * 2026-11-30 用户「近期上新标题右侧（相当于随机推荐的刷新按钮的位置）帮我加一个
 * 设置编辑按钮，图标用 miuix 的 Edit」。
 * 尺寸/按压反馈与「随机推荐 · 换一批」完全同款，两块板的右边线才对得上。
 */
@Composable
internal fun AudioSectionEditButton(onClick: () -> Unit) {
    val interaction = remember {
        MutableInteractionSource()
    }
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .pressable(
                interactionSource = interaction,
                indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = MgaideIcons.Edit,
            contentDescription = tr("编辑近期上新显示内容", ja = "新着の表示内容を編集", en = "Edit recently added", hk = "編輯近期上新顯示內容"),
            tint = MiuixTheme.colorScheme.onBackground,
            modifier = Modifier.size(22.dp),
        )
    }
}
