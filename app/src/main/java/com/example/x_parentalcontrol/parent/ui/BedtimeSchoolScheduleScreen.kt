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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.x_parentalcontrol.core.model.BedtimeSchedule
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.core.model.SchoolTimeSchedule

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BedtimeSchoolScheduleScreen(
    currentPolicy: DevicePolicy?,
    onSaveSchedules: (BedtimeSchedule, SchoolTimeSchedule) -> Unit,
    onBack: () -> Unit
) {
    var bedtimeEnabled by remember(currentPolicy) {
        mutableStateOf(currentPolicy?.bedtimeSchedule?.enabled ?: false)
    }
    var bedtimeStartHour by remember(currentPolicy) {
        mutableStateOf((currentPolicy?.bedtimeSchedule?.startHour ?: 21).toString())
    }
    var bedtimeEndHour by remember(currentPolicy) {
        mutableStateOf((currentPolicy?.bedtimeSchedule?.endHour ?: 7).toString())
    }

    var schoolEnabled by remember(currentPolicy) {
        mutableStateOf(currentPolicy?.schoolTimeSchedule?.enabled ?: false)
    }
    var schoolStartHour by remember(currentPolicy) {
        mutableStateOf((currentPolicy?.schoolTimeSchedule?.startHour ?: 8).toString())
    }
    var schoolEndHour by remember(currentPolicy) {
        mutableStateOf((currentPolicy?.schoolTimeSchedule?.endHour ?: 15).toString())
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bedtime & School Schedules") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            Button(
                onClick = {
                    val bSchedule = BedtimeSchedule(
                        enabled = bedtimeEnabled,
                        startHour = bedtimeStartHour.toIntOrNull() ?: 21,
                        startMinute = 0,
                        endHour = bedtimeEndHour.toIntOrNull() ?: 7,
                        endMinute = 0
                    )
                    val sSchedule = SchoolTimeSchedule(
                        enabled = schoolEnabled,
                        startHour = schoolStartHour.toIntOrNull() ?: 8,
                        startMinute = 30,
                        endHour = schoolEndHour.toIntOrNull() ?: 15,
                        endMinute = 30
                    )
                    onSaveSchedules(bSchedule, sSchedule)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text("Save Schedules")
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
            // Bedtime Schedule Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Bedtime Schedule",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Automatically suspends non-essential apps during bedtime hours.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(checked = bedtimeEnabled, onCheckedChange = { bedtimeEnabled = it })
                    }

                    if (bedtimeEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = bedtimeStartHour,
                                onValueChange = { bedtimeStartHour = it },
                                label = { Text("Start Hour (0-23)") },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = bedtimeEndHour,
                                onValueChange = { bedtimeEndHour = it },
                                label = { Text("End Hour (0-23)") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // School Time Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "School-Time Schedule",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Restricts distracting apps during school hours.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(checked = schoolEnabled, onCheckedChange = { schoolEnabled = it })
                    }

                    if (schoolEnabled) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = schoolStartHour,
                                onValueChange = { schoolStartHour = it },
                                label = { Text("Start Hour (0-23)") },
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = schoolEndHour,
                                onValueChange = { schoolEndHour = it },
                                label = { Text("End Hour (0-23)") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}
