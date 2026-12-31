package com.calreca.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calreca.app.domain.calculator.ArecaCalculator
import com.calreca.app.domain.model.HarvestYear
import com.calreca.app.ui.components.expressiveSegmentShape

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun YearStatsScreen(
    year: HarvestYear,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val calc = remember(year) { ArecaCalculator.calculateYear(year) }
    val whole = year.settings.roundToWholeRupee

    val fullWeights = remember(year) {
        year.days.flatMap { d -> d.bags.filter { !it.isHalfBag && it.weightKg > 0.0 }.map { it.weightKg } }
    }
    val halfWeights = remember(year) {
        year.days.flatMap { d -> d.bags.filter { it.isHalfBag && it.weightKg > 0.0 }.map { it.weightKg } }
    }
    val avgFullKg = if (fullWeights.isNotEmpty()) fullWeights.average() else 0.0
    val avgHalfKg = if (halfWeights.isNotEmpty()) halfWeights.average() else 0.0
    val activeDayCount = calc.days.count { it.totalBagCount > 0 }.coerceAtLeast(1)
    val avgNetPerDayKg = if (calc.totalBagsWithHalf > 0) calc.grandNetWeightKg / activeDayCount else 0.0
    val avgValuePerDay = if (calc.totalBagsWithHalf > 0) calc.grandFinalPrice / activeDayCount else 0.0

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Pinned Header (matches all screens)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back"
                )
            }
            Text(
                text = year.displayTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomInset + 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

        // Year Total Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                val content = MaterialTheme.colorScheme.onPrimaryContainer
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Grand Total",
                            style = MaterialTheme.typography.labelMedium,
                            color = content.copy(alpha = 0.78f)
                        )
                        Text(
                            text = ArecaCalculator.formatRupees(calc.grandFinalPrice, whole),
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = content
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatMetric("Gross", "${ArecaCalculator.formatWeight(calc.grandGrossWeightKg, true)} kg", content)
                        val tareText = if (calc.grandTareWeightKg > 0.0) {
                            "-${ArecaCalculator.formatWeight(calc.grandTareWeightKg, true)} kg"
                        } else "0 kg"
                        StatMetric("Bag wt", tareText, content)
                        StatMetric("Net", "${ArecaCalculator.formatWeight(calc.grandNetWeightKg, true)} kg", content)
                        StatMetric("Quintals", ArecaCalculator.formatQuintal(calc.grandNetWeightQuintal), content)
                    }

                    val bagLabel = if (calc.totalBagsWithHalf == 1) "1 bag" else "${calc.totalBagsWithHalf} bags"
                    val dayLabel = if (calc.days.size == 1) "1 day" else "${calc.days.size} days"
                    Text(
                        text = "$bagLabel (${calc.totalFullBags} full · ${calc.totalHalfBags} half) across $dayLabel",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = content.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // Averages Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Averages",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AverageCard(
                        label = "Avg full bag",
                        value = "${ArecaCalculator.formatWeight(avgFullKg, true)} kg",
                        modifier = Modifier.weight(1f)
                    )
                    AverageCard(
                        label = "Avg half bag",
                        value = "${ArecaCalculator.formatWeight(avgHalfKg, true)} kg",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AverageCard(
                        label = "Avg net / day",
                        value = "${ArecaCalculator.formatWeight(avgNetPerDayKg, true)} kg",
                        modifier = Modifier.weight(1f)
                    )
                    AverageCard(
                        label = "Avg value / day",
                        value = ArecaCalculator.formatRupees(avgValuePerDay, whole),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Day-by-Day Breakdown
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "By Day",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                if (calc.days.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        Text(
                            text = "No days recorded yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        calc.days.forEachIndexed { index, day ->
                            val rawBags = year.days.find { it.id == day.dayId }?.bags.orEmpty()
                            val shape = expressiveSegmentShape(index, calc.days.size)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = shape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = day.label,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${day.fullBagCount} full · ${day.halfBagCount} half",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = ArecaCalculator.formatRupees(day.finalPrice, whole),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    if (rawBags.isNotEmpty()) {
                                        FlowRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            rawBags.forEach { bag ->
                                                Surface(
                                                    color = if (bag.isHalfBag) {
                                                        MaterialTheme.colorScheme.secondaryContainer
                                                    } else {
                                                        MaterialTheme.colorScheme.surfaceContainerLow
                                                    },
                                                    shape = RoundedCornerShape(10.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            text = ArecaCalculator.formatWeight(bag.weightKg, true),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (bag.isHalfBag) {
                                                                MaterialTheme.colorScheme.onSecondaryContainer
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurface
                                                            }
                                                        )
                                                        if (bag.isHalfBag) {
                                                            Text(
                                                                text = "H",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = MaterialTheme.colorScheme.onSecondaryContainer
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Gross ${ArecaCalculator.formatWeight(day.grossWeightKg, true)} kg",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Bag wt -${ArecaCalculator.formatWeight(day.appliedTareWeightKg, true)} kg",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Net ${ArecaCalculator.formatWeight(day.netWeightKg, true)} kg",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun StatMetric(label: String, value: String, color: Color) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color.copy(alpha = 0.78f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
    }
}

@Composable
private fun AverageCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
