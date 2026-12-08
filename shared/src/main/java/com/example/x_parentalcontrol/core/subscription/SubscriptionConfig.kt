package com.example.x_parentalcontrol.core.subscription

import com.example.x_parentalcontrol.core.model.Family
import com.example.x_parentalcontrol.core.model.FamilySubscriptionOverrides
import com.example.x_parentalcontrol.core.model.SubscriptionPlanConfig
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

data class EffectiveSubscriptionPolicy(
    val planId: String,
    val basePlanId: String,
    val planName: String,
    val monthlyPriceBdt: Int,
    val maxChildDevices: Int,
    val maxCallLogRecords: Int, // <= 0 means time-based only
    val maxSocialNotificationRecords: Int, // <= 0 means time-based only
    val maxBrowserHistoryRecords: Int, // <= 0 means time-based only
    val maxPhotosPerDevice: Int,
    val dailyRemoteActionQuota: Int,
    val allowedSyncIntervalsMinutes: List<Int>,
    val defaultSyncIntervalMinutes: Int,
    val historyRetentionDays: Int, // 0 = no day cutoff, >0 = days
    val mediaUploadQuotaMbPerDevice: Int,
    val smsMonitoringEnabled: Boolean,
    val contactsSyncEnabled: Boolean,
    val deviceStatusBatteryEnabled: Boolean,
    val appUsageDashboardEnabled: Boolean,
    val advancedAppReportsEnabled: Boolean,
    val advancedSchedulingEnabled: Boolean,
    val ambientAudioEnabled: Boolean,
    val maxAmbientAudioSeconds: Int,
    val prioritySupportEnabled: Boolean,
    val accountStatus: String,
    val subscriptionStatus: String,
    val isExpired: Boolean,
    val isSuspended: Boolean,
    val isPendingApproval: Boolean,
    val subscriptionStartAt: Long,
    val subscriptionExpiresAt: Long,
    val timezoneId: String,
    val hasCustomOverrides: Boolean
) {
    val isActive: Boolean
        get() = !isSuspended && !isPendingApproval && !isExpired

    val canDownloadHighResPhotos: Boolean
        get() = planId != SubscriptionConfig.PLAN_FREE && !isExpired

    val isInstantRealtimeSyncAllowed: Boolean
        get() = planId == SubscriptionConfig.PLAN_VIP && !isExpired

    val daysRemaining: Int
        get() {
            if (subscriptionExpiresAt <= 0L) return 0
            val millisLeft = (subscriptionExpiresAt - System.currentTimeMillis()).coerceAtLeast(0L)
            return (millisLeft / (24L * 60L * 60L * 1000L)).toInt()
        }

    val isExpiringSoon: Boolean
        get() = isActive && basePlanId != SubscriptionConfig.PLAN_FREE && subscriptionExpiresAt > 0L && daysRemaining in 0..5

    val maxStorageBytesTotal: Long
        get() = mediaUploadQuotaMbPerDevice.toLong() * maxChildDevices.coerceAtLeast(1) * 1024L * 1024L
}

sealed class RemoteActionGateResult {
    data object Allowed : RemoteActionGateResult()
    data class Blocked(val reason: String, val upgradeRecommended: Boolean = false) : RemoteActionGateResult()
}

data class PruneTimestampItem(
    val id: String,
    val timestamp: Long,
    val isSms: Boolean = false
)

object SubscriptionConfig {

    const val PLAN_FREE = "FREE"
    const val PLAN_PRO = "PRO"
    const val PLAN_VIP = "VIP"

    val ALL_PLAN_IDS = listOf(PLAN_FREE, PLAN_PRO, PLAN_VIP)
    val ALL_SUPPORTED_SYNC_INTERVALS = listOf(5, 15, 30, 60, 120, 240, 480, 720)

