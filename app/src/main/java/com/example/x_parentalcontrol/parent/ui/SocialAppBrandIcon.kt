package com.example.x_parentalcontrol.parent.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.ui.theme.AppDesignTokens

/**
 * Renders an authentic multi-color brand app icon squircle for each monitored messaging/social platform.
 */
@Composable
fun SocialAppBrandTileIcon(
    appKey: String,
    size: Dp = 46.dp,
    modifier: Modifier = Modifier
) {
    val cornerRadius = size * 0.24f
    val shape = RoundedCornerShape(cornerRadius)

    when (appKey.uppercase()) {
        "WHATSAPP" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF5BF073), Color(0xFF1FA855))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = SocialBrandIcons.WhatsApp,
                    contentDescription = "WhatsApp",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.62f)
                )
            }
        }

        "MESSENGER", "FACEBOOK" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFFF8FAFC)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.14f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val bubbleBrush = Brush.linearGradient(
                        colors = listOf(Color(0xFF0099FF), Color(0xFFA033FF), Color(0xFFFF5280)),
                        start = Offset(0f, h),
                        end = Offset(w, 0f)
                    )
                    // Main rounded chat bubble + tail
                    val bubble = Path().apply {
                        addOval(androidx.compose.ui.geometry.Rect(0f, 0f, w, h * 0.88f))
                        moveTo(w * 0.20f, h * 0.74f)
                        lineTo(w * 0.16f, h)
                        lineTo(w * 0.42f, h * 0.85f)
                        close()
                    }
                    drawPath(bubble, brush = bubbleBrush)

                    // White lightning bolt
                    val bolt = Path().apply {
                        moveTo(w * 0.26f, h * 0.56f)
                        lineTo(w * 0.46f, h * 0.30f)
                        lineTo(w * 0.56f, h * 0.44f)
                        lineTo(w * 0.74f, h * 0.30f)
                        lineTo(w * 0.54f, h * 0.56f)
                        lineTo(w * 0.44f, h * 0.42f)
                        close()
                    }
                    drawPath(bolt, color = Color.White)
                }
            }
        }

        "IMO" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFFF8FAFC)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.12f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val strokePx = w * 0.09f
                    val path = Path().apply {
                        addOval(androidx.compose.ui.geometry.Rect(strokePx / 2f, strokePx / 2f, w - strokePx / 2f, h * 0.88f))
                    }
                    drawPath(path, color = Color(0xFF1A82E2), style = Stroke(width = strokePx))
                    // Tail
                    val tail = Path().apply {
                        moveTo(w * 0.22f, h * 0.76f)
                        lineTo(w * 0.10f, h * 0.96f)
                        lineTo(w * 0.36f, h * 0.86f)
                    }
                    drawPath(tail, color = Color(0xFF1A82E2), style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                Text(
                    text = "imo",
                    color = Color(0xFF1A82E2),
                    fontSize = (size.value * 0.26f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier.offset(y = (-1).dp)
                )
            }
        }

        "INSTAGRAM" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFFEDA75),
                                Color(0xFFFA7E1E),
                                Color(0xFFD62976),
                                Color(0xFF962FBF),
                                Color(0xFF4F5BD5)
                            ),
                            start = Offset(0f, Float.POSITIVE_INFINITY),
                            end = Offset(Float.POSITIVE_INFINITY, 0f)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.18f)) {
                    val w = this.size.width
                    val strokePx = w * 0.095f
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(strokePx / 2f, strokePx / 2f),
                        size = Size(w - strokePx, w - strokePx),
                        cornerRadius = CornerRadius(w * 0.28f, w * 0.28f),
                        style = Stroke(width = strokePx)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = w * 0.21f,
                        center = Offset(w / 2f, w / 2f),
                        style = Stroke(width = strokePx)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = w * 0.06f,
                        center = Offset(w * 0.75f, w * 0.25f)
                    )
                }
            }
        }

        "TELEGRAM" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF37AEE2), Color(0xFF1E96C8))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = SocialBrandIcons.Telegram,
                    contentDescription = "Telegram",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.60f)
                )
            }
        }

        "SNAPCHAT" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFFFFFC00)),
                contentAlignment = Alignment.Center
            ) {
                // Dark outline shadow behind white ghost for crisp legibility
                Icon(
                    imageVector = SocialBrandIcons.Snapchat,
                    contentDescription = null,
                    tint = Color(0xFF111827),
                    modifier = Modifier.size(size * 0.65f)
                )
                Icon(
                    imageVector = SocialBrandIcons.Snapchat,
                    contentDescription = "Snapchat",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.56f)
                )
            }
        }

        "SKYPE" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF00AFF0), Color(0xFF0078D4))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.14f)) {
                    val w = this.size.width
                    drawCircle(color = Color.White, radius = w * 0.24f, center = Offset(w * 0.27f, w * 0.27f))
                    drawCircle(color = Color.White, radius = w * 0.24f, center = Offset(w * 0.73f, w * 0.73f))
                    drawCircle(color = Color.White, radius = w * 0.40f, center = Offset(w * 0.50f, w * 0.50f))
                }
                Text(
                    text = "S",
                    color = Color(0xFF0088D1),
                    fontSize = (size.value * 0.44f).sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        "HANGOUTS" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFFF8FAFC)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.16f)) {
                    val w = this.size.width
                    val h = this.size.height
                    // Back dark green bubble
                    drawRoundRect(
                        color = Color(0xFF00832D),
                        topLeft = Offset(w * 0.08f, h * 0.06f),
                        size = Size(w * 0.68f, h * 0.58f),
                        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
                    )
                    // Front bright green bubble
                    drawRoundRect(
                        color = Color(0xFF00AC47),
                        topLeft = Offset(w * 0.24f, h * 0.26f),
                        size = Size(w * 0.68f, h * 0.56f),
                        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
                    )
                    // Tail
                    val tail = Path().apply {
                        moveTo(w * 0.28f, h * 0.76f)
                        lineTo(w * 0.18f, h * 0.96f)
                        lineTo(w * 0.46f, h * 0.80f)
                        close()
                    }
                    drawPath(tail, color = Color(0xFF00AC47))
                }
            }
        }

        "LINE" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFF06C755)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.14f)) {
                    val w = this.size.width
                    val h = this.size.height
                    drawOval(color = Color.White, topLeft = Offset(0f, h * 0.04f), size = Size(w, h * 0.78f))
                    val tail = Path().apply {
                        moveTo(w * 0.42f, h * 0.76f)
                        lineTo(w * 0.52f, h * 0.96f)
                        lineTo(w * 0.64f, h * 0.76f)
                        close()
                    }
                    drawPath(tail, color = Color.White)
                }
                Text(
                    text = "LINE",
                    color = Color(0xFF06C755),
                    fontSize = (size.value * 0.22f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    modifier = Modifier.offset(y = (-2).dp)
                )
            }
        }

        "VIBER" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF7B61FF), Color(0xFF5B36A8))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = "Viber",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }

        "SIGNAL" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFF3A76F0)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.16f)) {
                    val w = this.size.width
                    val h = this.size.height
                    // Outer dashed ring
                    drawCircle(
                        color = Color.White.copy(alpha = 0.9f),
                        radius = w * 0.46f,
                        center = Offset(w / 2f, h / 2f),
                        style = Stroke(
                            width = w * 0.06f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.15f, w * 0.09f), 0f),
                            cap = StrokeCap.Round
                        )
                    )
                    // Inner solid white chat bubble
                    drawCircle(
                        color = Color.White,
                        radius = w * 0.34f,
                        center = Offset(w / 2f, h / 2f)
                    )
                    val tail = Path().apply {
                        moveTo(w * 0.24f, h * 0.66f)
                        lineTo(w * 0.18f, h * 0.84f)
                        lineTo(w * 0.38f, h * 0.78f)
                        close()
                    }
                    drawPath(tail, color = Color.White)
                }
            }
        }

        "TWITTER" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF29B6F6), Color(0xFF1DA1F2))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = SocialBrandIcons.TwitterX,
                    contentDescription = "Twitter / X",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.52f)
                )
            }
        }

        "GMAIL" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFFF8FAFC)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.18f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val strokePx = w * 0.17f
                    val topY = h * 0.18f
                    val bottomY = h * 0.84f
                    val midY = h * 0.54f

                    // Left Blue pillar
                    drawLine(
                        color = Color(0xFF4285F4),
                        start = Offset(strokePx / 2f, topY),
                        end = Offset(strokePx / 2f, bottomY),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                    // Right Green pillar
                    drawLine(
                        color = Color(0xFF34A853),
                        start = Offset(w - strokePx / 2f, topY),
                        end = Offset(w - strokePx / 2f, bottomY),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                    // Center Red V
                    drawLine(
                        color = Color(0xFFEA4335),
                        start = Offset(strokePx / 2f, topY),
                        end = Offset(w / 2f, midY),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFEA4335),
                        start = Offset(w / 2f, midY),
                        end = Offset(w - strokePx / 2f, topY),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                    // Yellow top-right accent corner
                    drawCircle(
                        color = Color(0xFFFBBC05),
                        radius = strokePx * 0.45f,
                        center = Offset(w - strokePx / 2f, topY)
                    )
                }
            }
        }

        "TINDER" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFFFD297B), Color(0xFFFF655B)),
                            start = Offset(0f, Float.POSITIVE_INFINITY),
                            end = Offset(Float.POSITIVE_INFINITY, 0f)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = SocialBrandIcons.Tinder,
                    contentDescription = "Tinder",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.58f)
                )
            }
        }

        "WECHAT" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF3AD84B), Color(0xFF07C160))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.14f)) {
                    val w = this.size.width
                    val h = this.size.height
                    // Large back bubble
                    drawOval(color = Color.White, topLeft = Offset(0f, h * 0.08f), size = Size(w * 0.72f, h * 0.56f))
                    // Eyes on large bubble
                    drawCircle(color = Color(0xFF07C160), radius = w * 0.045f, center = Offset(w * 0.24f, h * 0.30f))
                    drawCircle(color = Color(0xFF07C160), radius = w * 0.045f, center = Offset(w * 0.46f, h * 0.30f))

                    // Small front bubble (subtle green stroke border to separate)
                    drawOval(
                        color = Color(0xFF07C160),
                        topLeft = Offset(w * 0.34f, h * 0.38f),
                        size = Size(w * 0.66f, h * 0.52f)
                    )
                    drawOval(
                        color = Color.White,
                        topLeft = Offset(w * 0.38f, h * 0.42f),
                        size = Size(w * 0.58f, h * 0.44f)
                    )
                    drawCircle(color = Color(0xFF07C160), radius = w * 0.04f, center = Offset(w * 0.57f, h * 0.60f))
                    drawCircle(color = Color(0xFF07C160), radius = w * 0.04f, center = Offset(w * 0.76f, h * 0.60f))
                }
            }
        }

        "YOUTUBE" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFF141824))
                    .border(1.dp, Color(0xFF242B3D), shape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = size * 0.72f, height = size * 0.50f)
                        .clip(RoundedCornerShape(size * 0.14f))
                        .background(Color(0xFFFF0000)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "YouTube",
                        tint = Color.White,
                        modifier = Modifier.size(size * 0.36f)
                    )
                }
            }
        }

        "TANGO" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFFF8A00), Color(0xFFEA580C))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoCall,
                    contentDescription = "Tango",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.58f)
                )
            }
        }

        "KIK" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(Color(0xFFF8FAFC)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "kik.",
                    color = Color(0xFF53B400),
                    fontSize = (size.value * 0.35f).sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.8).sp
                )
            }
        }

        "SMS" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF3B82F6), Color(0xFF2563EB))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Sms,
                    contentDescription = "SMS",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }

        "CALL" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF10B981), Color(0xFF059669))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Call,
                    contentDescription = "Phone",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }

        "GALLERY" -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFF59E0B), Color(0xFFD97706))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = "Gallery",
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }

        else -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(shape)
                    .background(AppDesignTokens.MutedSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = AppDesignTokens.Primary,
                    modifier = Modifier.size(size * 0.54f)
                )
            }
        }
    }
}

