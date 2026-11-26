package com.example.x_parentalcontrol.child.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.core.model.UsageReport
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.SuccessGreen
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChildStatusScreen(
    deviceName: String,
    isDeviceOwner: Boolean,
    hasUsageAccess: Boolean,
    hasNotificationAccess: Boolean,
    hasAccessibilityAccess: Boolean,
    hasSmsAccess: Boolean,
    hasCallAccess: Boolean,
    hasPhotoAccess: Boolean,
    hasContactAccess: Boolean,
    hasMicAccess: Boolean,
    isIgnoringBatteryOpt: Boolean,
    currentPolicy: DevicePolicy?,
    usageReport: UsageReport?,
    onRequestUsageAccess: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onRequestAccessibilityAccess: () -> Unit,
    onRequestSmsAccess: () -> Unit,
    onRequestCallAccess: () -> Unit,
    onRequestPhotoAccess: () -> Unit,
    onRequestContactAccess: () -> Unit,
    onRequestMicAccess: () -> Unit,
    onRequestDisableBatteryOpt: () -> Unit,
    onToggleCamouflage: (Boolean) -> Unit,
    onEmergencyCall: () -> Unit
) {
    val dailyLimit = currentPolicy?.dailyLimitMinutes ?: 180
    val todayUsed = usageReport?.totalForegroundMinutes ?: 0
    val remainingMins = (dailyLimit - todayUsed).coerceAtLeast(0)

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBackground,
                    titleContentColor = TextPrimary
                ),
                title = { Text("Protection Dashboard", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Device Protection Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .background(PrimaryAccent.copy(alpha = 0.2f), shape = CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column {
                        Text(
                            text = deviceName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = SuccessGreen
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isDeviceOwner) "Device Owner Admin Active" else "Active Protection Service",
                                fontSize = 12.sp,
                                color = SuccessGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Today's Screen Time Usage Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = SecondaryAccent,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Today's Screen Time",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }

                        Text(
                            text = "${todayUsed / 60}h ${todayUsed % 60}m",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SecondaryAccent
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Daily Limit: ${dailyLimit / 60}h ${dailyLimit % 60}m  |  Remaining: ${remainingMins / 60}h ${remainingMins % 60}m",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }

            // Permissions & Keep-Alive Settings Panel
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Protection & Keep-Alive Permissions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PermissionRow(
                            title = "SMS Messages Monitor",
                            active = hasSmsAccess,
                            icon = Icons.AutoMirrored.Filled.Message,
                            onRequest = onRequestSmsAccess
                        )

                        PermissionRow(
                            title = "Call Logs Monitor",
                            active = hasCallAccess,
                            icon = Icons.Default.Phone,
                            onRequest = onRequestCallAccess
                        )

                        PermissionRow(
                            title = "Photos & Media Monitor",
                            active = hasPhotoAccess,
                            icon = Icons.Default.Image,
                            onRequest = onRequestPhotoAccess
                        )

                        PermissionRow(
                            title = "Contacts Monitor",
                            active = hasContactAccess,
                            icon = Icons.Default.Contacts,
                            onRequest = onRequestContactAccess
                        )

                        PermissionRow(
                            title = "Microphone & Audio Monitor",
                            active = hasMicAccess,
                            icon = Icons.Default.Mic,
                            onRequest = onRequestMicAccess
                        )

                        PermissionRow(
                            title = "Accessibility Lock Service",
                            active = hasAccessibilityAccess,
                            icon = Icons.Default.Accessibility,
                            onRequest = onRequestAccessibilityAccess
                        )

                        PermissionRow(
                            title = "Social Activity Monitor",
                            active = hasNotificationAccess,
                            icon = Icons.Default.Notifications,
                            onRequest = onRequestNotificationAccess
                        )

                        PermissionRow(
                            title = "Permanent Keep-Alive",
                            active = isIgnoringBatteryOpt,
                            icon = Icons.Default.BatterySaver,
                            onRequest = onRequestDisableBatteryOpt
                        )

                        // App Camouflage Mode Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = Icons.Default.VisibilityOff,
                                    contentDescription = null,
                                    tint = PrimaryAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "App Camouflage",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onToggleCamouflage(true) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Hide Icon", fontSize = 11.sp)
                                }
                                OutlinedButton(
                                    onClick = { onToggleCamouflage(false) },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Show Icon", fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Emergency Parent Contact Call Button
            Button(
                onClick = onEmergencyCall,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
            ) {
                Icon(Icons.Default.PhoneInTalk, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Emergency Call / Contact Parent", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

@Composable
fun PermissionRow(
    title: String,
    active: Boolean,
    icon: ImageVector,
    onRequest: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = if (active) Icons.Default.CheckCircle else icon,
                contentDescription = null,
                tint = if (active) SuccessGreen else Color(0xFFFF5252),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
        }

        if (active) {
            Box(
                modifier = Modifier
                    .background(SuccessGreen.copy(alpha = 0.15f), shape = RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(text = "ACTIVE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
            }
        } else {
            OutlinedButton(
                onClick = onRequest,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Enable", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFF5252))
            }
        }
    }
}
