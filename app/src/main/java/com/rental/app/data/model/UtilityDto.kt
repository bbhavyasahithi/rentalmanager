package com.rental.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class UtilityMeterDto(
    val id: String? = null,
    @SerialName("landlord_id") val landlordId: String,
    @SerialName("property_id") val propertyId: String,
    @SerialName("room_id") val roomId: String? = null,
    @SerialName("utility_type") val utilityType: String,
    @SerialName("meter_name") val meterName: String,
    @SerialName("unit_label") val unitLabel: String = "unit",
    @SerialName("rate_per_unit") val ratePerUnit: Double,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
data class UtilityReadingDto(
    val id: String? = null,
    @SerialName("landlord_id") val landlordId: String,
    @SerialName("meter_id") val meterId: String,
    @SerialName("reading_date") val readingDate: String,
    @SerialName("previous_reading") val previousReading: Double,
    @SerialName("current_reading") val currentReading: Double,
    @SerialName("units_consumed") val unitsConsumed: Double? = null,
    @SerialName("rate_per_unit") val ratePerUnit: Double,
    @SerialName("total_charge") val totalCharge: Double? = null,
    val notes: String? = null
)
