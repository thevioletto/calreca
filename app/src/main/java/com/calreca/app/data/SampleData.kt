package com.calreca.app.data

import com.calreca.app.domain.model.BagEntry
import com.calreca.app.domain.model.CalrecaStore
import com.calreca.app.domain.model.HarvestDay
import com.calreca.app.domain.model.HarvestYear
import com.calreca.app.domain.model.YearSettings

object SampleData {

    /**
     * Actual Areca 2025 harvest data:
     * - Day 1: 24 full bags (tare 2 kg each)
     * - Day 2: 45 full bags (tare 2 kg each) + 2 half bags (45, 18; tare 1 kg each)
     * - Rate: ₹ 6,150/quintal
     */
    fun createAreca2025Year(): HarvestYear {
        val day1Weights = listOf(
            72, 80, 89, 73, 76, 71, 77, 81, 83, 77, 81, 79,
            75, 85, 75, 75, 80, 81, 79, 72, 78, 67, 84, 76
        )
        val day2Weights = listOf(
            76, 77, 72, 71, 88, 75, 83, 85, 76, 72, 80, 73, 76, 78, 75,
            75, 73, 75, 78, 82, 72, 84, 82, 79, 76, 75, 73, 81, 77, 86,
            80, 76, 74, 73, 74, 77, 86, 78, 74, 85, 75, 82, 84, 86, 79
        )
        val day1HalfWeights = listOf(45)
        val day2HalfWeights = listOf(18)

        val day1Bags = day1Weights.mapIndexed { idx, w ->
            BagEntry(id = "d1-$idx", weightKg = w.toDouble(), isHalfBag = false)
        } + day1HalfWeights.mapIndexed { idx, w ->
            BagEntry(id = "d1-h-$idx", weightKg = w.toDouble(), isHalfBag = true)
        }

        val day2Bags = day2Weights.mapIndexed { idx, w ->
            BagEntry(id = "d2-$idx", weightKg = w.toDouble(), isHalfBag = false)
        } + day2HalfWeights.mapIndexed { idx, w ->
            BagEntry(id = "d2-h-$idx", weightKg = w.toDouble(), isHalfBag = true)
        }

        return HarvestYear(
            id = "year-2025",
            year = 2025,
            title = "Areca 2025",
            notes = "",
            settings = YearSettings(
                fullBagTareKg = 2.0,
                halfBagTareKg = 1.0,
                ratePerQuintal = 6150.0,
                kgPerQuintal = 100.0,
                deductHalfBagTare = true
            ),
            days = listOf(
                HarvestDay(
                    id = "day-2025-1",
                    label = "Day 1",
                    bags = day1Bags
                ),
                HarvestDay(
                    id = "day-2025-2",
                    label = "Day 2",
                    bags = day2Bags
                )
            ),
            halfBags = emptyList()
        )
    }

    fun createInitialStore(): CalrecaStore {
        val year2025 = createAreca2025Year()
        return CalrecaStore(
            years = listOf(year2025),
            activeYearId = year2025.id
        )
    }
}
