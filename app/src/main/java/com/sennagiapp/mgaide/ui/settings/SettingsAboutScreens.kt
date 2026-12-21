package com.sennagiapp.mgaide.ui.settings

import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import androidx.compose.material3.MaterialTheme
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.i18n.tr
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable

internal fun CreditsScreen(onBack: () -> Unit) {

    data class CreditEntry(

        val name: String,

        val role: String,

        val avatarUrl: String

    )



    val context = LocalContext.current

    val entries = remember {
        listOf(
            CreditEntry(
                name = "千凪Sennagi",
                // 2026-12-19 用户「制作人员页把千凪Sennagi那一堆的开发去掉，改成软件开发就行了」：
                // 只把带「开发」字眼的六项（安卓 / iOS / HarmonyOS / WearOS / Web / PC）合并为一个「软件开发」，
                // 「UI/UX设计 | 内容维护」不在合并范围内、原样保留
                //（同日追加「没让你把其他去掉啊，加回来」—— 上一版误把这两项也删了）。
                role = tr(
                    "软件开发 | UI/UX设计 | 内容维护",
                    ja = "ソフトウェア開発 | UI/UX デザイン | コンテンツ管理",
                    en = "Software development | UI/UX | Content",
                    hk = "軟件開發 | UI/UX設計 | 內容維護"
                ),
                avatarUrl = "https://q1.qlogo.cn/g?b=qq&nk=2385646346&s=640"
            ),
            CreditEntry(
                name = "Sh1n3zZ",
                role = tr(
                    "网盘提供 | 服务器提供",
                    ja = "クラウドストレージ・サーバー提供",
                    en = "Cloud storage · Server",
                    hk = "網盤提供 | 伺服器提供"
                ),
                avatarUrl = "https://q1.qlogo.cn/g?b=qq&nk=1934151791&s=640"
            ),
            CreditEntry(
                name = "Mutsumi",
                role = tr("软件测试", ja = "ソフトウェアテスト", en = "QA", hk = "軟件測試"),
                avatarUrl = "https://q1.qlogo.cn/g?b=qq&nk=2587196291&s=640"
            ),
            CreditEntry(
                name = "一個小果冻",
                role = tr("美工", ja = "アートワーク", en = "Artwork", hk = "美工"),
                avatarUrl = "https://q1.qlogo.cn/g?b=qq&nk=3260582905&s=640"
            ),
            CreditEntry(
                name = "白芷",
                role = tr("App 图标", ja = "App アイコン", en = "App icon", hk = "App 圖示"),
                avatarUrl = "https://q1.qlogo.cn/g?b=qq&nk=1635604991&s=640"
            )
        )

    }



    @Composable

    fun AvatarRow(

        name: String,

        role: String,

        avatarUrl: String,

        modifier: Modifier = Modifier

    ) {

        Row(

            modifier = modifier

                .fillMaxWidth()

                .padding(horizontal = 18.dp, vertical = 14.dp),

            verticalAlignment = Alignment.CenterVertically

        ) {

            AsyncImage(

                model = ImageRequest.Builder(context)

                    .data(avatarUrl)

                    .crossfade(false)

                    .build(),

                contentDescription = null,

                modifier = Modifier

                    .size(36.dp)

                    .clip(CircleShape),

                contentScale = ContentScale.Crop

            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {

                Text(

                    text = name,

                    color = MaterialTheme.colorScheme.onBackground,

                    fontSize = 16.sp,

                    fontWeight = FontWeight.Bold,

                    maxLines = 1,

                    overflow = TextOverflow.Ellipsis

                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(

                    text = role,

                    color = MaterialTheme.colorScheme.onSurfaceVariant,

                    fontSize = 13.sp,

                    lineHeight = 20.sp

                )

            }

        }

    }



    @Composable

    fun TitleSubtitleRow(

        title: String,

        subtitle: String,

        modifier: Modifier = Modifier

    ) {

        Row(

            modifier = modifier

                .fillMaxWidth()

                .padding(horizontal = 18.dp, vertical = 14.dp),

            verticalAlignment = Alignment.CenterVertically

        ) {

            Column(modifier = Modifier.fillMaxWidth()) {

                Text(

                    text = title,

                    color = MaterialTheme.colorScheme.onBackground,

                    fontSize = 16.sp,

                    fontWeight = FontWeight.Bold,

                    maxLines = 1,

                    overflow = TextOverflow.Ellipsis

                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(

                    text = subtitle,

                    color = MaterialTheme.colorScheme.onSurfaceVariant,

                    fontSize = 13.sp,

                    lineHeight = 20.sp

                )

            }

        }

    }



    SettingsSecondaryPage(

        title = tr("制作人员", ja = "クレジット", en = "Credits", hk = "製作人員"),

        onBack = onBack

    ) {

        item {

            Card(

                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),

                cornerRadius = 20.dp,

                modifier = Modifier

                    .fillMaxWidth()

                    .padding(horizontal = 20.dp)

            ) {

                Column {

                    entries.forEach { entry ->

                        AvatarRow(

                            name = entry.name,

                            role = entry.role,

                            avatarUrl = entry.avatarUrl

                        )

                    }

                }

            }

        }



        // 分组间距与设置页一致（itemSpacing 12dp），不再叠加额外 Spacer

        item {

            Card(

                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),

                cornerRadius = 20.dp,

                modifier = Modifier

                    .fillMaxWidth()

                    .padding(horizontal = 20.dp)

            ) {

                Column {

                    TitleSubtitleRow(

                        title = tr("特别感谢", ja = "スペシャルサンクス", en = "Special thanks", hk = "特別感謝"),

                        subtitle = "毛怪的产后护理、水深火乐、韩明哲IVORY、绫沫Yokina、Pezib、王小辰、蜗牛Snail233"

                    )

                }

            }

        }

    }

}



@Composable

internal fun TermsOfServiceScreen(onBack: () -> Unit) {

    val context = LocalContext.current

    val appName = remember { context.getString(R.string.app_name) }

    val body = remember(appName) { SettingsLegalTexts.terms(appName) }



    SettingsSecondaryPage(

        title = tr("软件使用条款", ja = "利用規約", en = "Terms of Use", hk = "軟件使用條款"),

        onBack = onBack

    ) {

        item {

            Card(

                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),

                cornerRadius = 20.dp,

                modifier = Modifier

                    .fillMaxWidth()

                    .padding(horizontal = 20.dp)

            ) {

                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {

                    body.forEach { line ->

                        if (line.isBlank()) {

                            Spacer(modifier = Modifier.height(10.dp))

                        } else if (line.matches(SettingsLegalTexts.HeadingPattern)) {

                            Text(

                                text = line,

                                color = MaterialTheme.colorScheme.onBackground,

                                fontSize = 16.sp,

                                fontWeight = FontWeight.Bold,

                                lineHeight = 22.sp

                            )

                            Spacer(modifier = Modifier.height(6.dp))

                        } else {

                            Text(

                                text = line,

                                color = MaterialTheme.colorScheme.onSurfaceVariant,

                                fontSize = 14.sp,

                                lineHeight = 20.sp

                            )

                        }

                    }

                }

            }

        }

    }

}



