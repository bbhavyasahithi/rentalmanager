package com.rental.app.features.tenants

import com.rental.app.data.model.TenantDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DashboardTenantTargetMatcherTest {
    private val tenants = listOf(
        TenantDto(id = "tenant-a", landlordId = "landlord-1", fullName = "Same Name", phone = "1111111111"),
        TenantDto(id = "tenant-b", landlordId = "landlord-1", fullName = "Same Name", phone = "2222222222")
    )

    @Test
    fun resolvesExactTenantIdWhenNamesAreNotUnique() {
        assertEquals("tenant-b", findDashboardTenantTarget(tenants, "tenant-b")?.id)
    }

    @Test
    fun returnsNullWhenTargetTenantIsNotInLandlordsLoadedList() {
        assertNull(findDashboardTenantTarget(tenants, "tenant-outside-scope"))
    }

    @Test
    fun doesNotResolveTenantByNameOrPhone() {
        assertNull(findDashboardTenantTarget(tenants, "Same Name"))
        assertNull(findDashboardTenantTarget(tenants, "2222222222"))
    }
}
