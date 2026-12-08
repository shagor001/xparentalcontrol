package com.example.x_parentalcontrol.parent.ui

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Language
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
import androidx.compose.ui.res.stringResource
import com.example.x_parentalcontrol.R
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
    currentLanguageCode: String = "en",
    onChangeLanguage: (String) -> Unit = {},
    onCheckOrInstallUpdate: () -> Unit = {},
    onSelectDevice: (ChildDevice) -> Unit = {},
    onAddDeviceClick: () -> Unit,
    onRemoveDevice: (String) -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    var deviceToRemove by remember { mutableStateOf<ChildDevice?>(null) }
    var lockedIntervalPrompt by remember { mutableStateOf<Int?>(null) }

    val activeDevice = selectedDevice ?: devices.firstOrNull()
    val dailyRemaining = SubscriptionConfig.effectiveDailyActionsRemaining(family, policy)
    val allowedIntervals = policy.allowedSyncIntervalsMinutes

    val isUpdateAvailable = remember(latestReleaseConfig, installedVersionCode) {
        AppUpdateUrlHelper.isUpdateAvailable(latestReleaseConfig, installedVersionCode)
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
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent, contentColor = Color.White)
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
                title = { Text(stringResource(id = R.string.account_and_settings), fontWeight = FontWeight.Bold) },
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
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            // GROUP 1: Parent Profile & Subscription Overview (Unified Top Card)
            val context = androidx.compose.ui.platform.LocalContext.current
            val planAccent = when {
                policy.isExpired || policy.isSuspended -> DangerRed
                policy.planId == SubscriptionConfig.PLAN_VIP -> WarningAmber
                policy.planId == SubscriptionConfig.PLAN_PRO -> PrimaryAccent
                else -> SecondaryAccent
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(PrimaryAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(24.dp))
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = parentEmail.ifBlank { stringResource(id = R.string.parent_account_profile) },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(id = R.string.family_id_fmt, familyId.ifBlank { "DEMO_FAMILY" }),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = SurfaceElevated,
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            val familyIdCopiedStr = stringResource(id = R.string.family_id_copied)
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    val clip = android.content.ClipData.newPlainText("Family ID", familyId.ifBlank { "DEMO_FAMILY" })
                                    clipboard.setPrimaryClip(clip)
                                    android.widget.Toast.makeText(context, familyIdCopiedStr, android.widget.Toast.LENGTH_SHORT).show()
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

                    // Subscription Summary Banner
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, planAccent.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "${policy.planName} Plan (৳${policy.monthlyPriceBdt}/mo)",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${devices.size}/${policy.maxChildDevices} devices • $dailyRemaining/${policy.dailyRemoteActionQuota} actions left today",
                                    fontSize = 11.sp,
                                    color = TextSecondary
                                )
                            }

                            GuardianStatusPill(
                                text = policy.subscriptionStatus,
                                color = if (policy.isActive) SuccessGreen else DangerRed
                            )
                        }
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
                            text = if (policy.isExpired) stringResource(id = R.string.renew_subscription) else stringResource(id = R.string.manage_plan_upgrades),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // GROUP 2: Paired Child Devices Center
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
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
                                text = stringResource(id = R.string.paired_devices_fmt, devices.size, policy.maxChildDevices),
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
                            text = stringResource(id = R.string.no_child_devices),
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
                                                    text = "${device.model} • ${device.batteryLevel}% battery",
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
                                stringResource(id = R.string.pair_child_device_qr)
                            } else {
                                stringResource(id = R.string.device_cap_reached, devices.size, policy.maxChildDevices)
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            // GROUP 3: App Language & Sync Preferences (Grouped System Preferences Card)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Part A: App Language
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = PrimaryAccent)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(id = R.string.app_language),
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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "en" to stringResource(id = R.string.english),
                            "bn" to stringResource(id = R.string.bangla),
                            "hi" to stringResource(id = R.string.hindi),
                            "ur" to stringResource(id = R.string.urdu),
                            "ar" to stringResource(id = R.string.arabic),
                            "es" to stringResource(id = R.string.spanish)
                        ).forEach { (code, label) ->
                            GuardianFilterChip(
                                selected = currentLanguageCode == code,
                                onClick = { onChangeLanguage(code) },
                                label = label
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Part B: Log Auto-Pruning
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
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(id = R.string.log_auto_pruning),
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

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(5, 15, 30, 60, 120, 240, 480, 720).forEach { minutes ->
                            val isAllowed = allowedIntervals.contains(minutes)
                            val isSelected = pruneIntervalMinutes == minutes
                            GuardianFilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (isAllowed) {
                                        onPruneIntervalSelected(minutes)
                                    } else {
                                        lockedIntervalPrompt = minutes
                                    }
                                },
                                label = if (isAllowed) {
                                    SubscriptionConfig.formatIntervalLabel(minutes)
                                } else {
                                    "🔒 ${SubscriptionConfig.formatIntervalLabel(minutes)}"
                                },
                                accentColor = SecondaryAccent
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onPruneNow,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SecondaryAccent.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.CleaningServices,
                            contentDescription = null,
                            tint = SecondaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(id = R.string.prune_old_logs_now), color = TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    if (!pruneStatusMessage.isNullOrBlank()) {
                        Text(
                            text = pruneStatusMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = SuccessGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // GROUP 4: App Updates & Privacy Disclosures Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(id = R.string.app_updates_and_privacy),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                        }

                        GuardianStatusPill(
                            text = if (isUpdateAvailable) stringResource(id = R.string.update_available) else "v$installedVersionName ($installedVersionCode)",
                            color = if (isUpdateAvailable) WarningAmber else SuccessGreen
                        )
                    }

                    OutlinedButton(
                        onClick = onCheckOrInstallUpdate,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (isUpdateAvailable) WarningAmber else PrimaryAccent.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = null,
                            tint = if (isUpdateAvailable) WarningAmber else PrimaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isUpdateAvailable) stringResource(id = R.string.install_latest_update) else stringResource(id = R.string.check_for_updates),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Explicit parent disclosures required. Covert monitoring prohibited.",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            // Logout Button
            OutlinedButton(
                onClick = onLogout,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = DangerRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(id = R.string.log_out_parent_account), fontWeight = FontWeight.Bold, color = DangerRed)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
