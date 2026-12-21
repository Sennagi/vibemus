package com.sennagiapp.mgaide.ui.settings

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.theme.MGAideTheme
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils

/**
 * 年度总结 · 独立 Activity（2026-12-06 用户「我不是让你触发页面内的，我是让你找一个
 * 衔接进入主页的 activity 动画」）。
 *
 * 之前年度总结是 NavDisplay 里的一条路由，和主页共用 MainActivity，所谓「继续使用
 * 回主页」只是 Compose 内部 pop，做不出真正的 Activity 过渡。现在独立出来：
 *
 * - **进入**：从账号页或启动直进调 [launch]，[launch] 会带
 *   `overridePendingTransition(annual_review_enter, annual_stay)` —— 年度总结淡入，
 *   主页在底下静候。
 * - **退出**：「继续使用」/ 返回键触发 [finishWithZoom]，调 `finish()` 后再带
 *   `overridePendingTransition(annual_home_enter, annual_review_exit)` —— 主页从
 *   94% 放大到 100% 同时淡入，年度总结自己放大到 112% 淡出，**系统层**的两条窗口
 *   动画并行播放，主页是真的「浮现出来」，不是 Compose 模拟的。
 */
class AnnualReviewActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // 启动直进时延迟放开「26」入场：等入口 Activity 组合完、流光背景首帧就绪、帧节奏平稳后再播，
        // 避免冷启动并发任务抢帧把开场动画拖花（见 SettingsAnnualReviewScreen 的 openingReady）。
        val deferOpening = intent?.getBooleanExtra(EXTRA_DEFER_OPENING, false) == true
        setContent {
            MGAideTheme {
                // 2026-12-18 用户「没出引导，是不是层级不对导致的？」：
                // 本页是独立 Activity，组合树里没有 Miuix Scaffold，而 Miuix 的弹窗宿主
                // MiuixPopupHost 恰恰是 Scaffold 内部提供的（反编译 miuix-ui 确认
                // MiuixTheme 本身不含宿主）。GlassDialog 走 OverlayDialog →
                // DialogLayout → MiuixPopupHost，是页面内浮层：没有宿主时 show=true
                // 只改状态、无处绘制，稍后引导弹窗就「点完没反应」。
                // 这里显式补一层宿主（与 MgaideBlurBottomSheet 的 SheetPopupHost 同构）。
                Box(modifier = Modifier.fillMaxSize()) {
                    SettingsAnnualReviewScreen(onBack = { finishWithZoom() }, deferOpening = deferOpening)
                    MiuixPopupUtils.MiuixPopupHost()
                }
            }
        }
    }

    /** 「继续使用」/ 返回键统一走这里，让主页从底下放大浮出。 */
    private fun finishWithZoom() {
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(R.anim.annual_home_enter, R.anim.annual_review_exit)
    }

    companion object {
        private const val EXTRA_DEFER_OPENING = "defer_opening"

        /** 从任意 Context 打开年度总结（启动直进 / 账号页入口都用它）。 */
        fun launch(context: Context, deferOpening: Boolean = false) {
            val intent = Intent(context, AnnualReviewActivity::class.java)
            if (deferOpening) intent.putExtra(EXTRA_DEFER_OPENING, true)
            context.startActivity(intent)
            // 进入：年度总结淡入，主页保持不动
            (context as? ComponentActivity)?.let {
                @Suppress("DEPRECATION")
                it.overridePendingTransition(R.anim.annual_review_enter, R.anim.annual_stay)
            }
        }
    }
}
