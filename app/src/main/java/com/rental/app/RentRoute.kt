package com.rental.app
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import android.Manifest
import android.os.Build
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.rental.app.reminders.ReminderBill
import com.rental.app.reminders.RentReminderScheduler
import androidx.compose.ui.platform.LocalContext
import com.rental.app.receipts.PaymentReceiptDetails
import com.rental.app.receipts.PaymentReceiptPdf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rental.app.data.remote.SupabaseClientProvider
import com.rental.app.data.repository.SupabaseRentRepository
import com.rental.app.features.rent.RentViewModel
import com.rental.app.time.BusinessClock
import com.rental.app.features.dashboard.matchesDashboardRentTarget
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
@Composable
internal fun RentRoute(
 modifier: Modifier = Modifier,
 targetRecordId: String? = null,
 targetTenancyId: String? = null,
 targetTenantId: String? = null,
 targetMonth: String? = null,
 targetTenantName: String? = null,
 targetLocation: String? = null,
 onBackToDashboard: () -> Unit = {},
 onOpenTenant: (String) -> Unit = {},
 onTargetHandled: () -> Unit = {}
) {
 val context = LocalContext.current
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
   override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T = RentViewModel(SupabaseRentRepository(client), extras.createSavedStateHandle()) as T
  }
 })
 val state by vm.state.collectAsState()
 val currentSummaries = vm.summaries()
 val reminderPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
  if (granted) RentReminderScheduler.sync(context, currentSummaries.mapNotNull { summary ->
   runCatching { ReminderBill(summary.record.id, LocalDate.parse(summary.record.dueDate), summary.outstanding) }.getOrNull()
  })
 }
 var paymentFor by remember { mutableStateOf<String?>(null) }
 var amount by remember { mutableStateOf("") }
 var paymentDate by remember { mutableStateOf(BusinessClock.today().toString()) }
 var method by remember { mutableStateOf("Cash") }
 var reference by remember { mutableStateOf("") }
 var reverseFor by remember { mutableStateOf<String?>(null) }
 var reversalReason by remember { mutableStateOf("") }
 var detailsFor by remember { mutableStateOf<String?>(null) }
 var targetNotFound by remember { mutableStateOf(false) }
 var detailTenantName by remember { mutableStateOf<String?>(null) }
 var detailTenantId by remember { mutableStateOf<String?>(null) }
 var detailLocation by remember { mutableStateOf<String?>(null) }
 var initialLoadStarted by remember { mutableStateOf(false) }
 LaunchedEffect(targetRecordId, targetMonth) {
  if (targetRecordId != null) {
   initialLoadStarted = true
   targetNotFound = false
   detailsFor = null
   detailTenantName = targetTenantName
   detailTenantId = targetTenantId
   detailLocation = targetLocation
   vm.load(targetMonth ?: vm.state.value.month)
  } else if (targetMonth == null && !initialLoadStarted) {
   initialLoadStarted = true
   vm.load()
  }
 }
 LaunchedEffect(state.records, targetRecordId, state.loading, state.error, state.month) {
  if (targetRecordId != null && !state.loading && state.error == null && state.month.take(7) == (targetMonth ?: state.month).take(7)) {
   val target = state.records.firstOrNull { it.id == targetRecordId }
   if (matchesDashboardRentTarget(target, targetRecordId, targetTenancyId, targetMonth ?: state.month)) {
    detailsFor = targetRecordId
   } else {
    targetNotFound = true
   }
   onTargetHandled()
  }
 }
 LaunchedEffect(state.message, state.savingPayment, state.paymentMutationRecordId, paymentFor) {
  if (!state.savingPayment && state.message == "Payment recorded successfully." && state.paymentMutationRecordId == paymentFor) paymentFor = null
 }
 val month = runCatching { YearMonth.parse(state.month.take(7)) }.getOrElse { YearMonth.now() }
 val summaries = currentSummaries
 LaunchedEffect(summaries) {
  if (Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
   RentReminderScheduler.sync(context, summaries.mapNotNull { summary ->
    runCatching { ReminderBill(summary.record.id, LocalDate.parse(summary.record.dueDate), summary.outstanding) }.getOrNull()
   })
  }
 }
 val expected = summaries.sumOf { it.record.totalDue }
 val collected = summaries.sumOf { it.paid }
 val outstanding = summaries.sumOf { it.outstanding }
 LazyColumn(modifier.fillMaxSize().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
  item {
   Text("Rent & payments", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
   Text("Monthly rent, partial collections and outstanding balances.")
  }
  item {
   Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
     Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      OutlinedButton(onClick = { vm.shiftMonth(-1) }) { Text("Previous") }
      Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())), fontWeight = FontWeight.SemiBold)
      OutlinedButton(onClick = { vm.shiftMonth(1) }) { Text("Next") }
     }
     Button(onClick = vm::generate, enabled = !state.generating && !state.loading) { Text(if (state.generating) "Generating…" else "Generate rent records") }
     if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
      OutlinedButton(onClick = { reminderPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Enable rent reminders") }
     }
    }
   }
  }
  item {
   Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    MetricCard("Expected", expected, Modifier.weight(1f))
    MetricCard("Collected", collected, Modifier.weight(1f))
    MetricCard("Outstanding", outstanding, Modifier.weight(1f))
   }
  }
  if (state.loading || state.generating || state.savingPayment || state.reversingPayment) item { CircularProgressIndicator() }
  state.error?.let { item { Text(it, color = MaterialTheme.colorScheme.error); OutlinedButton(onClick = { vm.load() }) { Text("Refresh") } } }
  state.message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
  if (!state.loading && summaries.isEmpty() && state.error == null) item { Text("No rent records for this month. Generate records for eligible tenancies.") }
  items(summaries, key = { it.record.id }) { summary ->
   Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
     Text("Rent due " + summary.record.dueDate, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
     Text("Period: " + summary.record.periodStart + " to " + summary.record.periodEnd)
     Text("Rent: " + money(summary.record.rentDue))
     if (summary.record.utilityDue > 0) Text("Utilities: " + money(summary.record.utilityDue))
     Text("Total due: " + money(summary.record.totalDue), fontWeight = FontWeight.SemiBold)
     Text("Paid: " + money(summary.paid))
     Text("Outstanding: " + money(summary.outstanding), fontWeight = FontWeight.SemiBold)
     Text(summary.status, color = if (summary.status.contains("Overdue")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
     if (summary.outstanding > 0.009) {
      OutlinedButton(onClick = {
       paymentFor = summary.record.id
       amount = String.format(Locale.US, "%.2f", summary.outstanding)
       paymentDate = BusinessClock.today().toString()
       method = "Cash"
       reference = ""
      }) { Text("Record payment") }
     }
     val history = vm.paymentsFor(summary.record.id)
     if (history.isNotEmpty()) {
      Text("Payment history", fontWeight = FontWeight.SemiBold)
      history.forEach { payment ->
       Text("Rs " + String.format(Locale.getDefault(), "%.2f", payment.amount) + " · " + payment.paymentDate + " · " + (payment.method ?: "Unspecified"))
       if (!payment.reference.isNullOrBlank()) Text("Reference: " + payment.reference)
       if (vm.isReversed(payment.id)) {
        Text("Reversed · " + (vm.reversalReason(payment.id) ?: "No reason"), color = MaterialTheme.colorScheme.error)
       } else {
        OutlinedButton(onClick = { vm.clearReversalError(); reverseFor = payment.id; reversalReason = "" }, enabled = !state.reversingPayment) { Text("Reverse payment") }
       }
       OutlinedButton(onClick = {
        PaymentReceiptPdf.share(context, PaymentReceiptDetails(
         receiptNumber = payment.id.take(8).uppercase(Locale.US),
         paymentId = payment.id,
         rentRecordId = summary.record.id,
         billingMonth = summary.record.billingMonth.take(7),
         rentAmount = summary.record.rentDue,
         utilityAmount = summary.record.utilityDue,
         paymentAmount = payment.amount,
         paymentDate = payment.paymentDate,
         paymentMethod = payment.method ?: "Unspecified",
         reference = payment.reference,
         reversed = vm.isReversed(payment.id),
         reversalReason = vm.reversalReason(payment.id)
        ))
       }) { Text("Share PDF receipt") }
      }
     }
    }
   }
  }
 }
 if (targetNotFound) {
  AlertDialog(
   onDismissRequest = { targetNotFound = false },
   title = { Text("Rent record unavailable") },
   text = { Text("This rent record could not be found for the selected billing month, or it is no longer available to this account.") },
   confirmButton = { TextButton(onClick = { targetNotFound = false }) { Text("Close") } },
   dismissButton = { TextButton(onClick = { targetNotFound = false; onBackToDashboard() }) { Text("Back to dashboard") } }
  )
 }
 val detail = summaries.firstOrNull { it.record.id == detailsFor }
 if (detail != null) {
  AlertDialog(
   onDismissRequest = { detailsFor = null },
   title = { Text("Rent record details") },
   text = {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
     detailTenantName?.let { Text(it, fontWeight = FontWeight.SemiBold) }
     detailLocation?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
     Text("Billing month: " + detail.record.billingMonth.take(7))
     Text("Period: " + detail.record.periodStart + " to " + detail.record.periodEnd)
     Text("Due date: " + detail.record.dueDate)
     Text("Rent: " + money(detail.record.rentDue))
     if (detail.record.utilityDue > 0) Text("Utilities: " + money(detail.record.utilityDue))
     Text("Total due: " + money(detail.record.totalDue), fontWeight = FontWeight.SemiBold)
     Text("Paid: " + money(detail.paid))
     Text("Outstanding: " + money(detail.outstanding), fontWeight = FontWeight.SemiBold)
     Text("Status: " + detail.status)
     Text("Payment history", fontWeight = FontWeight.SemiBold)
     val history = vm.paymentsFor(detail.record.id)
     if (history.isEmpty()) Text("No payments recorded yet.")
     history.forEach { payment ->
      Text(money(payment.amount) + " · " + payment.paymentDate + " · " + (payment.method ?: "Unspecified"))
      payment.reference?.takeIf { it.isNotBlank() }?.let { Text("Reference: " + it) }
      if (vm.isReversed(payment.id)) Text("Reversed · " + (vm.reversalReason(payment.id) ?: "No reason"), color = MaterialTheme.colorScheme.error)
     }
    }
   },
   confirmButton = { TextButton(onClick = { detailsFor = null }) { Text("Close") } },
   dismissButton = {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
     if (detailTenantId != null) TextButton(onClick = { detailsFor = null; onOpenTenant(detailTenantId!!) }) { Text("Tenant details") }
     TextButton(onClick = { detailsFor = null; onBackToDashboard() }) { Text("Back to dashboard") }
     if (detail.outstanding > 0.009) TextButton(onClick = {
      vm.clearPaymentError()
      amount = String.format(Locale.US, "%.2f", detail.outstanding)
      paymentDate = BusinessClock.today().toString()
      method = "Cash"
      reference = ""
      detailsFor = null
      paymentFor = detail.record.id
     }) { Text("Record payment") }
    }
   }
  )
 }
 val selected = summaries.firstOrNull { it.record.id == paymentFor }
 if (selected != null) {
  AlertDialog(
   onDismissRequest = { if (!state.savingPayment) paymentFor = null },
   title = { Text("Record rent payment") },
   text = {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
     Text("Outstanding: " + money(selected.outstanding))
     state.paymentError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
     OutlinedTextField(amount, { amount = it }, label = { Text("Amount (Rs)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
     OutlinedTextField(paymentDate, { paymentDate = it }, label = { Text("Payment date (YYYY-MM-DD)") }, singleLine = true)
     OutlinedTextField(method, { method = it }, label = { Text("Method (Cash, UPI, Bank)") }, singleLine = true)
     OutlinedTextField(reference, { reference = it }, label = { Text("Reference (optional)") }, singleLine = true)
    }
   },
   confirmButton = { Button(enabled = !state.savingPayment, onClick = { vm.recordPayment(selected.record.id, amount, paymentDate, method, reference, vm.paymentRequestKey(selected.record.id)) }) { Text(if (state.savingPayment) "Saving…" else "Save payment") } },
   dismissButton = { TextButton(onClick = { paymentFor = null }, enabled = !state.savingPayment) { Text("Cancel") } }
  )
 }
 val paymentToReverse = state.payments.firstOrNull { it.id == reverseFor }
 if (paymentToReverse != null) {
  AlertDialog(
   onDismissRequest = { if (!state.reversingPayment) reverseFor = null },
   title = { Text("Reverse payment") },
   text = {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
     Text("This keeps the original payment in the history and excludes it from the paid balance.")
     state.reversalError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
     OutlinedTextField(reversalReason, { reversalReason = it }, label = { Text("Reason for reversal") }, minLines = 2)
    }
   },
   confirmButton = {
    Button(enabled = !state.reversingPayment && reversalReason.isNotBlank(), onClick = {
     vm.reversePayment(paymentToReverse.id, vm.reversalRequestReason(paymentToReverse.id, reversalReason))
    }) { Text(if (state.reversingPayment) "Reversing…" else "Confirm reversal") }
   },
   dismissButton = { TextButton(onClick = { reverseFor = null }, enabled = !state.reversingPayment) { Text("Cancel") } }
  )
  LaunchedEffect(state.reversals) { if (state.reversals.any { it.paymentId == paymentToReverse.id }) reverseFor = null }
 }
}
@Composable
private fun MetricCard(label: String, value: Double, modifier: Modifier = Modifier) {
 Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
  Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
   Text(label, style = MaterialTheme.typography.labelMedium)
   Text(money(value), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
  }
 }
}
private fun money(value: Double) = "Rs " + String.format(Locale.getDefault(), "%.2f", value)
