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

data class PropertyUiState(
    val properties: List<PropertyDto> = emptyList(),
    val roomsByProperty: Map<String, List<RoomDto>> = emptyMap(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

class PropertyViewModel(
    private val repository: PropertyRepository
) : ViewModel() {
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
        if (name.isBlank() || fullAddress.isBlank() || city.isBlank() ||
            state.isBlank() || !pinCode.matches(Regex("^[1-9][0-9]{5}$"))
        ) {
            _state.update { it.copy(errorMessage = "Enter all required property details and a valid six-digit PIN code.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching {
                repository.addProperty(name, fullAddress, city, state, pinCode, description)
            }.onSuccess { created ->
                _state.update { it.copy(properties = it.properties + created, isSaving = false) }
            }.onFailure { failure ->
                _state.update { it.copy(isSaving = false, errorMessage = friendlyMessage(failure)) }
            }
        }
    }

    fun updateProperty(property: PropertyDto) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching { repository.updateProperty(property) }
                .onSuccess { updated ->
                    _state.update { current ->
                        current.copy(
                            properties = current.properties.map { if (it.id == updated.id) updated else it },
                            isSaving = false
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
        if (roomNumber.isBlank()) {
            _state.update { it.copy(errorMessage = "Enter a room name or number.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching { repository.addRoom(propertyId, roomNumber, floor) }
                .onSuccess { room ->
                    _state.update { current ->
                        val existing = current.roomsByProperty[propertyId].orEmpty()
                        current.copy(
                            roomsByProperty = current.roomsByProperty + (propertyId to (existing + room)),
                            isSaving = false
                        )
                    }
                }
                .onFailure { failure ->
                    _state.update { it.copy(isSaving = false, errorMessage = friendlyMessage(failure)) }
                }
        }
    }

    fun updateRoom(room: RoomDto) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null) }
            runCatching { repository.updateRoom(room) }
                .onSuccess { updated ->
                    _state.update { current ->
                        val existing = current.roomsByProperty[updated.propertyId].orEmpty()
                        current.copy(
                            roomsByProperty = current.roomsByProperty +
                                (updated.propertyId to existing.map { if (it.id == updated.id) updated else it }),
                            isSaving = false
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

    private fun friendlyMessage(failure: Throwable): String =
        when (failure) {
            is java.io.IOException -> "Network issue. Check your connection and try again."
            else -> "We couldn't save or load this information. Please try again."
        }
}
