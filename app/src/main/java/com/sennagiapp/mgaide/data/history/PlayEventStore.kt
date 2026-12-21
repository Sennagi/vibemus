package com.sennagiapp.mgaide.data.history

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.MessageDigest

/**
 * 一次收听会话 = 一条不可变事件（append-only）。
 *
 * 设计原则（2026-10-28 重构，参考 Spotify Extended Streaming History / Plex
 * metadata_item_views / Navidrome scrobble 的共同形态）：
 * - **只追加，不修改身份**：事件一旦写入，pk [id] 永远不变；
 *   会话进行中只允许增长 [msListened]（同 id upsert，天然幂等，跨设备按 id 并集合并）。
 * - **统计是算出来的，不是维护出来的**：按天时长 / 次数全部由事件聚合（见 [PlayEventStore]），
 *   不再有任何"只增不减、无法自证"的账本文件。
 * - **永不因解析失败删除事件**：捕获时的最佳已知元数据（title/artist/tag）随事件一起入库，
 *   曲库后来怎么变都不影响"那天听过什么"的展示。
 */
/**
 * 历史元数据刷新用：事件里的歌手快照与曲库条目歌手是否同一个人。
 *
 * 完全相等，或任一方带多个歌手（`Hanser / 某某`、`Hanser、某某`）时以它开头且后面
 * 紧跟分隔符 —— 避免「Hanser」误配到「HanserX」。
 */
internal fun matchHistoryArtist(eventArtist: String, itemArtist: String): Boolean {
    val a = eventArtist.trim()
    val b = itemArtist.trim()
    if (a.isEmpty() || b.isEmpty()) return false
    if (a == b) return true
    fun prefixMatch(short: String, long: String): Boolean {
        if (!long.startsWith(short)) return false
        val next = long.getOrNull(short.length) ?: return true
        return next.let { it == '/' || it == '、' || it == ',' || it == '，' || it == '&' || it.isWhitespace() }
    }
    return prefixMatch(a, b) || prefixMatch(b, a)
}

@Entity(
    tableName = "play_events",
    indices = [Index("ts"), Index("songKey")]
)
data class PlayEventEntity(
    /** sha1("$ts|$songKey")：同一次播放的稳定身份，同步并集/重复 upsert 都落在同一条上 */
    @PrimaryKey val id: String,
    /** 会话开始时间（epoch ms）。跨天归属也按它算：整段收听记在开始那天 */
    val ts: Long,
    /** 歌曲身份（playbackHistoryKey / stableKey 口径），用户"按歌删记录"用它匹配 */
    val songKey: String,
    /** 本段实际收听毫秒数 */
    val msListened: Long,
    /** 会话结束原因：playing(进行中) / completed / skipped / session_end */
    val reasonEnd: String,
    /** 捕获时的标题快照 */
    val title: String,
    /** 捕获时的歌手快照 */
    val artist: String,
    /** 捕获时的封面快照（历史页展示用） */
    val cover: String,
    /** 捕获时的 tag 快照 */
    val tag: String,
    /** 可重播地址（url/down，尽力而为，可空） */
    val playUrl: String,
    /**
     * 采集这条事件的设备 id（[com.sennagiapp.mgaide.data.sync.DeviceIdentity]）。
     *
     * 空串 = 未知来源：升级前的老事件、兜底伪事件。规则是**采集时写一次、之后永不改写**
     * （导入/上传只补空值，见 [PlayEventStore.importCandidates]）—— 否则 B 设备把 A 的历史
     * 转发出去时会盖成 B 的 id，整盘归属就串了。
     *
     * 为什么不用改主键：id 是内容指纹 sha1(ts|songKey)，ms 级时间戳下两台设备撞同一条
     * 的概率可忽略（真实会撞的只有兜底伪事件，而它本来就不参与设备统计）。
     */
    @ColumnInfo(defaultValue = "")
    val deviceId: String = "",
    val updatedAt: Long
)

@Dao
interface PlayEventDao {
    @Upsert
    suspend fun upsertAll(events: List<PlayEventEntity>)

    @Query("DELETE FROM play_events WHERE ts = :ts")
    suspend fun deleteByTs(ts: Long): Int

    @Query("DELETE FROM play_events WHERE songKey = :songKey")
    suspend fun deleteBySongKey(songKey: String): Int

    @Query("DELETE FROM play_events WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>): Int

    @Query("DELETE FROM play_events")
    suspend fun clearAll()

    @Query("SELECT * FROM play_events ORDER BY ts DESC")
    suspend fun all(): List<PlayEventEntity>

    @Query("SELECT COUNT(*) FROM play_events")
    suspend fun count(): Int
}

@Database(
    entities = [PlayEventEntity::class],
    version = 2,
    exportSchema = false
)
abstract class PlayEventDatabase : RoomDatabase() {
    abstract fun playEventDao(): PlayEventDao

