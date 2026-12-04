package com.klix.code.ui.theme

import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import com.klix.code.ui.feedback.KlixFeedbackManager
import com.klix.code.ui.feedback.LocalKlixFeedback

private val DarkColorScheme = darkColorScheme(
    primary = DarkAccentPrimaryValue,
    secondary = DarkAccentSecondaryValue,
    background = DarkBgValue,
    surface = DarkSurfaceValue,
    surfaceVariant = DarkSurfaceVariantValue,
    onPrimary = ObsidianBase,
    onSecondary = ObsidianBase,
    onBackground = DarkTextPrimaryValue,
    onSurface = DarkTextPrimaryValue,
    onSurfaceVariant = DarkTextSecondaryValue,
    outline = DarkBorderValue,
    error = DarkAccentErrorValue
)

private val LightColorScheme = lightColorScheme(
    primary = LightAccentPrimaryValue,
    secondary = LightAccentSecondaryValue,
    background = LightBgValue,
    surface = LightSurfaceValue,
    surfaceVariant = LightSurfaceVariantValue,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onBackground = LightTextPrimaryValue,
    onSurface = LightTextPrimaryValue,
    onSurfaceVariant = LightTextSecondaryValue,
    outline = LightBorderValue,
    error = LightAccentErrorValue
)

@Composable
fun KlixTheme(
    themeMode: ThemeMode = ThemeManager.themeMode.collectAsState().value,
    content: @Composable () -> Unit
) {
    val isSystemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemDark
    }

    val klixColors = if (isDark) DarkKlixColors else LightKlixColors
    val materialColors = if (isDark) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(isDark) {
            val activity = view.context as? ComponentActivity
            if (activity != null) {
                val barStyle = if (isDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    )
                }
                activity.enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }
            onDispose {}
        }
    }

    val klixPalette = if (isDark) DarkKlixPalette else LightKlixPalette

    CompositionLocalProvider(
        LocalKlixColors provides klixColors,
        LocalKlixPalette provides klixPalette,
        LocalIsDarkTheme provides isDark,
        LocalKlixFeedback provides KlixFeedbackManager
    ) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = Typography,
            content = content
        )
    }
}
