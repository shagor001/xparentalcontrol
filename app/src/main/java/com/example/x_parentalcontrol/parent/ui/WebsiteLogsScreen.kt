package com.example.x_parentalcontrol.parent.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.model.PolicyRuleCodec
import com.example.x_parentalcontrol.core.model.WebsiteLogItem
import com.example.x_parentalcontrol.ui.components.GuardianEmptyState
import com.example.x_parentalcontrol.ui.components.GuardianLoadingState
import com.example.x_parentalcontrol.ui.components.GuardianSearchField
import com.example.x_parentalcontrol.ui.components.guardianTopBarColors
import com.example.x_parentalcontrol.ui.theme.CardBorder
import com.example.x_parentalcontrol.ui.theme.DangerRed
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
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
fun WebsiteLogsScreen(
    websiteLogs: List<WebsiteLogItem>,
    blockedDomains: List<String> = emptyList(),
    blockedKeywords: List<String> = emptyList(),
    onToggleBlockDomain: ((String) -> Unit)? = null,
    onAddBlockedRule: ((rule: String, isKeyword: Boolean) -> Unit)? = null,
    onRemoveBlockedKeyword: ((String) -> Unit)? = null,
    isLoading: Boolean = false,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showFilterEditor by remember { mutableStateOf(false) }
    var ruleInput by remember { mutableStateOf("") }
    var isKeywordMode by remember { mutableStateOf(false) }

    val filteredLogs = remember(websiteLogs, searchQuery) {
        if (searchQuery.isBlank()) {
            websiteLogs
        } else {
            websiteLogs.filter {
                it.domain.contains(searchQuery, ignoreCase = true) ||
                    it.url.contains(searchQuery, ignoreCase = true) ||
                    it.browserApp.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                colors = guardianTopBarColors(),
                title = { Text(stringResource(id = R.string.visited_websites_fmt, websiteLogs.size), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(id = R.string.back))
                    }
                },
                actions = {
                    if (onAddBlockedRule != null || onToggleBlockDomain != null) {
                        val ruleCount = blockedDomains.size + blockedKeywords.size
                        Surface(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showFilterEditor = !showFilterEditor },
                            color = if (showFilterEditor) DangerRed.copy(alpha = 0.2f) else SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (ruleCount > 0) DangerRed.copy(alpha = 0.5f) else CardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = stringResource(id = R.string.safe_browsing_blocker),
                                    tint = if (ruleCount > 0) DangerRed else PrimaryAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (ruleCount > 0) {
                                        stringResource(id = R.string.filters_fmt, ruleCount)
                                    } else {
                                        stringResource(id = R.string.block_sites)
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (showFilterEditor) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(id = R.string.safe_browsing_blocker),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = stringResource(id = R.string.safe_browsing_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !isKeywordMode,
                                onClick = { isKeywordMode = false },
                                label = { Text(stringResource(id = R.string.domain_chip), fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryAccent.copy(alpha = 0.22f),
                                    selectedLabelColor = TextPrimary
                                )
                            )
                            FilterChip(
                                selected = isKeywordMode,
                                onClick = { isKeywordMode = true },
                                label = { Text(stringResource(id = R.string.keyword_chip), fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WarningAmber.copy(alpha = 0.22f),
                                    selectedLabelColor = TextPrimary
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = ruleInput,
                                onValueChange = { ruleInput = it },
                                placeholder = {
                                    Text(
                                        if (isKeywordMode) "e.g. gambling, casino" else "e.g. tiktok.com",
                                        fontSize = 13.sp,
                                        color = TextMuted
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PrimaryAccent,
                                    unfocusedBorderColor = CardBorder,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                )
                            )
                            Button(
                                onClick = {
                                    val trimmed = ruleInput.trim()
                                    if (trimmed.length >= 2) {
                                        onAddBlockedRule?.invoke(trimmed, isKeywordMode)
                                        ruleInput = ""
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add", tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }

                        if (blockedDomains.isNotEmpty() || blockedKeywords.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                blockedDomains.forEach { domain ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = DangerRed.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.4f)),
                                        modifier = Modifier.clickable { onToggleBlockDomain?.invoke(domain) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(domain, fontSize = 11.sp, color = DangerRed, fontWeight = FontWeight.SemiBold)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = DangerRed, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                                blockedKeywords.forEach { kw ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = WarningAmber.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, WarningAmber.copy(alpha = 0.4f)),
                                        modifier = Modifier.clickable { onRemoveBlockedKeyword?.invoke(kw) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("kw: $kw", fontSize = 11.sp, color = WarningAmber, fontWeight = FontWeight.SemiBold)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = WarningAmber, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            GuardianSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search visited web URLs or domain..."
            )

            if (isLoading && filteredLogs.isEmpty()) {
                GuardianLoadingState(
                    title = "Loading browsing history...",
                    subtitle = "Fetching recently visited websites.",
                    accentColor = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
            } else if (filteredLogs.isEmpty()) {
                GuardianEmptyState(
                    icon = Icons.Default.Language,
                    title = "No browsing history yet",
                    subtitle = "Visited URLs and browser domains will appear here.",
                    accentColor = SuccessGreen,
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredLogs, key = { it.logId }) { log ->
                        val normalizedDomain = PolicyRuleCodec.normalizeDomain(log.domain.ifBlank { log.url })
                        val isBlocked = PolicyRuleCodec.matchesBlockedWebsite(
                            url = log.url,
                            domain = log.domain,
                            blockedDomains = blockedDomains,
                            blockedKeywords = blockedKeywords
                        ) != null
                        WebsiteLogRow(
                            logItem = log,
                            isBlocked = isBlocked,
                            onToggleBlock = if (onToggleBlockDomain != null && normalizedDomain.isNotBlank()) {
                                { onToggleBlockDomain(normalizedDomain) }
                            } else null
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WebsiteLogRow(
    logItem: WebsiteLogItem,
    isBlocked: Boolean = false,
    onToggleBlock: (() -> Unit)? = null
) {
    val dateStr = remember(logItem.timestamp) {
        SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault()).format(Date(logItem.timestamp))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(
            1.dp,
            if (isBlocked) DangerRed.copy(alpha = 0.5f) else CardBorder
        )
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
                    .background((if (isBlocked) DangerRed else SuccessGreen).copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isBlocked) Icons.Default.Block else Icons.Default.Language,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = if (isBlocked) DangerRed else SuccessGreen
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
                        text = logItem.domain.ifBlank { "Website" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isBlocked) DangerRed else SuccessGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = dateStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = logItem.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Browser: ${logItem.browserApp}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    if (onToggleBlock != null) {
                        OutlinedButton(
                            onClick = onToggleBlock,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isBlocked) SuccessGreen.copy(alpha = 0.6f) else DangerRed.copy(alpha = 0.55f)
                            )
                        ) {
                            Text(
                                text = if (isBlocked) "Unblock" else "Block Site",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isBlocked) SuccessGreen else DangerRed
                            )
                        }
                    }
                }
            }
        }
    }
}
