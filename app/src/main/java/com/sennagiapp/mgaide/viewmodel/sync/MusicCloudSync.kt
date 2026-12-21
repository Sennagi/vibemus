package com.sennagiapp.mgaide.viewmodel.sync

import android.content.Context
import com.sennagiapp.mgaide.data.xiamen.XiamenSyncBackend
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.mine.MineWidgetLayoutSync
import com.sennagiapp.mgaide.data.mine.loadMineWidgetLayoutUpdatedAt
import com.sennagiapp.mgaide.viewmodel.CardProfile
import com.sennagiapp.mgaide.viewmodel.MgUserProfile
import com.sennagiapp.mgaide.viewmodel.MvCloudSyncPullResponse
import com.sennagiapp.mgaide.viewmodel.MvCloudSyncPushResponse
import com.sennagiapp.mgaide.viewmodel.MvFavoriteMusicKey
import com.sennagiapp.mgaide.viewmodel.MvMusicCatalog
import com.sennagiapp.mgaide.viewmodel.isNotModified
import com.sennagiapp.mgaide.viewmodel.cards.applyExchangedCardDeletes
import com.sennagiapp.mgaide.webcard.WebCardStore
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * 生成云端接口的两个候选 URL。
 *
 * base 走 [CloudEndpoint.currentBaseUrl]：**每次调用都重新取**，不要在启动时算一次存下来 ——
 * 远端地址（网盘 `ipcha.json`）可能在运行中被刷新，存成常量就要等下次冷启动才生效。
 */
internal fun cloudApiCandidates(path: String): List<HttpUrl> {
    val base = CloudEndpoint.currentBaseUrl().trim().trimEnd('/')
    if (base.isBlank()) return emptyList()
    val cleanPath = "/" + path.trimStart('/')
    val candidates = listOf(
        "$base/mgaide-api$cleanPath",
        "$base$cleanPath"
    )
    return candidates
        .asSequence()
        .mapNotNull { it.toHttpUrlOrNull() }
        .distinct()
        .toList()
}

/**
 * 官方云同步（唯一的同步链路）。
 *
 * `sync_backend` 只剩两个取值：[SYNC_BACKEND_NONE] 与 [SYNC_BACKEND_CLOUD]。
 * 历史值 `webdav` / `lan` 由 [normalizeSyncBackend] 归一成 cloud，
 * 升级前选了那两种的老用户不会被静默留在「不同步」。
 */
/**
 * 一次云同步的结局（2026-12-08）。
 *
 * 调用方（[MusicSyncCoordinator.scheduleCloudSync]）据此决定要不要退避重排：
 * 只有 [FAILED] 需要重试，其余情况清掉「欠推」标记。
 */
internal enum class CloudSyncOutcome {
    /** 未启用同步 / 未登录 / 管理员账号：本来就不该跑，pending 原样留着。 */
    NOT_APPLICABLE,

    /** 本机与云端已一致（含服务端 notModified 短路）：没有欠推的东西了。 */
    UP_TO_DATE,

    /** 推送成功。 */
    PUSHED,

    /** 网络或鉴权失败：本机改动还没进云端，必须退避重试。 */
    FAILED,

    /** 停机维护中：不上传云端，欠推标记保留，维护结束后自动重试。 */
    DEFERRED,
}

