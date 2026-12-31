package com.rental.app.features.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rental.app.data.model.DashboardSummaryDto
import com.rental.app.data.model.PropertyDto
import com.rental.app.data.repository.DashboardRepository
import com.rental.app.data.repository.PropertyRepository
import com.rental.app.time.BusinessClock
import java.time.YearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val month: String = BusinessClock.currentMonth().toString() + "-01",
    val properties: List<PropertyDto> = emptyList(),
    val selectedPropertyId: String? = null,
    val summary: DashboardSummaryDto? = null,
    val loading: Boolean = false,
    val error: String? = null
)

class DashboardViewModel(
    private val dashboardRepository: DashboardRepository,
    private val propertyRepository: PropertyRepository
) : ViewModel() {
    private var refreshVersion = 0
    private val _state = MutableStateFlow(DashboardUiState())
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    fun load() {
        refresh(loadProperties = true)
    }

    fun selectProperty(propertyId: String?) {
        if (propertyId != null && _state.value.properties.none { it.id == propertyId }) return
        _state.update { it.copy(selectedPropertyId = propertyId) }
        refresh(loadProperties = false)
    }

    fun shiftMonth(offset: Long) {
        val current = runCatching { YearMonth.parse(_state.value.month.take(7)) }.getOrElse { BusinessClock.currentMonth() }
        _state.update { it.copy(month = current.plusMonths(offset).toString() + "-01") }
        refresh(loadProperties = false)
    }

    private fun refresh(loadProperties: Boolean) {
        val requestVersion = ++refreshVersion
        val snapshot = _state.value
        _state.update { it.copy(loading = true, error = null, summary = null) }
        viewModelScope.launch {
            try {
                val properties = if (loadProperties) propertyRepository.getProperties() else snapshot.properties
                val selectedId = snapshot.selectedPropertyId?.takeIf { id -> properties.any { it.id == id } }
                val summary = dashboardRepository.getSummary(snapshot.month, selectedId)
                if (requestVersion == refreshVersion) {
                    _state.update {
                        it.copy(properties = properties, selectedPropertyId = selectedId, summary = summary, loading = false)
                    }
                }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                if (requestVersion == refreshVersion) {
                    _state.update { it.copy(error = failure.message ?: "Unable to load dashboard.") }
                }
            } finally {
                if (requestVersion == refreshVersion) {
                    _state.update { it.copy(loading = false) }
                }
            }
        }
    }
}
