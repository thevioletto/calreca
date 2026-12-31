package com.calreca.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.calreca.app.R
import com.calreca.app.domain.calculator.ArecaCalculator
import com.calreca.app.domain.model.HarvestYear

@Composable
fun YearsScreen(
    years: List<HarvestYear>,
    activeYearId: String?,
    onSelectYear: (String) -> Unit,
    onRequestNewYear: () -> Unit,
    onUpdateYearMeta: (yearId: String, title: String, notes: String) -> Unit,
    onDuplicateYear: (yearId: String, newYearNumber: Int) -> Unit,
    onDeleteYear: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingYear by remember { mutableStateOf<HarvestYear?>(null) }
    var deletingYear by remember { mutableStateOf<HarvestYear?>(null) }

    val setBlur = com.calreca.app.ui.components.LocalSetBackdropBlur.current
    androidx.compose.runtime.DisposableEffect(editingYear, deletingYear) {
        val open = editingYear != null || deletingYear != null
        setBlur(open)
        onDispose { if (open) setBlur(false) }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Yearly Ledgers",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Button(
                    onClick = onRequestNewYear,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Year")
                }
            }
        }

        items(years, key = { it.id }) { year ->
            val calc = ArecaCalculator.calculateYear(year)
            val isActive = year.id == activeYearId

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .clickable { onSelectYear(year.id) },
                color = if (isActive) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
                tonalElevation = if (isActive) 3.dp else 1.dp,
                shape = RoundedCornerShape(28.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isActive) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Active year",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Text(
                                text = year.displayTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Row {
                            IconButton(onClick = { editingYear = year }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_edit_rounded_outline),
                                    contentDescription = "Rename year",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { onDuplicateYear(year.id, year.year + 1) }) {
                                Icon(
                                    Icons.Rounded.ContentCopy,
                                    contentDescription = "Duplicate year",
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(onClick = { deletingYear = year }) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_delete_rounded_outline),
                                    contentDescription = "Delete year",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = ArecaCalculator.formatRupees(calc.grandFinalPrice, year.settings.roundToWholeRupee),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val dayLabel = if (year.days.size == 1) "1 day" else "${year.days.size} days"
                        val bagLabel = if (calc.totalBagsWithHalf == 1) "1 bag" else "${calc.totalBagsWithHalf} bags"
                        Text(
                            text = "$bagLabel ($dayLabel)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${ArecaCalculator.formatQuintal(calc.grandNetWeightQuintal)} qtl",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    editingYear?.let { y ->
        EditYearMetaDialog(
            year = y,
            onDismiss = { editingYear = null },
            onSave = { title ->
                onUpdateYearMeta(y.id, title, "")
                editingYear = null
            }
        )
    }

    deletingYear?.let { y ->
        AlertDialog(
            onDismissRequest = { deletingYear = null },
            title = { Text("Delete ${y.displayTitle}?") },
            text = { Text("This will permanently remove all days, bags, and settings for ${y.displayTitle}.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteYear(y.id)
                        deletingYear = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingYear = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EditYearMetaDialog(
    year: HarvestYear,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var title by remember { mutableStateOf(year.displayTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename Year") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onSave(title) }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
