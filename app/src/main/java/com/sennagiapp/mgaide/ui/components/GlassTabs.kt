package com.sennagiapp.mgaide.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRow
import top.yukonga.miuix.kmp.glass.GlassSegmentedTabRowDefaults
import top.yukonga.miuix.kmp.glass.GlassTabRow
import top.yukonga.miuix.kmp.glass.GlassTabRowDefaults
import top.yukonga.miuix.kmp.glass.glass
import top.yukonga.miuix.kmp.glass.glassShadow
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShadow
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.drawGlassShadow
import top.yukonga.miuix.kmp.material.withUnderlayBlur
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.theme.LocalAdvancedMaterialEnabled

/**
 * miuix 0.9.5 玻璃 tab 的统一入口（2026-11-23 用户要求「从工具页进去的所有子页面里面的
 * 顶部 tab，不管是有轨道的还是无轨道的，都帮我换成 miuix 的新 glass 的 tab」）。
 *
 * 对应关系（用户确认）：
 *   - 无轨道 → [GlassTabRow]：每个 tab 是一颗独立玻璃胶囊，彼此不相连；
 *   - 有轨道 → [GlassSegmentedTabRow]：所有 tab 合并进一条玻璃轨道，内部滑块滑动。
 *
 * ── 为什么不直接在调用点写 miuix 组件 ──
 * ① 两个组件的 backdrop 参数类型不同：GlassTabRow 收 `Backdrop?`，
 *    GlassSegmentedTabRow 收非空 `Backdrop`。统一成"可空入参 + 内部兜底"，
 *    调用方（尤其是卡片内部没有采样背板的页面）就不用各写一遍判空。
 * ② `surfaceAlpha` 是玻璃强度的真正开关（0 = 完全静止态、1 = 全强度）。
 *    这里统一按 [LocalAdvancedMaterialEnabled] 决定，避免各页口径不一。
 * ③ 未来要调 tab 高度/间距/配色，只改这一处。
 *
 * ── 关于 backdrop 的采样源（重要）──
 * 在 [top.yukonga.miuix.kmp.glass.GlassTopAppBar] 的 bottomContent 槽位里，
 * 组件内部会提供 LocalGlassTopAppBarContext，玻璃 tab 会**自动改用顶栏的 backdrop**，
 * 此时本函数传进来的 [backdrop] 会被忽略（miuix 内部 `topBarContext?.backdrop ?: backdrop`）。
 * 所以顶栏里的 tab 不需要额外接采样源；只有内容区/卡片里的 tab 才需要显式传本页 backdrop。
 *
 * @param tabs tab 文案，等分排列。
 * @param selectedIndex 当前选中项。
 * @param onSelect 点击回调。
 * @param backdrop 采样背板。顶栏槽位内可传 null（自动继承顶栏）；内容区建议传本页 backdrop。
 * @param modifier 外层修饰。
 * @param segmented true = 有轨道（GlassSegmentedTabRow），false = 无轨道（GlassTabRow）。
 * @param surfaceAlpha 玻璃强度覆盖值；null 时按 [LocalAdvancedMaterialEnabled] 自动决定。
 */
