package com.rental.app.features.rent

import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RentCalculatorTest {
    private fun input(start: String, end: String? = null, rent: String = "12000.00") =
        RentGenerationInput(
            tenancyId = "tenancy-1", landlordId = "landlord-1",
            startDate = LocalDate.parse(start), endDate = end?.let(LocalDate::parse),
            monthlyRent = BigDecimal(rent)
        )

    @Test fun fullMonthUsesAgreedRentAndFifthDueDate() {
        val result = RentCalculator.calculate(input("2026-04-01"), YearMonth.of(2026, 4))!!
        assertEquals(BigDecimal("12000.00"), result.rentDue)
        assertEquals(LocalDate.parse("2026-04-05"), result.dueDate)
        assertEquals(LocalDate.parse("2026-04-01"), result.periodStart)
        assertEquals(LocalDate.parse("2026-04-30"), result.periodEnd)
    }

    @Test fun partialFirstMonthCountsMoveInDayAndMovesDueDateIfAfterFifth() {
        val result = RentCalculator.calculate(input("2026-04-08"), YearMonth.of(2026, 4))!!
        assertEquals(BigDecimal("9200.00"), result.rentDue)
        assertEquals(LocalDate.parse("2026-04-08"), result.dueDate)
    }

    @Test fun partialFinalMonthCountsMoveOutDayAndUsesBoundaryAsDueDate() {
        val result = RentCalculator.calculate(input("2026-04-01", "2026-04-12"), YearMonth.of(2026, 4))!!
        assertEquals(BigDecimal("4800.00"), result.rentDue)
        assertEquals(LocalDate.parse("2026-04-12"), result.dueDate)
    }

    @Test fun sameMonthMoveInAndMoveOutUsesLaterBoundaryForDueDate() {
        val result = RentCalculator.calculate(input("2026-04-08", "2026-04-18"), YearMonth.of(2026, 4))!!
        assertEquals(BigDecimal("4400.00"), result.rentDue)
        assertEquals(LocalDate.parse("2026-04-18"), result.dueDate)
    }

    @Test fun boundaryOnOrBeforeFifthKeepsFifthAsDueDate() {
        val result = RentCalculator.calculate(input("2026-04-03"), YearMonth.of(2026, 4))!!
        assertEquals(LocalDate.parse("2026-04-05"), result.dueDate)
    }

    @Test fun leapFebruaryUsesTwentyNineDays() {
        val result = RentCalculator.calculate(input("2024-02-15", rent = "2900"), YearMonth.of(2024, 2))!!
        assertEquals(BigDecimal("1500.00"), result.rentDue)
        assertEquals(29, result.periodEnd.dayOfMonth)
    }

    @Test fun tenancyOutsideBillingMonthDoesNotGenerateRecord() {
        assertNull(RentCalculator.calculate(input("2026-05-01"), YearMonth.of(2026, 4)))
        assertNull(RentCalculator.calculate(input("2026-03-01", "2026-03-31"), YearMonth.of(2026, 4)))
    }

    @Test fun finalAmountRoundsToTwoDecimalPlaces() {
        val result = RentCalculator.calculate(input("2026-04-02", rent = "1000"), YearMonth.of(2026, 4))!!
        assertEquals(BigDecimal("966.67"), result.rentDue)
    }
}
