package com.example.x_parentalcontrol.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import android.util.Log
import com.example.x_parentalcontrol.service.CallRecordingManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class CallReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "CallReceiver"
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        @Suppress("DEPRECATION")
        val rawNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)?.trim().orEmpty()
        Log.d(TAG, "Phone state changed: $state, Number: ${rawNumber.ifBlank { "unknown" }}")

        val appContext = context.applicationContext
        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                CallRecordingManager.onCallRinging(rawNumber)
            }
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                Log.i(TAG, "Phone call connected (OFFHOOK) -> Delegating to CallRecordingManager")
                CallRecordingManager.onCallConnected(appContext, rawNumber)
            }
            TelephonyManager.EXTRA_STATE_IDLE -> {
                Log.i(TAG, "Phone call ended (IDLE) -> Finalizing recording & syncing call logs")
                val job = CallRecordingManager.onCallEnded(appContext)
                if (job != null) {
                    val pendingResult = goAsync()
                    scope.launch {
                        try {
                            // Keep receiver process alive up to 8.5s (safely below Android's 10s ANR limit)
                            withTimeoutOrNull(8_500L) { job.join() }
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }
}
