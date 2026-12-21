package com.sennagiapp.mgaide.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.data.model.MusicItem
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable

/**
 * 「歌词显示」板块 —— 照抄 MGAide `AudioLyricPreview`。
 *  · 从曲库随机抽一首歌，读它的歌词，随机挑**连续两句**；
 *  · 两句各是一个圆角卡片（`RoundedCornerShape(14.dp)` + `surfaceContainer`，文字 14sp Medium、内边距 14×10）；
 *  · 点任意一句 → 播放那首歌，并 seek 到该句对应的时间点；
 *  · 没有歌词时**整块不显示**（由调用方判断 `state.loaded && state.hasNoLyric`，本组件不画兜底）。
 *
 * ⚠️ 这个 Composable **自己不持有任何状态**，只画 [state]：它挂在 LazyColumn 的 item 上，
 * 滚出视口就会被销毁、滚回来重建。抽歌 / 抽句 / 读歌词全部在 [rememberLyricPreview] 里。
 */
@Composable
internal fun AudioLyricPreview(
    state: LyricPreviewState,
    onPlayAt: (MusicItem, Long) -> Unit,
) {
    val song = state.song

    Column(
        modifier = Modifier
            .fillMaxWidth()
            // 板块顶部留 20dp 呼吸，不紧贴上一板块
            .padding(top = 20.dp)
            .padding(horizontal = AudioContentInset),
        // 左对齐（Start），与下面「近期上新」等小标题同一条左起线
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val pair = state.pair
        if (pair.isNotEmpty()) {
            pair.forEach { entry ->
                LyricLineCard(
                    text = entry.mainText,
                    // entry.time 就是这句歌词在 lrc 里的时间戳，直接 seek 过去
                    onClick = { song?.let { onPlayAt(it, entry.time) } },
                )
            }
        } else {
            // 歌词还在读：占两块与真歌词同高的灰条。读好后原地替换，整块高度不变（不跳）。
            LyricPlaceholderLine()
            LyricPlaceholderLine()
        }
        Spacer(modifier = Modifier.height(2.dp))
    }
}

/** 歌词块未就绪时的占位行：尺寸与 [LyricLineCard] 同构，只换底色。 */
@Composable
private fun LyricPlaceholderLine() {
    Box(
        modifier = Modifier
            .widthIn(max = 320.dp)
            .height(38.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f)),
    )
}

@Composable
private fun LyricLineCard(text: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            // 宽度跟着文字走（不 fillMaxWidth），只给一条边界：超长句最多 320dp，再长就换行
            .widthIn(max = 320.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MiuixTheme.colorScheme.surfaceContainer)
            .pressable(
                interactionSource = interaction,
                indication = MiuixIndication(MiuixTheme.colorScheme.onBackground),
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Text(
            text = text,
            color = MiuixTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}
