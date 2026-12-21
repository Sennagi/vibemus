package com.sennagiapp.mgaide.ui.search

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 新搜索页（GlassSearchOverlay）空查询时的内容：搜索记录。
 *
 * 版式照 MIUI 搜索页截图：左对齐小标题「搜索记录」、胶囊标签流式排列、
 * 下方居中的「清除搜索记录」。
 *
 * 与旧搜索页（SearchHomeContent）的差别只在呈现：这里是纯文字胶囊、
 * 无卡片底色、无「搜索设置」板块；数据源与交互（长按变「删除」再点删单条、
 * 清空走确认弹窗）与旧页完全一致，共用 SearchPrefs。
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
internal fun SearchHistoryContent(
    history: List<String>,
    deletingQuery: String?,
    onHistoryClick: (String) -> Unit,
    onHistoryLongClick: (String) -> Unit,
    onHistoryRemove: (String) -> Unit,
    onDeletingExit: () -> Unit,
    onClearHistory: () -> Unit,
    modifier: Modifier = Modifier,
    // 2026-11-25 用户要求「把旧搜索页的搜索设置搬到新搜索页下面去」。
    //
    // attached = true 时，本函数末尾顺带渲染「搜索设置」板块（与旧搜索页同一份实现，
    // 抽成 SearchScopeSettingsSection）；旧搜索页因此不再独占这个板块。
    // 默认 false，保持其它调用点（如果有）纯历史胶囊的旧观感。
    showScopeSettings: Boolean = false,
    enabledScopes: Set<String> = emptySet(),
    fmFeatureEnabled: Boolean = true,
    onScopeEnabledChange: (String, Boolean) -> Unit = { _, _ -> },
) {
    // 主题内嵌 MaterialTheme 会把 LocalIndication 覆盖为 Material 波纹，
    // 这里恢复 miuix 的压暗式按压反馈（与旧搜索页同口径）。
    MiuixIndicationProvider {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
        ) {
            if (history.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = tr("还没有搜索记录", ja = "検索履歴はまだありません", en = "No search history yet", hk = "仲未有搜尋記錄"),
                        fontSize = 14.sp,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    )
                }
                // 没有历史也仍然要能看到搜索设置（用户要求「搬到新搜索页下面去」，
                // 不跟着历史有无消失）。
                if (showScopeSettings) {
                    SearchScopeSettingsSection(
                        enabledScopes = enabledScopes,
                        fmFeatureEnabled = fmFeatureEnabled,
                        onScopeEnabledChange = onScopeEnabledChange,
                        compactTopPadding = 8.dp,
                    )
                }
                return@Column
            }
            Text(
                text = tr("搜索记录", ja = "検索履歴", en = "Search history", hk = "搜尋記錄"),
                fontSize = 14.sp,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 12.dp),
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                // 固定最多四行，多出来的记录不显示（本机仍留 12 条，清空/单删照旧）
                maxLines = 4,
            ) {
                history.forEach { query ->
                    SearchHistoryChip(
                        query = query,
                        deleting = deletingQuery == query,
                        onClick = {
                            when {
                                deletingQuery == query -> onHistoryRemove(query)
                                // 删除态里点别的胶囊只退出，不顺手发起搜索
                                deletingQuery != null -> onDeletingExit()
                                else -> onHistoryClick(query)
                            }
                        },
                        onLongClick = { onHistoryLongClick(query) },
                    )
                }
            }
            Box(
                modifier = Modifier.fillMaxWidth().padding(top = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = tr("清除搜索记录", ja = "検索履歴を消去", en = "Clear history", hk = "清除搜尋記錄"),
                    fontSize = 14.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .clickable(onClick = onClearHistory)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            // 2026-11-25 用户要求「把旧搜索页的搜索设置搬到新搜索页下面去」：
            // 内容与旧搜索页的同一份（SearchScopeSettingsSection），放在「清除搜索记录」下面。
            if (showScopeSettings) {
                SearchScopeSettingsSection(
                    enabledScopes = enabledScopes,
                    fmFeatureEnabled = fmFeatureEnabled,
                    onScopeEnabledChange = onScopeEnabledChange,
                )
            }
        }
    }
}

