package com.rental.app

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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rental.app.data.model.TenantDto
import com.rental.app.data.remote.SupabaseClientProvider
import com.rental.app.data.repository.SupabaseTenantRepository
import com.rental.app.features.tenants.TenantFormValues
import com.rental.app.features.tenants.TenantViewModel
import com.rental.app.features.tenants.findDashboardTenantTarget

@Composable
internal fun TenantsRoute(
    modifier: Modifier = Modifier,
    viewModelOverride: TenantViewModel? = null,
    targetTenantId: String? = null,
    onTargetHandled: () -> Unit = {},
    onBackToDashboard: (() -> Unit)? = null
) {
    val clientResult = remember { SupabaseClientProvider.get() }
    val vm = viewModelOverride ?: if (clientResult.isSuccess) {
        val client = clientResult.getOrThrow()
        viewModel(factory = remember(client) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    TenantViewModel(SupabaseTenantRepository(client)) as T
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
    var addingTenant by rememberSaveable { mutableStateOf(false) }
    var editingTenant by remember { mutableStateOf<TenantDto?>(null) }
    var selectedTenant by remember { mutableStateOf<TenantDto?>(null) }

    var targetTenantNotFound by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { vm.loadTenants() }
    LaunchedEffect(targetTenantId) {
        if (targetTenantId != null) {
            targetTenantNotFound = false
            selectedTenant = null
        }
    }
    LaunchedEffect(state.tenants, state.isLoading, state.errorMessage, targetTenantId, state.hasLoaded) {
        if (targetTenantId != null && state.hasLoaded && !state.isLoading && state.errorMessage == null) {
            val target = findDashboardTenantTarget(state.tenants, targetTenantId)
            if (target != null) selectedTenant = target else targetTenantNotFound = true
            onTargetHandled()
        }
    }
    LaunchedEffect(state.saveSuccessCount) {
        if (state.saveSuccessCount > 0) {
            addingTenant = false
            editingTenant = null
        }
    }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(onClick = { addingTenant = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add tenant")
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(Modifier.height(4.dp))
                Text("Your tenants", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("${state.tenants.size} registered", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (state.isLoading && state.tenants.isEmpty()) item { CircularProgressIndicator() }
            if (state.tenants.isEmpty() && !state.isLoading && state.errorMessage == null) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.People, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("No tenants yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text("Add a tenant to keep their contact details organised.")
                            TextButton(onClick = { addingTenant = true }) { Text("Add your first tenant") }
                        }
                    }
                }
            }
            items(state.tenants, key = { it.id ?: it.phone }) { tenant ->
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { selectedTenant = tenant },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(tenant.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(tenant.phone, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            tenant.email?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        }
                        IconButton(onClick = { editingTenant = tenant }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit ${tenant.fullName}")
                        }
                    }
                }
            }
            state.errorMessage?.let { message ->
                item {
                    Text(message, color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { vm.loadTenants() }) { Text("Try again") }
                }
            }
            state.successMessage?.let { message ->
                item { Text(message, color = MaterialTheme.colorScheme.primary) }
            }
        }
    }

    if (targetTenantNotFound) {
        AlertDialog(
            onDismissRequest = { targetTenantNotFound = false },
            title = { Text("Tenant unavailable") },
            text = { Text("This tenant could not be found or is no longer available to this account.") },
            confirmButton = {
                TextButton(onClick = { targetTenantNotFound = false }) { Text("Close") }
            },
            dismissButton = {
                onBackToDashboard?.let { returnToDashboard ->
                    TextButton(onClick = { targetTenantNotFound = false; returnToDashboard() }) {
                        Text("Back to dashboard")
                    }
                }
            }
        )
    }

    if (addingTenant) TenantFormDialog(
        title = "Add tenant",
        saving = state.isSaving,
        onDismiss = { if (!state.isSaving) addingTenant = false },
        onSave = vm::addTenant
    )
    editingTenant?.let { tenant ->
        TenantFormDialog(
            title = "Edit tenant",
            initial = tenant,
            saving = state.isSaving,
            onDismiss = { if (!state.isSaving) editingTenant = null },
            onSave = { vm.updateTenant(tenant, it) }
        )
    }
    selectedTenant?.let { tenant ->
        AlertDialog(
            onDismissRequest = { selectedTenant = null },
            title = { Text(tenant.fullName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Phone: ${tenant.phone}")
                    tenant.email?.let { Text("Email: $it") }
                    tenant.alternateContact?.let { Text("Alternate contact: $it") }
                    tenant.notes?.takeIf { it.isNotBlank() }?.let { Text("Notes: $it") }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedTenant = null; editingTenant = tenant }) { Text("Edit details") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    onBackToDashboard?.let { returnToDashboard ->
                        TextButton(onClick = { selectedTenant = null; returnToDashboard() }) { Text("Back to dashboard") }
                    }
                    TextButton(onClick = { selectedTenant = null }) { Text("Close") }
                }
            }
        )
    }
}

@Composable
private fun TenantFormDialog(
    title: String,
    initial: TenantDto? = null,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (TenantFormValues) -> Unit
) {
    var fullName by rememberSaveable(initial?.id) { mutableStateOf(initial?.fullName.orEmpty()) }
    var phone by rememberSaveable(initial?.id) { mutableStateOf(initial?.phone.orEmpty()) }
    var email by rememberSaveable(initial?.id) { mutableStateOf(initial?.email.orEmpty()) }
    var alternate by rememberSaveable(initial?.id) { mutableStateOf(initial?.alternateContact.orEmpty()) }
    var notes by rememberSaveable(initial?.id) { mutableStateOf(initial?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = fullName, onValueChange = { fullName = it },
                    label = { Text("Full name *") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), enabled = !saving
                )
                OutlinedTextField(
                    value = phone, onValueChange = { phone = it },
                    label = { Text("Phone number *") }, placeholder = { Text("+91 98765 43210") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !saving
                )
                OutlinedTextField(
                    value = email, onValueChange = { email = it },
                    label = { Text("Email (optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !saving
                )
                OutlinedTextField(
                    value = alternate, onValueChange = { alternate = it },
                    label = { Text("Alternate contact (optional)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth(), enabled = !saving
                )
                OutlinedTextField(
                    value = notes, onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    minLines = 2, modifier = Modifier.fillMaxWidth(), enabled = !saving
                )
            }
        },
        confirmButton = {
            TextButton(enabled = !saving, onClick = {
                onSave(TenantFormValues(fullName, phone, email, alternate, notes))
            }) { Text(if (saving) "Saving…" else "Save tenant") }
        },
        dismissButton = { TextButton(enabled = !saving, onClick = onDismiss) { Text("Cancel") } }
    )
}
