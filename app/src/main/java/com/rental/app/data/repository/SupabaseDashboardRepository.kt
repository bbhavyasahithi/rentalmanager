package com.rental.app.data.repository

import com.rental.app.data.model.DashboardSummaryDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseDashboardRepository(private val client: SupabaseClient) : DashboardRepository {
    override suspend fun getSummary(billingMonth: String, propertyId: String?): DashboardSummaryDto {
        check(client.auth.currentUserOrNull() != null) { "Please sign in again." }
        return client.postgrest.rpc("get_dashboard_summary", buildJsonObject {
            put("p_billing_month", billingMonth)
            put("p_property_id", propertyId)
        }).decodeAs<DashboardSummaryDto>()
    }
}
