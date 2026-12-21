package com.sennagiapp.mgaide.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sennagiapp.mgaide.ui.components.MgInfiniteProgressIndicator
import com.sennagiapp.mgaide.ui.components.MgListPage
import com.sennagiapp.mgaide.nav.LocalNavController
import com.sennagiapp.mgaide.nav.Route
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.sennagiapp.mgaide.ui.tools.openUrlInBrowser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.net.URI
import java.util.concurrent.TimeUnit
import com.sennagiapp.mgaide.data.network.AppHttp
import com.sennagiapp.mgaide.data.local.AppJson

// ──────────────────────────────────────────────────────────────────────────────
// 预置方案（2026-10-30，2026-10-31 改为整站套壳）：小镇手册 = mgtown.cn 原生渲染。
//
// 入口是站点首页（https://mgtown.cn/），不再直接落到某一篇附魔文档：
// - 首页是 VitePress home 布局（.VPHero + .VPFeatures），单独解析成 Hero 卡 / 特性卡；
// - 顶栏主导航（nav.VPNavBarMenu）就是全站目录（快速开始 + 指令/玩法/客户端/更多分组），
//   解析成原生箭头卡，从首页可以走到站内任何手册页；
// - 内页是标准 VitePress SSG（正文完整落在 div.vp-doc 里），做的是**通用 VitePress
//   文档渲染器**而不是写死某一页的布局：抓取任意手册页 → 解析 vp-doc 里的块（标题/
//   段落/列表/表格/自定义容器/图片/代码）→ 全部映射成 miuix 原生组件；
// - 页面里的站内链接（目录、正文链接、上一篇/下一篇）自动变成可点的箭头行，
//   点击推入同一个渲染器 —— **站点新增/改版页面，App 自动跟着走，零代码改动**；
// - 以后要加新的手册入口，只需一行 ArrowPreference 推 Route.TownGuide(url)。
// 站点改版若换了文档框架（不再是 VitePress DOM），才需要回来改解析器。
//
// 2026-10-31 起：站点直连不稳定，改为**优先读整站 JSON 快照**（CDN 直链，由
// tools/town_guide/build_json.py 生成，结构见 GuideJson* DTO），页面按 path 命中；
// 快照拉取失败或页面不在快照里，才退回上面的网页解析。手册站更新后重新生成并
// 替换 CDN 文件即可，链接变了同步改 TownGuideConfig.GUIDE_JSON_URL。
// ──────────────────────────────────────────────────────────────────────────────

object TownGuideConfig {
    const val SITE_BASE = "https://mgtown.cn"

    /** 手册入口页：站点首页，顶栏导航即全站手册目录 */
    const val ENTRY_URL = "$SITE_BASE/"

    /**
     * 手册整站快照 JSON（tools/town_guide/build_json.py 生成，托管在 CDN）。
     * 2026-10-31 用户口径：站点直连不稳定，优先读这份快照，失败再退回抓网页。
     */
    const val GUIDE_JSON_URL =
        "https://cdn.lightxi.com/cloudreve/uploads/2026/10/31/6B7C8d8R_town_guide.json"
}

// ---------------- 数据模型 ----------------

data class TownGuideLink(val label: String, val url: String, val internal: Boolean)

sealed class TownGuideBlock {
    data class Heading(val level: Int, val text: String) : TownGuideBlock()
    data class Paragraph(val text: String, val links: List<TownGuideLink>) : TownGuideBlock()
    data class ListBlock(val items: List<TownGuideListItem>) : TownGuideBlock()
    data class Table(val header: List<String>, val rows: List<List<String>>) : TownGuideBlock()
    data class Callout(val kind: String, val title: String, val text: String) : TownGuideBlock()
    data class Image(val url: String) : TownGuideBlock()
    data class Code(val text: String) : TownGuideBlock()
    data class Quote(val text: String) : TownGuideBlock()

    /** 首页 Hero：站点名 + 标语 + 按钮（快速开始 / QQ群 / 老地图） */
    data class Hero(val title: String, val tagline: String, val actions: List<TownGuideLink>) : TownGuideBlock()

    /** 首页特性卡（和谐社区 / 高性能服务器 / 完善的文档） */
    data class Feature(val title: String, val details: String) : TownGuideBlock()

    /** 顶栏导航分组 → 全站手册目录 */
    data class NavGroup(val title: String, val links: List<TownGuideLink>) : TownGuideBlock()
}

data class TownGuideListItem(
    val text: String,
    /** 非空 = 这一条是站内导航行（目录项） */
    val navUrl: String? = null,
    /** 外链（打开浏览器） */
    val externalUrl: String? = null,
)

