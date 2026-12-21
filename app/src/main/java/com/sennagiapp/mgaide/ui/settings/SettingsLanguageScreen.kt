package com.sennagiapp.mgaide.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.ui.components.MgCheckbox
import com.sennagiapp.mgaide.ui.i18n.AppLang
import com.sennagiapp.mgaide.ui.i18n.AppLanguage
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 设置-语言（2026-11-19 用户需求）：权限入口下方进入，选择应用界面语言。
 * 切换即时生效（重建 Activity）。语言名一律用该语言自己的写法，不做翻译。
 */
@Composable
internal fun SettingsLanguageScreen(onBack: () -> Unit) {

    val context = androidx.compose.ui.platform.LocalContext.current

    val selected = AppLanguage.selected(context)

    SettingsSecondaryPage(

        title = tr("语言", ja = "言語", en = "Language", hk = "語言"),

        onBack = onBack

    ) {

        item {

            Card(

                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),

                cornerRadius = 20.dp,

                modifier = Modifier

                    .fillMaxWidth()

                    // 卡片外边距对齐「设置-音频」（16dp）
                    .padding(horizontal = 16.dp),

            ) {

                Column(modifier = Modifier.fillMaxWidth()) {

                    LanguageOptionRow(
                        title = tr(
                            "跟随系统",
                            ja = "システムに従う",
                            en = "Follow system",
                            hk = "跟隨系統"
                        ),
                        selected = selected == AppLang.FOLLOW,
                        enabled = true,
                        onClick = { AppLanguage.apply(context, AppLang.FOLLOW) }
                    )

                    LanguageOptionRow(
                        title = "简体中文",
                        selected = selected == AppLang.ZH_CN,
                        enabled = true,
                        onClick = { AppLanguage.apply(context, AppLang.ZH_CN) }
                    )

                    LanguageOptionRow(
                        title = "日本語",
                        selected = selected == AppLang.JA,
                        enabled = true,
                        onClick = { AppLanguage.apply(context, AppLang.JA) }
                    )

                    LanguageOptionRow(
                        title = "English",
                        selected = selected == AppLang.EN,
                        enabled = true,
                        onClick = { AppLanguage.apply(context, AppLang.EN) }
                    )

                    LanguageOptionRow(
                        title = "廣東話",
                        selected = selected == AppLang.ZH_HK,
                        enabled = true,
                        onClick = { AppLanguage.apply(context, AppLang.ZH_HK) }
                    )
                }

            }

        }

    }

}

@Composable

private fun LanguageOptionRow(

    title: String,

    selected: Boolean,

    enabled: Boolean,

    onClick: () -> Unit,

    summary: String? = null

) {

    Row(

        modifier = Modifier

            .fillMaxWidth()

            .clickable(enabled = enabled, onClick = onClick)

            .padding(horizontal = 16.dp, vertical = 12.dp),

        verticalAlignment = Alignment.CenterVertically

    ) {

        Column(modifier = Modifier.weight(1f)) {

            Text(

                text = title,

                color = if (enabled) MaterialTheme.colorScheme.onBackground

                else MaterialTheme.colorScheme.onSurfaceVariant,

                fontSize = 16.sp,

                fontWeight = FontWeight.Bold,

                maxLines = 1,

                overflow = TextOverflow.Ellipsis

            )

            if (summary != null) {

                Spacer(modifier = Modifier.height(4.dp))

                Text(

                    text = summary,

                    color = MaterialTheme.colorScheme.onSurfaceVariant,

                    fontSize = 13.sp,

                    lineHeight = 20.sp

                )

            }

        }

        MgCheckbox(

            checked = selected,

            onCheckedChange = null,

            modifier = Modifier.padding(start = 8.dp)

        )

    }

}
