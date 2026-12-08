package com.example.x_parentalcontrol.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.x_parentalcontrol.core.datastore.PreferencesManager
import com.example.x_parentalcontrol.core.firebase.FirebaseAuthRepository
import com.example.x_parentalcontrol.core.firebase.FirestoreRepository
import com.example.x_parentalcontrol.core.subscription.SubscriptionConfig
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class LogPruningWorker(
    private val context: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(context, workerParams) {

    private val authRepo = FirebaseAuthRepository()
    private val firestoreRepo = FirestoreRepository()
    private val prefsManager = PreferencesManager(context)

    companion object {
        private const val TAG = "LogPruningWorker"
        private const val PERIODIC_WORK_NAME = "FamilyGuardPeriodicLogPruner"
        private const val SHORT_WORK_NAME = "FamilyGuardShortLogPruner"
        private const val IMMEDIATE_WORK_NAME = "FamilyGuardImmediateLogPruner"
        private const val KEY_IS_IMMEDIATE = "is_immediate_run"

        val PRUNE_INTERVAL_OPTIONS: List<Int>
            get() = SubscriptionConfig.ALL_SUPPORTED_SYNC_INTERVALS

        val DEFAULT_INTERVAL_MINUTES: Int
            get() = SubscriptionConfig.DEFAULT_FREE_PLAN.defaultSyncIntervalMinutes

        fun formatIntervalLabel(minutes: Int): String = SubscriptionConfig.formatIntervalLabel(minutes)

        fun schedule(context: Context, intervalMinutes: Int, replaceExisting: Boolean = false) {
            val safeInterval = if (intervalMinutes in PRUNE_INTERVAL_OPTIONS) {
                intervalMinutes
            } else {
                DEFAULT_INTERVAL_MINUTES
            }
            val workManager = WorkManager.getInstance(context.applicationContext)

            if (safeInterval < 15) {
                workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
                val request = OneTimeWorkRequestBuilder<LogPruningWorker>()
                    .setInitialDelay(safeInterval.toLong(), TimeUnit.MINUTES)
                    .build()
                val policy = if (replaceExisting) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP
                workManager.enqueueUniqueWork(SHORT_WORK_NAME, policy, request)
                Log.i(TAG, "Scheduled short-interval log pruning every $safeInterval min (replace=$replaceExisting)")
            } else {
                workManager.cancelUniqueWork(SHORT_WORK_NAME)
                val request = PeriodicWorkRequestBuilder<LogPruningWorker>(safeInterval.toLong(), TimeUnit.MINUTES)
                    .build()
                val policy = if (replaceExisting) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP
                workManager.enqueueUniquePeriodicWork(PERIODIC_WORK_NAME, policy, request)
                Log.i(TAG, "Scheduled periodic log pruning every $safeInterval min (replace=$replaceExisting)")
            }
        }

        fun runNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<LogPruningWorker>()
                .setInputData(workDataOf(KEY_IS_IMMEDIATE to true))
                .build()
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }

    override suspend fun doWork(): Result {
        val isImmediateRun = inputData.getBoolean(KEY_IS_IMMEDIATE, false)
        val role = prefsManager.roleFlow.first()
        val familyId = prefsManager.familyIdFlow.first()
        val deviceId = prefsManager.deviceIdFlow.first()
        var intervalMinutes = prefsManager.pruneIntervalMinutesFlow.first()

        var totalDeleted = 0

        try {
            if (familyId.isNotBlank()) {
                val policy = firestoreRepo.getEffectivePolicyOnce(familyId)
                val sanitized = SubscriptionConfig.sanitizeSyncInterval(intervalMinutes, policy)
                if (sanitized != intervalMinutes) {
                    intervalMinutes = sanitized
                    prefsManager.setPruneIntervalMinutes(sanitized)
                    schedule(context, sanitized, replaceExisting = true)
                    Log.i(TAG, "Auto-adjusted sync/prune interval to ${sanitized}m for ${policy.planId} plan.")
                }
            }

            if (role == "PARENT" && familyId.isNotBlank() && authRepo.currentUser != null) {
                val deviceIds = firestoreRepo.getFamilyDeviceIdsOnce(familyId)
                for (targetDeviceId in deviceIds) {
                    totalDeleted += firestoreRepo.pruneDeviceLogs(familyId, targetDeviceId)
                }
                prefsManager.setLastPruneTimestamp(System.currentTimeMillis())
                Log.i(TAG, "Parent periodic prune complete across ${deviceIds.size} device(s), deleted $totalDeleted old log(s).")
            } else if (role == "CHILD" && familyId.isNotBlank() && deviceId.isNotBlank()) {
                authRepo.ensureChildAnonymousAuth()
                totalDeleted = firestoreRepo.pruneDeviceLogs(familyId, deviceId)
                prefsManager.setLastPruneTimestamp(System.currentTimeMillis())
                Log.i(TAG, "Child periodic prune complete for $deviceId, deleted $totalDeleted old log(s).")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Periodic log pruning skipped/failed: ${e.message}")
        } finally {
            // Re-chain <15 minute short-interval runs (e.g. VIP 5-minute sync) because WorkManager PeriodicWorkRequest has a 15-min minimum
            if (!isImmediateRun && intervalMinutes in PRUNE_INTERVAL_OPTIONS && intervalMinutes < 15) {
                schedule(context, intervalMinutes, replaceExisting = true)
            }
        }

        return Result.success()
    }
}
