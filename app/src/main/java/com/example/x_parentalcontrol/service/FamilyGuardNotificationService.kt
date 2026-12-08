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
import com.example.x_parentalcontrol.core.model.CallLogItem
import com.example.x_parentalcontrol.core.model.InstantMessagingAllowlist
import com.example.x_parentalcontrol.core.model.NotificationLogItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class FamilyGuardNotificationService : NotificationListenerService() {

    private data class ActiveImCallSession(
        val logId: String,
        val callType: String,
        val lastWriteMs: Long
    )

    private val authRepo = FirebaseAuthRepository()
    private val firestoreRepo = FirestoreRepository()
    private val scope = CoroutineScope(Dispatchers.IO)
    private var lastCapturedKey: String = ""
    private var lastCapturedTime: Long = 0L
    private val activeImCallSessions = ConcurrentHashMap<String, ActiveImCallSession>()
    private val lastImCallPkgTime = ConcurrentHashMap<String, Long>()

    companion object {
        private const val TAG = "NotificationListener"
        private const val IM_CALL_SESSION_WINDOW_MS = 180_000L // 3 min dedup per caller
        private const val IM_CALL_GENERIC_SUMMARY_GUARD_MS = 15_000L
        private const val DUP_CACHE_LIMIT = 500
        private const val TWELVE_HOURS_MS = 12 * 3600 * 1000L

        private val loggedMessageHashMap = java.util.Collections.synchronizedMap(
            object : java.util.LinkedHashMap<Int, Long>(100, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, Long>?): Boolean {
                    return size > DUP_CACHE_LIMIT
                }
            }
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
        // Strict allowlist: capture ONLY the Instant Messaging apps configured in Instant Messages
        // (native SMS is handled separately by SmsReceiver, and cellular calls by CallLogRepository)
        if (pkg == packageName || !InstantMessagingAllowlist.isAllowedInstantMessagingPackage(pkg)) {
            return
        }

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
        val combinedLower = "$cleanTitle $cleanText".lowercase(Locale.US)
        if (IGNORED_NOTIFICATION_PHRASES.any { combinedLower.contains(it) }) {
            Log.d(TAG, "Skipping system status indicator notification: '$cleanTitle' - '$cleanText'")
            return
        }

        val appLabel = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            pkg
        }
        if (appLabel.contains("youtube", ignoreCase = true)) return

        // Route IM voice/video call notifications to Call Logs instead of Messages / Instant Messaging
        val category = notification.category
        val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
        val isCallNotification = category == Notification.CATEGORY_CALL ||
            category.equals("missed_call", ignoreCase = true) ||
            template.contains("CallStyle", ignoreCase = true) ||
            InstantMessagingAllowlist.isCallEventText(cleanTitle, cleanText)

        if (isCallNotification) {
            routeImCallToCallLogs(
                pkg = pkg,
                appLabel = appLabel,
                cleanTitle = cleanTitle,
                cleanText = cleanText,
                category = category
            )
            return
        }

        // 12-hour content-hash deduplication for identical messages across notification refreshes
        val now = System.currentTimeMillis()
        val messageHash = "$pkg:$cleanTitle:$cleanText".hashCode()
        val lastLoggedTime = loggedMessageHashMap[messageHash] ?: 0L
        if ((now - lastLoggedTime) < TWELVE_HOURS_MS) {
            Log.d(TAG, "Skipping duplicate notification for $appLabel: '$cleanTitle' - '$cleanText'")
            return
        }
        loggedMessageHashMap[messageHash] = now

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

    private fun routeImCallToCallLogs(
        pkg: String,
        appLabel: String,
        cleanTitle: String,
        cleanText: String,
        category: String?
    ) {
        val now = System.currentTimeMillis()
        val titleIsCallPhrase = InstantMessagingAllowlist.isCallEventSegment(cleanTitle)
        val textIsCallPhrase = InstantMessagingAllowlist.isCallEventSegment(cleanText)

        val resolvedCaller = when {
            cleanTitle.isNotBlank() && !titleIsCallPhrase -> cleanTitle
            cleanText.isNotBlank() && !textIsCallPhrase -> cleanText
            else -> appLabel
        }.take(200)

        val isGenericSummary = resolvedCaller.equals(appLabel, ignoreCase = true)
        val lastPkgCallMs = lastImCallPkgTime[pkg] ?: 0L
        if (isGenericSummary && (now - lastPkgCallMs) < IM_CALL_GENERIC_SUMMARY_GUARD_MS) {
            Log.d(TAG, "Skipping generic IM call summary notification for $appLabel: '$cleanTitle' / '$cleanText'")
            return
        }

        val callType = InstantMessagingAllowlist.inferCallType(cleanTitle, cleanText, category)
        val combinedLower = "$cleanTitle $cleanText".lowercase(Locale.US)
        val mediumLabel = if (combinedLower.contains("video")) "$appLabel Video Call" else "$appLabel Voice Call"
        val durationSeconds = InstantMessagingAllowlist.parseCallDurationSeconds("$cleanTitle $cleanText")

        val sessionKey = "${pkg.lowercase(Locale.US)}:${resolvedCaller.lowercase(Locale.US)}"
        val existing = activeImCallSessions[sessionKey]
        val logId: String

        if (existing != null && (now - existing.lastWriteMs) < IM_CALL_SESSION_WINDOW_MS) {
            val isTerminalUpgrade = (callType == "MISSED" || callType == "REJECTED") &&
                existing.callType != callType
            if (!isTerminalUpgrade) {
                // Suppress repeated ringing / per-second ongoing call timer updates to save Firestore writes
                return
            }
            logId = existing.logId
        } else {
            val pkgHash = pkg.lowercase(Locale.US).hashCode().toUInt()
            val callerHash = resolvedCaller.lowercase(Locale.US).hashCode().toUInt()
            logId = "im_${now}_${pkgHash}_${callerHash}".take(128)
        }

        activeImCallSessions[sessionKey] = ActiveImCallSession(
            logId = logId,
            callType = callType,
            lastWriteMs = now
        )
        if (!isGenericSummary) {
            lastImCallPkgTime[pkg] = now
        }

        // Prune stale sessions occasionally
        if (activeImCallSessions.size > 64) {
            activeImCallSessions.entries.removeIf { (now - it.value.lastWriteMs) > IM_CALL_SESSION_WINDOW_MS * 2 }
        }

        Log.i(TAG, "Routing IM call to Call Logs ($appLabel): caller='$resolvedCaller', type=$callType, medium='$mediumLabel'")

        scope.launch {
            try {
                val prefsManager = PreferencesManager(applicationContext)
                val role = prefsManager.roleFlow.first()
                val familyId = prefsManager.familyIdFlow.first()
                val deviceId = prefsManager.deviceIdFlow.first()
                if (role != "CHILD" || familyId.isBlank() || deviceId.isBlank()) return@launch

                authRepo.ensureChildAnonymousAuth()
                val callItem = CallLogItem(
                    logId = logId,
                    deviceId = deviceId,
                    callerName = resolvedCaller,
                    phoneNumber = mediumLabel.take(64),
                    callType = callType,
                    durationSeconds = durationSeconds,
                    audioBase64 = "",
                    hasRecording = false,
                    timestamp = now
                )
                firestoreRepo.uploadCallLog(familyId, callItem)
            } catch (e: Exception) {
                Log.e(TAG, "Failed routing IM call to call_logs: ${e.message}")
            }
        }
    }
}
