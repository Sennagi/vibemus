package com.sennagiapp.mgaide.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "web_cards",
    indices = [
        Index(value = ["card_id"], unique = true)
    ]
)
data class WebCardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "card_id")
    val cardId: String,

    val style: Int,

    @ColumnInfo(name = "manifest_url")
    val manifestUrl: String? = null,

    @ColumnInfo(name = "manifest_json")
    val manifestJson: String? = null,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)
