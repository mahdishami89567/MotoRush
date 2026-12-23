package com.example

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.PlayerProgress
import com.example.game.GameHudState
import com.example.ui.GameplayHudOverlay
import com.example.ui.MainMenuScreen
import com.example.ui.theme.MotoRushTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[35])
class ResponsiveUiTest {
    @get:Rule val rule=createComposeRule()
    private fun menu(){
        var played=0
        rule.setContent {
            MotoRushTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MainMenuScreen(PlayerProgress(highestUnlockedLevel=4),
                        {played=it},{},{},{},{},{},{})
                }
            }
        }
        rule.onNodeWithTag("play_button").assertIsDisplayed().performClick()
        rule.runOnIdle{assertEquals(4,played)}
        for(tag in listOf("levels_button","garage_button","modes","online_button"))
            rule.onNodeWithTag(tag).assertIsDisplayed()
        rule.onNodeWithText("سواری سه‌بعدی").assertDoesNotExist()
    }
    @Test @Config(qualifiers="w360dp-h640dp-port") fun portraitMenu(){menu()}
    @Test @Config(qualifiers="w800dp-h360dp-land") fun landscapeMenu(){menu()}
    private fun controls(){
        rule.setContent {
            MotoRushTheme { CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Box(Modifier.fillMaxSize()) {
                    GameplayHudOverlay(GameHudState(),{},{},{},{},{},{})
                }
            }}
        }
        for(tag in listOf("gas_button","brake_button","tilt_back_button","tilt_front_button","nitro","pause_button"))
            rule.onNodeWithTag(tag).assertIsDisplayed()
    }
    @Test @Config(qualifiers="w360dp-h640dp-port") fun portraitControls(){controls()}
    @Test @Config(qualifiers="w800dp-h360dp-land") fun landscapeControls(){controls()}
}
