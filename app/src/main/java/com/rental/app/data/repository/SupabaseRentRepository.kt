package com.rental.app.data.repository
import com.rental.app.data.model.RentRecordDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.filter.eq
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
class SupabaseRentRepository(private val client: SupabaseClient) : RentRepository {
 private fun requireSession() { check(client.auth.currentUserOrNull() != null) { "Please sign in again." } }
 override suspend fun getRentRecords(month: String): List<RentRecordDto> {
  requireSession()
  return client.from("rent_records").select { filter { eq("billing_month", month) } }.decodeList()
 }
 override suspend fun generateMonthlyRentRecords(month: String): Int {
  requireSession()
  return client.postgrest.rpc("generate_monthly_rent_records", buildJsonObject {
   put("p_billing_month", month)
  }).decodeAs<Int>()
 }
}
