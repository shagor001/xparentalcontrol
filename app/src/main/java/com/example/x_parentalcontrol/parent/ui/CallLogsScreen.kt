package com.example.x_parentalcontrol.parent.ui

import android.content.Context
import android.media.MediaPlayer
import android.util.Base64
import android.util.Log
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.PrimaryAccent
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.core.model.CallLogItem
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallLogsScreen(
    callLogs: List<CallLogItem>,
    showBackIcon: Boolean = false,
    showTopBar: Boolean = true,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf("ALL") }

    val filteredLogs = remember(callLogs, searchQuery, selectedTypeFilter) {
        val list = callLogs.filter { log ->
            val matchesSearch = searchQuery.isBlank() ||
                    log.callerName.contains(searchQuery, ignoreCase = true) ||
                    log.phoneNumber.contains(searchQuery, ignoreCase = true)

            val matchesFilter = when (selectedTypeFilter) {
                "INCOMING" -> log.callType == "INCOMING"
                "OUTGOING" -> log.callType == "OUTGOING"
                "MISSED" -> log.callType == "MISSED"
                else -> true
            }

            matchesSearch && matchesFilter
        }
        list.sortedByDescending { it.timestamp }
    }

    val listState = rememberLazyListState()

    LaunchedEffect(filteredLogs.firstOrNull()?.timestamp, filteredLogs.size) {
        if (filteredLogs.isNotEmpty()) {
            listState.animateScrollToItem(0)
        }
    }

    if (showTopBar) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Call Logs & History (${callLogs.size})") },
                    navigationIcon = {
                        if (showBackIcon) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                CallLogsBody(
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    selectedTypeFilter = selectedTypeFilter,
                    onFilterChange = { selectedTypeFilter = it },
                    callLogs = callLogs,
                    filteredLogs = filteredLogs,
                    listState = listState
                )
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            CallLogsBody(
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                selectedTypeFilter = selectedTypeFilter,
                onFilterChange = { selectedTypeFilter = it },
                callLogs = callLogs,
                filteredLogs = filteredLogs,
                listState = listState
            )
        }
    }
}

@Composable
fun CallLogsBody(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedTypeFilter: String,
    onFilterChange: (String) -> Unit,
    callLogs: List<CallLogItem>,
    filteredLogs: List<CallLogItem>,
    listState: androidx.compose.foundation.lazy.LazyListState
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header Card Matching Dashboard Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Call Logs & History",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${callLogs.size} Total Call Records",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Icon(
                    imageVector = Icons.Default.Call,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Search contact name or phone number...", color = TextSecondary) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = TextSecondary) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryAccent,
                unfocusedBorderColor = Color(0xFF2A364F),
                focusedContainerColor = DarkCardBackground,
                unfocusedContainerColor = DarkCardBackground,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            singleLine = true
        )

        // Filter Chips (All, Incoming, Outgoing, Missed)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTypeFilter == "ALL",
                onClick = { onFilterChange("ALL") },
                label = { Text("All") }
            )
            FilterChip(
                selected = selectedTypeFilter == "INCOMING",
                onClick = { onFilterChange("INCOMING") },
                label = { Text("Incoming") }
            )
            FilterChip(
                selected = selectedTypeFilter == "OUTGOING",
                onClick = { onFilterChange("OUTGOING") },
                label = { Text("Outgoing") }
            )
            FilterChip(
                selected = selectedTypeFilter == "MISSED",
                onClick = { onFilterChange("MISSED") },
                label = { Text("Missed") }
            )
        }

        if (filteredLogs.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No call records found.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredLogs, key = { it.logId }) { log ->
                    CallLogRow(callLog = log)
                }
            }
        }
    }
}

@Composable
fun CallLogRow(callLog: CallLogItem) {
    val dateStr = remember(callLog.timestamp) {
        SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.getDefault()).format(Date(callLog.timestamp))
    }

    val durationStr = remember(callLog.durationSeconds) {
        formatCallDuration(callLog.durationSeconds)
    }

    val (badgeBg, badgeText, icon) = when (callLog.callType.uppercase()) {
        "OUTGOING" -> Triple(Color(0xFF17A2B8), "OUTGOING", Icons.AutoMirrored.Filled.CallMade)
        "INCOMING" -> Triple(Color(0xFF0084FF), "INCOMING", Icons.AutoMirrored.Filled.CallReceived)
        "MISSED" -> Triple(Color(0xFFFFC107), "MISSED", Icons.AutoMirrored.Filled.CallMissed)
        else -> Triple(Color(0xFFDC3545), "REJECTED", Icons.Default.CallEnd)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = badgeBg,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Badge(
                            containerColor = badgeBg,
                            contentColor = Color.White
                        ) {
                            Text(
                                text = badgeText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = callLog.callerName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(text = callLog.phoneNumber, style = MaterialTheme.typography.bodySmall)
                    Text(text = "Duration: $durationStr", style = MaterialTheme.typography.bodySmall)
                    Text(text = dateStr, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (callLog.audioBase64.isNotBlank()) {
                val context = LocalContext.current
                var isPlayingAudio by remember { mutableStateOf(false) }

                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        isPlayingAudio = true
                        playCallAudio(context, callLog.audioBase64) {
                            isPlayingAudio = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0084FF))
                ) {
                    Icon(
                        imageVector = Icons.Default.VolumeUp,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isPlayingAudio) "Playing Call Recording..." else "▶ Play Call Recording")
                }
            }
        }
    }
}

private fun playCallAudio(context: Context, base64Audio: String, onFinished: () -> Unit) {
    try {
        val clean = if (base64Audio.contains(",")) base64Audio.split(",")[1] else base64Audio
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        val tempFile = File.createTempFile("play_call_audio", ".m4a", context.cacheDir)
        tempFile.writeBytes(bytes)

        val mediaPlayer = MediaPlayer().apply {
            setDataSource(tempFile.absolutePath)
            prepare()
            start()
        }
        mediaPlayer.setOnCompletionListener {
            try { tempFile.delete() } catch (e: Exception) {}
            mediaPlayer.release()
            onFinished()
        }
    } catch (e: Exception) {
        Log.e("CallAudioPlay", "Play call audio error: ${e.message}")
        onFinished()
    }
}

private fun formatCallDuration(seconds: Long): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return String.format(Locale.US, "%02d hour %02d minute %02d seconds", hrs, mins, secs)
}