@Composable
fun MgGlassTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    segmented: Boolean = false,
    surfaceAlpha: Float? = null,
    // 2026-11-23 用户要求「选中的那个要是有主题强调色，而非黑色（这一点我们不跟 miuix）」。
    //
    // miuix 的 neutralColors() 选中项是强中性色（浅色主题 0xFF383838 近黑），
    // 那是给「页面内容本身已经有强调色」的场景用的。我们的口径相反：选中项直接用
    // 主题强调色 primary，配 onPrimary 文字。
    // 有轨道版不受影响 —— GlassSegmentedTabRowDefaults.indicatorColor() 默认就是 primary。
    accentSelected: Boolean = true,
    // 2026-11-23 用户要求「播放界面的评论页的顶栏和 tab 也可以改造」。
    //
    // 播放页（及其 pager 里的评论页）背景不是主题色板 —— 它跟着专辑封面取色，
    // 文字/控件统一用调用方算出的 accentColor。所以这里开一个口子：
    // 传了就用调用方的色，不传就继续走主题色板（其余所有页面都是后者）。
    accentColor: Color? = null,
    // 2026-11-25 用户要求「小米官方做法是用户不上滑时那些tab（带轨道和不带轨道的都是）
    // 不显示阴影，上滑才淡入显示阴影，我们的能改成这样吗」。
    //
    // 投影默认**不再由调用方操心**：不传（null）时组件自己读列表状态算 ——
    // 见下面的 resolvedShadow 与 LocalLazyListStateProbe。
    // 传了就用调用方给的（stickyGlassTabRow 会显式传一份算好的）。
    shadow: GlassShadow? = null,
    /**
     * 模糊材质的显隐（2026-11-27 用户口径）。
     *
     * 用户原话：「模糊材质轨道似乎只有在列表状态才生效，但反之列表状态的我是不需要的，
     * 我需要的是像群聊推荐这种上滑后顶栏吸附的时候才要模糊效果」。
     *
     * 也就是：**模糊不该常开**，只该在「tab 吸附到顶栏、下方有内容滚过去」时出现。
     * 静置时 tab 和列表是同一层，不该有磨砂层（否则看着像浮在内容上的一块玻璃板）。
     *
     * null = 不控制（保持原有行为，顶栏槽位内由 miuix 决定）；
     * true / false = 显式开关，调用方按滚动吸附状态传。
     */
    blurEnabled: Boolean? = null,
    /**
     * 是否允许继承页面背板 [LocalSecondaryPageBackdrop] 作为采样源。
     *
     * 只在 tab 位于**顶栏槽位**（Scaffold 的 topBar，与内容 Box 是兄弟）时传 true；
     * 列表内部的 tab 必须传 false —— 否则采到自己 → 无限递归闪退（8.6.315 事故）。
     */
    usePageBackdrop: Boolean = false,
    /**
     * 轨道底色 / 滑块底色 / 选中文字色（仅 `segmented = true` 生效，2026-12-02）。
     *
     * 默认（null）沿用组件自己的口径：滑块 = `background`、轨道 = miuix 默认。
     * 厦门页首页的「打卡 / 收藏」tab 用户要求**反过来**——轨道用背景色、滑块用卡片色，
     * 让选中块看起来像「轨道里嵌了一张卡片」。这种反色只该按页给，不能改默认值，
     * 否则全站十几个轨道 tab 一起翻色。
     */
    trackColor: Color? = null,
    indicatorColor: Color? = null,
    selectedContentColor: Color? = null,
    /**
     * 未选中项的文字色（仅 `segmented = true` 生效，2026-12-02）。
     *
     * 与 [selectedContentColor] 配套：反色场景下（轨道=背景、滑块=卡片）滑块可能与
     * 身后卡面同色，此时只剩文字层级能表达选中态 —— 选中给实色、未选中给弱化色，
     * 否则两项文字一模一样，看不出选了哪个。
     */
    contentColor: Color? = null,
) {
    if (tabs.isEmpty()) return

    // 无采样源时的兜底背板。
    //
    // 两类调用场景：
    // ① 顶栏 bottomContent 槽位内 —— miuix 会用顶栏的 backdrop 覆盖这里（本参数被忽略），
    //    所以兜底是什么都无所谓。
    // ② 列表项 / 卡片内部 —— 这里没有页面级 backdrop 可传（那些页面的 backdrop 是
    //    MgListPage 内部私有的，不对外暴露）。
    //
    // ⚠️ 关键：LayerBackdrop 的 drawBackdrop 里有两道 `?: return`
    // （coordinates == null 或 layerCoordinates == null 就直接返回，什么都不画）。
    // layerCoordinates 只在 Modifier.layerBackdrop 被挂到某个节点上时才会赋值。
    // 所以兜底背板**必须真的挂到一棵 Box 上**，否则玻璃采到空图层 →
    // 渲染成纯色块，看起来根本不是玻璃。
    // 这里把 tab 行包进一层 Box，用 layerBackdrop 挂载兜底背板；
    // 同时在背板里 drawRect(pageColor)，让它记录"页面底色"作为采样内容。
    val pageColor = MiuixTheme.colorScheme.surface
    val fallbackBackdrop = rememberLayerBackdrop(backgroundColor = pageColor)
    // ⚠️ 这里**不能**自动继承 LocalSecondaryPageBackdrop。
    //
    // 2026-11-23 试过让内容区 tab 自动取 MgListPage 透出的那块背板，结果是自采样：
    // 那块背板挂在 MgListPage 的内容 Box 上（MgSecondaryPage.kt:557），而 tab 本身就在
    // 同一个 Box 内部 → 背板录制的子树包含 tab 自己 → tab 采样「正在录制自己的那一层」
    // → libhwui 无限递归 → 闪退。这正是 8.6.315 已经踩过的坑。
    //
    // （GlassDropdownPreference 能用它，是因为下拉浮层挂在根 Scaffold 上、与内容 Box
    //  是**兄弟**关系，不在录制子树里。内联 tab 没有这个条件。）
    // 采样源优先级（2026-11-27 用户「是不是你压根没把它们放到对的位置去渲染下层级的模糊」）：
    //   ① 调用方显式传的 backdrop（最准，调用方知道自己在哪个槽位）
    //   ② 页面背板 LocalSecondaryPageBackdrop —— **仅在 usePageBackdrop = true 时**使用
    //   ③ 兜底背板（只画页面底色 → 采到纯色 → 看起来是实色）
    //
    // 为什么 ② 要开关而不是无脑继承：tab 若在「页面背板挂载的那个 Box 的子树内」
    //（例如 MgListPage 里 LazyColumn 的 stickyHeader），继承就会自采样 → libhwui
    // 无限递归 → 闪退（8.6.315 / 8.6.460 两次事故）。
    // 顶栏槽位（Scaffold 的 topBar）与内容 Box 是兄弟关系，那种位置才能安全继承。
    val pageBackdropForTab = if (usePageBackdrop) LocalSecondaryPageBackdrop.current else null
    val resolvedBackdrop: Backdrop = backdrop ?: pageBackdropForTab ?: fallbackBackdrop

    // 玻璃强度：只跟「高级材质」总开关走。
    // 不能用 `backdrop != null` 判断 —— 上面已经保证 resolvedBackdrop 恒非空，
    // 且卡片内兜底背板是页面底色，同样能出磨砂质感。
    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    val baseSurfaceAlpha = surfaceAlpha ?: if (advancedMaterial) 1f else 0f
    // blurEnabled 显式关闭时直接不给玻璃（0 alpha → 走非玻璃分支）
    val resolvedSurfaceAlpha = if (blurEnabled == false) 0f else baseSurfaceAlpha
    // 2026-11-25 用户要求「不上滑时那些 tab 不显示阴影，上滑才淡入」。
    // 2026-12-08 撤回全局自动判定（用户「悬浮歌词页的调色板的轨道 tab 怎么轨道边缘是虚化的」）：
    // 列表**内联**的 tab 跟着内容一起滚、永远同层，不该有投影，真正浮起来的只有吸顶那一档。
    //
    // 2026-12-14 用户「优化一下程序里所有比如群聊推荐页这种在顶部的轨道 tab，miuix 的在上滑后
    // 是有阴影出现的」：顶栏槽位（Miui TopAppBar 的 bottomContent）里的 tab 天然浮在
    // 滚动内容之上，应该跟着列表上滑淡入 miuix 阴影。槽位边界由模板用
    // LocalTabTopBarScrolled 标出来（null = 不在槽位），槽位内调用方没显式给 shadow 时按
    // 顶栏自己的 isContentScrolled 算一份；槽位外（列表内联 tab）仍恒无投影，不会重演 12-08 的误浮起。
    val slotScrolled: Boolean? = LocalTabTopBarScrolled.current
    val resolvedShadow: GlassShadow = when {
        shadow != null -> shadow
        slotScrolled != null -> rememberMiuiTabShadow(scrolled = slotScrolled)
        else -> noTabShadow
    }
    // 只有走兜底时才需要自己挂载背板（调用方传了真实 backdrop 说明它已经被挂好了）。
    // 注意 layerBackdrop 挂在**外层 Box** 上、tab 行是其子节点：
    // 这与 miuix 官方示例（内容盒挂 backdrop、玻璃组件作为兄弟/子节点采样）一致。
    // 分段（有轨道）tab 行本体。
    //
    // 抽成 lambda 是为了让「补玻璃 / 不补玻璃」两条分支复用同一份参数，
    // 避免参数漂移 —— 8.6.4xx 之前就是 trackColor 修了、材质没修，
    // 结果用户看到「轨道 tab 全都没有模糊材质」。
    val segmentedRow: @Composable () -> Unit = {
        // 2026-11-23 用户要求「选中的那个要是有主题强调色，而非黑色（这一点我们不跟 miuix）」。
        //
        // ⚠️ 这里必须显式传 indicatorColor / selectedContentColor。
        // miuix 的 GlassSegmentedTabRowDefaults.indicatorTint() 只在
        // `MiuixTheme.isDynamicColor == true`（系统动态取色开启）时才用 primary，
        // 否则浅色主题是 **Color.Black**（alpha 仅 0.06）、深色主题是 White。
        // 2026-11-27 用户口径「所有轨道 tab 的滑块配色应改为和背景色一致」：
        // 滑块统一用主题背景色（不掺强调色），与轨道玻璃底色同源，视觉上才是
        // 「一条玻璃轨道里浮着一块和页面底色一致的滑块」。
        // 播放页（accentColor 非空）仍跟封面取色 —— 那里没有主题色板可依。
        //
        // 2026-12-19 用户「miuix主题下的轨道配色没做好，滑块和轨道色的一样了。
        // 毛怪、黑白、壁纸取色都没这问题」。根因（反编译 rc06 字节码确认）：
        // miuix 的 restingTrackColor() = background.copy(alpha = 0.5f)，即**轨道就是
        // 背景色的半透明版**；而我们把滑块强制成了**不透明** background。
        // 其他主题走 miuixColorsFromMaterial() 映射，background 与页面底色有色差，
        // 轨道（半透明 background）叠在页面上能显出灰度、滑块（实色 background）才看得见；
        // miuix 主题用 miuix 原生色板，background 就是纯白页面底色本身 →
        // 轨道 = 白 @50% 叠白页 ≈ 白，滑块 = 白 → 两者视觉同色，滑块隐形。
        // miuix 自己的 indicatorColor() 是 background @ IndicatorAlpha(0.06) 叠在轨道上，
        // 即「比轨道略深 6%」—— 那才是它在同色系里区分滑块的方式。
        // 修法：miuix 主题下滑块回到 miuix 原生口径（略深 6%），其他主题维持实色 background 不动。
        val isMiuixTheme = com.sennagiapp.mgaide.ui.theme.rememberThemeStyleState().value ==
            com.sennagiapp.mgaide.ui.theme.AppThemeStyle.Miuix
        val indicator = when {
            accentColor != null -> accentColor.copy(alpha = 0.28f)
            indicatorColor != null -> indicatorColor
            isMiuixTheme -> GlassSegmentedTabRowDefaults.indicatorColor()
            else -> MiuixTheme.colorScheme.background
        }
        // 文字对比度跟着滑块走：滑块是背景色，就用 onBackground
        val selectedContent = when {
            accentColor != null -> accentColor
            selectedContentColor != null -> selectedContentColor
            else -> MiuixTheme.colorScheme.onBackground
        }
        val plainContent = accentColor?.copy(alpha = 0.70f)
            ?: contentColor
            ?: MiuixTheme.colorScheme.onSurface
        // 2026-11-27 用户口径「把这个轨道 tab 换回 MIUIX 0.9.5 最新版的标准样式，
        // 先不弄我们的材质了，直接回到它原本的样子」：
        //
        // 只保留「主题相关的两处覆盖」（滑块色 / 文字色，那是产品口径要的），
        // 其余全部用 miuix 原生默认值 —— trackColor / surfaceAlpha / material /
        // height / stroke / shadow 一概不传，交给 miuix 自己决定。
        // 2026-12-05 用户「那些在列表上滑后会固定在上方的轨道tab，上滑后要出现阴影呀，
        // 我们的全都没有，miuix 官方是有做的，对照着改改」：
        //
        // 阴影消失的根因在 miuix 内部：GlassSegmentedTabRow 的投影用
        // `alpha * rampState`（rampState = surfaceAlpha）做透明度乘子（GlassTabRow.kt:923），
        // 而 2026-11-29「换回标准样式」后我们把 surfaceAlpha 固定为 0（轨道走实底色），
        // ramp 恒 0 → 内部投影一个像素都画不出来，外面传什么 shadow 都没用。
        //
        // 对照官方口径（surfaceAlpha=1 时投影随调用方给的 shadow 淡入），
        // 这里把阴影搬到组件**外面**自绘：外层 matchParentSize 兄弟节点挂公开的
        // [glassShadow]（与内部同一实现、同一 trackShape），组件本体传 shadow = null。
        // resolvedShadow 的淡入淡出（rememberMiuiTabShadow 按「是否已上滑」动画）原样生效。
        val trackShape = GlassSegmentedTabRowDefaults.shape(GlassSegmentedTabRowDefaults.Height)
        // 注：GlassSegmentedTabRow 的轨道自带 `.clip(trackShape).drawBehind { drawRect(trackColor) }`，
        // 只要调用方**不改变它的布局尺寸**（不塞进改变高度的容器），轨道就是完整胶囊。
        // 2026-12-19 曾为「厦门页内嵌 tab 直角」多次在外层加 clip 补救，均无效（外层比轨道高、
        // 50% 圆角裁不到轨道本体）；最终按用户口径把厦门页 tab **外置**（与专辑详情页同款），
        // 从源头避免尺寸被改变，此处不再做任何裁切，保持 miuix 原样。
        Box(modifier = Modifier.fillMaxWidth()) {
            // 新挂一块同尺寸的透明画布，把 miuix 的玻璃投影画在 LazyRow 之外。
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .tabShadowCanvas(trackShape, resolvedShadow),
            )
            GlassSegmentedTabRow(
                tabs = tabs,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                backdrop = resolvedBackdrop,
                modifier = modifier,
                indicatorColor = indicator,
                selectedContentColor = selectedContent,
                contentColor = plainContent,
                // 内部投影在 surfaceAlpha=0 下永远不可见，阴影由上面的兄弟层负责。
                shadow = null,
                // 2026-11-29 用户「优化全局的轨道 tab，我发现它现在还带着模糊材质」：
                // surfaceAlpha 是材质进度，0 = 不给玻璃、直接画 trackColor 实底
                // （miuix 文档：zero material progress → track fill = trackColor，点击不受影响）。
                surfaceAlpha = 0f,
                // 调用方显式指定轨道底色时才覆盖（null 沿用 miuix 默认）。
                trackColor = trackColor ?: GlassSegmentedTabRowDefaults.restingTrackColor(),
            )
        }
    }

    // 内容层。
    // 2026-11-27 用户口径「把这个轨道 tab 换回 MIUIX 0.9.5 最新版的标准样式，
    // 先不弄我们的材质了，直接回到它原本的样子」：
    // 有轨道版直接调用 miuix 原生 GlassSegmentedTabRow，不套任何外层材质
    //（之前试过 glassPanel / textureBlur / actionBarMask，全部去掉）。
    val contentLayer: @Composable () -> Unit = {
        if (segmented) {
            segmentedRow()
        } else {
            // 无轨道版（独立胶囊）。
            //
            // 2026-11-25 用户要求「不上滑不显示阴影，上滑才淡入」：shadow 传 null 时
            // miuix 用默认投影，传 0 alpha 的 shadow 则该颗胶囊完全无影。
            GlassTabRow(
                tabs = tabs,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                backdrop = resolvedBackdrop,
                modifier = modifier,
                surfaceAlpha = resolvedSurfaceAlpha,
                height = GlassTabRowDefaults.Height,
                shadow = resolvedShadow,
                // 用户口径：选中项用主题强调色，不跟 miuix 的中性黑。
                colors = if (accentSelected) {
                    GlassTabRowDefaults.primaryColors()
                } else {
                    GlassTabRowDefaults.neutralColors()
                },
                // 2026-11-27 用户口径「厦门页的 tab 有模糊效果，能不能把这个效果发放给其它 tab」：
                // 与厦门页同一句 —— 玻璃材质叠一层顶栏压色（actionBarMask），
                // 才有白色磨砂质感；只有 puredThinGlass 一层时看着就是实色。
                material = GlassTabRowDefaults.material().withUnderlayBlur(
                    GlassMaterials.actionBarMask(
                        MiuixTheme.colorScheme.background.luminance() < 0.5f,
                    ),
                ),
            )
        }
    }

    if (backdrop != null) {
        contentLayer()
    } else {
        // 兜底：给 tab 行配一块「只含页面底色、不含 tab 自身」的采样层。
        //
        // ⚠️ 这里必须是**兄弟**节点，不能把 row() 放进挂 layerBackdrop 的 Box 内部。
        // layerBackdrop 录的是它自己那棵子树；若 tab 行在里面，tab 的玻璃就会采样到
        // 「正在绘制自己的那一层」→ 自引用采样 → libhwui 无限递归 → 闪退。
        // （8.6.315 就是写成嵌套，导致厦门等一批页面进去直接崩。）
        //
        // miuix 官方示例也点了这个前提（GlassPage.kt）：
        //   "List tabs sample the wallpaper to avoid sampling their own recording layer."
        // 即：列表里的 tab 要采「身后那张壁纸/底色」，而不是采包含自己的内容层。
        //
        // 用 matchParentSize 的兄弟层：它只画 pageColor（drawContent 无内容），
        // 尺寸跟 tab 行一致，坐标也对得上，玻璃就有一块稳定的底色可采样。
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .layerBackdrop(fallbackBackdrop),
            )
            contentLayer()
        }
    }
}

