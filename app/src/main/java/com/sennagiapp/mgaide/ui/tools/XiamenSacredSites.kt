package com.sennagiapp.mgaide.ui.tools

import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Store
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.icon.MiuixIcons
import com.sennagiapp.mgaide.ui.theme.MgaideIcons
import top.yukonga.miuix.kmp.utils.overScrollHorizontal
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurBlendMode
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.zIndex
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.*
import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import com.sennagiapp.mgaide.ui.components.bounceOverscroll
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.sennagiapp.mgaide.ui.home.HomeSkeleton
import com.sennagiapp.mgaide.ui.components.SecondaryPageContentTopPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHeight
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarHorizontalPadding
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconButtonSize
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarIconSize
import com.sennagiapp.mgaide.ui.components.SecondaryTopBarTitleFontSize
import com.sennagiapp.mgaide.ui.components.MgGlassTabRow
import com.sennagiapp.mgaide.ui.components.XiamenDishCard
import com.sennagiapp.mgaide.ui.home.TemplateActionSheet
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import com.sennagiapp.mgaide.ui.theme.resolveAppBackgroundArgb
import java.io.ByteArrayInputStream
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import com.sennagiapp.mgaide.data.model.DishItem
import com.sennagiapp.mgaide.data.model.SnackItem
import com.sennagiapp.mgaide.data.model.PriceItem
import com.sennagiapp.mgaide.data.model.NavLink
import com.sennagiapp.mgaide.data.model.XiamenMarkedStore
import com.sennagiapp.mgaide.ui.home.LocalTemplateActionSheetDismiss
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.MiuixIndication
import com.sennagiapp.mgaide.ui.home.openMediaViewer
import com.sennagiapp.mgaide.data.local.AppJson

internal data class GuideSection(val name: String, val content: String)
internal data class SacredSpot(
    val timestamp: String,
    val author: String,
    val imageUrl: String,
    val navUri: String
)

internal fun isPlaceholderStore(item: DishItem): Boolean {
    if (item.kind != null) return false
    if (item.imageUrl.isNotBlank()) return false
    if (item.images.isNotEmpty()) return false
    if (item.intro.isNotBlank()) return false
    if (item.address.isNotBlank()) return false
    if (item.navLinks.isNotEmpty()) return false
    if (item.prices.isNotEmpty()) return false
    if (item.phones.isNotEmpty()) return false
    return true
}

internal sealed interface SacredSiteItem {
    data class Text(val text: String, val sizeSp: Int) : SacredSiteItem
    data class ImageRow(val urls: List<String>) : SacredSiteItem
}

internal const val SACRED_SITE_ORIGINAL_POST_URL = "https://2550505.com/post/266737"
internal const val SACRED_SITE_MAP_IMAGE_URL = "https://cdn.lightxi.com/cloudreve/uploads/2025/07/23/DLBrZaGW_ydxmcm.webp"
internal const val SACRED_SITE_MAP_FOLDER_URI =
    "amapuri://ajx_favorites/folder?data=%7B%22ugcId%22%3A%2206701934260186302001%22%2C%22forceCustom%22%3Atrue%2C%22pathId%22%3A6%7D&page_type=amap_common_landing&page_url=https://guinness.autonavi.com/activity/2020CommonLanding/index.html&container=default&share_type=image&share_from=favorites_FavoriteFolder&share_from_type=AJX&share_channelSpm=amap.28986168.call.call_amap&o_b_p=%7B%22call_log_id%22%3A%22call_native_page_default%22%7D&call_type=schema"
internal const val SACRED_SITE_NAV_URI_0140 =
    "amapuri://route/plan?strategy=0&dev=0&dlat=24.43874731235599&dlon=118.0873994529247&dname=%E7%A6%8F%E5%BB%BA%E7%9C%81%E5%8E%A6%E9%97%A8%E5%B8%82%E6%80%9D%E6%98%8E%E5%8C%BA%E6%B2%99%E5%9D%A1%E5%B0%BE22%E5%8F%B7"
