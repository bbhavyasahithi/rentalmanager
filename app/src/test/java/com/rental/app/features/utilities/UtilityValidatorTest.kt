package com.rental.app.features.utilities

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UtilityValidatorTest {
    private val today = LocalDate.parse("2026-12-30")

    @Test fun acceptsMeterAndReadingInputs() {
        assertNull(UtilityValidator.validateMeter("electricity", "Main meter", "8.50"))
        assertNull(UtilityValidator.validateReading("100", "150.5", "2026-12-30", today))
    }

    @Test fun rejectsUnknownUtilityType() {
        assertEquals("Choose electricity or water.", UtilityValidator.validateMeter("gas", "Main", "4"),)
    }

    @Test fun rejectsBlankMeterName() {
        assertEquals("Enter a meter name.", UtilityValidator.validateMeter("water", " ", "4"))
    }

    @Test fun rejectsInvalidOrNonPositiveRate() {
        assertEquals("Enter a valid per-unit rate.", UtilityValidator.validateMeter("water", "Tank", "abc"))
        assertEquals("Rate must be positive with up to four decimal places.", UtilityValidator.validateMeter("water", "Tank", "0"))
    }

    @Test fun rejectsDecreasingReading() {
        assertEquals("Current reading cannot be lower than previous reading.", UtilityValidator.validateReading("50", "49", "2026-12-01", today))
    }

    @Test fun rejectsNegativePreviousReading() {
        assertEquals("Current reading cannot be lower than previous reading.", UtilityValidator.validateReading("-1", "2", "2026-12-01", today))
    }

    @Test fun rejectsTooManyDecimals() {
        assertEquals("Readings can have at most three decimal places.", UtilityValidator.validateReading("1.0001", "2", "2026-12-01", today))
    }

    @Test fun rejectsInvalidAndFutureDates() {
        assertEquals("Enter a valid date (YYYY-MM-DD).", UtilityValidator.validateReading("1", "2", "01-12-2026", today))
        assertEquals("Reading date cannot be in the future.", UtilityValidator.validateReading("1", "2", "2027-01-01", today))
    }
}
