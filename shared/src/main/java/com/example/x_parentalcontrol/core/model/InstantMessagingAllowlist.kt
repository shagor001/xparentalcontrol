package com.example.x_parentalcontrol.core.model

import java.util.Locale

/**
 * Single source of truth for the Instant Messaging apps allowed across notification capture,
 * accessibility chat capture, Firestore send/receive filtering, and Parent UI displays.
 *
 * Any app outside this list (other than native SMS captured by SmsReceiver) is ignored completely.
 */
object InstantMessagingAllowlist {

    val SMS_PACKAGES: Set<String> = setOf(
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging",
        "com.android.mms"
    )

    val ALLOWED_IM_PACKAGES: Set<String> = setOf(
        // WhatsApp
        "com.whatsapp",
        "com.whatsapp.w4b",
        // Messenger & Facebook
        "com.facebook.orca",
        "com.facebook.mlite",
        "com.facebook.katana",
        "com.facebook.lite",
        // IMO
        "com.imo.android.imoim",
        "com.imo.android.imoimbeta",
        "com.imo.android.imoimhd",
        // Instagram
        "com.instagram.android",
        "com.instagram.lite",
        // Telegram
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "org.telegram.plus",
        "org.thunderdog.challegram",
        // Snapchat
        "com.snapchat.android",
        // Skype
        "com.skype.raider",
        "com.skype.m2",
        // Google Chat / Hangouts
        "com.google.android.apps.dynamite",
        "com.google.android.talk",
        // LINE
        "jp.naver.line.android",
        // Viber
        "com.viber.voip",
        // Signal
        "org.thoughtcrime.securesms",
        // Twitter / X
        "com.twitter.android",
        "com.twitter.android.lite",
        // Gmail
        "com.google.android.gm",
        "com.google.android.gm.lite",
        // Tinder
        "com.tinder",
        // WeChat
        "com.tencent.mm",
        // Tango
        "com.sgiggle.production",
        "com.tango.image",
        // Kik
        "kik.android"
    )

    private val CALL_QUALIFIED_PREFIX_REGEX = Regex(
        "^(incoming|outgoing|ongoing|missed|unanswered|declined|rejected|cancelled|canceled|group)\\s+(voice\\s+|video\\s+|audio\\s+|group\\s+)?calls?(\\b.*)?$"
    )
    private val CALL_COUNT_MISSED_REGEX = Regex(
        "^\\d+\\s+missed\\s+(voice\\s+|video\\s+|audio\\s+|group\\s+)?calls?(\\b.*)?$"
    )
    private val CALL_MEDIUM_STATUS_REGEX = Regex(
        "^(voice|video|audio|group)\\s+call(\\s*([·•\\-:|,.].*|\\(.*\\)|\\d+[:\\s].*|ended|declined|rejected|canceled|cancelled|missed|unanswered|no answer|in progress|active|ringing|calling|dialing|dialling|connecting|tap to.*|at\\s+\\d.*))?$"
    )
    private val CALL_EXACT_STATUS_PHRASES = setOf(
        "calling", "calling...", "calling…",
        "ringing", "ringing...", "ringing…",
        "dialing", "dialing...", "dialing…",
        "dialling", "dialling...", "dialling…",
        "call ended", "call declined", "call rejected",
        "call cancelled", "call canceled", "call failed",
        "call in progress", "active call", "on a call",
        "tap to return to call", "return to call", "back to call",
        "tap to call back", "missed call", "incoming call",
        "outgoing call", "ongoing call"
    )
    private val CALL_SYSTEM_NOTICE_REGEX = Regex(
        "^(you\\s+missed\\s+a(n)?\\s+(voice\\s+|video\\s+|audio\\s+|group\\s+)?call(\\s+from\\b.*)?|" +
            "missed\\s+a(n)?\\s+(voice\\s+|video\\s+|audio\\s+|group\\s+)?call(\\s+from\\b.*)?|" +
            ".{1,40}\\s+is\\s+calling(\\s+you)?\\.?\\.?\\.?…?$|" +
            ".{1,40}\\s+called\\s+you\\.?$|" +
            "you\\s+called\\s+.{1,40}\\.?$|" +
            ".{1,40}\\s+missed\\s+your\\s+(voice\\s+|video\\s+|audio\\s+|group\\s+)?call\\.?$|" +
            ".{1,40}\\s+(started|ended|joined|left)\\s+(a|the)\\s+(voice\\s+|video\\s+|audio\\s+|group\\s+)?call\\.?$|" +
            "the\\s+(voice\\s+|video\\s+|audio\\s+|group\\s+)?call\\s+ended\\.?$)$"
    )
    private val CALL_DURATION_HMS_REGEX = Regex("\\b(\\d{1,2}):(\\d{2})(?::(\\d{2}))?\\b")
    private val CALL_DURATION_WORDS_REGEX = Regex("\\b(\\d{1,3})\\s*(hr|hrs|hour|hours|min|mins|minute|minutes|sec|secs|second|seconds|h|m|s)\\b")

