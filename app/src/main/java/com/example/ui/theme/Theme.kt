package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ColorTokenHighest = androidx.compose.ui.graphics.Color(0xFF2F2F3B)

private val WordJourneyColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = OnGold,
    primaryContainer = GoldSoftContainer,
    onPrimaryContainer = GoldBright,
    secondary = WorldIslandAccent,
    onSecondary = ObsidianBg,
    secondaryContainer = WorldIslandBg,
    onSecondaryContainer = TextPrimary,
    tertiary = WorldForestAccent,
    onTertiary = ObsidianBg,
    tertiaryContainer = WorldForestBg,
    onTertiaryContainer = TextPrimary,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = CharcoalSurface,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CharcoalElevated,
    surfaceContainerHigh = CharcoalHigh,
    surfaceContainerHighest = ColorTokenHighest,
    outline = CharcoalStroke,
    outlineVariant = CharcoalHigh,
    error = ErrorCoral,
    onError = ObsidianBg,
    errorContainer = ErrorContainer,
    onErrorContainer = TextPrimary
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun WordJourneyTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = WordJourneyColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
