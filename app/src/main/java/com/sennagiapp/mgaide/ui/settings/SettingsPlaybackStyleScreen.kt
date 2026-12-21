package com.sennagiapp.mgaide.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.view.WindowManager
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.player.PlayerSkin
import com.sennagiapp.mgaide.ui.player.rememberPlayerSkin
import com.sennagiapp.mgaide.ui.i18n.tr
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.ui.state.ToggleableState

/**
 * 播放样式 = **播放器皮肤选择页**（2026-10-24 用户口径：页面名不变，选的是皮肤）。
 *
 * - 经典：现默认播放界面（方形 squircle 封面）
 * - 黑胶：布局同经典，专辑图整体替换为黑胶唱片（播放页/mini/过渡飞行/歌词页小图联动）
 *
 * 预览图（2026-11-02 用户口径："这两个换进去播放样式里当预览……"、"去掉黑色背景，
 * 然后改成两竖列排布吧"、"去掉敬请期待"）：
 * 经典/黑胶用真实界面截图（drawable-nodpi/play_style_*.webp），两列排布、卡片不垫深色底板。
 *
 * 2026-11-09 换素材（用户："b1 b2是经典样式的播放界面和歌词界面截图素材，b3b4就是黑胶的……
 * 这次我没有用带壳截图，所以请帮我加白色描边和细微阴影。要根据主题自动切换这个描边颜色"）：
 * 素材换成 862x1920 的无壳整屏截图（封面页 + 歌词页各一张），机身感由 [SkinPreviewImage]
 * 统一绘制 —— 圆角裁切 + 主题自适应描边 + 细微投影，列表卡片与详情页轮播共用同一套呈现。
 *
 * 正在使用的皮肤把**预览图本身**染黑压暗（ColorFilter 只作用于图片的不透明像素），
 * 不另盖一层矩形 —— 2026-11-02 用户口径："正在使用的那一个样式，要把那个png染上压暗颜色遮罩
 * （不用直接加一层，而是染色png，避免直角遮罩或者对不齐的问题）"。
 *
 * 点击卡片进入样式详情页（预览轮播 + 编辑样式 / 立即使用），不在这里直接应用。
 *
 * 网格系统（2026-11-09 用户：「调整播放样式的网格系统，做成和曲库页一样」；
 * 2026-11-10 追加：「一行没几个的，展开侧边栏时至少做的两个占满宽度」）：
 * 卡片用 weight(1f) 填满行宽、内容左右边距 26dp、列间距 12dp、行间距 16dp，
 * 列数复用曲库页的 [libraryGridColumns]（屏宽 / 172 取整，2~6）并按条目数封顶；
 * 预览图在格内按 [PlaybackStyleListPreviewFraction] 居中缩小，避免贴边被裁。
 *
 * 旧的「默认/流光」两档已降级为音频页的「流光背景」开关（皮肤管界面结构，流光管背景动画，
 * 各皮肤通用），本页不再承载背景样式选择。
 */
private data class PlaybackStyleEntry(
    val skin: PlayerSkin,
    @DrawableRes val previewRes: Int,
)

/** 皮肤的预览截图资源（列表页与详情页共用） */
internal fun PlayerSkin.previewDrawableRes(): Int = when (this) {
    PlayerSkin.DEFAULT -> R.drawable.play_style_classic_phone
    PlayerSkin.VINYL -> R.drawable.play_style_vinyl_phone
}

/** 皮肤的歌词页预览截图（详情页轮播第 2 页） */
internal fun PlayerSkin.lyricsPreviewDrawableRes(): Int = when (this) {
    PlayerSkin.DEFAULT -> R.drawable.play_style_classic_lyrics
    PlayerSkin.VINYL -> R.drawable.play_style_vinyl_lyrics
}

/**
 * 手机横屏预览截图（播放界面 / 歌词页各一张，1200×539 满幅）：横屏播放界面是
 * 「左封面/黑胶 + 右内容」的两页 pager，和竖屏、平板都不是同一套画面
 * （2026-11-17 用户提供素材：「新增手机横屏下的预览样式图适配」）。
 */
internal fun PlayerSkin.landscapePreviewDrawableRes(): Int = when (this) {
    PlayerSkin.DEFAULT -> R.drawable.play_style_classic_landscape
    PlayerSkin.VINYL -> R.drawable.play_style_vinyl_landscape
}

