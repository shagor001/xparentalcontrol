package com.example.x_parentalcontrol.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalIsDarkTheme = staticCompositionLocalOf { false }

private val BentoLightColorScheme = lightColorScheme(
    primary = BentoLightPrimary,
    onPrimary = BentoLightOnPrimary,
    primaryContainer = BentoLightPrimaryContainer,
    onPrimaryContainer = BentoLightOnPrimaryContainer,
    secondary = BentoLightSecondary,
    onSecondary = BentoLightOnSecondary,
    secondaryContainer = BentoLightSecondaryContainer,
    onSecondaryContainer = BentoLightOnSecondaryContainer,
    tertiary = BentoLightTertiary,
    onTertiary = BentoLightOnTertiary,
    tertiaryContainer = BentoLightTertiaryContainer,
    onTertiaryContainer = BentoLightOnTertiaryContainer,
    background = BentoLightBackground,
    onBackground = BentoLightOnBackground,
    surface = BentoLightSurface,
    onSurface = BentoLightOnSurface,
    surfaceVariant = BentoLightSurfaceContainerHigh,
    onSurfaceVariant = BentoLightOnSurfaceVariant,
    surfaceContainerLowest = BentoLightSurfaceContainerLowest,
    surfaceContainerLow = BentoLightSurfaceContainerLow,
    surfaceContainer = BentoLightSurfaceContainer,
    surfaceContainerHigh = BentoLightSurfaceContainerHigh,
    surfaceContainerHighest = BentoLightSurfaceContainerHighest,
    error = BentoLightError,
    onError = BentoLightOnError,
    errorContainer = BentoLightErrorContainer,
    onErrorContainer = BentoLightOnErrorContainer,
    outline = BentoLightOutline,
    outlineVariant = BentoLightOutlineVariant
)

private val BentoDarkColorScheme = darkColorScheme(
    primary = BentoDarkPrimary,
    onPrimary = BentoDarkOnPrimary,
    primaryContainer = BentoDarkPrimaryContainer,
    onPrimaryContainer = BentoDarkOnPrimaryContainer,
    secondary = BentoDarkSecondary,
    onSecondary = BentoDarkOnSecondary,
    secondaryContainer = BentoDarkSecondaryContainer,
    onSecondaryContainer = BentoDarkOnSecondaryContainer,
    tertiary = BentoDarkTertiary,
    onTertiary = BentoDarkOnTertiary,
    tertiaryContainer = BentoDarkTertiaryContainer,
    onTertiaryContainer = BentoDarkOnTertiaryContainer,
    background = BentoDarkBackground,
    onBackground = BentoDarkOnBackground,
    surface = BentoDarkSurface,
    onSurface = BentoDarkOnSurface,
    surfaceVariant = BentoDarkSurfaceContainerHigh,
    onSurfaceVariant = BentoDarkOnSurfaceVariant,
    surfaceContainerLowest = BentoDarkSurfaceContainerLowest,
    surfaceContainerLow = BentoDarkSurfaceContainerLow,
    surfaceContainer = BentoDarkSurfaceContainer,
    surfaceContainerHigh = BentoDarkSurfaceContainerHigh,
    surfaceContainerHighest = BentoDarkSurfaceContainerHighest,
    error = BentoDarkError,
    onError = BentoDarkOnError,
    errorContainer = BentoDarkErrorContainer,
    onErrorContainer = BentoDarkOnErrorContainer,
    outline = BentoDarkOutline,
    outlineVariant = BentoDarkOutlineVariant
)

@Composable
fun XParentalControlTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    edgeToEdge: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BentoDarkColorScheme else BentoLightColorScheme
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            try {
                val window = (view.context as Activity).window
                if (!edgeToEdge) {
                    @Suppress("DEPRECATION")
                    window.statusBarColor = colorScheme.background.toArgb()
                    @Suppress("DEPRECATION")
                    window.navigationBarColor = colorScheme.background.toArgb()
                }
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            } catch (_: Exception) {
                // Activity context fallback
            }
        }
    }

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = BentoShapes,
            content = content
        )
    }
}
