package com.sennagiapp.mgaide.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.sennagiapp.mgaide.ui.i18n.tr
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.utils.LrcEntry
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.sennagiapp.mgaide.data.local.PrefsFiles

/** 悬浮歌词快照：MusicViewModel 推送当前歌曲、歌词行与播放进度 */
data class FloatingLyricsSnapshot(
    val title: String,
    val artist: String,
    val lines: List<LrcEntry>,
    val progressMs: Long
)

/** 主进程内共享：MusicViewModel 推送，悬浮窗服务订阅渲染 */
object FloatingLyricsBus {
    private val _snapshot = MutableStateFlow<FloatingLyricsSnapshot?>(null)
    val snapshot: StateFlow<FloatingLyricsSnapshot?> = _snapshot.asStateFlow()
    fun push(value: FloatingLyricsSnapshot?) {
        _snapshot.value = value
    }
}

/** 悬浮歌词外观：字号缩放 + 字体颜色 + 背景板颜色 + 歌词头部水平对齐（left/center/right） */
data class FloatingLyricsStyle(
    val fontScale: Float,
    val textColorArgb: Int,
    val backgroundColorArgb: Int,
    val align: String = "center"
)

object FloatingLyricsStylePrefs {
    private const val KeyFontScale = "font_scale"
    private const val KeyTextColorArgb = "text_color_argb"
    private const val KeyBackgroundColorArgb = "background_color_argb"
    private const val KeyAlign = "lyric_align"

    val DefaultBackgroundColorArgb: Int = 0xD9141417.toInt()

    private fun prefs(context: Context) =
        context.getSharedPreferences(FloatingLyricsService.PrefsName, Context.MODE_PRIVATE)

    fun read(context: Context): FloatingLyricsStyle {
        val p = prefs(context)
        return FloatingLyricsStyle(
            fontScale = p.getFloat(KeyFontScale, 1f),
            textColorArgb = p.getInt(KeyTextColorArgb, Color.WHITE),
            backgroundColorArgb = p.getInt(KeyBackgroundColorArgb, DefaultBackgroundColorArgb),
            align = p.getString(KeyAlign, "center") ?: "center"
        )
    }

    fun setAlign(context: Context, value: String) {
        prefs(context).edit().putString(KeyAlign, value).apply()
    }

    fun setFontScale(context: Context, value: Float) {
        prefs(context).edit().putFloat(KeyFontScale, value).apply()
    }

    fun setTextColorArgb(context: Context, value: Int) {
        prefs(context).edit().putInt(KeyTextColorArgb, value).apply()
    }

    fun setBackgroundColorArgb(context: Context, value: Int) {
        prefs(context).edit().putInt(KeyBackgroundColorArgb, value).apply()
    }
}

@Composable
fun rememberFloatingLyricsStyleState(): State<FloatingLyricsStyle> {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(FloatingLyricsService.PrefsName, Context.MODE_PRIVATE)
    }
    val state = remember(prefs) { mutableStateOf(FloatingLyricsStylePrefs.read(context)) }
    DisposableEffect(prefs, context) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            state.value = FloatingLyricsStylePrefs.read(context)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return state
}

/**
 * 悬浮歌词服务：在其他应用上方显示当前歌词（仿 QQ 音乐/网易云的悬浮歌词）。
 * - 始终为单行歌词胶囊，文字居中，可拖动，位置持久化
 * - 长按胶囊关闭悬浮歌词（同步关闭设置开关）
 * - 字号/字体颜色/背景板颜色可在设置页调整（floating_lyrics prefs，实时生效）
 */
class FloatingLyricsService : Service() {

