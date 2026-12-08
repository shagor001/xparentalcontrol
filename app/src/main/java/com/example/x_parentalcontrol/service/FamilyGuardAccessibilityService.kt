package com.example.x_parentalcontrol.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import com.example.x_parentalcontrol.child.ui.BlockedAppOverlayActivity
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.device.ProtectedPackages
import com.example.x_parentalcontrol.core.device.UsageStatsRepository
import com.example.x_parentalcontrol.core.firebase.FirebaseAuthRepository
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.model.BedtimeSchedule
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.core.model.NotificationLogItem
import com.example.x_parentalcontrol.core.model.PolicyRuleCodec
import com.example.x_parentalcontrol.core.model.SchoolTimeSchedule
import com.example.x_parentalcontrol.core.model.WebsiteLogItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.UUID

class FamilyGuardAccessibilityService : AccessibilityService() {

    private val authRepo = FirebaseAuthRepository()
    private val firestoreRepo = FirestoreRepository()
    private val scope = CoroutineScope(Dispatchers.IO)
    private var cachedRole: String = ""
    private var cachedBlockedPackages: Set<String> = emptySet()
    private var cachedDailyLimitMinutes: Int = 180
    private var cachedPerAppLimits: Map<String, Int> = emptyMap()
    private var cachedBedtimeSchedule: BedtimeSchedule = BedtimeSchedule()
    private var cachedSchoolSchedule: SchoolTimeSchedule = SchoolTimeSchedule()
    private var cachedUsageMinutesMap: Map<String, Int> = emptyMap()
    private var lastUsageRefreshMs: Long = 0L
    private var lastOverlayLaunchMs: Long = 0L
    private var lastTamperScanMs: Long = 0L

    // Tracking maps
    private var draftTextMap: MutableMap<String, String> = mutableMapOf()
    private var lastLoggedTimeMap: MutableMap<String, Long> = mutableMapOf()

    // Set of seen/logged chat message hashes per package to prevent re-logging history & duplicates
    private var seenChatBubblesMap: MutableMap<String, MutableSet<String>> = mutableMapOf()

    // Track user history scroll timestamps & re-seed state to ignore older messages during/after scrolling
    private var lastUserScrollTimeMap: MutableMap<String, Long> = mutableMapOf()
    private var scrollStartTimeMap: MutableMap<String, Long> = mutableMapOf()
    private var scrollStartFromIndexMap: MutableMap<String, Int> = mutableMapOf()
    private var pendingReseedAfterScrollMap: MutableMap<String, Boolean> = mutableMapOf()
    private var lastWindowChangeTimeMap: MutableMap<String, Long> = mutableMapOf()
    private var lastChatRecipientMap: MutableMap<String, String> = mutableMapOf()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val pendingCheckRunnables: MutableMap<String, Runnable> = mutableMapOf()

    // Web browsing tracking
    private var lastLoggedWebUrlMap: MutableMap<String, String> = mutableMapOf()
    private var lastLoggedWebTimeMap: MutableMap<String, Long> = mutableMapOf()

