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
import com.sennagiapp.mgaide.ui.components.sheetTitleBarInset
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
import com.sennagiapp.mgaide.ui.components.FlatTabs
import com.sennagiapp.mgaide.ui.components.XiamenDishCard
import com.sennagiapp.mgaide.ui.home.TemplateActionSheet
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
import com.sennagiapp.mgaide.data.model.XiamenMarksStore
import com.sennagiapp.mgaide.ui.home.LocalTemplateActionSheetDismiss
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import kotlin.math.roundToInt
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.sennagiapp.mgaide.data.network.AppHttp

internal data class HanserPickLink(
    val title: String,
    val link: String,
    val id: String
)

internal const val XIAMEN_CATEGORIES_URL =
    "https://cdn.lightxi.com/cloudreve/uploads/2026/01/22/bhI29Uma_xiamen_categories.json"
internal const val XIAMEN_SNACKS_URL =
    "https://cdn.lightxi.com/cloudreve/uploads/2026/01/22/mkBStw1I_xiamen_snacks.json"
internal const val XIAMEN_DISHES_URL =
    "https://cdn.lightxi.com/cloudreve/uploads/2026/01/22/g5Kn9rZd_xiamen_dishes.json"
internal const val HANSER_PICK_URL =
    "https://cdn.lightxi.com/cloudreve/uploads/2026/01/27/3lVmy4nX_%E6%86%A8%E6%8E%A8%E9%80%89%E6%8B%A9.json"
internal const val MAO_RECOMMENDATION_URL =
    "https://cdn.lightxi.com/cloudreve/uploads/2026/01/27/vel4pveW_xiamen_mgrm.json"

internal val xiamenHttpClient by lazy { AppHttp.client }

internal const val XiamenCloudJsonCachePrefs = "xiamen_cloud_json_cache"
internal const val XiamenCloudJsonForceReloadTokenKey = "force_reload_token"

internal fun xiamenCloudCacheKey(url: String): String {
    return Base64.encodeToString(url.toByteArray(), Base64.NO_WRAP)
}

internal fun buildXiamenCloudFetchUrl(url: String): String {
    val httpUrl = url.toHttpUrlOrNull() ?: return url
    val host = httpUrl.host.lowercase()
    val shouldBust = host.endsWith("lightxi.com") || host.contains("cloudreve") || host.contains("cdn")
    if (!shouldBust) return url
    return httpUrl.newBuilder()
        .addQueryParameter("_xmc_ts", System.currentTimeMillis().toString())
        .build()
        .toString()
}

fun clearXiamenCloudJsonCache(context: Context) {
    context.getSharedPreferences(XiamenCloudJsonCachePrefs, Context.MODE_PRIVATE)
        .edit()
        .clear()
        .putLong(XiamenCloudJsonForceReloadTokenKey, System.currentTimeMillis())
        .apply()
}

fun readXiamenCloudReloadToken(context: Context): Long {
    return context.getSharedPreferences(XiamenCloudJsonCachePrefs, Context.MODE_PRIVATE)
        .getLong(XiamenCloudJsonForceReloadTokenKey, 0L)
}

internal suspend fun httpGetText(context: Context, url: String): String {
    return withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(XiamenCloudJsonCachePrefs, Context.MODE_PRIVATE)
        val key = xiamenCloudCacheKey(url)
        val bodyKey = "${key}_body"
        val etagKey = "${key}_etag"
        val lastModifiedKey = "${key}_last_modified"

        val cachedBody = prefs.getString(bodyKey, null)
        val cachedEtag = prefs.getString(etagKey, null).orEmpty().trim()
        val cachedLastModified = prefs.getString(lastModifiedKey, null).orEmpty().trim()
        val request =
            Request.Builder()
                .url(buildXiamenCloudFetchUrl(url))
                .get()
                .header("Cache-Control", "no-cache")
                .header("Pragma", "no-cache")
                .apply {
                    if (cachedEtag.isNotBlank()) {
                        header("If-None-Match", cachedEtag)
                    }
                    if (cachedLastModified.isNotBlank()) {
                        header("If-Modified-Since", cachedLastModified)
                    }
                }
                .build()

        runCatching {
            xiamenHttpClient.newCall(request).execute().use { resp ->
                if (resp.code == 304 && !cachedBody.isNullOrBlank()) {
                    return@withContext cachedBody
                }
                if (!resp.isSuccessful) {
                    if (!cachedBody.isNullOrBlank()) return@withContext cachedBody
                    error("HTTP ${resp.code}")
                }
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) {
                    if (!cachedBody.isNullOrBlank()) return@withContext cachedBody
                    error("Empty body")
                }
                val etag = resp.header("ETag").orEmpty()
                val lastModified = resp.header("Last-Modified").orEmpty()
                if (cachedBody == body) {
                    prefs.edit()
                        .putString(etagKey, etag.ifBlank { cachedEtag })
                        .putString(lastModifiedKey, lastModified.ifBlank { cachedLastModified })
                        .apply()
                    return@withContext cachedBody
                }
                prefs.edit()
                    .putString(bodyKey, body)
                    .putString(etagKey, etag)
                    .putString(lastModifiedKey, lastModified)
                    .apply()
                return@withContext body
            }
        }.getOrElse { err ->
            if (!cachedBody.isNullOrBlank()) return@withContext cachedBody
            throw err
        }
    }
}

