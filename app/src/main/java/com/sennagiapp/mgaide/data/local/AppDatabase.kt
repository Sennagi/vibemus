package com.sennagiapp.mgaide.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [IdentityCardEntity::class, WebCardEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun identityCardDao(): IdentityCardDao
    abstract fun webCardDao(): WebCardDao

    companion object {
        private const val DB_NAME = "mgaide_database"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 创建新表（不含 contact / contact_type 列）
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS exchanged_cards_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        card_id TEXT NOT NULL,
                        name TEXT NOT NULL,
                        avatar TEXT NOT NULL,
                        signature TEXT NOT NULL,
                        exchange_date INTEGER NOT NULL,
                        card_style INTEGER,
                        background_gradient TEXT,
                        background_image_url TEXT,
                        message TEXT,
                        residence TEXT,
                        exchange_city TEXT,
                        exchange_latitude REAL,
                        exchange_longitude REAL,
                        web_card_id TEXT,
                        updated_at INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                // 迁移旧数据
                db.execSQL(
                    """
                    INSERT INTO exchanged_cards_new (
                        id, card_id, name, avatar, signature, exchange_date,
                        card_style, background_gradient, background_image_url,
                        message, residence, exchange_city, exchange_latitude, exchange_longitude,
                        web_card_id, updated_at
                    )
                    SELECT
                        id, card_id, name, avatar, signature, exchange_date,
                        card_style, background_gradient, background_image_url,
                        message, residence, exchange_city, exchange_latitude, exchange_longitude,
                        web_card_id, updated_at
                    FROM exchanged_cards
                    """.trimIndent()
                )

                // 删除旧表，新表改名
                db.execSQL("DROP TABLE exchanged_cards")
                db.execSQL("ALTER TABLE exchanged_cards_new RENAME TO exchanged_cards")

                // 重建唯一索引
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS index_exchanged_cards_card_id_exchange_date
                    ON exchanged_cards(card_id, exchange_date)
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // 交换记录新增「当时我给对方看的名片」快照（JSON），见 IdentityCard.myCardJson
                db.execSQL("ALTER TABLE exchanged_cards ADD COLUMN my_card_json TEXT")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
