package com.rental.app.features.tenants

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rental.app.data.model.TenantDto
import com.rental.app.data.repository.TenantRepository
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class TenantCreateRequestKey(
    val fullName: String,
    val phone: String,
    val email: String?,
    val alternateContact: String?,
    val notes: String?
)

data class TenantUiState(
    val tenants: List<TenantDto> = emptyList(),
    val isLoading: Boolean = false,
    val hasLoaded: Boolean = false,
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val saveSuccessCount: Int = 0
)

class TenantViewModel(
    private val repository: TenantRepository
) : ViewModel() {
    private val pendingRequests = mutableMapOf<TenantCreateRequestKey, String>()
    private val _state = MutableStateFlow(TenantUiState())
    val state: StateFlow<TenantUiState> = _state.asStateFlow()

    fun loadTenants() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                val tenants = repository.getTenants()
                _state.update { it.copy(tenants = tenants, isLoading = false, hasLoaded = true) }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(isLoading = false, errorMessage = friendlyMessage(failure)) }
            }
        }
    }

    fun addTenant(input: TenantFormValues) {
        val validation = TenantInputValidator.validate(input)
        if (!validation.isValid) {
            _state.update { it.copy(errorMessage = validation.errors.values.firstOrNull()) }
            return
        }
        if (_state.value.isSaving) return
        val values = validation.values
        val key = TenantCreateRequestKey(values.fullName, values.phone, values.email.ifBlank { null }, values.alternateContact.ifBlank { null }, values.notes.ifBlank { null })
        val requestId = pendingRequests.getOrPut(key) { UUID.randomUUID().toString() }

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            try {
                val created = repository.addTenant(
                    requestId, values.fullName, values.phone,
                    values.email.ifBlank { null },
                    values.alternateContact.ifBlank { null },
                    values.notes.ifBlank { null }
                )
                pendingRequests.remove(key)
                _state.update {
                    it.copy(
                        tenants = (it.tenants.filterNot { tenant -> tenant.id == created.id } + created)
                            .sortedBy { tenant -> tenant.fullName.lowercase() },
                        isSaving = false,
                        successMessage = "Tenant added successfully.",
                        saveSuccessCount = it.saveSuccessCount + 1
                    )
                }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(isSaving = false, errorMessage = friendlyMessage(failure)) }
            }
        }
    }

    fun updateTenant(tenant: TenantDto, input: TenantFormValues) {
        val validation = TenantInputValidator.validate(input)
        if (!validation.isValid) {
            _state.update { it.copy(errorMessage = validation.errors.values.firstOrNull()) }
            return
        }
        if (_state.value.isSaving) return
        val values = validation.values
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null, successMessage = null) }
            try {
                val updated = repository.updateTenant(
                    tenant.copy(
                        fullName = values.fullName,
                        phone = values.phone,
                        email = values.email.ifBlank { null },
                        alternateContact = values.alternateContact.ifBlank { null },
                        notes = values.notes.ifBlank { null }
                    )
                )
                _state.update { current ->
                    current.copy(
                        tenants = current.tenants.map { if (it.id == updated.id) updated else it }
                            .sortedBy { it.fullName.lowercase() },
                        isSaving = false,
                        successMessage = "Tenant details updated.",
                        saveSuccessCount = current.saveSuccessCount + 1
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
            failure is java.io.IOException ->
                "Connection problem. Check your internet and try again. Your entries are still here."
            details.contains("23505") || details.contains("duplicate", ignoreCase = true) ->
                "This tenant record already exists. Refresh the list and try again."
            details.contains("42501") || details.contains("permission", ignoreCase = true) ->
                "You don't have permission to change this tenant."
            details.contains("session", ignoreCase = true) ->
                "Your session has expired. Please sign in again."
            else -> "We couldn't save or load tenant details. Please try again."
        }
    }
}
