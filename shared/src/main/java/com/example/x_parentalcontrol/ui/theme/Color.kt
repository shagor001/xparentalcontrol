package com.example.x_parentalcontrol.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

// =============================================================================
// Bento Grid + Material 3 Expressive — High-Trust Light Mode Palette (Default)
// =============================================================================
val BentoLightBackground = Color(0xFFF5F7FA)
val BentoLightSurface = Color(0xFFFFFFFF)
val BentoLightSurfaceContainerLowest = Color(0xFFFFFFFF)
val BentoLightSurfaceContainerLow = Color(0xFFF8FAFC)
val BentoLightSurfaceContainer = Color(0xFFEEF2F8)
val BentoLightSurfaceContainerHigh = Color(0xFFE6ECF5)
val BentoLightSurfaceContainerHighest = Color(0xFFDCE4F0)

val BentoLightPrimary = Color(0xFF3B5BDB)
val BentoLightOnPrimary = Color(0xFFFFFFFF)
val BentoLightPrimaryContainer = Color(0xFFE4EBFF)
val BentoLightOnPrimaryContainer = Color(0xFF1D3396)

val BentoLightSecondary = Color(0xFF0284C7)
val BentoLightOnSecondary = Color(0xFFFFFFFF)
val BentoLightSecondaryContainer = Color(0xFFDFE8FF)
val BentoLightOnSecondaryContainer = Color(0xFF2845B8)

val BentoLightTertiary = Color(0xFF0F9D58)
val BentoLightOnTertiary = Color(0xFFFFFFFF)
val BentoLightTertiaryContainer = Color(0xFFDCFCE7)
val BentoLightOnTertiaryContainer = Color(0xFF0B6B3B)

val BentoLightError = Color(0xFFDC2626)
val BentoLightOnError = Color(0xFFFFFFFF)
val BentoLightErrorContainer = Color(0xFFFEE2E2)
val BentoLightOnErrorContainer = Color(0xFF991B1B)

val BentoLightOnBackground = Color(0xFF0F172A)
val BentoLightOnSurface = Color(0xFF0F172A)
val BentoLightOnSurfaceVariant = Color(0xFF526075)
val BentoLightOutline = Color(0xFFCBD5E1)
val BentoLightOutlineVariant = Color(0xFFE4EAF2)

// =============================================================================
// Layered Dark Slate Theme — Unified Primary Palette
// =============================================================================
val BentoDarkBackground = Color(0xFF090E1A)
val BentoDarkSurface = Color(0xFF111827)
val BentoDarkSurfaceContainerLowest = Color(0xFF090E1A)
val BentoDarkSurfaceContainerLow = Color(0xFF111827)
val BentoDarkSurfaceContainer = Color(0xFF1A2234)
val BentoDarkSurfaceContainerHigh = Color(0xFF1F2937)
val BentoDarkSurfaceContainerHighest = Color(0xFF273449)

val BentoDarkPrimary = Color(0xFF3B82F6)
val BentoDarkOnPrimary = Color(0xFFFFFFFF)
val BentoDarkPrimaryContainer = Color(0xFF1E3A8A)
val BentoDarkOnPrimaryContainer = Color(0xFFDBEAFE)

val BentoDarkSecondary = Color(0xFF3B82F6)
val BentoDarkOnSecondary = Color(0xFFFFFFFF)
val BentoDarkSecondaryContainer = Color(0xFF1A2234)
val BentoDarkOnSecondaryContainer = Color(0xFFDBEAFE)

val BentoDarkTertiary = Color(0xFF10B981)
val BentoDarkOnTertiary = Color(0xFF042F1E)
val BentoDarkTertiaryContainer = Color(0xFF0F2E26)
val BentoDarkOnTertiaryContainer = Color(0xFFA7F3D0)

val BentoDarkError = Color(0xFFEF4444)
val BentoDarkOnError = Color(0xFFFFFFFF)
val BentoDarkErrorContainer = Color(0xFF2B141A)
val BentoDarkOnErrorContainer = Color(0xFFFECACA)

val BentoDarkOnBackground = Color(0xFFF8FAFC)
val BentoDarkOnSurface = Color(0xFFF8FAFC)
val BentoDarkOnSurfaceVariant = Color(0xFF94A3B8)
val BentoDarkOutline = Color(0xFF334155)
val BentoDarkOutlineVariant = Color(0xFF1F2937)

// =============================================================================
// Semantic Accent & Pastel Squircle Tokens
// =============================================================================
val BentoIndigo = Color(0xFF3B5BDB)
val BentoIndigoPastel = Color(0xFFE8EEFF)
val BentoSky = Color(0xFF0284C7)
val BentoSkyPastel = Color(0xFFE0F2FE)
val BentoEmerald = Color(0xFF059669)
val BentoEmeraldPastel = Color(0xFFD1FAE5)
val BentoAmber = Color(0xFFD97706)
val BentoAmberPastel = Color(0xFFFEF3C7)
val BentoRose = Color(0xFFE11D48)
val BentoRosePastel = Color(0xFFFFE4E6)
val BentoViolet = Color(0xFF7C3AED)
val BentoVioletPastel = Color(0xFFEDE9FE)
val BentoTeal = Color(0xFF0D9488)
val BentoTealPastel = Color(0xFFCCFBF1)
val BentoSlate = Color(0xFF475569)
val BentoSlatePastel = Color(0xFFE2E8F0)

// =============================================================================
// Adaptive Compatibility Tokens (resolve dynamically to Light or Dark Bento theme)
// :xadmin runs with XParentalControlTheme(darkTheme = true) so it stays dark;
// :app follows the user's selected Light / Dark / System theme on every screen.
// =============================================================================
val RefBackground: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.background

val RefCardBackground: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surface

val SurfaceElevated: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surfaceContainer

val SurfaceHighlight: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surfaceContainerHigh

val RefCardBorder: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outlineVariant

val SoftBorder: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outline

val RefNeonCyan = Color(0xFF06B6D4)
val RefNeonPurple = Color(0xFF8B5CF6)
val RefNeonPink = Color(0xFFEC4899)
val RefNeonGreen = Color(0xFF10B981)
val RefNeonOrange = Color(0xFFF59E0B)

val RefTextPrimary: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurface

val RefTextSecondary: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant

val TextMuted: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)

val DangerRed = Color(0xFFDC2626)
val DangerContainerDark: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.errorContainer

val WarningAmber = Color(0xFFD97706)
val WarningContainerDark: Color
    @Composable @ReadOnlyComposable get() = if (LocalIsDarkTheme.current) Color(0xFF2F2312) else BentoAmberPastel

val SuccessContainerDark: Color
    @Composable @ReadOnlyComposable get() = if (LocalIsDarkTheme.current) Color(0xFF0F2C27) else BentoEmeraldPastel

val PrimaryContainerDark: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.primaryContainer

val SecondaryContainerDark: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.secondaryContainer

val DarkBackground: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.background

val DarkCardBackground: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.surface

val PrimaryAccent = BentoIndigo
val SecondaryAccent = BentoSky
val SuccessGreen = BentoEmerald

val TextPrimary: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurface

val TextSecondary: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.onSurfaceVariant

val CardBorder: Color
    @Composable @ReadOnlyComposable get() = MaterialTheme.colorScheme.outlineVariant
