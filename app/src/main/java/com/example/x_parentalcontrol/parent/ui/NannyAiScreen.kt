package com.example.x_parentalcontrol.parent.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.core.model.AppInventoryItem
import com.example.x_parentalcontrol.core.model.CallLogItem
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.core.model.NotificationLogItem
import com.example.x_parentalcontrol.core.model.PolicyRuleCodec
import com.example.x_parentalcontrol.core.model.UsageReport
import com.example.x_parentalcontrol.core.model.WebsiteLogItem
import com.example.x_parentalcontrol.parent.ui.components.DailyUsage
import com.example.x_parentalcontrol.parent.ui.components.WeeklyScreenTimeBarChart
import com.example.x_parentalcontrol.ui.theme.CardBorder
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.SuccessGreen
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ChatMessage(
    val id: String,
    val text: String,
    val isUser: Boolean,
    val timestamp: String = "",
    val showChart: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NannyAiScreen(
    device: ChildDevice?,
    policy: DevicePolicy? = null,
    usageReport: UsageReport?,
    appInventory: List<AppInventoryItem> = emptyList(),
    recentMessages: List<NotificationLogItem> = emptyList(),
    websiteLogs: List<WebsiteLogItem> = emptyList(),
    callLogs: List<CallLogItem> = emptyList(),
    onBack: () -> Unit
) {
    var userPrompt by remember { mutableStateOf("") }
    val childName = device?.deviceName?.ifBlank { "Child Device" } ?: "Child Device"
    val nowTimeStr = remember {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
    }

    val chartData = remember(usageReport, appInventory) {
        val topEntries = (usageReport?.appUsageMinutes ?: emptyMap())
            .entries
            .sortedByDescending { it.value }
            .take(5)
        if (topEntries.isNotEmpty()) {
            val totalMins = usageReport?.totalForegroundMinutes ?: topEntries.sumOf { it.value }
            val appNameByPkg = appInventory.associate { it.packageName to it.appName }
            val bars = topEntries.mapIndexed { idx, (pkg, mins) ->
                val rawName = appNameByPkg[pkg] ?: pkg.substringAfterLast('.')
                val shortLabel = rawName.take(6)
                DailyUsage(dayLabel = shortLabel, minutes = mins, isToday = idx == 0)
            }.toMutableList()
            bars.add(DailyUsage(dayLabel = "Total", minutes = totalMins, isToday = true))
            bars
        } else {
            val todayTotal = usageReport?.totalForegroundMinutes ?: 0
            listOf(DailyUsage(dayLabel = "Today", minutes = todayTotal, isToday = true))
        }
    }

    val initialSummary = remember(device, policy, usageReport, appInventory, recentMessages, websiteLogs, callLogs) {
        buildLiveSummaryText(
            childName = childName,
            device = device,
            policy = policy,
            usageReport = usageReport,
            appInventory = appInventory,
            recentMessages = recentMessages,
            websiteLogs = websiteLogs,
            callLogs = callLogs
        )
    }

    val messages = remember(device?.deviceId) {
        mutableStateListOf(
            ChatMessage(
                id = "intro",
                text = initialSummary,
                isUser = false,
                timestamp = nowTimeStr,
                showChart = true
            )
        )
    }

    val quickPrompts = listOf(
        "Top used apps today",
        "Check websites & safety",
        "Recommend limits",
        "Battery & protection status"
    )

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DarkBackground,
                    titleContentColor = TextPrimary
                ),
                title = { Text("NannyAI Insights (On-Device)", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkBackground)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPrompts.forEach { suggestion ->
                        AssistChip(
                            onClick = {
                                val t = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
                                messages.add(ChatMessage("u_${System.currentTimeMillis()}", suggestion, isUser = true, timestamp = t))
                                val reply = generateNannyAiResponse(
                                    prompt = suggestion,
                                    childName = childName,
                                    device = device,
                                    policy = policy,
                                    usageReport = usageReport,
                                    appInventory = appInventory,
                                    recentMessages = recentMessages,
                                    websiteLogs = websiteLogs,
                                    callLogs = callLogs
                                )
                                messages.add(ChatMessage("a_${System.currentTimeMillis() + 1}", reply, isUser = false, timestamp = t))
                            },
                            label = { Text(suggestion, fontSize = 11.sp, color = TextPrimary) },
                            colors = AssistChipDefaults.assistChipColors(containerColor = DarkCardBackground),
                            border = BorderStroke(1.dp, CardBorder)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = userPrompt,
                        onValueChange = { userPrompt = it },
                        placeholder = { Text("Ask about $childName's activity...", color = TextSecondary) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SecondaryAccent,
                            unfocusedBorderColor = CardBorder,
                            focusedContainerColor = DarkCardBackground,
                            unfocusedContainerColor = DarkCardBackground,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = {
                            if (userPrompt.isNotBlank()) {
                                val prompt = userPrompt.trim()
                                val t = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
                                messages.add(ChatMessage("u_${System.currentTimeMillis()}", prompt, isUser = true, timestamp = t))
                                userPrompt = ""

                                val aiResponse = generateNannyAiResponse(
                                    prompt = prompt,
                                    childName = childName,
                                    device = device,
                                    policy = policy,
                                    usageReport = usageReport,
                                    appInventory = appInventory,
                                    recentMessages = recentMessages,
                                    websiteLogs = websiteLogs,
                                    callLogs = callLogs
                                )
                                messages.add(ChatMessage("a_${System.currentTimeMillis() + 1}", aiResponse, isUser = false, timestamp = t))
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .background(SuccessGreen, shape = CircleShape)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Color.White)
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                if (msg.isUser) {
                    UserChatBubble(msg = msg)
                } else {
                    AiChatBubble(msg = msg, chartData = chartData)
                }
            }
        }
    }
}

@Composable
fun UserChatBubble(msg: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Card(
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
            colors = CardDefaults.cardColors(containerColor = PrimaryAccent)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(text = msg.text, fontSize = 14.sp, color = Color.White)
                if (msg.timestamp.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = msg.timestamp,
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}

@Composable
fun AiChatBubble(msg: ChatMessage, chartData: List<DailyUsage>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(SecondaryAccent.copy(alpha = 0.2f), shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = SecondaryAccent, modifier = Modifier.size(18.dp))
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Card(
                shape = RoundedCornerShape(topStart = 4.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(text = msg.text, fontSize = 14.sp, color = TextPrimary, lineHeight = 20.sp)

                    if (msg.showChart) {
                        Spacer(modifier = Modifier.height(12.dp))
                        WeeklyScreenTimeBarChart(
                            weeklyData = chartData,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (msg.timestamp.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = msg.timestamp,
                            fontSize = 10.sp,
                            color = TextSecondary,
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }
            }
        }
    }
}

private fun formatMinutes(mins: Int): String = "${mins / 60}h ${mins % 60}m"

private fun buildLiveSummaryText(
    childName: String,
    device: ChildDevice?,
    policy: DevicePolicy?,
    usageReport: UsageReport?,
    appInventory: List<AppInventoryItem>,
    recentMessages: List<NotificationLogItem>,
    websiteLogs: List<WebsiteLogItem>,
    callLogs: List<CallLogItem>
): String {
    val usedMins = usageReport?.totalForegroundMinutes ?: 0
    val effectiveLimit = PolicyRuleCodec.effectiveDailyLimitMinutes(policy)
    val appNameByPkg = appInventory.associate { it.packageName to it.appName }
    val topApp = (usageReport?.appUsageMinutes ?: emptyMap())
        .entries
        .maxByOrNull { it.value }
        ?.let { (pkg, m) -> "${appNameByPkg[pkg] ?: pkg.substringAfterLast('.')} (${formatMinutes(m)})" }

    val limitNote = if (effectiveLimit > 0) {
        "Daily limit is ${formatMinutes(effectiveLimit)} (${((usedMins * 100f) / effectiveLimit).toInt().coerceAtMost(100)}% used)."
    } else {
        "Daily limit is currently Unlimited."
    }

    val topLine = if (topApp != null) "Top app today: $topApp." else "No app usage breakdown synced yet today."
    return "Live Summary for $childName:\n• Screen time today: ${formatMinutes(usedMins)}. $limitNote\n• $topLine\n• Logged activity: ${recentMessages.size} message(s), ${websiteLogs.size} website(s), ${callLogs.size} call(s)."
}

private fun generateNannyAiResponse(
    prompt: String,
    childName: String,
    device: ChildDevice?,
    policy: DevicePolicy?,
    usageReport: UsageReport?,
    appInventory: List<AppInventoryItem>,
    recentMessages: List<NotificationLogItem>,
    websiteLogs: List<WebsiteLogItem>,
    callLogs: List<CallLogItem>
): String {
    val lower = prompt.lowercase(Locale.US)
    val usedMins = usageReport?.totalForegroundMinutes ?: 0
    val appNameByPkg = appInventory.associate { it.packageName to it.appName }
    val topApps = (usageReport?.appUsageMinutes ?: emptyMap())
        .entries
        .sortedByDescending { it.value }
        .take(3)
        .map { (pkg, mins) -> "${appNameByPkg[pkg] ?: pkg.substringAfterLast('.')} (${formatMinutes(mins)})" }

    return when {
        lower.contains("top") || lower.contains("app") || lower.contains("social") || lower.contains("screen") -> {
            if (topApps.isEmpty()) {
                "$childName has ${formatMinutes(usedMins)} total screen time today. No individual app stats are available yet—make sure Usage Access is enabled on the child phone."
            } else {
                "Top apps on $childName today:\n• " + topApps.joinToString("\n• ") +
                    "\nTotal today: ${formatMinutes(usedMins)}."
            }
        }
        lower.contains("web") || lower.contains("site") || lower.contains("safe") -> {
            val domains = websiteLogs.groupBy { it.domain.ifBlank { "unknown" } }
                .entries.sortedByDescending { it.value.size }.take(3)
                .joinToString(", ") { "${it.key} (${it.value.size}x)" }
            val blockedDomains = PolicyRuleCodec.blockedDomains(policy?.blockedPackages ?: emptyList())
            val blockedKws = PolicyRuleCodec.blockedKeywords(policy?.blockedPackages ?: emptyList())
            val historyLine = if (domains.isBlank()) "No browser visits recorded in the loaded log." else "Top visited domains: $domains."
            "$historyLine\nActive Safe Browsing rules: ${blockedDomains.size} blocked domain(s), ${blockedKws.size} keyword filter(s). You can block any site directly inside Visited Websites."
        }
        lower.contains("limit") || lower.contains("recommend") || lower.contains("bedtime") || lower.contains("time") -> {
            val effectiveLimit = PolicyRuleCodec.effectiveDailyLimitMinutes(policy)
            val bedtimeOn = policy?.bedtimeSchedule?.enabled == true
            val tamperOn = PolicyRuleCodec.isTamperProtected(policy?.blockedPackages ?: emptyList())
            val recs = mutableListOf<String>()
            if (effectiveLimit <= 0 || effectiveLimit > 240) {
                recs.add("Consider capping daily screen time around 2h–3h (currently ${if (effectiveLimit > 0) formatMinutes(effectiveLimit) else "Unlimited"}). ")
            } else {
                recs.add("Daily limit is well-configured at ${formatMinutes(effectiveLimit)} (${formatMinutes(usedMins)} used today).")
            }
            if (!bedtimeOn) recs.add("Enable Bedtime Schedule (e.g. 9:00 PM–7:00 AM) to stop late-night browsing.")
            if (!tamperOn) recs.add("Turn on Anti-Tamper Lock on the dashboard so settings/uninstall pages are guarded.")
            recs.joinToString("\n• ", prefix = "Recommendations for $childName:\n• ")
        }
        lower.contains("battery") || lower.contains("status") || lower.contains("protect") -> {
            val battery = device?.batteryLevel ?: 0
            val mode = if (device?.isDeviceOwner == true) "Device Owner" else "Accessibility + Overlay"
            val paused = PolicyRuleCodec.isDevicePaused(policy?.blockedPackages ?: emptyList())
            val tamper = PolicyRuleCodec.isTamperProtected(policy?.blockedPackages ?: emptyList())
            "$childName status:\n• Battery: $battery%\n• Protection mode: $mode\n• Usage Access: ${device?.hasUsageAccess == true}, Location: ${device?.hasLocationAccess == true}\n• Phone Paused: $paused, Anti-Tamper Lock: $tamper."
        }
        else -> {
            buildLiveSummaryText(
                childName = childName,
                device = device,
                policy = policy,
                usageReport = usageReport,
                appInventory = appInventory,
                recentMessages = recentMessages,
                websiteLogs = websiteLogs,
                callLogs = callLogs
            )
        }
    }
}
