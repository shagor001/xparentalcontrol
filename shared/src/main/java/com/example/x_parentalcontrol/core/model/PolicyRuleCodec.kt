package com.example.x_parentalcontrol.core.model

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Encodes and decodes extended safety policies (blocked websites, keywords,
 * instant device pause, anti-tamper protection, and daily bonus minutes) inside
 * existing DevicePolicy fields so they remain 100% compatible with deployed
 * Firestore security rules and add zero extra Firestore reads/writes.
 */
object PolicyRuleCodec {

    const val TOKEN_DEVICE_PAUSED = "__DEVICE_PAUSED__"
    const val TOKEN_TAMPER_PROTECT = "__TAMPER_PROTECT__"
    const val PREFIX_WEB_DOMAIN = "__WEB__:"
    const val PREFIX_KEYWORD = "__KW__:"
    const val PREFIX_BONUS_DATE = "__BONUS_"

    fun todayDateKey(nowMs: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMs))
    }

    fun isSpecialToken(entry: String): Boolean {
        val trimmed = entry.trim()
        return trimmed == TOKEN_DEVICE_PAUSED ||
            trimmed == TOKEN_TAMPER_PROTECT ||
            trimmed.startsWith(PREFIX_WEB_DOMAIN) ||
            trimmed.startsWith(PREFIX_KEYWORD)
    }

    fun actualBlockedApps(blockedPackages: List<String>): List<String> {
        return blockedPackages
            .map { it.trim() }
            .filter { it.isNotBlank() && !isSpecialToken(it) }
            .distinct()
    }

    fun blockedDomains(blockedPackages: List<String>): List<String> {
        return blockedPackages
            .asSequence()
            .filter { it.startsWith(PREFIX_WEB_DOMAIN) }
            .map { normalizeDomain(it.removePrefix(PREFIX_WEB_DOMAIN)) }
            .filter { it.isNotBlank() }
            .distinct()
            .toList()
    }

    fun blockedKeywords(blockedPackages: List<String>): List<String> {
        return blockedPackages
            .asSequence()
            .filter { it.startsWith(PREFIX_KEYWORD) }
            .map { it.removePrefix(PREFIX_KEYWORD).trim().lowercase(Locale.US) }
            .filter { it.length >= 2 }
            .distinct()
            .toList()
    }

    fun isDevicePaused(blockedPackages: List<String>): Boolean {
        return blockedPackages.contains(TOKEN_DEVICE_PAUSED)
    }

    fun isTamperProtected(blockedPackages: List<String>): Boolean {
        return blockedPackages.contains(TOKEN_TAMPER_PROTECT)
    }

    fun isBonusKey(key: String): Boolean {
        return key.startsWith(PREFIX_BONUS_DATE) && key.endsWith("__")
    }

    fun bonusKeyForDate(dateKey: String = todayDateKey()): String {
        return "${PREFIX_BONUS_DATE}${dateKey}__"
    }

    fun todayBonusMinutes(
        perAppLimits: Map<String, Int>,
        dateKey: String = todayDateKey()
    ): Int {
        return (perAppLimits[bonusKeyForDate(dateKey)] ?: 0).coerceAtLeast(0)
    }

    fun actualPerAppLimits(perAppLimits: Map<String, Int>): Map<String, Int> {
        return perAppLimits.filterKeys { !isBonusKey(it) }
    }

    fun effectiveDailyLimitMinutes(
        policy: DevicePolicy?,
        dateKey: String = todayDateKey()
    ): Int {
        if (policy == null || policy.dailyLimitMinutes <= 0) return 0
        return (policy.dailyLimitMinutes + todayBonusMinutes(policy.perAppLimitsMinutes, dateKey))
            .coerceAtLeast(1)
    }

    fun mergeBlockedPackages(
        apps: List<String>,
        domains: List<String>,
        keywords: List<String>,
        devicePaused: Boolean,
        tamperProtected: Boolean
    ): List<String> {
        val merged = mutableListOf<String>()
        merged.addAll(apps.map { it.trim() }.filter { it.isNotBlank() && !isSpecialToken(it) }.distinct())
        domains.map { normalizeDomain(it) }
            .filter { it.isNotBlank() }
            .distinct()
            .forEach { merged.add("$PREFIX_WEB_DOMAIN$it") }
        keywords.map { it.trim().lowercase(Locale.US) }
            .filter { it.length >= 2 }
            .distinct()
            .forEach { merged.add("$PREFIX_KEYWORD$it") }
        if (devicePaused) merged.add(TOKEN_DEVICE_PAUSED)
        if (tamperProtected) merged.add(TOKEN_TAMPER_PROTECT)
        return merged.take(500)
    }

    fun mergePerAppLimits(
        perAppLimits: Map<String, Int>,
        dateKey: String = todayDateKey(),
        bonusMinutes: Int
    ): Map<String, Int> {
        val cleaned = actualPerAppLimits(perAppLimits).toMutableMap()
        if (bonusMinutes > 0) {
            cleaned[bonusKeyForDate(dateKey)] = bonusMinutes.coerceAtMost(720)
        }
        return cleaned
    }

    fun normalizeDomain(raw: String): String {
        var clean = raw.trim().lowercase(Locale.US)
        if (clean.isBlank()) return ""
        clean = clean.removePrefix("https://").removePrefix("http://")
        clean = clean.substringBefore("/").substringBefore("?").substringBefore("#")
        clean = clean.substringBefore(":")
        if (clean.startsWith("www.")) {
            clean = clean.removePrefix("www.")
        }
        return clean.trim('.')
    }

    fun matchesBlockedWebsite(
        url: String,
        domain: String,
        blockedDomains: List<String>,
        blockedKeywords: List<String>
    ): String? {
        val normalizedDomain = normalizeDomain(domain.ifBlank { url })
        val normalizedUrl = url.trim().lowercase(Locale.US)

        for (blocked in blockedDomains) {
            val target = normalizeDomain(blocked)
            if (target.isBlank()) continue
            if (normalizedDomain == target || normalizedDomain.endsWith(".$target")) {
                return target
            }
        }

        for (kw in blockedKeywords) {
            val cleanKw = kw.trim().lowercase(Locale.US)
            if (cleanKw.length < 2) continue
            if (normalizedUrl.contains(cleanKw) || normalizedDomain.contains(cleanKw)) {
                return cleanKw
            }
        }

        return null
    }

    fun isScheduleActiveNow(
        enabled: Boolean,
        startHour: Int,
        startMinute: Int,
        endHour: Int,
        endMinute: Int,
        activeDays: List<Int>,
        calendar: Calendar = Calendar.getInstance()
    ): Boolean {
        if (!enabled) return false
        val dayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
        val isoDay = if (dayOfWeek == Calendar.SUNDAY) 7 else dayOfWeek - 1
        if (!activeDays.contains(isoDay)) return false

        val nowMins = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        val startMins = startHour * 60 + startMinute
        val endMins = endHour * 60 + endMinute

        return if (startMins < endMins) {
            nowMins in startMins until endMins
        } else if (startMins > endMins) {
            nowMins >= startMins || nowMins < endMins
        } else {
            true
        }
    }
}
