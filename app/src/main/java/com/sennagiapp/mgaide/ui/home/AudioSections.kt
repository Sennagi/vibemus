package com.sennagiapp.mgaide.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.sennagiapp.mgaide.ui.components.SheetGlassIconButton
import com.sennagiapp.mgaide.ui.components.mgaideSheetContentInset
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.glass.GlassNavigationBarDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable

/**
 * 首页的板块（照抄 MGAide `AudioSection`，只保留 VibeMus 有的三块）。
 *
 * 顺序持久化在 `mgaide_prefs` 的 `audio_section_order` 里（逗号分隔的 enum name），
 * 显隐持久化在 `audio_section_hidden`。底部「自定义」按钮、底部留白不属于板块，永远排在最后。
 *
 * 标题 / 副标题必须是**函数**，不能在枚举构造参数里写 `tr(...)`：enum 是进程级单例，
 * 构造参数里的 `tr()` 只在首次加载执行一次，进程内切语言后会卡在旧语言。
 */
internal enum class HomeSection {
    LyricPreview {
        override fun subtitle() = tr("随机一首歌的两句歌词，点歌词从那句开始播", ja = "ランダムな曲の2行の歌詞。タップした行から再生します", en = "Two lines from a random song. Tap a line to play from there", hk = "隨機一首歌嘅兩句歌詞，點歌詞由嗰句開始播")
    },
    RecentlyAdded {
        override fun subtitle() = tr("按歌曲日期取最近 12 首，横滑大卡", ja = "曲の日付が新しい12曲。横スワイプの大カード", en = "Latest 12 songs by date, swipeable cards", hk = "按歌曲日期攞最近 12 首，橫滑大卡")
    },
    RandomRecommend {
        override fun subtitle() = tr("从全库随机抽三首，点右上角换一批", ja = "ライブラリから3曲をランダムに。右上で入れ替え", en = "Three random songs from the library. Tap top right to shuffle", hk = "由全庫隨機抽三首，點右上角換一批")
    };

    fun title(): String = when (this) {
        LyricPreview -> tr("歌词显示", ja = "歌詞表示", en = "Lyrics display", hk = "歌詞顯示")
        RecentlyAdded -> tr("近期上新", ja = "新着", en = "Recently added", hk = "近期上新")
        RandomRecommend -> tr("随机推荐", ja = "ランダムおすすめ", en = "Random picks", hk = "隨機推薦")
    }

    /** 排序弹窗里的第二行小字：这块板在首页上实际展示什么。 */
    abstract fun subtitle(): String

    companion object {
        /** 升级口径 / 首次进入时的默认顺序 */
        val DefaultOrder: List<HomeSection> = entries.toList()

        /** 从偏好里还原顺序：认不出来的名字丢掉、缺失的板块补到末尾。 */
        fun fromPrefs(raw: String?): List<HomeSection> {
            if (raw.isNullOrBlank()) return DefaultOrder
            val saved = raw.split(',')
                .mapNotNull { rawName -> entries.firstOrNull { it.name == rawName.trim() } }
                .distinct()
            return saved + DefaultOrder.filter { it !in saved }
        }

        fun toPrefs(order: List<HomeSection>): String = order.joinToString(",") { it.name }

        /** 从偏好还原「被用户勾掉的板块」。认不出来的名字直接丢。 */
        fun hiddenFromPrefs(raw: String?): Set<HomeSection> {
            if (raw.isNullOrBlank()) return emptySet()
            return raw.split(',')
                .mapNotNull { name -> entries.firstOrNull { it.name == name.trim() } }
                .toSet()
        }

        /** 落盘顺序按枚举定义走，与用户勾选先后无关。 */
        fun hiddenToPrefs(hidden: Set<HomeSection>): String =
            entries.filter { it in hidden }.joinToString(",") { it.name }
    }
}

private val CustomizeButtonWidth = 300.dp

/**
 * 首页最下面的「自定义」按钮：打开板块排序弹窗（照抄 MGAide `AudioSectionCustomizeButton`）。
 * 文案「自定义」、无图标、固定 300dp 居中、底色用侧栏选中项的灰
 * （`GlassNavigationBarDefaults.indicatorColor()`），文字走 onSurface。
 */
@Composable
internal fun HomeSectionCustomizeButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val indicator = GlassNavigationBarDefaults.indicatorColor()
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .padding(vertical = 8.dp)
                .width(CustomizeButtonWidth)
                .clip(RoundedCornerShape(16.dp))
                .background(indicator)
                .pressable(
                    interactionSource = interaction,
                    indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
                )
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = tr("自定义", ja = "カスタム", en = "Custom", hk = "自訂"),
                color = MiuixTheme.colorScheme.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

/**
 * 首页板块排序 / 显示弹窗（底部「自定义」按钮进来）—— 照抄 MGAide `AudioSectionOrderSheet`。
 *
 * 视觉全部由 miuix 组件拼成：
 *  · 每块板一张 miuix `Card`（20dp 圆角、独立卡片、卡片间距 10dp）；
 *  · 行内容 = 拖动手柄 + 标题 + 圆形 `Checkbox`；
 *  · 底部「还原」也是同一张 `Card`，文字走 `primary`。
 *
 * 交互口径：
 *  · MGAide 用 reorderable 库长按拖动；VibeMus 没有这个依赖，改为点手柄行的上/下移钮（效果等价）；
 *  · 点行 / 点勾选框 = 在首页显示或隐藏这块板；
 *  · **至少留一块**：只剩最后一可见板块时勾选框禁用，避免把首页清空；
 *  · 整段编辑走**草稿态**：打开时快照当前顺序/可见性，点右上角 ✓ 才经 [onCommit] 落到真实布局。
 */
