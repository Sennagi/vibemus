package com.sennagiapp.mgaide.ui.home

import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.util.lerp
import kotlin.math.abs

/**
 * 视差（Parallax）统一模型 —— **逐行对齐 Material 3 Carousel 官方实现**，列表头图与播放页共用一套。
 *
 * ## 权威出处（改视差前必读，别再自己发明公式）
 * androidx.compose.material3.carousel 的 `Modifier.carouselParallaxScrollEffect()`
 * （material3 1.5.0-alpha28+，文件 compose/material3/.../carousel/CarouselParallaxScrollEffect.kt）。
 * 它的核心函数是私有的 `calculateItemInfo(...)`，原文（节选，仅去掉空行）：
 *
 * ```kotlin
 * val maskIntensity = getMaskIntensity(itemMainAxisSize, itemCrossAxisSize)
 * val parallaxDistance = itemMainAxisSize * maskIntensity
 *
 * // 项从视口起始侧（左/上）进出
 * if (itemOffset < viewportStartOffset) {
 *     val offscreenDistance = viewportStartOffset - itemOffset
 *     val maskProgress = (offscreenDistance / itemMainAxisSize).coerceIn(0f, 1f)
 *     maskStart = lerp(0f, itemMainAxisSize * (1f - maskIntensity), maskProgress)
 *     maskEnd   = itemMainAxisSize
 *     parallax  = lerp(0f, parallaxDistance, maskProgress)          // 正：与滚动相反
 * }
 * // 项从视口末端侧（右/下）进出
 * if (itemOffset > viewportEndOffset - itemMainAxisSize) {
 *     val offscreenDistance = -(viewportEndOffset - itemOffset - itemMainAxisSize)
 *     val maskProgress = (offscreenDistance / itemMainAxisSize).coerceIn(0f, 1f)
 *     maskStart = 0f
 *     maskEnd   = lerp(itemMainAxisSize, itemMainAxisSize * maskIntensity, maskProgress)
 *     parallax  = -lerp(0f, parallaxDistance, maskProgress)         // 负：与滚动相反
 * }
 * // 完全可见
 * parallax = 0f; maskProgress = 0f
 * ```
 *
 * 官方设计文档的原话（m3.material.io/components/carousel/guidelines）：
 * - Motion: "Carousel **items** move at a different speed than their **content**, creating a parallax effect"
 * - "Item **visuals** have a parallax effect when scrolled"
 * - 属性文档：`parallax` = "The distance in pixels to translate this item's **content** in the main
 *   scrolling axis. When an item is exiting the viewport, parallax will translate the content in the
 *   opposite direction of scroll, making it look like the item is moving more slowly **and being
 *   compressed against the edge of the viewport**."
 *
 * ## 由此推出的四条硬口径（本项目曾经做错的地方）
 * 1. **视差的甲方是「项」，乙方是「项内视觉」**：项（卡片/页面/头图块）随滚动**全速**移动，
 *    只有项内的视觉（图片）平移。所以位移挂在**视觉**上，不挂在卡片容器、更不挂在整层页面上。
 * 2. **驱动量是「已移出视口的像素」，不是「滚动总位移」**：`maskProgress = 移出像素 / 项主轴尺寸`
 *    （clamp 0..1）。项**完全可见时 maskProgress = 0 ⇒ 视差为 0**，只在进出视口（贴边）时出现。
 * 3. **幅度自带封顶 = 项主轴尺寸 × maskIntensity**：`maskIntensity` 由项的**宽高比**决定
 *    （M3 `getMaskIntensity`：≥16:9 → 1/2，16:9~1:1 → 1/3~1/2 线性，1:1~9:16 → 1/4~1/3，
 *    更窄 → 1/4）。越宽的画面可承受的裁切越多 → 滞后越明显。**没有任何手调 ratio，也没有阻力/
 *    falloff 曲线** —— 官方就是一条过原点的直线，非线性只来自「完全可见段恒为 0、进出段才增长」。
 * 4. **必须有裁切配合**：官方同时给出 maskStart/maskEnd（可见窗口收窄），视觉是「项被压向视口
 *    边缘」。列表头图 / 横向轮播这两种场景，视口本身就充当裁切（位移的那一侧永远在屏幕外），
 *    故只需外层 `clipToBounds()`，或卡片自身的圆角裁切。
 *
 * ## 本工程两处落地（各由哪个函数负责）
 * - 列表头图随列表上滚（纵向）：[Parallax.leadingExitShiftPx]
 * - 横向轮播（推荐 tab 英雄区）：[Parallax.itemInfo] + [Modifier.pagerCarouselItemParallax]
 * - 播放页**不做任何视差**（背景层、专辑图、切歌转场、面板升降全部无位移；8.5.027 按用户口径撤除）
 *
 * 本文件按上述口径实现：位移 = `maskIntensity × 已移出视口像素`（封顶 = 尺寸 × maskIntensity）。
 * 全部读取发生在绘制阶段（graphicsLayer lambda 内），滚动/拖拽过程零重组。
 */
