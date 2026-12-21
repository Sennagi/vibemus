package com.sennagiapp.mgaide.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import java.io.File
import kotlin.math.max
import com.sennagiapp.mgaide.data.local.PrefsFiles

/**
 * 桌面小部件的外观存储（2026-11-17 照抄 NexioSchedule 的 WidgetWallpaperStore 口径）。
 *
 * 每个小部件一种壁纸/一套外观，按「种类」分槽而不是页面序号 —— 序号会随页面增减漂移。
 * 取景存归一化焦点 + 缩放倍率（不存像素），换任何尺寸容器都能现算裁剪区。
 */
object WidgetStyleStore {

    // 2026-12-12 小部件精简：只剩手机 4×2 与平板 2×1 两个播放控制小部件，
    // 歌词 / 快捷 2×2 / 快捷 1×1 已删除，对应的外观槽位也一并去掉。
    const val KEY_PLAYER = "player"

    private const val PREFS = "widget_style_prefs"
    private const val KEY_LAYOUT_MODE = "layout_mode"

    fun loadLayoutMode(context: Context): Int =
        prefs(context).getInt(KEY_LAYOUT_MODE, 0).coerceIn(0, 4)

    fun saveLayoutMode(context: Context, mode: Int) {
        prefs(context).edit().putInt(KEY_LAYOUT_MODE, mode.coerceIn(0, 4)).apply()
    }

    /** 壁纸落盘长边上限：小部件最大一两千像素，按屏幕分辨率存纯属浪费。 */
    private const val MAX_SIDE = 1600

    /** 壁纸模糊的出厂值（dp）：浮层滑杆锚点与落盘默认同源。 */
    const val BLUR_DEFAULT = 8f

    enum class ThemeMode(val prefsValue: String, val label: String) {
        FOLLOW_SYSTEM("system", "跟随"),
        /** 跟随播放界面的深浅设置（FOLLOW=跟系统、LIGHT/DARK 固定）。 */
        FOLLOW_PLAYER("follow_player", "跟随播放界面"),
        DARK("dark", "深色"),
        LIGHT("light", "浅色"),
    }

    /**
     * 小组件背景模式：与播放界面 [com.sennagiapp.mgaide.ui.settings.PlaybackStyle] 三档同口径。
     * 桌面小部件是静态位图，两档流光烘焙成静态取色渐变。
     */
    enum class BackgroundMode(val label: String) {
        FOLLOW_COVER("模糊封面"),
        TONE_FLOW("取色流光"),
        COLOR_FLOW("彩色流光"),
    }

    data class Style(
        val textScale: Float = 1f,
        val wallpaperBlur: Float = BLUR_DEFAULT,
        val themeMode: ThemeMode = ThemeMode.FOLLOW_SYSTEM,
        /** 小组件适应布局：0 标准 / 1 4×6 / 2 4×7 / 3 4×6 无字 / 4 4×7 无字 */
        val layoutMode: Int = 0,
        val backgroundMode: BackgroundMode = BackgroundMode.FOLLOW_COVER,
    )

    data class Crop(
        val centerX: Float = 0.5f,
        val centerY: Float = 0.5f,
        val scale: Float = 1f,
    )

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun fileFor(context: Context, key: String) =
        File(context.filesDir, "widget_wallpaper_$key.png")

    /**
     * 壁纸内存缓存（只有三种小部件，最多三条）：画廊与自定义浮层逐像素交接
     * 靠它做到首帧就有图 —— 走进浮层再读盘会晚一帧，表现为「小部件闪一下没壁纸」。
     */
    private val wallpaperCache = java.util.concurrent.ConcurrentHashMap<String, Bitmap>()

    fun cachedWallpaper(key: String): Bitmap? = wallpaperCache[key]

    fun exists(context: Context, key: String): Boolean = try {
        fileFor(context, key).exists()
    } catch (_: Exception) {
        false
    }

    fun loadWallpaper(context: Context, key: String): Bitmap? {
        wallpaperCache[key]?.let { return it }
        val file = fileFor(context, key)
        if (!file.exists()) return null
        val decoded = runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            ?: return null
        wallpaperCache[key] = decoded
        return decoded
    }

