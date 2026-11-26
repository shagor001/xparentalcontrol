package com.example.x_parentalcontrol.worker

import android.content.Context
import android.os.BatteryManager
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.device.DeviceOwnerManager
import com.example.x_parentalcontrol.core.device.UsageStatsRepository
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.model.BedtimeSchedule
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.core.model.EnforcementEvent
import com.example.x_parentalcontrol.core.model.SchoolTimeSchedule
import kotlinx.coroutines.flow.first
import java.util.Calendar
import java.util.concurrent.TimeUnit

class ScreenTimeEnforcerWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    private val deviceOwnerManager = DeviceOwnerManager(context)
    private val usageStatsRepo = UsageStatsRepository(context)
    private val firestoreRepo = FirestoreRepository()
    private val prefsManager = PreferencesManager(context)

    companion object {
        private const val TAG = "ScreenTimeEnforcerWork"
        private const val WORK_NAME = "FamilyGuardScreenTimeEnforcer"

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
    }

    override suspend fun doWork(): Result {
        Log.d(TAG, "Running screen-time enforcement job")

        val familyId = prefsManager.familyIdFlow.first()
        val deviceId = prefsManager.deviceIdFlow.first()
        val deviceName = prefsManager.deviceNameFlow.first()

        if (familyId.isNotBlank() && deviceId.isNotBlank()) {
            val batteryPct = getBatteryPercentage(context)
            val updatedDevice = ChildDevice(
                deviceId = deviceId,
                familyId = familyId,
                deviceName = deviceName,
                model = android.os.Build.MODEL,
                androidVersion = android.os.Build.VERSION.RELEASE,
                isOnline = true,
                isEnrolled = true,
                isDeviceOwner = deviceOwnerManager.isDeviceOwner(),
                hasUsageAccess = usageStatsRepo.hasUsageAccess(),
                batteryLevel = batteryPct,
                lastSyncTimestamp = System.currentTimeMillis()
            )
            firestoreRepo.updateChildDeviceStatus(updatedDevice)
        }

        if (!deviceOwnerManager.isDeviceOwner()) {
            Log.w(TAG, "Device Owner not provisioned; skipping enforcement")
            return Result.success()
        }

        if (familyId.isBlank() || deviceId.isBlank()) {
            Log.w(TAG, "Missing deviceId or familyId in prefs; skipping enforcement")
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

        val packagesToSuspend = mutableSetOf<String>()

        // 1. Check explicit blocked packages
        packagesToSuspend.addAll(policy.blockedPackages)

        // 2. Check per-app limits
        for ((pkg, limitMins) in policy.perAppLimitsMinutes) {
            if (limitMins > 0) {
                val currentUsage = appUsageMap[pkg] ?: 0
                if (currentUsage >= limitMins) {
                    packagesToSuspend.add(pkg)
                    Log.i(TAG, "App $pkg exceeded per-app limit ($currentUsage >= $limitMins mins)")
                }
            }
        }

        // 3. Check total daily limit
        if (policy.dailyLimitMinutes in 1..totalDailyUsage) {
            Log.i(TAG, "Total daily usage limit exceeded ($totalDailyUsage >= ${policy.dailyLimitMinutes} mins)")
            val installedRepo = com.example.x_parentalcontrol.core.device.AppInventoryRepository(context)
            val allApps = installedRepo.getInstalledAppInventory().map { it.packageName }
            packagesToSuspend.addAll(allApps)
        }

        // 4. Check Bedtime Schedule
        if (isBedtimeActive(policy.bedtimeSchedule)) {
            Log.i(TAG, "Bedtime active! Suspending non-essential apps.")
            val installedRepo = com.example.x_parentalcontrol.core.device.AppInventoryRepository(context)
            val allApps = installedRepo.getInstalledAppInventory().map { it.packageName }
            packagesToSuspend.addAll(allApps)
        }

        // 5. Check School Time Schedule
        if (isSchoolTimeActive(policy.schoolTimeSchedule)) {
            Log.i(TAG, "School-time active! Suspending non-essential apps.")
            val installedRepo = com.example.x_parentalcontrol.core.device.AppInventoryRepository(context)
            val allApps = installedRepo.getInstalledAppInventory().map { it.packageName }
            packagesToSuspend.addAll(allApps)
        }

        val suspendList = packagesToSuspend.toList()
        if (suspendList.isNotEmpty()) {
            val failed = deviceOwnerManager.suspendApplications(suspendList)
            val successCount = suspendList.size - failed.size

            val event = EnforcementEvent(
                deviceId = deviceId,
                timestamp = System.currentTimeMillis(),
                action = "ENFORCE_LIMITS",
                targetPackages = suspendList,
                success = failed.isEmpty(),
                message = "Suspended $successCount packages. Failed: ${failed.size}"
            )
            firestoreRepo.recordEnforcementEvent(familyId, event)
        }

        // Sync today's usage report to Firestore
        val report = usageStatsRepo.getTodayUsageReport(deviceId)
        firestoreRepo.uploadUsageReport(familyId, report)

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
        if (!bedtime.enabled) return false
        val cal = Calendar.getInstance()
        val currentDay = cal.get(Calendar.DAY_OF_WEEK)
        val isoDay = if (currentDay == Calendar.SUNDAY) 7 else currentDay - 1

        if (!bedtime.activeDays.contains(isoDay)) return false

        val currentHour = cal.get(Calendar.HOUR_OF_DAY)
        val currentMin = cal.get(Calendar.MINUTE)
        val currentMinsOfDay = currentHour * 60 + currentMin

        val startMins = bedtime.startHour * 60 + bedtime.startMinute
        val endMins = bedtime.endHour * 60 + bedtime.endMinute

        return if (startMins < endMins) {
            currentMinsOfDay in startMins until endMins
        } else {
            currentMinsOfDay >= startMins || currentMinsOfDay < endMins
        }
    }

    private fun isSchoolTimeActive(school: SchoolTimeSchedule): Boolean {
        if (!school.enabled) return false
        val cal = Calendar.getInstance()
        val currentDay = cal.get(Calendar.DAY_OF_WEEK)
        val isoDay = if (currentDay == Calendar.SUNDAY) 7 else currentDay - 1

        if (!school.activeDays.contains(isoDay)) return false

        val currentHour = cal.get(Calendar.HOUR_OF_DAY)
        val currentMin = cal.get(Calendar.MINUTE)
        val currentMinsOfDay = currentHour * 60 + currentMin

        val startMins = school.startHour * 60 + school.startMinute
        val endMins = school.endHour * 60 + school.endMinute

        return if (startMins < endMins) {
            currentMinsOfDay in startMins until endMins
        } else {
            currentMinsOfDay >= startMins || currentMinsOfDay < endMins
        }
    }
}
