package com.sennagiapp.mgaide.ui.tools

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.google.gson.JsonParser
import com.sennagiapp.mgaide.ui.i18n.AppLang
import com.sennagiapp.mgaide.ui.i18n.AppLanguage
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.utils.openInExternalBrowser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import com.sennagiapp.mgaide.data.network.AppHttp

@Composable
internal fun WikiScreen(onBack: () -> Unit) {
    MgListPage(
        title = tr("百科", ja = "百科事典", en = "Wiki", hk = "百科"),
        onBack = onBack,
    ) {
        WikiContent()
    }
}

fun LazyListScope.WikiContent() {
    item {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                colors = CardDefaults.defaultColors(color = Color.Transparent),
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.hanser_chi),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Text(
                text = tr("画师：HCI", ja = "イラスト：HCI", en = "Art by HCI", hk = "畫師：HCI"),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }

    item {
        InfoCard(
            title = tr("简要信息", ja = "基本情報", en = "Overview", hk = "簡要資訊"),
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            InfoLine(title = tr("本名", ja = "本名", en = "Real name", hk = "本名"), value = "Hanser\nwork > worker\nhandsome > hanser")
            Spacer(modifier = Modifier.height(12.dp))
            InfoLine(
                title = tr("别名", ja = "別名", en = "Aliases", hk = "別名"),
                value = tr(
                    "小天使、憨八嘎、憨色、烤箱、陈小只、黑道千金、著名作词人、陈阿姨(会被小天使心里骂傻逼的",
                    ja = "小天使、ハンバガ、ハンセ、オーブン、陳小只、黒道千金、著名作詞家、陳阿姨（呼ぶと心の中で罵られる）",
                    en = "Little Angel, Hanbaga, Hanse, Oven, Chen Xiaozhi, Yakuza Princess, Famous Lyricist, Aunt Chen (call her that and you get cursed out in her head)",
                    hk = "小天使、憨八嘎、憨色、烤箱、陳小隻、黑道千金、著名作詞人、陳阿姨（會被小天使心裡罵傻逼的",
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
            InfoLine(title = tr("特征", ja = "特徴", en = "Traits", hk = "特徵"), value = tr("棕发，Doge安全裤", ja = "茶髪、Doge柄の安全パンツ", en = "Brown hair, Doge safety shorts", hk = "棕髮，Doge安全褲"))
            Spacer(modifier = Modifier.height(12.dp))
            InfoLine(title = tr("身高", ja = "身長", en = "Height", hk = "身高"), value = "155.5")
            Spacer(modifier = Modifier.height(12.dp))
            InfoLine(title = tr("生日", ja = "誕生日", en = "Birthday", hk = "生日"), value = "1992.5.15")
            Spacer(modifier = Modifier.height(12.dp))
            InfoLine(
                title = tr("职业", ja = "職業", en = "Occupation", hk = "職業"),
                value = tr("配音/唱见/直播", ja = "声優／歌い手／配信者", en = "Voice actor / Singer / Streamer", hk = "配音／唱見／直播")
            )
            Spacer(modifier = Modifier.height(12.dp))
            InfoLine(
                title = tr("籍贯", ja = "出身地", en = "Hometown", hk = "籍貫"),
                value = tr("江西抚州(现居厦门)", ja = "江西省撫州（現在は厦門在住）", en = "Fuzhou, Jiangxi (now in Xiamen)", hk = "江西撫州（現居廈門）")
            )
            Spacer(modifier = Modifier.height(12.dp))
            InfoLine(
                title = tr("粉丝昵称 及 缘由", ja = "ファンネームと由来", en = "Fan name & origin", hk = "粉絲暱稱 及 緣由"),
                value = tr(
                    "毛怪 hanser直播中提到每个人的肚子上是否都有一条线。粉丝发问：难道不是一条毛吗？被吐槽是毛怪，然后这个称呼就成为了粉丝昵称。",
                    ja = "毛怪。hanserが配信で「誰の腹にも一本線が入っているのか」と話題にしたとき、ファンが「一本の毛じゃないの？」と返し、「毛怪」とツッコまれたのが始まりで、そのままファンネームになりました。",
                    en = "MaoGuai. In a stream Hanser wondered whether everyone has a line across their belly. A fan asked, \"Isn't it a single hair?\" — and got called a MaoGuai (fur monster). The nickname stuck as the fan name.",
                    hk = "毛怪 hanser直播中提到每個人的肚子上是否都有一條線。粉絲發問：難道不是一條毛嗎？被吐槽是毛怪，然後這個稱呼就成為了粉絲暱稱。",
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
            LiveFollowerInfoLine()
        }
    }

    item {
        InfoCard(
            title = tr("直播", ja = "配信", en = "Streaming", hk = "直播"),
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            InfoLine(
                title = tr("时间", ja = "時間", en = "Schedule", hk = "時間"),
                value = tr("原: 周一、三、五\n现: 每月保底一次", ja = "以前: 月・水・金\n現在: 毎月最低1回", en = "Before: Mon/Wed/Fri\nNow: at least once a month", hk = "原: 週一、三、五\n現: 每月保底一次")
            )
            Spacer(modifier = Modifier.height(12.dp))
            InfoLine(
                title = tr("积分", ja = "ポイント", en = "Points", hk = "積分"),
                value = tr(
                    "下载毛怪俱乐部，置顶帖有得分介绍，可用于兑换周边",
                    ja = "MGクラブをダウンロード。固定トップ記事に獲得方法の説明があり、グッズ交換に使えます",
                    en = "Download MG Club; the pinned post explains how to earn points, which can be redeemed for merch",
                    hk = "下載毛怪俱樂部，置頂帖有得分介紹，可用於兌換周邊",
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
            InfoLine(
                title = tr("投稿邮箱", ja = "投稿メール", en = "Submission email", hk = "投稿信箱"),
                value = "1975921083@qq.com",
                selectableValue = true
            )
            Spacer(modifier = Modifier.height(12.dp))
            InfoLine(
                title = tr("回看", ja = "アーカイブ", en = "Replays", hk = "回看"),
                value = listOf(
                    "2017.10.29 - 2018.03.02",
                    "bilibili @Rayzggz",
                    "",
                    "2018.03.02 - " + tr("至今", ja = "現在", en = "now", hk = "至今"),
                    "bilibili @hanser的aisaka",
                    "",
                    "2018.10.21 - " + tr("至今", ja = "現在", en = "now", hk = "至今"),
                    "bilibili @Hanser直播高能精剪",
                ).joinToString("\n")
            )
        }
    }

    item {
        val context = LocalContext.current
        ToolExternalLinkCard(
            displayText = tr("前往 mzh.moegirl.org.cn/Hanser 查看更多", ja = "mzh.moegirl.org.cn/Hanser で続きを見る", en = "See more at mzh.moegirl.org.cn/Hanser", hk = "前往 mzh.moegirl.org.cn/Hanser 查看更多"),
            url = "https://mzh.moegirl.org.cn/Hanser",
            onClick = {
                val trimmed = "https://mzh.moegirl.org.cn/Hanser".trim()
                if (trimmed.isBlank()) return@ToolExternalLinkCard
                val normalized =
                    if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
                openInExternalBrowser(context, normalized)
            },
            trailingContent = {
                JoinButton(
                    enabled = false,
                    onClick = {},
                    modifier = Modifier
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

/** Hanser 的哔哩哔哩 UID（与 B站直播监听 默认 UID 一致）。 */
private const val HANSER_BILI_UID = 11073L

@Composable
private fun LiveFollowerInfoLine() {
    var followerCount by remember { mutableLongStateOf(-1L) }
    var loadFailed by remember { mutableStateOf(false) }
    var refreshTick by remember { mutableLongStateOf(0L) }
    val httpClient = remember { AppHttp.client }

    LaunchedEffect(refreshTick) {
        followerCount = -1L
        loadFailed = false
        val count = withContext(Dispatchers.IO) {
            runCatching { fetchBiliFollowerCount(httpClient, HANSER_BILI_UID) }.getOrNull()
        }
        if (count != null) {
            followerCount = count
        } else {
            loadFailed = true
        }
    }

    Text(
        text = tr("实时粉丝数", ja = "リアルタイムフォロワー数", en = "Live follower count", hk = "即時粉絲數"),
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = when {
            followerCount >= 0L -> formatFollowerText(followerCount)
            loadFailed -> tr("获取失败，点按重试", ja = "取得に失敗、タップで再試行", en = "Failed to load, tap to retry", hk = "獲取失敗，點按重試")
            else -> tr("获取中...", ja = "取得中...", en = "Loading...", hk = "獲取中...")
        },
        fontSize = 13.sp,
        color = if (loadFailed && followerCount < 0L) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = Modifier
            .fillMaxWidth()
            .let { m ->
                if (loadFailed && followerCount < 0L) {
                    m.clickable { refreshTick++ }
                } else {
                    m
                }
            }
    )
}

/** 调用哔哩哔哩 relation/stat 接口获取粉丝数。必须在 IO 线程调用。 */
private fun fetchBiliFollowerCount(client: OkHttpClient, uid: Long): Long? {
    val url = "https://api.bilibili.com/x/relation/stat?vmid=$uid"
    val request = Request.Builder()
        .url(url)
        .header("User-Agent", "Mozilla/5.0 (Linux; Android; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36")
        .header("Referer", "https://space.bilibili.com/$uid")
        .get()
        .build()
    val raw = client.newCall(request).execute().use { response ->
        if (!response.isSuccessful) return null
        response.body?.string().orEmpty()
    }.trim()
    if (raw.isBlank()) return null
    val root = runCatching { JsonParser().parse(raw) }.getOrNull()
        ?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
    val code = root.get("code")?.takeIf { it.isJsonPrimitive }?.asInt
    if (code != 0) return null
    val data = root.get("data")?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
    return data.get("follower")?.takeIf { it.isJsonPrimitive }?.asLong
}

/**
 * 把粉丝数格式化成展示文本。
 *
 * 中文/粤语沿用「512.6万粉丝（5,126,246）」的习惯；日英没有「万」这个量级，
 * 换成 K/M 缩写（日文同样用 K/M，比强行套「万」好读）。
 */
private fun formatFollowerText(count: Long): String {
    val exact = String.format(Locale.CHINA, "%,d", count)
    return when (AppLanguage.resolved) {
        AppLang.JA -> "${compactCount(count)}フォロワー（$exact）"
        AppLang.EN -> "${compactCount(count)} followers ($exact)"
        else -> {
            val wan = count / 10_000.0
            val wanText = if (wan >= 100.0) {
                String.format(Locale.CHINA, "%.0f万", wan)
            } else {
                String.format(Locale.CHINA, "%.1f万", wan)
            }
            "${wanText}粉丝（$exact）"
        }
    }
}

/** 1234567 → 1.2M / 51263 → 51.3K（日英用）。 */
private fun compactCount(count: Long): String = when {
    count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0)
    count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0)
    else -> count.toString()
}
