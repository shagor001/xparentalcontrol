package com.example.x_parentalcontrol.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder

/**
 * Backwards-compatible entry point delegating to [CallRecordingManager].
 *
 * Recording now runs through [CallRecordingManager] (using [FamilyGuardAccessibilityService]
 * or [AppLockService]) so Android 14+ background `microphone` FGS restrictions never abort
 * live capture or OEM call recording lookup.
 */
class CallRecordingService : Service() {

    companion object {
        fun startRecording(context: Context, number: String, callType: String) {
            CallRecordingManager.onCallConnected(context, number, callType)
        }

        fun stopRecording(context: Context) {
            CallRecordingManager.onCallEnded(context)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            "START_RECORDING" -> {
                val number = intent.getStringExtra("EXTRA_NUMBER")
                val callType = intent.getStringExtra("EXTRA_CALL_TYPE")
                CallRecordingManager.onCallConnected(applicationContext, number, callType)
            }
            "STOP_RECORDING" -> {
                CallRecordingManager.onCallEnded(applicationContext)
            }
        }
        stopSelf(startId)
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