data class TownGuideDoc(
    val url: String,
    val title: String,
    val blocks: List<TownGuideBlock>,
    val success: Boolean,
)

// ---------------- 快照 JSON DTO（字段对应 tools/town_guide/build_json.py 的输出） ----------------

private data class GuideJson(
    val schema: Int = 1,
    @SerializedName("generated_at") val generatedAt: String? = null,
    val pages: Map<String, GuideJsonPage?>? = null,
)

private data class GuideJsonPage(
    val url: String? = null,
    val title: String? = null,
    val kind: String? = null,
    val blocks: List<GuideJsonBlock>? = null,
)

private data class GuideJsonBlock(
    val type: String? = null,
    val level: Int = 0,
    val text: String? = null,
    val title: String? = null,
    val tagline: String? = null,
    val kind: String? = null,
    val url: String? = null,
    val details: String? = null,
    val header: List<String>? = null,
    val rows: List<List<String>>? = null,
    val items: List<GuideJsonItem>? = null,
    val links: List<GuideJsonLink>? = null,
    val actions: List<GuideJsonLink>? = null,
)

private data class GuideJsonLink(
    val label: String? = null,
    val url: String? = null,
    val internal: Boolean = false,
) {
    fun toLink(): TownGuideLink? {
        val href = url?.takeIf { it.isNotBlank() } ?: return null
        return TownGuideLink(
            label = label?.takeIf { it.isNotBlank() } ?: href,
            url = href,
            internal = internal,
        )
    }
}

private data class GuideJsonItem(
    val text: String? = null,
    @SerializedName("nav_url") val navUrl: String? = null,
    @SerializedName("external_url") val externalUrl: String? = null,
)

private fun List<GuideJsonLink>?.toLinks(): List<TownGuideLink> =
    orEmpty().mapNotNull { it.toLink() }

private fun GuideJsonBlock.toBlock(): TownGuideBlock? {
    val body = text?.takeIf { it.isNotBlank() }
    return when (type) {
        "heading" -> body?.let { TownGuideBlock.Heading(level.coerceIn(1, 6), it) }
        "paragraph" -> body?.let { TownGuideBlock.Paragraph(it, links.toLinks()) }
        "list" -> TownGuideBlock.ListBlock(
            items.orEmpty().mapNotNull { item ->
                val line = item.text?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                TownGuideListItem(line, item.navUrl, item.externalUrl)
            }
        )
        "table" -> TownGuideBlock.Table(header.orEmpty(), rows.orEmpty())
        "callout" -> TownGuideBlock.Callout(
            kind = kind.orEmpty(),
            title = title.orEmpty(),
            text = body.orEmpty(),
        )
        "image" -> url?.takeIf { it.isNotBlank() }?.let { TownGuideBlock.Image(it) }
        "code" -> text?.takeIf { it.isNotBlank() }?.let { TownGuideBlock.Code(it) }
        "quote" -> body?.let { TownGuideBlock.Quote(it) }
        "hero" -> TownGuideBlock.Hero(
            title = title.orEmpty(),
            tagline = tagline.orEmpty(),
            actions = actions.toLinks(),
        )
        "feature" -> TownGuideBlock.Feature(title.orEmpty(), details.orEmpty())
        "nav_group" -> TownGuideBlock.NavGroup(title.orEmpty(), links.toLinks())
        else -> null
    }
}

object TownGuideRepository {
    private val cache = LinkedHashMap<String, TownGuideDoc>()
    private val gson = AppJson.gson
    private val bundleMutex = Mutex()
    private val http = AppHttp.newBuilder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    /** 整站 JSON 快照解析结果（key = 归一化 path，如 "/guide/commands/teleport/"） */
    @Volatile
    private var bundle: Map<String, TownGuideDoc>? = null

    /** 快照刚失败过就冷却一分钟，别让每个手册页都先卡一次超时 */
    @Volatile
    private var bundleRetryAt = 0L

    fun cached(url: String): TownGuideDoc? =
        synchronized(cache) { cache[url] } ?: bundleDoc(url)

    /**
     * [forceRemote] = true 时丢掉内存里的快照重新下载（点刷新按钮用），
     * 下载失败仍回退到旧快照/网页解析，不会把已有内容变空。
     */
    suspend fun refresh(url: String, forceRemote: Boolean = false): TownGuideDoc =
        withContext(Dispatchers.IO) {
            val doc = ensureBundle(forceRemote)?.let { bundleDoc(it, url) } ?: fetchHtml(url)
            // 失败结果不进缓存：否则一次网络抖动会让该页本次进程内永远显示加载失败
            if (doc.success) synchronized(cache) { cache[url] = doc }
            doc
        }

