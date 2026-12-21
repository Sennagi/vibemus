package com.sennagiapp.mgaide.ui.player

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.platform.LocalContext
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.ui.home.PlayerOverlayScreen
import com.sennagiapp.mgaide.ui.components.playback.PlayerSheetTransitionState
import com.sennagiapp.mgaide.viewmodel.MusicViewModel
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 播放器皮肤（2026-10-24 用户口径：类似网易云的播放器样式切换，各皮肤界面差异可以很大）。
 *
 * ## 皮肤契约（新皮肤必读）
 *
 * 播放界面不是孤立页面——它被三套基础设施深度耦合，任何皮肤都必须继续满足：
 *
 * 1. **几何上报**：由宿主 [FullScreenPlayerOverlay]（HomeNavigation）的外层整屏 Box 统一挂
 *    `reportFullPlayerSheetGeometry`，皮肤无需关心；皮肤根布局必须 `fillMaxSize`。
 * 2. **两路图层录制**（mini→播放界面一镜到底的素材）：宿主把
 *    [sheetBackgroundLayer]（背景：底色/流光/模糊封面）与 [sheetContentLayer]（其余内容）
 *    传给皮肤，皮肤用 `Modifier.recordPlayerSheetLayer(state, layer, role)` 挂到对应节点上。
 *    形态简单的皮肤可以在同一个节点连挂两路（参考手写歌词页）。**缺任何一路，过渡整段画不出东西**。
 *    ⚠️ 录制的内容在过渡容器还小时会被"幕布式揭示"裁剪——皮肤上线前实际过一遍
 *    mini→展开的过渡，确认半开状态不穿帮。
 * 3. **封面飞行**（可选）：皮肤在其封面位置用 `PlayerArtwork`（共享组件，含呼吸/翻转），
 *    并在 `onArtworkGeometryChanged` 里上报 `PlayerSheetArtworkAnchor.COVER_PAGE` 锚点——
 *    飞行层落点与封面逐像素重合。**没有封面的皮肤**把 `activeArtworkAnchor` 置 null
 *    （`PlayerSheetArtworkAnchor` 分槽机制已预埋），过渡自动降级为两侧淡入淡出。
 *
 * 交互语义：下拉关闭手势已由宿主统一挂（内层可滚区域先消费）；点击播放/暂停、拖动进度条
 * 由皮肤自行用共享组件拼装——可复用件：`LyricsView`、`InteractiveProgressBar`、
 * `MeloxPlayPauseButton`/`MeloxTrackSkipButton`、`PlayerArtwork`、`playerSheetDragGesture`。
 *
 * 皮肤私有的页面态（如默认皮肤的播放/歌词 pager 页码、平板沉浸模式）**留在皮肤组件内部**
 * （rememberSaveable），不上提宿主——避免皮肤间互串。
 */
enum class PlayerSkin(val fallbackTitle: String, val fallbackSummary: String) {
    /** 经典皮肤：现 PlayerOverlayScreen（竖屏播放/歌词 pager + 横屏分栏 + 平板沉浸），方形 squircle 封面 */
    DEFAULT("经典", "播放/歌词双页，横屏分栏与平板沉浸"),

    /** 黑胶皮肤：布局与经典一致，专辑图整体替换为黑胶唱片（播放页/mini/过渡飞行/歌词页小图同一套） */
    VINYL("黑胶", "布局同经典，专辑图为黑胶唱片"),
    ;

    /**
     * 展示名。不能写成 enum 构造参数里的 `tr(...)`：enum 常量在**类加载期**就固定了，
     * 那时读不到运行时语言，切换语言后不会变。所以文案在渲染时实时取。
     */
    val title: String
        get() = when (this) {
            DEFAULT -> tr("经典", ja = "クラシック", en = "Classic", hk = "經典")
            VINYL -> tr("黑胶", ja = "レコード", en = "Vinyl", hk = "黑膠")
        }

