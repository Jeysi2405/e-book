package com.foliopress.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = TerracottaAccent,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = Color(0xFF5D220B),
    secondary = InkPrimary,
    onSecondary = Color.White,
    secondaryContainer = WarmSurfaceVariant,
    onSecondaryContainer = InkPrimary,
    tertiary = EditorialSage,
    onTertiary = Color.White,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = Color(0xFF143C2C),
    error = ProofreadCrimson,
    onError = Color.White,
    errorContainer = CrimsonContainer,
    onErrorContainer = Color(0xFF6B1410),
    background = ParchmentBg,
    onBackground = InkPrimary,
    surface = CreamSurface,
    onSurface = InkPrimary,
    surfaceContainerLowest = CreamSurface,
    surfaceContainerLow = WarmSurfaceContainerLow,
    surfaceContainer = WarmSurfaceContainer,
    surfaceContainerHigh = WarmSurfaceVariant,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = MutedInk,
    outline = HairlineWarm,
    outlineVariant = HairlineSubtle
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkTerracotta,
    onPrimary = Color(0xFF2B1004),
    primaryContainer = DarkTerracottaContainer,
    onPrimaryContainer = Color(0xFFFFD8C6),
    secondary = DarkGold,
    onSecondary = Color(0xFF2B1C00),
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkParchmentText,
    tertiary = DarkSage,
    onTertiary = Color(0xFF0A241A),
    tertiaryContainer = DarkSageContainer,
    onTertiaryContainer = Color(0xFFC3F0DC),
    error = DarkCrimson,
    onError = Color(0xFF3E0A08),
    errorContainer = DarkCrimsonContainer,
    onErrorContainer = Color(0xFFFFD5D2),
    background = DarkInkBg,
    onBackground = DarkParchmentText,
    surface = DarkSurface,
    onSurface = DarkParchmentText,
    surfaceContainerLowest = DarkInkBg,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    outline = DarkHairline,
    outlineVariant = DarkHairlineSubtle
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
        content = content
    )
}
