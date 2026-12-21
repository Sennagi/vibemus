package com.sennagiapp.mgaide.viewmodel.sync

import com.sennagiapp.mgaide.viewmodel.cards.applyExchangedCardDeletes
import android.content.Context
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.local.sanitizeExchangedCardMessage
import com.sennagiapp.mgaide.data.model.IdentityCard
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.sync.FmMerge
import com.sennagiapp.mgaide.data.sync.resolveFmFavorites
import com.sennagiapp.mgaide.viewmodel.CardProfile
import com.sennagiapp.mgaide.viewmodel.MgUserProfile
import com.sennagiapp.mgaide.viewmodel.MvCloudSyncPullResponse
import com.sennagiapp.mgaide.viewmodel.MvPrefEntry
import com.sennagiapp.mgaide.viewmodel.MvWebCardSyncEntry
import com.sennagiapp.mgaide.webcard.WebCardStore
import com.sennagiapp.mgaide.webcard.WebCardSyncMerger
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal fun MusicSyncCoordinator.appUsagePrefs(): android.content.SharedPreferences {
    return app.getSharedPreferences("app_usage_stats", Context.MODE_PRIVATE)
}

internal fun prefsToEntries(prefs: android.content.SharedPreferences): List<MvPrefEntry> {
    return prefs.all.entries.mapNotNull { (key, raw) ->
        when (raw) {
            is Int -> MvPrefEntry(key = key, type = "i", value = raw.toString())
            is Long -> MvPrefEntry(key = key, type = "l", value = raw.toString())
            is Float -> MvPrefEntry(key = key, type = "f", value = raw.toString())
            is Boolean -> MvPrefEntry(key = key, type = "b", value = raw.toString())
            is String -> MvPrefEntry(key = key, type = "s", value = raw)
            is Set<*> -> {
                @Suppress("UNCHECKED_CAST")
                val list = (raw as? Set<String>)?.toList() ?: return@mapNotNull null
                MvPrefEntry(key = key, type = "ss", value = AppJson.gson.toJson(list))
            }
            else -> null
        }
    }
}

internal fun mergeAppUsageEntries(local: List<MvPrefEntry>, remote: List<MvPrefEntry>): List<MvPrefEntry> {
    val map = local.associateBy { it.key }.toMutableMap()
    for (r in remote) {
        val l = map[r.key]
        if (l == null) {
            map[r.key] = r
            continue
        }
        if (l.type != r.type) {
            map[r.key] = r
            continue
        }
        when (r.type) {
            "i" -> {
                val lv = l.value.toIntOrNull() ?: 0
                val rv = r.value.toIntOrNull() ?: 0
                map[r.key] = if (rv >= lv) r else l
            }
            "l" -> {
                val lv = l.value.toLongOrNull() ?: 0L
                val rv = r.value.toLongOrNull() ?: 0L
                map[r.key] = if (rv >= lv) r else l
            }
            else -> {
                map[r.key] = r
            }
        }
    }
    return map.values.sortedBy { it.key }
}

internal fun applyPrefsEntries(prefs: android.content.SharedPreferences, entries: List<MvPrefEntry>) {
    val editor = prefs.edit()
    for (e in entries) {
        when (e.type) {
            "i" -> e.value.toIntOrNull()?.let { editor.putInt(e.key, it) }
            "l" -> e.value.toLongOrNull()?.let { editor.putLong(e.key, it) }
            "f" -> e.value.toFloatOrNull()?.let { editor.putFloat(e.key, it) }
            "b" -> editor.putBoolean(e.key, e.value.equals("true", ignoreCase = true))
            "s" -> editor.putString(e.key, e.value)
            "ss" -> {
                val type = object : TypeToken<List<String>>() {}.type
                val list = runCatching { AppJson.gson.fromJson<List<String>>(e.value, type) }.getOrNull()
                if (list != null) editor.putStringSet(e.key, list.toSet())
            }
        }
    }
    editor.apply()
}

