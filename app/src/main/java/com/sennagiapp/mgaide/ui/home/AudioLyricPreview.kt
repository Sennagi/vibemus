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
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.utils.LrcEntry
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import top.yukonga.miuix.kmp.utils.pressable
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 「歌词显示」板块（2026-11-25 用户「近期上新上面加一些新内容，新内容参考VibeMus，
 * 加上那个歌词显示和问候语」）。
 *
 * 对照参考实现 `VibeMus/…/MainActivity.kt` 的 `PersonalityScreen`（L1190-1260）：
 *  · 从曲库随机抽一首歌，读它的歌词，随机挑**连续两句**；
 *  · 两句各是一个圆角卡片（参考实现是 `Surface(RoundedCornerShape(14.dp), surface)`，
 *    文字 14sp Medium、内边距 14×10）；
 *  · 点任意一句 → 播放那首歌，并 seek 到该句对应的时间点；
 *  · 没有歌词时**整块不显示**（2026-12-12 用户「有些歌没歌词你直接把歌名和作者名写在
 *    歌词块了。没歌词的你要直接过滤掉」）—— 参考实现是退回显示「歌名 / 歌手」两行，
 *    但那看起来就像"这首歌的歌词是歌名和歌手名"，是错的。现在由调用方判断，本组件不画兜底。
 *
 * 与参考实现的差异（有意为之）：
 *  · 不显示「N 首歌曲在库中」——用户把问候语挪到折叠标题上了，这一块只留歌词；
 *  · 颜色走 miuix 主题（`surfaceContainer` / `onSurface`），与首页其它卡片同一套材质。
 *
 * ⚠️ 这个 Composable **自己不持有任何状态**，只画 [state]：
 * 它挂在 LazyColumn 的 item 上，滚出视口就会被销毁、滚回来重建 ——
 * 所有 `remember` 都会归零（2026-11-28 用户「滑到下面看内容，再回到顶部就变了」的根因）。
 * 抽歌 / 抽句 / 读歌词全部在 [rememberLyricPreview] 里（页面级），这里只负责呈现。
 */
@Composable
internal fun AudioLyricPreview(
    state: LyricPreviewState,
    onPlayAt: (MusicItem, Long) -> Unit,
) {
    val song = state.song
    // 歌词是否读完（读失败也算）。与「lines 是否为空」区分开：
    //  · 没读完 → 占位（等它到位）；
    //  · 读完了但仍没歌词 → 退回歌名/歌手兜底。
    val loaded = state.loaded

    Column(
        modifier = Modifier
            .fillMaxWidth()
            // 2026-11-25 用户「歌词块帮我加20dp顶距」：板块顶部留 20dp 呼吸，
            // 不再紧贴上一板块（此 padding 在 horizontal 之外单独给 top）。
            .padding(top = 20.dp)
            .padding(horizontal = AudioContentInset),
        // 2026-11-25 用户「音频页顶部那个歌词推荐的方块要居左，不要居中」：
        // 左对齐（Start），与上面「近期上新」等小标题同一条左起线。
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val pair = state.pair
        if (pair.isNotEmpty()) {
            pair.forEach { entry ->
                LyricLineCard(
                    text = entry.mainText,
                    // 2026-11-25 用户「音频页的那个歌词显示点击之后要直接从那句话开始播放」：
                    // entry.time 就是这句歌词在 lrc 里的时间戳，直接 seek 过去。
                    onClick = { song?.let { onPlayAt(it, entry.time) } },
                )
            }
        } else {
            // 曲库还没到 / 歌词还在读：占两块与真歌词同高的灰条。
            // 尺寸与 LyricLineCard 同构，读好后原地替换，整块高度不变（不跳）。
            //
            // 2026-12-12 用户「没歌词的你要直接过滤掉」：这里原来在「读完但没歌词」时
            // 拿歌名 + 歌手名当歌词显示，看起来就像歌词只有歌名和作者名。
            // 现在没歌词由调用方整块不渲染（见 LyricPreviewState.hasLyric），
            // 走到这里的 else 只可能是"还没读完"，画占位即可。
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

/**
 * 歌词板块的**骨架**（给 [RevealSwitcher] 用）。
 *
 * 2026-11-28 用户「过渡是自然了，但内容更加对不上了」，附启动三帧截图：
 * 第一帧里根本没有歌词块，第二帧才突然冒出两句 —— 因为歌词块原先**没走交叉容器**，
 * 骨架期被 `revealBlock` 压成 alpha 0：位置占着、内容不显示，数据一到又现形，
 * 视觉上就是「凭空长出来一截」把下面全推下去。
 *
 * 现在它和别的板块一样有骨架：两条与真歌词同高同宽的灰条，位置、间距、顶端 20dp
 * 全部照抄 [AudioLyricPreview]，所以从骨架到歌词是原地换内容。
 */
@Composable
internal fun AudioSkeletonLyricPreview(shimmer: ShimmerState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // 与 AudioLyricPreview 完全相同的留白：顶 20dp、左右 16dp
            .padding(top = 20.dp)
            .padding(horizontal = AudioContentInset),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 两句歌词 → 两条灰条（真块是 14sp + 竖 10dp 内距 = 38dp 高）
        repeat(2) {
            Box(
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth(0.72f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .shimmerEffect(shimmer),
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
    }
}

@Composable
private fun LyricLineCard(text: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            // 2026-11-25 用户「那个歌词要有宽度限制，根据歌词宽度来显示，不要直接填满」：
            // 参考实现 VibeMus 的歌词块是 `Surface` 包一层薄底，**宽度跟着文字走**，
            // 不是 fillMaxWidth。
            // 这里同样交给内容确定宽度（不写 fillMaxWidth），只给一条边界：
            //  · widthIn(max = 320dp)：超长句最多占这么宽，再长就换行，不会横贯整屏；
            //  · 外面 Column 的 horizontalAlignment 让它左对齐摆放。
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

/**
 * 读歌词文本：http / content / file / 裸路径都试一遍。
 * 与 `MusicViewModel.readLocalLyricText` 同一口径（那边是 private，
 * 这里按「首页预览」的需要重写一份最小实现）。
 */
internal fun lyricsTextOf(context: android.content.Context, url: String): String = runCatching {
    when {
        url.startsWith("http") -> java.net.URL(url).openStream().use { input ->
            input.readBytes().toString(Charsets.UTF_8)
        }
        url.startsWith("/") -> {
            val uri = android.net.Uri.fromFile(java.io.File(url))
            context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            }.orEmpty()
        }
        url.startsWith("content") || url.startsWith("file") -> {
            val uri = android.net.Uri.parse(url)
            context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            }.orEmpty()
        }
        else -> ""
    }
}.getOrDefault("")
