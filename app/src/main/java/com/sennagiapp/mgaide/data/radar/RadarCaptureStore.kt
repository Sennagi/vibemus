package com.sennagiapp.mgaide.data.radar

import android.content.Context
import android.location.Address
import android.location.Geocoder
import com.sennagiapp.mgaide.data.local.AppJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.StandardCopyOption
import java.util.Locale

/**
 * 一次捕获记录对方 UID、时间以及当时可用的位置。记录页从 [RadarPeerStore] 和云端资料
 * 补全名字、头像和留言。旧 JSON 中多余的档案字段由 Gson 忽略。
 */
data class RadarCaptureRecord(
    val uid: String,
    val capturedAt: Long,
    // 地址保留（2026-10-24 用户口径：记录列表显示地址）。城市取雷达页实时定位已反编码
    // 的缓存（RadarPrefs.getLastGeo），不重新走 Geocoder——减法后的负担不回升。
    val city: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
)

/** 记录在列表内的唯一键：同一 uid 可以有多条（不同时间各占一条） */
fun RadarCaptureRecord.recordKey(): String = "$uid@$capturedAt"

/** 已删除记录的墓碑（同步合并用）：key = [recordKey]，deletedAt = 本机删除时刻 */
data class RadarCaptureDeleteTombstone(val key: String, val deletedAt: Long)

object RadarCaptureStore {

    private const val FILE = "radar_captures.json"
    private const val TOMBSTONE_FILE = "radar_capture_deletes.json"
    private val gson = AppJson.gson
    private val lock = Any()
    private var accountGeneration = 0L

    /** 内存镜像：记录页订阅它，新捕获落盘后实时插入列表（不必切 tab 刷新） */
    private val _records = kotlinx.coroutines.flow.MutableStateFlow<List<RadarCaptureRecord>>(emptyList())
    val records: kotlinx.coroutines.flow.StateFlow<List<RadarCaptureRecord>> = _records

    private fun file(context: Context, name: String) = File(context.applicationContext.filesDir, name)

    private fun <T> readList(context: Context, name: String, type: Class<Array<T>>): List<T> {
        val reader = try {
            Files.newBufferedReader(file(context, name).toPath(), Charsets.UTF_8)
        } catch (_: NoSuchFileException) {
            return emptyList()
        }
        return reader.use { gson.fromJson(it, type)?.asList().orEmpty() }
    }

    private fun writeList(context: Context, name: String, items: List<*>) {
        val pending = file(context, "$name.tmp")
        try {
            pending.outputStream().use { stream ->
                val writer = stream.bufferedWriter(Charsets.UTF_8)
                gson.toJson(items, writer)
                writer.flush()
                stream.fd.sync()
            }
            Files.move(
                pending.toPath(), file(context, name).toPath(),
                StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING,
            )
        } finally {
            pending.delete()
        }
    }

    private fun readRecords(context: Context): List<RadarCaptureRecord> =
        readList(context, FILE, Array<RadarCaptureRecord>::class.java).also { _records.value = it }

    private fun writeRecords(context: Context, updated: List<RadarCaptureRecord>) {
        writeList(context, FILE, updated)
        _records.value = updated
    }

    fun load(context: Context): List<RadarCaptureRecord> = synchronized(lock) {
        runCatching { readRecords(context) }.getOrElse { _records.value }
    }

    private inline fun updateRecords(
        context: Context,
        transform: (List<RadarCaptureRecord>) -> List<RadarCaptureRecord>,
    ): List<RadarCaptureRecord> = synchronized(lock) {
        runCatching {
            val current = readRecords(context)
            val updated = transform(current)
            if (updated != current) writeRecords(context, updated)
            updated
        }.getOrElse { _records.value }
    }

    /** 手动备份保留本地记录和顺序，只追加文件中首次出现的新记录。 */
    fun importBackup(context: Context, incoming: List<RadarCaptureRecord>): Int = synchronized(lock) {
        if (incoming.isEmpty()) return@synchronized 0
        runCatching {
            val current = readRecords(context)
            val seen = current.mapTo(HashSet()) { it.recordKey() }
            val additions = incoming.filter { seen.add(it.recordKey()) }
            if (additions.isNotEmpty()) writeRecords(context, current + additions)
            additions.size
        }.getOrDefault(0)
    }

