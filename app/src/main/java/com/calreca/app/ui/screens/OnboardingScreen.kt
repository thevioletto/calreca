package com.calreca.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.calreca.app.R
import com.calreca.app.domain.calculator.ArecaCalculator
import com.calreca.app.ui.components.expressiveSegmentShape
import java.util.Calendar

/**
 * Reusable M3 Expressive year setup screen — used both for first-time Onboarding
 * and for creating a New Year from the Years tab.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun OnboardingScreen(
    suggestedYear: Int = remember { Calendar.getInstance().get(Calendar.YEAR) },
    defaultRate: Double? = null,
    defaultFullTare: Double = 2.0,
    defaultHalfTare: Double = 1.0,
    title: String = "Calreca",
    subtitle: String = "Set this year’s rate and empty bag weights before starting Day 1.",
    onCancel: (() -> Unit)? = null,
    onStartFirstYear: (
        yearNumber: Int,
        title: String,
        notes: String,
        ratePerQuintal: Double,
        fullBagTareKg: Double,
        halfBagTareKg: Double
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var yearText by remember(suggestedYear) { mutableStateOf(suggestedYear.toString()) }
    var rateText by remember(defaultRate) {
        mutableStateOf(defaultRate?.takeIf { it > 0.0 }?.let { ArecaCalculator.formatInputWeight(it) } ?: "")
    }
    var fullTareText by remember(defaultFullTare) { mutableStateOf(ArecaCalculator.formatInputWeight(defaultFullTare)) }
    var halfTareText by remember(defaultHalfTare) { mutableStateOf(ArecaCalculator.formatInputWeight(defaultHalfTare)) }

    val yearNum = yearText.toIntOrNull()
    val rateNum = rateText.toDoubleOrNull()
    val fullTareNum = fullTareText.toDoubleOrNull() ?: 0.0
    val halfTareNum = halfTareText.toDoubleOrNull() ?: 0.0
    val canStart = yearNum != null && yearNum in 1990..2100 && rateNum != null && rateNum > 0.0

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        if (onCancel != null) {
            Row(modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onCancel) { Text("Cancel") }
            }
        } else {
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Clean brand intro
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_scale_rounded_filled),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(36.dp)
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))

        // M3E Segmented Setup Card
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = expressiveSegmentShape(0, 3),
                color = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Harvest year",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { if (it.length <= 4) yearText = it.filter { c -> c.isDigit() } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = expressiveSegmentShape(1, 3),
                color = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Rate per quintal",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { s ->
                            if (s.isEmpty() || s.matches(Regex("^\\d{0,7}(\\.\\d{0,2})?$"))) {
                                rateText = s
                            }
                        },
                        prefix = { Text("₹ ") },
                        placeholder = { Text("e.g. 6150") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = expressiveSegmentShape(2, 3),
                color = MaterialTheme.colorScheme.surfaceContainerLowest
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Empty jute bag weight",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = fullTareText,
                            onValueChange = { s ->
                                if (s.isEmpty() || s.matches(Regex("^\\d{0,2}(\\.\\d{0,2})?$"))) {
                                    fullTareText = s
                                }
                            },
                            label = { Text("Full bag") },
                            suffix = { Text(" kg") },
                            textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.End),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = halfTareText,
                            onValueChange = { s ->
                                if (s.isEmpty() || s.matches(Regex("^\\d{0,2}(\\.\\d{0,2})?$"))) {
                                    halfTareText = s
                                }
                            },
                            label = { Text("Half bag") },
                            suffix = { Text(" kg") },
                            textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.End),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                if (yearNum != null && rateNum != null && rateNum > 0.0) {
                    onStartFirstYear(yearNum, "", "", rateNum, fullTareNum, halfTareNum)
                }
            },
            enabled = canStart,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp),
            contentPadding = PaddingValues(horizontal = 24.dp)
        ) {
            Text(
                text = "Start Day 1",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
