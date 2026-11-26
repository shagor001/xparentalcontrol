package com.example.x_parentalcontrol.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val PremiumDarkColorScheme = darkColorScheme(
    primary = PrimaryAccent,
    onPrimary = TextPrimary,
    primaryContainer = DarkCardBackground,
    onPrimaryContainer = TextPrimary,
    secondary = SecondaryAccent,
    onSecondary = TextPrimary,
    tertiary = SuccessGreen,
    background = DarkBackground,
    onBackground = TextPrimary,
    surface = DarkCardBackground,
    onSurface = TextPrimary,
    surfaceVariant = DarkCardBackground,
    onSurfaceVariant = TextSecondary,
    outline = CardBorder
)

@Composable
fun XParentalControlTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = PremiumDarkColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            try {
                val window = (view.context as Activity).window
                window.statusBarColor = DarkBackground.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            } catch (e: Exception) {
                // Activity context fallback
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}