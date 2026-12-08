package com.example.x_parentalcontrol.parent.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.core.model.AppReleaseConfig
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.core.model.Family
import com.example.x_parentalcontrol.core.subscription.EffectiveSubscriptionPolicy
import com.example.x_parentalcontrol.core.subscription.SubscriptionConfig
import com.example.x_parentalcontrol.core.update.AppUpdateUrlHelper
import com.example.x_parentalcontrol.ui.components.GuardianFilterChip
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
import com.example.x_parentalcontrol.ui.theme.TextMuted
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary
import com.example.x_parentalcontrol.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ParentSettingsScreen(
    parentEmail: String,
    familyId: String,
    family: Family? = null,
    policy: EffectiveSubscriptionPolicy = SubscriptionConfig.resolveEffectivePolicy(family),
    devices: List<ChildDevice>,
    selectedDevice: ChildDevice?,
    pruneIntervalMinutes: Int = 240,
    lastPruneTimestamp: Long = 0L,
    pruneStatusMessage: String? = null,
    onPruneIntervalSelected: (Int) -> Unit = {},
    onPruneNow: () -> Unit = {},
    onOpenSubscription: () -> Unit = {},
    installedVersionName: String = "1.0",
    installedVersionCode: Long = 1L,
    latestReleaseConfig: AppReleaseConfig? = null,
    onCheckOrInstallUpdate: () -> Unit = {},
    onSelectDevice: (ChildDevice) -> Unit = {},
    currentLanguageCode: String = "en",
    onChangeLanguage: (String) -> Unit = {},
    onAddDeviceClick: () -> Unit,
    onRemoveDevice: (String) -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    var deviceToRemove by remember { mutableStateOf<ChildDevice?>(null) }
    var lockedIntervalPrompt by remember { mutableStateOf<Int?>(null) }
    val activeDevice = selectedDevice ?: devices.firstOrNull()
    val allowedIntervals = policy.allowedSyncIntervalsMinutes
    val dailyRemaining = remember(family, policy) {
        SubscriptionConfig.effectiveDailyActionsRemaining(family, policy)
    }

    if (deviceToRemove != null) {
        AlertDialog(
            onDismissRequest = { deviceToRemove = null },
            containerColor = DarkCardBackground,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Remove Child Device?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Are you sure you want to remove '${deviceToRemove?.deviceName?.ifBlank { deviceToRemove?.model }}' from your account? Protection will be disabled for this device.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        deviceToRemove?.let { onRemoveDevice(it.deviceId) }
                        deviceToRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = Color.White)
                ) {
                    Text("Remove Device", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deviceToRemove = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (lockedIntervalPrompt != null) {
        val intervalLabel = SubscriptionConfig.formatIntervalLabel(lockedIntervalPrompt!!)
        AlertDialog(
            onDismissRequest = { lockedIntervalPrompt = null },
            containerColor = DarkCardBackground,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("$intervalLabel Sync Locked", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "The $intervalLabel sync/pruning interval is available on higher subscription tiers. " +
                        "Your ${policy.planName} plan supports: ${allowedIntervals.joinToString(", ") { SubscriptionConfig.formatIntervalLabel(it) }}."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        lockedIntervalPrompt = null
                        onOpenSubscription()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WarningAmber, contentColor = Color(0xFF11192C))
                ) {
                    Text("View Plans", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { lockedIntervalPrompt = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                colors = guardianTopBarColors(),
                title = { Text("Account & Devices", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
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
            // Parent Account Overview Card
            val context = androidx.compose.ui.platform.LocalContext.current
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(PrimaryAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(26.dp))
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Text(
                                text = "Parent Account Profile",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = parentEmail.ifBlank { "Parent Account" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Family ID: ${familyId.ifBlank { "DEMO_FAMILY" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Copy Family ID Button
                    Surface(
                        shape = CircleShape,
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                val clip = android.content.ClipData.newPlainText("Family ID", familyId.ifBlank { "DEMO_FAMILY" })
                                clipboard.setPrimaryClip(clip)
                                android.widget.Toast.makeText(context, "Family ID copied to clipboard!", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy Family ID",
                                tint = PrimaryAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // App Language Selection Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = PrimaryAccent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "App Language",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }

                        Text(
                            text = when (currentLanguageCode) {
                                "bn" -> "🇧🇩 বাংলা"
                                "hi" -> "🇮🇳 हिन्दी"
                                "ur" -> "🇵🇰 اردو"
                                "ar" -> "🇸🇦 العربية"
                                "es" -> "🇪🇸 Español"
                                else -> "🇬🇧 English"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryAccent
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "en" to "🇬🇧 English",
                            "bn" to "🇧🇩 বাংলা",
                            "hi" to "🇮🇳 हिन्दी",
                            "ur" to "🇵🇰 اردو",
                            "ar" to "🇸🇦 العربية",
                            "es" to "🇪🇸 Español"
                        ).forEach { (code, label) ->
                            GuardianFilterChip(
                                selected = currentLanguageCode == code,
                                onClick = { onChangeLanguage(code) },
                                label = label
                            )
                        }
                    }
                }
            }

            // Subscription & Plan Card
            val planAccent = when {
                policy.isExpired || policy.isSuspended -> DangerRed
                policy.planId == SubscriptionConfig.PLAN_VIP -> WarningAmber
                policy.planId == SubscriptionConfig.PLAN_PRO -> PrimaryAccent
                else -> SecondaryAccent
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, planAccent.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = planAccent, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "${policy.planName} Plan (৳${policy.monthlyPriceBdt}/mo)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${devices.size}/${policy.maxChildDevices} devices • $dailyRemaining/${policy.dailyRemoteActionQuota} actions left today",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        GuardianStatusPill(
                            text = policy.subscriptionStatus,
                            color = if (policy.isActive) SuccessGreen else DangerRed
                        )
                    }

                    Button(
                        onClick = onOpenSubscription,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = planAccent,
                            contentColor = if (policy.planId == SubscriptionConfig.PLAN_VIP) Color(0xFF11192C) else Color.White
                        )
                    ) {
                        Text(
                            text = if (policy.isExpired) "Renew Subscription" else "Manage Plan & Upgrades",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Child Devices & Switcher Section
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Devices, contentDescription = null, tint = SecondaryAccent, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Paired Devices (${devices.size}/${policy.maxChildDevices})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }

                        IconButton(onClick = onAddDeviceClick) {
                            Icon(Icons.Default.Add, contentDescription = "Pair New Device", tint = SecondaryAccent)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (devices.isEmpty()) {
                        Text(
                            text = "No child devices paired yet. Pair a child phone via QR code below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            for (device in devices) {
                                val isSelected = device.deviceId == activeDevice?.deviceId

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = SurfaceElevated,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) PrimaryAccent.copy(alpha = 0.55f) else CardBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(SecondaryAccent.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PhoneAndroid,
                                                    contentDescription = null,
                                                    tint = SecondaryAccent,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = device.deviceName.ifBlank { device.model },
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TextPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (isSelected) {
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        GuardianStatusPill(text = "Active", color = SuccessGreen)
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "${device.model} • ${device.batteryLevel}% battery • ${device.photoCount}/${policy.maxPhotosPerDevice} photos",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TextSecondary
                                                )
                                            }
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (!isSelected) {
                                                GuardianFilterChip(
                                                    selected = false,
                                                    onClick = { onSelectDevice(device) },
                                                    label = "Select",
                                                    accentColor = PrimaryAccent
                                                )
                                            }

                                            IconButton(onClick = { deviceToRemove = device }) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Remove Device",
                                                    tint = DangerRed
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val canAddMore = devices.size < policy.maxChildDevices && policy.isActive
                    Button(
                        onClick = if (canAddMore) onAddDeviceClick else onOpenSubscription,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (canAddMore) PrimaryAccent else WarningAmber,
                            contentColor = if (canAddMore) Color.White else Color(0xFF11192C)
                        )
                    ) {
                        Icon(
                            imageVector = if (canAddMore) Icons.Default.Add else Icons.Default.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (canAddMore) {
                                "Pair Child Device (QR Code)"
                            } else {
                                "Device Cap Reached (${devices.size}/${policy.maxChildDevices}) — Upgrade"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            // Periodic Sync & Log Auto-Pruning Settings Card (Plan-Gated)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = SecondaryAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Sync & Log Auto-Pruning",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }
                        GuardianStatusPill(
                            text = "Every ${SubscriptionConfig.formatIntervalLabel(pruneIntervalMinutes)}",
                            color = SecondaryAccent
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val retentionDesc = if (policy.historyRetentionDays > 0) {
                        "${policy.historyRetentionDays}-day history retention"
                    } else {
                        "count-capped history (${policy.maxCallLogRecords} calls, ${policy.maxSocialNotificationRecords} social, ${policy.maxBrowserHistoryRecords} web)"
                    }
                    Text(
                        text = "Applies your ${policy.planName} plan's $retentionDesc and ${policy.maxPhotosPerDevice}-photo rolling gallery limit. Intervals with 🔒 require a higher tier.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (optionMinutes in SubscriptionConfig.ALL_SUPPORTED_SYNC_INTERVALS) {
                            val isAllowed = optionMinutes in allowedIntervals
                            val label = if (isAllowed) {
                                SubscriptionConfig.formatIntervalLabel(optionMinutes)
                            } else {
                                "🔒 ${SubscriptionConfig.formatIntervalLabel(optionMinutes)}"
                            }
                            GuardianFilterChip(
                                selected = pruneIntervalMinutes == optionMinutes && isAllowed,
                                onClick = {
                                    if (isAllowed) {
                                        onPruneIntervalSelected(optionMinutes)
                                    } else {
                                        lockedIntervalPrompt = optionMinutes
                                    }
                                },
                                label = label,
                                accentColor = if (isAllowed) SecondaryAccent else TextMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val lastPrunedLabel = remember(lastPruneTimestamp) {
                        if (lastPruneTimestamp > 0L) {
                            "Last pruned: " + SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault())
                                .format(Date(lastPruneTimestamp))
                        } else {
                            "Last pruned: Not run yet"
                        }
                    }

                    Text(
                        text = lastPrunedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )

                    if (!pruneStatusMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = pruneStatusMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = SuccessGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onPruneNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SecondaryAccent.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SecondaryAccent)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CleaningServices,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Prune Old Logs Now", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }

            // App Version & In-App OTA Updates Card
            val hasNewerUpdate = remember(latestReleaseConfig, installedVersionCode) {
                AppUpdateUrlHelper.isUpdateAvailable(latestReleaseConfig, installedVersionCode)
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, if (hasNewerUpdate) PrimaryAccent.copy(alpha = 0.55f) else CardBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = null,
                                tint = if (hasNewerUpdate) PrimaryAccent else SecondaryAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "App Version & Updates",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Installed: v$installedVersionName (build $installedVersionCode)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                        GuardianStatusPill(
                            text = if (hasNewerUpdate) "v${latestReleaseConfig?.latestVersionName} NEW" else "UP TO DATE",
                            color = if (hasNewerUpdate) WarningAmber else SuccessGreen
                        )
                    }

                    Button(
                        onClick = onCheckOrInstallUpdate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasNewerUpdate) PrimaryAccent else SurfaceElevated,
                            contentColor = if (hasNewerUpdate) Color.White else TextPrimary
                        )
                    ) {
                        Text(
                            text = if (hasNewerUpdate) {
                                "Update Now to v${latestReleaseConfig?.latestVersionName}"
                            } else {
                                "Check for App Updates"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Privacy Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Privacy & Safety Policy",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "X-Parental Control requires explicit child consent disclosures. Stealth monitoring, covert location tracking, and message interception are prohibited.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Log Out of Parent Account", fontWeight = FontWeight.Bold)
            }
        }
    }
}
