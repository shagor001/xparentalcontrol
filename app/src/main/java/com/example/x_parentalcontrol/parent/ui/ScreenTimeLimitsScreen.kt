package com.example.x_parentalcontrol.parent.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.x_parentalcontrol.core.model.AppInventoryItem
import com.example.x_parentalcontrol.core.model.DevicePolicy

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenTimeLimitsScreen(
    currentPolicy: DevicePolicy?,
    appInventory: List<AppInventoryItem>,
    onSaveLimits: (dailyLimitMinutes: Int, perAppLimits: Map<String, Int>) -> Unit,
    onBack: () -> Unit
) {
    var dailyMinutes by remember(currentPolicy) {
        mutableFloatStateOf((currentPolicy?.dailyLimitMinutes ?: 180).toFloat())
    }

    var selectedAppPkg by remember { mutableStateOf("") }
    var selectedAppMinutes by remember { mutableStateOf("60") }
    var perAppLimitsMap by remember(currentPolicy) {
        mutableStateOf(currentPolicy?.perAppLimitsMinutes ?: emptyMap())
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Screen-Time Limits") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            Button(
                onClick = { onSaveLimits(dailyMinutes.toInt(), perAppLimitsMap) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text("Save Screen-Time Policy")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Total Daily Limit Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Total Daily Screen-Time Limit",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${dailyMinutes.toInt() / 60}h ${dailyMinutes.toInt() % 60}m per day",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    Slider(
                        value = dailyMinutes,
                        onValueChange = { dailyMinutes = it },
                        valueRange = 0f..480f, // 0 to 8 hours
                        steps = 31
                    )
                    Text(
                        text = if (dailyMinutes == 0f) "Unlimited Screen Time" else "Device apps will be suspended after reaching total daily limit.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Per-Application Time Limits",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Add per app limit UI
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Set Individual App Limit",
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = selectedAppPkg,
                        onValueChange = { selectedAppPkg = it },
                        label = { Text("Package Name (e.g. com.google.android.youtube)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = selectedAppMinutes,
                        onValueChange = { selectedAppMinutes = it },
                        label = { Text("Limit in Minutes (e.g. 60)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val mins = selectedAppMinutes.toIntOrNull() ?: 0
                            if (selectedAppPkg.isNotBlank() && mins > 0) {
                                perAppLimitsMap = perAppLimitsMap + (selectedAppPkg to mins)
                                selectedAppPkg = ""
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Add App Limit")
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Configured app limits list
            for ((pkg, limit) in perAppLimitsMap) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = pkg, fontWeight = FontWeight.Bold)
                            Text(text = "$limit minutes limit", style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(onClick = { perAppLimitsMap = perAppLimitsMap - pkg }) {
                            Text("Remove", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
