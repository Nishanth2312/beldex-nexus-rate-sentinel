package com.sentrix.beldex.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

private val SentrixBeldexDarkColorScheme = darkColorScheme(
    primary = DarkSentrixPalette.green,
    onPrimary = DarkSentrixPalette.greenInk,
    primaryContainer = DarkSentrixPalette.greenMuted,
    onPrimaryContainer = DarkSentrixPalette.green,
    secondary = DarkSentrixPalette.greenHover,
    onSecondary = DarkSentrixPalette.greenInk,
    secondaryContainer = DarkSentrixPalette.card,
    onSecondaryContainer = DarkSentrixPalette.textSecondary,
    tertiary = DarkSentrixPalette.textSecondary,
    background = DarkSentrixPalette.black,
    onBackground = DarkSentrixPalette.textPrimary,
    surface = DarkSentrixPalette.card,
    onSurface = DarkSentrixPalette.textPrimary,
    surfaceVariant = DarkSentrixPalette.legBox,
    onSurfaceVariant = DarkSentrixPalette.textMuted,
    outline = DarkSentrixPalette.border,
    outlineVariant = DarkSentrixPalette.borderStrong,
    error = DarkSentrixPalette.coral,
    onError = DarkSentrixPalette.textPrimary,
)

private val SentrixBeldexLightColorScheme = lightColorScheme(
    primary = LightSentrixPalette.green,
    onPrimary = LightSentrixPalette.greenInk,
    primaryContainer = LightSentrixPalette.greenMuted,
    onPrimaryContainer = LightSentrixPalette.green,
    secondary = LightSentrixPalette.greenHover,
    onSecondary = LightSentrixPalette.greenInk,
    secondaryContainer = LightSentrixPalette.card,
    onSecondaryContainer = LightSentrixPalette.textSecondary,
    tertiary = LightSentrixPalette.textSecondary,
    background = LightSentrixPalette.black,
    onBackground = LightSentrixPalette.textPrimary,
    surface = LightSentrixPalette.card,
    onSurface = LightSentrixPalette.textPrimary,
    surfaceVariant = LightSentrixPalette.legBox,
    onSurfaceVariant = LightSentrixPalette.textMuted,
    outline = LightSentrixPalette.border,
    outlineVariant = LightSentrixPalette.borderStrong,
    error = LightSentrixPalette.coral,
    onError = LightSentrixPalette.greenInk,
)

@Composable
fun SentrixTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val palette = if (darkTheme) DarkSentrixPalette else LightSentrixPalette
    val scheme = if (darkTheme) SentrixBeldexDarkColorScheme else SentrixBeldexLightColorScheme
    CompositionLocalProvider(LocalSentrixColors provides palette) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography,
            content = content,
        )
    }
}
