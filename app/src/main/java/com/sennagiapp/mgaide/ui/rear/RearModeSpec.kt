package com.sennagiapp.mgaide.ui.rear

import android.hardware.display.DisplayManager
import android.view.Display
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * 背屏模式判定。
 *
 * ## 判定依据：displayId 为主，尺寸兜底
 * 「上背屏」由第三方（Shizuku 投屏 / `moveTaskToDisplay`）完成 —— 任务被搬到
 * `displayId = 1` 后，**Activity 仍是同一个实例**，只是所在 Display 换了。
 * 所以最直接的判据是 `View.display.displayId`。
 *
 * ## 为什么不能直接 `remember(view) { view.display?.displayId }`
 * View 实例在主屏↔背屏之间搬动时**始终是同一个**，拿它当 remember 的 key
 * 等于把 displayId 永久缓存成第一次读到的值 —— 上背屏时进不去背屏模式，
 * 回到主屏后又退不出来。这里改成"显式状态 + 两个更新源"：
 *  1. `LocalConfiguration` 变化（投屏/回主屏必经：density、尺寸都会变）；
 *  2. `DisplayListener.onDisplayChanged`（背屏亮起/熄灭）。
 * 两个源都覆盖，才不会漏掉某一条链路。
 */
object RearModeSpec {

    /** 背屏固定是 1（0 是主屏）。 */
    private const val REAR_DISPLAY_ID = 1

    /**
     * 尺寸兜底阈值（dp）。
     *
     * 实测 Xiaomi 18 Pro：背屏 324×212dp；主屏竖 373×812dp、横 812×373dp。
     * 高度这一维差得最开（212 vs 373 起），所以两个值都卡得比背屏略宽：
     * 万一 `view.display` 在投屏链路里没及时更新，还能靠尺寸认出来。
     */
    private const val FALLBACK_MAX_HEIGHT_DP = 300
    private const val FALLBACK_MAX_WIDTH_DP = 420

    /** 当前窗口的实测尺寸，供界面做细调（不同机型背屏差异较大）。 */
    data class Metrics(val widthDp: Int, val heightDp: Int)

    @Composable
    fun currentMetrics(): Metrics {
        val cfg = LocalConfiguration.current
        return remember(cfg.screenWidthDp, cfg.screenHeightDp) {
            Metrics(cfg.screenWidthDp, cfg.screenHeightDp)
        }
    }

    /**
     * 是否应进入背屏模式。
     *
     * 返回 Boolean 即可 —— `LocalConfiguration` 与内部 state 都是可观察的，
     * 变化时调用方会自动重组。**不要在调用方再套 remember**。
     */
    @Composable
    fun isActive(): Boolean {
        val view = LocalView.current
        val context = LocalContext.current
        // 读一次即订阅：任务在 display 间搬动时 density/尺寸都会变，这是最可靠的
        // 重组触发点（投屏链路不保证一定有 Display 回调）。
        val cfg = LocalConfiguration.current

        var displayId by remember {
            mutableIntStateOf(view.display?.displayId ?: Display.DEFAULT_DISPLAY)
        }

        // 每次配置变化重新同步 —— 覆盖「有配置变更但没有 Display 回调」的情况
        LaunchedEffect(cfg) {
            view.display?.displayId?.let { if (it != displayId) displayId = it }
        }

        // 覆盖「背屏亮起/熄灭但配置没变」的情况
        DisposableEffect(view) {
            val dm = context.getSystemService(DisplayManager::class.java)
            val listener = object : DisplayManager.DisplayListener {
                override fun onDisplayAdded(id: Int) = Unit
                override fun onDisplayRemoved(id: Int) = Unit
                override fun onDisplayChanged(id: Int) {
                    view.display?.displayId?.let { if (it != displayId) displayId = it }
                }
            }
            dm?.registerDisplayListener(listener, null)
            onDispose { dm?.unregisterDisplayListener(listener) }
        }

        // 投屏是"把任务整体搬到另一块 Display"，实测 **LocalConfiguration 的尺寸不会更新**
        //（日志里上背屏、回主屏期间 size 恒为 373×812dp），Display 回调也不保证覆盖到
        // 切换的那一帧。所以再挂一条低频轮询兜底：只在当前显示与记录值不一致时才赋值，
        // 值没变就不触发重组，代价可以忽略。
        LaunchedEffect(view) {
            while (true) {
                kotlinx.coroutines.delay(400)
                val now = view.display?.displayId ?: continue
                if (now != displayId) displayId = now
            }
        }

        val byDisplay = displayId == REAR_DISPLAY_ID

        // 兜底：displayId 还没更新到位时，用尺寸认
        val bySize = cfg.screenHeightDp <= FALLBACK_MAX_HEIGHT_DP &&
            cfg.screenWidthDp <= FALLBACK_MAX_WIDTH_DP

        val active = byDisplay || bySize

        // 判定结果变化时打一行，便于实机核对"这次为什么进了/没进背屏模式"。
        // 挂在 LaunchedEffect 而非直接 Log：只在值真的变了才输出，不刷屏。
        //（release 包会被 R8 的 assumenosideeffects 删掉，只在 debug 可见。）
        LaunchedEffect(active, displayId, cfg.screenWidthDp, cfg.screenHeightDp) {
            android.util.Log.i(
                "MGAideRear",
                "active=$active displayId=$displayId byDisplay=$byDisplay " +
                    "size=${cfg.screenWidthDp}×${cfg.screenHeightDp}dp bySize=$bySize",
            )
        }
        return active
    }

    /**
     * 背屏左侧摄像头挖孔宽度（dp）。
     *
     * 实测 Xiaomi 18 Pro：`DisplayCutout.boundingRect = Rect(0, 0, 296, 596)`，
     * 即屏幕左边 296px（≈105.24dp @450dpi）整条是镜头区，内容必须让开。
     * 扣掉之后可用宽度是 616px ≈ **219dp**，高度仍是 596px ≈ 212dp。
     *
     * ## 为什么必须传实际宽度进来
     * 早期版本在函数内部用 `LocalConfiguration.screenWidthDp × 0.325` 兜底，
     * 结果**投屏到背屏时 LocalConfiguration 不更新**（实测恒为主屏 373×812dp），
     * 算出的 inset 是 130.9dp 而不是正确的 105.2dp，内容整体右移 25.7dp。
     * 现在改由调用方把 BoxWithConstraints 的 maxWidth 传进来，永远对得上实际窗口。
     *
     * 优先读 `WindowInsets.displayCutout`（各机型不同，系统最清楚），
     * 但要先做合理性校验：inset 若超过窗口宽度的 45%，说明拿到的是脏数据，
     * 退回按 0.325 比例（296/912，实测机型的比例）估算。
     *
     * @param windowWidthDp 当前背屏窗口的实际宽度，由 BoxWithConstraints 提供。
     */
    @Composable
    fun cameraInsetDp(windowWidthDp: Dp): Dp {
        val fromInsets = WindowInsets.displayCutout
            .asPaddingValues()
            .calculateLeftPadding(LayoutDirection.Ltr)
        // 合理性校验：cutout 不可能占掉近半屏。超过就认为不可信。
        val sane = fromInsets > 0.dp && fromInsets < windowWidthDp * 0.45f
        return if (sane) fromInsets else (windowWidthDp * 0.325f)
    }
}