    /** 抓网页的兜底路径（快照不可用 / 页面不在快照里时） */
    private fun fetchHtml(url: String): TownGuideDoc = try {
        val fetched = Jsoup.connect(url)
            .userAgent("MGAide/1.0 (town guide)")
            .timeout(15_000)
            .get()
        val title = fetched.title().substringBefore("|").trim()
            .ifBlank { "小镇手册" }
        val blocks = if (fetched.selectFirst("div.VPHome") != null) {
            parseHome(fetched)
        } else {
            fetched.selectFirst("div.vp-doc")?.let { parseBlocks(it) } ?: emptyList()
        }
        TownGuideDoc(url = url, title = title, blocks = blocks, success = true)
    } catch (e: Exception) {
        e.printStackTrace()
        TownGuideDoc(url = url, title = "小镇手册", blocks = emptyList(), success = false)
    }

    /**
     * 保证整站快照已加载。同一时刻只放一个请求进来（手册 tab 和文档页会并发刷新）。
     * 返回 null = 快照不可用，调用方自行退回抓网页。
     */
    private suspend fun ensureBundle(forceRemote: Boolean): Map<String, TownGuideDoc>? {
        if (!forceRemote) {
            bundle?.let { return it }
            if (System.currentTimeMillis() < bundleRetryAt) return null
        }
        return bundleMutex.withLock {
            if (!forceRemote) {
                bundle?.let { return@withLock it }
                if (System.currentTimeMillis() < bundleRetryAt) return@withLock null
            }
            val parsed = try {
                val request = Request.Builder()
                    .url(TownGuideConfig.GUIDE_JSON_URL)
                    .header("User-Agent", "MGAide/1.0 (town guide)")
                    .build()
                http.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    parseBundle(resp.body?.string() ?: error("empty body"))
                }
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
            if (parsed.isNullOrEmpty()) {
                bundleRetryAt = System.currentTimeMillis() + 60_000L
                bundle
            } else {
                bundleRetryAt = 0L
                parsed.also { bundle = it }
            }
        }
    }

    private fun bundleDoc(url: String): TownGuideDoc? = bundle?.let { bundleDoc(it, url) }

    private fun bundleDoc(pages: Map<String, TownGuideDoc>, url: String): TownGuideDoc? {
        for (key in pageKeys(url)) pages[key]?.let { return it }
        return null
    }

    /** 页面地址 → 快照 key（带尾斜杠；rawPath 保留 %20 编码以匹配 JSON 里的键） */
    internal fun pageKeys(url: String): List<String> {
        val uri = runCatching { URI(url) }.getOrNull() ?: return listOf(normalizePath(url))
        return listOf(normalizePath(uri.rawPath.orEmpty()), normalizePath(uri.path.orEmpty())).distinct()
    }

    private fun normalizePath(raw: String): String {
        val path = raw.substringBefore('#').substringBefore('?')
        val trimmed = path.trim('/')
        return if (trimmed.isEmpty()) "/" else "/$trimmed/"
    }

    /** 快照 JSON → 页面模型；结构不认识就当不可用（退回抓网页） */
    private fun parseBundle(json: String): Map<String, TownGuideDoc>? {
        val root = runCatching { gson.fromJson(json, GuideJson::class.java) }.getOrNull() ?: return null
        val pages = root.pages ?: return null
        val out = LinkedHashMap<String, TownGuideDoc>(pages.size)
        for ((path, page) in pages) {
            val key = normalizePath(path)
            out[key] = TownGuideDoc(
                url = page?.url?.takeIf { it.isNotBlank() } ?: (TownGuideConfig.SITE_BASE + key),
                title = page?.title?.takeIf { it.isNotBlank() } ?: "小镇手册",
                blocks = page?.blocks.orEmpty().mapNotNull { it.toBlock() },
                success = true,
            )
        }
        return out.takeIf { it.isNotEmpty() }
    }

    /** 站内相对/绝对链接 → 绝对地址；同站（mgtown.cn）视为手册内导航 */
    internal fun resolveUrl(currentUrl: String, href: String): String? {
        val trimmed = href.trim()
        if (trimmed.isEmpty() || trimmed.startsWith("#")) return null
        return try {
            URI(currentUrl).resolve(trimmed).toString()
        } catch (e: Exception) {
            null
        }
    }

