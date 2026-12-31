package com.rental.app.features.utilities

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rental.app.data.model.UtilityMeterDto
import com.rental.app.data.model.UtilityReadingDto
import com.rental.app.data.model.TenancyDto
import com.rental.app.data.model.TenantDto
import com.rental.app.data.repository.UtilityRepository
import com.rental.app.time.BusinessClock
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UtilityState(
    val propertyId: String? = null,
    val landlordId: String? = null,
    val meters: List<UtilityMeterDto> = emptyList(),
    val tenancies: List<TenancyDto> = emptyList(),
    val tenants: List<TenantDto> = emptyList(),
    val billedReadingIds: Set<String> = emptySet(),
    val readingsByMeter: Map<String, List<UtilityReadingDto>> = emptyMap(),
    val loading: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val message: String? = null
)

object UtilityValidator {
    fun validateMeter(type: String, name: String, rate: String): String? {
        if (type !in setOf("electricity", "water")) return "Choose electricity or water."
        if (name.isBlank()) return "Enter a meter name."
        val value = rate.toBigDecimalOrNull() ?: return "Enter a valid per-unit rate."
        if (value <= BigDecimal.ZERO || value.scale().coerceAtLeast(0) > 4) return "Rate must be positive with up to four decimal places."
        return null
    }

    fun validateReading(previous: String, current: String, date: String, today: LocalDate = BusinessClock.today()): String? {
        val before = previous.toBigDecimalOrNull() ?: return "Enter the previous meter reading."
        val after = current.toBigDecimalOrNull() ?: return "Enter the current meter reading."
        if (before < BigDecimal.ZERO || after < before) return "Current reading cannot be lower than previous reading."
        if (before.scale().coerceAtLeast(0) > 3 || after.scale().coerceAtLeast(0) > 3) return "Readings can have at most three decimal places."
        val parsed = runCatching { LocalDate.parse(date) }.getOrNull() ?: return "Enter a valid date (YYYY-MM-DD)."
        if (parsed.isAfter(today)) return "Reading date cannot be in the future."
        return null
    }
}

class UtilityViewModel(private val repository: UtilityRepository) : ViewModel() {
    private var loadVersion = 0
    private val _state = MutableStateFlow(UtilityState())
    val state: StateFlow<UtilityState> = _state.asStateFlow()

    fun load(propertyId: String, landlordId: String) {
        val requestVersion = ++loadVersion
        _state.update {
            it.copy(
                propertyId = propertyId,
                landlordId = landlordId,
                meters = emptyList(),
                tenancies = emptyList(),
                tenants = emptyList(),
                billedReadingIds = emptySet(),
                readingsByMeter = emptyMap(),
                loading = true,
                error = null,
                message = null
            )
        }
        viewModelScope.launch {
            try {
                val meters = repository.getMeters(propertyId)
                val readings = meters.mapNotNull { meter -> meter.id?.let { id -> id to repository.getReadings(id) } }.toMap()
                val charges = repository.getCharges()
                val tenancies = repository.getTenancies(propertyId)
                val tenants = repository.getTenants()
                if (requestVersion == loadVersion) {
                    _state.update {
                        it.copy(
                            meters = meters,
                            readingsByMeter = readings,
                            tenancies = tenancies,
                            tenants = tenants,
                            billedReadingIds = charges.mapTo(mutableSetOf()) { charge -> charge.readingId },
                            loading = false
                        )
                    }
                }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                if (requestVersion == loadVersion) {
                    _state.update { it.copy(loading = false, error = failure.message ?: "Couldn't load utility meters.") }
                }
            }
        }
    }

    fun addMeter(type: String, name: String, rate: String) {
        val s = _state.value
        val property = s.propertyId ?: return
        val owner = s.landlordId ?: return
        UtilityValidator.validateMeter(type, name, rate)?.let { error -> _state.update { it.copy(error = error) }; return }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null, message = null) }
            try {
                val meter = repository.addMeter(UtilityMeterDto(landlordId = owner, propertyId = property, utilityType = type, meterName = name.trim(), ratePerUnit = rate.toDouble()))
                _state.update { it.copy(meters = it.meters + meter, saving = false, message = "Meter added.") }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(saving = false, error = failure.message ?: "Couldn't add meter.") }
            }
        }
    }

    fun addReading(meter: UtilityMeterDto, previous: String, current: String, date: String, notes: String?) {
        val owner = _state.value.landlordId ?: return
        UtilityValidator.validateReading(previous, current, date)?.let { error -> _state.update { it.copy(error = error) }; return }
        if (_state.value.saving) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null, message = null) }
            try {
                val row = repository.addReading(UtilityReadingDto(
                    landlordId = owner, meterId = requireNotNull(meter.id), readingDate = date,
                    previousReading = previous.toDouble(), currentReading = current.toDouble(),
                    ratePerUnit = meter.ratePerUnit, notes = notes?.trim()?.ifBlank { null }
                ))
                _state.update { it.copy(readingsByMeter = it.readingsByMeter + (meter.id!! to (listOf(row) + it.readingsByMeter[meter.id].orEmpty())), saving = false, message = "Reading saved. Charge: ₹${"%.2f".format(row.totalCharge ?: 0.0)}") }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(saving = false, error = failure.message ?: "Couldn't save meter reading.") }
            }
        }
    }

    fun billReading(reading: UtilityReadingDto, tenancyId: String) {
        if (_state.value.saving) return
        val readingId = reading.id ?: return
        val month = reading.readingDate.take(7) + "-01"
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null, message = null) }
            try {
                repository.billReading(readingId, tenancyId, month)
                _state.update { it.copy(saving = false, billedReadingIds = it.billedReadingIds + readingId, message = "Utility charge added to the selected tenancy's rent balance.") }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(saving = false, error = failure.message ?: "Couldn't bill this utility reading.") }
            }
        }
    }
}