@Composable
internal fun HomeSectionOrderSheet(
    show: Boolean,
    order: List<HomeSection>,
    hidden: Set<HomeSection>,
    onDismiss: () -> Unit,
    onCommit: (order: List<HomeSection>, hidden: Set<HomeSection>) -> Unit,
) {
    // 不能 `if (!show) return`：提前摘掉组合会让容器没机会播收起动画
    var draftOrder by remember(show) { mutableStateOf(order) }
    var draftHidden by remember(show) { mutableStateOf(hidden) }

    fun moveDraft(from: Int, to: Int) {
        if (from != to && from in draftOrder.indices && to in draftOrder.indices) {
            draftOrder = draftOrder.toMutableList().apply { add(to, removeAt(from)) }
        }
    }

    fun toggleDraft(section: HomeSection) {
        val next = if (section in draftHidden) draftHidden - section else draftHidden + section
        // 兜底：不允许把整页藏空（只剩一块可见时勾选框也禁用）
        if (draftOrder.any { it !in next }) draftHidden = next
    }

    fun commitAndClose() {
        onCommit(draftOrder, draftHidden)
        onDismiss()
    }

    val visibleCount = draftOrder.count { it !in draftHidden }

    MgaideBlurBottomSheet(
        show = show,
        title = tr("自定义", ja = "カスタム", en = "Custom", hk = "自訂"),
        subtitle = tr("自定义排序或隐藏内容", ja = "並び順の変更や非表示の設定", en = "Reorder or hide sections", hk = "自訂排序或隱藏內容"),
        backdrop = null,
        startAction = {
            SheetGlassIconButton(
                onClick = onDismiss,
                icon = MgaideIcons.Close,
                contentDescription = tr("关闭", ja = "閉じる", en = "Close", hk = "關閉"),
            )
        },
        endAction = {
            SheetGlassIconButton(
                onClick = ::commitAndClose,
                icon = MgaideIcons.Check,
                contentDescription = tr("完成", ja = "完了", en = "Done", hk = "完成"),
            )
        },
        onDismissRequest = onDismiss,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .mgaideSheetContentInset(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 12.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(draftOrder, key = { _, section -> section.name }) { index, section ->
                HomeSectionOrderRow(
                    section = section,
                    visible = section !in draftHidden,
                    canToggle = section in draftHidden || visibleCount > 1,
                    canMoveUp = index > 0,
                    canMoveDown = index < draftOrder.lastIndex,
                    onToggle = { toggleDraft(section) },
                    onMoveUp = { moveDraft(index, index - 1) },
                    onMoveDown = { moveDraft(index, index + 1) },
                )
            }
            // 「还原」跟着列表走，不再单独钉在底部
            item(key = "home_section_reset") {
                HomeSectionResetRow(onReset = {
                    draftOrder = HomeSection.DefaultOrder
                    draftHidden = emptySet()
                })
            }
        }
    }
}

/** 排序弹窗里的一行：miuix Card + 拖动手柄 + 标题/副标题 + 上/下移钮 + 圆形勾选。 */
@Composable
private fun HomeSectionOrderRow(
    section: HomeSection,
    visible: Boolean,
    canToggle: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onToggle: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(horizontal = 16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onToggle,
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MgaideIcons.DragHandle,
                contentDescription = tr("拖动排序", ja = "ドラッグで並べ替え", en = "Drag to reorder", hk = "拖動排序"),
                tint = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = section.title(),
                fontSize = 16.sp,
                color = MiuixTheme.colorScheme.let { if (visible) it.onSurface else it.onSurface.copy(alpha = 0.38f) },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(12.dp))
            // 上/下移钮：替代 MGAide 的长按拖动（VibeMus 无 reorderable 依赖）
            if (canMoveUp) MoveButton(up = true, onClick = onMoveUp)
            if (canMoveDown) MoveButton(up = false, onClick = onMoveDown)
            Spacer(modifier = Modifier.width(4.dp))
            Checkbox(
                state = if (visible) ToggleableState.On else ToggleableState.Off,
                onClick = if (canToggle) onToggle else null,
                enabled = canToggle,
                modifier = Modifier.size(26.dp),
            )
        }
    }
}

/** 板块排序弹窗里的上/下移小钮（miuix Chevron 图标，20dp）。 */
@Composable
private fun MoveButton(up: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .pressable(interactionSource = interaction, indication = MiuixIndication(MiuixTheme.colorScheme.onBackground))
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = MgaideIcons.ChevronForward,
            contentDescription = if (up) tr("上移", ja = "上へ", en = "Move up", hk = "上移") else tr("下移", ja = "下へ", en = "Move down", hk = "下移"),
            tint = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier
                .size(20.dp)
                .rotate(if (up) -90f else 90f),
        )
    }
}

/** 「还原」：恢复默认顺序 + 全部显示。与上面几行同一张 miuix Card。 */
@Composable
private fun HomeSectionResetRow(onReset: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(horizontal = 16.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onReset,
                ),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = tr("还原", ja = "リセット", en = "Reset", hk = "還原"),
                fontSize = 16.sp,
                color = MiuixTheme.colorScheme.primary,
            )
        }
    }
}
