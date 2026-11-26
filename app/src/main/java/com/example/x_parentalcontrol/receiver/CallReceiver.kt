package com.example.x_parentalcontrol.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import android.util.Log
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.device.CallLogRepository
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class CallReceiver : BroadcastReceiver() {

    private val firestoreRepo = FirestoreRepository()
    private val scope = CoroutineScope(Dispatchers.IO)

    companion object {
        private const val TAG = "CallReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
        val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER) ?: "Call Contact"
        Log.d(TAG, "Phone state changed: $state, Number: $incomingNumber")

        when (state) {
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                Log.i(TAG, "Phone call connected (OFFHOOK) -> Starting CallRecordingService...")
                com.example.x_parentalcontrol.service.CallRecordingService.startRecording(
                    context.applicationContext,
                    incomingNumber,
                    "INCOMING"
                )
            }
            TelephonyManager.EXTRA_STATE_IDLE -> {
                Log.i(TAG, "Phone call ended (IDLE) -> Stopping CallRecordingService & Syncing logs...")
                com.example.x_parentalcontrol.service.CallRecordingService.stopRecording(context.applicationContext)

                scope.launch {
                    try {
                        val prefsManager = PreferencesManager(context.applicationContext)
                        val familyId = prefsManager.familyIdFlow.first().ifBlank { "DEMO_FAMILY" }
                        val deviceId = prefsManager.deviceIdFlow.first().ifBlank {
                            android.os.Build.MODEL.replace(" ", "_")
                        }

                        val repo = CallLogRepository(context.applicationContext)
                        val logs = repo.fetchLatestCallLogs(10)

                        for (log in logs) {
                            val fullLog = log.copy(deviceId = deviceId)
                            firestoreRepo.uploadCallLog(familyId, fullLog)
                        }
                        Log.i(TAG, "Uploaded ${logs.size} latest call logs to Firestore.")
                    } catch (e: Exception) {
                        Log.e(TAG, "Error uploading call logs: ${e.message}")
                    }
                }
            }
        }
    }
}
