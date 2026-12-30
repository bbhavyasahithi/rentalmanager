package com.rental.app.data.repository

import com.rental.app.data.model.UtilityMeterDto
import com.rental.app.data.model.UtilityReadingDto
import com.rental.app.data.model.UtilityReadingInsertPayload
import com.rental.app.data.model.UtilityChargeDto
import com.rental.app.data.model.TenancyDto
import com.rental.app.data.model.TenantDto
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from

class SupabaseUtilityRepository(private val client: SupabaseClient) : UtilityRepository {
    private fun ownerId() = client.auth.currentUserOrNull()?.id
        ?: throw IllegalStateException("Your session has expired. Please sign in again.")

    override suspend fun getMeters(propertyId: String): List<UtilityMeterDto> {
        ownerId()
        return client.from("utility_meters").select { filter { eq("property_id", propertyId) } }.decodeList()
    }

    override suspend fun getReadings(meterId: String): List<UtilityReadingDto> {
        ownerId()
        return client.from("utility_readings").select { filter { eq("meter_id", meterId) } }.decodeList<UtilityReadingDto>()
            .sortedByDescending { it.readingDate }
    }

    override suspend fun addMeter(meter: UtilityMeterDto): UtilityMeterDto {
        require(meter.landlordId == ownerId())
        return client.from("utility_meters").insert(meter.copy(id = null)) { select() }.decodeSingle<UtilityMeterDto>()
    }

    override suspend fun updateMeter(meter: UtilityMeterDto): UtilityMeterDto {
        require(meter.landlordId == ownerId())
        val id = requireNotNull(meter.id)
        return client.from("utility_meters").update(meter) { select(); filter { eq("id", id) } }.decodeSingle<UtilityMeterDto>()
    }

    override suspend fun addReading(reading: UtilityReadingDto): UtilityReadingDto {
        require(reading.landlordId == ownerId())
        val payload = UtilityReadingInsertPayload(
            landlordId = reading.landlordId,
            meterId = reading.meterId,
            readingDate = reading.readingDate,
            previousReading = reading.previousReading,
            currentReading = reading.currentReading,
            ratePerUnit = reading.ratePerUnit,
            notes = reading.notes
        )
        return client.from("utility_readings").insert(payload) { select() }.decodeSingle<UtilityReadingDto>()
    }
    override suspend fun getCharges(): List<UtilityChargeDto> {
        ownerId()
        return client.from("utility_charges").select().decodeList()
    }

    override suspend fun getTenancies(propertyId: String): List<TenancyDto> {
        ownerId()
        return client.from("tenancies").select { filter { eq("property_id", propertyId) } }.decodeList()
    }

    override suspend fun getTenants(): List<TenantDto> {
        ownerId()
        return client.from("tenants").select().decodeList()
    }

    override suspend fun billReading(readingId: String, tenancyId: String, billingMonth: String): UtilityChargeDto {
        ownerId()
        return client.postgrest.rpc("bill_utility_reading", buildJsonObject {
            put("p_reading_id", readingId)
            put("p_tenancy_id", tenancyId)
            put("p_billing_month", billingMonth)
        }).decodeAs<UtilityChargeDto>()
    }
}
