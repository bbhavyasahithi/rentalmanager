package com.rental.app.data.repository

import com.rental.app.data.model.DashboardSummaryDto

interface DashboardRepository {
    suspend fun getSummary(billingMonth: String, propertyId: String?): DashboardSummaryDto
}
