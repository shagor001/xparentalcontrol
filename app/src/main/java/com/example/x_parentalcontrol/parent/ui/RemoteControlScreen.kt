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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CameraFront
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.res.stringResource
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.core.model.Family
import com.example.x_parentalcontrol.core.model.RemoteCommand
import com.example.x_parentalcontrol.core.subscription.EffectiveSubscriptionPolicy
import com.example.x_parentalcontrol.core.subscription.SubscriptionConfig
import com.example.x_parentalcontrol.core.utils.MediaDownloadHelper
import com.example.x_parentalcontrol.ui.components.GuardianEmptyState
import com.example.x_parentalcontrol.ui.components.GuardianFilterChip
import com.example.x_parentalcontrol.ui.components.GuardianScreenHeaderCard
import com.example.x_parentalcontrol.ui.components.GuardianStatusPill
import com.example.x_parentalcontrol.ui.components.guardianTextFieldColors
import com.example.x_parentalcontrol.ui.components.guardianTopBarColors
import com.example.x_parentalcontrol.ui.theme.CardBorder
import com.example.x_parentalcontrol.ui.theme.DangerRed
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.SuccessGreen
import com.example.x_parentalcontrol.ui.theme.SurfaceElevated
import com.example.x_parentalcontrol.ui.theme.TextMuted
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary
import com.example.x_parentalcontrol.ui.theme.WarningAmber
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
            containerColor = DarkBackground,
            topBar = {
                TopAppBar(
                    colors = guardianTopBarColors(),
                    title = { Text("Remote Control — ${device.deviceName.ifBlank { device.model }}", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        if (showBackIcon) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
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
                    onSendCommand = onSendCommand
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .statusBarsPadding()
                .padding(top = 14.dp)
        ) {
            RemoteControlContent(
                device = device,
                commandHistory = commandHistory,
                family = family,
                policy = policy,
                commandFeedback = commandFeedback,
                onDismissFeedback = onDismissFeedback,
                onOpenSubscription = onOpenSubscription,
                onSendCommand = onSendCommand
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
    onSendCommand: (RemoteCommand) -> Unit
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

    val dailyRemaining = remember(family, policy) {
        SubscriptionConfig.effectiveDailyActionsRemaining(family, policy)
    }
    val quotaExhausted = dailyRemaining <= 0 || !policy.isActive
    val resetMillis = remember(policy.timezoneId) {
        SubscriptionConfig.millisUntilMidnight(policy.timezoneId)
    }
    val resetHours = resetMillis / 3_600_000L
    val resetMins = (resetMillis % 3_600_000L) / 60_000L

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GuardianScreenHeaderCard(
            title = stringResource(id = R.string.remote_control_header),
            subtitle = "Target: ${device.deviceName.ifBlank { device.model }.ifBlank { "No device" }}",
            icon = Icons.Default.SettingsRemote,
            accentColor = PrimaryAccent,
            trailingBadge = "$dailyRemaining/${policy.dailyRemoteActionQuota} left"
        )

        // Daily Quota Banner
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenSubscription),
            shape = RoundedCornerShape(14.dp),
            color = if (quotaExhausted) DangerRed.copy(alpha = 0.14f) else DarkCardBackground,
            border = BorderStroke(1.dp, if (quotaExhausted) DangerRed.copy(alpha = 0.5f) else CardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (quotaExhausted) {
                            "Daily Remote Action Quota Reached (0 / ${policy.dailyRemoteActionQuota})"
                        } else {
                            "Remaining Today: $dailyRemaining / ${policy.dailyRemoteActionQuota} (${policy.planName})"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (quotaExhausted) DangerRed else TextPrimary
                    )
                    Text(
                        text = "Resets at midnight (${policy.timezoneId}) in ${resetHours}h ${resetMins}m • Failed commands don't use quota",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
                if (policy.planId != SubscriptionConfig.PLAN_VIP || policy.isExpired || quotaExhausted) {
                    Spacer(modifier = Modifier.width(8.dp))
                    GuardianStatusPill(
                        text = "Upgrade",
                        color = WarningAmber
                    )
                }
            }
        }

        if (!commandFeedback.isNullOrBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = PrimaryAccent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = commandFeedback,
                        fontSize = 12.sp,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onOpenSubscription) {
                            Text("Plans", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = WarningAmber)
                        }
                        IconButton(onClick = onDismissFeedback, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Sleek Segmented Switcher
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = DarkCardBackground,
            border = BorderStroke(1.dp, CardBorder)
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
                // Location
                ActionCard(
                    title = "Real-Time Location",
                    icon = Icons.Default.LocationOn,
                    accentColor = SecondaryAccent,
                    trailingPill = if (device.deviceId.isBlank()) null else if (device.hasLocationAccess) "GPS Ready" else "Permission Off",
                    trailingColor = if (device.hasLocationAccess) SuccessGreen else WarningAmber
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
                            containerColor = SecondaryAccent,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Get Location Now", fontWeight = FontWeight.Bold)
                    }
                }

                // Camera Controls
                RemoteSectionLabel("Instant Camera Capture (Visible Indicator)")

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactActionButton(
                        title = "Rear + Flash",
                        icon = Icons.Default.FlashOn,
                        accentColor = WarningAmber,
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
                        title = "Rear Cam",
                        icon = Icons.Default.CameraAlt,
                        accentColor = PrimaryAccent,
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
                        title = "Front Cam",
                        icon = Icons.Default.CameraFront,
                        accentColor = SecondaryAccent,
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

                // Audio & Bell Triggers
                RemoteSectionLabel("Audio & Sound Alerts")

                ActionCard(
                    title = "Ambient Audio Recording",
                    icon = Icons.Default.Mic,
                    accentColor = DangerRed,
                    trailingPill = if (policy.ambientAudioEnabled) "Max ${policy.maxAmbientAudioSeconds}s" else "PRO / VIP",
                    trailingColor = if (policy.ambientAudioEnabled) DangerRed else WarningAmber
                ) {
                    if (!policy.ambientAudioEnabled || audioOptionsSecs.isEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Ambient audio recording is available on PRO (up to 30s) and VIP (up to 120s) with visible active microphone indicator.",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                            Button(
                                onClick = onOpenSubscription,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = Color(0xFF11192C))
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Upgrade to Unlock Ambient Audio", fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
                                    GuardianFilterChip(
                                        selected = selectedAudioSecs == durationSecs,
                                        onClick = { selectedAudioSecs = durationSecs },
                                        label = "${durationSecs}s",
                                        accentColor = DangerRed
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
                                colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White)
                            ) {
                                Icon(Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Record (${selectedAudioSecs}s)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                ActionCard(title = "Vibrate & Ring Alert", icon = Icons.Default.NotificationsActive, accentColor = WarningAmber) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = ringSeconds,
                            onValueChange = { ringSeconds = it },
                            placeholder = { Text("Sec", color = TextMuted) },
                            modifier = Modifier.weight(0.75f),
                            shape = RoundedCornerShape(12.dp),
                            colors = guardianTextFieldColors(),
                            singleLine = true
                        )

                        Button(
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
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White)
                        ) {
                            Icon(Icons.Default.Vibration, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Vibrate", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                            colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = Color(0xFF11192C))
                        ) {
                            Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ring", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Messages, Remote SMS & Stealth
                RemoteSectionLabel("Notices, SMS & Visibility")

                ActionCard(title = "Send Pop-Up Notice", icon = Icons.AutoMirrored.Filled.Send, accentColor = PrimaryAccent) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = popupTitle,
                            onValueChange = { popupTitle = it },
                            placeholder = { Text("Notice Title (e.g. Parent Alert)", color = TextMuted) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = guardianTextFieldColors(),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = popupMessage,
                            onValueChange = { popupMessage = it },
                            placeholder = { Text("Write a message to display on child device...", color = TextMuted) },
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
                                    checkedColor = PrimaryAccent,
                                    uncheckedColor = TextSecondary
                                )
                            )
                            Text(
                                text = "Speak aloud with Text-to-Speech",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextPrimary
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
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent, contentColor = Color.White)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Send Pop-Up Notice", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                ActionCard(title = "Send Remote SMS", icon = Icons.AutoMirrored.Filled.Message, accentColor = Color(0xFF0EA5E9)) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = smsTargetNumber,
                            onValueChange = { smsTargetNumber = it },
                            placeholder = { Text("Recipient phone number (e.g. 017...)", color = TextMuted) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = guardianTextFieldColors(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = smsMessageBody,
                            onValueChange = { smsMessageBody = it },
                            placeholder = { Text("SMS text message...", color = TextMuted) },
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
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9), contentColor = Color.White)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Send SMS via Child Device", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                ActionCard(title = "App Icon Visibility", icon = Icons.Default.VisibilityOff, accentColor = TextSecondary) {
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
                            border = BorderStroke(1.dp, CardBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary)
                        ) {
                            Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Hide Icon", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Button(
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
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = Color.White)
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Show Icon", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        } else {
            if (commandHistory.isEmpty()) {
                GuardianEmptyState(
                    icon = Icons.Default.SettingsRemote,
                    title = "No command history",
                    subtitle = "Remote commands and execution results will appear here.",
                    accentColor = PrimaryAccent,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(commandHistory.sortedByDescending { it.timestamp }, key = { it.commandId }) { cmd ->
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
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) PrimaryAccent else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else TextSecondary
        )
    }
}

@Composable
private fun RemoteSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = TextSecondary,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
fun CompactActionButton(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(82.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }

            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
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
    accentColor: Color = PrimaryAccent,
    trailingPill: String? = null,
    trailingColor: Color = accentColor,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
                if (!trailingPill.isNullOrBlank()) {
                    GuardianStatusPill(text = trailingPill, color = trailingColor)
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
        SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault()).format(Date(command.timestamp))
    }

    val (statusColor, statusText, icon) = when (command.status.uppercase()) {
        "EXECUTED" -> Triple(SuccessGreen, "EXECUTED", Icons.Default.CheckCircle)
        "FAILED" -> Triple(DangerRed, "FAILED", Icons.Default.Error)
        else -> Triple(WarningAmber, "PENDING", Icons.Default.HourglassTop)
    }

    var selectedImageForPreview by remember { mutableStateOf<String?>(null) }
    val capturedBase64 = command.params["capturedPhotoBase64"] ?: ""
    val lat = command.params["latitude"]
    val lng = command.params["longitude"]
    val accuracy = command.params["accuracyMeters"]

    if (selectedImageForPreview != null) {
        Dialog(onDismissRequest = { selectedImageForPreview = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, CardBorder)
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
                        Text("Captured Photo", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = TextPrimary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                MediaDownloadHelper.downloadImage(
                                    context = context,
                                    base64Data = selectedImageForPreview!!,
                                    suggestedFileName = "Captured_Photo_${command.timestamp}.jpg"
                                )
                            }) {
                                Icon(Icons.Default.Download, contentDescription = "Download Photo", tint = PrimaryAccent)
                            }
                            IconButton(onClick = { selectedImageForPreview = null }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary)
                            }
                        }
                    }

                    val bitmap = remember(selectedImageForPreview) {
                        try {
                            val cleanBase64 = if (selectedImageForPreview!!.contains(",")) {
                                selectedImageForPreview!!.split(",")[1]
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
                                .clip(RoundedCornerShape(14.dp))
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
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent, contentColor = Color.White)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { selectedImageForPreview = null },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated, contentColor = TextPrimary)
                        ) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, CardBorder)
    ) {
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
                    Icon(imageVector = icon, contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    GuardianStatusPill(text = statusText, color = statusColor)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = command.action,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            if (command.resultMessage.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = command.resultMessage, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }

            if (command.quotaRefunded) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Daily quota refunded automatically because this command failed.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SuccessGreen
                )
            }

            if (command.action == "GET_LOCATION" && !lat.isNullOrBlank() && !lng.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, SecondaryAccent.copy(alpha = 0.4f))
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
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = "Accuracy: ±${accuracy ?: "?"}m • Provider: ${command.params["provider"] ?: "gps"}",
                                fontSize = 11.sp,
                                color = TextSecondary
                            )
                        }
                        OutlinedButton(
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
                            border = BorderStroke(1.dp, SecondaryAccent),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Map, contentDescription = null, tint = SecondaryAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Map", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SecondaryAccent)
                        }
                    }
                }
            }

            if (capturedBase64.isNotBlank()) {
                val bitmap = remember(capturedBase64) {
                    try {
                        val clean = if (capturedBase64.contains(",")) capturedBase64.split(",")[1] else capturedBase64
                        val bytes = Base64.decode(clean, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    } catch (_: Exception) {
                        null
                    }
                }

                if (bitmap != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedImageForPreview = capturedBase64 },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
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
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f))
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
                                    imageVector = Icons.Default.Download,
                                    contentDescription = "Download Photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.7f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("Tap for Fullscreen", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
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
                            colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White)
                        ) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (isPlayingAudio) "Playing..." else "Play Ambient Audio", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                MediaDownloadHelper.downloadAudio(
                                    context = context,
                                    base64Data = audioBase64,
                                    suggestedFileName = "Ambient_Audio_${command.timestamp}.m4a"
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SurfaceElevated, contentColor = TextPrimary),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp), tint = PrimaryAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

private fun playRemoteAudio(context: Context, base64Audio: String, onFinished: () -> Unit) {
    try {
        val clean = if (base64Audio.contains(",")) base64Audio.split(",")[1] else base64Audio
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
