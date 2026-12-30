package com.rental.app.data.repository

import com.rental.app.data.model.PropertyDto
import com.rental.app.data.model.PropertyUpdatePayload
import com.rental.app.data.model.RoomUpdatePayload
import com.rental.app.data.model.RoomDto
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.filter.eq
import kotlinx.coroutines.CancellationException

/**
 * Property/room persistence. RLS is the security boundary; landlord_id is
 * populated from the active authenticated session, never from UI input.
 */
class SupabasePropertyRepository(
    private val client: SupabaseClient
) : PropertyRepository {

    private fun landlordId(): String =
        client.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("Your session has expired. Please sign in again.")

    override suspend fun getProperties(): List<PropertyDto> =
        client.from("properties").select().decodeList()

    override suspend fun addProperty(
        requestId: String,
        name: String,
        fullAddress: String,
        city: String,
        state: String,
        pinCode: String,
        description: String?
    ): PropertyDto {
        val ownerId = landlordId()
        val property = PropertyDto(
            id = requestId,
            landlordId = ownerId,
            name = name.trim(),
            fullAddress = fullAddress.trim(),
            city = city.trim(),
            state = state.trim(),
            pinCode = pinCode.trim(),
            description = description?.trim()?.ifBlank { null }
        )
        return try {
            client.from("properties").insert(property) { select() }.decodeSingle()
        } catch (failure: Throwable) {
            if (failure is CancellationException) throw failure
            val existing = client.from("properties").select {
                filter { eq("id", requestId) }
            }.decodeList<PropertyDto>().singleOrNull()
            if (existing != null) {
                require(
                    existing.landlordId == ownerId &&
                        existing.name == property.name &&
                        existing.fullAddress == property.fullAddress &&
                        existing.city == property.city &&
                        existing.state == property.state &&
                        existing.pinCode == property.pinCode &&
                        existing.description == property.description
                ) { "Create request ID was already used for a different property payload." }
                existing
            } else throw failure
        }
    }

    override suspend fun updateProperty(property: PropertyDto): PropertyDto {
        val id = property.id ?: throw IllegalArgumentException("Property ID is missing.")
        val ownerId = landlordId()
        require(property.landlordId == ownerId) { "This property does not belong to the signed-in account." }
        val payload = PropertyUpdatePayload(
            name = property.name.trim(),
            fullAddress = property.fullAddress.trim(),
            city = property.city.trim(),
            state = property.state.trim(),
            pinCode = property.pinCode.trim(),
            description = property.description?.trim()?.ifBlank { null }
        )
        return client.from("properties").update(payload) {
            select()
            filter { eq("id", id) }
        }.decodeSingle()
    }

    override suspend fun getRooms(propertyId: String): List<RoomDto> =
        client.from("rooms").select {
            filter { eq("property_id", propertyId) }
        }.decodeList()

    override suspend fun addRoom(
        requestId: String,
        propertyId: String,
        roomNumber: String,
        floor: String?
    ): RoomDto {
        val room = RoomDto(
            id = requestId,
            propertyId = propertyId,
            landlordId = landlordId(),
            roomNumber = roomNumber.trim(),
            floor = floor?.trim()?.ifBlank { null }
        )
        return try {
            client.from("rooms").insert(room) { select() }.decodeSingle()
        } catch (failure: Throwable) {
            if (failure is CancellationException) throw failure
            val existing = client.from("rooms").select {
                filter { eq("id", requestId) }
            }.decodeList<RoomDto>().singleOrNull()
            if (existing != null) {
                require(
                    existing.landlordId == room.landlordId &&
                        existing.propertyId == room.propertyId &&
                        existing.roomNumber == room.roomNumber &&
                        existing.floor == room.floor
                ) { "Create request ID was already used for a different room payload." }
                existing
            } else throw failure
        }
    }

    override suspend fun updateRoom(room: RoomDto): RoomDto {
        val id = room.id ?: throw IllegalArgumentException("Room ID is missing.")
        val ownerId = landlordId()
        require(room.landlordId == ownerId) { "This room does not belong to the signed-in account." }
        val payload = RoomUpdatePayload(
            roomNumber = room.roomNumber.trim(),
            floor = room.floor?.trim()?.ifBlank { null }
        )
        return client.from("rooms").update(payload) {
            select()
            filter { eq("id", id) }
        }.decodeSingle()
    }
}