/**
 * 可横向滚动的玻璃 tab 行（无轨道）。
 *
 * miuix 的 [GlassTabRow] 内部用 `weight(1f)` 等分，**不支持横向滚动**，且没有
 * scrollable 变体。tab 数量多时（例如相册页 = "主页" + 7 个壁纸分类 = 8 项），
 * 等分会把每颗胶囊挤到只剩几个字宽。
 *
 * 这里用 LazyRow 承载，每颗胶囊按内容自适应宽度，超出屏幕可横向滚动 ——
 * 与原 `ToolTopTextTabs`（LazyRow + 20dp 内容边距 + 8dp 间距）的手感一致。
 *
 * 实现上复用 [GlassTabRow] 的单颗胶囊观感：因为 miuix 没有暴露"单颗玻璃 tab"的公开
 * 组件，这里按 GlassTabRow 的同一套材质参数（neutralColors + puredThinGlass + Float 投影）
 * 自行排布，保证与等分版看起来是同一族。
 *
 * @param backdrop 采样背板。顶栏槽位内会由 miuix 内部改采顶栏背板，故此处传 null 亦可。
 */
@Composable
fun MgGlassScrollableTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp),
    /**
     * 纯图标 tab（2026-12-02）。
     *
     * 与 [tabs] 等长、下标对应；某一项非 null 时该 tab 只画图标、不画文字，
     * 宽度按「图标 + 左右内边距」定宽（比文字胶囊窄）。null / 空列表 = 全部走文字。
     *
     * 用途是厦门页顶栏的「主页」：它以前是行首单独一颗 36dp 正圆，
     * 和右侧那条玻璃胶囊不是同一套控件、也没有同样的按压反馈与材质。
     * 改成行内一项之后就是同一条 LazyRow 里的同一颗玻璃胶囊，
     * 选中/按压/震动全部由本组件统一处理，不再各写一套。
     */
    iconTabs: List<ImageVector?> = emptyList(),
    /** 同 [MgGlassTabRow.usePageBackdrop]：仅在顶栏槽位时传 true。 */
    usePageBackdrop: Boolean = false,
) {
    if (tabs.isEmpty()) return

    // 兜底背板：必须**既画内容、又被挂载**，两个条件缺一不可。
    //
    // ⚠️ 原先是 `rememberLayerBackdrop { }`（空 lambda）且从未挂到任何节点上：
    //   - 空 lambda → 图层里什么都没录，玻璃采到全透明；
    //   - 未挂载 → LayerBackdrop.layerCoordinates 永远是 null，
    //     drawBackdrop 第一道 `?: return` 直接返回，一个像素都不画。
    // 结果就是 tab 渲染成纯色块（而不是玻璃），且完全看不出报错。
    //
    // 现在：drawRect(pageColor) 铺页面底色 + drawContent()，并由下面的 Box 挂载。
    val pageColor = MiuixTheme.colorScheme.surface
    val fallbackBackdrop = rememberLayerBackdrop(backgroundColor = pageColor)
    // ⚠️ 这里**不能**自动继承 LocalSecondaryPageBackdrop。
    //
    // 2026-11-23 试过让内容区 tab 自动取 MgListPage 透出的那块背板，结果是自采样：
    // 那块背板挂在 MgListPage 的内容 Box 上（MgSecondaryPage.kt:557），而 tab 本身就在
    // 同一个 Box 内部 → 背板录制的子树包含 tab 自己 → tab 采样「正在录制自己的那一层」
    // → libhwui 无限递归 → 闪退。这正是 8.6.315 已经踩过的坑。
    //
    // （GlassDropdownPreference 能用它，是因为下拉浮层挂在根 Scaffold 上、与内容 Box
    //  是**兄弟**关系，不在录制子树里。内联 tab 没有这个条件。）
    // 采样源：显式传入 > 页面背板（仅 usePageBackdrop 时）> 兜底（纯色）
    val pageBackdropForTab = if (usePageBackdrop) LocalSecondaryPageBackdrop.current else null
    val resolvedBackdrop: Backdrop = backdrop ?: pageBackdropForTab ?: fallbackBackdrop
    val advancedMaterial = LocalAdvancedMaterialEnabled.current
    // 顶栏槽位内顶栏会接管采样，这里只要有"可用的"背板就按全强度渲染。
    val surfaceAlpha = if (advancedMaterial) 1f else 0f
    val isDark = MiuixTheme.colorScheme.background.luminance() < 0.5f
    // 2026-11-23 用户要求「选中的那个要是有主题强调色，而非黑色（这一点我们不跟 miuix）」。
    // 滚动版也改用 primaryColors()：选中胶囊是主题强调色 + onPrimary 文字。
    val colors = GlassTabRowDefaults.primaryColors()
    val height = GlassTabRowDefaults.Height
    val shape = GlassTabRowDefaults.shape(height)
    // ⚠️ 必须叠上顶栏的 actionBar 压色材质。
    //
    // 2026-11-23 用户反馈「未选中项我没看到模糊效果，现在是实色的」：
    // 官方 GlassTabRow 在顶栏槽位里会读 LocalGlassTopAppBarContext，把
    // `topBarContext.underlayMaterial` 通过 withUnderlayBlur 并进 tab 材质
    //（GlassTabRow.kt:317-318）。那层压色是「顶栏遮罩」，正是玻璃在顶栏里显出
    // 白色磨砂质感的来源。
    // 我们自写的滚动版读不到那个 internal Context，只有 puredThinGlass 一层，
    // 折射极淡 → 看起来就是一坨不透明实色。
    // 这里用公开的 GlassMaterials.actionBarMask(isDark)（与官方 internal 的
    // actionBarUnderlayMaterial() 同一个材质）手动补上。
    val material = GlassTabRowDefaults.material().withUnderlayBlur(
        GlassMaterials.actionBarMask(isDark),
    )
    val stroke = GlassTabRowDefaults.stroke()

    // 2026-12-14：顶栏槽位内的滚动 tab 也要「上滑淡入 miuix 阴影」（同 MgGlassTabRow 口径）。
    // 列表内嵌的滚动 tab 仍无投影。逐颗胶囊自绘投影（与底部 Glass 层同源，见下方 itemsIndexed）。
    val slotScrolled: Boolean? = LocalTabTopBarScrolled.current
    val resolvedScrollShadow: GlassShadow = if (slotScrolled != null) {
        rememberMiuiTabShadow(scrolled = slotScrolled)
    } else {
        noTabShadow
    }
    // glassShadow 需要 miuix 的 GlassShape（不是 Compose Shape）。取轨道同款 pill 形，
    // 与每颗胶囊的高度一致 —— 圆头半径 = 高/2，圆形图标胶囊与文字胶囊都用它。
    val capsuleGlassShape = GlassSegmentedTabRowDefaults.shape(height)
    // 逐颗阴影的位置来源（2026-12-19，见下方 shadowCanvas 说明）：画布原点 + 每颗胶囊相对画布的矩形。
    val canvasOrigin = remember { mutableStateOf<Offset?>(null) }
    val capsuleRects = remember(tabs.size) { mutableStateListOf<Rect?>().apply { repeat(tabs.size) { add(null) } } }

    val row: @Composable () -> Unit = {
        // 2026-12-15：顶栏槽位里的滚动 tab，阴影改由外层更高画布统一画（见下面 shadowCanvas），
        // 这里只负责 tab 胶囊本体；内容区 / 列表内嵌的滚动 tab 本来就没有投影。
        LazyRow(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(GlassTabRowDefaults.TabGap),
            contentPadding = contentPadding,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            itemsIndexed(tabs) { index, label ->
                val selected = index == selectedIndex
                // 图标 tab（如厦门页「主页」）：只画图标、宽度按图标定，不带文字。
                val tabIcon = iconTabs.getOrNull(index)
                // 未选中：材质浮起前用 restingContainerColor 铺底（不透明灰），
                // 浮起后交给玻璃（containerColor = Transparent）。
                // 选中：始终用 selectedContainerColor（浅色主题 0xFF383838 深灰）。
                val containerColor by animateColorAsState(
                    targetValue = if (selected) {
                        colors.selectedContainerColor
                    } else {
                        colors.restingContainerColor
                    },
                    animationSpec = tween(200),
                    label = "glassScrollTabContainer",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) colors.selectedContentColor else colors.contentColor,
                    animationSpec = tween(200),
                    label = "glassScrollTabContent",
                )
                Box(
                    modifier = Modifier
                        .height(height)
                        // 图标 tab 用正圆（图标 + 左右同值内边距 → 视觉上就是个圆胶囊），
                        // 与「我的」页那颗 home 正圆同一观感；文字 tab 仍按内容定宽。
                        .then(
                            if (tabIcon != null) Modifier.width(height) else Modifier
                        )
                        // 2026-12-15：「顶部滑动 tab 阴影被切割」修复 —— 原来用
                        // `.glassShadow(capsuleGlassShape, resolvedScrollShadow)` 逐颗自绘，
                        // 但 miuix 的 drawGlassShadow 会把阴影向外扩 radius（Float 档 24dp），
                        // 而 LazyRow 自己只按胶囊高度测量、父层也只给这一条高度，
                        // 溢出的阴影被裁掉 → 视觉上「一条横线被切平」。改由外层 [tabShadowCanvas]
                        // 统一在一块更高的大画布上画阴影，LazyRow 不再参与阴影绘制。
                        // 下面这颗胶囊保持原样，只是去掉玻璃投影修饰符。
                        .clip(if (tabIcon != null) CircleShape else shape)
                        // 逐颗阴影的位置来源（见 shadowCanvas）：上报本颗相对画布原点的矩形。
                        .onGloballyPositioned { coords ->
                            val o = canvasOrigin.value ?: return@onGloballyPositioned
                            val p = coords.positionInRoot()
                            val l = p.x - o.x
                            val t = p.y - o.y
                            val rect = Rect(l, t, l + coords.size.width.toFloat(), t + coords.size.height.toFloat())
                            if (index < capsuleRects.size && capsuleRects[index] != rect) capsuleRects[index] = rect
                        }
                        .selectable(
                            selected = selected,
                            onClick = { onSelect(index) },
                            role = Role.Tab,
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    // ⚠️ 层级必须照 miuix 官方 GlassTabRow 排（GlassTabRow.kt:419-441）：
                    //     ① 玻璃层（matchParentSize）
                    //     ② 底色层（matchParentSize，画在玻璃**之上**）
                    //     ③ 文字
                    //
                    // 2026-11-23 用户反馈「点击选中的那个颜色不是有规范的吗，怎么变白了」：
                    // 上一版把底色放在玻璃**下面**（`.drawBehind{}.glass(...)`），
                    // 于是半透明白玻璃盖住深灰选中底色 → 冲成一片白、白字看不清。
                    // 官方是反过来：玻璃只负责未选中项的磨砂质感，选中项用不透明
                    // selectedContainerColor 直接压在上面。
                    if (surfaceAlpha > 0f) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .glass(
                                    backdrop = resolvedBackdrop,
                                    shape = shape,
                                    style = GlassDefaults.style(isDark),
                                    material = material,
                                    stroke = stroke,
                                    enabled = true,
                                    shading = false,
                                ),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            // 选中项用不透明深色；未选中项在材质浮起后透明（露出玻璃），
                            // 未浮起时用 restingContainerColor 兜底。
                            .drawBehind {
                                if (selected) {
                                    drawRect(containerColor)
                                } else if (surfaceAlpha <= 0f) {
                                    drawRect(containerColor)
                                }
                            },
                    )
                    if (tabIcon != null) {
                        // 图标 tab：图标居中、无文字内边距（正圆靠外层的 width = height 撑出）。
                        Icon(
                            imageVector = tabIcon,
                            contentDescription = label,
                            tint = contentColor,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Text(
                            text = label,
                            color = contentColor,
                            fontSize = MiuixTheme.textStyles.body2.fontSize,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            // 内边距加在文字上（不是外层 Box）：滚动版每颗胶囊按内容定宽，
                            // padding 落在文字侧才能让「胶囊宽度 = 文字宽 + 左右内边距」。
                            modifier = Modifier.padding(
                                horizontal = GlassTabRowDefaults.TabPaddingHorizontal,
                                vertical = GlassTabRowDefaults.TabPaddingVertical,
                            ),
                        )
                    }
                }
            }
        }
    }

    // 顶栏槽位里挂滚动阴影：内容区 / 列表内嵌的滚动 tab 恒无投影。
    //
    // 2026-12-19 用户「我们的 tab 的阴影有问题，（miuix demo）这种才是正常的，要具体到控件上
    // 且阴影没那么大。你看看 miuix 的控件本身的规范，这个似乎被我们改坏了才这样」：
    // 12-15 为修「阴影被切平」把逐颗 glassShadow 挪到了外层画布，但画布用的是**一个**
    // capsuleGlassShape 铺满整行 —— 等于给「横贯全宽的一条大胶囊」画 Float 档 24dp 投影，
    // 整条 tab 上下左右一圈灰，与 miuix 原生 GlassTabRow「每颗胶囊各自贴身小投影」完全不同。
    // 现在画布保留（仍解决裁切），但按**每颗胶囊的实际矩形**逐颗画：
    // 每颗胶囊 onGloballyPositioned 上报相对画布原点的矩形（canvasOrigin / capsuleRects
    // 声明在上方 capsuleGlassShape 旁，因为 row() 的 lambda 在此之前就要引用它们），
    // 画布 inset 过去再画同款投影。
    val shadowCanvas: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { canvasOrigin.value = it.positionInRoot() },
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    // 逐颗画：与 miuix 原生 GlassTabRow 每颗胶囊各自挂 glassShadow 同口径。
                    .drawBehind {
                        val shadow = resolvedScrollShadow
                        if (shadow.radius > 0f && shadow.color.alpha > 0f) {
                            capsuleRects.forEach { r ->
                                if (r != null && r.width > 0f && r.height > 0f) {
                                    // inset 出一个「正好等于这颗胶囊」的局部 DrawScope：
                                    // drawGlassShadow 按 scope.size 算形状 SDF，scope 尺寸 = 胶囊尺寸
                                    // 时画出来的投影才与 miuix 原生 glassShadow 挂在胶囊节点上一致；
                                    // 原点也随之落在胶囊左上角，不用再 translate。
                                    inset(
                                        left = r.left,
                                        top = r.top,
                                        right = (size.width - r.right).coerceAtLeast(0f),
                                        bottom = (size.height - r.bottom).coerceAtLeast(0f),
                                    ) {
                                        drawGlassShadow(capsuleGlassShape, shadow, 1f)
                                    }
                                }
                            }
                        }
                    },
            )
            row()
        }
    }

    if (slotScrolled != null) {
        shadowCanvas()
    } else if (backdrop != null) {
        row()
    } else {
        // 兜底：采样层必须是 tab 行的**兄弟**节点。
        // 若把 row() 放进挂 layerBackdrop 的 Box 内部，tab 的玻璃会采样到
        // 「正在绘制自己的那一层」→ 自引用 → libhwui 无限递归 → 闪退。
        // （同 MgGlassTabRow，详见那里的注释。）
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .layerBackdrop(fallbackBackdrop),
            )
            row()
        }
    }
}

