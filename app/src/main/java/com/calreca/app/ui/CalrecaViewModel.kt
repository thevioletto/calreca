package com.calreca.app.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.calreca.app.data.CalrecaBackup
import com.calreca.app.data.CalrecaBackupCodec
import com.calreca.app.data.CalrecaRepository
import com.calreca.app.data.SampleData
import com.calreca.app.domain.calculator.ArecaCalculator
import com.calreca.app.domain.calculator.YearCalculation
import com.calreca.app.domain.model.AppPreferences
import com.calreca.app.domain.model.BagEntry
import com.calreca.app.domain.model.CalrecaStore
import com.calreca.app.domain.model.HarvestDay
import com.calreca.app.domain.model.HarvestYear
import com.calreca.app.domain.model.TextScaleOption
import com.calreca.app.domain.model.ThemeModeOption
import com.calreca.app.domain.model.YearSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class NavTab(val label: String) {
    HOME("Home"),
    DAYS("Days"),
    YEARS("Years"),
    SETTINGS("Settings")
}

sealed interface BagSection {
    data class Day(val dayId: String) : BagSection
    data object HalfBags : BagSection
}

data class UndoBagDelete(
    val yearId: String,
    val section: BagSection,
    val entry: BagEntry,
    val index: Int
)

data class CalrecaUiState(
    val isLoaded: Boolean = false,
    val store: CalrecaStore = CalrecaStore(),
    val selectedTab: NavTab = NavTab.HOME,
    val selectedSection: BagSection = BagSection.HalfBags,
    val lastDeletedBag: UndoBagDelete? = null,
    val statusMessage: String? = null
) {
    val activeYear: HarvestYear?
        get() = store.years.find { it.id == store.activeYearId } ?: store.years.firstOrNull()

    val activeYearCalculation: YearCalculation?
        get() = activeYear?.let { ArecaCalculator.calculateYear(it) }

    val preferences: AppPreferences
        get() = store.preferences
}

class CalrecaViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CalrecaRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(CalrecaUiState())
    val uiState: StateFlow<CalrecaUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = repository.load()
            val active = loaded.years.find { it.id == loaded.activeYearId } ?: loaded.years.firstOrNull()
            val initialSection = active?.days?.firstOrNull()?.let { BagSection.Day(it.id) } ?: BagSection.HalfBags
            _uiState.value = CalrecaUiState(
                isLoaded = true,
                store = loaded.copy(activeYearId = active?.id),
                selectedSection = initialSection
            )
        }
    }

    private fun updateStore(transform: (CalrecaStore) -> CalrecaStore) {
        _uiState.update { state ->
            val updatedStore = transform(state.store)
            viewModelScope.launch { repository.save(updatedStore) }
            state.copy(store = updatedStore)
        }
    }

    private fun updateActiveYear(transform: (HarvestYear) -> HarvestYear) {
        val activeId = _uiState.value.activeYear?.id ?: return
        updateStore { store ->
            store.copy(
                years = store.years.map { y ->
                    if (y.id == activeId) transform(y).copy(updatedAt = System.currentTimeMillis()) else y
                }
            )
        }
    }

    fun selectTab(tab: NavTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun selectSection(section: BagSection) {
        _uiState.update { it.copy(selectedSection = section) }
    }

    fun openDayInWeighing(dayId: String) {
        _uiState.update {
            it.copy(selectedTab = NavTab.DAYS, selectedSection = BagSection.Day(dayId))
        }
    }

    fun openHalfBagsInWeighing() {
        _uiState.update {
            it.copy(selectedTab = NavTab.DAYS, selectedSection = BagSection.HalfBags)
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    // ---- Year Management ----

    fun selectYear(yearId: String) {
        val target = _uiState.value.store.years.find { it.id == yearId } ?: return
        val newSection = target.days.firstOrNull()?.let { BagSection.Day(it.id) } ?: BagSection.HalfBags
        _uiState.update { state ->
            val updatedStore = state.store.copy(activeYearId = yearId)
            viewModelScope.launch { repository.save(updatedStore) }
            state.copy(
                store = updatedStore,
                selectedSection = newSection,
                statusMessage = "Switched to ${target.displayTitle}"
            )
        }
    }

    fun createYear(
        yearNumber: Int,
        title: String,
        notes: String,
        ratePerQuintal: Double,
        fullBagTareKg: Double,
        halfBagTareKg: Double
    ) {
        val baseSettings = _uiState.value.activeYear?.settings ?: YearSettings()
        val newSettings = baseSettings.copy(
            ratePerQuintal = ratePerQuintal.coerceAtLeast(0.0),
            fullBagTareKg = fullBagTareKg.coerceAtLeast(0.0),
            halfBagTareKg = halfBagTareKg.coerceAtLeast(0.0)
        )
        val firstDay = HarvestDay(label = "Day 1")
        val newYear = HarvestYear(
            id = UUID.randomUUID().toString(),
            year = yearNumber,
            title = title.trim().ifBlank { "Areca $yearNumber" },
            notes = notes.trim(),
            settings = newSettings,
            days = listOf(firstDay),
            halfBags = emptyList()
        )
        _uiState.update { state ->
            val updatedYears = (state.store.years + newYear).sortedByDescending { it.year }
            val updatedStore = state.store.copy(years = updatedYears, activeYearId = newYear.id)
            viewModelScope.launch { repository.save(updatedStore) }
            state.copy(
                store = updatedStore,
                selectedTab = NavTab.DAYS,
                selectedSection = BagSection.Day(firstDay.id),
                statusMessage = "${newYear.displayTitle} ready — start Day 1"
            )
        }
    }

    fun updateYearMeta(yearId: String, title: String, notes: String) {
        updateStore { store ->
            store.copy(
                years = store.years.map { y ->
                    if (y.id == yearId) y.copy(
                        title = title.trim().ifBlank { "Areca ${y.year}" },
                        notes = notes.trim(),
                        updatedAt = System.currentTimeMillis()
                    ) else y
                }
            )
        }
    }

    fun duplicateYear(yearId: String, newYearNumber: Int) {
        val source = _uiState.value.store.years.find { it.id == yearId } ?: return
        val clonedDays = source.days.map { d ->
            d.copy(
                id = UUID.randomUUID().toString(),
                bags = d.bags.map { it.copy(id = UUID.randomUUID().toString()) }
            )
        }
        val copy = source.copy(
            id = UUID.randomUUID().toString(),
            year = newYearNumber,
            title = "Areca $newYearNumber",
            days = clonedDays,
            halfBags = source.halfBags.map { it.copy(id = UUID.randomUUID().toString()) },
            updatedAt = System.currentTimeMillis()
        )
        _uiState.update { state ->
            val updatedYears = (state.store.years + copy).sortedByDescending { it.year }
            val updatedStore = state.store.copy(years = updatedYears, activeYearId = copy.id)
            viewModelScope.launch { repository.save(updatedStore) }
            state.copy(
                store = updatedStore,
                selectedSection = copy.days.firstOrNull()?.let { BagSection.Day(it.id) } ?: BagSection.HalfBags,
                statusMessage = "Duplicated as ${copy.displayTitle}"
            )
        }
    }

    fun deleteYear(yearId: String) {
        val currentYears = _uiState.value.store.years
        val remaining = currentYears.filterNot { it.id == yearId }
        val nextActive = remaining.firstOrNull()
        _uiState.update { state ->
            val updatedStore = state.store.copy(years = remaining, activeYearId = nextActive?.id)
            viewModelScope.launch { repository.save(updatedStore) }
            state.copy(
                store = updatedStore,
                selectedSection = nextActive?.days?.firstOrNull()?.let { BagSection.Day(it.id) } ?: BagSection.HalfBags,
                statusMessage = if (nextActive != null) "Deleted year. Now viewing ${nextActive.displayTitle}" else "Deleted year"
            )
        }
    }

    // ---- Day Management ----

    fun addDay(label: String? = null, dateNote: String = "") {
        val active = _uiState.value.activeYear ?: return
        val nextNumber = active.days.size + 1
        val newDay = HarvestDay(
            id = UUID.randomUUID().toString(),
            label = label?.trim()?.ifBlank { "Day $nextNumber" } ?: "Day $nextNumber",
            dateNote = dateNote.trim()
        )
        updateActiveYear { y -> y.copy(days = y.days + newDay) }
        _uiState.update { it.copy(selectedSection = BagSection.Day(newDay.id)) }
    }

    fun renameDay(dayId: String, label: String, dateNote: String, customRate: Double?) {
        updateActiveYear { y ->
            y.copy(
                days = y.days.map { d ->
                    if (d.id == dayId) d.copy(
                        label = label.trim().ifBlank { d.label },
                        dateNote = dateNote.trim(),
                        ratePerQuintalOverride = customRate?.takeIf { it > 0.0 }
                    ) else d
                }
            )
        }
    }

    fun deleteDay(dayId: String) {
        val active = _uiState.value.activeYear ?: return
        val remaining = active.days.filterNot { it.id == dayId }
        updateActiveYear { y -> y.copy(days = remaining) }
        val fallback = remaining.firstOrNull()?.let { BagSection.Day(it.id) } ?: BagSection.HalfBags
        _uiState.update { it.copy(selectedSection = fallback, statusMessage = "Day removed") }
    }

    // ---- Bag Entry Operations ----

    fun addBag(weightKg: Double, isHalfBag: Boolean = false, note: String = "") {
        if (weightKg <= 0.0) return
        val active = _uiState.value.activeYear ?: return
        val section = _uiState.value.selectedSection
        val entry = BagEntry(
            weightKg = ArecaCalculator.round2(weightKg),
            isHalfBag = isHalfBag,
            note = note.trim()
        )

        val targetDayId = (section as? BagSection.Day)?.dayId
            ?.takeIf { id -> active.days.any { it.id == id } }
            ?: active.days.firstOrNull()?.id

        if (targetDayId == null) {
            val newDay = HarvestDay(label = "Day 1", bags = listOf(entry))
            updateActiveYear { y -> y.copy(days = y.days + newDay) }
            _uiState.update { it.copy(selectedSection = BagSection.Day(newDay.id)) }
        } else {
            updateActiveYear { y ->
                y.copy(days = y.days.map { d ->
                    if (d.id == targetDayId) d.copy(bags = d.bags + entry) else d
                })
            }
        }
    }

    fun addBulkBags(weights: List<Double>) {
        val active = _uiState.value.activeYear ?: return
        val separator = ArecaCalculator.getSeparatorKg(active.settings)
        val maxFull = ArecaCalculator.getMaxFullBagKg(active.settings)

        val positive = weights.filter { it > 0.0 }
        val allowed = positive.filter { it <= maxFull }
        val skippedOverMax = positive.size - allowed.size
        if (allowed.isEmpty()) {
            if (skippedOverMax > 0) {
                val maxLabel = ArecaCalculator.formatWeight(maxFull, true)
                _uiState.update { it.copy(statusMessage = "Skipped $skippedOverMax bag(s) above $maxLabel kg max") }
            }
            return
        }

        val entries = allowed.map { w ->
            BagEntry(
                weightKg = ArecaCalculator.round2(w),
                isHalfBag = w < separator
            )
        }
        val fullCount = entries.count { !it.isHalfBag }
        val halfCount = entries.count { it.isHalfBag }

        val targetDayId = (_uiState.value.selectedSection as? BagSection.Day)?.dayId
            ?.takeIf { id -> active.days.any { it.id == id } }
            ?: active.days.firstOrNull()?.id ?: return
        updateActiveYear { y ->
            y.copy(days = y.days.map { d ->
                if (d.id == targetDayId) d.copy(bags = d.bags + entries) else d
            })
        }
        val skippedNote = if (skippedOverMax > 0) " · $skippedOverMax skipped (> ${ArecaCalculator.formatWeight(maxFull, true)} kg)" else ""
        val bagWord = if (entries.size == 1) "bag" else "bags"
        _uiState.update {
            it.copy(statusMessage = "Added ${entries.size} $bagWord ($fullCount full, $halfCount half)$skippedNote")
        }
    }

    fun updateBag(entryId: String, newWeightKg: Double, newIsHalfBag: Boolean, newNote: String) {
        if (newWeightKg <= 0.0) return
        val rounded = ArecaCalculator.round2(newWeightKg)
        updateActiveYear { y ->
            y.copy(days = y.days.map { d ->
                d.copy(bags = d.bags.map { b ->
                    if (b.id == entryId) b.copy(weightKg = rounded, isHalfBag = newIsHalfBag, note = newNote.trim()) else b
                })
            })
        }
    }

    fun deleteBag(entryId: String) {
        val active = _uiState.value.activeYear ?: return
        val section = _uiState.value.selectedSection
        var undoToken: UndoBagDelete? = null

        when (section) {
            is BagSection.Day -> {
                val day = active.days.find { it.id == section.dayId } ?: return
                val idx = day.bags.indexOfFirst { it.id == entryId }
                if (idx == -1) return
                undoToken = UndoBagDelete(active.id, section, day.bags[idx], idx)
                updateActiveYear { y ->
                    y.copy(days = y.days.map { d ->
                        if (d.id == section.dayId) d.copy(bags = d.bags.filterNot { it.id == entryId }) else d
                    })
                }
            }
            BagSection.HalfBags -> {
                val idx = active.halfBags.indexOfFirst { it.id == entryId }
                if (idx == -1) return
                undoToken = UndoBagDelete(active.id, section, active.halfBags[idx], idx)
                updateActiveYear { y -> y.copy(halfBags = y.halfBags.filterNot { it.id == entryId }) }
            }
        }

        _uiState.update { it.copy(lastDeletedBag = undoToken) }
    }

    fun undoLastDelete() {
        val undo = _uiState.value.lastDeletedBag ?: return
        updateStore { store ->
            store.copy(
                years = store.years.map { y ->
                    if (y.id != undo.yearId) y
                    else when (val sec = undo.section) {
                        is BagSection.Day -> y.copy(
                            days = y.days.map { d ->
                                if (d.id != sec.dayId) d
                                else {
                                    val mutable = d.bags.toMutableList()
                                    val insertAt = undo.index.coerceIn(0, mutable.size)
                                    mutable.add(insertAt, undo.entry)
                                    d.copy(bags = mutable)
                                }
                            }
                        )
                        BagSection.HalfBags -> {
                            val mutable = y.halfBags.toMutableList()
                            val insertAt = undo.index.coerceIn(0, mutable.size)
                            mutable.add(insertAt, undo.entry)
                            y.copy(halfBags = mutable)
                        }
                    }
                }
            )
        }
        _uiState.update { it.copy(lastDeletedBag = null) }
    }

    fun dismissUndo() {
        _uiState.update { it.copy(lastDeletedBag = null) }
    }

    // ---- Year Settings ----

    fun updateYearSettings(transform: (YearSettings) -> YearSettings) {
        updateActiveYear { y -> y.copy(settings = transform(y.settings)) }
    }

    // ---- App Preferences ----

    fun setTextScale(scale: TextScaleOption) {
        updateStore { it.copy(preferences = it.preferences.copy(textScale = scale)) }
    }

    fun setThemeMode(mode: ThemeModeOption) {
        updateStore { it.copy(preferences = it.preferences.copy(themeMode = mode)) }
    }

    fun setUseDynamicColor(enabled: Boolean) {
        updateStore { it.copy(preferences = it.preferences.copy(useDynamicColor = enabled)) }
    }

    fun setHapticFeedback(enabled: Boolean) {
        updateStore { it.copy(preferences = it.preferences.copy(hapticFeedback = enabled)) }
    }

    fun setUseBuiltInKeypad(enabled: Boolean) {
        updateStore { it.copy(preferences = it.preferences.copy(useBuiltInKeypad = enabled)) }
    }

    // ---- Backup & Restore (JSON) ----

    fun exportAllYearsJson(): String =
        CalrecaBackupCodec.encode(_uiState.value.store.years)

    fun exportYearJson(yearId: String): String? {
        val target = _uiState.value.store.years.find { it.id == yearId } ?: return null
        return CalrecaBackupCodec.encode(listOf(target))
    }

    fun parseBackupJson(rawJson: String): Result<CalrecaBackup> =
        CalrecaBackupCodec.decode(rawJson)

    fun showStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun importBackup(backup: CalrecaBackup, replaceAll: Boolean) {
        val importedYears = backup.years.map { it.copy(updatedAt = System.currentTimeMillis()) }
        if (importedYears.isEmpty()) return

        _uiState.update { state ->
            val nextYears = if (replaceAll) {
                importedYears
            } else {
                val importedByYearNumber = importedYears.associateBy { it.year }
                val keptExisting = state.store.years.filterNot { it.year in importedByYearNumber }
                keptExisting + importedYears
            }.sortedByDescending { it.year }

            val nextActive = nextYears.find { it.id == importedYears.first().id }
                ?: nextYears.find { it.id == state.store.activeYearId }
                ?: nextYears.firstOrNull()

            val nextSection = nextActive?.days?.firstOrNull()?.let { BagSection.Day(it.id) } ?: BagSection.HalfBags
            val updatedStore = state.store.copy(years = nextYears, activeYearId = nextActive?.id)
            viewModelScope.launch { repository.save(updatedStore) }

            val count = importedYears.size
            val word = if (count == 1) "year" else "years"
            state.copy(
                store = updatedStore,
                selectedSection = nextSection,
                statusMessage = if (replaceAll) "Restored $count $word" else "Imported $count $word"
            )
        }
    }

    // ---- Share ----

    fun buildShareBillIntent(): Intent? {
        val year = _uiState.value.activeYear ?: return null
        val calc = _uiState.value.activeYearCalculation ?: return null
        val text = ArecaCalculator.buildShareSummary(year, calc)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${year.displayTitle} Summary")
            putExtra(Intent.EXTRA_TEXT, text)
        }
    }
}