internal object Parallax {

    /** M3 `getMaskIntensity`：位移幅度上限占项主轴尺寸的比例，落在 [1/4, 1/2] 区间 */
    fun maskIntensity(itemMainAxisPx: Float, itemCrossAxisPx: Float): Float {
        if (itemMainAxisPx <= 0f || itemCrossAxisPx <= 0f) return 1f / 4f
        val ar = itemMainAxisPx / itemCrossAxisPx
        return when {
            ar > 16f / 9f -> 1f / 2f
            ar > 1f -> lerpFraction(1f / 3f, 1f / 2f, (ar - 1f) / (16f / 9f - 1f))
            ar > 9f / 16f -> lerpFraction(1f / 4f, 1f / 3f, (ar - 9f / 16f) / (1f - 9f / 16f))
            else -> 1f / 4f
        }
    }

    /**
     * 项从视口**起始侧（左/上）**移出时，项内视觉应施加的平移（正 = 向下/向右）。
     *
     * 典型场景：列表顶部的头图随列表上滚（`scrolledOutPx` = 已滚出像素，正数）。
     * 效果：视觉以 (1 - maskIntensity) 倍速跟随，看起来移动更慢、被压向视口上边缘。
     */
    fun leadingExitShiftPx(
        scrolledOutPx: Float,
        itemMainAxisPx: Float,
        itemCrossAxisPx: Float
    ): Float = shiftMagnitudePx(scrolledOutPx, itemMainAxisPx, itemCrossAxisPx)

    /**
     * 位移绝对量：`itemMainAxisSize × maskIntensity × maskProgress`，与官方
     * `lerp(0f, parallaxDistance, maskProgress)` 等价（`maskProgress` 对移出像素做 clamp，
     * 因此项完全滚出后位移自然封顶在 尺寸 × maskIntensity）。
     */
    private fun shiftMagnitudePx(
        scrolledOutPx: Float,
        itemMainAxisPx: Float,
        itemCrossAxisPx: Float
    ): Float {
        if (itemMainAxisPx <= 0f || scrolledOutPx == 0f) return 0f
        val maskProgress = (abs(scrolledOutPx) / itemMainAxisPx).coerceIn(0f, 1f)
        if (maskProgress == 0f) return 0f
        return itemMainAxisPx * maskIntensity(itemMainAxisPx, itemCrossAxisPx) * maskProgress
    }

    /**
     * M3 `calculateItemInfo(...)` 的逐行等价实现（官方是 `private`，此处按同一公式重写）——
     * **横向轮播（Pager / LazyRow）专用**，返回「项内视觉」该平移多少 + 可见窗口收到哪里。
     *
     * 参数全部来自滚动容器的 layoutInfo：
     * - [itemMainAxisSize] 项主轴尺寸（横向 = 项宽）
     * - [itemCrossAxisSize] 项交叉轴尺寸（横向 = 视口高）
     * - [itemOffset] 项起点相对视口起点的像素
     * - [viewportStartOffset] / [viewportEndOffset] 视口两端（含 contentPadding 后的真实范围）
     */
    fun itemInfo(
        isItemVisible: Boolean,
        itemMainAxisSize: Float,
        itemCrossAxisSize: Float,
        itemOffset: Float,
        viewportStartOffset: Float,
        viewportEndOffset: Float,
    ): CarouselItemInfo {
        if (!isItemVisible || itemMainAxisSize == 0f) return CarouselItemInfo.Empty

        val maskIntensity = maskIntensity(itemMainAxisSize, itemCrossAxisSize)
        val parallaxDistance = itemMainAxisSize * maskIntensity

        // 项正从视口起始侧（左/上）进出：视觉被推回视口内 → 看起来移动更慢
        if (itemOffset < viewportStartOffset) {
            val offscreenDistance = viewportStartOffset - itemOffset
            val maskProgress = (offscreenDistance / itemMainAxisSize).coerceIn(0f, 1f)
            return CarouselItemInfo(
                maskStart = lerp(0f, itemMainAxisSize * (1f - maskIntensity), maskProgress),
                maskEnd = itemMainAxisSize,
                parallax = lerp(0f, parallaxDistance, maskProgress),
                maskProgress = maskProgress,
            )
        }

        // 项正从视口末端侧（右/下）进出
        if (itemOffset > viewportEndOffset - itemMainAxisSize) {
            val offscreenDistance = -(viewportEndOffset - itemOffset - itemMainAxisSize)
            val maskProgress = (offscreenDistance / itemMainAxisSize).coerceIn(0f, 1f)
            return CarouselItemInfo(
                maskStart = 0f,
                maskEnd = lerp(itemMainAxisSize, itemMainAxisSize * maskIntensity, maskProgress),
                parallax = -lerp(0f, parallaxDistance, maskProgress),
                maskProgress = maskProgress,
            )
        }

        // 完全可见：视差恒为 0（这就是「非线性」的来源——只有贴边进出段才有位移）
        return CarouselItemInfo(
            maskStart = 0f,
            maskEnd = itemMainAxisSize,
            parallax = 0f,
            maskProgress = 0f,
        )
    }