    fun saveWallpaper(context: Context, key: String, bitmap: Bitmap): Boolean = runCatching {
        val longSide = max(bitmap.width, bitmap.height)
        val scaled = if (longSide > MAX_SIDE) {
            val s = MAX_SIDE / longSide.toFloat()
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * s).toInt().coerceAtLeast(1),
                (bitmap.height * s).toInt().coerceAtLeast(1),
                true,
            )
        } else bitmap
        fileFor(context, key).outputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.PNG, 90, out)
        }
        wallpaperCache[key] = scaled
        revision++
        true
    }.getOrDefault(false)

    fun clearWallpaper(context: Context, key: String) {
        wallpaperCache.remove(key)
        runCatching { fileFor(context, key).delete() }
        revision++
    }

    /** 变更计数：页面重读壁纸、组件内容签名都用它。 */
    var revision: Int = 0
        private set

    fun loadStyle(context: Context, key: String): Style {
        val p = prefs(context)
        return Style(
            textScale = p.getFloat("text_scale_$key", 1f).coerceIn(0.8f, 1.4f),
            wallpaperBlur = p.getFloat("blur_$key", BLUR_DEFAULT).coerceIn(0f, 24f),
            themeMode = runCatching {
                ThemeMode.valueOf(p.getString("theme_$key", ThemeMode.FOLLOW_SYSTEM.name)!!)
            }.getOrDefault(ThemeMode.FOLLOW_SYSTEM),
            layoutMode = loadLayoutMode(context),
            backgroundMode = runCatching {
                BackgroundMode.valueOf(
                    p.getString("bg_mode_$key", BackgroundMode.FOLLOW_COVER.name)!!
                )
            }.getOrDefault(BackgroundMode.FOLLOW_COVER),
        )
    }

    fun saveStyle(context: Context, key: String, style: Style) {
        prefs(context).edit()
            .putFloat("text_scale_$key", style.textScale)
            .putFloat("blur_$key", style.wallpaperBlur)
            .putString("theme_$key", style.themeMode.name)
            .putString("bg_mode_$key", style.backgroundMode.name)
            .apply()
    }

    val appearanceKeys = listOf(KEY_PLAYER)

    /**
     * 融合列表是全局入口（不绑定某一预览页）：深浅模式 / 字号 / 背景模式一次写到三种
     * 小部件，保证桌面与每一页预览都一致。壁纸已不提供自定义，故只同步这三项。
     */
    fun saveAppearanceToAll(
        context: Context,
        themeMode: ThemeMode,
        textScale: Float,
        backgroundMode: BackgroundMode,
    ) {
        val editor = prefs(context).edit()
        appearanceKeys.forEach { key ->
            editor.putFloat("text_scale_$key", textScale)
            editor.putString("theme_$key", themeMode.name)
            editor.putString("bg_mode_$key", backgroundMode.name)
        }
        editor.apply()
        revision++
    }

    fun loadCrop(context: Context, key: String): Crop {
        val p = prefs(context)
        return Crop(
            centerX = p.getFloat("crop_x_$key", 0.5f),
            centerY = p.getFloat("crop_y_$key", 0.5f),
            scale = p.getFloat("crop_scale_$key", 1f),
        )
    }

    fun saveCrop(context: Context, key: String, crop: Crop) {
        prefs(context).edit()
            .putFloat("crop_x_$key", crop.centerX)
            .putFloat("crop_y_$key", crop.centerY)
            .putFloat("crop_scale_$key", crop.scale)
            .apply()
    }

    /** 组件深浅色：跟随系统且没手动选主题时，按背景封面明暗锁定（浅色封面配深字）。 */
    fun resolveDark(context: Context, key: String, cover: Bitmap?): Boolean {
        val systemDark = when (context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) {
            Configuration.UI_MODE_NIGHT_YES -> true
            else -> false
        }
        return when (loadStyle(context, key).themeMode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.FOLLOW_SYSTEM -> cover?.let { c ->
                measureLightness(c)?.let { light -> !light }
            } ?: systemDark
            ThemeMode.FOLLOW_PLAYER -> resolvePlayerThemeDark(context, systemDark)
        }
    }

    /**
     * 跟随播放界面深浅：读 mgaide_prefs 的 player_theme_mode（先无作用域，再各皮肤作用域）。
     * FOLLOW → 跟系统；LIGHT/DARK → 固定。供桌面渲染与设置页预览共用。
     */
    fun resolvePlayerThemeDark(context: Context, systemDark: Boolean): Boolean {
        val prefs = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        // 先读无作用域 key，再读任意皮肤作用域 key；明确值(DARK/LIGHT)优先于 FOLLOW。
        val all = prefs.all
        val values = listOfNotNull(all["player_theme_mode"] as? String) +
            all.filterKeys { it.startsWith("player_theme_mode@") }
                .values.mapNotNull { it as? String }
        val stored = values.firstOrNull { it == "DARK" || it == "LIGHT" }
            ?: values.firstOrNull()
        return when (stored) {
            "DARK" -> true
            "LIGHT" -> false
            else -> systemDark
        }
    }

    /** 照片明暗：2×2 采样平均亮度，>0.55 视为浅色照片。 */
    fun measureLightness(bitmap: Bitmap?): Boolean? {
        if (bitmap == null) return null
        val sample = runCatching {
            Bitmap.createScaledBitmap(bitmap, 2, 2, true)
        }.getOrNull() ?: return null
        var sum = 0f
        val pixels = IntArray(4)
        runCatching { sample.getPixels(pixels, 0, 2, 0, 0, 2, 2) }.onFailure { return null }
        for (p in pixels) {
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            sum += (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        }
        if (sample !== bitmap) sample.recycle()
        return sum / 4f > 0.55f
    }

    /** 内容签名：改外观/模式/边距都必须让组件重绘（壁纸已不提供自定义，退出渲染）。 */
    fun signature(context: Context, key: String): String {
        val style = loadStyle(context, key)
        return buildString {
            append("v2:").append(revision)
            append(':').append(style.textScale).append(':').append(style.themeMode.name)
            append(':').append(style.layoutMode).append(':').append(style.backgroundMode.name)
        }
    }

    /** 小组件适应布局 → 内容上下留白（dp）。与课程表那张表同构：五档。 */
    fun verticalPaddingDp(layoutMode: Int): Pair<Float, Float> = when (layoutMode) {
        1 -> 12f to 14f
        2 -> 8f to 10f
        3 -> 21f to 5f
        4 -> 17f to 2f
        else -> 0f to 0f
    }
}

