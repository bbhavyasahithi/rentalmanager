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
    @SerialName("utility_due") val utilityDue: Double = 0.0,
    @SerialName("due_date") val dueDate: String
) {
    val totalDue: Double
        get() = rentDue + utilityDue
}

@Serializable
data class PaymentDto(
    val id: String,
    @SerialName("rent_record_id") val rentRecordId: String,
    val amount: Double,
    @SerialName("payment_date") val paymentDate: String,
    val method: String? = null,
    val reference: String? = null
)

@Serializable
data class PaymentReversalDto(
    val id: String,
    @SerialName("payment_id") val paymentId: String,
    val reason: String
)
