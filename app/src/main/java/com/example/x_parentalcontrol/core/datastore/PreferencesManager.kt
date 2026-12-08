package com.example.x_parentalcontrol.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "family_guard_prefs")

class PreferencesManager(private val context: Context) {

    companion object {
        private val DEVICE_ID_KEY = stringPreferencesKey("child_device_id")
        private val DEVICE_NAME_KEY = stringPreferencesKey("child_device_name")
        private val FAMILY_ID_KEY = stringPreferencesKey("family_id")
        private val ROLE_KEY = stringPreferencesKey("user_role") // PARENT, CHILD
        private val BLOCKED_PACKAGES_KEY = stringSetPreferencesKey("blocked_packages")
        private val LAST_SUSPENDED_PACKAGES_KEY = stringSetPreferencesKey("last_suspended_packages")
        private val LAST_SELECTED_CHILD_DEVICE_ID_KEY = stringPreferencesKey("last_selected_child_device_id")

        // Unread badge last checked timestamps
        private val LAST_CHECKED_SMS_KEY = longPreferencesKey("last_checked_sms_time")
        private val LAST_CHECKED_SOCIAL_KEY = longPreferencesKey("last_checked_social_time")
        private val LAST_CHECKED_CALL_KEY = longPreferencesKey("last_checked_call_time")
        private val LAST_CHECKED_PHOTO_KEY = longPreferencesKey("last_checked_photo_time")
        private val LAST_CHECKED_WEB_KEY = longPreferencesKey("last_checked_web_time")
        private val LAST_CHECKED_CONTACT_KEY = longPreferencesKey("last_checked_contact_time")
        private val LAST_CHECKED_APP_TIMES_KEY = stringPreferencesKey("last_checked_app_times")

        // Periodic log pruning configuration
        private val PRUNE_INTERVAL_MINUTES_KEY = intPreferencesKey("prune_interval_minutes")
        private val LAST_PRUNE_TIMESTAMP_KEY = longPreferencesKey("last_prune_timestamp")

        // Cached policy values for instant offline / non-Device-Owner enforcement
        private val DAILY_LIMIT_MINUTES_KEY = intPreferencesKey("cached_daily_limit_minutes")
        private val PER_APP_LIMITS_KEY = stringPreferencesKey("cached_per_app_limits")
        private val BEDTIME_SPEC_KEY = stringPreferencesKey("cached_bedtime_spec")
        private val SCHOOL_SPEC_KEY = stringPreferencesKey("cached_school_spec")
        private val LAST_TIME_REQUEST_AT_KEY = longPreferencesKey("last_time_request_at")

        // Persisted app language code (preserved across logout)
        private val APP_LANGUAGE_KEY = stringPreferencesKey("app_language_code")

        // Persisted theme mode: LIGHT (default), DARK, SYSTEM (preserved across logout)
        private val THEME_MODE_KEY = stringPreferencesKey("app_theme_mode")
    }

