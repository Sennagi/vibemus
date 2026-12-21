package com.sennagiapp.mgaide.data.repository

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.sennagiapp.mgaide.data.local.AppDatabase
import com.sennagiapp.mgaide.data.local.IdentityCardEntity
import com.sennagiapp.mgaide.data.local.sanitizeExchangedCardMessage
import com.sennagiapp.mgaide.data.local.toEntity
import com.sennagiapp.mgaide.data.local.toModel
import com.sennagiapp.mgaide.data.model.IdentityCard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import com.sennagiapp.mgaide.data.local.AppJson

class IdentityCardRepository(private val context: Context) {
    private val dao by lazy { AppDatabase.getInstance(context).identityCardDao() }
    private val mutex = Mutex()

    suspend fun getExchangedCards(): List<IdentityCard> = withContext(Dispatchers.IO) {
        mutex.withLock {
            dao.getAll().map { it.toModel() }
        }
    }

    fun observeExchangedCards(): Flow<List<IdentityCard>> =
        dao.observeAll().map { entities -> entities.map { it.toModel() } }

    suspend fun saveCard(card: IdentityCard): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                // 如果 card 有 dbId，直接更新
                if (card.dbId > 0) {
                    dao.update(card.toEntity())
                    return@withLock true
                }

                val existing = dao.findByCardIdAndDate(card.id, card.exchangeDate)
                if (existing != null) {
                    dao.update(card.toEntity().copy(id = existing.id))
                } else {
                    dao.insert(card.toEntity())
                }
                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }
    }

    suspend fun findByCardIdAndDate(cardId: String, exchangeDate: Long): IdentityCard? = withContext(Dispatchers.IO) {
        mutex.withLock {
            dao.findByCardIdAndDate(cardId, exchangeDate)?.toModel()
        }
    }

    /** Update only this exchange if its location is still pending when the location callback arrives. */
    internal suspend fun completePendingLocation(
        cardId: String, exchangeDate: Long, pendingCity: String, city: String,
        latitude: Double?, longitude: Double?, keepCoordinates: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                dao.completePendingLocation(
                    cardId, exchangeDate, pendingCity, city, latitude, longitude, keepCoordinates, System.currentTimeMillis(),
                ) > 0
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }
    }

    suspend fun deleteCard(cardId: String): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                dao.deleteByCardId(cardId)
                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }
    }

    suspend fun deleteCard(cardId: String, exchangeDate: Long): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                dao.deleteByCardIdAndDate(cardId, exchangeDate)
                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }
    }

    suspend fun saveAll(cards: List<IdentityCard>): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                val normalized = cards
                    .asSequence()
                    .filter { it.id.isNotBlank() }
                    .distinctBy { "${it.id}|${it.exchangeDate}" }
                    .sortedByDescending { it.exchangeDate }
                    .map { it.toEntity() }
                    .toList()
                dao.replaceAll(normalized)
                true
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }
    }

    suspend fun getLastUpdatedAt(): Long = withContext(Dispatchers.IO) {
        dao.getLastUpdatedAt() ?: 0L
    }

    // 搜索交换记录 - 数据库查询实现
    suspend fun searchCards(query: String): List<IdentityCard> = withContext(Dispatchers.IO) {
        mutex.withLock {
            dao.searchCards(query).map { it.toModel() }
        }
    }

    suspend fun migrateFromJsonFile() = withContext(Dispatchers.IO) {
        mutex.withLock {
            val file = File(context.filesDir, LEGACY_FILE_NAME)
            if (!file.exists()) return@withContext

            if (dao.count() > 0) {
                file.delete()
                return@withContext
            }

            try {
                val json = file.readText()
                val type = object : TypeToken<List<IdentityCard>>() {}.type
                val cards: List<IdentityCard> = AppJson.gson.fromJson(json, type) ?: emptyList()
                if (cards.isNotEmpty()) {
                    val entities = cards.map { it.toEntity() }
                    dao.insertAll(entities)
                }
                file.delete()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * 一次性清洗存量记录的留言字段（含 signature）。
     *
     * 历史遗留的占位文案（「这只毛怪很懒…」/ PC 旧版的「来自毛怪助手的交换」）此前被当作
     * 真实留言写进了库；读取路径（toModel）虽已清洗，但**磁盘上仍是脏值** ——
     * 一旦 message 为空就会从 signature 漏出来，且会随同步继续传播。
     * 这里把清洗结果回写一次：幂等（没有脏值时不产生写入）。
     */
    suspend fun sanitizeStoredMessages() = withContext(Dispatchers.IO) {
        mutex.withLock {
            try {
                val all = dao.getAll()
                var changed = 0
                for (entity in all) {
                    val cleanSignature = sanitizeExchangedCardMessage(entity.signature).orEmpty()
                    val cleanMessage = sanitizeExchangedCardMessage(entity.message)
                    if (cleanSignature != entity.signature || cleanMessage != entity.message) {
                        dao.update(entity.copy(signature = cleanSignature, message = cleanMessage))
                        changed++
                    }
                }
                if (changed > 0) {
                    android.util.Log.i("MGAideCard", "交换记录留言清洗：$changed 条已归一（占位文案 → 未留言）")
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    companion object {
        private const val LEGACY_FILE_NAME = "exchanged_cards.json"
    }
}
