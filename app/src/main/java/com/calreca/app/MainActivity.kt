package com.calreca.app.ui

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.blur
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calreca.app.R
import com.calreca.app.data.CalrecaBackup
import com.calreca.app.ui.components.AnimatedBubbleNavigationBar
import com.calreca.app.ui.components.BubbleNavItem
import com.calreca.app.ui.components.FixedBottomNavigationBar
import com.calreca.app.ui.screens.DaysScreen
import com.calreca.app.ui.screens.HomeScreen
import com.calreca.app.ui.screens.SettingsScreen
import com.calreca.app.ui.screens.YearStatsScreen
import com.calreca.app.ui.screens.YearsScreen
import com.calreca.app.ui.theme.CalrecaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CalrecaApp()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CalrecaApp(viewModel: CalrecaViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showNewYearSetup by remember { mutableStateOf(false) }
    var statsYearId by remember { mutableStateOf<String?>(null) }
    var isDialogBackdropActive by remember { mutableStateOf(false) }

    LaunchedEffect(state.selectedTab) {
        if (state.selectedTab != NavTab.YEARS) {
            statsYearId = null
        }
    }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var pendingImportBackup by remember { mutableStateOf<CalrecaBackup?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val jsonPayload = pendingExportJson
        pendingExportJson = null
        if (uri == null || jsonPayload == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
                writer.write(jsonPayload)
            } ?: error("Could not open file for writing")
        }.onSuccess {
            viewModel.showStatus("Backup saved")
        }.onFailure { err ->
            viewModel.showStatus("Export failed: ${err.localizedMessage ?: "unknown error"}")
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: error("Could not read file")
        }.mapCatching { raw ->
            viewModel.parseBackupJson(raw).getOrThrow()
        }.onSuccess { backup ->
            pendingImportBackup = backup
        }.onFailure { err ->
            viewModel.showStatus("Import failed: ${err.localizedMessage ?: "invalid file"}")
        }
    }

    fun backupTimestamp(): String =
        java.text.SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", java.util.Locale.US).format(java.util.Date())

    fun launchExportAll() {
        pendingExportJson = viewModel.exportAllYearsJson()
        exportLauncher.launch("calreca-backup-${backupTimestamp()}.json")
    }

    fun launchExportYear(yearId: String, yearNumber: Int) {
        val payload = viewModel.exportYearJson(yearId) ?: return
        pendingExportJson = payload
        exportLauncher.launch("calreca-$yearNumber-${backupTimestamp()}.json")
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            message = msg,
            withDismissAction = true,
            duration = SnackbarDuration.Short
        )
        viewModel.clearStatusMessage()
    }

    LaunchedEffect(state.lastDeletedBag) {
        val deleted = state.lastDeletedBag ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "Removed ${deleted.entry.weightKg} kg bag",
            actionLabel = "Undo",
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.undoLastDelete()
        } else {
            viewModel.dismissUndo()
        }
    }

    CalrecaTheme(
        themeMode = state.preferences.themeMode,
        textScale = state.preferences.textScale,
        useDynamicColor = state.preferences.useDynamicColor
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val activeYear = state.activeYear
            val activeCalc = remember(activeYear) {
                activeYear?.let { com.calreca.app.domain.calculator.ArecaCalculator.calculateYear(it) }
            }

            if (!state.isLoaded) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ContainedLoadingIndicator()
                }
            } else if (activeYear == null || activeCalc == null || showNewYearSetup) {
                val suggestedYear = (state.store.years.maxOfOrNull { it.year } ?: java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) - 1) + 1
                com.calreca.app.ui.screens.OnboardingScreen(
                    suggestedYear = suggestedYear,
                    defaultRate = activeYear?.settings?.ratePerQuintal,
                    defaultFullTare = activeYear?.settings?.fullBagTareKg ?: 2.0,
                    defaultHalfTare = activeYear?.settings?.halfBagTareKg ?: 1.0,
                    title = if (showNewYearSetup) "New Year" else "Calreca",
                    subtitle = if (showNewYearSetup) {
                        "Set rate and empty bag weights before starting Day 1."
                    } else {
                        "Set this year’s rate and empty bag weights before starting Day 1."
                    },
                    onCancel = if (showNewYearSetup) ({ showNewYearSetup = false }) else null,
                    onStartFirstYear = { yearNum, title, notes, rate, fullTare, halfTare ->
                        showNewYearSetup = false
                        viewModel.createYear(yearNum, title, notes, rate, fullTare, halfTare)
                    }
                )
            } else {
                val navItems = remember {
                    listOf(
                        BubbleNavItem(
                            NavTab.HOME,
                            "Home",
                            R.drawable.ic_home_rounded_outline,
                            R.drawable.ic_home_rounded_filled
                        ),
                        BubbleNavItem(
                            NavTab.DAYS,
                            "Days",
                            R.drawable.ic_scale_rounded_outline,
                            R.drawable.ic_scale_rounded_filled
                        ),
                        BubbleNavItem(
                            NavTab.YEARS,
                            "Ledgers",
                            R.drawable.ic_calendar_month_rounded_outline,
                            R.drawable.ic_calendar_month_rounded_filled
                        ),
                        BubbleNavItem(
                            NavTab.SETTINGS,
                            "Settings",
                            R.drawable.ic_settings_rounded_outline,
                            R.drawable.ic_settings_rounded_filled
                        )
                    )
                }

                val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
                val scaleSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
                val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

                val blurRadius by animateDpAsState(
                    targetValue = if (isDialogBackdropActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 14.dp else 0.dp,
                    label = "dialog_blur"
                )
                val scrimAlpha by animateFloatAsState(
                    targetValue = if (isDialogBackdropActive) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.14f else 0.42f
                    } else 0f,
                    label = "dialog_scrim"
                )

                CompositionLocalProvider(
                    com.calreca.app.ui.components.LocalSetBackdropBlur provides { active -> isDialogBackdropActive = active }
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier)
                        ) {
                            AnimatedContent(
                        targetState = state.selectedTab,
                        transitionSpec = {
                            val forward = targetState.ordinal >= initialState.ordinal
                            val dir = if (forward) 1 else -1
                            (slideInHorizontally(animationSpec = spatialSpec) { (it * 0.16f * dir).toInt() } +
                                fadeIn(animationSpec = effectsSpec) +
                                scaleIn(initialScale = 0.96f, animationSpec = scaleSpec))
                                .togetherWith(
                                    slideOutHorizontally(animationSpec = spatialSpec) { (-it * 0.12f * dir).toInt() } +
                                        fadeOut(animationSpec = effectsSpec)
                                )
                                .using(null)
                        },
                        label = "tab_content"
                    ) { tab ->
                        when (tab) {
                            NavTab.HOME -> HomeScreen(
                                year = activeYear,
                                calculation = activeCalc,
                                onOpenYearPicker = { viewModel.selectTab(NavTab.YEARS) },
                                onOpenDay = viewModel::openDayInWeighing,
                                onOpenHalfBags = viewModel::openHalfBagsInWeighing,
                                onAddDay = {
                                    viewModel.addDay()
                                    viewModel.selectTab(NavTab.DAYS)
                                },
                                onShareBill = {
                                    viewModel.buildShareBillIntent()?.let { intent ->
                                        context.startActivity(Intent.createChooser(intent, "Share Harvest Summary"))
                                    }
                                },
                                onOpenSettings = { viewModel.selectTab(NavTab.SETTINGS) }
                            )

                            NavTab.DAYS -> DaysScreen(
                                year = activeYear,
                                calculation = activeCalc,
                                selectedSection = state.selectedSection,
                                useBuiltInKeypad = state.preferences.useBuiltInKeypad,
                                hapticEnabled = state.preferences.hapticFeedback,
                                onSelectSection = viewModel::selectSection,
                                onToggleKeypad = viewModel::setUseBuiltInKeypad,
                                onAddDay = { viewModel.addDay() },
                                onRenameDay = viewModel::renameDay,
                                onDeleteDay = viewModel::deleteDay,
                                onAddBag = viewModel::addBag,
                                onAddBulkBags = viewModel::addBulkBags,
                                onUpdateBag = viewModel::updateBag,
                                onDeleteBag = viewModel::deleteBag
                            )

                            NavTab.YEARS -> {
                                val statsYear = statsYearId?.let { id -> state.store.years.find { it.id == id } }
                                AnimatedContent(
                                    targetState = statsYear,
                                    transitionSpec = {
                                        val openingStats = targetState != null
                                        val dir = if (openingStats) 1 else -1
                                        (slideInHorizontally(animationSpec = spatialSpec) { (it * 0.2f * dir).toInt() } +
                                            fadeIn(animationSpec = effectsSpec) +
                                            scaleIn(initialScale = 0.96f, animationSpec = scaleSpec))
                                            .togetherWith(
                                                slideOutHorizontally(animationSpec = spatialSpec) { (-it * 0.14f * dir).toInt() } +
                                                    fadeOut(animationSpec = effectsSpec)
                                            )
                                            .using(null)
                                    },
                                    label = "year_stats_content"
                                ) { targetStats ->
                                    if (targetStats != null) {
                                        YearStatsScreen(
                                            year = targetStats,
                                            onBack = { statsYearId = null }
                                        )
                                    } else {
                                        YearsScreen(
                                            years = state.store.years,
                                            activeYearId = state.store.activeYearId,
                                            onSelectYear = { yearId ->
                                                viewModel.selectYear(yearId)
                                                viewModel.selectTab(NavTab.HOME)
                                            },
                                            onRequestNewYear = { showNewYearSetup = true },
                                            onUpdateYearMeta = viewModel::updateYearMeta,
                                            onOpenStats = { yearId -> statsYearId = yearId },
                                            onDeleteYear = viewModel::deleteYear
                                        )
                                    }
                                }
                            }

                            NavTab.SETTINGS -> SettingsScreen(
                                year = activeYear,
                                calculation = activeCalc,
                                preferences = state.preferences,
                                onOpenYears = { viewModel.selectTab(NavTab.YEARS) },
                                onExportAllYears = { launchExportAll() },
                                onExportCurrentYear = { launchExportYear(activeYear.id, activeYear.year) },
                                onImportBackup = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                onUpdateYearSettings = viewModel::updateYearSettings,
                                onUpdateSeparatorAndReclassify = viewModel::updateSeparatorAndReclassify,
                                onSetTextScale = viewModel::setTextScale,
                                onSetThemeMode = viewModel::setThemeMode,
                                onSetUseDynamicColor = viewModel::setUseDynamicColor,
                                onSetHapticFeedback = viewModel::setHapticFeedback,
                                onSetUseBuiltInKeypad = viewModel::setUseBuiltInKeypad,
                                onSetUseExpressiveNav = viewModel::setUseExpressiveNav
                            )
                        }
                    }

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = if (state.preferences.useExpressiveNav) 86.dp else 88.dp)
                    )

                        if (state.preferences.useExpressiveNav) {
                            AnimatedBubbleNavigationBar(
                                items = navItems,
                                selectedRoute = state.selectedTab,
                                onSelect = viewModel::selectTab,
                                hapticEnabled = state.preferences.hapticFeedback,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        } else {
                            FixedBottomNavigationBar(
                                items = navItems,
                                selectedRoute = state.selectedTab,
                                onSelect = viewModel::selectTab,
                                hapticEnabled = state.preferences.hapticFeedback,
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }
                    }

                    if (scrimAlpha > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.scrim.copy(alpha = scrimAlpha))
                        )
                    }
                    }
                }
            }

            pendingImportBackup?.let { backup ->
                val existingNumbers = state.store.years.map { it.year }.toSet()
                val overlapping = backup.years.filter { it.year in existingNumbers }.map { it.year }
                val totalBags = backup.years.sumOf { y -> y.days.sumOf { it.bags.size } }
                val yearsText = backup.years.joinToString(", ") { it.displayTitle }
                val overlapNote = if (overlapping.isNotEmpty()) {
                    "\n\nExisting year${if (overlapping.size == 1) "" else "s"} (${overlapping.joinToString(", ")}) will be updated if you choose Import."
                } else ""
                AlertDialog(
                    onDismissRequest = { pendingImportBackup = null },
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    title = { Text("Import backup?") },
                    text = {
                        Text(
                            "Found ${backup.years.size} year${if (backup.years.size == 1) "" else "s"} ($yearsText) with $totalBags bag${if (totalBags == 1) "" else "s"}. Totals will be recalculated automatically.$overlapNote"
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                viewModel.importBackup(backup, replaceAll = false)
                                pendingImportBackup = null
                            }
                        ) {
                            Text("Import")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingImportBackup = null }) { Text("Cancel") }
                    }
                )
            }
        }
    }
}
