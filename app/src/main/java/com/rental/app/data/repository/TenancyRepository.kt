package com.rental.app.data.repository

import com.rental.app.data.model.PropertyDto
import com.rental.app.data.model.RoomDto
import com.rental.app.data.model.TenantDto
import com.rental.app.data.model.TenancyDto

interface TenancyRepository {
    suspend fun getTenants(): List<TenantDto>
    suspend fun getProperties(): List<PropertyDto>
    suspend fun getRooms(propertyId: String): List<RoomDto>
    suspend fun getTenancies(): List<TenancyDto>
    suspend fun addTenancy(
        requestId: String,
        tenantId: String,
        propertyId: String,
        roomId: String,
        startDate: String,
        endDate: String?,
        monthlyRent: Double
    ): TenancyDto
    suspend fun updateEndDate(id: String, endDate: String): TenancyDto
}