    private val DATE_KEY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    val DEFAULT_FREE_PLAN = SubscriptionPlanConfig(
        planId = PLAN_FREE,
        planName = "Free",
        monthlyPriceBdt = 0,
        maxChildDevices = 1,
        maxCallLogRecords = 10,
        maxSocialNotificationRecords = 50,
        maxBrowserHistoryRecords = 10,
        maxPhotosPerDevice = 5,
        dailyRemoteActionQuota = 5,
        allowedSyncIntervalsMinutes = listOf(60, 120, 240, 480, 720),
        defaultSyncIntervalMinutes = 240,
        historyRetentionDays = 0,
        mediaUploadQuotaMbPerDevice = 2,
        smsMonitoringEnabled = true,
        contactsSyncEnabled = true,
        deviceStatusBatteryEnabled = true,
        appUsageDashboardEnabled = true,
        advancedAppReportsEnabled = false,
        advancedSchedulingEnabled = false,
        ambientAudioEnabled = false,
        maxAmbientAudioSeconds = 0,
        prioritySupportEnabled = false
    )

    val DEFAULT_PRO_PLAN = SubscriptionPlanConfig(
        planId = PLAN_PRO,
        planName = "Pro",
        monthlyPriceBdt = 99,
        maxChildDevices = 1,
        maxCallLogRecords = 100,
        maxSocialNotificationRecords = 250,
        maxBrowserHistoryRecords = 100,
        maxPhotosPerDevice = 25,
        dailyRemoteActionQuota = 30,
        allowedSyncIntervalsMinutes = listOf(15, 30, 60),
        defaultSyncIntervalMinutes = 30,
        historyRetentionDays = 30,
        mediaUploadQuotaMbPerDevice = 10,
        smsMonitoringEnabled = true,
        contactsSyncEnabled = true,
        deviceStatusBatteryEnabled = true,
        appUsageDashboardEnabled = true,
        advancedAppReportsEnabled = true,
        advancedSchedulingEnabled = true,
        ambientAudioEnabled = true,
        maxAmbientAudioSeconds = 30,
        prioritySupportEnabled = false
    )

    val DEFAULT_VIP_PLAN = SubscriptionPlanConfig(
        planId = PLAN_VIP,
        planName = "VIP",
        monthlyPriceBdt = 199,
        maxChildDevices = 3,
        maxCallLogRecords = 0, // Governed by 90-day retention
        maxSocialNotificationRecords = 0, // Governed by 90-day retention
        maxBrowserHistoryRecords = 0, // Governed by 90-day retention
        maxPhotosPerDevice = 100,
        dailyRemoteActionQuota = 100,
        allowedSyncIntervalsMinutes = listOf(5, 15, 30),
        defaultSyncIntervalMinutes = 15,
        historyRetentionDays = 90,
        mediaUploadQuotaMbPerDevice = 40,
        smsMonitoringEnabled = true,
        contactsSyncEnabled = true,
        deviceStatusBatteryEnabled = true,
        appUsageDashboardEnabled = true,
        advancedAppReportsEnabled = true,
        advancedSchedulingEnabled = true,
        ambientAudioEnabled = true,
        maxAmbientAudioSeconds = 120,
        prioritySupportEnabled = true
    )

    val DEFAULT_PLANS: Map<String, SubscriptionPlanConfig> = mapOf(
        PLAN_FREE to DEFAULT_FREE_PLAN,
        PLAN_PRO to DEFAULT_PRO_PLAN,
        PLAN_VIP to DEFAULT_VIP_PLAN
    )

    fun normalizePlanId(rawTier: String?): String {
        val upper = rawTier?.trim()?.uppercase().orEmpty()
        return when {
            upper.contains(PLAN_VIP) -> PLAN_VIP
            upper.contains(PLAN_PRO) -> PLAN_PRO
            else -> PLAN_FREE
        }
    }

    fun getDefaultPlan(planId: String): SubscriptionPlanConfig {
        return when (normalizePlanId(planId)) {
            PLAN_VIP -> DEFAULT_VIP_PLAN
            PLAN_PRO -> DEFAULT_PRO_PLAN
            else -> DEFAULT_FREE_PLAN
        }
    }

