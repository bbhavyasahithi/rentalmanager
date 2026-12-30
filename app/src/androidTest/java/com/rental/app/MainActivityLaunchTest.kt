package com.rental.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test

class MainActivityLaunchTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun coldLaunchRendersAnAppEntryScreen() {
        // The test build may have no backend credentials. In that case the
        // expected entry screen is sign-in; with a configured test session it
        // may be the authenticated shell. Both must render the app identity.
        composeRule.onNodeWithText("RentalManager").assertIsDisplayed()
    }
}
