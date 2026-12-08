package com.example.x_parentalcontrol.core.subscription

import com.example.x_parentalcontrol.core.model.PhotoLogItem
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

interface PhotoStorageCleaner {
    suspend fun deleteObject(storagePath: String): Boolean
}

object NoOpPhotoStorageCleaner : PhotoStorageCleaner {
    override suspend fun deleteObject(storagePath: String): Boolean = true
}

data class ExistingPhotoRecord(
    val photoId: String,
    val timestamp: Long,
    val storagePath: String = "",
    val sizeBytes: Long = 0L
)

interface RollingPhotoStore {
    suspend fun fetchExistingPhotos(familyId: String, deviceId: String): List<ExistingPhotoRecord>
    suspend fun saveNewPhoto(familyId: String, photo: PhotoLogItem)
    suspend fun verifyPhotoExists(familyId: String, deviceId: String, photoId: String): Boolean
    suspend fun deletePhotoRecord(familyId: String, deviceId: String, photoId: String)
    suspend fun updateGalleryMetadata(
        familyId: String,
        deviceId: String,
        finalCount: Int,
        totalSizeBytes: Long
    )
}

data class RollingPhotoUploadOutcome(
    val uploadedPhotoId: String,
    val deletedPhotoIds: List<String>,
    val finalPhotoCount: Int,
    val totalStorageBytes: Long
)

/**
 * Concurrency-safe rolling photo gallery manager.
 * Guarantees:
 * 1. Serializes simultaneous uploads per device using a Mutex.
 * 2. Uploads & verifies the new photo BEFORE deleting any existing photo.
 * 3. If the new upload or verification fails, existing photos remain untouched.
 * 4. Cleans up both Firestore records and optional Storage objects for overwritten photos.
 * 5. Ensures final count per child device never exceeds maxPhotosPerDevice (5 / 25 / 100).
 */
class RollingPhotoGalleryCoordinator(
    private val store: RollingPhotoStore,
    private val storageCleaner: PhotoStorageCleaner = NoOpPhotoStorageCleaner
) {
    private val deviceMutexes = ConcurrentHashMap<String, Mutex>()

    private fun mutexFor(familyId: String, deviceId: String): Mutex {
        return deviceMutexes.getOrPut("$familyId/$deviceId") { Mutex() }
    }

    suspend fun uploadWithRollingOverwrite(
        familyId: String,
        photoLog: PhotoLogItem,
        maxPhotosPerDevice: Int
    ): Result<RollingPhotoUploadOutcome> {
        if (familyId.isBlank() || photoLog.deviceId.isBlank() || photoLog.photoId.isBlank()) {
            return Result.failure(IllegalArgumentException("Missing familyId, deviceId, or photoId"))
        }
        val safeLimit = maxPhotosPerDevice.coerceAtLeast(1)

        return mutexFor(familyId, photoLog.deviceId).withLock {
            try {
                // 1. Inspect current gallery state before accepting new photo
                val existing = store.fetchExistingPhotos(familyId, photoLog.deviceId)
                    .filter { it.photoId != photoLog.photoId }

                // 2. Upload the new photo FIRST
                store.saveNewPhoto(familyId, photoLog)

                // 3. Verify that the uploaded photo is available before deleting anything
                val verified = store.verifyPhotoExists(familyId, photoLog.deviceId, photoLog.photoId)
                if (!verified) {
                    return@withLock Result.failure(
                        IllegalStateException("Uploaded photo ${photoLog.photoId} could not be verified; existing gallery preserved.")
                    )
                }

                // 4. Identify oldest photo(s) to overwrite if limit is reached/exceeded
                val toDeleteIds = SubscriptionConfig.selectOldestPhotosToOverwriteAfterUpload(
                    existingPhotosExcludingNew = existing.map {
                        PruneTimestampItem(id = it.photoId, timestamp = it.timestamp)
                    },
                    maxPhotosPerDevice = safeLimit
                )

                val existingById = existing.associateBy { it.photoId }
                val deletedIds = mutableListOf<String>()
                for (oldId in toDeleteIds) {
                    val oldRecord = existingById[oldId]
                    if (oldRecord != null && oldRecord.storagePath.isNotBlank()) {
                        storageCleaner.deleteObject(oldRecord.storagePath)
                    }
                    store.deletePhotoRecord(familyId, photoLog.deviceId, oldId)
                    deletedIds.add(oldId)
                }

                // 5. Update metadata (remaining existing + newly uploaded photo)
                val surviving = existing.filter { it.photoId !in deletedIds }
                val finalCount = surviving.size + 1
                val totalBytes = surviving.sumOf { it.sizeBytes.coerceAtLeast(0L) } + photoLog.sizeBytes.coerceAtLeast(0L)
                store.updateGalleryMetadata(familyId, photoLog.deviceId, finalCount, totalBytes)

                Result.success(
                    RollingPhotoUploadOutcome(
                        uploadedPhotoId = photoLog.photoId,
                        deletedPhotoIds = deletedIds,
                        finalPhotoCount = finalCount,
                        totalStorageBytes = totalBytes
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
