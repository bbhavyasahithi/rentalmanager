package com.rental.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TenancyDto(
    val id: String? = null,
    @SerialName("landlord_id") val landlordId: String,
    @SerialName("tenant_id") val tenantId: String,
    @SerialName("property_id") val propertyId: String,
    @SerialName("room_id") val roomId: String,
    @SerialName("start_date") val startDate: String,
    @SerialName("end_date") val endDate: String? = null,
    @SerialName("monthly_rent") val monthlyRent: Double,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class TenancyEndDatePayload(
    @SerialName("end_date") val endDate: String
)
