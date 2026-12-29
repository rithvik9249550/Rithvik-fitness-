package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.local.BodyMeasurementEntity
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalLiquidGlassSettings
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SolarAmber
import com.example.util.DateUtils
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@Composable
fun ProgressScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = LocalLiquidGlassSettings.current

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val allSets by viewModel.allSets.collectAsStateWithLifecycle()
    val measurements by viewModel.measurements.collectAsStateWithLifecycle()
    val photos by viewModel.progressPhotos.collectAsStateWithLifecycle()
    val activities by viewModel.todayActivities.collectAsStateWithLifecycle()
    val hcMsg by viewModel.hcStatusMessage.collectAsStateWithLifecycle()

    val unit = profile?.weightUnit ?: "KG"
    var showLogMeasurement by remember { mutableStateOf(false) }
    var showLogActivity by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker for private progress photos
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    try {
                        val dir = File(context.filesDir, "progress_photos").apply { mkdirs() }
                        val out = File(dir, "progress_${UUID.randomUUID().toString().take(8)}.jpg")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            out.outputStream().use { output -> input.copyTo(output) }
                        }
                        out.absolutePath
                    } catch (_: Exception) {
                        null
                    }
                }
                if (savedPath != null) viewModel.saveProgressPhoto(savedPath, "Check-in")
            }
        }
    }

    val hcPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) {
        viewModel.syncHealthConnect()
    }

    val volumePoints = remember(allSessions) {
        allSessions.sortedBy { it.dateIso }.takeLast(10).map { it.totalVolumeKg.toFloat() }
    }
    val weightPoints = remember(measurements) {
        measurements.sortedBy { it.dateIso }.takeLast(12).map { it.weightKg.toFloat() }
    }
    val prLeaderboard = remember(allSets) {
        allSets.filter { it.completed && it.weightKg > 0.0 }
            .groupBy { it.exerciseName }
            .mapValues { (_, list) -> list.maxBy { it.weightKg } }
            .entries
            .sortedByDescending { it.value.weightKg }
            .take(8)
    }
    val muscleFrequency = remember(allSets) {
        allSets.filter { it.completed }
            .groupBy { it.muscleGroup }
            .mapValues { (_, list) -> list.size }
            .entries
            .sortedByDescending { it.value }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Progress & Body",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Overload trends, PR leaderboard, Health Connect & transformation",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Training Volume Progression Chart
        item {
            LiquidGlassCard(cornerRadius = 26.dp, contentPadding = PaddingValues(16.dp), accentTint = ElectricCyan) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.TrendingUp, contentDescription = null, tint = ElectricCyan)
                    Text("Training Volume Trend", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (volumePoints.size >= 2) {
                    GlassLineChart(volumePoints, ElectricCyan, modifier = Modifier.fillMaxWidth().height(120.dp))
                } else {
                    Text(
                        "Complete 2+ workouts to unlock your progressive volume curve.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Health Connect & Manual Activity Card
        item {
            LiquidGlassCard(cornerRadius = 26.dp, contentPadding = PaddingValues(16.dp), accentTint = AuroraEmerald) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.HealthAndSafety, contentDescription = null, tint = AuroraEmerald)
                        Text("Health Connect & Cardio", style = MaterialTheme.typography.titleMedium)
                    }
                }
                if (hcMsg.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(hcMsg, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassPillButton(
                        text = "SYNC HEALTH",
                        icon = Icons.Outlined.HealthAndSafety,
                        accentColor = AuroraEmerald,
                        modifier = Modifier.weight(1f),
                        testTag = "sync_health_connect_button",
                        onClick = {
                            val app = context.applicationContext as? com.example.BetterEverydayApp
                            val mgr = app?.container?.healthConnectManager
                            if (mgr != null && mgr.isAvailable()) {
                                scope.launch {
                                    if (mgr.hasAllPermissions()) viewModel.syncHealthConnect()
                                    else hcPermissionLauncher.launch(mgr.requiredPermissions)
                                }
                            } else {
                                viewModel.syncHealthConnect()
                            }
                        }
                    )
                    LiquidGlassPillButton(
                        text = "LOG CARDIO",
                        icon = Icons.Outlined.DirectionsRun,
                        filled = false,
                        modifier = Modifier.weight(1f),
                        testTag = "log_activity_button",
                        onClick = { showLogActivity = true }
                    )
                }
                if (activities.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    activities.take(3).forEach { act ->
                        Text(
                            "• ${act.title}: ${act.durationMin} min • ${act.caloriesBurned} kcal (${act.intensity})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Body Transformation & Measurements Card
        item {
            LiquidGlassCard(cornerRadius = 26.dp, contentPadding = PaddingValues(16.dp), accentTint = SolarAmber) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.MonitorWeight, contentDescription = null, tint = SolarAmber)
                        Text("Body Transformation", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "${DateUtils.formatWeight((profile?.currentWeightKg ?: 75f).toDouble(), unit)} $unit",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SolarAmber
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (weightPoints.size >= 2) {
                    GlassLineChart(weightPoints, SolarAmber, modifier = Modifier.fillMaxWidth().height(100.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassPillButton(
                        text = "LOG STATS",
                        icon = Icons.Outlined.Add,
                        accentColor = SolarAmber,
                        modifier = Modifier.weight(1f),
                        testTag = "log_measurement_button",
                        onClick = { showLogMeasurement = true }
                    )
                    LiquidGlassPillButton(
                        text = "ADD PHOTO",
                        icon = Icons.Outlined.AddAPhoto,
                        filled = false,
                        modifier = Modifier.weight(1f),
                        testTag = "add_progress_photo_button",
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
                measurements.firstOrNull()?.let { latest ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Latest (${latest.dateIso}): ${DateUtils.formatWeight(latest.weightKg, unit)} $unit" +
                            (latest.bodyFatPct?.let { " • BF $it%" } ?: "") +
                            (latest.waistCm?.let { " • Waist ${it}cm" } ?: "") +
                            (latest.armsCm?.let { " • Arms ${it}cm" } ?: ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (photos.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        photos.take(6).forEach { p ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                AsyncImage(
                                    model = File(p.localPath),
                                    contentDescription = "Progress photo ${p.dateIso}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                                Text(p.dateIso.takeLast(5), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // PR Leaderboard
        item {
            LiquidGlassCard(cornerRadius = 26.dp, contentPadding = PaddingValues(16.dp), accentTint = PulseCoral) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = SolarAmber)
                    Text("PR Leaderboard", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (prLeaderboard.isEmpty()) {
                    Text(
                        "Complete weighted sets to track your all-time Personal Records.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    prLeaderboard.forEach { (name, best) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(name, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${DateUtils.formatWeight(best.weightKg, unit)} $unit × ${best.reps}",
                                style = MaterialTheme.typography.labelLarge,
                                color = SolarAmber
                            )
                        }
                    }
                }
            }
        }

        // Muscle Group Frequency Bars
        if (muscleFrequency.isNotEmpty()) {
            item {
                LiquidGlassCard(cornerRadius = 26.dp, contentPadding = PaddingValues(16.dp)) {
                    Text("Muscle Group Frequency (Completed Sets)", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    val maxSets = (muscleFrequency.maxOfOrNull { it.value } ?: 1).toFloat()
                    muscleFrequency.forEach { (group, count) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(group, modifier = Modifier.width(90.dp), style = MaterialTheme.typography.labelMedium)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(settings.activeColors.first().copy(alpha = 0.14f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((count / maxSets).coerceIn(0.05f, 1f))
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Brush.horizontalGradient(listOf(ElectricCyan, AuroraEmerald)))
                                )
                            }
                            Text(" $count", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showLogMeasurement) {
        LogMeasurementDialog(
            unit = unit,
            onDismiss = { showLogMeasurement = false },
            onSave = { m ->
                viewModel.saveMeasurement(m)
                showLogMeasurement = false
            }
        )
    }

    if (showLogActivity) {
        LogActivityDialog(
            onDismiss = { showLogActivity = false },
            onSave = { type, title, min, intensity ->
                viewModel.logActivity(type, title, min, intensity)
                showLogActivity = false
            }
        )
    }
}

@Composable
private fun GlassLineChart(
    points: List<Float>,
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val minVal = points.minOrNull() ?: 0f
        val maxVal = points.maxOrNull() ?: 1f
        val range = (maxVal - minVal).takeIf { it > 0f } ?: 1f
        val stepX = size.width / (points.size - 1).toFloat()

        val path = Path()
        val coords = points.mapIndexed { idx, v ->
            val x = idx * stepX
            val norm = (v - minVal) / range
            val y = size.height - (norm * (size.height - 20f) + 10f)
            Offset(x, y)
        }
        path.moveTo(coords.first().x, coords.first().y)
        coords.drop(1).forEach { path.lineTo(it.x, it.y) }

        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
        coords.forEach { pt ->
            drawCircle(color = color, radius = 7f, center = pt)
            drawCircle(color = Color.White, radius = 3f, center = pt)
        }
    }
}

@Composable
private fun LogMeasurementDialog(
    unit: String,
    onDismiss: () -> Unit,
    onSave: (BodyMeasurementEntity) -> Unit
) {
    var weight by remember { mutableStateOf("") }
    var bf by remember { mutableStateOf("") }
    var chest by remember { mutableStateOf("") }
    var waist by remember { mutableStateOf("") }
    var arms by remember { mutableStateOf("") }
    var forearms by remember { mutableStateOf("") }
    var shoulders by remember { mutableStateOf("") }
    var thighs by remember { mutableStateOf("") }
    var calves by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Body Measurements") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(weight, { weight = it }, label = { Text("Weight ($unit)") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(bf, { bf = it }, label = { Text("Body Fat %") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(chest, { chest = it }, label = { Text("Chest cm") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(waist, { waist = it }, label = { Text("Waist cm") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(arms, { arms = it }, label = { Text("Arms cm") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(forearms, { forearms = it }, label = { Text("Forearms cm") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(shoulders, { shoulders = it }, label = { Text("Shoulders cm") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(thighs, { thighs = it }, label = { Text("Thighs cm") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                OutlinedTextField(calves, { calves = it }, label = { Text("Calves cm") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
        },
        confirmButton = {
            TextButton(
                enabled = (weight.toDoubleOrNull() ?: 0.0) > 0.0,
                onClick = {
                    val kg = DateUtils.displayToKg(weight.toDoubleOrNull() ?: 75.0, unit)
                    onSave(
                        BodyMeasurementEntity(
                            id = "",
                            dateIso = DateUtils.todayIso(),
                            weightKg = kg,
                            bodyFatPct = bf.toDoubleOrNull(),
                            chestCm = chest.toDoubleOrNull(),
                            waistCm = waist.toDoubleOrNull(),
                            armsCm = arms.toDoubleOrNull(),
                            forearmsCm = forearms.toDoubleOrNull(),
                            shouldersCm = shoulders.toDoubleOrNull(),
                            thighsCm = thighs.toDoubleOrNull(),
                            calvesCm = calves.toDoubleOrNull()
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun LogActivityDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String) -> Unit
) {
    var type by remember { mutableStateOf("WALKING") }
    var title by remember { mutableStateOf("") }
    var min by remember { mutableStateOf("30") }
    var intensity by remember { mutableStateOf("MODERATE") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Manual Activity") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("WALKING", "RUNNING", "CYCLING", "CARDIO").forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.lowercase().replaceFirstChar { it.uppercase() }) })
                    }
                }
                OutlinedTextField(title, { title = it }, label = { Text("Title (optional)") }, singleLine = true)
                OutlinedTextField(min, { min = it }, label = { Text("Duration (minutes)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("LOW", "MODERATE", "HIGH").forEach { i ->
                        FilterChip(selected = intensity == i, onClick = { intensity = i }, label = { Text(i) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(type, title, min.toIntOrNull() ?: 30, intensity) }) { Text("Log") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
