package com.example.x_parentalcontrol.parent.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.core.model.Family
import com.example.x_parentalcontrol.core.model.SubscriptionPlanConfig
import com.example.x_parentalcontrol.core.subscription.EffectiveSubscriptionPolicy
import com.example.x_parentalcontrol.core.subscription.SubscriptionConfig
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    family: Family?,
    policy: EffectiveSubscriptionPolicy,
    remotePlans: Map<String, SubscriptionPlanConfig>,
    devices: List<ChildDevice>,
    selectedDevice: ChildDevice?,
    onBack: () -> Unit
) {
    var selectedUpgradePlan by remember { mutableStateOf<SubscriptionPlanConfig?>(null) }

    val dailyUsed = remember(family, policy) {
        SubscriptionConfig.effectiveDailyActionsUsed(family)
    }
    val dailyRemaining = remember(family, policy) {
        SubscriptionConfig.effectiveDailyActionsRemaining(family, policy)
    }
    val resetMillis = remember(policy.timezoneId) {
        SubscriptionConfig.millisUntilMidnight(policy.timezoneId)
    }
    val resetHours = resetMillis / 3_600_000L
    val resetMins = (resetMillis % 3_600_000L) / 60_000L

    val activeDevice = selectedDevice ?: devices.firstOrNull()
    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }

    if (selectedUpgradePlan != null) {
        val target = selectedUpgradePlan!!
        AlertDialog(
            onDismissRequest = { selectedUpgradePlan = null },
            containerColor = DarkCardBackground,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = "Activate ${target.planName} Plan (৳${target.monthlyPriceBdt}/mo)",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Subscription upgrades and renewals are managed centrally by the System Owner to verify billing without Play Store fees.",
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Share these details with Support / Admin:", fontSize = 11.sp, color = TextMuted)
                            Text("Family ID: ${family?.familyId?.ifBlank { "N/A" } ?: "N/A"}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Text("Account Email: ${family?.ownerParentEmail?.ifBlank { "N/A" } ?: "N/A"}", fontSize = 12.sp, color = TextSecondary)
                            Text("Requested Tier: ${target.planId} (৳${target.monthlyPriceBdt}/month)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SecondaryAccent)
                        }
                    }
                    Text(
                        text = "Once approved in the X-Admin portal, your new limits apply immediately without reinstalling the app.",
                        fontSize = 12.sp,
                        color = SuccessGreen
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedUpgradePlan = null },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent, contentColor = Color.White)
                ) {
                    Text("Got It", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedUpgradePlan = null }) {
                    Text("Close", color = TextSecondary)
                }
            }
        )
    }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                colors = guardianTopBarColors(),
                title = { Text("Subscription & Plans", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            // 1. Current Active Plan Summary Card
            val tierAccent = when {
                policy.isExpired || policy.isSuspended -> DangerRed
                policy.planId == SubscriptionConfig.PLAN_VIP -> WarningAmber
                policy.planId == SubscriptionConfig.PLAN_PRO -> PrimaryAccent
                else -> SecondaryAccent
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, tierAccent.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(tierAccent.copy(alpha = 0.14f), Color.Transparent)
                            )
                        )
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(tierAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WorkspacePremium,
                                    contentDescription = null,
                                    tint = tierAccent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "${policy.planName} Plan",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (policy.monthlyPriceBdt == 0) "৳0 / month" else "৳${policy.monthlyPriceBdt} / month",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tierAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        GuardianStatusPill(
                            text = policy.subscriptionStatus,
                            color = if (policy.isActive) SuccessGreen else DangerRed
                        )
                    }

                    if (policy.isExpired) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DangerRed.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Your ${policy.basePlanId} subscription has expired. Active limits have reverted to FREE until renewed.",
                                    fontSize = 12.sp,
                                    color = DangerRed,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else if (policy.isSuspended) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DangerRed.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "This family subscription is currently suspended by the administrator.",
                                    fontSize = 12.sp,
                                    color = DangerRed,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val expiryText = when {
                            policy.subscriptionExpiresAt > 0L ->
                                "Expires: ${dateFormatter.format(Date(policy.subscriptionExpiresAt))}"
                            policy.planId == SubscriptionConfig.PLAN_FREE ->
                                "Validity: Perpetual Free Tier"
                            else ->
                                "Validity: Active (No Expiry)"
                        }
                        Text(text = expiryText, fontSize = 12.sp, color = TextSecondary)
                        if (policy.hasCustomOverrides) {
                            GuardianStatusPill(text = "Custom Limits", color = PrimaryAccent)
                        }
                    }
                }
            }

            // 2. Direct WhatsApp Order & Upgrade Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF075E54).copy(alpha = 0.25f)),
                border = BorderStroke(1.dp, Color(0xFF25D366).copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "💬 Order & Upgrade via WhatsApp",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF25D366)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Contact System Owner sales directly on WhatsApp to purchase or upgrade your plan instantly.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    val context = androidx.compose.ui.platform.LocalContext.current
                    val familyId = family?.familyId ?: "DEMO_FAMILY"
                    val parentEmail = family?.ownerParentEmail ?: ""

                    Button(
                        onClick = {
                            com.example.x_parentalcontrol.core.subscription.WhatsAppOrderHelper.openWhatsAppOrder(
                                context = context,
                                familyId = familyId,
                                parentEmail = parentEmail,
                                planName = "PRO PLAN"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                    ) {
                        Text("Chat & Order on WhatsApp 💬", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            // 2. Live Quota & Usage Meters Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Live Quota & Usage",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    QuotaMeterRow(
                        label = "Child Devices",
                        used = devices.size,
                        max = policy.maxChildDevices,
                        tint = SecondaryAccent
                    )

                    QuotaMeterRow(
                        label = "Daily Remote Actions (Resets in ${resetHours}h ${resetMins}m)",
                        used = dailyUsed,
                        max = policy.dailyRemoteActionQuota,
                        tint = if (dailyRemaining == 0) DangerRed else PrimaryAccent
                    )

                    if (activeDevice != null) {
                        QuotaMeterRow(
                            label = "Photo Gallery (${activeDevice.deviceName.ifBlank { activeDevice.model }})",
                            used = activeDevice.photoCount.coerceAtMost(policy.maxPhotosPerDevice),
                            max = policy.maxPhotosPerDevice,
                            tint = WarningAmber
                        )
                    }

                    HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))

                    Text(
                        text = "Call logs: ${if (policy.maxCallLogRecords > 0) "Latest ${policy.maxCallLogRecords}" else "${policy.historyRetentionDays}-day retention"} • " +
                            "Social: ${if (policy.maxSocialNotificationRecords > 0) "Latest ${policy.maxSocialNotificationRecords}" else "${policy.historyRetentionDays}-day retention"} • " +
                            "Web: ${if (policy.maxBrowserHistoryRecords > 0) "Latest ${policy.maxBrowserHistoryRecords}" else "${policy.historyRetentionDays}-day retention"}",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        lineHeight = 17.sp
                    )
                    Text(
                        text = "Allowed Sync Intervals: ${policy.allowedSyncIntervalsMinutes.joinToString(", ") { SubscriptionConfig.formatIntervalLabel(it) }}",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }

            // 3. Available Packages (FREE, PRO, VIP)
            Text(
                text = "Available Packages",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            SubscriptionConfig.ALL_PLAN_IDS.forEach { planId ->
                val plan = remotePlans[planId] ?: SubscriptionConfig.getDefaultPlan(planId)
                val isCurrentEffective = policy.planId == plan.planId && !policy.isExpired
                val isExpiredBase = policy.isExpired && policy.basePlanId == plan.planId

                PlanComparisonCard(
                    plan = plan,
                    isCurrentPlan = isCurrentEffective,
                    isExpiredPlan = isExpiredBase,
                    onSelectAction = { selectedUpgradePlan = plan }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun QuotaMeterRow(
    label: String,
    used: Int,
    max: Int,
    tint: Color
) {
    val safeMax = max.coerceAtLeast(1)
    val ratio = (used.toFloat() / safeMax.toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, fontSize = 12.sp, color = TextSecondary, modifier = Modifier.weight(1f))
            Text(
                text = "$used / $max",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = tint
            )
        }
        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = tint,
            trackColor = SurfaceElevated,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun PlanComparisonCard(
    plan: SubscriptionPlanConfig,
    isCurrentPlan: Boolean,
    isExpiredPlan: Boolean,
    onSelectAction: () -> Unit
) {
    val accent = when (plan.planId) {
        SubscriptionConfig.PLAN_VIP -> WarningAmber
        SubscriptionConfig.PLAN_PRO -> PrimaryAccent
        else -> SecondaryAccent
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(
            width = if (isCurrentPlan) 1.5.dp else 1.dp,
            color = if (isCurrentPlan) accent else CardBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (plan.planId == SubscriptionConfig.PLAN_VIP) Icons.Default.Star else Icons.Default.WorkspacePremium,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "${plan.planName.uppercase()} — ৳${plan.monthlyPriceBdt}/month",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )
                        Text(
                            text = "Up to ${plan.maxChildDevices} child ${if (plan.maxChildDevices == 1) "device" else "devices"}",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                when {
                    isCurrentPlan -> GuardianStatusPill(text = "CURRENT", color = SuccessGreen)
                    isExpiredPlan -> GuardianStatusPill(text = "EXPIRED", color = DangerRed)
                    plan.planId == SubscriptionConfig.PLAN_VIP -> GuardianStatusPill(text = "BEST VALUE", color = WarningAmber)
                }
            }

            HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))

            PlanFeatureLine(
                included = true,
                text = "Call logs: ${if (plan.maxCallLogRecords > 0) "Latest ${plan.maxCallLogRecords} records" else "${plan.historyRetentionDays} days retention"}"
            )
            PlanFeatureLine(
                included = true,
                text = "Social notifications: ${if (plan.maxSocialNotificationRecords > 0) "Latest ${plan.maxSocialNotificationRecords} records" else "${plan.historyRetentionDays} days retention"}"
            )
            PlanFeatureLine(
                included = true,
                text = "Browser history: ${if (plan.maxBrowserHistoryRecords > 0) "Latest ${plan.maxBrowserHistoryRecords} records" else "${plan.historyRetentionDays} days retention"}"
            )
            PlanFeatureLine(
                included = true,
                text = "Rolling photo gallery: ${plan.maxPhotosPerDevice} photos/device (auto-overwrites oldest)"
            )
            PlanFeatureLine(
                included = true,
                text = "Daily remote actions: ${plan.dailyRemoteActionQuota}/day (Ring, Vibrate, Popup, SMS, Location, Camera)"
            )
            PlanFeatureLine(
                included = plan.ambientAudioEnabled,
                text = if (plan.ambientAudioEnabled) {
                    "Ambient audio recording: Up to ${plan.maxAmbientAudioSeconds}s per check"
                } else {
                    "Ambient audio recording: Not included in Free"
                }
            )
            PlanFeatureLine(
                included = true,
                text = "Sync intervals: ${plan.allowedSyncIntervalsMinutes.joinToString(", ") { SubscriptionConfig.formatIntervalLabel(it) }}"
            )
            if (plan.historyRetentionDays > 0) {
                PlanFeatureLine(
                    included = true,
                    text = "${plan.historyRetentionDays}-day activity history retention & advanced reports"
                )
            }
            if (plan.prioritySupportEnabled) {
                PlanFeatureLine(included = true, text = "Priority support & expanded media quota")
            }

            Spacer(modifier = Modifier.height(2.dp))

            if (isCurrentPlan) {
                OutlinedButton(
                    onClick = onSelectAction,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Active Plan Details / Extend", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            } else {
                Button(
                    onClick = onSelectAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = if (plan.planId == SubscriptionConfig.PLAN_VIP) Color(0xFF11192C) else Color.White
                    )
                ) {
                    Text(
                        text = when {
                            isExpiredPlan -> "Renew ${plan.planName} Plan"
                            plan.monthlyPriceBdt == 0 -> "Switch to Free"
                            else -> "Upgrade to ${plan.planName} (৳${plan.monthlyPriceBdt}/mo)"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanFeatureLine(included: Boolean, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (included) Icons.Default.CheckCircle else Icons.Default.Close,
            contentDescription = null,
            tint = if (included) SuccessGreen else TextMuted,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            fontSize = 12.sp,
            color = if (included) TextPrimary else TextMuted
        )
    }
}