internal const val SACRED_SITE_NAV_URI_0210 =
    "amapuri://viewMap?lat=24.438722893413217&lon=118.06430295109746&poiname=%E7%A6%8F%E5%BB%BA%E7%9C%81%E5%8E%A6%E9%97%A8%E5%B8%82%E6%80%9D%E6%98%8E%E5%8C%BA%E9%BC%93%E5%A3%B0%E8%B7%AF5%E5%8F%B7&dev=0"

internal const val SACRED_SITE_REGION_LUA_GZIP_BASE64 =
    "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"

/**
 * 鼓浪屿攻略正文。
 *
 * ⚠️ 必须是**函数**而不是顶层 `val`：顶层 `val` 只在类加载期求值一次，
 * 那时 `AppLanguage.resolved` 还没定，`tr()` 会永远返回简中。
 */
internal fun gulangyuSections(): List<GuideSection> = listOf(
    GuideSection(
        tr("📌 前言", ja = "📌 はじめに", en = "📌 Intro", hk = "📌 前言"),
        tr(
            "更新于 2025.8.2\n很多人顾虑鼓浪屿到底值不值得去，但其实四个字就能说清楚：来都来了。\n它适合爱逛景的人，这里不太适合吃，回厦门岛内会比较值。然后岛上也没有太多载具，基本靠腿，虽然也能坐坐观光车，一般还是做好全程徒步的准备吧。",
            ja = "2025.8.2 更新\nコロンス島に行く価値があるか迷う人が多いですが、結論は一言で済みます——せっかく来たんだから。\n景色を眺めるのが好きな人向けで、食べ歩きにはあまり向きません。食事はアモイ島内に戻ったほうが確実です。島内に乗り物はほとんどなく基本徒歩、観光車もありますが、全行程歩く前提で計画を。",
            en = "Updated 2025.8.2\nMany people wonder whether Gulangyu is worth it. Four words settle it: you're already here.\nIt suits people who like scenery, not eating — you'll do better back on Xiamen Island. There's little transport on the island, so it's mostly on foot; sightseeing carts exist, but plan on walking the whole way.",
            hk = "更新於 2025.8.2\n很多人顧慮鼓浪嶼到底值不值得去，但其實四個字就能說清楚：來都來了。\n它適合愛逛景的人，這裡不太適合吃，回廈門島內會比較值。然後島上也冇太多載具，基本靠腿，雖然都能坐坐觀光車，一般還是做好全程徒步的準備吧。",
        ),
    ),
    GuideSection(
        tr("🧳 出发前", ja = "🧳 出発前", en = "🧳 Before you go", hk = "🧳 出發前"),
        tr(
            "买船票、买零食和水(别太重了)、身份证\n鼓浪屿核心景点 小程序进行学生认证(如果你是学生)",
            ja = "船券・軽食と水（重すぎないように）・身分証を用意\n「鼓浪嶼核心景点」ミニアプリで学生認証を（学生なら）",
            en = "Buy ferry tickets, snacks and water (keep it light), bring your ID\nVerify student status in the \"Gulangyu Core Attractions\" mini program (if you are one)",
            hk = "買船票、買零食和水(別太重了)、身份證\n鼓浪嶼核心景點 小程序進行學生認證(如果你是學生)",
        ),
    ),
    GuideSection(
        tr("🎫 船票选购", ja = "🎫 船券の購入", en = "🎫 Ferry tickets", hk = "🎫 船票選購"),
        tr(
            "提前一周买\n唯一购票小程序: 屿见厦门(微信/支付宝 都行)\n出发码头: 推荐 东渡客码头(原厦鼓码头)\n到达码头: 按自己行程选择\n怎么回去：看好码头写的时间段点即可，能过夜，早上下午晚上凌晨都有船。但也请规划好时间，每个时间段开发的码头不一样，18点后只能走 三丘田 回到 轮渡码头\n船票买35的就行，据了解80的体验过并没差别",
            ja = "1週間前に購入\n購入は「屿见厦门」ミニアプリのみ（WeChat/Alipay どちらも可）\n出発桟橋：東渡客碼頭（旧厦鼓碼頭）を推奨\n到着桟橋：旅程に合わせて選択\n帰り方：桟橋に書かれた時間帯を確認して乗るだけ。宿泊可、朝・昼・夜・深夜いずれも便あり。ただし時間帯ごとに使える桟橋が違うので計画を。18時以降は三丘田から輪渡碼頭のみ\n船券は35元ので十分。80元でも体験に差はないとのこと",
            en = "Buy a week ahead\nThe only ticket mini program: 屿见厦门 (WeChat or Alipay)\nDeparture pier: 东渡客码头 (formerly 厦鼓码头) recommended\nArrival pier: pick by your itinerary\nGetting back: just watch the time slots printed at the pier — overnight stays are fine, boats run morning, afternoon, evening and late night. Do plan ahead: each slot uses a different pier, and after 18:00 only 三丘田 returns to 轮渡码头\nThe 35-yuan ticket is enough; the 80-yuan one reportedly feels no different",
            hk = "提前一週買\n唯一購票小程序: 嶼見廈門(微信/支付寶 都行)\n出發碼頭: 推薦 東渡客碼頭(原廈鼓碼頭)\n到達碼頭: 按自己行程選擇\n點回去：看好碼頭寫的時間段點即可，能過夜，朝早下晝夜晚凌晨都有船。但也請規劃好時間，每個時間段開放的碼頭不一樣，18點後只能走 三丘田 回到 輪渡碼頭\n船票買35的就行，據了解80的體驗過並冇差別",
        ),
    ),
    GuideSection(
        tr("🏛️ 景点", ja = "🏛️ 観光スポット", en = "🏛️ Attractions", hk = "🏛️ 景點"),
        tr(
            "不急着买票，随时可买\n学生半价\n购票小程序：鼓浪屿核心景点\n都可以去，日光岩的话比较建议第一批坐船然后速通，免得后续太多人\n景点尽早去，下午四点会陆续闭馆\n有些免费展馆需要提前一天预约，请在出发前做好充足准备",
            ja = "券は急がず、いつでも買える\n学生は半額\n購入ミニアプリ：「鼓浪嶼核心景点」\nどこも行けるが、日光岩は始発便で行ってさっと回るのがおすすめ（後は混む）\n観光スポットは早めに。16時以降順次閉館\n無料館は前日予約が必要な場合あり。出発前に準備を",
            en = "No rush on tickets — buy anytime\nHalf price for students\nTicket mini program: 鼓浪屿核心景点\nAll are visitable; for 日光岩 take the first boat and speed-run it before the crowds\nGo early — sites close progressively from 16:00\nSome free museums need a one-day-ahead booking, so prepare before you leave",
            hk = "唔急買票，隨時可買\n學生半價\n購票小程序：鼓浪嶼核心景點\n都可以去，日光岩的話比較建議第一批坐船然後速通，免得後續太多人\n景點盡早去，下晝四點會陸續閉館\n有些免費展館需要提前一日預約，請在出發前做好充足準備",
        ),
    ),
    GuideSection(
        tr("🚌 观光车", ja = "🚌 観光車", en = "🚌 Sightseeing cart", hk = "🚌 觀光車"),
        tr(
            "价格\n三丘田码头环岛 50元\n三丘田 - 内厝澳 20元\n三丘田 - 鼓浪别墅 30元\n三丘田 - 菽庄花园 40元\n顺序\n三丘田 - 燕尾山公园 - 内厝澳 - 鼓浪别墅 - 菽庄花园 - 三丘田\n提示\n1.运营时间：9:00 - 18:00\n2.身高1.2以下免费、1.2-1.4半价、1.4以上全票\n3.车票当日有效",
            ja = "料金\n三丘田碼頭 島内一周 50元\n三丘田 - 内厝澳 20元\n三丘田 - 鼓浪別墅 30元\n三丘田 - 菽庄花園 40元\n順路\n三丘田 - 燕尾山公園 - 内厝澳 - 鼓浪別墅 - 菽庄花園 - 三丘田\n注意\n1.運行時間：9:00 - 18:00\n2.身長1.2m未満無料、1.2-1.4m半額、1.4m以上全額\n3.乗車券は当日限り有効",
            en = "Fares\n三丘田 pier island loop 50 yuan\n三丘田 – 内厝澳 20 yuan\n三丘田 – 鼓浪别墅 30 yuan\n三丘田 – 菽庄花园 40 yuan\nRoute order\n三丘田 – 燕尾山公园 – 内厝澳 – 鼓浪别墅 – 菽庄花园 – 三丘田\nNotes\n1. Hours: 9:00–18:00\n2. Free under 1.2 m, half price 1.2–1.4 m, full fare above 1.4 m\n3. Ticket valid for the day only",
            hk = "價格\n三丘田碼頭環島 50元\n三丘田 - 內厝澳 20元\n三丘田 - 鼓浪別墅 30元\n三丘田 - 菽莊花園 40元\n順序\n三丘田 - 燕尾山公園 - 內厝澳 - 鼓浪別墅 - 菽莊花園 - 三丘田\n提示\n1.營運時間：9:00 - 18:00\n2.身高1.2以下免費、1.2-1.4半價、1.4以上全票\n3.車票當日有效",
        ),
    ),
    GuideSection(
        tr("🍜 吃喝", ja = "🍜 食事", en = "🍜 Food", hk = "🍜 吃喝"),
        tr(
            "实在想在岛上吃的，可以往鼓浪屿内部走走，外围那圈比较贵，里面那些价格还算可以，作为景区来说",
            ja = "どうしても島内で食べたいなら、奥へ入るほど安い。外周りは高めだが、内側は観光地としては許容範囲",
            en = "If you really want to eat on the island, head inland — the outer ring is pricey, while the inner streets are fair for a tourist spot",
            hk = "實在想在島上吃的，可以往鼓浪嶼內部走走，外圍那圈比較貴，裡面那些價格還算可以，作為景區來說",
        ),
    ),
    GuideSection(
        tr("📸 《一道厦门》同款", ja = "📸 『一道廈門』の同アングル", en = "📸 \"A Xiamen Journey\" spots", hk = "📸 《一道廈門》同款"),
        tr(
            "提醒你岛上能拍到憨同款照片，具体机位请在 毛怪助手－厦门－特供服务－圣地巡游 中查看",
            ja = "島内でハンと同じアングルの写真が撮れます。具体的な撮影位置は MG アシスタント－アモイ－特供サービス－聖地巡遊 で確認を",
            en = "You can shoot the same angles as Hanser on the island — exact camera spots are in MGAide › Xiamen › Exclusive services › Location tour",
            hk = "提醒你島上能拍到憨同款照片，具體機位請在 毛怪助手－廈門－特供服務－聖地巡遊 中查看",
        ),
    ),
    GuideSection(
        tr("💡 其他建议", ja = "💡 その他のアドバイス", en = "💡 Other tips", hk = "💡 其他建議"),
        tr(
            "1.不建议在鼓浪屿进行 除景点外 的 消费\n2.以前猫多，现在应该是少了，居民楼那边偶儿能看到\n3.我觉得不要在岛上的 六意 便利店买东西，岛上还有别的，罗森都比它便宜",
            ja = "1.コロンス島では観光スポット以外での消費は控えめに\n2.以前は猫が多かったが今は減ったはず。住民棟のあたりでたまに見かける\n3.島内の 六意 コンビニでは買わないほうがいい。他にも店はあり、ローソンのほうが安い",
            en = "1. Avoid spending on anything but attractions while on Gulangyu\n2. There used to be many cats; fewer now, occasionally seen near the residential blocks\n3. Skip the 六意 convenience stores on the island — there are others, and Lawson is cheaper",
            hk = "1.唔建議在鼓浪嶼進行 除景點外 的 消費\n2.以前貓多，現在應該係少了，居民樓那邊偶爾能看到\n3.我覺得唔好在島上的 六意 便利店買嘢，島上仲有別的，羅森都比它便宜",
        ),
    ),
)

