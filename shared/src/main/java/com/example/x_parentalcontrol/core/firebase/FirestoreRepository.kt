package com.example.x_parentalcontrol.core.firebase

import android.util.Log
import com.example.x_parentalcontrol.core.model.AppInventoryItem
import com.example.x_parentalcontrol.core.model.AppReleaseConfig
import com.example.x_parentalcontrol.core.model.CallLogItem
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.core.model.ContactItem
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.core.model.EnforcementEvent
import com.example.x_parentalcontrol.core.model.EnrollmentInvitation
import com.example.x_parentalcontrol.core.model.Family
import com.example.x_parentalcontrol.core.model.FamilySubscriptionOverrides
import com.example.x_parentalcontrol.core.model.InstantMessagingAllowlist
import com.example.x_parentalcontrol.core.model.NotificationLogItem
import com.example.x_parentalcontrol.core.model.PairingRequest
import com.example.x_parentalcontrol.core.model.ParentProfile
import com.example.x_parentalcontrol.core.model.PhotoLogItem
import com.example.x_parentalcontrol.core.model.RemoteCommand
import com.example.x_parentalcontrol.core.model.SubscriptionPlanConfig
import com.example.x_parentalcontrol.core.model.UsageReport
import com.example.x_parentalcontrol.core.model.WebsiteLogItem
import com.example.x_parentalcontrol.core.subscription.EffectiveSubscriptionPolicy
import com.example.x_parentalcontrol.core.subscription.ExistingPhotoRecord
import com.example.x_parentalcontrol.core.subscription.NoOpPhotoStorageCleaner
import com.example.x_parentalcontrol.core.subscription.PhotoStorageCleaner
import com.example.x_parentalcontrol.core.subscription.PruneTimestampItem
import com.example.x_parentalcontrol.core.subscription.RemoteActionGateResult
import com.example.x_parentalcontrol.core.subscription.RollingPhotoGalleryCoordinator
import com.example.x_parentalcontrol.core.subscription.RollingPhotoStore
import com.example.x_parentalcontrol.core.subscription.SubscriptionConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.time.ZoneId
import java.util.UUID

data class DashboardSummaryCounts(
    val callLogsCount: Int = 0,
    val unreadCallCount: Int = 0,
    val photoLogsCount: Int = 0,
    val unreadPhotoCount: Int = 0,
    val websiteLogsCount: Int = 0,
    val unreadWebsiteCount: Int = 0,
    val contactsCount: Int = 0,
    val unreadContactsCount: Int = 0,
    val commandsCount: Int = 0,
    val isLoaded: Boolean = false
)

data class AdminFamilyUsageSummary(
    val familyId: String = "",
    val deviceCount: Int = 0,
    val totalPhotos: Int = 0,
    val totalStorageBytes: Long = 0L,
    val totalCallLogs: Int = 0,
    val totalNotifications: Int = 0,
    val totalWebsiteLogs: Int = 0,
    val totalCommands: Int = 0
)

class SubscriptionLimitException(
    message: String,
    val upgradeRecommended: Boolean = true
) : IllegalStateException(message)

