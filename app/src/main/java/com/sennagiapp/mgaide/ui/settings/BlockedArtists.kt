package com.sennagiapp.mgaide.ui.settings

import com.sennagiapp.mgaide.data.library.unblockArtistGroup
import com.sennagiapp.mgaide.data.library.tokenizeArtists
import com.sennagiapp.mgaide.data.library.getBlockAccompaniment
import com.sennagiapp.mgaide.data.library.getBlockedArtists
import com.sennagiapp.mgaide.data.library.blockArtists
import com.sennagiapp.mgaide.data.library.artistMergeKey
import com.sennagiapp.mgaide.data.library.KeyBlockedArtists
import com.sennagiapp.mgaide.data.library.KeyBlockAccompaniment
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.MGAideApplication
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.home.GroupCornerStyle
import top.yukonga.miuix.kmp.basic.BasicComponentDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.nav.gesture.WindowNavigationEventBridge
import top.yukonga.miuix.kmp.preference.CheckboxLocation
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import com.sennagiapp.mgaide.ui.i18n.AppLang
import com.sennagiapp.mgaide.ui.i18n.AppLanguage
import com.sennagiapp.mgaide.ui.i18n.tr
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.glass.GlassDialogButtonRole
import com.sennagiapp.mgaide.ui.components.MgaideWindowDialog
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.ui.components.MgDialogTextButton

/** 不可屏蔽的歌手关键词（同款彩蛋）：名字含任一关键词即弹「屏蔽失败」窗，不切换屏蔽 */
private val UnblockableArtistKeywords = listOf("hanser", "憨哥哥", "33")

fun formatBlockedArtistsSummary(artists: List<String>, maxShow: Int = 3): String {
    if (artists.isEmpty()) return tr("未屏蔽", ja = "ブロックなし", en = "None blocked", hk = "未屏蔽")
    // 大小写变体合并为一组再计数展示
    val groups = groupArtists(artists)
    // 顿号是中日文习惯，英文用逗号
    val sep = if (AppLanguage.resolved == AppLang.EN) ", " else "、"
    return if (groups.size <= maxShow) {
        groups.joinToString(sep) { it.display }
    } else {
        groups.take(maxShow).joinToString(sep) { it.display } + "…"
    }
}

/** 合并后的一组歌手：display 形如 "第一个名字、第二个名字"（按首次出现顺序） */
data class ArtistGroup(val key: String, val display: String, val variants: List<String>)

fun groupArtists(names: List<String>): List<ArtistGroup> {
    val ordered = LinkedHashMap<String, MutableList<String>>()
    names.forEach { name ->
        if (name.isNotBlank()) ordered.getOrPut(artistMergeKey(name)) { mutableListOf() }.add(name)
    }
    return ordered.map { (key, variants) ->
        val distinct = variants.distinct()
        ArtistGroup(key = key, display = distinct.joinToString("、"), variants = distinct)
    }
}

/** 以 Compose 状态读取已屏蔽歌手，prefs 变化时自动刷新 */
@Composable
fun rememberBlockedArtists(): SnapshotStateList<String> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }
    val list = remember(prefs) {
        mutableStateListOf<String>().apply { addAll(getBlockedArtists(context)) }
    }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KeyBlockedArtists) {
                list.clear()
                list.addAll(getBlockedArtists(context))
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return list
}

