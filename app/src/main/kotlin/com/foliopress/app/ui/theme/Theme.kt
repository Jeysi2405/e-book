package com.foliopress.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.dp

val LocalIsDarkTheme = compositionLocalOf { false }

private val LightColorScheme = lightColorScheme(
    primary = CrispInk,
    onPrimary = CrispWhite,
    primaryContainer = CrispSurfaceHigh,
    onPrimaryContainer = CrispInk,
    secondary = CrispInkSecondary,
    onSecondary = CrispWhite,
    secondaryContainer = CrispSurface,
    onSecondaryContainer = CrispInk,
    tertiary = DiffGreenLight,
    onTertiary = CrispWhite,
    tertiaryContainer = DiffGreenWashLight,
    onTertiaryContainer = DiffGreenDeepLight,
    error = DiffRedLight,
    onError = CrispWhite,
    errorContainer = DiffRedWashLight,
    onErrorContainer = DiffRedDeepLight,
    background = CrispWhite,
    onBackground = CrispInk,
    surface = CrispWhite,
    onSurface = CrispInk,
    surfaceContainerLowest = CrispWhite,
    surfaceContainerLow = CrispSurfaceLow,
    surfaceContainer = CrispSurface,
    surfaceContainerHigh = CrispSurfaceHigh,
    surfaceVariant = CrispSurface,
    onSurfaceVariant = CrispInkMuted,
    outline = CrispBorder,
    outlineVariant = CrispHairline
)

private val DarkColorScheme = darkColorScheme(
    primary = ObsidianInk,
    onPrimary = ObsidianBg,
    primaryContainer = ObsidianSurfaceHigh,
    onPrimaryContainer = ObsidianInk,
    secondary = ObsidianInkSecondary,
    onSecondary = ObsidianBg,
    secondaryContainer = ObsidianSurfaceMid,
    onSecondaryContainer = ObsidianInk,
    tertiary = DiffGreenDark,
    onTertiary = ObsidianBg,
    tertiaryContainer = DiffGreenWashDark,
    onTertiaryContainer = DiffGreenTextDark,
    error = DiffRedDark,
    onError = ObsidianBg,
    errorContainer = DiffRedWashDark,
    onErrorContainer = DiffRedTextDark,
    background = ObsidianBg,
    onBackground = ObsidianInk,
    surface = ObsidianSurface,
    onSurface = ObsidianInk,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurfaceMid,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceVariant = ObsidianSurfaceMid,
    onSurfaceVariant = ObsidianInkMuted,
    outline = ObsidianBorder,
    outlineVariant = ObsidianHairline
)

private val ModernReaderShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun FolioPressTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColorScheme else LightColorScheme
    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colors,
            typography = FolioTypography,
            shapes = ModernReaderShapes,
            content = content
        )
    }
}
