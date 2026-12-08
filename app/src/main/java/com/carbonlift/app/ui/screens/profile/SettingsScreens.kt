package com.carbonlift.app.ui.screens.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.carbonlift.app.data.model.AppTheme
import com.carbonlift.app.data.model.DistanceUnit
import com.carbonlift.app.data.model.MeasurementUnit
import com.carbonlift.app.data.model.PreviousWorkoutMode
import com.carbonlift.app.data.model.SoundVolume
import com.carbonlift.app.data.model.TimerSound
import com.carbonlift.app.data.model.UnitFormatter
import com.carbonlift.app.data.model.UserPreferences
import com.carbonlift.app.data.model.WeightUnit
import com.carbonlift.app.ui.components.RestTimerPickerSheet
import com.carbonlift.app.ui.theme.LocalCarbonLiftColors
import com.carbonlift.app.ui.util.SoundFeedbackHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

/**
 * Settings Screen (Page 51 filtered strictly to local/non-social/non-pro options).
 */
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onOpenEditProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenWorkoutsSettings: () -> Unit,
    onOpenUnits: () -> Unit,
    onSelectTheme: (AppTheme) -> Unit,
    onOpenExportImport: () -> Unit,
    onOpenGuideGettingStarted: () -> Unit,
    onOpenGuideRoutineHelp: () -> Unit,
    onReplayIntro: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        SettingsTopBar("Settings", onBack)

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item { SettingsSectionHeader("Account") }
            item { SettingsNavRow(Icons.Outlined.Person, "Profile", onClick = onOpenEditProfile) }
            item { SettingsNavRow(Icons.Outlined.Notifications, "Notifications", onClick = onOpenNotifications) }

            item { SettingsSectionHeader("Preferences") }
            item { SettingsNavRow(Icons.Outlined.FitnessCenter, "Workouts", onClick = onOpenWorkoutsSettings) }
            item { SettingsNavRow(Icons.Outlined.Straighten, "Units", onClick = onOpenUnits) }
            item {
                SettingsNavRow(
                    icon = Icons.Outlined.DarkMode,
                    title = "Theme",
                    trailingValue = preferences.appTheme.label,
                    onClick = { showThemeDialog = true }
                )
            }
            item { SettingsNavRow(Icons.Outlined.UploadFile, "Export & Import Data", onClick = onOpenExportImport) }

            item { SettingsSectionHeader("Guides") }
            item { SettingsNavRow(Icons.Outlined.Info, "Getting Started Guide", onClick = onOpenGuideGettingStarted) }
            item { SettingsNavRow(Icons.AutoMirrored.Outlined.Assignment, "Routine Help", onClick = onOpenGuideRoutineHelp) }

            item { SettingsSectionHeader("Help") }
            item { SettingsNavRow(Icons.Outlined.Info, "Welcome Intro", onClick = onReplayIntro) }
            item { SettingsNavRow(Icons.AutoMirrored.Outlined.HelpOutline, "About", onClick = { showAboutDialog = true }) }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = colors.sheetSurface,
            title = { Text("Theme", color = colors.textPrimary) },
            text = {
                Column {
                    AppTheme.entries.forEach { t ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectTheme(t); showThemeDialog = false }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(t.label, color = colors.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            if (preferences.appTheme == t) {
                                Icon(Icons.Default.Check, null, tint = colors.primaryBlue)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Close", color = colors.primaryBlue)
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = colors.sheetSurface,
            title = { Text("CarbonLift", color = colors.textPrimary) },
            text = {
                Text(
                    "CarbonLift — 100% offline strength & workout tracker with zero social feeds and zero feature paywalls.",
                    color = colors.textSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("OK", color = colors.primaryBlue)
                }
            }
        )
    }
}

/**
 * Push Notifications settings (Page 45 trimmed to Rest Timer notification only).
 */
@Composable
fun NotificationsSettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onToggleRestTimerNotification: (Boolean) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        SettingsTopBar("Notifications", onBack)
        SettingsSectionHeader("General")
        SettingsToggleRow(
            title = "Rest Timer",
            subtitle = "Notify when your rest timer finishes.",
            checked = preferences.restTimerNotificationEnabled,
            onCheckedChange = onToggleRestTimerNotification
        )
    }
}

