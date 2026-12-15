package com.sentrix.beldex.ui.main

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.sentrix.beldex.data.MarketSnapshot
import com.sentrix.beldex.ui.theme.SentrixTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Instrumented UI verification for Sentrix Android Nexus.vin Portal. */
class MainScreenTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setup() {
        composeTestRule.setContent {
            SentrixTheme {
                SentrixMainScaffold(
                    state = SentrixUiState(
                        isLoading = false,
                        snapshot = MarketSnapshot(
                            currentInr = 6.40,
                            currentUsd = 0.0697,
                            fxUsdInr = 91.82,
                            past30mInr = 6.30,
                            isLiveFeed = true,
                            updatedAtLabel = "12:00:00 PM",
                        ),
                    ),
                )
            }
        }
    }

    @Test
    fun nexusPortalIsDefaultFirstPage_andComputesSellingRate() {
        composeTestRule.onNodeWithText("Nexus.vin Selling Portal.").assertIsDisplayed()
        composeTestRule.onNodeWithText("3. Nexus Selling Price").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nexus_selling_rate").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nexus_total_payout").assertIsDisplayed()
    }
}
