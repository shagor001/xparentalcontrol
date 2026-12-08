package com.example.x_parentalcontrol.parent.ui

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CameraFront
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.i18n.SubscriptionUiFormatter
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.core.model.Family
import com.example.x_parentalcontrol.core.model.RemoteCommand
import com.example.x_parentalcontrol.core.subscription.EffectiveSubscriptionPolicy
import com.example.x_parentalcontrol.core.subscription.SubscriptionConfig
import com.example.x_parentalcontrol.core.utils.MediaDownloadHelper
import com.example.x_parentalcontrol.ui.components.GuardianEmptyState
import com.example.x_parentalcontrol.ui.components.guardianTextFieldColors
import com.example.x_parentalcontrol.ui.components.guardianTopBarColors
import com.example.x_parentalcontrol.ui.theme.AppDesignTokens
import com.example.x_parentalcontrol.ui.theme.SlateCard
import com.example.x_parentalcontrol.ui.theme.SlateFilterChip
import com.example.x_parentalcontrol.ui.theme.SlateSectionHeader
import com.example.x_parentalcontrol.ui.theme.SlateStatusBadge
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteControlScreen(
    device: ChildDevice,
    commandHistory: List<RemoteCommand>,
    family: Family? = null,
    policy: EffectiveSubscriptionPolicy = SubscriptionConfig.resolveEffectivePolicy(family),
    commandFeedback: String? = null,
    onDismissFeedback: () -> Unit = {},
    onOpenSubscription: () -> Unit = {},
    onSendCommand: (RemoteCommand) -> Unit,
    showBackIcon: Boolean = false,
    showTopBar: Boolean = true,
    onBack: () -> Unit
) {
    if (showTopBar) {
        Scaffold(
            containerColor = AppDesignTokens.PageBg,
            topBar = {
                TopAppBar(
                    colors = guardianTopBarColors(),
                    title = {
                        Text(
                            text = "${stringResource(id = R.string.remote_control_header)} — ${device.deviceName.ifBlank { device.model }}",
                            fontWeight = FontWeight.Bold,
                            color = AppDesignTokens.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        if (showBackIcon) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(id = R.string.back),
                                    tint = AppDesignTokens.TextPrimary
                                )
                            }
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppDesignTokens.PageBg)
                    .padding(padding)
            ) {
                RemoteControlContent(
                    device = device,
                    commandHistory = commandHistory,
                    family = family,
                    policy = policy,
                    commandFeedback = commandFeedback,
                    onDismissFeedback = onDismissFeedback,
                    onOpenSubscription = onOpenSubscription,
                    onSendCommand = onSendCommand,
                    showHeader = false,
                    bottomScrollPadding = 24.dp
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppDesignTokens.PageBg)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            RemoteControlContent(
                device = device,
                commandHistory = commandHistory,
                family = family,
                policy = policy,
                commandFeedback = commandFeedback,
                onDismissFeedback = onDismissFeedback,
                onOpenSubscription = onOpenSubscription,
                onSendCommand = onSendCommand,
                showHeader = true,
                bottomScrollPadding = AppDesignTokens.BottomNavScrollClearance
            )
        }
    }
}

@Composable
fun RemoteControlContent(
    device: ChildDevice,
    commandHistory: List<RemoteCommand>,
    family: Family? = null,
    policy: EffectiveSubscriptionPolicy = SubscriptionConfig.resolveEffectivePolicy(family),
    commandFeedback: String? = null,
    onDismissFeedback: () -> Unit = {},
    onOpenSubscription: () -> Unit = {},
    onSendCommand: (RemoteCommand) -> Unit,
    showHeader: Boolean = true,
    bottomScrollPadding: Dp = AppDesignTokens.BottomNavScrollClearance
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Actions, 1 = Result

    val audioOptionsSecs = remember(policy.maxAmbientAudioSeconds, policy.ambientAudioEnabled) {
        when {
            !policy.ambientAudioEnabled || policy.maxAmbientAudioSeconds <= 0 -> emptyList()
            policy.maxAmbientAudioSeconds <= 30 -> listOf(15, policy.maxAmbientAudioSeconds)
            else -> listOf(30, 60, policy.maxAmbientAudioSeconds).distinct().sorted()
        }
    }
    var selectedAudioSecs by remember(audioOptionsSecs) {
        mutableIntStateOf(audioOptionsSecs.firstOrNull() ?: 30)
    }

    var ringSeconds by remember { mutableStateOf("5") }
    var popupTitle by remember { mutableStateOf("Parent Notice") }
    var popupMessage by remember { mutableStateOf("") }
    var useVoiceNotice by remember { mutableStateOf(false) }
    var smsTargetNumber by remember { mutableStateOf("") }
    var smsMessageBody by remember { mutableStateOf("") }

    val context = LocalContext.current
    val localizedPlanName = SubscriptionUiFormatter.localizedPlanName(context, policy.planId, policy.planName)
    val dailyRemaining = remember(family, policy) {
        SubscriptionConfig.effectiveDailyActionsRemaining(family, policy)
    }
    val dailyQuota = policy.dailyRemoteActionQuota.coerceAtLeast(1)
    val quotaProgress = (dailyRemaining.toFloat() / dailyQuota.toFloat()).coerceIn(0f, 1f)
    val quotaExhausted = dailyRemaining <= 0 || !policy.isActive
    val resetMillis = remember(policy.timezoneId) {
        SubscriptionConfig.millisUntilMidnight(policy.timezoneId)
    }
    val resetHours = resetMillis / 3_600_000L
    val resetMins = (resetMillis % 3_600_000L) / 60_000L

    val targetLabel = device.deviceName.ifBlank { device.model }.ifBlank { stringResource(id = R.string.no_device) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showHeader) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.remote_control_header),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppDesignTokens.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(id = R.string.target_fmt, targetLabel),
                        fontSize = 13.sp,
                        color = AppDesignTokens.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                SlateStatusBadge(
                    text = stringResource(id = R.string.left_fmt, dailyRemaining, policy.dailyRemoteActionQuota),
                    textColor = if (quotaExhausted) AppDesignTokens.Destructive else AppDesignTokens.Primary,
                    backgroundColor = if (quotaExhausted) AppDesignTokens.DestructiveBg else AppDesignTokens.PrimaryBg
                )
            }
        }

        // Compact Daily Quota Bar Card
        SlateCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = if (quotaExhausted) AppDesignTokens.DestructiveBorder else AppDesignTokens.CardBorder,
            onClick = onOpenSubscription
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (quotaExhausted) {
                            stringResource(id = R.string.quota_reached_fmt, policy.dailyRemoteActionQuota)
                        } else {
                            stringResource(id = R.string.remaining_today_fmt, dailyRemaining, policy.dailyRemoteActionQuota, localizedPlanName)
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (quotaExhausted) AppDesignTokens.Destructive else AppDesignTokens.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (policy.planId != SubscriptionConfig.PLAN_VIP || policy.isExpired || quotaExhausted) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(id = R.string.upgrade),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = AppDesignTokens.Primary
                        )
                    }
                }

                // 6dp Progress Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(AppDesignTokens.MutedSurface)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(quotaProgress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .background(if (quotaExhausted) AppDesignTokens.Destructive else AppDesignTokens.Primary)
                    )
                }

                Text(
                    text = stringResource(id = R.string.resets_midnight_fmt, policy.timezoneId, resetHours, resetMins),
                    fontSize = 11.sp,
                    color = AppDesignTokens.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!commandFeedback.isNullOrBlank()) {
            SlateCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = AppDesignTokens.Primary.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = commandFeedback,
                        fontSize = 12.sp,
                        color = AppDesignTokens.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onOpenSubscription) {
                            Text(
                                text = stringResource(id = R.string.plans),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppDesignTokens.Primary
                            )
                        }
                        IconButton(onClick = onDismissFeedback, modifier = Modifier.size(28.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(id = R.string.close),
                                tint = AppDesignTokens.TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Dark Segmented Pill Control (#1A2234 container, #3B82F6 active)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = AppDesignTokens.MutedSurface,
            border = BorderStroke(1.dp, AppDesignTokens.CardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SegmentedTabButton(
                    title = stringResource(id = R.string.tab_actions),
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                SegmentedTabButton(
                    title = "${stringResource(id = R.string.tab_result)} (${commandHistory.size})",
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (selectedTab == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // SECTION 1: LOCATION & CAMERA
                SlateSectionHeader(title = "LOCATION & CAMERA")

                ActionCard(
                    title = stringResource(id = R.string.real_time_location),
                    icon = Icons.Rounded.LocationOn,
                    iconTint = AppDesignTokens.Primary,
                    trailingPill = if (device.deviceId.isBlank()) null else if (device.hasLocationAccess) stringResource(id = R.string.gps_ready) else stringResource(id = R.string.permission_off),
                    trailingColor = if (device.hasLocationAccess) AppDesignTokens.Success else AppDesignTokens.Warning,
                    trailingBg = if (device.hasLocationAccess) AppDesignTokens.SuccessBg else AppDesignTokens.WarningBg,
                    trailingDot = device.hasLocationAccess
                ) {
                    Button(
                        onClick = {
                            onSendCommand(
                                RemoteCommand(
                                    commandId = UUID.randomUUID().toString(),
                                    deviceId = device.deviceId,
                                    action = "GET_LOCATION"
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AppDesignTokens.Primary,
                            contentColor = AppDesignTokens.OnPrimary
                        )
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(id = R.string.get_location_now),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }

                // 3 Instant Camera Capture Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CompactActionButton(
                        title = stringResource(id = R.string.rear_flash),
                        icon = Icons.Rounded.FlashOn,
                        iconTint = AppDesignTokens.Warning,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onSendCommand(
                                RemoteCommand(
                                    commandId = UUID.randomUUID().toString(),
                                    deviceId = device.deviceId,
                                    action = "TAKE_PICTURE",
                                    params = mapOf("facing" to "REAR", "flash" to "true")
                                )
                            )
                        }
                    )

                    CompactActionButton(
                        title = stringResource(id = R.string.rear_cam),
                        icon = Icons.Rounded.PhotoCamera,
                        iconTint = AppDesignTokens.Primary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onSendCommand(
                                RemoteCommand(
                                    commandId = UUID.randomUUID().toString(),
                                    deviceId = device.deviceId,
                                    action = "TAKE_PICTURE",
                                    params = mapOf("facing" to "REAR", "flash" to "false")
                                )
                            )
                        }
                    )

                    CompactActionButton(
                        title = stringResource(id = R.string.front_cam),
                        icon = Icons.Rounded.CameraFront,
                        iconTint = AppDesignTokens.TextPrimary,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onSendCommand(
                                RemoteCommand(
                                    commandId = UUID.randomUUID().toString(),
                                    deviceId = device.deviceId,
                                    action = "TAKE_PICTURE",
                                    params = mapOf("facing" to "FRONT", "flash" to "false")
                                )
                            )
                        }
                    )
                }

                // SECTION 2: AUDIO & ALERTS
                SlateSectionHeader(title = "AUDIO & ALERTS")

                ActionCard(
                    title = stringResource(id = R.string.ambient_audio_title),
                    icon = Icons.Rounded.Mic,
                    iconTint = if (policy.ambientAudioEnabled) AppDesignTokens.Primary else AppDesignTokens.Warning,
                    trailingPill = if (policy.ambientAudioEnabled) stringResource(id = R.string.max_secs_fmt, policy.maxAmbientAudioSeconds) else "PRO",
                    trailingColor = if (policy.ambientAudioEnabled) AppDesignTokens.Primary else AppDesignTokens.Warning,
                    trailingBg = if (policy.ambientAudioEnabled) AppDesignTokens.PrimaryBg else AppDesignTokens.WarningBg
                ) {
                    if (!policy.ambientAudioEnabled || audioOptionsSecs.isEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(id = R.string.ambient_audio_locked_desc),
                                fontSize = 12.sp,
                                color = AppDesignTokens.TextSecondary,
                                lineHeight = 18.sp
                            )
                            Surface(
                                onClick = onOpenSubscription,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = AppDesignTokens.WarningBg,
                                border = BorderStroke(1.dp, AppDesignTokens.Warning.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = AppDesignTokens.Warning,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(id = R.string.upgrade_unlock_audio),
                                        color = AppDesignTokens.Warning,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                audioOptionsSecs.forEach { durationSecs ->
                                    SlateFilterChip(
                                        selected = selectedAudioSecs == durationSecs,
                                        onClick = { selectedAudioSecs = durationSecs },
                                        label = "${durationSecs}s"
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    onSendCommand(
                                        RemoteCommand(
                                            commandId = UUID.randomUUID().toString(),
                                            deviceId = device.deviceId,
                                            action = "RECORD_AUDIO",
                                            params = mapOf("seconds" to selectedAudioSecs.toString())
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AppDesignTokens.Primary,
                                    contentColor = AppDesignTokens.OnPrimary
                                )
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(id = R.string.record_secs_fmt, selectedAudioSecs),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                ActionCard(
                    title = stringResource(id = R.string.vibrate_ring_title),
                    icon = Icons.Rounded.NotificationsActive,
                    iconTint = AppDesignTokens.TextPrimary
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = ringSeconds,
                            onValueChange = { ringSeconds = it },
                            placeholder = {
                                Text(
                                    text = stringResource(id = R.string.sec_hint),
                                    color = AppDesignTokens.TextMuted,
                                    fontSize = 13.sp
                                )
                            },
                            modifier = Modifier.weight(0.75f),
                            shape = RoundedCornerShape(12.dp),
                            colors = guardianTextFieldColors(),
                            singleLine = true
                        )

                        OutlinedButton(
                            onClick = {
                                onSendCommand(
                                    RemoteCommand(
                                        commandId = UUID.randomUUID().toString(),
                                        deviceId = device.deviceId,
                                        action = "VIBRATE",
                                        params = mapOf("seconds" to ringSeconds)
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AppDesignTokens.CardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = AppDesignTokens.MutedSurface,
                                contentColor = AppDesignTokens.TextPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.Vibration, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(id = R.string.vibrate_btn),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = {
                                onSendCommand(
                                    RemoteCommand(
                                        commandId = UUID.randomUUID().toString(),
                                        deviceId = device.deviceId,
                                        action = "RING_PHONE",
                                        params = mapOf("seconds" to ringSeconds)
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppDesignTokens.Primary,
                                contentColor = AppDesignTokens.OnPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(id = R.string.ring_btn),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // SECTION 3: MESSAGES & NOTICES
                SlateSectionHeader(title = "MESSAGES & NOTICES")

                ActionCard(
                    title = stringResource(id = R.string.send_popup_notice),
                    icon = Icons.AutoMirrored.Rounded.Send,
                    iconTint = AppDesignTokens.Primary
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = popupTitle,
                            onValueChange = { popupTitle = it },
                            placeholder = {
                                Text(
                                    text = stringResource(id = R.string.popup_title_hint),
                                    color = AppDesignTokens.TextMuted
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = guardianTextFieldColors(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = popupMessage,
                            onValueChange = { popupMessage = it },
                            placeholder = {
                                Text(
                                    text = stringResource(id = R.string.popup_message_hint),
                                    color = AppDesignTokens.TextMuted
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = guardianTextFieldColors()
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { useVoiceNotice = !useVoiceNotice }
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = useVoiceNotice,
                                onCheckedChange = { useVoiceNotice = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = AppDesignTokens.Primary,
                                    uncheckedColor = AppDesignTokens.TextMuted,
                                    checkmarkColor = AppDesignTokens.OnPrimary
                                )
                            )
                            Text(
                                text = stringResource(id = R.string.speak_aloud_tts),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = AppDesignTokens.TextPrimary
                            )
                        }

                        Button(
                            onClick = {
                                if (popupMessage.isNotBlank()) {
                                    onSendCommand(
                                        RemoteCommand(
                                            commandId = UUID.randomUUID().toString(),
                                            deviceId = device.deviceId,
                                            action = "SHOW_POPUP",
                                            params = mapOf("title" to popupTitle, "message" to popupMessage, "voice" to "$useVoiceNotice")
                                        )
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppDesignTokens.Primary,
                                contentColor = AppDesignTokens.OnPrimary
                            )
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(id = R.string.send_popup_notice), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                ActionCard(
                    title = stringResource(id = R.string.send_remote_sms),
                    icon = Icons.Rounded.Sms,
                    iconTint = AppDesignTokens.TextPrimary
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = smsTargetNumber,
                            onValueChange = { smsTargetNumber = it },
                            placeholder = {
                                Text(
                                    text = stringResource(id = R.string.recipient_phone_hint),
                                    color = AppDesignTokens.TextMuted
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = guardianTextFieldColors(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = smsMessageBody,
                            onValueChange = { smsMessageBody = it },
                            placeholder = {
                                Text(
                                    text = stringResource(id = R.string.sms_message_hint),
                                    color = AppDesignTokens.TextMuted
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = guardianTextFieldColors()
                        )
                        Button(
                            onClick = {
                                if (smsTargetNumber.isNotBlank() && smsMessageBody.isNotBlank()) {
                                    onSendCommand(
                                        RemoteCommand(
                                            commandId = UUID.randomUUID().toString(),
                                            deviceId = device.deviceId,
                                            action = "SEND_SMS",
                                            params = mapOf(
                                                "number" to smsTargetNumber.trim(),
                                                "message" to smsMessageBody.trim()
                                            )
                                        )
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppDesignTokens.Primary,
                                contentColor = AppDesignTokens.OnPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(id = R.string.send_sms_child), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // SECTION 4: DEVICE VISIBILITY
                SlateSectionHeader(title = "DEVICE VISIBILITY")

                ActionCard(
                    title = stringResource(id = R.string.app_icon_visibility),
                    icon = Icons.Rounded.VisibilityOff,
                    iconTint = AppDesignTokens.TextSecondary
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSendCommand(
                                    RemoteCommand(
                                        commandId = UUID.randomUUID().toString(),
                                        deviceId = device.deviceId,
                                        action = "HIDE_ICON"
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AppDesignTokens.CardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = AppDesignTokens.MutedSurface,
                                contentColor = AppDesignTokens.TextPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(id = R.string.hide_icon), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Surface(
                            onClick = {
                                onSendCommand(
                                    RemoteCommand(
                                        commandId = UUID.randomUUID().toString(),
                                        deviceId = device.deviceId,
                                        action = "SHOW_ICON"
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = AppDesignTokens.SuccessBg,
                            border = BorderStroke(1.dp, AppDesignTokens.Success.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    tint = AppDesignTokens.Success,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(id = R.string.show_icon),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = AppDesignTokens.Success
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(bottomScrollPadding))
            }
        } else {
            if (commandHistory.isEmpty()) {
                GuardianEmptyState(
                    icon = Icons.Rounded.CellTower,
                    title = "No command history",
                    subtitle = "Remote commands and execution results will appear here.",
                    accentColor = AppDesignTokens.Primary,
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = bottomScrollPadding)
                )
            } else {
                val sortedHistory = remember(commandHistory) {
                    commandHistory.sortedByDescending { it.timestamp }
                }
                val resultsListState = rememberLazyListState()
                val latestCmd = sortedHistory.firstOrNull()

                LaunchedEffect(
                    latestCmd?.commandId,
                    latestCmd?.status,
                    latestCmd?.resultMessage,
                    latestCmd?.timestamp,
                    sortedHistory.size
                ) {
                    if (sortedHistory.isNotEmpty()) {
                        resultsListState.animateScrollToItem(0)
                    }
                }

                LazyColumn(
                    state = resultsListState,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = bottomScrollPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(sortedHistory, key = { it.commandId }) { cmd ->
                        CommandResultCard(command = cmd)
                    }
                }
            }
        }
    }
}

@Composable
private fun SegmentedTabButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(9.dp),
        color = if (selected) AppDesignTokens.Primary else Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) AppDesignTokens.OnPrimary else AppDesignTokens.TextSecondary
            )
        }
    }
}

@Composable
fun CompactActionButton(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    SlateCard(
        modifier = modifier.height(92.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AppDesignTokens.MutedSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = AppDesignTokens.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ActionCard(
    title: String,
    icon: ImageVector? = null,
    iconTint: Color = AppDesignTokens.Primary,
    trailingPill: String? = null,
    trailingColor: Color = AppDesignTokens.Primary,
    trailingBg: Color = AppDesignTokens.PrimaryBg,
    trailingDot: Boolean = false,
    content: @Composable () -> Unit
) {
    SlateCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (icon != null) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AppDesignTokens.MutedSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                    Text(
                        text = title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppDesignTokens.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!trailingPill.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    SlateStatusBadge(
                        text = trailingPill,
                        textColor = trailingColor,
                        backgroundColor = trailingBg,
                        leadingDot = trailingDot
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
fun CommandResultCard(command: RemoteCommand) {
    val context = LocalContext.current
    val dateStr = remember(command.timestamp) {
        SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(command.timestamp))
    }

    val (statusColor, statusBg, statusText, icon) = when (command.status.uppercase()) {
        "EXECUTED" -> CommandStatusStyle(AppDesignTokens.Success, AppDesignTokens.SuccessBg, "Executed", Icons.Rounded.CheckCircle)
        "FAILED" -> CommandStatusStyle(AppDesignTokens.Destructive, AppDesignTokens.DestructiveBg, "Failed", Icons.Rounded.Error)
        else -> CommandStatusStyle(AppDesignTokens.Warning, AppDesignTokens.WarningBg, "Pending", Icons.Rounded.HourglassTop)
    }

    val actionLabel = remember(command.action) {
        command.action
            .replace('_', ' ')
            .lowercase()
            .split(' ')
            .filter { it.isNotBlank() }
            .joinToString(" ") { it.replaceFirstChar { c -> c.titlecase(Locale.getDefault()) } }
    }

    var selectedImageForPreview by remember { mutableStateOf<String?>(null) }
    val capturedBase64 = command.params["capturedPhotoBase64"] ?: ""
    val lat = command.params["latitude"]
    val lng = command.params["longitude"]
    val accuracy = command.params["accuracyMeters"]

    if (selectedImageForPreview != null) {
        Dialog(onDismissRequest = { selectedImageForPreview = null }) {
            SlateCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                cornerRadius = 20.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Captured Photo",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = AppDesignTokens.TextPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                MediaDownloadHelper.downloadImage(
                                    context = context,
                                    base64Data = selectedImageForPreview!!,
                                    suggestedFileName = "Captured_Photo_${command.timestamp}.jpg"
                                )
                            }) {
                                Icon(Icons.Rounded.Download, contentDescription = "Download Photo", tint = AppDesignTokens.Primary)
                            }
                            IconButton(onClick = { selectedImageForPreview = null }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = AppDesignTokens.TextSecondary)
                            }
                        }
                    }

                    val bitmap = remember(selectedImageForPreview) {
                        try {
                            val cleanBase64 = if (selectedImageForPreview!!.contains(",")) {
                                selectedImageForPreview!!.substringAfter(",")
                            } else {
                                selectedImageForPreview!!
                            }
                            val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        } catch (_: Exception) {
                            null
                        }
                    }

                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Captured Photo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(320.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AppDesignTokens.PageBg)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                MediaDownloadHelper.downloadImage(
                                    context = context,
                                    base64Data = selectedImageForPreview!!,
                                    suggestedFileName = "Captured_Photo_${command.timestamp}.jpg"
                                )
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppDesignTokens.Primary,
                                contentColor = AppDesignTokens.OnPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download", fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = { selectedImageForPreview = null },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AppDesignTokens.CardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = AppDesignTokens.MutedSurface,
                                contentColor = AppDesignTokens.TextPrimary
                            )
                        ) {
                            Text("Close", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    SlateCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(imageVector = icon, contentDescription = null, tint = statusColor, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    SlateStatusBadge(
                        text = statusText,
                        textColor = statusColor,
                        backgroundColor = statusBg
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = actionLabel,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppDesignTokens.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = dateStr,
                    fontSize = 11.sp,
                    color = AppDesignTokens.TextMuted
                )
            }

            if (command.resultMessage.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = command.resultMessage,
                    fontSize = 12.sp,
                    color = AppDesignTokens.TextSecondary,
                    lineHeight = 17.sp
                )
            }

            if (command.quotaRefunded) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Daily quota refunded automatically because this command failed.",
                    fontSize = 11.sp,
                    color = AppDesignTokens.Success
                )
            }

            if (command.action == "GET_LOCATION" && !lat.isNullOrBlank() && !lng.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AppDesignTokens.MutedSurface,
                    border = BorderStroke(1.dp, AppDesignTokens.CardBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Coordinates: $lat, $lng",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = AppDesignTokens.TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Accuracy: ±${accuracy ?: "?"}m • Provider: ${command.params["provider"] ?: "gps"}",
                                fontSize = 11.sp,
                                color = AppDesignTokens.TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            onClick = {
                                try {
                                    val geoUri = Uri.parse("geo:$lat,$lng?q=$lat,$lng(Child+Device)")
                                    val intent = Intent(Intent.ACTION_VIEW, geoUri)
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Log.w("RemoteLocation", "Could not open maps: ${e.message}")
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = AppDesignTokens.PrimaryBg,
                            border = BorderStroke(1.dp, AppDesignTokens.Primary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Map, contentDescription = null, tint = AppDesignTokens.Primary, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Map", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = AppDesignTokens.Primary)
                            }
                        }
                    }
                }
            }

            if (capturedBase64.isNotBlank()) {
                val bitmap = remember(capturedBase64) {
                    try {
                        val clean = if (capturedBase64.contains(",")) capturedBase64.substringAfter(",") else capturedBase64
                        val bytes = Base64.decode(clean, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    } catch (_: Exception) {
                        null
                    }
                }

                if (bitmap != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, AppDesignTokens.CardBorder, RoundedCornerShape(12.dp))
                            .clickable { selectedImageForPreview = capturedBase64 }
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Captured Photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(0x99090E1A))
                                .border(1.dp, Color(0x33F8FAFC), CircleShape)
                                .clickable {
                                    MediaDownloadHelper.downloadImage(
                                        context = context,
                                        base64Data = capturedBase64,
                                        suggestedFileName = "Captured_Photo_${command.timestamp}.jpg"
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Download Photo",
                                tint = AppDesignTokens.TextPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xB3090E1A))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("Tap for Fullscreen", fontSize = 10.sp, color = AppDesignTokens.TextPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            if (command.action == "RECORD_AUDIO") {
                val audioBase64 = command.params["capturedAudioBase64"]
                    ?: command.params["recordedAudioBase64"]
                    ?: ""
                if (audioBase64.isNotBlank()) {
                    var isPlayingAudio by remember { mutableStateOf(false) }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                isPlayingAudio = true
                                playRemoteAudio(context, audioBase64) {
                                    isPlayingAudio = false
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AppDesignTokens.Primary,
                                contentColor = AppDesignTokens.OnPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isPlayingAudio) "Playing..." else "Play Ambient Audio", fontWeight = FontWeight.SemiBold)
                        }

                        OutlinedButton(
                            onClick = {
                                MediaDownloadHelper.downloadAudio(
                                    context = context,
                                    base64Data = audioBase64,
                                    suggestedFileName = "Ambient_Audio_${command.timestamp}.m4a"
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AppDesignTokens.CardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = AppDesignTokens.MutedSurface,
                                contentColor = AppDesignTokens.TextPrimary
                            )
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(17.dp), tint = AppDesignTokens.Primary)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

private data class CommandStatusStyle(
    val color: Color,
    val bg: Color,
    val label: String,
    val icon: ImageVector
)

private fun playRemoteAudio(context: Context, base64Audio: String, onFinished: () -> Unit) {
    try {
        val clean = if (base64Audio.contains(",")) base64Audio.substringAfter(",") else base64Audio
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        val tempFile = File.createTempFile("play_remote_audio", ".m4a", context.cacheDir)
        tempFile.writeBytes(bytes)

        val mediaPlayer = MediaPlayer().apply {
            setDataSource(tempFile.absolutePath)
            prepare()
            start()
        }
        mediaPlayer.setOnCompletionListener {
            try { tempFile.delete() } catch (_: Exception) {}
            mediaPlayer.release()
            onFinished()
        }
    } catch (e: Exception) {
        Log.e("RemoteAudioPlay", "Play audio error: ${e.message}")
        onFinished()
    }
}