/** 以 Compose 状态读取屏蔽伴奏开关，prefs 变化时自动刷新 */
@Composable
fun rememberBlockAccompanimentState(): MutableState<Boolean> {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE) }
    val state = remember(prefs) { mutableStateOf(getBlockAccompaniment(context)) }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KeyBlockAccompaniment) {
                state.value = getBlockAccompaniment(context)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

/**
 * 屏蔽歌手页：以手持弹幕页为打底。
 *
 * 2026-12-02 用户口径「去掉已屏蔽/未屏蔽这种分类，直接显示一个列表，右侧用 checkbox
 * 表示是否屏蔽，被勾选的才屏蔽，且被勾选的歌手名直接变成灰色」：
 * 原来两个分区（已屏蔽在上、未屏蔽在下）+ 点击跨区飞行的方案整体废弃，
 * 改成**单一列表 + 右侧勾选**：勾上即屏蔽、取消即解除，行内文字跟着变灰/恢复。
 * 列表顺序恒定（按曲库出现顺序），勾选不会让行换位置 —— 比原来「点一下行就飞到
 * 另一个分区」更可预期，也少了一半的滚动跳动。
 */
@Composable
internal fun BlockedArtistsScreen(onBack: () -> Unit) {
    val musicViewModel = MGAideApplication.instance.sharedMusicViewModel

    // 确保曲库三个列表已加载（已加载则跳过）
    androidx.compose.runtime.LaunchedEffect(Unit) {
        musicViewModel.fetchAllLists(force = false, eagerNonCritical = false)
    }
    val qukuList by musicViewModel.rawQukuList.collectAsState()
    val liveList by musicViewModel.rawLiveList.collectAsState()
    val sliceList by musicViewModel.rawSliceList.collectAsState()

    BlockedArtistsContent(qukuList, liveList, sliceList, onBack)
}

@Composable
private fun BlockedArtistsContent(
    qukuList: List<MusicItem>, liveList: List<MusicItem>, sliceList: List<MusicItem>, onBack: () -> Unit,
) {
    val context = LocalContext.current
    val blockedList = rememberBlockedArtists()
    // 勾选震动（2026-12-08 用户「选择触发 checkbox 要有系统震动」）：
    // 提到函数顶部，勾选行与 hanser 弹窗按钮共用同一份。
    val haptic = LocalHapticFeedback.current

    // 汇总三个曲库列表里的所有歌手（artist 字段按空格分词，去重保序）
    val allArtists = remember(qukuList, liveList, sliceList) {
        val seen = LinkedHashSet<String>()
        (qukuList + liveList + sliceList).forEach { item ->
            seen.addAll(tokenizeArtists(item.artist))
        }
        seen.toList()
    }
    // 大小写变体合并为一组，行显示 "第一个名字、第二个名字"
    val poolGroups = remember(allArtists) { groupArtists(allArtists) }
    // ⚠️ 2026-12-08 用户「现在屏蔽歌手页勾了之后没有离开改变 checkbox 的样式，退出再进去才变。
    // 哦，文字变色也是退出才变，请离开变」：
    //
    // 原先写的是 `remember(blockedList) { … }` —— [blockedList] 是 `SnapshotStateList`，
    // 它的**对象引用恒定不变**，变的只是内部元素。`remember` 比的是 key 的 `equals`，
    // 而 SnapshotStateList 的 equals 就是引用相等 → key 永远"没变" → 块内不会重算 →
    // blockedKeys 一直停在进页面那一刻的旧集合。勾选只是把新名字写进 prefs，
    // blockedKeys 不变 → `checked` 不变 → 复选框和文字颜色都不动，直到退出重进重建组合。
    //
    // 修法：把内容快照成不可变 List 再当 key（List 的 equals 是逐元素比较）。
    // 这一步必须显式做，不能靠 `blockedList.toList()` 之外的花招 —— 直接在 remember 里读
    // 会退化成"不缓存"，每次重组都重新 map+Set，行数上千时是笔无谓开销。
    val blockedSnapshot = blockedList.toList()
    val blockedKeys = remember(blockedSnapshot) { blockedSnapshot.map { artistMergeKey(it) }.toSet() }

    // 单列表：曲库全量歌手（勾选态由 blockedKeys 决定）+
    // 「已屏蔽但曲库里已经没有」的残留组 —— 后者必须补在末尾，
    // 否则歌手从曲库下架后，这一行就消失、用户再也没法在这里取消屏蔽。
    val rows = remember(poolGroups, blockedSnapshot) {
        val poolKeys = poolGroups.mapTo(HashSet()) { it.key }
        poolGroups + groupArtists(blockedSnapshot).filter { it.key !in poolKeys }
    }

    // hanser 专属弹窗：名字含关键词的歌手点勾选不会真的屏蔽，而是弹出带图弹窗
    var hanserDialogGroup by remember { mutableStateOf<ArtistGroup?>(null) }

    // itemSpacing 归零，行间距完全由内容自己控制；
    // 每行一个懒加载 item（模拟合并大卡片），歌手上千时也只组合可见行，滑动不卡顿
    MgListPage(
        title = tr("屏蔽歌手", ja = "アーティストをブロック", en = "Blocked artists", hk = "屏蔽歌手"),
        onBack = onBack,
        itemSpacing = 0.dp
    ) {
        rows.forEachIndexed { index, group ->
            val checked = group.key in blockedKeys
            item(key = "artist_${group.key}") {
                BlockedArtistRow(
                    artist = group.display,
                    rowKey = group.key,
                    checked = checked,
                    cornerStyle = cornerStyleFor(index, rows.size),
                    onCheckedChange = { next ->
                        // 2026-12-08 用户「屏蔽歌手页选择触发 checkbox 要有系统震动」：
                        // miuix 的 CheckboxPreference 自己**不**带震动，必须调用点补。
                        // 口径与项目里 MgCheckbox / MgSwitch 一致：勾选 ToggleOn、取消 ToggleOff
                        // （不用 Confirm/ContextClick，那两个是给「确认类动作」的）。
                        haptic.performHapticFeedback(
                            if (next) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff
                        )
                        if (UnblockableArtistKeywords.any { group.key.contains(it) }) {
                            // 彩蛋：不允许通过勾选屏蔽她，只弹图；取消屏蔽也走这张图
                            hanserDialogGroup = group
                        } else if (next) {
                            blockArtists(context, group.variants)
                        } else {
                            unblockArtistGroup(context, group.key)
                        }
                    }
                )
            }
        }
    }

    // hanser 专属弹窗：带图，底部仅一个"取消屏蔽"按钮
    // （点她 attempt 屏蔽会被这张图挡回去；若已在屏蔽名单里，按钮则真正执行取消屏蔽）
    val dialogGroup = hanserDialogGroup
    var showSheet by remember { mutableStateOf(dialogGroup != null) }

    LaunchedEffect(dialogGroup) {
        showSheet = dialogGroup != null
    }

    MgaideWindowDialog(
        show = showSheet,
        title = tr("屏蔽失败", ja = "ブロックできません", en = "Can't block", hk = "屏蔽失敗"),
        // 关闭一律清空触发源，而不是只把 show 置 false
        //（2026-11-15 用户反馈「屏蔽失败弹窗如果被系统返回关掉了，就再也点不开，除非重开这一页」：
        //  只置 show=false 时 hanserDialogGroup 还留着，再点同一位歌手赋值相同 → 状态没变化
        //  → LaunchedEffect 不重启 → show 永远回不到 true）
        onDismissRequest = { hanserDialogGroup = null }
    ) {
        // 2026-12-02 用户「屏蔽失败弹窗没有接入设置里的预测性返回开关」：
        // 根因不在这一页，而在 [MgaideWindowDialog] —— 它背后是 miuix GlassDialog，
        // 属页面内浮层（MiuixPopupHost），没有独立 Window，原来挂的
        // WindowDialogBackGate 拿不到 DialogWindowProvider 于是静默失效。
        // 已在共享层换成 InlineOverlayBackGate，这里不再重复挂（也删掉原先多挂的
        // WindowDialogBackGate —— 重复注册同一返回键只会互相抢分派权）。
        // WindowNavigationEventBridge 保留：它负责把窗口级导航事件桥到页面导航栈。
        WindowNavigationEventBridge()
        MiuixIndicationProvider {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.hanser_meme),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(271f / 203f)
                        .clip(RoundedCornerShape(16.dp)),
                    contentScale = ContentScale.Crop
                )
                MgDialogTextButton(
                    text = tr("取消屏蔽", ja = "ブロック解除", en = "Unblock", hk = "取消屏蔽"),
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        dialogGroup?.let { unblockArtistGroup(context, it.key) }
                        hanserDialogGroup = null
                    },
                    role = GlassDialogButtonRole.Primary,
                )
            }
        }
    }
}

