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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.calreca.app.domain.calculator.ArecaCalculator
import com.calreca.app.domain.calculator.YearCalculation
import com.calreca.app.domain.model.BagEntry
import com.calreca.app.domain.model.HarvestDay
import com.calreca.app.domain.model.HarvestYear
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
    onAddBulkBags: (List<Double>, Boolean) -> Unit,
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

    val setBlur = com.calreca.app.ui.components.LocalSetBackdropBlur.current
    androidx.compose.runtime.DisposableEffect(editingBag, showBulkDialog, showDayEditDialog, showDeleteDayConfirm, pendingBagSwitch) {
        val open = editingBag != null || showBulkDialog || showDayEditDialog != null || showDeleteDayConfirm != null || pendingBagSwitch != null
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

    fun submitWeight() {
        val w = inputWeight.toDoubleOrNull() ?: return
        if (w <= 0.0) return
        if (!isHalfEntry && w < ArecaCalculator.HALF_FULL_SEPARATOR_KG) {
            pendingBagSwitch = w to true
            return
        }
        if (isHalfEntry && w >= ArecaCalculator.HALF_FULL_SEPARATOR_KG) {
            pendingBagSwitch = w to false
            return
        }
        onAddBag(w, isHalfEntry, "")
        inputWeight = ""
    }

    val fullTareLabel = ArecaCalculator.formatWeight(year.settings.fullBagTareKg, true)
    val halfTareLabel = ArecaCalculator.formatWeight(year.settings.halfBagTareKg, true)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Horizontal M3E connected day selector with + Day pinned to the right
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
        }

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
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeDay.label,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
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
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit day", tint = contentColor)
                                }
                                if (year.days.size > 1) {
                                    IconButton(onClick = { showDeleteDayConfirm = activeDay }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete day", tint = contentColor)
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
                shape = RoundedCornerShape(28.dp),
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
                                    tint = MaterialTheme.colorScheme.primary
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
                                    }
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
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Text(
                                    text = inputWeight.ifEmpty { "0" },
                                    style = MaterialTheme.typography.displaySmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (inputWeight.isEmpty()) {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "kg",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(bottom = 3.dp)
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
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                label = { Text("Weight (kg)") },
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
            SectionHeader(
                title = "Bags (${entries.size})",
                subtitle = "Tap any bag to edit, switch Full/Half, or delete"
            )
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
            isHalfBag = isHalfEntry,
            onDismiss = { showBulkDialog = false },
            onAddWeights = { list ->
                onAddBulkBags(list, isHalfEntry)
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

    // Blocking 50 kg separator dialog with 1-tap switch
    pendingBagSwitch?.let { (weightKg, suggestedHalf) ->
        val wText = ArecaCalculator.formatWeight(weightKg, true)
        val title = if (suggestedHalf) "Use Half Bag?" else "Use Full Bag?"
        val message = if (suggestedHalf) {
            "$wText kg is under 50 kg (half a quintal). Change to Half Bag (-$halfTareLabel kg)?"
        } else {
            "$wText kg is 50 kg or more. Change to Full Bag (-$fullTareLabel kg)?"
        }
        val confirmText = if (suggestedHalf) "Change to Half Bag" else "Change to Full Bag"
        AlertDialog(
            onDismissRequest = { pendingBagSwitch = null },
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
            style = MaterialTheme.typography.titleMedium,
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
    val warn = parsed?.let { ArecaCalculator.getBagWarning(it, isHalf, year.settings) }
    val crossesSeparator = parsed != null && (
        (!isHalf && parsed < ArecaCalculator.HALF_FULL_SEPARATOR_KG) ||
            (isHalf && parsed >= ArecaCalculator.HALF_FULL_SEPARATOR_KG)
        )

    AlertDialog(
        onDismissRequest = onDismiss,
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
            if (crossesSeparator && parsed != null) {
                Button(
                    onClick = {
                        val nextHalf = parsed < ArecaCalculator.HALF_FULL_SEPARATOR_KG
                        onSave(parsed, nextHalf, noteText)
                    }
                ) {
                    Text(if (parsed < ArecaCalculator.HALF_FULL_SEPARATOR_KG) "Switch to Half & Save" else "Switch to Full & Save")
                }
            } else {
                Button(
                    onClick = { parsed?.let { if (it > 0.0) onSave(it, isHalf, noteText) } },
                    enabled = parsed != null && parsed > 0.0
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
    isHalfBag: Boolean,
    onDismiss: () -> Unit,
    onAddWeights: (List<Double>) -> Unit
) {
    var text by remember { mutableStateOf("") }
    val parsed = remember(text) { ArecaCalculator.parseBulkWeights(text) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isHalfBag) "Paste Half Bag Weights" else "Paste Full Bag Weights") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Separate weights by space, comma, or new line.\nExample: 72 80 89, 73, 76",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    minLines = 3,
                    maxLines = 6,
                    placeholder = { Text("72, 80, 89...") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (parsed.isNotEmpty()) {
                    Text(
                        text = "Found ${parsed.size} valid bag${if (parsed.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAddWeights(parsed) },
                enabled = parsed.isNotEmpty()
            ) {
                Text("Add ${parsed.size} Bags")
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
