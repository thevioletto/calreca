package com.calreca.app.data

import android.content.Context
import com.calreca.app.data.local.AppPreferencesEntity
import com.calreca.app.data.local.BagEntryEntity
import com.calreca.app.data.local.CalrecaDatabase
import com.calreca.app.data.local.HarvestDayEntity
import com.calreca.app.data.local.HarvestYearEntity
import com.calreca.app.domain.model.AppPreferences
import com.calreca.app.domain.model.BagEntry
import com.calreca.app.domain.model.CalrecaStore
import com.calreca.app.domain.model.HarvestDay
import com.calreca.app.domain.model.HarvestYear
import com.calreca.app.domain.model.TextScaleOption
import com.calreca.app.domain.model.ThemeModeOption
import com.calreca.app.domain.model.YearSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File

class CalrecaRepository(context: Context) {
    private val dao = CalrecaDatabase.getInstance(context).calrecaDao()
    private val legacyJsonFile = File(context.filesDir, "calreca_store.json")
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun load(): CalrecaStore = withContext(Dispatchers.IO) {
        val yearEntities = dao.getAllYears()
        if (yearEntities.isEmpty()) {
            val initial = loadLegacyJsonOrEmpty()
            if (initial.years.isNotEmpty()) {
                saveInternal(initial)
            }
            return@withContext initial
        }

        val prefsEntity = dao.getPreferences()
        val years = yearEntities.map { ye ->
            val allBags = dao.getBagsForYear(ye.id)
            val bagsByDay = allBags
                .filter { it.dayId != null }
                .groupBy { it.dayId }
            val legacyHalfBags = allBags
                .filter { it.dayId == null && it.isHalfBag }
                .map { it.toDomain() }

            val rawDays = dao.getDaysForYear(ye.id)
            val days = rawDays.mapIndexed { idx, de ->
                val dayBags = bagsByDay[de.id].orEmpty().map { it.toDomain() }
                // Automatically fold any legacy detached half bags into the last day of the year
                val mergedBags = if (idx == rawDays.lastIndex && legacyHalfBags.isNotEmpty()) {
                    dayBags + legacyHalfBags
                } else {
                    dayBags
                }
                HarvestDay(
                    id = de.id,
                    label = de.label,
                    dateNote = de.dateNote,
                    bags = mergedBags,
                    ratePerQuintalOverride = de.ratePerQuintalOverride
                )
            }

            HarvestYear(
                id = ye.id,
                year = ye.year,
                title = ye.title,
                notes = ye.notes,
                settings = YearSettings(
                    fullBagTareKg = ye.fullBagTareKg,
                    halfBagTareKg = ye.halfBagTareKg,
                    ratePerQuintal = ye.ratePerQuintal,
                    kgPerQuintal = ye.kgPerQuintal,
                    deductHalfBagTare = ye.deductHalfBagTare,
                    roundToWholeRupee = ye.roundToWholeRupee,
                    fullBagMinWarnKg = ye.fullBagMinWarnKg,
                    fullBagMaxWarnKg = ye.fullBagMaxWarnKg,
                    halfBagMinWarnKg = ye.halfBagMinWarnKg,
                    halfBagMaxWarnKg = ye.halfBagMaxWarnKg,
                    halfFullSeparatorKg = ye.halfFullSeparatorKg,
                    maxFullBagWeightKg = ye.maxFullBagWeightKg
                ),
                days = days,
                halfBags = emptyList(),
                updatedAt = ye.updatedAt
            )
        }

        val prefs = AppPreferences(
            textScale = runCatching {
                TextScaleOption.valueOf(prefsEntity?.textScale ?: TextScaleOption.LARGE.name)
            }.getOrDefault(TextScaleOption.LARGE),
            themeMode = runCatching {
                ThemeModeOption.valueOf(prefsEntity?.themeMode ?: ThemeModeOption.LIGHT.name)
            }.getOrDefault(ThemeModeOption.LIGHT),
            useDynamicColor = prefsEntity?.useDynamicColor ?: false,
            hapticFeedback = prefsEntity?.hapticFeedback ?: true,
            useBuiltInKeypad = prefsEntity?.useBuiltInKeypad ?: true,
            useExpressiveNav = prefsEntity?.useExpressiveNav ?: false
        )

        val resolvedActiveId = prefsEntity?.activeYearId
            ?.takeIf { id -> years.any { it.id == id } }
            ?: years.firstOrNull()?.id

        CalrecaStore(
            years = years,
            activeYearId = resolvedActiveId,
            preferences = prefs
        )
    }

