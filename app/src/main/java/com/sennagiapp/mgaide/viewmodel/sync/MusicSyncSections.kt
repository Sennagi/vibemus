package com.sennagiapp.mgaide.viewmodel.sync

import com.sennagiapp.mgaide.data.xiamen.RemoteXiamenMarks
import com.sennagiapp.mgaide.viewmodel.MvCloudSyncPullResponse
import com.sennagiapp.mgaide.data.playback.KeySeekBarMode
import com.sennagiapp.mgaide.download.KeyDownloadNamingMode
import com.sennagiapp.mgaide.data.library.KeyBlockAccompaniment
import com.sennagiapp.mgaide.data.library.KeyBlockedArtists
import android.content.Context
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.local.AppJson
import com.sennagiapp.mgaide.data.local.PrefsFiles
import com.sennagiapp.mgaide.data.network.TownBalanceEvents
import com.sennagiapp.mgaide.data.radar.RadarCaptureRecord
import com.sennagiapp.mgaide.data.radar.RadarCaptureStore
import com.sennagiapp.mgaide.data.radar.RadarChat
import com.sennagiapp.mgaide.data.radar.RadarPrefs
import com.sennagiapp.mgaide.download.DownloadNamingMode
import com.sennagiapp.mgaide.data.playback.SeekBarMode
import com.sennagiapp.mgaide.data.town.TownTransferHistoryStore
import com.sennagiapp.mgaide.data.town.TownTransferRecord
import com.sennagiapp.mgaide.viewmodel.MvRadarCaptureDelete
import com.sennagiapp.mgaide.viewmodel.MvWebDavRadarPart
import com.sennagiapp.mgaide.viewmodel.MvWebDavSettingsPart
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// 设置项云同步范围：音频页 8 项（用户确认；听歌统计/车机歌词/悬浮歌词/MCP 不同步）
// + 打赏须知确认位（donation_notice_agreed）。
// 这些 key 共用同一条 per-key「最后写入胜出」通道（见 applyRemoteAudioSettings），
// 且监听器会自动盖戳并调度同步 —— 所以新增一项只需在这里登记 key 名，同步链路零改动。
internal val SYNCED_SETTINGS_KEYS = setOf(
    "karaoke_lyrics_enabled",
    "flowing_background_enabled",
    "yh_deep_night_fm_enabled",
    KeyBlockedArtists,
    KeyBlockAccompaniment,
    KeyDownloadNamingMode,
    "keep_screen_on_enabled",
    KeySeekBarMode,
    "donation_notice_agreed",
)

/**
 * 是否属于"设置项云同步"通道。
 */
internal fun isSyncedSettingsKey(key: String?): Boolean {
    if (key.isNullOrBlank()) return false
    return key in SYNCED_SETTINGS_KEYS
}

// ===== 设置项云同步（音频页 8 项 + 打赏须知；per-key 最后写入胜出） =====

private fun MusicSyncCoordinator.audioSettingsPrefs() =
    app.getSharedPreferences(PrefsFiles.Settings, Context.MODE_PRIVATE)
/** cloud_sync 内的时间戳 JSON map；缺失/0 = 未动过的默认值（不同步，防默认值互踩） */
private fun MusicSyncCoordinator.readAudioSettingsTsMap(): MutableMap<String, Long> {
    val raw = cloudPrefs.getString("audio_settings_updated_at", null) ?: return mutableMapOf()
    if (raw.isBlank()) return mutableMapOf()
    val parsed = runCatching { AppJson.gson.fromJson<Map<*, *>>(raw, Map::class.java) }.getOrNull() ?: return mutableMapOf()
    val result = mutableMapOf<String, Long>()
    for ((k, v) in parsed) {
        val key = k as? String ?: continue
        val ts = (v as? Number)?.toLong() ?: continue
        if (ts > 0L) result[key] = ts
    }
    return result
}

private fun MusicSyncCoordinator.writeAudioSettingsTsMap(map: Map<String, Long>) {
    val trimmed = map.filterValues { it > 0L }
    cloudPrefs.edit()
        .putString("audio_settings_updated_at", if (trimmed.isEmpty()) "" else AppJson.gson.toJson(trimmed))
        .apply()
}

