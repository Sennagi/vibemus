package com.sennagiapp.mgaide.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.util.TypedValue
import android.widget.RemoteViews
import com.sennagiapp.mgaide.R

/**
 * 紧凑规格（桌面目录里单独列的 2×1 / 1×1）专用渲染。
 *
 * 与标准 4×2 完全分开：标准那套布局里没有紧凑版的控件，塞进 1×1 会被裁成残片。
 * 这里各自用最小布局，但与标准规格一样参与「小组件适应布局」五档补偿：
 * 档位补偿是整卡外边距，加在最外层容器，让桌面所有小部件随档位一致内缩。
 */
internal object PadWidgetCore {

    private fun defaultPlayerSize() = WidgetSize(180, 60)


    fun refreshPlayer(context: Context, title: String?, isPlaying: Boolean, cover: Bitmap?) {
        val manager = AppWidgetManager.getInstance(context) ?: return
        val ids = manager.getAppWidgetIds(ComponentName(context, MusicPlayerPadWidgetProvider::class.java))
        for (id in ids) {
            runCatching {
                manager.updateAppWidget(id, renderPlayer(context, manager, id, title, isPlaying, cover))
            }
        }
    }

    private fun renderPlayer(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        title: String?,
        isPlaying: Boolean,
        cover: Bitmap?,
    ): RemoteViews {
        val sizes = widgetRenderSizes(manager, appWidgetId, defaultPlayerSize())
        val dark = WidgetStyleStore.resolveDark(context, WidgetStyleStore.KEY_PLAYER, cover)
        val palette = widgetPalette(dark)
        val safeCover = cover?.let { c ->
            if (c.config == Bitmap.Config.HARDWARE) c.copy(Bitmap.Config.ARGB_8888, false) else c
        }
        val coverArt = safeCover?.let { squareCoverBitmap(it, 160) }
        return widgetResponsiveViews(
            sizes.map { size ->
                size to playerViews(context, size, palette, title, isPlaying, cover, coverArt)
            }
        )
    }

    private fun playerViews(
        context: Context,
        size: WidgetSize,
        palette: WidgetPalette,
        title: String?,
        isPlaying: Boolean,
        cover: Bitmap?,
        coverArt: Bitmap?,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_music_player_pad)
        val density = context.resources.displayMetrics.density
        // 与其他小部件同口径：档位补偿是整卡外边距，加在最外层容器，背景一起内缩。
        val (padTopDp, padBottomDp) = WidgetStyleStore.verticalPaddingDp(
            WidgetStyleStore.loadLayoutMode(context),
        )

        views.setImageViewBitmap(
            R.id.widget_background,
            composeWidgetBackground(
                context, WidgetStyleStore.KEY_PLAYER, cover,
                size.widthDp, (size.heightDp - padTopDp - padBottomDp).toInt(),
                dark = palette.isDark,
            )
        )
        applyWidgetBackgroundOutline(views, R.id.widget_background, compact = true)
        // 同 MusicPlayerWidgetProvider 的封面可见性残留问题：非空分支必须显式写回 VISIBLE，
        // 否则「曾经拿不到封面」会让封面永久 GONE（RemoteViews 增量 apply 不重置未设置的属性）。
        if (coverArt != null) {
            views.setViewVisibility(R.id.widget_cover, android.view.View.VISIBLE)
            views.setImageViewBitmap(R.id.widget_cover, coverArt)
        } else {
            views.setViewVisibility(R.id.widget_cover, android.view.View.GONE)
        }

        val openApp = MusicWidgetCore.openAppPendingIntent(context)
        views.setOnClickPendingIntent(R.id.widget_background, openApp)
        views.setOnClickPendingIntent(R.id.widget_title, openApp)
        views.setOnClickPendingIntent(R.id.widget_state_label, openApp)

        views.setTextViewText(R.id.widget_title, title?.ifBlank { null } ?: "未播放")
        views.setTextViewText(
            R.id.widget_state_label,
            if (isPlaying) "正在播放" else "继续播放",
        )
        views.setTextColor(R.id.widget_title, palette.title)
        views.setTextColor(R.id.widget_state_label, palette.state)
        // DIP 单位 = 不吃系统字体缩放（与 4×2 标准版同口径）。
        views.setTextViewTextSize(
            R.id.widget_title, TypedValue.COMPLEX_UNIT_DIP, 14f,
        )
        views.setTextViewTextSize(
            R.id.widget_state_label, TypedValue.COMPLEX_UNIT_DIP, 11f,
        )

        views.setImageViewResource(
            R.id.widget_play_pause,
            if (isPlaying) R.drawable.mg_ic_widget_pause else R.drawable.mg_ic_widget_play,
        )
        views.setInt(R.id.widget_prev, "setColorFilter", palette.iconTint)
        views.setInt(R.id.widget_play_pause, "setColorFilter", palette.iconTint)
        views.setInt(R.id.widget_next, "setColorFilter", palette.iconTint)
        views.setOnClickPendingIntent(
            R.id.widget_prev,
            MusicWidgetCore.servicePendingIntent(context, 102, "ACTION_PREVIOUS"),
        )
        views.setOnClickPendingIntent(
            R.id.widget_play_pause,
            MusicWidgetCore.servicePendingIntent(context, 100, "ACTION_PLAY_PAUSE"),
        )
        views.setOnClickPendingIntent(
            R.id.widget_next,
            MusicWidgetCore.servicePendingIntent(context, 101, "ACTION_NEXT"),
        )

        views.setViewPadding(
            R.id.widget_container,
            0,
            (padTopDp * density).toInt(),
            0,
            (padBottomDp * density).toInt(),
        )
        // 卡片内边距四边相等：封面离卡片上、下、左三侧的距离一致（2026-12-13 用户
        // 「专辑图的上下边距还行，但是左边距太小，没有对齐上下边距」）。此前左右各 6dp，
        // 而封面靠 layout_margin 上下各让 6dp，左侧因此比上下少 6dp。
        // 上面的值只定卡片的高度，封面的实际边长随它走；这里不再给封面单独加 margin。
        views.setViewPadding(
            R.id.widget_pad_row,
            (PAD_PADDING_DP * density).toInt(),
            (PAD_PADDING_DP * density).toInt(),
            (PAD_PADDING_DP * density).toInt(),
            (PAD_PADDING_DP * density).toInt(),
        )
        return views
    }

    /** 紧凑小部件卡片的内容内边距（四边同值）。 */
    private const val PAD_PADDING_DP = 6

}
