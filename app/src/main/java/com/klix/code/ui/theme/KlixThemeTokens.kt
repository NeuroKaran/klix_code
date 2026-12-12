package com.klix.code.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

data class KlixPalette(
    val bgRootGradient: Brush,
    val surfaceSheet: Color,
    val surfaceBentoGroup: Color,
    val surfaceCardItem: Color,
    val surfaceMacroTint: Brush,
    val streakCardGradient: Brush,
    val primaryCtaBg: Color,
    val primaryCtaText: Color,
    val accentLime: Color,
    val accentLimeText: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val borderHairline: Color,
    val borderActiveLime: Color,
    val isDark: Boolean
)

val LightKlixPalette = KlixPalette(
    bgRootGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF43BEA0), // warm deep mint-aqua top
            Color(0xFF88E4C2),
            Color(0xFFD0F0D5),
            Color(0xFFF5EEDC),
            Color(0xFFFAF3E3)  // warm cream-beige bottom
        )
    ),
    surfaceSheet = Color(0xF5F6F1E6),
    surfaceBentoGroup = Color(0xFFECE4D5),
    surfaceCardItem = Color(0xFFFAF5EA),
    surfaceMacroTint = Brush.linearGradient(
        listOf(Color(0xFFE5F8C4), Color(0xFFD9F3E4))
    ),
    streakCardGradient = Brush.linearGradient(
        listOf(Color(0xFFFFB36B), Color(0xFFD4F87A), Color(0xFF7CE8C8))
    ),
    primaryCtaBg = Color(0xFF0C0D14),
    primaryCtaText = Color(0xFFFAF5EA),
    accentLime = Color(0xFFD5FB66),
    accentLimeText = Color(0xFF4D7C0F),
    inkPrimary = Color(0xFF14171F),
    inkSecondary = Color(0xFF525866),
    borderHairline = Color(0x99D4CFC3),
    borderActiveLime = Color(0xFF84CC16),
    isDark = false
)

val DarkKlixPalette = KlixPalette(
    bgRootGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0B241D), // warm deep emerald-teal top
            Color(0xFF111E1C),
            Color(0xFF161820),
            Color(0xFF110F13)  // warm obsidian bottom
        )
    ),
    surfaceSheet = Color(0xF516161E),
    surfaceBentoGroup = Color(0xFF21202B),
    surfaceCardItem = Color(0xFF2A2936),
    surfaceMacroTint = Brush.linearGradient(
        listOf(Color(0xFF16302B), Color(0xFF1E2638))
    ),
    streakCardGradient = Brush.linearGradient(
        listOf(Color(0xFF9A521E), Color(0xFF4E6E24), Color(0xFF2B5836))
    ),
    primaryCtaBg = Color(0xFFD5FB66),
    primaryCtaText = Color(0xFF0C0D14),
    accentLime = Color(0xFFD5FB66),
    accentLimeText = Color(0xFF0C0D14),
    inkPrimary = Color(0xFFF8FAFC),
    inkSecondary = Color(0xFF94A3B8),
    borderHairline = Color(0xCC2E364F),
    borderActiveLime = Color(0xFFD5FB66),
    isDark = true
)

val LocalKlixPalette = staticCompositionLocalOf { LightKlixPalette }

val KlixBgRootGradient: Brush
    @Composable
    @ReadOnlyComposable
    get() = LocalKlixPalette.current.bgRootGradient

val KlixSurfaceSheet: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKlixPalette.current.surfaceSheet

val KlixSurfaceBentoGroup: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKlixPalette.current.surfaceBentoGroup

val KlixSurfaceCardItem: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKlixPalette.current.surfaceCardItem

val KlixSurfaceMacroTint: Brush
    @Composable
    @ReadOnlyComposable
    get() = LocalKlixPalette.current.surfaceMacroTint

val KlixStreakCardGradient: Brush
    @Composable
    @ReadOnlyComposable
    get() = LocalKlixPalette.current.streakCardGradient

val KlixPrimaryCtaBg: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKlixPalette.current.primaryCtaBg

val KlixPrimaryCtaText: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKlixPalette.current.primaryCtaText

val KlixAccentLime: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKlixPalette.current.accentLime

val KlixAccentLimeText: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKlixPalette.current.accentLimeText

val KlixInkPrimary: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKlixPalette.current.inkPrimary

val KlixInkSecondary: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKlixPalette.current.inkSecondary

val KlixBorderHairline: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKlixPalette.current.borderHairline

val KlixBorderActiveLime: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalKlixPalette.current.borderActiveLime
