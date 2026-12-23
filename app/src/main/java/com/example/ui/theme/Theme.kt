package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val GothicDarkColorScheme = darkColorScheme(
    primary = BrassGold,
    onPrimary = ObsidianNight,
    primaryContainer = BrassGoldDark,
    onPrimaryContainer = BrassGoldBright,
    secondary = BurnishedCrimson,
    onSecondary = WarmIvory,
    secondaryContainer = BurnishedCrimsonDark,
    onSecondaryContainer = WarmIvory,
    tertiary = EmeraldRelic,
    onTertiary = ObsidianNight,
    tertiaryContainer = EmeraldDark,
    onTertiaryContainer = EmeraldRelic,
    background = ObsidianNight,
    onBackground = WarmIvory,
    surface = ObsidianSurface,
    onSurface = WarmIvory,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = MutedStone,
    surfaceContainerLowest = ObsidianNight,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianElevated,
    surfaceContainerHigh = ObsidianHighlight,
    surfaceContainerHighest = ObsidianOutline,
    outline = ObsidianOutline,
    outlineVariant = ObsidianHighlight,
    error = BloodRose,
    onError = ObsidianNight,
)

// Sharper architectural Gothic stone chamfers
private val GothicShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

@Composable
fun RogueCheckersTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = GothicDarkColorScheme,
        typography = AppTypography,
        shapes = GothicShapes,
        content = content
    )
}
