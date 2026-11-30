package com.saku.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PocketEntity::class, TransactionEntity::class, AssetEntity::class],
    version = 2,
    exportSchema = false
)
abstract class SakuDatabase : RoomDatabase() {
    abstract fun sakuDao(): SakuDao

    companion object {
        @Volatile
        private var INSTANCE: SakuDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE assets ADD COLUMN includeInBalance INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "UPDATE assets SET includeInBalance = CASE WHEN assetClass IN ('CASH', 'CASH_RESERVE') THEN 1 ELSE 0 END"
                )
            }
        }

        fun getInstance(context: Context): SakuDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SakuDatabase::class.java,
                    "saku_database.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