internal val sacredSpots = listOf(
    SacredSpot(
        timestamp = "1:40",
        author = "Photo by Hanser",
        imageUrl = "https://cdn.lightxi.com/cloudreve/uploads/2025/06/22/dsC8pMuy_1m40s_part.jpg",
        navUri = SACRED_SITE_NAV_URI_0210
    ),
    SacredSpot(
        timestamp = "2:10",
        author = "Photo by Hanser",
        imageUrl = "https://cdn.lightxi.com/cloudreve/uploads/2025/06/22/KWAmBboz_2m10s_part.jpg",
        navUri = SACRED_SITE_NAV_URI_0140
    )
)

internal fun decodeGzipBase64ToString(base64: String): String {
    val decoded = Base64.decode(base64, Base64.DEFAULT)
    return GZIPInputStream(ByteArrayInputStream(decoded)).bufferedReader(Charsets.UTF_8).use { it.readText() }
}

internal fun parseSacredSiteItemsFromLua(lua: String): List<SacredSiteItem> {
    val lines = lua.split('\n')
    val urlRegex = Regex("src=\"(https?://[^\"]+)\"")
    val textRegex = Regex("text=\"([^\"]*)\"")
    val textSizeRegex = Regex("textSize=\"(\\d+)sp\"")

    val result = ArrayList<SacredSiteItem>(lines.size / 3)
    var i = 0
    while (i < lines.size) {
        val line = lines[i]

        if (line.contains("HorizontalScrollView")) {
            var brace = 0
            val urls = ArrayList<String>()
            var j = i
            while (j < lines.size) {
                val segLine = lines[j]
                brace += segLine.count { it == '{' }
                brace -= segLine.count { it == '}' }
                for (m in urlRegex.findAll(segLine)) {
                    val url = m.groupValues.getOrNull(1)?.trim().orEmpty()
                    if (url.isNotBlank()) urls.add(url)
                }
                if (j > i && brace <= 0) break
                j++
            }
            val deduped = urls.fold(mutableListOf<String>()) { acc, url ->
                if (acc.lastOrNull() != url) acc.add(url)
                acc
            }
            if (deduped.isNotEmpty()) {
                result.add(SacredSiteItem.ImageRow(urls = deduped))
            }
            i = j + 1
            continue
        }

        val trimmedLine = line.trimStart()
        if (!trimmedLine.startsWith("--") && trimmedLine.contains("ImageView")) {
            val end = (i + 30).coerceAtMost(lines.size)
            var url: String? = null
            for (k in i until end) {
                val segLine = lines[k]
                url = urlRegex.find(segLine)?.groupValues?.getOrNull(1)
                if (url != null) break
                val t = segLine.trim()
                if (k > i) {
                    if (t == "}" || t == "}," || t.startsWith("},")) break
                }
            }
            val trimmedUrl = url?.trim().orEmpty()
            if (trimmedUrl.isNotBlank()) {
                result.add(SacredSiteItem.ImageRow(urls = listOf(trimmedUrl)))
            }
        }

        if (line.contains("TextView")) {
            val end = (i + 30).coerceAtMost(lines.size)
            var text: String? = null
            var size: Int? = null
            for (k in i until end) {
                val segLine = lines[k]
                if (text == null) {
                    text = textRegex.find(segLine)?.groupValues?.getOrNull(1)
                }
                if (size == null) {
                    size = textSizeRegex.find(segLine)?.groupValues?.getOrNull(1)?.toIntOrNull()
                }
                if (text != null && size != null) break
            }
            val trimmed = text?.trim().orEmpty()
            if (trimmed.isNotBlank() && trimmed != "查看原帖") {
                result.add(SacredSiteItem.Text(text = trimmed, sizeSp = size ?: 15))
            }
        }

        i++
    }
    return result
}


