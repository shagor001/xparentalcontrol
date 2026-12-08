package com.example.x_parentalcontrol.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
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

class FamilyGuardNotificationService : NotificationListenerService() {

    private val authRepo = FirebaseAuthRepository()
    private val firestoreRepo = FirestoreRepository()
    private val scope = CoroutineScope(Dispatchers.IO)
    private var lastCapturedKey: String = ""
    private var lastCapturedTime: Long = 0L

    companion object {
        private const val TAG = "NotificationListener"

        // Ignore SMS packages because SmsReceiver handles native SMS with exact sender & body
        private val SMS_PACKAGES = setOf(
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging",
            "com.android.mms"
        )

        // Ignore Android System & Utility noise packages
        private val SYSTEM_NOISE_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.google.android.gms",
            "com.android.vending",
            "com.google.android.apps.wellbeing",
            "com.android.settings",
            "com.google.android.googlequicksearchbox",
            "com.google.android.inputmethod.latin"
        )

        // Ignore background service/status indicator notifications that contain no chat content
        private val IGNORED_NOTIFICATION_PHRASES = listOf(
            "chat heads active",
            "chat head active",
            "active chat",
            "gallery is running",
            "is running in the background",
            "running in the background",
            "tap for more information",
            "tap to stop",
            "checking for new messages",
            "usb debugging connected",
            "displaying over other apps"
        )

        fun isNotificationListenerEnabled(context: Context): Boolean {
            val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            return flat != null && flat.contains(context.packageName)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        Log.i(TAG, "Notification Listener connected and active!")
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        Log.w(TAG, "Notification Listener disconnected by OS. Requesting auto-rebind...")
        try {
            requestRebind(ComponentName(this, FamilyGuardNotificationService::class.java))
        } catch (e: Exception) {
            Log.e(TAG, "Failed requesting notification listener rebind: ${e.message}")
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val pkg = sbn.packageName ?: return
        if (pkg == packageName || SYSTEM_NOISE_PACKAGES.contains(pkg) || SMS_PACKAGES.contains(pkg)) return // Skip own, system noise & native SMS (handled by SmsReceiver)

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        var title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?: ""

        var text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
            ?: notification.tickerText?.toString()
            ?: ""

        // Extract from MessagingStyle android.messages bundle array
        if (text.isBlank()) {
            try {
                @Suppress("DEPRECATION")
                val messages = extras.getParcelableArray("android.messages")
                if (messages != null && messages.isNotEmpty()) {
                    val lastMsg = messages.last()
                    if (lastMsg is Bundle) {
                        text = lastMsg.getCharSequence("text")?.toString() ?: ""
                        if (title.isBlank()) {
                            title = lastMsg.getCharSequence("sender")?.toString() ?: ""
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed extracting android.messages: ${e.message}")
            }
        }

        // Handle text lines array if available
        if (text.isBlank()) {
            val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            if (lines != null && lines.isNotEmpty()) {
                text = lines.joinToString("\n")
            }
        }

        val cleanText = text.trim()
        val cleanTitle = title.trim()

        if (cleanTitle.isBlank() && cleanText.isBlank()) return

        // Filter out status indicator notifications (e.g. "Chat heads active", "Gallery is running")
        val combinedLower = "$cleanTitle $cleanText".lowercase()
        if (IGNORED_NOTIFICATION_PHRASES.any { combinedLower.contains(it) }) {
            Log.d(TAG, "Skipping system status indicator notification: '$cleanTitle' - '$cleanText'")
            return
        }

        // 3-second deduplication for identical notification keys
        val eventKey = "$pkg:$cleanTitle:$cleanText"
        val now = System.currentTimeMillis()
        if (eventKey == lastCapturedKey && (now - lastCapturedTime) < 3000) {
            return
        }
        lastCapturedKey = eventKey
        lastCapturedTime = now

        val appLabel = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            pkg
        }

        val logTitle = if (cleanTitle.isNotBlank()) "📥 $cleanTitle" else "📥 Incoming Message"
        Log.i(TAG, "INCOMING Notification captured from $appLabel ($pkg): Title='$logTitle', Text='$cleanText'")

        scope.launch {
            try {
                val prefsManager = PreferencesManager(applicationContext)
                val role = prefsManager.roleFlow.first()
                val familyId = prefsManager.familyIdFlow.first()
                val deviceId = prefsManager.deviceIdFlow.first()
                if (role != "CHILD" || familyId.isBlank() || deviceId.isBlank()) return@launch

                authRepo.ensureChildAnonymousAuth()
                val logItem = NotificationLogItem(
                    notificationId = UUID.randomUUID().toString(),
                    deviceId = deviceId,
                    packageName = pkg,
                    appName = appLabel,
                    title = logTitle,
                    text = cleanText,
                    timestamp = System.currentTimeMillis()
                )

                firestoreRepo.uploadNotificationLog(familyId, logItem)
            } catch (e: Exception) {
                Log.e(TAG, "Failed uploading notification log: ${e.message}")
            }
        }
    }
}
