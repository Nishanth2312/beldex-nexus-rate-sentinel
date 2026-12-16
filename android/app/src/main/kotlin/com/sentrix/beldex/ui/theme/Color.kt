package com.sentrix.beldex.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class SentrixPalette(
    val isDark: Boolean,
    val black: Color,
    val elevated: Color,
    val card: Color,
    val legBox: Color,
    val border: Color,
    val borderStrong: Color,
    val green: Color,
    val greenHover: Color,
    val greenInk: Color,
    val greenMuted: Color,
    val coral: Color,
    val amber: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textDim: Color,
)

// Official Beldex Coin (BDX) Dark Palette
val DarkSentrixPalette = SentrixPalette(
    isDark = true,
    black = Color(0xFF060807),
    elevated = Color(0xFF0B0F0C),
    card = Color(0xFF0E1310),
    legBox = Color(0xFF111713),
    border = Color(0xFF1C261F),
    borderStrong = Color(0xFF27382B),
    green = Color(0xFF00DB09),
    greenHover = Color(0xFF03C00B),
    greenInk = Color(0xFF040805),
    greenMuted = Color(0xFF1A431D),
    coral = Color(0xFFEF4444),
    amber = Color(0xFFF59E0B),
    textPrimary = Color(0xFFF4F7F5),
    textSecondary = Color(0xFFC9D4CC),
    textMuted = Color(0xFF8C9C91),
    textDim = Color(0xFF5E6D63),
)

// Crisp Accessible Beldex Mint-White Light Palette (WCAG AA compliant greens on white)
val LightSentrixPalette = SentrixPalette(
    isDark = false,
    black = Color(0xFFF2F7F3),
    elevated = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    legBox = Color(0xFFE9F3EC),
    border = Color(0xFFCFE0D3),
    borderStrong = Color(0xFF9AC3A3),
    green = Color(0xFF008A06),
    greenHover = Color(0xFF007205),
    greenInk = Color(0xFFFFFFFF),
    greenMuted = Color(0xFFD9F3DC),
    coral = Color(0xFFDC2626),
    amber = Color(0xFFB45309),
    textPrimary = Color(0xFF0B170E),
    textSecondary = Color(0xFF233B29),
    textMuted = Color(0xFF445E4B),
    textDim = Color(0xFF5D7663),
)

val LocalSentrixColors = staticCompositionLocalOf { DarkSentrixPalette }

val BeldexBlack: Color @Composable @ReadOnlyComposable get() = LocalSentrixColors.current.black
val BeldexElevated: Color @Composable @ReadOnlyComposable get() = LocalSentrixColors.current.elevated
val BeldexCard: Color @Composable @ReadOnlyComposable get() = LocalSentrixColors.current.card
val BeldexLegBox: Color @Composable @ReadOnlyComposable get() = LocalSentrixColors.current.legBox
val BeldexBorder: Color @Composable @ReadOnlyComposable get() = LocalSentrixColors.current.border
val BeldexBorderStrong: Color @Composable @ReadOnlyComposable get() = LocalSentrixColors.current.borderStrong

val BeldexGreen: Color @Composable @ReadOnlyComposable get() = LocalSentrixColors.current.green
val BeldexGreenHover: Color @Composable @ReadOnlyComposable get() = LocalSentrixColors.current.greenHover
val BeldexGreenInk: Color @Composable @ReadOnlyComposable get() = LocalSentrixColors.current.greenInk
val BeldexGreenMuted: Color @Composable @ReadOnlyComposable get() = LocalSentrixColors.current.greenMuted

val BeldexCoral: Color @Composable @ReadOnlyComposable get() = LocalSentrixColors.current.coral
val BeldexAmber: Color @Composable @ReadOnlyComposable get() = LocalSentrixColors.current.amber

val TextPrimary: Color @Composable @ReadOnlyComposable get() = LocalSentrixColors.current.textPrimary
val TextSecondary: Color @Composable @ReadOnlyComposable get() = LocalSentrixColors.current.textSecondary
val TextMuted: Color @Composable @ReadOnlyComposable get() = LocalSentrixColors.current.textMuted
val TextDim: Color @Composable @ReadOnlyComposable get() = LocalSentrixColors.current.textDim