    fun isExpired(family: Family?, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (family == null) return false
        val baseTier = normalizePlanId(family.subscriptionTier)
        val explicitExpired = family.subscriptionStatus.equals("EXPIRED", ignoreCase = true)
        if (explicitExpired) return true
        if (baseTier == PLAN_FREE) return false
        return family.subscriptionExpiresAt > 0L && nowMs > family.subscriptionExpiresAt
    }

    fun resolveEffectivePolicy(
        family: Family?,
        remotePlans: Map<String, SubscriptionPlanConfig> = emptyMap(),
        nowMs: Long = System.currentTimeMillis()
    ): EffectiveSubscriptionPolicy {
        val accountStatus = (family?.accountStatus ?: "APPROVED").uppercase()
        val isPending = accountStatus.contains("PENDING")
        val isSuspended = accountStatus.contains("SUSPEND")
        val baseTier = normalizePlanId(family?.subscriptionTier)
        val expired = isExpired(family, nowMs)

        // When a paid plan expires, fall back to FREE plan limits immediately while marking isExpired = true
        val effectivePlanId = if (expired) PLAN_FREE else baseTier
        val template = remotePlans[effectivePlanId] ?: getDefaultPlan(effectivePlanId)
        val overrides: FamilySubscriptionOverrides? = if (expired) null else family?.customOverrides

        val allowedIntervals = (overrides?.allowedSyncIntervalsMinutes
            ?.filter { it > 0 }
            ?.distinct()
            ?.sorted()
            ?.takeIf { it.isNotEmpty() }
            ?: template.allowedSyncIntervalsMinutes)

        val defaultInterval = if (template.defaultSyncIntervalMinutes in allowedIntervals) {
            template.defaultSyncIntervalMinutes
        } else {
            allowedIntervals.firstOrNull() ?: 240
        }

        val resolvedMaxDevices = when {
            expired -> (remotePlans[PLAN_FREE] ?: DEFAULT_FREE_PLAN).maxChildDevices.coerceAtLeast(1)
            overrides?.maxChildDevices != null -> overrides.maxChildDevices.coerceAtLeast(1)
            else -> template.maxChildDevices.coerceAtLeast(1)
        }

        val ambientEnabled = overrides?.ambientAudioEnabled ?: template.ambientAudioEnabled
        val maxAudioSecs = (overrides?.maxAmbientAudioSeconds ?: template.maxAmbientAudioSeconds)
            .let { if (ambientEnabled) it.coerceAtLeast(1) else 0 }

        val resolvedSubStatus = when {
            isSuspended -> "SUSPENDED"
            isPending -> "PENDING_APPROVAL"
            expired -> "EXPIRED"
            else -> "ACTIVE"
        }

        val hasOverrides = overrides != null && listOfNotNull<Any>(
            overrides.maxChildDevices,
            overrides.dailyRemoteActionQuota,
            overrides.maxCallLogRecords,
            overrides.maxSocialNotificationRecords,
            overrides.maxBrowserHistoryRecords,
            overrides.maxPhotosPerDevice,
            overrides.historyRetentionDays,
            overrides.allowedSyncIntervalsMinutes,
            overrides.mediaUploadQuotaMbPerDevice,
            overrides.ambientAudioEnabled,
            overrides.maxAmbientAudioSeconds
        ).isNotEmpty()

        return EffectiveSubscriptionPolicy(
            planId = effectivePlanId,
            basePlanId = baseTier,
            planName = template.planName,
            monthlyPriceBdt = template.monthlyPriceBdt,
            maxChildDevices = resolvedMaxDevices,
            maxCallLogRecords = overrides?.maxCallLogRecords ?: template.maxCallLogRecords,
            maxSocialNotificationRecords = overrides?.maxSocialNotificationRecords ?: template.maxSocialNotificationRecords,
            maxBrowserHistoryRecords = overrides?.maxBrowserHistoryRecords ?: template.maxBrowserHistoryRecords,
            maxPhotosPerDevice = (overrides?.maxPhotosPerDevice ?: template.maxPhotosPerDevice).coerceAtLeast(1),
            dailyRemoteActionQuota = (overrides?.dailyRemoteActionQuota ?: template.dailyRemoteActionQuota).coerceAtLeast(0),
            allowedSyncIntervalsMinutes = allowedIntervals,
            defaultSyncIntervalMinutes = defaultInterval,
            historyRetentionDays = (overrides?.historyRetentionDays ?: template.historyRetentionDays).coerceAtLeast(0),
            mediaUploadQuotaMbPerDevice = (overrides?.mediaUploadQuotaMbPerDevice ?: template.mediaUploadQuotaMbPerDevice).coerceAtLeast(1),
            smsMonitoringEnabled = template.smsMonitoringEnabled,
            contactsSyncEnabled = template.contactsSyncEnabled,
            deviceStatusBatteryEnabled = template.deviceStatusBatteryEnabled,
            appUsageDashboardEnabled = template.appUsageDashboardEnabled,
            advancedAppReportsEnabled = if (expired) false else template.advancedAppReportsEnabled,
            advancedSchedulingEnabled = if (expired) false else template.advancedSchedulingEnabled,
            ambientAudioEnabled = ambientEnabled,
            maxAmbientAudioSeconds = maxAudioSecs,
            prioritySupportEnabled = if (expired) false else template.prioritySupportEnabled,
            accountStatus = accountStatus,
            subscriptionStatus = resolvedSubStatus,
            isExpired = expired,
            isSuspended = isSuspended,
            isPendingApproval = isPending,
            subscriptionStartAt = family?.subscriptionStartAt ?: 0L,
            subscriptionExpiresAt = family?.subscriptionExpiresAt ?: 0L,
            timezoneId = family?.timezoneId?.takeIf { it.isNotBlank() } ?: "Asia/Dhaka",
            hasCustomOverrides = hasOverrides
        )
    }