internal fun mergeIdentityCards(local: List<IdentityCard>, remote: List<IdentityCard>): List<IdentityCard> {
    // 同键（id|exchangeDate）冲突时**留言非空者优先**：
    // 纯 distinctBy 是"先到先得"，本地那条若只剩历史占位文案（清洗后为 null），
    // 云端/对端带来的真实留言就永远进不来（用户反馈：PC 显示占位文案而手机是真留言，
    // 反复同步也不变）。两边都有留言时仍保持"本地优先"，不改变既有语义。
    return (local + remote)
        .asSequence()
        .filter { it.id.isNotBlank() }
        .groupBy { "${it.id}|${it.exchangeDate}" }
        .map { (_, group) ->
            if (group.size == 1) {
                group.first()
            } else {
                // 取"留言非空"的第一条：group 顺序是 local 在前，同分时自然保持本地优先
                //（maxByOrNull 同分取末尾，会把本地优先反转掉）
                group.firstOrNull { card ->
                    val message = sanitizeExchangedCardMessage(card.message)
                        ?: sanitizeExchangedCardMessage(card.signature)
                    message != null
                } ?: group.first()
            }
        }
        .sortedByDescending { it.exchangeDate }
        .toList()
}

/**
 * 同步用的最小 MusicItem（pf 分区）：只留展示必需字段 + 能还原 stableKey 的字段。
 *
 * ⚠️ 别再改回 `AppJson.gson.toJson(recordItem)`：完整 item 每条 ~914 字节，
 * 其中 url/down/lyrics/cover 四个长链接占 64%，同步文件会因此涨到 9.5MB、单轮同步 26 秒。
 * 字段名与 MusicItem 保持一致，各端 Gson/System.Text.Json 都能直接反序列化，
 * 缺的字段（lyrics/bvLink 等）由拉取端 libraryIndex.enrichMusicItemFromLibrary 按曲库补全。
 */
internal fun compactItemForSync(item: MusicItem): MusicItem = MusicItem(
    title = item.title,
    artist = item.artist,
    url = item.url,
    down = item.down?.takeIf { it != item.url },   // 与 url 相同就不带（stableKey 优先 url，无损）
    link = item.link,
    cover = item.cover,
    bvId = item.bvId,
    index = item.index,
    date = item.date,
    tag = item.tag,
    duration = item.duration
)
internal fun MusicSyncCoordinator.applyFmFavoriteSync(
    pulled: MvCloudSyncPullResponse, localTime: Long, remoteTime: Long, now: Long, protectPartialLocal: Boolean,
    /** 远端电台索引的覆盖值；null = 沿用 `pulled.fmFavoritesIndex`。 */
    remoteIndicesOverride: List<Int>? = null,
) {
    val local = favorites.radioIndices.distinct()
    val legacy = pulled.fmFavorites
    val remoteIndices = remoteIndicesOverride ?: pulled.fmFavoritesIndex
    when (val result = resolveFmFavorites(local, remoteIndices, legacy?.mapNotNull { it.index },
        localTime, remoteTime, now, protectPartialLocal)) {
        FmMerge.Keep -> return
        FmMerge.Clear -> {
            favorites.radioIndices = emptyList()
            favorites.legacyFmFavoritesPendingResolve = emptyList()
            favorites.rawRadioItems = emptyList()
            favorites.refreshFavoritesFromCurrentLists()
            favorites.saveFavorites(isFM = true)
            cloudPrefs.edit().putLong("fm_favorites_updated_at", remoteTime).apply()
        }
        is FmMerge.Apply -> {
            if (result.recoveredPartialLocal) {
                emitSyncEvent("同步：本地电台收藏(${local.size})远少于云端(${result.remoteCount})，疑似本地丢失，已保留云端并恢复本地")
            }
            if (result.indices != local) {
                favorites.radioIndices = result.indices
                if (legacy != null) {
                    fun identity(item: MusicItem) = item.stableKey().trim().ifBlank {
                        "${item.title.orEmpty().trim()}|${item.artist.orEmpty().trim()}|${item.index ?: -1}"
                    }
                    val unresolved = legacy.filter { it.index == null }
                    favorites.legacyFmFavoritesPendingResolve =
                        (if (result.remoteWins) unresolved else favorites.legacyFmFavoritesPendingResolve + unresolved).distinctBy(::identity)
                    favorites.rawRadioItems =
                        (if (result.remoteWins) legacy else favorites.rawRadioItems + legacy).distinctBy(::identity)
                }
                favorites.refreshFavoritesFromCurrentLists()
                favorites.saveFavorites(isFM = true)
            }
            if (result.updatedAt > 0) cloudPrefs.edit().putLong("fm_favorites_updated_at", result.updatedAt).apply()
        }
    }
}
