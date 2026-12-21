package com.sennagiapp.mgaide.ui.components.artwork

import android.graphics.Bitmap
import androidx.compose.animation.core.Easing
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sennagiapp.mgaide.ui.player.LocalPlayerSkin
import com.sennagiapp.mgaide.ui.player.PlayerSkin

internal data class ArtworkBlend(
    val frames: List<WeightedCrossfadeFrame<Bitmap>>,
    val currentBitmap: Bitmap?,
    val flipState: ArtworkFlipState<Bitmap>? = null,
    val isPlaceholder: Boolean = false,
)

internal fun ArtworkTransitionState<Bitmap>.toArtworkBlend(): ArtworkBlend = ArtworkBlend(
    frames = frames,
    currentBitmap = currentValue,
    flipState = flipState,
    isPlaceholder = isPlaceholderArtwork,
)

// This stateless comparison must not occupy a Compose remembered-lambda slot.
private val sameArtworkBitmap: (Bitmap, Bitmap) -> Boolean = { first, second -> first === second }

@Composable
internal fun rememberArtworkBlend(
    targetBitmap: Bitmap?,
    animate: Boolean,
    durationMillis: Int = PLAYER_TRACK_ARTWORK_CROSSFADE_DURATION_MILLIS,
    contentKey: Any? = targetBitmap,
    sameContentDurationMillis: Int? = null,
    transitionDirection: Int = 1,
    flipAnimationEnabled: Boolean = false,
    targetReady: Boolean = true,
    easing: Easing = PLAYER_TRACK_ARTWORK_CROSSFADE_EASING,
): ArtworkBlend {
    val target = rememberReadyArtworkTarget(targetBitmap, contentKey, targetReady)
    // 切歌封面样式（编辑态-外观可选）：渐变走 fade 分支，翻转走 flip 分支。
    // 在 blend 内部读偏好 => 播放页/歌词页/MiniPlayer 全部零签名改动自动同步。
    val switchStyle = com.sennagiapp.mgaide.ui.settings.rememberArtworkSwitchStyleState().value
    val effectiveFlip = flipAnimationEnabled && switchStyle != com.sennagiapp.mgaide.ui.settings.ArtworkSwitchStyle.GRADIENT
    if (effectiveFlip) {
        val flip = rememberArtworkFlipState(
            target = target,
            requestedContentKey = contentKey,
            targetReady = targetReady,
            animate = animate,
            direction = transitionDirection,
            durationMillis = durationMillis,
        )
        val visible = flip.visibleValue
        return ArtworkBlend(
            frames = if (flip.isRunning) emptyList()
                else listOfNotNull(visible?.let { WeightedCrossfadeFrame(it, 1f) }),
            currentBitmap = visible,
            flipState = flip.takeIf { it.isRunning },
        )
    }
    val fade = rememberArtworkCrossfadeState(
        target = target,
        animate = animate,
        durationMillis = durationMillis,
        sameContentDurationMillis = sameContentDurationMillis,
        easing = easing,
        sameValue = sameArtworkBitmap,
    )
    return ArtworkBlend(frames = fade.frames, currentBitmap = fade.currentValue)
}

