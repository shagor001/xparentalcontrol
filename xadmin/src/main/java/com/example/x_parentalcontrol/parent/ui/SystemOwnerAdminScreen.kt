package com.example.x_parentalcontrol.parent.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PauseCircleOutline
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.x_parentalcontrol.core.firebase.AdminFamilyUsageSummary
import com.example.x_parentalcontrol.core.model.AppReleaseConfig
import com.example.x_parentalcontrol.core.model.Family
import com.example.x_parentalcontrol.core.model.FamilySubscriptionOverrides
import com.example.x_parentalcontrol.core.model.SubscriptionPlanConfig
import com.example.x_parentalcontrol.core.subscription.SubscriptionConfig
import com.example.x_parentalcontrol.core.update.AppUpdateUrlHelper
import com.example.x_parentalcontrol.ui.components.GuardianEmptyState
import com.example.x_parentalcontrol.ui.components.GuardianFilterChip
import com.example.x_parentalcontrol.ui.components.GuardianSearchField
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemOwnerAdminScreen(
    families: List<Family>,
    remotePlans: Map<String, SubscriptionPlanConfig> = SubscriptionConfig.DEFAULT_PLANS,
    appReleaseConfig: AppReleaseConfig? = null,
    usageByFamily: Map<String, AdminFamilyUsageSummary> = emptyMap(),
    loadingUsageIds: Set<String> = emptySet(),
    deletingFamilyIds: Set<String> = emptySet(),
    adminEmail: String = "",
    statusFeedback: String? = null,
    onDismissFeedback: () -> Unit = {},
    onUpdateStatus: (familyId: String, status: String, tier: String) -> Unit,
    onUpdateFamilySubscription: (
        familyId: String,
        accountStatus: String,
        subscriptionTier: String,
        subscriptionStatus: String,
        subscriptionStartAt: Long,
        subscriptionExpiresAt: Long,
        maxChildDevices: Int,
        timezoneId: String,
        customOverrides: FamilySubscriptionOverrides?,
        resetDailyActionCount: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onLoadFamilyUsage: (familyId: String) -> Unit = {},
    onDeleteFamily: (familyId: String) -> Unit = {},
    onSavePlanTemplate: (SubscriptionPlanConfig) -> Unit = {},
    onSeedDefaultPlans: () -> Unit = {},
    onSaveAppReleaseConfig: (AppReleaseConfig) -> Unit = {},
    onSignOut: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Families, 1 = Plans, 2 = App Update
    var searchQuery by remember { mutableStateOf("") }
    var selectedStatusFilter by remember { mutableStateOf("ALL") }
    var selectedTierFilter by remember { mutableStateOf("ALL") }
    var showFilters by remember { mutableStateOf(false) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    var editingFamily by remember { mutableStateOf<Family?>(null) }
    var editingPlan by remember { mutableStateOf<SubscriptionPlanConfig?>(null) }
    var familyToDelete by remember { mutableStateOf<Family?>(null) }
    val activeFilterCount = (if (selectedStatusFilter != "ALL") 1 else 0) +
        (if (selectedTierFilter != "ALL") 1 else 0)

    val filteredFamilies = remember(families, searchQuery, selectedStatusFilter, selectedTierFilter, remotePlans) {
        families.filter { fam ->
            val matchesSearch = searchQuery.isBlank() ||
                fam.ownerParentEmail.contains(searchQuery, ignoreCase = true) ||
                fam.familyId.contains(searchQuery, ignoreCase = true) ||
                fam.name.contains(searchQuery, ignoreCase = true)

            val policy = SubscriptionConfig.resolveEffectivePolicy(fam, remotePlans)
            val matchesStatus = when (selectedStatusFilter) {
                "PENDING" -> fam.accountStatus.contains("PENDING", ignoreCase = true)
                "APPROVED" -> fam.accountStatus.contains("APPROV", ignoreCase = true)
                "SUSPENDED" -> fam.accountStatus.contains("SUSPEND", ignoreCase = true)
                "EXPIRED" -> policy.isExpired
                else -> true
            }

            val cleanTier = SubscriptionConfig.normalizePlanId(fam.subscriptionTier)
            val matchesTier = when (selectedTierFilter) {
                SubscriptionConfig.PLAN_FREE,
                SubscriptionConfig.PLAN_PRO,
                SubscriptionConfig.PLAN_VIP -> cleanTier == selectedTierFilter
                else -> true
            }

            matchesSearch && matchesStatus && matchesTier
        }
    }

    val approvedCount = remember(families) { families.count { it.accountStatus.contains("APPROV", ignoreCase = true) } }
    val paidCount = remember(families, remotePlans) {
        families.count {
            val policy = SubscriptionConfig.resolveEffectivePolicy(it, remotePlans)
            policy.planId == SubscriptionConfig.PLAN_PRO || policy.planId == SubscriptionConfig.PLAN_VIP
        }
    }
    val expiredOrSuspendedCount = remember(families, remotePlans) {
        families.count {
            val policy = SubscriptionConfig.resolveEffectivePolicy(it, remotePlans)
            policy.isExpired || policy.isSuspended
        }
    }

    if (editingFamily != null) {
        val fam = editingFamily!!
        FamilySubscriptionEditorDialog(
            family = fam,
            remotePlans = remotePlans,
            onDismiss = { editingFamily = null },
            onSave = { accountStatus, tier, subStatus, startAt, expiresAt, maxDevices, tzId, overrides, resetQuota ->
                onUpdateFamilySubscription(
                    fam.familyId,
                    accountStatus,
                    tier,
                    subStatus,
                    startAt,
                    expiresAt,
                    maxDevices,
                    tzId,
                    overrides,
                    resetQuota
                )
                editingFamily = null
            }
        )
    }

    if (editingPlan != null) {
        val plan = editingPlan!!
        PlanTemplateEditorDialog(
            plan = plan,
            onDismiss = { editingPlan = null },
            onSave = { updated ->
                onSavePlanTemplate(updated)
                editingPlan = null
            }
        )
    }

    if (familyToDelete != null) {
        val fam = familyToDelete!!
        AlertDialog(
            onDismissRequest = { familyToDelete = null },
            containerColor = DarkCardBackground,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = "Delete Family Data?",
                    fontWeight = FontWeight.Bold,
                    color = DangerRed
                )
            },
            text = {
                Text(
                    text = "This will permanently delete ${fam.ownerParentEmail.ifBlank { fam.familyId }} and ALL paired devices, call logs, photos, notifications, policies, and commands from Firestore.\n\nNote: If the parent keeps their Firebase Auth login and signs in again later, a fresh FREE family will be created unless you also remove their account in Firebase Authentication.",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFamily(fam.familyId)
                        familyToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Delete Permanently", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { familyToDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            containerColor = DarkCardBackground,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = {
                Text(
                    text = "Sign Out?",
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            },
            text = {
                Text(
                    text = if (adminEmail.isNotBlank()) {
                        "Sign out of X-Admin Portal ($adminEmail)?"
                    } else {
                        "Sign out of X-Admin Portal?"
                    },
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Sign Out", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) {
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
                title = {
                    Column {
                        Text(
                            text = "X-Admin Portal",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        if (adminEmail.isNotBlank()) {
                            Text(
                                text = adminEmail,
                                fontSize = 11.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showSignOutConfirm = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Sign out",
                            tint = DangerRed
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!statusFeedback.isNullOrBlank()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = PrimaryAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, PrimaryAccent.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = statusFeedback,
                            fontSize = 12.sp,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onDismissFeedback) {
                            Text("OK", color = PrimaryAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Segmented Section Switcher
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = DarkCardBackground,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AdminSegmentTab(
                        label = "Families (${families.size})",
                        selected = selectedTab == 0,
                        accentColor = PrimaryAccent,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f)
                    )
                    AdminSegmentTab(
                        label = "Plans (${remotePlans.size})",
                        selected = selectedTab == 1,
                        accentColor = SecondaryAccent,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f)
                    )
                    AdminSegmentTab(
                        label = "App Update",
                        selected = selectedTab == 2,
                        accentColor = WarningAmber,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (selectedTab == 0) {
                // Single-row Search + Collapsible Filter Toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        GuardianSearchField(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            placeholder = "Search email, family or ID..."
                        )
                    }
                    val filterHighlighted = showFilters || activeFilterCount > 0
                    OutlinedButton(
                        onClick = { showFilters = !showFilters },
                        modifier = Modifier.height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (filterHighlighted) PrimaryAccent else CardBorder
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (filterHighlighted) PrimaryAccent.copy(alpha = 0.14f) else DarkCardBackground,
                            contentColor = if (filterHighlighted) PrimaryAccent else TextSecondary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Filters",
                            modifier = Modifier.size(18.dp)
                        )
                        if (activeFilterCount > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$activeFilterCount",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = showFilters) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = DarkCardBackground,
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Filter Accounts",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                if (activeFilterCount > 0) {
                                    Text(
                                        text = "Reset",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryAccent,
                                        modifier = Modifier.clickable {
                                            selectedStatusFilter = "ALL"
                                            selectedTierFilter = "ALL"
                                        }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "ALL" to "All Status",
                                    "APPROVED" to "Approved",
                                    "PENDING" to "Pending",
                                    "SUSPENDED" to "Suspended",
                                    "EXPIRED" to "Expired"
                                ).forEach { (key, label) ->
                                    GuardianFilterChip(
                                        selected = selectedStatusFilter == key,
                                        onClick = { selectedStatusFilter = key },
                                        label = label,
                                        accentColor = if (key == "EXPIRED" || key == "SUSPENDED") DangerRed else PrimaryAccent
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    "ALL" to "All Tiers",
                                    SubscriptionConfig.PLAN_FREE to "FREE",
                                    SubscriptionConfig.PLAN_PRO to "PRO",
                                    SubscriptionConfig.PLAN_VIP to "VIP"
                                ).forEach { (tierKey, label) ->
                                    GuardianFilterChip(
                                        selected = selectedTierFilter == tierKey,
                                        onClick = { selectedTierFilter = tierKey },
                                        label = label,
                                        accentColor = when (tierKey) {
                                            SubscriptionConfig.PLAN_VIP -> WarningAmber
                                            SubscriptionConfig.PLAN_PRO -> PrimaryAccent
                                            SubscriptionConfig.PLAN_FREE -> SuccessGreen
                                            else -> SecondaryAccent
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    item(key = "kpi_summary") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AdminStatCard("Total", "${families.size}", PrimaryAccent, Modifier.weight(1f))
                            AdminStatCard("Approved", "$approvedCount", SuccessGreen, Modifier.weight(1f))
                            AdminStatCard("Paid", "$paidCount", SecondaryAccent, Modifier.weight(1f))
                            AdminStatCard("Issues", "$expiredOrSuspendedCount", WarningAmber, Modifier.weight(1f))
                        }
                    }

                    if (filteredFamilies.isEmpty()) {
                        item(key = "empty_families") {
                            GuardianEmptyState(
                                icon = Icons.Default.ManageAccounts,
                                title = "No parent accounts found",
                                subtitle = "No family subscriptions match the current search or filter.",
                                accentColor = PrimaryAccent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp)
                            )
                        }
                    } else {
                        items(filteredFamilies, key = { it.familyId }) { fam ->
                            ParentAccountAdminRow(
                                family = fam,
                                remotePlans = remotePlans,
                                usageSummary = usageByFamily[fam.familyId],
                                isLoadingUsage = fam.familyId in loadingUsageIds,
                                isDeleting = fam.familyId in deletingFamilyIds,
                                onQuickSetTier = { tier -> onUpdateStatus(fam.familyId, "APPROVED", tier) },
                                onToggleSuspend = { approveNow ->
                                    onUpdateStatus(
                                        fam.familyId,
                                        if (approveNow) "APPROVED" else "SUSPENDED",
                                        fam.subscriptionTier
                                    )
                                },
                                onOpenEditor = { editingFamily = fam },
                                onLoadUsage = { onLoadFamilyUsage(fam.familyId) },
                                onRequestDelete = { familyToDelete = fam }
                            )
                        }
                    }
                }
            } else if (selectedTab == 1) {
                // PLAN TEMPLATES TAB
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Live Firestore Plan Config",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    OutlinedButton(
                        onClick = onSeedDefaultPlans,
                        modifier = Modifier.height(40.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SecondaryAccent.copy(alpha = 0.5f)),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = SecondaryAccent)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Seed Defaults", fontSize = 12.sp, color = SecondaryAccent, fontWeight = FontWeight.Bold)
                    }
                }

                val orderedPlans = remember(remotePlans) {
                    listOf(
                        SubscriptionConfig.PLAN_FREE,
                        SubscriptionConfig.PLAN_PRO,
                        SubscriptionConfig.PLAN_VIP
                    ).map { id -> remotePlans[id] ?: SubscriptionConfig.getDefaultPlan(id) }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(orderedPlans, key = { it.planId }) { plan ->
                        PlanTemplateAdminCard(
                            plan = plan,
                            onEdit = { editingPlan = plan }
                        )
                    }
                }
            } else {
                AppUpdatePublisherTab(
                    currentConfig = appReleaseConfig,
                    onSave = onSaveAppReleaseConfig,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AdminSegmentTab(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accentColor.copy(alpha = 0.18f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)) else null
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accentColor else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ParentAccountAdminRow(
    family: Family,
    remotePlans: Map<String, SubscriptionPlanConfig>,
    usageSummary: AdminFamilyUsageSummary?,
    isLoadingUsage: Boolean,
    isDeleting: Boolean = false,
    onQuickSetTier: (String) -> Unit,
    onToggleSuspend: (approveNow: Boolean) -> Unit,
    onOpenEditor: () -> Unit,
    onLoadUsage: () -> Unit,
    onRequestDelete: () -> Unit = {}
) {
    val policy = remember(family, remotePlans) {
        SubscriptionConfig.resolveEffectivePolicy(family, remotePlans)
    }
    val dailyUsed = remember(family, policy) {
        SubscriptionConfig.effectiveDailyActionsUsed(family)
    }
    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
    var showMoreMenu by remember { mutableStateOf(false) }

    val isApproved = family.accountStatus.contains("APPROV", ignoreCase = true)
    val isPending = family.accountStatus.contains("PENDING", ignoreCase = true)
    val cleanStatus = when {
        policy.isExpired -> "EXPIRED"
        isApproved -> "APPROVED"
        isPending -> "PENDING"
        else -> "SUSPENDED"
    }
    val statusColor = when {
        policy.isExpired -> DangerRed
        isApproved -> SuccessGreen
        isPending -> WarningAmber
        else -> DangerRed
    }
    val tierColor = when (policy.basePlanId) {
        SubscriptionConfig.PLAN_VIP -> WarningAmber
        SubscriptionConfig.PLAN_PRO -> PrimaryAccent
        else -> SuccessGreen
    }
    val expiryStr = if (family.subscriptionExpiresAt > 0L) {
        dateFormatter.format(Date(family.subscriptionExpiresAt))
    } else {
        "No expiry"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = family.ownerParentEmail.ifBlank { "Parent Account" },
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${family.name.ifBlank { "Family" }} • ${family.familyId.take(8)}",
                        fontSize = 12.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                GuardianStatusPill(text = cleanStatus, color = statusColor)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GuardianStatusPill(
                    text = if (policy.isExpired) "${policy.basePlanId} -> FREE" else policy.basePlanId,
                    color = tierColor
                )
                if (family.customOverrides != null) {
                    GuardianStatusPill(text = "CUSTOM OVERRIDES", color = SecondaryAccent)
                }
            }

            // Scannable 2-Column Summary Grid
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CardMetricCell(
                            label = "Devices",
                            value = "${family.deviceCount} / ${policy.maxChildDevices}",
                            modifier = Modifier.weight(1f)
                        )
                        CardMetricCell(
                            label = "Actions Today",
                            value = "$dailyUsed / ${policy.dailyRemoteActionQuota}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CardMetricCell(
                            label = "History Retention",
                            value = "${policy.historyRetentionDays} days",
                            modifier = Modifier.weight(1f)
                        )
                        CardMetricCell(
                            label = "Expires",
                            value = expiryStr,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Optional Live Usage & Storage Summary
            if (usageSummary != null) {
                val totalQuotaMb = policy.mediaUploadQuotaMbPerDevice * maxOf(1, usageSummary.deviceCount)
                val usedKb = usageSummary.totalStorageBytes / 1024.0
                val usedMb = usedKb / 1024.0
                val remainingMb = (totalQuotaMb - usedMb).coerceAtLeast(0.0)
                val maxPhotosTotal = policy.maxPhotosPerDevice * maxOf(1, usageSummary.deviceCount)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SecondaryAccent.copy(alpha = 0.09f),
                    border = BorderStroke(1.dp, SecondaryAccent.copy(alpha = 0.35f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Live Usage (${usageSummary.deviceCount} active device(s))",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SecondaryAccent
                        )
                        Text(
                            text = "Photos: ${usageSummary.totalPhotos}/$maxPhotosTotal • Storage: ${String.format(Locale.US, "%.2f", usedMb)} MB (${String.format(Locale.US, "%.2f", remainingMb)} MB left)",
                            fontSize = 11.sp,
                            color = TextPrimary
                        )
                        Text(
                            text = "Calls: ${usageSummary.totalCallLogs} • Social/SMS: ${usageSummary.totalNotifications} • Web: ${usageSummary.totalWebsiteLogs} • Cmds: ${usageSummary.totalCommands}",
                            fontSize = 11.sp,
                            color = TextSecondary
                        )
                    }
                }
            }

            // Clean Single-Row Action Bar (44dp touch targets + Overflow Menu)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onOpenEditor,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryAccent.copy(alpha = 0.16f),
                        contentColor = PrimaryAccent
                    )
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Manage", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onLoadUsage,
                    enabled = !isLoadingUsage,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    border = BorderStroke(1.dp, SecondaryAccent.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SecondaryAccent)
                ) {
                    if (isLoadingUsage) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SecondaryAccent)
                    } else {
                        Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Usage", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                Box {
                    OutlinedButton(
                        onClick = { showMoreMenu = true },
                        enabled = !isDeleting,
                        modifier = Modifier.size(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(0.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSecondary)
                    ) {
                        if (isDeleting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = DangerRed)
                        } else {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More actions",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false },
                        modifier = Modifier.background(DarkCardBackground)
                    ) {
                        DropdownMenuItem(
                            text = { Text("Switch to FREE Plan", fontSize = 13.sp, color = SuccessGreen) },
                            onClick = {
                                showMoreMenu = false
                                onQuickSetTier(SubscriptionConfig.PLAN_FREE)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Switch to PRO Plan", fontSize = 13.sp, color = PrimaryAccent) },
                            onClick = {
                                showMoreMenu = false
                                onQuickSetTier(SubscriptionConfig.PLAN_PRO)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Switch to VIP Plan", fontSize = 13.sp, color = WarningAmber) },
                            onClick = {
                                showMoreMenu = false
                                onQuickSetTier(SubscriptionConfig.PLAN_VIP)
                            }
                        )
                        HorizontalDivider(color = CardBorder)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isApproved) "Suspend Family" else "Approve Family",
                                    fontSize = 13.sp,
                                    color = if (isApproved) WarningAmber else SuccessGreen
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isApproved) Icons.Default.PauseCircleOutline else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isApproved) WarningAmber else SuccessGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                onToggleSuspend(!isApproved)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Family Data...", fontSize = 13.sp, color = DangerRed, fontWeight = FontWeight.SemiBold) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = DangerRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                onRequestDelete()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardMetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlanTemplateAdminCard(
    plan: SubscriptionPlanConfig,
    onEdit: () -> Unit
) {
    val accent = when (plan.planId) {
        SubscriptionConfig.PLAN_VIP -> WarningAmber
        SubscriptionConfig.PLAN_PRO -> PrimaryAccent
        else -> SuccessGreen
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${plan.planName} (${plan.planId}) — ৳${plan.monthlyPriceBdt}/mo",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier.height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = accent)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Plan", modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardMetricCell("Child Devices", "${plan.maxChildDevices}", Modifier.weight(1f))
                        CardMetricCell("Daily Actions", "${plan.dailyRemoteActionQuota}", Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardMetricCell("Photos / Device", "${plan.maxPhotosPerDevice}", Modifier.weight(1f))
                        CardMetricCell("Storage / Device", "${plan.mediaUploadQuotaMbPerDevice} MB", Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CardMetricCell("Retention", "${plan.historyRetentionDays} days", Modifier.weight(1f))
                        CardMetricCell(
                            "Sync Intervals",
                            plan.allowedSyncIntervalsMinutes.joinToString("/") { "${it}m" },
                            Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FamilySubscriptionEditorDialog(
    family: Family,
    remotePlans: Map<String, SubscriptionPlanConfig>,
    onDismiss: () -> Unit,
    onSave: (
        accountStatus: String,
        subscriptionTier: String,
        subscriptionStatus: String,
        subscriptionStartAt: Long,
        subscriptionExpiresAt: Long,
        maxChildDevices: Int,
        timezoneId: String,
        customOverrides: FamilySubscriptionOverrides?,
        resetDailyActionCount: Boolean
    ) -> Unit
) {
    var tier by remember { mutableStateOf(SubscriptionConfig.normalizePlanId(family.subscriptionTier)) }
    var accountStatus by remember { mutableStateOf(family.accountStatus.ifBlank { "APPROVED" }) }
    var subscriptionStatus by remember { mutableStateOf(family.subscriptionStatus.ifBlank { "ACTIVE" }) }
    var startAt by remember { mutableLongStateOf(family.subscriptionStartAt.takeIf { it > 0L } ?: System.currentTimeMillis()) }
    var expiresAt by remember { mutableLongStateOf(family.subscriptionExpiresAt) }
    var timezoneId by remember { mutableStateOf(family.timezoneId.ifBlank { "Asia/Dhaka" }) }
    var resetDailyQuota by remember { mutableStateOf(false) }

    val existingOverrides = family.customOverrides
    var enableOverrides by remember { mutableStateOf(existingOverrides != null) }
    var ovMaxDevices by remember { mutableStateOf(existingOverrides?.maxChildDevices?.toString() ?: "") }
    var ovDailyQuota by remember { mutableStateOf(existingOverrides?.dailyRemoteActionQuota?.toString() ?: "") }
    var ovMaxCalls by remember { mutableStateOf(existingOverrides?.maxCallLogRecords?.toString() ?: "") }
    var ovMaxSocial by remember { mutableStateOf(existingOverrides?.maxSocialNotificationRecords?.toString() ?: "") }
    var ovMaxWeb by remember { mutableStateOf(existingOverrides?.maxBrowserHistoryRecords?.toString() ?: "") }
    var ovMaxPhotos by remember { mutableStateOf(existingOverrides?.maxPhotosPerDevice?.toString() ?: "") }
    var ovRetentionDays by remember { mutableStateOf(existingOverrides?.historyRetentionDays?.toString() ?: "") }
    var ovMediaQuotaMb by remember { mutableStateOf(existingOverrides?.mediaUploadQuotaMbPerDevice?.toString() ?: "") }
    var ovSyncIntervals by remember {
        mutableStateOf(existingOverrides?.allowedSyncIntervalsMinutes?.joinToString(",") ?: "")
    }
    var ovAmbientAudioEnabled by remember { mutableStateOf(existingOverrides?.ambientAudioEnabled ?: false) }
    var ovUseAmbientToggle by remember { mutableStateOf(existingOverrides?.ambientAudioEnabled != null) }
    var ovAmbientMaxSec by remember { mutableStateOf(existingOverrides?.maxAmbientAudioSeconds?.toString() ?: "") }

    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()) }
    val selectedTemplate = remotePlans[tier] ?: SubscriptionConfig.getDefaultPlan(tier)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = DarkCardBackground,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Manage Subscription",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = family.ownerParentEmail.ifBlank { family.familyId },
                    fontSize = 12.sp,
                    color = TextSecondary
                )

                Text("Subscription Tier", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(SubscriptionConfig.PLAN_FREE, SubscriptionConfig.PLAN_PRO, SubscriptionConfig.PLAN_VIP).forEach { id ->
                        GuardianFilterChip(
                            selected = tier == id,
                            onClick = {
                                tier = id
                                if (id == SubscriptionConfig.PLAN_FREE) {
                                    expiresAt = 0L
                                } else if (expiresAt <= System.currentTimeMillis()) {
                                    expiresAt = System.currentTimeMillis() + 30L * 86_400_000L
                                }
                            },
                            label = id,
                            accentColor = PrimaryAccent
                        )
                    }
                }

                Text("Account Status", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("APPROVED", "PENDING_APPROVAL", "SUSPENDED").forEach { st ->
                        GuardianFilterChip(
                            selected = accountStatus == st,
                            onClick = {
                                accountStatus = st
                                subscriptionStatus = when (st) {
                                    "SUSPENDED" -> "SUSPENDED"
                                    "PENDING_APPROVAL" -> "PENDING_APPROVAL"
                                    else -> "ACTIVE"
                                }
                            },
                            label = st,
                            accentColor = if (st == "SUSPENDED") DangerRed else SuccessGreen
                        )
                    }
                }

                Text("Subscription Status", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ACTIVE", "SUSPENDED", "EXPIRED").forEach { st ->
                        GuardianFilterChip(
                            selected = subscriptionStatus == st,
                            onClick = { subscriptionStatus = st },
                            label = st,
                            accentColor = if (st == "ACTIVE") SuccessGreen else DangerRed
                        )
                    }
                }

                Text(
                    text = "Expiration: ${if (expiresAt > 0L) dateFormatter.format(Date(expiresAt)) else "No Expiry"}",
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "+30d" to 30L,
                        "+90d" to 90L,
                        "+1y" to 365L,
                        "Clear" to 0L
                    ).forEach { (label, days) ->
                        OutlinedButton(
                            onClick = {
                                expiresAt = if (days == 0L) 0L else System.currentTimeMillis() + days * 86_400_000L
                                if (days > 0L) subscriptionStatus = "ACTIVE"
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Text(label, fontSize = 11.sp, color = TextPrimary)
                        }
                    }
                }

                OutlinedTextField(
                    value = timezoneId,
                    onValueChange = { timezoneId = it },
                    label = { Text("Family Timezone (IANA)") },
                    singleLine = true,
                    colors = guardianTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Reset Today's Remote Quota (${family.dailyActionCount})", fontSize = 12.sp, color = TextPrimary)
                    Switch(
                        checked = resetDailyQuota,
                        onCheckedChange = { resetDailyQuota = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = PrimaryAccent)
                    )
                }

                HorizontalDivider(color = CardBorder)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Custom Per-Family Overrides", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SecondaryAccent)
                        Text("Leave any field blank to inherit from $tier template.", fontSize = 11.sp, color = TextMuted)
                    }
                    Switch(
                        checked = enableOverrides,
                        onCheckedChange = { enableOverrides = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = SecondaryAccent)
                    )
                }

                if (enableOverrides) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumericOverrideField("Max Devices", ovMaxDevices, { ovMaxDevices = it }, Modifier.weight(1f))
                        NumericOverrideField("Daily Actions", ovDailyQuota, { ovDailyQuota = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumericOverrideField("Call Logs", ovMaxCalls, { ovMaxCalls = it }, Modifier.weight(1f))
                        NumericOverrideField("Social Notifs", ovMaxSocial, { ovMaxSocial = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumericOverrideField("Web Logs", ovMaxWeb, { ovMaxWeb = it }, Modifier.weight(1f))
                        NumericOverrideField("Photos/Dev", ovMaxPhotos, { ovMaxPhotos = it }, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NumericOverrideField("Retention Days", ovRetentionDays, { ovRetentionDays = it }, Modifier.weight(1f))
                        NumericOverrideField("Storage MB/Dev", ovMediaQuotaMb, { ovMediaQuotaMb = it }, Modifier.weight(1f))
                    }
                    OutlinedTextField(
                        value = ovSyncIntervals,
                        onValueChange = { ovSyncIntervals = it },
                        label = { Text("Sync Intervals (min, comma-sep e.g. 5,15,30)") },
                        singleLine = true,
                        colors = guardianTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Override Ambient Audio", fontSize = 12.sp, color = TextPrimary)
                        Switch(
                            checked = ovUseAmbientToggle,
                            onCheckedChange = { ovUseAmbientToggle = it }
                        )
                    }
                    if (ovUseAmbientToggle) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Enabled", fontSize = 12.sp, color = TextSecondary)
                            Switch(
                                checked = ovAmbientAudioEnabled,
                                onCheckedChange = { ovAmbientAudioEnabled = it }
                            )
                            NumericOverrideField("Max Secs", ovAmbientMaxSec, { ovAmbientMaxSec = it }, Modifier.weight(1f))
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val parsedIntervals = ovSyncIntervals.split(",")
                                .mapNotNull { it.trim().toIntOrNull() }
                                .filter { it > 0 }
                                .distinct()
                                .sorted()
                                .takeIf { it.isNotEmpty() }

                            val overrides = if (enableOverrides) {
                                FamilySubscriptionOverrides(
                                    maxChildDevices = ovMaxDevices.trim().toIntOrNull(),
                                    maxCallLogRecords = ovMaxCalls.trim().toIntOrNull(),
                                    maxSocialNotificationRecords = ovMaxSocial.trim().toIntOrNull(),
                                    maxBrowserHistoryRecords = ovMaxWeb.trim().toIntOrNull(),
                                    maxPhotosPerDevice = ovMaxPhotos.trim().toIntOrNull(),
                                    dailyRemoteActionQuota = ovDailyQuota.trim().toIntOrNull(),
                                    allowedSyncIntervalsMinutes = parsedIntervals,
                                    historyRetentionDays = ovRetentionDays.trim().toIntOrNull(),
                                    mediaUploadQuotaMbPerDevice = ovMediaQuotaMb.trim().toIntOrNull(),
                                    ambientAudioEnabled = if (ovUseAmbientToggle) ovAmbientAudioEnabled else null,
                                    maxAmbientAudioSeconds = ovAmbientMaxSec.trim().toIntOrNull()
                                )
                            } else null

                            val finalMaxDevices = overrides?.maxChildDevices ?: selectedTemplate.maxChildDevices
                            onSave(
                                accountStatus,
                                tier,
                                subscriptionStatus,
                                startAt,
                                expiresAt,
                                finalMaxDevices,
                                timezoneId.trim().ifBlank { "Asia/Dhaka" },
                                overrides,
                                resetDailyQuota
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save Changes", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanTemplateEditorDialog(
    plan: SubscriptionPlanConfig,
    onDismiss: () -> Unit,
    onSave: (SubscriptionPlanConfig) -> Unit
) {
    var planName by remember { mutableStateOf(plan.planName) }
    var monthlyPrice by remember { mutableStateOf(plan.monthlyPriceBdt.toString()) }
    var maxDevices by remember { mutableStateOf(plan.maxChildDevices.toString()) }
    var dailyQuota by remember { mutableStateOf(plan.dailyRemoteActionQuota.toString()) }
    var maxCalls by remember { mutableStateOf(plan.maxCallLogRecords.toString()) }
    var maxSocial by remember { mutableStateOf(plan.maxSocialNotificationRecords.toString()) }
    var maxWeb by remember { mutableStateOf(plan.maxBrowserHistoryRecords.toString()) }
    var maxPhotos by remember { mutableStateOf(plan.maxPhotosPerDevice.toString()) }
    var retentionDays by remember { mutableStateOf(plan.historyRetentionDays.toString()) }
    var mediaQuotaMb by remember { mutableStateOf(plan.mediaUploadQuotaMbPerDevice.toString()) }
    var syncIntervals by remember { mutableStateOf(plan.allowedSyncIntervalsMinutes.joinToString(",")) }
    var defaultSync by remember { mutableStateOf(plan.defaultSyncIntervalMinutes.toString()) }
    var ambientEnabled by remember { mutableStateOf(plan.ambientAudioEnabled) }
    var ambientMaxSec by remember { mutableStateOf(plan.maxAmbientAudioSeconds.toString()) }
    var prioritySupport by remember { mutableStateOf(plan.prioritySupportEnabled) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = DarkCardBackground,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Edit ${plan.planId} Template",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "Updates apply live across all apps without a new release.",
                    fontSize = 11.sp,
                    color = TextSecondary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = planName,
                        onValueChange = { planName = it },
                        label = { Text("Name") },
                        singleLine = true,
                        colors = guardianTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    NumericOverrideField("Price (৳)", monthlyPrice, { monthlyPrice = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumericOverrideField("Max Devices", maxDevices, { maxDevices = it }, Modifier.weight(1f))
                    NumericOverrideField("Daily Actions", dailyQuota, { dailyQuota = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumericOverrideField("Calls Limit (0=days)", maxCalls, { maxCalls = it }, Modifier.weight(1f))
                    NumericOverrideField("Social Limit (0=days)", maxSocial, { maxSocial = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumericOverrideField("Web Limit (0=days)", maxWeb, { maxWeb = it }, Modifier.weight(1f))
                    NumericOverrideField("Photos/Device", maxPhotos, { maxPhotos = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumericOverrideField("Retention Days", retentionDays, { retentionDays = it }, Modifier.weight(1f))
                    NumericOverrideField("Storage MB/Dev", mediaQuotaMb, { mediaQuotaMb = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = syncIntervals,
                        onValueChange = { syncIntervals = it },
                        label = { Text("Syncs (min)") },
                        singleLine = true,
                        colors = guardianTextFieldColors(),
                        modifier = Modifier.weight(1.4f)
                    )
                    NumericOverrideField("Default Sync", defaultSync, { defaultSync = it }, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ambient Audio Allowed", fontSize = 12.sp, color = TextPrimary)
                    Switch(checked = ambientEnabled, onCheckedChange = { ambientEnabled = it })
                }
                if (ambientEnabled) {
                    NumericOverrideField("Max Ambient Audio (sec)", ambientMaxSec, { ambientMaxSec = it }, Modifier.fillMaxWidth())
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Priority Support", fontSize = 12.sp, color = TextPrimary)
                    Switch(checked = prioritySupport, onCheckedChange = { prioritySupport = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = TextSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val parsedSyncs = syncIntervals.split(",")
                                .mapNotNull { it.trim().toIntOrNull() }
                                .filter { it > 0 }
                                .distinct()
                                .sorted()
                                .ifEmpty { plan.allowedSyncIntervalsMinutes }
                            val defSyncVal = defaultSync.trim().toIntOrNull() ?: parsedSyncs.first()
                            onSave(
                                plan.copy(
                                    planName = planName.trim().ifBlank { plan.planName },
                                    monthlyPriceBdt = monthlyPrice.trim().toIntOrNull() ?: plan.monthlyPriceBdt,
                                    maxChildDevices = (maxDevices.trim().toIntOrNull() ?: plan.maxChildDevices).coerceAtLeast(1),
                                    dailyRemoteActionQuota = (dailyQuota.trim().toIntOrNull() ?: plan.dailyRemoteActionQuota).coerceAtLeast(0),
                                    maxCallLogRecords = (maxCalls.trim().toIntOrNull() ?: plan.maxCallLogRecords).coerceAtLeast(0),
                                    maxSocialNotificationRecords = (maxSocial.trim().toIntOrNull() ?: plan.maxSocialNotificationRecords).coerceAtLeast(0),
                                    maxBrowserHistoryRecords = (maxWeb.trim().toIntOrNull() ?: plan.maxBrowserHistoryRecords).coerceAtLeast(0),
                                    maxPhotosPerDevice = (maxPhotos.trim().toIntOrNull() ?: plan.maxPhotosPerDevice).coerceAtLeast(1),
                                    historyRetentionDays = (retentionDays.trim().toIntOrNull() ?: plan.historyRetentionDays).coerceAtLeast(0),
                                    mediaUploadQuotaMbPerDevice = (mediaQuotaMb.trim().toIntOrNull() ?: plan.mediaUploadQuotaMbPerDevice).coerceAtLeast(1),
                                    allowedSyncIntervalsMinutes = parsedSyncs,
                                    defaultSyncIntervalMinutes = if (defSyncVal in parsedSyncs) defSyncVal else parsedSyncs.first(),
                                    ambientAudioEnabled = ambientEnabled,
                                    maxAmbientAudioSeconds = if (ambientEnabled) (ambientMaxSec.trim().toIntOrNull() ?: 30).coerceAtLeast(1) else 0,
                                    prioritySupportEnabled = prioritySupport
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Save Plan", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun NumericOverrideField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { next -> if (next.all { it.isDigit() }) onValueChange(next) },
        label = { Text(label, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        colors = guardianTextFieldColors(),
        modifier = modifier
    )
}

@Composable
fun AdminStatCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(68.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
            Text(
                text = title,
                fontSize = 10.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AppUpdatePublisherTab(
    currentConfig: AppReleaseConfig?,
    onSave: (AppReleaseConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    var versionCodeText by remember(currentConfig) {
        mutableStateOf((currentConfig?.latestVersionCode ?: 1L).toString())
    }
    var versionNameText by remember(currentConfig) {
        mutableStateOf(currentConfig?.latestVersionName?.ifBlank { "1.0" } ?: "1.0")
    }
    var apkUrlText by remember(currentConfig) {
        mutableStateOf(currentConfig?.apkUrl ?: "")
    }
    var minSupportedText by remember(currentConfig) {
        mutableStateOf((currentConfig?.minSupportedVersionCode ?: 1L).toString())
    }
    var releaseNotesText by remember(currentConfig) {
        mutableStateOf(currentConfig?.releaseNotes ?: "")
    }
    var forceUpdate by remember(currentConfig) {
        mutableStateOf(currentConfig?.forceUpdate ?: false)
    }

    val driveFileId = remember(apkUrlText) {
        AppUpdateUrlHelper.extractGoogleDriveFileId(apkUrlText)
    }
    val dateFormatter = remember { SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault()) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Current Live Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
            border = BorderStroke(1.dp, CardBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = null,
                            tint = WarningAmber,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Live OTA Update Status",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    val hasActiveLink = !currentConfig?.apkUrl.isNullOrBlank()
                    GuardianStatusPill(
                        text = if (hasActiveLink) "ACTIVE" else "NOT SET",
                        color = if (hasActiveLink) SuccessGreen else TextMuted
                    )
                }

                if (currentConfig != null && currentConfig.apkUrl.isNotBlank()) {
                    Text(
                        text = "Latest: v${currentConfig.latestVersionName} (build ${currentConfig.latestVersionCode}) • Min supported: build ${currentConfig.minSupportedVersionCode}",
                        fontSize = 12.sp,
                        color = TextPrimary
                    )
                    Text(
                        text = "Force Update: ${if (currentConfig.forceUpdate) "ON" else "OFF"} • Updated: ${dateFormatter.format(Date(currentConfig.updatedAt))}",
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                } else {
                    Text(
                        text = "No update link published yet. Parent and Child apps stay on their installed build until you publish a higher Version Code below.",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }
        }

        // Publish New Release Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
            border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Publish App Update (Google Drive / Direct APK)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "1. Build a signed app-release.apk with a higher versionCode.\n2. Upload to Google Drive -> Share -> 'Anyone with the link (Viewer)'.\n3. Paste the share link below and tap Publish Update.",
                    fontSize = 11.sp,
                    color = TextSecondary,
                    lineHeight = 16.sp
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumericOverrideField(
                        label = "Version Code (e.g. 2)",
                        value = versionCodeText,
                        onValueChange = { versionCodeText = it },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = versionNameText,
                        onValueChange = { versionNameText = it },
                        label = { Text("Version Name (e.g. 1.1)", fontSize = 11.sp) },
                        singleLine = true,
                        colors = guardianTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = apkUrlText,
                    onValueChange = { apkUrlText = it },
                    label = { Text("Google Drive Share Link or Direct APK URL") },
                    placeholder = { Text("https://drive.google.com/file/d/.../view?usp=sharing") },
                    leadingIcon = {
                        Icon(Icons.Default.Link, contentDescription = null, tint = SecondaryAccent)
                    },
                    singleLine = true,
                    colors = guardianTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (apkUrlText.isNotBlank()) {
                    val badgeText = when {
                        driveFileId != null -> "Google Drive ID detected: ${driveFileId.take(12)}..."
                        apkUrlText.trim().startsWith("https://", ignoreCase = true) -> "Direct HTTPS URL detected"
                        else -> "Enter a valid https:// Google Drive or direct APK link"
                    }
                    val badgeColor = when {
                        driveFileId != null -> SuccessGreen
                        apkUrlText.trim().startsWith("https://", ignoreCase = true) -> SecondaryAccent
                        else -> DangerRed
                    }
                    GuardianStatusPill(text = badgeText, color = badgeColor)
                }

                NumericOverrideField(
                    label = "Min Supported Version Code (older builds forced)",
                    value = minSupportedText,
                    onValueChange = { minSupportedText = it },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Force Update", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Text("Users cannot dismiss the update prompt until they install.", fontSize = 11.sp, color = TextMuted)
                    }
                    Switch(
                        checked = forceUpdate,
                        onCheckedChange = { forceUpdate = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = WarningAmber)
                    )
                }

                OutlinedTextField(
                    value = releaseNotesText,
                    onValueChange = { releaseNotesText = it },
                    label = { Text("What's New / Release Notes") },
                    placeholder = { Text("Bug fixes, speed improvements, new features...") },
                    minLines = 2,
                    maxLines = 5,
                    colors = guardianTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val vCode = (versionCodeText.trim().toLongOrNull() ?: 1L).coerceAtLeast(1L)
                        val minCode = (minSupportedText.trim().toLongOrNull() ?: 1L).coerceIn(1L, vCode)
                        onSave(
                            AppReleaseConfig(
                                configId = "latestRelease",
                                latestVersionCode = vCode,
                                latestVersionName = versionNameText.trim().ifBlank { vCode.toString() },
                                apkUrl = apkUrlText.trim(),
                                releaseNotes = releaseNotesText.trim(),
                                forceUpdate = forceUpdate,
                                minSupportedVersionCode = minCode
                            )
                        )
                    },
                    enabled = apkUrlText.trim().startsWith("http", ignoreCase = true) &&
                        (versionCodeText.trim().toLongOrNull() ?: 0L) >= 1L,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = WarningAmber,
                        contentColor = Color(0xFF11192C)
                    )
                ) {
                    Icon(Icons.Default.Publish, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Publish Update Live", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }

                if (currentConfig != null && currentConfig.apkUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            onSave(
                                AppReleaseConfig(
                                    configId = "latestRelease",
                                    latestVersionCode = currentConfig.latestVersionCode,
                                    latestVersionName = currentConfig.latestVersionName,
                                    apkUrl = "",
                                    releaseNotes = "",
                                    forceUpdate = false,
                                    minSupportedVersionCode = 1L
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerRed)
                    ) {
                        Text("Disable / Clear Update Prompt", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
