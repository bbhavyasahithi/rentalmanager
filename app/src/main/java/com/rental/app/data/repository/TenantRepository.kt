package com.rental.app.data.repository

import com.rental.app.data.model.TenantDto

interface TenantRepository {
    suspend fun getTenants(): List<TenantDto>
    suspend fun getTenant(id: String): TenantDto?
    suspend fun addTenant(
        requestId: String,
        fullName: String,
        phone: String,
        email: String? = null,
        alternateContact: String? = null,
        notes: String? = null
    ): TenantDto
    suspend fun updateTenant(tenant: TenantDto): TenantDto
}
