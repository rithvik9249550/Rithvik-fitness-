package com.example.ui.components

import android.os.Build
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalLiquidGlassSettings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val LocalGyroTiltState = staticCompositionLocalOf<State<Offset>> {
    androidx.compose.runtime.mutableStateOf(Offset.Zero)
}

@Composable
fun ProvideGyroTilt(content: @Composable () -> Unit) {
    val settings = LocalLiquidGlassSettings.current
    val tilt = rememberGyroTiltState(enabled = settings.gyroEnabled)
    CompositionLocalProvider(LocalGyroTiltState provides tilt, content = content)
}

/**
 * Animated multi-rainbow radial mesh aura behind all Liquid Glass surfaces.
 */
@Composable
fun AmbientAuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val settings = LocalLiquidGlassSettings.current
    val colors = settings.activeColors
    val speed = settings.animationSpeed.coerceAtLeast(0.05f)
    val durationMs = (18000f / speed).toInt().coerceIn(5000, 36000)

    val transition = rememberInfiniteTransition(label = "aurora")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_phase"
    )

    val baseBg = if (settings.darkMode) Color(0xFF04060D) else Color(0xFFF0F5FC)
    val orbAlpha = if (settings.darkMode) 0.34f else 0.28f

    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && settings.glassBlurIntensity > 0.05f) {
        Modifier.blur((28f + settings.glassBlurIntensity * 52f).dp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier)
                .graphicsLayer { alpha = if (settings.darkMode) 0.95f else 0.85f }
        ) {
            val w = size.width
            val h = size.height
            val c1 = colors.getOrElse(0) { Color(0xFF00D4FF) }
            val c2 = colors.getOrElse(1) { Color(0xFF00FF9C) }
            val c3 = colors.getOrElse(2) { Color(0xFF7C3AED) }
            val c4 = colors.getOrElse(3) { Color(0xFF00A3FF) }

            val p1 = Offset(w * (0.22f + 0.16f * cos(phase)), h * (0.16f + 0.10f * sin(phase)))
            val p2 = Offset(w * (0.82f + 0.14f * sin(phase * 0.9f)), h * (0.28f + 0.14f * cos(phase * 0.8f)))
            val p3 = Offset(w * (0.30f + 0.18f * sin(phase * 1.1f + 1.4f)), h * (0.72f + 0.12f * cos(phase)))
            val p4 = Offset(w * (0.78f + 0.15f * cos(phase * 0.7f + 2.2f)), h * (0.84f + 0.10f * sin(phase * 1.2f)))

            val radius = maxOf(w, h) * 0.62f

            drawCircle(
                brush = Brush.radialGradient(listOf(c1.copy(alpha = orbAlpha), Color.Transparent), p1, radius),
                radius = radius,
                center = p1
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(c2.copy(alpha = orbAlpha * 0.85f), Color.Transparent), p2, radius * 0.9f),
                radius = radius * 0.9f,
                center = p2
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(c3.copy(alpha = orbAlpha * 0.8f), Color.Transparent), p3, radius * 0.95f),
                radius = radius * 0.95f,
                center = p3
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(c4.copy(alpha = orbAlpha * 0.75f), Color.Transparent), p4, radius * 0.85f),
                radius = radius * 0.85f,
                center = p4
            )
        }
        content()
    }
}