    suspend fun save(store: CalrecaStore) = withContext(Dispatchers.IO) {
        saveInternal(store)
    }

    private suspend fun saveInternal(store: CalrecaStore) {
        val yearEntities = store.years.map { y ->
            HarvestYearEntity(
                id = y.id,
                year = y.year,
                title = y.title,
                notes = y.notes,
                fullBagTareKg = y.settings.fullBagTareKg,
                halfBagTareKg = y.settings.halfBagTareKg,
                ratePerQuintal = y.settings.ratePerQuintal,
                kgPerQuintal = y.settings.kgPerQuintal,
                deductHalfBagTare = y.settings.deductHalfBagTare,
                roundToWholeRupee = y.settings.roundToWholeRupee,
                fullBagMinWarnKg = y.settings.fullBagMinWarnKg,
                fullBagMaxWarnKg = y.settings.fullBagMaxWarnKg,
                halfBagMinWarnKg = y.settings.halfBagMinWarnKg,
                halfBagMaxWarnKg = y.settings.halfBagMaxWarnKg,
                halfFullSeparatorKg = y.settings.halfFullSeparatorKg,
                maxFullBagWeightKg = y.settings.maxFullBagWeightKg,
                updatedAt = y.updatedAt
            )
        }

        val dayEntities = mutableListOf<HarvestDayEntity>()
        val bagEntities = mutableListOf<BagEntryEntity>()

        store.years.forEach { y ->
            y.days.forEachIndexed { dayIndex, d ->
                dayEntities += HarvestDayEntity(
                    id = d.id,
                    yearId = y.id,
                    label = d.label,
                    dateNote = d.dateNote,
                    ratePerQuintalOverride = d.ratePerQuintalOverride,
                    sortOrder = dayIndex
                )
                d.bags.forEachIndexed { bagIndex, b ->
                    bagEntities += BagEntryEntity(
                        id = b.id,
                        yearId = y.id,
                        dayId = d.id,
                        isHalfBag = b.isHalfBag,
                        weightKg = b.weightKg,
                        note = b.note,
                        createdAt = b.createdAt,
                        sortOrder = bagIndex
                    )
                }
            }
            y.halfBags.forEachIndexed { halfIndex, b ->
                bagEntities += BagEntryEntity(
                    id = b.id,
                    yearId = y.id,
                    dayId = null,
                    isHalfBag = true,
                    weightKg = b.weightKg,
                    note = b.note,
                    createdAt = b.createdAt,
                    sortOrder = halfIndex
                )
            }
        }

        val prefsEntity = AppPreferencesEntity(
            id = 1,
            activeYearId = store.activeYearId,
            textScale = store.preferences.textScale.name,
            themeMode = store.preferences.themeMode.name,
            useDynamicColor = store.preferences.useDynamicColor,
            hapticFeedback = store.preferences.hapticFeedback,
            useBuiltInKeypad = store.preferences.useBuiltInKeypad,
            useExpressiveNav = store.preferences.useExpressiveNav
        )

        dao.replaceEntireStore(yearEntities, dayEntities, bagEntities, prefsEntity)
    }

    private fun loadLegacyJsonOrEmpty(): CalrecaStore {
        if (legacyJsonFile.exists()) {
            val migrated = runCatching {
                json.decodeFromString<CalrecaStore>(legacyJsonFile.readText())
            }.getOrNull()
            if (migrated != null && migrated.years.isNotEmpty()) {
                return migrated
            }
        }
        return CalrecaStore()
    }

    private fun BagEntryEntity.toDomain(): BagEntry = BagEntry(
        id = id,
        weightKg = weightKg,
        isHalfBag = isHalfBag,
        note = note,
        createdAt = createdAt
    )
}
