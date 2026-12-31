package com.calreca.app.domain.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class BagEntry(
    val id: String = UUID.randomUUID().toString(),
    val weightKg: Double,
    val isHalfBag: Boolean = false,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class HarvestDay(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val dateNote: String = "",
    val bags: List<BagEntry> = emptyList(),
    val ratePerQuintalOverride: Double? = null
)

@Serializable
data class YearSettings(
    val fullBagTareKg: Double = 2.0,
    val halfBagTareKg: Double = 1.0,
    val ratePerQuintal: Double = 6150.0,
    val kgPerQuintal: Double = 100.0,
    val deductHalfBagTare: Boolean = true,
    val roundToWholeRupee: Boolean = false,
    val fullBagMinWarnKg: Double = 40.0,
    val fullBagMaxWarnKg: Double = 130.0,
    val halfBagMinWarnKg: Double = 5.0,
    val halfBagMaxWarnKg: Double = 105.0,
    val halfFullSeparatorKg: Double = 50.0,
    val maxFullBagWeightKg: Double = 100.0
)

@Serializable
data class HarvestYear(
    val id: String = UUID.randomUUID().toString(),
    val year: Int,
    val title: String = "",
    val notes: String = "",
    val settings: YearSettings = YearSettings(),
    val days: List<HarvestDay> = emptyList(),
    val halfBags: List<BagEntry> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val displayTitle: String
        get() = title.ifBlank { "Areca $year" }
}

@Serializable
enum class TextScaleOption(val label: String, val multiplier: Float, val subtitle: String) {
    NORMAL("Standard", 1.0f, "Regular text size"),
    LARGE("Large", 1.15f, "Easier to read"),
    EXTRA_LARGE("Extra Large", 1.30f, "Maximum readability")
}

@Serializable
enum class ThemeModeOption(val label: String) {
    SYSTEM("Auto"),
    LIGHT("Light"),
    DARK("Dark")
}

@Serializable
data class AppPreferences(
    val textScale: TextScaleOption = TextScaleOption.NORMAL,
    val themeMode: ThemeModeOption = ThemeModeOption.LIGHT,
    val useDynamicColor: Boolean = false,
    val hapticFeedback: Boolean = true,
    val useBuiltInKeypad: Boolean = true,
    val useExpressiveNav: Boolean = false
)

@Serializable
data class CalrecaStore(
    val years: List<HarvestYear> = emptyList(),
    val activeYearId: String? = null,
    val preferences: AppPreferences = AppPreferences()
)
