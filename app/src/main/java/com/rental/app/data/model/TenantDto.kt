package com.rental.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TenantDto(
    val id: String? = null,
    @SerialName("landlord_id") val landlordId: String,
    @SerialName("full_name") val fullName: String,
    val phone: String,
    val email: String? = null,
    @SerialName("alternate_contact") val alternateContact: String? = null,
    val notes: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class TenantUpdatePayload(
    @SerialName("full_name") val fullName: String,
    val phone: String,
    val email: String?,
    @SerialName("alternate_contact") val alternateContact: String?,
    val notes: String?
)
