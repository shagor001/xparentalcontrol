package com.example.x_parentalcontrol.parent.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Base64
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.model.CallLogItem
import com.example.x_parentalcontrol.core.utils.MediaDownloadHelper
import com.example.x_parentalcontrol.ui.components.GuardianEmptyState
import com.example.x_parentalcontrol.ui.components.GuardianFilterChip
import com.example.x_parentalcontrol.ui.components.GuardianLoadingState
import com.example.x_parentalcontrol.ui.components.GuardianScreenHeaderCard
import com.example.x_parentalcontrol.ui.components.GuardianSearchField
import com.example.x_parentalcontrol.ui.components.GuardianStatusPill
import com.example.x_parentalcontrol.ui.components.guardianTopBarColors
import com.example.x_parentalcontrol.ui.theme.CardBorder
import com.example.x_parentalcontrol.ui.theme.DangerRed
import com.example.x_parentalcontrol.ui.theme.DarkBackground
import com.example.x_parentalcontrol.ui.theme.DarkCardBackground
import com.example.x_parentalcontrol.ui.theme.SecondaryAccent
import com.example.x_parentalcontrol.ui.theme.SuccessGreen
import com.example.x_parentalcontrol.ui.theme.TextMuted
import com.example.x_parentalcontrol.ui.theme.TextPrimary
import com.example.x_parentalcontrol.ui.theme.TextSecondary
import com.example.x_parentalcontrol.ui.theme.WarningAmber
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallLogsScreen(
    callLogs: List<CallLogItem>,
    isLoading: Boolean = false,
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
            containerColor = DarkBackground,
            topBar = {
                TopAppBar(
                    colors = guardianTopBarColors(),
                    title = { Text("Call Logs & History (${callLogs.size})", fontWeight = FontWeight.Bold) },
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 16.dp)
            ) {
                CallLogsBody(
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    selectedTypeFilter = selectedTypeFilter,
                    onFilterChange = { selectedTypeFilter = it },
                    callLogs = callLogs,
                    filteredLogs = filteredLogs,
                    isLoading = isLoading,
                    listState = listState
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            CallLogsBody(
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                selectedTypeFilter = selectedTypeFilter,
                onFilterChange = { selectedTypeFilter = it },
                callLogs = callLogs,
                filteredLogs = filteredLogs,
                isLoading = isLoading,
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
    isLoading: Boolean = false,
    listState: LazyListState
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GuardianScreenHeaderCard(
            title = stringResource(id = R.string.call_logs_header),
            subtitle = "${callLogs.size} total call records",
            icon = Icons.Default.Call,
            accentColor = SecondaryAccent,
            trailingBadge = "${filteredLogs.size} shown"
        )

        GuardianSearchField(
            query = searchQuery,
            onQueryChange = onSearchChange,
            placeholder = stringResource(id = R.string.search_contact_phone)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GuardianFilterChip(
                selected = selectedTypeFilter == "ALL",
                onClick = { onFilterChange("ALL") },
                label = stringResource(id = R.string.filter_all),
                accentColor = SecondaryAccent
            )
            GuardianFilterChip(
                selected = selectedTypeFilter == "INCOMING",
                onClick = { onFilterChange("INCOMING") },
                label = stringResource(id = R.string.filter_incoming),
                accentColor = SuccessGreen
            )
            GuardianFilterChip(
                selected = selectedTypeFilter == "OUTGOING",
                onClick = { onFilterChange("OUTGOING") },
                label = stringResource(id = R.string.filter_outgoing),
                accentColor = SecondaryAccent
            )
            GuardianFilterChip(
                selected = selectedTypeFilter == "MISSED",
                onClick = { onFilterChange("MISSED") },
                label = stringResource(id = R.string.filter_missed),
                accentColor = WarningAmber
            )
        }

        if (isLoading && filteredLogs.isEmpty()) {
            GuardianLoadingState(
                title = "Loading call logs...",
                subtitle = "Fetching recent calls and audio recordings.",
                accentColor = SecondaryAccent,
                modifier = Modifier.weight(1f)
            )
        } else if (filteredLogs.isEmpty()) {
            GuardianEmptyState(
                icon = Icons.Default.Call,
                title = "No call records found",
                subtitle = "Incoming, outgoing, and missed calls will appear here once synced.",
                accentColor = SecondaryAccent,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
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
        SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()).format(Date(callLog.timestamp))
    }

    val durationStr = remember(callLog.durationSeconds) {
        formatCallDuration(callLog.durationSeconds)
    }

    val (badgeColor, badgeText, icon) = when (callLog.callType.uppercase()) {
        "OUTGOING" -> Triple(SecondaryAccent, "OUTGOING", Icons.AutoMirrored.Filled.CallMade)
        "INCOMING" -> Triple(SuccessGreen, "INCOMING", Icons.AutoMirrored.Filled.CallReceived)
        "MISSED" -> Triple(WarningAmber, "MISSED", Icons.AutoMirrored.Filled.CallMissed)
        else -> Triple(DangerRed, "REJECTED", Icons.Default.CallEnd)
    }

    val hasRecording = callLog.audioBase64.isNotBlank()
    val context = LocalContext.current
    var isPlayerExpanded by remember(callLog.logId) { mutableStateOf(false) }
    var isPlayingAudio by remember(callLog.logId) { mutableStateOf(false) }
    var playbackError by remember(callLog.logId) { mutableStateOf<String?>(null) }
    var activePlayer by remember(callLog.logId) { mutableStateOf<MediaPlayer?>(null) }
    var activeTempFile by remember(callLog.logId) { mutableStateOf<File?>(null) }
    var currentPosMs by remember(callLog.logId) { mutableIntStateOf(0) }
    var totalDurationMs by remember(callLog.logId, callLog.durationSeconds) {
        mutableIntStateOf((callLog.durationSeconds * 1000L).toInt().coerceAtLeast(1000))
    }
    var volumeLevel by remember(callLog.logId) { mutableFloatStateOf(1f) }
    var isMuted by remember(callLog.logId) { mutableStateOf(false) }

    fun releaseActiveAudio() {
        try { activePlayer?.stop() } catch (_: Exception) {}
        try { activePlayer?.release() } catch (_: Exception) {}
        try { activeTempFile?.delete() } catch (_: Exception) {}
        activePlayer = null
        activeTempFile = null
        isPlayingAudio = false
        currentPosMs = 0
    }

    fun startOrPreparePlayer(autoPlay: Boolean) {
        playbackError = null
        val result = createCallAudioPlayer(
            context = context,
            base64Audio = callLog.audioBase64,
            initialVolume = if (isMuted) 0f else volumeLevel,
            autoStart = autoPlay,
            onPrepared = { durMs ->
                if (durMs > 0) totalDurationMs = durMs
            },
            onFinished = { player ->
                try { player.seekTo(0) } catch (_: Exception) {}
                currentPosMs = 0
                isPlayingAudio = false
            },
            onError = { msg ->
                releaseActiveAudio()
                playbackError = msg
            },
        )
        if (result != null) {
            activePlayer = result.first
            activeTempFile = result.second
            isPlayingAudio = autoPlay
        }
    }

    DisposableEffect(callLog.logId) {
        onDispose {
            releaseActiveAudio()
        }
    }

    LaunchedEffect(isPlayerExpanded, isPlayingAudio, activePlayer) {
        while (isPlayerExpanded && isPlayingAudio && activePlayer != null) {
            try {
                val player = activePlayer
                if (player != null && player.isPlaying) {
                    currentPosMs = player.currentPosition.coerceAtLeast(0)
                    val dur = player.duration
                    if (dur > 0) totalDurationMs = dur
                }
            } catch (_: Exception) {}
            delay(200L)
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = DarkCardBackground),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = callLog.callerName.ifBlank { callLog.phoneNumber },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (hasRecording) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isPlayerExpanded) SecondaryAccent.copy(alpha = 0.24f)
                                            else SecondaryAccent.copy(alpha = 0.12f)
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isPlayerExpanded) SecondaryAccent.copy(alpha = 0.65f)
                                            else SecondaryAccent.copy(alpha = 0.3f),
                                            shape = CircleShape,
                                        )
                                        .clickable {
                                            if (isPlayerExpanded) {
                                                isPlayerExpanded = false
                                                releaseActiveAudio()
                                                playbackError = null
                                            } else {
                                                isPlayerExpanded = true
                                                if (activePlayer == null) {
                                                    startOrPreparePlayer(autoPlay = true)
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "Toggle Call Recording Player",
                                        tint = SecondaryAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(SecondaryAccent.copy(alpha = 0.12f))
                                        .border(
                                            width = 1.dp,
                                            color = SecondaryAccent.copy(alpha = 0.3f),
                                            shape = CircleShape,
                                        )
                                        .clickable {
                                            val safeCaller = callLog.callerName.ifBlank { callLog.phoneNumber }
                                            val timeStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date(callLog.timestamp))
                                            val fileName = "Call_${safeCaller}_$timeStr.m4a"
                                            MediaDownloadHelper.downloadAudio(context, callLog.audioBase64, fileName)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = "Download Call Recording",
                                        tint = SecondaryAccent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            GuardianStatusPill(text = badgeText, color = badgeColor)
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = callLog.phoneNumber,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Duration: $durationStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = dateStr,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }

            AnimatedVisibility(visible = hasRecording && isPlayerExpanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    InlineCallAudioPlayerBar(
                        isPlaying = isPlayingAudio,
                        currentPositionMs = currentPosMs,
                        totalDurationMs = totalDurationMs,
                        volume = if (isMuted) 0f else volumeLevel,
                        isMuted = isMuted,
                        onSkipBack = {
                            val player = activePlayer ?: return@InlineCallAudioPlayerBar
                            val target = (currentPosMs - 5000).coerceAtLeast(0)
                            try {
                                player.seekTo(target)
                                currentPosMs = target
                            } catch (_: Exception) {}
                        },
                        onTogglePlayPause = {
                            val player = activePlayer
                            if (player == null) {
                                startOrPreparePlayer(autoPlay = true)
                            } else if (isPlayingAudio) {
                                try {
                                    player.pause()
                                    currentPosMs = player.currentPosition.coerceAtLeast(0)
                                    isPlayingAudio = false
                                } catch (_: Exception) {}
                            } else {
                                try {
                                    player.start()
                                    isPlayingAudio = true
                                } catch (_: Exception) {
                                    releaseActiveAudio()
                                    startOrPreparePlayer(autoPlay = true)
                                }
                            }
                        },
                        onSkipForward = {
                            val player = activePlayer ?: return@InlineCallAudioPlayerBar
                            val target = (currentPosMs + 5000).coerceAtMost(totalDurationMs)
                            try {
                                player.seekTo(target)
                                currentPosMs = target
                            } catch (_: Exception) {}
                        },
                        onSeekFraction = { fraction ->
                            val target = (fraction.coerceIn(0f, 1f) * totalDurationMs).toInt()
                            currentPosMs = target
                            try {
                                activePlayer?.seekTo(target)
                            } catch (_: Exception) {}
                        },
                        onToggleMute = {
                            isMuted = !isMuted
                            val appliedVol = if (isMuted) 0f else volumeLevel
                            try {
                                activePlayer?.setVolume(appliedVol, appliedVol)
                            } catch (_: Exception) {}
                        },
                        onVolumeChange = { newVol ->
                            val clamped = newVol.coerceIn(0f, 1f)
                            volumeLevel = clamped
                            isMuted = clamped <= 0.01f
                            try {
                                activePlayer?.setVolume(clamped, clamped)
                            } catch (_: Exception) {}
                        },
                        onDownload = {
                            val safeCaller = callLog.callerName.ifBlank { callLog.phoneNumber }
                            val timeStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date(callLog.timestamp))
                            val fileName = "Call_${safeCaller}_$timeStr.m4a"
                            MediaDownloadHelper.downloadAudio(context, callLog.audioBase64, fileName)
                        },
                    )

                    if (playbackError != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = playbackError!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = DangerRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineCallAudioPlayerBar(
    isPlaying: Boolean,
    currentPositionMs: Int,
    totalDurationMs: Int,
    volume: Float,
    isMuted: Boolean,
    onSkipBack: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipForward: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onDownload: (() -> Unit)? = null,
) {
    val safeTotal = totalDurationMs.coerceAtLeast(1)
    val seekFraction = (currentPositionMs.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(DarkBackground.copy(alpha = 0.72f))
            .border(1.dp, TextMuted.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .clickable(onClick = onSkipBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.SkipPrevious,
                contentDescription = "Back 5s",
                tint = Color.White,
                modifier = Modifier.size(19.dp),
            )
        }

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(onClick = onTogglePlayPause),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = if (isPlaying) "Pause" else "Play",
                tint = Color.White,
                modifier = Modifier.size(21.dp),
            )
        }

        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .clickable(onClick = onSkipForward),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.SkipNext,
                contentDescription = "Forward 5s",
                tint = Color.White,
                modifier = Modifier.size(19.dp),
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        Text(
            text = formatPlayerTime(currentPositionMs),
            color = TextPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )

        Spacer(modifier = Modifier.width(6.dp))

        CompactTrackSlider(
            value = seekFraction,
            onValueChange = onSeekFraction,
            modifier = Modifier
                .weight(1f)
                .height(22.dp),
        )

        Spacer(modifier = Modifier.width(6.dp))

        Text(
            text = formatPlayerTime(totalDurationMs),
            color = TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )

        Spacer(modifier = Modifier.width(6.dp))

        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggleMute),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isMuted || volume <= 0.01f) {
                    Icons.AutoMirrored.Filled.VolumeOff
                } else {
                    Icons.AutoMirrored.Filled.VolumeUp
                },
                contentDescription = "Mute or Unmute",
                tint = Color.White,
                modifier = Modifier.size(17.dp),
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        CompactTrackSlider(
            value = volume,
            onValueChange = onVolumeChange,
            modifier = Modifier
                .width(42.dp)
                .height(22.dp),
        )

        if (onDownload != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDownload),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = "Download Recording",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

@Composable
private fun CompactTrackSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clamped = value.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.width > 0) {
                        onValueChange((offset.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    if (size.width > 0) {
                        onValueChange((change.position.x / size.width.toFloat()).coerceIn(0f, 1f))
                    }
                }
            },
    ) {
        val centerY = size.height / 2f
        val thumbRadius = 4.5.dp.toPx()
        val usableWidth = (size.width - thumbRadius * 2f).coerceAtLeast(1f)
        val startX = thumbRadius
        val endX = size.width - thumbRadius
        val activeX = startX + usableWidth * clamped

        drawLine(
            color = Color.White.copy(alpha = 0.28f),
            start = Offset(startX, centerY),
            end = Offset(endX, centerY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        if (activeX > startX) {
            drawLine(
                color = Color.White,
                start = Offset(startX, centerY),
                end = Offset(activeX, centerY),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        drawCircle(
            color = Color.White,
            radius = thumbRadius,
            center = Offset(activeX, centerY),
        )
    }
}

private fun formatPlayerTime(millis: Int): String {
    val totalSecs = (millis / 1000).coerceAtLeast(0)
    val mins = totalSecs / 60
    val secs = totalSecs % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private fun createCallAudioPlayer(
    context: Context,
    base64Audio: String,
    initialVolume: Float,
    autoStart: Boolean,
    onPrepared: (Int) -> Unit,
    onFinished: (MediaPlayer) -> Unit,
    onError: (String) -> Unit,
): Pair<MediaPlayer, File>? {
    var tempFile: File? = null
    var mediaPlayer: MediaPlayer? = null
    return try {
        val header = if (base64Audio.contains(",")) base64Audio.substringBefore(",") else ""
        val clean = if (base64Audio.contains(",")) base64Audio.substringAfter(",") else base64Audio
        val bytes = Base64.decode(clean.trim(), Base64.DEFAULT)
        if (bytes.isEmpty()) {
            onError("Recording is empty (0 bytes captured).")
            return null
        }

        val extension = when {
            header.contains("audio/mp3", ignoreCase = true) ||
                header.contains("audio/mpeg", ignoreCase = true) -> ".mp3"
            header.contains("audio/aac", ignoreCase = true) -> ".aac"
            header.contains("audio/amr", ignoreCase = true) -> ".amr"
            header.contains("audio/3gp", ignoreCase = true) -> ".3gp"
            header.contains("audio/ogg", ignoreCase = true) -> ".ogg"
            header.contains("audio/wav", ignoreCase = true) -> ".wav"
            else -> ".m4a"
        }

        tempFile = File.createTempFile("play_call_audio", extension, context.cacheDir)
        tempFile.writeBytes(bytes)

        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            setDataSource(tempFile.absolutePath)
            setOnCompletionListener { player ->
                onFinished(player)
            }
            setOnErrorListener { player, what, extra ->
                Log.e("CallAudioPlay", "MediaPlayer error: what=$what, extra=$extra")
                try { tempFile.delete() } catch (_: Exception) {}
                try { player.release() } catch (_: Exception) {}
                onError("Unable to play recording (corrupt or unsupported audio).")
                true
            }
            prepare()
            setVolume(initialVolume, initialVolume)
            onPrepared(duration)
            if (autoStart) {
                start()
            }
        }
        Pair(mediaPlayer, tempFile)
    } catch (e: Exception) {
        Log.e("CallAudioPlay", "Play call audio error: ${e.message}")
        try { mediaPlayer?.release() } catch (_: Exception) {}
        try { tempFile?.delete() } catch (_: Exception) {}
        onError("Playback failed: ${e.localizedMessage ?: "Invalid audio format"}")
        null
    }
}

private fun formatCallDuration(seconds: Long): String {
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hrs > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format(Locale.US, "%02d:%02d", mins, secs)
    }
}