    val summary: String
        get() = when (this) {
            DEFAULT -> tr(
                "播放/歌词双页，横屏分栏与平板沉浸",
                ja = "再生／歌詞の2ページ。横向きは分割、タブレットはイマーシブ",
                en = "Play and lyrics pages, split landscape, tablet immersive",
                hk = "播放／歌詞雙頁，橫屏分欄同平板沉浸"
            )
            VINYL -> tr(
                "布局同经典，专辑图为黑胶唱片",
                ja = "レイアウトはクラシックと同じ。カバーがレコード盤になります",
                en = "Same layout as classic, with a vinyl disc cover",
                hk = "佈局同經典一樣，專輯圖係黑膠唱片"
            )
        }

    companion object {
        const val PREF_KEY = "player_skin"

        fun fromPrefs(context: Context): PlayerSkin {
            val raw = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
                .getString(PREF_KEY, null) ?: return DEFAULT
            return runCatching { PlayerSkin.valueOf(raw) }.getOrDefault(DEFAULT)
        }

        fun save(context: Context, skin: PlayerSkin) {
            context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
                .edit().putString(PREF_KEY, skin.name).apply()
        }
    }
}

/**
 * 当前播放器皮肤的组合通道：NavGraph 主壳 provide（rememberPlayerSkin 可观察），
 * mini 播放器 / 播放页封面 / 过渡飞行层 / 歌词页小图各自读取——皮肤切换全套联动。
 */
val LocalPlayerSkin = androidx.compose.runtime.compositionLocalOf<PlayerSkin> { PlayerSkin.DEFAULT }

/**
 * 黑胶盘面样式（2026-11-18 用户口径：「黑胶模式下的外观在最底下新增黑胶样式选择，
 * 现在在用的叫网易云，新增的这个叫光锥」）。
 *
 * 两套贴图都是一张带透明洞的整盘 PNG：封面画在盘后、从洞中露出，盘面在上旋转。
 * 洞的大小随贴图走（[coverFraction] = 透明洞直径 / 盘直径，实测自贴图），
 * 渲染侧（播放页/mini/歌词小图/过渡飞行层）按当前样式取贴图与洞径——四处必须同一套，
 * 过渡落点才严丝合缝。
 */
enum class VinylDiscStyle(
    val fallbackLabel: String,
    val textureRes: Int,
    /** 封面直径 / 盘直径（贴图透明洞的实测占比） */
    val coverFraction: Float,
) {
    NETEASE("网易云", R.drawable.vinyl_disc, 0.704f),
    LIGHT_CONE("光锥", R.drawable.vinyl_disc_lightcone, 0.527f),
    ;

    /** 展示名，理由同 [PlayerSkin.title]：enum 常量读不到运行时语言。 */
    val label: String
        get() = when (this) {
            NETEASE -> tr("网易云", ja = "NetEase", en = "NetEase", hk = "網易雲")
            LIGHT_CONE -> tr("光锥", ja = "ライトコーン", en = "Light cone", hk = "光錐")
        }

    companion object {
        const val PREF_KEY = "vinyl_disc_style"

        fun fromPrefs(context: Context): VinylDiscStyle {
            val raw = context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
                .getString(PREF_KEY, null) ?: return NETEASE
            return runCatching { VinylDiscStyle.valueOf(raw) }.getOrDefault(NETEASE)
        }

        fun save(context: Context, style: VinylDiscStyle) {
            context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
                .edit().putString(PREF_KEY, style.name).apply()
        }
    }
}

/** 黑胶盘面样式的组合通道：NavGraph 主壳 provide，渲染侧只读。 */
val LocalVinylDiscStyle = androidx.compose.runtime.compositionLocalOf { VinylDiscStyle.NETEASE }

/** 黑胶样式的可观察状态（编辑面板选择即时联动全部黑胶渲染面） */
@Composable
fun rememberVinylDiscStyleState(): androidx.compose.runtime.MutableState<VinylDiscStyle> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(VinylDiscStyle.fromPrefs(context)) }
    DisposableEffect(context) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == VinylDiscStyle.PREF_KEY) {
                state.value = runCatching {
                    VinylDiscStyle.valueOf(p.getString(key, null) ?: VinylDiscStyle.NETEASE.name)
                }.getOrDefault(VinylDiscStyle.NETEASE)
            }
        }
        context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
                .unregisterOnSharedPreferenceChangeListener(listener)
        }
    }
    return state
}

