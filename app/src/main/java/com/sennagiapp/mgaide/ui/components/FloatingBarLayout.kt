package com.sennagiapp.mgaide.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 底栏与 mini 播放器共用的浮动布局常量。
 *
 * 1:1 移植自 `参考项目/Melox-ssh/.../ui/IosLikeFloatingPlayerScaffold.kt`。
 *
 * Melox 的做法是：**底栏和 mini 播放器不各自算边距**，两者放进同一个 Column，
 * 共用一个底距函数 [floatingBottomBarBottomPadding] 和一个间隙常量
 * [FLOATING_MINI_PLAYER_BOTTOM_PADDING]。这样材质一致、边距同源、间距自然，
 * 不会出现"某个尺寸下贴太近"。
 *
 * 之前 MGAide 的问题正是两边各算各的：
 *  - 底栏用 GlassNavigationBar 自带的 windowInsets；
 *  - mini 播放器用写死的 navBarHeight = 64.dp 减 12.dp。
 * 两套数一旦不同源，某些尺寸下必然打架。
 */

/** 底栏胶囊本体（不含系统导航条）的底距。 */
internal val FLOATING_NAVIGATION_BAR_BOTTOM_PADDING_WITHOUT_SYSTEM_NAVIGATION = 24.dp

/**
 * mini 播放器与底栏之间的间隙（底栏显示时）。
 *
 * Melox 的 `miniPlayerNavigationGap` 在底栏可见时是 0.dp —— 间隙由
 * [FLOATING_MINI_PLAYER_BOTTOM_PADDING] 统一表达，不再叠加第二份。
 */
internal val FLOATING_MINI_PLAYER_BOTTOM_PADDING = 8.dp

/**
 * 阴影留白：玻璃胶囊带投影，容器要给它留出绘制空间，否则阴影会被裁掉。
 * Melox 的 FLOATING_NAVIGATION_BAR_SHADOW_PADDING = 10.dp。
 */
internal val FLOATING_NAVIGATION_BAR_SHADOW_PADDING = 10.dp

/**
 * 底栏（含系统导航条 inset）的底部留白。底栏与 mini 播放器的**唯一**底距来源。
 *
 * 有手势条时：inset + 8dp；没有时：16dp。这两个数是 Melox 实测值。
 */
internal fun floatingBottomBarBottomPadding(navigationBarBottomInset: Dp): Dp =
    if (navigationBarBottomInset > 0.dp) {
        navigationBarBottomInset + 8.dp
    } else {
        16.dp
    }

/**
 * 底栏隐藏时，mini 播放器自己的底距（要落到底栏原来占的位置）。
 */
internal fun floatingMiniPlayerBottomPaddingWhenNavigationIsHidden(
    navigationBarBottomInset: Dp,
): Dp = (floatingBottomBarBottomPadding(navigationBarBottomInset) -
    FLOATING_MINI_PLAYER_BOTTOM_PADDING).coerceAtLeast(0.dp)
