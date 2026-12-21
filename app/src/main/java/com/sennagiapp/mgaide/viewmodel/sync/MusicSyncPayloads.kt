package com.sennagiapp.mgaide.viewmodel.sync

import android.content.Context
import com.google.gson.JsonParser
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.mine.MineWidgetLayoutSync
import com.sennagiapp.mgaide.data.mine.loadMineWidgetLayoutUpdatedAt
import com.sennagiapp.mgaide.data.model.MusicItem
import com.sennagiapp.mgaide.data.model.XiamenMarkDelete
import com.sennagiapp.mgaide.data.model.XiamenMarkedStore
import com.sennagiapp.mgaide.viewmodel.CardProfile
import com.sennagiapp.mgaide.viewmodel.MgUserProfile
import com.sennagiapp.mgaide.viewmodel.MvCloudSyncPullResponse
import com.sennagiapp.mgaide.viewmodel.MvExchangedCardDelete
import com.sennagiapp.mgaide.viewmodel.MvFavoriteMusicKey
import com.sennagiapp.mgaide.viewmodel.MvMusicCatalog
import com.sennagiapp.mgaide.viewmodel.MvPlaybackRecord
import com.sennagiapp.mgaide.viewmodel.MvPrefEntry
import com.sennagiapp.mgaide.viewmodel.MvWebCardSyncEntry
import com.sennagiapp.mgaide.webcard.WebCardStore
import java.io.File

internal fun historyKeyToInt(key: String): Int? {
    val raw = key.trim()
    if (raw.length != 10) return null
    val compact = raw.replace("-", "")
    if (compact.length != 8) return null
    return compact.toIntOrNull()
}

private fun historyIntToKey(value: Int): String? {
    val s = value.toString().padStart(8, '0')
    if (s.length != 8) return null
    val year = s.substring(0, 4)
    val month = s.substring(4, 6)
    val day = s.substring(6, 8)
    return "$year-$month-$day"
}

internal fun monthKeyToInt(key: String): Int? {
    val raw = key.trim()
    if (raw.length != 7) return null
    val compact = raw.replace("-", "")
    if (compact.length != 6) return null
    return compact.toIntOrNull()
}

private fun monthIntToKey(value: Int): String? {
    val s = value.toString().padStart(6, '0')
    if (s.length != 6) return null
    val year = s.substring(0, 4)
    val month = s.substring(4, 6)
    return "$year-$month"
}

internal fun catalogCode(catalog: MvMusicCatalog): Int {
    return when (catalog) {
        MvMusicCatalog.QUKU -> 1
        MvMusicCatalog.LIVE -> 2
        MvMusicCatalog.SLICE -> 3
        MvMusicCatalog.MATERIAL -> 4
    }
}

private fun MusicSyncCoordinator.musicItemFromCatalogIndex(code: Int, index: Int): MusicItem? {
    val catalog = MvMusicCatalog.fromSyncCode(code)
    // 走哈希缓存（引用级失效），云端同步 payload 里每条 p/px 记录都查一次，
    // 原线性 firstOrNull 在大曲库下是 IO 线程上的可观开销
    val resolved = if (catalog != null && libraryIndex.hasItems(catalog)) libraryIndex.itemAt(catalog, index) else null
    val catalogName = when (code) {
        1 -> "曲库"
        2 -> "直播"
        3 -> "切片"
        4 -> "素材"
        else -> "未知"
    }
    // 只按 index 精确匹配；匹配不上保留占位待解析，
    // 绝不按数组位置猜歌（曲库增删后 position≠index 会写错歌）
    return resolved ?: MusicItem(
        title = "$catalogName #$index",
        index = index,
        tag = "pending_resolve:$code"
    )
}

