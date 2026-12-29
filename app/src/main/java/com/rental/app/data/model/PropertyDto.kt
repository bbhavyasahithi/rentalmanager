package com.rental.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PropertyDto(
    val id: String? = null,
    @SerialName("landlord_id") val landlordId: String,
    val name: String,
    @SerialName("full_address") val fullAddress: String,
    val city: String,
    val state: String,
    @SerialName("pin_code") val pinCode: String,
    val description: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)
