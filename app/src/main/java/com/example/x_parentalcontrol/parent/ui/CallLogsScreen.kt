package com.example.x_parentalcontrol.parent.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.util.Base64
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.x_parentalcontrol.R
import com.example.x_parentalcontrol.core.model.CallLogItem
import com.example.x_parentalcontrol.core.utils.MediaDownloadHelper
import com.example.x_parentalcontrol.ui.components.GuardianEmptyState
import com.example.x_parentalcontrol.ui.components.GuardianLoadingState
import com.example.x_parentalcontrol.ui.components.GuardianSearchField
import com.example.x_parentalcontrol.ui.components.guardianTopBarColors
import com.example.x_parentalcontrol.ui.theme.AppDesignTokens
import com.example.x_parentalcontrol.ui.theme.SlateCard
import com.example.x_parentalcontrol.ui.theme.SlateFilterChip
import com.example.x_parentalcontrol.ui.theme.SlateSectionHeader
import com.example.x_parentalcontrol.ui.theme.SlateStatusBadge
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class CallDateGroup(
    val label: String,
    val logs: List<CallLogItem>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallLogsScreen(
    callLogs: List<CallLogItem>,
    isLoading: Boolean = false,
    showBackIcon: Boolean = false,
    showTopBar: Boolean = true,
    onFetchCallAudio: (suspend (CallLogItem) -> String?)? = null,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf("ALL") }

    val filteredLogs = remember(callLogs, searchQuery, selectedTypeFilter) {
        callLogs.filter { log ->
            val matchesSearch = searchQuery.isBlank() ||
                log.callerName.contains(searchQuery, ignoreCase = true) ||
                log.phoneNumber.contains(searchQuery, ignoreCase = true)

            val matchesFilter = when (selectedTypeFilter) {
                "INCOMING" -> log.callType.equals("INCOMING", ignoreCase = true)
                "OUTGOING" -> log.callType.equals("OUTGOING", ignoreCase = true)
                "MISSED" -> log.callType.equals("MISSED", ignoreCase = true)
                else -> true
            }

            matchesSearch && matchesFilter
        }.sortedByDescending { it.timestamp }
    }

    val listState = rememberLazyListState()

    LaunchedEffect(filteredLogs.firstOrNull()?.timestamp, filteredLogs.size) {
        if (filteredLogs.isNotEmpty()) {
            listState.animateScrollToItem(0)
        }
    }

    if (showTopBar) {
        Scaffold(
            containerColor = AppDesignTokens.PageBg,
            topBar = {
                TopAppBar(
                    colors = guardianTopBarColors(),
                    title = {
                        Text(
                            text = "${stringResource(id = R.string.call_logs_header)} (${callLogs.size})",
                            fontWeight = FontWeight.Bold,
                            color = AppDesignTokens.TextPrimary
                        )
                    },
                    navigationIcon = {
                        if (showBackIcon) {
                            IconButton(onClick = onBack) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(id = R.string.back),
                                    tint = AppDesignTokens.TextPrimary
                                )
                            }
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppDesignTokens.PageBg)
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
                    listState = listState,
                    showHeader = false,
                    bottomScrollPadding = 24.dp,
                    onFetchCallAudio = onFetchCallAudio
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AppDesignTokens.PageBg)
                .statusBarsPadding()
                .navigationBarsPadding()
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
                listState = listState,
                showHeader = true,
                bottomScrollPadding = AppDesignTokens.BottomNavScrollClearance,
                onFetchCallAudio = onFetchCallAudio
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
    listState: LazyListState,
    showHeader: Boolean = true,
    bottomScrollPadding: androidx.compose.ui.unit.Dp = AppDesignTokens.BottomNavScrollClearance,
    onFetchCallAudio: (suspend (CallLogItem) -> String?)? = null
) {
    val groupedLogs = remember(filteredLogs) {
        groupCallsByDate(filteredLogs)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showHeader) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.call_logs_header),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppDesignTokens.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(id = R.string.total_call_records_fmt, callLogs.size),
                        fontSize = 13.sp,
                        color = AppDesignTokens.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                SlateStatusBadge(
                    text = stringResource(id = R.string.shown_fmt, filteredLogs.size),
                    textColor = AppDesignTokens.Primary,
                    backgroundColor = AppDesignTokens.PrimaryBg
                )
            }
        }

        // Dark Rounded Search Bar
        GuardianSearchField(
            query = searchQuery,
            onQueryChange = onSearchChange,
            placeholder = stringResource(id = R.string.search_contact_phone)
        )

        // Unified Dark Filter Chips (No white unselected chips)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SlateFilterChip(
                selected = selectedTypeFilter == "ALL",
                onClick = { onFilterChange("ALL") },
                label = stringResource(id = R.string.filter_all)
            )
            SlateFilterChip(
                selected = selectedTypeFilter == "INCOMING",
                onClick = { onFilterChange("INCOMING") },
                label = stringResource(id = R.string.filter_incoming)
            )
            SlateFilterChip(
                selected = selectedTypeFilter == "OUTGOING",
                onClick = { onFilterChange("OUTGOING") },
                label = stringResource(id = R.string.filter_outgoing)
            )
            SlateFilterChip(
                selected = selectedTypeFilter == "MISSED",
                onClick = { onFilterChange("MISSED") },
                label = stringResource(id = R.string.filter_missed)
            )
        }

        if (isLoading && filteredLogs.isEmpty()) {
            GuardianLoadingState(
                title = stringResource(id = R.string.loading_call_logs),
                subtitle = stringResource(id = R.string.loading_call_logs_sub),
                accentColor = AppDesignTokens.Primary,
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = bottomScrollPadding)
            )
        } else if (filteredLogs.isEmpty()) {
            GuardianEmptyState(
                icon = Icons.Rounded.Call,
                title = stringResource(id = R.string.no_call_records),
                subtitle = stringResource(id = R.string.no_call_records_sub),
                accentColor = AppDesignTokens.Primary,
                modifier = Modifier
                    .weight(1f)
                    .padding(bottom = bottomScrollPadding)
            )
        } else {
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = bottomScrollPadding),
                modifier = Modifier.weight(1f)
            ) {
                items(groupedLogs, key = { it.label }) { group ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SlateSectionHeader(
                            title = group.label,
                            trailingText = "${group.logs.size}"
                        )
                        SlateCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                group.logs.forEachIndexed { index, log ->
                                    CallLogItemRow(
                                        callLog = log,
                                        onFetchCallAudio = onFetchCallAudio
                                    )
                                    if (index < group.logs.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            thickness = 1.dp,
                                            color = AppDesignTokens.SubtleDivider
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
}

private fun groupCallsByDate(logs: List<CallLogItem>): List<CallDateGroup> {
    if (logs.isEmpty()) return emptyList()
    val todayCal = Calendar.getInstance()
    val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())

    val grouped = LinkedHashMap<String, MutableList<CallLogItem>>()
    for (log in logs) {
        val logCal = Calendar.getInstance().apply { timeInMillis = log.timestamp }
        val label = when {
            isSameDay(logCal, todayCal) -> "Today"
            isSameDay(logCal, yesterdayCal) -> "Yesterday"
            else -> dateFormat.format(Date(log.timestamp))
        }
        grouped.getOrPut(label) { mutableListOf() }.add(log)
    }
    return grouped.entries.map { (label, items) -> CallDateGroup(label, items) }
}

private fun isSameDay(a: Calendar, b: Calendar): Boolean {
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

@Composable
fun CallLogRow(
    callLog: CallLogItem,
    onFetchCallAudio: (suspend (CallLogItem) -> String?)? = null
) {
    SlateCard(modifier = Modifier.fillMaxWidth()) {
        CallLogItemRow(
            callLog = callLog,
            onFetchCallAudio = onFetchCallAudio
        )
    }
}

@Composable
private fun CallLogItemRow(
    callLog: CallLogItem,
    onFetchCallAudio: (suspend (CallLogItem) -> String?)? = null
) {
    val timeStr = remember(callLog.timestamp) {
        SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(callLog.timestamp))
    }

    val durationStr = remember(callLog.durationSeconds) {
        formatCallDuration(callLog.durationSeconds)
    }

    val (badgeColor, badgeBg, badgeText, icon) = when (callLog.callType.uppercase()) {
        "OUTGOING" -> Quad(
            AppDesignTokens.Primary,
            AppDesignTokens.PrimaryBg,
            stringResource(id = R.string.filter_outgoing),
            Icons.AutoMirrored.Rounded.CallMade
        )
        "INCOMING" -> Quad(
            AppDesignTokens.Success,
            AppDesignTokens.SuccessBg,
            stringResource(id = R.string.filter_incoming),
            Icons.AutoMirrored.Rounded.CallReceived
        )
        "MISSED" -> Quad(
            AppDesignTokens.Warning,
            AppDesignTokens.WarningBg,
            stringResource(id = R.string.filter_missed),
            Icons.AutoMirrored.Rounded.CallMissed
        )
        else -> Quad(
            AppDesignTokens.Destructive,
            AppDesignTokens.DestructiveBg,
            stringResource(id = R.string.call_rejected),
            Icons.Rounded.CallEnd
        )
    }

    val hasRecording = callLog.hasRecording || callLog.audioBase64.isNotBlank()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var resolvedAudioBase64 by remember(callLog.logId, callLog.audioBase64) {
        mutableStateOf(callLog.audioBase64)
    }
    var isFetchingAudio by remember(callLog.logId) { mutableStateOf(false) }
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

    fun startPlayerWithAudio(audioData: String, autoPlay: Boolean) {
        playbackError = null
        val result = createCallAudioPlayer(
            context = context,
            base64Audio = audioData,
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

    fun startOrPreparePlayer(autoPlay: Boolean) {
        val cached = resolvedAudioBase64
        if (cached.isNotBlank()) {
            startPlayerWithAudio(cached, autoPlay)
            return
        }
        if (isFetchingAudio) return
        playbackError = null
        coroutineScope.launch {
            isFetchingAudio = true
            val fetched = try {
                onFetchCallAudio?.invoke(callLog).orEmpty()
            } catch (_: Exception) {
                ""
            }
            isFetchingAudio = false
            if (fetched.isNotBlank()) {
                resolvedAudioBase64 = fetched
                startPlayerWithAudio(fetched, autoPlay)
            } else {
                playbackError = "Recording unavailable."
            }
        }
    }

    fun triggerAudioDownload() {
        val safeCaller = callLog.callerName.ifBlank { callLog.phoneNumber }
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date(callLog.timestamp))
        val fileName = "Call_${safeCaller}_$ts.m4a"
        val cached = resolvedAudioBase64
        if (cached.isNotBlank()) {
            MediaDownloadHelper.downloadAudio(context, cached, fileName)
            return
        }
        if (isFetchingAudio) return
        coroutineScope.launch {
            isFetchingAudio = true
            val fetched = try {
                onFetchCallAudio?.invoke(callLog).orEmpty()
            } catch (_: Exception) {
                ""
            }
            isFetchingAudio = false
            if (fetched.isNotBlank()) {
                resolvedAudioBase64 = fetched
                MediaDownloadHelper.downloadAudio(context, fetched, fileName)
            } else {
                playbackError = "Recording unavailable."
            }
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

    val displayName = callLog.callerName.ifBlank { callLog.phoneNumber }
    val showSubtitleNumber = callLog.callerName.isNotBlank() && callLog.phoneNumber.isNotBlank() && callLog.callerName != callLog.phoneNumber

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Semantic Direction Icon Badge
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = badgeText,
                    tint = badgeColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Contact Name + Number / Duration
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AppDesignTokens.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (showSubtitleNumber) {
                        "${callLog.phoneNumber} • $durationStr"
                    } else {
                        durationStr
                    },
                    fontSize = 12.sp,
                    color = AppDesignTokens.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Right-aligned Time + Compact Status Pill (+ optional audio action)
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = timeStr,
                    fontSize = 11.sp,
                    color = AppDesignTokens.TextMuted,
                    maxLines = 1
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hasRecording) {
                        Surface(
                            onClick = {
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
                            modifier = Modifier.size(26.dp),
                            shape = CircleShape,
                            color = if (isPlayerExpanded) AppDesignTokens.Primary else AppDesignTokens.MutedSurface
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isFetchingAudio) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        strokeWidth = 1.8.dp,
                                        color = if (isPlayerExpanded) AppDesignTokens.OnPrimary else AppDesignTokens.Primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Toggle Call Recording Player",
                                        tint = if (isPlayerExpanded) AppDesignTokens.OnPrimary else AppDesignTokens.Primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = { triggerAudioDownload() },
                            modifier = Modifier.size(26.dp),
                            shape = CircleShape,
                            color = AppDesignTokens.MutedSurface
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Download,
                                    contentDescription = "Download Call Recording",
                                    tint = AppDesignTokens.TextSecondary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }

                    SlateStatusBadge(
                        text = badgeText,
                        textColor = badgeColor,
                        backgroundColor = badgeBg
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
                    onDownload = { triggerAudioDownload() },
                )

                if (playbackError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = playbackError!!,
                        fontSize = 11.sp,
                        color = AppDesignTokens.Destructive
                    )
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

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

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = AppDesignTokens.MutedSurface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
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
                    imageVector = Icons.Rounded.SkipPrevious,
                    contentDescription = "Back 5s",
                    tint = AppDesignTokens.TextPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(AppDesignTokens.Primary)
                    .clickable(onClick = onTogglePlayPause),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = AppDesignTokens.OnPrimary,
                    modifier = Modifier.size(19.dp),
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
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "Forward 5s",
                    tint = AppDesignTokens.TextPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Text(
                text = formatPlayerTime(currentPositionMs),
                color = AppDesignTokens.TextPrimary,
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
                color = AppDesignTokens.TextMuted,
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
                        Icons.AutoMirrored.Rounded.VolumeOff
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    contentDescription = "Mute or Unmute",
                    tint = AppDesignTokens.TextSecondary,
                    modifier = Modifier.size(16.dp),
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            CompactTrackSlider(
                value = volume,
                onValueChange = onVolumeChange,
                modifier = Modifier
                    .width(40.dp)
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
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Download Recording",
                        tint = AppDesignTokens.Primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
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
    val trackColor = AppDesignTokens.CardBorder
    val activeColor = AppDesignTokens.Primary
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
            color = trackColor,
            start = Offset(startX, centerY),
            end = Offset(endX, centerY),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round,
        )
        if (activeX > startX) {
            drawLine(
                color = activeColor,
                start = Offset(startX, centerY),
                end = Offset(activeX, centerY),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
        drawCircle(
            color = activeColor,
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
