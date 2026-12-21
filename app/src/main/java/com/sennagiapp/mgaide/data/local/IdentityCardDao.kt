package com.sennagiapp.mgaide.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface IdentityCardDao {

    @Query("SELECT * FROM exchanged_cards ORDER BY exchange_date DESC")
    suspend fun getAll(): List<IdentityCardEntity>

    @Query("SELECT * FROM exchanged_cards ORDER BY exchange_date DESC")
    fun observeAll(): Flow<List<IdentityCardEntity>>

    @Query("SELECT * FROM exchanged_cards WHERE card_id = :cardId AND exchange_date = :exchangeDate LIMIT 1")
    suspend fun findByCardIdAndDate(cardId: String, exchangeDate: Long): IdentityCardEntity?

    @Query("""
        UPDATE exchanged_cards SET exchange_city = :city,
            exchange_latitude = CASE WHEN :keepCoordinates THEN exchange_latitude ELSE :latitude END,
            exchange_longitude = CASE WHEN :keepCoordinates THEN exchange_longitude ELSE :longitude END,
            updated_at = :updatedAt
        WHERE card_id = :cardId AND exchange_date = :exchangeDate AND exchange_city = :pendingCity
    """)
    suspend fun completePendingLocation(
        cardId: String, exchangeDate: Long, pendingCity: String, city: String,
        latitude: Double?, longitude: Double?, keepCoordinates: Boolean, updatedAt: Long,
    ): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: IdentityCardEntity): Long

    @Update
    suspend fun update(entity: IdentityCardEntity)

    @Query("DELETE FROM exchanged_cards WHERE card_id = :cardId AND exchange_date = :exchangeDate")
    suspend fun deleteByCardIdAndDate(cardId: String, exchangeDate: Long)

    @Query("DELETE FROM exchanged_cards WHERE card_id = :cardId")
    suspend fun deleteByCardId(cardId: String)

    @Query("DELETE FROM exchanged_cards")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<IdentityCardEntity>)

    @Transaction
    suspend fun replaceAll(entities: List<IdentityCardEntity>) {
        deleteAll()
        insertAll(entities)
    }

    @Query("SELECT MAX(updated_at) FROM exchanged_cards")
    suspend fun getLastUpdatedAt(): Long?

    @Query("SELECT COUNT(*) FROM exchanged_cards")
    suspend fun count(): Int

    // 搜索交换记录 - 支持多字段模糊查询
    @Query("""
        SELECT * FROM exchanged_cards 
        WHERE card_id LIKE '%' || :query || '%' 
           OR name LIKE '%' || :query || '%' 
           OR signature LIKE '%' || :query || '%'
           OR message LIKE '%' || :query || '%'
           OR residence LIKE '%' || :query || '%'
           OR exchange_city LIKE '%' || :query || '%'
        ORDER BY exchange_date DESC
    """)
    suspend fun searchCards(query: String): List<IdentityCardEntity>
}
