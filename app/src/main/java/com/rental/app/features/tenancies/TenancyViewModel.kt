package com.rental.app.features.tenancies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rental.app.data.model.PropertyDto
import com.rental.app.data.model.RoomDto
import com.rental.app.data.model.TenantDto
import com.rental.app.data.model.TenancyDto
import com.rental.app.data.repository.TenancyRepository
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class TenancyCreateRequestKey(
    val tenantId: String,
    val propertyId: String,
    val roomId: String,
    val startDate: String,
    val endDate: String?,
    val monthlyRent: java.math.BigDecimal
)

data class TenancyUiState(
    val tenants: List<TenantDto> = emptyList(),
    val properties: List<PropertyDto> = emptyList(),
    val rooms: List<RoomDto> = emptyList(),
    val tenancies: List<TenancyDto> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val saveSuccessCount: Int = 0
)

data class TenancyFormValues(
    val tenantId: String,
    val propertyId: String,
    val roomId: String,
    val startDate: String,
    val endDate: String,
    val monthlyRent: String
)

enum class RoomOccupancyStatus { OCCUPIED, SCHEDULED, VACANT }

data class RoomOccupancy(
    val room: RoomDto,
    val status: RoomOccupancyStatus,
    val tenancy: TenancyDto? = null
)

object RoomOccupancyCalculator {
    fun calculate(
        rooms: List<RoomDto>,
        tenancies: List<TenancyDto>,
        today: LocalDate = LocalDate.now()
    ): List<RoomOccupancy> = rooms.map { room ->
        val roomTenancies = tenancies.filter { it.roomId == room.id }
        val active = roomTenancies
            .filter { tenancy ->
                val start = runCatching { LocalDate.parse(tenancy.startDate) }.getOrNull()
                val end = tenancy.endDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                start != null && !start.isAfter(today) && (end == null || !end.isBefore(today))
            }
            .maxByOrNull { it.startDate }
        val scheduled = roomTenancies
            .filter { tenancy ->
                val start = runCatching { LocalDate.parse(tenancy.startDate) }.getOrNull()
                start != null && start.isAfter(today)
            }
            .minByOrNull { it.startDate }

        when {
            active != null -> RoomOccupancy(room, RoomOccupancyStatus.OCCUPIED, active)
            scheduled != null -> RoomOccupancy(room, RoomOccupancyStatus.SCHEDULED, scheduled)
            else -> RoomOccupancy(room, RoomOccupancyStatus.VACANT)
        }
    }
}

object TenancyInputValidator {
    fun validate(input: TenancyFormValues, today: LocalDate = LocalDate.now()): String? {
        if (input.tenantId.isBlank()) return "Select a tenant."
        if (input.propertyId.isBlank()) return "Select a property."
        if (input.roomId.isBlank()) return "Select a room."
        val start = runCatching { LocalDate.parse(input.startDate.trim()) }.getOrNull()
            ?: return "Enter a valid move-in date (YYYY-MM-DD)."
        val end = input.endDate.trim().takeIf { it.isNotEmpty() }?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
                ?: return "Enter a valid move-out date (YYYY-MM-DD)."
        }
        if (end != null && end.isBefore(start)) return "Move-out date cannot be before move-in date."
        val rent = input.monthlyRent.trim().toBigDecimalOrNull()
            ?: return "Enter a valid monthly rent."
        if (rent <= java.math.BigDecimal.ZERO) return "Monthly rent must be greater than zero."
        if (rent.scale() > 2) return "Monthly rent can have at most two decimal places."
        // The database column is numeric(12,2): at most 10 integer digits.
        if (rent > java.math.BigDecimal("9999999999.99")) {
            return "Monthly rent cannot exceed 9,999,999,999.99."
        }
        return null
    }
}

