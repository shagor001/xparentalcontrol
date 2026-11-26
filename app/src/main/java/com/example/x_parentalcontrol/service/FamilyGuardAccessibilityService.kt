package com.example.x_parentalcontrol.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.x_parentalcontrol.child.ui.BlockedAppOverlayActivity
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.device.ProtectedPackages
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.model.NotificationLogItem
import com.example.x_parentalcontrol.core.model.WebsiteLogItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

class FamilyGuardAccessibilityService : AccessibilityService() {

    private val firestoreRepo = FirestoreRepository()
    private val scope = CoroutineScope(Dispatchers.IO)
    private var cachedBlockedPackages: Set<String> = emptySet()

    // Tracking maps
    private var draftTextMap: MutableMap<String, String> = mutableMapOf()
    private var lastLoggedTimeMap: MutableMap<String, Long> = mutableMapOf()

    // Set of seen/logged chat message hashes per package to prevent re-logging history & duplicates
    private var seenChatBubblesMap: MutableMap<String, MutableSet<String>> = mutableMapOf()

    // Track user history scroll timestamps to pause bubble extraction during scrolling
    private var lastUserScrollTimeMap: MutableMap<String, Long> = mutableMapOf()

    // Web browsing tracking
    private var lastLoggedWebUrlMap: MutableMap<String, String> = mutableMapOf()
    private var lastLoggedWebTimeMap: MutableMap<String, Long> = mutableMapOf()

