package com.calreca.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        HarvestYearEntity::class,
        HarvestDayEntity::class,
        BagEntryEntity::class,
        AppPreferencesEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class CalrecaDatabase : RoomDatabase() {
    abstract fun calrecaDao(): CalrecaDao

    companion object {
        @Volatile
        private var INSTANCE: CalrecaDatabase? = null

        fun getInstance(context: Context): CalrecaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CalrecaDatabase::class.java,
                    "calreca.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