fun resolveSocialBrandKey(appName: String, packageName: String, title: String): String {
    val nameLower = appName.lowercase()
    val pkgLower = packageName.lowercase()
    val pkgSegments = pkgLower.split('.')
    val nameWords = nameLower.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }
    val titleLower = title.lowercase()
    val combined = "$nameLower $pkgLower $titleLower"

    return when {
        nameWords.contains("imo") || pkgSegments.contains("imo") || pkgLower.contains("imoim") -> "IMO"
        nameLower.contains("telegram") || pkgLower.contains("telegram") -> "TELEGRAM"
        nameLower.contains("whatsapp") || pkgLower.contains("whatsapp") -> "WHATSAPP"
        nameLower.contains("messenger") || pkgLower.contains("orca") || pkgLower.contains("facebook") -> "MESSENGER"
        nameLower.contains("youtube") || pkgLower.contains("youtube") -> "YOUTUBE"
        nameLower.contains("instagram") || pkgLower.contains("instagram") -> "INSTAGRAM"
        nameLower.contains("snapchat") || pkgLower.contains("snapchat") -> "SNAPCHAT"
        nameLower.contains("skype") || pkgLower.contains("skype") -> "SKYPE"
        nameLower.contains("gmail") || pkgLower.contains("android.gm") -> "GMAIL"
        nameLower.contains("twitter") || pkgLower.contains("twitter") -> "TWITTER"
        nameLower.contains("tinder") || pkgLower.contains("tinder") -> "TINDER"
        nameLower.contains("hangouts") || nameLower.contains("google chat") || pkgLower.contains("hangouts") || pkgLower.contains("dynamite") -> "HANGOUTS"
        nameWords.contains("line") || pkgSegments.contains("line") || pkgLower.contains("linecorp") -> "LINE"
        nameLower.contains("viber") || pkgLower.contains("viber") -> "VIBER"
        nameLower.contains("signal") || pkgLower.contains("signal") || pkgLower.contains("securesms") -> "SIGNAL"
        nameLower.contains("wechat") || pkgLower.contains("wechat") || pkgLower.contains("tencent") -> "WECHAT"
        nameLower.contains("tango") || pkgLower.contains("tango") -> "TANGO"
        nameWords.contains("kik") || pkgSegments.contains("kik") -> "KIK"
        combined.contains("phone") || combined.contains("call") || combined.contains("dialer") -> "CALL"
        combined.contains("sms") || combined.contains("messaging") || combined.contains("📩") -> "SMS"
        combined.contains("gallery") || combined.contains("photo") -> "GALLERY"
        else -> "OTHER"
    }
}
