package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MarinersDarkColorScheme = darkColorScheme(
    primary = MaroonBright,
    onPrimary = Color.White,
    primaryContainer = MaroonContainerDark,
    onPrimaryContainer = OnMaroonContainer,
    secondary = GreenBright,
    onSecondary = Color.Black,
    secondaryContainer = GreenContainerDark,
    onSecondaryContainer = OnGreenContainer,
    tertiary = ClubGold,
    onTertiary = Color.Black,
    tertiaryContainer = GoldContainerDark,
    onTertiaryContainer = OnGoldContainer,
    background = DarkBackground,
    onBackground = TextPrimary,
    surface = DarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHighest,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorRed,
    onError = Color.Black,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnMaroonContainer
)

val MarinersShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MarinersHubTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MarinersDarkColorScheme,
        typography = MarinersTypography,
        shapes = MarinersShapes,
        content = content
    )
}
