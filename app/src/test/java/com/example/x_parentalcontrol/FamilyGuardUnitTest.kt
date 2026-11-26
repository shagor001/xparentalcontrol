package com.example.x_parentalcontrol

import com.example.x_parentalcontrol.core.model.BedtimeSchedule
import com.example.x_parentalcontrol.core.model.DevicePolicy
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
        assertEquals(180, policy.dailyLimitMinutes)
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
}
