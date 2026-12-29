package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassMacroBar
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.LiquidGlassProgressRing
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalLiquidGlassSettings
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.RingActivity
import com.example.ui.theme.RingCalories
import com.example.ui.theme.RingProtein
import com.example.ui.theme.RingWorkout
import com.example.ui.theme.SolarAmber
import com.example.util.DateUtils
import com.example.viewmodel.MainViewModel
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
    viewModel: MainViewModel,
    onOpenWorkout: () -> Unit,
    onOpenDiet: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCustomizer: () -> Unit
) {
    val settings = LocalLiquidGlassSettings.current
    val haptics = LocalHapticFeedback.current
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val splitDays by viewModel.splitDays.collectAsStateWithLifecycle()
    val selectedDayId by viewModel.selectedSplitDayId.collectAsStateWithLifecycle()
    val session by viewModel.todaySession.collectAsStateWithLifecycle()
    val sets by viewModel.todaySets.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val regimes by viewModel.regimes.collectAsStateWithLifecycle()
    val dietLogs by viewModel.todayDietLogs.collectAsStateWithLifecycle()
    val wellness by viewModel.todayWellness.collectAsStateWithLifecycle()
    val activities by viewModel.todayActivities.collectAsStateWithLifecycle()

    val todayIso = viewModel.todayIso
    val activeSplit = splitDays.firstOrNull { it.id == (session?.splitDayId ?: selectedDayId) }
        ?: splitDays.firstOrNull()
    val activeRegime = regimes.firstOrNull { it.id == profile?.activeDietRegimeId }
        ?: regimes.firstOrNull()
    val streak = viewModel.calculateWeeklyStreak(allSessions)

    val unit = profile?.weightUnit ?: "KG"
    val targetKcal = profile?.targetCalories ?: 2650
    val targetProtein = profile?.targetProteinG ?: 175
    val targetCarbs = profile?.targetCarbsG ?: 310
    val targetFat = profile?.targetFatG ?: 72
    val targetFiber = profile?.targetFiberG ?: 32
    val targetWater = profile?.targetWaterMl ?: 3200
    val targetSteps = profile?.targetSteps ?: 10000

    val eatenLogs = dietLogs.filter { it.eaten }
    val consumedKcal = eatenLogs.sumOf { it.calories }.roundToInt()
    val consumedProtein = eatenLogs.sumOf { it.proteinG }.toFloat()
    val consumedCarbs = eatenLogs.sumOf { it.carbsG }.toFloat()
    val consumedFat = eatenLogs.sumOf { it.fatG }.toFloat()
    val consumedFiber = eatenLogs.sumOf { it.fiberG }.toFloat()

    val workoutBurn = session?.activeCalories ?: 0
    val manualActivityBurn = activities.filter { it.source != "HEALTH_CONNECT" }.sumOf { it.caloriesBurned }
    val hcBurn = wellness?.healthConnectCalories ?: 0
    // Prevent double-counting between Health Connect & in-app workouts
    val burnedKcal = maxOf(hcBurn, workoutBurn + manualActivityBurn)
    val remainingKcal = (targetKcal - consumedKcal).coerceAtLeast(0)

    val workoutPct = when {
        session?.status == "REST" -> 1f
        sets.isNotEmpty() -> sets.count { it.completed }.toFloat() / sets.size.toFloat()
        else -> 0f
    }
    val completedExercises = sets.groupBy { it.exerciseName }.count { (_, list) -> list.all { it.completed } }
    val totalExercises = sets.groupBy { it.exerciseName }.size
    val totalVolumeKg = sets.filter { it.completed }.sumOf { it.weightKg * it.reps }

    val steps = wellness?.steps ?: 0
    val waterMl = wellness?.waterMl ?: 0
    val sleepHrs = wellness?.sleepHours ?: 0f
    val activeMin = (activities.sumOf { it.durationMin } + ((session?.durationSec ?: 0) / 60))

    val nextMealGroup = dietLogs
        .filter { !it.eaten && !it.skipped }
        .groupBy { it.slotName }
        .entries
        .firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${DateUtils.displayWeekday(todayIso)} • ${DateUtils.displayDate(todayIso)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = settings.activeColors.first()
                    )
                    Text(
                        text = "Better Everyday",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusChip(
                            text = "${streak}d streak",
                            icon = Icons.Outlined.Whatshot,
                            tint = SolarAmber
                        )
                        if (activeRegime != null) {
                            StatusChip(
                                text = activeRegime.modeLabel,
                                icon = Icons.Outlined.Restaurant,
                                tint = AuroraEmerald
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenCustomizer,
                        modifier = Modifier.testTag("today_theme_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = "Liquid Glass Studio",
                            tint = settings.activeColors.first()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("today_profile_button")
                            .clip(CircleShape)
                            .clickable(onClick = onOpenProfile),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(R.drawable.ic_better_everyday_art),
                            contentDescription = "Profile & Settings",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .border(1.2.dp, settings.activeColors.first(), CircleShape)
                        )
                    }
                }
            }
        }

        // Motivational banner
        item {
            LiquidGlassCard(
                cornerRadius = 22.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                accentTint = settings.activeColors.first()
            ) {
                Text(
                    text = activeSplit?.title ?: "Select your split day",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = DateUtils.motivationalMessageForDay(activeSplit?.dayNumber ?: 1),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Four Apple Fitness-style Progress Rings
        item {
            LiquidGlassCard(
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LiquidGlassProgressRing(
                        progress = workoutPct,
                        color = RingWorkout,
                        label = "Workout",
                        valueText = "${(workoutPct * 100).roundToInt()}%",
                        subText = if (session?.status == "REST") "Rest Day" else "${sets.count { it.completed }}/${sets.size.coerceAtLeast(1)}",
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassProgressRing(
                        progress = consumedKcal.toFloat() / targetKcal.coerceAtLeast(1),
                        color = RingCalories,
                        label = "Calories",
                        valueText = "$consumedKcal",
                        subText = "of $targetKcal",
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassProgressRing(
                        progress = consumedProtein / targetProtein.coerceAtLeast(1),
                        color = RingProtein,
                        label = "Protein",
                        valueText = "${consumedProtein.roundToInt()}g",
                        subText = "of ${targetProtein}g",
                        modifier = Modifier.weight(1f)
                    )
                    LiquidGlassProgressRing(
                        progress = (steps.toFloat() / targetSteps.coerceAtLeast(1)).coerceIn(0f, 1f),
                        color = RingActivity,
                        label = "Activity",
                        valueText = "${(steps / 100) / 10f}k",
                        subText = "${burnedKcal} kcal",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Today's Workout Card
        item {
            LiquidGlassCard(
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp),
                accentTint = ElectricCyan
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.FitnessCenter, contentDescription = null, tint = ElectricCyan)
                        Column {
                            Text(
                                text = "Today's Workout",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = activeSplit?.muscleGroup ?: "Training",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = if (session != null) "${(workoutPct * 100).roundToInt()}%" else "Ready",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ElectricCyan
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniStat("Exercises", if (totalExercises > 0) "$completedExercises / $totalExercises" else "Tap Start")
                    MiniStat("Sets Done", "${sets.count { it.completed }} / ${sets.size}")
                    MiniStat("Volume", "${DateUtils.formatWeight(totalVolumeKg, unit)} $unit")
                }
                Spacer(modifier = Modifier.height(14.dp))
                LiquidGlassPillButton(
                    text = when {
                        activeSplit?.restDay == true -> "OPEN RECOVERY DASHBOARD"
                        sets.isNotEmpty() -> "CONTINUE WORKOUT"
                        else -> "START WORKOUT"
                    },
                    icon = Icons.Outlined.PlayArrow,
                    accentColor = ElectricCyan,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "start_workout_button",
                    onClick = {
                        activeSplit?.let { viewModel.startWorkout(it.id) }
                        onOpenWorkout()
                    }
                )
            }
        }

        // Next Scheduled Meal Card
        item {
            LiquidGlassCard(
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp),
                accentTint = AuroraEmerald,
                onClick = onOpenDiet
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Restaurant, contentDescription = null, tint = AuroraEmerald)
                        Column {
                            Text(
                                text = if (nextMealGroup != null) "Next Meal • ${nextMealGroup.key}" else "All Meals Completed",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val desc = if (nextMealGroup != null) {
                                nextMealGroup.value.joinToString(" • ") {
                                    "${it.foodName.substringBefore(" (")} ${it.quantity.toInt()}${it.unitLabel}"
                                }
                            } else {
                                "Tap to log extra foods or switch diet regime"
                            }
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (nextMealGroup != null) {
                        Spacer(modifier = Modifier.size(8.dp))
                        val mealKcal = nextMealGroup.value.sumOf { it.calories }.roundToInt()
                        Text(
                            text = "$mealKcal kcal",
                            style = MaterialTheme.typography.labelLarge,
                            color = AuroraEmerald
                        )
                    }
                }
                if (nextMealGroup != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LiquidGlassPillButton(
                        text = "MARK EATEN ✓",
                        icon = Icons.Outlined.Check,
                        accentColor = AuroraEmerald,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "mark_next_meal_eaten_button",
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.markSlotEaten(nextMealGroup.value, true)
                        }
                    )
                }
            }
        }

        // Daily Macros & Hydration Card
        item {
            LiquidGlassCard(
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MiniStat("Consumed", "$consumedKcal kcal", PulseCoral)
                    MiniStat("Burned", "$burnedKcal kcal", SolarAmber)
                    MiniStat("Remaining", "$remainingKcal kcal", AuroraEmerald)
                }
                Spacer(modifier = Modifier.height(14.dp))
                LiquidGlassMacroBar("Protein", consumedProtein, targetProtein.toFloat(), "g", AuroraEmerald)
                Spacer(modifier = Modifier.height(10.dp))
                LiquidGlassMacroBar("Carbs", consumedCarbs, targetCarbs.toFloat(), "g", ElectricCyan)
                Spacer(modifier = Modifier.height(10.dp))
                LiquidGlassMacroBar("Fat", consumedFat, targetFat.toFloat(), "g", SolarAmber)
                Spacer(modifier = Modifier.height(10.dp))
                LiquidGlassMacroBar("Fiber", consumedFiber, targetFiber.toFloat(), "g", Color(0xFFA78BFA))
            }
        }

        // Water, Steps, Active Duration, Sleep Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(14.dp),
                    accentTint = ElectricCyan
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.WaterDrop, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.addWater(settings.waterCupMl)
                            },
                            modifier = Modifier.testTag("quick_add_water_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add water", tint = ElectricCyan)
                        }
                    }
                    Text(
                        text = "${waterMl} ml",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Goal ${targetWater} ml • +${settings.waterCupMl}ml",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LiquidGlassCard(
                    modifier = Modifier.weight(1f),
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(14.dp),
                    accentTint = SolarAmber
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.DirectionsRun, contentDescription = null, tint = SolarAmber, modifier = Modifier.size(20.dp))
                        Text("Daily Vitals", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    SmallIconLine(Icons.Outlined.LocalFireDepartment, "$steps / $targetSteps steps", SolarAmber)
                    Spacer(modifier = Modifier.height(4.dp))
                    SmallIconLine(Icons.Outlined.Timer, "$activeMin min active", ElectricCyan)
                    Spacer(modifier = Modifier.height(4.dp))
                    SmallIconLine(
                        Icons.Outlined.NightsStay,
                        if (sleepHrs > 0f) String.format("%.1fh sleep", sleepHrs) else "Log sleep",
                        Color(0xFFA78BFA)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusChip(text: String, icon: ImageVector, tint: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(tint.copy(alpha = 0.16f))
            .border(0.7.dp, tint.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = tint, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun MiniStat(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun SmallIconLine(icon: ImageVector, text: String, tint: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}