/**
 * Workout Settings (Page 46 trimmed of Wearable Sensor, Warm-up Calculator PRO, Smart Superset Scrolling).
 */
@Composable
fun WorkoutSettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onOpenSounds: () -> Unit,
    onOpenFirstWeekday: () -> Unit,
    onSetDefaultRestTimer: (Int) -> Unit,
    onSetPreviousWorkoutMode: (PreviousWorkoutMode) -> Unit,
    onSetKeepAwake: (Boolean) -> Unit,
    onSetPlateCalculator: (Boolean) -> Unit,
    onSetRpeTracking: (Boolean) -> Unit,
    onSetInlineTimer: (Boolean) -> Unit,
    onSetLivePr: (Boolean) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    var showRestSheet by remember { mutableStateOf(false) }
    var showPrevModeDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        SettingsTopBar("Workout Settings", onBack)
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                SettingsPlainNavRow("Sounds", onClick = onOpenSounds)
                SettingsPlainNavRow(
                    title = "Default Rest Timer",
                    trailing = if (preferences.defaultRestTimerSeconds <= 0) "Off"
                    else UnitFormatter.formatDurationShort(preferences.defaultRestTimerSeconds),
                    onClick = { showRestSheet = true }
                )
                SettingsPlainNavRow(
                    title = "First day of the week",
                    trailing = preferences.firstDayOfWeek.getDisplayName(TextStyle.FULL, Locale.US),
                    onClick = onOpenFirstWeekday
                )
                SettingsPlainNavRow(
                    title = "Previous Workout Values",
                    trailing = if (preferences.previousWorkoutMode == PreviousWorkoutMode.ANY_WORKOUT) "Default" else "Same Routine",
                    onClick = { showPrevModeDialog = true }
                )
            }
            item {
                SettingsToggleRow(
                    title = "Keep Awake During Workout",
                    subtitle = "Enable this if you don't want your phone to sleep while you're in a workout",
                    checked = preferences.keepAwakeDuringWorkout,
                    onCheckedChange = onSetKeepAwake
                )
                SettingsToggleRow(
                    title = "Plate Calculator",
                    subtitle = "A plate calculator calculates the plates needed on a bar to achieve a specific weight.",
                    checked = preferences.plateCalculatorEnabled,
                    onCheckedChange = onSetPlateCalculator
                )
                SettingsToggleRow(
                    title = "RPE Tracking",
                    subtitle = "Enabling RPE tracking will allow you to log RPE for each set in your workouts.",
                    checked = preferences.rpeTrackingEnabled,
                    onCheckedChange = onSetRpeTracking
                )
                SettingsToggleRow(
                    title = "Inline Timer",
                    subtitle = "Duration exercises have a built-in stopwatch for tracking time for each set",
                    checked = preferences.inlineTimerEnabled,
                    onCheckedChange = onSetInlineTimer
                )
                SettingsToggleRow(
                    title = "Live Personal Record Notification",
                    subtitle = "When enabled, it'll notify you when you achieve a Personal Record upon checking the set.",
                    checked = preferences.livePrNotificationEnabled,
                    onCheckedChange = onSetLivePr
                )
            }
        }
    }

    if (showRestSheet) {
        RestTimerPickerSheet(
            currentSeconds = preferences.defaultRestTimerSeconds,
            onSelectSeconds = onSetDefaultRestTimer,
            onDismiss = { showRestSheet = false }
        )
    }

    if (showPrevModeDialog) {
        AlertDialog(
            onDismissRequest = { showPrevModeDialog = false },
            containerColor = colors.sheetSurface,
            title = { Text("Previous Workout Values", color = colors.textPrimary) },
            text = {
                Column {
                    PreviousWorkoutMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSetPreviousWorkoutMode(mode); showPrevModeDialog = false }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(mode.label, color = colors.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            if (preferences.previousWorkoutMode == mode) {
                                Icon(Icons.Default.Check, null, tint = colors.primaryBlue)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrevModeDialog = false }) {
                    Text("Close", color = colors.primaryBlue)
                }
            }
        )
    }
}

