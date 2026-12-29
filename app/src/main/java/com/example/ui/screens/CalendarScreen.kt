package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.DailyWellnessEntity
import com.example.data.local.DietLogEntryEntity
import com.example.data.local.WorkoutSessionEntity
import com.example.data.local.WorkoutSetEntity
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalLiquidGlassSettings
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusGrey
import com.example.ui.theme.StatusRed
import com.example.ui.theme.StatusYellow
import com.example.util.DateUtils
import com.example.viewmodel.MainViewModel
import java.util.Calendar
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(viewModel: MainViewModel) {
    val settings = LocalLiquidGlassSettings.current
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val allDietLogs by viewModel.allDietLogs.collectAsStateWithLifecycle()
    val unit = profile?.weightUnit ?: "KG"
    val targetKcal = profile?.targetCalories ?: 2650

    val now = remember { Calendar.getInstance() }
    var year by remember { mutableIntStateOf(now.get(Calendar.YEAR)) }
    var monthZero by remember { mutableIntStateOf(now.get(Calendar.MONTH)) }
    var selectedDateIso by remember { mutableStateOf<String?>(null) }

    val sessionsByDate = remember(allSessions) { allSessions.associateBy { it.dateIso } }
    val dietByDate = remember(allDietLogs) { allDietLogs.groupBy { it.dateIso } }
    val cells = remember(year, monthZero) { DateUtils.daysInMonthGrid(year, monthZero) }
    val todayIso = viewModel.todayIso

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Calendar & History",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Tap any date to inspect logged workouts, sets & macros",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            LiquidGlassCard(
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val (ny, nm) = DateUtils.addMonths(year, monthZero, -1)
                            year = ny; monthZero = nm
                        },
                        modifier = Modifier.testTag("calendar_prev_month")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous month")
                    }
                    Text(
                        text = DateUtils.displayMonthYear(year, monthZero),
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(
                        onClick = {
                            val (ny, nm) = DateUtils.addMonths(year, monthZero, 1)
                            year = ny; monthZero = nm
                        },
                        modifier = Modifier.testTag("calendar_next_month")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Weekday headers
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                        Text(
                            text = d,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                cells.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { dateIso ->
                            if (dateIso == null) {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                            } else {
                                val session = sessionsByDate[dateIso]
                                val dayDiet = dietByDate[dateIso].orEmpty().filter { it.eaten }
                                val dayKcal = dayDiet.sumOf { it.calories }
                                val dietHit = dayKcal >= targetKcal * 0.8 && dayKcal <= targetKcal * 1.15
                                val statusColor = when (session?.status) {
                                    "COMPLETED" -> StatusGreen
                                    "PARTIAL" -> StatusYellow
                                    "MISSED" -> StatusRed
                                    "REST" -> StatusBlue
                                    else -> {
                                        if (dateIso < todayIso && DateUtils.dayOfCycle(dateIso) == 7) StatusBlue
                                        else StatusGrey.copy(alpha = 0.35f)
                                    }
                                }
                                val isToday = dateIso == todayIso
                                val dayNum = dateIso.takeLast(2).toIntOrNull() ?: 1

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.95f)
                                        .padding(vertical = 2.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (session != null) statusColor.copy(alpha = 0.22f)
                                            else Color.White.copy(alpha = 0.04f)
                                        )
                                        .border(
                                            width = if (isToday) 1.5.dp else 0.7.dp,
                                            color = if (isToday) settings.activeColors.first() else statusColor.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { selectedDateIso = dateIso },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = "$dayNum",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isToday) settings.activeColors.first() else MaterialTheme.colorScheme.onSurface,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(statusColor)
                                            )
                                            if (dayDiet.isNotEmpty()) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(if (dietHit) AuroraEmerald else ElectricCyan)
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

        // Legend
        item {
            LiquidGlassCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LegendDot("Done", StatusGreen)
                    LegendDot("Partial", StatusYellow)
                    LegendDot("Missed", StatusRed)
                    LegendDot("Rest", StatusBlue)
                    LegendDot("Empty", StatusGrey)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Secondary teal/emerald dot indicates logged diet & macro goal adherence.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Monthly Stats Summary
        item {
            val (start, end) = DateUtils.monthBounds(year, monthZero)
            val monthSessions = allSessions.filter { it.dateIso in start..end }
            val completedCount = monthSessions.count { it.status == "COMPLETED" }
            val partialCount = monthSessions.count { it.status == "PARTIAL" }
            val totalVol = monthSessions.sumOf { it.totalVolumeKg }

            LiquidGlassCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(16.dp),
                accentTint = ElectricCyan
            ) {
                Text("This Month Snapshot", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Completed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$completedCount", style = MaterialTheme.typography.titleLarge, color = StatusGreen)
                    }
                    Column {
                        Text("Partial", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$partialCount", style = MaterialTheme.typography.titleLarge, color = StatusYellow)
                    }
                    Column {
                        Text("Volume", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${DateUtils.formatWeight(totalVol, unit)} $unit", style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                    }
                }
            }
        }
    }

    selectedDateIso?.let { date ->
        CalendarDaySheet(
            dateIso = date,
            unit = unit,
            viewModel = viewModel,
            onDismiss = { selectedDateIso = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CalendarDaySheet(
    dateIso: String,
    unit: String,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val settings = LocalLiquidGlassSettings.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var session by remember(dateIso) { mutableStateOf<WorkoutSessionEntity?>(null) }
    var sets by remember(dateIso) { mutableStateOf<List<WorkoutSetEntity>>(emptyList()) }
    var dietLogs by remember(dateIso) { mutableStateOf<List<DietLogEntryEntity>>(emptyList()) }
    var wellness by remember(dateIso) { mutableStateOf<DailyWellnessEntity?>(null) }

    LaunchedEffect(dateIso) {
        session = viewModel.getSessionOnce(dateIso)
        sets = viewModel.getSetsForDateOnce(dateIso)
        dietLogs = viewModel.getDietLogsForDateOnce(dateIso)
        wellness = viewModel.getWellnessForDateOnce(dateIso)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (settings.darkMode) Color(0xFF0B1020) else Color(0xFFF3F7FD)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "${DateUtils.displayWeekday(dateIso)}, ${DateUtils.displayDate(dateIso)}",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        session?.splitDayName ?: "No workout logged",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close")
                }
            }

            // Workout summary
            LiquidGlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp), accentTint = ElectricCyan) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.FitnessCenter, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Text("Workout Summary", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(6.dp))
                val s = session
                if (s == null) {
                    Text("No training session recorded for this date.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(
                        "Status: ${s.status} • Duration: ${DateUtils.formatDuration(s.durationSec)} • Active: ${s.activeCalories} kcal • Volume: ${DateUtils.formatWeight(s.totalVolumeKg, unit)} $unit",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    sets.groupBy { it.exerciseName }.forEach { (exName, exSets) ->
                        val summary = exSets.joinToString(", ") {
                            val mark = if (it.completed) "✓" else "○"
                            "${DateUtils.formatWeight(it.weightKg, unit)}×${it.reps}$mark"
                        }
                        Text("$exName: $summary", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // Diet summary
            LiquidGlassCard(cornerRadius = 22.dp, contentPadding = PaddingValues(14.dp), accentTint = AuroraEmerald) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Restaurant, contentDescription = null, tint = AuroraEmerald, modifier = Modifier.size(18.dp))
                    Text("Diet & Hydration", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(modifier = Modifier.height(6.dp))
                val eaten = dietLogs.filter { it.eaten }
                if (eaten.isEmpty()) {
                    Text("No meals marked eaten on this date.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(
                        "${eaten.sumOf { it.calories }.roundToInt()} kcal • P ${eaten.sumOf { it.proteinG }.roundToInt()}g • C ${eaten.sumOf { it.carbsG }.roundToInt()}g • F ${eaten.sumOf { it.fatG }.roundToInt()}g",
                        style = MaterialTheme.typography.bodySmall,
                        color = AuroraEmerald
                    )
                    eaten.forEach { d ->
                        Text(
                            "• ${d.slotName}: ${d.foodName} (${d.quantity.toInt()}${d.unitLabel}) — ${d.calories.roundToInt()} kcal",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
                wellness?.let { w ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Water: ${w.waterMl} ml • Steps: ${w.steps} • Sleep: ${String.format("%.1f", w.sleepHours)}h",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