// ── 店名状态标签（2026-10-30）────────────────────────────────────────────────
// 数据源把店铺状态写在店名中括号里：[关闭] / [原店已关]。
// 约定：中括号只是信号，不参与任何展示（标题里一律剥掉），
//   · [关闭]     → 等同既有的「店铺灰显」标准：标题灰、封面黑白，但**仍可点进详情**
//   · [原店已关] → 同上，另外在详情页地址下方多一行强调色小字「*原店已关」
internal const val XIAMEN_TAG_CLOSED = "关闭"
internal const val XIAMEN_TAG_ORIGINAL_CLOSED = "原店已关"

/** 全角/半角中括号、方头括号都认，标签两侧允许有空格 */
private val XIAMEN_NAME_TAG_REGEX =
    Regex("[\\[［【]\\s*(关闭|原店已关)\\s*[\\]］】]")

internal data class XiamenNameTag(
    /** 剥掉标签后的展示名（原本没有标签时等于原名 trim 结果） */
    val displayName: String,
    /** 命中的标签；空串表示正常营业。多个标签同时出现时取第一个 */
    val tag: String
)

internal fun splitXiamenNameTag(rawName: String): XiamenNameTag {
    val text = rawName.trim()
    if (text.isEmpty()) return XiamenNameTag("", "")
    val tag = XIAMEN_NAME_TAG_REGEX.find(text)?.groupValues?.getOrNull(1).orEmpty()
    if (tag.isEmpty()) return XiamenNameTag(text, "")
    val display = XIAMEN_NAME_TAG_REGEX.replace(text, "")
        .replace(Regex("\\s{2,}"), " ")
        .trim()
    // 整个名字只有标签（极端脏数据）时不至于变成空标题，退回原串
    return XiamenNameTag(display.ifBlank { text }, tag)
}

/** 只取展示名（供 UI 兜底：老缓存/旧书签里 name 可能还带着标签） */
internal fun stripXiamenNameTags(rawName: String): String = splitXiamenNameTag(rawName).displayName

/** 店铺是否为「已关闭」状态（[关闭] 或 [原店已关]） */
internal fun DishItem.isClosedStore(): Boolean {
    if (!closedTag.isNullOrBlank()) return true
    return splitXiamenNameTag(name).tag.isNotBlank()
}

/** 店铺状态标签（解析后的字段优先，其次从 name 里兜底解析） */
internal fun DishItem.xiamenClosedTag(): String {
    closedTag?.takeIf { it.isNotBlank() }?.let { return it }
    return splitXiamenNameTag(name).tag
}

/**
 * 分类列表排序（2026-10-31 用户口径："已经关闭的店铺要放在那个分类的后排" +
 * 追加确认"[原店已关] 不沉底，只在后排放 [关闭] 的店"）：
 * 仅 [关闭] 沉到本分类末尾；[原店已关] 与正常店同列；占位店铺（无图无 kind）保持最后；
 * 其余相对顺序不变。
 */
internal fun List<DishItem>.withClosedStoresLast(): List<DishItem> {
    val (normal, placeholders) = partition { it.kind != null || it.images.isNotEmpty() }
    val (open, closed) = normal.partition { it.xiamenClosedTag() != XIAMEN_TAG_CLOSED }
    return open + closed + placeholders
}

/** 展示用店名：永远不含状态标签 */
internal fun DishItem.xiamenDisplayName(): String {
    val stripped = stripXiamenNameTags(name)
    return stripped.ifBlank { name.trim() }
}

internal fun parseStringListFromJson(raw: String, key: String): List<String> {    val el = runCatching { JsonParser().parse(raw) }.getOrNull() ?: return emptyList()
    val arr = when {
        el.isJsonArray -> el.asJsonArray
        el.isJsonObject -> el.asJsonObject.get(key)?.takeIf { it.isJsonArray }?.asJsonArray
        else -> null
    } ?: return emptyList()

    return arr.mapNotNull { item ->
        if (!item.isJsonPrimitive) return@mapNotNull null
        item.asString?.trim().takeIf { !it.isNullOrBlank() }
    }
}

