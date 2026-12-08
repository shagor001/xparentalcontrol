package com.example.x_parentalcontrol.service

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.device.CallLogRepository
import com.example.x_parentalcontrol.core.firebase.FirebaseAuthRepository
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.model.CallLogItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.Collections
import java.util.Locale
import java.util.UUID

/**
 * Reliable, Android 10–15 compatible call recording coordinator.
 *
 * Key design choices:
 * - Does NOT launch a background `foregroundServiceType="microphone"` service from BroadcastReceiver,
 *   which Android 14+ (targetSdk 35) blocks with ForegroundServiceStartNotAllowedException / SecurityException.
 * - Uses [FamilyGuardAccessibilityService.activeInstance] context when active (which carries the
 *   AccessibilityService AttributionSource so Android's AudioPolicyService allows VOICE_RECOGNITION
 *   capture during active calls), falling back to [AppLockService.activeInstance] or applicationContext.
 * - Records mono 16 kbps / 16 kHz AAC with a 680 KB max-file-size cap (~5.5 minutes) so recordings
 *   always produce a valid playable M4A within Firestore's 940,000-char Base64 document limit.
 * - Always polls for OEM / MIUI / Samsung / Pixel built-in two-way call recordings on hangup even
 *   if live mic capture fails or RECORD_AUDIO is not granted.
 * - Deduplicates events received from both static [com.example.x_parentalcontrol.receiver.CallReceiver]
 *   and dynamic listeners inside [AppLockService].
 */
object CallRecordingManager {

    private const val TAG = "CallRecordingManager"
    private const val CALL_SYNC_PREFS = "xparental_call_sync"
    private const val KEY_LAST_SYNCED_CALL_TS = "last_synced_call_ts"
    private const val MAX_FIRESTORE_BASE64_LEN = 940_000
    private const val PREFERRED_MAX_OEM_BASE64_LEN = 450_000 // Prefer compact mic recording if OEM file is oversized
    private const val MAX_RECORDING_FILE_BYTES = 250_000L // ~333k Base64 chars (~4+ min at 8 kbps voice)
    private const val MIN_VALID_AUDIO_BYTES = 512L
    private const val SYSTEM_REC_POLL_ATTEMPTS = 7
    private const val SYSTEM_REC_POLL_INTERVAL_MS = 1000L

    private val CALL_REC_PATH_KEYWORDS = listOf(
        "call_rec",
        "callrec",
        "call record",
        "call_record",
        "call recordings",
        "callrecordings",
        "recordings/call",
        "sound_recorder/call",
        "record/call",
        "recorder/call",
        "sounds/callrecord",
        "/call/",
    )

    private val SYSTEM_CALL_REC_DIRS = listOf(
        "MIUI/sound_recorder/call_rec",
        "Recordings/Call",
        "Recordings/Call Recordings",
        "Music/Recordings/Call Recordings",
        "Record/Call",
        "Recorder/Call",
        "Sounds/CallRecord",
        "Sounds/CallRecordings",
        "Call",
        "CallRecordings",
    )

