package com.rental.app.features.rent
import androidx.lifecycle.SavedStateHandle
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
 val paymentMutationRecordId: String? = null,
 val paymentError: String? = null,
 val reversalError: String? = null,
 val error: String? = null,
 val message: String? = null
)
data class RentRecordSummary(val record: RentRecordDto, val paid: Double, val outstanding: Double, val status: String)
class RentViewModel(private val repository: RentRepository, private val savedStateHandle: SavedStateHandle = SavedStateHandle()) : ViewModel() {
 private var loadVersion = 0
 private var paymentDataVersion = 0
 private var paymentMutationInProgress = false
 private val _state = MutableStateFlow(RentUiState())
 val state: StateFlow<RentUiState> = _state.asStateFlow()
 fun load(month: String = _state.value.month) {
  val requestVersion = ++loadVersion
  val dataVersionAtStart = paymentDataVersion
  _state.update { it.copy(month = month, loading = true, error = null, message = null) }
  viewModelScope.launch {
   try {
    val records = repository.getRentRecords(month)
    val payments = repository.getPayments()
    val reversals = repository.getReversals()
    if (requestVersion == loadVersion) {
     _state.update {
      if (dataVersionAtStart == paymentDataVersion) {
       it.copy(records = records, payments = payments, reversals = reversals, loading = false)
      } else {
       it.copy(records = records, loading = false)
      }
     }
    }
   } catch (failure: Throwable) {
    if (failure is CancellationException) throw failure
    if (requestVersion == loadVersion) {
     _state.update { it.copy(loading = false, error = failure.message ?: "Unable to load rent records.") }
    }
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
  _state.update { it.copy(generating = true, error = null, message = null) }
  viewModelScope.launch {
   val count = try {
    repository.generateMonthlyRentRecords(month)
   } catch (failure: Throwable) {
    if (failure is CancellationException) throw failure
    _state.update {
     if (it.month == month) it.copy(generating = false, error = failure.message ?: "Unable to generate rent records. Retry is safe for this month.")
     else it.copy(generating = false)
    }
    return@launch
   }

   // The database uses (tenancy_id, billing_month) uniqueness, so repeating
   // this RPC after an uncertain response cannot create duplicate rent rows.
   _state.update {
    if (it.month == month) it.copy(generating = false, message = if (count == 0) "No new records were needed." else "$count rent record(s) generated.")
    else it.copy(generating = false)
   }
   try {
    val records = repository.getRentRecords(month)
    _state.update { if (it.month == month) it.copy(records = records) else it }
   } catch (refreshFailure: Throwable) {
    if (refreshFailure is CancellationException) throw refreshFailure
    _state.update {
     if (it.month == month) it.copy(error = "Rent generation completed, but records could not be refreshed. Refresh this month; retrying generation is safe.")
     else it
    }
   }
  }
 }
 private fun paymentKeyStateName(recordId: String) = "pending_payment_key_$recordId"
 fun paymentRequestKey(recordId: String): String {
  val stateName = paymentKeyStateName(recordId)
  return savedStateHandle.get<String>(stateName) ?: UUID.randomUUID().toString().also { savedStateHandle[stateName] = it }
 }
 fun recordPayment(recordId: String, amountText: String, date: String, method: String, reference: String, idempotencyKey: String) {
  if (paymentMutationInProgress || _state.value.savingPayment || _state.value.reversingPayment) return
  val amount = amountText.trim().toBigDecimalOrNull()
  if (amount == null || amount <= java.math.BigDecimal.ZERO || amount.scale().coerceAtLeast(0) > 2) {
   _state.update { it.copy(paymentError = "Enter a positive amount with up to 2 decimal places.") }; return
  }
  val parsedDate = runCatching { LocalDate.parse(date) }.getOrNull()
  if (parsedDate == null || parsedDate.isAfter(LocalDate.now())) {
   _state.update { it.copy(paymentError = "Enter a valid payment date that is not in the future.") }; return
  }
  paymentMutationInProgress = true
  paymentDataVersion++
  viewModelScope.launch {
   _state.update { it.copy(savingPayment = true, paymentMutationRecordId = recordId, paymentError = null, error = null, message = null) }
   try {
    repository.recordPayment(recordId, amount.toDouble(), date, idempotencyKey, method.ifBlank { null }, reference.ifBlank { null })
    savedStateHandle.remove<String>(paymentKeyStateName(recordId))
    _state.update { it.copy(savingPayment = false, message = "Payment recorded successfully.") }
    try {
     val payments = repository.getPayments()
     val reversals = repository.getReversals()
     _state.update { it.copy(payments = payments, reversals = reversals) }
    } catch (refreshFailure: Throwable) {
     if (refreshFailure is CancellationException) throw refreshFailure
     _state.update { it.copy(error = "Payment was recorded, but payment history could not be refreshed. Refresh before recording another payment.") }
    }
   } catch (failure: Throwable) {
    if (failure is CancellationException) throw failure
    _state.update { it.copy(savingPayment = false, paymentError = failure.message ?: "Unable to record payment.") }
   } finally {
    paymentDataVersion++
    _state.update { it.copy(savingPayment = false) }
    paymentMutationInProgress = false
   }
  }
 }
 private fun reversalReasonStateName(paymentId: String) = "pending_reversal_reason_$paymentId"
 fun reversalRequestReason(paymentId: String, proposedReason: String): String {
  val key = reversalReasonStateName(paymentId)
  savedStateHandle.get<String>(key)?.let { return it }
  val cleanReason = proposedReason.trim()
  // Do not persist an invalid blank reason: the user must be able to correct
  // the form and submit a valid reason without recreating the ViewModel.
  if (cleanReason.isNotBlank()) savedStateHandle[key] = cleanReason
  return cleanReason
 }
 fun reversePayment(paymentId: String, reason: String) {
  if (paymentMutationInProgress || _state.value.savingPayment || _state.value.reversingPayment) return
  val cleanReason = reversalRequestReason(paymentId, reason)
  if (cleanReason.isBlank()) {
   _state.update { it.copy(reversalError = "Enter a reason for reversing this payment.") }
   return
  }
  paymentMutationInProgress = true
  paymentDataVersion++
  viewModelScope.launch {
   _state.update { it.copy(reversingPayment = true, reversalError = null, error = null, message = null) }
   try {
    repository.reversePayment(paymentId, cleanReason)
    savedStateHandle.remove<String>(reversalReasonStateName(paymentId))
    _state.update { it.copy(reversingPayment = false, message = "Payment reversed. The original payment remains in the audit history.") }
    try {
     val payments = repository.getPayments()
     val reversals = repository.getReversals()
     _state.update { it.copy(payments = payments, reversals = reversals) }
    } catch (refreshFailure: Throwable) {
     if (refreshFailure is CancellationException) throw refreshFailure
     _state.update { it.copy(error = "Payment reversal was completed, but payment history could not be refreshed. Refresh before taking further action.") }
    }
   } catch (failure: Throwable) {
    if (failure is CancellationException) throw failure
    _state.update { it.copy(reversingPayment = false, reversalError = failure.message ?: "Unable to reverse payment.") }
   } finally {
    paymentDataVersion++
    _state.update { it.copy(reversingPayment = false) }
    paymentMutationInProgress = false
   }
  }
 }
 fun clearPaymentError() { _state.update { it.copy(paymentError = null) } }
 fun clearReversalError() { _state.update { it.copy(reversalError = null) } }
 fun isReversed(paymentId: String): Boolean = _state.value.reversals.any { it.paymentId == paymentId }
 fun reversalReason(paymentId: String): String? = _state.value.reversals.firstOrNull { it.paymentId == paymentId }?.reason
 fun summaries(): List<RentRecordSummary> =
  RentBalanceCalculator.summarize(_state.value.records, _state.value.payments, _state.value.reversals)
   .filter { it.record.billingMonth.take(7) == _state.value.month.take(7) }

 fun paymentsFor(recordId: String): List<PaymentDto> =
  _state.value.payments.filter { it.rentRecordId == recordId }.sortedByDescending { it.paymentDate }
}
