package com.sennagiapp.mgaide.ui.components

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity

/**
 * 让整棵子树的**位置**与系统状态栏显隐彻底脱钩（不受状态栏影响）。
 *
 * 为什么需要：
 * 媒体查看器里点一下切到「无顶栏底栏」状态会把系统状态栏一起隐藏。状态栏一隐藏，
 * `WindowInsets.statusBars` 的 top 就变成 0，而所有页面内部都按这段高度留白
 *（Miuix `TopAppBar` 自己带的 `windowInsetsPadding(systemBars.only(Top))`、
 *  各页的 `statusBarsPadding()`、以及直接用 `WindowInsets.statusBars` 算出的顶距）。
 * 于是被查看器盖住的那一页会**少一段顶部留白、整页往上缩**；
 * 等关闭查看器、状态栏重新出现，它才掉回原位 —— 肉眼就是「页面弹了一下」。
 *
 * 解决办法：把「少掉的那一段」当作顶部内边距补回去。
 * - 状态栏可见时补偿为 0 —— 与不用这个修饰符**完全一样**，正常状态零风险；
 * - 状态栏隐藏时补偿 = 状态栏高度 —— 页面停在原地看着不变。
 *
 * 为什么补在整棵子树外面就能全部抵消：
 * 页面内部那些依赖状态栏高度的排布全部在子树里，它们随 inset 变化的量
 * 正好被这里的补偿抵消，净位移恒为 0（底边也不会动：补偿后的区域下沿仍在原位）。
 * 代价只是状态栏隐藏期间顶沿那一条（通常 24~30dp）露出的是外层底色 ——
 * 而那个状态只存在于查看器铺满屏幕的时候，看不见。
 *
 * ⚠️ **例外：长文模式查看器自己也是一整页**（漫画 / 文章，主导航栈里的真实子页面）。
 * 它不需要"位置不动"，反而需要**真正铺满**：此时若还补那一条，顶部就会多出一块
 * 外层底色的空白条（就是"长图页状态栏位置多一个白块"）。所以那一层传入
 * [enabled] = false，完全不做补偿。
 *
 * 只在**布局阶段**读 inset：不读进组合，所以状态栏进出动画期间只会触发布局，
 * 不会引起导航树重组。
 *
 * @param enabled false = 完全不补偿（子树按真实 inset 排布，可真正铺满）
 */
@Composable
fun Modifier.stableStatusBarTop(
    enabled: Boolean = true,
): Modifier {
    if (!enabled) return this
    // 在组合里只取到 WindowInsets 实例（不读值），值留到 measure 里读。
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues()
    val density = LocalDensity.current
    // 状态栏高度是个常量：记录观察到的最大值当基准，只增不减。
    //（首帧若恰好是隐藏态，基准为 0 —— 退化成"不补偿"，与改造前一致，不会反向偏移）
    val maxTopPx = remember { intArrayOf(0) }
    return this.then(
        Modifier.layout { measurable, constraints ->
            val topPx = with(density) { statusBarPadding.calculateTopPadding().roundToPx() }
            if (topPx > maxTopPx[0]) maxTopPx[0] = topPx
            val compensate = (maxTopPx[0] - topPx).coerceAtLeast(0)
            if (compensate == 0) {
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
            } else {
                val placeable = measurable.measure(
                    constraints.copy(
                        minHeight = (constraints.minHeight - compensate).coerceAtLeast(0),
                        maxHeight = (constraints.maxHeight - compensate).coerceAtLeast(0),
                    )
                )
                layout(placeable.width, placeable.height + compensate) {
                    placeable.placeRelative(0, compensate)
                }
            }
        }
    )
}

/**
 * [stableStatusBarTop] 的**反向补偿**：把这个子树向上扩展同样的高度，
 * 让"满屏页"（长文查看器这类自己铺满整屏的页面）真正画到窗口顶端。
 *
 * 为什么需要成对使用：
 * [stableStatusBarTop] 在状态栏隐藏时会给整棵导航子树补一段顶部内边距（保护底下页面不跳），
 * 但满屏页不该吃这段内边距 —— 它要顶到屏幕最上沿。这个修饰符把那段"吃掉"。
 *
 * ⚠️ 关键：与 [stableStatusBarTop] **在同一个布局阶段、用同一份 inset 值**计算。
 * 早先版本把这段量在**组合期**读出来再传下去，而补偿是在布局期读的 ——
 * 系统状态栏进出（约 200ms 的 inset 动画）期间两者差一帧，页面就会上下轻微抖动。
 * 两边都放到 measure 里读，补偿量与上移量逐帧严格相等，净位移恒定，不再抖。
 */
@Composable
fun Modifier.consumeStatusBarCompensation(): Modifier {
    // 同样只在组合里取 WindowInsets 实例，值留到 measure 读。
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues()
    val density = LocalDensity.current
    val maxTopPx = remember { intArrayOf(0) }
    return this.then(
        Modifier.layout { measurable, constraints ->
            val topPx = with(density) { statusBarPadding.calculateTopPadding().roundToPx() }
            if (topPx > maxTopPx[0]) maxTopPx[0] = topPx
            val lift = (maxTopPx[0] - topPx).coerceAtLeast(0)
            if (lift == 0) {
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
            } else {
                // 量得更高（+lift），再整体上移 lift：可见区域正好补齐窗口顶部，
                // 与 stableStatusBarTop 补下来的那段完全抵消。
                val placeable = measurable.measure(
                    constraints.copy(
                        minHeight = constraints.minHeight + lift,
                        maxHeight = constraints.maxHeight + lift,
                    )
                )
                layout(placeable.width, placeable.height - lift) {
                    placeable.placeRelative(0, -lift)
                }
            }
        }
    )
}

/**
 * 无条件把这个子树**向上扩展一整个状态栏高度**（并向下补齐底部），
 * 让满屏页的黑底从一开始就盖住窗口最顶端。
 *
 * 与 [consumeStatusBarCompensation] 的区别：
 * - 那个是"抵消"——只在 `stableStatusBarTop` 真的补了内边距时才上移，状态栏可见时不动；
 * - 这个是"直接盖上去"——无论状态栏是否可见都多画一条。
 *
 * 为什么弹幕页需要这个：系统栏隐藏有几十毫秒的延迟（甚至个别机型会晚一点），
 * 那段时间窗口顶端露出的仍是根容器底色（浅色）。只有让黑底无条件先画到最顶端，
 * 才能保证"一开始就是黑的"，而不是先看到一条浅色再消失。
 *
 * ⚠️ 只用于**整页纯色/纯黑**的满屏页：它会把内容整体上移一个状态栏高度，
 * 普通页面用会顶掉自己的顶栏留白。
 */
@Composable
fun Modifier.extendOverStatusBar(): Modifier {
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues()
    val density = LocalDensity.current
    val maxTopPx = remember { intArrayOf(0) }
    return this.then(
        Modifier.layout { measurable, constraints ->
            val topPx = with(density) { statusBarPadding.calculateTopPadding().roundToPx() }
            if (topPx > maxTopPx[0]) maxTopPx[0] = topPx
            val extra = maxTopPx[0]
            if (extra <= 0) {
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
            } else {
                val placeable = measurable.measure(
                    constraints.copy(
                        minHeight = constraints.minHeight + extra,
                        maxHeight = constraints.maxHeight + extra,
                    )
                )
                layout(placeable.width, placeable.height - extra) {
                    placeable.placeRelative(0, -extra)
                }
            }
        }
    )
}
