package com.rental.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rental.app.ui.theme.RentalManagerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RentalManagerTheme {
                AuthGate()
            }
        }
    }
}

private data class AppDestination(val label: String, val icon: ImageVector)

private val destinations = listOf(
    AppDestination("Home", Icons.Default.Home),
    AppDestination("Properties", Icons.Default.Apartment),
    AppDestination("Tenants", Icons.Default.People),
    AppDestination("Occupancy", Icons.Default.Apartment),
    AppDestination("Rent", Icons.Default.Payments),
    AppDestination("Maintenance", Icons.Default.Build)
)

private class RoomUiModel(name: String) {
    var name by mutableStateOf(name)
}

private class PropertyUiModel(name: String, address: String, val rooms: SnapshotStateList<RoomUiModel>) {
    var name by mutableStateOf(name)
    var address by mutableStateOf(address)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RentalManagerApp(signOutError: String? = null, onSignOut: () -> Unit = {}) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var dashboardRefreshVersion by rememberSaveable { mutableIntStateOf(0) }
    var dashboardRentRecordId by rememberSaveable { mutableStateOf<String?>(null) }
    var dashboardRentTenancyId by rememberSaveable { mutableStateOf<String?>(null) }
    var dashboardRentTenantId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTenantTargetId by rememberSaveable { mutableStateOf<String?>(null) }
    var openedTenantFromDashboard by rememberSaveable { mutableStateOf(false) }
    var dashboardRentMonth by rememberSaveable { mutableStateOf<String?>(null) }
    var dashboardTenantName by rememberSaveable { mutableStateOf<String?>(null) }
    var dashboardRentLocation by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = selectedTab != 0) {
        if (selectedTab == 4 && dashboardRentRecordId != null) {
            dashboardRefreshVersion += 1
            dashboardRentRecordId = null
            dashboardRentTenancyId = null
            dashboardRentTenantId = null
            dashboardRentMonth = null
            dashboardTenantName = null
            dashboardRentLocation = null
        }
        if (selectedTab == 2 && openedTenantFromDashboard) {
            dashboardRefreshVersion += 1
            openedTenantFromDashboard = false
            selectedTenantTargetId = null
        }
        selectedTab = 0
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("RentalManager", fontWeight = FontWeight.Bold)
                        Text(
                            signOutError ?: when (selectedTab) {
                                1 -> "Manage your properties"
                                2 -> "Manage tenant details"
                                3 -> "Manage occupancy"
                                4 -> "Rent and payments"
                                5 -> "Maintenance and repairs"
                                else -> "Your rental overview"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onSignOut) {
                        Icon(Icons.Default.Logout, contentDescription = "Sign out")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                destinations.forEachIndexed { index, destination ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = {
                            if (index != 2) {
                                selectedTenantTargetId = null
                                openedTenantFromDashboard = false
                            }
                            if (index != 4) {
                                dashboardRentRecordId = null
                                dashboardRentTenancyId = null
                                dashboardRentTenantId = null
                                dashboardRentMonth = null
                                dashboardTenantName = null
                                dashboardRentLocation = null
                            }
                            selectedTab = index
                        },
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) }
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        when (selectedTab) {
            0 -> DashboardRoute(
                modifier = Modifier.padding(innerPadding),
                refreshKey = dashboardRefreshVersion,
                onOpenRentRecord = { recordId, tenancyId, tenantId, month, tenantName, location ->
                    dashboardRentRecordId = recordId
                    dashboardRentTenancyId = tenancyId
                    dashboardRentTenantId = tenantId
                    dashboardRentMonth = month
                    dashboardTenantName = tenantName
                    dashboardRentLocation = location
                    selectedTab = 4
                }
            )
            1 -> PropertiesRoute(Modifier.padding(innerPadding))
            2 -> TenantsRoute(
                modifier = Modifier.padding(innerPadding),
                targetTenantId = selectedTenantTargetId,
                onTargetHandled = { selectedTenantTargetId = null },
                onBackToDashboard = if (openedTenantFromDashboard) ({ dashboardRefreshVersion += 1; selectedTab = 0; openedTenantFromDashboard = false }) else null
            )
            3 -> TenanciesRoute(Modifier.padding(innerPadding))
            4 -> RentRoute(
                modifier = Modifier.padding(innerPadding),
                targetRecordId = dashboardRentRecordId,
                targetTenancyId = dashboardRentTenancyId,
                targetTenantId = dashboardRentTenantId,
                targetMonth = dashboardRentMonth,
                targetTenantName = dashboardTenantName,
                targetLocation = dashboardRentLocation,
                onBackToDashboard = { dashboardRefreshVersion += 1; selectedTab = 0 },
                onOpenTenant = { tenantId -> selectedTenantTargetId = tenantId; openedTenantFromDashboard = true; selectedTab = 2 },
                onTargetHandled = { dashboardRentRecordId = null; dashboardRentTenancyId = null; dashboardRentTenantId = null; dashboardRentMonth = null; dashboardTenantName = null; dashboardRentLocation = null }
            )
            5 -> MaintenanceRoute(Modifier.padding(innerPadding))
            else -> DashboardRoute(Modifier.padding(innerPadding))
        }
    }
}

