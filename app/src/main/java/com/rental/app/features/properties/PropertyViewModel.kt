package com.rental.app.features.properties

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rental.app.data.model.PropertyDto
import com.rental.app.data.model.RoomDto
import com.rental.app.data.repository.PropertyRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

internal data class PropertyCreateRequestKey(
    val name: String,
    val fullAddress: String,
    val city: String,
    val state: String,
    val pinCode: String,
    val description: String?
)

internal data class RoomCreateRequestKey(
    val propertyId: String,
    val roomNumber: String,
    val floor: String?
)

data class PropertyUiState(
    val properties: List<PropertyDto> = emptyList(),
    val roomsByProperty: Map<String, List<RoomDto>> = emptyMap(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val saveSuccessCount: Int = 0
)

class PropertyViewModel(
    private val repository: PropertyRepository
) : ViewModel() {
    private val pendingPropertyRequests = mutableMapOf<PropertyCreateRequestKey, String>()
    private val pendingRoomRequests = mutableMapOf<RoomCreateRequestKey, String>()
    private val _state = MutableStateFlow(PropertyUiState())
    val state: StateFlow<PropertyUiState> = _state.asStateFlow()

    fun loadProperties() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { repository.getProperties() }
                .onSuccess { properties ->
                    _state.update { it.copy(properties = properties, isLoading = false) }
                }
                .onFailure { failure ->
                    _state.update {
                        it.copy(isLoading = false, errorMessage = friendlyMessage(failure))
                    }
                }
        }
    }

    fun addProperty(
        name: String,
        fullAddress: String,
        city: String,
        state: String,
        pinCode: String,
        description: String? = null
    ) {
        val cleanName = name.trim()
        val cleanAddress = fullAddress.trim()
        val cleanCity = city.trim()
        val cleanState = state.trim()
        val cleanPin = pinCode.trim()
        val cleanDescription = description?.trim()?.ifBlank { null }
        if (cleanName.isBlank() || cleanAddress.isBlank() || cleanCity.isBlank() ||
            cleanState.isBlank() || !cleanPin.matches(Regex("^[1-9][0-9]{5}$"))
        ) {
            _state.update { it.copy(errorMessage = "Enter all required property details and a valid six-digit PIN code.") }
            return
        }
        if (_state.value.isSaving) return
        val requestKey = PropertyCreateRequestKey(cleanName, cleanAddress, cleanCity, cleanState, cleanPin, cleanDescription)
        val requestId = pendingPropertyRequests.getOrPut(requestKey) { UUID.randomUUID().toString() }
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                repository.addProperty(requestId, cleanName, cleanAddress, cleanCity, cleanState, cleanPin, cleanDescription)
            }.onSuccess { created ->
                pendingPropertyRequests.remove(requestKey)
                _state.update { it.copy(properties = it.properties + created, isSaving = false, successMessage = "Property saved successfully.", saveSuccessCount = it.saveSuccessCount + 1) }
            }.onFailure { failure ->
                _state.update { it.copy(isSaving = false, errorMessage = friendlyMessage(failure)) }
            }
        }
    }

    fun updateProperty(property: PropertyDto) {
        if (property.name.isBlank() || property.fullAddress.isBlank() || property.city.isBlank() ||
            property.state.isBlank() || !property.pinCode.trim().matches(Regex("^[1-9][0-9]{5}$"))
        ) {
            _state.update { it.copy(errorMessage = "Enter all required property details and a valid six-digit PIN code.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching { repository.updateProperty(property.copy(name = property.name.trim(), fullAddress = property.fullAddress.trim(), city = property.city.trim(), state = property.state.trim(), pinCode = property.pinCode.trim(), description = property.description?.trim()?.ifBlank { null })) }
                .onSuccess { updated ->
                    _state.update { current ->
                        current.copy(
                            properties = current.properties.map { if (it.id == updated.id) updated else it },
                            isSaving = false,
                            successMessage = "Property updated successfully.",
                            saveSuccessCount = current.saveSuccessCount + 1
                        )
                    }
                }
                .onFailure { failure ->
                    _state.update { it.copy(isSaving = false, errorMessage = friendlyMessage(failure)) }
                }
        }
    }

    fun loadRooms(propertyId: String) {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching { repository.getRooms(propertyId) }
                .onSuccess { rooms ->
                    _state.update { it.copy(roomsByProperty = it.roomsByProperty + (propertyId to rooms), isLoading = false) }
                }
                .onFailure { failure ->
                    _state.update { it.copy(isLoading = false, errorMessage = friendlyMessage(failure)) }
                }
        }
    }

    fun addRoom(propertyId: String, roomNumber: String, floor: String? = null) {
        if (roomNumber.trim().isBlank()) {
            _state.update { it.copy(errorMessage = "Enter a room name or number.") }
            return
        }
        if (_state.value.isSaving) return
        val cleanNumber = roomNumber.trim()
        val cleanFloor = floor?.trim()?.ifBlank { null }
        val requestKey = RoomCreateRequestKey(propertyId, cleanNumber, cleanFloor)
        val requestId = pendingRoomRequests.getOrPut(requestKey) { UUID.randomUUID().toString() }
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching { repository.addRoom(requestId, propertyId, cleanNumber, cleanFloor) }
                .onSuccess { room ->
                    pendingRoomRequests.remove(requestKey)
                    _state.update { current ->
                        val existing = current.roomsByProperty[propertyId].orEmpty()
                        current.copy(
                            roomsByProperty = current.roomsByProperty + (propertyId to (existing + room)),
                            isSaving = false,
                            successMessage = "Room added successfully.",
                            saveSuccessCount = current.saveSuccessCount + 1
                        )
                    }
                }
                .onFailure { failure ->
                    _state.update { it.copy(isSaving = false, errorMessage = friendlyMessage(failure)) }
                }
        }
    }

    fun updateRoom(room: RoomDto) {
        val cleanNumber = room.roomNumber.trim()
        if (cleanNumber.isBlank()) {
            _state.update { it.copy(errorMessage = "Enter a room name or number.") }
            return
        }
        if (_state.value.isSaving) return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching { repository.updateRoom(room.copy(roomNumber = cleanNumber, floor = room.floor?.trim()?.ifBlank { null })) }
                .onSuccess { updated ->
                    _state.update { current ->
                        val existing = current.roomsByProperty[updated.propertyId].orEmpty()
                        current.copy(
                            roomsByProperty = current.roomsByProperty +
                                (updated.propertyId to existing.map { if (it.id == updated.id) updated else it }),
                            isSaving = false,
                            successMessage = "Room updated successfully.",
                            saveSuccessCount = current.saveSuccessCount + 1
                        )
                    }
                }
                .onFailure { failure ->
                    _state.update { it.copy(isSaving = false, errorMessage = friendlyMessage(failure)) }
                }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun friendlyMessage(failure: Throwable): String {
        val details = failure.message.orEmpty()
        return when {
            failure is java.io.IOException ->
                "Network issue. Check your connection and try again. Your entries are still here."
            details.contains("23505") || details.contains("duplicate key", ignoreCase = true) ||
                details.contains("unique constraint", ignoreCase = true) ->
                "That room number is already used in this property. Choose a different one."
            details.contains("42501") || details.contains("permission", ignoreCase = true) ->
                "You don't have permission to change this record."
            else -> "We couldn't save or load this information. Please try again. Your entries are still here."
        }
    }
}