    companion object {
        private const val DB_NAME = "play_events.db"

        /**
         * 1→2（2026-11-11）：加 deviceId 记录"这条收听是哪台设备采的"。
         *
         * 只 ADD COLUMN，**不动主键、不重建表** —— id 仍是 sha1(ts|songKey)，同步并集语义
         * 完全不变。老事件统一拿默认值 ''（未知设备），随新播放与后续同步慢慢补齐。
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE play_events ADD COLUMN deviceId TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var INSTANCE: PlayEventDatabase? = null

        fun getInstance(context: Context): PlayEventDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PlayEventDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

/**
 * 收听事件存储 + 唯一写入口（[tick] / [beginSession] / [endSession] / [importCandidates] /
 * [deleteByTs] / [deleteBySongKey] / [clearAll]）。
 *
 * 内存里持有一份按 ts 降序的事件列表（[events]），聚合（按天时长/次数）直接由它算出；
 * Room 只负责落盘。写入一律 upsert（同 id 覆盖），因此：
 * - 会话进行中每 60s 把增长中的 [msListened] 落盘一次，进程被杀最多丢 60s；
 * - 云/局域网同步把同一事件反复推过来也不会翻倍（同 id 覆盖）。
 */
class PlayEventStore private constructor(context: Context) {

    private val dao = PlayEventDatabase.getInstance(context).playEventDao()

    /**
     * 本机设备 id：**采集时**写进事件的那一个。
     * 构建期取一次就够 —— [com.sennagiapp.mgaide.data.sync.DeviceIdentity] 的 id 生成后
     * 不再变（存在独立 prefs 里，登出也不清）。
     */
    private val localDeviceId: String = runCatching {
        com.sennagiapp.mgaide.data.sync.DeviceIdentity.setIdIfAbsent(context.applicationContext)
    }.getOrDefault("")

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    private val _events = MutableStateFlow<List<PlayEventEntity>>(emptyList())

    /** 全部事件，ts 降序。聚合与展示投影都从它推导 */
    val events: StateFlow<List<PlayEventEntity>> = _events.asStateFlow()

    /** 进行中的会话（同一时刻最多一个） */
    private var open: OpenSession? = null

    /** 会话代次：每 beginSession 一次递增；异步结算用它校验目标会话未被换掉 */
    @Volatile
    private var sessionGeneration = 0L

    /** 当前进行中会话的代次（无会话时也返回当前值，供调用方在入口快照） */
    val currentSessionGeneration: Long get() = sessionGeneration

    /** 当前进行中会话的开始时间（无则 null）——镜像给 ViewModel 的结算竞态防护用 */
    val openSessionTs: Long?
        get() = open?.ts

    private data class OpenSession(
        val id: String,
        val ts: Long,
        /** 采集设备 id：接管（adopt）时沿用原事件的来源，新会话用本机 id */
        val deviceId: String,
        val songKey: String,
        val title: String,
        val artist: String,
        val cover: String,
        val tag: String,
        val playUrl: String,
        var msListened: Long,
        var reasonEnd: String,
        /** 是否已经落过盘（决定 endSession 时小会话要不要 DELETE） */
        var persisted: Boolean
    )

    companion object {
        /** 低于该时长不入库（双击/误触产生的半秒会话） */
        const val MIN_STORE_MS = 3_000L

        /** 计"一次收听"的门槛（与旧 ≤10s 结算口径一致，呈现层过滤用它） */
        const val COUNT_MIN_MS = 10_000L

        /**
         * 时长兜底伪事件的标记（2026-10-29）：远端按天账本里某天有时长、本机却没有任何
         * 那条播放的明细时，会合成一条它来承载"真实听过的时长"（时长不能凭空消失）。
         * 但它不是真实播放：**不能计成一次收听、不能进歌曲排行、也不能再同步出去**，
         * 否则总次数虚增、排行里冒出"未知收听"（用户反馈：平板第三名是未知收听）。
         */
        const val BACKFILL_TAG = "sync_backfill"

        /** 时长兜底伪事件的固定标题：它不是一首歌，不该出现在歌曲排行里 */
        const val BACKFILL_TITLE = "未知收听"

        /** 时长兜底伪事件的身份前缀：songKey / 标题都可能被写成 unknown:yyyy-MM-dd */
        private const val UNKNOWN_KEY_PREFIX = "unknown:"

        /**
         * 兜底伪事件的**唯一**判定（2026-11-10 归一）。
         *
         * 历史上有两种形态：正常形态 songKey=unknown:yyyy-MM-dd；以及被别的设备/旧版本
         * 把 songKey 当标题导出后再导入本机的形态 —— songKey 被重算成 meta:unknown:...，
         * 标题里却留着 unknown:yyyy-MM-dd。以前"按 tag"和"按精确标题"各写一套判定，
         * 第二种形态两边都漏，于是它被当成一次真实收听进了次数与排行。
         * 现在装载归一、导入归并、次数/明细投影统一问这一个函数。
         */
        fun isBackfillIdentity(songKey: String?, title: String?): Boolean {
            val key = songKey.orEmpty()
            val name = title.orEmpty()
            return key.startsWith(UNKNOWN_KEY_PREFIX) ||
                name.startsWith(UNKNOWN_KEY_PREFIX) ||
                name == BACKFILL_TITLE
        }

        /** 已是落库事件时用这个（把 tag 也算进身份） */
        fun isBackfillEvent(e: PlayEventEntity): Boolean =
            e.tag == BACKFILL_TAG || isBackfillIdentity(e.songKey, e.title)

        /** 会话进行中落盘间隔：进程被杀最多丢这段时间的收听 */
        private const val SESSION_FLUSH_INTERVAL_MS = 60_000L

        /** 续播接管窗口：同曲最近一次收听在该时间内，继续记在同一条事件上 */
        private const val ADOPT_WINDOW_MS = 6L * 60 * 60 * 1000

        @Volatile
        private var INSTANCE: PlayEventStore? = null

        fun getInstance(context: Context): PlayEventStore {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PlayEventStore(context.applicationContext).also { INSTANCE = it }
            }
        }

        fun eventId(ts: Long, songKey: String): String =
            sha1("$ts|$songKey")

        private fun sha1(raw: String): String {
            val digest = MessageDigest.getInstance("SHA-1").digest(raw.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }
    }

    /** 从 Room 装载（启动/迁移后调用一次），顺手把老数据的兜底事件归一后回写 */
    suspend fun loadFromDisk() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val loaded = dao.all()
            val stale = loaded.filter(::isBackfillMislabeled)
            _events.value = if (stale.isEmpty()) loaded
            else loaded.map { if (isBackfillMislabeled(it)) it.copy(tag = BACKFILL_TAG) else it }
            if (stale.isNotEmpty()) dao.upsertAll(_events.value)
        }
    }

