package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import com.example.data.PlayerProgress
import com.example.ui.GarageScreen
import com.example.ui.LevelSelectionScreen
import com.example.ui.MainMenuScreen
import com.example.ui.theme.MotoRushTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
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
        composeRule.onNodeWithTag("daily_rewards_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("profile_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("modes").performScrollTo().assertIsDisplayed()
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
class BikeRenderTest {
    @Test
    fun receiptRetryAndProfileRoundTrip() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = com.example.data.PlayerDataStore(context)
        kotlinx.coroutines.runBlocking {
            val old = store.progressFlow.first()
            val receipt = java.util.UUID.randomUUID().toString()
            check(store.deliverOnce(receipt,500))
            check(!store.deliverOnce(receipt,500))
            assertEquals(old.coins+500,store.progressFlow.first().coins)
            val modified = old.copy(riderName="مهدی",avatar=2,highestUnlockedLevel=129,wheelDay=123,chestCount=7)
            val encoded = com.example.data.PlayerDataStore.encodeProgress(modified)
            val decoded = com.example.data.PlayerDataStore.decodeProgress(encoded)
            assertEquals(129,decoded.highestUnlockedLevel)
            assertEquals("مهدی",decoded.riderName)
            assertEquals(2,decoded.avatar)
            assertEquals(7,decoded.chestCount)
        }
    }

    @Test
    fun trafficWeatherAndWalletRestore() {
        val road=com.example.levels.LevelDefinitions.road(34)
        val conditions=com.example.game.RoadConditions
        assertTrue(conditions.rain(35,10f)>0f)
        assertEquals(0f,conditions.rain(33,10f),0.001f)
        val cars=(30..200 step 10).flatMap { conditions.cars(road,0f,it.toFloat()) }
        assertTrue(cars.isNotEmpty())
        val car=cars.first()
        assertTrue(conditions.hits(car,car.x,0.5f,0f))
        assertFalse(conditions.hits(car,car.x,3f,0f))
        val context=ApplicationProvider.getApplicationContext<Context>()
        val store=com.example.data.PlayerDataStore(context)
        kotlinx.coroutines.runBlocking {
            store.updateProgress { it.copy(coins=777,totalDistanceMeters=50f) }
            store.restoreBackup(com.example.data.PlayerProgress(coins=9999,highestUnlockedLevel=42))
            val restored=store.progressFlow.first()
            assertEquals(777,restored.coins)
            assertTrue(restored.highestUnlockedLevel>=42)
        }
    }

    @Test
    fun rotationClearsHeldInputs() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sound=com.example.audio.SoundManager(context).apply { sfxEnabled=false }
        val engine=com.example.game.GameEngine(sound,{}, {})
        engine.updateViewport(1080,2340)
        engine.throttleHeld=true; engine.touchBrakeHeld=true; engine.tiltBackHeld=true; engine.dragTiltInput=1f
        engine.updateViewport(2340,1080)
        assertFalse(engine.throttleHeld)
        assertFalse(engine.touchBrakeHeld)
        assertFalse(engine.tiltBackHeld)
        assertEquals(0f,engine.dragTiltInput,0.001f)
        engine.touchThrottleHeld=true;engine.brakeHeld=true
        engine.pause()
        assertFalse(engine.touchThrottleHeld)
        assertFalse(engine.brakeHeld)
    }

    @Test
    fun renderCatalogAndCheckCamera() {
        val catalog = com.example.entities.MotorcycleCatalog.bikes
        assertEquals(16, catalog.size)
        val renderer = com.example.game.GameRenderer()
        val sheet = android.graphics.Bitmap.createBitmap(1200, 1728, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(sheet)
        canvas.drawColor(0xFF142139.toInt())
        catalog.forEachIndexed { index, spec ->
            val bike = com.example.entities.Motorcycle()
            bike.reset(0f, 0f, spec, com.example.entities.BikeUpgrades())
            val camera = com.example.game.GameCamera()
            for ((w,h) in listOf(1080 to 2340, 2340 to 1080, 360 to 640, 800 to 360)) {
                camera.reset(0f,0f,w,h)
                for (speed in listOf(0f, 15f, 32f)) {
                    bike.vx = speed
                    repeat(90) {
                        bike.x += speed / 60f
                        bike.updateWheelWorldPositions()
                        camera.update(bike,w,h,1f/60f)
                        val r = bike.spec.wheelRadiusM * camera.pixelsPerMeter
                        check(camera.toScreenX(bike.rearWheel.worldX,w) > r)
                        check(camera.toScreenX(bike.frontWheel.worldX,w) < w-r)
                    }
                }
            }
            canvas.save()
            canvas.translate((index%3)*400f + 200f,(index/3)*288f + 198f)
            for (side in listOf(-1f, 1f)) {
                renderer.drawStyledWheel(canvas,side*spec.wheelBaseM*74f,0f,spec.wheelRadiusM*148f,0f,
                    0xFFA8B5C9.toInt(),spec.defaultAccentColor,spec.spokeStyle)
            }
            renderer.drawMotorcycleBodyAndRider(canvas,148f,spec,bike.customization,0f,0f,false,showRider=index==0)
            canvas.restore()
        }
        java.io.File("build/bikes.png").outputStream().use {
            check(sheet.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))
        }
    }
}