/**
 * 玻璃 tab 的推荐高度（无轨道）。
 *
 * 原 `MgaideTabRow` 用 `TabRowDefaults.TabRowWithContourHeight`（含 5dp contour 留白），
 * 视觉上比 miuix 玻璃 tab 高。这里暴露常量，方便调用点在需要对齐旧间距时引用，
 * 而不是各自写魔法数字。
 */
val GlassTabHeight: Dp = GlassTabRowDefaults.Height

/**
 * 玻璃 tab 的推荐高度（有轨道，含轨道内边距）。
 */
val GlassSegmentedTabHeight: Dp = GlassSegmentedTabRowDefaults.Height

/**
 * 玻璃 tab 的默认行内边距，与顶栏 `GlassTopAppBarDefaults.HorizontalPadding` 对齐。
 */
val GlassTabHorizontalPadding: Dp = GlassTabRowDefaults.TabPaddingHorizontal

/**
 * 玻璃 tab 的**页面级**水平外边距。
 *
 * 2026-11-23 用户要求「轨道 tab 的宽度要改成符合 miuix 规范的，而不要像之前那种对齐列表
 * 左右边距」。
 *
 * 之前各页面写的是 `Modifier.padding(horizontal = 20.dp)`，想跟列表卡片的左右边距对齐；
 * 但列表卡片那 20dp 是**卡片自己的**外边距，玻璃轨道再叠 20dp 就变成左右各 40dp，
 * 轨道明显比列表窄一圈，看着"缩进去了"。
 *
 * miuix 官方示例里轨道是贴着内容区正常边距的（GlassPage.kt 直接放在 Column 里，
 * 由外层给 16dp）。这里统一取 16dp：比卡片 20dp 略宽一点，视觉上轨道与卡片**左边缘对齐**
 * 而不内缩（因为卡片自身还有圆角与阴影的视觉留白）。
 */
