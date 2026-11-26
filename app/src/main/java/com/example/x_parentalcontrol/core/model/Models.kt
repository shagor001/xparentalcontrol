package com.example.x_parentalcontrol.core.model

/**
 * Data models for FamilyGuard Platform.
 */

data class Family(
    val familyId: String = "",
    val name: String = "",
    val ownerParentId: String = "",
    val ownerParentEmail: String = "",
    val accountStatus: String = "APPROVED", // "PENDING_APPROVAL", "APPROVED", "SUSPENDED"
    val subscriptionTier: String = "PRO",   // "FREE", "PRO", "VIP"
    val maxChildDevices: Int = 5,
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
    val deviceName: String = "",
    val model: String = "",
    val androidVersion: String = "",
    val isOnline: Boolean = true,
    val isEnrolled: Boolean = false,
    val isDeviceOwner: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val batteryLevel: Int = 100,
    val lastSyncTimestamp: Long = System.currentTimeMillis(),
    val fcmToken: String = ""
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
    val dailyLimitMinutes: Int = 180, // Default 3 hours (0 = unlimited)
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
    val audioBase64: String = "", // Recorded Call Audio (M4A Base64)
    val timestamp: Long = System.currentTimeMillis()
)

data class PhotoLogItem(
    val photoId: String = "",
    val deviceId: String = "",
    val photoBase64: String = "", // Base64 thumbnail data URL (~50-80 KB)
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
