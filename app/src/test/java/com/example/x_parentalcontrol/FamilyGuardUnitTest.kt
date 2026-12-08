package com.example.x_parentalcontrol

import com.example.x_parentalcontrol.core.model.BedtimeSchedule
import com.example.x_parentalcontrol.core.model.DevicePolicy
import com.example.x_parentalcontrol.core.model.NotificationLogItem
import com.example.x_parentalcontrol.core.model.SchoolTimeSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FamilyGuardUnitTest {

    @Test
    fun testDefaultDevicePolicy_hasValidDefaults() {
        val policy = DevicePolicy(deviceId = "test-device-123")
        assertEquals("test-device-123", policy.deviceId)
        assertEquals(1L, policy.version)
        assertEquals(0, policy.dailyLimitMinutes)
        assertTrue(policy.blockedPackages.isEmpty())
        assertFalse(policy.bedtimeSchedule.enabled)
        assertFalse(policy.schoolTimeSchedule.enabled)
    }

    @Test
    fun testBedtimeSchedule_activeHoursCalculation() {
        val bedtime = BedtimeSchedule(
            enabled = true,
            startHour = 21, // 9 PM
            startMinute = 0,
            endHour = 7,   // 7 AM
            endMinute = 0,
            activeDays = listOf(1, 2, 3, 4, 5, 6, 7)
        )
        assertTrue(bedtime.enabled)
        assertEquals(21, bedtime.startHour)
        assertEquals(7, bedtime.endHour)
    }

    @Test
    fun testSchoolTimeSchedule_activeHoursCalculation() {
        val school = SchoolTimeSchedule(
            enabled = true,
            startHour = 8,  // 8 AM
            startMinute = 30,
            endHour = 15,   // 3:30 PM
            endMinute = 30,
            activeDays = listOf(1, 2, 3, 4, 5)
        )
        assertTrue(school.enabled)
        assertEquals(5, school.activeDays.size)
    }

    @Test
    fun testPolicyVersioning_incrementsOnUpdate() {
        val initialPolicy = DevicePolicy(deviceId = "dev-1", version = 1L)
        val updatedPolicy = initialPolicy.copy(
            blockedPackages = listOf("com.example.game"),
            version = initialPolicy.version + 1
        )
        assertEquals(2L, updatedPolicy.version)
        assertEquals(1, updatedPolicy.blockedPackages.size)
    }

    @Test
    fun testPolicyRuleCodec_preservesTokensAndSeparatesActualApps() {
        val codec = com.example.x_parentalcontrol.core.model.PolicyRuleCodec
        val merged = codec.mergeBlockedPackages(
            apps = listOf("com.example.game", "com.zhiliaoapp.musically"),
            domains = listOf("https://www.TikTok.com/watch", "reddit.com"),
            keywords = listOf("Gambling", "casino"),
            devicePaused = true,
            tamperProtected = true
        )

        assertEquals(listOf("com.example.game", "com.zhiliaoapp.musically"), codec.actualBlockedApps(merged))
        assertEquals(listOf("tiktok.com", "reddit.com"), codec.blockedDomains(merged))
        assertEquals(listOf("gambling", "casino"), codec.blockedKeywords(merged))
        assertTrue(codec.isDevicePaused(merged))
        assertTrue(codec.isTamperProtected(merged))
    }

    @Test
    fun testPolicyRuleCodec_websiteDomainAndKeywordMatching() {
        val codec = com.example.x_parentalcontrol.core.model.PolicyRuleCodec
        val domains = listOf("tiktok.com", "example.org")
        val keywords = listOf("casino", "betting")

        assertEquals("tiktok.com", codec.matchesBlockedWebsite("https://m.tiktok.com/@user", "m.tiktok.com", domains, keywords))
        assertEquals("tiktok.com", codec.matchesBlockedWebsite("https://tiktok.com", "tiktok.com", domains, keywords))
        assertEquals("casino", codec.matchesBlockedWebsite("https://best-casino-games.net/play", "best-casino-games.net", domains, keywords))
        assertEquals(null, codec.matchesBlockedWebsite("https://en.wikipedia.org/wiki/Math", "en.wikipedia.org", domains, keywords))
    }

    @Test
    fun testPolicyRuleCodec_bonusTimeAndOvernightSchedule() {
        val codec = com.example.x_parentalcontrol.core.model.PolicyRuleCodec
        val perApp = codec.mergePerAppLimits(
            perAppLimits = mapOf("com.youtube" to 60),
            dateKey = "2026-12-01",
            bonusMinutes = 30
        )
        val policy = DevicePolicy(
            deviceId = "d1",
            dailyLimitMinutes = 120,
            perAppLimitsMinutes = perApp
        )
        assertEquals(mapOf("com.youtube" to 60), codec.actualPerAppLimits(policy.perAppLimitsMinutes))
        assertEquals(30, codec.todayBonusMinutes(policy.perAppLimitsMinutes, "2026-12-01"))
        assertEquals(150, codec.effectiveDailyLimitMinutes(policy, "2026-12-01"))
        assertEquals(120, codec.effectiveDailyLimitMinutes(policy, "2026-12-02"))

        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.DAY_OF_WEEK, java.util.Calendar.TUESDAY)
            set(java.util.Calendar.HOUR_OF_DAY, 23)
            set(java.util.Calendar.MINUTE, 15)
        }
        assertTrue(
            codec.isScheduleActiveNow(
                enabled = true,
                startHour = 21,
                startMinute = 0,
                endHour = 7,
                endMinute = 0,
                activeDays = listOf(1, 2, 3, 4, 5, 6, 7),
                calendar = cal
            )
        )
    }

    @Test
    fun testAppUpdateUrlHelper_versionComparisonAndMandatoryCheck() {
        val helper = com.example.x_parentalcontrol.core.update.AppUpdateUrlHelper
        val config = com.example.x_parentalcontrol.core.model.AppReleaseConfig(
            configId = "latestRelease",
            latestVersionCode = 3L,
            latestVersionName = "1.2",
            apkUrl = "https://drive.google.com/file/d/1AbCdEfGhIjKlMnOpQrStUvWxYz012345/view?usp=sharing",
            forceUpdate = false,
            minSupportedVersionCode = 2L
        )

        assertTrue(helper.isUpdateAvailable(config, 1L))
        assertTrue(helper.isUpdateAvailable(config, 2L))
        assertFalse(helper.isUpdateAvailable(config, 3L))
        assertFalse(helper.isUpdateAvailable(config.copy(apkUrl = ""), 1L))

        assertTrue(helper.isUpdateMandatory(config, 1L))
        assertFalse(helper.isUpdateMandatory(config, 2L))
        assertTrue(helper.isUpdateMandatory(config.copy(forceUpdate = true), 2L))
    }

    @Test
    fun testAppUpdateUrlHelper_googleDriveUrlParsingAndCandidates() {
        val helper = com.example.x_parentalcontrol.core.update.AppUpdateUrlHelper
        val expectedId = "1AbCdEfGhIjKlMnOpQrStUvWxYz012345"

        assertEquals(
            expectedId,
            helper.extractGoogleDriveFileId("https://drive.google.com/file/d/$expectedId/view?usp=sharing")
        )
        assertEquals(
            expectedId,
            helper.extractGoogleDriveFileId("https://drive.google.com/open?id=$expectedId")
        )
        assertEquals(
            expectedId,
            helper.extractGoogleDriveFileId("https://drive.google.com/uc?export=download&id=$expectedId")
        )
        assertEquals(
            expectedId,
            helper.extractGoogleDriveFileId("https://drive.usercontent.google.com/download?id=$expectedId&export=download")
        )

        val candidates = helper.buildCandidateDownloadUrls("https://drive.google.com/file/d/$expectedId/view?usp=drive_link")
        assertTrue(candidates.first().contains("drive.usercontent.google.com/download?id=$expectedId"))
        assertTrue(candidates.any { it.contains("drive.google.com/uc?export=download") })

        val directCandidates = helper.buildCandidateDownloadUrls("https://example.com/releases/app-release.apk")
        assertEquals(listOf("https://example.com/releases/app-release.apk"), directCandidates)
    }

    @Test
    fun testAppUpdateUrlHelper_driveConfirmHtmlAndApkMagicBytes() {
        val helper = com.example.x_parentalcontrol.core.update.AppUpdateUrlHelper
        val sampleHtml = """
            <!doctype html><html><body>
            <form id="download-form" action="https://drive.usercontent.google.com/download" method="get">
                <input type="hidden" name="id" value="1AbCdEfGhIjKlMnOpQrStUvWxYz012345">
                <input type="hidden" name="export" value="download">
                <input type="hidden" name="confirm" value="t">
                <input type="hidden" name="uuid" value="abc-123-xyz">
            </form>
            </body></html>
        """.trimIndent()

        val confirmUrl = helper.extractDriveConfirmDownloadUrl(
            sampleHtml,
            "https://drive.google.com/uc?export=download&id=1AbCdEfGhIjKlMnOpQrStUvWxYz012345"
        )
        assertEquals(
            "https://drive.usercontent.google.com/download?id=1AbCdEfGhIjKlMnOpQrStUvWxYz012345&export=download&confirm=t&uuid=abc-123-xyz",
            confirmUrl
        )

        val validApkHeader = byteArrayOf('P'.code.toByte(), 'K'.code.toByte(), 3, 4, 0, 0)
        assertTrue(helper.isValidApkMagicBytes(validApkHeader, validApkHeader.size))
        assertFalse(helper.isLikelyHtml(validApkHeader, validApkHeader.size, "application/vnd.android.package-archive"))

        val htmlBytes = "<!DOCTYPE html><html>".toByteArray()
        assertFalse(helper.isValidApkMagicBytes(htmlBytes, htmlBytes.size))
        assertTrue(helper.isLikelyHtml(htmlBytes, htmlBytes.size, "text/html; charset=utf-8"))
    }

    @Test
    fun testInstantMessagingAllowlist_excludesCallLogsFromMessagesWithoutFalsePositives() {
        val allowlist = com.example.x_parentalcontrol.core.model.InstantMessagingAllowlist

        // Call notifications & in-chat call bubbles from IM apps must be excluded from Messages
        val callItems = listOf(
            NotificationLogItem(packageName = "com.whatsapp", appName = "WhatsApp", title = "📥 Mom", text = "Incoming voice call"),
            NotificationLogItem(packageName = "com.whatsapp", appName = "WhatsApp", title = "📥 Mom", text = "Missed video call"),
            NotificationLogItem(packageName = "com.facebook.orca", appName = "Messenger", title = "📥 Rahul", text = "Ongoing voice call"),
            NotificationLogItem(packageName = "com.facebook.orca", appName = "Messenger", title = "💬 Chat with: Rahul", text = "Voice call · 2 min"),
            NotificationLogItem(packageName = "com.imo.android.imoim", appName = "imo", title = "📥 Dad", text = "Calling..."),
            NotificationLogItem(packageName = "com.whatsapp", appName = "WhatsApp", title = "📥 Missed voice call", text = "Mom"),
            NotificationLogItem(packageName = "com.whatsapp", appName = "WhatsApp", title = "📥 WhatsApp", text = "2 missed voice calls"),
            NotificationLogItem(packageName = "com.facebook.orca", appName = "Messenger", title = "📥 Messenger", text = "You missed a call from Sara"),
            NotificationLogItem(packageName = "com.whatsapp", appName = "WhatsApp", title = "📥 Mom", text = "Dialing..."),
            NotificationLogItem(packageName = "com.google.android.dialer", appName = "Phone", title = "📥 Mom", text = "Incoming call")
        )
        callItems.forEach { item ->
            assertFalse("Expected call item to be excluded from Messages: $item", allowlist.isAllowedNotificationLog(item))
        }

        // Normal chat messages (even mentioning the word "call") must remain allowed
        val chatItems = listOf(
            NotificationLogItem(packageName = "com.whatsapp", appName = "WhatsApp", title = "📥 Mom", text = "Please call me when you get home"),
            NotificationLogItem(packageName = "com.facebook.orca", appName = "Messenger", title = "📥 Rahul", text = "Did you call dad?"),
            NotificationLogItem(packageName = "com.whatsapp", appName = "WhatsApp", title = "📥 Sara", text = "Can we do a voice call tonight?"),
            NotificationLogItem(packageName = "com.whatsapp", appName = "WhatsApp", title = "📥 Mom", text = "Dad called you earlier about dinner"),
            NotificationLogItem(packageName = "com.google.android.apps.messaging", appName = "SMS Messages", title = "📩 SMS from: +123456", text = "Call me at 5")
        )
        chatItems.forEach { item ->
            assertTrue("Expected chat item to be allowed in Messages: $item", allowlist.isAllowedNotificationLog(item))
        }

        // Call type & duration inference for routing IM calls into call_logs
        assertEquals("MISSED", allowlist.inferCallType("Mom", "Missed video call", null))
        assertEquals("MISSED", allowlist.inferCallType("Mom", "Voice call", "missed_call"))
        assertEquals("REJECTED", allowlist.inferCallType("Mom", "Call declined", null))
        assertEquals("OUTGOING", allowlist.inferCallType("Mom", "Calling...", null))
        assertEquals("OUTGOING", allowlist.inferCallType("Mom", "Dialing...", null))
        assertEquals("INCOMING", allowlist.inferCallType("Mom", "Incoming voice call", "call"))

        assertEquals(135L, allowlist.parseCallDurationSeconds("Voice call · 02:15"))
        assertEquals(3723L, allowlist.parseCallDurationSeconds("Video call 1:02:03"))
        assertEquals(300L, allowlist.parseCallDurationSeconds("Voice call · 5 min"))
    }
}
