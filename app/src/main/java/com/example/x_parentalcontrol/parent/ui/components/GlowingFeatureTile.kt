package com.example.x_parentalcontrol.parent.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.ui.theme.AppDesignTokens
import com.example.x_parentalcontrol.ui.theme.LocalIsDarkTheme

/**
 * Glassmorphic feature tile with a color-matched radial ambient backlight glow behind a
 * full-color drawable resource (`R.drawable.ic_glass_*`, tint = null / Color.Unspecified)
 * and an optional dynamic unread/new pill badge drawn in code.
 */
@Composable
fun GlowingFeatureTile(
    title: String,
    subtitle: String,
    @DrawableRes iconRes: Int,
    glowColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconSize: Dp = 46.dp,
    tileHeight: Dp = 118.dp,
    titleFontSize: TextUnit = 9.5.sp,
    subtitleFontSize: TextUnit = 10.sp,
    subtitleColor: Color = AppDesignTokens.TextSecondary,
    uppercaseTitle: Boolean = false,
    badgeCount: Int = 0
) {
    val isDark = LocalIsDarkTheme.current
    val shape = RoundedCornerShape(AppDesignTokens.CardRadius)
    val borderBrush = if (isDark) {
        Brush.verticalGradient(listOf(Color(0xFF263348), Color(0xFF182132)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFFCBD5E1)))
    }
    val glowAlpha = if (isDark) 0.28f else 0.16f

    Surface(
        onClick = onClick,
        modifier = modifier.height(tileHeight),
        shape = shape,
        color = AppDesignTokens.CardSurface,
        border = BorderStroke(1.dp, borderBrush)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Icon slot with ambient radial backlight glow + optional dynamic badge overlay
                Box(
                    modifier = Modifier.size(iconSize + 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    glowColor.copy(alpha = glowAlpha),
                                    glowColor.copy(alpha = glowAlpha * 0.35f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.minDimension * 0.56f
                            )
                        )
                    }

                    Image(
                        painter = painterResource(id = iconRes),
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(iconSize)
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = if (uppercaseTitle) title.uppercase() else title,
                        fontSize = titleFontSize,
                        lineHeight = (titleFontSize.value + 2f).sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppDesignTokens.TextPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        fontSize = subtitleFontSize,
                        lineHeight = (subtitleFontSize.value + 2f).sp,
                        fontWeight = FontWeight.Medium,
                        color = subtitleColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 1.dp, end = 2.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(AppDesignTokens.Destructive)
                )
            }
        }
    }
}
