package com.rental.app.features.dashboard

import com.rental.app.data.model.DashboardSummaryDto
import com.rental.app.data.model.PropertyDto
import com.rental.app.data.model.RoomDto
import com.rental.app.data.repository.DashboardRepository
import com.rental.app.data.repository.PropertyRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadFetchesPropertiesAndUnfilteredCurrentMonthSummary() = runTest(dispatcher) {
        val properties = listOf(property("property-a"), property("property-b"))
        val propertyRepository = FakePropertyRepository(properties)
        val dashboardRepository = FakeDashboardRepository()
        val viewModel = DashboardViewModel(dashboardRepository, propertyRepository)

        viewModel.load()
        advanceUntilIdle()

        assertEquals(properties, viewModel.state.value.properties)
        assertNull(viewModel.state.value.selectedPropertyId)
        assertEquals(1, dashboardRepository.requests.size)
        assertEquals(viewModel.state.value.month to null, dashboardRepository.requests.single())
        assertEquals(12000.0, viewModel.state.value.summary?.expected ?: 0.0, 0.001)
        assertFalse(viewModel.state.value.loading)
    }

    @Test
    fun selectingOwnedPropertyReloadsSummaryWithinThatPropertyScope() = runTest(dispatcher) {
        val dashboardRepository = FakeDashboardRepository()
        val viewModel = DashboardViewModel(
            dashboardRepository,
            FakePropertyRepository(listOf(property("property-a"), property("property-b")))
        )

        viewModel.load()
        advanceUntilIdle()
        viewModel.selectProperty("property-b")
        advanceUntilIdle()

        assertEquals("property-b", viewModel.state.value.selectedPropertyId)
        assertEquals("property-b", dashboardRepository.requests.last().second)
        assertEquals(2, dashboardRepository.requests.size)
    }

    @Test
    fun selectingUnknownPropertyDoesNotChangeSelectionOrCallRepository() = runTest(dispatcher) {
        val dashboardRepository = FakeDashboardRepository()
        val viewModel = DashboardViewModel(
            dashboardRepository,
            FakePropertyRepository(listOf(property("property-a")))
        )

        viewModel.load()
        advanceUntilIdle()
        val previousMonth = viewModel.state.value.month
        viewModel.selectProperty("not-owned")
        advanceUntilIdle()

        assertNull(viewModel.state.value.selectedPropertyId)
        assertEquals(previousMonth to null, dashboardRepository.requests.last())
        assertEquals(1, dashboardRepository.requests.size)
    }

    @Test
    fun shiftingMonthKeepsSelectedPropertyFilter() = runTest(dispatcher) {
        val dashboardRepository = FakeDashboardRepository()
        val viewModel = DashboardViewModel(
            dashboardRepository,
            FakePropertyRepository(listOf(property("property-a")))
        )

        viewModel.load()
        advanceUntilIdle()
        viewModel.selectProperty("property-a")
        advanceUntilIdle()
        val previousMonth = viewModel.state.value.month
        viewModel.shiftMonth(1)
        advanceUntilIdle()

        assertEquals("property-a", viewModel.state.value.selectedPropertyId)
        assertEquals(viewModel.state.value.month to "property-a", dashboardRepository.requests.last())
        assertEquals(java.time.YearMonth.parse(previousMonth.take(7)).plusMonths(1).toString() + "-01", viewModel.state.value.month)
        assertEquals(3, dashboardRepository.requests.size)
    }

    @Test
    fun reloadingDashboardPreservesSelectedMonthAndPropertyFilter() = runTest(dispatcher) {
        val dashboardRepository = FakeDashboardRepository()
        val viewModel = DashboardViewModel(
            dashboardRepository,
            FakePropertyRepository(listOf(property("property-a"), property("property-b")))
        )

        viewModel.load()
        advanceUntilIdle()
        viewModel.selectProperty("property-b")
        advanceUntilIdle()
        viewModel.shiftMonth(-2)
        advanceUntilIdle()
        val retainedMonth = viewModel.state.value.month

        viewModel.load()
        advanceUntilIdle()

        assertEquals(retainedMonth, viewModel.state.value.month)
        assertEquals("property-b", viewModel.state.value.selectedPropertyId)
        assertEquals(retainedMonth to "property-b", dashboardRepository.requests.last())
    }

    @Test
    fun returningFromRentOrTenantDetailsRefreshesDataWithoutLosingDashboardFilters() = runTest(dispatcher) {
        val dashboardRepository = FakeDashboardRepository()
        val viewModel = DashboardViewModel(
            dashboardRepository,
            FakePropertyRepository(listOf(property("property-a"), property("property-b")))
        )

        viewModel.load()
        advanceUntilIdle()
        viewModel.selectProperty("property-b")
        advanceUntilIdle()
        viewModel.shiftMonth(-1)
        advanceUntilIdle()
        val retainedMonth = viewModel.state.value.month

        // Returning to the dashboard asks the existing Activity-scoped ViewModel to reload.
        dashboardRepository.nextExpected = 9000.0
        viewModel.load()
        advanceUntilIdle()

        assertEquals(retainedMonth, viewModel.state.value.month)
        assertEquals("property-b", viewModel.state.value.selectedPropertyId)
        assertEquals(retainedMonth to "property-b", dashboardRepository.requests.last())
        assertEquals(9000.0, viewModel.state.value.summary?.expected ?: 0.0, 0.001)
    }

    @Test
    fun reloadResetsPropertyFilterWhenSelectedPropertyIsNoLongerOwnedOrAvailable() = runTest(dispatcher) {
        val properties = mutableListOf(property("property-a"), property("property-b"))
        val propertyRepository = object : PropertyRepository {
            override suspend fun getProperties() = properties.toList()
            override suspend fun addProperty(
                requestId: String, name: String, fullAddress: String,
                city: String, state: String, pinCode: String, description: String?
            ): PropertyDto = error("Not used in this test")
            override suspend fun updateProperty(property: PropertyDto): PropertyDto =
                error("Not used in this test")
            override suspend fun getRooms(propertyId: String): List<RoomDto> =
                error("Not used in this test")
            override suspend fun addRoom(
                requestId: String, propertyId: String, roomNumber: String, floor: String?
            ): RoomDto = error("Not used in this test")
            override suspend fun updateRoom(room: RoomDto): RoomDto =
                error("Not used in this test")
        }
        val dashboardRepository = FakeDashboardRepository()
        val viewModel = DashboardViewModel(dashboardRepository, propertyRepository)

        viewModel.load()
        advanceUntilIdle()
        viewModel.selectProperty("property-b")
        advanceUntilIdle()
        val retainedMonth = viewModel.state.value.month

        properties.removeAll { it.id == "property-b" }
        viewModel.load()
        advanceUntilIdle()

        assertNull(viewModel.state.value.selectedPropertyId)
        assertEquals(retainedMonth, viewModel.state.value.month)
        assertEquals(retainedMonth to null, dashboardRepository.requests.last())
        assertEquals(3, dashboardRepository.requests.size)
    }

    @Test
    fun slowerEarlierRequestCannotOverwriteNewerMonthSelection() = runTest(dispatcher) {
        val firstRequest = CompletableDeferred<DashboardSummaryDto>()
        val dashboardRepository = object : DashboardRepository {
            var calls = 0

            override suspend fun getSummary(
                billingMonth: String,
                propertyId: String?
            ): DashboardSummaryDto {
                calls += 1
                return if (calls == 1) {
                    firstRequest.await()
                } else {
                    DashboardSummaryDto(expected = 2000.0)
                }
            }
        }
        val viewModel = DashboardViewModel(
            dashboardRepository,
            FakePropertyRepository(listOf(property("property-a")))
        )

        viewModel.load()
        runCurrent()
        viewModel.shiftMonth(1)
        runCurrent()

        assertEquals(2000.0, viewModel.state.value.summary?.expected ?: 0.0, 0.001)
        firstRequest.complete(DashboardSummaryDto(expected = 12000.0))
        advanceUntilIdle()

        assertEquals(2000.0, viewModel.state.value.summary?.expected ?: 0.0, 0.001)
        assertEquals(2, dashboardRepository.calls)
    }

    @Test
    fun failedRefreshClearsPreviouslyDisplayedSummary() = runTest(dispatcher) {
        var shouldFail = false
        val dashboardRepository = object : DashboardRepository {
            override suspend fun getSummary(
                billingMonth: String,
                propertyId: String?
            ): DashboardSummaryDto {
                if (shouldFail) error("Dashboard unavailable")
                return DashboardSummaryDto(expected = 12000.0)
            }
        }
        val viewModel = DashboardViewModel(
            dashboardRepository,
            FakePropertyRepository(listOf(property("property-a")))
        )

        viewModel.load()
        advanceUntilIdle()
        assertEquals(12000.0, viewModel.state.value.summary?.expected ?: 0.0, 0.001)

        shouldFail = true
        viewModel.shiftMonth(1)
        advanceUntilIdle()

        assertNull(viewModel.state.value.summary)
        assertEquals("Dashboard unavailable", viewModel.state.value.error)
        assertFalse(viewModel.state.value.loading)
    }

    @Test
    fun repositoryFailureIsShownAndLoadingStops() = runTest(dispatcher) {
        val dashboardRepository = FakeDashboardRepository(fail = true)
        val viewModel = DashboardViewModel(
            dashboardRepository,
            FakePropertyRepository(listOf(property("property-a")))
        )

        viewModel.load()
        advanceUntilIdle()

        assertEquals("Dashboard unavailable", viewModel.state.value.error)
        assertFalse(viewModel.state.value.loading)
    }

    private fun property(id: String) = PropertyDto(
        id = id,
        landlordId = "landlord-1",
        name = id,
        fullAddress = "1 Test Street",
        city = "Hyderabad",
        state = "Telangana",
        pinCode = "500001"
    )

    private class FakeDashboardRepository(
        private val fail: Boolean = false
    ) : DashboardRepository {
        val requests = mutableListOf<Pair<String, String?>>()
        var nextExpected = 12000.0

        override suspend fun getSummary(
            billingMonth: String,
            propertyId: String?
        ): DashboardSummaryDto {
            requests += billingMonth to propertyId
            if (fail) error("Dashboard unavailable")
            return DashboardSummaryDto(
                propertyCount = 2,
                roomCount = 8,
                occupiedRooms = 5,
                vacantRooms = 3,
                expected = nextExpected,
                collected = 7000.0,
                outstanding = nextExpected - 7000.0
            )
        }
    }

    private class FakePropertyRepository(
        private val properties: List<PropertyDto>
    ) : PropertyRepository {
        override suspend fun getProperties() = properties
        override suspend fun addProperty(
            requestId: String, name: String, fullAddress: String,
            city: String, state: String, pinCode: String, description: String?
        ): PropertyDto = error("Not used in this test")

        override suspend fun updateProperty(property: PropertyDto): PropertyDto =
            error("Not used in this test")

        override suspend fun getRooms(propertyId: String): List<RoomDto> =
            error("Not used in this test")

        override suspend fun addRoom(
            requestId: String, propertyId: String, roomNumber: String, floor: String?
        ): RoomDto = error("Not used in this test")

        override suspend fun updateRoom(room: RoomDto): RoomDto =
            error("Not used in this test")
    }

}
