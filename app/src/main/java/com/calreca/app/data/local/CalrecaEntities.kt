package com.calreca.app.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "harvest_years")
data class HarvestYearEntity(
    @PrimaryKey val id: String,
    val year: Int,
    val title: String,
    val notes: String,
    val fullBagTareKg: Double,
    val halfBagTareKg: Double,
    val ratePerQuintal: Double,
    val kgPerQuintal: Double,
    val deductHalfBagTare: Boolean,
    val roundToWholeRupee: Boolean,
    val fullBagMinWarnKg: Double,
    val fullBagMaxWarnKg: Double,
    val halfBagMinWarnKg: Double,
    val halfBagMaxWarnKg: Double,
    val halfFullSeparatorKg: Double,
    val maxFullBagWeightKg: Double,
    val updatedAt: Long
)

@Entity(
    tableName = "harvest_days",
    foreignKeys = [
        ForeignKey(
            entity = HarvestYearEntity::class,
            parentColumns = ["id"],
            childColumns = ["yearId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("yearId")]
)
data class HarvestDayEntity(
    @PrimaryKey val id: String,
    val yearId: String,
    val label: String,
    val dateNote: String,
    val ratePerQuintalOverride: Double?,
    val sortOrder: Int
)

@Entity(
    tableName = "bag_entries",
    foreignKeys = [
        ForeignKey(
            entity = HarvestYearEntity::class,
            parentColumns = ["id"],
            childColumns = ["yearId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = HarvestDayEntity::class,
            parentColumns = ["id"],
            childColumns = ["dayId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("yearId"), Index("dayId")]
)
data class BagEntryEntity(
    @PrimaryKey val id: String,
    val yearId: String,
    /** Null for half bags; points to HarvestDayEntity.id for full bags. */
    val dayId: String?,
    val isHalfBag: Boolean,
    val weightKg: Double,
    val note: String,
    val createdAt: Long,
    val sortOrder: Int
)

@Entity(tableName = "app_preferences")
data class AppPreferencesEntity(
    @PrimaryKey val id: Int = 1,
    val activeYearId: String?,
    val textScale: String,
    val themeMode: String,
    val useDynamicColor: Boolean,
    val hapticFeedback: Boolean,
    val useBuiltInKeypad: Boolean,
    val useExpressiveNav: Boolean
)
