package com.example.x_parentalcontrol.parent.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.ui.theme.AppDesignTokens
import com.example.x_parentalcontrol.ui.theme.SlateCard
import com.example.x_parentalcontrol.ui.theme.SlateFilterChip

/**
 * Pinned dark glassmorphic Top App Bar for the Parent Dashboard.
 * Uses [statusBarsPadding] so the header and device status card never clip under the status bar.
 */
@Composable
fun DashboardTopBar(
    planLabel: String?,
    isPlanExpired: Boolean = false,
    isExpiringSoon: Boolean = false,
    daysRemaining: Int = 0,
    familyId: String = "",
    parentEmail: String = "",
    onOpenSubscription: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val glowBlue = AppDesignTokens.Primary
    val glowCyan = AppDesignTokens.CyanAccent

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(AppDesignTokens.PageBg)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Blue glowing shield icon
        Box(
            modifier = Modifier.size(36.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowCyan.copy(alpha = 0.36f),
                            glowBlue.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.minDimension * 0.56f
                    )
                )
            }
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = AppDesignTokens.Primary,
                modifier = Modifier.size(23.dp)
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        Text(
            text = stringResource(id = R.string.app_name),
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            color = AppDesignTokens.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )

        if (isExpiringSoon) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AppDesignTokens.WarningBg)
                    .clickable {
                        com.example.x_parentalcontrol.core.subscription.WhatsAppOrderHelper.openWhatsAppOrder(
                            context = context,
                            familyId = familyId,
                            parentEmail = parentEmail,
                            planName = "$planLabel RECHARGE"
                        )
                    }
                    .padding(horizontal = 9.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "⚠️ Expires in ${daysRemaining}d 💬",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = AppDesignTokens.Warning
                )
            }
        } else if (!planLabel.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            val pillTextColor = if (isPlanExpired) AppDesignTokens.Destructive else AppDesignTokens.Success
            val pillBg = if (isPlanExpired) AppDesignTokens.DestructiveBg else AppDesignTokens.SuccessBg
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(pillBg)
                    .clickable(onClick = onOpenSubscription)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = planLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = pillTextColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ChildProfileStatusCard(
    devices: List<ChildDevice>,
    selectedDevice: ChildDevice?,
    pendingPairingCount: Int = 0,
    @Suppress("UNUSED_PARAMETER") planId: String? = null,
    planLabel: String? = null,
    isPlanExpired: Boolean = false,
    isExpiringSoon: Boolean = false,
    daysRemaining: Int = 0,
    familyId: String = "",
    parentEmail: String = "",
    dailyActionsRemaining: Int? = null,
    dailyActionsQuota: Int? = null,
    onOpenSubscription: () -> Unit = {},
    onSelectDevice: (ChildDevice) -> Unit,
    onOpenPairing: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onRefresh: () -> Unit = {},
    showTopBar: Boolean = false,
    modifier: Modifier = Modifier
) {
    val activeDevice = selectedDevice ?: devices.firstOrNull()
    val isConnected = activeDevice != null

    val now = System.currentTimeMillis()
    val isRecentlySynced = activeDevice != null && (now - activeDevice.lastSyncTimestamp) < 120_000L
    val isOnline = activeDevice != null && activeDevice.isOnline && isRecentlySynced

    val lastSyncText = if (!isConnected || activeDevice == null) {
        stringResource(id = R.string.not_paired)
    } else {
        val diffMs = (now - activeDevice.lastSyncTimestamp).coerceAtLeast(0L)
        when {
            diffMs < 60_000L -> stringResource(id = R.string.just_now)
            diffMs < 3600_000L -> stringResource(id = R.string.mins_ago_fmt, diffMs / 60_000L)
            diffMs < 86400_000L -> stringResource(id = R.string.hours_ago_fmt, diffMs / 3600_000L)
            else -> stringResource(id = R.string.days_ago_fmt, diffMs / 86400_000L)
        }
    }

    val batteryLevel = activeDevice?.batteryLevel ?: 0
    val batteryIcon = when {
        batteryLevel >= 80 -> Icons.Rounded.BatteryFull
        batteryLevel >= 30 -> Icons.Rounded.BatteryStd
        else -> Icons.Rounded.BatteryChargingFull
    }

    var showCardMenu by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        if (showTopBar) {
            DashboardTopBar(
                planLabel = planLabel,
                isPlanExpired = isPlanExpired,
                isExpiringSoon = isExpiringSoon,
                daysRemaining = daysRemaining,
                familyId = familyId,
                parentEmail = parentEmail,
                onOpenSubscription = onOpenSubscription
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        val glowCyan = AppDesignTokens.CyanAccent
        val glowBlue = AppDesignTokens.Primary

        // Flat dark slate Device Status Header Card (#111827, 16dp radius, subtle glass edge border)
        SlateCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = AppDesignTokens.CardBorder
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                // Top Row: 44dp #1A2234 icon container with glowing blue smartphone + Name & status + ⋮ menu
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (!isConnected) Modifier.clickable(onClick = onOpenPairing) else Modifier
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppDesignTokens.MutedSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            glowCyan.copy(alpha = 0.34f),
                                            glowBlue.copy(alpha = 0.12f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        radius = size.minDimension * 0.56f
                                    )
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.Smartphone,
                                contentDescription = null,
                                tint = AppDesignTokens.CyanAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeDevice?.deviceName?.ifBlank { activeDevice.model }
                                    ?: stringResource(id = R.string.no_connected_device),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = AppDesignTokens.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            if (isConnected) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(if (isOnline) AppDesignTokens.Success else AppDesignTokens.TextMuted)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isOnline) {
                                            stringResource(id = R.string.online)
                                        } else {
                                            stringResource(id = R.string.offline)
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isOnline) AppDesignTokens.Success else AppDesignTokens.TextSecondary
                                    )
                                }
                            } else {
                                Text(
                                    text = stringResource(id = R.string.pair_a_child_phone),
                                    fontSize = 12.sp,
                                    color = AppDesignTokens.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    if (isConnected) {
                        Box {
                            IconButton(
                                onClick = { showCardMenu = true },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box {
                                    Icon(
                                        imageVector = Icons.Outlined.MoreVert,
                                        contentDescription = stringResource(id = R.string.settings),
                                        tint = AppDesignTokens.TextSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    if (pendingPairingCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(AppDesignTokens.Destructive)
                                        )
                                    }
                                }
                            }

                            DropdownMenu(
                                expanded = showCardMenu,
                                onDismissRequest = { showCardMenu = false },
                                containerColor = AppDesignTokens.CardSurface,
                                border = BorderStroke(1.dp, AppDesignTokens.CardBorder)
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(id = R.string.settings),
                                            color = AppDesignTokens.TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Settings,
                                            contentDescription = null,
                                            tint = AppDesignTokens.TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showCardMenu = false
                                        onOpenSettings()
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(id = R.string.refresh),
                                            color = AppDesignTokens.TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = AppDesignTokens.TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showCardMenu = false
                                        onRefresh()
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Manage Plan",
                                            color = AppDesignTokens.Primary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.WorkspacePremium,
                                            contentDescription = null,
                                            tint = AppDesignTokens.Primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        showCardMenu = false
                                        onOpenSubscription()
                                    }
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(AppDesignTokens.Primary)
                                .clickable(onClick = onOpenPairing),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = stringResource(id = R.string.pair_child_device),
                                tint = AppDesignTokens.OnPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Multi-device switcher chips when more than 1 child device is paired
                if (devices.size > 1) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        devices.forEach { dev ->
                            val selected = dev.deviceId == activeDevice?.deviceId
                            SlateFilterChip(
                                selected = selected,
                                onClick = { onSelectDevice(dev) },
                                label = dev.deviceName.ifBlank { dev.model }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Stats Row: Monochrome Battery XX% on left; Monochrome Sync time on right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = batteryIcon,
                            contentDescription = null,
                            tint = AppDesignTokens.TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${stringResource(id = R.string.battery)} ",
                            fontSize = 13.sp,
                            color = AppDesignTokens.TextSecondary
                        )
                        Text(
                            text = if (isConnected) "$batteryLevel%" else "--%",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppDesignTokens.TextPrimary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onRefresh)
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SignalCellularAlt,
                            contentDescription = stringResource(id = R.string.refresh),
                            tint = AppDesignTokens.TextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Sync ",
                            fontSize = 13.sp,
                            color = AppDesignTokens.TextSecondary
                        )
                        Text(
                            text = lastSyncText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppDesignTokens.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Slim 6dp rounded gradient progress bar + Quota row with inline Manage Plan link
                if (dailyActionsRemaining != null && dailyActionsQuota != null) {
                    val safeQuota = dailyActionsQuota.coerceAtLeast(1)
                    val progress = (dailyActionsRemaining.toFloat() / safeQuota.toFloat()).coerceIn(0f, 1f)

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(AppDesignTokens.MutedSurface)
                    ) {
                        if (progress > 0f) {
                            val fillBrush = if (dailyActionsRemaining == 0) {
                                Brush.horizontalGradient(
                                    listOf(AppDesignTokens.Warning, AppDesignTokens.Warning)
                                )
                            } else {
                                Brush.horizontalGradient(
                                    listOf(AppDesignTokens.CyanAccent, AppDesignTokens.Primary)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(fillBrush)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onOpenSubscription)
                            .padding(vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = AppDesignTokens.TextSecondary)) {
                                    append("Daily Remote Actions Remaining: ")
                                }
                                withStyle(
                                    SpanStyle(
                                        color = if (dailyActionsRemaining == 0) {
                                            AppDesignTokens.Warning
                                        } else {
                                            AppDesignTokens.TextPrimary
                                        },
                                        fontWeight = FontWeight.Bold
                                    )
                                ) {
                                    append("$dailyActionsRemaining / $dailyActionsQuota")
                                }
                                withStyle(SpanStyle(color = AppDesignTokens.TextMuted)) {
                                    append(" · ")
                                }
                                withStyle(
                                    SpanStyle(
                                        color = AppDesignTokens.Primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                ) {
                                    append("Manage Plan")
                                }
                            },
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