internal fun parseHanserPickLinks(raw: String): List<HanserPickLink> {
    val el = runCatching { JsonParser().parse(raw) }.getOrNull() ?: return emptyList()
    val arr = el.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()
    return arr.mapNotNull { item ->
        val obj = item.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
        val title = readStringFromJsonObject(obj, arrayOf("title"))
        val link = readStringFromJsonObject(obj, arrayOf("link"))
        val id = readStringFromJsonObject(obj, arrayOf("id"))
        if (title.isBlank()) return@mapNotNull null
        HanserPickLink(
            title = title,
            link = link,
            id = id
        )
    }
}


internal fun openRawUri(context: Context, raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return false
    val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
    val intent = Intent(Intent.ACTION_VIEW, uri).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
    }
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

@Composable
internal fun HanserPickNavSheetList(
    items: List<HanserPickLink>,
    onClick: (HanserPickLink) -> Unit
) {
    val screenHeight = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.dp
    val maxHeight = minOf(420.dp, screenHeight * 0.55f)
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // 2026-12-02 用户要求「弹窗的列表顶距也对着 WebDAV 弹窗的标准优化一下」：
    // 这段列表原来 contentPadding 只有 `top = 0.dp`，首项直接顶在浮层标题栏下面
    //（NexioUI 的标题栏是覆盖层、不参与布局）。按 WebDAV / 局域网同步弹窗的口径补：
    //   顶 = sheetTitleBarInset（手机 58dp / 平板 56dp，组件内随设备自适应）
    //   底 = 24dp + NexioUI 的「状态栏 + 5dp」下移补偿（平板走居中卡片，无此偏移）
    // 底距不补的话最后一项会被推出屏幕 —— 与音效弹窗同一处境。
    val isTablet = androidx.compose.ui.platform.LocalConfiguration.current.smallestScreenWidthDp >= 600
    val bottomInset = if (isTablet) {
        24.dp
    } else {
        androidx.compose.foundation.layout.WindowInsets.statusBars.asPaddingValues()
            .calculateTopPadding() + 5.dp + 24.dp
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 220.dp, max = maxHeight)
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = sheetTitleBarInset, bottom = bottomInset)
        ) {
            items(items = items, key = { "${it.title}|${it.id}" }) { item ->
                val title = item.title.trim()
                val subtitle = item.id.trim()
                val isAmap = subtitle.contains("高德")
                val isBaidu = subtitle.contains("百度")
                Card(
                    onClick = { onClick(item) },
                    colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                        .height(70.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MiuixTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                when {
                                    isAmap -> {
                                        Icon(
                                            painter = painterResource(id = R.drawable.gdm),
                                            contentDescription = null,
                                            tint = Color.Unspecified,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    isBaidu -> {
                                        Icon(
                                            painter = painterResource(id = R.drawable.bdm),
                                            contentDescription = null,
                                            tint = Color.Unspecified,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    else -> {
                                        Icon(
                                            imageVector = Icons.Rounded.NearMe,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        // 2026-12-12 用户附图「这个'在导航上查看'弹窗的卡片内文字向上飞了」：
                        // 原来这里是 `Column(weight(1f).fillMaxHeight().fillMaxWidth(0.6f))`
                        // 里面再套一层 `Column` —— 外层被 fillMaxHeight 撑满 70dp 卡高，
                        // 内层却没有对齐方式，默认从顶开始排，两行文字就贴在卡片上沿「飞」了。
                        // 两处修：① 去掉内层 Column，直接让这层竖排；
                        //        ② 补 `verticalArrangement = Arrangement.Center` 让文字垂直居中。
                        // 另：`weight(1f)` 已经定宽，再叠 `fillMaxWidth(0.6f)` 会在权重宽度上
                        // 又缩到 60%，长标题被提前省略，一并去掉。
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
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
                                lineHeight = 20.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}


internal fun parseSnacksFromJson(raw: String, dishes: List<DishItem>): List<SnackItem> {
    val el = runCatching { JsonParser().parse(raw) }.getOrNull() ?: return emptyList()
    val root = el.takeIf { it.isJsonObject }?.asJsonObject ?: return emptyList()
    val arr = root.get("snack_groups")?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()

    val parsed = arr.mapNotNull { groupEl ->
        val obj = groupEl.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
        val name = obj.get("snack_name")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
        val image = obj.get("image")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
        val poster = obj.get("poster")?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
        val intro = obj.get("intro")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
        val reviews = obj.get("reviews")?.takeIf { it.isJsonArray }?.asJsonArray?.mapNotNull {
            it.takeIf { it.isJsonPrimitive }?.asString
        } ?: emptyList()
        val shops = obj.get("shops")
            ?.takeIf { it.isJsonArray }
            ?.asJsonArray
            ?.mapNotNull { it.takeIf { el2 -> el2.isJsonObject }?.asJsonObject?.let(::parseDishJsonObject) }
            ?: emptyList()
        val mgShops = obj.get("mgshops")
            ?.takeIf { it.isJsonArray }
            ?.asJsonArray
            ?.mapNotNull { it.takeIf { el2 -> el2.isJsonObject }?.asJsonObject?.let(::parseDishJsonObject) }
            ?: emptyList()
        if (name.isBlank()) return@mapNotNull null
        SnackItem(
            name = name,
            imageUrl = image,
            posterUrl = poster,
            intro = intro,
            reviews = reviews,
            shops = shops,
            mgShops = mgShops
        )
    }

    if (dishes.isEmpty()) return parsed
    val byName = dishes.associateBy { it.name }
    return parsed.map { snack ->
        fun mergeShop(shop: DishItem): DishItem {
            val resolved = resolveNearbyShopByName(shop.name, byName, dishes) ?: return shop
            return resolved.copy(
                shopId = shop.shopId.ifBlank { resolved.shopId },
                imageUrl = shop.imageUrl.ifBlank { resolved.imageUrl },
                images = if (shop.images.isNotEmpty()) shop.images else resolved.images,
                prices = if (shop.prices.isNotEmpty()) shop.prices else resolved.prices,
                phones = if (shop.phones.isNotEmpty()) shop.phones else resolved.phones,
                navLinks = if (shop.navLinks.isNotEmpty()) shop.navLinks else resolved.navLinks
            )
        }
        snack.copy(
            shops = snack.shops.map(::mergeShop),
            mgShops = snack.mgShops.map(::mergeShop)
        )
    }
}

internal fun parseDishesFromJson(raw: String): List<DishItem> {
    val el = runCatching { JsonParser().parse(raw) }.getOrNull() ?: return emptyList()
    val root = el.takeIf { it.isJsonObject }?.asJsonObject ?: return emptyList()
    val arr = root.get("dishes")?.takeIf { it.isJsonArray }?.asJsonArray ?: return emptyList()

    val nearbyShopNamesByItemName = mutableMapOf<String, List<String>>()
    val baseItems = arr.mapNotNull { dishEl ->
        val obj = dishEl.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
        val item = parseDishJsonObject(obj) ?: return@mapNotNull null
        val nearbyShopNames = obj.get("nearby_shops")
            ?.takeIf { it.isJsonArray }
            ?.asJsonArray
            ?.mapNotNull { it.takeIf { it.isJsonPrimitive }?.asString?.trim()?.takeIf { s -> s.isNotBlank() } }
            ?: emptyList()
        if (nearbyShopNames.isNotEmpty()) {
            nearbyShopNamesByItemName[item.name] = nearbyShopNames
        }
        item
    }

    if (nearbyShopNamesByItemName.isEmpty()) return baseItems

    val byName = baseItems.associateBy { it.name }
    return baseItems.map { item ->
        val refs = nearbyShopNamesByItemName[item.name].orEmpty()
        if (refs.isEmpty()) return@map item
        val resolved = refs.mapNotNull { ref ->
            val key = stripXiamenNameTags(ref)
            if (key.isBlank()) return@mapNotNull null
            resolveNearbyShopByName(key, byName, baseItems)
                ?: DishItem(
                    name = key,
                    category = "",
                    imageUrl = "",
                    kind = null,
                    starRating = null,
                    closedTag = splitXiamenNameTag(ref).tag
                )
        }
        if (resolved.isEmpty()) return@map item
        item.copy(nearbyShops = (item.nearbyShops + resolved).distinctBy { it.name })
    }
}

internal fun parseDishJsonObject(obj: JsonObject): DishItem? {
    // 店名里的 [关闭] / [原店已关] 只是状态信号：这里一次性剥掉并写进 closedTag，
    // 下游（憨推/毛推列表、详情页、打卡收藏、附近店铺）拿到的 name 天然干净。
    val nameTag = splitXiamenNameTag(
        readStringFromJsonObject(obj, arrayOf("dish_name", "shop_name", "name"))
    )
    val name = nameTag.displayName
    val category = readStringFromJsonObject(obj, arrayOf("category"))
    val image = readStringFromJsonObject(obj, arrayOf("image", "imageUrl", "img"))
    val shopId = readStringFromJsonObject(obj, arrayOf("shopid", "shopId", "id"))
    val kind = obj.get("kind")
        ?.takeIf { it.isJsonPrimitive }
        ?.asString
        ?.trim()
        ?.takeIf { it.lowercase() != "shop" }
    val starRating = readIntFromJsonObject(
        obj = obj,
        keys = arrayOf("star_rating", "recommend_star_rating", "recommend_star", "stars", "star")
    )

    val images = obj.get("images")?.takeIf { it.isJsonArray }?.asJsonArray?.mapNotNull {
        it.takeIf { it.isJsonPrimitive }?.asString
    } ?: emptyList()
    val intro = obj.get("intro")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
    val businessHours = obj.get("business_hours")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
    val address = obj.get("address")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()

    val prices = obj.get("prices")?.takeIf { it.isJsonArray }?.asJsonArray?.mapNotNull { p ->
        val pObj = p.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
        val pName = pObj.get("name")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
        val pPrice = pObj.get("price")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
        if (pPrice.isEmpty()) return@mapNotNull null
        PriceItem(pName, pPrice)
    } ?: emptyList()

    val phones = obj.get("phones")?.takeIf { it.isJsonArray }?.asJsonArray?.mapNotNull {
        it.takeIf { it.isJsonPrimitive }?.asString
    } ?: emptyList()

    val navLinks = obj.get("nav")?.takeIf { it.isJsonArray }?.asJsonArray?.mapNotNull { n ->
        val nObj = n.takeIf { it.isJsonObject }?.asJsonObject ?: return@mapNotNull null
        val amap = nObj.get("amap")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
        val baidu = nObj.get("baidu")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
        if (amap.isEmpty() && baidu.isEmpty()) return@mapNotNull null
        NavLink(amap, baidu)
    } ?: emptyList()

    val reviews = obj.get("reviews")?.takeIf { it.isJsonArray }?.asJsonArray?.mapNotNull {
        it.takeIf { it.isJsonPrimitive }?.asString
    } ?: emptyList()

    val nearbyShops = obj.get("nearby_shops")?.takeIf { it.isJsonArray }?.asJsonArray?.mapNotNull {
        when {
            it.isJsonObject -> parseDishJsonObject(it.asJsonObject)
            it.isJsonPrimitive -> {
                val s = it.asString?.trim().orEmpty()
                if (s.isBlank()) {
                    null
                } else {
                    val refTag = splitXiamenNameTag(s)
                    DishItem(
                        name = refTag.displayName,
                        category = "",
                        imageUrl = "",
                        kind = null,
                        starRating = null,
                        closedTag = refTag.tag
                    )
                }
            }
            else -> null
        }
    } ?: emptyList()

    if (name.isBlank()) return null

    return DishItem(
        name = name,
        category = category,
        imageUrl = image,
        kind = kind,
        starRating = starRating,
        images = images,
        intro = intro,
        businessHours = businessHours,
        address = address,
        prices = prices,
        phones = phones,
        navLinks = navLinks,
        reviews = reviews,
        nearbyShops = nearbyShops,
        shopId = shopId,
        closedTag = nameTag.tag
    )
}

internal fun resolveNearbyShopByName(
    ref: String,
    byName: Map<String, DishItem>,
    all: List<DishItem>
): DishItem? {
    // 引用串也可能带 [关闭] / [原店已关]（店铺名整体一致），比较前先统一剥标签
    val key = stripXiamenNameTags(ref)
    if (key.isBlank()) return null
    byName[key]?.let { return it }

    val needle = key.lowercase()
    val candidates = all.filter { item ->
        val n = item.name.trim()
        if (n.isBlank()) return@filter false
        val hay = n.lowercase()
        hay.contains(needle) || needle.contains(hay)
    }
    return candidates.minByOrNull { kotlin.math.abs(it.name.length - key.length) }
}

internal fun readStringFromJsonObject(obj: JsonObject, keys: Array<String>): String {
    for (key in keys) {
        val v = obj.get(key) ?: continue
        if (!v.isJsonPrimitive) continue
        val s = v.asString?.trim().orEmpty()
        if (s.isNotBlank()) return s
    }
    return ""
}

internal fun readIntFromJsonObject(obj: JsonObject, keys: Array<String>): Int? {
    for (key in keys) {
        val v = obj.get(key) ?: continue
        if (!v.isJsonPrimitive) continue
        val p = v.asJsonPrimitive
        val parsed = when {
            p.isNumber -> p.asInt
            p.isString -> p.asString.trim().toIntOrNull()
            else -> null
        }
        if (parsed != null) return parsed
    }
    return null
}