class TenancyViewModel(private val repository: TenancyRepository) : ViewModel() {
    private val pendingRequests = mutableMapOf<TenancyCreateRequestKey, String>()
    private val _state = MutableStateFlow(TenancyUiState())
    val state: StateFlow<TenancyUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val tenants = repository.getTenants()
                val properties = repository.getProperties()
                val tenancies = repository.getTenancies()
                val rooms = properties.flatMap { property ->
                    property.id?.let { repository.getRooms(it) }.orEmpty()
                }
                _state.update {
                    it.copy(
                        tenants = tenants,
                        properties = properties,
                        tenancies = tenancies,
                        rooms = rooms,
                        isLoading = false
                    )
                }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(isLoading = false, errorMessage = friendlyMessage(failure)) }
            }
        }
    }

    fun loadRooms(propertyId: String) {
        viewModelScope.launch {
            try {
                val rooms = repository.getRooms(propertyId)
                _state.update { current ->
                    current.copy(rooms = current.rooms.filterNot { it.propertyId == propertyId } + rooms)
                }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(errorMessage = friendlyMessage(failure)) }
            }
        }
    }

    fun addTenancy(input: TenancyFormValues) {
        val error = TenancyInputValidator.validate(input)
        if (error != null) {
            _state.update { it.copy(errorMessage = error) }
            return
        }
        if (_state.value.isSaving) return
        val start = LocalDate.parse(input.startDate.trim())
        val end = input.endDate.trim().ifBlank { null }
        val key = TenancyCreateRequestKey(input.tenantId, input.propertyId, input.roomId, start.toString(), end, input.monthlyRent.trim().toBigDecimal())
        val requestId = pendingRequests.getOrPut(key) { UUID.randomUUID().toString() }
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            try {
                val tenancy = repository.addTenancy(
                    requestId, input.tenantId, input.propertyId, input.roomId,
                    start.toString(), end,
                    input.monthlyRent.trim().toBigDecimal().toDouble()
                )
                pendingRequests.remove(key)
                _state.update {
                    it.copy(
                        tenancies = (it.tenancies.filterNot { item -> item.id == tenancy.id } + tenancy)
                            .sortedByDescending { item -> item.startDate },
                        isSaving = false,
                        successMessage = "Tenancy created successfully.",
                        saveSuccessCount = it.saveSuccessCount + 1
                    )
                }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                val message = if (failure.message.orEmpty().contains("23P01")) {
                    "This room is already assigned during those dates. Choose another room or date range."
                } else friendlyMessage(failure)
                _state.update { it.copy(isSaving = false, errorMessage = message) }
            }
        }
    }

    fun moveOut(tenancy: TenancyDto, endDate: String) {
        val date = runCatching { LocalDate.parse(endDate.trim()) }.getOrNull()
        val start = runCatching { LocalDate.parse(tenancy.startDate) }.getOrNull()
        if (date == null || start == null || date.isBefore(start)) {
            _state.update { it.copy(errorMessage = "Enter a valid move-out date on or after the move-in date.") }
            return
        }
        if (tenancy.endDate != null) {
            _state.update { it.copy(errorMessage = "A move-out date is already recorded for this tenancy.") }
            return
        }
        if (_state.value.isSaving) return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            try {
                val updated = repository.updateEndDate(tenancy.id ?: error("Tenancy ID missing"), date.toString())
                _state.update { current ->
                    current.copy(
                        tenancies = current.tenancies.map { if (it.id == updated.id) updated else it },
                        isSaving = false,
                        successMessage = "Move-out date saved.",
                        saveSuccessCount = current.saveSuccessCount + 1
                    )
                }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(isSaving = false, errorMessage = friendlyMessage(failure)) }
            }
        }
    }

    private fun friendlyMessage(failure: Throwable): String {
        val message = failure.message.orEmpty()
        return when {
            failure is java.io.IOException -> "Connection problem. Check your internet and try again."
            message.contains("23P01") -> "This room is already assigned during those dates."
            message.contains("23503") -> "The selected tenant, property or room is no longer available. Refresh and try again."
            message.contains("42501") -> "You don't have permission to change this tenancy."
            else -> "We couldn't complete that tenancy action. Please try again."
        }
    }
}