/**
 * 页面内玻璃 tab 的左右边距。
 *
 * 2026-11-27 用户口径「它的宽度，你看一下 MIUIX 是怎么做的，因为我看到我们这个比
 * 他们的窄了一点点」：
 * miuix 顶栏 `GlassTopAppBarDefaults.HorizontalPadding` 是 **12dp**（反编译确认），
 * 我们这里写 16dp —— 每边多缩进 4dp，整条轨道就比官方窄 8dp。
 * 改成与官方一致，宽度才对得上。
 */
val GlassTabPageHorizontalPadding: Dp = 12.dp

/**
 * 顶栏槽位里 tab 行与返回按钮**左边缘对齐**用的边距。
 *
 * 2026-11-27 用户口径「在 Demo 里，我能看到至少左边距是和子页面左上返回按钮是对齐的」。
 *
 * miuix 源码（GlassTopAppBar.kt）里：
 *   navigationIconPadding = GlassTopAppBarDefaults.HorizontalPadding   // 返回按钮 12dp
 *   bottomContent = { Box(...) { bottomContent() } }                   // tab **不加** padding
 * 官方注释也写明 HorizontalPadding 是 "Start/end inset of the glass controls,
 * aligned with the page's cards and tabs" —— 即 tab 自己补同一个值才能对齐。
 *
 * 所以这里直接引用顶栏常量，不再写死数字：以后 miuix 调这个值，我们自动跟上。
 */