    private val AUDIO_EXTENSIONS = setOf(
        "mp3", "m4a", "aac", "amr", "3gp", "3gpp", "ogg", "wav", "opus"
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val authRepo = FirebaseAuthRepository()
    private val firestoreRepo = FirestoreRepository()
    private val lock = Any()

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var maxFileSizeReached: Boolean = false
    private var isCallActive: Boolean = false
    private var recordingStartTime: Long = 0L
    private var pendingDirection: String? = null
    private var pendingNumber: String = ""
    private var currentCallType: String = "CALL"
    private var lastIdleHandledAt: Long = 0L

    // Track logIds we already attached audio to in this process so metadata syncs don't re-upload blobs
    private val uploadedRecordedLogIds: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    fun onCallRinging(rawNumber: String?) {
        synchronized(lock) {
            pendingDirection = "INCOMING"
            val cleaned = rawNumber?.trim().orEmpty()
            if (cleaned.isNotBlank()) {
                pendingNumber = cleaned
            }
        }
    }

    fun onCallConnected(context: Context, rawNumber: String?, explicitDirection: String? = null) {
        val appContext = context.applicationContext
        val resolvedNumber: String
        val resolvedDirection: String

        synchronized(lock) {
            val cleaned = rawNumber?.trim().orEmpty()
            if (cleaned.isNotBlank() && cleaned != "Call Contact") {
                pendingNumber = cleaned
            }
            resolvedDirection = explicitDirection
                ?: pendingDirection
                ?: "OUTGOING"
            pendingDirection = resolvedDirection
            currentCallType = resolvedDirection
            resolvedNumber = pendingNumber.ifBlank { "Call Contact" }

            if (isCallActive) {
                // Already active (deduplicate between static CallReceiver & dynamic AppLockService listener)
                return
            }
            isCallActive = true
            recordingStartTime = System.currentTimeMillis()
        }

        scope.launch {
            try {
                val prefsManager = PreferencesManager(appContext)
                val role = prefsManager.roleFlow.first()
                val familyId = prefsManager.familyIdFlow.first()
                val deviceId = prefsManager.deviceIdFlow.first()
                if (role != "CHILD" || familyId.isBlank() || deviceId.isBlank()) {
                    synchronized(lock) { isCallActive = false }
                    return@launch
                }

                startMicCaptureIfPermitted(appContext, resolvedNumber)
            } catch (e: Exception) {
                Log.w(TAG, "Error preparing call recording: ${e.message}")
            }
        }
    }

    fun onCallEnded(context: Context): Job? {
        val appContext = context.applicationContext
        val now = System.currentTimeMillis()

        val activeRecorder: MediaRecorder?
        val localTempFile: File?
        val wasMaxSizeReached: Boolean
        val capturedStartTime: Long
        val capturedNumber: String
        val capturedCallType: String

        synchronized(lock) {
            val wasActive = isCallActive
            if (!wasActive && (now - lastIdleHandledAt) < 2500L) {
                // Deduplicate back-to-back IDLE broadcasts from static + dynamic receivers
                return null
            }
            lastIdleHandledAt = now
            isCallActive = false

            activeRecorder = recorder
            recorder = null
            localTempFile = outputFile
            outputFile = null
            wasMaxSizeReached = maxFileSizeReached
            maxFileSizeReached = false

            capturedStartTime = if (recordingStartTime > 0L) recordingStartTime else (now - 10_000L)
            recordingStartTime = 0L
            capturedNumber = pendingNumber
            pendingNumber = ""
            capturedCallType = currentCallType
            pendingDirection = null
            currentCallType = "CALL"
        }

        // Stop MediaRecorder synchronously on the current thread/worker before launching upload
        if (activeRecorder != null) {
            try {
                if (!wasMaxSizeReached) {
                    activeRecorder.stop()
                }
            } catch (e: Exception) {
                Log.w(TAG, "MediaRecorder stop warning: ${e.message}")
            } finally {
                try {
                    activeRecorder.release()
                } catch (_: Exception) {}
            }
        }

        return scope.launch {
            try {
                val prefsManager = PreferencesManager(appContext)
                val role = prefsManager.roleFlow.first()
                val familyId = prefsManager.familyIdFlow.first()
                val deviceId = prefsManager.deviceIdFlow.first()
                if (role != "CHILD" || familyId.isBlank() || deviceId.isBlank()) {
                    localTempFile?.delete()
                    return@launch
                }

                val durationSecs = ((System.currentTimeMillis() - capturedStartTime) / 1000L).coerceAtLeast(1L)
                val micFallbackBase64 = encodeFileToBase64(localTempFile)
                if (localTempFile != null) {
                    Log.i(
                        TAG,
                        "Mic call recording finished: bytes=${localTempFile.length()}, encoded=${micFallbackBase64?.length ?: 0}"
                    )
                    localTempFile.delete()
                }

                // Allow Android's CallLog provider and OEM dialer recorder to flush the completed call
                delay(1500L)

                authRepo.ensureChildAnonymousAuth()
                val callLogRepo = CallLogRepository(appContext)

                // Fetch latest call logs (retry briefly if the just-ended call hasn't committed yet)
                var latestLogs = callLogRepo.fetchLatestCallLogs(10)
                var matchedLog = findMatchingCallLog(latestLogs, capturedStartTime, capturedNumber)
                if (matchedLog == null && callLogRepo.hasCallLogAccess()) {
                    delay(1200L)
                    latestLogs = callLogRepo.fetchLatestCallLogs(10)
                    matchedLog = findMatchingCallLog(latestLogs, capturedStartTime, capturedNumber)
                }

                val resolvedPhoneForSearch = matchedLog?.phoneNumber?.takeIf { it.isNotBlank() } ?: capturedNumber
                val resolvedStartForSearch = matchedLog?.timestamp?.takeIf { it > 0L } ?: capturedStartTime

                // Trigger MediaScanner on any known OEM call-recording directories before polling
                triggerOemDirMediaScan(appContext, resolvedStartForSearch - 30_000L)

                // Poll for OEM / MIUI / Samsung / Pixel built-in two-way call recording
                val systemRecordingBase64 = pollForSystemCallRecording(
                    context = appContext,
                    callStartTimeMs = resolvedStartForSearch,
                    phoneNumber = resolvedPhoneForSearch
                )

                val selectedAudioBase64 = selectBestAudioPayload(
                    systemRecordingBase64 = systemRecordingBase64,
                    micFallbackBase64 = micFallbackBase64
                )

                if (selectedAudioBase64.isNotBlank()) {
                    val targetLog = if (matchedLog != null) {
                        matchedLog.copy(
                            deviceId = deviceId,
                            audioBase64 = selectedAudioBase64
                        )
                    } else {
                        CallLogItem(
                            logId = UUID.randomUUID().toString(),
                            deviceId = deviceId,
                            callerName = capturedNumber.ifBlank { "Call Contact" },
                            phoneNumber = capturedNumber.ifBlank { "Unknown" },
                            callType = capturedCallType,
                            durationSeconds = durationSecs,
                            audioBase64 = selectedAudioBase64,
                            timestamp = capturedStartTime,
                        )
                    }
                    val uploadRes = firestoreRepo.uploadCallLog(familyId, targetLog)
                    if (uploadRes.isSuccess) {
                        uploadedRecordedLogIds.add(targetLog.logId)
                        Log.i(
                            TAG,
                            "Uploaded call recording for logId=${targetLog.logId} (${selectedAudioBase64.length} chars)"
                        )
                    } else {
                        Log.e(
                            TAG,
                            "Failed uploading call recording for logId=${targetLog.logId}: ${uploadRes.exceptionOrNull()?.message}"
                        )
                    }
                } else {
                    Log.w(TAG, "No call audio captured (neither OEM system recording nor mic fallback available).")
                }

                // Upload only newly created call logs (avoid re-writing already-synced calls on every hangup)
                val syncPrefs = appContext.getSharedPreferences(CALL_SYNC_PREFS, Context.MODE_PRIVATE)
                val lastSyncedCallTs = syncPrefs.getLong(KEY_LAST_SYNCED_CALL_TS, 0L)
                val uploadedId = matchedLog?.logId
                var maxSyncedTs = maxOf(lastSyncedCallTs, matchedLog?.timestamp ?: 0L)
                var uploadedCount = if (selectedAudioBase64.isNotBlank()) 1 else 0

                for (log in latestLogs) {
                    if (log.logId == uploadedId && selectedAudioBase64.isNotBlank()) continue

                    val isNewCall = log.timestamp > lastSyncedCallTs
                    var backfillAudio = ""
                    if (log.durationSeconds > 0L &&
                        !uploadedRecordedLogIds.contains(log.logId) &&
                        (System.currentTimeMillis() - log.timestamp) <= 24 * 60 * 60 * 1000L &&
                        hasAudioReadPermission(appContext)
                    ) {
                        val oemMatch = findOemRecordingForHistoricalCall(appContext, log)
                        if (oemMatch != null && oemMatch.length <= PREFERRED_MAX_OEM_BASE64_LEN) {
                            backfillAudio = oemMatch
                            uploadedRecordedLogIds.add(log.logId)
                            Log.i(TAG, "Backfilled OEM recording for call logId=${log.logId}")
                        }
                    }

                    // Skip re-uploading already-synced call metadata unless we attached fresh audio
                    if (!isNewCall && backfillAudio.isBlank()) continue

                    val fullLog = log.copy(deviceId = deviceId, audioBase64 = backfillAudio)
                    val res = firestoreRepo.uploadCallLog(familyId, fullLog)
                    if (res.isSuccess) {
                        uploadedCount++
                        if (log.timestamp > maxSyncedTs) {
                            maxSyncedTs = log.timestamp
                        }
                    }
                }

                if (maxSyncedTs > lastSyncedCallTs) {
                    syncPrefs.edit().putLong(KEY_LAST_SYNCED_CALL_TS, maxSyncedTs).apply()
                }

                Log.i(TAG, "Synced $uploadedCount new/updated call log(s) to Firestore (out of ${latestLogs.size} checked).")
            } catch (e: Exception) {
                Log.e(TAG, "Failed finalizing/uploading call logs & recording: ${e.message}")
            }
        }
    }

    /**
     * One-shot backfill on child service startup: scans recent OEM/MIUI call recordings from the
     * last 24 hours and attaches any matching audio files to recent CallLog entries.
     */
    fun syncRecentOemRecordings(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            try {
                if (!hasAudioReadPermission(appContext)) return@launch
                val prefsManager = PreferencesManager(appContext)
                val role = prefsManager.roleFlow.first()
                val familyId = prefsManager.familyIdFlow.first()
                val deviceId = prefsManager.deviceIdFlow.first()
                if (role != "CHILD" || familyId.isBlank() || deviceId.isBlank()) return@launch

                val callLogRepo = CallLogRepository(appContext)
                if (!callLogRepo.hasCallLogAccess()) return@launch

                val logs = callLogRepo.fetchLatestCallLogs(10)
                if (logs.isEmpty()) return@launch

                triggerOemDirMediaScan(appContext, System.currentTimeMillis() - 24 * 60 * 60 * 1000L)
                delay(800L)

                authRepo.ensureChildAnonymousAuth()
                var backfilled = 0
                for (log in logs) {
                    if (log.durationSeconds <= 0L) continue
                    if (uploadedRecordedLogIds.contains(log.logId)) continue
                    if ((System.currentTimeMillis() - log.timestamp) > 24 * 60 * 60 * 1000L) continue

                    val oemMatch = findOemRecordingForHistoricalCall(appContext, log)
                    if (oemMatch != null && oemMatch.length <= MAX_FIRESTORE_BASE64_LEN) {
                        val res = firestoreRepo.uploadCallLog(
                            familyId,
                            log.copy(deviceId = deviceId, audioBase64 = oemMatch)
                        )
                        if (res.isSuccess) {
                            uploadedRecordedLogIds.add(log.logId)
                            backfilled++
                        }
                    }
                }
                if (backfilled > 0) {
                    Log.i(TAG, "Backfilled $backfilled OEM call recording(s) on startup.")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Startup OEM call recording backfill failed: ${e.message}")
            }
        }
    }

    private fun startMicCaptureIfPermitted(appContext: Context, number: String) {
        val hasMicPerm = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasMicPerm) {
            Log.w(TAG, "RECORD_AUDIO not granted; skipping live mic capture (will check OEM call recording on hangup).")
            return
        }

        synchronized(lock) {
            if (!isCallActive || recorder != null) return

            val tempFile = File(appContext.cacheDir, "call_rec_${System.currentTimeMillis()}.m4a")
            val recorderContext = FamilyGuardAccessibilityService.activeInstance
                ?: AppLockService.activeInstance
                ?: appContext

            // Try VOICE_RECOGNITION first (exempted for active AccessibilityService on Android 10–15),
            // then VOICE_COMMUNICATION, then MIC.
            val candidateSources = listOf(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                MediaRecorder.AudioSource.MIC,
            )

            for (source in candidateSources) {
                var candidate: MediaRecorder? = null
                try {
                    candidate = createConfiguredRecorder(recorderContext, source, tempFile.absolutePath)
                    candidate.setOnInfoListener { _, what, _ ->
                        if (what == MediaRecorder.MEDIA_RECORDER_INFO_MAX_FILESIZE_REACHED) {
                            Log.i(TAG, "Call recording reached Firestore-safe size cap ($MAX_RECORDING_FILE_BYTES bytes); preserving audio.")
                            synchronized(lock) {
                                maxFileSizeReached = true
                            }
                        }
                    }
                    candidate.prepare()
                    candidate.start()
                    recorder = candidate
                    outputFile = tempFile
                    maxFileSizeReached = false
                    Log.i(
                        TAG,
                        "Started live call audio recording for $number (source=$source, ctx=${recorderContext.javaClass.simpleName})"
                    )
                    return
                } catch (e: Exception) {
                    Log.w(TAG, "AudioSource $source failed with ${recorderContext.javaClass.simpleName}: ${e.message}")
                    try {
                        candidate?.release()
                    } catch (_: Exception) {}
                }
            }

            try {
                tempFile.delete()
            } catch (_: Exception) {}
            Log.e(TAG, "All mic audio sources failed for live capture; will check OEM system call recording on hangup.")
        }
    }

