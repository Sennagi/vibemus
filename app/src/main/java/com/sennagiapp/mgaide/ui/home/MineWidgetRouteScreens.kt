package com.sennagiapp.mgaide.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import com.sennagiapp.mgaide.MGAideApplication
import com.sennagiapp.mgaide.nav.LocalMusicActionSheetTrigger
import com.sennagiapp.mgaide.ui.history.ListeningHistoryMorphScreen
import com.sennagiapp.mgaide.viewmodel.MusicViewModel

/**
 * 「我的」页小部件 → **整屏子页面**的导航版包装（2026-11-25 用户
 * 「工具页的入口点击去做成全屏覆盖的，不要现在这种只改变右侧覆盖的逻辑。我的页的小部件点进去也是」）。
 *
 * 页面本体一个字符都没重写：
 *  · 收藏 = [FavoritesDetailScreen]（与 HomeScreen 里那张形变浮层同一个 composable）；
 *  · 听歌记录 = [ListeningHistoryMorphScreen]。
 * 只是把「必须从卡片 bounds 起飞的形变」改成 `useMorphAnimation = false` 的整屏页面：
 * 形状修正到整个内容窗格、不再需要卡片快照，进出由主导航栈的 MiuixDefault 转场负责。
 *
 * 这样点小部件 = 真正推一层子页面（返回键 / 预测性返回都走导航栈），
 * 而不是把首页右半边的内容换掉。形变浮层那套入口在别的调用点仍然保留。
 */
@Composable
internal fun MineFavoritesRouteScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val viewModel: MusicViewModel = MGAideApplication.instance.sharedMusicViewModel
    val favoritesList by viewModel.favoritesList.collectAsState()
    // 歌曲菜单走 NavGraph 根级的全局弹窗（与 HomeScreen 里同一个触发器）
    val actionSheetTrigger = LocalMusicActionSheetTrigger.current
    val density = LocalDensity.current
    // 整屏铺满内容窗格：宽高按窗口算，圆角沿用屏幕圆角（这里给 0，不做卡片式裁切）
    val screenWidth = with(density) { context.resources.displayMetrics.widthPixels.toFloat() }
    val screenHeight = with(density) { context.resources.displayMetrics.heightPixels.toFloat() }

    FavoritesDetailScreen(
        favoritesList = favoritesList,
        viewModel = viewModel,
        cardBounds = Rect(0f, 0f, screenWidth, screenHeight),
        cardSnapshot = null,
        screenWidth = screenWidth,
        screenHeight = screenHeight,
        screenCornerRadius = 0f,
        onBackStart = {},
        onBack = onBack,
        onShowMusicActions = { item, _ ->
            viewModel.ensureFavoritesLoaded()
            actionSheetTrigger.value = item
        },
        useMorphAnimation = false,
    )
}

/** 听歌记录的小部件落点（整屏子页面版，同上）。 */
@Composable
internal fun MineHistoryRouteScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val viewModel: MusicViewModel = remember { MGAideApplication.instance.sharedMusicViewModel }
    val density = LocalDensity.current
    val screenWidth = with(density) { context.resources.displayMetrics.widthPixels.toFloat() }
    val screenHeight = with(density) { context.resources.displayMetrics.heightPixels.toFloat() }

    ListeningHistoryMorphScreen(
        viewModel = viewModel,
        cardBounds = Rect(0f, 0f, screenWidth, screenHeight),
        cardSnapshot = null,
        screenWidth = screenWidth,
        screenHeight = screenHeight,
        screenCornerRadius = 0f,
        onBackStart = {},
        onBack = onBack,
        useMorphAnimation = false,
    )
}
