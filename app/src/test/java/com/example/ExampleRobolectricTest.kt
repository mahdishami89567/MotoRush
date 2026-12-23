package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.PlayerProgress
import com.example.ui.GarageScreen
import com.example.ui.LevelSelectionScreen
import com.example.ui.MainMenuScreen
import com.example.ui.theme.MotoRushTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("موتوراش", appName)
    }

    @Test
    fun `main menu displays primary action controls`() {
        composeRule.setContent {
            MotoRushTheme {
                MainMenuScreen(
                    progress = PlayerProgress(coins = 500, highestUnlockedLevel = 4),
                    onPlayClick = {},
                    onLevelsClick = {},
                    onGarageClick = {},
                    onDailyRewardsClick = {},
                    onMissionsClick = {},
                    onProfileClick = {},
                    onSettingsClick = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("play_button").assertIsDisplayed()
        composeRule.onNodeWithTag("levels_button").assertIsDisplayed()
        composeRule.onNodeWithTag("garage_button").assertIsDisplayed()
        composeRule.onNodeWithTag("daily_rewards_button").assertIsDisplayed()
        composeRule.onNodeWithTag("missions_button").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_button").assertIsDisplayed()
        composeRule.onNodeWithTag("myket_rate").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `level selection displays level 1`() {
        composeRule.setContent {
            MotoRushTheme {
                LevelSelectionScreen(
                    progress = PlayerProgress(highestUnlockedLevel = 5),
                    onSelectLevel = {},
                    onBack = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("level_card_1").assertIsDisplayed()
    }

    @Test
    fun `garage displays bike selector and upgrade controls`() {
        composeRule.setContent {
            MotoRushTheme {
                GarageScreen(
                    progress = PlayerProgress(coins = 999),
                    onSelectOrBuyBike = { _, _ -> },
                    onUpgradeBike = { _, _, _ -> },
                    onSelectBodyColor = { _, _ -> },
                    onSelectSkin = { _, _ -> },
                    onSelectRimColor = { _, _ -> },
                    onSelectOutfit = { _, _ -> },
                    onSelectHelmet = { _, _ -> },
                    onSelectTireTrail = { _, _ -> },
                    onSelectSpeedEffect = { _, _ -> },
                    onBack = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bike_action_button").assertIsDisplayed()
        composeRule.onNodeWithTag("upgrade_engine").assertIsDisplayed()
    }
}
