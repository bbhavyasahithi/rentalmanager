package com.rental.app

import android.content.Intent
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rental.app.data.model.PropertyDto
import com.rental.app.data.model.RoomDto
import com.rental.app.data.remote.SupabaseClientProvider
import com.rental.app.data.repository.SupabasePropertyRepository
import com.rental.app.features.properties.PropertyViewModel
import com.rental.app.data.model.PropertyExpenseDto
import com.rental.app.data.repository.SupabasePropertyExpenseRepository
import com.rental.app.features.expenses.PropertyExpenseViewModel
import com.rental.app.data.model.UtilityMeterDto
import com.rental.app.data.repository.SupabaseUtilityRepository
import com.rental.app.features.utilities.UtilityViewModel
import io.github.jan.supabase.auth.auth
import com.rental.app.data.repository.SupabasePropertyDocumentRepository
import com.rental.app.data.model.PropertyDocumentDto
import com.rental.app.data.model.TenancyDto
import com.rental.app.data.repository.SupabaseTenancyRepository
import kotlinx.coroutines.launch
import java.io.File

@Composable
internal fun PropertiesRoute(
    modifier: Modifier = Modifier,
    viewModelOverride: PropertyViewModel? = null
) {
    val clientResult = remember { SupabaseClientProvider.get() }
    if (viewModelOverride != null) {
        PropertiesRouteWithOverride(modifier, viewModelOverride)
        return
    }
    val vm: PropertyViewModel? = viewModelOverride ?: if (clientResult.isSuccess) {
        val client = clientResult.getOrThrow()
        viewModel(factory = remember(client) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return PropertyViewModel(SupabasePropertyRepository(client)) as T
                }
            }
        })
    } else null

    if (vm == null) {
        Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Backend configuration is missing.", color = MaterialTheme.colorScheme.error)
            Text("Configure the Supabase URL and publishable key, then rebuild.")
        }
        return
    }
    val state by vm.state.collectAsState()
    val client = clientResult.getOrThrow()
    val expenseVm: PropertyExpenseViewModel = viewModel(factory = remember(client) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                PropertyExpenseViewModel(SupabasePropertyExpenseRepository(client)) as T
        }
    })
    val expenseState by expenseVm.state.collectAsState()
    val utilityVm: UtilityViewModel = viewModel(factory = remember(client) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                UtilityViewModel(SupabaseUtilityRepository(client)) as T
        }
    })
    val utilityState by utilityVm.state.collectAsState()
    var addingMeter by rememberSaveable { mutableStateOf(false) }
    var readingMeter by remember { mutableStateOf<UtilityMeterDto?>(null) }
    var billingReading by remember { mutableStateOf<com.rental.app.data.model.UtilityReadingDto?>(null) }
    var addingExpense by rememberSaveable { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<PropertyExpenseDto?>(null) }
    var deletingExpense by remember { mutableStateOf<PropertyExpenseDto?>(null) }
    var selectedProperty by remember { mutableStateOf<PropertyDto?>(null) }
    var addingProperty by rememberSaveable { mutableStateOf(false) }
    var editingProperty by remember { mutableStateOf<PropertyDto?>(null) }
    var addingRoom by rememberSaveable { mutableStateOf(false) }
    var editingRoom by remember { mutableStateOf<RoomDto?>(null) }

    LaunchedEffect(Unit) { vm.loadProperties() }
    LaunchedEffect(state.saveSuccessCount) {
        if (state.saveSuccessCount > 0) {
            addingProperty = false
            editingProperty = null
            addingRoom = false
            editingRoom = null
        }
    }
    LaunchedEffect(selectedProperty?.id) {
        selectedProperty?.id?.let { id ->
            vm.loadRooms(id)
            client.auth.currentUserOrNull()?.id?.let { owner -> expenseVm.load(id, owner); utilityVm.load(id, owner) }
        }
    }
    LaunchedEffect(expenseState.message) {
        if (expenseState.message == "Expense saved.") {
            addingExpense = false
            editingExpense = null
        } else if (expenseState.message == "Expense deleted.") {
            deletingExpense = null
        }
    }
    LaunchedEffect(utilityState.message) {
        if (utilityState.message == "Meter added.") addingMeter = false
        if (utilityState.message?.startsWith("Reading saved.") == true) readingMeter = null
        if (utilityState.message == "Utility charge added to the selected tenancy's rent balance.") billingReading = null
    }

    if (selectedProperty != null) {
        val property = state.properties.firstOrNull { it.id == selectedProperty?.id } ?: selectedProperty!!
        val rooms = state.roomsByProperty[property.id].orEmpty()
        Scaffold(
            modifier = modifier,
            floatingActionButton = {
                FloatingActionButton(onClick = { addingRoom = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add room")
                }
            }
        ) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    TextButton(onClick = { selectedProperty = null }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = null)
                        Text(" All properties")
                    }
                    Text(property.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(property.fullAddress, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${property.city}, ${property.state} ${property.pinCode}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row {
                        Text("Rooms (${rooms.size})", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        TextButton(onClick = { editingProperty = property }) { Icon(Icons.Default.Edit, contentDescription = "Edit property"); Text(" Edit") }
                    }
                }
                item { PropertyDocumentsSection(client, property.id ?: return@item) }
                if (state.isLoading && rooms.isEmpty()) item { CircularProgressIndicator() }
                if (rooms.isEmpty() && !state.isLoading) item { Text("No rooms yet. Add your first room.") }
                items(rooms, key = { it.id ?: it.roomNumber }) { room ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(room.roomNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(room.floor?.takeIf { it.isNotBlank() }?.let { "Floor: $it" } ?: "Floor not specified")
                            }
                            IconButton(onClick = { editingRoom = room }) { Icon(Icons.Default.Edit, contentDescription = "Edit room") }
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Expenses", style = MaterialTheme.typography.titleLarge)
                            Text("Total: ₹" + String.format(java.util.Locale.getDefault(), "%.2f", expenseState.total), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { addingExpense = true }) { Icon(Icons.Default.Add, null); Text(" Add expense") }
                    }
                }
                if (expenseState.loading && expenseState.expenses.isEmpty()) item { CircularProgressIndicator() }
                if (!expenseState.loading && expenseState.expenses.isEmpty() && expenseState.error == null) item { Text("No expenses recorded for this property.") }
                items(expenseState.expenses, key = { it.id ?: "${it.category}-${it.expenseDate}-${it.description}" }) { expense ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(Modifier.weight(1f)) {
                                    Text(expense.description, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(expense.category.replaceFirstChar { it.uppercase() } + " · " + expense.expenseDate, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("₹" + String.format(java.util.Locale.getDefault(), "%.2f", expense.amount), fontWeight = FontWeight.SemiBold)
                            }
                            expense.notes?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            Row {
                                TextButton(onClick = { editingExpense = expense }) { Text("Edit") }
                                TextButton(onClick = { deletingExpense = expense }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
                expenseState.error?.let { error ->
                    item {
                        Text(error, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { client.auth.currentUserOrNull()?.id?.let { owner -> property.id?.let { id -> expenseVm.load(id, owner) } } }) { Text("Retry") }
                    }
                }
                expenseState.message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Utilities", style = MaterialTheme.typography.titleLarge)
                            Text("Electricity and water meter readings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        TextButton(onClick = { addingMeter = true }) { Icon(Icons.Default.Add, null); Text(" Add meter") }
                    }
                }
                if (utilityState.loading && utilityState.meters.isEmpty()) item { CircularProgressIndicator() }
                if (!utilityState.loading && utilityState.meters.isEmpty() && utilityState.error == null) item { Text("No utility meters added for this property.") }
                items(utilityState.meters, key = { it.id ?: it.meterName }) { meter ->
                    val readings = utilityState.readingsByMeter[meter.id].orEmpty()
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(meter.meterName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(meter.utilityType.replaceFirstChar { it.uppercase() } + " · ₹" + meter.ratePerUnit + " / " + meter.unitLabel)
                            readings.firstOrNull()?.let { latest ->
                                Text("Latest: ${latest.currentReading} · ${latest.readingDate} · ${latest.unitsConsumed ?: 0.0} units · ₹${"%.2f".format(latest.totalCharge ?: 0.0)}")
                            } ?: Text("No readings recorded yet.")
                            TextButton(onClick = { readingMeter = meter }) { Text("Add reading") }
                            readings.forEach { row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text("${row.readingDate}: ${row.unitsConsumed ?: 0.0} units · ₹${"%.2f".format(row.totalCharge ?: 0.0)}", style = MaterialTheme.typography.bodySmall)
                                        if (row.id?.let { it in utilityState.billedReadingIds } == true) Text("Added to rent", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (row.id?.let { it !in utilityState.billedReadingIds } == true) TextButton(onClick = { billingReading = row }) { Text("Bill tenant") }
                                }
                            }
                        }
                    }
                }
                utilityState.error?.let { error ->
                    item {
                        Text(error, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { client.auth.currentUserOrNull()?.id?.let { owner -> property.id?.let { id -> utilityVm.load(id, owner) } } }) { Text("Retry") }
                    }
                }
                utilityState.message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
                state.errorMessage?.let {
                    item {
                        Text(it, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { property.id?.let { id -> vm.loadRooms(id) } }) { Text("Try again") }
                    }
                }
                state.successMessage?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
            }
        }
    } else {
        Scaffold(
            modifier = modifier,
            floatingActionButton = {
                FloatingActionButton(onClick = { addingProperty = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add property")
                }
            }
        ) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text("Your properties", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("${state.properties.size} properties", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (state.isLoading && state.properties.isEmpty()) item { CircularProgressIndicator() }
                if (state.properties.isEmpty() && !state.isLoading && state.errorMessage == null) {
                    item { Text("No properties yet. Add your first property to get started.") }
                }
                items(state.properties, key = { it.id ?: it.name }) { property ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { selectedProperty = property },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.Apartment, contentDescription = null)
                            Column(Modifier.weight(1f)) {
                                Text(property.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(property.fullAddress, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${property.city}, ${property.state} ${property.pinCode}", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { editingProperty = property }) { Icon(Icons.Default.Edit, contentDescription = "Edit property") }
                        }
                    }
                }
                state.errorMessage?.let {
                    item {
                        Text(it, color = MaterialTheme.colorScheme.error)
                        TextButton(onClick = { vm.loadProperties() }) { Text("Try again") }
                    }
                }
                state.successMessage?.let { item { Text(it, color = MaterialTheme.colorScheme.primary) } }
            }
        }
    }


    if (addingExpense) PropertyExpenseDialog(
        title = "Add expense",
        saving = expenseState.saving,
        error = expenseState.error,
        onDismiss = { if (!expenseState.saving) addingExpense = false },
        onSave = { category, description, amount, date, notes ->
            expenseVm.save(null, category, description, amount, date, notes)
        }
    )
    editingExpense?.let { expense ->
        PropertyExpenseDialog(
            title = "Edit expense",
            initial = expense,
            saving = expenseState.saving,
            error = expenseState.error,
            onDismiss = { if (!expenseState.saving) editingExpense = null },
            onSave = { category, description, amount, date, notes ->
                expenseVm.save(expense, category, description, amount, date, notes)
            }
        )
    }
    deletingExpense?.let { expense ->
        AlertDialog(
            onDismissRequest = { if (expenseState.deletingId == null) deletingExpense = null },
            title = { Text("Delete expense?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Delete ${expense.description} from this property's expense history?")
                    expenseState.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(enabled = expenseState.deletingId == null, onClick = {
                    expense.id?.let(expenseVm::delete)
                }) { Text(if (expenseState.deletingId != null) "Deleting…" else "Delete") }
            },
            dismissButton = { TextButton(onClick = { deletingExpense = null }) { Text("Cancel") } }
        )
    }


    if (addingMeter) UtilityMeterDialog(
        saving = utilityState.saving,
        error = utilityState.error,
        onDismiss = { if (!utilityState.saving) addingMeter = false },
        onSave = { type, name, rate -> utilityVm.addMeter(type, name, rate) }
    )
    readingMeter?.let { meter ->
        UtilityReadingDialog(
            meter = meter,
            latest = utilityState.readingsByMeter[meter.id].orEmpty().firstOrNull(),
            saving = utilityState.saving,
            error = utilityState.error,
            onDismiss = { if (!utilityState.saving) readingMeter = null },
            onSave = { previous, current, date, notes ->
                utilityVm.addReading(meter, previous, current, date, notes)
            }
        )
    }


    billingReading?.let { reading ->
        UtilityBillingDialog(
            reading = reading,
            tenancies = utilityState.tenancies.filter { tenancy ->
                val meterRoomId = utilityState.meters.firstOrNull { it.id == reading.meterId }?.roomId
                tenancy.startDate <= reading.readingDate &&
                    (tenancy.endDate == null || tenancy.endDate >= reading.readingDate) &&
                    (meterRoomId == null || tenancy.roomId == meterRoomId)
            },
            tenants = utilityState.tenants,
            saving = utilityState.saving,
            error = utilityState.error,
            onDismiss = { if (!utilityState.saving) billingReading = null },
            onBill = { tenancyId -> utilityVm.billReading(reading, tenancyId) }
        )
    }

    if (addingProperty) PropertyFormDialog(
        title = "Add property",
        saving = state.isSaving,
        onDismiss = { addingProperty = false },
        onSave = { name, address, city, region, pin, description ->
            vm.addProperty(name, address, city, region, pin, description)
        }
    )
    editingProperty?.let { property ->
        PropertyFormDialog(
            title = "Edit property",
            initial = property,
            saving = state.isSaving,
            onDismiss = { editingProperty = null },
            onSave = { name, address, city, region, pin, description ->
                vm.updateProperty(property.copy(name = name, fullAddress = address, city = city, state = region, pinCode = pin, description = description))
            }
        )
    }
    if (addingRoom) RoomFormDialog(
        title = "Add room",
        saving = state.isSaving,
        onDismiss = { addingRoom = false },
        onSave = { room, floor ->
            selectedProperty?.id?.let { vm.addRoom(it, room, floor) }
        }
    )
    editingRoom?.let { room ->
        RoomFormDialog(
            title = "Edit room",
            initial = room,
            saving = state.isSaving,
            onDismiss = { editingRoom = null },
            onSave = { number, floor ->
                vm.updateRoom(room.copy(roomNumber = number, floor = floor))
            }
        )
    }
}




@Composable
private fun UtilityBillingDialog(
    reading: com.rental.app.data.model.UtilityReadingDto,
    tenancies: List<com.rental.app.data.model.TenancyDto>,
    tenants: List<com.rental.app.data.model.TenantDto>,
    saving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onBill: (String) -> Unit
) {
    var selected by rememberSaveable(reading.id) { mutableStateOf(tenancies.firstOrNull()?.id.orEmpty()) }
    var expanded by remember { mutableStateOf(false) }
    val names = tenants.associateBy { it.id }
    val chosen = tenancies.firstOrNull { it.id == selected }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Add utility charge to rent") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Text("Reading charge: ₹${"%.2f".format(reading.totalCharge ?: 0.0)}")
            if (tenancies.isEmpty()) Text("No active tenancy matches this meter and reading date.")
            else {
                androidx.compose.foundation.layout.Box {
                    TextButton(onClick = { expanded = true }) { Text(names[chosen?.tenantId]?.fullName ?: "Select tenant") }
                    androidx.compose.material3.DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        tenancies.forEach { tenancy ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(names[tenancy.tenantId]?.fullName ?: "Tenant") },
                                onClick = { selected = tenancy.id.orEmpty(); expanded = false }
                            )
                        }
                    }
                }
                Text("The charge will be added to this tenant's rent for ${reading.readingDate.take(7)}.")
            }
        }
    }, confirmButton = {
        TextButton(enabled = !saving && selected.isNotBlank() && tenancies.isNotEmpty(), onClick = { onBill(selected) }) {
            Text(if (saving) "Adding…" else "Add to rent")
        }
    }, dismissButton = { TextButton(enabled = !saving, onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun UtilityMeterDialog(saving: Boolean, error: String?, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var type by rememberSaveable { mutableStateOf("electricity") }
    var name by rememberSaveable { mutableStateOf("") }
    var rate by rememberSaveable { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Add utility meter") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            androidx.compose.foundation.layout.Box {
                TextButton(onClick = { expanded = true }) { Text("Utility: " + type.replaceFirstChar { it.uppercase() }) }
                androidx.compose.material3.DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    listOf("electricity", "water").forEach { value ->
                        androidx.compose.material3.DropdownMenuItem(text = { Text(value.replaceFirstChar { it.uppercase() }) }, onClick = { type = value; expanded = false })
                    }
                }
            }
            OutlinedTextField(name, { name = it }, label = { Text("Meter name") }, singleLine = true)
            OutlinedTextField(rate, { rate = it }, label = { Text("Rate per unit (₹)") }, singleLine = true)
        }
    }, confirmButton = { TextButton(enabled = !saving, onClick = { onSave(type, name, rate) }) { Text(if (saving) "Saving…" else "Save") } },
        dismissButton = { TextButton(enabled = !saving, onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun UtilityReadingDialog(
    meter: UtilityMeterDto,
    latest: com.rental.app.data.model.UtilityReadingDto?,
    saving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String?) -> Unit
) {
    var previous by rememberSaveable(meter.id) { mutableStateOf(latest?.currentReading?.toString() ?: "0") }
    var current by rememberSaveable(meter.id) { mutableStateOf("") }
    var date by rememberSaveable(meter.id) { mutableStateOf(java.time.LocalDate.now().toString()) }
    var notes by rememberSaveable(meter.id) { mutableStateOf("") }
    val units = (current.toDoubleOrNull() ?: 0.0) - (previous.toDoubleOrNull() ?: 0.0)
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Add ${meter.utilityType} reading") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            OutlinedTextField(previous, { previous = it }, label = { Text("Previous reading") }, singleLine = true)
            OutlinedTextField(current, { current = it }, label = { Text("Current reading") }, singleLine = true)
            Text("Consumption: ${if (units >= 0) units else 0.0} ${meter.unitLabel}")
            Text("Estimated charge: ₹${"%.2f".format((if (units >= 0) units else 0.0) * meter.ratePerUnit)}")
            OutlinedTextField(date, { date = it }, label = { Text("Reading date (YYYY-MM-DD)") }, singleLine = true)
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes (optional)") }, minLines = 2)
        }
    }, confirmButton = { TextButton(enabled = !saving, onClick = { onSave(previous, current, date, notes) }) { Text("Save reading") } },
        dismissButton = { TextButton(enabled = !saving, onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun PropertyExpenseDialog(
    title: String,
    initial: PropertyExpenseDto? = null,
    saving: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String?) -> Unit
) {
    var category by rememberSaveable(initial?.id) { mutableStateOf(initial?.category ?: "maintenance") }
    var description by rememberSaveable(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
    var amount by rememberSaveable(initial?.id) { mutableStateOf(initial?.amount?.toString().orEmpty()) }
    var date by rememberSaveable(initial?.id) { mutableStateOf(initial?.expenseDate ?: java.time.LocalDate.now().toString()) }
    var notes by rememberSaveable(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                var categoryMenuExpanded by remember { mutableStateOf(false) }
                androidx.compose.foundation.layout.Box {
                    TextButton(onClick = { categoryMenuExpanded = true }) {
                        Text("Category: " + category.replaceFirstChar { it.uppercase() })
                    }
                    androidx.compose.material3.DropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = { categoryMenuExpanded = false }
                    ) {
                        listOf("maintenance", "repairs", "utilities", "taxes", "insurance", "cleaning", "other").forEach { option ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(option.replaceFirstChar { it.uppercase() }) },
                                onClick = { category = option; categoryMenuExpanded = false }
                            )
                        }
                    }
                }
                OutlinedTextField(description, { description = it }, label = { Text("Description") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(amount, { amount = it }, label = { Text("Amount (₹)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(date, { date = it }, label = { Text("Expense date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(enabled = !saving, onClick = { onSave(category, description, amount, date, notes) }) {
                Text(if (saving) "Saving…" else "Save")
            }
        },
        dismissButton = { TextButton(enabled = !saving, onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PropertyFormDialog(
    title: String,
    initial: PropertyDto? = null,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, String?) -> Unit
) {
    var name by rememberSaveable(initial?.id) { mutableStateOf(initial?.name.orEmpty()) }
    var address by rememberSaveable(initial?.id) { mutableStateOf(initial?.fullAddress.orEmpty()) }
    var city by rememberSaveable(initial?.id) { mutableStateOf(initial?.city.orEmpty()) }
    var region by rememberSaveable(initial?.id) { mutableStateOf(initial?.state.orEmpty()) }
    var pin by rememberSaveable(initial?.id) { mutableStateOf(initial?.pinCode.orEmpty()) }
    var description by rememberSaveable(initial?.id) { mutableStateOf(initial?.description.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Property name") }, isError = name.isBlank(), supportingText = { if (name.isBlank()) Text("Property name is required") }, singleLine = true)
                OutlinedTextField(address, { address = it }, label = { Text("Full address") }, isError = address.isBlank(), supportingText = { if (address.isBlank()) Text("Full address is required") }, minLines = 2)
                OutlinedTextField(city, { city = it }, label = { Text("City") }, isError = city.isBlank(), supportingText = { if (city.isBlank()) Text("City is required") }, singleLine = true)
                OutlinedTextField(region, { region = it }, label = { Text("State") }, isError = region.isBlank(), supportingText = { if (region.isBlank()) Text("State is required") }, singleLine = true)
                OutlinedTextField(pin, { pin = it.filter(Char::isDigit).take(6) }, label = { Text("PIN code") }, isError = !pin.matches(Regex("^[1-9][0-9]{5}$")), supportingText = { if (!pin.matches(Regex("^[1-9][0-9]{5}$"))) Text("Enter a valid six-digit Indian PIN code") }, singleLine = true)
                OutlinedTextField(description, { description = it }, label = { Text("Description (optional)") }, minLines = 2)
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving,
                onClick = { onSave(name.trim(), address.trim(), city.trim(), region.trim(), pin, description.trim().ifBlank { null }) }
            ) { Text(if (saving) "Saving…" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") } }
    )
}

@Composable
private fun RoomFormDialog(
    title: String,
    initial: RoomDto? = null,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String?) -> Unit
) {
    var number by rememberSaveable(initial?.id) { mutableStateOf(initial?.roomNumber.orEmpty()) }
    var floor by rememberSaveable(initial?.id) { mutableStateOf(initial?.floor.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(number, { number = it }, label = { Text("Room number or name") }, isError = number.isBlank(), supportingText = { if (number.isBlank()) Text("Room number or name is required") }, singleLine = true)
                OutlinedTextField(floor, { floor = it }, label = { Text("Floor (optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(enabled = !saving && number.trim().isNotBlank(), onClick = { onSave(number.trim(), floor.trim().ifBlank { null }) }) {
                Text(if (saving) "Saving…" else "Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !saving) { Text("Cancel") } }
    )
}


@Composable
private fun PropertyDocumentsSection(client: io.github.jan.supabase.SupabaseClient, propertyId: String) {
    val context = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val repository = remember(client) { SupabasePropertyDocumentRepository(client) }
    val tenancyRepository = remember(client) { SupabaseTenancyRepository(client) }
    var documents by remember(propertyId) { mutableStateOf<List<PropertyDocumentDto>>(emptyList()) }
    var activeTenancies by remember(propertyId) { mutableStateOf<List<TenancyDto>>(emptyList()) }
    var tenantNames by remember(propertyId) { mutableStateOf<Map<String, String>>(emptyMap()) }
    var selectedTenancy by remember(propertyId) { mutableStateOf<TenancyDto?>(null) }
    var associationMenuExpanded by remember { mutableStateOf(false) }
    var loading by remember(propertyId) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var deleteTarget by remember { mutableStateOf<PropertyDocumentDto?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                busy = true
                error = null
                try {
                    val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
                    val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    } ?: "rental-document"
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Unable to read selected file.")
                    val saved = repository.upload(
                        propertyId = propertyId,
                        documentName = name,
                        mimeType = mime,
                        bytes = bytes,
                        tenantId = selectedTenancy?.tenantId,
                        tenancyId = selectedTenancy?.id
                    )
                    documents = documents + saved
                } catch (failure: Throwable) {
                    error = failure.message ?: "Unable to upload document."
                } finally { busy = false }
            }
        }
    }
    LaunchedEffect(propertyId) {
        loading = true
        error = null
        try {
            documents = repository.list(propertyId)
        } catch (failure: Throwable) {
            error = failure.message ?: "Unable to load documents."
        }
        try {
            val tenants = tenancyRepository.getTenants()
            val today = java.time.LocalDate.now().toString()
            activeTenancies = tenancyRepository.getTenancies().filter {
                it.id != null && it.propertyId == propertyId && (it.endDate == null || it.endDate >= today)
            }
            tenantNames = tenants.mapNotNull { tenant ->
                tenant.id?.let { it to tenant.fullName }
            }.toMap()
        } catch (failure: Throwable) {
            if (error == null) error = failure.message ?: "Unable to load tenant assignments."
        } finally {
            loading = false
        }
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Agreements & documents", style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                TextButton(enabled = !busy, onClick = { associationMenuExpanded = true }) {
                    Text(selectedTenancy?.let { "For: " + (tenantNames[it.tenantId] ?: "Tenant") } ?: "For: Property only")
                }
                DropdownMenu(expanded = associationMenuExpanded, onDismissRequest = { associationMenuExpanded = false }) {
                    DropdownMenuItem(
                        text = { Text("Property only") },
                        onClick = { selectedTenancy = null; associationMenuExpanded = false }
                    )
                    activeTenancies.forEach { tenancy ->
                        DropdownMenuItem(
                            text = { Text((tenantNames[tenancy.tenantId] ?: "Tenant") + " · " + tenancy.startDate) },
                            onClick = { selectedTenancy = tenancy; associationMenuExpanded = false }
                        )
                    }
                }
            }
            TextButton(enabled = !busy, onClick = { picker.launch(arrayOf("application/pdf", "image/jpeg", "image/png")) }) {
                Icon(Icons.Default.Add, null); Text(" Upload")
            }
        }
        Text("Choose a current or upcoming tenancy to link an agreement to its tenant, or keep Property only. Private files · PDF, JPG or PNG · 10 MB maximum", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        if (loading || busy) CircularProgressIndicator()
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (!loading && documents.isEmpty() && error == null) Text("No documents uploaded yet.")
        documents.forEach { document ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text(document.documentName, fontWeight = FontWeight.SemiBold)
                    Text(document.mimeType + " · " + (document.fileSizeBytes / 1024) + " KB", style = MaterialTheme.typography.bodySmall)
                    document.tenantId?.let { tenantId ->
                        Text(
                            "Linked to: " + (tenantNames[tenantId] ?: "Tenant") +
                                if (document.tenancyId != null) " · Tenancy agreement" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                TextButton(enabled = !busy, onClick = {
                    scope.launch {
                        busy = true
                        error = null
                        try {
                            val bytes = repository.download(document)
                            val documentsDir = File(context.cacheDir, "documents").apply { mkdirs() }
                            val file = File(documentsDir, "rental-document-${document.id}")
                            file.writeBytes(bytes)
                            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, document.mimeType)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Open document"))
                        } catch (failure: Throwable) {
                            error = failure.message ?: "Unable to open document."
                        } finally { busy = false }
                    }
                }) { Text("Open") }
                TextButton(enabled = !busy, onClick = { deleteTarget = document }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            }
        }
    }
    deleteTarget?.let { document ->
        AlertDialog(
            onDismissRequest = { if (!busy) deleteTarget = null },
            title = { Text("Delete document?") },
            text = { Text("This permanently deletes ${document.documentName} from private storage.") },
            confirmButton = { TextButton(enabled = !busy, onClick = {
                scope.launch {
                    busy = true
                    error = null
                    try { repository.delete(document); documents = documents.filterNot { it.id == document.id }; deleteTarget = null }
                    catch (failure: Throwable) { error = failure.message ?: "Unable to delete document." }
                    finally { busy = false }
                }
            }) { Text("Delete") } },
            dismissButton = { TextButton(enabled = !busy, onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }
}


@Composable
private fun PropertiesRouteWithOverride(
    modifier: Modifier,
    vm: PropertyViewModel
) {
    val state by vm.state.collectAsState()
    var selectedProperty by remember { mutableStateOf<PropertyDto?>(null) }
    var addingProperty by rememberSaveable { mutableStateOf(false) }
    var editingProperty by remember { mutableStateOf<PropertyDto?>(null) }
    var addingRoom by rememberSaveable { mutableStateOf(false) }
    var editingRoom by remember { mutableStateOf<RoomDto?>(null) }

    LaunchedEffect(Unit) { vm.loadProperties() }
    LaunchedEffect(selectedProperty?.id) {
        selectedProperty?.id?.let(vm::loadRooms)
    }
    LaunchedEffect(state.saveSuccessCount) {
        if (state.saveSuccessCount > 0) {
            addingProperty = false
            editingProperty = null
            addingRoom = false
            editingRoom = null
        }
    }

    if (selectedProperty == null) {
        Scaffold(
            modifier = modifier,
            floatingActionButton = {
                FloatingActionButton(onClick = { addingProperty = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add property")
                }
            }
        ) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text("Your properties", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("${state.properties.size} properties", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (state.isLoading && state.properties.isEmpty()) item { CircularProgressIndicator() }
                items(state.properties, key = { it.id ?: it.name }) { property ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { selectedProperty = property },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Default.Apartment, contentDescription = null)
                            Column(Modifier.weight(1f)) {
                                Text(property.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(property.fullAddress, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${property.city}, ${property.state} ${property.pinCode}", style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { editingProperty = property }) { Icon(Icons.Default.Edit, contentDescription = "Edit property") }
                        }
                    }
                }
                state.errorMessage?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
            }
        }
    } else {
        val property = state.properties.firstOrNull { it.id == selectedProperty?.id } ?: selectedProperty!!
        val rooms = state.roomsByProperty[property.id].orEmpty()
        Scaffold(
            modifier = modifier,
            floatingActionButton = {
                FloatingActionButton(onClick = { addingRoom = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add room")
                }
            }
        ) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    TextButton(onClick = { selectedProperty = null }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = null)
                        Text(" All properties")
                    }
                    Text(property.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text(property.fullAddress, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${property.city}, ${property.state} ${property.pinCode}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row {
                        Text("Rooms (${rooms.size})", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        TextButton(onClick = { editingProperty = property }) { Icon(Icons.Default.Edit, contentDescription = "Edit property"); Text(" Edit") }
                    }
                }
                if (state.isLoading && rooms.isEmpty()) item { CircularProgressIndicator() }
                if (rooms.isEmpty() && !state.isLoading) item { Text("No rooms yet. Add your first room.") }
                items(rooms, key = { it.id ?: it.roomNumber }) { room ->
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(room.roomNumber, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(room.floor?.takeIf { it.isNotBlank() }?.let { "Floor: $it" } ?: "Floor not specified")
                            }
                            IconButton(onClick = { editingRoom = room }) { Icon(Icons.Default.Edit, contentDescription = "Edit room") }
                        }
                    }
                }
                state.errorMessage?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
            }
        }
    }

    if (addingProperty) PropertyFormDialog(
        title = "Add property",
        saving = state.isSaving,
        onDismiss = { addingProperty = false },
        onSave = { name, address, city, region, pin, description ->
            vm.addProperty(name, address, city, region, pin, description)
        }
    )
    editingProperty?.let { property ->
        PropertyFormDialog(
            title = "Edit property",
            initial = property,
            saving = state.isSaving,
            onDismiss = { editingProperty = null },
            onSave = { name, address, city, region, pin, description ->
                vm.updateProperty(property.copy(name = name, fullAddress = address, city = city, state = region, pinCode = pin, description = description))
            }
        )
    }
    if (addingRoom) RoomFormDialog(
        title = "Add room",
        saving = state.isSaving,
        onDismiss = { addingRoom = false },
        onSave = { number, floor -> selectedProperty?.id?.let { vm.addRoom(it, number, floor) } }
    )
    editingRoom?.let { room ->
        RoomFormDialog(
            title = "Edit room",
            initial = room,
            saving = state.isSaving,
            onDismiss = { editingRoom = null },
            onSave = { number, floor -> vm.updateRoom(room.copy(roomNumber = number, floor = floor)) }
        )
    }
}

