package com.klix.code.ui.onboarding

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.klix.code.R
import com.klix.code.ui.theme.BricolageGrotesque
import com.klix.code.ui.theme.JetBrainsMono
import com.klix.code.ui.theme.PlusJakartaSans

object OnboardingFonts {
    val BricolageGrotesque = com.klix.code.ui.theme.BricolageGrotesque
    val PlusJakartaSans = com.klix.code.ui.theme.PlusJakartaSans
    val JetBrainsMono = com.klix.code.ui.theme.JetBrainsMono
}

object OnboardingColors {
    // Shared Brand Accent
    val LimeAccent = Color(0xFFD5FB66)
    val ObsidianInk = Color(0xFF0C0D14)
    val WhitePure = Color(0xFFFFFFFF)

    // Light Theme
    val LightBgTop = Color(0xFF82CEFA)
    val LightBgMid = Color(0xFFC2F2E0)
    val LightBgBottom = Color(0xFFFCF9F2)
    val LightElevatedSheet = Color(0xFFF8F7F2)
    val LightBentoGroup = Color(0xFFEFECE3)
    val LightUnselectedCard = Color(0xFFFFFFFF)
    val LightTrustVaultBg = Color(0xFFE6F7ED)
    val LightTrustVaultInk = Color(0xFF14532D)
    val LightTextMuted = Color(0xFF6B7280)
    val LightTextSecondary = Color(0xFF4B5563)

    // Dark Theme
    val DarkBgTop = Color(0xFF112854)
    val DarkBgMid = Color(0xFF133B3A)
    val DarkBgBottom = Color(0xFF09080D)
    val DarkElevatedSheet = Color(0xFF16161E)
    val DarkBentoGroup = Color(0xFF21202B)
    val DarkUnselectedCard = Color(0xFF2A2936)
    val DarkTrustVaultBg = Color(0xFF122923)
    val DarkTrustVaultInk = Color(0xFF86EFAC)
    val DarkTextMuted = Color(0xFF94A3B8)
    val DarkTextSecondary = Color(0xFFCBD5E1)

    fun backgroundGradient(isDark: Boolean): Brush {
        return if (isDark) {
            Brush.verticalGradient(listOf(DarkBgTop, DarkBgMid, DarkBgBottom))
        } else {
            Brush.verticalGradient(listOf(LightBgTop, LightBgMid, LightBgBottom))
        }
    }

    fun elevatedSheet(isDark: Boolean) = if (isDark) DarkElevatedSheet else LightElevatedSheet
    fun bentoGroup(isDark: Boolean) = if (isDark) DarkBentoGroup else LightBentoGroup
    fun unselectedCard(isDark: Boolean) = if (isDark) DarkUnselectedCard else LightUnselectedCard
    fun trustVaultBg(isDark: Boolean) = if (isDark) DarkTrustVaultBg else LightTrustVaultBg
    fun trustVaultInk(isDark: Boolean) = if (isDark) DarkTrustVaultInk else LightTrustVaultInk
    fun textPrimary(isDark: Boolean) = if (isDark) WhitePure else ObsidianInk
    fun textSecondary(isDark: Boolean) = if (isDark) DarkTextSecondary else LightTextSecondary
}

object OnboardingTypography {
    val HeadlineLarge = TextStyle(
        fontFamily = OnboardingFonts.BricolageGrotesque,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp
    )

    val HeadlineMedium = TextStyle(
        fontFamily = OnboardingFonts.BricolageGrotesque,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.8).sp
    )

    val Subtitle = TextStyle(
        fontFamily = OnboardingFonts.PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp
    )

    val SubtitleSmall = TextStyle(
        fontFamily = OnboardingFonts.PlusJakartaSans,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp
    )

    val CardTitle = TextStyle(
        fontFamily = OnboardingFonts.PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.2).sp
    )

    val CardSubtitle = TextStyle(
        fontFamily = OnboardingFonts.JetBrainsMono,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.sp
    )

    val ButtonText = TextStyle(
        fontFamily = OnboardingFonts.PlusJakartaSans,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.2).sp
    )

    val InlinePillText = TextStyle(
        fontFamily = OnboardingFonts.BricolageGrotesque,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.5).sp
    )

    val CodeTag = TextStyle(
        fontFamily = OnboardingFonts.JetBrainsMono,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = (-0.1).sp
    )
}

