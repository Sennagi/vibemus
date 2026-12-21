package com.sennagiapp.mgaide.utils

import android.content.Context
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.util.Log
import android.view.Display

/**
 * 屏幕尺寸/比例取证。
 *
 * ## 为什么需要它
 * 背屏（小米 17 Pro / 18 Pro 的妙享背屏）是 `displayId = 1` 的独立 Display，
 * 分辨率与主屏完全不同。要给它单独排一版布局，先得知道：
 *  - 它到底存不存在、是不是真的 `displayId = 1`；
 *  - 实际生效的像素尺寸是多少（厂商可能按 DPI 缩放上报）；
 *  - 长宽比是多少（决定我们按 16:10 还是别的比例做版式）。
 *
 * 这些值在各机型/各系统版本上不完全一致，**必须实机取证，不能按发布会参数写死**。
 *
 * ## 输出
 * 统一走 `adb logcat -s MGAideScreen`。每个 Display 一段，字段固定，
 * 方便直接把日志贴回来做适配。
 */
object ScreenProbe {

    private const val TAG = "MGAideScreen"

    /**
     * 打一份全量 Display 台账。
     *
     * 在 [com.sennagiapp.mgaide.MGAideApplication.onCreate] 和每个 Activity
     * 的 `onConfigurationChanged` 里调 —— 背屏是**随折叠/翻转动态增删**的，
     * 只在启动时打一次会漏掉"背屏刚亮起"这种关键时刻。
     *
     * @param context 任意 Context
     * @param reason  触发来源，便于在日志里区分是启动打的还是配置变化打的
     */
    fun dump(context: Context, reason: String) {
        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
        if (dm == null) {
            Log.w(TAG, "[$reason] DISPLAY_SERVICE 取不到")
            return
        }

        val displays = runCatching { dm.displays }.getOrNull()
        if (displays.isNullOrEmpty()) {
            Log.w(TAG, "[$reason] dm.displays 为空")
            return
        }

        Log.i(TAG, "══════════ [$reason] 共 ${displays.size} 块屏幕 ══════════")
        displays.forEach { d -> dumpOne(d, reason) }

        // 单独点名背屏，省得在日志里翻
        val rear = displays.firstOrNull { it.displayId == REAR_DISPLAY_ID }
        if (rear == null) {
            Log.i(TAG, "[$reason] 结论：未发现 displayId=$REAR_DISPLAY_ID（无背屏或未向应用层暴露）")
        } else {
            val m = metricsOf(rear)
            Log.i(
                TAG,
                "[$reason] 结论：背屏 ${m.widthPixels}×${m.heightPixels} " +
                    "比例=${ratioText(m)} dpi=${m.densityDpi} " +
                    "有效=${rear.isValid} 状态=${stateText(rear.state)}",
            )
        }
    }

    private fun dumpOne(d: Display, reason: String) {
        val m = metricsOf(d)
        // 横竖两种写法都给：背屏是横向面板，但系统上报的 width/height 可能是旋转后的
        val landscapeRatio = ratio(m.widthPixels, m.heightPixels)
        val portraitRatio = ratio(m.heightPixels, m.widthPixels)

        Log.i(
            TAG,
            buildString {
                append("[$reason] ")
                append("id=").append(d.displayId)
                append(" name=").append(d.name.ifBlank { "-" })
                append('\n')
                append("    size=").append(m.widthPixels).append('×').append(m.heightPixels)
                append("  横比=").append(format(landscapeRatio))
                append("  竖比=").append(format(portraitRatio))
                append('\n')
                append("    density=").append(m.densityDpi).append("dpi")
                append("  densityScale=").append(format(m.density))
                append("  xdpi=").append(format(m.xdpi))
                append("  ydpi=").append(format(m.ydpi))
                append('\n')
                append("    valid=").append(d.isValid)
                append("  state=").append(stateText(d.state))
                append("  rotation=").append(rotationText(d.rotation))
                append("  refresh=").append(format(d.refreshRate)).append("Hz")
                append('\n')
                append("    flags=0x").append(Integer.toHexString(d.flags))
                append("（").append(flagText(d.flags)).append("）")
                append("  type=").append(typeText(d))
            },
        )
    }

    /** 真实像素尺寸（不是应用可用区，不受状态栏/导航栏影响）。 */
    private fun metricsOf(d: Display): DisplayMetrics =
        DisplayMetrics().also {
            @Suppress("DEPRECATION")
            d.getRealMetrics(it)
        }

    private fun ratioText(m: DisplayMetrics): String =
        format(ratio(m.widthPixels, m.heightPixels))

    /** 长边 / 短边。返回 0 表示任一维为 0（拿不到尺寸时不要算出 NaN）。 */
    private fun ratio(w: Int, h: Int): Float =
        if (w <= 0 || h <= 0) 0f else maxOf(w, h).toFloat() / minOf(w, h)

    private fun format(v: Float): String = String.format(java.util.Locale.US, "%.3f", v)

    private fun stateText(s: Int): String = when (s) {
        Display.STATE_OFF -> "OFF"
        Display.STATE_ON -> "ON"
        Display.STATE_DOZE -> "DOZE"
        Display.STATE_DOZE_SUSPEND -> "DOZE_SUSPEND"
        Display.STATE_ON_SUSPEND -> "ON_SUSPEND"
        Display.STATE_VR -> "VR"
        Display.STATE_UNKNOWN -> "UNKNOWN"
        else -> "STATE_$s"
    }

    private fun rotationText(r: Int): String = when (r) {
        android.view.Surface.ROTATION_0 -> "0°"
        android.view.Surface.ROTATION_90 -> "90°"
        android.view.Surface.ROTATION_180 -> "180°"
        android.view.Surface.ROTATION_270 -> "270°"
        else -> "ROT_$r"
    }

    /**
     * Display 的 flags 解码。
     *
     * 只列**公开**常量：`FLAG_CAN_SHOW_WITH_INSECURE_KEYGUARD` / `FLAG_SHOULD_SHOW_SYSTEM_DECORATIONS`
     * / `FLAG_TRUSTED` 在 API 36 里已经是 @hide（编译期 Unresolved reference），
     * 而且它们对「这是不是背屏」这个判断没有贡献 —— 判断背屏只看 id 和分辨率。
     */
    private fun flagText(f: Int): String = buildList {
        if (f and Display.FLAG_SECURE != 0) add("SECURE")
        if (f and Display.FLAG_SUPPORTS_PROTECTED_BUFFERS != 0) add("PROTECTED")
        if (f and Display.FLAG_PRIVATE != 0) add("PRIVATE")
        if (f and Display.FLAG_PRESENTATION != 0) add("PRESENTATION")
        if (f and Display.FLAG_ROUND != 0) add("ROUND")
    }.joinToString("|").ifBlank { "-" }

    /**
     * Display 的类别。Android 的 `Display.getType()` 是 @hide，只能用 flags 推断：
     *  - 有 FLAG_PRIVATE 且不是默认屏 → 内部/私有屏（背屏、外接副屏多为这一类）
     *  - 有 FLAG_PRESENTATION → 适合做 Presentation 的展示屏
     */
    private fun typeText(d: Display): String = when {
        d.displayId == Display.DEFAULT_DISPLAY -> "DEFAULT"
        d.flags and Display.FLAG_PRESENTATION != 0 -> "PRESENTATION"
        d.flags and Display.FLAG_PRIVATE != 0 -> "PRIVATE"
        else -> "OTHER"
    }

    /** 背屏固定是 1（0 是主屏）。 */
    private const val REAR_DISPLAY_ID = 1
}