    fun safeZoneId(timezoneId: String?): ZoneId {
        return try {
            if (timezoneId.isNullOrBlank()) ZoneId.of("Asia/Dhaka") else ZoneId.of(timezoneId)
        } catch (_: Exception) {
            ZoneId.of("UTC")
        }
    }

    fun dateKeyForTimezone(timezoneId: String?, nowMs: Long = System.currentTimeMillis()): String {
        val zone = safeZoneId(timezoneId)
        return Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate().format(DATE_KEY_FORMATTER)
    }

    fun millisUntilMidnight(timezoneId: String?, nowMs: Long = System.currentTimeMillis()): Long {
        val zone = safeZoneId(timezoneId)
        val zonedNow = Instant.ofEpochMilli(nowMs).atZone(zone)
        val nextMidnight: ZonedDateTime = zonedNow.toLocalDate().plusDays(1).atStartOfDay(zone)
        return (nextMidnight.toInstant().toEpochMilli() - nowMs).coerceAtLeast(0L)
    }

    fun effectiveDailyActionsUsed(family: Family?, nowMs: Long = System.currentTimeMillis()): Int {
        if (family == null) return 0
        val todayKey = dateKeyForTimezone(family.timezoneId, nowMs)
        return if (family.dailyActionDateKey == todayKey) {
            family.dailyActionCount.coerceAtLeast(0)
        } else {
            0
        }
    }

    fun effectiveDailyActionsRemaining(
        family: Family?,
        policy: EffectiveSubscriptionPolicy,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val used = effectiveDailyActionsUsed(family, nowMs)
        return (policy.dailyRemoteActionQuota - used).coerceAtLeast(0)
    }

    fun isCommandCountingAgainstQuota(action: String): Boolean {
        return when (action.trim().uppercase()) {
            "SET_PRUNE_INTERVAL" -> false
            else -> true
        }
    }

