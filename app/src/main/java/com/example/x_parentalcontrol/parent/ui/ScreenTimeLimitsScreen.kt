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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.model.AppInventoryItem
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.ui.components.guardianTextFieldColors
import com.example.x_parentalcontrol.ui.components.guardianTopBarColors
import com.example.x_parentalcontrol.ui.theme.CardBorder
import com.example.x_parentalcontrol.ui.theme.DangerRed
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.SurfaceElevated
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenTimeLimitsScreen(
    currentPolicy: DevicePolicy?,
    appInventory: List<AppInventoryItem>,
    onSaveLimits: (dailyLimitMinutes: Int, perAppLimits: Map<String, Int>) -> Unit,
    onBack: () -> Unit
) {
    var dailyMinutes by remember(currentPolicy) {
        mutableFloatStateOf((currentPolicy?.dailyLimitMinutes ?: 0).toFloat())
    }

    var selectedAppPkg by remember { mutableStateOf("") }
    var selectedAppMinutes by remember { mutableStateOf("60") }
    var perAppLimitsMap by remember(currentPolicy) {
        mutableStateOf(
            com.example.x_parentalcontrol.core.model.PolicyRuleCodec
                .actualPerAppLimits(currentPolicy?.perAppLimitsMinutes ?: emptyMap())
        )
    }

    Scaffold(
        containerColor = DarkBackground,
        topBar = {
            TopAppBar(
                colors = guardianTopBarColors(),
                title = { Text(stringResource(id = R.string.screen_time_limits_title), fontWeight = FontWeight.Bold) },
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
                        val existingBonus = codec.todayBonusMinutes(currentPolicy?.perAppLimitsMinutes ?: emptyMap())
                        val merged = codec.mergePerAppLimits(
                            perAppLimits = perAppLimitsMap,
                            bonusMinutes = existingBonus
                        )
                        onSaveLimits(dailyMinutes.toInt(), merged)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent, contentColor = Color.White)
                ) {
                    Text(stringResource(id = R.string.save_screen_time_policy), fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
            // Total Daily Limit Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, SecondaryAccent.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(SecondaryAccent.copy(alpha = 0.10f), Color.Transparent)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(SecondaryAccent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Timer, contentDescription = null, tint = SecondaryAccent, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(id = R.string.total_daily_limit),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = if (dailyMinutes.toInt() == 0) {
                            stringResource(id = R.string.unlimited)
                        } else {
                            stringResource(id = R.string.hm_per_day_fmt, dailyMinutes.toInt() / 60, dailyMinutes.toInt() % 60)
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = SecondaryAccent
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Slider(
                        value = dailyMinutes,
                        onValueChange = { dailyMinutes = it },
                        valueRange = 0f..480f,
                        steps = 31,
                        colors = SliderDefaults.colors(
                            thumbColor = SecondaryAccent,
                            activeTrackColor = SecondaryAccent,
                            inactiveTrackColor = SurfaceElevated
                        )
                    )

                    Text(
                        text = if (dailyMinutes == 0f) {
                            stringResource(id = R.string.no_daily_cap_note)
                        } else {
                            stringResource(id = R.string.daily_cap_suspend_note)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Text(
                text = stringResource(id = R.string.per_app_time_limits),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.set_individual_app_limit),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    OutlinedTextField(
                        value = selectedAppPkg,
                        onValueChange = { selectedAppPkg = it },
                        label = { Text(stringResource(id = R.string.package_name_hint)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = guardianTextFieldColors(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = selectedAppMinutes,
                        onValueChange = { selectedAppMinutes = it },
                        label = { Text(stringResource(id = R.string.limit_minutes_hint)) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = guardianTextFieldColors(),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            val mins = selectedAppMinutes.toIntOrNull() ?: 0
                            if (selectedAppPkg.isNotBlank() && mins > 0) {
                                perAppLimitsMap = perAppLimitsMap + (selectedAppPkg to mins)
                                selectedAppPkg = ""
                            }
                        },
                        modifier = Modifier.align(Alignment.End),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add App Limit", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (perAppLimitsMap.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for ((pkg, limit) in perAppLimitsMap) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
                            border = BorderStroke(1.dp, CardBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(text = pkg, fontWeight = FontWeight.Bold, color = TextPrimary)
                                    Text(
                                        text = "$limit minutes daily limit",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SecondaryAccent
                                    )
                                }
                                IconButton(onClick = { perAppLimitsMap = perAppLimitsMap - pkg }) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Remove",
                                        tint = DangerRed
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
