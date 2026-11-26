package com.example.x_parentalcontrol.parent.ui

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.x_parentalcontrol.core.model.AppInventoryItem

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
        mutableStateOf(currentlyBlockedPackages.toSet())
    }

    // Continuously sync blockedSet when currentlyBlockedPackages loads from Firestore
    LaunchedEffect(currentlyBlockedPackages) {
        if (currentlyBlockedPackages.isNotEmpty() || blockedSet.isEmpty()) {
            blockedSet = currentlyBlockedPackages.toSet()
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
        }.sortedByDescending { blockedSet.contains(it.packageName) } // Show blocked apps at the top
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Application Blocking") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            Button(
                onClick = { onSaveBlockedPackages(blockedSet.toList()) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text("Save & Enforce Application Blocks (${blockedSet.size} Blocked)")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search installed applications") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                singleLine = true
            )

            // Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !filterShowBlockedOnly,
                    onClick = { filterShowBlockedOnly = false },
                    label = { Text("All Apps (${appInventory.size})") }
                )
                FilterChip(
                    selected = filterShowBlockedOnly,
                    onClick = { filterShowBlockedOnly = true },
                    label = { Text("Blocked Only (${blockedSet.size})") }
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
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

@Composable
fun AppInventoryRow(
    app: AppInventoryItem,
    isBlocked: Boolean,
    onToggleBlock: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isBlocked) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (app.isProtected) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("System Protected Package")
                        }
                    }
                }
            }

            Switch(
                checked = isBlocked,
                onCheckedChange = onToggleBlock,
                enabled = !app.isProtected
            )
        }
    }
}
