package com.sentrix.beldex.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val SentrixBeldexColorScheme = darkColorScheme(
    primary = BeldexGreen,
    onPrimary = BeldexGreenInk,
    primaryContainer = BeldexGreenMuted,
    onPrimaryContainer = BeldexGreen,
    secondary = BeldexGreenHover,
    onSecondary = BeldexGreenInk,
    secondaryContainer = BeldexCard,
    onSecondaryContainer = TextSecondary,
    tertiary = TextSecondary,
    background = BeldexBlack,
    onBackground = TextPrimary,
    surface = BeldexCard,
    onSurface = TextPrimary,
    surfaceVariant = BeldexLegBox,
    onSurfaceVariant = TextMuted,
    outline = BeldexBorder,
    outlineVariant = BeldexBorderStrong,
    error = BeldexCoral,
    onError = TextPrimary,
)

@Composable
fun SentrixTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SentrixBeldexColorScheme,
        typography = Typography,
        content = content,
    )
}