/**
 * Sounds Settings matching Page 40.
 */
@Composable
fun SoundsSettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onSetTimerSound: (TimerSound) -> Unit,
    onSetTimerVolume: (SoundVolume) -> Unit,
    onSetCheckSetVolume: (SoundVolume) -> Unit,
    onSetLivePrVolume: (SoundVolume) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    var pickerMode by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        SettingsTopBar("Sounds", onBack)
        Column(modifier = Modifier.fillMaxSize()) {
            Text("Sound Type", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(16.dp))
            SettingsPlainNavRow("Timer Sound", preferences.timerSound.label) { pickerMode = "sound" }

            Spacer(Modifier.height(14.dp))
            Text("Sounds Volume", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(16.dp))
            SettingsPlainNavRow("Timer Volume", preferences.timerVolume.label) { pickerMode = "timerVol" }
            SettingsPlainNavRow("Check Set", preferences.checkSetVolume.label) { pickerMode = "checkVol" }
            SettingsPlainNavRow("Live Personal Record Volume", preferences.livePrVolume.label) { pickerMode = "prVol" }
        }
    }

    pickerMode?.let { mode ->
        AlertDialog(
            onDismissRequest = { pickerMode = null },
            containerColor = colors.sheetSurface,
            title = {
                Text(
                    when (mode) {
                        "sound" -> "Timer Sound"
                        "timerVol" -> "Timer Volume"
                        "checkVol" -> "Check Set Volume"
                        else -> "Live PR Volume"
                    },
                    color = colors.textPrimary
                )
            },
            text = {
                Column {
                    if (mode == "sound") {
                        TimerSound.entries.forEach { s ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSetTimerSound(s)
                                        SoundFeedbackHelper.previewTimerSound(s, preferences.timerVolume)
                                        pickerMode = null
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(s.label, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                if (preferences.timerSound == s) Icon(Icons.Default.Check, null, tint = colors.primaryBlue)
                            }
                        }
                    } else {
                        val current = when (mode) {
                            "timerVol" -> preferences.timerVolume
                            "checkVol" -> preferences.checkSetVolume
                            else -> preferences.livePrVolume
                        }
                        SoundVolume.entries.forEach { v ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        when (mode) {
                                            "timerVol" -> {
                                                onSetTimerVolume(v)
                                                if (v != SoundVolume.OFF) {
                                                    SoundFeedbackHelper.previewTimerSound(preferences.timerSound, v)
                                                }
                                            }
                                            "checkVol" -> {
                                                onSetCheckSetVolume(v)
                                                SoundFeedbackHelper.previewSetChecked(v)
                                            }
                                            else -> {
                                                onSetLivePrVolume(v)
                                                SoundFeedbackHelper.previewLivePr(v)
                                            }
                                        }
                                        pickerMode = null
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(v.label, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                if (current == v) Icon(Icons.Default.Check, null, tint = colors.primaryBlue)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickerMode = null }) {
                    Text("Close", color = colors.primaryBlue)
                }
            }
        )
    }
}

/**
 * Select Units matching Page 47.
 */
@Composable
fun UnitsSettingsScreen(
    preferences: UserPreferences,
    onBack: () -> Unit,
    onSetWeightUnit: (WeightUnit) -> Unit,
    onSetDistanceUnit: (DistanceUnit) -> Unit,
    onSetMeasurementUnit: (MeasurementUnit) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        SettingsTopBar("Select Units", onBack)
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            SegmentedUnitPicker(
                title = "Weight",
                options = WeightUnit.entries.map { it to it.label },
                selected = preferences.weightUnit,
                onSelect = onSetWeightUnit
            )
            SegmentedUnitPicker(
                title = "Distance",
                options = DistanceUnit.entries.map { it to it.fullLabel },
                selected = preferences.distanceUnit,
                onSelect = onSetDistanceUnit
            )
            SegmentedUnitPicker(
                title = "Body Measurements",
                options = MeasurementUnit.entries.map { it to it.label },
                selected = preferences.measurementUnit,
                onSelect = onSetMeasurementUnit
            )
        }
    }
}

