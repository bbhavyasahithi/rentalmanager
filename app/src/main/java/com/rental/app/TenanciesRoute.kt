package com.rental.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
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
import com.rental.app.data.model.TenancyDto
import com.rental.app.data.remote.SupabaseClientProvider
import com.rental.app.data.repository.SupabaseTenancyRepository
import com.rental.app.data.repository.SupabaseSecurityDepositRepository
import com.rental.app.features.deposits.SecurityDepositViewModel
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import com.rental.app.features.tenancies.TenancyFormValues
import com.rental.app.features.tenancies.TenancyViewModel
import com.rental.app.features.tenancies.RoomOccupancyCalculator
import com.rental.app.features.tenancies.RoomOccupancyStatus

@Composable
internal fun TenanciesRoute(modifier: Modifier = Modifier) {
    val clientResult = remember { SupabaseClientProvider.get() }
    if (clientResult.isFailure) {
        Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Backend configuration is missing.", color = MaterialTheme.colorScheme.error)
            Text("Configure the Supabase URL and publishable key, then rebuild.")
        }
        return
    }
    val client = clientResult.getOrThrow()
    val vm: TenancyViewModel = viewModel(factory = remember(client) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                TenancyViewModel(SupabaseTenancyRepository(client)) as T
        }
    })
    val state by vm.state.collectAsState()
    val depositVm: SecurityDepositViewModel = viewModel(factory = remember(client) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                SecurityDepositViewModel(SupabaseSecurityDepositRepository(client)) as T
        }
    })
    val depositState by depositVm.state.collectAsState()
    var depositTarget by remember { mutableStateOf<TenancyDto?>(null) }
    var depositType by rememberSaveable { mutableStateOf("received") }
    var depositAmount by rememberSaveable { mutableStateOf("") }
    var depositDate by rememberSaveable { mutableStateOf(java.time.LocalDate.now().toString()) }
    var depositReason by rememberSaveable { mutableStateOf("") }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var moveOutTarget by remember { mutableStateOf<TenancyDto?>(null) }

    LaunchedEffect(Unit) { vm.load() }
    LaunchedEffect(depositTarget?.id) { depositTarget?.id?.let { depositVm.load(it) } }
    LaunchedEffect(state.saveSuccessCount) {
        if (state.saveSuccessCount > 0) {
            showAdd = false
            moveOutTarget = null
        }
    }

    androidx.compose.material3.Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(onClick = { showAdd = true }) {
                Icon(Icons.Default.Add, contentDescription = "Assign tenant to room")
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("Occupancy", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Room assignments and tenancy dates", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val roomOccupancies = RoomOccupancyCalculator.calculate(state.rooms, state.tenancies)
            val occupiedCount = roomOccupancies.count { it.status == RoomOccupancyStatus.OCCUPIED }
            val scheduledCount = roomOccupancies.count { it.status == RoomOccupancyStatus.SCHEDULED }
            val vacantCount = roomOccupancies.count { it.status == RoomOccupancyStatus.VACANT }
            item {
                Text("Room availability", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("$occupiedCount occupied · $vacantCount vacant · $scheduledCount scheduled", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (roomOccupancies.isNotEmpty()) {
                items(roomOccupancies, key = { "room-${it.room.id}" }) { occupancy ->
                    val propertyName = state.properties.firstOrNull { it.id == occupancy.room.propertyId }?.name ?: "Property"
                    val tenantName = occupancy.tenancy?.let { tenancy ->
                        state.tenants.firstOrNull { it.id == tenancy.tenantId }?.fullName
                    }
                    val statusText = when (occupancy.status) {
                        RoomOccupancyStatus.OCCUPIED -> "Occupied"
                        RoomOccupancyStatus.SCHEDULED -> "Scheduled from ${occupancy.tenancy?.startDate}"
                        RoomOccupancyStatus.VACANT -> "Vacant"
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("${occupancy.room.roomNumber} · $propertyName", fontWeight = FontWeight.SemiBold)
                            Text(statusText, color = if (occupancy.status == RoomOccupancyStatus.OCCUPIED) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            if (tenantName != null && occupancy.status == RoomOccupancyStatus.OCCUPIED) Text("Tenant: $tenantName")
                        }
                    }
                }
            }
            if (state.isLoading && state.tenancies.isEmpty()) item { CircularProgressIndicator() }
            if (!state.isLoading && state.tenancies.isEmpty() && state.errorMessage == null) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.MeetingRoom, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("No room assignments yet", fontWeight = FontWeight.SemiBold)
                            Text("Assign a registered tenant to a room to start tracking occupancy.")
                            TextButton(onClick = { showAdd = true }) { Text("Create first tenancy") }
                        }
                    }
                }
            }
            items(state.tenancies, key = { it.id ?: "${it.roomId}-${it.startDate}" }) { tenancy ->
                val tenantName = state.tenants.firstOrNull { it.id == tenancy.tenantId }?.fullName ?: "Tenant"
                val propertyName = state.properties.firstOrNull { it.id == tenancy.propertyId }?.name ?: "Property"
                val roomName = state.rooms.firstOrNull { it.id == tenancy.roomId }?.roomNumber ?: "Room ID: ${tenancy.roomId.take(8)}"
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(tenantName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("$propertyName · $roomName")
                        Text("Move-in: ${tenancy.startDate}")
                        Text("Move-out: ${tenancy.endDate ?: "Not set"}")
                        Text("Monthly rent: ₹${"%.2f".format(tenancy.monthlyRent)}")
                        TextButton(onClick = {
                            depositTarget = tenancy
                            depositType = "received"
                            depositAmount = ""
                            depositDate = java.time.LocalDate.now().toString()
                            depositReason = ""
                        }) { Text("Security deposit") }
                        if (tenancy.endDate == null) {
                            TextButton(onClick = { moveOutTarget = tenancy }) { Text("Record move-out") }
                        }
                    }
                }
            }
            state.errorMessage?.let { message ->
                item {
                    Text(message, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = vm::load) { Text("Try again") }
                }
            }
            state.successMessage?.let { message -> item { Text(message, color = MaterialTheme.colorScheme.primary) } }
        }
    }

    if (showAdd) {
        TenancyFormDialog(
            tenants = state.tenants.mapNotNull { t -> t.id?.let { it to t.fullName } },
            properties = state.properties.mapNotNull { p -> p.id?.let { it to p.name } },
            rooms = state.rooms.mapNotNull { r -> r.id?.let { Triple(it, r.roomNumber, r.propertyId) } },
            saving = state.isSaving,
            onPropertySelected = vm::loadRooms,
            onDismiss = { if (!state.isSaving) showAdd = false },
            onSave = vm::addTenancy
        )
    }

    depositTarget?.let { tenancy ->
        AlertDialog(
            onDismissRequest = { if (!depositState.saving) depositTarget = null },
            title = { Text("Security deposit") },
            text = {
                Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Current balance: ₹" + String.format(java.util.Locale.getDefault(), "%.2f", depositState.balance), fontWeight = FontWeight.SemiBold)
                    if (depositState.loading) CircularProgressIndicator()
                    depositState.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    depositState.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                    Text("Transaction history", fontWeight = FontWeight.SemiBold)
                    if (!depositState.loading && depositState.transactions.isEmpty()) Text("No deposit transactions recorded.")
                    depositState.transactions.forEach { transaction ->
                        Text("${transaction.transactionType.replaceFirstChar { it.uppercase() }} · ₹" + String.format(java.util.Locale.getDefault(), "%.2f", transaction.amount) + " · ${transaction.transactionDate}")
                        transaction.reason?.let { Text("Reason: " + it, style = MaterialTheme.typography.bodySmall) }
                    }
                    Text("New transaction", fontWeight = FontWeight.SemiBold)
                    ChoiceField(
                        "Transaction type",
                        listOf("received" to "Deposit received", "deduction" to "Deduction", "refund" to "Refund"),
                        depositType,
                        !depositState.saving
                    ) { depositType = it }
                    OutlinedTextField(
                        value = depositAmount, onValueChange = { depositAmount = it },
                        label = { Text("Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true, enabled = !depositState.saving,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = depositDate, onValueChange = { depositDate = it },
                        label = { Text("Transaction date (YYYY-MM-DD)") },
                        singleLine = true, enabled = !depositState.saving,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (depositType != "received") {
                        OutlinedTextField(
                            value = depositReason, onValueChange = { depositReason = it },
                            label = { Text("Reason (required)") }, minLines = 2,
                            enabled = !depositState.saving, modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = !depositState.saving && !depositState.loading, onClick = {
                    depositVm.record(depositType, depositAmount, depositDate, depositReason)
                }) { Text(if (depositState.saving) "Saving…" else "Save transaction") }
            },
            dismissButton = {
                TextButton(enabled = !depositState.saving, onClick = { depositTarget = null }) { Text("Close") }
            }
        )
    }

    moveOutTarget?.let { tenancy ->
        var date by remember(tenancy.id) { mutableStateOf(java.time.LocalDate.now().toString()) }
        AlertDialog(
            onDismissRequest = { if (!state.isSaving) moveOutTarget = null },
            title = { Text("Record move-out") },
            text = {
                OutlinedTextField(
                    value = date, onValueChange = { date = it },
                    label = { Text("Move-out date (YYYY-MM-DD)") },
                    singleLine = true, enabled = !state.isSaving
                )
            },
            confirmButton = {
                TextButton(enabled = !state.isSaving, onClick = { vm.moveOut(tenancy, date) }) { Text("Save date") }
            },
            dismissButton = { TextButton(enabled = !state.isSaving, onClick = { moveOutTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun TenancyFormDialog(
    tenants: List<Pair<String, String>>,
    properties: List<Pair<String, String>>,
    rooms: List<Triple<String, String, String>>,
    saving: Boolean,
    onPropertySelected: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (TenancyFormValues) -> Unit
) {
    var tenantId by rememberSaveable { mutableStateOf("") }
    var propertyId by rememberSaveable { mutableStateOf("") }
    var roomId by rememberSaveable { mutableStateOf("") }
    var startDate by rememberSaveable { mutableStateOf(java.time.LocalDate.now().toString()) }
    var endDate by rememberSaveable { mutableStateOf("") }
    var rent by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Assign tenant to room") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoiceField("Tenant", tenants, tenantId, !saving) { tenantId = it }
                ChoiceField("Property", properties, propertyId, !saving) {
                    propertyId = it
                    roomId = ""
                    onPropertySelected(it)
                }
                ChoiceField("Room", rooms.filter { it.third == propertyId }.map { it.first to it.second }, roomId, !saving && propertyId.isNotBlank()) { roomId = it }
                OutlinedTextField(
                    value = startDate, onValueChange = { startDate = it },
                    label = { Text("Move-in date (YYYY-MM-DD)") },
                    singleLine = true, enabled = !saving, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = endDate, onValueChange = { endDate = it },
                    label = { Text("Move-out date (optional)") },
                    placeholder = { Text("Leave blank if ongoing") },
                    singleLine = true, enabled = !saving, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = rent, onValueChange = { rent = it },
                    label = { Text("Agreed monthly rent (₹)") },
                    singleLine = true, enabled = !saving, modifier = Modifier.fillMaxWidth()
                )
                Text("Dates use YYYY-MM-DD. Room overlap is checked by the database.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = !saving, onClick = {
                onSave(TenancyFormValues(tenantId, propertyId, roomId, startDate, endDate, rent))
            }) { Text(if (saving) "Saving…" else "Create tenancy") }
        },
        dismissButton = { TextButton(enabled = !saving, onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ChoiceField(
    label: String,
    options: List<Pair<String, String>>,
    selectedId: String,
    enabled: Boolean,
    onSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        OutlinedTextField(
            value = options.firstOrNull { it.first == selectedId }?.second.orEmpty(),
            onValueChange = {},
            label = { Text(label) },
            placeholder = { Text("Select $label") },
            readOnly = true,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().clickable(enabled = enabled) { expanded = true }
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = { onSelected(id); expanded = false }
                )
            }
        }
    }
}
