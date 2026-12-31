package com.calreca.app.domain.calculator

import com.calreca.app.domain.model.BagEntry
import com.calreca.app.domain.model.HarvestDay
import com.calreca.app.domain.model.HarvestYear
import com.calreca.app.domain.model.YearSettings
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

data class BagWarning(
    val message: String,
    val isSevere: Boolean = false
)

data class DayCalculation(
    val dayId: String,
    val label: String,
    val fullBagCount: Int,
    val halfBagCount: Int,
    val totalBagCount: Int,
    val grossWeightKg: Double,
    val fullTareWeightKg: Double,
    val halfTareWeightKg: Double,
    val appliedTareWeightKg: Double,
    val netWeightKg: Double,
    val netWeightQuintal: Double,
    val effectiveRatePerQuintal: Double,
    val isCustomRate: Boolean,
    val finalPrice: Double,
    val averageFullBagWeightKg: Double
) {
    /** Alias for total bags on this day (full + half). */
    val bagCount: Int get() = totalBagCount
}

data class HalfBagCalculation(
    val bagCount: Int,
    val grossWeightKg: Double,
    val tareWeightPerBagKg: Double,
    val totalTareWeightKg: Double,
    val rawNetWeightKg: Double,
    val appliedWeightKg: Double,
    val appliedWeightQuintal: Double,
    val tareDeducted: Boolean,
    val effectivePrice: Double,
    val excelVsNetDiffRupees: Double
)

data class YearCalculation(
    val yearId: String,
    val year: Int,
    val days: List<DayCalculation>,
    val halfBags: HalfBagCalculation,
    val totalFullBags: Int,
    val totalHalfBags: Int,
    val totalBagsWithHalf: Int,
    val grandGrossWeightKg: Double,
    val grandTareWeightKg: Double,
    val grandNetWeightKg: Double,
    val grandNetWeightQuintal: Double,
    val grandFinalPrice: Double,
    val grandFinalPriceExcelExact: Double,
    val grandFinalPriceNetExact: Double
)

object ArecaCalculator {

    private val indianLocale = Locale.forLanguageTag("en-IN")
    private val indianSymbols = DecimalFormatSymbols(indianLocale)
    private val rupeeWholeFormat = ThreadLocal.withInitial { DecimalFormat("₹ #,##,##0", indianSymbols) }
    private val rupeeExactFormat = ThreadLocal.withInitial { DecimalFormat("₹ #,##,##0.00", indianSymbols) }
    private val weightTrimFormat = ThreadLocal.withInitial { DecimalFormat("#,##,##0.##", indianSymbols) }
    private val weightExactFormat = ThreadLocal.withInitial { DecimalFormat("#,##,##0.00", indianSymbols) }
    private val quintalFormat = ThreadLocal.withInitial { DecimalFormat("#,##,##0.00", indianSymbols) }
    private val dayLabelFormat = ThreadLocal.withInitial {
        java.text.SimpleDateFormat("dd MMM", Locale.getDefault())
    }

