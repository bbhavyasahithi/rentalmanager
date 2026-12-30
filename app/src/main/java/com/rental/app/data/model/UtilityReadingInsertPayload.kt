package com.rental.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UtilityReadingInsertPayload(
    @SerialName("landlord_id") val landlordId: String,
    @SerialName("meter_id") val meterId: String,
    @SerialName("reading_date") val readingDate: String,
    @SerialName("previous_reading") val previousReading: Double,
    @SerialName("current_reading") val currentReading: Double,
    @SerialName("rate_per_unit") val ratePerUnit: Double,
    val notes: String? = null
)
