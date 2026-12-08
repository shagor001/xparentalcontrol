package com.example.x_parentalcontrol.worker

import android.content.Context
import android.os.BatteryManager
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.device.AppInventoryRepository
import com.example.x_parentalcontrol.core.device.DeviceOwnerManager
import com.example.x_parentalcontrol.core.device.ProtectedPackages
import com.example.x_parentalcontrol.core.device.UsageStatsRepository
import com.example.x_parentalcontrol.core.firebase.FirebaseAuthRepository
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.model.BedtimeSchedule
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.core.model.EnforcementEvent
import com.example.x_parentalcontrol.core.model.SchoolTimeSchedule
import com.example.x_parentalcontrol.service.FamilyGuardNotificationService
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class ScreenTimeEnforcerWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    private val deviceOwnerManager = DeviceOwnerManager(context)
    private val usageStatsRepo = UsageStatsRepository(context)
    private val authRepo = FirebaseAuthRepository()
    private val firestoreRepo = FirestoreRepository()
    private val prefsManager = PreferencesManager(context)

    companion object {
        private const val TAG = "ScreenTimeEnforcerWork"
        private const val WORK_NAME = "FamilyGuardScreenTimeEnforcer"
        private const val IMMEDIATE_WORK_NAME = "FamilyGuardImmediateScreenTimeEnforcer"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<ScreenTimeEnforcerWorker>(15, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
            Log.i(TAG, "Scheduled periodic screen-time enforcement worker")
        }

        fun runNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<ScreenTimeEnforcerWorker>().build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }

        fun cancel(context: Context) {
            val wm = WorkManager.getInstance(context.applicationContext)
            wm.cancelUniqueWork(WORK_NAME)
            wm.cancelUniqueWork(IMMEDIATE_WORK_NAME)
        }
    }

    override suspend fun doWork(): Result {
        Log.d(TAG, "Running screen-time enforcement job")

        val role = prefsManager.roleFlow.first()
        val familyId = prefsManager.familyIdFlow.first()
        val deviceId = prefsManager.deviceIdFlow.first()
        val deviceName = prefsManager.deviceNameFlow.first()

        if (role != "CHILD" || familyId.isBlank() || deviceId.isBlank()) {
            return Result.success()
        }

        authRepo.ensureChildAnonymousAuth()
        val batteryPct = getBatteryPercentage(context)
        val hasLocation = androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        val isOwner = deviceOwnerManager.isDeviceOwner()
        val hasUsage = usageStatsRepo.hasUsageAccess()
        val hasNotif = FamilyGuardNotificationService.isNotificationListenerEnabled(context)

        if (com.example.x_parentalcontrol.core.device.ChildSyncCache.shouldSyncDeviceStatus(
                context = context,
                batteryPct = batteryPct,
                isOwner = isOwner,
                hasUsage = hasUsage,
                hasNotif = hasNotif,
                hasLocation = hasLocation,
                minIntervalMs = 600_000L
            )
        ) {
            val updatedDevice = ChildDevice(
                deviceId = deviceId,
                familyId = familyId,
                deviceName = deviceName,
                model = android.os.Build.MODEL,
                androidVersion = android.os.Build.VERSION.RELEASE,
                isOnline = true,
                isEnrolled = true,
                isDeviceOwner = isOwner,
                hasUsageAccess = hasUsage,
                hasNotificationAccess = hasNotif,
                hasLocationAccess = hasLocation,
                batteryLevel = batteryPct,
                lastSyncTimestamp = System.currentTimeMillis()
            )
            firestoreRepo.updateChildDeviceStatus(updatedDevice)
            com.example.x_parentalcontrol.core.device.ChildSyncCache.recordDeviceStatusSynced(
                context = context,
                batteryPct = batteryPct,
                isOwner = isOwner,
                hasUsage = hasUsage,
                hasNotif = hasNotif,
                hasLocation = hasLocation
            )
        }

        if (!isOwner) {
            Log.w(TAG, "Device Owner not provisioned; skipping system suspension enforcement")
            if (hasUsage) {
                val report = usageStatsRepo.getTodayUsageReport(deviceId)
                if (com.example.x_parentalcontrol.core.device.ChildSyncCache.shouldSyncUsageReport(
                        context = context,
                        dateKey = report.date,
                        totalUsageMinutes = report.totalForegroundMinutes
                    )
                ) {
                    firestoreRepo.uploadUsageReport(familyId, report)
                    com.example.x_parentalcontrol.core.device.ChildSyncCache.recordUsageReportSynced(
                        context = context,
                        dateKey = report.date,
                        totalUsageMinutes = report.totalForegroundMinutes
                    )
                }
            }
            return Result.success()
        }

        // Fetch latest policy from Firestore
        val policy = try {
            val policyDoc = firestoreRepo.getDevicePolicyFlow(familyId, deviceId).first()
            policyDoc ?: DevicePolicy(deviceId = deviceId)
        } catch (e: Exception) {
            Log.e(TAG, "Failed fetching policy from firestore", e)
            DevicePolicy(deviceId = deviceId)
        }

        val appUsageMap = usageStatsRepo.getTodayUsageMinutes()
        val totalDailyUsage = appUsageMap.values.sum()
        val installedRepo = AppInventoryRepository(context)
        val allInstalledApps = installedRepo.getInstalledAppInventory().map { it.packageName }

        val packagesToSuspend = mutableSetOf<String>()

        // 1. Check explicit blocked packages (excluding policy tokens) and instant pause
        packagesToSuspend.addAll(
            com.example.x_parentalcontrol.core.model.PolicyRuleCodec.actualBlockedApps(policy.blockedPackages)
        )
        if (com.example.x_parentalcontrol.core.model.PolicyRuleCodec.isDevicePaused(policy.blockedPackages)) {
            Log.i(TAG, "Device pause active! Suspending non-essential apps.")
            packagesToSuspend.addAll(allInstalledApps)
        }

        // 2. Check per-app limits (excluding bonus keys)
        val perAppLimits = com.example.x_parentalcontrol.core.model.PolicyRuleCodec
            .actualPerAppLimits(policy.perAppLimitsMinutes)
        for ((pkg, limitMins) in perAppLimits) {
            if (limitMins > 0) {
                val currentUsage = appUsageMap[pkg] ?: 0
                if (currentUsage >= limitMins) {
                    packagesToSuspend.add(pkg)
                    Log.i(TAG, "App $pkg exceeded per-app limit ($currentUsage >= $limitMins mins)")
                }
            }
        }

        // 3. Check total daily limit (including any bonus minutes granted today)
        val effectiveDailyLimit = com.example.x_parentalcontrol.core.model.PolicyRuleCodec
            .effectiveDailyLimitMinutes(policy)
        if (effectiveDailyLimit in 1..totalDailyUsage) {
            Log.i(TAG, "Total daily usage limit exceeded ($totalDailyUsage >= $effectiveDailyLimit mins)")
            packagesToSuspend.addAll(allInstalledApps)
        }

        // 4. Check Bedtime Schedule
        if (isBedtimeActive(policy.bedtimeSchedule)) {
            Log.i(TAG, "Bedtime active! Suspending non-essential apps.")
            packagesToSuspend.addAll(allInstalledApps)
        }

        // 5. Check School Time Schedule
        if (isSchoolTimeActive(policy.schoolTimeSchedule)) {
            Log.i(TAG, "School-time active! Suspending non-essential apps.")
            packagesToSuspend.addAll(allInstalledApps)
        }

        val protectedPkgs = ProtectedPackages.getProtectedPackages(context)
        val finalSuspendSet = packagesToSuspend.filterNot { it in protectedPkgs }.toSet()

        val previouslyTracked = prefsManager.lastSuspendedPackagesFlow.first()
        val currentlySuspended = deviceOwnerManager.getSuspendedPackages(allInstalledApps).toSet()
        val toUnsuspend = ((previouslyTracked + currentlySuspended) - finalSuspendSet).toList()
        val toSuspend = (finalSuspendSet - currentlySuspended).toList()

        val failedUnsuspend = if (toUnsuspend.isNotEmpty()) {
            deviceOwnerManager.unsuspendApplications(toUnsuspend)
        } else {
            emptyList()
        }

        val failedSuspend = if (finalSuspendSet.isNotEmpty()) {
            deviceOwnerManager.suspendApplications(finalSuspendSet.toList())
        } else {
            emptyList()
        }

        prefsManager.setLastSuspendedPackages(finalSuspendSet)

        if (toSuspend.isNotEmpty() || toUnsuspend.isNotEmpty()) {
            val event = EnforcementEvent(
                deviceId = deviceId,
                timestamp = System.currentTimeMillis(),
                action = "ENFORCE_LIMITS",
                targetPackages = (toSuspend + toUnsuspend).distinct(),
                success = failedSuspend.isEmpty() && failedUnsuspend.isEmpty(),
                message = "Suspended: ${finalSuspendSet.size}, Unsuspended: ${toUnsuspend.size - failedUnsuspend.size}, Failed: ${failedSuspend.size + failedUnsuspend.size}"
            )
            firestoreRepo.recordEnforcementEvent(familyId, event)
        }

        // Sync today's usage report to Firestore only when total usage changed (or hourly refresh)
        val report = usageStatsRepo.getTodayUsageReport(deviceId)
        if (com.example.x_parentalcontrol.core.device.ChildSyncCache.shouldSyncUsageReport(
                context = context,
                dateKey = report.date,
                totalUsageMinutes = report.totalForegroundMinutes
            )
        ) {
            firestoreRepo.uploadUsageReport(familyId, report)
            com.example.x_parentalcontrol.core.device.ChildSyncCache.recordUsageReportSynced(
                context = context,
                dateKey = report.date,
                totalUsageMinutes = report.totalForegroundMinutes
            )
        }

        return Result.success()
    }

    private fun getBatteryPercentage(context: Context): Int {
        return try {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            if (level in 1..100) level else 85
        } catch (e: Exception) {
            85
        }
    }

    private fun isBedtimeActive(bedtime: BedtimeSchedule): Boolean {
        return com.example.x_parentalcontrol.core.model.PolicyRuleCodec.isScheduleActiveNow(
            enabled = bedtime.enabled,
            startHour = bedtime.startHour,
            startMinute = bedtime.startMinute,
            endHour = bedtime.endHour,
            endMinute = bedtime.endMinute,
            activeDays = bedtime.activeDays
        )
    }

    private fun isSchoolTimeActive(school: SchoolTimeSchedule): Boolean {
        return com.example.x_parentalcontrol.core.model.PolicyRuleCodec.isScheduleActiveNow(
            enabled = school.enabled,
            startHour = school.startHour,
            startMinute = school.startMinute,
            endHour = school.endHour,
            endMinute = school.endMinute,
            activeDays = school.activeDays
        )
    }
}
