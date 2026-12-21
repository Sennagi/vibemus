package com.sennagiapp.mgaide.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassNavigationRail
import top.yukonga.miuix.kmp.glass.GlassNavigationRailDefaults
import top.yukonga.miuix.kmp.glass.GlassNavigationRailState
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults

/**
 * 「自带 tab 的页面」接管左栏时的一组 tab（图标 + 文案 + 选中态）。
 * 非空时左栏只渲染这一组，[SideNavigationRail] 的 visibleTabs / selectedTabIndex 不再参与；
 * 点击仍走同一个 onTabClick(下标)。
 */
data class RailTabSpec(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val label: String,
    val selected: Boolean,
)

/**
 * 大屏左栏（MGAide `SideNavigationRail` 同实现，Mishka 契约）：
 *  - 调用点**不要传** align/fillMaxHeight/background：位置由组件按 Margin 自己定，
 *    背景必须交给玻璃材质（外面套实色 Box 会把玻璃糊成一块板）。
 *  - `backdrop` 必须给真实采样源（壳上 `layerBackdrop` 录的那块），否则玻璃没内容可采。
 *  - 高级材质关闭时**故意不给** backdrop，让它退化成实色板 —— 这正是关闭态要的形态。
 *
 * VibeMus 四个 tab 的图标/文案与竖屏底栏完全同一组（见 HomeScreen 的 MgBottomBar items）。
 */
@Composable
fun SideNavigationRail(
    railState: GlassNavigationRailState,
    visibleTabs: List<Int> = listOf(0, 1, 2, 3),
    selectedTabIndex: Int,
    onTabClick: (Int) -> Unit,
    backdrop: LayerBackdrop? = null,
    customTabs: List<RailTabSpec>? = null,
    /** 非 null 时直接用它当选中下标（-1 = 无选中）。二级页传 -1，与 Mishka 一致。 */
    selectedIndexOverride: Int? = null,
    /** 设置入口（展开态页头、收起按钮右侧；样式与收起按钮一致）。null = 不显示。 */
    onSettingsClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val glassItems = if (customTabs != null) {
        customTabs.map { spec ->
            GlassNavigationItem(
                icon = spec.icon,
                label = spec.label,
                contentDescription = spec.label,
            )
        }
    } else {
        visibleTabs.map { tab ->
            val (icon, label) = when (tab) {
                0 -> MgaideIcons.Home to tr("首页", ja = "ホーム", en = "Home", hk = "首頁")
                1 -> MgaideIcons.Music to tr("曲库", ja = "ライブラリ", en = "Library", hk = "曲庫")
                2 -> MgaideIcons.GridView to tr("音乐库", ja = "ミュージック", en = "Browse", hk = "音樂庫")
                3 -> MgaideIcons.Contacts to tr("我的", ja = "マイページ", en = "Me", hk = "我的")
                else -> MgaideIcons.Home to tr("首页", ja = "ホーム", en = "Home", hk = "首頁")
            }
            GlassNavigationItem(
                icon = icon,
                label = label,
                contentDescription = label,
            )
        }
    }

    val primarySelectedIndex = selectedIndexOverride ?: if (customTabs != null) {
        customTabs.indexOfFirst { it.selected }
    } else {
        visibleTabs.indexOf(selectedTabIndex)
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            // 「左侧栏不需要做系统导航栏避让」：组件内部 windowInsetsPadding 会扣掉祖先已消费的那部分，
            // 这里先 consume 掉 navigationBars。状态栏那一份保留（折叠药丸的 collapsedTop 只有几 dp）。
            .consumeWindowInsets(WindowInsets.navigationBars)
    ) {
        MiuixIndicationProvider {
            GlassNavigationRail(
                items = glassItems,
                selectedIndex = primarySelectedIndex,
                onSelect = { index ->
                    if (customTabs != null) {
                        onTabClick(index)
                    } else {
                        visibleTabs.getOrNull(index)?.let(onTabClick)
                    }
                },
                backdrop = backdrop.takeIf { LocalAdvancedMaterialEnabled.current },
                state = railState,
            )
        }
        if (onSettingsClick != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(railComponentInsets())
            ) {
                // 只在"已经开始展开"之后组合：静止收起时不能留一块看不见的热区。
                val settingsVisible by remember(railState) {
                    derivedStateOf { railState.progress > 0f }
                }
                if (settingsVisible) {
                    RailHeaderSettingsButton(
                        railState = railState,
                        onClick = onSettingsClick,
                    )
                }
            }
        }
    }
}

/** 复刻 `GlassNavigationRail` 内部那份 `combinedInsets`，让叠在页头上的按钮落在与栏内相同的坐标系。 */
@Composable
private fun railComponentInsets(): WindowInsets = WindowInsets.systemBars
    .union(WindowInsets.captionBar)
    .union(WindowInsets.displayCutout)

// 下面几个数字对应 miuix GlassNavigationRail.kt 的**私有**常量（组件没把页头几何公开出来，只能照抄数值）：
/** `RailToggleBoxSize = GlassTopAppBarDefaults.ButtonSize`（44dp） */
private val RailHeaderButtonSize: Dp = GlassTopAppBarDefaults.ButtonSize

/** `RailItemHorizontalMargin`：面板内左右留白 */
private val RailHeaderSideMargin = 12.dp

/** `RailExpandedToggleTop`：展开态页头按钮相对**面板**的顶边 */
private val RailExpandedToggleTop = 12.dp

/** 收起态：药丸里第一个文字槽的位置（`ContentPaddingHorizontal + RailLeadingActionWidth`） */
private val RailHeaderCollapsedStart = GlassNavigationBarDefaults.ContentPaddingHorizontal +
    RailHeaderButtonSize + 4.dp

/** 设置齿轮的方框 = 28dp，与左栏列表行图标**同尺寸**（`RailSideIconSize = RailIconSize + 4dp`）。 */
private val RailHeaderIconSize: Dp = 28.dp

/**
 * 展开态页头右侧的设置入口。
 *
 * 横向位置贴面板右缘，纵向与折叠按钮同高（面板整体下沉 CollapsedTop，再叠加 RailExpandedToggleTop）。
 * 收起态起步于药丸第一个文字槽，随 `railState.progress` 微移并淡到 0；
 * 位移在**布局阶段**读 progress、透明度在**绘制阶段**读，morph 期间不重组。
 */
@Composable
private fun RailHeaderSettingsButton(
    railState: GlassNavigationRailState,
    onClick: () -> Unit,
) {
    val buttonSize = RailHeaderButtonSize
    val expandedX = GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth -
        RailHeaderSideMargin - buttonSize
    val expandedY = GlassNavigationRailDefaults.CollapsedTop + RailExpandedToggleTop
    Box(
        modifier = Modifier
            .offset {
                val p = railState.progress
                IntOffset(
                    lerp(RailHeaderCollapsedStart, expandedX, p).roundToPx(),
                    lerp(0.dp, expandedY, p).roundToPx(),
                )
            }
            .graphicsLayer { alpha = railState.progress }
    ) {
        GlassIconButton(
            onClick = onClick,
            inheritTopBarMaterial = false,
            size = buttonSize,
            surfaceAlpha = 0f,
            shadow = null,
        ) {
            Icon(
                imageVector = MgaideIcons.SettingsOutline,
                contentDescription = tr("设置", ja = "設定", en = "Settings", hk = "設定"),
                modifier = Modifier.size(RailHeaderIconSize),
                tint = MiuixTheme.colorScheme.onSurface,
            )
        }
    }
}
