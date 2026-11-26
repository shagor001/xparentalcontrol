package com.example.x_parentalcontrol.core.device

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.util.Log
import com.example.x_parentalcontrol.core.model.UsageReport
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class UsageStatsRepository(private val context: Context) {

    private val usageStatsManager =
        context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

    companion object {
        private const val TAG = "UsageStatsRepo"
    }

    /**
     * Checks if Usage Access permission is granted.
     * Uses unsafeCheckOpNoThrow on API 29+ and fallback query check.
     */
    fun hasUsageAccess(): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
            if (mode == AppOpsManager.MODE_ALLOWED) return true

            // Fallback check: query usage stats for last hour
            val now = System.currentTimeMillis()
            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                now - (1000 * 60 * 60),
                now
            )
            !stats.isNullOrEmpty()
        } catch (e: Exception) {
            Log.e(TAG, "Error checking usage access", e)
            false
        }
    }

    /**
     * Intent to open Usage Access Settings screen.
     */
    fun getUsageAccessSettingsIntent(): Intent {
        return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    }

    /**
     * Queries foreground usage stats for today (since midnight).
     * Returns a map of package name -> total foreground minutes.
     */
    fun getTodayUsageMinutes(): Map<String, Int> {
        if (!hasUsageAccess()) {
            Log.w(TAG, "Usage access permission not granted")
            return emptyMap()
        }

        val midnight = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val now = System.currentTimeMillis()
        val events = usageStatsManager.queryEvents(midnight, now)
        val usageMapMs = mutableMapOf<String, Long>()
        val lastEventTime = mutableMapOf<String, Long>()

        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName

            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> {
                    lastEventTime[pkg] = event.timeStamp
                }
                UsageEvents.Event.ACTIVITY_PAUSED -> {
                    val startTime = lastEventTime.remove(pkg)
                    if (startTime != null && startTime >= midnight) {
                        val duration = event.timeStamp - startTime
                        if (duration > 0) {
                            usageMapMs[pkg] = (usageMapMs[pkg] ?: 0L) + duration
                        }
                    }
                }
            }
        }

        // Handle apps currently in foreground
        for ((pkg, startTime) in lastEventTime) {
            if (startTime >= midnight) {
                val duration = now - startTime
                if (duration > 0) {
                    usageMapMs[pkg] = (usageMapMs[pkg] ?: 0L) + duration
                }
            }
        }

        return usageMapMs.mapValues { (_, ms) -> (ms / (1000 * 60)).toInt() }
    }

    /**
     * Generates a complete UsageReport document for today.
     */
    fun getTodayUsageReport(deviceId: String): UsageReport {
        val appUsage = getTodayUsageMinutes()
        val totalMinutes = appUsage.values.sum()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayStr = dateFormat.format(Date())

        return UsageReport(
            deviceId = deviceId,
            date = todayStr,
            totalForegroundMinutes = totalMinutes,
            appUsageMinutes = appUsage,
            lastUpdated = System.currentTimeMillis()
        )
    }
}
