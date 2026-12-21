package com.sennagiapp.mgaide.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.sennagiapp.mgaide.MainActivity
import com.sennagiapp.mgaide.R
import com.sennagiapp.mgaide.service.PlaybackService
import java.io.File

/**
 * 音乐小部件核心：播放 / 歌词 / 快捷三种小部件共用的渲染、状态持久化与控制接线。
 *
 * 版式口径（对齐课程表组件）：
 * - 背景位图只含「壁纸/模糊封面 + 压暗 + 圆角」，封面与文字是独立视图，各自跟实际尺寸排版；
 * - API31+ 按桌面回报的候选尺寸逐包一份 RemoteViews，低版本退回横/竖两种；
 * - 每次 updateAppWidget 都吞掉异常：位图过大会抛事务超限，不能让桌面刷新把 App 带崩。
 */
internal object MusicWidgetCore {

    const val ACTION_UPDATE_WIDGET = "com.sennagiapp.mgaide.widget.ACTION_UPDATE"

    private const val PREFS = "widget_music_state"
    private const val KEY_TITLE = "title"
    private const val KEY_IS_PLAYING = "isPlaying"
    private const val COVER_FILE = "widget_cover.png"

    private const val COVER_CACHE_MAX = 640

    /** 封面缓存文件的写锁：WidgetUpdater 每次刷新都新起协程，并发写同一文件会写出坏 PNG。 */
    private val COVER_WRITE_LOCK = Any()

    /** 封面四周留白：固定 10dp；封面边长 = 小部件高度 − 2×10dp，恒为正方形 */
    private fun contentMarginDp(): Int = 10

    fun layoutId(): Int = R.layout.widget_music_player

    internal fun defaultSize() = WidgetSize(360, 120)