    /** 清空全部记录与删除墓碑（退出账号换登录时防止雷达记录页数据叠加） */
    fun clearAll(context: Context) = synchronized(lock) {
        accountGeneration++
        for (name in listOf(FILE, TOMBSTONE_FILE)) {
            file(context, name).delete()
            file(context, "$name.tmp").delete()
        }
        _records.value = emptyList()
    }

    // ── 删除墓碑：本机/远端删过的记录 key + 删除时刻，防止同步时被远端旧数据回填 ──

    private fun readTombstones(context: Context) =
        readList(context, TOMBSTONE_FILE, Array<RadarCaptureDeleteTombstone>::class.java)

    private fun latestDeletionTimes(stones: List<RadarCaptureDeleteTombstone>): MutableMap<String, Long> {
        val latest = mutableMapOf<String, Long>()
        for (stone in stones) latest.merge(stone.key, stone.deletedAt) { a, b -> maxOf(a, b) }
        return latest
    }

    private fun writeTombstonesIfChanged(
        context: Context,
        before: List<RadarCaptureDeleteTombstone>,
        latest: Map<String, Long>,
    ) {
        val merged = latest.map { (key, time) -> RadarCaptureDeleteTombstone(key, time) }
        if (merged != before) writeList(context, TOMBSTONE_FILE, merged)
    }

    /** 导出墓碑供同步分区携带 */
    fun exportTombstones(context: Context): List<RadarCaptureDeleteTombstone> = synchronized(lock) {
        runCatching { readTombstones(context) }.getOrDefault(emptyList())
    }

    /** 删除选中的记录（按 [recordKey] 精确删除），同时写入墓碑防同步回填，返回更新后的列表 */
    fun deleteRecords(context: Context, keys: Set<String>): List<RadarCaptureRecord> =
        updateRecords(context) { current ->
            val stones = readTombstones(context)
            val latest = latestDeletionTimes(stones)
            val now = System.currentTimeMillis()
            val remaining = current.filterNot { record ->
                val key = record.recordKey()
                if (key !in keys) return@filterNot false
                // 对方设备的捕获时间可能快于本机；下一次同步仍须能识别本次删除。
                latest[key] = maxOf(now, record.capturedAt, latest[key] ?: Long.MIN_VALUE)
                true
            }
            for (key in keys) latest.putIfAbsent(key, now)
            writeTombstonesIfChanged(context, stones, latest)
            remaining
        }

    /**
     * 云同步/局域网同步合并：按 [recordKey]（uid@capturedAt）并集去重，
     * 删除时间达到或超过捕获时间时移除该记录。有新增记录时按捕获时间倒序保存。
     */
    fun mergeFromSync(
        context: Context,
        remote: List<RadarCaptureRecord>,
        remoteTombstones: List<RadarCaptureDeleteTombstone> = emptyList()
    ): List<RadarCaptureRecord> = updateRecords(context) { local ->
        val localStones = readTombstones(context)
        val tombstoneByKey = latestDeletionTimes(localStones + remoteTombstones)
        writeTombstonesIfChanged(context, localStones, tombstoneByKey)
        val seen = HashSet<String>()
        fun keep(rec: RadarCaptureRecord): Boolean {
            val key = rec.recordKey()
            val deletedAt = tombstoneByKey[key]
            return (deletedAt == null || deletedAt < rec.capturedAt) && seen.add(key)
        }
        val retained = local.filter(::keep)
        val additions = remote.filter(::keep)
        if (additions.isEmpty()) retained else (retained + additions).sortedByDescending { it.capturedAt }
    }

    /**
     * 记录一次捕获：**每条独立插入**（同一 uid 再次捕获也另起一条），不设上限。
     * 返回写入后的完整列表（按捕获时间倒序）。
     */
    suspend fun record(
        context: Context,
        uid: String,
        city: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
    ): List<RadarCaptureRecord> =
        withContext(Dispatchers.IO) {
            updateRecords(context) { current ->
                val entry = RadarCaptureRecord(
                    uid = uid,
                    capturedAt = System.currentTimeMillis(),
                    city = city?.takeIf { it.isNotBlank() },
                    latitude = latitude,
                    longitude = longitude,
                )
                (listOf(entry) + current).sortedByDescending { it.capturedAt }
            }
        }

