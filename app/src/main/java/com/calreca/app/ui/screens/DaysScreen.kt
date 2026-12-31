package com.calreca.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.calreca.app.R
import com.calreca.app.domain.calculator.ArecaCalculator
import com.calreca.app.domain.calculator.YearCalculation
import com.calreca.app.domain.model.BagEntry
import com.calreca.app.domain.model.HarvestDay
import com.calreca.app.domain.model.HarvestYear
import com.calreca.app.domain.model.YearSettings
import com.calreca.app.ui.BagSection
import com.calreca.app.ui.components.ExpressiveConnectedToggleGroup
import com.calreca.app.ui.components.SectionHeader
import com.calreca.app.ui.components.TactileWeightKeypad

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DaysScreen(
    year: HarvestYear,
    calculation: YearCalculation,
    selectedSection: BagSection,
    useBuiltInKeypad: Boolean,
    hapticEnabled: Boolean,
    onSelectSection: (BagSection) -> Unit,
    onToggleKeypad: (Boolean) -> Unit,
    onAddDay: () -> Unit,
    onRenameDay: (dayId: String, label: String, dateNote: String, customRate: Double?) -> Unit,
    onDeleteDay: (dayId: String) -> Unit,
    onAddBag: (Double, Boolean, String) -> Unit,
    onAddBulkBags: (List<Double>) -> Unit,
    onUpdateBag: (entryId: String, weightKg: Double, isHalfBag: Boolean, note: String) -> Unit,
    onDeleteBag: (entryId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var inputWeight by remember { mutableStateOf("") }
    var isHalfEntry by remember { mutableStateOf(false) }
    var editingBag by remember { mutableStateOf<BagEntry?>(null) }
    var showBulkDialog by remember { mutableStateOf(false) }
    var showDayEditDialog by remember { mutableStateOf<HarvestDay?>(null) }
    var showDeleteDayConfirm by remember { mutableStateOf<HarvestDay?>(null) }
    var pendingBagSwitch by remember { mutableStateOf<Pair<Double, Boolean>?>(null) } // (weightKg, suggestedIsHalf)
    var pendingMaxExceeded by remember { mutableStateOf<Double?>(null) }

    val setBlur = com.calreca.app.ui.components.LocalSetBackdropBlur.current
    androidx.compose.runtime.DisposableEffect(editingBag, showBulkDialog, showDayEditDialog, showDeleteDayConfirm, pendingBagSwitch, pendingMaxExceeded) {
        val open = editingBag != null || showBulkDialog || showDayEditDialog != null || showDeleteDayConfirm != null || pendingBagSwitch != null || pendingMaxExceeded != null
        setBlur(open)
        onDispose { if (open) setBlur(false) }
    }

    val activeDay = (selectedSection as? BagSection.Day)?.let { sel ->
        year.days.find { it.id == sel.dayId }
    } ?: year.days.firstOrNull()
    val activeDayCalc = activeDay?.let { d -> calculation.days.find { it.dayId == d.id } }
    val entries = activeDay?.bags.orEmpty()
    val whole = year.settings.roundToWholeRupee

    val previewWeight = inputWeight.toDoubleOrNull()
    val inputWarning = previewWeight?.let {
        ArecaCalculator.getBagWarning(it, isHalfEntry, year.settings)
    }

    val separatorKg = ArecaCalculator.getSeparatorKg(year.settings)
    val maxFullKg = ArecaCalculator.getMaxFullBagKg(year.settings)
    val separatorLabel = ArecaCalculator.formatWeight(separatorKg, true)
    val maxFullLabel = ArecaCalculator.formatWeight(maxFullKg, true)

    fun submitWeight() {
        val w = inputWeight.toDoubleOrNull() ?: return
        if (w <= 0.0) return
        if (w > maxFullKg) {
            pendingMaxExceeded = w
            return
        }
        if (!isHalfEntry && w < separatorKg) {
            pendingBagSwitch = w to true
            return
        }
        if (isHalfEntry && w >= separatorKg) {
            pendingBagSwitch = w to false
            return
        }
        onAddBag(w, isHalfEntry, "")
        inputWeight = ""
    }

    val fullTareLabel = ArecaCalculator.formatWeight(year.settings.fullBagTareKg, true)
    val halfTareLabel = ArecaCalculator.formatWeight(year.settings.halfBagTareKg, true)

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Pinned horizontal M3E connected day selector with + Day on the right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically
            ) {
                year.days.forEachIndexed { index, day ->
                    val selected = activeDay?.id == day.id
                    val shapes = when {
                        year.days.size == 1 -> ToggleButtonDefaults.shapesFor(ToggleButtonDefaults.MinHeight)
                        index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        index == year.days.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    ToggleButton(
                        checked = selected,
                        onCheckedChange = { onSelectSection(BagSection.Day(day.id)) },
                        shapes = shapes,
                        colors = ToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkedContainerColor = MaterialTheme.colorScheme.primary,
                            checkedContentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            text = "${day.label} (${day.bags.size})",
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onAddDay),
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add Day",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Day",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomInset + 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

        // Running totals card for selected day (includes full & half counts)
        if (activeDay != null && activeDayCalc != null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    val contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeDay.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = contentColor
                                )
                                Text(
                                    text = "${activeDayCalc.fullBagCount} full · ${activeDayCalc.halfBagCount} half",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = contentColor.copy(alpha = 0.8f)
                                )
                            }
                            Row {
                                IconButton(onClick = { showDayEditDialog = activeDay }) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_edit_rounded_outline),
                                        contentDescription = "Edit day",
                                        tint = contentColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                if (year.days.size > 1) {
                                    IconButton(onClick = { showDeleteDayConfirm = activeDay }) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_delete_rounded_outline),
                                            contentDescription = "Delete day",
                                            tint = contentColor,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MiniMetric("Gross", "${ArecaCalculator.formatWeight(activeDayCalc.grossWeightKg, true)} kg", contentColor)
                            val tareText = if (activeDayCalc.appliedTareWeightKg > 0.0) {
                                "-${ArecaCalculator.formatWeight(activeDayCalc.appliedTareWeightKg, true)} kg"
                            } else "0 kg"
                            MiniMetric("Bag wt", tareText, contentColor)
                            MiniMetric("Net", "${ArecaCalculator.formatWeight(activeDayCalc.netWeightKg, true)} kg", contentColor)
                            MiniMetric("Value", ArecaCalculator.formatRupees(activeDayCalc.finalPrice, whole), contentColor)
                        }
                    }
                }
            }
        }

        // Entry Card with Full / Half toggle + Keypad
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Per-bag type toggle right inside the day!
                    ExpressiveConnectedToggleGroup(
                        options = listOf(false, true),
                        selected = isHalfEntry,
                        label = { half ->
                            if (half) "Half Bag (-$halfTareLabel kg)" else "Full Bag (-$fullTareLabel kg)"
                        },
                        onSelect = { isHalfEntry = it }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isHalfEntry) "Partial / last bag weight (kg)" else "Full bag weight (kg)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            IconButton(onClick = { showBulkDialog = true }) {
                                Icon(
                                    Icons.Rounded.ContentPaste,
                                    contentDescription = "Paste multiple weights",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { onToggleKeypad(!useBuiltInKeypad) }) {
                                Icon(
                                    Icons.Rounded.Keyboard,
                                    contentDescription = "Switch keypad mode",
                                    tint = if (useBuiltInKeypad) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    if (useBuiltInKeypad) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = if (isHalfEntry) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = inputWeight.ifEmpty { "0" },
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (inputWeight.isEmpty()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.alignByBaseline()
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "kg",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.alignByBaseline()
                                )
                            }
                        }

                        TactileWeightKeypad(
                            currentInput = inputWeight,
                            onDigit = { digit ->
                                if (digit == "." && inputWeight.contains(".")) return@TactileWeightKeypad
                                if (inputWeight.length >= 6) return@TactileWeightKeypad
                                inputWeight += digit
                            },
                            onBackspace = {
                                if (inputWeight.isNotEmpty()) inputWeight = inputWeight.dropLast(1)
                            },
                            onClear = { inputWeight = "" },
                            onSubmit = { submitWeight() },
                            hapticEnabled = hapticEnabled,
                            submitLabel = if (isHalfEntry) "Add Half Bag" else "Add Full Bag"
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = inputWeight,
                                onValueChange = { s ->
                                    if (s.isEmpty() || s.matches(Regex("^\\d{0,4}(\\.\\d{0,2})?$"))) {
                                        inputWeight = s
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                                singleLine = true,
                                placeholder = { Text("Weight") },
                                suffix = { Text(" kg") },
                                textStyle = MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.End),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                shape = RoundedCornerShape(18.dp)
                            )
                            Button(
                                onClick = { submitWeight() },
                                enabled = previewWeight != null && previewWeight > 0.0,
                                modifier = Modifier.height(56.dp),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add")
                            }
                        }
                        if (inputWarning != null && inputWeight.isNotEmpty()) {
                            WarningBanner(inputWarning.message, inputWarning.isSevere)
                        }
                    }
                }
            }
        }

        // Recorded bags for this day
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Bags (${entries.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Text(
                    text = "Tap any bag to edit, switch Full/Half, or delete",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }

        item {
            if (entries.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest
                ) {
                    Text(
                        text = "No bags added to this day yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            } else {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    entries.forEachIndexed { index, bag ->
                        val warn = ArecaCalculator.getBagWarning(bag.weightKg, bag.isHalfBag, year.settings)
                        val bgColor = when {
                            warn?.isSevere == true -> MaterialTheme.colorScheme.errorContainer
                            warn != null -> MaterialTheme.colorScheme.tertiaryContainer
                            bag.isHalfBag -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerLowest
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { editingBag = bag },
                            color = bgColor,
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = ArecaCalculator.formatWeight(bag.weightKg, trimTrailingZero = true),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (bag.isHalfBag) {
                                    Text(
                                        text = "H",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                if (warn != null) {
                                    Icon(
                                        imageVector = Icons.Rounded.Warning,
                                        contentDescription = warn.message,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (warn.isSevere) {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.tertiary
                                        }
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

    editingBag?.let { bag ->
        EditBagDialog(
            bag = bag,
            year = year,
            onDismiss = { editingBag = null },
            onSave = { w, half, note ->
                onUpdateBag(bag.id, w, half, note)
                editingBag = null
            },
            onDelete = {
                onDeleteBag(bag.id)
                editingBag = null
            }
        )
    }

    if (showBulkDialog) {
        BulkAddDialog(
            settings = year.settings,
            onDismiss = { showBulkDialog = false },
            onAddWeights = { list ->
                onAddBulkBags(list)
                showBulkDialog = false
            }
        )
    }

    showDayEditDialog?.let { day ->
        EditDayDialog(
            day = day,
            defaultRate = year.settings.ratePerQuintal,
            onDismiss = { showDayEditDialog = null },
            onSave = { label, dateNote, rateOverride ->
                onRenameDay(day.id, label, dateNote, rateOverride)
                showDayEditDialog = null
            }
        )
    }

    showDeleteDayConfirm?.let { day ->
        AlertDialog(
            onDismissRequest = { showDeleteDayConfirm = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            title = { Text("Delete ${day.label}?") },
            text = { Text("Removes all ${day.bags.size} bags recorded in ${day.label}.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDay(day.id)
                        showDeleteDayConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDayConfirm = null }) { Text("Cancel") }
            }
        )
    }

    // Blocking max full bag weight dialog
    pendingMaxExceeded?.let { weightKg ->
        val wText = ArecaCalculator.formatWeight(weightKg, true)
        AlertDialog(
            onDismissRequest = { pendingMaxExceeded = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            title = { Text("Weight above limit") },
            text = {
                Text("$wText kg exceeds the maximum allowed bag weight of $maxFullLabel kg. You can adjust this limit in Settings.")
            },
            confirmButton = {
                Button(
                    onClick = { pendingMaxExceeded = null },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text("OK")
                }
            }
        )
    }

    // Blocking separator dialog with 1-tap switch
    pendingBagSwitch?.let { (weightKg, suggestedHalf) ->
        val wText = ArecaCalculator.formatWeight(weightKg, true)
        val title = if (suggestedHalf) "Use Half Bag?" else "Use Full Bag?"
        val message = if (suggestedHalf) {
            "$wText kg is under $separatorLabel kg. Change to Half Bag (-$halfTareLabel kg)?"
        } else {
            "$wText kg is $separatorLabel kg or more. Change to Full Bag (-$fullTareLabel kg)?"
        }
        val confirmText = if (suggestedHalf) "Change to Half Bag" else "Change to Full Bag"
        AlertDialog(
            onDismissRequest = { pendingBagSwitch = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            title = { Text(title) },
            text = { Text(message) },
            confirmButton = {
                Button(
                    onClick = {
                        isHalfEntry = suggestedHalf
                        onAddBag(weightKg, suggestedHalf, "")
                        inputWeight = ""
                        pendingBagSwitch = null
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(confirmText)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBagSwitch = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MiniMetric(label: String, value: String, color: Color) {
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
private fun WarningBanner(message: String, isSevere: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (isSevere) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                Icons.Rounded.Warning,
                contentDescription = null,
                tint = if (isSevere) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = if (isSevere) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}

@Composable
private fun EditBagDialog(
    bag: BagEntry,
    year: HarvestYear,
    onDismiss: () -> Unit,
    onSave: (Double, Boolean, String) -> Unit,
    onDelete: () -> Unit
) {
    var weightText by remember { mutableStateOf(ArecaCalculator.formatInputWeight(bag.weightKg)) }
    var isHalf by remember { mutableStateOf(bag.isHalfBag) }
    var noteText by remember { mutableStateOf(bag.note) }
    val parsed = weightText.toDoubleOrNull()
    val separator = ArecaCalculator.getSeparatorKg(year.settings)
    val maxFull = ArecaCalculator.getMaxFullBagKg(year.settings)
    val overMax = parsed != null && parsed > maxFull
    val warn = parsed?.let { ArecaCalculator.getBagWarning(it, isHalf, year.settings) }
    val crossesSeparator = parsed != null && !overMax && (
        (!isHalf && parsed < separator) ||
            (isHalf && parsed >= separator)
        )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Edit Bag") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExpressiveConnectedToggleGroup(
                    options = listOf(false, true),
                    selected = isHalf,
                    label = { if (it) "Half Bag" else "Full Bag" },
                    onSelect = { isHalf = it }
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { s ->
                        if (s.isEmpty() || s.matches(Regex("^\\d{0,4}(\\.\\d{0,2})?$"))) {
                            weightText = s
                        }
                    },
                    label = { Text("Weight") },
                    suffix = { Text(" kg") },
                    textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.End),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (warn != null) {
                    WarningBanner(warn.message, warn.isSevere)
                }
            }
        },
        confirmButton = {
            if (crossesSeparator) {
                Button(
                    onClick = {
                        val nextHalf = parsed < separator
                        onSave(parsed, nextHalf, noteText)
                    }
                ) {
                    Text(if (parsed < separator) "Switch to Half & Save" else "Switch to Full & Save")
                }
            } else {
                Button(
                    onClick = { parsed?.let { if (it > 0.0 && it <= maxFull) onSave(it, isHalf, noteText) } },
                    enabled = parsed != null && parsed > 0.0 && !overMax
                ) {
                    Text("Save")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}

@Composable
private fun BulkAddDialog(
    settings: YearSettings,
    onDismiss: () -> Unit,
    onAddWeights: (List<Double>) -> Unit
) {
    var text by remember { mutableStateOf("") }
    val parsed = remember(text) { ArecaCalculator.parseBulkWeights(text) }
    val separator = ArecaCalculator.getSeparatorKg(settings)
    val maxFull = ArecaCalculator.getMaxFullBagKg(settings)
    val allowed = remember(parsed, maxFull) { parsed.filter { it <= maxFull } }
    val fullCount = remember(allowed, separator) { allowed.count { it >= separator } }
    val halfCount = remember(allowed, separator) { allowed.count { it < separator } }
    val skippedCount = parsed.size - allowed.size
    val sepLabel = ArecaCalculator.formatWeight(separator, true)
    val maxLabel = ArecaCalculator.formatWeight(maxFull, true)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Paste Bag Weights") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Separate weights by space, comma, or new line.\nAutomatically sorts Full (≥ $sepLabel kg) and Half (< $sepLabel kg).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    minLines = 3,
                    maxLines = 6,
                    placeholder = { Text("72, 80, 42, 73...") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (allowed.isNotEmpty()) {
                    Text(
                        text = "Found ${allowed.size} bag${if (allowed.size == 1) "" else "s"} ($fullCount full · $halfCount half)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (skippedCount > 0) {
                    WarningBanner(
                        message = "$skippedCount weight${if (skippedCount == 1) "" else "s"} above $maxLabel kg max will be skipped",
                        isSevere = true
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAddWeights(parsed) },
                enabled = allowed.isNotEmpty()
            ) {
                Text("Add ${allowed.size} Bag${if (allowed.size == 1) "" else "s"}")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun EditDayDialog(
    day: HarvestDay,
    defaultRate: Double,
    onDismiss: () -> Unit,
    onSave: (String, String, Double?) -> Unit
) {
    var label by remember { mutableStateOf(day.label) }
    var dateNote by remember { mutableStateOf(day.dateNote) }
    var customRateText by remember {
        mutableStateOf(day.ratePerQuintalOverride?.let { ArecaCalculator.formatInputWeight(it) } ?: "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        title = { Text("Edit Day Details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Day Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customRateText,
                    onValueChange = { s ->
                        if (s.isEmpty() || s.matches(Regex("^\\d{0,6}(\\.\\d{0,2})?$"))) {
                            customRateText = s
                        }
                    },
                    label = { Text("Custom rate (optional)") },
                    prefix = { Text("₹ ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(label, dateNote, customRateText.toDoubleOrNull()) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
