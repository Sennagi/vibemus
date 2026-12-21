package com.sennagiapp.mgaide.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import com.sennagiapp.mgaide.ui.components.MgaideBlurBottomSheet
import com.sennagiapp.mgaide.ui.components.MiuixIndicationProvider
import com.sennagiapp.mgaide.ui.components.SheetGlassIconButton
import com.sennagiapp.mgaide.ui.components.mgaideSheetContentInset
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 「近期上新」显示来源的编辑弹窗。
 *
 * 2026-11-30 用户「近期上新标题右侧加一个设置编辑按钮，图标用 miuix 的 Edit。
 * 点击之后允许编辑近期上新显示的内容。弹窗样式用自定义弹窗同款。
 * 默认只显示常规曲库（也就是现状），可以选择时候显示线下 Live、直播切片的上新」。
 *
 * 样式完全对齐音频页顶部那个「自定义」弹窗（[AudioSectionOrderSheet]）：
 *  · 标题 + 副标题；左右两颗玻璃圆钮（关闭 / 完成）；
 *  · 每行一张独立 miuix Card（20dp 圆角、56dp 高、卡距 10dp）；
 *  · 右端圆形 Checkbox（勾 = 显示）；
 *  · 底部留白补 NexioUI「状态栏 + 5dp」下移量，最后一行不被裁。
 *
 * 「常规曲库」不允许取消 —— 它是这块板的主源，全关掉会让板块彻底空白。
 */
@Composable
internal fun RecentSourcesSheet(
    show: Boolean,
    selected: Set<RecentSource>,
    onDismiss: () -> Unit,
    onToggle: (RecentSource) -> Unit,
) {
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    MgaideBlurBottomSheet(
        show = show,
        title = tr("自定义", ja = "カスタム", en = "Custom", hk = "自訂"),
        subtitle = tr("选择近期上新显示的来源", ja = "新着に表示するソースを選択", en = "Choose sources for recently added", hk = "選擇近期上新顯示嘅來源"),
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
                onClick = onDismiss,
                icon = Icons.Rounded.Check,
                contentDescription = tr("完成", ja = "完了", en = "Done", hk = "完成"),
            )
        },
        onDismissRequest = onDismiss,
    ) {
        MiuixIndicationProvider {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .mgaideSheetContentInset()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        // 与 AudioSectionOrderSheet 同一口径：补 NexioUI 整卡下移量
                        bottom = statusBarPadding + 5.dp + navBarPadding + 12.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RecentSource.entries.forEach { source ->
                    RecentSourceRow(
                        source = source,
                        checked = source in selected,
                        // 常规曲库是主源，不允许关闭（全关会让板块彻底空白）
                        canToggle = source != RecentSource.Library,
                        onToggle = { onToggle(source) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentSourceRow(
    source: RecentSource,
    checked: Boolean,
    canToggle: Boolean,
    onToggle: () -> Unit,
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
                .then(
                    // 不可关闭时连点击都不受理，避免「点了没反应」的疑惑
                    if (canToggle) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onToggle,
                        )
                    } else {
                        Modifier
                    },
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = source.label,
                fontSize = 16.sp,
                color = MiuixTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            top.yukonga.miuix.kmp.basic.Checkbox(
                state = if (checked) {
                    androidx.compose.ui.state.ToggleableState.On
                } else {
                    androidx.compose.ui.state.ToggleableState.Off
                },
                onClick = { if (canToggle) onToggle() },
                enabled = canToggle,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
