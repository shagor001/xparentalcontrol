package com.example.x_parentalcontrol.parent.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.model.BedtimeSchedule
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.core.model.SchoolTimeSchedule
import com.example.x_parentalcontrol.ui.components.guardianTextFieldColors
import com.example.x_parentalcontrol.ui.components.guardianTopBarColors
import com.example.x_parentalcontrol.ui.theme.CardBorder
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.SurfaceElevated
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary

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
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                colors = guardianTopBarColors(),
                title = { Text(stringResource(id = R.string.bedtime_school_schedules_title), fontWeight = FontWeight.Bold) },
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
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent, contentColor = Color.White)
                ) {
                    Text(stringResource(id = R.string.save_schedules), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Bedtime Schedule Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(
                    1.dp,
                    if (bedtimeEnabled) PrimaryAccent.copy(alpha = 0.5f) else CardBorder
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PrimaryAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Nightlight, contentDescription = null, tint = PrimaryAccent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.bedtime_schedule),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(id = R.string.bedtime_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = bedtimeEnabled,
                            onCheckedChange = { bedtimeEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = PrimaryAccent,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = SurfaceElevated,
                                uncheckedBorderColor = CardBorder
                            )
                        )
                    }

                    if (bedtimeEnabled) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = bedtimeStartHour,
                                onValueChange = { bedtimeStartHour = it },
                                label = { Text(stringResource(id = R.string.start_hour_hint)) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = guardianTextFieldColors(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = bedtimeEndHour,
                                onValueChange = { bedtimeEndHour = it },
                                label = { Text(stringResource(id = R.string.end_hour_hint)) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = guardianTextFieldColors(),
                                singleLine = true
                            )
                        }
                    }
                }
            }

            // School Time Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(
                    1.dp,
                    if (schoolEnabled) SecondaryAccent.copy(alpha = 0.5f) else CardBorder
                )
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SecondaryAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.School, contentDescription = null, tint = SecondaryAccent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.school_time_schedule),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(id = R.string.school_time_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = schoolEnabled,
                            onCheckedChange = { schoolEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = SecondaryAccent,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = SurfaceElevated,
                                uncheckedBorderColor = CardBorder
                            )
                        )
                    }

                    if (schoolEnabled) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = schoolStartHour,
                                onValueChange = { schoolStartHour = it },
                                label = { Text(stringResource(id = R.string.start_hour_hint)) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = guardianTextFieldColors(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = schoolEndHour,
                                onValueChange = { schoolEndHour = it },
                                label = { Text(stringResource(id = R.string.end_hour_hint)) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                colors = guardianTextFieldColors(),
                                singleLine = true
                            )
                        }
                    }
                }
            }
        }
    }
}
