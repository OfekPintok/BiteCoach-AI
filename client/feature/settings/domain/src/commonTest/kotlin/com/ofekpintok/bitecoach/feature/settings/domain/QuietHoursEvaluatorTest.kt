package com.ofekpintok.bitecoach.feature.settings.domain

import com.ofekpintok.bitecoach.feature.settings.api.QuietHours
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QuietHoursEvaluatorTest {

    private val evaluator = QuietHoursEvaluator()

    @Test
    fun `isValidTimeFormat validates correct 24h format and rejects invalid`() {
        assertTrue(evaluator.isValidTimeFormat("00:00"))
        assertTrue(evaluator.isValidTimeFormat("22:00"))
        assertTrue(evaluator.isValidTimeFormat("08:59"))
        assertTrue(evaluator.isValidTimeFormat("23:59"))

        assertFalse(evaluator.isValidTimeFormat("24:00"))
        assertFalse(evaluator.isValidTimeFormat("12:60"))
        assertFalse(evaluator.isValidTimeFormat("8:00"))
        assertFalse(evaluator.isValidTimeFormat("invalid"))
        assertFalse(evaluator.isValidTimeFormat(""))
    }

    @Test
    fun `isQuietTime correctly handles overnight quiet window`() {
        val overnight = QuietHours(startTime = "22:00", endTime = "08:00")

        // In quiet window
        assertTrue(evaluator.isQuietTime(overnight, hour = 22, minute = 0))
        assertTrue(evaluator.isQuietTime(overnight, hour = 23, minute = 30))
        assertTrue(evaluator.isQuietTime(overnight, hour = 0, minute = 0))
        assertTrue(evaluator.isQuietTime(overnight, hour = 7, minute = 59))

        // Outside quiet window
        assertFalse(evaluator.isQuietTime(overnight, hour = 8, minute = 0))
        assertFalse(evaluator.isQuietTime(overnight, hour = 12, minute = 30))
        assertFalse(evaluator.isQuietTime(overnight, hour = 21, minute = 59))
    }

    @Test
    fun `isQuietTime correctly handles same-day quiet window`() {
        val sameDay = QuietHours(startTime = "13:00", endTime = "15:00")

        assertTrue(evaluator.isQuietTime(sameDay, hour = 13, minute = 0))
        assertTrue(evaluator.isQuietTime(sameDay, hour = 14, minute = 15))

        assertFalse(evaluator.isQuietTime(sameDay, hour = 12, minute = 59))
        assertFalse(evaluator.isQuietTime(sameDay, hour = 15, minute = 0))
    }
}
