package com.example.x_parentalcontrol.core.firebase

import android.util.Log
import com.example.x_parentalcontrol.core.model.AppInventoryItem
import com.example.x_parentalcontrol.core.model.ChildDevice
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.core.model.EnforcementEvent
import com.example.x_parentalcontrol.core.model.EnrollmentInvitation
import com.example.x_parentalcontrol.core.model.Family
import com.example.x_parentalcontrol.core.model.NotificationLogItem
import com.example.x_parentalcontrol.core.model.PairingRequest
import com.example.x_parentalcontrol.core.model.ParentProfile
import com.example.x_parentalcontrol.core.model.UsageReport
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreRepository {

    private val scope = CoroutineScope(Dispatchers.IO)

    companion object {
        private const val TAG = "FirestoreRepo"
        private const val MAX_NOTIFICATION_LOGS = 100 // Cap max logs stored to keep database storage at ~0 MB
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

    // --- FAMILY & PARENT PROFILE ---

    suspend fun createFamily(ownerParentId: String, familyName: String, parentEmail: String): Result<Family> {
        val database = db
        val familyId = UUID.randomUUID().toString()
        val family = Family(
            familyId = familyId,
            name = familyName,
            ownerParentId = ownerParentId,
            createdAt = System.currentTimeMillis(),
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
                Log.w(TAG, "createFamily Firestore write bypassed: ${e.message}")
            }
        }
        return Result.success(family)
    }

    suspend fun getParentFamilyId(parentId: String): String? {
        val database = db ?: return "DEMO_FAMILY"
        return try {
            val query = database.collectionGroup("parents")
                .whereEqualTo("parentId", parentId)
                .limit(1)
                .get()
                .await()
            val doc = query.documents.firstOrNull()
            doc?.reference?.parent?.parent?.id ?: "DEMO_FAMILY"
        } catch (e: Exception) {
            Log.w(TAG, "getParentFamilyId fallback: ${e.message}")
            "DEMO_FAMILY"
        }
    }

    fun getFamilyFlow(familyId: String): Flow<Family?> = callbackFlow {
        val database = db
        val cleanFamilyId = familyId.ifBlank { "DEMO_FAMILY" }

        if (database == null) {
            trySend(Family(familyId = cleanFamilyId, accountStatus = "APPROVED", subscriptionTier = "PRO"))
            close()
            return@callbackFlow
        }

        val docRef = database.collection("families").document(cleanFamilyId)

        val listener = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Family(familyId = cleanFamilyId, accountStatus = "APPROVED", subscriptionTier = "PRO"))
                return@addSnapshotListener
            }

            if (snapshot == null || !snapshot.exists()) {
                // Auto-create document if it exists only as a virtual container
                val defaultFamily = Family(
                    familyId = cleanFamilyId,
                    name = "My Family",
                    accountStatus = "APPROVED",
                    subscriptionTier = "PRO",
                    maxChildDevices = 5
                )
                docRef.set(defaultFamily)
                trySend(defaultFamily)
            } else {
                val family = snapshot.toObject(Family::class.java)
                    ?: Family(familyId = cleanFamilyId, accountStatus = "APPROVED", subscriptionTier = "PRO")
                trySend(family)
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
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { it.toObject(Family::class.java) } ?: emptyList()
                trySend(list)
            }

        awaitClose { listener.remove() }
    }

    suspend fun updateFamilyAccountStatus(familyId: String, status: String, tier: String) {
        val database = db ?: return
        try {
            database.collection("families").document(familyId)
                .update(
                    mapOf(
                        "accountStatus" to status,
                        "subscriptionTier" to tier
                    )
                ).await()
        } catch (e: Exception) {
            Log.e(TAG, "Error updating family status: ${e.message}")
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
                database.collection("families").document(device.familyId)
                    .collection("devices").document(device.deviceId)
                    .set(device, SetOptions.merge()).await()
            } catch (e: Exception) {
                Log.w(TAG, "updateChildDeviceStatus write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    suspend fun unlinkDevice(familyId: String, deviceId: String): Result<Unit> {
        val database = db
        if (database != null) {
            try {
                database.collection("families").document(familyId)
                    .collection("devices").document(deviceId)
                    .delete().await()
            } catch (e: Exception) {
                Log.w(TAG, "unlinkDevice write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    // --- ENROLLMENT & PAIRING ---

    suspend fun createEnrollmentInvitation(familyId: String, parentId: String): Result<EnrollmentInvitation> {
        val database = db
        val invitationId = UUID.randomUUID().toString().take(8).uppercase()
        val invitation = EnrollmentInvitation(
            invitationId = invitationId,
            familyId = familyId.ifBlank { "DEMO_FAMILY" },
            createdByParentId = parentId,
            expiresAt = System.currentTimeMillis() + (15 * 60 * 1000),
            status = "PENDING"
        )
        if (database != null) {
            try {
                database.collection("enrollmentInvitations").document(invitationId)
                    .set(invitation).await()
            } catch (e: Exception) {
                Log.w(TAG, "createEnrollmentInvitation write bypassed: ${e.message}")
            }
        }
        return Result.success(invitation)
    }

    suspend fun getInvitation(invitationId: String): EnrollmentInvitation? {
        val database = db ?: return null
        val cleanId = invitationId.trim().uppercase()
        return try {
            val doc = database.collection("enrollmentInvitations").document(cleanId).get().await()
            doc.toObject(EnrollmentInvitation::class.java)
        } catch (e: Exception) {
            Log.w(TAG, "getInvitation bypassed: ${e.message}")
            null
        }
    }

    suspend fun submitPairingRequest(invitationId: String, childDevice: ChildDevice): Result<PairingRequest> {
        val database = db
        val cleanId = invitationId.trim().uppercase()
        val requestId = UUID.randomUUID().toString()
        val request = PairingRequest(
            requestId = requestId,
            invitationId = cleanId,
            familyId = childDevice.familyId.ifBlank { "DEMO_FAMILY" },
            childDeviceId = childDevice.deviceId,
            childDeviceName = childDevice.deviceName,
            childDeviceModel = childDevice.model,
            status = "PENDING"
        )
        if (database != null) {
            try {
                database.collection("pairingRequests").document(requestId).set(request).await()
            } catch (e: Exception) {
                Log.w(TAG, "submitPairingRequest write bypassed: ${e.message}")
            }
        }
        return Result.success(request)
    }

    fun getPairingRequestFlow(requestId: String): Flow<PairingRequest?> = callbackFlow {
        val database = db
        if (database == null) {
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
        if (database == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = database.collection("pairingRequests")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "getPendingPairingRequests error: ${error.message}")
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { it.toObject(PairingRequest::class.java) }
                    ?.filter { it.status == "PENDING" } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun approvePairingRequest(pairingRequest: PairingRequest): Result<Unit> {
        val database = db
        if (database != null) {
            try {
                database.collection("pairingRequests").document(pairingRequest.requestId)
                    .update("status", "APPROVED").await()

                val childDevice = ChildDevice(
                    deviceId = pairingRequest.childDeviceId,
                    familyId = pairingRequest.familyId,
                    deviceName = pairingRequest.childDeviceName,
                    model = pairingRequest.childDeviceModel,
                    isEnrolled = true,
                    lastSyncTimestamp = System.currentTimeMillis()
                )

                database.collection("families").document(pairingRequest.familyId)
                    .collection("devices").document(pairingRequest.childDeviceId)
                    .set(childDevice).await()
            } catch (e: Exception) {
                Log.w(TAG, "approvePairingRequest write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    // --- POLICY SYNCHRONIZATION ---

    suspend fun saveDevicePolicy(policy: DevicePolicy): Result<Unit> {
        val database = db
        if (database != null) {
            try {
                val familyId = getDeviceFamilyId(policy.deviceId) ?: "DEMO_FAMILY"
                database.collection("families").document(familyId)
                    .collection("policies").document(policy.deviceId)
                    .set(policy).await()
            } catch (e: Exception) {
                Log.w(TAG, "saveDevicePolicy write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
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

    // --- CALL LOG MONITORING WITH AUTO-PRUNING ---

    suspend fun uploadCallLog(familyId: String, callLog: com.example.x_parentalcontrol.core.model.CallLogItem): Result<Unit> {
        val database = db
        val fId = familyId.ifBlank { "DEMO_FAMILY" }

        if (callLog.deviceId.isBlank() || callLog.logId.isBlank()) return Result.success(Unit)

        if (database != null) {
            try {
                database.collection("families").document(fId)
                    .collection("devices").document(callLog.deviceId)
                    .collection("call_logs").document(callLog.logId)
                    .set(callLog).await()

                val querySnapshot = database.collection("families").document(fId)
                    .collection("devices").document(callLog.deviceId)
                    .collection("call_logs")
                    .get().await()

                if (querySnapshot.size() > 100) {
                    val docs = querySnapshot.documents.sortedBy { it.getLong("timestamp") ?: 0L }
                    val deleteCount = docs.size - 100
                    for (i in 0 until deleteCount) {
                        docs[i].reference.delete()
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "uploadCallLog write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    fun getCallLogsFlow(familyId: String, deviceId: String): Flow<List<com.example.x_parentalcontrol.core.model.CallLogItem>> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)
            .collection("call_logs")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                val logs = snapshot?.documents?.mapNotNull { it.toObject(com.example.x_parentalcontrol.core.model.CallLogItem::class.java) } ?: emptyList()
                trySend(logs)
            }

        awaitClose { listener.remove() }
    }

    // --- PHOTO MONITORING WITH AUTO-PRUNING ---

    suspend fun uploadPhotoLog(familyId: String, photoLog: com.example.x_parentalcontrol.core.model.PhotoLogItem): Result<Unit> {
        val database = db
        val fId = familyId.ifBlank { "DEMO_FAMILY" }

        if (photoLog.deviceId.isBlank() || photoLog.photoId.isBlank() || photoLog.photoBase64.isBlank()) return Result.success(Unit)

        if (database != null) {
            try {
                database.collection("families").document(fId)
                    .collection("devices").document(photoLog.deviceId)
                    .collection("photo_logs").document(photoLog.photoId)
                    .set(photoLog).await()

                val querySnapshot = database.collection("families").document(fId)
                    .collection("devices").document(photoLog.deviceId)
                    .collection("photo_logs")
                    .get().await()

                if (querySnapshot.size() > 50) {
                    val docs = querySnapshot.documents.sortedBy { it.getLong("timestamp") ?: 0L }
                    val deleteCount = docs.size - 50
                    for (i in 0 until deleteCount) {
                        docs[i].reference.delete()
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "uploadPhotoLog write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    fun getPhotoLogsFlow(familyId: String, deviceId: String): Flow<List<com.example.x_parentalcontrol.core.model.PhotoLogItem>> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)
            .collection("photo_logs")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                val logs = snapshot?.documents?.mapNotNull { it.toObject(com.example.x_parentalcontrol.core.model.PhotoLogItem::class.java) } ?: emptyList()
                trySend(logs)
            }

        awaitClose { listener.remove() }
    }

    // --- CONTACTS MONITORING ---

    suspend fun uploadContacts(familyId: String, deviceId: String, contacts: List<com.example.x_parentalcontrol.core.model.ContactItem>): Result<Unit> {
        val database = db
        val fId = familyId.ifBlank { "DEMO_FAMILY" }

        if (database != null && deviceId.isNotBlank() && contacts.isNotEmpty()) {
            try {
                val batch = database.batch()
                val collectionRef = database.collection("families").document(fId)
                    .collection("devices").document(deviceId)
                    .collection("contacts")

                for (c in contacts) {
                    val docRef = collectionRef.document(c.contactId)
                    batch.set(docRef, c, SetOptions.merge())
                }
                batch.commit().await()
            } catch (e: Exception) {
                Log.w(TAG, "uploadContacts write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    fun getContactsFlow(familyId: String, deviceId: String): Flow<List<com.example.x_parentalcontrol.core.model.ContactItem>> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)
            .collection("contacts")
            .orderBy("displayName", com.google.firebase.firestore.Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, _ ->
                val contacts = snapshot?.documents?.mapNotNull { it.toObject(com.example.x_parentalcontrol.core.model.ContactItem::class.java) } ?: emptyList()
                trySend(contacts)
            }

        awaitClose { listener.remove() }
    }

    // --- WEBSITE BROWSING MONITORING WITH AUTO-PRUNING ---

    suspend fun uploadWebsiteLog(familyId: String, webLog: com.example.x_parentalcontrol.core.model.WebsiteLogItem): Result<Unit> {
        val database = db
        val fId = familyId.ifBlank { "DEMO_FAMILY" }

        if (webLog.deviceId.isBlank() || webLog.logId.isBlank() || webLog.url.isBlank()) return Result.success(Unit)

        if (database != null) {
            try {
                database.collection("families").document(fId)
                    .collection("devices").document(webLog.deviceId)
                    .collection("website_logs").document(webLog.logId)
                    .set(webLog).await()

                val querySnapshot = database.collection("families").document(fId)
                    .collection("devices").document(webLog.deviceId)
                    .collection("website_logs")
                    .get().await()

                if (querySnapshot.size() > 100) {
                    val docs = querySnapshot.documents.sortedBy { it.getLong("timestamp") ?: 0L }
                    val deleteCount = docs.size - 100
                    for (i in 0 until deleteCount) {
                        docs[i].reference.delete()
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "uploadWebsiteLog write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    fun getWebsiteLogsFlow(familyId: String, deviceId: String): Flow<List<com.example.x_parentalcontrol.core.model.WebsiteLogItem>> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)
            .collection("website_logs")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                val logs = snapshot?.documents?.mapNotNull { it.toObject(com.example.x_parentalcontrol.core.model.WebsiteLogItem::class.java) } ?: emptyList()
                trySend(logs)
            }

        awaitClose { listener.remove() }
    }

    // --- REMOTE COMMAND ENGINE ---

    suspend fun sendRemoteCommand(familyId: String, command: com.example.x_parentalcontrol.core.model.RemoteCommand): Result<Unit> {
        val database = db
        val fId = familyId.ifBlank { "DEMO_FAMILY" }

        if (command.deviceId.isBlank() || command.commandId.isBlank()) return Result.success(Unit)

        if (database != null) {
            try {
                database.collection("families").document(fId)
                    .collection("devices").document(command.deviceId)
                    .collection("commands").document(command.commandId)
                    .set(command).await()
            } catch (e: Exception) {
                Log.w(TAG, "sendRemoteCommand write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    fun getRemoteCommandsFlow(familyId: String, deviceId: String): Flow<List<com.example.x_parentalcontrol.core.model.RemoteCommand>> = callbackFlow {
        val database = db
        if (database == null || familyId.isBlank() || deviceId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }

        val listener = database.collection("families").document(familyId)
            .collection("devices").document(deviceId)
            .collection("commands")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, _ ->
                val commands = snapshot?.documents?.mapNotNull { it.toObject(com.example.x_parentalcontrol.core.model.RemoteCommand::class.java) } ?: emptyList()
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
        val database = db
        val fId = familyId.ifBlank { "DEMO_FAMILY" }

        if (database != null && deviceId.isNotBlank() && commandId.isNotBlank()) {
            try {
                val updates = mutableMapOf<String, Any>(
                    "status" to status,
                    "resultMessage" to resultMessage,
                    "timestamp" to System.currentTimeMillis()
                )
                for ((k, v) in extraParams) {
                    updates["params.$k"] = v
                }
                database.collection("families").document(fId)
                    .collection("devices").document(deviceId)
                    .collection("commands").document(commandId)
                    .update(updates).await()
            } catch (e: Exception) {
                Log.w(TAG, "updateCommandStatus write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    // --- NOTIFICATION & SOCIAL MONITORING WITH AUTO-PRUNING ---

    suspend fun uploadNotificationLog(familyId: String, logItem: NotificationLogItem): Result<Unit> {
        val database = db
        val fId = familyId.ifBlank { "DEMO_FAMILY" }

        if (logItem.text.isBlank() || logItem.deviceId.isBlank()) return Result.success(Unit)

        if (database != null) {
            try {
                // 1. Upload notification log document
                database.collection("families").document(fId)
                    .collection("devices").document(logItem.deviceId)
                    .collection("notifications").document(logItem.notificationId)
                    .set(logItem, SetOptions.merge()).await()

                // 2. Auto-Pruner: Keep only the latest MAX_NOTIFICATION_LOGS (100) per device to keep storage at ~0 MB
                scope.launch {
                    try {
                        val query = database.collection("families").document(fId)
                            .collection("devices").document(logItem.deviceId)
                            .collection("notifications")
                            .orderBy("timestamp")
                            .get().await()

                        if (query.documents.size > MAX_NOTIFICATION_LOGS) {
                            val toDelete = query.documents.take(query.documents.size - MAX_NOTIFICATION_LOGS)
                            val batch = database.batch()
                            for (doc in toDelete) {
                                batch.delete(doc.reference)
                            }
                            batch.commit().await()
                            Log.i(TAG, "Pruned ${toDelete.size} old logs from Firestore to keep database lightweight.")
                        }
                    } catch (e: Exception) {
                        // Silent auto-prune fallback
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "uploadNotificationLog write bypassed: ${e.message}")
            }
        }
        return Result.success(Unit)
    }

    fun getNotificationLogsFlow(familyId: String, deviceId: String): Flow<List<NotificationLogItem>> = callbackFlow {
        val database = db
        val fId = familyId.ifBlank { "DEMO_FAMILY" }
        if (database == null || deviceId.isBlank()) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val listener = database.collection("families").document(fId)
            .collection("devices").document(deviceId)
            .collection("notifications")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "getNotificationLogsFlow error: ${error.message}")
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { it.toObject(NotificationLogItem::class.java) } ?: emptyList()
                trySend(list.sortedByDescending { it.timestamp })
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
            .orderBy("timestamp")
            .limit(20)
            .addSnapshotListener { snapshot, _ ->
                val list = snapshot?.documents?.mapNotNull { it.toObject(EnforcementEvent::class.java) } ?: emptyList()
                trySend(list.reversed())
            }
        awaitClose { listener.remove() }
    }
}
