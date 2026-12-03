package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KitsuneDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = ObsidianBg,
    primaryContainer = NeonCyanDim,
    onPrimaryContainer = TextPrimary,
    secondary = NeonCrimson,
    onSecondary = TextPrimary,
    secondaryContainer = NeonCrimsonDim,
    onSecondaryContainer = TextPrimary,
    tertiary = VioletShader,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = SlateSurface,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedAluminum,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = SlateSurface,
    surfaceContainer = ElevatedAluminum,
    surfaceContainerHigh = SurfaceHighlight,
    surfaceContainerHighest = SurfaceHighlight,
    outline = HairlineBorder,
    outlineVariant = ColorTokens.SubtleBorder,
    error = NeonCrimson,
    onError = TextPrimary
)

object ColorTokens {
    val SubtleBorder = HairlineBorder.copy(alpha = 0.55f)
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KitsuneNXTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KitsuneDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
