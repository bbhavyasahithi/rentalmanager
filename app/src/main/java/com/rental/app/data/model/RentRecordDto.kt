package com.rental.app.data.model
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
@Serializable
data class RentRecordDto(
 val id: String,
 @SerialName("tenancy_id") val tenancyId: String,
 @SerialName("billing_month") val billingMonth: String,
 @SerialName("period_start") val periodStart: String,
 @SerialName("period_end") val periodEnd: String,
 @SerialName("rent_due") val rentDue: Double,
 @SerialName("due_date") val dueDate: String
)