/**
 * 把 bitmapW×bitmapH 的壁纸画进 containerW×containerH 时的目标矩形。
 * 铺满（cover）打底，再按 crop.scale 放大、把焦点对到容器中心；偏移夹住保证不露底。
 */
fun calculateWidgetCropRect(
    bitmapW: Int,
    bitmapH: Int,
    containerW: Float,
    containerH: Float,
    crop: WidgetStyleStore.Crop,
): RectF {
    if (bitmapW <= 0 || bitmapH <= 0 || containerW <= 0f || containerH <= 0f) return RectF()
    val baseScale = max(containerW / bitmapW, containerH / bitmapH)
    val finalScale = baseScale * crop.scale.coerceAtLeast(1f)
    val drawnWidth = bitmapW * finalScale
    val drawnHeight = bitmapH * finalScale
    val focusX = bitmapW * crop.centerX.coerceIn(0f, 1f) * finalScale
    val focusY = bitmapH * crop.centerY.coerceIn(0f, 1f) * finalScale
    fun clampOffset(offset: Float, container: Float, drawn: Float): Float =
        if (drawn <= container) (container - drawn) / 2f else offset.coerceIn(container - drawn, 0f)
    val left = clampOffset(containerW / 2f - focusX, containerW, drawnWidth)
    val top = clampOffset(containerH / 2f - focusY, containerH, drawnHeight)
    return RectF(left, top, left + drawnWidth, top + drawnHeight)
}

fun clampWidgetCrop(
    crop: WidgetStyleStore.Crop,
    bitmapW: Int,
    bitmapH: Int,
    containerW: Float,
    containerH: Float,
): WidgetStyleStore.Crop {
    if (bitmapW <= 0 || bitmapH <= 0 || containerW <= 0f || containerH <= 0f) {
        return crop.copy(
            centerX = crop.centerX.coerceIn(0f, 1f),
            centerY = crop.centerY.coerceIn(0f, 1f),
            scale = crop.scale.coerceIn(1f, 6f),
        )
    }
    val userScale = crop.scale.coerceIn(1f, 6f)
    val baseScale = max(containerW / bitmapW, containerH / bitmapH)
    val finalScale = baseScale * userScale
    val minX = if (bitmapW * finalScale <= containerW) 0.5f
    else containerW / (2f * bitmapW * finalScale)
    val minY = if (bitmapH * finalScale <= containerH) 0.5f
    else containerH / (2f * bitmapH * finalScale)
    return WidgetStyleStore.Crop(
        centerX = crop.centerX.coerceIn(minX, 1f - minX),
        centerY = crop.centerY.coerceIn(minY, 1f - minY),
        scale = userScale,
    )
}

/** 手势：拖动 + 缩放 → 新的取景状态（pan 是容器像素）。 */
fun updateWidgetCropForGesture(
    crop: WidgetStyleStore.Crop,
    pan: Offset,
    zoom: Float,
    bitmapW: Int,
    bitmapH: Int,
    containerW: Float,
    containerH: Float,
): WidgetStyleStore.Crop {
    if (bitmapW <= 0 || bitmapH <= 0 || containerW <= 0f || containerH <= 0f) return crop
    val nextScale = (crop.scale.coerceAtLeast(1f) * zoom).coerceIn(1f, 6f)
    val baseScale = max(containerW / bitmapW, containerH / bitmapH)
    val finalScale = baseScale * nextScale
    return clampWidgetCrop(
        crop.copy(
            centerX = crop.centerX - pan.x / (bitmapW * finalScale),
            centerY = crop.centerY - pan.y / (bitmapH * finalScale),
            scale = nextScale,
        ),
        bitmapW, bitmapH, containerW, containerH,
    )
}