    private fun normalizeCallCandidate(raw: String): String {
        return raw
            .replace("📥", "")
            .replace("📤", "")
            .replace("💬", "")
            .replace("📩", "")
            .replace("📞", "")
            .replace("📲", "")
            .replace("🎥", "")
            .replace("☎️", "")
            .trim()
            .replace(Regex("\\s+"), " ")
            .lowercase(Locale.US)
    }

    /**
     * Returns true when a notification title/body or in-chat bubble represents a voice/video
     * call status or call history event (e.g., "Incoming voice call", "Missed video call",
     * "Voice call · 2 min", "Calling..."), while leaving normal chat messages like
     * "Please call me later" untouched.
     */
    fun isCallEventSegment(raw: String): Boolean {
        val clean = normalizeCallCandidate(raw)
        if (clean.isEmpty()) return false
        if (clean in CALL_EXACT_STATUS_PHRASES) return true
        if (CALL_QUALIFIED_PREFIX_REGEX.matches(clean)) return true
        if (CALL_COUNT_MISSED_REGEX.matches(clean)) return true
        if (CALL_MEDIUM_STATUS_REGEX.matches(clean)) return true
        if (clean.length <= 90 && CALL_SYSTEM_NOTICE_REGEX.matches(clean)) return true
        return false
    }

    fun isCallEventText(title: String, text: String): Boolean {
        return isCallEventSegment(text) || isCallEventSegment(title)
    }

    /**
     * Maps an IM call notification's category/text into a valid CallLogItem.callType
     * ("MISSED", "REJECTED", "OUTGOING", or "INCOMING").
     */
    fun inferCallType(title: String, text: String, category: String? = null): String {
        val cat = category?.trim()?.lowercase(Locale.US).orEmpty()
        val combined = "${normalizeCallCandidate(title)} ${normalizeCallCandidate(text)}"
        return when {
            cat == "missed_call" ||
                combined.contains("missed") ||
                combined.contains("unanswered") ||
                combined.contains("no answer") -> "MISSED"
            combined.contains("declined") ||
                combined.contains("rejected") ||
                combined.contains("canceled") ||
                combined.contains("cancelled") -> "REJECTED"
            combined.contains("outgoing") ||
                combined.contains("calling") ||
                combined.contains("ringing") ||
                combined.contains("dialing") ||
                combined.contains("dialling") ||
                combined.contains("you called") ||
                combined.contains("you started a") -> "OUTGOING"
            else -> "INCOMING"
        }
    }

    /**
     * Extracts call duration in seconds from strings like "Voice call · 02:15" or "Video call · 5 min".
     */
    fun parseCallDurationSeconds(raw: String): Long {
        val clean = normalizeCallCandidate(raw)
        if (clean.isEmpty()) return 0L

        val hmsMatch = CALL_DURATION_HMS_REGEX.find(clean)
        if (hmsMatch != null) {
            val p1 = hmsMatch.groupValues[1].toLongOrNull() ?: 0L
            val p2 = hmsMatch.groupValues[2].toLongOrNull() ?: 0L
            val p3 = hmsMatch.groupValues[3].toLongOrNull()
            val total = if (p3 != null) (p1 * 3600L) + (p2 * 60L) + p3 else (p1 * 60L) + p2
            return total.coerceIn(0L, 86400L)
        }

        var totalSeconds = 0L
        for (m in CALL_DURATION_WORDS_REGEX.findAll(clean)) {
            val value = m.groupValues[1].toLongOrNull() ?: continue
            val unit = m.groupValues[2]
            totalSeconds += when {
                unit.startsWith("h") -> value * 3600L
                unit.startsWith("m") -> value * 60L
                else -> value
            }
        }
        return totalSeconds.coerceIn(0L, 86400L)
    }

    fun isAllowedInstantMessagingPackage(packageName: String?): Boolean {
        val pkg = packageName?.trim()?.lowercase(Locale.US).orEmpty()
        if (pkg.isEmpty()) return false
        return ALLOWED_IM_PACKAGES.any { allowed ->
            pkg == allowed || pkg.startsWith("$allowed.") || allowed.startsWith("$pkg.")
        }
    }

    fun isSmsNotification(item: NotificationLogItem): Boolean {
        val pkg = item.packageName.trim().lowercase(Locale.US)
        return item.title.contains("📩") ||
            item.appName.equals("SMS Messages", ignoreCase = true) ||
            pkg in SMS_PACKAGES
    }

    fun isAllowedInstantMessagingLog(item: NotificationLogItem): Boolean {
        return !isSmsNotification(item) &&
            isAllowedInstantMessagingPackage(item.packageName) &&
            !isCallEventText(item.title, item.text)
    }

    fun isAllowedNotificationLog(item: NotificationLogItem): Boolean {
        return isSmsNotification(item) || isAllowedInstantMessagingLog(item)
    }
}