    companion object {
        const val PrefsName = "floating_lyrics"
        // 胶囊相对屏幕中线的水平偏移（px）：作用于胶囊 translationX，不经过 WindowManager，
        // 窗口挂载/卸载（进退 App）周期内位置永不漂移
        private const val KeyOverlayOffsetX = "overlay_offset_x"
        private const val KeyOverlayY = "overlay_y"
        const val KeyEnabled = "floating_lyrics_enabled" // 存于 mgaide_prefs，与 SettingsPrefs.kt 共用

        private const val ActionStart = "com.sennagiapp.mgaide.floating_lyrics.START"

        // 与逐字歌词/车机歌词一致的 1s 提前量
        private const val LYRICS_OFFSET_MS = 1000L

        // 长按时长：长按胶囊关闭悬浮歌词
        private const val CLOSE_PRESS_MS = 500L

        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val intent = Intent(context, FloatingLyricsService::class.java).setAction(ActionStart)
            // 悬浮歌词不走前台服务（2026-10-24 用户口径：不要通知栏的常驻通知）——
            // 它只是 SYSTEM_ALERT_WINDOW 悬浮窗，没有任何需要前台豁免的后台活动，
            // 普通 started service（START_STICKY）即可；被系统回收后由下次启动 App 重建
            runCatching { context.startService(intent) }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, FloatingLyricsService::class.java)) }
        }
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var rootView: FrameLayout? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private var pillView: LinearLayout? = null
    private var pillText: TextView? = null
    private var lastPillText: String? = null
    private var stylePrefsListener: android.content.SharedPreferences.OnSharedPreferenceChangeListener? = null

    // 程序内不显示悬浮歌词：统计已启动 Activity 数，>0 时移除悬浮窗，全部退出后恢复
    private var appStartedActivities = 0
    private var overlayAttached = false
    private var appLifecycleCallbacks: android.app.Application.ActivityLifecycleCallbacks? = null

    // 拖动手势状态（跨 ACTION 事件保持）
    private var downRawX = 0f
    private var downRawY = 0f
    private var downTimeMs = 0L
    private var dragStartOffsetX = 0f
    private var dragStartY = 0
    private var dragging = false

    // 胶囊水平偏移（px，相对屏幕中线），只作用于 translationX，窗口本体不动
    private var pillOffsetX = 0f

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        setupOverlay()
        applyStyle()
        stylePrefsListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            applyStyle()
        }
        getSharedPreferences(PrefsName, MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(stylePrefsListener)
        scope.launch {
            FloatingLyricsBus.snapshot.collect { render(it) }
        }

        // App 在前台（任一 Activity 可见）时隐藏悬浮窗，退到后台后恢复显示
        val app = applicationContext as? android.app.Application
        appStartedActivities = if (com.sennagiapp.mgaide.ui.components.getMgCurrentActivity() != null) 1 else 0
        appLifecycleCallbacks = object : android.app.Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: android.app.Activity) {
                appStartedActivities++
                if (appStartedActivities == 1) detachOverlay()
            }

            override fun onActivityStopped(activity: android.app.Activity) {
                appStartedActivities = (appStartedActivities - 1).coerceAtLeast(0)
                if (appStartedActivities == 0) attachOverlay()
            }

            override fun onActivityCreated(activity: android.app.Activity, savedInstanceState: android.os.Bundle?) = Unit
            override fun onActivityResumed(activity: android.app.Activity) = Unit
            override fun onActivityPaused(activity: android.app.Activity) = Unit
            override fun onActivitySaveInstanceState(activity: android.app.Activity, outState: android.os.Bundle) = Unit
            override fun onActivityDestroyed(activity: android.app.Activity) = Unit
        }
        app?.registerActivityLifecycleCallbacks(appLifecycleCallbacks)
        if (appStartedActivities == 0) attachOverlay()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        appLifecycleCallbacks?.let {
            (applicationContext as? android.app.Application)?.unregisterActivityLifecycleCallbacks(it)
        }
        appLifecycleCallbacks = null
        stylePrefsListener?.let {
            getSharedPreferences(PrefsName, MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(it)
        }
        stylePrefsListener = null
        persistPosition()
        detachOverlay()
        rootView = null
        scope.cancel()
        super.onDestroy()
    }

    // 悬浮歌词已不走前台服务（无常驻通知）；startForeground 相关的通知构造已删除

    // region 悬浮窗视图

    private fun dp(value: Float): Int = (value * resources.displayMetrics.density).toInt()

    private fun roundedBg(color: Int, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radiusDp * resources.displayMetrics.density
        }
    }

    private fun setupOverlay() {
        val dm = resources.displayMetrics
        val prefs = getSharedPreferences(PrefsName, MODE_PRIVATE)

        val params = WindowManager.LayoutParams(
            dm.widthPixels,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        // 窗口宽度固定为屏幕像素值（尺寸永不变化 → 无系统窗口重排动画），
        // 不用 MATCH_PARENT 以规避部分 ROM 重挂载时 frame 解析出旧宽度。
        // ⚠️ 旋转时必须在 onConfigurationChanged 里手动跟上新屏宽，否则窗口还是旧宽度。
        // 窗口水平方向永不移动（x 恒为 0），水平位置完全由胶囊 translationX 控制。
        params.gravity = Gravity.TOP
        params.x = 0
        params.y = clampY(prefs.getInt(KeyOverlayY, (dm.heightPixels * 0.22f).toInt()), dm.heightPixels)
        layoutParams = params

        val root = FrameLayout(this)
        root.addView(
            buildPill(),
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                // 不用 gravity 居中：父容器宽度在部分 ROM 重挂载后可能残留旧值，
                // 居中改为应用侧按真实胶囊宽度计算（见 applyPillTranslation）
                Gravity.TOP or Gravity.START
            )
        )
        pillOffsetX = prefs.getInt(KeyOverlayOffsetX, 0).toFloat()
        pillView?.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            // 胶囊宽度变化（换行/改字号/重挂载后重新测量）时重算水平位置
            applyPillTranslation()
        }

        root.setOnTouchListener { _, ev -> handleRootTouch(ev) }
        rootView = root
        layoutParams = params
    }

    private fun attachOverlay() {
        val root = rootView ?: return
        val params = layoutParams ?: return
        if (overlayAttached) return
        runCatching { windowManager?.addView(root, params) }
        overlayAttached = true
        // 重挂载后立即清除 detached 期间文字变化留下的旧测量状态：
        // 强制重新 measure/layout，再按最新胶囊宽度重算水平位置并刷新窗口布局
        root.post {
            pillView?.forceLayout()
            root.requestLayout()
            applyPillTranslation()
            layoutParams?.let { p ->
                // 服务可能在旋转后的屏幕上冷启动：按当前真实屏幕高度夹一次 y
                //（旧偏好可能是另一方向的值，直接用会飞出屏幕外）
                p.y = clampY(p.y, resources.displayMetrics.heightPixels)
                runCatching { windowManager?.updateViewLayout(root, p) }
            }
        }
    }

    /**
     * 旋转后窗口宽度必须跟上屏幕：窗口宽度在创建时固定成当时的屏幕像素宽（见 [setupOverlay]），
     * 不跟着改的话横屏时窗口还是竖屏宽（锚在屏幕左侧），而胶囊按**新**屏宽居中 ——
     * 超出窗口右边界的部分被裁掉（右侧被遮挡），水平可拖范围也对不上（左侧像有"空气墙"）。
     * y 与水平偏移同样按新尺寸重夹；文字 maxWidth 变化可能引起重排，宽度稳定后重新居中。
     */
    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        val root = rootView ?: return
        val params = layoutParams ?: return
        val dm = resources.displayMetrics
        params.width = dm.widthPixels
        pillText?.maxWidth = dm.widthPixels - dp(72f)
        params.y = clampY(params.y, dm.heightPixels)
        pillOffsetX = clampOffsetX(pillOffsetX, pillView?.width ?: 0)
        runCatching { windowManager?.updateViewLayout(root, params) }
        root.post {
            pillView?.forceLayout()
            applyPillTranslation()
        }
    }

    /** 歌词头部水平对齐（2026-11-06 新增设置）：left/center/right，默认居中 */
    private var pillAlign = "center"

    /**
     * 水平位置由应用侧计算：translationX = 对齐基准点 + 用户偏移，不依赖父容器/窗口宽度。
     * 基准点按「歌词对齐」设置：居左 = 左缘留 16dp、居中 = (屏幕宽-胶囊宽)/2、
     * 居右 = 右缘留 16dp；最终位置统一夹在 [16dp, 屏宽-胶囊宽-16dp] 内。
     */
    private fun applyPillTranslation() {
        val pill = pillView ?: return
        val width = pill.width
        if (width <= 0) return
        val screenW = resources.displayMetrics.widthPixels
        val margin = dp(16f).toFloat()
        val base = when (pillAlign) {
            "left" -> margin
            "right" -> screenW - width - margin
            else -> (screenW - width) / 2f
        }
        pill.translationX = (base + pillOffsetX)
            .coerceIn(margin, (screenW - width - margin).coerceAtLeast(margin))
    }

    private fun detachOverlay() {
        val root = rootView ?: return
        if (!overlayAttached) return
        runCatching { windowManager?.removeView(root) }
        overlayAttached = false
    }

    /** 自适应宽度歌词条（文字按「歌词对齐」设置摆放，最宽不超过屏幕留边，两行内自动换行） */
    private fun buildPill(): View {
        val pill = LinearLayout(this)
        pill.orientation = LinearLayout.HORIZONTAL
        pill.setPadding(dp(18f), dp(9f), dp(18f), dp(9f))

        val text = TextView(this).apply {
            gravity = when (pillAlign) {
                "left" -> Gravity.START or Gravity.CENTER_VERTICAL
                "right" -> Gravity.END or Gravity.CENTER_VERTICAL
                else -> Gravity.CENTER
            }
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            setShadowLayer(4f, 0f, 1f, 0x66000000)
            maxWidth = resources.displayMetrics.widthPixels - dp(72f)
        }
        text.text = tr("暂无歌词", ja = "歌詞がありません", en = "No lyrics", hk = "暫無歌詞")
        // WRAP_CONTENT：TextView 宽度严格等于文字宽度，
        // 杜绝"背景板是旧宽度、文字已在胶囊内靠左"的残留测量状态
        pill.addView(
            text,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
        pillView = pill
        pillText = text
        return pill
    }

    /** 应用外观设置（字号/颜色/对齐），prefs 变化时实时刷新 */
    private fun applyStyle() {
        val style = FloatingLyricsStylePrefs.read(this)
        pillAlign = style.align
        pillView?.background = roundedBg(style.backgroundColorArgb, 22f)
        pillText?.apply {
            setTextColor(style.textColorArgb)
            textSize = 14f * style.fontScale
            gravity = when (pillAlign) {
                "left" -> Gravity.START or Gravity.CENTER_VERTICAL
                "right" -> Gravity.END or Gravity.CENTER_VERTICAL
                else -> Gravity.CENTER
            }
        }
        applyPillTranslation()
        lastPillText = null
        render(FloatingLyricsBus.snapshot.value)
    }

    // endregion

    // region 拖动 + 长按关闭

    /** 胶囊偏移量限制在完全可见的范围内（中线锚定，左右各留 16dp）。 */
    private fun clampOffsetX(value: Float, pillWidth: Int): Float {
        val screenW = resources.displayMetrics.widthPixels
        if (pillWidth <= 0) return value
        val maxOffset = (screenW - pillWidth) / 2f - dp(16f)
        return value.coerceIn(-maxOffset.coerceAtLeast(0f), maxOffset.coerceAtLeast(0f))
    }

    /**
     * 窗口 y 的活动范围。
     * ⚠️ 最小值是 **0**（屏幕最上沿）而不是"-（高度-64dp）"：胶囊只有 ~40dp 高，
     * 老公式算出的最小 y 是正值，胶囊永远够不到状态栏位置 —— 用户原话"像有空气墙"。
     */
    private fun clampY(value: Int, screen: Int): Int {
        val max = (screen - dp(64f)).coerceAtLeast(0)
        return value.coerceIn(0, max)
    }

    private fun handleRootTouch(ev: MotionEvent): Boolean {
        val params = layoutParams ?: return false
        val root = rootView ?: return false
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downRawX = ev.rawX
                downRawY = ev.rawY
                downTimeMs = ev.eventTime
                dragStartOffsetX = pillOffsetX
                dragStartY = params.y
                dragging = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = ev.rawX - downRawX
                val dy = ev.rawY - downRawY
                if (!dragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) dragging = true
                if (dragging) {
                    // 水平：移动胶囊 translationX（窗口不动）；垂直：移动窗口 y
                    pillOffsetX = clampOffsetX(dragStartOffsetX + dx, pillView?.width ?: 0)
                    applyPillTranslation()
                    params.y = clampY((dragStartY + dy).toInt(), resources.displayMetrics.heightPixels)
                    runCatching { windowManager?.updateViewLayout(root, params) }
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (dragging) {
                    persistPosition()
                } else if (ev.eventTime - downTimeMs >= CLOSE_PRESS_MS) {
                    // 长按胶囊：关闭悬浮歌词并同步关闭设置开关
                    root.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    getSharedPreferences(PrefsFiles.Settings, MODE_PRIVATE)
                        .edit().putBoolean(KeyEnabled, false).apply()
                    stopSelf()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> return true
            else -> return false
        }
    }

    private fun persistPosition() {
        val params = layoutParams ?: return
        getSharedPreferences(PrefsName, MODE_PRIVATE)
            .edit()
            .putInt(KeyOverlayOffsetX, pillOffsetX.roundToInt())
            .putInt(KeyOverlayY, params.y)
            .apply()
    }

    // endregion

    // region 渲染

    private fun render(snapshot: FloatingLyricsSnapshot?) {
        val lines = snapshot?.lines.orEmpty()
        val title = snapshot?.title.orEmpty().ifBlank {
            tr("未知歌曲", ja = "不明な曲", en = "Unknown song", hk = "未知歌曲")
        }
        val index = if (lines.isEmpty()) -1 else {
            lines.indexOfLast { it.time <= (snapshot?.progressMs ?: 0L) + LYRICS_OFFSET_MS }
        }

        // 当前行（前奏期显示歌名）
        val pill = when {
            lines.isEmpty() -> tr("暂无歌词", ja = "歌詞がありません", en = "No lyrics", hk = "暫無歌詞")
            index < 0 -> title
            else -> lines[index].mainText.trim().ifBlank { title }
        }
        if (pill != lastPillText) {
            pillText?.text = pill
            lastPillText = pill
            // 文字宽度变化后强制重新测量布局，防止挂载时残留旧的测量宽度
            pillView?.forceLayout()
            if (overlayAttached) rootView?.requestLayout()
        }
    }

    // endregion
}
