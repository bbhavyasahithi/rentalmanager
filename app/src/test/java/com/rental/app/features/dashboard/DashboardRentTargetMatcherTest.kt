package com.rental.app.features.dashboard

import com.rental.app.data.model.RentRecordDto
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardRentTargetMatcherTest {
    private val record = RentRecordDto(
        id = "rent-1",
        tenancyId = "tenancy-1",
        billingMonth = "2026-12-01",
        periodStart = "2026-12-01",
        periodEnd = "2026-12-31",
        rentDue = 12000.0,
        dueDate = "2026-12-05"
    )

    @Test
    fun acceptsExactRentRecordAndTenancy() {
        assertTrue(matchesDashboardRentTarget(record, "rent-1", "tenancy-1", "2026-12-01"))
    }

    @Test
    fun rejectsRentRecordFromDifferentTenancy() {
        assertFalse(matchesDashboardRentTarget(record, "rent-1", "tenancy-2", "2026-12-01"))
    }

    @Test
    fun rejectsMissingRentRecord() {
        assertFalse(matchesDashboardRentTarget(null, "rent-1", "tenancy-1", "2026-12-01"))
    }

    @Test
    fun supportsRecordOnlyTargetWhenTenancyWasNotSupplied() {
        assertTrue(matchesDashboardRentTarget(record, "rent-1", null, "2026-12-01"))
    }

    @Test
    fun rejectsRecordFromDifferentBillingMonth() {
        assertFalse(matchesDashboardRentTarget(record, "rent-1", "tenancy-1", "2027-01-01"))
    }
}