private fun MusicSyncCoordinator.musicItemFromStableKey(raw: String): MusicItem? {
    val trimmed = raw.trim()
    if (trimmed.isBlank()) return null
    val item = when {
        trimmed.startsWith("url:") -> MusicItem(url = trimmed.removePrefix("url:"))
        trimmed.startsWith("down:") -> MusicItem(down = trimmed.removePrefix("down:"))
        trimmed.startsWith("link:") -> MusicItem(link = trimmed.removePrefix("link:"))
        trimmed.startsWith("bvId:") -> MusicItem(bvId = trimmed.removePrefix("bvId:"))
        trimmed.startsWith("bvLink:") -> MusicItem(bvLink = trimmed.removePrefix("bvLink:"))
        trimmed.startsWith("meta:") -> {
            val parts = trimmed.removePrefix("meta:").split('|', limit = 4)
            val rawTitle = parts.getOrNull(0).orEmpty().trim()
            val rawArtist = parts.getOrNull(1).orEmpty().trim()
            val index = parts.getOrNull(2)?.toIntOrNull()
            val duration = parts.getOrNull(3).orEmpty().trim()
            // 如果 title 和 artist 都为空，使用索引信息作为标题
            val title = when {
                rawTitle.isNotBlank() -> rawTitle
                rawArtist.isNotBlank() -> "$rawArtist 的歌曲"
                index != null -> "歌曲 #$index"
                else -> "未知歌曲"
            }
            MusicItem(
                title = title,
                artist = rawArtist.ifBlank { null },
                index = index,
                duration = duration.ifBlank { null }
            )
        }
        else -> MusicItem(title = trimmed)
    }
    return libraryIndex.findBestLibraryMatch(item) ?: item
}

private fun MusicSyncCoordinator.tryExtractMgProfileFromSyncJsonOrNull(json: String): MgUserProfile? {
    val obj = runCatching {
        val el = JsonParser().parse(json.trim())
        el.takeIf { it.isJsonObject }?.asJsonObject
    }.getOrNull() ?: return null

    fun jsonStringOrNull(o: com.google.gson.JsonObject, key: String): String? {
        val el = o.get(key) ?: return null
        if (!el.isJsonPrimitive) return null
        val p = el.asJsonPrimitive
        if (!p.isString) return null
        return p.asString
    }

    fun firstNonBlankString(o: com.google.gson.JsonObject, keys: List<String>): String? {
        for (k in keys) {
            val v = jsonStringOrNull(o, k)?.trim().orEmpty()
            if (v.isNotBlank()) return v
        }
        return null
    }

    run {
        val uid = firstNonBlankString(obj, listOf("mgUid", "mg_uid", "mgUID"))
        val username = firstNonBlankString(obj, listOf("mgUsername", "mg_username", "mgName", "mg_name"))
        if (!uid.isNullOrBlank() && !username.isNullOrBlank()) {
            val avatar = firstNonBlankString(obj, listOf("mgAvatarUrl", "mg_avatar_url", "mgAvatar", "mg_avatar"))
            return MgUserProfile(uid = uid, username = username, avatarUrl = avatar)
        }
    }

    val profileEl = obj.get("mgProfile") ?: obj.get("mg_profile") ?: obj.get("mgUser") ?: obj.get("mg_user")
    if (profileEl != null) {
        if (profileEl.isJsonObject) {
            val p = profileEl.asJsonObject
            val uid = firstNonBlankString(p, listOf("uid", "id", "userId", "user_id"))
            val username = firstNonBlankString(p, listOf("username", "name", "nickname", "nick"))
            if (!uid.isNullOrBlank() && !username.isNullOrBlank()) {
                val avatar = firstNonBlankString(p, listOf("avatarUrl", "avatar_url", "avatar", "headimg", "headImg", "head_img"))
                return MgUserProfile(uid = uid, username = username, avatarUrl = avatar)
            }
        } else if (profileEl.isJsonPrimitive && profileEl.asJsonPrimitive.isString) {
            val raw = profileEl.asString
            val parsed = runCatching { AppJson.gson.fromJson(raw, MgUserProfile::class.java) }.getOrNull()
            if (parsed != null && parsed.username.trim().isNotBlank()) return parsed
        }
    }

    return null
}

