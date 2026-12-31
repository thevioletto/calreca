package com.calreca.app

import com.calreca.app.data.CalrecaBackupCodec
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
        assertEquals(1, calc.days[0].halfBagCount)
        assertEquals(1911.0, calc.days[0].grossWeightKg, 0.001) // 1866 + 45
        assertEquals(48.0, calc.days[0].appliedTareWeightKg, 0.001)
        assertEquals(1863.0, calc.days[0].netWeightKg, 0.001) // 1818 + 45
        assertEquals(18.63, calc.days[0].netWeightQuintal, 0.001)
        assertEquals(114574.50, calc.days[0].finalPrice, 0.001)

        assertEquals(45, calc.days[1].fullBagCount)
        assertEquals(1, calc.days[1].halfBagCount)
        assertEquals(3526.0, calc.days[1].grossWeightKg, 0.001) // 3508 + 18
        assertEquals(90.0, calc.days[1].appliedTareWeightKg, 0.001) // Excel mode skips half tare
        assertEquals(3436.0, calc.days[1].netWeightKg, 0.001) // 3418 + 18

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

    @Test
    fun `respects configurable separator and max full bag weight`() {
        val settings = YearSettings(
            fullBagTareKg = 2.0,
            halfBagTareKg = 1.0,
            halfFullSeparatorKg = 45.0,
            maxFullBagWeightKg = 95.0
        )
        assertNull(ArecaCalculator.getBagWarning(45.0, isHalfBag = false, settings = settings))
        assertNull(ArecaCalculator.getBagWarning(44.0, isHalfBag = true, settings = settings))
        assertNotNull(ArecaCalculator.getBagWarning(44.0, isHalfBag = false, settings = settings))
        assertNotNull(ArecaCalculator.getBagWarning(45.0, isHalfBag = true, settings = settings))

        val overMax = ArecaCalculator.getBagWarning(96.0, isHalfBag = false, settings = settings)
        assertNotNull(overMax)
        assertTrue(overMax!!.isSevere)
    }

    @Test
    fun `encodes and decodes json backup with recalculated totals`() {
        val original = HarvestYear(
            year = 2026,
            title = "Areca 2026",
            settings = YearSettings(
                fullBagTareKg = 2.0,
                halfBagTareKg = 1.0,
                ratePerQuintal = 6000.0,
                halfFullSeparatorKg = 50.0,
                maxFullBagWeightKg = 100.0
            ),
            days = listOf(
                HarvestDay(
                    label = "Day 1",
                    bags = listOf(
                        BagEntry(weightKg = 82.0, isHalfBag = false),
                        BagEntry(weightKg = 31.0, isHalfBag = true)
                    )
                )
            )
        )

        val encoded = CalrecaBackupCodec.encode(listOf(original))
        assertTrue(encoded.contains("calreca-backup"))
        assertTrue(encoded.contains("\"schemaVersion\": 1"))

        val decoded = CalrecaBackupCodec.decode(encoded).getOrThrow()
        assertEquals(1, decoded.years.size)

        val origCalc = ArecaCalculator.calculateYear(original)
        val restoredCalc = ArecaCalculator.calculateYear(decoded.years.first())
        assertEquals(origCalc.grandNetWeightKg, restoredCalc.grandNetWeightKg, 0.001)
        assertEquals(origCalc.grandFinalPrice, restoredCalc.grandFinalPrice, 0.001)
    }

    @Test
    fun `backup decode rejects empty invalid wrong version and empty years`() {
        assertTrue(CalrecaBackupCodec.decode("").isFailure)
        assertTrue(CalrecaBackupCodec.decode("   ").isFailure)
        assertTrue(CalrecaBackupCodec.decode("{not json").isFailure)
        assertTrue(
            CalrecaBackupCodec.decode(
                """{"format":"other","schemaVersion":1,"years":[]}"""
            ).isFailure
        )
        assertTrue(
            CalrecaBackupCodec.decode(
                """{"format":"calreca-backup","schemaVersion":99,"years":[{"year":2026}]}"""
            ).isFailure
        )
    }

    @Test
    fun `backup decode sanitizes settings folds legacy half bags and drops non positive bags`() {
        val raw = """
            {
              "format": "calreca-backup",
              "schemaVersion": 1,
              "unknownFutureField": "ignored",
              "years": [
                {
                  "id": "",
                  "year": 2025,
                  "title": "",
                  "settings": {
                    "fullBagTareKg": -2.0,
                    "halfBagTareKg": -1.0,
                    "ratePerQuintal": -500.0,
                    "kgPerQuintal": 0.0,
                    "halfFullSeparatorKg": 0.0,
                    "maxFullBagWeightKg": -10.0
                  },
                  "days": [],
                  "halfBags": [
                    { "id": "", "weightKg": 35.5, "isHalfBag": true },
                    { "id": "bad", "weightKg": 0.0, "isHalfBag": true },
                    { "id": "neg", "weightKg": -5.0, "isHalfBag": true }
                  ]
                }
              ]
            }
        """.trimIndent()

        val decoded = CalrecaBackupCodec.decode(raw).getOrThrow()
        assertEquals(1, decoded.years.size)

        val year = decoded.years.first()
        assertTrue(year.id.isNotBlank())
        assertEquals("Areca 2025", year.title)
        assertEquals(0.0, year.settings.fullBagTareKg, 0.001)
        assertEquals(0.0, year.settings.halfBagTareKg, 0.001)
        assertEquals(0.0, year.settings.ratePerQuintal, 0.001)
        assertEquals(100.0, year.settings.kgPerQuintal, 0.001)
        assertEquals(50.0, year.settings.halfFullSeparatorKg, 0.001)
        assertEquals(100.0, year.settings.maxFullBagWeightKg, 0.001)

        // Legacy halfBags folded into generated Day 1; 0 and negative bags stripped
        assertEquals(1, year.days.size)
        assertTrue(year.halfBags.isEmpty())
        assertEquals(1, year.days[0].bags.size)
        assertEquals(35.5, year.days[0].bags[0].weightKg, 0.001)
        assertTrue(year.days[0].bags[0].isHalfBag)
        assertTrue(year.days[0].bags[0].id.isNotBlank())
    }

    @Test
    fun `backup handles multi year round trip independently`() {
        val y2024 = HarvestYear(
            year = 2024,
            settings = YearSettings(fullBagTareKg = 2.5, halfBagTareKg = 1.0, ratePerQuintal = 5500.0),
            days = listOf(HarvestDay(label = "Day 1", bags = listOf(BagEntry(weightKg = 72.5, isHalfBag = false))))
        )
        val y2025 = HarvestYear(
            year = 2025,
            settings = YearSettings(fullBagTareKg = 2.0, halfBagTareKg = 1.0, ratePerQuintal = 6150.0, roundToWholeRupee = true),
            days = listOf(HarvestDay(label = "Day 1", bags = listOf(BagEntry(weightKg = 41.0, isHalfBag = true))))
        )

        val multiJson = CalrecaBackupCodec.encode(listOf(y2024, y2025))
        val decodedMulti = CalrecaBackupCodec.decode(multiJson).getOrThrow()
        assertEquals(2, decodedMulti.years.size)

        val singleJson = CalrecaBackupCodec.encode(listOf(y2025))
        val decodedSingle = CalrecaBackupCodec.decode(singleJson).getOrThrow()
        assertEquals(1, decodedSingle.years.size)
        assertEquals(2025, decodedSingle.years.first().year)
        assertEquals(
            ArecaCalculator.calculateYear(y2025).grandFinalPrice,
            ArecaCalculator.calculateYear(decodedSingle.years.first()).grandFinalPrice,
            0.001
        )
    }

    @Test
    fun `enforces exact separator and max weight boundaries`() {
        val settings = YearSettings(
            fullBagTareKg = 2.0,
            halfBagTareKg = 1.0,
            halfFullSeparatorKg = 50.0,
            maxFullBagWeightKg = 100.0
        )
        assertNull(ArecaCalculator.getBagWarning(50.0, isHalfBag = false, settings = settings))
        assertNotNull(ArecaCalculator.getBagWarning(49.5, isHalfBag = false, settings = settings))
        assertNull(ArecaCalculator.getBagWarning(49.5, isHalfBag = true, settings = settings))
        assertNotNull(ArecaCalculator.getBagWarning(50.0, isHalfBag = true, settings = settings))
        assertNull(ArecaCalculator.getBagWarning(100.0, isHalfBag = false, settings = settings))
        assertTrue(ArecaCalculator.getBagWarning(100.01, isHalfBag = false, settings = settings)!!.isSevere)
    }

    @Test
    fun `formats current date labels and avoids duplicates`() {
        val first = ArecaCalculator.formatCurrentDateLabel(existingLabels = emptyList(), timestampMillis = 1798717000000L)
        assertTrue(first.isNotBlank())
        val second = ArecaCalculator.formatCurrentDateLabel(existingLabels = listOf(first), timestampMillis = 1798717000000L)
        assertEquals("$first (2)", second)
        val third = ArecaCalculator.formatCurrentDateLabel(existingLabels = listOf(first, second), timestampMillis = 1798717000000L)
        assertEquals("$first (3)", third)
    }
}
