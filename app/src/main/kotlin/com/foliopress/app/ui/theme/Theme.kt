package com.foliopress.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = TerracottaInk,
    onPrimary = Color.White,
    primaryContainer = TerracottaWash,
    onPrimaryContainer = TerracottaDeep,
    secondary = InkCarbon,
    onSecondary = PaperPure,
    secondaryContainer = PaperTone,
    onSecondaryContainer = InkCarbon,
    tertiary = EditorialSage,
    onTertiary = Color.White,
    tertiaryContainer = SageWash,
    onTertiaryContainer = SageDeep,
    error = EditorialCrimson,
    onError = Color.White,
    errorContainer = CrimsonWash,
    onErrorContainer = CrimsonDeep,
    background = PaperCanvas,
    onBackground = InkCarbon,
    surface = PaperPure,
    onSurface = InkCarbon,
    surfaceContainerLowest = PaperPure,
    surfaceContainerLow = PaperToneLow,
    surfaceContainer = PaperTone,
    surfaceContainerHigh = PaperToneHigh,
    surfaceVariant = PaperTone,
    onSurfaceVariant = InkMuted,
    outline = HairlineWarm,
    outlineVariant = HairlineSubtle
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkTerracotta,
    onPrimary = Color(0xFF281005),
    primaryContainer = DarkTerracottaWash,
    onPrimaryContainer = DarkTerracottaText,
    secondary = DarkInkParchment,
    onSecondary = DarkPaperCanvas,
    secondaryContainer = DarkPaperTone,
    onSecondaryContainer = DarkInkParchment,
    tertiary = DarkSage,
    onTertiary = Color(0xFF0A241A),
    tertiaryContainer = DarkSageWash,
    onTertiaryContainer = DarkSageText,
    error = DarkCrimson,
    onError = Color(0xFF3E0A08),
    errorContainer = DarkCrimsonWash,
    onErrorContainer = DarkCrimsonText,
    background = DarkPaperCanvas,
    onBackground = DarkInkParchment,
    surface = DarkPaperSurface,
    onSurface = DarkInkParchment,
    surfaceContainerLowest = DarkPaperCanvas,
    surfaceContainerLow = DarkPaperToneLow,
    surfaceContainer = DarkPaperTone,
    surfaceContainerHigh = DarkPaperToneHigh,
    surfaceVariant = DarkPaperTone,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkHairline,
    outlineVariant = DarkHairlineSubtle
)

private val EditorialShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

@Composable
fun FolioPressTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colors,
        typography = FolioTypography,
        shapes = EditorialShapes,
        content = content
    )
}
