package com.example.x_parentalcontrol.child.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.core.model.UsageReport
import com.example.x_parentalcontrol.ui.components.GuardianStatusPill
import com.example.x_parentalcontrol.ui.components.guardianTopBarColors
import com.example.x_parentalcontrol.ui.theme.CardBorder
import com.example.x_parentalcontrol.ui.theme.DangerRed
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.SuccessGreen
import com.example.x_parentalcontrol.ui.theme.SurfaceElevated
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary
import com.example.x_parentalcontrol.ui.theme.WarningAmber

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
    hasLocationAccess: Boolean = false,
    hasCameraAccess: Boolean = false,
    hasOverlayAccess: Boolean = false,
    areAppNotificationsDisabled: Boolean = false,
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
    onRequestLocationAccess: () -> Unit = {},
    onRequestCameraAccess: () -> Unit = {},
    onRequestOverlayAccess: () -> Unit = {},
    onRequestDisableAppNotifications: () -> Unit = {},
    onRequestDisableBatteryOpt: () -> Unit,
    onToggleCamouflage: (Boolean) -> Unit,
    onEmergencyCall: () -> Unit
) {
    val dailyLimit = currentPolicy?.dailyLimitMinutes ?: 0
    val todayUsed = usageReport?.totalForegroundMinutes ?: 0
    val isUnlimited = dailyLimit <= 0
    val remainingMins = if (isUnlimited) 99999 else (dailyLimit - todayUsed).coerceAtLeast(0)
    val progress = if (isUnlimited) 0f else (todayUsed.toFloat() / dailyLimit.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val usageTint = when {
        progress >= 0.95f -> DangerRed
        progress >= 0.75f -> WarningAmber
        else -> SecondaryAccent
    }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                colors = guardianTopBarColors(),
                title = {
                    Text(
                        text = stringResource(id = R.string.protection_dashboard),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            // Hero Device Protection Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    PrimaryAccent.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(PrimaryAccent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = deviceName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(SuccessGreen)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isDeviceOwner) {
                                    stringResource(id = R.string.device_owner_admin_active)
                                } else {
                                    stringResource(id = R.string.active_protection_service)
                                },
                                fontSize = 12.sp,
                                color = SuccessGreen,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    GuardianStatusPill(
                        text = if (isDeviceOwner) stringResource(id = R.string.owner_pill) else stringResource(id = R.string.guarded_pill),
                        color = SuccessGreen
                    )
                }
            }

            // Today's Screen Time Usage Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(usageTint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = usageTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(id = R.string.todays_screen_time),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }

                        Text(
                            text = "${todayUsed / 60}h ${todayUsed % 60}m",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = usageTint
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = usageTint,
                        trackColor = SurfaceElevated,
                        strokeCap = StrokeCap.Round
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isUnlimited) {
                                stringResource(id = R.string.daily_limit_unlimited)
                            } else {
                                stringResource(id = R.string.daily_limit_hm_fmt, dailyLimit / 60, dailyLimit % 60)
                            },
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                        Text(
                            text = if (isUnlimited) {
                                stringResource(id = R.string.unlimited)
                            } else {
                                stringResource(id = R.string.remaining_hm_fmt, remainingMins / 60, remainingMins % 60)
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = usageTint
                        )
                    }
                }
            }

            // Permissions & Keep-Alive Settings Panel
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = stringResource(id = R.string.protection_permissions_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PermissionRow(
                            title = "SMS Messages Monitor",
                            active = hasSmsAccess,
                            icon = Icons.AutoMirrored.Filled.Message,
                            onRequest = onRequestSmsAccess
                        )
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))
                        PermissionRow(
                            title = "Call Logs Monitor",
                            active = hasCallAccess,
                            icon = Icons.Default.Phone,
                            onRequest = onRequestCallAccess
                        )
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))
                        PermissionRow(
                            title = "Photos & Media Monitor",
                            active = hasPhotoAccess,
                            icon = Icons.Default.Image,
                            onRequest = onRequestPhotoAccess
                        )
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))
                        PermissionRow(
                            title = "Contacts Monitor",
                            active = hasContactAccess,
                            icon = Icons.Default.Contacts,
                            onRequest = onRequestContactAccess
                        )
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))
                        PermissionRow(
                            title = "Microphone & Audio Monitor",
                            active = hasMicAccess,
                            icon = Icons.Default.Mic,
                            onRequest = onRequestMicAccess
                        )
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))
                        PermissionRow(
                            title = "Location Access (Find Device)",
                            active = hasLocationAccess,
                            icon = Icons.Default.LocationOn,
                            onRequest = onRequestLocationAccess
                        )
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))
                        PermissionRow(
                            title = "Camera Safety Checks",
                            active = hasCameraAccess,
                            icon = Icons.Default.CameraAlt,
                            onRequest = onRequestCameraAccess
                        )
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))
                        PermissionRow(
                            title = "Usage Access (Screen Time)",
                            active = hasUsageAccess,
                            icon = Icons.Default.Timer,
                            onRequest = onRequestUsageAccess
                        )
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))
                        PermissionRow(
                            title = "Display Over Other Apps",
                            active = hasOverlayAccess,
                            icon = Icons.Default.Layers,
                            onRequest = onRequestOverlayAccess
                        )
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))
                        PermissionRow(
                            title = "Accessibility Lock Service",
                            active = hasAccessibilityAccess,
                            icon = Icons.Default.Accessibility,
                            onRequest = onRequestAccessibilityAccess
                        )
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))
                        PermissionRow(
                            title = "Social Activity Monitor",
                            active = hasNotificationAccess,
                            icon = Icons.Default.Notifications,
                            onRequest = onRequestNotificationAccess
                        )
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))
                        PermissionRow(
                            title = "Permanent Keep-Alive",
                            active = isIgnoringBatteryOpt,
                            icon = Icons.Default.BatterySaver,
                            onRequest = onRequestDisableBatteryOpt
                        )
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))
                        PermissionRow(
                            title = "Hide App Notifications",
                            active = areAppNotificationsDisabled,
                            icon = Icons.Default.NotificationsOff,
                            onRequest = onRequestDisableAppNotifications,
                            activeLabel = stringResource(id = R.string.hidden_pill),
                            actionLabel = stringResource(id = R.string.turn_off),
                            clickableWhenActive = true
                        )
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))

                        // App Camouflage Mode Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(PrimaryAccent.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VisibilityOff,
                                        contentDescription = null,
                                        tint = PrimaryAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(id = R.string.app_camouflage),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onToggleCamouflage(true) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    border = BorderStroke(1.dp, CardBorder)
                                ) {
                                    Text(stringResource(id = R.string.hide_icon), fontSize = 11.sp, color = TextPrimary)
                                }
                                OutlinedButton(
                                    onClick = { onToggleCamouflage(false) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    border = BorderStroke(1.dp, CardBorder)
                                ) {
                                    Text(stringResource(id = R.string.show_icon), fontSize = 11.sp, color = TextPrimary)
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
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
            ) {
                Icon(Icons.Default.PhoneInTalk, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(id = R.string.emergency_call_parent),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
fun PermissionRow(
    title: String,
    active: Boolean,
    icon: ImageVector,
    onRequest: () -> Unit,
    activeLabel: String = "ACTIVE",
    actionLabel: String = "Enable",
    clickableWhenActive: Boolean = false
) {
    val accent = if (active) SuccessGreen else DangerRed

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (active && clickableWhenActive) Modifier.clickable { onRequest() } else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (active) Icons.Default.CheckCircle else icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
        }

        if (active) {
            GuardianStatusPill(text = activeLabel, color = SuccessGreen)
        } else {
            OutlinedButton(
                onClick = onRequest,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.55f))
            ) {
                Text(
                    text = actionLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = DangerRed
                )
            }
        }
    }
}
