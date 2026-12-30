package com.rental.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SecurityDepositDto(
    val id: String,
    @SerialName("landlord_id") val landlordId: String,
    @SerialName("tenancy_id") val tenancyId: String,
    @SerialName("transaction_type") val transactionType: String,
    val amount: Double,
    @SerialName("transaction_date") val transactionDate: String,
    val reason: String? = null,
    @SerialName("idempotency_key") val idempotencyKey: String,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class SecurityDepositTransactionPayload(
    @SerialName("p_tenancy_id") val tenancyId: String,
    @SerialName("p_transaction_type") val transactionType: String,
    @SerialName("p_amount") val amount: Double,
    @SerialName("p_transaction_date") val transactionDate: String,
    @SerialName("p_reason") val reason: String?,
    @SerialName("p_idempotency_key") val idempotencyKey: String
)
