package com.rental.app.data.repository

import com.rental.app.data.model.PropertyDto
import com.rental.app.data.model.RoomDto
import com.rental.app.data.model.TenantDto
import com.rental.app.data.model.TenancyDto
import com.rental.app.data.model.TenancyEndDatePayload
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.filter.eq
import kotlinx.coroutines.CancellationException

class SupabaseTenancyRepository(
    private val client: SupabaseClient
) : TenancyRepository {
    private fun landlordId(): String =
        client.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("Your session has expired. Please sign in again.")

    override suspend fun getTenants(): List<TenantDto> =
        client.from("tenants").select().decodeList()

    override suspend fun getProperties(): List<PropertyDto> =
        client.from("properties").select().decodeList()

    override suspend fun getRooms(propertyId: String): List<RoomDto> =
        client.from("rooms").select { filter { eq("property_id", propertyId) } }.decodeList()

    override suspend fun getTenancies(): List<TenancyDto> =
        client.from("tenancies").select().decodeList()

    override suspend fun addTenancy(
        requestId: String,
        tenantId: String,
        propertyId: String,
        roomId: String,
        startDate: String,
        endDate: String?,
        monthlyRent: Double
    ): TenancyDto {
        val tenancy = TenancyDto(
            id = requestId,
            landlordId = landlordId(),
            tenantId = tenantId,
            propertyId = propertyId,
            roomId = roomId,
            startDate = startDate,
            endDate = endDate,
            monthlyRent = monthlyRent
        )
        return try {
            client.from("tenancies").insert(tenancy) { select() }.decodeSingle()
        } catch (failure: Throwable) {
            if (failure is CancellationException) throw failure
            val existing = runCatching {
                client.from("tenancies").select {
                    filter { eq("id", requestId) }
                }.decodeList<TenancyDto>().singleOrNull()
            }.getOrNull()
            if (existing != null) {
                require(
                    existing.landlordId == tenancy.landlordId &&
                        existing.tenantId == tenancy.tenantId &&
                        existing.propertyId == tenancy.propertyId &&
                        existing.roomId == tenancy.roomId &&
                        existing.startDate == tenancy.startDate &&
                        existing.endDate == tenancy.endDate &&
                        existing.monthlyRent.compareTo(tenancy.monthlyRent) == 0
                ) { "Create request ID was already used for a different tenancy payload." }
                existing
            } else throw failure
        }
    }

    override suspend fun updateEndDate(id: String, endDate: String): TenancyDto {
        landlordId()
        return client.from("tenancies").update(TenancyEndDatePayload(endDate)) {
            select()
            filter { eq("id", id) }
        }.decodeSingle()
    }
}
