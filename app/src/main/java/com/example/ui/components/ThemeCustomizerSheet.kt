package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AuroraPreset
import com.example.data.preferences.LiquidGlassSettings
import com.example.data.preferences.ThemePreferencesRepository
import com.example.ui.theme.LocalLiquidGlassSettings
import kotlinx.coroutines.launch

private val CustomPaletteSwatches = listOf(
    0xFF00D4FFL, 0xFF00FF9CL, 0xFF3B82F6L, 0xFF7C3AEDL,
    0xFFFF3CACL, 0xFFFF5E62L, 0xFFFF9966L, 0xFFFFB800L,
    0xFF22C55EL, 0xFF14B8A6L, 0xFFEC4899L, 0xFF94A3B8L
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeCustomizerSheet(
    prefsRepo: ThemePreferencesRepository,
    onDismiss: () -> Unit
) {
    val settings = LocalLiquidGlassSettings.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCustomSlot by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (settings.darkMode) Color(0xFF0B1020) else Color(0xFFF3F7FD),
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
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
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = settings.activeColors.first()
                    )
                    Text(
                        text = "Liquid Glass Studio",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_theme_customizer")
                ) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close customizer")
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live interactive preview card
            LiquidGlassCard(
                contentPadding = PaddingValues(18.dp),
                accentTint = settings.activeColors.first()
            ) {
                Text(
                    text = "LIVE PREVIEW • TILT DEVICE",
                    style = MaterialTheme.typography.labelSmall,
                    color = settings.activeColors.first()
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = settings.preset.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Opacity ${(settings.glassOpacity * 100).toInt()}% • Blur ${(settings.glassBlurIntensity * 100).toInt()}% • Gyro ${(settings.gyroIntensity * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Dark / Light Mode toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (settings.darkMode) Icons.Outlined.DarkMode else Icons.Outlined.LightMode,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    Column {
                        Text("Appearance", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (settings.darkMode) "OLED Dark Glass" else "Luminous Pearl Light",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = settings.darkMode,
                    onCheckedChange = { scope.launch { prefsRepo.updateDarkMode(it) } },
                    modifier = Modifier.testTag("theme_dark_mode_switch")
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Aurora Rainbow Presets",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AuroraPreset.entries.forEach { preset ->
                    val isSelected = settings.preset == preset
                    val colors = preset.toComposeColors(
                        listOf(settings.customColor1, settings.customColor2, settings.customColor3, settings.customColor4)
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .testTag("preset_${preset.name.lowercase()}")
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                width = if (isSelected) 2.dp else 0.8.dp,
                                color = if (isSelected) colors.first() else MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { scope.launch { prefsRepo.updatePreset(preset) } }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Brush.sweepGradient(colors + colors.first())),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = preset.displayName.split(" ").first(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Custom 4-color picker
            Text(
                text = "Custom Aura Colors (tap slot then swatch)",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val slots = listOf(
                    settings.customColor1,
                    settings.customColor2,
                    settings.customColor3,
                    settings.customColor4
                )
                slots.forEachIndexed { index, argb ->
                    val active = selectedCustomSlot == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(argb))
                            .border(
                                width = if (active) 2.5.dp else 0.8.dp,
                                color = if (active) Color.White else Color.White.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { selectedCustomSlot = index },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "C${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CustomPaletteSwatches.forEach { swatch ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                scope.launch { prefsRepo.updateCustomColor(selectedCustomSlot, swatch) }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(swatch))
                                .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Sliders
            CustomizerSliderRow(
                label = "Background Animation Speed",
                valueText = "${(settings.animationSpeed * 100).toInt()}%",
                value = settings.animationSpeed,
                valueRange = 0.05f..1.5f,
                accent = settings.activeColors.first(),
                onValueChange = { scope.launch { prefsRepo.updateAnimationSpeed(it) } }
            )
            CustomizerSliderRow(
                label = "Glass Blur Intensity",
                valueText = "${(settings.glassBlurIntensity * 100).toInt()}%",
                value = settings.glassBlurIntensity,
                valueRange = 0f..1f,
                accent = settings.activeColors.getOrElse(1) { settings.activeColors.first() },
                onValueChange = { scope.launch { prefsRepo.updateGlassBlur(it) } }
            )
            CustomizerSliderRow(
                label = "Glass Opacity",
                valueText = "${(settings.glassOpacity * 100).toInt()}%",
                value = settings.glassOpacity,
                valueRange = 0.06f..0.28f,
                accent = settings.activeColors.getOrElse(2) { settings.activeColors.first() },
                onValueChange = { scope.launch { prefsRepo.updateGlassOpacity(it) } }
            )
            CustomizerSliderRow(
                label = "Gyro Reflection Intensity",
                valueText = "${(settings.gyroIntensity * 100).toInt()}%",
                value = settings.gyroIntensity,
                valueRange = 0f..1f,
                accent = settings.activeColors.first(),
                onValueChange = { scope.launch { prefsRepo.updateGyroIntensity(it) } }
            )

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ScreenRotation,
                        contentDescription = null,
                        tint = settings.activeColors.first()
                    )
                    Column {
                        Text("Gyro Specular Reflections", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Dynamic tilt sheen with idle shimmer fallback",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = settings.gyroEnabled,
                    onCheckedChange = { scope.launch { prefsRepo.updateGyroEnabled(it) } },
                    modifier = Modifier.testTag("gyro_enabled_switch")
                )
            }
        }
    }
}

@Composable
private fun CustomizerSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, style = MaterialTheme.typography.labelLarge, color = accent)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = accent.copy(alpha = 0.22f)
            )
        )
    }
}
