package com.rental.app.data.repository

import com.rental.app.data.model.PropertyDto
import com.rental.app.data.model.RoomDto

interface PropertyRepository {
    suspend fun getProperties(): List<PropertyDto>
    suspend fun addProperty(
        requestId: String,
        name: String,
        fullAddress: String,
        city: String,
        state: String,
        pinCode: String,
        description: String? = null
    ): PropertyDto
    suspend fun updateProperty(property: PropertyDto): PropertyDto
    suspend fun getRooms(propertyId: String): List<RoomDto>
    suspend fun addRoom(requestId: String, propertyId: String, roomNumber: String, floor: String? = null): RoomDto
    suspend fun updateRoom(room: RoomDto): RoomDto
}
