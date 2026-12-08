package com.example.x_parentalcontrol.child.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.ui.components.GuardianScreenHeaderCard
import com.example.x_parentalcontrol.ui.components.GuardianStatusPill
import com.example.x_parentalcontrol.ui.theme.CardBorder
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.SuccessGreen
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary
import com.example.x_parentalcontrol.ui.theme.WarningAmber

@Composable
fun ChildProvisioningScreen(
    isDeviceOwner: Boolean,
    hasUsageAccess: Boolean,
    hasNotificationAccess: Boolean,
    hasAccessibilityAccess: Boolean,
    hasSmsAccess: Boolean,
    hasLocationAccess: Boolean = false,
    hasCameraAccess: Boolean = false,
    hasOverlayAccess: Boolean = false,
    areAppNotificationsDisabled: Boolean = false,
    onRequestUsageAccess: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onRequestAccessibilityAccess: () -> Unit,
    onRequestSmsAccess: () -> Unit,
    onRequestLocationAccess: () -> Unit = {},
    onRequestCameraAccess: () -> Unit = {},
    onRequestOverlayAccess: () -> Unit = {},
    onRequestDisableAppNotifications: () -> Unit = {},
    onContinueToPairing: () -> Unit
) {
    val grantedCount = listOf(
        hasSmsAccess,
        hasUsageAccess,
        hasAccessibilityAccess,
        hasNotificationAccess,
        hasLocationAccess,
        hasCameraAccess,
        hasOverlayAccess,
        areAppNotificationsDisabled
    ).count { it }

    Scaffold(
        containerColor = DarkBackground,
        bottomBar = {
            Surface(
                color = DarkBackground.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = onContinueToPairing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                        enabled = true
                    ) {
                        Text(
                            text = stringResource(id = R.string.continue_to_parent_pairing),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(padding)
                .padding(horizontal = 18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            GuardianScreenHeaderCard(
                title = stringResource(id = R.string.child_device_setup),
                subtitle = stringResource(id = R.string.grant_permissions_subtitle),
                icon = Icons.Default.Security,
                accentColor = SecondaryAccent,
                trailingBadge = stringResource(id = R.string.ready_count_fmt, grantedCount)
            )

            // Device Owner / Protection Status Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(
                    1.dp,
                    if (isDeviceOwner) SuccessGreen.copy(alpha = 0.45f) else SecondaryAccent.copy(alpha = 0.35f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                (if (isDeviceOwner) SuccessGreen else SecondaryAccent).copy(alpha = 0.14f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isDeviceOwner) Icons.Default.CheckCircle else Icons.Default.Info,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = if (isDeviceOwner) SuccessGreen else SecondaryAccent
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isDeviceOwner) {
                                stringResource(id = R.string.device_owner_active)
                            } else {
                                stringResource(id = R.string.standard_mode_overlay)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isDeviceOwner) {
                                stringResource(id = R.string.device_owner_desc)
                            } else {
                                stringResource(id = R.string.standard_mode_desc)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            ProvisioningPermissionCard(
                title = "SMS & Remote Control Access",
                description = "Allows X-Parental Control to monitor incoming SMS messages and execute parent remote SMS commands.",
                icon = Icons.AutoMirrored.Filled.Message,
                isGranted = hasSmsAccess,
                grantedLabel = "SMS Permission Granted",
                actionLabel = "Grant SMS & Remote Control Permission",
                onRequest = onRequestSmsAccess
            )

            ProvisioningPermissionCard(
                title = "Usage Access (Screen Time)",
                description = "Tracks daily screen time and per-app usage limits so parents can enforce healthy digital schedules.",
                icon = Icons.Default.Timer,
                isGranted = hasUsageAccess,
                grantedLabel = "Usage Access Granted",
                actionLabel = "Enable Usage Access",
                onRequest = onRequestUsageAccess
            )

            ProvisioningPermissionCard(
                title = "Accessibility Lock Service",
                description = "Enables sub-50ms instant app locking and active social chat monitoring (WhatsApp, Messenger, IMO).",
                icon = Icons.Default.Accessibility,
                isGranted = hasAccessibilityAccess,
                grantedLabel = "Accessibility Active",
                actionLabel = "Enable Accessibility Lock Service",
                onRequest = onRequestAccessibilityAccess
            )

            ProvisioningPermissionCard(
                title = "Social Activity Listener",
                description = "Monitors incoming chat notifications from Messenger, WhatsApp, IMO, Telegram, and SMS.",
                icon = Icons.Default.Notifications,
                isGranted = hasNotificationAccess,
                grantedLabel = "Notification Listener Active",
                actionLabel = "Enable Notification Listener",
                onRequest = onRequestNotificationAccess
            )

            ProvisioningPermissionCard(
                title = "Device Location Access",
                description = "Allows parents to locate the child device during safety check-ins or when lost.",
                icon = Icons.Default.LocationOn,
                isGranted = hasLocationAccess,
                grantedLabel = "Location Permission Granted",
                actionLabel = "Grant Location Permission",
                onRequest = onRequestLocationAccess
            )

            ProvisioningPermissionCard(
                title = "Camera Safety Checks",
                description = "Allows parent-triggered front or rear safety photo checks when checking on the device.",
                icon = Icons.Default.CameraAlt,
                isGranted = hasCameraAccess,
                grantedLabel = "Camera Permission Granted",
                actionLabel = "Grant Camera Permission",
                onRequest = onRequestCameraAccess
            )

            ProvisioningPermissionCard(
                title = "Display Over Other Apps",
                description = "Allows lock overlays and secret dialpad recovery (*#1234#) to appear reliably on Android 10+.",
                icon = Icons.Default.Layers,
                isGranted = hasOverlayAccess,
                grantedLabel = "Overlay Permission Granted",
                actionLabel = "Allow Display Over Other Apps",
                onRequest = onRequestOverlayAccess
            )

            ProvisioningPermissionCard(
                title = "Turn Off App Notifications",
                description = "Disable system notifications for this app so background services and alerts stay completely hidden from the child.",
                icon = Icons.Default.NotificationsOff,
                isGranted = areAppNotificationsDisabled,
                grantedLabel = "App Notifications Disabled (Hidden)",
                actionLabel = "Turn Off App Notifications",
                activePillText = stringResource(id = R.string.hidden_pill),
                allowTapWhenGranted = true,
                onRequest = onRequestDisableAppNotifications
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ProvisioningPermissionCard(
    title: String,
    description: String,
    icon: ImageVector,
    isGranted: Boolean,
    grantedLabel: String,
    actionLabel: String,
    activePillText: String? = null,
    allowTapWhenGranted: Boolean = false,
    onRequest: () -> Unit
) {
    val accent = if (isGranted) SuccessGreen else WarningAmber
    val resolvedActivePill = activePillText ?: stringResource(id = R.string.active).uppercase()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(
            1.dp,
            if (isGranted) SuccessGreen.copy(alpha = 0.45f) else CardBorder
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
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
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isGranted) Icons.Default.CheckCircle else icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                GuardianStatusPill(
                    text = if (isGranted) resolvedActivePill else stringResource(id = R.string.required_pill),
                    color = accent
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (!isGranted) {
                OutlinedButton(
                    onClick = onRequest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                ) {
                    Text(
                        text = actionLabel,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = grantedLabel,
                            color = SuccessGreen,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (allowTapWhenGranted) {
                        OutlinedButton(
                            onClick = onRequest,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text(stringResource(id = R.string.settings), fontSize = 11.sp, color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}
