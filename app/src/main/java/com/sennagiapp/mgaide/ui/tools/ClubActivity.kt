package com.sennagiapp.mgaide.ui.tools

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.shape.RoundedCornerShape
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.material3.*
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.utils.openInExternalBrowser

@Composable
internal fun ClubScreen(onBack: () -> Unit) {
    MgListPage(
        title = tr("毛怪俱乐部", ja = "MGクラブ", en = "MG Club", hk = "毛怪俱樂部"),
        onBack = onBack,
    ) {
        ClubContent()
    }
}

fun LazyListScope.ClubContent() {
    item {
        Card(
            colors = CardDefaults.defaultColors(color = Color.Transparent),
            cornerRadius = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .padding(horizontal = 20.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.club),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }

    item {
        InfoCard(
            title = tr("关于毛怪俱乐部", ja = "MGクラブについて", en = "About MG Club", hk = "關於毛怪俱樂部"),
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            InfoLine(
                title = tr("简介", ja = "概要", en = "About", hk = "簡介"),
                value = tr(
                    "由Hanser直播弹幕组组织，是一群喜欢听憨唱歌的毛怪。主业看直播，兼职刷弹幕，摸鱼做网站(现在还有App了)，偶尔发视频。",
                    ja = "Hanserの配信弾幕チームが運営する、ハンの歌を聴くのが好きな毛怪たちの集まり。本業は配信視聴、副業は弾幕、片手間にサイト運営（今はアプリも）、たまに動画投稿。",
                    en = "Run by Hanser's stream danmaku team — a group of MaoGuai who love hearing Han sing. Main job: watch streams. Side gig: post danmaku. Dabbling: run a website (now an app too), occasionally upload videos.",
                    hk = "由Hanser直播彈幕組組織，是一群喜歡聽憨唱歌的毛怪。主業看直播，兼職刷彈幕，摸魚做網站（現在還有App了），偶爾發視頻。",
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
            InfoLine(
                title = tr("文字转播组", ja = "文字実況チーム", en = "Live text team", hk = "文字轉播組"),
                value = tr(
                    "文字转播组，全名毛怪文字转播无障碍志愿服务组织，于2021年元旦正式挂牌成立，是一群立足以文字记录下直播内容的乐于奉献的毛怪群体。该组的前身为记录组，历经一年的架构重组和内容结构重构而成，文字转播组致力于尽可能还原直播时的内容，方便来不及看直播的各位毛怪们能快速的浏览完整场直播的精彩片段，方便切片man快速根据内容来定位相对应的时间坐标来产出切片。截止目前，文字转播组已经收获大量的用户好评反馈。\n文字转播内容主要会在以下三处进行更新：毛怪俱乐部APP的发现下的直播记录，毛怪俱乐部网站下的直播记录下，每次直播结束的Hanser直播高能精剪的动态下最后，如果对于文字转播组工作有任何的意见或者建议请发送邮件到lztjike@qq.com，每一条意见我们都会认真阅读并且加以考虑。\n\n——我可能是个假极客",
                    ja = "文字実況チーム（正式名称：毛怪文字実況アクセシビリティ支援組織）は2021年元日に発足しました。配信内容を文字で記録することを軸に活動する有志の毛怪たちの集まりです。前身は記録チームで、一年かけて体制と構成を作り直して現在の形になりました。配信をリアルタイムで見られない人でも見どころを素早く追えるよう、できるだけ配信内容を再現することを目指しています。切り抜き職人が時間軸を特定しやすいように、という狙いもあります。これまで多くの好意的なフィードバックをいただいています。\n文字実況は主に次の3か所で更新されます：MGクラブアプリの「発見」内の配信記録、MGクラブ公式サイトの配信記録、そして各配信終了後の「Hanser直播高能精剪」の投稿。最後に、文字実況チームの活動へのご意見・ご提案は lztjike@qq.com までお送りください。すべて拝読し、検討いたします。\n\n——たぶん偽エンジニア",
                    en = "The live text team (full name: MaoGuai Live Text Accessibility Volunteer Organization) was officially founded on New Year's Day 2021. It is a group of devoted MaoGuai who record stream content in text. Its predecessor was the recording team, rebuilt over a year of restructuring. The team aims to reproduce each stream as faithfully as possible, so MaoGuai who missed it can skim the highlights quickly — and so clippers can locate the right timestamps. Feedback from users has been overwhelmingly positive.\nLive text is published in three places: the stream records under Discover in the MG Club app, the records on the MG Club website, and the post for each Hanser highlight clip after a stream ends. Finally, send any comments or suggestions about the team to lztjike@qq.com — we read and consider every one.\n\n——Probably a fake geek",
                    hk = "文字轉播組，全名毛怪文字轉播無障礙志願服務組織，於2021年元旦正式掛牌成立，是一群立足以文字記錄下直播內容的樂於奉獻的毛怪群體。該組的前身為記錄組，歷經一年的架構重組和內容結構重構而成，文字轉播組致力於盡可能還原直播時的內容，方便來不及看直播的各位毛怪們能快速的瀏覽完整場直播的精彩片段，方便切片man快速根據內容來定位相對應的時間座標來產出切片。截止目前，文字轉播組已經收穫大量的用戶好評回饋。\n文字轉播內容主要會在以下三處進行更新：毛怪俱樂部APP的發現下的直播記錄，毛怪俱樂部網站下的直播記錄下，每次直播結束的Hanser直播高能精剪的動態下最後，如果對於文字轉播組工作有任何的意見或者建議請發送郵件到lztjike@qq.com，每一條意見我們都會認真閱讀並且加以考慮。\n\n——我可能是個假極客",
                ),
                selectableValue = true
            )
            Spacer(modifier = Modifier.height(12.dp))
            InfoLine(
                title = tr("建议", ja = "おすすめ", en = "Suggestions", hk = "建議"),
                value = tr(
                    "可以去b站关注他们呀。什么漫展啊，演唱会啊，专辑之类的，他们都掌握着第一手消息。每个月，甚至于每个周都会有专栏整理这以来的动态(月刊周刊)。总之，想要及时了解憨的各种动态，关注他们准没错。",
                    ja = "B站で彼らをフォローしてみてください。イベントやライブ、アルバムなどの一次情報は彼らが握っています。毎月、甚至は毎週、その間の動きをまとめたコラム（月刊・週刊）も出ています。とにかく、ハンの動向をいち早く知りたいならフォローしておくのが確実です。",
                    en = "Follow them on Bilibili — they have first-hand news on conventions, concerts, albums and more. They also post a monthly (sometimes weekly) roundup column. In short, if you want Hanser updates fast, following them is the safe bet.",
                    hk = "可以去b站關注他們呀。什麼漫展啊，演唱會啊，專輯之類的，他們都掌握著第一手消息。每個月，甚至於每個周都會有專欄整理這以來的動態（月刊週刊）。總之，想要及時了解憨的各種動態，關注他們準沒錯。",
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
            InfoLine(
                title = tr("区分", ja = "区別", en = "Clarification", hk = "區分"),
                value = tr(
                    "毛怪助手并非官方产物，毛怪俱乐部是官方的人(弹幕组)建立，毛怪助手是由我(民间毛怪)自制，两者没有任何联系，请不要搞混了。同时也请少在官方的群、频道、毛吧里过多讨论毛怪助手，毛怪助手内有许多东西(如野生群聊宣传)是毛怪俱乐部里的禁止事项。虽然这是由我个人提出的建议，但过多议论可能会引起不好的影响(或许?)，所以能少点讨论就少点讨论。",
                    ja = "毛怪助手は公式のものではありません。MGクラブは公式側（弾幕チーム）が立ち上げたもので、毛怪助手は私（一民間の毛怪）が自作しています。両者に関連は一切ないので、混同しないでください。また、公式のグループ・チャンネル・掲示板で毛怪助手について多く語るのは控えめにお願いします。毛怪助手には（野良グループの宣伝など）MGクラブでは禁止されている要素も含まれています。あくまで私個人の提案ですが、話題にしすぎると良くない影響が出るかもしれません（たぶん？）。なので、議論は少なめに。",
                    en = "MaoGuai Assistant is not an official product. MG Club was founded by the official side (the danmaku team); MaoGuai Assistant is my own work as a private MaoGuai. The two are unrelated — please don't confuse them. Also, please avoid discussing MaoGuai Assistant too much in official groups, channels, or forums; some of what it offers (such as promoting unofficial groups) is prohibited in MG Club. This is only my personal suggestion, but over-discussing it might cause trouble (maybe?). So, less is better.",
                    hk = "毛怪助手並非官方產物，毛怪俱樂部是官方的人（彈幕組）建立，毛怪助手是由我（民間毛怪）自製，兩者沒有任何聯繫，請不要搞混了。同時也請少在官方的群、頻道、毛吧裡過多討論毛怪助手，毛怪助手內有許多東西（如野生群聊宣傳）是毛怪俱樂部裡的禁止事項。雖然這是由我個人提出的建議，但過多議論可能會引起不好的影響（或許？），所以能少點討論就少點討論。",
                )
            )
        }
    }

    item {
        val context = LocalContext.current
        ToolExternalLinkCard(
            displayText = tr("前往 2550505.com 查看更多", ja = "2550505.com で続きを見る", en = "See more at 2550505.com", hk = "前往 2550505.com 查看更多"),
            url = "2550505.com",
            onClick = {
                val trimmed = "2550505.com".trim()
                if (trimmed.isBlank()) return@ToolExternalLinkCard
                val normalized =
                    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
                openInExternalBrowser(context, normalized)
            },
            trailingContent = {
                JoinButton(
                    enabled = false,
                    onClick = {}
                )
            },
            modifier = Modifier.padding(horizontal = 20.dp)
        )
    }
}

@Composable
private fun InfoCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun InfoLine(
    title: String,
    value: String,
    selectableValue: Boolean = false
) {
    Text(
        text = title,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(modifier = Modifier.height(4.dp))
    if (selectableValue) {
        SelectionContainer {
            Text(
                text = value,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        Text(
            text = value,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
