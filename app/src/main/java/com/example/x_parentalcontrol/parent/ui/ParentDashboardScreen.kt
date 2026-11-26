package com.example.x_parentalcontrol.parent.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.core.model.CallLogItem
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.core.model.ContactItem
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.core.model.NotificationLogItem
import com.example.x_parentalcontrol.core.model.PairingRequest
import com.example.x_parentalcontrol.core.model.PhotoLogItem
import com.example.x_parentalcontrol.core.model.RemoteCommand
import com.example.x_parentalcontrol.core.model.UsageReport
import com.example.x_parentalcontrol.core.model.WebsiteLogItem
import com.example.x_parentalcontrol.parent.ui.components.ChildProfileStatusCard
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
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
    onRefresh: () -> Unit
) {
    var selectedBottomNav by remember { mutableStateOf(0) } // 0=Dashboard, 1=Messaging, 2=Calls, 3=Gallery, 4=Remote
    var messagingCategory by remember { mutableStateOf("SOCIAL") } // "SOCIAL", "SMS"
    var activeOverlay by remember { mutableStateOf<String?>(null) } // "WEB", "CONTACTS"
    val activeDevice = selectedDevice ?: devices.firstOrNull()

    // System Back Gesture handling: closes overlay or returns to Dashboard tab
    if (activeOverlay != null) {
        BackHandler { activeOverlay = null }
    } else if (selectedBottomNav != 0) {
        BackHandler { selectedBottomNav = 0 }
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

    val unreadSmsCount = remember(smsLogs, lastCheckedSmsTime) {
        if (lastCheckedSmsTime == 0L) 0 else smsLogs.count { it.timestamp > lastCheckedSmsTime }
    }

    val unreadSocialCount = remember(socialLogs, lastCheckedSocialTime, lastCheckedAppTimes, selectedBottomNav) {
        if (selectedBottomNav == 1 || lastCheckedSocialTime > 0L) {
            0
        } else {
            socialLogs.count { item ->
                val appLastChecked = lastCheckedAppTimes[item.appName.lowercase()] ?: 0L
                if (appLastChecked > 0L) item.timestamp > appLastChecked else false
            }
        }
    }

    val unreadCallCount = remember(callLogs, lastCheckedCallTime, selectedBottomNav) {
        if (selectedBottomNav == 2 || lastCheckedCallTime > 0L) 0 else callLogs.count { it.timestamp > lastCheckedCallTime }
    }

    val unreadPhotoCount = remember(photos, lastCheckedPhotoTime, selectedBottomNav) {
        if (selectedBottomNav == 3 || lastCheckedPhotoTime > 0L) 0 else photos.count { it.timestamp > lastCheckedPhotoTime }
    }

    val unreadWebCount = remember(websiteLogs, lastCheckedWebTime) {
        if (lastCheckedWebTime == 0L) 0 else websiteLogs.count { it.timestamp > lastCheckedWebTime }
    }

    val unreadContactCount = remember(contacts, lastCheckedContactTime) {
        if (lastCheckedContactTime == 0L) 0 else contacts.count { it.timestamp > lastCheckedContactTime }
    }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {},
        bottomBar = {
            NavigationBar(
                containerColor = DarkCardBackground,
                contentColor = TextPrimary
            ) {
                NavigationBarItem(
                    selected = selectedBottomNav == 0,
                    onClick = { selectedBottomNav = 0 },
                    icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                    label = { Text("Dashboard", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PrimaryAccent,
                        selectedTextColor = PrimaryAccent,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary,
                        indicatorColor = DarkBackground
                    )
                )

                NavigationBarItem(
                    selected = selectedBottomNav == 1,
                    onClick = {
                        messagingCategory = "SOCIAL"
                        onMarkSocialRead()
                        selectedBottomNav = 1
                    },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (unreadSocialCount > 0) {
                                    Badge(containerColor = Color.Red, contentColor = Color.White) {
                                        Text("$unreadSocialCount")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Forum, contentDescription = "Messaging")
                        }
                    },
                    label = { Text("Messaging", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PrimaryAccent,
                        selectedTextColor = PrimaryAccent,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary,
                        indicatorColor = DarkBackground
                    )
                )

                NavigationBarItem(
                    selected = selectedBottomNav == 2,
                    onClick = {
                        onMarkCallRead()
                        selectedBottomNav = 2
                    },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (unreadCallCount > 0) {
                                    Badge(containerColor = Color.Red, contentColor = Color.White) {
                                        Text("$unreadCallCount")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Call, contentDescription = "Calls")
                        }
                    },
                    label = { Text("Calls", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PrimaryAccent,
                        selectedTextColor = PrimaryAccent,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary,
                        indicatorColor = DarkBackground
                    )
                )

                NavigationBarItem(
                    selected = selectedBottomNav == 3,
                    onClick = {
                        onMarkPhotoRead()
                        selectedBottomNav = 3
                    },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (unreadPhotoCount > 0) {
                                    Badge(containerColor = Color.Red, contentColor = Color.White) {
                                        Text("$unreadPhotoCount")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Image, contentDescription = "Gallery")
                        }
                    },
                    label = { Text("Gallery", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PrimaryAccent,
                        selectedTextColor = PrimaryAccent,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary,
                        indicatorColor = DarkBackground
                    )
                )

                NavigationBarItem(
                    selected = selectedBottomNav == 4,
                    onClick = {
                        selectedBottomNav = 4
                    },
                    icon = { Icon(Icons.Default.SettingsRemote, contentDescription = "Remote") },
                    label = { Text("Remote", fontSize = 10.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = PrimaryAccent,
                        selectedTextColor = PrimaryAccent,
                        unselectedIconColor = TextSecondary,
                        unselectedTextColor = TextSecondary,
                        indicatorColor = DarkBackground
                    )
                )
            }
        }
    ) { padding ->
        when {
            activeOverlay == "WEB" -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    WebsiteLogsScreen(
                        websiteLogs = websiteLogs,
                        onBack = { activeOverlay = null }
                    )
                }
            }
            activeOverlay == "CONTACTS" -> {
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    ContactsListScreen(
                        contacts = contacts,
                        onBack = { activeOverlay = null }
                    )
                }
            }
            selectedBottomNav == 1 -> {
                // MESSAGING HUB TAB
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    NotificationLogsScreen(
                        notificationLogs = recentMessages,
                        initialCategory = messagingCategory,
                        lastCheckedAppTimes = lastCheckedAppTimes,
                        onCheckApp = onCheckApp,
                        onBack = { selectedBottomNav = 0 }
                    )
                }
            }
            selectedBottomNav == 2 -> {
                // CALLS TAB
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    CallLogsScreen(
                        callLogs = callLogs,
                        showTopBar = false,
                        onBack = { selectedBottomNav = 0 }
                    )
                }
            }
            selectedBottomNav == 3 -> {
                // GALLERY TAB
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    PhotoGalleryScreen(
                        photos = photos,
                        showTopBar = false,
                        onBack = { selectedBottomNav = 0 }
                    )
                }
            }
            selectedBottomNav == 4 -> {
                // REMOTE CONTROL TAB
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    RemoteControlScreen(
                        device = activeDevice ?: ChildDevice(),
                        commandHistory = commands,
                        onSendCommand = onSendCommand,
                        showTopBar = false,
                        onBack = { selectedBottomNav = 0 }
                    )
                }
            }
            else -> {
                // MAIN AUTHENTIC DASHBOARD TAB
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // SECTION 1: Child Profile & Device Status Card
                    item {
                        ChildProfileStatusCard(
                            devices = devices,
                            selectedDevice = selectedDevice,
                            pendingPairingCount = pendingPairingRequests.size,
                            onSelectDevice = onSelectDevice,
                            onOpenSettings = onOpenSettings,
                            onRefresh = onRefresh
                        )
                    }

                    // SECTION 2: Dashboard Category Metric Tiles Grid
                    item {
                        Text(
                            text = "Activity Monitors",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DashboardTileCard(
                                modifier = Modifier.weight(1f),
                                backgroundColor = Color(0xFF17A2B8),
                                count = "$unreadSmsCount",
                                label = "SMS MESSAGES",
                                icon = Icons.AutoMirrored.Filled.Message,
                                onClick = {
                                    messagingCategory = "SMS"
                                    onMarkSmsRead()
                                    selectedBottomNav = 1
                                }
                            )

                            DashboardTileCard(
                                modifier = Modifier.weight(1f),
                                backgroundColor = Color(0xFF00B4D8),
                                count = "$unreadCallCount",
                                label = "CALL LOGS",
                                icon = Icons.Default.Call,
                                onClick = {
                                    onMarkCallRead()
                                    selectedBottomNav = 2
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DashboardTileCard(
                                modifier = Modifier.weight(1f),
                                backgroundColor = Color(0xFFE55353),
                                count = "$unreadSocialCount",
                                label = "INSTANT MESSAGING",
                                icon = Icons.Default.Forum,
                                onClick = {
                                    messagingCategory = "SOCIAL"
                                    onMarkSocialRead()
                                    selectedBottomNav = 1
                                }
                            )

                            DashboardTileCard(
                                modifier = Modifier.weight(1f),
                                backgroundColor = Color(0xFFE5A623),
                                count = "$unreadPhotoCount",
                                label = "PICTURES",
                                icon = Icons.Default.Image,
                                onClick = {
                                    onMarkPhotoRead()
                                    selectedBottomNav = 3
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DashboardTileCard(
                                modifier = Modifier.weight(1f),
                                backgroundColor = Color(0xFF28A745),
                                count = "$unreadWebCount",
                                label = "SITE WEB",
                                icon = Icons.Default.Language,
                                onClick = {
                                    onMarkWebRead()
                                    activeOverlay = "WEB"
                                }
                            )

                            DashboardTileCard(
                                modifier = Modifier.weight(1f),
                                backgroundColor = Color(0xFF4682B4),
                                count = "$unreadContactCount",
                                label = "CONTACTS",
                                icon = Icons.Default.Contacts,
                                onClick = {
                                    onMarkContactRead()
                                    activeOverlay = "CONTACTS"
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DashboardTileCard(
                                modifier = Modifier.weight(1f),
                                backgroundColor = Color(0xFF00A896),
                                count = "COMMANDS",
                                label = "REMOTE CONTROL",
                                icon = Icons.Default.SettingsRemote,
                                onClick = {
                                    selectedBottomNav = 4
                                }
                            )

                            DashboardTileCard(
                                modifier = Modifier.weight(1f),
                                backgroundColor = Color(0xFF20B2AA),
                                count = "${currentPolicy?.blockedPackages?.size ?: 0}",
                                label = "APPS BLOCKED",
                                icon = Icons.Default.Block,
                                onClick = onOpenAppBlocking
                            )
                        }
                    }

                    // SECTION 3: Recent Activity Feed
                    item {
                        Text(
                            text = "Recent Activity Feed",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp)
                        )
                    }

                    if (recentMessages.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = DarkCardBackground)
                            ) {
                                Text(
                                    text = "No messages or calls reported yet. Calls, SMS and social media activity will display here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(16.dp),
                                    color = TextSecondary
                                )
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
fun DashboardTileCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color,
    count: String,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier
            .height(96.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = backgroundColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.25f),
                modifier = Modifier
                    .size(56.dp)
                    .align(Alignment.CenterStart)
            )
            Column(
                modifier = Modifier.align(Alignment.CenterEnd),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = count,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