val GlassTabTopBarHorizontalPadding: Dp
    get() = top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults.HorizontalPadding

/**
 * 把玻璃 tab 行注册成 LazyColumn 的**吸附表头**。
 *
 * 2026-11-23 用户要求「一些紧跟在标题下的轨道 tab 比如美化页的，要改成群聊推荐页那种
 * 吸附在顶部的特性，不要跟随划走」。
 *
 * 群聊推荐页（GroupRecActivity）的做法是把 tab 放进 `GlassTopAppBar` 的 `bottomContent`
 * 槽位 —— 那是顶栏的一部分，天然不随列表滚动。但美化页 / 小镇状态页 / 厦门打卡收藏这类
 * 页面，tab 是列表的**第一项**，属于内容，会跟着划走。
 *
 * 这里用 LazyColumn 的 `stickyHeader` 把它们钉住：效果等同「吸在顶栏下方」，
 * 又不用把这些页面整体改成顶栏槽位结构（改动面小、也不影响它们各自的滚动联动）。
 *
 * 用法（在 LazyColumn 的 scope 里）：
 * ```
 * stickyGlassTabRow(tabs, selectedIndex, onSelect, segmented = true)
 * ```
 *
 * ⚠️ 吸附期间 tab 会盖在列表内容上方，所以这里补一层页面底色：
 * 不补的话下面滚过去的内容会从玻璃缝隙里透出来，看着很脏。
 */
