package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

private val MetroViceColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ViceNightBg,
    primaryContainer = ViceSurfaceElevated,
    onPrimaryContainer = NeonCyan,
    secondary = NeonMagenta,
    onSecondary = TextPrimary,
    secondaryContainer = ViceSurfaceElevated,
    onSecondaryContainer = NeonMagenta,
    tertiary = SunsetGold,
    onTertiary = ViceNightBg,
    background = ViceNightBg,
    onBackground = TextPrimary,
    surface = ViceSurface,
    onSurface = TextPrimary,
    surfaceVariant = ViceSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = ViceCardBorder,
    error = CrimsonAlert,
    onError = TextPrimary
)

val MetroViceShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun MetroViceTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MetroViceColorScheme,
        typography = AppTypography,
        shapes = MetroViceShapes,
        content = content
    )
}
