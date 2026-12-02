package com.saku.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PocketEntity::class, TransactionEntity::class, AssetEntity::class],
    version = 5,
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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE pockets ADD COLUMN fundingSourcesJson TEXT NOT NULL DEFAULT '[]'"
                )
                db.execSQL(
                    "ALTER TABLE transactions ADD COLUMN isDirectAssetExpense INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE transactions ADD COLUMN assetDeductionsJson TEXT NOT NULL DEFAULT '[]'"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE assets ADD COLUMN iconKey TEXT NOT NULL DEFAULT 'bank'"
                )
                db.execSQL(
                    "ALTER TABLE assets ADD COLUMN customIconPath TEXT"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE pockets ADD COLUMN categoryId TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE pockets ADD COLUMN categoryLabel TEXT NOT NULL DEFAULT ''"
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
