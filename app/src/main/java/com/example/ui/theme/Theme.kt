package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.preferences.LiquidGlassSettings

private val DarkColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianBlack,
    secondary = AuroraEmerald,
    onSecondary = ObsidianBlack,
    tertiary = PrismViolet,
    onTertiary = PureInk,
    background = ObsidianBlack,
    onBackground = PureInk,
    surface = MidnightSlate,
    onSurface = PureInk,
    surfaceVariant = Color(0xFF151C2C),
    onSurfaceVariant = MutedInk,
    outline = Color(0x33FFFFFF),
    outlineVariant = Color(0x1FFFFFFF),
    error = StatusRed,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0077CC),
    onPrimary = Color.White,
    secondary = Color(0xFF059669),
    onSecondary = Color.White,
    tertiary = Color(0xFF6D28D9),
    onTertiary = Color.White,
    background = PearlLight,
    onBackground = SlateInk,
    surface = FrostWhite,
    onSurface = SlateInk,
    surfaceVariant = Color(0xFFE6EDF8),
    onSurfaceVariant = SlateMuted,
    outline = Color(0x280B1220),
    outlineVariant = Color(0x160B1220),
    error = StatusRed,
    onError = Color.White
)

val BetterEverydayShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

val LocalLiquidGlassSettings = staticCompositionLocalOf { LiquidGlassSettings() }

@Composable
fun BetterEverydayTheme(
    settings: LiquidGlassSettings = LiquidGlassSettings(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (settings.darkMode) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !settings.darkMode
                controller.isAppearanceLightNavigationBars = !settings.darkMode
            }
        }
    }

    CompositionLocalProvider(LocalLiquidGlassSettings provides settings) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = BetterEverydayShapes,
            content = content
        )
    }
}
