package com.rental.app.time

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * RentalManager business dates are defined in India Standard Time, independent
 * of the device timezone. Persisted billing dates remain LocalDate values.
 */
object BusinessClock {
    const val ZONE_ID = "Asia/Kolkata"
    val zone: ZoneId = ZoneId.of(ZONE_ID)

    fun today(clock: Clock = Clock.system(zone)): LocalDate =
        LocalDate.now(clock.withZone(zone))

    fun currentMonth(clock: Clock = Clock.system(zone)): YearMonth =
        YearMonth.now(clock.withZone(zone))

    fun atNineAm(date: LocalDate): Instant =
        date.atTime(9, 0).atZone(zone).toInstant()
}