/**
 * 设备名册（2026-11-14）：局域网同步收到对端载荷时，把载荷顶层的推送方身份记下来。
 * 年度总结只用 [com.sennagiapp.mgaide.data.history.PlayEventStore.deviceId] 是不够的，
 * 名字要靠这张表把 id 翻成「Xiaomi 15 / 手表 / 电脑」。
 */
private fun MusicSyncCoordinator.rememberDevices(pulled: MvCloudSyncPullResponse) {
    val app = app
    pulled.device?.let {
        com.sennagiapp.mgaide.data.sync.DeviceDirectory.record(app, it.id, it.name, it.kind)
    }
}

internal fun MusicSyncCoordinator.parsePulledJson(json: String): MvCloudSyncPullResponse? {
    val pulled = runCatching {
        AppJson.gson.fromJson(json, MvCloudSyncPullResponse::class.java)
    }.getOrNull() ?: return null

    rememberDevices(pulled)

    val fav = pulled.favorites
    val fmFav = pulled.fmFavorites
    val playback = pulled.playbackHistory

    val hasNullFav = fav?.any { it == null } == true
    val hasNullFmFav = fmFav?.any { it == null } == true
    val hasNullPlayback = playback?.any { it.item == null } == true

    if (!hasNullFav && !hasNullFmFav && !hasNullPlayback) return pulled

    return pulled.copy(
        favorites = if (hasNullFav) fav?.filterNotNull() else fav,
        fmFavorites = if (hasNullFmFav) fmFav?.filterNotNull() else fmFav,
        playbackHistory = if (hasNullPlayback) playback?.filter { it.item != null } else playback,
    )
}

/**
 * 同步载荷构建（无锁内核）。
 *
 * ⚠️ 调用方必须**已经持有** [cloudSyncMutex]。[Mutex] 不可重入，云端同步
 * （[runCloudSync]）本身就在锁内跑，外层再包一次会自锁死。
 *
 * 载荷是**唯一**一份字段清单：不要在任何别处另建一套 —— 早期云端那份漏了
 * radar / audioSettings / townTransfers / webCards / donationBind，
 * 表现就是「只有音乐同步了」。
 */
