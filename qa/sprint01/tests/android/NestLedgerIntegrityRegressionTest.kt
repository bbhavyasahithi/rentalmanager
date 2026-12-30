package com.rental.app

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * DRAFT: never compiled or run here. Use only on isolated debug install.
 * Uses baseline UI as a driver; application outcomes, not visual approvals.
 * Run one method in fresh Activity state. No production data.
 */
@RunWith(AndroidJUnit4::class)
class NestLedgerIntegrityRegressionTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun nav(label: String) =
        compose.onNode(hasText(label) and hasClickAction()).performClick()

    private fun addProperty(name: String, address: String, rooms: String = "1") {
        // FAB works both when the list is empty and populated.
        compose.onNodeWithContentDescription("Add property").performClick()
        compose.onNodeWithText("Property name").performTextInput(name)
        compose.onNodeWithText("Address").performTextInput(address)
        compose.onNodeWithText("Initial number of rooms").performTextReplacement(rooms)
        compose.onNode(hasText("Add property") and hasClickAction()).performClick()
        compose.onNodeWithText(name).assertIsDisplayed()
    }

    @Test fun NL_QA_043_tabRoundTripRetainsProperty() {
        nav("Properties")
        addProperty("RoundTrip House", "Synthetic 43")
        nav("Home")
        nav("Properties")
        compose.onNodeWithText("RoundTrip House").assertIsDisplayed()
        compose.onNodeWithText("Synthetic 43").assertIsDisplayed()
    }

    @Test fun NL_QA_045_recreateRetainsPropertyAndRoom() {
        nav("Properties")
        addProperty("Recreate House", "Synthetic 45", "2")
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        // selectedTab is rememberSaveable in the baseline.
        compose.onNodeWithText("Recreate House").assertIsDisplayed()
        compose.onNodeWithText("2 rooms · Tap to view details").performClick()
        compose.onNodeWithText("Room 1").assertIsDisplayed()
        compose.onNodeWithText("Room 2").assertIsDisplayed()
    }

    @Test fun NL_QA_017_025_invalidPropertyDoesNotSubmit() {
        nav("Properties")
        compose.onNodeWithContentDescription("Add property").performClick()
        compose.onNodeWithText("Address").performTextInput("Synthetic invalid")
        val submit = compose.onNode(hasText("Add property") and hasClickAction())
        submit.assertIsNotEnabled()
        compose.onNodeWithText("Property name").performTextInput("Invalid Count House")
        for (bad in listOf("", "0", "101")) {
            compose.onNodeWithText("Initial number of rooms").performTextReplacement(bad)
            submit.assertIsNotEnabled()
        }
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithText("Invalid Count House").assertDoesNotExist()
    }

    @Test fun NL_QA_009_041_parentIsolation() {
        nav("Properties")
        addProperty("Cedar Isolation", "Synthetic Cedar", "2")
        addProperty("Pine Isolation", "Synthetic Pine", "3")
        compose.onNodeWithText("2 rooms · Tap to view details").performClick()
        compose.onNodeWithContentDescription("Add room").performClick()
        compose.onNodeWithText("Room name or number").performTextInput("Only Cedar")
        compose.onNode(hasText("Add room") and hasClickAction()).performClick()
        compose.onNodeWithText("Only Cedar").assertIsDisplayed()
        compose.onNodeWithText("All properties").performClick()
        compose.onNode(hasText("Pine Isolation") and hasClickAction()).performClick()
        compose.onNodeWithText("Rooms (3)").assertIsDisplayed()
        compose.onNodeWithText("Only Cedar").assertDoesNotExist()
    }
}
