package com.sennagiapp.mgaide.ui.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 底栏实测高度的容差（相对设计值，双向）。
 *
 * 取 16dp 的理由 —— 它要能同时满足两件事：
 *
 * 1. **容忍正常抖动**：主题圆角、字重、字号带来的差异是 ±2dp 量级，16dp 绰绰有余。
 * 2. **拒绝 inset 归零**：转屏 / 转场重分发时 `navigationBars` inset 会短暂变 0，
 *    此时实测 = 胶囊高度（54dp），与设计值的差**恰好是 navBar inset 本身**
 *    （手势导航约 24dp、三键约 48dp）。容差必须小于它才能把这类测量挡在外面，
 *    所以不能取 24dp（正好等于手势导航的 inset，会放行）。
 *
 * 而真正「被别的控件影响」的偏差是几十到上百 dp（编辑态下沉 80dp、dock 收起、
 * morph 冻结期报出屏幕外坐标），16dp 一刀切得掉。
 */
internal val BottomBarHeightTolerance = 16.dp

/**
 * miuix rc06 `GlassNavigationBar` 的**最小**底距：官方内部是
 * `max(24dp, max(navigationBars, displayCutout, captionBar))`（见 `NavigationBarInsetsKt`）。
 *
 * 2026-12-19 用户截图「不同比例下 mini 播放器底距不同，这位用户的就贴到底栏了」：
 * 部分手势导航机型 `navigationBars` 的 bottom inset 只有 16dp 甚至更小，而官方底距
 * 仍按 24dp 兜底 —— 此前设计值按 `54 + navInset` 算（没兜 24dp），实测可信的兜底值
 * 跟真实布局差出 `24 - navInset`，mini 的 8dp 设计间距被这段差值吃掉，看起来就是贴底。
 */
internal val NavigationBarMinBottomPadding = 24.dp

/**
 * 底栏「上沿到窗口底」的设计距离（不含实测）。
 *
 * 口径与 miuix rc06 真实布局一致：胶囊高度 + `max(24dp, 导航条 inset)`。
 *
 * ⚠️ 胶囊高度由调用方传入而不是在这里直接读 `GlassNavigationBarDefaults.Height`：
 * miuix 是 Java 21 目标（class 65），单测 JVM 是 17，**在单测里引用它会
 * UnsupportedClassVersionError**（2026-12-10 实测）。所以这个纯函数不碰 miuix，
 * 生产代码调用时传 [top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults.Height]。
 */
internal fun designBottomBarHeight(capsuleHeight: Dp, navBarInset: Dp): Dp =
    capsuleHeight + maxOf(NavigationBarMinBottomPadding, navBarInset)

/**
 * 底栏实测高度是否可信。
 *
 * 2026-12-10 用户「底栏好像被往下压了……重启一下又正常了，你加固一下，可能是被别的
 * 控件影响了」：`MgBottomBar` 用 `positionInWindow()` 实测「上沿到窗口底」的距离，
 * 而 mini 播放器的下边距**直接吃这个值**（`bottomBarHeight + (-6).dp`）。
 * 只要测量那一刻底栏正被别的机制挪动（编辑态下沉、dock 收起、morph 冻结、转屏
 * insets 归零），这个值就会变成一个和真实布局无关的数 —— mini 被推下去或顶上去，
 * 而且**不会自己恢复**（测量只在底栏重新布局时刷新，位置错了就一直是错的）。
 *
 * 重启能好，是因为重启后第一次测量就是干净值 —— 这正好印证「值被污染」而非布局本身错。
 *
 * 修法：测量结果只当**候选值**，落在设计值 ±[BottomBarHeightTolerance] 内才采纳；
 * 否则沿用上一次可信值。异常期（编辑态/过渡态）本来就不需要精确值，丢掉不影响观感，
 * 而任何一次扰动都再也无法把底栏/mini 永久推歪。
 */
internal fun isPlausibleBottomBarHeight(
    measured: Dp,
    capsuleHeight: Dp,
    navBarInset: Dp,
): Boolean {
    if (measured.value.isNaN()) return false
    val design = designBottomBarHeight(capsuleHeight, navBarInset)
    return measured >= design - BottomBarHeightTolerance &&
        measured <= design + BottomBarHeightTolerance
}

/**
 * 把候选实测值收敛成「可信值」：不可信时原样返回 [previous]。
 *
 * 纯函数，便于单测钉住行为（见 `BottomBarHeightGuardTest`）。
 */
internal fun acceptBottomBarHeight(
    previous: Dp,
    measured: Dp,
    capsuleHeight: Dp,
    navBarInset: Dp,
): Dp = if (isPlausibleBottomBarHeight(measured, capsuleHeight, navBarInset)) measured else previous

/**
 * 系统导航条 inset 的「稳定值」。
 *
 * 2026-12-10 用户「底栏好像被往下压了……重启一下又正常了」的第二条根因：
 * 底栏**自身的位置**也吃 `WindowInsets.navigationBars`。转屏、转场、morph 冻结、
 * 键盘弹出/收起时，这个 inset 会短暂变成 0，底栏于是贴着屏幕底边画一帧甚至几帧 ——
 * 观感就是「底栏被往下压」。而这类归零只持续很短，等它恢复时如果页面刚好没有重组，
 * 就会停在错误位置。
 *
 * 修法：把 inset 当**单调记忆**处理 —— 见过非零值之后，就不再接受 0。
 *
 * ⚠️ 为什么可以一直记住：底部导航条在本 App 的任何页面里都是存在的（沉浸式全屏
 * 弹幕那条路径是 NavGraph 单独 `hide(systemBars())`，它不走底栏），所以「见过 24dp
 * 就一直是 24dp」是成立的。反向（手势导航 ↔ 三键导航切换）会带来真实变化，
 * 所以只挡 0，不挡其它值。
 *
 * 纯函数，便于单测钉住（见 `BottomBarHeightGuardTest`）。
 */
internal fun stableNavBarInset(previous: Dp, current: Dp): Dp = when {
    // 归零一律视为"还没拿到"，沿用上一次见过的非零值
    current <= 0.dp -> previous
    else -> current
}
