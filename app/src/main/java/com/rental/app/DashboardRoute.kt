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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.rental.app.reports.MonthlyReportCsv
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rental.app.data.remote.SupabaseClientProvider
import com.rental.app.data.repository.SupabaseDashboardRepository
import com.rental.app.data.repository.SupabasePropertyRepository
import com.rental.app.features.dashboard.DashboardMoneyFormatter
import com.rental.app.features.dashboard.DashboardViewModel
import com.rental.app.time.BusinessClock
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun DashboardRoute(
    modifier: Modifier = Modifier,
    refreshKey: Int = 0,
    onOpenRentRecord: (recordId: String, tenancyId: String, tenantId: String, month: String, tenantName: String, location: String) -> Unit = { _, _, _, _, _, _ -> }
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
    val vm: DashboardViewModel = viewModel(factory = remember(client) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                DashboardViewModel(SupabaseDashboardRepository(client), SupabasePropertyRepository(client)) as T
        }
    })
    val state by vm.state.collectAsState()
    var propertyMenuExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(refreshKey) {
        vm.load()
    }
    val month = runCatching { YearMonth.parse(state.month.take(7)) }.getOrElse { BusinessClock.currentMonth() }
    val summary = state.summary

    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Good day 👋", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Here’s what’s happening with your rentals.")
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Property scope", fontWeight = FontWeight.SemiBold)
                    OutlinedButton(onClick = { propertyMenuExpanded = true }) {
                        Text(state.properties.firstOrNull { it.id == state.selectedPropertyId }?.name ?: "All properties")
                    }
                    DropdownMenu(expanded = propertyMenuExpanded, onDismissRequest = { propertyMenuExpanded = false }) {
                        DropdownMenuItem(text = { Text("All properties") }, onClick = {
                            propertyMenuExpanded = false
                            vm.selectProperty(null)
                        })
                        state.properties.forEach { property ->
                            DropdownMenuItem(text = { Text(property.name) }, onClick = {
                                propertyMenuExpanded = false
                                vm.selectProperty(property.id)
                            })
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        OutlinedButton(onClick = { vm.shiftMonth(-1) }) { Text("Previous") }
                        Text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())), fontWeight = FontWeight.SemiBold)
                        OutlinedButton(onClick = { vm.shiftMonth(1) }) { Text("Next") }
                    }
                }
            }
        }
        if (state.loading) item { CircularProgressIndicator() }
        state.error?.let { message ->
            item {
                Text(message, color = MaterialTheme.colorScheme.error)
                Button(onClick = vm::load) { Text("Retry") }
            }
        }
        if (!state.loading && summary != null) {
            item {
                OutlinedButton(
                    onClick = { MonthlyReportCsv.share(context, state.month.take(7), summary) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Export monthly report (CSV)") }
            }
            item {
                Text("Property & occupancy", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardMetric("Properties", summary.propertyCount.toString(), Modifier.weight(1f))
                    DashboardMetric("Rooms", summary.roomCount.toString(), Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardMetric("Occupied", summary.occupiedRooms.toString(), Modifier.weight(1f))
                    DashboardMetric("Vacant", summary.vacantRooms.toString(), Modifier.weight(1f))
                }
            }
            item {
                Text("Rent overview", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardMetric("Expected", DashboardMoneyFormatter.format(summary.expected), Modifier.weight(1f))
                    DashboardMetric("Collected", DashboardMoneyFormatter.format(summary.collected), Modifier.weight(1f))
                }
                DashboardMetric("Outstanding", DashboardMoneyFormatter.format(summary.outstanding), Modifier.fillMaxWidth())
            }
            item {
                Text("Financial overview", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DashboardMetric("Expenses", DashboardMoneyFormatter.format(summary.totalExpenses), Modifier.weight(1f))
                    DashboardMetric("Net income", DashboardMoneyFormatter.format(summary.netIncome), Modifier.weight(1f))
                }
                Text(
                    "Net income = rent collected − recorded property expenses",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (summary.expensesByProperty.isNotEmpty()) {
                item {
                    Text("Expenses by property", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                items(summary.expensesByProperty, key = { "expense-" + it.propertyId }) { expense ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(expense.propertyName, fontWeight = FontWeight.SemiBold)
                                Text("${expense.expenseCount} expense(s)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(DashboardMoneyFormatter.format(expense.total), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            item {
                Text("Outstanding rent", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                if (summary.outstandingItems.isEmpty()) {
                    Text("No outstanding rent for this month and property scope.")
                }
            }
            items(summary.outstandingItems, key = { it.rentRecordId }) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onOpenRentRecord(item.rentRecordId, item.tenancyId, item.tenantId, item.billingMonth, item.tenantName, item.propertyName + " · Room " + item.roomNumber) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(item.tenantName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(item.propertyName + " · Room " + item.roomNumber)
                        Text("Billing month: " + item.billingMonth.take(7) + " · Due: " + item.dueDate)
                        Text("Rent " + DashboardMoneyFormatter.format(item.rentDue) + " · Paid " + DashboardMoneyFormatter.format(item.paid))
                        Text("Outstanding " + DashboardMoneyFormatter.format(item.outstanding), fontWeight = FontWeight.SemiBold)
                        Text(item.status, color = if (item.status.contains("Overdue")) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                        Text("View rent record and payment history →", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        if (!state.loading && state.properties.isEmpty() && state.error == null) {
            item { Text("No properties yet. Add a property to start tracking occupancy and rent.") }
        }
    }
}

@Composable
private fun DashboardMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
    }
}
