package com.sennagiapp.mgaide.ui.tools

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.utils.openInExternalBrowser

@Composable
internal fun LinksScreen(onBack: () -> Unit) {
    MgListPage(
        title = tr("相关链接", ja = "関連リンク", en = "Links", hk = "相關連結"),
        onBack = onBack,
    ) {
        LinksContent()
    }
}

fun LazyListScope.LinksContent() {
    val categories = listOf(
        LinkCategory(
            name = "社交媒体",
            items = listOf(
                LinkItem(title = tr("Hanser 微博", ja = "Hanser Weibo", en = "Hanser on Weibo", hk = "Hanser 微博"), url = "https://m.weibo.cn/u/1782536741"),
                LinkItem(
                    title = tr("微博超话", ja = "Weiboスーパートピック", en = "Weibo super topic", hk = "微博超話"),
                    url = "https://m.weibo.cn/p/100808bb3bdea1fba9b8b940c3cb788d3f0aae/super_index"
                ),
                LinkItem(title = tr("Hanser B站", ja = "Hanser Bilibili", en = "Hanser on Bilibili", hk = "Hanser B站"), url = "https://m.bilibili.com/space/11073"),
                LinkItem(title = tr("抖音主页", ja = "Douyinプロフィール", en = "Douyin profile", hk = "抖音主頁"), url = "https://v.douyin.com/6y1kCxC/")
            )
        ),
        LinkCategory(
            name = "直播平台",
            items = listOf(
                LinkItem(
                    title = tr("YY直播间", ja = "YY配信ルーム", en = "YY live room", hk = "YY直播間"),
                    url = "https://www.yy.com/share/i/v2?sharedOid=B1B38CACC1F6A6BEB068BEC2C0643185&sid=25505055&ssid=2682496224&timestamp=1684410&version=8.24.1&edition=1&platform=5&config_id=266&userUid=5396DF6447A2DF8C33BC3040518D349A"
                )
            )
        ),
        LinkCategory(
            name = "音乐平台",
            items = listOf(
                LinkItem(title = tr("网易云", ja = "NetEase Cloud Music", en = "NetEase Cloud", hk = "網易雲"), url = "https://y.music.163.com/m/artist?id=1049179"),
                LinkItem(title = tr("QQ音乐", ja = "QQミュージック", en = "QQ Music", hk = "QQ音樂"), url = "https://y.qq.com/n/ryqq/singer/000c2vQb13oq5I"),
                LinkItem(title = "5Sing", url = "http://5sing.kugou.com/topic/share/user/#/?userid=3658041"),
                LinkItem(title = tr("荔枝FM", ja = "Lizhi FM", en = "Lizhi FM", hk = "荔枝FM"), url = "https://m.lizhi.fm/vod/user/12637445"),
                LinkItem(
                    title = tr("Dizzylab专辑网", ja = "Dizzylab アルバム", en = "Dizzylab albums", hk = "Dizzylab專輯網"),
                    url = "https://www.dizzylab.net/l/%E6%86%A8%E5%8E%9A%E7%9A%84%E5%8E%82%E7%89%8C/"
                )
            )
        ),
        LinkCategory(
            name = "资料百科",
            items = listOf(
                LinkItem(title = tr("萌娘百科", ja = "萌娘百科", en = "Moegirlpedia", hk = "萌娘百科"), url = "https://mzh.moegirl.org.cn/Hanser"),
                LinkItem(title = tr("360百科", ja = "360百科", en = "360 Baike", hk = "360百科"), url = "https://m.baike.so.com/doc/7730832-8004927.html")
            )
        ),
        LinkCategory(
            name = "其他",
            items = listOf(
                LinkItem(title = tr("中配银魂", ja = "銀魂 中国語吹替", en = "Gintama (CN dub)", hk = "中配銀魂"), url = "https://hanser.fun/zpyh/")
            )
        )
    )

    categories.forEach { category ->
        item(key = "category_${category.name}") {
            Text(
                text = linkCategoryLabel(category.name),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 0.dp)
            )
        }
        items(items = category.items, key = { it.url }) { link ->
            val context = LocalContext.current
            ToolExternalLinkCard(
                displayText = link.title,
                url = link.url,
                onClick = {
                    val trimmed = link.url.trim()
                    if (trimmed.isBlank()) return@ToolExternalLinkCard
                    val normalized =
                        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) trimmed else "https://$trimmed"
                    openInExternalBrowser(context, normalized)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )
        }
    }
}

private data class LinkCategory(val name: String, val items: List<LinkItem>)

private data class LinkItem(
    val title: String,
    val url: String
)

/**
 * 链接分类名 → 显示文案。
 * 分类名同时是 LazyColumn 的 key（`category_${name}`），保持中文原值不动。
 */
private fun linkCategoryLabel(key: String): String = when (key) {
    "社交媒体" -> tr("社交媒体", ja = "SNS", en = "Social", hk = "社群媒體")
    "直播平台" -> tr("直播平台", ja = "配信プラットフォーム", en = "Streaming", hk = "直播平台")
    "音乐平台" -> tr("音乐平台", ja = "音楽プラットフォーム", en = "Music", hk = "音樂平台")
    "资料百科" -> tr("资料百科", ja = "資料百科", en = "Reference", hk = "資料百科")
    "其他" -> tr("其他", ja = "その他", en = "Other", hk = "其他")
    else -> key
}