internal fun MusicSyncCoordinator.bumpAudioSettingsTimestamp(key: String) {
    if (!isSyncedSettingsKey(key)) return
    val map = readAudioSettingsTsMap()
    map[key] = System.currentTimeMillis()
    writeAudioSettingsTsMap(map)
}

// ── 「已同步值」快照（2026-12-08 审查补）──
//
// ## 为什么需要它
//
// 远端采纳后必须**不**再被本机监听器当成「用户改了」——否则会 bump 出一个
// `now` 的时间戳，下一轮同步把本机变成最新版本、反过来覆盖其它设备，
// 然后其它设备又回声……两台设备就这么来回抖，每轮都多传一次整包。
//
// 旧实现靠 `applyingRemoteAudioSettings` 这个 volatile 布尔把写入包起来。
// 但 `SharedPreferences` 的监听器**不是在 apply() 里同步调用的**：
// `commitToMemory` 只是把变更排进 handler，真正的回调发生在主线程下一轮消息。
// 于是 `finally { applyingRemoteAudioSettings = false }` 几乎必然先执行，
// 监听器跑起来时标志已经是 false —— 抑制形同虚设。
//
// 现在改成**比内容**而不是比时序：远端写进来的值记进快照，监听器看到
// 「当前值 == 快照值」就认定这次变更不是用户改的，只刷新快照、不 bump。
// 用户真的改值时两边必然不等，走正常路径。没有时间窗，也没有竞态。

private const val PREF_APPLIED_VALUES = "audio_settings_applied_values"

/** key → 上次「已确认同步」的值（Bool 编码成 "true"/"false"，字符串原样）。 */
private fun MusicSyncCoordinator.readAppliedSettingsValues(): MutableMap<String, String> {
    val raw = cloudPrefs.getString(PREF_APPLIED_VALUES, null) ?: return mutableMapOf()
    if (raw.isBlank()) return mutableMapOf()
    val parsed = runCatching {
        AppJson.gson.fromJson<Map<*, *>>(raw, Map::class.java)
    }.getOrNull() ?: return mutableMapOf()
    val result = mutableMapOf<String, String>()
    for ((k, v) in parsed) {
        val key = k as? String ?: continue
        val value = v as? String ?: continue
        result[key] = value
    }
    return result
}

private fun MusicSyncCoordinator.writeAppliedSettingsValues(map: Map<String, String>) {
    cloudPrefs.edit()
        .putString(PREF_APPLIED_VALUES, if (map.isEmpty()) "" else AppJson.gson.toJson(map))
        .apply()
}

/** 读取某个同步 key 在当前 prefs 里的值（统一编码成字符串）。 */
private fun MusicSyncCoordinator.currentSettingsValue(key: String): String {
    val prefs = audioSettingsPrefs()
    return when (key) {
        KeyBlockedArtists -> prefs.getString(key, "") ?: ""
        KeyDownloadNamingMode, KeySeekBarMode -> prefs.getString(key, null) ?: ""
        else -> if (prefs.getBoolean(key, false)) "true" else "false"
    }
}

/**
 * 监听器入口：本机值确实变了才算「用户改了」。
 *
 * @return true = 需要 bump 时间戳并调度同步；false = 是远端回声或值未变，忽略。
 */
internal fun MusicSyncCoordinator.onSyncedSettingChanged(key: String): Boolean {
    if (!isSyncedSettingsKey(key)) return false
    val applied = readAppliedSettingsValues()
    val current = currentSettingsValue(key)
    // ── 快照缺失 = 首次见到这个 key（老版本升级上来、或从未同步过）──
    //
    // 这时**必须**按「用户改动」处理，否则该 key 永远不会被记录时间戳，
    // 也就永远不会进载荷 —— 表现是「这一项设置怎么都不同步」。
    // 只有快照里已经有该 key、且值与当前一致时，才是回声。
    if (applied[key] == current) return false
    applied[key] = current
    writeAppliedSettingsValues(applied)
    return true
}