    fun canSendRemoteCommand(
        family: Family?,
        action: String,
        params: Map<String, String> = emptyMap(),
        remotePlans: Map<String, SubscriptionPlanConfig> = emptyMap(),
        nowMs: Long = System.currentTimeMillis()
    ): RemoteActionGateResult {
        val policy = resolveEffectivePolicy(family, remotePlans, nowMs)
        val normalizedAction = action.trim().uppercase()

        if (policy.isSuspended) {
            return RemoteActionGateResult.Blocked(
                reason = "Your family account is suspended. Please contact support to restore remote controls.",
                upgradeRecommended = false
            )
        }
        if (policy.isPendingApproval) {
            return RemoteActionGateResult.Blocked(
                reason = "Your family account is pending approval.",
                upgradeRecommended = false
            )
        }

        if (!isCommandCountingAgainstQuota(normalizedAction)) {
            return RemoteActionGateResult.Allowed
        }

        if (normalizedAction == "RECORD_AUDIO" && !policy.ambientAudioEnabled) {
            return RemoteActionGateResult.Blocked(
                reason = if (policy.isExpired) {
                    "Your ${policy.basePlanId} subscription has expired. Renew PRO or VIP to use Ambient Audio Recording."
                } else {
                    "Ambient audio recording is available on PRO (up to 30s) and VIP (up to 120s) plans."
                },
                upgradeRecommended = true
            )
        }

        val usedToday = effectiveDailyActionsUsed(family, nowMs)
        if (usedToday >= policy.dailyRemoteActionQuota) {
            val resetHours = millisUntilMidnight(policy.timezoneId, nowMs) / 3600_000L
            val resetMins = (millisUntilMidnight(policy.timezoneId, nowMs) % 3600_000L) / 60_000L
            val upgradeText = when {
                policy.isExpired -> "Your ${policy.basePlanId} plan expired (now on FREE ${policy.dailyRemoteActionQuota}/day limit). Renew your subscription or wait ${resetHours}h ${resetMins}m for midnight reset."
                policy.planId == PLAN_FREE -> "Daily remote action limit (${policy.dailyRemoteActionQuota}/day on FREE) reached. Upgrade to PRO (30/day) or VIP (100/day), or wait ${resetHours}h ${resetMins}m."
                policy.planId == PLAN_PRO -> "Daily remote action limit (${policy.dailyRemoteActionQuota}/day on PRO) reached. Upgrade to VIP (100/day), or wait ${resetHours}h ${resetMins}m."
                else -> "Daily remote action limit (${policy.dailyRemoteActionQuota}/day) reached. Resets in ${resetHours}h ${resetMins}m."
            }
            return RemoteActionGateResult.Blocked(
                reason = upgradeText,
                upgradeRecommended = policy.planId != PLAN_VIP || policy.isExpired
            )
        }

        if (normalizedAction == "SEND_SMS") {
            val number = params["number"].orEmpty().trim()
            val message = params["message"].orEmpty().trim()
            if (number.isBlank() || message.isBlank()) {
                return RemoteActionGateResult.Blocked(
                    reason = "Phone number and SMS message cannot be empty.",
                    upgradeRecommended = false
                )
            }
        }

        return RemoteActionGateResult.Allowed
    }

    fun canPairMoreDevices(
        family: Family?,
        currentDeviceCount: Int,
        remotePlans: Map<String, SubscriptionPlanConfig> = emptyMap(),
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val policy = resolveEffectivePolicy(family, remotePlans, nowMs)
        if (policy.isSuspended || policy.isPendingApproval) return false
        return currentDeviceCount < policy.maxChildDevices
    }

    fun sanitizeSyncInterval(requestedMinutes: Int, policy: EffectiveSubscriptionPolicy): Int {
        return if (requestedMinutes in policy.allowedSyncIntervalsMinutes) {
            requestedMinutes
        } else {
            policy.defaultSyncIntervalMinutes
        }
    }

