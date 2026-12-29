package com.rental.app.features.tenancies

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TenancyInputValidatorTest {
    private val valid = TenancyFormValues(
        tenantId = "tenant-1",
        propertyId = "property-1",
        roomId = "room-1",
        startDate = "2026-12-01",
        endDate = "",
        monthlyRent = "12500"
    )

    @Test fun acceptsOpenEndedTenancy() {
        assertNull(TenancyInputValidator.validate(valid, LocalDate.parse("2026-12-29")))
    }

    @Test fun rejectsMoveOutBeforeMoveIn() {
        assertEquals(
            "Move-out date cannot be before move-in date.",
            TenancyInputValidator.validate(valid.copy(endDate = "2026-11-30"))
        )
    }

    @Test fun rejectsInvalidDatesAndNonPositiveRent() {
        assertEquals("Enter a valid move-in date (YYYY-MM-DD).", TenancyInputValidator.validate(valid.copy(startDate = "01-12-2026")))
        assertEquals("Monthly rent must be greater than zero.", TenancyInputValidator.validate(valid.copy(monthlyRent = "0")))
    }

    @Test fun rejectsRentWithMoreThanTwoDecimalPlaces() {
        assertEquals("Monthly rent can have at most two decimal places.", TenancyInputValidator.validate(valid.copy(monthlyRent = "100.999")))
    }
}
