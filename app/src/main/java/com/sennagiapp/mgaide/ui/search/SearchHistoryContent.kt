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
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 搜索页空查询时的内容：搜索记录（照抄 MGAide `SearchHistoryContent`）。
 *
 * 版式照 MIUI 搜索页截图：左对齐小标题「搜索记录」、胶囊标签流式排列、
 * 下方居中的「清除搜索记录」。长按胶囊变「删除」再点删单条。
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
) {
    // 主题内嵌 MaterialTheme 会把 LocalIndication 覆盖为 Material 波纹，这里恢复 miuix 的压暗式按压反馈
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
                // 固定最多四行，多出来的记录不显示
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
        }
    }
}

/**
 * 单条搜索记录胶囊：底色 surfaceContainer，15sp。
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
                if (deleting) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.surfaceContainer,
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