internal fun PlayerSkin.landscapeLyricsPreviewDrawableRes(): Int = when (this) {
    PlayerSkin.DEFAULT -> R.drawable.play_style_classic_landscape_lyrics
    PlayerSkin.VINYL -> R.drawable.play_style_vinyl_landscape_lyrics
}

/**
 * 平板（横屏分栏）预览截图：左封面/黑胶、右歌词同屏 —— 一张就够，详情页在平板上只有 1 页
 * （2026-11-09 用户："更新一下平板的预览图，平板模式下显示这两张图就行了"）。
 */
internal fun PlayerSkin.tabletPreviewDrawableRes(): Int = when (this) {
    PlayerSkin.DEFAULT -> R.drawable.play_style_classic_tablet
    PlayerSkin.VINYL -> R.drawable.play_style_vinyl_tablet
}

/**
 * 平板判定：与项目其它页面同口径（**最小**屏宽 ≥ 600dp）。
 * 不能用 screenWidthDp —— 手机横屏也会 ≥ 600，会被误判成平板（[isPhoneLandscapePreviewScreen]）。
 */
internal fun isTabletPreviewScreen(configuration: Configuration): Boolean =
    configuration.smallestScreenWidthDp >= 600

/**
 * 手机横屏判定：非平板 + 窗口像素宽 > 高。
 *
 * **不能用 `configuration.orientation`** —— 8.6.681 用户「对应的预览图也会变，但是显示没变，
 * 还是手机竖屏的」的根因就在这里：本 Activity 自理 `orientation|screenSize` 配置变更，
 * 多语言还会重建 Context，这批 ROM 上 Configuration 字段并不可靠。实测窗口已经横过来
 * （`w812dp h373dp land`、`ROTATION_90`、截图 2436×1120、卡片宽度也确实吃到了 812dp），
 * `LocalConfiguration.current.orientation` 却仍不报 LANDSCAPE，整条横屏分支永远走不到 ——
 * 结果卡片沿用竖屏比例 862/1920，966px 宽要被撑到 2151px 高，溢出屏幕只剩中间一截。
 * （与 `MainActivity` 里 insets 重发那条是同一批坑。）
 *
 * 改用窗口几何：`containerSize` 直接反映窗口像素，不吃 Configuration 的坑
 * （8.6.637 弹窗侧板判据已验证）。取不到尺寸时按竖屏处理，是安全兜底。
 */
@Composable
internal fun isPhoneLandscapePreviewScreen(): Boolean {
    if (isTabletPreviewScreen(LocalConfiguration.current)) return false
    val size = LocalWindowInfo.current.containerSize
    return size.width > 0 && size.height > 0 && size.width > size.height
}

/**
 * 样式名称的展示文案。
 *
 * `PlayerSkin` 是 enum、`title` 里是固定中文（枚举常量在类加载期就固定了，
 * 跟着界面语言翻会拿不到最新的 `AppLanguage.resolved`），所以展示名在这里另做一层。
 * 取名与详情页的 `detailTitle` 保持一致：经典封面 / 唱片封面。
 */
private val PlayerSkin.displayTitle: String
    get() = when (this) {
        PlayerSkin.DEFAULT -> tr("经典封面", ja = "クラシックカバー", en = "Classic cover", hk = "經典封面")
        PlayerSkin.VINYL -> tr("唱片封面", ja = "レコードカバー", en = "Vinyl cover", hk = "唱片封面")
    }

private val PlaybackStyleEntries = listOf(
    PlaybackStyleEntry(
        skin = PlayerSkin.DEFAULT,
        previewRes = PlayerSkin.DEFAULT.previewDrawableRes(),
    ),
    PlaybackStyleEntry(
        skin = PlayerSkin.VINYL,
        previewRes = PlayerSkin.VINYL.previewDrawableRes(),
    ),
)