private fun MusicSyncCoordinator.audioSettingsDefaultValue(key: String): Any = when (key) {
    "karaoke_lyrics_enabled" -> true
    KeyDownloadNamingMode -> DownloadNamingMode.SongArtist.name
    KeySeekBarMode -> SeekBarMode.RELATIVE_DRAG.name
    KeyBlockedArtists -> ""
    else -> false
}

/** 返回 Boolean/String，非法枚举名返回 null（由调用方回退默认值） */
private fun MusicSyncCoordinator.decodeAudioSettingsValue(key: String, raw: String): Any? = when (key) {
    KeyBlockedArtists -> raw
    KeyDownloadNamingMode -> raw.takeIf { runCatching { DownloadNamingMode.valueOf(it) }.isSuccess }
    KeySeekBarMode -> raw.takeIf { runCatching { SeekBarMode.valueOf(it) }.isSuccess }
    else -> when (raw.lowercase()) {
        "true" -> true
        "false" -> false
        else -> null
    }
}

internal fun MusicSyncCoordinator.buildAudioSettingsPart(): MvWebDavSettingsPart {
    val prefs = audioSettingsPrefs()
    val tsMap = readAudioSettingsTsMap()
    val u = mutableMapOf<String, Long>()
    val v = mutableMapOf<String, String>()
    val keys = SYNCED_SETTINGS_KEYS
    for (key in keys) {
        val ts = tsMap[key] ?: 0L
        if (ts <= 0L) continue
        u[key] = ts
        v[key] = when (key) {
            KeyBlockedArtists -> prefs.getString(key, "") ?: ""
            KeyDownloadNamingMode, KeySeekBarMode -> prefs.getString(key, null) ?: ""
            else -> if (prefs.getBoolean(key, false)) "true" else "false"
        }
    }
    return MvWebDavSettingsPart(u = u, v = v)
}

/**
 * 远端音频设置合并：仅当远端某 key 的时间戳严格大于本地时采纳（值 + 远端 ts 原样）。
 * 调用方已持 cloudSyncMutex。
 *
 * 回声抑制不靠标志位，而是把采纳的值写进「已同步值快照」，
 * 由 [onSyncedSettingChanged] 按内容识别（原因见那里的注释）。
 */
internal fun MusicSyncCoordinator.applyRemoteAudioSettings(remote: MvWebDavSettingsPart?, now: Long) {
    if (remote == null || remote.u.isEmpty()) return
    val prefs = audioSettingsPrefs()
    val localTs = readAudioSettingsTsMap()
    val newTs = localTs.toMutableMap()
    val appliedValues = readAppliedSettingsValues()
    val editor = prefs.edit()
    var wrote = false
    val keys = SYNCED_SETTINGS_KEYS
    for (key in keys) {
        val rTs = remote.u[key] ?: 0L
        if (rTs <= 0L) continue
        if (rTs <= (localTs[key] ?: 0L)) continue
        when {
            key == KeyBlockedArtists -> {
                val next = (decodeAudioSettingsValue(key, remote.v[key] ?: "") as? String)
                    ?: (audioSettingsDefaultValue(key) as String)
                if ((prefs.getString(key, "") ?: "") != next) {
                    editor.putString(key, next)
                    wrote = true
                }
                // 记「即将生效的值」而不是读 prefs：此刻 apply 还没执行，读到的还是旧值。
                // 值本来就相等时 next == 现值，记进去同样正确。
                appliedValues[key] = next
            }
            key == KeyDownloadNamingMode || key == KeySeekBarMode -> {
                val next = (remote.v[key]?.let { decodeAudioSettingsValue(key, it) } as? String)
                    ?: (audioSettingsDefaultValue(key) as String)
                if ((prefs.getString(key, null) ?: "") != next) {
                    editor.putString(key, next)
                    wrote = true
                }
                appliedValues[key] = next
            }
            else -> {
                val next = (remote.v[key]?.let { decodeAudioSettingsValue(key, it) } as? Boolean)
                    ?: (audioSettingsDefaultValue(key) as Boolean)
                if (prefs.getBoolean(key, key == "karaoke_lyrics_enabled") != next) {
                    editor.putBoolean(key, next)
                    wrote = true
                }
                appliedValues[key] = if (next) "true" else "false"
            }
        }
        newTs[key] = rTs
    }
    if (wrote) editor.apply()
    writeAudioSettingsTsMap(newTs)
    // 快照必须在 apply 之后写：监听器虽然被派发到主线程队列（不会在 apply 内同步执行），
    // 但它可能在别的线程排队等待，这里越早落盘越安全。
    writeAppliedSettingsValues(appliedValues)
}

