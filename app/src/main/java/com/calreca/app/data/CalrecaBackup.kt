package com.calreca.app.data

import com.calreca.app.domain.calculator.ArecaCalculator
import com.calreca.app.domain.model.HarvestDay
import com.calreca.app.domain.model.HarvestYear
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class CalrecaBackup(
    val format: String = BACKUP_FORMAT,
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAt: Long = System.currentTimeMillis(),
    val years: List<HarvestYear>
) {
    companion object {
        const val BACKUP_FORMAT = "calreca-backup"
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

object CalrecaBackupCodec {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(years: List<HarvestYear>): String {
        val normalizedYears = years.map { normalizeYear(it) }
        val payload = CalrecaBackup(
            format = CalrecaBackup.BACKUP_FORMAT,
            schemaVersion = CalrecaBackup.CURRENT_SCHEMA_VERSION,
            exportedAt = System.currentTimeMillis(),
            years = normalizedYears
        )
        return json.encodeToString(payload)
    }

    fun decode(rawJson: String): Result<CalrecaBackup> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Backup file is empty"))
        }
        val parsed = try {
            json.decodeFromString<CalrecaBackup>(trimmed)
        } catch (_: Exception) {
            return Result.failure(IllegalArgumentException("Not a valid Calreca backup file"))
        }
        if (parsed.format != CalrecaBackup.BACKUP_FORMAT && parsed.years.isEmpty()) {
            return Result.failure(IllegalArgumentException("Not a valid Calreca backup file"))
        }
        if (parsed.schemaVersion !in 1..CalrecaBackup.CURRENT_SCHEMA_VERSION) {
            return Result.failure(
                IllegalArgumentException("Unsupported backup version (${parsed.schemaVersion}). Please update Calreca.")
            )
        }
        if (parsed.years.isEmpty()) {
            return Result.failure(IllegalArgumentException("Backup file contains no harvest years"))
        }

        val normalizedYears = parsed.years.map { year -> normalizeYear(year) }
        return Result.success(parsed.copy(years = normalizedYears))
    }

    private fun normalizeYear(year: HarvestYear): HarvestYear {
        val safeSettings = year.settings.copy(
            fullBagTareKg = year.settings.fullBagTareKg.coerceAtLeast(0.0),
            halfBagTareKg = year.settings.halfBagTareKg.coerceAtLeast(0.0),
            ratePerQuintal = year.settings.ratePerQuintal.coerceAtLeast(0.0),
            kgPerQuintal = year.settings.kgPerQuintal.takeIf { it > 0.0 } ?: 100.0,
            halfFullSeparatorKg = year.settings.halfFullSeparatorKg.takeIf { it > 0.0 }
                ?: ArecaCalculator.HALF_FULL_SEPARATOR_KG,
            maxFullBagWeightKg = year.settings.maxFullBagWeightKg.takeIf { it > 0.0 }
                ?: ArecaCalculator.MAX_FULL_BAG_WEIGHT_KG
        )

        val baseDays = if (year.days.isEmpty() && year.halfBags.isNotEmpty()) {
            listOf(HarvestDay(id = UUID.randomUUID().toString(), label = "Day 1"))
        } else {
            year.days
        }

        val normalizedDays = baseDays.mapIndexed { idx, day ->
            val mergedBags = if (idx == baseDays.lastIndex && year.halfBags.isNotEmpty()) {
                day.bags + year.halfBags.map { it.copy(isHalfBag = true) }
            } else {
                day.bags
            }
            day.copy(
                id = day.id.ifBlank { UUID.randomUUID().toString() },
                bags = mergedBags
                    .filter { it.weightKg > 0.0 }
                    .map { b ->
                        b.copy(
                            id = b.id.ifBlank { UUID.randomUUID().toString() },
                            weightKg = ArecaCalculator.round2(b.weightKg)
                        )
                    }
            )
        }

        return year.copy(
            id = year.id.ifBlank { UUID.randomUUID().toString() },
            title = year.title.trim().ifBlank { "Areca ${year.year}" },
            settings = safeSettings,
            days = normalizedDays,
            halfBags = emptyList()
        )
    }
}