internal suspend fun MusicSyncCoordinator.runCloudSync(): CloudSyncOutcome {
    val backend = readSyncBackend(cloudPrefs)
    if (backend == SYNC_BACKEND_NONE) {
        android.util.Log.w("MgaideSync", "同步跳过: 用户已关闭云同步")
        return CloudSyncOutcome.NOT_APPLICABLE
    }

    val uid = deviceData.uid
    // 管理员账号（uid=0 或 00000）跳过云同步
    if (uid.isNullOrBlank() || uid == "0" || uid == "00000") {
        android.util.Log.w("MgaideSync", "同步跳过: 未登录或管理员账号（uid=$uid）")
        return CloudSyncOutcome.NOT_APPLICABLE
    }

    // ── 登出纪元（2026-12-08 审查补）──
    //
    // 一次同步要跑几秒到几十秒（拉 25s 超时 + 推 25s 超时）。用户在这期间点了
    // 退出登录 / 换号，`disableCloudSyncNow()` 只能 cancel 那两个 Job —— 但
    // `runCloudSync` 此刻很可能正卡在 `cloudPull` 的网络调用里，**协程取消要到
    // 下一个挂起点才生效**，而它后面接着的就是「合并写回本地」。
    //
    // 于是旧实现会出现：用户已经登出（界面清空、cookie 已清），而这次同步仍把
    // **上一个账号**的收藏/历史/卡面/雷达写进本地 —— 下一个账号登录后直接看到
    // 别人的数据，或者本机刚清掉的东西被写回来。
    //
    // 这里取一次纪元快照，在**每个**写本地之前比对。纪元只增不减，
    // 登出 / 换号 / 关同步都会 increment（见 disableCloudSyncNow）。
    val epochAtStart = logoutEpoch.get()

    // 手动点同步后，界面把灯设成「同步中」等终态事件落地（2026-12-08）。
    // 旧实现只在这轮发生了什么特别的合并时才 emit，正常同步完成一个字都不发 ——
    // 于是灯一直转，用户以为卡住了。
    // 现在每个出口都必须给一句终态文案，且**每一句都命中**
    // MineScreen.syncPillStateFromSyncEvent 的 token 表。

    // 服务端地址可能已被网盘上的 ipcha.json 改掉（换 IP 不用发版）。
    // 放在真正发请求之前刷一次：失败静默，继续用旧地址，不能因为配置拉不到就不同步。
    runCatching {
        CloudEndpoint.seedFromCache(cloudPrefs.getString(CloudEndpoint.PREF_HOST, null))
        CloudEndpoint.refresh(cloudPrefs)?.let { host ->
            android.util.Log.i("MgaideSync", "云端地址已更新: $host")
        }
    }

    // ── 拉取放在锁外（2026-12-08）──
    //
    // 旧实现把网络 I/O 整个包在 cloudSyncMutex 里：一次 25s 超时的坏网络，
    // 会让所有需要这把锁的同步入口（手动同步、局域网/WebDAV 载荷构建）一起卡住。
    // 现在只让「读本地状态 + 合并写回 + 打包」进锁，请求本身在锁外跑。
    val since = cloudPrefs.getLong("cloud_since", 0L)
    val pulled = cloudPull(uid = uid, since = since)

    // 拉取回来第一件事就是查纪元：登出了就一个字节都不许落地。
    // 返回 NOT_APPLICABLE 而不是 FAILED —— 这不是网络问题，不该退避重排。
    if (logoutEpoch.get() != epochAtStart) {
        android.util.Log.w("MgaideSync", "同步中止: 拉取期间账号态已变化（登出/换号）")
        return CloudSyncOutcome.NOT_APPLICABLE
    }

    // ── 服务端说「没变化」：只推进 since，直接结束 ──
    //
    // 缺这一步时，notModified 响应会被解析成「所有分区 null 的空包」，
    // 后面 shouldPush 里 `local > remote(0)` 全部成立 → 每次同步都全量重推一遍。
    // 服务端那句注释（「客户端据此跳过应用、只推进 since」）说的就是这个短路。
    if (pulled.isNotModified()) {
        pulled?.serverTime?.let { serverTime ->
            if (serverTime > since) {
                cloudPrefs.edit().putLong("cloud_since", serverTime).apply()
            }
        }
        // ── 本机有欠推改动时**不能**短路（2026-12-08 审查）──
        //
        // `notModified` 只说明「云端自 since 之后没变」，**与**本机有没有改动无关。
        // 而 push 成功后不回写 cloud_since（见本文件末尾的说明），于是下面这个组合
        // 会让本机改动**永久**推不出去：
        //   ① 某轮 pull 成功 → cloud_since 推进到服务端最新；
        //   ② 同轮 push 失败（网络在那一刻断）→ pending 保留；
        //   ③ 之后每次 pull 都 notModified → 这里直接 return UP_TO_DATE；
        //   ④ 调用方把 pending 清掉（UP_TO_DATE 分支）→ 改动再无痕迹。
        // 手动点同步也走同一条路，所以用户点多少次都没用。
        //
        // 判据只能是 pending 标记本身：有欠推就跳过「应用远端」直接进打包/推送。
        // 这里不 return，让流程继续往下走 —— notModified 的响应各分区都是 null，
        // 下面所有 `pulled.xxx?.let` / `if (remote != null)` 全是 no-op，不会误覆盖本地。
        if (CloudSyncBackoff.isPending(cloudPrefs)) {
            android.util.Log.i("MgaideSync", "拉取: 云端无变化，但本机有欠推改动 → 继续推送")
        } else {
            android.util.Log.i("MgaideSync", "拉取: 云端无变化，跳过应用与上传")
            emitSyncEvent(SyncMilestone.UP_TO_DATE)
            return CloudSyncOutcome.UP_TO_DATE
        }
    }

    // ── 拉取失败绝不推送（2026-12-08）──
    //
    // 没拉到云端数据时所有 remote* 都是 0，shouldPush 那条 or 链几乎必然为 true。
    // 此时若推上去，等于用本机的（可能是全新的空）状态整个覆盖云端 ——
    // 「网络抖一下就丢了全部云端数据」。宁可这次不同步，等下次拉成功再合并。
    //
    // 返回 FAILED 而不是 UP_TO_DATE：拉取失败不代表本机没有欠推的改动，
    // 只是这一轮先不推。退避重排的职责在调用方，这里不能把 pending 清掉。
    if (pulled == null) {
        android.util.Log.w("MgaideSync", "跳过上传: 拉取失败，不能拿本机状态覆盖云端")
        emitSyncEvent(SyncMilestone.FAILED_PULL)
        return CloudSyncOutcome.FAILED
    }

    val payload = cloudSyncMutex.withLock {
        // 等锁期间账号态也可能已经变了（手动同步与自动同步抢同一把锁）：
        // 拿到锁的第一件事就是复查，别把上一个账号的数据写进本地。
        if (logoutEpoch.get() != epochAtStart) return@withLock null

        favorites.awaitFavoritesLoaded()
        deviceData.awaitLibraryLoaded()
        history.awaitListeningHistoryLoaded()
        history.awaitPlaybackHistoryLoaded()

        // 这几个 await 都是挂起点，回来后再查一次
        if (logoutEpoch.get() != epochAtStart) return@withLock null

        val now = System.currentTimeMillis()

        fun ensureUpdatedAt(key: String, hasData: Boolean) {
            if (!hasData) return
            if (cloudPrefs.getLong(key, 0L) > 0L) return
            cloudPrefs.edit().putLong(key, now).apply()
        }

        ensureUpdatedAt("favorites_updated_at", favorites.keys.isNotEmpty() || favorites.legacyFavoritesPendingResolve.isNotEmpty())
        ensureUpdatedAt("fm_favorites_updated_at", favorites.radioIndices.isNotEmpty() || favorites.legacyFmFavoritesPendingResolve.isNotEmpty())
        WebCardStore.ensureUpdatedAtIfMissingSuspend(app, now)

        val localFavoritesUpdatedAt = cloudPrefs.getLong("favorites_updated_at", 0L)
        val localFmFavoritesUpdatedAt = cloudPrefs.getLong("fm_favorites_updated_at", 0L)

        val localCardProfileUpdatedAt = run {
            val current = mgPrefs.getLong("card_profile_updated_at", 0L)
            if (current > 0L) current
            else {
                val has = !mgPrefs.getString("card_profile", null).isNullOrBlank()
                if (has) {
                    mgPrefs.edit().putLong("card_profile_updated_at", now).apply()
                    now
                } else {
                    0L
                }
            }
        }

        val filesDir = app.filesDir
        val localExchangedCardsUpdatedAt = cardHistory.updatedAt()
        val localExchangedCardDeletesUpdatedAt = cardHistory.deletes.updatedAt()
        val comparedXiamenTimes = xiamen.timestamps()
        val localListeningStatsUpdatedAt = maxOf(
            File(filesDir, "listening_history.json").takeIf { it.exists() }?.lastModified() ?: 0L,
            File(filesDir, "playback_history.json").takeIf { it.exists() }?.lastModified() ?: 0L
        )
        val localAppUsageUpdatedAt = appUsagePrefs().getLong("last_launch_timestamp", 0L)

        val remoteFavoritesUpdatedAt = pulled?.favoritesUpdatedAt ?: 0L
        val remoteFmFavoritesUpdatedAt = pulled?.fmFavoritesUpdatedAt ?: 0L
        val remoteExchangedCardsUpdatedAt = pulled?.exchangedCardsUpdatedAt ?: 0L
        val remoteExchangedCardDeletesUpdatedAt = pulled?.exchangedCardDeletesUpdatedAt ?: 0L
        val remoteCardProfileUpdatedAt = pulled?.cardProfileUpdatedAt ?: 0L
        val remoteXiamenMarksUpdatedAt = pulled?.xiamenMarksUpdatedAt ?: 0L
        val remoteXiamenMarkDeletesUpdatedAt = pulled?.xiamenMarkDeletesUpdatedAt ?: 0L
        val remoteAppUsageUpdatedAt = pulled?.appUsageUpdatedAt ?: 0L
        val remoteListeningStatsUpdatedAt = pulled?.listeningStatsUpdatedAt ?: 0L

        if (pulled != null) {
            run {
                val localKeys = favorites.keys.map { it.trim() }.filter { it.isNotBlank() }.distinct()
                val localPending = favorites.legacyFavoritesPendingResolve

                val hasKeysField = pulled.favoritesKey != null
                val hasIndicesField = pulled.favoritesIndex != null
                val hasLegacyField = pulled.favorites != null
                val remoteHasPayloadData = hasKeysField || hasIndicesField || hasLegacyField

                if (!remoteHasPayloadData && remoteFavoritesUpdatedAt > localFavoritesUpdatedAt) {
                    favorites.keys = emptyList()
                    favorites.legacyFavoritesPendingResolve = emptyList()
                    favorites.rawMusicItems = emptyList()
                    favorites.refreshFavoritesFromCurrentLists()
                    favorites.saveFavorites(isFM = false)
                    cloudPrefs.edit().putLong("favorites_updated_at", remoteFavoritesUpdatedAt).apply()
                    return@run
                }
                if (!remoteHasPayloadData) return@run

                val remoteResolvedKeys = when {
                    hasKeysField -> pulled.favoritesKey.orEmpty().map { it.trim() }.filter { it.isNotBlank() }.distinct()
                    hasLegacyField -> pulled.favorites.orEmpty().mapNotNull { libraryIndex.resolveFavoriteMusicKeyOrNull(it)?.encode() }.map { it.trim() }.filter { it.isNotBlank() }.distinct()
                    hasIndicesField -> pulled.favoritesIndex.orEmpty().map { MvFavoriteMusicKey(catalog = MvMusicCatalog.QUKU, index = it).encode() }.map { it.trim() }.filter { it.isNotBlank() }.distinct()
                    else -> emptyList()
                }

                val clearAll =
                    remoteFavoritesUpdatedAt > 0L &&
                        remoteFavoritesUpdatedAt > localFavoritesUpdatedAt &&
                        remoteResolvedKeys.isEmpty()
                if (clearAll) {
                    // 远端显式清空：本机这些也留墓碑，防止别处旧清单把它们复活
                    val clearedAt = System.currentTimeMillis()
                    val cleared = localKeys
                    favorites.keys = emptyList()
                    favorites.legacyFavoritesPendingResolve = emptyList()
                    favorites.rawMusicItems = emptyList()
                    cleared.forEach { favorites.tombstones.record(it, clearedAt) }
                    favorites.refreshFavoritesFromCurrentLists()
                    favorites.saveFavorites(isFM = false)
                    cloudPrefs.edit().putLong("favorites_updated_at", remoteFavoritesUpdatedAt).apply()
                    return@run
                }

                // Conflict resolution (supports deletions):
                // - If remote is newer: replace with remote
                // - If local is newer: keep local (and push later)
                // - If equal/unknown: merge (best-effort)
                val remoteIsNewer = remoteFavoritesUpdatedAt > localFavoritesUpdatedAt
                // 收藏时间（2026-11-13）：跨设备顺序一律按每首的收藏时间推导，不再依赖
                // 同步包里的数组位置；同一首取更早的首次收藏时刻，避免来回同步顺序抖动。
                val mergedFavoriteTimes = favorites.resolveRemoteFavoriteTimes(
                    remoteResolvedKeys,
                    pulled.favoriteTimes,
                )
                // 合并决策统一走 data/sync/FavoriteMerge.kt（云端/WebDAV/局域网同源）。
                // 墓碑一起参与：没有它时取消收藏传不出去，下次同步又被并回来。
                val localTombstones = favorites.tombstones.load()
                val remoteTombstones = pulled.favoriteTombstones.orEmpty()
                val localAddedAt = favorites.tombstones.loadAddedAt()
                val remoteAddedAt = pulled.favoriteAddedAt.orEmpty()
                val decision = com.sennagiapp.mgaide.data.sync.resolveFavoriteMerge(
                    localKeys = localKeys,
                    remoteKeys = remoteResolvedKeys,
                    localUpdatedAt = localFavoritesUpdatedAt,
                    remoteUpdatedAt = remoteFavoritesUpdatedAt,
                    favoriteTimes = mergedFavoriteTimes,
                    localTombstones = localTombstones,
                    remoteTombstones = remoteTombstones,
                    localAddedAt = localAddedAt,
                    remoteAddedAt = remoteAddedAt,
                )
                runCatching {
                    favorites.tombstones.replace(
                        decision.tombstones.associate { it.key to it.deletedAt },
                        decision.addedAt,
                    )
                }
                val finalKeys = favorites.orderFavoriteKeysByTime(decision.keys, mergedFavoriteTimes)
                favorites.times = mergedFavoriteTimes.filterKeys { finalKeys.contains(it) }
                // Log.w：release 会剥掉 v/d/i，只有 w/e/wtf 能在线上包取证
                android.util.Log.w(
                    "MgaideSync",
                    "收藏合并(云端): 本地=${localKeys.size} 远端=${remoteResolvedKeys.size}" +
                        " → 结果=${finalKeys.size} 需推送=${decision.needPush}" +
                        " 墓碑(本地=${localTombstones.size} 远端=${remoteTombstones.size} 生效=${decision.tombstones.size})" +
                        " 添加时刻(本地=${localAddedAt.size} 远端=${remoteAddedAt.size})" +
                        " 本地独有=${decision.localOnlyCount} 远端独有=${decision.remoteOnlyCount}"
                )
                if (decision.adoptedRemoteWholesale) {
                    emitSyncEvent("同步：本地收藏(${localKeys.size})远少于云端(${remoteResolvedKeys.size})，疑似本地丢失，已保留云端完整收藏并恢复本地")
                } else if (decision.remoteOnlyCount > 0) {
                    emitSyncEvent("同步：云端有 ${decision.remoteOnlyCount} 首本地缺失的收藏，已合并为 ${finalKeys.size} 首（未覆盖）")
                }

                val changedKeys = finalKeys != localKeys
                if (!changedKeys && remoteFavoritesUpdatedAt <= 0L) return@run

                if (changedKeys) {
                    favorites.keys = finalKeys
                    if (hasLegacyField) {
                        val remoteLegacyFavorites = pulled.favorites.orEmpty()
                        val remoteUnresolved = remoteLegacyFavorites.filter { libraryIndex.resolveFavoriteMusicKeyOrNull(it) == null }
                        if (remoteIsNewer) {
                            // Remote wins: replace legacy list/pending with remote snapshot.
                            favorites.legacyFavoritesPendingResolve =
                                remoteUnresolved.distinctBy { it.stableKey().trim().ifBlank { "${it.title.orEmpty().trim()}|${it.artist.orEmpty().trim()}|${it.index ?: -1}" } }
                            favorites.rawMusicItems =
                                remoteLegacyFavorites.distinctBy { it.stableKey().trim().ifBlank { "${it.title.orEmpty().trim()}|${it.artist.orEmpty().trim()}|${it.index ?: -1}" } }
                        } else {
                            // Local wins (or tie): merge remote legacy payload in.
                            favorites.legacyFavoritesPendingResolve =
                                (localPending + remoteUnresolved).distinctBy { it.stableKey().trim().ifBlank { "${it.title.orEmpty().trim()}|${it.artist.orEmpty().trim()}|${it.index ?: -1}" } }
                            val combined = (favorites.rawMusicItems + remoteLegacyFavorites)
                            favorites.rawMusicItems =
                                combined.distinctBy { it.stableKey().trim().ifBlank { "${it.title.orEmpty().trim()}|${it.artist.orEmpty().trim()}|${it.index ?: -1}" } }
                        }
                    }
                    favorites.refreshFavoritesFromCurrentLists()
                    favorites.saveFavorites(isFM = false)
                }

                val baseTs = maxOf(localFavoritesUpdatedAt, remoteFavoritesUpdatedAt)
                val needPush = decision.needPush || finalKeys != remoteResolvedKeys
                val appliedUpdatedAt = when {
                    needPush -> maxOf(baseTs, now)
                    remoteFavoritesUpdatedAt > 0L -> remoteFavoritesUpdatedAt
                    else -> maxOf(baseTs, now)
                }
                if (appliedUpdatedAt > 0L) {
                    cloudPrefs.edit().putLong("favorites_updated_at", appliedUpdatedAt).apply()
                }
            }

            // ── 「我的」页小部件布局（卡面）──
            //
            // 2026-12-01 用户反馈「卡面同步好像失效了」。根因：WebDAV 与局域网同步都实现了
            // 导入（MusicWebDavSync / MusicLanSync 各有一段 applyDoc），唯独云端同步这条
            // 链路从头到尾没接过 —— 载荷里一直带着 mineWidgetLayout，但拉回来没人用。
            // 这里补上，口径与另外两条链路一致：整份 LWW，远端戳更新才覆盖，
            // 内置的引导/常识测试由 MineWidgetLayoutSync 内部钉在本机最前。
            //
            // 用户歌单（2026-12-19 用户「新增一下歌单云同步能力」）：合并决策统一走
            // data/sync/PlaylistMerge.kt（云端 / WebDAV / 局域网同源）。旧载荷没有 playlists
            // 字段（null）时整段跳过：对端是旧版客户端，既没有歌单可给、也不会用我们推的。
            //
            // 必须先于下面的布局合并：布局里的 `playlist_<id>` 条目要按本机 Store 的
            // 当前状态过滤，Store 若还是合并前的旧数据，刚从云端拉下来的歌单会被当成
            // 「本体不在」剔掉，而刚删掉的又会被当成「还在」留下（2026-12-19 修复）。
            applyRemotePlaylists(pulled.playlists, pulled.playlistTombstones)
            run {
                val remoteLayout = pulled.mineWidgetLayout
                val remoteLayoutUpdatedAt = pulled.mineWidgetLayoutUpdatedAt
                    ?: remoteLayout?.updatedAt ?: 0L
                val localLayoutUpdatedAt = loadMineWidgetLayoutUpdatedAt(app)
                if (remoteLayout != null && remoteLayoutUpdatedAt > localLayoutUpdatedAt) {
                    runCatching { MineWidgetLayoutSync.applyDoc(app, remoteLayout) }
                        .onFailure { it.printStackTrace() }
                }
            }

            applyFmFavoriteSync(pulled, localFmFavoritesUpdatedAt, remoteFmFavoritesUpdatedAt, now, protectPartialLocal = true)

            xiamen.applyRemote(
                XiamenSyncBackend.CLOUD, pulled.xiamenSection(), now,
                comparedXiamenTimes,
            )

            // ── 补齐此前云端链路漏掉的分区（2026-12-07 用户「要和 WebDAV 完全一致」）──
            //
            // 下面这几段在 WebDAV（restoreFromPulled）和局域网（applyLanPulled）里都有，
            // 唯独云端这条链路从来没接过：载荷一直在传，拉回来没人应用。用户看到的就是
            // 「只有音乐同步了」。这里全部按另外两条链路的同一口径补齐。
            //
            // 卡面资料（身份卡背景/留言/样式）
            pulled.cardProfile?.let { remoteProfile ->
                val localIsDefault = deviceData.cardProfile == CardProfile()
                val remoteIsDefault = remoteProfile == CardProfile()
                if (!remoteIsDefault &&
                    (remoteCardProfileUpdatedAt > localCardProfileUpdatedAt || localIsDefault)
                ) {
                    deviceData.restoreCardProfile(
                        remoteProfile,
                        remoteCardProfileUpdatedAt.takeIf { it > 0L } ?: now
                    )
                }
            }

            // 交换卡片（列表 + 删除墓碑）
            //
            // ⚠️ 2026-12-08 审查：**不能**直接 replaceFromSync（整份覆盖）。
            //
            // 交换卡片是**双方各自产生**的数据：手机在 A 地换到一张、平板在 B 地换到另一张，
            // 谁都不是完整集合。整份覆盖的后果是「哪台设备最后推，就只剩它自己那几张」——
            // 用户的换卡记录会随同步次数不断变少，而且是**不可恢复**的
            // （本地文件已被写掉，云端那份也被下一次推送覆盖）。
            //
            // 同款语义在 MusicSyncMerge.kt 里早有正确实现（mergeIdentityCards：
            // 按 id|exchangeDate 分组、留言非空者优先、本地优先），这里对齐它。
            // 删除墓碑仍然单独处理：先把远端墓碑并进本地账本，再据此过滤，
            // 否则删掉的卡会被「并集」重新救回来。
            run {
                val remoteCards = pulled.exchangedCards
                val remoteDeletes = pulled.exchangedCardDeletes
                val hasRemoteCards = remoteCards != null &&
                    (remoteCards.isNotEmpty() || (pulled.exchangedCardsUpdatedAt ?: 0L) > 0L)
                val hasRemoteDeletes = remoteDeletes != null &&
                    (remoteDeletes.isNotEmpty() || (pulled.exchangedCardDeletesUpdatedAt ?: 0L) > 0L)
                if (hasRemoteCards || hasRemoteDeletes) {
                    // 墓碑：远端比本地新才并进来（merge 内部按 deletedAt 取较大值，幂等）
                    val deletes = if (hasRemoteDeletes) {
                        cardHistory.deletes.merge(
                            remoteDeletes!!,
                            (pulled.exchangedCardDeletesUpdatedAt ?: 0L).takeIf { it > 0L } ?: now,
                        )
                    } else {
                        cardHistory.deletes.read()
                    }
                    val localCards = cardHistory.load()
                    val merged = if (hasRemoteCards) {
                        mergeIdentityCards(localCards, remoteCards!!)
                    } else {
                        localCards
                    }
                    val finalCards = applyExchangedCardDeletes(merged, deletes)
                    // 只有内容真的变了才落盘：避免每次同步都重写文件、
                    // 顺带把 updated_at 推成 now（那样会让别的设备每轮都判成「有更新」）。
                    if (finalCards.size != localCards.size ||
                        finalCards.toSet() != localCards.toSet()
                    ) {
                        cardHistory.replaceFromSync(finalCards, now)
                    }
                }
            }

            // Web 卡面（manifest 清单）
            pulled.webCards?.let { remote ->
                val entries = remote.mapNotNull { e ->
                    val style = e.style
                    if (style <= 0 || style == 4) null
                    else WebCardStore.SyncedStyle(
                        style = style,
                        id = e.id?.trim().takeIf { !it.isNullOrBlank() },
                        manifestUrl = e.manifestUrl,
                        manifestJson = e.manifestJson
                    )
                }
                if (entries.isNotEmpty()) {
                    WebCardStore.applySyncedStylesSuspend(app, entries, updatedAt = now)
                }
            }

            // 账号资料（昵称/头像）：WebDAV 侧同款逻辑
            run {
                val hasNew = pulled.mgUid != null ||
                    !pulled.mgUsername.isNullOrBlank() ||
                    !pulled.mgAvatarUrl.isNullOrBlank()
                val hasLegacy = !pulled.mgProfileJson.isNullOrBlank()
                if (!hasNew && !hasLegacy) return@run

                val restored: MgUserProfile? = if (hasNew) {
                    val mgUid = pulled.mgUid
                    val username = pulled.mgUsername?.trim()
                    if (mgUid == null || username.isNullOrBlank()) {
                        null
                    } else {
                        MgUserProfile(
                            uid = mgUid,
                            username = username,
                            avatarUrl = pulled.mgAvatarUrl?.trim().takeIf { !it.isNullOrBlank() }
                        )
                    }
                } else {
                    runCatching {
                        AppJson.gson.fromJson(pulled.mgProfileJson, MgUserProfile::class.java)
                    }.getOrNull()
                }

                if (restored != null && restored.username.trim().isNotBlank()) {
                    val localUpdatedAt = mgPrefs.getLong("mg_profile_updated_at", 0L)
                    val remoteUpdatedAt = pulled.mgProfileUpdatedAt ?: 0L
                    val shouldApply = if (remoteUpdatedAt > 0L) {
                        remoteUpdatedAt > localUpdatedAt
                    } else {
                        deviceData.profile == null
                    }
                    if (shouldApply) {
                        val cleaned = restored.copy(
                            username = restored.username.trim(),
                            avatarUrl = restored.avatarUrl?.trim().takeIf { !it.isNullOrBlank() }
                        )
                        deviceData.restoreProfile(
                            cleaned,
                            remoteUpdatedAt.takeIf { it > 0L } ?: now
                        )
                    }
                }
            }

            // 赞赏绑定（昵称/金额/名次）
            run {
                val remoteUpdatedAt = pulled.donationBindUpdatedAt ?: 0L
                if (remoteUpdatedAt > 0L) {
                    val bindPrefs = app.getSharedPreferences("donation_bind", Context.MODE_PRIVATE)
                    val localUpdatedAt = bindPrefs.getLong("bind_updated_at", 0L)
                    if (remoteUpdatedAt > localUpdatedAt) {
                        val remoteName = pulled.donationBindName?.trim().orEmpty()
                        bindPrefs.edit().apply {
                            if (remoteName.isNotBlank() && (pulled.donationBindRank ?: 0) > 0) {
                                putString("bind_name", remoteName)
                                putFloat("bind_amount", (pulled.donationBindAmount ?: 0.0).toFloat())
                                putInt("bind_rank", pulled.donationBindRank ?: 0)
                            } else {
                                remove("bind_name")
                                remove("bind_amount")
                                remove("bind_rank")
                            }
                            putLong("bind_updated_at", remoteUpdatedAt)
                            apply()
                        }
                    }
                }
            }

            // 置顶歌曲：该功能已于 2026-12-13 移除。旧版载荷里的 pinnedKeys 字段
            // 在反序列化时被 Gson 直接丢弃，这里不再读取、也不需要迁移。

            // 音频页设置：per-key 最后写入胜出（与 WebDAV / 局域网共用逻辑）
            applyRemoteAudioSettings(pulled.audioSettings, now)

            // 雷达页：捕获记录 + 雷达设置 + 私聊记录（媒体占位）
            applyRadarSync(pulled.radar)

            // 小镇助手「近期交易」：并集合并（网关无流水接口，只能靠同步链路补齐）
            applyTownTransfersFromRemote(pulled.townTransfers, pulled.mgUid)

            pulled.appUsageStats?.let { remote ->
                val prefs = appUsagePrefs()
                val local = prefsToEntries(prefs)
                val merged = mergeAppUsageEntries(local, remote)
                applyPrefsEntries(prefs, merged)
            }

            val remoteHistory = pulled.listeningHistory
            val remotePlayback = pulled.playbackHistory
            if (remoteHistory != null || remotePlayback != null) {
                // 如果本地时间戳比云端新，说明本地有更新（包括删除），以本地数据为准盖戳触发上传
                val localListeningStatsUpdatedAt = maxOf(
                    File(filesDir, "listening_history.json").takeIf { it.exists() }?.lastModified() ?: 0L,
                    File(filesDir, "playback_history.json").takeIf { it.exists() }?.lastModified() ?: 0L
                )
                val localIsNewer = localListeningStatsUpdatedAt > remoteListeningStatsUpdatedAt

                // 2026-10-28 事件化：云端快照并集导入事件表（同 id 幂等，本机 ms/reason 保留），
                // 投影与三份 JSON 导出再从事件表重放，不再手工 merge 三份 JSON
                history.importHistorySnapshot(remoteHistory, remotePlayback)
                history.refreshAfterImport()

                // 检查本地是否有云端没有的数据（本地独有的天数或播放记录）
                val localHasMoreHistory = history.listeningHistory.value.size > (remoteHistory?.size ?: 0)
                val localHasMorePlayback = history.allRecords.size > (remotePlayback?.size ?: 0)
                val localHasUniqueData = localHasMoreHistory || localHasMorePlayback

                // 如果本地有独有数据或本地更新，使用当前时间戳以确保触发上传
                val appliedUpdatedAt = if (localHasUniqueData || localIsNewer) {
                    maxOf(now, remoteListeningStatsUpdatedAt + 1)
                } else {
                    remoteListeningStatsUpdatedAt.takeIf { it > 0L } ?: now
                }
                history.persistListeningStatsNow(
                    listeningHistory = history.listeningHistory.value,
                    playbackHistory = history.fullPlaybackRecords(),
                    updatedAt = appliedUpdatedAt
                )
                history.updateStatistics()
                history.recomputeHistoryAvailableDates()
                history.updateHistoryStats()

                // 同步合并后调度 enrichment（收藏补全），await job 完成后同步才返回
                deviceData.enrichLibraryAndWait()
            }

            val newSince = (pulled.serverTime ?: now).coerceAtLeast(since)
            cloudPrefs.edit().putLong("cloud_since", newSince).apply()
        }

        val finalLocalFavoritesUpdatedAt = cloudPrefs.getLong("favorites_updated_at", 0L)
        val finalLocalFmFavoritesUpdatedAt = cloudPrefs.getLong("fm_favorites_updated_at", 0L)
        val finalLocalCardProfileUpdatedAt = mgPrefs.getLong("card_profile_updated_at", 0L)
        val finalLocalExchangedCardsUpdatedAt = cardHistory.updatedAt()
        val finalLocalExchangedCardDeletesUpdatedAt = cardHistory.deletes.updatedAt()
        val (finalLocalXiamenMarksUpdatedAt, finalLocalXiamenMarkDeletesUpdatedAt) = xiamen.timestamps()
        val finalLocalListeningStatsUpdatedAt = maxOf(
            File(filesDir, "listening_history.json").takeIf { it.exists() }?.lastModified() ?: 0L,
            File(filesDir, "playback_history.json").takeIf { it.exists() }?.lastModified() ?: 0L
        )
        val finalLocalAppUsageUpdatedAt = appUsagePrefs().getLong("last_launch_timestamp", 0L)

        // 2026-10-29 修"只拉不推"导致双端永远不一致：原先只看「本地文件时间戳 > 云端
        // 时间戳」才推，而同步过程会用云端时间戳给本地文件盖戳，于是下次同步恒为 false，
        // 云端永远不会变成两端并集 —— 手机和平板各留各的本地历史，排名自然不同。
        // 这里补一条硬条件：本机可计次的明细条数比云端多，就必须推一次（云端变并集）。
        val localPlaybackCount = history.playEventStore.events.value.count {
            !com.sennagiapp.mgaide.data.history.PlayEventStore.isBackfillEvent(it) &&
                it.msListened >= com.sennagiapp.mgaide.data.history.PlayEventStore.COUNT_MIN_MS
        }
        val remotePlaybackCount = pulled?.playbackHistory?.size ?: 0

        // 卡面布局也要参与「要不要推」的判断：只拖了一下小部件时其它字段都没变，
        // 不加这条 shouldPush 恒为 false，本机改动永远传不出去（与 WebDAV 侧同一口径）。
        val finalLocalMineWidgetLayoutUpdatedAt = loadMineWidgetLayoutUpdatedAt(app)
        val remoteMineWidgetLayoutUpdatedAt = pulled?.mineWidgetLayoutUpdatedAt
            ?: pulled?.mineWidgetLayout?.updatedAt ?: 0L
        // 导入落地后本地戳故意不刷新（防 LWW 反转），本地戳可能比刚采纳的远端戳旧。
        // 推送时必须用两者较大值，否则等于把云端布局版本号降级，别的设备再也判不出更新。
        val knownLatestMineWidgetLayoutUpdatedAt =
            maxOf(finalLocalMineWidgetLayoutUpdatedAt, remoteMineWidgetLayoutUpdatedAt)
        // 比内容而不是比时间戳：落地后本地戳保持旧值，用时间戳会每次都误判成「本地改了布局」。
        val localWidgetLayoutDoc = runCatching { MineWidgetLayoutSync.buildDoc(app) }.getOrNull()
        val widgetLayoutChanged = run {
            val remote = pulled?.mineWidgetLayout ?: return@run localWidgetLayoutDoc != null
            localWidgetLayoutDoc == null || localWidgetLayoutDoc.tabs != remote.tabs
        }

        // 雷达分区也参与「要不要推」（2026-12-19 用户「雷达页只有记录页能同步下来，
        // 蓝牙页和局域网页还是没看到历史记录」）：聊天/捕获记录的变化不经过
        // scheduleCloudSync 的时间戳判据，而 `radar.u` 正是这两份文件 mtime 的最大值
        // （见 buildRadarSyncPart）—— 本地文件比云端 u 新，就说明本机有云端还没有的内容。
        // 尤其：云端 radar.chat 一旦被空载荷覆盖清空，有聊天记录那台设备若不推，
        // 聊天记录就永远同步不回来。
        val localRadarU = maxOf(
            File(filesDir, "radar_captures.json").takeIf { it.exists() }?.lastModified() ?: 0L,
            File(filesDir, "radar_chat_history.json").takeIf { it.exists() }?.lastModified() ?: 0L,
        )
        val remoteRadarU = pulled?.radar?.u ?: 0L
        val radarChanged = localRadarU > remoteRadarU

        // ── 要不要推（2026-12-08 审查重写）──
        //
        // 旧实现是**逐分区枚举时间戳**，而枚举清单与载荷字段清单是两份东西：
        // 载荷里后来加了 audioSettings / radar / townTransfers / webCards /
        // donationBind / pinnedKeys，这里一个都没跟上。后果不是「偶尔少推一次」，
        // 而是**永久推不上去**：
        //   ① 用户在音频页改一项设置 → 监听器 bump 该 key 的时间戳并调度同步；
        //   ② 进到 here，收藏/历史/卡面/布局的戳全都没变 → shouldPush = false；
        //   ③ 返回 null → 调用方按 UP_TO_DATE 处理 → clearPending，欠推标记被清掉；
        //   ④ 设置项的改动从此没有任何痕迹，下次同步也不会再试。
        // 雷达设置、小镇交易、打赏绑定走的是完全相同的路径，同样失效。
        //
        // 修法：把「欠推标记」当兜底判据。`scheduleCloudSync` 在本机任何改动时
        // 都会 markDirty，推送成功才 recordSuccess —— 它本身就是「有改动还没进云端」
        // 的准确语义，且不依赖任何分区清单。时间戳判据保留，用于覆盖那些
        // 不经 markDirty 的入口（冷启动续传、手动同步）。
        //
        // 代价是「改动被合并逻辑消化掉」时会多推一次全量。这是正确的取舍：
        // 多传几 MB 远好于用户的改动永远传不出去。
        val shouldPush =
            CloudSyncBackoff.isPending(cloudPrefs) ||
                finalLocalFavoritesUpdatedAt > remoteFavoritesUpdatedAt ||
                finalLocalFmFavoritesUpdatedAt > remoteFmFavoritesUpdatedAt ||
                finalLocalCardProfileUpdatedAt > remoteCardProfileUpdatedAt ||
                finalLocalExchangedCardsUpdatedAt > remoteExchangedCardsUpdatedAt ||
                finalLocalExchangedCardDeletesUpdatedAt > remoteExchangedCardDeletesUpdatedAt ||
                finalLocalXiamenMarksUpdatedAt > remoteXiamenMarksUpdatedAt ||
                finalLocalXiamenMarkDeletesUpdatedAt > remoteXiamenMarkDeletesUpdatedAt ||
                finalLocalAppUsageUpdatedAt > remoteAppUsageUpdatedAt ||
                finalLocalListeningStatsUpdatedAt > remoteListeningStatsUpdatedAt ||
                widgetLayoutChanged ||
                radarChanged ||
                localPlaybackCount > remotePlaybackCount

        // ── 拉取失败绝不推送 ──
        //
        // 这里 pulled 已在锁外判过 null，这行只是让编译器收窄类型。
        if (pulled == null) return@withLock null

        if (!shouldPush) {
            android.util.Log.i(
                "MgaideSync",
                "跳过上传: 本机可计次=$localPlaybackCount, 云端明细=$remotePlaybackCount（无独有数据）"
            )
            return@withLock null
        }

        favorites.refreshFavoritesFromCurrentLists()

        // ── 打包：复用与 WebDAV / 局域网完全同一份载荷（2026-12-07）──
        //
        // 旧实现手工拼 MvCloudSyncPushRequest，字段清单是**第二份**，于是客户端后来
        // 加进载荷的东西（radar / audioSettings / townTransfers / webCards、
        // donationBind、webDav 配置……）云端链路一律漏掉 —— 用户看到「只有音乐同步了」。
        // 现在直接调 buildLocalTransferPayloadLocked()：结构、字段、合并语义三端同一份。
        //
        // ⚠️ 用 Locked 版本：本函数在 cloudSyncMutex.withLock 内，Mutex 不可重入。
        // uid 走 deviceData.uid（buildLocalTransferPayloadLocked 内部会填）。
        //
        // knownRemoteLayoutUpdatedAt 必须带上：本机可能刚采纳了远端布局而本地戳仍是旧值，
        // 直接打包会把云端版本号降级（详见该形参的注释）。
        buildLocalTransferPayloadLocked(uid, knownLatestMineWidgetLayoutUpdatedAt)
    }

    // ── 上传也在锁外（2026-12-08），同拉取的理由 ──
    if (payload == null) {
        emitSyncEvent(SyncMilestone.UP_TO_DATE)
        return CloudSyncOutcome.UP_TO_DATE
    }

    // ── 停机维护：只拉不推（2026-12-16 用户口径）──
    //
    // 维护截止时间之前不把内容丢到云端同步，其余云服务正常；拉取与本地合并照常进行。
    // 返回 DEFERRED 而不是 FAILED：不是网络故障，不计入退避；coordinator 会保留欠推标记
    // 并在维护结束后自动再排一次同步。
    if (CloudEndpoint.isMaintenanceActive()) {
        android.util.Log.i("MgaideSync", "停机维护中：跳过上传，本地改动保留到维护结束后再同步")
        emitSyncEvent(SyncMilestone.MAINTENANCE)
        return CloudSyncOutcome.DEFERRED
    }

    android.util.Log.i(
        "MgaideSync",
        "上传云端: 明细=${payload.playbackHistory?.size ?: 0} 条," +
            " 按天=${payload.listeningHistory?.size ?: 0} 天," +
            " 雷达=${if (payload.radar != null) "有" else "无"}," +
            " 设置=${payload.audioSettings?.v?.size ?: 0} 项," +
            " 小镇=${payload.townTransfers?.size ?: 0} 笔"
    )
    val pushResp = cloudPush(uid, payload)
    android.util.Log.i(
        "MgaideSync",
        "上传云端结果: " + if (pushResp != null) "成功(ok=${pushResp.ok})" else "失败/无响应(空)"
    )
    return if (pushResp != null) {
        // ── 推送成功后必须推进 cloud_since（2026-12-08 审查补）──
        //
        // 旧实现只在 pull 分支推进 since，push 完全不碰它。于是本机推完之后
        // `cloud_since` 仍停在推送之前的时刻，下一轮 pull 会把这**自己刚推上去的**
        // 整包重新拉回来 —— 每次同步都白传一遍几 MB 的载荷（拉 + 推各一次），
        // 在移动网络下是实打实的流量与耗时。
        //
        // 用服务端回的 serverTime 优先；没有就用本机 now 兜底（宁可多拉一次，
        // 也不要让 since 停在过去）。**不能**倒退：`coerceAtLeast` 保护。
        val pushedAt = pushResp.serverTime ?: System.currentTimeMillis()
        val sinceNow = cloudPrefs.getLong("cloud_since", 0L)
        if (pushedAt > sinceNow) {
            cloudPrefs.edit().putLong("cloud_since", pushedAt).apply()
        }
        emitSyncEvent(SyncMilestone.PUSHED)
        CloudSyncOutcome.PUSHED
    } else {
        emitSyncEvent(SyncMilestone.FAILED_PUSH)
        CloudSyncOutcome.FAILED
    }
}