@OptIn(ExperimentalFoundationApi::class)
fun LazyListScope.stickyGlassTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: Backdrop? = null,
    segmented: Boolean = false,
    modifier: Modifier = Modifier,
    // 2026-11-25 用户要求「小米官方做法是用户不上滑时那些tab（带轨道和不带轨道的都是）
    // 不显示阴影，上滑才淡入显示阴影，我们的能改成这样吗」。
    //
    // 调用方把自己的 LazyListState 传进来（页面本来就有），这里据此算「是否已上滑」，
    // 投影随之淡入/淡出。不传则恒无投影（最保守，不会出现「静置也有影子」）。
    listState: androidx.compose.foundation.lazy.LazyListState? = null,
    /**
     * 顶栏折叠进度（0 = 大标题完全展开，1 = 完全收拢、tab 已吸顶）。
     *
     * 2026-11-27 用户口径：模糊只应在「吸顶 + 顶栏折叠收拢之后」出现，
     * 列表里跟着滚动的 tab 一律不要模糊。传 null 时退回「列表是否已上滑」的旧判定。
     */
    collapseProgress: Float? = null,
    contentPadding: PaddingValues = PaddingValues(
        start = GlassTabPageHorizontalPadding,
        end = GlassTabPageHorizontalPadding,
    ),
) {
    stickyHeader(key = "sticky_glass_tabs") {
        // 列表状态优先用调用方显式传的，没传就读 MgListPage 在根部 provide 的那一份
        // （见 LocalLazyListStateProbe）；都没有则恒无投影（最保守）。
        val effectiveState = listState ?: LocalLazyListStateProbe.current
        // 「已上滑」= 第一项离开顶部。8px 阈值避开 overscroll 回弹那一帧。
        val scrolled = effectiveState?.let { state ->
            remember(state) {
                androidx.compose.runtime.derivedStateOf {
                    state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 8
                }
            }.value
        } ?: false
        val tabShadow = rememberMiuiTabShadow(scrolled = scrolled)
        // 2026-11-27 用户口径（修正上一版）：
        // 「列表里的无论如何都不要触发模糊，只有吸顶的被折叠上去之后才要模糊」。
        //
        // 上一版按「列表已上滑」开模糊 —— 那是错的：列表里跟着内容一起滚的 tab
        // 本来就和内容同层，不需要磨砂；只有它被**吸顶、且顶栏折叠收拢之后**
        //（tab 真正浮在滚动内容之上）才该有磨砂。
        //
        // 判定用顶栏折叠进度：接近 1 = 大标题已经收完、tab 已吸附到位。
        // 优先用调用方显式传的，其次读 MgListPage 透出的折叠进度，
        // 都没有才退回 scrolled（老行为，仅作兜底）。
        val probedCollapse = LocalTopBarCollapseProgress.current?.value
        val stickProgress = collapseProgress ?: probedCollapse ?: if (scrolled) 1f else 0f
        // 折叠收拢到 70% 之后才开始淡入，避免与折叠动画抢视觉
        val tabBlurAlpha by androidx.compose.animation.core.animateFloatAsState(
            targetValue = if (stickProgress >= 0.7f) 1f else 0f,
            animationSpec = androidx.compose.animation.core.tween(durationMillis = 220),
            label = "stickyTabBlur",
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (tabBlurAlpha > 0.01f) {
                        // 磨砂期间底面用半透明，让下面滚过的内容透上来被模糊
                        MiuixTheme.colorScheme.surface.copy(alpha = 1f - 0.45f * tabBlurAlpha)
                    } else {
                        MiuixTheme.colorScheme.surface
                    }
                )
                .padding(vertical = 6.dp),
        ) {
            MgGlassTabRow(
                tabs = tabs,
                selectedIndex = selectedIndex,
                onSelect = onSelect,
                // ⚠️ 必须显式传背板，否则玻璃采到纯色兜底背板 → 看着是实色（厦门页的教训：
                // 「未选中项我没看到模糊效果，现在是实色的」就是没传 backdrop 导致的）。
                // stickyHeader 在 Scaffold 的 content 槽里、页面 backdrop 挂在内容 Box 上，
                // 两者是兄弟节点 → 不自采样，可安全透传。
                backdrop = backdrop ?: LocalSecondaryPageBackdrop.current,
                segmented = segmented,
                blurEnabled = stickProgress >= 0.7f,
                modifier = modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                shadow = tabShadow,
            )
        }
    }
}