    companion object {
        private const val TAG = "AccessibilityService"

        fun isAccessibilityServiceEnabled(context: Context): Boolean {
            val prefString = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            return prefString.contains(context.packageName)
        }

        val BROWSER_PACKAGES = setOf(
            "com.android.chrome",              // Google Chrome
            "com.chrome.beta",                 // Chrome Beta
            "com.chrome.dev",                  // Chrome Dev
            "com.chrome.canary",               // Chrome Canary
            "com.sec.android.app.sbrowser",    // Samsung Internet
            "com.brave.browser",               // Brave Browser
            "org.mozilla.firefox",             // Firefox
            "com.opera.browser",               // Opera
            "com.opera.mini.native",           // Opera Mini
            "com.microsoft.emmx",              // Microsoft Edge
            "com.duckduckgo.mobile.android",   // DuckDuckGo
            "com.ucmobile.intl"                // UC Browser
        )

        // Social Media Apps (SMS is excluded because SmsReceiver handles native SMS with 0 scroll noise)
        val CHAT_MONITOR_PACKAGES = setOf(
            "com.facebook.katana",             // Facebook
            "com.facebook.orca",               // Facebook Messenger
            "com.facebook.lite",               // Facebook Lite
            "com.facebook.mlite",              // Messenger Lite
            "com.whatsapp",                    // WhatsApp
            "com.whatsapp.w4b",                // WhatsApp Business
            "com.google.android.talk",         // Google Hangouts
            "com.google.android.apps.dynamite",// Google Chat
            "com.skype.raider",                // Skype
            "com.skype.m2",                    // Skype Lite
            "jp.naver.line.android",           // LINE
            "kik.android",                     // Kik
            "com.viber.voip",                  // Viber
            "com.tinder",                      // Tinder
            "com.snapchat.android",            // Snapchat
            "org.telegram.messenger",          // Telegram
            "org.telegram.plus",               // Telegram Plus
            "com.hike.chat.geek",              // Hike
            "com.google.android.gm",           // Gmail
            "com.twitter.android",             // Twitter / X
            "com.instagram.android",           // Instagram
            "com.imo.android.imoim",           // IMO
            "com.imo.android.imoimbeta",       // IMO Beta
            "com.tencent.mm",                  // WeChat
            "com.tango.image",                 // Tango
            "com.google.android.youtube",      // YouTube
            "org.thoughtcrime.securesms"       // Signal
        )

        private val UI_NOISE_KEYWORDS = setOf(
            "delivered", "sent", "send", "active now", "message", "open inbox in messenger",
            "thread details", "type a message", "type a reply...", "write a message...",
            "double tap to see", "double tap and hold", "tap for info", "end-to-end encrypted",
            "online", "offline", "typing...", "voice call", "video call", "photo", "sticker",
            "gif", "camera", "gallery", "attachment", "seen", "like", "thumbs up", "media",
            "reply", "forward", "copy", "delete", "react", "yesterday", "today",
            "emoji and gif keyboard.", "emoji and gif keyboard", "send 🔊", "send button",
            "record audio", "voice note", "open camera", "choose photo", "microphone",
            "add custom reaction", "custom reaction", "reaction", "open photo gallery.", "open photo gallery",
            "photo gallery.", "photo gallery", "is typing", "is typing...", "open audio recorder.", "open audio recorder",
            "audio recorder.", "audio recorder", "recorder", "audio", "show more options.", "show more options",
            "more options", "seen by", "downloaded apps", "downloaded services", "simplify screen layout",
            "make text easier to read", "accessibility", "installed apps", "double tap to like", "double-tap to like",
            "double tap to", "double-tap to", "tap to like"
        )
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i(TAG, "FamilyGuard Accessibility Protection Service connected!")
        scope.launch {
            val prefsManager = PreferencesManager(applicationContext)
            prefsManager.blockedPackagesFlow.collect { blocked ->
                cachedBlockedPackages = blocked
                Log.d(TAG, "Accessibility cached blocked packages updated: $blocked")
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString()?.lowercase() ?: return

        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                handleWindowStateChanged(pkg)
            }
            // Track draft typing in background
            AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED -> {
                handleDraftTyping(pkg, event)
            }
            // Trigger outgoing log when Send button clicked
            AccessibilityEvent.TYPE_VIEW_CLICKED -> {
                handleOutgoingSendClick(pkg, event)
            }
            // Track manual history scroll events to pause bubble extraction
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                if (CHAT_MONITOR_PACKAGES.contains(pkg)) {
                    lastUserScrollTimeMap[pkg] = System.currentTimeMillis()
                }
            }
            // Detect new active chat bubbles & visited web URLs
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                handleActiveChatBubbleMonitoring(pkg, event)
                handleWebBrowsingMonitoring(pkg, event)
            }
        }
    }

    private fun handleWindowStateChanged(pkg: String) {
        if (pkg == packageName) return

        // 1. Instant App Locking (< 50ms)
        if (cachedBlockedPackages.contains(pkg) && !ProtectedPackages.isProtected(applicationContext, pkg)) {
            Log.i(TAG, "Accessibility detected blocked app window: $pkg -> Instant Lock!")
            launchBlockedOverlay(pkg)
            return
        }

        // 2. When opening a chat bubble/window, seed all existing on-screen text into seenChatBubblesMap silently
        if (CHAT_MONITOR_PACKAGES.contains(pkg)) {
            val pkgSeen = seenChatBubblesMap.getOrPut(pkg) { mutableSetOf() }
            val existingTextNodes = mutableListOf<String>()
            collectTextNodesFromChatContainer(rootInActiveWindow, existingTextNodes)

            for (rawText in existingTextNodes) {
                val clean = cleanMessageText(rawText)
                if (clean.length >= 2 && !isUiNoiseText(clean)) {
                    pkgSeen.add(clean.lowercase())
                }
            }
            lastUserScrollTimeMap.remove(pkg)
        }
    }

    private fun handleWebBrowsingMonitoring(pkg: String, event: AccessibilityEvent) {
        if (!BROWSER_PACKAGES.contains(pkg)) return

        try {
            val rootNode = event.source ?: rootInActiveWindow ?: return
            val rawUrl = extractVisitedWebUrl(rootNode) ?: return

            val cleanUrl = formatCleanUrl(rawUrl) ?: return
            val cleanDomain = extractDomainName(cleanUrl) ?: return

            val now = System.currentTimeMillis()
            val lastUrl = lastLoggedWebUrlMap[pkg] ?: ""
            val lastTime = lastLoggedWebTimeMap[pkg] ?: 0L

            if (cleanUrl.equals(lastUrl, ignoreCase = true) && (now - lastTime) < 3000) {
                return
            }

            lastLoggedWebUrlMap[pkg] = cleanUrl
            lastLoggedWebTimeMap[pkg] = now

            val browserLabel = try {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
            } catch (e: Exception) {
                "Web Browser"
            }

            Log.i(TAG, "Captured VISITED WEBSITE in $browserLabel: Domain='$cleanDomain', URL='$cleanUrl'")

            scope.launch {
                try {
                    val prefsManager = PreferencesManager(applicationContext)
                    val familyId = prefsManager.familyIdFlow.first().ifBlank { "DEMO_FAMILY" }
                    val deviceId = prefsManager.deviceIdFlow.first().ifBlank {
                        android.os.Build.MODEL.replace(" ", "_")
                    }

                    val webLog = WebsiteLogItem(
                        logId = UUID.randomUUID().toString(),
                        deviceId = deviceId,
                        url = cleanUrl,
                        domain = cleanDomain,
                        browserApp = browserLabel,
                        timestamp = System.currentTimeMillis()
                    )

                    firestoreRepo.uploadWebsiteLog(familyId, webLog)
                } catch (e: Exception) {
                    Log.e(TAG, "Error uploading website log: ${e.message}")
                }
            }
        } catch (e: Exception) {
            // Web browsing monitor fallback
        }
    }

    private fun extractVisitedWebUrl(node: AccessibilityNodeInfo?): String? {
        if (node == null) return null
        try {
            val viewId = try { node.viewIdResourceName?.lowercase() ?: "" } catch (e: Exception) { "" }
            if (viewId.contains("url_bar") ||
                viewId.contains("location_bar") ||
                viewId.contains("search_box_text") ||
                viewId.contains("address_bar") ||
                viewId.contains("url_field")
            ) {
                val nodeText = node.text?.toString()?.trim()
                if (!nodeText.isNullOrBlank() && (nodeText.contains(".") || nodeText.startsWith("http"))) {
                    return nodeText
                }
            }

            if (node.isEditable || node.className?.toString()?.contains("EditText") == true) {
                val nodeText = node.text?.toString()?.trim()
                if (!nodeText.isNullOrBlank() && (nodeText.contains(".") || nodeText.startsWith("http"))) {
                    if (nodeText.contains("http") || nodeText.contains(".com") || nodeText.contains(".org") || nodeText.contains(".net") || nodeText.contains(".io") || nodeText.contains(".edu") || nodeText.contains(".bd")) {
                        return nodeText
                    }
                }
            }

            for (i in 0 until node.childCount) {
                val child = try { node.getChild(i) } catch (e: Exception) { null }
                if (child != null) {
                    val found = extractVisitedWebUrl(child)
                    if (found != null) return found
                }
            }
        } catch (e: Exception) {
            // Node traversal fallback
        }
        return null
    }

    private fun formatCleanUrl(rawUrl: String): String? {
        var clean = rawUrl.trim()
        if (clean.length < 4) return null
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            clean = "https://$clean"
        }
        return clean
    }

    private fun extractDomainName(url: String): String? {
        return try {
            val uri = java.net.URI(url)
            val host = uri.host ?: return url.replace("https://", "").replace("http://", "").split("/")[0]
            if (host.startsWith("www.")) host.substring(4) else host
        } catch (e: Exception) {
            url.replace("https://", "").replace("http://", "").split("/")[0]
        }
    }

    private fun handleDraftTyping(pkg: String, event: AccessibilityEvent) {
        if (!CHAT_MONITOR_PACKAGES.contains(pkg)) return

        val text = extractTextFromEvent(event)
        if (text.isNotBlank() && text.length >= 2 && !isUiNoiseText(text)) {
            draftTextMap[pkg] = cleanMessageText(text)
        }
    }

    private fun handleOutgoingSendClick(pkg: String, event: AccessibilityEvent) {
        if (!CHAT_MONITOR_PACKAGES.contains(pkg)) return

        try {
            var outgoingText = draftTextMap[pkg] ?: ""
            if (outgoingText.isBlank()) {
                outgoingText = extractTextFromEvent(event)
            }
            if (outgoingText.isBlank()) {
                outgoingText = extractActiveInputText(rootInActiveWindow) ?: ""
            }

            if (outgoingText.isBlank()) return

            val cleanText = cleanMessageText(outgoingText)
            if (isUiNoiseText(cleanText)) return

            val pkgSeen = seenChatBubblesMap.getOrPut(pkg) { mutableSetOf() }
            if (pkgSeen.contains(cleanText.lowercase())) return

            pkgSeen.add(cleanText.lowercase())
            processAndUploadChatMessage(pkg, cleanText, isOutgoing = true)
            draftTextMap.remove(pkg)
        } catch (e: Exception) {
            Log.e(TAG, "Error in handleOutgoingSendClick", e)
        }
    }

    private fun handleActiveChatBubbleMonitoring(pkg: String, event: AccessibilityEvent) {
        if (!CHAT_MONITOR_PACKAGES.contains(pkg)) return

        val lastScrollTime = lastUserScrollTimeMap[pkg] ?: 0L
        val now = System.currentTimeMillis()
        if ((now - lastScrollTime) < 2500) {
            return
        }

        try {
            val rootNode = event.source ?: rootInActiveWindow ?: return
            val textNodes = mutableListOf<String>()
            collectTextNodesFromChatContainer(rootNode, textNodes)

            val pkgSeen = seenChatBubblesMap.getOrPut(pkg) { mutableSetOf() }

            for (rawText in textNodes.reversed()) {
                val cleanText = cleanMessageText(rawText)
                if (cleanText.length >= 2 && !isUiNoiseText(cleanText) && !isTimeFormat(cleanText)) {
                    val lowerKey = cleanText.lowercase()

                    val currentDraft = draftTextMap[pkg] ?: ""
                    if (currentDraft.isNotBlank() && cleanText.equalsIgnoreCase(currentDraft)) {
                        continue
                    }

                    if (!pkgSeen.contains(lowerKey)) {
                        pkgSeen.add(lowerKey)
                        processAndUploadChatMessage(pkg, cleanText, isOutgoing = false)
                        break
                    }
                }
            }
        } catch (e: Exception) {
            // Active bubble monitor fallback
        }
    }

    private fun processAndUploadChatMessage(pkg: String, cleanText: String, isOutgoing: Boolean) {
        val now = System.currentTimeMillis()
        val lastTime = lastLoggedTimeMap[pkg] ?: 0L

        if ((now - lastTime) < 1000) return
        lastLoggedTimeMap[pkg] = now

        var recipientName: String? = null
        try {
            recipientName = extractChatRecipientName(rootInActiveWindow)
        } catch (e: Exception) {
            Log.w(TAG, "Recipient extraction skipped: ${e.message}")
        }

        val actionTag = if (isOutgoing) "📤 Sent to" else "💬 Chat with"
        val titleText = if (!recipientName.isNullOrBlank()) "$actionTag: $recipientName" else "$actionTag: Active Chat"

        Log.i(TAG, "Captured UNIQUE chat message in $pkg: Title='$titleText', Text='$cleanText'")

        scope.launch {
            try {
                val prefsManager = PreferencesManager(applicationContext)
                val familyId = prefsManager.familyIdFlow.first().ifBlank { "DEMO_FAMILY" }
                val deviceId = prefsManager.deviceIdFlow.first().ifBlank {
                    android.os.Build.MODEL.replace(" ", "_")
                }

                val appLabel = try {
                    packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
                } catch (e: Exception) {
                    pkg
                }

                val logItem = NotificationLogItem(
                    notificationId = UUID.randomUUID().toString(),
                    deviceId = deviceId,
                    packageName = pkg,
                    appName = appLabel,
                    title = titleText,
                    text = cleanText,
                    timestamp = System.currentTimeMillis()
                )

                firestoreRepo.uploadNotificationLog(familyId, logItem)
            } catch (e: Exception) {
                Log.e(TAG, "Failed uploading chat log: ${e.message}")
            }
        }
    }

    private fun collectTextNodesFromChatContainer(node: AccessibilityNodeInfo?, resultList: MutableList<String>) {
        if (node == null) return

        try {
            val text = node.text?.toString()?.trim()
            if (!text.isNullOrBlank()) {
                resultList.add(text)
            }

            val contentDesc = node.contentDescription?.toString()?.trim()
            if (!contentDesc.isNullOrBlank() && contentDesc != text && !isUiNoiseText(contentDesc)) {
                resultList.add(contentDesc)
            }

            for (i in 0 until node.childCount) {
                val child = try { node.getChild(i) } catch (e: Exception) { null }
                if (child != null) {
                    collectTextNodesFromChatContainer(child, resultList)
                }
            }
        } catch (e: Exception) {
            // Node collection fallback
        }
    }

    private fun isTimeFormat(text: String): Boolean {
        return text.matches(Regex("^(0?[1-9]|1[0-2]):[0-5][0-9]\\s?(AM|PM|am|pm)?$")) ||
                text.matches(Regex("^(0?[0-9]|1[0-9]|2[0-3]):[0-5][0-9]$"))
    }

    private fun extractTextFromEvent(event: AccessibilityEvent): String {
        var text = ""
        if (event.text.isNotEmpty()) {
            text = event.text.joinToString(" ").trim()
        }
        if (text.isBlank() && event.source != null) {
            text = event.source?.text?.toString()?.trim() ?: ""
        }
        return text
    }

    private fun isUiNoiseText(text: String): Boolean {
        val lower = text.trim().lowercase()
        if (lower.length < 2) return true

        if (UI_NOISE_KEYWORDS.contains(lower)) return true

        if (lower.length <= 2 && lower.contains(Regex("[\\uD83C-\\uDBFF\\uDC00-\\uDFFF\\u2600-\\u27BF]"))) {
            return true
        }

        if (lower.contains("downloaded apps") ||
            lower.contains("downloaded services") ||
            lower.contains("simplify screen layout") ||
            lower.contains("make text easier to read") ||
            lower.contains("accessibility") ||
            lower.contains("double tap to") ||
            lower.contains("double-tap to")
        ) {
            return true
        }

        if (lower.startsWith("send ") ||
            lower.startsWith("open ") ||
            lower.startsWith("seen by ") ||
            lower.contains("show more options") ||
            lower.contains("is typing") ||
            lower.contains("reaction") ||
            lower.contains("photo gallery") ||
            lower.contains("audio recorder") ||
            lower.contains("recorder")
        ) {
            return true
        }

        if (lower.matches(Regex("^[a-z\\s]+,\\s?\\d+$"))) {
            return true
        }

        for (kw in UI_NOISE_KEYWORDS) {
            if (lower == kw || lower.startsWith("$kw,") || lower.startsWith("$kw.")) {
                return true
            }
        }
        return false
    }

    private fun cleanMessageText(text: String): String {
        var clean = text.trim()

        val idx = clean.indexOf(", double tap", ignoreCase = true)
        if (idx > 0) {
            clean = clean.substring(0, idx).trim()
        }
        val idx2 = clean.indexOf(", double-tap", ignoreCase = true)
        if (idx2 > 0) {
            clean = clean.substring(0, idx2).trim()
        }

        val commaIdx = clean.indexOf(",")
        if (commaIdx in 1..25) {
            val afterComma = clean.substring(commaIdx + 1).trim()
            if (afterComma.isNotBlank() && !isUiNoiseText(afterComma)) {
                clean = afterComma
            }
        }

        return clean
    }

    private fun String.equalsIgnoreCase(other: String): Boolean {
        return this.equals(other, ignoreCase = true)
    }

    private fun extractActiveInputText(node: AccessibilityNodeInfo?): String? {
        if (node == null) return null
        try {
            if (node.isEditable || node.className?.toString()?.contains("EditText") == true) {
                val nodeText = node.text?.toString()?.trim()
                if (!nodeText.isNullOrBlank()) return nodeText
            }
            for (i in 0 until node.childCount) {
                val child = try { node.getChild(i) } catch (e: Exception) { null }
                if (child != null) {
                    val found = extractActiveInputText(child)
                    if (found != null) return found
                }
            }
        } catch (e: Exception) {
            // Node traversal fallback
        }
        return null
    }

    private fun extractChatRecipientName(node: AccessibilityNodeInfo?): String? {
        if (node == null) return null

        try {
            val viewId = try { node.viewIdResourceName?.lowercase() ?: "" } catch (e: Exception) { "" }
            if (viewId.contains("conversation_contact_name") ||
                viewId.contains("conversation_title") ||
                viewId.contains("thread_title") ||
                viewId.contains("action_bar_title") ||
                viewId.contains("user_name") ||
                viewId.contains("title_text")
            ) {
                val nodeText = node.text?.toString()?.trim()
                if (!nodeText.isNullOrBlank() && !isUiNoiseText(nodeText)) {
                    return nodeText
                }
            }

            if (node.className?.toString()?.contains("TextView") == true) {
                val nodeText = node.text?.toString()?.trim()
                if (!nodeText.isNullOrBlank() && !isUiNoiseText(nodeText)) {
                    if (viewId.contains("title") || viewId.contains("header") || viewId.contains("name")) {
                        return nodeText
                    }
                }
            }

            for (i in 0 until node.childCount) {
                val child = try { node.getChild(i) } catch (e: Exception) { null }
                if (child != null) {
                    val found = extractChatRecipientName(child)
                    if (found != null) return found
                }
            }
        } catch (e: Exception) {
            // Node inspection fallback
        }

        return null
    }

    private fun launchBlockedOverlay(pkg: String) {
        val appName = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            pkg
        }
        val overlayIntent = Intent(this, BlockedAppOverlayActivity::class.java).apply {
            putExtra("BLOCKED_APP_NAME", appName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(overlayIntent)
    }

    override fun onInterrupt() {
        Log.w(TAG, "Accessibility service interrupted")
    }
}