    /**
     * 老数据里的兜底伪事件（songKey/标题 = unknown:yyyy-MM-dd，或标题="未知收听"）曾被写成
     * 普通 tag，于是被算成一次真实收听；对端同一批记录却是兜底 —— 实测手机 6328 次 /
     * PC 6222 次，差的 106 条正是它们。一律按兜底重打标记（不计次、不进明细）。
     */
    private fun isBackfillMislabeled(e: PlayEventEntity): Boolean =
        e.tag != BACKFILL_TAG && isBackfillEvent(e)

    /**
     * 计时心跳：给进行中的会话累加真实收听时长。
     * 每 [SESSION_FLUSH_INTERVAL_MS] 落盘一次（同 id upsert）。
     */
    fun tick(deltaMs: Long) {
        val session = open ?: return
        if (deltaMs <= 0L) return
        ioScope.launch { updateOpenSession(deltaMs) }
    }

    private suspend fun updateOpenSession(deltaMs: Long) {
        mutex.withLock {
            val session = open ?: return@withLock
            session.msListened += deltaMs
            session.reasonEnd = "playing"
            applyInMemory(
                PlayEventEntity(
                    id = session.id, ts = session.ts, deviceId = session.deviceId,
                    songKey = session.songKey,
                    msListened = session.msListened, reasonEnd = session.reasonEnd,
                    title = session.title, artist = session.artist, cover = session.cover,
                    tag = session.tag, playUrl = session.playUrl, updatedAt = System.currentTimeMillis()
                )
            )
            if (session.msListened >= SESSION_FLUSH_INTERVAL_MS && !session.persisted) {
                session.persisted = true
                persistEvent(session.id)
            }
        }
    }

