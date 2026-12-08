package com.example.x_parentalcontrol.core.subscription

import com.example.x_parentalcontrol.core.model.Family
import com.example.x_parentalcontrol.core.model.FamilySubscriptionOverrides
import com.example.x_parentalcontrol.core.model.PhotoLogItem
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class SubscriptionSystemTest {

    @Test
    fun whatsappOrderHelper_defaultBusinessLink_isConfigured() {
        assertEquals("https://wa.me/message/7VR6NIZOVSE4C1", WhatsAppOrderHelper.DEFAULT_BUSINESS_LINK)
    }

    @Test
    fun officialPlanDefaults_matchExactSpecifications() {
        val free = SubscriptionConfig.DEFAULT_FREE_PLAN
        assertEquals(0, free.monthlyPriceBdt)
        assertEquals(1, free.maxChildDevices)
        assertEquals(10, free.maxCallLogRecords)
        assertEquals(50, free.maxSocialNotificationRecords)
        assertEquals(10, free.maxBrowserHistoryRecords)
        assertEquals(5, free.maxPhotosPerDevice)
        assertEquals(5, free.dailyRemoteActionQuota)
        assertEquals(listOf(60, 120, 240, 480, 720), free.allowedSyncIntervalsMinutes)
        assertEquals(240, free.defaultSyncIntervalMinutes)
        assertEquals(0, free.historyRetentionDays)
        assertFalse(free.ambientAudioEnabled)

        val pro = SubscriptionConfig.DEFAULT_PRO_PLAN
        assertEquals(99, pro.monthlyPriceBdt)
        assertEquals(1, pro.maxChildDevices)
        assertEquals(100, pro.maxCallLogRecords)
        assertEquals(250, pro.maxSocialNotificationRecords)
        assertEquals(100, pro.maxBrowserHistoryRecords)
        assertEquals(25, pro.maxPhotosPerDevice)
        assertEquals(30, pro.dailyRemoteActionQuota)
        assertEquals(listOf(15, 30, 60), pro.allowedSyncIntervalsMinutes)
        assertEquals(30, pro.historyRetentionDays)
        assertTrue(pro.ambientAudioEnabled)
        assertEquals(30, pro.maxAmbientAudioSeconds)

        val vip = SubscriptionConfig.DEFAULT_VIP_PLAN
        assertEquals(199, vip.monthlyPriceBdt)
        assertEquals(3, vip.maxChildDevices)
        assertEquals(0, vip.maxCallLogRecords)
        assertEquals(0, vip.maxSocialNotificationRecords)
        assertEquals(0, vip.maxBrowserHistoryRecords)
        assertEquals(100, vip.maxPhotosPerDevice)
        assertEquals(100, vip.dailyRemoteActionQuota)
        assertEquals(listOf(5, 15, 30), vip.allowedSyncIntervalsMinutes)
        assertEquals(90, vip.historyRetentionDays)
        assertTrue(vip.ambientAudioEnabled)
        assertEquals(120, vip.maxAmbientAudioSeconds)
        assertTrue(vip.prioritySupportEnabled)
    }

    @Test
    fun deviceCaps_enforcedAcrossFreeProVipAndExpired() {
        val now = 1_750_000_000_000L
        val freeFamily = Family(familyId = "f1", accountStatus = "APPROVED", subscriptionTier = "FREE")
        val proFamily = Family(familyId = "f2", accountStatus = "APPROVED", subscriptionTier = "PRO", subscriptionExpiresAt = now + 86_400_000L)
        val vipFamily = Family(familyId = "f3", accountStatus = "APPROVED", subscriptionTier = "VIP", subscriptionExpiresAt = now + 86_400_000L)
        val expiredVip = vipFamily.copy(subscriptionExpiresAt = now - 10_000L)

        assertTrue(SubscriptionConfig.canPairMoreDevices(freeFamily, 0, nowMs = now))
        assertFalse(SubscriptionConfig.canPairMoreDevices(freeFamily, 1, nowMs = now))

        assertTrue(SubscriptionConfig.canPairMoreDevices(proFamily, 0, nowMs = now))
        assertFalse(SubscriptionConfig.canPairMoreDevices(proFamily, 1, nowMs = now))

        assertTrue(SubscriptionConfig.canPairMoreDevices(vipFamily, 2, nowMs = now))
        assertFalse(SubscriptionConfig.canPairMoreDevices(vipFamily, 3, nowMs = now))

        // Expired VIP immediately drops back to FREE cap (1 device)
        assertTrue(SubscriptionConfig.canPairMoreDevices(expiredVip, 0, nowMs = now))
        assertFalse(SubscriptionConfig.canPairMoreDevices(expiredVip, 1, nowMs = now))
    }

    @Test
    fun dynamicRemoteTemplates_andPerFamilyOverrides_takePriorityWithoutAppRelease() {
        val now = 1_750_000_000_000L
        val customProTemplate = SubscriptionConfig.DEFAULT_PRO_PLAN.copy(
            dailyRemoteActionQuota = 45,
            maxPhotosPerDevice = 40
        )
        val remotePlans = SubscriptionConfig.DEFAULT_PLANS + (SubscriptionConfig.PLAN_PRO to customProTemplate)

        val family = Family(
            familyId = "f_custom",
            accountStatus = "APPROVED",
            subscriptionTier = "PRO",
            subscriptionExpiresAt = now + 86_400_000L,
            customOverrides = FamilySubscriptionOverrides(
                maxChildDevices = 2,
                dailyRemoteActionQuota = 60,
                allowedSyncIntervalsMinutes = listOf(10, 20)
            )
        )

        val policy = SubscriptionConfig.resolveEffectivePolicy(family, remotePlans, now)
        assertEquals(2, policy.maxChildDevices)
        assertEquals(60, policy.dailyRemoteActionQuota) // Per-family override wins
        assertEquals(40, policy.maxPhotosPerDevice) // Remote template wins over default 25
        assertEquals(listOf(10, 20), policy.allowedSyncIntervalsMinutes)
        assertTrue(policy.hasCustomOverrides)
    }

    @Test
    fun remoteCommandQuota_midnightResetAndFeatureGating_workAccurately() {
        val dhakaZone = SubscriptionConfig.safeZoneId("Asia/Dhaka")
        val beforeMidnight = ZonedDateTime.of(2026, 6, 15, 23, 55, 0, 0, dhakaZone).toInstant().toEpochMilli()
        val afterMidnight = ZonedDateTime.of(2026, 6, 16, 0, 5, 0, 0, dhakaZone).toInstant().toEpochMilli()

        val keyBefore = SubscriptionConfig.dateKeyForTimezone("Asia/Dhaka", beforeMidnight)
        val keyAfter = SubscriptionConfig.dateKeyForTimezone("Asia/Dhaka", afterMidnight)
        assertEquals("2026-06-15", keyBefore)
        assertEquals("2026-06-16", keyAfter)
        assertEquals(TimeUnit.MINUTES.toMillis(5), SubscriptionConfig.millisUntilMidnight("Asia/Dhaka", beforeMidnight))

        val exhaustedFree = Family(
            familyId = "f_free",
            accountStatus = "APPROVED",
            subscriptionTier = "FREE",
            timezoneId = "Asia/Dhaka",
            dailyActionDateKey = keyBefore,
            dailyActionCount = 5
        )

        // Blocked on same day
        val blockedRing = SubscriptionConfig.canSendRemoteCommand(exhaustedFree, "RING_PHONE", nowMs = beforeMidnight)
        assertTrue(blockedRing is RemoteActionGateResult.Blocked)
        assertTrue((blockedRing as RemoteActionGateResult.Blocked).upgradeRecommended)

        // SET_PRUNE_INTERVAL is exempt from quota
        val syncAllowed = SubscriptionConfig.canSendRemoteCommand(exhaustedFree, "SET_PRUNE_INTERVAL", nowMs = beforeMidnight)
        assertTrue(syncAllowed is RemoteActionGateResult.Allowed)

        // Resets automatically after midnight in family's timezone
        val resetAllowed = SubscriptionConfig.canSendRemoteCommand(exhaustedFree, "RING_PHONE", nowMs = afterMidnight)
        assertTrue(resetAllowed is RemoteActionGateResult.Allowed)

        // Ambient audio blocked on FREE, allowed on PRO
        val audioBlockedFree = SubscriptionConfig.canSendRemoteCommand(
            exhaustedFree.copy(dailyActionCount = 0),
            "RECORD_AUDIO",
            nowMs = beforeMidnight
        )
        assertTrue(audioBlockedFree is RemoteActionGateResult.Blocked)

        val proFamily = exhaustedFree.copy(
            subscriptionTier = "PRO",
            subscriptionExpiresAt = beforeMidnight + 86_400_000L,
            dailyActionCount = 5
        )
        val audioAllowedPro = SubscriptionConfig.canSendRemoteCommand(proFamily, "RECORD_AUDIO", nowMs = beforeMidnight)
        assertTrue(audioAllowedPro is RemoteActionGateResult.Allowed)
    }

    @Test
    fun syncIntervalSanitization_fallsBackToPlanDefaultOnDowngrade() {
        val vipPolicy = SubscriptionConfig.resolveEffectivePolicy(
            Family(accountStatus = "APPROVED", subscriptionTier = "VIP", subscriptionExpiresAt = Long.MAX_VALUE)
        )
        val freePolicy = SubscriptionConfig.resolveEffectivePolicy(
            Family(accountStatus = "APPROVED", subscriptionTier = "FREE")
        )

        assertEquals(5, SubscriptionConfig.sanitizeSyncInterval(5, vipPolicy))
        // Downgraded from VIP (5m) to FREE -> automatically snaps to FREE default (240m = 4h)
        assertEquals(240, SubscriptionConfig.sanitizeSyncInterval(5, freePolicy))
        assertEquals(120, SubscriptionConfig.sanitizeSyncInterval(120, freePolicy))
    }

    @Test
    fun pruningSelector_appliesCountRetentionAndSmsBucketRules() {
        val now = 1_800_000_000_000L
        val dayMs = TimeUnit.DAYS.toMillis(1)

        // FREE Call logs: keep latest 10 out of 15
        val calls = (1..15).map { idx ->
            PruneTimestampItem(id = "c$idx", timestamp = now - (15 - idx) * 1000L)
        }
        val toDeleteFreeCalls = SubscriptionConfig.selectIdsToPrune(calls, maxKeepCount = 10, retentionDays = 0, nowMs = now)
        assertEquals(listOf("c1", "c2", "c3", "c4", "c5"), toDeleteFreeCalls.sorted())

        // PRO Activity records: keep latest 100 AND drop records older than 30 days
        val proWebs = listOf(
            PruneTimestampItem(id = "w_expired", timestamp = now - 35 * dayMs),
            PruneTimestampItem(id = "w_recent_1", timestamp = now - 2 * dayMs),
            PruneTimestampItem(id = "w_recent_2", timestamp = now - 1 * dayMs)
        )
        val toDeleteProWebs = SubscriptionConfig.selectIdsToPrune(proWebs, maxKeepCount = 100, retentionDays = 30, nowMs = now)
        assertEquals(listOf("w_expired"), toDeleteProWebs)

        // VIP 90-day retention-only (maxKeepCount = 0)
        val vipNotifs = (1..120).map { idx ->
            PruneTimestampItem(id = "n$idx", timestamp = now - 10 * dayMs + idx * 1000L)
        } + PruneTimestampItem(id = "n_old", timestamp = now - 95 * dayMs)
        val toDeleteVipNotifs = SubscriptionConfig.selectIdsToPrune(vipNotifs, maxKeepCount = 0, retentionDays = 90, nowMs = now)
        assertEquals(listOf("n_old"), toDeleteVipNotifs)

        // Separate SMS bucket: pruning social logs beyond 2 does NOT delete older SMS records within the SMS bucket
        val mixedNotifs = listOf(
            PruneTimestampItem(id = "social1", timestamp = now - 3000, isSms = false),
            PruneTimestampItem(id = "social2", timestamp = now - 2000, isSms = false),
            PruneTimestampItem(id = "social3", timestamp = now - 1000, isSms = false),
            PruneTimestampItem(id = "sms1", timestamp = now - 9000, isSms = true),
            PruneTimestampItem(id = "sms2", timestamp = now - 8000, isSms = true),
            PruneTimestampItem(id = "sms3", timestamp = now - 7000, isSms = true)
        )
        val toDeleteMixed = SubscriptionConfig.selectIdsToPrune(
            mixedNotifs,
            maxKeepCount = 2,
            retentionDays = 0,
            nowMs = now,
            separateSmsBucket = true
        )
        assertEquals(setOf("social1", "sms1"), toDeleteMixed.toSet())
    }

    @Test
    fun isSmsNotificationRecord_identifiesAllSupportedSmsPackagesAndLabels() {
        assertTrue(SubscriptionConfig.isSmsNotificationRecord("com.android.mms.sms", "Messages"))
        assertTrue(SubscriptionConfig.isSmsNotificationRecord("com.google.android.apps.messaging", "Messages"))
        assertTrue(SubscriptionConfig.isSmsNotificationRecord("com.samsung.android.messaging", "Samsung Messages"))
        assertTrue(SubscriptionConfig.isSmsNotificationRecord("com.android.mms", "Messaging"))
        assertTrue(SubscriptionConfig.isSmsNotificationRecord("COM.GOOGLE.ANDROID.APPS.MESSAGING ", null))
        assertTrue(SubscriptionConfig.isSmsNotificationRecord("com.oem.custom.sms", "SMS Messages"))
        assertTrue(SubscriptionConfig.isSmsNotificationRecord(null, "sms messages"))

        assertFalse(SubscriptionConfig.isSmsNotificationRecord("com.whatsapp", "WhatsApp"))
        assertFalse(SubscriptionConfig.isSmsNotificationRecord("com.instagram.android", "Instagram"))
        assertFalse(SubscriptionConfig.isSmsNotificationRecord(null, null))
    }

    @Test
    fun rollingPhotoGallery_overwritesOldestAfterVerificationAndPreservesOnFailure() = runBlocking {
        val store = FakeRollingPhotoStore()
        val cleaner = RecordingStorageCleaner()
        val coordinator = RollingPhotoGalleryCoordinator(store, cleaner)

        // Seed 5 photos (FREE cap)
        for (i in 1..5) {
            val res = coordinator.uploadWithRollingOverwrite(
                familyId = "fam1",
                photoLog = PhotoLogItem(
                    photoId = "p$i",
                    deviceId = "dev1",
                    photoBase64 = "data:$i",
                    storagePath = "families/fam1/dev1/p$i.jpg",
                    sizeBytes = 1000L,
                    timestamp = i * 1000L
                ),
                maxPhotosPerDevice = 5
            )
            assertTrue(res.isSuccess)
            assertTrue(res.getOrThrow().deletedPhotoIds.isEmpty())
        }
        assertEquals(5, store.photos.size)

        // 6th photo: uploads + verifies first, then deletes oldest (p1) + cleans Storage
        val sixth = coordinator.uploadWithRollingOverwrite(
            familyId = "fam1",
            photoLog = PhotoLogItem(
                photoId = "p6",
                deviceId = "dev1",
                photoBase64 = "data:6",
                storagePath = "families/fam1/dev1/p6.jpg",
                sizeBytes = 1200L,
                timestamp = 6000L
            ),
            maxPhotosPerDevice = 5
        )
        assertTrue(sixth.isSuccess)
        val outcome6 = sixth.getOrThrow()
        assertEquals(listOf("p1"), outcome6.deletedPhotoIds)
        assertEquals(5, outcome6.finalPhotoCount)
        assertEquals(5200L, outcome6.totalStorageBytes)
        assertEquals(listOf("families/fam1/dev1/p1.jpg"), cleaner.deletedPaths)
        assertFalse(store.photos.any { it.photoId == "p1" })
        assertTrue(store.photos.any { it.photoId == "p6" })

        // Simulated upload failure -> existing 5 photos MUST remain untouched
        store.failSave = true
        val failedUpload = coordinator.uploadWithRollingOverwrite(
            familyId = "fam1",
            photoLog = PhotoLogItem(photoId = "p7", deviceId = "dev1", photoBase64 = "data:7", timestamp = 7000L),
            maxPhotosPerDevice = 5
        )
        assertTrue(failedUpload.isFailure)
        assertEquals(5, store.photos.size)
        assertTrue(store.photos.any { it.photoId == "p2" })
        store.failSave = false

        // Simulated verification failure -> existing photos MUST remain untouched
        store.failVerify = true
        val failedVerify = coordinator.uploadWithRollingOverwrite(
            familyId = "fam1",
            photoLog = PhotoLogItem(photoId = "p8", deviceId = "dev1", photoBase64 = "data:8", timestamp = 8000L),
            maxPhotosPerDevice = 5
        )
        assertTrue(failedVerify.isFailure)
        assertTrue(store.photos.any { it.photoId == "p2" })
        store.failVerify = false
    }

    @Test
    fun rollingPhotoGallery_concurrentUploads_neverExceedPlanLimit() = runBlocking {
        val store = FakeRollingPhotoStore(artificialDelayMs = 10L)
        val cleaner = RecordingStorageCleaner()
        val coordinator = RollingPhotoGalleryCoordinator(store, cleaner)

        val jobs = (1..12).map { idx ->
            async {
                coordinator.uploadWithRollingOverwrite(
                    familyId = "fam_concurrent",
                    photoLog = PhotoLogItem(
                        photoId = "c$idx",
                        deviceId = "dev_concurrent",
                        photoBase64 = "img:$idx",
                        storagePath = "photos/c$idx.jpg",
                        sizeBytes = 500L,
                        timestamp = idx * 100L
                    ),
                    maxPhotosPerDevice = 5
                )
            }
        }
        val results = jobs.awaitAll()
        assertTrue(results.all { it.isSuccess })
        assertEquals(5, store.photos.size)
        assertEquals(5, store.lastMetadataCount)
        assertEquals(7, cleaner.deletedPaths.size)
    }

    private class RecordingStorageCleaner : PhotoStorageCleaner {
        val deletedPaths = mutableListOf<String>()
        override suspend fun deleteObject(storagePath: String): Boolean {
            deletedPaths.add(storagePath)
            return true
        }
    }

    private class FakeRollingPhotoStore(
        private val artificialDelayMs: Long = 0L
    ) : RollingPhotoStore {
        val photos = mutableListOf<PhotoLogItem>()
        var failSave = false
        var failVerify = false
        var lastMetadataCount = 0

        override suspend fun fetchExistingPhotos(familyId: String, deviceId: String): List<ExistingPhotoRecord> {
            if (artificialDelayMs > 0) delay(timeMillis = artificialDelayMs)
            return photos
                .filter { it.deviceId == deviceId }
                .sortedBy { it.timestamp }
                .map { ExistingPhotoRecord(it.photoId, it.timestamp, it.storagePath, it.sizeBytes) }
        }

        override suspend fun saveNewPhoto(familyId: String, photo: PhotoLogItem) {
            if (artificialDelayMs > 0) delay(timeMillis = artificialDelayMs)
            if (failSave) throw IllegalStateException("Simulated network failure")
            photos.removeAll { it.photoId == photo.photoId }
            photos.add(photo)
        }

        override suspend fun verifyPhotoExists(familyId: String, deviceId: String, photoId: String): Boolean {
            if (failVerify) return false
            return photos.any { it.deviceId == deviceId && it.photoId == photoId && it.photoBase64.isNotBlank() }
        }

        override suspend fun deletePhotoRecord(familyId: String, deviceId: String, photoId: String) {
            photos.removeAll { it.deviceId == deviceId && it.photoId == photoId }
        }

        override suspend fun updateGalleryMetadata(familyId: String, deviceId: String, finalCount: Int, totalSizeBytes: Long) {
            lastMetadataCount = finalCount
        }
    }
}
