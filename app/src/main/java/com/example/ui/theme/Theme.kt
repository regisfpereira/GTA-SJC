package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val NossasMissoesDarkColorScheme = darkColorScheme(
    primary = PinkAccent,
    onPrimary = NavyNight,
    primaryContainer = PinkMuted,
    onPrimaryContainer = TextPrimary,
    secondary = BlueAccent,
    onSecondary = NavyNight,
    secondaryContainer = BlueMuted,
    onSecondaryContainer = TextPrimary,
    tertiary = VictoryGold,
    onTertiary = NavyNight,
    background = NavyNight,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = NavyCard,
    onSurfaceVariant = TextSecondary,
    outline = NavyBorder,
    error = DangerRed,
    onError = NavyNight,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun NossasMissoesTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = NossasMissoesDarkColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
