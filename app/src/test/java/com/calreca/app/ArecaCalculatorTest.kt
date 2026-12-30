package com.calreca.app

import com.calreca.app.data.SampleData
import com.calreca.app.domain.calculator.ArecaCalculator
import com.calreca.app.domain.model.BagEntry
import com.calreca.app.domain.model.HarvestDay
import com.calreca.app.domain.model.HarvestYear
import com.calreca.app.domain.model.YearSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArecaCalculatorTest {

    @Test
    fun `matches Areca2025 xlsx in legacy Excel mode`() {
        val base = SampleData.createAreca2025Year()
        val excelMode = base.copy(settings = base.settings.copy(deductHalfBagTare = false))
        val calc = ArecaCalculator.calculateYear(excelMode)

        assertEquals(24, calc.days[0].fullBagCount)
        assertEquals(0, calc.days[0].halfBagCount)
        assertEquals(1866.0, calc.days[0].grossWeightKg, 0.001)
        assertEquals(48.0, calc.days[0].appliedTareWeightKg, 0.001)
        assertEquals(1818.0, calc.days[0].netWeightKg, 0.001)
        assertEquals(18.18, calc.days[0].netWeightQuintal, 0.001)
        assertEquals(111807.0, calc.days[0].finalPrice, 0.001)

        assertEquals(45, calc.days[1].fullBagCount)
        assertEquals(2, calc.days[1].halfBagCount)
        assertEquals(3571.0, calc.days[1].grossWeightKg, 0.001) // 3508 + 63
        assertEquals(90.0, calc.days[1].appliedTareWeightKg, 0.001) // Excel mode skips half tare
        assertEquals(3481.0, calc.days[1].netWeightKg, 0.001) // 3418 + 63

        assertEquals(69, calc.totalFullBags)
        assertEquals(2, calc.totalHalfBags)
        assertEquals(71, calc.totalBagsWithHalf)
        assertEquals(5299.0, calc.grandNetWeightKg, 0.001)
        assertEquals(52.99, calc.grandNetWeightQuintal, 0.001)
        assertEquals(325888.50, calc.grandFinalPrice, 0.001)
    }

    @Test
    fun `deducts half bag tare weight in accurate mode`() {
        val accurate = SampleData.createAreca2025Year()
        val calc = ArecaCalculator.calculateYear(accurate)

        assertEquals(63.0, calc.halfBags.grossWeightKg, 0.001)
        assertEquals(2.0, calc.halfBags.totalTareWeightKg, 0.001)
        assertEquals(61.0, calc.halfBags.appliedWeightKg, 0.001)
        assertEquals(5297.0, calc.grandNetWeightKg, 0.001)
        assertEquals(52.97, calc.grandNetWeightQuintal, 0.001)
        assertEquals(325765.50, calc.grandFinalPrice, 0.001)
        assertEquals(325888.50, calc.grandFinalPriceExcelExact, 0.001)
    }

    @Test
    fun `respects per day custom rate override`() {
        val year = HarvestYear(
            year = 2026,
            settings = YearSettings(fullBagTareKg = 2.0, ratePerQuintal = 6000.0),
            days = listOf(
                HarvestDay(
                    label = "Day 1",
                    bags = listOf(BagEntry(weightKg = 102.0)), // net 100 kg = 1 qtl
                    ratePerQuintalOverride = 6500.0
                ),
                HarvestDay(
                    label = "Day 2",
                    bags = listOf(BagEntry(weightKg = 102.0)) // net 100 kg = 1 qtl at 6000
                )
            )
        )
        val calc = ArecaCalculator.calculateYear(year)
        assertEquals(6500.0, calc.days[0].finalPrice, 0.001)
        assertEquals(6000.0, calc.days[1].finalPrice, 0.001)
        assertEquals(12500.0, calc.grandFinalPrice, 0.001)
    }

    @Test
    fun `clamps net weight at zero and ignores non positive bags`() {
        val year = HarvestYear(
            year = 2026,
            settings = YearSettings(fullBagTareKg = 5.0, ratePerQuintal = 5000.0),
            days = listOf(
                HarvestDay(
                    label = "Day 1",
                    bags = listOf(
                        BagEntry(weightKg = 0.0),
                        BagEntry(weightKg = -10.0),
                        BagEntry(weightKg = 2.0) // lighter than 5kg tare
                    )
                )
            )
        )
        val calc = ArecaCalculator.calculateYear(year)
        assertEquals(1, calc.totalFullBags)
        assertEquals(0.0, calc.grandNetWeightKg, 0.001)
        assertEquals(0.0, calc.grandFinalPrice, 0.001)
    }

    @Test
    fun `parses bulk weights and detects outliers`() {
        val parsed = ArecaCalculator.parseBulkWeights("72, 80 89\n73kg; -5; 0; abc; 76.5")
        assertEquals(listOf(72.0, 80.0, 89.0, 73.0, 76.5), parsed)

        val settings = YearSettings(fullBagTareKg = 2.0)
        assertNull(ArecaCalculator.getBagWarning(75.0, isHalfBag = false, settings = settings))
        assertNull(ArecaCalculator.getBagWarning(35.0, isHalfBag = true, settings = settings))
        assertNotNull(ArecaCalculator.getBagWarning(15.0, isHalfBag = false, settings = settings))
        assertNotNull(ArecaCalculator.getBagWarning(55.0, isHalfBag = true, settings = settings))
        assertNotNull(ArecaCalculator.getBagWarning(1.5, isHalfBag = false, settings = settings))
        assertTrue(ArecaCalculator.getBagWarning(1.5, isHalfBag = false, settings = settings)!!.isSevere)
    }
}
