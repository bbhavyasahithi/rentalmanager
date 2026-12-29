package com.rental.app.features.dashboard

import com.rental.app.data.model.RentRecordDto

/**
 * Confirms that a persisted rent record matches both identifiers supplied by
 * the dashboard before opening its detail context.
 */
fun matchesDashboardRentTarget(
    record: RentRecordDto?,
    expectedRecordId: String,
    expectedTenancyId: String?,
    expectedBillingMonth: String
): Boolean {
    if (record == null || record.id != expectedRecordId) return false
    if (record.billingMonth.take(7) != expectedBillingMonth.take(7)) return false
    return expectedTenancyId == null || record.tenancyId == expectedTenancyId
}
