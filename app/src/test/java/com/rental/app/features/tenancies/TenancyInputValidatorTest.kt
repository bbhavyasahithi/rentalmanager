package com.rental.app.features.tenancies

import com.rental.app.data.model.RoomDto
import com.rental.app.data.model.TenancyDto
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TenancyInputValidatorTest {
    private val valid = TenancyFormValues("tenant-1", "property-1", "room-1", "2026-12-01", "", "12500")

    @Test fun acceptsOpenEndedTenancy() {
        assertNull(TenancyInputValidator.validate(valid, LocalDate.parse("2026-12-29")))
    }

    @Test fun rejectsMoveOutBeforeMoveIn() {
        assertEquals("Move-out date cannot be before move-in date.", TenancyInputValidator.validate(valid.copy(endDate = "2026-11-30")))
    }

    @Test fun rejectsInvalidDatesAndNonPositiveRent() {
        assertEquals("Enter a valid move-in date (YYYY-MM-DD).", TenancyInputValidator.validate(valid.copy(startDate = "01-12-2026")))
        assertEquals("Monthly rent must be greater than zero.", TenancyInputValidator.validate(valid.copy(monthlyRent = "0")))
    }

    @Test fun rejectsRentWithMoreThanTwoDecimalPlaces() {
        assertEquals("Monthly rent can have at most two decimal places.", TenancyInputValidator.validate(valid.copy(monthlyRent = "100.999")))
    }

    @Test fun rejectsRentBeyondDatabaseNumericPrecision() {
        assertEquals(
            "Monthly rent cannot exceed 9,999,999,999.99.",
            TenancyInputValidator.validate(valid.copy(monthlyRent = "10000000000"))
        )
        assertNull(TenancyInputValidator.validate(valid.copy(monthlyRent = "9999999999.99")))
    }

    @Test fun roomIsOccupiedOnInclusiveMoveOutDate() {
        val room = RoomDto(id = "room-1", propertyId = "property-1", landlordId = "owner", roomNumber = "101")
        val tenancy = TenancyDto(
            id = "tenancy-1", landlordId = "owner", tenantId = "tenant-1",
            propertyId = "property-1", roomId = "room-1", startDate = "2026-12-01",
            endDate = "2026-12-10", monthlyRent = 10000.0
        )
        assertEquals(RoomOccupancyStatus.OCCUPIED, RoomOccupancyCalculator.calculate(listOf(room), listOf(tenancy), LocalDate.parse("2026-12-10")).single().status)
        assertEquals(RoomOccupancyStatus.VACANT, RoomOccupancyCalculator.calculate(listOf(room), listOf(tenancy), LocalDate.parse("2026-12-11")).single().status)
    }

    @Test fun futureTenancyIsScheduledNotOccupied() {
        val room = RoomDto(id = "room-1", propertyId = "property-1", landlordId = "owner", roomNumber = "101")
        val future = TenancyDto(
            id = "tenancy-2", landlordId = "owner", tenantId = "tenant-1",
            propertyId = "property-1", roomId = "room-1", startDate = "2027-01-05",
            endDate = null, monthlyRent = 10000.0
        )
        assertEquals(RoomOccupancyStatus.SCHEDULED, RoomOccupancyCalculator.calculate(listOf(room), listOf(future), LocalDate.parse("2026-12-29")).single().status)
    }

    @Test fun expiredTenancyDoesNotOccupyRoom() {
        val room = RoomDto(id = "room-1", propertyId = "property-1", landlordId = "owner", roomNumber = "101")
        val old = TenancyDto(
            id = "tenancy-3", landlordId = "owner", tenantId = "tenant-1",
            propertyId = "property-1", roomId = "room-1", startDate = "2026-11-01",
            endDate = "2026-11-30", monthlyRent = 10000.0
        )
        assertEquals(RoomOccupancyStatus.VACANT, RoomOccupancyCalculator.calculate(listOf(room), listOf(old), LocalDate.parse("2026-12-01")).single().status)
    }
}
