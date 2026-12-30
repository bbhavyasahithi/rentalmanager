package com.rental.app.data.repository

import com.rental.app.data.model.MaintenanceRequestDto
import com.rental.app.data.model.MaintenanceStatusPayload
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.filter.eq

class SupabaseMaintenanceRepository(private val client: SupabaseClient) : MaintenanceRepository {
    private fun ownerId(): String = client.auth.currentUserOrNull()?.id
        ?: throw IllegalStateException("Your session has expired. Please sign in again.")

    override suspend fun getRequests(propertyId: String?): List<MaintenanceRequestDto> {
        ownerId()
        return client.from("maintenance_requests").select {
            if (propertyId != null) filter { eq("property_id", propertyId) }
        }.decodeList()
    }

    override suspend fun create(request: MaintenanceRequestDto): MaintenanceRequestDto {
        require(request.landlordId == ownerId()) { "Request owner does not match the signed-in account." }
        return client.from("maintenance_requests").insert(request.copy(id = null)) { select() }.decodeSingle()
    }

    override suspend fun update(request: MaintenanceRequestDto): MaintenanceRequestDto {
        require(request.landlordId == ownerId()) { "Request owner does not match the signed-in account." }
        val id = requireNotNull(request.id) { "Maintenance request ID is missing." }
        return client.from("maintenance_requests").update(request) {
            select()
            filter { eq("id", id) }
        }.decodeSingle()
    }

    override suspend fun updateStatus(
        id: String, status: String, scheduledDate: String?, completedDate: String?, resolutionNotes: String?
    ): MaintenanceRequestDto {
        ownerId()
        return client.from("maintenance_requests").update(
            MaintenanceStatusPayload(status, scheduledDate, completedDate, resolutionNotes)
        ) {
            select()
            filter { eq("id", id) }
        }.decodeSingle()
    }

    override suspend fun delete(id: String) {
        ownerId()
        client.from("maintenance_requests").delete { filter { eq("id", id) } }
    }
}
