package com.example

import com.example.data.DateKeys
import com.example.data.HealthVitalsSnapshot
import com.example.data.MotivationPrefsState
import com.example.data.RecoveryTimelineCatalog
import com.example.data.UserGender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmokeFreeLogicTest {

    @Test
    fun `recovery milestones unlock progressively and complete at 10 years`() {
        val zeroProgress = RecoveryTimelineCatalog.evaluate(0L)
        assertEquals(12, zeroProgress.size)
        assertTrue(zeroProgress.none { it.unlocked })
        assertEquals(0, RecoveryTimelineCatalog.overallRecoveryPercent(zeroProgress))

        val oneDayMs = 24L * 3_600_000L
        val oneDayProgress = RecoveryTimelineCatalog.evaluate(oneDayMs)
        val unlockedAtOneDay = oneDayProgress.count { it.unlocked }
        assertTrue("Expected at least 3 milestones unlocked after 24h", unlockedAtOneDay >= 3)

        val tenYearsMs = 3650L * 86_400_000L
        val fullProgress = RecoveryTimelineCatalog.evaluate(tenYearsMs)
        assertTrue(fullProgress.all { it.unlocked })
        assertEquals(100, RecoveryTimelineCatalog.overallRecoveryPercent(fullProgress))
    }

    @Test
    fun `bmi calculation handles valid and invalid height or weight`() {
        val valid = MotivationPrefsState(
            userGender = UserGender.MALE,
            userAge = 32,
            heightCm = 180.0,
            weightKg = 81.0
        )
        val bmi = valid.bmiValue
        assertNotNull(bmi)
        assertEquals(25.0, bmi!!, 0.01)

        val missingWeight = MotivationPrefsState(heightCm = 180.0, weightKg = null)
        assertNull(missingWeight.bmiValue)

        val outOfRange = MotivationPrefsState(heightCm = 10.0, weightKg = 70.0)
        assertNull(outOfRange.bmiValue)
    }

    @Test
    fun `date key validation rejects invalid formats`() {
        assertTrue(DateKeys.isValid("2026-12-16"))
        assertFalse(DateKeys.isValid("16-12-2026"))
        assertFalse(DateKeys.isValid("2026/12/16"))
        assertFalse(DateKeys.isValid(""))
    }

    @Test
    fun `health vitals snapshot preserves defaults cleanly`() {
        val empty = HealthVitalsSnapshot()
        assertNull(empty.heightCm)
        assertNull(empty.restingHeartRateBpm)
        assertEquals(6, empty.totalPermissionsCount)
    }
}