    fun formatIntervalLabel(minutes: Int): String = when (minutes) {
        5 -> "5 min"
        10 -> "10 min"
        15 -> "15 min"
        30 -> "30 min"
        60 -> "1 hour"
        120 -> "2 hours"
        240 -> "4 hours"
        480 -> "8 hours"
        720 -> "12 hours"
        else -> if (minutes >= 60 && minutes % 60 == 0) "${minutes / 60} hours" else "$minutes min"
    }

    fun computeRetentionCutoffMs(retentionDays: Int, nowMs: Long = System.currentTimeMillis()): Long {
        if (retentionDays <= 0) return 0L
        return (nowMs - TimeUnit.DAYS.toMillis(retentionDays.toLong())).coerceAtLeast(0L)
    }

    /**
     * Pure deterministic pruning selector applying BOTH time-based retention and max-count limits.
     * Input items do not need to be pre-sorted. Returns IDs that should be deleted.
     */
    fun selectIdsToPrune(
        items: List<PruneTimestampItem>,
        maxKeepCount: Int, // <= 0 means unlimited count (time-based retention only)
        retentionDays: Int,
        nowMs: Long = System.currentTimeMillis(),
        separateSmsBucket: Boolean = false
    ): List<String> {
        if (items.isEmpty()) return emptyList()
        val cutoffMs = computeRetentionCutoffMs(retentionDays, nowMs)
        val toDeleteIds = linkedSetOf<String>()

        if (cutoffMs > 0L) {
            for (item in items) {
                if (item.timestamp in 1 until cutoffMs || item.timestamp == 0L) {
                    toDeleteIds.add(item.id)
                }
            }
        }

        if (maxKeepCount > 0) {
            val surviving = items.filter { it.id !in toDeleteIds }
            if (separateSmsBucket) {
                val social = surviving.filter { !it.isSms }.sortedByDescending { it.timestamp }
                val sms = surviving.filter { it.isSms }.sortedByDescending { it.timestamp }
                if (social.size > maxKeepCount) {
                    social.drop(maxKeepCount).forEach { toDeleteIds.add(it.id) }
                }
                if (sms.size > maxKeepCount) {
                    sms.drop(maxKeepCount).forEach { toDeleteIds.add(it.id) }
                }
            } else {
                val sortedDesc = surviving.sortedByDescending { it.timestamp }
                if (sortedDesc.size > maxKeepCount) {
                    sortedDesc.drop(maxKeepCount).forEach { toDeleteIds.add(it.id) }
                }
            }
        }

        return toDeleteIds.toList()
    }

    /**
     * Pure deterministic rolling photo overwrite selector.
     * Identifies existing oldest photo IDs to delete ONLY AFTER the new photo upload succeeds,
     * ensuring total gallery size after adding 1 new photo stays <= maxPhotosPerDevice.
     */
    fun selectOldestPhotosToOverwriteAfterUpload(
        existingPhotosExcludingNew: List<PruneTimestampItem>,
        maxPhotosPerDevice: Int
    ): List<String> {
        val safeLimit = maxPhotosPerDevice.coerceAtLeast(1)
        val keepExistingCount = (safeLimit - 1).coerceAtLeast(0)
        if (existingPhotosExcludingNew.size <= keepExistingCount) return emptyList()

        val deleteCount = existingPhotosExcludingNew.size - keepExistingCount
        return existingPhotosExcludingNew
            .sortedWith(compareBy<PruneTimestampItem> { it.timestamp }.thenBy { it.id })
            .take(deleteCount)
            .map { it.id }
    }

    private val SMS_PACKAGE_NAMES = setOf(
        "com.android.mms.sms",
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging",
        "com.android.mms"
    )

    fun isSmsNotificationRecord(packageName: String?, appName: String?): Boolean {
        val pkg = packageName?.trim()?.lowercase().orEmpty()
        if (pkg in SMS_PACKAGE_NAMES) return true
        return appName?.trim()?.equals("SMS Messages", ignoreCase = true) == true
    }
}