    val deviceIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[DEVICE_ID_KEY] ?: ""
    }

    val deviceNameFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[DEVICE_NAME_KEY] ?: ""
    }

    val familyIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[FAMILY_ID_KEY] ?: ""
    }

    val roleFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[ROLE_KEY] ?: ""
    }

    val blockedPackagesFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[BLOCKED_PACKAGES_KEY] ?: emptySet()
    }

    val lastSuspendedPackagesFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[LAST_SUSPENDED_PACKAGES_KEY] ?: emptySet()
    }

    val lastCheckedSmsTimeFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[LAST_CHECKED_SMS_KEY] ?: 0L
    }

    val lastCheckedSocialTimeFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[LAST_CHECKED_SOCIAL_KEY] ?: 0L
    }

    val lastCheckedCallTimeFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[LAST_CHECKED_CALL_KEY] ?: 0L
    }

    val lastCheckedPhotoTimeFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[LAST_CHECKED_PHOTO_KEY] ?: 0L
    }

    val lastCheckedWebTimeFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[LAST_CHECKED_WEB_KEY] ?: 0L
    }

    val lastCheckedContactTimeFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[LAST_CHECKED_CONTACT_KEY] ?: 0L
    }

    val lastCheckedAppTimesFlow: Flow<Map<String, Long>> = context.dataStore.data.map { prefs ->
        val raw = prefs[LAST_CHECKED_APP_TIMES_KEY] ?: ""
        if (raw.isBlank()) emptyMap() else {
            raw.split(";").mapNotNull {
                val parts = it.split("=")
                if (parts.size == 2) parts[0] to (parts[1].toLongOrNull() ?: 0L) else null
            }.toMap()
        }
    }

    val appLanguageFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[APP_LANGUAGE_KEY] ?: ""
    }

    suspend fun setAppLanguage(languageCode: String) {
        context.dataStore.edit { prefs ->
            prefs[APP_LANGUAGE_KEY] = languageCode
        }
    }

    val themeModeFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[THEME_MODE_KEY] ?: "DARK"
    }

    suspend fun setThemeMode(mode: String) {
        val normalized = when (mode.uppercase()) {
            "DARK" -> "DARK"
            "SYSTEM" -> "SYSTEM"
            else -> "LIGHT"
        }
        context.dataStore.edit { prefs ->
            prefs[THEME_MODE_KEY] = normalized
        }
    }

    val lastSelectedChildDeviceIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[LAST_SELECTED_CHILD_DEVICE_ID_KEY] ?: ""
    }

    val pruneIntervalMinutesFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[PRUNE_INTERVAL_MINUTES_KEY] ?: 240
    }

    val lastPruneTimestampFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[LAST_PRUNE_TIMESTAMP_KEY] ?: 0L
    }

    val dailyLimitMinutesFlow: Flow<Int> = context.dataStore.data.map { prefs ->
        prefs[DAILY_LIMIT_MINUTES_KEY] ?: 0
    }

    val perAppLimitsFlow: Flow<Map<String, Int>> = context.dataStore.data.map { prefs ->
        val raw = prefs[PER_APP_LIMITS_KEY] ?: ""
        if (raw.isBlank()) emptyMap() else {
            raw.split(";").mapNotNull {
                val parts = it.split("=")
                if (parts.size == 2) parts[0] to (parts[1].toIntOrNull() ?: 0) else null
            }.toMap()
        }
    }

    val bedtimeScheduleFlow: Flow<com.example.x_parentalcontrol.core.model.BedtimeSchedule> =
        context.dataStore.data.map { prefs ->
            decodeBedtime(prefs[BEDTIME_SPEC_KEY] ?: "")
        }

    val schoolTimeScheduleFlow: Flow<com.example.x_parentalcontrol.core.model.SchoolTimeSchedule> =
        context.dataStore.data.map { prefs ->
            decodeSchool(prefs[SCHOOL_SPEC_KEY] ?: "")
        }

    val lastTimeRequestAtFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[LAST_TIME_REQUEST_AT_KEY] ?: 0L
    }

    private fun decodeBedtime(raw: String): com.example.x_parentalcontrol.core.model.BedtimeSchedule {
        val parts = raw.split("|")
        if (parts.size < 6) return com.example.x_parentalcontrol.core.model.BedtimeSchedule()
        return com.example.x_parentalcontrol.core.model.BedtimeSchedule(
            enabled = parts[0] == "1",
            startHour = parts[1].toIntOrNull() ?: 21,
            startMinute = parts[2].toIntOrNull() ?: 0,
            endHour = parts[3].toIntOrNull() ?: 7,
            endMinute = parts[4].toIntOrNull() ?: 0,
            activeDays = parts[5].split(",").mapNotNull { it.toIntOrNull() }.ifEmpty { listOf(1, 2, 3, 4, 5, 6, 7) }
        )
    }

    private fun decodeSchool(raw: String): com.example.x_parentalcontrol.core.model.SchoolTimeSchedule {
        val parts = raw.split("|")
        if (parts.size < 6) return com.example.x_parentalcontrol.core.model.SchoolTimeSchedule()
        return com.example.x_parentalcontrol.core.model.SchoolTimeSchedule(
            enabled = parts[0] == "1",
            startHour = parts[1].toIntOrNull() ?: 8,
            startMinute = parts[2].toIntOrNull() ?: 30,
            endHour = parts[3].toIntOrNull() ?: 15,
            endMinute = parts[4].toIntOrNull() ?: 30,
            activeDays = parts[5].split(",").mapNotNull { it.toIntOrNull() }.ifEmpty { listOf(1, 2, 3, 4, 5) }
        )
    }

    suspend fun setLastSelectedChildDeviceId(deviceId: String) {
        context.dataStore.edit { prefs ->
            prefs[LAST_SELECTED_CHILD_DEVICE_ID_KEY] = deviceId
        }
    }

    suspend fun setChildDeviceInfo(deviceId: String, deviceName: String, familyId: String) {
        context.dataStore.edit { prefs ->
            prefs[DEVICE_ID_KEY] = deviceId
            prefs[DEVICE_NAME_KEY] = deviceName
            prefs[FAMILY_ID_KEY] = familyId
            prefs[ROLE_KEY] = "CHILD"
        }
    }

    suspend fun setFamilyId(familyId: String) {
        context.dataStore.edit { prefs ->
            prefs[FAMILY_ID_KEY] = familyId
            prefs[ROLE_KEY] = "PARENT"
        }
    }

    suspend fun setRole(role: String) {
        context.dataStore.edit { prefs ->
            prefs[ROLE_KEY] = role
        }
    }

    suspend fun updateBlockedPackages(packages: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[BLOCKED_PACKAGES_KEY] = packages
        }
    }

    suspend fun setLastCheckedSmsTime(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[LAST_CHECKED_SMS_KEY] = timestamp
        }
    }

    suspend fun setLastCheckedSocialTime(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[LAST_CHECKED_SOCIAL_KEY] = timestamp
        }
    }

    suspend fun setLastCheckedCallTime(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[LAST_CHECKED_CALL_KEY] = timestamp
        }
    }

    suspend fun setLastCheckedPhotoTime(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[LAST_CHECKED_PHOTO_KEY] = timestamp
        }
    }

    suspend fun setLastCheckedWebTime(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[LAST_CHECKED_WEB_KEY] = timestamp
        }
    }

    suspend fun setLastCheckedContactTime(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[LAST_CHECKED_CONTACT_KEY] = timestamp
        }
    }

    suspend fun setLastCheckedAppTime(appName: String, timestamp: Long) {
        context.dataStore.edit { prefs ->
            val currentMap = (prefs[LAST_CHECKED_APP_TIMES_KEY] ?: "").split(";").mapNotNull {
                val parts = it.split("=")
                if (parts.size == 2) parts[0] to (parts[1].toLongOrNull() ?: 0L) else null
            }.toMap().toMutableMap()
            currentMap[appName.lowercase()] = timestamp
            prefs[LAST_CHECKED_APP_TIMES_KEY] = currentMap.entries.joinToString(";") { entry -> "${entry.key}=${entry.value}" }
        }
    }

    suspend fun setPruneIntervalMinutes(minutes: Int) {
        context.dataStore.edit { prefs ->
            prefs[PRUNE_INTERVAL_MINUTES_KEY] = minutes
        }
    }

    suspend fun setLastPruneTimestamp(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[LAST_PRUNE_TIMESTAMP_KEY] = timestamp
        }
    }

    suspend fun setLastSuspendedPackages(packages: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[LAST_SUSPENDED_PACKAGES_KEY] = packages
        }
    }

    suspend fun updateCachedPolicy(policy: com.example.x_parentalcontrol.core.model.DevicePolicy) {
        context.dataStore.edit { prefs ->
            prefs[BLOCKED_PACKAGES_KEY] = policy.blockedPackages.toSet()
            prefs[DAILY_LIMIT_MINUTES_KEY] = policy.dailyLimitMinutes
            prefs[PER_APP_LIMITS_KEY] = policy.perAppLimitsMinutes.entries
                .joinToString(";") { "${it.key}=${it.value}" }
            val b = policy.bedtimeSchedule
            prefs[BEDTIME_SPEC_KEY] = "${if (b.enabled) "1" else "0"}|${b.startHour}|${b.startMinute}|${b.endHour}|${b.endMinute}|${b.activeDays.joinToString(",")}"
            val s = policy.schoolTimeSchedule
            prefs[SCHOOL_SPEC_KEY] = "${if (s.enabled) "1" else "0"}|${s.startHour}|${s.startMinute}|${s.endHour}|${s.endMinute}|${s.activeDays.joinToString(",")}"
        }
    }

    suspend fun setLastTimeRequestAt(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[LAST_TIME_REQUEST_AT_KEY] = timestamp
        }
    }

    suspend fun clearChildPairing() {
        context.dataStore.edit { prefs ->
            prefs.remove(DEVICE_ID_KEY)
            prefs.remove(DEVICE_NAME_KEY)
            prefs.remove(FAMILY_ID_KEY)
            prefs.remove(ROLE_KEY)
            prefs.remove(BLOCKED_PACKAGES_KEY)
            prefs.remove(LAST_SUSPENDED_PACKAGES_KEY)
            prefs.remove(DAILY_LIMIT_MINUTES_KEY)
            prefs.remove(PER_APP_LIMITS_KEY)
            prefs.remove(BEDTIME_SPEC_KEY)
            prefs.remove(SCHOOL_SPEC_KEY)
        }
    }

    suspend fun clear() {
        context.dataStore.edit { prefs ->
            val preservedLanguage = prefs[APP_LANGUAGE_KEY]
            val preservedThemeMode = prefs[THEME_MODE_KEY]
            prefs.clear()
            if (!preservedLanguage.isNullOrBlank()) {
                prefs[APP_LANGUAGE_KEY] = preservedLanguage
            }
            if (!preservedThemeMode.isNullOrBlank()) {
                prefs[THEME_MODE_KEY] = preservedThemeMode
            }
        }
    }
}
