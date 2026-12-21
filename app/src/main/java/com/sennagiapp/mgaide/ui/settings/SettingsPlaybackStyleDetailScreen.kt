package com.sennagiapp.mgaide.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.nav.LocalPlayerEditRequest
import com.sennagiapp.mgaide.ui.components.MgContentPage
import com.sennagiapp.mgaide.ui.components.playback.LocalPlayerSheetTransition
import com.sennagiapp.mgaide.ui.player.LocalPlayerSkin
import com.sennagiapp.mgaide.ui.player.PlayerSkin
import com.sennagiapp.mgaide.ui.i18n.tr
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonColors
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.SinkFeedback
import top.yukonga.miuix.kmp.utils.pressable

/**
 * 播放样式详情页（2026-11-02 用户口径："现在做样式详情页，点击对应样式后进入一个预览页，
 * 如图1，然后图片要能左右切换，预览图2预览图3我后续再给，你先做占位。然后点编辑样式的话
 * 就直接进入播放界面长按的那个就行，至于进入和退出动画你直接用进入其它子页面同款就行"）。
 *
 * - 顶部：无底板的预览图横向轮播（第 1 页 = 播放界面，第 2 页 = 歌词界面），
 *   呈现方式统一走 [SkinPreviewImage]：圆角外框 + 主题自适应描边 + 细微投影
 * - 下方：样式标题 + 说明 + 「编辑样式」「立即使用」双胶囊（按压走 miuix SinkFeedback 下沉）
 * - 编辑样式：应用该皮肤后打开播放界面并进入编辑态（与长按播放界面同一套 UI），
 *   等展开过渡铺满再进编辑，避免两段动画叠在一起
 * - 立即使用：写入皮肤偏好后**留在本页**，按钮就地变成「已使用」；当前已在用的皮肤进页即显示已使用
 *
 * 布局（2026-11-09 用户："图片的高度做一下自适应，要保证把下面的文字和图片顶下去的同时，
 * 按钮刚好保持在距离底部 20dp 的位置"）：
 * 整页固定一屏、不再用 LazyColumn —— 预览区 `weight(1f)` 吃掉除文字与按钮外的全部高度，
 * 图片按素材比例等比缩放（高度定宽，永不变形），文字与双胶囊顺次压在下方，胶囊底部固定 20dp。
 * 屏幕越高图片越大、文字被自然顶下去；说明文字换行变多只会让图片略小，不会把按钮挤出屏。
 * 用户同一条口径里的"预览图做居中吸附"：页宽固定 + 左右对称内边距，滑动结束即回正居中。
 */
private val PreviewPageSpacing = 12.dp

// 预览图宽度上限（占可用宽的比例）：平板/横屏时不至于被拉成一整屏宽
private const val PreviewMaxWidthFraction = 0.82f

// 底部胶囊距屏幕底（导航栏之上）的距离
private val ActionBarBottomPadding = 20.dp

/**
 * 详情页只修「贴边被裁」，不缩小预览范围（2026-11-12 用户口径：「详情页调整一下边距切割
 * 问题就行，不需要缩小范围」）：轮播页宽度 [PreviewMaxWidthFraction] 保持不变，
 * 只在页内给素材四周留安全边距，并在左右留白上设下限。
 * 素材的圆角/投影是预烤进图片四周透明留白里的，图片铺满整页时会正好顶到
 * weight 预览区的上下边界与 Pager 的页边界，看着像被切掉一截。
 */
private val PreviewEdgeSafePadding = 24.dp
private val PreviewVerticalInset = 12.dp

private val PlayerSkin.detailTitle: String
    get() = when (this) {
        PlayerSkin.DEFAULT -> tr("经典封面", ja = "クラシックカバー", en = "Classic cover", hk = "經典封面")
        PlayerSkin.VINYL -> tr("唱片封面", ja = "レコードカバー", en = "Vinyl cover", hk = "唱片封面")
    }

