package com.example.x_parentalcontrol.parent.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MoreTime
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.core.firebase.DashboardSummaryCounts
import androidx.compose.ui.res.stringResource
import com.example.x_parentalcontrol.R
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
import com.example.x_parentalcontrol.ui.components.GuardianStatusPill
import com.example.x_parentalcontrol.ui.theme.CardBorder
import com.example.x_parentalcontrol.ui.theme.DangerRed
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.RefNeonPink
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.SuccessGreen
import com.example.x_parentalcontrol.ui.theme.SurfaceElevated
import com.example.x_parentalcontrol.ui.theme.TextMuted
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary
import com.example.x_parentalcontrol.ui.theme.WarningAmber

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
    onActiveOverlayChange: ((String?) -> Unit)? = null
) {
    var localBottomNav by remember { mutableIntStateOf(0) } // 0=Dashboard, 1=Messaging, 2=Calls, 3=Gallery, 4=Remote
    val currentBottomNav = selectedBottomNav ?: localBottomNav
    val updateBottomNav: (Int) -> Unit = onSelectedBottomNavChange ?: { localBottomNav = it }

    var messagingCategory by remember { mutableStateOf("SOCIAL") } // "SOCIAL", "SMS"

    var localOverlay by remember { mutableStateOf<String?>(null) } // "WEB", "CONTACTS"
    val currentOverlay = if (onActiveOverlayChange != null) activeOverlay else localOverlay
    val updateOverlay: (String?) -> Unit = onActiveOverlayChange ?: { localOverlay = it }

    val activeDevice = selectedDevice ?: devices.firstOrNull()

    // System Back Gesture handling: closes overlay or returns to Dashboard tab
    if (currentOverlay != null) {
        BackHandler { updateOverlay(null) }
    } else if (currentBottomNav != 0) {
        BackHandler { updateBottomNav(0) }
    }

    val smsLogs = remember(recentMessages) {
        recentMessages.filter {
            it.appName.contains("SMS", ignoreCase = true) ||
                    it.packageName.contains("sms", ignoreCase = true) ||
                    it.packageName.contains("messaging", ignoreCase = true) ||
                    it.title.contains("SMS", ignoreCase = true) ||
                    it.title.contains("📩", ignoreCase = true)
        }
    }

    val socialLogs = remember(recentMessages) {
        recentMessages.filter {
            !it.appName.contains("SMS", ignoreCase = true) &&
                    !it.packageName.contains("sms", ignoreCase = true) &&
                    !it.packageName.contains("messaging", ignoreCase = true) &&
                    !it.title.contains("SMS", ignoreCase = true) &&
                    !it.title.contains("📩", ignoreCase = true)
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
            currentBottomNav == 2 -> 0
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
        if (currentPolicy == null) 180 else PolicyRuleCodec.effectiveDailyLimitMinutes(currentPolicy)
    }
    val usedMinutesToday = usageReport?.totalForegroundMinutes ?: 0

    Scaffold(
        containerColor = DarkBackground,
        topBar = {},
        bottomBar = {
            GuardianBottomNavBar(
                selectedIndex = currentBottomNav,
                unreadSocialCount = unreadSocialCount,
                unreadCallCount = unreadCallCount,
                unreadPhotoCount = unreadPhotoCount,
                onSelect = { index ->
                    updateOverlay(null)
                    when (index) {
                        0 -> updateBottomNav(0)
                        1 -> {
                            messagingCategory = "SOCIAL"
                            onMarkSocialRead()
                            updateBottomNav(1)
                        }
                        2 -> {
                            onMarkCallRead()
                            updateBottomNav(2)
                        }
                        3 -> {
                            onMarkPhotoRead()
                            updateBottomNav(3)
                        }
                        4 -> updateBottomNav(4)
                    }
                }
            )
        }
    ) { padding ->
        when {
            currentOverlay == "WEB" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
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
            }
            currentOverlay == "CONTACTS" -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    ContactsListScreen(
                        contacts = contacts,
                        isLoading = isContactsLoading,
                        onBack = { updateOverlay(null) }
                    )
                }
            }
            currentBottomNav == 1 -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    NotificationLogsScreen(
                        notificationLogs = recentMessages,
                        initialCategory = messagingCategory,
                        lastCheckedAppTimes = lastCheckedAppTimes,
                        onCheckApp = onCheckApp,
                        onBack = { updateBottomNav(0) }
                    )
                }
            }
            currentBottomNav == 2 -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    CallLogsScreen(
                        callLogs = callLogs,
                        isLoading = isCallsLoading,
                        showTopBar = false,
                        onBack = { updateBottomNav(0) }
                    )
                }
            }
            currentBottomNav == 3 -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    PhotoGalleryScreen(
                        photos = photos,
                        isLoading = isPhotosLoading,
                        showTopBar = false,
                        onBack = { updateBottomNav(0) }
                    )
                }
            }
            currentBottomNav == 4 -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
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
                        onBack = { updateBottomNav(0) }
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .statusBarsPadding(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // SECTION 1: Child Profile & Device Status Card
                    item {
                        ChildProfileStatusCard(
                            devices = devices,
                            selectedDevice = selectedDevice,
                            pendingPairingCount = pendingPairingRequests.size,
                            planLabel = effectivePolicy.planName.uppercase(),
                            isPlanExpired = effectivePolicy.isExpired,
                            dailyActionsRemaining = SubscriptionConfig.effectiveDailyActionsRemaining(family, effectivePolicy),
                            dailyActionsQuota = effectivePolicy.dailyRemoteActionQuota,
                            onOpenSubscription = onOpenSubscription,
                            onSelectDevice = onSelectDevice,
                            onOpenPairing = onOpenPairing,
                            onOpenSettings = onOpenSettings,
                            onRefresh = onRefresh
                        )
                    }

                    // SECTION 2: Activity Monitors Grid
                    item {
                        SectionHeaderRow(
                            title = stringResource(id = R.string.activity_monitors),
                            trailing = "Live Sync"
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DashboardTileCard(
                                    modifier = Modifier.weight(1f),
                                    accentColor = Color(0xFF0EA5E9),
                                    count = "$unreadSmsCount",
                                    label = stringResource(id = R.string.sms_messages_tile),
                                    subtitle = "${smsLogs.size} total",
                                    icon = Icons.AutoMirrored.Filled.Message,
                                    badgeCount = unreadSmsCount,
                                    onClick = {
                                        messagingCategory = "SMS"
                                        onMarkSmsRead()
                                        updateBottomNav(1)
                                    }
                                )

                                DashboardTileCard(
                                    modifier = Modifier.weight(1f),
                                    accentColor = SecondaryAccent,
                                    count = "$unreadCallCount",
                                    label = stringResource(id = R.string.call_logs_tile),
                                    subtitle = "$totalCallCount records",
                                    icon = Icons.Default.Call,
                                    badgeCount = unreadCallCount,
                                    onClick = {
                                        onMarkCallRead()
                                        updateBottomNav(2)
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DashboardTileCard(
                                    modifier = Modifier.weight(1f),
                                    accentColor = RefNeonPink,
                                    count = "$unreadSocialCount",
                                    label = stringResource(id = R.string.instant_messaging_tile),
                                    subtitle = "${socialLogs.size} logs",
                                    icon = Icons.Default.Forum,
                                    badgeCount = unreadSocialCount,
                                    onClick = {
                                        messagingCategory = "SOCIAL"
                                        onMarkSocialRead()
                                        updateBottomNav(1)
                                    }
                                )

                                DashboardTileCard(
                                    modifier = Modifier.weight(1f),
                                    accentColor = WarningAmber,
                                    count = "$unreadPhotoCount",
                                    label = stringResource(id = R.string.pictures_tile),
                                    subtitle = "$totalPhotoCount items",
                                    icon = Icons.Default.Image,
                                    badgeCount = unreadPhotoCount,
                                    onClick = {
                                        onMarkPhotoRead()
                                        updateBottomNav(3)
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DashboardTileCard(
                                    modifier = Modifier.weight(1f),
                                    accentColor = SuccessGreen,
                                    count = "$unreadWebCount",
                                    label = stringResource(id = R.string.visited_websites_tile),
                                    subtitle = "$totalWebCount visits",
                                    icon = Icons.Default.Language,
                                    badgeCount = unreadWebCount,
                                    onClick = {
                                        onMarkWebRead()
                                        updateOverlay("WEB")
                                    }
                                )

                                DashboardTileCard(
                                    modifier = Modifier.weight(1f),
                                    accentColor = Color(0xFF60A5FA),
                                    count = "$unreadContactCount",
                                    label = stringResource(id = R.string.contacts_tile),
                                    subtitle = "$totalContactCount saved",
                                    icon = Icons.Default.Contacts,
                                    badgeCount = unreadContactCount,
                                    onClick = {
                                        onMarkContactRead()
                                        updateOverlay("CONTACTS")
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DashboardTileCard(
                                    modifier = Modifier.weight(1f),
                                    accentColor = PrimaryAccent,
                                    count = "$totalCommandCount",
                                    label = stringResource(id = R.string.remote_control_tile),
                                    subtitle = "Camera, audio & ring",
                                    icon = Icons.Default.SettingsRemote,
                                    onClick = {
                                        updateBottomNav(4)
                                    }
                                )

                                DashboardTileCard(
                                    modifier = Modifier.weight(1f),
                                    accentColor = DangerRed,
                                    count = "${blockedApps.size}",
                                    label = "Blocked Apps",
                                    subtitle = if (blockedDomains.isNotEmpty() || blockedKeywords.isNotEmpty()) {
                                        "${blockedDomains.size + blockedKeywords.size} web rules"
                                    } else {
                                        "Manage restrictions"
                                    },
                                    icon = Icons.Default.Block,
                                    onClick = onOpenAppBlocking
                                )
                            }
                        }
                    }

                    // SECTION 2.5: Child Time Requests / Tamper Alerts (if any recent)
                    val latestAlert = enforcementEvents.firstOrNull {
                        it.action == "TIME_REQUEST" || it.action == "PERMISSION_REVOKED"
                    }
                    if (latestAlert != null && (System.currentTimeMillis() - latestAlert.timestamp) < 6 * 60 * 60 * 1000L) {
                        item {
                            val isTimeReq = latestAlert.action == "TIME_REQUEST"
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                                border = BorderStroke(
                                    1.dp,
                                    if (isTimeReq) SecondaryAccent.copy(alpha = 0.5f) else DangerRed.copy(alpha = 0.5f)
                                )
                            ) {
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
                                        Icon(
                                            imageVector = if (isTimeReq) Icons.Default.MoreTime else Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = if (isTimeReq) SecondaryAccent else DangerRed,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = if (isTimeReq) "Extra Time Request" else "Permission Alert",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = latestAlert.message,
                                                fontSize = 11.sp,
                                                color = TextSecondary,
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
                                            colors = ButtonDefaults.buttonColors(containerColor = SecondaryAccent)
                                        ) {
                                            Text("+15m", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SECTION 3: Protection & Policy Quick Controls
                    item {
                        SectionHeaderRow(
                            title = "Protection Controls",
                            trailing = if (dailyLimitMinutes > 0) "${usedMinutesToday / 60}h ${usedMinutesToday % 60}m used" else "Unlimited"
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickPolicyChipCard(
                                modifier = Modifier.weight(1f),
                                title = "Screen Time",
                                subtitle = when {
                                    dailyLimitMinutes <= 0 -> "Unlimited"
                                    todayBonusMinutes > 0 -> "${dailyLimitMinutes / 60}h ${dailyLimitMinutes % 60}m (+${todayBonusMinutes}m)"
                                    else -> "${dailyLimitMinutes / 60}h ${dailyLimitMinutes % 60}m"
                                },
                                icon = Icons.Default.Timer,
                                accentColor = SecondaryAccent,
                                onClick = onOpenScreenTimeLimits
                            )

                            val scheduleActive = (currentPolicy?.bedtimeSchedule?.enabled == true) ||
                                (currentPolicy?.schoolTimeSchedule?.enabled == true)
                            QuickPolicyChipCard(
                                modifier = Modifier.weight(1f),
                                title = "Schedules",
                                subtitle = if (scheduleActive) "Active" else "Off",
                                icon = Icons.Default.Nightlight,
                                accentColor = PrimaryAccent,
                                onClick = onOpenBedtimeSchedules
                            )

                            QuickPolicyChipCard(
                                modifier = Modifier.weight(1f),
                                title = "App Lock",
                                subtitle = "${blockedApps.size} blocked",
                                icon = Icons.Default.Block,
                                accentColor = DangerRed,
                                onClick = onOpenAppBlocking
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickPolicyChipCard(
                                modifier = Modifier.weight(1f),
                                title = if (isDevicePaused) "Resume Phone" else "Pause Phone",
                                subtitle = if (isDevicePaused) "Paused" else "Active",
                                icon = if (isDevicePaused) Icons.Default.PlayArrow else Icons.Default.PauseCircle,
                                accentColor = if (isDevicePaused) DangerRed else WarningAmber,
                                onClick = { onTogglePauseDevice(!isDevicePaused) }
                            )

                            QuickPolicyChipCard(
                                modifier = Modifier.weight(1f),
                                title = "Bonus Time",
                                subtitle = if (todayBonusMinutes > 0) "+${todayBonusMinutes}m today" else "Tap +15m",
                                icon = Icons.Default.MoreTime,
                                accentColor = SuccessGreen,
                                onClick = { onGrantBonusMinutes(15) }
                            )

                            QuickPolicyChipCard(
                                modifier = Modifier.weight(1f),
                                title = "Tamper Lock",
                                subtitle = if (isTamperProtected) "Guarded" else "Off",
                                icon = Icons.Default.Security,
                                accentColor = if (isTamperProtected) SuccessGreen else TextSecondary,
                                onClick = { onToggleTamperProtection(!isTamperProtected) }
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onOpenNannyAi),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                            border = BorderStroke(1.dp, SecondaryAccent.copy(alpha = 0.38f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SecondaryAccent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = SecondaryAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "NannyAI Insights",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Live app breakdown, safety summary & free Q&A",
                                            fontSize = 11.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                GuardianStatusPill(text = "OPEN", color = SecondaryAccent)
                            }
                        }
                    }

                    // SECTION 4: Recent Activity Feed
                    item {
                        SectionHeaderRow(
                            title = "Recent Activity",
                            trailing = if (recentMessages.isNotEmpty()) "${recentMessages.size} events" else null
                        )
                    }

                    if (recentMessages.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(SurfaceElevated),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsNone,
                                            contentDescription = null,
                                            tint = TextMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Text(
                                        text = "No messages or calls reported yet. Activity from SMS, calls, and social apps will appear here.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        items(recentMessages.take(5)) { msg ->
                            NotificationLogRow(logItem = msg)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    trailing: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun QuickPolicyChipCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun DashboardTileCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = DarkCardBackground,
    accentColor: Color = backgroundColor,
    count: String,
    label: String,
    subtitle: String = "",
    icon: ImageVector,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(104.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(
            width = 1.dp,
            color = if (badgeCount > 0) accentColor.copy(alpha = 0.5f) else CardBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (badgeCount > 0) {
                    GuardianStatusPill(
                        text = "$badgeCount new",
                        color = accentColor
                    )
                } else {
                    Text(
                        text = count,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextPrimary
                    )
                }
            }

            Column {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun GuardianBottomNavBar(
    selectedIndex: Int,
    unreadSocialCount: Int,
    unreadCallCount: Int,
    unreadPhotoCount: Int,
    onSelect: (Int) -> Unit
) {
    val navItems = listOf(
        Triple(0, stringResource(id = R.string.nav_dashboard), Icons.Default.Dashboard) to 0,
        Triple(1, stringResource(id = R.string.nav_messaging), Icons.Default.Forum) to unreadSocialCount,
        Triple(2, stringResource(id = R.string.nav_calls), Icons.Default.Call) to unreadCallCount,
        Triple(3, stringResource(id = R.string.nav_gallery), Icons.Default.Image) to unreadPhotoCount,
        Triple(4, stringResource(id = R.string.nav_remote), Icons.Default.SettingsRemote) to 0
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = DarkCardBackground,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            navItems.forEach { (meta, badgeCount) ->
                val (index, label, icon) = meta
                val isSelected = selectedIndex == index

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelect(index) }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) PrimaryAccent.copy(alpha = 0.18f) else Color.Transparent
                            )
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BadgedBox(
                            badge = {
                                if (badgeCount > 0) {
                                    Badge(containerColor = DangerRed, contentColor = Color.White) {
                                        Text("$badgeCount", fontSize = 9.sp)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (isSelected) PrimaryAccent else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = label,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) TextPrimary else TextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