    /**
     * 同站且是手册文档路径（/ 或 /guide/...）才走应用内渲染；
     * /discord 这类同站跳转页会 301 到站外，交给浏览器。
     */
    internal fun isInternal(currentUrl: String, resolved: String): Boolean = try {
        val current = URI(currentUrl)
        val target = URI(resolved)
        val path = target.path.orEmpty()
        current.host == target.host && (path == "/" || path.startsWith("/guide"))
    } catch (e: Exception) {
        false
    }

    internal fun linkOf(baseUrl: String, a: Element): TownGuideLink? {
        val resolved = resolveUrl(baseUrl, a.attr("href")) ?: return null
        return TownGuideLink(
            label = a.text().replace("\u200b", "").trim().ifBlank { resolved },
            url = resolved,
            internal = isInternal(baseUrl, resolved),
        )
    }

    private fun navSelf(url: String): String = url.trimEnd('/')

    /** 首页（VitePress home 布局）：Hero + 特性卡 + 顶栏全站目录 */
    internal fun parseHome(document: org.jsoup.nodes.Document): List<TownGuideBlock> {
        val out = mutableListOf<TownGuideBlock>()
        val base = document.baseUri()
        val home = document.selectFirst("div.VPHome") ?: return out

        home.selectFirst(".VPHero")?.let { hero ->
            val name = hero.selectFirst("h1 .name")?.text()?.replace("\u200b", "")?.trim().orEmpty()
            val text = hero.selectFirst("h1 .text")?.text()?.replace("\u200b", "")?.trim().orEmpty()
            val tagline = hero.selectFirst("p.tagline")?.text()?.trim().orEmpty()
            val actions = hero.select(".actions a[href]").mapNotNull { linkOf(base, it) }
            val heroTitle = listOf(name, text).filter { it.isNotBlank() }.joinToString(" ")
            if (heroTitle.isNotBlank() || tagline.isNotBlank() || actions.isNotEmpty()) {
                out.add(TownGuideBlock.Hero(heroTitle, tagline, actions))
            }
        }

        home.select(".VPFeatures .VPFeature").forEach { feature ->
            val featureTitle = feature.selectFirst(".title")?.text()?.trim().orEmpty()
            val details = feature.selectFirst(".details")?.text()?.trim().orEmpty()
            if (featureTitle.isNotBlank()) {
                out.add(TownGuideBlock.Feature(featureTitle, details))
            }
        }

        // 顶栏主导航：主页/快速开始是直接链接，指令/玩法/客户端/更多是 Flyout 分组
        document.selectFirst("nav.VPNavBarMenu")?.let { nav ->
            val current = navSelf(document.location().ifBlank { base })
            val direct = mutableListOf<TownGuideLink>()
            val groups = mutableListOf<TownGuideBlock.NavGroup>()
            nav.select("ul.list > li").forEach { li ->
                val groupButton = li.selectFirst(".VPNavMenuGroup > button")
                if (groupButton != null) {
                    val groupTitle = groupButton.selectFirst(".text")?.text()
                        ?.replace("\u200b", "")?.trim().orEmpty()
                    val links = li.select(".VPMenu a[href]")
                        .mapNotNull { linkOf(base, it) }
                        .filterNot { navSelf(it.url) == current }
                    if (groupTitle.isNotBlank() && links.isNotEmpty()) {
                        groups.add(TownGuideBlock.NavGroup(groupTitle, links))
                    }
                } else {
                    val anchor = li.children().firstOrNull { it.tagName() == "a" }
                    anchor?.let { linkOf(base, it) }?.let { link ->
                        if (navSelf(link.url) != current) direct.add(link)
                    }
                }
            }
            if (direct.isNotEmpty()) out.add(TownGuideBlock.NavGroup("快速入口", direct))
            out.addAll(groups)
        }
        return out
    }