class FirestoreRepository(
    private val storageCleaner: PhotoStorageCleaner = NoOpPhotoStorageCleaner
) {

    companion object {
        private const val TAG = "FirestoreRepo"

        const val DEFAULT_NOTIFICATION_LIMIT = 50L
        const val DEFAULT_CALL_LOG_LIMIT = 10L
        const val DEFAULT_PHOTO_LOG_LIMIT = 5L
        const val DEFAULT_CONTACTS_LIMIT = 200L
        const val DEFAULT_WEBSITE_LOG_LIMIT = 10L
        const val DEFAULT_COMMAND_LIMIT = 30L
        const val MAX_RETENTION_QUERY_LIMIT = 500L
        const val APP_CONFIG_COLLECTION = "appConfig"
        const val LATEST_RELEASE_DOC_ID = "latestRelease"
    }

    private val db: FirebaseFirestore?
        get() = try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            Log.w(TAG, "FirebaseFirestore unavailable: ${e.message}")
            null
        }

    val isConfigured: Boolean
        get() = db != null

    private val rollingPhotoCoordinator: RollingPhotoGalleryCoordinator by lazy {
        RollingPhotoGalleryCoordinator(
            store = FirestoreRollingPhotoStore(),
            storageCleaner = storageCleaner
        )
    }

    // --- CENTRALIZED SUBSCRIPTION PLANS ---

    fun getSubscriptionPlansFlow(): Flow<Map<String, SubscriptionPlanConfig>> = callbackFlow {
        val database = db
        if (database == null) {
            trySend(SubscriptionConfig.DEFAULT_PLANS)
            close()
            return@callbackFlow
        }

        val listener = database.collection("subscriptionPlans")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "getSubscriptionPlansFlow error: ${error.message}")
                    trySend(SubscriptionConfig.DEFAULT_PLANS)
                    return@addSnapshotListener
                }
                val merged = SubscriptionConfig.DEFAULT_PLANS.toMutableMap()
                snapshot?.documents?.forEach { doc ->
                    val parsed = doc.toObject(SubscriptionPlanConfig::class.java)
                    if (parsed != null) {
                        val normalizedId = SubscriptionConfig.normalizePlanId(parsed.planId.ifBlank { doc.id })
                        merged[normalizedId] = parsed.copy(planId = normalizedId)
                    }
                }
                trySend(merged)
            }

        awaitClose { listener.remove() }
    }

    suspend fun getSubscriptionPlansOnce(): Map<String, SubscriptionPlanConfig> {
        val database = db ?: return SubscriptionConfig.DEFAULT_PLANS
        return try {
            val snap = database.collection("subscriptionPlans").get().await()
            val merged = SubscriptionConfig.DEFAULT_PLANS.toMutableMap()
            snap.documents.forEach { doc ->
                val parsed = doc.toObject(SubscriptionPlanConfig::class.java)
                if (parsed != null) {
                    val normalizedId = SubscriptionConfig.normalizePlanId(parsed.planId.ifBlank { doc.id })
                    merged[normalizedId] = parsed.copy(planId = normalizedId)
                }
            }
            merged
        } catch (e: Exception) {
            Log.w(TAG, "getSubscriptionPlansOnce fallback to defaults: ${e.message}")
            SubscriptionConfig.DEFAULT_PLANS
        }
    }

    suspend fun seedDefaultSubscriptionPlans(): Result<Unit> {
        val database = db ?: return Result.success(Unit)
        return try {
            val now = System.currentTimeMillis()
            val batch = database.batch()
            SubscriptionConfig.DEFAULT_PLANS.forEach { (planId, plan) ->
                val docRef = database.collection("subscriptionPlans").document(planId)
                batch.set(docRef, plan.copy(updatedAt = now))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "seedDefaultSubscriptionPlans failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun saveSubscriptionPlan(plan: SubscriptionPlanConfig): Result<Unit> {
        val database = db ?: return Result.success(Unit)
        return try {
            val normalizedId = SubscriptionConfig.normalizePlanId(plan.planId)
            val safeIntervals = plan.allowedSyncIntervalsMinutes.filter { it > 0 }.distinct().sorted()
                .ifEmpty { SubscriptionConfig.getDefaultPlan(normalizedId).allowedSyncIntervalsMinutes }
            val safeDefaultInterval = if (plan.defaultSyncIntervalMinutes in safeIntervals) {
                plan.defaultSyncIntervalMinutes
            } else {
                safeIntervals.first()
            }
            val cleaned = plan.copy(
                planId = normalizedId,
                maxChildDevices = plan.maxChildDevices.coerceAtLeast(1),
                maxPhotosPerDevice = plan.maxPhotosPerDevice.coerceAtLeast(1),
                dailyRemoteActionQuota = plan.dailyRemoteActionQuota.coerceAtLeast(0),
                allowedSyncIntervalsMinutes = safeIntervals,
                defaultSyncIntervalMinutes = safeDefaultInterval,
                historyRetentionDays = plan.historyRetentionDays.coerceAtLeast(0),
                mediaUploadQuotaMbPerDevice = plan.mediaUploadQuotaMbPerDevice.coerceAtLeast(1),
                maxAmbientAudioSeconds = if (plan.ambientAudioEnabled) plan.maxAmbientAudioSeconds.coerceAtLeast(1) else 0,
                updatedAt = System.currentTimeMillis()
            )
            database.collection("subscriptionPlans").document(normalizedId)
                .set(cleaned).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "saveSubscriptionPlan failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun getFamilyOnce(familyId: String): Family? {
        val database = db ?: return Family(familyId = familyId.ifBlank { "DEMO_FAMILY" })
        if (familyId.isBlank()) return null
        return try {
            database.collection("families").document(familyId).get().await()
                .toObject(Family::class.java)
        } catch (e: Exception) {
            Log.w(TAG, "getFamilyOnce failed: ${e.message}")
            null
        }
    }

    suspend fun getEffectivePolicyOnce(familyId: String): EffectiveSubscriptionPolicy {
        val family = getFamilyOnce(familyId)
        val plans = getSubscriptionPlansOnce()
        return SubscriptionConfig.resolveEffectivePolicy(family, plans)
    }

    // --- IN-APP OTA UPDATE CONFIG ---

    fun getAppReleaseConfigFlow(): Flow<AppReleaseConfig?> = callbackFlow {
        val database = db
        if (database == null) {
            trySend(null)
            close()
            return@callbackFlow
        }

        val listener = database.collection(APP_CONFIG_COLLECTION)
            .document(LATEST_RELEASE_DOC_ID)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "getAppReleaseConfigFlow error: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    trySend(snapshot.toObject(AppReleaseConfig::class.java))
                } else {
                    trySend(null)
                }
            }

        awaitClose { listener.remove() }
    }

    suspend fun getAppReleaseConfigOnce(): AppReleaseConfig? {
        val database = db ?: return null
        return try {
            database.collection(APP_CONFIG_COLLECTION)
                .document(LATEST_RELEASE_DOC_ID)
                .get().await()
                .toObject(AppReleaseConfig::class.java)
        } catch (e: Exception) {
            Log.w(TAG, "getAppReleaseConfigOnce failed: ${e.message}")
            null
        }
    }

    suspend fun saveAppReleaseConfig(config: AppReleaseConfig): Result<Unit> {
        val database = db ?: return Result.success(Unit)
        return try {
            val safeLatestCode = config.latestVersionCode.coerceAtLeast(1L)
            val safeMinCode = config.minSupportedVersionCode.coerceIn(1L, safeLatestCode)
            val cleaned = config.copy(
                configId = LATEST_RELEASE_DOC_ID,
                latestVersionCode = safeLatestCode,
                latestVersionName = config.latestVersionName.trim().ifBlank { safeLatestCode.toString() },
                apkUrl = config.apkUrl.trim(),
                releaseNotes = config.releaseNotes.trim().take(4000),
                minSupportedVersionCode = safeMinCode,
                updatedAt = System.currentTimeMillis()
            )
            database.collection(APP_CONFIG_COLLECTION)
                .document(LATEST_RELEASE_DOC_ID)
                .set(cleaned).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "saveAppReleaseConfig failed: ${e.message}")
            Result.failure(e)
        }
    }

    // --- FAMILY & PARENT PROFILE ---

    suspend fun createFamily(ownerParentId: String, familyName: String, parentEmail: String): Result<Family> {
        val database = db
        val familyId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val localTz = try {
            ZoneId.systemDefault().id.ifBlank { "Asia/Dhaka" }
        } catch (_: Exception) {
            "Asia/Dhaka"
        }
        val family = Family(
            familyId = familyId,
            name = familyName,
            ownerParentId = ownerParentId,
            ownerParentEmail = parentEmail,
            accountStatus = "APPROVED",
            subscriptionTier = SubscriptionConfig.PLAN_FREE,
            subscriptionStatus = "ACTIVE",
            subscriptionStartAt = now,
            subscriptionExpiresAt = 0L,
            maxChildDevices = SubscriptionConfig.DEFAULT_FREE_PLAN.maxChildDevices,
            timezoneId = localTz,
            dailyActionDateKey = "",
            dailyActionCount = 0,
            createdAt = now,
            deviceCount = 0
        )
        if (database != null) {
            try {
                database.collection("families").document(familyId).set(family).await()
                val parentProfile = ParentProfile(
                    parentId = ownerParentId,
                    email = parentEmail,
                    displayName = familyName,
                    familyId = familyId
                )
                database.collection("families").document(familyId)
                    .collection("parents").document(ownerParentId)
                    .set(parentProfile).await()
            } catch (e: Exception) {
                Log.e(TAG, "createFamily failed: ${e.message}")
                return Result.failure(e)
            }
        }
        return Result.success(family)
    }

    suspend fun getParentFamilyId(parentId: String): String? {
        val database = db ?: return "DEMO_FAMILY"
        if (parentId.isBlank()) return null
        return try {
            val familyQuery = database.collection("families")
                .whereEqualTo("ownerParentId", parentId)
                .limit(1)
                .get()
                .await()
            val existingFamily = familyQuery.documents.firstOrNull()
            if (existingFamily != null) {
                return existingFamily.id
            }
            val currentUser = try { FirebaseAuth.getInstance().currentUser } catch (_: Exception) { null }
            if (currentUser != null && currentUser.uid == parentId && !currentUser.isAnonymous) {
                val created = createFamily(
                    ownerParentId = parentId,
                    familyName = "My Family",
                    parentEmail = currentUser.email ?: ""
                )
                created.getOrNull()?.familyId
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "getParentFamilyId error: ${e.message}")
            null
        }
    }

    fun getFamilyFlow(familyId: String): Flow<Family?> = callbackFlow {
        val database = db
        if (database == null) {
            val cleanFamilyId = familyId.ifBlank { "DEMO_FAMILY" }
            trySend(Family(familyId = cleanFamilyId, accountStatus = "APPROVED", subscriptionTier = SubscriptionConfig.PLAN_FREE))
            close()
            return@callbackFlow
        }
        if (familyId.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }

        val docRef = database.collection("families").document(familyId)

        val listener = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "getFamilyFlow error: ${error.message}")
                return@addSnapshotListener
            }

            if (snapshot != null && snapshot.exists()) {
                trySend(snapshot.toObject(Family::class.java))
            } else {
                trySend(null)
            }
        }

        awaitClose { listener.remove() }
    }

    fun getAllFamiliesFlow(): Flow<List<Family>> = callbackFlow {
        val database = db
        if (database == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = database.collection("families")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "getAllFamiliesFlow error: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { it.toObject(Family::class.java) } ?: emptyList()
                trySend(list)
            }

        awaitClose { listener.remove() }
    }

    suspend fun updateFamilyAccountStatus(familyId: String, status: String, tier: String): Result<Unit> {
        val database = db ?: return Result.success(Unit)
        return try {
            val normalizedTier = SubscriptionConfig.normalizePlanId(tier)
            val plans = getSubscriptionPlansOnce()
            val planTemplate = plans[normalizedTier] ?: SubscriptionConfig.getDefaultPlan(normalizedTier)
            val family = getFamilyOnce(familyId)
            val now = System.currentTimeMillis()
            val expiresAt = when {
                normalizedTier == SubscriptionConfig.PLAN_FREE -> 0L
                family != null && family.subscriptionExpiresAt > now -> family.subscriptionExpiresAt
                else -> now + (30L * 24L * 60L * 60L * 1000L)
            }
            val subStatus = when {
                status.equals("SUSPENDED", ignoreCase = true) -> "SUSPENDED"
                status.equals("PENDING_APPROVAL", ignoreCase = true) -> "PENDING_APPROVAL"
                else -> "ACTIVE"
            }
            database.collection("families").document(familyId)
                .update(
                    mapOf(
                        "accountStatus" to status,
                        "subscriptionTier" to normalizedTier,
                        "subscriptionStatus" to subStatus,
                        "subscriptionStartAt" to (family?.subscriptionStartAt?.takeIf { it > 0L } ?: now),
                        "subscriptionExpiresAt" to expiresAt,
                        "maxChildDevices" to planTemplate.maxChildDevices
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error updating family status: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun updateFamilySubscription(
        familyId: String,
        accountStatus: String,
        subscriptionTier: String,
        subscriptionStatus: String,
        subscriptionStartAt: Long,
        subscriptionExpiresAt: Long,
        maxChildDevices: Int,
        timezoneId: String = "Asia/Dhaka",
        customOverrides: FamilySubscriptionOverrides? = null,
        resetDailyActionCount: Boolean = false
    ): Result<Unit> {
        val database = db ?: return Result.success(Unit)
        return try {
            val normalizedTier = SubscriptionConfig.normalizePlanId(subscriptionTier)
            val updates = mutableMapOf<String, Any?>(
                "accountStatus" to accountStatus,
                "subscriptionTier" to normalizedTier,
                "subscriptionStatus" to subscriptionStatus,
                "subscriptionStartAt" to subscriptionStartAt.coerceAtLeast(0L),
                "subscriptionExpiresAt" to subscriptionExpiresAt.coerceAtLeast(0L),
                "maxChildDevices" to maxChildDevices.coerceAtLeast(1),
                "timezoneId" to timezoneId.ifBlank { "Asia/Dhaka" },
                "customOverrides" to customOverrides
            )
            if (resetDailyActionCount) {
                updates["dailyActionCount"] = 0
            }
            database.collection("families").document(familyId)
                .update(updates).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "updateFamilySubscription failed: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun getAdminFamilyUsageSummary(familyId: String): AdminFamilyUsageSummary {
        val database = db
        if (database == null || familyId.isBlank()) return AdminFamilyUsageSummary(familyId = familyId)
        return try {
            val devicesSnap = database.collection("families").document(familyId)
                .collection("devices").get().await()
            val devices = devicesSnap.documents.mapNotNull { it.toObject(ChildDevice::class.java) }

            suspend fun safeCount(query: Query): Int = try {
                query.count().get(AggregateSource.SERVER).await().count.toInt()
            } catch (_: Exception) {
                0
            }

            coroutineScope {
                var totalPhotos = 0
                var totalStorage = 0L
                val deviceMetrics = devices.map { device ->
                    val deviceRef = database.collection("families").document(familyId)
                        .collection("devices").document(device.deviceId)
                    async {
                        val photoCount = safeCount(deviceRef.collection("photo_logs"))
                        val callCount = safeCount(deviceRef.collection("call_logs"))
                        val notifCount = safeCount(deviceRef.collection("notifications"))
                        val webCount = safeCount(deviceRef.collection("website_logs"))
                        val cmdCount = safeCount(deviceRef.collection("commands"))
                        val bytes = device.storageBytesUsed.coerceAtLeast(0L)
                        listOf(photoCount, callCount, notifCount, webCount, cmdCount, bytes)
                    }
                }.map { it.await() }

                var totalCalls = 0
                var totalNotifs = 0
                var totalWeb = 0
                var totalCmds = 0
                for (row in deviceMetrics) {
                    totalPhotos += row[0] as Int
                    totalCalls += row[1] as Int
                    totalNotifs += row[2] as Int
                    totalWeb += row[3] as Int
                    totalCmds += row[4] as Int
                    totalStorage += row[5] as Long
                }

                AdminFamilyUsageSummary(
                    familyId = familyId,
                    deviceCount = devices.size,
                    totalPhotos = totalPhotos,
                    totalStorageBytes = totalStorage,
                    totalCallLogs = totalCalls,
                    totalNotifications = totalNotifs,
                    totalWebsiteLogs = totalWeb,
                    totalCommands = totalCmds
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "getAdminFamilyUsageSummary failed for $familyId: ${e.message}")
            AdminFamilyUsageSummary(familyId = familyId)
        }
    }

    suspend fun deleteFamily(familyId: String): Result<Int> {
        val database = db ?: return Result.success(0)
        if (familyId.isBlank()) {
            return Result.failure(IllegalArgumentException("Family ID cannot be blank"))
        }
        return try {
            var deletedDocs = 0

            suspend fun deleteCollection(colRef: CollectionReference, cleanStorage: Boolean = false): Int {
                var removed = 0
                val snap = colRef.get().await()
                if (snap.isEmpty) return 0
                if (cleanStorage) {
                    for (doc in snap.documents) {
                        val path = doc.getString("storagePath") ?: ""
                        if (path.isNotBlank()) {
                            storageCleaner.deleteObject(path)
                        }
                    }
                }
                for (chunk in snap.documents.chunked(400)) {
                    val batch = database.batch()
                    for (doc in chunk) {
                        batch.delete(doc.reference)
                    }
                    batch.commit().await()
                    removed += chunk.size
                }
                return removed
            }

            suspend fun deleteQuery(query: Query): Int {
                var removed = 0
                val snap = query.get().await()
                if (snap.isEmpty) return 0
                for (chunk in snap.documents.chunked(400)) {
                    val batch = database.batch()
                    for (doc in chunk) {
                        batch.delete(doc.reference)
                    }
                    batch.commit().await()
                    removed += chunk.size
                }
                return removed
            }

            val familyRef = database.collection("families").document(familyId)
            val devicesSnap = familyRef.collection("devices").get().await()
            val deviceSubcollections = listOf(
                "appInventory",
                "call_logs",
                "call_audio",
                "contacts",
                "website_logs",
                "commands",
                "notifications",
                "usage",
                "enforcement"
            )
            for (deviceDoc in devicesSnap.documents) {
                deletedDocs += deleteCollection(deviceDoc.reference.collection("photo_logs"), cleanStorage = true)
                for (sub in deviceSubcollections) {
                    deletedDocs += deleteCollection(deviceDoc.reference.collection(sub))
                }
                deviceDoc.reference.delete().await()
                deletedDocs++
            }

            deletedDocs += deleteCollection(familyRef.collection("policies"))
            deletedDocs += deleteCollection(familyRef.collection("parents"))
            deletedDocs += deleteQuery(database.collection("enrollmentInvitations").whereEqualTo("familyId", familyId))
            deletedDocs += deleteQuery(database.collection("pairingRequests").whereEqualTo("familyId", familyId))

            familyRef.delete().await()
            deletedDocs++

            Log.i(TAG, "Deleted family $familyId ($deletedDocs documents removed)")
            Result.success(deletedDocs)
        } catch (e: Exception) {
            Log.e(TAG, "deleteFamily failed for $familyId: ${e.message}")
            Result.failure(e)
        }
    }

    // --- CHILD DEVICES ---

    fun getFamilyDevicesFlow(familyId: String): Flow<List<ChildDevice>> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = database.collection("families").document(familyId)
            .collection("devices")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Error fetching family devices: ${error.message}")
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { it.toObject(ChildDevice::class.java) } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun updateChildDeviceStatus(device: ChildDevice): Result<Unit> {
        val database = db
        if (database != null && device.familyId.isNotBlank() && device.deviceId.isNotBlank()) {
            try {
                val statusUpdates = mapOf(
                    "deviceId" to device.deviceId,
                    "familyId" to device.familyId,
                    "deviceName" to device.deviceName,
                    "model" to device.model,
                    "androidVersion" to device.androidVersion,
                    "online" to device.isOnline,
                    "enrolled" to device.isEnrolled,
                    "deviceOwner" to device.isDeviceOwner,
                    "hasUsageAccess" to device.hasUsageAccess,
                    "hasNotificationAccess" to device.hasNotificationAccess,
                    "hasLocationAccess" to device.hasLocationAccess,
                    "batteryLevel" to device.batteryLevel,
                    "lastSyncTimestamp" to device.lastSyncTimestamp
                )
                database.collection("families").document(device.familyId)
                    .collection("devices").document(device.deviceId)
                    .set(statusUpdates, SetOptions.merge()).await()
            } catch (e: Exception) {
                Log.w(TAG, "updateChildDeviceStatus write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    fun observeChildDeviceExistsFlow(familyId: String, deviceId: String): Flow<Boolean> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            trySend(true)
            close()
            return@callbackFlow
        }
        val listener = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        Log.w(TAG, "Child device document access revoked ($familyId/$deviceId)")
                        trySend(false)
                    } else {
                        Log.w(TAG, "observeChildDeviceExistsFlow error: ${error.message}")
                    }
                    return@addSnapshotListener
                }
                if (snapshot != null && !snapshot.exists() && !snapshot.metadata.isFromCache) {
                    trySend(false)
                } else if (snapshot != null && snapshot.exists()) {
                    trySend(true)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun unlinkDevice(familyId: String, deviceId: String): Result<Unit> {
        val database = db
        if (database != null && familyId.isNotBlank() && deviceId.isNotBlank()) {
            try {
                val familyRef = database.collection("families").document(familyId)
                val deviceRef = familyRef.collection("devices").document(deviceId)

                val allDevicesSnap = familyRef.collection("devices").get().await()
                val targetDoc = allDevicesSnap.documents.firstOrNull { it.id == deviceId }
                val targetChildAuthUid = targetDoc?.getString("childAuthUid").orEmpty()
                val authUidStillUsedByOtherDevice = targetChildAuthUid.isNotBlank() &&
                    allDevicesSnap.documents.any {
                        it.id != deviceId && it.getString("childAuthUid") == targetChildAuthUid
                    }

                database.runTransaction { tx ->
                    val familySnap = tx.get(familyRef)
                    val deviceSnap = tx.get(deviceRef)
                    if (deviceSnap.exists()) {
                        tx.delete(deviceRef)
                        if (familySnap.exists()) {
                            val currentCount = (familySnap.getLong("deviceCount") ?: 1L).toInt()
                            val updates = mutableMapOf<String, Any>(
                                "deviceCount" to (currentCount - 1).coerceAtLeast(0)
                            )
                            if (targetChildAuthUid.isNotBlank() && !authUidStillUsedByOtherDevice) {
                                @Suppress("UNCHECKED_CAST")
                                val currentUids = (familySnap.get("childAuthUids") as? List<*>)
                                    ?.mapNotNull { it as? String }
                                    ?: emptyList()
                                if (targetChildAuthUid in currentUids) {
                                    updates["childAuthUids"] = currentUids.filter { it != targetChildAuthUid }
                                }
                            }
                            tx.update(familyRef, updates)
                        }
                    }
                    null
                }.await()

                // Clean up device policy and subcollections to prevent orphaned Firestore/Storage data
                try {
                    familyRef.collection("policies").document(deviceId).delete().await()
                } catch (e: Exception) {
                    Log.w(TAG, "unlinkDevice policy cleanup warning: ${e.message}")
                }

                val subcollections = listOf(
                    "photo_logs",
                    "appInventory",
                    "call_logs",
                    "call_audio",
                    "contacts",
                    "website_logs",
                    "commands",
                    "notifications",
                    "usage",
                    "enforcement"
                )
                for (sub in subcollections) {
                    try {
                        val snap = deviceRef.collection(sub).get().await()
                        if (snap.isEmpty) continue
                        if (sub == "photo_logs") {
                            for (doc in snap.documents) {
                                val path = doc.getString("storagePath") ?: ""
                                if (path.isNotBlank()) {
                                    storageCleaner.deleteObject(path)
                                }
                            }
                        }
                        for (chunk in snap.documents.chunked(400)) {
                            val batch = database.batch()
                            for (doc in chunk) {
                                batch.delete(doc.reference)
                            }
                            batch.commit().await()
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "unlinkDevice cleanup warning for $sub: ${e.message}")
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "unlinkDevice failed: ${e.message}")
                return Result.failure(e)
            }
        }
        return Result.success(Unit)
    }

    // --- ENROLLMENT & PAIRING ---

    suspend fun createEnrollmentInvitation(familyId: String, parentId: String): Result<EnrollmentInvitation> {
        val database = db
        if (familyId.isBlank()) {
            return Result.failure(IllegalStateException("Family ID is missing. Please sign in as a parent first."))
        }
        if (database != null) {
            try {
                val family = getFamilyOnce(familyId)
                val plans = getSubscriptionPlansOnce()
                val policy = SubscriptionConfig.resolveEffectivePolicy(family, plans)
                val actualDeviceCount = database.collection("families").document(familyId)
                    .collection("devices").get().await().size()
                val effectiveCount = maxOf(family?.deviceCount ?: 0, actualDeviceCount)

                if (!policy.isActive) {
                    return Result.failure(
                        SubscriptionLimitException(
                            "Your family subscription is ${policy.subscriptionStatus}. Restore/renew your plan to pair child devices.",
                            upgradeRecommended = policy.isExpired
                        )
                    )
                }
                if (!SubscriptionConfig.canPairMoreDevices(family, effectiveCount, plans)) {
                    return Result.failure(
                        SubscriptionLimitException(
                            "Maximum child devices reached ($effectiveCount/${policy.maxChildDevices} on ${policy.planName} plan). Upgrade to VIP (৳199/month) for up to 3 child devices.",
                            upgradeRecommended = true
                        )
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "createEnrollmentInvitation validation failed: ${e.message}")
                return Result.failure(e)
            }
        }

        val invitationId = UUID.randomUUID().toString().take(8).uppercase()
        val now = System.currentTimeMillis()
        val invitation = EnrollmentInvitation(
            invitationId = invitationId,
            familyId = familyId,
            createdByParentId = parentId,
            expiresAt = now + (15 * 60 * 1000),
            status = "PENDING",
            createdAt = now
        )
        if (database != null) {
            try {
                database.collection("enrollmentInvitations").document(invitationId)
                    .set(invitation).await()
            } catch (e: Exception) {
                Log.e(TAG, "createEnrollmentInvitation failed: ${e.message}")
                return Result.failure(e)
            }
        }
        return Result.success(invitation)
    }

    suspend fun getInvitation(invitationId: String): EnrollmentInvitation? {
        val database = db ?: return null
        val cleanId = invitationId.trim().uppercase()
        if (cleanId.isBlank()) return null
        return try {
            val doc = database.collection("enrollmentInvitations").document(cleanId).get().await()
            doc.toObject(EnrollmentInvitation::class.java)
        } catch (e: Exception) {
            Log.w(TAG, "getInvitation error: ${e.message}")
            null
        }
    }

    suspend fun submitPairingRequest(invitationId: String, childDevice: ChildDevice): Result<PairingRequest> {
        val database = db
        val cleanId = invitationId.trim().uppercase()
        val requestId = UUID.randomUUID().toString()
        if (database == null) {
            val request = PairingRequest(
                requestId = requestId,
                invitationId = cleanId,
                familyId = childDevice.familyId.ifBlank { "DEMO_FAMILY" },
                childDeviceId = childDevice.deviceId,
                childDeviceName = childDevice.deviceName,
                childDeviceModel = childDevice.model,
                status = "PENDING"
            )
            return Result.success(request)
        }

        return try {
            val authUid = FirebaseAuth.getInstance().currentUser?.uid
                ?: return Result.failure(IllegalStateException("Child device is not authenticated. Enable Anonymous sign-in in Firebase Authentication."))
            val invitation = getInvitation(cleanId)
                ?: return Result.failure(IllegalArgumentException("Invitation code not found. Please check the code on the parent device."))
            if (invitation.status != "PENDING" || invitation.expiresAt <= System.currentTimeMillis()) {
                return Result.failure(IllegalStateException("Invitation code has expired or was already used. Generate a new code on the parent device."))
            }

            val request = PairingRequest(
                requestId = requestId,
                invitationId = cleanId,
                familyId = invitation.familyId,
                ownerParentId = invitation.createdByParentId,
                childAuthUid = authUid,
                childDeviceId = childDevice.deviceId,
                childDeviceName = childDevice.deviceName,
                childDeviceModel = childDevice.model,
                status = "PENDING",
                createdAt = System.currentTimeMillis()
            )
            database.collection("pairingRequests").document(requestId).set(request).await()
            Result.success(request)
        } catch (e: Exception) {
            Log.e(TAG, "submitPairingRequest failed: ${e.message}")
            Result.failure(e)
        }
    }

    fun getPairingRequestFlow(requestId: String): Flow<PairingRequest?> = callbackFlow {
        val database = db
        if (database == null || requestId.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = database.collection("pairingRequests").document(requestId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "getPairingRequestFlow error: ${error.message}")
                    return@addSnapshotListener
                }
                trySend(snapshot?.toObject(PairingRequest::class.java))
            }
        awaitClose { listener.remove() }
    }

    fun getPendingPairingRequestsForFamily(familyId: String): Flow<List<PairingRequest>> = callbackFlow {
        val database = db
        val parentUid = try { FirebaseAuth.getInstance().currentUser?.uid } catch (_: Exception) { null }
        if (database == null || familyId.isBlank() || parentUid.isNullOrBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = database.collection("pairingRequests")
            .whereEqualTo("ownerParentId", parentUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "getPendingPairingRequests error: ${error.message}")
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { it.toObject(PairingRequest::class.java) }
                    ?.filter { it.familyId == familyId && it.status == "PENDING" } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun approvePairingRequest(pairingRequest: PairingRequest): Result<Unit> {
        val database = db ?: return Result.success(Unit)
        return try {
            val plans = getSubscriptionPlansOnce()
            val familyRef = database.collection("families").document(pairingRequest.familyId)
            val pairingRef = database.collection("pairingRequests").document(pairingRequest.requestId)
            val deviceRef = familyRef.collection("devices").document(pairingRequest.childDeviceId)
            val invRef = pairingRequest.invitationId.takeIf { it.isNotBlank() }
                ?.let { database.collection("enrollmentInvitations").document(it) }

            database.runTransaction { tx ->
                val familySnap = tx.get(familyRef)
                val deviceSnap = tx.get(deviceRef)
                val pairingSnap = tx.get(pairingRef)
                val invSnap = invRef?.let { tx.get(it) }

                val family = familySnap.toObject(Family::class.java)
                    ?: throw IllegalStateException("Family document not found.")
                val policy = SubscriptionConfig.resolveEffectivePolicy(family, plans)

                if (policy.isSuspended || policy.isPendingApproval) {
                    throw SubscriptionLimitException(
                        "Family account status is ${policy.accountStatus}. Cannot approve device pairing.",
                        upgradeRecommended = false
                    )
                }

                val isNewDevice = !deviceSnap.exists()
                if (isNewDevice && family.deviceCount >= policy.maxChildDevices) {
                    throw SubscriptionLimitException(
                        "Child device limit reached (${family.deviceCount}/${policy.maxChildDevices} on ${policy.planName}). Upgrade to VIP for up to 3 devices.",
                        upgradeRecommended = true
                    )
                }

                if (pairingSnap.exists() && pairingSnap.getString("status") == "PENDING") {
                    tx.update(pairingRef, "status", "APPROVED")
                }

                val childDevice = ChildDevice(
                    deviceId = pairingRequest.childDeviceId,
                    familyId = pairingRequest.familyId,
                    childAuthUid = pairingRequest.childAuthUid,
                    deviceName = pairingRequest.childDeviceName,
                    model = pairingRequest.childDeviceModel,
                    isEnrolled = true,
                    lastSyncTimestamp = System.currentTimeMillis()
                )

                val familyUpdates = mutableMapOf<String, Any>()
                if (isNewDevice) {
                    tx.set(deviceRef, childDevice)
                    familyUpdates["deviceCount"] = family.deviceCount + 1
                } else {
                    tx.set(deviceRef, childDevice, SetOptions.merge())
                }

                if (pairingRequest.childAuthUid.isNotBlank()) {
                    val updatedUids = (family.childAuthUids + pairingRequest.childAuthUid).distinct()
                    familyUpdates["childAuthUids"] = updatedUids
                }

                if (familyUpdates.isNotEmpty()) {
                    tx.update(familyRef, familyUpdates)
                }

                if (invRef != null && invSnap != null && invSnap.exists() && invSnap.getString("status") == "PENDING") {
                    tx.update(invRef, "status", "USED")
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "approvePairingRequest failed: ${e.message}")
            Result.failure(e)
        }
    }

    // --- POLICY SYNCHRONIZATION ---

    suspend fun saveDevicePolicy(policy: DevicePolicy, familyId: String = ""): Result<Unit> {
        val database = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        return try {
            val resolvedFamilyId = familyId.ifBlank { getDeviceFamilyId(policy.deviceId) ?: "" }
            if (resolvedFamilyId.isBlank()) {
                return Result.failure(IllegalStateException("Unable to determine familyId for device policy"))
            }
            database.collection("families").document(resolvedFamilyId)
                .collection("policies").document(policy.deviceId)
                .set(policy).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "saveDevicePolicy failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    fun getDevicePolicyFlow(familyId: String, deviceId: String): Flow<DevicePolicy?> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = database.collection("families").document(familyId)
            .collection("policies").document(deviceId)
            .addSnapshotListener { snapshot, _ ->
                trySend(snapshot?.toObject(DevicePolicy::class.java))
            }
        awaitClose { listener.remove() }
    }

    suspend fun getDeviceFamilyId(deviceId: String): String? {
        val database = db ?: return "DEMO_FAMILY"
        return try {
            val query = database.collectionGroup("devices")
                .whereEqualTo("deviceId", deviceId)
                .limit(1)
                .get().await()
            val doc = query.documents.firstOrNull()
            doc?.reference?.parent?.parent?.id ?: "DEMO_FAMILY"
        } catch (e: Exception) {
            "DEMO_FAMILY"
        }
    }

    // --- APP INVENTORY ---

    suspend fun uploadAppInventory(familyId: String, deviceId: String, inventory: List<AppInventoryItem>): Result<Unit> {
        val database = db
        if (database != null) {
            try {
                val batch = database.batch()
                val collectionRef = database.collection("families").document(familyId)
                    .collection("devices").document(deviceId)
                    .collection("appInventory")

                for (item in inventory) {
                    val docRef = collectionRef.document(item.packageName)
                    batch.set(docRef, item, SetOptions.merge())
                }
                batch.commit().await()
            } catch (e: Exception) {
                Log.w(TAG, "uploadAppInventory write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    fun getAppInventoryFlow(familyId: String, deviceId: String): Flow<List<AppInventoryItem>> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)
            .collection("appInventory")
            .addSnapshotListener { snapshot, _ ->
                val list = snapshot?.documents?.mapNotNull { it.toObject(AppInventoryItem::class.java) } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    private suspend fun touchDeviceActivityField(
        familyId: String,
        deviceId: String,
        fieldName: String
    ) {
        val database = db ?: return
        if (familyId.isBlank() || deviceId.isBlank()) return
        try {
            database.collection("families").document(familyId)
                .collection("devices").document(deviceId)
                .update(fieldName, System.currentTimeMillis())
                .await()
        } catch (e: Exception) {
            Log.w(TAG, "touchDeviceActivityField($fieldName) bypassed: ${e.message}")
        }
    }

    // --- CALL LOG MONITORING (PLAN-AWARE LIMIT + RETENTION) ---

    suspend fun uploadCallLog(familyId: String, callLog: CallLogItem): Result<Unit> {
        val database = db ?: return Result.success(Unit)
        if (familyId.isBlank() || callLog.deviceId.isBlank() || callLog.logId.isBlank()) return Result.success(Unit)

        return try {
            val deviceRef = database.collection("families").document(familyId)
                .collection("devices").document(callLog.deviceId)
            val docRef = deviceRef.collection("call_logs").document(callLog.logId)

            val metadata = hashMapOf<String, Any>(
                "logId" to callLog.logId,
                "deviceId" to callLog.deviceId,
                "callerName" to callLog.callerName,
                "phoneNumber" to callLog.phoneNumber,
                "callType" to callLog.callType,
                "durationSeconds" to callLog.durationSeconds,
                "timestamp" to callLog.timestamp
            )

            if (callLog.audioBase64.isNotBlank()) {
                // Prefer split call_audio/{logId} storage so call list loads stay tiny (lazy-load on Play).
                // If Firestore rules haven't been deployed yet, gracefully fall back to inline audioBase64.
                val splitUploaded = try {
                    val audioPayload = hashMapOf<String, Any>(
                        "logId" to callLog.logId,
                        "deviceId" to callLog.deviceId,
                        "audioBase64" to callLog.audioBase64,
                        "timestamp" to callLog.timestamp
                    )
                    deviceRef.collection("call_audio").document(callLog.logId)
                        .set(audioPayload, SetOptions.merge()).await()
                    metadata["hasRecording"] = true
                    metadata["audioBase64"] = ""
                    docRef.set(metadata, SetOptions.merge()).await()
                    true
                } catch (splitEx: Exception) {
                    Log.w(TAG, "Split call_audio upload failed (${splitEx.message}); falling back to inline audio.")
                    false
                }

                if (!splitUploaded) {
                    val legacyPayload = HashMap(metadata).apply {
                        put("audioBase64", callLog.audioBase64)
                    }
                    docRef.set(legacyPayload, SetOptions.merge()).await()
                }
            } else {
                // Omit audioBase64 & hasRecording when blank so metadata syncs never overwrite an uploaded recording
                docRef.set(metadata, SetOptions.merge()).await()
            }
            touchDeviceActivityField(familyId, callLog.deviceId, "lastCallAt")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w(TAG, "uploadCallLog failed: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Lazy-loads the Base64 recording for a single call log on Play/Download tap.
     * Checks split `call_audio/{logId}` first, then falls back to legacy inline `call_logs/{logId}`.
     */
    suspend fun getCallRecordingAudioOnce(
        familyId: String,
        deviceId: String,
        logId: String
    ): String? {
        val database = db ?: return null
        if (familyId.isBlank() || deviceId.isBlank() || logId.isBlank()) return null

        val deviceRef = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)

        try {
            val splitDoc = deviceRef.collection("call_audio").document(logId).get().await()
            val splitAudio = splitDoc.getString("audioBase64")
            if (!splitAudio.isNullOrBlank()) return splitAudio
        } catch (e: Exception) {
            Log.w(TAG, "getCallRecordingAudioOnce split lookup failed: ${e.message}")
        }

        return try {
            val legacyDoc = deviceRef.collection("call_logs").document(logId).get().await()
            legacyDoc.getString("audioBase64")?.takeIf { it.isNotBlank() }
        } catch (e: Exception) {
            Log.w(TAG, "getCallRecordingAudioOnce legacy lookup failed: ${e.message}")
            null
        }
    }

    fun getCallLogsFlow(
        familyId: String,
        deviceId: String,
        limit: Long = DEFAULT_CALL_LOG_LIMIT,
        retentionDays: Int = 0
    ): Flow<List<CallLogItem>> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        var query: Query = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)
            .collection("call_logs")
            .orderBy("timestamp", Query.Direction.DESCENDING)

        val cutoffMs = SubscriptionConfig.computeRetentionCutoffMs(retentionDays)
        if (cutoffMs > 0L) {
            query = query.whereGreaterThanOrEqualTo("timestamp", cutoffMs)
        }
        val effectiveLimit = if (limit > 0L) limit else MAX_RETENTION_QUERY_LIMIT
        query = query.limit(effectiveLimit)

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "getCallLogsFlow error: ${error.message}")
                return@addSnapshotListener
            }
            val logs = snapshot?.documents?.mapNotNull { it.toObject(CallLogItem::class.java) } ?: emptyList()
            trySend(logs)
        }

        awaitClose { listener.remove() }
    }

    // --- ROLLING PHOTO GALLERY MONITORING (5 / 25 / 100 PER CHILD DEVICE) ---

    private inner class FirestoreRollingPhotoStore : RollingPhotoStore {
        override suspend fun fetchExistingPhotos(familyId: String, deviceId: String): List<ExistingPhotoRecord> {
            val database = db ?: return emptyList()
            val snap = database.collection("families").document(familyId)
                .collection("devices").document(deviceId)
                .collection("photo_logs")
                .orderBy("timestamp", Query.Direction.ASCENDING)
                .get().await()
            return snap.documents.map { doc ->
                ExistingPhotoRecord(
                    photoId = doc.getString("photoId")?.takeIf { it.isNotBlank() } ?: doc.id,
                    timestamp = doc.getLong("timestamp") ?: 0L,
                    storagePath = doc.getString("storagePath") ?: "",
                    sizeBytes = doc.getLong("sizeBytes") ?: 0L
                )
            }
        }

        override suspend fun saveNewPhoto(familyId: String, photo: PhotoLogItem) {
            val database = db ?: return
            database.collection("families").document(familyId)
                .collection("devices").document(photo.deviceId)
                .collection("photo_logs").document(photo.photoId)
                .set(photo).await()
        }

        override suspend fun verifyPhotoExists(familyId: String, deviceId: String, photoId: String): Boolean {
            val database = db ?: return true
            val doc = database.collection("families").document(familyId)
                .collection("devices").document(deviceId)
                .collection("photo_logs").document(photoId)
                .get().await()
            return doc.exists() && !doc.getString("photoBase64").isNullOrBlank()
        }

        override suspend fun deletePhotoRecord(familyId: String, deviceId: String, photoId: String) {
            val database = db ?: return
            database.collection("families").document(familyId)
                .collection("devices").document(deviceId)
                .collection("photo_logs").document(photoId)
                .delete().await()
        }

        override suspend fun updateGalleryMetadata(
            familyId: String,
            deviceId: String,
            finalCount: Int,
            totalSizeBytes: Long
        ) {
            val database = db ?: return
            database.collection("families").document(familyId)
                .collection("devices").document(deviceId)
                .update(
                    mapOf(
                        "photoCount" to finalCount,
                        "storageBytesUsed" to totalSizeBytes,
                        "lastPhotoAt" to System.currentTimeMillis()
                    )
                ).await()
        }
    }

    suspend fun uploadPhotoLog(familyId: String, photoLog: PhotoLogItem): Result<Unit> {
        val database = db
        if (familyId.isBlank() || photoLog.deviceId.isBlank() || photoLog.photoId.isBlank() || photoLog.photoBase64.isBlank()) {
            return Result.success(Unit)
        }
        if (database == null) return Result.success(Unit)

        return try {
            val policy = getEffectivePolicyOnce(familyId)
            val outcome = rollingPhotoCoordinator.uploadWithRollingOverwrite(
                familyId = familyId,
                photoLog = photoLog,
                maxPhotosPerDevice = policy.maxPhotosPerDevice
            )
            outcome.fold(
                onSuccess = {
                    Log.i(
                        TAG,
                        "Rolling photo uploaded (${it.uploadedPhotoId}), overwritten=${it.deletedPhotoIds.size}, count=${it.finalPhotoCount}/${policy.maxPhotosPerDevice}"
                    )
                    Result.success(Unit)
                },
                onFailure = { err ->
                    Log.w(TAG, "uploadPhotoLog failed: ${err.message}")
                    Result.failure(err)
                }
            )
        } catch (e: Exception) {
            Log.w(TAG, "uploadPhotoLog error: ${e.message}")
            Result.failure(e)
        }
    }

    fun getPhotoLogsFlow(
        familyId: String,
        deviceId: String,
        limit: Long = DEFAULT_PHOTO_LOG_LIMIT
    ): Flow<List<PhotoLogItem>> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)
            .collection("photo_logs")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(limit.coerceAtLeast(1L))
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "getPhotoLogsFlow error: ${error.message}")
                    return@addSnapshotListener
                }
                val logs = snapshot?.documents?.mapNotNull { it.toObject(PhotoLogItem::class.java) } ?: emptyList()
                trySend(logs)
            }

        awaitClose { listener.remove() }
    }

    // --- CONTACTS MONITORING ---

    suspend fun uploadContacts(familyId: String, deviceId: String, contacts: List<ContactItem>): Result<Unit> {
        val database = db
        if (familyId.isBlank() || deviceId.isBlank() || contacts.isEmpty()) return Result.success(Unit)

        if (database != null) {
            try {
                val batch = database.batch()
                val collectionRef = database.collection("families").document(familyId)
                    .collection("devices").document(deviceId)
                    .collection("contacts")

                for (c in contacts) {
                    val docRef = collectionRef.document(c.contactId)
                    batch.set(docRef, c.copy(deviceId = deviceId), SetOptions.merge())
                }
                batch.commit().await()
                touchDeviceActivityField(familyId, deviceId, "lastContactAt")
            } catch (e: Exception) {
                Log.w(TAG, "uploadContacts write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    fun getContactsFlow(
        familyId: String,
        deviceId: String,
        limit: Long = DEFAULT_CONTACTS_LIMIT
    ): Flow<List<ContactItem>> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)
            .collection("contacts")
            .orderBy("displayName", Query.Direction.ASCENDING)
            .limit(limit)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "getContactsFlow error: ${error.message}")
                    return@addSnapshotListener
                }
                val contacts = snapshot?.documents?.mapNotNull { it.toObject(ContactItem::class.java) } ?: emptyList()
                trySend(contacts)
            }

        awaitClose { listener.remove() }
    }

    // --- WEBSITE BROWSING MONITORING (PLAN-AWARE LIMIT + RETENTION) ---

    suspend fun uploadWebsiteLog(familyId: String, webLog: WebsiteLogItem): Result<Unit> {
        val database = db
        if (familyId.isBlank() || webLog.deviceId.isBlank() || webLog.logId.isBlank() || webLog.url.isBlank()) return Result.success(Unit)

        if (database != null) {
            try {
                database.collection("families").document(familyId)
                    .collection("devices").document(webLog.deviceId)
                    .collection("website_logs").document(webLog.logId)
                    .set(webLog).await()
                touchDeviceActivityField(familyId, webLog.deviceId, "lastWebAt")
            } catch (e: Exception) {
                Log.w(TAG, "uploadWebsiteLog write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    fun getWebsiteLogsFlow(
        familyId: String,
        deviceId: String,
        limit: Long = DEFAULT_WEBSITE_LOG_LIMIT,
        retentionDays: Int = 0
    ): Flow<List<WebsiteLogItem>> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        var query: Query = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)
            .collection("website_logs")
            .orderBy("timestamp", Query.Direction.DESCENDING)

        val cutoffMs = SubscriptionConfig.computeRetentionCutoffMs(retentionDays)
        if (cutoffMs > 0L) {
            query = query.whereGreaterThanOrEqualTo("timestamp", cutoffMs)
        }
        val effectiveLimit = if (limit > 0L) limit else MAX_RETENTION_QUERY_LIMIT
        query = query.limit(effectiveLimit)

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "getWebsiteLogsFlow error: ${error.message}")
                return@addSnapshotListener
            }
            val logs = snapshot?.documents?.mapNotNull { it.toObject(WebsiteLogItem::class.java) } ?: emptyList()
            trySend(logs)
        }

        awaitClose { listener.remove() }
    }

    // --- REMOTE COMMAND ENGINE WITH BACKEND QUOTA ENFORCEMENT ---

    suspend fun sendRemoteCommand(familyId: String, command: RemoteCommand): Result<Unit> {
        if (familyId.isBlank() || command.deviceId.isBlank() || command.commandId.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid command payload"))
        }

        val database = db
        if (database == null) {
            val gate = SubscriptionConfig.canSendRemoteCommand(
                family = Family(familyId = familyId, accountStatus = "APPROVED", subscriptionTier = SubscriptionConfig.PLAN_FREE),
                action = command.action,
                params = command.params
            )
            return when (gate) {
                is RemoteActionGateResult.Allowed -> Result.success(Unit)
                is RemoteActionGateResult.Blocked -> Result.failure(SubscriptionLimitException(gate.reason, gate.upgradeRecommended))
            }
        }

        return try {
            val plans = getSubscriptionPlansOnce()
            val familyRef = database.collection("families").document(familyId)
            val commandRef = familyRef.collection("devices").document(command.deviceId)
                .collection("commands").document(command.commandId)

            database.runTransaction { tx ->
                val familySnap = tx.get(familyRef)
                val existingCmdSnap = tx.get(commandRef)

                // Duplicate command IDs must never double-charge quota
                if (existingCmdSnap.exists()) {
                    return@runTransaction null
                }

                val family = familySnap.toObject(Family::class.java)
                    ?: throw IllegalStateException("Family subscription record not found.")

                val now = System.currentTimeMillis()
                val gate = SubscriptionConfig.canSendRemoteCommand(
                    family = family,
                    action = command.action,
                    params = command.params,
                    remotePlans = plans,
                    nowMs = now
                )
                if (gate is RemoteActionGateResult.Blocked) {
                    throw SubscriptionLimitException(gate.reason, gate.upgradeRecommended)
                }

                val policy = SubscriptionConfig.resolveEffectivePolicy(family, plans, now)
                val countsAgainstQuota = SubscriptionConfig.isCommandCountingAgainstQuota(command.action)

                if (countsAgainstQuota) {
                    val computedKey = SubscriptionConfig.dateKeyForTimezone(policy.timezoneId, now)
                    val safeDateKey = if (family.dailyActionDateKey.isNotBlank() && computedKey < family.dailyActionDateKey) {
                        family.dailyActionDateKey
                    } else {
                        computedKey
                    }
                    val newCount = if (family.dailyActionDateKey == safeDateKey) {
                        family.dailyActionCount + 1
                    } else {
                        1
                    }
                    tx.update(
                        familyRef,
                        mapOf(
                            "dailyActionDateKey" to safeDateKey,
                            "dailyActionCount" to newCount
                        )
                    )
                    tx.set(
                        commandRef,
                        command.copy(
                            status = "PENDING",
                            quotaDateKey = safeDateKey,
                            quotaCharged = true,
                            quotaRefunded = false,
                            timestamp = now
                        )
                    )
                } else {
                    tx.set(
                        commandRef,
                        command.copy(
                            status = "PENDING",
                            quotaDateKey = "",
                            quotaCharged = false,
                            quotaRefunded = false,
                            timestamp = now
                        )
                    )
                }
                null
            }.await()

            touchDeviceActivityField(familyId, command.deviceId, "lastCommandAt")
            Result.success(Unit)
        } catch (e: SubscriptionLimitException) {
            Log.w(TAG, "Remote command blocked by subscription/quota: ${e.message}")
            Result.failure(e)
        } catch (e: Exception) {
            Log.e(TAG, "sendRemoteCommand failed: ${e.message}")
            Result.failure(e)
        }
    }

    fun getRemoteCommandsFlow(
        familyId: String,
        deviceId: String,
        limit: Long = DEFAULT_COMMAND_LIMIT
    ): Flow<List<RemoteCommand>> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)
            .collection("commands")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(limit)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "getRemoteCommandsFlow error: ${error.message}")
                    return@addSnapshotListener
                }
                val commands = snapshot?.documents?.mapNotNull { it.toObject(RemoteCommand::class.java) } ?: emptyList()
                trySend(commands)
            }

        awaitClose { listener.remove() }
    }

    suspend fun updateCommandStatus(
        familyId: String,
        deviceId: String,
        commandId: String,
        status: String,
        resultMessage: String,
        extraParams: Map<String, String> = emptyMap()
    ): Result<Unit> {
        val database = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        if (familyId.isBlank() || deviceId.isBlank() || commandId.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing familyId, deviceId, or commandId"))
        }

        return try {
            val familyRef = database.collection("families").document(familyId)
            val cmdRef = familyRef.collection("devices").document(deviceId)
                .collection("commands").document(commandId)
            val safeResultMessage = resultMessage.take(1000)

            database.runTransaction { tx ->
                val cmdSnap = tx.get(cmdRef)
                val familySnap = tx.get(familyRef)
                if (!cmdSnap.exists()) return@runTransaction null

                val prevStatus = cmdSnap.getString("status") ?: "PENDING"
                val quotaCharged = cmdSnap.getBoolean("quotaCharged") == true
                val quotaRefunded = cmdSnap.getBoolean("quotaRefunded") == true
                val quotaDateKey = cmdSnap.getString("quotaDateKey") ?: ""

                val cmdUpdates = mutableMapOf<String, Any>(
                    "status" to status,
                    "resultMessage" to safeResultMessage,
                    "timestamp" to System.currentTimeMillis()
                )
                for ((k, v) in extraParams) {
                    cmdUpdates["params.$k"] = v
                }

                // Failed remote commands MUST NOT consume daily quota
                val shouldRefund = status == "FAILED" &&
                    prevStatus == "PENDING" &&
                    quotaCharged &&
                    !quotaRefunded &&
                    familySnap.exists() &&
                    familySnap.getString("dailyActionDateKey") == quotaDateKey &&
                    (familySnap.getLong("dailyActionCount") ?: 0L) > 0L

                if (shouldRefund) {
                    val currentCount = (familySnap.getLong("dailyActionCount") ?: 0L).toInt()
                    cmdUpdates["quotaRefunded"] = true
                    tx.update(
                        familyRef,
                        mapOf(
                            "dailyActionCount" to (currentCount - 1).coerceAtLeast(0),
                            "lastRefundedDeviceId" to deviceId,
                            "lastRefundedCommandId" to commandId
                        )
                    )
                }

                tx.update(cmdRef, cmdUpdates)
                null
            }.await()

            touchDeviceActivityField(familyId, deviceId, "lastCommandAt")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "updateCommandStatus failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    // --- NOTIFICATION & SOCIAL MONITORING (PLAN-AWARE LIMIT + RETENTION) ---

    suspend fun uploadNotificationLog(familyId: String, logItem: NotificationLogItem): Result<Unit> {
        val database = db
        if (familyId.isBlank() || logItem.text.isBlank() || logItem.deviceId.isBlank()) return Result.success(Unit)
        if (!InstantMessagingAllowlist.isAllowedNotificationLog(logItem)) return Result.success(Unit)

        if (database != null) {
            try {
                database.collection("families").document(familyId)
                    .collection("devices").document(logItem.deviceId)
                    .collection("notifications").document(logItem.notificationId)
                    .set(logItem, SetOptions.merge()).await()
            } catch (e: Exception) {
                Log.w(TAG, "uploadNotificationLog write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    // --- PERIODIC PLAN-AWARE LOG PRUNING & DATA RETENTION ---

    suspend fun getFamilyDeviceIdsOnce(familyId: String): List<String> {
        val database = db ?: return emptyList()
        if (familyId.isBlank()) return emptyList()
        return try {
            val snap = database.collection("families").document(familyId)
                .collection("devices")
                .get().await()
            snap.documents.mapNotNull { it.getString("deviceId")?.takeIf { id -> id.isNotBlank() } ?: it.id }
        } catch (e: Exception) {
            Log.w(TAG, "getFamilyDeviceIdsOnce failed: ${e.message}")
            emptyList()
        }
    }

    suspend fun pruneDeviceLogs(familyId: String, deviceId: String): Int {
        val database = db ?: return 0
        if (familyId.isBlank() || deviceId.isBlank()) return 0

        val policy = getEffectivePolicyOnce(familyId)
        val nowMs = System.currentTimeMillis()
        val deviceRef = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)

        var deletedCount = 0

        // 1. Notifications (social bucket capped + SMS separate bucket, plus retentionDays)
        deletedCount += pruneCollectionWithPolicy(
            database = database,
            collectionRef = deviceRef.collection("notifications"),
            maxKeep = policy.maxSocialNotificationRecords,
            retentionDays = policy.historyRetentionDays,
            nowMs = nowMs,
            separateSmsBucket = true
        )

        // 2. Call logs + split call_audio (count limit + retentionDays)
        deletedCount += pruneCollectionWithPolicy(
            database = database,
            collectionRef = deviceRef.collection("call_logs"),
            maxKeep = policy.maxCallLogRecords,
            retentionDays = policy.historyRetentionDays,
            nowMs = nowMs
        )
        deletedCount += pruneCollectionWithPolicy(
            database = database,
            collectionRef = deviceRef.collection("call_audio"),
            maxKeep = policy.maxCallLogRecords,
            retentionDays = policy.historyRetentionDays,
            nowMs = nowMs
        )

        // 3. Browser history (count limit + retentionDays)
        deletedCount += pruneCollectionWithPolicy(
            database = database,
            collectionRef = deviceRef.collection("website_logs"),
            maxKeep = policy.maxBrowserHistoryRecords,
            retentionDays = policy.historyRetentionDays,
            nowMs = nowMs
        )

        // 4. Photo gallery (strict rolling per-device cap 5 / 25 / 100 + Storage cleanup)
        deletedCount += prunePhotosWithPolicy(
            database = database,
            deviceRef = deviceRef,
            maxPhotos = policy.maxPhotosPerDevice
        )

        // 5. Other applicable activity records (usage, enforcement, completed commands)
        val secondaryRetentionDays = if (policy.historyRetentionDays > 0) policy.historyRetentionDays else 30
        val secondaryMaxKeep = if (policy.historyRetentionDays > 0) 0 else 30

        deletedCount += pruneCollectionWithPolicy(
            database = database,
            collectionRef = deviceRef.collection("usage"),
            maxKeep = secondaryMaxKeep,
            retentionDays = secondaryRetentionDays,
            nowMs = nowMs,
            timestampField = "lastUpdated"
        )
        deletedCount += pruneCollectionWithPolicy(
            database = database,
            collectionRef = deviceRef.collection("enforcement"),
            maxKeep = secondaryMaxKeep,
            retentionDays = secondaryRetentionDays,
            nowMs = nowMs
        )
        deletedCount += pruneCompletedCommands(
            database = database,
            commandsRef = deviceRef.collection("commands"),
            maxKeep = if (policy.historyRetentionDays > 0) 0 else 50,
            retentionDays = secondaryRetentionDays,
            nowMs = nowMs
        )

        return deletedCount
    }

    private suspend fun pruneCollectionWithPolicy(
        database: FirebaseFirestore,
        collectionRef: CollectionReference,
        maxKeep: Int,
        retentionDays: Int,
        nowMs: Long,
        separateSmsBucket: Boolean = false,
        timestampField: String = "timestamp"
    ): Int {
        return try {
            val snapshot = collectionRef.get().await()
            if (snapshot.isEmpty) return 0

            val items = snapshot.documents.map { doc ->
                val ts = doc.getLong(timestampField) ?: 0L
                val isSms = separateSmsBucket && SubscriptionConfig.isSmsNotificationRecord(
                    packageName = doc.getString("packageName"),
                    appName = doc.getString("appName")
                )
                PruneTimestampItem(id = doc.id, timestamp = ts, isSms = isSms)
            }

            val idsToDelete = SubscriptionConfig.selectIdsToPrune(
                items = items,
                maxKeepCount = maxKeep,
                retentionDays = retentionDays,
                nowMs = nowMs,
                separateSmsBucket = separateSmsBucket
            )
            if (idsToDelete.isEmpty()) return 0

            val idSet = idsToDelete.toHashSet()
            val docsToDelete = snapshot.documents.filter { it.id in idSet }
            for (chunk in docsToDelete.chunked(400)) {
                val batch = database.batch()
                for (doc in chunk) {
                    batch.delete(doc.reference)
                }
                batch.commit().await()
            }
            Log.i(TAG, "Pruned ${docsToDelete.size} doc(s) from ${collectionRef.path} (maxKeep=$maxKeep, retentionDays=$retentionDays)")
            docsToDelete.size
        } catch (e: Exception) {
            Log.w(TAG, "pruneCollectionWithPolicy failed for ${collectionRef.path}: ${e.message}")
            0
        }
    }

    private suspend fun prunePhotosWithPolicy(
        database: FirebaseFirestore,
        deviceRef: com.google.firebase.firestore.DocumentReference,
        maxPhotos: Int
    ): Int {
        return try {
            val snapshot = deviceRef.collection("photo_logs").get().await()
            if (snapshot.isEmpty) return 0

            val items = snapshot.documents.map { doc ->
                PruneTimestampItem(id = doc.id, timestamp = doc.getLong("timestamp") ?: 0L)
            }
            val idsToDelete = SubscriptionConfig.selectIdsToPrune(
                items = items,
                maxKeepCount = maxPhotos.coerceAtLeast(1),
                retentionDays = 0 // Photo gallery retention is strictly count-based (5 / 25 / 100)
            )
            val idSet = idsToDelete.toHashSet()
            val docsToDelete = snapshot.documents.filter { it.id in idSet }

            for (doc in docsToDelete) {
                val path = doc.getString("storagePath") ?: ""
                if (path.isNotBlank()) {
                    storageCleaner.deleteObject(path)
                }
            }
            for (chunk in docsToDelete.chunked(400)) {
                val batch = database.batch()
                for (doc in chunk) {
                    batch.delete(doc.reference)
                }
                batch.commit().await()
            }

            val surviving = snapshot.documents.filter { it.id !in idSet }
            val totalBytes = surviving.sumOf { (it.getLong("sizeBytes") ?: 0L).coerceAtLeast(0L) }
            try {
                deviceRef.update(
                    mapOf(
                        "photoCount" to surviving.size,
                        "storageBytesUsed" to totalBytes
                    )
                ).await()
            } catch (_: Exception) {
            }

            docsToDelete.size
        } catch (e: Exception) {
            Log.w(TAG, "prunePhotosWithPolicy failed: ${e.message}")
            0
        }
    }

    private suspend fun pruneCompletedCommands(
        database: FirebaseFirestore,
        commandsRef: CollectionReference,
        maxKeep: Int,
        retentionDays: Int,
        nowMs: Long
    ): Int {
        return try {
            val snapshot = commandsRef.get().await()
            if (snapshot.isEmpty) return 0

            val completedDocs = snapshot.documents.filter { (it.getString("status") ?: "PENDING") != "PENDING" }
            if (completedDocs.isEmpty()) return 0

            val items = completedDocs.map { doc ->
                PruneTimestampItem(id = doc.id, timestamp = doc.getLong("timestamp") ?: 0L)
            }
            val idsToDelete = SubscriptionConfig.selectIdsToPrune(
                items = items,
                maxKeepCount = maxKeep,
                retentionDays = retentionDays,
                nowMs = nowMs
            )
            if (idsToDelete.isEmpty()) return 0

            val idSet = idsToDelete.toHashSet()
            val docsToDelete = completedDocs.filter { it.id in idSet }
            for (chunk in docsToDelete.chunked(400)) {
                val batch = database.batch()
                for (doc in chunk) {
                    batch.delete(doc.reference)
                }
                batch.commit().await()
            }
            docsToDelete.size
        } catch (e: Exception) {
            Log.w(TAG, "pruneCompletedCommands failed: ${e.message}")
            0
        }
    }

    suspend fun fetchDashboardSummaryCounts(
        familyId: String,
        deviceId: String,
        lastCheckedCallTime: Long,
        lastCheckedPhotoTime: Long,
        lastCheckedWebTime: Long,
        lastCheckedContactTime: Long
    ): DashboardSummaryCounts {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            return DashboardSummaryCounts()
        }

        val deviceRef = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)

        suspend fun countCollection(query: Query): Int? = try {
            query.count().get(AggregateSource.SERVER).await().count.toInt()
        } catch (e: Exception) {
            Log.w(TAG, "count aggregation failed: ${e.message}")
            null
        }

        return coroutineScope {
            val callsTotalDef = async { countCollection(deviceRef.collection("call_logs")) }
            val callsUnreadDef = async {
                if (lastCheckedCallTime > 0L) {
                    countCollection(deviceRef.collection("call_logs").whereGreaterThan("timestamp", lastCheckedCallTime))
                } else null
            }

            val photosTotalDef = async { countCollection(deviceRef.collection("photo_logs")) }
            val photosUnreadDef = async {
                if (lastCheckedPhotoTime > 0L) {
                    countCollection(deviceRef.collection("photo_logs").whereGreaterThan("timestamp", lastCheckedPhotoTime))
                } else null
            }

            val webTotalDef = async { countCollection(deviceRef.collection("website_logs")) }
            val webUnreadDef = async {
                if (lastCheckedWebTime > 0L) {
                    countCollection(deviceRef.collection("website_logs").whereGreaterThan("timestamp", lastCheckedWebTime))
                } else null
            }

            val contactsTotalDef = async { countCollection(deviceRef.collection("contacts")) }
            val contactsUnreadDef = async {
                if (lastCheckedContactTime > 0L) {
                    countCollection(deviceRef.collection("contacts").whereGreaterThan("timestamp", lastCheckedContactTime))
                } else null
            }

            val commandsTotalDef = async { countCollection(deviceRef.collection("commands")) }

            val callsTotal = callsTotalDef.await()
            val callsUnread = callsUnreadDef.await()
            val photosTotal = photosTotalDef.await()
            val photosUnread = photosUnreadDef.await()
            val webTotal = webTotalDef.await()
            val webUnread = webUnreadDef.await()
            val contactsTotal = contactsTotalDef.await()
            val contactsUnread = contactsUnreadDef.await()
            val commandsTotal = commandsTotalDef.await()

            val anySucceeded = listOf(callsTotal, photosTotal, webTotal, contactsTotal, commandsTotal).any { it != null }

            DashboardSummaryCounts(
                callLogsCount = callsTotal ?: 0,
                unreadCallCount = if (lastCheckedCallTime > 0L) (callsUnread ?: 0) else (callsTotal ?: 0),
                photoLogsCount = photosTotal ?: 0,
                unreadPhotoCount = if (lastCheckedPhotoTime > 0L) (photosUnread ?: 0) else (photosTotal ?: 0),
                websiteLogsCount = webTotal ?: 0,
                unreadWebsiteCount = if (lastCheckedWebTime > 0L) (webUnread ?: 0) else (webTotal ?: 0),
                contactsCount = contactsTotal ?: 0,
                unreadContactsCount = if (lastCheckedContactTime > 0L) (contactsUnread ?: 0) else 0,
                commandsCount = commandsTotal ?: 0,
                isLoaded = anySucceeded
            )
        }
    }

    fun getNotificationLogsFlow(
        familyId: String,
        deviceId: String,
        limit: Long = DEFAULT_NOTIFICATION_LIMIT,
        retentionDays: Int = 0
    ): Flow<List<NotificationLogItem>> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        var query: Query = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)
            .collection("notifications")
            .orderBy("timestamp", Query.Direction.DESCENDING)

        val cutoffMs = SubscriptionConfig.computeRetentionCutoffMs(retentionDays)
        if (cutoffMs > 0L) {
            query = query.whereGreaterThanOrEqualTo("timestamp", cutoffMs)
        }
        val effectiveLimit = if (limit > 0L) limit else MAX_RETENTION_QUERY_LIMIT
        query = query.limit(effectiveLimit)

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.w(TAG, "getNotificationLogsFlow error: ${error.message}")
                return@addSnapshotListener
            }
            val list = snapshot?.documents
                ?.mapNotNull { it.toObject(NotificationLogItem::class.java) }
                ?.filter { InstantMessagingAllowlist.isAllowedNotificationLog(it) }
                ?: emptyList()
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    // --- USAGE & ENFORCEMENT REPORTING ---

    suspend fun uploadUsageReport(familyId: String, report: UsageReport): Result<Unit> {
        val database = db
        if (database != null) {
            try {
                database.collection("families").document(familyId)
                    .collection("devices").document(report.deviceId)
                    .collection("usage").document(report.date)
                    .set(report, SetOptions.merge()).await()
            } catch (e: Exception) {
                Log.w(TAG, "uploadUsageReport write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    fun getUsageReportFlow(familyId: String, deviceId: String, date: String): Flow<UsageReport?> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val listener = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)
            .collection("usage").document(date)
            .addSnapshotListener { snapshot, _ ->
                trySend(snapshot?.toObject(UsageReport::class.java))
            }
        awaitClose { listener.remove() }
    }

    suspend fun recordEnforcementEvent(familyId: String, event: EnforcementEvent): Result<Unit> {
        val database = db
        if (database != null) {
            try {
                val eventId = event.eventId.ifBlank { UUID.randomUUID().toString() }
                val finalEvent = event.copy(eventId = eventId)
                database.collection("families").document(familyId)
                    .collection("devices").document(event.deviceId)
                    .collection("enforcement").document(eventId)
                    .set(finalEvent).await()
            } catch (e: Exception) {
                Log.w(TAG, "recordEnforcementEvent write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    fun getEnforcementEventsFlow(familyId: String, deviceId: String): Flow<List<EnforcementEvent>> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)
            .collection("enforcement")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(20)
            .addSnapshotListener { snapshot, _ ->
                val list = snapshot?.documents?.mapNotNull { it.toObject(EnforcementEvent::class.java) } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }
}
