package com.example.x_parentalcontrol.parent.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.x_parentalcontrol.core.model.NotificationLogItem
import com.example.x_parentalcontrol.ui.components.GuardianEmptyState
import com.example.x_parentalcontrol.ui.components.GuardianScreenHeaderCard
import com.example.x_parentalcontrol.ui.components.GuardianSearchField
import com.example.x_parentalcontrol.ui.components.GuardianStatusPill
import com.example.x_parentalcontrol.ui.theme.CardBorder
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.SurfaceElevated
import com.example.x_parentalcontrol.ui.theme.TextMuted
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SocialAppMeta(
    val key: String,
    val name: String,
    val color: Color,
    val icon: ImageVector
)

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
        val pkgLower = item.packageName.lowercase()
        val pkgSegments = pkgLower.split('.')
        val appWords = item.appName.lowercase().split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }

        return keywords.any { kw ->
            val k = kw.lowercase()
            when {
                k.contains('.') -> pkgLower.contains(k)
                k.length <= 4 -> pkgSegments.any { it == k } ||
                    pkgLower.contains("${k}im") ||
                    appWords.any { it == k }
                else -> pkgLower.contains(k) || item.appName.contains(k, ignoreCase = true)
            }
        }
    }

    fun isSmsLog(item: NotificationLogItem): Boolean {
        return item.title.contains("📩") ||
            item.appName.equals("SMS Messages", ignoreCase = true) ||
            matchesApp(item, "sms", "mms", "messaging", "messages")
    }

    val smsLogs = remember(notificationLogs) { notificationLogs.filter { isSmsLog(it) } }
    val facebookLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "facebook", "orca", "katana", "mlite", "messenger") } }
    val whatsappLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "whatsapp") } }
    val hangoutsLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "talk", "dynamite", "hangout", "google chat") } }
    val skypeLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "skype") } }
    val lineLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "line", "linecorp") } }
    val kikLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "kik") } }
    val viberLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "viber") } }
    val tinderLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "tinder") } }
    val snapchatLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "snapchat") } }
    val telegramLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "telegram") } }
    val hikeLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "hike") } }
    val gmailLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "gmail", "com.google.android.gm") } }
    val twitterLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "twitter", "x") } }
    val instagramLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "instagram") } }
    val imoLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "imo", "imoim") } }
    val wechatLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "tencent", "wechat") } }
    val tangoLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "tango") } }
    val youtubeLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "youtube") } }
    val signalLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "securesms", "signal") } }

    val socialLogs = remember(notificationLogs) {
        notificationLogs.filter { !isSmsLog(it) }
    }

    val socialAppsList = remember {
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

    fun getLogsForApp(appKey: String) = when (appKey.uppercase()) {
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

    fun getUnreadCountForApp(appKey: String): Int {
        val lastChecked = lastCheckedAppTimes[appKey.lowercase()] ?: 0L
        return getLogsForApp(appKey).count { it.timestamp > lastChecked }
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
        isSocialHubMode -> "Instant Messaging"
        selectedFilter.isNotBlank() -> "${selectedFilter.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }} Logs"
        else -> "Messages & Social Feed"
    }

    if (isSocialHubMode) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GuardianScreenHeaderCard(
                title = "Instant Messaging",
                subtitle = "${socialAppsList.size} social platforms monitored",
                icon = Icons.Default.Forum,
                accentColor = PrimaryAccent,
                trailingBadge = "${socialLogs.size} logs"
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(socialAppsList, key = { it.key }) { app ->
                    val unread = getUnreadCountForApp(app.key)
                    val totalAppLogs = getLogsForApp(app.key).size

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(86.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                onCheckApp(app.key)
                                selectedFilter = app.key
                            },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (unread > 0) app.color.copy(alpha = 0.65f) else CardBorder
                        )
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
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(app.color.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = app.icon,
                                        contentDescription = app.name,
                                        tint = app.color,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = app.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (unread > 0) "$unread new" else "$totalAppLogs messages",
                                        fontSize = 11.sp,
                                        fontWeight = if (unread > 0) FontWeight.Bold else FontWeight.Normal,
                                        color = if (unread > 0) app.color else TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (unread > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(app.color)
                                )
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
                .background(DarkBackground)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        IconButton(
                            onClick = {
                                if (initialCategory.uppercase() == "SOCIAL") {
                                    selectedFilter = "SOCIAL"
                                } else {
                                    onBack()
                                }
                            },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TextPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = screenTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                GuardianStatusPill(
                    text = "${filteredLogs.size}",
                    color = SecondaryAccent
                )
            }

            GuardianSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search ${selectedFilter.lowercase()} messages..."
            )

            val listState = rememberLazyListState()

            LaunchedEffect(filteredLogs.firstOrNull()?.timestamp, filteredLogs.size) {
                if (filteredLogs.isNotEmpty()) {
                    listState.animateScrollToItem(0)
                }
            }

            if (filteredLogs.isEmpty()) {
                GuardianEmptyState(
                    icon = Icons.Default.Forum,
                    title = "No messages yet",
                    subtitle = "No messages found for ${selectedFilter.lowercase()}.",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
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
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, CardBorder)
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
                    .clip(RoundedCornerShape(12.dp))
                    .background(brandColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = brandIcon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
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
                        color = brandColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                if (logItem.title.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = logItem.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }
                if (logItem.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = logItem.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

fun getAppBrandMeta(appName: String, packageName: String, title: String): Pair<ImageVector, Color> {
    val nameLower = appName.lowercase()
    val pkgLower = packageName.lowercase()
    val pkgSegments = pkgLower.split('.')
    val nameWords = nameLower.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }
    val titleLower = title.lowercase()
    val combined = "$nameLower $pkgLower $titleLower"

    return when {
        nameWords.contains("imo") || pkgSegments.contains("imo") || pkgLower.contains("imoim") -> Pair(SocialBrandIcons.Imo, Color(0xFF1976D2))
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
        nameWords.contains("line") || pkgSegments.contains("line") || pkgLower.contains("linecorp") -> Pair(SocialBrandIcons.WhatsApp, Color(0xFF00C300))
        nameLower.contains("viber") || pkgLower.contains("viber") -> Pair(SocialBrandIcons.Messenger, Color(0xFF7360F2))
        nameLower.contains("signal") || pkgLower.contains("signal") -> Pair(SocialBrandIcons.Messenger, Color(0xFF3A76F0))
        nameLower.contains("wechat") || pkgLower.contains("wechat") -> Pair(SocialBrandIcons.WhatsApp, Color(0xFF07C160))
        combined.contains("phone") || combined.contains("call") || combined.contains("dialer") -> Pair(Icons.Default.Phone, Color(0xFF06B6D4))
        combined.contains("sms") || combined.contains("messaging") || combined.contains("📩") -> Pair(Icons.AutoMirrored.Filled.Message, Color(0xFF0EA5E9))
        combined.contains("gallery") || combined.contains("photo") -> Pair(Icons.Default.Image, Color(0xFFF59E0B))
        else -> Pair(Icons.Default.Notifications, Color(0xFF8B5CF6))
    }
}
