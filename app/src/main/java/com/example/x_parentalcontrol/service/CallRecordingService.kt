package com.example.x_parentalcontrol.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.MediaRecorder
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.provider.MediaStore
import android.util.Base64
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.x_parentalcontrol.MainActivity
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.device.CallLogRepository
import com.example.x_parentalcontrol.core.firebase.FirebaseAuthRepository
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.model.CallLogItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.util.Locale
import java.util.UUID

class CallRecordingService : Service() {

    private val authRepo = FirebaseAuthRepository()
    private val firestoreRepo = FirestoreRepository()
    private val scope = CoroutineScope(Dispatchers.IO)

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var recordingStartTime: Long = 0L
    private var currentNumber: String = ""
    private var currentCallType: String = "CALL"

    @Volatile
    private var isFinishing: Boolean = false

    companion object {
        private const val TAG = "CallRecordingService"
        private const val NOTIFICATION_ID = 1002
        private const val CHANNEL_ID = "xparental_call_recorder_channel"
        private const val MAX_FIRESTORE_BASE64_LEN = 940_000
        private const val SYSTEM_REC_POLL_ATTEMPTS = 5
        private const val SYSTEM_REC_POLL_INTERVAL_MS = 700L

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
            "sounds/callrecord",
            "/call/",
        )

        private val SYSTEM_CALL_REC_DIRS = listOf(
            "MIUI/sound_recorder/call_rec",
            "Recordings/Call",
            "Recordings/Call Recordings",
            "Music/Recordings/Call Recordings",
            "Record/Call",
            "Sounds/CallRecord",
            "Call",
            "CallRecordings",
        )

        private val AUDIO_EXTENSIONS = setOf(
            "mp3", "m4a", "aac", "amr", "3gp", "3gpp", "ogg", "wav", "opus"
        )

        @Volatile
        var isServiceRunning: Boolean = false
            private set

