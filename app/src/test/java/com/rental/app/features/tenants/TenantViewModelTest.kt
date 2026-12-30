package com.rental.app.features.tenants

import com.rental.app.data.model.TenantDto
import com.rental.app.data.repository.TenantRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TenantViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun loadsTenantsFromRepository() = runTest(dispatcher) {
        val repository = FakeTenantRepository().apply {
            tenants += tenant("2", "Zoya")
            tenants += tenant("1", "Ananya")
        }
        val viewModel = TenantViewModel(repository)
        viewModel.loadTenants()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(2, viewModel.state.value.tenants.size)
        assertTrue(viewModel.state.value.hasLoaded)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun failedTenantLoadDoesNotMarkTargetResolutionReady() = runTest(dispatcher) {
        val viewModel = TenantViewModel(FakeTenantRepository(failLoad = true))
        viewModel.loadTenants()
        dispatcher.scheduler.advanceUntilIdle()
        assertFalse(viewModel.state.value.hasLoaded)
        assertFalse(viewModel.state.value.isLoading)
        assertTrue(viewModel.state.value.errorMessage != null)
    }

    @Test
    fun addsValidatedTenantAndNormalizesContactFields() = runTest(dispatcher) {
        val repository = FakeTenantRepository()
        val viewModel = TenantViewModel(repository)
        viewModel.addTenant(TenantFormValues(" Ananya Rao ", "+91 98765-43210", " ananya@example.com "))
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, repository.tenants.size)
        assertEquals("Ananya Rao", repository.tenants.single().fullName)
        assertEquals("+919876543210", repository.tenants.single().phone)
        assertEquals("ananya@example.com", repository.tenants.single().email)
        assertEquals("Tenant added successfully.", viewModel.state.value.successMessage)
    }

    @Test
    fun invalidTenantIsNotSentToRepository() = runTest(dispatcher) {
        val repository = FakeTenantRepository()
        val viewModel = TenantViewModel(repository)
        viewModel.addTenant(TenantFormValues("", "123"))
        assertTrue(repository.tenants.isEmpty())
        assertFalse(viewModel.state.value.isSaving)
        assertTrue(viewModel.state.value.errorMessage != null)
    }

    @Test
    fun updatesExistingTenantWithoutDuplicatingIt() = runTest(dispatcher) {
        val repository = FakeTenantRepository().apply { tenants += tenant("1", "Old Name") }
        val viewModel = TenantViewModel(repository)
        viewModel.loadTenants()
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.updateTenant(repository.tenants.single(), TenantFormValues("New Name", "9876543210"))
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, viewModel.state.value.tenants.size)
        assertEquals("New Name", viewModel.state.value.tenants.single().fullName)
    }

    @Test
    fun typedTenantRequestKey_doesNotCollideWhenFieldsContainDelimiter() {
        val first = TenantCreateRequestKey("A|B", "1234567890", null, null, null)
        val second = TenantCreateRequestKey("A", "B|1234567890", null, null, null)
        assertFalse(first == second)
    }

    private fun tenant(id: String, name: String) = TenantDto(
        id = id, landlordId = "landlord-1", fullName = name, phone = "9876543210"
    )

    private class FakeTenantRepository(
        private val failLoad: Boolean = false
    ) : TenantRepository {
        val tenants = mutableListOf<TenantDto>()
        override suspend fun getTenants(): List<TenantDto> {
            if (failLoad) error("Tenant list unavailable")
            return tenants.toList()
        }
        override suspend fun getTenant(id: String) = tenants.firstOrNull { it.id == id }
        override suspend fun addTenant(requestId: String, fullName: String, phone: String, email: String?, alternateContact: String?, notes: String?): TenantDto {
            tenants.firstOrNull { it.id == requestId }?.let { return it }
            return TenantDto(
                id = requestId,
                landlordId = "landlord-1",
                fullName = fullName,
                phone = phone,
                email = email,
                alternateContact = alternateContact,
                notes = notes
            ).also { tenants += it }
        }
        override suspend fun updateTenant(tenant: TenantDto): TenantDto {
            val index = tenants.indexOfFirst { it.id == tenant.id }
            if (index >= 0) tenants[index] = tenant
            return tenant
        }
    }
}
