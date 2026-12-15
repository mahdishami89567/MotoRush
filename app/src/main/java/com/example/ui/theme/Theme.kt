package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MotoRushColorScheme = darkColorScheme(
    primary = TurboOrange,
    onPrimary = TextPrimary,
    primaryContainer = TurboOrangeDark,
    onPrimaryContainer = TextPrimary,
    secondary = CyberCyan,
    onSecondary = MidnightNavy,
    secondaryContainer = CyberCyanDark,
    onSecondaryContainer = TextPrimary,
    tertiary = TrophyGold,
    onTertiary = MidnightNavy,
    background = MidnightNavy,
    onBackground = TextPrimary,
    surface = DeepCarbon,
    onSurface = TextPrimary,
    surfaceVariant = ElevatedCard,
    onSurfaceVariant = TextSecondary,
    outline = CardBorder,
    error = CrashCrimson,
    onError = TextPrimary,
)

val MotoRushShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun MotoRushTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = MotoRushColorScheme,
        typography = MotoRushTypography,
        shapes = MotoRushShapes,
        content = content,
    )
}
