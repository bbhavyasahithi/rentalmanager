package com.rental.app.data.repository

import com.rental.app.data.model.SecurityDepositDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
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
                put("p_tenancy_id", JsonPrimitive(tenancyId))
                put("p_transaction_type", JsonPrimitive(type))
                put("p_amount", JsonPrimitive(amount))
                put("p_transaction_date", JsonPrimitive(date))
                put("p_reason", reason?.let(::JsonPrimitive) ?: JsonNull)
                put("p_idempotency_key", JsonPrimitive(idempotencyKey))
            }
        ).decodeAs<SecurityDepositDto>()
    }
}
