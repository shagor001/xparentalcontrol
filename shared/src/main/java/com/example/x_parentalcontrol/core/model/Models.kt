package com.example.x_parentalcontrol.core.model

/**
 * Data models for FamilyGuard Platform.
 */

data class FamilySubscriptionOverrides(
    val maxChildDevices: Int? = null,
    val dailyRemoteActionQuota: Int? = null,
    val maxCallLogRecords: Int? = null,
    val maxSocialNotificationRecords: Int? = null,
    val maxBrowserHistoryRecords: Int? = null,
    val maxPhotosPerDevice: Int? = null,
    val historyRetentionDays: Int? = null,
    val allowedSyncIntervalsMinutes: List<Int>? = null,
    val mediaUploadQuotaMbPerDevice: Int? = null,
    val ambientAudioEnabled: Boolean? = null,
    val maxAmbientAudioSeconds: Int? = null
)

data class SubscriptionPlanConfig(
    val planId: String = "FREE", // FREE, PRO, VIP
    val planName: String = "Free",
    val monthlyPriceBdt: Int = 0,
    val maxChildDevices: Int = 1,
    val maxCallLogRecords: Int = 10, // <= 0 means time-retention governed (e.g. VIP 90 days)
    val maxSocialNotificationRecords: Int = 50, // <= 0 means time-retention governed
    val maxBrowserHistoryRecords: Int = 10, // <= 0 means time-retention governed
    val maxPhotosPerDevice: Int = 5,
    val dailyRemoteActionQuota: Int = 5,
    val allowedSyncIntervalsMinutes: List<Int> = listOf(60, 120, 240, 480, 720),
    val defaultSyncIntervalMinutes: Int = 240,
    val historyRetentionDays: Int = 0, // 0 = count-limited only; 30 = 30 days; 90 = 90 days
    val mediaUploadQuotaMbPerDevice: Int = 2,
    val smsMonitoringEnabled: Boolean = true,
    val contactsSyncEnabled: Boolean = true,
    val deviceStatusBatteryEnabled: Boolean = true,
    val appUsageDashboardEnabled: Boolean = true,
    val advancedAppReportsEnabled: Boolean = false,
    val advancedSchedulingEnabled: Boolean = false,
    val ambientAudioEnabled: Boolean = false,
    val maxAmbientAudioSeconds: Int = 0,
    val prioritySupportEnabled: Boolean = false,
    val updatedAt: Long = 0L
)

data class Family(
    val familyId: String = "",
    val name: String = "",
    val ownerParentId: String = "",
    val ownerParentEmail: String = "",
    val childAuthUids: List<String> = emptyList(),
    val accountStatus: String = "APPROVED", // "PENDING_APPROVAL", "APPROVED", "SUSPENDED"
    val subscriptionTier: String = "FREE",   // "FREE", "PRO", "VIP"
    val subscriptionStatus: String = "ACTIVE", // "ACTIVE", "EXPIRED", "SUSPENDED", "PENDING_APPROVAL"
    val subscriptionStartAt: Long = System.currentTimeMillis(),
    val subscriptionExpiresAt: Long = 0L, // 0L = no expiration (FREE / perpetual)
    val maxChildDevices: Int = 1,
    val timezoneId: String = "Asia/Dhaka",
    val dailyActionDateKey: String = "",
    val dailyActionCount: Int = 0,
    val totalStorageBytesUsed: Long = 0L,
    val lastRefundedDeviceId: String = "",
    val lastRefundedCommandId: String = "",
    val customOverrides: FamilySubscriptionOverrides? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val deviceCount: Int = 0
)

