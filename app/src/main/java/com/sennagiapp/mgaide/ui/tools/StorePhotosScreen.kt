package com.sennagiapp.mgaide.ui.tools

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import com.sennagiapp.mgaide.ui.theme.MgaideIcons

import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.rememberGlassBandBrush
import com.sennagiapp.mgaide.data.model.DishItem
import com.sennagiapp.mgaide.ui.components.SecondaryPageContentTopPadding
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.sennagiapp.mgaide.ui.home.openMediaViewer
import com.sennagiapp.mgaide.ui.home.viewerRoute
import com.sennagiapp.mgaide.ui.home.viewerThumbRect
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import com.sennagiapp.mgaide.ui.theme.rgbGradientPageBase
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.icon.MiuixIcons

import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication

/** 已解码图片的宽高比缓存：滚出屏幕再回来时不闪回默认比例 */
private val storePhotoAspectCache = mutableMapOf<String, Float>()

/**
 * 店铺照片子页面：把店铺所有图片铺成网格（与图库-近期上新详情页同款），
 * 点任意一张 → 全屏查看器，共享元素"从哪来回哪去"的一镜到底动画。
 */
@Composable
fun StorePhotosScreen(item: DishItem, startIndex: Int = 0, onBack: () -> Unit) {
    val photos = remember(item) {
        item.images.map(String::trim).filter(String::isNotBlank)
            .ifEmpty { listOf(item.imageUrl.trim()).filter(String::isNotBlank) }
    }
    val gridState = rememberLazyStaggeredGridState()
    val configuration = LocalConfiguration.current
    val gridColumns = remember(configuration.screenWidthDp) {
        when {
            configuration.screenWidthDp >= 1000 -> 5
            configuration.screenWidthDp >= 840 -> 4
            configuration.screenWidthDp >= 600 -> 3
            else -> 2
        }
    }

    val backgroundColor = rgbGradientPageBase(MiuixTheme.colorScheme.surface)
    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    val backdrop = rememberLayerBackdrop(backgroundColor = backgroundColor)
    val topBarColor = if (advancedMaterial) Color.Transparent else backgroundColor
    val topBarColors = BlurDefaults.blurColors(
        blendColors = listOf(
            BlendColorEntry(backgroundColor.copy(alpha = 0.7f), BlurBlendMode.SrcOver)
        ),
        brightness = 0f, contrast = 1f, saturation = 1.2f
    )

    // 从店铺详情点第 N 张图进来时，直接滚到那张
    LaunchedEffect(startIndex, photos) {
        if (startIndex in photos.indices) gridState.scrollToItem(startIndex)
    }

    CompositionLocalProvider(LocalIndication provides MiuixIndication(MiuixTheme.colorScheme.onBackground)) {
        Scaffold(
            containerColor = backgroundColor,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                // 2026-11-23 用户反馈「很多子页面右上角的那些按钮没有被改造」：
                // 这处自建 Scaffold 的 SmallTopAppBar 换成 GlassTopAppBar（玻璃返回钮 + band）。
                GlassTopAppBar(
                    title = tr("照片", ja = "写真", en = "Photos", hk = "照片"),
                    expandable = false,
                    backdrop = if (advancedMaterial) backdrop else null,
                    scrollBehavior = null,
                    progressiveBlur = advancedMaterial,
                    bandBrush = rememberGlassBandBrush(),
                    bandOverhang = GlassTopAppBarDefaults.BandOverhang,
                    // 关掉默认横向避让（横屏挖孔把顶栏推出屏幕）
                    defaultWindowInsetsPadding = false,
                    navigationIcon = {
                        GlassIconButton(onClick = onBack) {
                            Icon(
                                imageVector = MgaideIcons.ChevronBackward,
                                contentDescription = tr("返回", ja = "戻る", en = "Back", hk = "返回"),
                                tint = MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    },
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
                    .zIndex(1f)
            ) {
                LazyVerticalStaggeredGrid(
                    state = gridState,
                    columns = StaggeredGridCells.Fixed(gridColumns),
                    contentPadding = PaddingValues(
                        start = 20.dp,
                        top = innerPadding.calculateTopPadding() + SecondaryPageContentTopPadding,
                        end = 20.dp,
                        bottom = 24.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalItemSpacing = 14.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .bounceOverscroll()
                ) {
                    itemsIndexed(photos) { index, url ->
                        StorePhotoCell(
                            url = url,
                            onClick = {
                                openMediaViewer(
                                    viewerRoute(
                                        url = url,
                                        urls = photos,
                                        startIndex = index,
                                        title = item.name,
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StorePhotoCell(url: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    var aspectRatio by remember(url) {
        mutableFloatStateOf(storePhotoAspectCache[url] ?: 1f)
    }
    val resolvedAspectRatio = aspectRatio.takeIf { it.isFinite() && it > 0f } ?: 1f

    SubcomposeAsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(resolvedAspectRatio)
            .clip(shape)
            .background(MiuixTheme.colorScheme.surfaceContainer)
            // 登记真实占位矩形（含图片比例），查看器开合按它做"从哪来回哪去"
            .viewerThumbRect(
                url = url,
                cornerRadius = 12.dp,
                aspectRatio = resolvedAspectRatio,
            )
            .clickable(onClick = onClick)
    ) {
        if (painter.state is AsyncImagePainter.State.Success) {
            val intrinsicSize = painter.intrinsicSize
            if (intrinsicSize.width > 0f && intrinsicSize.height > 0f) {
                val ratio = intrinsicSize.width / intrinsicSize.height
                if (ratio.isFinite() && ratio > 0f && kotlin.math.abs(ratio - aspectRatio) > 0.01f) {
                    SideEffect {
                        aspectRatio = ratio
                        storePhotoAspectCache[url] = ratio
                    }
                }
            }
            SubcomposeAsyncImageContent(
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
    }
}
