package com.calreca.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        HarvestYearEntity::class,
        HarvestDayEntity::class,
        BagEntryEntity::class,
        AppPreferencesEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class CalrecaDatabase : RoomDatabase() {
    abstract fun calrecaDao(): CalrecaDao

    companion object {
        @Volatile
        private var INSTANCE: CalrecaDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE harvest_years ADD COLUMN halfFullSeparatorKg REAL NOT NULL DEFAULT 50.0")
                db.execSQL("ALTER TABLE harvest_years ADD COLUMN maxFullBagWeightKg REAL NOT NULL DEFAULT 100.0")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_preferences ADD COLUMN useExpressiveNav INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): CalrecaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CalrecaDatabase::class.java,
                    "calreca.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
