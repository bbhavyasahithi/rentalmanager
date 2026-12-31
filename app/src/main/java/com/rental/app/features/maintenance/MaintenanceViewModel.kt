package com.rental.app.features.maintenance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rental.app.data.model.MaintenanceRequestDto
import com.rental.app.data.model.MaintenanceRequestValidator
import com.rental.app.data.repository.MaintenanceRepository
import com.rental.app.time.BusinessClock
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MaintenanceUiState(
    val requests: List<MaintenanceRequestDto> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val saveSuccessCount: Int = 0
)

class MaintenanceViewModel(
    private val repository: MaintenanceRepository,
    private val landlordIdProvider: () -> String,
    private val today: () -> LocalDate = BusinessClock::today
) : ViewModel() {
    private val _state = MutableStateFlow(MaintenanceUiState())
    val state: StateFlow<MaintenanceUiState> = _state.asStateFlow()

    fun loadRequests(propertyId: String? = null) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val requests = repository.getRequests(propertyId)
                _state.update { it.copy(requests = requests, isLoading = false) }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(isLoading = false, errorMessage = friendlyMessage(failure)) }
            }
        }
    }

    fun clearRequests() {
        _state.update {
            it.copy(
                requests = emptyList(),
                isLoading = false,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun createRequest(
        propertyId: String,
        roomId: String?,
        title: String,
        description: String,
        category: String,
        priority: String,
        reportedDate: String = today().toString()
    ) {
        val cleanTitle = title.trim()
        val cleanDescription = description.trim()
        val cleanCategory = category.trim()
        val cleanPriority = priority.trim()
        val cleanReportedDate = reportedDate.trim()
        val validation = MaintenanceRequestValidator.validate(
            cleanTitle, cleanDescription, cleanCategory, cleanPriority, cleanReportedDate, today()
        )
        if (propertyId.isBlank()) {
            _state.update { it.copy(errorMessage = "Select a property.") }
            return
        }
        if (validation != null) {
            _state.update { it.copy(errorMessage = validation) }
            return
        }
        if (_state.value.isSaving) return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            try {
                val created = repository.create(
                    MaintenanceRequestDto(
                        id = UUID.randomUUID().toString(),
                        landlordId = landlordIdProvider(),
                        propertyId = propertyId,
                        roomId = roomId?.trim()?.ifBlank { null },
                        title = cleanTitle,
                        description = cleanDescription,
                        category = cleanCategory,
                        priority = cleanPriority,
                        reportedDate = cleanReportedDate
                    )
                )
                _state.update {
                    it.copy(
                        requests = (it.requests.filterNot { item -> item.id == created.id } + created)
                            .sortedByDescending { item -> item.reportedDate },
                        isSaving = false,
                        successMessage = "Maintenance request created.",
                        saveSuccessCount = it.saveSuccessCount + 1
                    )
                }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(isSaving = false, errorMessage = friendlyMessage(failure)) }
            }
        }
    }

    fun updateStatus(
        request: MaintenanceRequestDto,
        status: String,
        scheduledDate: String? = request.scheduledDate,
        completedDate: String? = null,
        resolutionNotes: String? = request.resolutionNotes
    ) {
        if (request.id.isNullOrBlank()) {
            _state.update { it.copy(errorMessage = "Maintenance request ID is missing.") }
            return
        }
        if (status !in MaintenanceRequestValidator.statuses) {
            _state.update { it.copy(errorMessage = "Choose a valid maintenance status.") }
            return
        }
        val scheduledInput = scheduledDate?.trim()?.ifBlank { null }
        val completedInput = completedDate?.trim()?.ifBlank { null }
        val scheduled = if (status in setOf("scheduled", "in_progress", "completed")) scheduledInput else null
        val completed = if (status == "completed") completedInput else null
        val notes = resolutionNotes?.trim()?.ifBlank { null }
        if (status == "scheduled" && scheduled == null) {
            _state.update { it.copy(errorMessage = "Choose a scheduled date.") }
            return
        }
        if (status == "completed" && completed == null) {
            _state.update { it.copy(errorMessage = "Enter the completion date.") }
            return
        }
        val reported = runCatching { LocalDate.parse(request.reportedDate) }.getOrNull()
        val scheduledValue = scheduled?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val completedValue = completed?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if ((scheduled != null && scheduledValue == null) || (completed != null && completedValue == null)) {
            _state.update { it.copy(errorMessage = "Enter valid maintenance dates.") }
            return
        }
        if (reported == null || (scheduledValue != null && scheduledValue.isBefore(reported)) ||
            (completedValue != null && completedValue.isBefore(reported))
        ) {
            _state.update { it.copy(errorMessage = "Maintenance dates cannot be before the reported date.") }
            return
        }
        if (_state.value.isSaving) return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            try {
                val updated = repository.updateStatus(request.id, status, scheduled, completed, notes)
                _state.update { current ->
                    current.copy(
                        requests = current.requests.map { if (it.id == updated.id) updated else it },
                        isSaving = false,
                        successMessage = "Maintenance request updated.",
                        saveSuccessCount = current.saveSuccessCount + 1
                    )
                }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(isSaving = false, errorMessage = friendlyMessage(failure)) }
            }
        }
    }

    fun deleteRequest(request: MaintenanceRequestDto) {
        val id = request.id
        if (id.isNullOrBlank()) {
            _state.update { it.copy(errorMessage = "Maintenance request ID is missing.") }
            return
        }
        if (_state.value.isSaving) return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            try {
                repository.delete(id)
                _state.update {
                    it.copy(
                        requests = it.requests.filterNot { item -> item.id == id },
                        isSaving = false,
                        successMessage = "Maintenance request deleted.",
                        saveSuccessCount = it.saveSuccessCount + 1
                    )
                }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(isSaving = false, errorMessage = friendlyMessage(failure)) }
            }
        }
    }

    fun clearMessages() {
        _state.update { it.copy(errorMessage = null, successMessage = null) }
    }

    private fun friendlyMessage(failure: Throwable): String {
        val details = failure.message.orEmpty()
        return when {
            failure is java.io.IOException -> "Connection problem. Check your internet and try again."
            details.contains("42501") || details.contains("permission", ignoreCase = true) ->
                "You don't have permission to change this maintenance request."
            details.contains("session", ignoreCase = true) ->
                "Your session has expired. Please sign in again."
            else -> "We couldn't save or load maintenance requests. Please try again."
        }
    }
}