    /**
     * 实时解码封面所需边长（px）：按三种小部件当前实际高度计算封面边长需求，
     * 乘超采样系数覆盖合成端放大链路。上限 512：更大的部件显示端只会等比缩小。
     */
    fun targetCoverPx(context: Context): Int {
        val manager = AppWidgetManager.getInstance(context) ?: return 384
        val density = context.resources.displayMetrics.density
        var need = 0f
        val specs = listOf(
            MusicPlayerWidgetProvider::class.java to 120,
            MusicPlayerPadWidgetProvider::class.java to 55,
        )
        for ((cls, fallbackH) in specs) {
            val ids = manager.getAppWidgetIds(ComponentName(context, cls))
            for (id in ids) {
                val hDp = manager.getAppWidgetOptions(id)
                    .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, fallbackH)
                need = maxOf(need, hDp * density)
            }
        }
        if (need <= 0f) return 384
        return (need * 1.25f).toInt().coerceIn(320, 512)
    }

    /** App 内播放状态变化 → 落盘并刷新三种小部件。 */
    fun updateAll(
        context: Context,
        title: String?,
        artist: String?,
        coverBitmap: Bitmap?,
        isPlaying: Boolean
    ) {
        try {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TITLE, title)
                .putBoolean(KEY_IS_PLAYING, isPlaying)
                .apply()
            if (coverBitmap != null) {
                val scaled = downscaleBitmap(coverBitmap, COVER_CACHE_MAX)
                writeCoverAtomically(context, scaled)
            }
        } catch (_: Exception) {
        }
        refreshAll(context)
    }

    /**
     * 原子写封面缓存。
     *
     * 2026-12-03 用户「左侧经常会丢失专辑图的显示」的**第二个根因**：
     * 原来直接 `File(filesDir, COVER_FILE).outputStream()` —— 这个流一打开就**截断**原文件。
     * 于是只要 `compress` 抛异常、或进程在这几十毫秒里被回收，缓存就变成 0 字节/半截 PNG，
     * 下一次 `cachedCover` 的 `BitmapFactory.decodeFile` 解不出来 → 返回 null → 封面消失。
     * 而 WidgetUpdater 每次刷新都新起一个 CoroutineScope，两首歌连着切时
     * 两个线程会同时往同一个文件里写，交错写出的 PNG 同样是坏的。
     *
     * 修法：先写同目录临时文件，成功后再 `renameTo` 顶替（rename 在同一文件系统上是原子的）。
     * 中途失败只会污染临时文件，旧封面完好无损。写操作本身加锁，串行化并发刷新。
     */
    private fun writeCoverAtomically(context: Context, bitmap: Bitmap) {
        synchronized(COVER_WRITE_LOCK) {
            val target = File(context.filesDir, COVER_FILE)
            val temp = File(context.filesDir, "$COVER_FILE.tmp")
            runCatching {
                temp.outputStream().use { out ->
                    if (!bitmap.compress(Bitmap.CompressFormat.PNG, 90, out)) {
                        error("cover compress failed")
                    }
                    out.flush()
                }
                // renameTo 在目标已存在时行为依赖实现：先删旧再改名，仍比原地覆盖安全
                //（删完到改名之间失败只会短暂无封面，下一次刷新自动恢复，不会留下坏文件）
                if (target.exists() && !target.delete()) {
                    error("cover target delete failed")
                }
                if (!temp.renameTo(target)) {
                    error("cover rename failed")
                }
            }.onFailure {
                runCatching { temp.delete() }
            }
        }
    }

    /** 按当前落盘状态重绘两个小部件（换壁纸/改外观后也走这里）。 */
    fun refreshAll(context: Context) {
        val title = stateTitle(context)
        val isPlaying = stateIsPlaying(context)
        val cover = cachedCover(context)
        pushToWidgets(context, title = title, isPlaying = isPlaying, cover = cover)
        // 2026-12-12 精简：歌词 / 快捷 2×2 / 快捷 1×1 三个小部件已删除，
        // 只保留手机 4×2 与平板 2×1 两个播放控制小部件。
        PadWidgetCore.refreshPlayer(context, title, isPlaying, cover)
    }

    internal fun stateTitle(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TITLE, null)

    internal fun stateIsPlaying(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_IS_PLAYING, false)

    fun pushToWidgets(
        context: Context,
        title: String?,
        isPlaying: Boolean,
        cover: Bitmap?
    ) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(context, MusicPlayerWidgetProvider::class.java))
        for (id in ids) {
            runCatching {
                manager.updateAppWidget(
                    id,
                    renderForId(context, manager, id, title, isPlaying, cover)
                )
            }
        }
    }

    /** 按启动器回报的候选尺寸逐个渲染，交给桌面按实际大小挑。 */
    fun renderForId(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        title: String?,
        isPlaying: Boolean,
        cover: Bitmap?
    ): RemoteViews {
        val sizes = widgetRenderSizes(manager, appWidgetId, defaultSize())
        val style = WidgetStyleStore.loadStyle(context, WidgetStyleStore.KEY_PLAYER)
        val dark = WidgetStyleStore.resolveDark(context, WidgetStyleStore.KEY_PLAYER, cover)
        val palette = widgetPalette(dark)
        val safeCover = cover?.let { c ->
            if (c.config == Bitmap.Config.HARDWARE) c.copy(Bitmap.Config.ARGB_8888, false) else c
        }
        val coverArt = safeCover?.let { squareCoverBitmap(it, targetCoverPx(context)) }
        return widgetResponsiveViews(
            sizes.map { size ->
                size to renderPlayerAt(context, size, style, palette, title, isPlaying, safeCover, coverArt)
            }
        )
    }

    private fun renderPlayerAt(
        context: Context,
        size: WidgetSize,
        style: WidgetStyleStore.Style,
        palette: WidgetPalette,
        title: String?,
        isPlaying: Boolean,
        cover: Bitmap?,
        coverArt: Bitmap?,
    ): RemoteViews {
        val wDp = size.widthDp
        val hDp = size.heightDp
        val margin = contentMarginDp()
        val views = RemoteViews(context.packageName, layoutId())
        val density = context.resources.displayMetrics.density
        // 适应布局补偿是「整卡外边距」（与 Nexio 课程表同口径）：加在最外层容器，
        // 背景和卡片一起内缩；卡片内部留白始终固定，不再按档位挤内容。
        val (padTopDp, padBottomDp) = WidgetStyleStore.verticalPaddingDp(
            WidgetStyleStore.loadLayoutMode(context),
        )

        views.setImageViewBitmap(
            R.id.widget_background,
            composeWidgetBackground(
                context, WidgetStyleStore.KEY_PLAYER, cover, wDp,
                (hDp - padTopDp - padBottomDp).toInt(), dark = palette.isDark,
            )
        )
        applyWidgetBackgroundOutline(views, R.id.widget_background)
        // 2026-12-03 用户「左侧经常会丢失专辑图的显示」：
        //
        // 根因是 RemoteViews 的**可见性会残留**。RemoteViews 走的是增量 apply，
        // 只有本次显式 set 过的属性才会被改；宿主 View 上一次被置成 GONE 之后，
        // 只要下一次渲染没再碰这个属性，它就永远是 GONE。
        //
        // 这里原来正是这个毛病：非空分支只 setImageViewBitmap、从不把可见性改回 VISIBLE，
        // 于是「曾经有一次封面拿不到」= 封面**永久消失**，文字列顶到卡片左缘。
        // 而 WidgetUpdater 在 Coil 失败时会走 onError 传 null，网络一抖就命中。
        //
        // 修法：两条分支都显式写可见性，不依赖宿主的上一次状态。
        if (coverArt != null) {
            views.setViewVisibility(R.id.widget_cover, View.VISIBLE)
            views.setImageViewBitmap(R.id.widget_cover, coverArt)
        } else {
            views.setViewVisibility(R.id.widget_cover, View.GONE)
        }

        val openAppPendingIntent = openAppPendingIntent(context)
        views.setOnClickPendingIntent(R.id.widget_background, openAppPendingIntent)
        views.setOnClickPendingIntent(R.id.widget_title, openAppPendingIntent)
        views.setOnClickPendingIntent(R.id.widget_state_label, openAppPendingIntent)

        views.setTextViewText(R.id.widget_title, title?.ifBlank { null } ?: "未播放")
        views.setTextViewText(
            R.id.widget_state_label,
            if (isPlaying) "正在播放" else "继续播放"
        )
        views.setTextColor(R.id.widget_title, palette.title)
        views.setTextColor(R.id.widget_state_label, palette.state)
        // DIP 单位 = 不吃系统字体缩放；字号随自定义倍率联动
        views.setTextViewTextSize(
            R.id.widget_title, TypedValue.COMPLEX_UNIT_DIP, 18f * style.textScale,
        )
        views.setTextViewTextSize(
            R.id.widget_state_label, TypedValue.COMPLEX_UNIT_DIP, 12f * style.textScale,
        )
        views.setImageViewResource(
            R.id.widget_play_pause,
            if (isPlaying) R.drawable.mg_ic_widget_pause else R.drawable.mg_ic_widget_play
        )
        views.setInt(R.id.widget_prev, "setColorFilter", palette.iconTint)
        views.setInt(R.id.widget_play_pause, "setColorFilter", palette.iconTint)
        views.setInt(R.id.widget_next, "setColorFilter", palette.iconTint)

        // 外边距加在最外层（左右 0 / 上下按档位），背景与卡片一起内缩；
        // 内容列只保留固定的 margin，档位不再改变卡片内部边距（用户口径）。
        views.setViewPadding(
            R.id.widget_container,
            0,
            (padTopDp * density).toInt(),
            0,
            (padBottomDp * density).toInt(),
        )
        views.setViewPadding(
            R.id.widget_root,
            (margin * density).toInt(),
            (margin * density).toInt(),
            (margin * density).toInt(),
            (margin * density).toInt(),
        )

        views.setOnClickPendingIntent(R.id.widget_prev, servicePendingIntent(context, 102, "ACTION_PREVIOUS"))
        views.setOnClickPendingIntent(R.id.widget_play_pause, servicePendingIntent(context, 100, "ACTION_PLAY_PAUSE"))
        views.setOnClickPendingIntent(R.id.widget_next, servicePendingIntent(context, 101, "ACTION_NEXT"))
        return views
    }

    internal fun openAppPendingIntent(context: Context): PendingIntent {
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            action = "com.sennagiapp.mgaide.widget.OPEN_APP"
        }
        return PendingIntent.getActivity(
            context, 0, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    internal fun servicePendingIntent(
        context: Context,
        requestCode: Int,
        action: String
    ): PendingIntent {
        val intent = Intent(context, PlaybackService::class.java).apply { this.action = action }
        return PendingIntent.getForegroundService(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun cachedCover(context: Context): Bitmap? {
        val file = File(context.filesDir, COVER_FILE)
        if (!file.exists() || file.length() <= 0L) return null
        // decodeFile 对半截/损坏的 PNG 返回 null 而不是抛异常。这里用 runCatching 兜住
        // 极端情况（OOM / 文件被并发改名），让调用方统一按「无封面」处理，
        // 而不是让异常一路冒到 AppWidgetProvider 把整个刷新打断。
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun onAppWidgetUpdate(
        context: Context,
        manager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val title = stateTitle(context)
        val isPlaying = stateIsPlaying(context)
        val cover = cachedCover(context)
        for (id in appWidgetIds) {
            runCatching {
                manager.updateAppWidget(id, renderForId(context, manager, id, title, isPlaying, cover))
            }
        }
    }

    fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
    ) {
        runCatching {
            manager.updateAppWidget(
                appWidgetId,
                renderForId(
                    context, manager, appWidgetId,
                    stateTitle(context), stateIsPlaying(context), cachedCover(context),
                )
            )
        }
    }
}

/** 音乐小部件（4×2） */
class MusicPlayerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        MusicWidgetCore.onAppWidgetUpdate(context, appWidgetManager, appWidgetIds)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle
    ) {
        MusicWidgetCore.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == MusicWidgetCore.ACTION_UPDATE_WIDGET) {
            MusicWidgetCore.updateAll(
                context,
                intent.getStringExtra("title"),
                null,
                MusicWidgetCore.cachedCover(context),
                intent.getBooleanExtra("isPlaying", false)
            )
            return
        }
        super.onReceive(context, intent)
    }

    companion object {
        /** App 内（WidgetUpdater）调用的刷新入口：同步播放器及紧凑变体 */
        fun updateWidget(
            context: Context,
            title: String?,
            artist: String?,
            coverBitmap: Bitmap?,
            isPlaying: Boolean
        ) {
            MusicWidgetCore.updateAll(context, title, artist, coverBitmap, isPlaying)
        }
    }
}