private val PlayerSkin.detailDescription: String
    get() = when (this) {
        PlayerSkin.DEFAULT ->
            tr(
                "方形 squircle 封面，播放与歌词双页流转，横屏分栏与平板沉浸，熟悉的每一次聆听。",
                ja = "スクワークルな正方形カバー。再生と歌詞を2ページで行き来し、横画面では分割表示、タブレットでは没入表示に。",
                en = "A squircle cover with two-page flow between player and lyrics, split view in landscape and immersive tablet layout.",
                hk = "方形 squircle 封面，播放同歌詞雙頁流轉，橫屏分欄同平板沉浸，熟悉嘅每一次聆聽。"
            )
        PlayerSkin.VINYL ->
            tr(
                "永远的黑胶，永远的焕新，传承经典黑胶的封套艺术，增设做旧细节，更显收藏品味。",
                ja = "いつでもレコード。定番ジャケットの意匠を受け継ぎ、エイジング加工でコレクションの趣を添えました。",
                en = "Always vinyl. Classic sleeve craft carried forward, with aged details that speak of a collector's taste.",
                hk = "永遠嘅黑膠，永遠嘅煥新，傳承經典黑膠封套藝術，加做舊細節，更顯收藏品味。"
            )
    }

@Composable
internal fun SettingsPlaybackStyleDetailScreen(
    skin: PlayerSkin,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val playerSheet = LocalPlayerSheetTransition.current
    val editRequest = LocalPlayerEditRequest.current
    // 当前已应用的皮肤（跟随偏好实时刷新）：已在用就直接显示「已使用」
    val inUse = LocalPlayerSkin.current == skin
    // 平板用横屏分栏那张（左封面/黑胶 + 右歌词同屏），一张即可，不再需要轮播第 2 页；
    // 手机横屏用横屏播放界面的两张（播放界面 / 歌词页），与竖屏素材不同（2026-11-17）
    val configuration = LocalConfiguration.current
    val isTablet = isTabletPreviewScreen(configuration)
    // 横屏判据走窗口几何，不看 configuration.orientation —— 理由见 isPhoneLandscapePreviewScreen
    val isPhoneLandscape = isPhoneLandscapePreviewScreen()
    val previewAspect = when {
        isTablet -> PlaybackStyleTabletPreviewAspect
        isPhoneLandscape -> PlaybackStyleLandscapePreviewAspect
        else -> PlaybackStylePhonePreviewAspect
    }
    val previewPages = remember(skin, isTablet, isPhoneLandscape) {
        when {
            isTablet -> listOf(skin.tabletPreviewDrawableRes())
            isPhoneLandscape -> listOf(
                skin.landscapePreviewDrawableRes(),
                skin.landscapeLyricsPreviewDrawableRes(),
            )
            else -> listOf(skin.previewDrawableRes(), skin.lyricsPreviewDrawableRes())
        }
    }
    val pagerState = rememberPagerState(pageCount = { previewPages.size })

    MgContentPage(
        title = "",
        onBack = onBack,
        showLargeTitle = false,
    ) { innerPadding, _ ->
        val pageModifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .navigationBarsPadding()
        if (isPhoneLandscape) {
            // 手机横屏：可用高度只有屏幕矮边，竖排会把预览压成一条窄带 ——
            // 改成左预览、右标题/说明/按钮（2026-11-17 新增手机横屏预览适配）
            Row(modifier = pageModifier) {
                StylePreviewCarousel(
                    pages = previewPages,
                    aspect = previewAspect,
                    pagerState = pagerState,
                    contentDescription = skin.detailTitle,
                    modifier = Modifier
                        .weight(1.35f)
                        .fillMaxHeight(),
                )
                StyleInfoPanel(
                    skin = skin,
                    inUse = inUse,
                    onEditStyle = {
                        // 先应用该皮肤再进编辑：编辑界面展示的必须是被点开的这套样式
                        PlayerSkin.save(context, skin)
                        editRequest.value = true
                        // 整屏淡入（不经迷你条长大的形变）：点下就直接是缩小后的编辑态，
                        // 不再"先压暗、等铺满、再模拟长按"
                        playerSheet?.openFade()
                    },
                    onApply = { PlayerSkin.save(context, skin) },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.Center,
                )
            }
        } else {
            Column(modifier = pageModifier) {
                // 预览区：吃掉除标题/说明/按钮之外的全部剩余高度
                StylePreviewCarousel(
                    pages = previewPages,
                    aspect = previewAspect,
                    pagerState = pagerState,
                    contentDescription = skin.detailTitle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
                Spacer(Modifier.height(22.dp))
                StyleInfoPanel(
                    skin = skin,
                    inUse = inUse,
                    onEditStyle = {
                        // 先应用该皮肤再进编辑：编辑界面展示的必须是被点开的这套样式
                        PlayerSkin.save(context, skin)
                        editRequest.value = true
                        // 整屏淡入（不经迷你条长大的形变）：点下就直接是缩小后的编辑态，
                        // 不再"先压暗、等铺满、再模拟长按"
                        playerSheet?.openFade()
                    },
                    onApply = { PlayerSkin.save(context, skin) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                )
                Spacer(Modifier.height(ActionBarBottomPadding))
            }
        }
    }
}

/**
 * 预览轮播：页宽按可用高度与素材比例反推，再用可用宽夹住（两种情况都不变形）；
 * 左右对称留白 + 固定页宽，滑动结束自动吸到正中。
 * 高度富余就用高度定宽，宽度先到顶就用宽度定高。
 */
@Composable
private fun StylePreviewCarousel(
    pages: List<Int>,
    aspect: Float,
    pagerState: PagerState,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        val pageWidth = minOf(
            maxHeight * aspect,
            maxWidth * PreviewMaxWidthFraction,
        ).coerceAtLeast(1.dp)
        // 左右对称留白 + 固定页宽：滑动结束自动吸到正中，相邻页对称露出。
        // 下限 24dp：宽屏上 pageWidth 吃到 82% 上限时也不会只剩一条窄边，
        // 相邻页露出的那一小截不会贴着屏幕边界被切得只剩半张。
        val sidePadding = maxOf(
            (maxWidth - pageWidth) / 2,
            PreviewEdgeSafePadding,
        )
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = sidePadding),
            pageSpacing = PreviewPageSpacing,
            pageSize = PageSize.Fixed(pageWidth),
        ) { page ->
            SkinPreviewImage(
                res = pages[page],
                contentDescription = contentDescription,
                aspect = aspect,
                // 页宽/预览区范围不变，只在页内上下留白：
                // 素材四周预烤的圆角与投影不再顶到 weight 区域边界被裁
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = PreviewVerticalInset),
            )
        }
    }
}

