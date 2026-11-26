package com.example.x_parentalcontrol.parent.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary

data class DailyUsage(
    val dayLabel: String,
    val minutes: Int,
    val isToday: Boolean = false
)

@Composable
fun WeeklyScreenTimeBarChart(
    weeklyData: List<DailyUsage> = emptyList(),
    modifier: Modifier = Modifier
) {
    val sampleData = remember(weeklyData) {
        if (weeklyData.isNotEmpty()) weeklyData else listOf(
            DailyUsage("Mon", 110),
            DailyUsage("Tue", 145),
            DailyUsage("Wed", 90),
            DailyUsage("Thu", 160),
            DailyUsage("Fri", 190),
            DailyUsage("Sat", 210),
            DailyUsage("Sun", 105, isToday = true)
        )
    }

    val maxMins = remember(sampleData) {
        (sampleData.maxOfOrNull { it.minutes } ?: 240).coerceAtLeast(120)
    }

    val avgMins = remember(sampleData) {
        sampleData.map { it.minutes }.average().toInt()
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Weekly Analytics",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "Daily Avg: ${avgMins / 60}h ${avgMins % 60}m",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Bar Chart Area
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                sampleData.forEach { day ->
                    val barHeightRatio = (day.minutes.toFloat() / maxMins.toFloat()).coerceIn(0.1f, 1f)
                    val animatedHeightRatio by animateFloatAsState(
                        targetValue = barHeightRatio,
                        animationSpec = tween(durationMillis = 800),
                        label = "BarHeightAnimation"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "${day.minutes / 60}h",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (day.isToday) PrimaryAccent else TextSecondary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )

                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .fillMaxHeight(animatedHeightRatio)
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(
                                    brush = if (day.isToday) {
                                        Brush.verticalGradient(listOf(PrimaryAccent, SecondaryAccent))
                                    } else {
                                        Brush.verticalGradient(listOf(SecondaryAccent.copy(alpha = 0.5f), DarkCardBackground))
                                    }
                                )
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = day.dayLabel,
                            fontSize = 11.sp,
                            fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (day.isToday) TextPrimary else TextSecondary
                        )
                    }
                }
            }
        }
    }
}
