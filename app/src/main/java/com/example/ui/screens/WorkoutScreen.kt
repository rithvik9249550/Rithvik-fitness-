package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.DailyWellnessEntity
import com.example.data.local.WorkoutSetEntity
import com.example.data.local.WorkoutSplitDayEntity
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalLiquidGlassSettings
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.StatusBlue
import com.example.util.DateUtils
import com.example.viewmodel.MainViewModel

@Composable
fun WorkoutScreen(viewModel: MainViewModel) {
    val settings = LocalLiquidGlassSettings.current
    val haptics = LocalHapticFeedback.current

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val splitDays by viewModel.splitDays.collectAsStateWithLifecycle()
    val templates by viewModel.exerciseTemplates.collectAsStateWithLifecycle()
    val selectedDayId by viewModel.selectedSplitDayId.collectAsStateWithLifecycle()
    val session by viewModel.todaySession.collectAsStateWithLifecycle()
    val sets by viewModel.todaySets.collectAsStateWithLifecycle()
    val wellness by viewModel.todayWellness.collectAsStateWithLifecycle()

    val unit = profile?.weightUnit ?: "KG"
    val activeSplit = splitDays.firstOrNull { it.id == selectedDayId } ?: splitDays.firstOrNull()
    val isActiveSessionForSplit = session != null && session?.splitDayId == activeSplit?.id

    var showAddExerciseDialog by remember { mutableStateOf(false) }
    var showAddSplitDialog by remember { mutableStateOf(false) }

    val groupedSets = remember(sets) {
        sets.groupBy { it.exerciseName }
    }
    val overloadSuggestions = remember(sets) {
        if (sets.isEmpty()) emptyList()
        else {
            sets.groupBy { it.exerciseName }.mapNotNull { (name, list) ->
                val done = list.filter { it.completed }
                if (done.size == list.size && done.isNotEmpty() && done.all { it.reps >= it.targetReps && it.weightKg > 0.0 }) {
                    val top = done.maxOf { it.weightKg }
                    val inc = if (top >= 60.0) 5.0 else 2.5
                    "$name → try ${DateUtils.formatWeight(top + inc, unit)} $unit next time"
                } else null
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Workout & Splits",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (isActiveSessionForSplit) {
                            "${sets.count { it.completed }}/${sets.size} sets • ${DateUtils.formatWeight(sets.filter { it.completed }.sumOf { it.weightKg * it.reps }, unit)} $unit vol"
                        } else "Preloaded 6-Day Bodybuilding Split",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(
                        onClick = { viewModel.startRestTimer(settings.defaultRestSeconds) },
                        modifier = Modifier.testTag("open_rest_timer_button")
                    ) {
                        Icon(Icons.Outlined.Timer, contentDescription = "Start Rest Timer", tint = ElectricCyan)
                    }
                    IconButton(
                        onClick = { showAddSplitDialog = true },
                        modifier = Modifier.testTag("add_split_day_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add Split Day", tint = settings.activeColors.first())
                    }
                }
            }
        }

        // Split selector strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                splitDays.forEach { day ->
                    val selected = day.id == activeSplit?.id
                    val accent = if (day.restDay) StatusBlue else settings.activeColors.first()
                    Column(
                        modifier = Modifier
                            .testTag("split_chip_${day.id}")
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f))
                            .border(
                                width = if (selected) 1.4.dp else 0.7.dp,
                                color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable { viewModel.selectSplitDay(day.id) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "DAY ${day.dayNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = day.muscleGroup,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Day 7 Rest & Recovery Dashboard
        if (activeSplit?.restDay == true) {
            item {
                RecoveryDashboardCard(
                    wellness = wellness,
                    onSave = { sleep, fatigue, soreness, hr, hrv, notes ->
                        viewModel.saveRecovery(viewModel.todayIso, sleep, fatigue, soreness, hr, hrv, notes)
                    }
                )
            }
        } else if (activeSplit != null) {
            // Actions Card
            item {
                LiquidGlassCard(
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(14.dp),
                    accentTint = settings.activeColors.first()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(activeSplit.title, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Template edits never overwrite past logs",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.duplicateSplitDay(activeSplit) }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate Split", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassPillButton(
                            text = if (isActiveSessionForSplit) "COPY PREV" else "START DAY ${activeSplit.dayNumber}",
                            icon = if (isActiveSessionForSplit) Icons.Outlined.ContentCopy else Icons.Outlined.FitnessCenter,
                            accentColor = ElectricCyan,
                            modifier = Modifier.weight(1f),
                            testTag = "workout_primary_action_button",
                            onClick = {
                                if (isActiveSessionForSplit) viewModel.copyPreviousWorkout()
                                else viewModel.startWorkout(activeSplit.id)
                            }
                        )
                        LiquidGlassPillButton(
                            text = "ADD EX",
                            icon = Icons.Outlined.Add,
                            filled = false,
                            modifier = Modifier.weight(0.7f),
                            testTag = "add_exercise_button",
                            onClick = { showAddExerciseDialog = true }
                        )
                    }
                }
            }

            // Progressive Overload Suggestions Banner
            if (overloadSuggestions.isNotEmpty()) {
                item {
                    LiquidGlassCard(
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(14.dp),
                        accentTint = AuroraEmerald
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.TrendingUp, contentDescription = null, tint = AuroraEmerald, modifier = Modifier.size(18.dp))
                            Text(
                                "Progressive Overload Ready",
                                style = MaterialTheme.typography.labelLarge,
                                color = AuroraEmerald
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        overloadSuggestions.take(3).forEach { hint ->
                            Text("• $hint", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            // Active Set-by-Set Logger OR Template Preview
            if (isActiveSessionForSplit && groupedSets.isNotEmpty()) {
                items(groupedSets.entries.toList(), key = { it.key }) { (exerciseName, exerciseSets) ->
                    val firstSet = exerciseSets.first()
                    val allDone = exerciseSets.all { it.completed }
                    val hasPr = exerciseSets.any { it.prAchieved }

                    LiquidGlassCard(
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(14.dp),
                        accentTint = if (allDone) AuroraEmerald else null
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = exerciseName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (hasPr) {
                                        Icon(
                                            Icons.Outlined.EmojiEvents,
                                            contentDescription = "Personal Record",
                                            tint = SolarAmber,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${firstSet.muscleGroup} • ${firstSet.loadType.lowercase().replace("_", " ")} • Target ${firstSet.targetReps} reps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { session?.let { viewModel.addSet(it.id, exerciseSets.last()) } },
                                modifier = Modifier.testTag("add_set_$exerciseName")
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Add Set", tint = ElectricCyan)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Table Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("SET", Modifier.width(34.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("PREV", Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(unit, Modifier.width(68.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("REPS", Modifier.width(60.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("DONE", Modifier.width(48.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        exerciseSets.forEach { st ->
                            SetRowEditor(
                                set = st,
                                unit = unit,
                                onUpdateWeight = { wKg -> viewModel.updateSet(st, weightKg = wKg) },
                                onUpdateReps = { r -> viewModel.updateSet(st, reps = r) },
                                onToggleDone = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.updateSet(st, completed = !st.completed)
                                },
                                onDelete = { viewModel.deleteSet(st) }
                            )
                        }
                    }
                }

                item {
                    LiquidGlassPillButton(
                        text = "FINISH & SAVE WORKOUT",
                        icon = Icons.Outlined.Check,
                        accentColor = AuroraEmerald,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "finish_workout_button",
                        onClick = { viewModel.finishTodayWorkout() }
                    )
                }
            } else {
                // Show editable template preview before starting
                val dayTemplates = templates.filter { it.splitDayId == activeSplit.id }
                items(dayTemplates, key = { it.id }) { tpl ->
                    LiquidGlassCard(
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tpl.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${tpl.defaultSets} sets × ${tpl.targetReps} reps • ${tpl.muscleGroup} • ${tpl.loadType.lowercase().replace("_", " ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.deleteExerciseTemplate(tpl.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Remove exercise", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddExerciseDialog && activeSplit != null) {
        AddExerciseDialog(
            defaultMuscle = activeSplit.muscleGroup,
            onDismiss = { showAddExerciseDialog = false },
            onAdd = { name, muscle, setsCount, reps, loadType ->
                if (isActiveSessionForSplit) {
                    viewModel.addExerciseToActiveSession(name, muscle, setsCount, loadType)
                } else {
                    viewModel.addExerciseTemplate(activeSplit.id, name, muscle, setsCount, reps, loadType)
                }
                showAddExerciseDialog = false
            }
        )
    }

    if (showAddSplitDialog) {
        AddSplitDayDialog(
            onDismiss = { showAddSplitDialog = false },
            onAdd = { title, muscle, rest ->
                viewModel.addSplitDay(title, muscle, rest)
                showAddSplitDialog = false
            }
        )
    }
}

@Composable
private fun SetRowEditor(
    set: WorkoutSetEntity,
    unit: String,
    onUpdateWeight: (Double) -> Unit,
    onUpdateReps: (Int) -> Unit,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit
) {
    var weightText by remember(set.id, set.weightKg) {
        mutableStateOf(
            if (set.weightKg > 0.0) DateUtils.formatWeight(set.weightKg, unit) else ""
        )
    }
    var repsText by remember(set.id, set.reps) {
        mutableStateOf(set.reps.toString())
    }
    val rowBg = if (set.completed) AuroraEmerald.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(rowBg)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "${set.setNumber}",
            modifier = Modifier
                .width(28.dp)
                .clickable { onDelete() },
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = if (set.completed) AuroraEmerald else MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = if (set.prevWeightKg > 0.0 || set.prevReps > 0) {
                "${DateUtils.formatWeight(set.prevWeightKg, unit)}×${set.prevReps}"
            } else "—",
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        OutlinedTextField(
            value = weightText,
            onValueChange = { raw ->
                weightText = raw
                val parsed = raw.toDoubleOrNull() ?: 0.0
                onUpdateWeight(DateUtils.displayToKg(parsed, unit))
            },
            placeholder = { Text("0", style = MaterialTheme.typography.labelSmall) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            textStyle = MaterialTheme.typography.labelLarge,
            modifier = Modifier.width(66.dp)
        )
        OutlinedTextField(
            value = repsText,
            onValueChange = { raw ->
                repsText = raw
                val parsed = raw.toIntOrNull() ?: 0
                onUpdateReps(parsed)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.labelLarge,
            modifier = Modifier.width(56.dp)
        )
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .testTag("set_done_${set.exerciseName}_${set.setNumber}")
                .clip(CircleShape)
                .clickable(onClick = onToggleDone),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (set.completed) AuroraEmerald else Color.White.copy(alpha = 0.12f))
                    .border(1.dp, if (set.completed) AuroraEmerald else Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (set.completed) {
                    Icon(Icons.Outlined.Check, contentDescription = "Done", tint = Color(0xFF05070E), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun RecoveryDashboardCard(
    wellness: DailyWellnessEntity?,
    onSave: (Float, Int, Int, Int, Int, String) -> Unit
) {
    var sleep by remember(wellness?.sleepHours) { mutableFloatStateOf((wellness?.sleepHours ?: 7.5f).coerceIn(0f, 14f)) }
    var fatigue by remember(wellness?.fatigueRating) { mutableIntStateOf(wellness?.fatigueRating ?: 3) }
    var soreness by remember(wellness?.sorenessRating) { mutableIntStateOf(wellness?.sorenessRating ?: 3) }
    var restingHrText by remember(wellness?.restingHr) { mutableStateOf(wellness?.restingHr?.takeIf { it > 0 }?.toString().orEmpty()) }
    var hrvText by remember(wellness?.hrvMs) { mutableStateOf(wellness?.hrvMs?.takeIf { it > 0 }?.toString().orEmpty()) }
    var notes by remember(wellness?.recoveryNotes) { mutableStateOf(wellness?.recoveryNotes.orEmpty()) }

    LiquidGlassCard(
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(18.dp),
        accentTint = StatusBlue
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Outlined.Hotel, contentDescription = null, tint = StatusBlue)
            Column {
                Text("Day 7 • Rest & Recovery", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Track sleep, fatigue & soreness (wellness tracking only, not medical advice).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        Text("Sleep Duration: ${String.format("%.1f", sleep)} hrs", style = MaterialTheme.typography.labelLarge)
        Slider(
            value = sleep,
            onValueChange = { sleep = it },
            valueRange = 0f..12f,
            colors = SliderDefaults.colors(thumbColor = StatusBlue, activeTrackColor = StatusBlue)
        )

        Text("Fatigue Rating: $fatigue / 10", style = MaterialTheme.typography.labelLarge)
        Slider(
            value = fatigue.toFloat(),
            onValueChange = { fatigue = it.toInt() },
            valueRange = 1f..10f,
            colors = SliderDefaults.colors(thumbColor = SolarAmber, activeTrackColor = SolarAmber)
        )

        Text("Muscle Soreness: $soreness / 10", style = MaterialTheme.typography.labelLarge)
        Slider(
            value = soreness.toFloat(),
            onValueChange = { soreness = it.toInt() },
            valueRange = 1f..10f,
            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = restingHrText,
                onValueChange = { restingHrText = it },
                label = { Text("Resting HR") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = hrvText,
                onValueChange = { hrvText = it },
                label = { Text("HRV (ms)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Mobility / recovery notes") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(14.dp))
        LiquidGlassPillButton(
            text = "SAVE RECOVERY CHECK-IN",
            icon = Icons.Outlined.Check,
            accentColor = StatusBlue,
            modifier = Modifier.fillMaxWidth(),
            testTag = "save_recovery_button",
            onClick = {
                onSave(sleep, fatigue, soreness, restingHrText.toIntOrNull() ?: 0, hrvText.toIntOrNull() ?: 0, notes)
            }
        )
    }
}

@Composable
private fun AddExerciseDialog(
    defaultMuscle: String,
    onDismiss: () -> Unit,
    onAdd: (String, String, Int, Int, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf(defaultMuscle) }
    var sets by remember { mutableStateOf("3") }
    var reps by remember { mutableStateOf("10") }
    var loadType by remember { mutableStateOf("WEIGHTED") }
    val loadTypes = listOf("WEIGHTED", "BODYWEIGHT", "ADDED_WEIGHT", "ASSISTED", "UNILATERAL")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Exercise") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Exercise Name") }, singleLine = true)
                OutlinedTextField(muscle, { muscle = it }, label = { Text("Muscle Group") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(sets, { sets = it }, label = { Text("Sets") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(reps, { reps = it }, label = { Text("Reps") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    loadTypes.forEach { lt ->
                        FilterChip(
                            selected = loadType == lt,
                            onClick = { loadType = lt },
                            label = { Text(lt.lowercase().replace("_", " ")) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onAdd(name, muscle, sets.toIntOrNull() ?: 3, reps.toIntOrNull() ?: 10, loadType) }
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddSplitDayDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var muscle by remember { mutableStateOf("") }
    var restDay by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Split Day") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Day Title") }, singleLine = true)
                OutlinedTextField(muscle, { muscle = it }, label = { Text("Focus / Muscle Group") }, singleLine = true)
                FilterChip(selected = restDay, onClick = { restDay = !restDay }, label = { Text("Mark as Rest Day") })
            }
        },
        confirmButton = {
            TextButton(enabled = title.isNotBlank(), onClick = { onAdd(title, muscle, restDay) }) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
