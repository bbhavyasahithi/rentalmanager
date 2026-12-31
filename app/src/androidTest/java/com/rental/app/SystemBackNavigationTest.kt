package com.rental.app

import androidx.activity.compose.setContent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.rental.app.ui.theme.RentalManagerTheme
import org.junit.Rule
import org.junit.Test

class SystemBackNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun systemBackFromPropertiesReturnsToDashboard() {
        composeRule.activity.runOnUiThread {
            composeRule.activity.setContent {
                RentalManagerTheme {
                    RentalManagerApp()
                }
            }
        }

        composeRule.onNodeWithText("Your rental overview").assertIsDisplayed()
        composeRule.onNodeWithText("Properties").performClick()
        composeRule.onNodeWithText("Manage your properties").assertIsDisplayed()

        composeRule.activityRule.scenario.onActivity { activity ->
            activity.onBackPressedDispatcher.onBackPressed()
        }

        composeRule.onNodeWithText("Your rental overview").assertIsDisplayed()
    }
}
