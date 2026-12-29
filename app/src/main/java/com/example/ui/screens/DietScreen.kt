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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.DietLogEntryEntity
import com.example.data.local.FoodItemEntity
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassMacroBar
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.LocalLiquidGlassSettings
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.SolarAmber
import com.example.viewmodel.MainViewModel
import kotlin.math.roundToInt

@Composable
fun DietScreen(viewModel: MainViewModel) {
    val settings = LocalLiquidGlassSettings.current
    val haptics = LocalHapticFeedback.current

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val regimes by viewModel.regimes.collectAsStateWithLifecycle()
    val foods by viewModel.foods.collectAsStateWithLifecycle()
    val dietLogs by viewModel.todayDietLogs.collectAsStateWithLifecycle()
    val wellness by viewModel.todayWellness.collectAsStateWithLifecycle()
    val onlineResults by viewModel.onlineSearchResults.collectAsStateWithLifecycle()
    val onlineSearching by viewModel.onlineSearching.collectAsStateWithLifecycle()

    val activeRegime = regimes.firstOrNull { it.id == profile?.activeDietRegimeId } ?: regimes.firstOrNull()
    val targetKcal = profile?.targetCalories ?: 2650
    val targetP = profile?.targetProteinG ?: 175
    val targetC = profile?.targetCarbsG ?: 310
    val targetF = profile?.targetFatG ?: 72
    val targetFib = profile?.targetFiberG ?: 32
    val targetWater = profile?.targetWaterMl ?: 3200
    val waterMl = wellness?.waterMl ?: 0

    val eaten = dietLogs.filter { it.eaten }
    val consumedKcal = eaten.sumOf { it.calories }.roundToInt()
    val consumedP = eaten.sumOf { it.proteinG }.toFloat()
    val consumedC = eaten.sumOf { it.carbsG }.toFloat()
    val consumedF = eaten.sumOf { it.fatG }.toFloat()
    val consumedFib = eaten.sumOf { it.fiberG }.toFloat()
    val remaining = (targetKcal - consumedKcal).coerceAtLeast(0)

    var showFoodPickerForSlot by remember { mutableStateOf<String?>(null) }
    var swapEntry by remember { mutableStateOf<DietLogEntryEntity?>(null) }
    var qtyEditEntry by remember { mutableStateOf<DietLogEntryEntity?>(null) }
    var showCreateFoodDialog by remember { mutableStateOf(false) }
    var showCreateRegimeDialog by remember { mutableStateOf(false) }

    val groupedMeals = remember(dietLogs) {
        dietLogs.groupBy { it.slotName }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 112.dp),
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
                        text = "Diet Regime",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = activeRegime?.name ?: "My Daily Diet",
                        style = MaterialTheme.typography.bodySmall,
                        color = AuroraEmerald
                    )
                }
                Row {
                    IconButton(
                        onClick = { showCreateFoodDialog = true },
                        modifier = Modifier.testTag("create_custom_food_button")
                    ) {
                        Icon(Icons.Outlined.Fastfood, contentDescription = "Create custom food", tint = SolarAmber)
                    }
                    IconButton(
                        onClick = { showCreateRegimeDialog = true },
                        modifier = Modifier.testTag("create_diet_regime_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = "Create regime", tint = AuroraEmerald)
                    }
                }
            }
        }

        // Regime switcher strip
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                regimes.forEach { r ->
                    val selected = r.id == activeRegime?.id
                    Row(
                        modifier = Modifier
                            .testTag("regime_chip_${r.id}")
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) AuroraEmerald.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f))
                            .border(
                                width = if (selected) 1.4.dp else 0.7.dp,
                                color = if (selected) AuroraEmerald else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { viewModel.switchRegime(r.id) }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Column {
                            Text(r.name, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            Text("${r.modeLabel} • ${r.targetCalories} kcal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (selected) {
                            Icon(
                                Icons.Outlined.ContentCopy,
                                contentDescription = "Duplicate regime",
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { viewModel.duplicateRegime(r) },
                                tint = AuroraEmerald
                            )
                        }
                    }
                }
            }
        }

        // Live macro summary
        item {
            LiquidGlassCard(
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(16.dp),
                accentTint = AuroraEmerald
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Consumed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$consumedKcal", style = MaterialTheme.typography.titleLarge, color = PulseCoral)
                    }
                    Column {
                        Text("Target", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$targetKcal", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Column {
                        Text("Remaining", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$remaining kcal", style = MaterialTheme.typography.titleLarge, color = AuroraEmerald)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                LiquidGlassMacroBar("Protein", consumedP, targetP.toFloat(), "g", AuroraEmerald)
                Spacer(modifier = Modifier.height(8.dp))
                LiquidGlassMacroBar("Carbs", consumedC, targetC.toFloat(), "g", ElectricCyan)
                Spacer(modifier = Modifier.height(8.dp))
                LiquidGlassMacroBar("Fat", consumedF, targetF.toFloat(), "g", SolarAmber)
                Spacer(modifier = Modifier.height(8.dp))
                LiquidGlassMacroBar("Fiber", consumedFib, targetFib.toFloat(), "g", Color(0xFFA78BFA))
            }
        }

        // Hydration tracker card
        item {
            LiquidGlassCard(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(14.dp),
                accentTint = ElectricCyan
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.WaterDrop, contentDescription = null, tint = ElectricCyan)
                        Column {
                            Text("Hydration • $waterMl / $targetWater ml", style = MaterialTheme.typography.titleSmall)
                            Text("Cup size: ${settings.waterCupMl} ml", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.addWater(-settings.waterCupMl) }) {
                            Icon(Icons.Outlined.Remove, contentDescription = "Remove water", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.addWater(settings.waterCupMl)
                            },
                            modifier = Modifier.testTag("diet_add_water_button")
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add water", tint = ElectricCyan)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                LiquidGlassMacroBar("Water", waterMl.toFloat(), targetWater.toFloat(), "ml", ElectricCyan)
            }
        }

        // Quick Add Extra button
        item {
            LiquidGlassPillButton(
                text = "LOG FOOD / SEARCH DATABASE",
                icon = Icons.Outlined.Search,
                accentColor = settings.activeColors.first(),
                modifier = Modifier.fillMaxWidth(),
                testTag = "open_food_search_button",
                onClick = { showFoodPickerForSlot = "Extra" }
            )
        }

        // Meal slot cards
        items(groupedMeals.entries.toList(), key = { it.key }) { (slotName, entries) ->
            val allEaten = entries.isNotEmpty() && entries.all { it.eaten }
            val slotKcal = entries.sumOf { it.calories }.roundToInt()
            val slotP = entries.sumOf { it.proteinG }.roundToInt()

            LiquidGlassCard(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(14.dp),
                accentTint = if (allEaten) AuroraEmerald else null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(slotName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "$slotKcal kcal • ${slotP}g protein",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (allEaten) AuroraEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { viewModel.saveMealCombo("$slotName Combo", entries) }) {
                            Icon(Icons.Outlined.BookmarkAdd, contentDescription = "Save combo", tint = SolarAmber, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { showFoodPickerForSlot = slotName }) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add food to $slotName", tint = ElectricCyan, modifier = Modifier.size(20.dp))
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.markSlotEaten(entries, !allEaten)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(if (allEaten) AuroraEmerald else Color.White.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = "Mark slot eaten",
                                    tint = if (allEaten) Color(0xFF05070E) else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                entries.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    item.eaten -> AuroraEmerald.copy(alpha = 0.12f)
                                    item.skipped -> Color.White.copy(alpha = 0.03f)
                                    else -> Color.White.copy(alpha = 0.06f)
                                }
                            )
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.toggleMealEaten(item)
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.foodName + if (item.estimated) " (est.)" else "",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (item.skipped) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (item.skipped) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${if (item.quantity % 1.0 == 0.0) item.quantity.toInt() else item.quantity}${item.unitLabel} • ${item.calories.roundToInt()} kcal • P ${item.proteinG.roundToInt()}g",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { qtyEditEntry = item }) {
                            Icon(Icons.Outlined.Restaurant, contentDescription = "Edit quantity", tint = ElectricCyan, modifier = Modifier.size(16.dp))
                        }
                        IconButton(onClick = { swapEntry = item }) {
                            Icon(Icons.Outlined.SwapHoriz, contentDescription = "Swap food", tint = SolarAmber, modifier = Modifier.size(18.dp))
                        }
                        if (item.extra) {
                            IconButton(onClick = { viewModel.deleteMealEntry(item.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Food Picker Dialog (local offline DB + optional Open Food Facts online lookup)
    showFoodPickerForSlot?.let { slotName ->
        FoodPickerDialog(
            title = "Add Food to $slotName",
            foods = foods,
            onlineResults = onlineResults,
            onlineSearching = onlineSearching,
            onSearchOnline = { viewModel.searchOnlineFoods(it) },
            onToggleFavorite = { viewModel.toggleFoodFavorite(it) },
            onSelect = { food, qty ->
                if (food.id.startsWith("off_")) viewModel.importOnlineFood(food, slotName)
                else viewModel.addFoodToToday(slotName, food, qty, isExtra = slotName == "Extra")
                showFoodPickerForSlot = null
            },
            onDismiss = { showFoodPickerForSlot = null }
        )
    }

    // Swap Food Dialog
    swapEntry?.let { entry ->
        FoodPickerDialog(
            title = "Swap ${entry.foodName}",
            foods = foods,
            onlineResults = onlineResults,
            onlineSearching = onlineSearching,
            onSearchOnline = { viewModel.searchOnlineFoods(it) },
            onToggleFavorite = { viewModel.toggleFoodFavorite(it) },
            onSelect = { food, qty ->
                viewModel.swapMealFood(entry, food, qty)
                swapEntry = null
            },
            onDismiss = { swapEntry = null }
        )
    }

    // Quantity edit dialog
    qtyEditEntry?.let { entry ->
        var qtyText by remember { mutableStateOf(entry.quantity.toString()) }
        AlertDialog(
            onDismissRequest = { qtyEditEntry = null },
            title = { Text("Adjust ${entry.foodName}") },
            text = {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = { Text("Quantity (${entry.unitLabel})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = qtyText.toDoubleOrNull()
                    if (v != null && v > 0) viewModel.updateMealQty(entry, v)
                    qtyEditEntry = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.toggleMealSkipped(entry)
                    qtyEditEntry = null
                }) { Text(if (entry.skipped) "Unskip" else "Skip") }
            }
        )
    }

    if (showCreateFoodDialog) {
        CreateCustomFoodDialog(
            onDismiss = { showCreateFoodDialog = false },
            onCreate = { name, size, unit, kcal, p, c, f, fib, est ->
                viewModel.createCustomFood(name, size, unit, kcal, p, c, f, fib, est)
                showCreateFoodDialog = false
            }
        )
    }

    if (showCreateRegimeDialog) {
        CreateDietRegimeDialog(
            onDismiss = { showCreateRegimeDialog = false },
            onCreate = { name, mode, kcal, p, c, f, fib ->
                viewModel.createRegime(name, mode, kcal, p, c, f, fib)
                showCreateRegimeDialog = false
            }
        )
    }
}

@Composable
private fun FoodPickerDialog(
    title: String,
    foods: List<FoodItemEntity>,
    onlineResults: List<FoodItemEntity>,
    onlineSearching: Boolean,
    onSearchOnline: (String) -> Unit,
    onToggleFavorite: (FoodItemEntity) -> Unit,
    onSelect: (FoodItemEntity, Double) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(foods, query) {
        if (query.isBlank()) foods
        else foods.filter { it.name.contains(query, ignoreCase = true) || it.category.contains(query, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search Indian / global foods") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${filtered.size} offline foods", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TextButton(
                        enabled = query.isNotBlank() && !onlineSearching,
                        onClick = { onSearchOnline(query) }
                    ) {
                        if (onlineSearching) CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        else {
                            Icon(Icons.Outlined.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Online Lookup")
                        }
                    }
                }
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    (onlineResults + filtered).take(40).forEach { food ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelect(food, food.servingSize) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    food.name + if (food.estimated) " (est.)" else "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${food.servingSize.toInt()}${food.servingUnit} • ${food.calories.roundToInt()} kcal • P ${food.proteinG.roundToInt()}g • C ${food.carbsG.roundToInt()}g • F ${food.fatG.roundToInt()}g",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!food.id.startsWith("off_")) {
                                IconButton(onClick = { onToggleFavorite(food) }) {
                                    Icon(
                                        if (food.favorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Favorite",
                                        tint = if (food.favorite) PulseCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun CreateCustomFoodDialog(
    onDismiss: () -> Unit,
    onCreate: (String, Double, String, Double, Double, Double, Double, Double, Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var size by remember { mutableStateOf("100") }
    var unit by remember { mutableStateOf("g") }
    var kcal by remember { mutableStateOf("") }
    var p by remember { mutableStateOf("") }
    var c by remember { mutableStateOf("") }
    var f by remember { mutableStateOf("") }
    var fib by remember { mutableStateOf("0") }
    var estimated by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Food") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Food Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(size, { size = it }, label = { Text("Serving") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(unit, { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(kcal, { kcal = it }, label = { Text("kcal") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(p, { p = it }, label = { Text("Protein g") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(c, { c = it }, label = { Text("Carbs g") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(f, { f = it }, label = { Text("Fat g") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(fib, { fib = it }, label = { Text("Fiber g") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    FilterChip(selected = estimated, onClick = { estimated = !estimated }, label = { Text("Est.") })
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onCreate(
                        name,
                        size.toDoubleOrNull() ?: 100.0,
                        unit,
                        kcal.toDoubleOrNull() ?: 0.0,
                        p.toDoubleOrNull() ?: 0.0,
                        c.toDoubleOrNull() ?: 0.0,
                        f.toDoubleOrNull() ?: 0.0,
                        fib.toDoubleOrNull() ?: 0.0,
                        estimated
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CreateDietRegimeDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, Int, Int, Int, Int, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var mode by remember { mutableStateOf("Lean Bulk") }
    var kcal by remember { mutableStateOf("2600") }
    var p by remember { mutableStateOf("170") }
    var c by remember { mutableStateOf("300") }
    var f by remember { mutableStateOf("70") }
    var fib by remember { mutableStateOf("32") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Diet Regime") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Regime Name") }, singleLine = true)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Lean Bulk", "Cut", "Maintain", "Custom").forEach { m ->
                        FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(kcal, { kcal = it }, label = { Text("kcal") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(p, { p = it }, label = { Text("Protein") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(c, { c = it }, label = { Text("Carbs") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(f, { f = it }, label = { Text("Fat") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
                OutlinedTextField(fib, { fib = it }, label = { Text("Fiber (g)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onCreate(
                        name, mode,
                        kcal.toIntOrNull() ?: 2600,
                        p.toIntOrNull() ?: 170,
                        c.toIntOrNull() ?: 300,
                        f.toIntOrNull() ?: 70,
                        fib.toIntOrNull() ?: 32
                    )
                }
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