private suspend fun MusicSyncCoordinator.cloudPull(uid: String, since: Long): MvCloudSyncPullResponse? {
    // 2026-12-08：服务端要求 Bearer token，且 uid 由服务端从 token 反查。
    // 这里仍然带 uid 参数只为兼容旧服务端，真正生效的是 token。
    val token = CloudAuth.tokenFor(cloudPrefs, uid) ?: run {
        android.util.Log.w("MgaideSync", "拉取跳过: 取不到 token（离线或服务端未配 secret）")
        return null
    }
    val urls = cloudApiCandidates("sync/pull")
        .asSequence()
        .map { base ->
            base.newBuilder()
                .addQueryParameter("uid", uid)
                .addQueryParameter("since", since.toString())
                .build()
        }
        .toList()
    if (urls.isEmpty()) {
        // 2026-12-19：这里以前是静默 return null —— 地址为空时整条同步链路一个字都不打，
        // 线上根本无从取证（release 90000「收藏/听歌记录一直为空」且零日志就是它）。
        android.util.Log.w("MgaideSync", "拉取跳过: 云端地址无效（CLOUD_SYNC_BASE_URL 为空或格式错误）")
        return null
    }

    return withContext(Dispatchers.IO) {
        var lastError: String? = null
        for (url in urls) {
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .get()
                .build()

            val parsed = runCatching {
                cloudHttpClient.newCall(request).execute().use { resp ->
                    if (resp.code == 404) {
                        lastError = "404 @ $url"
                        return@use null
                    }
                    if (!resp.isSuccessful) {
                        lastError = "HTTP ${resp.code} @ $url: " +
                            resp.body?.string().orEmpty().take(200)
                        return@use null
                    }
                    val body = resp.body?.string().orEmpty()
                    if (body.isBlank()) {
                        lastError = "空响应体 @ $url"
                        return@use null
                    }
                    parsePulledJson(body).also {
                        if (it == null) lastError = "JSON 解析失败 @ $url: ${body.take(200)}"
                    }
                }
            }.getOrElse { e ->
                lastError = "${e.javaClass.simpleName}: ${e.message} @ $url"
                null
            }

            if (parsed != null) return@withContext parsed
        }
        android.util.Log.w("MgaideSync", "拉取全部候选地址失败: ${lastError ?: "未知"}")
        null
    }
}

