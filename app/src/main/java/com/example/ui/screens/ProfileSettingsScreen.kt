package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BetterEverydayApp
import com.example.data.export.DataExportHelper
import com.example.data.local.UserProfileEntity
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalLiquidGlassSettings
import com.example.ui.theme.SolarAmber
import com.example.ui.theme.StatusRed
import com.example.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

@Composable
fun ProfileSettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenCustomizer: () -> Unit,
    onSignedOut: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = LocalLiquidGlassSettings.current
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val prefsRepo = (context.applicationContext as BetterEverydayApp).container.themePreferences
    val appDb = (context.applicationContext as BetterEverydayApp).container.database
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val p = profile ?: UserProfileEntity()
    var name by remember(p.displayName) { mutableStateOf(p.displayName) }
    var age by remember(p.age) { mutableStateOf(p.age.toString()) }
    var heightCm by remember(p.heightCm) { mutableStateOf(p.heightCm.toInt().toString()) }
    var targetWeight by remember(p.targetWeightKg) { mutableStateOf(p.targetWeightKg.toString()) }
    var unit by remember(p.weightUnit) { mutableStateOf(p.weightUnit) }
    var kcal by remember(p.targetCalories) { mutableStateOf(p.targetCalories.toString()) }
    var protein by remember(p.targetProteinG) { mutableStateOf(p.targetProteinG.toString()) }
    var carbs by remember(p.targetCarbsG) { mutableStateOf(p.targetCarbsG.toString()) }
    var fat by remember(p.targetFatG) { mutableStateOf(p.targetFatG.toString()) }
    var water by remember(p.targetWaterMl) { mutableStateOf(p.targetWaterMl.toString()) }
    var steps by remember(p.targetSteps) { mutableStateOf(p.targetSteps.toString()) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Column {
                    Text("Profile & Settings", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        Firebase.auth.currentUser?.email ?: "Signed in",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Liquid Glass Studio shortcut
        item {
            LiquidGlassCard(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(16.dp),
                accentTint = settings.activeColors.first(),
                onClick = onOpenCustomizer
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Palette, contentDescription = null, tint = settings.activeColors.first())
                        Column {
                            Text("Liquid Glass UI Customizer", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${settings.preset.displayName} • Gyro ${if (settings.gyroEnabled) "ON" else "OFF"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text("EDIT", style = MaterialTheme.typography.labelLarge, color = settings.activeColors.first())
                }
            }
        }

        // Profile & Targets
        item {
            LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
                Text("Athlete Profile & Daily Targets", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(name, { name = it }, label = { Text("Display Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(age, { age = it }, label = { Text("Age") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(heightCm, { heightCm = it }, label = { Text("Height cm") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(targetWeight, { targetWeight = it }, label = { Text("Goal kg") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = unit == "KG", onClick = { unit = "KG" }, label = { Text("kg") })
                    FilterChip(selected = unit == "LB", onClick = { unit = "LB" }, label = { Text("lb") })
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(kcal, { kcal = it }, label = { Text("Calories") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(protein, { protein = it }, label = { Text("Protein g") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(carbs, { carbs = it }, label = { Text("Carbs g") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(fat, { fat = it }, label = { Text("Fat g") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(water, { water = it }, label = { Text("Water ml") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(steps, { steps = it }, label = { Text("Daily Steps") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                Spacer(modifier = Modifier.height(12.dp))
                LiquidGlassPillButton(
                    text = "SAVE PROFILE & TARGETS",
                    icon = Icons.Outlined.Save,
                    accentColor = AuroraEmerald,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "save_profile_button",
                    onClick = {
                        viewModel.saveProfile(
                            p.copy(
                                displayName = name.ifBlank { "Athlete" },
                                age = age.toIntOrNull() ?: p.age,
                                heightCm = heightCm.toFloatOrNull() ?: p.heightCm,
                                targetWeightKg = targetWeight.toFloatOrNull() ?: p.targetWeightKg,
                                weightUnit = unit,
                                targetCalories = kcal.toIntOrNull() ?: p.targetCalories,
                                targetProteinG = protein.toIntOrNull() ?: p.targetProteinG,
                                targetCarbsG = carbs.toIntOrNull() ?: p.targetCarbsG,
                                targetFatG = fat.toIntOrNull() ?: p.targetFatG,
                                targetWaterMl = water.toIntOrNull() ?: p.targetWaterMl,
                                targetSteps = steps.toIntOrNull() ?: p.targetSteps
                            )
                        )
                    }
                )
            }
        }

        // Rest Timer & Reminders
        item {
            LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Notifications, contentDescription = null, tint = SolarAmber)
                    Text("Gym Timer & Reminders", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(modifier = Modifier.height(8.dp))
                ToggleRow("Auto-start Rest Timer", settings.restTimerAutoStart) {
                    scope.launch { prefsRepo.updateRestAutoStart(it) }
                }
                ToggleRow("Rest Timer Sound", settings.restSoundEnabled) {
                    scope.launch { prefsRepo.updateRestSound(it) }
                }
                ToggleRow("Rest Timer Vibration", settings.restVibrationEnabled) {
                    scope.launch { prefsRepo.updateRestVibration(it) }
                }
                ToggleRow("Workout Reminders", settings.workoutReminderEnabled) { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    scope.launch {
                        prefsRepo.updateReminders(enabled, settings.workoutReminderTime, settings.mealReminderEnabled, settings.waterReminderEnabled, settings.restDayReminderEnabled)
                    }
                }
            }
        }

        // Cloud Sync & Export
        item {
            LiquidGlassCard(cornerRadius = 24.dp, contentPadding = PaddingValues(16.dp), accentTint = ElectricCyan) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.CloudSync, contentDescription = null, tint = ElectricCyan)
                    Column {
                        Text("Cloud Sync & Backup", style = MaterialTheme.typography.titleMedium)
                        Text(syncState.statusText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LiquidGlassPillButton(
                    text = if (syncState.syncing) "SYNCING..." else "SYNC TO CLOUD NOW",
                    icon = Icons.Outlined.CloudSync,
                    accentColor = ElectricCyan,
                    enabled = !syncState.syncing,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "cloud_sync_button",
                    onClick = { viewModel.syncNow() }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LiquidGlassPillButton(
                        text = "EXPORT JSON",
                        icon = Icons.Outlined.Download,
                        filled = false,
                        modifier = Modifier.weight(1f),
                        testTag = "export_json_button",
                        onClick = {
                            scope.launch {
                                val file = DataExportHelper.exportJson(context, appDb)
                                DataExportHelper.shareFile(context, file, "application/json")
                            }
                        }
                    )
                    LiquidGlassPillButton(
                        text = "EXPORT CSV",
                        icon = Icons.Outlined.Download,
                        filled = false,
                        modifier = Modifier.weight(1f),
                        testTag = "export_csv_button",
                        onClick = {
                            scope.launch {
                                val file = DataExportHelper.exportCsv(context, appDb)
                                DataExportHelper.shareFile(context, file, "text/csv")
                            }
                        }
                    )
                }
            }
        }

        // Sign Out
        item {
            LiquidGlassPillButton(
                text = "SIGN OUT",
                icon = Icons.AutoMirrored.Outlined.Logout,
                accentColor = StatusRed,
                modifier = Modifier.fillMaxWidth(),
                testTag = "sign_out_button",
                onClick = {
                    signOutUser(credentialManager, scope, onComplete = onSignedOut)
                }
            )
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