/**
 * 「搜索设置」板块：各搜索范围的开关。
 *
 * 2026-11-25 用户要求「把旧搜索页的搜索设置搬到新搜索页下面去」——
 * 原来这段是旧搜索页（[SearchHomeContent]）独占的内联代码，现在抽成本函数，
 * 旧搜索页与新搜索页各调一次，保证两边永远是同一份实现、不会漂移。
 *
 * 版式沿用旧页：小标题「搜索设置」+ 一张 20dp 圆角 surfaceContainer 卡片，
 * 每行是 miuix [BasicComponent] + 右侧 [Switch]（整行可点）。
 */
@Composable
internal fun SearchScopeSettingsSection(
    enabledScopes: Set<String>,
    fmFeatureEnabled: Boolean,
    onScopeEnabledChange: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    compactTopPadding: Dp = 0.dp,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, top = 20.dp + compactTopPadding, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = tr("搜索设置", ja = "検索設定", en = "Search settings", hk = "搜尋設定"),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MiuixTheme.colorScheme.onSurface,
            )
        }
        Card(
            cornerRadius = 20.dp,
            insideMargin = PaddingValues(0.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 设置里屏蔽了 FM 功能时，FM 的搜索开关也不再露出
                SearchScopeOptions
                    .filter { it.id != "fms" || fmFeatureEnabled }
                    .forEach { option ->
                        val enabled = option.id in enabledScopes
                        BasicComponent(
                            title = option.title,
                            endActions = {
                                Switch(
                                    checked = enabled,
                                    onCheckedChange = {
                                        onScopeEnabledChange(option.id, it)
                                    },
                                )
                            },
                            onClick = {
                                onScopeEnabledChange(option.id, !enabled)
                            },
                        )
                    }
            }
        }
    }
}

internal data class SearchScopeOption(val id: String, val title: String)

/** 搜索范围清单（旧搜索页与新搜索页共用）。 */
internal val SearchScopeOptions = listOf(
    SearchScopeOption("songs", tr("曲库", ja = "ライブラリ", en = "Library", hk = "曲庫")),
    SearchScopeOption("materials", tr("素材", ja = "素材", en = "Assets", hk = "素材")),
    SearchScopeOption("albums", tr("专辑", ja = "アルバム", en = "Albums", hk = "專輯")),
    SearchScopeOption("favorites", tr("我的收藏", ja = "お気に入り", en = "My favorites", hk = "我嘅收藏")),
    SearchScopeOption("fms", "FM"),
    SearchScopeOption("tools", tr("工具页", ja = "ツール", en = "Tools", hk = "工具頁")),
    SearchScopeOption("mine", tr("我的页", ja = "マイページ", en = "Mine", hk = "我嘅頁")),
)

/**
 * 单条搜索记录胶囊：截图里是白底胶囊 + 常规字重文字。
 *
 * 底色用 surfaceContainer（与页面卡片同源），深浅随主题走，不写死白色。
 * 长按进入「待删除」态（变红、文案改「删除」），宽度钉住避免整行重排抖动。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchHistoryChip(
    query: String,
    deleting: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val density = LocalDensity.current
    var normalWidth by remember(query) { mutableStateOf<Dp?>(null) }
    val widthModifier = if (deleting) normalWidth?.let { Modifier.width(it) } ?: Modifier else Modifier
    Box(
        modifier = Modifier
            .then(widthModifier)
            .widthIn(max = 240.dp)
            .onGloballyPositioned {
                if (!deleting) normalWidth = with(density) { it.size.width.toDp() }
            }
            .clip(RoundedCornerShape(percent = 50))
            .background(
                if (deleting) {
                    MiuixTheme.colorScheme.error
                } else {
                    MiuixTheme.colorScheme.surfaceContainer
                },
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 18.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = if (deleting) tr("删除", ja = "削除", en = "Delete", hk = "刪除") else query,
            fontSize = 15.sp,
            fontWeight = if (deleting) FontWeight.Medium else FontWeight.Normal,
            color = if (deleting) MiuixTheme.colorScheme.onError else MiuixTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
