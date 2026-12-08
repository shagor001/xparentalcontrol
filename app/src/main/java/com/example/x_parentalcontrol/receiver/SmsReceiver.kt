package com.example.x_parentalcontrol.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.firebase.FirebaseAuthRepository
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.model.NotificationLogItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

class SmsReceiver : BroadcastReceiver() {

    private val authRepo = FirebaseAuthRepository()
    private val firestoreRepo = FirestoreRepository()
    private val scope = CoroutineScope(Dispatchers.IO)

    companion object {
        private const val TAG = "SmsReceiver"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            if (messages.isNullOrEmpty()) return

            val sender = messages[0].displayOriginatingAddress ?: "SMS Contact"
            val body = messages.joinToString("") { it.messageBody ?: "" }.trim()

            if (body.isBlank()) return

            Log.i(TAG, "Incoming SMS from $sender: $body")

            scope.launch {
                try {
                    val prefsManager = PreferencesManager(context.applicationContext)
                    val role = prefsManager.roleFlow.first()
                    val familyId = prefsManager.familyIdFlow.first()
                    val deviceId = prefsManager.deviceIdFlow.first()
                    if (role != "CHILD" || familyId.isBlank() || deviceId.isBlank()) return@launch

                    authRepo.ensureChildAnonymousAuth()
                    val logItem = NotificationLogItem(
                        notificationId = UUID.randomUUID().toString(),
                        deviceId = deviceId,
                        packageName = "com.google.android.apps.messaging",
                        appName = "SMS Messages",
                        title = "📩 SMS from: $sender",
                        text = body,
                        timestamp = System.currentTimeMillis()
                    )

                    firestoreRepo.uploadNotificationLog(familyId, logItem)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed uploading SMS log: ${e.message}")
                }
            }
        }
    }
}
