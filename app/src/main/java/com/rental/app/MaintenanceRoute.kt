package com.rental.app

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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import kotlinx.coroutines.CancellationException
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
import com.rental.app.data.model.MaintenanceRequestDto
import com.rental.app.data.model.PropertyDto
import com.rental.app.data.model.RoomDto
import com.rental.app.data.remote.SupabaseClientProvider
import com.rental.app.data.repository.SupabaseMaintenanceRepository
import com.rental.app.data.repository.SupabasePropertyRepository
import com.rental.app.features.maintenance.MaintenanceViewModel
import io.github.jan.supabase.auth.auth

@Composable
internal fun MaintenanceRoute(modifier: Modifier = Modifier) {
    val clientResult = remember { SupabaseClientProvider.get() }
    if (clientResult.isFailure) {
        Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Backend configuration is missing.", color = MaterialTheme.colorScheme.error)
            Text("Configure the Supabase URL and publishable key, then rebuild.")
        }
        return
    }
    val client = clientResult.getOrThrow()
    val landlordId = client.auth.currentUserOrNull()?.id
    if (landlordId == null) {
        Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
            Text("Your session has expired. Please sign in again.")
        }
        return
    }
    val vm: MaintenanceViewModel = viewModel(factory = remember(client, landlordId) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                MaintenanceViewModel(SupabaseMaintenanceRepository(client), { landlordId }) as T
        }
    })
    val state by vm.state.collectAsState()
    var properties by remember { mutableStateOf<List<PropertyDto>>(emptyList()) }
    var rooms by remember { mutableStateOf<List<RoomDto>>(emptyList()) }
    var selectedPropertyId by rememberSaveable { mutableStateOf<String?>(null) }
    var propertyMenu by remember { mutableStateOf(false) }
    var roomMenu by remember { mutableStateOf(false) }
    var selectedRoomId by rememberSaveable { mutableStateOf<String?>(null) }
    var loadingProperties by remember { mutableStateOf(true) }
    var propertyLoadError by remember { mutableStateOf<String?>(null) }
    var roomLoadError by remember { mutableStateOf<String?>(null) }
    var propertyRetry by remember { mutableStateOf(0) }
    var roomRetry by remember { mutableStateOf(0) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var editingStatus by remember { mutableStateOf<MaintenanceRequestDto?>(null) }
    var deleting by remember { mutableStateOf<MaintenanceRequestDto?>(null) }
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("general") }
    var priority by rememberSaveable { mutableStateOf("normal") }
    var status by rememberSaveable { mutableStateOf("open") }
    var scheduledDate by rememberSaveable { mutableStateOf("") }
    var completedDate by rememberSaveable { mutableStateOf("") }
    var resolutionNotes by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(propertyRetry) {
        loadingProperties = true
        propertyLoadError = null
        try {
            properties = SupabasePropertyRepository(client).getProperties()
            selectedPropertyId = properties.firstOrNull()?.id
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            properties = emptyList()
            selectedPropertyId = null
            propertyLoadError = failure.message?.takeIf { it.isNotBlank() }
                ?: "Couldn't load your properties. Check your connection and try again."
        } finally {
            loadingProperties = false
        }
    }
    LaunchedEffect(selectedPropertyId, roomRetry) {
        selectedRoomId = null
        rooms = emptyList()
        roomLoadError = null
        selectedPropertyId?.let { id ->
            try {
                rooms = SupabasePropertyRepository(client).getRooms(id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                roomLoadError = failure.message?.takeIf { it.isNotBlank() }
                    ?: "Couldn't load rooms for this property."
            }
        }
        selectedPropertyId?.let(vm::loadRequests) ?: vm.clearRequests()
    }
    LaunchedEffect(state.saveSuccessCount) {
        if (state.saveSuccessCount > 0) {
            adding = false
            editingStatus = null
            deleting = null
            title = ""
            description = ""
            scheduledDate = ""
            completedDate = ""
            resolutionNotes = ""
        }
    }

    androidx.compose.material3.Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            if (properties.isNotEmpty() && !loadingProperties) {
                FloatingActionButton(
                    onClick = { adding = true },
                    modifier = Modifier.padding(16.dp)
                ) { Icon(Icons.Default.Add, contentDescription = "Add maintenance request") }
            }
        }
    ) { contentPadding ->
    Column(Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        Text("Maintenance", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Track repairs and property issues.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = { propertyMenu = true }, enabled = properties.isNotEmpty()) {
            Text(properties.firstOrNull { it.id == selectedPropertyId }?.name ?: if (loadingProperties) "Loading properties…" else "Select property")
        }
        if (loadingProperties) CircularProgressIndicator()
        propertyLoadError?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { propertyRetry++ }) { Text("Retry property loading") }
        }
        roomLoadError?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { roomRetry++ }) {
                Text("Reload rooms")
            }
        }
        DropdownMenu(expanded = propertyMenu, onDismissRequest = { propertyMenu = false }) {
            properties.forEach { property ->
                DropdownMenuItem(text = { Text(property.name) }, onClick = {
                    selectedPropertyId = property.id
                    propertyMenu = false
                })
            }
        }
        if (state.isLoading && state.requests.isEmpty()) CircularProgressIndicator()
        state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        state.successMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        if (properties.isEmpty() && !loadingProperties) {
            Text("Add a property before creating a maintenance request.", modifier = Modifier.padding(top = 20.dp))
        } else if (state.requests.isEmpty() && !state.isLoading) {
            Text("No maintenance requests for this property yet.", modifier = Modifier.padding(top = 20.dp))
        }
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.requests, key = { it.id ?: it.title }) { request ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(request.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("${request.category.replace('_', ' ')} • ${request.priority} priority • ${request.status.replace('_', ' ')}")
                        Text(request.description)
                        Text("Reported: ${request.reportedDate}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        request.scheduledDate?.let { Text("Scheduled: $it") }
                        request.completedDate?.let { Text("Completed: $it") }
                        request.resolutionNotes?.let { Text("Resolution: $it") }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                editingStatus = request
                                status = request.status
                                scheduledDate = request.scheduledDate.orEmpty()
                                completedDate = request.completedDate.orEmpty()
                                resolutionNotes = request.resolutionNotes.orEmpty()
                            }) { Text("Update") }
                            TextButton(onClick = { deleting = request }) { Text("Delete") }
                        }
                    }
                }
            }
        }
    }
    }

    if (adding) {
        AlertDialog(
            onDismissRequest = { if (!state.isSaving) adding = false },
            title = { Text("New maintenance request") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(description, { description = it }, label = { Text("Description") })
                    Text("Category")
                    ChoiceMenu(category, listOf("general", "plumbing", "electrical", "appliance", "structural", "cleaning", "pest_control", "other")) { category = it }
                    Text("Priority")
                    ChoiceMenu(priority, listOf("low", "normal", "high", "urgent")) { priority = it }
                    Text("Room (optional)")
                    TextButton(onClick = { roomMenu = true }) {
                        Text(rooms.firstOrNull { it.id == selectedRoomId }?.roomNumber ?: "Whole property")
                    }
                    DropdownMenu(expanded = roomMenu, onDismissRequest = { roomMenu = false }) {
                        DropdownMenuItem(text = { Text("Whole property") }, onClick = { selectedRoomId = null; roomMenu = false })
                        rooms.forEach { room ->
                            DropdownMenuItem(text = { Text(room.roomNumber) }, onClick = { selectedRoomId = room.id; roomMenu = false })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = !state.isSaving, onClick = {
                    selectedPropertyId?.let { vm.createRequest(it, selectedRoomId, title, description, category, priority) }
                }) { Text(if (state.isSaving) "Saving…" else "Create") }
            },
            dismissButton = { TextButton(onClick = { adding = false }) { Text("Cancel") } }
        )
    }
    editingStatus?.let { request ->
        AlertDialog(
            onDismissRequest = { if (!state.isSaving) editingStatus = null },
            title = { Text("Update maintenance") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Status")
                    ChoiceMenu(status, listOf("open", "scheduled", "in_progress", "completed", "cancelled")) { status = it }
                    OutlinedTextField(scheduledDate, { scheduledDate = it }, label = { Text("Scheduled date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(completedDate, { completedDate = it }, label = { Text("Completed date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(resolutionNotes, { resolutionNotes = it }, label = { Text("Resolution notes") })
                }
            },
            confirmButton = {
                TextButton(enabled = !state.isSaving, onClick = {
                    vm.updateStatus(request, status, scheduledDate.ifBlank { null }, completedDate.ifBlank { null }, resolutionNotes)
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingStatus = null }) { Text("Cancel") } }
        )
    }
    deleting?.let { request ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete request?") },
            text = { Text("This will permanently delete “${request.title}”.") },
            confirmButton = {
                TextButton(enabled = !state.isSaving, onClick = { vm.deleteRequest(request) }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ChoiceMenu(value: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    TextButton(onClick = { expanded = true }) { Text(value.replace('_', ' ')) }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        options.forEach { option ->
            DropdownMenuItem(text = { Text(option.replace('_', ' ')) }, onClick = { onSelect(option); expanded = false })
        }
    }
}
