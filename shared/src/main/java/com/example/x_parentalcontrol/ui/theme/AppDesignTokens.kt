package com.example.x_parentalcontrol.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Centralized theme-aware design tokens for X-Parental Control.
 * Dynamically adapts between the Layered Dark Slate glassmorphic palette (Night) and
 * a cohesive Light Slate palette (Day) via [LocalIsDarkTheme].
 */
object AppDesignTokens {
    // Surfaces
    val PageBg: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0xFF090E1A) else Color(0xFFF5F7FA)

    val CardSurface: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0xFF111827) else Color(0xFFFFFFFF)

    val CardBorder: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0xFF1F2937) else Color(0xFFE2E8F0)

    val GlassBorderTop: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0xFF273449) else Color(0xFFE2E8F0)

    val GlassBorderBottom: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0xFF1A2234) else Color(0xFFCBD5E1)

    val MutedSurface: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0xFF1A2234) else Color(0xFFEEF2F8)

    val SubtleDivider: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0xFF1F2937) else Color(0xFFE2E8F0)

    // Brand & Semantic Accents
    val Primary: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0xFF3B82F6) else Color(0xFF2563EB)

    val CyanAccent: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0xFF38BDF8) else Color(0xFF0284C7)

    val PurpleAccent: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0xFF8B5CF6) else Color(0xFF7C3AED)

    val PrimaryEnd: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0xFF2563EB) else Color(0xFF1D4ED8)

    val PrimaryBg: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0x1F3B82F6) else Color(0x1A2563EB)

    val OnPrimary: Color = Color(0xFFFFFFFF)

    val Success: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0xFF10B981) else Color(0xFF059669)

    val SuccessBg: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0x1410B981) else Color(0x1A059669)

    val Warning: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0xFFF59E0B) else Color(0xFFD97706)

    val WarningBg: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0x1FF59E0B) else Color(0x1AD97706)

    val Destructive: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0xFFEF4444) else Color(0xFFDC2626)

    val DestructiveBg: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0x1AEF4444) else Color(0x14DC2626)

    val DestructiveBorder: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0x40EF4444) else Color(0x40DC2626)

    // Text Hierarchy
    val TextPrimary: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0xFFF8FAFC) else Color(0xFF0F172A)

    val TextSecondary: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) Color(0xFF94A3B8) else Color(0xFF475569)

    val TextMuted: Color
        @Composable @ReadOnlyComposable
        get() = Color(0xFF64748B)

    // Radii & Spacing
    val CardRadius: Dp = 16.dp
    val InputRadius: Dp = 12.dp
    val BottomNavScrollClearance: Dp = 112.dp
}

@Composable
fun SlateSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppDesignTokens.TextMuted,
            letterSpacing = 0.8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        when {
            trailingContent != null -> trailingContent()
            !trailingText.isNullOrBlank() -> Text(
                text = trailingText,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppDesignTokens.TextMuted,
                letterSpacing = 0.4.sp
            )
        }
    }
}

@Composable
fun SlateCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = AppDesignTokens.CardRadius,
    containerColor: Color = AppDesignTokens.CardSurface,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderStroke = if (borderColor != null) {
        BorderStroke(1.dp, borderColor)
    } else {
        BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(AppDesignTokens.GlassBorderTop, AppDesignTokens.GlassBorderBottom)
            )
        )
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = borderStroke,
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = containerColor,
            border = borderStroke,
            content = content
        )
    }
}

@Composable
fun SlateStatusBadge(
    text: String,
    textColor: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    leadingDot: Boolean = false
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(backgroundColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingDot) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(textColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SlateFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = if (selected) AppDesignTokens.Primary else AppDesignTokens.MutedSurface,
        border = if (selected) null else BorderStroke(1.dp, AppDesignTokens.CardBorder)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) AppDesignTokens.OnPrimary else AppDesignTokens.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}
