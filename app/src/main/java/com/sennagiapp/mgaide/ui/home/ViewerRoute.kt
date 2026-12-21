package com.sennagiapp.mgaide.ui.home

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import coil.imageLoader
import com.sennagiapp.mgaide.nav.Route
import com.google.gson.Gson
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * 构造带共享元素起点的媒体查看器路由。
 *
 * 统一入口：自动从 [ViewerThumbRectRegistry] 查被点那张图的窗口矩形，
 * 调用方不需要自己算坐标。
 *
 * @param url 被点击的那张图（用于查起点矩形）
 * @param urls 全部待看图（查看器内可翻页）
 * @param startIndex 初始页
 * @param title 标题
 */
fun viewerRoute(
    url: String?,
    urls: List<String>,
    startIndex: Int = 0,
    title: String = "",
    sourceXhsUrl: String? = null,
    sourceLink: String? = null,
    detailFields: Map<String, String> = emptyMap(),
    verticalMode: Boolean = false,
    pageTitles: List<String>? = null,
): Route.LyricBook {
    val src = viewerThumbRectFor(url)

    return Route.LyricBook(
        title = title,
        urlsJson = AppJson.gson.toJson(urls.filter { it.isNotBlank() }),
        startIndex = startIndex,
        titlesJson = AppJson.gson.toJson(pageTitles ?: emptyList<String>()),
        verticalMode = verticalMode,
        sourceXhsUrl = sourceXhsUrl,
        sourceLink = sourceLink,
        detailFieldsJson = AppJson.gson.toJson(detailFields),
        srcLeft = src?.left ?: 0f,
        srcTop = src?.top ?: 0f,
        srcRight = src?.right ?: 0f,
        srcBottom = src?.bottom ?: 0f,
        // 卡片歪着显示时必须带上角度，否则飞行起点是正的、与斜着的卡片对不上
        srcRotation = viewerThumbRotationFor(url),
        // 圆角一起带过去：飞行窗口按它做圆角、随进度收回方形，避免方形↔圆角的硬切
        srcCornerRadius = viewerThumbCornerRadiusFor(url),
    )
}

/**
 * 媒体查看器的**进程级打开状态**：[openMediaViewer] 写它，
 * NavGraph 在组合时把它与渲染用状态（[com.sennagiapp.mgaide.nav.LocalMediaViewerRoute]）
 * **双向同步**（见 NavGraph 里的绑定 effect）。
 *
 * 之所以要这个中转：[openMediaViewer] 是普通函数（非 @Composable），16 处调用点
 * 不在组合上下文里、读不到 CompositionLocal；而"当前打开的查看器"本质是进程级单例
 * （同一时刻最多一个），用静态字段 + 组合期同步最简单。
 */
val mediaViewerState: MutableState<Route.LyricBook?> = mutableStateOf(null)

/**
 * 待压入主导航栈的**长文模式**查看器路由（[openMediaViewer] 写，NavGraph 读）。
 *
 * openMediaViewer 是普通函数、不在组合里，读不到 `LocalNavController`；
 * NavGraph 组合时用 `LaunchedEffect(pendingLongFormRoute.value)` 把它 push 进
 * 主导航栈（成为真实子页面，与图片搜索页共用同一套 MiuixDefault 转场）。
 */
val pendingLongFormRoute: MutableState<Route.LyricBook?> = mutableStateOf(null)

/**
 * 打开媒体查看器（写进程级状态；NavGraph 同步后由 MediaViewerOverlay 渲染）。
 *
 * 之前是 `navController?.push(route)`，但查看器已脱离路由、渲染为 NavGraph 层的
 * overlay —— 必须与歌曲详情弹窗同层绘制才能盖过它（层级链详见
 * [com.sennagiapp.mgaide.nav.LocalMediaViewerRoute] 的文档）。
 * 16 处调用点已由 `navController?.push(...)` 批量替换为本函数，其余逻辑不变。
 */
