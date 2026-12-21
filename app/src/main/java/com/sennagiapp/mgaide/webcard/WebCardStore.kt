package com.sennagiapp.mgaide.webcard

import android.content.Context
import com.sennagiapp.mgaide.data.local.AppDatabase
import com.sennagiapp.mgaide.data.local.WebCardEntity
import com.sennagiapp.mgaide.data.model.parseWebCardManifestOrNull
import com.sennagiapp.mgaide.data.model.parseWebCardManifestWithRawByIdOrNull
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import com.sennagiapp.mgaide.data.local.AppJson

object WebCardStore {
    private const val PrefsName = "web_card_store"
    private const val KeyUpdatedAt = "web_cards_updated_at"

    data class SyncedStyle(
        val style: Int,
        val id: String? = null,
        val manifestUrl: String? = null,
        val manifestJson: String? = null
    )

    private fun normalizeCardId(raw: String?): String? {
        val v = raw?.trim().orEmpty()
        return v.ifBlank { null }
    }

    private fun dao(context: Context) = AppDatabase.getInstance(context).webCardDao()

    suspend fun updatedAtOrZeroSuspend(context: Context): Long = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        val prefsTime = prefs.getLong(KeyUpdatedAt, 0L)
        val dbTime = dao(context).getLastUpdatedAt() ?: 0L
        maxOf(prefsTime, dbTime)
    }

    suspend fun ensureUpdatedAtIfMissingSuspend(
        context: Context,
        now: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        if (updatedAtOrZeroSuspend(context) > 0L) return@withContext
        if (getUnlockedCardIdsSuspend(context).isEmpty()) return@withContext
        context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
            .edit()
            .putLong(KeyUpdatedAt, now)
            .apply()
    }

    suspend fun getUnlockedCardIdsSuspend(context: Context): Set<String> = withContext(Dispatchers.IO) {
        migrateFromPrefsIfNeeded(context)
        dao(context).getAll().mapNotNull { normalizeCardId(it.cardId) }.toSet()
    }

    suspend fun unlockCardSuspend(context: Context, id: String) = withContext(Dispatchers.IO) {
        val key = normalizeCardId(id) ?: return@withContext
        migrateFromPrefsIfNeeded(context)
        val existing = dao(context).getByCardId(key)
        if (existing != null) return@withContext
        val now = System.currentTimeMillis()
        dao(context).upsert(WebCardEntity(cardId = key, style = 3, updatedAt = now))
        updateTimestamp(context, now)
    }

    suspend fun deleteCardSuspend(context: Context, id: String) = withContext(Dispatchers.IO) {
        val key = normalizeCardId(id) ?: return@withContext
        migrateFromPrefsIfNeeded(context)
        dao(context).deleteByCardId(key)
        updateTimestamp(context)
    }

    suspend fun exportSyncedStylesSuspend(context: Context): List<SyncedStyle> = withContext(Dispatchers.IO) {
        migrateFromPrefsIfNeeded(context)
        val gson = AppJson.gson
        dao(context).getAll().mapNotNull { entity ->
            val manifestJson = entity.manifestJson
            if (manifestJson.isNullOrBlank()) {
                SyncedStyle(style = entity.style, id = entity.cardId, manifestUrl = entity.manifestUrl, manifestJson = null)
            } else {
                val manifest = parseWebCardManifestOrNull(manifestJson, gson)
                SyncedStyle(
                    style = entity.style,
                    id = manifest?.id?.trim().takeIf { !it.isNullOrBlank() } ?: entity.cardId,
                    manifestUrl = entity.manifestUrl,
                    manifestJson = manifestJson
                )
            }
        }
    }

    suspend fun applySyncedStylesSuspend(
        context: Context,
        styles: List<SyncedStyle>,
        updatedAt: Long
    ) = withContext(Dispatchers.IO) {
        val gson = AppJson.gson

        fun uniqueKey(e: SyncedStyle): String {
            return if (e.style == 3 && !e.id.isNullOrBlank()) "id:${e.id}" else "style:${e.style}"
        }

        val cleaned = styles
            .filter { it.style > 0 && it.style != 4 }
            .distinctBy { uniqueKey(it) }
        if (cleaned.isEmpty()) return@withContext

        val entities = cleaned.mapNotNull { entry ->
            val cardId = entry.id?.takeIf { !it.isNullOrBlank() }
                ?: run {
                    val json = entry.manifestJson
                    if (!json.isNullOrBlank()) {
                        val manifest = parseWebCardManifestOrNull(json, gson, style = entry.style)
                        manifest?.id?.trim().takeIf { !it.isNullOrBlank() }
                    } else null
                }
                ?: return@mapNotNull null

            WebCardEntity(
                cardId = cardId,
                style = entry.style,
                manifestUrl = entry.manifestUrl,
                manifestJson = entry.manifestJson,
                updatedAt = updatedAt
            )
        }

        dao(context).upsertAll(entities)
        updateTimestamp(context, updatedAt)
    }

    suspend fun getStoredManifestUrlSuspend(context: Context, style: Int): String? = withContext(Dispatchers.IO) {
        migrateFromPrefsIfNeeded(context)
        val entity = dao(context).getAll().firstOrNull { it.style == style }
        entity?.manifestUrl?.trim()?.takeIf { it.isNotBlank() }
    }

    suspend fun getStoredManifestUrlByIdSuspend(context: Context, id: String): String? = withContext(Dispatchers.IO) {
        val key = normalizeCardId(id) ?: return@withContext null
        dao(context).getByCardId(key)?.manifestUrl?.trim()?.takeIf { it.isNotBlank() }
    }

    suspend fun setManifestUrlSuspend(context: Context, style: Int, url: String) = withContext(Dispatchers.IO) {
        val trimmed = url.trim()
        if (trimmed.isBlank()) return@withContext
        val now = System.currentTimeMillis()
        val entities = dao(context).getAll().filter { it.style == style }
        if (entities.isNotEmpty()) {
            entities.forEach { entity ->
                dao(context).upsert(entity.copy(manifestUrl = trimmed, updatedAt = now))
            }
        }
        updateTimestamp(context, now)
    }

    suspend fun setManifestUrlByIdSuspend(context: Context, id: String, url: String) = withContext(Dispatchers.IO) {
        val cardId = normalizeCardId(id) ?: return@withContext
        val trimmed = url.trim()
        if (trimmed.isBlank()) return@withContext
        val now = System.currentTimeMillis()
        val existing = dao(context).getByCardId(cardId)
        if (existing != null) {
            dao(context).upsert(existing.copy(manifestUrl = trimmed, updatedAt = now))
        }
        updateTimestamp(context, now)
    }

    suspend fun getStoredManifestJsonByStyleSuspend(context: Context, style: Int): String? = withContext(Dispatchers.IO) {
        migrateFromPrefsIfNeeded(context)
        val entity = dao(context).getAll().firstOrNull { it.style == style } ?: return@withContext null
        val raw = entity.manifestJson?.trim()?.takeIf { it.isNotBlank() } ?: return@withContext null
        val cardId = entity.cardId
        val gson = AppJson.gson
        val picked = parseWebCardManifestWithRawByIdOrNull(raw, gson, cardId)
        val normalized = picked?.second?.trim()
        if (!normalized.isNullOrBlank() && normalized != raw) {
            setManifestJsonByIdSuspend(context, cardId, normalized)
            normalized
        } else {
            val manifest = parseWebCardManifestOrNull(raw, gson)
            val manifestId = manifest?.id?.trim().orEmpty()
            if (manifest != null && manifestId.isNotBlank() && manifestId != cardId) {
                dao(context).deleteByCardId(cardId)
                null
            } else {
                raw
            }
        }
    }

    suspend fun getStoredManifestJsonByIdSuspend(context: Context, id: String): String? = withContext(Dispatchers.IO) {
        val cardId = normalizeCardId(id) ?: return@withContext null
        val entity = dao(context).getByCardId(cardId) ?: return@withContext null
        val raw = entity.manifestJson?.trim()?.takeIf { it.isNotBlank() } ?: return@withContext null
        val gson = AppJson.gson
        val picked = parseWebCardManifestWithRawByIdOrNull(raw, gson, cardId)
        val normalized = picked?.second?.trim()
        if (!normalized.isNullOrBlank() && normalized != raw) {
            setManifestJsonByIdSuspend(context, cardId, normalized)
            normalized
        } else {
            val manifest = parseWebCardManifestOrNull(raw, gson)
            val manifestId = manifest?.id?.trim().orEmpty()
            if (manifest != null && manifestId.isNotBlank() && manifestId != cardId) {
                dao(context).deleteByCardId(cardId)
                null
            } else {
                raw
            }
        }
    }

    suspend fun setManifestJsonByStyleSuspend(context: Context, style: Int, rawJson: String) = withContext(Dispatchers.IO) {
        val trimmed = rawJson.trim()
        if (trimmed.isBlank()) return@withContext
        val now = System.currentTimeMillis()
        val entities = dao(context).getAll().filter { it.style == style }
        entities.forEach { entity ->
            dao(context).upsert(entity.copy(manifestJson = trimmed, updatedAt = now))
        }
        updateTimestamp(context, now)
    }

    suspend fun setManifestJsonByIdSuspend(context: Context, id: String, rawJson: String) = withContext(Dispatchers.IO) {
        val cardId = normalizeCardId(id) ?: return@withContext
        val trimmed = rawJson.trim()
        if (trimmed.isBlank()) return@withContext
        val now = System.currentTimeMillis()
        val existing = dao(context).getByCardId(cardId) ?: return@withContext
        // ⚠️ 未知 id 一律**不落库**：setManifestJson* 只负责给"已解锁/已存在"的记录写缓存，
        //    不再隐式创建 WebCardEntity —— 否则渲染别人交换来的特殊卡面（带 webCardId）时会
        //    自动生成一条解锁记录，卡面更替里就凭空多出别人的卡面（用户实测 bug）。
        //    解锁只能由 unlockCardSuspend / applySyncedStylesSuspend 显式新增。
        dao(context).upsert(existing.copy(manifestJson = trimmed, updatedAt = now))
        updateTimestamp(context, now)
    }

    suspend fun getUnlockedStylesSuspend(context: Context): Set<Int> = withContext(Dispatchers.IO) {
        migrateFromPrefsIfNeeded(context)
        dao(context).getAll().map { it.style }.filter { it != 4 }.toSet()
    }

    suspend fun unlockStylesSuspend(context: Context, styles: Set<Int>) = withContext(Dispatchers.IO) {
        if (styles.isEmpty()) return@withContext
        migrateFromPrefsIfNeeded(context)
        val now = System.currentTimeMillis()
        for (s in styles) {
            if (s == 4) continue
            val existing = dao(context).getAll().firstOrNull { it.style == s }
            if (existing == null) {
                dao(context).upsert(WebCardEntity(cardId = s.toString(), style = s, updatedAt = now))
            }
        }
        updateTimestamp(context, now)
    }

    suspend fun deleteStylesSuspend(context: Context, styles: Set<Int>) = withContext(Dispatchers.IO) {
        if (styles.isEmpty()) return@withContext
        val now = System.currentTimeMillis()
        for (s in styles) {
            if (s == 4) continue
            val entities = dao(context).getAll().filter { it.style == s }
            entities.forEach { dao(context).deleteByCardId(it.cardId) }
        }
        updateTimestamp(context, now)
    }

    private fun updateTimestamp(context: Context, timestamp: Long = System.currentTimeMillis()) {
        val prefs = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        val localUpdatedAt = prefs.getLong(KeyUpdatedAt, 0L)
        prefs.edit().putLong(KeyUpdatedAt, maxOf(localUpdatedAt, timestamp)).apply()
    }

    @Volatile
    private var migrated = false
    private val migrationMutex = Mutex()

    private suspend fun migrateFromPrefsIfNeeded(context: Context) {
        if (migrated) return
        migrationMutex.withLock {
            if (migrated) return
            migrateFromPrefsInternal(context)
            migrated = true
        }
    }

    private suspend fun migrateFromPrefsInternal(context: Context) {
        val prefs = context.getSharedPreferences(PrefsName, Context.MODE_PRIVATE)
        val migrationDone = prefs.getBoolean("room_migration_done", false)
        if (migrationDone) return

        if (dao(context).count() > 0) {
            prefs.edit().putBoolean("room_migration_done", true).apply()
            return
        }

        val cardIds = prefs.getStringSet("unlocked_card_ids", emptySet()).orEmpty()
            .mapNotNull { normalizeCardId(it) }
            .toSet()

        if (cardIds.isEmpty()) {
            val legacyStyles = prefs.getStringSet("unlocked_styles", emptySet()).orEmpty()
                .mapNotNull { it.toIntOrNull() }
                .filter { it != 4 }
                .toSet()
            if (legacyStyles.isEmpty()) {
                prefs.edit().putBoolean("room_migration_done", true).apply()
                return
            }
            val now = System.currentTimeMillis()
            val entities = legacyStyles.map { style ->
                val url = prefs.getString("manifest_url_$style", null)?.trim()?.takeIf { it.isNotBlank() }
                val json = prefs.getString("manifest_json_$style", null)?.trim()?.takeIf { it.isNotBlank() }
                WebCardEntity(cardId = style.toString(), style = style, manifestUrl = url, manifestJson = json, updatedAt = now)
            }
            dao(context).upsertAll(entities)
        } else {
            val now = System.currentTimeMillis()
            val entities = cardIds.map { cardId ->
                val url = prefs.getString("manifest_url_$cardId", null)?.trim()?.takeIf { it.isNotBlank() }
                val json = prefs.getString("manifest_json_$cardId", null)?.trim()?.takeIf { it.isNotBlank() }
                val style = try {
                    val gson = AppJson.gson
                    if (!json.isNullOrBlank()) {
                        parseWebCardManifestOrNull(json, gson)?.style ?: 3
                    } else 3
                } catch (_: Exception) { 3 }
                WebCardEntity(cardId = cardId, style = style, manifestUrl = url, manifestJson = json, updatedAt = now)
            }
            dao(context).upsertAll(entities)
        }

        prefs.edit().putBoolean("room_migration_done", true).apply()
    }
}
