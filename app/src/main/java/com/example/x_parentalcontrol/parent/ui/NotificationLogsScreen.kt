package com.example.x_parentalcontrol.parent.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.example.x_parentalcontrol.core.model.NotificationLogItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SocialAppMeta(
    val key: String,
    val name: String,
    val color: Color,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationLogsScreen(
    notificationLogs: List<NotificationLogItem>,
    initialCategory: String = "ALL",
    lastCheckedAppTimes: Map<String, Long> = emptyMap(),
    onCheckApp: (String) -> Unit = {},
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    var selectedFilter by remember(initialCategory) {
        mutableStateOf(if (initialCategory.uppercase() == "SOCIAL") "SOCIAL" else initialCategory.uppercase())
    }

    val isSocialHubMode = initialCategory.uppercase() == "SOCIAL" && selectedFilter.uppercase() == "SOCIAL"
    val isSmsOnlyMode = initialCategory.uppercase() == "SMS"

    fun matchesApp(item: NotificationLogItem, vararg keywords: String): Boolean {
        return keywords.any { kw ->
            item.packageName.contains(kw, ignoreCase = true) ||
                    item.appName.contains(kw, ignoreCase = true) ||
                    item.title.contains(kw, ignoreCase = true)
        }
    }

    val smsLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "SMS", "messaging", "📩") } }
    val facebookLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "facebook", "orca", "katana") } }
    val whatsappLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "whatsapp") } }
    val hangoutsLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "talk", "dynamite", "hangout", "google chat") } }
    val skypeLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "skype") } }
    val lineLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "line") } }
    val kikLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "kik") } }
    val viberLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "viber") } }
    val tinderLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "tinder") } }
    val snapchatLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "snapchat") } }
    val telegramLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "telegram") } }
    val hikeLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "hike") } }
    val gmailLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "gmail", "com.google.android.gm") } }
    val twitterLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "twitter") } }
    val instagramLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "instagram") } }
    val imoLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "imo") } }
    val wechatLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "tencent", "wechat") } }
    val tangoLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "tango") } }
    val youtubeLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "youtube") } }
    val signalLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "securesms", "signal") } }

    val socialLogs = remember(notificationLogs) {
        notificationLogs.filter { !matchesApp(it, "SMS", "messaging", "📩") }
    }

    val socialAppsList = remember<List<SocialAppMeta>> {
        listOf(
            SocialAppMeta("WHATSAPP", "WhatsApp", Color(0xFF25D366), SocialBrandIcons.WhatsApp),
            SocialAppMeta("MESSENGER", "Messenger", Color(0xFF0084FF), SocialBrandIcons.Messenger),
            SocialAppMeta("IMO", "IMO", Color(0xFF1976D2), SocialBrandIcons.Imo),
            SocialAppMeta("INSTAGRAM", "Instagram", Color(0xFFE1306C), SocialBrandIcons.Instagram),
            SocialAppMeta("TELEGRAM", "Telegram", Color(0xFF0088CC), SocialBrandIcons.Telegram),
            SocialAppMeta("SNAPCHAT", "Snapchat", Color(0xFFE5A623), SocialBrandIcons.Snapchat),
            SocialAppMeta("SKYPE", "Skype", Color(0xFF00AFF0), SocialBrandIcons.Skype),
            SocialAppMeta("HANGOUTS", "Google Chat", Color(0xFF34A853), Icons.Default.Forum),
            SocialAppMeta("LINE", "LINE", Color(0xFF00C300), Icons.Default.Forum),
            SocialAppMeta("VIBER", "Viber", Color(0xFF7360F2), Icons.Default.Call),
            SocialAppMeta("SIGNAL", "Signal", Color(0xFF3A76F0), Icons.Default.Lock),
            SocialAppMeta("TWITTER", "Twitter / X", Color(0xFF1DA1F2), SocialBrandIcons.TwitterX),
            SocialAppMeta("GMAIL", "Gmail", Color(0xFFEA4335), SocialBrandIcons.Gmail),
            SocialAppMeta("TINDER", "Tinder", Color(0xFFFD3A73), SocialBrandIcons.Tinder),
            SocialAppMeta("WECHAT", "WeChat", Color(0xFF07C160), Icons.Default.QuestionAnswer),
            SocialAppMeta("YOUTUBE", "YouTube", Color(0xFFFF0000), SocialBrandIcons.YouTube),
            SocialAppMeta("TANGO", "Tango", Color(0xFFFF5722), Icons.Default.VideoCall),
            SocialAppMeta("KIK", "Kik", Color(0xFF53B400), Icons.AutoMirrored.Filled.Message)
        )
    }

    fun getUnreadCountForApp(appKey: String): Int {
        val lastChecked = lastCheckedAppTimes[appKey.lowercase()] ?: 0L
        val appLogs = when (appKey.uppercase()) {
            "WHATSAPP" -> whatsappLogs
            "MESSENGER" -> facebookLogs
            "IMO" -> imoLogs
            "INSTAGRAM" -> instagramLogs
            "TELEGRAM" -> telegramLogs
            "SNAPCHAT" -> snapchatLogs
            "SKYPE" -> skypeLogs
            "HANGOUTS" -> hangoutsLogs
            "LINE" -> lineLogs
            "VIBER" -> viberLogs
            "SIGNAL" -> signalLogs
            "TWITTER" -> twitterLogs
            "GMAIL" -> gmailLogs
            "TINDER" -> tinderLogs
            "WECHAT" -> wechatLogs
            "YOUTUBE" -> youtubeLogs
            "TANGO" -> tangoLogs
            "KIK" -> kikLogs
            else -> emptyList()
        }
        return appLogs.count { it.timestamp > lastChecked }
    }

    val filteredLogs = remember(notificationLogs, searchQuery, selectedFilter) {
        val baseList = when (selectedFilter.uppercase()) {
            "SMS" -> smsLogs
            "FACEBOOK", "MESSENGER" -> facebookLogs
            "WHATSAPP" -> whatsappLogs
            "HANGOUTS" -> hangoutsLogs
            "SKYPE" -> skypeLogs
            "LINE" -> lineLogs
            "KIK" -> kikLogs
            "VIBER" -> viberLogs
            "TINDER" -> tinderLogs
            "SNAPCHAT" -> snapchatLogs
            "TELEGRAM" -> telegramLogs
            "HIKE" -> hikeLogs
            "GMAIL" -> gmailLogs
            "TWITTER" -> twitterLogs
            "INSTAGRAM" -> instagramLogs
            "IMO" -> imoLogs
            "WECHAT" -> wechatLogs
            "TANGO" -> tangoLogs
            "YOUTUBE" -> youtubeLogs
            "SIGNAL" -> signalLogs
            "SOCIAL" -> socialLogs
            else -> notificationLogs
        }

        val list = if (searchQuery.isBlank()) {
            baseList
        } else {
            baseList.filter {
                it.appName.contains(searchQuery, ignoreCase = true) ||
                        it.title.contains(searchQuery, ignoreCase = true) ||
                        it.text.contains(searchQuery, ignoreCase = true) ||
                        it.packageName.contains(searchQuery, ignoreCase = true)
            }
        }
        list.sortedByDescending { it.timestamp }
    }

    val screenTitle = when {
        isSmsOnlyMode -> "SMS Text Messages"
        isSocialHubMode -> "Instant Messaging (Social Media)"
        selectedFilter.isNotBlank() -> "${selectedFilter.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }} Chat Logs"
        else -> "Messages & Social Feed"
    }

    if (isSocialHubMode) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Header Card Matching Dashboard Header
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Instant Messaging",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "19 Social Platforms Monitored",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.Forum,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            // LEVEL 1: Clean Grid of Social Media App Tile Cards with Platform Icons
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                items(socialAppsList, key = { it.key }) { app ->
                    val unread = getUnreadCountForApp(app.key)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .clickable {
                                onCheckApp(app.key)
                                selectedFilter = app.key
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        border = androidx.compose.foundation.BorderStroke(1.dp, app.color.copy(alpha = 0.35f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Circular Icon Container with App Brand Color
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .background(color = app.color, shape = CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = app.icon,
                                        contentDescription = app.name,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "${app.name} ($unread)",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            if (unread > 0) {
                                Badge(
                                    containerColor = Color.Red,
                                    contentColor = Color.White,
                                    modifier = Modifier.align(Alignment.TopEnd)
                                ) {
                                    Text(text = "NEW", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Header with Back Arrow to Level 1
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        if (initialCategory.uppercase() == "SOCIAL") {
                            selectedFilter = "SOCIAL"
                        } else {
                            onBack()
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(screenTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }

            // LEVEL 2: Log Detail View for Selected App
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search ${selectedFilter.lowercase()} messages...", color = com.example.x_parentalcontrol.ui.theme.TextSecondary) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = com.example.x_parentalcontrol.ui.theme.TextSecondary) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                shape = RoundedCornerShape(18.dp),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = com.example.x_parentalcontrol.ui.theme.PrimaryAccent,
                    unfocusedBorderColor = Color(0xFF2A364F),
                    focusedContainerColor = com.example.x_parentalcontrol.ui.theme.DarkCardBackground,
                    unfocusedContainerColor = com.example.x_parentalcontrol.ui.theme.DarkCardBackground,
                    focusedTextColor = com.example.x_parentalcontrol.ui.theme.TextPrimary,
                    unfocusedTextColor = com.example.x_parentalcontrol.ui.theme.TextPrimary
                ),
                singleLine = true
            )

            val listState = rememberLazyListState()

            LaunchedEffect(filteredLogs.firstOrNull()?.timestamp, filteredLogs.size) {
                if (filteredLogs.isNotEmpty()) {
                    listState.animateScrollToItem(0)
                }
            }

            if (filteredLogs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No messages found for ${selectedFilter.lowercase()}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredLogs, key = { it.notificationId }) { item ->
                        NotificationLogRow(logItem = item)
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationLogRow(logItem: NotificationLogItem) {
    val dateStr = remember(logItem.timestamp) {
        SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(logItem.timestamp))
    }

    val (brandIcon, brandColor) = remember(logItem.appName, logItem.packageName, logItem.title) {
        getAppBrandMeta(logItem.appName, logItem.packageName, logItem.title)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(brandColor.copy(alpha = 0.2f), shape = CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = brandIcon,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = brandColor
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = logItem.appName.ifBlank { logItem.packageName },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = brandColor
                    )
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (logItem.title.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = logItem.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (logItem.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = logItem.text,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

fun getAppBrandMeta(appName: String, packageName: String, title: String): Pair<androidx.compose.ui.graphics.vector.ImageVector, androidx.compose.ui.graphics.Color> {
    val nameLower = appName.lowercase()
    val pkgLower = packageName.lowercase()
    val titleLower = title.lowercase()
    val combined = "$nameLower $pkgLower $titleLower"

    return when {
        nameLower.contains("imo") || pkgLower.contains("imo") -> Pair(SocialBrandIcons.Imo, Color(0xFF1976D2))
        nameLower.contains("telegram") || pkgLower.contains("telegram") -> Pair(SocialBrandIcons.Telegram, Color(0xFF0088CC))
        nameLower.contains("whatsapp") || pkgLower.contains("whatsapp") -> Pair(SocialBrandIcons.WhatsApp, Color(0xFF25D366))
        nameLower.contains("messenger") || pkgLower.contains("orca") -> Pair(SocialBrandIcons.Messenger, Color(0xFF0084FF))
        nameLower.contains("youtube") || pkgLower.contains("youtube") -> Pair(SocialBrandIcons.YouTube, Color(0xFFFF0000))
        nameLower.contains("instagram") || pkgLower.contains("instagram") -> Pair(SocialBrandIcons.Instagram, Color(0xFFE1306C))
        nameLower.contains("snapchat") || pkgLower.contains("snapchat") -> Pair(SocialBrandIcons.Snapchat, Color(0xFFE5A623))
        nameLower.contains("skype") || pkgLower.contains("skype") -> Pair(SocialBrandIcons.Skype, Color(0xFF00AFF0))
        nameLower.contains("gmail") || pkgLower.contains("android.gm") -> Pair(SocialBrandIcons.Gmail, Color(0xFFEA4335))
        nameLower.contains("twitter") || pkgLower.contains("twitter") -> Pair(SocialBrandIcons.TwitterX, Color(0xFF1DA1F2))
        nameLower.contains("tinder") || pkgLower.contains("tinder") -> Pair(SocialBrandIcons.Tinder, Color(0xFFFD3A73))
        nameLower.contains("hangouts") || nameLower.contains("google chat") || pkgLower.contains("hangouts") -> Pair(SocialBrandIcons.Messenger, Color(0xFF34A853))
        nameLower.contains("line") || pkgLower.contains("line") -> Pair(SocialBrandIcons.WhatsApp, Color(0xFF00C300))
        nameLower.contains("viber") || pkgLower.contains("viber") -> Pair(SocialBrandIcons.Messenger, Color(0xFF7360F2))
        nameLower.contains("signal") || pkgLower.contains("signal") -> Pair(SocialBrandIcons.Messenger, Color(0xFF3A76F0))
        nameLower.contains("wechat") || pkgLower.contains("wechat") -> Pair(SocialBrandIcons.WhatsApp, Color(0xFF07C160))
        combined.contains("phone") || combined.contains("call") || combined.contains("dialer") -> Pair(Icons.Default.Phone, Color(0xFF00B4D8))
        combined.contains("sms") || combined.contains("messaging") || combined.contains("📩") -> Pair(Icons.AutoMirrored.Filled.Message, Color(0xFF17A2B8))
        combined.contains("gallery") || combined.contains("photo") -> Pair(Icons.Default.Image, Color(0xFFE5A623))
        else -> Pair(Icons.Default.Notifications, Color(0xFF8B70FF))
    }
}