/** 合并大卡片的分段圆角：首行只圆上角、末行只圆下角、中间直角 */
private fun cornerStyleFor(index: Int, count: Int): GroupCornerStyle = when {
    count == 1 -> GroupCornerStyle.Single
    index == 0 -> GroupCornerStyle.First
    index == count - 1 -> GroupCornerStyle.Last
    else -> GroupCornerStyle.Middle
}

/**
 * 单个歌手组行：标题 + 右侧勾选框。
 *
 * 2026-12-02 用户口径「右侧用 checkbox 表示是否屏蔽，被勾选的才屏蔽，且被勾选的歌手名
 * 直接变成灰色」：原来这行是 [ArrowPreference] + 高度收拢/展开动画（跨分区飞行用），
 * 现在列表不再分区、勾选也不会让行位移，所以那套 Layout + Animatable 收拢逻辑
 * 整体删掉了 —— 它只为「行要消失」服务，现在行不会消失了。
 *
 * 每行自带分段圆角的卡片底色，相邻行拼成一张合并大卡片（与收藏详情页同款做法）。
 */
@Composable
private fun BlockedArtistRow(
    artist: String,
    rowKey: String,
    checked: Boolean,
    cornerStyle: GroupCornerStyle,
    onCheckedChange: (Boolean) -> Unit,
) {
    val radius = 20.dp
    val shape: Shape = when (cornerStyle) {
        GroupCornerStyle.First -> RoundedCornerShape(topStart = radius, topEnd = radius)
        GroupCornerStyle.Middle -> RoundedCornerShape(0.dp)
        GroupCornerStyle.Last -> RoundedCornerShape(bottomStart = radius, bottomEnd = radius)
        GroupCornerStyle.Single -> RoundedCornerShape(radius)
    }
    Box(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(MiuixTheme.colorScheme.surfaceContainer, shape)
    ) {
        CheckboxPreference(
            title = artist,
            checked = checked,
            onCheckedChange = onCheckedChange,
            // 勾选态：标题文字变灰（onSurfaceVariantSummary 是 miuix 的次要文字色，
            // 未勾选仍用默认标题色）。这正是「被勾选的才屏蔽」的视觉反馈。
            titleColor = BasicComponentDefaults.titleColor(
                color = if (checked) {
                    MiuixTheme.colorScheme.onSurfaceVariantSummary
                } else {
                    MiuixTheme.colorScheme.onSurfaceContainer
                },
            ),
            // 勾选框放右侧（默认是 Start）
            checkboxLocation = CheckboxLocation.End,
            // 2026-12-08 用户附图「这一页的列表内容边距没做好」：
            // 原来是 `PaddingValues(0.dp)` —— 只留了左侧内边距、右侧全归零，
            // 于是勾选框直接顶在卡片右边缘（截图里圆圈已经贴到屏幕最右）。
            // 现在按「行内左右各 16dp」给齐，与卡片自身的 16dp 外边距一起
            // 构成 32dp 的视觉留白，和 miuix 其它列表页一致。
            insideMargin = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        )
    }
}