    /** 与 androidx.compose.ui.util.lerp(outputMin, outputMax, inputMin, inputMax, value) 同式 */
    private fun lerpFraction(start: Float, stop: Float, fraction: Float): Float =
        start + (stop - start) * fraction.coerceIn(0f, 1f)
}

/** M3 `CarouselParallaxScrollEffectItemInfo` 的等价物（只保留本工程要用的四个量）。 */
internal data class CarouselItemInfo(
    /** 可见窗口在项内的起点（横向 = 左边距），随项移出而增大/不变 */
    val maskStart: Float,
    /** 可见窗口在项内的终点（横向 = 右边），随项移出而减小/不变 */
    val maskEnd: Float,
    /** 项内视觉沿主轴应平移的像素（正 = 右/下），方向与滚动相反 */
    val parallax: Float,
    /** 0 = 项完全可见（无视差）；1 = 项已完全移出 */
    val maskProgress: Float,
) {
    companion object {
        /** 官方 EmptyCarouselParallaxScrollEffectItemInfo（项不可见时全零） */
        val Empty = CarouselItemInfo(maskStart = 0f, maskEnd = 0f, parallax = 0f, maskProgress = 0f)
    }
}

/**
 * 把 M3 `Modifier.carouselParallaxScrollEffect(index, state, shape)` 的口径接到 [PagerState] 上
 * —— 官方只提供了 [androidx.compose.foundation.lazy.LazyListState] 与
 * [androidx.compose.foundation.lazy.grid.LazyGridState] 两个重载，Pager 需要按同一公式自己接。
 *
 * ## 用法（关键：挂在「项内视觉」上，不要挂在项容器上）
 * ```
 * Box(Modifier.fillMaxSize().background(卡片底色)) {          // ← 项容器：随手指全速移动
 *     Box(Modifier.fillMaxSize().pagerCarouselItemParallax(   // ← 项内视觉：滞后 + 被裁切
 *             state = pagerState, index = page)) {
 *         AsyncImage(...)                                     // 图片（+ 需要随图走的遮罩）
 *     }
 *     Column { Text(标题) }                                   // ← 文字留在外面：不被裁切、不被拖慢
 * }
 * ```
 *
 * ## 两件事必须成对（官方：`placeWithLayer(clip = true, shape = maskShape)` + `translate(parallax)`）
 * - **裁切**：可见窗口按 [CarouselItemInfo.maskStart]/[CarouselItemInfo.maskEnd] 收窄，
 *   视觉上「项被压向视口边缘」；它同时负责**盖住平移后露出的空档**（少了裁切，位移那一侧会露出底色）。
 * - **平移**：项内视觉反向平移，幅度 = 尺寸 × maskIntensity × maskProgress，封顶 = 尺寸 × maskIntensity。
 *   少了平移，就只剩「项跟着手指平移」——也就是所谓的「图片并行，没有任何视差」。
 *
 * 读取全部发生在**绘制阶段**（drawWithContent 内读 layoutInfo），滚动过程不触发重组。
 */
internal fun Modifier.pagerCarouselItemParallax(
    state: PagerState,
    index: Int,
): Modifier = this.drawWithContent {
    val layoutInfo = state.layoutInfo
    // 注意：foundation 1.11 起 `PageInfo` 是 sealed interface，只有 index/key/offset —— **没有 size**；
    // 项主轴尺寸要从 PagerLayoutInfo.pageSize 取（Pager 要求所有页同尺寸，这里就是解析后的页宽 px）。
    val pageInfo = layoutInfo.visiblePagesInfo.firstOrNull { it.index == index }
    val info = Parallax.itemInfo(
        isItemVisible = pageInfo != null,
        itemMainAxisSize = layoutInfo.pageSize.toFloat(),
        itemCrossAxisSize = layoutInfo.viewportSize.height.toFloat(),
        itemOffset = (pageInfo?.offset ?: 0).toFloat(),
        viewportStartOffset = layoutInfo.viewportStartOffset.toFloat(),
        viewportEndOffset = layoutInfo.viewportEndOffset.toFloat(),
    )
    if (info.maskProgress <= 0f) {
        // 项完全可见：官方在此分支同样不裁切、不平移
        drawContent()
    } else {
        clipRect(
            left = info.maskStart,
            top = 0f,
            right = info.maskEnd,
            bottom = size.height,
        ) {
            translate(left = info.parallax) { this@drawWithContent.drawContent() }
        }
    }
}