// ── 雷达页同步分区：捕获记录 + 雷达设置/擦肩留言预设 + 私聊记录 ──

/**
 * 构建雷达同步分区。
 * 聊天记录经 RadarChat.exportForSync 占位化：文字/表情原样，
 * 图片/语音/文件只保留 UI 表现数据（秒数/文件名/占位标记），不含媒体字节。
 */
internal fun MusicSyncCoordinator.buildRadarSyncPart(): MvWebDavRadarPart? {
    return runCatching {
        val context = app
        val capturesFile = java.io.File(context.filesDir, "radar_captures.json")
        val chatFile = java.io.File(context.filesDir, "radar_chat_history.json")
        val u = maxOf(
            capturesFile.takeIf { it.exists() }?.lastModified() ?: 0L,
            chatFile.takeIf { it.exists() }?.lastModified() ?: 0L
        )
        val capJson = runCatching {
            AppJson.gson.toJson(RadarCaptureStore.load(context))
        }.getOrNull()?.takeIf { it.isNotBlank() && it != "[]" && it != "null" }
        val capDel = RadarCaptureStore.exportTombstones(context)
            .map { MvRadarCaptureDelete(key = it.key, deletedAt = it.deletedAt) }
            .takeIf { it.isNotEmpty() }
        val chatExport = RadarChat.exportForSync(context)
        val prefExport = RadarPrefs.exportForSync(context)
        // 私聊备注（2026-12-08）：只同步用户手写的 remark，不带 name/avatarUrl
        val (remarkMap, remarkTs) = com.sennagiapp.mgaide.data.radar.RadarPeerStore
            .exportRemarksForSync(context)
        if (u == 0L && capJson == null && capDel == null && chatExport.isEmpty() &&
            RadarPrefs.settingsSyncTs(context) == 0L && remarkMap.isEmpty()
        ) {
            return@runCatching null
        }
        MvWebDavRadarPart(
            u = u,
            pu = RadarPrefs.settingsSyncTs(context),
            cap = capJson,
            pref = prefExport.takeIf { it.isNotEmpty() },
            chat = chatExport.mapValues { (_, list) -> AppJson.gson.toJson(list) }.takeIf { it.isNotEmpty() },
            capDel = capDel,
            remark = remarkMap.takeIf { it.isNotEmpty() },
            remarkAt = remarkTs.takeIf { it.isNotEmpty() },
        )
    }.getOrNull()
}

/**
 * 应用同步来的雷达分区：
 * - 捕获记录：按 uid@capturedAt 并集合并，本地优先、远端补缺；
 * - 聊天记录：按会话并集合并，本机真实媒体消息不被占位降级；
 * - 设置/擦肩留言预设：仅当远端盖戳（pu）比本地新时整体应用（最后写入胜出）。
 */
