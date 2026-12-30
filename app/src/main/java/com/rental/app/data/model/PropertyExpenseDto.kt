package com.rental.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PropertyExpenseDto(
    val id: String? = null,
    @SerialName("landlord_id") val landlordId: String,
    @SerialName("property_id") val propertyId: String,
    val category: String,
    val description: String,
    val amount: Double,
    @SerialName("expense_date") val expenseDate: String,
    val notes: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)