// 网格参数与曲库页（HomeLibrary 的 LibraryGridCard 网格）同源
//（2026-11-09 用户：「调整播放样式的网格系统，做成和曲库页一样」）；
// 2026-11-10 用户追加：「一行没几个的，展开侧边栏时至少做的两个占满宽度」——
// 卡片不再固定 160dp，改用 weight(1f) 填满行宽，解决横屏+侧边栏展开时卡过小的问题
private val PlaybackStyleGridSpacing = 12.dp
/**
 * 网格左右边距（2026-11-14 用户口径：「播放样式页的列表左右边距比设置-音频页的列表左边距要大」）。
 *
 * 26dp 是 2026-11-12 为了解决「预览素材预烤的圆角/描边贴到 LazyColumn 边界被切」临时加宽的；
 * 现在卡片内的预览已经按 [PlaybackStyleListPreviewFraction] 居中缩小、四周自带余量，
 * 不再需要额外外扩。统一回到设置页列表同款的 16dp（见 `SettingsAudioScreen` 的卡片边距），
 * 两页左右边距对齐。行内没有别的水平 padding，LazyColumn 的 contentPadding 也不含水平项。
 */
private val PlaybackStyleGridSidePadding = 16.dp
private val PlaybackStyleGridRowSpacing = 16.dp

/**
 * 列表页预览图占「weight 卡片格」的比例（2026-11-12 用户口径：「应用范围可以缩小一些，
 * 因为现在看到范围太广到边界后有切割」）。
 * 8.6.172 把卡片改成 weight(1f) 填满行宽后，预览素材也跟着顶满格宽 —— 素材里预烤的
 * 圆角/投影/描边贴着 LazyColumn 的边界，视觉上像被切掉一圈。这里让预览按比例居中缩小，
 * 四周留出余量（每侧 8%），所以列表边距不再需要额外外扩，见 [PlaybackStyleGridSidePadding]。
 * 详情页不套这个比例（那边口径是只修边距）。
 */
private const val PlaybackStyleListPreviewFraction = 0.84f

// 预览图**画面区**比例
// 手机 862 x 1920；平板 1600 x 1000（平板素材外面还有 63px 预烤留白，由 overscan 裁掉）；
// 手机横屏 1200 x 539（满幅矩形截图）
internal const val PlaybackStylePhonePreviewAspect = 862f / 1920f
internal const val PlaybackStyleTabletPreviewAspect = 1600f / 1000f
internal const val PlaybackStyleLandscapePreviewAspect = 1200f / 539f

/**
 * 平板素材还是「圆角 + 投影烤进图里」的老格式，而运行时圆角已经改成跟**设备真实圆角**走：
 * 直接换半径会把角上垫着的预烤投影露成灰色直角，所以整幅图要再往里多裁一圈，
 * 把素材自带的圆角（短边 5%）连同投影一起挤到可视框外，框内只剩不透明画面像素。
 * 每边内缩 2%：盖住角上那条弧只需 ≈1.5%，留点余量；等比内缩不变形。
 *
 * 手机素材（2026-11-15 换图）已经是**满幅矩形**：没有留白、没有预烤圆角与投影，
 * 所以手机这条路既不用放大也不用内缩，见 [PlaybackStylePhonePreviewOverscan]。
 */
private const val PlaybackStylePreviewCornerCrop = 0.02f

// 整幅素材 / 可视画面区。手机满幅截图整比 1；平板 1726x1126 四周多出 63px 透明留白
//（预烤投影），等比放大这个倍数后居中裁掉 —— 2026-11-14 用户口径「去掉播放样式的预览图阴影，
// 详情页里面也是」。
private const val PlaybackStylePhonePreviewOverscan = 1f
private const val PlaybackStyleTabletPreviewOverscan =
    (1726f / 1600f) / (1f - 2f * PlaybackStylePreviewCornerCrop)

// 整幅素材的宽高比（用于按画面宽换算等比显示尺寸）。
// 手机竖屏/横屏素材都是满幅截图（整幅 = 画面），显示时直接用画面比例，不再单列常量。
private const val PlaybackStyleTabletPreviewImageAspect = 1726f / 1126f

// 拿不到设备圆角（Android 11 及以下、系统没上报）时的兜底半径，占**画面短边**的比例
// （手机 862x1920 → 短边 862，半径 43 = 5%；平板 1600x1000 → 短边 1000，半径 50 = 5%）
private const val PlaybackStylePreviewCornerRatio = 0.05f
private val PlaybackStylePreviewBorderWidth = 1.dp