internal suspend fun MusicSyncCoordinator.buildLocalTransferPayloadLocked(
    uid: String,
    /**
     * 已知的云端布局版本号（调用方从本轮拉取结果里取）。
     *
     * 2026-12-08 审查补：导入远端布局时**故意不刷新**本地戳（防 LWW 反转），
     * 于是本机戳可能比刚采纳的云端戳更旧。若打包时直接写本地戳，等于把云端的
     * 布局版本号**降级** —— 别的设备拿它跟自己比，判不出「有更新」，从此再也不拉。
     * 所以这里取两者较大值。
     */
    knownRemoteLayoutUpdatedAt: Long = 0L,
): MvCloudSyncPullResponse {
    return run {
        favorites.awaitFavoritesLoaded()
        deviceData.awaitLibraryLoaded()
        history.awaitListeningHistoryLoaded()
        history.awaitPlaybackHistoryLoaded()

        val now = System.currentTimeMillis()

        fun ensureUpdatedAt(key: String, hasData: Boolean) {
            if (!hasData) return
            if (cloudPrefs.getLong(key, 0L) > 0L) return
            cloudPrefs.edit().putLong(key, now).apply()
        }

        ensureUpdatedAt("favorites_updated_at", favorites.keys.isNotEmpty() || favorites.legacyFavoritesPendingResolve.isNotEmpty())
        ensureUpdatedAt("fm_favorites_updated_at", favorites.radioIndices.isNotEmpty() || favorites.legacyFmFavoritesPendingResolve.isNotEmpty())

        val localFavoritesUpdatedAt = cloudPrefs.getLong("favorites_updated_at", 0L)
        val localFmFavoritesUpdatedAt = cloudPrefs.getLong("fm_favorites_updated_at", 0L)
        val localCardProfileUpdatedAt = mgPrefs.getLong("card_profile_updated_at", 0L)
        val localMgProfileUpdatedAt = run {
            val current = mgPrefs.getLong("mg_profile_updated_at", 0L)
            if (current > 0L) current
            else {
                val has = !mgPrefs.getString("mg_profile", null).isNullOrBlank()
                if (has) {
                    mgPrefs.edit().putLong("mg_profile_updated_at", now).apply()
                    now
                } else {
                    0L
                }
            }
        }
        WebCardStore.ensureUpdatedAtIfMissingSuspend(app, now)
        val localWebCardsUpdatedAt = WebCardStore.updatedAtOrZeroSuspend(app)

        val filesDir = app.filesDir
        val localExchangedCardsUpdatedAt = cardHistory.updatedAt()
        val localExchangedCardDeletesUpdatedAt = cardHistory.deletes.updatedAt()
        val (localXiamenMarksUpdatedAt, localXiamenMarkDeletesUpdatedAt) = xiamen.timestamps()
        val localListeningStatsUpdatedAt = maxOf(
            File(filesDir, "listening_history.json").takeIf { it.exists() }?.lastModified() ?: 0L,
            File(filesDir, "playback_history.json").takeIf { it.exists() }?.lastModified() ?: 0L
        )
        val localAppUsageUpdatedAt = appUsagePrefs().getLong("last_launch_timestamp", 0L)

        val donationBindPrefs = app.getSharedPreferences("donation_bind", Context.MODE_PRIVATE)
        val localDonationBindName = donationBindPrefs.getString("bind_name", null)?.trim().orEmpty().ifBlank { null }
        val localDonationBindAmount = donationBindPrefs.getFloat("bind_amount", 0f).toDouble()
        val localDonationBindRank = donationBindPrefs.getInt("bind_rank", 0)
        val localDonationBindUpdatedAt = donationBindPrefs.getLong("bind_updated_at", 0L)
        val hasLocalDonationBind = localDonationBindName != null && localDonationBindRank > 0

        favorites.refreshFavoritesFromCurrentLists()

        val legacyFavoriteIndices = favorites.keys
            .mapNotNull { MvFavoriteMusicKey.parseOrNull(it)?.index }
            .distinct()

        val exchangedCards = cardHistory.refresh()
        val exchangedCardDeletes = cardHistory.deletes.read()

        val context = app
        val (xiamenMarks, xiamenMarkDeletes) = xiamen.snapshotForSync()

        val appUsageEntries = prefsToEntries(appUsagePrefs())
        val xiamenMarkIds = xiamenMarks.map { it.shopId }.filter { it.isNotBlank() }.distinct()
        val webCards = WebCardStore.exportSyncedStylesSuspend(context)
            .map { MvWebCardSyncEntry(style = it.style, id = it.id, manifestUrl = it.manifestUrl, manifestJson = it.manifestJson) }

        MvCloudSyncPullResponse(
            // 局域网快照也带设备身份（2026-11-11）：对端据此知道这份数据来自哪台机器
            device = localDeviceInfo(),
            favoritesKey = favorites.keys.distinct(),
            favoritesIndex = legacyFavoriteIndices,
            fmFavoritesIndex = favorites.radioIndices,
            favorites = favorites.rawMusicItems,
            fmFavorites = favorites.rawRadioItems,
            favoritesUpdatedAt = localFavoritesUpdatedAt,
            favoriteTimes = favorites.times,
            // 打包时裁掉过期墓碑，避免同步包无限增长（合并路径不裁，要看到全量）
            favoriteTombstones = favorites.tombstones.prune(System.currentTimeMillis()),
            favoriteAddedAt = favorites.tombstones.pruneAddedAt(System.currentTimeMillis()),
            fmFavoritesUpdatedAt = localFmFavoritesUpdatedAt,
            exchangedCards = exchangedCards,
            exchangedCardsUpdatedAt = localExchangedCardsUpdatedAt,
            exchangedCardDeletes = exchangedCardDeletes,
            exchangedCardDeletesUpdatedAt = localExchangedCardDeletesUpdatedAt,
            webCards = webCards.takeIf { it.isNotEmpty() },
            webCardsUpdatedAt = localWebCardsUpdatedAt,
            cardProfile = deviceData.cardProfile,
            cardProfileUpdatedAt = localCardProfileUpdatedAt,
            mgUid = deviceData.profile?.uid,
            mgUsername = deviceData.profile?.username?.trim().orEmpty().ifBlank { null },
            mgAvatarUrl = deviceData.profile?.avatarUrl?.trim().takeIf { !it.isNullOrBlank() },
            mgProfileUpdatedAt = localMgProfileUpdatedAt,
            mgProfileJson = deviceData.profile?.let { AppJson.gson.toJson(it) },
            xiamenMarkIds = xiamenMarkIds,
            xiamenMarkKeys = xiamenMarkIds,
            xiamenMarkDeletes = xiamenMarkDeletes,
            xiamenMarkDeletesUpdatedAt = localXiamenMarkDeletesUpdatedAt,
            xiamenMarks = xiamenMarks,
            xiamenMarksUpdatedAt = localXiamenMarksUpdatedAt,
            appUsageStats = appUsageEntries,
            appUsageUpdatedAt = localAppUsageUpdatedAt,
            listeningHistory = history.listeningHistory.value,
            // 同 cloudPush：局域网/WebDAV 传输的 payload 也要用完整明细
            playbackHistory = history.fullPlaybackRecords(),
            listeningStatsUpdatedAt = localListeningStatsUpdatedAt,
            donationBindName = localDonationBindName,
            donationBindAmount = localDonationBindAmount.takeIf { it > 0 && hasLocalDonationBind },
            donationBindRank = localDonationBindRank.takeIf { it > 0 },
            donationBindUpdatedAt = localDonationBindUpdatedAt.takeIf { it > 0L || hasLocalDonationBind },
            audioSettings = buildAudioSettingsPart(),
            radar = buildRadarSyncPart(),
            // 「我的」页小部件布局（2026-11-13 WebDAV 云同步前置）：整份布局随包走，
            // 内置的引导/常识测试已被过滤（见 MineWidgetLayoutSync）
            mineWidgetLayout = runCatching {
                MineWidgetLayoutSync.buildDoc(app)
            }.getOrNull(),
            // 取本地戳与「已知云端戳」的较大值：见形参注释（防止把云端版本号降级）
            mineWidgetLayoutUpdatedAt = maxOf(
                loadMineWidgetLayoutUpdatedAt(app),
                knownRemoteLayoutUpdatedAt,
            ),
            // 小镇助手「近期交易」（2026-11-14）：网关没有流水接口，记录只在本地留，
            // 换机/多端靠这条链路并集补回来（按订单号/时间+对方+金额去重）
            townTransfers = townSyncRecordsOrNull(),
            // 用户歌单（2026-12-19 用户「新增一下歌单云同步能力」）：整份随包走，
            // 每个歌单带自己的 updatedAt（LWW 用）；墓碑打包时裁掉过期项，避免同步包无限增长。
            // 本地一个歌单都没有时也照常带空列表 + 墓碑：对端删了、本端删了，都靠墓碑传。
            playlists = com.sennagiapp.mgaide.data.mine.MinePlaylistStore.load(app)
                .map { com.sennagiapp.mgaide.data.sync.PlaylistSyncEntry(it.id, it.name, it.songs, it.updatedAt) },
            playlistTombstones = com.sennagiapp.mgaide.data.mine.MinePlaylistStore.prunedTombstones(app),
            serverTime = now
        )
    }
}