@Composable
private fun DashboardScreen(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize().padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            Text("Good day 👋", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "Here’s what’s happening with your rentals.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryCard("Properties", "0", Modifier.weight(1f))
                SummaryCard("Occupied rooms", "0", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SummaryCard("Rent collected", "₹0", Modifier.weight(1f))
                SummaryCard("Outstanding", "₹0", Modifier.weight(1f))
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text("Getting started", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Add your first property to begin setting up your rental workspace.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun SummaryCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PropertiesScreen(modifier: Modifier = Modifier) {
    val properties = remember { mutableStateListOf<PropertyUiModel>() }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var selectedProperty by remember { mutableStateOf<PropertyUiModel?>(null) }
    var propertyBeingEdited by remember { mutableStateOf<PropertyUiModel?>(null) }
    var propertyBeingDeleted by remember { mutableStateOf<PropertyUiModel?>(null) }

    if (selectedProperty != null) {
        PropertyDetailsScreen(
            property = selectedProperty!!,
            modifier = modifier,
            onBack = { selectedProperty = null }
        )
    } else {
        Scaffold(
            modifier = modifier,
            floatingActionButton = {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add property")
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { contentPadding ->
            if (properties.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(contentPadding).padding(24.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Your properties", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "No properties added yet. Add your first property to start organising rooms and tenants.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(20.dp))
                    TextButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add your first property")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 20.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text("Your properties", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${properties.size} added",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(properties) { property ->
                        PropertyCard(property = property, onClick = { selectedProperty = property }, onEdit = { propertyBeingEdited = property }, onDelete = { propertyBeingDeleted = property })
                    }
                }
            }
        }
    }

    if (propertyBeingEdited != null) {
        EditPropertyDialog(propertyBeingEdited!!, onDismiss = { propertyBeingEdited = null }, onSave = { name, address -> propertyBeingEdited!!.name = name.trim(); propertyBeingEdited!!.address = address.trim(); propertyBeingEdited = null })
    }
    if (propertyBeingDeleted != null) {
        ConfirmDeleteDialog(title = "Delete property?", message = "This will permanently remove " + propertyBeingDeleted!!.name + " and its " + propertyBeingDeleted!!.rooms.size + " rooms from this device.", onDismiss = { propertyBeingDeleted = null }, onConfirm = { properties.remove(propertyBeingDeleted); propertyBeingDeleted = null })
    }
    if (showAddDialog) {
        AddPropertyDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { name, address, rooms ->
                val initialRooms = mutableStateListOf<RoomUiModel>().apply { (1..rooms.toInt()).forEach { add(RoomUiModel("Room $it")) } }
                properties.add(PropertyUiModel(name.trim(), address.trim(), initialRooms))
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun PropertyCard(property: PropertyUiModel, onClick: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.weight(1f)) { Icon(Icons.Default.Apartment, contentDescription = null, tint = MaterialTheme.colorScheme.primary); Spacer(Modifier.width(10.dp)); Text(property.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold) }
                IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Edit property") }
                IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "Delete property") }
            }
            Text(property.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "${property.rooms.size} ${if (property.rooms.size == 1) "room" else "rooms"} · Tap to view details",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun PropertyDetailsScreen(
    property: PropertyUiModel,
    modifier: Modifier = Modifier,
    onBack: () -> Unit
) {
    var showAddRoomDialog by rememberSaveable { mutableStateOf(false) }
    var showEditPropertyDialog by rememberSaveable { mutableStateOf(false) }
    var roomBeingEdited by remember { mutableStateOf<RoomUiModel?>(null) }
    var roomBeingDeleted by remember { mutableStateOf<RoomUiModel?>(null) }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddRoomDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add room")
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(contentPadding).padding(horizontal = 20.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                TextButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("All properties")
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) { Text(property.name, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold); Text(property.address, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    IconButton(onClick = { showEditPropertyDialog = true }) { Icon(Icons.Default.Edit, contentDescription = "Edit property details") }
                }
                Spacer(Modifier.height(4.dp))
                Text("Rooms (${property.rooms.size})", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            }
            if (property.rooms.isEmpty()) {
                item {
                    Text("No rooms added yet. Use the + button to add a room.")
                }
            }
            items(property.rooms) { room -> RoomCard(room, onEdit = { roomBeingEdited = room }, onDelete = { roomBeingDeleted = room })
            }
        }
    }

    if (showEditPropertyDialog) {
        EditPropertyDialog(property, onDismiss = { showEditPropertyDialog = false }, onSave = { name, address -> property.name = name.trim(); property.address = address.trim(); showEditPropertyDialog = false })
    }
    if (roomBeingEdited != null) {
        EditRoomDialog(roomBeingEdited!!, onDismiss = { roomBeingEdited = null }, onSave = { name -> roomBeingEdited!!.name = name.trim(); roomBeingEdited = null })
    }
    if (roomBeingDeleted != null) {
        ConfirmDeleteDialog(title = "Delete room?", message = "Are you sure you want to delete " + roomBeingDeleted!!.name + "?", onDismiss = { roomBeingDeleted = null }, onConfirm = { property.rooms.remove(roomBeingDeleted); roomBeingDeleted = null })
    }
    if (showAddRoomDialog) {
        AddRoomDialog(
            onDismiss = { showAddRoomDialog = false },
            onAdd = { roomName ->
                property.rooms.add(RoomUiModel(roomName.trim()))
                showAddRoomDialog = false
            }
        )
    }
}

@Composable
private fun RoomCard(room: RoomUiModel, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(room.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text("No tenant assigned", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                Text("Vacant", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                Row { IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, contentDescription = "Edit room") }; IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, contentDescription = "Delete room") } }
            }
        }
    }
}


@Composable
private fun EditPropertyDialog(property: PropertyUiModel, onDismiss: () -> Unit, onSave: (String, String) -> Unit) {
    var name by rememberSaveable(property) { mutableStateOf(property.name) }
    var address by rememberSaveable(property) { mutableStateOf(property.address) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Edit property") }, text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Property name") }, singleLine = true, modifier = Modifier.fillMaxWidth()); OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, minLines = 2, modifier = Modifier.fillMaxWidth()) } }, confirmButton = { TextButton(enabled = name.isNotBlank() && address.isNotBlank(), onClick = { onSave(name, address) }) { Text("Save changes") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun EditRoomDialog(room: RoomUiModel, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable(room) { mutableStateOf(room.name) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Edit room") }, text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Room name or number") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }, confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onSave(name) }) { Text("Save changes") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun ConfirmDeleteDialog(title: String, message: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(title) }, text = { Text(message) }, confirmButton = { TextButton(onClick = onConfirm) { Text("Delete") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun AddRoomDialog(onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    var roomName by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add room") },
        text = {
            OutlinedTextField(
                value = roomName,
                onValueChange = { roomName = it },
                label = { Text("Room name or number") },
                placeholder = { Text("e.g. Room 4 or 101") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(enabled = roomName.isNotBlank(), onClick = { onAdd(roomName) }) {
                Text("Add room")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddPropertyDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var roomCount by rememberSaveable { mutableStateOf("1") }
    val validRoomCount = roomCount.toIntOrNull()?.let { it in 1..100 } == true
    val canAdd = name.isNotBlank() && address.isNotBlank() && validRoomCount

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add property") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Property name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
                OutlinedTextField(
                    value = roomCount,
                    onValueChange = { roomCount = it.filter(Char::isDigit).take(3) },
                    label = { Text("Initial number of rooms") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "You can add more rooms later from the property details screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(enabled = canAdd, onClick = { onAdd(name, address, roomCount) }) {
                Text("Add property")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun PlaceholderScreen(title: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text(
                "This section is part of the app structure. Its features will be implemented step by step.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
