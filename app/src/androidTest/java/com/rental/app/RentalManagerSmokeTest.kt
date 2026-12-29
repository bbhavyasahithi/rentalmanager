package com.rental.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextClearance
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RentalManagerSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun landlordCanCreatePropertyAndAddRoom() {
        composeRule.onNodeWithText("Good day 👋").assertIsDisplayed()

        composeRule.onNodeWithText("Properties").performClick()
        composeRule.onNodeWithText("Your properties").assertIsDisplayed()
        composeRule.onNodeWithText("Add your first property").performClick()

        composeRule.onNodeWithText("Property name").performTextInput("UAT House")
        composeRule.onNodeWithText("Address").performTextInput("12 Test Street")
        composeRule.onAllNodesWithText("Add property")[1].performClick()

        composeRule.onNodeWithText("UAT House").assertIsDisplayed()
        composeRule.onNodeWithText("1 room · Tap to view details").performClick()
        composeRule.onNodeWithText("Rooms (1)").assertIsDisplayed()
        composeRule.onNodeWithText("Room 1").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Add room").performClick()
        composeRule.onNodeWithText("Room name or number").performTextInput("Room 102")
        composeRule.onAllNodesWithText("Add room")[1].performClick()

        composeRule.onNodeWithText("Rooms (2)").assertIsDisplayed()
        composeRule.onNodeWithText("Room 102").assertIsDisplayed()
        composeRule.onNodeWithText("Vacant").assertIsDisplayed()
    }
    @Test
    fun landlordCanEditAndDeletePropertyAndRoom() {
        composeRule.onNodeWithText("Properties").performClick()
        composeRule.onNodeWithText("Add your first property").performClick()
        composeRule.onNodeWithText("Property name").performTextInput("Garden Home")
        composeRule.onNodeWithText("Address").performTextInput("Old Address")
        composeRule.onAllNodesWithText("Add property")[1].performClick()

        composeRule.onNodeWithContentDescription("Edit property").performClick()
        composeRule.onNodeWithText("Property name").performTextClearance()
        composeRule.onNodeWithText("Property name").performTextInput("Garden Residence")
        composeRule.onNodeWithText("Address").performTextClearance()
        composeRule.onNodeWithText("Address").performTextInput("New Address")
        composeRule.onNodeWithText("Save changes").performClick()
        composeRule.onNodeWithText("Garden Residence").assertIsDisplayed()

        composeRule.onNodeWithText("1 room · Tap to view details").performClick()
        composeRule.onNodeWithContentDescription("Edit room").performClick()
        composeRule.onNodeWithText("Room name or number").performTextClearance()
        composeRule.onNodeWithText("Room name or number").performTextInput("Bedroom A")
        composeRule.onNodeWithText("Save changes").performClick()
        composeRule.onNodeWithText("Bedroom A").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Delete room").performClick()
        composeRule.onNodeWithText("Delete").performClick()
        composeRule.onNodeWithText("Rooms (0)").assertIsDisplayed()

        composeRule.onNodeWithText("All properties").performClick()
        composeRule.onNodeWithContentDescription("Delete property").performClick()
        composeRule.onNodeWithText("Delete").performClick()
        composeRule.onNodeWithText("No properties added yet.").assertIsDisplayed()
    }

}
