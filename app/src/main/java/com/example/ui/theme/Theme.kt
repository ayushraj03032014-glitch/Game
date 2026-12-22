package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FuryColorScheme = darkColorScheme(
    primary = SolarAmber,
    onPrimary = ObsidianBg,
    primaryContainer = FlameCrimson,
    onPrimaryContainer = TextPrimary,
    secondary = CyberCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = SlateElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldIron,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateElevated,
    onSurfaceVariant = TextSecondary,
    outline = SlateOutline,
    error = DangerRed,
    onError = TextPrimary,
)

private val FuryShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun FuryClashTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = FuryColorScheme,
        typography = FuryTypography,
        shapes = FuryShapes,
        content = content,
    )
}
