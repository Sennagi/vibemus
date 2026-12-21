package com.sennagiapp.mgaide.ui.home

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.ui.i18n.tr

/**
 * 「近期上新」可选的显示来源。
 *
 * 2026-11-30 用户「近期上新标题右侧加一个设置编辑按钮…默认只显示常规曲库（也就是现状），
 * 可以选择是否显示线下 Live、直播切片的上新」。
 *
 * 三个来源各自对应曲库页已有的分栏数据源，不是新接口：
 *  · [Library] → `qukuList`（常规曲库，**默认开启**，即改动前的现状）
 *  · [Live]    → `liveList`（线下 Live）
 *  · [Slice]   → `sliceList`（直播切片）
 */
internal enum class RecentSource(val fallbackLabel: String, val defaultOn: Boolean) {
    Library("常规曲库", true),
    Live("线下Live", false),
    Slice("直播切片", false);

    /**
     * 展示用的来源名。同 [AudioCategory.title]：enum 常量在类加载期固定，
     * 读不到运行时语言，所以文案在渲染时实时取。
     */
    val label: String
        get() = when (this) {
            Library -> tr("常规曲库", ja = "通常ライブラリ", en = "Library", hk = "常規曲庫")
            Live -> tr("线下Live", ja = "ライブ", en = "Live", hk = "線下Live")
            Slice -> tr("直播切片", ja = "配信切り抜き", en = "Stream clips", hk = "直播切片")
        }

    companion object {
        /** 存盘格式：逗号分隔的 enum name（与 audio_section_order 同一套写法）。 */
        fun decode(raw: String?): Set<RecentSource> {
            if (raw.isNullOrBlank()) return entries.filter { it.defaultOn }.toSet()
            val parsed = raw.split(',')
                .mapNotNull { name -> entries.firstOrNull { it.name == name } }
                .toSet()
            // 一个都没解析出来时回落到默认，避免脏数据导致整块空白。
            return parsed.ifEmpty { entries.filter { it.defaultOn }.toSet() }
        }

        fun encode(sources: Set<RecentSource>): String =
            entries.filter { it in sources }.joinToString(",") { it.name }
    }
}

private const val RECENT_SOURCES_KEY = "audio_recent_sources"

/**
 * 「近期上新」显示来源的持久状态。
 *
 * 存在 `mgaide_prefs`（[PrefsFiles.Settings]）里，与音频页板块排序（`audio_section_order`）
 * 同一个文件、同一套「逗号分隔 enum name」写法。
 */
@Composable
internal fun rememberReadRecentSources(): Set<RecentSource> {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
    }
    val state = remember(prefs) {
        mutableStateOf(RecentSource.decode(prefs.getString(RECENT_SOURCES_KEY, null)))
    }
    return state.value
}

/** 写入并同步内存状态（调用方持有同一个 state 才会即时生效）。 */
internal fun setRecentSources(
    context: Context,
    state: MutableState<Set<RecentSource>>,
    sources: Set<RecentSource>,
) {
    state.value = sources
    context.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
        .edit()
        .putString(RECENT_SOURCES_KEY, RecentSource.encode(sources))
        .apply()
}
