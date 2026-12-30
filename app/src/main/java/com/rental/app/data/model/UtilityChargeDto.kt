package com.rental.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UtilityChargeDto(
    val id: String,
    @SerialName("reading_id") val readingId: String,
    @SerialName("tenancy_id") val tenancyId: String,
    @SerialName("rent_record_id") val rentRecordId: String,
    val amount: Double
)
