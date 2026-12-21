package com.sennagiapp.mgaide.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context

/** 紧凑播放小部件（2×1）：小封面 + 歌名 + 播放/暂停。 */
class MusicPlayerPadWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        PadWidgetCore.refreshPlayer(
            context,
            MusicWidgetCore.stateTitle(context),
            MusicWidgetCore.stateIsPlaying(context),
            MusicWidgetCore.cachedCover(context),
        )
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        PadWidgetCore.refreshPlayer(
            context,
            MusicWidgetCore.stateTitle(context),
            MusicWidgetCore.stateIsPlaying(context),
            MusicWidgetCore.cachedCover(context),
        )
    }
}
