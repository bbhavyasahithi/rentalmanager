package com.rental.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PropertyUpdatePayload(
    val name: String,
    @SerialName("full_address") val fullAddress: String,
    val city: String,
    val state: String,
    @SerialName("pin_code") val pinCode: String,
    val description: String?
)

@Serializable
data class RoomUpdatePayload(
    @SerialName("room_number") val roomNumber: String,
    val floor: String?
)
