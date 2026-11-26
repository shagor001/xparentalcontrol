package com.example.x_parentalcontrol.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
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
        private val LAST_SELECTED_CHILD_DEVICE_ID_KEY = stringPreferencesKey("last_selected_child_device_id")

        // Unread badge last checked timestamps
        private val LAST_CHECKED_SMS_KEY = longPreferencesKey("last_checked_sms_time")
        private val LAST_CHECKED_SOCIAL_KEY = longPreferencesKey("last_checked_social_time")
        private val LAST_CHECKED_CALL_KEY = longPreferencesKey("last_checked_call_time")
        private val LAST_CHECKED_PHOTO_KEY = longPreferencesKey("last_checked_photo_time")
        private val LAST_CHECKED_WEB_KEY = longPreferencesKey("last_checked_web_time")
        private val LAST_CHECKED_CONTACT_KEY = longPreferencesKey("last_checked_contact_time")
        private val LAST_CHECKED_APP_TIMES_KEY = stringPreferencesKey("last_checked_app_times")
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

    val lastSelectedChildDeviceIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[LAST_SELECTED_CHILD_DEVICE_ID_KEY] ?: ""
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

    suspend fun clear() {
        context.dataStore.edit { prefs ->
            prefs.clear()
        }
    }
}