@Composable

internal fun PrivacyPolicyScreen(onBack: () -> Unit) {

    val context = LocalContext.current

    val appName = remember { context.getString(R.string.app_name) }

    val body = remember(appName) { SettingsLegalTexts.privacy(appName) }



    SettingsSecondaryPage(

        title = tr("隐私协议", ja = "プライバシーポリシー", en = "Privacy Policy", hk = "隱私協議"),

        onBack = onBack

    ) {

        item {

            Card(

                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),

                cornerRadius = 20.dp,

                modifier = Modifier

                    .fillMaxWidth()

                    .padding(horizontal = 20.dp)

            ) {

                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {

                    body.forEach { line ->

                        if (line.isBlank()) {

                            Spacer(modifier = Modifier.height(10.dp))

                        } else if (line.matches(SettingsLegalTexts.HeadingPattern)) {

                            Text(

                                text = line,

                                color = MaterialTheme.colorScheme.onBackground,

                                fontSize = 16.sp,

                                fontWeight = FontWeight.Bold,

                                lineHeight = 22.sp

                            )

                            Spacer(modifier = Modifier.height(6.dp))

                        } else {

                            Text(

                                text = line,

                                color = MaterialTheme.colorScheme.onSurfaceVariant,

                                fontSize = 14.sp,

                                lineHeight = 20.sp

                            )

                        }

                    }

                }

            }

        }

    }

}
