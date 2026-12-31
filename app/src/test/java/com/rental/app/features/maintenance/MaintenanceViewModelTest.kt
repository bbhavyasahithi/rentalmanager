package com.rental.app.features.maintenance

import com.rental.app.data.model.MaintenanceRequestDto
import com.rental.app.data.repository.MaintenanceRepository
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MaintenanceViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeMaintenanceRepository
    private lateinit var viewModel: MaintenanceViewModel

    @Before fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeMaintenanceRepository()
        viewModel = MaintenanceViewModel(repository, { "landlord-1" }, { LocalDate.parse("2026-12-30") })
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun loadRequests_populatesState() {
        repository.requests += request()
        viewModel.loadRequests()
        dispatcher.scheduler.runCurrent()
        assertEquals(listOf("m1"), viewModel.state.value.requests.map { it.id })
        assertFalse(viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.errorMessage)
    }

    @Test fun clearRequests_removesLoadedRequestsAndResetsLoadState() {
        repository.requests += request()
        viewModel.loadRequests("p1")
        dispatcher.scheduler.runCurrent()
        assertEquals(1, viewModel.state.value.requests.size)

        viewModel.clearRequests()

        assertEquals(emptyList<MaintenanceRequestDto>(), viewModel.state.value.requests)
        assertFalse(viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.errorMessage)
        assertNull(viewModel.state.value.successMessage)
    }

    @Test fun createRequest_trimsValuesAndAddsCreatedRequest() {
        viewModel.createRequest("p1", " r1 ", "  Tap leak  ", "  Water is leaking  ", "plumbing", "high")
        dispatcher.scheduler.runCurrent()
        assertEquals(1, repository.createCalls)
        assertEquals("landlord-1", repository.created.single().landlordId)
        assertEquals("Tap leak", repository.created.single().title)
        assertEquals("r1", repository.created.single().roomId)
        assertEquals("2026-12-30", repository.created.single().reportedDate)
        assertEquals("m1", viewModel.state.value.requests.single().id)
        assertEquals("Maintenance request created.", viewModel.state.value.successMessage)
    }

    @Test fun createRequest_rejectsInvalidInputWithoutRepositoryCall() {
        viewModel.createRequest("p1", null, "No", "x", "plumbing", "high")
        assertEquals(0, repository.createCalls)
        assertEquals("Title must be 3–120 characters.", viewModel.state.value.errorMessage)
    }

    @Test fun createRequest_rejectsMissingProperty() {
        viewModel.createRequest(" ", null, "Tap leak", "Water is leaking", "plumbing", "high")
        assertEquals(0, repository.createCalls)
        assertEquals("Select a property.", viewModel.state.value.errorMessage)
    }

    @Test fun updateStatus_requiresScheduledDate() {
        viewModel.updateStatus(request(), "scheduled", scheduledDate = null)
        assertEquals(0, repository.statusCalls)
        assertEquals("Choose a scheduled date.", viewModel.state.value.errorMessage)
    }

    @Test fun updateStatus_rejectsDateBeforeReportedDate() {
        viewModel.updateStatus(request(), "scheduled", scheduledDate = "2026-12-29")
        assertEquals(0, repository.statusCalls)
        assertEquals("Maintenance dates cannot be before the reported date.", viewModel.state.value.errorMessage)
    }

    @Test fun updateStatus_persistsAndUpdatesRequest() {
        repository.requests += request()
        viewModel.loadRequests()
        dispatcher.scheduler.runCurrent()
        viewModel.updateStatus(request(), "completed", scheduledDate = null, completedDate = "2026-12-30", resolutionNotes = "Fixed")
        dispatcher.scheduler.runCurrent()
        assertEquals(1, repository.statusCalls)
        assertEquals("completed", viewModel.state.value.requests.single().status)
        assertEquals("Fixed", viewModel.state.value.requests.single().resolutionNotes)
    }

    @Test fun deleteRequest_removesRequestAfterRepositorySuccess() {
        repository.requests += request()
        viewModel.loadRequests()
        dispatcher.scheduler.runCurrent()
        viewModel.deleteRequest(request())
        dispatcher.scheduler.runCurrent()
        assertEquals(1, repository.deleteCalls)
        assertEquals(emptyList<MaintenanceRequestDto>(), viewModel.state.value.requests)
    }

    private fun request() = MaintenanceRequestDto(
        id = "m1", landlordId = "landlord-1", propertyId = "p1",
        title = "Tap leak", description = "Water is leaking",
        category = "plumbing", priority = "high", reportedDate = "2026-12-30"
    )
}

private class FakeMaintenanceRepository : MaintenanceRepository {
    val requests = mutableListOf<MaintenanceRequestDto>()
    val created = mutableListOf<MaintenanceRequestDto>()
    var createCalls = 0
    var statusCalls = 0
    var deleteCalls = 0

    override suspend fun getRequests(propertyId: String?): List<MaintenanceRequestDto> =
        requests.filter { propertyId == null || it.propertyId == propertyId }

    override suspend fun create(request: MaintenanceRequestDto): MaintenanceRequestDto {
        createCalls++
        val createdRequest = request.copy(id = "m1")
        created += createdRequest
        return createdRequest
    }

    override suspend fun update(request: MaintenanceRequestDto): MaintenanceRequestDto = request

    override suspend fun updateStatus(
        id: String, status: String, scheduledDate: String?, completedDate: String?, resolutionNotes: String?
    ): MaintenanceRequestDto {
        statusCalls++
        val existing = requests.firstOrNull { it.id == id }
            ?: error("Maintenance request not found.")
        val updated = existing.copy(
            status = status, scheduledDate = scheduledDate,
            completedDate = completedDate, resolutionNotes = resolutionNotes
        )
        requests.replaceAll { if (it.id == id) updated else it }
        return updated
    }

    override suspend fun delete(id: String) {
        deleteCalls++
        requests.removeAll { it.id == id }
    }
}