internal suspend fun MusicSyncCoordinator.applyRadarSync(part: MvWebDavRadarPart?) {
    if (part == null) {
        // 排查用：远端 envelope 里没有雷达分区（对方设备未用过雷达页/未推送过雷达）
        android.util.Log.i("MgaideSync", "radar: 跳过（远端无 radar 分区）")
        return
    }
    withContext(Dispatchers.IO) {
        val ctx = app
        var capBefore = 0
        var capAfter = 0
        part.cap?.let { json ->
            runCatching {
                val type = object : com.google.gson.reflect.TypeToken<List<RadarCaptureRecord>>() {}.type
                val remote = AppJson.gson.fromJson<List<RadarCaptureRecord>>(json, type).orEmpty()
                val remoteStones = part.capDel.orEmpty().map {
                    com.sennagiapp.mgaide.data.radar.RadarCaptureDeleteTombstone(it.key, it.deletedAt)
                }
                if (remote.isNotEmpty() || remoteStones.isNotEmpty()) {
                    capBefore = RadarCaptureStore.load(ctx).size
                    capAfter = RadarCaptureStore.mergeFromSync(ctx, remote, remoteStones).size
                }
            }
        } ?: run {
            // 远端没有捕获列表、只带墓碑时也合并（纯删除同步）
            val remoteStones = part.capDel.orEmpty().map {
                com.sennagiapp.mgaide.data.radar.RadarCaptureDeleteTombstone(it.key, it.deletedAt)
            }
            if (remoteStones.isNotEmpty()) {
                capBefore = RadarCaptureStore.load(ctx).size
                capAfter = RadarCaptureStore.mergeFromSync(ctx, emptyList(), remoteStones).size
            }
        }
        part.chat?.let { map ->
            runCatching {
                val remote = map.entries.mapNotNull { (uid, json) ->
                    val list = runCatching {
                        AppJson.gson.fromJson<List<RadarChat.ChatMessage>>(json, object : com.google.gson.reflect.TypeToken<List<RadarChat.ChatMessage>>() {}.type)
                    }.getOrNull().orEmpty()
                    if (list.isEmpty()) null else uid to list
                }.toMap()
                if (remote.isNotEmpty()) RadarChat.applyFromSync(ctx, remote)
            }
        }
        val prefApplied = part.pu > RadarPrefs.settingsSyncTs(ctx)
        if (prefApplied) {
            RadarPrefs.applyFromSync(ctx, part.pref.orEmpty(), ts = part.pu)
        }
        // 私聊备注（2026-12-08）：按 uid 逐条比时间戳，远端严格更新才采纳。
        // 必须在 IO 线程做完（读写 json 文件），放在这里正好在 withContext(IO) 内。
        val remarkApplied = runCatching {
            com.sennagiapp.mgaide.data.radar.RadarPeerStore
                .mergeRemarksFromSync(ctx, part.remark, part.remarkAt)
        }.getOrDefault(false)
        // 排查用：本次雷达分区到底带了什么、落了多少（logcat 过滤 MgaideSync）
        android.util.Log.i(
            "MgaideSync",
            "radar 应用: cap=${part.cap?.length ?: 0}B($capBefore→$capAfter) " +
                "chat会话=${part.chat?.size ?: 0} " +
                "备注=${part.remark?.size ?: 0}条(${if (remarkApplied) "已写入" else "跳过(本地更新或无变化)"}) " +
                "设置=${if (prefApplied) "已应用" else "跳过(本地更新)"}(远端pu=${part.pu})"
        )
    }
}

/**
 * 小镇助手交易记录归属的 UID（2026-11-14 加进云同步）。
 *
 * 记录按**猫吧账号 uid** 分桶（小镇页和小部件都拿 `mgProfile.uid` 去读），不是本地登录
 * uid，所以这里必须先取 mgProfile，拿不到才退回当前 uid；两者都为空 = 没登录，不同步。
 */
internal fun MusicSyncCoordinator.townSyncUid(): String =
    deviceData.profile?.uid?.trim().orEmpty().ifBlank { deviceData.uid?.trim().orEmpty() }
/** 本机待同步的交易记录；空列表返回 null，别往载荷里塞一个空数组。 */
internal fun MusicSyncCoordinator.townSyncRecordsOrNull(): List<TownTransferRecord>? {
    val uid = townSyncUid()
    if (uid.isEmpty()) return null
    return runCatching { TownTransferHistoryStore.load(app, uid) }
        .getOrNull()
        ?.takeIf { it.isNotEmpty() }
}

/**
 * 把远端交易记录并进本地（并集去重，**不做整份覆盖**）。
 *
 * 网关没有流水接口，两台设备各自只记了自己发起的那些笔 —— 谁都不是完整历史，
 * 用任一侧覆盖另一侧都会丢记录。合并后发一次 [TownBalanceEvents.notifyChanged]，
 * 小镇页和小部件据此重读本地数据。
 *
 * [remoteAccountUid]：载荷作者的猫吧 uid。对端可能登录的是**另一个**猫吧账号 ——
 * 那种情况下它的流水属于别人，不能并进来。
 */
