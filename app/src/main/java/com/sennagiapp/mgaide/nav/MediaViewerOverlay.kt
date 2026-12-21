package com.sennagiapp.mgaide.nav

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.ui.home.LyricBookViewer
import com.sennagiapp.mgaide.data.local.AppJson

/**
 * 媒体查看器的**全局宿主**（挂在 NavGraph 根 Box，z 高于弹窗 z=5）。
 *
 * 为什么要脱离路由：查看器若还是 NavDisplay 内的页面，它的层级永远被容器限死 ——
 * 抬容器会把容器内不透明的其它页面（首页）一起抬上来，把弹窗盖死
 * （真机截图证实：飞入时弹窗凭空消失）。渲染到本层后与弹窗/播放界面同层，
 * 靠 zIndex（6 > 5 > 播放界面）得到「查看器 > 弹窗 > 播放界面」。
 *
 * 读取 [LocalMediaViewerRoute]：null = 不显示；非 null = 渲染查看器。
 * `LyricBookViewer` 关闭时置回 null（替代原来的 navController.pop）。
 */
@Composable
internal fun MediaViewerOverlay(modifier: Modifier = Modifier) {
    val state = LocalMediaViewerRoute.current
    val route = state.value ?: return

    val urls = remember(route.urlsJson) {
        runCatching {
            AppJson.gson.fromJson<List<String>>(route.urlsJson, object : TypeToken<List<String>>() {}.type)
        }.getOrDefault(emptyList())
    }
    val titles: List<String>? = remember(route.titlesJson) {
        if (route.titlesJson.isNotEmpty() && route.titlesJson != "[]") {
            runCatching {
                AppJson.gson.fromJson<List<String>>(route.titlesJson, object : TypeToken<List<String>>() {}.type)
            }.getOrNull()
        } else null
    }
    val detailFields: Map<String, String> = remember(route.detailFieldsJson) {
        runCatching {
            AppJson.gson.fromJson<Map<String, String>>(route.detailFieldsJson, object : TypeToken<Map<String, String>>() {}.type)
        }.getOrDefault(emptyMap())
    }

    // 系统返回：直接关查看器（LyricBookViewer 内部已有 BackHandler 处理归位飞行，
    // 这里不再注册，避免双重消费 —— 见 LyricBookActivity 的 BackHandler）
    Box(modifier) {
        LyricBookViewer(
            title = route.title,
            urls = urls,
            startIndex = route.startIndex,
            pageTitles = titles,
            verticalMode = route.verticalMode,
            detailFields = detailFields,
            sourceXhsUrl = route.sourceXhsUrl,
            sourceLink = route.sourceLink,
            // 共享元素起点：全 0 = 无起点（退化为直接显示）
            srcRect = if (route.srcRight > route.srcLeft && route.srcBottom > route.srcTop) {
                android.graphics.RectF(route.srcLeft, route.srcTop, route.srcRight, route.srcBottom)
            } else {
                null
            },
            // 起点卡片自身的倾斜角（曲库卡片歪着显示时），不传会让起点是正的
            srcRotation = route.srcRotation,
            // 起点控件的圆角（px）：飞行窗口按它收圆角，避免方形↔圆角硬切
            srcCornerRadius = route.srcCornerRadius,
            // 视频页的预览图（动态壁纸）：打开/关闭飞行都用它
            posterUrl = route.posterUrl,
            onBack = { state.value = null },
        )
    }
}
