package com.sennagiapp.mgaide.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface WebCardDao {

    @Query("SELECT * FROM web_cards")
    suspend fun getAll(): List<WebCardEntity>

    @Query("SELECT * FROM web_cards WHERE card_id = :cardId LIMIT 1")
    suspend fun getByCardId(cardId: String): WebCardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WebCardEntity)

    @Query("DELETE FROM web_cards WHERE card_id = :cardId")
    suspend fun deleteByCardId(cardId: String)

    @Query("DELETE FROM web_cards")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<WebCardEntity>)

    @Query("SELECT MAX(updated_at) FROM web_cards")
    suspend fun getLastUpdatedAt(): Long?

    @Query("SELECT COUNT(*) FROM web_cards")
    suspend fun count(): Int
}
