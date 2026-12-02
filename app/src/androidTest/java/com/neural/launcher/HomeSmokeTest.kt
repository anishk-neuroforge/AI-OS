package com.neural.launcher

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class HomeSmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun searchAndDrawerRemainUsable() {
        compose.onNodeWithTag("home").assertIsDisplayed()
        compose.onNodeWithTag("homeSearch").performTextInput("unmatched_app_987654")
        compose.onNodeWithContentDescription("Clear search").performClick()
        compose.onNodeWithTag("homeSearch").assertTextEquals("")
        compose.onNodeWithTag("openDrawer").performClick()
        compose.onNodeWithText("Your apps").assertIsDisplayed()
        compose.onNodeWithContentDescription("Close app drawer").performClick()
        compose.onNodeWithTag("homeSearch").assertIsDisplayed()
    }
}