        fun startRecording(context: Context, number: String, callType: String) {
            try {
                val intent = Intent(context, CallRecordingService::class.java).apply {
                    action = "START_RECORDING"
                    putExtra("EXTRA_NUMBER", number)
                    putExtra("EXTRA_CALL_TYPE", callType)
                }
                context.startForegroundService(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Error starting CallRecordingService: ${e.message}")
            }
        }

        fun stopRecording(context: Context) {
            if (!isServiceRunning) return
            try {
                val intent = Intent(context, CallRecordingService::class.java).apply {
                    action = "STOP_RECORDING"
                }
                context.startService(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Error stopping CallRecordingService: ${e.message}")
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        isServiceRunning = true
        createNotificationChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                startForeground(
                    NOTIFICATION_ID,
                    createNotification(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
                )
            } catch (e: SecurityException) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    Log.w(TAG, "Microphone FGS type restricted on Android 14+, stopping service cleanly: ${e.message}")
                    stopSelf()
                    return
                }
                Log.w(TAG, "Microphone FGS type restricted, falling back to default startForeground: ${e.message}")
                startForeground(NOTIFICATION_ID, createNotification())
            }
        } else {
            startForeground(NOTIFICATION_ID, createNotification())
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_NOT_STICKY

        when (action) {
            "START_RECORDING" -> {
                isFinishing = false
                val number = intent.getStringExtra("EXTRA_NUMBER") ?: ""
                if ((number.isNotBlank()) && (number != "Call Contact")) {
                    currentNumber = number
                } else if (currentNumber.isBlank()) {
                    currentNumber = number
                }
                currentCallType = intent.getStringExtra("EXTRA_CALL_TYPE") ?: currentCallType
                if (recordingStartTime == 0L) {
                    recordingStartTime = System.currentTimeMillis()
                }
                beginAudioCapture()
            }
            "STOP_RECORDING" -> {
                finishAudioCaptureAndUpload()
            }
        }

        return START_STICKY
    }

    private fun beginAudioCapture() {
        if (recorder != null) return

        outputFile = File(cacheDir, "call_rec_${System.currentTimeMillis()}.m4a")
        if (recordingStartTime == 0L) {
            recordingStartTime = System.currentTimeMillis()
        }

        // Try VOICE_RECOGNITION first (VOICE_COMMUNICATION opens VoIP stream which
        // Qualcomm HAL rejects during active GSM calls), then fall back to MIC.
        val candidateSources = listOf(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            MediaRecorder.AudioSource.MIC,
        )

        for (source in candidateSources) {
            try {
                recorder = createConfiguredRecorder(source, outputFile!!.absolutePath).apply {
                    prepare()
                    start()
                }
                Log.i(TAG, "Started call audio recording for $currentNumber using audioSource=$source")
                return
            } catch (e: Exception) {
                Log.w(TAG, "AudioSource $source failed for call recording: ${e.message}")
                try {
                    recorder?.release()
                } catch (_: Exception) {}
                recorder = null
            }
        }

        Log.e(TAG, "All mic audio sources failed for call recording; will check OEM system call recording on end.")
    }

    private fun createConfiguredRecorder(audioSource: Int, outputPath: String): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(applicationContext)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }.apply {
            setAudioSource(audioSource)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioEncodingBitRate(48000)
            setAudioSamplingRate(44100)
            setOutputFile(outputPath)
        }
    }

    private fun finishAudioCaptureAndUpload() {
        if (isFinishing) return
        isFinishing = true

        val capturedStartTime = if (recordingStartTime > 0L) recordingStartTime else System.currentTimeMillis()
        val capturedNumber = currentNumber
        val capturedCallType = currentCallType
        val localTempFile = outputFile
        outputFile = null

        val activeRecorder = recorder
        recorder = null
        if (activeRecorder != null) {
            try {
                activeRecorder.stop()
            } catch (e: Exception) {
                Log.w(TAG, "MediaRecorder stop warning: ${e.message}")
            } finally {
                try {
                    activeRecorder.release()
                } catch (_: Exception) {}
            }
        }

        scope.launch {
            try {
                val durationSecs = ((System.currentTimeMillis() - capturedStartTime) / 1000L).coerceAtLeast(1L)
                val micFallbackBase64 = encodeFileToBase64(localTempFile)
                localTempFile?.delete()

                // Give the OEM dialer/recorder (e.g. MIUI Auto Call Recording) time to flush & index its two-way file
                val systemRecordingBase64 = pollForSystemCallRecording(capturedStartTime, capturedNumber)

                val selectedAudioBase64 = when {
                    systemRecordingBase64 != null && systemRecordingBase64.length <= MAX_FIRESTORE_BASE64_LEN -> {
                        Log.i(TAG, "Using OEM system call recording! Base64 len: ${systemRecordingBase64.length}")
                        systemRecordingBase64
                    }
                    systemRecordingBase64 != null -> {
                        Log.w(
                            TAG,
                            "OEM system call recording Base64 (${systemRecordingBase64.length} chars) exceeds Firestore doc cap; checking mic fallback."
                        )
                        if ((micFallbackBase64 != null) && (micFallbackBase64.length <= MAX_FIRESTORE_BASE64_LEN)) {
                            micFallbackBase64
                        } else {
                            ""
                        }
                    }
                    (micFallbackBase64 != null) && (micFallbackBase64.length <= MAX_FIRESTORE_BASE64_LEN) -> {
                        Log.i(TAG, "No OEM system call recording found; using mic fallback. Base64 len: ${micFallbackBase64.length}")
                        micFallbackBase64
                    }
                    else -> {
                        if (micFallbackBase64 != null) {
                            Log.w(TAG, "Mic call recording Base64 (${micFallbackBase64.length} chars) exceeds Firestore doc cap; omitting audio payload.")
                        }
                        ""
                    }
                }

                if (selectedAudioBase64.isNotBlank()) {
                    val prefsManager = PreferencesManager(applicationContext)
                    val role = prefsManager.roleFlow.first()
                    val familyId = prefsManager.familyIdFlow.first()
                    val deviceId = prefsManager.deviceIdFlow.first()

                    if ((role == "CHILD") && familyId.isNotBlank() && deviceId.isNotBlank()) {
                        authRepo.ensureChildAnonymousAuth()

                        val callLogRepo = CallLogRepository(applicationContext)
                        var latestLog = callLogRepo
                            .fetchLatestCallLogs(1)
                            .firstOrNull { (it.timestamp >= capturedStartTime - 60_000L) }
                        if (latestLog == null) {
                            delay(1200L)
                            latestLog = callLogRepo
                                .fetchLatestCallLogs(1)
                                .firstOrNull { (it.timestamp >= capturedStartTime - 60_000L) }
                        }

                        val resolvedLogId = latestLog?.logId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                        val resolvedName = latestLog?.callerName?.takeIf { it.isNotBlank() } ?: capturedNumber
                        val resolvedNumber = latestLog?.phoneNumber?.takeIf { it.isNotBlank() } ?: capturedNumber
                        val resolvedType = latestLog?.callType?.takeIf { it.isNotBlank() } ?: capturedCallType
                        val resolvedDuration = latestLog?.durationSeconds?.takeIf { it > 0L } ?: durationSecs
                        val resolvedTimestamp = latestLog?.timestamp?.takeIf { it > 0L } ?: System.currentTimeMillis()

                        val callLog = CallLogItem(
                            logId = resolvedLogId,
                            deviceId = deviceId,
                            callerName = resolvedName,
                            phoneNumber = resolvedNumber,
                            callType = resolvedType,
                            durationSeconds = resolvedDuration,
                            audioBase64 = selectedAudioBase64,
                            timestamp = resolvedTimestamp,
                        )
                        firestoreRepo.uploadCallLog(familyId, callLog)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed finalizing/uploading call recording log: ${e.message}")
            } finally {
                recordingStartTime = 0L
                isFinishing = false
                stopSelf()
            }
        }
    }

    private suspend fun pollForSystemCallRecording(callStartTimeMs: Long, phoneNumber: String): String? {
        if (!hasAudioReadPermission()) {
            Log.w(TAG, "Missing audio storage permission (READ_EXTERNAL_STORAGE / READ_MEDIA_AUDIO); skipping OEM call recording lookup.")
            return null
        }

        val digits = phoneNumber.filter { it.isDigit() }
        val numberSuffix = if (digits.length >= 6) digits.takeLast(6) else digits

        for (attempt in 0 until SYSTEM_REC_POLL_ATTEMPTS) {
            val found = queryMediaStoreCallRecording(callStartTimeMs, numberSuffix)
                ?: scanOemCallRecordingDirs(callStartTimeMs, numberSuffix)
            if (found != null) {
                return found
            }
            if (attempt < SYSTEM_REC_POLL_ATTEMPTS - 1) {
                delay(SYSTEM_REC_POLL_INTERVAL_MS)
            }
        }
        return null
    }

    private fun hasAudioReadPermission(): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(applicationContext, perm) == PackageManager.PERMISSION_GRANTED
    }

    private suspend fun queryMediaStoreCallRecording(callStartTimeMs: Long, numberSuffix: String): String? {
        val minEpochSec = ((callStartTimeMs - 15_000L) / 1000L).coerceAtLeast(0L).toString()
        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATE_MODIFIED,
            MediaStore.Audio.Media.RELATIVE_PATH,
        ).apply {
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.DATE_MODIFIED} >= ? OR ${MediaStore.Audio.Media.DATE_ADDED} >= ?"
        val selectionArgs = arrayOf(minEpochSec, minEpochSec)
        val sortOrder = "${MediaStore.Audio.Media.DATE_MODIFIED} DESC"

        try {
            contentResolver.query(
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
                val relPathIdx = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                @Suppress("DEPRECATION")
                val dataIdx = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)

                var fallbackCandidateUri: Pair<android.net.Uri, String>? = null

                while (cursor.moveToNext()) {
                    val id = if (idIdx != -1) cursor.getLong(idIdx) else continue
                    val displayName = if (nameIdx != -1) cursor.getString(nameIdx).orEmpty() else ""
                    val size = if (sizeIdx != -1) cursor.getLong(sizeIdx) else 0L
                    if (size <= 0L) continue

                    val mimeType = if (mimeIdx != -1) cursor.getString(mimeIdx).orEmpty() else ""
                    val relPath = if (relPathIdx != -1) cursor.getString(relPathIdx).orEmpty() else ""
                    val dataPath = if (dataIdx != -1) cursor.getString(dataIdx).orEmpty() else ""

                    val combinedLower = "$relPath/$dataPath/$displayName".lowercase(Locale.US)
                    val isCallRecPath = CALL_REC_PATH_KEYWORDS.any { combinedLower.contains(it) }
                    val isMiuiPrefix = displayName.lowercase(Locale.US).startsWith("call@")
                    val matchesNumber = (numberSuffix.length >= 6) && displayName.filter { it.isDigit() }.contains(numberSuffix)

                    if (!isCallRecPath && !isMiuiPrefix && !matchesNumber) continue

                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val resolvedMime = resolveAudioMime(mimeType, displayName)
                    if (matchesNumber) {
                        val bytes = readStableMediaStoreBytes(uri)
                        if (bytes != null && bytes.isNotEmpty()) {
                            return "data:$resolvedMime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
                        }
                    } else if (fallbackCandidateUri == null) {
                        fallbackCandidateUri = uri to resolvedMime
                    }
                }

                if (fallbackCandidateUri != null) {
                    val bytes = readStableMediaStoreBytes(fallbackCandidateUri.first)
                    if (bytes != null && bytes.isNotEmpty()) {
                        return "data:${fallbackCandidateUri.second};base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "MediaStore call recording query failed: ${e.message}")
        }
        return null
    }

    private suspend fun readStableMediaStoreBytes(uri: android.net.Uri): ByteArray? {
        return try {
            val firstPass = withContext(Dispatchers.IO) {
                contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } ?: return null
            delay(250L)
            val secondPass = withContext(Dispatchers.IO) {
                contentResolver.openInputStream(uri)?.use { it.readBytes() }
            } ?: return firstPass
            if (secondPass.size >= firstPass.size) secondPass else firstPass
        } catch (e: Exception) {
            Log.w(TAG, "Error reading MediaStore call recording $uri: ${e.message}")
            null
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun scanOemCallRecordingDirs(callStartTimeMs: Long, numberSuffix: String): String? {
        val externalRoot = Environment.getExternalStorageDirectory() ?: return null
        val candidates = mutableListOf<File>()

        for (relDir in SYSTEM_CALL_REC_DIRS) {
            val dir = File(externalRoot, relDir)
            if (!dir.exists() || !dir.isDirectory) continue
            collectRecentAudioFiles(dir, callStartTimeMs - 15_000L, depth = 0, out = candidates)
        }

        if (candidates.isEmpty()) return null

        val sorted = candidates.sortedWith(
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
                    if (bytes.isNotEmpty()) {
                        val mime = resolveAudioMime("", file.name)
                        return "data:$mime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Direct read failed for ${file.absolutePath}: ${e.message}")
                }
            } else {
                try {
                    MediaScannerConnection.scanFile(applicationContext, arrayOf(file.absolutePath), null, null)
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
            } else if (child.isFile && child.length() > 0L && child.lastModified() >= minModifiedMs) {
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
        if (file == null || !file.exists() || file.length() == 0L) return null
        return try {
            val bytes = FileInputStream(file).use { it.readBytes() }
            "data:audio/m4a;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Call Safety Recorder",
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(channel)
    }

    private fun createNotification(): android.app.Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("X-Parental Control Call Safety")
            .setContentText("Call protection service active")
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        isServiceRunning = false
        super.onDestroy()
        try {
            recorder?.stop()
            recorder?.release()
        } catch (_: Exception) {}
        recorder = null
        Log.i(TAG, "CallRecordingService destroyed")
    }
}