    private fun createConfiguredRecorder(context: Context, audioSource: Int, outputPath: String): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }.apply {
            setAudioSource(audioSource)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioChannels(1)
            setAudioEncodingBitRate(8_000)
            setAudioSamplingRate(8_000)
            setMaxFileSize(MAX_RECORDING_FILE_BYTES)
            setOutputFile(outputPath)
        }
    }

    private fun selectBestAudioPayload(
        systemRecordingBase64: String?,
        micFallbackBase64: String?
    ): String {
        val validMic = micFallbackBase64?.takeIf { it.length <= MAX_FIRESTORE_BASE64_LEN }
        return when {
            systemRecordingBase64 != null && systemRecordingBase64.length <= PREFERRED_MAX_OEM_BASE64_LEN -> {
                Log.i(TAG, "Using OEM system call recording (${systemRecordingBase64.length} chars)")
                systemRecordingBase64
            }
            validMic != null -> {
                if (systemRecordingBase64 != null) {
                    Log.i(
                        TAG,
                        "OEM recording (${systemRecordingBase64.length} chars) exceeds compact target; using low-bitrate mic recording (${validMic.length} chars)."
                    )
                } else {
                    Log.i(TAG, "Using low-bitrate mic call recording (${validMic.length} chars)")
                }
                validMic
            }
            systemRecordingBase64 != null && systemRecordingBase64.length <= MAX_FIRESTORE_BASE64_LEN -> {
                Log.i(TAG, "Using OEM system call recording fallback (${systemRecordingBase64.length} chars)")
                systemRecordingBase64
            }
            else -> {
                if (micFallbackBase64 != null) {
                    Log.w(TAG, "Mic call recording (${micFallbackBase64.length} chars) exceeds Firestore doc cap.")
                }
                ""
            }
        }
    }

    private fun findMatchingCallLog(
        logs: List<CallLogItem>,
        capturedStartTime: Long,
        capturedNumber: String
    ): CallLogItem? {
        if (logs.isEmpty()) return null
        val minTs = capturedStartTime - 120_000L
        val digits = capturedNumber.filter { it.isDigit() }
        val suffix = if (digits.length >= 6) digits.takeLast(6) else digits

        // 1. Prefer number match + non-zero duration within time window
        if (suffix.length >= 4) {
            logs.firstOrNull { log ->
                log.timestamp >= minTs &&
                    log.durationSeconds > 0L &&
                    log.phoneNumber.filter { it.isDigit() }.endsWith(suffix)
            }?.let { return it }
        }

        // 2. Any non-zero duration call within time window
        logs.firstOrNull { log ->
            log.timestamp >= minTs && log.durationSeconds > 0L
        }?.let { return it }

        // 3. Any call within time window
        return logs.firstOrNull { it.timestamp >= minTs }
    }

    private fun hasAudioReadPermission(context: Context): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
    }

    private suspend fun pollForSystemCallRecording(
        context: Context,
        callStartTimeMs: Long,
        phoneNumber: String
    ): String? {
        if (!hasAudioReadPermission(context)) {
            Log.w(TAG, "Missing READ_MEDIA_AUDIO / READ_EXTERNAL_STORAGE; skipping OEM call recording lookup.")
            return null
        }

        val digits = phoneNumber.filter { it.isDigit() }
        val numberSuffix = if (digits.length >= 6) digits.takeLast(6) else digits
        val windowStartMs = (callStartTimeMs - 30_000L).coerceAtLeast(0L)

        for (attempt in 0 until SYSTEM_REC_POLL_ATTEMPTS) {
            val found = queryMediaStoreCallRecording(context, windowStartMs, Long.MAX_VALUE, numberSuffix, requireNumberMatch = false)
                ?: scanOemCallRecordingDirs(context, windowStartMs, Long.MAX_VALUE, numberSuffix, requireNumberMatch = false)
            if (found != null) {
                return found
            }
            if (attempt < SYSTEM_REC_POLL_ATTEMPTS - 1) {
                delay(SYSTEM_REC_POLL_INTERVAL_MS)
            }
        }
        return null
    }

    private suspend fun findOemRecordingForHistoricalCall(
        context: Context,
        callLog: CallLogItem
    ): String? {
        val digits = callLog.phoneNumber.filter { it.isDigit() }
        val numberSuffix = if (digits.length >= 6) digits.takeLast(6) else digits
        val windowStartMs = (callLog.timestamp - 15_000L).coerceAtLeast(0L)
        val windowEndMs = callLog.timestamp + (callLog.durationSeconds * 1000L) + 90_000L

        return queryMediaStoreCallRecording(
            context = context,
            windowStartMs = windowStartMs,
            windowEndMs = windowEndMs,
            numberSuffix = numberSuffix,
            requireNumberMatch = numberSuffix.length >= 6
        ) ?: scanOemCallRecordingDirs(
            context = context,
            windowStartMs = windowStartMs,
            windowEndMs = windowEndMs,
            numberSuffix = numberSuffix,
            requireNumberMatch = numberSuffix.length >= 6
        )
    }

    private suspend fun queryMediaStoreCallRecording(
        context: Context,
        windowStartMs: Long,
        windowEndMs: Long,
        numberSuffix: String,
        requireNumberMatch: Boolean
    ): String? {
        val minEpochSec = (windowStartMs / 1000L).coerceAtLeast(0L).toString()
        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.RELATIVE_PATH,
        ).apply {
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.DATE_MODIFIED} >= ? OR ${MediaStore.Audio.Media.DATE_ADDED} >= ?"
        val selectionArgs = arrayOf(minEpochSec, minEpochSec)
        val sortOrder = "${MediaStore.Audio.Media.DATE_MODIFIED} DESC"

        try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder,
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
                val nameIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val mimeIdx = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val modIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_MODIFIED)
                val addedIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                val relPathIdx = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                @Suppress("DEPRECATION")
                val dataIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

                var fallbackCandidateUri: Pair<Uri, String>? = null

                while (cursor.moveToNext()) {
                    val id = if (idIdx != -1) cursor.getLong(idIdx) else continue
                    val displayName = if (nameIdx != -1) cursor.getString(nameIdx).orEmpty() else ""
                    val size = if (sizeIdx != -1) cursor.getLong(sizeIdx) else 0L
                    if (size < MIN_VALID_AUDIO_BYTES) continue

                    val dateModMs = (if (modIdx != -1) cursor.getLong(modIdx) else 0L) * 1000L
                    val dateAddedMs = (if (addedIdx != -1) cursor.getLong(addedIdx) else 0L) * 1000L
                    val bestTimeMs = maxOf(dateModMs, dateAddedMs)
                    if (windowEndMs != Long.MAX_VALUE && bestTimeMs > windowEndMs) continue

                    val mimeType = if (mimeIdx != -1) cursor.getString(mimeIdx).orEmpty() else ""
                    val relPath = if (relPathIdx != -1) cursor.getString(relPathIdx).orEmpty() else ""
                    val dataPath = if (dataIdx != -1) cursor.getString(dataIdx).orEmpty() else ""

                    val combinedLower = "$relPath/$dataPath/$displayName".lowercase(Locale.US)
                    val isCallRecPath = CALL_REC_PATH_KEYWORDS.any { combinedLower.contains(it) }
                    val isMiuiPrefix = displayName.lowercase(Locale.US).startsWith("call@")
                    val matchesNumber = (numberSuffix.length >= 6) && displayName.filter { it.isDigit() }.contains(numberSuffix)

                    if (!isCallRecPath && !isMiuiPrefix && !matchesNumber) continue
                    if (requireNumberMatch && !matchesNumber) continue

                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val resolvedMime = resolveAudioMime(mimeType, displayName)
                    if (matchesNumber) {
                        val bytes = readStableMediaStoreBytes(context, uri)
                        if (bytes != null && bytes.size >= MIN_VALID_AUDIO_BYTES) {
                            return "data:$resolvedMime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
                        }
                    } else if (fallbackCandidateUri == null) {
                        fallbackCandidateUri = uri to resolvedMime
                    }
                }

                if (fallbackCandidateUri != null) {
                    val bytes = readStableMediaStoreBytes(context, fallbackCandidateUri.first)
                    if (bytes != null && bytes.size >= MIN_VALID_AUDIO_BYTES) {
                        return "data:${fallbackCandidateUri.second};base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "MediaStore call recording query failed: ${e.message}")
        }
        return null
    }

    private suspend fun readStableMediaStoreBytes(context: Context, uri: Uri): ByteArray? {
        return try {
            val firstPass = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } ?: return null
            delay(250L)
            val secondPass = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } ?: return firstPass
            if (secondPass.size >= firstPass.size) secondPass else firstPass
        } catch (e: Exception) {
            Log.w(TAG, "Error reading MediaStore call recording $uri: ${e.message}")
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun triggerOemDirMediaScan(context: Context, minModifiedMs: Long) {
        try {
            val externalRoot = Environment.getExternalStorageDirectory() ?: return
            val recentPaths = mutableListOf<String>()
            for (relDir in SYSTEM_CALL_REC_DIRS) {
                val dir = File(externalRoot, relDir)
                if (!dir.exists() || !dir.isDirectory) continue
                val files = mutableListOf<File>()
                collectRecentAudioFiles(dir, minModifiedMs, depth = 0, out = files)
                for (f in files) {
                    recentPaths.add(f.absolutePath)
                }
            }
            if (recentPaths.isNotEmpty()) {
                MediaScannerConnection.scanFile(context, recentPaths.toTypedArray(), null, null)
            }
        } catch (_: Exception) {}
    }

    @Suppress("DEPRECATION")
    private suspend fun scanOemCallRecordingDirs(
        context: Context,
        windowStartMs: Long,
        windowEndMs: Long,
        numberSuffix: String,
        requireNumberMatch: Boolean
    ): String? {
        val externalRoot = Environment.getExternalStorageDirectory() ?: return null
        val candidates = mutableListOf<File>()

        for (relDir in SYSTEM_CALL_REC_DIRS) {
            val dir = File(externalRoot, relDir)
            if (!dir.exists() || !dir.isDirectory) continue
            collectRecentAudioFiles(dir, windowStartMs, depth = 0, out = candidates)
        }

        val filtered = candidates.filter { file ->
            val withinEnd = (windowEndMs == Long.MAX_VALUE) || (file.lastModified() <= windowEndMs)
            val matchesNumber = (numberSuffix.length >= 6) && file.name.filter { it.isDigit() }.contains(numberSuffix)
            withinEnd && (!requireNumberMatch || matchesNumber)
        }
        if (filtered.isEmpty()) return null

        val sorted = filtered.sortedWith(
            compareByDescending<File> {
                (numberSuffix.length >= 6) && it.name.filter { ch -> ch.isDigit() }.contains(numberSuffix)
            }.thenByDescending { it.lastModified() }
        )

        for (file in sorted) {
            if (file.canRead()) {
                try {
                    val firstBytes = withContext(Dispatchers.IO) {
                        FileInputStream(file).use { it.readBytes() }
                    }
                    delay(250L)
                    val secondBytes = withContext(Dispatchers.IO) {
                        FileInputStream(file).use { it.readBytes() }
                    }
                    val bytes = if (secondBytes.size >= firstBytes.size) secondBytes else firstBytes
                    if (bytes.size >= MIN_VALID_AUDIO_BYTES) {
                        val mime = resolveAudioMime("", file.name)
                        return "data:$mime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Direct read failed for ${file.absolutePath}: ${e.message}")
                }
            } else {
                try {
                    MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
                } catch (_: Exception) {}
            }
        }
        return null
    }

    private fun collectRecentAudioFiles(dir: File, minModifiedMs: Long, depth: Int, out: MutableList<File>) {
        val children = dir.listFiles() ?: return
        for (child in children) {
            if (child.isDirectory && depth < 1) {
                collectRecentAudioFiles(child, minModifiedMs, depth + 1, out)
            } else if (child.isFile && child.length() >= MIN_VALID_AUDIO_BYTES && child.lastModified() >= minModifiedMs) {
                val ext = child.extension.lowercase(Locale.US)
                if (ext in AUDIO_EXTENSIONS) {
                    out.add(child)
                }
            }
        }
    }

    private fun resolveAudioMime(mimeType: String, fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.US)
        return when {
            ext == "mp3" || mimeType.equals("audio/mpeg", ignoreCase = true) -> "audio/mp3"
            ext == "aac" || mimeType.equals("audio/aac", ignoreCase = true) -> "audio/aac"
            ext == "amr" || mimeType.contains("amr", ignoreCase = true) -> "audio/amr"
            ext == "3gp" || ext == "3gpp" || mimeType.contains("3gpp", ignoreCase = true) -> "audio/3gpp"
            ext == "ogg" || ext == "opus" || mimeType.contains("ogg", ignoreCase = true) -> "audio/ogg"
            ext == "wav" || mimeType.contains("wav", ignoreCase = true) -> "audio/wav"
            ext == "m4a" || ext == "mp4" || mimeType.contains("mp4", ignoreCase = true) -> "audio/m4a"
            mimeType.startsWith("audio/", ignoreCase = true) -> mimeType
            else -> "audio/m4a"
        }
    }

    private fun encodeFileToBase64(file: File?): String? {
        if (file == null || !file.exists() || file.length() < MIN_VALID_AUDIO_BYTES) return null
        return try {
            val bytes = FileInputStream(file).use { it.readBytes() }
            if (bytes.size < MIN_VALID_AUDIO_BYTES) return null
            "data:audio/m4a;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }
}
