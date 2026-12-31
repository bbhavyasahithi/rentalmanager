package com.rental.app.features.properties

import com.rental.app.data.model.PropertyDto
import com.rental.app.data.model.RoomDto
import com.rental.app.data.repository.PropertyRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PropertyViewModelTest {
    private val dispatcher: TestDispatcher = StandardTestDispatcher()
    private lateinit var repository: FakePropertyRepository
    private lateinit var viewModel: PropertyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakePropertyRepository()
        viewModel = PropertyViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadProperties_populatesState() {
        repository.properties += property("p1")
        viewModel.loadProperties()
        dispatcher.scheduler.runCurrent()
        assertEquals(listOf("p1"), viewModel.state.value.properties.map { it.id })
        assertFalse(viewModel.state.value.isLoading)
        assertNull(viewModel.state.value.errorMessage)
    }

    @Test
    fun addProperty_persistsAndAppendsCreatedProperty() {
        viewModel.addProperty("Home", "12 Main Road", "Hyderabad", "Telangana", "500001", "Near park")
        dispatcher.scheduler.runCurrent()
        assertEquals(1, repository.addPropertyCalls)
        assertEquals("Home", viewModel.state.value.properties.single().name)
        assertFalse(viewModel.state.value.isSaving)
    }

    @Test
    fun addProperty_retryAfterUncertainResponseReusesRequestId() {
        repository.failPropertyAfterPersistOnce = true
        viewModel.addProperty("Home", "12 Main Road", "Hyderabad", "Telangana", "500001")
        dispatcher.scheduler.runCurrent()
        assertFalse(viewModel.state.value.isSaving)
        assertEquals(1, repository.properties.size)
        val firstId = repository.properties.single().id

        viewModel.addProperty("Home", "12 Main Road", "Hyderabad", "Telangana", "500001")
        dispatcher.scheduler.runCurrent()

        assertEquals(1, repository.properties.size)
        assertEquals(firstId, viewModel.state.value.properties.single().id)
        assertEquals(2, repository.addPropertyCalls)
    }

    @Test
    fun addProperty_rejectsInvalidPinWithoutCallingRepository() {
        viewModel.addProperty("Home", "12 Main Road", "Hyderabad", "Telangana", "01234")
        assertEquals(0, repository.addPropertyCalls)
        assertEquals("Enter all required property details and a valid six-digit PIN code.", viewModel.state.value.errorMessage)
    }

    @Test
    fun addRoom_addsRoomToSelectedPropertyState() {
        viewModel.addRoom("p1", "A-101", "First")
        dispatcher.scheduler.runCurrent()
        assertEquals("A-101", viewModel.state.value.roomsByProperty["p1"]?.single()?.roomNumber)
        assertFalse(viewModel.state.value.isSaving)
    }

    @Test
    fun addProperty_trimsValuesBeforePersistence() {
        viewModel.addProperty("  Home  ", "  12 Main Road  ", " Hyderabad ", " Telangana ", " 500001 ", "  Near park  ")
        dispatcher.scheduler.runCurrent()
        assertEquals("Home", repository.properties.single().name)
        assertEquals("12 Main Road", repository.properties.single().fullAddress)
        assertEquals("Near park", repository.properties.single().description)
    }

    @Test
    fun addRoom_duplicateIdentifierShowsActionableMessage() {
        repository.failRoomInsert = true
        viewModel.addRoom("p1", "A-101")
        dispatcher.scheduler.runCurrent()
        assertEquals("That room number is already used in this property. Choose a different one.", viewModel.state.value.errorMessage)
        assertFalse(viewModel.state.value.isSaving)
    }

    @Test
    fun updateProperty_replacesMatchingProperty() {
        repository.properties += property("p1")
        viewModel.loadProperties()
        dispatcher.scheduler.runCurrent()
        viewModel.updateProperty(property("p1").copy(name = "Updated"))
        dispatcher.scheduler.runCurrent()
        assertEquals("Updated", viewModel.state.value.properties.single().name)
    }

    @Test
    fun updateRoom_rejectsBlankNumberWithoutCallingRepository() {
        viewModel.updateRoom(room("p1", "r1", "   "))
        assertEquals(0, repository.updateRoomCalls)
        assertEquals("Enter a room name or number.", viewModel.state.value.errorMessage)
    }

    @Test
    fun updateRoom_persistsTrimmedValuesAndUpdatesState() {
        repository.rooms += room("p1", "r1", "Old")
        viewModel.loadRooms("p1")
        dispatcher.scheduler.runCurrent()

        viewModel.updateRoom(repository.rooms.single().copy(roomNumber = "  B-202  ", floor = "  Second  "))
        dispatcher.scheduler.runCurrent()

        assertEquals(1, repository.updateRoomCalls)
        assertEquals("B-202", repository.rooms.single().roomNumber)
        assertEquals("Second", repository.rooms.single().floor)
        assertEquals("B-202", viewModel.state.value.roomsByProperty["p1"]?.single()?.roomNumber)
    }

    @Test
    fun repositoryFailure_exposesFriendlyMessageAndStopsLoading() {
        repository.failReads = true
        viewModel.loadProperties()
        dispatcher.scheduler.runCurrent()
        assertEquals("We couldn't save or load this information. Please try again. Your entries are still here.", viewModel.state.value.errorMessage)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun typedPropertyRequestKey_doesNotCollideWhenFieldsContainDelimiter() {
        val first = PropertyCreateRequestKey("A|B", "C", "D", "E", "500001", null)
        val second = PropertyCreateRequestKey("A", "B|C", "D", "E", "500001", null)
        assertFalse(first == second)
    }

    @Test
    fun typedRoomRequestKey_keepsNullableFloorDistinctFromLiteralText() {
        val withoutFloor = RoomCreateRequestKey("p1", "101", null)
        val literalFloor = RoomCreateRequestKey("p1", "101", "null")
        assertFalse(withoutFloor == literalFloor)
    }

    private fun room(propertyId: String, id: String, number: String) = RoomDto(
        id = id, propertyId = propertyId, landlordId = "landlord-1", roomNumber = number
    )

    private fun property(id: String) = PropertyDto(
        id = id, landlordId = "landlord-1", name = "Home",
        fullAddress = "12 Main Road", city = "Hyderabad",
        state = "Telangana", pinCode = "500001"
    )
}

private class FakePropertyRepository : PropertyRepository {
    val properties = mutableListOf<PropertyDto>()
    val rooms = mutableListOf<RoomDto>()
    var addPropertyCalls = 0
    var updateRoomCalls = 0
    var failReads = false
    var failRoomInsert = false
    var failPropertyAfterPersistOnce = false

    override suspend fun getProperties(): List<PropertyDto> {
        if (failReads) error("internal backend details")
        return properties.toList()
    }

    override suspend fun addProperty(requestId: String, name: String, fullAddress: String, city: String, state: String, pinCode: String, description: String?): PropertyDto {
        addPropertyCalls++
        val existing = properties.firstOrNull { it.id == requestId }
        if (existing != null) return existing
        val created = PropertyDto(
            id = requestId, landlordId = "landlord-1", name = name,
            fullAddress = fullAddress, city = city, state = state,
            pinCode = pinCode, description = description
        )
        properties += created
        if (failPropertyAfterPersistOnce) {
            failPropertyAfterPersistOnce = false
            error("simulated response lost after commit")
        }
        return created
    }

    override suspend fun updateProperty(property: PropertyDto): PropertyDto {
        properties.replaceAll { if (it.id == property.id) property else it }
        return property
    }

    override suspend fun getRooms(propertyId: String): List<RoomDto> = rooms.filter { it.propertyId == propertyId }

    override suspend fun addRoom(requestId: String, propertyId: String, roomNumber: String, floor: String?): RoomDto {
        if (failRoomInsert) error("duplicate key value violates unique constraint 23505")
        return RoomDto(id = requestId, propertyId = propertyId, landlordId = "landlord-1", roomNumber = roomNumber, floor = floor)
    }

    override suspend fun updateRoom(room: RoomDto): RoomDto {
        updateRoomCalls++
        rooms.replaceAll { if (it.id == room.id) room else it }
        return room
    }
}
