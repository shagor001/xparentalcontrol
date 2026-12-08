package com.example.x_parentalcontrol.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.ui.theme.RefCardBackground
import com.example.x_parentalcontrol.ui.theme.RefCardBorder
import com.example.x_parentalcontrol.ui.theme.RefNeonCyan
import com.example.x_parentalcontrol.ui.theme.RefNeonGreen
import com.example.x_parentalcontrol.ui.theme.RefNeonOrange
import com.example.x_parentalcontrol.ui.theme.RefNeonPink
import com.example.x_parentalcontrol.ui.theme.RefNeonPurple
import com.example.x_parentalcontrol.ui.theme.RefTextPrimary
import com.example.x_parentalcontrol.ui.theme.RefTextSecondary

data class DonutSegment(
    val label: String,
    val percentage: Float,
    val color: Color
)

@Composable
fun RefMultiColorDonutChart(
    usedMinutes: Int,
    segments: List<DonutSegment> = emptyList(),
    modifier: Modifier = Modifier
) {
    val defaultSegments = remember {
        listOf(
            DonutSegment("Instagram", 0.35f, RefNeonPink),
            DonutSegment("Facebook", 0.25f, RefNeonPurple),
            DonutSegment("WhatsApp", 0.20f, RefNeonCyan),
            DonutSegment("TikTok", 0.12f, RefNeonGreen),
            DonutSegment("Other", 0.08f, RefNeonOrange)
        )
    }

    val activeSegments = if (segments.isNotEmpty()) segments else defaultSegments
    val formattedTimeStr = "${usedMinutes / 60}hrs ${usedMinutes % 60}mins"

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = RefCardBackground),
        border = androidx.compose.foundation.BorderStroke(1.dp, RefCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(200.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 20.dp.toPx()
                    var startAngle = -90f

                    activeSegments.forEach { seg ->
                        val sweepAngle = seg.percentage * 360f
                        drawArc(
                            color = seg.color,
                            startAngle = startAngle,
                            sweepAngle = sweepAngle - 4f, // 4deg gap between segments
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        startAngle += sweepAngle
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "TODAY",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = RefTextSecondary,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = formattedTimeStr,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RefTextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Color Legend Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                activeSegments.take(3).forEach { seg ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(seg.color, shape = CircleShape)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = seg.label, fontSize = 11.sp, color = RefTextSecondary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                activeSegments.drop(3).forEach { seg ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(seg.color, shape = CircleShape)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = seg.label, fontSize = 11.sp, color = RefTextSecondary)
                    }
                }
            }
        }
    }
}