    /**
     * 开始一次收听会话。若上一会话还开着会先 [endSession]（reason=skipped）。
     *
     * [allowAdopt]：关应用后续播同一首歌时，若该曲最近一次收听在 [ADOPT_WINDOW_MS] 内，
     * 则**继续**那条事件（同 id，ms 累加）——次数不虚增、时长连续，等价于旧版的"接管"语义。
     */
    suspend fun beginSession(
        ts: Long,
        songKey: String,
        title: String?,
        artist: String?,
        cover: String?,
        tag: String?,
        playUrl: String?,
        allowAdopt: Boolean
    ) = withContext(Dispatchers.IO) {
        endSession("skipped")
        mutex.withLock {
            var adoptId: String? = null
            if (allowAdopt) {
                val now = System.currentTimeMillis()
                val last = _events.value.firstOrNull {
                    it.songKey == songKey && (now - (it.ts + it.msListened)) in 0..ADOPT_WINDOW_MS
                }
                if (last != null) adoptId = last.id
            }
            open = if (adoptId != null) {
                val adopted = _events.value.first { it.id == adoptId }
                OpenSession(
                    // 接管的是本机那条事件：来源沿用原值（老数据为空时补成本机），不另起身份
                    id = adopted.id, ts = adopted.ts,
                    deviceId = adopted.deviceId.ifBlank { localDeviceId },
                    songKey = adopted.songKey,
                    title = adopted.title.ifBlank { title.orEmpty() },
                    artist = adopted.artist.ifBlank { artist.orEmpty() },
                    cover = adopted.cover.ifBlank { cover.orEmpty() },
                    tag = adopted.tag, playUrl = playUrl.orEmpty().ifBlank { adopted.playUrl },
                    msListened = adopted.msListened, reasonEnd = "playing",
                    persisted = true
                )
            } else {
                OpenSession(
                    id = eventId(ts, songKey), ts = ts,
                    deviceId = localDeviceId,
                    songKey = songKey,
                    title = title.orEmpty(), artist = artist.orEmpty(),
                    cover = cover.orEmpty(), tag = tag.orEmpty(),
                    playUrl = playUrl.orEmpty(), msListened = 0L, reasonEnd = "playing",
                    persisted = false
                )
            }
            // 会话代次：每开一次会话递增，异步结算用它校验"要关的还是不是这个会话"
            sessionGeneration++
            // 会话一开就把事件放进内存列表（ms=0 不参与统计与展示，但身份先占住：
            // 同一曲 1.5s 内的重复起播会命中同一条，天然去重）
            val session = open!!
            applyInMemory(
                PlayEventEntity(
                    id = session.id, ts = session.ts, deviceId = session.deviceId,
                    songKey = session.songKey,
                    msListened = session.msListened, reasonEnd = session.reasonEnd,
                    title = session.title, artist = session.artist, cover = session.cover,
                    tag = session.tag, playUrl = session.playUrl, updatedAt = System.currentTimeMillis()
                )
            )
            if (!session.persisted) {
                session.persisted = true
                persistEvent(session.id)
            }
        }
    }

    /**
     * 结束当前会话：≥[MIN_STORE_MS] 才保留，太短的小会话直接撤掉（从未参与过统计）。
     *
     * [expectedGeneration]：异步结算的防竞态锁——调用方在入口快照 [currentSessionGeneration]，
     * 协程真正执行时若代次已变（期间开了新会话），本次结算直接放弃，绝不误关新会话。
     */
    suspend fun endSession(reason: String, expectedGeneration: Long? = null) = withContext(Dispatchers.IO) {
        val session = open ?: return@withContext
        if (expectedGeneration != null && sessionGeneration != expectedGeneration) return@withContext
        open = null
        mutex.withLock {
            if (session.msListened < MIN_STORE_MS) {
                if (session.persisted) {
                    // 按 **id** 删，不按 ts 删（2026-11-11）：同一毫秒可能有别的事件、
                    // 不同设备也可能落在同一时刻，按 ts 删会连带删掉别人的真实记录
                    dao.deleteByIds(listOf(session.id))
                    _events.value = _events.value.filterNot { it.id == session.id }
                }
                return@withLock
            }
            applyInMemory(
                PlayEventEntity(
                    id = session.id, ts = session.ts, deviceId = session.deviceId,
                    songKey = session.songKey,
                    msListened = session.msListened, reasonEnd = reason,
                    title = session.title, artist = session.artist, cover = session.cover,
                    tag = session.tag, playUrl = session.playUrl, updatedAt = System.currentTimeMillis()
                )
            )
            persistEvent(session.id)
        }
    }

