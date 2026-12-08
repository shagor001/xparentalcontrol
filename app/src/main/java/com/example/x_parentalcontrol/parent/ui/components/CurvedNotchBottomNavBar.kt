package com.example.x_parentalcontrol.parent.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.ui.theme.AppDesignTokens
import com.example.x_parentalcontrol.ui.theme.LocalIsDarkTheme
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class LeapingNavTabItem(
    val label: String,
    val icon: ImageVector,
    val badgeCount: Int = 0
)

/**
 * Glowing Dark Curved-Notch Leaping-Orb Bottom Navigation Bar for the 5 core tabs.
 *
 * - Smooth, flicker-free single-driver animation (360ms, FastOutSlowInEasing).
 * - Symmetrical cubic Bézier concave cutout dead-centered under the orb on all 5 tabs.
 * - Floating 54dp luminous gradient orb (#60D5FF -> #3B82F6 -> #2563EB) with 24dp white icon.
 * - Soft ambient cyan-blue radial glow (#38BDF8 at 0.38f fading over a 78dp radius).
 * - Inactive tabs use #94A3B8 icons and 11sp labels (#F8FAFC SemiBold when active).
 * - Respects WindowInsets.navigationBars padding so Android gesture bar sits cleanly underneath.
 */
@Composable
fun CurvedNotchBottomNavBar(
    items: List<LeapingNavTabItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    val safeSelectedIndex = selectedIndex.coerceIn(0, items.lastIndex)

    // Continuous position & leap arc state: never snaps back on composition frame 0
    var currentTabPos by remember { mutableFloatStateOf(safeSelectedIndex.toFloat()) }
    var currentLeap by remember { mutableFloatStateOf(0f) }
    var orbIconIndex by remember { mutableIntStateOf(safeSelectedIndex) }

    LaunchedEffect(safeSelectedIndex) {
        val startPos = currentTabPos
        val targetPos = safeSelectedIndex.toFloat()
        if (abs(targetPos - startPos) < 0.001f) {
            currentTabPos = targetPos
            currentLeap = 0f
            orbIconIndex = safeSelectedIndex
            return@LaunchedEffect
        }

        try {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 360,
                    easing = FastOutSlowInEasing
                )
            ) { progress, _ ->
                currentTabPos = startPos + (targetPos - startPos) * progress
                currentLeap = sin(progress * PI).toFloat()
                if (progress >= 0.48f && orbIconIndex != safeSelectedIndex) {
                    orbIconIndex = safeSelectedIndex
                }
            }
        } finally {
            // Only settle to exact rest when this coroutine finishes naturally
        }
        currentTabPos = targetPos
        currentLeap = 0f
        orbIconIndex = safeSelectedIndex
    }

    val density = LocalDensity.current
    val navBarBottomPx = WindowInsets.navigationBars.getBottom(density)
    val navBarBottomDp = with(density) { navBarBottomPx.toDp() }

    val barSurfaceHeight = 68.dp
    val topOrbHeadroom = 46.dp // Room for floating 54dp orb + gentle leap arc + 78dp ambient glow
    val totalHeight = topOrbHeadroom + barSurfaceHeight + navBarBottomDp
    val orbSize = 54.dp
    val maxNotchDepth = 34.dp
    val maxLeapHeight = 16.dp

    val barTopYPx = with(density) { topOrbHeadroom.toPx() }
    val orbSizePx = with(density) { orbSize.toPx() }
    val maxNotchDepthPx = with(density) { maxNotchDepth.toPx() }
    val maxLeapHeightPx = with(density) { maxLeapHeight.toPx() }
    val maxNotchHalfWidthPx = with(density) { 44.dp.toPx() }
    val glowRadiusPx = with(density) { 78.dp.toPx() }
    val strokeWidthPx = with(density) { 1.dp.toPx() }

    val contourPath = remember { Path() }
    val fillPath = remember { Path() }

    val isDark = LocalIsDarkTheme.current
    val barSurfaceColor = AppDesignTokens.CardSurface
    val barBorderColor = AppDesignTokens.CardBorder
    val ambientCyan = Color(0xFF38BDF8)
    val glowAlpha = if (isDark) 0.38f else 0.24f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight)
    ) {
        val totalWidthPx = with(density) { maxWidth.toPx() }
        val itemCount = items.size
        val tabWidthPx = totalWidthPx / itemCount.toFloat()

        // Symmetrical notch half-width guaranteed to stay inside [0, totalWidthPx] even on Tab 0 & Tab 4
        val notchHalfWidthPx = min(maxNotchHalfWidthPx, tabWidthPx * 0.49f)

        // 1. Curved #111827 surface + 1dp #1F2937 top contour stroke + 78dp cyan ambient glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = tabWidthPx * (currentTabPos + 0.5f)
            val leap = currentLeap
            val notchDepth = maxNotchDepthPx * (1f - 0.30f * leap)
            val leapOffset = maxLeapHeightPx * leap

            val leftNotchStart = (cx - notchHalfWidthPx).coerceAtLeast(0f)
            val rightNotchEnd = (cx + notchHalfWidthPx).coerceAtMost(w)
            val leftSpan = cx - leftNotchStart
            val rightSpan = rightNotchEnd - cx

            contourPath.reset()
            contourPath.moveTo(0f, barTopYPx)
            if (leftNotchStart > 0f) {
                contourPath.lineTo(leftNotchStart, barTopYPx)
            }
            contourPath.cubicTo(
                leftNotchStart + leftSpan * 0.50f, barTopYPx,
                cx - leftSpan * 0.48f, barTopYPx + notchDepth,
                cx, barTopYPx + notchDepth
            )
            contourPath.cubicTo(
                cx + rightSpan * 0.48f, barTopYPx + notchDepth,
                rightNotchEnd - rightSpan * 0.50f, barTopYPx,
                rightNotchEnd, barTopYPx
            )
            if (rightNotchEnd < w) {
                contourPath.lineTo(w, barTopYPx)
            }

            fillPath.reset()
            fillPath.addPath(contourPath)
            fillPath.lineTo(w, h)
            fillPath.lineTo(0f, h)
            fillPath.close()

            drawPath(
                path = fillPath,
                color = barSurfaceColor
            )

            drawPath(
                path = contourPath,
                color = barBorderColor,
                style = Stroke(width = strokeWidthPx, cap = StrokeCap.Round)
            )

            // Ambient cyan-blue radial glow illuminating the dark cutout behind/beneath the orb
            val orbCenterY = (barTopYPx + 2f) - leapOffset
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ambientCyan.copy(alpha = glowAlpha),
                        Color(0xFF3B82F6).copy(alpha = glowAlpha * 0.38f),
                        Color.Transparent
                    ),
                    center = Offset(cx, orbCenterY),
                    radius = glowRadiusPx
                ),
                radius = glowRadiusPx,
                center = Offset(cx, orbCenterY)
            )
        }

        // 2. Five centered tab touch targets (distance-based icon fade, 11sp labels)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = topOrbHeadroom, bottom = navBarBottomDp)
                .height(barSurfaceHeight),
            verticalAlignment = Alignment.Bottom
        ) {
            items.forEachIndexed { index, item ->
                val isSelected = index == safeSelectedIndex
                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(barSurfaceHeight)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelectIndex(index) }
                        ),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    val dist = abs(currentTabPos - index.toFloat()).coerceIn(0f, 1f)
                                    val fade = ((dist - 0.35f) / 0.65f).coerceIn(0f, 1f)
                                    alpha = fade
                                    scaleX = 0.85f + 0.15f * fade
                                    scaleY = 0.85f + 0.15f * fade
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = AppDesignTokens.TextSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                            if (item.badgeCount > 0) {
                                NavUnreadBadge(
                                    count = item.badgeCount,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 7.dp, y = (-5).dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = item.label,
                            fontSize = 11.sp,
                            lineHeight = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) AppDesignTokens.TextPrimary else AppDesignTokens.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 3. Floating 54dp luminous gradient orb dead-centered on currentCenterX
        val orbItem = items[orbIconIndex.coerceIn(0, items.lastIndex)]
        val orbInteractionSource = remember { MutableInteractionSource() }

        Box(
            modifier = Modifier
                .offset {
                    val cx = tabWidthPx * (currentTabPos + 0.5f)
                    val orbCenterY = (barTopYPx + 1f) - (maxLeapHeightPx * currentLeap)
                    IntOffset(
                        x = (cx - orbSizePx / 2f).roundToInt(),
                        y = (orbCenterY - orbSizePx / 2f).roundToInt()
                    )
                }
                .size(orbSize),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(orbSize)
                    .shadow(
                        elevation = 14.dp,
                        shape = CircleShape,
                        ambientColor = Color(0xFF38BDF8),
                        spotColor = Color(0xFF38BDF8)
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF60D5FF),
                                Color(0xFF3B82F6),
                                Color(0xFF2563EB)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(orbSizePx, orbSizePx)
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color(0x66FFFFFF), Color(0x00FFFFFF))
                        ),
                        shape = CircleShape
                    )
                    .clickable(
                        interactionSource = orbInteractionSource,
                        indication = null,
                        onClick = { onSelectIndex(safeSelectedIndex) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = orbItem.icon,
                    contentDescription = orbItem.label,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            if (orbItem.badgeCount > 0) {
                NavUnreadBadge(
                    count = orbItem.badgeCount,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 3.dp, y = (-2).dp)
                )
            }
        }
    }
}

@Composable
private fun NavUnreadBadge(
    count: Int,
    modifier: Modifier = Modifier
) {
    val label = if (count > 99) "99+" else count.toString()
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(AppDesignTokens.Destructive)
            .border(1.5.dp, AppDesignTokens.CardSurface, RoundedCornerShape(50))
            .padding(horizontal = 5.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1
        )
    }
}