/** 样式标题 + 说明 + 「编辑样式」「立即使用」双胶囊（横屏时整体右侧居中） */
@Composable
private fun StyleInfoPanel(
    skin: PlayerSkin,
    inUse: Boolean,
    onEditStyle: () -> Unit,
    onApply: () -> Unit,
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
) {
    Column(modifier = modifier, verticalArrangement = verticalArrangement) {
        Text(
            text = skin.detailTitle,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MiuixTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = skin.detailDescription,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
        Spacer(Modifier.height(26.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            StyleActionButton(
                text = tr("编辑样式", ja = "スタイルを編集", en = "Edit style", hk = "編輯樣式"),
                enabled = true,
                colors = ButtonDefaults.buttonColors(
                    color = MiuixTheme.colorScheme.primary.copy(alpha = 0.12f)
                ),
                contentColor = MiuixTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
                onClick = onEditStyle,
            )
            StyleActionButton(
                text = if (inUse) {
                    tr("已使用", ja = "使用中", en = "In use", hk = "已使用")
                } else {
                    tr("立即使用", ja = "これを使う", en = "Use", hk = "立即使用")
                },
                enabled = !inUse,
                colors = ButtonDefaults.buttonColorsPrimary(),
                contentColor = if (inUse) {
                    MiuixTheme.colorScheme.disabledOnPrimaryButton
                } else {
                    Color.White
                },
                modifier = Modifier.weight(1f),
                // 只落盘不退出：按钮就地变成「已使用」，方便接着点「编辑样式」
                onClick = onApply,
            )
        }
    }
}

/**
 * 详情页底部的胶囊按钮。
 *
 * 下沉反馈挂在外层 Box 上：SinkFeedback 是 LayoutModifier，缩放只作用于它内部的节点 ——
 * 直接交给 Button 的 indication 时，被压的只有文字，底胶囊纹丝不动。
 */
@Composable
private fun StyleActionButton(
    text: String,
    enabled: Boolean,
    colors: ButtonColors,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(50.dp)
            .pressable(
                interactionSource = null,
                indication = SinkFeedback(),
                delay = null,
            )
    ) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier.fillMaxSize(),
            colors = colors,
            cornerRadius = 25.dp,
            indication = null,
        ) {
            Text(
                text = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = contentColor,
            )
        }
    }
}
