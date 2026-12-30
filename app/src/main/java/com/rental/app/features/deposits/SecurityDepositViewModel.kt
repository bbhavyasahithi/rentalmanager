package com.rental.app.features.deposits

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rental.app.data.model.SecurityDepositDto
import com.rental.app.data.repository.SecurityDepositRepository
import java.math.BigDecimal
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SecurityDepositState(
    val tenancyId: String? = null,
    val transactions: List<SecurityDepositDto> = emptyList(),
    val loading: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val message: String? = null
) {
    val balance: Double
        get() = transactions.sumOf { if (it.transactionType == "received") it.amount else -it.amount }
}

object SecurityDepositValidator {
    fun validate(type: String, amount: String, date: String, reason: String, balance: Double, today: LocalDate = LocalDate.now()): String? {
        if (type !in setOf("received", "deduction", "refund")) return "Choose a deposit transaction type."
        val value = amount.trim().toBigDecimalOrNull() ?: return "Enter a valid amount."
        if (value <= BigDecimal.ZERO) return "Amount must be greater than zero."
        if (value.scale() > 2) return "Amount can have at most two decimal places."
        val parsedDate = runCatching { LocalDate.parse(date.trim()) }.getOrNull()
            ?: return "Enter a valid date (YYYY-MM-DD)."
        if (parsedDate.isAfter(today)) return "Date cannot be in the future."
        if (type != "received" && reason.isBlank()) return "A reason is required."
        if (type != "received" && value.toDouble() > balance + 0.000001) return "Amount exceeds the available deposit balance."
        return null
    }
}

class SecurityDepositViewModel(private val repository: SecurityDepositRepository) : ViewModel() {
    private val _state = MutableStateFlow(SecurityDepositState())
    val state: StateFlow<SecurityDepositState> = _state.asStateFlow()
    private val requestKeys = mutableMapOf<String, String>()

    fun load(tenancyId: String) {
        viewModelScope.launch {
            _state.update { it.copy(tenancyId = tenancyId, loading = true, error = null) }
            try {
                val rows = repository.getTransactions(tenancyId).sortedWith(compareBy<SecurityDepositDto> { it.transactionDate }.thenBy { it.createdAt.orEmpty() })
                _state.update { it.copy(transactions = rows, loading = false) }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(loading = false, error = "Couldn't load deposit history. Check your connection and retry.") }
            }
        }
    }

    fun record(type: String, amount: String, date: String, reason: String) {
        val current = _state.value
        val tenancyId = current.tenancyId ?: return
        val error = SecurityDepositValidator.validate(type, amount, date, reason, current.balance)
        if (error != null) {
            _state.update { it.copy(error = error) }
            return
        }
        if (current.saving) return
        val key = listOf(tenancyId, type, amount.trim(), date.trim(), reason.trim()).joinToString("|")
        val requestId = requestKeys.getOrPut(key) { UUID.randomUUID().toString() }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, error = null, message = null) }
            try {
                val row = repository.recordTransaction(tenancyId, type, amount.trim().toBigDecimal().toDouble(), date.trim(), reason.trim().ifBlank { null }, requestId)
                requestKeys.remove(key)
                _state.update { it.copy(transactions = (it.transactions.filterNot { old -> old.id == row.id } + row).sortedBy { it.transactionDate }, saving = false, message = "Deposit transaction saved.") }
            } catch (failure: Throwable) {
                if (failure is CancellationException) throw failure
                _state.update { it.copy(saving = false, error = "Couldn't save this deposit transaction. Review the balance and try again.") }
            }
        }
    }
}