    /** 遍历 vp-doc 的直接块级内容；容器 div 递归，块元素即停 */
    internal fun parseBlocks(root: Element): List<TownGuideBlock> {
        val out = mutableListOf<TownGuideBlock>()
        fun walk(element: Element) {
            for (child in element.children()) {
                when (child.tagName().lowercase()) {
                    "h1" -> Unit // 页面标题已在顶栏，正文不重复渲染
                    "h2", "h3", "h4", "h5" -> {
                        val level = child.tagName().last().digitToInt()
                        out.add(TownGuideBlock.Heading(level, cleanHeading(child)))
                    }
                    "p" -> out.add(paragraph(child))
                    "ul", "ol" -> out.add(TownGuideBlock.ListBlock(parseListItems(child)))
                    "table" -> out.add(parseTable(child))
                    "pre" -> out.add(TownGuideBlock.Code(child.wholeText().trimEnd()))
                    "blockquote" -> out.add(TownGuideBlock.Quote(child.text().trim()))
                    "img" -> child.attr("src").takeIf { it.isNotBlank() }?.let {
                        TownGuideBlock.Image(resolveUrl(root.baseUri(), it) ?: it)
                    }?.let(out::add)
                    "div" -> {
                        val classes = child.className()
                        val kind = listOf("tip", "warning", "danger", "info", "details")
                            .firstOrNull { classes.contains("$it custom-block") }
                        if (kind != null) {
                            out.add(callout(kind, child))
                        } else if (classes.contains("pager") || classes.contains("LastUpdated") ||
                            classes.contains("vp-doc-meta")
                        ) {
                            // 分页器/更新时间：站内导航已在目录行里，跳过避免重复
                        } else {
                            walk(child)
                        }
                    }
                    else -> if (child.children().isNotEmpty()) walk(child) else Unit
                }
            }
        }
        walk(root)
        return out
    }

    /** VitePress 标题里带 header-anchor 的 "#"，去掉再取纯文本 */
    private fun cleanHeading(el: Element): String {
        val clone = el.clone()
        clone.select("a.header-anchor").remove()
        return clone.text().replace("\u200b", "").trim()
    }

    private fun paragraph(el: Element): TownGuideBlock.Paragraph {
        val clone = el.clone()
        clone.select("a.header-anchor").remove()
        val links = clone.select("a[href]").mapNotNull { a -> linkOf(el.baseUri(), a) }
        return TownGuideBlock.Paragraph(
            text = clone.text().replace("\u200b", "").trim(),
            links = links,
        )
    }

    private fun parseListItems(ul: Element): List<TownGuideListItem> =
        ul.children().filter { it.tagName() == "li" }.mapNotNull { li ->
            val text = li.text().replace("\u200b", "").trim()
            if (text.isEmpty()) return@mapNotNull null
            val links = li.select("a[href]")

            fun resolveLink(a: Element): TownGuideLink? = linkOf(ul.baseUri(), a)

            when {
                // 目录项典型形态：整条就是一个站内链接 → 箭头导航行
                links.size == 1 -> {
                    val link = resolveLink(links.firstOrNull() ?: return@mapNotNull TownGuideListItem(text))
                        ?: return@mapNotNull TownGuideListItem(text)
                    when {
                        link.internal -> TownGuideListItem(text = text, navUrl = link.url)
                        else -> TownGuideListItem(text = text, externalUrl = link.url)
                    }
                }
                // 多链接/纯文本：退化为普通文本行（链接在正文里很少见）
                else -> TownGuideListItem(text = text)
            }
        }

    private fun parseTable(table: Element): TownGuideBlock.Table {
        val rows = table.select("tr")
        val header = rows.firstOrNull()
            ?.select("th")
            ?.takeIf { it.isNotEmpty() }
            ?.map { it.text().trim() }
        val bodyRows = rows
            .filter { it.select("th").isEmpty() }
            .map { tr -> tr.select("td").map { it.text().replace("\u200b", "").trim() } }
        return TownGuideBlock.Table(
            header = header ?: emptyList(),
            rows = bodyRows,
        )
    }

    private fun callout(kind: String, el: Element): TownGuideBlock.Callout {
        val titleEl = el.selectFirst(".custom-block-title")
        val defaultTitle = when (kind) {
            "tip" -> "提示"
            "warning" -> "注意"
            "danger" -> "警告"
            "info" -> "相关信息"
            else -> "说明"
        }
        val text = el.clone().apply { select(".custom-block-title").remove() }.text().trim()
        return TownGuideBlock.Callout(
            kind = kind,
            title = titleEl?.text()?.ifBlank { defaultTitle } ?: defaultTitle,
            text = text,
        )
    }
}

// ---------------- 页面 ----------------

