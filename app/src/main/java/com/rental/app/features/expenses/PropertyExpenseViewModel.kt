package com.rental.app.features.expenses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rental.app.data.model.PropertyExpenseDto
import com.rental.app.data.repository.PropertyExpenseRepository
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PropertyExpenseState(
    val propertyId: String? = null,
    val landlordId: String? = null,
    val expenses: List<PropertyExpenseDto> = emptyList(),
    val loading: Boolean = false,
    val saving: Boolean = false,
    val deletingId: String? = null,
    val error: String? = null,
    val message: String? = null
) {
    val total: Double get() = expenses.sumOf { it.amount }
}

object PropertyExpenseValidator {
    val categories = setOf("maintenance", "repairs", "utilities", "taxes", "insurance", "cleaning", "other")
    fun validate(category: String, description: String, amount: String, date: String, today: LocalDate = LocalDate.now()): String? {
        if (category !in categories) return "Choose a valid expense category."
        if (description.isBlank()) return "Enter an expense description."
        val value = amount.trim().toBigDecimalOrNull() ?: return "Enter a valid amount."
        if (value <= BigDecimal.ZERO) return "Amount must be greater than zero."
        if (value.scale().coerceAtLeast(0) > 2) return "Amount can have at most two decimal places."
        val parsed = runCatching { LocalDate.parse(date.trim()) }.getOrNull() ?: return "Enter a valid date (YYYY-MM-DD)."
        if (parsed.isAfter(today)) return "Expense date cannot be in the future."
        return null
    }
}

class PropertyExpenseViewModel(private val repository: PropertyExpenseRepository) : ViewModel() {
    private val _state = MutableStateFlow(PropertyExpenseState())
    val state: StateFlow<PropertyExpenseState> = _state.asStateFlow()

    fun load(propertyId: String, landlordId: String) {
        _state.update { it.copy(propertyId = propertyId, landlordId = landlordId, loading = true, error = null) }
        viewModelScope.launch {
            try {
                val rows = repository.getExpenses(propertyId).sortedWith(compareByDescending<PropertyExpenseDto> { it.expenseDate }.thenByDescending { it.createdAt.orEmpty() })
                _state.update { it.copy(expenses = rows, loading = false) }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(loading = false, error = "Couldn't load property expenses. Check your connection and retry.") }
            }
        }
    }

    fun save(existing: PropertyExpenseDto?, category: String, description: String, amountText: String, date: String, notes: String?) {
        val current = _state.value
        val propertyId = current.propertyId ?: return
        val landlordId = current.landlordId ?: return
        val validation = PropertyExpenseValidator.validate(category, description, amountText, date)
        if (validation != null) { _state.update { it.copy(error = validation) }; return }
        if (current.saving) return
        val dto = PropertyExpenseDto(
            id = existing?.id,
            landlordId = landlordId,
            propertyId = propertyId,
            category = category,
            description = description.trim(),
            amount = amountText.trim().toBigDecimal().toDouble(),
            expenseDate = date.trim(),
            notes = notes?.trim()?.ifBlank { null }
        )
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null, message = null) }
            try {
                val saved = if (existing == null) repository.addExpense(dto) else repository.updateExpense(dto)
                _state.update { it.copy(expenses = (it.expenses.filterNot { row -> row.id == saved.id } + saved).sortedByDescending { row -> row.expenseDate }, saving = false, message = "Expense saved.") }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(saving = false, error = failure.message ?: "Couldn't save expense.") }
            }
        }
    }

    fun delete(expenseId: String) {
        if (_state.value.deletingId != null) return
        viewModelScope.launch {
            _state.update { it.copy(deletingId = expenseId, error = null, message = null) }
            try {
                repository.deleteExpense(expenseId)
                _state.update { it.copy(expenses = it.expenses.filterNot { row -> row.id == expenseId }, deletingId = null, message = "Expense deleted.") }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(deletingId = null, error = failure.message ?: "Couldn't delete expense.") }
            }
        }
    }
}