data class ParentProfile(
    val parentId: String = "",
    val email: String = "",
    val displayName: String = "",
    val familyId: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class ChildDevice(
    val deviceId: String = "",
    val familyId: String = "",
    val childAuthUid: String = "",
    val deviceName: String = "",
    val model: String = "",
    val androidVersion: String = "",
    val isOnline: Boolean = true,
    val isEnrolled: Boolean = false,
    val isDeviceOwner: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val hasLocationAccess: Boolean = false,
    val batteryLevel: Int = 100,
    val lastSyncTimestamp: Long = System.currentTimeMillis(),
    val fcmToken: String = "",
    val photoCount: Int = 0,
    val storageBytesUsed: Long = 0L,
    val lastCallAt: Long = 0L,
    val lastPhotoAt: Long = 0L,
    val lastWebAt: Long = 0L,
    val lastContactAt: Long = 0L,
    val lastCommandAt: Long = 0L
)

data class AppInventoryItem(
    val packageName: String = "",
    val appName: String = "",
    val isSystemApp: Boolean = false,
    val isLaunchable: Boolean = true,
    val category: String = "General",
    val isBlocked: Boolean = false,
    val isProtected: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

data class BedtimeSchedule(
    val enabled: Boolean = false,
    val startHour: Int = 21, // 9 PM
    val startMinute: Int = 0,
    val endHour: Int = 7,   // 7 AM
    val endMinute: Int = 0,
    val activeDays: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7) // 1=Mon, 7=Sun
)

data class SchoolTimeSchedule(
    val enabled: Boolean = false,
    val startHour: Int = 8,  // 8 AM
    val startMinute: Int = 30,
    val endHour: Int = 15,   // 3:30 PM
    val endMinute: Int = 30,
    val activeDays: List<Int> = listOf(1, 2, 3, 4, 5) // Mon-Fri
)

data class DevicePolicy(
    val deviceId: String = "",
    val version: Long = 1L,
    val dailyLimitMinutes: Int = 0, // Default 0 = Unlimited (until explicitly set by parent)
    val perAppLimitsMinutes: Map<String, Int> = emptyMap(), // Package -> Minutes limit
    val blockedPackages: List<String> = emptyList(),
    val bedtimeSchedule: BedtimeSchedule = BedtimeSchedule(),
    val schoolTimeSchedule: SchoolTimeSchedule = SchoolTimeSchedule(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class UsageReport(
    val deviceId: String = "",
    val date: String = "", // YYYY-MM-DD
    val totalForegroundMinutes: Int = 0,
    val appUsageMinutes: Map<String, Int> = emptyMap(),
    val lastUpdated: Long = System.currentTimeMillis()
)

data class EnforcementEvent(
    val eventId: String = "",
    val deviceId: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val action: String = "", // e.g. "APP_SUSPENDED", "BEDTIME_ACTIVE", "DAILY_LIMIT_EXCEEDED"
    val targetPackages: List<String> = emptyList(),
    val success: Boolean = true,
    val message: String = ""
)

data class NotificationLogItem(
    val notificationId: String = "",
    val deviceId: String = "",
    val packageName: String = "",
    val appName: String = "",
    val title: String = "",
    val text: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class CallLogItem(
    val logId: String = "",
    val deviceId: String = "",
    val callerName: String = "",
    val phoneNumber: String = "",
    val callType: String = "", // "INCOMING", "OUTGOING", "MISSED", "REJECTED"
    val durationSeconds: Long = 0L,
    val audioBase64: String = "", // Legacy inline audio (new recordings store in call_audio/{logId})
    val hasRecording: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class PhotoLogItem(
    val photoId: String = "",
    val deviceId: String = "",
    val photoBase64: String = "", // Base64 thumbnail data URL (~50-80 KB)
    val storagePath: String = "", // Optional Firebase Storage object path if Blaze Storage is enabled
    val fileName: String = "",
    val sizeBytes: Long = 0L,
    val source: String = "CAMERA", // "CAMERA", "DOWNLOAD", "SCREENSHOT", "MESSAGING"
    val timestamp: Long = System.currentTimeMillis()
)

data class ContactItem(
    val contactId: String = "",
    val deviceId: String = "",
    val displayName: String = "",
    val phoneNumber: String = "",
    val email: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class WebsiteLogItem(
    val logId: String = "",
    val deviceId: String = "",
    val url: String = "",
    val domain: String = "",
    val browserApp: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class RemoteCommand(
    val commandId: String = "",
    val deviceId: String = "",
    val action: String = "", // "GET_LOCATION", "TAKE_PICTURE", "RECORD_AUDIO", "RING_PHONE", "VIBRATE", "SHOW_POPUP", "SEND_SMS", "HIDE_ICON", "SHOW_ICON", "SYNC_CONTACTS"
    val params: Map<String, String> = emptyMap(),
    val status: String = "PENDING", // PENDING, EXECUTED, FAILED
    val resultMessage: String = "",
    val quotaDateKey: String = "",
    val quotaCharged: Boolean = false,
    val quotaRefunded: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class EnrollmentInvitation(
    val invitationId: String = "",
    val familyId: String = "",
    val createdByParentId: String = "",
    val expiresAt: Long = System.currentTimeMillis() + (15 * 60 * 1000), // 15 mins default
    val status: String = "PENDING", // PENDING, USED, EXPIRED
    val createdAt: Long = System.currentTimeMillis()
)

data class PairingRequest(
    val requestId: String = "",
    val invitationId: String = "",
    val familyId: String = "",
    val ownerParentId: String = "",
    val childAuthUid: String = "",
    val childDeviceId: String = "",
    val childDeviceName: String = "",
    val childDeviceModel: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val createdAt: Long = System.currentTimeMillis()
)

data class AuditLog(
    val logId: String = "",
    val familyId: String = "",
    val actorId: String = "",
    val action: String = "",
    val targetId: String = "",
    val details: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class AppReleaseConfig(
    val configId: String = "latestRelease",
    val latestVersionCode: Long = 1L,
    val latestVersionName: String = "1.0",
    val apkUrl: String = "",
    val releaseNotes: String = "",
    val forceUpdate: Boolean = false,
    val minSupportedVersionCode: Long = 1L,
    val updatedAt: Long = 0L
)

