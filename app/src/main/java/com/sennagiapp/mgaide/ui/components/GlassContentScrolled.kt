// 玻璃顶栏「内容是否被滚下去」的判定 —— 齐 miuix glass 迁移指南第 5 节第 4 条。
//
// 为什么需要一个单独的函数：
//
// 1. 阈值要用 `< -1f` 而非 `< 0f`：iOS 风格回弹松手瞬间 `contentOffset` 会在 0 附近来回抖，
//    用 `0f` 判定会让顶栏材质跟着闪（出来→消失→出来）。
//    另外必须叠加 `overscrollOffset < -1f` —— 短列表上拉越界时 `contentOffset` 一直是 0，
//    只看它的话顶栏材质压根不浮起来，看起来像顶栏和内容脱钩。
//    （反编译确认 `GlassTopAppBar` 内部正是这么算的，我们只是把同一套判据补到
//     `isContentScrolled` 上，让程序化滚动也能激活。）
//
// 2. 程序化滚动（`animateScrollToItem`）不经 `NestedScrollConnection`，不更新
//    `contentOffset` / `overscrollOffset`（指南 7.2）。所以必须显式传
//    `listState.canScrollBackward`，否则点「回到顶部」/ 切筛选跳顶之后，
//    内容已经在中间了但顶栏还是透明无模糊。
//
// 3. `isContentScrolled` 参数类型是 **Boolean**（编译器确认），不是 `() -> Float`。

package com.sennagiapp.mgaide.ui.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.remember
import top.yukonga.miuix.kmp.basic.ScrollBehavior

/** 列表版：正文是 LazyColumn 时用这个。 */
@Composable
internal fun rememberIsContentScrolled(
    listState: LazyListState?,
    scrollBehavior: ScrollBehavior?,
): Boolean {
    // canScrollBackward 是 State<Boolean>，只在跨阈值时通知；读 value 不会每帧重组。
    val canScrollBackward: State<Boolean>? = remember(listState) {
        listState?.let { derivedStateOf { it.canScrollBackward } }
    }
    return isContentScrolledNow(canScrollBackward?.value == true, scrollBehavior)
}

/** 网格版：正文是 LazyVerticalGrid 时用这个（我的页）。 */
@Composable
internal fun rememberIsContentScrolled(
    gridState: LazyGridState?,
    scrollBehavior: ScrollBehavior?,
): Boolean {
    val canScrollBackward: State<Boolean>? = remember(gridState) {
        gridState?.let { derivedStateOf { it.canScrollBackward } }
    }
    return isContentScrolledNow(canScrollBackward?.value == true, scrollBehavior)
}

/** 错落网格版：正文是 LazyVerticalStaggeredGrid 时用这个（漫展壁纸页）。 */
@Composable
internal fun rememberIsContentScrolled(
    staggeredState: LazyStaggeredGridState?,
    scrollBehavior: ScrollBehavior?,
): Boolean {
    val canScrollBackward: State<Boolean>? = remember(staggeredState) {
        staggeredState?.let { derivedStateOf { it.canScrollBackward } }
    }
    return isContentScrolledNow(canScrollBackward?.value == true, scrollBehavior)
}

/** 兜底版：拿不到 listState、只能靠顶栏自己累积的滚动量（首页动态页）。 */
@Composable
internal fun rememberIsContentScrolled(scrollBehavior: ScrollBehavior?): Boolean =
    isContentScrolledNow(false, scrollBehavior)

/**
 * 判据本体。
 *
 * @param canScrollBackward 调用方从 listState 推出的「内容已离开顶部」。
 * @param scrollBehavior 顶栏滚动行为，`state` 上带 contentOffset / overscrollOffset。
 */
private fun isContentScrolledNow(
    canScrollBackward: Boolean,
    scrollBehavior: ScrollBehavior?,
): Boolean {
    if (canScrollBackward) return true
    val state = scrollBehavior?.state ?: return false
    return state.contentOffset < -1f || state.overscrollOffset < -1f
}
