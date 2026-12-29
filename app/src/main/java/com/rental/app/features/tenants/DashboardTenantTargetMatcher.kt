package com.rental.app.features.tenants

import com.rental.app.data.model.TenantDto

/**
 * Resolves a dashboard tenant target by its persisted tenant ID only.
 * A missing ID never falls back to a name or phone number.
 */
fun findDashboardTenantTarget(
    tenants: List<TenantDto>,
    expectedTenantId: String
): TenantDto? = tenants.firstOrNull { it.id == expectedTenantId }
