package com.rental.app.features.rent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rental.app.data.model.RentRecordDto
import com.rental.app.data.repository.RentRepository
import java.time.YearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
data class RentUiState(
 val month: String = YearMonth.now().toString() + "-01",
 val records: List<RentRecordDto> = emptyList(),
 val loading: Boolean = false,
 val generating: Boolean = false,
 val error: String? = null,
 val message: String? = null
)
class RentViewModel(private val repository: RentRepository) : ViewModel() {
 private val _state = MutableStateFlow(RentUiState())
 val state: StateFlow<RentUiState> = _state.asStateFlow()
 fun load(month: String = _state.value.month) {
  _state.update { it.copy(month = month, loading = true, error = null, message = null) }
  viewModelScope.launch {
   try {
    val records = repository.getRentRecords(month)
    _state.update { it.copy(records = records, loading = false) }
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
}
