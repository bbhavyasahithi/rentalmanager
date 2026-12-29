package com.rental.app
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rental.app.data.remote.SupabaseClientProvider
import com.rental.app.data.repository.SupabaseRentRepository
import com.rental.app.features.rent.RentViewModel
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
@Composable
internal fun RentRoute(modifier: Modifier = Modifier) {
 val clientResult = remember { SupabaseClientProvider.get() }
 if (clientResult.isFailure) {
  Column(modifier.fillMaxSize().padding(24.dp)) {
   Text("Backend configuration is missing.", color = MaterialTheme.colorScheme.error)
   Text("Configure Supabase URL and publishable key, then rebuild.")
  }
  return
 }
 val client = clientResult.getOrThrow()
 val vm: RentViewModel = viewModel(factory = remember(client) {
  object : ViewModelProvider.Factory {
   @Suppress("UNCHECKED_CAST")
   override fun <T : ViewModel> create(modelClass: Class<T>): T = RentViewModel(SupabaseRentRepository(client)) as T
  }
 })
 val state by vm.state.collectAsState()
 LaunchedEffect(Unit) { vm.load() }
 val month = runCatching { YearMonth.parse(state.month.take(7)) }.getOrElse { YearMonth.now() }
 LazyColumn(modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
  item {
   Text("Rent & payments", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
   Text("Generate and review monthly rent records.")
  }
  item {
   Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
     Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      OutlinedButton(onClick = { vm.shiftMonth(-1) }) { Text("Previous") }
      Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())), fontWeight = FontWeight.SemiBold)
      OutlinedButton(onClick = { vm.shiftMonth(1) }) { Text("Next") }
     }
     Button(onClick = vm::generate, enabled = !state.generating && !state.loading) {
      Text(if (state.generating) "Generating…" else "Generate rent records")
     }
    }
   }
  }
  if (state.loading || state.generating) item { CircularProgressIndicator() }
  state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error); OutlinedButton(onClick = { vm.load() }) { Text("Try again") } } }
  state.message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
  if (!state.loading && state.records.isEmpty() && state.error == null) {
   item { Text("No rent records for this month. Generate records for eligible tenancies.") }
  }
  items(state.records, key = { it.id }) { record ->
   Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
     Text("Rent due " + record.dueDate, fontWeight = FontWeight.SemiBold)
     Text("Billing period: " + record.periodStart + " to " + record.periodEnd)
     Text("Amount due: ₹" + String.format(Locale.getDefault(), "%.2f", record.rentDue))
    }
   }
  }
 }
}