    /**
     * 地址是否「粗略」：空，或只有省/市这类行政区划、没有街道/POI 细节。
     * 2026-11-06 那版 resolveCityIfBlank 只取 Address.locality，写出过「广州市」这种市级地址；
     * 10-24 之前是「广东省广州市荔湾区…」的完整地址——这两类都要重新反编码升级。
     */
    fun isRoughAddress(address: String?): Boolean {
        if (address.isNullOrBlank()) return true
        val text = address.trim()
        if (text.length > 8) return false
        return DETAIL_HINTS.none { text.contains(it) }
    }

    private val DETAIL_HINTS = listOf(
        "区", "县", "镇", "乡", "村", "街", "路", "巷", "号", "道", "弄", "栋", "楼",
        "厦", "广场", "中心", "园", "苑", "湾", "城", "店", "校", "医院", "机场",
        "站", "桥", "社区", "花园", "公寓"
    )

    /**
     * Geocoder 反编码为街道级完整地址，恢复 10-24 之前 extractCityName 的口径：
     * 优先 getAddressLine(0) 去掉国家名前缀；拿不到时按 省+市+区+街道+门牌/POI 拼接，
     * 最后才兜底 locality。须在 IO 线程调用，失败返回 null。
     */
    @Suppress("DEPRECATION")
    fun resolveDetailedAddress(context: Context, latitude: Double, longitude: Double): String? =
        runCatching {
            if (!Geocoder.isPresent()) return@runCatching null
            val addr = Geocoder(context, Locale.getDefault())
                .getFromLocation(latitude, longitude, 1)
                ?.firstOrNull() ?: return@runCatching null
            extractDetailedAddress(addr)
        }.getOrNull()

    private fun extractDetailedAddress(addr: Address): String? {
        val line0 = runCatching { addr.getAddressLine(0) }.getOrNull()?.trim().orEmpty()
        val country = addr.countryName?.takeIf { it.isNotBlank() }
        val line = (country?.let { line0.removePrefix(it) } ?: line0).trim()
        return line.takeIf { it.isNotBlank() }
            ?: listOfNotNull(
                addr.adminArea?.takeIf { it.isNotBlank() },
                addr.locality?.takeIf { it.isNotBlank() },
                addr.subLocality?.takeIf { it.isNotBlank() },
                addr.thoroughfare?.takeIf { it.isNotBlank() },
                addr.featureName?.takeIf { it.isNotBlank() },
            ).joinToString("").takeIf { it.isNotBlank() }
            ?: listOfNotNull(addr.locality, addr.subAdminArea, addr.adminArea)
                .firstOrNull { !it.isNullOrBlank() }
    }

    /**
     * 补录历史记录：只到市级的地址（11-06 白天那批）用落盘坐标重新反编码成街道级完整地址。
     * 成功后落盘，下次不再命中；反编码失败或仍只有市级则保持原值，不影响显示。
     * 内部走 IO，须在协程中调用。
     */
    internal suspend fun upgradeRoughAddresses(
        context: Context,
        maxCount: Int = 20,
        resolveAddress: suspend (Double, Double) -> String? = { lat, lon ->
            resolveDetailedAddress(context, lat, lon)
        },
    ): List<RadarCaptureRecord> = withContext(Dispatchers.IO) {
        val (generation, initial) = synchronized(lock) { accountGeneration to load(context) }
        val targets = initial.asSequence().filter {
            isRoughAddress(it.city) && it.latitude != null && it.longitude != null
        }.take(maxCount)
        val resolved = mutableMapOf<String, Pair<RadarCaptureRecord, String>>()
        targets.forEach { target ->
            val detailed = resolveAddress(target.latitude!!, target.longitude!!)
            if (!detailed.isNullOrBlank() && !isRoughAddress(detailed)) {
                resolved[target.recordKey()] = target to detailed
            }
        }
        if (resolved.isEmpty()) return@withContext _records.value
        updateRecords(context) { current ->
            if (generation != accountGeneration) return@updateRecords current
            current.map { record ->
                val (target, address) = resolved[record.recordKey()] ?: return@map record
                if (record.latitude == target.latitude && record.longitude == target.longitude && isRoughAddress(record.city)) {
                    record.copy(city = address)
                } else record
            }
        }
    }
}
