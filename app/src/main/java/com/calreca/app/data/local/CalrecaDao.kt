package com.calreca.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction

@Dao
interface CalrecaDao {

    @Query("SELECT * FROM harvest_years ORDER BY year DESC, updatedAt DESC")
    suspend fun getAllYears(): List<HarvestYearEntity>

    @Query("SELECT * FROM harvest_days WHERE yearId = :yearId ORDER BY sortOrder ASC")
    suspend fun getDaysForYear(yearId: String): List<HarvestDayEntity>

    @Query("SELECT * FROM bag_entries WHERE yearId = :yearId ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getBagsForYear(yearId: String): List<BagEntryEntity>

    @Query("SELECT * FROM app_preferences WHERE id = 1 LIMIT 1")
    suspend fun getPreferences(): AppPreferencesEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertYears(years: List<HarvestYearEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDays(days: List<HarvestDayEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBags(bags: List<BagEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreferences(prefs: AppPreferencesEntity)

    @Query("DELETE FROM harvest_years")
    suspend fun clearYears()

    @Query("DELETE FROM harvest_days")
    suspend fun clearDays()

    @Query("DELETE FROM bag_entries")
    suspend fun clearBags()

    @Transaction
    suspend fun replaceEntireStore(
        years: List<HarvestYearEntity>,
        days: List<HarvestDayEntity>,
        bags: List<BagEntryEntity>,
        prefs: AppPreferencesEntity
    ) {
        clearBags()
        clearDays()
        clearYears()
        if (years.isNotEmpty()) insertYears(years)
        if (days.isNotEmpty()) insertDays(days)
        if (bags.isNotEmpty()) insertBags(bags)
        upsertPreferences(prefs)
    }
}
