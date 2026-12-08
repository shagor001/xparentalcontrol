package com.example.x_parentalcontrol.core.device

import android.content.Context
import com.example.x_parentalcontrol.core.model.ContactItem
import kotlin.math.abs

/**
 * Persistent local sync cache on child devices to eliminate redundant Firestore writes
 * across restarts, OS contact sync bursts, and duplicate background workers.
 */
object ChildSyncCache {

    private const val CONTACTS_PREFS = "xparental_contacts_sync_cache"
    private const val PHOTOS_PREFS = "xparental_photos_sync_cache"
    private const val STATUS_PREFS = "xparental_status_sync_cache"

    private const val KEY_UPLOADED_PHOTO_IDS = "uploaded_photo_ids"
    private const val MAX_CACHED_PHOTO_IDS = 200

    private const val KEY_LAST_STATUS_TS = "last_status_ts"
    private const val KEY_LAST_STATUS_BATTERY = "last_status_battery"
    private const val KEY_LAST_STATUS_FLAGS = "last_status_flags"

    private const val KEY_LAST_USAGE_DATE = "last_usage_date"
    private const val KEY_LAST_USAGE_TOTAL_MINS = "last_usage_total_mins"
    private const val KEY_LAST_USAGE_TS = "last_usage_ts"

    private val photoLock = Any()
    private val inMemoryPhotoIds = mutableSetOf<String>()
    private var photoCacheLoaded = false

    // --- CONTACTS DIFF SYNC ---

    fun filterChangedContacts(context: Context, contacts: List<ContactItem>): List<ContactItem> {
        if (contacts.isEmpty()) return emptyList()
        val prefs = context.applicationContext.getSharedPreferences(CONTACTS_PREFS, Context.MODE_PRIVATE)
        return contacts.filter { c ->
            val key = "c_${c.contactId}"
            val fingerprint = "${c.displayName}|${c.phoneNumber}"
            prefs.getString(key, null) != fingerprint
        }
    }

    fun markContactsSynced(context: Context, contacts: List<ContactItem>) {
        if (contacts.isEmpty()) return
        val prefs = context.applicationContext.getSharedPreferences(CONTACTS_PREFS, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        for (c in contacts) {
            editor.putString("c_${c.contactId}", "${c.displayName}|${c.phoneNumber}")
        }
        editor.apply()
    }

    // --- PERSISTENT PHOTO DEDUP ---

    fun tryClaimPhotoForUpload(context: Context, photoId: String): Boolean {
        if (photoId.isBlank()) return false
        synchronized(photoLock) {
            ensurePhotoCacheLoaded(context)
            return inMemoryPhotoIds.add(photoId)
        }
    }

    fun releasePhotoClaim(context: Context, photoId: String) {
        if (photoId.isBlank()) return
        synchronized(photoLock) {
            ensurePhotoCacheLoaded(context)
            inMemoryPhotoIds.remove(photoId)
        }
    }

    fun markPhotoUploaded(context: Context, photoId: String) {
        if (photoId.isBlank()) return
        synchronized(photoLock) {
            ensurePhotoCacheLoaded(context)
            inMemoryPhotoIds.add(photoId)
            val trimmed = if (inMemoryPhotoIds.size > MAX_CACHED_PHOTO_IDS) {
                val keep = inMemoryPhotoIds.toList().takeLast(MAX_CACHED_PHOTO_IDS)
                inMemoryPhotoIds.clear()
                inMemoryPhotoIds.addAll(keep)
                keep.toSet()
            } else {
                inMemoryPhotoIds.toSet()
            }
            context.applicationContext
                .getSharedPreferences(PHOTOS_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putStringSet(KEY_UPLOADED_PHOTO_IDS, trimmed)
                .apply()
        }
    }

    private fun ensurePhotoCacheLoaded(context: Context) {
        if (photoCacheLoaded) return
        val prefs = context.applicationContext.getSharedPreferences(PHOTOS_PREFS, Context.MODE_PRIVATE)
        val saved = prefs.getStringSet(KEY_UPLOADED_PHOTO_IDS, emptySet()).orEmpty()
        inMemoryPhotoIds.addAll(saved)
        photoCacheLoaded = true
    }

    // --- DEVICE STATUS HEARTBEAT DEDUP ---

    fun shouldSyncDeviceStatus(
        context: Context,
        batteryPct: Int,
        isOwner: Boolean,
        hasUsage: Boolean,
        hasNotif: Boolean,
        hasLocation: Boolean,
        minIntervalMs: Long = 600_000L // 10 minutes
    ): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(STATUS_PREFS, Context.MODE_PRIVATE)
        val lastTs = prefs.getLong(KEY_LAST_STATUS_TS, 0L)
        val lastBattery = prefs.getInt(KEY_LAST_STATUS_BATTERY, -1)
        val lastFlags = prefs.getString(KEY_LAST_STATUS_FLAGS, null)
        val currentFlags = "$isOwner|$hasUsage|$hasNotif|$hasLocation"

        val now = System.currentTimeMillis()
        val batteryChanged = lastBattery < 0 || abs(batteryPct - lastBattery) >= 5
        val flagsChanged = lastFlags != currentFlags
        val intervalElapsed = (now - lastTs) >= minIntervalMs

        return batteryChanged || flagsChanged || intervalElapsed
    }

    fun recordDeviceStatusSynced(
        context: Context,
        batteryPct: Int,
        isOwner: Boolean,
        hasUsage: Boolean,
        hasNotif: Boolean,
        hasLocation: Boolean
    ) {
        val currentFlags = "$isOwner|$hasUsage|$hasNotif|$hasLocation"
        context.applicationContext
            .getSharedPreferences(STATUS_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_STATUS_TS, System.currentTimeMillis())
            .putInt(KEY_LAST_STATUS_BATTERY, batteryPct)
            .putString(KEY_LAST_STATUS_FLAGS, currentFlags)
            .apply()
    }

    // --- USAGE REPORT DEDUP ---

    fun shouldSyncUsageReport(
        context: Context,
        dateKey: String,
        totalUsageMinutes: Int,
        maxQuietMs: Long = 3_600_000L // At least once per hour if unchanged
    ): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(STATUS_PREFS, Context.MODE_PRIVATE)
        val lastDate = prefs.getString(KEY_LAST_USAGE_DATE, null)
        val lastMins = prefs.getInt(KEY_LAST_USAGE_TOTAL_MINS, -1)
        val lastTs = prefs.getLong(KEY_LAST_USAGE_TS, 0L)

        if (lastDate != dateKey || lastMins != totalUsageMinutes) return true
        return (System.currentTimeMillis() - lastTs) >= maxQuietMs
    }

    fun recordUsageReportSynced(context: Context, dateKey: String, totalUsageMinutes: Int) {
        context.applicationContext
            .getSharedPreferences(STATUS_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_USAGE_DATE, dateKey)
            .putInt(KEY_LAST_USAGE_TOTAL_MINS, totalUsageMinutes)
            .putLong(KEY_LAST_USAGE_TS, System.currentTimeMillis())
            .apply()
    }
}