    /** 用户删除单条（时间戳口径，与旧 deletePlaybackRecord 一致） */
    suspend fun deleteByTs(ts: Long) = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (open?.ts == ts) open = null
            dao.deleteByTs(ts)
            _events.value = _events.value.filterNot { it.ts == ts }
        }
    }

    /** 用户删除某首歌的全部记录 */
    suspend fun deleteBySongKey(songKey: String) = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (open?.songKey == songKey) open = null
            dao.deleteBySongKey(songKey)
            _events.value = _events.value.filterNot { it.songKey == songKey }
        }
    }

    /** 占位净化用：删除指定 id 的事件（同 ts 有真实记录时清掉重复的占位表示） */
    suspend fun deleteByIds(ids: List<String>) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        mutex.withLock {
            dao.deleteByIds(ids)
            val drop = ids.toSet()
            _events.value = _events.value.filterNot { it.id in drop }
        }
    }

    /**
     * 占位净化用：把 sourceIds 事件携带的收听时长并入 targetId 事件（时长不凭空消失），
     * 然后删除 sourceIds。占位事件是同一次播放的重复表示，删它们时其 msListened 必须
     * 归并到保留的那条上，否则总时长缩水（2026-10-28 实测删占位后时长账本掉到 1/4）。
     */
    suspend fun absorbAndDelete(targetId: String, sourceIds: List<String>) = withContext(Dispatchers.IO) {
        if (sourceIds.isEmpty()) return@withContext
        mutex.withLock {
            val drop = sourceIds.toSet()
            var absorbed = 0L
            for (e in _events.value) {
                if (e.id in drop) absorbed += e.msListened
            }
            val target = _events.value.firstOrNull { it.id == targetId }
            if (target != null && absorbed > 0L) {
                val updated = target.copy(
                    msListened = target.msListened + absorbed,
                    updatedAt = System.currentTimeMillis()
                )
                applyInMemory(updated)
                persistEvent(updated.id)
            }
            dao.deleteByIds(sourceIds)
            _events.value = _events.value.filterNot { it.id in drop }
        }
    }

    /**
     * 占位净化用：把占位事件补写成真实元数据（id/ts/songKey/msListened 不动，
     * 只换 title/artist/cover/tag/playUrl）——"曲库 #N" 解析回真实歌名后落库。
     */
    suspend fun enrichEvent(
        id: String,
        title: String,
        artist: String,
        cover: String,
        tag: String,
        playUrl: String,
    ) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val current = _events.value.firstOrNull { it.id == id } ?: return@withLock
            val updated = current.copy(
                title = title, artist = artist, cover = cover,
                tag = tag, playUrl = playUrl, updatedAt = System.currentTimeMillis()
            )
            applyInMemory(updated)
            persistEvent(updated.id)
        }
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        mutex.withLock {
            open = null
            dao.clearAll()
            _events.value = emptyList()
        }
    }

    /**
     * 导入一份旧格式快照（云/WebDAV/局域网同步拉下来的明细 + 按天时长）：
     * 转成事件按 id 并集合并（[OnConflictStrategy] 忽略已存在的）：本机**本机播放**的
     * msListened/reason 不被覆盖；只有同步来的（reasonEnd=synced）事件按远端**精确时长**修正
     *（2026-11-01：包括 0ms —— 对端 0 秒误触必须能从本地均分估算值降回来，否则双方次数永远差一截）。
     * 本机标题缺失而快照有真实歌名时补全元数据。
     *
     * 快照里的按天时长若找不到对应事件（历史丢失的明细），合成"未知收听"事件兜底，
     * 保证总时长不因迁移/同步而变小。
     */
    suspend fun importCandidates(
        candidates: List<ImportCandidate>,
        dayDurations: Map<String, Long>
    ) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val byId = _events.value.associateBy { it.id }
            val out = LinkedHashMap<String, PlayEventEntity>()
            // 先铺已有事件（保留本机的 ms/reason）
            byId.forEach { (id, e) -> out[id] = e }
            // 同 (时刻, 标题, 歌手) 索引：同一次播放在不同设备/不同版本里可能被编码成不同
            // songKey（一条带 url、一条只剩 meta:标题|歌手），只按 id 去重会让它们双份并存 ——
            // 2026-10-29 实测手机总次数涨到 7815，比 PC 去重后的 6249 多出 1500+ 条这种重复。
            // 同一秒同一首歌只可能播一次，命中就并入已有事件，不再新增。
            val byTitle = HashMap<Triple<Long, String, String>, String>()
            byId.forEach { (id, e) ->
                if (e.title.isNotBlank()) {
                    byTitle.putIfAbsent(Triple(e.ts, e.title.trim(), e.artist.trim()), id)
                }
            }
            val dayShare = HashMap<String, Long>()
            candidates.groupingBy { dayOf(it.ts) }.eachCount().forEach { (day, n) ->
                val total = dayDurations[day] ?: 0L
                if (n > 0 && total > 0) dayShare[day] = total / n
            }
            // 本次由远端**精确时长**修正过的 id：后面"存量短时长兜底"要跳过它们，
            // 否则真实 0~9s 的会话又被抬成一次收听（2026-11-01）
            val exactIds = HashSet<String>()
            for (c in candidates) {
                val id = eventId(c.ts, c.songKey)
                val candTitle = c.title.orEmpty().trim()
                val candArtist = c.artist.orEmpty().trim()
                // null = 载荷没带（老版本，只能按天账本均分）；非 null 是精确值，0 也是精确 0ms
                val exactMs = c.msListened
                if (out[id] == null && candTitle.isNotBlank()) {
                    val dupId = byTitle[Triple(c.ts, candTitle, candArtist)]
                    if (dupId != null && out[dupId] != null) {
                        // 已有同一次播放的另一种表示 → 只并时长/补元数据，绝不新增一条
                        val dup = out.getValue(dupId)
                        out[dupId] = dup.copy(
                            msListened = maxOf(dup.msListened, exactMs ?: 0L),
                            cover = dup.cover.ifBlank { c.cover.orEmpty() },
                            tag = dup.tag.ifBlank { c.tag.orEmpty() },
                            playUrl = dup.playUrl.ifBlank { c.playUrl.orEmpty() },
                            // 来源同样只补空，不覆盖
                            deviceId = dup.deviceId.ifBlank { c.deviceId.orEmpty() },
                            updatedAt = System.currentTimeMillis()
                        )
                        if (exactMs != null) exactIds.add(dupId)
                        continue
                    }
                }
                val existing = out[id]
                out[id] = if (existing == null) {
                    PlayEventEntity(
                        id = id, ts = c.ts, songKey = c.songKey,
                        // 来源跟着快照走：这条是谁采的就记谁，本机只是搬运工。
                        // 载荷没带来源（老版本/老数据）就留空 = 未知设备。
                        deviceId = c.deviceId.orEmpty(),
                        // 带了真实时长就原样采用（含 0 / 短于 10s 的会话 —— 0 秒误触不该算一次收听）；
                        // 没带才按当天账本均分兜底，且至少抬到 COUNT_MIN_MS：保证老同步链路
                        //（只推明细不给时长）的记录不会从统计里消失。
                        msListened = exactMs ?: maxOf(dayShare[dayOf(c.ts)] ?: 0L, COUNT_MIN_MS),
                        reasonEnd = "synced",
                        title = c.title.orEmpty(), artist = c.artist.orEmpty(),
                        cover = c.cover.orEmpty(),
                        // 对端补出来的"未知收听"兜底（songKey 或标题 = unknown:yyyy-MM-dd /
                        // 标题="未知收听"）也必须是兜底：否则它会被当成一次真实收听计进次数，
                        // 两端数字反而越同步越差。判定统一走 isBackfillIdentity。
                        tag = if (isBackfillIdentity(c.songKey, c.title)) BACKFILL_TAG
                        else c.tag.orEmpty(),
                        playUrl = c.playUrl.orEmpty(), updatedAt = System.currentTimeMillis()
                    )
                } else {
                    var e = existing
                    // 来源只补空、绝不覆盖：老事件第一次带上来源时补一次，之后永久固化。
                    // 反过来（拿导入值覆盖）会让"B 设备把 A 的历史再转发出去"时把 A 盖成 B，
                    // 整盘设备归属就串了。
                    if (e.deviceId.isBlank()) {
                        val srcDevice = c.deviceId.orEmpty()
                        if (srcDevice.isNotBlank()) e = e.copy(deviceId = srcDevice)
                    }
                    if ((e.title.isBlank() && !c.title.isNullOrBlank()) ||
                        (e.cover.isBlank() && !c.cover.isNullOrBlank()) ||
                        (e.playUrl.isBlank() && !c.playUrl.isNullOrBlank())
                    ) {
                        // 本机这条缺元数据（标题/封面/地址）：用快照补全
                        e = e.copy(
                            title = e.title.ifBlank { c.title.orEmpty() },
                            artist = e.artist.ifBlank { c.artist.orEmpty() },
                            tag = e.tag.ifBlank { c.tag.orEmpty() },
                            cover = e.cover.ifBlank { c.cover.orEmpty() },
                            playUrl = e.playUrl.ifBlank { c.playUrl.orEmpty() }
                        )
                    }
                    if (e.reasonEnd == "synced" && exactMs != null && e.msListened != exactMs) {
                        // 远端精确值优先：变长照采；**变短只在"降到计次阈值以下"时采**
                        // （0 秒误触/短会话被本地均分估算成 91s 后，只有这条路能纠回来；
                        //  而 ≥10s 的短于本地的值可能是对端旧快照，按 max 口径不动）
                        if (exactMs > e.msListened || exactMs < COUNT_MIN_MS) {
                            e = e.copy(msListened = exactMs)
                            exactIds.add(id)
                        }
                    } else if (e.reasonEnd == "synced" && exactMs == null && e.msListened < COUNT_MIN_MS) {
                        // 远端也没带时长（老数据）：只能按按天账本均分兜底，但至少抬到计次阈值，
                        // 不让一次真实收听从统计里消失（只抬不压，时长不会缩水）
                        e = e.copy(msListened = maxOf(dayShare[dayOf(e.ts)] ?: 0L, COUNT_MIN_MS))
                    }
                    e
                }
                // 登记到标题索引：同一批候选内部出现两种身份时也能拦住
                if (candTitle.isNotBlank()) {
                    byTitle.putIfAbsent(Triple(c.ts, candTitle, candArtist), id)
                }
            }
            // 逐天对账（2026-10-29，与 PC 端 PlayEventStore.TopUpDay 同口径）：
            // 远端当天总时长比本地事件之和大时，补一条"未知收听"兜底承载**差额**。
            // 以前只在"当天完全没事件"时补，导致一端有时长、另一端只有明细 ——
            // PC 补出 127 条兜底、手机 0 条，两端事件数永远差一百多。
            // 兜底事件 tag=BACKFILL_TAG：不计次、不进明细投影，只保证时长不丢；
            // 目标值相同 ⇒ 两端幂等收敛到同一数字。
            val daySum = HashMap<String, Long>()
            out.values.forEach { e ->
                val d = dayOf(e.ts)
                daySum[d] = (daySum[d] ?: 0L) + e.msListened
            }
            for ((day, total) in dayDurations) {
                if (total <= 0L) continue
                val delta = total - (daySum[day] ?: 0L)
                if (delta <= 0L) continue
                val ts = java.time.LocalDate.parse(day)
                    .atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() +
                    12L * 60 * 60 * 1000
                val key = "unknown:$day"
                val id = eventId(ts, key)
                val existing = out[id]
                out[id] = if (existing != null) {
                    existing.copy(msListened = existing.msListened + delta)
                } else {
                    PlayEventEntity(
                        id = id, ts = ts, songKey = key, msListened = delta,
                        reasonEnd = "synced", title = BACKFILL_TITLE, artist = "", cover = "",
                        tag = BACKFILL_TAG, playUrl = "",
                        // 兜底伪事件不是真实播放，不归属任何设备（它只承载"对账差额"的时长，
                        // 且本来就不参与设备统计，见 totalsByDevice）
                        deviceId = "",
                        updatedAt = System.currentTimeMillis()
                    )
                }
            }
            // 兜底事件归一（2026-10-29）：合并前先把老数据里的兜底伪事件重打标记，
            // 否则它们以普通 tag 混进次数统计，两端越同步越不一致。
            out.replaceAll { _, e -> if (isBackfillMislabeled(e)) e.copy(tag = BACKFILL_TAG) else e }
            // 存量短时长兜底（原 liftShortSyncedToMin，2026-11-01 并入）：
            // 早前同步进来的估算值被「当天总时长 ÷ 条数」估短（<10s）会被计次口径挡在外面，
            // 抬回计次阈值（老设备同步一次即可补齐）。**本次已由远端精确时长修正过的 id 除外**
            // —— 那是真实的 0~9s，不能再补成一次收听；兜底占位事件也不抬（它不是真实播放）。
            out.replaceAll { id, e ->
                if (id !in exactIds && e.reasonEnd == "synced" &&
                    e.msListened > 0L && e.msListened < COUNT_MIN_MS &&
                    !isBackfillEvent(e)
                ) e.copy(msListened = COUNT_MIN_MS, updatedAt = System.currentTimeMillis())
                else e
            }
            val merged = out.values.sortedByDescending { it.ts }
            _events.value = merged
            dao.upsertAll(merged)
        }
    }

    /** 导出全量事件（同步推送用），ts 降序 */
    fun snapshotForSync(): List<PlayEventEntity> = _events.value

    // ── 聚合（呈现层投影的数据源）────────────────────────────────────────────

    /** 按天收听时长（本地时区 ISO 日期 → ms），含所有入库会话 */
    fun dailyDurations(): Map<String, Long> {
        val out = LinkedHashMap<String, Long>()
        for (e in _events.value) {
            if (e.msListened <= 0L) continue
            val day = dayOf(e.ts)
            out[day] = (out[day] ?: 0L) + e.msListened
        }
        return out
    }

    /** 按天收听次数：只数 ≥[COUNT_MIN_MS] 的会话（与旧 ≤10s 结算口径一致） */
    fun dailyCounts(): Map<String, Int> {
        val out = LinkedHashMap<String, Int>()
        for (e in _events.value) {
            if (e.msListened < COUNT_MIN_MS) continue
            // 2026-10-29：时长兜底伪事件不計次（它不是真实播放，只是承载时长的占位），
            // 否则"总次数"会被这些合成事件推高、与源设备对不上。
            // 2026-11-10 归一：判定统一问 isBackfillEvent（tag / 标题 / songKey 三种线索），
            // 老数据里以普通 tag 落盘、标题被写成 unknown:yyyy-MM-dd 的形态也能挡住
            if (isBackfillEvent(e)) continue
            val day = dayOf(e.ts)
            out[day] = (out[day] ?: 0) + 1
        }
        return out
    }

    /** 单台设备的收听合计 */
    data class DeviceTotals(val msListened: Long = 0L, val playCount: Int = 0)

    /**
     * 按设备聚合（2026-11-11）：key = 设备 id，空串 = 未知来源（升级前的老事件）。
     *
     * 口径与 [dailyDurations] / [dailyCounts] 对齐：时长含所有入库会话，
     * 次数只数 ≥[COUNT_MIN_MS] 的；**兜底伪事件整条排除** —— 它只是对账差额，
     * 不是真实播放，更不属于任何设备（用户口径：兜底的不计入设备比拼）。
     *
     * 因此各设备时长之和可能比总时长略少一截，差额就是这些兜底事件，
     * 展示时若并列"总时长"需要说明这一点。
     */
    fun totalsByDevice(): Map<String, DeviceTotals> {
        val out = LinkedHashMap<String, DeviceTotals>()
        for (e in _events.value) {
            if (e.msListened <= 0L) continue
            if (isBackfillEvent(e)) continue
            val cur = out[e.deviceId] ?: DeviceTotals()
            out[e.deviceId] = DeviceTotals(
                msListened = cur.msListened + e.msListened,
                playCount = cur.playCount + if (e.msListened >= COUNT_MIN_MS) 1 else 0
            )
        }
        return out
    }

    private fun dayOf(ts: Long): String =
        java.time.Instant.ofEpochMilli(ts).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()

    /** 内存列表同 id 覆盖（保持 ts 降序） */
    private fun applyInMemory(event: PlayEventEntity) {
        val current = _events.value.toMutableList()
        val idx = current.indexOfFirst { it.id == event.id }
        if (idx >= 0) current[idx] = event else current.add(event)
        current.sortByDescending { it.ts }
        _events.value = current
    }

    /**
     * 历史元数据刷新用：整批替换内存里的事件列表（不写盘）。
     *
     * 只改内存、不碰 Room：封面链接换源是派生值，下次任何一次真正持久化会顺带带出去；
     * 这里如果逐条 upsert 会在大库上多出一条长事务。
     */
    fun replaceInMemory(events: List<PlayEventEntity>) {
        _events.value = events.sortedByDescending { it.ts }
    }

    private fun persistEvent(id: String) {
        val event = _events.value.firstOrNull { it.id == id } ?: return
        ioScope.launch { dao.upsertAll(listOf(event)) }
    }

    /**
     * 把某天的事件时长**按比例补足**到 targetTotal（本地总和已达/超过目标则不动，只补不缩）。
     * 时长账本对齐用：占位净化误删/同步缺漏导致某天总时长掉档时回血，保证"时长不凭空消失"。
     */
    suspend fun topUpDayTo(day: String, targetTotal: Long) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val dayEvents = _events.value.filter { dayOf(it.ts) == day && it.msListened > 0 }
            if (dayEvents.isEmpty()) return@withLock
            val sum = dayEvents.sumOf { it.msListened }
            if (sum <= 0L || sum >= targetTotal) return@withLock
            // 按现有占比放大到目标总量，余数给最大的一条
            val scaled = dayEvents.map { e -> e to (e.msListened * targetTotal / sum) }
            var allocated = scaled.sumOf { it.second }
            val maxIdx = scaled.indices.maxByOrNull { scaled[it].first.msListened } ?: 0
            val final = scaled.mapIndexed { i, (e, ms) ->
                e to if (i == maxIdx) ms + (targetTotal - allocated) else ms
            }
            for ((e, ms) in final) {
                applyInMemory(e.copy(msListened = ms, updatedAt = System.currentTimeMillis()))
            }
            dao.upsertAll(final.map { (e, ms) -> e.copy(msListened = ms) })
        }
    }

    /** 同步推送用的可序列化候选（解开与 ViewModel 的类型依赖） */
    data class ImportCandidate(
        val ts: Long,
        val songKey: String,
        val title: String?,
        val artist: String?,
        val cover: String?,
        val tag: String?,
        val playUrl: String?,
        /**
         * 远端带来的真实收听时长（ms）。非 null 直接采用（**0 也是精确 0ms**）；
         * null = 载荷没带（老版本 / 旧迁移），才走按天账本均分兜底。
         */
        val msListened: Long? = null,
        /**
         * 这条事件**采集时**所在的设备 id（2026-11-11）。null/空 = 载荷没带（老版本）→
         * 落成未知设备。合并规则见 [PlayEventStore.importCandidates]：只补空、不覆盖。
         */
        val deviceId: String? = null
    )
}
