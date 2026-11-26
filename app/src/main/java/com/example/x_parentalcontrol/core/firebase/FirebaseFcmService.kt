package com.example.x_parentalcontrol.core.firebase

import android.util.Log
import com.example.x_parentalcontrol.worker.ScreenTimeEnforcerWorker
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class FirebaseFcmService : FirebaseMessagingService() {

    companion object {
        private const val TAG = "FamilyGuardFcmService"
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.i(TAG, "New FCM token received: $token")
        // Token will be uploaded when device status is updated
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        Log.d(TAG, "FCM message received from: ${message.from}")

        val data = message.data
        val action = data["action"] ?: ""

        when (action) {
            "POLICY_UPDATE" -> {
                Log.i(TAG, "Received POLICY_UPDATE message. Rescheduling enforcement...")
                ScreenTimeEnforcerWorker.schedule(applicationContext)
            }
            "PAIRING_APPROVAL" -> {
                Log.i(TAG, "Received PAIRING_APPROVAL message")
            }
            else -> {
                Log.d(TAG, "FCM notification payload: ${message.notification?.title} - ${message.notification?.body}")
            }
        }
    }
}
