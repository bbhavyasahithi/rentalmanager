package com.rental.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextClearance
import com.rental.app.data.model.PropertyDto
import com.rental.app.data.model.RoomDto
import com.rental.app.data.repository.PropertyRepository
import com.rental.app.features.properties.PropertyViewModel
import com.rental.app.ui.theme.RentalManagerTheme
import org.junit.Rule
import org.junit.Test

class RentalManagerSmokeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun landlordCanCreatePropertyAndAddRoom() {
        val repository = FakePropertyRepository()
        val vm = PropertyViewModel(repository)
        composeRule.setContent {
            RentalManagerTheme { PropertiesRoute(viewModelOverride = vm) }
        }

        composeRule.onNodeWithText("Your properties").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add property").performClick()
        composeRule.onNodeWithText("Property name").performTextInput("UAT House")
        composeRule.onNodeWithText("Full address").performTextInput("12 Test Street")
        composeRule.onNodeWithText("City").performTextInput("Hyderabad")
        composeRule.onNodeWithText("State").performTextInput("Telangana")
        composeRule.onNodeWithText("PIN code").performTextInput("500001")
        composeRule.onNodeWithText("Save").performClick()

        composeRule.onNodeWithText("UAT House").assertIsDisplayed()
        composeRule.onNodeWithText("12 Test Street").performClick()
        composeRule.onNodeWithText("Rooms (0)").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Add room").performClick()
        composeRule.onNodeWithText("Room number or name").performTextInput("Room 102")
        composeRule.onNodeWithText("Save").performClick()
        composeRule.onNodeWithText("Room 102").assertIsDisplayed()
    }

    @Test
    fun landlordCanEditPropertyAndRoom() {
        val repository = FakePropertyRepository()
        repository.properties += repository.property("Existing Home")
        repository.rooms["p1"] = mutableListOf(repository.room("p1", "101"))
        val vm = PropertyViewModel(repository)
        composeRule.setContent {
            RentalManagerTheme { PropertiesRoute(viewModelOverride = vm) }
        }

        composeRule.onNodeWithText("Existing Home").performClick()
        composeRule.onNodeWithContentDescription("Edit property").performClick()
        composeRule.onNodeWithText("Property name").performTextClearance()
        composeRule.onNodeWithText("Property name").performTextInput("Updated Home")
        composeRule.onNodeWithText("Save").performClick()
        composeRule.onNodeWithText("Updated Home").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Edit room").performClick()
        composeRule.onNodeWithText("Room number or name").performTextClearance()
        composeRule.onNodeWithText("Room number or name").performTextInput("A-101")
        composeRule.onNodeWithText("Save").performClick()
        composeRule.onNodeWithText("A-101").assertIsDisplayed()
    }
}

private class FakePropertyRepository : PropertyRepository {
    val properties = mutableListOf<PropertyDto>()
    val rooms = mutableMapOf<String, MutableList<RoomDto>>()

    fun property(name: String) = PropertyDto(
        id = "p1", landlordId = "landlord-test", name = name,
        fullAddress = "12 Main Road", city = "Hyderabad",
        state = "Telangana", pinCode = "500001"
    )

    fun room(propertyId: String, number: String) = RoomDto(
        id = "r1", propertyId = propertyId, landlordId = "landlord-test",
        roomNumber = number, floor = null
    )

    override suspend fun getProperties(): List<PropertyDto> = properties.toList()

    override suspend fun addProperty(requestId: String, name: String, fullAddress: String, city: String, state: String, pinCode: String, description: String?): PropertyDto =
        property(name).copy(id = requestId, fullAddress = fullAddress, city = city, state = state, pinCode = pinCode, description = description)
            .also { properties += it }

    override suspend fun updateProperty(property: PropertyDto): PropertyDto {
        properties.replaceAll { if (it.id == property.id) property else it }
        return property
    }

    override suspend fun getRooms(propertyId: String): List<RoomDto> = rooms[propertyId].orEmpty().toList()

    override suspend fun addRoom(requestId: String, propertyId: String, roomNumber: String, floor: String?): RoomDto =
        room(propertyId, roomNumber).copy(id = requestId, floor = floor)
            .also { rooms.getOrPut(propertyId) { mutableListOf() }.add(it) }

    override suspend fun updateRoom(room: RoomDto): RoomDto {
        rooms[room.propertyId]?.replaceAll { if (it.id == room.id) room else it }
        return room
    }
}