    fun round2(value: Double): Double =
        BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).toDouble()

    fun roundWhole(value: Double): Double =
        BigDecimal.valueOf(value).setScale(0, RoundingMode.HALF_UP).toDouble()

    private fun applyMoneyRounding(value: Double, settings: YearSettings): Double =
        if (settings.roundToWholeRupee) roundWhole(value) else round2(value)

    private fun safeKgPerQuintal(settings: YearSettings): BigDecimal =
        BigDecimal.valueOf(if (settings.kgPerQuintal > 0.0) settings.kgPerQuintal else 100.0)

    fun calculateDay(day: HarvestDay, settings: YearSettings): DayCalculation {
        val positiveFull = day.bags.filter { !it.isHalfBag && it.weightKg > 0.0 }
        val positiveHalf = day.bags.filter { it.isHalfBag && it.weightKg > 0.0 }
        val fullCount = positiveFull.size
        val halfCount = positiveHalf.size

        val fullGrossBd = positiveFull.fold(BigDecimal.ZERO) { acc, b -> acc + BigDecimal.valueOf(b.weightKg) }
        val halfGrossBd = positiveHalf.fold(BigDecimal.ZERO) { acc, b -> acc + BigDecimal.valueOf(b.weightKg) }
        val totalGrossBd = fullGrossBd.add(halfGrossBd)

        val fullTarePerBag = BigDecimal.valueOf(settings.fullBagTareKg.coerceAtLeast(0.0))
        val halfTarePerBag = BigDecimal.valueOf(settings.halfBagTareKg.coerceAtLeast(0.0))

        val fullTareTotalBd = fullTarePerBag.multiply(BigDecimal.valueOf(fullCount.toLong()))
        val halfTareTotalBd = halfTarePerBag.multiply(BigDecimal.valueOf(halfCount.toLong()))
        val appliedHalfTareBd = if (settings.deductHalfBagTare) halfTareTotalBd else BigDecimal.ZERO
        val appliedTareBd = fullTareTotalBd.add(appliedHalfTareBd)

        val fullNetBd = fullGrossBd.subtract(fullTareTotalBd).max(BigDecimal.ZERO)
        val halfAppliedNetBd = halfGrossBd.subtract(appliedHalfTareBd).max(BigDecimal.ZERO)
        val totalNetBd = fullNetBd.add(halfAppliedNetBd).max(BigDecimal.ZERO)

        val kgPerQuintal = safeKgPerQuintal(settings)
        val netQuintalBd = totalNetBd.divide(kgPerQuintal, 6, RoundingMode.HALF_UP)

        val effectiveRate = (day.ratePerQuintalOverride ?: settings.ratePerQuintal).coerceAtLeast(0.0)
        val priceRaw = netQuintalBd.multiply(BigDecimal.valueOf(effectiveRate)).toDouble()
        val avgFullKg = if (fullCount > 0) {
            fullGrossBd.divide(BigDecimal.valueOf(fullCount.toLong()), 2, RoundingMode.HALF_UP).toDouble()
        } else 0.0

        return DayCalculation(
            dayId = day.id,
            label = day.label,
            fullBagCount = fullCount,
            halfBagCount = halfCount,
            totalBagCount = fullCount + halfCount,
            grossWeightKg = round2(totalGrossBd.toDouble()),
            fullTareWeightKg = round2(fullTareTotalBd.toDouble()),
            halfTareWeightKg = round2(halfTareTotalBd.toDouble()),
            appliedTareWeightKg = round2(appliedTareBd.toDouble()),
            netWeightKg = round2(totalNetBd.toDouble()),
            netWeightQuintal = round2(netQuintalBd.toDouble()),
            effectiveRatePerQuintal = round2(effectiveRate),
            isCustomRate = day.ratePerQuintalOverride != null,
            finalPrice = applyMoneyRounding(priceRaw, settings),
            averageFullBagWeightKg = avgFullKg
        )
    }

    fun calculateHalfBags(halfBags: List<BagEntry>, settings: YearSettings): HalfBagCalculation {
        val positiveBags = halfBags.filter { it.weightKg > 0.0 }
        val count = positiveBags.size
        val grossBd = positiveBags.fold(BigDecimal.ZERO) { acc, b -> acc + BigDecimal.valueOf(b.weightKg) }
        val tarePerBagBd = BigDecimal.valueOf(settings.halfBagTareKg.coerceAtLeast(0.0))
        val totalTareBd = tarePerBagBd.multiply(BigDecimal.valueOf(count.toLong()))
        val rawNetBd = grossBd.subtract(totalTareBd).max(BigDecimal.ZERO)
        val appliedBd = if (settings.deductHalfBagTare) rawNetBd else grossBd
        val kgPerQuintal = safeKgPerQuintal(settings)
        val appliedQuintalBd = appliedBd.divide(kgPerQuintal, 6, RoundingMode.HALF_UP)
        val rateBd = BigDecimal.valueOf(settings.ratePerQuintal.coerceAtLeast(0.0))

        val effectivePriceRaw = appliedQuintalBd.multiply(rateBd).toDouble()
        val grossPriceRaw = grossBd.divide(kgPerQuintal, 6, RoundingMode.HALF_UP).multiply(rateBd).toDouble()
        val netPriceRaw = rawNetBd.divide(kgPerQuintal, 6, RoundingMode.HALF_UP).multiply(rateBd).toDouble()

        return HalfBagCalculation(
            bagCount = count,
            grossWeightKg = round2(grossBd.toDouble()),
            tareWeightPerBagKg = round2(tarePerBagBd.toDouble()),
            totalTareWeightKg = round2(totalTareBd.toDouble()),
            rawNetWeightKg = round2(rawNetBd.toDouble()),
            appliedWeightKg = round2(appliedBd.toDouble()),
            appliedWeightQuintal = round2(appliedQuintalBd.toDouble()),
            tareDeducted = settings.deductHalfBagTare,
            effectivePrice = applyMoneyRounding(effectivePriceRaw, settings),
            excelVsNetDiffRupees = round2(grossPriceRaw - netPriceRaw)
        )
    }

    fun calculateYear(year: HarvestYear): YearCalculation {
        val settings = year.settings
        val dayCalcs = year.days.map { calculateDay(it, settings) }

        // Combine any legacy year-level halfBags with per-day half bags for backward compatibility
        val perDayHalfBags = year.days.flatMap { d -> d.bags.filter { it.isHalfBag } }
        val allHalfBags = perDayHalfBags + year.halfBags
        val halfCalc = calculateHalfBags(allHalfBags, settings)
        val legacyHalfCalc = calculateHalfBags(year.halfBags, settings)
        val kgPerQuintal = safeKgPerQuintal(settings)

        val totalFullBags = dayCalcs.sumOf { it.fullBagCount }
        val totalHalfBags = dayCalcs.sumOf { it.halfBagCount } + legacyHalfCalc.bagCount
        val totalBagsWithHalf = totalFullBags + totalHalfBags

        val dayGrossBd = dayCalcs.fold(BigDecimal.ZERO) { acc, d -> acc + BigDecimal.valueOf(d.grossWeightKg) }
        val grandGrossBd = dayGrossBd.add(BigDecimal.valueOf(legacyHalfCalc.grossWeightKg))

        val dayTareBd = dayCalcs.fold(BigDecimal.ZERO) { acc, d -> acc + BigDecimal.valueOf(d.appliedTareWeightKg) }
        val legacyHalfAppliedTare = if (settings.deductHalfBagTare) BigDecimal.valueOf(legacyHalfCalc.totalTareWeightKg) else BigDecimal.ZERO
        val grandTareBd = dayTareBd.add(legacyHalfAppliedTare)

        val dayNetSumBd = dayCalcs.fold(BigDecimal.ZERO) { acc, d -> acc + BigDecimal.valueOf(d.netWeightKg) }
        val grandNetBd = dayNetSumBd.add(BigDecimal.valueOf(legacyHalfCalc.appliedWeightKg)).max(BigDecimal.ZERO)
        val grandNetQuintalBd = grandNetBd.divide(kgPerQuintal, 6, RoundingMode.HALF_UP)

        val hasCustomDayRate = dayCalcs.any { it.isCustomRate }
        val baseRateBd = BigDecimal.valueOf(settings.ratePerQuintal.coerceAtLeast(0.0))

        val dayPricesSum = dayCalcs.fold(BigDecimal.ZERO) { acc, d ->
            val rawDayPrice = BigDecimal.valueOf(d.netWeightKg)
                .divide(kgPerQuintal, 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(d.effectiveRatePerQuintal))
            acc + rawDayPrice
        }

        val grandPriceRaw = if (hasCustomDayRate) {
            dayPricesSum.add(
                BigDecimal.valueOf(legacyHalfCalc.appliedWeightKg)
                    .divide(kgPerQuintal, 6, RoundingMode.HALF_UP)
                    .multiply(baseRateBd)
            ).toDouble()
        } else {
            grandNetQuintalBd.multiply(baseRateBd).toDouble()
        }

        // Exact comparison totals (legacy Excel without half tare vs accurate net with half tare)
        val excelExactRaw = year.days.fold(BigDecimal.ZERO) { acc, d ->
            val fullGross = d.bags.filter { !it.isHalfBag && it.weightKg > 0.0 }
                .fold(BigDecimal.ZERO) { s, b -> s + BigDecimal.valueOf(b.weightKg) }
            val fullCount = d.bags.count { !it.isHalfBag && it.weightKg > 0.0 }
            val fullNet = fullGross.subtract(BigDecimal.valueOf(settings.fullBagTareKg).multiply(BigDecimal.valueOf(fullCount.toLong()))).max(BigDecimal.ZERO)
            val halfGross = d.bags.filter { it.isHalfBag && it.weightKg > 0.0 }
                .fold(BigDecimal.ZERO) { s, b -> s + BigDecimal.valueOf(b.weightKg) }
            val rate = BigDecimal.valueOf((d.ratePerQuintalOverride ?: settings.ratePerQuintal).coerceAtLeast(0.0))
            acc + fullNet.add(halfGross).divide(kgPerQuintal, 6, RoundingMode.HALF_UP).multiply(rate)
        }.add(
            BigDecimal.valueOf(legacyHalfCalc.grossWeightKg).divide(kgPerQuintal, 6, RoundingMode.HALF_UP).multiply(baseRateBd)
        ).toDouble()

        val netExactRaw = year.days.fold(BigDecimal.ZERO) { acc, d ->
            val fullGross = d.bags.filter { !it.isHalfBag && it.weightKg > 0.0 }
                .fold(BigDecimal.ZERO) { s, b -> s + BigDecimal.valueOf(b.weightKg) }
            val fullCount = d.bags.count { !it.isHalfBag && it.weightKg > 0.0 }
            val fullNet = fullGross.subtract(BigDecimal.valueOf(settings.fullBagTareKg).multiply(BigDecimal.valueOf(fullCount.toLong()))).max(BigDecimal.ZERO)
            val halfGross = d.bags.filter { it.isHalfBag && it.weightKg > 0.0 }
                .fold(BigDecimal.ZERO) { s, b -> s + BigDecimal.valueOf(b.weightKg) }
            val halfCount = d.bags.count { it.isHalfBag && it.weightKg > 0.0 }
            val halfNet = halfGross.subtract(BigDecimal.valueOf(settings.halfBagTareKg).multiply(BigDecimal.valueOf(halfCount.toLong()))).max(BigDecimal.ZERO)
            val rate = BigDecimal.valueOf((d.ratePerQuintalOverride ?: settings.ratePerQuintal).coerceAtLeast(0.0))
            acc + fullNet.add(halfNet).divide(kgPerQuintal, 6, RoundingMode.HALF_UP).multiply(rate)
        }.add(
            BigDecimal.valueOf(legacyHalfCalc.rawNetWeightKg).divide(kgPerQuintal, 6, RoundingMode.HALF_UP).multiply(baseRateBd)
        ).toDouble()

        return YearCalculation(
            yearId = year.id,
            year = year.year,
            days = dayCalcs,
            halfBags = halfCalc,
            totalFullBags = totalFullBags,
            totalHalfBags = totalHalfBags,
            totalBagsWithHalf = totalBagsWithHalf,
            grandGrossWeightKg = round2(grandGrossBd.toDouble()),
            grandTareWeightKg = round2(grandTareBd.toDouble()),
            grandNetWeightKg = round2(grandNetBd.toDouble()),
            grandNetWeightQuintal = round2(grandNetQuintalBd.toDouble()),
            grandFinalPrice = applyMoneyRounding(grandPriceRaw, settings),
            grandFinalPriceExcelExact = applyMoneyRounding(excelExactRaw, settings),
            grandFinalPriceNetExact = applyMoneyRounding(netExactRaw, settings)
        )
    }

    const val HALF_FULL_SEPARATOR_KG = 50.0
    const val MAX_FULL_BAG_WEIGHT_KG = 100.0

    fun getSeparatorKg(settings: YearSettings): Double =
        settings.halfFullSeparatorKg.takeIf { it > 0.0 } ?: HALF_FULL_SEPARATOR_KG

    fun getMaxFullBagKg(settings: YearSettings): Double =
        settings.maxFullBagWeightKg.takeIf { it > 0.0 } ?: MAX_FULL_BAG_WEIGHT_KG

    fun getBagWarning(weightKg: Double, isHalfBag: Boolean, settings: YearSettings): BagWarning? {
        if (weightKg <= 0.0) {
            return BagWarning("Weight must be more than 0 kg", isSevere = true)
        }
        val maxFull = getMaxFullBagKg(settings)
        if (weightKg > maxFull) {
            return BagWarning("Exceeds max weight (${formatWeight(maxFull, true)} kg)", isSevere = true)
        }
        val tare = if (isHalfBag) settings.halfBagTareKg else settings.fullBagTareKg
        if (weightKg <= tare) {
            return BagWarning("Lighter than empty bag (${formatWeight(tare, true)} kg)", isSevere = true)
        }
        val separator = getSeparatorKg(settings)
        val sepLabel = formatWeight(separator, true)
        if (!isHalfBag && weightKg < separator) {
            return BagWarning("Under $sepLabel kg — use Half Bag?")
        }
        if (isHalfBag && weightKg >= separator) {
            return BagWarning("$sepLabel kg or more — use Full Bag?")
        }
        return null
    }

    fun parseBulkWeights(rawText: String): List<Double> {
        return rawText
            .split(Regex("[,;\\s\\n\\r\\t]+"))
            .mapNotNull { token ->
                val cleaned = token.trim().lowercase(Locale.US).removeSuffix("kg")
                cleaned.toDoubleOrNull()?.takeIf { it > 0.0 }
            }
    }

    fun formatRupees(amount: Double, wholeRupee: Boolean = false): String =
        (if (wholeRupee) rupeeWholeFormat.get() else rupeeExactFormat.get())!!.format(amount)

    fun formatWeight(kg: Double, trimTrailingZero: Boolean = false): String =
        (if (trimTrailingZero) weightTrimFormat.get() else weightExactFormat.get())!!.format(kg)

    /** Plain ungrouped numeric string for editable text fields. */
    fun formatInputWeight(kg: Double): String =
        BigDecimal.valueOf(kg).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

    fun formatQuintal(quintal: Double): String =
        quintalFormat.get()!!.format(quintal)

    fun formatCurrentDateLabel(
        existingLabels: List<String> = emptyList(),
        timestampMillis: Long = System.currentTimeMillis()
    ): String {
        val base = dayLabelFormat.get()!!.format(java.util.Date(timestampMillis))
        if (existingLabels.none { it.equals(base, ignoreCase = true) }) {
            return base
        }
        var suffix = 2
        while (existingLabels.any { it.equals("$base ($suffix)", ignoreCase = true) }) {
            suffix++
        }
        return "$base ($suffix)"
    }

    fun buildShareSummary(year: HarvestYear, calc: YearCalculation): String {
        val whole = year.settings.roundToWholeRupee
        return buildString {
            appendLine("Areca Harvest Summary — ${year.displayTitle}")
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            calc.days.forEach { d ->
                val halfText = if (d.halfBagCount > 0) " + ${d.halfBagCount} half" else ""
                appendLine("${d.label}: ${d.fullBagCount} full$halfText")
                appendLine("  Gross: ${formatWeight(d.grossWeightKg)} kg | Bag wt: -${formatWeight(d.appliedTareWeightKg)} kg")
                appendLine("  Net: ${formatWeight(d.netWeightKg)} kg (${formatQuintal(d.netWeightQuintal)} qtl) → ${formatRupees(d.finalPrice, whole)}")
                appendLine()
            }
            appendLine("━━━━━━━━━━━━━━━━━━━━")
            appendLine("Total Bags: ${calc.totalBagsWithHalf} (${calc.totalFullBags} full · ${calc.totalHalfBags} half)")
            appendLine("Grand Net Weight: ${formatWeight(calc.grandNetWeightKg)} kg (${formatQuintal(calc.grandNetWeightQuintal)} qtl)")
            appendLine("FINAL PRICE: ${formatRupees(calc.grandFinalPrice, whole)}")
        }
    }
}
