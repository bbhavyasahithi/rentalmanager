package com.rental.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PropertyDocumentDto(
    val id: String,
    @SerialName("landlord_id") val landlordId: String,
    @SerialName("property_id") val propertyId: String,
    @SerialName("tenant_id") val tenantId: String? = null,
    @SerialName("tenancy_id") val tenancyId: String? = null,
    @SerialName("document_name") val documentName: String,
    @SerialName("storage_path") val storagePath: String,
    @SerialName("mime_type") val mimeType: String,
    @SerialName("file_size_bytes") val fileSizeBytes: Long,
    @SerialName("created_at") val createdAt: String? = null
)