@Composable
fun TownGuideScreen(url: String, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val navController = LocalNavController.current
    val context = LocalContext.current
    var doc by remember(url) { mutableStateOf(TownGuideRepository.cached(url)) }
    var loading by remember(url) { mutableStateOf(doc == null) }
    var refreshing by remember { mutableStateOf(false) }

    fun load(forceRemote: Boolean = false) {
        // 判重只看「是否已有请求在路上」。不能用 loading 判重：首次进入没有缓存时
        // loading 初始为 true，会把真正发起的请求挡掉，页面就永远停在转圈状态。
        if (refreshing) return
        scope.launch {
            refreshing = true
            doc = TownGuideRepository.refresh(url, forceRemote)
            refreshing = false
            loading = false
        }
    }

    LaunchedEffect(url) {
        if (doc == null) load()
    }

    // 2026-12-16 用户「手册页的二级页右上角刷新图标去掉」：移除顶栏手动刷新按钮。
    MgListPage(
        title = doc?.takeIf { it.success }?.title ?: "小镇手册",
        onBack = onBack,
    ) {
        when {
            loading && doc == null -> item(key = "guide_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    MgInfiniteProgressIndicator()
                }
            }

            doc != null && doc!!.success -> guideBlocksItems(
                doc = doc!!,
                onOpenInternal = { target ->
                    navController?.push(Route.TownGuide(url = target))
                },
                onOpenExternal = { target ->
                    openUrlInBrowser(context, target)
                },
            )

            else -> item(key = "guide_error") {
                GuideHintCard(
                    title = "加载失败",
                    text = "网络异常或手册站暂不可用，请稍后重试",
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }

        item(key = "guide_footer") {
            val context = LocalContext.current
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .clickable { openUrlInBrowser(context, url) },
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "内容来自 mgtown.cn 手册站 · 点此在浏览器打开",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/** 外链在标题上标一个 ↗，点击行为仍是打开浏览器 */
private fun String.withExternalMark(link: TownGuideLink): String =
    if (link.internal) this else "$this ↗"

/**
 * 手册块列表项：顶部留白直接挂在首块上（只在首块包一层 padding Column），其余块保持原样。
 * 独立 Spacer item 会再吃一次 LazyColumn 的 itemSpacing，顶距就对不齐其它 tab 了。
 *
 * 2026-12-13 用户「小镇助手页的手册里的二级页文本要允许用户长按选择复制」：
 * 纯文本类块（标题 / 段落 / 列表 / 表格 / 提示框 / 代码 / 引用）包一层 [SelectionContainer] 支持长按选择。
 * 图片与站内导航卡片不包 —— 它们没有可选文本，包了反而会和点击手势抢长按。
 * 各块是独立列表项，所以选择范围以单块为界（跨块拖选不做，LazyColumn 无法跨 item 建立选择）。
 *
 * @param selectable 是否允许长按选择；图片、站内导航卡片这类传 false（没有可选文本，且会和点击手势抢长按）
 */
private fun LazyListScope.guideBlockItem(
    index: Int,
    topInset: Dp,
    selectable: Boolean = true,
    content: @Composable () -> Unit,
) {
    item(key = "blk_$index") {
        val body: @Composable () -> Unit = {
            if (selectable) SelectionContainer { content() } else content()
        }
        if (topInset > 0.dp) {
            Column(modifier = Modifier.padding(top = topInset)) { body() }
        } else {
            body()
        }
    }
}

/**
 * 把解析出的块渲染成 miuix 组件；站内导航行按连续段合并成一张箭头卡片。
 *
 * [embeddedHome] = true 用于「小镇助手-手册」tab：跳过首页 Hero/特性卡，从快速入口开始，
 * 快速入口不显示左上角小标题，左右留白与小镇助手其余 tab 对齐（16dp）。
 * [topInset] 只加在第一个真正渲染出来的块上：MgListPage 的 itemSpacing 已是 12dp，
 * 再单独插一个 Spacer 列表项会与它叠加，导致手册 tab 的顶距比「更多」页多 12dp。
 */
private fun LazyListScope.guideBlocksItems(
    doc: TownGuideDoc,
    onOpenInternal: (String) -> Unit,
    onOpenExternal: (String) -> Unit,
    embeddedHome: Boolean = false,
    topInset: Dp = 0.dp,
) {
    val edge = if (embeddedHome) 16.dp else 20.dp
    val blocks = doc.blocks
    // 内嵌手册首页会跳过 Hero/特性卡，顶部留白必须落在后面第一个真正可见的块上
    val firstRenderedIndex = blocks.indexOfFirst { block ->
        !embeddedHome || (block !is TownGuideBlock.Hero && block !is TownGuideBlock.Feature)
    }
    val firstInset = topInset.coerceAtLeast(0.dp)
    if (blocks.isEmpty()) {
        item(key = "guide_empty") {
            GuideHintCard(
                title = "本页暂无内容",
                text = "手册站这一页还没有正文",
                modifier = Modifier.padding(horizontal = edge)
            )
        }
        return
    }

    blocks.forEachIndexed { index, block ->
        when (block) {
            is TownGuideBlock.Heading -> guideBlockItem(index, if (index == firstRenderedIndex) firstInset else 0.dp) {
                if (block.level <= 2) {
                    SmallTitle(
                        text = block.text,
                        modifier = Modifier
                            .padding(start = edge, top = 6.dp)
                            .offset(x = (-16).dp)
                    )
                } else {
                    Text(
                        text = block.text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = edge, vertical = 6.dp)
                    )
                }
            }

            is TownGuideBlock.Paragraph -> guideBlockItem(index, if (index == firstRenderedIndex) firstInset else 0.dp) {
                Column(modifier = Modifier.padding(horizontal = edge, vertical = 6.dp)) {
                    if (block.text.isNotEmpty()) {
                        Text(
                            text = block.text,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 23.sp
                        )
                    }
                    block.links.forEach { link ->
                        Text(
                            text = link.label,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline,
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .clickable {
                                    if (link.internal) onOpenInternal(link.url)
                                    else onOpenExternal(link.url)
                                }
                        )
                    }
                }
            }

            is TownGuideBlock.ListBlock -> {
                // 连续的站内导航项合并为一张箭头卡片（目录形态）；其余按普通列表渲染
                val navItems = block.items.filter { it.navUrl != null }
                if (navItems.size == block.items.size && navItems.isNotEmpty()) {
                    guideBlockItem(index, if (index == firstRenderedIndex) firstInset else 0.dp) {
                        Card(
                            cornerRadius = 20.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = edge),
                            insideMargin = PaddingValues(0.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                navItems.forEach { navItem ->
                                    ArrowPreference(
                                        title = navItem.text,
                                        onClick = { onOpenInternal(navItem.navUrl!!) }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    guideBlockItem(index, if (index == firstRenderedIndex) firstInset else 0.dp) {
                        Column(modifier = Modifier.padding(horizontal = edge, vertical = 6.dp)) {
                            block.items.forEach { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "•",
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                    Text(
                                        text = item.text,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        lineHeight = 22.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                item.externalUrl?.let { target ->
                                    Text(
                                        text = "在浏览器打开 ↗",
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .padding(start = 20.dp)
                                            .clickable { onOpenExternal(target) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            is TownGuideBlock.Table -> guideBlockItem(index, if (index == firstRenderedIndex) firstInset else 0.dp) {
                GuideTable(block = block, modifier = Modifier.padding(horizontal = edge, vertical = 6.dp))
            }

            is TownGuideBlock.Callout -> guideBlockItem(index, if (index == firstRenderedIndex) firstInset else 0.dp) {
                GuideCallout(block = block, modifier = Modifier.padding(horizontal = edge, vertical = 6.dp))
            }

            is TownGuideBlock.Hero -> if (!embeddedHome) guideBlockItem(index, if (index == firstRenderedIndex) firstInset else 0.dp) {
                Card(
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = edge),
                    insideMargin = PaddingValues(0.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(
                                start = 18.dp,
                                end = 18.dp,
                                top = 16.dp,
                                bottom = if (block.actions.isEmpty()) 16.dp else 8.dp
                            )
                        ) {
                            if (block.title.isNotBlank()) {
                                Text(
                                    text = block.title,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (block.tagline.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = block.tagline,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                        block.actions.forEach { action ->
                            ArrowPreference(
                                title = action.label.withExternalMark(action),
                                onClick = {
                                    if (action.internal) onOpenInternal(action.url)
                                    else onOpenExternal(action.url)
                                }
                            )
                        }
                    }
                }
            }

            is TownGuideBlock.Feature -> if (!embeddedHome) guideBlockItem(index, if (index == firstRenderedIndex) firstInset else 0.dp) {
                Card(
                    colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                    cornerRadius = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = edge, vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = block.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (block.details.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = block.details,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }

            is TownGuideBlock.NavGroup -> guideBlockItem(index, if (index == firstRenderedIndex) firstInset else 0.dp, selectable = false) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 内嵌到小镇助手时，快速入口不显示小标题（用户口径 2026-10-31）
                    if (!(embeddedHome && block.title == "快速入口")) {
                        SmallTitle(
                            text = block.title,
                            modifier = Modifier
                                .padding(start = edge, top = 6.dp)
                                .offset(x = (-16).dp)
                        )
                    }
                    Card(
                        cornerRadius = 20.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = edge),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            block.links.forEach { link ->
                                ArrowPreference(
                                    title = link.label.withExternalMark(link),
                                    onClick = {
                                        if (link.internal) onOpenInternal(link.url)
                                        else onOpenExternal(link.url)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            is TownGuideBlock.Image -> guideBlockItem(index, if (index == firstRenderedIndex) firstInset else 0.dp, selectable = false) {
                coil.compose.AsyncImage(
                    model = block.url,
                    contentDescription = null,
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = edge, vertical = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            }

            is TownGuideBlock.Code -> guideBlockItem(index, if (index == firstRenderedIndex) firstInset else 0.dp) {
                Card(
                    colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = edge, vertical = 6.dp)
                ) {
                    Text(
                        text = block.text,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 20.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp)
                    )
                }
            }

            is TownGuideBlock.Quote -> guideBlockItem(index, if (index == firstRenderedIndex) firstInset else 0.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = edge, vertical = 6.dp)
                        .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    )
                    Text(
                        text = block.text,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 21.sp,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 10.dp)
                    )
                }
            }
        }
    }
}

/** 表格：列数 ≤4 用等权 Row，更多列横向滚动（手册表主要是 3-4 列的附魔/魔咒说明表） */
@Composable
private fun GuideTable(block: TownGuideBlock.Table, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            val scroll = rememberScrollState()
            val wide = block.header.size > 4
            val cellModifier = if (wide) {
                Modifier.width(120.dp)
            } else {
                Modifier.weight(1f)
            }
            val rowModifier = if (wide) {
                Modifier.fillMaxWidth().horizontalScroll(scroll)
            } else {
                Modifier.fillMaxWidth()
            }

            if (block.header.isNotEmpty()) {
                Row(
                    modifier = rowModifier
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    block.header.forEach { cell ->
                        Text(
                            text = cell,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = cellModifier
                        )
                    }
                }
            }

            block.rows.forEachIndexed { rowIndex, cells ->
                if (rowIndex > 0 || block.header.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.5.dp)
                            .background(MiuixTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                    )
                }
                Row(
                    modifier = rowModifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    cells.forEach { cell ->
                        Text(
                            text = cell,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            lineHeight = 19.sp,
                            modifier = cellModifier
                        )
                    }
                }
            }
        }
    }
}

/** VitePress 自定义容器（tip/warning/danger/info）→ 语义色卡片 */
@Composable
private fun GuideCallout(block: TownGuideBlock.Callout, modifier: Modifier = Modifier) {
    val accent = when (block.kind) {
        "tip" -> Color(0xFF4CAF50)
        "warning" -> Color(0xFFFFB300)
        "danger" -> Color(0xFFEF5350)
        "info" -> Color(0xFF42A5F5)
        else -> Color(0xFF9E9E9E)
    }
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent.copy(alpha = 0.10f))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = block.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent
                )
            }
            if (block.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = block.text,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    lineHeight = 21.sp
                )
            }
        }
    }
}

/**
 * 小镇助手-手册 tab：直接内嵌手册首页内容。
 * 跳过 Hero/特性卡，从「快速入口」开始；快速入口不显示左上角小标题。
 */
internal fun androidx.compose.foundation.lazy.LazyListScope.guideHomeTabContent(
    doc: TownGuideDoc?,
    loading: Boolean,
    onRetry: () -> Unit,
    onOpenInternal: (String) -> Unit,
    onOpenExternal: (String) -> Unit,
) {
    if (loading && doc == null) {
        item(key = "guide_loading") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 48.dp),
                contentAlignment = Alignment.Center
            ) {
                MgInfiniteProgressIndicator()
            }
        }
        return
    }

    if (doc?.success == true) {
        // 顶距与「更多」页对齐：只留 12.dp 并挂在首块上。
        // 原来这里额外放一个 12dp Spacer item，会和 MgListPage 的 itemSpacing(12dp) 叠成 24dp。
        guideBlocksItems(
            doc = doc,
            onOpenInternal = onOpenInternal,
            onOpenExternal = onOpenExternal,
            embeddedHome = true,
            topInset = 12.dp,
        )
        item(key = "guide_footer") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .clickable { onOpenExternal(TownGuideConfig.ENTRY_URL) },
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "内容来自 mgtown.cn 手册站 · 点此在浏览器打开",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    item(key = "guide_error") {
        GuideHintCard(
            title = "加载失败",
            text = "网络异常或手册站暂不可用，点此重试",
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .clickable { onRetry() }
        )
    }
}

@Composable
private fun GuideHintCard(title: String, text: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.surfaceContainer),
        cornerRadius = 20.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = text,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