@Composable
private fun <T> SegmentedUnitPicker(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column {
        Text(title, color = colors.textSecondary, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, colors.divider, RoundedCornerShape(10.dp))
        ) {
            options.forEach { (value, label) ->
                val isSel = value == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) colors.primaryBlue else Color.Transparent)
                        .clickable { onSelect(value) }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (isSel) Color.White else colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

/**
 * First Weekday picker matching Page 30.
 */
@Composable
fun FirstWeekdayScreen(
    selectedDay: DayOfWeek,
    onBack: () -> Unit,
    onSelectDay: (DayOfWeek) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val days = listOf(
        DayOfWeek.SUNDAY,
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
        DayOfWeek.SATURDAY
    )

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        SettingsTopBar("First Weekday", onBack)
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Calendar week starts on...", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "This will change the calendar's first day of the week, as well as your graphs in the profile dashboard.",
                color = colors.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(16.dp))
            days.forEach { d ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectDay(d) }
                        .padding(vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = d.getDisplayName(TextStyle.FULL, Locale.US),
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedDay == d) {
                        Icon(Icons.Default.Check, null, tint = colors.primaryBlue)
                    }
                }
                HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
            }
        }
    }
}

/**
 * Export & Import Data (supports CarbonLift JSON backups and Hevy CSV workout exports).
 */
