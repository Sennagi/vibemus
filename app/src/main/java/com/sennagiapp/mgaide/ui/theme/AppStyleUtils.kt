package com.sennagiapp.mgaide.ui.theme

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import com.sennagiapp.mgaide.data.local.PrefsFiles

/** 应用风格枚举 */
enum class AppStyle(val persistedValue: String) {
    /** 标准 HyperOS 风格（模糊材质，Android 13+ 启用模糊，低版本纯色降级） */
    HyperOS3("hyperos3");

    companion object {
        fun fromPersisted(value: String?): AppStyle = HyperOS3
    }
}

private const val LabPrefsName = "lab_settings"
private const val KeyAppStyle = "app_style"
private const val KeyLegacyLiquidGlass = "liquid_glass_bottom_bar"

/**
 * 开屏迁移（2026-11-06 用户口径："实验室功能删掉，去掉液态玻璃模式的代码……
 * 对于已选择的用户全部在开屏时就自动带回 HyperOS3 样式"）：曾选液态玻璃（含旧版
 * 底栏开关）的用户统一改回 HyperOS3。MGAideApplication 启动时调用。
 */
fun migrateLiquidGlassPreference(context: Context) {
    val prefs = context.getSharedPreferences(LabPrefsName, Context.MODE_PRIVATE)
    if (prefs.getString(KeyAppStyle, null) == "liquidglass" ||
        prefs.getBoolean(KeyLegacyLiquidGlass, false)
    ) {
        prefs.edit()
            .putString(KeyAppStyle, AppStyle.HyperOS3.persistedValue)
            .putBoolean(KeyLegacyLiquidGlass, false)
            .apply()
    }
}

/** 应用风格已收敛为 HyperOS3（液态玻璃模式已删除），恒返回 HyperOS3 */
@Composable
fun rememberAppStyle(): AppStyle = AppStyle.HyperOS3

/**
 * 写入应用风格到 SharedPreferences
 */
fun setAppStyle(context: Context, style: AppStyle) {
    context.getSharedPreferences(LabPrefsName, Context.MODE_PRIVATE)
        .edit()
        .putString(KeyAppStyle, style.persistedValue)
        .apply()
}

/** 是否支持 RenderEffect 模糊（API 31+ / Android 12+） */
fun isBlurSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/** 是否支持 RuntimeShader 自定义混合模式（API 33+ / Android 13+） */
fun isRuntimeShaderSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/** 当前风格是否应启用模糊效果（HyperOS3：Android 13+ 模糊材质，低版本纯色降级） */
@Composable
fun shouldUseBlur(): Boolean = isBlurSupported()

/** 是否应使用 RuntimeShader（渐变模糊等高级效果），仅 Android 13+ */
@Composable
fun shouldUseRuntimeShader(): Boolean = isRuntimeShaderSupported()

private const val KeyThemeMode = "theme_mode"

/**
 * 根据当前主题模式设置状态栏/导航栏图标颜色。
 * 需在 enableEdgeToEdge 之后调用，确保透明状态栏下图标可见。
 */
fun Activity.applyThemeAwareSystemBars() {
    val prefs = getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
    val themeMode = prefs.getString(KeyThemeMode, "follow_system") ?: "follow_system"

    val isDark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> {
            // 2026-12-09：直接读 Resources 而不是缓存 —— 本 Activity 自理 configChanges，
            // 系统切夜间模式时 resources.configuration 会更新，这条路径天然是实时的。
            val nightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            nightMode == Configuration.UI_MODE_NIGHT_YES
        }
    }

    window.decorView.post {
        // 播放界面展开期间由它独占系统栏（它有独立的局部深浅档，可能与全局相反）。
        // 这里是 Activity 层的调用（onConfigurationChanged / onCreate），
        // 拿不到 CompositionLocal，所以读顶层单例状态 PlayerSystemBars。
        if (PlayerSystemBars.owns.value) return@post
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !isDark
            isAppearanceLightNavigationBars = !isDark
        }
    }
}