/**
 * Apple Liquid Glass (iOS 26 inspired) translucent frosted card with gyro-reactive
 * specular sheen across its surface and 0.8.dp hairline border.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    accentTint: Color? = null,
    content: @Composable ColumnScopeContent.() -> Unit
) {
    val settings = LocalLiquidGlassSettings.current
    val tiltState = LocalGyroTiltState.current
    val shape = RoundedCornerShape(cornerRadius)

    val idleTransition = rememberInfiniteTransition(label = "glass_shimmer")
    val idlePhase by idleTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idle_shimmer"
    )

    val isDark = settings.darkMode
    val surfaceBaseColor = if (isDark) Color(0xFFFFFFFF) else Color(0xFFFFFFFF)
    val baseAlpha = if (isDark) settings.glassOpacity else (settings.glassOpacity * 2.6f).coerceIn(0.45f, 0.82f)
    val sheenScale = if (settings.gyroEnabled) settings.gyroIntensity else 0.15f

    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        surfaceBaseColor.copy(alpha = (baseAlpha + 0.05f).coerceAtMost(0.92f)),
                        (accentTint ?: surfaceBaseColor).copy(alpha = (baseAlpha * (if (accentTint != null) 1.05f else 0.72f)).coerceAtMost(0.86f))
                    )
                )
            )
            .drawWithContent {
                drawContent()
                val tilt = tiltState.value
                val tx = if (tilt != Offset.Zero) tilt.x else idlePhase * 0.55f
                val ty = if (tilt != Offset.Zero) tilt.y else -idlePhase * 0.35f
                val cx = size.width * (0.5f + tx * 0.42f)
                val cy = size.height * (0.5f + ty * 0.42f)
                val corner = cornerRadius.toPx()

                if (sheenScale > 0.02f) {
                    // Inner specular reflection wash
                    val sheenColors = if (isDark) {
                        listOf(
                            Color.White.copy(alpha = 0.14f * sheenScale),
                            settings.activeColors.first().copy(alpha = 0.06f * sheenScale),
                            Color.Transparent
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.55f * sheenScale),
                            settings.activeColors.first().copy(alpha = 0.07f * sheenScale),
                            Color.Transparent
                        )
                    }
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = sheenColors,
                            center = Offset(cx, cy),
                            radius = maxOf(size.width, size.height) * 0.85f
                        ),
                        cornerRadius = CornerRadius(corner, corner)
                    )
                }

                // Crisp 0.8.dp iridescent hairline border shifted by gyro
                val borderStart = Offset(size.width * (0.2f + tx * 0.35f), 0f)
                val borderEnd = Offset(size.width * (0.8f - tx * 0.35f), size.height)
                val borderColors = if (isDark) {
                    listOf(
                        Color.White.copy(alpha = (0.28f + 0.22f * sheenScale).coerceAtMost(0.65f)),
                        settings.activeColors.first().copy(alpha = 0.22f * sheenScale),
                        Color.White.copy(alpha = 0.08f),
                        settings.activeColors.getOrElse(1) { Color.White }.copy(alpha = 0.20f * sheenScale)
                    )
                } else {
                    listOf(
                        Color.White.copy(alpha = 0.90f),
                        settings.activeColors.first().copy(alpha = 0.25f),
                        Color(0xFF0B1220).copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.65f)
                    )
                }
                drawRoundRect(
                    brush = Brush.linearGradient(borderColors, start = borderStart, end = borderEnd),
                    cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = 0.85.dp.toPx())
                )
            }
            .then(clickMod)
            .padding(contentPadding)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            ColumnScopeContent(this).content()
        }
    }
}

class ColumnScopeContent(private val scope: androidx.compose.foundation.layout.ColumnScope) :
    androidx.compose.foundation.layout.ColumnScope by scope

@Composable
fun LiquidGlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    filled: Boolean = true,
    enabled: Boolean = true,
    testTag: String? = null
) {
    val shape = RoundedCornerShape(999.dp)
    val contentColor = if (filled) {
        if (accentColor.luminanceSafe() > 0.55f) Color(0xFF05070E) else Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val bgBrush = if (filled && enabled) {
        Brush.horizontalGradient(
            listOf(accentColor, accentColor.copy(alpha = 0.80f))
        )
    } else if (!enabled) {
        Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
            )
        )
    } else {
        Brush.horizontalGradient(
            listOf(
                Color.White.copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.07f)
            )
        )
    }

    val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier
    Box(
        modifier = modifier
            .then(tagMod)
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .clip(shape)
            .background(bgBrush)
            .border(
                width = 0.8.dp,
                color = if (filled) Color.White.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline,
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun Color.luminanceSafe(): Float {
    return 0.2126f * red + 0.7152f * green + 0.0722f * blue
}

/**
 * Apple Fitness-style circular progress ring drawn on Canvas with smooth spring animation.
 */
@Composable
fun LiquidGlassProgressRing(
    progress: Float,
    color: Color,
    label: String,
    valueText: String,
    subText: String,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 10.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "ring_progress"
    )
    val trackColor = color.copy(alpha = 0.16f)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(74.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = strokeWidth.toPx()
                val diameter = size.minDimension - stroke
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)

                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                if (animatedProgress > 0.005f) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(color.copy(alpha = 0.75f), color, color.copy(alpha = 0.95f))
                        ),
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subText,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LiquidGlassMacroBar(
    label: String,
    consumed: Float,
    target: Float,
    unit: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val ratio = if (target > 0f) (consumed / target).coerceIn(0f, 1f) else 0f
    val animated by animateFloatAsState(
        targetValue = ratio,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "macro_bar"
    )
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${consumed.toInt()} / ${target.toInt()}$unit",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(color.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated.coerceAtLeast(if (consumed > 0f) 0.03f else 0f))
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(listOf(color.copy(alpha = 0.78f), color))
                    )
            )
        }
    }
}

data class GlassNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

/**
 * Floating frosted-glass bottom navigation bar with spring sliding selection pill.
 */
@Composable
fun FloatingGlassBottomBar(
    items: List<GlassNavItem>,
    selectedRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = LocalLiquidGlassSettings.current
    val selectedIndex = items.indexOfFirst { it.route == selectedRoute }.coerceAtLeast(0)
    val isDark = settings.darkMode

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp),
            shape = RoundedCornerShape(34.dp),
            color = if (isDark) Color(0xCC0D1322) else Color(0xE6FFFFFF),
            border = BorderStroke(
                0.9.dp,
                if (isDark) Color.White.copy(alpha = 0.22f) else Color(0xFF0B1220).copy(alpha = 0.12f)
            ),
            shadowElevation = 18.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                val tabWidth = maxWidth / items.size.coerceAtLeast(1)
                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "nav_pill_offset"
                )

                // Sliding Liquid Glass Selection Pill
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    settings.activeColors.first().copy(alpha = if (isDark) 0.30f else 0.20f),
                                    settings.activeColors.getOrElse(1) { settings.activeColors.first() }
                                        .copy(alpha = if (isDark) 0.22f else 0.15f)
                                )
                            )
                        )
                        .border(
                            0.8.dp,
                            settings.activeColors.first().copy(alpha = 0.48f),
                            RoundedCornerShape(28.dp)
                        )
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    items.forEachIndexed { index, item ->
                        val isSelected = index == selectedIndex
                        val tint = if (isSelected) {
                            if (isDark) Color.White else MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .testTag("nav_tab_${item.route}")
                                .clip(RoundedCornerShape(28.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onSelect(item.route) }
                                ),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.icon,
                                contentDescription = item.label,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
