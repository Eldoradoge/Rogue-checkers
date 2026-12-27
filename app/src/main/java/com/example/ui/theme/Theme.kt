package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalYandereMode = staticCompositionLocalOf { false }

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

private val YandereAnimeColorScheme = darkColorScheme(
    primary = SakuraRose,
    onPrimary = VelvetPlumVoid,
    primaryContainer = SakuraRoseDark,
    onPrimaryContainer = SakuraBlush,
    secondary = RoyalArmorGold,
    onSecondary = VelvetPlumVoid,
    secondaryContainer = BrassGoldDark,
    onSecondaryContainer = RoyalArmorGold,
    tertiary = EclipseMagenta,
    onTertiary = VelvetPlumVoid,
    tertiaryContainer = EclipseMagentaDark,
    onTertiaryContainer = SakuraBlush,
    background = VelvetPlumVoid,
    onBackground = YandereIvory,
    surface = VelvetPlumSurface,
    onSurface = YandereIvory,
    surfaceVariant = VelvetPlumElevated,
    onSurfaceVariant = YandereMuted,
    surfaceContainerLowest = VelvetPlumVoid,
    surfaceContainerLow = VelvetPlumSurface,
    surfaceContainer = VelvetPlumElevated,
    surfaceContainerHigh = VelvetPlumHighlight,
    surfaceContainerHighest = VelvetPlumOutline,
    outline = VelvetPlumOutline,
    outlineVariant = VelvetPlumHighlight,
    error = BloodRose,
    onError = VelvetPlumVoid,
)

// Sharper architectural Gothic stone chamfers
private val GothicShapes = Shapes(
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

// Slightly softer ornate fantasy anime framing
private val YandereAnimeShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp),
)

@Composable
fun RogueCheckersTheme(
    yandereMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalYandereMode provides yandereMode) {
        MaterialTheme(
            colorScheme = if (yandereMode) YandereAnimeColorScheme else GothicDarkColorScheme,
            typography = AppTypography,
            shapes = if (yandereMode) YandereAnimeShapes else GothicShapes,
            content = content,
        )
    }
}