/**
 * 「完全无投影」的投影常量（所有分量归零）。
 *
 * miuix 的 `GlassShadow` 是纯数据类，投影由 `glassShadow()` 按各分量绘制；
 * 分量全零 = 不画任何东西，但**仍保持同一个对象**，所以调用方的组合树与参数
 * 与「有投影」时完全一致（不会因为传 null 而走 miuix 的默认投影分支）。
 */
private val noTabShadow = GlassShadows.Float.copy(
    color = Color.Transparent,
    offsetX = 0f,
    offsetY = 0f,
    radius = 0f,
    dispersion = 0f,
)

/**
 * 给外层兄弟画布挂「玻璃投影」：直接调 miuix 公开的 `drawGlassShadow` 在画布节点上自绘。
 *
 * 2026-12-16 用户「群聊推荐页顶部那种轨道 tab，用户上滑后阴影又没了」：
 * 上一版写成 `.layout{扩尺寸}.glassShadow(...)`，`layout` 把内容按 min=0 量成 0×0，
 * 而 `glassShadow` 是 layout 的内层节点 → 绘制尺寸恒为 0×0 → `drawGlassShadow`
 * 第一行 `size.width > 0` 判断直接 return → 阴影整个消失。
 * 改为 `drawBehind` 直接画：绘制尺寸 = 画布自身尺寸（与 tab 行等大），投影按 radius
 * 向外扩出的部分不受节点 bounds 限制（无 clip），外层兄弟画布又避开了 LazyRow 的裁剪。
 */
private fun Modifier.tabShadowCanvas(shape: GlassShape, shadow: GlassShadow): Modifier =
    this.drawBehind {
        if (shadow.radius > 0f && shadow.color.alpha > 0f) {
            drawGlassShadow(shape, shadow, 1f)
        }
    }

/**
 * 玻璃 tab 行的「滚动淡入投影」。
 *
 * 2026-11-25 用户要求「小米官方做法是用户不上滑时那些tab（带轨道和不带轨道的都是）
 * 不显示阴影，上滑才淡入显示阴影，我们的能改成这样吗」。
 *
 * 小米 HyperOS 的做法：tab 在列表顶部「静置」时和列表是同一层，没有投影；
 * 一旦内容被推上去（列表滚动了），tab 就变成「浮在上面的一层」，投影淡入。
 * 所以这里只看一个布尔量 —— 列表是否已经离开顶部。
 *
 * 用法：
 * ```
 * val listState = rememberLazyListState()
 * val shadow = rememberMiuiTabShadow(scrolled = listState.firstVisibleItemIndex > 0 ||
 *     listState.firstVisibleItemScrollOffset > 0)
 * MgGlassTabRow(..., shadow = shadow)
 * ```
 *
 * @param scrolled 列表是否已离开顶部（true 时投影淡入）。
 * @param shadowLevel 浮起后的投影强度，默认 [GlassShadows.Float]（与 miuix tab 同档）。
 * @return 当前应传给 tab 行的投影；未上滑时返回**全透明**的同一投影（不可见，不改变布局）。
 */
@Composable
fun rememberMiuiTabShadow(
    scrolled: Boolean,
    shadowLevel: GlassShadow = GlassShadows.Float,
): GlassShadow {
    // 820ms 太长会「跟不上手指」，240ms 与 HyperOS 的手感接近：
    // 上滑瞬间投影几乎立刻出现，回顶时干净利落地消失。
    val alpha by animateFloatAsState(
        targetValue = if (scrolled) 1f else 0f,
        animationSpec = tween(durationMillis = 240),
        label = "miuiTabShadowAlpha",
    )
    return remember(shadowLevel, alpha) {
        shadowLevel.copy(
            color = shadowLevel.color.copy(alpha = shadowLevel.color.alpha * alpha),
            offsetY = shadowLevel.offsetY * alpha,
            radius = shadowLevel.radius * alpha,
            dispersion = shadowLevel.dispersion * alpha,
        )
    }
}


/**
 * 当前列表的 [androidx.compose.foundation.lazy.LazyListState] 探针。
 *
 * 2026-11-25 用户要求「不上滑时那些tab不显示阴影，上滑才淡入显示阴影」：
 * 阴影要不要显示只看「列表有没有离开顶部」，而这需要列表状态。
 * 各页面自己的列表状态是私有的（[com.sennagiapp.mgaide.ui.components.MgListPage] 内部
 * remember 的），没法逐个传给 `stickyGlassTabRow`，所以由 MgListPage 在根部
 * provide 一次，`stickyGlassTabRow` 直接读。
 *
 * 用 `staticCompositionLocalOf`：它只在「provided 的对象本身换了」时让读取方重组，
 * 而滚动过程中对象恒等、只有它的内部字段在变，所以读取方（这里是
 * `derivedStateOf` 包着的表达式）拿到的是廉价的值变化通知，不会整页重组。
 */
internal val LocalLazyListStateProbe =
    androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.foundation.lazy.LazyListState?> { null }

/**
 * 顶栏折叠进度（0 = 大标题完全展开，1 = 完全收拢）。
 *
 * 2026-11-27 用户口径：「列表里的无论如何都不要触发模糊，只有吸顶的被折叠上去之后才要模糊」。
 * 折叠进度只有顶栏知道（`MiuixScrollBehavior.state.heightOffset`），
 * 由 [com.sennagiapp.mgaide.ui.components.MgListPage] / MgContentPage 在根部 provide，
 * `stickyGlassTabRow` 读它来决定要不要开磨砂。
 *
 * 用 State<Float> 包一层：进度每帧都在变，包成 State 后读取方在 deferred 阶段取，
 * 不会因为逐帧变化而重组整页。
 */
internal val LocalTopBarCollapseProgress =
    androidx.compose.runtime.staticCompositionLocalOf<androidx.compose.runtime.State<Float>?> { null }

/**
 * 顶栏槽位（GlassTopAppBar 的 bottomContent）的「内容是否已上滑」标记。
 *
 * 2026-12-14 用户要求「所有在顶部的轨道 tab，上滑后要有 miuix 阴影」。
 * 各页面模板在顶栏 `bottomContent` 槽位里 provide 顶栏自己的 `isContentScrolled`：
 * 非 null = 「我在顶栏槽位里」，玻璃 tab 据此淡入阴影；null（列表内联 tab）= 恒无投影，
 * 不会重演 12-08 的「列表内联 tab 跟着上滑误浮起」。
 *
 * 用 Boolean 而不是透 LazyListState：顶栏本就已经算好了 isContentScrolled
 * （同时覆盖 LazyColumn / 普通 verticalScroll / 程序化滚动），透布尔值最省也最一致。
 */
internal val LocalTabTopBarScrolled =
    androidx.compose.runtime.staticCompositionLocalOf<Boolean?> { null }
