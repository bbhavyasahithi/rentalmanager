package com.rental.app.reminders

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RentReminderSchedulerTest {
    @Test
    fun schedulesOnlyFinitePositiveOutstandingAmountsAboveCentThreshold() {
        assertTrue(shouldScheduleRentReminder(0.01))
        assertTrue(shouldScheduleRentReminder(1250.0))

        assertFalse(shouldScheduleRentReminder(0.009))
        assertFalse(shouldScheduleRentReminder(0.0))
        assertFalse(shouldScheduleRentReminder(-10.0))
        assertFalse(shouldScheduleRentReminder(Double.NaN))
        assertFalse(shouldScheduleRentReminder(Double.POSITIVE_INFINITY))
        assertFalse(shouldScheduleRentReminder(Double.NEGATIVE_INFINITY))
    }
}
