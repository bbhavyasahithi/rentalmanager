package com.rental.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MaintenanceRequestDto(
    val id: String? = null,
    @SerialName("landlord_id") val landlordId: String,
    @SerialName("property_id") val propertyId: String,
    @SerialName("room_id") val roomId: String? = null,
    val title: String,
    val description: String,
    val category: String = "general",
    val priority: String = "normal",
    val status: String = "open",
    @SerialName("reported_date") val reportedDate: String,
    @SerialName("scheduled_date") val scheduledDate: String? = null,
    @SerialName("completed_date") val completedDate: String? = null,
    @SerialName("resolution_notes") val resolutionNotes: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

@Serializable
data class MaintenanceStatusPayload(
    val status: String,
    @SerialName("scheduled_date") val scheduledDate: String? = null,
    @SerialName("completed_date") val completedDate: String? = null,
    @SerialName("resolution_notes") val resolutionNotes: String? = null
)
