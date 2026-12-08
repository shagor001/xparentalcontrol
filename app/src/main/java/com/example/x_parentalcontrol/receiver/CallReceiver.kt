package com.example.x_parentalcontrol.receiver

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.TelephonyManager
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.device.CallLogRepository
import com.example.x_parentalcontrol.core.firebase.FirebaseAuthRepository
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class CallReceiver : BroadcastReceiver() {

    private val authRepo = FirebaseAuthRepository()
    private val firestoreRepo = FirestoreRepository()
    private val scope = CoroutineScope(Dispatchers.IO)

    companion object {
        private const val TAG = "CallReceiver"
        @Volatile
        private var lastIdleSyncAt: Long = 0L
        @Volatile
        private var pendingDirection: String? = null
        @Volatile
        private var pendingNumber: String = ""
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
        @Suppress("DEPRECATION")
        val rawNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)?.trim().orEmpty()
        if (rawNumber.isNotBlank()) {
            pendingNumber = rawNumber
        }
        val resolvedNumber = rawNumber.ifBlank { pendingNumber }.ifBlank { "Call Contact" }
        Log.d(TAG, "Phone state changed: $state, Number: $resolvedNumber")

        val appContext = context.applicationContext
        val hasMicPerm = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                pendingDirection = "INCOMING"
            }
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                val direction = pendingDirection ?: "OUTGOING"
                pendingDirection = direction

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !hasMicPerm) {
                    Log.w(TAG, "Skipping CallRecordingService start on Android 14+ because RECORD_AUDIO is not granted")
                    return
                }
                val pendingResult = goAsync()
                scope.launch {
                    try {
                        val prefsManager = PreferencesManager(appContext)
                        val role = prefsManager.roleFlow.first()
                        val familyId = prefsManager.familyIdFlow.first()
                        val deviceId = prefsManager.deviceIdFlow.first()
                        if (role != "CHILD" || familyId.isBlank() || deviceId.isBlank()) return@launch

                        Log.i(TAG, "Phone call connected (OFFHOOK, $direction) -> Starting CallRecordingService...")
                        com.example.x_parentalcontrol.service.CallRecordingService.startRecording(
                            appContext,
                            resolvedNumber,
                            direction,
                        )
                    } catch (e: Exception) {
                        Log.w(TAG, "Unable to start CallRecordingService from background: ${e.message}")
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
            TelephonyManager.EXTRA_STATE_IDLE -> {
                pendingDirection = null
                pendingNumber = ""
                val now = System.currentTimeMillis()
                if ((now - lastIdleSyncAt) < 2000L) {
                    return
                }
                lastIdleSyncAt = now
                Log.i(TAG, "Phone call ended (IDLE) -> Stopping CallRecordingService & Syncing logs...")
                com.example.x_parentalcontrol.service.CallRecordingService.stopRecording(appContext)

                val pendingResult = goAsync()
                scope.launch {
                    try {
                        val prefsManager = PreferencesManager(appContext)
                        val role = prefsManager.roleFlow.first()
                        val familyId = prefsManager.familyIdFlow.first()
                        val deviceId = prefsManager.deviceIdFlow.first()
                        if ((role != "CHILD") || familyId.isBlank() || deviceId.isBlank()) return@launch

                        // Allow Android CallLog.Calls provider time to commit the newly ended call
                        delay(1500L)
                        authRepo.ensureChildAnonymousAuth()
                        val repo = CallLogRepository(appContext)
                        val logs = repo.fetchLatestCallLogs(10)

                        for (log in logs) {
                            val fullLog = log.copy(deviceId = deviceId)
                            firestoreRepo.uploadCallLog(familyId, fullLog)
                        }
                        Log.i(TAG, "Uploaded ${logs.size} latest call logs to Firestore.")
                    } catch (e: Exception) {
                        Log.e(TAG, "Error uploading call logs: ${e.message}")
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