/**
 * 黑胶盘旋转状态（**全局共享单例**）：mini / 播放页 / 歌词页 / 过渡飞行层读同一个角度值，
 * 旋转跨组件连续——过渡中飞行层的盘与两端真实盘的角度天然一致，落点无跳变。
 * graphicsLayer 里读取：角度变化只更新变换矩阵，不触发盘面重绘。
 */
object VinylRotation {
    /**
     * 盘面角度（度），恒在 0..360 之间。
     *
     * ⚠️ 用普通快照状态，**不要**改回 `Animatable` + `animateTo(angle + 360, tween(10s))`：
     * 那种写法每转完一圈都要先 `snapTo(angle % 360)` 再起一条新动画，而新动画的起始帧
     * 要晚一帧 —— 盘面于是每 10 秒"顿"约 0.6°（300dp 的盘缘上是 1.5dp 的跳），
     * 就是 2026-11-04 用户反馈的"黑胶模式下专辑图旋转有时候一卡一卡的"。
     * 现在由 [DriveVinylRotation] 逐帧按**真实帧间隔**累加：没有周期性的重启点，
     * 偶尔掉一帧也只是按实际经过时间补上，不会再形成节奏性的顿挫。
     */
    val angle = androidx.compose.runtime.mutableFloatStateOf(0f)

    /** 冻结（编辑模式）：驱动循环暂停推进，配合外部回正动画把盘面停平 */
    var frozen by androidx.compose.runtime.mutableStateOf(false)

    /**
     * 一镜到底过渡窗口（含手指按下的预热段）暂停推进（2026-11-04 性能口径）。
     *
     * 过渡期间两路离屏图层（FULL_BACKGROUND / FULL_CONTENT）在"未落定"窗口里持续录制，
     * 而黑胶盘每帧都在转 —— 旋转就是**内容变化**，于是内容层每帧整屏重录一次，
     * 背景流光 30fps 再叠一层，落在容器变形上就是掉帧。冻结这几百毫秒把它变回
     * "只有进度条/流光在动"，过渡结束自动从当前角度续转，肉眼几乎无感。
     */
    var transitionHold by androidx.compose.runtime.mutableStateOf(false)
}

/**
 * 就近回正：把盘面角度动画到**最近的 360 整倍数**（视觉上回到 12 点方向停平），
 * 由编辑态进入 / 「禁用旋转封面」开关的接线点调用。
 */
suspend fun settleVinylUpright(durationMillis: Int = 400) {
    val current = VinylRotation.angle.value
    val target = (Math.round(current / 360.0)) * 360f
    if (target != current) {
        androidx.compose.animation.core.animate(
            initialValue = current,
            targetValue = target,
            animationSpec = androidx.compose.animation.core.tween(
                durationMillis = durationMillis,
                easing = androidx.compose.animation.core.FastOutSlowInEasing,
            ),
        ) { value, _ -> VinylRotation.angle.value = value }
    }
}

/**
 * 黑胶旋转驱动（全 App 唯一驱动源，在 NavGraph 主壳调用）：
 * 播放中以 10s/圈匀速推进（LinearEasing）；暂停停在当前角度，恢复从原角度续转。
 * 每圈先归一化（%360）防止浮点精度随时间丢失。
 *
 * 「禁用旋转封面」（2026-10-30 编辑面板，按皮肤记忆）开启时：盘面就近回正并停住，
 * 恢复关闭后从停平的角度继续转。注意本函数在 LocalPlayerSkin provide 之前调用，
 * 皮肤要经 [rememberPlayerSkin] 直读偏好。
 */