@Composable
internal fun BulletParagraphs(text: String) {
    val lines = remember(text) { text.split('\n').filter { it.isNotBlank() } }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        lines.forEach { line ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 9.dp)
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = line,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 24.sp
                )
            }
        }
    }
}

@Composable

internal fun GulangyuContent() {
    val context = LocalContext.current
    val navController = LocalNavController.current
    BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        val maxContentWidth = 500.dp
        val horizontalPadding = ((maxWidth - maxContentWidth) / 2).coerceAtLeast(20.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = tr("鼓浪屿攻略", ja = "コロンス島ガイド", en = "Gulangyu guide", hk = "鼓浪嶼攻略"),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
            Text(
                text = tr(
                    "享受沙滩、俯瞰厦门、走走博物馆，感受独特的厦门温柔",
                    ja = "砂浜を楽しみ、アモイを見下ろし、博物館を巡って、アモイならではの優しさを感じる",
                    en = "Hit the beach, look out over Xiamen, wander the museums — feel the city's own gentleness",
                    hk = "享受沙灘、俯瞰廈門、走走博物館，感受獨特的廈門溫柔",
                ),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            )

            val onOpenMap: () -> Unit = {
                openMediaViewer(
                    Route.LyricBook(
                        title = tr("查看地图", ja = "地図を見る", en = "View map", hk = "查看地圖"),
                        urlsJson = AppJson.gson.toJson(
                            listOf("https://cdn.lightxi.com/cloudreve/uploads/2026/01/26/AxTBmREm_image_%E6%89%8B%E7%BB%98%E4%BA%86%E4%B8%80%E4%BB%BD%E4%BC%9A%E5%91%BC%E5%90%B8%E7%9A%84%E9%BC%93%E6%B5%AA%E5%B1%BF%E6%BC%AB%E6%AD%A5%E5%9C%B0%E5%9B%BE..._0.png")
                        ),
                        startIndex = 0,
                        titlesJson = AppJson.gson.toJson(emptyList<String>()),
                        sourceXhsUrl = "xhsdiscover://item/66697aea000000001d018298?open_url=%2Fdiscovery%2Fitem%2F66697aea000000001d018298%3Fapp_platform%3Dandroid%26ignoreEngage%3Dtrue%26app_version%3D8.92.2%26share_from_user_hidden%3Dtrue%26xsec_source%3Dapp_share%26type%3Dnormal%26xsec_token%3DCBbyuRyu2FgyTqJmM-HvGpOfDZN-wh3s8ZZG0WNBx3MUg%253D%26author_share%3D1%26xhsshare%3DCopyLink%26shareRedId%3DODtFQ0dKNjk2NzUyOTgwNjY3OThJPkc8%26apptime%3D1752770988%26share_id%3D27b2bf417fe34ee697790e644ac6b761%26share_channel%3Dcopy_link&position=&browser=chrome&launch_from=h5_note_detail&launch_strategies=android_other_urlschema_jumpinstallurl&launch_method=auto_launch_app&launch_strategy=auto_launch_app&shareContent=note&shareMode=button_share&web_id=de86897a25bdeac5f4bae85090120ab2&searchengine="
                    )
                )
            }
            Card(
                onClick = onOpenMap,
                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                cornerRadius = 20.dp,
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("🗺️ 查看地图", ja = "🗺️ 地図を見る", en = "🗺️ View map", hk = "🗺️ 查看地圖"),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            gulangyuSections().forEach { section ->
                Card(
                    colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                    cornerRadius = 20.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = section.name,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BulletParagraphs(section.content)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable

internal fun SacredSiteContent() {
    val context = LocalContext.current
    var modeIndex by rememberSaveable { mutableStateOf(0) }
    val regionLua by remember {
        mutableStateOf(runCatching { decodeGzipBase64ToString(SACRED_SITE_REGION_LUA_GZIP_BASE64) }.getOrDefault(""))
    }
    val regionItems = remember(regionLua) {
        if (regionLua.isBlank()) emptyList() else parseSacredSiteItemsFromLua(regionLua)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        val maxContentWidth = 500.dp
        val horizontalPadding = ((maxWidth - maxContentWidth) / 2).coerceAtLeast(20.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = tr("圣地巡游", ja = "聖地巡礼", en = "Location tour", hk = "聖地巡遊"),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )
            Text(
                text = tr(
                    "走遍《一道厦门》，跟随憨的脚印欣赏独特的美",
                    ja = "『一道廈門』を巡り、ハンの足跡をたどって独特の美しさを味わう",
                    en = "Walk every spot from \"A Xiamen Journey\" and follow Hanser's footsteps",
                    hk = "走遍《一道廈門》，跟隨憨的腳印欣賞獨特的美",
                ),
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            )

            // 2026-11-23 工具页子页面 tab 统一换 miuix 玻璃 tab（有轨道 → 玻璃有轨道变体）。
            // 在卡片内部，拿不到顶栏背板，由 MgGlassTabRow 用页面底色兜底。
            MgGlassTabRow(
                tabs = listOf(
                    tr("按时长查看", ja = "時間順", en = "By time", hk = "按時長查看"),
                    tr("按区域查看", ja = "エリア別", en = "By area", hk = "按區域查看"),
                    tr("在地图查看", ja = "地図で見る", en = "On map", hk = "在地圖查看"),
                ),
                selectedIndex = modeIndex,
                onSelect = { modeIndex = it },
                modifier = Modifier.fillMaxWidth(),
                segmented = true,
            )
            Spacer(modifier = Modifier.height(24.dp))

            when (modeIndex) {
                0 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    sacredSpots.forEach { spot ->
                        SacredSpotCard(
                            spot = spot,
                            onOpenNav = { nav -> openRawUri(context, nav) }
                        )
                    }
                }

                1 -> SacredSiteRegionContent(
                    items = regionItems,
                    onOpenOriginal = { openRawUri(context, SACRED_SITE_ORIGINAL_POST_URL) }
                )

                else -> SacredSiteMapContent(
                    onOpenMap = { openRawUri(context, SACRED_SITE_MAP_FOLDER_URI) }
                )
            }
        }
    }
}

@Composable

internal fun SacredSpotCard(
    spot: SacredSpot,
    onOpenNav: (String) -> Unit
) {
    val painter = rememberAsyncImagePainter(model = spot.imageUrl)
    val aspectRatio = remember(painter.state) {
        if (painter.state is AsyncImagePainter.State.Success) {
            val w = painter.intrinsicSize.width
            val h = painter.intrinsicSize.height
            if (w.isFinite() && h.isFinite() && w > 0f && h > 0f) w / h else 0.75f
        } else {
            0.75f
        }
    }
    Card(
        cornerRadius = 12.dp,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clickable { onOpenNav(spot.navUri) }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painter,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(0.7f))))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = spot.timestamp,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = spot.author,
                            color = Color.White.copy(0.8f),
                            fontSize = 12.sp
                        )
                    }
                    Surface(
                        color = Color.White,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(35.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = Color.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable

internal fun SacredSiteRegionContent(
    items: List<SacredSiteItem>,
    onOpenOriginal: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            onClick = onOpenOriginal,
            colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
            cornerRadius = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("查看原帖", ja = "元の投稿を見る", en = "View post", hk = "查看原帖"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.weight(1f))
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items.forEach { item ->
            when (item) {
                is SacredSiteItem.Text -> {
                    val isTitle = item.sizeSp >= 20
                    Text(
                        text = item.text,
                        fontSize = item.sizeSp.sp,
                        fontWeight = if (isTitle) FontWeight.Bold else FontWeight.Bold,
                        color = if (isTitle) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = if (item.sizeSp >= 15) 24.sp else 18.sp
                    )
                }

                is SacredSiteItem.ImageRow -> {
                    if (item.urls.size <= 1) {
                        val url = item.urls.firstOrNull().orEmpty()
                        if (url.isNotBlank()) {
                            Card(
                                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                                cornerRadius = 12.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                            ) {
                                AsyncImage(
                                    model = url,
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(item.urls) { url ->
                                Card(
                                    colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                                    cornerRadius = 8.dp,
                                    modifier = Modifier
                                        .width(300.dp)
                                        .height(160.dp)
                                ) {
                                    AsyncImage(
                                        model = url,
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable

internal fun SacredSiteMapContent(
    onOpenMap: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            colors = CardDefaults.defaultColors(color = Color.Transparent),
            cornerRadius = 15.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(400.dp)
        ) {
            AsyncImage(
                model = SACRED_SITE_MAP_IMAGE_URL,
                contentDescription = null,
                contentScale = ContentScale.Inside,
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = CircleShape,
            modifier = Modifier
                .size(60.dp)
                .clickable { onOpenMap() }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}
