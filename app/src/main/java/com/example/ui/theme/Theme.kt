package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val RyozuMonochromeColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.Black,
    primaryContainer = SurfaceHighlight,
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFD4D4D4),
    onSecondary = Color.Black,
    secondaryContainer = ElevatedAluminum,
    onSecondaryContainer = Color.White,
    tertiary = Color(0xFFB8B8B8),
    onTertiary = Color.Black,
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
    error = Color(0xFFE5E5E5),
    onError = Color.Black
)

object ColorTokens {
    val SubtleBorder = HairlineBorder.copy(alpha = 0.65f)
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun KitsuneNXTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = RyozuMonochromeColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
