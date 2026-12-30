package com.rental.app.data.repository

import com.rental.app.data.model.SecurityDepositDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.filter.eq
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseSecurityDepositRepository(
    private val client: SupabaseClient
) : SecurityDepositRepository {
    private fun requireSession() {
        check(client.auth.currentUserOrNull() != null) { "Please sign in again." }
    }

    override suspend fun getTransactions(tenancyId: String): List<SecurityDepositDto> {
        requireSession()
        return client.from("security_deposit_transactions").select {
            filter { eq("tenancy_id", tenancyId) }
        }.decodeList()
    }

    override suspend fun recordTransaction(
        tenancyId: String,
        type: String,
        amount: Double,
        date: String,
        reason: String?,
        idempotencyKey: String
    ): SecurityDepositDto {
        requireSession()
        return client.postgrest.rpc(
            "record_security_deposit_transaction",
            buildJsonObject {
                put("p_tenancy_id", tenancyId)
                put("p_transaction_type", type)
                put("p_amount", amount)
                put("p_transaction_date", date)
                if (reason == null) put("p_reason", kotlinx.serialization.json.JsonNull)
                else put("p_reason", reason)
                put("p_idempotency_key", idempotencyKey)
            }
        ).decodeAs<SecurityDepositDto>()
    }
}
