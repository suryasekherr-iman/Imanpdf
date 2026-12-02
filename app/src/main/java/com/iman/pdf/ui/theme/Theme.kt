package com.iman.pdf.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** The Iman brand blue. Filled controls use it with white text. */
val BrandBlue = Color(0xFF0233FF)

/** A darker end of the brand blue, used for gradients. */
val BrandBlueDeep = Color(0xFF0233FF)

// The exact stakeholder brand blue is used consistently in both themes.
private val DarkColors = darkColorScheme(
    primary = BrandBlue,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = BrandBlue,
    onPrimaryContainer = Color(0xFFFFFFFF),
    inversePrimary = BrandBlue,
    secondary = BrandBlue,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = BrandBlue,
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = BrandBlue,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = BrandBlue,
    onTertiaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF161616),
    onSurfaceVariant = Color(0xFFB5B5B5),
    surfaceTint = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF101010),
    surfaceContainerHigh = Color(0xFF161616),
    surfaceContainerHighest = Color(0xFF1C1C1C),
    outline = Color(0xFF3A3A3A),
    outlineVariant = Color(0xFF262626)
)

private val LightColors = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = BrandBlue,
    onPrimaryContainer = Color(0xFFFFFFFF),
    inversePrimary = BrandBlue,
    secondary = BrandBlue,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = BrandBlue,
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = BrandBlue,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = BrandBlue,
    onTertiaryContainer = Color(0xFFFFFFFF),
    background = Color(0xFFFFFFFF),
    onBackground = Color(0xFF111111),
    surface = Color(0xFFF4F4F4),
    onSurface = Color(0xFF111111),
    surfaceVariant = Color(0xFFE8E8E8),
    onSurfaceVariant = Color(0xFF555555),
    surfaceTint = BrandBlue,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F7F9),
    surfaceContainer = Color(0xFFF1F1F4),
    surfaceContainerHigh = Color(0xFFEBEBEF),
    surfaceContainerHighest = Color(0xFFE4E4E9),
    outline = Color(0xFFCCCCCC),
    outlineVariant = Color(0xFFDDDDE3)
)

@Composable
fun ImanTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        content = content
    )
}
