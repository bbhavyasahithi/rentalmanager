package com.rental.app.features.rent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rental.app.data.model.PaymentDto
import com.rental.app.data.model.PaymentReversalDto
import com.rental.app.data.model.RentRecordDto
import com.rental.app.data.repository.RentRepository
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
data class RentUiState(
 val month: String = YearMonth.now().toString() + "-01",
 val records: List<RentRecordDto> = emptyList(),
 val payments: List<PaymentDto> = emptyList(),
 val reversals: List<PaymentReversalDto> = emptyList(),
 val loading: Boolean = false,
 val generating: Boolean = false,
 val savingPayment: Boolean = false,
 val reversingPayment: Boolean = false,
 val error: String? = null,
 val message: String? = null
)
data class RentRecordSummary(val record: RentRecordDto, val paid: Double, val outstanding: Double, val status: String)
class RentViewModel(private val repository: RentRepository) : ViewModel() {
 private val _state = MutableStateFlow(RentUiState())
 val state: StateFlow<RentUiState> = _state.asStateFlow()
 fun load(month: String = _state.value.month) {
  _state.update { it.copy(month = month, loading = true, error = null, message = null) }
  viewModelScope.launch {
   try {
    val records = repository.getRentRecords(month)
    val payments = repository.getPayments()
    val reversals = repository.getReversals()
    _state.update { it.copy(records = records, payments = payments, reversals = reversals, loading = false) }
   } catch (failure: Throwable) {
    if (failure is CancellationException) throw failure
    _state.update { it.copy(loading = false, error = failure.message ?: "Unable to load rent records.") }
   }
  }
 }
 fun shiftMonth(offset: Long) {
  val current = runCatching { YearMonth.parse(_state.value.month.take(7)) }.getOrElse { YearMonth.now() }
  load(current.plusMonths(offset).toString() + "-01")
 }
 fun generate() {
  if (_state.value.generating) return
  val month = _state.value.month
  viewModelScope.launch {
   _state.update { it.copy(generating = true, error = null, message = null) }
   try {
    val count = repository.generateMonthlyRentRecords(month)
    val records = repository.getRentRecords(month)
    _state.update { it.copy(records = records, generating = false, message = if (count == 0) "No new records were needed." else count.toString() + " rent record(s) generated.") }
   } catch (failure: Throwable) {
    if (failure is CancellationException) throw failure
    _state.update { it.copy(generating = false, error = failure.message ?: "Unable to generate rent records.") }
   }
  }
 }
 fun recordPayment(recordId: String, amountText: String, date: String, method: String, reference: String, idempotencyKey: String) {
  if (_state.value.savingPayment) return
  val amount = amountText.trim().toBigDecimalOrNull()
  if (amount == null || amount <= java.math.BigDecimal.ZERO || amount.scale().coerceAtLeast(0) > 2) {
   _state.update { it.copy(error = "Enter a positive amount with up to 2 decimal places.") }; return
  }
  val parsedDate = runCatching { LocalDate.parse(date) }.getOrNull()
  if (parsedDate == null || parsedDate.isAfter(LocalDate.now())) {
   _state.update { it.copy(error = "Enter a valid payment date that is not in the future.") }; return
  }
  viewModelScope.launch {
   _state.update { it.copy(savingPayment = true, error = null, message = null) }
   try {
    repository.recordPayment(recordId, amount.toDouble(), date, idempotencyKey, method.ifBlank { null }, reference.ifBlank { null })
    val payments = repository.getPayments()
    val reversals = repository.getReversals()
    _state.update { it.copy(payments = payments, reversals = reversals, savingPayment = false, message = "Payment recorded successfully.") }
   } catch (failure: Throwable) {
    if (failure is CancellationException) throw failure
    _state.update { it.copy(savingPayment = false, error = failure.message ?: "Unable to record payment.") }
   }
  }
 }
 fun reversePayment(paymentId: String, reason: String) {
  if (_state.value.reversingPayment) return
  val cleanReason = reason.trim()
  if (cleanReason.isBlank()) {
   _state.update { it.copy(error = "Enter a reason for reversing this payment.") }
   return
  }
  viewModelScope.launch {
   _state.update { it.copy(reversingPayment = true, error = null, message = null) }
   try {
    repository.reversePayment(paymentId, cleanReason)
    val reversals = repository.getReversals()
    _state.update { it.copy(reversals = reversals, reversingPayment = false, message = "Payment reversed. The original payment remains in the audit history.") }
   } catch (failure: Throwable) {
    if (failure is CancellationException) throw failure
    _state.update { it.copy(reversingPayment = false, error = failure.message ?: "Unable to reverse payment.") }
   }
  }
 }
 fun isReversed(paymentId: String): Boolean = _state.value.reversals.any { it.paymentId == paymentId }
 fun reversalReason(paymentId: String): String? = _state.value.reversals.firstOrNull { it.paymentId == paymentId }?.reason
 fun summaries(): List<RentRecordSummary> {
  val current = _state.value
  val reversed = current.reversals.mapTo(mutableSetOf()) { it.paymentId }
  return current.records.map { record ->
   val paid = current.payments.filter { it.rentRecordId == record.id && it.id !in reversed }.sumOf { it.amount }
   val outstanding = (record.rentDue - paid).coerceAtLeast(0.0)
   val overdue = outstanding > 0.009 && record.dueDate < LocalDate.now().toString()
   val status = when {
    outstanding <= 0.009 -> "Paid"
    paid > 0.009 && overdue -> "Partially paid · Overdue"
    paid > 0.009 -> "Partially paid"
    overdue -> "Overdue"
    else -> "Unpaid"
   }
   RentRecordSummary(record, paid, outstanding, status)
  }
 }
 fun paymentsFor(recordId: String): List<PaymentDto> =
  _state.value.payments.filter { it.rentRecordId == recordId }.sortedByDescending { it.paymentDate }
}