fun openMediaViewer(route: Route.LyricBook) {    // ── 长文模式（漫画 / 文章）走**真实子页面**，不进覆盖层 ──
    //
    // 截图对比证实：图片搜索页（真实路由）进入时，下一层页面会跟着缩放让位、
    // 新页浮动滑入 —— 那是主导航栈 NavDisplay + MiuixDefault 在"两页之间"播的转场。
    // 而长图查看器以前渲染在全局覆盖层里，内部套的临时 NavDisplay 下层是个空占位，
    // 动画虽然在播，底下"会动的页面"却是空的 —— 真实列表纹丝不动，观感完全不像子页面。
    //
    // verticalMode 且没有共享元素起点 = 长文模式（漫画列表 / 文章推荐），
    // 这种打开方式没有飞入需求，压栈当真实子页面即可，转场与其它子页面完全一致。
    // 图片/视频（有 srcRect，要做共享元素飞行）仍走覆盖层，不变。
    val isLongForm = route.verticalMode && route.srcRight <= route.srcLeft
    if (isLongForm) {
        // 非组合上下文读不到 CompositionLocal，所以长文路径把路由转存到
        // [pendingLongFormRoute]，由 NavGraph 在组合里读它并 push 真实子页面。
        pendingLongFormRoute.value = route
        return
    }
    // 🔥 关键：**点击瞬间**就开始解码被点的那张图。
    //
    // 在这之前，图片要到查看器组合后、AsyncImage 首次请求时才开解，
    // 而入场飞行必须等宽高比回填（flightGeometry 的终点 F 依赖它），
    // 于是点击到起飞之间有一段最长 300ms 的等待 —— 这就是"点了慢半拍"的来源。
    // 预热把这个等待挪到点击的同一帧，缓存命中时几乎立即就绪。
    warmViewerImage(
        runCatching {
            AppJson.gson.fromJson<List<String>>(
                route.urlsJson,
                object : com.google.gson.reflect.TypeToken<List<String>>() {}.type,
            )
        }.getOrNull()?.getOrNull(route.startIndex),
    )
    // 视频页（动态壁纸）开头飞的是**预览图**，所以预览图也必须此刻就开始解码 ——
    // 否则飞行头一两帧画不出它，会露出黑幕（"点开闪一下"就是这个）。
    route.posterUrl?.takeIf { it.isNotBlank() }?.let { poster ->
        runCatching {
            val app = com.sennagiapp.mgaide.MGAideApplication.instance
            enqueuePosterPreload(app, poster)
        }
    }
    mediaViewerState.value = route
}

/**
 * 预热查看器要用的位图（后台解码，不阻塞点击）。
 *
 * ⚠️ 请求参数必须与 [ViewerZoomableImage] 里构造的**完全一致**
 * （窗口 2 倍尺寸、上限 4096、EXACT 精度），否则内存缓存键不同、预热白做。
 * 查看器是全屏的，其容器尺寸就等于窗口尺寸，所以这里用 displayMetrics 计算即可。
 */
internal fun warmViewerImage(url: String?) {
    val key = url?.trim()?.takeIf { it.isNotBlank() } ?: return
    runCatching {
        val app = com.sennagiapp.mgaide.MGAideApplication.instance
        val dm = app.resources.displayMetrics
        val w = (dm.widthPixels * 2).coerceAtMost(4096)
        val h = (dm.heightPixels * 2).coerceAtMost(4096)
        val request = coil.request.ImageRequest.Builder(app)
            .data(key)
            .crossfade(false)
            .allowHardware(true)
            .size(w, h)
            // 与 ViewerZoomableImage 保持同一套解码参数（INEXACT + 长边上限），
            // 否则内存缓存键对不上，预热白做
            .precision(coil.size.Precision.INEXACT)
            .build()
        app.imageLoader.enqueue(request)
    }
}

/**
 * 让原缩略图位置变空白（"图片被拿走"的效果）。
 *
 * ⚠️ 必须由**查看器在起飞那一刻**调用，不能在 [openMediaViewer] 里就隐藏：
 * 点击到起飞之间要等原图宽高比（最多 300ms），那段空窗期原位已空白、查看器还没画图，
 * 表现为"点一下先闪白，然后才放大"。现在改成：比例就绪 → 隐藏原位 → 立刻起飞，
 * 三者同一帧，空窗期为零。
 */
fun hideThumbForViewer(url: String?) {
    ViewerThumbRectRegistry.hiddenThumbUrl.value = url?.trim()?.takeIf { it.isNotBlank() }
}

/** 查看器完全关闭（归位动画播完）后调用：恢复列表里的原缩略图 */
fun clearHiddenThumb() {
    ViewerThumbRectRegistry.hiddenThumbUrl.value = null
}
