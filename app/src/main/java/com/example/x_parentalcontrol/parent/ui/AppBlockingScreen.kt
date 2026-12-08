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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.model.AppInventoryItem
import com.example.x_parentalcontrol.ui.components.GuardianEmptyState
import com.example.x_parentalcontrol.ui.components.GuardianFilterChip
import com.example.x_parentalcontrol.ui.components.GuardianSearchField
import com.example.x_parentalcontrol.ui.components.GuardianStatusPill
import com.example.x_parentalcontrol.ui.components.guardianTopBarColors
import com.example.x_parentalcontrol.ui.theme.CardBorder
import com.example.x_parentalcontrol.ui.theme.DangerContainerDark
import com.example.x_parentalcontrol.ui.theme.DangerRed
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.SurfaceElevated
import com.example.x_parentalcontrol.ui.theme.TextMuted
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBlockingScreen(
    appInventory: List<AppInventoryItem>,
    currentlyBlockedPackages: List<String>,
    onSaveBlockedPackages: (List<String>) -> Unit,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterShowBlockedOnly by remember { mutableStateOf(false) }

    var blockedSet by remember {
        mutableStateOf(
            com.example.x_parentalcontrol.core.model.PolicyRuleCodec
                .actualBlockedApps(currentlyBlockedPackages).toSet()
        )
    }

    LaunchedEffect(currentlyBlockedPackages) {
        val actual = com.example.x_parentalcontrol.core.model.PolicyRuleCodec
            .actualBlockedApps(currentlyBlockedPackages).toSet()
        if (actual.isNotEmpty() || blockedSet.isEmpty()) {
            blockedSet = actual
        }
    }

    val filteredApps = remember(appInventory, searchQuery, filterShowBlockedOnly, blockedSet) {
        appInventory.filter { app ->
            val matchesSearch = searchQuery.isBlank() ||
                app.appName.contains(searchQuery, ignoreCase = true) ||
                app.packageName.contains(searchQuery, ignoreCase = true)

            val matchesFilter = if (filterShowBlockedOnly) {
                blockedSet.contains(app.packageName)
            } else {
                true
            }

            matchesSearch && matchesFilter
        }.sortedByDescending { blockedSet.contains(it.packageName) }
    }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                colors = guardianTopBarColors(),
                title = { Text(stringResource(id = R.string.app_blocking_title), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(id = R.string.back))
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = DarkCardBackground,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Button(
                    onClick = {
                        val codec = com.example.x_parentalcontrol.core.model.PolicyRuleCodec
                        val merged = codec.mergeBlockedPackages(
                            apps = blockedSet.toList(),
                            domains = codec.blockedDomains(currentlyBlockedPackages),
                            keywords = codec.blockedKeywords(currentlyBlockedPackages),
                            devicePaused = codec.isDevicePaused(currentlyBlockedPackages),
                            tamperProtected = codec.isTamperProtected(currentlyBlockedPackages)
                        )
                        onSaveBlockedPackages(merged)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PrimaryAccent,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = stringResource(id = R.string.save_enforce_blocks_fmt, blockedSet.size),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GuardianSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = stringResource(id = R.string.search_installed_apps)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GuardianFilterChip(
                    selected = !filterShowBlockedOnly,
                    onClick = { filterShowBlockedOnly = false },
                    label = stringResource(id = R.string.all_apps_fmt, appInventory.size),
                    accentColor = PrimaryAccent
                )
                GuardianFilterChip(
                    selected = filterShowBlockedOnly,
                    onClick = { filterShowBlockedOnly = true },
                    label = stringResource(id = R.string.blocked_only_fmt, blockedSet.size),
                    accentColor = DangerRed
                )
            }

            if (filteredApps.isEmpty()) {
                GuardianEmptyState(
                    icon = Icons.Default.Apps,
                    title = stringResource(id = R.string.no_apps_found),
                    subtitle = stringResource(id = R.string.try_clearing_search),
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val isBlocked = blockedSet.contains(app.packageName)
                        AppInventoryRow(
                            app = app,
                            isBlocked = isBlocked,
                            onToggleBlock = { blocked ->
                                blockedSet = if (blocked) {
                                    blockedSet + app.packageName
                                } else {
                                    blockedSet - app.packageName
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppInventoryRow(
    app: AppInventoryItem,
    isBlocked: Boolean,
    onToggleBlock: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isBlocked) DangerContainerDark else DarkCardBackground
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isBlocked) DangerRed.copy(alpha = 0.45f) else CardBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isBlocked) DangerRed.copy(alpha = 0.16f) else SurfaceElevated
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isBlocked) Icons.Default.Block else Icons.Default.Apps,
                    contentDescription = null,
                    tint = if (isBlocked) DangerRed else SecondaryAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (app.isProtected) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = SecondaryAccent,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        GuardianStatusPill(
                            text = "System Protected",
                            color = SecondaryAccent
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Switch(
                checked = isBlocked,
                onCheckedChange = onToggleBlock,
                enabled = !app.isProtected,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = DangerRed,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = SurfaceElevated,
                    uncheckedBorderColor = CardBorder
                )
            )
        }
    }
}
