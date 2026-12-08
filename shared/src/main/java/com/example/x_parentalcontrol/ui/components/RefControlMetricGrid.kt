package com.example.x_parentalcontrol.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.ui.theme.RefCardBackground
import com.example.x_parentalcontrol.ui.theme.RefCardBorder
import com.example.x_parentalcontrol.ui.theme.RefNeonCyan
import com.example.x_parentalcontrol.ui.theme.RefNeonGreen
import com.example.x_parentalcontrol.ui.theme.RefNeonPurple
import com.example.x_parentalcontrol.ui.theme.RefTextPrimary
import com.example.x_parentalcontrol.ui.theme.RefTextSecondary

@Composable
fun RefControlMetricGrid(
    blockedAppsCount: Int,
    blockedWebsitesCount: Int,
    limitedAppsCount: Int,
    onOpenAppBlocking: () -> Unit,
    onOpenWebBlocking: () -> Unit,
    onOpenScreenTimeLimits: () -> Unit,
    onOpenLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RefMetricCard(
                modifier = Modifier.weight(1f),
                count = String.format(java.util.Locale.US, "%02d", blockedAppsCount),
                label = "Blocked Apps",
                icon = Icons.Default.Block,
                iconColor = Color(0xFFFF5252),
                onClick = onOpenAppBlocking
            )

            RefMetricCard(
                modifier = Modifier.weight(1f),
                count = String.format(java.util.Locale.US, "%02d", blockedWebsitesCount),
                label = "Blocked Websites",
                icon = Icons.Default.Language,
                iconColor = RefNeonCyan,
                onClick = onOpenWebBlocking
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RefMetricCard(
                modifier = Modifier.weight(1f),
                count = "01",
                label = "Active Protection",
                icon = Icons.Default.LocationOn,
                iconColor = RefNeonGreen,
                onClick = onOpenLocation
            )

            RefMetricCard(
                modifier = Modifier.weight(1f),
                count = String.format(java.util.Locale.US, "%02d", limitedAppsCount),
                label = "Limited App Access",
                icon = Icons.Default.Timer,
                iconColor = RefNeonPurple,
                onClick = onOpenScreenTimeLimits
            )
        }
    }
}

@Composable
fun RefMetricCard(
    count: String,
    label: String,
    icon: ImageVector,
    iconColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(90.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = RefCardBackground),
        border = BorderStroke(1.dp, RefCardBorder)
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = count,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = RefTextPrimary
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = RefTextSecondary
            )
        }
    }
}