@Composable
internal fun PlayerArtwork(
    size: Dp,
    artworkPadding: () -> Dp,
    artworkBlend: ArtworkBlend,
    cornerRadius: Dp,
    sharedArtworkVisible: Boolean,
    onArtworkGeometryChanged: (bounds: Rect, visualCornerRadiusPx: Float) -> Unit,
    onArtworkDisplaySizeChanged: (Int) -> Unit = {},
    circularArtwork: Boolean = false,
    showArtwork: Boolean = true,
    contentPaddingFrozen: Boolean = false,
) {
    val artworkContainerSize = size + PLAYER_ARTWORK_CONTAINER_EXPANSION
    // 满额外框（内层 layout modifier 按延迟 padding 收缩内容盒）：
    // 布局结构恒定，呼吸逐帧只重布局/重绘内容盒，零重组
    val artworkContainerFullSize = artworkContainerSize
    val placeholderArtworkAlpha = playerSheetPlaceholderArtworkAlpha(1f)
    val density = LocalDensity.current
    // 黑胶皮肤（LocalPlayerSkin 由 NavGraph 主壳提供）：专辑图整体替换为黑胶唱片，
    // mini/播放页/歌词页小图（同一组件）与飞行层联动
    val isVinyl = LocalPlayerSkin.current == PlayerSkin.VINYL

    // ── 呼吸动画（播放 6dp / 暂停 24dp 内边距）不再走重组 ──
    //
    // ⚠️ artworkPadding 改为 **() -> Dp 延迟读取**：播放/暂停时它是 spring 逐帧变化的值，
    // 之前作为 Dp 参数逐帧重组整条封面链（PlayerControlsView → PlayerCoverCard →
    // AnimatedAlbumCover → 本组件 → PlaybackArtworkFrame，含内部 remember(size) 键失效）。
    // 现在布局尺寸恒定用**满额外框**，padding 只在 Modifier.layout 布局期读取当前值收缩内容：
    // 呼吸逐帧只重布局这一个节点 + 重绘，零重组；上报也走同一回调（实测天然同源）。
    // paddingState 存的是 () -> Dp（readPadding 里再取值），呼吸逐帧只重布局/重绘，零重组
    val paddingState = rememberUpdatedState(artworkPadding)
    // 接管冻结：飞行层接管瞬间记录当前 padding，接管期间布局读冻结值（不再随 spring 每帧失效）
    val frozenPadding = remember { mutableStateOf<Dp?>(null) }
    if (contentPaddingFrozen) {
        if (frozenPadding.value == null) frozenPadding.value = paddingState.value.invoke()
    } else if (frozenPadding.value != null) {
        frozenPadding.value = null
    }

    // The playing state expands the artwork content back to the measured size.
    // Decode for that maximum visible edge so padding motion never triggers new requests.
    val artworkDisplaySizePx = with(LocalDensity.current) { size.roundToPx() }
    SideEffect {
        onArtworkDisplaySizeChanged(artworkDisplaySizePx)
    }

    // ── 上报即所见：量**真正绘制内容的那个节点**，而不是拿外框自己减 padding ──
    //
    // 飞行层的落点必须与真实封面逐像素重合。此前"实测外框内缩 padding"的公式隐含了
    // 两个假设：内容恰好居中、祖先没有任何视觉变换。播放界面横屏（平板沉浸布局）
    // 两条都不成立 —— 封面外层挂着 graphicsLayer(morphScale)，"内缩 padding"用的是
    // 未缩放的 px，算出来的终点和屏幕上实际画出来的封面差出一截；落定那一帧封面
    // 突然跳大/跳小，就是横屏衔接不连贯的根源。
    //
    // 现在把 onGloballyPositioned 挪到内容 Box 上：localBoundingBoxOf 会把祖先的全部
    // 变换（缩放/位移）、约束压缩、padding 一并算进实测矩形 —— 上报值与绘制值**同源**，
    // 任何布局形态下都不可能错位。圆角同理：布局空间的圆角 × (视觉宽/布局宽) =
    // 屏幕上真正看到的圆角。
    var artworkContentBounds by remember { mutableStateOf(Rect.Zero) }
    var artworkContentLayoutWidthPx by remember { mutableStateOf(0) }
    val artworkWindowSize = LocalWindowInfo.current.containerSize
    var boundsWindowSize by remember { mutableStateOf(artworkWindowSize) }
    fun reportArtworkGeometry() {
        val bounds = artworkContentBounds
        val layoutWidthPx = artworkContentLayoutWidthPx
        if (bounds.width > 0f && bounds.height > 0f && layoutWidthPx > 0) {
            // 黑胶皮肤内容是圆形：屏幕圆角 = 视觉短边一半（半径）；经典 = 方形圆角 × 视觉缩放
            val visualCornerRadiusPx = if (isVinyl) {
                bounds.width / 2f
            } else {
                with(density) { cornerRadius.toPx() } * (bounds.width / layoutWidthPx)
            }
            onArtworkGeometryChanged(bounds, visualCornerRadiusPx)
        }
    }
    SideEffect {
        if (boundsWindowSize == artworkWindowSize) reportArtworkGeometry()
    }
    Box(
        modifier = Modifier
            .size(artworkContainerSize)
            .graphicsLayer {
                alpha = if (sharedArtworkVisible) 1f else 0f
                clip = false
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layout { measurable, constraints ->
                    // 呼吸收缩在布局期完成：读当前 padding（冻结期读接管瞬间值）
                    val padding: androidx.compose.ui.unit.Dp = frozenPadding.value ?: paddingState.value.invoke()
                    val padPx = with(density) { padding.roundToPx() }
                    val innerW = (constraints.maxWidth - padPx * 2).coerceAtLeast(0)
                    val innerH = (constraints.maxHeight - padPx * 2).coerceAtLeast(0)
                    val placeable: androidx.compose.ui.layout.Placeable = measurable.measure(
                        androidx.compose.ui.unit.Constraints.fixed(innerW, innerH)
                    )
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.place((constraints.maxWidth - innerW) / 2, (constraints.maxHeight - innerH) / 2)
                    }
                }
                .onGloballyPositioned { coordinates ->
                    artworkContentBounds = coordinates.findRootCoordinates().localBoundingBoxOf(
                        sourceCoordinates = coordinates,
                        clipBounds = false,
                    )
                    artworkContentLayoutWidthPx = coordinates.size.width
                    boundsWindowSize = artworkWindowSize
                    reportArtworkGeometry()
                },
        ) {
            if (!showArtwork) {
                // Keep the measured slot for the player layout, but omit the cover and shadow.
            } else if (artworkBlend.flipState != null) {
                // ⚠️ 黑胶恒定阴影层必须包在 ArtworkFlipLayer **外面**（2026-10-25 二次修复）：
                // 第一版放在 content lambda 里——而 content 渲染于旋转+renderEffect 模糊图层
                // **内部**，阴影照样被动态模糊溶解，竖屏横屏全部无效。
                // 外置后阴影不旋转、不吃模糊，整段翻转稳定存在；内容侧 drawShadow=false 防重影。
                Box {
                    if (isVinyl) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .playbackArtworkShadow(
                                    cornerRadius = artworkContainerFullSize / 2,
                                    alpha = if (artworkBlend.flipState.visibleIsPlaceholder) placeholderArtworkAlpha else 1f,
                                    circular = true,
                                )
                        )
                    }
                    ArtworkFlipLayer(artworkBlend.flipState,
                        contentScale = ContentScale.Crop,
                        circular = isVinyl,
                        // 黑胶大图翻转模糊降档（半径打折）：观感差异小，大尺寸开销显著降低
                        blurStrength = if (isVinyl) 0.5f else 1f,
                    ) { face, blur ->
                        if (isVinyl) {
                            VinylArtworkFrame(
                                bitmap = face,
                                size = artworkContainerFullSize,
                                artworkAlpha = if (artworkBlend.flipState.visibleIsPlaceholder) placeholderArtworkAlpha else 1f,
                                modifier = Modifier.then(blur),
                                drawShadow = false,
                            )
                        } else {
                        PlaybackArtworkFrame(
                            bitmap = face,
                            size = artworkContainerFullSize,
                            cornerRadius = cornerRadius,
                            contentScale = ContentScale.Crop,
                            useSquircleClip = true,
                            circular = circularArtwork,
                            drawArtworkShadow = true,
                            artworkAlpha = if (artworkBlend.flipState.visibleIsPlaceholder) placeholderArtworkAlpha else 1f,
                            artworkEffect = blur,
                        )
                    }
                    }
                }
            } else if (artworkBlend.frames.isEmpty()) {
                if (isVinyl) {
                    VinylArtworkFrame(
                        bitmap = null,
                        size = artworkContainerFullSize,
                        artworkAlpha = if (artworkBlend.isPlaceholder) placeholderArtworkAlpha else 1f,
                    )
                } else {
                    PlaybackArtworkFrame(
                        bitmap = null,
                        size = artworkContainerFullSize,
                        cornerRadius = cornerRadius,
                        modifier = Modifier,
                        contentScale = ContentScale.Crop,
                        useSquircleClip = true,
                        circular = circularArtwork,
                        drawArtworkShadow = true,
                        artworkAlpha = if (artworkBlend.isPlaceholder) placeholderArtworkAlpha else 1f,
                    )
                }
            } else {
                artworkBlend.frames.forEach { frame ->
                    if (isVinyl) {
                        VinylArtworkFrame(
                            bitmap = frame.value,
                            size = artworkContainerFullSize,
                            artworkAlpha = frame.alpha * if (frame.isPlaceholder) placeholderArtworkAlpha else 1f,
                        )
                    } else {
                        PlaybackArtworkFrame(
                            bitmap = frame.value,
                            size = artworkContainerFullSize,
                            cornerRadius = cornerRadius,
                            modifier = Modifier,
                            contentScale = ContentScale.Crop,
                            useSquircleClip = true,
                            circular = circularArtwork,
                            drawArtworkShadow = true,
                            artworkAlpha = frame.alpha * if (frame.isPlaceholder) placeholderArtworkAlpha else 1f,
                        )
                    }
                }
            }
        }
    }
}