// 正在使用：预览图染色压暗的黑色透明度（只染图片像素，不产生矩形遮罩）
private const val PlaybackStyleInUseDimmerAlpha = 0.4f

@Composable
internal fun SettingsPlaybackStyleScreen(
    onBack: () -> Unit,
    onOpenDetail: (PlayerSkin) -> Unit,
) {
    val selectedSkin = rememberPlayerSkin()
    val configuration = LocalConfiguration.current
    // 列数与曲库页同一口径（[libraryGridColumns]：屏宽 / (卡宽 160 + 间距 12) 取整，夹在 2~6）。
    // 样式目前只有两项，再夹一次条目数——曲库每行都是满的，这里不满行时不该留出空列位。
    val columns = minOf(
        libraryGridColumns(configuration.screenWidthDp),
        PlaybackStyleEntries.size,
    )

    SettingsSecondaryPage(
        title = tr("播放样式", ja = "再生スタイル", en = "Playback style", hk = "播放樣式"),
        onBack = onBack
    ) {
        // 顶距与曲库网格一致（曲库是 4dp Spacer + 排序行 4dp bottom）
        item { Spacer(modifier = Modifier.height(4.dp)) }

        // 逐行下发给 LazyColumn（与曲库网格同一套「一行一个 item」的结构），
        // 行 key 只跟行号走，条目增删时行 item 原地复用
        PlaybackStyleEntries.chunked(columns).forEachIndexed { rowIndex, rowEntries ->
            item(key = "playback_style_row_$rowIndex") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PlaybackStyleGridSidePadding),
                    // 间距按曲库的最小值 12dp；卡片用 weight(1f) 填满行宽
                    //（2026-11-10 用户：「一行没几个的，展开侧边栏时至少做的两个占满宽度」），
                    // 解决横屏+侧边栏展开时固定 160dp 卡片过小的问题
                    horizontalArrangement = Arrangement.spacedBy(PlaybackStyleGridSpacing),
                    verticalAlignment = Alignment.Top,
                ) {
                    rowEntries.forEach { entry ->
                        PlaybackStyleCard(
                            entry = entry,
                            selected = entry.skin == selectedSkin,
                            onClick = { onOpenDetail(entry.skin) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            item(key = "playback_style_row_gap_$rowIndex") {
                Spacer(modifier = Modifier.height(PlaybackStyleGridRowSpacing))
            }
        }
    }
}

/**
 * 皮肤卡片：无壳界面截图预览 + 名称 + 选中勾。
 * 预览按手机外框呈现（圆角裁切 / 主题自适应描边 / 细微投影），直接落在页面背景上。
 * 正在使用的那张预览图整体染色压暗（ColorFilter），选中勾照旧压在正中。
 */
@Composable
private fun PlaybackStyleCard(
    entry: PlaybackStyleEntry,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 三档：平板用横屏分栏那张；手机横屏用播放界面横屏截图（左封面/黑胶 + 右内容）；
    // 手机竖屏用竖屏单页截图（2026-11-17 新增手机横屏档）
    val isTablet = isTabletPreviewScreen(LocalConfiguration.current)
    val isPhoneLandscape = isPhoneLandscapePreviewScreen()
    val previewRes = when {
        isTablet -> entry.skin.tabletPreviewDrawableRes()
        isPhoneLandscape -> entry.skin.landscapePreviewDrawableRes()
        else -> entry.previewRes
    }
    val previewAspect = when {
        isTablet -> PlaybackStyleTabletPreviewAspect
        isPhoneLandscape -> PlaybackStyleLandscapePreviewAspect
        else -> PlaybackStylePhonePreviewAspect
    }
    Column(
        modifier = modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick
        ),
        // 预览与名称都按同一个比例居中，缩小后文字仍对齐图片左缘
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.fillMaxWidth(PlaybackStyleListPreviewFraction)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(previewAspect),
                contentAlignment = Alignment.Center
            ) {
                SkinPreviewImage(
                    res = previewRes,
                    contentDescription = entry.skin.displayTitle,
                    dimmed = selected,
                    aspect = previewAspect,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            // 勾始终压在图上居中（大小屏一致）
            if (selected) {
                Box(
                    modifier = Modifier.matchParentSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Checkbox(
                        state = ToggleableState.On,
                        onClick = null,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = entry.skin.displayTitle,
            color = if (selected) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onBackground,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .fillMaxWidth(PlaybackStyleListPreviewFraction)
                .padding(horizontal = 4.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

/**
 * 播放样式预览图的统一呈现（列表卡片 + 详情页轮播共用）。
 *
 * 2026-11-09 用户换素材时口径：「这次我没有用带壳截图，所以请帮我加白色描边和细微阴影。
 * 要根据主题自动切换这个描边颜色」。
 *
 * 演变到今天的分工：
 * - **手机素材**（2026-11-15 用户换图：「预览图帮我换上这些新图，旧的删掉（手机竖屏的）」）
 *   是 862x1920 的**满幅矩形截图**：没有透明留白、没有预烤圆角、没有预烤投影，
 *   所以整幅图铺满框即可，圆角完全交给运行时按设备物理圆角裁。
 * - **平板素材**还是「按 5% 短边抠圆角 + 外扩 63px 留白叠高斯投影」烤出来的老格式，
 *   靠 [PlaybackStyleTabletPreviewOverscan] 把留白连同预烤圆角一起裁到框外，
 *   这样运行时同样能按设备圆角重裁（见 [PlaybackStylePreviewCornerCrop]）。
 * - 共同点：运行时只做两件事 —— 按**设备圆角** `clip(shape)` 一刀（2026-11-15 用户
 *   「这个预览图的圆角能不能也做成动态识别设备圆角」）+ 主题自适应 `border(1.dp)` 描边
 *   （浅色主题纯白、深色主题白 20%）。
 *
 * `dimmed`（正在使用）只染图片像素：SrcAtop 作用于不透明部分。
 */
@Composable
internal fun SkinPreviewImage(
    @DrawableRes res: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
    aspect: Float = PlaybackStylePhonePreviewAspect,
) {
    // 用背景色的亮度判断主题，而不是 isSystemInDarkTheme()：应用主题可被独立设置，
    // 这里要跟的是"当前页面底色深还是浅"。
    val isLightTheme = MiuixTheme.colorScheme.onBackground.luminance() > 0.5f
    val borderColor = if (isLightTheme) Color.White else Color.White.copy(alpha = 0.2f)
    // 设备物理圆角占屏幕短边的比例（拿不到就退回素材那套 5%）
    val deviceCornerRatio = rememberDevicePreviewCornerRatio()

    // 外层只负责居中，不参与尺寸：调用方给的容器有可能是「宽高不成比例」的
    // （2026-11-09 用户「这个要等比例缩小啊，不是直接压高度啊，图片都被压了」——
    //  pager 页宽是整宽，容器高度却按缩小后的宽度算，结果 862x1920 的截图被横向拉宽、
    //  纵向压扁）。所以真正承载画面的这一层用 aspectRatio 锁死素材比例：
    //  宽度够就用宽度定高，高度不够就用高度定宽（只会变窄，永远不会变形）。
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        BoxWithConstraints(modifier = Modifier.aspectRatio(aspect)) {
            // 只有平板素材是「留白 + 预烤圆角/投影」的老格式；手机竖屏与手机横屏都是满幅矩形截图
            // （2026-11-17 新增的横屏素材同样是 1200×539 满幅，整幅即画面）
            val isTabletFrame = aspect == PlaybackStyleTabletPreviewAspect
            val imageAspect = if (isTabletFrame) {
                PlaybackStyleTabletPreviewImageAspect
            } else {
                aspect
            }
            val overscan = if (isTabletFrame) {
                PlaybackStyleTabletPreviewOverscan
            } else {
                PlaybackStylePhonePreviewOverscan
            }
            // 圆角按**短边**取值：竖屏手机短边是宽度，平板横屏短边是高度
            val frameShortSide = minOf(maxWidth, maxHeight)
            // 圆角半径跟设备走（2026-11-15 用户：「这个预览图的圆角能不能也做成动态识别设备圆角」）：
            // 这张预览图代表的是「本机自己的截图」，播放界面本身也是按物理圆角裁的，
            // 所以把「设备物理圆角 / 屏幕短边」这个比例换算到预览框的短边。
            // 素材自带的圆角与投影已在 overscan 的额外内缩里被挤到框外（见
            // [PlaybackStylePreviewCornerCrop]），换任何半径都不会再露出灰色直角。
            val frameCorner = frameShortSide * deviceCornerRatio

            // 整幅素材等比缩放到「画面区铺满容器」的尺寸：手机是满幅截图（overscan = 1），
            // 平板那圈多出来的正是预烤留白（含投影），被父容器的圆角裁剪裁掉 ——
            // 画面本身尺寸/比例完全不变。
            val imageWidth = maxWidth * overscan
            val imageHeight = imageWidth / imageAspect

            // 按设备圆角裁一刀，不能只 clipToBounds：平板素材的圆角是「在截图下面叠投影再抠角」
            // 烤出来的，四角的透明区里还留着预烤投影的像素，矩形裁剪会把这团灰色留在角上
            //（2026-11-15 用户反馈「播放样式预览图还是能看到灰色直角」）。描边共用同一个 shape。
            val frameShape = RoundedCornerShape(frameCorner)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(frameShape)
            ) {
                Image(
                    painter = painterResource(res),
                    contentDescription = contentDescription,
                    // 尺寸已按素材原始比例算好，FillBounds 不会变形
                    contentScale = ContentScale.FillBounds,
                    colorFilter = if (dimmed) {
                        ColorFilter.tint(
                            Color.Black.copy(alpha = PlaybackStyleInUseDimmerAlpha),
                            BlendMode.SrcAtop,
                        )
                    } else {
                        null
                    },
                    // 必须用 requiredWidth/requiredHeight：普通 width/height 会被父约束夹到容器尺寸，
                    // 图根本不会放大、留白（预烤投影）也就裁不掉 —— 这正是上一版"没效果"的原因。
                    modifier = Modifier
                        .align(Alignment.Center)
                        .requiredWidth(imageWidth)
                        .requiredHeight(imageHeight),
                )

                // 描边：留白已裁掉，直接贴画面边缘；圆角与画面同一 shape，接缝被 1dp 描边盖住
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = PlaybackStylePreviewBorderWidth,
                            color = borderColor,
                            shape = frameShape,
                        )
                )
            }
        }
    }
}

/**
 * 设备屏幕圆角半径占屏幕短边的比例 —— 预览图按它裁圆角，才是「这台机器自己的截图」。
 *
 * `WindowInsets.getRoundedCorner(int)` 是 API 31+（Android 12+）才有的方法，Android 11 及以下
 * 调用会抛 `NoSuchMethodError`（Error 类型，`catch (Exception)` 抓不到），所以先按 SDK 版本判一次；
 * 与 HomeScreen 里取 `screenCornerRadius` 同一口径。
 *
 * 拿不到（旧系统 / 折叠屏姿态还没定）时退回 [PlaybackStylePreviewCornerRatio]；
 * 比例夹在 2%~16%：个别 ROM 会报 0 或离谱值，别把预览图裁成圆形或裁没。
 */
@Composable
@SuppressLint("WrongConstant")
private fun rememberDevicePreviewCornerRatio(): Float {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val shortSideDp = minOf(configuration.screenWidthDp, configuration.screenHeightDp)
    val cornerPx = remember(configuration.screenWidthDp, configuration.screenHeightDp) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            0f
        } else {
            runCatching {
                val windowManager =
                    context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
                windowManager.currentWindowMetrics.windowInsets.getRoundedCorner(0)?.radius?.toFloat()
                    ?: 0f
            }.getOrDefault(0f)
        }
    }
    if (cornerPx <= 0f || shortSideDp <= 0) return PlaybackStylePreviewCornerRatio
    val shortSidePx = with(density) { shortSideDp.dp.toPx() }
    if (shortSidePx <= 0f) return PlaybackStylePreviewCornerRatio
    return (cornerPx / shortSidePx).coerceIn(0.02f, 0.16f)
}

/** 网格列数：卡宽 160dp + 间距 12dp，n 列需 n*160+(n-1)*12 <= W，即 n=(W+12)/172，夹在 2~6。 */
private fun libraryGridColumns(screenWidthDp: Int): Int =
    (((screenWidthDp + 12) / 172f).toInt()).coerceIn(2, 6)