@Composable
fun DriveVinylRotation(isPlaying: Boolean) {
    val skin = rememberPlayerSkin()
    val disableRotating by com.sennagiapp.mgaide.ui.settings.rememberDisableRotatingCoverState(skin)
    // 放在 LaunchedEffect 的 key 里：过渡一开始就重启协程（逐帧循环停住，角度原地保留）；
    // 过渡结束再重启 → 从停下的角度接着转，无需外部回正也不跳变。
    val transitionHold = VinylRotation.transitionHold
    androidx.compose.runtime.LaunchedEffect(isPlaying, disableRotating, transitionHold) {
        when {
            disableRotating -> {
                VinylRotation.frozen = true
                settleVinylUpright()
            }

            !isPlaying -> return@LaunchedEffect

            else -> {
                // 逐帧推进（见 [VinylRotation.angle] 的 KDoc）：一条循环跑到被 key 取消为止，
                // 中途**没有**"一圈结束→snapTo→重新起动画"的重启点。
                var lastFrameNanos = 0L
                while (true) {
                    androidx.compose.runtime.withFrameNanos { frameNanos ->
                        val previous = lastFrameNanos
                        lastFrameNanos = frameNanos
                        if (previous == 0L) return@withFrameNanos
                        // 编辑模式冻结：不推进（角度原地保留，解冻后从当前角度续转）
                        if (VinylRotation.frozen) return@withFrameNanos
                        // 按真实帧间隔累加：掉帧时角度自动补上，不会让盘面"越转越慢"。
                        // 上限夹住"应用挂起后回到前台"的巨大间隔 —— 否则盘面会瞬间转过一大截。
                        val deltaSeconds =
                            (frameNanos - previous).coerceIn(0L, MAX_VINYL_FRAME_STEP_NANOS) /
                                1_000_000_000f
                        val next = VinylRotation.angle.value +
                            deltaSeconds * VINYL_DEGREES_PER_SECOND
                        // 每帧归一化：值永远在 0..360，浮点精度不会随时间劣化；
                        // 回卷的那一帧只是把 360.2 写成 0.2，视觉上是同一个角度（无跳变）。
                        VinylRotation.angle.value = next % 360f
                    }
                }
            }
        }
    }
}

/** 黑胶转速：10 秒一圈。 */
private const val VINYL_DEGREES_PER_SECOND = 360f / 10f

/** 单帧最多推进的真实时间（ns）：100ms 以内按实际补齐，超过就当作"刚回到前台"。 */
private const val MAX_VINYL_FRAME_STEP_NANOS = 100_000_000L

/**
 * 皮肤选择的可观察状态（设置页写 prefs → 播放界面即时切换）。
 * SharedPreferences 变更监听注册在组合期，离开组合即注销。
 */
@Composable
fun rememberPlayerSkin(): PlayerSkin {
    val context = LocalContext.current
    var skin by remember { mutableStateOf(PlayerSkin.fromPrefs(context)) }
    DisposableEffect(context) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { p, key ->
            if (key == PlayerSkin.PREF_KEY) {
                skin = runCatching {
                    PlayerSkin.valueOf(p.getString(PlayerSkin.PREF_KEY, null) ?: PlayerSkin.DEFAULT.name)
                }.getOrDefault(PlayerSkin.DEFAULT)
            }
        }
        context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
            .registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
                .unregisterOnSharedPreferenceChangeListener(listener)
        }
    }
    return skin
}

/**
 * 皮肤分发宿主：按用户选择的皮肤把参数原样透传给对应皮肤组件。
 *
 * 挂在 [com.sennagiapp.mgaide.ui.home.FullScreenPlayerOverlay] 内层——其外层已统一挂
 * 几何上报（reportFullPlayerSheetGeometry）、下拉关闭手势与屏幕圆角裁剪，
 * 皮肤只需要满足契约中的"两路图层录制 + 封面锚点"两条。
 */
@Composable
fun PlayerSkinHost(
    onBack: () -> Unit,
    viewModel: MusicViewModel,
    onOpenMusicActionSheet: () -> Unit,
    pagerScrollEnabled: Boolean,
    sheetState: PlayerSheetTransitionState?,
    sheetBackgroundLayer: GraphicsLayer?,
    sheetContentLayer: GraphicsLayer?,
) {
    val skin = rememberPlayerSkin()
    when (skin) {
        // 黑胶与经典共用同一布局组件：差异在专辑图绘制（PlayerArtwork / 飞行层读
        // LocalPlayerSkin 自适应），mini 与过渡态经同一 CompositionLocal 全套联动。
        PlayerSkin.DEFAULT, PlayerSkin.VINYL -> PlayerOverlayScreen(
            onBack = onBack,
            viewModel = viewModel,
            onOpenMusicActionSheet = onOpenMusicActionSheet,
            pagerScrollEnabled = pagerScrollEnabled,
            sheetState = sheetState,
            sheetBackgroundLayer = sheetBackgroundLayer,
            sheetContentLayer = sheetContentLayer,
        )
    }
}
