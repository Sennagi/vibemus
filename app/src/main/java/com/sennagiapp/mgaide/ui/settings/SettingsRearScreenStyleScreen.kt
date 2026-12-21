package com.sennagiapp.mgaide.ui.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.i18n.tr
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 设置 → 音频 → 背屏样式（2026-12-15 用户要求）。
 *
 * 仅小米 17 Pro / 17 Pro Max / 18 Pro / 18 Pro Max 展示入口
 * （可见性由 [SettingsAudioScreen] 里的 [com.sennagiapp.mgaide.utils.RearScreenDeviceSupport] 控制）。
 *
 * 内容：居中显示背屏设备图，底部文案说明可通过 MRSS 流转到背屏挂起播放器；
 * 「MRSS」标主题强调色、可点击跳转 GitHub 仓库
 * https://github.com/GoldenglowSusie/MiRearScreenSwitcher 。
 *
 * 2026-12-15 闪退修复：
 * - 不再在 LazyColumn item 里嵌 verticalScroll（全工程唯一一例嵌套滚动，
 *   与 MgListPage 的 overScrollVertical 组合疑似触发 miuix 内部异常）——
 *   页面就两个 item，交给 LazyColumn 自己滚。
 * - ClickableText + indexOf 区间判定换成工程同款 pushStringAnnotation 写法
 *   （登录协议文案同款），区间失配时点击自然不跳，不会崩。
 */
@Composable
internal fun SettingsRearScreenStyleScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val primaryColor = MiuixTheme.colorScheme.primary
    val bodyColor = MiuixTheme.colorScheme.onSurfaceVariantSummary

    SettingsSecondaryPage(
        title = tr("背屏样式", ja = "背画面スタイル", en = "Rear screen style", hk = "背屏樣式"),
        onBack = onBack
    ) {
        item {
            // 图居中：交给 LazyColumn 自身滚动，不在 item 里再嵌 verticalScroll。
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.settings_rear_screen),
                    contentDescription = tr(
                        "背屏样式",
                        ja = "背画面スタイル",
                        en = "Rear screen style",
                        hk = "背屏樣式",
                    ),
                    modifier = Modifier
                        .fillMaxWidth(0.62f)
                        .clip(RoundedCornerShape(24.dp)),
                    contentScale = ContentScale.Fit,
                )
            }
        }

        item {
            // 底部文案：MRSS 高亮为主题强调色，点击 MRSS 打开浏览器访问 GitHub 仓库。
            val annotated = buildMrssAnnotatedString(primaryColor)
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 36.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ClickableText(
                    text = annotated,
                    style = TextStyle(
                        color = bodyColor,
                        fontSize = 15.sp,
                        lineHeight = 24.sp,
                        textAlign = TextAlign.Center,
                    ),
                    onClick = { offset ->
                        // 只在点到「MRSS」注解范围内时才跳转（区间失配则不跳，不会崩）。
                        annotated.getStringAnnotations(TAG_MRSS, offset, offset)
                            .firstOrNull()
                            ?.let { openGithub(context) }
                    },
                )
            }
        }
    }
}

private const val TAG_MRSS = "mrss"

/**
 * 把「MRSS」包成主题强调色 + 下划线，并挂 [TAG_MRSS] 注解供点击判定。
 */
@Composable
private fun buildMrssAnnotatedString(accent: Color): AnnotatedString {
    return remember(accent) {
        buildAnnotatedString {
            append(
                tr(
                    "已适配背屏布局，可通过 ",
                    ja = "背画面レイアウトに適合済み、",
                    en = "Rear screen layout adapted. ",
                    hk = "已適配背屏佈局，可透過 ",
                )
            )
            pushStringAnnotation(TAG_MRSS, TAG_MRSS)
            withStyle(
                SpanStyle(
                    color = accent,
                    fontWeight = FontWeight.Medium,
                    textDecoration = TextDecoration.Underline,
                )
            ) {
                append("MRSS")
            }
            pop()
            append(
                tr(
                    " 将 MG Aide 流转到背屏进行播放器挂起，可快捷控制。",
                    ja = "MRSS で MG Aide を背画面へ移行し、プレイヤーを保留してすばやく操作できます。",
                    en = " to move MG Aide to the rear screen and keep the player suspended for quick control.",
                    hk = " 將 MG Aide 流轉到背屏進行播放器掛起，可快捷控制。",
                )
            )
        }
    }
}

/** 打开 GitHub 仓库（浏览器）。 */
private fun openGithub(context: android.content.Context) {
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/GoldenglowSusie/MiRearScreenSwitcher"))
        )
    } catch (_: Throwable) {
        // 没有浏览器等异常时静默忽略，不影响页面。
    }
}
