package com.rental.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DashboardSummaryDto(
    @SerialName("propertyCount") val propertyCount: Int = 0,
    @SerialName("roomCount") val roomCount: Int = 0,
    @SerialName("occupiedRooms") val occupiedRooms: Int = 0,
    @SerialName("vacantRooms") val vacantRooms: Int = 0,
    val expected: Double = 0.0,
    val collected: Double = 0.0,
    val outstanding: Double = 0.0,
    @SerialName("outstandingItems") val outstandingItems: List<DashboardOutstandingItemDto> = emptyList()
)

@Serializable
data class DashboardOutstandingItemDto(
    @SerialName("rentRecordId") val rentRecordId: String,
    @SerialName("tenancyId") val tenancyId: String,
    @SerialName("tenantId") val tenantId: String,
    @SerialName("tenantName") val tenantName: String,
    @SerialName("propertyId") val propertyId: String,
    @SerialName("propertyName") val propertyName: String,
    @SerialName("roomId") val roomId: String,
    @SerialName("roomNumber") val roomNumber: String,
    @SerialName("billingMonth") val billingMonth: String,
    @SerialName("dueDate") val dueDate: String,
    @SerialName("rentDue") val rentDue: Double,
    val paid: Double,
    val outstanding: Double,
    val status: String
)