@Composable
fun ExportImportScreen(
    onBack: () -> Unit,
    onExportCsv: suspend () -> String,
    onExportJson: suspend () -> String,
    onImportData: suspend (String) -> String
) {
    val colors = LocalCarbonLiftColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isBusy = true
                statusMessage = null
                runCatching {
                    withContext(Dispatchers.IO) {
                        val data = onExportCsv()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(data.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    isError = false
                    statusMessage = "Workouts exported in Hevy CSV format."
                }.onFailure {
                    isError = true
                    statusMessage = "Export failed: ${it.localizedMessage ?: "Unknown error"}"
                }
                isBusy = false
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isBusy = true
                statusMessage = null
                runCatching {
                    withContext(Dispatchers.IO) {
                        val data = onExportJson()
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(data.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    isError = false
                    statusMessage = "Backup exported successfully."
                }.onFailure {
                    isError = true
                    statusMessage = "Export failed: ${it.localizedMessage ?: "Unknown error"}"
                }
                isBusy = false
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isBusy = true
                statusMessage = null
                runCatching {
                    withContext(Dispatchers.IO) {
                        val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Empty file")
                        onImportData(raw)
                    }
                }.onSuccess { message ->
                    isError = false
                    statusMessage = message
                }.onFailure {
                    isError = true
                    statusMessage = "Import failed: ${it.localizedMessage ?: "Unsupported or invalid file"}"
                }
                isBusy = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        SettingsTopBar("Export & Import Data", onBack)
        SettingsNavRow(
            icon = Icons.Outlined.UploadFile,
            title = "Export Workouts (.csv — Hevy Format)",
            onClick = {
                if (!isBusy) {
                    exportCsvLauncher.launch("carbonlift_workouts_${System.currentTimeMillis()}.csv")
                }
            }
        )
        SettingsNavRow(
            icon = Icons.Outlined.UploadFile,
            title = "Export Full Backup (.json)",
            onClick = {
                if (!isBusy) {
                    exportJsonLauncher.launch("carbonlift_backup_${System.currentTimeMillis()}.json")
                }
            }
        )
        SettingsNavRow(
            icon = Icons.Outlined.Download,
            title = "Import Data",
            onClick = {
                if (!isBusy) {
                    importLauncher.launch(arrayOf("*/*"))
                }
            }
        )
        Text(
            text = "Export workouts in Hevy-compatible CSV (.csv) or create a full CarbonLift backup (.json) with routines, folders, and measurements. Import supports both formats.",
            color = colors.textSecondary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
        if (isBusy) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = colors.primaryBlue,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(10.dp))
                Text("Processing...", color = colors.textSecondary, fontSize = 14.sp)
            }
        }
        statusMessage?.let { msg ->
            Text(
                text = msg,
                color = if (isError) colors.destructiveRed else colors.primaryBlue,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

/**
 * Offline Guides matching Pages 49-50.
 */
@Composable
fun GuideScreen(
    isRoutineHelp: Boolean,
    onBack: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    val title = if (isRoutineHelp) "Routine Help" else "How to get started"
    val sections = if (isRoutineHelp) {
        listOf(
            "Reusable Plans" to "Routines are reusable and save you time by letting you plan your workout before going to the gym.",
            "Target Sets & Weights" to "Input your planned weight & reps (or rep ranges) ahead of time, or leave them blank to fill on the go.",
            "Routine Notes" to "Notes added to an exercise inside a routine stay attached to every workout you start from that routine. Notes written during a workout also carry into your next workout.",
            "Automatic Rest Timers" to "Set per-exercise rest timers to automatically start counting down whenever you check off a set."
        )
    } else {
        listOf(
            "Getting Started" to "Start an empty workout from the Workout tab or build reusable routines organized into folders.",
            "Track Every Exercise Type" to "Log Weight & Reps, Bodyweight, Weighted/Assisted Bodyweight, Duration, Duration & Weight, Distance & Duration, or Weight & Distance.",
            "Review Your Progress" to "Visit Home for your workout log, or Profile -> Statistics, Measurements, and Calendar to track muscle distribution and streaks."
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        SettingsTopBar(title, onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(sections.size) { idx ->
                val (heading, body) = sections[idx]
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .padding(16.dp)
                ) {
                    Text(heading, color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(body, color = colors.textSecondary, fontSize = 14.sp, lineHeight = 20.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingsTopBar(title: String, onBack: () -> Unit) {
    val colors = LocalCarbonLiftColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
        }
        Text(title, color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
    }
    HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
}

@Composable
private fun SettingsSectionHeader(title: String) {
    val colors = LocalCarbonLiftColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(title, color = colors.textSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    trailingValue: String? = null,
    onClick: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(modifier = Modifier.fillMaxWidth().background(colors.surface).clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = colors.textSecondary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(14.dp))
            Text(title, color = colors.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
            if (trailingValue != null) {
                Text(trailingValue, color = colors.textSecondary, fontSize = 14.sp)
                Spacer(Modifier.width(6.dp))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.textSecondary)
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
    }
}

@Composable
private fun SettingsPlainNavRow(
    title: String,
    trailing: String? = null,
    onClick: () -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(modifier = Modifier.fillMaxWidth().background(colors.surface).clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, color = colors.textPrimary, fontSize = 15.sp, modifier = Modifier.weight(1f))
            if (trailing != null) {
                Text(trailing, color = colors.textSecondary, fontSize = 14.sp)
                Spacer(Modifier.width(6.dp))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = colors.textSecondary)
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalCarbonLiftColors.current
    Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCheckedChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(title, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, color = colors.textSecondary, fontSize = 13.sp, lineHeight = 18.sp)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = colors.primaryBlue,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = colors.surfaceElevated
                )
            )
        }
        HorizontalDivider(color = colors.divider, thickness = 0.5.dp)
    }
}
