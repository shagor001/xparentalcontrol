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
import androidx.compose.material.icons.filled.Chat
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.i18n.SubscriptionUiFormatter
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
    val context = LocalContext.current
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
    val localizedPlanName = SubscriptionUiFormatter.localizedPlanName(context, policy.planId, policy.planName)
    val localizedStatus = SubscriptionUiFormatter.localizedSubscriptionStatus(context, policy.subscriptionStatus)

    if (selectedUpgradePlan != null) {
        val target = selectedUpgradePlan!!
        val targetPlanName = SubscriptionUiFormatter.localizedPlanName(context, target.planId, target.planName)
        AlertDialog(
            onDismissRequest = { selectedUpgradePlan = null },
            containerColor = DarkCardBackground,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = stringResource(id = R.string.activate_plan_title_fmt, targetPlanName, target.monthlyPriceBdt),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(id = R.string.upgrade_central_info),
                        fontSize = 13.sp,
                        color = TextSecondary
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(id = R.string.share_details_admin), fontSize = 11.sp, color = TextMuted)
                            Text(
                                stringResource(id = R.string.family_id_label_fmt, family?.familyId?.ifBlank { "N/A" } ?: "N/A"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                stringResource(id = R.string.account_email_fmt, family?.ownerParentEmail?.ifBlank { "N/A" } ?: "N/A"),
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                            Text(
                                stringResource(id = R.string.requested_tier_fmt, target.planId, target.monthlyPriceBdt),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SecondaryAccent
                            )
                        }
                    }
                    Text(
                        text = stringResource(id = R.string.upgrade_instant_note),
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
                    Text(stringResource(id = R.string.got_it), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedUpgradePlan = null }) {
                    Text(stringResource(id = R.string.close), color = TextSecondary)
                }
            }
        )
    }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                colors = guardianTopBarColors(),
                title = { Text(stringResource(id = R.string.subscription_and_plans), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(id = R.string.back))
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
                                    text = localizedPlanName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "৳${policy.monthlyPriceBdt} / mo",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tierAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        GuardianStatusPill(
                            text = localizedStatus,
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
                                    text = stringResource(id = R.string.plan_expired_warning_fmt, policy.basePlanId),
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
                                    text = stringResource(id = R.string.plan_suspended_warning),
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
                                stringResource(id = R.string.expires_fmt, dateFormatter.format(Date(policy.subscriptionExpiresAt)))
                            policy.planId == SubscriptionConfig.PLAN_FREE ->
                                stringResource(id = R.string.validity_perpetual_free)
                            else ->
                                stringResource(id = R.string.validity_no_expiry)
                        }
                        Text(text = expiryText, fontSize = 12.sp, color = TextSecondary)
                        if (policy.hasCustomOverrides) {
                            GuardianStatusPill(text = stringResource(id = R.string.custom_limits), color = PrimaryAccent)
                        }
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
                        text = stringResource(id = R.string.live_quota_usage),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    QuotaMeterRow(
                        label = stringResource(id = R.string.child_devices),
                        used = devices.size,
                        max = policy.maxChildDevices,
                        tint = SecondaryAccent
                    )

                    QuotaMeterRow(
                        label = stringResource(id = R.string.daily_remote_actions_reset_fmt, resetHours, resetMins),
                        used = dailyUsed,
                        max = policy.dailyRemoteActionQuota,
                        tint = if (dailyRemaining == 0) DangerRed else PrimaryAccent
                    )

                    if (activeDevice != null) {
                        QuotaMeterRow(
                            label = stringResource(
                                id = R.string.photo_gallery_device_fmt,
                                activeDevice.deviceName.ifBlank { activeDevice.model }
                            ),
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
                        text = stringResource(
                            id = R.string.allowed_sync_intervals_fmt,
                            policy.allowedSyncIntervalsMinutes.joinToString(", ") {
                                SubscriptionUiFormatter.formatIntervalLabel(context, it)
                            }
                        ),
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }

            // 3. Available Packages (FREE, PRO, VIP)
            Text(
                text = stringResource(id = R.string.available_packages),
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
                    family = family,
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
    family: Family?,
    isCurrentPlan: Boolean,
    isExpiredPlan: Boolean,
    onSelectAction: () -> Unit
) {
    val context = LocalContext.current
    val localizedCardPlanName = SubscriptionUiFormatter.localizedPlanName(context, plan.planId, plan.planName)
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
                            text = "${localizedCardPlanName.uppercase()} — ৳${plan.monthlyPriceBdt}/mo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextPrimary
                        )
                        Text(
                            text = if (plan.maxChildDevices == 1) {
                                stringResource(id = R.string.up_to_devices_single)
                            } else {
                                stringResource(id = R.string.up_to_devices_plural_fmt, plan.maxChildDevices)
                            },
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                    }
                }

                when {
                    isCurrentPlan -> GuardianStatusPill(text = stringResource(id = R.string.current_pill), color = SuccessGreen)
                    isExpiredPlan -> GuardianStatusPill(
                        text = SubscriptionUiFormatter.localizedSubscriptionStatus(context, "EXPIRED"),
                        color = DangerRed
                    )
                    plan.planId == SubscriptionConfig.PLAN_VIP -> GuardianStatusPill(
                        text = stringResource(id = R.string.best_value_pill),
                        color = WarningAmber
                    )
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
                text = stringResource(
                    id = R.string.allowed_sync_intervals_fmt,
                    plan.allowedSyncIntervalsMinutes.joinToString(", ") {
                        SubscriptionUiFormatter.formatIntervalLabel(context, it)
                    }
                )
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

            val familyId = family?.familyId ?: "DEMO_FAMILY"
            val parentEmail = family?.ownerParentEmail ?: ""

            if (isCurrentPlan) {
                OutlinedButton(
                    onClick = {
                        if (plan.planId == SubscriptionConfig.PLAN_FREE) {
                            onSelectAction()
                        } else {
                            com.example.x_parentalcontrol.core.subscription.WhatsAppOrderHelper.openWhatsAppOrder(
                                context = context,
                                familyId = familyId,
                                parentEmail = parentEmail,
                                planName = "${plan.planName.uppercase()} PLAN (EXTENSION)"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
                ) {
                    Icon(
                        imageVector = if (plan.planId == SubscriptionConfig.PLAN_FREE) Icons.Default.Info else Icons.Default.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (plan.planId == SubscriptionConfig.PLAN_FREE) {
                            stringResource(id = R.string.active_free_plan)
                        } else {
                            stringResource(id = R.string.extend_plan_whatsapp)
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            } else {
                Button(
                    onClick = {
                        if (plan.planId == SubscriptionConfig.PLAN_FREE) {
                            onSelectAction()
                        } else {
                            com.example.x_parentalcontrol.core.subscription.WhatsAppOrderHelper.openWhatsAppOrder(
                                context = context,
                                familyId = familyId,
                                parentEmail = parentEmail,
                                planName = "${plan.planName.uppercase()} PLAN (৳${plan.monthlyPriceBdt}/mo)"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (plan.planId == SubscriptionConfig.PLAN_FREE) accent else Color(0xFF25D366),
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = if (plan.planId == SubscriptionConfig.PLAN_FREE) Icons.Default.CheckCircle else Icons.Default.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isExpiredPlan -> stringResource(id = R.string.renew_plan_whatsapp_fmt, localizedCardPlanName)
                            plan.monthlyPriceBdt == 0 -> stringResource(id = R.string.switch_to_free)
                            else -> stringResource(id = R.string.upgrade_to_plan_fmt, localizedCardPlanName, plan.monthlyPriceBdt)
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
