package com.example.x_parentalcontrol.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import android.util.Base64
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.x_parentalcontrol.MainActivity
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.model.CallLogItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
import java.util.UUID

class CallRecordingService : Service() {

    private val firestoreRepo = FirestoreRepository()
    private val scope = CoroutineScope(Dispatchers.IO)

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var recordingStartTime: Long = 0L
    private var currentNumber: String = ""
    private var currentCallType: String = "CALL"

    companion object {
        private const val TAG = "CallRecordingService"
        private const val NOTIFICATION_ID = 1002
        private const val CHANNEL_ID = "xparental_call_recorder_channel"

        fun startRecording(context: Context, number: String, callType: String) {
            try {
                val intent = Intent(context, CallRecordingService::class.java).apply {
                    action = "START_RECORDING"
                    putExtra("EXTRA_NUMBER", number)
                    putExtra("EXTRA_CALL_TYPE", callType)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error starting CallRecordingService: ${e.message}")
            }
        }

        fun stopRecording(context: Context) {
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
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: return START_NOT_STICKY

        when (action) {
            "START_RECORDING" -> {
                currentNumber = intent.getStringExtra("EXTRA_NUMBER") ?: ""
                currentCallType = intent.getStringExtra("EXTRA_CALL_TYPE") ?: "CALL"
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

        try {
            outputFile = File(cacheDir, "call_rec_${System.currentTimeMillis()}.m4a")
            recordingStartTime = System.currentTimeMillis()

            val audioSource = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaRecorder.AudioSource.VOICE_COMMUNICATION
            } else {
                MediaRecorder.AudioSource.VOICE_CALL
            }

            recorder = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(applicationContext)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }.apply {
                    setAudioSource(audioSource)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setAudioEncodingBitRate(32000)
                    setAudioSamplingRate(22050)
                    setOutputFile(outputFile!!.absolutePath)
                    prepare()
                    start()
                }
            } catch (e: Exception) {
                // Fallback to MIC source if VOICE_CALL is restricted by carrier
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    MediaRecorder(applicationContext)
                } else {
                    @Suppress("DEPRECATION")
                    MediaRecorder()
                }.apply {
                    setAudioSource(MediaRecorder.AudioSource.MIC)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                    setAudioEncodingBitRate(32000)
                    setAudioSamplingRate(22050)
                    setOutputFile(outputFile!!.absolutePath)
                    prepare()
                    start()
                }
            }

            Log.i(TAG, "Started call audio recording for $currentNumber")
        } catch (e: Exception) {
            Log.e(TAG, "Failed starting call audio capture: ${e.message}")
            recorder = null
        }
    }

    private fun finishAudioCaptureAndUpload() {
        try {
            recorder?.stop()
            recorder?.release()
            recorder = null

            val durationSecs = ((System.currentTimeMillis() - recordingStartTime) / 1000L).coerceAtLeast(1L)
            val audioBase64 = encodeFileToBase64(outputFile)
            outputFile?.delete()

            if (!audioBase64.isNullOrBlank()) {
                Log.i(TAG, "Captured call recording! Duration: ${durationSecs}s, Base64 len: ${audioBase64.length}")

                scope.launch {
                    try {
                        val prefsManager = PreferencesManager(applicationContext)
                        val familyId = prefsManager.familyIdFlow.first()
                        val deviceId = prefsManager.deviceIdFlow.first()

                        if (familyId.isNotBlank() && deviceId.isNotBlank()) {
                            val callLog = CallLogItem(
                                logId = UUID.randomUUID().toString(),
                                deviceId = deviceId,
                                callerName = currentNumber,
                                phoneNumber = currentNumber,
                                callType = currentCallType,
                                durationSeconds = durationSecs,
                                audioBase64 = audioBase64,
                                timestamp = System.currentTimeMillis()
                            )
                            firestoreRepo.uploadCallLog(familyId, callLog)
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed uploading call recording log: ${e.message}")
                    } finally {
                        stopSelf()
                    }
                }
            } else {
                stopSelf()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping call recording: ${e.message}")
            stopSelf()
        }
    }

    private fun encodeFileToBase64(file: File?): String? {
        if (file == null || !file.exists() || file.length() == 0L) return null
        return try {
            val bytes = FileInputStream(file).use { it.readBytes() }
            "data:audio/m4a;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (e: Exception) {
            null
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Call Safety Recorder",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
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
        super.onDestroy()
        try {
            recorder?.stop()
            recorder?.release()
        } catch (e: Exception) {}
        recorder = null
        Log.i(TAG, "CallRecordingService destroyed")
    }
}
