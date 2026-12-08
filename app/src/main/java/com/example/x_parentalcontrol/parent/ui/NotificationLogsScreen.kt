package com.example.x_parentalcontrol.parent.ui

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QuestionAnswer
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.model.NotificationLogItem
import com.example.x_parentalcontrol.ui.components.GuardianEmptyState
import com.example.x_parentalcontrol.ui.components.GuardianSearchField
import com.example.x_parentalcontrol.ui.theme.AppDesignTokens
import com.example.x_parentalcontrol.ui.theme.SlateCard
import com.example.x_parentalcontrol.ui.theme.SlateStatusBadge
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
    var hubSearchQuery by remember { mutableStateOf("") }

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
    val telegramLogs = remember(notificationLogs) {
        notificationLogs.filter {
            it.packageName.contains("telegram", ignoreCase = true) ||
            it.appName.contains("Telegram", ignoreCase = true)
        }
    }
    val facebookLogs = remember(notificationLogs) {
        notificationLogs.filter {
            !it.packageName.contains("telegram", ignoreCase = true) &&
            (it.packageName.contains("facebook.orca", ignoreCase = true) ||
             it.packageName.contains("facebook.mlite", ignoreCase = true) ||
             it.packageName.contains("facebook.katana", ignoreCase = true) ||
             (it.appName.contains("Messenger", ignoreCase = true) && !it.appName.contains("Telegram", ignoreCase = true)))
        }
    }
    val whatsappLogs = remember(notificationLogs) {
        notificationLogs.filter {
            it.packageName.contains("whatsapp", ignoreCase = true) ||
            it.appName.contains("WhatsApp", ignoreCase = true)
        }
    }
    val hangoutsLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "talk", "dynamite", "hangout", "google chat") } }
    val skypeLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "skype") } }
    val lineLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "line", "linecorp") } }
    val kikLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "kik") } }
    val viberLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "viber") } }
    val tinderLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "tinder") } }
    val snapchatLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "snapchat") } }
    val hikeLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "hike") } }
    val gmailLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "gmail", "com.google.android.gm") } }
    val twitterLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "twitter", "x") } }
    val instagramLogs = remember(notificationLogs) {
        notificationLogs.filter {
            it.packageName.contains("instagram", ignoreCase = true) ||
            it.appName.contains("Instagram", ignoreCase = true)
        }
    }
    val imoLogs = remember(notificationLogs) {
        notificationLogs.filter {
            it.packageName.contains("imo", ignoreCase = true) ||
            it.appName.contains("IMO", ignoreCase = true)
        }
    }
    val wechatLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "tencent", "wechat") } }
    val tangoLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "tango") } }
    val signalLogs = remember(notificationLogs) { notificationLogs.filter { matchesApp(it, "securesms", "signal") } }

    val socialLogs = remember(notificationLogs) {
        notificationLogs.filter {
            com.example.x_parentalcontrol.core.model.InstantMessagingAllowlist.isAllowedInstantMessagingLog(it)
        }
    }

    val socialAppsList = remember {
        listOf(
            SocialAppMeta("WHATSAPP", "WhatsApp", Color(0xFF16A34A), SocialBrandIcons.WhatsApp),
            SocialAppMeta("MESSENGER", "Messenger", Color(0xFF0084FF), SocialBrandIcons.Messenger),
            SocialAppMeta("IMO", "IMO", Color(0xFF1976D2), SocialBrandIcons.Imo),
            SocialAppMeta("INSTAGRAM", "Instagram", Color(0xFFE1306C), SocialBrandIcons.Instagram),
            SocialAppMeta("TELEGRAM", "Telegram", Color(0xFF0088CC), SocialBrandIcons.Telegram),
            SocialAppMeta("SNAPCHAT", "Snapchat", Color(0xFFD97706), SocialBrandIcons.Snapchat),
            SocialAppMeta("SKYPE", "Skype", Color(0xFF0284C7), SocialBrandIcons.Skype),
            SocialAppMeta("HANGOUTS", "Google Chat", Color(0xFF16A34A), Icons.Rounded.Forum),
            SocialAppMeta("LINE", "LINE", Color(0xFF059669), Icons.Rounded.Forum),
            SocialAppMeta("VIBER", "Viber", Color(0xFF7360F2), Icons.Rounded.Call),
            SocialAppMeta("SIGNAL", "Signal", Color(0xFF3A76F0), Icons.Rounded.Lock),
            SocialAppMeta("TWITTER", "Twitter / X", Color(0xFF0EA5E9), SocialBrandIcons.TwitterX),
            SocialAppMeta("GMAIL", "Gmail", Color(0xFFEA4335), SocialBrandIcons.Gmail),
            SocialAppMeta("TINDER", "Tinder", Color(0xFFFD3A73), SocialBrandIcons.Tinder),
            SocialAppMeta("WECHAT", "WeChat", Color(0xFF07C160), Icons.Rounded.QuestionAnswer),
            SocialAppMeta("TANGO", "Tango", Color(0xFFEA580C), Icons.Rounded.VideoCall),
            SocialAppMeta("KIK", "Kik", Color(0xFF53B400), Icons.Rounded.Sms)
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
        "TANGO" -> tangoLogs
        "KIK" -> kikLogs
        else -> emptyList()
    }

    fun getUnreadCountForApp(appKey: String): Int {
        val lastChecked = lastCheckedAppTimes[appKey.lowercase()] ?: 0L
        return getLogsForApp(appKey).count { it.timestamp > lastChecked }
    }

    val displayedSocialApps = remember(socialAppsList, notificationLogs, lastCheckedAppTimes, hubSearchQuery) {
        socialAppsList
            .mapIndexed { index, app ->
                val total = getLogsForApp(app.key).size
                val unread = getUnreadCountForApp(app.key)
                Triple(app, total, unread) to index
            }
            .filter { (triple, _) ->
                val (app, _, _) = triple
                hubSearchQuery.isBlank() ||
                    app.name.contains(hubSearchQuery, ignoreCase = true) ||
                    app.key.contains(hubSearchQuery, ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<Pair<Triple<SocialAppMeta, Int, Int>, Int>> { it.first.third > 0 }
                    .thenByDescending { it.first.second > 0 }
                    .thenByDescending { it.first.second }
                    .thenBy { it.second }
            )
            .map { it.first }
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
        isSmsOnlyMode -> stringResource(id = R.string.sms_text_messages)
        isSocialHubMode -> stringResource(id = R.string.instant_messaging_tile)
        selectedFilter.isNotBlank() -> "${selectedFilter.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }} Logs"
        else -> stringResource(id = R.string.messages_social_feed)
    }

    if (isSocialHubMode) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppDesignTokens.PageBg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Compact Screen Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.instant_messaging_tile),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppDesignTokens.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(id = R.string.platforms_monitored_fmt, socialAppsList.size),
                        fontSize = 13.sp,
                        color = AppDesignTokens.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                SlateStatusBadge(
                    text = stringResource(id = R.string.logs_fmt, socialLogs.size),
                    textColor = AppDesignTokens.Primary,
                    backgroundColor = AppDesignTokens.PrimaryBg
                )
            }

            // Dark Search Input
            GuardianSearchField(
                query = hubSearchQuery,
                onQueryChange = { hubSearchQuery = it },
                placeholder = "Search platforms..."
            )

            if (displayedSocialApps.isEmpty()) {
                GuardianEmptyState(
                    icon = Icons.Rounded.Forum,
                    title = stringResource(id = R.string.no_messages_yet),
                    subtitle = "No matching platforms found.",
                    accentColor = AppDesignTokens.Primary,
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = AppDesignTokens.BottomNavScrollClearance)
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = AppDesignTokens.BottomNavScrollClearance),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    items(displayedSocialApps, key = { it.first.key }) { (app, totalAppLogs, unread) ->
                        SlateCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(122.dp),
                            cornerRadius = 14.dp,
                            onClick = {
                                onCheckApp(app.key)
                                selectedFilter = app.key
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    SocialAppBrandTileIcon(
                                        appKey = app.key,
                                        size = 46.dp
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = app.name,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AppDesignTokens.TextPrimary,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    if (unread > 0) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = AppDesignTokens.WarningBg
                                        ) {
                                            Text(
                                                text = stringResource(id = R.string.new_badge_fmt, unread),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = AppDesignTokens.Warning,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = stringResource(id = R.string.messages_count_fmt, totalAppLogs),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = if (totalAppLogs > 0) {
                                                AppDesignTokens.TextSecondary
                                            } else {
                                                AppDesignTokens.TextMuted
                                            },
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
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
                .background(AppDesignTokens.PageBg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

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
                        color = AppDesignTokens.MutedSurface,
                        border = BorderStroke(1.dp, AppDesignTokens.CardBorder)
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
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(id = R.string.back),
                                tint = AppDesignTokens.TextPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = screenTitle,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppDesignTokens.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                SlateStatusBadge(
                    text = "${filteredLogs.size}",
                    textColor = AppDesignTokens.Primary,
                    backgroundColor = AppDesignTokens.PrimaryBg
                )
            }

            GuardianSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = stringResource(id = R.string.search_messages_hint, selectedFilter.lowercase())
            )

            val listState = rememberLazyListState()

            LaunchedEffect(filteredLogs.firstOrNull()?.timestamp, filteredLogs.size) {
                if (filteredLogs.isNotEmpty()) {
                    listState.animateScrollToItem(0)
                }
            }

            if (filteredLogs.isEmpty()) {
                GuardianEmptyState(
                    icon = Icons.Rounded.Forum,
                    title = stringResource(id = R.string.no_messages_yet),
                    subtitle = stringResource(id = R.string.no_messages_for_filter_fmt, selectedFilter.lowercase()),
                    accentColor = AppDesignTokens.Primary,
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = AppDesignTokens.BottomNavScrollClearance)
                )
            } else {
                LazyColumn(
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = AppDesignTokens.BottomNavScrollClearance),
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

    val (_, brandColor) = remember(logItem.appName, logItem.packageName, logItem.title) {
        getAppBrandMeta(logItem.appName, logItem.packageName, logItem.title)
    }

    val brandKey = remember(logItem.appName, logItem.packageName, logItem.title) {
        resolveSocialBrandKey(logItem.appName, logItem.packageName, logItem.title)
    }

    val cleanedTitle = remember(logItem.title) {
        logItem.title.removePrefix("📩").trim()
    }

    SlateCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            SocialAppBrandTileIcon(
                appKey = brandKey,
                size = 40.dp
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
                        fontSize = 13.sp,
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
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = cleanedTitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AppDesignTokens.TextPrimary
                    )
                }
                if (logItem.text.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = logItem.text,
                        fontSize = 13.sp,
                        color = AppDesignTokens.TextSecondary,
                        lineHeight = 18.sp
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
        nameLower.contains("whatsapp") || pkgLower.contains("whatsapp") -> Pair(SocialBrandIcons.WhatsApp, Color(0xFF16A34A))
        nameLower.contains("messenger") || pkgLower.contains("orca") -> Pair(SocialBrandIcons.Messenger, Color(0xFF0084FF))
        nameLower.contains("youtube") || pkgLower.contains("youtube") -> Pair(SocialBrandIcons.YouTube, Color(0xFFDC2626))
        nameLower.contains("instagram") || pkgLower.contains("instagram") -> Pair(SocialBrandIcons.Instagram, Color(0xFFE1306C))
        nameLower.contains("snapchat") || pkgLower.contains("snapchat") -> Pair(SocialBrandIcons.Snapchat, Color(0xFFD97706))
        nameLower.contains("skype") || pkgLower.contains("skype") -> Pair(SocialBrandIcons.Skype, Color(0xFF0284C7))
        nameLower.contains("gmail") || pkgLower.contains("android.gm") -> Pair(SocialBrandIcons.Gmail, Color(0xFFEA4335))
        nameLower.contains("twitter") || pkgLower.contains("twitter") -> Pair(SocialBrandIcons.TwitterX, Color(0xFF0EA5E9))
        nameLower.contains("tinder") || pkgLower.contains("tinder") -> Pair(SocialBrandIcons.Tinder, Color(0xFFFD3A73))
        nameLower.contains("hangouts") || nameLower.contains("google chat") || pkgLower.contains("hangouts") -> Pair(SocialBrandIcons.Messenger, Color(0xFF16A34A))
        nameWords.contains("line") || pkgSegments.contains("line") || pkgLower.contains("linecorp") -> Pair(SocialBrandIcons.WhatsApp, Color(0xFF059669))
        nameLower.contains("viber") || pkgLower.contains("viber") -> Pair(SocialBrandIcons.Messenger, Color(0xFF7360F2))
        nameLower.contains("signal") || pkgLower.contains("signal") -> Pair(SocialBrandIcons.Messenger, Color(0xFF3A76F0))
        nameLower.contains("wechat") || pkgLower.contains("wechat") -> Pair(SocialBrandIcons.WhatsApp, Color(0xFF07C160))
        combined.contains("phone") || combined.contains("call") || combined.contains("dialer") -> Pair(Icons.Rounded.Call, Color(0xFF3B82F6))
        combined.contains("sms") || combined.contains("messaging") || combined.contains("📩") -> Pair(Icons.Rounded.Sms, Color(0xFF3B82F6))
        combined.contains("gallery") || combined.contains("photo") -> Pair(Icons.Rounded.PhotoLibrary, Color(0xFFF59E0B))
        else -> Pair(Icons.Rounded.Notifications, Color(0xFF3B82F6))
    }
}
