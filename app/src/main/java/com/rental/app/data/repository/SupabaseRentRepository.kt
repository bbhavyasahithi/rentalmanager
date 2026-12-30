package com.rental.app.data.repository
import com.rental.app.data.model.PaymentDto
import com.rental.app.data.model.PaymentReversalDto
import com.rental.app.data.model.RentRecordDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.order
import io.github.jan.supabase.postgrest.query.range
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class SupabaseRentRepository(private val client: SupabaseClient) : RentRepository {
    private fun requireSession() {
        check(client.auth.currentUserOrNull() != null) { "Please sign in again." }
    }

    /**
     * PostgREST installations commonly cap a response at 1,000 rows.
     * Fetch in deterministic primary-key order until a short page is returned,
     * so rent history and payment balances are not silently truncated.
     */
    private suspend inline fun <reified T : Any> fetchAll(
        table: String,
        crossinline filters: io.github.jan.supabase.postgrest.query.filter.FilterOperation? = null
    ): List<T> {
        val result = mutableListOf<T>()
        var offset = 0L
        while (true) {
            val page = client.from(table).select {
                if (filters != null) filter { filters }
                order("id", Order.ASCENDING)
                range(offset, offset + PAGE_SIZE - 1)
            }.decodeList<T>()
            result += page
            if (page.size < PAGE_SIZE) return result
            offset += PAGE_SIZE
        }
    }

    override suspend fun getRentRecords(month: String): List<RentRecordDto> {
        requireSession()
        val result = mutableListOf<RentRecordDto>()
        var offset = 0L
        while (true) {
            val page = client.from("rent_records").select {
                filter { eq("billing_month", month) }
                order("id", Order.ASCENDING)
                range(offset, offset + PAGE_SIZE - 1)
            }.decodeList<RentRecordDto>()
            result += page
            if (page.size < PAGE_SIZE) return result
            offset += PAGE_SIZE
        }
    }

    override suspend fun getPayments(): List<PaymentDto> {
        requireSession()
        val result = mutableListOf<PaymentDto>()
        var offset = 0L
        while (true) {
            val page = client.from("payments").select {
                order("id", Order.ASCENDING)
                range(offset, offset + PAGE_SIZE - 1)
            }.decodeList<PaymentDto>()
            result += page
            if (page.size < PAGE_SIZE) return result
            offset += PAGE_SIZE
        }
    }

    override suspend fun getReversals(): List<PaymentReversalDto> {
        requireSession()
        val result = mutableListOf<PaymentReversalDto>()
        var offset = 0L
        while (true) {
            val page = client.from("payment_reversals").select {
                order("id", Order.ASCENDING)
                range(offset, offset + PAGE_SIZE - 1)
            }.decodeList<PaymentReversalDto>()
            result += page
            if (page.size < PAGE_SIZE) return result
            offset += PAGE_SIZE
        }
    }

    override suspend fun generateMonthlyRentRecords(month: String): Int {
        requireSession()
        return client.postgrest.rpc("generate_monthly_rent_records", buildJsonObject { put("p_billing_month", month) }).decodeAs<Int>()
    }

    override suspend fun recordPayment(rentRecordId: String, amount: Double, paymentDate: String, idempotencyKey: String, method: String?, reference: String?): PaymentDto {
        requireSession()
        return client.postgrest.rpc("record_rent_payment", buildJsonObject {
            put("p_rent_record_id", rentRecordId)
            put("p_amount", amount)
            put("p_payment_date", paymentDate)
            put("p_idempotency_key", idempotencyKey)
            put("p_method", method)
            put("p_reference", reference)
        }).decodeAs<PaymentDto>()
    }

    override suspend fun reversePayment(paymentId: String, reason: String): PaymentReversalDto {
        requireSession()
        return client.postgrest.rpc("reverse_rent_payment", buildJsonObject {
            put("p_payment_id", paymentId)
            put("p_reason", reason)
        }).decodeAs<PaymentReversalDto>()
    }

    private companion object {
        const val PAGE_SIZE = 500
    }
}
