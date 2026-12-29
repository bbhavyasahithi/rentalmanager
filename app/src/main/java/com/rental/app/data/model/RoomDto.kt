package com.rental.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RoomDto(
    val id: String? = null,
    @SerialName("property_id") val propertyId: String,
    @SerialName("landlord_id") val landlordId: String,
    @SerialName("room_number") val roomNumber: String,
    val floor: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)
