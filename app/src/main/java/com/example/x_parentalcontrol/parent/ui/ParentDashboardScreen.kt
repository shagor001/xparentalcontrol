package com.example.x_parentalcontrol.parent.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.SettingsRemote
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.firebase.DashboardSummaryCounts
import com.example.x_parentalcontrol.core.i18n.SubscriptionUiFormatter
import com.example.x_parentalcontrol.core.model.CallLogItem
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.core.model.ContactItem
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.core.model.EnforcementEvent
import com.example.x_parentalcontrol.core.model.Family
import com.example.x_parentalcontrol.core.model.NotificationLogItem
import com.example.x_parentalcontrol.core.model.PairingRequest
import com.example.x_parentalcontrol.core.model.PhotoLogItem
import com.example.x_parentalcontrol.core.model.PolicyRuleCodec
import com.example.x_parentalcontrol.core.model.RemoteCommand
import com.example.x_parentalcontrol.core.model.UsageReport
import com.example.x_parentalcontrol.core.model.WebsiteLogItem
import com.example.x_parentalcontrol.core.subscription.EffectiveSubscriptionPolicy
import com.example.x_parentalcontrol.core.subscription.SubscriptionConfig
import com.example.x_parentalcontrol.parent.ui.components.ChildProfileStatusCard
import com.example.x_parentalcontrol.parent.ui.components.CurvedNotchBottomNavBar
import com.example.x_parentalcontrol.parent.ui.components.DashboardTopBar
import com.example.x_parentalcontrol.parent.ui.components.GlowingFeatureTile
import com.example.x_parentalcontrol.parent.ui.components.LeapingNavTabItem
import com.example.x_parentalcontrol.ui.theme.AppDesignTokens
import com.example.x_parentalcontrol.ui.theme.SlateCard
import com.example.x_parentalcontrol.ui.theme.SlateSectionHeader
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ParentDashboardScreen(
    devices: List<ChildDevice>,
    selectedDevice: ChildDevice?,
    currentPolicy: DevicePolicy?,
    usageReport: UsageReport?,
    recentMessages: List<NotificationLogItem>,
    callLogs: List<CallLogItem>,
    photos: List<PhotoLogItem> = emptyList(),
    contacts: List<ContactItem> = emptyList(),
    websiteLogs: List<WebsiteLogItem> = emptyList(),
    commands: List<RemoteCommand> = emptyList(),
    pendingPairingRequests: List<PairingRequest>,
    lastCheckedSmsTime: Long = 0L,
    lastCheckedSocialTime: Long = 0L,
    lastCheckedCallTime: Long = 0L,
    lastCheckedPhotoTime: Long = 0L,
    lastCheckedWebTime: Long = 0L,
    lastCheckedContactTime: Long = 0L,
    lastCheckedAppTimes: Map<String, Long> = emptyMap(),
    onSelectDevice: (ChildDevice) -> Unit,
    onOpenAppBlocking: () -> Unit,
    onOpenScreenTimeLimits: () -> Unit,
    onOpenBedtimeSchedules: () -> Unit,
    onOpenSmsLogs: () -> Unit = {},
    onOpenSocialLogs: (String) -> Unit = {},
    onOpenCallLogs: () -> Unit = {},
    onOpenPhotoGallery: () -> Unit = {},
    onOpenContacts: () -> Unit = {},
    onOpenWebsiteLogs: () -> Unit = {},
    onOpenRemoteControl: () -> Unit = {},
    onMarkSmsRead: () -> Unit = {},
    onMarkSocialRead: () -> Unit = {},
    onMarkCallRead: () -> Unit = {},
    onMarkPhotoRead: () -> Unit = {},
    onMarkWebRead: () -> Unit = {},
    onMarkContactRead: () -> Unit = {},
    onSendCommand: (RemoteCommand) -> Unit = {},
    onCheckApp: (String) -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenPairing: () -> Unit = {},
    onOpenSubscription: () -> Unit = {},
    onOpenNannyAi: () -> Unit = {},
    onTogglePauseDevice: (Boolean) -> Unit = {},
    onToggleTamperProtection: (Boolean) -> Unit = {},
    onGrantBonusMinutes: (Int) -> Unit = {},
    onToggleBlockDomain: (String) -> Unit = {},
    onAddBlockedWebRule: (rule: String, isKeyword: Boolean) -> Unit = { _, _ -> },
    onRemoveBlockedKeyword: (String) -> Unit = {},
    enforcementEvents: List<EnforcementEvent> = emptyList(),
    onRefresh: () -> Unit,
    family: Family? = null,
    effectivePolicy: EffectiveSubscriptionPolicy = SubscriptionConfig.resolveEffectivePolicy(family),
    commandFeedback: String? = null,
    onDismissCommandFeedback: () -> Unit = {},
    summaryCounts: DashboardSummaryCounts = DashboardSummaryCounts(),
    isCallsLoading: Boolean = false,
    isPhotosLoading: Boolean = false,
    isWebLoading: Boolean = false,
    isContactsLoading: Boolean = false,
    selectedBottomNav: Int? = null,
    onSelectedBottomNavChange: ((Int) -> Unit)? = null,
    activeOverlay: String? = null,
    onActiveOverlayChange: ((String?) -> Unit)? = null,
    onFetchCallAudio: (suspend (CallLogItem) -> String?)? = null
) {
    var localBottomNav by remember { mutableIntStateOf(2) } // 0=Calls, 1=Messages, 2=Dashboard, 3=Gallery, 4=Remote
    val currentBottomNav = selectedBottomNav ?: localBottomNav
    val updateBottomNav: (Int) -> Unit = onSelectedBottomNavChange ?: { localBottomNav = it }

    var messagingCategory by remember { mutableStateOf("SOCIAL") } // "SOCIAL", "SMS"

    var localOverlay by remember { mutableStateOf<String?>(null) } // "WEB", "CONTACTS"
    val currentOverlay = if (onActiveOverlayChange != null) activeOverlay else localOverlay
    val updateOverlay: (String?) -> Unit = onActiveOverlayChange ?: { localOverlay = it }

    val activeDevice = selectedDevice ?: devices.firstOrNull()

    if (currentOverlay != null) {
        BackHandler { updateOverlay(null) }
    } else if (currentBottomNav != 2) {
        BackHandler { updateBottomNav(2) }
    }

    val smsLogs = remember(recentMessages) {
        recentMessages.filter {
            com.example.x_parentalcontrol.core.model.InstantMessagingAllowlist.isSmsNotification(it)
        }
    }

    val socialLogs = remember(recentMessages) {
        recentMessages.filter {
            com.example.x_parentalcontrol.core.model.InstantMessagingAllowlist.isAllowedInstantMessagingLog(it)
        }
    }

    val unreadSmsCount = remember(smsLogs, lastCheckedSmsTime, currentBottomNav, messagingCategory) {
        if (currentBottomNav == 1 && messagingCategory == "SMS") 0
        else smsLogs.count { it.timestamp > lastCheckedSmsTime }
    }

    val unreadSocialCount = remember(socialLogs, lastCheckedSocialTime, lastCheckedAppTimes, currentBottomNav) {
        if (currentBottomNav == 1) {
            0
        } else {
            socialLogs.count { item ->
                val appLastChecked = lastCheckedAppTimes[item.appName.lowercase()] ?: 0L
                val cutoff = maxOf(lastCheckedSocialTime, appLastChecked)
                item.timestamp > cutoff
            }
        }
    }

    val totalCallCount = remember(callLogs, summaryCounts) {
        if (callLogs.isNotEmpty()) maxOf(callLogs.size, summaryCounts.callLogsCount)
        else if (summaryCounts.isLoaded) summaryCounts.callLogsCount
        else 0
    }
    val unreadCallCount = remember(callLogs, lastCheckedCallTime, currentBottomNav, summaryCounts) {
        when {
            currentBottomNav == 0 -> 0
            summaryCounts.isLoaded -> summaryCounts.unreadCallCount
            lastCheckedCallTime == 0L -> callLogs.size
            else -> callLogs.count { it.timestamp > lastCheckedCallTime }
        }
    }

    val totalPhotoCount = remember(photos, summaryCounts) {
        if (photos.isNotEmpty()) maxOf(photos.size, summaryCounts.photoLogsCount)
        else if (summaryCounts.isLoaded) summaryCounts.photoLogsCount
        else 0
    }
    val unreadPhotoCount = remember(photos, lastCheckedPhotoTime, currentBottomNav, summaryCounts) {
        when {
            currentBottomNav == 3 -> 0
            summaryCounts.isLoaded -> summaryCounts.unreadPhotoCount
            lastCheckedPhotoTime == 0L -> photos.size
            else -> photos.count { it.timestamp > lastCheckedPhotoTime }
        }
    }

    val totalWebCount = remember(websiteLogs, summaryCounts) {
        if (websiteLogs.isNotEmpty()) maxOf(websiteLogs.size, summaryCounts.websiteLogsCount)
        else if (summaryCounts.isLoaded) summaryCounts.websiteLogsCount
        else 0
    }
    val unreadWebCount = remember(websiteLogs, lastCheckedWebTime, currentOverlay, summaryCounts) {
        when {
            currentOverlay == "WEB" -> 0
            summaryCounts.isLoaded -> summaryCounts.unreadWebsiteCount
            lastCheckedWebTime == 0L -> 0
            else -> websiteLogs.count { it.timestamp > lastCheckedWebTime }
        }
    }

    val totalContactCount = remember(contacts, summaryCounts) {
        if (contacts.isNotEmpty()) maxOf(contacts.size, summaryCounts.contactsCount)
        else if (summaryCounts.isLoaded) summaryCounts.contactsCount
        else 0
    }
    val unreadContactCount = remember(contacts, lastCheckedContactTime, currentOverlay, summaryCounts) {
        when {
            currentOverlay == "CONTACTS" -> 0
            summaryCounts.isLoaded -> summaryCounts.unreadContactsCount
            lastCheckedContactTime == 0L -> 0
            else -> contacts.count { it.timestamp > lastCheckedContactTime }
        }
    }

    val totalCommandCount = remember(commands, summaryCounts) {
        if (commands.isNotEmpty()) maxOf(commands.size, summaryCounts.commandsCount)
        else if (summaryCounts.isLoaded) summaryCounts.commandsCount
        else 0
    }

    val blockedApps = remember(currentPolicy?.blockedPackages) {
        PolicyRuleCodec.actualBlockedApps(currentPolicy?.blockedPackages ?: emptyList())
    }
    val blockedDomains = remember(currentPolicy?.blockedPackages) {
        PolicyRuleCodec.blockedDomains(currentPolicy?.blockedPackages ?: emptyList())
    }
    val blockedKeywords = remember(currentPolicy?.blockedPackages) {
        PolicyRuleCodec.blockedKeywords(currentPolicy?.blockedPackages ?: emptyList())
    }
    val isDevicePaused = remember(currentPolicy?.blockedPackages) {
        PolicyRuleCodec.isDevicePaused(currentPolicy?.blockedPackages ?: emptyList())
    }
    val isTamperProtected = remember(currentPolicy?.blockedPackages) {
        PolicyRuleCodec.isTamperProtected(currentPolicy?.blockedPackages ?: emptyList())
    }
    val todayBonusMinutes = remember(currentPolicy?.perAppLimitsMinutes) {
        PolicyRuleCodec.todayBonusMinutes(currentPolicy?.perAppLimitsMinutes ?: emptyMap())
    }
    val dailyLimitMinutes = remember(currentPolicy) {
        if (currentPolicy == null) 0 else PolicyRuleCodec.effectiveDailyLimitMinutes(currentPolicy)
    }
    val usedMinutesToday = usageReport?.totalForegroundMinutes ?: 0

    val navItems = listOf(
        LeapingNavTabItem(
            label = stringResource(id = R.string.nav_calls),
            icon = Icons.Rounded.Call
        ),
        LeapingNavTabItem(
            label = stringResource(id = R.string.nav_messaging),
            icon = Icons.Rounded.ChatBubbleOutline,
            badgeCount = unreadSocialCount
        ),
        LeapingNavTabItem(
            label = stringResource(id = R.string.nav_dashboard),
            icon = Icons.Rounded.GridView
        ),
        LeapingNavTabItem(
            label = stringResource(id = R.string.nav_gallery),
            icon = Icons.Rounded.PhotoLibrary
        ),
        LeapingNavTabItem(
            label = stringResource(id = R.string.nav_remote),
            icon = Icons.Rounded.SettingsRemote
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppDesignTokens.PageBg)
    ) {
        // Active Screen Content (scrolls cleanly behind/above the curved notch)
        when {
            currentOverlay == "WEB" -> {
                WebsiteLogsScreen(
                    websiteLogs = websiteLogs,
                    blockedDomains = blockedDomains,
                    blockedKeywords = blockedKeywords,
                    onToggleBlockDomain = onToggleBlockDomain,
                    onAddBlockedRule = onAddBlockedWebRule,
                    onRemoveBlockedKeyword = onRemoveBlockedKeyword,
                    isLoading = isWebLoading,
                    onBack = { updateOverlay(null) }
                )
            }
            currentOverlay == "CONTACTS" -> {
                ContactsListScreen(
                    contacts = contacts,
                    isLoading = isContactsLoading,
                    onBack = { updateOverlay(null) }
                )
            }
            currentBottomNav == 0 -> {
                CallLogsScreen(
                    callLogs = callLogs,
                    isLoading = isCallsLoading,
                    showTopBar = false,
                    onFetchCallAudio = onFetchCallAudio,
                    onBack = { updateBottomNav(2) }
                )
            }
            currentBottomNav == 1 -> {
                NotificationLogsScreen(
                    notificationLogs = recentMessages,
                    initialCategory = messagingCategory,
                    lastCheckedAppTimes = lastCheckedAppTimes,
                    onCheckApp = onCheckApp,
                    onBack = { updateBottomNav(2) }
                )
            }
            currentBottomNav == 3 -> {
                PhotoGalleryScreen(
                    photos = photos,
                    isLoading = isPhotosLoading,
                    showTopBar = false,
                    family = family,
                    policy = effectivePolicy,
                    onOpenSubscription = onOpenSubscription,
                    onBack = { updateBottomNav(2) }
                )
            }
            currentBottomNav == 4 -> {
                RemoteControlScreen(
                    device = activeDevice ?: ChildDevice(),
                    commandHistory = commands,
                    family = family,
                    policy = effectivePolicy,
                    commandFeedback = commandFeedback,
                    onDismissFeedback = onDismissCommandFeedback,
                    onOpenSubscription = onOpenSubscription,
                    onSendCommand = onSendCommand,
                    showTopBar = false,
                    onBack = { updateBottomNav(2) }
                )
            }
            else -> {
                val context = LocalContext.current
                val localizedPlanLabel = SubscriptionUiFormatter
                    .localizedPlanName(context, effectivePolicy.planId, effectivePolicy.planName)
                val familyId = family?.familyId ?: ""

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(AppDesignTokens.PageBg)
                ) {
                    // Pinned Dark Top App Bar with statusBarsPadding() so header card never clips
                    DashboardTopBar(
                        planLabel = localizedPlanLabel,
                        isPlanExpired = effectivePolicy.isExpired,
                        isExpiringSoon = effectivePolicy.isExpiringSoon,
                        daysRemaining = effectivePolicy.daysRemaining,
                        familyId = familyId,
                        parentEmail = family?.ownerParentEmail ?: "",
                        onOpenSubscription = onOpenSubscription
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = AppDesignTokens.BottomNavScrollClearance
                        ),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // SECTION 1: Flat Device Status Header Card
                        item {
                            ChildProfileStatusCard(
                                devices = devices,
                                selectedDevice = selectedDevice,
                                pendingPairingCount = pendingPairingRequests.size,
                                planId = effectivePolicy.planId,
                                planLabel = localizedPlanLabel,
                                isPlanExpired = effectivePolicy.isExpired,
                                isExpiringSoon = effectivePolicy.isExpiringSoon,
                                daysRemaining = effectivePolicy.daysRemaining,
                                familyId = familyId,
                                parentEmail = family?.ownerParentEmail ?: "",
                                dailyActionsRemaining = SubscriptionConfig.effectiveDailyActionsRemaining(family, effectivePolicy),
                                dailyActionsQuota = effectivePolicy.dailyRemoteActionQuota,
                                onOpenSubscription = onOpenSubscription,
                                onSelectDevice = onSelectDevice,
                                onOpenPairing = onOpenPairing,
                                onOpenSettings = onOpenSettings,
                                onRefresh = onRefresh,
                                showTopBar = false
                            )
                        }

                        // SECTION 2: Activity Monitors Grid (4-column × 2-row glowing glass cards)
                        item {
                            SlateSectionHeader(
                                title = stringResource(id = R.string.activity_monitors),
                                trailingContent = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Sync,
                                            contentDescription = null,
                                            tint = AppDesignTokens.CyanAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(id = R.string.live_sync),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppDesignTokens.CyanAccent,
                                            maxLines = 1
                                        )
                                    }
                                }
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                // Row 1: 4 tiles
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GlowingFeatureTile(
                                        modifier = Modifier.weight(1f),
                                        title = stringResource(id = R.string.sms_messages_tile),
                                        subtitle = stringResource(id = R.string.total_fmt, smsLogs.size),
                                        iconRes = R.drawable.ic_glass_sms,
                                        glowColor = Color(0xFF38BDF8),
                                        iconSize = 46.dp,
                                        tileHeight = 118.dp,
                                        uppercaseTitle = true,
                                        badgeCount = unreadSmsCount,
                                        onClick = {
                                            messagingCategory = "SMS"
                                            onMarkSmsRead()
                                            updateBottomNav(1)
                                        }
                                    )

                                    GlowingFeatureTile(
                                        modifier = Modifier.weight(1f),
                                        title = stringResource(id = R.string.call_logs_tile),
                                        subtitle = stringResource(id = R.string.records_fmt, totalCallCount),
                                        iconRes = R.drawable.ic_glass_calls,
                                        glowColor = Color(0xFF10B981),
                                        iconSize = 46.dp,
                                        tileHeight = 118.dp,
                                        uppercaseTitle = true,
                                        badgeCount = unreadCallCount,
                                        onClick = {
                                            onMarkCallRead()
                                            updateBottomNav(0)
                                        }
                                    )

                                    GlowingFeatureTile(
                                        modifier = Modifier.weight(1f),
                                        title = stringResource(id = R.string.instant_messaging_tile),
                                        subtitle = if (unreadSocialCount > 0) {
                                            "${socialLogs.size} logs · $unreadSocialCount new"
                                        } else {
                                            stringResource(id = R.string.logs_fmt, socialLogs.size)
                                        },
                                        iconRes = R.drawable.ic_glass_im,
                                        glowColor = Color(0xFF8B5CF6),
                                        iconSize = 46.dp,
                                        tileHeight = 118.dp,
                                        uppercaseTitle = true,
                                        badgeCount = unreadSocialCount,
                                        onClick = {
                                            messagingCategory = "SOCIAL"
                                            onMarkSocialRead()
                                            updateBottomNav(1)
                                        }
                                    )

                                    GlowingFeatureTile(
                                        modifier = Modifier.weight(1f),
                                        title = stringResource(id = R.string.pictures_tile),
                                        subtitle = stringResource(id = R.string.items_fmt, totalPhotoCount),
                                        iconRes = R.drawable.ic_glass_pictures,
                                        glowColor = Color(0xFF60A5FA),
                                        iconSize = 46.dp,
                                        tileHeight = 118.dp,
                                        uppercaseTitle = true,
                                        badgeCount = unreadPhotoCount,
                                        onClick = {
                                            onMarkPhotoRead()
                                            updateBottomNav(3)
                                        }
                                    )
                                }

                                // Row 2: 4 tiles
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    GlowingFeatureTile(
                                        modifier = Modifier.weight(1f),
                                        title = stringResource(id = R.string.visited_websites_tile),
                                        subtitle = stringResource(id = R.string.visits_fmt, totalWebCount),
                                        iconRes = R.drawable.ic_glass_web,
                                        glowColor = Color(0xFF38BDF8),
                                        iconSize = 46.dp,
                                        tileHeight = 118.dp,
                                        uppercaseTitle = true,
                                        badgeCount = unreadWebCount,
                                        onClick = {
                                            onMarkWebRead()
                                            updateOverlay("WEB")
                                        }
                                    )

                                    GlowingFeatureTile(
                                        modifier = Modifier.weight(1f),
                                        title = stringResource(id = R.string.contacts_tile),
                                        subtitle = stringResource(id = R.string.saved_fmt, totalContactCount),
                                        iconRes = R.drawable.ic_glass_contacts,
                                        glowColor = Color(0xFFF59E0B),
                                        iconSize = 46.dp,
                                        tileHeight = 118.dp,
                                        uppercaseTitle = true,
                                        badgeCount = unreadContactCount,
                                        onClick = {
                                            onMarkContactRead()
                                            updateOverlay("CONTACTS")
                                        }
                                    )

                                    GlowingFeatureTile(
                                        modifier = Modifier.weight(1f),
                                        title = stringResource(id = R.string.remote_control_tile),
                                        subtitle = if (totalCommandCount > 0) {
                                            "$totalCommandCount actions"
                                        } else {
                                            "Camera & ring"
                                        },
                                        iconRes = R.drawable.ic_glass_remote,
                                        glowColor = Color(0xFF3B82F6),
                                        iconSize = 46.dp,
                                        tileHeight = 118.dp,
                                        uppercaseTitle = true,
                                        onClick = {
                                            updateBottomNav(4)
                                        }
                                    )

                                    GlowingFeatureTile(
                                        modifier = Modifier.weight(1f),
                                        title = stringResource(id = R.string.apps_blocked_tile),
                                        subtitle = if (blockedDomains.isNotEmpty() || blockedKeywords.isNotEmpty()) {
                                            stringResource(id = R.string.web_rules_fmt, blockedDomains.size + blockedKeywords.size)
                                        } else {
                                            stringResource(id = R.string.blocked_count_fmt, blockedApps.size)
                                        },
                                        iconRes = R.drawable.ic_glass_blocked,
                                        glowColor = Color(0xFFEF4444),
                                        iconSize = 46.dp,
                                        tileHeight = 118.dp,
                                        uppercaseTitle = true,
                                        onClick = onOpenAppBlocking
                                    )
                                }
                            }
                        }

                        // SECTION 2.5: Child Time Requests / Tamper Alerts
                        val latestAlert = enforcementEvents.firstOrNull {
                            it.action == "TIME_REQUEST" || it.action == "PERMISSION_REVOKED"
                        }
                        if (latestAlert != null && (System.currentTimeMillis() - latestAlert.timestamp) < 6 * 60 * 60 * 1000L) {
                            item {
                                val isTimeReq = latestAlert.action == "TIME_REQUEST"
                                val alertTint = if (isTimeReq) AppDesignTokens.Primary else AppDesignTokens.Destructive
                                SlateCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(AppDesignTokens.MutedSurface),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (isTimeReq) Icons.Rounded.MoreTime else Icons.Rounded.Warning,
                                                    contentDescription = null,
                                                    tint = alertTint,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = if (isTimeReq) {
                                                        stringResource(id = R.string.extra_time_request)
                                                    } else {
                                                        stringResource(id = R.string.permission_alert)
                                                    },
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = AppDesignTokens.TextPrimary
                                                )
                                                Text(
                                                    text = latestAlert.message,
                                                    fontSize = 12.sp,
                                                    color = AppDesignTokens.TextSecondary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (isTimeReq) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Button(
                                                onClick = { onGrantBonusMinutes(15) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = AppDesignTokens.Primary,
                                                    contentColor = AppDesignTokens.OnPrimary
                                                )
                                            ) {
                                                Text("+15m", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // SECTION 3: Protection Controls (3-column × 2-row glowing glass cards)
                        item {
                            SlateSectionHeader(
                                title = stringResource(id = R.string.protection_controls),
                                trailingContent = {
                                    Text(
                                        text = if (dailyLimitMinutes > 0) {
                                            stringResource(id = R.string.used_hm_fmt, usedMinutesToday / 60, usedMinutesToday % 60)
                                        } else {
                                            stringResource(id = R.string.unlimited)
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AppDesignTokens.TextSecondary
                                    )
                                }
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlowingFeatureTile(
                                    modifier = Modifier.weight(1f),
                                    title = stringResource(id = R.string.screen_time),
                                    subtitle = when {
                                        dailyLimitMinutes <= 0 -> stringResource(id = R.string.unlimited)
                                        todayBonusMinutes > 0 -> "${dailyLimitMinutes / 60}h ${dailyLimitMinutes % 60}m (+${todayBonusMinutes}m)"
                                        else -> "${dailyLimitMinutes / 60}h ${dailyLimitMinutes % 60}m"
                                    },
                                    iconRes = R.drawable.ic_glass_screen_time,
                                    glowColor = Color(0xFF38BDF8),
                                    iconSize = 52.dp,
                                    tileHeight = 126.dp,
                                    titleFontSize = 12.5.sp,
                                    subtitleFontSize = 11.sp,
                                    subtitleColor = AppDesignTokens.TextSecondary,
                                    onClick = onOpenScreenTimeLimits
                                )

                                val scheduleActive = (currentPolicy?.bedtimeSchedule?.enabled == true) ||
                                    (currentPolicy?.schoolTimeSchedule?.enabled == true)
                                GlowingFeatureTile(
                                    modifier = Modifier.weight(1f),
                                    title = stringResource(id = R.string.schedules),
                                    subtitle = if (scheduleActive) stringResource(id = R.string.active) else stringResource(id = R.string.off),
                                    iconRes = R.drawable.ic_glass_schedules,
                                    glowColor = Color(0xFF8B5CF6),
                                    iconSize = 52.dp,
                                    tileHeight = 126.dp,
                                    titleFontSize = 12.5.sp,
                                    subtitleFontSize = 11.sp,
                                    subtitleColor = if (scheduleActive) AppDesignTokens.Success else AppDesignTokens.TextMuted,
                                    onClick = onOpenBedtimeSchedules
                                )

                                GlowingFeatureTile(
                                    modifier = Modifier.weight(1f),
                                    title = stringResource(id = R.string.app_lock),
                                    subtitle = stringResource(id = R.string.blocked_count_fmt, blockedApps.size),
                                    iconRes = R.drawable.ic_glass_app_lock,
                                    glowColor = Color(0xFF2DD4BF),
                                    iconSize = 52.dp,
                                    tileHeight = 126.dp,
                                    titleFontSize = 12.5.sp,
                                    subtitleFontSize = 11.sp,
                                    subtitleColor = if (blockedApps.isNotEmpty()) AppDesignTokens.Warning else AppDesignTokens.TextSecondary,
                                    onClick = onOpenAppBlocking
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                GlowingFeatureTile(
                                    modifier = Modifier.weight(1f),
                                    title = if (isDevicePaused) {
                                        stringResource(id = R.string.resume_phone)
                                    } else {
                                        stringResource(id = R.string.pause_phone)
                                    },
                                    subtitle = if (isDevicePaused) {
                                        stringResource(id = R.string.paused)
                                    } else {
                                        stringResource(id = R.string.active)
                                    },
                                    iconRes = R.drawable.ic_glass_pause,
                                    glowColor = if (isDevicePaused) Color(0xFF38BDF8) else Color(0xFF10B981),
                                    iconSize = 52.dp,
                                    tileHeight = 126.dp,
                                    titleFontSize = 12.5.sp,
                                    subtitleFontSize = 11.sp,
                                    subtitleColor = if (isDevicePaused) AppDesignTokens.Destructive else AppDesignTokens.Success,
                                    onClick = { onTogglePauseDevice(!isDevicePaused) }
                                )

                                GlowingFeatureTile(
                                    modifier = Modifier.weight(1f),
                                    title = stringResource(id = R.string.bonus_time),
                                    subtitle = if (todayBonusMinutes > 0) {
                                        stringResource(id = R.string.bonus_today_fmt, todayBonusMinutes)
                                    } else {
                                        stringResource(id = R.string.tap_plus_15m)
                                    },
                                    iconRes = R.drawable.ic_glass_bonus_time,
                                    glowColor = Color(0xFFF59E0B),
                                    iconSize = 52.dp,
                                    tileHeight = 126.dp,
                                    titleFontSize = 12.5.sp,
                                    subtitleFontSize = 11.sp,
                                    subtitleColor = AppDesignTokens.Warning,
                                    onClick = { onGrantBonusMinutes(15) }
                                )

                                GlowingFeatureTile(
                                    modifier = Modifier.weight(1f),
                                    title = stringResource(id = R.string.tamper_lock),
                                    subtitle = if (isTamperProtected) {
                                        stringResource(id = R.string.guarded)
                                    } else {
                                        stringResource(id = R.string.off)
                                    },
                                    iconRes = R.drawable.ic_glass_tamper_lock,
                                    glowColor = Color(0xFF6366F1),
                                    iconSize = 52.dp,
                                    tileHeight = 126.dp,
                                    titleFontSize = 12.5.sp,
                                    subtitleFontSize = 11.sp,
                                    subtitleColor = if (isTamperProtected) AppDesignTokens.Success else AppDesignTokens.TextMuted,
                                    onClick = { onToggleTamperProtection(!isTamperProtected) }
                                )
                            }
                        }

                        // SECTION 4: Recent Activity Feed (Grouped dark #111827 card with 1dp #1F2937 dividers)
                        item {
                            SlateSectionHeader(
                                title = stringResource(id = R.string.recent_activity),
                                trailingContent = if (recentMessages.isNotEmpty()) {
                                    {
                                        Text(
                                            text = stringResource(id = R.string.events_fmt, recentMessages.size),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = AppDesignTokens.TextSecondary
                                        )
                                    }
                                } else {
                                    null
                                }
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            SlateCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = AppDesignTokens.CardBorder
                            ) {
                                if (recentMessages.isEmpty()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(AppDesignTokens.MutedSurface),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.NotificationsNone,
                                                contentDescription = null,
                                                tint = AppDesignTokens.TextMuted,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = stringResource(id = R.string.no_recent_activity),
                                            fontSize = 13.sp,
                                            color = AppDesignTokens.TextSecondary
                                        )
                                    }
                                } else {
                                    val previewItems = recentMessages.take(5)
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        previewItems.forEachIndexed { index, msg ->
                                            GroupedRecentActivityRow(logItem = msg)
                                            if (index < previewItems.lastIndex) {
                                                HorizontalDivider(
                                                    modifier = Modifier.padding(horizontal = 14.dp),
                                                    thickness = 1.dp,
                                                    color = AppDesignTokens.SubtleDivider
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom Glowing Dark Curved-Notch Leaping-Orb 5-Tab Bottom Navigation Bar
        if (currentOverlay == null) {
            CurvedNotchBottomNavBar(
                items = navItems,
                selectedIndex = currentBottomNav,
                onSelectIndex = { index ->
                    updateOverlay(null)
                    when (index) {
                        0 -> {
                            onMarkCallRead()
                            updateBottomNav(0)
                        }
                        1 -> {
                            messagingCategory = "SOCIAL"
                            onMarkSocialRead()
                            updateBottomNav(1)
                        }
                        2 -> updateBottomNav(2)
                        3 -> {
                            onMarkPhotoRead()
                            updateBottomNav(3)
                        }
                        4 -> updateBottomNav(4)
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun GroupedRecentActivityRow(logItem: NotificationLogItem) {
    val dateStr = remember(logItem.timestamp) {
        SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(logItem.timestamp))
    }
    val (_, brandColor) = remember(logItem.appName, logItem.packageName, logItem.title) {
        getAppBrandMeta(logItem.appName, logItem.packageName, logItem.title)
    }
    val brandKey = remember(logItem.appName, logItem.packageName, logItem.title) {
        resolveSocialBrandKey(logItem.appName, logItem.packageName, logItem.title)
    }
    val cleanedTitle = remember(logItem.title) {
        logItem.title.removePrefix("📩").removePrefix("📥").trim()
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.Top
    ) {
        SocialAppBrandTileIcon(
            appKey = brandKey,
            size = 38.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = logItem.appName.ifBlank { logItem.packageName },
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = brandColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = dateStr,
                    fontSize = 11.sp,
                    color = AppDesignTokens.TextMuted
                )
            }
            if (cleanedTitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = cleanedTitle,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppDesignTokens.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (logItem.text.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = logItem.text,
                    fontSize = 12.5.sp,
                    color = AppDesignTokens.TextSecondary,
                    lineHeight = 17.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