    companion object {
        private const val TAG = "AccessibilityService"
        private const val SCROLL_COOLDOWN_MS = 1800L
        private const val AUTO_SCROLL_SETTLE_MS = 450L
        private const val MANUAL_SCROLL_DURATION_MS = 450L
        private const val WINDOW_SETTLE_MS = 1200L
        private const val BULK_UNSEEN_SEED_THRESHOLD = 3
        private const val MAX_SEEN_BUBBLES_PER_APP = 500

        fun isAccessibilityServiceEnabled(context: Context): Boolean {
            val prefString = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false
            if (!prefString.contains(context.packageName)) return false

            val am = context.getSystemService(ACCESSIBILITY_SERVICE) as? AccessibilityManager
                ?: return true
            val runningServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            return runningServices.any {
                it.resolveInfo?.serviceInfo?.packageName == context.packageName
            }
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
            "double tap to", "double-tap to", "tap to like",
            "emoji", "stickers", "attach", "attach file", "voice message", "record voice message"
        )
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        Log.i(TAG, "FamilyGuard Accessibility Protection Service connected!")
        val prefsManager = PreferencesManager(applicationContext)
        scope.launch {
            prefsManager.roleFlow.collect { cachedRole = it }
        }
        scope.launch {
            prefsManager.blockedPackagesFlow.collect { blocked ->
                cachedBlockedPackages = blocked
                Log.d(TAG, "Accessibility cached blocked packages updated: $blocked")
            }
        }
        scope.launch {
            prefsManager.dailyLimitMinutesFlow.collect { cachedDailyLimitMinutes = it }
        }
        scope.launch {
            prefsManager.perAppLimitsFlow.collect { cachedPerAppLimits = it }
        }
        scope.launch {
            prefsManager.bedtimeScheduleFlow.collect { cachedBedtimeSchedule = it }
        }
        scope.launch {
            prefsManager.schoolTimeScheduleFlow.collect { cachedSchoolSchedule = it }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        try {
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
                // Track manual history scroll events to pause bubble extraction & re-seed when settled
                AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                    if (CHAT_MONITOR_PACKAGES.contains(pkg)) {
                        val now = System.currentTimeMillis()
                        val prevScroll = lastUserScrollTimeMap[pkg] ?: 0L
                        if ((now - prevScroll) > 1000L) {
                            scrollStartTimeMap[pkg] = now
                            scrollStartFromIndexMap[pkg] = event.fromIndex
                        }
                        lastUserScrollTimeMap[pkg] = now

                        val scrollDuration = now - (scrollStartTimeMap[pkg] ?: now)
                        val startFrom = scrollStartFromIndexMap[pkg] ?: -1
                        val indexDelta = if (event.fromIndex >= 0 && startFrom >= 0) {
                            kotlin.math.abs(event.fromIndex - startFrom)
                        } else {
                            0
                        }

                        // Only treat multi-item or sustained scrolling as history browsing;
                        // brief 1-item auto-scrolls on new messages should still be captured.
                        if (scrollDuration > MANUAL_SCROLL_DURATION_MS || indexDelta >= 3) {
                            pendingReseedAfterScrollMap[pkg] = true
                        }

                        val settleDelay = if (pendingReseedAfterScrollMap[pkg] == true) {
                            SCROLL_COOLDOWN_MS + 50L
                        } else {
                            AUTO_SCROLL_SETTLE_MS + 50L
                        }
                        scheduleDeferredChatEvaluation(pkg, settleDelay)
                    }
                }
                // Detect new active chat bubbles, visited web URLs & Settings tamper attempts
                AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                    if (cachedRole == "CHILD" &&
                        TAMPER_MONITOR_PACKAGES.contains(pkg) &&
                        PolicyRuleCodec.isTamperProtected(cachedBlockedPackages.toList())
                    ) {
                        val now = System.currentTimeMillis()
                        if ((now - lastTamperScanMs) >= 450L) {
                            lastTamperScanMs = now
                            checkTamperSettingsScreen(pkg)
                        }
                    }
                    handleActiveChatBubbleMonitoring(pkg, event)
                    handleWebBrowsingMonitoring(pkg, event)
                }
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Error handling AccessibilityEvent safely: ${e.message}")
        }
    }

    private fun handleWindowStateChanged(pkg: String) {
        if (pkg == packageName || pkg == "com.android.systemui") return

        if (cachedRole == "CHILD") {
            if (enforceActiveRestrictions(pkg)) return
        }

        // 2. When opening a chat bubble/window, seed all existing on-screen text into seenChatBubblesMap silently
        if (CHAT_MONITOR_PACKAGES.contains(pkg)) {
            lastWindowChangeTimeMap[pkg] = System.currentTimeMillis()
            lastUserScrollTimeMap.remove(pkg)
            scrollStartTimeMap.remove(pkg)
            scrollStartFromIndexMap.remove(pkg)
            pendingReseedAfterScrollMap[pkg] = false
            pendingCheckRunnables.remove(pkg)?.let { mainHandler.removeCallbacks(it) }

            val recipient = try { extractChatRecipientName(rootInActiveWindow) } catch (_: Exception) { null }
            if (!recipient.isNullOrBlank()) {
                lastChatRecipientMap[pkg] = recipient
            }

            val rootNode = rootInActiveWindow
            val chatContainer = findPrimaryChatScrollContainer(rootNode) ?: rootNode
            val candidates = extractCleanChatCandidates(chatContainer, draftTextMap[pkg] ?: "")
            seedSeenChatBubbles(pkg, candidates)
        }
    }

    private fun handleWebBrowsingMonitoring(pkg: String, event: AccessibilityEvent) {
        if (!BROWSER_PACKAGES.contains(pkg)) return

        try {
            val rootNode = event.source ?: rootInActiveWindow ?: return
            val rawUrl = extractVisitedWebUrl(rootNode) ?: return

            val cleanUrl = formatCleanUrl(rawUrl) ?: return
            val cleanDomain = extractDomainName(cleanUrl) ?: return

            if (cachedRole == "CHILD") {
                val blockedList = cachedBlockedPackages.toList()
                val matchedRule = PolicyRuleCodec.matchesBlockedWebsite(
                    url = cleanUrl,
                    domain = cleanDomain,
                    blockedDomains = PolicyRuleCodec.blockedDomains(blockedList),
                    blockedKeywords = PolicyRuleCodec.blockedKeywords(blockedList)
                )
                if (matchedRule != null) {
                    Log.i(TAG, "Blocked restricted website '$cleanUrl' (rule: $matchedRule)")
                    performGlobalAction(GLOBAL_ACTION_BACK)
                    launchBlockedOverlay(
                        pkg = pkg,
                        customTitle = "Website ($matchedRule)",
                        blockReason = "WEBSITE"
                    )
                }
            }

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
                    val role = prefsManager.roleFlow.first()
                    val familyId = prefsManager.familyIdFlow.first()
                    val deviceId = prefsManager.deviceIdFlow.first()
                    if (role != "CHILD" || familyId.isBlank() || deviceId.isBlank()) return@launch

                    authRepo.ensureChildAnonymousAuth()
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

    private fun scheduleDeferredChatEvaluation(pkg: String, delayMs: Long) {
        pendingCheckRunnables.remove(pkg)?.let { mainHandler.removeCallbacks(it) }
        val runnable = Runnable {
            pendingCheckRunnables.remove(pkg)
            evaluateActiveChatWindow(pkg, rootInActiveWindow)
        }
        pendingCheckRunnables[pkg] = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun handleActiveChatBubbleMonitoring(pkg: String, event: AccessibilityEvent) {
        if (!CHAT_MONITOR_PACKAGES.contains(pkg)) return
        evaluateActiveChatWindow(pkg, rootInActiveWindow ?: event.source)
    }

    private fun evaluateActiveChatWindow(pkg: String, rootNode: AccessibilityNodeInfo?) {
        if (rootNode == null) return

        val now = System.currentTimeMillis()
        val lastScrollTime = lastUserScrollTimeMap[pkg] ?: 0L
        val requiredWait = if (pendingReseedAfterScrollMap[pkg] == true) SCROLL_COOLDOWN_MS else AUTO_SCROLL_SETTLE_MS
        if ((now - lastScrollTime) < requiredWait) {
            return
        }

        try {
            val chatContainer = findPrimaryChatScrollContainer(rootNode)
            val targetNode = chatContainer ?: rootNode
            val currentDraft = draftTextMap[pkg] ?: ""
            val candidates = extractCleanChatCandidates(targetNode, currentDraft)
            if (candidates.isEmpty()) return

            val pkgSeen = seenChatBubblesMap.getOrPut(pkg) { mutableSetOf() }

            // 1. After a manual history scroll finishes, silently re-seed the scrolled viewport
            if (pendingReseedAfterScrollMap[pkg] == true) {
                pendingReseedAfterScrollMap[pkg] = false
                scrollStartTimeMap.remove(pkg)
                scrollStartFromIndexMap.remove(pkg)
                seedSeenChatBubbles(pkg, candidates)
                return
            }

            // 2. During initial window render, silently seed asynchronously loaded thread history
            val lastWindowChange = lastWindowChangeTimeMap[pkg] ?: 0L
            if ((now - lastWindowChange) < WINDOW_SETTLE_MS) {
                seedSeenChatBubbles(pkg, candidates)
                return
            }

            // 3. Find unseen bubbles
            val lastUnseenIdx = candidates.indexOfLast { !pkgSeen.contains(it.lowercase()) }
            if (lastUnseenIdx < 0) return

            val unseenItems = candidates.filter { !pkgSeen.contains(it.lowercase()) }

            // 4. Detect switching between chat threads inside the same window (multiple unseen + header change)
            val recipient = try { extractChatRecipientName(rootNode) } catch (_: Exception) { null }
            if (!recipient.isNullOrBlank() && recipient != lastChatRecipientMap[pkg]) {
                lastChatRecipientMap[pkg] = recipient
                if (unseenItems.size >= 2) {
                    seedSeenChatBubbles(pkg, candidates)
                    return
                }
            }

            // 5. If a batch of unseen bubbles appeared at once (thread load / scroll jump), seed silently
            if (unseenItems.size >= BULK_UNSEEN_SEED_THRESHOLD) {
                seedSeenChatBubbles(pkg, candidates)
                return
            }

            // 6. Inside the message list container (excluding bottom compose chrome), if >= 2 already-seen
            //    messages sit below the unseen text, it scrolled in from older history at the top.
            if (chatContainer != null) {
                val seenAfterCount = candidates.subList(lastUnseenIdx + 1, candidates.size)
                    .count { pkgSeen.contains(it.lowercase()) }
                if (seenAfterCount >= 2) {
                    seedSeenChatBubbles(pkg, candidates)
                    return
                }
            }

            // Mark all visible candidates as seen (including text/contentDesc pair) and log the newest bubble
            val newestMessage = candidates[lastUnseenIdx]
            seedSeenChatBubbles(pkg, candidates)
            processAndUploadChatMessage(pkg, newestMessage, isOutgoing = false)
        } catch (e: Exception) {
            // Active bubble monitor fallback
        }
    }

    private fun findPrimaryChatScrollContainer(rootNode: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (rootNode == null) return null
        val containers = mutableListOf<Pair<AccessibilityNodeInfo, Int>>()
        collectChatListContainers(rootNode, containers)
        return containers.maxByOrNull { it.second }?.first
    }

    private fun collectChatListContainers(
        node: AccessibilityNodeInfo?,
        out: MutableList<Pair<AccessibilityNodeInfo, Int>>
    ) {
        if (node == null) return
        try {
            val cls = node.className?.toString()?.lowercase() ?: ""
            val isListLike = cls.contains("recyclerview") ||
                cls.contains("listview") ||
                cls.contains("lazycolumn") ||
                (node.isScrollable && !cls.contains("horizontalscrollview") && !cls.contains("edittext"))

            if (isListLike && node.childCount >= 1) {
                val textCount = countDescendantTextNodes(node, 0)
                if (textCount >= 1) {
                    out.add(node to textCount)
                }
            }

            for (i in 0 until node.childCount) {
                val child = try { node.getChild(i) } catch (_: Exception) { null }
                if (child != null) {
                    collectChatListContainers(child, out)
                }
            }
        } catch (_: Exception) {
            // Node traversal fallback
        }
    }

    private fun countDescendantTextNodes(node: AccessibilityNodeInfo?, depth: Int): Int {
        if (node == null || depth > 8) return 0
        var count = 0
        try {
            if (!node.text.isNullOrBlank() || !node.contentDescription.isNullOrBlank()) {
                count++
            }
            for (i in 0 until node.childCount) {
                val child = try { node.getChild(i) } catch (_: Exception) { null }
                if (child != null) {
                    count += countDescendantTextNodes(child, depth + 1)
                }
            }
        } catch (_: Exception) {
            // Fallback
        }
        return count
    }

    private fun extractCleanChatCandidates(rootNode: AccessibilityNodeInfo?, currentDraft: String): List<String> {
        if (rootNode == null) return emptyList()
        val textNodes = mutableListOf<String>()
        collectTextNodesFromChatContainer(rootNode, textNodes)

        val candidates = mutableListOf<String>()
        for (rawText in textNodes) {
            val cleanText = cleanMessageText(rawText)
            if (cleanText.length >= 2 && !isUiNoiseText(cleanText) && !isTimeFormat(cleanText)) {
                if (currentDraft.isNotBlank() && cleanText.equalsIgnoreCase(currentDraft)) {
                    continue
                }
                if (candidates.lastOrNull()?.equalsIgnoreCase(cleanText) != true) {
                    candidates.add(cleanText)
                }
            }
        }
        return candidates
    }

    private fun seedSeenChatBubbles(pkg: String, candidates: List<String>) {
        if (candidates.isEmpty()) return
        val pkgSeen = seenChatBubblesMap.getOrPut(pkg) { mutableSetOf() }
        for (text in candidates) {
            pkgSeen.add(text.lowercase())
        }
        while (pkgSeen.size > MAX_SEEN_BUBBLES_PER_APP) {
            val oldest = pkgSeen.firstOrNull() ?: break
            pkgSeen.remove(oldest)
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
                val role = prefsManager.roleFlow.first()
                val familyId = prefsManager.familyIdFlow.first()
                val deviceId = prefsManager.deviceIdFlow.first()
                if (role != "CHILD" || familyId.isBlank() || deviceId.isBlank()) return@launch

                authRepo.ensureChildAnonymousAuth()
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
            // Skip editable input fields; outgoing drafts are captured on Send via handleDraftTyping/handleOutgoingSendClick
            if (node.isEditable || node.className?.toString()?.contains("EditText") == true) {
                return
            }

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
            // Only match dedicated header/title view IDs so sender names inside message bubbles don't trigger false thread switches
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

    private fun enforceActiveRestrictions(pkg: String): Boolean {
        val blockedList = cachedBlockedPackages.toList()

        // 1. Anti-Tamper Protection (checked before ProtectedPackages so Settings uninstall/admin screens are guarded)
        if (PolicyRuleCodec.isTamperProtected(blockedList) && TAMPER_MONITOR_PACKAGES.contains(pkg)) {
            if (checkTamperSettingsScreen(pkg)) return true
        }

        // Never lock launcher, dialer, Play Store, or normal system packages
        if (ProtectedPackages.isProtected(applicationContext, pkg)) return false

        // 2. Instant Parent Pause Toggle
        if (PolicyRuleCodec.isDevicePaused(blockedList)) {
            launchBlockedOverlay(pkg, customTitle = "Phone Paused by Parent", blockReason = "PAUSED")
            return true
        }

        // 3. Explicit App Block
        if (PolicyRuleCodec.actualBlockedApps(blockedList).contains(pkg)) {
            Log.i(TAG, "Accessibility detected blocked app window: $pkg -> Instant Lock!")
            launchBlockedOverlay(pkg, blockReason = "APP")
            return true
        }

        // 4. Bedtime & School Schedules
        if (PolicyRuleCodec.isScheduleActiveNow(
                enabled = cachedBedtimeSchedule.enabled,
                startHour = cachedBedtimeSchedule.startHour,
                startMinute = cachedBedtimeSchedule.startMinute,
                endHour = cachedBedtimeSchedule.endHour,
                endMinute = cachedBedtimeSchedule.endMinute,
                activeDays = cachedBedtimeSchedule.activeDays
            )
        ) {
            launchBlockedOverlay(pkg, customTitle = "Bedtime Schedule Active", blockReason = "SCHEDULE")
            return true
        }

        if (PolicyRuleCodec.isScheduleActiveNow(
                enabled = cachedSchoolSchedule.enabled,
                startHour = cachedSchoolSchedule.startHour,
                startMinute = cachedSchoolSchedule.startMinute,
                endHour = cachedSchoolSchedule.endHour,
                endMinute = cachedSchoolSchedule.endMinute,
                activeDays = cachedSchoolSchedule.activeDays
            )
        ) {
            launchBlockedOverlay(pkg, customTitle = "School Time Schedule Active", blockReason = "SCHEDULE")
            return true
        }

        // 5. Daily & Per-App Screen-Time Limits (works even without Device Owner)
        val effectivePolicy = DevicePolicy(
            dailyLimitMinutes = cachedDailyLimitMinutes,
            perAppLimitsMinutes = cachedPerAppLimits,
            blockedPackages = blockedList
        )
        val effectiveDailyLimit = PolicyRuleCodec.effectiveDailyLimitMinutes(effectivePolicy)
        val perAppLimit = PolicyRuleCodec.actualPerAppLimits(cachedPerAppLimits)[pkg] ?: 0
        if (effectiveDailyLimit > 0 || perAppLimit > 0) {
            refreshUsageCacheIfNeeded()
            val totalToday = cachedUsageMinutesMap.values.sum()
            val appToday = cachedUsageMinutesMap[pkg] ?: 0
            if (effectiveDailyLimit in 1..totalToday) {
                launchBlockedOverlay(pkg, customTitle = "Daily Screen-Time Limit", blockReason = "TIME_LIMIT")
                return true
            }
            if (perAppLimit in 1..appToday) {
                launchBlockedOverlay(pkg, blockReason = "TIME_LIMIT")
                return true
            }
        }

        return false
    }

    private fun refreshUsageCacheIfNeeded() {
        val now = System.currentTimeMillis()
        if ((now - lastUsageRefreshMs) < 60_000L) return
        lastUsageRefreshMs = now
        try {
            val usageRepo = UsageStatsRepository(applicationContext)
            if (usageRepo.hasUsageAccess()) {
                cachedUsageMinutesMap = usageRepo.getTodayUsageMinutes()
            }
        } catch (_: Exception) {
        }
    }

    private fun checkTamperSettingsScreen(pkg: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val collected = StringBuilder()
        collectLimitedNodeText(root, collected, depth = 0, maxNodes = intArrayOf(0))
        val text = collected.toString().lowercase()
        if (text.isBlank()) return false

        val mentionsApp = text.contains("x-parental") ||
            text.contains("xparental") ||
            text.contains("familyguard") ||
            text.contains("family guard")

        val isSensitiveManagementPage = text.contains("device admin") ||
            (text.contains("accessibility") && (text.contains("downloaded") || text.contains("installed") || text.contains("familyguard") || text.contains("x-parental"))) ||
            (text.contains("uninstall") && mentionsApp) ||
            (text.contains("force stop") && mentionsApp)

        if (mentionsApp || (TAMPER_INSTALLER_PACKAGES.contains(pkg) && text.contains("uninstall") && text.contains("calculator")) || isSensitiveManagementPage) {
            Log.w(TAG, "Anti-tamper blocked sensitive settings/installer screen in $pkg")
            performGlobalAction(GLOBAL_ACTION_HOME)
            launchBlockedOverlay(
                pkg = pkg,
                customTitle = "Protected Settings",
                blockReason = "TAMPER"
            )
            return true
        }
        return false
    }

    private fun collectLimitedNodeText(
        node: AccessibilityNodeInfo?,
        out: StringBuilder,
        depth: Int,
        maxNodes: IntArray
    ) {
        if (node == null || depth > 7 || maxNodes[0] >= 75) return
        maxNodes[0]++
        try {
            node.text?.toString()?.takeIf { it.isNotBlank() }?.let {
                out.append(it).append(' ')
            }
            node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let {
                out.append(it).append(' ')
            }
            for (i in 0 until node.childCount) {
                if (maxNodes[0] >= 75) break
                collectLimitedNodeText(node.getChild(i), out, depth + 1, maxNodes)
            }
        } catch (_: Exception) {
        }
    }

    private fun launchBlockedOverlay(
        pkg: String,
        customTitle: String? = null,
        blockReason: String = "APP"
    ) {
        val now = System.currentTimeMillis()
        if ((now - lastOverlayLaunchMs) < 900L) return
        lastOverlayLaunchMs = now

        val appName = customTitle ?: try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) {
            pkg
        }
        val overlayIntent = Intent(this, BlockedAppOverlayActivity::class.java).apply {
            putExtra("BLOCKED_APP_NAME", appName)
            putExtra("BLOCK_REASON", blockReason)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(overlayIntent)
    }

    override fun onInterrupt() {
        mainHandler.removeCallbacksAndMessages(null)
        Log.w(TAG, "Accessibility service interrupted")
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}

private val TAMPER_INSTALLER_PACKAGES = setOf(
    "com.android.packageinstaller",
    "com.google.android.packageinstaller"
)

private val TAMPER_MONITOR_PACKAGES = setOf(
    "com.android.settings",
    "com.miui.securitycenter",
    "com.samsung.android.lool",
    "com.coloros.safecenter",
    "com.android.packageinstaller",
    "com.google.android.packageinstaller"
)
