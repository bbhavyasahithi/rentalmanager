package com.rental.app.time

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class BusinessClockTest {
    @Test fun dateUsesIndiaBusinessDayEvenWhenInstantIsPreviousUtcDate() {
        val clock = Clock.fixed(Instant.parse("2026-12-31T19:00:00Z"), ZoneOffset.UTC)
        assertEquals(LocalDate.of(2027, 1, 1), BusinessClock.today(clock))
    }

    @Test fun monthUsesIndiaBusinessMonthAtUtcBoundary() {
        val clock = Clock.fixed(Instant.parse("2026-12-31T19:00:00Z"), ZoneOffset.UTC)
        assertEquals("2027-01", BusinessClock.currentMonth(clock).toString())
    }

    @Test fun reminderAtNineUsesIndiaStandardTime() {
        val instant = BusinessClock.atNineAm(LocalDate.of(2027, 1, 1))
        assertEquals(Instant.parse("2027-01-01T03:30:00Z"), instant)
    }
}
