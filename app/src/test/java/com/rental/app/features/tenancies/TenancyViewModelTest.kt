package com.rental.app.features.tenancies

import com.rental.app.data.model.PropertyDto
import com.rental.app.data.model.RoomDto
import com.rental.app.data.model.TenantDto
import com.rental.app.data.model.TenancyDto
import com.rental.app.data.repository.TenancyRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TenancyViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() { Dispatchers.setMain(dispatcher) }
    @After fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun loadFetchesRoomsForEveryPropertyAndPreservesTenancyHistory() = runTest(dispatcher) {
        val repository = FakeTenancyRepository().apply {
            properties += property("property-1", "Home")
            properties += property("property-2", "Annex")
            roomsByProperty["property-1"] = listOf(room("room-1", "property-1", "101"))
            roomsByProperty["property-2"] = listOf(room("room-2", "property-2", "201"))
            tenancies += tenancy("tenancy-1", "room-1", "2026-01-01", "2026-02-01")
        }
        val viewModel = TenancyViewModel(repository)
        viewModel.load()
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(setOf("room-1", "room-2"), viewModel.state.value.rooms.mapNotNull { it.id }.toSet())
        assertEquals("tenancy-1", viewModel.state.value.tenancies.single().id)
        assertFalse(viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.errorMessage)
    }

    @Test
    fun loadingRoomsForAnotherPropertyDoesNotDiscardExistingRooms() = runTest(dispatcher) {
        val repository = FakeTenancyRepository().apply {
            properties += property("property-1", "Home")
            properties += property("property-2", "Annex")
            roomsByProperty["property-1"] = listOf(room("room-1", "property-1", "101"))
            roomsByProperty["property-2"] = listOf(room("room-2", "property-2", "201"))
        }
        val viewModel = TenancyViewModel(repository)
        viewModel.load()
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.loadRooms("property-2")
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(setOf("room-1", "room-2"), viewModel.state.value.rooms.mapNotNull { it.id }.toSet())
    }

    @Test
    fun successfulMoveOutUpdatesExistingTenancyWithoutDeletingHistory() = runTest(dispatcher) {
        val original = tenancy("tenancy-1", "room-1", "2026-12-01", null)
        val repository = FakeTenancyRepository().apply { tenancies += original }
        val viewModel = TenancyViewModel(repository)
        viewModel.load()
        dispatcher.scheduler.advanceUntilIdle()
        viewModel.moveOut(original, "2026-12-20")
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(1, viewModel.state.value.tenancies.size)
        assertEquals("2026-12-20", viewModel.state.value.tenancies.single().endDate)
        assertEquals("Move-out date saved.", viewModel.state.value.successMessage)
    }

    @Test
    fun rejectsChangingMoveOutDateWhenAlreadyRecorded() = runTest(dispatcher) {
        val original = tenancy("tenancy-1", "room-1", "2026-12-01", "2026-12-20")
        val repository = FakeTenancyRepository().apply { tenancies += original }
        val viewModel = TenancyViewModel(repository)
        viewModel.moveOut(original, "2026-12-22")
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals("A move-out date is already recorded for this tenancy.", viewModel.state.value.errorMessage)
        assertEquals("2026-12-20", repository.tenancies.single().endDate)
    }

    @Test
    fun typedTenancyRequestKey_doesNotCollideWhenFieldsContainDelimiter() {
        val first = TenancyCreateRequestKey("t|1", "p1", "r1", "2026-01-01", null, java.math.BigDecimal("100.00"))
        val second = TenancyCreateRequestKey("t", "1|p1", "r1", "2026-01-01", null, java.math.BigDecimal("100.00"))
        assertFalse(first == second)
    }

    private fun property(id: String, name: String) = PropertyDto(
        id = id, landlordId = "landlord-1", name = name, fullAddress = "12 Example Road",
        city = "Hyderabad", state = "Telangana", pinCode = "500008"
    )

    private fun room(id: String, propertyId: String, number: String) = RoomDto(
        id = id, propertyId = propertyId, landlordId = "landlord-1", roomNumber = number
    )

    private fun tenancy(id: String, roomId: String, start: String, end: String?) = TenancyDto(
        id = id, landlordId = "landlord-1", tenantId = "tenant-1",
        propertyId = "property-1", roomId = roomId, startDate = start,
        endDate = end, monthlyRent = 12000.0
    )

    private class FakeTenancyRepository : TenancyRepository {
        val properties = mutableListOf<PropertyDto>()
        val roomsByProperty = mutableMapOf<String, List<RoomDto>>()
        val tenancies = mutableListOf<TenancyDto>()
        private val tenants = mutableListOf(TenantDto(
            id = "tenant-1", landlordId = "landlord-1", fullName = "Ananya", phone = "9876543210"
        ))
        override suspend fun getTenants() = tenants.toList()
        override suspend fun getProperties() = properties.toList()
        override suspend fun getRooms(propertyId: String) = roomsByProperty[propertyId].orEmpty()
        override suspend fun getTenancies() = tenancies.toList()
        override suspend fun addTenancy(
            requestId: String, tenantId: String, propertyId: String, roomId: String,
            startDate: String, endDate: String?, monthlyRent: Double
        ): TenancyDto {
            tenancies.firstOrNull { it.id == requestId }?.let { return it }
            return TenancyDto(
                id = requestId, landlordId = "landlord-1", tenantId = tenantId,
                propertyId = propertyId, roomId = roomId, startDate = startDate,
                endDate = endDate, monthlyRent = monthlyRent
            ).also { tenancies += it }
        }
        override suspend fun updateEndDate(id: String, endDate: String): TenancyDto {
            val index = tenancies.indexOfFirst { it.id == id }
            require(index >= 0)
            return tenancies[index].copy(endDate = endDate).also { tenancies[index] = it }
        }
    }
}