/**
 * 推送整包。
 *
 * 参数类型是 [MvCloudSyncPullResponse]：服务端只做整包透传，不解析字段。
 *
 * ⚠️ 载荷结构里**没有 uid**，而服务端要靠 uid 定位是哪一行的 blob。
 * 所以序列化时在外面套一层补上 uid —— 不去改载荷结构。
 */
private suspend fun MusicSyncCoordinator.cloudPush(
    uid: String,
    payload: MvCloudSyncPullResponse,
): MvCloudSyncPushResponse? {
    val token = CloudAuth.tokenFor(cloudPrefs, uid) ?: run {
        android.util.Log.w("MgaideSync", "推送跳过: 取不到 token")
        return null
    }
    val urls = cloudApiCandidates("sync/push")
    if (urls.isEmpty()) {
        android.util.Log.w("MgaideSync", "推送跳过: 云端地址无效（CLOUD_SYNC_BASE_URL 为空或格式错误）")
        return null
    }

    return withContext(Dispatchers.IO) {
        // 整个 payload 的 Gson 序列化也放在 IO：同步推 push 的 body 可能好几 MB，
        // 在主线程 toJson 会直接顶出 ANR。
        val mediaType = "application/json; charset=utf-8".toMediaType()
        val body = run {
            val obj = AppJson.gson.toJsonTree(payload).asJsonObject
            obj.addProperty("uid", uid)
            AppJson.gson.toJson(obj).toRequestBody(mediaType)
        }
        var lastError: String? = null
        for (url in urls) {
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer $token")
                .post(body)
                .build()

            val parsed = runCatching {
                cloudHttpClient.newCall(request).execute().use { resp ->
                    if (resp.code == 404) {
                        lastError = "404 @ $url"
                        return@use null
                    }
                    if (!resp.isSuccessful) {
                        lastError = "HTTP ${resp.code} @ $url: " +
                            resp.body?.string().orEmpty().take(200)
                        return@use null
                    }
                    val raw = resp.body?.string().orEmpty()
                    if (raw.isBlank()) return@use MvCloudSyncPushResponse(ok = true)
                    runCatching { AppJson.gson.fromJson(raw, MvCloudSyncPushResponse::class.java) }
                        .getOrElse { MvCloudSyncPushResponse(ok = true) }
                }
            }.getOrElse { e ->
                lastError = "${e.javaClass.simpleName}: ${e.message} @ $url"
                null
            }

            if (parsed != null) return@withContext parsed
        }
        android.util.Log.w("MgaideSync", "上传全部候选地址失败: ${lastError ?: "未知"}")
        null
    }
}