internal fun MusicSyncCoordinator.applyTownTransfersFromRemote(
    remote: List<TownTransferRecord>?,
    remoteAccountUid: String? = null
) {
    if (remote.isNullOrEmpty()) return
    val uid = townSyncUid()
    if (uid.isEmpty()) return
    val remoteUid = remoteAccountUid?.trim().orEmpty()
    if (remoteUid.isNotEmpty() && !remoteUid.equals(uid, ignoreCase = true)) return
    val changed = runCatching {
        TownTransferHistoryStore.mergeRemote(app, uid, remote)
    }.getOrDefault(false)
    if (changed) TownBalanceEvents.notifyChanged()
}

/**
 * 把远端歌单并进本地（2026-12-19 用户「新增一下歌单云同步能力」）。
 *
 * 合并规则见 `data/sync/PlaylistMerge.kt`：歌单层按 id 对齐 + 墓碑传播删除，内容层整个
 * 歌单按 updatedAt LWW。这里只负责读本地 → 调纯函数 → 落盘。
 *
 * @param remote 远端歌单；**null 表示对端是旧版客户端**（载荷里没有这个字段），整段跳过 ——
 *               既不能把本地歌单清空（对端只是不认识），也没有东西可合并。
 * @param remoteTombstones 远端歌单墓碑
 */
internal fun MusicSyncCoordinator.applyRemotePlaylists(
    remote: List<com.sennagiapp.mgaide.data.sync.PlaylistSyncEntry>?,
    remoteTombstones: Map<String, Long>?,
) {
    if (remote == null) return
    val local = com.sennagiapp.mgaide.data.mine.MinePlaylistStore.load(app)
        .map { com.sennagiapp.mgaide.data.sync.PlaylistSyncEntry(it.id, it.name, it.songs, it.updatedAt) }
    val localTombstones = com.sennagiapp.mgaide.data.mine.MinePlaylistStore.tombstones(app)
    val decision = com.sennagiapp.mgaide.data.sync.resolvePlaylistMerge(
        local = local,
        remote = remote,
        localTombstones = localTombstones,
        remoteTombstones = remoteTombstones.orEmpty(),
    )
    val merged = decision.playlists.map {
        com.sennagiapp.mgaide.data.mine.MinePlaylist(it.id, it.name, it.songs, it.updatedAt)
    }
    val changed = merged != local || decision.tombstones != localTombstones
    if (changed) {
        com.sennagiapp.mgaide.data.mine.MinePlaylistStore.replaceFromSync(app, merged, decision.tombstones)
        android.util.Log.w(
            "MgaideSync",
            "歌单合并(云端): 本地=${local.size} 远端=${remote.size} → 结果=${merged.size}" +
                " 本地独有=${decision.localOnlyCount} 远端独有=${decision.remoteOnlyCount}" +
                " 墓碑=${decision.tombstones.size} 需推送=${decision.needPush}",
        )
        if (decision.remoteOnlyCount > 0) {
            emitSyncEvent("同步：云端有 ${decision.remoteOnlyCount} 个本地没有的歌单，已合并为 ${merged.size} 个")
        }
    }
    // 歌单本体合并完，确保每个存活歌单在音频分区网格里都有一张卡。
    // 歌单卡片是布局里的 `playlist_<id>` 实例条目，与本体是两份数据：此前云同步只合并本体、
    // 不碰布局，而布局又是整份 LWW 覆盖 —— 云端那份没有歌单条目时一刷新就把本地的冲掉了
    // （2026-12-19 用户「一刷新直接歌单消失了……音频分区里看不到」）。这里按合并后的本体
    // 把缺的条目补回音频分区末尾（已有条目的位置/顺序不动）。
    com.sennagiapp.mgaide.data.mine.MineWidgetLayoutSync.ensurePlaylistEntries(app, merged.map { it.id })
}

internal fun MvCloudSyncPullResponse.xiamenSection() = RemoteXiamenMarks(
    ids = xiamenMarkIds,
    keys = xiamenMarkKeys,
    marks = xiamenMarks,
    deletes = xiamenMarkDeletes,
    updatedAt = xiamenMarksUpdatedAt ?: 0L,
    deletesUpdatedAt = xiamenMarkDeletesUpdatedAt ?: 0L,
)
