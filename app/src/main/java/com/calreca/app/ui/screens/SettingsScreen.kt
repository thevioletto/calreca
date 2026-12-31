package com.calreca.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.calreca.app.BuildConfig
import com.calreca.app.R
import com.calreca.app.domain.calculator.ArecaCalculator
import com.calreca.app.domain.calculator.YearCalculation
import com.calreca.app.domain.model.AppPreferences
import com.calreca.app.domain.model.HarvestYear
import com.calreca.app.domain.model.TextScaleOption
import com.calreca.app.domain.model.ThemeModeOption
import com.calreca.app.domain.model.YearSettings
import com.calreca.app.ui.components.ExpressiveConnectedToggleGroup
import com.calreca.app.ui.components.expressiveSegmentShape
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private sealed interface RecalcDialogState {
    data class Confirm(
        val message: String,
        val beforeTotal: Double,
        val afterTotal: Double,
        val applyChange: () -> Unit
    ) : RecalcDialogState

    data object Calculating : RecalcDialogState
    data class Result(val beforeTotal: Double, val afterTotal: Double) : RecalcDialogState
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    year: HarvestYear,
    calculation: YearCalculation,
    preferences: AppPreferences,
    onOpenYears: () -> Unit,
    onExportAllYears: () -> Unit,
    onExportCurrentYear: () -> Unit,
    onImportBackup: () -> Unit,
    onUpdateYearSettings: ((YearSettings) -> YearSettings) -> Unit,
    onUpdateSeparatorAndReclassify: (Double) -> Unit,
    onSetTextScale: (TextScaleOption) -> Unit,
    onSetThemeMode: (ThemeModeOption) -> Unit,
    onSetUseDynamicColor: (Boolean) -> Unit,
    onSetHapticFeedback: (Boolean) -> Unit,
    onSetUseBuiltInKeypad: (Boolean) -> Unit,
    onSetUseExpressiveNav: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = year.settings
    var fullTareText by remember(year.id) { mutableStateOf(ArecaCalculator.formatInputWeight(s.fullBagTareKg)) }
    var halfTareText by remember(year.id) { mutableStateOf(ArecaCalculator.formatInputWeight(s.halfBagTareKg)) }
    var separatorText by remember(year.id) { mutableStateOf(ArecaCalculator.formatInputWeight(ArecaCalculator.getSeparatorKg(s))) }
    var maxFullText by remember(year.id) { mutableStateOf(ArecaCalculator.formatInputWeight(ArecaCalculator.getMaxFullBagKg(s))) }
    var rateText by remember(year.id) { mutableStateOf(ArecaCalculator.formatInputWeight(s.ratePerQuintal)) }
    var recalcDialog by remember { mutableStateOf<RecalcDialogState?>(null) }
    val scope = rememberCoroutineScope()

    val setBlur = com.calreca.app.ui.components.LocalSetBackdropBlur.current
    androidx.compose.runtime.DisposableEffect(recalcDialog) {
        val open = recalcDialog != null
        setBlur(open)
        onDispose { if (open) setBlur(false) }
    }

    fun requestRecalc(
        message: String,
        newSettings: YearSettings,
        previewYear: HarvestYear = year.copy(settings = newSettings),
        applyAction: () -> Unit = { onUpdateYearSettings { newSettings } },
        onApplied: () -> Unit = {}
    ) {
        val before = calculation.grandFinalPrice
        val preview = ArecaCalculator.calculateYear(previewYear).grandFinalPrice
        recalcDialog = RecalcDialogState.Confirm(
            message = message,
            beforeTotal = before,
            afterTotal = preview,
            applyChange = {
                applyAction()
                onApplied()
            }
        )
    }

    LaunchedEffect(s.fullBagTareKg) {
        if (fullTareText.toDoubleOrNull() != s.fullBagTareKg) {
            fullTareText = ArecaCalculator.formatInputWeight(s.fullBagTareKg)
        }
    }
    LaunchedEffect(s.halfBagTareKg) {
        if (halfTareText.toDoubleOrNull() != s.halfBagTareKg) {
            halfTareText = ArecaCalculator.formatInputWeight(s.halfBagTareKg)
        }
    }
    LaunchedEffect(s.ratePerQuintal) {
        if (rateText.toDoubleOrNull() != s.ratePerQuintal) {
            rateText = ArecaCalculator.formatInputWeight(s.ratePerQuintal)
        }
    }
    LaunchedEffect(s.halfFullSeparatorKg) {
        if (separatorText.toDoubleOrNull() != s.halfFullSeparatorKg) {
            separatorText = ArecaCalculator.formatInputWeight(ArecaCalculator.getSeparatorKg(s))
        }
    }
    LaunchedEffect(s.maxFullBagWeightKg) {
        if (maxFullText.toDoubleOrNull() != s.maxFullBagWeightKg) {
            maxFullText = ArecaCalculator.formatInputWeight(ArecaCalculator.getMaxFullBagKg(s))
        }
    }

    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Pinned header (matches all screens)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomInset + 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

        item {
            val uriHandler = LocalUriHandler.current
            val versionLabel = if (BuildConfig.DEBUG) {
                "v${BuildConfig.VERSION_NAME} (Debug)"
            } else {
                "v${BuildConfig.VERSION_NAME}"
            }
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(72.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_scale_rounded_filled),
                                contentDescription = "Calreca icon",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                    Text(
                        text = "Calreca",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val creditText = buildAnnotatedString {
                        append("Made with ❤️ using Material 3 Expressive and Jetpack Compose by ")
                        withStyle(
                            SpanStyle(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = TextDecoration.Underline
                            )
                        ) {
                            append("Manju Madhav")
                        }
                    }
                    Text(
                        text = creditText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { uriHandler.openUri("https://github.com/thevioletto") }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = CircleShape
                    ) {
                        Text(
                            text = versionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Active year selector card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onOpenYears),
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(24.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_calendar_month_rounded_filled),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = year.displayTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "Changes apply only to this year",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                    Text(
                        text = "Switch",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }

        // Segmented Group 1: Year Rules (7 items, ordered by workflow)
        item {
            val sepVal = ArecaCalculator.getSeparatorKg(s)
            val sepLabel = ArecaCalculator.formatWeight(sepVal, true)
            val maxFullVal = ArecaCalculator.getMaxFullBagKg(s)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupLabel("Year Rules (${year.year})")
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    // 1. Rate per quintal
                    val pendingRate = rateText.toDoubleOrNull()
                    val rateDirty = pendingRate != null && pendingRate > 0.0 &&
                        kotlin.math.abs(pendingRate - s.ratePerQuintal) > 0.001
                    SegmentCard(shape = expressiveSegmentShape(0, 7)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Rate per quintal", style = MaterialTheme.typography.titleSmall)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = rateText,
                                    onValueChange = { v ->
                                        if (v.isEmpty() || v.matches(Regex("^\\d{0,7}(\\.\\d{0,2})?$"))) {
                                            rateText = v
                                        }
                                    },
                                    prefix = { Text("₹ ") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                if (rateDirty) {
                                    FilledTonalButton(
                                        onClick = {
                                            requestRecalc(
                                                message = "This will change the rate to ${ArecaCalculator.formatRupees(pendingRate, s.roundToWholeRupee)} per quintal and recalculate every day in ${year.displayTitle}.",
                                                newSettings = s.copy(ratePerQuintal = pendingRate),
                                                onApplied = { rateText = ArecaCalculator.formatInputWeight(pendingRate) }
                                            )
                                        },
                                        shapes = ButtonDefaults.shapes()
                                    ) {
                                        Text("Apply")
                                    }
                                }
                            }
                        }
                    }

                    // 2. Full bag empty weight
                    val pendingFullKg = fullTareText.toDoubleOrNull()
                    val fullDirty = pendingFullKg != null && kotlin.math.abs(pendingFullKg - s.fullBagTareKg) > 0.001
                    SegmentCard(shape = expressiveSegmentShape(1, 7)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Full bag empty weight (≥ $sepLabel kg)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = fullTareText,
                                    onValueChange = { v ->
                                        if (v.isEmpty() || v.matches(Regex("^\\d{0,2}(\\.\\d{0,2})?$"))) {
                                            fullTareText = v
                                        }
                                    },
                                    suffix = { Text(" kg") },
                                    textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.End),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                if (fullDirty) {
                                    FilledTonalButton(
                                        onClick = {
                                            requestRecalc(
                                                message = "This will change full bag empty weight to ${ArecaCalculator.formatWeight(pendingFullKg, true)} kg and recalculate every day in ${year.displayTitle}.",
                                                newSettings = s.copy(fullBagTareKg = pendingFullKg),
                                                onApplied = { fullTareText = ArecaCalculator.formatInputWeight(pendingFullKg) }
                                            )
                                        },
                                        shapes = ButtonDefaults.shapes()
                                    ) {
                                        Text("Apply")
                                    }
                                }
                            }
                            ExpressiveConnectedToggleGroup(
                                options = listOf(1.0, 1.5, 2.0, 2.5, 3.0),
                                selected = s.fullBagTareKg,
                                label = { ArecaCalculator.formatWeight(it, true) },
                                onSelect = { kg ->
                                    requestRecalc(
                                        message = "This will change full bag empty weight to ${ArecaCalculator.formatWeight(kg, true)} kg and recalculate every day in ${year.displayTitle}.",
                                        newSettings = s.copy(fullBagTareKg = kg),
                                        onApplied = { fullTareText = ArecaCalculator.formatInputWeight(kg) }
                                    )
                                }
                            )
                        }
                    }

                    // 3. Half bag empty weight
                    val pendingHalfKg = halfTareText.toDoubleOrNull()
                    val halfDirty = pendingHalfKg != null && kotlin.math.abs(pendingHalfKg - s.halfBagTareKg) > 0.001
                    SegmentCard(shape = expressiveSegmentShape(2, 7)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Half bag empty weight (< $sepLabel kg)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = halfTareText,
                                    onValueChange = { v ->
                                        if (v.isEmpty() || v.matches(Regex("^\\d{0,2}(\\.\\d{0,2})?$"))) {
                                            halfTareText = v
                                        }
                                    },
                                    suffix = { Text(" kg") },
                                    textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.End),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                if (halfDirty) {
                                    FilledTonalButton(
                                        onClick = {
                                            requestRecalc(
                                                message = "This will change half bag empty weight to ${ArecaCalculator.formatWeight(pendingHalfKg, true)} kg and recalculate every day in ${year.displayTitle}.",
                                                newSettings = s.copy(halfBagTareKg = pendingHalfKg),
                                                onApplied = { halfTareText = ArecaCalculator.formatInputWeight(pendingHalfKg) }
                                            )
                                        },
                                        shapes = ButtonDefaults.shapes()
                                    ) {
                                        Text("Apply")
                                    }
                                }
                            }
                            ExpressiveConnectedToggleGroup(
                                options = listOf(0.5, 1.0, 1.5, 2.0),
                                selected = s.halfBagTareKg,
                                label = { "${ArecaCalculator.formatWeight(it, true)} kg" },
                                onSelect = { kg ->
                                    requestRecalc(
                                        message = "This will change half bag empty weight to ${ArecaCalculator.formatWeight(kg, true)} kg and recalculate every day in ${year.displayTitle}.",
                                        newSettings = s.copy(halfBagTareKg = kg),
                                        onApplied = { halfTareText = ArecaCalculator.formatInputWeight(kg) }
                                    )
                                }
                            )
                        }
                    }

                    // 4. Subtract empty bag weight on half bags
                    SegmentCard(
                        shape = expressiveSegmentShape(3, 7),
                        onClick = {
                            val target = !s.deductHalfBagTare
                            val action = if (target) "subtract" else "stop subtracting"
                            requestRecalc(
                                message = "This will $action empty bag weight from half bags and recalculate every day in ${year.displayTitle}.",
                                newSettings = s.copy(deductHalfBagTare = target)
                            )
                        }
                    ) {
                        val halfTare = ArecaCalculator.formatWeight(s.halfBagTareKg, true)
                        ToggleRowContent(
                            title = "Subtract half bag empty weight",
                            subtitle = "Removes $halfTare kg from each half bag before pricing",
                            checked = s.deductHalfBagTare,
                            onCheckedChange = { target ->
                                val action = if (target) "subtract" else "stop subtracting"
                                requestRecalc(
                                    message = "This will $action empty bag weight from half bags and recalculate every day in ${year.displayTitle}.",
                                    newSettings = s.copy(deductHalfBagTare = target)
                                )
                            }
                        )
                    }

                    // 5. Half & full bag separator
                    val pendingSepKg = separatorText.toDoubleOrNull()
                    val sepDirty = pendingSepKg != null && pendingSepKg > 0.0 && pendingSepKg < maxFullVal &&
                        kotlin.math.abs(pendingSepKg - sepVal) > 0.001
                    SegmentCard(shape = expressiveSegmentShape(4, 7)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Half & full bag separator",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Bags below this weight are treated as half bags",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = separatorText,
                                    onValueChange = { v ->
                                        if (v.isEmpty() || v.matches(Regex("^\\d{0,3}(\\.\\d{0,2})?$"))) {
                                            separatorText = v
                                        }
                                    },
                                    suffix = { Text(" kg") },
                                    textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.End),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                if (sepDirty) {
                                    FilledTonalButton(
                                        onClick = {
                                            val reclassifiedYear = year.copy(
                                                settings = s.copy(halfFullSeparatorKg = pendingSepKg),
                                                days = year.days.map { d ->
                                                    d.copy(
                                                        bags = d.bags.map { b ->
                                                            b.copy(isHalfBag = b.weightKg < pendingSepKg)
                                                        }
                                                    )
                                                }
                                            )
                                            val nextSepLabel = ArecaCalculator.formatWeight(pendingSepKg, true)
                                            requestRecalc(
                                                message = "This will change the separator to $nextSepLabel kg, re-sort every existing bag into Full (≥ $nextSepLabel kg) or Half (< $nextSepLabel kg), and recalculate ${year.displayTitle}.",
                                                newSettings = s.copy(halfFullSeparatorKg = pendingSepKg),
                                                previewYear = reclassifiedYear,
                                                applyAction = { onUpdateSeparatorAndReclassify(pendingSepKg) },
                                                onApplied = { separatorText = ArecaCalculator.formatInputWeight(pendingSepKg) }
                                            )
                                        },
                                        shapes = ButtonDefaults.shapes()
                                    ) {
                                        Text("Apply")
                                    }
                                }
                            }
                        }
                    }

                    // 6. Max full bag weight
                    val pendingMaxKg = maxFullText.toDoubleOrNull()
                    val maxDirty = pendingMaxKg != null && pendingMaxKg > sepVal &&
                        kotlin.math.abs(pendingMaxKg - maxFullVal) > 0.001
                    SegmentCard(shape = expressiveSegmentShape(5, 7)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Max full bag weight",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Blocks adding or pasting bags heavier than this",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = maxFullText,
                                    onValueChange = { v ->
                                        if (v.isEmpty() || v.matches(Regex("^\\d{0,3}(\\.\\d{0,2})?$"))) {
                                            maxFullText = v
                                        }
                                    },
                                    suffix = { Text(" kg") },
                                    textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.End),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                if (maxDirty) {
                                    FilledTonalButton(
                                        onClick = {
                                            val overCount = year.days.sumOf { d -> d.bags.count { it.weightKg > pendingMaxKg } }
                                            val nextMaxLabel = ArecaCalculator.formatWeight(pendingMaxKg, true)
                                            val extraNote = if (overCount > 0) {
                                                " $overCount existing bag${if (overCount == 1) "" else "s"} exceed this limit and will be flagged."
                                            } else ""
                                            requestRecalc(
                                                message = "This will change the max full bag weight to $nextMaxLabel kg for ${year.displayTitle}.$extraNote",
                                                newSettings = s.copy(maxFullBagWeightKg = pendingMaxKg),
                                                onApplied = { maxFullText = ArecaCalculator.formatInputWeight(pendingMaxKg) }
                                            )
                                        },
                                        shapes = ButtonDefaults.shapes()
                                    ) {
                                        Text("Apply")
                                    }
                                }
                            }
                        }
                    }

                    // 7. Round to whole rupee
                    SegmentCard(
                        shape = expressiveSegmentShape(6, 7),
                        onClick = {
                            val target = !s.roundToWholeRupee
                            val action = if (target) "round totals to whole rupees" else "show paise in totals"
                            requestRecalc(
                                message = "This will $action and recalculate every day in ${year.displayTitle}.",
                                newSettings = s.copy(roundToWholeRupee = target)
                            )
                        }
                    ) {
                        ToggleRowContent(
                            title = "Round to whole rupee",
                            subtitle = "Hide paise for simpler totals",
                            checked = s.roundToWholeRupee,
                            onCheckedChange = { target ->
                                val action = if (target) "round totals to whole rupees" else "show paise in totals"
                                requestRecalc(
                                    message = "This will $action and recalculate every day in ${year.displayTitle}.",
                                    newSettings = s.copy(roundToWholeRupee = target)
                                )
                            }
                        )
                    }
                }
            }
        }

        // Segmented Group 2: Display & Comfort
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupLabel("Display & Comfort")
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    SegmentCard(shape = expressiveSegmentShape(0, 6)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Theme", style = MaterialTheme.typography.titleSmall)
                            ExpressiveConnectedToggleGroup(
                                options = ThemeModeOption.entries.toList(),
                                selected = preferences.themeMode,
                                label = { it.label },
                                onSelect = onSetThemeMode
                            )
                        }
                    }

                    SegmentCard(
                        shape = expressiveSegmentShape(1, 6),
                        onClick = { onSetUseDynamicColor(!preferences.useDynamicColor) }
                    ) {
                        ToggleRowContent(
                            title = "Wallpaper colors",
                            subtitle = "Material You dynamic palette",
                            checked = preferences.useDynamicColor,
                            onCheckedChange = onSetUseDynamicColor
                        )
                    }

                    SegmentCard(shape = expressiveSegmentShape(2, 6)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Text size", style = MaterialTheme.typography.titleSmall)
                            ExpressiveConnectedToggleGroup(
                                options = TextScaleOption.entries.toList(),
                                selected = preferences.textScale,
                                label = {
                                    when (it) {
                                        TextScaleOption.NORMAL -> "Normal"
                                        TextScaleOption.LARGE -> "Large"
                                        TextScaleOption.EXTRA_LARGE -> "X-Large"
                                    }
                                },
                                onSelect = onSetTextScale
                            )
                        }
                    }

                    SegmentCard(
                        shape = expressiveSegmentShape(3, 6),
                        onClick = { onSetUseExpressiveNav(!preferences.useExpressiveNav) }
                    ) {
                        ToggleRowContent(
                            title = "Expressive navigation",
                            subtitle = "Floating bubble bar instead of fixed bar",
                            checked = preferences.useExpressiveNav,
                            onCheckedChange = onSetUseExpressiveNav
                        )
                    }

                    SegmentCard(
                        shape = expressiveSegmentShape(4, 6),
                        onClick = { onSetUseBuiltInKeypad(!preferences.useBuiltInKeypad) }
                    ) {
                        ToggleRowContent(
                            title = "Built-in number pad",
                            subtitle = "Larger keys for weighing",
                            checked = preferences.useBuiltInKeypad,
                            onCheckedChange = onSetUseBuiltInKeypad
                        )
                    }

                    SegmentCard(
                        shape = expressiveSegmentShape(5, 6),
                        onClick = { onSetHapticFeedback(!preferences.hapticFeedback) }
                    ) {
                        ToggleRowContent(
                            title = "Touch vibration",
                            subtitle = "Subtle feedback on taps",
                            checked = preferences.hapticFeedback,
                            onCheckedChange = onSetHapticFeedback
                        )
                    }
                }
            }
        }

        // Segmented Group 3: Backup & Restore (JSON)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GroupLabel("Backup & Restore")
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    SegmentCard(
                        shape = expressiveSegmentShape(0, 3),
                        onClick = onExportAllYears
                    ) {
                        ActionRowContent(
                            title = "Export all years",
                            subtitle = "Save a full JSON backup of all ledgers"
                        )
                    }

                    SegmentCard(
                        shape = expressiveSegmentShape(1, 3),
                        onClick = onExportCurrentYear
                    ) {
                        ActionRowContent(
                            title = "Export ${year.displayTitle}",
                            subtitle = "Save only this year as JSON"
                        )
                    }

                    SegmentCard(
                        shape = expressiveSegmentShape(2, 3),
                        onClick = onImportBackup
                    ) {
                        ActionRowContent(
                            title = "Import backup",
                            subtitle = "Restore years from a JSON backup file"
                        )
                    }
                }
            }
        }
        }
    }

    recalcDialog?.let { dialog ->
        val whole = s.roundToWholeRupee
        when (dialog) {
            is RecalcDialogState.Confirm -> AlertDialog(
                onDismissRequest = { recalcDialog = null },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                title = { Text("Recalculate all totals?") },
                text = { Text(dialog.message) },
                confirmButton = {
                    Button(
                        onClick = {
                            recalcDialog = RecalcDialogState.Calculating
                            scope.launch {
                                delay(650)
                                dialog.applyChange()
                                recalcDialog = RecalcDialogState.Result(dialog.beforeTotal, dialog.afterTotal)
                            }
                        },
                        shapes = ButtonDefaults.shapes()
                    ) {
                        Text("Recalculate")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { recalcDialog = null }) { Text("Cancel") }
                }
            )

            RecalcDialogState.Calculating -> AlertDialog(
                onDismissRequest = {},
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                title = { Text("Recalculating…") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ContainedLoadingIndicator()
                        Text(
                            text = "Updating all days in ${year.displayTitle}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {}
            )

            is RecalcDialogState.Result -> {
                val diff = dialog.afterTotal - dialog.beforeTotal
                val diffPrefix = if (diff >= 0) "+" else "-"
                val diffText = "$diffPrefix${ArecaCalculator.formatRupees(kotlin.math.abs(diff), whole)}"
                AlertDialog(
                    onDismissRequest = { recalcDialog = null },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    title = { Text("Totals updated") },
                    text = {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Before",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = ArecaCalculator.formatRupees(dialog.beforeTotal, whole),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "After",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = ArecaCalculator.formatRupees(dialog.afterTotal, whole),
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Surface(
                                color = if (diff < 0) {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Change: $diffText",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (diff < 0) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = { recalcDialog = null },
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Text("Done")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun GroupLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SegmentCard(
    shape: Shape,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(shape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = shape
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Center
        ) {
            content()
        }
    }
}

@Composable
private fun ToggleRowContent(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ActionRowContent(
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right_rounded_outline),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}
